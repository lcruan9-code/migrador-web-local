package br.com.lcsistemas.syspdv.gigatron.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do GIGATRON que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, Firebird ODS 11, .FDB de 264,2 MB, GIGAERP de
 * uma vidraçaria): 506 tabelas, 3.200 produtos (2.613 ativos) que viram <b>3.910</b>
 * produtos no LC pelos pares (produto, grade) ativos, 84 grupos, 1.006 pessoas (995
 * clientes, 7 fornecedores) e 136 parcelas a receber em aberto somando R$ 131.321,40.
 */
class GigatronRegrasTest {

    @Test
    void o_produto_do_lc_e_o_par_e_a_grade_asterisco_nao_e_grade() {
        // COD_GRADE nao e' unico no banco: 93 valores (PT, BC, PRETO...) aparecem em mais
        // de um produto. Sem o par, duas grades de produtos diferentes colidiriam no mapa
        // de preco e uma sobrescreveria a outra.
        assertEquals(GigatronUtil.par("0000000002133", "PT"),
                     GigatronUtil.par("0000000002133", "PT"));
        assertFalse(GigatronUtil.par("0000000002133", "PT")
             .equals(GigatronUtil.par("0000001082545", "PT")));
        assertFalse(GigatronUtil.par("0000000002133", "PT")
             .equals(GigatronUtil.par("0000000002133", "BC")));

        // O "*" e' o marcador de "produto sem grade" — 2.234 produtos.
        assertFalse(GigatronUtil.temGrade("*"));
        assertFalse(GigatronUtil.temGrade(""));
        assertFalse(GigatronUtil.temGrade(null));
        assertTrue(GigatronUtil.temGrade("PT"));
        assertTrue(GigatronUtil.temGrade("3,5X25"));
    }

    @Test
    void o_nome_leva_a_grade_porque_as_grades_repetem_a_descricao() {
        // DESC_PRODUTO e' um campo por PRODUTO: as 3 grades do 0000000004428 teriam nome
        // identico no LC, e o operador nao saberia qual e' a preta.
        assertEquals("3210 -FECHADURA P/ PORTA DE ABRIR (PRETO)",
                     GigatronUtil.nomeComGrade("3210 -FECHADURA P/ PORTA DE ABRIR", "PRETO"));
        assertEquals("3210 -FECHADURA P/ PORTA DE ABRIR (BRANCO)",
                     GigatronUtil.nomeComGrade("3210 -FECHADURA P/ PORTA DE ABRIR", "BRANCO"));
        // Sem grade, o nome fica como esta' na origem.
        assertEquals("MASSA PLASTICA", GigatronUtil.nomeComGrade("MASSA PLASTICA", "*"));
        assertEquals("MASSA PLASTICA", GigatronUtil.nomeComGrade("MASSA PLASTICA", null));
    }

    @Test
    void o_documento_so_entra_quando_tem_tamanho_de_cpf_ou_cnpj() {
        // CNPJ_CPF e' varchar(14) livre: 404 com 11 digitos, 564 com 14 e 21 com 1, 2, 10
        // ou 13 — esses nao sao documento, sao lixo de digitacao.
        assertEquals("12345678901", GigatronUtil.documento("123.456.789-01"));
        assertEquals("12345678000199", GigatronUtil.documento("12.345.678/0001-99"));
        assertEquals("", GigatronUtil.documento("123456789"));      // 9 digitos
        assertEquals("", GigatronUtil.documento("1234567890123"));  // 13 digitos
        assertEquals("", GigatronUtil.documento("1"));
        assertEquals("", GigatronUtil.documento(""));
        assertEquals("", GigatronUtil.documento(null));
        // O balcao desta base tem CNPJ de 11 zeros: zero nao e' documento.
        assertEquals("", GigatronUtil.documento("00000000000"));
    }

    @Test
    void codigo_de_barras_que_nao_cabe_entra_vazio_em_vez_de_cortado() {
        // A coluna de destino e' varchar(15) e a origem tem 3 codigos de 16 digitos.
        // Cortar faria o produto responder pelo codigo de barras de outro: pior que nenhum.
        assertEquals("", GigatronUtil.codigoBarras("0432502259050000"));
        assertEquals("", GigatronUtil.codigoBarras("0380501806050000"));
        // Os 13 digitos, que sao 3.313 das 3.437 linhas preenchidas, passam inteiros.
        assertEquals("7891234567895", GigatronUtil.codigoBarras("7891234567895"));
        assertEquals("789123456789012", GigatronUtil.codigoBarras("789123456789012")); // 15
        assertEquals("", GigatronUtil.codigoBarras(""));
        assertEquals("", GigatronUtil.codigoBarras(null));
    }

    @Test
    void o_balcao_e_comparado_por_nome_inteiro_para_nao_levar_o_condominio_junto() {
        // O balcao desta base e' o COD_PESSOA 2, "VENDA A CONSUMIDOR". A base tambem tem
        // "CONDOMINIO ALTO DA BOA VISTA", que um contains("A VISTA") derrubaria junto com
        // os titulos dele.
        assertTrue(GigatronUtil.ehBalcao("VENDA A CONSUMIDOR", ""));
        assertTrue(GigatronUtil.ehBalcao("", "CONSUMIDOR FINAL"));
        assertTrue(GigatronUtil.ehBalcao("BALCAO", ""));
        assertTrue(GigatronUtil.ehBalcao("BALCÃO", ""));
        assertFalse(GigatronUtil.ehBalcao("CONDOMINIO ALTO DA BOA VISTA", ""));
        assertFalse(GigatronUtil.ehBalcao("VIDRACARIA CONSUMIDOR LTDA", ""));
        assertFalse(GigatronUtil.ehBalcao("GERALDO DA SILVA", ""));
    }

    @Test
    void a_tributacao_sai_do_regime_e_a_origem_so_diz_se_e_substituicao() {
        // A origem tem CST de verdade, mas so' em CSOSN (IMPOSTOS_VARIACOES: 102, 500 e
        // 101). O contrato manda o regime vir do portal, entao o que se aproveita e' so' o
        // fato de ser ST — e 3.187 dos 3.200 produtos apontam para o imposto 2, que e' 500.
        assertEquals("102", GigatronUtil.codigoTributario(true,  false));
        assertEquals("500", GigatronUtil.codigoTributario(true,  true));
        assertEquals("00",  GigatronUtil.codigoTributario(false, false));
        assertEquals("60",  GigatronUtil.codigoTributario(false, true));

        assertTrue(GigatronUtil.ehSubstituicao("500"));
        assertTrue(GigatronUtil.ehSubstituicao("0500"));
        assertTrue(GigatronUtil.ehSubstituicao("60"));
        assertFalse(GigatronUtil.ehSubstituicao("102"));
        assertFalse(GigatronUtil.ehSubstituicao("101"));
        assertFalse(GigatronUtil.ehSubstituicao(""));
        assertFalse(GigatronUtil.ehSubstituicao(null));
    }

    @Test
    void o_cep_de_7_digitos_recupera_o_zero_da_frente_e_o_resto_cai() {
        // 955 CEPs tem 8 digitos, 4 tem 7 (perderam o zero) e 30 tem 3 ou menos.
        assertEquals("12345678", GigatronClienteStep.cep("12345-678"));
        assertEquals("01234567", GigatronClienteStep.cep("1234567"));
        assertEquals("", GigatronClienteStep.cep("123"));
        assertEquals("", GigatronClienteStep.cep("0"));
        assertEquals("", GigatronClienteStep.cep(""));
        assertEquals("", GigatronClienteStep.cep(null));
    }

    @Test
    void a_parcela_sai_no_formato_do_lc() {
        assertEquals("1/1", GigatronReceberStep.parcela("1", Integer.valueOf(1)));
        assertEquals("2/3", GigatronReceberStep.parcela("2", Integer.valueOf(3)));
        // COD_PARC e' varchar(6): vem com zero a esquerda.
        assertEquals("2/3", GigatronReceberStep.parcela("002", Integer.valueOf(3)));
        // Total menor que a parcela nao faz sentido: vale a propria parcela.
        assertEquals("4/4", GigatronReceberStep.parcela("4", Integer.valueOf(2)));
        assertEquals("1/1", GigatronReceberStep.parcela("", null));
        assertEquals("1/1", GigatronReceberStep.parcela(null, Integer.valueOf(5)));
    }

    @Test
    void o_complemento_nao_se_perde_por_falta_de_coluna_no_destino() {
        // Nem cliente nem fornecedor tem coluna de complemento no LC.
        assertEquals("SALA 2 - EM FRENTE A PRACA",
                     GigatronPessoas.referencia("SALA 2", "EM FRENTE A PRACA"));
        assertEquals("SALA 2", GigatronPessoas.referencia("SALA 2", ""));
        assertEquals("EM FRENTE A PRACA", GigatronPessoas.referencia(null, "EM FRENTE A PRACA"));
        assertEquals("", GigatronPessoas.referencia(null, null));
    }

    @Test
    void o_valor_nao_estoura_o_double_12_4_do_destino() {
        assertEquals(165.0, GigatronUtil.clamp(165.0), 0.0001);
        assertEquals(99999999.9999, GigatronUtil.clamp(1e12), 0.0001);
        assertEquals(-99999999.9999, GigatronUtil.clamp(-1e12), 0.0001);
        assertEquals(0.0, GigatronUtil.clamp(Double.NaN), 0.0001);
    }
}
