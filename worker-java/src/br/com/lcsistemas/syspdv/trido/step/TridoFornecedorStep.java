package br.com.lcsistemas.syspdv.trido.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;

/**
 * TRIDO (Postgres public.fornecedores) → lc_sistemas.fornecedor
 * Cidade resolvida por nome+UF (abreviação ou nome). Sem mapa downstream (TRIDO não tem pagar).
 */
public class TridoFornecedorStep extends StepBase {

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > 2");

        TridoCidadeResolver cidades = TridoCidadeResolver.carregar(
            my, ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT razaosocial, nomefantasia, cnpj, ie, cep, logr, num, bair, uf, cidade " +
                "FROM public.fornecedores WHERE length(trim(razaosocial)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(" +
                "razao_social, nome, cnpj_cpf, ie, cep, endereco, numero, bairro, " +
                "id_cidade, id_estado, id_empresa) VALUES (?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String razao = s(rs.getString("razaosocial"));
                if (razao.isEmpty()) continue;
                String fant   = s(rs.getString("nomefantasia"));
                String cnpj   = s(rs.getString("cnpj"));
                String ie     = s(rs.getString("ie"));
                String cep    = s(rs.getString("cep"));
                String logr   = s(rs.getString("logr"));
                String num    = s(rs.getString("num"));
                String bair   = s(rs.getString("bair"));
                String uf     = s(rs.getString("uf"));
                String cidade = s(rs.getString("cidade"));

                int[] ce = cidades.resolve(cidade, uf);

                try {
                    pst.setString(1, fit(razao, 80));
                    pst.setString(2, fit(fant, 80));
                    pst.setString(3, fit(cnpj, 19));
                    pst.setString(4, fit(ie, 20));
                    pst.setString(5, fit(cep, 20));
                    pst.setString(6, fit(logr, 80));
                    pst.setString(7, fit(num, 10));
                    pst.setString(8, fit(bair, 45));
                    pst.setInt(9, ce[0]);
                    pst.setInt(10, ce[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TridoFornecedorStep] " + razao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor '" + razao + "' → " + e.getMessage());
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fornecedor WHERE id > 2", "rollback TridoFornecedorStep");
    }
}
