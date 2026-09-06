package br.com.lcsistemas.syspdv.extracao.step;

/**
 * O step gravou, conferiu e o resultado não bate.
 *
 * Não é erro de banco: é o step recusando o próprio trabalho. O executor dá
 * rollback, marca o job como falho e para — os steps seguintes não rodam e nenhum
 * arquivo parcial é oferecido para download.
 */
public class ConferenciaExtracaoException extends Exception {

    private static final long serialVersionUID = 1L;

    public ConferenciaExtracaoException(String msg) { super(msg); }
}
