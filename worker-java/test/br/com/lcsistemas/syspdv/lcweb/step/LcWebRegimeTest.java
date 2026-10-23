package br.com.lcsistemas.syspdv.lcweb.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O regime escolhido no portal tem que decidir a tabela de CST do LC WEB.
 *
 * <p><b>O que estes testes travam</b> (defeito encontrado em 23/10/2026): o step resolvia a
 * tabela 'A' e <i>logo em seguida sobrescrevia</i> com a 'B', nesta ordem:
 *
 * <pre>
 * Integer a = mapaCstA.get(...); if (a != null) idCst = a;
 * Integer b = mapaCstB.get(...); if (b != null) idCst = b;   // sempre ganhava
 * </pre>
 *
 * <p>O {@code b} nunca era nulo, porque tinha 102 de reserva. Resultado: <b>toda</b> migração
 * de LC WEB saía com CSOSN do SIMPLES, mesmo com o operador marcando NORMAL no portal — o
 * regime não era nem lido. Os dois UPDATEs vinham do script do setor, onde quem rodava à mão
 * apagava o que não servia; virando código em sequência, o segundo passou a mandar sempre.
 */
class LcWebRegimeTest {

    /** A tabela 'A' do LC: CST do regime NORMAL. */
    private static Map<String, Integer> tabelaA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", Integer.valueOf(1));
        m.put("41", Integer.valueOf(2));
        m.put("60", Integer.valueOf(3));
        m.put("90", Integer.valueOf(4));
        return m;
    }

    /** A tabela 'B' do LC: CSOSN do SIMPLES. */
    private static Map<String, Integer> tabelaB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", Integer.valueOf(15));
        m.put("300", Integer.valueOf(16));
        m.put("500", Integer.valueOf(17));
        m.put("900", Integer.valueOf(18));
        return m;
    }

    @Test
    void no_regime_normal_o_cst_vem_da_tabela_A() {
        Map<String, Integer> a = tabelaA(), b = tabelaB();
        // O de-para do NORMAL: 102 -> 00, 500 -> 60, 400 -> 41.
        assertEquals(Integer.valueOf(1), LcWebProdutoStep.resolverCst("102", false, a, b));
        assertEquals(Integer.valueOf(3), LcWebProdutoStep.resolverCst("500", false, a, b));
        assertEquals(Integer.valueOf(2), LcWebProdutoStep.resolverCst("400", false, a, b));
        assertEquals(Integer.valueOf(1), LcWebProdutoStep.resolverCst("00", false, a, b));
    }

    @Test
    void no_regime_simples_o_csosn_vem_da_tabela_B() {
        Map<String, Integer> a = tabelaA(), b = tabelaB();
        assertEquals(Integer.valueOf(15), LcWebProdutoStep.resolverCst("102", true, a, b));
        assertEquals(Integer.valueOf(17), LcWebProdutoStep.resolverCst("500", true, a, b));
        // O de-para do SIMPLES: 0/10/20 -> 102, 40/50/51 -> 300, 60 -> 500, 90 -> 900.
        assertEquals(Integer.valueOf(15), LcWebProdutoStep.resolverCst("20", true, a, b));
        assertEquals(Integer.valueOf(16), LcWebProdutoStep.resolverCst("50", true, a, b));
        assertEquals(Integer.valueOf(17), LcWebProdutoStep.resolverCst("60", true, a, b));
        assertEquals(Integer.valueOf(18), LcWebProdutoStep.resolverCst("90", true, a, b));
    }

    @Test
    void o_mesmo_codigo_de_origem_da_resultados_diferentes_nos_dois_regimes() {
        // E o coracao do defeito: a base vinha com 102 e saia 102 nos dois regimes.
        Map<String, Integer> a = tabelaA(), b = tabelaB();
        Integer normal = LcWebProdutoStep.resolverCst("102", false, a, b);
        Integer simples = LcWebProdutoStep.resolverCst("102", true, a, b);
        assertEquals(Integer.valueOf(1), normal);    // CST 00
        assertEquals(Integer.valueOf(15), simples);  // CSOSN 102
        assertFalse(normal.equals(simples), "NORMAL e SIMPLES nao podem cair no mesmo id_cst");
    }

    @Test
    void codigo_que_nao_existe_cai_no_neutro_da_tabela_do_regime() {
        Map<String, Integer> a = tabelaA(), b = tabelaB();
        assertEquals(Integer.valueOf(1), LcWebProdutoStep.resolverCst("777", false, a, b));
        assertEquals(Integer.valueOf(15), LcWebProdutoStep.resolverCst("777", true, a, b));
    }

    @Test
    void sem_regime_escolhido_o_padrao_e_simples() {
        assertTrue(LcWebProdutoStep.ehSimples(null));
        assertTrue(LcWebProdutoStep.ehSimples(""));
        assertTrue(LcWebProdutoStep.ehSimples("Simples Nacional"));
        assertFalse(LcWebProdutoStep.ehSimples("NORMAL"));
        assertFalse(LcWebProdutoStep.ehSimples(" normal "));
    }
}
