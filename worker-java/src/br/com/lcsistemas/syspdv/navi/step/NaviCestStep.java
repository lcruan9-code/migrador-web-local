package br.com.lcsistemas.syspdv.navi.step;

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
 * NAVI ({@code produto.cest}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>SCRIPT: {@code where length(cest)=7 and cest > 0 group by cest}, com
 * {@code ncm = '00000000'} — o CEST da origem não traz o NCM a que pertence.
 */
public class NaviCestStep extends StepBase {

    /** SCRIPT: o CEST entra sem NCM amarrado. */
    private static final String NCM_VAZIO = "00000000";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery("SELECT DISTINCT cest FROM produto");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '"
                + NCM_VAZIO + "', '')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = norm(rs.getString(1));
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

    /** SCRIPT: só vale o que fica com 7 dígitos e não é tudo zero. */
    static String norm(String raw) {
        if (raw == null) return "";
        String so = raw.replaceAll("[^0-9]", "");
        if (so.length() != 7 || "0000000".equals(so)) return "";
        return so;
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod != null && !cod.trim().isEmpty() && !mapa.containsKey(cod.trim())) {
                    mapa.put(cod.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback cest");
    }
}
