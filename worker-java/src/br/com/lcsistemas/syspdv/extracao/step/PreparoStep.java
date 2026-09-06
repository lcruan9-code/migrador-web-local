package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

/**
 * Step 1 — remove os gatilhos de preço e carimba o produto.
 *
 * Os dois triggers reagem a INSERT/UPDATE em produto para manter a tabela de busca
 * de preço. Durante a extração o produto é reescrito em massa: com eles ligados,
 * cada linha dispara trabalho extra e a operação passa de minutos a horas — e a
 * tabela de busca é reconstruída pelo próprio LC no destino.
 */
public class PreparoStep extends StepExtracaoBase {

    /** Gatilhos do LC sobre {@code produto}, atrelados à tabela de busca de preço. */
    static final String[] TRIGGERS_PRECO = {
        "AtualizaProdutoBuscaPreco", "AdicionaProdutoBuscaPreco"
    };

    @Override public String nome() { return "Preparo"; }

    @Override public void executar(ExtracaoContexto ctx) throws Exception {
        String schema = ctx.getSchema();

        for (String trigger : TRIGGERS_PRECO) {
            executar(ctx, "DROP TRIGGER IF EXISTS " + tabela(schema, trigger));
        }

        int marcados = executar(ctx,
                "UPDATE " + tabela(schema, "produto") + " SET datahora_alteracao = NOW(), "
              + "observacoes = CONCAT(IFNULL(observacoes,''), '\\n', " + literal(carimbo()) + ")");

        ctx.contagem(nome()).inseridos(marcados);
        ctx.contagem(nome()).detalhe(marcados + " produto(s) carimbado(s), gatilhos de preco removidos");
        ctx.log("[Preparo] Gatilhos de preco removidos; " + marcados + " produto(s) carimbado(s).");
    }
}
