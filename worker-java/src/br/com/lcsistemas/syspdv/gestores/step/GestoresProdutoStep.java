package br.com.lcsistemas.syspdv.gestores.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GESTORES (Postgres public.est_produto + est_produto_preco + est_estoque_saldo_mensal)
 * → lc_sistemas.produto
 *
 * Preço vem de est_produto_preco (1 linha por produto); estoque do saldo mensal mais
 * recente (DISTINCT ON ... ORDER BY data DESC). FKs resolvidas pelos mapas dos steps
 * anteriores. GESTORES não mapeia CST/CFOP.
 */
@SuppressWarnings("unchecked")
public class GestoresProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    /** Somar todos os locais — mesmo sentinela do portal (LOCAL_ESTOQUE_TODOS). */
    private static final int LOCAL_TODOS = -1;

    /**
     * Fragmento WHERE do saldo, conforme o local escolhido no portal.
     *
     * Interpolado, nao parametrizado, porque a consulta e' montada uma vez e o
     * valor e' um int do proprio worker — nunca texto do operador. Ainda assim
     * passa por Integer, entao nao ha como virar SQL.
     *
     * Sem escolha (null) soma todos: e' o unico padrao que nao zera estoque por
     * engano. O portal trava o Continuar antes disso, mas um job disparado por
     * fora (API, teste) nao pode cair num local inventado.
     */
    private String filtroLocal(MigracaoContext ctx) {
        Integer local = ctx.getConfig().getLocalEstoque();
        if (local == null || local == LOCAL_TODOS) {
            LOG.info("[GestoresProdutoStep] Estoque: somando TODOS os locais.");
            return "";
        }
        LOG.info("[GestoresProdutoStep] Estoque: apenas o local cod_local=" + local + ".");
        return " WHERE id_local IN (SELECT id_local FROM est_local_estoque WHERE cod_local = "
             + local.intValue() + ") ";
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<Integer, Integer> mCat  = mapaInt(ctx, "mapaCategoriaGestores");
        Map<Integer, Integer> mSub  = mapaInt(ctx, "mapaSubcategoriaGestores");
        Map<Integer, Integer> mFab  = mapaInt(ctx, "mapaFabricanteGestores");
        Map<Integer, Integer> mUnid = mapaInt(ctx, "mapaUnidadeGestores");
        Map<String, Integer>  mNcm  = mapaStr(ctx, "mapaNcmGestores");
        Map<String, Integer>  mCest = mapaStr(ctx, "mapaCestGestores");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.cod_produto, p.desc_produto, p.cod_barra, p.ncm, p.cest, " +
                "p.id_grupo, p.id_subgrupo, p.id_marca, p.id_unidade, " +
                "COALESCE(pp.preco_venda, p.preco_venda) AS preco_venda, " +
                "COALESCE(pp.preco_custo, p.preco_custo) AS preco_custo, " +
                "COALESCE(pp.preco_compra, p.preco_compra) AS preco_compra, " +
                "COALESCE(es.saldo, 0) AS estoque " +
                "FROM est_produto p " +
                "LEFT JOIN (SELECT DISTINCT ON (id_produto) id_produto, preco_venda, preco_custo, preco_compra " +
                "           FROM est_produto_preco ORDER BY id_produto) pp ON pp.id_produto = p.id_produto " +
                // Estoque por LOCAL (revisao do script do setor, 14/09/2026). Antes vinha
                // de est_estoque_saldo_mensal (ultimo saldo do mes), que e' historico, nao
                // saldo atual. Agora sai de est_estoque.saldo_atual, que tem uma linha por
                // (produto, local) — e por isso precisa saber DE QUAL local.
                //
                // SUM + GROUP BY serve os dois casos com um caminho so': com local
                // escolhido soma uma linha, somando todos soma todas. Dois caminhos
                // separados divergiriam na primeira manutencao.
                "LEFT JOIN (SELECT id_produto, SUM(saldo_atual) AS saldo " +
                "             FROM est_estoque " + filtroLocal(ctx) +
                "            GROUP BY id_produto) es ON es.id_produto = p.id_produto " +
                "WHERE length(desc_produto) >= 1");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, nome, descricao, codigo_barras, preco_custo, preco_venda, preco_compra, " +
                "estoque, id_subcategoria, id_fabricante, id_categoria, id_unidade, id_ncm, id_cest, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigo = rs.getString(1);
                String desc   = rs.getString(2);
                if (desc == null || desc.trim().isEmpty()) continue;
                String barra  = rs.getString(3);
                String ncm    = s(rs.getString(4)).replaceAll("[^0-9]", "");
                String cest   = s(rs.getString(5)).replaceAll("[^0-9]", "");
                int idGrupo   = rs.getInt(6);
                int idSubg    = rs.getInt(7);
                int idMarca   = rs.getInt(8);
                int idUnid    = rs.getInt(9);
                double prcVda = clamp(rs.getDouble(10));
                double prcCst = clamp(rs.getDouble(11));
                double prcCmp = clamp(rs.getDouble(12));
                double estoque= clamp(rs.getDouble(13));

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(desc, 250));
                    pst.setString(3, fit(desc, 250));
                    pst.setString(4, fit(barra, 15));
                    pst.setDouble(5, prcCst);
                    pst.setDouble(6, prcVda);
                    pst.setDouble(7, prcCmp);
                    pst.setDouble(8, estoque);
                    setIntOrNull(pst, 9,  mSub.get(idSubg));
                    setIntOrNull(pst, 10, mFab.get(idMarca));
                    setIntOrNull(pst, 11, mCat.get(idGrupo));
                    setIntOrNull(pst, 12, mUnid.get(idUnid));
                    setIntOrNull(pst, 13, mNcm.get(ncm));
                    setIntOrNull(pst, 14, mCest.get(cest));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GestoresProdutoStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo est_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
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

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback GestoresProdutoStep");
    }
}
