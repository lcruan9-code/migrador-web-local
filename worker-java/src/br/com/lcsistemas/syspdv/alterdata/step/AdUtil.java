package br.com.lcsistemas.syspdv.alterdata.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Leitura dos valores do ALTERDATA SHOP e as regras que se repetem entre os steps.
 *
 * <p>O banco do ALTERDATA é um PostgreSQL com <b>16 schemas</b> (contabilidade, folha, ponto,
 * fiscal, ativo…). O que interessa à migração é só o {@code wshop} — o varejo —, e é ele que o
 * {@code GerenciadorPostgres} restaura.
 */
final class AdUtil {

    private AdUtil() { }

    /** Schema do varejo, restaurado do {@code .backup} pelo GerenciadorPostgres. */
    static final String SCHEMA = "wshop";

    static final String MAPA_UNIDADE      = "mapaUnidadeAd";
    static final String MAPA_CATEGORIA    = "mapaCategoriaAd";
    static final String MAPA_SUBCATEGORIA = "mapaSubcategoriaAd";
    static final String MAPA_NCM          = "mapaNcmAd";
    static final String MAPA_CEST         = "mapaCestAd";
    static final String MAPA_FORNECEDOR   = "mapaFornecedorAd";
    static final String MAPA_CLIENTE      = "mapaClienteAd";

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

    /** NCM só vale com 8 dígitos — o ALTERDATA guarda em {@code produto.cdipi}. */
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
     * O cadastro que o ALTERDATA cria sozinho na instalação e que não vira cadastro no LC.
     *
     * <p>É a mesma lista do script do setor: {@code Todos}, {@code Geral}, {@code Diversos} e
     * {@code Padrao} já existem no LC como categoria/subcategoria 1.
     */
    static boolean generico(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.isEmpty() || "TODOS".equals(n) || "GERAL".equals(n)
            || "DIVERSOS".equals(n) || "PADRAO".equals(n) || "PADRÃO".equals(n);
    }

    /** O cadastro genérico de venda à vista, que não entra no LC. */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.isEmpty() || n.startsWith("BALC") || n.startsWith("CONSUMIDOR")
            || n.equals("A VISTA") || n.equals("AVISTA") || n.equals("CLIENTE FINAL");
    }

    /** {@code stativo} do ALTERDATA: 'S' é ativo; vazio também (o sistema nem sempre preenche). */
    static boolean ativo(String flag) {
        String f = (flag == null ? "" : flag).trim();
        return f.isEmpty() || "S".equalsIgnoreCase(f) || "1".equals(f);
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
     * O CSOSN do SIMPLES traduzido para o CST da tabela A, do jeito do script do setor.
     *
     * <p>A origem grava sempre CSOSN ({@code cdsituacaooperacao}); num cliente do regime NORMAL
     * esse código não existe na tabela A e precisa do de-para: 101 e 102 viram 00 (tributado),
     * 400 vira 41 (não tributada), 500 vira 60 (ST já recolhida) e 900 vira 90 (outras).
     */
    static String cstNormalDoCsosn(String csosn) {
        String c = (csosn == null ? "" : csosn).trim();
        if (c.isEmpty()) return "00";
        if ("101".equals(c) || "102".equals(c) || "201".equals(c) || "202".equals(c)) return "00";
        if ("400".equals(c)) return "41";
        if ("500".equals(c)) return "60";
        if ("900".equals(c)) return "90";
        return c;
    }
}
