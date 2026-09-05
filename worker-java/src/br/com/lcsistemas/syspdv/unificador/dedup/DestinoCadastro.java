package br.com.lcsistemas.syspdv.unificador.dedup;

/** Uma linha do de-para de cliente ou fornecedor. */
public final class DestinoCadastro {

    /** Casou pelo CPF/CNPJ válido. */
    public static final String POR_DOCUMENTO = "documento";
    /** Casou pelo nome (só fornecedor usa esse nível). */
    public static final String POR_NOME      = "nome";
    /** Não casou: vira cadastro novo na matriz. */
    public static final String NOVO          = "novo";
    /** Balcão da filial (CLIENTE FINAL, SAIDAS): não é migrado. */
    public static final String IGNORADO      = "ignorado";

    private final int     idOrigem;
    private final Integer idDestino;
    private final String  criterio;

    public DestinoCadastro(int idOrigem, Integer idDestino, String criterio) {
        this.idOrigem  = idOrigem;
        this.idDestino = idDestino;
        this.criterio  = criterio;
    }

    public int     getIdOrigem()  { return idOrigem; }
    public Integer getIdDestino() { return idDestino; }
    public String  getCriterio()  { return criterio; }

    public boolean casou()      { return idDestino != null; }
    public boolean ehNovo()     { return NOVO.equals(criterio); }
    public boolean ehIgnorado() { return IGNORADO.equals(criterio); }

    @Override public String toString() {
        return "DestinoCadastro[" + idOrigem + " -> " + idDestino + ", " + criterio + "]";
    }
}
