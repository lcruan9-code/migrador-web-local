package br.com.lcsistemas.syspdv.supernet.step;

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
 * SUPERNET ({@code supernet_produtos.marca}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>O SUPERNET não tem tabela de fabricante: a marca é texto livre no produto, e é assim que o
 * script do setor a migra ({@code group by marca}).
 *
 * <p><b>Nesta base o step entrega zero, e está certo:</b> {@code marca} tem dois valores em
 * 6.314 produtos — {@code ''} em 5.350 e NULL em 964. Ninguém preencheu. Fica para o próximo
 * cliente SUPERNET.
 */
public class SupernetFabricanteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaFabricanteSupernet";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT marca FROM supernet_produtos WHERE " + SnUtil.VIVO
                + " AND length(trim(COALESCE(marca, ''))) >= 1 ORDER BY marca");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, CURRENT_TIMESTAMP, '1')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 150);
                if (nome.isEmpty() || !vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_produtos.marca: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(n.trim().toUpperCase(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetFabricanteStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[SupernetFabricanteStep] inseridos=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
            "rollback SupernetFabricanteStep");
    }
}
