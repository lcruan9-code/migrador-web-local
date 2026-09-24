package br.com.lcsistemas.syspdv.linkpro.step;

/**
 * O SQL do financeiro do Link Pro, escrito uma vez só para os dois lados.
 *
 * <p><b>Por que não existe tabela "receber" nem "pagar" na origem.</b> O Link Pro tem um razão
 * financeiro único: {@code pc_lancamento} (o lançamento), {@code pc_lancamento_parcela} (o
 * título de fato — vencimento, valor, documento) e {@code pc_lancamento_fonte} (de quem é).
 * Quem decide se um título é a receber ou a pagar é o <b>plano de contas</b> do destino da
 * parcela: {@code pc_itens.credito_ou_debito} — crédito é receber, débito é pagar.
 *
 * <p><b>De onde vem a regra.</b> Da view {@code vw_contas_pagar_receber} do próprio Link Pro
 * ("Obtem os pagamentos e recebimentos ATIVOS e LIQUIDADOS"): o universo dela é a parcela com
 * {@code flutuante_destino AND destino_positiva}. A view considera liquidado o título que tem
 * uma fonte apontando para ele ou uma parcela-filha; conferi essa regra contra a coluna
 * {@code liquidada} nas 4.675 parcelas do banco de referência e deu <b>zero divergência</b>, por
 * isso aqui o filtro é o {@code NOT liquidada}, que é direto e não precisa das funções plpgsql
 * da view.
 *
 * <p><b>A contraparte é uma cascata.</b> A fonte raramente aponta para o cliente direto: no
 * banco de referência, dos 269 títulos a receber em aberto, 181 chegam ao cliente pela entrega
 * ({@code id_exp_entrega} é um id de {@code negociacao}), 60 vêm direto e 28 não têm
 * contraparte nenhuma — são lançamentos manuais que o próprio Link Pro mostra como
 * "&lt;Não identificado&gt;". No pagar, 19 vêm do fornecedor direto e 21 pela compra.
 * O {@code DISTINCT ON} com o {@code ORDER BY} de prioridade é o que escolhe, entre as fontes
 * do mesmo lançamento, a primeira que realmente identifica alguém.
 *
 * <p>Conferido contra o relatório "Itens.xls" que o cliente extraiu do sistema: 269 títulos e
 * R$ 20.298,15, documento a documento, sem divergência.
 */
final class LinkProFinanceiro {

    private LinkProFinanceiro() { }

    /** Colunas comuns aos dois lados, já com o título em aberto filtrado. */
    private static final String BASE =
        "SELECT DISTINCT ON (p.id_pc_lancamento_parcela) "
        + "p.id_pc_lancamento_parcela AS id_parcela, l.data_emissao, p.data_vencimento, "
        + "p.valor, p.documento, p.serie, x.id_contraparte ";

    private static final String FIM =
        "  ) x ON TRUE "
        + "WHERE p.flutuante_destino AND p.destino_positiva AND NOT p.liquidada AND ";

    private static final String ORDEM =
        " ORDER BY p.id_pc_lancamento_parcela, (x.id_contraparte IS NULL), x.id_pc_lancamento_fonte";

    private static String de(String coalesce) {
        return BASE
            + "FROM pc_lancamento_parcela p "
            + "JOIN pc_lancamento l ON l.id_pc_lancamento = p.id_pc_lancamento "
            + "JOIN pc_itens i ON i.pc_codigo = p.pc_codigo_destino "
            + "LEFT JOIN LATERAL ( "
            + "  SELECT f.id_pc_lancamento_fonte, " + coalesce + " AS id_contraparte "
            + "  FROM pc_lancamento_fonte f WHERE f.id_pc_lancamento = p.id_pc_lancamento "
            + FIM;
    }

    /**
     * Títulos a receber em aberto, com o cliente resolvido.
     *
     * <p>A fonte pode trazer o cliente direto, pelo par {@code (tipo_fonte, id_fonte)} — que é
     * como o Link Pro guarda quando a fonte é uma liquidação —, pela nota de saída ou pela
     * entrega, que na verdade é um id de {@code negociacao}.
     */
    static String receber() {
        return de(
            "COALESCE("
            + "f.id_cliente, "
            + "CASE WHEN f.tipo_fonte::text = 'cliente' THEN f.id_fonte END, "
            + "(SELECT n.id_cliente FROM nfe n WHERE n.id_nfe = COALESCE(f.id_nfe, "
            + "  CASE WHEN f.tipo_fonte::text = 'nota_saida' THEN f.id_fonte END)), "
            + "(SELECT g.id_cliente FROM negociacao g WHERE g.id_negociacao = COALESCE(f.id_exp_entrega, "
            + "  CASE WHEN f.tipo_fonte::text = 'entrega' THEN f.id_fonte END))"
            + ")") + "i.credito_ou_debito" + ORDEM;
    }

    /** Títulos a pagar em aberto, com o fornecedor resolvido (direto ou pela compra). */
    static String pagar() {
        return de(
            "COALESCE("
            + "f.id_fornecedor, "
            + "CASE WHEN f.tipo_fonte::text = 'fornecedor' THEN f.id_fonte END, "
            + "(SELECT c.id_fornecedor FROM compra c WHERE c.id_compra = COALESCE(f.id_ped_entrada, "
            + "  CASE WHEN f.tipo_fonte::text = 'entrada' THEN f.id_fonte END))"
            + ")") + "NOT i.credito_ou_debito" + ORDEM;
    }
}
