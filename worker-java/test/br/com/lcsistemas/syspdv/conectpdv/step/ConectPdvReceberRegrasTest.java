package br.com.lcsistemas.syspdv.conectpdv.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras do contas a receber do CONECT PDV.
 *
 * <p>Medições citadas: base da SEBASTIAO ELETROMOVEIS (PARAIBANO/MA), {@code DADOS.FDB},
 * 11/11/2026, conferidas contra o "EXTRATO DE CONTAS A RECEBER POR CLIENTES" que o próprio
 * sistema emitiu (190 clientes, R$ 227.083,03).
 */
class ConectPdvReceberRegrasTest {

    // ── 1. Título quitado não se migra ───────────────────────────────────────

    /**
     * <b>O que separa título de lixo.</b> Nesta origem a parcela paga muda de tabela
     * ({@code PARCELASQUITADAS}, 3.761 linhas), mas 2 das 1.236 linhas de {@code PARCELAS}
     * ficam com {@code DIVIDA} zerada. Migrar essas duas encheria o LC de título de R$ 0,00
     * para o lojista apagar à mão — e contrato §5 diz que só vai o que está em aberto.
     */
    @Test
    void so_migra_o_que_ainda_se_deve() {
        assertTrue(ConectPdvReceberStep.emAberto(137.64));
        assertTrue(ConectPdvReceberStep.emAberto(0.01));
        assertFalse(ConectPdvReceberStep.emAberto(0.0));
        assertFalse(ConectPdvReceberStep.emAberto(-50.0));
    }

    // ── 2. A numeração do carnê ──────────────────────────────────────────────

    /**
     * {@code NUMEROPARCELA} é varchar(15) na origem e a coluna do destino é varchar(6):
     * o {@code fit} do step corta. O que este teste fixa é o outro lado — parcela vazia não
     * pode virar título sem numeração, porque no carnê o "3/10" é o que o cliente confere.
     */
    @Test
    void parcela_vazia_vira_a_padrao() {
        assertEquals("3/10", ConectPdvReceberStep.parcelaOuPadrao("3/10"));
        assertEquals("1/6",  ConectPdvReceberStep.parcelaOuPadrao("  1/6 "));
        assertEquals("1/1",  ConectPdvReceberStep.parcelaOuPadrao(""));
        assertEquals("1/1",  ConectPdvReceberStep.parcelaOuPadrao("   "));
        assertEquals("1/1",  ConectPdvReceberStep.parcelaOuPadrao(null));
    }

    // ── 3. Valor absurdo não derruba a linha ─────────────────────────────────

    /**
     * A coluna é BIGINT escalado no Firebird; valor corrompido viraria um número que a
     * coluna {@code double(12,4)} do destino recusa, e a linha inteira se perderia.
     */
    @Test
    void valor_fora_da_faixa_vira_zero() {
        assertEquals(323.33, ConectPdvReceberStep.clamp(323.33), 0.0001);
        assertEquals(0.0, ConectPdvReceberStep.clamp(1e12), 0.0001);
        assertEquals(0.0, ConectPdvReceberStep.clamp(Double.NaN), 0.0001);
        assertEquals(0.0, ConectPdvReceberStep.clamp(Double.POSITIVE_INFINITY), 0.0001);
    }

    /**
     * E um valor zerado pelo clamp não entra como título: as duas regras se encaixam, senão
     * o LC receberia um título de R$ 0,00 vindo de um dado corrompido.
     */
    @Test
    void valor_zerado_pelo_clamp_nao_vira_titulo() {
        assertFalse(ConectPdvReceberStep.emAberto(ConectPdvReceberStep.clamp(1e12)));
        assertFalse(ConectPdvReceberStep.emAberto(ConectPdvReceberStep.clamp(Double.NaN)));
    }
}
