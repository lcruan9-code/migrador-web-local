package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ARPA (Postgres public.marcas) → lc_sistemas.fabricante
 *
 * Espelha o bloco FABRICANTE do script: insere nomes distintos de marcas e monta
 * mapa marcas.codigo → fabricante.id ("mapaFabricanteArpa").
 * Obs: produtos.marca é varchar(1) e referencia marcas.codigo — a chave do mapa
 * é o codigo como String.
 */
public class ArpaFabricanteStep extends StepBase {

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
            rs = st.executeQuery("SELECT DISTINCT nome FROM marcas WHERE length(trim(nome)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String nome = fit(raw, 150);
                if (nome.isEmpty() || !vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo marcas: " + e.getMessage(), e);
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
            LOG.warning("[ArpaFabricanteStep] fabByNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // marcas.codigo → fabricante.id (via nome)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT codigo, nome FROM marcas WHERE nome IS NOT NULL");
            while (rg.next()) {
                String cod  = rg.getString(1);
                String nome = fit(rg.getString(2), 150).toUpperCase();
                Integer id  = fabByNome.get(nome);
                if (cod != null && id != null) mapa.put(cod.trim(), id);
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaFabricanteStep] mapa marcas: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteArpa", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback ArpaFabricanteStep");
    }
}
