package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * HIPER (SQL Server dbo.ncm.codigo_cest) → lc_sistemas.cest
 *
 * <p>SCRIPT.txt (linhas 98-112): distinct codigo_cest de hiper.ncm, só length=7 e &gt; 0.
 * ncm='00000000', descricao=''. O produto resolve id_cest via
 * {@code produto.id_ncm = hiper.ncm.id_ncm} depois {@code cest.cest = hiper.ncm.codigo_cest}.
 * Monta ctx["mapaCestHiper"]: hiper.ncm.id_ncm (código COM pontos) → cest.id.
 */
public class HiperCestStep extends StepBase {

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
            rs = st.executeQuery(
                "SELECT DISTINCT CAST(codigo_cest AS VARCHAR(20)) AS codigo_cest FROM dbo.ncm WHERE codigo_cest IS NOT NULL");
            pst = my.prepareStatement("INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String cest = raw.trim().replaceAll("[^0-9]", "");
                if (cest.length() != 7 || "0000000".equals(cest)) continue;
                if (!vistos.add(cest)) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ncm.codigo_cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // cest(7 díg) → cest.id
        Map<String, Integer> cestByCod = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) cestByCod.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[HiperCestStep] cestByCod: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // hiper.ncm.id_ncm (código com pontos) → cest.id (via codigo_cest)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery(
                "SELECT CAST(id_ncm AS VARCHAR(30)) AS id_ncm, CAST(codigo_cest AS VARCHAR(20)) AS codigo_cest " +
                "FROM dbo.ncm WHERE codigo_cest IS NOT NULL");
            while (rg.next()) {
                String idNcm = rg.getString(1);
                String cest = rg.getString(2) == null ? "" : rg.getString(2).trim().replaceAll("[^0-9]", "");
                Integer cestId = cestByCod.get(cest);
                if (idNcm != null && cestId != null) mapa.put(idNcm.trim(), cestId);
            }
        } catch (SQLException e) { LOG.warning("[HiperCestStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCestHiper", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback HiperCestStep");
    }
}
