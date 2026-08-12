package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.hierarquia_produto) → lc_sistemas.subcategoria
 *
 * <p>SCRIPT MODERNIZA (linhas 129-146 do .txt): insere {@code upper(nome)} DISTINCT sob
 * {@code id_categoria=1} fixo (a origem MODERNIZA não tem uma segunda hierarquia — a
 * MESMA tabela {@code hierarquia_produto} alimenta tanto categoria quanto subcategoria,
 * de forma independente). Monta ctx["mapaSubcategoriaModerniza"]: id_hierarquia_produto
 * (origem) → subcategoria.id.
 */
public class ModernizaSubcategoriaStep extends StepBase {

    private static final String[] EXCLUIDOS = { "Categoria 1", "Geral", "DIVERSOS" };

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2", "reset AI subcategoria");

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

        Map<String, Integer> idPorNome = new HashMap<>();
        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (1, ?, CURRENT_TIMESTAMP, 1)",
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
            throw new MigracaoException(getNome(), "Erro inserindo lc_sistemas.subcategoria: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        for (Map.Entry<String, String> e : nomePorId.entrySet()) {
            Integer subId = idPorNome.get(e.getValue());
            if (subId != null) mapa.put(e.getKey(), subId);
        }

        ctx.put("mapaSubcategoriaModerniza", mapa);
        contarInseridos(ctx, ins);
    }

    private static boolean excluido(String nome) {
        for (String x : EXCLUIDOS) if (x.equalsIgnoreCase(nome)) return true;
        return false;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback ModernizaSubcategoriaStep");
    }
}
