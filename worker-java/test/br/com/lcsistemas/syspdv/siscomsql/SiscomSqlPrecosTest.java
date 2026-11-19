package br.com.lcsistemas.syspdv.siscomsql;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A escolha de preço do operador, no "SISCOM" em SQL Server 2000.
 *
 * <p>A origem tem quatro faixas sobre o mesmo custo e <b>os nomes mentem</b>:
 * {@code PRECO_MINIMO} não é o menor e {@code PRECO2} não é o preço 2. Cada loja usa as faixas
 * de um jeito, então quem decide é o operador na tela — e o que estes testes travam é o
 * comportamento nas bordas, que é onde dá para perder preço sem ninguém ver.
 */
class SiscomSqlPrecosTest {

    /** Sem escolha, a escada inteira do mais caro ao mais barato. */
    @Test
    void sem_escolha_vale_o_padrao() {
        for (String vazio : new String[]{null, "", "   "}) {
            SiscomSqlPrecos p = SiscomSqlPrecos.de(vazio);
            assertEquals("VENDAV", p.coluna(1));
            assertEquals("PRECO2", p.coluna(2));
            assertEquals("PRECO_MINIMO", p.coluna(3));
            assertEquals("VENDA", p.coluna(4));
        }
    }

    /** O operador manda, inclusive invertendo a ordem da origem. */
    @Test
    void a_escolha_do_operador_manda() {
        SiscomSqlPrecos p = SiscomSqlPrecos.de("VENDA,PRECO_MINIMO,PRECO2,VENDAV");
        assertEquals("VENDA", p.coluna(1));
        assertEquals("PRECO_MINIMO", p.coluna(2));
        assertEquals("PRECO2", p.coluna(3));
        assertEquals("VENDAV", p.coluna(4));
    }

    /** Posição vazia é "não migrar este preço" — o pedido que originou a tela. */
    @Test
    void posicao_vazia_e_preco_que_nao_vai() {
        SiscomSqlPrecos p = SiscomSqlPrecos.de("VENDAV,PRECO2,,");
        assertEquals("VENDAV", p.coluna(1));
        assertEquals("PRECO2", p.coluna(2));
        assertEquals("", p.coluna(3), "o preço 3 não foi escolhido");
        assertEquals("", p.coluna(4));
        assertTrue(p.algum());
    }

    /** Escolher só o preço 1 é válido: a loja pode trabalhar com uma faixa só. */
    @Test
    void so_o_preco_1_tambem_vale() {
        SiscomSqlPrecos p = SiscomSqlPrecos.de("VENDAV,,,");
        assertEquals("VENDAV", p.coluna(1));
        assertEquals("", p.coluna(2));
        assertTrue(p.algum());
    }

    /** Nenhum preço escolhido: o produto vai sem preço, e quem chamou pode avisar. */
    @Test
    void nenhum_preco_escolhido_e_detectavel() {
        assertFalse(SiscomSqlPrecos.de(",,,").algum());
    }

    /**
     * Coluna que não existe na origem não pode virar preço: leria zero e o produto iria para o
     * balcão a R$ 0,00 sem ninguém notar. Melhor o preço não ir.
     */
    @Test
    void coluna_desconhecida_nao_vira_preco_zerado() {
        SiscomSqlPrecos p = SiscomSqlPrecos.de("VENDAV,PRECO_QUE_NAO_EXISTE,PRECO2,VENDA");
        assertEquals("VENDAV", p.coluna(1));
        assertEquals("", p.coluna(2), "coluna inexistente é descartada, não vira zero");
        assertEquals("PRECO2", p.coluna(3));
    }

    /** Espaço e caixa não podem quebrar a escolha que veio da tela. */
    @Test
    void espaco_e_caixa_nao_atrapalham() {
        SiscomSqlPrecos p = SiscomSqlPrecos.de(" vendav , preco2 ,,");
        assertEquals("VENDAV", p.coluna(1));
        assertEquals("PRECO2", p.coluna(2));
    }

    /** Vir menos de quatro posições não pode estourar nem repetir preço. */
    @Test
    void lista_curta_completa_com_vazio() {
        SiscomSqlPrecos p = SiscomSqlPrecos.de("VENDAV");
        assertEquals("VENDAV", p.coluna(1));
        assertEquals("", p.coluna(2));
        assertEquals("", p.coluna(3));
        assertEquals("", p.coluna(4));
        assertEquals("", p.coluna(0), "fora da faixa não estoura");
        assertEquals("", p.coluna(9));
    }
}
