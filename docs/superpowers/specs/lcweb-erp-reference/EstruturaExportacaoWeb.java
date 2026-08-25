/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package IETabela;

import Categoria.Categoria;
import Categoria.CategoriaSub;
import Cest.Cest;
import Cfop.Cfop;
import Cliente.Cliente;
import Cst.Cst;
import Empresa.Empresa;
import Estoque.EstoqueSaldo;
import Fabricante.Fabricante;
import Fornecedor.Fornecedor;
import GrupoTributacao.GrupoTributacao;
import LocalEstoque.LocalEstoque;
import Ncm.Ncm;
import Pagamento.Pagamento;
import Pagar.Pagar;
import Produto.Produto;
import Receber.Receber;
import Unidade.Unidade;
import java.util.List;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlElementWrapper;
import javax.xml.bind.annotation.XmlRootElement;

/**
 *
 * @author Fabricio
 */
@XmlRootElement(name = "TabelasWeb")
@XmlAccessorType(XmlAccessType.FIELD)
public class EstruturaExportacaoWeb {

    @XmlElementWrapper(name = "Categorias")
    @XmlElement(name = "categoria")
    public List<Categoria> categorias;

    @XmlElementWrapper(name = "Subcategorias")
    @XmlElement(name = "subcategoria")
    public List<CategoriaSub> subcategorias;

    @XmlElementWrapper(name = "Fabricantes")
    @XmlElement(name = "fabricante")
    public List<Fabricante> fabricantes;

    @XmlElementWrapper(name = "Unidades")
    @XmlElement(name = "unidade")
    public List<Unidade> unidades;

    @XmlElementWrapper(name = "Fornecedores")
    @XmlElement(name = "fornecedor")
    public List<Fornecedor> fornecedores;

    @XmlElementWrapper(name = "NCMs")
    @XmlElement(name = "ncm")
    public List<Ncm> ncms;

    @XmlElementWrapper(name = "CESTs")
    @XmlElement(name = "cest")
    public List<Cest> cests;

    @XmlElementWrapper(name = "CFOPs")
    @XmlElement(name = "cfop")
    public List<Cfop> cfops;

    @XmlElementWrapper(name = "CSTs")
    @XmlElement(name = "cst")
    public List<Cst> csts;

    @XmlElementWrapper(name = "GruposTributacao")
    @XmlElement(name = "grupoTributacao")
    public List<GrupoTributacao> gruposTributacao;

    @XmlElementWrapper(name = "Produtos")
    @XmlElement(name = "produto")
    public List<Produto> produtos;

    @XmlElementWrapper(name = "EstoqueSaldo")
    @XmlElement(name = "estoqueSaldo")
    public List<EstoqueSaldo> estoqueSaldo;

    @XmlElementWrapper(name = "Cliente")
    @XmlElement(name = "cliente")
    public List<Cliente> cliente;

    @XmlElementWrapper(name = "LocalEstoque")
    @XmlElement(name = "localEstoque")
    public List<LocalEstoque> localEstoque;

    @XmlElementWrapper(name = "Empresa")
    @XmlElement(name = "empresa")
    public List<Empresa> empresa;

    @XmlElementWrapper(name = "Pagamento")
    @XmlElement(name = "pagamento")
    public List<Pagamento> pagamento;

    @XmlElementWrapper(name = "Receber")
    @XmlElement(name = "receber")
    public List<Receber> receber;

    @XmlElementWrapper(name = "Pagar")
    @XmlElement(name = "pagar")
    public List<Pagar> pagar;

    public List<Categoria> getCategoriaLista() {
        return categorias;
    }

    public void setCategoriaLista(List<Categoria> categoriaLista) {
        this.categorias = categoriaLista;
    }

    public List<CategoriaSub> getSubcategoriaLista() {
        return subcategorias;
    }

    public void setSubcategoriaLista(List<CategoriaSub> subcategoriaLista) {
        this.subcategorias = subcategoriaLista;
    }

    public List<Fabricante> getFabricanteLista() {
        return fabricantes;
    }

    public void setFabricanteLista(List<Fabricante> fabricanteLista) {
        this.fabricantes = fabricanteLista;
    }

    public List<Unidade> getUnidadeLista() {
        return unidades;
    }

    public void setUnidadeLista(List<Unidade> unidadeLista) {
        this.unidades = unidadeLista;
    }

    public List<Fornecedor> getFornecedorLista() {
        return fornecedores;
    }

    public void setFornecedorLista(List<Fornecedor> fornecedorLista) {
        this.fornecedores = fornecedorLista;
    }

    public List<Ncm> getNcmLista() {
        return ncms;
    }

    public void setNcmLista(List<Ncm> ncmLista) {
        this.ncms = ncmLista;
    }

    public List<Cest> getCestLista() {
        return cests;
    }

    public void setCestLista(List<Cest> cestLista) {
        this.cests = cestLista;
    }

    public List<Cfop> getCfopLista() {
        return cfops;
    }

    public void setCfopLista(List<Cfop> cfopLista) {
        this.cfops = cfopLista;
    }

    public List<Cst> getCstLista() {
        return csts;
    }

    public void setCstLista(List<Cst> cstLista) {
        this.csts = cstLista;
    }

    public List<GrupoTributacao> getGrupoTributacaoLista() {
        return gruposTributacao;
    }

    public void setGrupoTributacaoLista(List<GrupoTributacao> grupoTributacaoLista) {
        this.gruposTributacao = grupoTributacaoLista;
    }

    public List<Produto> getProdutoLista() {
        return produtos;
    }

    public void setProdutoLista(List<Produto> produtoLista) {
        this.produtos = produtoLista;
    }

    public List<EstoqueSaldo> getEstoqueSaldoLista() {
        return estoqueSaldo;
    }

    public void setEstoqueSaldoLista(List<EstoqueSaldo> estoqueSaldoLista) {
        this.estoqueSaldo = estoqueSaldoLista;
    }

    public List<Cliente> getClienteLista() {
        return cliente;
    }

    public void setClienteLista(List<Cliente> clienteLista) {
        this.cliente = clienteLista;
    }

    public List<LocalEstoque> getLocalEstoqueLista() {
        return localEstoque;
    }

    public void setLocalEstoqueLista(List<LocalEstoque> localEstoqueLista) {
        this.localEstoque = localEstoqueLista;
    }

    public List<Empresa> getEmpresaLista() {
        return empresa;
    }

    public void setEmpresaLista(List<Empresa> empresaLista) {
        this.empresa = empresaLista;
    }

    public List<Pagamento> getPagamentoLista() {
        return pagamento;
    }

    public void setPagamentoLista(List<Pagamento> pagamentoLista) {
        this.pagamento = pagamentoLista;
    }

    public List<Pagar> getPagarLista() {
        return pagar;
    }

    public void setPagarLista(List<Pagar> pagarLista) {
        this.pagar = pagarLista;
    }

    public List<Receber> getReceberLista() {
        return receber;
    }

    public void setReceberLista(List<Receber> receberLista) {
        this.receber = receberLista;
    }

}
