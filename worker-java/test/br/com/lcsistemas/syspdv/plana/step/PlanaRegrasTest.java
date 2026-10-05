package br.com.lcsistemas.syspdv.plana.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Regras do PLANA (Morpheus) que não dependem de banco: a cascata de tributação, o preço
 * absurdo e as limpezas de NCM/CEST.
 */
class PlanaRegrasTest {

    // ── tributação ───────────────────────────────────────────────────────────

    @Test
    void a_cascata_do_script_converte_o_cst_da_origem_em_csosn() {
        // TRIBUTACAO.TRI_CSTUFPJ no banco de referência: 000, 010 e 0400.
        assertEquals("102", PlanaProdutoStep.csosnDoCst("000"));
        assertEquals("201", PlanaProdutoStep.csosnDoCst("010"));
        assertEquals("400", PlanaProdutoStep.csosnDoCst("0400"));
        assertEquals("102", PlanaProdutoStep.csosnDoCst("020"));
        assertEquals("300", PlanaProdutoStep.csosnDoCst("040"));
        assertEquals("500", PlanaProdutoStep.csosnDoCst("060"));
    }

    @Test
    void item_sem_tributacao_cai_no_csosn_102() {
        assertEquals("102", PlanaProdutoStep.csosnDoCst(null));
        assertEquals("102", PlanaProdutoStep.csosnDoCst(""));
    }

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 17); m.put("300", 21); m.put("500", 19);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("60", 8);
        return m;
    }

    @Test
    void simples_usa_a_tabela_b_e_o_cfop_acompanha() {
        assertArrayEquals(new int[]{15, 289}, PlanaProdutoStep.resolver("000", cstB(), true));
        assertArrayEquals(new int[]{21, 289}, PlanaProdutoStep.resolver("040", cstB(), true));
        // 201 e 500 são substituição tributária: CFOP 355.
        assertArrayEquals(new int[]{17, 355}, PlanaProdutoStep.resolver("010", cstB(), true));
        assertArrayEquals(new int[]{19, 355}, PlanaProdutoStep.resolver("060", cstB(), true));
    }

    @Test
    void normal_usa_a_tabela_a() {
        assertArrayEquals(new int[]{1, 289}, PlanaProdutoStep.resolver("000", cstA(), false));
        assertArrayEquals(new int[]{8, 355}, PlanaProdutoStep.resolver("060", cstA(), false));
    }

    @Test
    void csosn_que_nao_existe_na_tabela_cai_no_padrao_do_regime() {
        assertArrayEquals(new int[]{15, 289}, PlanaProdutoStep.resolver("777", cstB(), true));
        assertArrayEquals(new int[]{1, 289}, PlanaProdutoStep.resolver("777", cstA(), false));
    }

    // ── preço e códigos ──────────────────────────────────────────────────────

    @Test
    void preco_acima_de_um_milhao_e_erro_de_digitacao() {
        // SCRIPT: update ... set prcprazo = if(prcprazo > 1000000.0, 0.0, prcprazo).
        assertEquals(0.0, PlanaProdutoStep.preco(2500000.0), 0.001);
        assertEquals(19.45, PlanaProdutoStep.preco(19.45), 0.001);
        assertEquals(0.0, PlanaProdutoStep.preco(Double.NaN), 0.001);
    }

    @Test
    void ncm_so_vale_com_oito_digitos() {
        assertEquals("07133319", PlanaNcmStep.norm("0713.33.19"));
        assertEquals("", PlanaNcmStep.norm("00000000"));
        assertEquals("", PlanaNcmStep.norm("071333"));
        assertEquals("", PlanaNcmStep.norm(null));
    }

    @Test
    void cest_so_vale_com_sete_digitos() {
        assertEquals("1700100", PlanaCestStep.norm("17.001.00"));
        assertEquals("", PlanaCestStep.norm("0000000"));
        assertEquals("", PlanaCestStep.norm(""));
    }

    @Test
    void sexo_vem_como_uma_letra() {
        assertEquals("Feminino", PlanaClienteStep.sexo("F"));
        assertEquals("Masculino", PlanaClienteStep.sexo("m"));
        assertNull(PlanaClienteStep.sexo(""));
    }
}
