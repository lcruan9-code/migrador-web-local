package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * E-Trade/VR System (SQL Server dbo.Classes) → lc_sistemas.categoria
 * Produto.Classe (int) → Classes.Codigo. Monta ctx["vrMapaCategoria"]: Classes.Codigo → categoria.id.
 */
public class VrSystemCategoriaStep extends StepBase {

    private static final Set<String> EXCLUIR = new HashSet<>(java.util.Arrays.asList(
        "NAO ESPECIFICADO", "NÃO ESPECIFICADO", "OUTROS", "GERAL", "DIVERSOS"));

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT Nome FROM dbo.Classes WHERE LEN(LTRIM(RTRIM(ISNULL(Nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 45).toUpperCase();
                if (nome.isEmpty() || EXCLUIR.contains(nome) || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Classes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[VrSystemCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT Codigo, Nome FROM dbo.Classes WHERE Nome IS NOT NULL");
            while (rg.next()) {
                int cod = rg.getInt(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer id = catByNome.get(nome);
                if (id != null) mapa.put(cod, id);
            }
        } catch (SQLException e) { LOG.warning("[VrSystemCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("vrMapaCategoria", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback VrSystemCategoriaStep");
    }
}
