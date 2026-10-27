package br.com.lcsistemas.syspdv.bst.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do BST SYSTEM que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, Access 97 / Jet 3, 6,8 MB): 1.159 produtos
 * (33 de balança, 1.122 com código de barras aproveitável), 442 com NCM de verdade em 150
 * códigos, 304 com CEST em 69 códigos, 1 grupo ({@code Diversos}), 1 setor ({@code GERAL}),
 * 2 unidades ({@code UN} e {@code KG}, ambas já de fábrica no LC), 1 fornecedor — o genérico
 * "Diversos" —, nenhum cliente e nenhum título em aberto.
 */
class BstRegrasTest {

    @Test
    void o_ncm_e_o_cest_zerados_sao_o_vazio_da_origem() {
        // 717 dos 1.159 produtos gravam oito zeros no NCM e 855 gravam sete no CEST. Isso e'
        // "nao tem", nao um codigo.
        assertEquals("", BstUtil.normNcm("00000000"));
        assertEquals("20052000", BstUtil.normNcm("2005.20.00"));
        assertEquals("20052000", BstUtil.normNcm("20052000"));
        assertEquals("", BstUtil.normNcm("2005200"));
        assertEquals("", BstUtil.normNcm(null));

        assertEquals("", BstUtil.normCest("0000000"));
        assertEquals("1700100", BstUtil.normCest("17.001.00"));
        assertEquals("", BstUtil.normCest("170010"));
    }

    @Test
    void so_vira_codigo_de_barras_o_que_tem_tamanho_de_gtin() {
        // O codun e' codigo interno e GTIN ao mesmo tempo: 13 digitos em 1.088 linhas, 12 em
        // 12 e 8 em 22. Os de 1, 6, 7 e 11 sao numeracao da loja e nao sao codigo de barras.
        assertEquals("7891234567895", BstUtil.normBarras("7891234567895"));
        assertEquals("070330909229", BstUtil.normBarras("070330909229"));
        assertEquals("78912345", BstUtil.normBarras("78912345"));
        assertEquals("", BstUtil.normBarras("2000003"));
        assertEquals("", BstUtil.normBarras("0"));
        assertEquals("", BstUtil.normBarras(null));
    }

    @Test
    void a_balanca_e_o_codun_de_sete_posicoes_e_o_codigo_perde_o_prefixo() {
        // Regra literal do script: where length(codun) = 7 -> codigo = substr(codun, 2).
        assertTrue(BstUtil.ehDaBalanca("2000003"));
        assertFalse(BstUtil.ehDaBalanca("070330909229"));
        assertFalse(BstUtil.ehDaBalanca(""));
        assertFalse(BstUtil.ehDaBalanca(null));
        assertEquals("000003", BstUtil.codigoDaBalanca("2000003"));
        assertEquals(6, BstUtil.codigoDaBalanca("2000003").length());
    }

    @Test
    void o_depara_de_csosn_do_script() {
        Map<String, Integer> csts = new HashMap<String, Integer>();
        String[] doLc = { "101", "102", "300", "400", "500", "900" };
        for (int i = 0; i < doLc.length; i++) csts.put(doLc[i], Integer.valueOf(1));

        // Os dois valores que esta base usa: vazio (687 produtos) e 500 (472).
        assertEquals("102", BstUtil.csosnDoScript("", csts));
        assertEquals("102", BstUtil.csosnDoScript(null, csts));
        assertEquals("500", BstUtil.csosnDoScript("500", csts));
        // O de-para do if aninhado.
        assertEquals("500", BstUtil.csosnDoScript("60", csts));
        assertEquals("400", BstUtil.csosnDoScript("41", csts));
        // Codigo que nao existe na tabela do regime cai no 102.
        assertEquals("102", BstUtil.csosnDoScript("777", csts));
    }

    @Test
    void no_regime_normal_o_csosn_vira_cst() {
        // O script do setor so' escreve o caminho do Simples; o regime do portal e' que manda.
        assertEquals("00", BstUtil.cstNormalDoCsosn("102"));
        assertEquals("60", BstUtil.cstNormalDoCsosn("500"));
        assertEquals("41", BstUtil.cstNormalDoCsosn("400"));
        assertEquals("90", BstUtil.cstNormalDoCsosn("900"));
        assertEquals("00", BstUtil.cstNormalDoCsosn(""));
    }

    @Test
    void a_substituicao_tributaria_e_a_que_leva_cfop_355() {
        assertTrue(BstUtil.ehSubstituicao("500"));   // Simples
        assertTrue(BstUtil.ehSubstituicao("60"));    // Normal
        assertFalse(BstUtil.ehSubstituicao("102"));
        assertFalse(BstUtil.ehSubstituicao("00"));
        assertFalse(BstUtil.ehSubstituicao(null));
    }

    @Test
    void o_pis_e_o_cofins_saem_com_dois_digitos() {
        // A origem grava "4" onde o LC quer "04". Nesta base sao 123 produtos com 04 e
        // 1.036 com 07.
        assertEquals("04", BstUtil.cstPisCofins("4"));
        assertEquals("04", BstUtil.cstPisCofins("04"));
        assertEquals("07", BstUtil.cstPisCofins("07"));
        assertEquals("", BstUtil.cstPisCofins(""));
        assertEquals("", BstUtil.cstPisCofins(null));
    }

    @Test
    void nome_que_nao_tem_letra_nem_digito_nao_e_produto() {
        // Esta base traz um registro cujo nome e' so' ":" — placeholder da origem.
        assertTrue(BstUtil.temNome("ARROZ TIPO 1"));
        assertTrue(BstUtil.temNome("7UP 2L"));
        assertFalse(BstUtil.temNome(":"));
        assertFalse(BstUtil.temNome("  -- "));
        assertFalse(BstUtil.temNome(""));
        assertFalse(BstUtil.temNome(null));
    }

    @Test
    void o_cadastro_generico_fica_de_fora() {
        // O unico fornecedor desta base e' "Diversos": o cabide de produto sem fornecedor.
        String[] genericos = { "DIVERSOS", "GERAL", "PADRAO", "NAO IDENTIFICADO" };
        assertTrue(BstUtil.generico("Diversos", genericos));
        assertTrue(BstUtil.generico("DIVERSOS", genericos));
        assertTrue(BstUtil.generico("Não Identificado", genericos));
        assertTrue(BstUtil.generico("  ", genericos));
        assertFalse(BstUtil.generico("DISTRIBUIDORA NORTE LTDA", genericos));
    }

    @Test
    void o_balcao_da_origem_nao_entra() {
        // O LC ja traz o seu consumidor de fabrica; migrar o da origem duplica o cadastro.
        // A comparacao e' de palavra inteira: com startsWith a "CONSUMIDORA DE ALIMENTOS"
        // virava balcao — ja aconteceu em outro sistema da casa.
        assertTrue(BstUtil.ehBalcao("CONSUMIDOR FINAL"));
        assertTrue(BstUtil.ehBalcao("Consumidor"));
        assertTrue(BstUtil.ehBalcao("BALCAO"));
        assertTrue(BstUtil.ehBalcao(" a vista "));
        assertTrue(BstUtil.ehBalcao(""));
        assertTrue(BstUtil.ehBalcao(null));
        assertFalse(BstUtil.ehBalcao("CONSUMIDORA DE ALIMENTOS LTDA"));
    }
}
