package br.com.lcsistemas.syspdv.gigatron.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * GIGATRON — as regras que não dependem de banco, num lugar só.
 *
 * <h3>O produto desta origem é o PAR (produto, grade)</h3>
 *
 * <p>{@code PRODUTOS} tem 3.200 linhas, mas quem carrega preço, custo, saldo, unidade,
 * código de barras e referência é {@code PRODUTOS_GRADE} — 4.575 pares
 * {@code (COD_PRODUTO, COD_GRADE)}. Todas as tabelas satélite têm a grade na chave
 * primária. Por isso o produto do LC é o par, não a linha de {@code PRODUTOS}: migrar por
 * {@code COD_PRODUTO} jogaria fora o preço e o código de barras das outras grades.
 *
 * <p>{@code COD_GRADE} <b>não é único no banco</b> — só dentro do produto (93 valores
 * aparecem em mais de um produto, como {@code PT}, {@code BC}, {@code PRETO}). A chave é
 * sempre o par. O valor {@code *} é o marcador de "produto sem grade": 2.234 produtos.
 */
final class GigatronUtil {

    /** O valor que a origem usa para dizer "este produto não tem grade". */
    static final String SEM_GRADE = "*";

    /** Empresa única desta base; todas as tabelas satélite são por COD_EMPRESA. */
    static final int COD_EMPRESA = 1;

    /**
     * Nomes que identificam o balcão. Comparação por <b>nome inteiro</b>, nunca
     * {@code contains}: a base tem o cliente "CONDOMINIO ALTO DA BOA VISTA", que um
     * {@code contains("A VISTA")} derrubaria junto com os títulos dele.
     */
    private static final Set<String> NOMES_BALCAO = new HashSet<String>(Arrays.asList(
        "VENDA A CONSUMIDOR", "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE BALCAO",
        "BALCAO", "A VISTA", "GERAL", "DIVERSOS"));

    private GigatronUtil() { }

    /** Trim null-safe. */
    static String s(String v) { return v == null ? "" : v.trim(); }

    /** Lê a coluna como texto já aparado. */
    static String txt(ResultSet rs, String col) throws SQLException {
        return s(rs.getString(col));
    }

    /** A chave única do produto nesta origem. */
    static String par(String produto, String grade) {
        return s(produto) + "\u0001" + s(grade);
    }

    static String par(ResultSet rs, String colProduto, String colGrade) throws SQLException {
        return par(rs.getString(colProduto), rs.getString(colGrade));
    }

    /** {@code true} quando a grade é de verdade, e não o marcador {@code *}. */
    static boolean temGrade(String grade) {
        String g = s(grade);
        return !g.isEmpty() && !SEM_GRADE.equals(g);
    }

    /**
     * O nome que vai para o LC.
     *
     * <p>Os produtos com mais de uma grade repetem o mesmo {@code DESC_PRODUTO} em todas
     * elas. Sem o sufixo, o operador abriria o LC com linhas idênticas e nenhuma forma de
     * saber qual é a preta e qual é a branca.
     */
    static String nomeComGrade(String descricao, String grade) {
        String nome = s(descricao);
        if (!temGrade(grade)) return nome;
        return nome.isEmpty() ? s(grade) : nome + " (" + s(grade) + ")";
    }

    /** Só os dígitos. */
    static String soDigitos(String v) {
        String t = s(v);
        StringBuilder sb = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /** {@code true} quando a string só tem zeros (ou está vazia). */
    private static boolean soZeros(String digitos) {
        for (int i = 0; i < digitos.length(); i++) {
            if (digitos.charAt(i) != '0') return false;
        }
        return true;
    }

    /**
     * CPF ou CNPJ, só quando o tamanho faz sentido.
     *
     * <p>{@code PESSOAS.CNPJ_CPF} é {@code varchar(14)} livre: dos 989 preenchidos, 404 têm
     * 11 dígitos, 564 têm 14 e <b>21 têm 1, 2, 10 ou 13</b> — esses não são documento, são
     * lixo de digitação, e entrar no LC como documento inválido é pior que entrar vazio.
     * O balcão vem com 11 zeros, que também não é documento.
     */
    static String documento(String v) {
        String d = soDigitos(v);
        if (d.length() != 11 && d.length() != 14) return "";
        return soZeros(d) ? "" : d;
    }

    /**
     * O código de barras do LC é {@code varchar(15)}.
     *
     * <p>Aqui <b>não</b> vale a regra de "ajusta e mantém": um código de barras cortado
     * deixa de ser aquele produto e vira o código de outro. Se não couber, entra vazio.
     */
    static String codigoBarras(String v) {
        String t = s(v);
        return t.length() > 15 ? "" : t;
    }

    /** MAIÚSCULA sem acento, para comparar nome com nome. */
    static String nome(String v) {
        String t = Normalizer.normalize(s(v), Normalizer.Form.NFD)
                             .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return t.replaceAll("\\s+", " ").trim().toUpperCase();
    }

    /**
     * O balcão não é cliente (contrato, seção 5).
     *
     * <p>Nesta base ele é o {@code COD_PESSOA = 2}, "VENDA A CONSUMIDOR", com
     * {@code CNPJ_CPF = '00000000000'}.
     */
    static boolean ehBalcao(String razaoSocial, String nomeFantasia) {
        return NOMES_BALCAO.contains(nome(razaoSocial))
            || NOMES_BALCAO.contains(nome(nomeFantasia));
    }

    /** Substituição tributária: é o que leva o CFOP para 355 (contrato, seção 5). */
    static boolean ehSubstituicao(String icmsCst) {
        String c = s(icmsCst);
        return "500".equals(c) || "0500".equals(c) || "60".equals(c) || "060".equals(c);
    }

    /**
     * O código tributário que vai para o LC.
     *
     * <p>A origem <b>tem</b> tributação de verdade, mas só em CSOSN: o
     * {@code PRODUTOS.COD_IMPOSTO} aponta para {@code IMPOSTOS_VARIACOES.ICMS_CST}, que
     * nesta base vale 102 (imposto 1), 500 (imposto 2) e 101 (imposto 3) — três códigos do
     * Simples. Como o contrato manda o regime vir do portal, o que se aproveita da origem é
     * só o fato de ser ou não <b>substituição tributária</b>; o código em si sai do regime.
     */
    static String codigoTributario(boolean simples, boolean substituicao) {
        if (simples) return substituicao ? "500" : "102";
        return substituicao ? "60" : "00";
    }

    /** O de-para código→id da tabela do regime: {@code B} para Simples, {@code A} para Normal. */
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
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return m;
    }

    /** Guarda o {@code double(12,4)} do destino de um valor absurdo da origem. */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v >  99999999.9999) return  99999999.9999;
        if (v < -99999999.9999) return -99999999.9999;
        return v;
    }
}
