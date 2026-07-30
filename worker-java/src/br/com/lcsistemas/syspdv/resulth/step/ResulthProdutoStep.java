package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RESULTH PRODUTO → lc_sistemas.produto. Step central: resolve CATEGORIA/SUBCATEGORIA/NCM/CEST/
 * FABRICANTE/UNIDADE/FORNECEDOR, a tributação (CST/CFOP/PIS/COFINS via PRODUTODETALHE) e agrega
 * estoque/custo (COMPPROD). Mapeamentos conforme o .txt "2 - SCRIPT NOVO.txt".
 *
 * <p><b>Tributação (.txt):</b> id_cst = cst.codigotributario = (len(CODCSOSN)=4 ? substr(2,3) : '102');
 * como o cliente é SIMPLES o código é um CSOSN → busca na tabela SIMPLES (B), com fallback NORMAL (A).
 * id_cfop = CASE CODCSOSN WHEN '060'/'0500' THEN 355 ELSE 289. Produtos sem PRODUTODETALHE ficam
 * com cst/cfop/pis/cofins nulos (o .txt usa INNER JOIN — o AjusteGeralStep aplica os defaults).
 *
 * <p><b>Estoque (desvio do .txt):</b> COMPPROD tem PK (CODPROD, CODEMPRESA, CODGRADE) → várias linhas
 * por produto; aqui o estoque é SOMADO por CODPROD (min/max/custo/médio = MAX) em vez do join ingênuo
 * que multiplicaria linhas. Estoque negativo é zerado (como o UPDATE final do .txt).
 */
public class ResulthProdutoStep extends ResulthStepBase {

    // Lookups destino
    private final Map<String, Integer> ncmToId = new HashMap<>();
    private final Map<String, Integer> unidToId = new HashMap<>();   // UPPER(descricao)
    private final Map<String, Integer> fabToId = new HashMap<>();    // UPPER(nome)
    private final Map<String, Integer> cestToId = new HashMap<>();
    private final Map<String, Integer> catToId = new HashMap<>();    // UPPER(nome)
    private final Map<String, Integer> subcatToId = new HashMap<>(); // UPPER(nome)
    private final Map<String, Integer> cstA = new HashMap<>();       // NORMAL: codigotributario→id
    private final Map<String, Integer> cstB = new HashMap<>();       // SIMPLES: codigotributario→id
    // Lookups origem
    private final Map<String, String> grupoToDesc = new HashMap<>();     // CODGRUPO→descricao
    private final Map<String, String> subgrupToDesc = new HashMap<>();   // CODGRUPO|CODSUBGRUPO→descricao
    private final Map<String, String> clasfiscToNcm = new HashMap<>();   // CODCLASFIS→CODIGONCM
    private final Map<String, String> fabricToDesc = new HashMap<>();    // CODFABRIC→descricao
    private final Map<String, Det> detalhe = new HashMap<>();            // CODPROD→tributação
    private final Map<String, double[]> comp = new HashMap<>();          // CODPROD→[estoque,estmin,estmax,custo,medio]
    private Map<String, Integer> mapaForn = new HashMap<>();

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        try {
            loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", ncmToId, false);
            loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", unidToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.fabricante", fabToId, true);
            loadStrInt(my, "SELECT cest, id FROM lc_sistemas.cest", cestToId, false);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", catToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.subcategoria", subcatToId, true);

            try (Statement st = my.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst")) {
                while (rs.next()) {
                    String cod = s(rs.getString("codigotributario"));
                    String tab = s(rs.getString("tabela"));
                    if ("A".equalsIgnoreCase(tab)) cstA.put(cod, rs.getInt("id"));
                    else if ("B".equalsIgnoreCase(tab)) cstB.put(cod, rs.getInt("id"));
                }
            }

            loadStrStr(fb, "SELECT CODGRUPO, DESCRICAO FROM GRUPROD", grupoToDesc);
            loadStrStr(fb, "SELECT CODCLASFIS, CODIGONCM FROM CLASFISC", clasfiscToNcm);
            loadStrStr(fb, "SELECT CODFABRIC, DESCRICAO FROM CADFABR", fabricToDesc);

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery("SELECT CODGRUPO, CODSUBGRUPO, DESCRICAO FROM SUBGRUP")) {
                while (rs.next()) {
                    subgrupToDesc.put(sCol(rs, "CODGRUPO") + "|" + sCol(rs, "CODSUBGRUPO"), sCol(rs, "DESCRICAO"));
                }
            }

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery(
                     "SELECT CODPROD, PIS_CST, ALIQPIS, COFINS_CST, ALIQCOFINS, CODCSOSN FROM PRODUTODETALHE")) {
                while (rs.next()) {
                    Det d = new Det();
                    d.pis = sCol(rs, "PIS_CST");
                    d.aliqPis = clampD(rs.getDouble("ALIQPIS"));
                    d.cofins = sCol(rs, "COFINS_CST");
                    d.aliqCofins = clampD(rs.getDouble("ALIQCOFINS"));
                    d.codcsosn = sCol(rs, "CODCSOSN");
                    detalhe.put(sCol(rs, "CODPROD"), d);
                }
            }

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery(
                     "SELECT CODPROD, SUM(ESTOQUE) EST, MAX(ESTMINIMO) EMIN, MAX(ESTMAXIMO) EMAX, " +
                     "MAX(PRECOCUSTO) CUSTO, MAX(PRECOMEDIO) MEDIO FROM COMPPROD GROUP BY CODPROD")) {
                while (rs.next()) {
                    double est = clampD(rs.getDouble("EST"));
                    if (est < 0) est = 0;
                    comp.put(sCol(rs, "CODPROD"), new double[]{
                        est, clampD(rs.getDouble("EMIN")), clampD(rs.getDouble("EMAX")),
                        clampD(rs.getDouble("CUSTO")), clampD(rs.getDouble("MEDIO")) });
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando lookups: " + e.getMessage(), e);
        }

        Object m = ctx.get("mapaFornResulth");
        if (m instanceof Map) { @SuppressWarnings("unchecked") Map<String, Integer> mm = (Map<String, Integer>) m; mapaForn = mm; }

        LOG.info("[ResulthProdutoStep] lookups: ncm=" + ncmToId.size() + " unid=" + unidToId.size()
            + " fab=" + fabToId.size() + " cest=" + cestToId.size() + " cat=" + catToId.size()
            + " subcat=" + subcatToId.size() + " detalhe=" + detalhe.size() + " comp=" + comp.size()
            + " forn=" + mapaForn.size());
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto ALTER COLUMN id RESTART WITH 100000", "reset produto AI");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODPROD, REFERENCIA, DESCRICAO, DESCRICAO2, ALIQICMSREG00, PRECO, PRECO2, PRECO3, PRECO4, " +
                "PRECOPROMO, DATAINIPROMO, DATAFIMPROMO, CODGRUPO, CODSUBGRUPO, CODCLASFIS, CODCEST, CODFABRIC, " +
                "UNIDADESAIDA, PRINCIPALFORNEC FROM PRODUTO");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, trib_icmsaliqsaida, " +
                "preco_venda, preco_venda2, preco_venda3, preco_venda4, preco_promocao, data_promocaoinicial, " +
                "data_promocaofinal, id_categoria, id_subcategoria, id_ncm, id_cest, id_fabricante, id_unidade, " +
                "id_fornecedor, id_cst, id_cfop, trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, " +
                "trib_cofinsaliqsaida, estoque, estoque_minimo, estoque_max, preco_custo, custo_medio, " +
                "id_empresa, ativo) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,1)");

            while (rs.next()) {
                String codprod = sCol(rs, "CODPROD");
                String descricao = sCol(rs, "DESCRICAO");
                if (descricao.isEmpty()) { ign++; continue; }

                // Dimensões
                String grupoDesc = grupoToDesc.get(sCol(rs, "CODGRUPO"));
                Integer idCat = grupoDesc != null ? catToId.get(grupoDesc.toUpperCase()) : null;

                String subDesc = subgrupToDesc.get(sCol(rs, "CODGRUPO") + "|" + sCol(rs, "CODSUBGRUPO"));
                Integer idSub = subDesc != null ? subcatToId.get(subDesc.toUpperCase()) : null;

                String ncmCod = clasfiscToNcm.get(sCol(rs, "CODCLASFIS"));
                Integer idNcm = ncmCod != null ? ncmToId.get(digits(ncmCod)) : null;

                String cestCod = digits(sCol(rs, "CODCEST"));
                Integer idCest = cestCod.length() == 7 ? cestToId.get(cestCod) : null;

                String fabDesc = fabricToDesc.get(sCol(rs, "CODFABRIC"));
                Integer idFab = fabDesc != null ? fabToId.get(fabDesc.toUpperCase()) : null;

                Integer idUnid = unidToId.get(sCol(rs, "UNIDADESAIDA").toUpperCase());

                Integer idForn = mapaForn.get(sCol(rs, "PRINCIPALFORNEC"));

                // Tributação (via PRODUTODETALHE) — só quando existe (espelha o INNER JOIN do .txt)
                Det d = detalhe.get(codprod);
                String pis = "", cofins = "";
                double aliqPis = 0, aliqCofins = 0;
                Integer idCst = null, idCfop = null;
                if (d != null) {
                    pis = d.pis; cofins = d.cofins; aliqPis = d.aliqPis; aliqCofins = d.aliqCofins;
                    String cs = d.codcsosn;
                    String cod = cs.length() == 4 ? cs.substring(1, 4) : "102";
                    idCst = cstB.get(cod);
                    if (idCst == null) idCst = cstA.get(cod);
                    idCfop = ("060".equals(cs) || "0500".equals(cs)) ? 355 : 289;
                }

                // Estoque/custo (COMPPROD agregado)
                double est = 0, estMin = 0, estMax = 0, custo = 0, medio = 0;
                double[] c = comp.get(codprod);
                if (c != null) { est = c[0]; estMin = c[1]; estMax = c[2]; custo = c[3]; medio = c[4]; }

                try {
                    pst.setString(1, fit(codprod, 50));                       // codigo
                    pst.setString(2, fit(sCol(rs, "REFERENCIA"), 15));        // codigo_barras
                    pst.setString(3, fit(descricao, 250));                    // nome
                    pst.setString(4, fit(sCol(rs, "DESCRICAO2"), 250));       // descricao
                    pst.setDouble(5, clampD(rs.getDouble("ALIQICMSREG00")));  // trib_icmsaliqsaida
                    pst.setDouble(6, clampD(rs.getDouble("PRECO")));          // preco_venda
                    pst.setDouble(7, clampD(rs.getDouble("PRECO2")));         // preco_venda2
                    pst.setDouble(8, clampD(rs.getDouble("PRECO3")));         // preco_venda3
                    pst.setDouble(9, clampD(rs.getDouble("PRECO4")));         // preco_venda4
                    pst.setDouble(10, clampD(rs.getDouble("PRECOPROMO")));    // preco_promocao
                    pst.setDate(11, safeGetDate(rs, "DATAINIPROMO"));         // data_promocaoinicial
                    pst.setDate(12, safeGetDate(rs, "DATAFIMPROMO"));         // data_promocaofinal
                    setIntOrNull(pst, 13, idCat);
                    setIntOrNull(pst, 14, idSub);
                    setIntOrNull(pst, 15, idNcm);
                    setIntOrNull(pst, 16, idCest);
                    setIntOrNull(pst, 17, idFab);
                    setIntOrNull(pst, 18, idUnid);
                    setIntOrNull(pst, 19, idForn);
                    setIntOrNull(pst, 20, idCst);
                    setIntOrNull(pst, 21, idCfop);
                    pst.setString(22, fit(pis, 2));                           // trib_pissaida
                    pst.setDouble(23, aliqPis);                              // trib_pisaliqsaida
                    pst.setString(24, fit(cofins, 2));                        // trib_cofinssaida
                    pst.setDouble(25, aliqCofins);                           // trib_cofinsaliqsaida
                    pst.setDouble(26, est);                                  // estoque
                    pst.setDouble(27, estMin);                               // estoque_minimo
                    pst.setDouble(28, estMax);                               // estoque_max
                    pst.setDouble(29, custo);                               // preco_custo
                    pst.setDouble(30, medio);                               // custo_medio
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException ex) {
                    err++;
                    guardarAmostraErro(ctx, "produto cod=" + codprod + " → " + ex.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex2) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    private static class Det {
        String pis = "", cofins = "", codcsosn = "";
        double aliqPis, aliqCofins;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}
