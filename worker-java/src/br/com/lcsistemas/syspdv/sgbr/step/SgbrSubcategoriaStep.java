package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TESTOQUE.subgrupo) → lc_sistemas.subcategoria
 * Salva mapaSubcategoriaSgbr: subgrupo_upper → id
 */
public class SgbrSubcategoriaStep extends StepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 1", "reset AI subcategoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT DISTINCT subgrupo FROM TESTOQUE " +
                "WHERE subgrupo IS NOT NULL AND CHAR_LENGTH(TRIM(subgrupo)) >= 1 " +
                "AND subgrupo NOT IN ('Diversos','Padrao','Geral')");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) VALUES (?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String sub = rs.getString(1);
                if (sub == null || sub.trim().isEmpty()) continue;
                sub = sub.trim();
                String key = sub.toUpperCase();
                if (mapa.containsKey(key)) continue;

                try {
                    pst.setInt(1, 1);
                    pst.setString(2, key);
                    pst.setTimestamp(3, new Timestamp(System.currentTimeMillis()));
                    pst.setInt(4, 1);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(key, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.fine("[SgbrSubcategoriaStep] " + sub + ": " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTOQUE.subgrupo: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.put("mapaSubcategoriaSgbr", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback SgbrSubcategoriaStep");
    }
}
