package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LC WEB (Postgres public.produto) → lc_sistemas.produto
 *
 * <p>Uma linha por produto (DISTINCT ON p.id). Estoque/preço vêm de
 * produto_variacao → _estoque(saldo)/_preco(compra/custo/venda); tributos de
 * produto_tributacao → grupo_tributacao_saida(pis_saida/cofins_saida/ipi_cst + alíquotas)
 * e ncm/cest/cst/cfop por código. FKs cat/sub/fab/unid resolvidas pelos mapas PG-id→lc-id.
 * <p><b>CST pelo regime escolhido no portal</b>: SIMPLES usa a tabela 'B' (CSOSN) e NORMAL
 * usa a 'A' (CST). Regra fixa da casa, nunca heurística — ver reference_tributacao_regime.
 */
@SuppressWarnings("unchecked")
public class LcWebProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer>  mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest = ctx.getMapaCest();
        Map<String,Integer>   mapaCat  = (Map<String,Integer>) ctx.get("mapaCategoriaLcWeb");
        Map<String,Integer>   mapaSub  = (Map<String,Integer>) ctx.get("mapaSubLcWeb");
        Map<String,Integer>   mapaFab  = (Map<String,Integer>) ctx.get("mapaFabLcWeb");
        Map<String,Integer>   mapaUnid = (Map<String,Integer>) ctx.get("mapaUnidLcWeb");
        Map<String, Integer>  mapaCstA = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaNcm == null)  mapaNcm = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();
        if (mapaCat == null)  mapaCat = new HashMap<>();
        if (mapaSub == null)  mapaSub = new HashMap<>();
        if (mapaFab == null)  mapaFab = new HashMap<>();
        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaCstA == null) mapaCstA = new HashMap<>();
        if (mapaCstB == null) mapaCstB = new HashMap<>();

        // Regime do portal decide a tabela de tributacao (nunca heuristica): SIMPLES -> 'B'
        // (CSOSN), NORMAL -> 'A' (CST). Ver reference_tributacao_regime.
        boolean simples = ehSimples(ctx.getConfig().getRegimeTributario());
        LOG.info("[LcWebProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL"));

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT ON (p.id) p.id, p.codigo, p.referencia, p.codigo_barras, p.nome, p.descricao, " +
                "p.pode_balanca, p.pode_fracionar, p.id_categoria, p.id_subcategoria, p.id_fabricante, p.id_unidade, " +
                "est.saldo, pre.preco_compra, pre.preco_custo, pre.preco_venda, " +
                "g.pis_saida, g.pis_saida_aliquota, g.cofins_saida, g.cofins_saida_aliquota, g.ipi_cst, g.ipi_aliquota, " +
                "n.codigo AS ncm_cod, ce.codigo AS cest_cod, cs.codigo AS cst_cod, cf.codigo AS cfop_cod " +
                "FROM public.produto p " +
                "LEFT JOIN public.produto_variacao var ON var.id_produto = p.id " +
                "LEFT JOIN public.produto_variacao_estoque est ON est.id_produto_variacao = var.id " +
                "LEFT JOIN public.produto_variacao_preco pre ON pre.id_produto_variacao = var.id " +
                "LEFT JOIN public.produto_tributacao trib ON trib.id_produto = p.id " +
                "LEFT JOIN public.grupo_tributacao_saida g ON g.id = trib.id_grupo_tributacao_saida " +
                "LEFT JOIN public.ncm n ON n.id = g.id_ncm " +
                "LEFT JOIN public.cest ce ON ce.id = g.id_cest " +
                "LEFT JOIN public.cst cs ON cs.id = g.id_cst " +
                "LEFT JOIN public.cfop cf ON cf.id = g.id_cfop " +
                "WHERE char_length(trim(p.nome)) >= 1 " +
                "ORDER BY p.id, var.id NULLS LAST, trib.id NULLS LAST");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, referencia, codigo_barras, nome, descricao, pode_balanca, pode_fracionado, " +
                "estoque, preco_compra, preco_custo, preco_venda, " +
                "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, trib_ipisaida, trib_ipialiqsaida, " +
                "id_categoria, id_subcategoria, id_fabricante, id_unidade, id_ncm, id_cest, id_cst, id_cfop, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigo  = s(rs.getString("codigo"));
                String ref     = s(rs.getString("referencia"));
                String barras  = s(rs.getString("codigo_barras"));
                String nome    = s(rs.getString("nome"));
                if (nome.isEmpty()) continue;
                String descr   = s(rs.getString("descricao"));
                boolean balanca   = rs.getBoolean("pode_balanca");
                boolean fracionar = rs.getBoolean("pode_fracionar");
                String pgCat   = rs.getString("id_categoria");
                String pgSub   = rs.getString("id_subcategoria");
                String pgFab   = rs.getString("id_fabricante");
                String pgUnid  = rs.getString("id_unidade");
                double estoque = clamp(rs.getDouble("saldo"));
                double prCompra= clamp(rs.getDouble("preco_compra"));
                double prCusto = clamp(rs.getDouble("preco_custo"));
                double prVenda = clamp(rs.getDouble("preco_venda"));
                String pis     = s(rs.getString("pis_saida"));
                double pisAliq = clamp(rs.getDouble("pis_saida_aliquota"));
                String cofins  = s(rs.getString("cofins_saida"));
                double cofAliq = clamp(rs.getDouble("cofins_saida_aliquota"));
                String ipi     = s(rs.getString("ipi_cst"));
                double ipiAliq = clamp(rs.getDouble("ipi_aliquota"));
                String ncm     = s(rs.getString("ncm_cod")).replaceAll("[^0-9]", "");
                String cest    = s(rs.getString("cest_cod")).replaceAll("[^0-9]", "");
                String cst     = s(rs.getString("cst_cod")).trim();

                Integer idCat  = mapaCat.get(pgCat);
                Integer idSub  = mapaSub.get(pgSub);
                Integer idFab  = mapaFab.get(pgFab);
                Integer idUnid = mapaUnid.get(pgUnid);
                Integer idNcm  = (ncm.length() == 8 && !ncm.equals("00000000")) ? mapaNcm.get(ncm) : null;
                Integer idCest = cest.length() == 7 ? mapaCest.get(cest) : null;

                // O regime do portal decide a tabela; o CFOP segue o mesmo codigo.
                Integer idCst = null; int idCfop = CFOP_VENDA;
                if (!cst.isEmpty()) {
                    idCst = resolverCst(cst, simples, mapaCstA, mapaCstB);
                    idCfop = stCfop(cst);
                }

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(ref, 50));
                    pst.setString(3, fit(barras, 15));
                    pst.setString(4, fit(nome, 250));
                    // 250 = tamanho real de produto.descricao no banco_novo.sql.
                    // Estava 260: os demais fit() deste step batem com o schema,
                    // so este passava 10 caracteres. Quem segurou foi o
                    // SaneadorTamanho ("valor ajustado, registro mantido"); sem
                    // essa rede, o produto teria sido rejeitado.
                    pst.setString(5, fit(descr, 250));
                    pst.setString(6, balanca   ? "S" : "0");
                    pst.setString(7, fracionar ? "S" : "0");
                    pst.setDouble(8, estoque);
                    pst.setDouble(9, prCompra);
                    pst.setDouble(10, prCusto);
                    pst.setDouble(11, prVenda);
                    pst.setString(12, fit(pis, 2));
                    pst.setDouble(13, pisAliq);
                    pst.setString(14, fit(cofins, 2));
                    pst.setDouble(15, cofAliq);
                    pst.setString(16, fit(ipi, 2));
                    pst.setDouble(17, ipiAliq);
                    setIntOrNull(pst, 18, idCat);
                    setIntOrNull(pst, 19, idSub);
                    setIntOrNull(pst, 20, idFab);
                    setIntOrNull(pst, 21, idUnid);
                    setIntOrNull(pst, 22, idNcm);
                    setIntOrNull(pst, 23, idCest);
                    setIntOrNull(pst, 24, idCst);
                    pst.setInt(25, idCfop);
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    LOG.warning("[LcWebProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    /**
     * O {@code id_cst} do destino para o código que veio do LC WEB, na tabela do regime.
     *
     * <p>A origem guarda <b>um código só</b> ({@code public.cst.codigo}), que pode ser um CSOSN
     * do SIMPLES (102, 500…) ou um CST do NORMAL (00, 40…) — depende de como a loja estava
     * cadastrada no LC WEB. Quem diz para onde converter é o <b>regime escolhido no portal</b>,
     * e cada lado tem o seu de-para.
     *
     * <p>Sem casar na tabela do regime, cai no código neutro dela: {@code 00} no NORMAL,
     * {@code 102} no SIMPLES.
     */
    static Integer resolverCst(String cst, boolean simples,
                               Map<String, Integer> mapaCstA, Map<String, Integer> mapaCstB) {
        if (simples) {
            Integer b = mapaCstB.get(codTribSimples(cst));
            return b != null ? b : mapaCstB.get("102");
        }
        Integer a = mapaCstA.get(codTribNormal(cst));
        return a != null ? a : mapaCstA.get("00");
    }

    /** Sem regime escolhido o padrão é SIMPLES, como no resto do worker. */
    static boolean ehSimples(String regime) {
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    private static int stCfop(String cst) {
        return (cst.equals("60") || cst.equals("500")) ? CFOP_ST : CFOP_VENDA;
    }
    /** CST normal → codigotributario tabela A. */
    private static String codTribNormal(String cst) {
        if (cst.equals("400")) return "41";
        if (cst.equals("500")) return "60";
        if (cst.equals("102")) return "00";
        return cst;
    }
    /** CSOSN simples → codigotributario tabela B. */
    private static String codTribSimples(String cst) {
        if (cst.equals("0") || cst.equals("10") || cst.equals("20")) return "102";
        if (cst.equals("40") || cst.equals("50") || cst.equals("51")) return "300";
        if (cst.equals("60")) return "500";
        if (cst.equals("90")) return "900";
        return cst;
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v > 100_000_000.0 || v < -100_000_000.0) return 0.0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback LcWebProdutoStep");
    }
}
