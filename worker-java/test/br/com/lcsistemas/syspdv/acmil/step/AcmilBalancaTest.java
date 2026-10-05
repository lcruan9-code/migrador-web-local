package br.com.lcsistemas.syspdv.acmil.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O código interno que o ACMIL gera no lugar do EAN de fábrica.
 *
 * <p>Formato: {@code prefixo + 0 + código do produto (4) + peso (6) + dígito}. No banco do
 * cliente aparecem os dois prefixos de uso interno — o produto 1228 tem
 * {@code 1012280000005} e {@code 2012280000005}.
 *
 * <p>Esse número só é descartado no produto de <b>balança</b>, onde ele é remontado a cada
 * pesagem; nos demais ele fica, porque é o que a loja imprime na etiqueta.
 */
class AcmilBalancaTest {

    @Test
    void codigo_interno_e_reconhecido_pelos_dois_prefixos() {
        assertTrue(AcmilProdutoStep.ehEanDeBalanca("2012280000005", 1228));
        assertTrue(AcmilProdutoStep.ehEanDeBalanca("1012280000005", 1228));
        assertTrue(AcmilProdutoStep.ehEanDeBalanca("1010020000002", 1002));
    }

    @Test
    void com_o_peso_ja_gravado_continua_sendo_interno() {
        // 2012360040006 = produto 1236 com 4.000 no campo de peso.
        assertTrue(AcmilProdutoStep.ehEanDeBalanca("2012360040006", 1236));
    }

    @Test
    void ean_de_fabrica_nao_e_confundido_com_interno() {
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("7896062800145", 1004));
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("3700123302360", 1005));
    }

    @Test
    void codigo_de_outro_produto_nao_conta() {
        // A conferência é contra o código do próprio produto: é o que separa o interno de um
        // EAN de verdade que por acaso comece com 1 ou 2.
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("2012280000005", 9999));
    }

    @Test
    void o_que_nao_tem_treze_digitos_nao_e_interno() {
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("201228", 1228));
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("", 1228));
        assertFalse(AcmilProdutoStep.ehEanDeBalanca(null, 1228));
    }

    @Test
    void sem_codigo_de_produto_valido_nao_da_para_comparar() {
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("2012280000005", 0));
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("2012280000005", 12345));
    }
}
