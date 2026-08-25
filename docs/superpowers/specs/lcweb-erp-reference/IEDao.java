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
import Conecxao.GenericDAO;
import Cst.Cst;
import Estoque.EstoqueSaldo;
import Fabricante.Fabricante;
import Fornecedor.Fornecedor;
import GrupoTributacao.GrupoTributacao;
import LocalEstoque.LocalEstoque;
import Ncm.Ncm;
import Produto.Produto;
import Unidade.Unidade;
import Util.Funcoes;
import java.sql.PreparedStatement;
import java.util.List;

/**
 *
 * @author Fabricio
 */
public class IEDao extends GenericDAO {

    public void inseriCategoria(Categoria categoria) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into categoria (id,nome,comissao,pode_gourmet,datahora_alteracao,ativo) values ( ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, categoria.getId());
        stmt.setString(2, categoria.getNome());
        stmt.setDouble(3, categoria.getComissao());
        stmt.setString(4, categoria.getPode_gourmet());
        stmt.setString(5, categoria.getDatahora_alteracao());
        stmt.setString(6, categoria.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriSubcategoria(CategoriaSub subcategoria) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into subcategoria (id,nome,datahora_alteracao,id_categoria,ativo) values ( ?, ?, ?, ?, ?);");
        stmt.setInt(1, subcategoria.getId());
        stmt.setString(2, subcategoria.getNome());
        stmt.setString(3, subcategoria.getDatahora_alteracao());
        stmt.setInt(4, subcategoria.getId_categoria());
        stmt.setString(5, subcategoria.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriFabricante(Fabricante fabricante) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into fabricante (id,nome,datahora_alteracao,ativo) values ( ?, ?, ?, ?);");
        stmt.setInt(1, fabricante.getId());
        stmt.setString(2, fabricante.getNome());
        stmt.setString(3, fabricante.getDatahora_alteracao());
        stmt.setString(4, fabricante.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriUnidade(Unidade unidade) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into unidade (id,descricao,nome,fator_conversao,datahora_alteracao,ativo) values ( ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, unidade.getId());
        stmt.setString(2, unidade.getDescricao());
        stmt.setString(3, unidade.getNome());
        stmt.setDouble(4, unidade.getFator_conversao());
        stmt.setString(5, unidade.getDatahora_alteracao());
        stmt.setString(6, unidade.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriFornecedor(Fornecedor fornecedor) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into fornecedor (id,id_empresa,id_estado,id_cidade,id_planocontas,tipo,tipo_fornecedor,nome,razao_social,cnpj_cpf,ie,endereco,numero,bairro,cep,fone,fax,email_site,obs,ativo) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, fornecedor.getId());
        stmt.setInt(2, fornecedor.getId_empresa());
        stmt.setInt(3, fornecedor.getId_estado());
        stmt.setInt(4, fornecedor.getId_cidade());
        stmt.setInt(5, fornecedor.getId_planocontas());
        stmt.setString(6, fornecedor.getTipo());
        stmt.setString(7, fornecedor.getTipo_fornecedor());
        stmt.setString(8, fornecedor.getNome());
        stmt.setString(9, fornecedor.getRazao_social());
        stmt.setString(10, fornecedor.getCnpj_cpf());
        stmt.setString(11, fornecedor.getIe());
        stmt.setString(12, fornecedor.getEndereco());
        stmt.setString(13, fornecedor.getNumero());
        stmt.setString(14, fornecedor.getBairro());
        stmt.setString(15, fornecedor.getCep());
        stmt.setString(16, fornecedor.getFone());
        stmt.setString(17, fornecedor.getFax());
        stmt.setString(18, fornecedor.getEmail_site());
        stmt.setString(19, fornecedor.getObs());
        stmt.setString(20, fornecedor.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriNcm(Ncm ncm) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into ncm (id,codigo,ex,descricao,aliquota_nacional,aliquota_internacional,aliquota_estadual,aliquota_municipal,vigenciainicio,vigenciafim,chave,versao,ativo) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, ncm.getId());
        stmt.setString(2, ncm.getCodigo());
        stmt.setString(3, ncm.getEx());
        stmt.setString(4, ncm.getDescricao());
        stmt.setDouble(5, ncm.getAliquota_nacional());
        stmt.setDouble(6, ncm.getAliquota_internacional());
        stmt.setDouble(7, ncm.getAliquota_estadual());
        stmt.setDouble(8, ncm.getAliquota_municipal());
        stmt.setString(9, ncm.getVigenciainicio());
        stmt.setString(10, ncm.getVigenciafim());
        stmt.setString(11, ncm.getChave());
        stmt.setString(12, ncm.getVersao());
        stmt.setString(13, ncm.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriCest(Cest cest) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into cest (id,cest,ncm,descricao) values ( ?, ?, ?, ?);");
        stmt.setInt(1, cest.getId());
        stmt.setString(2, cest.getCest());
        stmt.setString(3, cest.getNcm());
        stmt.setString(4, cest.getDescricao());
        stmt.execute();
        stmt.close();
    }

    public void inseriCfop(Cfop cfop) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into cfop (id,codigocfop,descricao,aplicacao,ativo) values ( ?, ?, ?, ?, ?);");
        stmt.setInt(1, cfop.getId());
        stmt.setString(2, cfop.getCodigocfop());
        stmt.setString(3, cfop.getDescricao());
        stmt.setString(4, cfop.getAplicacao());
        stmt.setString(5, cfop.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriCst(Cst cst) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into cst (id,codigotributario,descricao,codigofiscal,icms,ativo,tabela,pode_nfe,pode_cte) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, cst.getId());
        stmt.setString(2, cst.getCodigo_tributario());
        stmt.setString(3, cst.getDescricao());
        stmt.setString(4, cst.getCodigo_fiscal());
        stmt.setDouble(5, cst.getIcms());
        stmt.setString(6, cst.getAtivo());
        stmt.setString(7, cst.getTabela());
        stmt.setString(8, cst.getPode_nfe());
        stmt.setString(9, cst.getPode_cte());
        stmt.execute();
        stmt.close();
    }

    public void inseriGrupoTributacao(GrupoTributacao grupoTributacao) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into grupotributacao (id,nome,uf,id_estado,id_ncm,id_cest,id_cst,id_cfop,id_cfop_bonificacao,id_cfop_devolucao,id_cfop_transferencia,ncm,origem,genero,icms_saida_aliquota,icms_saida_aliquota_red_base_calc,icms_fcp_aliquota,icms_observacao_fiscal,icms_difererimento_aliquota,icms_pode_desonerado,icms_motivo_desonerado,icms_desonerado_aliquota,icms_indic_deduz_desonerado,icms_efetivo_aliquota,icms_efetivo_aliquota_red_base_calc,icms_st_aliquota,icms_st_red_base_calc_aliquota,icms_isencao_aliquota,icms_iva,icms_codigo_beneficio_fiscal,pis_saida,pis_saida_aliquota,pis_nri,cofins_saida,cofins_saida_aliquota,cofins_nri,ipi_cst,ipi_ex,ipi_aliquota,ipi_codigo_enquadramento,preco_cmv,imendes_codigo_grupo,imendes_codigo_regra,imendes_datahora_alteracao,datahora_alteracao,ativo,icms_st_aliq_fcp) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, grupoTributacao.getId());
        stmt.setString(2, grupoTributacao.getNome());
        stmt.setString(3, grupoTributacao.getUf());
        stmt.setInt(4, grupoTributacao.getId_estado());
        stmt.setInt(5, grupoTributacao.getId_ncm());
        stmt.setInt(6, grupoTributacao.getId_cest());
        stmt.setInt(7, grupoTributacao.getId_cst());
        stmt.setInt(8, grupoTributacao.getId_cfop());
        stmt.setInt(9, grupoTributacao.getId_cfop_bonificacao());
        stmt.setInt(10, grupoTributacao.getId_cfop_devolucao());
        stmt.setInt(11, grupoTributacao.getId_cfop_transferencia());
        stmt.setString(12, grupoTributacao.getNcm());
        stmt.setString(13, grupoTributacao.getOrigem());
        stmt.setString(14, grupoTributacao.getGenero());
        stmt.setDouble(15, grupoTributacao.getIcms_saida_aliquota());
        stmt.setDouble(16, grupoTributacao.getIcms_saida_aliquota_red_base_calc());
        stmt.setDouble(17, grupoTributacao.getIcms_fcp_aliquota());
        stmt.setString(18, grupoTributacao.getIcms_observacao_fiscal());
        stmt.setDouble(19, grupoTributacao.getIcms_difererimento_aliquota());
        stmt.setString(20, grupoTributacao.getIcms_pode_desonerado());
        stmt.setString(21, grupoTributacao.getIcms_motivo_desonerado());
        stmt.setDouble(22, grupoTributacao.getIcms_desonerado_aliquota());
        stmt.setString(23, grupoTributacao.getIcms_indic_deduz_desonerado());
        stmt.setDouble(24, grupoTributacao.getIcms_efetivo_aliquota());
        stmt.setDouble(25, grupoTributacao.getIcms_efetivo_aliquota_red_base_calc());
        stmt.setDouble(26, grupoTributacao.getIcms_st_aliquota());
        stmt.setDouble(27, grupoTributacao.getIcms_st_red_base_calc_aliquota());
        stmt.setDouble(28, grupoTributacao.getIcms_isencao_aliquota());
        stmt.setDouble(29, grupoTributacao.getIcms_iva());
        stmt.setString(30, grupoTributacao.getIcms_codigo_beneficio_fiscal());
        stmt.setString(31, grupoTributacao.getPis_saida());
        stmt.setDouble(32, grupoTributacao.getPis_saida_aliquota());
        stmt.setString(33, grupoTributacao.getPis_nri());
        stmt.setString(34, grupoTributacao.getCofins_saida());
        stmt.setDouble(35, grupoTributacao.getCofins_saida_aliquota());
        stmt.setString(36, grupoTributacao.getCofins_nri());
        stmt.setString(37, grupoTributacao.getIpi_cst());
        stmt.setString(38, grupoTributacao.getIpi_ex());
        stmt.setDouble(39, grupoTributacao.getIpi_aliquota());
        stmt.setString(40, grupoTributacao.getIpi_codigo_enquadramento());
        stmt.setDouble(41, grupoTributacao.getPreco_cmv());
        stmt.setString(42, grupoTributacao.getImendes_codigo_grupo());
        stmt.setString(43, grupoTributacao.getImendes_codigo_regra());
        stmt.setString(44, grupoTributacao.getImendes_datahora_alteracao());
        stmt.setString(45, grupoTributacao.getDatahora_alteracao());
        stmt.setString(46, grupoTributacao.getAtivo());
        stmt.setDouble(47, grupoTributacao.getIcms_st_aliq_fcp());
        stmt.execute();
        stmt.close();
    }

    public void inseriProduto(Produto produto) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into produto (id,codigo,referencia,codigo_barras,nome,descricao,id_grupotributacao,id_categoria,id_ncm,id_cest,id_fabricante,id_fornecedor,id_unidade,id_unidadeatacado2,id_unidadeatacado3,id_unidadeatacado4,id_unidadeembalagem,id_subcategoria,id_empresa,pode_desconto,pode_fracionado,pode_balanca,pode_lote,pode_comissao,pode_lerpeso,pode_atualizarncm,pode_producao_propria,pode_saneamento_fiscal,datahora_cadastro,datahora_alteracao,preco_compra,valor_compra,preco_custo,custo_medio,preco_pmc,preco_venda,margem_ideal,margem_lucro,desconto_max,preco_venda2,margem_lucro2,qtd_minimapv2,desconto_max2,preco_venda3,margem_lucro3,qtd_minimapv3,desconto_max3,preco_venda4,margem_lucro4,qtd_minimapv4,desconto_max4,preco_antigo,valor_frete,ipi,preco_promocao,data_promocaoinicial,data_promocaofinal,comissao,comissao_valor,fidelidade_pontos,estoque_minimo,estoque_max,estoque_tara,qtd_embalagem,qtd_diasvalidade,peso_bruto,peso_liquido,tipo_produto,origem_produto,ex_tipi,ativo,observacoes,foto,foto2,foto3,local,ref_cruzada1,ref_cruzada2,ref_cruzada3,ref_cruzada4,ref_cruzada5,ref_cruzada6,cod_ean,codigo_med,tipo_med,tabela_med,linha_med,ref_anvisa_med,portaria_med,rms_med,data_vigencia_med,edicao_pharmacos,comb_cprodanp,comb_descanp,comb_percentualgaspetroleo,comb_percentualgasnaturalnacional,comb_percentualgasnaturalimportado,comb_valorpartida,comb_percentualbiodiesel,med_classeterapeutica,med_unidademedida,med_usoprolongado,med_podeatualizar,med_precovendafpop,med_margemfpop,med_precovendafpopbolsafamilia,med_margemfpopbolsafamilia,med_apresentacaofpop,trib_fatorunidade,trib_unidadetributavel,imendes_codigointerno,imendes_produtonome,imendes_datahoraalteracacao,id_nutricional) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, produto.getId());
        stmt.setString(2, produto.getCodigo());
        stmt.setString(3, produto.getReferencia());
        stmt.setString(4, produto.getCodigo_barras());
        stmt.setString(5, produto.getNome());
        stmt.setString(6, produto.getDescricao());
        stmt.setInt(7, produto.getId_grupotributacao());
        stmt.setInt(8, produto.getId_categoria());
//    stmt.setInt(8, produto.getId_cfop());
//    stmt.setInt(9, produto.getId_cst());
        stmt.setInt(9, produto.getId_ncm());
        stmt.setInt(10, produto.getId_cest());
        stmt.setInt(11, produto.getId_fabricante());
        stmt.setInt(12, produto.getId_fornecedor());
        stmt.setInt(13, produto.getId_unidade());
        stmt.setInt(14, produto.getId_unidadeatacado2());
        stmt.setInt(15, produto.getId_unidadeatacado3());
        stmt.setInt(16, produto.getId_unidadeatacado4());
        stmt.setInt(17, produto.getId_unidadeembalagem());
        stmt.setInt(18, produto.getId_subcategoria());
        stmt.setInt(19, produto.getId_empresa());
        stmt.setString(20, produto.getPode_desconto());
        stmt.setString(21, produto.getPode_fracionado());
        stmt.setString(22, produto.getPode_balanca());
        stmt.setString(23, produto.getPode_lote());
        stmt.setString(24, produto.getPode_comissao());
        stmt.setString(25, produto.getPode_lerpeso());
        stmt.setString(26, produto.getPode_atualizarncm());
        stmt.setString(27, produto.getPode_producao_propria());
        stmt.setString(28, produto.getPode_saneamento_fiscal());
        stmt.setString(29, produto.getDatahora_cadastro());
        stmt.setString(30, produto.getDatahora_alteracao());
        stmt.setDouble(31, produto.getPreco_compra());
        stmt.setDouble(32, produto.getValor_compra());
        stmt.setDouble(33, produto.getPreco_custo());
        stmt.setDouble(34, produto.getCusto_medio());
        stmt.setDouble(35, produto.getPreco_pmc());
        stmt.setDouble(36, produto.getPreco_venda());
        stmt.setDouble(37, produto.getMargem_ideal());
        stmt.setDouble(38, produto.getMargem_lucro());
        stmt.setDouble(39, produto.getDesconto_max());
        stmt.setDouble(40, produto.getPreco_venda2());
        stmt.setDouble(41, produto.getMargem_lucro2());
        stmt.setDouble(42, produto.getQtd_minimapv2());
        stmt.setDouble(43, produto.getDesconto_max2());
        stmt.setDouble(44, produto.getPreco_venda3());
        stmt.setDouble(45, produto.getMargem_lucro3());
        stmt.setDouble(46, produto.getQtd_minimapv3());
        stmt.setDouble(47, produto.getDesconto_max3());
        stmt.setDouble(48, produto.getPreco_venda4());
        stmt.setDouble(49, produto.getMargem_lucro4());
        stmt.setDouble(50, produto.getQtd_minimapv4());
        stmt.setDouble(51, produto.getDesconto_max4());
        stmt.setDouble(52, produto.getPreco_antigo());
        stmt.setDouble(53, produto.getValor_frete());
        stmt.setDouble(54, produto.getIpi());
        stmt.setDouble(55, produto.getPreco_promocao());
        stmt.setString(56, produto.getData_promocaoinicial());
        stmt.setString(57, produto.getData_promocaofinal());
        stmt.setDouble(58, produto.getComissao());
        stmt.setDouble(59, produto.getComissao_valor());
        stmt.setDouble(60, produto.getFidelidade_pontos());
        stmt.setDouble(61, produto.getEstoque_minimo());
        stmt.setDouble(62, produto.getEstoque_max());
        stmt.setDouble(63, produto.getEstoque_tara());
        stmt.setDouble(64, produto.getQtd_embalagem());
        stmt.setString(65, produto.getQtd_diasvalidade());
        stmt.setDouble(66, produto.getPeso_bruto());
        stmt.setDouble(67, produto.getPeso_liquido());
        stmt.setString(68, produto.getTipo_produto());
        stmt.setString(69, produto.getOrigem_produto());
        stmt.setString(70, produto.getEx_tipi());
        stmt.setString(71, produto.getAtivo());
        stmt.setString(72, produto.getObservacoes());
        stmt.setString(73, produto.getFoto());
        stmt.setString(74, produto.getFoto2());
        stmt.setString(75, produto.getFoto3());
        stmt.setString(76, produto.getLocal());
        stmt.setString(77, produto.getRef_cruzada1());
        stmt.setString(78, produto.getRef_cruzada2());
        stmt.setString(79, produto.getRef_cruzada3());
        stmt.setString(80, produto.getRef_cruzada4());
        stmt.setString(81, produto.getRef_cruzada5());
        stmt.setString(82, produto.getRef_cruzada6());
        stmt.setString(83, produto.getCod_ean());
        stmt.setString(84, produto.getCodigo_med());
        stmt.setString(85, produto.getTipo_med());
        stmt.setString(86, produto.getTabela_med());
        stmt.setString(87, produto.getLinha_med());
        stmt.setString(88, produto.getRef_anvisa_med());
        stmt.setString(89, produto.getPortaria_med());
        stmt.setString(90, produto.getRms_med());
        stmt.setString(91, produto.getData_vigencia_med());
        stmt.setString(92, produto.getEdicao_pharmacos());
        stmt.setString(93, produto.getComb_cprodanp());
        stmt.setString(94, produto.getComb_descanp());
        stmt.setDouble(95, produto.getComb_percentualgaspetroleo());
        stmt.setDouble(96, produto.getComb_percentualgasnaturalnacional());
        stmt.setDouble(97, produto.getComb_percentualgasnaturalimportado());
        stmt.setDouble(98, produto.getComb_valorpartida());
        stmt.setDouble(99, produto.getComb_percentualbiodiesel());
        stmt.setString(100, produto.getMed_classeterapeutica());
        stmt.setString(101, produto.getMed_unidademedida());
        stmt.setString(102, produto.getMed_usoprolongado());
        stmt.setString(103, produto.getMed_podeatualizar());
        stmt.setDouble(104, produto.getMed_precovendafpop());
        stmt.setDouble(105, produto.getMed_margemfpop());
        stmt.setDouble(106, produto.getMed_precovendafpopbolsafamilia());
        stmt.setDouble(107, produto.getMed_margemfpopbolsafamilia());
        stmt.setDouble(108, produto.getMed_apresentacaofpop());
//    stmt.setDouble(108, produto.getTrib_icmsaliqsaida());
//    stmt.setDouble(109, produto.getTrib_icmsaliqredbasecalcsaida());
//    stmt.setString(110, produto.getTrib_icmsobs());
//    stmt.setDouble(111, produto.getTrib_icmsfcpaliq());
//    stmt.setString(112, produto.getTrib_ipisaida());
//    stmt.setDouble(113, produto.getTrib_ipialiqsaida());
//    stmt.setString(114, produto.getTrib_pissaida());
//    stmt.setDouble(115, produto.getTrib_pisaliqsaida());
//    stmt.setString(116, produto.getTrib_cofinssaida());
//    stmt.setDouble(117, produto.getTrib_cofinsaliqsaida());
//    stmt.setString(118, produto.getTrib_genero());
        stmt.setDouble(109, produto.getTrib_fatorunidade());
        stmt.setString(110, produto.getTrib_unidadetributavel());
        stmt.setString(111, produto.getImendes_codigointerno());
        stmt.setString(112, produto.getImendes_produtonome());
        stmt.setString(113, produto.getImendes_datahoraalteracacao());
        stmt.setInt(114, produto.getId_nutricional());
        stmt.execute();
        stmt.close();
    }

    public void inseriEstoque(EstoqueSaldo estoqueSaldo) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into estoquesaldo (id_empresa,id_produto,id_localestoque,quantidade,datahora_alteracao) values ( ?, ?, ?, ?, ?);");
        stmt.setInt(1, estoqueSaldo.getId_empresa());
        stmt.setInt(2, estoqueSaldo.getId_produto());
        stmt.setInt(3, estoqueSaldo.getId_localestoque());
        stmt.setDouble(4, estoqueSaldo.getQuantidade());
        stmt.setString(5, estoqueSaldo.getDatahora_alteracao());
        stmt.execute();
        stmt.close();

        String dataHoraSrv = Funcoes.getDataHoraSrv();

        stmt = getConnection().prepareStatement("insert into ajusteestoque (id_empresa,id_localestoque,id_naturezaoperacao,id_usuario,id_produto,id_lote,estoque_desejado,estoque_antigo,diferenca,data_hora,obs,status) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, estoqueSaldo.getId_empresa());
        stmt.setInt(2, estoqueSaldo.getId_localestoque());
        stmt.setInt(3, 13); // 13 - Natureza de ajuste de estoque
        stmt.setInt(4, SessaoAberta.SessaoAberta.getUsuario().getId());
        stmt.setInt(5, estoqueSaldo.getId_produto());
        stmt.setInt(6, 0);
        stmt.setDouble(7, estoqueSaldo.getQuantidade());
        stmt.setDouble(8, 0);
        stmt.setDouble(9, estoqueSaldo.getQuantidade());
        stmt.setString(10, dataHoraSrv);
        stmt.setString(11, "IMPORTACAO DE TABELAS VIA LC");
        stmt.setString(12, "AEC");
        stmt.execute();
        stmt.close();

        int ultimoId = Funcoes.getUltimoId();

        stmt = getConnection().prepareStatement("insert into estoque (id_empresa,id_localestoque,id_naturezaoperacao,id_controle,id_produto,id_lote,quantidade,data_hora,operacao,tipo,descricao_tipo,descricao) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, estoqueSaldo.getId_empresa());
        stmt.setInt(2, estoqueSaldo.getId_localestoque());
        stmt.setInt(3, 13); // 13 - Natureza de ajuste de estoque
        stmt.setInt(4, ultimoId);
        stmt.setInt(5, estoqueSaldo.getId_produto());
        stmt.setInt(6, 0);
        stmt.setDouble(7, estoqueSaldo.getQuantidade());
        stmt.setString(8, dataHoraSrv);
        stmt.setString(9, "E");
        stmt.setString(10, "AEC");
        stmt.setString(11, "AJUSTE DE ESTOQUE RAPIDO");
        stmt.setString(12, "AJUSTE DE ESTOQUE RAPIDO");
        stmt.execute();
        stmt.close();

    }

    public void inseriEstoqueLote(List<EstoqueSaldo> lista) throws Exception {
        if (lista == null || lista.isEmpty()) {
            return;
        }

        PreparedStatement stmtEstoqueSaldo = getConnection().prepareStatement("insert into estoquesaldo (id_empresa,id_produto,id_localestoque,quantidade,datahora_alteracao) values ( ?, ?, ?, ?, ?);");
        try {
            for (EstoqueSaldo estoqueSaldo : lista) {
                stmtEstoqueSaldo.setInt(1, estoqueSaldo.getId_empresa());
                stmtEstoqueSaldo.setInt(2, estoqueSaldo.getId_produto());
                stmtEstoqueSaldo.setInt(3, estoqueSaldo.getId_localestoque());
                stmtEstoqueSaldo.setDouble(4, estoqueSaldo.getQuantidade());
                stmtEstoqueSaldo.setString(5, estoqueSaldo.getDatahora_alteracao());
                stmtEstoqueSaldo.addBatch();
            }
            stmtEstoqueSaldo.executeBatch();
        } finally {
            stmtEstoqueSaldo.close();
        }

        String dataHoraSrv = Funcoes.getDataHoraSrv();

        // ajusteestoque -> estoque dependem do LAST_INSERT_ID() gerado em ajusteestoque,
        // por isso não podem ser batelados via addBatch; os PreparedStatements são
        // preparados uma única vez e reutilizados a cada linha para evitar reabrir o SQL.
        PreparedStatement stmtAjusteEstoque = getConnection().prepareStatement("insert into ajusteestoque (id_empresa,id_localestoque,id_naturezaoperacao,id_usuario,id_produto,id_lote,estoque_desejado,estoque_antigo,diferenca,data_hora,obs,status) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        PreparedStatement stmtEstoque = getConnection().prepareStatement("insert into estoque (id_empresa,id_localestoque,id_naturezaoperacao,id_controle,id_produto,id_lote,quantidade,data_hora,operacao,tipo,descricao_tipo,descricao) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");

        try {
            for (EstoqueSaldo estoqueSaldo : lista) {
                stmtAjusteEstoque.setInt(1, estoqueSaldo.getId_empresa());
                stmtAjusteEstoque.setInt(2, estoqueSaldo.getId_localestoque());
                stmtAjusteEstoque.setInt(3, 13); // 13 - Natureza de ajuste de estoque
                stmtAjusteEstoque.setInt(4, SessaoAberta.SessaoAberta.getUsuario().getId());
                stmtAjusteEstoque.setInt(5, estoqueSaldo.getId_produto());
                stmtAjusteEstoque.setInt(6, 0);
                stmtAjusteEstoque.setDouble(7, estoqueSaldo.getQuantidade());
                stmtAjusteEstoque.setDouble(8, 0);
                stmtAjusteEstoque.setDouble(9, estoqueSaldo.getQuantidade());
                stmtAjusteEstoque.setString(10, dataHoraSrv);
                stmtAjusteEstoque.setString(11, "IMPORTACAO DE TABELAS VIA LC");
                stmtAjusteEstoque.setString(12, "AEC");
                stmtAjusteEstoque.executeUpdate();

                int ultimoId = Funcoes.getUltimoId();

                stmtEstoque.setInt(1, estoqueSaldo.getId_empresa());
                stmtEstoque.setInt(2, estoqueSaldo.getId_localestoque());
                stmtEstoque.setInt(3, 13); // 13 - Natureza de ajuste de estoque
                stmtEstoque.setInt(4, ultimoId);
                stmtEstoque.setInt(5, estoqueSaldo.getId_produto());
                stmtEstoque.setInt(6, 0);
                stmtEstoque.setDouble(7, estoqueSaldo.getQuantidade());
                stmtEstoque.setString(8, dataHoraSrv);
                stmtEstoque.setString(9, "E");
                stmtEstoque.setString(10, "AEC");
                stmtEstoque.setString(11, "AJUSTE DE ESTOQUE RAPIDO");
                stmtEstoque.setString(12, "AJUSTE DE ESTOQUE RAPIDO");
                stmtEstoque.executeUpdate();
            }
        } finally {
            stmtAjusteEstoque.close();
            stmtEstoque.close();
        }
    }

    public void inseriLocalEstoque(LocalEstoque localEstoque) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into localestoque (id,id_empresa,nome,ativo) values ( ?, ?, ?, ?);");
        stmt.setInt(1, localEstoque.getId());
        stmt.setInt(2, localEstoque.getId_empresa());
        stmt.setString(3, localEstoque.getNome());
        stmt.setString(4, localEstoque.getAtivo());
        stmt.execute();
        stmt.close();
    }

    public void inseriCliente(Cliente cliente) throws Exception {
        PreparedStatement stmt;
        stmt = getConnection().prepareStatement("insert into cliente (id,cpf_cnpj,ie,ie_indicador,im,nome,rg,razao_social,endereco,numero,referencia,cep,bairro,telefone,tel_comercial,fax,limite_credito,obs,endereco2,numero2,referencia2,cep2,bairro2,ativo,tipo,id_pais,id_estado,id_cidade,id_estado2,id_cidade2,id_empresa,id_clientecanal,pai_adi,mae_adi,nascimento_adi,sexo_adi,estcivil_adi,apelido_adi,email_adi,id_cidades_adi,id_estados_adi,empresa,fone_emp,endereco_emp,numero_emp,cep_emp,bairro_emp,cargo_emp,renda_emp,admissao_emp,id_cidades_emp,id_estados_emp,conjuje,cpf_conj,rg_conj,nascimento_conj,empresa_conj,fone_conj,endereco_conj,numero_conj,cep_conj,bairro_conj,cargo_conj,renda_conj,admissao_conj,id_cidades_conj,id_estados_conj,referencias,comercial_1,comercial_2,comercial_3,bancaria_1,bancaria_2,emissao,orgao,data_cadastro,datahora_alteracao,foto,poupanca,pode_aprazo,pode_cartacobranca,numero_contrato,numero_cartao,tabela_preco,id_vendedor,filiacao_fonemae,filiacao_fonepai,filiacao_endereco,filiacao_referencia,filiacao_numero,filiacao_cep,filiacao_bairro,filiacao_idcidade,filiacao_idestado,avalista_nome,avalista_cpf,avalista_rg,avalista_nascimento,avalista_fone,avalista_endereco,avalista_numero,avalista_cep,avalista_bairro,avalista_empresa,avalista_cargo,avalista_renda,avalista_admissao,avalista_idcidade,avalista_idestado,isuf) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        stmt.setInt(1, cliente.getId());
        stmt.setString(2, cliente.getCpf_cnpj());
        stmt.setString(3, cliente.getIe());
        stmt.setString(4, cliente.getIe_indicador());
        stmt.setString(5, cliente.getIm());
        stmt.setString(6, cliente.getNome());
        stmt.setString(7, cliente.getRg());
        stmt.setString(8, cliente.getRazao_social());
        stmt.setString(9, cliente.getEndereco());
        stmt.setString(10, cliente.getNumero());
        stmt.setString(11, cliente.getReferencia());
        stmt.setString(12, cliente.getCep());
        stmt.setString(13, cliente.getBairro());
        stmt.setString(14, cliente.getTelefone());
        stmt.setString(15, cliente.getTel_comercial());
        stmt.setString(16, cliente.getFax());
        stmt.setDouble(17, cliente.getLimite_credito());
        stmt.setString(18, cliente.getObs());
        stmt.setString(19, cliente.getEndereco2());
        stmt.setString(20, cliente.getNumero2());
        stmt.setString(21, cliente.getReferencia2());
        stmt.setString(22, cliente.getCep2());
        stmt.setString(23, cliente.getBairro2());
        stmt.setString(24, cliente.getAtivo());
        stmt.setString(25, cliente.getTipo());
        stmt.setInt(26, cliente.getId_pais());
        stmt.setInt(27, cliente.getId_estado());
        stmt.setInt(28, cliente.getId_cidade());
        stmt.setInt(29, cliente.getId_estado2());
        stmt.setInt(30, cliente.getId_cidade2());
        stmt.setInt(31, cliente.getId_empresa());
        stmt.setInt(32, cliente.getId_clientecanal());
        stmt.setString(33, cliente.getPai_adi());
        stmt.setString(34, cliente.getMae_adi());
        stmt.setString(35, cliente.getNascimento_adi());
        stmt.setString(36, cliente.getSexo_adi());
        stmt.setString(37, cliente.getEstcivil_adi());
        stmt.setString(38, cliente.getApelido_adi());
        stmt.setString(39, cliente.getEmail_adi());
        stmt.setInt(40, cliente.getId_cidades_adi());
        stmt.setInt(41, cliente.getId_estados_adi());
        stmt.setString(42, cliente.getEmpresa());
        stmt.setString(43, cliente.getFone_emp());
        stmt.setString(44, cliente.getEndereco_emp());
        stmt.setString(45, cliente.getNumero_emp());
        stmt.setString(46, cliente.getCep_emp());
        stmt.setString(47, cliente.getBairro_emp());
        stmt.setString(48, cliente.getCargo_emp());
        stmt.setDouble(49, cliente.getRenda_emp());
        stmt.setString(50, cliente.getAdmissao_emp());
        stmt.setInt(51, cliente.getId_cidades_emp());
        stmt.setInt(52, cliente.getId_estados_emp());
        stmt.setString(53, cliente.getConjuje());
        stmt.setString(54, cliente.getCpf_conj());
        stmt.setString(55, cliente.getRg_conj());
        stmt.setString(56, cliente.getNascimento_conj());
        stmt.setString(57, cliente.getEmpresa_conj());
        stmt.setString(58, cliente.getFone_conj());
        stmt.setString(59, cliente.getEndereco_conj());
        stmt.setString(60, cliente.getNumero_conj());
        stmt.setString(61, cliente.getCep_conj());
        stmt.setString(62, cliente.getBairro_conj());
        stmt.setString(63, cliente.getCargo_conj());
        stmt.setDouble(64, cliente.getRenda_conj());
        stmt.setString(65, cliente.getAdmissao_conj());
        stmt.setInt(66, cliente.getId_cidades_conj());
        stmt.setInt(67, cliente.getId_estados_conj());
        stmt.setString(68, cliente.getReferencias());
        stmt.setString(69, cliente.getComercial_1());
        stmt.setString(70, cliente.getComercial_2());
        stmt.setString(71, cliente.getComercial_3());
        stmt.setString(72, cliente.getBancaria_1());
        stmt.setString(73, cliente.getBancaria_2());
        stmt.setString(74, cliente.getEmissao());
        stmt.setString(75, cliente.getOrgao());
        stmt.setString(76, cliente.getData_cadastro());
        stmt.setString(77, cliente.getDatahora_alteracao());
        stmt.setString(78, cliente.getFoto());
        stmt.setDouble(79, cliente.getPoupanca());
        stmt.setString(80, cliente.getPode_aprazo());
        stmt.setString(81, cliente.getPode_cartacobranca());
        stmt.setString(82, cliente.getNumero_contrato());
        stmt.setString(83, cliente.getNumero_cartao());
        stmt.setString(84, cliente.getTabela_preco());
        stmt.setInt(85, cliente.getId_vendedor());
        stmt.setString(86, cliente.getFiliacao_fonemae());
        stmt.setString(87, cliente.getFiliacao_fonepai());
        stmt.setString(88, cliente.getFiliacao_endereco());
        stmt.setString(89, cliente.getFiliacao_referencia());
        stmt.setString(90, cliente.getFiliacao_numero());
        stmt.setString(91, cliente.getFiliacao_cep());
        stmt.setString(92, cliente.getFiliacao_bairro());
        stmt.setInt(93, cliente.getFiliacao_idcidade());
        stmt.setInt(94, cliente.getFiliacao_idestado());
        stmt.setString(95, cliente.getAvalista_nome());
        stmt.setString(96, cliente.getAvalista_cpf());
        stmt.setString(97, cliente.getAvalista_rg());
        stmt.setString(98, cliente.getAvalista_nascimento());
        stmt.setString(99, cliente.getAvalista_fone());
        stmt.setString(100, cliente.getAvalista_endereco());
        stmt.setString(101, cliente.getAvalista_numero());
        stmt.setString(102, cliente.getAvalista_cep());
        stmt.setString(103, cliente.getAvalista_bairro());
        stmt.setString(104, cliente.getAvalista_empresa());
        stmt.setString(105, cliente.getAvalista_cargo());
        stmt.setDouble(106, cliente.getAvalista_renda());
        stmt.setString(107, cliente.getAvalista_admissao());
        stmt.setInt(108, cliente.getAvalista_idcidade());
        stmt.setInt(109, cliente.getAvalista_idestado());
        stmt.setString(110, cliente.getIsuf());
        stmt.execute();
        stmt.close();
    }

    public void inseriGrupoTributacaoBatch(List<GrupoTributacao> lista) throws Exception {
        if (lista == null || lista.isEmpty()) {
            return;
        }
        PreparedStatement stmt = getConnection().prepareStatement("insert into grupotributacao (id,nome,uf,id_estado,id_ncm,id_cest,id_cst,id_cfop,id_cfop_bonificacao,id_cfop_devolucao,id_cfop_transferencia,ncm,origem,genero,icms_saida_aliquota,icms_saida_aliquota_red_base_calc,icms_fcp_aliquota,icms_observacao_fiscal,icms_difererimento_aliquota,icms_pode_desonerado,icms_motivo_desonerado,icms_desonerado_aliquota,icms_indic_deduz_desonerado,icms_efetivo_aliquota,icms_efetivo_aliquota_red_base_calc,icms_st_aliquota,icms_st_red_base_calc_aliquota,icms_isencao_aliquota,icms_iva,icms_codigo_beneficio_fiscal,pis_saida,pis_saida_aliquota,pis_nri,cofins_saida,cofins_saida_aliquota,cofins_nri,ipi_cst,ipi_ex,ipi_aliquota,ipi_codigo_enquadramento,preco_cmv,imendes_codigo_grupo,imendes_codigo_regra,imendes_datahora_alteracao,datahora_alteracao,ativo,icms_st_aliq_fcp) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        for (GrupoTributacao grupoTributacao : lista) {
            stmt.setInt(1, grupoTributacao.getId());
            stmt.setString(2, grupoTributacao.getNome());
            stmt.setString(3, grupoTributacao.getUf());
            stmt.setInt(4, grupoTributacao.getId_estado());
            stmt.setInt(5, grupoTributacao.getId_ncm());
            stmt.setInt(6, grupoTributacao.getId_cest());
            stmt.setInt(7, grupoTributacao.getId_cst());
            stmt.setInt(8, grupoTributacao.getId_cfop());
            stmt.setInt(9, grupoTributacao.getId_cfop_bonificacao());
            stmt.setInt(10, grupoTributacao.getId_cfop_devolucao());
            stmt.setInt(11, grupoTributacao.getId_cfop_transferencia());
            stmt.setString(12, grupoTributacao.getNcm());
            stmt.setString(13, grupoTributacao.getOrigem());
            stmt.setString(14, grupoTributacao.getGenero());
            stmt.setDouble(15, grupoTributacao.getIcms_saida_aliquota());
            stmt.setDouble(16, grupoTributacao.getIcms_saida_aliquota_red_base_calc());
            stmt.setDouble(17, grupoTributacao.getIcms_fcp_aliquota());
            stmt.setString(18, grupoTributacao.getIcms_observacao_fiscal());
            stmt.setDouble(19, grupoTributacao.getIcms_difererimento_aliquota());
            stmt.setString(20, grupoTributacao.getIcms_pode_desonerado());
            stmt.setString(21, grupoTributacao.getIcms_motivo_desonerado());
            stmt.setDouble(22, grupoTributacao.getIcms_desonerado_aliquota());
            stmt.setString(23, grupoTributacao.getIcms_indic_deduz_desonerado());
            stmt.setDouble(24, grupoTributacao.getIcms_efetivo_aliquota());
            stmt.setDouble(25, grupoTributacao.getIcms_efetivo_aliquota_red_base_calc());
            stmt.setDouble(26, grupoTributacao.getIcms_st_aliquota());
            stmt.setDouble(27, grupoTributacao.getIcms_st_red_base_calc_aliquota());
            stmt.setDouble(28, grupoTributacao.getIcms_isencao_aliquota());
            stmt.setDouble(29, grupoTributacao.getIcms_iva());
            stmt.setString(30, grupoTributacao.getIcms_codigo_beneficio_fiscal());
            stmt.setString(31, grupoTributacao.getPis_saida());
            stmt.setDouble(32, grupoTributacao.getPis_saida_aliquota());
            stmt.setString(33, grupoTributacao.getPis_nri());
            stmt.setString(34, grupoTributacao.getCofins_saida());
            stmt.setDouble(35, grupoTributacao.getCofins_saida_aliquota());
            stmt.setString(36, grupoTributacao.getCofins_nri());
            stmt.setString(37, grupoTributacao.getIpi_cst());
            stmt.setString(38, grupoTributacao.getIpi_ex());
            stmt.setDouble(39, grupoTributacao.getIpi_aliquota());
            stmt.setString(40, grupoTributacao.getIpi_codigo_enquadramento());
            stmt.setDouble(41, grupoTributacao.getPreco_cmv());
            stmt.setString(42, grupoTributacao.getImendes_codigo_grupo());
            stmt.setString(43, grupoTributacao.getImendes_codigo_regra());
            stmt.setString(44, grupoTributacao.getImendes_datahora_alteracao());
            stmt.setString(45, grupoTributacao.getDatahora_alteracao());
            stmt.setString(46, grupoTributacao.getAtivo());
            stmt.setDouble(47, grupoTributacao.getIcms_st_aliq_fcp());
            stmt.addBatch();
        }
        stmt.executeBatch();
        stmt.close();
    }

    public void inseriProdutoBatch(List<Produto> lista) throws Exception {
        if (lista == null || lista.isEmpty()) {
            return;
        }
        PreparedStatement stmt = getConnection().prepareStatement("insert into produto (id,codigo,referencia,codigo_barras,nome,descricao,id_grupotributacao,id_categoria,id_ncm,id_cest,id_fabricante,id_fornecedor,id_unidade,id_unidadeatacado2,id_unidadeatacado3,id_unidadeatacado4,id_unidadeembalagem,id_subcategoria,id_empresa,pode_desconto,pode_fracionado,pode_balanca,pode_lote,pode_comissao,pode_lerpeso,pode_atualizarncm,pode_producao_propria,pode_saneamento_fiscal,datahora_cadastro,datahora_alteracao,preco_compra,valor_compra,preco_custo,custo_medio,preco_pmc,preco_venda,margem_ideal,margem_lucro,desconto_max,preco_venda2,margem_lucro2,qtd_minimapv2,desconto_max2,preco_venda3,margem_lucro3,qtd_minimapv3,desconto_max3,preco_venda4,margem_lucro4,qtd_minimapv4,desconto_max4,preco_antigo,valor_frete,ipi,preco_promocao,data_promocaoinicial,data_promocaofinal,comissao,comissao_valor,fidelidade_pontos,estoque_minimo,estoque_max,estoque_tara,qtd_embalagem,qtd_diasvalidade,peso_bruto,peso_liquido,tipo_produto,origem_produto,ex_tipi,ativo,observacoes,foto,foto2,foto3,local,ref_cruzada1,ref_cruzada2,ref_cruzada3,ref_cruzada4,ref_cruzada5,ref_cruzada6,cod_ean,codigo_med,tipo_med,tabela_med,linha_med,ref_anvisa_med,portaria_med,rms_med,data_vigencia_med,edicao_pharmacos,comb_cprodanp,comb_descanp,comb_percentualgaspetroleo,comb_percentualgasnaturalnacional,comb_percentualgasnaturalimportado,comb_valorpartida,comb_percentualbiodiesel,med_classeterapeutica,med_unidademedida,med_usoprolongado,med_podeatualizar,med_precovendafpop,med_margemfpop,med_precovendafpopbolsafamilia,med_margemfpopbolsafamilia,med_apresentacaofpop,trib_fatorunidade,trib_unidadetributavel,imendes_codigointerno,imendes_produtonome,imendes_datahoraalteracacao,id_nutricional) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        for (Produto produto : lista) {
            stmt.setInt(1, produto.getId());
            stmt.setString(2, produto.getCodigo());
            stmt.setString(3, produto.getReferencia());
            stmt.setString(4, produto.getCodigo_barras());
            stmt.setString(5, produto.getNome());
            stmt.setString(6, produto.getDescricao());
            stmt.setInt(7, produto.getId_grupotributacao());
            stmt.setInt(8, produto.getId_categoria());
            stmt.setInt(9, produto.getId_ncm());
            stmt.setInt(10, produto.getId_cest());
            stmt.setInt(11, produto.getId_fabricante());
            stmt.setInt(12, produto.getId_fornecedor());
            stmt.setInt(13, produto.getId_unidade());
            stmt.setInt(14, produto.getId_unidadeatacado2());
            stmt.setInt(15, produto.getId_unidadeatacado3());
            stmt.setInt(16, produto.getId_unidadeatacado4());
            stmt.setInt(17, produto.getId_unidadeembalagem());
            stmt.setInt(18, produto.getId_subcategoria());
            stmt.setInt(19, produto.getId_empresa());
            stmt.setString(20, produto.getPode_desconto());
            stmt.setString(21, produto.getPode_fracionado());
            stmt.setString(22, produto.getPode_balanca());
            stmt.setString(23, produto.getPode_lote());
            stmt.setString(24, produto.getPode_comissao());
            stmt.setString(25, produto.getPode_lerpeso());
            stmt.setString(26, produto.getPode_atualizarncm());
            stmt.setString(27, produto.getPode_producao_propria());
            stmt.setString(28, produto.getPode_saneamento_fiscal());
            stmt.setString(29, produto.getDatahora_cadastro());
            stmt.setString(30, produto.getDatahora_alteracao());
            stmt.setDouble(31, produto.getPreco_compra());
            stmt.setDouble(32, produto.getValor_compra());
            stmt.setDouble(33, produto.getPreco_custo());
            stmt.setDouble(34, produto.getCusto_medio());
            stmt.setDouble(35, produto.getPreco_pmc());
            stmt.setDouble(36, produto.getPreco_venda());
            stmt.setDouble(37, produto.getMargem_ideal());
            stmt.setDouble(38, produto.getMargem_lucro());
            stmt.setDouble(39, produto.getDesconto_max());
            stmt.setDouble(40, produto.getPreco_venda2());
            stmt.setDouble(41, produto.getMargem_lucro2());
            stmt.setDouble(42, produto.getQtd_minimapv2());
            stmt.setDouble(43, produto.getDesconto_max2());
            stmt.setDouble(44, produto.getPreco_venda3());
            stmt.setDouble(45, produto.getMargem_lucro3());
            stmt.setDouble(46, produto.getQtd_minimapv3());
            stmt.setDouble(47, produto.getDesconto_max3());
            stmt.setDouble(48, produto.getPreco_venda4());
            stmt.setDouble(49, produto.getMargem_lucro4());
            stmt.setDouble(50, produto.getQtd_minimapv4());
            stmt.setDouble(51, produto.getDesconto_max4());
            stmt.setDouble(52, produto.getPreco_antigo());
            stmt.setDouble(53, produto.getValor_frete());
            stmt.setDouble(54, produto.getIpi());
            stmt.setDouble(55, produto.getPreco_promocao());
            stmt.setString(56, produto.getData_promocaoinicial());
            stmt.setString(57, produto.getData_promocaofinal());
            stmt.setDouble(58, produto.getComissao());
            stmt.setDouble(59, produto.getComissao_valor());
            stmt.setDouble(60, produto.getFidelidade_pontos());
            stmt.setDouble(61, produto.getEstoque_minimo());
            stmt.setDouble(62, produto.getEstoque_max());
            stmt.setDouble(63, produto.getEstoque_tara());
            stmt.setDouble(64, produto.getQtd_embalagem());
            stmt.setString(65, produto.getQtd_diasvalidade());
            stmt.setDouble(66, produto.getPeso_bruto());
            stmt.setDouble(67, produto.getPeso_liquido());
            stmt.setString(68, produto.getTipo_produto());
            stmt.setString(69, produto.getOrigem_produto());
            stmt.setString(70, produto.getEx_tipi());
            stmt.setString(71, produto.getAtivo());
            stmt.setString(72, produto.getObservacoes());
            stmt.setString(73, produto.getFoto());
            stmt.setString(74, produto.getFoto2());
            stmt.setString(75, produto.getFoto3());
            stmt.setString(76, produto.getLocal());
            stmt.setString(77, produto.getRef_cruzada1());
            stmt.setString(78, produto.getRef_cruzada2());
            stmt.setString(79, produto.getRef_cruzada3());
            stmt.setString(80, produto.getRef_cruzada4());
            stmt.setString(81, produto.getRef_cruzada5());
            stmt.setString(82, produto.getRef_cruzada6());
            stmt.setString(83, produto.getCod_ean());
            stmt.setString(84, produto.getCodigo_med());
            stmt.setString(85, produto.getTipo_med());
            stmt.setString(86, produto.getTabela_med());
            stmt.setString(87, produto.getLinha_med());
            stmt.setString(88, produto.getRef_anvisa_med());
            stmt.setString(89, produto.getPortaria_med());
            stmt.setString(90, produto.getRms_med());
            stmt.setString(91, produto.getData_vigencia_med());
            stmt.setString(92, produto.getEdicao_pharmacos());
            stmt.setString(93, produto.getComb_cprodanp());
            stmt.setString(94, produto.getComb_descanp());
            stmt.setDouble(95, produto.getComb_percentualgaspetroleo());
            stmt.setDouble(96, produto.getComb_percentualgasnaturalnacional());
            stmt.setDouble(97, produto.getComb_percentualgasnaturalimportado());
            stmt.setDouble(98, produto.getComb_valorpartida());
            stmt.setDouble(99, produto.getComb_percentualbiodiesel());
            stmt.setString(100, produto.getMed_classeterapeutica());
            stmt.setString(101, produto.getMed_unidademedida());
            stmt.setString(102, produto.getMed_usoprolongado());
            stmt.setString(103, produto.getMed_podeatualizar());
            stmt.setDouble(104, produto.getMed_precovendafpop());
            stmt.setDouble(105, produto.getMed_margemfpop());
            stmt.setDouble(106, produto.getMed_precovendafpopbolsafamilia());
            stmt.setDouble(107, produto.getMed_margemfpopbolsafamilia());
            stmt.setDouble(108, produto.getMed_apresentacaofpop());
            stmt.setDouble(109, produto.getTrib_fatorunidade());
            stmt.setString(110, produto.getTrib_unidadetributavel());
            stmt.setString(111, produto.getImendes_codigointerno());
            stmt.setString(112, produto.getImendes_produtonome());
            stmt.setString(113, produto.getImendes_datahoraalteracacao());
            stmt.setInt(114, produto.getId_nutricional());
            stmt.addBatch();
        }
        stmt.executeBatch();
        stmt.close();
    }

    public void inseriClienteBatch(List<Cliente> lista) throws Exception {
        if (lista == null || lista.isEmpty()) {
            return;
        }
        PreparedStatement stmt = getConnection().prepareStatement("insert into cliente (id,cpf_cnpj,ie,ie_indicador,im,nome,rg,razao_social,endereco,numero,referencia,cep,bairro,telefone,tel_comercial,fax,limite_credito,obs,endereco2,numero2,referencia2,cep2,bairro2,ativo,tipo,id_pais,id_estado,id_cidade,id_estado2,id_cidade2,id_empresa,id_clientecanal,pai_adi,mae_adi,nascimento_adi,sexo_adi,estcivil_adi,apelido_adi,email_adi,id_cidades_adi,id_estados_adi,empresa,fone_emp,endereco_emp,numero_emp,cep_emp,bairro_emp,cargo_emp,renda_emp,admissao_emp,id_cidades_emp,id_estados_emp,conjuje,cpf_conj,rg_conj,nascimento_conj,empresa_conj,fone_conj,endereco_conj,numero_conj,cep_conj,bairro_conj,cargo_conj,renda_conj,admissao_conj,id_cidades_conj,id_estados_conj,referencias,comercial_1,comercial_2,comercial_3,bancaria_1,bancaria_2,emissao,orgao,data_cadastro,datahora_alteracao,foto,poupanca,pode_aprazo,pode_cartacobranca,numero_contrato,numero_cartao,tabela_preco,id_vendedor,filiacao_fonemae,filiacao_fonepai,filiacao_endereco,filiacao_referencia,filiacao_numero,filiacao_cep,filiacao_bairro,filiacao_idcidade,filiacao_idestado,avalista_nome,avalista_cpf,avalista_rg,avalista_nascimento,avalista_fone,avalista_endereco,avalista_numero,avalista_cep,avalista_bairro,avalista_empresa,avalista_cargo,avalista_renda,avalista_admissao,avalista_idcidade,avalista_idestado,isuf) values ( ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);");
        for (Cliente cliente : lista) {
            stmt.setInt(1, cliente.getId());
            stmt.setString(2, cliente.getCpf_cnpj());
            stmt.setString(3, cliente.getIe());
            stmt.setString(4, cliente.getIe_indicador());
            stmt.setString(5, cliente.getIm());
            stmt.setString(6, cliente.getNome());
            stmt.setString(7, cliente.getRg());
            stmt.setString(8, cliente.getRazao_social());
            stmt.setString(9, cliente.getEndereco());
            stmt.setString(10, cliente.getNumero());
            stmt.setString(11, cliente.getReferencia());
            stmt.setString(12, cliente.getCep());
            stmt.setString(13, cliente.getBairro());
            stmt.setString(14, cliente.getTelefone());
            stmt.setString(15, cliente.getTel_comercial());
            stmt.setString(16, cliente.getFax());
            stmt.setDouble(17, cliente.getLimite_credito());
            stmt.setString(18, cliente.getObs());
            stmt.setString(19, cliente.getEndereco2());
            stmt.setString(20, cliente.getNumero2());
            stmt.setString(21, cliente.getReferencia2());
            stmt.setString(22, cliente.getCep2());
            stmt.setString(23, cliente.getBairro2());
            stmt.setString(24, cliente.getAtivo());
            stmt.setString(25, cliente.getTipo());
            stmt.setInt(26, cliente.getId_pais());
            stmt.setInt(27, cliente.getId_estado());
            stmt.setInt(28, cliente.getId_cidade());
            stmt.setInt(29, cliente.getId_estado2());
            stmt.setInt(30, cliente.getId_cidade2());
            stmt.setInt(31, cliente.getId_empresa());
            stmt.setInt(32, cliente.getId_clientecanal());
            stmt.setString(33, cliente.getPai_adi());
            stmt.setString(34, cliente.getMae_adi());
            stmt.setString(35, cliente.getNascimento_adi());
            stmt.setString(36, cliente.getSexo_adi());
            stmt.setString(37, cliente.getEstcivil_adi());
            stmt.setString(38, cliente.getApelido_adi());
            stmt.setString(39, cliente.getEmail_adi());
            stmt.setInt(40, cliente.getId_cidades_adi());
            stmt.setInt(41, cliente.getId_estados_adi());
            stmt.setString(42, cliente.getEmpresa());
            stmt.setString(43, cliente.getFone_emp());
            stmt.setString(44, cliente.getEndereco_emp());
            stmt.setString(45, cliente.getNumero_emp());
            stmt.setString(46, cliente.getCep_emp());
            stmt.setString(47, cliente.getBairro_emp());
            stmt.setString(48, cliente.getCargo_emp());
            stmt.setDouble(49, cliente.getRenda_emp());
            stmt.setString(50, cliente.getAdmissao_emp());
            stmt.setInt(51, cliente.getId_cidades_emp());
            stmt.setInt(52, cliente.getId_estados_emp());
            stmt.setString(53, cliente.getConjuje());
            stmt.setString(54, cliente.getCpf_conj());
            stmt.setString(55, cliente.getRg_conj());
            stmt.setString(56, cliente.getNascimento_conj());
            stmt.setString(57, cliente.getEmpresa_conj());
            stmt.setString(58, cliente.getFone_conj());
            stmt.setString(59, cliente.getEndereco_conj());
            stmt.setString(60, cliente.getNumero_conj());
            stmt.setString(61, cliente.getCep_conj());
            stmt.setString(62, cliente.getBairro_conj());
            stmt.setString(63, cliente.getCargo_conj());
            stmt.setDouble(64, cliente.getRenda_conj());
            stmt.setString(65, cliente.getAdmissao_conj());
            stmt.setInt(66, cliente.getId_cidades_conj());
            stmt.setInt(67, cliente.getId_estados_conj());
            stmt.setString(68, cliente.getReferencias());
            stmt.setString(69, cliente.getComercial_1());
            stmt.setString(70, cliente.getComercial_2());
            stmt.setString(71, cliente.getComercial_3());
            stmt.setString(72, cliente.getBancaria_1());
            stmt.setString(73, cliente.getBancaria_2());
            stmt.setString(74, cliente.getEmissao());
            stmt.setString(75, cliente.getOrgao());
            stmt.setString(76, cliente.getData_cadastro());
            stmt.setString(77, cliente.getDatahora_alteracao());
            stmt.setString(78, cliente.getFoto());
            stmt.setDouble(79, cliente.getPoupanca());
            stmt.setString(80, cliente.getPode_aprazo());
            stmt.setString(81, cliente.getPode_cartacobranca());
            stmt.setString(82, cliente.getNumero_contrato());
            stmt.setString(83, cliente.getNumero_cartao());
            stmt.setString(84, cliente.getTabela_preco());
            stmt.setInt(85, cliente.getId_vendedor());
            stmt.setString(86, cliente.getFiliacao_fonemae());
            stmt.setString(87, cliente.getFiliacao_fonepai());
            stmt.setString(88, cliente.getFiliacao_endereco());
            stmt.setString(89, cliente.getFiliacao_referencia());
            stmt.setString(90, cliente.getFiliacao_numero());
            stmt.setString(91, cliente.getFiliacao_cep());
            stmt.setString(92, cliente.getFiliacao_bairro());
            stmt.setInt(93, cliente.getFiliacao_idcidade());
            stmt.setInt(94, cliente.getFiliacao_idestado());
            stmt.setString(95, cliente.getAvalista_nome());
            stmt.setString(96, cliente.getAvalista_cpf());
            stmt.setString(97, cliente.getAvalista_rg());
            stmt.setString(98, cliente.getAvalista_nascimento());
            stmt.setString(99, cliente.getAvalista_fone());
            stmt.setString(100, cliente.getAvalista_endereco());
            stmt.setString(101, cliente.getAvalista_numero());
            stmt.setString(102, cliente.getAvalista_cep());
            stmt.setString(103, cliente.getAvalista_bairro());
            stmt.setString(104, cliente.getAvalista_empresa());
            stmt.setString(105, cliente.getAvalista_cargo());
            stmt.setDouble(106, cliente.getAvalista_renda());
            stmt.setString(107, cliente.getAvalista_admissao());
            stmt.setInt(108, cliente.getAvalista_idcidade());
            stmt.setInt(109, cliente.getAvalista_idestado());
            stmt.setString(110, cliente.getIsuf());
            stmt.addBatch();
        }
        stmt.executeBatch();
        stmt.close();
    }

}
