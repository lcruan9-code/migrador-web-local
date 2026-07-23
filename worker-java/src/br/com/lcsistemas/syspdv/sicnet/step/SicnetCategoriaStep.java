package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SICNET (SQL Server dbo.tabest8.setor) → lc_sistemas.categoria
 *
 * <p>SCRIPT.txt (linhas 131-146): distinct de tabest8.setor, length&gt;=1, exclui
 * 'Padrao','Diversos','Geral'. comissao=0, pode_gourmet='SIM'. O produto resolve
 * id_categoria via {@code tabest8.controle = tabest1.lksetor} depois
 * {@code categoria.nome = tabest8.setor}. Aqui montamos ctx["mapaCategoriaSicnet"]:
 * tabest8.controle (String) → categoria.id.
 */
public class SicnetCategoriaStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList(
        "PADRAO", "DIVERSOS", "GERAL"));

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
                "SELECT DISTINCT LTRIM(RTRIM(setor)) AS setor FROM dbo.tabest8 " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(setor,'')))) >= 1");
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
            throw new MigracaoException(getNome(), "Erro lendo tabest8.setor: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // categoria: NOME(upper) → id
        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[SicnetCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // tabest8.controle → categoria.id (via setor)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT CAST(controle AS VARCHAR(30)) AS controle, setor FROM dbo.tabest8 WHERE setor IS NOT NULL");
            while (rg.next()) {
                String controle = rg.getString(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id = catByNome.get(nome);
                if (controle != null && id != null) mapa.put(controle.trim(), id);
            }
        } catch (SQLException e) { LOG.warning("[SicnetCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaSicnet", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback SicnetCategoriaStep");
    }
}
