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
 * {@code bst.mercadorias.setor} → {@code lc_sistemas.subcategoria}.
 *
 * <p>Todas penduradas na categoria 1, como o script do setor manda: a origem não liga setor a
 * grupo, então inventar o pai seria chute. Nesta base só existe o setor {@code GERAL}.
 *
 * <p>Deixa em {@code ctx["mapaSubcategoriaBst"]} o de-para nome (sem caixa nem acento) → id.
 */
public class BstSubcategoriaStep extends StepBase {

    /** A categoria padrão do LC, onde as subcategorias da origem ficam penduradas. */
    private static final int CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2",
                   "reset AI subcategoria");

        Set<String> nomes = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT setor FROM " + BstUtil.ORIGEM + ".mercadorias");
            while (rs.next()) {
                String s = rs.getString(1);
                s = s == null ? "" : s.trim();
                if (!s.isEmpty()) nomes.add(fit(s, 45));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo mercadorias.setor: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
              + "VALUES (" + CATEGORIA_PADRAO + ", ?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new LinkedHashSet<String>();
            for (String n : nomes) {
                if (!vistos.add(BstUtil.chave(n))) continue;
                pst.setString(1, n);
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { LOG.warning("[" + getNome() + "] setor=" + n + ": " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando subcategoria: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.subcategoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(BstUtil.chave(n), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] mapa subcategoria: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaSubcategoriaBst", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1",
                   "rollback SubcategoriaStep");
    }
}
