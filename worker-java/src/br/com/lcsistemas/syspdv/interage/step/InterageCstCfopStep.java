package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * INTERAGE — pré-carrega os mapas de CST do destino (lc_sistemas.cst) em memória.
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 239-254) resolve {@code id_cst} a partir de
 * {@code produto.cst} com duas cascatas distintas por regime, ambas contra
 * {@code lc_sistemas.cst.codigotributario}:
 * <ul>
 *   <li><b>SIMPLES</b> (tabela='B'): cst='00'→'102'; '10'→'102'; '20'→'102'; '30'→'300';
 *       '40'→'300'; '41'→'400'; '60'→'500'; vazio/nulo/contém '.'/não existe em B → '102';
 *       senão o próprio {@code cst}.</li>
 *   <li><b>NORMAL</b> (tabela='A'): cst='102'→'00'; vazio/nulo→'00'; senão o próprio
 *       {@code cst}.</li>
 * </ul>
 * CFOP final (linhas 252-254): 355 se {@code id_cst} resolvido for 9 ou 22 (seed fixo do
 * schema — "cobrado anteriormente por ST"), senão 289 — regra literal do .txt, independente
 * do regime.
 */
public class InterageCstCfopStep extends StepBase {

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
        LOG.info("[InterageCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }

    /** Cascata SIMPLES (tabela 'B') — .txt linhas 243-245. */
    static String resolverCodigoSimples(String cstRaw, Map<String, Integer> mapaCstB) {
        String v = cstRaw == null ? "" : cstRaw.trim();
        if (v.isEmpty() || v.contains(".") || !mapaCstB.containsKey(v)) return "102";
        switch (v) {
            case "00": case "10": case "20": return "102";
            case "30": case "40": return "300";
            case "41": return "400";
            case "60": return "500";
            default: return v;
        }
    }

    /** Cascata NORMAL (tabela 'A') — .txt linhas 247-250. */
    static String resolverCodigoNormal(String cstRaw) {
        String v = cstRaw == null ? "" : cstRaw.trim();
        if (v.isEmpty() || "102".equals(v)) return "00";
        return v;
    }
}
