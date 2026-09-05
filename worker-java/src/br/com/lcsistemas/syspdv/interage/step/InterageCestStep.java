package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * INTERAGE (Firebird TABPRO.cest) → lc_sistemas.cest
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 107-121): CORREÇÃO — trim + remove '.', ',',
 * 'null', 'N', '-', ' ', ';', 'a' (generalizado para não-dígito); preenche '0' à esquerda
 * se sobrar 6 dígitos; só cest com 7 dígitos e diferente de '0000000'. Monta
 * {@code ctx.mapaCest}: cest(7 díg) → cest.id.
 */
public class InterageCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CEST FROM TABPRO WHERE CEST IS NOT NULL");
            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String cest = InterageNcmStep.limpar(rs.getString(1));
                if (cest.length() == 6) cest = "0" + cest;
                if (cest.length() != 7 || "0000000".equals(cest)) continue;
                if (!vistos.add(cest)) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABPRO.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[InterageCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback InterageCestStep");
    }
}
