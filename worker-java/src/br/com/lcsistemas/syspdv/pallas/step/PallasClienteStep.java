package br.com.lcsistemas.syspdv.pallas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * PALLAS ({@code cliente} com {@code cliente_cli = 1}) → {@code lc_sistemas.cliente}
 *
 * <p>MEDIDO em 03/12/2026 na base KEROBIS: dos 211 cadastros, <b>63 são cliente</b> (62 só
 * cliente e 1 que também é funcionário), 134 são fornecedor e 14 são <b>só funcionário</b>.
 *
 * <p><b>Os 14 só-funcionário não entram</b> — decisão do operador em 03/12/2026: o LC não
 * tem cadastro de funcionário nesta migração e jogá-los na carteira de clientes mistura a
 * folha com a clientela. Quem é funcionário <i>e</i> cliente entra, porque compra na loja.
 *
 * <p>Nenhum "CONSUMIDOR FINAL"/"BALCÃO" na base — a busca por esses nomes deu zero, mas o
 * filtro fica, que é regra de toda migração (CONTRATO §5).
 *
 * <p><b>Endereço.</b> O IBGE ({@code cod_municipio_cli}) só está preenchido em <b>5</b> dos
 * 211; a cidade real vem por nome em 130 e 76 não têm cidade nenhuma. Por isso a resolução
 * tenta o IBGE e, falhando, o nome + UF, antes de cair no padrão escolhido no portal.
 * A tabela {@code cliente_endereco} (endereços extras de entrega) <b>não</b> entra: o LC tem
 * um segundo endereço, mas ele é do cadastro, não uma lista de entregas.
 */
public class PallasClienteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaClientePallas";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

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
                + "estado_cli, cod_municipio_cli, obs_cli, ativo_cli, dt_nasci_cli, "
                + "dt_cad_cli, limite_cred_cli, sexo, estado_civil, nome_pai, nome_mae "
                + "FROM cliente WHERE cliente_cli = 1 "
                + "AND CHAR_LENGTH(TRIM(COALESCE(nome_cli,''))) >= 1 "
                + "AND UPPER(TRIM(nome_cli)) NOT IN "
                + "('CONSUMIDOR','CONSUMIDOR FINAL','BALCAO','BALCÃO','A VISTA','AVISTA','CLIENTE BALCAO')");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(nome, razao_social, cpf_cnpj, ie, ie_indicador, "
                + "rg, im, tipo, endereco, numero, referencia, bairro, cep, "
                + "telefone, tel_comercial, fax, email_adi, obs, ativo, limite_credito, "
                + "nascimento_adi, sexo_adi, estcivil_adi, pai_adi, mae_adi, data_cadastro, "
                + "id_cidade, id_estado, id_cidade2, id_estado2, id_pais, id_empresa, id_clientecanal) "
                + "VALUES (?,?,?,?,?, ?,?,?, ?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?,?,?,?, "
                + "?,?,?,?," + ID_PAIS + "," + ID_EMPRESA + ",0)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cod  = PallasUtil.s(rs.getString("cod_cli"));
                String nome = PallasUtil.s(rs.getString("nome_cli"));
                if (nome.isEmpty()) { ign++; continue; }

                String doc  = extrairNumeros(rs.getString("cpf_cli"));
                int pfpj    = rs.getInt("fisica_juridica_cli");
                String tipo = PallasEntidade.tipoPorDocumento(doc, pfpj);
                // mesma regra do fornecedor: em PJ o rg_cli é a inscrição estadual
                String rgBruto = PallasUtil.txt(rs, "rg_cli");
                String ie = "J".equals(tipo) ? rgBruto : "";
                String rg = "J".equals(tipo) ? ""      : rgBruto;

                int[] ce = resolverCidade(PallasUtil.txt(rs, "cod_municipio_cli"),
                    new HashMap<Integer, String[]>(), mapaCidade, cidadeDef, estadoDef);
                if (ce[0] == cidadeDef) ce = porNome(rs, mapaCidade, cidadeDef, estadoDef);

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(PallasUtil.txt(rs, "razao_social_cli"), 80));
                    pst.setString(3, fit(doc, 19));
                    pst.setString(4, fit(ie, 20));
                    pst.setString(5, indicadorIe(null, ie, tipo));
                    pst.setString(6, fit(rg, 17));
                    pst.setString(7, fit(PallasUtil.txt(rs, "im_cli"), 20));
                    pst.setString(8, tipo);
                    pst.setString(9, fit(PallasUtil.txt(rs, "endereco_cli"), 80));
                    pst.setString(10, fit(PallasUtil.txt(rs, "num_end_cli"), 10));
                    pst.setString(11, fit(PallasUtil.txt(rs, "comp_cli"), 80));
                    pst.setString(12, fit(PallasUtil.txt(rs, "bairro_cli"), 45));
                    pst.setString(13, fit(extrairNumeros(rs.getString("cep_cli")), 15));
                    pst.setString(14, limparTelefone(rs.getString("tel_cli"), 14));
                    pst.setString(15, fit(limparTelefone(rs.getString("tel_cli1"), 14), 25));
                    pst.setString(16, limparTelefone(rs.getString("tel_cli2"), 14));
                    pst.setString(17, fit(PallasUtil.txt(rs, "email_cli"), 100));
                    pst.setString(18, fit(montarObs(rs), 100));
                    pst.setString(19, rs.getInt("ativo_cli") == 1 ? "1" : "0");
                    pst.setDouble(20, PallasUtil.clamp(rs.getDouble("limite_cred_cli")));

                    Date nasc = PallasUtil.safeGetDate(rs, "dt_nasci_cli");
                    if (nasc != null) pst.setDate(21, nasc); else pst.setNull(21, Types.DATE);
                    pst.setString(22, fit(PallasUtil.txt(rs, "sexo"), 15));
                    pst.setString(23, fit(PallasUtil.txt(rs, "estado_civil"), 15));
                    pst.setString(24, fit(PallasUtil.txt(rs, "nome_pai"), 100));
                    pst.setString(25, fit(PallasUtil.txt(rs, "nome_mae"), 100));
                    Date cad = PallasUtil.safeGetDate(rs, "dt_cad_cli");
                    if (cad != null) pst.setDate(26, cad); else pst.setNull(26, Types.DATE);

                    pst.setInt(27, ce[0]);
                    pst.setInt(28, ce[1]);
                    pst.setInt(29, ce[0]);
                    pst.setInt(30, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) mapa.put(cod, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PallasClienteStep] cod_cli=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente cod_cli=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[PallasClienteStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Cidade pelo NOME quando o IBGE não veio (MEDIDO: só 5 dos 211 têm IBGE). */
    private static int[] porNome(ResultSet rs, Map<Integer, int[]> mapaCidade,
                                 int cidadeDef, int estadoDef) {
        String nome = PallasUtil.txt(rs, "cidade_cli");
        String uf   = PallasUtil.txt(rs, "estado_cli");
        if (nome.isEmpty()) return new int[]{ cidadeDef, estadoDef };
        Map<Integer, String[]> umMunicipio = new HashMap<Integer, String[]>();
        umMunicipio.put(0, new String[]{ "0", nome, uf });
        return resolverCidade("0", umMunicipio, mapaCidade, cidadeDef, estadoDef);
    }

    /** Só o que não tem campo próprio no LC. O telefone principal nunca vem para cá. */
    private static String montarObs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String tel3 = PallasUtil.txt(rs, "tel_cli3");
        String obs  = PallasUtil.txt(rs, "obs_cli");
        if (!tel3.isEmpty()) sb.append("TEL3: ").append(tel3).append(" | ");
        if (!obs.isEmpty())  sb.append(obs);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
            "rollback PallasClienteStep");
    }
}
