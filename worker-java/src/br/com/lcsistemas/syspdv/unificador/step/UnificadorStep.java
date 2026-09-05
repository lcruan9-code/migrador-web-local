package br.com.lcsistemas.syspdv.unificador.step;

/**
 * Um passo da unificação de UMA filial dentro da matriz.
 *
 * Cada step roda em transação própria: o executor commita ao fim de
 * {@code executar} e dá rollback em qualquer exceção. Um step que descobre que o
 * próprio resultado não bate DEVE lançar {@link ConferenciaException} — assim não
 * há gravação parcial nem dump inconsistente para download.
 */
public interface UnificadorStep {

    /** Nome curto do step, como aparece no log e no relatório. */
    String nome();

    void executar(UnificadorContexto ctx) throws Exception;
}
