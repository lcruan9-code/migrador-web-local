package br.com.lcsistemas.syspdv.torontoweb.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Apoio do TORONTO WEB (dump MySQL). Só o que é desta origem.
 *
 * <p><b>MEDIDO em 16/12/2026</b> na base do cliente (HERCULANO BIKE, Ipatinga/MG),
 * 405 tabelas, 1.079 produtos.
 */
final class TorontoUtil {

    private TorontoUtil() { }

    /**
     * O literal que a origem grava quando o produto não tem GTIN.
     *
     * <p><b>CUIDADO:</b> o script do setor procura {@code 'SEM GETIN'} — com E a mais — e
     * por isso <b>nunca casa</b>. MEDIDO: {@code SEM GTIN} aparece em 116 produtos e
     * {@code SEM GETIN} em ZERO. Quem roda o script do setor migra esses 116 com a palavra
     * gravada no campo de código de barras.
     */
    static final String SEM_GTIN = "SEM GTIN";

    /** O local de estoque que o operador escolheu migrar (Estoque Loja (Padrão)). */
    static final int LOCAL_ESTOQUE = 1;

    static String s(String v) { return v == null ? "" : v.trim(); }

    /** O código de barras já limpo: o literal de "sem GTIN" vira vazio. */
    static String barras(String bruto) {
        String b = s(bruto);
        return SEM_GTIN.equalsIgnoreCase(b) ? "" : b;
    }

    /** Os CSTs/CSOSNs da tabela do regime, por código tributário. */
    static Map<String, Integer> cstsDoRegime(Connection my, boolean simples) throws SQLException {
        String tabela = simples ? "B" : "A";
        Map<String, Integer> m = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String t = rs.getString(3);
                if (t == null || !tabela.equalsIgnoreCase(t.trim())) continue;
                String codigo = rs.getString(2);
                if (codigo != null && !codigo.trim().isEmpty()) {
                    m.put(codigo.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* fim */ }
            try { if (st != null) st.close(); } catch (SQLException e) { /* fim */ }
        }
        return m;
    }
}
