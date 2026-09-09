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
        // Nivelamento vem primeiro de proposito: ele acerta o schema do backup com a versao
        // atual antes de qualquer step tocar em dado. Um backup de versao antiga sem ele mata
        // um step la na frente por coluna inexistente (foi o caso do FELY MOTOS, 09/09/2026:
        // "Unknown column id_naturezaoperacao" no Estoque).
        assertEquals(java.util.Arrays.asList(
                "Nivelamento", "Preparo", "Estoque", "Receber", "Pagar", "Tributacao",
                "Conferencia"), nomes);
    }
}
