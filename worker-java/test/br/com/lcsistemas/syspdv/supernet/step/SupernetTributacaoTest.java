package br.com.lcsistemas.syspdv.supernet.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A tributação do SUPERNET — o caso em que a <b>origem não tem tributação nenhuma</b> e quem
 * decide é o regime escolhido no portal (contrato §5).
 *
 * <p>Medido na base de referência: {@code cstpis}, {@code nat_pis} e {@code origemmercadoria}
 * estão vazios em 5.350 produtos e NULL nos outros 964 — 100% dos 6.314. Não existem colunas
 * {@code cst}, {@code csosn} nem {@code cfop} na tabela de produtos.
 */
class SupernetTributacaoTest {

    /**
     * As duas tabelas do {@code lc_sistemas.cst} como elas são de fábrica: 'A' é CST (Regime
     * Normal) e 'B' é CSOSN (Simples). Os ids são os reais do banco do LC.
     */
    private static Map<String, Integer> tabelaA() {
        Map<String, Integer> a = new HashMap<String, Integer>();
        a.put("00", Integer.valueOf(1));
        a.put("40", Integer.valueOf(5));
        a.put("41", Integer.valueOf(6));
        a.put("50", Integer.valueOf(7));
        a.put("51", Integer.valueOf(8));
        a.put("60", Integer.valueOf(9));
        a.put("90", Integer.valueOf(12));
        return a;
    }

    private static Map<String, Integer> tabelaB() {
        Map<String, Integer> b = new HashMap<String, Integer>();
        b.put("102", Integer.valueOf(15));
        b.put("300", Integer.valueOf(20));
        b.put("400", Integer.valueOf(21));
        b.put("500", Integer.valueOf(22));
        b.put("900", Integer.valueOf(13));
        return b;
    }

    /**
     * É o {@code 15, 289} do script do setor — mas chegando lá pelo <b>código</b> '102' na
     * tabela B, não pelo id 15 cravado no SQL. O id depende da versão do banco do LC; o código
     * não.
     */
    @Test
    void no_simples_todo_produto_recebe_o_csosn_102() {
        Integer id = SupernetTributacao.resolverCst(true, tabelaA(), tabelaB());
        assertEquals(Integer.valueOf(15), id, "CSOSN 102 e o id 15 do script do setor");
    }

    /** É a linha comentada do script: {@code 1, 289}. CST '00', id 1 na tabela A. */
    @Test
    void no_normal_todo_produto_recebe_o_cst_00() {
        Integer id = SupernetTributacao.resolverCst(false, tabelaA(), tabelaB());
        assertEquals(Integer.valueOf(1), id, "CST 00 e o id 1 do script do setor");
    }

    /**
     * A armadilha que o contrato §5 descreve: resolver as duas tabelas em sequência e deixar a
     * segunda sobrescrever. Aqui o regime é o único caminho, então as duas respostas têm que
     * ser diferentes — se forem iguais, alguém juntou os mapas.
     */
    @Test
    void o_regime_do_portal_e_o_unico_caminho() {
        Integer simples = SupernetTributacao.resolverCst(true,  tabelaA(), tabelaB());
        Integer normal  = SupernetTributacao.resolverCst(false, tabelaA(), tabelaB());
        assertTrue(simples != null && normal != null);
        assertEquals(false, simples.equals(normal),
            "SIMPLES e NORMAL nao podem cair no mesmo CST");
    }

    /**
     * Banco do LC sem o código esperado: o produto sai <b>sem</b> CST, não com um id inventado.
     * Um id errado em 6.269 produtos é pior que nenhum — o PDV cobraria o imposto errado em
     * silêncio, e um campo vazio o cliente vê na hora.
     */
    @Test
    void codigo_ausente_no_destino_devolve_nulo_em_vez_de_chutar() {
        assertNull(SupernetTributacao.resolverCst(true,  tabelaA(), new HashMap<String, Integer>()));
        assertNull(SupernetTributacao.resolverCst(false, new HashMap<String, Integer>(), tabelaB()));
    }

    /**
     * CFOP 289 nos dois regimes. O 355 do contrato §5 é para substituição tributária, e não há
     * ST nesta origem: nem coluna de CFOP, nem CSOSN 500, nem CST 60.
     */
    @Test
    void o_cfop_e_sempre_289_porque_nao_ha_ST_nesta_origem() {
        assertEquals(289, SupernetTributacao.cfop());
    }

    /**
     * Trava de contrato sobre a consulta do financeiro: o saldo tem que descontar as
     * <b>quatro</b> deduções e cortar o resíduo de um centavo. Filtrar só por {@code vlpago} daria
     * 4.257 títulos em vez de 533, e sem o corte do centavo daria 535 — nenhum dos dois bate com
     * o relatório que o operador tirou do sistema antigo (533 / R$ 36.463,88).
     */
    @Test
    void a_consulta_do_receber_desconta_as_quatro_deducoes_e_corta_o_centavo() {
        String sql = SupernetFinanceiro.receber();
        for (String coluna : new String[]{ "vlpago", "parcial", "devoluc", "desconto" }) {
            assertTrue(sql.contains(coluna), "o saldo precisa descontar " + coluna);
        }
        assertTrue(sql.contains("> 0.01"), "resíduo de um centavo nao e divida");
        assertTrue(sql.contains(SnUtil.VIVO), "titulo apagado (sr_deleted='T') nao migra");
    }
}
