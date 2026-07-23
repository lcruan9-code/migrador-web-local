package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GFIL PRODUTOS → lc_sistemas.produto. O step central: resolve NCM/UNIDADE/FABRICANTE/CEST/
 * CATEGORIA e a tributação (CST/CSOSN/CFOP) e agrega preços e estoque.
 *
 * <p>Como em Firebird {@code PRODUTOS.COD_ALFA} (varchar) e {@code PRECOS_PROD_SERV.PRODUTO}/
 * {@code PRODS_ESTOQ_IMP_OUTR.PRODUTO} (integer) têm tipos diferentes, o join do .txt
 * ({@code pp.produto = p.cod_alfa}) é feito em Java (chave = valor numérico de COD_ALFA),
 * evitando cast cruzado no SQL. Tudo conforme o .txt (FILIAL {@value #FILIAL_PRODUTOS}).
 */
public class GfilProdutoStep extends GfilStepBase {

    // ── Lookups destino ──
    private final Map<String, Integer> ncmCodToId = new HashMap<>();
    private final Map<String, Integer> unidToId   = new HashMap<>(); // chave UPPER(descricao)
    private final Map<String, Integer> fabToId    = new HashMap<>(); // chave UPPER(nome)
    private final Map<String, Integer> cestToId   = new HashMap<>();
    private final Map<String, Integer> catToId    = new HashMap<>(); // chave UPPER(nome)
    private final Map<String, Integer> cstA       = new HashMap<>(); // NORMAL: codigotributario→id
    private final Map<String, Integer> cstB       = new HashMap<>(); // SIMPLES: codigotributario→id
    // ── Lookups origem (FB) ──
    private final Map<Integer, String> marcaToDesc = new HashMap<>();
    private final Map<Integer, String> catToDesc   = new HashMap<>();
    private final Map<Integer, List<double[]>> precos = new HashMap<>();   // produto → [tabela,preco,custo_medio]
    private final Map<Integer, double[]>       estoque = new HashMap<>();  // produto → [atual,estoqueminimo,grupo_trib]
    private final Map<Integer, GrupoTrib>      grupos  = new HashMap<>();  // codigo → tributação

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        try {
            loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", ncmCodToId, false);
            loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", unidToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.fabricante", fabToId, true);
            loadStrInt(my, "SELECT cest, id FROM lc_sistemas.cest", cestToId, false);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", catToId, true);

            Statement st = my.createStatement();
            ResultSet rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = s(rs.getString("codigotributario"));
                String tab = s(rs.getString("tabela"));
                if ("A".equalsIgnoreCase(tab)) cstA.put(cod, rs.getInt("id"));
                else if ("B".equalsIgnoreCase(tab)) cstB.put(cod, rs.getInt("id"));
            }
            close(rs); close(st);

            loadIntStr(fb, "SELECT CODIGO, DESCRICAO FROM MARCAS", marcaToDesc);
            loadIntStr(fb, "SELECT CODIGO, DESCRICAO FROM CATEGORIAS", catToDesc);

            // Preços (filial produtos)
            st = fb.createStatement();
            rs = st.executeQuery("SELECT PRODUTO, TABELA, PRECO, CUSTO_MEDIO FROM PRECOS_PROD_SERV WHERE FILIAL = " + FILIAL_PRODUTOS);
            while (rs.next()) {
                int prod = rs.getInt("PRODUTO");
                precos.computeIfAbsent(prod, k -> new ArrayList<>())
                      .add(new double[]{ rs.getInt("TABELA"), clampD(rs.getDouble("PRECO")), clampD(rs.getDouble("CUSTO_MEDIO")) });
            }
            close(rs); close(st);

            // Estoque (filial produtos)
            st = fb.createStatement();
            rs = st.executeQuery("SELECT PRODUTO, ATUAL, ESTOQUEMINIMO, GRUPO_TRIBUTACAO FROM PRODS_ESTOQ_IMP_OUTR WHERE FILIAL = " + FILIAL_PRODUTOS);
            while (rs.next()) {
                estoque.put(rs.getInt("PRODUTO"), new double[]{
                    clampD(rs.getDouble("ATUAL")), clampD(rs.getDouble("ESTOQUEMINIMO")), rs.getInt("GRUPO_TRIBUTACAO") });
            }
            close(rs); close(st);

            // Grupos de tributação (filial produtos)
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, ICMS_ALIQ_INT, ICMS_SIT_TRIB_CF, IPI_ALIQ, IPI_SIT_TRIB, " +
                "PIS_ALIQ, PIS_SIT_TRIB, COFINS_ALIQ, COFINS_SIT_TRIB, ICMS_PFCP, PREDBC_INT " +
                "FROM GRUPOS_TRIBUTACAO WHERE FILIAL = " + FILIAL_PRODUTOS);
            while (rs.next()) {
                GrupoTrib g = new GrupoTrib();
                g.icmsAliq = clampD(rs.getDouble("ICMS_ALIQ_INT"));
                g.sitTrib  = sCol(rs, "ICMS_SIT_TRIB_CF");
                g.ipiAliq  = clampD(rs.getDouble("IPI_ALIQ"));
                g.ipiSit   = sCol(rs, "IPI_SIT_TRIB");
                g.pisAliq  = clampD(rs.getDouble("PIS_ALIQ"));
                g.pisSit   = sCol(rs, "PIS_SIT_TRIB");
                g.cofinsAliq = clampD(rs.getDouble("COFINS_ALIQ"));
                g.cofinsSit  = sCol(rs, "COFINS_SIT_TRIB");
                g.icmsFcp  = clampD(rs.getDouble("ICMS_PFCP"));
                g.predbc   = clampD(rs.getDouble("PREDBC_INT"));
                grupos.put(rs.getInt("CODIGO"), g);
            }
            close(rs); close(st);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando lookups: " + e.getMessage(), e);
        }
        LOG.info("[GfilProdutoStep] lookups: ncm=" + ncmCodToId.size() + " unid=" + unidToId.size()
            + " fab=" + fabToId.size() + " cest=" + cestToId.size() + " cat=" + catToId.size()
            + " precos=" + precos.size() + " estoque=" + estoque.size() + " grupos=" + grupos.size());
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
                "SELECT DESCRICAO, CODIGOBARRAS, REFERENCIA, CODIGO, ATIVO, NCM, UN_VENDAS, MARCA, CEST, " +
                "CATEGORIA, PROD_BALANCA, COD_ALFA FROM PRODUTOS");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(nome, codigo_barras, referencia, ref_cruzada1, codigo, ativo, trib_genero, " +
                "pode_balanca, id_ncm, id_unidade, id_fabricante, id_cest, id_categoria, preco_custo, custo_medio, " +
                "preco_venda, preco_venda2, preco_venda3, estoque, estoque_minimo, pode_fracionado, trib_icmsaliqsaida, " +
                "trib_ipialiqsaida, trib_ipisaida, trib_pisaliqsaida, trib_pissaida, trib_cofinsaliqsaida, " +
                "trib_cofinssaida, trib_icmsfcpaliq, trib_icmsaliqredbasecalcsaida, id_Cst, id_cfop, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)");

            while (rs.next()) {
                String descricao = sCol(rs, "DESCRICAO");
                if (descricao.isEmpty()) { ign++; continue; }

                String cb = sCol(rs, "CODIGOBARRAS");
                boolean cb13 = cb.length() == 13;             // EAN-13 → codigo_barras; senão vai p/ referencia
                String gfilRef = sCol(rs, "REFERENCIA");      // referência GFIL → ref_cruzada1
                int codigo = rs.getInt("CODIGO");
                int ativo = "S".equalsIgnoreCase(sCol(rs, "ATIVO")) ? 1 : 0;

                String ncmPad = padNcm(sCol(rs, "NCM"));
                Integer idNcm = ncmCodToId.get(ncmPad);
                String tribGenero = ncmPad.length() >= 2 ? ncmPad.substring(0, 2) : "";

                String unVendas = sCol(rs, "UN_VENDAS");
                if (unVendas.isEmpty() || unVendas.equalsIgnoreCase("N")) unVendas = "UN";
                Integer idUnid = unidToId.get(unVendas.toUpperCase());

                String marcaDesc = marcaToDesc.get(rs.getInt("MARCA"));
                Integer idFab = marcaDesc != null ? fabToId.get(marcaDesc.toUpperCase()) : null;

                String cestPad = padCest(sCol(rs, "CEST"));
                Integer idCest = cestToId.get(cestPad);

                String catDesc = catToDesc.get(rs.getInt("CATEGORIA"));
                Integer idCat = catDesc != null ? catToId.get(catDesc.toUpperCase()) : null;

                int chave = numVal(sCol(rs, "COD_ALFA"));

                // Preços (tabela 1=custo, 2=venda/venda2, 4=outros) — regras do .txt
                double custo = 0, custoMedio = 0, venda = 0, venda2 = 0, venda3 = 0;
                List<double[]> lp = precos.get(chave);
                if (lp != null) {
                    for (double[] r : lp) {
                        int tab = (int) r[0];
                        if (tab == 1) { custo = r[1]; custoMedio = r[2]; }
                        else if (tab == 2 && venda == 0) { venda = r[1]; }
                        else if (tab == 4) { venda3 = r[1]; }
                    }
                    for (double[] r : lp) {
                        if ((int) r[0] == 2 && r[1] != venda) { venda2 = r[1]; break; }
                    }
                }
                if (venda2 == 0) { venda2 = venda3; venda3 = 0; } // .txt: move venda3→venda2 quando venda2 vazio

                // Estoque + fracionado/balança
                double est = 0, estMin = 0; int grupoCod = 0;
                double[] e = estoque.get(chave);
                if (e != null) { est = e[0]; estMin = e[1]; grupoCod = (int) e[2]; }
                boolean fracionado = Math.abs(est - Math.floor(est)) > 1e-9;
                String prodBalanca = sCol(rs, "PROD_BALANCA");
                String podeBalanca = fracionado ? "S" : ("S".equalsIgnoreCase(prodBalanca) ? "S" : "N");
                String podeFracionado = fracionado ? "S" : "N";

                // Tributação (via grupo do estoque) — só quando há grupo (espelha o inner join filial=2)
                double tIcms = 0, tIpiAliq = 0, tPisAliq = 0, tCofinsAliq = 0, tIcmsFcp = 0, tIcmsRedBc = 0;
                String tIpiSaida = "", tPisSaida = "", tCofinsSaida = "", cst = "", csosn = "";
                GrupoTrib g = grupoCod > 0 ? grupos.get(grupoCod) : null;
                if (g != null) {
                    tIcms = g.icmsAliq; tIpiAliq = g.ipiAliq; tPisAliq = g.pisAliq;
                    tCofinsAliq = g.cofinsAliq; tIcmsFcp = g.icmsFcp; tIcmsRedBc = g.predbc;
                    tIpiSaida = pad2(g.ipiSit); tPisSaida = pad2(g.pisSit); tCofinsSaida = pad2(g.cofinsSit);
                    cst = cstFromSit(g.sitTrib); csosn = csosnFromSit(g.sitTrib);
                }

                // id_cst: SIMPLES (csosn→tabela B) sobrepõe NORMAL (cst→tabela A), como no .txt
                Integer idCst = null;
                if (!csosn.isEmpty()) idCst = cstB.get(csosn);
                if (idCst == null && !cst.isEmpty()) idCst = cstA.get(cst);
                Integer idCfop = null;
                if (idCst != null) idCfop = (idCst == 10 || idCst == 22) ? 355 : 289;

                try {
                    pst.setString(1, fit(descricao, 250));            // nome
                    pst.setString(2, cb13 ? cb : "");                 // codigo_barras (só EAN-13)
                    pst.setString(3, fit(cb13 ? "" : cb, 50));        // referencia = cod. barras não-13
                    pst.setString(4, fit(gfilRef, 2380));             // ref_cruzada1 = referência GFIL
                    pst.setString(5, String.valueOf(codigo));         // codigo
                    pst.setInt(6, ativo);                             // ativo (coluna DEFAULT NULL → mantemos)
                    pst.setString(7, tribGenero);
                    pst.setString(8, podeBalanca);
                    setIntOrNull(pst, 9, idNcm);   // não-resolvido → NULL
                    setIntOrNull(pst, 10, idUnid);
                    setIntOrNull(pst, 11, idFab);
                    setIntOrNull(pst, 12, idCest);
                    setIntOrNull(pst, 13, idCat);
                    pst.setDouble(14, custo);
                    pst.setDouble(15, custoMedio);
                    pst.setDouble(16, venda);
                    pst.setDouble(17, venda2);
                    pst.setDouble(18, venda3);
                    pst.setDouble(19, est);
                    pst.setDouble(20, estMin);
                    pst.setString(21, podeFracionado);
                    pst.setDouble(22, tIcms);
                    pst.setDouble(23, tIpiAliq);
                    pst.setString(24, tIpiSaida);
                    pst.setDouble(25, tPisAliq);
                    pst.setString(26, tPisSaida);
                    pst.setDouble(27, tCofinsAliq);
                    pst.setString(28, tCofinsSaida);
                    pst.setDouble(29, tIcmsFcp);
                    pst.setDouble(30, tIcmsRedBc);
                    setIntOrNull(pst, 31, idCst);
                    setIntOrNull(pst, 32, idCfop);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException ex) {
                    err++;
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + ex.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex2) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    // ── Derivação CST/CSOSN (espelha o IF aninhado do .txt) ──
    private static String cstFromSit(String sit) {
        String n = s(sit);
        if (n.isEmpty() || numVal(n) == 0) return "00";
        return n;
    }
    private static String csosnFromSit(String sit) {
        String n = s(sit);
        if (n.isEmpty()) return "102";
        int v = numVal(n);
        if (v == 0)  return "102";
        if (v == 60) return "500";
        if (v == 41) return "400";
        if (v == 40 || v == 50) return "300";
        return n;
    }
    private static String pad2(String x) {
        String t = s(x);
        return t.length() == 1 ? "0" + t : t;
    }
    /** FK não-resolvida vira NULL (e não 0) para o AjusteGeralStep aplicar o default correto. */
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v);
    }

    // ── Loaders ──
    private static void loadStrInt(Connection c, String sql, Map<String, Integer> dest, boolean upperKey) throws SQLException {
        Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            String k = s(rs.getString(1));
            if (upperKey) k = k.toUpperCase();
            if (!k.isEmpty()) dest.put(k, rs.getInt(2));
        }
        close(rs); close(st);
    }
    private static void loadIntStr(Connection c, String sql, Map<Integer, String> dest) throws SQLException {
        Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql);
        while (rs.next()) dest.put(rs.getInt(1), s(rs.getString(2)));
        close(rs); close(st);
    }

    private static class GrupoTrib {
        double icmsAliq, ipiAliq, pisAliq, cofinsAliq, icmsFcp, predbc;
        String sitTrib = "", ipiSit = "", pisSit = "", cofinsSit = "";
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}
