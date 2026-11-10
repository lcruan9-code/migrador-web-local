package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;

import java.sql.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EXCEL (registros normalizados) → lc_sistemas.produto
 *
 * <p>Uma linha da planilha = um produto. Resolve FKs pelos mapas montados pelos
 * steps anteriores:
 * <ul>
 *   <li>ncm/cest por código (mapaNcmExcel/mapaCestExcel);</li>
 *   <li>categoria/unidade/fabricante por nome UPPER (mapaCategoriaExcel/
 *       mapaUnidadeExcel/mapaFabricanteExcel); unidade default "UN";</li>
 *   <li>CST por REGIME (mapaCstA/B) — coluna "cst" opcional; se vazia, usa o
 *       padrão do regime (SIMPLES→'102' tabela B; NORMAL→'00' tabela A);</li>
 *   <li>CFOP = id_cst do DESTINO 9|22 → 355, senão 289.</li>
 * </ul>
 * <p>Subcategoria, fornecedor e CFOP vêm das colunas de mesmo nome quando a planilha as traz
 * (ExcelSubcategoriaStep / ExcelFornecedorNomeStep / tabela cfop do LC).
 */
@SuppressWarnings("unchecked")
public class ExcelProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistros");
        if (regs == null) regs = Collections.emptyList();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mNcm  = mapaStr(ctx, "mapaNcmExcel");
        Map<String, Integer> mCest = mapaStr(ctx, "mapaCestExcel");
        Map<String, Integer> mCat  = mapaStr(ctx, "mapaCategoriaExcel");
        Map<String, Integer> mSub  = mapaStr(ctx, "mapaSubcategoriaExcel");
        Map<String, Integer> mForn = mapaStr(ctx, ExcelFornecedorNomeStep.CHAVE_MAPA);
        Map<String, Integer> mCfop = mapaStr(ctx, "mapaCfopExcel");
        Map<String, Integer> mUnid = mapaStr(ctx, "mapaUnidadeExcel");
        Map<String, Integer> mFab  = mapaStr(ctx, "mapaFabricanteExcel");
        Map<String, Integer> mCstA = mapaStr(ctx, "mapaCstA");
        Map<String, Integer> mCstB = mapaStr(ctx, "mapaCstB");

        int ins = 0, err = 0, ign = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "pode_lerpeso, pode_balanca, pode_fracionado, codigo, codigo_barras, referencia, " +
                "nome, estoque, trib_icmsaliqsaida, preco_custo, preco_venda, descricao, " +
                "estoque_minimo, estoque_max, id_ncm, id_subcategoria, id_categoria, id_unidade, id_fabricante, " +
                "id_fornecedor, id_cest, id_cst, id_cfop, id_empresa, ativo, " +
                "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, " +
                "preco_venda2, preco_venda3, preco_venda4, qtd_minimapv2, qtd_minimapv3, observacoes, " +
                "local, trib_unidadetributavel) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,?,?,?,?,?,?,?,?,?,?)");

            for (Map<String, String> r : regs) {
                String nome = ExcelValores.campo(r, "nome");
                if (nome.isEmpty()) { ign++; continue; }
                String codigo = ExcelValores.campo(r, "codigo");   // código interno do outro sistema → produto.codigo

                // Código de barras: a coluna pode trazer 1-2 (ou mais) códigos juntos em qualquer
                // separador e/ou códigos com dígitos demais. Extrai os VÁLIDOS (GTIN 8/12/13/14):
                // o último vira codigo_barras; o outro vira referência (se vazia). O valor ORIGINAL
                // completo é preservado em observacoes sempre que houver tratamento.
                String barrasRaw = ExcelValores.campo(r, "codigo_barras");
                java.util.List<String> validas = ExcelValores.codigosBarrasValidos(barrasRaw);
                String codBarras = validas.isEmpty() ? "" : validas.get(validas.size() - 1);
                String refDeBarras = "";
                for (String v : validas) { if (!v.equals(codBarras)) { refDeBarras = v; break; } }
                String referencia = ExcelValores.campo(r, "referencia");
                if (referencia.isEmpty() && !refDeBarras.isEmpty()) referencia = refDeBarras;
                String obsBarras = "";
                if (!barrasRaw.trim().isEmpty()
                        && (validas.size() > 1 || !ExcelValores.digits(barrasRaw).equals(codBarras))) {
                    obsBarras = "COD. BARRAS ORIGINAL: " + barrasRaw.trim();
                }
                String descricao  = ExcelValores.campo(r, "descricao");
                double precoCusto = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "preco_custo")));
                double precoVenda = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "preco_venda")));
                // As tabelas 2, 3 e 4 do LC. Coluna nao mapeada fica NULL (e nao 0): o zero
                // seria um preco de venda de verdade na tela do PDV.
                Double precoVenda2 = precoOpcional(r, "preco_venda2");
                Double precoVenda3 = precoOpcional(r, "preco_venda3");
                Double precoVenda4 = precoOpcional(r, "preco_venda4");
                double estoque    = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "estoque")));
                double estoqueMin = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "estoque_minimo")));
                double estoqueMax = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "estoque_max")));

                String codNcm  = ExcelValores.ncm(ExcelValores.campo(r, "ncm"));
                String codCest = ExcelValores.cest(ExcelValores.campo(r, "cest"));
                String sitCst  = ExcelValores.campo(r, "cst");
                String pisCst  = ExcelValores.campo(r, "pis");
                double pisAliq = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "pis_aliquota")));
                String cofCst  = ExcelValores.campo(r, "cofins");
                double cofAliq = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "cofins_aliquota")));
                String catTxt  = ExcelValores.campo(r, "categoria").toUpperCase();
                String subTxt  = ExcelValores.campo(r, "subcategoria").toUpperCase();
                String fabTxt  = ExcelValores.campo(r, "fabricante").toUpperCase();
                String fornTxt = ExcelValores.campo(r, "fornecedor").toUpperCase();
                String cfopTxt = ExcelCfopCst.norm(ExcelValores.campo(r, "cfop"));
                String uniTxt  = ExcelValores.campo(r, "unidade").toUpperCase();
                if (uniTxt.isEmpty()) uniTxt = "UN";
                String balancaSN = parseSN(ExcelValores.campo(r, "balanca"));  // pode_balanca + pode_fracionado
                // Balanca de CHECKOUT (le o peso no caixa) e' outra coluna, independente da
                // balanca do setor: no CPLUG do MERCADO MANECO sao 154 pesados e 42 desses
                // tambem passam pela balanca do caixa. Quem nao mapeia a coluna fica em 'N'.
                String lerPesoSN = parseSN(ExcelValores.campo(r, "lerpeso"));  // pode_lerpeso

                Integer idNcm  = codNcm.length() == 8 ? mNcm.get(codNcm) : null;
                Integer idCest = codCest.length() == 7 ? mCest.get(codCest) : null;
                Integer idCat  = catTxt.isEmpty() ? null : mCat.get(catTxt);
                Integer idSub  = subTxt.isEmpty() ? null : mSub.get(subTxt);
                Integer idFab  = fabTxt.isEmpty() ? null : mFab.get(fabTxt);
                Integer idForn = fornTxt.isEmpty() ? null : mForn.get(fornTxt);
                Integer idUnid = mUnid.get(uniTxt);
                if (idUnid == null) idUnid = mUnid.get("UN");

                // CST: o que a planilha informou manda. Sem CST mas com CFOP, o CFOP decide
                // (ver ExcelCfopCst) — e' o caso do relatorio que so' traz CFOP.
                String cstEfetivo = sitCst;
                if (cstEfetivo.isEmpty() && !cfopTxt.isEmpty()) {
                    cstEfetivo = ExcelCfopCst.codigoTributario(cfopTxt, simples);
                    if (cstEfetivo == null) cstEfetivo = "";
                }
                Integer idCst  = resolverCst(cstEfetivo, simples, mCstA, mCstB);
                // CFOP: o da planilha, quando o LC conhece o codigo; senao o padrao pelo CST.
                Integer idCfop = cfopTxt.isEmpty() ? null : mCfop.get(cfopTxt);
                if (idCfop == null) {
                    idCfop = (idCst != null) ? ((idCst == 9 || idCst == 22) ? CFOP_ST : CFOP_VENDA) : null;
                }

                try {
                    pst.setString(1,  lerPesoSN);                 // pode_lerpeso
                    pst.setString(2,  balancaSN);                 // pode_balanca
                    pst.setString(3,  balancaSN);                 // pode_fracionado (junto com balança)
                    pst.setString(4,  fit(codigo, 50));           // codigo (interno do sistema origem)
                    pst.setString(5,  fit(codBarras, 15));
                    pst.setString(6,  fit(referencia, 50));
                    pst.setString(7,  fit(nome, 250).toUpperCase());
                    pst.setDouble(8,  estoque);
                    pst.setDouble(9,  0);                         // trib_icmsaliqsaida
                    pst.setDouble(10, precoCusto);
                    pst.setDouble(11, precoVenda);
                    pst.setString(12, fit(descricao, 250));
                    pst.setDouble(13, estoqueMin);                // estoque_minimo
                    pst.setDouble(14, estoqueMax);                // estoque_max
                    setIntOrNull(pst, 15, idNcm);
                    setIntOrNull(pst, 16, idSub);                 // id_subcategoria
                    setIntOrNull(pst, 17, idCat);
                    setIntOrNull(pst, 18, idUnid);
                    setIntOrNull(pst, 19, idFab);
                    setIntOrNull(pst, 20, idForn);                // id_fornecedor
                    setIntOrNull(pst, 21, idCest);
                    setIntOrNull(pst, 22, idCst);
                    setIntOrNull(pst, 23, idCfop);
                    pst.setString(24, "1");                       // ativo
                    pst.setString(25, fit(pisCst, 2));           // trib_pissaida (CST PIS)
                    pst.setDouble(26, pisAliq);                   // trib_pisaliqsaida
                    pst.setString(27, fit(cofCst, 2));           // trib_cofinssaida (CST COFINS)
                    pst.setDouble(28, cofAliq);                   // trib_cofinsaliqsaida
                    setDoubleOrNull(pst, 29, precoVenda2);       // preco_venda2 (coluna mapeada do Excel)
                    setDoubleOrNull(pst, 30, precoVenda3);       // preco_venda3
                    setDoubleOrNull(pst, 31, precoVenda4);       // preco_venda4
                    setDoubleOrNull(pst, 32, null);              // qtd_minimapv2
                    setDoubleOrNull(pst, 33, null);              // qtd_minimapv3
                    pst.setString(34, obsBarras);                // observacoes (barras original, se tratado)
                    // local: onde o produto fica na loja (prateleira, gôndola, corredor). É o
                    // campo que o LC mostra na conferência e no inventário. varchar(80).
                    pst.setString(35, fit(ExcelValores.campo(r, "local"), 80));
                    // Unidade tributável (uTrib da NF-e). Em geral 'UN' ou 'KG'. Quando a
                    // planilha não traz a coluna, vai 'UN' — que é o padrão do LC e o caso
                    // da esmagadora maioria dos produtos. Sem isso o campo sairia VAZIO:
                    // os steps de ajuste só põem '' onde está nulo, e nota com uTrib em
                    // branco é rejeitada na SEFAZ.
                    pst.setString(36, fit(unidadeTributavel(r), 10));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ExcelProdutoStep] nome=" + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto nome=" + nome + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo produto: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O preço de uma tabela extra (2, 3 ou 4), ou {@code null} quando a coluna não foi
     * mapeada na planilha — para o produto não nascer com R$ 0,00 numa tabela que a loja
     * nem usa.
     */
    private static Double precoOpcional(Map<String, String> r, String campo) {
        String bruto = ExcelValores.campo(r, campo);
        return bruto.isEmpty() ? null : clamp(ExcelValores.parseNumero(bruto));
    }

    /** SIMPLES usa tabela 'B'; NORMAL usa 'A'. Espelha o LinkProProdutoStep. */
    private static Integer resolverCst(String sitRaw, boolean simples,
                                       Map<String, Integer> mCstA, Map<String, Integer> mCstB) {
        String sit = sitRaw == null ? "" : sitRaw.trim();
        String num = sit.replaceAll("[^0-9]", "");
        if (simples) {
            String cod = num.isEmpty() ? "102" : num;
            return mCstB.get(cod);
        }
        String cod;
        if (num.isEmpty()) cod = "00";
        else switch (num) {
            case "102": cod = "00"; break;
            case "500": cod = "60"; break;
            case "400": cod = "41"; break;
            default:    cod = num;
        }
        return mCstA.get(cod);
    }

    private static Map<String, Integer> mapaStr(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    private static void setDoubleOrNull(PreparedStatement pst, int idx, Double v) throws SQLException {
        if (v != null) pst.setDouble(idx, v); else pst.setNull(idx, Types.DOUBLE);
    }

    /**
     * A unidade tributável do produto — o {@code uTrib} da NF-e.
     *
     * <p>É a unidade em que a quantidade é declarada para o fisco. Quase sempre {@code UN}
     * ou {@code KG}; por isso o padrão é <b>UN</b> quando a planilha não traz a coluna ou a
     * célula está vazia.
     *
     * <p><b>Por que não deixar nulo:</b> os steps de ajuste só preenchem
     * {@code trib_unidadetributavel} com string vazia onde ela está NULL — o produto sairia
     * com o campo em branco, e nota fiscal com {@code uTrib} vazio é rejeitada.
     *
     * <p>O valor mapeado passa só por {@code trim} e maiúscula. <b>Não</b> traduzimos
     * "Quilo" para KG nem "Peça" para UN: o operador escolheu a coluna, e adivinhar a
     * unidade fiscal de um produto é o tipo de palpite que vira rejeição na SEFAZ.
     */
    static String unidadeTributavel(Map<String, String> r) {
        String v = ExcelValores.campo(r, "unidade_tributavel");
        String t = v == null ? "" : v.trim().toUpperCase();
        return t.isEmpty() ? "UN" : t;
    }

    /** Texto → "S"/"N" (default "N"). Aceita S/SIM/1/TRUE/Y e "balança". */
    /** Visivel ao teste: e' o que decide as 3 flags de balanca a partir do texto da planilha. */
    static String parseSN(String v) {
        if (v == null) return "N";
        String t = v.trim().toUpperCase();
        if (t.isEmpty()) return "N";
        if (t.startsWith("S") || t.startsWith("1") || t.startsWith("T") || t.startsWith("Y") || t.contains("BALAN"))
            return "S";
        return "N";
    }

    /** Limita valores absurdos que estouram double(12,4) do destino. */
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ExcelProdutoStep");
    }
}
