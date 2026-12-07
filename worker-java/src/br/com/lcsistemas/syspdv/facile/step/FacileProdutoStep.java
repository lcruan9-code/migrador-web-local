package br.com.lcsistemas.syspdv.facile.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * FACILE ({@code PRODUTOS}) → {@code lc_sistemas.produto}
 *
 * <p>MEDIDO em 07/12/2026: <b>5.777 produtos</b>, todos com nome, todos em {@code LOJA = 1}
 * e todos com {@code ATIVO = 1} (a origem não esconde nada por exclusão lógica — não existe
 * coluna EXCLUIDO nem DELETADO, e o que tem CANCELADO é venda, não cadastro).
 *
 * <h3>1. O saldo de estoque está na PRODUTOS_LOJAS, não na PRODUTOS</h3>
 * As duas tabelas têm {@code QTD_ATUAL} e <b>divergem em 907 produtos</b>. Quem desempata é
 * o razão {@code ENTRADA_SAIDA}: comparando o SALDO da última linha de cada produto,
 * <b>PRODUTOS_LOJAS confirma em 3.527 produtos e PRODUTOS em apenas 603</b> (528 desses são
 * empate, em que as duas colunas são iguais). Exemplo medido — produto 219: razão −23,
 * {@code PRODUTOS} −22, {@code PRODUTOS_LOJAS} −23.
 *
 * <p>Some-se a isso que {@code PRODUTOS.QTD_ATUAL} é <b>NULL em 2.494</b> dos 5.777,
 * enquanto a PRODUTOS_LOJAS cobre os 5.777. Usar a coluna da PRODUTOS zeraria o estoque de
 * 43% da loja em silêncio.
 *
 * <p>(169 produtos não batem com nenhuma das duas, e 2.006 não têm linha no razão. Fica como
 * está: o razão é histórico, não é o saldo oficial do sistema.)
 *
 * <h3>2. A ST vem da origem; o código gravado vem do regime do portal</h3>
 * Este é o primeiro ponto em que o Facile difere dos últimos sistemas: a origem <b>tem</b>
 * CSOSN de verdade — MEDIDO, {@code 102} em 5.343 produtos e {@code 500} em 434. O 500 é
 * substituição tributária, e ST não é detalhe: produto com ICMS já retido não pode ser
 * tributado de novo no caixa.
 *
 * <p>Então a origem responde <b>uma</b> pergunta — "tem ST?" — e o regime escolhido no
 * portal decide o código (CONTRATO §5): SIMPLES usa a tabela 'B' (CSOSN 500 / 102) e NORMAL
 * usa a 'A' (CST 60 / 00). O CFOP acompanha: id 355 com ST, 289 sem.
 *
 * <p><b>A coluna {@code PRODUTOS.CST} é ignorada de propósito.</b> Parece a fonte óbvia e
 * não é: MEDIDO, ela traz {@code '00'} em 2.470 produtos e vazio em 3.307, e <b>briga com o
 * CSOSN em 220 deles</b> (CST '00' convivendo com CSOSN 500, que é ST). A empresa é Simples
 * Nacional desde sempre ({@code EMPRESA.REGIME = 1}), então só o CSOSN foi mantido; o CST
 * ficou para trás. Quem usar o CST perde a ST de 214 produtos e inventa tributação em outros.
 *
 * <h3>3. `SEM GTIN` é texto no campo do código de barras</h3>
 * MEDIDO: {@code COD_BARRAS} traz a string {@code 'SEM GTIN'} em <b>163</b> linhas. Sem
 * filtro, isso viraria código de barras literal e o produto nunca bipa. As colunas
 * {@code CBARRA} e {@code GTIN_EMBALAGEM} existem, têm nome de código de barras e estão
 * <b>vazias nas 5.777</b> — não servem de reserva.
 *
 * <h3>O que mais entra, e de onde</h3>
 * <ul>
 *   <li>{@code referencia} ← {@code PRODUTOS.REFERENCIA}: é a <b>referência do fornecedor</b>,
 *       confirmada contra {@code TABREFFORN.COD_REF} e {@code FORN_PROD.REF_FORNECEDOR} em
 *       2.533 de 2.533 produtos que têm linha lá. Não é código de grade (a grade da origem
 *       está vazia).</li>
 *   <li>{@code origem_produto} ← {@code PRODUTOS.ORIGEM_MERC}, que já é o código oficial da
 *       tabela de origem da mercadoria (0 nacional, 1 importação direta, 2 mercado interno,
 *       5 nacional com conteúdo de importação ≤ 40%). MEDIDO: 0 em 2.352, 1 em 24, 2 em 148
 *       e 5 em 3.253 — nenhum NULL.</li>
 *   <li>{@code id_fornecedor} ← {@code FORN_PROD} <b>pelo CNPJ</b>, nunca por
 *       {@code COD_FORNECEDOR}. MEDIDO: 3.486 dos 5.777 produtos acham fornecedor assim; os
 *       outros caem no fornecedor PADRAO do LC. 53 linhas da FORN_PROD citam CNPJ que não
 *       está cadastrado, e 2 produtos têm mais de um fornecedor — nesses vale o vínculo mais
 *       recente (maior {@code COD_FORN_PROD}).</li>
 *   <li>{@code id_categoria} fica no fixo do LC: a origem não tem categoria. MEDIDO,
 *       {@code PRODUTOS.GRUPO} só assume <b>um</b> valor (2, em 3.230 produtos; NULL nos
 *       outros 2.547) e não há tabela de grupo de produto — as candidatas são {@code SECAO}
 *       (1 linha, "GERAL"), {@code SETOR} (1 linha, "GERAL") e {@code CLASSIFICACAO}, que
 *       classifica <i>pessoas</i> (CLIENTE DA LOJA, TRANSPORTADORA, BANCO...). Criar uma
 *       categoria chamada "GERAL" para 3.230 produtos e deixar 2.547 fora não informa nada.</li>
 * </ul>
 */
public class FacileProdutoStep extends StepBase {

    /** id da linha `cfop` do LC usada na venda comum. */
    static final int CFOP_VENDA = 289;
    /** id da linha `cfop` do LC usada quando há substituição tributária. */
    static final int CFOP_ST    = 355;

    /** Linha fixa nº 1 da `fornecedor` do LC — "PADRAO". */
    private static final int FORNECEDOR_PADRAO = 1;
    /** Linhas fixas nº 1 de `categoria`, `fabricante`, `ncm` e `cest` (CONTRATO §2). */
    private static final int CATEGORIA_PADRAO  = 1;
    private static final int FABRICANTE_PADRAO = 1;

    /** `produto.codigo_barras` é varchar(15); abaixo de 8 dígitos não é GTIN. */
    private static final int MIN_BARRAS = 8;
    private static final int MAX_BARRAS = 15;

    /** O que a origem grava quando o produto não tem GTIN. Ver javadoc da classe. */
    private static final String SENTINELA_SEM_GTIN = "SEM GTIN";

    @Override public String getNome() { return "ProdutoStep"; }

    /**
     * O CSOSN da origem responde só "tem ST?". MEDIDO: 500 em 434 produtos, 102 em 5.343.
     * Qualquer outro valor (ou vazio) é tratado como sem ST.
     */
    static boolean temSubstituicao(String csosnOrigem) {
        String c = FacileUtil.digitos(csosnOrigem);
        return "500".equals(c) || "60".equals(c);
    }

    /**
     * Código a gravar, pelo regime do portal (CONTRATO §5). Nunca por heurística em cima do
     * nome, do NCM ou da coluna CST da origem — ver o javadoc da classe.
     */
    static String cstDoRegime(boolean simples, boolean comST) {
        if (comST) return simples ? "500" : "60";
        return simples ? "102" : "00";
    }

    /** id do CFOP que acompanha o CST (CONTRATO §5). */
    static int cfopDoCst(boolean comST) { return comST ? CFOP_ST : CFOP_VENDA; }

    /**
     * Código de barras da origem. Devolve "" para o sentinela {@code 'SEM GTIN'} e para
     * qualquer coisa que não tenha tamanho de GTIN.
     */
    static String barrasDe(String codBarras) {
        String bruto = FacileUtil.s(codBarras);
        if (SENTINELA_SEM_GTIN.equalsIgnoreCase(bruto)) return "";
        String n = FacileUtil.digitos(bruto);
        if (n.length() < MIN_BARRAS || n.length() > MAX_BARRAS) return "";
        return n;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
            "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaUni  = FacileUtil.mapa(ctx, FacileUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm  = FacileUtil.mapa(ctx, FacileNcmStep.CHAVE_MAPA);
        Map<String, Integer> mapaCest = FacileUtil.mapa(ctx, FacileCestStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = FacileUtil.mapa(ctx, FacileFornecedorStep.CHAVE_MAPA_CNPJ);
        Map<String, Integer> mapaCst  = FacileUtil.mapa(ctx,
            simples ? FacileCstCfopStep.CHAVE_CST_B : FacileCstCfopStep.CHAVE_CST_A);

        LOG.info("[FacileProdutoStep] regime do portal="
            + (simples ? "SIMPLES (tabela B)" : "NORMAL (tabela A)")
            + " | com ST -> " + cstDoRegime(simples, true) + " CFOP " + CFOP_ST
            + " | sem ST -> " + cstDoRegime(simples, false) + " CFOP " + CFOP_VENDA);

        Map<Integer, Double> estoque = carregarEstoque(fb);
        Map<Integer, String> cnpjDoProduto = carregarFornecedorPorProduto(fb);

        int ins = 0, ign = 0, err = 0;
        int comST = 0, comBarras = 0, comNcm = 0, comCest = 0, comForn = 0, semUnidade = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_INTERNO, DESCRICAO_COMPLETA, COD_BARRAS, UNIDADE, NCM, CEST, "
                + "CSOSN, ORIGEM_MERC, REFERENCIA, PRECO_CUSTO, PRECO_VENDA, PRECO_PROMO, "
                + "QTD_MINIMA, QTD_MAXIMA "
                + "FROM PRODUTOS ORDER BY COD_INTERNO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "codigo, codigo_barras, referencia, nome, descricao, ativo, "
                + "origem_produto, pode_balanca, pode_fracionado, "
                + "preco_compra, preco_custo, custo_medio, preco_venda, preco_promocao, "
                + "estoque, estoque_minimo, estoque_max, "
                + "datahora_cadastro, observacoes, "
                + "id_unidade, id_categoria, id_fabricante, id_fornecedor, "
                + "id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?,'1', ?,'N','N', ?,?,?,?,?, ?,?,?, "
                + "CURRENT_TIMESTAMP, ?, ?," + CATEGORIA_PADRAO + "," + FABRICANTE_PADRAO
                + ",?, ?,?,?,?," + ID_EMPRESA + ")");

            while (rs.next()) {
                Integer codigo = toIntOrNull(FacileUtil.txt(rs, "COD_INTERNO"));
                String  nome   = FacileUtil.txt(rs, "DESCRICAO_COMPLETA");
                if (codigo == null || nome.isEmpty()) { ign++; continue; }

                String csosnOrigem = FacileUtil.txt(rs, "CSOSN");
                boolean st_ = temSubstituicao(csosnOrigem);
                if (st_) comST++;
                String  cst   = cstDoRegime(simples, st_);
                Integer idCst = mapaCst.get(cst);

                String barras = barrasDe(FacileUtil.txt(rs, "COD_BARRAS"));
                if (!barras.isEmpty()) comBarras++;

                String uniCrua = FacileUtil.chaveNome(FacileUtil.txt(rs, "UNIDADE"));
                Integer idUni  = mapaUni.get(uniCrua);
                if (idUni == null) semUnidade++;

                Integer idNcm = mapaNcm.get(FacileNcmStep.limpar(FacileUtil.txt(rs, "NCM")));
                if (idNcm != null) comNcm++;

                Integer idCest = mapaCest.get(FacileCestStep.limpar(FacileUtil.txt(rs, "CEST")));
                if (idCest != null) comCest++;

                String  cnpj   = cnpjDoProduto.get(codigo);
                Integer idForn = cnpj == null ? null : mapaForn.get(cnpj);
                if (idForn != null) comForn++; else idForn = Integer.valueOf(FORNECEDOR_PADRAO);

                double custo  = FacileUtil.clamp(numBR(rs, "PRECO_CUSTO"));
                double venda  = FacileUtil.clamp(numBR(rs, "PRECO_VENDA"));
                double promo  = FacileUtil.clamp(numBR(rs, "PRECO_PROMO"));
                double qtdMin = numBR(rs, "QTD_MINIMA");
                double qtdMax = numBR(rs, "QTD_MAXIMA");
                Double saldo  = estoque.get(codigo);

                try {
                    int i = 1;
                    pst.setString(i++, fit(String.valueOf(codigo), 50));  // produto.codigo e varchar(50)
                    pst.setString(i++, barras);
                    pst.setString(i++, fit(FacileUtil.txt(rs, "REFERENCIA"), 50));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(origemDe(FacileUtil.txt(rs, "ORIGEM_MERC")), 1));
                    pst.setDouble(i++, custo);          // preco_compra
                    pst.setDouble(i++, custo);          // preco_custo
                    pst.setDouble(i++, custo);          // custo_medio
                    pst.setDouble(i++, venda);
                    pst.setDouble(i++, promo);
                    pst.setDouble(i++, saldo == null ? 0.0 : saldo.doubleValue());
                    pst.setDouble(i++, qtdMin);
                    pst.setDouble(i++, qtdMax);
                    pst.setString(i++, montarObs(codigo, csosnOrigem, cnpj));
                    if (idUni == null) pst.setNull(i++, Types.INTEGER); else pst.setInt(i++, idUni.intValue());
                    pst.setInt(i++, idForn.intValue());
                    if (idNcm  == null) pst.setNull(i++, Types.INTEGER); else pst.setInt(i++, idNcm.intValue());
                    if (idCest == null) pst.setNull(i++, Types.INTEGER); else pst.setInt(i++, idCest.intValue());
                    if (idCst  == null) pst.setNull(i++, Types.INTEGER); else pst.setInt(i++, idCst.intValue());
                    pst.setInt(i++, cfopDoCst(st_));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FacileProdutoStep] produto " + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[FacileProdutoStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err
            + " | com ST=" + comST + " com barras=" + comBarras + " com NCM=" + comNcm
            + " com CEST=" + comCest + " com fornecedor proprio=" + comForn
            + " (os outros " + (ins - comForn) + " no fornecedor PADRAO)"
            + " sem unidade=" + semUnidade);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Saldo por produto a partir da {@code PRODUTOS_LOJAS} — ver a seção 1 do javadoc da
     * classe para a evidência de que é esta, e não a {@code PRODUTOS}, que o razão confirma.
     * MEDIDO: 1 loja só ({@code LOJA = 1} nas 5.777 linhas).
     */
    private Map<Integer, Double> carregarEstoque(Connection fb) {
        Map<Integer, Double> mapa = new HashMap<Integer, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT COD_INTERNO, QTD_ATUAL FROM PRODUTOS_LOJAS");
            while (rs.next()) {
                Integer cod = toIntOrNull(FacileUtil.txt(rs, "COD_INTERNO"));
                if (cod == null) continue;
                mapa.put(cod, Double.valueOf(numBR(rs, "QTD_ATUAL")));
            }
        } catch (SQLException e) {
            LOG.warning("[FacileProdutoStep] PRODUTOS_LOJAS nao lida (" + e.getMessage()
                + ") — todo produto entraria com estoque zero.");
        } finally { close(rs); close(st); }
        LOG.info("[FacileProdutoStep] saldos lidos da PRODUTOS_LOJAS: " + mapa.size());
        return mapa;
    }

    /**
     * Produto → CNPJ do fornecedor, pela {@code FORN_PROD}. Liga pelo <b>CNPJ</b>: o
     * {@code COD_FORNECEDOR} dessa tabela é a chave fraca (na irmã {@code ESTOQUES} ele é 0
     * nas 3.261 linhas). Quando o produto tem mais de um vínculo — MEDIDO: 2 produtos —
     * vence o de maior {@code COD_FORN_PROD}, que é o mais recente.
     */
    private Map<Integer, String> carregarFornecedorPorProduto(Connection fb) {
        Map<Integer, String> mapa = new HashMap<Integer, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_INTERNO, CNPJ FROM FORN_PROD ORDER BY COD_FORN_PROD");
            while (rs.next()) {
                Integer cod = toIntOrNull(FacileUtil.txt(rs, "COD_INTERNO"));
                String cnpj = FacileUtil.digitos(FacileUtil.txt(rs, "CNPJ"));
                if (cod == null || cnpj.isEmpty()) continue;
                mapa.put(cod, cnpj);   // ordenado crescente: o último a escrever é o mais recente
            }
        } catch (SQLException e) {
            LOG.warning("[FacileProdutoStep] FORN_PROD nao lida (" + e.getMessage()
                + ") — todo produto cairia no fornecedor PADRAO.");
        } finally { close(rs); close(st); }
        LOG.info("[FacileProdutoStep] vinculos produto-fornecedor lidos da FORN_PROD: " + mapa.size());
        return mapa;
    }

    /**
     * {@code produto.origem_produto} é varchar(1) e a origem já traz o código oficial
     * (0,1,2,3,4,5,6,7). Fora desse conjunto vira '0' (nacional), que é o que o LC assume.
     */
    static String origemDe(String origemMerc) {
        String c = FacileUtil.digitos(origemMerc);
        if (c.length() == 1 && c.charAt(0) >= '0' && c.charAt(0) <= '7') return c;
        return "0";
    }

    /** O que o LC não tem campo para guardar. */
    private static String montarObs(Integer codigo, String csosnOrigem, String cnpjForn) {
        StringBuilder sb = new StringBuilder();
        sb.append("FACILE produto ").append(codigo);
        if (!FacileUtil.s(csosnOrigem).isEmpty())
            sb.append(" | CSOSN na origem: ").append(FacileUtil.s(csosnOrigem));
        if (cnpjForn != null && !cnpjForn.isEmpty())
            sb.append(" | CNPJ fornecedor: ").append(cnpjForn);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
            "rollback FacileProdutoStep");
    }
}
