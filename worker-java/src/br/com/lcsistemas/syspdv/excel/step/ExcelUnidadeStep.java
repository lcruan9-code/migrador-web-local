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
 * EXCEL (campo "unidade" dos registros) → lc_sistemas.unidade
 *
 * <p>Insere as unidades distintas que ainda não existem (preserva as 36 fixas,
 * inclui "UN" default) e monta o mapa descricao(UPPER) → unidade.id em ctx
 * ("mapaUnidadeExcel"). descricao limitada a 6 (>6 quebra a tela de produtos —
 * lição herdada do ARPA/Link PRO).
 */
public class ExcelUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    private static final int MAX_DESC = 6;

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistros");
        if (regs == null) regs = Collections.emptyList();

        // Unidades já existentes (não duplicar)
        Set<String> existentes = new HashSet<>();
        Statement se = null; ResultSet re = null;
        try {
            se = my.createStatement();
            re = se.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (re.next()) {
                String d = re.getString(1);
                if (d != null) existentes.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelUnidadeStep] existentes: " + e.getMessage());
        } finally { close(re); close(se); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, " +
                "datahora_alteracao, ativo) VALUES (?, ?, 1, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            for (Map<String, String> r : regs) {
                String desc = fit(ExcelValores.campo(r, "unidade"), MAX_DESC);
                if (desc.isEmpty()) continue;
                String key = desc.toUpperCase();
                if (existentes.contains(key) || !vistos.add(key)) continue;
                pst.setString(1, desc);
                pst.setString(2, desc);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        // descricao(UPPER) → id (inclui as fixas: UN, KG, ...)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelUnidadeStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaUnidadeExcel", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback ExcelUnidadeStep");
    }
}
