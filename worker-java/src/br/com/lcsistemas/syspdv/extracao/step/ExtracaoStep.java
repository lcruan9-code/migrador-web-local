package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

/**
 * Um passo do saneamento do banco que vai para o CNPJ novo.
 *
 * Cada step roda em transação própria: o executor commita ao fim de
 * {@code executar} e dá rollback em qualquer exceção. Um step que descobre que o
 * próprio resultado não bate DEVE lançar {@link ConferenciaExtracaoException} —
 * assim não há gravação parcial nem arquivo inconsistente para download.
 */
public interface ExtracaoStep {

    /** Nome curto do step, como aparece no log e no relatório. */
    String nome();

    void executar(ExtracaoContexto ctx) throws Exception;
}
