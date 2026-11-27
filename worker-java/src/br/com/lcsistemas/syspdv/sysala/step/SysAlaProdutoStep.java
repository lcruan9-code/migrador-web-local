package br.com.lcsistemas.syspdv.sysala.step;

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
 * SYS ALA ({@code sys_produto} &#8904; {@code sys_estoque_atual} &#8904; {@code sys_entrada_pro})
 * &rarr; {@code lc_sistemas.produto}.
 *
 * <p>Medido na base de referência em 27/11/2026: <b>35.619 produtos</b> (35.558 ativos, 61
 * inativos), soma do preço de venda <b>R$ 1.337.373,89</b>, NCM nos 35.619, CEST em 18.536,
 * código de barras em 34.186 e estoque em 33.043.
 *
 * <p><b>Tributação pelo regime da tela — e aqui a origem entrega os dois lados prontos.</b> O
 * {@code sys_produto} tem {@code prod_codcst} (CST, tabela 'A') <b>e</b> {@code prod_cst_simples}
 * (CSOSN, tabela 'B'), as duas NOT NULL e preenchidas nos 35.619. O regime escolhido na tela
 * decide qual coluna é lida e em qual tabela se procura — <b>nunca as duas em sequência</b>,
 * que é o defeito do LC WEB proibido pelo contrato §5.
 *
 * <table><caption>o que cada coluna tem na base de referência</caption>
 * <tr><th>NORMAL &mdash; {@code prod_codcst}</th><th>SIMPLES &mdash; {@code prod_cst_simples}</th></tr>
 * <tr><td>000: 34.235</td><td>102: 33.877</td></tr>
 * <tr><td>060: 1.164 &rarr; <b>ST</b></td><td>500: 1.295 &rarr; <b>ST</b></td></tr>
 * <tr><td>040: 202</td><td>300: 227</td></tr>
 * <tr><td>041: 18</td><td>400: 220</td></tr>
 * </table>
 *
 * <p>Repare que os dois lados <b>não concordam</b> sobre quantos produtos têm substituição
 * tributária (1.164 contra 1.295). Isso é da origem, não da migração: são duas classificações
 * mantidas à mão. Cada regime leva a sua, que é o que o cliente usa.
 *
 * <p><b>O custo não está no cadastro.</b> O {@code sys_produto} não tem nenhuma coluna de custo —
 * só os cinco preços de venda e os cinco percentuais de lucro. O custo mora no item da entrada de
 * mercadoria ({@code sys_entrada_pro}, 95.681 linhas), e este step traz o da <b>última
 * recepção</b> de cada produto, via {@code DISTINCT ON}. Medido: <b>22.235 produtos têm entrada</b>
 * (soma dos últimos custos R$ 660.952,38) e <b>13.384 nunca tiveram</b> — esses chegam com custo
 * zero, que é o que a origem sabe. As duas colunas de valor têm papéis diferentes e <b>as duas
 * são usadas</b>: {@code pent_upreco_compra} é o unitário que o fornecedor cobrou
 * ({@code preco_compra}) e {@code pent_preco_custo} é o custo formado ({@code preco_custo});
 * elas divergem em 54.833 das 95.681 linhas, então escolher uma só perderia informação.
 *
 * <p><b>{@code custo_medio} é DERIVADO, não medido.</b> O {@code sys_inventario} está vazio e não
 * existe custo médio em lugar nenhum da origem. O step repete ali o último custo de entrada, que
 * é a melhor aproximação disponível — e fica registrado que é aproximação.
 *
 * <p><b>A alíquota de ICMS fica zerada, e isso foi investigado.</b> O {@code prod_codaliq}
 * ({@code varchar(5)}, NOT NULL) parecia ser o código de alíquota do ECF, mas não é: os valores
 * são "2050" em 34.323 produtos, "FF" em 1.038, "II" em 212 e um punhado de lixo ("0,00",
 * "X'00'", "----"). A tabela que traduziria o código, {@code sys_codaliq_ecf}, <b>existe e está
 * vazia</b>. Não há de onde tirar percentual; quem define a tributação é o CST/CSOSN acima.
 *
 * <p><b>Balança:</b> o indicador de produto pesado é {@code prod_imp_peso_balanca = 'S'} (37
 * produtos), <b>não</b> o {@code prod_cod_balanca} (261), que é o código PLU na balança e aparece
 * em produto que não é pesado. Dos 261 com PLU, só 36 são marcados como pesados.
 *
 * <p><b>Só o preço 1 é migrado.</b> O {@code sys_titulo_preco} nomeia os cinco ("Preço de Venda
 * 1..5"), mas medido nos ativos: preço 1 soma R$ 1.336.175,10 em 35.069 produtos, enquanto os
 * preços 2 a 5 somam <b>R$ 325,65 em 24 produtos no total</b>. Não são tabelas de preço em uso.
 */
public class SysAlaProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;
    /** {@code produto.codigo_barras} é varchar(15); acima disso a barra vai para a referência. */
    private static final int MAX_BARRA = 15;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUni  = mapaTexto(ctx, SysAlaUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, SysAlaUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, SysAlaUtil.MAPA_FORNECEDOR);
        Map<String, double[]> custos  = carregarUltimoCusto(pg);

        LOG.info("[SysAlaProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | tabela CST '" + (simples ? "B" : "A") + "' com " + mapaCst.size() + " codigo(s)"
            + " | unidades=" + mapaUni.size() + " categorias=" + mapaCat.size()
            + " fornecedores=" + mapaForn.size() + " | custo de entrada para "
            + custos.size() + " produto(s)");

        int ins = 0, ign = 0, err = 0;
        int semBarra = 0, barraLonga = 0, semCusto = 0, comSt = 0;
        double somaPreco = 0, somaEstoque = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.prod_codigo, p.prod_nome, p.prod_aplicacao, p.prod_referencia,"
                + "       p.prod_codbarra, p.prod_unidade, p.prod_codigodaclasse,"
                + "       p.prod_codigodofornecedor, p.prod_preco_1, p.prod_comissao_1,"
                + "       p.prod_quantminima, p.prod_quantmaxima, p.prod_pesobruto,"
                + "       p.prod_pesoliq, p.prod_origem, p.prod_ativo, p.prod_obs,"
                + "       p.prod_cod_ncm, p.prod_cod_cest, p.prod_codcst, p.prod_cst_simples,"
                + "       p.prod_cst_pis, p.prod_aliq_pis, p.prod_cst_cofins, p.prod_aliq_cofins,"
                + "       p.prod_imp_peso_balanca, p.prod_data_ult_alter_preco,"
                + "       e.saldo AS estoque"
                + "  FROM sys_produto p"
                + "  LEFT JOIN sys_estoque_atual e ON e.produto = p.prod_codigo"
                + " ORDER BY p.prod_codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "descricao, preco_venda, preco_compra, preco_custo, custo_medio, estoque, "
                + "estoque_minimo, estoque_max, peso_bruto, peso_liquido, comissao, "
                + "pode_balanca, pode_fracionado, origem_produto, tipo_produto, trib_genero, "
                + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
                + "trib_icmsaliqsaida, datahora_cadastro, ativo, observacoes, id_unidade, "
                + "id_categoria, "
                + "id_fornecedor, id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,'PRODUTO',?, "
                + "?,?,?,?,0.000, ?,?,?, ?,?,?, ?,?, ?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = SysAlaUtil.txt(rs, "prod_nome");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = SysAlaUtil.txt(rs, "prod_codigo");
                String[] barraRef = resolverBarra(SysAlaUtil.txt(rs, "prod_codbarra"),
                                                  SysAlaUtil.txt(rs, "prod_referencia"));
                if (barraRef[0].isEmpty()) semBarra++;
                if ("longa".equals(barraRef[2])) barraLonga++;

                String ncm = SysAlaUtil.ncm(SysAlaUtil.txt(rs, "prod_cod_ncm"));
                String cest = SysAlaUtil.cest(SysAlaUtil.txt(rs, "prod_cod_cest"));

                Integer idUni  = mapaUni.get(SysAlaUtil.upper(rs, "prod_unidade"));
                Integer idCat  = mapaCat.get(SysAlaUtil.txt(rs, "prod_codigodaclasse"));
                Integer idForn = mapaForn.get(SysAlaUtil.txt(rs, "prod_codigodofornecedor"));
                Integer idNcm  = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);

                int[] cstCfop = resolver(
                    SysAlaUtil.txt(rs, simples ? "prod_cst_simples" : "prod_codcst"),
                    mapaCst, simples);
                if (cstCfop[1] == CFOP_ST) comSt++;

                double[] custo = custos.get(codigo);
                if (custo == null) { custo = new double[]{ 0, 0 }; semCusto++; }

                boolean pesado = SysAlaUtil.SIM.equalsIgnoreCase(
                    SysAlaUtil.txt(rs, "prod_imp_peso_balanca"));
                double preco = SysAlaUtil.real(rs, "prod_preco_1");
                double estoque = SysAlaUtil.real(rs, "estoque");

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(barraRef[0], 15));
                    pst.setString(3,  fit(barraRef[1], 50));
                    pst.setString(4,  fit(nome, 250));
                    pst.setString(5,  fit(SysAlaUtil.txt(rs, "prod_aplicacao"), 250));
                    pst.setDouble(6,  preco);
                    pst.setDouble(7,  custo[1]);                 // preco_compra (unit. do forn.)
                    pst.setDouble(8,  custo[0]);                 // preco_custo (custo formado)
                    pst.setDouble(9,  custo[0]);                 // custo_medio (DERIVADO)
                    pst.setDouble(10, estoque);
                    pst.setDouble(11, SysAlaUtil.real(rs, "prod_quantminima"));
                    pst.setDouble(12, SysAlaUtil.real(rs, "prod_quantmaxima"));
                    pst.setDouble(13, SysAlaUtil.real(rs, "prod_pesobruto"));
                    pst.setDouble(14, SysAlaUtil.real(rs, "prod_pesoliq"));
                    pst.setDouble(15, SysAlaUtil.real(rs, "prod_comissao_1"));
                    pst.setString(16, pesado ? "S" : "N");       // pode_balanca
                    pst.setString(17, pesado ? "S" : "N");       // pode_fracionado
                    pst.setString(18, fit(SysAlaUtil.txt(rs, "prod_origem"), 2));
                    pst.setString(19, ncm.isEmpty() ? "" : ncm.substring(0, 2));  // trib_genero
                    pst.setString(20, fit(SysAlaUtil.txt(rs, "prod_cst_pis"), 2));
                    pst.setDouble(21, SysAlaUtil.real(rs, "prod_aliq_pis"));
                    pst.setString(22, fit(SysAlaUtil.txt(rs, "prod_cst_cofins"), 2));
                    pst.setDouble(23, SysAlaUtil.real(rs, "prod_aliq_cofins"));
                    pst.setString(24, SysAlaUtil.data(rs, "prod_data_ult_alter_preco"));
                    pst.setString(25, SysAlaUtil.SIM.equalsIgnoreCase(
                        SysAlaUtil.txt(rs, "prod_ativo")) ? "1" : "0");
                    pst.setString(26, SysAlaUtil.txt(rs, "prod_obs"));
                    setIntOrNull(pst, 27, idUni);
                    setIntOrNull(pst, 28, idCat);
                    setIntOrNull(pst, 29, idForn);
                    setIntOrNull(pst, 30, idNcm);
                    setIntOrNull(pst, 31, idCest);
                    setIntOrNull(pst, 32, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(33, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                    somaPreco += preco;
                    somaEstoque += estoque;
                } catch (SQLException e) {
                    LOG.warning("[SysAlaProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo sys_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // A linha que o operador confere. Esperado na base de referencia: 35.619 produtos,
        // preco 1.337.373,89, estoque 475.401,504, ST 1.164 (NORMAL) ou 1.295 (SIMPLES).
        LOG.info("[SysAlaProdutoStep] " + ins + " produto(s); soma preco_venda R$ "
            + Math.round(somaPreco * 100) / 100.0 + "; soma estoque "
            + Math.round(somaEstoque * 1000) / 1000.0 + "; " + comSt
            + " com substituicao tributaria (CFOP " + CFOP_ST + "); " + semBarra
            + " sem codigo de barras, " + barraLonga + " com barra longa movida para a"
            + " referencia; " + semCusto + " sem nenhuma entrada de mercadoria (custo 0).");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Código de barras e referência, resolvidos juntos.
     *
     * <p>Devolve {@code {barra, referencia, motivo}}. A barra que não cabe em
     * {@value #MAX_BARRA} caracteres <b>não é descartada</b>: vai para a referência, onde
     * continua pesquisável. A referência que ficou igual à barra some, para não repetir o mesmo
     * dado em dois campos.
     *
     * <p><b>Barra repetida não é tratada como erro</b>, de propósito. Medido na base de
     * referência: 3 códigos aparecem em 2 produtos cada (6 produtos), e são cadastros em
     * duplicata do próprio cliente — "TRIGO PARA KIBE ZAELI 500G" e "...500GR", por exemplo.
     * Rejeitar a segunda linha perderia um produto do catálogo; o {@code AjusteGeralStep}
     * realoca barra não escaneável no fim da migração.
     */
    static String[] resolverBarra(String barraBruta, String referenciaBruta) {
        String barra = barraBruta == null ? "" : barraBruta.trim();
        String ref = referenciaBruta == null ? "" : referenciaBruta.trim();
        String motivo = "";

        if (barra.length() > MAX_BARRA) {
            if (ref.isEmpty()) ref = barra;
            barra = "";
            motivo = "longa";
        }
        if (!ref.isEmpty() && ref.equalsIgnoreCase(barra)) ref = "";
        return new String[]{ barra, ref, motivo };
    }

    /**
     * O par {@code {id_cst, id_cfop}} para o regime escolhido na tela.
     *
     * <p>O código chega em {@code character(3)} e sai pelo {@link SysAlaUtil#cst} — "060" vira
     * "60" (CST), enquanto "500" continua "500" (CSOSN). Código que não existe na tabela do
     * regime cai no neutro: "00" no NORMAL, "102" no SIMPLES.
     */
    static int[] resolver(String bruto, Map<String, Integer> mapaCst, boolean simples) {
        String alvo = SysAlaUtil.cst(bruto);
        String neutro = simples ? "102" : "00";
        if (alvo.isEmpty() || !mapaCst.containsKey(alvo)) alvo = neutro;

        Integer id = mapaCst.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, ehSubstituicao(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /**
     * O código indica substituição tributária?
     *
     * <p>CST 10/30/60/70 e CSOSN 201/202/203/500 são os que envolvem ST. Medido na base de
     * referência: 1.164 produtos no NORMAL (CST 60) e 1.295 no SIMPLES (CSOSN 500).
     */
    static boolean ehSubstituicao(String codigo) {
        return "10".equals(codigo) || "30".equals(codigo) || "60".equals(codigo)
            || "70".equals(codigo) || "201".equals(codigo) || "202".equals(codigo)
            || "203".equals(codigo) || "500".equals(codigo);
    }

    /**
     * {@code prod_codigo} &rarr; {@code {preco_custo, preco_compra}} da ÚLTIMA entrada.
     *
     * <p>O {@code DISTINCT ON} do PostgreSQL resolve isso numa varredura só: ordena por produto
     * e, dentro dele, pela data de recepção mais recente (com {@code NULLS LAST}, para que
     * entrada sem data nunca ganhe de entrada datada) e pelo maior código de documento como
     * desempate. Medido: 95.681 itens de entrada viram 22.235 produtos com custo.
     */
    private Map<String, double[]> carregarUltimoCusto(Connection pg) {
        Map<String, double[]> mapa = new HashMap<String, double[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT ON (ep.pent_cod_produto)"
                + "       ep.pent_cod_produto AS produto,"
                + "       ep.pent_preco_custo AS custo,"
                + "       ep.pent_upreco_compra AS compra"
                + "  FROM sys_entrada_pro ep"
                + "  LEFT JOIN sys_entrada_doc ed ON ed.dent_codigo = ep.pent_cod_doc"
                + " ORDER BY ep.pent_cod_produto, ed.dent_drecepcao DESC NULLS LAST,"
                + "          ep.pent_cod_doc DESC");
            while (rs.next()) {
                mapa.put(SysAlaUtil.txt(rs, "produto"),
                         new double[]{ SysAlaUtil.real(rs, "custo"),
                                       SysAlaUtil.real(rs, "compra") });
            }
        } catch (SQLException e) {
            LOG.warning("[SysAlaProdutoStep] lendo sys_entrada_pro (produto fica sem custo): "
                + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    private Map<String, Integer> carregarCst(Connection my, String tabela) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod == null || !tabela.equals(rs.getString(3))) continue;
                mapa.put(cod.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}
