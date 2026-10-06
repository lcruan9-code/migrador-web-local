package br.com.lcsistemas.syspdv.ecocentauro.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Qual estoque do ECO CENTAURO vai para o LC.
 *
 * <p>O caso que gerou a regra (out/2026): o produto 104325 (CREME DE CACAU COM AVELA 3,5KG JEB)
 * aparecia com 13 na tela do ECO e chegou ao LC com 11. Os 2 que faltavam estavam no
 * {@code ESTRESERVADO} — separados para um pedido, mas <b>dentro da loja</b>.
 */
class EcoEstoqueTest {

    @Test
    void o_estoque_do_lc_e_o_fisico_porque_o_pedido_nao_migra() {
        // 104325: 11 disponíveis + 2 separados para um pedido = os 13 da tela do ECO.
        assertEquals(13.0, EcoProdutoStep.estoqueFisico(11.0, 2.0), 0.0001);
    }

    @Test
    void produto_inteiro_reservado_nao_chega_zerado_ao_lc() {
        // CORANTE BRANCO 60G ICEBERG: 0 disponível e 4 reservados. Pela regra antiga o LC
        // recebia zero de uma mercadoria que está na prateleira.
        assertEquals(4.0, EcoProdutoStep.estoqueFisico(0.0, 4.0), 0.0001);
    }

    @Test
    void sem_reserva_nada_muda() {
        // 4.594 dos 4.625 produtos do banco de referência: a regra nova dá o mesmo de antes.
        assertEquals(262.0, EcoProdutoStep.estoqueFisico(262.0, 0.0), 0.0001);
        assertEquals(0.0, EcoProdutoStep.estoqueFisico(0.0, 0.0), 0.0001);
    }

    @Test
    void estoque_negativo_da_origem_continua_negativo() {
        // OVOMALTINE EM FLOCOS 750G: -34 disponíveis e 2 reservados. O LC recebe o que o ECO
        // diz; corrigir saldo furado é inventário, não migração.
        assertEquals(-32.0, EcoProdutoStep.estoqueFisico(-34.0, 2.0), 0.0001);
    }
}
