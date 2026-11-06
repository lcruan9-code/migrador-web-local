package br.com.lcsistemas.syspdv.shoficina.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As duas regras do SHOFICINA que não dependem de banco: o que é "título em aberto" e como
 * se compara o nome de uma cidade digitada por vinte anos de balcão.
 */
class ShoficinaRegrasTest {

    /**
     * <b>A trava que vale R$ 1,87 milhão.</b> O script do setor decide a baixa pela conta
     * das colunas {@code ECF_*}; elas são nulas em <b>todos</b> os 4.931 títulos a pagar, e
     * com elas zeradas o saldo fica igual ao valor — a tabela inteira entraria como dívida.
     * Quem manda é o {@code PAGO}.
     */
    @Test
    void em_aberto_e_o_pago_nao_o_saldo() {
        assertFalse(ShUtil.emAberto("S"), "PAGO='S' é título quitado");
        assertTrue(ShUtil.emAberto("N"),  "PAGO='N' é título em aberto");
    }

    /**
     * {@code PAGO} veio {@code 'S'}/{@code 'N'} em 100% das 26.708 linhas medidas — mas um
     * campo de texto é um campo de texto. Caixa diferente não pode virar dívida nova.
     */
    @Test
    void a_caixa_e_o_espaco_do_pago_nao_mudam_a_decisao() {
        assertFalse(ShUtil.emAberto("s"));
        assertFalse(ShUtil.emAberto(" S "));
        assertTrue(ShUtil.emAberto("n"));
        // Ausência de informação é tratada como EM ABERTO: melhor o lojista ver uma conta a
        // mais na tela e conferir do que uma dívida sumir sem ninguém notar.
        assertTrue(ShUtil.emAberto(null));
        assertTrue(ShUtil.emAberto(""));
    }

    /**
     * <b>Conceição do Jacuípe, a cidade de dez grafias.</b> Todas estas foram medidas na
     * coluna {@code CLIENTES.CIDADE} — 322 linhas para um município só. A chave tem de
     * reduzir todas à mesma coisa, senão só uma delas acha a cidade no LC.
     */
    @Test
    void as_grafias_da_mesma_cidade_viram_uma_chave_so() {
        String esperado = "CONCEICAO DO JACUIPE";
        String[] comoEstaNaBase = {
            "CONCEICAO DO JACUIPE",              // 171 linhas
            "CONCEIÇÃO DO JACUIPE",    // 66  — CONCEIÇÃO
            "Conceição do Jacuipe",    // 46
            "Conceição do Jacúipe", // 15 — com o í acentuado
            "conceição do jacuipe",    // 3
            "CONCEIÇAO DO JACUIPE",         // 2
            "  Conceicao   do   Jacuipe  ",      // espaço dobrado e sobrando
        };
        for (String grafia : comoEstaNaBase) {
            assertEquals(esperado, ShUtil.chaveCidade(grafia),
                "nao reduziu a mesma chave: [" + grafia + "]");
        }
    }

    /** A UF vem {@code BA}, {@code Ba} e {@code ba} na mesma coluna. */
    @Test
    void a_uf_tambem_perde_a_caixa() {
        assertEquals("BA", ShUtil.chaveCidade("BA"));
        assertEquals("BA", ShUtil.chaveCidade("Ba"));
        assertEquals("BA", ShUtil.chaveCidade("ba"));
        assertEquals("BA", ShUtil.chaveCidade(" ba "));
    }

    /**
     * O que a normalização <b>não</b> conserta, de propósito: abreviação e erro de digitação.
     * Esses caem na cidade padrão do portal, que é o certo — adivinhar qual município alguém
     * quis escrever seria inventar cadastro.
     */
    @Test
    void abreviacao_e_erro_de_digitacao_continuam_sem_casar() {
        String certo = ShUtil.chaveCidade("CONCEICAO DO JACUIPE");
        assertEquals("CONC. DO JACUIPE", ShUtil.chaveCidade("CONC. DO JACUIPE"));
        assertFalse(certo.equals(ShUtil.chaveCidade("CONC. DO JACUIPE")));
        assertFalse(certo.equals(ShUtil.chaveCidade("CONCEIÇÃO DO JACUIUPE")));
        assertFalse(certo.equals(ShUtil.chaveCidade("CONCEIÃO DO JACUIPE")));
    }

    @Test
    void chave_de_cidade_vazia_nao_explode() {
        assertEquals("", ShUtil.chaveCidade(null));
        assertEquals("", ShUtil.chaveCidade(""));
        assertEquals("", ShUtil.chaveCidade("   "));
    }

    @Test
    void inteiro_le_codigo_sujo() {
        assertEquals(3040, ShUtil.inteiro("3040"));
        assertEquals(0, ShUtil.inteiro(null));
        assertEquals(0, ShUtil.inteiro(""));
        assertEquals(0, ShUtil.inteiro("12345678901234"));   // longo demais para int
    }

    @Test
    void txt_apara_e_nunca_devolve_nulo() {
        assertEquals("", ShUtil.txt((String) null));
        assertEquals("ABC", ShUtil.txt("  ABC  "));
    }
}
