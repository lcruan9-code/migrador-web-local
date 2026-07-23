package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TESTOQUE) → lc_sistemas.produto
 *
 * Campos Firebird: controle, produto, codbarras, referencia,
 *   precocusto, precovenda, qtde, codtributacaoipi, codtributacaopis,
 *   percpis, perccofins, codtributacaocofins, descricaocomplementar,
 *   ativo, datahoracadastro, unidade, ncm, csosn, cest, grupo, marca,
 *   subgrupo, codfornecedor
 */
@SuppressWarnings("unchecked")
public class SgbrProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto MODIFY COLUMN referencia VARCHAR(60)", "expand referencia");

        Map<String, Integer> mapaNcm    = ctx.getMapaNcm();
        Map<String, Integer> mapaCest   = ctx.getMapaCest();
        Map<String, Integer> mapaCateg  = ctx.getMapaCategoria();
        Map<String, Integer> mapaUnid   = ctx.getMapaUnidade();
        Map<String, Integer> mapaFab    = (Map<String, Integer>) ctx.get("mapaFabricanteSgbr");
        Map<String, Integer> mapaSub    = (Map<String, Integer>) ctx.get("mapaSubcategoriaSgbr");
        Map<String, int[]>   mapaCst    = (Map<String, int[]>)   ctx.get("mapaCstSgbr");
        Map<String, Integer> mapaForn   = (Map<String, Integer>) ctx.get("mapaFornecedorSgbr");

        if (mapaNcm   == null) mapaNcm   = new HashMap<String, Integer>();
        if (mapaCest  == null) mapaCest  = new HashMap<String, Integer>();
        if (mapaCateg == null) mapaCateg = new HashMap<String, Integer>();
        if (mapaUnid  == null) mapaUnid  = new HashMap<String, Integer>();
        if (mapaFab   == null) mapaFab   = new HashMap<String, Integer>();
        if (mapaSub   == null) mapaSub   = new HashMap<String, Integer>();
        if (mapaCst   == null) mapaCst   = new HashMap<String, int[]>();
        if (mapaForn  == null) mapaForn  = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT controle, produto, codbarras, referencia, " +
                "precocusto, precovenda, qtde, " +
                "codtributacaoipi, codtributacaopis, percpis, perccofins, codtributacaocofins, " +
                "descricaocomplementar, ativo, datahoracadastro, " +
                "unidade, ncm, csosn, cest, grupo, marca, subgrupo, codfornecedor " +
                "FROM TESTOQUE WHERE CHAR_LENGTH(TRIM(produto)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, nome, codigo_barras, referencia, descricao, " +
                "estoque, preco_venda, preco_compra, preco_custo, " +
                "trib_ipisaida, trib_pissaida, trib_pisaliqsaida, " +
                "trib_cofinsaliqsaida, trib_cofinssaida, trib_genero, " +
                "ativo, datahora_cadastro, " +
                "id_unidade, id_ncm, id_cst, id_cfop, id_cest, " +
                "id_categoria, id_fabricante, id_subcategoria, id_fornecedor, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String controle   = s(rs.getString(1));
                String produto    = rs.getString(2);
                if (produto == null || produto.trim().isEmpty()) continue;
                produto = produto.trim();

                String codbarras  = s(rs.getString(3));
                String referencia = s(rs.getString(4));
                double precocusto = rs.getDouble(5);
                double precovenda = rs.getDouble(6);
                double qtde       = rs.getDouble(7);
                String ipi        = s(rs.getString(8));
                String pisC       = s(rs.getString(9));
                double percPis    = rs.getDouble(10);
                double percCof    = rs.getDouble(11);
                String cofinsC    = s(rs.getString(12));
                String descComp   = s(rs.getString(13));
                String ativoStr   = s(rs.getString(14));
                Timestamp dtCad   = null;
                try { dtCad = rs.getTimestamp(15); } catch (Exception ignored) {}
                String unidade    = s(rs.getString(16));
                String ncm        = s(rs.getString(17));
                String csosn      = s(rs.getString(18));
                String cest       = s(rs.getString(19));
                String grupo      = s(rs.getString(20));
                String marca      = s(rs.getString(21));
                String subgrupo   = s(rs.getString(22));
                String codForn    = s(rs.getString(23));

                // Normaliza codigo_barras: remove se igual ao controle ou à referencia
                if (!codbarras.isEmpty() && (codbarras.equals(controle) || codbarras.equals(referencia))) {
                    codbarras = "";
                }

                int ativo = "SIM".equalsIgnoreCase(ativoStr) ? 1 : 0;
                double custo = (precocusto >= 0) ? precocusto : 0.0;

                // trib_genero = 2 primeiros dígitos do NCM
                String genero = (ncm.length() >= 2) ? ncm.substring(0, 2) : "";

                // Resolução de FKs
                Integer idNcm   = mapaNcm.get(ncm);
                Integer idCest  = mapaCest.get(cest);
                Integer idCateg = mapaCateg.get(grupo.toUpperCase());
                Integer idUnid  = mapaUnid.get(unidade.toUpperCase());
                Integer idFab   = mapaFab.get(marca.toUpperCase());
                Integer idSub   = mapaSub.get(subgrupo.toUpperCase());
                Integer idForn  = mapaForn.get(codForn);

                // CST / CFOP
                int[] cstCfop = mapaCst.get(csosn);
                if (cstCfop == null) cstCfop = mapaCst.get("");
                int idCst  = (cstCfop != null) ? cstCfop[0] : 1;
                int idCfop = (cstCfop != null) ? cstCfop[1] : 289;

                Timestamp ts = (dtCad != null) ? dtCad : new Timestamp(System.currentTimeMillis());
                String codProd = controle.isEmpty() ? String.valueOf(ins + 100000) : controle;

                try {
                    pst.setString(1, codProd);
                    pst.setString(2, produto);
                    pst.setString(3, codbarras);
                    pst.setString(4, referencia);
                    pst.setString(5, descComp);
                    pst.setDouble(6, (qtde < -1000000 || qtde > 1000000) ? 0 : qtde);
                    pst.setDouble(7, precovenda);
                    pst.setDouble(8, custo);
                    pst.setDouble(9, custo);
                    pst.setString(10, ipi.isEmpty() ? "53" : ipi);
                    pst.setString(11, pisC.isEmpty() ? "07" : pisC);
                    pst.setDouble(12, percPis);
                    pst.setDouble(13, percCof);
                    pst.setString(14, cofinsC.isEmpty() ? "07" : cofinsC);
                    pst.setString(15, genero);
                    pst.setInt(16, ativo);
                    pst.setTimestamp(17, ts);
                    if (idUnid  != null) pst.setInt(18, idUnid);  else pst.setNull(18, Types.INTEGER);
                    if (idNcm   != null) pst.setInt(19, idNcm);   else pst.setNull(19, Types.INTEGER);
                    pst.setInt(20, idCst);
                    pst.setInt(21, idCfop);
                    if (idCest  != null) pst.setInt(22, idCest);  else pst.setNull(22, Types.INTEGER);
                    if (idCateg != null) pst.setInt(23, idCateg); else pst.setNull(23, Types.INTEGER);
                    if (idFab   != null) pst.setInt(24, idFab);   else pst.setNull(24, Types.INTEGER);
                    if (idSub   != null) pst.setInt(25, idSub);   else pst.setNull(25, Types.INTEGER);
                    if (idForn  != null) pst.setInt(26, idForn);  else pst.setNull(26, Types.INTEGER);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgbrProdutoStep] " + codProd + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTOQUE: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback SgbrProdutoStep");
    }
}
