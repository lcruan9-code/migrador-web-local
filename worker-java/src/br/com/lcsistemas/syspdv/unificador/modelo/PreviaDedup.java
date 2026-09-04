package br.com.lcsistemas.syspdv.unificador.modelo;

import java.util.Collections;
import java.util.List;

/** Quantos registros de uma filial casariam com a matriz, por chave. */
public class PreviaDedup {

    private final long produtoPorBarras;
    private final long produtoSoPorNome;
    private final long produtoNovo;
    private final long clientePorDocumento;
    private final long clienteNovo;
    private final long fornecedorPorDocumento;
    private final long fornecedorNovo;
    private final List<ParDedup> amostraNome;

    public PreviaDedup(long produtoPorBarras, long produtoSoPorNome, long produtoNovo,
                       long clientePorDocumento, long clienteNovo,
                       long fornecedorPorDocumento, long fornecedorNovo,
                       List<ParDedup> amostraNome) {
        this.produtoPorBarras       = produtoPorBarras;
        this.produtoSoPorNome       = produtoSoPorNome;
        this.produtoNovo            = produtoNovo;
        this.clientePorDocumento    = clientePorDocumento;
        this.clienteNovo            = clienteNovo;
        this.fornecedorPorDocumento = fornecedorPorDocumento;
        this.fornecedorNovo         = fornecedorNovo;
        this.amostraNome            = Collections.unmodifiableList(amostraNome);
    }

    public long getProdutoPorBarras()       { return produtoPorBarras; }
    public long getProdutoSoPorNome()       { return produtoSoPorNome; }
    public long getProdutoNovo()            { return produtoNovo; }
    public long getClientePorDocumento()    { return clientePorDocumento; }
    public long getClienteNovo()            { return clienteNovo; }
    public long getFornecedorPorDocumento() { return fornecedorPorDocumento; }
    public long getFornecedorNovo()         { return fornecedorNovo; }
    public List<ParDedup> getAmostraNome()  { return amostraNome; }
}
