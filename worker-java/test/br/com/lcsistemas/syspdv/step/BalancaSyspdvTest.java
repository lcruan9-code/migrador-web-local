package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O código que a balança do cliente consegue ler, no SYSPDV: seis dígitos, completados com
 * zero à esquerda.
 *
 * <p>Números do banco do cliente (out/2026): 771 itens de balança, sendo 23 de dois dígitos,
 * 83 de três, 107 de quatro, 543 de cinco e 15 com seis ou mais.
 */
class BalancaSyspdvTest {

    @Test
    void o_codigo_curto_e_completado_com_zero_a_esquerda() {
        // 17 = BATATA DOCE KG, o caso de dois digitos (23 itens no banco de referencia).
        assertEquals("000017", ProdutoStep.codigoDeBalanca("17"));
        assertEquals("000039", ProdutoStep.codigoDeBalanca("39"));
    }

    @Test
    void tres_e_quatro_digitos_seguem_a_mesma_regra() {
        // 83 itens de tres digitos e 107 de quatro.
        assertEquals("000123", ProdutoStep.codigoDeBalanca("123"));
        assertEquals("001234", ProdutoStep.codigoDeBalanca("1234"));
    }

    @Test
    void cinco_digitos_ganham_um_zero_so() {
        // 543 itens — o caso mais comum.
        assertEquals("012345", ProdutoStep.codigoDeBalanca("12345"));
    }

    @Test
    void nao_sobra_zero_a_direita() {
        // A primeira versao da regra (13/10/2026) acrescentava um zero a direita tambem; o
        // cliente desistiu dessa parte. 17 e' 000017, nao 000170.
        assertEquals("000017", ProdutoStep.codigoDeBalanca("17"));
        for (String c : new String[]{"17", "123", "1234", "12345"}) {
            assertEquals(c, ProdutoStep.codigoDeBalanca(c).replaceFirst("^0+", ""),
                "o codigo " + c + " nao pode mudar de valor, so' ganhar zeros a esquerda");
        }
    }

    @Test
    void todo_codigo_de_balanca_sai_com_seis_digitos() {
        // Codigo curto sempre fecha em 6; e o 1 digito, que nao aparece neste banco, tambem.
        for (String c : new String[]{"1", "17", "123", "1234", "12345"}) {
            assertEquals(ProdutoStep.BALANCA_DIGITOS, ProdutoStep.codigoDeBalanca(c).length(),
                "codigo " + c + " -> " + ProdutoStep.codigoDeBalanca(c));
        }
    }

    @Test
    void codigo_que_ja_tem_seis_digitos_fica_como_esta() {
        // 15 itens no banco de referencia (9994242 = PEPINO KG). Nao ha' zero a completar, e
        // cortar digito de codigo alheio nao e' trabalho de migracao.
        assertEquals("368577", ProdutoStep.codigoDeBalanca("368577"));
        assertEquals("9994242", ProdutoStep.codigoDeBalanca("9994242"));
        assertEquals("33102026", ProdutoStep.codigoDeBalanca("33102026"));
    }

    @Test
    void codigo_vazio_ou_nao_numerico_nao_e_inventado() {
        assertEquals("", ProdutoStep.codigoDeBalanca(""));
        assertEquals("", ProdutoStep.codigoDeBalanca(null));
        assertEquals("AB12", ProdutoStep.codigoDeBalanca("AB12"));
    }

    @Test
    void so_o_propesvar_S_e_item_de_balanca() {
        // A coluna tem cinco valores no banco do cliente: S (771), N (84.640), P (11), D (3)
        // e U (1). Os 15 de D/P/U sao produtos de unidade (prato raso, pente, shampoo) e esse
        // valor ia CRU para pode_balanca e pode_fracionado, que o LC le como 'S'/'N'.
        assertTrue(ProdutoStep.ehDeBalanca("S"));
        assertTrue(ProdutoStep.ehDeBalanca(" s "));
        assertFalse(ProdutoStep.ehDeBalanca("N"));
        assertFalse(ProdutoStep.ehDeBalanca("P"));
        assertFalse(ProdutoStep.ehDeBalanca("D"));
        assertFalse(ProdutoStep.ehDeBalanca("U"));
        assertFalse(ProdutoStep.ehDeBalanca(null));
    }
}
