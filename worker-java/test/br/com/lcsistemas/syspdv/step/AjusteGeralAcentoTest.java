package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A tabela de acentos do {@link AjusteGeralStep}, que vale para <b>todos</b> os sistemas.
 *
 * <p>Ela existe porque o cadastro do LC vai para tela e impressora que não lidam bem com
 * acento. O problema é que ela foi crescendo aos pedaços, e em 05/11/2026 a migração do VSM
 * mostrou o resultado: no <b>mesmo</b> catálogo, {@code ADOÇANTE} saiu {@code ADOCANTE} e
 * {@code DERMAGLÓS} saiu com o acento intacto — porque o {@code Õ} estava na lista e o
 * {@code Ó} não.
 *
 * <p>Estes testes são a trava: a lista não pode voltar a ficar pela metade sem alguém ficar
 * vermelho.
 */
class AjusteGeralAcentoTest {

    /** As letras acentuadas que aparecem em cadastro brasileiro, maiúsculas e minúsculas. */
    private static final String ACENTUADAS =
        "ÀÁÂÃÄÅÇ"
      + "ÈÉÊËÌÍÎÏ"
      + "ÑÒÓÔÕÖ"
      + "ÙÚÛÜÝ"
      + "àáâãäåç"
      + "èéêëìíîï"
      + "ñòóôõö"
      + "ùúûüýÿ";

    /**
     * <b>A trava principal.</b> Nenhuma letra acentuada pode sobreviver — e cada uma tem de
     * virar <b>uma</b> letra ASCII, não sumir nem virar duas.
     */
    @Test
    void nenhuma_letra_acentuada_sobrevive() {
        for (int i = 0; i < ACENTUADAS.length(); i++) {
            String letra = String.valueOf(ACENTUADAS.charAt(i));
            String saida = AjusteGeralStep.applyAllSubs(letra);
            assertEquals(1, saida.length(),
                "a letra U+" + hex(letra) + " virou \"" + saida + "\" (devia virar 1 letra)");
            assertTrue(saida.charAt(0) < 128,
                "a letra U+" + hex(letra) + " continuou nao-ASCII: U+" + hex(saida));
        }
    }

    /** A caixa do texto não pode mudar: tirar acento não é passar para maiúscula. */
    @Test
    void a_caixa_do_texto_e_preservada() {
        assertEquals("Acao", AjusteGeralStep.applyAllSubs("Ação"));
        assertEquals("Jose", AjusteGeralStep.applyAllSubs("José"));
        assertEquals("JOSE", AjusteGeralStep.applyAllSubs("JOSÉ"));
        assertEquals("Conceicao", AjusteGeralStep.applyAllSubs("Conceição"));
    }

    /** Os dois nomes medidos na base do VSM que denunciaram o buraco da lista. */
    @Test
    void os_dois_nomes_do_vsm_saem_iguais_agora() {
        assertEquals("ADOCYL ADOCANTE DIETETIC 200ML",
            AjusteGeralStep.applyAllSubs("ADOCYL ADOÇANTE DIETETIC 200ML"));
        assertEquals("DERMAGLOS CRE CORPORAL 175G",
            AjusteGeralStep.applyAllSubs("DERMAGLÓS CRE CORPORAL 175G"));
        assertEquals("AGAR-AGAR FITOWAY C/60 CAPS",
            AjusteGeralStep.applyAllSubs("ÁGAR-ÁGAR FITOWAY C/60 CAPS"));
    }

    /**
     * <b>A tabela de mojibake era código morto.</b> A SUBS trocava {@code Ã} por {@code A}
     * antes de a SUBS2 rodar, então {@code Ã§} já tinha virado {@code A§} e nenhum par
     * chegava a casar. Com a ordem corrigida (SUBS2 primeiro), ela volta a funcionar.
     *
     * <p>Antes desta correção, o primeiro assert devolvia {@code "A§A£O"}.
     */
    @Test
    void mojibake_volta_a_ser_tratado_porque_roda_antes() {
        // "ção" dupla-codificado: C3 A7 C3 A3 C3 B5 lido como latin1.
        assertEquals("cao", AjusteGeralStep.applyAllSubs("Ã§Ã£o"));
        assertEquals("e", AjusteGeralStep.applyAllSubs("Ã©"));
        assertEquals("u", AjusteGeralStep.applyAllSubs("Ãº"));
        assertEquals("SOLUcao", AjusteGeralStep.applyAllSubs("SOLUÃ§Ã£o"));
    }

    /**
     * Texto que já está limpo não pode ser tocado — a lista é grande e uma entrada errada
     * estragaria cadastro bom em 70+ sistemas de uma vez.
     */
    @Test
    void texto_sem_acento_passa_intacto() {
        assertEquals("PARACETAMOL 500MG C/20 CP",
            AjusteGeralStep.applyAllSubs("PARACETAMOL 500MG C/20 CP"));
        assertEquals("AGUA P/ INJECAO C/100 AMP 20ML",
            AjusteGeralStep.applyAllSubs("AGUA P/ INJECAO C/100 AMP 20ML"));
        assertEquals("R. SALVADOR ARNONE (20), 81",
            AjusteGeralStep.applyAllSubs("R. SALVADOR ARNONE (20), 81"));
    }

    @Test
    void nulo_nao_explode() {
        assertEquals(null, AjusteGeralStep.applyAllSubs(null));
        assertEquals("", AjusteGeralStep.applyAllSubs(""));
    }

    private static String hex(String s) {
        return Integer.toHexString(s.charAt(0)).toUpperCase();
    }
}
