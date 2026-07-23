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
 * LINK PRO (Postgres public.prod_subgrupo) → lc_sistemas.subcategoria
 *
 * <p>Espelha o bloco SUBCATEGORIA do script (linhas 72-87): insere os nomes
 * distintos de prod_subgrupo.descricao (exceto genéricos, id_categoria=1) e monta
 * o mapa id_prod_subgrupo → subcategoria.id ("mapaSubcategoriaLinkPro").
 */
public class LinkProSubcategoriaStep extends StepBase {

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
            rs = st.executeQuery("SELECT DISTINCT descricao FROM prod_subgrupo WHERE length(trim(descricao)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, " +
                "datahora_alteracao, ativo) VALUES (1, ?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String nome = fit(raw, 45);
                String key  = nome.toUpperCase();
                if (nome.isEmpty() || LinkProCategoriaStep.EXCLUIR.contains(key) || !vistos.add(key)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo prod_subgrupo: " + e.getMessage(), e);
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
            LOG.warning("[LinkProSubcategoriaStep] subByNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // id_prod_subgrupo → subcategoria.id (via prod_subgrupo.descricao → nome)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT id_prod_subgrupo, descricao FROM prod_subgrupo WHERE descricao IS NOT NULL");
            while (rg.next()) {
                int idSub   = rg.getInt(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id  = subByNome.get(nome);
                if (idSub > 0 && id != null) mapa.put(idSub, id);
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProSubcategoriaStep] mapa subgrupo: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put("mapaSubcategoriaLinkPro", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback LinkProSubcategoriaStep");
    }
}
