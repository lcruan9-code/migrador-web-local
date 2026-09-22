package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGA SISTEMAS — pré-carrega os mapas de CST do destino (lc_sistemas.cst).
 *
 * <p>Dois blocos por REGIME (SCRIPT): NORMAL → tabela 'A', SIMPLES → tabela 'B'.
 * A escolha da tabela e a resolução por linha ficam em {@link #resolver} (chamado
 * pelo {@link SgaProdutoStep}, que lê o regime de
 * {@code ctx.getConfig().getRegimeTributario()}). Este step só carrega os dois
 * mapas (codigotributario → id) — espelha o RmCstCfopStep.
 */
public class SgaCstCfopStep extends StepBase {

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

        ctx.put("mapaCstASga", mapaCstA);
        ctx.put("mapaCstBSga", mapaCstB);
        LOG.info("[SgaCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }

    /**
     * Resolve [id_cst, id_cfop] a partir de PRODUTOS.CSTPRO (3 dígitos: origem+CST),
     * espelhando fielmente o SCRIPT.
     *
     * <p>NORMAL (tabela A): alvo = cstpro vazio/nulo → '00'; senão os 2 últimos dígitos
     * (substr(cstpro,2,2)). SIMPLES (tabela B): alvo = cstpro vazio/nulo → '102'; valor
     * numérico em (0,10,20) → '102'; =60 → '500'; =41 → '400'; em (40,50) → '300'; senão
     * o próprio cstpro (assume já ser um CSOSN válido), com fallback '102' se não achar.
     * id_cfop = 355 quando id_cst for 9 ou 22 (CST '60' / CSOSN '500' — ST anterior),
     * senão 289 — mesmas constantes usadas por RM/CMM (ids fixos de banco_novo.sql).
     */
    static int[] resolver(String cstproRaw, boolean simples, Map<String, Integer> mapaCstA, Map<String, Integer> mapaCstB) {
        String cstpro = cstproRaw == null ? "" : cstproRaw.trim();
        String alvo;
        Map<String, Integer> mapa;
        if (simples) {
            mapa = mapaCstB;
            if (cstpro.isEmpty()) {
                alvo = "102";
            } else {
                Integer v = toIntOrNullLocal(cstpro);
                if (v != null && (v == 0 || v == 10 || v == 20)) alvo = "102";
                else if (v != null && v == 60) alvo = "500";
                else if (v != null && v == 41) alvo = "400";
                else if (v != null && (v == 40 || v == 50)) alvo = "300";
                else alvo = cstpro;
            }
        } else {
            mapa = mapaCstA;
            if (cstpro.isEmpty()) alvo = "00";
            else alvo = cstpro.length() >= 3 ? cstpro.substring(1, 3) : cstpro;
        }
        Integer idCst = mapa.get(alvo);
        if (idCst == null) idCst = mapa.get(simples ? "102" : "00");
        if (idCst == null) idCst = 1;
        int idCfop = (idCst == 9 || idCst == 22) ? 355 : 289;
        return new int[]{ idCst, idCfop };
    }

    private static Integer toIntOrNullLocal(String v) {
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { return null; }
    }
}
