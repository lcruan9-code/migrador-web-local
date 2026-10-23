package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LC WEB — pré-carrega os mapas de CST do destino (lc_sistemas.cst), um por tabela: 'A'
 * (CST, regime NORMAL) e 'B' (CSOSN, regime SIMPLES).
 *
 * <p>Os dois são carregados sempre; <b>quem escolhe é o {@link LcWebProdutoStep}</b>, pelo
 * regime marcado no portal. O CFOP sai junto, lá (355 = ST quando 60/500, senão 289).
 */
public class LcWebCstCfopStep extends StepBase {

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
        LOG.info("[LcWebCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }
}
