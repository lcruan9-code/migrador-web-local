package br.com.lcsistemas.syspdv.torontoweb.step;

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
 * TORONTO WEB (MySQL {@code produto}) → {@code lc_sistemas.produto}.
 *
 * <p>MEDIDO em 16/12/2026 na base do cliente: <b>1.079 produtos, todos ativos</b>
 * ({@code Desativado} é NULL em 1.075 e 0 em 4; não há nenhum com 1).
 *
 * <h3>As quatro armadilhas desta origem</h3>
 *
 * <p><b>1. O literal de "sem código de barras" é {@code SEM GTIN}.</b> O script do setor
 * procura {@code 'SEM GETIN'} — com E a mais — e por isso nunca casa. MEDIDO:
 * {@code SEM GTIN} em 116 produtos, {@code SEM GETIN} em ZERO. Ver {@link TorontoUtil}.
 *
 * <p><b>2. {@code IDProduto} parece a chave e não é.</b> É NULL nos 1.079. Quem liga o
 * estoque ao produto é {@code produtoestoque.IDProduto = produto.codigo} — texto contra
 * texto, não o id.
 *
 * <p><b>3. O preço de venda é {@code produto.valorUnitario}, não {@code produtoprecobase}.</b>
 * PROVADO em 16/12/2026 contra o relatório de estoque impresso que o cliente enviou: nos
 * quatro produtos que dá para cruzar (CAIXA TERM R$ 200, INSETIC R$ 59, TINTA SPRAY R$ 30
 * e R$ 30) o {@code valorUnitario} bate exatamente e o {@code vPrecoBase} está ZERADO,
 * apesar de a {@code produtoprecobase} ter 1.003 linhas.
 *
 * <p><b>4. A origem não tem tributação de ICMS.</b> Não há coluna de CST/CSOSN no produto —
 * só {@code cst_pis} e {@code cst_cofins}. Por isso o CST sai do <b>REGIME que o operador
 * escolheu no portal</b> (contrato, seção 5), nunca de heurística: SIMPLES usa o CSOSN 102
 * da tabela B, NORMAL usa o CST 00 da tabela A.
 *
 * <h3>Decisões do operador (16/12/2026)</h3>
 * <ul>
 *   <li><b>Categoria, subcategoria e fabricante ficam no padrão do destino.</b> A origem
 *       não categoriza: {@code categorias} tem 0 linhas, {@code grupos} 1 (nenhum produto
 *       usa), {@code subgrupos} 3 (1 produto) e {@code marcas} 1 (1 produto), para 1.079
 *       produtos.</li>
 *   <li><b>Estoque só do local 1</b> ("Estoque Loja (Padrão)"), que tem 998 das 1.026
 *       linhas — é o local do relatório que o cliente mandou.</li>
 *   <li><b>Saldo negativo entra ZERADO.</b> São 44 produtos no local 1.</li>
 * </ul>
 */
public class TorontoProdutoStep extends StepBase {

    /** O valor que o projeto inteiro usa em tipo_produto (SERVICO e' o outro). */
    private static final String TIPO_PRODUTO  = "PRODUTO";
    private static final String ORIGEM_PADRAO = "0";

    /** Linhas de fabrica do LC (contrato secao 2): a origem nao categoriza nada. */
    private static final int ID_CATEGORIA_PADRAO    = 1;
    private static final int ID_SUBCATEGORIA_PADRAO = 1;
    private static final int ID_FABRICANTE_PADRAO   = 1;

    private static final int CFOP_VENDA = 289;

    /** Sem CST na origem: o padrão do regime. */
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO   = "00";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
            "reset AI produto");

        boolean simples = regimeSimples(ctx);
        Map<Integer, Integer> unidades   = mapaInt(ctx, "mapaUnidadeToronto");
        Map<String, Integer>  ncms       = mapaTexto(ctx, "mapaNcmToronto");
        Map<String, Integer>  cests      = mapaTexto(ctx, "mapaCestToronto");
        Map<Integer, Integer> fornecs    = mapaInt(ctx, "mapaFornecedorToronto");

        Integer idCstPadrao;
        Map<Integer, Integer> fornecPorProduto;
        Map<String, Double>   estoques;
        try {
            Map<String, Integer> csts = TorontoUtil.cstsDoRegime(my, simples);
            idCstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
            fornecPorProduto = carregarFornecedorDoProduto(or, fornecs);
            estoques = carregarEstoqueDoLocal(or);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro preparando de-paras: "
                + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0;
        int semNome = 0, semBarras = 0, zerados = 0, semNcm = 0;
        int balancas = 0, fracionados = 0, comFornecedor = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                // MEDIDO em 16/12/2026: esta origem NAO tem coluna de CST de PIS/COFINS
                // (so' pRetPIS/pRetCOFINS, que sao percentuais de retencao), e o
                // cod_cst_Icms, que existe, esta NULL nos 1.079 produtos. Ou seja: a
                // origem nao tributa nada — quem decide e' o regime do portal.
                "SELECT p.codigo, p.referencia, p.codigoBarras, p.Descricao, p.descAbrev,"
              + " p.valorUnitario, p.valorCusto, p.NCM, p.cest, p.IDUnidade,"
              + " p.GENERO, p.Origem, p.LePeso, p.AceitaFracao, p.Desativado"
              + " FROM produto p WHERE " + TorontoUtil.naoApagado("p"));

            // id_categoria/id_subcategoria/id_fabricante vao na linha de fabrica do LC
            // (id 1): a origem tem as tabelas, mas MEDIDO em 16/12/2026 elas estao vazias
            // ou nulas (categorias 0 linhas, IDGrupo NULL nos 1.079, marcas 1 linha).
            // Decisao do operador: usar os padroes do destino.
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
              + "tipo_produto, codigo, referencia, codigo_barras, nome, descricao,"
              + " datahora_cadastro, datahora_alteracao,"
              + " preco_venda, preco_custo, custo_medio, preco_compra,"
              + " estoque, estoque_minimo, origem_produto, trib_genero,"
              + " pode_balanca, pode_fracionado,"
              + " trib_pissaida, trib_cofinssaida,"
              + " id_cst, id_cfop, id_ncm, id_cest, id_unidade, id_fornecedor,"
              + " id_categoria, id_subcategoria, id_fabricante, ativo, id_empresa)"
              + " VALUES ('" + TIPO_PRODUTO + "',?,?,?,?,?,"
              + "CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,"
              + "?,?,?,?,"
              + "?,0,?,?,"
              + "?,?,"
              + "?,?,"
              + "?," + CFOP_VENDA + ",?,?,?,?,"
              + ID_CATEGORIA_PADRAO + "," + ID_SUBCATEGORIA_PADRAO + ","
              + ID_FABRICANTE_PADRAO + ",?," + ID_EMPRESA + ")");

            while (rs.next()) {
                String codigo = TorontoUtil.s(rs.getString("codigo"));
                String nome   = TorontoUtil.s(rs.getString("Descricao")).toUpperCase();
                if (nome.isEmpty()) { semNome++; ign++; continue; }

                String barras = TorontoUtil.barras(rs.getString("codigoBarras"));
                if (barras.isEmpty()) semBarras++;

                double preco = rs.getDouble("valorUnitario");
                if (rs.wasNull()) preco = 0d;
                if (preco <= 0d) zerados++;

                double custo = rs.getDouble("valorCusto");
                if (rs.wasNull() || custo < 0d) custo = 0d;

                // O saldo vem do local escolhido. O negativo NAO e' zerado aqui: quem zera
                // e' o AjusteGeralStep, no fim, para todos os sistemas (contrato secao 5).
                Double saldo = estoques.get(codigo);
                double estoque = saldo == null ? 0d : saldo.doubleValue();

                String ncm = TorontoUtil.s(rs.getString("NCM"));
                Integer idNcm = ncm.length() == 8 ? ncms.get(ncm) : null;
                if (idNcm == null) semNcm++;

                String cest = TorontoUtil.s(rs.getString("cest"));
                Integer idCest = cest.length() == 7 ? cests.get(cest) : null;

                Integer idUnidade = unidades.get(Integer.valueOf(rs.getInt("IDUnidade")));

                // A origem tem uma referencia propria (1.028 dos 1.079 preenchidas); o
                // codigo nao serve de referencia, sao campos diferentes.
                String referencia = TorontoUtil.s(rs.getString("referencia"));
                // descAbrev quase sempre vazia (1 de 1.079): cai no nome.
                String descricao = TorontoUtil.s(rs.getString("descAbrev"));
                if (descricao.isEmpty()) descricao = nome;

                // GENERO e' o genero da mercadoria, os 2 primeiros digitos do NCM. MEDIDO
                // em 16/12/2026: preenchido nos 1.079 e BATE com o NCM nos 1.079 — e' dado
                // da origem, nao precisa ser derivado.
                String genero = TorontoUtil.s(rs.getString("GENERO"));
                if (genero.length() == 1) genero = "0" + genero;

                // Origem do produto: NULL em 976 e '0' em 103 — nacional em todos.
                String origem = TorontoUtil.s(rs.getString("Origem"));
                if (origem.isEmpty()) origem = ORIGEM_PADRAO;

                boolean balanca    = TorontoUtil.flag(rs, "LePeso");
                boolean fracionado = TorontoUtil.flag(rs, "AceitaFracao");
                if (balanca) balancas++;
                if (fracionado) fracionados++;

                Integer codNum = toIntOrNull(codigo);
                Integer idForn = codNum == null ? null : fornecPorProduto.get(codNum);
                if (idForn != null) comFornecedor++;

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigo, 50));
                    pst.setString(i++, fit(referencia, 50));
                    pst.setString(i++, fit(barras, 15));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(descricao, 250));
                    pst.setDouble(i++, preco);
                    pst.setDouble(i++, custo);   // preco_custo
                    pst.setDouble(i++, custo);   // custo_medio
                    pst.setDouble(i++, custo);   // preco_compra
                    pst.setDouble(i++, estoque);
                    pst.setString(i++, fit(origem, 1));
                    pst.setString(i++, fit(genero, 3));
                    pst.setString(i++, balanca ? "S" : "N");
                    pst.setString(i++, fracionado ? "S" : "N");
                    pst.setString(i++, TorontoUtil.CST_PIS_COFINS_SEM);
                    pst.setString(i++, TorontoUtil.CST_PIS_COFINS_SEM);
                    setIntOuNulo(pst, i++, idCstPadrao);
                    setIntOuNulo(pst, i++, idNcm);
                    setIntOuNulo(pst, i++, idCest);
                    setIntOuNulo(pst, i++, idUnidade);
                    setIntOuNulo(pst, i++, idForn);
                    pst.setString(i++, TorontoUtil.flag(rs, "Desativado") ? "0" : "1");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | inseridos=" + ins + " sem nome=" + semNome
               + " | sem codigo de barras=" + semBarras
               + " preco zerado=" + zerados + " sem NCM=" + semNcm
               + " | com fornecedor=" + comFornecedor
               + " de balanca=" + balancas + " fracionados=" + fracionados);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O saldo do local que o operador escolheu, por {@code produto.codigo}.
     *
     * <p>MEDIDO: 998 das 1.026 linhas estão no local 1; os outros 7 locais têm 4 linhas
     * cada. Somar todos juntaria saldo de depósitos diferentes no mesmo produto — por isso
     * o filtro, e por isso ele é por local e não um SUM() geral.
     */
    private Map<String, Double> carregarEstoqueDoLocal(Connection or) throws SQLException {
        Map<String, Double> m = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT e.IDProduto, SUM(COALESCE(e.QEstoqueAtual,0)) AS saldo"
              + " FROM produtoestoque e"
              + " WHERE e.IDEstoque = " + TorontoUtil.LOCAL_ESTOQUE
              + " GROUP BY e.IDProduto");
            while (rs.next()) {
                String cod = TorontoUtil.s(rs.getString(1));
                if (!cod.isEmpty()) m.put(cod, Double.valueOf(rs.getDouble(2)));
            }
        } finally { close(rs); close(st); }
        return m;
    }

    /** O fornecedor de cada produto, quando a origem liga os dois. MEDIDO: 12 ligações. */
    private Map<Integer, Integer> carregarFornecedorDoProduto(
            Connection or, Map<Integer, Integer> fornecs) throws SQLException {
        Map<Integer, Integer> m = new HashMap<Integer, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            // MEDIDO em 16/12/2026: 1.023 ligacoes para 998 produtos — 974 produtos tem UM
            // fornecedor, 23 tem dois e 1 tem tres. O produto do LC guarda um so', e a
            // origem nao tem data nessa tabela: o criterio possivel e' a ordem de cadastro
            // (sr_recno), e fica o ULTIMO cadastrado, que e' o fornecedor mais recente.
            // O IDProduto daqui e' o produto.codigo, nao o produto.IDProduto (que esta
            // NULL nos 1.079) — mesma pegadinha do produtoestoque.
            rs = st.executeQuery(
                "SELECT pf.IDProduto, pf.IDFonte FROM produtofornecedor pf"
              + " WHERE " + TorontoUtil.naoApagado("pf")
              + " ORDER BY pf.sr_recno");
            while (rs.next()) {
                Integer destino = fornecs.get(Integer.valueOf(rs.getInt(2)));
                if (destino != null) m.put(Integer.valueOf(rs.getInt(1)), destino);
            }
        } finally { close(rs); close(st); }
        return m;
    }

    private static void setIntOuNulo(PreparedStatement pst, int pos, Integer v)
            throws SQLException {
        if (v == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, v.intValue());
    }

    /** O regime vem do portal, nunca de heurística (contrato, seção 5). */
    private static boolean regimeSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
            "rollback TorontoProdutoStep");
    }
}
