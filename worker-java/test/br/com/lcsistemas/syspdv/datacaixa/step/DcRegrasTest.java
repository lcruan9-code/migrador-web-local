package br.com.lcsistemas.syspdv.datacaixa.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regras do DATACAIXA TOP MASTER que não dependem de banco.
 *
 * <p>Os números vêm do banco do cliente (408 itens, 64 clientes, 22 devedores na conta
 * corrente, out/2026) e do relatório "Saldo da Conta Corrente - Clientes".
 */
class DcRegrasTest {

    @Test
    void codigo_de_barras_grande_demais_vira_referencia() {
        // SCRIPT: acima de 14 caracteres aquilo não é EAN.
        assertArrayEquals(new String[]{"", "ABC123456789012345"},
            DcProdutoStep.resolverBarras("ABC123456789012345", "0001", "01"));
        assertArrayEquals(new String[]{"7891234567895", "0001"},
            DcProdutoStep.resolverBarras("7891234567895", "0001", "01"));
    }

    @Test
    void referencia_igual_ao_codigo_nao_e_referencia() {
        // SCRIPT: update itens set referencia_id = '' where referencia_id = codigo.
        assertArrayEquals(new String[]{"", ""}, DcProdutoStep.resolverBarras(null, "01", "01"));
        assertArrayEquals(new String[]{"", "0001"}, DcProdutoStep.resolverBarras(null, "0001", "01"));
    }

    @Test
    void o_cliente_deste_banco_nao_usa_codigo_de_barras() {
        // Os 408 itens têm CODIGO_BARRAS nulo — é loja de confecção. Não é erro de leitura.
        assertArrayEquals(new String[]{"", "0003"}, DcProdutoStep.resolverBarras(null, "0003", "067"));
    }

    @Test
    void ativo_e_tudo_que_nao_for_n() {
        // SCRIPT: if(ativo='N',0,1).
        assertEquals("0", DcUtil.ativo("N"));
        assertEquals("0", DcUtil.ativo("n"));
        assertEquals("1", DcUtil.ativo("S"));
        assertEquals("1", DcUtil.ativo(""));
        assertEquals("1", DcUtil.ativo(null));
    }

    @Test
    void o_nome_usual_e_o_fantasia_caindo_para_a_razao() {
        // SCRIPT: if(nome_fantasia='',nome,if(nome_fantasia is null,nome,nome_fantasia)).
        assertEquals("FANTASIA", DcUtil.nomeUsual("FANTASIA", "RAZAO SOCIAL LTDA"));
        assertEquals("RAZAO SOCIAL LTDA", DcUtil.nomeUsual("", "RAZAO SOCIAL LTDA"));
        assertEquals("RAZAO SOCIAL LTDA", DcUtil.nomeUsual(null, "RAZAO SOCIAL LTDA"));
        assertEquals("RAZAO SOCIAL LTDA", DcUtil.nomeUsual("   ", "RAZAO SOCIAL LTDA"));
    }

    @Test
    void ncm_so_vale_com_oito_digitos_e_cest_com_sete() {
        assertEquals("61099000", DcFiscalStep.normNcm("61099000"));
        assertEquals("", DcFiscalStep.normNcm("00000000"));
        assertEquals("", DcFiscalStep.normNcm("6109900"));
        assertEquals("", DcFiscalStep.normNcm(null));
        assertEquals("2806400", DcFiscalStep.normCest("28.064.00"));
        assertEquals("", DcFiscalStep.normCest("0000000"));
    }

    @Test
    void o_codigo_do_municipio_chega_como_texto() {
        assertEquals(2111201, DcUtil.inteiro("2111201"));
        assertEquals(0, DcUtil.inteiro(""));
        assertEquals(0, DcUtil.inteiro(null));
    }
}
