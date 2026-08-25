/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package IETabela;

import Categoria.Categoria;
import Categoria.CategoriaSub;
import Categoria.CategoriaSubDAO;
import Cest.Cest;
import Cest.CestDao;
import Cfop.Cfop;
import Cfop.CfopDao;
import Cliente.Cliente;
import Cliente.ClienteDao;
import Conecxao.GenericDAO;
import Cst.Cst;
import Cst.CstDao;
import Empresa.EmpresaDao;
import Estoque.EstoqueDao;
import Estoque.EstoqueSaldo;
import Fabricante.Fabricante;
import Fabricante.FabricanteDao;
import Fornecedor.Fornecedor;
import Fornecedor.FornecedorDAO;
import GrupoTributacao.GrupoTributacao;
import GrupoTributacao.GrupoTributacaoDao;
import LocalEstoque.LocalEstoque;
import LocalEstoque.LocalEstoqueDao;
import Mensagens.MsgTelaOK;
import Ncm.Ncm;
import Ncm.NcmDao;
import Pagamento.PagamentoDao;
import Pagar.Pagar;
import Pagar.PagarDao;
import Produto.Produto;
import Produto.ProdutoDao;
import Receber.Receber;
import Receber.ReceberDao;
import SessaoAberta.SessaoAberta;
import Unidade.Unidade;
import Unidade.UnidadeDao;
import Util.Funcoes;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.ZoneId;
import java.util.List;
import javax.swing.JTable;
import javax.xml.bind.JAXBContext;
import javax.xml.bind.Marshaller;
import javax.xml.bind.Unmarshaller;

/**
 *
 * @author Fabricio
 */
public class IEArquivo extends GenericDAO {

    public EstruturaExportacao tabelasXml = new EstruturaExportacao();
    private IEDao iEDao = new IEDao();

    private static final int LOTE_PRODUTOS = 5000;
    private static final int LOTE_ESTOQUE = 5000;
    private static final int LOTE_RECEBER = 5000;
    private static final int LOTE_PAGAR = 5000;
    private static final int LOTE_GRUPO_TRIBUTACAO = 2000;
    private static final int LOTE_CLIENTE = 2000;

    //ler arquivo
    public void lerArquivoXml(String caminhoArquivo, JTable jTable) throws Exception {
        JAXBContext context = JAXBContext.newInstance(EstruturaExportacao.class);
        Unmarshaller un = context.createUnmarshaller();
        InputStream inputStream = new FileInputStream(new File(caminhoArquivo));
        InputStreamReader inputStreamReader = new InputStreamReader(inputStream, "ISO-8859-1");
        tabelasXml = (EstruturaExportacao) un.unmarshal(inputStreamReader);
        inputStream.close();
        inputStreamReader.close();
    }

    //atualiza tabelas
    public void importar() throws Exception {
        Connection com = getConnection();
        com.setAutoCommit(false);
        try {
            atualizaCategoria();
            atualizaSubCategoria();
            atualizaFabricante();
            atualizaUnidade();
            atualizaFornecedor();
            atualizaNcm();
            atualizaCest();
            atualizaCfop();
            atualizaCst();
            atualizaGrupoTributacao();
            atualizaProduto();
            atualizaLocalEstoque();
            atualizaEstoque();
            atualizaCliente();
            com.commit();
            new MsgTelaOK(null, "Tabelas importada com sucesso").setVisible(true);
        } catch (Exception ex) {
            ex.printStackTrace();
            com.rollback();
            throw new Exception("ROLLBACK ATIVADO, ESTA TRANSAÇÃO SERÁ DESFEITA\n" + ex.getMessage());
        } finally {
            com.setAutoCommit(true);
        }
    }

    private void atualizaCategoria() throws Exception {
        if (tabelasXml.getCategoriaLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from categoria;");
            stmt.executeUpdate();
            stmt.close();

            for (Categoria categoria : tabelasXml.getCategoriaLista()) {
                iEDao.inseriCategoria(categoria);
            }
        }
    }

    private void atualizaSubCategoria() throws Exception {
        if (tabelasXml.getSubcategoriaLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from subcategoria;");
            stmt.executeUpdate();
            stmt.close();

            for (CategoriaSub subCategoria : tabelasXml.getSubcategoriaLista()) {
                iEDao.inseriSubcategoria(subCategoria);
            }
        }
    }

    private void atualizaFabricante() throws Exception {
        if (tabelasXml.getFabricanteLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from fabricante;");
            stmt.executeUpdate();
            stmt.close();

            for (Fabricante fabricante : tabelasXml.getFabricanteLista()) {
                iEDao.inseriFabricante(fabricante);
            }
        }
    }

    private void atualizaUnidade() throws Exception {
        if (tabelasXml.getUnidadeLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from unidade;");
            stmt.executeUpdate();
            stmt.close();

            for (Unidade unidade : tabelasXml.getUnidadeLista()) {
                iEDao.inseriUnidade(unidade);
            }
        }
    }

    private void atualizaFornecedor() throws Exception {
        if (tabelasXml.getFornecedorLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from fornecedor;");
            stmt.executeUpdate();
            stmt.close();

            for (Fornecedor fornecedor : tabelasXml.getFornecedorLista()) {
                iEDao.inseriFornecedor(fornecedor);
            }
        }
    }

    private void atualizaNcm() throws Exception {
        if (tabelasXml.getNcmLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from ncm;");
            stmt.executeUpdate();
            stmt.close();

            for (Ncm ncm : tabelasXml.getNcmLista()) {
                iEDao.inseriNcm(ncm);
            }
        }
    }

    private void atualizaCest() throws Exception {
        if (tabelasXml.getCestLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from cest;");
            stmt.executeUpdate();
            stmt.close();

            for (Cest cest : tabelasXml.getCestLista()) {
                iEDao.inseriCest(cest);
            }
        }
    }

    private void atualizaCfop() throws Exception {
        if (tabelasXml.getCfopLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from cfop;");
            stmt.executeUpdate();
            stmt.close();

            for (Cfop cfop : tabelasXml.getCfopLista()) {
                iEDao.inseriCfop(cfop);
            }
        }
    }

    private void atualizaCst() throws Exception {
        if (tabelasXml.getCstLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from cst;");
            stmt.executeUpdate();
            stmt.close();

            for (Cst cst : tabelasXml.getCstLista()) {
                iEDao.inseriCst(cst);
            }
        }
    }

    private void atualizaGrupoTributacao() throws Exception {
        if (tabelasXml.getGrupoTributacaoLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from grupotributacao;");
            stmt.executeUpdate();
            stmt.close();

            List<GrupoTributacao> lista = tabelasXml.getGrupoTributacaoLista();
            for (GrupoTributacao grupoTributacao : lista) {
                if (grupoTributacao.getIcms_pode_desonerado() == null) {
                    grupoTributacao.setIcms_pode_desonerado("NAO");
                }
                if (grupoTributacao.getIcms_motivo_desonerado() == null) {
                    grupoTributacao.setIcms_motivo_desonerado("");
                }
                if (grupoTributacao.getIcms_indic_deduz_desonerado() == null) {
                    grupoTributacao.setIcms_indic_deduz_desonerado("");
                }
            }
            iEDao.inseriGrupoTributacaoBatch(lista);
        }
    }

    private void atualizaProduto() throws Exception {
        if (tabelasXml.getProdutoLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from produto;");
            stmt.executeUpdate();
            stmt.close();

            List<Produto> lista = tabelasXml.getProdutoLista();
            for (Produto produto : lista) {
                if (produto.getTrib_unidadetributavel() == null) {
                    produto.setTrib_unidadetributavel("");
                }
                if (produto.getPode_saneamento_fiscal() == null) {
                    produto.setPode_saneamento_fiscal("S");
                }
            }
            iEDao.inseriProdutoBatch(lista);
        }
    }

    private void atualizaLocalEstoque() throws Exception {
        if (tabelasXml.getLocalEstoqueLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from localestoque;");
            stmt.executeUpdate();
            stmt.close();

            for (LocalEstoque localEstoque : tabelasXml.getLocalEstoqueLista()) {
                iEDao.inseriLocalEstoque(localEstoque);
            }
        }
    }

    private void atualizaEstoque() throws Exception {
        if (tabelasXml.getEstoqueSaldoLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from ajusteestoque;");
            stmt.executeUpdate();
            stmt.close();
            stmt = getConnection().prepareStatement("delete from estoque;");
            stmt.executeUpdate();
            stmt.close();
            stmt = getConnection().prepareStatement("delete from estoquesaldo;");
            stmt.executeUpdate();
            stmt.close();

            iEDao.inseriEstoqueLote(tabelasXml.getEstoqueSaldoLista());
        }
    }

    private void atualizaCliente() throws Exception {
        if (tabelasXml.getClienteLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from cliente;");
            stmt.executeUpdate();
            stmt.close();

            List<Cliente> lista = tabelasXml.getClienteLista();
            for (Cliente cliente : lista) {
                cliente.setId_vendedor(0);
                if (cliente.getTabela_preco() == null || cliente.getTabela_preco().isEmpty()) {
                    cliente.setTabela_preco("NORMAL");
                }
            }
            iEDao.inseriClienteBatch(lista);
        }
    }

    //gera arquivo
    public void exportar(String caminhoArquivo, boolean podeProduto, boolean podeEstoque, boolean podeCliente, boolean podeLcWeb, boolean podeFinanceiro) throws Exception {

        if (podeLcWeb) {
            exportarLcWeb(caminhoArquivo, podeProduto);
            return;
        }

        String nomeArquivo = Funcoes.removerAcentos(SessaoAberta.getEmpresaSistema().getFantasia()).concat("_").concat(Funcoes.getDataHoraSeparadoPcSemMascara()).concat("_exportacao.xml");
        File fileTXT = new File(caminhoArquivo + File.separator + nomeArquivo);
        fileTXT.delete();
        EstruturaExportacao tabelas = new EstruturaExportacao();

        if (podeProduto) {
            tabelas.setCategoriaLista(new CategoriaSubDAO().getListaCategoria());
            tabelas.setSubcategoriaLista(new CategoriaSubDAO().getListaSubCategoria());
            tabelas.setFabricanteLista(new FabricanteDao().getListaFabricante());
            tabelas.setUnidadeLista(new UnidadeDao().getLista());
            tabelas.setFornecedorLista(new FornecedorDAO().getLista());
            tabelas.setNcmLista(new NcmDao().getLista());
            tabelas.setCestLista(new CestDao().getLista());
            tabelas.setCfopLista(new CfopDao().getListaCfop());
            tabelas.setCstLista(new CstDao().getListaCst());
            tabelas.setGrupoTributacaoLista(new GrupoTributacaoDao().getLista());
            tabelas.setProdutoLista(new ProdutoDao().getListaProduto());
        }

        if (podeEstoque) {
            tabelas.setLocalEstoqueLista(new LocalEstoqueDao().getListaLocalEstoqueAtivo(SessaoAberta.getEmpresaSistema().getId()));
            tabelas.setEstoqueSaldoLista(new EstoqueDao().getListaEstoqueSaldoExportar(SessaoAberta.getEmpresaSistema().getId()));
        }

        if (podeCliente) {
            tabelas.setClienteLista(new ClienteDao().getListaCliente());
        }

        if (podeFinanceiro) {
            tabelas.setReceberLista(new ReceberDao().getListaReceber());
            tabelas.setPagarLista(new PagarDao().getListaPagar());
        }

        JAXBContext context = JAXBContext.newInstance(EstruturaExportacao.class);
        Marshaller m = context.createMarshaller();
        m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
        m.setProperty(Marshaller.JAXB_ENCODING, "ISO-8859-1");
        m.marshal(tabelas, fileTXT);
    }

    private void exportarLcWeb(String caminhoArquivo, boolean podeProduto) throws Exception {
        String nomeBase = Funcoes.removerAcentos(SessaoAberta.getEmpresaSistema().getFantasia()).concat("_").concat(Funcoes.getDataHoraSeparadoPcSemMascara());
        String pastaTemp = caminhoArquivo + File.separator + "temp_" + nomeBase;
        new File(pastaTemp).mkdirs();

        try {
            JAXBContext context = JAXBContext.newInstance(EstruturaExportacaoWeb.class);
            Marshaller m = context.createMarshaller();
            m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            m.setProperty(Marshaller.JAXB_ENCODING, "ISO-8859-1");

            EstruturaExportacaoWeb tabelas = new EstruturaExportacaoWeb();
            tabelas.setEmpresaLista(new EmpresaDao().getListaEmpresa());
            m.marshal(tabelas, new File(pastaTemp + File.separator + "empresa_001.xml"));

            JAXBContext contextConfig = JAXBContext.newInstance(EstruturaConfig.class);
            Marshaller mConfig = contextConfig.createMarshaller();
            mConfig.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            mConfig.setProperty(Marshaller.JAXB_ENCODING, "ISO-8859-1");
            EstruturaConfig config = new EstruturaConfig();
            config.setTimezone(ZoneId.systemDefault().toString());
            mConfig.marshal(config, new File(pastaTemp + File.separator + "config_001.xml"));

            tabelas = new EstruturaExportacaoWeb();
            tabelas.setPagamentoLista(new PagamentoDao().getListaPagamento());
            m.marshal(tabelas, new File(pastaTemp + File.separator + "pagamento_001.xml"));

            tabelas = new EstruturaExportacaoWeb();
            tabelas.setLocalEstoqueLista(new LocalEstoqueDao().getListaLocalEstoqueAtivo(SessaoAberta.getEmpresaSistema().getId()));
            m.marshal(tabelas, new File(pastaTemp + File.separator + "localestoque_001.xml"));

            if (podeProduto) {
                tabelas = new EstruturaExportacaoWeb();
                tabelas.setCategoriaLista(new CategoriaSubDAO().getListaCategoria());
                m.marshal(tabelas, new File(pastaTemp + File.separator + "categorias_001.xml"));

                tabelas = new EstruturaExportacaoWeb();
                tabelas.setSubcategoriaLista(new CategoriaSubDAO().getListaSubCategoria());
                m.marshal(tabelas, new File(pastaTemp + File.separator + "subcategorias_001.xml"));

                tabelas = new EstruturaExportacaoWeb();
                tabelas.setFabricanteLista(new FabricanteDao().getListaFabricante());
                m.marshal(tabelas, new File(pastaTemp + File.separator + "fabricantes_001.xml"));

                tabelas = new EstruturaExportacaoWeb();
                tabelas.setUnidadeLista(new UnidadeDao().getLista());
                m.marshal(tabelas, new File(pastaTemp + File.separator + "unidades_001.xml"));

                tabelas = new EstruturaExportacaoWeb();
                tabelas.setFornecedorLista(new FornecedorDAO().getLista());
                m.marshal(tabelas, new File(pastaTemp + File.separator + "fornecedores_001.xml"));

                List<GrupoTributacao> gruposTributacao = new GrupoTributacaoDao().getLista();
                exportarListaEmLotes(gruposTributacao, "grupotributacao", LOTE_GRUPO_TRIBUTACAO, pastaTemp, m);

                List<Produto> produtos = new ProdutoDao().getListaProduto();
                for (Produto p : produtos) {
                    p.setNome(Funcoes.removerAcentos(p.getNome()));
                    if (p.getPode_balanca() != null && p.getPode_balanca().equals("S")) {
                        p.setCodigo(Funcoes.removeZeroEsquerda(p.getCodigo()));
                    }
                }
                exportarListaEmLotes(produtos, "produtos", LOTE_PRODUTOS, pastaTemp, m);
            }

            List<EstoqueSaldo> estoques = new EstoqueDao().getListaEstoqueSaldoExportar(SessaoAberta.getEmpresaSistema().getId());
            exportarListaEmLotes(estoques, "estoque", LOTE_ESTOQUE, pastaTemp, m);

            List<Receber> receber = new ReceberDao().getListaReceber();
            exportarListaEmLotes(receber, "receber", LOTE_RECEBER, pastaTemp, m);

            List<Pagar> pagar = new PagarDao().getListaPagar();
            exportarListaEmLotes(pagar, "pagar", LOTE_PAGAR, pastaTemp, m);

            List<Cliente> clientes = new ClienteDao().getListaCliente();
            exportarListaEmLotes(clientes, "cliente", LOTE_CLIENTE, pastaTemp, m);

            String nomeZip = caminhoArquivo + File.separator + nomeBase + "_lcweb.zip";
            Funcoes.compactarPastaSemSubpasta(pastaTemp, nomeZip);
        } finally {
            File tempDir = new File(pastaTemp);
            if (tempDir.exists()) {
                File[] arquivos = tempDir.listFiles();
                if (arquivos != null) {
                    for (File f : arquivos) {
                        f.delete();
                    }
                }
                tempDir.delete();
            }
        }
    }

    private void exportarListaEmLotes(List<?> lista, String nomeBase, int tamanhoLote, String pastaTemp, Marshaller m) throws Exception {
        if (lista == null || lista.isEmpty()) {
            return;
        }

        int totalRegistros = lista.size();
        int numeroLote = 1;

        for (int i = 0; i < totalRegistros; i += tamanhoLote) {
            int fim = Math.min(i + tamanhoLote, totalRegistros);
            List<?> sublista = lista.subList(i, fim);

            String nomeArquivo = String.format("%s_%03d.xml", nomeBase, numeroLote);
            String caminhoCompleto = pastaTemp + File.separator + nomeArquivo;

            EstruturaExportacaoWeb parcial = new EstruturaExportacaoWeb();

            if (nomeBase.startsWith("produtos")) {
                parcial.setProdutoLista((List<Produto>) sublista);
            } else if (nomeBase.startsWith("estoque")) {
                parcial.setEstoqueSaldoLista((List<EstoqueSaldo>) sublista);
            } else if (nomeBase.startsWith("receber")) {
                parcial.setReceberLista((List<Receber>) sublista);
            } else if (nomeBase.startsWith("pagar")) {
                parcial.setPagarLista((List<Pagar>) sublista);
            } else if (nomeBase.startsWith("grupotributacao")) {
                parcial.setGrupoTributacaoLista((List<GrupoTributacao>) sublista);
            } else if (nomeBase.startsWith("cliente")) {
                parcial.setClienteLista((List<Cliente>) sublista);
            }

            m.marshal(parcial, new File(caminhoCompleto));
            numeroLote++;
        }
    }

}
