package br.com.lcsistemas.syspdv.sysloja.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As regras do SYS LOJA que não dependem de banco: a escada de CST/CFOP (o script só escreveu
 * o ramo SIMPLES), a escolha da barra quando o produto tem várias, e o código de balança.
 */
class SyslojaProdutoStepTest {

    /** ids fictícios, só para provar QUAL código foi escolhido. */
    private static Map<String, Integer> tabelaB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 101); m.put("300", 103); m.put("400", 104); m.put("500", 105);
        m.put("202", 106); m.put("900", 107);
        return m;
    }

    private static Map<String, Integer> tabelaA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("41", 2); m.put("60", 3); m.put("20", 4);
        return m;
    }

    @Test
    void simples_sem_csosn_na_origem_cai_no_102() {
        // A base de referência tem CSOSimples NULL em todos os 2.314 produtos.
        Map<String, Integer> b = tabelaB();
        assertEquals(101, SyslojaProdutoStep.resolverSimples(null, b)[0]);
        assertEquals(101, SyslojaProdutoStep.resolverSimples("", b)[0]);
        assertEquals(101, SyslojaProdutoStep.resolverSimples("0", b)[0]);
        assertEquals(101, SyslojaProdutoStep.resolverSimples("0.000", b)[0]);
    }

    @Test
    void simples_traduz_a_escada_do_script() {
        Map<String, Integer> b = tabelaB();
        assertEquals(103, SyslojaProdutoStep.resolverSimples("30", b)[0]);   // 30  -> 300
        assertEquals(104, SyslojaProdutoStep.resolverSimples("41", b)[0]);   // 41  -> 400
        assertEquals(105, SyslojaProdutoStep.resolverSimples("60", b)[0]);   // 60  -> 500
        assertEquals(106, SyslojaProdutoStep.resolverSimples("202", b)[0]);  // resto: o próprio
    }

    @Test
    void simples_com_csosn_desconhecido_volta_para_o_102() {
        assertEquals(101, SyslojaProdutoStep.resolverSimples("777", tabelaB())[0]);
    }

    @Test
    void cfop_de_st_so_vale_para_substituicao_tributaria() {
        Map<String, Integer> b = tabelaB();
        assertEquals(355, SyslojaProdutoStep.resolverSimples("60", b)[1]);   // vira 500 = ST
        assertEquals(289, SyslojaProdutoStep.resolverSimples("102", b)[1]);
        assertEquals(355, SyslojaProdutoStep.resolverNormal("500", tabelaA())[1]); // vira 60 = ST
        assertEquals(289, SyslojaProdutoStep.resolverNormal("00", tabelaA())[1]);
    }

    @Test
    void normal_usa_a_tabela_A_e_cai_no_00_quando_nao_conhece() {
        Map<String, Integer> a = tabelaA();
        assertEquals(1, SyslojaProdutoStep.resolverNormal(null, a)[0]);
        assertEquals(2, SyslojaProdutoStep.resolverNormal("400", a)[0]);   // 400 -> 41
        assertEquals(3, SyslojaProdutoStep.resolverNormal("500", a)[0]);   // 500 -> 60
        assertEquals(1, SyslojaProdutoStep.resolverNormal("102", a)[0]);   // 102 -> 00
        assertEquals(1, SyslojaProdutoStep.resolverNormal("777", a)[0]);
    }

    @Test
    void cst_de_tres_digitos_e_lido_como_origem_mais_cst() {
        // '041' = origem 0 + CST 41 — sem isso o produto cairia no 00 por engano.
        assertEquals(2, SyslojaProdutoStep.resolverNormal("041", tabelaA())[0]);
        assertEquals(4, SyslojaProdutoStep.resolverNormal("020", tabelaA())[0]);
    }

    @Test
    void normalizar_tira_decimal_zeros_a_esquerda_e_lixo() {
        assertEquals("",    SyslojaProdutoStep.normalizar("0.000"));
        assertEquals("",    SyslojaProdutoStep.normalizar("000"));
        assertEquals("60",  SyslojaProdutoStep.normalizar("060"));
        assertEquals("102", SyslojaProdutoStep.normalizar(" 102 "));
        assertEquals("41",  SyslojaProdutoStep.normalizar("41,00"));
    }

    @Test
    void barra_de_melhor_formato_ganha() {
        // EAN-13 na frente de tudo; texto com letra perde para qualquer numérica.
        assertEquals(true, SyslojaProdutoStep.pontuar("7896557308187")
                         > SyslojaProdutoStep.pontuar("78965573081874"));
        assertEquals(true, SyslojaProdutoStep.pontuar("12345678")
                         > SyslojaProdutoStep.pontuar("ABC123"));
        assertEquals(true, SyslojaProdutoStep.pontuar("123456789012")
                         > SyslojaProdutoStep.pontuar("12345678"));
        assertEquals(-1, SyslojaProdutoStep.pontuar(""));
    }

    @Test
    void codigo_de_balanca_tem_seis_digitos() {
        assertEquals("000042", SyslojaProdutoStep.zeros("42", 6));
        assertEquals("123456", SyslojaProdutoStep.zeros("123456", 6));
        assertEquals("1234567", SyslojaProdutoStep.zeros("1234567", 6));  // não corta
    }

    @Test
    void ncm_e_cest_so_valem_no_tamanho_certo() {
        assertEquals("12345678", SyslojaNcmStep.norm("1234.56.78"));
        assertEquals("", SyslojaNcmStep.norm("00000000"));
        assertEquals("", SyslojaNcmStep.norm("123456"));
        assertEquals("1234567", SyslojaCestStep.norm("12.345.67"));
        assertEquals("", SyslojaCestStep.norm("0000000"));
    }
}
