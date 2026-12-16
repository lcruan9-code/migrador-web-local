package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A cascata de realocação do código de barras, pelo caminho <b>SQL</b> de produção.
 *
 * <p>O {@link AjusteGeralStep} tira da coluna {@code codigo_barras} toda barra que não
 * escaneia e a guarda em outro lugar, em três degraus: {@code codigo} se estiver vazio,
 * senão {@code referencia} se estiver vazia, senão {@code observacoes}. O
 * {@code AjusteGeralGtinTest} cobre o caminho em memória; este cobre o SQL, que é o que
 * roda na maioria das migrações.
 *
 * <p><b>O defeito que este teste existe para travar</b> (medido em 27/11/2026): o terceiro
 * degrau montava {@code CONCAT(..., CHAR(13,10), ...)}. {@code CHAR} com dois argumentos é
 * sintaxe do MySQL; o destino real do worker é <b>H2 em modo MySQL</b>
 * (ver {@code docs/CONTRATO_MIGRACAO.md} §1), onde {@code CHAR} aceita um só argumento e o
 * comando é erro de sintaxe. Como o UPDATE sai por {@code execIgnore}, a falha morria calada:
 * o produto ficava com a barra inválida em {@code codigo_barras} e <b>nada</b> era escrito em
 * {@code observacoes}. No SYS ALA foram 103 produtos de 35.619; nos outros sistemas não foi
 * medido.
 *
 * <p>A lição que generaliza, e o motivo de este arquivo existir:
 * <b>{@code execIgnore} + função de dialeto = defeito invisível.</b> Só um teste contra o H2
 * de verdade pega — build verde não pega, e o log fica em {@code FINE}.
 */
class AjusteGeralGtinH2Test {

    /** 7 dígitos: comprimento que nenhum símbolo GS1 tem, logo não escaneia. */
    private static final String NAO_ESCANEIA = "7891234";
    /** GTIN-13 com dígito verificador correto. */
    private static final String ESCANEIA = "7891910000197";

    /**
     * Passa em digitos, comprimento e digito verificador, mas o prefixo 692 NAO esta na
     * lista do LC: o Util.ValidacaoGTIN do PI.jar recusa este codigo ao salvar o produto,
     * com "Codigo de barras (Gtin) invalido". Por isso ele tem de SAIR do campo na
     * migracao — era o retorno que o suporte recebia (caso do Ruan, 16/12/2026).
     */
    private static final String PREFIXO_RECUSADO = "6923561501028";

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:gtinajuste;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
            s.execute("CREATE TABLE produto ("
                + "id INT PRIMARY KEY, codigo VARCHAR(50), referencia VARCHAR(50), "
                + "codigo_barras VARCHAR(50), observacoes VARCHAR(500))");
        }
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    @BeforeEach
    void limpar() throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute("DELETE FROM lc_sistemas.produto");
        }
    }

    // =========================================================================
    //  apoio
    // =========================================================================

    private static void inserir(int id, String codigo, String referencia,
                                String barras, String observacoes) throws Exception {
        try (PreparedStatement p = h2.prepareStatement(
                "INSERT INTO lc_sistemas.produto(id, codigo, referencia, codigo_barras, observacoes) "
                + "VALUES (?,?,?,?,?)")) {
            p.setInt(1, id);
            p.setString(2, codigo);
            p.setString(3, referencia);
            p.setString(4, barras);
            p.setString(5, observacoes);
            p.executeUpdate();
        }
    }

    /** Roda o método de produção, não uma cópia dele. */
    private static void rodarCascata() {
        new AjusteGeralStep().corrigirGtinSql(h2, "lc_sistemas.produto");
    }

    private static String[] ler(int id) throws Exception {
        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT codigo, referencia, codigo_barras, observacoes "
                 + "FROM lc_sistemas.produto WHERE id = " + id)) {
            if (!r.next()) return null;
            return new String[]{ r.getString(1), r.getString(2), r.getString(3), r.getString(4) };
        }
    }

    // =========================================================================
    //  o degrau que estava morto
    // =========================================================================

    /**
     * <b>A trava.</b> Com {@code codigo} e {@code referencia} já ocupados, a barra que não
     * escaneia tem de sair do campo e ir para a observação. Com {@code CHAR(13,10)} este
     * teste falha nas duas pontas: a barra continua em {@code codigo_barras} e
     * {@code observacoes} fica nula.
     */
    @Test
    void barra_que_nao_escaneia_com_codigo_e_referencia_ocupados_vai_para_observacoes() throws Exception {
        inserir(1, "C1", "R1", NAO_ESCANEIA, null);

        rodarCascata();

        String[] p = ler(1);
        assertEquals("", p[2], "a barra invalida tinha de sair de codigo_barras");
        assertTrue(p[3] != null && p[3].contains("CODIGO MIGRADO: (" + NAO_ESCANEIA + ")"),
            "a barra tinha de ser registrada em observacoes, e veio: " + p[3]);
        assertEquals("C1", p[0], "o codigo nao podia ser tocado");
        assertEquals("R1", p[1], "a referencia nao podia ser tocada");
    }

    /** A observação que já existia não pode ser apagada — o texto é anexado depois dela. */
    @Test
    void observacao_anterior_e_preservada() throws Exception {
        inserir(1, "C1", "R1", NAO_ESCANEIA, "PRODUTO AVARIADO");

        rodarCascata();

        String obs = ler(1)[3];
        assertTrue(obs.startsWith("PRODUTO AVARIADO"),
            "a observacao anterior sumiu, e veio: " + obs);
        assertTrue(obs.contains("CODIGO MIGRADO: (" + NAO_ESCANEIA + ")"),
            "a barra nao foi anexada, e veio: " + obs);
    }

    /**
     * O separador é CRLF de verdade, como no caminho em memória — e não a palavra literal
     * {@code CHAR(13)} nem um espaço. É o que o LC espera ao exibir a observação.
     */
    @Test
    void o_separador_e_crlf_de_verdade() throws Exception {
        inserir(1, "C1", "R1", NAO_ESCANEIA, "ANTES");

        rodarCascata();

        assertEquals("ANTES\r\nCODIGO MIGRADO: (" + NAO_ESCANEIA + ")", ler(1)[3]);
    }

    // =========================================================================
    //  os degraus que já funcionavam — não podem regredir
    // =========================================================================

    @Test
    void com_codigo_vazio_a_barra_vai_para_o_codigo() throws Exception {
        inserir(1, "", "R1", NAO_ESCANEIA, null);

        rodarCascata();

        String[] p = ler(1);
        assertEquals(NAO_ESCANEIA, p[0]);
        assertEquals("", p[2]);
    }

    @Test
    void com_referencia_vazia_a_barra_vai_para_a_referencia() throws Exception {
        inserir(1, "C1", "", NAO_ESCANEIA, null);

        rodarCascata();

        String[] p = ler(1);
        assertEquals(NAO_ESCANEIA, p[1]);
        assertEquals("", p[2]);
    }

    /** Barra que escaneia fica onde está — a cascata não pode mexer em quem está certo. */
    @Test
    void barra_que_escaneia_nao_e_tocada() throws Exception {
        inserir(1, "C1", "R1", ESCANEIA, null);

        rodarCascata();

        String[] p = ler(1);
        assertEquals(ESCANEIA, p[2], "a barra valida foi movida");
        assertEquals(null, p[3], "nao podia ter escrito observacao");
    }

    // =========================================================================
    //  propriedades da cascata
    // =========================================================================

    /**
     * Rodar duas vezes não pode duplicar o texto: na segunda passada a barra já saiu do
     * campo, então não há nada a realocar.
     */
    @Test
    void rodar_duas_vezes_nao_duplica() throws Exception {
        inserir(1, "C1", "R1", NAO_ESCANEIA, null);

        rodarCascata();
        String depoisDeUma = ler(1)[3];
        rodarCascata();

        assertEquals(depoisDeUma, ler(1)[3], "a segunda passada mexeu no que ja estava pronto");
    }

    /**
     * <b>Os dois caminhos de produção têm de concordar.</b> O mesmo produto, migrado em
     * memória ou por SQL, precisa terminar igual — senão o resultado da migração passa a
     * depender do modo, que é detalhe interno.
     */
    @Test
    void o_caminho_sql_concorda_com_o_caminho_em_memoria() throws Exception {
        String[][] casos = {
            { "C1", "R1", NAO_ESCANEIA, null },
            { "C1", "R1", NAO_ESCANEIA, "OBS PREVIA" },
            { "",   "R1", NAO_ESCANEIA, null },
            { "C1", "",   NAO_ESCANEIA, null },
            { "C1", "R1", ESCANEIA,     null },
            { "",   "",   NAO_ESCANEIA, null },   // os dois livres: vai para a REFERENCIA
            { "",   "",   PREFIXO_RECUSADO, null },
        };

        int id = 0;
        for (String[] caso : casos) {
            id++;
            inserir(id, caso[0], caso[1], caso[2], caso[3]);

            Map<String,Object> mem = new LinkedHashMap<>();
            mem.put("codigo", caso[0]);
            mem.put("referencia", caso[1]);
            mem.put("codigo_barras", caso[2]);
            mem.put("observacoes", caso[3] == null ? "" : caso[3]);
            new AjusteGeralStep().corrigirGtinMem(mem);

            rodarCascata();
            String[] sql = ler(id);

            String quem = "caso " + id + " (" + caso[0] + "/" + caso[1] + "/" + caso[2] + ")";
            assertEquals(String.valueOf(mem.get("codigo")),        nvl(sql[0]), quem + " — codigo");
            assertEquals(String.valueOf(mem.get("referencia")),    nvl(sql[1]), quem + " — referencia");
            assertEquals(String.valueOf(mem.get("codigo_barras")), nvl(sql[2]), quem + " — codigo_barras");
            assertEquals(String.valueOf(mem.get("observacoes")),   nvl(sql[3]), quem + " — observacoes");
        }
    }

    /** No caminho SQL a coluna vazia pode vir NULL; em memória vem "". É a mesma coisa. */
    private static String nvl(String s) { return s == null ? "" : s; }

    // =========================================================================
    //  a lição que generaliza
    // =========================================================================

    /**
     * <b>A trava da classe inteira de defeito.</b> Todo SQL que o step manda para o destino
     * passa por {@code execIgnore}, que engole erro de sintaxe e loga em {@code FINE}. Logo
     * uma função que só o MySQL conhece não quebra o build nem aparece no log — some.
     *
     * <p>Este teste prova, no H2 de verdade, que {@code CHAR(13,10)} é erro e que
     * {@code CHAR(13), CHAR(10)} não é. Se um dia alguém "simplificar" de volta para a forma
     * do MySQL, é aqui que aparece.
     */
    @Test
    void char_com_dois_argumentos_e_erro_no_destino_e_a_forma_usada_nao_e() throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute("INSERT INTO lc_sistemas.produto VALUES (1,'C1','R1','X',NULL)");

            boolean doisArgumentosFalhou = false;
            try {
                s.execute("UPDATE lc_sistemas.produto SET observacoes="
                        + "CONCAT(COALESCE(observacoes,''), CHAR(13,10), 'X') WHERE id=1");
            } catch (java.sql.SQLException esperado) {
                doisArgumentosFalhou = true;
            }
            assertTrue(doisArgumentosFalhou,
                "CHAR(13,10) passou a funcionar no H2 — reveja este teste e o step");

            // a forma que o step usa: tem de passar
            s.execute("UPDATE lc_sistemas.produto SET observacoes="
                    + "CONCAT(COALESCE(observacoes,''), CHAR(13), CHAR(10), 'X') WHERE id=1");
            assertEquals("\r\nX", ler(1)[3]);
        }
    }

    /**
     * <b>A trava que cobre as cópias.</b> A mesma cascata existe copiada em outros pacotes
     * (a origem Excel tem a sua), e um teste que exercita só este step deixaria as outras
     * livres para regredir — foi assim que o {@code ExcelAjusteGeralStep} carregou a mesma
     * linha defeituosa até 27/11/2026.
     *
     * <p>Varre o fonte inteiro atrás de {@code CHAR(n,n)}. Se a pasta {@code src} não estiver
     * ao alcance (execução fora da raiz do worker), o teste se desmarca em vez de dar falso
     * verde — ele não pode "passar" sem ter olhado.
     */
    @Test
    void nenhum_fonte_usa_CHAR_com_dois_argumentos() throws Exception {
        java.nio.file.Path src = java.nio.file.Paths.get("src");
        org.junit.jupiter.api.Assumptions.assumeTrue(java.nio.file.Files.isDirectory(src),
            "pasta src/ fora de alcance — varredura nao executada");

        java.util.regex.Pattern doisArgumentos =
            java.util.regex.Pattern.compile("CHAR\\s*\\(\\s*\\d+\\s*,");
        java.util.List<String> achados = new java.util.ArrayList<>();

        try (java.util.stream.Stream<java.nio.file.Path> fontes = java.nio.file.Files.walk(src)) {
            for (java.nio.file.Path f : fontes
                    .filter(p -> p.toString().endsWith(".java"))
                    .collect(java.util.stream.Collectors.toList())) {
                java.util.List<String> linhas =
                    java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8);
                for (int i = 0; i < linhas.size(); i++) {
                    String linha = linhas.get(i).trim();
                    // comentario que CITA a forma errada para explicar o defeito nao conta —
                    // o que se procura e' a forma errada dentro do SQL de verdade.
                    if (linha.startsWith("//") || linha.startsWith("*") || linha.startsWith("/*")) continue;
                    if (doisArgumentos.matcher(linha).find()) {
                        achados.add(f + ":" + (i + 1));
                    }
                }
            }
        }

        assertTrue(achados.isEmpty(),
            "CHAR(n,n) e' sintaxe do MySQL e morre calada no H2 — use CHAR(n), CHAR(n). "
            + "Encontrado em: " + achados);
    }

    @Test
    @DisplayName("com os dois campos livres, o codigo invalido vai para a REFERENCIA")
    void destino_preferido_e_a_referencia() throws Exception {
        java.util.Map<String,Object> mem = new LinkedHashMap<>();
        mem.put("codigo", ""); mem.put("referencia", "");
        mem.put("codigo_barras", NAO_ESCANEIA); mem.put("observacoes", "");
        new AjusteGeralStep().corrigirGtinMem(mem);

        assertEquals(NAO_ESCANEIA, mem.get("referencia"), "ordem: referencia vem antes do codigo");
        assertEquals("", mem.get("codigo"));
        assertEquals("", mem.get("codigo_barras"));
    }

    @Test
    @DisplayName("prefixo fora da lista do LC sai do campo, mesmo com o DV certo")
    void prefixo_recusado_pelo_lc_sai_do_campo() throws Exception {
        java.util.Map<String,Object> mem = new LinkedHashMap<>();
        mem.put("codigo", ""); mem.put("referencia", "");
        mem.put("codigo_barras", PREFIXO_RECUSADO); mem.put("observacoes", "");
        new AjusteGeralStep().corrigirGtinMem(mem);

        assertEquals("", mem.get("codigo_barras"), "o LC recusa este codigo ao salvar");
        assertEquals(PREFIXO_RECUSADO, mem.get("referencia"));
    }
}
