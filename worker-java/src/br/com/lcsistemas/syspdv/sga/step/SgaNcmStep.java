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
 * SGA SISTEMAS (Firebird PRODUTOS.CFNCM) → lc_sistemas.ncm
 *
 * <p>SCRIPT: distinct de PRODUTOS.CFNCM onde {@code length(cfncm)=8 and cfncm>0}.
 * insert ncm(codigo, ...) = (cfncm, '', '', 0,0,0,0, null, null, '', '', 1).
 * Monta ctx.setMapaNcm(): CFNCM(normalizado) → ncm.id.
 */
public class SgaNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    static String norm(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("[^0-9]", "");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CFNCM FROM PRODUTOS WHERE CFNCM IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null || raw.trim().length() != 8) continue;
                String ncm = norm(raw);
                if (ncm.length() != 8) continue;
                if (Long.parseLong(ncm) <= 0) continue;
                if (!vistos.add(ncm)) continue;
                pst.setString(1, fit(ncm, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CFNCM: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[SgaNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback SgaNcmStep");
    }
}
