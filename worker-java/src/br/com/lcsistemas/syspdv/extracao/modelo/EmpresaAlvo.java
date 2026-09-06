package br.com.lcsistemas.syspdv.extracao.modelo;

/** Uma empresa do banco e para onde o estoque dela vai. */
public class EmpresaAlvo {

    private final int    idEmpresa;
    private final int    idLocalEstoque;
    private final String colunaEstoque;

    public EmpresaAlvo(int idEmpresa, int idLocalEstoque, String colunaEstoque) {
        this.idEmpresa      = idEmpresa;
        this.idLocalEstoque = idLocalEstoque;
        this.colunaEstoque  = colunaEstoque;
    }

    public int    getIdEmpresa()      { return idEmpresa; }
    public int    getIdLocalEstoque() { return idLocalEstoque; }

    /**
     * Coluna de produto que guarda o saldo desta empresa durante a extração.
     * A empresa 1 usa a coluna real {@code estoque}; as demais usam uma coluna de
     * trabalho ({@code estoque2}, {@code estoque3}…) que é criada e removida dentro
     * do EstoqueStep — não sai no arquivo entregue.
     */
    public String getColunaEstoque()  { return colunaEstoque; }

    /** A coluna {@code estoque} é do schema do LC; as demais são andaime desta rodada. */
    public boolean isColunaDeTrabalho() { return !"estoque".equals(colunaEstoque); }

    @Override public String toString() {
        return "empresa " + idEmpresa + " -> local " + idLocalEstoque + " (" + colunaEstoque + ")";
    }
}
