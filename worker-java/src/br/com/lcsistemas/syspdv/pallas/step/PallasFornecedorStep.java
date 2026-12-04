package br.com.lcsistemas.syspdv.pallas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * PALLAS ({@code cliente} com {@code fornecedor = 1}) → {@code lc_sistemas.fornecedor}
 *
 * <p>Cliente e fornecedor moram na mesma tabela; o papel está em colunas de flag.
 * MEDIDO em 03/12/2026 na base KEROBIS: <b>134 fornecedores</b>, 110 usados por algum
 * produto, todos ativos.
 *
 * <p><b>A própria loja fica de fora</b> — ver {@link PallasEntidade#codigoDaPropriaEmpresa}.
 *
 * <p><b>O RG da pessoa jurídica é a inscrição estadual.</b> MEDIDO: {@code rg_cli} está
 * preenchido em 117 dos 146 PJ e em apenas 2 dos 65 PF, com 8 dígitos no padrão do RJ. O
 * PALLAS não tem campo de IE separado, então é ali que o operador digita. Mandar isso para
 * o campo {@code rg} do LC perderia a IE na nota.
 *
 * <p>Telefones vão para os campos próprios (CONTRATO §5): {@code tel_cli} → {@code fone},
 * {@code tel_cli1} → {@code fax}. Os demais ({@code tel_cli2}, {@code tel_cli3}) só existem
 * em 10 cadastros e caem na observação, porque o fornecedor do LC não tem terceiro campo.
 */
public class PallasFornecedorStep extends StepBase {

    static final String CHAVE_MAPA = "mapaFornecedorPallas";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        Integer daLoja = PallasEntidade.codigoDaPropriaEmpresa(origem);
        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT cod_cli, nome_cli, razao_social_cli, cpf_cli, rg_cli, im_cli, "
                + "fisica_juridica_cli, tel_cli, tel_cli1, tel_cli2, tel_cli3, email_cli, "
                + "cep_cli, endereco_cli, num_end_cli, comp_cli, bairro_cli, cidade_cli, "
                + "estado_cli, cod_municipio_cli, obs_cli, ativo_cli "
                + "FROM cliente WHERE fornecedor = 1 "
                + "AND CHAR_LENGTH(TRIM(COALESCE(nome_cli,''))) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, cnpj_cpf, ie, tipo, "
                + "endereco, numero, bairro, cep, fone, fax, email_site, obs, ativo, "
                + "id_cidade, id_estado, id_empresa, id_planocontas) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?,?,?,?,?, ?,?," + ID_EMPRESA + ", NULL)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod  = PallasUtil.s(rs.getString("cod_cli"));
                String nome = PallasUtil.s(rs.getString("nome_cli"));
                if (nome.isEmpty()) { ign++; continue; }
                if (daLoja != null && String.valueOf(daLoja).equals(cod)) {
                    LOG.info("[PallasFornecedorStep] pulando a própria loja: " + nome);
                    ign++; continue;
                }

                String doc  = extrairNumeros(rs.getString("cpf_cli"));
                int pfpj    = rs.getInt("fisica_juridica_cli");
                String tipo = PallasEntidade.tipoPorDocumento(doc, pfpj);
                // em PJ o rg_cli é a inscrição estadual (ver javadoc da classe)
                String ie   = "J".equals(tipo) ? PallasUtil.txt(rs, "rg_cli") : "";

                String obs = montarObs(rs);

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(PallasUtil.txt(rs, "razao_social_cli"), 80));
                    pst.setString(3, fit(doc, 19));
                    pst.setString(4, fit(ie, 20));
                    pst.setString(5, tipo);
                    pst.setString(6, fit(PallasUtil.txt(rs, "endereco_cli"), 80));
                    pst.setString(7, fit(PallasUtil.txt(rs, "num_end_cli"), 10));
                    pst.setString(8, fit(PallasUtil.txt(rs, "bairro_cli"), 45));
                    pst.setString(9, fit(extrairNumeros(rs.getString("cep_cli")), 20));
                    pst.setString(10, limparTelefone(rs.getString("tel_cli"), 14));
                    pst.setString(11, limparTelefone(rs.getString("tel_cli1"), 14));
                    pst.setString(12, fit(PallasUtil.txt(rs, "email_cli"), 80));
                    pst.setString(13, obs);
                    pst.setString(14, rs.getInt("ativo_cli") == 1 ? "1" : "0");

                    int[] ce = resolverCidade(PallasUtil.txt(rs, "cod_municipio_cli"),
                        new HashMap<Integer, String[]>(), mapaCidade, cidadeDef, estadoDef);
                    if (ce[0] == cidadeDef) ce = porNome(rs, mapaCidade, cidadeDef, estadoDef);
                    pst.setInt(15, ce[0]);
                    pst.setInt(16, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) mapa.put(cod, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PallasFornecedorStep] cod_cli=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod_cli=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente (fornecedor): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[PallasFornecedorStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Resolve cidade pelo NOME quando o IBGE não veio (MEDIDO: só 5 dos 211 têm IBGE). */
    private static int[] porNome(ResultSet rs, Map<Integer, int[]> mapaCidade,
                                 int cidadeDef, int estadoDef) {
        String nome = PallasUtil.txt(rs, "cidade_cli");
        String uf   = PallasUtil.txt(rs, "estado_cli");
        if (nome.isEmpty()) return new int[]{ cidadeDef, estadoDef };
        Map<Integer, String[]> umMunicipio = new HashMap<Integer, String[]>();
        umMunicipio.put(0, new String[]{ "0", nome, uf });
        return resolverCidade("0", umMunicipio, mapaCidade, cidadeDef, estadoDef);
    }

    /**
     * Observação: o que o LC não tem campo para guardar. O complemento do endereço e os
     * telefones 2 e 3 (10 cadastros na base de referência) entram aqui — nunca o telefone
     * principal, que vai no campo próprio (CONTRATO §5).
     */
    private static String montarObs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String comp = PallasUtil.txt(rs, "comp_cli");
        String tel2 = PallasUtil.txt(rs, "tel_cli2");
        String tel3 = PallasUtil.txt(rs, "tel_cli3");
        String im   = PallasUtil.txt(rs, "im_cli");
        String obs  = PallasUtil.txt(rs, "obs_cli");
        if (!comp.isEmpty()) sb.append("COMPLEMENTO: ").append(comp).append(" | ");
        if (!tel2.isEmpty()) sb.append("TEL2: ").append(tel2).append(" | ");
        if (!tel3.isEmpty()) sb.append("TEL3: ").append(tel3).append(" | ");
        if (!im.isEmpty())   sb.append("INSC MUNICIPAL: ").append(im).append(" | ");
        if (!obs.isEmpty())  sb.append(obs);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback PallasFornecedorStep");
    }
}
