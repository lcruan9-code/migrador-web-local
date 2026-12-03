package br.com.lcsistemas.syspdv.excel.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    // ── Uma coluna só, com a sigla dizendo qual balança ───────────────────────

    /**
     * MEDIDO em 03/12/2026 na planilha do KITANDA KAZUHIRO (3.842 produtos): a coluna
     * {@code pesaveis} tem 3.427 vazias, <b>226 "CX"</b> e <b>189 "B"</b>, conjuntos
     * disjuntos. O cliente definiu: CX = lê o peso na balança do checkout; B = vai para a
     * balança de etiqueta por integração com o MGV.
     */
    @Test
    void cx_e_a_balanca_do_checkout_e_b_e_a_de_etiqueta() {
        ExcelProdutoStep.Pesavel cx = ExcelProdutoStep.pesaveis("CX");
        assertTrue(cx.lerPeso,  "CX tem de ligar a balança do checkout");
        assertFalse(cx.balanca, "CX não é a balança de etiqueta");

        ExcelProdutoStep.Pesavel b = ExcelProdutoStep.pesaveis("B");
        assertTrue(b.balanca,  "B tem de ligar a balança de etiqueta (MGV)");
        assertFalse(b.lerPeso, "B não é a do checkout");
    }

    /**
     * O defeito que este teste trava: mapear a coluna "pesaveis" no campo {@code balanca}
     * que já existia. O {@code parseSN} devolve "N" para "CX" e para "B" — nenhum começa com
     * S/1/T/Y nem contém "BALAN" —, então os 415 produtos pesáveis entrariam com as duas
     * balanças desligadas, <b>em silêncio</b>.
     */
    @Test
    void o_parser_antigo_nao_entende_as_siglas_por_isso_o_campo_e_outro() {
        assertEquals("N", ExcelProdutoStep.parseSN("CX"));
        assertEquals("N", ExcelProdutoStep.parseSN("B"));
    }

    @Test
    void celula_vazia_nao_liga_balanca_nenhuma() {
        for (String vazio : new String[]{null, "", "   "}) {
            ExcelProdutoStep.Pesavel p = ExcelProdutoStep.pesaveis(vazio);
            assertFalse(p.balanca, "vazio não liga etiqueta");
            assertFalse(p.lerPeso, "vazio não liga checkout");
        }
        // 3.427 dos 3.842 produtos do KITANDA são produto simples: a coluna está em branco.
        ExcelProdutoStep.Pesavel simples = ExcelProdutoStep.pesaveis(" ");
        assertFalse(simples.balanca);
        assertFalse(simples.lerPeso);
    }

    @Test
    void as_palavras_por_extenso_tambem_valem() {
        assertTrue(ExcelProdutoStep.pesaveis("Checkout").lerPeso);
        assertTrue(ExcelProdutoStep.pesaveis("balanca caixa").lerPeso);
        assertTrue(ExcelProdutoStep.pesaveis("Balança").balanca);
        assertTrue(ExcelProdutoStep.pesaveis("Etiqueta").balanca);
        assertTrue(ExcelProdutoStep.pesaveis("MGV").balanca);
    }

    /**
     * Outro cliente pode mandar a mesma coluna com um "sim" genérico. "Pesável" sempre
     * significou a balança do setor no importador (é sinônimo do campo {@code balanca}),
     * então é para lá que o sim genérico vai — nunca para lugar nenhum.
     */
    @Test
    void sim_generico_cai_na_balanca_do_setor() {
        for (String sim : new String[]{"S", "SIM", "1", "X", "true"}) {
            ExcelProdutoStep.Pesavel p = ExcelProdutoStep.pesaveis(sim);
            assertTrue(p.balanca, "deveria ligar a balança de etiqueta: " + sim);
            assertFalse(p.lerPeso, "e não a do checkout: " + sim);
        }
        // O "X" vale só aqui: numa coluna de marcação ele é o sim de sempre. No parseSN
        // continua sendo não — mexer lá mudaria a balança de toda planilha já migrada.
        assertEquals("N", ExcelProdutoStep.parseSN("X"));

        // "N"/"0" continua sendo não.
        assertFalse(ExcelProdutoStep.pesaveis("N").balanca);
        assertFalse(ExcelProdutoStep.pesaveis("0").balanca);
        assertFalse(ExcelProdutoStep.pesaveis("0").lerPeso);
    }
}
