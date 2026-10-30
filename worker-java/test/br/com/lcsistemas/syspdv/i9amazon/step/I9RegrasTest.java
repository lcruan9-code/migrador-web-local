package br.com.lcsistemas.syspdv.i9amazon.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras do I9 AMAZON / I9 EMPRESA que não dependem do banco.
 *
 * <p>Escritas <b>antes</b> da base chegar, a partir do script do setor que já rodou 49
 * migrações. São de-paras de texto e de tributação — conhecimento do negócio, não schema.
 * Os steps vêm depois da medição (ver {@code docs/estado/i9amazon.md}).
 *
 * <p>Os tamanhos do destino confirmam que estes textos são os canônicos do LC:
 * {@code portaria_med} é {@code varchar(15)}, {@code med_classeterapeutica} é
 * {@code varchar(18)} e {@code med_unidademedida} é {@code varchar(7)} — em que "FRASCOS"
 * cabe exato.
 */
class I9RegrasTest {

    @Test
    void a_receita_do_medicamento_vira_a_cor_que_o_lc_usa() {
        assertEquals("R. AMARELA: A1", I9Util.portariaMed("A-1"));
        assertEquals("R. AMARELA: A2", I9Util.portariaMed("A-2"));
        assertEquals("R. AZUL: B1",    I9Util.portariaMed("B-1"));
        assertEquals("R. AZUL: B2",    I9Util.portariaMed("B-2"));
        assertEquals("R. BRANCA: C1",  I9Util.portariaMed("C-1"));
        assertEquals("R. BRANCA: C5",  I9Util.portariaMed("C-5"));
        // Nenhum passa de 15 caracteres, que e' o tamanho de portaria_med.
        assertTrue(I9Util.portariaMed("A-1").length() <= 15);
        assertTrue(I9Util.portariaMed("R. BRANCA: C5").length() <= 15);
        // O que nao segue o padrao letra-numero passa como esta'.
        assertEquals("", I9Util.portariaMed(""));
        assertEquals("", I9Util.portariaMed(null));
        assertEquals("D-9", I9Util.portariaMed("D-9"));
    }

    @Test
    void a_classe_do_sngpc_vira_o_termo_do_lc() {
        assertEquals("ANTIMICROBIANO",    I9Util.classeTerapeutica("1-Antimicrobiano"));
        assertEquals("CONTROLE ESPECIAL", I9Util.classeTerapeutica("2-Psicotropicos"));
        // CONTROLE ESPECIAL tem 17 e a coluna aceita 18.
        assertTrue(I9Util.classeTerapeutica("2-Psicotropicos").length() <= 18);
        assertEquals("", I9Util.classeTerapeutica(""));
        assertEquals("", I9Util.classeTerapeutica(null));
    }

    @Test
    void so_o_frasco_e_frasco_e_todo_o_resto_e_caixa() {
        // Regra do script: so' '2-frasco' vira FRASCOS; qualquer outra coisa, inclusive
        // vazio, vira CAIXAS.
        assertEquals("FRASCOS", I9Util.unidadeMedidaMed("2-frasco"));
        assertEquals("FRASCOS", I9Util.unidadeMedidaMed("2-Frasco"));
        assertEquals("CAIXAS",  I9Util.unidadeMedidaMed("1-caixa"));
        assertEquals("CAIXAS",  I9Util.unidadeMedidaMed(""));
        assertEquals("CAIXAS",  I9Util.unidadeMedidaMed(null));
        // FRASCOS tem exatamente os 7 caracteres de med_unidademedida.
        assertEquals(7, I9Util.unidadeMedidaMed("2-frasco").length());
    }

    @Test
    void o_uso_prolongado_vira_sim_ou_nao() {
        assertEquals("SIM", I9Util.usoProlongado("Sim"));
        assertEquals("NAO", I9Util.usoProlongado("Nao"));
        assertEquals("NAO", I9Util.usoProlongado("Não"));
        assertEquals("", I9Util.usoProlongado(""));
        assertEquals("", I9Util.usoProlongado(null));
    }

    @Test
    void o_codigo_que_ja_e_da_tabela_do_regime_passa_intacto() {
        // A tabela cad_trib_icms da origem guarda os dois mundos: tem linha de Simples
        // (CSOSN 102, 500, 400) e de Normal (CST 00, 60, 40) lado a lado. Se o codigo ja'
        // e' da tabela do regime, ele vale — converter de novo e' que estraga.
        assertEquals("102", I9Util.codigoTributario("102", true));
        assertEquals("500", I9Util.codigoTributario("500", true));
        assertEquals("400", I9Util.codigoTributario("400", true));
        assertEquals("00",  I9Util.codigoTributario("00",  false));
        assertEquals("60",  I9Util.codigoTributario("60",  false));
        assertEquals("40",  I9Util.codigoTributario("40",  false));
    }

    @Test
    void a_substituicao_tributaria_nao_se_perde_na_conversao() {
        // ESTE e' o teste do defeito: a primeira versao convertia sempre, e o produto que
        // ja' vinha com CSOSN 500 caia no 102 — perdia a ST e o CFOP 355 junto. Na base
        // medida sao 14 produtos assim, e a origem confirma com cfop_saida_interno 5405.
        assertEquals("500", I9Util.codigoTributario("500", true));
        assertEquals(355, I9Util.cfop(I9Util.codigoTributario("500", true)));
        assertEquals("60", I9Util.codigoTributario("500", false));
        assertEquals(355, I9Util.cfop(I9Util.codigoTributario("500", false)));
    }

    @Test
    void o_codigo_da_outra_tabela_e_convertido_para_a_do_regime() {
        // SIMPLES recebendo CST:
        assertEquals("102", I9Util.codigoTributario("0",  true));
        assertEquals("102", I9Util.codigoTributario("10", true));
        assertEquals("102", I9Util.codigoTributario("20", true));
        assertEquals("300", I9Util.codigoTributario("40", true));
        assertEquals("300", I9Util.codigoTributario("51", true));
        assertEquals("500", I9Util.codigoTributario("60", true));
        assertEquals("900", I9Util.codigoTributario("90", true));
        // NORMAL recebendo CSOSN:
        assertEquals("60", I9Util.codigoTributario("500", false));
        assertEquals("40", I9Util.codigoTributario("300", false));
        assertEquals("40", I9Util.codigoTributario("400", false));
        assertEquals("90", I9Util.codigoTributario("900", false));
        assertEquals("00", I9Util.codigoTributario("102", false));
        // O que nao se reconhece cai no padrao de cada regime.
        assertEquals("102", I9Util.codigoTributario("",   true));
        assertEquals("102", I9Util.codigoTributario(null, true));
        assertEquals("102", I9Util.codigoTributario("77", true));
        assertEquals("00",  I9Util.codigoTributario(null, false));
    }

    @Test
    void o_ncm_de_sete_digitos_recupera_o_zero_da_frente() {
        // 12 produtos da base vem com 7 digitos. Com o zero de volta viram NCM reais — e,
        // nao por acaso, de acougue: 01041011 e' ovino e 02099000 e' toucinho.
        assertEquals("01041011", I9Util.ncm("1041011"));
        assertEquals("02099000", I9Util.ncm("2099000"));
        assertEquals("22030000", I9Util.ncm("22030000"));
        assertEquals("", I9Util.ncm("123"));
        assertEquals("", I9Util.ncm(""));
        assertEquals("", I9Util.ncm(null));
    }

    @Test
    void o_cfop_acompanha_a_substituicao_tributaria() {
        assertTrue(I9Util.ehSubstituicao("60"));
        assertTrue(I9Util.ehSubstituicao("500"));
        assertFalse(I9Util.ehSubstituicao("102"));
        assertFalse(I9Util.ehSubstituicao("00"));

        assertEquals(355, I9Util.cfop(I9Util.codigoTributario("60", true)));
        assertEquals(355, I9Util.cfop(I9Util.codigoTributario("60", false)));
        assertEquals(289, I9Util.cfop(I9Util.codigoTributario("0", true)));
        assertEquals(289, I9Util.cfop(I9Util.codigoTributario("40", true)));
    }

    @Test
    void os_cadastros_de_sistema_ficam_de_fora() {
        // O script exclui estes tres nomes de cliente — e o do meio e' o texto "1".
        assertTrue(I9Util.ehClienteDeSistema("DIVERSOS"));
        assertTrue(I9Util.ehClienteDeSistema("1"));
        assertTrue(I9Util.ehClienteDeSistema("CONSUMIDOR FINAL"));
        assertFalse(I9Util.ehClienteDeSistema("DIVERSOES RECREATIVAS LTDA"));
        assertFalse(I9Util.ehClienteDeSistema("MARIA CONSUMIDORA"));

        assertTrue(I9Util.ehCategoriaDeSistema("Geral"));
        assertTrue(I9Util.ehCategoriaDeSistema("padrao"));
        assertTrue(I9Util.ehCategoriaDeSistema("PADRÃO"));
        assertFalse(I9Util.ehCategoriaDeSistema("GERAL DE PECAS"));

        assertTrue(I9Util.ehSubcategoriaDeSistema("9999"));
        assertTrue(I9Util.ehSubcategoriaDeSistema("0"));
        assertFalse(I9Util.ehSubcategoriaDeSistema("ANALGESICOS"));
    }

    @Test
    void o_codigo_de_balanca_completa_com_zero_a_esquerda_no_modo_escolhido() {
        // O cliente a'ougue le' o produto pelo codigo, e a balanca so' acha se o tamanho
        // bater. Quem escolhe o modo e' o operador no portal, porque depende de como a
        // balanca daquele cliente esta' configurada.
        assertEquals("0017",   I9Util.codigoBalanca("17",    I9Util.BALANCA_PROXIMO));
        assertEquals("1234",   I9Util.codigoBalanca("1234",  I9Util.BALANCA_PROXIMO));
        assertEquals("012345", I9Util.codigoBalanca("12345", I9Util.BALANCA_PROXIMO));
        assertEquals("123456", I9Util.codigoBalanca("123456", I9Util.BALANCA_PROXIMO));

        assertEquals("000017", I9Util.codigoBalanca("17",    I9Util.BALANCA_SEIS));
        assertEquals("001234", I9Util.codigoBalanca("1234",  I9Util.BALANCA_SEIS));

        assertEquals("0017",   I9Util.codigoBalanca("17",    I9Util.BALANCA_QUATRO));
        assertEquals("1234",   I9Util.codigoBalanca("1234",  I9Util.BALANCA_QUATRO));
    }

    @Test
    void o_codigo_que_ja_passou_do_tamanho_fica_intacto() {
        // Completar um codigo de 7 digitos daria 8 ou 9, que a balanca tambem nao le; e
        // cortar mudaria o produto. Licao do SYSPDV em 13/10/2026.
        assertEquals("1234567", I9Util.codigoBalanca("1234567", I9Util.BALANCA_PROXIMO));
        assertEquals("1234567", I9Util.codigoBalanca("1234567", I9Util.BALANCA_SEIS));
        assertEquals("12345",   I9Util.codigoBalanca("12345",   I9Util.BALANCA_QUATRO));
        // Codigo com letra nao e' mexido: balanca le' numero.
        assertEquals("AB12", I9Util.codigoBalanca("AB12", I9Util.BALANCA_SEIS));
        // Sem modo escolhido, nada muda — nem todo cliente do I9 tem balanca.
        assertEquals("17", I9Util.codigoBalanca("17", I9Util.BALANCA_NENHUM));
        assertEquals("17", I9Util.codigoBalanca("17", ""));
        assertEquals("17", I9Util.codigoBalanca("17", null));
        assertEquals("", I9Util.codigoBalanca("", I9Util.BALANCA_SEIS));
        assertEquals("", I9Util.codigoBalanca(null, I9Util.BALANCA_SEIS));
    }

    @Test
    void o_ddd_que_falta_vem_do_estado_do_cliente() {
        // O script do setor fixava 91 (Belem), que era do cliente daquela migracao. Aqui o
        // DDD sai do estado que o portal informa. E' a capital de proposito: um estado tem
        // mais de um DDD e a origem nao diz a regiao.
        assertEquals(91, I9Util.dddDaUf("PA"));
        assertEquals(11, I9Util.dddDaUf("SP"));
        assertEquals(61, I9Util.dddDaUf("DF"));
        assertEquals(92, I9Util.dddDaUf("AM"));
        assertEquals(91, I9Util.dddDaUf("pa"));
        // UF que nao diz nada nao completa DDD nenhum.
        assertEquals(0, I9Util.dddDaUf(""));
        assertEquals(0, I9Util.dddDaUf(null));
        assertEquals(0, I9Util.dddDaUf("XX"));
    }

    @Test
    void o_documento_so_entra_com_tamanho_de_cpf_ou_cnpj() {
        assertEquals("12345678901", I9Util.documento("123.456.789-01"));
        assertEquals("12345678000199", I9Util.documento("12.345.678/0001-99"));
        assertEquals("", I9Util.documento("00000000000"));
        assertEquals("", I9Util.documento("123"));
        assertEquals("", I9Util.documento(null));
    }
}
