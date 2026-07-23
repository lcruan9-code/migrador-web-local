package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.produtos_subgrupo) -> lc_sistemas.subcategoria
 *
 * Le subgrupos de produtos_subgrupo. Insere em lc_sistemas.subcategoria.
 * Salva ctx.put("mapaSubgrupoIdToSub"): produtos_subgrupo.id -> id_subcategoria
 * para resolucao de FK no ProdutoStep.
 */
public class SubcategoriaStep extends StepBase {

    @Override
    public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        // Mapa: subgrupoId -> subgrupoNome
        Map<Integer, String> subIdToNome = new HashMap<Integer, String>();
        int ins = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id, subgrupo FROM PRODUTOS_SUBGRUPO " +
                "WHERE CHAR_LENGTH(TRIM(subgrupo)) >= 1 ORDER BY id");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (1, ?, NOW(), 1)");

            while (rs.next()) {
                int    subId   = rs.getInt(1);
                String subNome = rs.getString(2);
                if (subNome == null || subNome.trim().isEmpty()) continue;
                subIdToNome.put(subId, subNome.trim());
                pst.setString(1, fit(subNome, 45));
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos_subgrupo do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Mapa: nome_subgrupo -> id_subcategoria
        Map<String, Integer> nomeToId = new HashMap<String, Integer>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, nome FROM lc_sistemas.subcategoria");
            while (rsMy.next()) nomeToId.put(rsMy.getString(2).trim(), rsMy.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[SubcategoriaStep] Erro lendo mapa subcategoria: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        // Mapa: subgrupoId -> id_subcategoria
        Map<Integer, Integer> subIdToSubId = new HashMap<Integer, Integer>();
        for (Map.Entry<Integer, String> e : subIdToNome.entrySet()) {
            Integer subCatId = nomeToId.get(e.getValue());
            if (subCatId != null) subIdToSubId.put(e.getKey(), subCatId);
        }

        ctx.put("mapaSubgrupoIdToSub", subIdToSubId);
        // Compatibilidade com ProdutoStep legado
        ctx.put("mapaSubcategoria", nomeToId);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback SubcategoriaStep");
    }
}
