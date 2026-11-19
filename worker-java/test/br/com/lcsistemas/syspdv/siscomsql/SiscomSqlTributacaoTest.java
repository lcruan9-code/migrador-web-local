package br.com.lcsistemas.syspdv.siscomsql;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A tributação do "SISCOM" em SQL Server 2000.
 *
 * <p><b>O que a base real tem</b> (8.211 produtos, medidos em 19/11/2026): {@code CST_ICMS}
 * vale '60' em <b>6.283</b> produtos, está <b>vazio em 1.925</b>, e aparece '6' em 2 e '66' em
 * 1 — digitação errada de '60'. A {@code ALIQ_ICMS} está preenchida em apenas <b>4</b> de
 * 8.211, ou seja, a origem não tem alíquota.
 *
 * <p>O que estes testes travam é a decisão de 19/11/2026: <b>o CST vazio NÃO vira ST</b> só
 * porque 77% da loja é. Ele cai no padrão do regime escolhido no portal. Mandar 1.925 produtos
 * para substituição tributária por conta própria faria o PDV parar de cobrar ICMS de mercadoria
 * que deve tributar.
 *
 * <p>Os ids de {@code lc_sistemas.cst} são os do {@code banco_novo.sql}: tabela A (NORMAL)
 * 00=1, 60=9 · tabela B (SIMPLES) 102=15, 500=22.
 */
class SiscomSqlTributacaoTest {

    private static Map<String, Integer> cstDoLc() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("A|00", 1); m.put("A|60", 9);
        m.put("B|102", 15); m.put("B|500", 22);
        return m;
    }

    private static SiscomSqlTributacao simples() {
        return SiscomSqlTributacao.paraTeste(true, cstDoLc());
    }

    private static SiscomSqlTributacao normal() {
        return SiscomSqlTributacao.paraTeste(false, cstDoLc());
    }

    /** Os 6.283 produtos com CST 60: substituição tributária, e o CFOP muda junto. */
    @Test
    void cst_60_vira_substituicao_tributaria() {
        SiscomSqlTributacao.Resultado s = simples().resolver("60");
        assertEquals(Integer.valueOf(22), s.idCst, "no Simples a ST é o CSOSN 500");
        assertEquals(SiscomSqlTributacao.CFOP_ST, s.idCfop);

        SiscomSqlTributacao.Resultado n = normal().resolver("60");
        assertEquals(Integer.valueOf(9), n.idCst, "no Normal a ST é o CST 60");
        assertEquals(SiscomSqlTributacao.CFOP_ST, n.idCfop);
    }

    /**
     * O caso que decide a migração: os <b>1.925</b> produtos de CST vazio seguem o regime do
     * portal, não viram ST por maioria.
     */
    @Test
    void cst_vazio_cai_no_padrao_do_regime_e_nao_em_st() {
        SiscomSqlTributacao.Resultado s = simples().resolver("");
        assertEquals(Integer.valueOf(15), s.idCst, "vazio no Simples é CSOSN 102, não 500");
        assertEquals(SiscomSqlTributacao.CFOP_NORMAL, s.idCfop, "sem ST o CFOP é o normal");

        SiscomSqlTributacao.Resultado n = normal().resolver(null);
        assertEquals(Integer.valueOf(1), n.idCst, "vazio no Normal é CST 00");
        assertEquals(SiscomSqlTributacao.CFOP_NORMAL, n.idCfop);
    }

    /** '6' e '66' são '60' digitado errado — 3 produtos na base real. */
    @Test
    void digitacao_errada_de_60_ainda_e_substituicao() {
        assertTrue(SiscomSqlTributacao.ehSubstituicao("6"), "'6' é '60' com um dígito a menos");
        assertTrue(SiscomSqlTributacao.ehSubstituicao("66"), "'66' é '60' com um dígito a mais");
        assertTrue(SiscomSqlTributacao.ehSubstituicao(" 60 "), "espaço em volta não muda nada");
        assertTrue(SiscomSqlTributacao.ehSubstituicao("500"), "o CSOSN equivalente também vale");

        assertEquals(Integer.valueOf(22), simples().resolver("66").idCst);
    }

    /** O que não é ST não pode virar ST por acidente. */
    @Test
    void o_que_nao_e_st_nao_vira_st() {
        assertFalse(SiscomSqlTributacao.ehSubstituicao(""));
        assertFalse(SiscomSqlTributacao.ehSubstituicao(null));
        assertFalse(SiscomSqlTributacao.ehSubstituicao("00"));
        assertFalse(SiscomSqlTributacao.ehSubstituicao("102"));
        assertFalse(SiscomSqlTributacao.ehSubstituicao("160"), "160 não é 60");
    }

    /** Produto sem CST reconhecido nunca sai sem situação tributária. */
    @Test
    void nunca_devolve_cst_nulo() {
        assertNotNull(simples().resolver("coisa estranha").idCst);
        assertNotNull(normal().resolver("coisa estranha").idCst);
    }

    /** Sem a tabela cst no destino o step não pode explodir — devolve nulo e segue. */
    @Test
    void destino_sem_tabela_de_cst_nao_derruba_o_step() {
        SiscomSqlTributacao vazio =
            SiscomSqlTributacao.paraTeste(true, new HashMap<String, Integer>());
        assertEquals(SiscomSqlTributacao.CFOP_ST, vazio.resolver("60").idCfop,
            "o CFOP não depende da tabela do destino");
    }
}
