package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LINK PRO — pré-carrega os mapas de CST do destino (lc_sistemas.cst).
 *
 * <p>Não insere dados. Constrói em ctx (consumidos pelo LinkProProdutoStep):
 * <ul>
 *   <li>mapaCstA: codigotributario → id  (tabela='A', Regime Normal)</li>
 *   <li>mapaCstB: codigotributario → id  (tabela='B', Simples Nacional)</li>
 * </ul>
 *
 * <p>Espelha o ArpaCstCfopStep. A resolução por linha (regime SIMPLES/NORMAL) é
 * feita no LinkProProdutoStep a partir de produto.sit_trib_icms_simples.
 */
public class LinkProCstCfopStep extends StepBase {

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

        ctx.put("mapaCstA", mapaCstA);
        ctx.put("mapaCstB", mapaCstB);
        LOG.info("[LinkProCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }
}
