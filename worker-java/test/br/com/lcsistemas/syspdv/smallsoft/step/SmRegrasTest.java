package br.com.lcsistemas.syspdv.smallsoft.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do SMALLSOFT que não dependem de banco: quem é cliente e quem é fornecedor, as
 * limpezas do cadastro e a tributação.
 */
class SmRegrasTest {

    // ── cliente x fornecedor ─────────────────────────────────────────────────

    @Test
    void o_tamanho_do_documento_decide_quem_e_fornecedor() {
        // A coluna CLIFOR da origem vem nula; o critério é o CGC formatado.
        assertTrue(SmUtil.ehJuridica("26.266.111/0001-38"));    // CNPJ = 18
        assertFalse(SmUtil.ehJuridica("123.456.789-00"));       // CPF = 14
        assertFalse(SmUtil.ehJuridica(""));
        assertFalse(SmUtil.ehJuridica(null));
    }

    // ── limpezas do cadastro ─────────────────────────────────────────────────

    @Test
    void ncm_perde_a_sujeira_toda_do_campo_cf() {
        assertEquals("85365090", SmUtil.ncm("85365090"));
        assertEquals("85365090", SmUtil.ncm("8536.50.90"));
        assertEquals("85365090", SmUtil.ncm(" 8536-50/90 "));
        assertEquals("", SmUtil.ncm("00000000"));
        assertEquals("", SmUtil.ncm("8536"));
        assertEquals("", SmUtil.ncm(null));
    }

    @Test
    void cest_so_vale_com_sete_digitos() {
        assertEquals("1706900", SmUtil.cest("17.069.00"));
        assertEquals("", SmUtil.cest("0000000"));
        assertEquals("", SmUtil.cest(""));
    }

    @Test
    void custo_sentinela_do_delphi_vira_zero() {
        // A origem grava o mínimo do Currency quando o custo nunca foi informado.
        assertEquals(0.0, SmUtil.custo(-922337203685477.5808), 0.001);
        assertEquals(3.97, SmUtil.custo(3.97), 0.001);
    }

    @Test
    void categoria_so_entra_se_comecar_com_letra() {
        // SCRIPT: nome REGEXP '^[A-Za-z]'.
        assertTrue(SmCategoriaStep.comecaComLetra("FERRAGENS"));
        assertFalse(SmCategoriaStep.comecaComLetra("123"));
        assertFalse(SmCategoriaStep.comecaComLetra(""));
        assertFalse(SmCategoriaStep.comecaComLetra(null));
    }

    @Test
    void referencia_com_gtin_nao_e_codigo_de_barras() {
        assertEquals("7898929349019", SmProdutoStep.codigoBarras("7898929349019"));
        assertEquals("", SmProdutoStep.codigoBarras("SEM GTIN"));
        assertEquals("", SmProdutoStep.codigoBarras("gtin nao informado"));
    }

    // ── tributação ───────────────────────────────────────────────────────────

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("101", 14); m.put("102", 15); m.put("203", 16); m.put("300", 17); m.put("500", 19);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("40", 5); m.put("60", 8);
        return m;
    }

    @Test
    void simples_usa_o_csosn_do_produto() {
        assertArrayEquals(new int[]{14, 289}, SmProdutoStep.resolverSimples("101", cstB()));
        assertArrayEquals(new int[]{16, 289}, SmProdutoStep.resolverSimples("203", cstB()));
        assertArrayEquals(new int[]{19, 355}, SmProdutoStep.resolverSimples("500", cstB()));
    }

    @Test
    void simples_sem_csosn_ou_fora_da_tabela_cai_em_102() {
        // 187 dos 1.615 produtos do banco de referência não têm CSOSN.
        assertArrayEquals(new int[]{15, 289}, SmProdutoStep.resolverSimples(null, cstB()));
        assertArrayEquals(new int[]{15, 289}, SmProdutoStep.resolverSimples("", cstB()));
        assertArrayEquals(new int[]{15, 289}, SmProdutoStep.resolverSimples("777", cstB()));
    }

    @Test
    void normal_completa_o_cst_de_um_digito() {
        // A origem grava "0 " (com espaço) — sem o pad o produto ficaria sem CST.
        assertEquals("00", SmUtil.cst2("0 "));
        assertArrayEquals(new int[]{1, 289}, SmProdutoStep.resolverNormal("0 ", cstA()));
        assertArrayEquals(new int[]{5, 289}, SmProdutoStep.resolverNormal("040", cstA()));
        assertArrayEquals(new int[]{8, 355}, SmProdutoStep.resolverNormal("060", cstA()));
        assertArrayEquals(new int[]{1, 289}, SmProdutoStep.resolverNormal(null, cstA()));
    }
}
