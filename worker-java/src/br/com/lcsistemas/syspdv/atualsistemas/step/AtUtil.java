package br.com.lcsistemas.syspdv.atualsistemas.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Leitura dos valores do ATUAL SISTEMAS / INTEGRA e as regras que se repetem entre os steps. */
final class AtUtil {

    private AtUtil() { }

    /** Schema restaurado do {@code .tar} pelo GerenciadorPostgres. */
    static final String SCHEMA = "public";

    /**
     * A loja que a migração lê.
     *
     * <p>O {@code estsal} (preço, custo e estoque) é por filial. Na base de referência a filial
     * 1 tem as 825 linhas do cadastro e a filial 0 tem 5 sobras — o script do setor também
     * filtra {@code where e.filial = 1}.
     */
    static final int FILIAL = 1;

    static final String MAPA_UNIDADE    = "mapaUnidadeAt";
    static final String MAPA_CATEGORIA  = "mapaCategoriaAt";
    static final String MAPA_FABRICANTE = "mapaFabricanteAt";
    static final String MAPA_NCM        = "mapaNcmAt";
    static final String MAPA_CEST       = "mapaCestAt";
    static final String MAPA_FORNECEDOR = "mapaFornecedorAt";
    static final String MAPA_CLIENTE    = "mapaClienteAt";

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

    /**
     * Data do ATUAL SISTEMAS no formato do LC, com a sentinela do sistema tratada.
     *
     * <p><b>O sistema não usa NULL em data: usa {@code 0001-01-01}.</b> É o que o script do
     * setor desvia à mão ({@code if(e.promocao_inicio<>'0001-01-01', ..., null)}), e vale para
     * todas as colunas de data — inclusive a {@code dt_pagamento} do financeiro.
     */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            if (d == null) return null;
            String s = d.toString();
            return ehSentinela(s) ? null : s;
        } catch (SQLException e) {
            return null;
        }
    }

    /** {@code 0001-01-01} e qualquer data anterior a 1900 são "sem data" neste sistema. */
    static boolean ehSentinela(String iso) {
        if (iso == null || iso.length() < 4) return true;
        try { return Integer.parseInt(iso.substring(0, 4)) < 1900; }
        catch (NumberFormatException e) { return true; }
    }

    /** NCM só vale com 8 dígitos. */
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
     * O cadastro genérico que o script do setor deixa de fora da categoria.
     *
     * <p>É a regra literal do script: {@code descricao not like '%diverso%'} — o LC já tem a
     * categoria 1 para isso.
     */
    static boolean generico(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.isEmpty() || n.contains("DIVERSO");
    }

    /** O cadastro genérico de venda à vista, que não entra no LC. */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.isEmpty() || n.startsWith("BALC") || n.startsWith("CONSUMIDOR")
            || n.equals("A VISTA") || n.equals("AVISTA") || n.equals("CLIENTE FINAL");
    }

    /** {@code ativo} do ATUAL SISTEMAS: 'N' é o que sai inativo no LC. */
    static boolean ativo(String flag) {
        return !"N".equalsIgnoreCase((flag == null ? "" : flag).trim());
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
     * O CSOSN do SIMPLES traduzido para o CST da tabela A, para o cliente do regime NORMAL.
     *
     * <p>A {@code tabicm} do ATUAL SISTEMAS guarda CSOSN ({@code 102}, {@code 103}, {@code 500}
     * na base de referência) e também um {@code cst}; o de-para só entra quando o regime
     * escolhido no portal é NORMAL e o CSOSN não existe na tabela A.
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
