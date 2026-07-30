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
import Pagar.PagarDao;
import Produto.Produto;
import Produto.ProdutoDao;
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

            for (GrupoTributacao grupoTributacao : tabelasXml.getGrupoTributacaoLista()) {

                if (grupoTributacao.getIcms_pode_desonerado() == null) {
                    grupoTributacao.setIcms_pode_desonerado("NAO");
                }
                if (grupoTributacao.getIcms_motivo_desonerado() == null) {
                    grupoTributacao.setIcms_motivo_desonerado("");
                }
                if (grupoTributacao.getIcms_indic_deduz_desonerado() == null) {
                    grupoTributacao.setIcms_indic_deduz_desonerado("");
                }

                iEDao.inseriGrupoTributacao(grupoTributacao);
            }
        }
    }

    private void atualizaProduto() throws Exception {
        if (tabelasXml.getProdutoLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from produto;");
            stmt.executeUpdate();
            stmt.close();

            for (Produto produto : tabelasXml.getProdutoLista()) {

                if (produto.getTrib_unidadetributavel() == null) {
                    produto.setTrib_unidadetributavel("");
                }

                if (produto.getPode_saneamento_fiscal() == null) {
                    produto.setPode_saneamento_fiscal("SIM");
                }

                iEDao.inseriProduto(produto);
            }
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

            for (EstoqueSaldo estoqueSaldo : tabelasXml.getEstoqueSaldoLista()) {
                iEDao.inseriEstoque(estoqueSaldo);
            }
        }
    }

    private void atualizaCliente() throws Exception {
        if (tabelasXml.getClienteLista().size() > 0) {
            PreparedStatement stmt;
            stmt = getConnection().prepareStatement("delete from cliente;");
            stmt.executeUpdate();
            stmt.close();

            for (Cliente cliente : tabelasXml.getClienteLista()) {
                cliente.setId_vendedor(0);
                if (cliente.getTabela_preco() == null || cliente.getTabela_preco().isEmpty()) {
                    cliente.setTabela_preco("NORMAL");
                }
                iEDao.inseriCliente(cliente);
            }
        }
    }

    //gera arquivo
    public void exportar(String caminhoArquivo, boolean podeProduto, boolean podeEstoque, boolean podeCliente, boolean podeLcWeb, boolean podeFinanceiro) throws Exception {
        
        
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

        if (podeEstoque && !podeLcWeb) {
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

        if (podeLcWeb) {
            tabelas.setTimezone(ZoneId.systemDefault().toString());
            tabelas.setEmpresaLista(new EmpresaDao().getListaEmpresa());
            tabelas.setPagamentoLista(new PagamentoDao().getListaPagamento());
            tabelas.setLocalEstoqueLista(new LocalEstoqueDao().getListaLocalEstoque());
            tabelas.setEstoqueSaldoLista(new EstoqueDao().getListaEstoqueSaldo());
            
            if (!tabelas.getProdutoLista().isEmpty()) {
                for (Produto p : tabelas.getProdutoLista()) {
                    p.setNome(Funcoes.removerAcentos(p.getNome()));
                    if (p.getPode_balanca().equals("S")) {
                        p.setCodigo(Funcoes.removeZeroEsquerda(p.getCodigo()));
                    }
                }
            }
        }

        JAXBContext context = JAXBContext.newInstance(EstruturaExportacao.class);
        Marshaller m = context.createMarshaller();
        m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
        m.setProperty(Marshaller.JAXB_ENCODING, "ISO-8859-1");
        m.marshal(tabelas, fileTXT);

        if (podeLcWeb) {
            Thread.sleep(1000);
            Funcoes.compactarParaZip(fileTXT.getPath(), fileTXT.getPath());
            fileTXT.delete();
        }

    }

}
