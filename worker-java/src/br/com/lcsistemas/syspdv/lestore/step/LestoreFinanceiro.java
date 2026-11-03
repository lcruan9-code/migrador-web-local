package br.com.lcsistemas.syspdv.lestore.step;

/**
 * As duas consultas do financeiro do LE STORE, no mesmo lugar porque são a mesma consulta com a
 * contraparte trocada.
 *
 * <h3>O que é "em aberto" nesta origem</h3>
 *
 * <p>{@code creceber} e {@code cpagar} têm a mesma forma: o título traz {@code data} (lançamento),
 * {@code data_vencimento}, {@code valor}, {@code valor_pago}, {@code data_pagamento} e
 * {@code data_cancelamento}. Título baixado ou cancelado não migra — cobrança já paga que volta
 * a aparecer no LC é o pior defeito que esta migração pode ter (contrato §5).
 *
 * <p><b>E a baixa pode ser parcial.</b> As tabelas {@code creceber_parcela} e
 * {@code cpagar_parcela} não são o carnê do título: elas guardam os <b>pagamentos</b>, uma linha
 * por recebimento. O que entrega isso é a própria estrutura — {@code creceber_parcela} tem
 * {@code id_formapgto} (DINHEIRO, CARTÃO, PIX) e {@code cpagar_parcela} tem, além dele,
 * {@code id_contacorrente} e {@code id_caixa}: são colunas de quem registra dinheiro saindo e
 * entrando, não de quem agenda parcela. Por isso o que vai para o LC é o <b>saldo</b>, não o
 * valor cheio, e o título cujo saldo zerou não entra.
 *
 * <p>A dedução é o <b>maior</b> entre {@code valor_pago} do título e a soma das parcelas. Os dois
 * deveriam dizer a mesma coisa; pegando o maior, o erro possível é cobrar <i>a menos</i>, nunca a
 * mais.
 *
 * <p><b>Limite conhecido:</b> no backup de referência (03/11/2026) as quatro tabelas do
 * financeiro estão <b>vazias</b> — 0 linhas em {@code creceber}, {@code creceber_parcela},
 * {@code cpagar} e {@code cpagar_parcela}. O mapeamento aqui vem do script do setor (que migra
 * {@code creceber}) e da estrutura das tabelas; a regra do saldo parcial <b>não pôde ser
 * conferida contra dado real do cliente</b> — foi exercitada com títulos montados à mão sobre a
 * cópia restaurada. Ver {@code docs/estado/lestore.md}.
 */
final class LestoreFinanceiro {

    private LestoreFinanceiro() { }

    /** Dedução já paga: o maior entre o acumulado do título e a soma dos pagamentos. */
    private static final String SALDO =
        "(t.valor - GREATEST(COALESCE(t.valor_pago, 0), COALESCE(p.pago, 0)))";

    private static String consulta(String tabela, String chave, String contraparte) {
        return "SELECT t." + chave + " AS id_titulo, t.id_empresa, t.data, t.data_vencimento, "
            + "t.nota, t.documento, t.descricao, t." + contraparte + " AS id_contraparte, "
            + SALDO + " AS saldo "
            + "FROM " + tabela + " t "
            + "LEFT JOIN (SELECT " + chave + ", id_empresa, SUM(valor) AS pago "
            + "           FROM " + tabela + "_parcela GROUP BY " + chave + ", id_empresa) p "
            + "  ON p." + chave + " = t." + chave + " AND p.id_empresa = t.id_empresa "
            + "WHERE t.data_pagamento IS NULL "
            + "  AND t.data_cancelamento IS NULL "
            + "  AND " + SALDO + " > 0 "
            + "ORDER BY t." + chave;
    }

    /** Títulos a receber em aberto, com o cliente do título. */
    static String receber() { return consulta("creceber", "id_creceber", "id_cliente"); }

    /** Títulos a pagar em aberto, com o fornecedor do título. */
    static String pagar() { return consulta("cpagar", "id_cpagar", "id_fornecedor"); }
}
