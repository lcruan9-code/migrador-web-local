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
 * estiver na Produto, que é o comportamento antigo. Custo e custo médio continuam saindo da
 * {@code Produto.Custo1}.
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

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT Codigo, Codigo_EAN, Codigo_Fabricante1, Nome, CAST(NCM AS VARCHAR(20)) AS NCM, " +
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
                String ean    = s(rs.getString("Codigo_EAN"));
                String ref    = s(rs.getString("Codigo_Fabricante1"));
                String ncm    = s(rs.getString("NCM")).replaceAll("[^0-9]", "");
                if (ncm.length() < 8 && !ncm.isEmpty()) { while (ncm.length() < 8) ncm = "0" + ncm; }
                boolean fracionado = rs.getBoolean("Fracionado");
                boolean inativo    = rs.getBoolean("Inativo");
                Timestamp dataCad  = rs.getTimestamp("Data_Cadastro");
                double comissao    = clamp(rs.getDouble("Comissao_Perc"));
                double comissaoVlr = clamp(rs.getDouble("Comissao_Valor"));
                boolean balanca    = rs.getBoolean("Exportar_Balanca");
                double custo  = clamp(rs.getDouble("Custo1"));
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
     * <p>É onde o E-TRADE guarda o preço de venda; o cadastro do produto vem zerado. O nome das
     * colunas não é o mesmo em todas as versões do VR System, então o schema é sondado e o
     * primeiro candidato existente é usado — o que foi escolhido vai para o log, para a
     * conferência não virar adivinhação. Tabela ausente = mapa vazio, e o step segue com o
     * preço do cadastro, como fazia antes.
     *
     * <p>Quando a tabela separa por filial, vale a filial 1 — a mesma que o resto do E-TRADE
     * usa (estoque e contas).
     */
    private Map<String, double[]> carregarPrecos(Connection ms) {
        Map<String, double[]> mapa = new HashMap<>();

        String tabela = null;
        Set<String> cols = null;
        for (String cand : new String[]{ "dbo.ProdutoPreco", "dbo.Produto_Preco" }) {
            Set<String> c = probeColumns(ms, cand);
            if (!c.isEmpty()) { tabela = cand; cols = c; break; }
        }
        if (tabela == null) {
            LOG.warning("[VrSystemProdutoStep] tabela de precos (ProdutoPreco) nao encontrada — "
                + "usando o preco do cadastro do produto.");
            return mapa;
        }

        String colProduto = pick(cols, "Produto__Codigo", "Produto_Codigo", "Produto", "Codigo_Produto");
        String colVenda   = pick(cols, "PrecoVenda", "Preco_Venda", "Preco1", "Valor_Venda", "Valor", "Preco");
        String colVenda2  = pick(cols, "PrecoVenda2", "Preco_Venda2", "Preco2", "PrecoAtacado", "Preco_Atacado");
        String colVenda3  = pick(cols, "PrecoVenda3", "Preco_Venda3", "Preco3");
        String colFilial  = pick(cols, "Filial__Codigo", "Filial_Codigo", "Filial");

        if (colProduto == null || colVenda == null) {
            LOG.warning("[VrSystemProdutoStep] " + tabela + " existe mas sem as colunas esperadas "
                + "(produto=" + colProduto + " venda=" + colVenda + ") — usando o preco do cadastro.");
            return mapa;
        }
        LOG.info("[VrSystemProdutoStep] precos de " + tabela + ": produto=" + colProduto
            + " venda=" + colVenda + " venda2=" + colVenda2 + " venda3=" + colVenda3
            + (colFilial == null ? "" : " (filial " + FILIAL + " por " + colFilial + ")"));

        String sql = "SELECT " + colProduto + " AS P, " + colVenda + " AS V1, "
            + (colVenda2 == null ? "NULL" : colVenda2) + " AS V2, "
            + (colVenda3 == null ? "NULL" : colVenda3) + " AS V3 FROM " + tabela
            + (colFilial == null ? "" : " WHERE " + colFilial + " = " + FILIAL);

        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                String cod = s(rs.getString("P"));
                if (cod.isEmpty()) continue;
                double[] novoPreco = new double[]{ numBR(rs, "V1"), numBR(rs, "V2"), numBR(rs, "V3") };
                double[] atual = mapa.get(cod);
                // Mais de uma linha para o mesmo produto: fica a que tem preço.
                if (atual == null || (atual[0] <= 0 && novoPreco[0] > 0)) mapa.put(cod, novoPreco);
            }
        } catch (SQLException e) {
            LOG.warning("[VrSystemProdutoStep] lendo " + tabela + ": " + e.getMessage());
        } finally { close(rs); close(st); }

        LOG.info("[VrSystemProdutoStep] " + mapa.size() + " produto(s) com preco em " + tabela + ".");
        return mapa;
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
