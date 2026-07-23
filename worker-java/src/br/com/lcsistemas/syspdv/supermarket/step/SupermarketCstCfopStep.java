package br.com.lcsistemas.syspdv.supermarket.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SUPERMARKET — pré-carrega os mapas de CST do destino (lc_sistemas.cst) em memória.
 *
 * <p>Porte do {@code Sti3CstCfopStep}. A origem NÃO tem CST/CSOSN por produto; resolvemos
 * por REGIME do portal (padrão do projeto):
 * <ul>
 *   <li>SIMPLES → tabela 'B' (CSOSN) — código '102';</li>
 *   <li>NORMAL  → tabela 'A' (CST) — código '00'.</li>
 * </ul>
 * Regime confirmado do supermarket = SIMPLES NACIONAL (regra G4). A escolha por linha vai
 * no {@link SupermarketProdutoStep}. Aqui só carregamos os dois mapas.
 */
public class SupermarketCstCfopStep extends StepBase {

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCstA = new HashMap<>();
        Map<String, Integer> mapaCstB = new HashMap<>();

        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rsMy.next()) {
                int id = rsMy.getInt(1); String cod = rsMy.getString(2); String tab = rsMy.getString(3);
                if (cod == null) continue;
                cod = cod.trim();
                if ("A".equals(tab)) mapaCstA.put(cod, id);
                else if ("B".equals(tab)) mapaCstB.put(cod, id);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rsMy); close(stMy); }

        ctx.put("mapaCstA", mapaCstA);
        ctx.put("mapaCstB", mapaCstB);
        LOG.info("[SupermarketCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }
}
