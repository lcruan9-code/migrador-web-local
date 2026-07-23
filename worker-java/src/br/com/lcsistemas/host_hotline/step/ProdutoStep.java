package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.produtos) -> lc_sistemas.produto
 *
 * Le todos os campos de produtos. Resolve FKs via mapas carregados pelos steps anteriores:
 *   mapaNcm, mapaCest, mapaGrupoIdToCategoria, mapaMarcaIdToFabricante,
 *   mapaUnidade(upper), mapaSubgrupoIdToSub, mapaCstA/B.
 *
 * CST/CFOP: tenta SIMPLES (csosn tabela B) depois NORMAL (cst tabela A). NORMAL vence.
 * Auto-increment destino: 100000.
 * Correcoes pos-insert: remove referencias/barras duplicadas de codigo.
 */
@SuppressWarnings("unchecked")
public class ProdutoStep extends StepBase {

    @Override
    public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer>  mapaNcm      = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest     = ctx.getMapaCest();
        Map<Integer, Integer> mapaGrupoCat = (Map<Integer, Integer>) ctx.get("mapaGrupoIdToCategoria");
        Map<Integer, Integer> mapaMarcaFab = (Map<Integer, Integer>) ctx.get("mapaMarcaIdToFabricante");
        Map<String, Integer>  mapaUnidade  = ctx.getMapaUnidade();
        Map<Integer, Integer> mapaSubId    = (Map<Integer, Integer>) ctx.get("mapaSubgrupoIdToSub");
        Map<String, Integer>  mapaCstA     = (Map<String, Integer>)  ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB     = (Map<String, Integer>)  ctx.get("mapaCstB");

        if (mapaGrupoCat == null) mapaGrupoCat = new HashMap<Integer, Integer>();
        if (mapaMarcaFab == null) mapaMarcaFab = new HashMap<Integer, Integer>();
        if (mapaSubId    == null) mapaSubId    = new HashMap<Integer, Integer>();
        if (mapaCstA     == null) mapaCstA     = new HashMap<String, Integer>();
        if (mapaCstB     == null) mapaCstB     = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id_produto, " +
                "CASE WHEN CHAR_LENGTH(TRIM(barras))>=1 THEN barras ELSE barras_cx END AS codigo_barras, " +
                "produto, descricao_complementar, " +
                "CASE WHEN CHAR_LENGTH(TRIM(referencia))>=1 THEN referencia " +
                "     WHEN referencia=gtin THEN '' " +
                "     ELSE COALESCE(gtin,'') END AS ref, " +
                "estoque, valor_venda, valor_compra, custo, " +
                "SUBSTRING(ncm FROM 1 FOR 2) AS genero, " +
                "peso_liquido, peso_bruto, red_base_icms, " +
                "CASE WHEN status='INATIVO' THEN 0 ELSE 1 END AS ativo, " +
                "minimo, comissao_vista, desconto, " +
                "dt_cadastro, origem, icms, " +
                "CASE WHEN CHAR_LENGTH(cst_piscofins_saida)=1 " +
                "     THEN '0' || cst_piscofins_saida " +
                "     ELSE cst_piscofins_saida END AS pis_saida, " +
                "aliq_pis_saida, aliq_cofins_saida, cst_ipi, aliq_fcp, ipi_perc, " +
                "valor_atacado, localizacao, valor_promocional, valor_aprazo, " +
                "REPLACE(REPLACE(ncm,',',''),'.','') AS ncm_clean, cest, " +
                "grupo, marca, unidade_comecial, subgrupo, cst, csosn " +
                "FROM PRODUTOS WHERE CHAR_LENGTH(TRIM(produto)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo,codigo_barras,nome,descricao,referencia," +
                "estoque,preco_venda,preco_compra,preco_custo," +
                "trib_genero,peso_liquido,peso_bruto,trib_icmsaliqredbasecalcsaida," +
                "ativo,estoque_minimo,comissao_valor,desconto_max,datahora_cadastro," +
                "origem_produto,trib_icmsaliqsaida," +
                "trib_pissaida,trib_pisaliqsaida,trib_cofinssaida,trib_cofinsaliqsaida," +
                "trib_ipisaida,trib_icmsfcpaliq,trib_ipialiqsaida," +
                "preco_venda2,local,preco_promocao,preco_venda3," +
                "id_ncm,id_cest,id_categoria,id_fabricante,id_unidade," +
                "id_cfop,id_cst,id_subcategoria,id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                int    idProduto  = rs.getInt(1);
                String barras     = rs.getString(2);
                String produto    = rs.getString(3);
                if (produto == null || produto.trim().isEmpty()) continue;
                String descComp   = rs.getString(4);
                String ref        = rs.getString(5);
                double estoque    = rs.getDouble(6);
                double vlrVenda   = rs.getDouble(7);
                double vlrCompra  = rs.getDouble(8);
                double custo      = rs.getDouble(9);
                String genero     = rs.getString(10);
                double pesoLiq    = rs.getDouble(11);
                double pesoBrt    = rs.getDouble(12);
                double redBase    = rs.getDouble(13);
                int    ativo      = rs.getInt(14);
                double minimo     = rs.getDouble(15);
                double comissao   = rs.getDouble(16);
                double desconto   = rs.getDouble(17);
                Timestamp dtCad   = rs.getTimestamp(18);
                String origem     = rs.getString(19);
                double icms       = rs.getDouble(20);
                String pisSaida   = rs.getString(21);
                double aliqPis    = rs.getDouble(22);
                double aliqCof    = rs.getDouble(23);
                String cstIpi     = rs.getString(24);
                double aliqFcp    = rs.getDouble(25);
                double ipiPerc    = rs.getDouble(26);
                double vlrAtacado = rs.getDouble(27);
                String local      = rs.getString(28);
                double vlrPromo   = rs.getDouble(29);
                double vlrAprazo  = rs.getDouble(30);
                String ncmClean   = rs.getString(31);
                String cest       = rs.getString(32);
                int    grupoId    = rs.getInt(33);
                int    marcaId    = rs.getInt(34);
                String undDesc    = rs.getString(35);
                int    subgrupoId = rs.getInt(36);
                String cstVal     = rs.getString(37);
                String csosnVal   = rs.getString(38);

                // Resolve FKs
                Integer idNcm  = (ncmClean != null && ncmClean.length() == 8) ? mapaNcm.get(ncmClean.trim()) : null;
                Integer idCest = (cest != null && !cest.trim().isEmpty()) ? mapaCest.get(cest.trim()) : null;
                Integer idCat  = mapaGrupoCat.get(grupoId);
                Integer idFab  = mapaMarcaFab.get(marcaId);
                Integer idUnid = (undDesc != null) ? mapaUnidade.get(undDesc.trim().toUpperCase()) : null;
                Integer idSub  = mapaSubId.get(subgrupoId);

                // CST/CFOP conforme o REGIME selecionado no portal (.txt: bloco SIMPLES vs NORMAL):
                //   SIMPLES -> join por csosn na cst tabela 'B'
                //   NORMAL  -> join por cst (tratado) na cst tabela 'A'
                // O CFOP e decidido pelo csosn em ambos os regimes (igual ao .txt).
                boolean simples  = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
                String  csosnStr = (csosnVal != null) ? csosnVal.trim() : "";

                Integer idCstFinal;
                int     idCfopFinal;
                if (simples) {
                    idCstFinal  = mapaCstB.get(csosnStr);
                    idCfopFinal = ("60".equals(csosnStr) || "500".equals(csosnStr)) ? 355 : 289;
                } else {
                    String cstNorm = (cstVal == null || cstVal.trim().isEmpty()) ? "00"
                                   : cstVal.trim().length() == 3 ? cstVal.trim().substring(1) : cstVal.trim();
                    idCstFinal  = mapaCstA.get(cstNorm);
                    idCfopFinal = ("60".equals(csosnStr)||"500".equals(csosnStr)||"560".equals(csosnStr)||
                                   "260".equals(csosnStr)||"160".equals(csosnStr)) ? 355 : 289;
                }

                if (genero == null) genero = "";
                String codigoBarras = (barras != null && barras.trim().length() <= 14) ? barras.trim() : "";
                Timestamp ts = (dtCad != null) ? dtCad : new Timestamp(System.currentTimeMillis());

                try {
                    pst.setString(1, String.valueOf(idProduto));
                    pst.setString(2, codigoBarras);
                    pst.setString(3, produto.trim());
                    pst.setString(4, descComp != null ? descComp.trim() : "");
                    pst.setString(5, ref != null ? ref.trim() : "");
                    pst.setDouble(6, estoque);
                    pst.setDouble(7, vlrVenda);
                    pst.setDouble(8, vlrCompra);
                    pst.setDouble(9, custo);
                    pst.setString(10, genero.trim());
                    pst.setDouble(11, pesoLiq);
                    pst.setDouble(12, pesoBrt);
                    pst.setDouble(13, redBase);
                    pst.setInt(14, ativo);
                    pst.setDouble(15, minimo);
                    pst.setDouble(16, comissao);
                    pst.setDouble(17, desconto);
                    pst.setTimestamp(18, ts);
                    pst.setString(19, fit(origem, 1));
                    pst.setDouble(20, icms);
                    pst.setString(21, fit(pisSaida != null ? pisSaida : "00", 2));
                    pst.setDouble(22, aliqPis);
                    pst.setString(23, fit(pisSaida != null ? pisSaida : "00", 2));
                    pst.setDouble(24, aliqCof);
                    pst.setString(25, fit(cstIpi, 2));
                    pst.setDouble(26, aliqFcp);
                    pst.setDouble(27, ipiPerc);
                    pst.setDouble(28, vlrAtacado);
                    pst.setString(29, local != null ? local.trim() : "");
                    pst.setDouble(30, vlrPromo);
                    pst.setDouble(31, vlrAprazo);
                    if (idNcm  != null) pst.setInt(32, idNcm);  else pst.setNull(32, Types.INTEGER);
                    if (idCest != null) pst.setInt(33, idCest); else pst.setNull(33, Types.INTEGER);
                    if (idCat  != null) pst.setInt(34, idCat);  else pst.setNull(34, Types.INTEGER);
                    if (idFab  != null) pst.setInt(35, idFab);  else pst.setNull(35, Types.INTEGER);
                    if (idUnid != null) pst.setInt(36, idUnid); else pst.setNull(36, Types.INTEGER);
                    pst.setInt(37, idCfopFinal);
                    if (idCstFinal != null) pst.setInt(38, idCstFinal); else pst.setNull(38, Types.INTEGER);
                    if (idSub != null) pst.setInt(39, idSub); else pst.setNull(39, Types.INTEGER);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProdutoStep] Erro id_produto=" + idProduto + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Correcoes pos-insert (equivalente ao SQL de correcao de codigos)
        execIgnore(my, "UPDATE lc_sistemas.produto SET referencia='' " +
            "WHERE TRIM(LEADING '0' FROM codigo_barras) = TRIM(LEADING '0' FROM referencia) " +
            "AND LENGTH(TRIM(referencia)) > 0", "corr ref=barras");
        execIgnore(my, "UPDATE lc_sistemas.produto SET codigo_barras='' " +
            "WHERE TRIM(LEADING '0' FROM codigo_barras) = TRIM(LEADING '0' FROM codigo) " +
            "AND LENGTH(TRIM(codigo_barras)) > 0", "corr barras=cod");
        execIgnore(my, "UPDATE lc_sistemas.produto SET referencia='' " +
            "WHERE TRIM(LEADING '0' FROM referencia) = TRIM(LEADING '0' FROM codigo) " +
            "AND LENGTH(TRIM(referencia)) > 0", "corr ref=cod");
        try { my.commit(); } catch (SQLException e) { /* ignorado */ }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}
