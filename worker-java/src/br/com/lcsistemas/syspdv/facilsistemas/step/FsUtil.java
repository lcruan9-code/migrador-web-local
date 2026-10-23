package br.com.lcsistemas.syspdv.facilsistemas.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Leitura dos valores do FACIL SISTEMAS e as regras que se repetem entre os steps. */
final class FsUtil {

    private FsUtil() { }

    static final String MAPA_UNIDADE     = "mapaUnidadeFs";
    static final String MAPA_CATEGORIA   = "mapaCategoriaFs";
    static final String MAPA_SUBCATEGORIA = "mapaSubcategoriaFs";
    static final String MAPA_FABRICANTE  = "mapaFabricanteFs";
    static final String MAPA_NCM         = "mapaNcmFs";
    static final String MAPA_CEST        = "mapaCestFs";
    static final String MAPA_ALIQUOTA    = "mapaAliquotaFs";
    static final String MAPA_FORNECEDOR  = "mapaFornecedorFs";
    static final String MAPA_CLIENTE     = "mapaClienteFs";

    static final String MARCA = "MIGRACAO FACIL SISTEMAS";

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

    /** Data do FACIL no formato do LC. As colunas são DATE de verdade — não há sentinela. */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** NCM só vale com 8 dígitos. Na base de referência 5.971 dos 5.973 produtos têm. */
    static String normNcm(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 8 || "00000000".equals(s)) return "";
        return s;
    }

    /** CEST só vale com 7 dígitos. Na base de referência 4.897 têm, 1.075 são nulos. */
    static String normCest(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 7 || "0000000".equals(s)) return "";
        return s;
    }

    /**
     * O código de barras que presta, ou "".
     *
     * <p>O script do setor joga o {@code PRODUTO_CODIGO_BARRAS} direto na coluna, sem olhar.
     * Esta base tem 194 produtos com 3, 4, 5 ou 6 dígitos ali — numeração interna da loja, não
     * GTIN —, e no PDV isso vira leitura errada. Vale a regra da casa: só 8 a 14 dígitos. O
     * {@code AjusteGeralStep} ainda confere o dígito verificador do que sobrar.
     *
     * <p>Dos 5.973 produtos, 5.928 têm algo preenchido e 5.503 são EAN-13.
     */
    static String normBarras(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() < 8 || s.length() > 14) return "";
        return s.matches("0+") ? "" : s;
    }

    /**
     * O telefone como a origem tem, só com os dígitos.
     *
     * <p><b>O script do setor manda {@code mysql.formatar_telefone(fone, 61)}</b> — o DDD de
     * Brasília, que é o default do modelo de script do setor e não tem nada a ver com esta
     * loja (os CEPs são 299xx, Espírito Santo). Inventar um DDD errado é pior que não ter
     * DDD: o número passa a discar para outra pessoa. Então o número entra como está, e quem
     * precisar completa. Quantos vieram sem DDD vai no log do step.
     */
    static String fone(String bruto) {
        return (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
    }

    /** Número de telefone sem DDD (8 ou 9 dígitos), para a contagem do log. */
    static boolean foneSemDdd(String digitos) {
        return digitos != null && (digitos.length() == 8 || digitos.length() == 9);
    }

    /**
     * O CST de PIS/COFINS/IPI, que tem <b>dois</b> dígitos.
     *
     * <p>A origem guarda {@code CST_PIS_ID}, {@code CST_COFINS_ID} e {@code CST_IPI_ID} em
     * {@code VARCHAR(3)}, e o destino tem {@code varchar(2)}. Um {@code fit} cortaria pela
     * frente e transformaria {@code '099'} em {@code '09'} — outro código. Aqui ficam os
     * <b>dois últimos</b> dígitos, completando com zero à esquerda quando vier só um.
     */
    static String normCstDoisDigitos(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.isEmpty()) return "";
        if (s.length() > 2) s = s.substring(s.length() - 2);
        return s.length() == 1 ? "0" + s : s;
    }

    /**
     * O cadastro genérico de balcão, que <b>não</b> entra no LC.
     *
     * <p>Regra fixa da casa (contrato seção 5): o LC já traz o seu consumidor de fábrica, e
     * migrar o da origem deixa o cadastro duplicado. Nesta base são o {@code CLIENTES_ID 1}
     * ("CONSUMIDOR FINAL", 185.532 títulos, nenhum em aberto) e o {@code 57}
     * ("SAIDA DE ESTOQUE", 2 títulos, nenhum em aberto) — nada de financeiro se perde.
     *
     * <p>Comparando o <b>nome</b> e não o código porque o código muda de loja para loja.
     * Palavra inteira, não prefixo: "CONSUMIDORA DE ALIMENTOS LTDA" é um cliente de verdade e
     * um {@code startsWith("CONSUMIDOR")} a descartaria em silêncio.
     */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase().replaceAll("\\s+", " ");
        if (n.isEmpty()) return true;
        for (String g : new String[]{ "BALCAO", "BALCAO LOJA", "CONSUMIDOR",
                                      "CONSUMIDOR FINAL", "CONSUMIDOR PADRAO",
                                      "CLIENTE FINAL", "CLIENTE PADRAO",
                                      "A VISTA", "AVISTA", "PADRAO",
                                      "SAIDA DE ESTOQUE", "SAIDAS", "SAIDA" }) {
            if (n.equals(g)) return true;
        }
        return false;
    }

    /** O nome genérico que o script do setor deixa de fora do cadastro. */
    static boolean generico(String nome, String[] genericos) {
        String n = FsCidades.normalizar(nome);
        for (String g : genericos) {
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
}
