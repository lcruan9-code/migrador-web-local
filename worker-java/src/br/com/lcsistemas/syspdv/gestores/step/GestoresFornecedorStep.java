package br.com.lcsistemas.syspdv.gestores.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;

/**
 * GESTORES (Postgres public.pes_pessoa WHERE tipo='F') → lc_sistemas.fornecedor
 * Resolve cidade por nome+UF. (GESTORES não tem contas a pagar → sem mapa downstream.)
 */
public class GestoresFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        GestoresCidadeResolver cidades = GestoresCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(GestoresClienteStep.selectPessoa(true));   // tipo='F'
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "nome, razao_social, endereco, cnpj_cpf, numero, fone, cep, bairro, " +
                "id_cidade, id_estado, id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String razao = rs.getString("razao_social");
                if (razao == null || razao.trim().isEmpty()) continue;
                String fantasia = s(rs.getString("fantasia"));
                String pessoa   = s(rs.getString("pessoa"));
                String endereco = s(rs.getString("endereco"));
                String bairro   = s(rs.getString("bairro"));
                String cep      = s(rs.getString("cep"));
                String cidade   = s(rs.getString("cidade"));
                String uf       = s(rs.getString("uf"));
                String numero   = s(rs.getString("numero"));
                String tel      = s(rs.getString("num_tel"));
                String cpf      = s(rs.getString("cpf"));
                String cnpj     = s(rs.getString("cnpj"));

                // PJ → cnpj; senão cpf; cai no que houver
                String doc = "J".equalsIgnoreCase(pessoa) ? (cnpj.isEmpty() ? cpf : cnpj)
                                                          : (cpf.isEmpty() ? cnpj : cpf);
                int[] ce = cidades.resolve(cidade, uf);

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(fantasia, 80));
                    pst.setString(3, fit(endereco, 80));
                    pst.setString(4, fit(doc, 19));
                    pst.setString(5, fit(numero, 10));
                    pst.setString(6, limparTelefone(tel, 14));
                    pst.setString(7, fit(cep, 20));
                    pst.setString(8, fit(bairro, 45));
                    pst.setInt(9, ce[0]);
                    pst.setInt(10, ce[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GestoresFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor '" + s(razao) + "' → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedores: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback GestoresFornecedorStep");
    }
}
