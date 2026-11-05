package br.com.lcsistemas.syspdv.ourofarma.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A tributação do VSM, que é a parte onde o script do setor erra 477 produtos.
 *
 * <p>Os 25 valores de {@code FISCAL} usados aqui são os <b>medidos na base real</b> do cliente
 * em 05/11/2026 (54.415 produtos) — não são exemplos inventados.
 */
class OurofarmaTributacaoTest {

    /** A tabela A do LC (CST, Regime Normal), com os códigos que esta base usa. */
    private static Map<String, Integer> tabelaA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1);  m.put("10", 2);  m.put("20", 3);  m.put("30", 4);
        m.put("40", 5);  m.put("51", 6);  m.put("60", 10); m.put("90", 7);
        return m;
    }

    /** A tabela B do LC (CSOSN, Simples Nacional). */
    private static Map<String, Integer> tabelaB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("202", 20); m.put("300", 17);
        m.put("400", 18); m.put("500", 22);
        return m;
    }

    @Test
    void fiscal_e_origem_mais_cst_num_campo_so() {
        // '570' = origem 5 (nacional com ate 40% de importado) + CST 70.
        assertEquals("5", OurofarmaTributacao.origem("570"));
        assertEquals("70", OurofarmaTributacao.cst("570"));
        // '000', o mais comum da base (31.494 produtos): nacional, tributado integralmente.
        assertEquals("0", OurofarmaTributacao.origem("000"));
        assertEquals("00", OurofarmaTributacao.cst("000"));
        // '051' — o unico com CST 51 (diferimento). Prova que o 1o digito e' a origem mesmo:
        // lido ao contrario daria "CST 05", que nao existe.
        assertEquals("0", OurofarmaTributacao.origem("051"));
        assertEquals("51", OurofarmaTributacao.cst("051"));
    }

    @Test
    void fiscal_vazio_ou_estranho_cai_no_padrao_sem_explodir() {
        assertEquals("0",  OurofarmaTributacao.origem(null));
        assertEquals("00", OurofarmaTributacao.cst(null));
        assertEquals("0",  OurofarmaTributacao.origem(""));
        assertEquals("00", OurofarmaTributacao.cst("  "));
        // Lixo de 3 posicoes: a origem nao e' digito valido e o par final nao e' numero.
        assertEquals("0",  OurofarmaTributacao.origem("X9Z"));
        assertEquals("00", OurofarmaTributacao.cst("X9Z"));
    }

    /**
     * <b>O defeito do script.</b> Ele usa o {@code FISCAL} cru como código tributário no que
     * não está na lista dele, e esses três casam por acidente com CSOSN existentes.
     */
    @Test
    void os_477_produtos_que_o_script_tributa_errado() {
        Map<String, Integer> b = tabelaB();

        // '500' — 439 produtos. O script grava CSOSN 500 (ICMS ja retido por ST) e o PDV
        // deixa de cobrar ICMS. E' origem 5 + CST 00: tributado normalmente.
        assertEquals("00", OurofarmaTributacao.cst("500"));
        assertEquals(Integer.valueOf(15),
            OurofarmaTributacao.resolverCst(true, "500", tabelaA(), b));
        assertNotEquals(b.get("500"),
            OurofarmaTributacao.resolverCst(true, "500", tabelaA(), b));

        // '300' — 28 produtos. O script grava CSOSN 300 (imune).
        assertEquals(Integer.valueOf(15),
            OurofarmaTributacao.resolverCst(true, "300", tabelaA(), b));
        // '400' — 10 produtos. O script grava CSOSN 400 (nao tributada pelo Simples).
        assertEquals(Integer.valueOf(15),
            OurofarmaTributacao.resolverCst(true, "400", tabelaA(), b));
    }

    /** Os que o script deixa <b>sem CST nenhum</b>, porque nao casam com nada. */
    @Test
    void os_que_o_script_deixa_sem_cst() {
        Map<String, Integer> a = tabelaA();
        Map<String, Integer> b = tabelaB();
        // CST 10 (9 produtos), 90 (11) e 51 (1) resolvem nos dois regimes.
        assertEquals(Integer.valueOf(2),  OurofarmaTributacao.resolverCst(false, "010", a, b));
        assertEquals(Integer.valueOf(7),  OurofarmaTributacao.resolverCst(false, "290", a, b));
        assertEquals(Integer.valueOf(6),  OurofarmaTributacao.resolverCst(false, "051", a, b));
        assertEquals(Integer.valueOf(20), OurofarmaTributacao.resolverCst(true,  "010", a, b));
        assertEquals(Integer.valueOf(15), OurofarmaTributacao.resolverCst(true,  "290", a, b));
    }

    /**
     * O de-para do script, preservado. A linha do CST 20 é contraintuitiva de propósito:
     * redução de base de cálculo virando "não tributada pelo Simples" é a regra do setor.
     */
    @Test
    void o_de_para_do_setor_e_respeitado_no_simples() {
        assertEquals("102", OurofarmaTributacao.codigoSimples("00"));
        assertEquals("400", OurofarmaTributacao.codigoSimples("20"));
        assertEquals("300", OurofarmaTributacao.codigoSimples("40"));
        assertEquals("500", OurofarmaTributacao.codigoSimples("60"));
        assertEquals("202", OurofarmaTributacao.codigoSimples("70"));
    }

    /**
     * <b>A trava do contrato §5:</b> o regime do portal escolhe UMA tabela, e a outra não
     * pode sobrescrever. É o defeito que derrubou o LC WEB.
     */
    @Test
    void o_regime_do_portal_escolhe_a_tabela_e_a_outra_nao_atropela() {
        Map<String, Integer> a = tabelaA();
        Map<String, Integer> b = tabelaB();
        // O CST 60 e' o 2o mais comum: 22.328 produtos. No Normal vira CST 60 (id 10 da
        // tabela A); no Simples vira CSOSN 500 (id 22 da tabela B). Nunca os dois.
        assertEquals(Integer.valueOf(10), OurofarmaTributacao.resolverCst(false, "060", a, b));
        assertEquals(Integer.valueOf(22), OurofarmaTributacao.resolverCst(true,  "060", a, b));
    }

    /** Código que não existe na tabela do destino vira NULL, nunca um id inventado. */
    @Test
    void codigo_ausente_no_destino_devolve_null() {
        Map<String, Integer> vazia = new HashMap<String, Integer>();
        assertNull(OurofarmaTributacao.resolverCst(false, "060", vazia, tabelaB()));
        assertNull(OurofarmaTributacao.resolverCst(true,  "060", tabelaA(), vazia));
    }

    /**
     * CFOP acompanha o CST (contrato §5): 355 onde há substituição tributária, 289 no resto.
     * E é o <b>mesmo</b> nos dois regimes, porque segue a ST e não a tabela.
     */
    @Test
    void cfop_355_so_onde_ha_substituicao_tributaria() {
        // ST: CST 60 (22.328 produtos), 10 (9) e 30 (1).
        assertEquals(355, OurofarmaTributacao.resolverCfop("060"));
        assertEquals(355, OurofarmaTributacao.resolverCfop("560"));   // origem diferente, mesmo CST
        assertEquals(355, OurofarmaTributacao.resolverCfop("010"));
        assertEquals(355, OurofarmaTributacao.resolverCfop("530"));
        // Sem ST.
        assertEquals(289, OurofarmaTributacao.resolverCfop("000"));
        assertEquals(289, OurofarmaTributacao.resolverCfop("500"));
        assertEquals(289, OurofarmaTributacao.resolverCfop("020"));
        assertEquals(289, OurofarmaTributacao.resolverCfop("051"));
        assertEquals(289, OurofarmaTributacao.resolverCfop(null));
    }

    /** Os 25 valores medidos resolvem — nenhum produto fica para trás por falta de regra. */
    @Test
    void todos_os_25_fiscais_medidos_resolvem_nos_dois_regimes() {
        String[] medidos = {
            "000", "060", "500", "200", "300", "520", "020", "400", "800", "290",
            "010", "560", "260", "220", "600", "700", "790", "051", "530", "240",
            "510", "540", "090", "190", "210"
        };
        Map<String, Integer> a = tabelaA();
        Map<String, Integer> b = tabelaB();
        for (String f : medidos) {
            assertTrue(OurofarmaTributacao.origem(f).matches("[0-8]"),
                "origem invalida em FISCAL=" + f);
            assertTrue(a.containsKey(OurofarmaTributacao.cst(f)),
                "CST sem de-para no Normal: FISCAL=" + f);
            assertTrue(b.containsKey(OurofarmaTributacao.codigoSimples(OurofarmaTributacao.cst(f))),
                "CSOSN sem de-para no Simples: FISCAL=" + f);
        }
    }
}
