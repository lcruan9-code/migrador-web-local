package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;

import java.sql.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * EXCEL (campo "cest" dos registros) → lc_sistemas.cest
 *
 * <p>Distinct dos CEST (7 dígitos), insere (cest, ncm='00000000', descricao='')
 * e monta o mapa cest → id em ctx ("mapaCestExcel"). Espelha o LinkProCestStep.
 */
public class ExcelCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistros");
        if (regs == null) regs = Collections.emptyList();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<>();
            for (Map<String, String> r : regs) {
                String cest = ExcelValores.digits(ExcelValores.campo(r, "cest"));
                if (cest.length() != 7) continue;
                if (!vistos.add(cest)) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo CEST: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) mapa.put(rm.getString(2), rm.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[ExcelCestStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaCestExcel", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback ExcelCestStep");
    }
}
