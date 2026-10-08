package br.com.lcsistemas.syspdv.gestaoloja.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do GESTÃO LOJA / GC Sistemas que não dependem de banco.
 *
 * <p>Os números vêm do banco do cliente (990 produtos, 308 clientes, 111 títulos em aberto,
 * out/2026) e do relatório que o próprio GC exporta.
 */
class GcRegrasTest {

    /* ── Saldo do título ────────────────────────────────────────────────────── */

    @Test
    void o_saldo_do_titulo_e_a_conta_do_relatorio_do_gc() {
        // Primeira linha do relatório do cliente: valor 450, dedução 325, total 125.
        assertEquals(125.00, GcUtil.saldo(450, 0, 0, 325, 0), 0.001);
        // Título sem baixa nenhuma: o saldo é o valor de face.
        assertEquals(5.00, GcUtil.saldo(5, 0, 0, 0, 0), 0.001);
        // Juros e despesas somam; dedução e desconto abatem.
        assertEquals(110.00, GcUtil.saldo(100, 15, 5, 7, 3), 0.001);
    }

    @Test
    void ignorar_a_deducao_cobraria_do_cliente_o_que_ele_ja_pagou() {
        // São 7 títulos com baixa parcial no banco de referência, R$ 3.668,50 no total:
        // migrar val_car puro levaria o cliente a ser cobrado de novo.
        double valorDeFace = 2968.00, deducao = 2100.00;
        assertEquals(868.00, GcUtil.saldo(valorDeFace, 0, 0, deducao, 0), 0.001);
        assertFalse(Math.abs(valorDeFace - GcUtil.saldo(valorDeFace, 0, 0, deducao, 0)) < 0.001);
    }

    /* ── Tributação ─────────────────────────────────────────────────────────── */

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 17); m.put("300", 21); m.put("500", 19); m.put("900", 23);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("20", 4); m.put("40", 5); m.put("60", 8);
        return m;
    }

    @Test
    void as_duas_regras_fiscais_do_cliente_viram_csosn_no_simples() {
        // regrafiscal 1: CFOP 5102 / CST 00 (610 produtos) — venda tributada.
        assertArrayEquals(new int[]{15, 289}, GcProdutoStep.resolver("0", cstB(), true));
        assertArrayEquals(new int[]{15, 289}, GcProdutoStep.resolver("00", cstB(), true));
        // regrafiscal 2: CFOP 5405 / CST 60 (380 produtos) — ST retida.
        assertArrayEquals(new int[]{19, 355}, GcProdutoStep.resolver("60", cstB(), true));
    }

    @Test
    void normal_usa_a_tabela_a_com_o_proprio_cst_da_regra() {
        assertArrayEquals(new int[]{1, 289}, GcProdutoStep.resolver("00", cstA(), false));
        assertArrayEquals(new int[]{8, 355}, GcProdutoStep.resolver("60", cstA(), false));
        assertArrayEquals(new int[]{4, 289}, GcProdutoStep.resolver("20", cstA(), false));
    }

    @Test
    void produto_sem_regra_fiscal_nao_fica_sem_cst() {
        // id_cst nulo faria o GrupoTributacaoStep (INNER JOIN em cst) não gerar grupo nenhum.
        assertArrayEquals(new int[]{15, 289}, GcProdutoStep.resolver("", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  GcProdutoStep.resolver(null, cstA(), false));
        assertArrayEquals(new int[]{15, 289}, GcProdutoStep.resolver("77", cstB(), true));
    }

    @Test
    void cst_de_pis_cofins_e_ipi_vem_com_dois_digitos() {
        // A regrafiscal guarda como inteiro: 1, 4, 7, 53, 99.
        assertEquals("01", GcProdutoStep.cstDoisDigitos("1", "99"));
        assertEquals("04", GcProdutoStep.cstDoisDigitos("4", "99"));
        assertEquals("99", GcProdutoStep.cstDoisDigitos("99", "99"));
        assertEquals("53", GcProdutoStep.cstDoisDigitos("53", "53"));
        assertEquals("99", GcProdutoStep.cstDoisDigitos(null, "99"));
        assertEquals("53", GcProdutoStep.cstDoisDigitos("", "53"));
    }

    @Test
    void csosn_do_cst_cobre_a_escada_inteira() {
        assertEquals("102", GcProdutoStep.csosnDoCst("00"));
        assertEquals("201", GcProdutoStep.csosnDoCst("10"));
        assertEquals("102", GcProdutoStep.csosnDoCst("20"));
        assertEquals("300", GcProdutoStep.csosnDoCst("40"));
        assertEquals("500", GcProdutoStep.csosnDoCst("60"));
        assertEquals("900", GcProdutoStep.csosnDoCst("90"));
        assertEquals("102", GcProdutoStep.csosnDoCst(null));
    }

    /* ── Lookups ────────────────────────────────────────────────────────────── */

    @Test
    void ncm_so_vale_com_oito_digitos_e_cest_com_sete() {
        assertEquals("22021000", GcFiscalStep.normNcm("22021000"));
        assertEquals("", GcFiscalStep.normNcm("00000000"));
        assertEquals("", GcFiscalStep.normNcm("2202100"));
        assertEquals("", GcFiscalStep.normNcm(null));
        assertEquals("0300700", GcFiscalStep.normCest("03.007.00"));
        assertEquals("", GcFiscalStep.normCest("0000000"));
        assertEquals("", GcFiscalStep.normCest(""));
    }

    @Test
    void os_cadastros_que_o_gc_cria_sozinho_nao_migram() {
        // SECAO PADRAO, GRUPO PADRAO e MARCA PADRAO: o LC já tem a categoria/fabricante 1.
        assertTrue(GcUtil.generico("SECAO PADRAO"));
        assertTrue(GcUtil.generico("GRUPO PADRAO"));
        assertTrue(GcUtil.generico("MARCA PADRAO"));
        assertTrue(GcUtil.generico("Marca Padrão"));
        assertTrue(GcUtil.generico(""));
        assertFalse(GcUtil.generico("REFRIGERANTES"));
        assertFalse(GcUtil.generico("SORVETES"));
    }

    @Test
    void o_ibge_chega_como_texto_na_origem() {
        assertEquals(2104602, GcUtil.inteiro("2104602"));
        assertEquals(0, GcUtil.inteiro(""));
        assertEquals(0, GcUtil.inteiro(null));
        assertEquals(0, GcUtil.inteiro("0"));
    }
}
