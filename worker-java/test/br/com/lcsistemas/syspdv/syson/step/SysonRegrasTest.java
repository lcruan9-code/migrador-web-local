package br.com.lcsistemas.syspdv.syson.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do SYSON PDV que não dependem de banco: as datas de texto, o código de barras, os
 * nomes genéricos e a tributação por regime.
 */
class SysonRegrasTest {

    // ── datas ────────────────────────────────────────────────────────────────

    @Test
    void data_do_cadastro_vem_no_formato_brasileiro() {
        assertEquals("2024-01-28", SysonUtil.data("28/01/2024"));
        assertEquals("1990-01-01", SysonUtil.data("01/01/1990"));
    }

    @Test
    void data_da_venda_ja_vem_invertida() {
        assertEquals("2024-01-27", SysonUtil.data("2024-01-27"));
    }

    @Test
    void o_que_nao_e_data_nao_vira_data() {
        // O campo é varchar e aceita qualquer coisa — inclusive a data zerada do Delphi.
        assertNull(SysonUtil.data("00/00/0000"));
        assertNull(SysonUtil.data("31/13/2024"));
        assertNull(SysonUtil.data("//"));
        assertNull(SysonUtil.data(""));
        assertNull(SysonUtil.data(null));
    }

    @Test
    void o_vencimento_e_a_venda_mais_o_prazo() {
        assertEquals("2024-04-08", SysonUtil.maisDias("2024-04-04", 4));
        assertEquals("2024-02-29", SysonUtil.maisDias("2024-01-30", 30));   // ano bissexto
        assertEquals("2024-04-04", SysonUtil.maisDias("2024-04-04", 0));    // à vista fica no dia
        assertNull(SysonUtil.maisDias(null, 30));
    }

    // ── cadastro ─────────────────────────────────────────────────────────────

    @Test
    void unidade_longa_demais_nao_e_unidade() {
        // Na base de referência um produto tem o próprio EAN gravado no campo unidade.
        assertEquals("", SysonUtil.unidade("7898623950078"));
        assertEquals("UNID", SysonUtil.unidade("unid"));
        assertEquals("CJ", SysonUtil.unidade(" cj "));
    }

    @Test
    void o_preenchimento_automatico_do_pdv_nao_vira_cadastro() {
        assertTrue(SysonUtil.generico("PADRAO"));
        assertTrue(SysonUtil.generico("PADRÃO"));
        assertTrue(SysonUtil.generico("NÃO INFORMADO "));
        assertTrue(SysonUtil.generico(""));
        assertFalse(SysonUtil.generico("HIGIENE E BELEZA"));
    }

    @Test
    void fora_de_uso_e_o_inativo_da_origem() {
        assertFalse(SysonUtil.ativo("SIM"));
        assertTrue(SysonUtil.ativo("NÃO"));
        assertTrue(SysonUtil.ativo(null));
    }

    @Test
    void codigo_curto_nao_e_codigo_de_barras() {
        assertEquals("7898623950078", SysonProdutoStep.codigoDeBarras("7898623950078"));
        assertEquals("", SysonProdutoStep.codigoDeBarras("12"));          // numeração interna
        assertEquals("", SysonProdutoStep.codigoDeBarras("0"));
        assertEquals("", SysonProdutoStep.codigoDeBarras("00000000"));
        assertEquals("", SysonProdutoStep.codigoDeBarras(""));
    }

    @Test
    void balanca_so_desliga_no_zero() {
        assertEquals("N", SysonProdutoStep.balanca("0"));
        assertEquals("N", SysonProdutoStep.balanca("0.0"));   // o campo chega como decimal
        assertEquals("S", SysonProdutoStep.balanca("1"));
        assertEquals("N", SysonProdutoStep.balanca(null));
    }

    @Test
    void sexo_por_extenso_vira_o_do_lc() {
        assertEquals("Feminino", SysonClienteStep.sexo("FEMININO"));
        assertEquals("Masculino", SysonClienteStep.sexo("MASCULINO"));
        assertNull(SysonClienteStep.sexo("OUTRO"));
        assertNull(SysonClienteStep.sexo(""));
    }

    // ── tributação ───────────────────────────────────────────────────────────

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("300", 17); m.put("500", 19); m.put("900", 20);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("41", 6); m.put("60", 8);
        return m;
    }

    @Test
    void sem_cst_na_origem_o_regime_decide() {
        // O CTS dos 4.973 produtos da base é '0': é o regime do portal que define.
        assertArrayEquals(new int[]{15, 289}, SysonProdutoStep.resolverSimples("0", cstB()));
        assertArrayEquals(new int[]{1, 289}, SysonProdutoStep.resolverNormal("0", cstA()));
        assertArrayEquals(new int[]{15, 289}, SysonProdutoStep.resolverSimples(null, cstB()));
    }

    @Test
    void substituicao_tributaria_troca_o_cfop() {
        assertArrayEquals(new int[]{19, 355}, SysonProdutoStep.resolverSimples("60", cstB()));
        assertArrayEquals(new int[]{8, 355}, SysonProdutoStep.resolverNormal("500", cstA()));
    }

    @Test
    void cst_fora_da_tabela_cai_no_padrao_do_regime() {
        assertArrayEquals(new int[]{15, 289}, SysonProdutoStep.resolverSimples("777", cstB()));
        assertArrayEquals(new int[]{1, 289}, SysonProdutoStep.resolverNormal("777", cstA()));
    }

    /* ── Vazio não é nulo (out/2026) ────────────────────────────────────────── */

    @Test
    void o_filtro_do_fiado_nao_usa_is_null_nas_colunas_que_vem_vazias() {
        // O script do setor escreve "TipoCartao IS NULL" e "vencimento IS NULL". O SYSON grava
        // essas duas ora como NULL, ora como string vazia, conforme a versão que gravou a venda.
        // Num segundo cliente o TipoCartao veio '' em 1.373 das 1.385 linhas do aprazo: o IS NULL
        // puro derrubava 326 dos 331 títulos em aberto (R$ 11.403,84) sem erro nenhum, e a
        // migração voltava "concluída" com 5 títulos.
        String sql = SysonReceberStep.SQL_FIADO_EM_ABERTO;
        assertFalse(sql.contains("a.TipoCartao IS NULL"),
            "TipoCartao vem vazio em cliente real: IS NULL puro perde o fiado todo");
        assertFalse(sql.contains("v.vencimento IS NULL"),
            "vencimento tem a mesma armadilha");
        assertTrue(sql.contains("TRIM(IFNULL(a.TipoCartao,'')) = ''"));
        assertTrue(sql.contains("TRIM(IFNULL(v.vencimento,'')) = ''"));
    }

    @Test
    void o_filtro_continua_pegando_so_fiado_em_aberto() {
        // O resto da regra não mudou: cartão e PIX ficam de fora por TipoPagamento, e venda
        // quitada fica de fora por status e por restante.
        String sql = SysonReceberStep.SQL_FIADO_EM_ABERTO;
        assertTrue(sql.contains("v.FormaPagamento = 'A PRAZO'"));
        assertTrue(sql.contains("v.status IN ('ABERTA','VENCIDA')"));
        assertTrue(sql.contains("a.restante > 0"));
        assertTrue(sql.contains("a.TipoPagamento = 'APRAZO'"));
    }
}
