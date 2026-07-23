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
 * BETTER DESKTOP (SQL Server dbo.grupoprodutosbd) → lc_sistemas.categoria
 *
 * <p>SCRIPT.txt (linhas 47-65): distinct upper(nome) de grupoprodutosbd, length&gt;=1,
 * exclui 'Geral','Diversos','padrao'. comissao=0, pode_gourmet='SIM'. O produto resolve
 * id_categoria via {@code grupoprodutosbd.idgrupoprodutos = cadastroprodutosbd.grupoprodutos_idgrupoprodutos}
 * depois {@code categoria.nome = grupoprodutosbd.nome}. Aqui montamos
 * ctx["mapaCategoriaBetter"]: grupoprodutosbd.idgrupoprodutos (String) → categoria.id.
 */
public class BetterCategoriaStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList(
        "GERAL", "DIVERSOS", "PADRAO"));

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT LTRIM(RTRIM(nome)) AS nome FROM dbo.grupoprodutosbd " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 45).toUpperCase();
                if (nome.isEmpty() || EXCLUIR.contains(nome) || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo grupoprodutosbd: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // categoria: NOME(upper) → id
        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[BetterCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // grupoprodutosbd.idgrupoprodutos → categoria.id (via nome)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery(
                "SELECT CAST(idgrupoprodutos AS VARCHAR(30)) AS id, nome FROM dbo.grupoprodutosbd WHERE nome IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer catId = catByNome.get(nome);
                if (id != null && catId != null) mapa.put(id.trim(), catId);
            }
        } catch (SQLException e) { LOG.warning("[BetterCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaBetter", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback BetterCategoriaStep");
    }
}
