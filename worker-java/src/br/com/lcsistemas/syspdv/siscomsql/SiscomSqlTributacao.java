package br.com.lcsistemas.syspdv.siscomsql;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * SISCOM SQL Server — o que o produto leva de ICMS para o LC.
 *
 * <p><b>O que a origem tem, medido em 19/11/2026 nos 8.211 produtos:</b>
 * <pre>
 *   CST_ICMS = '60'  → 6.283 produtos   (substituição tributária)
 *   CST_ICMS = ''    → 1.925 produtos   (em branco)
 *   outros valores   →     3 produtos   ('6' em 2, '66' em 1 — digitação)
 *   ALIQ_ICMS preenchida → apenas 4 de 8.211
 * </pre>
 *
 * <p>Ou seja: a alíquota <b>não existe</b> nesta origem e o CST só diz, na prática, se o
 * produto é ST ou não. Decidido com o Ruan em 19/11/2026: quem tem 60 vai para substituição
 * tributária; <b>o que está em branco cai no padrão do REGIME escolhido no portal</b>
 * (CSOSN 102 no Simples, CST 00 no Normal), como manda o padrão do projeto — nunca assumir
 * que o branco também é ST só porque 77% da loja é.
 *
 * <p>O {@code '6'} e o {@code '66'} são erro de digitação de '60': um dígito a menos e um a
 * mais. São 3 produtos e vão para ST, porque é o que o lojista quis escrever.
 */
public final class SiscomSqlTributacao {

    private static final Logger LOG = Logger.getLogger(SiscomSqlTributacao.class.getName());

    /** CFOP do LC para saída com ICMS já retido por substituição tributária. */
    public static final int CFOP_ST = 355;
    /** CFOP do LC para a saída normal. */
    public static final int CFOP_NORMAL = 289;

    public static final class Resultado {
        public final Integer idCst;
        public final int idCfop;
        public Resultado(Integer idCst, int idCfop) { this.idCst = idCst; this.idCfop = idCfop; }
    }

    private final boolean simples;
    private final Map<String, Integer> cstDoLc;

    private SiscomSqlTributacao(boolean simples, Map<String, Integer> cstDoLc) {
        this.simples = simples; this.cstDoLc = cstDoLc;
    }

    /** Fábrica dos testes — sem banco. */
    public static SiscomSqlTributacao paraTeste(boolean simples, Map<String, Integer> cstDoLc) {
        return new SiscomSqlTributacao(simples, cstDoLc);
    }

    public static SiscomSqlTributacao carregar(Connection my, MigracaoContext ctx) {
        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> cst = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2), tab = rs.getString(3);
                if (cod != null && tab != null) cst.put(tab.trim() + "|" + cod.trim(), rs.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[SiscomSqlTributacao] não li lc_sistemas.cst: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { /* fim */ }
            if (st != null) try { st.close(); } catch (SQLException ignored) { /* fim */ }
        }
        LOG.info("[SiscomSqlTributacao] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " · codigos de CST no destino=" + cst.size());
        return new SiscomSqlTributacao(simples, cst);
    }

    /** {@code true} quando o CST da origem indica substituição tributária. */
    static boolean ehSubstituicao(String cstBruto) {
        String v = cstBruto == null ? "" : cstBruto.trim();
        if (v.isEmpty()) return false;
        // '6' e '66' são erro de digitação de '60' (3 produtos na base real); '500' é o
        // CSOSN equivalente, caso outra loja do mesmo sistema grave assim.
        return "60".equals(v) || "6".equals(v) || "66".equals(v) || "500".equals(v);
    }

    public Resultado resolver(String cstBruto) {
        boolean st = ehSubstituicao(cstBruto);
        String codigo = st ? (simples ? "500" : "60") : (simples ? "102" : "00");
        String tabela = simples ? "B" : "A";
        Integer id = cstDoLc.get(tabela + "|" + codigo);
        if (id == null) id = cstDoLc.get(tabela + "|" + (simples ? "102" : "00"));
        return new Resultado(id, st ? CFOP_ST : CFOP_NORMAL);
    }
}
