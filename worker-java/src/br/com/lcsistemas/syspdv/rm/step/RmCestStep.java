package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * RM SISTEMAS (SQL Server dbo.tab_estoque.cestestoque) → lc_sistemas.cest
 *
 * <p>SCRIPT RM: distinct de tab_estoque.cestestoque onde &gt; 0 e &lt;&gt; ''.
 * insert cest(cest, ncm, descricao) = (cestestoque, '00000000', '').
 * Monta ctx["mapaCestRm"]: cestestoque(normalizado) → cest.id.
 */
public class RmCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    /** Normaliza o CEST: trim + só dígitos (remove eventual sufixo decimal). */
    static String norm(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("\\.0+$", "").replaceAll("[^0-9]", "");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CAST(cestestoque AS VARCHAR(20)) AS cest FROM dbo.tab_estoque WHERE cestestoque IS NOT NULL");
            pst = my.prepareStatement("INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String cest = norm(rs.getString(1));
                if (cest.isEmpty()) continue;
                if (Long.parseLong(cest) <= 0) continue;
                if (!vistos.add(cest)) continue;
                pst.setString(1, fit(cest, 9));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_estoque.cestestoque: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[RmCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaCestRm", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback RmCestStep");
    }
}
