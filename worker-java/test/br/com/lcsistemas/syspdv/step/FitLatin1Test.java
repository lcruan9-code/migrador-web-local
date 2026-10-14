package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O {@code fit} tira o que não cabe numa coluna latin1 do destino.
 *
 * <p>As colunas de texto do LC são latin1 — exatamente U+0000..U+00FF. Caractere acima disso
 * faz o MySQL recusar o INSERT inteiro ("Incorrect string value") e o <b>registro se perde</b>,
 * com o resto do cadastro intacto. Medido duas vezes: 29 clientes no JC Sistemas e <b>202
 * produtos</b> no SISCOMERCIO, de 7.499.
 */
class FitLatin1Test {

    /** O caractere que sistema legado grava quando não soube decodificar um byte. */
    private static final String SUBSTITUTO = "�";

    @Test
    void o_caractere_que_nao_cabe_em_latin1_sai_fora() {
        assertEquals("ROLHA", StepBase.cabeEmLatin1(SUBSTITUTO + "ROLHA"));
        assertEquals("ROLHA", StepBase.cabeEmLatin1("ROL" + SUBSTITUTO + "HA"));
        assertEquals("", StepBase.cabeEmLatin1(SUBSTITUTO));
    }

    @Test
    void acento_portugues_fica() {
        // latin1 cobre todo o acento que o portugues usa — nada disso pode sumir.
        for (String s : new String[]{"CALÇA", "PÃO", "AÇÚCAR", "ANIVERSÁRIO", "FLEXÍVEIS",
                                     "BALÕES", "CAFÉ", "ÊNFASE", "ÀS"}) {
            assertEquals(s, StepBase.cabeEmLatin1(s), "sumiu acento de " + s);
        }
    }

    @Test
    void texto_sem_nada_de_estranho_volta_identico() {
        // O caminho comum nao pode nem alocar: devolve a mesma instancia.
        String s = "PRODUTO COMUM 123";
        assertTrue(s == StepBase.cabeEmLatin1(s), "texto limpo nao deveria ser copiado");
    }

    @Test
    void o_fit_aplica_a_limpeza_e_depois_corta() {
        // Primeiro tira o que nao cabe, DEPOIS trunca — senao o corte contaria um caractere
        // que nem vai para o banco.
        assertEquals("ROLHA", StepBase.fit(SUBSTITUTO + "ROLHA", 5));
        assertEquals("ROL", StepBase.fit(SUBSTITUTO + "ROLHA", 3));
        assertEquals("", StepBase.fit(null, 10));
        assertEquals("ABC", StepBase.fit("  ABC  ", 10));
    }
}
