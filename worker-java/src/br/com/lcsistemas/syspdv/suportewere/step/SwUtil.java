package br.com.lcsistemas.syspdv.suportewere.step;

/**
 * Regras do SUPORTEWERE que valem para mais de um step.
 *
 * <p>Pacote isolado de propósito: o SUPORTEWERE não importa step de negócio de nenhum outro
 * sistema, só o núcleo ({@code StepBase}, {@code core}, {@code engine}).
 */
final class SwUtil {

    private SwUtil() {}

    /** Os três bancos do ERP. A consulta SEMPRE qualifica a tabela com um destes. */
    static final String DB_CADASTRO   = "sg01cadastro.dbo.";
    static final String DB_ESTOQUE    = "sg01estoque.dbo.";
    static final String DB_FINANCEIRO = "sg01financeiro.dbo.";

    /** Cliente de balcão: não migra, e o título dele some junto. */
    static final int CODIGO_BALCAO = 99999;

    /**
     * Nomes dos mapas que os steps de cadastro publicam no contexto e o produto/título lê.
     *
     * <p>Ficam aqui, e não espalhados em literal dentro de cada step, porque um nome
     * escrito diferente dos dois lados não quebra o build: o mapa volta vazio e a migração
     * entrega produto sem categoria, calada.
     *
     * <p>Em todos, a <b>chave é o código da origem como texto</b> e o valor é o id do LC.
     */
    static final String MAPA_UNIDADE      = "swUnidade";
    static final String MAPA_CATEGORIA    = "swCategoria";
    static final String MAPA_SUBCATEGORIA = "swSubcategoria";
    static final String MAPA_FABRICANTE   = "swFabricante";
    static final String MAPA_NCM          = "swNcm";          // chave = NCM de 8 dígitos
    static final String MAPA_CEST         = "swCest";         // chave = CEST de 7 dígitos
    static final String MAPA_FORNECEDOR   = "swFornecedor";
    static final String MAPA_CLIENTE      = "swCliente";
    /** {@code codigotributario → id} da tabela 'A' do LC: CST, do regime NORMAL. */
    static final String MAPA_CST_A        = "swCstA";
    /** {@code codigotributario → id} da tabela 'B' do LC: CSOSN, do regime SIMPLES. */
    static final String MAPA_CST_B        = "swCstB";

    static String s(String v) { return v == null ? "" : v.trim(); }

    static String soDigitos(String v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder(v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /**
     * GTIN de verdade: tamanho 8, 12, 13 ou 14 <b>e</b> dígito verificador correto.
     *
     * <p>Conferir só o tamanho não bastaria nesta base: dos 33.241 códigos de 13 dígitos,
     * <b>1.602 têm o dígito verificador errado</b> e outros 1.676 são o código interno
     * completado com zeros ({@code 0000000000003}), que passa em qualquer teste de tamanho.
     * Os dois grupos iriam para o PDV como código de barras e nenhum leitor acharia.
     */
    static boolean ehGtin(String bruto) {
        String v = s(bruto);
        if (v.isEmpty() || !v.equals(soDigitos(v))) return false;
        int n = v.length();
        if (n != 8 && n != 12 && n != 13 && n != 14) return false;

        int soma = 0, peso = 3;
        for (int i = n - 2; i >= 0; i--) {
            soma += (v.charAt(i) - '0') * peso;
            peso = (peso == 3) ? 1 : 3;
        }
        int dv = (10 - (soma % 10)) % 10;
        return dv == (v.charAt(n - 1) - '0');
    }

    /**
     * {@code true} quando a "barra" é só o código interno do produto, com ou sem zeros à
     * frente — {@code 258} e {@code 0000000000258} para o produto 258.
     *
     * <p>São 1.876 linhas assim (1.676 completadas com zero + 200 puras). Não é código de
     * barras: é o próprio código, que já vai em {@code produto.codigo}.
     */
    static boolean ehEcoDoCodigo(String barra, int codigoProduto) {
        String v = soDigitos(barra);
        if (v.isEmpty()) return false;
        try {
            return Long.parseLong(v) == codigoProduto;
        } catch (NumberFormatException e) {
            return false;   // 20 dígitos de zero não cabem em long, e também não são barra
        }
    }

    /**
     * Telefone só com dígito, com o DDD na frente.
     *
     * <p>A origem guarda DDD e número separados e nenhum dos dois é confiável: o DDD vem com
     * 2, 3 e até 4 dígitos (há {@code 0000}) e o número varia de 5 a 9 dígitos; em fornecedor
     * um deles ainda vem formatado ({@code (11)5508-...}). DDD que não tenha 2 dígitos é
     * descartado e entra o padrão do estado.
     *
     * @return só dígitos, ou vazio quando não sobra número aproveitável.
     */
    static String telefone(String ddd, String numero, String dddPadrao) {
        String n = soDigitos(numero);
        if (n.isEmpty() || soZeros(n)) return "";   // "00000000" e afins não são telefone
        String d = soDigitos(ddd);
        if (d.length() != 2 || "00".equals(d)) d = soDigitos(dddPadrao);
        // Número que já veio com o DDD colado (10 ou 11 dígitos) não leva outro na frente.
        if (n.length() >= 10) return n;
        return d.isEmpty() ? n : d + n;
    }

    /** Mapa publicado por um step de cadastro; vazio (não nulo) quando ninguém publicou. */
    @SuppressWarnings("unchecked")
    static java.util.Map<String, Integer> mapa(
            br.com.lcsistemas.syspdv.core.MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return (o instanceof java.util.Map)
            ? (java.util.Map<String, Integer>) o
            : new java.util.HashMap<String, Integer>();
    }

    static void setIntOrNull(java.sql.PreparedStatement pst, int idx, Integer v)
            throws java.sql.SQLException {
        if (v != null) pst.setInt(idx, v.intValue());
        else pst.setNull(idx, java.sql.Types.INTEGER);
    }

    /** Protege o {@code double(12,4)} do destino de valor absurdo. */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    private static boolean soZeros(String v) {
        for (int i = 0; i < v.length(); i++) {
            if (v.charAt(i) != '0') return false;
        }
        return true;
    }
}
