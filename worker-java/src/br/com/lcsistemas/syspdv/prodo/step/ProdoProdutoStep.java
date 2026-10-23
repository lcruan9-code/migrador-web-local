package br.com.lcsistemas.syspdv.prodo.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * PRODO (Firebird) → lc_sistemas.produto
 *
 * <p>FKs resolvidas pelos steps anteriores:
 * grupo→categoria (mapaGrupoProdo), unidade (UPPER), ncm, cest, fk_marca→fabricante (mapaMarcaProdo),
 * e CST/CFOP a partir de CSOSN (SIMPLES, tabela B) ou CSTICMS (NORMAL, tabela A) — quem decide
 * é o regime escolhido no portal.
 * id_cfop é direto: 355 (ST, quando 60/500) ou 289 (venda).
 */
@SuppressWarnings("unchecked")
public class ProdoProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer>  mapaNcm   = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest  = ctx.getMapaCest();
        Map<String, Integer>  mapaUnid  = ctx.getMapaUnidade();
        Map<Integer,Integer>  mapaGrupo = (Map<Integer,Integer>) ctx.get("mapaGrupoProdo");
        Map<Integer,Integer>  mapaMarca = (Map<Integer,Integer>) ctx.get("mapaMarcaProdo");
        Map<String, Integer>  mapaCstA  = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB  = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaNcm == null)   mapaNcm = new HashMap<>();
        if (mapaCest == null)  mapaCest = new HashMap<>();
        if (mapaUnid == null)  mapaUnid = new HashMap<>();
        if (mapaGrupo == null) mapaGrupo = new HashMap<>();
        if (mapaMarca == null) mapaMarca = new HashMap<>();
        if (mapaCstA == null)  mapaCstA = new HashMap<>();
        if (mapaCstB == null)  mapaCstB = new HashMap<>();

        // Regime do portal decide a tabela de tributação (nunca heurística): SIMPLES → 'B' (CSOSN),
        // NORMAL → 'A' (CST). Ver reference_tributacao_regime / padrão EsystemProdutoStep.
        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        String horaNow = new Time(System.currentTimeMillis()).toString();
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT CODIGO, CODBARRA, REFERENCIA, LOCALIZACAO, ALIQ_ICM, ALIQ_PIS, ALIQ_COF, " +
                "PR_CUSTO, PR_VENDA, QTD_ATUAL, QTD_MIN, CSTS, CSOSN, CSTICMS, NCM, CEST, COMISSAO, ATIVO, " +
                "PRECO_ATACADO, QTD_ATACADO, PRODUTO_PESADO, DT_CADASTRO, DESCRICAO, ORIGEM, PESO_L, PESO_B, " +
                "GRUPO, UNIDADE, FK_MARCA FROM PRODUTO WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, referencia, local, trib_icmsaliqsaida, trib_pisaliqsaida, trib_cofinsaliqsaida, " +
                "preco_custo, preco_venda, estoque, estoque_minimo, trib_pissaida, trib_cofinssaida, trib_genero, " +
                "comissao, ativo, preco_venda2, qtd_minimapv2, pode_balanca, pode_fracionado, datahora_cadastro, " +
                "nome, origem_produto, peso_liquido, peso_bruto, " +
                "id_categoria, id_unidade, id_cst, id_cfop, id_ncm, id_cest, id_fabricante, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                int    codigo  = rs.getInt("CODIGO");
                String codbar  = s(rs.getString("CODBARRA"));
                String ref     = s(rs.getString("REFERENCIA"));
                String local   = s(rs.getString("LOCALIZACAO"));
                double aliqIcm = clamp(rs.getDouble("ALIQ_ICM"));
                double aliqPis = clamp(rs.getDouble("ALIQ_PIS"));
                double aliqCof = clamp(rs.getDouble("ALIQ_COF"));
                double prCusto = clamp(rs.getDouble("PR_CUSTO"));
                double prVenda = clamp(rs.getDouble("PR_VENDA"));
                double qtdAt   = clamp(rs.getDouble("QTD_ATUAL"));
                double qtdMin  = clamp(rs.getDouble("QTD_MIN"));
                String csts    = s(rs.getString("CSTS"));
                String csosn   = s(rs.getString("CSOSN"));
                String csticms = s(rs.getString("CSTICMS"));
                String ncm     = s(rs.getString("NCM"));
                String cest    = s(rs.getString("CEST"));
                double comiss  = clamp(rs.getDouble("COMISSAO"));
                String ativo   = s(rs.getString("ATIVO"));
                double prAtac  = clamp(rs.getDouble("PRECO_ATACADO"));
                double qtdAtac = clamp(rs.getDouble("QTD_ATACADO"));
                String pesado  = s(rs.getString("PRODUTO_PESADO"));
                Date   dtCad   = safeGetDate(rs, "DT_CADASTRO");
                String descr   = s(rs.getString("DESCRICAO"));
                String origem  = s(rs.getString("ORIGEM"));
                double pesoL   = clamp(rs.getDouble("PESO_L"));
                double pesoB   = clamp(rs.getDouble("PESO_B"));
                int    grupo   = rs.getInt("GRUPO");
                String unidade = s(rs.getString("UNIDADE"));
                int    fkMarca = rs.getInt("FK_MARCA");

                if (descr.isEmpty()) continue;

                String ncmClean = ncm.replaceAll("[^0-9]", "");
                String cestClean = cest.replaceAll("[^0-9]", "");
                Integer idNcm  = ncmClean.length() == 8 ? mapaNcm.get(ncmClean) : null;
                Integer idCest = cestClean.length() == 7 ? mapaCest.get(cestClean) : null;
                Integer idCat  = mapaGrupo.get(grupo);
                Integer idUnid = mapaUnid.get(unidade.toUpperCase());
                Integer idFab  = mapaMarca.get(fkMarca);

                // CST/CFOP ramificado pelo REGIME do portal (NÃO por presença de coluna):
                //   SIMPLES → CSOSN → tabela B; NORMAL → CSTICMS → tabela A. Um regime não invade o outro
                //   (antes o bloco NORMAL sobrescrevia o SIMPLES sempre que havia CSTICMS → entregava CST 41).
                Integer idCst = null; int idCfop = CFOP_VENDA;
                if (simples) {
                    Integer v = mapaCstB.get(codTribSimples(csosn));
                    if (v == null) v = mapaCstB.get("102");
                    if (v != null) { idCst = v; idCfop = (csosn.equals("60") || csosn.equals("500")) ? CFOP_ST : CFOP_VENDA; }
                } else {
                    Integer v = mapaCstA.get(codTribNormal(csticms));
                    if (v == null) v = mapaCstA.get("00");
                    if (v != null) { idCst = v; idCfop = (csticms.equals("60") || csticms.equals("500")) ? CFOP_ST : CFOP_VENDA; }
                }
                if (idCst == null) { Integer v = simples ? mapaCstB.get("102") : mapaCstA.get("00"); if (v != null) idCst = v; }

                String codBarras = codbar.toUpperCase().startsWith("SEM") ? "" : codbar;
                String referencia = ref;
                if (referencia.equals(codbar) || referencia.equals(String.valueOf(codigo))) referencia = "";

                String tribGenero = ncmClean.length() >= 2 ? ncmClean.substring(0, 2) : "00";
                String balanca = "N".equalsIgnoreCase(pesado) ? "N" : "S";
                String dtCadStr = (dtCad != null ? dtCad.toString() : new Date(System.currentTimeMillis()).toString()) + " " + horaNow;

                try {
                    pst.setString(1, String.valueOf(codigo));
                    pst.setString(2, fit(codBarras, 15));
                    pst.setString(3, fit(referencia, 50));
                    pst.setString(4, fit(local, 80));
                    pst.setDouble(5, aliqIcm);
                    pst.setDouble(6, aliqPis);
                    pst.setDouble(7, aliqCof);
                    pst.setDouble(8, prCusto);
                    pst.setDouble(9, prVenda);
                    pst.setDouble(10, qtdAt);
                    pst.setDouble(11, qtdMin);
                    pst.setString(12, fit(csts, 2));
                    pst.setString(13, fit(csts, 2));
                    pst.setString(14, tribGenero);
                    pst.setDouble(15, comiss);
                    pst.setString(16, "S".equalsIgnoreCase(ativo) ? "1" : "0");
                    pst.setDouble(17, prAtac);
                    pst.setDouble(18, qtdAtac);
                    pst.setString(19, balanca);
                    pst.setString(20, balanca);
                    pst.setString(21, dtCadStr);
                    pst.setString(22, fit(descr.toUpperCase(), 250));
                    pst.setString(23, fit(origem, 1));
                    pst.setDouble(24, pesoL);
                    pst.setDouble(25, pesoB);
                    if (idCat  != null) pst.setInt(26, idCat);  else pst.setNull(26, Types.INTEGER);
                    if (idUnid != null) pst.setInt(27, idUnid); else pst.setNull(27, Types.INTEGER);
                    if (idCst  != null) pst.setInt(28, idCst);  else pst.setNull(28, Types.INTEGER);
                    pst.setInt(29, idCfop);
                    if (idNcm  != null) pst.setInt(30, idNcm);  else pst.setNull(30, Types.INTEGER);
                    if (idCest != null) pst.setInt(31, idCest); else pst.setNull(31, Types.INTEGER);
                    if (idFab  != null) pst.setInt(32, idFab);  else pst.setNull(32, Types.INTEGER);
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProdoProdutoStep] cod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    /** CSOSN (SIMPLES) → codigotributario tabela B. Espelha o if-chain do SCRIPT. */
    private static String codTribSimples(String csosn) {
        String c = csosn.trim();
        if (c.equals("0") || c.equals("10") || c.equals("20")) return "102";
        if (c.equals("40") || c.equals("50") || c.equals("51")) return "300";
        if (c.equals("60")) return "500";
        if (c.equals("90")) return "900";
        return c;   // já é um código SIMPLES (102/500/900...) ou desconhecido (cai no fallback 102)
    }

    /** CSTICMS (NORMAL) → codigotributario tabela A. Espelha o if-chain do SCRIPT. */
    private static String codTribNormal(String csticms) {
        String c = csticms.trim();
        if (c.equals("400")) return "41";
        if (c.equals("500")) return "60";
        if (c.equals("102")) return "00";
        return c;   // 00/10/20/40/60... ou desconhecido (cai no fallback 00)
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v > 100_000_000.0 || v < -100_000_000.0) return 0.0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdoProdutoStep");
    }
}
