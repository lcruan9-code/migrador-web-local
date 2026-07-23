package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TESTOQUE.csosn) → mapaCstSgbr
 *
 * Lê os valores distintos de csosn do Firebird, aplica a lógica de mapeamento
 * (csosn → código tributário), busca id_cst em lc_sistemas.cst e calcula id_cfop.
 *
 * Mapeamento csosn → código tributário:
 *   csosn IN (0, 10, 20)       → '102'
 *   csosn IN (40, 50, 51)      → '300'
 *   csosn = 60                 → '500'
 *   csosn = 90                 → '900'
 *   demais                     → csosn como está
 *   fora dos códigos válidos   → '102' (fallback)
 *
 * Armazena: ctx.put("mapaCstSgbr", Map<String, int[]>) onde int[] = {id_cst, id_cfop}
 */
public class SgbrCstCfopStep extends StepBase {

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        // Carrega todos os códigos tributários válidos do H2 (tabela B = Simples Nacional)
        Map<String, Integer> codToId = new HashMap<String, Integer>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigotributario FROM lc_sistemas.cst WHERE tabela = 'B'");
            while (rsMy.next()) codToId.put(rsMy.getString(2), rsMy.getInt(1));
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rsMy); close(stMy); }

        // Lê csosn distintos do Firebird e resolve mapa
        Map<String, int[]> mapaCst = new HashMap<String, int[]>();
        Statement stFb = null; ResultSet rsFb = null;
        try {
            stFb = fb.createStatement();
            rsFb = stFb.executeQuery("SELECT DISTINCT csosn FROM TESTOQUE WHERE csosn IS NOT NULL");

            while (rsFb.next()) {
                String csosn = rsFb.getString(1);
                if (csosn == null) continue;
                csosn = csosn.trim();

                String codTrib = mapCsosnToCodigo(csosn, codToId);
                Integer idCst  = codToId.get(codTrib);
                if (idCst == null) idCst = codToId.get("102"); // fallback
                if (idCst == null) idCst = 1;

                int idCfop = ("60".equals(csosn) || "500".equals(csosn)) ? 355 : 289;
                mapaCst.put(csosn, new int[]{idCst, idCfop});
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTOQUE.csosn: " + e.getMessage(), e);
        } finally { close(rsFb); close(stFb); }

        // Garante fallback para csosn nulo/vazio
        Integer idFallback = codToId.get("102");
        if (idFallback == null) idFallback = 1;
        mapaCst.put("", new int[]{idFallback, 289});
        mapaCst.put(null, new int[]{idFallback, 289});

        ctx.put("mapaCstSgbr", mapaCst);
        contarInseridos(ctx, mapaCst.size());
    }

    /**
     * Mapeia o csosn SGBR para o código tributário em lc_sistemas.cst.
     * Fiel ao script SGBR.txt:
     *   csosn not in cst → '102'
     *   csosn in(0,10)   → '102'
     *   csosn = 20       → '102'
     *   csosn in(40,50,51) → '300'
     *   csosn = 60       → '500'
     *   csosn = 90       → '900'
     *   else             → csosn
     */
    private String mapCsosnToCodigo(String csosn, Map<String, Integer> codToId) {
        if (csosn == null || csosn.isEmpty()) return "102";
        try {
            int v = Integer.parseInt(csosn);
            if (v == 0 || v == 10 || v == 20) return "102";
            if (v == 40 || v == 50 || v == 51) return "300";
            if (v == 60)  return "500";
            if (v == 90)  return "900";
        } catch (NumberFormatException ignored) {}
        // Verifica se o código existe na tabela cst; se não, usa 102
        return codToId.containsKey(csosn) ? csosn : "102";
    }
}
