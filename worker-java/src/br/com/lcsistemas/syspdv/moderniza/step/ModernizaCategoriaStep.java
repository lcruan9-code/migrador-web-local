package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.hierarquia_produto) → lc_sistemas.categoria
 *
 * <p>SCRIPT MODERNIZA (linhas 110-125 do .txt): insere {@code upper(nome)} DISTINCT,
 * excluindo ('Categoria 1','Geral','DIVERSOS'). A MESMA tabela {@code hierarquia_produto}
 * também alimenta {@link ModernizaSubcategoriaStep} (categoria e subcategoria são views
 * independentes da mesma hierarquia de origem — nota do orquestrador). Monta
 * ctx["mapaCategoriaModerniza"]: id_hierarquia_produto (origem) → categoria.id.
 */
public class ModernizaCategoriaStep extends StepBase {

    private static final String[] EXCLUIDOS = { "Categoria 1", "Geral", "DIVERSOS" };

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        // id_hierarquia_produto (origem, VARCHAR hierarquico ex "1.102.1") → nome(upper, fit 45)
        Map<String, String> nomePorId = new LinkedHashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT id_hierarquia_produto, nome FROM dbo.hierarquia_produto");
            while (rs.next()) {
                String id = s(rs.getString("id_hierarquia_produto"));
                String nome = s(rs.getString("nome"));
                if (id.isEmpty() || nome.isEmpty() || excluido(nome)) continue;
                nomePorId.put(id, fit(nome.toUpperCase(), 45));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.hierarquia_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        // Insere DISTINCT por nome
        Map<String, Integer> idPorNome = new HashMap<>();
        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);
            for (String nome : new java.util.LinkedHashSet<>(nomePorId.values())) {
                pst.setString(1, nome);
                pst.executeUpdate();
                ResultSet gk = pst.getGeneratedKeys();
                if (gk.next()) idPorNome.put(nome, gk.getInt(1));
                close(gk);
                ins++;
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo lc_sistemas.categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        // id_hierarquia_produto (origem) → categoria.id
        Map<String, Integer> mapa = new HashMap<>();
        for (Map.Entry<String, String> e : nomePorId.entrySet()) {
            Integer catId = idPorNome.get(e.getValue());
            if (catId != null) mapa.put(e.getKey(), catId);
        }

        ctx.put("mapaCategoriaModerniza", mapa);
        contarInseridos(ctx, ins);
    }

    private static boolean excluido(String nome) {
        for (String x : EXCLUIDOS) if (x.equalsIgnoreCase(nome)) return true;
        return false;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback ModernizaCategoriaStep");
    }
}
