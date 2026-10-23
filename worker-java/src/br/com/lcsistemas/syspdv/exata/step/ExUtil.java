package br.com.lcsistemas.syspdv.exata.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Leitura dos valores do EXATA e as regras que se repetem entre os steps. */
final class ExUtil {

    private ExUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadeEx";
    static final String MAPA_CATEGORIA  = "mapaCategoriaEx";
    static final String MAPA_NCM        = "mapaNcmEx";
    static final String MAPA_CEST       = "mapaCestEx";
    static final String MAPA_FORNECEDOR = "mapaFornecedorEx";
    static final String MAPA_CLIENTE    = "mapaClienteEx";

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
     * {@code ATIVO} do EXATA: aqui a coluna diz quem <b>está</b> ativo, e o 'N' é que tira do
     * ar — o contrário do {@code BLOQUEIO} que outros sistemas usam.
     */
    static boolean ativo(String flag) {
        return !"N".equalsIgnoreCase((flag == null ? "" : flag).trim());
    }

    /** O 'S' das colunas de papel da {@code PESSOA} ({@code CLI}, {@code FORN}). */
    static boolean sim(String flag) {
        return "S".equalsIgnoreCase((flag == null ? "" : flag).trim());
    }

    /**
     * O código de barras, ou "".
     *
     * <p>Regra literal do script do setor: {@code if(length(codbarra)=13, codbarra, '')}. Nesta
     * base o campo quase sempre traz o texto <b>"SEM GTIN"</b> — só 9 dos 34 produtos têm EAN —,
     * e é por isso que o teste é de tamanho exato e não "tem dígitos".
     */
    static String normBarras(String bruto) {
        String s = (bruto == null ? "" : bruto).trim();
        return s.length() == 13 && s.matches("[0-9]+") ? s : "";
    }

    /**
     * O que sobrou do campo de barras e serve de referência.
     *
     * <p>O script joga o {@code codbarra} que não tem 13 caracteres na referência. O
     * {@code "SEM GTIN"} fica de fora: é o "sem código" deste sistema, não uma referência.
     */
    static String refDasBarras(String bruto) {
        String s = (bruto == null ? "" : bruto).trim().toUpperCase();
        if (s.isEmpty() || s.length() == 13 || s.startsWith("SEM ")) return "";
        return s;
    }

    /**
     * O cadastro genérico de balcão, que <b>não</b> entra no LC.
     *
     * <p>Regra fixa da casa (contrato seção 5): o LC já traz o seu consumidor de fábrica, e
     * migrar o da origem deixa o cadastro duplicado. Também vale para a pessoa que é
     * fornecedor: o "CONSUMIDOR FINAL" da origem não é fornecedor de nada.
     *
     * <p>Comparando o <b>nome</b> e não o código porque o código muda de loja para loja; o nome
     * é sempre uma destas formas.
     */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase().replaceAll("\s+", " ");
        if (n.isEmpty()) return true;
        // Palavra inteira, nao prefixo: "CONSUMIDORA DE ALIMENTOS LTDA" e um cliente de
        // verdade e um startsWith("CONSUMIDOR") a descartaria em silencio.
        for (String g : new String[]{ "BALCAO", "BALCAO LOJA", "CONSUMIDOR",
                                      "CONSUMIDOR FINAL", "CONSUMIDOR PADRAO",
                                      "CLIENTE FINAL", "CLIENTE PADRAO",
                                      "A VISTA", "AVISTA", "PADRAO" }) {
            if (n.equals(g)) return true;
        }
        return false;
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
