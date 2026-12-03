package br.com.lcsistemas.syspdv.ecffs.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras do ECF FS que não podem quebrar em silêncio.
 *
 * <p><b>Tributação.</b> A origem traz <b>CSOSN</b> em {@code situacao_tributaria_icms} porque a
 * loja de referência é SIMPLES. Quem copiar aquele valor direto para o destino acerta no SIMPLES
 * e <b>erra calado no NORMAL</b>: '102' e '500' não existem na tabela 'A' do LC, e o produto sai
 * sem CST — o PDV do cliente não emite. Por isso a chave é o {@code tipo_tributacao}, que não
 * depende de regime. Medido em 03/12/2026 na base do cliente (26.805 produtos): ele bate 1:1 com
 * o CSOSN e com o CFOP da origem — 26.617 NORMAL/102/5102, 185 ST/500/5405, 3 NORMAL/102/5101.
 *
 * <p>O par CST↔CFOP também é regra do CONTRATO §5: 355 quando há ST, 289 no resto. Perder a ST
 * aqui faz o PDV cobrar ICMS já retido.
 */
class EcfFsTributacaoTest {

    // ── SIMPLES → tabela 'B' (CSOSN) ──────────────────────────────────────────

    @Test
    void simples_normal_vira_csosn_102_com_cfop_de_venda() {
        EcfFsProdutoStep.CstCfop r = EcfFsProdutoStep.resolverCstCfop("NORMAL", true);
        assertEquals("102", r.codigo);
        assertEquals(EcfFsProdutoStep.CFOP_VENDA, r.cfop);
    }

    @Test
    void simples_st_vira_csosn_500_com_cfop_de_st() {
        EcfFsProdutoStep.CstCfop r = EcfFsProdutoStep.resolverCstCfop("ST", true);
        assertEquals("500", r.codigo);
        assertEquals(EcfFsProdutoStep.CFOP_ST, r.cfop);
    }

    @Test
    void simples_isencao_vira_csosn_400() {
        EcfFsProdutoStep.CstCfop r = EcfFsProdutoStep.resolverCstCfop("ISENCAO", true);
        assertEquals("400", r.codigo);
        assertEquals(EcfFsProdutoStep.CFOP_VENDA, r.cfop);
    }

    // ── NORMAL → tabela 'A' (CST) ─────────────────────────────────────────────

    @Test
    void normal_nao_recebe_o_csosn_da_origem() {
        // O erro que este teste trava: devolver '102' aqui. '102' é CSOSN e não existe na
        // tabela 'A' — o produto sairia sem id_cst.
        EcfFsProdutoStep.CstCfop r = EcfFsProdutoStep.resolverCstCfop("NORMAL", false);
        assertEquals("00", r.codigo);
        assertEquals(EcfFsProdutoStep.CFOP_VENDA, r.cfop);
    }

    @Test
    void normal_st_vira_cst_60_e_mantem_o_cfop_de_st() {
        EcfFsProdutoStep.CstCfop r = EcfFsProdutoStep.resolverCstCfop("ST", false);
        assertEquals("60", r.codigo);
        assertEquals(EcfFsProdutoStep.CFOP_ST, r.cfop);
    }

    @Test
    void normal_isencao_vira_cst_40() {
        assertEquals("40", EcfFsProdutoStep.resolverCstCfop("ISENCAO", false).codigo);
    }

    // ── Robustez da origem ────────────────────────────────────────────────────

    @Test
    void tipo_desconhecido_ou_nulo_cai_no_tributado_do_regime() {
        assertEquals("102", EcfFsProdutoStep.resolverCstCfop(null, true).codigo);
        assertEquals("00",  EcfFsProdutoStep.resolverCstCfop("", false).codigo);
        assertEquals("102", EcfFsProdutoStep.resolverCstCfop("QUALQUER COISA", true).codigo);
    }

    @Test
    void o_tipo_vem_com_espaco_e_caixa_variada_da_origem() {
        assertEquals("500", EcfFsProdutoStep.resolverCstCfop("  st  ", true).codigo);
        assertEquals("60",  EcfFsProdutoStep.resolverCstCfop(" St ", false).codigo);
    }

    // ── cst_pis / cst_cofins: o prefixo do tributo não cabe no destino ────────

    /**
     * A origem grava {@code PIS_06} e {@code COFINS_06}; o destino tem
     * {@code trib_pissaida varchar(2)}. Sem tirar o prefixo, o {@code fit(.,2)} entregaria
     * "PI"/"CO" — um CST de PIS inválido na NFC-e.
     */
    @Test
    void o_cst_de_pis_e_cofins_perde_o_prefixo_do_tributo() {
        assertEquals("06", EcfFsProdutoStep.sufixoTributo("PIS_06"));
        assertEquals("06", EcfFsProdutoStep.sufixoTributo("COFINS_06"));
        assertEquals("49", EcfFsProdutoStep.sufixoTributo("COFINS_49"));
        assertEquals("",   EcfFsProdutoStep.sufixoTributo(null));
        assertEquals("",   EcfFsProdutoStep.sufixoTributo("   "));
        // Já sem prefixo (outro cliente pode gravar assim): passa inteiro.
        assertEquals("01", EcfFsProdutoStep.sufixoTributo("01"));
    }

    // ── unidade: o campo é digitado à mão no caixa ────────────────────────────

    /**
     * MEDIDO em 03/12/2026: 16 valores distintos em {@code produto.unidade}, dos quais só
     * {@code UN} (26.629) e {@code MT} (1) são sigla. O resto é digitação errada —
     * {@code , . 0 61 40 58 5 39 10 8, + 2 1} — e 157 linhas só com espaço. Cadastrar uma
     * unidade chamada "," suja a tela do LC para sempre.
     */
    @Test
    void so_valor_alfabetico_vira_unidade() {
        assertTrue(EcfFsUnidadeStep.ehSigla("UN"));
        assertTrue(EcfFsUnidadeStep.ehSigla("MT"));
        assertFalse(EcfFsUnidadeStep.ehSigla(""));
        assertFalse(EcfFsUnidadeStep.ehSigla(null));
        assertFalse(EcfFsUnidadeStep.ehSigla(","));
        assertFalse(EcfFsUnidadeStep.ehSigla("."));
        assertFalse(EcfFsUnidadeStep.ehSigla("0"));
        assertFalse(EcfFsUnidadeStep.ehSigla("61"));
        assertFalse(EcfFsUnidadeStep.ehSigla("8,"));
        assertFalse(EcfFsUnidadeStep.ehSigla("+"));
    }

    // ── ncm/cest vêm cheios de espaço quando estão vazios ─────────────────────

    @Test
    void ncm_e_cest_vazios_da_origem_sao_so_espaco() {
        assertEquals("", EcfFsNcmStep.limpar("        "));
        assertEquals("", EcfFsNcmStep.limpar("       "));
        assertEquals("61112000", EcfFsNcmStep.limpar("61112000"));
        assertEquals("61112000", EcfFsNcmStep.limpar("6111.20.00"));
        assertEquals("", EcfFsNcmStep.limpar(null));
    }
}
