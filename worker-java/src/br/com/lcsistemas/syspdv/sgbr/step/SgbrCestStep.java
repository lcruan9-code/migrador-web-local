package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TESTOQUE.cest) → lc_sistemas.cest
 * Salva mapaCest: cest_7dig → id
 */
public class SgbrCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 1", "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT DISTINCT cest FROM TESTOQUE " +
                "WHERE cest IS NOT NULL AND CHAR_LENGTH(TRIM(cest)) = 7");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = rs.getString(1);
                if (cest == null) continue;
                cest = cest.trim();
                if (cest.length() != 7) continue;
                boolean apenasZero = true;
                for (char c : cest.toCharArray()) { if (c != '0') { apenasZero = false; break; } }
                if (apenasZero) continue;
                if (mapa.containsKey(cest)) continue;

                try {
                    pst.setString(1, cest);
                    pst.setString(2, "00000000");
                    pst.setString(3, "");
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cest, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.fine("[SgbrCestStep] " + cest + ": " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTOQUE.cest: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback SgbrCestStep");
    }
}
