package br.com.lcsistemas.syspdv.farmax.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As regras do FARMAX que não dependem de banco: a cascata de CST/CFOP do script, o tipo do
 * medicamento pela lista de marcação e as correções de NCM/CEST (zero à esquerda).
 */
class FarmaxProdutoStepTest {

    /** ids fictícios, só para provar QUAL código foi escolhido. */
    private static Map<String, Integer> tabelaB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 101); m.put("300", 103); m.put("400", 104); m.put("500", 105); m.put("900", 107);
        return m;
    }

    private static Map<String, Integer> tabelaA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("20", 2); m.put("41", 3); m.put("60", 4); m.put("90", 5);
        return m;
    }

    @Test
    void simples_traduz_a_cascata_do_script() {
        Map<String, Integer> b = tabelaB();
        assertEquals(101, FarmaxProdutoStep.resolverSimples("0",  b)[0]);   // 0/10/20 -> 102
        assertEquals(101, FarmaxProdutoStep.resolverSimples("10", b)[0]);
        assertEquals(101, FarmaxProdutoStep.resolverSimples("20", b)[0]);
        assertEquals(103, FarmaxProdutoStep.resolverSimples("40", b)[0]);   // 40/50/51 -> 300
        assertEquals(103, FarmaxProdutoStep.resolverSimples("50", b)[0]);
        assertEquals(103, FarmaxProdutoStep.resolverSimples("51", b)[0]);
        assertEquals(104, FarmaxProdutoStep.resolverSimples("41", b)[0]);   // 41 -> 400
        assertEquals(105, FarmaxProdutoStep.resolverSimples("60", b)[0]);   // 60 -> 500
        assertEquals(101, FarmaxProdutoStep.resolverSimples("70", b)[0]);   // 70 -> 102
        assertEquals(107, FarmaxProdutoStep.resolverSimples("90", b)[0]);   // 90 -> 900
    }

    @Test
    void simples_sem_situacao_tributaria_cai_no_102() {
        Map<String, Integer> b = tabelaB();
        assertEquals(101, FarmaxProdutoStep.resolverSimples(null, b)[0]);
        assertEquals(101, FarmaxProdutoStep.resolverSimples("",   b)[0]);
        assertEquals(101, FarmaxProdutoStep.resolverSimples("77", b)[0]);   // desconhecido
    }

    @Test
    void cfop_de_st_so_vale_para_substituicao_tributaria() {
        assertEquals(355, FarmaxProdutoStep.resolverSimples("60", tabelaB())[1]);  // vira 500
        assertEquals(289, FarmaxProdutoStep.resolverSimples("0",  tabelaB())[1]);
        assertEquals(355, FarmaxProdutoStep.resolverNormal("60",  tabelaA())[1]);
        assertEquals(289, FarmaxProdutoStep.resolverNormal("20",  tabelaA())[1]);
    }

    @Test
    void normal_usa_a_situacao_tributaria_como_cst() {
        Map<String, Integer> a = tabelaA();
        assertEquals(2, FarmaxProdutoStep.resolverNormal("20", a)[0]);
        assertEquals(3, FarmaxProdutoStep.resolverNormal("41", a)[0]);
        assertEquals(1, FarmaxProdutoStep.resolverNormal("0",  a)[0]);   // 0 -> 00
        assertEquals(1, FarmaxProdutoStep.resolverNormal(null, a)[0]);
        assertEquals(1, FarmaxProdutoStep.resolverNormal("77", a)[0]);   // desconhecido -> 00
    }

    @Test
    void normalizar_tira_decimal_zeros_a_esquerda_e_lixo() {
        assertEquals("00",  FarmaxProdutoStep.normalizar("0.000"));
        assertEquals("00",  FarmaxProdutoStep.normalizar("000"));
        assertEquals("60",  FarmaxProdutoStep.normalizar("060"));
        assertEquals("41",  FarmaxProdutoStep.normalizar("41,00"));
        assertEquals("102", FarmaxProdutoStep.normalizar(" 102 "));
    }

    @Test
    void tipo_do_medicamento_vem_da_lista_de_marcacao() {
        assertEquals("POSITIVA", FarmaxProdutoStep.tipoMed("LISTA POSITIVA"));
        assertEquals("NEGATIVA", FarmaxProdutoStep.tipoMed("LISTA NEGATIVA"));
        assertEquals("NEUTRA",   FarmaxProdutoStep.tipoMed("LISTA NEUTRO"));
        assertEquals("",         FarmaxProdutoStep.tipoMed("OUTRA COISA"));
        assertEquals("",         FarmaxProdutoStep.tipoMed(null));
    }

    @Test
    void ncm_de_7_digitos_ganha_o_zero_que_faltava() {
        assertEquals("03004090", FarmaxNcmStep.norm("3004090"));      // 7 dígitos -> 8
        assertEquals("30049099", FarmaxNcmStep.norm("3004.90.99"));   // com pontos
        assertEquals("",         FarmaxNcmStep.norm("00000000"));
        assertEquals("",         FarmaxNcmStep.norm("123"));
    }

    @Test
    void cest_de_6_digitos_ganha_o_zero_que_faltava() {
        assertEquals("0100100", FarmaxCestStep.norm("100100"));       // 6 dígitos -> 7
        assertEquals("1300100", FarmaxCestStep.norm("13.001.00"));
        assertEquals("",        FarmaxCestStep.norm("0000000"));
    }

    @Test
    void barra_igual_ao_codigo_interno_e_reconhecida_mesmo_com_zeros() {
        // A CORREÇÃO do script compara os dois sem os zeros à esquerda.
        assertEquals(FarmaxUtil.semZerosAEsquerda("0000012345"),
                     FarmaxUtil.semZerosAEsquerda("12345"));
        assertEquals("0", FarmaxUtil.semZerosAEsquerda("000"));
    }
}
