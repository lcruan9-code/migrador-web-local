package br.com.lcsistemas.syspdv.better.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * BETTER DESKTOP (SQL Server dbo.cadastroprodutosbd) → lc_sistemas.produto
 *
 * <p>SCRIPT.txt (linhas 123-133) — INSERT:
 * codigo←idcadastroprodutos, codigo_barras←ean, referencia←referencia, nome←nome,
 * descricao←nome, estoque←saldosbd.quantidade (por codigoproduto), preco_venda←precovenda,
 * id_empresa=1. FKs resolvidas pelos mapas dos steps anteriores:
 * id_categoria (grupoprodutos_idgrupoprodutos → categoria), id_unidade (unvenda → unidade),
 * id_fabricante (marcasidmarca → fabricante), id_cest (codigocest → cest),
 * id_ncm (codigoncm → ncmbd.idncm → ncm). Filtro length(nome)&gt;=1.
 *
 * <p><b>Tributação:</b> o SCRIPT NÃO grava CST/CFOP no produto — a tributação é
 * atribuída pelo GrupoTributacaoStep (NOVOGRUPOTRIB2) ao final, por NCM.
 *
 * <p><b>Estoque:</b> saldosbd é 1 linha por produto neste banco, mas usamos SUM por
 * codigoproduto para ser robusto a múltiplos depósitos (evita duplicar a linha do produto).
 */
@SuppressWarnings("unchecked")
public class BetterProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaCat  = (Map<String, Integer>) ctx.get("mapaCategoriaBetter");
        Map<String, Integer> mapaFab  = (Map<String, Integer>) ctx.get("mapaFabricanteBetter");
        Map<String, Integer> mapaUnid = (Map<String, Integer>) ctx.get("mapaUnidadeBetter");
        Map<String, Integer> mapaCest = (Map<String, Integer>) ctx.get("mapaCestBetter");
        Map<String, Integer> mapaNcm  = (Map<String, Integer>) ctx.get("mapaNcmBetter");
        if (mapaCat  == null) mapaCat  = new HashMap<>();
        if (mapaFab  == null) mapaFab  = new HashMap<>();
        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();
        if (mapaNcm  == null) mapaNcm  = new HashMap<>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(c.idcadastroprodutos AS VARCHAR(50)) AS codigo, " +
                "CAST(c.ean AS VARCHAR(50)) AS ean, CAST(c.referencia AS VARCHAR(60)) AS referencia, " +
                "c.nome, c.precovenda, ISNULL(s.q, 0) AS estoque, " +
                "CAST(c.grupoprodutos_idgrupoprodutos AS VARCHAR(30)) AS grupo, " +
                "CAST(c.marcasidmarca AS VARCHAR(30)) AS marca, " +
                "CAST(c.codigoncm AS VARCHAR(30)) AS codigoncm, " +
                "CAST(c.codigocest AS VARCHAR(20)) AS codigocest, " +
                "LTRIM(RTRIM(c.unvenda)) AS unvenda " +
                "FROM dbo.cadastroprodutosbd c " +
                "LEFT JOIN (SELECT codigoproduto, SUM(quantidade) AS q FROM dbo.saldosbd GROUP BY codigoproduto) s " +
                "  ON s.codigoproduto = c.idcadastroprodutos " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(c.nome,'')))) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, referencia, nome, descricao, estoque, preco_venda, " +
                "id_categoria, id_unidade, id_fabricante, id_cest, id_ncm, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigo    = s(rs.getString("codigo"));
                String ean       = s(rs.getString("ean"));
                String referencia = s(rs.getString("referencia"));
                String nome      = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                double precovenda = clamp(rs.getDouble("precovenda"));
                double estoque   = clamp(rs.getDouble("estoque"));
                String grupo     = s(rs.getString("grupo"));
                String marca     = s(rs.getString("marca"));
                String codigoncm = s(rs.getString("codigoncm"));
                String codigocest = s(rs.getString("codigocest")).replaceAll("[^0-9]", "");
                String unidade   = s(rs.getString("unvenda")).toUpperCase();

                Integer idCat  = mapaCat.get(grupo);
                Integer idFab  = mapaFab.get(marca);
                Integer idUnid = mapaUnid.get(unidade);
                Integer idCest = codigocest.length() == 7 ? mapaCest.get(codigocest) : null;
                Integer idNcm  = mapaNcm.get(codigoncm);

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(ean, 15));
                    pst.setString(3, fit(referencia, 50));
                    pst.setString(4, fit(nome, 250));
                    pst.setString(5, fit(nome, 250));          // descricao ← nome
                    pst.setDouble(6, estoque);
                    pst.setDouble(7, precovenda);
                    setIntOrNull(pst, 8, idCat);
                    setIntOrNull(pst, 9, idUnid);
                    setIntOrNull(pst, 10, idFab);
                    setIntOrNull(pst, 11, idCest);
                    setIntOrNull(pst, 12, idNcm);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[BetterProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadastroprodutosbd: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback BetterProdutoStep");
    }
}
