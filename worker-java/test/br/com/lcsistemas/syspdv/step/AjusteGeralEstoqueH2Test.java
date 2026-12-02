package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As três tabelas de movimento de estoque, pelo caminho SQL de produção.
 *
 * <p>O {@code popularEstoque()} enche {@code ajusteestoque}, {@code estoque} e
 * {@code estoquesaldo} a partir da {@code produto}. As duas primeiras são encadeadas: a
 * {@code estoque} é populada com {@code SELECT ... FROM ajusteestoque}.
 *
 * <p><b>O defeito que este teste existe para travar</b> (medido em 27/11/2026): o INSERT da
 * {@code ajusteestoque} montava a data com
 * {@code CONCAT(DATE(NOW()),' ',TIME(NOW()))}. {@code DATE()} existe no H2, mas {@code TIME()}
 * <b>não</b> — {@code Function "time" not found}. Como o INSERT sai por {@code execIgnore}, ele
 * morria calado e a {@code ajusteestoque} ficava <b>vazia</b>. E aí vem a parte que esconde o
 * defeito de vez: o INSERT da {@code estoque} lê da {@code ajusteestoque}, então ele
 * <b>sucede com zero linhas</b> — sem exceção, sem log, sem nada. Só a {@code estoquesaldo},
 * que usa {@code NOW()} puro, continuava enchendo.
 *
 * <p>Resultado prático: em toda migração entregue até aqui, o saldo de estoque existia e o
 * <b>movimento</b> não.
 *
 * <p>É por isso que o teste confere <b>contagem</b>, e não só "rodou sem erro": um INSERT que
 * insere zero linhas é exatamente o sintoma, e passa em qualquer asserção mais fraca.
 */
class AjusteGeralEstoqueH2Test {

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:estoqueajuste;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
            // tipos iguais aos do banco_novo.sql — `data_hora` e' DATETIME nas duas
            s.execute("CREATE TABLE lc_sistemas.produto ("
                + "id INT PRIMARY KEY, estoque DECIMAL(14,3), tipo_produto VARCHAR(20), id_empresa INT)");
            s.execute("CREATE TABLE lc_sistemas.ajusteestoque ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, id_empresa INT, id_localestoque INT, "
                + "id_naturezaoperacao INT, id_usuario INT, id_produto INT, id_lote INT, "
                + "estoque_desejado DECIMAL(14,3), estoque_antigo DECIMAL(14,3), diferenca DECIMAL(14,3), "
                + "data_hora DATETIME DEFAULT NULL, obs VARCHAR(50), status VARCHAR(5))");
            s.execute("CREATE TABLE lc_sistemas.estoque ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, id_empresa INT, id_localestoque INT, "
                + "id_naturezaoperacao INT, id_controle INT, id_produto INT, id_lote INT, "
                + "quantidade DECIMAL(14,3), data_hora DATETIME NOT NULL, operacao VARCHAR(2), "
                + "tipo VARCHAR(4), descricao_tipo VARCHAR(50), descricao VARCHAR(50))");
            s.execute("CREATE TABLE lc_sistemas.estoquesaldo ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, id_empresa INT, id_produto INT, "
                + "id_localestoque INT, quantidade DECIMAL(14,3), datahora_alteracao DATETIME)");
        }
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    @BeforeEach
    void semeiaProdutos() throws Exception {
        try (Statement s = h2.createStatement()) {
            for (String t : new String[]{ "produto", "ajusteestoque", "estoque", "estoquesaldo" }) {
                s.execute("DELETE FROM lc_sistemas." + t);
            }
            // 4 com estoque positivo e que sao PRODUTO: so' esses entram
            s.execute("INSERT INTO lc_sistemas.produto VALUES (1, 10.000, 'PRODUTO', 1)");
            s.execute("INSERT INTO lc_sistemas.produto VALUES (2,  2.500, 'PRODUTO', 1)");
            s.execute("INSERT INTO lc_sistemas.produto VALUES (3,  0.250, 'PRODUTO', 1)");
            s.execute("INSERT INTO lc_sistemas.produto VALUES (4,  1.000, 'PRODUTO', 1)");
            // ficam de fora: estoque zerado, estoque negativo e tipo SERVICO
            s.execute("INSERT INTO lc_sistemas.produto VALUES (5,  0.000, 'PRODUTO', 1)");
            s.execute("INSERT INTO lc_sistemas.produto VALUES (6, -3.000, 'PRODUTO', 1)");
            s.execute("INSERT INTO lc_sistemas.produto VALUES (7,  5.000, 'SERVICO', 1)");
        }
    }

    private static int contar(String tabela) throws Exception {
        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery("SELECT COUNT(*) FROM lc_sistemas." + tabela)) {
            r.next();
            return r.getInt(1);
        }
    }

    private static String umaData(String tabela, String coluna) throws Exception {
        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT " + coluna + " FROM lc_sistemas." + tabela + " ORDER BY id LIMIT 1")) {
            return r.next() ? r.getString(1) : null;
        }
    }

    // =========================================================================

    /**
     * <b>A trava.</b> As três tabelas têm de receber uma linha por produto elegível. Com
     * {@code TIME(NOW())} este teste falha em {@code ajusteestoque} (0) e em {@code estoque}
     * (0, e sem erro nenhum) — e passa em {@code estoquesaldo}, que é justamente o motivo de
     * o defeito ter sobrevivido tanto tempo.
     */
    @Test
    void as_tres_tabelas_de_estoque_sao_populadas() throws Exception {
        new AjusteGeralStep().popularEstoque(h2);

        assertEquals(4, contar("ajusteestoque"), "ajusteestoque ficou vazia — o INSERT morreu no execIgnore");
        assertEquals(4, contar("estoque"),       "estoque ficou vazia — ela e' populada a partir da ajusteestoque");
        assertEquals(4, contar("estoquesaldo"),  "estoquesaldo ficou vazia");
    }

    /**
     * O encadeamento {@code ajusteestoque} → {@code estoque} é o ponto cego: um INSERT que lê
     * de uma tabela vazia <b>sucede</b>. Este teste confere que a {@code estoque} herdou de
     * fato os dados, e não que o comando "não deu erro".
     */
    @Test
    void a_estoque_herda_a_data_e_a_quantidade_da_ajusteestoque() throws Exception {
        new AjusteGeralStep().popularEstoque(h2);

        assertEquals(umaData("ajusteestoque", "data_hora"), umaData("estoque", "data_hora"),
            "a estoque nao herdou a data_hora da ajusteestoque");

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT SUM(quantidade) FROM lc_sistemas.estoque")) {
            r.next();
            assertEquals(0, r.getBigDecimal(1).compareTo(new java.math.BigDecimal("13.750")),
                "a soma movimentada nao bate com o estoque dos produtos elegiveis");
        }
    }

    /** Produto sem estoque, com estoque negativo ou que não é PRODUTO fica de fora. */
    @Test
    void so_entram_produtos_elegiveis() throws Exception {
        new AjusteGeralStep().popularEstoque(h2);

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT id_produto FROM lc_sistemas.ajusteestoque ORDER BY id_produto")) {
            StringBuilder ids = new StringBuilder();
            while (r.next()) ids.append(r.getInt(1)).append(",");
            assertEquals("1,2,3,4,", ids.toString(),
                "entrou produto que nao devia, ou faltou algum");
        }
    }

    /**
     * O carimbo é o do {@code nowTs()} — {@code yyyy-MM-dd HH:mm:ss}, igual ao que o
     * {@code popularEstoqueMem} grava. É essa paridade entre os dois caminhos que o teste
     * prende; se alguém trocar por {@code NOW()}, o H2 passa a gravar microssegundos
     * ({@code 2026-11-27 10:07:21.197188}) e os dois caminhos divergem dentro do H2.
     *
     * <p>Para o {@code .sql} exportado isso daria no mesmo: o {@code SqlFileWriter} formata
     * toda {@code java.util.Date} como {@code yyyy-MM-dd HH:mm:ss}. Ou seja, a fração <b>não</b>
     * chegaria ao MySQL do cliente — o motivo de montar a data no Java é tirar a função de
     * dialeto do SQL, não a fração.
     */
    @Test
    void a_data_nao_tem_fracao_de_segundo() throws Exception {
        new AjusteGeralStep().popularEstoque(h2);

        String d = umaData("ajusteestoque", "data_hora");
        // sem esta primeira asserção, a tabela vazia faz o teste acusar "fracao de segundo:
        // null" — mensagem que aponta para o defeito errado.
        assertTrue(d != null, "ajusteestoque ficou vazia: nao ha data para conferir");
        assertTrue(!d.contains("."),
            "data_hora veio com fracao de segundo, que o MySQL 5.5 nao guarda: " + d);
        assertTrue(d.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"),
            "data_hora fora do formato yyyy-MM-dd HH:mm:ss: " + d);
    }

    /** Rodar duas vezes não duplica: cada INSERT é precedido de um DELETE. */
    @Test
    void rodar_duas_vezes_nao_duplica() throws Exception {
        new AjusteGeralStep().popularEstoque(h2);
        new AjusteGeralStep().popularEstoque(h2);

        assertEquals(4, contar("ajusteestoque"));
        assertEquals(4, contar("estoque"));
        assertEquals(4, contar("estoquesaldo"));
    }

    /**
     * <b>A trava que cobre as cópias.</b> O mesmo {@code popularEstoque} existe copiado em
     * seis pacotes (syspdv, o seu AjusteEstoqueStep, excel, host_hotline × 2, gdoor). Um teste
     * que exercita só o do syspdv deixaria os outros cinco livres para regredir.
     *
     * <p>Varre o fonte atrás de {@code TIME(...)} em SQL, ignorando comentário. Se a pasta
     * {@code src} não estiver ao alcance, o teste se desmarca em vez de dar falso verde.
     */
    @Test
    void nenhum_fonte_usa_a_funcao_TIME_do_MySQL() throws Exception {
        java.nio.file.Path src = java.nio.file.Paths.get("src");
        org.junit.jupiter.api.Assumptions.assumeTrue(java.nio.file.Files.isDirectory(src),
            "pasta src/ fora de alcance — varredura nao executada");

        java.util.regex.Pattern time = java.util.regex.Pattern.compile("\\bTIME\\s*\\(");
        java.util.List<String> achados = new java.util.ArrayList<>();

        try (java.util.stream.Stream<java.nio.file.Path> fontes = java.nio.file.Files.walk(src)) {
            for (java.nio.file.Path f : fontes
                    .filter(p -> p.toString().endsWith(".java"))
                    .collect(java.util.stream.Collectors.toList())) {
                java.util.List<String> linhas =
                    java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8);
                for (int i = 0; i < linhas.size(); i++) {
                    String linha = linhas.get(i).trim();
                    if (linha.startsWith("//") || linha.startsWith("*") || linha.startsWith("/*")) continue;
                    if (time.matcher(linha).find()) achados.add(f + ":" + (i + 1));
                }
            }
        }

        assertTrue(achados.isEmpty(),
            "TIME() nao existe no H2 e o INSERT morre calado no execIgnore — "
            + "monte a data no Java (nowTs()). Encontrado em: " + achados);
    }

    /**
     * <b>O tipo do movimento e' {@code AEC}, nao {@code AE}.</b> Medido em 02/12/2026 na
     * base de um cliente ja' em producao: os 311 ajustes que o proprio LC gravou estao
     * todos com {@code estoque.tipo = 'AEC'} — nao existe uma unica linha com
     * {@code 'AE'} em nenhuma base da LC. O worker gravava {@code 'AE'} desde sempre, e
     * ninguem notou porque o saldo fecha igual: o {@code tipo} so' muda como o LC rotula
     * o lancamento nas telas e no kardex. A {@code ajusteestoque.status} ja' era
     * {@code 'AEC'} e continua.
     */
    @Test
    void o_movimento_sai_com_tipo_AEC() throws Exception {
        new AjusteGeralStep().popularEstoque(h2);

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT DISTINCT tipo FROM lc_sistemas.estoque")) {
            assertTrue(r.next(), "estoque ficou vazia");
            assertEquals("AEC", r.getString(1),
                "o LC usa AEC no estoque.tipo; AE nao aparece em base nenhuma dele");
            assertTrue(!r.next(), "saiu mais de um tipo na estoque");
        }
        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT DISTINCT status FROM lc_sistemas.ajusteestoque")) {
            assertTrue(r.next(), "ajusteestoque ficou vazia");
            assertEquals("AEC", r.getString(1), "a ajusteestoque.status tem de continuar AEC");
        }
    }

    /**
     * Guarda para a arvore toda: ninguem pode reintroduzir {@code 'AE'} como tipo de
     * movimento de ajuste. Varre a {@code src/} inteira, como o teste do {@code TIME()}.
     */
    @Test
    void nenhum_step_grava_o_tipo_AE() throws Exception {
        java.nio.file.Path src = java.nio.file.Paths.get("src");
        if (!java.nio.file.Files.isDirectory(src)) src = java.nio.file.Paths.get("worker-java", "src");
        org.junit.jupiter.api.Assumptions.assumeTrue(java.nio.file.Files.isDirectory(src),
            "pasta src/ fora de alcance — varredura nao executada");

        java.util.regex.Pattern ae = java.util.regex.Pattern.compile("'AE'|\"AE\"");
        java.util.List<String> achados = new java.util.ArrayList<>();

        try (java.util.stream.Stream<java.nio.file.Path> fontes = java.nio.file.Files.walk(src)) {
            for (java.nio.file.Path f : fontes
                    .filter(p -> p.toString().endsWith(".java"))
                    .collect(java.util.stream.Collectors.toList())) {
                java.util.List<String> linhas =
                    java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8);
                for (int i = 0; i < linhas.size(); i++) {
                    String linha = linhas.get(i).trim();
                    if (linha.startsWith("//") || linha.startsWith("*") || linha.startsWith("/*")) continue;
                    if (ae.matcher(linha).find()) achados.add(f + ":" + (i + 1));
                }
            }
        }

        assertTrue(achados.isEmpty(),
            "o tipo do movimento de ajuste e' AEC, que e' o que o LC usa. Encontrado AE em: "
            + achados);
    }
}
