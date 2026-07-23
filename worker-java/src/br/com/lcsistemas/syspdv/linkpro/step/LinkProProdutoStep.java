package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * LINK PRO (Postgres public.produto) → lc_sistemas.produto
 *
 * <p>Espelha o bloco PRODUTO do script (linhas 268-284). Resolve FKs via mapas
 * montados pelos steps anteriores (mapaNcmLinkPro, mapaCestLinkPro,
 * mapaCategoriaLinkPro, mapaSubcategoriaLinkPro, mapaUnidadeLinkPro,
 * mapaFabricanteLinkPro, mapaFornecedorLinkPro, mapaCstA/B) e carrega em memória:
 * <ul>
 *   <li><b>estoque</b>: SUM(produto_setor_estoque.qtd_estoque) por id_produto;</li>
 *   <li><b>códigos de barras</b>: codigo_barras = cean antes do '/';
 *       referencia = 1 código alternativo de prod_cod_barras;
 *       se cean vazio, cai no 1º prod_cod_barras;</li>
 *   <li><b>descontos</b>: desconto_condicional_produto (id 3 tem prioridade, senão 12)
 *       → preco_venda2 = preco_venda*(1 - desconto_percentual/100),
 *       qtd_minimapv2 = qtd_minima_desconto.</li>
 * </ul>
 *
 * <p><b>CST/CFOP por REGIME</b> (script linhas 171-190):
 * <ul>
 *   <li>SIMPLES → tabela 'B': sit_trib_icms_simples vazio/null → '102'; senão o próprio;</li>
 *   <li>NORMAL → tabela 'A': vazio/null → '00', '102' → '00', '500' → '60', '400' → '41', senão null;</li>
 *   <li>CFOP (ambos): CASE id_cst(DESTINO) WHEN 9 THEN 355 WHEN 22 THEN 355 ELSE 289
 *       — é o id_cst do destino (id em lc_sistemas.cst), não o código de origem.</li>
 * </ul>
 */
@SuppressWarnings("unchecked")
public class LinkProProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer>  mNcm  = mapaStr(ctx, "mapaNcmLinkPro");
        Map<String, Integer>  mCest = mapaStr(ctx, "mapaCestLinkPro");
        Map<Integer, Integer> mCat  = mapaInt(ctx, "mapaCategoriaLinkPro");
        Map<Integer, Integer> mSub  = mapaInt(ctx, "mapaSubcategoriaLinkPro");
        Map<Integer, Integer> mUnid = mapaInt(ctx, "mapaUnidadeLinkPro");
        Map<Integer, Integer> mFab  = mapaInt(ctx, "mapaFabricanteLinkPro");
        Map<Integer, Integer> mForn = mapaInt(ctx, "mapaFornecedorLinkPro");
        Map<String, Integer>  mCstA = mapaStr(ctx, "mapaCstA");
        Map<String, Integer>  mCstB = mapaStr(ctx, "mapaCstB");

        Map<Integer, Double>       mEstoque = carregarEstoque(pg);
        Map<Integer, List<String>> mBarras  = carregarBarras(pg);
        Map<Integer, double[]>     mDesc    = carregarDescontos(pg);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, produto_codigo, cean, descricao, descricao_resumida, " +
                "preco_custo, preco_venda, qtd_estoque_minimo, aliquota_icms, " +
                "cod_ncm, cest, id_prod_subgrupo, id_prod_unidade, id_marca, id_fornecedor, " +
                "sit_trib_icms_simples, inativo, produto_pesado_caixa, produto_balanca " +
                "FROM produto WHERE length(trim(descricao)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "pode_lerpeso, pode_balanca, pode_fracionado, codigo, codigo_barras, referencia, " +
                "nome, estoque, trib_icmsaliqsaida, preco_custo, preco_venda, descricao, " +
                "estoque_minimo, id_ncm, id_subcategoria, id_categoria, id_unidade, id_fabricante, " +
                "id_fornecedor, id_cest, id_cst, id_cfop, id_empresa, ativo, " +
                "preco_venda2, preco_venda3, qtd_minimapv2, qtd_minimapv3) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,?,?)");

            while (rs.next()) {
                int    idProduto = rs.getInt("id_produto");
                String codigo    = s(rs.getString("produto_codigo"));
                String cean      = s(rs.getString("cean"));
                String descricao = s(rs.getString("descricao"));
                if (descricao.isEmpty()) continue;
                String descRes   = s(rs.getString("descricao_resumida"));
                double precoCusto = clamp(rs.getDouble("preco_custo"));
                double precoVenda = clamp(rs.getDouble("preco_venda"));
                double estMin     = clamp(rs.getDouble("qtd_estoque_minimo"));
                double icms       = clamp(rs.getDouble("aliquota_icms"));
                String codNcm     = s(rs.getString("cod_ncm")).replaceAll("[^0-9]", "");
                String cest       = s(rs.getString("cest")).replaceAll("[^0-9]", "");
                int    idSubgrupo = rs.getInt("id_prod_subgrupo");
                int    idUnidade  = rs.getInt("id_prod_unidade");
                int    idMarca    = rs.getInt("id_marca");
                int    idForn     = rs.getInt("id_fornecedor");
                String sitTrib    = rs.getString("sit_trib_icms_simples");
                boolean inativo   = isTrue(rs.getString("inativo"));
                boolean pesadoCx  = isTrue(rs.getString("produto_pesado_caixa"));
                boolean balanca   = isTrue(rs.getString("produto_balanca"));

                // ── Código de barras / referência ──
                String ceanBase = cean;
                int barra = ceanBase.indexOf('/');
                if (barra >= 0) ceanBase = ceanBase.substring(0, barra).trim();
                List<String> alts = mBarras.get(idProduto);
                String codigoBarras;
                String referencia = "";
                if (ceanBase.isEmpty()) {
                    if (alts != null && !alts.isEmpty()) {
                        codigoBarras = alts.get(0);
                        referencia   = primeiroDiferente(alts, codigoBarras);
                    } else {
                        codigoBarras = "";
                    }
                } else {
                    codigoBarras = ceanBase;
                    if (alts != null && !alts.isEmpty()) referencia = primeiroDiferente(alts, codigoBarras);
                }

                // ── Estoque ──
                Double est = mEstoque.get(idProduto);
                double estoque = est != null ? clamp(est) : 0;

                // ── Descontos ──
                double[] desc = mDesc.get(idProduto);
                Double precoVenda2 = null, qtdMin2 = null;
                if (desc != null) {
                    precoVenda2 = clamp(precoVenda - (precoVenda * (desc[0] / 100.0)));
                    qtdMin2     = clamp(desc[1]);
                }

                // ── FKs ──
                Integer idNcm  = codNcm.length() == 8 ? mNcm.get(codNcm) : null;
                Integer idCest = cest.length() == 7 ? mCest.get(cest) : null;
                Integer idSub  = mSub.get(idSubgrupo);
                Integer idCat  = mCat.get(idSubgrupo);
                Integer idUnid = mUnid.get(idUnidade);
                Integer idFab  = mFab.get(idMarca);
                Integer idFornDest = mForn.get(idForn);

                // ── CST/CFOP por regime + CFOP por id_cst do DESTINO ──
                Integer idCst = resolverCst(sitTrib, simples, mCstA, mCstB);
                Integer idCfop = (idCst != null) ? ((idCst == 9 || idCst == 22) ? CFOP_ST : CFOP_VENDA) : null;

                try {
                    pst.setString(1,  pesadoCx ? "S" : "N");     // pode_lerpeso
                    pst.setString(2,  balanca ? "S" : "N");      // pode_balanca
                    pst.setString(3,  balanca ? "S" : "N");      // pode_fracionado
                    pst.setString(4,  fit(codigo, 50));
                    pst.setString(5,  fit(codigoBarras, 15));
                    pst.setString(6,  fit(referencia, 50));
                    pst.setString(7,  fit(descricao, 250).toUpperCase());
                    pst.setDouble(8,  estoque);
                    pst.setDouble(9,  icms);
                    pst.setDouble(10, precoCusto);
                    pst.setDouble(11, precoVenda);
                    pst.setString(12, fit(descRes, 250));
                    pst.setDouble(13, estMin);
                    setIntOrNull(pst, 14, idNcm);
                    setIntOrNull(pst, 15, idSub);
                    setIntOrNull(pst, 16, idCat);
                    setIntOrNull(pst, 17, idUnid);
                    setIntOrNull(pst, 18, idFab);
                    setIntOrNull(pst, 19, idFornDest);
                    setIntOrNull(pst, 20, idCest);
                    setIntOrNull(pst, 21, idCst);
                    setIntOrNull(pst, 22, idCfop);
                    pst.setString(23, inativo ? "0" : "1");      // ativo
                    setDoubleOrNull(pst, 24, precoVenda2);
                    setDoubleOrNull(pst, 25, null);              // preco_venda3
                    setDoubleOrNull(pst, 26, qtdMin2);
                    setDoubleOrNull(pst, 27, null);              // qtd_minimapv3
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LinkProProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // Script (linha 284): zera referencia igual ao codigo_barras
        execIgnore(my, "UPDATE lc_sistemas.produto SET referencia = '' WHERE referencia = codigo_barras",
            "referencia=barras");
        try { my.commit(); } catch (SQLException e) { /* ignora */ }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SUM(qtd_estoque) por id_produto de produto_setor_estoque. */
    private static Map<Integer, Double> carregarEstoque(Connection pg) {
        Map<Integer, Double> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, SUM(qtd_estoque) FROM produto_setor_estoque GROUP BY id_produto");
            while (rs.next()) {
                int id = rs.getInt(1);
                double q = rs.getDouble(2);
                if (id > 0) mapa.put(id, q);
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProProdutoStep] estoque: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** id_produto → lista de codigo_barra (alternativos) de prod_cod_barras. */
    private static Map<Integer, List<String>> carregarBarras(Connection pg) {
        Map<Integer, List<String>> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, codigo_barra FROM prod_cod_barras " +
                "WHERE codigo_barra IS NOT NULL ORDER BY id_produto");
            while (rs.next()) {
                int id = rs.getInt(1);
                String cb = rs.getString(2);
                if (id <= 0 || cb == null) continue;
                cb = cb.trim();
                if (cb.isEmpty()) continue;
                List<String> l = mapa.get(id);
                if (l == null) { l = new ArrayList<>(); mapa.put(id, l); }
                if (!l.contains(cb)) l.add(cb);
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProProdutoStep] barras: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * id_produto → {desconto_percentual, qtd_minima_desconto} de
     * desconto_condicional_produto (id_desconto_condicional 3 tem prioridade sobre 12).
     */
    private static Map<Integer, double[]> carregarDescontos(Connection pg) {
        Map<Integer, double[]> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, id_desconto_condicional, desconto_percentual, qtd_minima_desconto " +
                "FROM desconto_condicional_produto WHERE id_desconto_condicional IN (3, 12)");
            while (rs.next()) {
                int id   = rs.getInt(1);
                int cond = rs.getInt(2);
                double pct = rs.getDouble(3);
                double qtd = rs.getDouble(4);
                if (id <= 0) continue;
                // cond=3 sempre sobrescreve; cond=12 só entra se ainda não há registro.
                if (cond == 3 || !mapa.containsKey(id)) {
                    mapa.put(id, new double[]{ pct, qtd });
                }
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProProdutoStep] descontos: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * Resolve o id_cst do DESTINO conforme o regime (espelha o if-chain do script).
     * SIMPLES usa tabela 'B' (mapaCstB); NORMAL usa tabela 'A' (mapaCstA).
     */
    private static Integer resolverCst(String sitRaw, boolean simples,
                                       Map<String, Integer> mCstA, Map<String, Integer> mCstB) {
        String sit = sitRaw == null ? "" : sitRaw.trim();
        String num = sit.replaceAll("[^0-9]", "");
        if (simples) {
            String cod = sit.isEmpty() ? "102" : sit;
            return mCstB.get(cod);
        }
        String cod;
        if (sit.isEmpty()) cod = "00";
        else switch (num) {
            case "102": cod = "00"; break;
            case "500": cod = "60"; break;
            case "400": cod = "41"; break;
            default:    cod = null;
        }
        return cod != null ? mCstA.get(cod) : null;
    }

    /** Primeiro código da lista diferente do escolhido; "" se não houver. */
    private static String primeiroDiferente(List<String> alts, String escolhido) {
        for (String a : alts) {
            if (a != null && !a.equals(escolhido)) return a;
        }
        return "";
    }

    private static Map<String, Integer> mapaStr(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }

    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Map<Integer, Integer> m = ctx.get(chave);
        return m != null ? m : new HashMap<Integer, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    private static void setDoubleOrNull(PreparedStatement pst, int idx, Double v) throws SQLException {
        if (v != null) pst.setDouble(idx, v); else pst.setNull(idx, Types.DOUBLE);
    }

    private static boolean isTrue(String v) {
        if (v == null) return false;
        String t = v.trim().toLowerCase();
        return t.equals("1") || t.equals("t") || t.equals("true") || t.equals("s") || t.equals("y");
    }

    /** Limita valores absurdos que estouram double(12,4) do destino. */
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback LinkProProdutoStep");
    }
}
