package br.com.lcsistemas.syspdv.alterdata.step;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ALTERDATA SHOP ({@code produto} + {@code detalhe} + {@code codigos} + {@code estoque})
 * &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>O cadastro é partido em dois níveis.</b> A {@code produto} guarda o que é do item
 * (nome, NCM, CEST, grupo, unidade) e a {@code detalhe} guarda o que é da variação — preço,
 * custo, estoque, tributação, família e localização. É na {@code detalhe} que a grade mora:
 * um produto de grade tem uma linha de detalhe por combinação. Na base de referência não há
 * grade (933 produtos, 933 detalhes), mas o step percorre o detalhe justamente para que a
 * grade de outro cliente já entre certa.
 *
 * <p><b>Um produto do LC por código de barras</b>, regra da casa: os códigos ficam na
 * {@code codigos}, por tipo ({@code EAN13}, {@code EAN8}, {@code EAN12}), e 6 detalhes da base
 * de referência têm dois EANs. O saldo de estoque fica <b>só na primeira linha</b> para não
 * multiplicar o estoque, e o detalhe sem nenhum EAN entra uma vez, sem barras.
 *
 * <p><b>O estoque não está no cadastro.</b> A {@code detalhe.qtestoque} vem zerada nas 933
 * linhas; o saldo de verdade é o último fechamento diário da {@code estoque} — é o mesmo que o
 * script do setor faz com o contador sobre a {@code estoque}. Na base de referência esse saldo
 * é <b>negativo nos 757 itens que têm movimento</b> e positivo em nenhum: é loja que vende sem
 * nunca ter dado entrada. O {@code AjusteGeralStep} zera o negativo no fim, então na prática o
 * cliente começa com tudo zerado.
 *
 * <p><b>O preço às vezes está na tabela de preços.</b> Quando {@code detalhe.vlprecovenda} é 0
 * mas existe {@code precos.vlpreco}, vale o da {@code precos} — 4 dos 6 produtos sem preço da
 * base de referência se resolvem assim.
 *
 * <p><b>A situação tributária é CSOSN</b> ({@code detalhe.cdsituacaooperacao}: 102 em 918
 * produtos, mais 101, 400 e 900). Num cliente do SIMPLES ela vale direto; num cliente do
 * regime NORMAL passa pelo de-para de {@link AdUtil#cstNormalDoCsosn}, como no script.
 */
public class AdProdutoStep extends StepBase {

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

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade      = mapa(ctx, AdUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria    = mapa(ctx, AdUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaSubcategoria = mapa(ctx, AdUtil.MAPA_SUBCATEGORIA);
        Map<String, Integer> mapaNcm          = mapa(ctx, AdUtil.MAPA_NCM);
        Map<String, Integer> mapaCest         = mapa(ctx, AdUtil.MAPA_CEST);
        Map<String, Integer> mapaFornecedor   = mapa(ctx, AdUtil.MAPA_FORNECEDOR);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = AdUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[AdProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        Map<String, List<String>> barras = barrasPorDetalhe(pg);
        Map<String, Double> estoques = estoquePorDetalhe(pg);
        Map<String, Double> precos = precoAvulsoPorDetalhe(pg);
        LOG.info("[AdProdutoStep] " + barras.size() + " detalhe(s) com EAN, "
               + estoques.size() + " com saldo na estoque, " + precos.size() + " com preco avulso.");

        int ins = 0, ign = 0, err = 0, negativos = 0, extrasPorBarras = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "preco_custo, preco_compra, preco_venda, estoque, estoque_minimo, estoque_max, "
                + "comissao, pode_balanca, pode_fracionado, local, observacoes, "
                + "datahora_cadastro, datahora_alteracao, trib_genero, trib_icmsaliqsaida, "
                + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
                + "trib_icmsfcpaliq, origem_produto, id_unidade, id_ncm, id_cest, id_categoria, "
                + "id_subcategoria, id_fornecedor, id_cst, id_cfop, ativo, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,0,?,?,?,?,?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ")");

            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.idproduto, p.cdchamada, p.nmproduto, p.stativo, p.idgrupo, p.idunidade, "
              + "p.cdipi, p.cest, p.idfornecprincipal, "
              + "d.iddetalhe, d.dsdetalhe, d.cdprincipal, d.idfamilia, d.vlprecocusto, "
              + "d.vlprecovenda, d.vlpericms, d.qtminima, d.qtmaxima, d.stpesado, d.stbalanca, "
              + "d.dslocalizacao, d.dtcadastro, d.vlperpis, d.vlpercofins, d.cdsittribpis, "
              + "d.cdsittribcofins, d.cdsituacaooperacao, d.origemmercadoria, d.alfcp, d.stinativo "
              + "FROM " + AdUtil.SCHEMA + ".produto p "
              + "INNER JOIN " + AdUtil.SCHEMA + ".detalhe d ON d.idproduto = p.idproduto "
              + "ORDER BY p.cdchamada, d.iddetalhe");

            while (rs.next()) {
                String nome = AdUtil.upper(rs, "nmproduto");
                if (nome.isEmpty()) nome = AdUtil.upper(rs, "dsdetalhe");
                if (nome.isEmpty()) { ign++; continue; }

                String iddetalhe = AdUtil.txt(rs, "iddetalhe");
                String ncm = AdUtil.normNcm(AdUtil.txt(rs, "cdipi"));
                String cest = AdUtil.normCest(AdUtil.txt(rs, "cest"));
                String csosn = AdUtil.txt(rs, "cdsituacaooperacao");
                Integer idCst = csts.get(simples ? csosn : AdUtil.cstNormalDoCsosn(csosn));
                if (idCst == null) idCst = cstPadrao;

                double venda = AdUtil.num(rs, "vlprecovenda");
                if (venda <= 0) {
                    Double avulso = precos.get(iddetalhe);
                    if (avulso != null) venda = avulso.doubleValue();
                }
                Double saldo = estoques.get(iddetalhe);
                double estoque = saldo == null ? 0 : saldo.doubleValue();
                if (estoque < 0) negativos++;

                boolean balanca = "S".equalsIgnoreCase(AdUtil.txt(rs, "stpesado"))
                               || "true".equalsIgnoreCase(AdUtil.txt(rs, "stbalanca"));
                String codigo = AdUtil.txt(rs, "cdchamada");
                if (codigo.isEmpty()) codigo = AdUtil.txt(rs, "cdprincipal");

                List<String> eans = barras.get(iddetalhe);
                if (eans == null || eans.isEmpty()) {
                    eans = new ArrayList<String>();
                    eans.add("");
                }

                for (int i = 0; i < eans.size(); i++) {
                    String ean = eans.get(i);
                    // O estoque fica apenas na primeira linha: as outras sao o mesmo item fisico.
                    double estoqueDaLinha = (i == 0) ? estoque : 0;
                    if (i > 0) extrasPorBarras++;
                    try {
                        pst.setString(1, fit(codigo, 50));
                        pst.setString(2, ean.length() > BARRAS_MAX ? "" : ean);
                        pst.setString(3, fit(ean.length() > BARRAS_MAX ? ean : "", 50));
                        pst.setString(4, fit(nome, 250));
                        pst.setDouble(5, AdUtil.num(rs, "vlprecocusto"));
                        pst.setDouble(6, AdUtil.num(rs, "vlprecocusto"));
                        pst.setDouble(7, venda);
                        pst.setDouble(8, estoqueDaLinha);
                        pst.setDouble(9, AdUtil.num(rs, "qtminima"));
                        pst.setDouble(10, AdUtil.num(rs, "qtmaxima"));
                        pst.setString(11, balanca ? "S" : "N");
                        pst.setString(12, balanca ? "S" : "N");
                        pst.setString(13, fit(AdUtil.txt(rs, "dslocalizacao"), 80));
                        pst.setString(14, observacoes(rs));
                        pst.setString(15, AdUtil.data(rs, "dtcadastro"));
                        pst.setString(16, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                        pst.setDouble(17, AdUtil.num(rs, "vlpericms"));
                        pst.setString(18, fit(AdUtil.txt(rs, "cdsittribpis"), 2));
                        pst.setDouble(19, AdUtil.num(rs, "vlperpis"));
                        pst.setString(20, fit(AdUtil.txt(rs, "cdsittribcofins"), 2));
                        pst.setDouble(21, AdUtil.num(rs, "vlpercofins"));
                        pst.setDouble(22, AdUtil.num(rs, "alfcp"));
                        pst.setString(23, fit(AdUtil.txt(rs, "origemmercadoria"), 1));
                        setIdOuNulo(pst, 24, mapaUnidade.get(AdUtil.txt(rs, "idunidade")));
                        setIdOuNulo(pst, 25, mapaNcm.get(ncm));
                        setIdOuNulo(pst, 26, mapaCest.get(cest));
                        setIdOuNulo(pst, 27, mapaCategoria.get(AdUtil.txt(rs, "idgrupo")));
                        setIdOuNulo(pst, 28, mapaSubcategoria.get(AdUtil.txt(rs, "idfamilia")));
                        setIdOuNulo(pst, 29, mapaFornecedor.get(AdUtil.txt(rs, "idfornecprincipal")));
                        setIdOuNulo(pst, 30, idCst);
                        pst.setInt(31, cest.isEmpty() ? CFOP_PADRAO : CFOP_ST);
                        pst.setInt(32, ativoDoProduto(rs) ? 1 : 0);
                        pst.executeUpdate();
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[AdProdutoStep] " + nome + ": " + e.getMessage());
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

        if (extrasPorBarras > 0) {
            LOG.info("[AdProdutoStep] " + extrasPorBarras + " linha(s) a mais por codigo de"
                + " barras repetido no mesmo detalhe (estoque apenas na primeira).");
        }
        if (negativos > 0) {
            LOG.warning("[AdProdutoStep] " + negativos + " produto(s) com estoque NEGATIVO na"
                + " origem; o AjusteGeral zera o saldo abaixo de zero no fim da migracao.");
            guardarAmostraErro(ctx, negativos + " produto(s) com estoque negativo na origem"
                + " (zerados pelo AjusteGeral) - a loja nunca deu entrada no estoque");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que a origem guarda de solto e a marca da migração. */
    private static String observacoes(ResultSet rs) {
        String detalhe = AdUtil.txt(rs, "dsdetalhe");
        String chamada = AdUtil.txt(rs, "cdchamada");
        StringBuilder sb = new StringBuilder();
        if (!chamada.isEmpty()) sb.append("CHAMADA: ").append(chamada).append("\n");
        if (!detalhe.isEmpty()) sb.append(detalhe).append("\n");
        return sb.append("MIGRADO DO SISTEMA ALTERDATA").toString();
    }

    /**
     * Ativo é o produto ativo <b>e</b> o detalhe não inativado.
     *
     * <p>São dois flags em tabelas diferentes: {@code produto.stativo} ('S'/'N') e
     * {@code detalhe.stinativo} (booleano). Basta um deles dizer que não para o item sair
     * inativo no LC.
     */
    private static boolean ativoDoProduto(ResultSet rs) {
        if (!AdUtil.ativo(AdUtil.txt(rs, "stativo"))) return false;
        return !"true".equalsIgnoreCase(AdUtil.txt(rs, "stinativo"));
    }

    /** Os EANs de cada detalhe, em ordem estável. */
    private Map<String, List<String>> barrasPorDetalhe(Connection pg) throws MigracaoException {
        Map<String, List<String>> m = new LinkedHashMap<String, List<String>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT iddetalhe, dscodigo FROM " + AdUtil.SCHEMA + ".codigos "
                + "WHERE upper(tpcodigo) LIKE 'EAN%' AND iddetalhe IS NOT NULL ORDER BY dscodigo");
            while (rs.next()) {
                String id = AdUtil.txt(rs, "iddetalhe");
                String ean = AdUtil.txt(rs, "dscodigo").replaceAll("[^0-9]", "");
                if (id.isEmpty() || ean.isEmpty()) continue;
                List<String> lista = m.get(id);
                if (lista == null) { lista = new ArrayList<String>(); m.put(id, lista); }
                if (!lista.contains(ean)) lista.add(ean);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo codigos: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return m;
    }

    /**
     * O saldo de cada item: o último fechamento diário da {@code estoque}.
     *
     * <p>A {@code estoque} é um razão por dia e por empresa, com saldo acumulado em
     * {@code qtestoque}; o que vale é a linha mais recente.
     */
    private Map<String, Double> estoquePorDetalhe(Connection pg) throws MigracaoException {
        Map<String, Double> m = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT ON (iddetalhe) iddetalhe, qtestoque FROM "
                + AdUtil.SCHEMA + ".estoque ORDER BY iddetalhe, dtreferencia DESC, cdempresa DESC");
            while (rs.next()) {
                String id = AdUtil.txt(rs, "iddetalhe");
                if (!id.isEmpty()) m.put(id, Double.valueOf(AdUtil.num(rs, "qtestoque")));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo estoque: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return m;
    }

    /** O preço da tabela avulsa, usado só quando o detalhe está com preço zerado. */
    private Map<String, Double> precoAvulsoPorDetalhe(Connection pg) throws MigracaoException {
        Map<String, Double> m = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT iddetalhe, max(vlpreco) AS vlpreco FROM "
                + AdUtil.SCHEMA + ".precos WHERE vlpreco > 0 GROUP BY iddetalhe");
            while (rs.next()) {
                String id = AdUtil.txt(rs, "iddetalhe");
                if (!id.isEmpty()) m.put(id, Double.valueOf(AdUtil.num(rs, "vlpreco")));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo precos: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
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
