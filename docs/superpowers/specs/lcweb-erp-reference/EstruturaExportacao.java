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
import java.util.ArrayList;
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
@XmlRootElement(name = "Tabelas")
@XmlAccessorType(XmlAccessType.FIELD)

public class EstruturaExportacao {

    @XmlElement(name = "timezone")
    public String timezone;

    @XmlElementWrapper(name = "Categorias")
    @XmlElement(name = "categoria")
    public List<Categoria> categorias = new ArrayList<>();

    @XmlElementWrapper(name = "Subcategorias")
    @XmlElement(name = "subcategoria")
    public List<CategoriaSub> subcategorias = new ArrayList<>();

    @XmlElementWrapper(name = "Fabricantes")
    @XmlElement(name = "fabricante")
    public List<Fabricante> fabricantes = new ArrayList<>();

    @XmlElementWrapper(name = "Unidades")
    @XmlElement(name = "unidade")
    public List<Unidade> unidades = new ArrayList<>();

    @XmlElementWrapper(name = "Fornecedores")
    @XmlElement(name = "fornecedor")
    public List<Fornecedor> fornecedores = new ArrayList<>();

    @XmlElementWrapper(name = "NCMs")
    @XmlElement(name = "ncm")
    public List<Ncm> ncms = new ArrayList<>();

    @XmlElementWrapper(name = "CESTs")
    @XmlElement(name = "cest")
    public List<Cest> cests = new ArrayList<>();

    @XmlElementWrapper(name = "CFOPs")
    @XmlElement(name = "cfop")
    public List<Cfop> cfops = new ArrayList<>();

    @XmlElementWrapper(name = "CSTs")
    @XmlElement(name = "cst")
    public List<Cst> csts = new ArrayList<>();

    @XmlElementWrapper(name = "GruposTributacao")
    @XmlElement(name = "grupoTributacao")
    public List<GrupoTributacao> gruposTributacao = new ArrayList<>();

    @XmlElementWrapper(name = "Produtos")
    @XmlElement(name = "produto")
    public List<Produto> produtos = new ArrayList<>();

    @XmlElementWrapper(name = "EstoqueSaldo")
    @XmlElement(name = "estoqueSaldo")
    public List<EstoqueSaldo> estoqueSaldo = new ArrayList<>();

    @XmlElementWrapper(name = "Cliente")
    @XmlElement(name = "cliente")
    public List<Cliente> cliente = new ArrayList<>();

    @XmlElementWrapper(name = "LocalEstoque")
    @XmlElement(name = "localEstoque")
    public List<LocalEstoque> localEstoque = new ArrayList<>();

    @XmlElementWrapper(name = "Empresa")
    @XmlElement(name = "empresa")
    public List<Empresa> empresa = new ArrayList<>();

    @XmlElementWrapper(name = "Pagamento")
    @XmlElement(name = "pagamento")
    public List<Pagamento> pagamento = new ArrayList<>();

    @XmlElementWrapper(name = "Receber")
    @XmlElement(name = "receber")
    public List<Receber> receber = new ArrayList<>();

    @XmlElementWrapper(name = "Pagar")
    @XmlElement(name = "pagar")
    public List<Pagar> pagar = new ArrayList<>();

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

    public void setEstoqueSaldoLista(List<EstoqueSaldo> produtoLista) {
        this.estoqueSaldo = produtoLista;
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

    public void setPagarLista(List<Pagar> pagar) {
        this.pagar = pagar;
    }

    public List<Receber> getReceberLista() {
        return receber;
    }

    public void setReceberLista(List<Receber> receber) {
        this.receber = receber;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

}
