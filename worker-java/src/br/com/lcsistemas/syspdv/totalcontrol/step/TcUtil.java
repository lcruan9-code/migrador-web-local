package br.com.lcsistemas.syspdv.totalcontrol.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Leitura dos valores do TOTAL CONTROL e as regras que se repetem entre os steps. */
final class TcUtil {

    private TcUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadeTc";
    static final String MAPA_CATEGORIA  = "mapaCategoriaTc";
    static final String MAPA_FABRICANTE = "mapaFabricanteTc";
    static final String MAPA_NCM        = "mapaNcmTc";
    static final String MAPA_CEST       = "mapaCestTc";
    static final String MAPA_FORNECEDOR = "mapaFornecedorTc";
    static final String MAPA_CLIENTE    = "mapaClienteTc";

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

    /** Data no formato do LC ({@code yyyy-MM-dd}), ou {@code null} quando vazia. */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /**
     * O código tributário que o TOTAL CONTROL guarda <b>junto da descrição</b>.
     *
     * <p>A coluna {@code PRODUTOS.TRIBUTACAO} é texto livre: {@code "41 - Não tributada"},
     * {@code "40 - Isenta"}, {@code "10 - Tributação com cobrança do ICMS por ST (...)"}. O que
     * vale é o número da frente; o resto é explicação para a tela do operador.
     *
     * @return o código com os dígitos da frente, ou "" quando o campo não começa com número
     */
    static String cstDaTributacao(String bruto) {
        String s = (bruto == null ? "" : bruto).trim();
        int i = 0;
        while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
        return i == 0 ? "" : s.substring(0, i);
    }

    /** NCM só vale com 8 dígitos. */
    static String normNcm(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 8 || "00000000".equals(s)) return "";
        return s;
    }

    /** CEST só vale com 7 dígitos — o TOTAL CONTROL preenche {@code 0000000} quando não tem. */
    static String normCest(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 7 || "0000000".equals(s)) return "";
        return s;
    }

    /** {@code INATIVO}/{@code DESATIVADO} do TOTAL CONTROL: '0'/vazio é ativo. */
    static boolean ativo(String flag) {
        String f = (flag == null ? "" : flag).trim();
        return f.isEmpty() || "0".equals(f) || "N".equalsIgnoreCase(f);
    }

    /**
     * O cadastro genérico de venda à vista, que não entra no LC.
     *
     * <p>No TOTAL CONTROL o balcão aparece como dono dos títulos de cartão: na base de
     * referência os 168.912 títulos "em aberto" são todos {@code CLIENTE = 'BALCÃO'} sem
     * {@code FKCLIENTE} — movimento de cartão de 2017, não dívida de cliente.
     */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.isEmpty() || n.startsWith("BALC") || n.startsWith("CONSUMIDOR")
            || n.equals("A VISTA") || n.equals("AVISTA") || n.equals("CLIENTE FINAL");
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
