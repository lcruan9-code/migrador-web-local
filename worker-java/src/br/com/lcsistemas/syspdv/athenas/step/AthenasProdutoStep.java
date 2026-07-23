package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ATHENAS C000025 (PRODUTO) → lc_sistemas.produto. Step central: resolve
 * CATEGORIA (via C000017.grupo), SUBCATEGORIA (via C000018.subgrupo), NCM, UNIDADE,
 * FORNECEDOR (mapa em memória), CST/CSOSN → id_cst/id_cfop, e ESTOQUE (C000100).
 *
 * <p>Regras (script legado, conferidas em banco_novo.sql):
 * <ul>
 *   <li>NORMAL: id_cst via cst.codigotributario = SUBSTRING(cst,2,2) e cst.tabela='A'.</li>
 *   <li>SIMPLES: id_cst via cst.codigotributario = csosn e cst.tabela='B'.</li>
 *   <li>id_cfop = CASE id_cst WHEN 9 THEN 355 WHEN 22 THEN 355 ELSE 289.</li>
 *   <li>estoque = C000100.estoque_atual (por codproduto=codigo); &lt;=0 → 0.</li>
 *   <li>id_fabricante = NULL (o AjustePosMigracaoStep trata nulos).</li>
 *   <li>pode_balanca = usa_balanca=1 ? 'S' : 'N'; trib_genero = SUBSTRING(classif,1,2).</li>
 * </ul>
 */
public class AthenasProdutoStep extends AthenasStepBase {

    // ── Lookups destino ──
    private final Map<String, Integer> catToId  = new HashMap<>(); // UPPER(nome categoria) → id
    private final Map<String, Integer> subToId  = new HashMap<>(); // UPPER(nome subcategoria) → id
    private final Map<String, Integer> ncmToId  = new HashMap<>(); // codigo ncm → id
    private final Map<String, Integer> unidToId = new HashMap<>(); // UPPER(descricao) → id
    private final Map<String, Integer> cstA     = new HashMap<>(); // NORMAL: codigotributario → id
    private final Map<String, Integer> cstB     = new HashMap<>(); // SIMPLES: codigotributario → id
    // ── Lookups origem (FB) ──
    private final Map<Integer, String> grupoToNome = new HashMap<>();    // C000017.codigo → grupo
    private final Map<Integer, String> subgrToNome = new HashMap<>();    // C000018.codigo → subgrupo
    private final Map<Integer, Double> estoquePorProd = new HashMap<>(); // C000100.codproduto → estoque_atual
    // ── FK em memória ──
    private Map<Integer, Integer> mapaForn = new HashMap<>();

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        Object m = ctx.get("mapaFornAthenas");
        if (m != null) mapaForn = (Map<Integer, Integer>) m;
        try {
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", catToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.subcategoria", subToId, true);
            loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", ncmToId, false);
            loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", unidToId, true);

            Statement st = my.createStatement();
            ResultSet rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = s(rs.getString("codigotributario"));
                String tab = s(rs.getString("tabela"));
                if ("A".equalsIgnoreCase(tab)) cstA.put(cod, rs.getInt("id"));
                else if ("B".equalsIgnoreCase(tab)) cstB.put(cod, rs.getInt("id"));
            }
            close(rs); close(st);

            loadIntStr(fb, "SELECT codigo, grupo FROM C000017", grupoToNome);
            loadIntStr(fb, "SELECT codigo, subgrupo FROM C000018", subgrToNome);

            // Estoque por produto (C000100)
            st = fb.createStatement();
            rs = st.executeQuery("SELECT codproduto, estoque_atual FROM C000100");
            while (rs.next()) {
                double e = clampD(rs.getDouble("estoque_atual"));
                estoquePorProd.put(numVal(rs.getString("codproduto")), e);
            }
            close(rs); close(st);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando lookups: " + e.getMessage(), e);
        }
        LOG.info("[AthenasProdutoStep] lookups: cat=" + catToId.size() + " sub=" + subToId.size()
            + " ncm=" + ncmToId.size() + " unid=" + unidToId.size() + " forn=" + mapaForn.size()
            + " estoque=" + estoquePorProd.size());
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
                "SELECT codigo, produto, codgrupo, codsubgrupo, codfornecedor, cst, csosn, classificacao_fiscal, " +
                "unidade, data_cadastro, precocusto, precovenda, precoatacado1, precovenda2, precovenda3, " +
                "preco_promocao, data_promocao, fim_promocao, estoqueminimo, localicazao, peso, peso_liquido, " +
                "comissao, usa_balanca, aliquota, referencia, codbarra FROM C000025");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(codigo, nome, datahora_cadastro, preco_custo, preco_venda, " +
                "preco_venda2, preco_venda3, preco_venda4, preco_promocao, data_promocaoinicial, data_promocaofinal, " +
                "estoque, estoque_minimo, local, peso_bruto, comissao, pode_balanca, trib_genero, trib_icmsaliqsaida, " +
                "peso_liquido, referencia, codigo_barras, id_categoria, id_subcategoria, id_fornecedor, id_fabricante, " +
                "id_cst, id_cfop, id_ncm, id_unidade, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)");

            String agora = agora();
            while (rs.next()) {
                String nome = sCol(rs, "produto");
                if (nome.isEmpty()) { ign++; continue; }

                String codigoStr = sCol(rs, "codigo");
                int codigo = numVal(codigoStr);   // usado só p/ chave de estoque

                // Categoria / Subcategoria via nome do grupo/subgrupo
                String grupoNome = grupoToNome.get(iCol(rs, "codgrupo"));
                Integer idCat = grupoNome != null ? catToId.get(grupoNome.toUpperCase()) : null;
                String subNome = subgrToNome.get(iCol(rs, "codsubgrupo"));
                Integer idSub = subNome != null ? subToId.get(subNome.toUpperCase()) : null;

                // Fornecedor
                Integer idForn = mapaForn.get(iCol(rs, "codfornecedor"));

                // NCM
                String ncm = digits(sCol(rs, "classificacao_fiscal"));
                Integer idNcm = (ncm.length() == 8 && numVal(ncm) > 0) ? ncmToId.get(ncm) : null;
                String classif = sCol(rs, "classificacao_fiscal");
                String tribGenero = classif.length() >= 2 ? classif.substring(0, 2) : "";

                // Unidade
                String un = AthenasUnidadeStep.limparUnidade(sCol(rs, "unidade"));
                Integer idUnid = un.isEmpty() ? null : unidToId.get(fit(un, 6).toUpperCase());

                // CST: SIMPLES (csosn → tabela B) sobrepõe NORMAL (SUBSTRING(cst,2,2) → tabela A)
                String cst = sCol(rs, "cst");
                String csosn = sCol(rs, "csosn");
                Integer idCst = null;
                if (!csosn.isEmpty()) idCst = cstB.get(csosn);
                if (idCst == null && cst.length() >= 3) idCst = cstA.get(cst.substring(1, 3));
                Integer idCfop = null;
                if (idCst != null) idCfop = (idCst == 9 || idCst == 22) ? 355 : 289;

                // Estoque
                Double estObj = estoquePorProd.get(codigo);
                double est = (estObj != null && estObj > 0) ? estObj : 0;

                boolean balanca = iCol(rs, "usa_balanca") == 1;

                Date dCad = safeGetDate(rs, "data_cadastro");
                Date dPromI = safeGetDate(rs, "data_promocao");
                Date dPromF = safeGetDate(rs, "fim_promocao");

                try {
                    pst.setString(1, fit(codigoStr, 50));                  // codigo
                    pst.setString(2, fit(nome, 250));                      // nome
                    if (dCad != null) pst.setString(3, dCad.toString()); else pst.setString(3, agora); // datahora_cadastro
                    pst.setDouble(4, clampD(rs.getDouble("precocusto")));  // preco_custo
                    pst.setDouble(5, clampD(rs.getDouble("precovenda")));  // preco_venda
                    pst.setDouble(6, clampD(rs.getDouble("precoatacado1")));// preco_venda2
                    pst.setDouble(7, clampD(rs.getDouble("precovenda2"))); // preco_venda3
                    pst.setDouble(8, clampD(rs.getDouble("precovenda3"))); // preco_venda4
                    pst.setDouble(9, clampD(rs.getDouble("preco_promocao")));// preco_promocao
                    if (dPromI != null) pst.setDate(10, dPromI); else pst.setNull(10, Types.DATE);
                    if (dPromF != null) pst.setDate(11, dPromF); else pst.setNull(11, Types.DATE);
                    pst.setDouble(12, est);                                // estoque
                    pst.setDouble(13, clampD(rs.getDouble("estoqueminimo")));// estoque_minimo
                    pst.setString(14, fit(sCol(rs, "localicazao"), 80));   // local
                    pst.setDouble(15, clampD(rs.getDouble("peso")));       // peso_bruto
                    pst.setDouble(16, clampD(rs.getDouble("comissao")));   // comissao
                    pst.setString(17, balanca ? "S" : "N");                // pode_balanca
                    pst.setString(18, tribGenero);                         // trib_genero
                    pst.setDouble(19, clampD(rs.getDouble("aliquota")));   // trib_icmsaliqsaida
                    pst.setDouble(20, clampD(rs.getDouble("peso_liquido")));// peso_liquido
                    pst.setString(21, fit(sCol(rs, "referencia"), 50));    // referencia
                    pst.setString(22, fit(sCol(rs, "codbarra"), 15));      // codigo_barras
                    setIntOrNull(pst, 23, idCat);
                    setIntOrNull(pst, 24, idSub);
                    setIntOrNull(pst, 25, idForn);
                    pst.setNull(26, Types.INTEGER);                        // id_fabricante = NULL
                    setIntOrNull(pst, 27, idCst);
                    setIntOrNull(pst, 28, idCfop);
                    setIntOrNull(pst, 29, idNcm);
                    setIntOrNull(pst, 30, idUnid);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException ex) {
                    err++; guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + ex.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException e2) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000025 (PRODUTO): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v);
    }

    private static void loadStrInt(Connection c, String sql, Map<String, Integer> dest, boolean upperKey) throws SQLException {
        Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            String k = s(rs.getString(1));
            if (upperKey) k = k.toUpperCase();
            if (!k.isEmpty()) dest.put(k, rs.getInt(2));
        }
        close(rs); close(st);
    }
    // Usado SOMENTE sobre a origem Firebird (C000017/C000018). A coluna codigo é VARCHAR e pode
    // vir vazia/não-numérica — lê como String e normaliza com numVal (mesma normalização do iCol
    // usado no lookup em execute), evitando "Error converting to int" e mantendo a chave consistente.
    private static void loadIntStr(Connection c, String sql, Map<Integer, String> dest) throws SQLException {
        Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql);
        while (rs.next()) dest.put(numVal(rs.getString(1)), s(rs.getString(2)));
        close(rs); close(st);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}
