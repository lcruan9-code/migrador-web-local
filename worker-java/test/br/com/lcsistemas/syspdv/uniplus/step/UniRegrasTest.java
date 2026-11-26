package br.com.lcsistemas.syspdv.uniplus.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do UNIPLUS que não dependem de banco.
 *
 * <p>Números da base do cliente medida em 26/11/2026 (Quissamã/RJ): 3.376 produtos, 5 entidades,
 * 16 hierarquias, 2.908 saldos de estoque, 9.963 títulos no financeiro.
 */
class UniRegrasTest {

    /* ── Tributação: o script sobrescrevia um regime com o outro ───────────── */

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 17); m.put("300", 21); m.put("500", 19); m.put("900", 23);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("10", 2); m.put("20", 4); m.put("41", 6); m.put("60", 8);
        return m;
    }

    /**
     * O defeito que este teste impede: o script roda o SIMPLES e <b>logo depois</b> o NORMAL por
     * cima, deixando o segundo sobrescrever o primeiro (contrato §5, defeito do LC WEB).
     * Cada regime tem de ler a SUA coluna e a SUA tabela.
     */
    @Test
    void cada_regime_le_a_sua_coluna_e_a_sua_tabela() {
        // SIMPLES: tributacaosn ('102' em 3.251 produtos, '500' em 124) na tabela 'B'
        assertArrayEquals(new int[]{15, 289}, UniProdutoStep.resolver("102", cstB(), true));
        assertArrayEquals(new int[]{19, 355}, UniProdutoStep.resolver("500", cstB(), true));
        // NORMAL: situacaotributaria ('00' nos 3.376) na tabela 'A'
        assertArrayEquals(new int[]{1, 289}, UniProdutoStep.resolver("00", cstA(), false));
    }

    /** O de-para do NORMAL é o do SCRIPT: 400→41, 500→60, 102→00. */
    @Test
    void o_de_para_do_normal_e_o_do_script() {
        assertEquals("41", UniProdutoStep.cstDoCodigo("400", cstA()));
        assertEquals("60", UniProdutoStep.cstDoCodigo("500", cstA()));
        assertEquals("00", UniProdutoStep.cstDoCodigo("102", cstA()));
        assertEquals("20", UniProdutoStep.cstDoCodigo("20", cstA()));
        // CST de um digito ganha o zero a esquerda
        assertEquals("00", UniProdutoStep.cstDoCodigo("0", cstA()));
        // o que nao existe na tabela do destino cai em 00, nunca em id_cst nulo
        assertEquals("00", UniProdutoStep.cstDoCodigo("77", cstA()));
        assertEquals("00", UniProdutoStep.cstDoCodigo(null, cstA()));
    }

    @Test
    void sem_tributacao_na_origem_cai_no_padrao_do_regime() {
        // tributacaosn e' NULL em 1 produto da base
        assertArrayEquals(new int[]{15, 289}, UniProdutoStep.resolver(null, cstB(), true));
        assertArrayEquals(new int[]{15, 289}, UniProdutoStep.resolver("", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  UniProdutoStep.resolver("", cstA(), false));
    }

    /** CFOP acompanha o CST: 355 na substituição tributária, 289 no resto (contrato §5). */
    @Test
    void o_cfop_acompanha_a_substituicao_tributaria() {
        assertEquals(355, UniProdutoStep.resolver("500", cstB(), true)[1]);
        assertEquals(289, UniProdutoStep.resolver("102", cstB(), true)[1]);
        assertEquals(355, UniProdutoStep.resolver("500", cstA(), false)[1]);   // vira CST 60
        assertEquals(289, UniProdutoStep.resolver("00", cstA(), false)[1]);
    }

    @Test
    void cst_desconhecido_nao_deixa_o_produto_sem_tributacao() {
        // id_cst nulo faria o GrupoTributacaoStep (INNER JOIN em cst) nao gerar grupo nenhum
        assertArrayEquals(new int[]{15, 289}, UniProdutoStep.resolver("777", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  UniProdutoStep.resolver("777", cstA(), false));
    }

    /* ── Código de barras: a regra em três passos do script ────────────────── */

    @Test
    void o_ean_que_so_repete_o_codigo_ou_a_referencia_nao_e_barra() {
        // medido: 4 produtos tem ean igual a referencia, 0 tem ean igual ao codigo
        assertEquals("", UniProdutoStep.resolverBarra("123", "123", "999", null)[0]);
        assertEquals("", UniProdutoStep.resolverBarra("123", "outra", "123", null)[0]);
        // o zero a esquerda nao distingue dois codigos (trim leading 0 do script)
        assertEquals("", UniProdutoStep.resolverBarra("000123", "123", "999", null)[0]);
    }

    @Test
    void a_barra_que_nao_cabe_no_destino_vai_para_a_referencia() {
        // medido: 2 produtos com ean de 15 e 17 caracteres
        String[] r = UniProdutoStep.resolverBarra("79887898136400022", "", "1568", null);
        assertEquals("", r[0], "17 caracteres nao cabem em codigo_barras");
        assertEquals("79887898136400022", r[1], "o codigo original nao pode se perder");
        assertEquals("longa", r[2]);
        // 14 ainda cabe
        assertEquals("12345678901234",
                UniProdutoStep.resolverBarra("12345678901234", "", "1", null)[0]);
    }

    @Test
    void o_produtoean_completa_a_barra_vazia() {
        String[] r = UniProdutoStep.resolverBarra("", "", "77", "7891000284933");
        assertEquals("7891000284933", r[0]);
        assertEquals("extra", r[2]);
        // mas nao sobrescreve a barra que o produto ja' tem
        assertEquals("7891528038001",
                UniProdutoStep.resolverBarra("7891528038001", "", "1", "7891000284933")[0]);
    }

    @Test
    void a_referencia_que_repete_a_barra_ou_o_codigo_sai() {
        // referencia igual ao codigo nao e' referencia
        assertEquals("", UniProdutoStep.resolverBarra("111", "999", "999", null)[1]);
        assertEquals("ABC", UniProdutoStep.resolverBarra("111", "ABC", "999", null)[1]);
    }

    /**
     * Quando o {@code ean} é descartado por repetir a referência, o valor <b>fica na
     * referência</b> — não some dos dois lados. É o que o script faz, e é o certo: o número
     * existe no cadastro do cliente, só não é código de barras.
     */
    @Test
    void o_ean_descartado_por_repetir_a_referencia_sobrevive_nela() {
        String[] r = UniProdutoStep.resolverBarra("111", "111", "999", null);
        assertEquals("", r[0], "nao e' codigo de barras");
        assertEquals("111", r[1], "mas o numero nao pode sumir do cadastro");
    }

    @Test
    void o_zero_a_esquerda_some_so_na_comparacao() {
        assertEquals("123", UniProdutoStep.semZeros("000123"));
        assertEquals("123", UniProdutoStep.semZeros("123"));
        assertEquals("0", UniProdutoStep.semZeros("000"), "nao pode zerar o valor inteiro");
        assertEquals("", UniProdutoStep.semZeros(null));
        // o valor gravado continua com os zeros
        assertEquals("0000000012345",
                UniProdutoStep.resolverBarra("0000000012345", "", "9", null)[0]);
    }

    /* ── NCM e CEST: a correção de zero à esquerda do script ───────────────── */

    @Test
    void o_ncm_de_sete_digitos_recupera_o_zero_a_esquerda() {
        // SCRIPT: set ncm = if(length(ncm)=7, concat('0',ncm), ncm)
        assertEquals("04062000", UniUtil.ncm("4062000"));
        assertEquals("76152000", UniUtil.ncm("76152000"));
        assertEquals("", UniUtil.ncm("00000000"));
        assertEquals("", UniUtil.ncm("123"));
        assertEquals("", UniUtil.ncm(null));
    }

    @Test
    void o_cest_de_seis_digitos_recupera_o_zero_a_esquerda() {
        // SCRIPT: set cest = if(length(cest)=6, concat('0',cest), cest)
        assertEquals("0300100", UniUtil.cest("300100"));
        assertEquals("2800100", UniUtil.cest("2800100"));
        assertEquals("", UniUtil.cest("0000000"));
        assertEquals("", UniUtil.cest(""));   // o CEST desta base inteira
    }

    /* ── Categoria: o descarte NÃO pode ser por LIKE ───────────────────────── */

    /**
     * O defeito que este teste impede: usar {@code LIKE '%GERAL%'} no descarte de categoria
     * genérica. A base tem "ACESSÓRIOS EM GERAL" (185 produtos) e "DOCES EM GERAL" (16) —
     * um LIKE jogaria fora <b>201 produtos</b> de categoria boa.
     */
    @Test
    void categoria_com_a_palavra_geral_no_meio_nao_e_generica() {
        assertFalse(UniUtil.generico("ACESSÓRIOS EM GERAL"));
        assertFalse(UniUtil.generico("DOCES EM GERAL"));
        assertFalse(UniUtil.generico("PERECIVEIS"));
        // o que o SCRIPT descarta, por igualdade
        assertTrue(UniUtil.generico("GERAL"));
        assertTrue(UniUtil.generico("Diversos"));
        assertTrue(UniUtil.generico("padrao"));
        assertTrue(UniUtil.generico(""));
    }

    /* ── Financeiro: a regra que separa dívida de cliente de recebível de cartão ── */

    /**
     * O defeito que este teste impede: migrar os 9.963 títulos de cartão como dívida de cliente.
     *
     * <p>Na base de referência o contas a receber em aberto é R$ 308.570,38 e <b>100% é recebível
     * de cartão</b> — o devedor é a CIELO e a CEF MATRIZ. O que separa é o
     * {@code tipodocumentofinanceiro.acao}, que o <b>próprio banco documenta</b>: 2 = Receber,
     * 3 = Pagar; cartão é 20. O filtro tem de ser por aí, e não por uma lista de nomes de empresa
     * que o próximo cliente não teria.
     */
    @Test
    void so_entra_o_que_o_uniplus_classifica_como_receber() {
        String sql = UniFinanceiroSql.emAberto('R', UniFinanceiroSql.ACAO_RECEBER);
        assertTrue(sql.contains("f.tipo = 'R'"), "tipo R e' receber (comentario do banco): " + sql);
        assertTrue(sql.contains("COALESCE(t.acao, -1) = 2"),
                "acao 2 e' 'Receber'; cartao e' 20 e nao pode entrar: " + sql);
        assertTrue(sql.contains("f.status = 'A'"), "A e' Aberto (comentario do banco): " + sql);
        assertTrue(sql.contains("f.saldo > 0"), "saldo e' o restante para quitacao: " + sql);
    }

    /** O pagar é a MESMA tabela, separado só pelo `tipo` — e pela ação 3. */
    @Test
    void o_pagar_e_a_mesma_tabela_com_tipo_P_e_acao_3() {
        String sql = UniFinanceiroSql.emAberto('P', UniFinanceiroSql.ACAO_PAGAR);
        assertTrue(sql.contains("FROM financeiro f"), "e' a mesma tabela do receber: " + sql);
        assertTrue(sql.contains("f.tipo = 'P'"), "tipo P e' pagar (comentario do banco): " + sql);
        assertTrue(sql.contains("COALESCE(t.acao, -1) = 3"), "acao 3 e' 'Pagar': " + sql);
    }

    /**
     * Juros e multa do UNIPLUS são <b>percentuais</b> (comentário do próprio banco), não valor
     * realizado — não podem virar dinheiro no título migrado.
     */
    @Test
    void o_titulo_nao_puxa_juros_nem_multa_da_origem() {
        String sql = UniFinanceiroSql.emAberto('R', UniFinanceiroSql.ACAO_RECEBER);
        assertFalse(sql.contains("f.juros"), "juros e' percentual, nao valor: " + sql);
        assertFalse(sql.contains("f.multa"), "multa e' percentual, nao valor: " + sql);
        // o saldo tem de vir, e o valor cheio tambem, para marcar o pagamento parcial
        assertTrue(sql.contains("f.saldo"));
        assertTrue(sql.contains("f.valor"));
    }

    /** O título excluído ('E') nunca pode entrar — o status é o que o diz. */
    @Test
    void titulo_quitado_ou_excluido_nao_entra() {
        String sql = UniFinanceiroSql.emAberto('R', UniFinanceiroSql.ACAO_RECEBER);
        assertFalse(sql.contains("status = 'Q'"));
        assertFalse(sql.contains("status = 'E'"));
        assertTrue(sql.contains("f.status = 'A'"));
    }

    /* ── Produto: campos simples ───────────────────────────────────────────── */

    @Test
    void a_origem_do_produto_vira_zero_quando_a_base_nao_informa() {
        assertEquals("0", UniProdutoStep.origem("0"));     // os 3.376 produtos da base
        assertEquals("0", UniProdutoStep.origem(null));
        assertEquals("0", UniProdutoStep.origem(""));
        assertEquals("1", UniProdutoStep.origem("1"));
    }

    @Test
    void o_documento_com_mascara_vira_so_digitos() {
        assertEquals("12345678000199", UniUtil.digitos("12.345.678/0001-99"));
        assertEquals("", UniUtil.digitos(null));
    }

    @Test
    void valor_absurdo_nao_estoura_a_coluna_do_lc() {
        assertEquals(0.0, UniUtil.clamp(Double.NaN));
        assertEquals(0.0, UniUtil.clamp(1e12));
        assertEquals(7.8, UniUtil.clamp(7.8));
        // o estoque desta base e' 100% negativo e tem de passar: quem zera e' o AjusteGeralStep
        assertEquals(-2.0, UniUtil.clamp(-2.0));
    }
}
