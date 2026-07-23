package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * E-Trade/VR System (SQL Server dbo.Cest) → lc_sistemas.cest
 * Produto.CEST é GUID → Cest.Ide. Monta ctx["vrMapaCest"]: Cest.Ide(GUID) → cest.id (via código).
 */
public class VrSystemCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT Codigo, CAST(NCM AS VARCHAR(20)) AS ncm FROM dbo.Cest WHERE Codigo IS NOT NULL");
            pst = my.prepareStatement("INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, '')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String cest = fit(rs.getString(1), 10).replaceAll("[^0-9]", "");
                if (cest.isEmpty() || !vistos.add(cest)) continue;
                String ncm = (rs.getString(2) == null ? "" : rs.getString(2)).replaceAll("[^0-9]", "");
                if (ncm.length() != 8) ncm = "00000000";
                pst.setString(1, cest);
                pst.setString(2, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // cest código → id
        Map<String, Integer> cestByCod = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) cestByCod.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[VrSystemCestStep] cestByCod: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // Cest.Ide(GUID) → cest.id (via código)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT Ide, Codigo FROM dbo.Cest WHERE Codigo IS NOT NULL");
            while (rg.next()) {
                String ide = rg.getString(1);
                String cod = fit(rg.getString(2), 10).replaceAll("[^0-9]", "");
                Integer id = cestByCod.get(cod);
                if (ide != null && id != null) mapa.put(ide.trim().toUpperCase(), id);
            }
        } catch (SQLException e) { LOG.warning("[VrSystemCestStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("vrMapaCest", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback VrSystemCestStep");
    }
}
