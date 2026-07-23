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
 * EXCEL (campo "fabricante" dos registros) → lc_sistemas.fabricante
 *
 * <p>Insere os nomes distintos de fabricante (exceto os que são só número —
 * regex ^[0-9]+$) e monta o mapa nome(UPPER) → fabricante.id em ctx
 * ("mapaFabricanteExcel").
 */
public class ExcelFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistros");
        if (regs == null) regs = Collections.emptyList();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            for (Map<String, String> r : regs) {
                String nome = fit(ExcelValores.campo(r, "fabricante"), 150);
                if (nome.isEmpty()) continue;
                if (nome.matches("^[0-9]+$")) continue;   // fabricante só número
                String key = nome.toUpperCase();
                if (!vistos.add(key)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fabricante: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelFabricanteStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaFabricanteExcel", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback ExcelFabricanteStep");
    }
}
