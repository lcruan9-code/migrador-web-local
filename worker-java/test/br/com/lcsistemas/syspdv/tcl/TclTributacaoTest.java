package br.com.lcsistemas.syspdv.tcl;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * A tributação do TCL ERP — o que o produto leva para o LC.
 *
 * <p><b>Os dois defeitos que isto fecha</b>, medidos na base real (COMERCIAL, 10.628 produtos,
 * 18/11/2026):
 * <ol>
 *   <li>o script do setor mapeia os grupos 1 a 6, e a base usa 1, 2, 3, 4, 5 e <b>7</b> —
 *       os <b>39 produtos</b> do grupo 7 sairiam sem CST e sem CFOP;</li>
 *   <li>o script deu ao grupo 6 o CSOSN 400, que na origem é do grupo 7. O 6 é ISENTO
 *       (CSOSN 300).</li>
 * </ol>
 *
 * <p>Os números de {@code tribut_icms_uf} usados aqui são os da base real; os ids de
 * {@code lc_sistemas.cst} são os do {@code banco_novo.sql}: tabela A (NORMAL) 00=1, 40=5,
 * 41=6, 60=9 · tabela B (SIMPLES) 102=15, 300=20, 400=21, 500=22.
 */
class TclTributacaoTest {

    private static Map<String, Integer> cstDoLc() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("A|00", 1); m.put("A|40", 5); m.put("A|41", 6); m.put("A|60", 9);
        m.put("B|102", 15); m.put("B|300", 20); m.put("B|400", 21); m.put("B|500", 22);
        return m;
    }

    /** A origem, como foi medida: uma linha por UF e por operação fiscal. */
    private static Map<Integer, TclTributacao.Regra> daBaseReal(String uf) {
        Map<Integer, List<TclTributacao.Regra>> brutas =
            new HashMap<Integer, List<TclTributacao.Regra>>();
        brutas.put(1, Arrays.asList(
            new TclTributacao.Regra("MA", "102", "00", 22.50),
            new TclTributacao.Regra("PI", "102", "00", 12.00),
            new TclTributacao.Regra("MA", "102", "00", 0.0),      // cupom fiscal
            new TclTributacao.Regra("PI", "102", "00", 0.0)));
        brutas.put(2, Arrays.asList(
            new TclTributacao.Regra("MA", "102", "00", 12.00),
            new TclTributacao.Regra("PI", "102", "00", 12.00)));
        brutas.put(3, Arrays.asList(new TclTributacao.Regra("MA", "102", "00", 27.00)));
        brutas.put(4, Arrays.asList(new TclTributacao.Regra("MA", "102", "00", 33.00)));
        brutas.put(5, Arrays.asList(
            new TclTributacao.Regra("MA", "500", "60", 0.0),
            new TclTributacao.Regra("PI", "500", "60", 0.0)));
        brutas.put(6, Arrays.asList(new TclTributacao.Regra("MA", "300", "40", 0.0)));
        brutas.put(7, Arrays.asList(new TclTributacao.Regra("MA", "400", "41", 0.0)));

        Map<Integer, TclTributacao.Regra> escolhidas = new HashMap<Integer, TclTributacao.Regra>();
        for (Map.Entry<Integer, List<TclTributacao.Regra>> e : brutas.entrySet()) {
            escolhidas.put(e.getKey(), TclTributacao.escolher(new ArrayList<TclTributacao.Regra>(e.getValue()), uf));
        }
        return escolhidas;
    }

    private static TclTributacao montar(String uf, boolean simples) {
        return TclTributacao.paraTeste(daBaseReal(uf), simples, cstDoLc());
    }

    /** O GRUPO 7, que o script do setor esquece — 39 produtos da base real. */
    @Test
    void grupo_7_nao_pode_sair_sem_cst() {
        TclTributacao.Resultado r = montar("MA", true).resolver(7);
        assertNotNull(r.idCst, "produto sem CST colapsa o GrupoTributacaoStep num grupo só");
        assertEquals(Integer.valueOf(21), r.idCst, "grupo 7 é NÃO TRIBUTADO: CSOSN 400");
        assertEquals(TclTributacao.CFOP_NORMAL, r.idCfop);
        assertEquals(0.0, r.aliquotaIcms, 0.0001);
    }

    /** O deslocamento do script: ele dá ao grupo 6 o código que é do 7. */
    @Test
    void grupo_6_e_isento_nao_nao_tributado() {
        assertEquals(Integer.valueOf(20), montar("MA", true).resolver(6).idCst,
            "grupo 6 é ISENTO: CSOSN 300, não 400");
    }

    /** O rótulo mente: o grupo "ICMS - 23%" cobra 22,50. Quem vale é a coluna ALIQUOTA. */
    @Test
    void a_aliquota_vem_da_tabela_nao_da_descricao() {
        TclTributacao t = montar("MA", true);
        assertEquals(22.50, t.resolver(1).aliquotaIcms, 0.0001, "grupo rotulado 23% cobra 22,50");
        assertEquals(12.00, t.resolver(2).aliquotaIcms, 0.0001);
        assertEquals(27.00, t.resolver(3).aliquotaIcms, 0.0001, "grupo rotulado 25% cobra 27");
        assertEquals(33.00, t.resolver(4).aliquotaIcms, 0.0001, "grupo rotulado 30% cobra 33");
    }

    /** A UF do portal escolhe a linha: o mesmo grupo 1 é 22,5 no MA e 12 no PI. */
    @Test
    void a_uf_do_cliente_escolhe_a_aliquota() {
        assertEquals(22.50, montar("MA", true).resolver(1).aliquotaIcms, 0.0001);
        assertEquals(12.00, montar("PI", true).resolver(1).aliquotaIcms, 0.0001);
    }

    /**
     * A linha de cupom fiscal existe para toda UF e vem ZERADA. Filtrar por UF antes de
     * descartar as zeradas deixaria o produto com 0% na UF do próprio cliente — que é o
     * contrário do que a loja cobra.
     */
    @Test
    void a_linha_zerada_de_cupom_nao_rouba_a_aliquota() {
        List<TclTributacao.Regra> candidatas = Arrays.asList(
            new TclTributacao.Regra("PI", "102", "00", 0.0),     // cupom
            new TclTributacao.Regra("PI", "102", "00", 12.00));  // venda
        assertEquals(12.00, TclTributacao.escolher(new ArrayList<TclTributacao.Regra>(candidatas), "PI").aliquota,
            0.0001);
    }

    /** Grupo que só tem linha de outra UF (o 4 só existe no MA) não pode virar 0%. */
    @Test
    void grupo_sem_linha_da_uf_do_cliente_mantem_a_aliquota() {
        assertEquals(33.00, montar("PI", true).resolver(4).aliquotaIcms, 0.0001,
            "o grupo 4 só tem linha no MA — ficar sem alíquota seria pior que usar a que existe");
    }

    /** O mesmo produto, se o cliente for NORMAL, vale pelo CST. */
    @Test
    void normal_usa_o_cst_da_origem() {
        TclTributacao t = montar("MA", false);
        assertEquals(Integer.valueOf(1), t.resolver(1).idCst, "CST 00");
        assertEquals(Integer.valueOf(9), t.resolver(5).idCst, "CST 60 (ST)");
        assertEquals(Integer.valueOf(5), t.resolver(6).idCst, "CST 40 (isento)");
        assertEquals(Integer.valueOf(6), t.resolver(7).idCst, "CST 41 (não tributado)");
    }

    /** Substituição tributária leva o CFOP 355 nos dois regimes; o resto leva 289. */
    @Test
    void a_substituicao_tributaria_troca_o_cfop() {
        assertEquals(TclTributacao.CFOP_ST, montar("MA", true).resolver(5).idCfop);
        assertEquals(TclTributacao.CFOP_ST, montar("MA", false).resolver(5).idCfop);
        assertEquals(TclTributacao.CFOP_NORMAL, montar("MA", true).resolver(1).idCfop);
        assertEquals(TclTributacao.CFOP_NORMAL, montar("MA", false).resolver(1).idCfop);
    }

    /** Grupo que não existe (ou produto sem grupo) cai no padrão do regime, nunca em nulo. */
    @Test
    void grupo_desconhecido_cai_no_padrao_do_regime() {
        assertEquals(Integer.valueOf(15), montar("MA", true).resolver(99).idCst, "CSOSN 102");
        assertEquals(Integer.valueOf(15), montar("MA", true).resolver(null).idCst);
        assertEquals(Integer.valueOf(1), montar("MA", false).resolver(99).idCst, "CST 00");
    }

    /** O número perde o zero à esquerda: o CST 00 chega como 0 e não casaria com nada. */
    @Test
    void o_zero_a_esquerda_que_o_numero_perde() {
        assertEquals("00", TclTributacao.normalizar("0"));
        assertEquals("60", TclTributacao.normalizar("60"));
        assertEquals("102", TclTributacao.normalizar("102"));
        assertEquals("", TclTributacao.normalizar(null));

        Map<Integer, TclTributacao.Regra> um = new HashMap<Integer, TclTributacao.Regra>();
        um.put(1, new TclTributacao.Regra("MA", "", "0", 18.0));
        assertEquals(Integer.valueOf(1),
            TclTributacao.paraTeste(um, false, cstDoLc()).resolver(1).idCst,
            "0 é o CST 00, não um código solto");
    }
}
