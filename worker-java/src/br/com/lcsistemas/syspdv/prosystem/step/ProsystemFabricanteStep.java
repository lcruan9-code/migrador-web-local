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
 * PROSYSTEM (MySQL prosystem.empresa WHERE tipo_empresa='FABRICANTE') → lc_sistemas.fabricante
 *
 * <p>1 - SCRIPT.txt (linhas 59-75): insere distinct razao_social (não vazio) das empresas
 * marcadas como FABRICANTE. Depois o produto resolve id_fabricante via
 * {@code produto.fabricante → empresa.codigo → empresa.razao_social → fabricante.nome}.
 * Aqui montamos {@code ctx["mapaFabricanteProsystem"]}: empresa.codigo(int) → fabricante.id.
 */
public class ProsystemFabricanteStep extends StepBase {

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
                "SELECT DISTINCT razao_social FROM prosystem.empresa " +
                "WHERE tipo_empresa = 'FABRICANTE' AND razao_social IS NOT NULL AND TRIM(razao_social) <> ''");
            pst = prepararInsert(my,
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
            throw new MigracaoException(getNome(), "Erro lendo empresa (FABRICANTE): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ProsystemFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = origem.createStatement();
            rg = sg.executeQuery(
                "SELECT codigo, razao_social FROM prosystem.empresa WHERE tipo_empresa = 'FABRICANTE'");
            while (rg.next()) {
                int codigo = rg.getInt(1);
                String nome = fit(rg.getString(2), 150);
                if (nome.isEmpty()) continue;
                Integer id = fabByNome.get(nome.trim().toUpperCase());
                if (id != null) mapa.put(codigo, id);
            }
        } catch (SQLException e) { LOG.warning("[ProsystemFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteProsystem", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback ProsystemFabricanteStep");
    }
}
