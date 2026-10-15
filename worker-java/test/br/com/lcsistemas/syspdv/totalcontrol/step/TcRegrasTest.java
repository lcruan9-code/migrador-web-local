package br.com.lcsistemas.syspdv.totalcontrol.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do TOTAL CONTROL que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026): 5.258 produtos, 5.156 com estoque negativo,
 * 168.912 títulos de cartão de balcão e nenhum cliente cadastrado.
 */
class TcRegrasTest {

    @Test
    void o_cst_vem_com_a_descricao_colada_e_so_o_numero_vale() {
        // A coluna PRODUTOS.TRIBUTACAO e' texto livre; o LC precisa so' do codigo.
        assertEquals("41", TcUtil.cstDaTributacao("41 - Não tributada"));
        assertEquals("40", TcUtil.cstDaTributacao("40 - Isenta"));
        assertEquals("51", TcUtil.cstDaTributacao("51 - Deferimento"));
        assertEquals("10", TcUtil.cstDaTributacao(
            "10 - Tributação com cobrança do ICMS por ST (com partilha entre UF)"));
        // Variante longa do mesmo 41 que a base tem em 54 produtos.
        assertEquals("41", TcUtil.cstDaTributacao(
            "41 - Não tributada (ICMSST devido para UF de destino)"));
    }

    @Test
    void tributacao_sem_numero_na_frente_nao_inventa_cst() {
        assertEquals("", TcUtil.cstDaTributacao("Não tributada"));
        assertEquals("", TcUtil.cstDaTributacao(""));
        assertEquals("", TcUtil.cstDaTributacao(null));
    }

    @Test
    void ncm_e_cest_so_valem_com_o_tamanho_certo() {
        assertEquals("38089119", TcUtil.normNcm("38089119"));
        assertEquals("", TcUtil.normNcm("00000000"));
        assertEquals("", TcUtil.normNcm("3808911"));
        // O sistema preenche 0000000 quando o produto nao tem CEST — isso nao e' um CEST.
        assertEquals("", TcUtil.normCest("0000000"));
        assertEquals("2806200", TcUtil.normCest("2806200"));
        assertEquals("", TcUtil.normCest(""));
    }

    @Test
    void o_balcao_nao_e_cliente() {
        // Os 168.912 titulos "em aberto" da base sao todos desse dono.
        assertTrue(TcUtil.ehBalcao("BALCÃO"));
        assertTrue(TcUtil.ehBalcao("BALCAO"));
        assertTrue(TcUtil.ehBalcao("CONSUMIDOR FINAL"));
        assertTrue(TcUtil.ehBalcao(""));
        assertFalse(TcUtil.ehBalcao("JOSE DA SILVA"));
    }

    @Test
    void o_flag_de_inativo_do_sistema_e_zero_para_ativo() {
        assertTrue(TcUtil.ativo("0"));
        assertTrue(TcUtil.ativo(""));
        assertTrue(TcUtil.ativo(null));
        assertFalse(TcUtil.ativo("1"));
        assertFalse(TcUtil.ativo("S"));
    }

    @Test
    void a_parcela_sai_das_duas_colunas_do_sistema() {
        // NUMPARC de TOTPARC: "2" de "3" -> 2/3.
        assertEquals("2/3", TcReceberStep.parcela("2", "3"));
        assertEquals("1/1", TcReceberStep.parcela("01", "01"));
        // Sem o total, nao se inventa parcelamento: repete o proprio numero.
        assertEquals("2/2", TcReceberStep.parcela("2", ""));
        assertEquals("1/1", TcReceberStep.parcela("", ""));
        assertEquals("1/1", TcReceberStep.parcela(null, null));
    }

    @Test
    void a_unidade_casa_com_a_chave_do_cadastro() {
        // O cadastro grava em maiuscula e sem ponto; o produto tem que achar o mesmo id.
        assertEquals("UN", TcProdutoStep.chaveUnidade("un"));
        assertEquals("UN", TcProdutoStep.chaveUnidade(" Un. "));
        assertEquals("KG", TcProdutoStep.chaveUnidade("kg"));
        assertEquals("", TcProdutoStep.chaveUnidade(""));
    }
}
