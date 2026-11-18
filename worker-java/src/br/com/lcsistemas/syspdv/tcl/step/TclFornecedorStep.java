package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TCL ERP ({@code tclerp.fornecedor} + {@code pessoa} + endereço/documento) →
 * {@code lc_sistemas.fornecedor}. 42 fornecedores na base medida em 18/11/2026.
 *
 * <p><b>A chave é o {@code fornecedor.ID}, não o {@code pessoa.ID}.</b> Medido na base real:
 * {@code fornecedor_produto.ID_FORNECEDOR} e {@code fin_lancamento_pagar.ID_FORNECEDOR}
 * apontam os dois para {@code fornecedor.ID}, e {@code fornecedor.ID} <b>nunca</b> coincide
 * com o {@code ID_PESSOA} correspondente (1→3, 2→8, 3→11, ...). Guardar o mapa por pessoa
 * faria o título casar por número e errar de entidade — foi assim que o LSI NS GESTOR foi a
 * produção com o título no fornecedor errado.
 *
 * <p>Telefone vai no campo próprio ({@code fone}), não só na obs como o script do setor faz.
 */
public class TclFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = 3", "reset AI fornecedor");

        Map<Integer, int[]> cidades = carregarMapaCidade(my, getNome());
        int cidadePadrao = ctx.getConfig().getCidadeDefaultId();
        int estadoPadrao = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT f.ID AS cod, p.NOME, p.TIPO, p.EMAIL, p.SITE, "
                + "       j.CNPJ, j.INSCRICAO_ESTADUAL, fi.CPF, fi.RG, "
                + "       e.LOGRADOURO, e.NUMERO, e.BAIRRO, e.CEP, e.FONE, e.MUNICIPIO_IBGE "
                + "FROM tclerp.fornecedor f "
                + "INNER JOIN tclerp.pessoa p ON p.ID = f.ID_PESSOA "
                + "LEFT JOIN tclerp.pessoa_juridica j ON j.ID_PESSOA = p.ID "
                + "LEFT JOIN tclerp.pessoa_fisica  fi ON fi.ID_PESSOA = p.ID "
                + "LEFT JOIN tclerp.pessoa_endereco e ON e.ID = ("
                + "    SELECT ee.ID FROM tclerp.pessoa_endereco ee WHERE ee.ID_PESSOA = p.ID "
                + "    ORDER BY ee.PRINCIPAL DESC, ee.ID LIMIT 1) "
                + "ORDER BY f.ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(id_empresa, id_estado, id_cidade, "
                + "id_planocontas, tipo, nome, razao_social, cnpj_cpf, ie, endereco, numero, "
                + "bairro, cep, fone, fax, email_site, obs, ativo) "
                + "VALUES (1,?,?,NULL,?,?,?,?,?,?,?,?,?,?,'',?,?,'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    cod  = rs.getInt("cod");
                String nome = fit(octets(rs, "NOME"), 80).trim();
                if (nome.isEmpty()) { ign++; continue; }

                String tipo  = s(rs.getString("TIPO"));
                boolean pj   = "J".equalsIgnoreCase(tipo);
                String cnpj  = s(rs.getString("CNPJ"));
                String cpf   = s(rs.getString("CPF"));
                String doc   = !cnpj.isEmpty() ? cnpj : cpf;
                String ie    = s(rs.getString("INSCRICAO_ESTADUAL"));
                if (ie.isEmpty()) ie = s(rs.getString("RG"));
                String email = s(rs.getString("EMAIL"));
                if (email.isEmpty()) email = s(rs.getString("SITE"));

                int ibge = rs.getInt("MUNICIPIO_IBGE");
                int[] cid = cidades.get(ibge);
                int idCidade = cid != null ? cid[0] : cidadePadrao;
                int idEstado = cid != null ? cid[1] : estadoPadrao;

                try {
                    pst.setInt(1, idEstado);
                    pst.setInt(2, idCidade);
                    pst.setString(3, pj ? "J" : "F");
                    pst.setString(4, nome);
                    pst.setString(5, pj ? nome : "");
                    pst.setString(6, fit(extrairNumeros(doc), 19));
                    pst.setString(7, fit(ie, 20));
                    pst.setString(8, fit(octets(rs, "LOGRADOURO"), 80));
                    pst.setString(9, fit(s(rs.getString("NUMERO")), 10));
                    pst.setString(10, fit(octets(rs, "BAIRRO"), 45));
                    pst.setString(11, fit(extrairNumeros(s(rs.getString("CEP"))), 20));
                    pst.setString(12, limparTelefone(s(rs.getString("FONE")), 14));
                    pst.setString(13, fit(email, 80));
                    pst.setString(14, "MIGRACAO TCL · codigo de origem " + cod);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TclFornecedorStep] fornecedor=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor cod=" + cod + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedor/pessoa: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFornecedorTcl", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2",
            "rollback TclFornecedorStep");
    }
}
