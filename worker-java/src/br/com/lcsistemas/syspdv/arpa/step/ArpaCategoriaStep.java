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
 * ARPA (Postgres public.grupo_produtos) → lc_sistemas.categoria
 *
 * Espelha o bloco CATEGORIA do script: insere nomes distintos de grupo_produtos
 * e monta mapa grupo_produtos.codigo → categoria.id ("mapaCategoriaArpa"),
 * resolvendo via nome (produtos.grupo é FK para grupo_produtos.codigo).
 */
public class ArpaCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT nome FROM grupo_produtos WHERE length(trim(nome)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, " +
                "datahora_alteracao, ativo) VALUES (?, 0, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String nome = fit(raw, 45);
                if (nome.isEmpty() || !vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo grupo_produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // categoria.nome(UPPER) → id
        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaCategoriaStep] catByNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // grupo_produtos.codigo → categoria.id (via nome)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT codigo, nome FROM grupo_produtos WHERE nome IS NOT NULL");
            while (rg.next()) {
                String cod  = rg.getString(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id  = catByNome.get(nome);
                if (cod != null && id != null) mapa.put(cod.trim(), id);
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaCategoriaStep] mapa grupo: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaArpa", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback ArpaCategoriaStep");
    }
}
