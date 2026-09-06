package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;
import br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIf;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Teste de caminho feliz do unificador: sobe o container real via
 * {@link GerenciadorMysqlDump}, restaura matriz + filial e confere a
 * inspeção/alocação/prévia de dedup ponta a ponta.
 *
 * É este teste que teria pego o bug da senha fixa "root": sem ele, o
 * unificador nunca é exercitado de fato — só as peças isoladas com o banco
 * de teste (UNI_TEST_URL), que já usa a senha certa por fora.
 *
 * Só roda com Docker disponível; caso contrário é pulado (nunca falha por
 * ausência de ambiente).
 */
@EnabledIf("br.com.lcsistemas.syspdv.unificador.UnificadorRunnerIntegracaoTest#dockerDisponivel")
class UnificadorRunnerIntegracaoTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final List<Path> arquivosTemporarios = new ArrayList<Path>();

    /** Usado pelo @EnabledIf — log no-op, não queremos poluir a saída do JUnit. */
    static boolean dockerDisponivel() {
        return GerenciadorMysqlDump.dockerDisponivel(msg -> { });
    }

    @AfterEach
    void limparArquivos() throws IOException {
        for (Path p : arquivosTemporarios) {
            Files.deleteIfExists(p);
        }
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.MINUTES)
    void inspeciona_matriz_e_filial_ponta_a_ponta_com_container_real() throws Exception {
        Path matriz = escreverSql("unificador-matriz-", sqlMatriz());
        Path filial = escreverSql("unificador-filial-", sqlFilial());

        List<String> log = new ArrayList<String>();
        LogCallback callback = log::add;

        String json = UnificadorRunner.inspecionar("teste-integ",
                List.of(matriz.toAbsolutePath().toString(), filial.toAbsolutePath().toString()),
                callback);

        JsonNode raiz = JSON.readTree(json);

        assertEquals("aguardando_confirmacao", raiz.path("status").asText());

        JsonNode empresasMatriz = raiz.path("matriz").path("empresas");
        assertEquals(2, empresasMatriz.size());
        assertEquals("EM_USO", empresasMatriz.get(0).path("estado").asText());
        assertEquals(1, empresasMatriz.get(0).path("id").asInt());
        assertEquals("CADASTRADA_VAZIA", empresasMatriz.get(1).path("estado").asText());
        assertEquals(2, empresasMatriz.get(1).path("id").asInt());

        JsonNode alocacao = raiz.path("alocacao");
        assertEquals(1, alocacao.size());
        assertEquals(2, alocacao.get(0).path("idEmpresa").asInt());
        // A armadilha real: o local 2 é da empresa 1 e está inativo. O local ativo
        // da empresa 2 é o id 3 — é ele que a alocação precisa propor, não o 2.
        assertEquals(3, alocacao.get(0).path("idLocalEstoque").asInt());
        assertFalse(alocacao.get(0).path("criarEmpresa").asBoolean());
        assertFalse(alocacao.get(0).path("criarLocal").asBoolean());

        JsonNode filialJson = raiz.path("filiais").get(0);
        JsonNode previa = filialJson.path("previaDedup");
        assertEquals(1, previa.path("produtoPorBarras").asInt());
        assertEquals(1, previa.path("produtoSoPorNome").asInt());
        assertEquals(1, previa.path("produtoNovo").asInt());
        assertEquals(1, previa.path("clientePorDocumento").asInt());
        assertEquals(2, previa.path("clienteNovo").asInt());
        // Fornecedor casa em cascata: documento e, para quem sobrou, NOME. No fixture
        // ACME casa pelo CNPJ e PADRAO casa pelo nome — os dois lados o têm com
        // documento zerado, que nunca serve de chave. Por isso 2 reaproveitados e
        // nenhum novo: é o mesmo resultado que o MapaFornecedorStep produz na
        // execução, e a prévia não pode prometer um cadastro que não vai nascer.
        assertEquals(2, previa.path("fornecedorPorDocumento").asInt());
        assertEquals(0, previa.path("fornecedorNovo").asInt());

        assertEquals(1, previa.path("amostraNome").size());
        assertEquals("SERROTE", previa.path("amostraNome").get(0).path("nomeOrigem").asText());

        // O UnificadorRunner.inspecionar encerra o container no finally — nada de
        // limpeza manual de container aqui. Só apagamos os .sql temporários (@AfterEach).
        assertTrue(log.stream().anyMatch(l -> l.contains("Instância pronta")));
    }

    private Path escreverSql(String prefixo, String conteudo) throws IOException {
        Path p = Files.createTempFile(prefixo, ".sql");
        Files.write(p, conteudo.getBytes(StandardCharsets.UTF_8));
        arquivosTemporarios.add(p);
        return p;
    }

    /**
     * Cenário matriz: empresa 1 com movimento, empresa 2 cadastrada e vazia.
     * localestoque: id 1 (empresa 1, ativo), id 2 (empresa 1, INATIVO),
     * id 3 (empresa 2, ativo) — a armadilha que o AlocadorEmpresa precisa evitar.
     */
    private static String sqlMatriz() {
        return String.join("\n",
            "CREATE TABLE empresa (id INT PRIMARY KEY, razao_social VARCHAR(100), cnpj VARCHAR(20));",
            "INSERT INTO empresa VALUES (1,'MATRIZ LTDA','11.111.111/0001-11');",
            "INSERT INTO empresa VALUES (2,'FILIAL CADASTRADA LTDA','11.111.111/0002-92');",

            "CREATE TABLE localestoque (id INT PRIMARY KEY, id_empresa INT, nome VARCHAR(50), ativo TINYINT);",
            "INSERT INTO localestoque VALUES (1,1,'LOJA MATRIZ',1);",
            "INSERT INTO localestoque VALUES (2,1,'DEPOSITO MATRIZ',0);",
            "INSERT INTO localestoque VALUES (3,2,'LOJA EMPRESA 2',1);",

            "CREATE TABLE produto (id INT PRIMARY KEY, id_empresa INT, codigo_barras VARCHAR(20), nome VARCHAR(250));",
            "INSERT INTO produto VALUES (1,1,'7891','MARTELO'),(2,1,'','SERROTE'),(3,1,'7893','ALICATE');",

            "CREATE TABLE estoquesaldo (id INT PRIMARY KEY, id_empresa INT);",
            "INSERT INTO estoquesaldo VALUES (1,1),(2,1);",

            "CREATE TABLE receber (id INT PRIMARY KEY, id_empresa INT);",
            "INSERT INTO receber VALUES (1,1);",

            "CREATE TABLE pagar (id INT PRIMARY KEY, id_empresa INT);",
            "CREATE TABLE venda (id INT PRIMARY KEY, id_empresa INT);",

            "CREATE TABLE cliente (id INT PRIMARY KEY, cpf_cnpj VARCHAR(20), nome VARCHAR(100));",
            "INSERT INTO cliente VALUES (1,'00000000000','CLIENTE FINAL'),(2,'00051010267','JOAO');",

            "CREATE TABLE fornecedor (id INT PRIMARY KEY, cnpj_cpf VARCHAR(20), nome VARCHAR(100));",
            "INSERT INTO fornecedor VALUES (1,'00.000.000/0000-00','PADRAO'),(2,'16.595.887/0001-48','ACME');"
        );
    }

    /**
     * Cenário filial: empresa 1 com produtos onde um casa por código de barras
     * com a matriz (MARTELO), um casa só por nome (SERROTE) e um é novo
     * (FURADEIRA). Cliente/fornecedor seguem o mesmo padrão do
     * PreviaDedupCalculadorTest.
     */
    private static String sqlFilial() {
        return String.join("\n",
            "CREATE TABLE empresa (id INT PRIMARY KEY, razao_social VARCHAR(100), cnpj VARCHAR(20));",
            "INSERT INTO empresa VALUES (1,'FILIAL LTDA','22.222.222/0001-22');",

            "CREATE TABLE localestoque (id INT PRIMARY KEY, id_empresa INT, nome VARCHAR(50), ativo TINYINT);",
            "INSERT INTO localestoque VALUES (1,1,'LOJA FILIAL',1);",

            "CREATE TABLE produto (id INT PRIMARY KEY, id_empresa INT, codigo_barras VARCHAR(20), nome VARCHAR(250));",
            "INSERT INTO produto VALUES (10,1,'7891','MARTELO CABO MADEIRA'),(11,1,'','SERROTE'),(12,1,'','FURADEIRA');",

            "CREATE TABLE estoquesaldo (id INT PRIMARY KEY, id_empresa INT);",
            "INSERT INTO estoquesaldo VALUES (10,1);",

            "CREATE TABLE receber (id INT PRIMARY KEY, id_empresa INT);",
            "CREATE TABLE pagar (id INT PRIMARY KEY, id_empresa INT);",
            "CREATE TABLE venda (id INT PRIMARY KEY, id_empresa INT);",

            "CREATE TABLE cliente (id INT PRIMARY KEY, cpf_cnpj VARCHAR(20), nome VARCHAR(100));",
            "INSERT INTO cliente VALUES (10,'00000000000','SAIDAS'),(11,'00051010267','JOAO'),(12,'11144477735','MARIA');",

            "CREATE TABLE fornecedor (id INT PRIMARY KEY, cnpj_cpf VARCHAR(20), nome VARCHAR(100));",
            "INSERT INTO fornecedor VALUES (10,'00.000.000/0000-00','PADRAO'),(11,'16.595.887/0001-48','ACME');"
        );
    }
}
