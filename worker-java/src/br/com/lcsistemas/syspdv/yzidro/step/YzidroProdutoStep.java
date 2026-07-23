package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * YZIDRO (Postgres public.produto) → lc_sistemas.produto
 *
 * <p>NCM via num_classificacao; estoque via estoque_empresa_saldo (emp_codigo=1);
 * tributação via classificacao_fiscal filtrada por es_codigo (UF da tela), tf_codigo=5,
 * no_codigo in (13,14) — só ramo SIMPLES. CST por cs.cs_num (if-chain → tabela B). CFOP 355/289.
 * CEST derivado do NCM (lc_sistemas.cest.ncm). Códigos/EAN/referência tratados (dedup).
 */
@SuppressWarnings("unchecked")
public class YzidroProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer>  mapaUnid = ctx.getMapaUnidade();
        Map<String, Integer>  mapaNcm  = ctx.getMapaNcm();
        Map<Integer,Integer>  mapaCat  = (Map<Integer,Integer>) ctx.get("mapaCatYzidro");
        Map<Integer,Integer>  mapaSub  = (Map<Integer,Integer>) ctx.get("mapaSubYzidro");
        Map<Integer,Integer>  mapaFab  = (Map<Integer,Integer>) ctx.get("mapaFabYzidro");
        Map<String, Integer>  mapaCst  = (Map<String, Integer>) ctx.get("mapaCstYzidro");
        Integer esObj = (Integer) ctx.get("esCodigoYzidro");
        int esCodigo = (esObj != null) ? esObj : -1;

        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaNcm == null)  mapaNcm = new HashMap<>();
        if (mapaCat == null)  mapaCat = new HashMap<>();
        if (mapaSub == null)  mapaSub = new HashMap<>();
        if (mapaFab == null)  mapaFab = new HashMap<>();
        if (mapaCst == null)  mapaCst = new HashMap<>();

        // CEST por NCM: lc_sistemas.cest.ncm → cest.id (referência já semeada no destino)
        Map<String, Integer> mapaNcmToCest = new HashMap<>();
        Statement stc = null; ResultSet rsc = null;
        try {
            stc = my.createStatement();
            rsc = stc.executeQuery("SELECT id, ncm FROM lc_sistemas.cest WHERE ncm IS NOT NULL");
            while (rsc.next()) { String n = rsc.getString(2); if (n != null) { n = n.trim(); if (!mapaNcmToCest.containsKey(n)) mapaNcmToCest.put(n, rsc.getInt(1)); } }
        } catch (SQLException e) { LOG.warning("[YzidroProdutoStep] cest/ncm: " + e.getMessage()); }
        finally { close(rsc); close(stc); }

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT ON (p.pro_codigo) p.pro_codigo, p.pro_codigo_or, p.pro_codigo_ean, p.pro_referencia, " +
                "p.pro_num_fabricante, p.pro_descricao, p.pro_descricao_nfe, p.pro_preco_custo, p.pro_preco_venda, " +
                "p.pro_localizacao, p.pro_preco_vista, p.pro_peso, p.pro_estoque_max, p.pro_peso_bruto, p.pro_desconto_max, " +
                "p.pro_comissao, p.pro_controla_lote, p.pro_estoque_minimo, p.pro_balanca, p.da, p.pro_preco_custo_medio, " +
                "p.pro_unidade, p.sub_codigo, p.grp_codigo, p.ma_codigo, " +
                "nc.nc_numero AS ncm, est.ees_up_saldo AS saldo, cs.cs_num AS cst_num, " +
                "cf.cst_pis, cf.pis_alicota, cf.cst_cofins, cf.cofins_alicota, cf.cst_ipi, cf.alicota_ipi, " +
                "cf.alicota_icms, cf.reducao_base_calculo " +
                "FROM public.produto p " +
                "LEFT JOIN public.num_classificacao nc ON nc.nc_codigo = p.nc_codigo " +
                "LEFT JOIN public.estoque_empresa_saldo est ON est.pro_codigo = p.pro_codigo AND est.emp_codigo = 1 " +
                "LEFT JOIN public.classificacao_fiscal cf ON cf.nc_codigo = p.nc_codigo AND cf.es_codigo = " + esCodigo +
                "   AND cf.tf_codigo = 5 AND cf.no_codigo IN (13,14) " +
                "LEFT JOIN public.cst cs ON cs.cs_codigo = cf.cs_codigo " +
                "WHERE char_length(trim(p.pro_descricao)) >= 1 " +
                "ORDER BY p.pro_codigo, cf.no_codigo NULLS LAST");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, referencia, nome, preco_custo, preco_venda, `local`, preco_venda2, " +
                "peso_liquido, estoque_max, peso_bruto, desconto_max, comissao, descricao, pode_lote, estoque_minimo, " +
                "pode_balanca, pode_fracionado, datahora_cadastro, custo_medio, id_unidade, id_subcategoria, id_categoria, " +
                "id_ncm, id_cest, id_fabricante, id_cst, id_cfop, trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, " +
                "trib_cofinsaliqsaida, trib_ipisaida, trib_ipialiqsaida, trib_icmsaliqsaida, trib_icmsaliqredbasecalcsaida, " +
                "estoque, trib_genero, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                int    proCod  = rs.getInt("pro_codigo");
                String codOr   = s(rs.getString("pro_codigo_or"));
                String ean     = s(rs.getString("pro_codigo_ean"));
                String ref     = s(rs.getString("pro_referencia"));
                String fab     = s(rs.getString("pro_num_fabricante"));
                String nome    = s(rs.getString("pro_descricao"));
                if (nome.isEmpty()) continue;
                String descNfe = s(rs.getString("pro_descricao_nfe"));
                double prCusto = clamp(rs.getDouble("pro_preco_custo"));
                double prVenda = clamp(rs.getDouble("pro_preco_venda"));
                String local   = s(rs.getString("pro_localizacao"));
                double prVista = clamp(rs.getDouble("pro_preco_vista"));
                double peso    = clamp(rs.getDouble("pro_peso"));
                double estMax  = clamp(rs.getDouble("pro_estoque_max"));
                double pesoB   = clamp(rs.getDouble("pro_peso_bruto"));
                double descMax = clamp(rs.getDouble("pro_desconto_max"));
                double comiss  = clamp(rs.getDouble("pro_comissao"));
                String contLote= s(rs.getString("pro_controla_lote"));
                double estMin  = clamp(rs.getDouble("pro_estoque_minimo"));
                String balanca = s(rs.getString("pro_balanca"));
                Timestamp da   = getTs(rs, "da");
                double custoMed= clamp(rs.getDouble("pro_preco_custo_medio"));
                String unidade = s(rs.getString("pro_unidade"));
                int    subCod  = rs.getInt("sub_codigo");
                int    grpCod  = rs.getInt("grp_codigo");
                int    maCod   = rs.getInt("ma_codigo");
                String ncm     = s(rs.getString("ncm")).replaceAll("[^0-9]", "");
                double saldo   = clampEstoque(rs.getDouble("saldo"));
                String cstNum  = s(rs.getString("cst_num"));
                String cstPis  = s(rs.getString("cst_pis"));
                double pisAliq = clamp(rs.getDouble("pis_alicota"));
                String cstCof  = s(rs.getString("cst_cofins"));
                double cofAliq = clamp(rs.getDouble("cofins_alicota"));
                String cstIpi  = s(rs.getString("cst_ipi"));
                double ipiAliq = clamp(rs.getDouble("alicota_ipi"));
                double icmsAliq= clamp(rs.getDouble("alicota_icms"));
                double icmsRed = clamp(rs.getDouble("reducao_base_calculo"));

                // ── Ajuste de código/EAN/referência (dedup do SCRIPT, versão concisa) ──
                String codStr = String.valueOf(proCod);
                if (codOr.equalsIgnoreCase("SEM GTIN") || codOr.equals(codStr) || codOr.equals(ean)
                        || codOr.equals(ref) || codOr.equals(fab)) codOr = "";
                if (ean.isEmpty() && len1314(codOr)) { ean = codOr; codOr = ""; }
                if (ean.isEmpty() && len1314(ref))   { ean = ref;   ref = "";   }
                if (ean.isEmpty() && len1314(fab))   { ean = fab; }
                if (ref.equals(ean) || ref.equals(codStr) || ref.equals(codOr)) ref = "";
                String codigoFinal = !codOr.isEmpty() ? codOr : codStr;

                // ── FKs ──
                Integer idUnid = mapaUnid.get(unidade.toUpperCase());
                Integer idSub  = mapaSub.get(subCod);
                Integer idCat  = mapaCat.get(grpCod);
                Integer idFab  = mapaFab.get(maCod);
                Integer idNcm  = (ncm.length() == 8 && !ncm.equals("00000000")) ? mapaNcm.get(ncm) : null;
                Integer idCest = ncm.length() == 8 ? mapaNcmToCest.get(ncm) : null;

                // ── CST/CFOP (if-chain sobre cs_num → tabela B) ──
                Integer csN = parseIntOrNull(cstNum);
                String codTrib = codTribYzidro(csN, cstNum);
                Integer idCst = mapaCst.get(codTrib);
                if (idCst == null) idCst = mapaCst.get("102");
                int idCfop = (csN != null && (csN == 60 || csN == 500)) ? 355 : 289;

                String tribGenero = ncm.length() >= 2 ? ncm.substring(0, 2) : "00";

                try {
                    pst.setString(1, fit(codigoFinal, 50));
                    pst.setString(2, fit(ean, 15));
                    pst.setString(3, fit(ref, 50));
                    pst.setString(4, fit(nome, 250));
                    pst.setDouble(5, prCusto);
                    pst.setDouble(6, prVenda);
                    pst.setString(7, fit(local, 80));
                    pst.setDouble(8, prVista);
                    pst.setDouble(9, peso);
                    pst.setDouble(10, estMax);
                    pst.setDouble(11, pesoB);
                    pst.setDouble(12, descMax);
                    pst.setDouble(13, comiss);
                    pst.setString(14, fit(descNfe, 260));
                    pst.setString(15, "Y".equalsIgnoreCase(contLote) ? "S" : "N");
                    pst.setDouble(16, estMin);
                    pst.setString(17, "Y".equalsIgnoreCase(balanca) ? "S" : "N");
                    pst.setString(18, "Y".equalsIgnoreCase(balanca) ? "S" : "N");
                    if (da != null) pst.setTimestamp(19, da); else pst.setTimestamp(19, new Timestamp(System.currentTimeMillis()));
                    pst.setDouble(20, custoMed);
                    setIntOrNull(pst, 21, idUnid);
                    setIntOrNull(pst, 22, idSub);
                    setIntOrNull(pst, 23, idCat);
                    setIntOrNull(pst, 24, idNcm);
                    setIntOrNull(pst, 25, idCest);
                    setIntOrNull(pst, 26, idFab);
                    setIntOrNull(pst, 27, idCst);
                    pst.setInt(28, idCfop);
                    pst.setString(29, fit(cstPis, 2));
                    pst.setDouble(30, pisAliq);
                    pst.setString(31, fit(cstCof, 2));
                    pst.setDouble(32, cofAliq);
                    pst.setString(33, fit(cstIpi, 2));
                    pst.setDouble(34, ipiAliq);
                    pst.setDouble(35, icmsAliq);
                    pst.setDouble(36, icmsRed);
                    pst.setDouble(37, saldo);
                    pst.setString(38, tribGenero);
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    LOG.warning("[YzidroProdutoStep] pro_codigo=" + proCod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto pro_codigo=" + proCod + " → " + e.getMessage());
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

    /** cs_num → codigotributario (tabela B), espelhando o if-chain do SCRIPT. */
    private static String codTribYzidro(Integer n, String raw) {
        if (n == null || n == 0 || n == 10 || n == 20 || n == 70) return "102";
        if (n == 30 || n == 40 || n == 50 || n == 51) return "300";
        if (n == 41) return "400";
        if (n == 60) return "500";
        if (n == 90) return "900";
        return raw.trim();
    }

    private static boolean len1314(String s) { int l = s.length(); return l >= 13 && l <= 14; }
    private static Integer parseIntOrNull(String s) {
        if (s == null) return null; s = s.trim().replaceAll("[^0-9]", "");
        if (s.isEmpty()) return null;
        try { return Integer.valueOf(s); } catch (NumberFormatException e) { return null; }
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static Timestamp getTs(ResultSet rs, String col) { try { return rs.getTimestamp(col); } catch (SQLException e) { return null; } }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v > 100_000_000.0 || v < -100_000_000.0) return 0.0;
        return v;
    }
    private static double clampEstoque(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v > 1_000_000.0) return 0.0;   // SCRIPT: ees_up_saldo>1000000 → 0
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback YzidroProdutoStep");
    }
}
