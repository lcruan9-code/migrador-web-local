package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GFIL PRODUTOS.CEST (distinct, padronizado a 7 dígitos) → lc_sistemas.cest.
 * Espelha o bloco CEST do .txt (padding 6→7 + insert dos CEST de 7 dígitos).
 * Coluna destino é {@code cest} (não cod_cest); ncm fica '00000000'.
 */
public class GfilCestStep extends GfilStepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        Set<String> cests = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CEST FROM PRODUTOS");
            while (rs.next()) {
                String c = padCest(sCol(rs, "CEST"));
                if (c.length() == 7 && numVal(c) > 0) cests.add(c);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            for (String c : cests) {
                try { pst.setString(1, c); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "cest " + c + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo cest: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback CestStep");
    }
}
