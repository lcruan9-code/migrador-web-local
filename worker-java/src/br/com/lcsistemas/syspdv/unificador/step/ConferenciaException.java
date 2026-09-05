package br.com.lcsistemas.syspdv.unificador.step;

/**
 * O step gravou, conferiu e o resultado não bate.
 *
 * Não é erro de banco: é o step recusando o próprio trabalho. O executor dá
 * rollback, marca o job como falho e para — os steps seguintes não rodam e nenhum
 * dump parcial é oferecido para download.
 */
public class ConferenciaException extends Exception {

    private static final long serialVersionUID = 1L;

    public ConferenciaException(String msg) { super(msg); }
}
