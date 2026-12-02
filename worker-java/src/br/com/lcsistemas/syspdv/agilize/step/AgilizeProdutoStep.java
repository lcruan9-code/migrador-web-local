package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.produto
 *
 * <p>FKs resolvidas pelos steps anteriores:
 * grupo→categoria (mapaGrupoAgilize), unidade (UPPER), ncm, cest, fk_marca→fabricante (mapaMarcaAgilize),
 * e CST/CFOP a partir de CSOSN (SIMPLES, tabela B) ou CSTICMS (NORMAL, tabela A) — quem decide
 * é o regime escolhido no portal.
 * id_cfop é direto: 355 (ST, quando 60/500) ou 289 (venda).
 *
 * <p>ONDE ESTE STEP DIVERGE DO PRODO (de quem ele nasceu cópia) — três colunas que o
 * script do setor usa e o PRODO ignora:
 * <ul>
 *   <li><b>PREFIXO_BALANCA</b> → o código do produto, ver {@link #codigoDe};</li>
 *   <li><b>PR_CUSTO2</b> → {@code preco_custo} quando &gt; 0 (o PRODO manda PR_CUSTO para
 *       {@code preco_custo} e deixa {@code preco_compra} nulo). Aqui PR_CUSTO vai para
 *       {@code preco_compra} e PR_CUSTO2 para {@code preco_custo}, como no script.
 *       PR_CUSTO2 está preenchido em 361 dos 362 produtos desta base;</li>
 *   <li><b>ULTFORN</b> → {@code produto.id_fornecedor}, pelo mapa do FornecedorStep.</li>
 * </ul>
 */
@SuppressWarnings("unchecked")
public class AgilizeProdutoStep extends StepBase {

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
        Map<Integer,Integer>  mapaGrupo = (Map<Integer,Integer>) ctx.get("mapaGrupoAgilize");
        Map<Integer,Integer>  mapaMarca = (Map<Integer,Integer>) ctx.get("mapaMarcaAgilize");
        Map<String, Integer>  mapaCstA  = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB  = (Map<String, Integer>) ctx.get("mapaCstB");
        // PRODUTO.ULTFORN é o último fornecedor que vendeu o item; o script do setor o liga
        // por `fornecedor.codigo = produto.ultforn`, que é o mesmo PESSOA.CODIGO que o
        // AgilizeFornecedorStep guarda. 0 linhas preenchidas nesta base (medição de 02/12/2026).
        Map<Integer,Integer>  mapaForn  = ctx.getMapaFornecedor();

        if (mapaNcm == null)   mapaNcm = new HashMap<>();
        if (mapaCest == null)  mapaCest = new HashMap<>();
        if (mapaUnid == null)  mapaUnid = new HashMap<>();
        if (mapaGrupo == null) mapaGrupo = new HashMap<>();
        if (mapaMarca == null) mapaMarca = new HashMap<>();
        if (mapaCstA == null)  mapaCstA = new HashMap<>();
        if (mapaCstB == null)  mapaCstB = new HashMap<>();
        if (mapaForn == null)  mapaForn = new HashMap<>();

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
                "GRUPO, UNIDADE, FK_MARCA, PREFIXO_BALANCA, PR_CUSTO2, ULTFORN " +
                "FROM PRODUTO WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, referencia, local, trib_icmsaliqsaida, trib_pisaliqsaida, trib_cofinsaliqsaida, " +
                "preco_compra, preco_custo, preco_venda, estoque, estoque_minimo, trib_pissaida, trib_cofinssaida, " +
                "trib_genero, comissao, ativo, preco_venda2, qtd_minimapv2, pode_balanca, pode_fracionado, " +
                "datahora_cadastro, nome, origem_produto, peso_liquido, peso_bruto, " +
                "id_categoria, id_unidade, id_cst, id_cfop, id_ncm, id_cest, id_fabricante, id_fornecedor, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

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
                String prefBal = s(rs.getString("PREFIXO_BALANCA"));
                double prCust2 = clamp(rs.getDouble("PR_CUSTO2"));
                int    ultForn = rs.getInt("ULTFORN");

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
                String codProduto = codigoDe(codigo, prefBal, balanca);
                Integer idForn = ultForn > 0 ? mapaForn.get(ultForn) : null;
                String dtCadStr = (dtCad != null ? dtCad.toString() : new Date(System.currentTimeMillis()).toString()) + " " + horaNow;

                try {
                    pst.setString(1, fit(codProduto, 50));
                    pst.setString(2, fit(codBarras, 15));
                    pst.setString(3, fit(referencia, 50));
                    pst.setString(4, fit(local, 80));
                    pst.setDouble(5, aliqIcm);
                    pst.setDouble(6, aliqPis);
                    pst.setDouble(7, aliqCof);
                    pst.setDouble(8, prCusto);                      // preco_compra
                    pst.setDouble(9, prCust2 > 0.0 ? prCust2 : prCusto);  // preco_custo
                    pst.setDouble(10, prVenda);
                    pst.setDouble(11, qtdAt);
                    pst.setDouble(12, qtdMin);
                    pst.setString(13, fit(csts, 2));
                    pst.setString(14, fit(csts, 2));
                    pst.setString(15, tribGenero);
                    pst.setDouble(16, comiss);
                    pst.setString(17, "S".equalsIgnoreCase(ativo) ? "1" : "0");
                    pst.setDouble(18, prAtac);
                    pst.setDouble(19, qtdAtac);
                    pst.setString(20, balanca);
                    pst.setString(21, balanca);
                    pst.setString(22, dtCadStr);
                    pst.setString(23, fit(descr.toUpperCase(), 250));
                    pst.setString(24, fit(origem, 1));
                    pst.setDouble(25, pesoL);
                    pst.setDouble(26, pesoB);
                    if (idCat  != null) pst.setInt(27, idCat);  else pst.setNull(27, Types.INTEGER);
                    if (idUnid != null) pst.setInt(28, idUnid); else pst.setNull(28, Types.INTEGER);
                    if (idCst  != null) pst.setInt(29, idCst);  else pst.setNull(29, Types.INTEGER);
                    pst.setInt(30, idCfop);
                    if (idNcm  != null) pst.setInt(31, idNcm);  else pst.setNull(31, Types.INTEGER);
                    if (idCest != null) pst.setInt(32, idCest); else pst.setNull(32, Types.INTEGER);
                    if (idFab  != null) pst.setInt(33, idFab);  else pst.setNull(33, Types.INTEGER);
                    if (idForn != null) pst.setInt(34, idForn); else pst.setNull(34, Types.INTEGER);
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    LOG.warning("[AgilizeProdutoStep] cod=" + codigo + ": " + e.getMessage());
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

    /**
     * Código do produto no LC. É a ÚNICA regra em que o AGILIZE diverge do PRODO, e são
     * dois passos do script do setor, nesta ordem:
     *
     * <pre>
     *   select if(length(trim(prefixo_balanca))&gt;=1, prefixo_balanca, codigo) ...
     *   update ... set codigo = substr(codigo,2,length(codigo))
     *          where pode_balanca = 'S' and codigo like '20%';
     * </pre>
     *
     * <p>POR QUE PARECE ERRADO. O segundo passo tira só o PRIMEIRO caractere: "2001234"
     * vira "001234", e não "01234" nem os 4 dígitos do padrão de balança de outros sistemas
     * (ACMIL). Não é descuido — o AGILIZE grava em PREFIXO_BALANCA o código já montado com o
     * prefixo '2' da etiqueta EAN-13 de peso variável, e o PDV do LC remonta a etiqueta a
     * partir do que sobra. Mexer nisso muda o que a balança lê.
     *
     * <p>O corte só vale para quem É balança: produto comum cujo código comece com 20
     * (há 0 nesta base, mas pode haver em outro cliente) fica intacto.
     *
     * <p>MEDIÇÃO (02/12/2026, base BANCO.FDB do cliente): PREFIXO_BALANCA está vazio nos
     * 362 produtos e PRODUTO_PESADO é 'N' nos 362 — ou seja, nesta base a regra não troca
     * nenhum código. Ela existe aqui porque o script do setor a aplica, e o catálogo
     * registra 6 migrações AGILIZE feitas à mão antes desta. Coberta por teste unitário.
     */
    static String codigoDe(int codigo, String prefixoBalanca, String podeBalanca) {
        String base = (prefixoBalanca != null && !prefixoBalanca.trim().isEmpty())
            ? prefixoBalanca.trim()
            : String.valueOf(codigo);
        if ("S".equalsIgnoreCase(podeBalanca) && base.startsWith("20")) return base.substring(1);
        return base;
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback AgilizeProdutoStep");
    }
}
