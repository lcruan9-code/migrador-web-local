package br.com.lcsistemas.syspdv.teksistemas.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Leitura dos valores do TEK Sistemas e as regras que se repetem entre os steps. */
final class TekUtil {

    private TekUtil() { }

    /**
     * Estoque acima disso é lixo de inventário, não saldo.
     *
     * <p>Na base de referência (out/2026) 34 produtos passam de cem mil unidades, e os oito
     * maiores estão todos colados em ~790.8 mil — uma <i>sandália</i> com 790.973 unidades.
     * É um inventário importado errado. Decisão do operador em 21/10/2026: zerar.
     * Negativo (7.418 produtos) o {@code AjusteGeralStep} já zera no fim da migração.
     */
    static final double ESTOQUE_MAX = 100000;

    /** O cliente genérico de balcão do TEK, que não vai para o LC. */
    static final long CLIENTE_BALCAO = 1;

    static final String MAPA_UNIDADE    = "mapaUnidadeTek";
    static final String MAPA_CATEGORIA  = "mapaCategoriaTek";
    static final String MAPA_SUBCATEGORIA = "mapaSubcategoriaTek";
    static final String MAPA_FABRICANTE = "mapaFabricanteTek";
    static final String MAPA_NCM        = "mapaNcmTek";
    static final String MAPA_CEST       = "mapaCestTek";
    static final String MAPA_FORNECEDOR = "mapaFornecedorTek";
    static final String MAPA_CLIENTE    = "mapaClienteTek";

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

    /** Data do TEK no formato do LC. O sistema usa NULL de verdade — não há sentinela. */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /**
     * NCM só vale com 8 dígitos.
     *
     * <p>O TEK grava {@code '00000000'} quando não tem NCM — 6.468 produtos da base de
     * referência. Só 109 têm NCM de verdade.
     */
    static String normNcm(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 8 || "00000000".equals(s)) return "";
        return s;
    }

    /** CEST só vale com 7 dígitos. */
    static String normCest(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 7 || "0000000".equals(s)) return "";
        return s;
    }

    /**
     * O estoque que vai para o LC: o lixo de inventário vira zero.
     *
     * <p>Negativo passa como está — quem zera é o {@code AjusteGeralStep}, no fim, para todos
     * os sistemas.
     */
    static double estoqueSaneado(double bruto) {
        return bruto > ESTOQUE_MAX ? 0 : bruto;
    }

    /** {@code BLOQUEIO} do TEK: 'S' é o que sai inativo no LC. */
    static boolean ativo(String flag) {
        return !"S".equalsIgnoreCase((flag == null ? "" : flag).trim());
    }

    /** O cadastro genérico de venda à vista, que não entra no LC. */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.isEmpty() || n.startsWith("BALC") || n.startsWith("CONSUMIDOR")
            || n.equals("A VISTA") || n.equals("AVISTA") || n.equals("CLIENTE FINAL");
    }

    /**
     * O código de barras que presta, ou "".
     *
     * <p>O TEK guarda lixo nessas colunas: {@code '0'}, um dígito solto, cinco dígitos. O que
     * tem menos de 8 dígitos não é GTIN e seria encontrado por engano no PDV; o
     * {@code AjusteGeralStep} ainda valida o dígito verificador do que sobrar.
     */
    static String normBarras(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() < 8 || s.length() > 14) return "";
        return s.matches("0+") ? "" : s;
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

    /**
     * O CSOSN que o TEK guarda, traduzido para o CST da tabela A quando o regime é NORMAL.
     *
     * <p>A base de referência tem {@code 102} (13.868 produtos) e {@code 500} (4) — é uma loja
     * do SIMPLES. Num cliente do regime NORMAL o código precisa do de-para, senão não existe
     * na tabela A e o produto nasce sem situação tributária.
     */
    static String cstNormalDoCsosn(String csosn) {
        String c = (csosn == null ? "" : csosn).trim();
        if (c.isEmpty()) return "00";
        if ("101".equals(c) || "102".equals(c) || "103".equals(c)
            || "201".equals(c) || "202".equals(c)) return "00";
        if ("300".equals(c) || "400".equals(c)) return "41";
        if ("500".equals(c)) return "60";
        if ("900".equals(c)) return "90";
        return c;
    }
}
