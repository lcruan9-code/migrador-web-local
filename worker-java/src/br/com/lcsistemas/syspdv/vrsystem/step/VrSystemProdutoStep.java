package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * E-Trade/VR System (SQL Server dbo.Produto) → lc_sistemas.produto
 *
 * <p><b>Preço de venda.</b> Não vem do cadastro: a {@code Produto.Preco1} está ZERADA nas
 * bases do E-TRADE — o preço mora na tabela <b>ProdutoPreco</b>, uma linha por produto (e por
 * filial, quando a instalação tem mais de uma). O nome das colunas muda de versão para versão,
 * então a tabela é sondada em execução (ver {@code carregarPrecos}); sem ela, vale o que
 * estiver na Produto, que é o comportamento antigo. <b>O custo tem o mesmo problema</b>: a
 * {@code Produto.Custo1} vem zerada em 10.741 dos 14.469 produtos, e o valor está na mesma
 * ProdutoPreco, na tabela de preço marcada como de custo.
 * Estoque de Estoque_Atual (Filial=1). FKs por GUID/código resolvidas pelos mapas dos
 * steps anteriores. CST derivado de ClasseImposto.Nome + regime (id_cfop 355=ST / 289=normal);
 * o GrupoTributacaoStep (genérico, ao final) monta a tributação a partir de id_cst/id_cfop.
 */
@SuppressWarnings("unchecked")
public class VrSystemProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer>  mNcm  = ctx.getMapaNcm();
        Map<String, Integer>  mFab  = mapaStr(ctx, "vrMapaFabricante");
        Map<Integer, Integer> mCat  = mapaInt(ctx, "vrMapaCategoria");
        Map<Integer, Integer> mSub  = mapaInt(ctx, "vrMapaSubcategoria");
        Map<String, Integer>  mCest = mapaStr(ctx, "vrMapaCest");
        Map<Long, Integer>    mForn = (Map<Long, Integer>) ctx.get("vrMapaFornecedor");
        if (mForn == null) mForn = new HashMap<>();

        Map<String, Integer> mCstCod = carregarCstPorCodigo(my);
        Map<String, String>  mClasse = carregarClasseImposto(ms);     // ClasseImposto.Ide(GUID) → Nome(upper)
        Map<String, Double>  mEstoque = carregarEstoque(ms);          // Produto.Codigo → qtde
        Map<String, Long>    mProdForn = carregarProdutoFornecedor(ms); // Produto.Codigo → Cli_For.Codigo
        Map<String, double[]> mPrecos = carregarPrecos(ms);           // Produto.Codigo → {venda, venda2, venda3}
        Map<String, double[]> mCustos = carregarCustos(ms);           // Produto.Codigo → {custo}
        Map<String, String>  mAdicional = carregarCodigoAdicional(ms);// Produto.Ide → 1º codigo adicional

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT Codigo, Ide, Codigo_EAN, Codigo_EAN_Ordenacao, Codigo_Fabricante1, Nome, "
                + "CAST(NCM AS VARCHAR(20)) AS NCM, " +
                "Fracionado, Inativo, Data_Cadastro, Comissao_Perc, Comissao_Valor, Exportar_Balanca, " +
                "Custo1, Preco1, Preco2, Preco3, Marca, CEST, Classe, Subclasse, ClasseImposto__Ide " +
                "FROM dbo.Produto WHERE LEN(LTRIM(RTRIM(ISNULL(Nome,'')))) >= 1");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, referencia, nome, trib_genero, pode_fracionado, ativo, " +
                "datahora_cadastro, datahora_alteracao, comissao, comissao_valor, pode_balanca, " +
                "id_ncm, estoque, preco_venda, preco_custo, custo_medio, preco_venda2, preco_venda3, " +
                "id_cst, id_cfop, trib_icmsaliqsaida, id_fornecedor, id_categoria, id_subcategoria, id_cest, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            Timestamp agora = new Timestamp(System.currentTimeMillis());
            while (rs.next()) {
                String codigo = s(rs.getString("Codigo")).replace(".", "");
                String nome   = s(rs.getString("Nome"));
                if (nome.isEmpty()) continue;
                // Codigo de barras: o EAN do cadastro, a coluna de ORDENACAO (o mesmo EAN
                // alinhado a direita com '+') e, por ultimo, a tabela de codigos adicionais.
                String ean = primeiroCodigo(rs.getString("Codigo_EAN"),
                                            rs.getString("Codigo_EAN_Ordenacao"),
                                            mAdicional.get(s(rs.getString("Ide"))));
                String ref    = s(rs.getString("Codigo_Fabricante1"));
                String ncm    = s(rs.getString("NCM")).replaceAll("[^0-9]", "");
                if (ncm.length() < 8 && !ncm.isEmpty()) { while (ncm.length() < 8) ncm = "0" + ncm; }
                boolean fracionado = rs.getBoolean("Fracionado");
                boolean inativo    = rs.getBoolean("Inativo");
                Timestamp dataCad  = rs.getTimestamp("Data_Cadastro");
                double comissao    = clamp(rs.getDouble("Comissao_Perc"));
                double comissaoVlr = clamp(rs.getDouble("Comissao_Valor"));
                boolean balanca    = rs.getBoolean("Exportar_Balanca");
                // Custo1 vem zerada em 10.741 dos 14.469: o custo tambem esta na ProdutoPreco,
                // na tabela de preco marcada como de custo.
                double[] precoCusto = mCustos.get(s(rs.getString("Codigo")));
                double custoCadastro = numBR(rs, "Custo1");
                double custo = clamp(custoCadastro > 0 ? custoCadastro
                    : (precoCusto != null ? precoCusto[0] : 0.0));
                // O preço da ProdutoPreco manda; a coluna do cadastro é só a reserva.
                double[] preco = mPrecos.get(s(rs.getString("Codigo")));
                double venda  = clamp(preco != null && preco[0] > 0 ? preco[0] : numBR(rs, "Preco1"));
                double venda2 = clamp(preco != null && preco[1] > 0 ? preco[1] : numBR(rs, "Preco2"));
                double venda3 = clamp(preco != null && preco[2] > 0 ? preco[2] : numBR(rs, "Preco3"));
                String marca  = up(rs.getString("Marca"));
                String cestId = up(rs.getString("CEST"));
                int    classe = rs.getInt("Classe");
                int    subcl  = rs.getInt("Subclasse");
                String classImp = up(rs.getString("ClasseImposto__Ide"));

                // ── CST por ClasseImposto + regime ──
                String classeNome = mClasse.get(classImp);
                String cstCod; boolean stTrib = false; double icms = 0;
                if (classeNome != null && classeNome.contains("SUBSTITU")) { cstCod = simples ? "500" : "60"; stTrib = true; }
                else if (classeNome != null && classeNome.contains("ISENT"))  { cstCod = simples ? "300" : "40"; }
                else { cstCod = simples ? "102" : "00"; icms = simples ? 0 : 13; }   // Tributado (default)
                Integer idCst  = mCstCod.get(cstCod);
                int     idCfop = stTrib ? 355 : 289;

                Double estoque = mEstoque.get(s(rs.getString("Codigo")));
                Long cliForCod = mProdForn.get(s(rs.getString("Codigo")));
                Integer idForn = cliForCod != null ? mForn.get(cliForCod) : null;

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(ean, 15));
                    pst.setString(3, fit(ref, 30));
                    pst.setString(4, fit(nome, 120));
                    pst.setString(5, "");
                    pst.setString(6, fracionado ? "S" : "N");
                    pst.setInt(7, inativo ? 0 : 1);
                    if (dataCad != null) pst.setTimestamp(8, dataCad); else pst.setTimestamp(8, agora);
                    pst.setTimestamp(9, agora);
                    pst.setDouble(10, comissao);
                    pst.setDouble(11, comissaoVlr);
                    pst.setString(12, balanca ? "S" : "N");
                    setIntOrNull(pst, 13, (ncm.length() == 8) ? mNcm.get(ncm) : null);
                    pst.setDouble(14, estoque != null ? clamp(estoque) : 0);
                    pst.setDouble(15, venda);
                    pst.setDouble(16, custo);
                    pst.setDouble(17, custo);
                    pst.setDouble(18, venda2);
                    pst.setDouble(19, venda3);
                    setIntOrNull(pst, 20, idCst);
                    pst.setInt(21, idCfop);
                    pst.setDouble(22, icms);
                    setIntOrNull(pst, 23, idForn);
                    setIntOrNull(pst, 24, classe != 0 ? mCat.get(classe) : null);
                    setIntOrNull(pst, 25, subcl  != 0 ? mSub.get(subcl)  : null);
                    setIntOrNull(pst, 26, cestId.isEmpty() ? null : mCest.get(cestId));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[VrSystemProdutoStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    // ── lookups auxiliares ────────────────────────────────────────────────────

    private static Map<String, Integer> carregarCstPorCodigo(Connection my) {
        Map<String, Integer> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario FROM lc_sistemas.cst");
            while (rs.next()) { String c = rs.getString(2); if (c != null) m.put(c.trim(), rs.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[VrSystemProdutoStep] cst: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    private static Map<String, String> carregarClasseImposto(Connection ms) {
        Map<String, String> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT Ide, Nome FROM dbo.ClasseImposto");
            while (rs.next()) {
                String ide = rs.getString(1), nome = rs.getString(2);
                if (ide != null && nome != null) m.put(ide.trim().toUpperCase(), nome.trim().toUpperCase());
            }
        } catch (SQLException e) { LOG.warning("[VrSystemProdutoStep] classeimposto: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    /** A filial do E-TRADE que o migrador entrega — a mesma do estoque e das contas. */
    private static final int FILIAL = 1;

    private static Map<String, Double> carregarEstoque(Connection ms) {
        Map<String, Double> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT Produto, Qtde FROM dbo.Estoque_Atual WHERE Filial = " + FILIAL + " AND Produto IS NOT NULL");
            while (rs.next()) { String p = rs.getString(1); if (p != null) m.put(p.trim(), rs.getDouble(2)); }
        } catch (SQLException e) { LOG.warning("[VrSystemProdutoStep] estoque: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    /**
     * {@code Produto.Codigo → {venda, venda2, venda3}}, lido da <b>ProdutoPreco</b>.
     *
     * <p>É onde o E-TRADE guarda o preço: a {@code Produto.Preco1} vem <b>zerada nos 14.469
     * produtos</b> da base de referência.
     *
     * <p><b>A ProdutoPreco tem mais de uma tabela de preço por produto</b> — na base de
     * referência são duas, "Preco" e "Custo", 28.938 linhas para 14.469 produtos. Pegar
     * "a primeira linha com valor" traria o CUSTO como preço de venda em boa parte dos casos.
     * A separação é a flag {@code TabelaPreco.Custo} (0 = venda, 1 = custo); sem essa tabela,
     * o nome dela desempata, e sem nada disso o step volta ao comportamento antigo.
     */
    private Map<String, double[]> carregarPrecos(Connection ms) {
        return carregarProdutoPreco(ms, false);
    }

    /** O mesmo, do lado do custo — vale quando a {@code Produto.Custo1} vem zerada. */
    private Map<String, double[]> carregarCustos(Connection ms) {
        return carregarProdutoPreco(ms, true);
    }

    /**
     * Lê a ProdutoPreco de um dos lados (venda ou custo).
     *
     * <p>Os nomes de coluna são sondados porque mudam entre versões do VR System; os candidatos
     * começam pelos nomes reais da base de referência. O que foi escolhido vai para o log —
     * conferência não pode depender de adivinhação.
     */
    private Map<String, double[]> carregarProdutoPreco(Connection ms, boolean ladoCusto) {
        Map<String, double[]> mapa = new HashMap<>();
        String lado = ladoCusto ? "custo" : "venda";

        String tabela = null;
        Set<String> cols = null;
        for (String cand : new String[]{ "dbo.ProdutoPreco", "dbo.Produto_Preco" }) {
            Set<String> c = probeColumns(ms, cand);
            if (!c.isEmpty()) { tabela = cand; cols = c; break; }
        }
        if (tabela == null) {
            if (!ladoCusto) {
                LOG.warning("[VrSystemProdutoStep] ProdutoPreco nao encontrada — usando o preco do cadastro.");
            }
            return mapa;
        }

        String colProduto = pick(cols, "Produto__Codigo", "Produto_Codigo", "Produto", "Codigo_Produto");
        String colValor   = pick(cols, "Preco", "PrecoVenda", "Preco_Venda", "Preco1", "Valor");
        String colValor2  = pick(cols, "PrecoVenda2", "Preco2", "PrecoAtacado");
        String colValor3  = pick(cols, "PrecoVenda3", "Preco3");
        String colTabela  = pick(cols, "TabelaPreco__Ide", "TabelaPreco_Ide", "TabelaPreco");
        String colFilial  = pick(cols, "Filial__Codigo", "Filial_Codigo", "Filial");

        if (colProduto == null || colValor == null) {
            if (!ladoCusto) {
                LOG.warning("[VrSystemProdutoStep] " + tabela + " sem as colunas esperadas (produto="
                    + colProduto + " valor=" + colValor + ") — usando o cadastro.");
            }
            return mapa;
        }

        String filtro = filtroDaTabelaDePreco(ms, colTabela, ladoCusto);
        if (colTabela != null && filtro == null && ladoCusto) return mapa;

        String sql = "SELECT p." + colProduto + " AS P, p." + colValor + " AS V1, "
            + (colValor2 == null ? "NULL" : "p." + colValor2) + " AS V2, "
            + (colValor3 == null ? "NULL" : "p." + colValor3) + " AS V3 "
            + "FROM " + tabela + " p"
            + (filtro == null ? "" : filtro)
            + (colFilial == null ? "" : (filtro == null ? " WHERE " : " AND ")
                                        + "p." + colFilial + " = " + FILIAL);

        LOG.info("[VrSystemProdutoStep] precos (" + lado + ") de " + tabela + ": produto=" + colProduto
            + " valor=" + colValor
            + (filtro == null ? " | SEM separacao por tabela de preco" : " | lado separado pela TabelaPreco"));

        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                String cod = s(rs.getString("P"));
                if (cod.isEmpty()) continue;
                double[] achado = new double[]{ numBR(rs, "V1"), numBR(rs, "V2"), numBR(rs, "V3") };
                double[] atual = mapa.get(cod);
                if (atual == null || (atual[0] <= 0 && achado[0] > 0)) mapa.put(cod, achado);
            }
        } catch (SQLException e) {
            LOG.warning("[VrSystemProdutoStep] lendo " + tabela + " (" + lado + "): " + e.getMessage());
        } finally { close(rs); close(st); }

        LOG.info("[VrSystemProdutoStep] " + mapa.size() + " produto(s) com " + lado + " em " + tabela + ".");
        return mapa;
    }

    /**
     * O pedaço de {@code JOIN ... WHERE} que restringe a ProdutoPreco ao lado pedido.
     *
     * <p>Devolve {@code null} quando não dá para separar (sem tabela de preço, ou sem coluna que
     * diga qual é qual): aí o chamador lê tudo, como antes.
     */
    private String filtroDaTabelaDePreco(Connection ms, String colTabela, boolean ladoCusto) {
        if (colTabela == null) return null;
        Set<String> cols = probeColumns(ms, "dbo.TabelaPreco");
        if (cols.isEmpty()) return null;

        String colCusto = pick(cols, "Custo");
        String colNome  = pick(cols, "Nome", "Descricao");
        String chave    = pick(cols, "Ide", "Id");
        if (chave == null) return null;

        if (colCusto != null) {
            return " JOIN dbo.TabelaPreco t ON t." + chave + " = p." + colTabela
                 + " WHERE ISNULL(t." + colCusto + ", 0) " + (ladoCusto ? "<> 0" : "= 0");
        }
        if (colNome != null) {
            return " JOIN dbo.TabelaPreco t ON t." + chave + " = p." + colTabela
                 + " WHERE UPPER(t." + colNome + ") " + (ladoCusto ? "LIKE '%CUSTO%'" : "NOT LIKE '%CUSTO%'");
        }
        return null;
    }

    /**
     * {@code Produto.Ide → primeiro código adicional}, da <b>ProdutoCodigoAdicional</b>.
     *
     * <p>É a terceira fonte de código de barras, e nem toda instalação do E-TRADE tem essa
     * tabela — por isso ela é sondada, e a ausência não muda nada. Na base de referência são
     * 5.378 códigos para 5.360 produtos (só 14 têm mais de um, o caso de grade), e 244 deles
     * pertencem a produto sem EAN e sem ordenação: sem esta tabela, esses ficariam sem código.
     *
     * <p>O {@code Status} NÃO entra como filtro: as 433 linhas com {@code Status = -1} são
     * justamente as que repetem o EAN do próprio produto — é a marca do código principal, não
     * de exclusão.
     */
    private Map<String, String> carregarCodigoAdicional(Connection ms) {
        Map<String, String> mapa = new HashMap<>();
        Set<String> cols = probeColumns(ms, "dbo.ProdutoCodigoAdicional");
        if (cols.isEmpty()) {
            LOG.info("[VrSystemProdutoStep] esta versao nao tem ProdutoCodigoAdicional.");
            return mapa;
        }
        String colProduto = pick(cols, "Produto__Ide", "Produto_Ide", "Produto__Codigo", "Produto");
        String colCodigo  = pick(cols, "CodigoAdicional", "Codigo_Adicional", "Codigo");
        if (colProduto == null || colCodigo == null) {
            LOG.warning("[VrSystemProdutoStep] ProdutoCodigoAdicional sem as colunas esperadas (produto="
                + colProduto + " codigo=" + colCodigo + ").");
            return mapa;
        }

        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT " + colProduto + " AS P, " + colCodigo + " AS C "
                + "FROM dbo.ProdutoCodigoAdicional");
            while (rs.next()) {
                String prod = s(rs.getString("P"));
                String cod  = somenteDigitos(rs.getString("C"));
                if (prod.isEmpty() || cod.isEmpty()) continue;
                if (!mapa.containsKey(prod)) mapa.put(prod, cod);
            }
        } catch (SQLException e) {
            LOG.warning("[VrSystemProdutoStep] lendo ProdutoCodigoAdicional: " + e.getMessage());
        } finally { close(rs); close(st); }

        LOG.info("[VrSystemProdutoStep] " + mapa.size() + " produto(s) com codigo adicional.");
        return mapa;
    }

    /** O primeiro dos candidatos que seja um código de barras de verdade. */
    static String primeiroCodigo(String... candidatos) {
        for (String c : candidatos) {
            String so = somenteDigitos(c);
            if (!so.isEmpty()) return so;
        }
        return "";
    }

    /**
     * Só os dígitos — vazio quando não sobra nada.
     *
     * <p>A {@code Codigo_EAN_Ordenacao} é o EAN alinhado à direita com o caractere de
     * preenchimento até 30 posições, e produto sem código fica com a coluna inteira de
     * enchimento. Limpar isso é o que devolve o código de barras de 4.593 produtos que hoje
     * chegam ao LC sem nenhum.
     */
    static String somenteDigitos(String v) {
        if (v == null) return "";
        return v.replaceAll("[^0-9]", "");
    }

    private static Map<String, Long> carregarProdutoFornecedor(Connection ms) {
        Map<String, Long> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT Produto__Codigo, Cli_For__Codigo FROM dbo.Produto_Fornecedores WHERE Produto__Codigo IS NOT NULL");
            while (rs.next()) { String p = rs.getString(1); if (p != null) m.putIfAbsent(p.trim(), rs.getLong(2)); }
        } catch (SQLException e) { LOG.warning("[VrSystemProdutoStep] produto_fornecedores: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String k) {
        Map<Integer, Integer> m = ctx.get(k); return m != null ? m : new HashMap<Integer, Integer>();
    }
    private static Map<String, Integer> mapaStr(MigracaoContext ctx, String k) {
        Map<String, Integer> m = ctx.get(k); return m != null ? m : new HashMap<String, Integer>();
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }
    private static String up(String v) { return v != null ? v.trim().toUpperCase() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback VrSystemProdutoStep");
    }
}
