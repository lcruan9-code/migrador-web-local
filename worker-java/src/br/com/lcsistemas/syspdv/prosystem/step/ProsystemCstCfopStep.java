package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * PROSYSTEM — pré-carrega os mapas de CST do destino (lc_sistemas.cst) em memória.
 *
 * <p>1 - SCRIPT.txt (linhas 157-180, regime SIMPLES): resolve {@code id_cst} a partir de
 * {@code produto.csosn} com uma cascata de correspondência aproximada contra
 * {@code lc_sistemas.cst WHERE tabela='B'}:
 * <ul>
 *   <li>se {@code trim(csosn)} não existe em nenhum código de {@code cst} → '102';</li>
 *   <li>senão, csosn em (0,10) → '102'; csosn=20 → '102'; csosn em (40,50,51) → '300';
 *       csosn=60 → '500'; csosn=90 → '900'; caso contrário o próprio valor de csosn.</li>
 * </ul>
 * {@code id_cfop}: 355 se {@code id_cst} destino for 9 ou 22 (códigos fixos de seed do
 * schema — "Cobrado anteriormente por ST", tabelas A e B), senão 289 — regra final que o
 * .txt aplica por cima de tudo, independente do CSOSN (linha 180).
 *
 * <p><b>Pendência (regime NORMAL):</b> o .txt de referência só cobre SIMPLES (o cliente
 * real era SIMPLES). Para NORMAL, este step tenta casar {@code trim(csosn)} direto contra
 * {@code cst.codigotributario WHERE tabela='A'}; se não casar, cai no padrão '00'
 * (id 1 — Tributada Integralmente). Confirmar esta regra quando o banco de um cliente
 * NORMAL chegar — não foi possível validar contra dado real.
 */
public class ProsystemCstCfopStep extends StepBase {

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
        LOG.info("[ProsystemCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }

    /** Resolve o codigotributario (tabela B) para o csosn cru, seguindo a cascata do .txt. */
    static String resolverCodigoSimples(String csosnRaw, Map<String, Integer> mapaCstB) {
        String v = csosnRaw == null ? "" : csosnRaw.trim();
        if (!mapaCstB.containsKey(v)) return "102";
        if ("0".equals(v) || "10".equals(v)) return "102";
        if ("20".equals(v)) return "102";
        if ("40".equals(v) || "50".equals(v) || "51".equals(v)) return "300";
        if ("60".equals(v)) return "500";
        if ("90".equals(v)) return "900";
        return v;
    }
}
