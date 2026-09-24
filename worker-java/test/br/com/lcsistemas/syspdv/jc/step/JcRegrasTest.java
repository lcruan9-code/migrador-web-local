package br.com.lcsistemas.syspdv.jc.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regras do JC Sistemas que não dependem de banco: as correções de digitação do cadastro,
 * o código de barras e a tributação a partir do DARF.
 */
class JcRegrasTest {

    // ── unidade ──────────────────────────────────────────────────────────────

    @Test
    void unidade_errada_vira_UN_pela_lista_do_script() {
        // Os valores estão no banco do cliente: número, letra solta, vírgula no lugar do U.
        assertEquals("UN", JcUtil.unidade("1"));
        assertEquals("UN", JcUtil.unidade("UNID"));
        assertEquals("UN", JcUtil.unidade(",UN"));
        assertEquals("UN", JcUtil.unidade("U N"));
        assertEquals("UN", JcUtil.unidade(" UN "));
    }

    @Test
    void unidade_errada_vira_CX_pela_segunda_lista() {
        assertEquals("CX", JcUtil.unidade("VX"));
        assertEquals("CX", JcUtil.unidade("CCX"));
        assertEquals("CX", JcUtil.unidade(" CX "));
    }

    @Test
    void unidade_fora_das_listas_entra_como_veio() {
        assertEquals("KG", JcUtil.unidade("kg"));
        assertEquals("PC", JcUtil.unidade("PC"));
        assertEquals("", JcUtil.unidade(null));
        assertEquals("", JcUtil.unidade("   "));
    }

    // ── NCM e CEST ───────────────────────────────────────────────────────────

    @Test
    void ncm_completa_o_zero_que_falta_a_esquerda() {
        assertEquals("33043000", JcUtil.ncm("33043000"));
        assertEquals("03043000", JcUtil.ncm("3043000"));   // 7 dígitos
        assertEquals("00304300", JcUtil.ncm("304300"));    // 6 dígitos
        assertEquals("33043000", JcUtil.ncm("3304,3000")); // vírgula do script
    }

    @Test
    void ncm_invalido_nao_entra() {
        assertEquals("", JcUtil.ncm("00000000"));
        assertEquals("", JcUtil.ncm("123"));
        assertEquals("", JcUtil.ncm(null));
    }

    @Test
    void cest_completa_o_zero_e_recusa_o_invalido() {
        assertEquals("1706900", JcUtil.cest("1706900"));
        assertEquals("0170690", JcUtil.cest("170690"));
        assertEquals("1706900", JcUtil.cest("17.069,00"));
        assertEquals("0017069", JcUtil.cest("17069"));   // SCRIPT: 5 digitos tambem completam
        assertEquals("", JcUtil.cest("0000000"));
        assertEquals("", JcUtil.cest("170"));
    }

    // ── DARF (o CST da origem, que é float) ──────────────────────────────────

    @Test
    void darf_float_perde_a_parte_decimal() {
        assertEquals("102", JcUtil.darf("102.0"));
        assertEquals("500", JcUtil.darf("500.0"));
        assertEquals("60", JcUtil.darf("60"));
        assertEquals("", JcUtil.darf("0.0"));
        assertEquals("", JcUtil.darf(null));
    }

    // ── código de barras ─────────────────────────────────────────────────────

    @Test
    void codigo_de_barras_normal_fica_no_campo_de_barras() {
        assertArrayEquals(new String[]{"7897314622447", ""},
            JcProdutoStep.resolverBarras("7897314622447", "00001"));
    }

    @Test
    void codigo_com_mais_de_13_digitos_vai_para_referencia() {
        assertArrayEquals(new String[]{"", "78973146224470000"},
            JcProdutoStep.resolverBarras("78973146224470000", "00001"));
    }

    @Test
    void codigo_igual_ao_codigo_do_produto_nao_e_codigo_de_barras() {
        assertArrayEquals(new String[]{"", ""}, JcProdutoStep.resolverBarras("00001", "00001"));
        assertArrayEquals(new String[]{"", ""}, JcProdutoStep.resolverBarras(" 00001 ", "00001"));
    }

    // ── tributação ───────────────────────────────────────────────────────────

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("500", 19); m.put("300", 17);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("60", 8); m.put("40", 5);
        return m;
    }

    @Test
    void simples_sem_darf_cai_em_102() {
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples("", cstB()));
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples(null, cstB()));
    }

    @Test
    void simples_traduz_60_para_500_e_marca_cfop_de_st() {
        assertArrayEquals(new int[]{19, 355}, JcProdutoStep.resolverSimples("60", cstB()));
        assertArrayEquals(new int[]{19, 355}, JcProdutoStep.resolverSimples("500", cstB()));
    }

    @Test
    void simples_com_lixo_no_darf_cai_em_102() {
        // O banco do cliente tem 1023, 5102, 540 e outros valores que não são CSOSN.
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples("1023", cstB()));
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples("5102", cstB()));
    }

    @Test
    void normal_faz_o_caminho_inverso() {
        assertArrayEquals(new int[]{1, 289}, JcProdutoStep.resolverNormal("102", cstA()));
        assertArrayEquals(new int[]{8, 355}, JcProdutoStep.resolverNormal("500", cstA()));
        assertArrayEquals(new int[]{1, 289}, JcProdutoStep.resolverNormal("", cstA()));
        assertArrayEquals(new int[]{5, 289}, JcProdutoStep.resolverNormal("40", cstA()));
    }
}
