package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * INTERAGE (Firebird TABPRO + TABPROFIL + TABPROCOD) → lc_sistemas.produto
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 256-330): produtos com {@code RGEVENTO=3} são
 * excluídos da origem antes do INSERT (linha 263 — {@code DELETE FROM tabpro WHERE
 * rgevento=3}); aqui isso vira filtro no SELECT. Preços/estoque vêm de TABPROFIL
 * (codfil=1: venda, venda2, custo, compra, estoque, data de cadastro; codfil=2: venda3 —
 * "SE ATENTAR EM QUANTAS FILIAIS TEM (PADRÃO É 1)"). {@code referencia}/{@code codigo_barras}
 * vêm do LEFT JOIN com TABPROCOD (t.codigo, t.vldesconto como fallback de preco_venda3),
 * já filtrando os "lixos" que o .txt limpava com DELETE antes do join (auto-duplicado,
 * símbolos soltos, código igual ao código de barras único).
 *
 * <p>CST/CFOP: ver {@link InterageCstCfopStep}. trib_ipisaida NÃO é setado aqui — fica a
 * cargo do default '53' do {@code AjusteGeralStep} compartilhado (o .txt também não seleciona
 * essa coluna para produto).
 *
 * <p><b>Divergência do .txt (linhas 311-317, 325-329 — correções pós-INSERT em SQL puro):
 * replicadas aqui em Java, na mesma ordem, antes do INSERT</b> (evita rodar um UPDATE de
 * varredura completa da tabela depois): dedupe codigo/codigo_barras/referencia e regras de
 * preco_venda2/venda3 duplicados.
 */
public class InterageProdutoStep extends StepBase {

    private static final int CFOP_ST    = 355;
    private static final int CFOP_VENDA = 289;

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<Integer, Integer> mapaCategoria  = (Map<Integer, Integer>) ctx.get("mapaCategoriaInterage");
        Map<Integer, Integer> mapaFabricante = (Map<Integer, Integer>) ctx.get("mapaFabricanteInterage");
        Map<Integer, Integer> mapaFornecedor = ctx.getMapaFornecedor();
        Map<String, Integer>  mapaNcm        = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest       = ctx.getMapaCest();
        Map<String, Integer>  mapaUnidade    = (Map<String, Integer>) ctx.get("mapaUnidadeInterage");
        Map<String, Integer>  mapaCstA       = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB       = (Map<String, Integer>) ctx.get("mapaCstB");
        if (mapaCategoria  == null) mapaCategoria  = new HashMap<>();
        if (mapaFabricante == null) mapaFabricante = new HashMap<>();
        if (mapaFornecedor == null) mapaFornecedor = new HashMap<>();
        if (mapaNcm        == null) mapaNcm        = new HashMap<>();
        if (mapaCest       == null) mapaCest       = new HashMap<>();
        if (mapaUnidade    == null) mapaUnidade    = new HashMap<>();
        if (mapaCstA       == null) mapaCstA       = new HashMap<>();
        if (mapaCstB       == null) mapaCstB       = new HashMap<>();

        Map<Integer, double[]> mapaFil1 = carregarProfil(fb, 1); // [venda2, venda, custo, compra, estoque]
        Map<Integer, Timestamp> mapaCadastro = carregarCadastro(fb);
        Map<Integer, Double>   mapaFil2 = carregarVenda3(fb);
        Map<Integer, String[]> mapaProdCod = carregarProdCod(fb);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODPRO, DESCPRO, DETALHE, REGMSMED, CLASFISCAL, CEST, UNIDADE, UNEMB, " +
                "QTDEMB, GRUPRO, FABPRO, FORPRO01, CST, CSTPIS, CSTCOFINS, ICMS, BALANCA, " +
                "MEIOAMEIO, CODBARUN, CODBARCX " +
                "FROM TABPRO " +
                "WHERE CHAR_LENGTH(TRIM(DESCPRO)) >= 1 AND (RGEVENTO IS NULL OR RGEVENTO <> 3)");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, referencia, codigo_barras, nome, descricao, rms_med, id_categoria, " +
                "id_fornecedor, id_fabricante, id_ncm, id_cest, id_unidade, id_unidadeatacado2, " +
                "id_cst, id_cfop, preco_venda, preco_venda2, preco_venda3, preco_custo, " +
                "preco_compra, estoque, datahora_cadastro, id_empresa, trib_pissaida, " +
                "trib_cofinssaida, trib_icmsaliqsaida, ativo, pode_balanca, pode_fracionado) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    codpro    = rs.getInt("CODPRO");
                String codigo    = String.valueOf(codpro);
                String descpro   = s(rs.getString("DESCPRO"));
                if (descpro.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String detalhe   = s(rs.getString("DETALHE"));
                String regmsmed  = s(rs.getString("REGMSMED"));
                String clasfiscal= s(rs.getString("CLASFISCAL"));
                String cest      = s(rs.getString("CEST"));
                String unidade   = InterageUnidadeStep.corrigir(rs.getString("UNIDADE"));
                String unemb     = InterageUnidadeStep.corrigir(rs.getString("UNEMB"));
                double qtdemb    = InterageUnidadeStep.normalizarFator(numBR(rs, "QTDEMB"));
                int    grupro    = rs.getInt("GRUPRO");
                int    fabpro    = rs.getInt("FABPRO");
                int    forpro01  = rs.getInt("FORPRO01");
                String cst       = s(rs.getString("CST"));
                String cstpis    = s(rs.getString("CSTPIS"));
                String cstcofins = s(rs.getString("CSTCOFINS"));
                double icms      = numBR(rs, "ICMS");
                String balanca   = s(rs.getString("BALANCA"));
                String meioameio = s(rs.getString("MEIOAMEIO"));
                String codbarun  = s(rs.getString("CODBARUN"));
                String codbarcx  = s(rs.getString("CODBARCX"));

                // referencia/codigo_barras — LEFT JOIN TABPROCOD (linhas 298-301)
                String[] prodCod = mapaProdCod.get(codpro);
                String tCodigo      = prodCod != null ? prodCod[0] : "";
                String tVldesconto  = prodCod != null ? prodCod[1] : null;

                String codigoFinal = codbarun.length() == 4 ? codbarun : codigo;
                String referencia;
                if (codbarcx.equals(codbarun) || codbarcx.isEmpty()) referencia = tCodigo;
                else referencia = codbarcx;
                String codigoBarrasBase = codbarun.isEmpty() ? codbarcx : codbarun;
                String codigoBarras = codigoBarrasBase.length() > 14 ? "" : codigoBarrasBase;

                // Correções de dedupe (.txt linhas 311-317), na mesma ordem sequencial
                if (codigoBarras.equals(codigoFinal)) codigoBarras = "";
                if (codigoBarras.equals(referencia))  codigoBarras = "";
                if (codigoFinal.equals(referencia))   referencia = "";
                if (codigoFinal.equals(codigoBarras)) referencia = "";

                // Preços/estoque via TABPROFIL
                double[] fil1 = mapaFil1.get(codpro);
                double vendaBase   = fil1 != null ? fil1[1] : 0.0;
                double precoVenda2 = fil1 != null ? fil1[0] : 0.0;
                double precoCusto  = fil1 != null ? fil1[2] : 0.0;
                double precoCompra = fil1 != null ? fil1[3] : 0.0;
                double estoque     = fil1 != null ? fil1[4] : 0.0;
                Timestamp cadastro = mapaCadastro.get(codpro);

                Double venda3Obj = mapaFil2.get(codpro);
                double precoVenda3 = venda3Obj != null ? venda3Obj : 0.0;
                if (precoVenda3 == 0.0 && tVldesconto != null) {
                    try { precoVenda3 = Double.parseDouble(tVldesconto.trim().replace(",", ".")); }
                    catch (NumberFormatException ignored) { precoVenda3 = 0.0; }
                }

                // CORREÇÕES IMEDIATAS (.txt linhas 316-317, 327-329)
                if (precoVenda3 == vendaBase) precoVenda3 = 0.0;
                if (precoCusto == 0.0) precoCusto = precoCompra;
                if (precoVenda2 == vendaBase) precoVenda2 = 0.0;
                if (precoVenda2 == 0.0) precoVenda2 = precoVenda3;
                if (precoVenda3 == precoVenda2) precoVenda3 = 0.0;

                // FKs
                Integer idCategoria    = mapaCategoria.get(grupro);
                Integer idFornecedor   = mapaFornecedor.get(forpro01);
                Integer idFabricante   = mapaFabricante.get(fabpro);
                String  ncmLimpo       = InterageNcmStep.limpar(clasfiscal);
                if (ncmLimpo.length() == 7) ncmLimpo = "0" + ncmLimpo;
                Integer idNcm          = ncmLimpo.length() == 8 ? mapaNcm.get(ncmLimpo) : null;
                String  cestLimpo      = InterageNcmStep.limpar(cest);
                if (cestLimpo.length() == 6) cestLimpo = "0" + cestLimpo;
                Integer idCest         = cestLimpo.length() == 7 ? mapaCest.get(cestLimpo) : null;
                Integer idUnidade      = mapaUnidade.get(InterageUnidadeStep.chave(unidade, qtdemb));
                Integer idUnidadeAtacado2 = mapaUnidade.get(InterageUnidadeStep.chave(unemb, qtdemb));

                Integer idCst;
                if (simples) {
                    String cod = InterageCstCfopStep.resolverCodigoSimples(cst, mapaCstB);
                    idCst = mapaCstB.get(cod);
                } else {
                    String cod = InterageCstCfopStep.resolverCodigoNormal(cst);
                    idCst = mapaCstA.get(cod);
                    if (idCst == null) idCst = mapaCstA.get("00");
                }
                int idCfop = (idCst != null && (idCst == 9 || idCst == 22)) ? CFOP_ST : CFOP_VENDA;

                String podeBalanca    = "S".equalsIgnoreCase(balanca)   ? "S" : "N";
                String podeFracionado = "S".equalsIgnoreCase(meioameio) ? "S" : "N";

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigoFinal, 50));
                    pst.setString(i++, fit(referencia, 50));
                    pst.setString(i++, fit(codigoBarras, 15));
                    pst.setString(i++, fit(descpro.toUpperCase(), 250));
                    pst.setString(i++, fit(detalhe.toUpperCase(), 250));
                    pst.setString(i++, fit(regmsmed, 20));
                    setIntOrNull(pst, i++, idCategoria);
                    setIntOrNull(pst, i++, idFornecedor);
                    setIntOrNull(pst, i++, idFabricante);
                    setIntOrNull(pst, i++, idNcm);
                    setIntOrNull(pst, i++, idCest);
                    setIntOrNull(pst, i++, idUnidade);
                    setIntOrNull(pst, i++, idUnidadeAtacado2);
                    setIntOrNull(pst, i++, idCst);
                    pst.setInt(i++, idCfop);
                    pst.setDouble(i++, vendaBase);
                    pst.setDouble(i++, precoVenda2);
                    pst.setDouble(i++, precoVenda3);
                    pst.setDouble(i++, precoCusto);
                    pst.setDouble(i++, precoCompra);
                    pst.setDouble(i++, estoque);
                    if (cadastro != null) pst.setTimestamp(i++, cadastro); else pst.setNull(i++, Types.TIMESTAMP);
                    pst.setString(i++, fit(cstpis, 2));
                    pst.setString(i++, fit(cstcofins, 2));
                    pst.setDouble(i++, icms);
                    pst.setString(i++, "1");   // ativo (RGEVENTO=3 já filtrado; demais sempre ativos)
                    pst.setString(i++, podeBalanca);
                    pst.setString(i, podeFracionado);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageProdutoStep] codpro=" + codpro + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codpro=" + codpro + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABPRO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** TABPROFIL WHERE codfil=1 → codpro → [pratpro(venda2), prvapro(venda), prcomprava(custo), prcustocom(compra), qtdpro(estoque)]. */
    private Map<Integer, double[]> carregarProfil(Connection fb, int codfil) {
        Map<Integer, double[]> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODPRO, PRATPRO, PRVAPRO, PRCOMPRAVA, PRCUSTOCOM, QTDPRO " +
                "FROM TABPROFIL WHERE CODFIL = " + codfil);
            while (rs.next()) {
                int codpro = rs.getInt(1);
                mapa.put(codpro, new double[]{
                    numBR(rs, "PRATPRO"), numBR(rs, "PRVAPRO"),
                    numBR(rs, "PRCOMPRAVA"), numBR(rs, "PRCUSTOCOM"), numBR(rs, "QTDPRO") });
            }
        } catch (SQLException e) { LOG.warning("[InterageProdutoStep] TABPROFIL codfil=" + codfil + ": " + e.getMessage()); }
        finally { close(rs); close(st); }
        return mapa;
    }

    /** TABPROFIL WHERE codfil=1 → codpro → RGDATA (datahora_cadastro). */
    private Map<Integer, Timestamp> carregarCadastro(Connection fb) {
        Map<Integer, Timestamp> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPRO, RGDATA FROM TABPROFIL WHERE CODFIL = 1");
            while (rs.next()) {
                Timestamp t = rs.getTimestamp(2);
                if (t != null) mapa.put(rs.getInt(1), t);
            }
        } catch (SQLException e) { LOG.warning("[InterageProdutoStep] TABPROFIL rgdata: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return mapa;
    }

    /** TABPROFIL WHERE codfil=2 → codpro → PRVAPRO (preco_venda3 inicial — "outra empresa"). */
    private Map<Integer, Double> carregarVenda3(Connection fb) {
        Map<Integer, Double> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPRO, PRVAPRO FROM TABPROFIL WHERE CODFIL = 2");
            while (rs.next()) mapa.put(rs.getInt(1), numBR(rs, "PRVAPRO"));
        } catch (SQLException e) { LOG.warning("[InterageProdutoStep] TABPROFIL codfil=2: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * TABPROCOD (código de barras alternativo) → codpro → [codigo, vldesconto], primeiro
     * achado após os mesmos filtros de "lixo" que o .txt fazia via DELETE (linhas 270-281):
     * auto-duplicado (código = próprio codpro), símbolos soltos, e código já igual ao
     * código de barras único do produto (CODBARUN).
     */
    private Map<Integer, String[]> carregarProdCod(Connection fb) {
        Set<String> junk = new HashSet<>(java.util.Arrays.asList(
            ",", "'", "-", ".", "''", "+", "\"", "0,12", "0,79", "fer", "", "..", "n"));
        Map<Integer, String[]> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT t.CODPRO, t.CODIGO, t.VLDESCONTO, p.CODBARUN " +
                "FROM TABPROCOD t INNER JOIN TABPRO p ON p.CODPRO = t.CODPRO");
            while (rs.next()) {
                int codpro = rs.getInt(1);
                if (mapa.containsKey(codpro)) continue; // primeiro achado, igual ao LEFT JOIN sem GROUP BY do .txt
                String codigo = s(rs.getString(2));
                String vldesc = rs.getString(3);
                String codbarun = s(rs.getString(4));
                if (codigo.isEmpty()) continue;
                if (semZeroEsquerda(codigo).equals(semZeroEsquerda(String.valueOf(codpro)))) continue;
                if (junk.contains(codigo.toLowerCase())) continue;
                if (!codbarun.isEmpty() && semZeroEsquerda(codigo).equals(semZeroEsquerda(codbarun))) continue;
                mapa.put(codpro, new String[]{ codigo, vldesc });
            }
        } catch (SQLException e) { LOG.warning("[InterageProdutoStep] TABPROCOD: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return mapa;
    }

    private static String semZeroEsquerda(String v) {
        String r = v.replaceFirst("^0+", "");
        return r.isEmpty() ? "0" : r;
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback InterageProdutoStep");
    }
}
