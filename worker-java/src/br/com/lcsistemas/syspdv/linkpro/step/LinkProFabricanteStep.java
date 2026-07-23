package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LINK PRO (Postgres public.marca) → lc_sistemas.fabricante
 *
 * <p>Espelha o bloco FABRICANTE do script (linhas 110-127): insere os nomes
 * distintos de marca.descricao (exceto genéricos e marcas que são só número —
 * regex ^[0-9]+$) e monta o mapa id_marca → fabricante.id ("mapaFabricanteLinkPro").
 */
public class LinkProFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT descricao FROM marca WHERE length(trim(descricao)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String nome = fit(raw, 150);
                if (nome.isEmpty()) continue;
                String key = nome.toUpperCase();
                if (LinkProCategoriaStep.EXCLUIR.contains(key)) continue;   // genéricos
                if (nome.matches("^[0-9]+$")) continue;                     // marca só número
                if (!vistos.add(key)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // fabricante.nome(UPPER) → id
        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProFabricanteStep] fabByNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // id_marca → fabricante.id (via descricao)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT id_marca, descricao FROM marca WHERE descricao IS NOT NULL");
            while (rg.next()) {
                int idMarca = rg.getInt(1);
                String nome = fit(rg.getString(2), 150).toUpperCase();
                Integer id  = fabByNome.get(nome);
                if (idMarca > 0 && id != null) mapa.put(idMarca, id);
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProFabricanteStep] mapa marca: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteLinkPro", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback LinkProFabricanteStep");
    }
}
