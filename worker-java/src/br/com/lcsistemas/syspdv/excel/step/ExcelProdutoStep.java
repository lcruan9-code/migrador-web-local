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

    /**
     * O INSERT do produto. É constante para o teste poder executá-lo contra o
     * {@code banco_novo.sql} de verdade: o compilador não lê SQL em String, e a contagem de
     * {@code ?} contra a lista de colunas só estoura em produção — foi assim que um INSERT com
     * 11 {@code ?} e 10 parâmetros chegou na casa do cliente (contrato, seção 8).
     *
     * <p>Os índices dos parâmetros estão escritos um a um no bind, logo abaixo. Coluna nova
     * entra no <b>fim</b> da lista: no meio, ela renumeraria todos os índices seguintes em
     * silêncio. A 24ª é {@code id_empresa}, literal {@code 1}, e por isso o parâmetro N
     * corresponde à coluna N+1 daí em diante.
     */
    static final String SQL_INSERT =
        "INSERT INTO lc_sistemas.produto(" +
        "pode_lerpeso, pode_balanca, pode_fracionado, codigo, codigo_barras, referencia, " +
        "nome, estoque, trib_icmsaliqsaida, preco_custo, preco_venda, descricao, " +
        "estoque_minimo, estoque_max, id_ncm, id_subcategoria, id_categoria, id_unidade, id_fabricante, " +
        "id_fornecedor, id_cest, id_cst, id_cfop, id_empresa, ativo, " +
        "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, " +
        "preco_venda2, preco_venda3, preco_venda4, qtd_minimapv2, qtd_minimapv3, observacoes, " +
        "local, trib_unidadetributavel, " +
        "id_unidadeatacado2, id_unidadeatacado3, id_unidadeatacado4, qtd_minimapv4, " +
        "trib_fatorunidade, origem_produto) " +
        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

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
        // Quantos produtos levaram o par uTrib+fator, e quantos tinham a unidade mapeada mas
        // ficaram sem ela por falta da quantidade. O segundo número é o que o suporte precisa
        // ver ANTES de entregar: unidade descartada em silêncio vira nota sem uTrib na loja.
        int comUnidTrib = 0, unidDescartada = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, SQL_INSERT);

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
                // A planilha escreve a alíquota com o símbolo: "18%", "0,65%". O parseNumero
                // descarta tudo que não é dígito, vírgula ou ponto, então o % não atrapalha.
                double icmsAliq = clamp(ExcelValores.parseNumero(ExcelValores.campo(r, "icms_aliquota")));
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
                // Terceira forma: UMA coluna so', com a sigla dizendo QUAL balanca (ver
                // pesaveis()). Soma com as colunas dedicadas — 'S' de qualquer uma vale.
                Pesavel pes = pesaveis(ExcelValores.campo(r, "pesaveis"));
                if (pes.balanca) balancaSN = "S";
                if (pes.lerPeso) lerPesoSN = "S";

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
                    // Alíquota de ICMS da saída. Ficava CHUMBADA em 0 — planilha que trazia a
                    // coluna perdia o valor em silêncio, e o GrupoTributacaoStep, que monta os
                    // grupos a partir dela, colapsava a loja inteira num grupo de 0%. Apareceu
                    // na planilha do SEBRAE (16/11/2026), que traz "Aliquota_ICMS" por produto.
                    // Coluna não mapeada continua 0, como antes.
                    pst.setDouble(9,  icmsAliq);                  // trib_icmsaliqsaida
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
                    // A partir de quantas unidades cada tabela de preço passa a valer. Antes
                    // ia NULL fixo, e isso tinha um efeito que não era óbvio: o
                    // ExcelAjusteGeralStep só herda a unidade de atacado quando
                    // qtd_minimapv > 0, então a tabela de atacado chegava no LC sem mínima
                    // E sem unidade. Agora vem da planilha ou do valor digitado no portal.
                    setDoubleOrNull(pst, 32, qtdMinima(r, "qtd_minima2", ctx));
                    setDoubleOrNull(pst, 33, qtdMinima(r, "qtd_minima3", ctx));
                    pst.setString(34, obsBarras);                // observacoes (barras original, se tratado)
                    // local: onde o produto fica na loja (prateleira, gôndola, corredor). É o
                    // campo que o LC mostra na conferência e no inventário. varchar(80).
                    pst.setString(35, fit(ExcelValores.campo(r, "local"), 80));
                    // Unidade tributável (uTrib) e o fator que vira a qTrib da NF-e. Andam
                    // JUNTOS: sem fator > 0 a unidade não é gravada. Ver o javadoc de
                    // unidadeTributavel() — é regra fiscal, não estilo.
                    Double fatorTrib = fatorUnidadeTributavel(r);
                    pst.setString(36, fit(unidadeTributavel(r, fatorTrib), 10));
                    if (fatorTrib == null && !ExcelValores.campo(r, "unidade_tributavel").trim().isEmpty())
                        unidDescartada++;
                    if (fatorTrib != null) comUnidTrib++;
                    // A unidade de venda das tabelas 2, 3 e 4 — a caixa, o fardo, o pacote.
                    // Coluna não mapeada (ou sigla que não virou unidade) fica NULL, e não 0:
                    // o ExcelAjusteGeralStep é quem decide o default no fim, e ele só mexe no
                    // que está nulo. Zerar aqui apagaria essa decisão.
                    setIntOrNull(pst, 37, idUnidadeAtacado(r, "unidade_atacado2", mUnid));
                    setIntOrNull(pst, 38, idUnidadeAtacado(r, "unidade_atacado3", mUnid));
                    setIntOrNull(pst, 39, idUnidadeAtacado(r, "unidade_atacado4", mUnid));
                    setDoubleOrNull(pst, 40, qtdMinima(r, "qtd_minima4", ctx));
                    // Coluna NOVA entra no fim da lista do INSERT (ver o javadoc do
                    // SQL_INSERT): no meio ela renumeraria tudo daqui para baixo em silêncio.
                    setDoubleOrNull(pst, 41, fatorTrib);
                    // Origem do produto (0 nacional, 1 importacao direta, ...). O BLING traz:
                    // MEDIDO em 16/12/2026, 1.601 com "0" mas 50 com "2", 20 com "5" e 6 com
                    // "1" — sem esta coluna os 76 sairiam como nacional, e a origem entra na
                    // composicao do grupo de tributacao.
                    pst.setString(42, origemProduto(ExcelValores.campo(r, "origem")));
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

        // Quantidade mínima fora de 0..999 não derruba o produto, mas o operador precisa saber
        // que um número da planilha foi cortado — senão a mínima errada só aparece no PDV.
        Object ajust = ctx.get(CHAVE_QTD_AJUSTADA);
        if (ajust instanceof Integer && ((Integer) ajust).intValue() > 0) {
            LOG.warning("[ExcelProdutoStep] " + ajust + " quantidade(s) mínima(s) de atacado fora "
                + "da faixa 0..999 — ajustada(s) para o limite, registro mantido.");
        }

        // Unidade tributavel: o segundo numero e' o que o suporte precisa ver ANTES de
        // entregar. Unidade descartada em silencio vira nota sem uTrib na loja do cliente,
        // e so' aparece quando a SEFAZ rejeita. WARNING, nao INFO, de proposito.
        if (unidDescartada > 0) {
            LOG.warning("[ExcelProdutoStep] " + unidDescartada + " produto(s) tinham unidade "
                + "tributavel na planilha mas NAO a quantidade (qTrib) — a unidade nao foi "
                + "migrada. Unidade com fator zero e' rejeitada na SEFAZ. Informe a coluna da "
                + "quantidade, ou um valor fixo, na tela de mapeamento.");
        }
        if (comUnidTrib > 0) {
            LOG.info("[ExcelProdutoStep] " + comUnidTrib + " produto(s) migrados com o par "
                + "unidade tributavel + fator.");
        }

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

    /**
     * A unidade em que uma tabela de preço é vendida → {@code produto.id_unidadeatacado2..4}.
     *
     * <p>A planilha traz a sigla ("UN", "CX", "FD"), não o id. Ela resolve contra o MESMO mapa
     * da unidade do produto, que o {@link ExcelUnidadeStep} já encheu com as siglas das quatro
     * colunas — por isso "UN" aqui é a mesma linha de "UN" lá, e não uma unidade duplicada.
     *
     * <p>Devolve {@code null} quando a coluna não foi mapeada ou veio vazia. Nulo é a resposta
     * certa, não zero: quem decide o default é o {@code ExcelAjusteGeralStep} no fim da
     * migração, e ele só preenche o que está nulo. Diferente da unidade do produto, aqui
     * <b>não</b> se cai para "UN": vender a tabela 2 em unidade quando a planilha não disse
     * nada é inventar preço de atacado.
     *
     * <p>Sigla que o LC não tinha não cai aqui: o {@link ExcelUnidadeStep} cria a unidade
     * antes, exatamente como já fazia com a coluna da unidade do produto. A planilha é quem
     * manda — "FD6" e "PCT" são unidades de verdade do cliente, não lixo.
     */
    /** O teto da quantidade mínima de atacado. Acima disso não é mínima, é digitação errada. */
    static final int QTD_MINIMA_MAX = 999;

    /** Quantas linhas tiveram a quantidade mínima cortada — vai para o log do job. */
    static final String CHAVE_QTD_AJUSTADA = "excelQtdMinimaAjustada";

    /**
     * A partir de quantas unidades a tabela de preço passa a valer →
     * {@code produto.qtd_minimapv2..4}.
     *
     * <p>Chega da coluna da planilha ou do campo "Qtd. mínima atacado (padrão)" do portal — o
     * portal preenche o campo da linha nos dois casos, então aqui o caminho é um só. O valor é
     * um <b>inteiro de 0 a 999</b>.
     *
     * <p>Fora da faixa, <b>corta e mantém o registro</b>, como o resto do worker faz com campo
     * maior que a coluna: negativo vira 0 e acima de 999 vira 999, com a contagem no log. O
     * portal já barra na tela, mas a planilha pode trazer qualquer coisa e um produto não pode
     * cair por causa disso. Coluna ausente ou vazia devolve {@code null}, e aí quem decide é o
     * {@code ExcelAjusteGeralStep}.
     */
    static Double qtdMinima(Map<String, String> r, String campo, MigracaoContext ctx) {
        String bruto = ExcelValores.campo(r, campo);
        if (bruto.trim().isEmpty()) return null;
        double v = ExcelValores.parseNumero(bruto);
        double corrigido = v < 0 ? 0 : (v > QTD_MINIMA_MAX ? QTD_MINIMA_MAX : v);
        if (corrigido != v && ctx != null) {
            Object n = ctx.get(CHAVE_QTD_AJUSTADA);
            ctx.put(CHAVE_QTD_AJUSTADA, Integer.valueOf((n instanceof Integer ? (Integer) n : 0) + 1));
        }
        return Double.valueOf(Math.floor(corrigido));
    }

    static Integer idUnidadeAtacado(Map<String, String> r, String campo, Map<String, Integer> mUnid) {
        String sigla = ExcelValores.campo(r, campo).trim().toUpperCase();
        if (sigla.isEmpty()) return null;
        return mUnid.get(fit(sigla, 6).toUpperCase());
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
     * ou {@code KG}.
     *
     * <h3>Contraintuitivo de propósito: a unidade só vale acompanhada do fator</h3>
     * {@code uTrib} e {@code qTrib} são um par na NF-e, e {@code qTrib} sai de
     * {@code qCom × trib_fatorunidade}. <b>Fator zero com unidade preenchida gera
     * {@code qTrib = 0}, que a SEFAZ rejeita</b> — então esta função só devolve a unidade
     * quando {@link #fatorUnidadeTributavel} achou um fator maior que zero.
     *
     * <p><b>O que havia aqui antes, e por que mudou (08/12/2026):</b> a versão anterior
     * devolvia {@code "UN"} fixo quando a planilha não trazia a coluna, com a justificativa
     * de que "nota com uTrib em branco é rejeitada". Só que o {@code trib_fatorunidade}
     * nunca era gravado — não estava nem na lista do INSERT — e o {@code ExcelAjusteGeralStep}
     * o zerava depois. Ou seja: <b>todo</b> produto migrado por Excel saía com unidade
     * preenchida e fator 0, que é justamente a combinação rejeitada. Reportado pelo operador
     * a partir do campo. Decisão dele em 08/12/2026: <b>sem quantidade, sem unidade</b> — o
     * LC usa a unidade comercial do produto na emissão.
     *
     * <p>Quem quiser reviver o default precisa trazer junto um fator, nunca a unidade
     * sozinha.
     *
     * <p>O valor mapeado passa só por {@code trim} e maiúscula. <b>Não</b> traduzimos
     * "Quilo" para KG nem "Peça" para UN: o operador escolheu a coluna, e adivinhar a
     * unidade fiscal de um produto é o tipo de palpite que vira rejeição na SEFAZ.
     */
    static String unidadeTributavel(Map<String, String> r, Double fator) {
        if (fator == null) return "";
        String v = ExcelValores.campo(r, "unidade_tributavel");
        String t = v == null ? "" : v.trim().toUpperCase();
        return t;
    }

    /**
     * O fator que transforma a quantidade comercial na tributável →
     * {@code produto.trib_fatorunidade}. É o que vira o {@code qTrib} da NF-e.
     *
     * <p>Chega da coluna da planilha ou do campo "Quantidade tributável" do portal — o portal
     * preenche o campo da linha nos dois casos, então aqui o caminho é um só, igual ao que a
     * {@link #qtdMinima} já fazia.
     *
     * <p>Devolve {@code null} — e não zero — quando a coluna não veio, veio vazia, não é
     * número, ou é <b>menor ou igual a zero</b>. Nulo faz a unidade tributável sair vazia
     * junto, que é a regra do par. Zero aqui seria pior que nulo: ficaria indistinguível de
     * um fator legítimo e levaria a unidade junto para a nota rejeitada.
     */
    static Double fatorUnidadeTributavel(Map<String, String> r) {
        String bruto = ExcelValores.campo(r, "qtd_tributavel");
        if (bruto == null || bruto.trim().isEmpty()) return null;
        double v = ExcelValores.parseNumero(bruto);
        if (Double.isNaN(v) || Double.isInfinite(v) || v <= 0) return null;
        return Double.valueOf(v);
    }

    /** Qual das duas balanças uma única célula ligou. */
    static final class Pesavel {
        final boolean balanca;   // pode_balanca + pode_fracionado (balanca de ETIQUETA, do setor)
        final boolean lerPeso;   // pode_lerpeso (balanca do CHECKOUT, o caixa pesa na hora)
        Pesavel(boolean balanca, boolean lerPeso) { this.balanca = balanca; this.lerPeso = lerPeso; }
    }

    private static final Pesavel NENHUMA = new Pesavel(false, false);

    /**
     * Uma coluna so' para as DUAS balancas, com a sigla dizendo qual.
     *
     * <p>MEDIDO em 03/12/2026 na planilha do KITANDA KAZUHIRO (3.842 produtos): a coluna
     * {@code pesaveis} tem 3.427 celulas vazias, <b>226 "CX"</b> e <b>189 "B"</b> — conjuntos
     * disjuntos, nenhum terceiro valor. O cliente definiu as siglas:
     * <b>CX = le o peso na balanca do CHECKOUT</b> ({@code pode_lerpeso}) e
     * <b>B = vai para a balanca de etiqueta por integracao com o MGV</b>
     * ({@code pode_balanca} + {@code pode_fracionado}).
     *
     * <p><b>Por que nao da' para mapear essa coluna no campo {@code balanca} que ja' existia:</b>
     * o {@code parseSN} devolve "N" tanto para "CX" quanto para "B" (nenhum comeca com
     * S/1/T/Y nem contem "BALAN"). A planilha inteira entraria com as duas balancas
     * desligadas, <b>em silencio</b> — 415 produtos pesaveis virando produto de prateleira.
     *
     * <p>Celula com um "sim" generico ("S", "SIM", "1") cai na balanca do setor: e' o que
     * "pesavel" sempre significou no importador, e e' o sinonimo que o campo {@code balanca}
     * ja' usava. O <b>"X"</b> entra aqui e NAO no {@code parseSN}: numa coluna de marcacao o
     * X e' o "sim" de sempre, mas nas colunas S/N dos outros clientes ele nunca significou
     * isso — mexer no parseSN mudaria a balanca de toda planilha ja' migrada.
     */
    static Pesavel pesaveis(String v) {
        if (v == null) return NENHUMA;
        String t = v.trim().toUpperCase();
        if (t.isEmpty()) return NENHUMA;
        boolean cx = t.contains("CX") || t.contains("CHECK") || t.contains("CAIXA");
        boolean b  = t.equals("B") || t.contains("BALAN") || t.contains("ETIQ") || t.contains("MGV");
        if (!cx && !b && ("S".equals(parseSN(t)) || t.equals("X"))) b = true;
        return (cx || b) ? new Pesavel(b, cx) : NENHUMA;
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

    /** Origem da NF-e: um digito de 0 a 8. Vazio, lixo ou fora da faixa viram "0" (nacional). */
    static String origemProduto(String bruto) {
        String t = bruto == null ? "" : bruto.trim();
        if (t.length() == 1 && t.charAt(0) >= '0' && t.charAt(0) <= '8') return t;
        return "0";
    }
}
