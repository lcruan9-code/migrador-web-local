package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * PROSYSTEM (MySQL prosystem.grupo_produto) → lc_sistemas.categoria
 *
 * <p>1 - SCRIPT.txt (linhas 1-16): insere distinct grupo_produto.descricao (não vazio, e
 * excluindo 'Padrao'/'Diversos'/'Geral' — nomes-placeholder do sistema de origem) em
 * categoria(nome, comissao=grupo_produto.comissao1, pode_gourmet='SIM', ativo=1). Depois o
 * produto resolve id_categoria via {@code produto.grupo → grupo_produto.codigo →
 * grupo_produto.descricao → categoria.nome}. Aqui montamos
 * {@code ctx["mapaCategoriaProsystem"]}: grupo_produto.codigo(int) → categoria.id.
 */
public class ProsystemCategoriaStep extends StepBase {

    private static final Set<String> PLACEHOLDERS = new HashSet<>(
        java.util.Arrays.asList("PADRAO", "DIVERSOS", "GERAL"));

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
                "SELECT DISTINCT descricao, comissao1 FROM prosystem.grupo_produto " +
                "WHERE descricao IS NOT NULL AND TRIM(descricao) <> ''");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nomeRaw = rs.getString(1);
                double comissao = numBR2(rs, 2);
                if (nomeRaw == null) continue;
                String nomeTrim = nomeRaw.trim();
                if (nomeTrim.isEmpty() || PLACEHOLDERS.contains(nomeTrim.toUpperCase())) continue;
                String nome = fit(nomeTrim, 45);
                if (!vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                pst.setDouble(2, comissao);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo grupo_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // categoria: NOME(upper, fit 45) → id
        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ProsystemCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // grupo_produto.codigo → categoria.id (via descricao)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = origem.createStatement();
            rg = sg.executeQuery("SELECT codigo, descricao FROM prosystem.grupo_produto WHERE descricao IS NOT NULL");
            while (rg.next()) {
                int codigo = rg.getInt(1);
                String nome = fit(rg.getString(2), 45).trim().toUpperCase();
                Integer id = catByNome.get(nome);
                if (id != null) mapa.put(codigo, id);
            }
        } catch (SQLException e) { LOG.warning("[ProsystemCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaProsystem", mapa);
        contarInseridos(ctx, ins);
    }

    private static double numBR2(ResultSet rs, int col) {
        try { double v = rs.getDouble(col); return rs.wasNull() ? 0 : v; } catch (SQLException e) { return 0; }
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback ProsystemCategoriaStep");
    }
}
