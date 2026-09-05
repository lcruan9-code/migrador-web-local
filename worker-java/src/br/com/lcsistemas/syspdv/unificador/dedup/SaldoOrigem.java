package br.com.lcsistemas.syspdv.unificador.dedup;

/** Saldo de um produto da filial, já com o id de destino resolvido pelo de-para. */
public final class SaldoOrigem {

    private final int    idOrigem;
    private final int    idDestino;
    private final double quantidade;

    public SaldoOrigem(int idOrigem, int idDestino, double quantidade) {
        this.idOrigem   = idOrigem;
        this.idDestino  = idDestino;
        this.quantidade = quantidade;
    }

    public int    getIdOrigem()   { return idOrigem; }
    public int    getIdDestino()  { return idDestino; }
    public double getQuantidade() { return quantidade; }
}
