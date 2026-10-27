package br.com.lcsistemas.syspdv.bst.step;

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
 * {@code bst.mercadorias} ⋈ {@code bst.mercadorias2} → {@code lc_sistemas.produto}.
 *
 * <p>O cadastro do BST é partido em duas tabelas ligadas por {@code codun}: a primeira tem
 * nome, preço, estoque, NCM, CEST e o CST; a segunda tem unidade, estoque mínimo, alíquota de
 * ICMS, grupo e peso. Na base de referência as duas casam 1.159 de 1.159, sem órfã.
 *
 * <p><b>mercadorias3 e mercadorias4.</b> O script do setor também lê essas duas, mas elas não
 * existem em toda base — nesta, nenhuma das duas está presente. O que o script buscava lá já
 * mora em outro lugar aqui: {@code peso} na {@code mercadorias2}, {@code setor} e
 * {@code cofins} na própria {@code mercadorias}. Só o {@code promocao} e o {@code fabr} ficam
 * sem fonte, e o produto nasce sem preço de promoção e com o fabricante padrão.
 *
 * <p><b>Balança.</b> {@code codun} de 7 posições é etiqueta de produto pesado: o primeiro
 * dígito é o prefixo da balança e os seis seguintes são o código. São 33 nesta base. Nesses o
 * código de barras fica vazio, porque a etiqueta é gerada na hora da pesagem.
 *
 * <p><b>Tributação.</b> O script escreve só o caminho do Simples. Aqui o regime escolhido no
 * portal é que manda: SIMPLES resolve o CSOSN na tabela B, NORMAL converte para o CST
 * equivalente e resolve na tabela A (contrato, seção de tributação).
 */
public class BstProdutoStep extends StepBase {

    /** CFOP de venda tributada normal (id na tabela do LC). */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária (id na tabela do LC). */
    private static final int CFOP_ST = 355;

    /** Preço acima disso é lixo da origem, não preço — o script zera. */
    private static final double PRECO_ABSURDO = 1000000.0;

    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO   = "00";

    /** Fabricante padrão do LC: a origem desta base não tem de onde tirar marca. */
    private static final int FABRICANTE_PADRAO = 1;

    /**
     * O produto nasce declarado como mercadoria.
     *
     * <p>As tabelas de movimentação de estoque ({@code ajusteestoque}, {@code estoque},
     * {@code estoquesaldo}) só recebem o que tem {@code tipo_produto = 'PRODUTO'}. O ajuste
     * geral preenche isso quando vem nulo, mas declarar na origem é mais barato que depender
     * dele.
     */
    private static final String TIPO_MERCADORIA = "PRODUTO";

    static final String MARCA = "MIGRADO DO SISTEMA BST SYSTEM";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaUnidade      = mapa(ctx, "mapaUnidadeBst");
        Map<String, Integer> mapaCategoria    = mapa(ctx, "mapaCategoriaBst");
        Map<String, Integer> mapaSubcategoria = mapa(ctx, "mapaSubcategoriaBst");
        Map<String, Integer> mapaNcm          = mapa(ctx, "mapaNcmBst");
        Map<String, Integer> mapaCest         = mapa(ctx, "mapaCestBst");

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = BstUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[" + getNome() + "] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        int ins = 0, ign = 0, err = 0, balanca = 0, semBarras = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(tipo_produto, observacoes, codigo, codigo_barras, nome, "
              + "descricao, referencia, pode_balanca, pode_fracionado, datahora_cadastro, "
              + "datahora_alteracao, preco_venda, preco_custo, preco_compra, preco_venda2, "
              + "qtd_minimapv2, preco_promocao, estoque, estoque_minimo, peso_bruto, "
              + "trib_genero, trib_pissaida, trib_cofinssaida, trib_pisaliqsaida, "
              + "trib_cofinsaliqsaida, trib_icmsaliqsaida, id_cst, id_cfop, id_ncm, id_cest, "
              + "id_unidade, id_categoria, id_subcategoria, id_fabricante, ativo, id_empresa) "
              + "VALUES ('" + TIPO_MERCADORIA + "',?,?,?,?,?,?,?,?,NOW(),NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
              + FABRICANTE_PADRAO + ",1," + ID_EMPRESA + ")");

            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT m.codun, m.codigo, m.cod, m.nomeun, m.nomecj, m.vendaun, m.custoun, "
              + "m.compra, m.vendacj, m.qtdporcj, m.estoqueun, m.ncm, m.cest, m.ST, m.pis, "
              + "m.cofins, m.pPis, m.pCofins, m.setor, "
              + "m2.tipoun, m2.quantmin, m2.icmsvenda, m2.grupo, m2.peso "
              + "FROM " + BstUtil.ORIGEM + ".mercadorias m "
              + "LEFT JOIN " + BstUtil.ORIGEM + ".mercadorias2 m2 ON m2.codun = m.codun "
              + "ORDER BY m.codun");

            while (rs.next()) {
                // Regra do script: where length(nomeun) >= 1. Mais a sobra: esta base tem um
                // registro cujo nome e' so' ":" (codun '0') — placeholder da origem, nao produto.
                String nome = BstUtil.upper(rs, "nomeun");
                if (!BstUtil.temNome(nome)) { ign++; continue; }

                String codun = BstUtil.txt(rs, "codun");
                boolean naBalanca = BstUtil.ehDaBalanca(codun);
                if (naBalanca) balanca++;

                String codigo = naBalanca
                        ? BstUtil.codigoDaBalanca(codun)
                        : BstUtil.txt(rs, "codigo");
                // Na balanca a etiqueta nasce na pesagem: nao ha GTIN fixo para gravar.
                String barras = naBalanca ? "" : BstUtil.normBarras(codun);
                if (barras.isEmpty() && !naBalanca) semBarras++;

                // Referencia so' quando diz algo que o codigo ja' nao diz.
                String cod = BstUtil.txt(rs, "cod");
                String referencia = cod.equals(codigo) ? "" : cod;

                String ncm  = BstUtil.normNcm(BstUtil.txt(rs, "ncm"));
                String cest = BstUtil.normCest(BstUtil.txt(rs, "cest"));

                String csosn = BstUtil.csosnDoScript(BstUtil.txt(rs, "ST"),
                                                     simples ? csts : csosnsDeReferencia());
                String codigoTributario = simples ? csosn : BstUtil.cstNormalDoCsosn(csosn);
                Integer idCst = csts.get(codigoTributario);
                if (idCst == null) idCst = cstPadrao;

                String pis    = BstUtil.cstPisCofins(BstUtil.txt(rs, "pis"));
                String cofins = BstUtil.cstPisCofins(BstUtil.txt(rs, "cofins"));
                if (cofins.isEmpty()) cofins = pis;   // regra do script

                String unidade = BstUtil.txt(rs, "tipoun").toUpperCase();
                if (unidade.isEmpty()) unidade = BstUnidadeStep.PADRAO;

                double qtdPorCaixa = rs.getDouble("qtdporcj");
                double preco = rs.getDouble("vendaun");

                try {
                    pst.setString(1, MARCA);
                    pst.setString(2, fit(codigo, 50));
                    pst.setString(3, fit(barras, 15));
                    pst.setString(4, fit(nome, 250));
                    pst.setString(5, fit(BstUtil.upper(rs, "nomecj"), 250));
                    pst.setString(6, fit(referencia, 50));
                    pst.setString(7, naBalanca ? "S" : "N");
                    pst.setString(8, naBalanca ? "S" : "N");
                    pst.setDouble(9,  preco > PRECO_ABSURDO ? 0.0 : preco);
                    pst.setDouble(10, rs.getDouble("custoun"));
                    pst.setDouble(11, rs.getDouble("compra"));
                    pst.setDouble(12, rs.getDouble("vendacj"));
                    // qtdporcj = 1 nao e' quantidade minima de atacado, e' "nao tem caixa".
                    pst.setDouble(13, qtdPorCaixa == 1.0 ? 0.0 : qtdPorCaixa);
                    pst.setDouble(14, 0.0);
                    pst.setDouble(15, rs.getDouble("estoqueun"));
                    pst.setDouble(16, rs.getDouble("quantmin"));
                    pst.setDouble(17, rs.getDouble("peso"));
                    pst.setString(18, ncm.isEmpty() ? "" : ncm.substring(0, 2));
                    pst.setString(19, pis);
                    pst.setString(20, cofins);
                    pst.setDouble(21, rs.getDouble("pPis"));
                    pst.setDouble(22, rs.getDouble("pCofins"));
                    pst.setDouble(23, rs.getDouble("icmsvenda"));
                    setIdOuNulo(pst, 24, idCst);
                    pst.setInt(25, BstUtil.ehSubstituicao(codigoTributario) ? CFOP_ST : CFOP_PADRAO);
                    // Sem NCM/CEST o produto fica SEM, e nao apontando para a linha 1 do LC,
                    // que e' placeholder: o script do setor usa INNER JOIN justamente por isso.
                    setIdOuNulo(pst, 26, ncm.isEmpty()  ? null : mapaNcm.get(ncm));
                    setIdOuNulo(pst, 27, cest.isEmpty() ? null : mapaCest.get(cest));
                    setIdOuNulo(pst, 28, mapaUnidade.get(unidade));
                    setIdOuNulo(pst, 29, mapaCategoria.get(BstUtil.chave(BstUtil.txt(rs, "grupo"))));
                    setIdOuNulo(pst, 30, mapaSubcategoria.get(BstUtil.chave(BstUtil.txt(rs, "setor"))));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] codun=" + codun + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codun=" + codun + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] " + balanca + " produto(s) de balanca, "
               + semBarras + " sem codigo de barras aproveitavel.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Os CSOSN que o de-para precisa conhecer quando o regime é NORMAL.
     *
     * <p>No Normal a tabela carregada do LC é a A (CST), então ela não serve para dizer se um
     * CSOSN da origem existe. Esta lista é a da tabela B do LC, usada só para essa pergunta.
     */
    private static Map<String, Integer> csosnsDeReferencia() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        String[] codigos = { "101", "102", "103", "201", "202", "203", "300", "400", "500", "900" };
        for (int i = 0; i < codigos.length; i++) m.put(codigos[i], Integer.valueOf(1));
        return m;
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
