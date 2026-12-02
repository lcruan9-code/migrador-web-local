package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.ncm
 * Lê NCMs de PRODUTO.NCM (limpa pontos; só os de 8 dígitos).
 */
public class AgilizeNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery("SELECT DISTINCT NCM FROM PRODUTO WHERE NCM IS NOT NULL AND CHAR_LENGTH(TRIM(NCM)) >= 4");
            pst = my.prepareStatement(
                "INSERT IGNORE INTO lc_sistemas.ncm(codigo, descricao, ativo) VALUES (?,?,1)");
            while (rs.next()) {
                String ncm = rs.getString(1);
                if (ncm == null) continue;
                ncm = ncm.trim().replaceAll("[^0-9]", "");
                if (ncm.length() != 8) continue;
                pst.setString(1, ncm); pst.setString(2, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO.NCM: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rsMy.next()) mapa.put(rsMy.getString(2).trim(), rsMy.getInt(1));
        } catch (SQLException e) { LOG.warning("[AgilizeNcmStep] mapa: " + e.getMessage()); }
        finally { close(rsMy); close(stMy); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }
}
