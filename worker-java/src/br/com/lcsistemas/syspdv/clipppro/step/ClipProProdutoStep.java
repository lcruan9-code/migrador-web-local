package br.com.lcsistemas.syspdv.clipppro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CLIP PRO / CLIPP STORE (Firebird) → lc_sistemas.produto
 *
 * <p>Une TB_ESTOQUE (geral/preços/fiscal) com TB_EST_PRODUTO (NCM/CST/barras/estoque)
 * <b>através da ponte TB_EST_IDENTIFICADOR</b> — a fiscal não liga direto ao estoque:
 * <pre>
 *   TB_ESTOQUE.ID_ESTOQUE → TB_EST_IDENTIFICADOR.ID_ESTOQUE
 *   TB_EST_IDENTIFICADOR.ID_IDENTIFICADOR → TB_EST_PRODUTO.ID_IDENTIFICADOR
 * </pre>
 * Pega o menor ID_IDENTIFICADOR por estoque (1 linha por produto).
 *
 * <p>Mapeamentos do "SCRIPT ATUALIZADO": descricao←OBSERVACAO (limpa "cadastro inclu"),
 * preco_venda2←PRC_ATACADO, comissao←POR_COMISSAO, custo_medio←PRC_MEDIO,
 * trib_pissaida←CST_PIS, trib_cofinssaida←CST_COFINS, trib_genero←2 primeiros díg. do NCM.
 */
@SuppressWarnings("unchecked")
public class ClipProProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer>  mapaNcm     = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest    = ctx.getMapaCest();
        Map<String, Integer>  mapaCateg   = ctx.getMapaCategoria();   // String(ID_GRUPO) → id_categ
        Map<String, Integer>  mapaUnidade = ctx.getMapaUnidade();
        Map<Integer,Integer>  mapaForn    = ctx.getMapaFornecedor();
        Map<String, Integer>  mapaSub     = (Map<String, Integer>) ctx.get("mapaSubcategoria"); // String(ID_SUBGRUPO)→id
        Map<String, Integer>  mapaCstA    = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB    = (Map<String, Integer>) ctx.get("mapaCstB");
        Map<Integer,Integer>  mapaCfop    = (Map<Integer,Integer>) ctx.get("mapaCfop");

        if (mapaForn == null) mapaForn = new HashMap<>();
        if (mapaSub  == null) mapaSub  = new HashMap<>();
        if (mapaCstA == null) mapaCstA = new HashMap<>();
        if (mapaCstB == null) mapaCstB = new HashMap<>();
        if (mapaCfop == null) mapaCfop = new HashMap<>();

        final int CFOP_PADRAO_VENDA = 5102;
        final int CFOP_FALLBACK_ID  = 289;

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            // ID_SUBGRUPO nao existe em toda versao do Clip Pro: a base do job e67eeb0c
            // (17/09/2026) nao tem nem a TB_EST_SUBGRUPO nem esta coluna de ligacao — aquela
            // versao simplesmente nao tem subgrupo. Projetar NULL tipado no lugar mantem uma
            // consulta so' e o resto do step intocado (o rs.getInt devolve 0 e o lookup do
            // mapa nao acha nada, que e' exatamente o comportamento desejado).
            // O CAST nao e' enfeite: NULL sem tipo na lista do SELECT o Firebird recusa.
            String colSubgrupo = probeColumns(fb, "TB_ESTOQUE").contains("ID_SUBGRUPO")
                ? "e.ID_SUBGRUPO"
                : "CAST(NULL AS INTEGER) AS ID_SUBGRUPO";
            // CSOSN: o campo que vale e' o CSOSN_CFE (o script do setor passou a ler ele).
            // Bases antigas do Clip Pro so' tem CSOSN, entao a coluna e' sondada — o resto do
            // step nao muda, porque o alias entregue ao ResultSet continua CSOSN.
            java.util.Set<String> colsProduto = probeColumns(fb, "TB_EST_PRODUTO");
            String colCsosn = pick(colsProduto, "CSOSN_CFE", "CSOSN");
            String projCsosn = colCsosn == null
                ? "CAST(NULL AS VARCHAR(10)) AS CSOSN"
                : "p." + colCsosn.toUpperCase() + " AS CSOSN";
            rs = stFb.executeQuery(
                "SELECT e.ID_ESTOQUE, e.DESCRICAO, e.UNI_MEDIDA, e.PRC_VENDA, e.PRC_CUSTO, e.ID_TIPOITEM, " +
                "e.PRC_ATACADO, e.POR_COMISSAO, e.FRACIONADO, e.DT_CADAST, " +
                "e.ID_GRUPO, " + colSubgrupo + ", e.CFOP, e.CST_PIS, e.CST_COFINS, e.PIS, e.COFINS, " +
                "e.ULT_FORNEC, e.OBSERVACAO, " +
                "p.COD_BARRA, p.REFERENCIA, p.PRC_MEDIO, p.COD_NCM, p.COD_CEST, p.CST, " + projCsosn + ", " +
                "p.QTD_ATUAL, p.QTD_MINIM " +
                "FROM TB_ESTOQUE e " +
                "LEFT JOIN TB_EST_IDENTIFICADOR i ON i.ID_ESTOQUE = e.ID_ESTOQUE " +
                "  AND i.ID_IDENTIFICADOR = (SELECT MIN(i2.ID_IDENTIFICADOR) FROM TB_EST_IDENTIFICADOR i2 WHERE i2.ID_ESTOQUE = e.ID_ESTOQUE) " +
                "LEFT JOIN TB_EST_PRODUTO p ON p.ID_IDENTIFICADOR = i.ID_IDENTIFICADOR " +
                "WHERE CHAR_LENGTH(TRIM(e.DESCRICAO)) >= 1");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "datahora_cadastro,datahora_alteracao,codigo,nome,descricao," +
                "pode_fracionado,pode_balanca," +
                "preco_venda,preco_custo,custo_medio,preco_venda2,comissao," +
                "trib_pissaida,trib_cofinssaida,trib_pisaliqsaida,trib_cofinsaliqsaida,trib_genero," +
                "estoque,estoque_minimo,codigo_barras,referencia," +
                "id_ncm,id_cest,id_categoria,id_subcategoria,id_unidade,id_cfop,id_cst,id_fornecedor,tipo_produto,id_empresa)" +
                " VALUES (?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                int    idEst   = rs.getInt("ID_ESTOQUE");
                String descr   = rs.getString("DESCRICAO");
                String und     = rs.getString("UNI_MEDIDA");
                double prcVda  = clampPreco(rs.getDouble("PRC_VENDA"));
                double prcCst  = clampPreco(rs.getDouble("PRC_CUSTO"));
                double prcAtac = clampPreco(rs.getDouble("PRC_ATACADO"));
                double comiss  = clampPreco(rs.getDouble("POR_COMISSAO"));
                String fracRaw = rs.getString("FRACIONADO");
                Date   dtCad   = safeGetDate(rs, "DT_CADAST");
                int    idGrp   = rs.getInt("ID_GRUPO");
                int    idSub   = rs.getInt("ID_SUBGRUPO");
                String cfopStr = rs.getString("CFOP");
                String cstPis  = rs.getString("CST_PIS");
                String cstCof  = rs.getString("CST_COFINS");
                double pis     = clampPreco(rs.getDouble("PIS"));
                double cofins  = clampPreco(rs.getDouble("COFINS"));
                int    tipoItem= rs.getInt("ID_TIPOITEM");
                int    ultForn = rs.getInt("ULT_FORNEC");
                String obsRaw  = readClob(rs, "OBSERVACAO");

                String codBarra= rs.getString("COD_BARRA");
                String ref     = rs.getString("REFERENCIA");
                double prcMed  = clampPreco(rs.getDouble("PRC_MEDIO"));
                String ncm     = rs.getString("COD_NCM");
                String cest    = rs.getString("COD_CEST");
                String cst     = rs.getString("CST");
                String csosn   = rs.getString("CSOSN");
                double qtdAtual= clampPreco(rs.getDouble("QTD_ATUAL"));
                double estMin  = clampPreco(rs.getDouble("QTD_MINIM"));

                if (descr == null || descr.trim().isEmpty()) continue;

                String ncmClean  = ncm  != null ? ncm.trim().replaceAll("[^0-9]","")  : "";
                String cestClean = cest != null ? cest.trim().replaceAll("[^0-9]","") : "";
                Integer idNcm   = !ncmClean.isEmpty()  ? mapaNcm.get(ncmClean)   : null;
                Integer idCest  = !cestClean.isEmpty() ? mapaCest.get(cestClean) : null;
                Integer idCateg = mapaCateg.get(String.valueOf(idGrp));
                Integer idSubc  = mapaSub.get(String.valueOf(idSub));
                Integer idUnid  = (und != null) ? mapaUnidade.get(und.trim()) : null;
                Integer idForn  = mapaForn.get(ultForn);

                Integer idCstVal = null;
                if (cst != null && !cst.trim().isEmpty())   idCstVal = mapaCstA.get(cst.trim());
                if (idCstVal == null && csosn != null && !csosn.trim().isEmpty()) idCstVal = mapaCstB.get(csosn.trim());
                if (idCstVal == null) idCstVal = mapaCstB.get("102");

                int idCfopVal = CFOP_FALLBACK_ID;
                int cfopCode  = CFOP_PADRAO_VENDA;
                if (cfopStr != null) { try { cfopCode = Integer.parseInt(cfopStr.trim()); } catch (NumberFormatException ignored) {} }
                Integer cfopId = mapaCfop.get(cfopCode);
                if (cfopId != null) idCfopVal = cfopId;
                else { cfopId = mapaCfop.get(CFOP_PADRAO_VENDA); if (cfopId != null) idCfopVal = cfopId; }

                String tribGenero = ncmClean.length() >= 2 ? ncmClean.substring(0, 2) : "00";

                String obs = obsRaw != null ? obsRaw.trim() : "";
                if (obs.toLowerCase().contains("cadastro inclu")) obs = "";
                String descricaoCol = fit(obs, 260);

                String frac = "S".equalsIgnoreCase(fracRaw != null ? fracRaw.trim() : "") ? "S" : "N";

                // MEDIDO na base do cliente (16/12/2026, 1.820 itens): ID_TIPOITEM e' o tipo
                // de item da NF-e, e 9 = Servicos. Dos 147 itens cujo nome comeca com
                // "SERVICO", 136 tem ID_TIPOITEM=9, e so' 2 dos 1.673 restantes o tem.
                // A tabela TB_EST_SERVICO NAO serve para isso: traz peca (GRAMPO, TERMINAL
                // DE DIRECAO) tanto quanto servico — 74 dos 147 de um lado e 60 do outro.
                // Decisao do Ruan (16/12/2026): so' o campo fiscal manda. Os 11 servicos que
                // o cliente nao marcou vao como PRODUTO, igual estao no sistema antigo.
                // O AjusteGeralStep zera o estoque de quem e' SERVICO, no fim da migracao.
                String tipoProduto = tipoProduto(tipoItem);

                String barras = codBarra != null ? codBarra.trim().replaceAll("^0+","") : "";
                String codigoBarras = barras.length() <= 14 ? barras : "";
                String referencia   = (ref != null && !ref.trim().isEmpty()) ? ref.trim()
                                      : (barras.length() > 14 ? barras : "");

                try {
                    Timestamp ts = dtCad != null ? new Timestamp(dtCad.getTime()) : new Timestamp(System.currentTimeMillis());
                    pst.setTimestamp(1, ts);
                    pst.setString(2, String.valueOf(idEst));
                    pst.setString(3, fit(descr, 250));
                    pst.setString(4, descricaoCol);
                    pst.setString(5, frac);
                    pst.setString(6, "N");
                    pst.setDouble(7, prcVda);
                    pst.setDouble(8, prcCst);
                    pst.setDouble(9, prcMed);
                    pst.setDouble(10, prcAtac);
                    pst.setDouble(11, comiss);
                    pst.setString(12, fit(cstPis, 2));
                    pst.setString(13, fit(cstCof, 2));
                    pst.setDouble(14, pis);
                    pst.setDouble(15, cofins);
                    pst.setString(16, tribGenero);
                    pst.setDouble(17, qtdAtual);
                    pst.setDouble(18, estMin);
                    pst.setString(19, fit(codigoBarras, 15));
                    pst.setString(20, fit(referencia, 50));
                    if (idNcm   != null) pst.setInt(21, idNcm);   else pst.setNull(21, Types.INTEGER);
                    if (idCest  != null) pst.setInt(22, idCest);  else pst.setNull(22, Types.INTEGER);
                    if (idCateg != null) pst.setInt(23, idCateg); else pst.setNull(23, Types.INTEGER);
                    if (idSubc  != null) pst.setInt(24, idSubc);  else pst.setNull(24, Types.INTEGER);
                    if (idUnid  != null) pst.setInt(25, idUnid);  else pst.setNull(25, Types.INTEGER);
                    pst.setInt(26, idCfopVal);
                    if (idCstVal!= null) pst.setInt(27, idCstVal); else pst.setNull(27, Types.INTEGER);
                    if (idForn  != null) pst.setInt(28, idForn);  else pst.setNull(28, Types.INTEGER);
                    pst.setString(29, tipoProduto);
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    LOG.warning("[ClipProProdutoStep] id=" + idEst + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto id=" + idEst + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_ESTOQUE/TB_EST_PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    /** Lê BLOB de texto (OBSERVACAO) como String, tolerando blob binário/inacessível. */
    private static String readClob(ResultSet rs, String col) {
        try { return rs.getString(col); } catch (SQLException e) { return ""; }
    }

    private static double clampPreco(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v > 1_000_000.0 || v < -1_000_000.0) return 0.0;
        return v;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ClipProProdutoStep");
    }

    /** Tipo de item da NF-e: 09 = Servicos (00 revenda, 01 materia-prima, ... 99 outras). */
    static final int TIPOITEM_SERVICO = 9;

    /**
     * O que decide entre PRODUTO e SERVICO no destino.
     *
     * <p>MEDIDO na base do cliente (16/12/2026, 1.820 itens): dos 147 cujo nome comeca com
     * "SERVICO", 136 tem {@code ID_TIPOITEM = 9}, e so' 2 dos 1.673 restantes o tem. A
     * tabela {@code TB_EST_SERVICO} NAO serve para isso — traz peca (GRAMPO, TERMINAL DE
     * DIRECAO) tanto quanto servico, 74 dos 147 de um lado e 60 do outro.
     *
     * <p>Decisao do Ruan (16/12/2026): so' o campo fiscal manda. Os 11 servicos que o
     * cliente nao marcou na origem vao como PRODUTO, como estao no sistema antigo.
     */
    static String tipoProduto(int idTipoItem) {
        return idTipoItem == TIPOITEM_SERVICO ? "SERVICO" : "PRODUTO";
    }
}
