package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * CMM SISTEMAS (SQL Server dbo.Produtos.CEST) → lc_sistemas.cest
 *
 * <p>SCRIPT (linhas 107-123): CORREÇÃO primeiro — CEST com 6 dígitos ganha um '0' à
 * esquerda (fica com 7). Depois distinct onde {@code length(cest)=7 and cest>0}.
 * insert cest(cest, ncm, descricao) = (cest, '00000000', '').
 * Monta ctx["mapaCestCmm"]: CEST(normalizado) → cest.id.
 */
public class CmmCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    /** Correção do SCRIPT: 6 dígitos → prefixa '0' (fica com 7). Mantém o resto como está. */
    static String corrigir(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        if (v.length() == 6) return "0" + v;
        return v;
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
            rs = st.executeQuery("SELECT DISTINCT CEST FROM dbo.Produtos WHERE CEST IS NOT NULL");
            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String cest = corrigir(rs.getString(1));
                if (cest.length() != 7) continue;
                long v; try { v = Long.parseLong(cest); } catch (NumberFormatException e) { continue; }
                if (v <= 0) continue;
                if (!vistos.add(cest)) continue;
                pst.setString(1, fit(cest, 9));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Produtos.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[CmmCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaCestCmm", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback CmmCestStep");
    }
}
