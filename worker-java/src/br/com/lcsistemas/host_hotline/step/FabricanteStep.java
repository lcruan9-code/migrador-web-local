package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.produtos_marca) -> lc_sistemas.fabricante
 *
 * Le fabricantes de produtos_marca. Insere em lc_sistemas.fabricante.
 * Salva ctx.put("mapaMarcaIdToFabricante"): produtos_marca.id -> id_fabricante
 * para resolucao de FK no ProdutoStep.
 */
public class FabricanteStep extends StepBase {

    @Override
    public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        // Mapa: marcaId (produtos_marca.id) -> marcaNome
        Map<Integer, String> marcaIdToNome = new HashMap<Integer, String>();
        int ins = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id, marca FROM PRODUTOS_MARCA WHERE CHAR_LENGTH(TRIM(marca)) >= 1 ORDER BY id");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?, NOW(), 1)");

            while (rs.next()) {
                int    marcaId   = rs.getInt(1);
                String marcaNome = rs.getString(2);
                if (marcaNome == null || marcaNome.trim().isEmpty()) continue;
                marcaIdToNome.put(marcaId, marcaNome.trim());
                pst.setString(1, marcaNome.trim());
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos_marca do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Mapa: nome_marca -> id_fabricante (lido do H2)
        Map<String, Integer> nomeToId = new HashMap<String, Integer>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rsMy.next()) nomeToId.put(rsMy.getString(2).trim(), rsMy.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[FabricanteStep] Erro lendo mapa fabricante: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        // Mapa: marcaId -> id_fabricante
        Map<Integer, Integer> marcaIdToFab = new HashMap<Integer, Integer>();
        for (Map.Entry<Integer, String> e : marcaIdToNome.entrySet()) {
            Integer fabId = nomeToId.get(e.getValue());
            if (fabId != null) marcaIdToFab.put(e.getKey(), fabId);
        }

        ctx.put("mapaMarcaIdToFabricante", marcaIdToFab);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback FabricanteStep");
    }
}
