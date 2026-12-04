package br.com.lcsistemas.syspdv.pallas.step;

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
 * PALLAS ({@code produto.cest}) → {@code lc_sistemas.cest}
 *
 * <p>A origem não tem tabela de CEST: o código mora no próprio produto, em
 * {@code varchar(10)}. MEDIDO em 03/12/2026 na base KEROBIS: <b>2.647 produtos com CEST,
 * todos com exatamente 7 dígitos</b> — o formato oficial (SS.III.DD) e sem ponto. Os outros
 * 6.610 vêm vazios ou nulos.
 *
 * <p>O par (CEST, NCM) do destino sai do próprio produto, porque é lá que os dois convivem.
 * Quando o mesmo CEST aparece com NCM diferente, vale o primeiro — o LC usa a tabela como
 * cadastro de código, e o vínculo que importa é o do produto.
 */
public class PallasCestStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCestPallas";

    @Override public String getNome() { return "CestStep"; }

    /** Só os dígitos; fora de 7 dígitos não é CEST e devolve "". */
    static String limpar(String raw) {
        String c = PallasUtil.s(raw).replaceAll("[^0-9]", "");
        if (c.length() != 7 || "0000000".equals(c)) return "";
        return c;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT cest, MIN(ncm_codigo) AS ncm FROM produto "
                + "WHERE CHAR_LENGTH(TRIM(COALESCE(cest,''))) >= 1 GROUP BY cest");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, '')");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = limpar(rs.getString("cest"));
                if (cest.isEmpty() || !vistos.add(cest)) continue;
                String ncm = PallasNcmStep.recompor(rs.getString("ncm"));
                pst.setString(1, fit(cest, 9));
                pst.setString(2, fit(ncm, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) {
                String c = rm.getString(2);
                if (c != null) mapa.put(c.trim(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[PallasCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[PallasCestStep] inseridos=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1",
            "rollback PallasCestStep");
    }
}
