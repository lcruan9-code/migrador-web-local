package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * SIEF PRODUTOS.GRUPO (distinct UPPER, exceto 'GERAL'/'DIVERSOS'/'PADRAO') → lc_sistemas.categoria.
 * Espelha o bloco CATEGORIA do SCRIPT.txt.
 *
 * <p>Colunas do INSERT conferidas em banco_novo.sql: categoria
 * (nome, comissao, pode_gourmet, datahora_alteracao, ativo).
 */
public class SiefCategoriaStep extends SiefStepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        Set<String> nomes = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT GRUPO FROM PRODUTOS");
            while (rs.next()) {
                String d = sCol(rs, "GRUPO").toUpperCase();
                if (d.length() >= 1 && !d.equals("GERAL") && !d.equals("DIVERSOS") && !d.equals("PADRAO"))
                    nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.GRUPO: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try { pst.setString(1, fit(n, 45)); pst.setString(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "categoria " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback CategoriaStep");
    }
}
