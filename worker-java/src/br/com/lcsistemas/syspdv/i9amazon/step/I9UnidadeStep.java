package br.com.lcsistemas.syspdv.i9amazon.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * I9 ({@code cad_produto.unidade}) → {@code lc_sistemas.unidade}.
 *
 * <p>A unidade é texto no próprio produto, não tabela. Na base de referência são 9 valores:
 * UN em 15.251 produtos, KG em 61, e mais sete com um ou dois cada.
 *
 * <p>As 36 primeiras unidades do LC são seed e ficam intactas (contrato, seção 2): só entra
 * o que a origem usa e o seed não tem.
 */
public class I9UnidadeStep extends StepBase {

    /** Linhas fixas do LC na tabela unidade (contrato, seção 2). */
    private static final int FIXAS = 36;

    /** Unidade assumida quando o produto não diz nenhuma. */
    static final String PADRAO = "UN";

    /** Chave do mapa {@code descricao (maiúscula) → unidade.id}. */
    static final String MAPA = "mapaUnidadeI9";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> jaExistem = doDestino(my);
        Set<String> novas = new HashSet<String>();
        int ins = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DISTINCT unidade FROM " + I9Produtos.TABELA
                               + " WHERE unidade IS NOT NULL AND unidade <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
              + "datahora_alteracao, ativo) VALUES (?, ?, 1, CURRENT_TIMESTAMP, '1')");

            while (rs.next()) {
                String un = I9Util.s(rs.getString("unidade")).toUpperCase();
                if (un.isEmpty()) continue;

                String desc = fit(un, 10);
                if (jaExistem.containsKey(desc) || !novas.add(desc)) continue;

                pst.setString(1, desc);
                pst.setString(2, fit(un, 30));
                try { pst.executeUpdate(); ins++; } catch (SQLException ignored) { /* duplicada */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, doDestino(my));
        LOG.info("[" + getNome() + "] unidades novas no destino: " + ins);
        contarInseridos(ctx, ins);
    }

    private Map<String, Integer> doDestino(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] unidades do destino: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS,
                   "rollback I9UnidadeStep");
    }
}
