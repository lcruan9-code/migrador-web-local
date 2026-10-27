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
 * {@code bst.mercadorias2.tipoun} → {@code lc_sistemas.unidade}.
 *
 * <p>As 36 primeiras unidades são de fábrica do LC e ficam (contrato: {@code id > 36}). Só
 * entra a unidade da origem que ainda não existe lá por descrição — nesta base são {@code UN}
 * (1.158 produtos) e {@code KG} (1), que o LC já tem, de modo que o esperado é zero inserção.
 *
 * <p>Deixa em {@code ctx["mapaUnidadeBst"]} o de-para descrição (sem caixa) → id.
 */
public class BstUnidadeStep extends StepBase {

    /** Unidades 1..36 são do LC; a migração não mexe nelas. */
    private static final int FIXAS = 36;

    /** O que o script faz quando a origem não diz a unidade. */
    static final String PADRAO = "UN";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI unidade");

        Set<String> daOrigem = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT tipoun FROM " + BstUtil.ORIGEM + ".mercadorias2");
            while (rs.next()) {
                String u = rs.getString(1);
                u = (u == null || u.trim().isEmpty()) ? PADRAO : u.trim().toUpperCase();
                daOrigem.add(fit(u, 7));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo mercadorias2.tipoun: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        Map<String, Integer> mapa = carregarMapa(my);

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
              + "datahora_alteracao, ativo) VALUES (?, '', 1.000, CURRENT_TIMESTAMP, 1)");
            for (String u : daOrigem) {
                if (u.isEmpty() || mapa.containsKey(u)) continue;
                pst.setString(1, u);
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { LOG.warning("[" + getNome() + "] unidade=" + u + ": " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put("mapaUnidadeBst", carregarMapa(my));
        contarInseridos(ctx, ins);
    }

    private Map<String, Integer> carregarMapa(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d != null && !d.trim().isEmpty()) {
                    mapa.put(d.trim().toUpperCase(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] mapa unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS,
                   "rollback UnidadeStep");
    }
}
