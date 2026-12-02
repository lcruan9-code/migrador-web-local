package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.fabricante
 * Lê MARCA. Salva mapa MARCA.CODIGO(int) → fabricante.id em ctx["mapaMarcaAgilize"].
 * Ignora 'geral'/'padrao'/'DIVERSOS'.
 */
public class AgilizeFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        int ins = 0;
        Map<String, Integer>  nomeToId  = new HashMap<>();
        Map<Integer, Integer> mapaMarca = new HashMap<>();
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery("SELECT CODIGO, DESCRICAO FROM MARCA WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?,NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod   = rs.getInt(1);
                String descr = rs.getString(2);
                if (descr == null || descr.trim().isEmpty()) continue;
                descr = descr.trim();
                String up = descr.toUpperCase();
                if (up.equals("GERAL") || up.equals("PADRAO") || up.equals("DIVERSOS")) continue;

                Integer idFab = nomeToId.get(up);
                if (idFab == null) {
                    try {
                        pst.setString(1, descr);
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) idFab = gk.getInt(1);
                        close(gk);
                        if (idFab != null) { nomeToId.put(up, idFab); ins++; }
                    } catch (SQLException e) { LOG.warning("[AgilizeFabricanteStep] " + e.getMessage()); }
                }
                if (idFab != null) mapaMarca.put(cod, idFab);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo MARCA: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.put("mapaMarcaAgilize", mapaMarca);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback AgilizeFabricanteStep");
    }
}
