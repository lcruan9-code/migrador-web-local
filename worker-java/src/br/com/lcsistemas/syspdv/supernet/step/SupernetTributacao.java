package br.com.lcsistemas.syspdv.supernet.step;

import java.util.Map;

/**
 * O de-para fiscal do SUPERNET — que é um caso raro: <b>a origem não tem tributação</b>.
 *
 * <h3>O que foi medido (base de referência, 05/11/2026, 6.314 produtos)</h3>
 *
 * <p>Nenhuma coluna de {@code supernet_produtos} traz CST, CSOSN ou CFOP:
 * <ul>
 *   <li>não existem colunas {@code cst}, {@code csosn} nem {@code cfop} na tabela;</li>
 *   <li>{@code cstpis}, {@code nat_pis} e {@code origemmercadoria} estão <b>vazios</b> em 5.350
 *       produtos e <b>NULL</b> nos outros 964 — ou seja, em 100% deles;</li>
 *   <li>{@code codfisc} tem '06' (5.466), '' (823) e '00' (25). Não é CST nem CSOSN: nenhum dos
 *       dois tem o código 06 com esse significado, e o valor não acompanha NCM nem preço.
 *       Fica de fora, por não dar para dizer o que é;</li>
 *   <li>a única alíquota real é {@code icmsv}: 18,00 em 18 produtos e 20,50 em 7. Nos outros
 *       6.289 é zero. Essa vai para {@code trib_icmsaliqsaida}.</li>
 * </ul>
 *
 * <h3>Como o script do setor resolve</h3>
 *
 * <p>Com duas linhas fixas, escolhidas à mão na hora de rodar — uma comentada:
 * <pre>
 *   15, 289, -- SIMPLES
 *   -- 1, 289, -- NORMAL
 * </pre>
 * Isto é, o regime decide sozinho, porque não há o que consultar na origem. É o mesmo caso do
 * MODERNIZA. A diferença para os outros sistemas é que aqui não há de-para nenhum: o produto
 * inteiro recebe o mesmo CST.
 *
 * <p><b>Por código, não por id.</b> O 15 e o 1 do script são ids da tabela {@code cst} de uma
 * versão do banco do LC — amarrar neles quebra quando a tabela muda. Aqui a busca é pelo
 * {@code codigotributario} na tabela certa: {@code '102'} na tabela B (CSOSN, Simples) e
 * {@code '00'} na tabela A (CST, Regime Normal), que é o que o 15 e o 1 são hoje.
 *
 * <p><b>CFOP 289 sempre.</b> O 355 do contrato §5 é para substituição tributária, e não há ST
 * nesta origem — nem coluna, nem CSOSN 500, nem CST 60.
 */
final class SupernetTributacao {

    private SupernetTributacao() { }

    /** CSOSN "tributada pelo Simples Nacional com permissão de crédito". */
    static final String CODIGO_SIMPLES = "102";
    /** CST "tributada integralmente". */
    static final String CODIGO_NORMAL = "00";
    /** CFOP de venda dentro do estado, sem ST. */
    static final int CFOP_PADRAO = 289;

    /**
     * O id da {@code lc_sistemas.cst} que todo produto desta origem recebe, pelo regime do
     * portal. {@code null} quando o código não existe na tabela do destino — aí o produto fica
     * sem CST em vez de receber um id inventado, e o step conta e avisa.
     */
    static Integer resolverCst(boolean simples,
                               Map<String, Integer> mapaCstA,
                               Map<String, Integer> mapaCstB) {
        return simples ? mapaCstB.get(CODIGO_SIMPLES) : mapaCstA.get(CODIGO_NORMAL);
    }

    /** O CFOP que acompanha o CST. Sem ST nesta origem, é sempre o padrão. */
    static int cfop() { return CFOP_PADRAO; }
}
