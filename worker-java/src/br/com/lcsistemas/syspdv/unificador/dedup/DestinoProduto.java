package br.com.lcsistemas.syspdv.unificador.dedup;

/**
 * Uma linha do de-para de produto: para onde vai o produto {@code idOrigem} da filial.
 *
 * <ul>
 *   <li>{@code idDestino != null} → casou com um produto que já existe na matriz;</li>
 *   <li>{@code idDestino == null} e {@code idLider == idOrigem} → é líder, vira
 *       produto novo na matriz;</li>
 *   <li>{@code idDestino == null} e {@code idLider != idOrigem} → segue o líder;
 *       o id de destino é preenchido depois que o líder é inserido.</li>
 * </ul>
 */
public final class DestinoProduto {

    /** Casou com a matriz pelo código de barras. */
    public static final String POR_BARRAS = "barras";
    /** Casou com a matriz pelo nome exato. */
    public static final String POR_NOME   = "nome";
    /** Não casou com a matriz e é o líder do seu nome dentro da filial. */
    public static final String LIDER      = "lider";
    /** Não casou com a matriz e segue outro produto da própria filial. */
    public static final String SEGUIDOR   = "seguidor";

    private final int     idOrigem;
    private final Integer idDestino;
    private final int     idLider;
    private final String  criterio;

    public DestinoProduto(int idOrigem, Integer idDestino, int idLider, String criterio) {
        this.idOrigem  = idOrigem;
        this.idDestino = idDestino;
        this.idLider   = idLider;
        this.criterio  = criterio;
    }

    public int     getIdOrigem()  { return idOrigem; }
    public Integer getIdDestino() { return idDestino; }
    public int     getIdLider()   { return idLider; }
    public String  getCriterio()  { return criterio; }

    public boolean casouComMatriz() { return idDestino != null; }
    public boolean ehLider()        { return idDestino == null && idLider == idOrigem; }

    @Override public String toString() {
        return "DestinoProduto[" + idOrigem + " -> " + idDestino
             + ", lider=" + idLider + ", " + criterio + "]";
    }
}
