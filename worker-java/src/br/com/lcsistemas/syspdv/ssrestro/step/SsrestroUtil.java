package br.com.lcsistemas.syspdv.ssrestro.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * SS RESTRO — projeção adaptativa e regras que não dependem de banco.
 *
 * <p><b>Por que todo identificador sai entre colchetes e com apelido sem acento.</b> O schema
 * do SS RESTRO é escrito em português <i>com acento</i>: {@code Produtos_Inventários},
 * {@code Descrição}, {@code Endereço}, {@code Lançamentos}, {@code Históricos},
 * {@code Garçon}, {@code Usuário}, {@code Número}, {@code Período}. Colchete é o que o SQL
 * Server aceita para qualquer nome, e o apelido ASCII faz o step ler sempre por
 * {@code rs.getString("descricao")} — sem depender de como o acento atravessou o driver.
 *
 * <p><b>Por que projeção adaptativa.</b> Esta é a primeira base de SS RESTRO medida (banco
 * RECANTO, SQL Server 2014, 109 tabelas). Não se sabe se a próxima traz as mesmas colunas, e
 * pedir coluna inexistente derruba o job inteiro <i>depois</i> de restaurar um .bak de 130 MB.
 * Cada step sonda a tabela e projeta {@code CAST(NULL AS tipo) AS apelido} para o que faltar —
 * mesmo idioma de {@code nortesys/NortesysCol} e {@code whitelabel/EsquemaWhitelabel}.
 *
 * <p><b>Por que tudo vira texto.</b> Regra da casa: nada de {@code rs.getInt()} /
 * {@code rs.getDouble()} direto na origem. Tudo é lido como String e convertido por
 * {@code StepBase.numBR} / {@code StepBase.toIntOrNull} / {@link #chave(String)}.
 */
public final class SsrestroUtil {

    /** O schema da origem: o banco restaurado do .bak tem tudo em dbo. */
    static final String ORIGEM = "dbo";

    /** Cadastro genérico do balcão nesta origem: {@code Clientes.Código = 0}, "(GERAL)". */
    static final String CODIGO_BALCAO = "0";

    private SsrestroUtil() { }

    // ── Projeção adaptativa ──────────────────────────────────────────────────

    /** A coluna existe no conjunto sondado? (comparação case-insensitive, acento incluso) */
    public static boolean tem(Set<String> cols, String coluna) {
        return cols != null && coluna != null && cols.contains(coluna.trim().toUpperCase());
    }

    /**
     * Projeção textual: {@code CAST(alias.[Coluna] AS VARCHAR(len)) AS apelido} quando existe,
     * {@code CAST(NULL AS VARCHAR(len)) AS apelido} quando não.
     *
     * @param coluna  o nome real na origem, com acento e caixa como ela escreve
     * @param apelido o nome ASCII pelo qual o step lê o resultado
     */
    public static String txt(Set<String> cols, String alias, String coluna, String apelido, int len) {
        String tipo = "VARCHAR(" + len + ")";
        if (!tem(cols, coluna)) return "CAST(NULL AS " + tipo + ") AS " + apelido;
        return "CAST(" + ref(alias, coluna) + " AS " + tipo + ") AS " + apelido;
    }

    /** Projeção de data/hora sem CAST (para ler com {@code StepBase.safeGetDate}). */
    public static String data(Set<String> cols, String alias, String coluna, String apelido) {
        if (!tem(cols, coluna)) return "CAST(NULL AS DATETIME) AS " + apelido;
        return ref(alias, coluna) + " AS " + apelido;
    }

    /** Identificador entre colchetes — o schema desta origem é acentuado. */
    public static String id(String nome) {
        return "[" + nome.replace("]", "]]") + "]";
    }

    private static String ref(String alias, String coluna) {
        return (alias == null || alias.isEmpty()) ? id(coluna) : alias + "." + id(coluna);
    }

    // ── Normalização ─────────────────────────────────────────────────────────

    /** trim seguro (null → ""). */
    public static String s(String v) {
        return v != null ? v.trim() : "";
    }

    public static String txt(ResultSet rs, String col) throws SQLException {
        return s(rs.getString(col));
    }

    /** Só os dígitos. */
    public static String soDigitos(String v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (Character.isDigit(c)) sb.append(c);
        }
        return sb.toString();
    }

    /**
     * Normaliza um "código" de origem para servir de CHAVE de mapa em memória.
     *
     * <p>O mesmo código chega como {@code "12"}, {@code "012"} ou {@code "12.000"} conforme o
     * tipo real da coluna. Sem normalizar, o JOIN em memória erraria em silêncio e o título
     * ficaria sem cliente.
     */
    public static String chave(String v) {
        String t = s(v);
        if (t.isEmpty()) return "";
        int ponto = t.indexOf('.');
        String base = ponto >= 0 ? t.substring(0, ponto) : t;
        try {
            return String.valueOf(Long.parseLong(base.trim()));
        } catch (NumberFormatException e) {
            return t.toUpperCase();
        }
    }

    /** Sem acento, sem caixa e sem espaço nas pontas — para comparar nome com nome. */
    public static String nome(String v) {
        if (v == null) return "";
        String t = Normalizer.normalize(v.trim(), Normalizer.Form.NFD)
                             .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return t.toUpperCase();
    }

    /**
     * Leitura numérica tolerante, com a mesma regra do {@code StepBase.numBR}.
     *
     * <p>Existe porque {@code numBR} é {@code protected} e esta classe não é um step. O
     * {@code CAST(money AS VARCHAR)} do SQL Server devolve ponto decimal ("123.4500"), e a
     * regra só troca o separador quando há vírgula — então os dois caminhos concordam.
     */
    public static double num(ResultSet rs, String col) {
        try {
            return num(rs.getString(col));
        } catch (Exception e) {
            return 0.0;
        }
    }

    public static double num(String v) {
        try {
            if (v == null) return 0.0;
            String t = v.trim();
            if (t.isEmpty()) return 0.0;
            if (t.indexOf(',') >= 0) t = t.replace(".", "").replace(",", ".");
            t = t.replaceAll("[^0-9.+-]", "");
            if (t.isEmpty() || "-".equals(t) || "+".equals(t) || ".".equals(t)) return 0.0;
            return Double.parseDouble(t);
        } catch (Exception e) {
            return 0.0;
        }
    }

    /** Protege colunas double(12,4) do destino contra NaN/infinito/estouro. */
    public static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    /**
     * Diz se o nome é nome de cadastro de verdade — pelo menos uma letra ou um dígito.
     *
     * <p>Mesma guarda do BST, onde a origem trazia um registro cujo nome era só {@code ":"}.
     */
    public static boolean temNome(String nome) {
        if (nome == null) return false;
        for (int i = 0; i < nome.length(); i++) {
            if (Character.isLetterOrDigit(nome.charAt(i))) return true;
        }
        return false;
    }

    // ── Documento ────────────────────────────────────────────────────────────

    /**
     * CNPJ/CPF desta origem são {@code decimal(18,0)}: o zero à esquerda <b>se perde</b>.
     *
     * <p>Na base de referência os 5 CNPJs preenchidos chegaram com 12 e 13 dígitos — nenhum com
     * 14. Reconstruir o zero é obrigatório, senão o documento entra inválido no LC.
     *
     * @param tamanho 14 para CNPJ, 11 para CPF
     */
    public static String documento(String v, int tamanho) {
        String d = soDigitos(v);
        if (d.isEmpty()) return "";
        // Zero puro é "não tem", não documento.
        boolean sozero = true;
        for (int i = 0; i < d.length(); i++) if (d.charAt(i) != '0') { sozero = false; break; }
        if (sozero) return "";
        if (d.length() > tamanho) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = d.length(); i < tamanho; i++) sb.append('0');
        return sb.append(d).toString();
    }

    // ── Balcão ───────────────────────────────────────────────────────────────

    /**
     * O balcão da origem não vira cliente: o LC já traz o seu consumidor de fábrica.
     *
     * <p>Nesta origem o balcão é o {@code Código = 0}, de nome "(GERAL)" — e é nele que estão
     * 39.746 dos 45.251 títulos a receber, todos baixados. A comparação de nome é de palavra
     * inteira: com {@code startsWith} a "CONSUMIDORA DE ALIMENTOS LTDA" virava balcão, defeito
     * já vivido em outro sistema da casa.
     */
    public static boolean ehBalcao(String codigo, String nomeCliente) {
        if (CODIGO_BALCAO.equals(chave(codigo))) return true;
        String k = nome(nomeCliente);
        if (k.isEmpty()) return true;
        if (k.startsWith("(") && k.endsWith(")")) k = k.substring(1, k.length() - 1).trim();
        return k.equals("GERAL") || k.equals("CONSUMIDOR") || k.equals("CONSUMIDOR FINAL")
            || k.equals("CLIENTE BALCAO") || k.equals("BALCAO") || k.equals("A VISTA");
    }

    // ── Tributação ───────────────────────────────────────────────────────────

    /**
     * O código tributário do produto, pelo REGIME escolhido no portal.
     *
     * <p><b>Esta origem não tem classificação fiscal nenhuma:</b> não existe coluna de NCM,
     * CEST, CST nem CSOSN em nenhuma das 109 tabelas, o {@code Pedidos_Produtos.ICMS} é NULL em
     * todas as 123.815 linhas, e {@code Produtos.Tributação} é {@code 'I'} nos 276 produtos.
     * Com um único valor para tudo não há de-para a fazer: o regime decide sozinho, com o mesmo
     * par que o resto da casa usa quando a origem não informa situação tributária.
     *
     * <p>Não se inventa aqui o sentido fiscal do {@code 'I'}: a classificação de verdade o
     * cliente faz no LC depois, e migrar um CST adivinhado seria pior que migrar o genérico.
     */
    public static String codigoTributario(boolean simples) {
        return simples ? "102" : "00";
    }

    /** Os códigos da tabela do regime: B para o Simples (CSOSN), A para o Normal (CST). */
    public static Map<String, Integer> cstsDoRegime(Connection my, boolean simples) throws SQLException {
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

    /** Substituição tributária: é o que leva CFOP 355 em vez de 289. */
    public static boolean ehSubstituicao(String codigoTributario) {
        String v = s(codigoTributario);
        return v.equals("500") || v.equals("60");
    }

    // ── Origem ───────────────────────────────────────────────────────────────

    /** Diz se a tabela existe na origem — o schema do SS RESTRO varia por cliente. */
    public static boolean temTabela(Connection origem, String tabela) {
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = '"
                + ORIGEM + "' AND TABLE_NAME = '" + tabela.replace("'", "''") + "'");
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            return false;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
    }
}
