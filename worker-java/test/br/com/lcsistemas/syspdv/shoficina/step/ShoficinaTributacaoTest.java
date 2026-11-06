package br.com.lcsistemas.syspdv.shoficina.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A tributação do SHOFICINA — onde o script do setor deixa <b>180 dos 193</b> produtos sem
 * situação tributária.
 *
 * <p>Os valores usados aqui são os <b>medidos na base real</b> em 06/11/2026:
 * {@code C_CST} = 20 (130 itens), 60 (49), 400 (6), 00 (5), 10 (2), 90 (1);
 * {@code C_CST_O} = 0 (172), 2 (18), 5 (2), 4 (1).
 */
class ShoficinaTributacaoTest {

    /** Tabela A do LC (CST, Regime Normal). */
    private static Map<String, Integer> tabelaA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("10", 2); m.put("20", 3); m.put("40", 5);
        m.put("60", 10); m.put("90", 7);
        return m;
    }

    /** Tabela B do LC (CSOSN, Simples Nacional). */
    private static Map<String, Integer> tabelaB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 19); m.put("300", 17);
        m.put("400", 18); m.put("500", 22); m.put("900", 25);
        return m;
    }

    /**
     * <b>O defeito do script, medido.</b> Ele só converte 0/40/10/53/99 e junta na tabela B;
     * os CST 20, 60 e 90 não viram CSOSN nenhum e o produto fica sem tributação. São
     * 130 + 49 + 1 = <b>180 dos 193</b> itens.
     */
    @Test
    void os_180_produtos_que_o_script_deixa_sem_cst() {
        Map<String, Integer> a = tabelaA();
        Map<String, Integer> b = tabelaB();

        // CST 20 — 130 itens, o mais comum da base.
        assertEquals("102", ShoficinaTributacao.codigoSimples("20"));
        assertNotNull(ShoficinaTributacao.resolverCst(true, "20", a, b));
        // CST 60 — 49 itens. O mais grave: ICMS ja retido por substituicao.
        assertEquals("500", ShoficinaTributacao.codigoSimples("60"));
        assertEquals(Integer.valueOf(22), ShoficinaTributacao.resolverCst(true, "60", a, b));
        // CST 90 — 1 item. A regra do script era para 99, nao para 90.
        assertEquals("900", ShoficinaTributacao.codigoSimples("90"));
        assertNotNull(ShoficinaTributacao.resolverCst(true, "90", a, b));
    }

    /** As regras que o script já tinha continuam valendo. */
    @Test
    void o_de_para_do_setor_e_respeitado() {
        assertEquals("102", ShoficinaTributacao.codigoSimples("00"));
        assertEquals("300", ShoficinaTributacao.codigoSimples("40"));
        assertEquals("201", ShoficinaTributacao.codigoSimples("10"));
        assertEquals("102", ShoficinaTributacao.codigoSimples("53"));
        assertEquals("900", ShoficinaTributacao.codigoSimples("99"));
    }

    /**
     * <b>O ramo que o script não tem.</b> Ele só resolve na tabela B; no Regime Normal o
     * produto sairia sem CST nenhum. Contrato §5: o regime do portal escolhe UMA tabela.
     */
    @Test
    void o_regime_normal_existe_e_usa_a_tabela_A() {
        Map<String, Integer> a = tabelaA();
        Map<String, Integer> b = tabelaB();
        assertEquals(Integer.valueOf(3),  ShoficinaTributacao.resolverCst(false, "20", a, b));
        assertEquals(Integer.valueOf(10), ShoficinaTributacao.resolverCst(false, "60", a, b));
        assertEquals(Integer.valueOf(1),  ShoficinaTributacao.resolverCst(false, "00", a, b));
        // E uma tabela nao atropela a outra: o mesmo CST da ids diferentes nos dois regimes.
        assertEquals(Integer.valueOf(22), ShoficinaTributacao.resolverCst(true, "60", a, b));
    }

    /**
     * Seis itens têm {@code 400} no campo do CST — que é um <b>CSOSN</b>, não um CST. No
     * Simples ele vale como está; no Normal não há CST correspondente e cai no padrão.
     */
    @Test
    void valor_que_ja_e_csosn_e_respeitado_no_simples() {
        Map<String, Integer> a = tabelaA();
        Map<String, Integer> b = tabelaB();
        assertEquals("400", ShoficinaTributacao.csosnDireto("400"));
        assertEquals("",    ShoficinaTributacao.cst("400"));
        assertEquals(Integer.valueOf(18), ShoficinaTributacao.resolverCst(true, "400", a, b));
        assertEquals(Integer.valueOf(1),  ShoficinaTributacao.resolverCst(false, "400", a, b));
        // CST de dois digitos NAO e' confundido com CSOSN.
        assertEquals("", ShoficinaTributacao.csosnDireto("60"));
        assertEquals("", ShoficinaTributacao.csosnDireto(""));
    }

    /** {@code C_CST_O} é a origem da mercadoria — os quatro valores medidos. */
    @Test
    void c_cst_o_vira_origem_do_produto() {
        assertEquals("0", ShoficinaTributacao.origem("0"));
        assertEquals("2", ShoficinaTributacao.origem("2"));
        assertEquals("4", ShoficinaTributacao.origem("4"));
        assertEquals("5", ShoficinaTributacao.origem("5"));
        // Vazio, nulo e lixo caem em nacional em vez de explodir.
        assertEquals("0", ShoficinaTributacao.origem(""));
        assertEquals("0", ShoficinaTributacao.origem(null));
        assertEquals("0", ShoficinaTributacao.origem("X"));
        // 9 nao existe na tabela de origem (vai de 0 a 8).
        assertEquals("0", ShoficinaTributacao.origem("9"));
    }

    @Test
    void cst_vazio_ou_estranho_cai_no_padrao() {
        assertEquals("00", ShoficinaTributacao.cst(null));
        assertEquals("00", ShoficinaTributacao.cst(""));
        assertEquals("00", ShoficinaTributacao.cst("  "));
        assertEquals("00", ShoficinaTributacao.cst("XX"));
        // Um digito vira dois.
        assertEquals("00", ShoficinaTributacao.cst("0"));
    }

    /** CFOP acompanha o CST (contrato §5): 355 onde há ST, 289 no resto. */
    @Test
    void cfop_355_so_onde_ha_substituicao() {
        assertEquals(355, ShoficinaTributacao.resolverCfop("60"));   // 49 itens
        assertEquals(355, ShoficinaTributacao.resolverCfop("10"));   // 2 itens
        assertEquals(289, ShoficinaTributacao.resolverCfop("20"));   // 130 itens
        assertEquals(289, ShoficinaTributacao.resolverCfop("00"));
        assertEquals(289, ShoficinaTributacao.resolverCfop("90"));
        assertEquals(289, ShoficinaTributacao.resolverCfop("400"));
        assertEquals(289, ShoficinaTributacao.resolverCfop(null));
    }

    /** Código que não existe no destino vira NULL, nunca um id inventado. */
    @Test
    void codigo_ausente_no_destino_devolve_null() {
        Map<String, Integer> vazia = new HashMap<String, Integer>();
        assertNull(ShoficinaTributacao.resolverCst(true,  "60", tabelaA(), vazia));
        assertNull(ShoficinaTributacao.resolverCst(false, "60", vazia, tabelaB()));
    }

    /** Os seis valores medidos resolvem nos dois regimes — nenhum produto fica para trás. */
    @Test
    void todos_os_c_cst_medidos_resolvem() {
        String[] medidos = {"20", "60", "400", "00", "10", "90"};
        Map<String, Integer> a = tabelaA();
        Map<String, Integer> b = tabelaB();
        for (String v : medidos) {
            assertNotNull(ShoficinaTributacao.resolverCst(true, v, a, b),
                "sem CSOSN no Simples para C_CST=" + v);
            assertNotNull(ShoficinaTributacao.resolverCst(false, v, a, b),
                "sem CST no Normal para C_CST=" + v);
        }
        assertTrue(true);
    }
}
