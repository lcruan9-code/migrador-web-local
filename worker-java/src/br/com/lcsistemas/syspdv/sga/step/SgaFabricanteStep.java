package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SGA SISTEMAS (Firebird MARCAS) → lc_sistemas.fabricante
 *
 * <p>SCRIPT: distinct NOMEMARCA onde {@code length(nomemarca)>=1}, sem exclusão.
 * datahora_alteracao=now(), ativo=1. Monta ctx.put("mapaFabricanteSga"):
 * MARCAS.IDMARCA (String) → fabricante.id.
 */
public class SgaFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NOMEMARCA FROM MARCAS " +
                "WHERE NOMEMARCA IS NOT NULL AND CHAR_LENGTH(TRIM(NOMEMARCA)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 150).toUpperCase();
                if (nome.isEmpty() || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo MARCAS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[SgaFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = fb.createStatement();
            rg = sg.executeQuery("SELECT IDMARCA, NOMEMARCA FROM MARCAS WHERE NOMEMARCA IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String nome = fit(rg.getString(2), 150).toUpperCase();
                Integer fabId = fabByNome.get(nome);
                if (id != null && fabId != null) mapa.put(id.trim(), fabId);
            }
        } catch (SQLException e) { LOG.warning("[SgaFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteSga", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback SgaFabricanteStep");
    }
}
