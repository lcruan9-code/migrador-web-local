package br.com.lcsistemas.syspdv.clipp.step;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CLIPP (motor Clipp Store legado): produto e servico moram na mesma TB_ESTOQUE, e quem separa e'
 * ID_TIPOITEM — o tipo de item da NF-e, onde 9 = Servicos.
 *
 * <p>MEDIDO em 16/12/2026 numa base de 1.820 itens: dos 147 cujo nome comeca com
 * "SERVICO", 136 tem ID_TIPOITEM=9, e so' 2 dos 1.673 restantes o tem. A coluna e'
 * NUMERICA: o codigo antigo comparava com "S" e nunca casava, entao todo produto saia com
 * trib_genero "00" e nenhum servico era marcado como SERVICO no LC.
 *
 * <p>A tabela TB_EST_SERVICO parece o caminho e NAO e': traz peca (GRAMPO, TERMINAL DE
 * DIRECAO) tanto quanto servico. Se alguem trocar o criterio por ela, isto fica vermelho.
 */
class ClippTipoProdutoTest {

    @Test
    @DisplayName("ID_TIPOITEM numerico 9 e' servico (era o caso que nunca casava)")
    void numero_nove_e_servico() {
        assertTrue(ClippProdutoStep.ehServico("9"));
    }

    @Test
    @DisplayName("a letra S continua aceita, para o schema que guarda letra")
    void letra_s_e_servico() {
        assertTrue(ClippProdutoStep.ehServico("S"));
        assertTrue(ClippProdutoStep.ehServico("s"));
    }

    @Test
    @DisplayName("o resto nao e' servico, inclusive 99, vazio e nulo")
    void o_resto_nao_e_servico() {
        for (String t : new String[] { "0", "1", "5", "7", "8", "99", "C", "", null }) {
            assertFalse(ClippProdutoStep.ehServico(t), "ID_TIPOITEM=" + t);
        }
    }
}
