package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.cest
 * Lê CESTs de PRODUTO.CEST (limpa pontos; só os de 7 dígitos).
 * OBS: coluna destino é `cest` (não `cod_cest`).
 */
public class AgilizeCestStep extends StepBase {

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
                "INSERT IGNORE INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            while (rs.next()) {
                String cest = rs.getString(1);
                if (cest == null) continue;
                cest = cest.trim().replaceAll("[^0-9]","");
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
        } catch (SQLException e) { LOG.warning("[AgilizeCestStep] mapa: " + e.getMessage()); }
        finally { close(rsMy); close(stMy); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }
}
