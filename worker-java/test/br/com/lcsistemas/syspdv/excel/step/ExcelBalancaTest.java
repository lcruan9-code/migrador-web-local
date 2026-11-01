package br.com.lcsistemas.syspdv.excel.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As duas balanças da planilha.
 *
 * <p>O LC tem dois campos diferentes: {@code pode_balanca} (+ {@code pode_fracionado}), que é
 * a balança do setor — o produto sai do açougue/hortifruti com a etiqueta já pesada — e
 * {@code pode_lerpeso}, que é a <b>balança do checkout</b>: o caixa pesa na hora.
 *
 * <p>O importador de Excel só mapeava a primeira. Apareceu no CPLUG do MERCADO MANECO
 * (solicitação 5318, 01/11/2026), cuja planilha traz as duas colunas lado a lado:
 * {@code Produto Pesado} com 154 "Sim" e {@code Balança CheckOut} com 42 — e os 42 do
 * checkout são um subconjunto dos pesados (hortifruti e frios em Kg).
 *
 * <p>O valor dessa origem é a palavra <b>"Sim"</b> contra <b>"0"</b> — não o 1/0 que o
 * parser foi escrito para ler. É o que estes testes travam.
 */
class ExcelBalancaTest {

    @Test
    void o_vocabulario_do_cplug_e_sim_contra_zero() {
        assertEquals("S", ExcelProdutoStep.parseSN("Sim"));
        assertEquals("N", ExcelProdutoStep.parseSN("0"));
        assertEquals("N", ExcelProdutoStep.parseSN("Nao"));
        assertEquals("N", ExcelProdutoStep.parseSN("Não"));
    }

    @Test
    void os_vocabularios_que_ja_funcionavam_continuam() {
        for (String sim : new String[]{"S", "s", "SIM", "1", "true", "TRUE", "Y", "Balança"}) {
            assertEquals("S", ExcelProdutoStep.parseSN(sim), "deveria ser S: " + sim);
        }
        for (String nao : new String[]{"N", "n", "NAO", "0", "false", "F", "-"}) {
            assertEquals("N", ExcelProdutoStep.parseSN(nao), "deveria ser N: " + nao);
        }
    }

    @Test
    void coluna_nao_mapeada_nao_liga_balanca_nenhuma() {
        // Planilha sem a coluna: ExcelValores.campo devolve vazio. Ligar balança por engano
        // faria o PDV pedir peso em produto de prateleira.
        assertEquals("N", ExcelProdutoStep.parseSN(null));
        assertEquals("N", ExcelProdutoStep.parseSN(""));
        assertEquals("N", ExcelProdutoStep.parseSN("   "));
    }
}
