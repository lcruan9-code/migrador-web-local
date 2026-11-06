package br.com.lcsistemas.syspdv.shoficina.step;

import java.util.Map;

/**
 * O de-para fiscal do SHOFICINA — e a correção de um defeito que deixava <b>180 dos 193</b>
 * produtos sem situação tributária nenhuma.
 *
 * <h3>O que foi medido (base de referência, 06/11/2026, 193 itens)</h3>
 *
 * <p>{@code ITENS.C_CST} tem seis valores:
 * <pre>
 *   20 → 130    60 → 49    400 → 6    00 → 5    10 → 2    90 → 1
 * </pre>
 * e {@code ITENS.C_CST_O} tem quatro: {@code 0} (172), {@code 2} (18), {@code 5} (2),
 * {@code 4} (1) — todos dentro da tabela de <b>origem da mercadoria</b>, nenhum fora dela.
 * É o {@code origem_produto} do LC, e o script do setor o lê na consulta de conferência e
 * depois o joga fora.
 *
 * <h3>O defeito do script</h3>
 *
 * <p>O script converte CST para CSOSN em cinco casos ({@code 0→102}, {@code 40→300},
 * {@code 10→201}, {@code 53→102}, {@code 99→900}), deixa o resto como está, e junta
 * <b>só na tabela B</b> ({@code where c.tabela = 'B'}). Confrontando com os valores que a
 * base realmente tem:
 *
 * <ul>
 *   <li>{@code 20} (<b>130 produtos</b>): não vira nada, e não existe CSOSN 20 → sem CST;</li>
 *   <li>{@code 60} (<b>49 produtos</b>): idem. É o mais grave — CST 60 é mercadoria com o
 *       ICMS já retido por substituição tributária, e sem ele o PDV cobra o imposto de
 *       novo;</li>
 *   <li>{@code 90} (1 produto): idem (a regra do script é para {@code 99}, não {@code 90});</li>
 *   <li>só {@code 00} → 102, {@code 10} → 201 e os 6 que já trazem {@code 400} casam.</li>
 * </ul>
 *
 * <p>Total: <b>180 de 193</b> produtos ficariam com {@code id_cst} nulo, e sem CST o produto
 * não entra em grupo de tributação nenhum.
 *
 * <h3>E não existe caminho para o Regime Normal</h3>
 *
 * <p>O script tem só o ramo do Simples. O contrato §5 manda ramificar pelo regime do portal,
 * e é o que esta classe faz — tabela A (CST) no Normal, tabela B (CSOSN) no Simples, nunca
 * as duas em sequência.
 */
final class ShoficinaTributacao {

    private ShoficinaTributacao() { }

    /** CFOP de venda com substituição tributária (contrato §5). */
    static final int CFOP_ST = 355;
    /** CFOP de venda dentro do estado, sem ST. */
    static final int CFOP_PADRAO = 289;

    /** O CST que o produto recebe quando a origem não diz nada. */
    static final String CST_PADRAO = "00";
    /** O CSOSN equivalente, no Simples. */
    static final String CSOSN_PADRAO = "102";

    /**
     * A origem da mercadoria, de {@code C_CST_O}. Um dígito de 0 a 8; fora disso, nacional.
     */
    static String origem(String cCstO) {
        String s = ShUtil.txt(cCstO);
        if (s.isEmpty()) return "0";
        char c = s.charAt(s.length() - 1);   // '0', '2'… vêm com 1 dígito nesta base
        return (c >= '0' && c <= '8') ? String.valueOf(c) : "0";
    }

    /**
     * O CST normalizado da origem: dois dígitos.
     *
     * <p>Devolve {@code ""} quando o valor já é um <b>CSOSN</b> de três dígitos — é o caso
     * dos 6 produtos com {@code 400} nesta base, em que alguém digitou o código do Simples
     * no campo do CST. Esses não têm CST de verdade para o Regime Normal.
     */
    static String cst(String cCst) {
        String s = ShUtil.txt(cCst);
        if (s.isEmpty()) return CST_PADRAO;
        if (s.length() == 3 && s.matches("[1-9][0-9]{2}")) return "";   // é CSOSN, não CST
        String so = s.replaceAll("[^0-9]", "");
        if (so.isEmpty()) return CST_PADRAO;
        if (so.length() == 1) so = "0" + so;
        return so.length() > 2 ? so.substring(so.length() - 2) : so;
    }

    /** O CSOSN que a origem já traz pronto, ou {@code ""} se o campo é um CST. */
    static String csosnDireto(String cCst) {
        String s = ShUtil.txt(cCst);
        return (s.length() == 3 && s.matches("[1-9][0-9]{2}")) ? s : "";
    }

    /**
     * O CST tem substituição tributária? CST 10, 30, 60 e 70 são os quatro em que o ICMS é
     * cobrado por ST. Nesta base: 49 produtos no 60 e 2 no 10.
     */
    static boolean temSt(String cst) {
        String c = ShUtil.txt(cst);
        return c.equals("10") || c.equals("30") || c.equals("60") || c.equals("70");
    }

    /**
     * O CSOSN equivalente ao CST, para o Simples Nacional.
     *
     * <p>As cinco primeiras linhas são as do script do setor. As outras três são as que
     * faltavam e que deixavam 180 produtos sem CST:
     * <ul>
     *   <li><b>60 → 500</b> ("ICMS cobrado anteriormente por substituição"): é a tradução
     *       direta, e sem ela 49 produtos com ST perderiam a marca;</li>
     *   <li><b>20 → 102</b>: o Simples não tem redução de base de cálculo, então o
     *       equivalente é a tributação com permissão de crédito — o mesmo destino que o
     *       script já dá ao CST 00 e ao 53;</li>
     *   <li><b>90 → 900</b> ("Outros"), que é a regra que o script escreveu para o 99.</li>
     * </ul>
     */
    static String codigoSimples(String cst) {
        String c = ShUtil.txt(cst);
        if (c.equals("40")) return "300";
        if (c.equals("60")) return "500";
        if (c.equals("10")) return "201";
        if (c.equals("90") || c.equals("99")) return "900";
        return CSOSN_PADRAO;                 // 00, 20, 53 e o que não tiver regra
    }

    /** O CFOP acompanha o CST (contrato §5): 355 onde há ST, 289 no resto. */
    static int resolverCfop(String cCst) {
        return temSt(cst(cCst)) ? CFOP_ST : CFOP_PADRAO;
    }

    /**
     * O id de {@code lc_sistemas.cst} do produto, pelo regime do portal.
     *
     * <p>{@code null} quando o código não existe no destino — o produto fica sem CST em vez
     * de receber um id inventado, e o step conta e avisa.
     */
    static Integer resolverCst(boolean simples, String cCst,
                               Map<String, Integer> mapaCstA,
                               Map<String, Integer> mapaCstB) {
        String direto = csosnDireto(cCst);
        String cst = cst(cCst);
        if (simples) {
            String codigo = direto.isEmpty() ? codigoSimples(cst) : direto;
            return mapaCstB.get(codigo);
        }
        // No Normal, o produto que só tem CSOSN na origem não tem CST: cai no padrão.
        return mapaCstA.get(cst.isEmpty() ? CST_PADRAO : cst);
    }
}
