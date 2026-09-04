package br.com.lcsistemas.syspdv.unificador.modelo;

/** Um par que casaria pela chave indicada. Usado na amostra mostrada ao operador. */
public class ParDedup {

    private final String chave;
    private final int    idOrigem;
    private final String nomeOrigem;
    private final int    idDestino;

    public ParDedup(String chave, int idOrigem, String nomeOrigem, int idDestino) {
        this.chave      = chave;
        this.idOrigem   = idOrigem;
        this.nomeOrigem = nomeOrigem;
        this.idDestino  = idDestino;
    }

    public String getChave()      { return chave; }
    public int    getIdOrigem()   { return idOrigem; }
    public String getNomeOrigem() { return nomeOrigem; }
    public int    getIdDestino()  { return idDestino; }
}
