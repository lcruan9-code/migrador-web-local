package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O código que a balança do cliente consegue ler, no SYSPDV.
 *
 * <p>O setor vinha corrigindo item por item depois de migrar. A regra que eles aplicavam à mão
 * veio descrita em quatro casos — 2 dígitos levam 3 zeros à esquerda e 1 à direita, 3 dígitos
 * levam 2 e 1, 4 dígitos levam 1 e 1, e 5 dígitos levam só o da direita — que são o mesmo
 * caso: o código termina com <b>seis dígitos</b>.
 *
 * <p>Números do banco do cliente (out/2026): 771 itens de balança, sendo 23 de dois dígitos,
 * 83 de três, 107 de quatro, 543 de cinco e 15 com mais de cinco.
 */
class BalancaSyspdvTest {

    @Test
    void dois_digitos_levam_tres_zeros_a_esquerda_e_um_a_direita() {
        // 23 itens no banco de referencia. 17 = BATATA DOCE KG.
        assertEquals("000170", ProdutoStep.codigoDeBalanca("17"));
        assertEquals("000390", ProdutoStep.codigoDeBalanca("39"));
    }

    @Test
    void tres_digitos_levam_dois_zeros_a_esquerda_e_um_a_direita() {
        // 83 itens.
        assertEquals("001230", ProdutoStep.codigoDeBalanca("123"));
    }

    @Test
    void quatro_digitos_levam_um_de_cada_lado() {
        // 107 itens.
        assertEquals("012340", ProdutoStep.codigoDeBalanca("1234"));
    }

    @Test
    void cinco_digitos_levam_so_o_da_direita() {
        // 543 itens — o caso mais comum.
        assertEquals("123450", ProdutoStep.codigoDeBalanca("12345"));
    }

    @Test
    void todo_codigo_de_balanca_sai_com_seis_digitos() {
        // E' a regra por tras dos quatro casos.
        for (String c : new String[]{"1", "17", "123", "1234", "12345"}) {
            assertEquals(ProdutoStep.BALANCA_DIGITOS, ProdutoStep.codigoDeBalanca(c).length(),
                "codigo " + c + " -> " + ProdutoStep.codigoDeBalanca(c));
        }
    }

    @Test
    void codigo_com_mais_de_cinco_digitos_fica_como_esta() {
        // 15 itens no banco de referencia (9994242 = PEPINO KG). Aplicar a regra daria 8
        // digitos, que a balanca tambem nao le — trocaria um codigo que nao serve por outro.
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
