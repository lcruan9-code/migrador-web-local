package br.com.lcsistemas.syspdv.vrsystem.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As três fontes de código de barras do E-TRADE.
 *
 * <p>Medido na base do cliente: dos 14.469 produtos, só 7.988 têm {@code Codigo_EAN}. A coluna
 * {@code Codigo_EAN_Ordenacao} guarda o mesmo código alinhado à direita com enchimento, e a
 * tabela {@code ProdutoCodigoAdicional} cobre parte do resto — juntas, levam a cobertura para
 * 12.820.
 */
class VrSystemBarrasTest {

    @Test
    void a_coluna_de_ordenacao_e_o_ean_com_enchimento() {
        assertEquals("619205574416",
            VrSystemProdutoStep.somenteDigitos("++++++++++++++++++619205574416"));
        assertEquals("7898219120557",
            VrSystemProdutoStep.somenteDigitos("+++++++++++++++++7898219120557"));
    }

    @Test
    void coluna_de_ordenacao_so_com_enchimento_nao_vira_codigo() {
        // Produto sem código nenhum fica com a coluna inteira de '+'.
        assertEquals("", VrSystemProdutoStep.somenteDigitos("++++++++++++++++++++++++++++++"));
        assertEquals("", VrSystemProdutoStep.somenteDigitos(""));
        assertEquals("", VrSystemProdutoStep.somenteDigitos(null));
    }

    @Test
    void o_ean_do_cadastro_manda_quando_existe() {
        assertEquals("619205574416", VrSystemProdutoStep.primeiroCodigo(
            "619205574416", "++++++++++++++++++619205574416", "7899999999999"));
    }

    @Test
    void sem_ean_vale_a_ordenacao() {
        assertEquals("7898219120557", VrSystemProdutoStep.primeiroCodigo(
            "", "+++++++++++++++++7898219120557", null));
    }

    @Test
    void sem_ean_e_sem_ordenacao_vale_o_codigo_adicional() {
        // São 244 produtos assim na base de referência — antes ficavam sem código nenhum.
        assertEquals("7896038310197", VrSystemProdutoStep.primeiroCodigo(
            null, "++++++++++++++++++++++++++++++", "7896038310197"));
    }

    @Test
    void sem_nenhuma_das_tres_fontes_o_produto_fica_sem_codigo() {
        assertEquals("", VrSystemProdutoStep.primeiroCodigo(null, "+++++", ""));
    }
}
