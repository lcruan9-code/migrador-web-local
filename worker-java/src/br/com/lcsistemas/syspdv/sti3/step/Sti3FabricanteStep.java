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
 * STI3 (MySQL sti3database.marcas.descricao) → lc_sistemas.fabricante
 *
 * <p>SCRIPT.txt (linhas 20-35): insere distinct marcas.descricao (não vazio) em fabricante
 * (ativo=1). Depois o produto resolve id_fabricante via
 * {@code produtos.codmarca → marcas.codigo → marcas.descricao → fabricante.nome}. Aqui
 * montamos {@code ctx["mapaFabricanteSti3"]}: codmarca(int) → fabricante.id.
 */
public class Sti3FabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT descricao FROM sti3database.marcas " +
                "WHERE descricao IS NOT NULL AND TRIM(descricao) <> ''");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 150);
                if (nome.isEmpty() || !vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo marcas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // fabricante: NOME(upper, fit 150) → id
        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[Sti3FabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // marcas.codigo → fabricante.id (via descricao)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = origem.createStatement();
            rg = sg.executeQuery("SELECT codigo, descricao FROM sti3database.marcas WHERE descricao IS NOT NULL");
            while (rg.next()) {
                int codmarca = rg.getInt(1);
                String nome = fit(rg.getString(2), 150).toUpperCase();
                Integer id = fabByNome.get(nome);
                if (id != null) mapa.put(codmarca, id);
            }
        } catch (SQLException e) { LOG.warning("[Sti3FabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteSti3", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback Sti3FabricanteStep");
    }
}
