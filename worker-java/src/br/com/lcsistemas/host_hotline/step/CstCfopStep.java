package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE — Pre-carrega mapas de CST/CFOP do H2 para uso no ProdutoStep.
 *
 * Nao insere dados. Nao le do banco de origem (sem tabela TRIBUTACAO no host).
 * Constroi:
 *   - mapaCstA: codigotributario -> id (tabela='A', Regime Normal)
 *   - mapaCstB: codigotributario -> id (tabela='B', Simples Nacional)
 *
 * O ProdutoStep resolve cst/cfop usando produtos.cst (NORMAL) e produtos.csosn (SIMPLES).
 */
public class CstCfopStep extends StepBase {

    @Override
    public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCstA = new HashMap<String, Integer>();
        Map<String, Integer> mapaCstB = new HashMap<String, Integer>();
        Statement stMy = null;
        ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rsMy.next()) {
                int    id  = rsMy.getInt(1);
                String cod = rsMy.getString(2);
                String tab = rsMy.getString(3);
                if ("A".equals(tab)) mapaCstA.put(cod, id);
                else if ("B".equals(tab)) mapaCstB.put(cod, id);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rsMy); close(stMy); }

        ctx.put("mapaCstA", mapaCstA);
        ctx.put("mapaCstB", mapaCstB);

        LOG.info("[CstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }
}
