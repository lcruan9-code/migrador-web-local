package br.com.lcsistemas.syspdv.ourofarma.step;

import java.util.Map;

/**
 * O de-para fiscal do VSM — e a correção de um defeito do script do setor que deixava
 * <b>477 produtos</b> com a tributação errada.
 *
 * <h3>O que a coluna é (medido, 54.415 produtos, 05/11/2026)</h3>
 *
 * <p>{@code produtos.FISCAL} é {@code char(3)} e junta <b>duas coisas</b>: o 1º dígito é a
 * <b>origem da mercadoria</b> (0 a 8) e os dois últimos são o <b>CST</b>. As 25 combinações
 * que existem na base não deixam dúvida — nenhuma escapa dessa leitura:
 *
 * <pre>
 *   000 31494   060 22320   500 439   200 51   300 28   520 13   020 11   400 10
 *   800 9       290 8       010 7     560 5    260 3    220 2    600 2    700 2
 *   790 1       051 1       530 1     240 1    510 1    540 1    090 1    190 1   210 1
 * </pre>
 *
 * Ou seja: {@code '570'} é origem 5 + CST 70, {@code '240'} é origem 2 + CST 40, e assim por
 * diante. Todo 1º dígito cai em 0-8 (a tabela de origem da mercadoria) e todo par final é um
 * CST que existe (00, 10, 20, 30, 40, 51, 60, 90).
 *
 * <h3>O defeito do script do setor</h3>
 *
 * <p>O script enumera 13 combinações num {@code IF} aninhado e, <b>no que sobra, usa o
 * próprio {@code FISCAL} como código tributário</b>. Como CSOSN também tem três dígitos,
 * alguns valores casam por acidente — com a tabela errada:
 *
 * <ul>
 *   <li>{@code '500'} (<b>439 produtos</b>): é origem 5 + CST 00, vira <b>CSOSN 500</b> =
 *       "ICMS cobrado anteriormente por substituição tributária". O PDV deixa de cobrar ICMS
 *       de 439 produtos que deveriam ser tributados normalmente;</li>
 *   <li>{@code '300'} (28 produtos): origem 3 + CST 00 vira <b>CSOSN 300</b> = imune;</li>
 *   <li>{@code '400'} (10 produtos): origem 4 + CST 00 vira <b>CSOSN 400</b> = não tributada;</li>
 *   <li>{@code '010'}, {@code '090'}, {@code '190'}, {@code '290'}, {@code '790'},
 *       {@code '051'}, {@code '510'}, {@code '530'}, {@code '540'}: não casam com nada e o
 *       produto fica <b>sem CST</b>.</li>
 * </ul>
 *
 * <p>Lendo como origem+CST, os 54.415 caem na regra certa — e ainda sobra o
 * {@code origem_produto}, que o script descarta inteiro.
 *
 * <h3>Por código, nunca por id</h3>
 *
 * <p>O script resolve com ids fixos da {@code lc_sistemas.cst} ({@code WHEN 10 THEN 355 WHEN
 * 22 THEN 355}). Id depende da versão do banco do LC; o código tributário não. Aqui a busca
 * é sempre pelo {@code codigotributario}, na tabela do regime do portal
 * (A = CST / Regime Normal, B = CSOSN / Simples).
 */
final class OurofarmaTributacao {

    private OurofarmaTributacao() { }

    /** CFOP de venda com substituição tributária (contrato §5). */
    static final int CFOP_ST = 355;
    /** CFOP de venda dentro do estado, sem ST. */
    static final int CFOP_PADRAO = 289;

    /** CST quando a origem não diz nada — o mesmo padrão do script do setor. */
    static final String CST_PADRAO = "00";

    /**
     * A origem da mercadoria: o <b>1º dígito</b> do {@code FISCAL}.
     *
     * <p>É informação que o script joga fora e a origem tem. Somando a distribuição medida de
     * {@code FISCAL}: origem 0 em 53.834 produtos, 5 em 460, 2 em 66, 3 em 28, 4 em 10, 8 em
     * 9, 7 em 3, 6 em 2 e 1 em 1 — total 54.413. Os outros 2 dos 54.415 têm {@code FISCAL}
     * nulo ou vazio e caem no padrão {@code '0'} (nacional).
     */
    static String origem(String fiscal) {
        String f = OfUtil.txt(fiscal);
        if (f.length() < 3) return "0";
        char c = f.charAt(0);
        return (c >= '0' && c <= '8') ? String.valueOf(c) : "0";
    }

    /** O CST da origem: os <b>dois últimos</b> dígitos do {@code FISCAL}. */
    static String cst(String fiscal) {
        String f = OfUtil.txt(fiscal);
        if (f.length() < 3) return CST_PADRAO;
        String par = f.substring(1);
        return par.matches("[0-9]{2}") ? par : CST_PADRAO;
    }

    /**
     * O CST tem substituição tributária?
     *
     * <p>CST 10, 30, 60 e 70 são os quatro em que o ICMS é cobrado por ST. Na base são 22.328
     * produtos no CST 60, 9 no CST 10 e 1 no CST 30 — nenhum no 70.
     */
    static boolean temSt(String cst) {
        String c = OfUtil.txt(cst);
        return c.equals("10") || c.equals("30") || c.equals("60") || c.equals("70");
    }

    /** O CFOP acompanha o CST (contrato §5): 355 quando há ST, 289 no resto. */
    static int cfop(String cst) {
        return temSt(cst) ? CFOP_ST : CFOP_PADRAO;
    }

    /**
     * O CSOSN equivalente, para o Simples Nacional.
     *
     * <p>As cinco primeiras linhas são as do script do setor, extraídas do {@code IF}
     * aninhado dele. A de <b>CST 20 → CSOSN 400</b> é contraintuitiva — redução de base de
     * cálculo virando "não tributada pelo Simples" —, mas é a regra do setor, usada em 7
     * migrações deste sistema, e não é nossa para mudar.
     *
     * <p>CST 10 e 30 <b>não estão no script</b> (são 10 produtos no total, que hoje ficam sem
     * CST nenhum). São ST, e seguem a mesma convenção que o setor usa para o outro CST com ST
     * tributado, o 70 → 202. CST 51 e 90 caem no padrão 102, que é o que o script usa para
     * quem não tem regra.
     */
    static String codigoSimples(String cst) {
        String c = OfUtil.txt(cst);
        if (c.equals("20")) return "400";
        if (c.equals("40")) return "300";
        if (c.equals("60")) return "500";
        if (c.equals("10") || c.equals("30") || c.equals("70")) return "202";
        return "102";
    }

    /**
     * O id de {@code lc_sistemas.cst} para este produto, pelo regime do portal.
     *
     * <p>{@code null} quando o código não existe na tabela do destino — aí o produto fica sem
     * CST em vez de receber um id inventado, e o step conta e avisa. <b>Nunca</b> resolve as
     * duas tabelas em sequência deixando a segunda sobrescrever (contrato §5, defeito do
     * LC WEB).
     */
    static Integer resolverCst(boolean simples, String fiscal,
                               Map<String, Integer> mapaCstA,
                               Map<String, Integer> mapaCstB) {
        String cst = cst(fiscal);
        return simples ? mapaCstB.get(codigoSimples(cst)) : mapaCstA.get(cst);
    }

    /** O CFOP deste produto — o mesmo nos dois regimes, porque segue a ST. */
    static int resolverCfop(String fiscal) {
        return cfop(cst(fiscal));
    }
}
