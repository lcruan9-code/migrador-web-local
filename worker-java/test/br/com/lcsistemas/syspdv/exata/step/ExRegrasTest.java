package br.com.lcsistemas.syspdv.exata.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do EXATA que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, Firebird ODS 12, 44,7 MB): 34 produtos (9 com
 * EAN), 3 grupos, 1.646 pessoas — 1.002 clientes e 647 fornecedores —, 180 títulos a receber em
 * aberto (R$ 418.723,15) e 383 a pagar (R$ 788.352,55).
 */
class ExRegrasTest {

    @Test
    void so_tem_barras_o_que_tem_13_caracteres() {
        // A origem grava o texto "SEM GTIN" no lugar de deixar vazio: 25 dos 34 produtos. Por
        // isso a regra do script e' de tamanho EXATO, nao "tem digitos".
        assertEquals("7891234567895", ExUtil.normBarras("7891234567895"));
        assertEquals("", ExUtil.normBarras("SEM GTIN"));
        assertEquals("", ExUtil.normBarras("789123456789"));
        assertEquals("", ExUtil.normBarras(null));
    }

    @Test
    void o_sem_gtin_nao_vira_referencia() {
        // O script joga o codbarra que nao tem 13 caracteres na referencia; o "SEM GTIN" e' o
        // "sem codigo" do sistema e nao pode virar referencia de produto nenhum.
        assertEquals("", ExUtil.refDasBarras("SEM GTIN"));
        assertEquals("", ExUtil.refDasBarras("7891234567895"));
        assertEquals("ABC-99", ExUtil.refDasBarras("abc-99"));
        assertEquals("", ExUtil.refDasBarras(""));
    }

    @Test
    void o_ncm_zerado_nao_e_ncm_e_o_ponto_sai() {
        // 24 dos 34 produtos gravam '00000000'; os outros vem com ponto.
        assertEquals("", ExUtil.normNcm("00000000"));
        assertEquals("20098990", ExUtil.normNcm("2009.89.90"));
        assertEquals("21069090", ExUtil.normNcm("21069090"));
        assertEquals("", ExUtil.normNcm("2106909"));
    }

    @Test
    void o_flag_que_tira_do_ar_e_o_N() {
        assertTrue(ExUtil.ativo("S"));
        assertTrue(ExUtil.ativo(""));
        assertFalse(ExUtil.ativo("N"));
        assertTrue(ExUtil.sim("S"));
        assertFalse(ExUtil.sim("N"));
        assertFalse(ExUtil.sim(null));
    }

    @Test
    void a_balanca_sai_do_tamanho_do_codigo() {
        // Regra literal do script: where length(codigo) in (4, 6).
        assertTrue(ExProdutoStep.ehDaBalanca("1234"));
        assertTrue(ExProdutoStep.ehDaBalanca("123456"));
        assertFalse(ExProdutoStep.ehDaBalanca("12345"));
        assertFalse(ExProdutoStep.ehDaBalanca("1"));
        assertFalse(ExProdutoStep.ehDaBalanca(null));
    }

    @Test
    void o_depara_de_csosn_do_script() {
        // A tabela do regime, fingida com os CSOSNs que o LC traz na tabela B.
        Map<String, Integer> csts = new HashMap<String, Integer>();
        for (String c : new String[]{ "101", "102", "300", "500", "900" }) {
            csts.put(c, Integer.valueOf(1));
        }
        // Os dois que a base de referencia usa passam inteiros.
        assertEquals("101", ExProdutoStep.csosnDoScript("101", csts, true));
        assertEquals("102", ExProdutoStep.csosnDoScript("102", csts, true));
        // O de-para do if aninhado.
        assertEquals("102", ExProdutoStep.csosnDoScript("0", csts, true));
        assertEquals("102", ExProdutoStep.csosnDoScript("20", csts, true));
        assertEquals("300", ExProdutoStep.csosnDoScript("50", csts, true));
        assertEquals("500", ExProdutoStep.csosnDoScript("60", csts, true));
        assertEquals("900", ExProdutoStep.csosnDoScript("90", csts, true));
        // Codigo que nao existe na tabela do regime cai no 102.
        assertEquals("102", ExProdutoStep.csosnDoScript("777", csts, true));
        assertEquals("102", ExProdutoStep.csosnDoScript("", csts, true));
        // No regime NORMAL o resultado ainda atravessa o de-para CSOSN -> CST.
        assertEquals("00", ExProdutoStep.csosnDoScript("102", csts, false));
        assertEquals("60", ExProdutoStep.csosnDoScript("60", csts, false));
    }

    @Test
    void o_balcao_da_origem_nao_entra() {
        // O LC ja traz o seu consumidor de fabrica; migrar o da origem duplica o cadastro
        // (contrato secao 5). Na base da Fruteira Regis e' a pessoa de codigo 1,
        // "CONSUMIDOR FINAL" — e ela esta marcada como CLI e como FORN.
        assertTrue(ExUtil.ehBalcao("CONSUMIDOR FINAL"));
        assertTrue(ExUtil.ehBalcao("Consumidor"));
        assertTrue(ExUtil.ehBalcao("BALCAO"));
        assertTrue(ExUtil.ehBalcao(" a vista "));
        assertTrue(ExUtil.ehBalcao(""));
        assertTrue(ExUtil.ehBalcao(null));
        assertFalse(ExUtil.ehBalcao("CONSUMIDORA DE ALIMENTOS LTDA"));
        assertFalse(ExUtil.ehBalcao("FRUTEIRA REGIS"));
    }

    @Test
    void a_pessoa_juridica_sai_do_documento_antes_do_tipo() {
        assertTrue(ExPessoaStep.juridica("FISICA", "58977078000140"));
        assertTrue(ExPessoaStep.juridica("JURIDICA", ""));
        assertFalse(ExPessoaStep.juridica("FISICA", "02457657270"));
        assertFalse(ExPessoaStep.juridica("", ""));
    }
}
