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
 * ARPA (Postgres public.subgrupo_produtos) → lc_sistemas.subcategoria
 *
 * Espelha o bloco SUBCATEGORIA do script: insere nomes distintos (id_categoria=1)
 * e monta mapa subgrupo_produtos.codigo → subcategoria.id ("mapaSubcategoriaArpa").
 */
public class ArpaSubcategoriaStep extends StepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT nome FROM subgrupo_produtos WHERE length(trim(nome)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, " +
                "datahora_alteracao, ativo) VALUES (1, ?, CURRENT_TIMESTAMP, 1)");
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
            throw new MigracaoException(getNome(), "Erro lendo subgrupo_produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // subcategoria.nome(UPPER) → id
        Map<String, Integer> subByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.subcategoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) subByNome.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaSubcategoriaStep] subByNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // subgrupo_produtos.codigo → subcategoria.id (via nome)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT codigo, nome FROM subgrupo_produtos WHERE nome IS NOT NULL");
            while (rg.next()) {
                String cod  = rg.getString(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id  = subByNome.get(nome);
                if (cod != null && id != null) mapa.put(cod.trim(), id);
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaSubcategoriaStep] mapa subgrupo: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put("mapaSubcategoriaArpa", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback ArpaSubcategoriaStep");
    }
}
