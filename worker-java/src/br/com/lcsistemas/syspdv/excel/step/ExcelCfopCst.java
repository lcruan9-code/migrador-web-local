package br.com.lcsistemas.syspdv.excel.step;

/**
 * Qual CST/CSOSN usar quando a planilha traz <b>só o CFOP</b>.
 *
 * <p>É o caso comum do relatório que o cliente exporta: tem CFOP em quase toda linha e nenhuma
 * coluna de situação tributária. Sem isso o produto entraria com o CST padrão do regime, e o que
 * é substituição tributária — quase metade do cadastro de referência, 4.725 de 9.249 linhas em
 * 5405 — chegaria ao LC como venda tributada normal, fazendo o PDV cobrar de novo o ICMS que já
 * foi retido.
 *
 * <p>A conversão olha só o <b>fim</b> do CFOP, porque o primeiro dígito diz apenas se a operação
 * é dentro do estado (5), fora (6) ou exterior (7) — a natureza é a mesma:
 *
 * <ul>
 *   <li><b>405</b> — mercadoria com ST <b>retida anteriormente</b>: CSOSN 500 / CST 60. É o
 *       varejo revendendo o que já veio com o imposto pago;</li>
 *   <li><b>401 e 403</b> — venda com ST na condição de <b>substituto</b> (quem retém): CSOSN 201
 *       / CST 10;</li>
 *   <li><b>qualquer outro</b> (101, 102, 103, 104, 202…) — venda tributada normal: CSOSN 102 /
 *       CST 00.</li>
 * </ul>
 *
 * <p>Isenção e redução de base <b>não</b> se deduzem do CFOP (o mesmo 5102 serve a tributado e a
 * isento), então nada aqui tenta adivinhá-las: quem tem CST na planilha continua mandando nele.
 */
final class ExcelCfopCst {

    private ExcelCfopCst() { }

    /** CFOP de mercadoria com ST retida anteriormente. */
    private static final String FIM_ST_RETIDA = "405";
    /** CFOPs de venda na condição de substituto tributário. */
    private static final String FIM_ST_SUBSTITUTO_1 = "401";
    private static final String FIM_ST_SUBSTITUTO_2 = "403";

    /**
     * O código tributário a usar para o CFOP informado.
     *
     * @param cfop    o CFOP da planilha (com ou sem pontuação)
     * @param simples true para CSOSN (tabela 'B'), false para CST (tabela 'A')
     * @return o código, ou null quando o CFOP não é reconhecível
     */
    static String codigoTributario(String cfop, boolean simples) {
        String so = cfop == null ? "" : cfop.replaceAll("[^0-9]", "");
        if (so.length() != 4) return null;
        String fim = so.substring(1);
        if (FIM_ST_RETIDA.equals(fim))        return simples ? "500" : "60";
        if (FIM_ST_SUBSTITUTO_1.equals(fim)
            || FIM_ST_SUBSTITUTO_2.equals(fim)) return simples ? "201" : "10";
        return simples ? "102" : "00";
    }

    /** O CFOP normalizado (4 dígitos), ou vazio quando não é CFOP. */
    static String norm(String cfop) {
        String so = cfop == null ? "" : cfop.replaceAll("[^0-9]", "");
        return so.length() == 4 ? so : "";
    }
}
