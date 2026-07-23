package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * YZIDRO — pré-carrega mapa CST do destino: codigotributario → cst.id (qualquer tabela).
 * O SCRIPT resolve o CST por codigotributario sem filtrar tabela (os valores mapeados
 * 102/300/400/500/900 são tabela B/SIMPLES). O ProdutoStep aplica o if-chain sobre cs_num.
 */
public class YzidroCstCfopStep extends StepBase {

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCst = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst ORDER BY tabela");
            while (rsMy.next()) {
                String cod = rsMy.getString(2);
                if (cod == null) continue;
                cod = cod.trim();
                // tabela B (SIMPLES) tem prioridade p/ os códigos 1xx/3xx/4xx/5xx/9xx; não sobrescreve se já houver
                if (!mapaCst.containsKey(cod)) mapaCst.put(cod, rsMy.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rsMy); close(stMy); }

        ctx.put("mapaCstYzidro", mapaCst);
        LOG.info("[YzidroCstCfopStep] CST codigotributario carregados=" + mapaCst.size());
        contarInseridos(ctx, 0);
    }
}
