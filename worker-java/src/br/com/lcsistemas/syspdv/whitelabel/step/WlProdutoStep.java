package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * C000025 (PRODUTO) → lc_sistemas.produto. O step central do motor white-label.
 *
 * <p>Resolve categoria (pelo nome do grupo), subcategoria, fabricante, fornecedor, NCM, CEST,
 * unidade, tributação e estoque. Todas as FKs saem de mapas em memória — a origem é
 * somente-leitura, e nenhum {@code ALTER/UPDATE} do script legado é replicado nela.
 *
 * <h3>Tributação: pelo REGIME, não por adivinhação</h3>
 * O script roda os dois UPDATEs (um filtrando {@code cst.tabela='A'}, outro {@code 'B'}) e deixa
 * o operador escolher. Aqui quem escolhe é o regime informado no portal, como nos demais
 * sistemas do worker: NORMAL lê {@code cst} (tabela A), SIMPLES lê {@code csosn} (tabela B).
 * O step do ATHENAS decidia por heurística — csosn vencia se estivesse preenchido — o que dava
 * tributação de Simples numa empresa do regime Normal sempre que a origem tivesse os dois campos.
 *
 * <h3>O CFOP e os ids que envelheceram</h3>
 * Os scripts trazem três versões do mesmo CASE: {@code id_cst IN (9,22)}, {@code (10,22)} e
 * {@code (10,21)} → CFOP 355. São ids do seed {@code cst}, e o seed mudou entre as épocas em que
 * os scripts foram escritos. Conferindo o seed atual: id 9 = código '60' ("cobrado anteriormente
 * por substituição tributária") e id 22 = '500' (o equivalente no Simples) — o mesmo conceito nos
 * dois regimes. Já id 10 = '61' é tributação monofásica de combustível, que não faz sentido como
 * regra geral, e id 21 = '400' é "não tributada pelo Simples".
 *
 * <p>Por isso a regra aqui é ancorada no <b>código tributário</b> ('60' e '500'), não no id: o
 * significado não envelhece junto com a numeração do seed. <b>Decisão a revisar com o Ruan</b> se
 * algum cliente antigo esperava o comportamento das variantes {10,21}/{10,22}.
 *
 * <h3>A escada de preços</h3>
 * Cada marca tem seu próprio conjunto de preços extras: uma tem {@code precoatacado1}, outra
 * {@code precovenda1}, outra as duas. Em vez de um mapeamento por marca, as colunas disponíveis
 * são ordenadas por prioridade e caem em {@code preco_venda2/3/4} na ordem — o que reproduz o
 * mapeamento de cada script sem precisar conhecê-lo.
 */
public class WlProdutoStep extends WlStepBase {

    /** Código tributário cujo produto sai com CFOP 355 (ICMS já cobrado por ST). */
    static final String CST_ST_NORMAL  = "60";
    /** Equivalente do '60' no Simples Nacional. */
    static final String CST_ST_SIMPLES = "500";
    static final int CFOP_ST     = 355;
    static final int CFOP_PADRAO = 289;

    /**
     * Preços extras na ordem em que devem ocupar preco_venda2, 3 e 4.
     * A ordem reproduz o que cada script fazia: onde existe {@code precovenda1} ele é o primeiro
     * (Mastersys); onde não existe, {@code precoatacado1} assume (Athenas).
     */
    static final String[] ESCADA_PRECOS = {
        "precovenda1", "precoatacado1", "precovenda2", "preco_venda2",
        "precovenda3", "preco_venda3", "precovenda4", "preco_venda4",
        "precoatacado2", "preco3", "atacado"
    };

    // Lookups do destino
    private final Map<String, Integer> catToId  = new HashMap<String, Integer>();
    private final Map<String, Integer> subToId  = new HashMap<String, Integer>();
    private final Map<String, Integer> fabToId  = new HashMap<String, Integer>();
    private final Map<String, Integer> ncmToId  = new HashMap<String, Integer>();
    private final Map<String, Integer> cestToId = new HashMap<String, Integer>();
    private final Map<String, Integer> unidToId = new HashMap<String, Integer>();
    private final Map<String, Integer> cstPorCodigo = new HashMap<String, Integer>();
    // Lookups da origem
    private final Map<Integer, String> grupoToNome = new HashMap<Integer, String>();
    private final Map<Integer, String> subgrToNome = new HashMap<Integer, String>();
    private final Map<Integer, String> marcaToNome = new HashMap<Integer, String>();
    private final Map<Integer, Double> estoquePorProd = new HashMap<Integer, Double>();
    private Map<Integer, Integer> mapaForn = new HashMap<Integer, Integer>();

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        Object m = ctx.get(WlFornecedorStep.CHAVE_MAPA);
        if (m != null) mapaForn = (Map<Integer, Integer>) m;

        try {
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", catToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.subcategoria", subToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.fabricante", fabToId, true);
            loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", ncmToId, false);
            loadStrInt(my, "SELECT cest, id FROM lc_sistemas.cest", cestToId, false);
            loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", unidToId, true);

            // CST indexado por tabela+codigo: a tabela ('A' normal / 'B' simples) faz parte da
            // chave porque o mesmo codigotributario existe nas duas com significados distintos.
            Statement st = my.createStatement();
            ResultSet rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = s(rs.getString("codigotributario"));
                String tab = s(rs.getString("tabela")).toUpperCase();
                if (!cod.isEmpty()) cstPorCodigo.put(tab + "|" + cod, rs.getInt("id"));
            }
            close(rs); close(st);

            if (esq.temTabela(EsquemaWhitelabel.T_GRUPO)) {
                carregarNomes(fb, EsquemaWhitelabel.T_GRUPO, esq, grupoToNome,
                    new String[]{"codigo", "cod", "id"}, new String[]{"grupo", "nome", "descricao"});
            }
            if (esq.temTabela(EsquemaWhitelabel.T_SUBGRUPO)) {
                carregarNomes(fb, EsquemaWhitelabel.T_SUBGRUPO, esq, subgrToNome,
                    new String[]{"codigo", "cod", "id"}, new String[]{"subgrupo", "nome", "descricao"});
            }
            if (esq.temTabela(EsquemaWhitelabel.T_MARCA)) {
                carregarNomes(fb, EsquemaWhitelabel.T_MARCA, esq, marcaToNome,
                    new String[]{"codigo", "cod", "id"}, new String[]{"nome", "marca", "descricao", "fabricante"});
            }
            if (esq.temTabela(EsquemaWhitelabel.T_ESTOQUE)) {
                String selE = EsquemaWhitelabel.lista(
                    esq.texto(EsquemaWhitelabel.T_ESTOQUE, "e_produto", "codproduto", "cod_produto", "codigo_produto"),
                    esq.numero(EsquemaWhitelabel.T_ESTOQUE, "e_saldo", "estoque_atual", "saldo", "estoque"));
                st = fb.createStatement();
                rs = st.executeQuery("SELECT " + selE + " FROM " + esq.tabela(EsquemaWhitelabel.T_ESTOQUE));
                while (rs.next()) estoquePorProd.put(iCol(rs, "e_produto"), dCol(rs, "e_saldo"));
                close(rs); close(st);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando lookups: " + e.getMessage(), e);
        }

        LOG.info("[Whitelabel] lookups produto: cat=" + catToId.size() + " sub=" + subToId.size()
            + " fab=" + fabToId.size() + " ncm=" + ncmToId.size() + " cest=" + cestToId.size()
            + " unid=" + unidToId.size() + " forn=" + mapaForn.size() + " estoque=" + estoquePorProd.size());
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_PRODUTO)) {
            throw new MigracaoException(getNome(),
                "C000025 (PRODUTO) não existe nesta base — não há o que migrar. "
                + "Confira se o arquivo enviado é mesmo a base do sistema.");
        }

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        String colNcm = (String) ctx.get(WlNcmStep.CHAVE_COLUNA);
        List<String> escada = escadaDisponivel(esq);
        LOG.info("[Whitelabel] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + "; precos extras nesta base: " + (escada.isEmpty() ? "nenhum" : escada.toString()));

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto ALTER COLUMN id RESTART WITH 100000", "reset produto AI");

        final String T = EsquemaWhitelabel.T_PRODUTO;
        String sel = EsquemaWhitelabel.lista(
            esq.texto(T, "p_codigo",   "codigo", "cod", "codproduto"),
            esq.texto(T, "p_nome",     "produto", "descricao", "nome", "produto_resumido"),
            esq.texto(T, "p_grupo",    "codgrupo", "cod_grupo", "grupo"),
            esq.texto(T, "p_subgrupo", "codsubgrupo", "cod_subgrupo", "subgrupo"),
            esq.texto(T, "p_forn",     "codfornecedor", "cod_fornecedor", "fornecedor"),
            esq.texto(T, "p_marca",    "codmarca", "cod_marca", "marca"),
            esq.texto(T, "p_cst",      "cst"),
            esq.texto(T, "p_csosn",    "csosn"),
            esq.texto(T, "p_ncm",      colNcm != null ? colNcm : "classificacao_fiscal"),
            esq.texto(T, "p_cest",     "cest", "cod_cest", "cest_produto"),
            esq.texto(T, "p_unidade",  "unidade", "unidade_medida", "und", "sigla_unidade"),
            esq.data (T, "p_cadastro", "data_cadastro", "datacadastro", "dt_cadastro"),
            esq.numero(T, "p_custo",   "precocusto", "preco_custo"),
            esq.numero(T, "p_venda",   "precovenda", "preco_venda"),
            esq.numero(T, "pv2", escadaEm(escada, 0)),
            esq.numero(T, "pv3", escadaEm(escada, 1)),
            esq.numero(T, "pv4", escadaEm(escada, 2)),
            esq.numero(T, "p_promo",    "preco_promocao", "promocao", "precopromocao"),
            esq.data  (T, "p_promo_i",  "data_promocao", "inicio", "data_promocao_inicio"),
            esq.data  (T, "p_promo_f",  "fim_promocao", "fim", "data_promocao_fim"),
            esq.numero(T, "p_estoque",  "estoque", "estoque_atual", "estoque_saldo"),
            esq.numero(T, "p_est_min",  "estoqueminimo", "estoque_minimo"),
            esq.texto (T, "p_local",    "localicazao", "localizacao", "local"),
            esq.numero(T, "p_peso",     "peso", "peso_bruto"),
            esq.numero(T, "p_peso_liq", "peso_liquido"),
            esq.numero(T, "p_comissao", "comissao"),
            esq.texto (T, "p_balanca",  "usa_balanca", "balanca", "pode_balanca"),
            esq.numero(T, "p_aliquota", "aliquota", "trib_icmsaliqsaida", "aliq_icms"),
            esq.numero(T, "p_custo_med","customedio", "custo_medio"),
            esq.numero(T, "p_compra",   "precocompra", "preco_compra", "preco_aquisicao"),
            esq.texto (T, "p_origem",   "origem", "origem_produto"),
            esq.texto (T, "p_referencia","referencia", "referencia_fornecedor"),
            esq.texto (T, "p_barra",    "codbarra", "codigo_barras", "codbarras", "ean"),
            esq.texto (T, "p_pis_cst",  "codcstpis", "cst_pis", "pis_cst_saida", "pis_codigo_saida"),
            esq.numero(T, "p_pis_aliq", "aliqpis", "aliquota_pis", "pis_saida_aliquota", "aliq_pis"),
            esq.texto (T, "p_cof_cst",  "codcstcofins", "cst_cofins", "cofins_cst_saida", "cofins_codigo_saida"),
            esq.numero(T, "p_cof_aliq", "aliqcofins", "aliquota_cofins", "cofins_saida_aliquota", "aliq_cofins"));

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(T));
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(codigo, nome, datahora_cadastro, preco_custo, preco_compra, " +
                "custo_medio, preco_venda, preco_venda2, preco_venda3, preco_venda4, preco_promocao, " +
                "data_promocaoinicial, data_promocaofinal, estoque, estoque_minimo, local, peso_bruto, peso_liquido, " +
                "comissao, pode_balanca, pode_fracionado, trib_genero, trib_icmsaliqsaida, trib_pissaida, " +
                "trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, origem_produto, referencia, " +
                "codigo_barras, id_categoria, id_subcategoria, id_fornecedor, id_fabricante, id_cst, id_cfop, " +
                "id_ncm, id_cest, id_unidade, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, " +
                "?, ?, ?, ?, ?, ?, ?, ?, ?, 1)");

            String agora = agora();
            while (rs.next()) {
                String nome = sCol(rs, "p_nome");
                if (nome.isEmpty()) { ign++; continue; }

                String codigoStr = sCol(rs, "p_codigo");
                int codigo = numVal(codigoStr);

                String grupoNome = grupoToNome.get(iCol(rs, "p_grupo"));
                Integer idCat = grupoNome != null ? catToId.get(grupoNome.toUpperCase()) : null;
                String subNome = subgrToNome.get(iCol(rs, "p_subgrupo"));
                Integer idSub = subNome != null ? subToId.get(subNome.toUpperCase()) : null;
                String marcaNome = marcaToNome.get(iCol(rs, "p_marca"));
                Integer idFab = marcaNome != null ? fabToId.get(marcaNome.toUpperCase()) : null;
                Integer idForn = mapaForn.get(iCol(rs, "p_forn"));

                String ncm = digits(sCol(rs, "p_ncm"));
                Integer idNcm = (ncm.length() == 8 && numVal(ncm) > 0) ? ncmToId.get(ncm) : null;
                String cest = digits(sCol(rs, "p_cest"));
                Integer idCest = (cest.length() == 7 && numVal(cest) > 0) ? cestToId.get(cest) : null;
                String tribGenero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                String un = WlUnidadeStep.limparUnidade(sCol(rs, "p_unidade"));
                Integer idUnid = un.isEmpty() ? null : unidToId.get(fit(un, 6).toUpperCase());

                Integer idCst = resolverCst(simples, sCol(rs, "p_cst"), sCol(rs, "p_csosn"));
                Integer idCfop = idCst == null ? null : Integer.valueOf(cfopDe(simples, sCol(rs, "p_cst"), sCol(rs, "p_csosn")));

                // C000100 manda; sem ela, o saldo que estiver no próprio produto.
                Double estObj = estoquePorProd.get(codigo);
                double est = estObj != null ? estObj : dCol(rs, "p_estoque");
                if (est < 0) est = 0;

                // Código de barras maior que o campo do destino não é código de barras: nessas
                // bases é referência interna digitada no lugar errado. Vai para referencia.
                String barra = sCol(rs, "p_barra");
                String referencia = sCol(rs, "p_referencia");
                if (barra.length() > 14) { referencia = barra; barra = ""; }
                // Barra igual ao próprio código (ignorando zeros) é preenchimento automático do
                // PDV, não um EAN — entraria no LC como duplicidade.
                if (!barra.isEmpty() && semZeros(barra).equals(semZeros(codigoStr))) barra = "";

                boolean balanca = iCol(rs, "p_balanca") == 1 || "S".equalsIgnoreCase(sCol(rs, "p_balanca"));

                Date dCad = safeGetDate(rs, "p_cadastro");
                Date dPromI = safeGetDate(rs, "p_promo_i");
                Date dPromF = safeGetDate(rs, "p_promo_f");

                try {
                    pst.setString(1, fit(codigoStr, 50));
                    pst.setString(2, fit(nome, 250));
                    pst.setString(3, dCad != null ? dCad.toString() : agora);
                    pst.setDouble(4, dCol(rs, "p_custo"));
                    pst.setDouble(5, dCol(rs, "p_compra"));
                    pst.setDouble(6, dCol(rs, "p_custo_med"));
                    pst.setDouble(7, dCol(rs, "p_venda"));
                    pst.setDouble(8, dCol(rs, "pv2"));
                    pst.setDouble(9, dCol(rs, "pv3"));
                    pst.setDouble(10, dCol(rs, "pv4"));
                    pst.setDouble(11, dCol(rs, "p_promo"));
                    if (dPromI != null) pst.setDate(12, dPromI); else pst.setNull(12, Types.DATE);
                    if (dPromF != null) pst.setDate(13, dPromF); else pst.setNull(13, Types.DATE);
                    pst.setDouble(14, est);
                    pst.setDouble(15, dCol(rs, "p_est_min"));
                    pst.setString(16, fit(sCol(rs, "p_local"), 80));
                    pst.setDouble(17, dCol(rs, "p_peso"));
                    pst.setDouble(18, dCol(rs, "p_peso_liq"));
                    pst.setDouble(19, dCol(rs, "p_comissao"));
                    pst.setString(20, balanca ? "S" : "N");
                    pst.setString(21, balanca ? "S" : "N");   // item de balança é fracionado
                    pst.setString(22, tribGenero);
                    pst.setDouble(23, dCol(rs, "p_aliquota"));
                    pst.setString(24, fit(cstFiscal(sCol(rs, "p_pis_cst")), 2));
                    pst.setDouble(25, dCol(rs, "p_pis_aliq"));
                    pst.setString(26, fit(cstFiscal(sCol(rs, "p_cof_cst")), 2));
                    pst.setDouble(27, dCol(rs, "p_cof_aliq"));
                    pst.setString(28, fit(origem(sCol(rs, "p_origem")), 1));
                    pst.setString(29, fit(referencia, 50));
                    pst.setString(30, fit(barra, 15));
                    setIntOrNull(pst, 31, idCat);
                    setIntOrNull(pst, 32, idSub);
                    setIntOrNull(pst, 33, idForn);
                    setIntOrNull(pst, 34, idFab);
                    setIntOrNull(pst, 35, idCst);
                    setIntOrNull(pst, 36, idCfop);
                    setIntOrNull(pst, 37, idNcm);
                    setIntOrNull(pst, 38, idCest);
                    setIntOrNull(pst, 39, idUnid);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException ex) {
                    err++; guardarAmostraErro(ctx, "produto cod=" + codigoStr + " → " + ex.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException e2) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000025 (PRODUTO): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    // ── Tributação ───────────────────────────────────────────────────────────

    /** Código tributário efetivo do produto, já pelo regime. */
    static String codigoTributario(boolean simples, String cst, String csosn) {
        if (simples) return normalizarCsosn(csosn);
        String c = s(cst);
        // O campo da origem traz o CST com o dígito de origem na frente (ex.: '000' = origem 0,
        // CST 00). O que interessa ao destino são os dois últimos.
        if (c.length() >= 3) return c.substring(1, 3);
        if (c.length() == 2) return c;
        return "00";
    }

    /**
     * CSOSN da origem no vocabulário do destino. Os valores traduzidos são os que o script
     * legado corrige um a um: 0 e vazio caem no 102 (tributada sem crédito, o caso comum),
     * 60 e 5405 viram 500 (substituído), 41 vira 400 (não tributada).
     */
    static String normalizarCsosn(String csosn) {
        String c = digits(s(csosn));
        if (c.isEmpty() || numVal(c) == 0) return "102";
        if (c.equals("60") || c.equals("5405")) return "500";
        if (c.equals("41")) return "400";
        return c;
    }

    /** CFOP 355 quando o ICMS já foi cobrado por substituição tributária; senão 289. */
    static int cfopDe(boolean simples, String cst, String csosn) {
        String cod = codigoTributario(simples, cst, csosn);
        boolean st = simples ? CST_ST_SIMPLES.equals(cod) : CST_ST_NORMAL.equals(cod);
        return st ? CFOP_ST : CFOP_PADRAO;
    }

    private Integer resolverCst(boolean simples, String cst, String csosn) {
        String tabela = simples ? "B" : "A";
        return cstPorCodigo.get(tabela + "|" + codigoTributario(simples, cst, csosn));
    }

    /** CST de PIS/COFINS: dois dígitos; vazio/inválido vira '07' (isenta), como no script. */
    static String cstFiscal(String v) {
        String d = digits(v);
        if (d.length() == 1) d = "0" + d;
        return d.length() == 2 ? d : "07";
    }

    /** Origem da mercadoria: um dígito; vazio vira '0' (nacional). */
    static String origem(String v) {
        String d = digits(v);
        return d.isEmpty() ? "0" : d.substring(0, 1);
    }

    // ── Escada de preços ─────────────────────────────────────────────────────

    /** As colunas de preço extra que ESTA base tem, na ordem de prioridade. */
    static List<String> escadaDisponivel(EsquemaWhitelabel esq) {
        List<String> out = new ArrayList<String>();
        for (String c : ESCADA_PRECOS) {
            if (esq.tem(EsquemaWhitelabel.T_PRODUTO, c) && !out.contains(c)) out.add(c);
        }
        return out;
    }

    /** Candidatos para o n-ésimo degrau; vazio quando a base não tem tantos preços. */
    private static String[] escadaEm(List<String> escada, int i) {
        return i < escada.size() ? new String[]{ escada.get(i) } : new String[0];
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    /** Sem zeros à esquerda, para comparar código com código de barras. */
    static String semZeros(String v) {
        String d = s(v).replaceFirst("^0+", "");
        return d.isEmpty() ? "0" : d;
    }

    private static void loadStrInt(Connection c, String sql, Map<String, Integer> dest, boolean upperKey)
            throws SQLException {
        Statement st = c.createStatement();
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            String k = s(rs.getString(1));
            if (upperKey) k = k.toUpperCase();
            if (!k.isEmpty()) dest.put(k, rs.getInt(2));
        }
        close(rs); close(st);
    }

    /**
     * Carrega código→nome de uma tabela de cadastro da origem.
     * O código é lido como texto e normalizado com {@code numVal} — nessas bases ele é VARCHAR
     * e pode vir vazio, e a mesma normalização é usada do outro lado do lookup.
     */
    private static void carregarNomes(Connection fb, String tabela, EsquemaWhitelabel esq,
                                      Map<Integer, String> dest, String[] candCod, String[] candNome)
            throws SQLException {
        String sel = EsquemaWhitelabel.lista(
            esq.texto(tabela, "k_cod", candCod),
            esq.texto(tabela, "k_nome", candNome));
        Statement st = fb.createStatement();
        ResultSet rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(tabela));
        while (rs.next()) dest.put(numVal(rs.getString("k_cod")), s(rs.getString("k_nome")));
        close(rs); close(st);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}
