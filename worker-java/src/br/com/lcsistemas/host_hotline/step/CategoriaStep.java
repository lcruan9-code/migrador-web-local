package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.produtos_grupo) -> lc_sistemas.categoria
 *
 * Le grupos de produtos_grupo. Insere em lc_sistemas.categoria.
 * Salva dois mapas em ctx:
 *   - mapaCategoria: nome_grupo(String) -> id_categoria (para ctx.setMapaCategoria)
 *   - mapaGrupoIdToCategoria: produtos_grupo.id(Integer) -> id_categoria (para ProdutoStep)
 */
public class CategoriaStep extends StepBase {

    @Override
    public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        // Mapa: grupoId (produtos_grupo.id) -> grupoNome
        Map<Integer, String> grupoIdToNome = new HashMap<Integer, String>();
        int ins = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id, grupo FROM PRODUTOS_GRUPO WHERE CHAR_LENGTH(TRIM(grupo)) >= 1 ORDER BY id");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', NOW(), 1)");

            while (rs.next()) {
                int    grupoId   = rs.getInt(1);
                String grupoNome = rs.getString(2);
                if (grupoNome == null || grupoNome.trim().isEmpty()) continue;
                grupoIdToNome.put(grupoId, grupoNome.trim());
                pst.setString(1, fit(grupoNome, 45));
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos_grupo do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Mapa: nome_grupo -> id_categoria (lido do H2 apos insert)
        Map<String, Integer> nomeToId = new HashMap<String, Integer>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rsMy.next()) nomeToId.put(rsMy.getString(2).trim(), rsMy.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[CategoriaStep] Erro lendo mapa categoria: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        // Mapa: grupoId -> id_categoria (para resolucao no ProdutoStep)
        Map<Integer, Integer> grupoIdToCat = new HashMap<Integer, Integer>();
        for (Map.Entry<Integer, String> e : grupoIdToNome.entrySet()) {
            Integer catId = nomeToId.get(e.getValue());
            if (catId != null) grupoIdToCat.put(e.getKey(), catId);
        }

        ctx.setMapaCategoria(nomeToId);
        ctx.put("mapaGrupoIdToCategoria", grupoIdToCat);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback CategoriaStep");
    }
}
