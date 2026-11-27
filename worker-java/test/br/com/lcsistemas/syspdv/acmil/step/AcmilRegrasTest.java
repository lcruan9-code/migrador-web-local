package br.com.lcsistemas.syspdv.acmil.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do ACMIL que não dependem de banco.
 *
 * <p>Base de referência: BKPACMIL com 1.440 produtos, medido em 05/10/2026 — 41 com
 * {@code CODPLU}, 84 em QUILOGRAMA e {@code PESOVARIAVEL_SIAC = 'N'} em <b>todos</b>.
 */
class AcmilRegrasTest {

    /* ── Balança: quem marca é a flag PESO VARIÁVEL, e só ela ─────────────── */

    @Test
    void flagMarcadaMarcaBalanca() {
        assertTrue(AcmilProdutoStep.ehBalanca("S"));
        assertTrue(AcmilProdutoStep.ehBalanca("s"));
        assertTrue(AcmilProdutoStep.ehBalanca(" S "));   // CHAR(1) do Firebird vem com espaço
    }

    @Test
    void flagNaoMarcadaNaoMarcaBalanca() {
        assertFalse(AcmilProdutoStep.ehBalanca("N"));
        assertFalse(AcmilProdutoStep.ehBalanca(""));
        assertFalse(AcmilProdutoStep.ehBalanca("   "));
        assertFalse(AcmilProdutoStep.ehBalanca(null));
    }

    /**
     * A regra ANTIGA marcava balança por {@code CODPLU > 0} ou unidade em quilograma, o que
     * levava 124 dos 1.440 produtos do BKPACMIL a sair pesáveis sem o cadastro pedir. Este
     * teste trava a decisão de 27/11/2026: nenhum outro sinal entra na conta — a função recebe
     * a flag e nada mais, então PLU e unidade não têm por onde voltar.
     */
    @Test
    void nenhumOutroValorMarcaBalanca() {
        for (String v : new String[]{ "1", "T", "Y", "SIM", "0", "*", "X", "P" }) {
            assertFalse(AcmilProdutoStep.ehBalanca(v), "não deveria marcar balança: '" + v + "'");
        }
    }

    /* ── Código interno de balança: prefixo + 0 + código(4) + peso(6) + díg. ─ */

    @Test
    void eanInternoDeBalancaEhReconhecidoPeloCodigoDoProduto() {
        // Os dois prefixos de uso interno que o banco do cliente traz para o produto 1228.
        assertTrue(AcmilProdutoStep.ehEanDeBalanca("1012280000005", 1228));
        assertTrue(AcmilProdutoStep.ehEanDeBalanca("2012280000005", 1228));
    }

    @Test
    void eanDeVerdadeNaoEhConfundidoComCodigoInterno() {
        // Mesmo começando com 2, o número não casa com o código do produto: é EAN de fábrica
        // e tem de ser preservado. Conferir "começa com 1 ou 2" perderia o código bom.
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("2012280000005", 777));
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("7891234567895", 1228));
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("789123456789", 1228));   // 12 dígitos
        assertFalse(AcmilProdutoStep.ehEanDeBalanca("", 1228));
        assertFalse(AcmilProdutoStep.ehEanDeBalanca(null, 1228));
    }
}
