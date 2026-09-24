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
    /**
     * Repetido DENTRO da própria filial: o mesmo documento aparece em mais de um
     * cadastro. Entra uma vez só, no id do irmão de menor id (o líder), senão a
     * carga cria CPF/CNPJ duplicado e a Conferência recusa a entrega inteira.
     */
    public static final String SEGUIDOR      = "seguidor";

    private final int     idOrigem;
    private final Integer idDestino;
    private final String  criterio;
    /** id do cadastro da PRÓPRIA filial que representa o grupo (ele mesmo, quando é o líder). */
    private final int     idLider;

    public DestinoCadastro(int idOrigem, Integer idDestino, String criterio) {
        this(idOrigem, idDestino, criterio, idOrigem);
    }

    public DestinoCadastro(int idOrigem, Integer idDestino, String criterio, int idLider) {
        this.idOrigem  = idOrigem;
        this.idDestino = idDestino;
        this.criterio  = criterio;
        this.idLider   = idLider;
    }

    public int     getIdOrigem()  { return idOrigem; }
    public Integer getIdDestino() { return idDestino; }
    public String  getCriterio()  { return criterio; }
    public int     getIdLider()   { return idLider; }

    public boolean casou()      { return idDestino != null; }
    public boolean ehNovo()     { return NOVO.equals(criterio); }
    public boolean ehIgnorado() { return IGNORADO.equals(criterio); }

    @Override public String toString() {
        return "DestinoCadastro[" + idOrigem + " -> " + idDestino + ", " + criterio + "]";
    }
}
