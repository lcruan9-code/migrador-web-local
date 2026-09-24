package br.com.lcsistemas.syspdv.navi.step;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Regras do NAVI Vendas / PDV+ que não dependem de banco: código de barras, tributação,
 * parcela do título e o corte de data ISO do SQLite.
 */
class NaviRegrasTest {

    // ── código de barras ─────────────────────────────────────────────────────

    @Test
    void produto_sem_codigo_fica_sem_barras_e_sem_referencia() {
        assertArrayEquals(new String[]{"", ""}, NaviProdutoStep.resolverBarras(null));
        assertArrayEquals(new String[]{"", ""},
            NaviProdutoStep.resolverBarras(Collections.<String>emptyList()));
    }

    @Test
    void codigo_unico_que_e_ean_sobe_para_codigo_de_barras() {
        // É o caso de toda a base de referência: um código por produto.
        assertArrayEquals(new String[]{"7891022242003", ""},
            NaviProdutoStep.resolverBarras(Arrays.asList("7891022242003")));
    }

    @Test
    void codigo_unico_que_nao_e_ean_fica_na_referencia() {
        // Código interno (balança, PLU): o script só promove o que começa com 789.
        assertArrayEquals(new String[]{"", "1024"},
            NaviProdutoStep.resolverBarras(Arrays.asList("1024")));
    }

    @Test
    void segundo_codigo_vira_o_codigo_de_barras_e_o_primeiro_fica_de_referencia() {
        assertArrayEquals(new String[]{"7898604872054", "7891022242003"},
            NaviProdutoStep.resolverBarras(
                Arrays.asList("7891022242003", "7898604872054", "7890000000001")));
    }

    // ── tributação ───────────────────────────────────────────────────────────

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("300", 17); m.put("500", 19); m.put("900", 21);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("40", 5); m.put("41", 6); m.put("60", 8);
        return m;
    }

    @Test
    void simples_sem_cst_na_origem_cai_em_102() {
        // 237 dos 856 produtos da base de referência não têm cst_icms.
        assertArrayEquals(new int[]{15, 289}, NaviProdutoStep.resolverSimples(null, cstB()));
        assertArrayEquals(new int[]{15, 289}, NaviProdutoStep.resolverSimples("", cstB()));
    }

    @Test
    void simples_mantem_o_csosn_da_origem_e_marca_cfop_de_st_no_500() {
        assertArrayEquals(new int[]{15, 289}, NaviProdutoStep.resolverSimples("102", cstB()));
        assertArrayEquals(new int[]{19, 355}, NaviProdutoStep.resolverSimples("500", cstB()));
    }

    @Test
    void simples_aplica_a_cascata_do_script() {
        assertArrayEquals(new int[]{15, 289}, NaviProdutoStep.resolverSimples("0", cstB()));
        assertArrayEquals(new int[]{15, 289}, NaviProdutoStep.resolverSimples("020", cstB()));
        assertArrayEquals(new int[]{17, 289}, NaviProdutoStep.resolverSimples("51", cstB()));
        assertArrayEquals(new int[]{19, 355}, NaviProdutoStep.resolverSimples("60", cstB()));
        assertArrayEquals(new int[]{21, 289}, NaviProdutoStep.resolverSimples("90", cstB()));
    }

    @Test
    void normal_traduz_o_csosn_de_volta_para_cst() {
        assertArrayEquals(new int[]{8, 355}, NaviProdutoStep.resolverNormal("500", cstA()));
        assertArrayEquals(new int[]{5, 289}, NaviProdutoStep.resolverNormal("300", cstA()));
        assertArrayEquals(new int[]{1, 289}, NaviProdutoStep.resolverNormal("102", cstA()));
        assertArrayEquals(new int[]{1, 289}, NaviProdutoStep.resolverNormal(null, cstA()));
    }

    // ── parcela ──────────────────────────────────────────────────────────────

    @Test
    void parcela_sai_do_documento_depois_do_ultimo_hifen() {
        assertEquals("1/1", NaviReceberStep.parcela("001.2751-1/1"));
        assertEquals("2/3", NaviReceberStep.parcela("001.38-2/3"));
    }

    @Test
    void documento_sem_barra_vira_parcela_unica() {
        assertEquals("1/1", NaviReceberStep.parcela("001.2751"));
        assertEquals("1/1", NaviReceberStep.parcela(""));
        assertEquals("1/1", NaviReceberStep.parcela(null));
    }

    // ── data ISO do SQLite ───────────────────────────────────────────────────

    @Test
    void data_iso_do_sqlite_e_cortada_no_T() {
        assertEquals("2025-08-26", NaviUtil.data("2025-08-26T11:57:56.397689"));
        assertEquals("2026-04-08", NaviUtil.data("2026-04-08T00:00:00.000"));
    }

    @Test
    void data_vazia_ou_curta_nao_vira_data() {
        assertNull(NaviUtil.data(""));
        assertNull(NaviUtil.data(null));
        assertNull(NaviUtil.data("2025"));
    }

    // ── lookups ──────────────────────────────────────────────────────────────

    @Test
    void ncm_so_vale_com_oito_digitos_e_cest_com_sete() {
        assertEquals("15129011", NaviNcmStep.norm("15129011"));
        assertEquals("", NaviNcmStep.norm("00000000"));
        assertEquals("", NaviNcmStep.norm("1512"));
        assertEquals("1706900", NaviCestStep.norm("1706900"));
        assertEquals("", NaviCestStep.norm("0000000"));
        assertEquals("", NaviCestStep.norm("17069"));
    }
}
