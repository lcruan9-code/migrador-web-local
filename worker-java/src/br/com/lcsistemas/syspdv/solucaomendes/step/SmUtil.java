package br.com.lcsistemas.syspdv.solucaomendes.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Leitura dos valores do SOLUÇÃO MENDES e as regras que se repetem entre os steps. */
final class SmUtil {

    private SmUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadeSm";
    static final String MAPA_CATEGORIA  = "mapaCategoriaSm";
    static final String MAPA_FABRICANTE = "mapaFabricanteSm";
    static final String MAPA_NCM        = "mapaNcmSm";
    static final String MAPA_FORNECEDOR = "mapaFornecedorSm";
    static final String MAPA_CLIENTE    = "mapaClienteSm";

    /** {@code CLIENTES.CLI_TIPO}: a mesma tabela guarda os dois cadastros. */
    static final String TIPO_CLIENTE    = "1";
    static final String TIPO_FORNECEDOR = "2";

    /** Texto do ResultSet, sem nulo e sem espaço nas pontas. */
    static String txt(ResultSet rs, String coluna) {
        try {
            String v = rs.getString(coluna);
            return v == null ? "" : v.trim();
        } catch (SQLException e) {
            return "";
        }
    }

    static String upper(ResultSet rs, String coluna) {
        return txt(rs, coluna).toUpperCase();
    }

    /** Número do ResultSet; valor absurdo vira 0. */
    static double num(ResultSet rs, String coluna) {
        try {
            double d = rs.getDouble(coluna);
            if (rs.wasNull() || Double.isNaN(d) || Double.isInfinite(d)) return 0;
            if (d > 99999999.9999 || d < -99999999.9999) return 0;
            return d;
        } catch (SQLException e) {
            return 0;
        }
    }

    /** Inteiro do ResultSet; 0 quando vazio. */
    static int inteiro(ResultSet rs, String coluna) {
        try {
            int v = rs.getInt(coluna);
            return rs.wasNull() ? 0 : v;
        } catch (SQLException e) {
            return 0;
        }
    }

    /** Data no formato do LC ({@code yyyy-MM-dd}), ou {@code null} quando vazia. */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** NCM só vale com 8 dígitos. */
    static String normNcm(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 8 || "00000000".equals(s)) return "";
        return s;
    }

    /**
     * O CST que o sistema guarda com o prefixo colado: {@code PRODUTO.PRO_CST} é
     * {@code "cst60"}, {@code "cst40"}. O que vale para o LC é o número.
     */
    static String cstDoTexto(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        return s.isEmpty() ? "" : s;
    }

    /**
     * A origem da mercadoria, que no SOLUÇÃO MENDES mora numa coluna de nome enganoso.
     *
     * <p>{@code PRODUTO.CST_A} <b>não é o CST da tabela A</b> — esse é o {@code PRO_CST}. O
     * {@code CST_A} guarda um dígito só, e na base de referência os valores são 0 (3.283
     * produtos), 3, 4, 2 e 6: é a origem da mercadoria da NF-e. Vazio vira 0 (nacional).
     */
    static String origemMercadoria(String bruto) {
        String s = (bruto == null ? "" : bruto).trim();
        if (s.length() == 1 && s.charAt(0) >= '0' && s.charAt(0) <= '8') return s;
        return "0";
    }

    /** O cadastro genérico de venda à vista, que não entra no LC. */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.isEmpty() || n.startsWith("BALC") || n.startsWith("CONSUMIDOR")
            || n.equals("A VISTA") || n.equals("AVISTA") || n.equals("CLIENTE FINAL");
    }

    /** {@code PRODUTO.PRO_INATIVO} e {@code CLIENTES.CLI_BLOQUEADO}: 'S' é o que sai de fora. */
    static boolean ativo(String flag) {
        return !"S".equalsIgnoreCase((flag == null ? "" : flag).trim());
    }

    /** O que já existe numa tabela de cadastro do destino, por nome em maiúscula. */
    static Map<String, Integer> jaExistem(Connection my, String tabela, String coluna) {
        Map<String, Integer> m = new LinkedHashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, " + coluna + " FROM lc_sistemas." + tabela);
            while (rs.next()) {
                String nome = rs.getString(2);
                if (nome == null) continue;
                nome = nome.trim().toUpperCase();
                if (!nome.isEmpty() && !m.containsKey(nome)) {
                    m.put(nome, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            return m;
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* fim */ }
            try { if (st != null) st.close(); } catch (SQLException e) { /* fim */ }
        }
        return m;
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
