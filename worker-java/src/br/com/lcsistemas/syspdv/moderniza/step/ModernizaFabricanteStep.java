package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.marca_produto) → lc_sistemas.fabricante
 *
 * <p>SCRIPT MODERNIZA (linhas 91-106 do .txt): insere {@code upper(nome)}, excluindo
 * ('Geral','DIVERSOS') — comparação feita como no MySQL (case-insensitive, collation
 * padrão), replicada aqui via equalsIgnoreCase. Monta ctx["mapaFabricanteModerniza"]:
 * id_marca_produto (origem) → fabricante.id.
 */
public class ModernizaFabricanteStep extends StepBase {

    private static final String[] EXCLUIDOS = { "Geral", "DIVERSOS" };

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Map<Integer, Integer> mapa = new HashMap<>();
        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT id_marca_produto, nome FROM dbo.marca_produto");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?, CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idMarca = rs.getInt("id_marca_produto");
                String nome = s(rs.getString("nome"));
                if (nome.isEmpty() || excluido(nome)) continue;

                String nomeUpper = fit(nome.toUpperCase(), 150);
                try {
                    pst.setString(1, nomeUpper);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(idMarca, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.marca_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFabricanteModerniza", mapa);
        contarInseridos(ctx, ins);
    }

    private static boolean excluido(String nome) {
        for (String x : EXCLUIDOS) if (x.equalsIgnoreCase(nome)) return true;
        return false;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback ModernizaFabricanteStep");
    }
}
