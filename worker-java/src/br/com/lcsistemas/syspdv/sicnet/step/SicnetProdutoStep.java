package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SICNET (SQL Server dbo.tabest1) → lc_sistemas.produto
 *
 * <p>SCRIPT.txt (linhas 150-163) — INSERT:
 * codigo_barras←IF(length(codigo)&gt;14,'',codigo), referencia←IF(length(codigo)&gt;14,codigo,codinterno),
 * nome←upper(produto), preco_custo←precocusto, custo_medio←customedio, preco_venda←precovenda,
 * estoque←quantidade, estoque_minimo←estminimo, trib_genero←substr(codipi,1,2),
 * comissao_valor←comissao, ativo←IF(inativo=0,1,0), peso_bruto←pesobruto,
 * peso_liquido←pesoliq (&gt;1000000 → 0). FKs resolvidas pelos mapas dos steps anteriores
 * (fabricante por nome, fornecedor por lkfornec/controle, unidade por descricao,
 * ncm por codipi corrigido, cest por cest, categoria por lksetor→tabest8.controle).
 *
 * <p>CST/CFOP por REGIME (SCRIPT linhas 98-110):
 * <ul>
 *   <li>SIMPLES → tabela 'B': vazio/null/0→'102', 60→'500', 41→'400', 210→'102',
 *       560→'500', cst ausente na tabela B→'102'; senão o próprio cst;</li>
 *   <li>NORMAL → tabela 'A': '102'→'00', '210'→'10', '400'→'41', '500'→'60',
 *       vazio/null→'00'; senão SUBSTRING(cst,2,2);</li>
 *   <li>CFOP (ambos): CASE id_cst(DESTINO) WHEN 9 THEN 355 WHEN 22 THEN 355 ELSE 289.
 *       Atenção: é o id_cst do destino (id em lc_sistemas.cst), não o código de origem.</li>
 * </ul>
 */
@SuppressWarnings("unchecked")
public class SicnetProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = ctx.getMapaUnidade();
        Map<String, Integer> mapaFab  = (Map<String, Integer>) ctx.get("mapaFabricanteSicnet");
        Map<String, Integer> mapaCat  = (Map<String, Integer>) ctx.get("mapaCategoriaSicnet");
        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorSicnet");
        Map<String, Integer> mapaCstA = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer> mapaCstB = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaNcm  == null) mapaNcm  = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();
        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaFab  == null) mapaFab  = new HashMap<>();
        if (mapaCat  == null) mapaCat  = new HashMap<>();
        if (mapaForn == null) mapaForn = new HashMap<>();
        if (mapaCstA == null) mapaCstA = new HashMap<>();
        if (mapaCstB == null) mapaCstB = new HashMap<>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(codigo AS VARCHAR(60)) AS codigo, CAST(cean AS VARCHAR(60)) AS cean, " +
                "CAST(controle AS VARCHAR(60)) AS controle, CAST(codinterno AS VARCHAR(60)) AS codinterno, " +
                "produto, precocusto, customedio, precovenda, quantidade, estminimo, " +
                "CAST(codipi AS VARCHAR(20)) AS codipi, comissao, inativo, pesobruto, pesoliq, " +
                "CAST(cst AS VARCHAR(10)) AS cst, LTRIM(RTRIM(fabricante)) AS fabricante, " +
                "CAST(lkfornec AS VARCHAR(30)) AS lkfornec, LTRIM(RTRIM(unidade)) AS unidade, " +
                "CAST(cest AS VARCHAR(20)) AS cest, CAST(lksetor AS VARCHAR(30)) AS lksetor " +
                "FROM dbo.tabest1 WHERE LEN(LTRIM(RTRIM(ISNULL(produto,'')))) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, referencia, nome, preco_custo, custo_medio, preco_venda, " +
                "estoque, estoque_minimo, trib_genero, comissao_valor, ativo, peso_bruto, peso_liquido, " +
                "id_fabricante, id_fornecedor, id_unidade, id_ncm, id_cst, id_cfop, id_cest, id_categoria, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigo    = s(rs.getString("codigo"));
                String cean      = s(rs.getString("cean"));
                String controle  = s(rs.getString("controle"));
                String codinterno = s(rs.getString("codinterno"));
                String produto   = s(rs.getString("produto"));
                if (produto.isEmpty()) continue;
                double precocusto = clamp(rs.getDouble("precocusto"));
                double customedio = clamp(rs.getDouble("customedio"));
                double precovenda = clamp(rs.getDouble("precovenda"));
                double quantidade = clamp(rs.getDouble("quantidade"));
                double estminimo  = clamp(rs.getDouble("estminimo"));
                String codipiRaw  = s(rs.getString("codipi"));
                double comissao   = clamp(rs.getDouble("comissao"));
                int    inativo    = rs.getInt("inativo");
                double pesobruto  = clamp(rs.getDouble("pesobruto"));
                double pesoliq    = clamp(rs.getDouble("pesoliq"));
                String cst        = s(rs.getString("cst"));
                String fabricante = s(rs.getString("fabricante"));
                String lkfornec   = s(rs.getString("lkfornec"));
                String unidade    = s(rs.getString("unidade"));
                String cestRaw    = s(rs.getString("cest"));
                String lksetor    = s(rs.getString("lksetor"));

                // SCRIPT: codigo_barras/referencia dependem do tamanho do codigo (>14)
                boolean codLongo = codigo.length() > 14;
                String codigoBarras = codLongo ? "" : codigo;
                String referencia   = codLongo ? codigo : codinterno;
                // Ajuste Ruan: se o "codigo" é o próprio EAN (codigo==cean), usa o controle como código interno
                String codigoField  = codigo.equals(cean) ? controle : codigo;

                // trib_genero = 2 primeiros dígitos do codipi corrigido
                String codipi = SicnetNcmStep.corrigir(codipiRaw);
                String genero = codipi.length() >= 2 ? codipi.substring(0, 2) : "";

                // SCRIPT: pesoliq > 1000000 → 0
                if (pesoliq > 1000000) pesoliq = 0;

                // FKs (resolução idêntica ao SCRIPT)
                String cestClean = cestRaw.replaceAll("[^0-9]", "");
                Integer idNcm  = codipi.length() == 8 ? mapaNcm.get(codipi) : null;
                Integer idCest = cestClean.length() == 7 ? mapaCest.get(cestClean) : null;
                Integer idUnid = mapaUnid.get(fit(unidade, 3).toUpperCase());  // unidade limitada a 3 chars
                Integer idFab  = mapaFab.get(fabricante.toUpperCase());
                Integer idForn = mapaForn.get(lkfornec);
                Integer idCat  = mapaCat.get(lksetor);

                // ── CST por REGIME + CFOP por id_cst do DESTINO ──
                Integer idCst = resolverCst(cst, simples, mapaCstA, mapaCstB);
                int idCfop = (idCst != null && (idCst == 9 || idCst == 22)) ? CFOP_ST : CFOP_VENDA;

                try {
                    pst.setString(1, fit(codigoField, 50));
                    pst.setString(2, fit(codigoBarras, 15));
                    pst.setString(3, fit(referencia, 50));
                    pst.setString(4, fit(produto.toUpperCase(), 250));
                    pst.setDouble(5, precocusto);
                    pst.setDouble(6, customedio);
                    pst.setDouble(7, precovenda);
                    pst.setDouble(8, quantidade);
                    pst.setDouble(9, estminimo);
                    pst.setString(10, fit(genero, 3));
                    pst.setDouble(11, comissao);
                    pst.setInt(12, inativo == 0 ? 1 : 0);
                    pst.setDouble(13, pesobruto);
                    pst.setDouble(14, pesoliq);
                    setIntOrNull(pst, 15, idFab);
                    setIntOrNull(pst, 16, idForn);
                    setIntOrNull(pst, 17, idUnid);
                    setIntOrNull(pst, 18, idNcm);
                    setIntOrNull(pst, 19, idCst);
                    pst.setInt(20, idCfop);
                    setIntOrNull(pst, 21, idCest);
                    setIntOrNull(pst, 22, idCat);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicnetProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabest1: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // SCRIPT (linha 163): zera referencia igual ao codigo_barras
        execIgnore(my, "UPDATE lc_sistemas.produto SET referencia = '' WHERE referencia = codigo_barras", "referencia=barras");
        try { my.commit(); } catch (SQLException e) { /* ignora */ }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /**
     * Resolve o id_cst do DESTINO conforme o regime (espelha o if-chain do SCRIPT).
     * SIMPLES usa a tabela 'B' (mapaCstB); NORMAL usa a tabela 'A' (mapaCstA).
     */
    private static Integer resolverCst(String cstRaw, boolean simples,
                                       Map<String, Integer> mapaCstA, Map<String, Integer> mapaCstB) {
        String cst = cstRaw == null ? "" : cstRaw.trim();
        // normaliza número tipo "60.0" / "060" → dígitos comparáveis; mantém texto se não numérico
        String cstNum = cst.replaceAll("[^0-9]", "");
        if (simples) {
            String cod = codTribSimples(cst, cstNum, mapaCstB);
            return mapaCstB.get(cod);
        } else {
            String cod = codTribNormal(cst, cstNum);
            return mapaCstA.get(cod);
        }
    }

    /** SIMPLES (tabela B): vazio/null/0→102, 60→500, 41→400, 210→102, 560→500, ausente→102; senão o próprio cst. */
    private static String codTribSimples(String cst, String cstNum, Map<String, Integer> mapaCstB) {
        if (cst.isEmpty() || cstNum.isEmpty() || "0".equals(cstNum)) return "102";
        switch (cstNum) {
            case "60":  return "500";
            case "41":  return "400";
            case "210": return "102";
            case "560": return "500";
            default:
                // se o próprio cst existir na tabela B usa-o; senão 102
                return mapaCstB.containsKey(cst) ? cst : "102";
        }
    }

    /** NORMAL (tabela A): 102→00, 210→10, 400→41, 500→60, vazio/null→00; senão SUBSTRING(cst,2,2). */
    private static String codTribNormal(String cst, String cstNum) {
        if (cst.isEmpty()) return "00";
        switch (cstNum) {
            case "102": return "00";
            case "210": return "10";
            case "400": return "41";
            case "500": return "60";
            default:
                // SUBSTRING(cst, 2, 2) — 1-based no SQL: do 2º char, 2 chars
                String base = cst;
                if (base.length() >= 3) return base.substring(1, 3);
                if (base.length() >= 2) return base.substring(1);
                return "00";
        }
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback SicnetProdutoStep");
    }
}
