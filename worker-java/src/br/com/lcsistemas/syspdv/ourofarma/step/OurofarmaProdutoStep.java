package br.com.lcsistemas.syspdv.ourofarma.step;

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
 * VSM ({@code produtos} + {@code stock} + {@code codigos} + {@code promocoes}) &rarr;
 * {@code lc_sistemas.produto}.
 *
 * <h3>Um produto por código de barras</h3>
 *
 * <p>No VSM um produto pode ter vários códigos, numa tabela à parte
 * ({@code codigos(CODPROD, CODIGO, IDPBM)}). O LC guarda um código por linha de produto, então
 * o cadastro é <b>clonado</b> — é o que o script do setor faz (chega a dropar a PK de
 * {@code produtos} para isso) e o mesmo padrão do NEOPDV e do GIGATRON.
 *
 * <p>Medido: 58.626 linhas em {@code codigos}, das quais <b>54.039 só repetem</b> o
 * {@code produtos.BARRAS} do próprio produto e 12 apontam para produto que não existe. Sobram
 * <b>4.575 códigos extras</b>, espalhados por 2.530 produtos — um deles tem 71 códigos.
 *
 * <p><b>O estoque fica só no principal.</b> O script copia {@code estoque} em cada clone, o
 * que multiplica o saldo: o produto de 71 códigos entraria no LC com 71 vezes o estoque dele.
 * Aqui o clone nasce zerado, como no VELO. Quem precisa do saldo é uma linha só.
 *
 * <h3>Estoque somado, não juntado</h3>
 *
 * <p>{@code stock} tem PK {@code (CODLOJA, CODPROD)}. Nesta base há <b>uma loja só</b>
 * (CODLOJA 1 em 100% das 54.415 linhas, e nenhum produto com estoque em duas lojas), então o
 * {@code JOIN} direto do script não duplica nada <b>aqui</b>. Mesmo assim a leitura é
 * {@code GROUP BY CODPROD} com {@code SUM}: é o que impede a duplicação silenciosa de produto
 * se o próximo cliente do VSM tiver duas lojas.
 *
 * <p>Estoque negativo (2.265 produtos) <b>não</b> é zerado aqui — quem zera é o
 * {@code AjusteGeralStep}, no fim, para todos os sistemas (contrato §5).
 */
public class OurofarmaProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
                   "reset AI produto");

        boolean simples = regimeSimples(ctx);
        Map<String, Integer> mapaCstA = carregarCst(my, "A");
        Map<String, Integer> mapaCstB = carregarCst(my, "B");

        Map<Integer, Integer> mapaCategoria =
            (Map<Integer, Integer>) ctx.get(OurofarmaCategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaFabricante =
            (Map<Integer, Integer>) ctx.get(OurofarmaFabricanteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaSubcategoria =
            (Map<Integer, Integer>) ctx.get(OurofarmaSubcategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaUnidade =
            (Map<String, Integer>) ctx.get(OurofarmaUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm =
            (Map<String, Integer>) ctx.get(OurofarmaNcmStep.CHAVE_MAPA);
        Map<String, Integer> mapaCest =
            (Map<String, Integer>) ctx.get(OurofarmaCestStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaFornecedor =
            (Map<Integer, Integer>) ctx.get(OurofarmaFornecedorStep.CHAVE_MAPA);

        Map<Integer, List<String>> extras = carregarCodigosExtras(or);
        Map<Integer, Object[]> promocoes = carregarPromocoes(or);

        int ins = 0, clones = 0, ign = 0, err = 0, semCst = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            st.setFetchSize(Integer.MIN_VALUE);   // 54 mil linhas: streaming, não tudo na RAM
            rs = st.executeQuery(
                "SELECT p.CODPROD, p.BARRAS, "
                + OfUtil.txtSql("p.NOMEPROD") + " AS NOMEPROD, "
                + OfUtil.txtSql("p.NOMECOMPLETO") + " AS NOMECOMPLETO, "
                + OfUtil.txtSql("p.PRATELEIRA") + " AS PRATELEIRA, "
                + "p.PRECOVENDA, p.PRECOCOMP, p.ULTCUSTO, p.FISCAL, p.ICMS, p.IPI, "
                + "p.PORTARIAPROD, p.NUMREGISTRO, p.DESCONTOMAXIMO, p.NBM, p.CEST, "
                + "p.CONTROLALOTE, p.PESOLIQUIDO, p.PESOBRUTO, p.SITUACAO, "
                + "p.CSTPIS, p.ALIQPIS, p.CSTCOFINS, p.ALIQCOFINS, p.UNIAPRESENTA, "
                + "p.CODCLASSE, p.CODLABOR, p.CODSECCAO, p.ULTFORNEC, "
                + OfUtil.dataSql("p.DTCADASTRO") + " AS DTCADASTRO, "
                + "s.ESTOQUE, s.QUANTMIN, s.QUANTMAX "
                + "FROM " + OfUtil.SCHEMA + ".produtos p "
                + "LEFT JOIN (SELECT CODPROD, SUM(STOCK) AS ESTOQUE, "
                + "                  MAX(QUANTMIN) AS QUANTMIN, MAX(QUANTMAX) AS QUANTMAX "
                + "           FROM " + OfUtil.SCHEMA + ".stock GROUP BY CODPROD) s "
                + "       ON s.CODPROD = p.CODPROD "
                + "ORDER BY p.CODPROD");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, "
                + "preco_venda, preco_compra, preco_custo, preco_promocao, "
                + "data_promocaoinicial, data_promocaofinal, trib_icmsaliqsaida, "
                + "trib_ipialiqsaida, portaria_med, datahora_cadastro, local, rms_med, "
                + "desconto_max, trib_genero, pode_lote, peso_liquido, peso_bruto, "
                + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
                + "origem_produto, ativo, estoque, estoque_minimo, estoque_max, "
                + "id_categoria, id_unidade, id_fabricante, id_subcategoria, id_cst, id_cfop, "
                + "id_fornecedor, id_ncm, id_cest, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + "?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                int cod = rs.getInt("CODPROD");
                String nome = OfUtil.txt(rs.getString("NOMEPROD"));
                if (nome.isEmpty()) { ign++; continue; }

                String fiscal = OfUtil.txt(rs.getString("FISCAL"));
                Integer idCst = OurofarmaTributacao.resolverCst(simples, fiscal,
                                                                mapaCstA, mapaCstB);
                if (idCst == null) semCst++;

                String nbm = OfUtil.txt(rs.getString("NBM"));
                String cest = OfUtil.txt(rs.getString("CEST"));
                Object[] promo = promocoes.get(Integer.valueOf(cod));

                List<String> codigos = barrasDoProduto(rs.getString("BARRAS"),
                                                       extras.get(Integer.valueOf(cod)));

                boolean principal = true;
                for (String barra : codigos) {
                    try {
                        preencher(pst, rs, cod, nome, fiscal, idCst, nbm, cest, promo,
                                  barra, principal,
                                  mapaCategoria, mapaFabricante, mapaSubcategoria,
                                  mapaUnidade, mapaNcm, mapaCest, mapaFornecedor);
                        pst.executeUpdate();
                        if (principal) ins++; else clones++;
                    } catch (SQLException e) {
                        LOG.warning("[OurofarmaProdutoStep] codprod=" + cod + ": "
                            + e.getMessage());
                        guardarAmostraErro(ctx, "produto " + cod + " (" + nome + ") -> "
                            + e.getMessage());
                        err++;
                    }
                    principal = false;
                }
                if ((ins + clones + err) % 2000 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[OurofarmaProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | " + ins + " produtos + " + clones + " clones de codigo de barras"
            + " | sem CST: " + semCst);
        if (semCst > 0) {
            guardarAmostraErro(ctx, semCst + " produto(s) sem CST: o codigo tributario"
                + " derivado de FISCAL nao existe na tabela "
                + (simples ? "B (CSOSN)" : "A (CST)") + " do LC.");
        }
        contarInseridos(ctx, ins + clones);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Os códigos de barras deste produto, o principal primeiro.
     *
     * <p>Quando o {@code BARRAS} está vazio (372 produtos) mas há código na tabela
     * {@code codigos}, o primeiro extra <b>vira</b> o principal — melhor que deixar a linha
     * principal sem código e o código num clone.
     */
    private static List<String> barrasDoProduto(String barras, List<String> extras) {
        List<String> saida = new ArrayList<String>();
        String principal = OfUtil.txt(barras);
        if (!principal.isEmpty()) saida.add(principal);
        if (extras != null) {
            for (String e : extras) {
                if (!saida.contains(e)) saida.add(e);
            }
        }
        if (saida.isEmpty()) saida.add("");   // produto sem código nenhum ainda é produto
        return saida;
    }

    private void preencher(PreparedStatement pst, ResultSet rs, int cod, String nome,
                           String fiscal, Integer idCst, String nbm, String cest,
                           Object[] promo, String barra, boolean principal,
                           Map<Integer, Integer> mapaCategoria,
                           Map<Integer, Integer> mapaFabricante,
                           Map<Integer, Integer> mapaSubcategoria,
                           Map<String, Integer> mapaUnidade,
                           Map<String, Integer> mapaNcm,
                           Map<String, Integer> mapaCest,
                           Map<Integer, Integer> mapaFornecedor) throws SQLException {
        String completo = OfUtil.txt(rs.getString("NOMECOMPLETO"));

        pst.setString(1,  fit(String.valueOf(cod), 50));
        pst.setString(2,  fit(barra, 15));
        pst.setString(3,  fit(nome, 250));
        // O NOMECOMPLETO (com dosagem e apresentação) difere do NOMEPROD em 18.681 produtos e
        // o script do setor o descarta. O nome curto continua sendo o do PDV; o longo entra
        // aqui, onde não atrapalha quem procura pelo nome de sempre.
        pst.setString(4,  fit(completo.equalsIgnoreCase(nome) ? "" : completo, 250));
        pst.setDouble(5,  numBR(rs, "PRECOVENDA"));
        pst.setDouble(6,  numBR(rs, "PRECOCOMP"));
        // O script usa o último custo e cai para o preço de compra quando ele é zero.
        double ultCusto = numBR(rs, "ULTCUSTO");
        pst.setDouble(7,  ultCusto == 0 ? numBR(rs, "PRECOCOMP") : ultCusto);
        if (promo != null) {
            pst.setDouble(8, ((Double) promo[0]).doubleValue());
            pst.setString(9,  (String) promo[1]);
            pst.setString(10, (String) promo[2]);
        } else {
            pst.setDouble(8, 0);
            pst.setString(9, null);
            pst.setString(10, null);
        }
        pst.setDouble(11, numBR(rs, "ICMS"));
        pst.setDouble(12, numBR(rs, "IPI"));
        pst.setString(13, fit(OfUtil.portaria(rs.getString("PORTARIAPROD")), 15));
        pst.setString(14, rs.getString("DTCADASTRO"));
        pst.setString(15, fit(OfUtil.txt(rs.getString("PRATELEIRA")), 80));
        pst.setString(16, fit(OfUtil.txt(rs.getString("NUMREGISTRO")), 20));
        pst.setDouble(17, numBR(rs, "DESCONTOMAXIMO"));
        // trib_genero é o capítulo do NCM — os dois primeiros dígitos, como no script.
        pst.setString(18, fit(nbm.length() >= 2 ? nbm.substring(0, 2) : "", 3));
        pst.setString(19, "S".equalsIgnoreCase(OfUtil.txt(rs.getString("CONTROLALOTE")))
                          ? "S" : "N");
        pst.setDouble(20, numBR(rs, "PESOLIQUIDO"));
        pst.setDouble(21, numBR(rs, "PESOBRUTO"));
        // CSTPIS e CSTCOFINS chegaram NULL nos 54.415 produtos medidos. Vão vazios, e o
        // GrupoTributacaoStep (compartilhado) aplica o 99 padrão do LC.
        pst.setString(22, fit(OfUtil.txt(rs.getString("CSTPIS")), 2));
        pst.setDouble(23, numBR(rs, "ALIQPIS"));
        pst.setString(24, fit(OfUtil.txt(rs.getString("CSTCOFINS")), 2));
        pst.setDouble(25, numBR(rs, "ALIQCOFINS"));
        pst.setString(26, OurofarmaTributacao.origem(fiscal));
        pst.setString(27, OfUtil.ativo(rs.getString("SITUACAO")));

        // Estoque só na linha principal: o clone é o mesmo produto noutro código de barras.
        if (principal) {
            pst.setDouble(28, numBR(rs, "ESTOQUE"));
            pst.setDouble(29, numBR(rs, "QUANTMIN"));
            pst.setDouble(30, numBR(rs, "QUANTMAX"));
        } else {
            pst.setDouble(28, 0);
            pst.setDouble(29, 0);
            pst.setDouble(30, 0);
        }

        setIdOuNulo(pst, 31, mapaCategoria,    Integer.valueOf(rs.getInt("CODCLASSE")));
        setIdOuNulo(pst, 32, mapaUnidade,      OfUtil.txt(rs.getString("UNIAPRESENTA")).toUpperCase());
        setIdOuNulo(pst, 33, mapaFabricante,   Integer.valueOf(rs.getInt("CODLABOR")));
        setIdOuNulo(pst, 34, mapaSubcategoria, Integer.valueOf(rs.getInt("CODSECCAO")));
        if (idCst == null) pst.setNull(35, java.sql.Types.INTEGER);
        else pst.setInt(35, idCst.intValue());
        pst.setInt(36, OurofarmaTributacao.resolverCfop(fiscal));
        setIdOuNulo(pst, 37, mapaFornecedor,   Integer.valueOf(rs.getInt("ULTFORNEC")));
        setIdOuNulo(pst, 38, mapaNcm,          nbm);
        setIdOuNulo(pst, 39, mapaCest,         cest);
    }

    /** FK que a origem não resolveu fica NULL — nunca um id inventado. */
    private static <K> void setIdOuNulo(PreparedStatement pst, int pos,
                                        Map<K, Integer> mapa, K chave) throws SQLException {
        Integer id = (mapa == null || chave == null) ? null : mapa.get(chave);
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    /**
     * Os códigos de barras <b>extras</b> de cada produto.
     *
     * <p>Fora o que repete o {@code BARRAS} do próprio produto (54.039 linhas) e o que aponta
     * para produto inexistente (12 linhas). Sobram 4.575, em 2.530 produtos.
     */
    private Map<Integer, List<String>> carregarCodigosExtras(Connection or) {
        Map<Integer, List<String>> mapa = new HashMap<Integer, List<String>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT c.CODPROD, TRIM(c.CODIGO) AS CODIGO "
                + "FROM " + OfUtil.SCHEMA + ".codigos c "
                + "JOIN " + OfUtil.SCHEMA + ".produtos p ON p.CODPROD = c.CODPROD "
                + "WHERE TRIM(c.CODIGO) <> '' "
                + "  AND TRIM(c.CODIGO) <> TRIM(COALESCE(p.BARRAS, '')) "
                + "ORDER BY c.CODPROD, c.CODIGO");
            while (rs.next()) {
                Integer cod = Integer.valueOf(rs.getInt("CODPROD"));
                String codigo = OfUtil.txt(rs.getString("CODIGO"));
                if (codigo.isEmpty()) continue;
                List<String> lista = mapa.get(cod);
                if (lista == null) { lista = new ArrayList<String>(); mapa.put(cod, lista); }
                if (!lista.contains(codigo)) lista.add(codigo);
            }
        } catch (SQLException e) {
            LOG.warning("[OurofarmaProdutoStep] lendo codigos: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * A promoção de cada produto: valor, início e fim.
     *
     * <p>O preço sai de {@code promocoes_detalhes.PROMOVALOR} com {@code ATIVO='S'} — é o que
     * o script do setor usa, e não a {@code promocoes.PROMOVALOR}.
     *
     * <p><b>209 produtos têm mais de uma promoção vigente</b> (um tem 10), e o script não
     * escolhe: quem ganha depende da ordem de leitura. Aqui vence a de <b>início mais
     * recente</b>, desempatada pelo maior {@code IDPROMOCAO}. As datas vão junto para o LC,
     * que é quem decide se a promoção está valendo hoje.
     */
    private Map<Integer, Object[]> carregarPromocoes(Connection or) {
        Map<Integer, Object[]> mapa = new HashMap<Integer, Object[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT p.CODPROD, d.PROMOVALOR, "
                + OfUtil.dataSql("p.PROMODTINI") + " AS INICIO, "
                + OfUtil.dataSql("p.PROMODTFIM") + " AS FIM "
                + "FROM " + OfUtil.SCHEMA + ".promocoes p "
                + "JOIN " + OfUtil.SCHEMA + ".promocoes_detalhes d "
                + "     ON d.IDPROMOCAO = p.IDPROMOCAO AND d.ATIVO = 'S' "
                + "WHERE d.PROMOVALOR > 0 "
                + "ORDER BY p.CODPROD, p.PROMODTINI DESC, p.IDPROMOCAO DESC");
            while (rs.next()) {
                Integer cod = Integer.valueOf(rs.getInt("CODPROD"));
                if (mapa.containsKey(cod)) continue;      // a primeira é a escolhida
                mapa.put(cod, new Object[] {
                    Double.valueOf(numBR(rs, "PROMOVALOR")),
                    rs.getString("INICIO"),
                    rs.getString("FIM")
                });
            }
        } catch (SQLException e) {
            LOG.warning("[OurofarmaProdutoStep] lendo promocoes: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** O de-para da tabela de CST do LC, por código — nunca por id (ver OurofarmaTributacao). */
    private Map<String, Integer> carregarCst(Connection my, String tabela) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String t = OfUtil.txt(rs.getString("tabela"));
                if (!tabela.equalsIgnoreCase(t)) continue;
                String codigo = OfUtil.txt(rs.getString("codigotributario"));
                if (!codigo.isEmpty() && !mapa.containsKey(codigo)) {
                    mapa.put(codigo, Integer.valueOf(rs.getInt("id")));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[OurofarmaProdutoStep] lendo cst: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** O regime vem do portal, não de heurística sobre os dados (contrato §5). */
    private static boolean regimeSimples(MigracaoContext ctx) {
        return "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
