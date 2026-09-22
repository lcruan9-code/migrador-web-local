package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * CMM SISTEMAS (SQL Server dbo.Marcas) → lc_sistemas.fabricante
 *
 * <p>SCRIPT (linhas 20-35): distinct Marca onde length(trim)&gt;=1, exclui
 * 'PADRAO','GERAL','DIVERSOS'. datahora_alteracao=now(), ativo=1 fixo (não vem da origem,
 * diferente de categoria). O produto resolve id_fabricante via
 * {@code Marcas.CodMar = Produtos.CodMar} depois {@code fabricante.nome = Marcas.Marca}.
 * Monta ctx["mapaFabricanteCmm"]: Marcas.CodMar (String) → fabricante.id.
 */
public class CmmFabricanteStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList(
        "PADRAO", "GERAL", "DIVERSOS"));

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT LTRIM(RTRIM(Marca)) AS Marca FROM dbo.Marcas " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(Marca,'')))) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString("Marca"), 150).toUpperCase();
                if (nome.isEmpty() || EXCLUIR.contains(nome) || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Marcas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // fabricante: NOME(upper) → id
        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[CmmFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // Marcas.CodMar → fabricante.id (via nome)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT CAST(CodMar AS VARCHAR(30)) AS id, Marca FROM dbo.Marcas WHERE Marca IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String nome = fit(rg.getString(2), 150).toUpperCase();
                Integer fabId = fabByNome.get(nome);
                if (id != null && fabId != null) mapa.put(id.trim(), fabId);
            }
        } catch (SQLException e) { LOG.warning("[CmmFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteCmm", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback CmmFabricanteStep");
    }
}
