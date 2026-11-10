package br.com.lcsistemas.syspdv.hos.step;

import java.util.Map;

/**
 * O de-para fiscal do HOS.
 *
 * <h3>Onde mora a tributação nesta origem</h3>
 *
 * <p>Não é em {@code PRODUTOS.CST} (DOUBLE, vale 0 ou nulo) nem em {@code ORIGEM_CST}
 * (INTEGER, vale 0 nos 65.817 produtos). É em <b>{@code PRODUTOS.ALIQUOTA}</b>, que é
 * <b>texto</b> — "ICMS 18%", "SUBSTITUIÇÃO", "ISENTO" — e casa com
 * {@code TRIBUTACAO_ICMS.ALIQUOTA}, que por sua vez dá o código em
 * {@code TRIBUTACAO_ICMS.CST}.
 *
 * <p>Medido em 10/11/2026: casam <b>65.816 dos 65.817</b> produtos (o que sobra tem
 * {@code ALIQUOTA} nula). A tabela tem 272 linhas e 16 alíquotas distintas, com só dois
 * códigos: <b>102</b> (245 linhas, as alíquotas normais e as isenções) e <b>500</b>
 * (27 linhas, a SUBSTITUIÇÃO).
 *
 * <h3>Os dois ramos, pelo regime do portal</h3>
 *
 * <p>Os códigos da origem já são <b>CSOSN</b> (tabela B). O contrato §5 manda ramificar pelo
 * regime, nunca resolver as duas tabelas em sequência:
 * <ul>
 *   <li><b>SIMPLES</b> → tabela B: 102 e 500 já são válidos e passam direto;</li>
 *   <li><b>NORMAL</b> → tabela A: 102 vira <b>00</b> (tributada integralmente) e 500 vira
 *       <b>60</b> (ICMS já retido por substituição). É o que o script do setor faz.</li>
 * </ul>
 *
 * <h3>A alíquota que o script não leva — e por que ela importa</h3>
 *
 * <p>O script do setor não preenche {@code trib_icmsaliqsaida}. Só que é por essa coluna que
 * o {@code GrupoTributacaoStep} agrupa: sem ela, os 65.817 produtos caem num único grupo com
 * <b>ICMS 0%</b>, e o PDV do cliente deixa de cobrar o imposto. Como a alíquota está escrita
 * dentro do próprio texto ("ICMS 17,50%"), {@link #aliquotaIcms} a extrai de lá. As três
 * descrições sem percentual — ISENTO, NÃO INCIDENTE e SUBSTITUIÇÃO — valem 0, que é o certo:
 * nas duas primeiras não há imposto, e na terceira ele já foi retido antes.
 */
final class HosTributacao {

    private HosTributacao() { }

    /** CFOP de venda com substituição tributária (contrato §5). */
    static final int CFOP_ST = 355;
    /** CFOP de venda dentro do estado, sem ST. */
    static final int CFOP_PADRAO = 289;

    /** O CSOSN de quem não casou com a tabela de tributação da origem. */
    static final String CSOSN_PADRAO = "102";
    /** O CST equivalente, no Regime Normal. */
    static final String CST_PADRAO = "00";

    /** O código da origem que significa "ICMS retido por substituição tributária". */
    private static final String ORIGEM_ST = "500";

    /** O código da origem já limpo: só dígitos, sem espaço de CHAR. */
    static String codigoOrigem(String cstOrigem) {
        String s = HosUtil.somenteDigitos(cstOrigem);
        return s.replaceFirst("^0+(?=.)", "");
    }

    /** Tem substituição tributária? Nesta origem é só o 500 (27 linhas, a SUBSTITUIÇÃO). */
    static boolean temSt(String cstOrigem) {
        String c = codigoOrigem(cstOrigem);
        return ORIGEM_ST.equals(c) || "60".equals(c);
    }

    /** O CFOP acompanha o CST (contrato §5): 355 onde há ST, 289 no resto. */
    static int resolverCfop(String cstOrigem) {
        return temSt(cstOrigem) ? CFOP_ST : CFOP_PADRAO;
    }

    /**
     * O CSOSN para o Simples. Segue a cadeia do script do setor; nesta base só 102 e 500
     * aparecem, e os dois passam direto por já serem CSOSN válidos.
     */
    static String codigoSimples(String cstOrigem) {
        String c = codigoOrigem(cstOrigem);
        if (c.isEmpty())                                   return CSOSN_PADRAO;
        if (c.equals("0") || c.equals("10") || c.equals("20")) return "102";
        if (c.equals("40") || c.equals("50") || c.equals("51")) return "300";
        if (c.equals("60"))                                return "500";
        if (c.equals("90"))                                return "900";
        return c;
    }

    /** O CST para o Regime Normal. Mesma cadeia do script. */
    static String codigoNormal(String cstOrigem) {
        String c = codigoOrigem(cstOrigem);
        if (c.isEmpty())        return CST_PADRAO;
        if (c.equals("400"))    return "41";
        if (c.equals("500"))    return "60";
        if (c.equals("102"))    return "00";
        return c;
    }

    /**
     * O id de {@code lc_sistemas.cst} do produto, pelo regime do portal.
     *
     * <p>Quando o código traduzido não existe no destino, cai no padrão do regime em vez de
     * deixar o produto sem CST — produto sem CST não entra em grupo de tributação nenhum.
     */
    static Integer resolverCst(boolean simples, String cstOrigem,
                               Map<String, Integer> mapaCstA,
                               Map<String, Integer> mapaCstB) {
        if (simples) {
            Integer id = mapaCstB.get(codigoSimples(cstOrigem));
            return id != null ? id : mapaCstB.get(CSOSN_PADRAO);
        }
        Integer id = mapaCstA.get(codigoNormal(cstOrigem));
        return id != null ? id : mapaCstA.get(CST_PADRAO);
    }

    /**
     * A alíquota de ICMS escrita dentro da descrição da origem.
     *
     * <p>As 16 descrições medidas em 10/11/2026: ICMS 07%, 09%, 12%, 15%, 17%, 17,50%, 18%,
     * 19%, 25%, 26%, 27%, 32%, 36% — mais ISENTO, NÃO INCIDENTE e SUBSTITUIÇÃO, que não têm
     * percentual e valem 0.
     *
     * <p>Aceita vírgula e ponto como separador decimal.
     */
    static double aliquotaIcms(String descricao) {
        String s = HosUtil.txt(descricao);
        if (s.isEmpty()) return 0.0;

        StringBuilder num = new StringBuilder();
        boolean achouDigito = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') { num.append(c); achouDigito = true; }
            else if ((c == ',' || c == '.') && achouDigito) { num.append('.'); }
            else if (achouDigito) break;     // acabou o número
        }
        if (!achouDigito) return 0.0;

        String n = num.toString();
        if (n.endsWith(".")) n = n.substring(0, n.length() - 1);
        try {
            double v = Double.parseDouble(n);
            // Alíquota de ICMS é percentual: acima de 100 é outra coisa, não alíquota.
            return (v >= 0 && v <= 100) ? v : 0.0;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
