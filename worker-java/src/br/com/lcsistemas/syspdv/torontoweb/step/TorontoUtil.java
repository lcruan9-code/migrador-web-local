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

    /**
     * CST de PIS/COFINS de saída quando a origem não tem nenhum.
     *
     * <p><b>MEDIDO em 16/12/2026:</b> a tabela {@code produto} desta origem <b>não tem
     * coluna de CST de PIS nem de COFINS</b> — só {@code pRetPIS}/{@code pRetCOFINS}, que
     * são percentuais de RETENÇÃO, coisa diferente. 99 ("Outras Operações") é o mesmo
     * valor que o projeto já usa nesse caso (ver {@code AtProdutoStep.CST_PIS_SEM}).
     */
    static final String CST_PIS_COFINS_SEM = "99";

    static String s(String v) { return v == null ? "" : v.trim(); }

    /**
     * Filtro de linha apagada, para colar no WHERE.
     *
     * <p>Esta origem apaga por marcação, não de verdade: a coluna {@code sr_deleted} fica
     * com {@code 'T'} e a linha continua na tabela. <b>MEDIDO em 16/12/2026:</b> em
     * {@code consumidorvenda} são 2 linhas marcadas, e <b>as 2 estão entre as 44 notas de
     * saída</b> — sem este filtro elas viram cliente no LC. Nas outras tabelas do escopo
     * (produto, fontederecursos, produtoestoque, produtofornecedor) a coluna está vazia
     * em todas as linhas hoje, mas o filtro vai junto: é a mesma origem.
     */
    static final String NAO_APAGADO = "COALESCE(%s.sr_deleted, '') <> 'T'";

    static String naoApagado(String apelido) {
        return NAO_APAGADO.replace("%s", apelido);
    }

    /**
     * Lê um campo de "sim/não" da origem sem supor o tipo.
     *
     * <p>Esta origem mistura {@code bit}, {@code tinyint} e {@code char} nas flags
     * ({@code LePeso}, {@code AceitaFracao}, {@code Desativado}), então {@code getBoolean}
     * sozinho não serve. Vazio, NULL, {@code 0}, {@code N} e {@code F} são falso.
     */
    static boolean flag(ResultSet rs, String coluna) throws SQLException {
        String v = s(rs.getString(coluna));
        if (v.isEmpty()) return false;
        char c = Character.toUpperCase(v.charAt(0));
        return c != '0' && c != 'N' && c != 'F';
    }

    /**
     * Cidade/estado a usar quando a linha não traz IBGE que case com o destino: o que o
     * operador escolheu no portal.
     *
     * <p>Antes isto caía em {@code 0}, que satisfaz o NOT NULL e não aponta para cidade
     * nenhuma — o cadastro chegava ao LC sem municipio.
     */
    static int[] cidadePadrao(br.com.lcsistemas.syspdv.core.MigracaoContext ctx) {
        return new int[] { ctx.getConfig().getCidadeDefaultId(),
                           ctx.getConfig().getEstadoDefaultId() };
    }

    /**
     * Resolve cidade/estado do destino pelo IBGE da linha, caindo no padrão do operador.
     *
     * @return {@code int[]{id_cidade, id_estado}}
     */
    static int[] cidadeDoIbge(Map<Integer, int[]> mapa, String ibgeBruto, int[] padrao) {
        String ibge = s(ibgeBruto).replaceAll("[^0-9]", "");
        if (!ibge.isEmpty() && mapa != null) {
            try {
                int[] par = mapa.get(Integer.valueOf(Integer.parseInt(ibge)));
                if (par != null) return new int[] { par[0], par[1] };
            } catch (NumberFormatException e) { /* IBGE torto: cai no padrao */ }
        }
        return padrao;
    }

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
