package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SGA SISTEMAS (Firebird PRODUTOS.CEST) → lc_sistemas.cest
 *
 * <p>SCRIPT: distinct de PRODUTOS.CEST onde {@code length(cest)=7 and cest>0}.
 * insert cest(cest, ncm, descricao) = (cest, '00000000', '').
 * Monta ctx.setMapaCest(): CEST(normalizado) → cest.id.
 */
public class SgaCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    static String norm(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("[^0-9]", "");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CEST FROM PRODUTOS WHERE CEST IS NOT NULL");
            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null || raw.trim().length() != 7) continue;
                String cest = norm(raw);
                if (cest.length() != 7) continue;
                if (Long.parseLong(cest) <= 0) continue;
                if (!vistos.add(cest)) continue;
                pst.setString(1, fit(cest, 9));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[SgaCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback SgaCestStep");
    }
}
