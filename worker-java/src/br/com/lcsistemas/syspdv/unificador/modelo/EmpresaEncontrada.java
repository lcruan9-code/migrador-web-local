package br.com.lcsistemas.syspdv.unificador.modelo;

/** Uma empresa lida da tabela `empresa`, com suas contagens de movimento. */
public class EmpresaEncontrada {

    private final int    id;
    private final String razaoSocial;
    private final String cnpj;
    private final long   produtos;
    private final long   saldos;
    private final long   receber;
    private final long   pagar;
    private final long   vendas;

    public EmpresaEncontrada(int id, String razaoSocial, String cnpj,
                             long produtos, long saldos, long receber, long pagar, long vendas) {
        this.id          = id;
        this.razaoSocial = razaoSocial;
        this.cnpj        = cnpj;
        this.produtos    = produtos;
        this.saldos      = saldos;
        this.receber     = receber;
        this.pagar       = pagar;
        this.vendas      = vendas;
    }

    public int    getId()          { return id; }
    public String getRazaoSocial() { return razaoSocial; }
    public String getCnpj()        { return cnpj; }
    public long   getProdutos()    { return produtos; }
    public long   getSaldos()      { return saldos; }
    public long   getReceber()     { return receber; }
    public long   getPagar()       { return pagar; }
    public long   getVendas()      { return vendas; }

    public long getTotalMovimento() {
        return produtos + saldos + receber + pagar + vendas;
    }

    /** Só é reaproveitável quem não tem nenhum movimento. */
    public EstadoEmpresa getEstado() {
        return getTotalMovimento() > 0 ? EstadoEmpresa.EM_USO : EstadoEmpresa.CADASTRADA_VAZIA;
    }
}
