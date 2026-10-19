package br.com.lcsistemas.syspdv.atualsistemas.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do ATUAL SISTEMAS / INTEGRA que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, PostgreSQL 13.4): 825 produtos, 729 com código de
 * barras, 126 fornecedores, 76 clientes, 7 títulos a receber e 3.052 parcelas a pagar sem
 * nenhuma baixa gravada.
 */
class AtRegrasTest {

    @Test
    void a_data_sentinela_do_sistema_nao_e_data() {
        // O ATUAL SISTEMAS nao usa NULL em data: usa 0001-01-01. Tratar como data valida
        // faria todo titulo em aberto parecer pago.
        assertTrue(AtUtil.ehSentinela("0001-01-01"));
        assertTrue(AtUtil.ehSentinela("1899-12-31"));
        assertTrue(AtUtil.ehSentinela(null));
        assertTrue(AtUtil.ehSentinela(""));
        assertFalse(AtUtil.ehSentinela("2026-10-19"));
        assertFalse(AtUtil.ehSentinela("1900-01-01"));
    }

    @Test
    void ncm_e_cest_so_valem_com_o_tamanho_certo() {
        assertEquals("21069030", AtUtil.normNcm("21069030"));
        assertEquals("30049073", AtUtil.normNcm("3004.90.73"));
        assertEquals("", AtUtil.normNcm("00000000"));
        assertEquals("", AtUtil.normNcm("2106903"));
        assertEquals("2806200", AtUtil.normCest("2806200"));
        assertEquals("", AtUtil.normCest("0000000"));
        assertEquals("", AtUtil.normCest(null));
    }

    @Test
    void o_grupo_generico_nao_vira_categoria() {
        // Regra literal do script do setor: descricao not like '%diverso%'.
        assertTrue(AtUtil.generico("DIVERSOS"));
        assertTrue(AtUtil.generico("Produtos Diversos"));
        assertTrue(AtUtil.generico(""));
        assertFalse(AtUtil.generico("FRIOS"));
    }

    @Test
    void o_flag_que_tira_do_ar_e_o_N() {
        assertTrue(AtUtil.ativo("S"));
        assertTrue(AtUtil.ativo(""));
        assertTrue(AtUtil.ativo(null));
        assertFalse(AtUtil.ativo("N"));
    }

    @Test
    void o_csosn_vira_cst_quando_o_cliente_e_do_regime_normal() {
        // A tabicm guarda CSOSN (102, 103 e 500 na base de referencia).
        assertEquals("00", AtUtil.cstNormalDoCsosn("102"));
        assertEquals("00", AtUtil.cstNormalDoCsosn("103"));
        assertEquals("60", AtUtil.cstNormalDoCsosn("500"));
        assertEquals("41", AtUtil.cstNormalDoCsosn("400"));
        assertEquals("90", AtUtil.cstNormalDoCsosn("900"));
        assertEquals("00", AtUtil.cstNormalDoCsosn(""));
    }

    @Test
    void o_cst_de_pis_zerado_e_nao_tributado() {
        // A origem grava 0 quando nao ha' tributacao; 0 nao e' o CST 00.
        assertEquals("99", AtProdutoStep.normCstPisCofins("0"));
        assertEquals("99", AtProdutoStep.normCstPisCofins("00"));
        assertEquals("99", AtProdutoStep.normCstPisCofins(""));
        assertEquals("99", AtProdutoStep.normCstPisCofins(null));
        assertEquals("49", AtProdutoStep.normCstPisCofins("49"));
        assertEquals("01", AtProdutoStep.normCstPisCofins("01"));
    }

    @Test
    void a_unidade_vale_pela_sigla_e_so_se_for_palavra_curta() {
        AtUnidadeStep u = new AtUnidadeStep();
        assertEquals("UN", u.normalizar("un"));
        assertEquals("KG", u.normalizar(" Kg. "));
        assertEquals("", u.normalizar(""));
        assertEquals("", u.normalizar("CAIXA COM 12"));
    }

    @Test
    void a_cidade_casa_sem_acento_e_sem_caixa() {
        assertEquals("SAO MATEUS", AtCidades.normalizar("São Mateus"));
        assertEquals("SAO MATEUS", AtCidades.normalizar("SAO  MATEUS"));
        assertEquals("", AtCidades.normalizar(null));
    }
}
