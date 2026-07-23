package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GFIL CATEGORIAS (distinct UPPER(descricao), exceto 'DIVERSOS'/'GERAL') → lc_sistemas.categoria.
 * Espelha o bloco CATEGORIA do .txt.
 */
public class GfilCategoriaStep extends GfilStepBase {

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
            rs = st.executeQuery("SELECT DESCRICAO FROM CATEGORIAS");
            while (rs.next()) {
                String d = sCol(rs, "DESCRICAO").toUpperCase();
                if (d.length() >= 1 && !d.equals("DIVERSOS") && !d.equals("GERAL")) nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CATEGORIAS: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try { pst.setString(1, n); pst.setString(2, agora); pst.executeUpdate(); ins++; }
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
