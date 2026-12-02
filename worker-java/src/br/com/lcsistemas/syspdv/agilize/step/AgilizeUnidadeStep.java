package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.unidade
 * Lê PRODUTO.UNIDADE (distinto, em maiúsculas). Mapa keyed por UPPER(unidade).
 */
public class AgilizeUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        Set<String> existentes = new HashSet<>();
        Statement stMy0 = null; ResultSet rsMy0 = null;
        try {
            stMy0 = my.createStatement();
            rsMy0 = stMy0.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rsMy0.next()) { String d = rsMy0.getString(1); if (d != null) existentes.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[AgilizeUnidadeStep] " + e.getMessage()); }
        finally { close(rsMy0); close(stMy0); }

        int ins = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery("SELECT DISTINCT UNIDADE FROM PRODUTO WHERE CHAR_LENGTH(TRIM(UNIDADE)) >= 1");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.unidade (descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', '1.000', NOW(), '1')");
            while (rs.next()) {
                String und = rs.getString(1);
                if (und == null || und.trim().isEmpty()) continue;
                und = und.trim().toUpperCase();
                if (existentes.contains(und)) continue;
                pst.setString(1, und);
                try { pst.executeUpdate(); ins++; existentes.add(und); } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO.UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rsMy.next()) mapa.put(rsMy.getString(2).trim().toUpperCase(), rsMy.getInt(1));
        } catch (SQLException e) { LOG.warning("[AgilizeUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rsMy); close(stMy); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback AgilizeUnidadeStep");
    }
}
