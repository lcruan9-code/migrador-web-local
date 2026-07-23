package br.com.lcsistemas.syspdv.trido.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TRIDO (Postgres public.pecas) → lc_sistemas.produto
 *
 * CST derivado de cod_classesimpostossaida (=5 → tributado; senão → ST), por regime;
 * id_cfop 355 (ST) / 289 (normal). obs → ref_cruzada1 (coluna alargada p/ varchar(2380)).
 * FKs resolvidas pelos mapas dos steps anteriores. Sem receber/pagar.
 */
@SuppressWarnings("unchecked")
public class TridoProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer>  mNcm  = ctx.getMapaNcm();
        Map<String, Integer>  mUnid = ctx.getMapaUnidade();
        Map<String, Integer>  mCest = ctx.getMapaCest();
        Map<Integer, Integer> mFab  = (Map<Integer, Integer>) ctx.get("mapaFabricanteTrido");
        if (mFab == null) mFab = new HashMap<>();
        Map<String, Integer>  mCstCod = carregarCstPorCodigo(my);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cod_pecas, codfabricante, nome, codbarrasean, localizacao, " +
                "vlrcusto, vlrvenda, qtd, qtdmin, qtdmax, obsbalcao, obs, " +
                "vlrvendab, vlrvendac, vlrvendad, cod_fabricantes, unidade, codncm, codcest, " +
                "cod_classesimpostossaida " +
                "FROM public.pecas WHERE length(trim(nome)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, referencia, nome, descricao, codigo_barras, `local`, " +
                "preco_custo, preco_venda, estoque, estoque_minimo, estoque_max, " +
                "observacoes, ref_cruzada1, preco_venda2, preco_venda3, preco_venda4, " +
                "id_fabricante, id_unidade, id_ncm, id_cest, id_cst, id_cfop, id_empresa) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?,?, 1)");

            while (rs.next()) {
                int    codPeca = rs.getInt("cod_pecas");
                String nome    = s(rs.getString("nome"));
                if (nome.isEmpty()) continue;
                String refFab  = s(rs.getString("codfabricante"));
                String barras  = s(rs.getString("codbarrasean"));
                String local   = s(rs.getString("localizacao"));
                double custo   = clamp(rs.getDouble("vlrcusto"));
                double venda   = clamp(rs.getDouble("vlrvenda"));
                double estoque = clamp(rs.getDouble("qtd"));
                double estMin  = clamp(rs.getDouble("qtdmin"));
                double estMax  = clamp(rs.getDouble("qtdmax"));
                String obsBal  = s(rs.getString("obsbalcao"));
                String obs     = s(rs.getString("obs"));            // → ref_cruzada1 (longo)
                double venda2  = clamp(rs.getDouble("vlrvendab"));
                double venda3  = clamp(rs.getDouble("vlrvendac"));
                double venda4  = clamp(rs.getDouble("vlrvendad"));
                int    codFab  = rs.getInt("cod_fabricantes");
                String und     = fit(s(rs.getString("unidade")), 6).toUpperCase();
                String ncm     = s(rs.getString("codncm")).replaceAll("[^0-9]", "");
                if (!ncm.isEmpty()) { while (ncm.length() < 8) ncm = "0" + ncm; }
                String cest    = s(rs.getString("codcest")).replaceAll("[^0-9]", "");
                int    codClasse = rs.getInt("cod_classesimpostossaida");

                boolean tributado = (codClasse == 5);
                String cstCod = simples ? (tributado ? "102" : "500") : (tributado ? "00" : "60");
                Integer idCst = mCstCod.get(cstCod);
                int     idCfop = tributado ? 289 : 355;

                try {
                    pst.setString(1, fit(String.valueOf(codPeca), 50));
                    pst.setString(2, fit(refFab, 50));
                    pst.setString(3, fit(nome, 120));
                    pst.setString(4, fit(nome, 250));
                    pst.setString(5, fit(barras, 15));
                    pst.setString(6, fit(local, 80));
                    pst.setDouble(7, custo);
                    pst.setDouble(8, venda);
                    pst.setDouble(9, estoque);
                    pst.setDouble(10, estMin);
                    pst.setDouble(11, estMax);
                    pst.setString(12, fit(obsBal, 255));
                    pst.setString(13, fit(obs, 2380));                // ref_cruzada1 (alargado)
                    pst.setDouble(14, venda2);
                    pst.setDouble(15, venda3);
                    pst.setDouble(16, venda4);
                    setIntOrNull(pst, 17, codFab != 0 ? mFab.get(codFab) : null);
                    setIntOrNull(pst, 18, und.isEmpty() ? null : mUnid.get(und));
                    setIntOrNull(pst, 19, ncm.length() == 8 ? mNcm.get(ncm) : null);
                    setIntOrNull(pst, 20, cest.length() == 7 ? mCest.get(cest) : null);
                    setIntOrNull(pst, 21, idCst);
                    pst.setInt(22, idCfop);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TridoProdutoStep] cod=" + codPeca + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codPeca + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pecas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Map<String, Integer> carregarCstPorCodigo(Connection my) {
        Map<String, Integer> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario FROM lc_sistemas.cst");
            while (rs.next()) { String c = rs.getString(2); if (c != null) m.put(c.trim(), rs.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[TridoProdutoStep] cst: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback TridoProdutoStep");
    }
}
