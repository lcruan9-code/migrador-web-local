package br.com.lcsistemas.syspdv.gigatron.step;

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
 * GIGATRON ({@code PESSOAS} com {@code FLAG_FORNECEDOR = 1}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>São apenas 7 nesta base — 3 só fornecedor e 4 que também são cliente. Os 4 entram nas
 * duas tabelas, que é como o LC trabalha: cliente e fornecedor são cadastros separados.
 *
 * <p><b>A tabela {@code fornecedor} do LC não tem {@code complemento} nem {@code id_pais}.</b>
 * O complemento vai junto do ponto de referência, dentro da {@code obs}.
 */
public class GigatronFornecedorStep extends StepBase {

    /** Linhas fixas do LC na tabela fornecedor (contrato, seção 2). */
    private static final int FIXAS = 2;

    /** Chave do mapa COD_PESSOA → fornecedor.id. */
    static final String MAPA = "mapaFornecedorGigatron";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        int cidadeDefault = ctx.getConfig().getCidadeDefaultId();
        int estadoDefault = ctx.getConfig().getEstadoDefaultId();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, ign = 0, err = 0, semNome = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(GigatronPessoas.sql("p.FLAG_FORNECEDOR = 1"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
              + "nome, razao_social, cnpj_cpf, ie, tipo, "
              + "endereco, numero, bairro, cep, fone, fax, email_site, obs, "
              + "id_cidade, id_estado, ativo, id_empresa) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'1'," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer cod = toIntOrNull(rs.getString("COD_PESSOA"));
                if (cod == null) { ign++; continue; }

                String razao    = octets(rs, "RAZAO_SOCIAL");
                String fantasia = octets(rs, "NOME_FANTASIA");
                String nome     = fantasia.isEmpty() ? razao : fantasia;
                if (nome.isEmpty()) { semNome++; ign++; continue; }

                String documento = GigatronUtil.documento(octets(rs, "CNPJ_CPF"));
                String tipo = documento.length() == 14 ? "J" : "F";

                int idCidade = cidadeDefault, idEstado = estadoDefault;
                Integer ibge = toIntOrNull(octets(rs, "COD_MUNIC"));
                int[] par = ibge == null ? null : cidades.get(ibge);
                if (par != null) { idCidade = par[0]; idEstado = par[1]; }

                try {
                    int i = 1;
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(razao.isEmpty() ? nome : razao, 80));
                    pst.setString(i++, fit(documento, 19));
                    pst.setString(i++, fit(octets(rs, "INSCR_ESTADUAL"), 20));
                    pst.setString(i++, tipo);
                    pst.setString(i++, fit(octets(rs, "ENDERECO"), 80));
                    pst.setString(i++, fit(octets(rs, "NUMERO"), 10));
                    pst.setString(i++, fit(octets(rs, "BAIRRO"), 45));
                    pst.setString(i++, fit(GigatronClienteStep.cep(octets(rs, "CEP")), 20));
                    pst.setString(i++, limparTelefone(octets(rs, "TELEFONE"), 14));
                    pst.setString(i++, limparTelefone(octets(rs, "FAX"), 14));
                    pst.setString(i++, fit(octets(rs, "EMAIL"), 80));
                    pst.setString(i++, observacao(rs));
                    pst.setInt(i++, idCidade);
                    pst.setInt(i++, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] pessoa=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + cod + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + GigatronClienteStep.TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        ctx.setMapaFornecedor(mapa);
        LOG.info("[" + getNome() + "] fornecedores=" + ins + " sem nome=" + semNome);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que não tem coluna própria no fornecedor do LC: observação, complemento e ponto. */
    private String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String obs = octets(rs, "OBS_PESSOA");
        String ref = GigatronPessoas.referencia(octets(rs, "COMPLEMENTO"),
                                                octets(rs, "PONTO_REFERENCIA"));
        if (!obs.isEmpty()) sb.append(obs);
        if (!ref.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(ref);
        }
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXAS,
                   "rollback GigatronFornecedorStep");
    }
}
