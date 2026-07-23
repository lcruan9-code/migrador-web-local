package br.com.lcsistemas.syspdv.salepro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SALEPRO (Firebird) → lc_sistemas.cest
 * PRODUTO.CEST (7 dígitos). Coluna destino é `cest` (SCRIPT.txt: cest, ncm, descricao).
 */
public class SaleproCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery("SELECT DISTINCT CEST FROM PRODUTO WHERE CEST IS NOT NULL AND CHAR_LENGTH(TRIM(CEST)) >= 4");
            pst = my.prepareStatement(
                "INSERT IGNORE INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '0', '')");
            while (rs.next()) {
                String cest = rs.getString(1);
                if (cest == null) continue;
                cest = cest.trim().replaceAll("[^0-9]", "");
                if (cest.length() != 7) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rsMy.next()) { String c = rsMy.getString(2); if (c != null) mapa.put(c.trim(), rsMy.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[SaleproCestStep] mapa: " + e.getMessage()); }
        finally { close(rsMy); close(stMy); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }
}
