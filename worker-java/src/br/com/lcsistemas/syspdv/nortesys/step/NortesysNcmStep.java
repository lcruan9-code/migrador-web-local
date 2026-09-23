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
 * NORTESYS (SQL Server {@code dbo.produtos.codigo_ncm}) → {@code lc_sistemas.ncm}
 *
 * <p>SCRIPT (bloco NCM):
 * <pre>
 *   insert into lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, aliquota_internacional,
 *          aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, chave, versao, ativo)
 *   select codigo_ncm, '', '', 0,0,0,0, null, null, '', '', 1 from nortesys.produtos
 *   where length(codigo_ncm) &gt;= 6 and codigo_ncm &lt;&gt; '-1' group by codigo_ncm;
 * </pre>
 * O filtro é por COMPRIMENTO &gt;= 6 (não exige 8) e exclui o sentinela {@code '-1'}, exatamente
 * como o script. O valor é medido/gravado <b>após trim</b>: em coluna {@code char(n)} do SQL
 * Server o padding de espaços faria {@code length &gt;= 6} valer para qualquer lixo.
 * Mapa ctx["mapaNcmNortesys"]: {@code codigo_ncm (trim) → ncm.id}.
 */
public class NortesysNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    /** Normalização do NCM: só trim (o script NÃO remove pontos nesta origem). */
    static String norm(String raw) {
        return NortesysCol.s(raw);
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        Set<String> cols = probeColumns(ms, "dbo.produtos");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT " + NortesysCol.txt(cols, "p", "codigo_ncm", 30)
                               + " FROM dbo.produtos p");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', '1')");

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String ncm = norm(rs.getString("codigo_ncm"));
                if (ncm.length() < 6) continue;          // SCRIPT: length(codigo_ncm) >= 6
                if ("-1".equals(ncm)) continue;          // SCRIPT: codigo_ncm <> '-1'
                if (!vistos.add(ncm)) continue;          // SCRIPT: group by codigo_ncm

                pst.setString(1, fit(ncm, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.produtos.codigo_ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) {
                String c = rm.getString(2);
                if (c != null) mapa.put(c.trim(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[NortesysNcmStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaNcmNortesys", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
                   "rollback NortesysNcmStep");
    }
}
