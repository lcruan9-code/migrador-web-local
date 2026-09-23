package br.com.lcsistemas.syspdv.nortesys.step;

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
 * NORTESYS (SQL Server {@code dbo.produtos.cod_cest}) → {@code lc_sistemas.cest}
 *
 * <p>SCRIPT (bloco CEST):
 * <pre>
 *   insert into lc_sistemas.cest(cest, ncm, descricao)
 *   select cod_cest, '00000000', '' from nortesys.produtos
 *   where length(cod_cest) &gt;= 7 and cod_cest &lt;&gt; '' and cod_cest is not null group by cod_cest;
 * </pre>
 * Filtro por comprimento &gt;= 7, medido após trim (mesma razão do {@link NortesysNcmStep}).
 * Mapa ctx["mapaCestNortesys"]: {@code cod_cest (trim) → cest.id}.
 */
public class NortesysCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    /** Normalização do CEST: só trim. */
    static String norm(String raw) {
        return NortesysCol.s(raw);
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        Set<String> cols = probeColumns(ms, "dbo.produtos");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT " + NortesysCol.txt(cols, "p", "cod_cest", 30)
                               + " FROM dbo.produtos p");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String cest = norm(rs.getString("cod_cest"));
                if (cest.length() < 7) continue;    // SCRIPT: length(cod_cest) >= 7 (e <> '')
                if (!vistos.add(cest)) continue;    // SCRIPT: group by cod_cest

                pst.setString(1, fit(cest, 9));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.produtos.cod_cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) {
                String c = rm.getString(2);
                if (c != null) mapa.put(c.trim(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[NortesysCestStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaCestNortesys", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1",
                   "rollback NortesysCestStep");
    }
}
