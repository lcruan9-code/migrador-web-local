package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.paradox.BancoParadox;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Leitura dos valores do SIC e as regras de cadastro que se repetem entre os steps. */
final class SicUtil {

    private SicUtil() { }

    /** A chave onde o engine deixa a pasta dos {@code .DB}. */
    static final String CHAVE_BANCO = "bancoParadox";

    // ── Tabelas do SIC ──────────────────────────────────────────────────────
    static final String T_PRODUTO    = "TabEst1";
    static final String T_CATEGORIA  = "TabEst8";
    static final String T_FORNECEDOR = "TabFor";
    static final String T_CLIENTE    = "TabCli";
    static final String T_RECEBER    = "TabCr1";
    static final String T_PAGAR      = "TabCp1";

    static final String MAPA_CATEGORIA  = "mapaCategoriaSic";
    static final String MAPA_UNIDADE    = "mapaUnidadeSic";
    static final String MAPA_NCM        = "mapaNcmSic";
    static final String MAPA_CEST       = "mapaCestSic";
    static final String MAPA_FABRICANTE = "mapaFabricanteSic";
    static final String MAPA_FORNECEDOR = "mapaFornecedorSic";
    static final String MAPA_CLIENTE    = "mapaClienteSic";

    static BancoParadox banco(MigracaoContext ctx) {
        Object o = ctx.get(CHAVE_BANCO);
        if (o instanceof BancoParadox) return (BancoParadox) o;
        throw new IllegalStateException("A pasta dos .DB do Paradox nao foi aberta pelo engine.");
    }

    static List<Map<String, Object>> produtos(MigracaoContext ctx) {
        return banco(ctx).ler(T_PRODUTO);
    }

    static String txt(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        return v == null ? "" : String.valueOf(v).trim();
    }

    static String upper(Map<String, Object> r, String campo) {
        return txt(r, campo).toUpperCase();
    }

    /**
     * Número já convertido pelo leitor de Paradox; valor absurdo vira 0.
     *
     * <p>Chave e ligação ({@code Controle}, {@code LkSetor}) também chegam como número, porque
     * no Paradox são {@code AutoInc}/{@code Long} — por isso {@link #chave} existe.
     */
    static double num(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        if (!(v instanceof Number)) return 0;
        double d = ((Number) v).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d)) return 0;
        if (d > 99999999.9999 || d < -99999999.9999) return 0;
        return d;
    }

    /**
     * O valor de uma coluna de ligação como texto inteiro.
     *
     * <p>{@code Controle} e {@code LkCliente} são {@code AutoInc}/{@code Long} no Paradox e
     * chegam aqui como {@code Double}. Usar {@code String.valueOf} direto produziria
     * {@code "527.0"} de um lado e {@code "527"} do outro, e o mapa nunca casaria.
     *
     * @return {@code ""} quando a coluna está vazia ou não é número
     */
    static String chave(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        if (v instanceof Number) {
            long n = (long) ((Number) v).doubleValue();
            return n == 0 ? "" : String.valueOf(n);
        }
        String s = txt(r, campo);
        return s.isEmpty() || "0".equals(s) ? "" : s;
    }

    /** Data no formato que o LC espera ({@code yyyy-MM-dd}), ou {@code null} quando vazia. */
    static String data(Map<String, Object> r, String campo) {
        String s = txt(r, campo);
        return s.isEmpty() ? null : s;
    }

    /** NCM só vale com 8 dígitos. O SIC guarda no {@code CodIPI}, às vezes com ponto. */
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
     * O nome de cada setor por {@code Controle}.
     *
     * <p>O produto liga a categoria pelo {@code LkSetor}, que é o {@code Controle} da
     * {@code TabEst8}; já a categoria do LC é criada por <b>nome</b>, para não nascer repetida
     * quando o SIC tem dois setores com o mesmo texto. Este mapa é a ponte entre os dois.
     */
    static Map<String, String> setoresPorControle(MigracaoContext ctx) {
        Map<String, String> m = new HashMap<String, String>();
        for (Map<String, Object> r : banco(ctx).ler(T_CATEGORIA)) {
            String ctrl = chave(r, "Controle");
            String nome = upper(r, "Setor");
            if (!ctrl.isEmpty() && !nome.isEmpty()) m.put(ctrl, nome);
        }
        return m;
    }

    /**
     * O que já existe numa tabela de cadastro do destino, por nome.
     *
     * <p>A {@code unidade} do LC nasce com 36 linhas de fábrica (UN, KG, CX...). Inserir "UN"
     * de novo criaria uma unidade duplicada e o produto apontaria para a cópia — por isso o
     * step de unidade consulta isto antes de inserir.
     *
     * @param coluna a coluna que guarda o nome ({@code descricao} na unidade, {@code nome} nas outras)
     */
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
            // Tabela sem a coluna ou destino incompleto: segue sem reaproveitar nada.
            return m;
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* fim */ }
            try { if (st != null) st.close(); } catch (SQLException e) { /* fim */ }
        }
        return m;
    }

    /**
     * Limpa o nome do fabricante.
     *
     * <p>O campo do SIC vem sujo de marcação do operador — {@code ::}, {@code *},
     * {@code ()} e pontos soltos. O script manual resolvia com {@code replace} em cadeia, mas
     * ele <b>também apaga todo espaço</b>, e aí "SEIKO DO BRASIL" viraria "SEIKODOBRASIL".
     * Aqui só o lixo sai; o espaço entre palavras fica.
     */
    static String limparFabricante(String bruto) {
        String s = (bruto == null ? "" : bruto).toUpperCase();
        s = s.replace("::", " ").replace("*", " ").replace("()", " ");
        s = s.replaceAll("\\s+", " ").trim();
        // Ponto e vírgula sobrando nas pontas; ponto no meio de sigla fica (I.C.MELO).
        s = s.replaceAll("^[.,;\\-]+", "").replaceAll("[.,;\\-]+$", "").trim();
        return s;
    }
}
