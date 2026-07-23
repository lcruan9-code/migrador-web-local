package br.com.lcsistemas.syspdv.conectpdv.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CONECT PDV (Firebird CADASTRODESCRICAO) → lc_sistemas.produto
 * produto.id = CODIGO (espelha o script). FKs via un/linkfornecedor/linksetor/linkfabricante.
 * CONECT PDV não tem NCM/CEST/CST (produtos sem dados fiscais).
 */
@SuppressWarnings("unchecked")
public class ConectPdvProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");

        Map<String, Integer>  mUnid = ctx.getMapaUnidade();
        Map<Integer, Integer> mForn = mapaInt(ctx, "mapaFornecedorConect");
        Map<Integer, Integer> mCat  = mapaInt(ctx, "mapaCategoriaConect");
        Map<Integer, Integer> mFab  = mapaInt(ctx, "mapaFabricanteConect");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, DESCRICAO, PRECO, CODIGOBARRAS, ESTOQUE, PRECOCOMPRA, ESTOQUEMINIMO, " +
                "DATA, PESOBRUTO, PESELIQUIDO, LOCALIZACAO, PRECOATACADO, REFERENCIA, " +
                "PRECOPROMOCIONAL, VENCIMENTOPROMOCAO, UN, LINKFORNECEDOR, LINKSETOR, LINKFABRICANTE " +
                "FROM CADASTRODESCRICAO");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "id, nome, preco_venda, codigo_barras, estoque, preco_compra, estoque_minimo, " +
                "datahora_cadastro, datahora_alteracao, peso_bruto, peso_liquido, `local`, " +
                "preco_venda2, referencia, preco_promocao, data_promocaofinal, " +
                "id_unidade, id_fornecedor, id_categoria, id_fabricante, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?, 1)");

            Timestamp agora = new Timestamp(System.currentTimeMillis());
            while (rs.next()) {
                int    codigo = rs.getInt("CODIGO");
                String nome   = s(rs.getString("DESCRICAO"));
                if (nome.isEmpty()) continue;
                double preco  = clamp(rs.getDouble("PRECO"));
                String barras = s(rs.getString("CODIGOBARRAS"));
                double estoque= clamp(rs.getDouble("ESTOQUE"));
                double custo  = clamp(rs.getDouble("PRECOCOMPRA"));
                double estMin = clamp(rs.getDouble("ESTOQUEMINIMO"));
                Timestamp dataCad = rs.getTimestamp("DATA");
                double pBruto = clamp(rs.getDouble("PESOBRUTO"));
                double pLiq   = clamp(rs.getDouble("PESELIQUIDO"));
                String local  = s(rs.getString("LOCALIZACAO"));
                double atac   = clamp(rs.getDouble("PRECOATACADO"));
                String ref    = s(rs.getString("REFERENCIA"));
                double promo  = clamp(rs.getDouble("PRECOPROMOCIONAL"));
                Date   venc   = safeGetDate(rs, "VENCIMENTOPROMOCAO");
                String un     = fit(ConectPdvUnidadeStep.corrigeUn(rs.getString("UN")), 6).toUpperCase();
                int    linkForn = rs.getInt("LINKFORNECEDOR");
                int    linkSet  = rs.getInt("LINKSETOR");
                int    linkFab  = rs.getInt("LINKFABRICANTE");

                try {
                    pst.setInt(1, codigo);
                    pst.setString(2, fit(nome.toUpperCase(), 120));
                    pst.setDouble(3, preco);
                    pst.setString(4, fit(barras, 15));
                    pst.setDouble(5, estoque);
                    pst.setDouble(6, custo);
                    pst.setDouble(7, estMin);
                    if (dataCad != null) pst.setTimestamp(8, dataCad); else pst.setTimestamp(8, agora);
                    pst.setTimestamp(9, agora);
                    pst.setDouble(10, pBruto);
                    pst.setDouble(11, pLiq);
                    pst.setString(12, fit(local, 80));
                    pst.setDouble(13, atac);
                    pst.setString(14, fit(ref, 50));
                    pst.setDouble(15, promo);
                    if (venc != null) pst.setDate(16, venc); else pst.setNull(16, Types.DATE);
                    setIntOrNull(pst, 17, un.isEmpty() ? null : mUnid.get(un));
                    setIntOrNull(pst, 18, linkForn != 0 ? mForn.get(linkForn) : null);
                    setIntOrNull(pst, 19, linkSet  != 0 ? mCat.get(linkSet)   : null);
                    setIntOrNull(pst, 20, linkFab  != 0 ? mFab.get(linkFab)   : null);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ConectPdvProdutoStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CADASTRODESCRICAO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String k) {
        Map<Integer, Integer> m = ctx.get(k); return m != null ? m : new HashMap<Integer, Integer>();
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ConectPdvProdutoStep");
    }
}
