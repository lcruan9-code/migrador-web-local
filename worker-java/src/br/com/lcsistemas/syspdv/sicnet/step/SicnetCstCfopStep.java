package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SICNET — pré-carrega os mapas de CST do destino (lc_sistemas.cst).
 *
 * <p>O SCRIPT.txt do SICNET tem DOIS blocos de CST (linhas 98-106):
 * <ul>
 *   <li>REGIME SIMPLES → tabela 'B' (codigotributario CSOSN — 102/500/400/300/...);</li>
 *   <li>REGIME NORMAL  → tabela 'A' (codigotributario CST — 00/10/41/60/40/...).</li>
 * </ul>
 * A escolha da tabela e o mapeamento por linha vão no {@link SicnetProdutoStep}
 * (que lê o regime de {@code ctx.getConfig().getRegimeTributario()}). Este step só
 * carrega os dois mapas em memória — espelha o SaleproCstCfopStep.
 */
public class SicnetCstCfopStep extends StepBase {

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
        LOG.info("[SicnetCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }
}
