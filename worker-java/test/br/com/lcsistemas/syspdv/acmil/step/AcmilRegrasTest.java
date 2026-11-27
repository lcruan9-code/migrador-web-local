package br.com.lcsistemas.syspdv.acmil.step;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do ACMIL que não dependem de banco.
 *
 * <p>Base de referência: <b>ACMIL.FDB do cliente, medido em 27/11/2026</b> — 3.114 produtos
 * ativos, 352 em QUILOGRAMA (92 deles com "INATIVO" no nome e preço zerado), 1.722 com a flag
 * {@code PESOVARIAVEL_SIAC = 'S'} e 447.580 itens de cupom, dos quais só 77 produtos aparecem
 * com quantidade fracionada.
 */
class AcmilRegrasTest {

    /** COD 7 = quilograma na fixture; 1 = unitário. */
    private static Set<Integer> unidadesDePeso() {
        Set<Integer> s = new HashSet<Integer>();
        s.add(Integer.valueOf(7));
        return s;
    }

    /* ── Balança: unidade de peso E preço vivo ────────────────────────────── */

    @Test
    void quilogramaComPrecoVaiParaBalanca() {
        assertTrue(AcmilProdutoStep.ehBalanca(Integer.valueOf(7), unidadesDePeso(), 18.90));
    }

    /**
     * Os 92 cadastros mortos em quilograma da base do cliente ("W MUSSARELA MINAS SUL KG
     * INATIVO" e irmãos) têm preço zerado. É o que o {@code preço > 0} corta: 352 → 240.
     */
    @Test
    void quilogramaSemPrecoNaoVaiParaBalanca() {
        assertFalse(AcmilProdutoStep.ehBalanca(Integer.valueOf(7), unidadesDePeso(), 0.0));
    }

    @Test
    void unidadeQueNaoEhDePesoNuncaVaiParaBalanca() {
        // ACTIVIA MORANGO 100 G, ACHOC. CEMIL 200 ML: unitários, com preço, e a flag marcada.
        assertFalse(AcmilProdutoStep.ehBalanca(Integer.valueOf(1), unidadesDePeso(), 5.00));
        assertFalse(AcmilProdutoStep.ehBalanca(null, unidadesDePeso(), 5.00));
    }

    /**
     * Trava a decisão de 27/11/2026: a flag PESO VARIÁVEL não participa. A assinatura de
     * {@link AcmilProdutoStep#ehBalanca} não a recebe, então ela não tem por onde voltar — e
     * isto aqui é o lembrete do porquê: na base do cliente ela está em 1.722 dos 3.114
     * produtos (55%), e cruzá-la com a unidade perderia 12 itens que a loja vendeu pesado,
     * como PAO QUEIJO RECH FRANGO (60 de 66 vendas fracionadas), que está com a flag em 'N'.
     */
    @Test
    void aFlagPesoVariavelNaoDecideMais() {
        int vistos = 0;
        for (java.lang.reflect.Method m : AcmilProdutoStep.class.getDeclaredMethods()) {
            if (!"ehBalanca".equals(m.getName())) continue;
            vistos++;
            for (Class<?> p : m.getParameterTypes()) {
                assertFalse(p == String.class,
                    "ehBalanca nao pode voltar a receber a flag PESOVARIAVEL_SIAC");
            }
        }
        assertEquals(1, vistos, "era para existir exatamente um ehBalanca");
    }

    /* ── Unidade de peso ──────────────────────────────────────────────────── */

    @Test
    void reconheceAsGrafiasDeUnidadeDePeso() {
        assertTrue(AcmilProdutoStep.ehUnidadeDePeso("QUILOGRAMA"));   // a da base do cliente
        assertTrue(AcmilProdutoStep.ehUnidadeDePeso(" quilo "));
        assertTrue(AcmilProdutoStep.ehUnidadeDePeso("KG"));
        assertTrue(AcmilProdutoStep.ehUnidadeDePeso("GRAMA"));
        assertTrue(AcmilProdutoStep.ehUnidadeDePeso("K"));
    }

    @Test
    void naoConfundeOutrasUnidadesComPeso() {
        // GL é galão e G aparece como abreviação de outras coisas: ficam de fora de propósito.
        for (String u : new String[]{ "UNITARIO", "CAIXA", "LITRO", "ML", "GL", "G", "PC",
                                      "FD", "BD", "DZ", "", null }) {
            assertFalse(AcmilProdutoStep.ehUnidadeDePeso(u), "nao e' peso: " + u);
        }
    }

    /* ── Código: COD interno com 4 dígitos, PLU descartado ────────────────── */

    @Test
    void codigoSaiSempreComQuatroDigitos() {
        assertEquals("1001", AcmilProdutoStep.codigoDe(1001));   // o da base do cliente
        assertEquals("0999", AcmilProdutoStep.codigoDe(999));
        assertEquals("0002", AcmilProdutoStep.codigoDe(2));
        assertEquals("0001", AcmilProdutoStep.codigoDe(1));
    }

    @Test
    void codigoMaiorQueQuatroDigitosNaoEhTruncado() {
        assertEquals("12345", AcmilProdutoStep.codigoDe(12345));
    }

    /* ── Código interno de balança: prefixo + 0 + código(4) + peso(6) + díg. ─ */

    @Test
    void eanInternoDeBalancaEhReconhecidoPeloCodigoDoProduto() {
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
