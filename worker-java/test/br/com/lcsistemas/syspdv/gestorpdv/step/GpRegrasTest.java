package br.com.lcsistemas.syspdv.gestorpdv.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do Gestor PDV que não dependem de banco: a data em epoch e o código de barras livre.
 */
class GpRegrasTest {

    // ── data ─────────────────────────────────────────────────────────────────

    @Test
    void epoch_em_milissegundos_vira_data() {
        // 1784294312598 é uma venda de 17/07/2026 no banco do cliente.
        assertEquals("2026-07-17", GpUtil.data("1784294312598"));
        assertEquals("2026-06-19", GpUtil.data("1781899642877"));
    }

    @Test
    void numero_pequeno_demais_nao_e_data() {
        // Epoch em SEGUNDOS (ou lixo) cairia em 1970 e datava o cadastro errado.
        assertNull(GpUtil.data("1784294312"));
        assertNull(GpUtil.data("0"));
        assertNull(GpUtil.data(""));
        assertNull(GpUtil.data(null));
        assertNull(GpUtil.data("ontem"));
    }

    // ── código de barras ─────────────────────────────────────────────────────

    @Test
    void codigo_de_barras_de_verdade_passa() {
        assertEquals("7891234567895", GpProdutoStep.barras("7891234567895"));
        assertEquals("12345678", GpProdutoStep.barras("12345678"));
        assertEquals("58980848", GpProdutoStep.barras(" 58980848 "));
    }

    @Test
    void o_que_o_operador_digitou_a_mao_nao_vira_codigo_de_barras() {
        // Tudo isto está no campo barcode do banco do cliente.
        assertEquals("", GpProdutoStep.barras("~"));
        assertEquals("", GpProdutoStep.barras("RF00033782"));
        assertEquals("", GpProdutoStep.barras("httpsÇ;;www.zara.com;br;"));
        assertEquals("", GpProdutoStep.barras(""));
        assertEquals("", GpProdutoStep.barras(null));
    }

    @Test
    void codigo_curto_demais_para_ser_barras_tambem_cai_fora() {
        assertEquals("", GpProdutoStep.barras("123"));
        assertEquals("", GpProdutoStep.barras("123456789012345"));   // 15 dígitos
    }

    // ── categoria genérica ───────────────────────────────────────────────────

    @Test
    void categoria_generica_nao_vira_cadastro() {
        // Os 220 produtos do cliente estão em "Geral".
        assertTrue(GpUtil.GENERICOS.contains("GERAL"));
        assertTrue(GpUtil.GENERICOS.contains("SEM CATEGORIA"));
    }
}
