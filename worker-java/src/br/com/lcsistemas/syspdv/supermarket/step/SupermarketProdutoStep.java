package br.com.lcsistemas.syspdv.supermarket.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SUPERMARKET (MySQL supermarketdb.mercadorias ⋈ mercadorias2) → lc_sistemas.produto
 *
 * <p>SUPERMARKET_mapeamento.txt (STEP Produto). JOIN por codun. Filtro TRIM(nomeun)&lt;&gt;''.
 * Regra G1: vendaun/custoun/compra são INTEIRO×10000 → dividir por 10000 aqui (NÃO no dump).
 * ipi/lucroun já são percentuais. GTIN: codigo_barras só se dígitos ∈ {8,12,13,14}, senão NULL.
 * Categoria por nome (depart), unidade por tipoun (default 'UN'), fornecedor via mapa codforn.
 * CST/CFOP por REGIME=SIMPLES (tabela B, csosn '102'); id_ncm/id_cest/id_fabricante = NULL.
 * tipoun peso (KG/BAL) → pode_balanca/pode_fracionado='S'; senão 'N'.
 */
@SuppressWarnings("unchecked")
public class SupermarketProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int    CFOP_VENDA = 289;
    private static final int    CFOP_ST    = 355;
    private static final double ESCALA     = 10000.0;   // G1

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer>  mapaUnid = ctx.getMapaUnidade();
        Map<String, Integer>  mapaCat  = (Map<String, Integer>) ctx.get("mapaCategoriaSupermarket");
        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get("mapaFornecedorSupermarket");
        Map<String, Integer>  mapaCstA = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaCat  == null) mapaCat  = new HashMap<>();
        if (mapaForn == null) mapaForn = new HashMap<>();
        if (mapaCstA == null) mapaCstA = new HashMap<>();
        if (mapaCstB == null) mapaCstB = new HashMap<>();

        // CST/CFOP iguais para todos (resolvido pelo regime)
        Integer idCst = simples ? mapaCstB.get("102") : mapaCstA.get("00");
        int idCfop = (idCst != null && (idCst == 9 || idCst == 22)) ? CFOP_ST : CFOP_VENDA;

        Integer idUnidDefault = mapaUnid.get("UN");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT m.codun, m.nomeun, m.vendaun, m.custoun, m.estoqueun, m.compra, " +
                "m.codforn, m.depart, m2.quantmin, m2.ipi, m2.lucroun, m2.tipoun " +
                "FROM supermarketdb.mercadorias m " +
                "INNER JOIN supermarketdb.mercadorias2 m2 ON m2.codun = m.codun " +
                "WHERE m.nomeun IS NOT NULL AND TRIM(m.nomeun) <> ''");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "id_cst, id_cfop, codigo, codigo_barras, nome, preco_custo, custo_medio, " +
                "preco_compra, preco_venda, estoque, estoque_minimo, ipi, margem_lucro, " +
                "id_categoria, id_unidade, id_fornecedor, pode_balanca, pode_fracionado, " +
                "ativo, origem_produto, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'S','0',1)");

            while (rs.next()) {
                String codun    = s(rs.getString("codun"));
                String nomeun   = s(rs.getString("nomeun"));
                if (nomeun.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                double vendaun  = clamp(rs.getDouble("vendaun") / ESCALA);
                double custoun  = clamp(rs.getDouble("custoun") / ESCALA);
                double estoque  = clamp(rs.getDouble("estoqueun"));
                double compra   = clamp(rs.getDouble("compra")  / ESCALA);
                int    codforn  = rs.getInt("codforn");
                String depart   = s(rs.getString("depart"));
                double quantmin = clamp(rs.getDouble("quantmin"));
                double ipi      = clamp(rs.getDouble("ipi"));      // já %
                double lucroun  = clamp(rs.getDouble("lucroun"));  // já %
                String tipoun   = s(rs.getString("tipoun")).toUpperCase();

                double precoCompra = compra > 0 ? compra : custoun;   // fallback custoun

                // codigo_barras: só GTIN válido (8/12/13/14 dígitos)
                String digits = extrairNumeros(codun);
                int dl = digits.length();
                String codigoBarras = (dl == 8 || dl == 12 || dl == 13 || dl == 14) ? digits : null;

                Integer idCat  = mapaCat.get(depart.toUpperCase());
                Integer idUnid = mapaUnid.get(tipoun);
                if (idUnid == null) idUnid = idUnidDefault;         // default 'UN'
                Integer idForn = mapaForn.get(codforn);

                boolean peso = tipoun.equals("KG") || tipoun.equals("BAL");
                String podeBal = peso ? "S" : "N";

                try {
                    setIntOrNull(pst, 1, idCst);
                    pst.setInt(2, idCfop);
                    pst.setString(3, fit(codun, 50));
                    if (codigoBarras != null) pst.setString(4, fit(codigoBarras, 15)); else pst.setNull(4, Types.VARCHAR);
                    pst.setString(5, fit(nomeun, 250));
                    pst.setDouble(6, custoun);          // preco_custo
                    pst.setDouble(7, custoun);          // custo_medio
                    pst.setDouble(8, precoCompra);      // preco_compra
                    pst.setDouble(9, vendaun);          // preco_venda
                    pst.setDouble(10, estoque);         // estoque
                    pst.setDouble(11, quantmin);        // estoque_minimo
                    pst.setDouble(12, ipi);             // ipi
                    pst.setDouble(13, lucroun);         // margem_lucro
                    setIntOrNull(pst, 14, idCat);
                    setIntOrNull(pst, 15, idUnid);
                    setIntOrNull(pst, 16, idForn);
                    pst.setString(17, podeBal);         // pode_balanca
                    pst.setString(18, podeBal);         // pode_fracionado
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SupermarketProdutoStep] codun=" + codun + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codun=" + codun + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo mercadorias: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback SupermarketProdutoStep");
    }
}
