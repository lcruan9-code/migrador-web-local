package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * EXCEL — pré-carrega os mapas de CST do destino (lc_sistemas.cst).
 *
 * <p>Não insere dados. Constrói em ctx (consumidos pelo ExcelProdutoStep):
 * <ul>
 *   <li>mapaCstA: codigotributario → id  (tabela='A', Regime Normal)</li>
 *   <li>mapaCstB: codigotributario → id  (tabela='B', Simples Nacional)</li>
 *   <li>mapaCfopExcel: codigocfop → id — para quando a planilha traz o CFOP e o produto
 *       precisa apontar para o CFOP certo do LC, e não para o padrão 289/355.</li>
 * </ul>
 * Espelha o LinkProCstCfopStep.
 */
public class ExcelCstCfopStep extends StepBase {

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCstA = new HashMap<>();
        Map<String, Integer> mapaCstB = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                int id = rs.getInt(1);
                String cod = rs.getString(2);
                String tab = rs.getString(3);
                if (cod == null) continue;
                cod = cod.trim();
                if ("A".equalsIgnoreCase(tab))      mapaCstA.put(cod, id);
                else if ("B".equalsIgnoreCase(tab)) mapaCstB.put(cod, id);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        Map<String, Integer> mapaCfop = new HashMap<>();
        st = null; rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigocfop FROM lc_sistemas.cfop");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod == null) continue;
                cod = cod.trim().replaceAll("[^0-9]", "");
                if (!cod.isEmpty()) mapaCfop.putIfAbsent(cod, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelCstCfopStep] lendo lc_sistemas.cfop: " + e.getMessage());
        } finally { close(rs); close(st); }

        ctx.put("mapaCstA", mapaCstA);
        ctx.put("mapaCstB", mapaCstB);
        ctx.put("mapaCfopExcel", mapaCfop);
        LOG.info("[ExcelCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size()
            + " CFOP=" + mapaCfop.size());
        contarInseridos(ctx, 0);
    }
}
