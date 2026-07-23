package br.com.lcsistemas.syspdv.gdoor.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GDoor (Firebird ESTOQUE.GRUPO) → lc_sistemas.categoria
 */
public class GdoorCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT DISTINCT GRUPO FROM ESTOQUE " +
                "WHERE CHAR_LENGTH(TRIM(GRUPO)) >= 1 " +
                "ORDER BY GRUPO");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', NOW(), 1)");
            while (rs.next()) {
                String grupo = rs.getString(1);
                if (grupo == null || grupo.trim().isEmpty()) continue;
                pst.setString(1, grupo.trim().toUpperCase());
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE.GRUPO: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Mapa nome(upper) → id_categoria
        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rsMy.next()) {
                String nome = rsMy.getString(2);
                if (nome != null) mapa.put(nome.trim().toUpperCase(), rsMy.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[GdoorCategoriaStep] mapa: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        ctx.setMapaCategoria(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback GdoorCategoriaStep");
    }
}
