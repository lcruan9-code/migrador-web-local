package br.com.lcsistemas.syspdv.totalcontrol.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * TOTAL CONTROL ({@code PRODUTOS}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>É o único cadastro com dado de verdade na base de referência: 5.258 produtos, 5.239 deles
 * com EAN. Unidade, grupo e fabricante são texto <b>dentro</b> do produto — quem os transforma
 * em cadastro é o {@link TcCadastroStep}.
 *
 * <p><b>O estoque vem todo negativo.</b> Na base de referência são 5.156 produtos com saldo
 * abaixo de zero e <b>nenhum</b> positivo: é loja que vende sem nunca ter feito inventário.
 * O saldo é migrado como está e o {@code AjusteGeralStep} zera o negativo no fim — o LC não
 * trabalha com estoque negativo. Na prática o cliente começa com tudo zerado.
 *
 * <p><b>A situação tributária vem com a descrição colada</b>: {@code "41 - Não tributada"}.
 * Vale o número da frente (ver {@link TcUtil#cstDaTributacao}), e ele só é usado quando existe
 * na tabela do regime escolhido no portal — na base de referência os códigos são 41, 40, 51 e
 * 10, todos da tabela A (NORMAL); num cliente do SIMPLES nenhum deles existe e todos caem no
 * padrão do regime, como manda a regra da casa.
 */
public class TcProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade    = mapa(ctx, TcUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria  = mapa(ctx, TcUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaFabricante = mapa(ctx, TcUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaNcm        = mapa(ctx, TcUtil.MAPA_NCM);
        Map<String, Integer> mapaCest       = mapa(ctx, TcUtil.MAPA_CEST);
        Map<String, Integer> mapaFornecedor = mapa(ctx, TcUtil.MAPA_FORNECEDOR);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = TcUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[TcProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        int ins = 0, ign = 0, err = 0, negativos = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "preco_custo, preco_compra, custo_medio, preco_venda, estoque, estoque_minimo, "
                + "comissao, peso_bruto, peso_liquido, pode_balanca, pode_fracionado, "
                + "trib_genero, id_unidade, id_ncm, id_cest, id_categoria, id_fabricante, "
                + "id_fornecedor, id_cst, id_cfop, ativo, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,0,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT CODPRODUTO, CODEAN, CODFABRICA, NOMEPRODUTO, UNIDADE, GRUPO, FABRICANTE, "
              + "QTDATUAL, QTDMINIMA, PESO, PRECOCUSTO, CUSTOMEDIO, PRECOVENDA, NCM, CEST, "
              + "TRIBUTACAO, BALANCA, DESATIVADO, CODFORNECEDOR FROM PRODUTOS");

            while (rs.next()) {
                String nome = TcUtil.upper(rs, "NOMEPRODUTO");
                if (nome.isEmpty()) { ign++; continue; }

                String ncm = TcUtil.normNcm(TcUtil.txt(rs, "NCM"));
                String cest = TcUtil.normCest(TcUtil.txt(rs, "CEST"));
                double estoque = TcUtil.num(rs, "QTDATUAL");
                if (estoque < 0) negativos++;

                Integer idCst = csts.get(TcUtil.cstDaTributacao(TcUtil.txt(rs, "TRIBUTACAO")));
                if (idCst == null) idCst = cstPadrao;
                boolean balanca = "S".equalsIgnoreCase(TcUtil.txt(rs, "BALANCA"));

                try {
                    pst.setString(1, fit(TcUtil.txt(rs, "CODPRODUTO"), 20));
                    pst.setString(2, fit(TcUtil.txt(rs, "CODEAN"), BARRAS_MAX));
                    pst.setString(3, fit(TcUtil.txt(rs, "CODFABRICA"), 20));
                    pst.setString(4, fit(nome, 120));
                    pst.setDouble(5, TcUtil.num(rs, "PRECOCUSTO"));
                    pst.setDouble(6, TcUtil.num(rs, "PRECOCUSTO"));
                    pst.setDouble(7, TcUtil.num(rs, "CUSTOMEDIO"));
                    pst.setDouble(8, TcUtil.num(rs, "PRECOVENDA"));
                    pst.setDouble(9, estoque);
                    pst.setDouble(10, TcUtil.num(rs, "QTDMINIMA"));
                    pst.setDouble(11, TcUtil.num(rs, "PESO"));
                    pst.setDouble(12, TcUtil.num(rs, "PESO"));
                    pst.setString(13, balanca ? "S" : "N");
                    pst.setString(14, balanca ? "S" : "N");
                    pst.setString(15, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    setIdOuNulo(pst, 16, mapaUnidade.get(chaveUnidade(TcUtil.txt(rs, "UNIDADE"))));
                    setIdOuNulo(pst, 17, mapaNcm.get(ncm));
                    setIdOuNulo(pst, 18, mapaCest.get(cest));
                    setIdOuNulo(pst, 19, mapaCategoria.get(TcUtil.upper(rs, "GRUPO")));
                    setIdOuNulo(pst, 20, mapaFabricante.get(TcUtil.upper(rs, "FABRICANTE")));
                    setIdOuNulo(pst, 21, mapaFornecedor.get(TcUtil.txt(rs, "CODFORNECEDOR")));
                    setIdOuNulo(pst, 22, idCst);
                    pst.setInt(23, cest.isEmpty() ? CFOP_PADRAO : CFOP_ST);
                    pst.setInt(24, TcUtil.ativo(TcUtil.txt(rs, "DESATIVADO")) ? 1 : 0);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TcProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (negativos > 0) {
            LOG.warning("[TcProdutoStep] " + negativos + " produto(s) com estoque NEGATIVO na"
                + " origem; o AjusteGeral zera o saldo abaixo de zero no fim da migracao.");
            guardarAmostraErro(ctx, negativos + " produto(s) com estoque negativo na origem"
                + " (zerados pelo AjusteGeral) — a loja nunca fez inventario");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A unidade entra no cadastro em maiúscula e sem ponto; aqui a chave tem que bater. */
    static String chaveUnidade(String bruto) {
        return (bruto == null ? "" : bruto).trim().toUpperCase().replace(".", "");
    }

    private static void setIdOuNulo(PreparedStatement pst, int pos, Integer id) throws SQLException {
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    private static boolean ehSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
