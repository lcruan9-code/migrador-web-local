package br.com.lcsistemas.syspdv.unificador.modelo;

/** Uma linha da tabela `localestoque`. */
public class LocalEstoqueEncontrado {

    private final int     id;
    private final int     idEmpresa;
    private final String  nome;
    private final boolean ativo;

    public LocalEstoqueEncontrado(int id, int idEmpresa, String nome, boolean ativo) {
        this.id        = id;
        this.idEmpresa = idEmpresa;
        this.nome      = nome;
        this.ativo     = ativo;
    }

    public int     getId()        { return id; }
    public int     getIdEmpresa() { return idEmpresa; }
    public String  getNome()      { return nome; }
    public boolean isAtivo()      { return ativo; }
}
