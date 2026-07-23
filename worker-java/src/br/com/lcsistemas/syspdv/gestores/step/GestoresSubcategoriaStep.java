package br.com.lcsistemas.syspdv.gestores.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * GESTORES (Postgres public.est_subgrupo) → lc_sistemas.subcategoria (id_categoria=1)
 * Mapa est_produto.id_subgrupo → subcategoria.id ("mapaSubcategoriaGestores").
 */
public class GestoresSubcategoriaStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList("1", "9999", "0"));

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
            rs = st.executeQuery("SELECT DISTINCT desc_subgrupo FROM est_subgrupo WHERE length(trim(desc_subgrupo)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (1, ?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                if (EXCLUIR.contains(raw.trim())) continue;
                String nome = fit(raw, 45).toUpperCase();
                if (nome.isEmpty() || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo est_subgrupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> subByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.subcategoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) subByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[GestoresSubcategoriaStep] subByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT id_subgrupo, desc_subgrupo FROM est_subgrupo WHERE desc_subgrupo IS NOT NULL");
            while (rg.next()) {
                int idSub = rg.getInt(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id = subByNome.get(nome);
                if (id != null) mapa.put(idSub, id);
            }
        } catch (SQLException e) { LOG.warning("[GestoresSubcategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaSubcategoriaGestores", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback GestoresSubcategoriaStep");
    }
}
