package br.com.lcsistemas.syspdv.better.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * BETTER DESKTOP (SQL Server dbo.marcasset) → lc_sistemas.fabricante
 *
 * <p>SCRIPT.txt (linhas 85-103): distinct upper(descricao) de marcasset,
 * length(trim)&gt;=1, exclui 'PADRAO','NAO IDENTIFICADO','GERAL','DIVERSOS'. O produto
 * resolve id_fabricante via {@code marcasset.idmarca = cadastroprodutosbd.marcasidmarca}
 * depois {@code fabricante.nome = marcasset.descricao}. Aqui montamos
 * ctx["mapaFabricanteBetter"]: marcasset.idmarca (String) → fabricante.id.
 */
public class BetterFabricanteStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList(
        "PADRAO", "NAO IDENTIFICADO", "GERAL", "DIVERSOS"));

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
                "SELECT DISTINCT LTRIM(RTRIM(descricao)) AS descricao FROM dbo.marcasset " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(descricao,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 150).toUpperCase();
                if (nome.isEmpty() || EXCLUIR.contains(nome) || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo marcasset: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // fabricante: NOME(upper) → id
        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[BetterFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // marcasset.idmarca → fabricante.id (via descricao)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery(
                "SELECT CAST(idmarca AS VARCHAR(30)) AS id, descricao FROM dbo.marcasset WHERE descricao IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String nome = fit(rg.getString(2), 150).toUpperCase();
                Integer fabId = fabByNome.get(nome);
                if (id != null && fabId != null) mapa.put(id.trim(), fabId);
            }
        } catch (SQLException e) { LOG.warning("[BetterFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteBetter", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback BetterFabricanteStep");
    }
}
