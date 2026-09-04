package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;
import br.com.lcsistemas.syspdv.unificador.modelo.ParDedup;
import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnificadorInspecaoTest {

    private static DumpInspecionado matriz() {
        return new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "MDV COMERCIAL LTDA", "16.595.887/0001-48",
                                47980, 23510, 509293, 4775, 100000),
                        new EmpresaEncontrada(2, "MDV COMERCIAL LTDA", "16.595.887/0002-29",
                                0, 0, 0, 0, 0)),
                Arrays.asList(
                        new LocalEstoqueEncontrado(1, 1, "LOJA", true),
                        new LocalEstoqueEncontrado(2, 1, "FILIAL", false),
                        new LocalEstoqueEncontrado(3, 2, "LOJA", true)));
    }

    private static DumpInspecionado filial() {
        return filial("f1");
    }

    private static DumpInspecionado filial(String schema) {
        return new DumpInspecionado("filial", schema, "loja2.sql",
                Collections.singletonList(
                        new EmpresaEncontrada(1, "LOJA 2", "16.595.887/0003-00",
                                2681, 2670, 2045, 182, 5000)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));
    }

    private static PreviaDedup previa() {
        return new PreviaDedup(1663, 317, 701, 67, 15, 29, 28,
                Collections.singletonList(new ParDedup("nome", 11, "SERROTE", 2)));
    }

    private static JsonNode montar() throws Exception {
        List<DumpInspecionado> filiais  = Collections.singletonList(filial());
        List<AlocacaoProposta> alocacao = AlocadorEmpresa.propor(matriz(), filiais);
        String json = UnificadorInspecao.montarJson("abc12345", matriz(), filiais,
                Collections.singletonList(previa()), alocacao);
        return new ObjectMapper().readTree(json);
    }

    @Test
    void json_traz_job_e_status_aguardando() throws Exception {
        JsonNode raiz = montar();
        assertEquals("abc12345", raiz.get("jobId").asText());
        assertEquals("aguardando_confirmacao", raiz.get("status").asText());
    }

    @Test
    void json_classifica_as_empresas_da_matriz() throws Exception {
        JsonNode empresas = montar().get("matriz").get("empresas");

        assertEquals(2, empresas.size());
        assertEquals("EM_USO", empresas.get(0).get("estado").asText());
        assertEquals(685558, empresas.get(0).get("totalMovimento").asLong());
        assertEquals("CADASTRADA_VAZIA", empresas.get(1).get("estado").asText());
    }

    @Test
    void json_propoe_empresa_dois_com_o_local_tres() throws Exception {
        JsonNode a = montar().get("alocacao").get(0);

        assertEquals("f1", a.get("schemaFilial").asText());
        assertEquals(2, a.get("idEmpresa").asInt());
        assertEquals(3, a.get("idLocalEstoque").asInt());
        assertFalse(a.get("criarEmpresa").asBoolean());
        assertFalse(a.get("criarLocal").asBoolean());
    }

    @Test
    void json_traz_idlocalestoque_nulo_explicito_quando_o_local_sera_criado() throws Exception {
        List<DumpInspecionado> filiais = Arrays.asList(filial(), filial("f2"));
        List<AlocacaoProposta> alocacao = AlocadorEmpresa.propor(matriz(), filiais);
        String json = UnificadorInspecao.montarJson("abc12345", matriz(), filiais,
                Arrays.asList(previa(), previa()), alocacao);
        JsonNode segunda = new ObjectMapper().readTree(json).get("alocacao").get(1);

        assertTrue(segunda.has("idLocalEstoque"));
        assertTrue(segunda.get("idLocalEstoque").isNull());
        assertTrue(segunda.get("criarLocal").asBoolean());
        assertTrue(segunda.get("criarEmpresa").asBoolean());
    }

    @Test
    void json_traz_a_previa_de_dedup_da_filial() throws Exception {
        JsonNode p = montar().get("filiais").get(0).get("previaDedup");

        assertEquals(1663, p.get("produtoPorBarras").asLong());
        assertEquals(317,  p.get("produtoSoPorNome").asLong());
        assertEquals(701,  p.get("produtoNovo").asLong());
        assertEquals("SERROTE", p.get("amostraNome").get(0).get("nomeOrigem").asText());
    }

    @Test
    void json_lista_os_locais_de_estoque_com_ativo() throws Exception {
        JsonNode locais = montar().get("matriz").get("locaisEstoque");

        assertEquals(3, locais.size());
        assertTrue(locais.get(0).get("ativo").asBoolean());
        assertFalse(locais.get(1).get("ativo").asBoolean());
        assertEquals(2, locais.get(2).get("idEmpresa").asInt());
    }
}
