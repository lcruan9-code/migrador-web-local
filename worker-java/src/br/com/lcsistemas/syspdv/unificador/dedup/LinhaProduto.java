package br.com.lcsistemas.syspdv.unificador.dedup;

/**
 * Um produto visto pelo deduplicador: só o que decide o casamento.
 *
 * Deliberadamente sem o resto das 140 colunas do produto — a cópia dos dados é
 * feita por SQL depois que o de-para já está decidido.
 */
public final class LinhaProduto {

    private final int    id;
    private final String codigoBarras;
    private final String nome;

    public LinhaProduto(int id, String codigoBarras, String nome) {
        this.id           = id;
        this.codigoBarras = codigoBarras;
        this.nome         = nome;
    }

    public int    getId()           { return id; }
    public String getCodigoBarras() { return codigoBarras; }
    public String getNome()         { return nome; }

    /** Código de barras normalizado, ou "" quando não serve como chave. */
    public String chaveBarras() { return Chaves.barras(codigoBarras); }

    /** Nome normalizado, ou "" quando não serve como chave. */
    public String chaveNome() { return Chaves.nome(nome); }

    @Override public String toString() {
        return "LinhaProduto[" + id + ", " + codigoBarras + ", " + nome + "]";
    }
}
