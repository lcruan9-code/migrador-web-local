package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TESTOQUE.marca) → lc_sistemas.fabricante
 * Salva mapaFabricanteSgbr: marca_upper → id
 */
public class SgbrFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 1", "reset AI fabricante");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT DISTINCT marca FROM TESTOQUE " +
                "WHERE marca IS NOT NULL AND CHAR_LENGTH(TRIM(marca)) >= 1 " +
                "AND marca NOT IN ('Diversos','Padrao','Geral')");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String marca = rs.getString(1);
                if (marca == null || marca.trim().isEmpty()) continue;
                marca = marca.trim();
                String key = marca.toUpperCase();
                if (mapa.containsKey(key)) continue;

                try {
                    pst.setString(1, key);
                    pst.setTimestamp(2, new Timestamp(System.currentTimeMillis()));
                    pst.setInt(3, 1);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(key, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.fine("[SgbrFabricanteStep] " + marca + ": " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTOQUE.marca: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.put("mapaFabricanteSgbr", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback SgbrFabricanteStep");
    }
}
