package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * RESULTH PRODUTO.CODCEST (distinct, 7 dígitos) → lc_sistemas.cest.
 * Espelha o bloco CEST do .txt (cest, ncm '00000000', descricao vazia).
 */
public class ResulthCestStep extends ResulthStepBase {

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
            rs = st.executeQuery("SELECT DISTINCT CODCEST FROM PRODUTO WHERE CHAR_LENGTH(TRIM(CODCEST)) = 7");
            while (rs.next()) {
                String c = digits(sCol(rs, "CODCEST"));
                if (c.length() == 7) cests.add(c);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO.CODCEST: " + e.getMessage(), e);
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
