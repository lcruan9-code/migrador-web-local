package br.com.lcsistemas.syspdv.arpa.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regras do estoque de filial do ARPA que não dependem de banco.
 *
 * <p>Base de referência medida em 01/12/2026: CEARA GAS (DISTRIBUIDORA MOTA LTDA, Porto
 * Seguro/BA), PostgreSQL 9.6.6, banco {@code control}. São <b>16 produtos</b>: 5 com saldo
 * positivo (369 unidades no total), 5 negativos (−69.293) e 6 zerados — o perfil de uma
 * distribuidora de gás, em que o vasilhame em comodato deixa o saldo negativo.
 */
class ArpaEstoqueFilialTest {

    /* ── Saldo: negativo vira zero ────────────────────────────────────────── */

    @Test
    void saldoNegativoViraZero() {
        // Os cinco negativos reais da base, do maior para o menor.
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(-59484.583), 0.0001);
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(-6198.0), 0.0001);
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(-3533.8), 0.0001);
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(-39.0), 0.0001);
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(-1.0), 0.0001);
    }

    @Test
    void saldoZeradoContinuaZero() {
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(0.0), 0.0001);
    }

    @Test
    void saldoPositivoPassaInteiro() {
        // Os cinco positivos da base: 20 + 4 + 8 + 335 + 2 = 369.
        assertEquals(20.0, ArpaEstoqueFilialStep.saldo(20.0), 0.0001);
        assertEquals(335.0, ArpaEstoqueFilialStep.saldo(335.0), 0.0001);
        assertEquals(2.0, ArpaEstoqueFilialStep.saldo(2.0), 0.0001);
    }

    @Test
    void saldoGuardaOTetoDaColunaEOsValoresInvalidos() {
        assertEquals(99999999.9999, ArpaEstoqueFilialStep.saldo(1e12), 0.0001);
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(Double.NaN), 0.0001);
        assertEquals(0.0, ArpaEstoqueFilialStep.saldo(Double.POSITIVE_INFINITY), 0.0001);
    }

    /* ── Nome da loja: sai da PASTA, que é como o operador a reconhece ────── */

    @Test
    void oNomeDaLojaVemDaPastaQueContinhaOBanco() {
        assertEquals("LOJA 2",
            ArpaEstoqueFilialStep.nomeDaLoja("C:\\pacote\\extraido\\LOJA 2\\control.backup"));
        assertEquals("FILIAL CENTRO",
            ArpaEstoqueFilialStep.nomeDaLoja("/tmp/extraido/Filial Centro/control.backup"));
    }

    /**
     * Sem pasta própria — o banco veio solto na raiz da extração — o nome cai em "FILIAL".
     * Chamar o local de "EXTRAIDO" seria pior que genérico: seria enganoso.
     */
    @Test
    void semPastaPropriaONomeEhGenerico() {
        assertEquals("FILIAL",
            ArpaEstoqueFilialStep.nomeDaLoja("C:\\pacote\\extraido\\control.backup"));
        assertEquals("FILIAL", ArpaEstoqueFilialStep.nomeDaLoja("control.backup"));
        assertEquals("FILIAL", ArpaEstoqueFilialStep.nomeDaLoja(""));
        assertEquals("FILIAL", ArpaEstoqueFilialStep.nomeDaLoja(null));
    }
}
