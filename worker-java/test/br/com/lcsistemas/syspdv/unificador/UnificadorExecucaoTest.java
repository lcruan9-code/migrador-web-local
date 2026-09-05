package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.ResultadoFilial;
import br.com.lcsistemas.syspdv.unificador.modelo.ResultadoUnificacao;
import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O contrato da etapa 2 com a tela, testável sem HTTP e sem Docker. */
class UnificadorExecucaoTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void le_a_alocacao_confirmada_pelo_operador() throws Exception {
        JsonNode corpo = JSON.readTree("{\"jobId\":\"x\",\"filiais\":["
                + "{\"schema\":\"f1\",\"idEmpresa\":2,\"idLocalEstoque\":3,"
                + " \"criarEmpresa\":false,\"criarLocal\":false},"
                + "{\"schema\":\"f2\",\"idEmpresa\":3,\"idLocalEstoque\":null,"
                + " \"criarEmpresa\":true,\"criarLocal\":true}]}");

        List<AlocacaoProposta> a = UnificadorExecucao.lerAlocacao(corpo);

        assertEquals(2, a.size());
        assertEquals("f1", a.get(0).getSchemaFilial());
        assertEquals(2, a.get(0).getIdEmpresa());
        assertEquals(Integer.valueOf(3), a.get(0).getIdLocalEstoque());
        // Local ainda não escolhido chega nulo — o executor cria e devolve o id.
        assertNull(a.get(1).getIdLocalEstoque());
        assertTrue(a.get(1).isCriarEmpresa());
    }

    @Test
    void filial_sem_schema_e_descartada() throws Exception {
        JsonNode corpo = JSON.readTree("{\"filiais\":[{\"idEmpresa\":2}]}");
        assertTrue(UnificadorExecucao.lerAlocacao(corpo).isEmpty());
    }

    @Test
    void dedup_por_nome_vem_ligada_por_padrao() throws Exception {
        assertTrue(UnificadorExecucao.lerDedupPorNome(JSON.readTree("{}")));
        assertTrue(UnificadorExecucao.lerDedupPorNome(
                JSON.readTree("{\"dedupProdutoPorNome\":true}")));
        assertFalse(UnificadorExecucao.lerDedupPorNome(
                JSON.readTree("{\"dedupProdutoPorNome\":false}")));
    }

    @Test
    void escopo_vazio_significa_tudo() throws Exception {
        assertTrue(UnificadorExecucao.lerTabelas(JSON.readTree("{}")).isEmpty());

        Set<String> t = UnificadorExecucao.lerTabelas(
                JSON.readTree("{\"tabelas\":[\"produto\",\" receber \",\"\"]}"));
        assertEquals(2, t.size());
        assertTrue(t.contains("PRODUTO"));
        assertTrue(t.contains("RECEBER"));
    }

    @Test
    void o_resultado_leva_o_arquivo_e_os_numeros_de_cada_step() throws Exception {
        ContagemStep produto = new ContagemStep("Produto");
        produto.inseridos(700);
        produto.detalhe("700 produto(s) novo(s)");

        ContagemStep estoque = new ContagemStep("Estoque");
        estoque.inseridos(2526);

        List<ContagemStep> steps = Arrays.asList(produto, estoque);
        ResultadoFilial f = new ResultadoFilial("f1", "FILIAL.sql", 2, 3, steps,
                new ArrayList<String>());
        ResultadoUnificacao r = new ResultadoUnificacao("job-1", "C:/x/TabelasParaImportacao.sql",
                3_080_000_000L, Arrays.asList(f));

        JsonNode j = JSON.readTree(UnificadorExecucao.montarJson(r));

        assertEquals("CONCLUIDO", j.path("status").asText());
        assertEquals("TabelasParaImportacao.sql", j.path("arquivo").asText());
        // Tamanho maior que 2 GB: precisa caber num long, não num int.
        assertEquals(3_080_000_000L, j.path("tamanhoBytes").asLong());

        JsonNode filial = j.path("filiais").get(0);
        assertEquals(2, filial.path("idEmpresa").asInt());
        assertEquals(3, filial.path("idLocalEstoque").asInt());
        assertEquals(3226, filial.path("totalInserido").asLong());
        assertEquals("Produto", filial.path("steps").get(0).path("step").asText());
        assertEquals(700, filial.path("steps").get(0).path("inseridos").asLong());
    }
}
