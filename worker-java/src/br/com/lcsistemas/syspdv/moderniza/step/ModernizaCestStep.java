package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * MODERNIZA (SQL Server dbo.produto.cest) → lc_sistemas.cest
 *
 * <p>SCRIPT MODERNIZA (linhas 169-182 do .txt): filtro {@code length(cest)=7 and cest>0}
 * (comprimento EXATO 7). Insere {@code (cest, '00000000', '')}. Monta
 * ctx["mapaCestModerniza"]: cest (normalizado) → cest.id.
 */
public class ModernizaCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    static String norm(String raw) {
        if (raw == null) return "";
        return raw.trim();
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
            rs = st.executeQuery("SELECT DISTINCT CAST(cest AS VARCHAR(20)) AS cest FROM dbo.produto WHERE cest IS NOT NULL");
            pst = my.prepareStatement("INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String cest = norm(rs.getString(1));
                if (cest.length() != 7) continue;
                long v;
                try { v = Long.parseLong(cest); } catch (NumberFormatException e) { continue; }
                if (v <= 0) continue;
                if (!vistos.add(cest)) continue;
                pst.setString(1, fit(cest, 9));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.produto.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ModernizaCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaCestModerniza", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback ModernizaCestStep");
    }
}
