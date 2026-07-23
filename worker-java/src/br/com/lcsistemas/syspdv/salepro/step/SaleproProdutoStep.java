package br.com.lcsistemas.syspdv.salepro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SALEPRO (Firebird) → lc_sistemas.produto
 *
 * <p>Mapeamento do SCRIPT.txt: codigo←PREFIXO_BALANCA, trib_icmsaliqsaida←ALIQ_ICM,
 * margem_lucro←MARGEM, trib_ipisaida←CSTIPI, preco_venda2←PRECO_ATACADO, nome=descricao=DESCRICAO.
 * CST só SIMPLES (CSOSN → tabela B); CFOP 355 (ST, csosn 60/500) ou 289.
 * pode_balanca/pode_fracionado = 'S' quando o codigo tem 4 ou 6 caracteres.
 */
@SuppressWarnings("unchecked")
public class SaleproProdutoStep extends StepBase {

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
        Map<Integer,Integer>  mapaGrupo = (Map<Integer,Integer>) ctx.get("mapaGrupoSalepro");
        Map<String, Integer>  mapaCstB  = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaNcm == null)   mapaNcm = new HashMap<>();
        if (mapaCest == null)  mapaCest = new HashMap<>();
        if (mapaUnid == null)  mapaUnid = new HashMap<>();
        if (mapaGrupo == null) mapaGrupo = new HashMap<>();
        if (mapaCstB == null)  mapaCstB = new HashMap<>();

        int ins = 0, err = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT PREFIXO_BALANCA, CODBARRA, REFERENCIA, ALIQ_ICM, PR_CUSTO, MARGEM, PR_VENDA, " +
                "QTD_ATUAL, QTD_MIN, CSTIPI, PRECO_ATACADO, DESCRICAO, CSOSN, NCM, CEST, GRUPO, UNIDADE " +
                "FROM PRODUTO WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, referencia, trib_icmsaliqsaida, preco_custo, margem_lucro, preco_venda, " +
                "estoque, estoque_minimo, trib_ipisaida, preco_venda2, nome, descricao, " +
                "id_categoria, id_unidade, id_cst, id_cfop, id_ncm, id_cest, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String prefixo = s(rs.getString("PREFIXO_BALANCA"));
                String codbar  = s(rs.getString("CODBARRA"));
                String ref     = s(rs.getString("REFERENCIA"));
                double aliqIcm = clamp(rs.getDouble("ALIQ_ICM"));
                double prCusto = clamp(rs.getDouble("PR_CUSTO"));
                double margem  = clamp(rs.getDouble("MARGEM"));
                double prVenda = clamp(rs.getDouble("PR_VENDA"));
                double qtdAt   = clamp(rs.getDouble("QTD_ATUAL"));
                double qtdMin  = clamp(rs.getDouble("QTD_MIN"));
                String cstipi  = s(rs.getString("CSTIPI"));
                double prAtac  = clamp(rs.getDouble("PRECO_ATACADO"));
                String descr   = s(rs.getString("DESCRICAO"));
                String csosn   = s(rs.getString("CSOSN"));
                String ncm     = s(rs.getString("NCM"));
                String cest    = s(rs.getString("CEST"));
                int    grupo   = rs.getInt("GRUPO");
                String unidade = s(rs.getString("UNIDADE"));

                if (descr.isEmpty()) continue;

                String ncmClean  = ncm.replaceAll("[^0-9]", "");
                String cestClean = cest.replaceAll("[^0-9]", "");
                Integer idNcm  = (ncmClean.length() == 8 && !ncmClean.equals("00000000")) ? mapaNcm.get(ncmClean) : null;
                Integer idCest = cestClean.length() == 7 ? mapaCest.get(cestClean) : null;
                Integer idCat  = mapaGrupo.get(grupo);
                Integer idUnid = mapaUnid.get(unidade.toUpperCase());

                // CST: SIMPLES (csosn → tabela B), fallback 102; CFOP 355 (ST) ou 289
                Integer idCst = mapaCstB.get(codTribSimples(csosn));
                if (idCst == null) idCst = mapaCstB.get("102");
                int idCfop = (csosn.equals("60") || csosn.equals("500")) ? CFOP_ST : CFOP_VENDA;

                try {
                    pst.setString(1, fit(prefixo, 50));
                    pst.setString(2, fit(codbar, 15));
                    pst.setString(3, fit(ref, 50));
                    pst.setDouble(4, aliqIcm);
                    pst.setDouble(5, prCusto);
                    pst.setDouble(6, margem);
                    pst.setDouble(7, prVenda);
                    pst.setDouble(8, qtdAt);
                    pst.setDouble(9, qtdMin);
                    pst.setString(10, fit(cstipi, 2));
                    pst.setDouble(11, prAtac);
                    pst.setString(12, fit(descr, 250));
                    pst.setString(13, fit(descr, 260));
                    if (idCat  != null) pst.setInt(14, idCat);  else pst.setNull(14, Types.INTEGER);
                    if (idUnid != null) pst.setInt(15, idUnid); else pst.setNull(15, Types.INTEGER);
                    if (idCst  != null) pst.setInt(16, idCst);  else pst.setNull(16, Types.INTEGER);
                    pst.setInt(17, idCfop);
                    if (idNcm  != null) pst.setInt(18, idNcm);  else pst.setNull(18, Types.INTEGER);
                    if (idCest != null) pst.setInt(19, idCest); else pst.setNull(19, Types.INTEGER);
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    LOG.warning("[SaleproProdutoStep] prefixo=" + prefixo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto prefixo=" + prefixo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // SCRIPT.txt: balança/fracionado por tamanho do código (4 ou 6)
        execIgnore(my, "UPDATE lc_sistemas.produto SET pode_balanca = 'S' WHERE LENGTH(codigo) IN (4,6)", "pode_balanca");
        execIgnore(my, "UPDATE lc_sistemas.produto SET pode_fracionado = 'S' WHERE LENGTH(codigo) IN (4,6)", "pode_fracionado");
        try { my.commit(); } catch (SQLException e) { /* ignora */ }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    /** CSOSN (SIMPLES) → codigotributario tabela B. Espelha o if-chain do SCRIPT. */
    private static String codTribSimples(String csosn) {
        String c = csosn.trim();
        if (c.equals("0") || c.equals("10") || c.equals("20")) return "102";
        if (c.equals("40") || c.equals("50") || c.equals("51")) return "300";
        if (c.equals("60")) return "500";
        if (c.equals("90")) return "900";
        return c;
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v > 100_000_000.0 || v < -100_000_000.0) return 0.0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback SaleproProdutoStep");
    }
}
