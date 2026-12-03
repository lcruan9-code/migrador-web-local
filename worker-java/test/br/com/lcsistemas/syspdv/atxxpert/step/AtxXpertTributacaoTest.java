package br.com.lcsistemas.syspdv.atxxpert.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As regras do ATX XPERT que não podem quebrar em silêncio.
 *
 * <p><b>Tributação.</b> A origem só tem <b>CSOSN</b> — não existe coluna de CST de ICMS nem em
 * {@code PRODUTOS} (159 colunas) nem em {@code GRUPOFISCAL}. Quem copiar o CSOSN direto para o
 * destino acerta no SIMPLES e <b>erra calado no NORMAL</b>: '102' e '500' não existem na tabela
 * 'A' do LC, e o produto sai sem CST — o PDV do cliente não emite. É exatamente o defeito da
 * linha 64 do script do setor, que resolve o CST sem filtrar {@code c.tabela} e casa nas duas
 * tabelas ao mesmo tempo.
 *
 * <p>MEDIDO em 03/12/2026 na base CONVENIENCIA POSTO SANTA CECILIA (534 produtos, nenhum nulo):
 * 378 em TIPOTRIBUTACAO 90 / CSOSN 102, 154 em 60 / 500, 1 em 0 / 101 e 1 em 0 / 500.
 *
 * <p>O par CST↔CFOP também é regra do CONTRATO §5: 355 quando há ST, 289 no resto. Perder a ST
 * aqui faz o PDV cobrar ICMS já retido.
 */
class AtxXpertTributacaoTest {

    // ── SIMPLES → tabela 'B' (CSOSN) ──────────────────────────────────────────

    @Test
    void simples_tributado_vira_csosn_102_com_cfop_de_venda() {
        AtxXpertProdutoStep.CstCfop r = AtxXpertProdutoStep.resolverCstCfop(102, 90, true);
        assertEquals("102", r.codigo);
        assertEquals(AtxXpertProdutoStep.CFOP_VENDA, r.cfop);
    }

    @Test
    void simples_st_vira_csosn_500_com_cfop_de_st() {
        AtxXpertProdutoStep.CstCfop r = AtxXpertProdutoStep.resolverCstCfop(500, 60, true);
        assertEquals("500", r.codigo);
        assertEquals(AtxXpertProdutoStep.CFOP_ST, r.cfop);
    }

    @Test
    void simples_com_credito_mantem_o_101() {
        // 1 produto da base: TIPOTRIBUTACAO 0 / CSOSN 101.
        AtxXpertProdutoStep.CstCfop r = AtxXpertProdutoStep.resolverCstCfop(101, 0, true);
        assertEquals("101", r.codigo);
        assertEquals(AtxXpertProdutoStep.CFOP_VENDA, r.cfop);
    }

    // ── NORMAL → tabela 'A' (CST) ─────────────────────────────────────────────

    @Test
    void normal_nao_recebe_o_csosn_da_origem() {
        // O erro que este teste trava: devolver '102' aqui. '102' é CSOSN e não existe na
        // tabela 'A' — o produto sairia sem id_cst.
        AtxXpertProdutoStep.CstCfop r = AtxXpertProdutoStep.resolverCstCfop(102, 90, false);
        assertEquals("00", r.codigo);
        assertEquals(AtxXpertProdutoStep.CFOP_VENDA, r.cfop);
    }

    @Test
    void normal_st_vira_cst_60_e_mantem_o_cfop_de_st() {
        AtxXpertProdutoStep.CstCfop r = AtxXpertProdutoStep.resolverCstCfop(500, 60, false);
        assertEquals("60", r.codigo);
        assertEquals(AtxXpertProdutoStep.CFOP_ST, r.cfop);
    }

    @Test
    void normal_com_csosn_101_vira_cst_00() {
        assertEquals("00", AtxXpertProdutoStep.resolverCstCfop(101, 0, false).codigo);
    }

    // ── A ST também chega pelo TIPOTRIBUTACAO ─────────────────────────────────

    /**
     * Na base de referência o conjunto TIPOTRIBUTACAO 60 é exatamente o do CSOSN 500, mas um dos
     * 155 produtos com CSOSN 500 tem TIPOTRIBUTACAO 0. Os dois caminhos precisam levar à ST:
     * perder a substituição faz o PDV cobrar ICMS que já foi retido na entrada.
     */
    @Test
    void a_st_e_reconhecida_pelos_dois_campos() {
        assertEquals("500", AtxXpertProdutoStep.resolverCstCfop(500, 0, true).codigo);
        assertEquals(AtxXpertProdutoStep.CFOP_ST,
            AtxXpertProdutoStep.resolverCstCfop(500, 0, true).cfop);
        // tipo 60 sem o CSOSN correspondente (outro cliente pode gravar assim)
        assertEquals("60", AtxXpertProdutoStep.resolverCstCfop(0, 60, false).codigo);
        assertEquals(AtxXpertProdutoStep.CFOP_ST,
            AtxXpertProdutoStep.resolverCstCfop(0, 60, false).cfop);
    }

    @Test
    void csosn_desconhecido_cai_no_tributado_do_regime() {
        assertEquals("102", AtxXpertProdutoStep.resolverCstCfop(0, 90, true).codigo);
        assertEquals("00",  AtxXpertProdutoStep.resolverCstCfop(777, 90, false).codigo);
    }

    // ── CST de PIS/COFINS: a origem grava tinyint ─────────────────────────────

    /**
     * MEDIDO: {@code CST_PIS} e {@code CST_COFINS} são {@code tinyint}, 99 em 532 produtos e
     * <b>0 em 2</b>. "00" não é CST de PIS válido na NFC-e; o zero vira 99 (outras operações),
     * que é o que o próprio script do setor faz no bloco de grupo de tributação.
     */
    @Test
    void cst_de_pis_zero_ou_nulo_vira_99() {
        assertEquals("99", AtxXpertProdutoStep.cstPisCofins(99));
        assertEquals("99", AtxXpertProdutoStep.cstPisCofins(0));
        assertEquals("99", AtxXpertProdutoStep.cstPisCofins(null));
        assertEquals("01", AtxXpertProdutoStep.cstPisCofins(1));
        assertEquals("49", AtxXpertProdutoStep.cstPisCofins(49));
    }

    // ── CODIGOPRODUTO não é referência ────────────────────────────────────────

    /**
     * MEDIDO: {@code CODIGOPRODUTO} está vazio em 533 dos 534, e o único preenchido é
     * {@code 7896219519012} — um EAN-13 digitado no campo errado. Pôr isso na referência do LC
     * confunde quem busca por referência no PDV. Mesma pegadinha do ECF FS.
     */
    @Test
    void codigo_de_barras_digitado_no_campo_errado_nao_vira_referencia() {
        assertEquals("", AtxXpertProdutoStep.referenciaDe("7896219519012"));
        assertEquals("", AtxXpertProdutoStep.referenciaDe(""));
        assertEquals("", AtxXpertProdutoStep.referenciaDe(null));
        assertEquals("", AtxXpertProdutoStep.referenciaDe("   "));
        // referência de verdade do cliente passa
        assertEquals("AB-1234", AtxXpertProdutoStep.referenciaDe(" AB-1234 "));
        assertEquals("1234", AtxXpertProdutoStep.referenciaDe("1234"));
    }

    // ── o float da origem tem artefato ────────────────────────────────────────

    /**
     * MEDIDO: {@code PRODUTOSPORLOCALVENDA.VALOR1} é {@code real} (float) e guarda
     * 49,900002 (SELF-SERVICE KG), 39,900002 (200 G DE CARNE DE SOL) e 0,30000001 (CARAMELO).
     * Sem arredondar, o preço do LC sai com o lixo do float.
     */
    @Test
    void o_preco_e_arredondado_para_as_tres_casas_do_destino() {
        assertEquals(49.900, AtxXpertProdutoStep.tresCasas(49.900002), 0.0000001);
        assertEquals(39.900, AtxXpertProdutoStep.tresCasas(39.900002), 0.0000001);
        assertEquals(0.300,  AtxXpertProdutoStep.tresCasas(0.30000001), 0.0000001);
        assertEquals(0.0,    AtxXpertProdutoStep.tresCasas(Double.NaN), 0.0000001);
    }

    // ── unidade: o campo é texto dentro do produto ────────────────────────────

    /**
     * MEDIDO: 4 valores em {@code PRODUTOS.UNIDADE} — {@code UN} (520), {@code UND} (10),
     * {@code KG} (2) e {@code "UN "} com espaço à direita (2). Sem o trim, "UN " vira uma 37ª
     * unidade duplicando a fixa nº 1 do LC e dois produtos apontam para a cópia.
     */
    @Test
    void a_unidade_com_espaco_a_direita_nao_vira_unidade_nova() {
        assertEquals("UN",  AtxXpertUnidadeStep.saneia("UN "));
        assertEquals("UN",  AtxXpertUnidadeStep.saneia(" un "));
        assertEquals("UND", AtxXpertUnidadeStep.saneia("UND"));
        assertEquals("KG",  AtxXpertUnidadeStep.saneia("kg"));
        // sem unidade o produto não vende: cai na padrão do LC
        assertEquals("UN", AtxXpertUnidadeStep.saneia(""));
        assertEquals("UN", AtxXpertUnidadeStep.saneia(null));
        assertEquals("UN", AtxXpertUnidadeStep.saneia("   "));
        assertEquals("UN", AtxXpertUnidadeStep.saneia("123"));
    }

    // ── NCM ───────────────────────────────────────────────────────────────────

    @Test
    void ncm_vazio_da_origem_nao_vira_cadastro() {
        assertEquals("", AtxXpertNcmStep.limpar(""));
        assertEquals("", AtxXpertNcmStep.limpar("   "));
        assertEquals("", AtxXpertNcmStep.limpar(null));
        assertEquals("22021000", AtxXpertNcmStep.limpar("22021000"));
        assertEquals("22021000", AtxXpertNcmStep.limpar("2202.10.00"));
        // 7 dígitos: o zero à esquerda que o SQL Server come num campo numérico
        assertEquals("04069000", AtxXpertNcmStep.limpar("4069000"));
    }
}
