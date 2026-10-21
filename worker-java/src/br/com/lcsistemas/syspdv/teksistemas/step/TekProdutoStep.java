package br.com.lcsistemas.syspdv.teksistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TEK Sistemas ({@code PRODUTO}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>É uma farmácia: 13.872 produtos na base de referência, todos num cadastro só. A tabela
 * {@code ESTOQUE} existe e está <b>vazia</b> — o saldo mora no {@code PRODUTO.ESTOQUE}.
 * A {@code PRODUTOMULTILOJAS} também está vazia: loja única.
 *
 * <p><b>Cinco códigos de barras por produto.</b> O TEK guarda {@code CODIGOBARRAS} e mais
 * {@code CODIGOBARRAS2..5} na mesma linha, e são EANs <i>alternativos do mesmo item</i> (a
 * fração de venda é 1 em todos). O LC guarda um código de barras por produto e não tem tabela
 * de barras secundárias, então cada código vira uma linha — senão o PDV não acha o item pelo
 * segundo código. <b>O estoque fica só na primeira linha</b>; repetir multiplicaria o
 * inventário. Na base de referência são 175 linhas extras (vários dos códigos 2..5 repetem o
 * primeiro ou são {@code '0'}, e esses não geram linha).
 *
 * <p><b>Estoque.</b> 7.418 produtos têm saldo negativo — o {@code AjusteGeralStep} zera no fim,
 * como em todo sistema. Acima de cem mil unidades é lixo de inventário e o
 * {@link TekUtil#estoqueSaneado} zera aqui mesmo: 34 produtos, com uma sandália de 790.973
 * unidades no topo.
 *
 * <p><b>Tributação.</b> O {@code FRK_CSOSN} guarda CSOSN — 102 em 13.868 produtos e 500 em 4.
 * É loja do SIMPLES; num cliente do regime NORMAL o código passa pelo de-para de
 * {@link TekUtil#cstNormalDoCsosn}. O {@code ICMSSIGLA} é 'T' em todos e não é CST, é a sigla
 * interna do TEK — não serve para nada aqui.
 *
 * <p><b>O cadastro fiscal é quase vazio</b>: só 109 produtos têm NCM de verdade (6.468 gravam
 * {@code '00000000'}) e o CEST tem três valores distintos em 6.562 produtos.
 */
public class TekProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";
    private static final String CSOSN_ST = "500";
    private static final String CST_ST = "60";
    /** CST de PIS/COFINS que a origem usa como "sem tributação". */
    private static final String CST_PIS_SEM = "99";
    private static final String MARCA = "MIGRADO DO SISTEMA TEK SISTEMAS";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade     = mapa(ctx, TekUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria   = mapa(ctx, TekUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaSubcategoria = mapa(ctx, TekUtil.MAPA_SUBCATEGORIA);
        Map<String, Integer> mapaFabricante  = mapa(ctx, TekUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaNcm         = mapa(ctx, TekUtil.MAPA_NCM);
        Map<String, Integer> mapaCest        = mapa(ctx, TekUtil.MAPA_CEST);
        Map<String, Integer> mapaFornecedor  = mapa(ctx, TekUtil.MAPA_FORNECEDOR);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = TekUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[TekProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        int ins = 0, ign = 0, err = 0, negativos = 0, absurdos = 0, extras = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(observacoes, codigo, nome, referencia, "
                + "codigo_barras, trib_genero, pode_balanca, pode_lerpeso, datahora_cadastro, "
                + "datahora_alteracao, preco_custo, preco_compra, preco_venda, custo_medio, "
                + "estoque, estoque_minimo, estoque_max, trib_icmsaliqsaida, trib_pissaida, "
                + "trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, trib_ipisaida, "
                + "id_fornecedor, id_fabricante, id_categoria, id_subcategoria, id_unidade, "
                + "id_ncm, id_cest, id_cst, id_cfop, ativo, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ")");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRK, CODIGO, DESCRICAO, REFERENCIA, APRESENTACAO, "
              + "CODIGOBARRAS, CODIGOBARRAS2, CODIGOBARRAS3, CODIGOBARRAS4, CODIGOBARRAS5, "
              + "CODIGOBALANCA, DATACADASTRO, PRECOCUSTO, PRECOCOMPRA, PRECOVENDA, CUSTOMEDIO, "
              + "ESTOQUE, ESTOQUEMINIMO, ESTOQUEMAXIMO, ICMS, FRK_CSOSN, STPIS, PIS, STCOFINS, "
              + "COFINS, STIPI, FRK_NCM, FRK_CEST, FRK_CLASSE, FRK_SUBCLASSE, FRK_FABRICANTE, "
              + "FRK_FORNECEDORCOMPRA, BLOQUEIO FROM PRODUTO ORDER BY CODIGO");

            while (rs.next()) {
                String nome = TekUtil.upper(rs, "DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }

                String ncm = TekUtil.normNcm(TekUtil.txt(rs, "FRK_NCM"));
                String cest = TekUtil.normCest(TekUtil.txt(rs, "FRK_CEST"));

                String csosn = TekUtil.txt(rs, "FRK_CSOSN");
                String codigoTributario = simples ? csosn : TekUtil.cstNormalDoCsosn(csosn);
                Integer idCst = csts.get(codigoTributario);
                if (idCst == null) idCst = cstPadrao;
                boolean comSt = simples ? CSOSN_ST.equals(codigoTributario)
                                        : CST_ST.equals(codigoTributario);

                double estoqueBruto = TekUtil.num(rs, "ESTOQUE");
                if (estoqueBruto < 0) negativos++;
                if (estoqueBruto > TekUtil.ESTOQUE_MAX) absurdos++;
                double estoque = TekUtil.estoqueSaneado(estoqueBruto);

                boolean balanca = !TekUtil.txt(rs, "CODIGOBALANCA").isEmpty();
                List<String> barras = barrasDoProduto(rs);
                if (barras.size() > 1) extras += barras.size() - 1;

                for (int i = 0; i < barras.size(); i++) {
                    // O estoque fica SO' na primeira linha: repetir multiplicaria o inventario.
                    double estoqueDaLinha = (i == 0) ? estoque : 0;
                    try {
                        pst.setString(1, MARCA);
                        pst.setString(2, fit(TekUtil.txt(rs, "CODIGO"), 50));
                        pst.setString(3, fit(nome, 250));
                        pst.setString(4, fit(TekUtil.upper(rs, "REFERENCIA"), 50));
                        pst.setString(5, fit(barras.get(i), BARRAS_MAX));
                        pst.setString(6, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                        pst.setString(7, balanca ? "S" : "N");
                        pst.setString(8, "N");
                        pst.setString(9, TekUtil.data(rs, "DATACADASTRO"));
                        pst.setDouble(10, TekUtil.num(rs, "PRECOCUSTO"));
                        pst.setDouble(11, TekUtil.num(rs, "PRECOCOMPRA"));
                        pst.setDouble(12, TekUtil.num(rs, "PRECOVENDA"));
                        pst.setDouble(13, TekUtil.num(rs, "CUSTOMEDIO"));
                        pst.setDouble(14, estoqueDaLinha);
                        pst.setDouble(15, TekUtil.num(rs, "ESTOQUEMINIMO"));
                        pst.setDouble(16, TekUtil.num(rs, "ESTOQUEMAXIMO"));
                        pst.setDouble(17, TekUtil.num(rs, "ICMS"));
                        pst.setString(18, normCstPisCofins(TekUtil.txt(rs, "STPIS")));
                        pst.setDouble(19, TekUtil.num(rs, "PIS"));
                        pst.setString(20, normCstPisCofins(TekUtil.txt(rs, "STCOFINS")));
                        pst.setDouble(21, TekUtil.num(rs, "COFINS"));
                        pst.setString(22, normCstPisCofins(TekUtil.txt(rs, "STIPI")));
                        setIdOuNulo(pst, 23, mapaFornecedor.get(TekUtil.txt(rs, "FRK_FORNECEDORCOMPRA")));
                        setIdOuNulo(pst, 24, mapaFabricante.get(TekUtil.txt(rs, "FRK_FABRICANTE")));
                        setIdOuNulo(pst, 25, mapaCategoria.get(TekUtil.txt(rs, "FRK_CLASSE")));
                        setIdOuNulo(pst, 26, mapaSubcategoria.get(TekUtil.txt(rs, "FRK_SUBCLASSE")));
                        setIdOuNulo(pst, 27, mapaUnidade.get(chaveUnidade(TekUtil.txt(rs, "APRESENTACAO"))));
                        setIdOuNulo(pst, 28, mapaNcm.get(ncm));
                        setIdOuNulo(pst, 29, mapaCest.get(cest));
                        setIdOuNulo(pst, 30, idCst);
                        pst.setInt(31, comSt ? CFOP_ST : CFOP_PADRAO);
                        pst.setInt(32, TekUtil.ativo(TekUtil.txt(rs, "BLOQUEIO")) ? 1 : 0);
                        pst.executeUpdate();
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[TekProdutoStep] " + nome + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                        err++;
                    }
                    if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (extras > 0) {
            LOG.info("[TekProdutoStep] " + extras + " linha(s) a mais de codigo de barras"
                   + " alternativo (o mesmo item, com estoque so' na primeira).");
        }
        if (absurdos > 0) {
            LOG.warning("[TekProdutoStep] " + absurdos + " produto(s) com estoque acima de "
                + (long) TekUtil.ESTOQUE_MAX + " unidades — zerados aqui (lixo de inventario).");
            guardarAmostraErro(ctx, absurdos + " produto(s) com estoque acima de "
                + (long) TekUtil.ESTOQUE_MAX + " unidades, zerados");
        }
        if (negativos > 0) {
            LOG.warning("[TekProdutoStep] " + negativos + " produto(s) com estoque NEGATIVO na"
                + " origem; o AjusteGeral zera o saldo abaixo de zero no fim da migracao.");
            guardarAmostraErro(ctx, negativos + " produto(s) com estoque negativo na origem"
                + " (zerados pelo AjusteGeral)");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** As cinco colunas de código de barras do produto, lidas da linha. */
    static List<String> barrasDoProduto(ResultSet rs) {
        return barrasDistintas(
            TekUtil.txt(rs, "CODIGOBARRAS"),  TekUtil.txt(rs, "CODIGOBARRAS2"),
            TekUtil.txt(rs, "CODIGOBARRAS3"), TekUtil.txt(rs, "CODIGOBARRAS4"),
            TekUtil.txt(rs, "CODIGOBARRAS5"));
    }

    /**
     * Os códigos de barras do produto, sem repetido e sem lixo, na ordem do cadastro.
     *
     * <p>Devolve sempre pelo menos um item: a lista vazia viraria produto nenhum, e o produto
     * sem barras tem que existir no LC do mesmo jeito — com a coluna em branco.
     */
    static List<String> barrasDistintas(String... colunas) {
        List<String> fora = new ArrayList<String>();
        for (String bruto : colunas) {
            String b = TekUtil.normBarras(bruto);
            if (!b.isEmpty() && !fora.contains(b)) fora.add(b);
        }
        if (fora.isEmpty()) fora.add("");
        return fora;
    }

    /** A unidade entra no cadastro em maiúscula e sem ponto; aqui a chave tem que bater. */
    static String chaveUnidade(String bruto) {
        return (bruto == null ? "" : bruto).trim().toUpperCase().replace(".", "");
    }

    /**
     * CST de PIS, COFINS e IPI.
     *
     * <p>A base de referência tem {@code 99} nos 13.872, que é justamente "sem tributação" —
     * mas o campo é livre e aceita zero, que não é o CST 00 e sim o vazio do sistema.
     */
    static String normCstPisCofins(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.isEmpty()) return CST_PIS_SEM;
        if (Integer.parseInt(s.length() > 3 ? s.substring(0, 3) : s) == 0) return CST_PIS_SEM;
        return s.length() > 2 ? s.substring(s.length() - 2) : s;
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
