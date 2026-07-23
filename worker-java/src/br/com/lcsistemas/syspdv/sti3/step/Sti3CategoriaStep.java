package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * STI3 (MySQL sti3database.grupos.descricao) → lc_sistemas.categoria
 *
 * <p>SCRIPT.txt (linhas 1-16): insere distinct grupos.descricao (não vazio) em categoria
 * (comissao=0, pode_gourmet='SIM', ativo=1). Depois o produto resolve id_categoria via
 * {@code produtos.codgrupo → grupos.codigo → grupos.descricao → categoria.nome}. Aqui
 * montamos {@code ctx["mapaCategoriaSti3"]}: codgrupo(int) → categoria.id.
 */
public class Sti3CategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT descricao FROM sti3database.grupos " +
                "WHERE descricao IS NOT NULL AND TRIM(descricao) <> ''");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 45);
                if (nome.isEmpty() || !vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo grupos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // categoria: NOME(upper, fit 45) → id
        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[Sti3CategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // grupos.codigo → categoria.id (via descricao)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = origem.createStatement();
            rg = sg.executeQuery("SELECT codigo, descricao FROM sti3database.grupos WHERE descricao IS NOT NULL");
            while (rg.next()) {
                int codgrupo = rg.getInt(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id = catByNome.get(nome);
                if (id != null) mapa.put(codgrupo, id);
            }
        } catch (SQLException e) { LOG.warning("[Sti3CategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaSti3", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback Sti3CategoriaStep");
    }
}
