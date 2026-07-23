package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LINK PRO (Postgres public.prod_grupo) → lc_sistemas.categoria
 *
 * <p>Espelha o bloco CATEGORIA do script (linhas 50-68): insere os nomes distintos
 * de prod_grupo.descricao (exceto genéricos) e monta o mapa
 * id_prod_subgrupo → categoria.id ("mapaCategoriaLinkPro"), resolvendo a cadeia
 * produto.id_prod_subgrupo → prod_subgrupo.id_prod_grupo → prod_grupo.descricao.
 */
public class LinkProCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    /** Nomes genéricos ignorados (UPPER) — espelha o NOT IN do script. */
    static final Set<String> EXCLUIR = new HashSet<>(Arrays.asList(
        "SUBGRUPO PADRÃO", "SUBGRUPO 01", "GERAL"));

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT descricao FROM prod_grupo WHERE length(trim(descricao)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, " +
                "datahora_alteracao, ativo) VALUES (?, 0, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String nome = fit(raw, 45);
                String key  = nome.toUpperCase();
                if (nome.isEmpty() || EXCLUIR.contains(key) || !vistos.add(key)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo prod_grupo: " + e.getMessage(), e);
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
            LOG.warning("[LinkProCategoriaStep] catByNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // id_prod_subgrupo → categoria.id (via prod_subgrupo → prod_grupo.descricao → nome)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery(
                "SELECT sg.id_prod_subgrupo, pg.descricao " +
                "FROM prod_subgrupo sg " +
                "INNER JOIN prod_grupo pg ON pg.id_prod_grupo = sg.id_prod_grupo");
            while (rg.next()) {
                int idSub   = rg.getInt(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id  = catByNome.get(nome);
                if (idSub > 0 && id != null) mapa.put(idSub, id);
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProCategoriaStep] mapa subgrupo→grupo: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaLinkPro", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback LinkProCategoriaStep");
    }
}
