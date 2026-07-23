package br.com.lcsistemas.syspdv.esystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ESYSTEM (SQL Server dbo.produto) → lc_sistemas.produto
 *
 * <p>SCRIPT.txt (linhas 214-266): codigo←cdproduto, nome←descricao,
 * codigo_barras←tabela barra (blank se &gt;14), estoque←movest.quant (cdest=1,tipo=1),
 * preco_venda←base, desconto_max←desconto, comissao, referencia←IF(len(barra)&gt;14,barra,tecnica),
 * preco_venda2←precominimo, pode_lote←lote, estoque_minimo←minimo, estoque_max←maximo,
 * preco_custo←custo, trib_pisaliqsaida←pis, trib_cofinsaliqsaida←cofins,
 * trib_genero←substr(classificacao,1,2), preco_compra←IF(precocompra=0,null,precocompra),
 * trib_pissaida←codpis, trib_cofinssaida←codcofins, custo_medio←customedio,
 * preco_venda3←preco3, preco_venda4←preco4, local←localizacao, trib_icmsaliqsaida←vltrib,
 * FKs via mapas, id_cst por REGIME, id_cfop por id_cst destino, id_empresa=1.
 * Correções: preco3/4/precominimo&gt;100000→0; barra trim/remove '-'. Filtro descricao&gt;=1.
 *
 * <p>CST/CFOP (SCRIPT 165-189): SIMPLES→tabela 'B' (cod = vazio?'102': substr(cst,2,3));
 * NORMAL→tabela 'A' (normaliza 0102/0/0101→00, 0500→60, 40/60 mantêm; cod = len3?substr(2,2):cst,
 * vazio→'00'). id_cfop = id_cst(destino) 10|22 → 355, senão 289.
 */
@SuppressWarnings("unchecked")
public class EsystemProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaForn = mapa(ctx, "mapaFornecedorEsystem");
        Map<String, Integer> mapaUni  = mapa(ctx, "mapaUnidadeEsystem");
        Map<String, Integer> mapaCat  = mapa(ctx, "mapaCategoriaEsystem");
        Map<String, Integer> mapaFab  = mapa(ctx, "mapaFabricanteEsystem");
        Map<String, Integer> mapaNcm  = mapa(ctx, "mapaNcmEsystem");
        Map<String, Integer> mapaCest = mapa(ctx, "mapaCestEsystem");
        Map<String, Integer> mapaCstA = mapa(ctx, "mapaCstA");
        Map<String, Integer> mapaCstB = mapa(ctx, "mapaCstB");

        Map<String, String> mapaBarras  = carregarBarras(ms);
        Map<String, Double> mapaEstoque = carregarEstoque(ms);
        Map<String, String> mapaFig     = carregarFiguras(ms);   // codfig → CST da figura tributária

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(cdproduto AS VARCHAR(30)) AS cdproduto, descricao, tecnica, " +
                "base, desconto, comissao, precominimo, lote, minimo, maximo, custo, " +
                "pis, cofins, CAST(classificacao AS VARCHAR(30)) AS classificacao, precocompra, " +
                "codpis, codcofins, customedio, preco3, preco4, localizacao, vltrib, " +
                "CAST(cdfab AS VARCHAR(30)) AS cdfab, CAST(unvenda AS VARCHAR(30)) AS unvenda, " +
                "CAST(cdcat AS VARCHAR(30)) AS cdcat, marca, CAST(cst AS VARCHAR(10)) AS cst, " +
                "CAST(codfig AS VARCHAR(10)) AS codfig, " +
                "CAST(cest AS VARCHAR(20)) AS cest " +
                "FROM dbo.produto WHERE LEN(LTRIM(RTRIM(ISNULL(descricao,'')))) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, nome, codigo_barras, estoque, preco_venda, desconto_max, comissao, referencia, " +
                "preco_venda2, pode_lote, estoque_minimo, estoque_max, preco_custo, " +
                "trib_pisaliqsaida, trib_cofinsaliqsaida, trib_genero, preco_compra, " +
                "trib_pissaida, trib_cofinssaida, custo_medio, preco_venda3, preco_venda4, local, " +
                "trib_icmsaliqsaida, id_fornecedor, id_unidade, id_categoria, id_fabricante, " +
                "id_ncm, id_cst, id_cfop, id_cest, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,1)");

            while (rs.next()) {
                String cdproduto = s(rs.getString("cdproduto"));
                String nome = s(rs.getString("descricao"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String tecnica = s(rs.getString("tecnica"));
                double base = clamp(rs.getDouble("base"));
                double desconto = clamp(rs.getDouble("desconto"));
                double comissao = clamp(rs.getDouble("comissao"));
                double precominimo = clamp(rs.getDouble("precominimo"));
                String lote = s(rs.getString("lote"));
                double minimo = clamp(rs.getDouble("minimo"));
                double maximo = clamp(rs.getDouble("maximo"));
                double custo = clamp(rs.getDouble("custo"));
                double pis = clamp(rs.getDouble("pis"));
                double cofins = clamp(rs.getDouble("cofins"));
                String classificacao = s(rs.getString("classificacao"));
                double precocompra = clamp(rs.getDouble("precocompra"));
                String codpis = s(rs.getString("codpis"));
                String codcofins = s(rs.getString("codcofins"));
                double customedio = clamp(rs.getDouble("customedio"));
                double preco3 = clamp(rs.getDouble("preco3"));
                double preco4 = clamp(rs.getDouble("preco4"));
                String localizacao = s(rs.getString("localizacao"));
                // vltrib (ICMS da origem) IGNORADO — cliente não tem alíquota nesta versão (força 0)
                String cdfab = s(rs.getString("cdfab"));
                String unvenda = s(rs.getString("unvenda"));
                String cdcat = s(rs.getString("cdcat"));
                String marca = EsystemFabricanteStep.limpar(rs.getString("marca")).toUpperCase();
                String cst = s(rs.getString("cst"));
                String codfig = limpaCodfig(rs.getString("codfig"));
                // CST vem da FIGURA TRIBUTÁRIA (produto.codfig → CABFIGTRIBUTARIA), não do produto.cst.
                // Ex.: figura "VENDA NAO TRIBUTADA 0500" → 0500 → CST 500. Fallback: produto.cst.
                String cstFig = mapaFig.get(codfig);
                String cstSource = (cstFig != null && !cstFig.isEmpty()) ? cstFig : cst;
                String cest = s(rs.getString("cest")).replaceAll("[^0-9]", "");

                // correções de valores (SCRIPT 250-252)
                if (preco3 > 100000) preco3 = 0;
                if (preco4 > 100000) preco4 = 0;
                if (precominimo > 100000) precominimo = 0;

                // código de barras (tabela barra; trim/remove '-')
                String barra = mapaBarras.get(cdproduto);
                barra = barra == null ? "" : barra.trim().replace("-", "");
                boolean barraLonga = barra.length() > 14;
                String codigoBarras = barraLonga ? "" : barra;
                String referencia = barraLonga ? barra : tecnica;

                double estoque = 0.0;
                Double est = mapaEstoque.get(cdproduto);
                if (est != null) estoque = clamp(est);

                String genero = classificacao.length() >= 2 ? classificacao.substring(0, 2) : "";
                String poloteSN = parseSN(lote);

                Integer idForn = mapaForn.get(cdfab);
                Integer idUni  = mapaUni.get(unvenda);
                Integer idCat  = mapaCat.get(cdcat);
                Integer idFab  = mapaFab.get(marca);
                Integer idNcm  = mapaNcm.get(EsystemNcmStep.limpar(classificacao));
                Integer idCest = cest.length() == 7 ? mapaCest.get(cest) : null;
                Integer idCst  = resolverCst(cstSource, simples, mapaCstA, mapaCstB);
                int idCfop = (idCst != null && (idCst == 10 || idCst == 22)) ? 355 : 289;

                try {
                    pst.setString(1, fit(cdproduto, 50));
                    pst.setString(2, fit(nome, 250));
                    pst.setString(3, fit(codigoBarras, 15));
                    pst.setDouble(4, estoque);
                    pst.setDouble(5, base);
                    pst.setDouble(6, desconto);
                    pst.setDouble(7, comissao);
                    pst.setString(8, fit(referencia, 50));
                    pst.setDouble(9, precominimo);
                    pst.setString(10, poloteSN);
                    pst.setDouble(11, minimo);
                    pst.setDouble(12, maximo);
                    pst.setDouble(13, custo);
                    pst.setDouble(14, pis);
                    pst.setDouble(15, cofins);
                    pst.setString(16, fit(genero, 3));
                    if (precocompra == 0) pst.setNull(17, Types.DOUBLE); else pst.setDouble(17, precocompra);
                    pst.setString(18, fit(codpis, 3));
                    pst.setString(19, fit(codcofins, 3));
                    pst.setDouble(20, customedio);
                    pst.setDouble(21, preco3);
                    pst.setDouble(22, preco4);
                    pst.setString(23, fit(localizacao, 45));
                    pst.setDouble(24, 0.0);   // trib_icmsaliqsaida: cliente NÃO tem alíquota de ICMS nesta versão → força 0
                    setIntOrNull(pst, 25, idForn);
                    setIntOrNull(pst, 26, idUni);
                    setIntOrNull(pst, 27, idCat);
                    setIntOrNull(pst, 28, idFab);
                    setIntOrNull(pst, 29, idNcm);
                    setIntOrNull(pst, 30, idCst);
                    pst.setInt(31, idCfop);
                    setIntOrNull(pst, 32, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EsystemProdutoStep] cdproduto=" + cdproduto + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cdproduto=" + cdproduto + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** dbo.barra: cdproduto → primeiro código de barras. */
    private Map<String, String> carregarBarras(Connection ms) {
        Map<String, String> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CAST(cdproduto AS VARCHAR(30)) idp, CAST(barra AS VARCHAR(45)) b " +
                "FROM dbo.barra WHERE barra IS NOT NULL");
            while (rs.next()) {
                String b = rs.getString("b");
                if (b == null) continue;
                b = b.trim();
                if (b.isEmpty()) continue;
                m.putIfAbsent(s(rs.getString("idp")), b);
            }
        } catch (SQLException e) { LOG.warning("[EsystemProdutoStep] carregarBarras: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    /**
     * dbo.CABFIGTRIBUTARIA: codfig → código CST extraído da descrição da figura tributária.
     * Ex.: "VENDA TRIBUTADA 0102" → "0102"; "VENDA NAO TRIBUTADA 0500" → "0500".
     */
    private Map<String, String> carregarFiguras(Connection ms) {
        Map<String, String> m = new HashMap<>();
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("(\\d{3,4})\\s*$");
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CAST(codfig AS VARCHAR(10)) codfig, descricao FROM dbo.CABFIGTRIBUTARIA");
            while (rs.next()) {
                String cf = limpaCodfig(rs.getString("codfig"));
                String desc = s(rs.getString("descricao"));
                java.util.regex.Matcher mt = p.matcher(desc);
                if (!cf.isEmpty() && mt.find()) m.put(cf, mt.group(1));
            }
        } catch (SQLException e) { LOG.warning("[EsystemProdutoStep] carregarFiguras: " + e.getMessage()); }
        finally { close(rs); close(st); }
        LOG.info("[EsystemProdutoStep] figuras tributarias: " + m.size());
        return m;
    }
    /** Normaliza codfig (remove ".0" de float). */
    private static String limpaCodfig(String v) { return v == null ? "" : v.trim().replaceAll("\\.0+$", ""); }

    /** dbo.movest (cdest=1, tipo=1): cdprod → SUM(quant). */
    private Map<String, Double> carregarEstoque(Connection ms) {
        Map<String, Double> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CAST(cdprod AS VARCHAR(30)) idp, SUM(quant) q FROM dbo.movest " +
                "WHERE cdest = 1 AND tipo = 1 GROUP BY cdprod");
            while (rs.next()) m.put(s(rs.getString("idp")), rs.getDouble("q"));
        } catch (SQLException e) { LOG.warning("[EsystemProdutoStep] carregarEstoque: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    // ── CST por regime (espelha o SCRIPT) ──
    private static Integer resolverCst(String cstRaw, boolean simples,
                                       Map<String, Integer> mapaCstA, Map<String, Integer> mapaCstB) {
        String cst = cstRaw == null ? "" : cstRaw.trim();
        if (simples) {
            String cod = cst.isEmpty() ? "102" : sub(cst, 2, 3);   // "0400"->"400","0102"->"102"
            return mapaCstB.get(cod);
        }
        String n = normalizarNormal(cst);
        String cod = n.isEmpty() ? "00" : (n.length() == 3 ? sub(n, 2, 2) : n);
        return mapaCstA.get(cod);
    }
    private static String normalizarNormal(String cst) {
        if (cst == null) return "";
        String c = cst.trim();
        if (c.isEmpty()) return "";
        if ("0102".equals(c) || "0".equals(c) || "0101".equals(c)) return "00";
        if ("0500".equals(c)) return "60";
        if ("40".equals(c) || "60".equals(c)) return c;
        return c;
    }
    /** substring 1-based, len chars, com bounds (equivale a SUBSTR do MySQL). */
    private static String sub(String s, int pos1, int len) {
        if (s == null) return "";
        int start = pos1 - 1;
        if (start < 0 || start >= s.length()) return "";
        int end = Math.min(s.length(), start + len);
        return s.substring(start, end);
    }
    /** lote → 'S'/'N'. */
    private static String parseSN(String v) {
        if (v == null) return "N";
        String t = v.trim().toUpperCase();
        if (t.equals("1") || t.equals("S") || t.equals("SIM") || t.equals("TRUE") || t.equals("Y")) return "S";
        return "N";
    }

    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<>();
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

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback EsystemProdutoStep");
    }
}
