package br.com.lcsistemas.syspdv.lestore.step;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * O de-para fiscal do LE STORE.
 *
 * <p><b>O que estes testes travam.</b> A regra do script do setor não é um switch fechado: ela
 * pergunta primeiro se o código da origem já existe em {@code lc_sistemas.cst} — e <b>na tabela
 * inteira</b>, não só na do regime. Quem copiar o switch fechado de outro sistema (onde o
 * {@code default} devolve null) apaga a tributação dos produtos cujo código já era válido. Medido
 * na base de referência de 03/11/2026: os <b>168</b> produtos têm {@code cst_consumidor = 40} e
 * {@code cso_codigo = 400}, e os dois existem no LC — 40 é o id 5 da tabela 'A' e 400 é o id 21
 * da 'B'. Com o switch fechado, os 168 sairiam sem CST e o PDV do cliente não emitiria.
 *
 * <p>Os ids usados aqui são os reais do {@code banco_novo.sql}.
 */
class LestoreTributacaoTest {

    /**
     * Tabela 'A' do LC: CST do Regime Normal. São as 12 linhas de fábrica do
     * {@code banco_novo.sql}, com os ids reais — a fixture é a tabela inteira de propósito,
     * porque é a existência do código que decide a regra.
     */
    private static Map<String, Integer> tabelaA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", Integer.valueOf(1));
        m.put("10", Integer.valueOf(2));
        m.put("20", Integer.valueOf(3));
        m.put("30", Integer.valueOf(4));
        m.put("40", Integer.valueOf(5));
        m.put("41", Integer.valueOf(6));
        m.put("50", Integer.valueOf(7));
        m.put("51", Integer.valueOf(8));
        m.put("60", Integer.valueOf(9));
        m.put("61", Integer.valueOf(10));
        m.put("70", Integer.valueOf(11));
        m.put("90", Integer.valueOf(12));
        return m;
    }

    /** Tabela 'B' do LC: CSOSN do Simples. As 11 linhas de fábrica, com os ids reais. */
    private static Map<String, Integer> tabelaB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("90",  Integer.valueOf(13));   // 90 existe nas DUAS tabelas, com ids diferentes
        m.put("101", Integer.valueOf(14));
        m.put("102", Integer.valueOf(15));
        m.put("103", Integer.valueOf(16));
        m.put("201", Integer.valueOf(17));
        m.put("202", Integer.valueOf(18));
        m.put("203", Integer.valueOf(19));
        m.put("300", Integer.valueOf(20));
        m.put("400", Integer.valueOf(21));
        m.put("500", Integer.valueOf(22));
        m.put("900", Integer.valueOf(23));
        return m;
    }

    /** Todo codigotributario do LC — é contra este conjunto que a regra pergunta. */
    private static Set<String> todos() {
        Set<String> s = new HashSet<String>(tabelaA().keySet());
        s.addAll(tabelaB().keySet());
        return s;
    }

    @Test
    void os_168_produtos_da_base_de_referencia_saem_com_tributacao_nos_dois_regimes() {
        Map<String, Integer> a = tabelaA(), b = tabelaB();
        Set<String> todos = todos();

        // NORMAL: cst_consumidor = 40 já é CST válido, passa direto.
        assertEquals(Integer.valueOf(5),
            LestoreTributacao.resolverCst("40", "400", false, a, b, todos),
            "CST 40 existe no LC: tem que chegar como id 5, nao como null");

        // SIMPLES: cso_codigo = 400 já é CSOSN válido, passa direto.
        assertEquals(Integer.valueOf(21),
            LestoreTributacao.resolverCst("40", "400", true, a, b, todos),
            "CSOSN 400 existe no LC: tem que chegar como id 21, nao virar 102");
    }

    @Test
    void a_cadeia_troca_o_codigo_que_o_lc_numera_de_outro_jeito() {
        Set<String> todos = todos();
        // Regime Normal: a origem grava CSOSN na coluna de CST.
        assertEquals("41", LestoreTributacao.codigoNormal("400", todos));
        assertEquals("60", LestoreTributacao.codigoNormal("500", todos));
        assertEquals("00", LestoreTributacao.codigoNormal("102", todos));
        // Simples: e CST na coluna de CSOSN.
        assertEquals("300", LestoreTributacao.codigoSimples("40", todos));
        assertEquals("300", LestoreTributacao.codigoSimples("50", todos));
        assertEquals("500", LestoreTributacao.codigoSimples("60", todos));
        assertEquals("900", LestoreTributacao.codigoSimples("90", todos));
        assertEquals("102", LestoreTributacao.codigoSimples("10", todos));
        assertEquals("102", LestoreTributacao.codigoSimples("20", todos));
    }

    @Test
    void a_pergunta_e_contra_a_tabela_inteira_nao_contra_a_do_regime() {
        // Este é o detalhe que faz a cadeia existir. '40' só mora na tabela 'A' e '400' só na
        // 'B'; se a existência fosse conferida na tabela do regime, os dois cairiam no padrão e
        // a troca de 40→300 (Simples) e 400→41 (Normal) nunca aconteceria.
        Set<String> soDoRegimeSimples = new HashSet<String>(tabelaB().keySet());
        assertEquals("102", LestoreTributacao.codigoSimples("40", soDoRegimeSimples),
            "conferindo so' na tabela do regime, o 40 vira 102 — e esse e' o defeito");
        assertEquals("300", LestoreTributacao.codigoSimples("40", todos()),
            "conferindo na tabela inteira, o 40 vira 300, que e' o certo");
    }

    @Test
    void codigo_que_o_lc_nao_conhece_cai_no_padrao_de_cada_regime() {
        Set<String> todos = todos();
        assertEquals("00",  LestoreTributacao.codigoNormal("777", todos));
        assertEquals("00",  LestoreTributacao.codigoNormal("", todos));
        assertEquals("102", LestoreTributacao.codigoSimples("777", todos));
        assertEquals("102", LestoreTributacao.codigoSimples("", todos));
    }

    @Test
    void o_regime_do_portal_decide_a_tabela_e_a_segunda_nunca_sobrescreve_a_primeira() {
        // Contrato §5, e o defeito que custou o LC WEB em 23/10/2026: resolver as duas tabelas em
        // sequência deixava a 'B' ganhar sempre, porque ela tinha 102 de reserva.
        Map<String, Integer> a = tabelaA(), b = tabelaB();
        Set<String> todos = todos();
        Integer normal  = LestoreTributacao.resolverCst("00", "102", false, a, b, todos);
        Integer simples = LestoreTributacao.resolverCst("00", "102", true,  a, b, todos);
        assertEquals(Integer.valueOf(1),  normal,  "NORMAL tem que sair da tabela A");
        assertEquals(Integer.valueOf(15), simples, "SIMPLES tem que sair da tabela B");
    }

    @Test
    void o_cfop_acompanha_o_cst_e_so_a_substituicao_tributaria_vira_355() {
        // 355 é a venda de mercadoria com ICMS já retido; 289 é a venda comum. Trocar isso faz o
        // PDV cobrar de novo um imposto que já foi pago na entrada.
        assertEquals(Integer.valueOf(LestoreTributacao.CFOP_ST),
            LestoreTributacao.cfopDoCst(Integer.valueOf(9)),  "CST 60 (id 9) e' ST");
        assertEquals(Integer.valueOf(LestoreTributacao.CFOP_ST),
            LestoreTributacao.cfopDoCst(Integer.valueOf(22)), "CSOSN 500 (id 22) e' ST");
        for (Integer id : Arrays.asList(Integer.valueOf(1), Integer.valueOf(5),
                                        Integer.valueOf(15), Integer.valueOf(21))) {
            assertEquals(Integer.valueOf(LestoreTributacao.CFOP_VENDA),
                LestoreTributacao.cfopDoCst(id), "id " + id + " nao e' ST");
        }
        assertNull(LestoreTributacao.cfopDoCst(null), "sem CST nao ha CFOP");
    }
}
