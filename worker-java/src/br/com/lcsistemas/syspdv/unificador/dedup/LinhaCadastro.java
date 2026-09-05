package br.com.lcsistemas.syspdv.unificador.dedup;

/** Um cliente ou fornecedor visto pelo deduplicador: id, documento e nome. */
public final class LinhaCadastro {

    private final int    id;
    private final String documento;
    private final String nome;

    public LinhaCadastro(int id, String documento, String nome) {
        this.id        = id;
        this.documento = documento;
        this.nome      = nome;
    }

    public int    getId()        { return id; }
    public String getDocumento() { return documento; }
    public String getNome()      { return nome; }

    @Override public String toString() {
        return "LinhaCadastro[" + id + ", " + documento + ", " + nome + "]";
    }
}
