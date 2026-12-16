package br.com.lcsistemas.syspdv.clipppro.step;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * CLIP PRO: o cadastro do cliente mistura produto e servico na mesma TB_ESTOQUE, e o LC
 * precisa do {@code tipo_produto} certo para cadastrar o servico direito.
 *
 * <p>MEDIDO na base do cliente (16/12/2026, 1.820 itens): {@code ID_TIPOITEM} e' o tipo de
 * item da NF-e e 9 = Servicos. Dos 147 itens cujo nome comeca com "SERVICO", 136 tem
 * {@code ID_TIPOITEM = 9}, e so' 2 dos 1.673 restantes o tem. Rodando contra a base real:
 * 1.682 PRODUTO e 138 SERVICO.
 *
 * <p>A tabela {@code TB_EST_SERVICO} parece o caminho obvio e NAO e': das 147 linhas com
 * nome de servico ela cobre 74, e marca outras 60 que sao peca (GRAMPO, TERMINAL DE
 * DIRECAO, SAPATA TIRANTE). Se alguem trocar o criterio por ela, este teste fica vermelho.
 */
class ClipProTipoProdutoTest {

    @Test
    @DisplayName("ID_TIPOITEM = 9 e' servico")
    void tipoitem_nove_e_servico() {
        assertEquals("SERVICO", ClipProProdutoStep.tipoProduto(9));
    }

    @Test
    @DisplayName("todo o resto e' produto, inclusive o 99 (outras) e o ausente")
    void o_resto_e_produto() {
        // os codigos que a base do cliente realmente usa: 0, 1, 5, 7, 8, 99
        for (int t : new int[] { 0, 1, 5, 7, 8, 99 }) {
            assertEquals("PRODUTO", ClipProProdutoStep.tipoProduto(t), "ID_TIPOITEM=" + t);
        }
        // coluna nula no Firebird chega como 0 pelo getInt — nao pode virar servico
        assertEquals("PRODUTO", ClipProProdutoStep.tipoProduto(0));
    }
}
