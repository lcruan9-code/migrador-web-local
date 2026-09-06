package br.com.lcsistemas.syspdv.extracao;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExtracaoExecutorTest {

    @Test
    void entrega_as_dezoito_tabelas_combinadas_com_o_setor() {
        List<String> t = ExtracaoExecutor.TABELAS_ENTREGA;
        assertEquals(18, t.size());
        for (String esperada : new String[]{
                "produto","unidade","categoria","subcategoria","fabricante",
                "cst","ncm","cest","grupotributacao","fornecedor","cliente",
                "ajusteestoque","estoquesaldo","estoque","receber","pagar",
                "usuario","funcao" }) {
            assertTrue(t.contains(esperada), "faltou " + esperada);
        }
    }

    @Test
    void os_steps_rodam_na_ordem_do_gabarito() {
        List<String> nomes = ExtracaoExecutor.nomesDosSteps();
        assertEquals(java.util.Arrays.asList(
                "Preparo", "Estoque", "Receber", "Pagar", "Tributacao", "Conferencia"), nomes);
    }
}
