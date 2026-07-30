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
 * RM SISTEMAS (SQL Server dbo.tab_estoque.ncmshestoque) → lc_sistemas.ncm
 *
 * <p>SCRIPT RM: distinct de tab_estoque.ncmshestoque onde &gt; 0 e &lt;&gt; ''.
 * insert ncm(codigo, ...) = (ncmshestoque, '', '', 0,0,0,0, null, null, '', '', 1).
 * Monta ctx["mapaNcmRm"]: ncmshestoque(normalizado) → ncm.id.
 */
public class RmNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    /** Normaliza o NCM: trim + remove um eventual sufixo decimal (".0"). Mantém o valor cru (o SCRIPT não pad). */
    static String norm(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("\\.0+$", "").replaceAll("[^0-9]", "");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CAST(ncmshestoque AS VARCHAR(30)) AS c FROM dbo.tab_estoque WHERE ncmshestoque IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String ncm = norm(rs.getString(1));
                if (ncm.isEmpty()) continue;
                if (Long.parseLong(zeroSe(ncm)) <= 0) continue;
                if (!vistos.add(ncm)) continue;
                pst.setString(1, fit(ncm, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_estoque.ncmshestoque: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[RmNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaNcmRm", mapa);
        contarInseridos(ctx, ins);
    }

    private static String zeroSe(String s) { return s == null || s.isEmpty() ? "0" : s; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback RmNcmStep");
    }
}
