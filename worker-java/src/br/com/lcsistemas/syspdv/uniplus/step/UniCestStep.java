package br.com.lcsistemas.syspdv.uniplus.step;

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
 * UNIPLUS ({@code produto.cest}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Nesta base não sobra nada: {@code cest} está <b>vazio nos 3.376 produtos</b> (26/11/2026),
 * mesmo havendo 124 produtos com CSOSN 500 (substituição tributária), que normalmente teriam
 * CEST. O step existe porque a origem suporta — e a correção de zero à esquerda do script
 * (6 → 7) está em {@link UniUtil#cest(String)}.
 *
 * <p>Deixa o mapa em {@code ctx.setMapaCest}.
 */
public class UniCestStep extends StepBase {

    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (CEST_FIXOS + 1),
                   "reset AI cest");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT cest FROM produto");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = UniUtil.cest(UniUtil.txt(rs, "cest"));
                if (cest.isEmpty() || !vistos.add(cest)) continue;
                try {
                    pst.setString(1, cest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCest(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rs.next()) {
                String c = rs.getString(2);
                if (c != null && !c.trim().isEmpty() && !mapa.containsKey(c.trim()))
                    mapa.put(c.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS, "rollback cest");
    }
}
