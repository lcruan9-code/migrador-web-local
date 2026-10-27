package br.com.lcsistemas.syspdv.bst.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * {@code bst.mercadorias2.grupo} → {@code lc_sistemas.categoria}.
 *
 * <p>O script do setor descarta o grupo que começa com {@code 88}: é faixa reservada do
 * sistema de origem, não categoria de loja. Nesta base só existe um grupo, {@code Diversos},
 * em todos os 1.159 produtos.
 *
 * <p>Deixa em {@code ctx["mapaCategoriaBst"]} o de-para nome (sem caixa nem acento) → id.
 */
public class BstCategoriaStep extends StepBase {

    /** Faixa que a origem reserva para si. */
    private static final String PREFIXO_RESERVADO = "88";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Set<String> nomes = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT grupo FROM " + BstUtil.ORIGEM + ".mercadorias2");
            while (rs.next()) {
                String g = rs.getString(1);
                g = g == null ? "" : g.trim();
                if (g.isEmpty() || g.startsWith(PREFIXO_RESERVADO)) continue;
                nomes.add(fit(g, 45));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo mercadorias2.grupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
              + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new LinkedHashSet<String>();
            for (String n : nomes) {
                if (!vistos.add(BstUtil.chave(n))) continue;
                pst.setString(1, n);
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { LOG.warning("[" + getNome() + "] categoria=" + n + ": " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(BstUtil.chave(n), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] mapa categoria: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaCategoriaBst", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                   "rollback CategoriaStep");
    }
}
