package br.com.lcsistemas.syspdv.quicksys.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do Quicksys que não dependem de banco: a tributação que vem do grupo tributário, a
 * origem da mercadoria (um double na origem) e a unidade com acento estragado.
 */
class QsRegrasTest {

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("300", 17); m.put("500", 19); m.put("900", 21);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("41", 6); m.put("60", 8); m.put("20", 3);
        return m;
    }

    // ── tributação ───────────────────────────────────────────────────────────

    @Test
    void csosn_00_do_banco_de_referencia_vira_102_no_simples_e_00_no_normal() {
        // safctb.CODCST_SAI é "00" nos dois grupos tributários do cliente.
        assertArrayEquals(new int[]{15, 289}, QsProdutoStep.resolverSimples("00", cstB()));
        assertArrayEquals(new int[]{1, 289},  QsProdutoStep.resolverNormal("00", cstA()));
    }

    @Test
    void simples_aplica_a_escada_do_script() {
        assertArrayEquals(new int[]{15, 289}, QsProdutoStep.resolverSimples("10", cstB()));
        assertArrayEquals(new int[]{15, 289}, QsProdutoStep.resolverSimples("20", cstB()));
        assertArrayEquals(new int[]{17, 289}, QsProdutoStep.resolverSimples("51", cstB()));
        assertArrayEquals(new int[]{19, 355}, QsProdutoStep.resolverSimples("60", cstB()));
        assertArrayEquals(new int[]{21, 289}, QsProdutoStep.resolverSimples("90", cstB()));
    }

    @Test
    void simples_com_csosn_fora_da_tabela_cai_em_102() {
        assertArrayEquals(new int[]{15, 289}, QsProdutoStep.resolverSimples("777", cstB()));
        assertArrayEquals(new int[]{15, 289}, QsProdutoStep.resolverSimples(null, cstB()));
    }

    @Test
    void normal_traduz_400_e_500_e_mantem_o_que_ja_e_cst() {
        assertArrayEquals(new int[]{6, 289}, QsProdutoStep.resolverNormal("400", cstA()));
        assertArrayEquals(new int[]{8, 355}, QsProdutoStep.resolverNormal("500", cstA()));
        assertArrayEquals(new int[]{1, 289}, QsProdutoStep.resolverNormal("102", cstA()));
        assertArrayEquals(new int[]{3, 289}, QsProdutoStep.resolverNormal("20", cstA()));
    }

    // ── origem da mercadoria ─────────────────────────────────────────────────

    @Test
    void origem_da_mercadoria_perde_a_parte_decimal() {
        // ORMERC é double(15,4) na origem: chega "0.0000".
        assertEquals("0", QsProdutoStep.origemMercadoria("0.0000"));
        assertEquals("1", QsProdutoStep.origemMercadoria("1.0000"));
        assertEquals("0", QsProdutoStep.origemMercadoria(null));
        assertEquals("0", QsProdutoStep.origemMercadoria(""));
    }

    // ── unidade ──────────────────────────────────────────────────────────────

    @Test
    void unidade_com_acento_estragado_volta_ao_normal() {
        // SCRIPT: replace(unipro,'PÃ‡','PÇ') — UTF-8 gravado em coluna latin1.
        assertEquals("PÇ", QsUtil.unidade("PÃ‡"));
        assertEquals("KG", QsUtil.unidade("kg"));
        assertEquals("UND", QsUtil.unidade(" und "));
        assertEquals("", QsUtil.unidade(null));
    }

    @Test
    void nomes_genericos_nao_viram_cadastro() {
        assertTrue(QsUtil.GENERICOS.contains("GERAL"));
        assertTrue(QsUtil.GENERICOS.contains("PADRAO"));
        assertTrue(QsUtil.GENERICOS.contains("NAO IDENTIFICADO"));
        assertTrue(QsUtil.GENERICOS.contains(","));
    }

    // ── NCM e CEST ───────────────────────────────────────────────────────────

    @Test
    void ncm_so_vale_com_oito_digitos_e_cest_com_sete() {
        assertEquals("11010010", QsNcmStep.norm("11010010"));
        assertEquals("", QsNcmStep.norm("00000000"));
        assertEquals("", QsNcmStep.norm("1101"));
        assertEquals("1704900", QsCestStep.norm("1704900"));
        assertEquals("", QsCestStep.norm("0000000"));
        assertEquals("", QsCestStep.norm(""));
    }
}
