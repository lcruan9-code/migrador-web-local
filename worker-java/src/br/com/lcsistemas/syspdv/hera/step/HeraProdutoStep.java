package br.com.lcsistemas.syspdv.hera.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * HERA ({@code produotos} &#8904; {@code aliquotas} &#8904; {@code setores})
 * &rarr; {@code lc_sistemas.produto}.
 *
 * <p>O nome da tabela é {@code produotos} mesmo — com o "o" trocado de lugar. É assim no HERA
 * e é assim no script do setor.
 *
 * <p><b>Tributação.</b> O produto aponta para uma linha de {@code aliquotas} pelo
 * {@code idFiscal} (as 891 do banco de referência apontam), e é de lá que saem as alíquotas e
 * os CSTs de PIS, COFINS e IPI, a origem da mercadoria e a redução de base. O script parava
 * aí; aqui o {@code icmsCST} da mesma linha também vira {@code id_cst} e {@code id_cfop},
 * ramificando pelo regime como em todo o resto do worker. Sem isso o produto chega ao LC sem
 * situação tributária e o {@code GrupoTributacaoStep} — que faz
 * {@code INNER JOIN cst ON cst.id = p.id_cst} — não geraria <b>nenhum</b> grupo.
 *
 * <p><b>Código de barras.</b> SCRIPT: o {@code gtin} com mais de 14 caracteres não é EAN e vai
 * para a referência; o resto vai para {@code codigo_barras}. Na base de referência 672 dos 891
 * produtos têm GTIN de 13 dígitos e os demais guardam ali um código curto, interno.
 *
 * <p><b>Dois acréscimos ao script</b>, ambos de campo que existe no LC e ficava vazio:
 * {@code codigo} recebe o {@code codigoInterno} (891 valores distintos, é por ele que o
 * operador procura o produto), e {@code local} recebe o nome do setor — o script criava a
 * coluna {@code local} na origem e esquecia de preenchê-la.
 */
public class HeraProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** Acima disso o "gtin" não é código de barras — é outra coisa guardada ali. */
    private static final int EAN_TAMANHO_MAX = 14;

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mNcm  = (Map<String, Integer>) mapa(ctx, HeraNcmStep.CHAVE_MAPA);
        Map<String, Integer> mCest = (Map<String, Integer>) mapa(ctx, HeraCestStep.CHAVE_MAPA);
        Map<Integer, Integer> mCat  = (Map<Integer, Integer>) mapa(ctx, HeraCategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mSub  = (Map<Integer, Integer>) mapa(ctx, HeraSubcategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mUnid = (Map<Integer, Integer>) mapa(ctx, HeraUnidadeStep.CHAVE_MAPA);
        Map<Integer, Integer> mForn = (Map<Integer, Integer>) mapa(ctx, HeraFornecedorStep.CHAVE_MAPA);

        LOG.info("[HeraProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | CSTs na tabela " + (simples ? "B" : "A") + "=" + mapaCst.size());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT p.id, p.codigoInterno, p.nome, p.descricaoPDV, p.gtin, p.referencia, "
                + "p.estoqueAtual, p.estoqueMaximo, p.estoqueMinimo, p.percentualComissao, "
                + "p.percentualMaximoDesconto, p.pesoBruto, p.pesoLiquido, p.produtoBalanca, "
                + "p.produtoInativo, p.valorCompra, p.valorCusto, p.valorVenda, "
                + "p.valorVendaAtacado, p.codigoProdutoANP, p.percentualGLP, p.percentualGNi, "
                + "p.percentualGNn, p.codigoCEST, p.codigoNCM, p.idFornecedor, p.idGrupo, "
                + "p.idSubGrupo, p.idUnidade, s.nome AS setorNome, "
                + "a.aliquotaConfins, a.aliquotaICMS, a.aliquotaIPI, a.aliquotaPIS, a.cofinsCST, "
                + "a.icmsOrigem, a.ipiCST, a.percentualReducaoBC, a.pisCST, a.aliquotaFCP, "
                + "a.icmsCST "
                + "FROM " + HeraUtil.SCHEMA + ".produotos p "
                + "LEFT JOIN " + HeraUtil.SCHEMA + ".aliquotas a ON a.id = p.idFiscal "
                + "LEFT JOIN " + HeraUtil.SCHEMA + ".setores   s ON s.id = p.idSetor");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, ref_cruzada1, ref_cruzada2, nome, "
                + "descricao, codigo_barras, referencia, estoque, estoque_max, estoque_minimo, "
                + "comissao, desconto_max, peso_bruto, peso_liquido, pode_balanca, "
                + "pode_fracionado, ativo, preco_compra, valor_compra, preco_custo, preco_venda, "
                + "preco_venda2, comb_cprodanp, comb_percentualgaspetroleo, "
                + "comb_percentualgasnaturalimportado, comb_percentualgasnaturalnacional, "
                + "trib_cofinsaliqsaida, trib_icmsaliqsaida, trib_ipialiqsaida, "
                + "trib_pisaliqsaida, trib_cofinssaida, origem_produto, trib_ipisaida, "
                + "trib_icmsaliqredbasecalcsaida, trib_pissaida, trib_icmsfcpaliq, "
                + "local, id_cest, id_ncm, id_cst, id_cfop, id_fornecedor, id_categoria, "
                + "id_subcategoria, id_unidade, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, "
                + "?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = HeraUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                String[] barraRef = resolverBarras(rs.getString("gtin"), rs.getString("referencia"));
                String ncm  = HeraNcmStep.norm(rs.getString("codigoNCM"));
                String cest = HeraCestStep.norm(rs.getString("codigoCEST"));
                boolean balanca = HeraUtil.flag(rs, "produtoBalanca");

                int[] cstCfop = resolver(HeraUtil.txt(rs.getString("icmsCST")), mapaCst, simples);

                try {
                    pst.setString(1,  fit(HeraUtil.txt(rs.getString("codigoInterno")), 50));
                    pst.setString(2,  fit(String.valueOf(rs.getInt("id")), 50));
                    pst.setString(3,  fit(HeraUtil.txt(rs.getString("codigoInterno")), 50));
                    pst.setString(4,  fit(nome, 250));
                    pst.setString(5,  fit(HeraUtil.txt(rs.getString("descricaoPDV")), 250));
                    pst.setString(6,  fit(barraRef[0], 15));
                    pst.setString(7,  fit(barraRef[1], 50));
                    pst.setDouble(8,  numBR(rs, "estoqueAtual"));
                    pst.setDouble(9,  numBR(rs, "estoqueMaximo"));
                    pst.setDouble(10, numBR(rs, "estoqueMinimo"));
                    pst.setDouble(11, numBR(rs, "percentualComissao"));
                    pst.setDouble(12, numBR(rs, "percentualMaximoDesconto"));
                    pst.setDouble(13, numBR(rs, "pesoBruto"));
                    pst.setDouble(14, numBR(rs, "pesoLiquido"));
                    pst.setString(15, balanca ? "S" : "N");
                    pst.setString(16, balanca ? "S" : "N");
                    pst.setString(17, HeraUtil.flag(rs, "produtoInativo") ? "0" : "1");
                    pst.setDouble(18, numBR(rs, "valorCompra"));
                    pst.setDouble(19, numBR(rs, "valorCompra"));
                    pst.setDouble(20, numBR(rs, "valorCusto"));
                    pst.setDouble(21, numBR(rs, "valorVenda"));
                    pst.setDouble(22, numBR(rs, "valorVendaAtacado"));
                    pst.setString(23, fit(HeraUtil.txt(rs.getString("codigoProdutoANP")), 10));
                    pst.setDouble(24, numBR(rs, "percentualGLP"));
                    pst.setDouble(25, numBR(rs, "percentualGNi"));
                    pst.setDouble(26, numBR(rs, "percentualGNn"));
                    pst.setDouble(27, numBR(rs, "aliquotaConfins"));
                    pst.setDouble(28, numBR(rs, "aliquotaICMS"));
                    pst.setDouble(29, numBR(rs, "aliquotaIPI"));
                    pst.setDouble(30, numBR(rs, "aliquotaPIS"));
                    pst.setString(31, cstPisCofins(rs.getString("cofinsCST")));
                    pst.setString(32, fit(HeraUtil.txt(rs.getString("icmsOrigem")), 1));
                    pst.setString(33, cstIpi(rs.getString("ipiCST")));
                    pst.setDouble(34, numBR(rs, "percentualReducaoBC"));
                    pst.setString(35, cstPisCofins(rs.getString("pisCST")));
                    pst.setDouble(36, numBR(rs, "aliquotaFCP"));
                    pst.setString(37, fit(HeraUtil.txt(rs.getString("setorNome")), 80));
                    setIntOrNull(pst, 38, cest.isEmpty() ? null : mCest.get(cest));
                    setIntOrNull(pst, 39, ncm.isEmpty()  ? null : mNcm.get(ncm));
                    setIntOrNull(pst, 40, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(41, cstCfop[1]);
                    setIntOrNull(pst, 42, mForn.get(Integer.valueOf(rs.getInt("idFornecedor"))));
                    setIntOrNull(pst, 43, mCat.get(Integer.valueOf(rs.getInt("idGrupo"))));
                    setIntOrNull(pst, 44, mSub.get(Integer.valueOf(rs.getInt("idSubGrupo"))));
                    setIntOrNull(pst, 45, mUnid.get(Integer.valueOf(rs.getInt("idUnidade"))));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HeraProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produotos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * SCRIPT: {@code if(length(gtin)>14,'',gtin)} para o código de barras e
     * {@code if(length(gtin)>14,gtin,referencia)} para a referência.
     *
     * @return {@code {codigo_barras, referencia}}
     */
    static String[] resolverBarras(String gtin, String referencia) {
        String g = HeraUtil.txt(gtin);
        if (g.length() > EAN_TAMANHO_MAX) return new String[]{ "", g };
        return new String[]{ g, HeraUtil.txt(referencia) };
    }

    /**
     * CST de PIS/COFINS com dois dígitos. SCRIPT: sem valor vira {@code 99} (sem tributação),
     * e um dígito só ganha o zero à esquerda.
     */
    static String cstPisCofins(String raw) {
        String v = HeraUtil.txt(raw);
        if (v.isEmpty()) return "99";
        return v.length() == 1 ? "0" + v : fitDois(v);
    }

    /** CST de IPI. SCRIPT: sem valor vira {@code 53} (saída não tributada). */
    static String cstIpi(String raw) {
        String v = HeraUtil.txt(raw);
        if (v.isEmpty()) return "53";
        return v.length() == 1 ? "0" + v : fitDois(v);
    }

    private static String fitDois(String v) { return v.length() > 2 ? v.substring(0, 2) : v; }

    /**
     * O CST do ICMS da origem vira o código da tabela do regime, e o CFOP acompanha.
     *
     * <p>No SIMPLES o LC usa CSOSN (tabela 'B'): 00 e 20 são venda tributada (102), 10 é
     * substituto (201), 40 é isento (300) e 60 é ST retida anteriormente (500). No NORMAL o
     * próprio CST da origem já é o código da tabela 'A'. O que não existir na tabela cai no
     * padrão do regime. CFOP de ST para 60/500.
     *
     * @return {@code {id_cst, id_cfop}} — id_cst vem -1 quando nem o padrão existe no destino
     */
    static int[] resolver(String icmsCst, Map<String, Integer> mapaCst, boolean simples) {
        String origem = HeraUtil.txt(icmsCst).replaceAll("[^0-9]", "");
        String alvo;
        if (simples) {
            alvo = csosnDoCst(origem);
            if (!mapaCst.containsKey(alvo)) alvo = "102";
        } else {
            alvo = origem.length() == 1 ? "0" + origem : origem;
            if (alvo.isEmpty() || !mapaCst.containsKey(alvo)) alvo = "00";
        }
        Integer id = mapaCst.get(alvo);
        boolean st = "500".equals(alvo) || "60".equals(alvo);
        return new int[]{ id != null ? id.intValue() : -1, st ? CFOP_ST : CFOP_PADRAO };
    }

    /** CST do ICMS &rarr; CSOSN equivalente, para o Simples Nacional. */
    static String csosnDoCst(String cst) {
        String v = cst == null ? "" : cst.replaceAll("[^0-9]", "");
        while (v.length() > 1 && v.charAt(0) == '0') v = v.substring(1);
        if ("10".equals(v)) return "201";
        if ("40".equals(v) || "41".equals(v) || "50".equals(v)) return "300";
        if ("60".equals(v)) return "500";
        if ("70".equals(v)) return "201";
        if ("90".equals(v)) return "900";
        return "102";
    }

    /** Os CSTs do destino na tabela do regime: código &rarr; id. */
    private Map<String, Integer> carregarCst(Connection my, String tabela) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(HeraUtil.txt(rs.getString(3)))) continue;
                String cod = HeraUtil.txt(rs.getString(2));
                if (!cod.isEmpty()) mapa.putIfAbsent(cod, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    private static Object mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? o : new HashMap<Object, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
