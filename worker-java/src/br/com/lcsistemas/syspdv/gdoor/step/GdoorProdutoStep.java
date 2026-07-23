package br.com.lcsistemas.syspdv.gdoor.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GDoor (Firebird ESTOQUE) → lc_sistemas.produto
 *
 * Tabela origem: ESTOQUE
 *   CODIGO, BARRAS, DESCRICAO, CARACTERISTICAS, COR, TAMANHO, COD_FABRICANTE,
 *   UND, COD_NCM, COD_CEST, GRUPO, ST, SITUACAO, DATA_CADASTRO,
 *   QTD, PRECO_VENDA, PRECO_CUSTO, CUSTO_MEDIO, PRECO_ATACADO,
 *   PIS_CODIGO, COFINS_CODIGO, COD_ANP, FORNECEDOR (nome do fornecedor)
 */
@SuppressWarnings("unchecked")
public class GdoorProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaNcm      = ctx.getMapaNcm();
        Map<String, Integer> mapaCest     = ctx.getMapaCest();
        Map<String, Integer> mapaCategoria = ctx.getMapaCategoria();
        Map<String, Integer> mapaUnidade  = ctx.getMapaUnidade();
        @SuppressWarnings("unchecked")
        Map<String, Integer> mapaForn     = (Map<String, Integer>) ctx.get("mapaFornecedorGdoor"); // NOME_UPPER → id
        @SuppressWarnings("unchecked")
        Map<String, Integer> mapaCstA     = (Map<String, Integer>) ctx.get("mapaCstA");
        @SuppressWarnings("unchecked")
        Map<String, Integer> mapaCstB     = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaNcm      == null) mapaNcm      = new HashMap<>();
        if (mapaCest     == null) mapaCest     = new HashMap<>();
        if (mapaCategoria== null) mapaCategoria= new HashMap<>();
        if (mapaUnidade  == null) mapaUnidade  = new HashMap<>();
        if (mapaForn     == null) mapaForn     = new HashMap<>();
        if (mapaCstA     == null) mapaCstA     = new HashMap<>();
        if (mapaCstB     == null) mapaCstB     = new HashMap<>();

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT " +
                "CODIGO, BARRAS, DESCRICAO, CARACTERISTICAS, COR, TAMANHO, COD_FABRICANTE, " +
                "UND, " +
                "CAST(COD_NCM AS VARCHAR(20)) AS ncm_str, " +
                "COD_CEST, GRUPO, ST, SITUACAO, DATA_CADASTRO, " +
                "QTD, PRECO_VENDA, PRECO_CUSTO, CUSTO_MEDIO, PRECO_ATACADO, " +
                "PIS_CODIGO, COFINS_CODIGO, COD_ANP, FORNECEDOR " +
                "FROM ESTOQUE WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, nome, descricao, referencia, " +
                "estoque, preco_venda, preco_compra, preco_custo, preco_venda2, " +
                "trib_genero, ativo, " +
                "trib_pissaida, trib_cofinssaida, " +
                "comb_cprodanp, datahora_cadastro, " +
                "id_ncm, id_cest, id_categoria, id_unidade, id_fornecedor, " +
                "id_cfop, id_cst, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigo    = rs.getString(1);
                String barras    = rs.getString(2);
                String descricao = rs.getString(3);
                if (descricao == null || descricao.trim().isEmpty()) continue;
                String caract    = rs.getString(4);
                String cor       = rs.getString(5);
                String tamanho   = rs.getString(6);
                String codFab    = rs.getString(7);
                String und       = rs.getString(8);
                String ncmRaw    = rs.getString(9);
                String cestIdStr = rs.getString(10);  // ID na tabela CEST (não o código)
                String grupo     = rs.getString(11);
                String stVal     = rs.getString(12);
                String situacao  = rs.getString(13);
                Timestamp dtCad  = null;
                try { dtCad = rs.getTimestamp(14); } catch (Exception ignored) {}
                double qtd       = rs.getDouble(15);
                double prcVda    = rs.getDouble(16);
                double prcCst    = rs.getDouble(17);
                double custoMed  = rs.getDouble(18);
                double prcAtac   = rs.getDouble(19);
                String pisCod    = rs.getString(20);
                String cofinsCod = rs.getString(21);
                String codAnp    = rs.getString(22);
                String fornNome  = rs.getString(23);

                // Normalizar NCM para 8 dígitos
                String ncmClean = "";
                if (ncmRaw != null) {
                    ncmClean = ncmRaw.trim().replaceAll("[^0-9]", "");
                    while (ncmClean.length() < 8) ncmClean = "0" + ncmClean;
                    if (ncmClean.length() != 8) ncmClean = "";
                }

                // Descrição completa
                StringBuilder descComp = new StringBuilder();
                if (caract != null && !caract.trim().isEmpty()) descComp.append(caract.trim());
                if (cor != null && !cor.trim().isEmpty()) descComp.append(" - ").append(cor.trim());
                if (tamanho != null && !tamanho.trim().isEmpty()) descComp.append(" - ").append(tamanho.trim());

                // Código de barras — se balança (BARRAS começa com 2000..) limpar
                String codigoBarras = "";
                if (barras != null && !barras.trim().isEmpty()) {
                    String b = barras.trim();
                    if (b.startsWith("2000") || b.length() > 14) codigoBarras = "";
                    else codigoBarras = b;
                }

                // Referência — usar cod_fabricante ou codigo se barras é a balança
                String referencia = (codFab != null && !codFab.trim().isEmpty()) ? codFab.trim() : "";

                // Ativo
                int ativo = ("ATIVO".equalsIgnoreCase(situacao) || "Ativo".equalsIgnoreCase(situacao)) ? 1 : 0;

                // Gênero = 2 primeiros dígitos do NCM
                String genero = (ncmClean.length() >= 2) ? ncmClean.substring(0, 2) : "";

                // FKs
                Integer idNcm  = mapaNcm.get(ncmClean);
                // CEST: COD_CEST é FK para tabela CEST, não o código. Ignoramos por ora (0 inserts esperados se sem tabela CEST).
                Integer idCest = null;
                Integer idCat  = (grupo != null) ? mapaCategoria.get(grupo.trim().toUpperCase()) : null;
                Integer idUnid = (und != null)   ? mapaUnidade.get(und.trim().toUpperCase())     : null;
                Integer idForn = (fornNome != null) ? mapaForn.get(fornNome.trim().toUpperCase()) : null;

                // CST/CFOP — ST contém o código CSOSN/CST
                String stNorm = (stVal != null && !stVal.trim().isEmpty()) ? stVal.trim() : "102";
                Integer idCstSN = mapaCstB.get(stNorm);
                int idCfopSN = ("60".equals(stNorm) || "500".equals(stNorm)) ? 355 : 289;

                // Normalizar CST régime normal (3 dígitos → 2 dígitos)
                String cstNorm = stNorm.length() == 3 ? stNorm.substring(1) : stNorm;
                Integer idCstN = mapaCstA.get(cstNorm);
                int idCfopN = ("60".equals(stNorm) || "500".equals(stNorm) || "560".equals(stNorm)) ? 355 : 289;

                Integer idCstFinal  = (idCstN != null) ? idCstN  : idCstSN;
                int     idCfopFinal = (idCstN != null) ? idCfopN : idCfopSN;
                if (idCstFinal == null) idCstFinal = 1; // fallback CST padrão

                Timestamp ts = (dtCad != null) ? dtCad : new Timestamp(System.currentTimeMillis());

                // Código do produto — preferir código interno; se vazio usar barras
                String codProduto = (codigo != null && !codigo.trim().isEmpty())
                                   ? codigo.trim() : (codigoBarras.isEmpty() ? String.valueOf(ins + 100000) : codigoBarras);

                try {
                    pst.setString(1, codProduto);
                    pst.setString(2, codigoBarras);
                    pst.setString(3, descricao.trim());
                    pst.setString(4, descComp.toString());
                    pst.setString(5, referencia);
                    pst.setDouble(6, qtd > 1000000 || qtd < -1000000 ? 0 : qtd);
                    pst.setDouble(7, prcVda);
                    pst.setDouble(8, custoMed);
                    pst.setDouble(9, prcCst > 1000000 ? 0 : prcCst);
                    pst.setDouble(10, prcAtac);
                    pst.setString(11, genero);
                    pst.setInt(12, ativo);
                    pst.setString(13, pisCod != null ? pisCod.trim() : "07");
                    pst.setString(14, cofinsCod != null ? cofinsCod.trim() : "07");
                    pst.setString(15, codAnp != null ? codAnp.trim() : "");
                    pst.setTimestamp(16, ts);
                    if (idNcm  != null) pst.setInt(17, idNcm);  else pst.setNull(17, Types.INTEGER);
                    if (idCest != null) pst.setInt(18, idCest); else pst.setNull(18, Types.INTEGER);
                    if (idCat  != null) pst.setInt(19, idCat);  else pst.setNull(19, Types.INTEGER);
                    if (idUnid != null) pst.setInt(20, idUnid); else pst.setNull(20, Types.INTEGER);
                    if (idForn != null) pst.setInt(21, idForn); else pst.setNull(21, Types.INTEGER);
                    pst.setInt(22, idCfopFinal);
                    pst.setInt(23, idCstFinal);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GdoorProdutoStep] " + codProduto + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Correções pós-insert
        execIgnore(my, "UPDATE lc_sistemas.produto SET codigo_barras = '' WHERE codigo_barras LIKE '200%'", "barras balança");
        execIgnore(my, "UPDATE lc_sistemas.produto SET referencia='' " +
            "WHERE TRIM(LEADING '0' FROM codigo_barras) = TRIM(LEADING '0' FROM referencia) " +
            "AND LENGTH(TRIM(referencia)) > 0", "corr ref=barras");
        try { my.commit(); } catch (SQLException e) { /* ignorado */ }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback GdoorProdutoStep");
    }
}
