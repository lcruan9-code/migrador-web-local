package br.com.lcsistemas.syspdv.facile.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras do FACILE (CHS Sistemas) que não podem quebrar em silêncio.
 *
 * <p>Base de referência: loja de calçados e confecção de São Gonçalo/RJ, {@code ANAGELA.fdb}
 * (Firebird ODS 12), 5.777 produtos. Todas as medições citadas saíram dela em 07/12/2026 —
 * não houve script do setor nem relatório: o banco é a única fonte.
 */
class FacileRegrasTest {

    // ── Substituição tributária: aqui a origem SABE, e o regime decide o código ──

    /**
     * MEDIDO: {@code PRODUTOS.CSOSN} traz <b>500 em 434 produtos</b> e 102 em 5.343. O 500 é
     * substituição tributária — ICMS já retido na fonte.
     *
     * <p>O erro que este teste trava: tratar todo produto como sem ST (o atalho dos sistemas
     * em que a origem não tem CST). Os 434 sairiam com CSOSN 102 e CFOP 289, e o PDV
     * cobraria de novo um ICMS que o fornecedor já recolheu — é o mesmo defeito que o
     * SIMPLES do SGBR teve com o CST 60.
     */
    @Test
    void produto_com_csosn_500_e_substituicao_tributaria() {
        assertTrue(FacileProdutoStep.temSubstituicao("500"));
        assertTrue(FacileProdutoStep.temSubstituicao("60"));
        assertFalse(FacileProdutoStep.temSubstituicao("102"));
        assertFalse(FacileProdutoStep.temSubstituicao("00"));
        assertFalse(FacileProdutoStep.temSubstituicao(""));
        assertFalse(FacileProdutoStep.temSubstituicao(null));
    }

    /**
     * CONTRATO §5: a origem responde "tem ST?", o regime do portal decide o código.
     * SIMPLES usa a tabela 'B' (CSOSN), NORMAL usa a 'A' (CST).
     */
    @Test
    void simples_usa_csosn_e_normal_usa_cst() {
        assertEquals("102", FacileProdutoStep.cstDoRegime(true,  false));
        assertEquals("500", FacileProdutoStep.cstDoRegime(true,  true));
        assertEquals("00",  FacileProdutoStep.cstDoRegime(false, false));
        assertEquals("60",  FacileProdutoStep.cstDoRegime(false, true));
    }

    /** CONTRATO §5: o CFOP acompanha o CST — id 355 com ST, 289 sem. */
    @Test
    void o_cfop_acompanha_a_substituicao() {
        assertEquals(355, FacileProdutoStep.cfopDoCst(true));
        assertEquals(289, FacileProdutoStep.cfopDoCst(false));
        assertEquals(355, FacileProdutoStep.CFOP_ST);
        assertEquals(289, FacileProdutoStep.CFOP_VENDA);
    }

    // ── 'SEM GTIN' é texto no campo do código de barras ───────────────────────

    /**
     * MEDIDO: {@code COD_BARRAS} = {@code 'SEM GTIN'} em <b>163</b> dos 5.777 produtos.
     *
     * <p>O erro que este teste trava: deixar a string passar. Como o
     * {@code codigo_barras} do LC é texto, o INSERT não reclama — os 163 produtos entram
     * com "SEMGTIN" (ou "") de código de barras e nunca bipam no caixa, sem uma linha de
     * erro no log da migração.
     */
    @Test
    void sem_gtin_nao_e_codigo_de_barras() {
        assertEquals("", FacileProdutoStep.barrasDe("SEM GTIN"));
        assertEquals("", FacileProdutoStep.barrasDe("sem gtin"));
        assertEquals("", FacileProdutoStep.barrasDe("  SEM GTIN  "));
    }

    /** MEDIDO: 5.400 barras de 13 dígitos, 26 de 8 e 3 de 14 — as três medidas passam. */
    @Test
    void gtin_de_tamanho_valido_passa() {
        assertEquals("7893114645235", FacileProdutoStep.barrasDe("7893114645235"));
        assertEquals("7909442102767", FacileProdutoStep.barrasDe("7909442102767"));
        assertEquals("12345678",      FacileProdutoStep.barrasDe("12345678"));
        assertEquals("12345678901234", FacileProdutoStep.barrasDe("12345678901234"));
    }

    @Test
    void codigo_curto_ou_vazio_nao_vira_codigo_de_barras() {
        assertEquals("", FacileProdutoStep.barrasDe("1234"));
        assertEquals("", FacileProdutoStep.barrasDe(""));
        assertEquals("", FacileProdutoStep.barrasDe(null));
        // acima da coluna codigo_barras(15) do LC também não entra
        assertEquals("", FacileProdutoStep.barrasDe("1234567890123456"));
    }

    // ── NCM: aqui NÃO se completa com zero, porque não há truncado ────────────

    /**
     * MEDIDO: os 5.777 produtos têm NCM de 8 dígitos e nenhum com ponto. O único valor que
     * não é NCM é {@code 00000000}, no produto 2147, chamado "TESTE".
     *
     * <p><b>Contraintuitivo de propósito:</b> no PALLAS o NCM curto ganha zero à ESQUERDA e
     * no CONTROLA ESTOQUE os curtos são descartados por estarem truncados à DIREITA. Aqui
     * não existe NCM curto — então qualquer tamanho diferente de 8 é lixo, não código a
     * consertar. Completar {@code 00000000} daria um NCM inexistente numa nota.
     */
    @Test
    void ncm_de_oito_digitos_passa_e_o_resto_nao() {
        assertEquals("64029990", FacileNcmStep.limpar("64029990"));
        assertEquals("61082200", FacileNcmStep.limpar("6108.22.00"));
        assertEquals("", FacileNcmStep.limpar("00000000"));
        assertEquals("", FacileNcmStep.limpar("852910"));
        assertEquals("", FacileNcmStep.limpar(""));
        assertEquals("", FacileNcmStep.limpar(null));
    }

    // ── CEST: '00' é placeholder, não CEST curto ──────────────────────────────

    /**
     * MEDIDO: 269 produtos têm CEST de 7 dígitos (só <b>7 códigos distintos</b>) e
     * <b>9 têm o valor {@code '00'}</b> — 3 LEGGING e 6 SAPATILHA, todos com CSOSN 102, ou
     * seja sem nem ter ST. É campo preenchido com placeholder.
     */
    @Test
    void cest_precisa_de_sete_digitos() {
        assertEquals("2805900", FacileCestStep.limpar("2805900"));
        assertEquals("1900500", FacileCestStep.limpar("1900500"));
        assertEquals("", FacileCestStep.limpar("00"));
        assertEquals("", FacileCestStep.limpar(""));
        assertEquals("", FacileCestStep.limpar(null));
    }

    // ── Origem da mercadoria ──────────────────────────────────────────────────

    /**
     * MEDIDO: {@code PRODUTOS.ORIGEM_MERC} já é o código oficial — 0 em 2.352, 1 em 24,
     * 2 em 148 e 5 em 3.253, nenhum NULL. A coluna {@code PRODUTOS.ORIGEM}, que o nome
     * sugeriria, está NULL nas 5.777.
     */
    @Test
    void origem_da_mercadoria_vem_pronta_da_origem() {
        assertEquals("0", FacileProdutoStep.origemDe("0"));
        assertEquals("1", FacileProdutoStep.origemDe("1"));
        assertEquals("2", FacileProdutoStep.origemDe("2"));
        assertEquals("5", FacileProdutoStep.origemDe("5"));
    }

    /** Fora da tabela oficial (0..7) vale nacional, que é o que o LC assume. */
    @Test
    void origem_invalida_vira_nacional() {
        assertEquals("0", FacileProdutoStep.origemDe("9"));
        assertEquals("0", FacileProdutoStep.origemDe("88"));
        assertEquals("0", FacileProdutoStep.origemDe(""));
        assertEquals("0", FacileProdutoStep.origemDe(null));
    }

    // ── Unidade: a sigla da origem não se "conserta" ──────────────────────────

    /**
     * MEDIDO: PA 2.707 · PE 1.393 · PR 1.190 · UN 349 · PC 137 · vazio 1.
     *
     * <p>Expandir pela tabela {@code UNIDADES} da origem seria o caminho óbvio e está
     * errado: ela repete siglas com expansões que se contradizem (código 49 = {@code PC |
     * PEÇA}, código 76 = {@code PC | PC}). Escolher uma seria inventar dado — lição do
     * SUPERNET.
     */
    @Test
    void a_sigla_da_origem_entra_como_esta() {
        assertEquals("PA", FacileUnidadeStep.saneia("PA"));
        assertEquals("PE", FacileUnidadeStep.saneia("pe"));
        assertEquals("PR", FacileUnidadeStep.saneia(" PR "));
        assertEquals("UN", FacileUnidadeStep.saneia("UN"));
        assertEquals("PC", FacileUnidadeStep.saneia("PC"));
    }

    /** Só a unidade vazia vira UN: produto sem unidade não vende no PDV. */
    @Test
    void so_a_unidade_vazia_vira_un() {
        assertEquals("UN", FacileUnidadeStep.saneia(""));
        assertEquals("UN", FacileUnidadeStep.saneia("   "));
        assertEquals("UN", FacileUnidadeStep.saneia(null));
        // sigla que não cabe na coluna descricao(10) também cai no padrão
        assertEquals("UN", FacileUnidadeStep.saneia("UNIDADEDEMEDIDA"));
    }

    // ── Fornecedor ────────────────────────────────────────────────────────────

    /**
     * MEDIDO: as 345 linhas de {@code FORNECEDOR} têm CNPJ de 14 dígitos e a coluna CPF está
     * vazia nas 345 — tudo cai em 'J'. O caminho de 11 dígitos existe porque a origem
     * permite e o banco de outro cliente pode trazê-lo.
     */
    @Test
    void o_documento_decide_pessoa_fisica_ou_juridica() {
        assertEquals("J", FacileFornecedorStep.tipoPorDocumento("88379771004170"));
        assertEquals("F", FacileFornecedorStep.tipoPorDocumento("12345678901"));
        assertEquals("J", FacileFornecedorStep.tipoPorDocumento(""));
        assertEquals("J", FacileFornecedorStep.tipoPorDocumento(null));
        assertEquals("J", FacileFornecedorStep.tipoPorDocumento("00.954.394/0001-17"));
    }
}
