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
 * CMM SISTEMAS (SQL Server dbo.Grupos) → lc_sistemas.categoria
 *
 * <p>SCRIPT (linhas 9-16): distinct Grupo onde length(trim)&gt;=1, exclui
 * 'PADRAO','GERAL','DIVERSOS' (comparação sem caixa). comissao/ativo vêm da própria origem
 * (Grupos.Comissao/Grupos.Ativo), pode_gourmet='SIM' fixo. O produto resolve id_categoria via
 * {@code Grupos.CodGru = Produtos.CodGru} depois {@code categoria.nome = Grupos.Grupo}. Aqui
 * montamos ctx["mapaCategoriaCmm"]: Grupos.CodGru (String) → categoria.id.
 */
public class CmmCategoriaStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList(
        "PADRAO", "GERAL", "DIVERSOS"));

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
                "SELECT LTRIM(RTRIM(Grupo)) AS Grupo, Comissao, Ativo FROM dbo.Grupos " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(Grupo,'')))) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 'SIM', CURRENT_TIMESTAMP, ?)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString("Grupo"), 45).toUpperCase();
                if (nome.isEmpty() || EXCLUIR.contains(nome) || !vistos.add(nome)) continue;
                double comissao = clamp(numBR(rs, "Comissao"));
                boolean ativo = rs.getBoolean("Ativo");
                pst.setString(1, nome);
                pst.setDouble(2, comissao);
                pst.setString(3, ativo ? "1" : "0");
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Grupos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // categoria: NOME(upper) → id
        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[CmmCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // Grupos.CodGru → categoria.id (via nome)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT CAST(CodGru AS VARCHAR(30)) AS id, Grupo FROM dbo.Grupos WHERE Grupo IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer catId = catByNome.get(nome);
                if (id != null && catId != null) mapa.put(id.trim(), catId);
            }
        } catch (SQLException e) { LOG.warning("[CmmCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaCmm", mapa);
        contarInseridos(ctx, ins);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        return v;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback CmmCategoriaStep");
    }
}
