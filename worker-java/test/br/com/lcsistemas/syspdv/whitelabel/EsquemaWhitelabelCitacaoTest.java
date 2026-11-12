package br.com.lcsistemas.syspdv.whitelabel;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O padrão white-label {@code cXXXXXX} lido em <b>PostgreSQL</b>, não só em Firebird.
 *
 * <p><b>Por que existe.</b> As 28 marcas que chegam em {@code .FDB} criaram as tabelas sem
 * aspas, e em Firebird isso vira MAIÚSCULA encontrável sem aspas — por isso
 * {@code SELECT * FROM C000025} sempre funcionou. O R3 Software / R3 Nucleo roda o MESMO
 * padrão num PostgreSQL, e lá o DDL veio citado: a tabela se chama literalmente
 * {@code "C000025"} e a coluna {@code "CODIGO"}. Sem aspas o Postgres rebaixa para minúscula
 * e responde <i>relation "c000025" does not exist</i>.
 *
 * <p>O estrago dessa diferença não é um erro visível, é pior: a sondagem concluiria que a base
 * não tem nenhuma das nove tabelas, cada step sairia com {@code ins=0} "porque o cliente não
 * tem o módulo", e a migração terminaria verde e vazia. Por isso os dois lados são exercidos
 * aqui <b>contra um banco de verdade</b>, com o mesmo SQL que o step monta.
 *
 * <p>H2 serve de dublê fiel das duas convenções: em {@code MODE=PostgreSQL} com
 * {@code DATABASE_TO_LOWER} o identificador sem aspas desce para minúscula (igual Postgres);
 * no modo padrão ele sobe para maiúscula (igual Firebird).
 *
 * <p>Medido no backup de referência (11/11/2026): {@code pg_dump} custom do banco
 * {@code C3_NUCLEO}, servidor <b>8.4.22</b>, schema {@code public}, DDL
 * {@code CREATE TABLE "C000025" ("CODIGO" character varying(6), "CODBARRA" ..., "PRODUTO" ...)}.
 */
class EsquemaWhitelabelCitacaoTest {

    /** As colunas do C000025 na base R3 real, na grafia em que o backup as traz. */
    private static final String DDL_PRODUTO_CITADO =
        "CREATE TABLE \"C000025\" ("
        + "\"CODIGO\" VARCHAR(6), \"CODBARRA\" VARCHAR(20), \"PRODUTO\" VARCHAR(120), "
        + "\"UNIDADE\" VARCHAR(6), \"PRECOCUSTO\" DOUBLE PRECISION, \"PRECOVENDA\" DOUBLE PRECISION)";

    /** O mesmo cadastro como as 28 marcas Firebird o criaram: sem aspas. */
    private static final String DDL_PRODUTO_SEM_ASPAS =
        "CREATE TABLE C000025 ("
        + "CODIGO VARCHAR(6), CODBARRA VARCHAR(20), PRODUTO VARCHAR(120), "
        + "UNIDADE VARCHAR(6), PRECOCUSTO DOUBLE PRECISION, PRECOVENDA DOUBLE PRECISION)";

    // ── Origem no estilo PostgreSQL (R3 Software) ────────────────────────────

    @Test
    void base_postgres_citada_e_descoberta_e_lida() throws Exception {
        try (Connection c = abrir("wlpg", "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")) {
            exec(c, DDL_PRODUTO_CITADO);
            exec(c, "INSERT INTO \"C000025\" VALUES ('000123', '7891000315507', 'ARROZ TIPO 1', 'PC', 18.90, 24.50)");

            // Confere o pressuposto: é exatamente assim que a migração morria antes.
            assertTrue(falha(c, "SELECT * FROM C000025 WHERE 1=0"),
                       "sem aspas o Postgres não acha a tabela — é a falha que o teste cobre");

            EsquemaWhitelabel esq = EsquemaWhitelabel.sondar(c, "R3 Software");

            assertTrue(esq.temTabela(EsquemaWhitelabel.T_PRODUTO), "C000025 tem de ser encontrada");
            assertEquals("\"C000025\"", esq.tabela(EsquemaWhitelabel.T_PRODUTO));
            assertEquals("\"CODIGO\"", esq.coluna(EsquemaWhitelabel.T_PRODUTO, "codigo"),
                         "a coluna sai na grafia que o banco guardou, entre aspas");
            assertEquals("\"PRECOVENDA\" AS p_venda",
                         esq.numero(EsquemaWhitelabel.T_PRODUTO, "p_venda", "precovenda"));

            // E o SQL montado pelo step roda de verdade.
            String sel = EsquemaWhitelabel.lista(
                esq.texto(EsquemaWhitelabel.T_PRODUTO, "p_codigo", "codigo"),
                esq.texto(EsquemaWhitelabel.T_PRODUTO, "p_nome", "produto"),
                esq.numero(EsquemaWhitelabel.T_PRODUTO, "p_venda", "precovenda"),
                esq.numero(EsquemaWhitelabel.T_PRODUTO, "p_nada", "precoatacado1"));
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                     "SELECT " + sel + " FROM " + esq.tabela(EsquemaWhitelabel.T_PRODUTO))) {
                assertTrue(rs.next(), "a linha tem de vir");
                assertEquals("000123", rs.getString("p_codigo"));
                assertEquals("ARROZ TIPO 1", rs.getString("p_nome"));
                assertEquals(24.50, rs.getDouble("p_venda"), 0.0001);
                rs.getDouble("p_nada");
                assertTrue(rs.wasNull(), "coluna ausente nesta base continua chegando nula");
            }
        }
    }

    @Test
    void tabela_ausente_na_base_citada_continua_contando_como_ausente() throws Exception {
        try (Connection c = abrir("wlpgparcial", "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")) {
            exec(c, DDL_PRODUTO_CITADO);
            EsquemaWhitelabel esq = EsquemaWhitelabel.sondar(c, "R3 Software");
            assertTrue(esq.temTabela(EsquemaWhitelabel.T_PRODUTO));
            assertFalse(esq.temTabela(EsquemaWhitelabel.T_RECEBER),
                        "C000049 não existe aqui — o step tem de ser pulado, não estourar");
            assertTrue(esq.incompleto(), "falta tabela do padrão: o log sai em WARNING");
        }
    }

    // ── Origem no estilo Firebird (as outras 28 marcas) ──────────────────────

    @Test
    void base_sem_aspas_nao_muda_de_comportamento() throws Exception {
        try (Connection c = abrir("wlfb", "")) {
            exec(c, DDL_PRODUTO_SEM_ASPAS);
            exec(c, "INSERT INTO C000025 VALUES ('000777', '7896004400112', 'FEIJAO CARIOCA', 'KG', 5.10, 7.99)");

            EsquemaWhitelabel esq = EsquemaWhitelabel.sondar(c, "Mastersys");

            assertEquals("C000025", esq.tabela(EsquemaWhitelabel.T_PRODUTO),
                         "sem aspas: exatamente o SQL que as 28 marcas sempre rodaram");
            assertEquals("codigo", esq.coluna(EsquemaWhitelabel.T_PRODUTO, "CODIGO"),
                         "sem aspas a coluna continua saindo em minúscula, como antes");
            assertEquals("precovenda AS p_venda",
                         esq.numero(EsquemaWhitelabel.T_PRODUTO, "p_venda", "precovenda"));
            assertEquals("CAST(NULL AS DATE) AS p_d",
                         esq.data(EsquemaWhitelabel.T_PRODUTO, "p_d", "naoexiste"));

            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                     "SELECT " + esq.texto(EsquemaWhitelabel.T_PRODUTO, "p_nome", "produto")
                     + " FROM " + esq.tabela(EsquemaWhitelabel.T_PRODUTO))) {
                assertTrue(rs.next());
                assertEquals("FEIJAO CARIOCA", rs.getString("p_nome"));
            }
        }
    }

    @Test
    void base_vazia_nao_adota_aspas_nem_quebra() throws Exception {
        try (Connection c = abrir("wlvazio", "")) {
            exec(c, "CREATE TABLE OUTRA_COISA (ID INT)");
            EsquemaWhitelabel esq = EsquemaWhitelabel.sondar(c, "desconhecida");
            assertFalse(esq.temTabela(EsquemaWhitelabel.T_PRODUTO));
            assertEquals("C000025", esq.tabela(EsquemaWhitelabel.T_PRODUTO),
                         "nenhuma das duas convenções achou nada: fica no caminho antigo");
            assertTrue(esq.descricao().contains("NENHUMA"),
                       "o operador precisa ler que o backup não é desse padrão");
        }
    }

    // ── Esquema fixo do smoke ────────────────────────────────────────────────

    @Test
    void esquema_de_teste_respeita_o_modo_pedido() {
        java.util.Map<String, java.util.Set<String>> mapa =
            new java.util.HashMap<String, java.util.Set<String>>();
        mapa.put(EsquemaWhitelabel.T_PRODUTO,
                 new java.util.LinkedHashSet<String>(java.util.Arrays.asList("codigo", "precovenda")));

        assertEquals("codigo AS p_codigo",
                     EsquemaWhitelabel.paraTeste(mapa).texto(EsquemaWhitelabel.T_PRODUTO, "p_codigo", "codigo"));
        assertEquals("\"CODIGO\" AS p_codigo",
                     EsquemaWhitelabel.paraTeste(mapa, true).texto(EsquemaWhitelabel.T_PRODUTO, "p_codigo", "codigo"));
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private static Connection abrir(String nome, String extras) throws Exception {
        Class.forName("org.h2.Driver");
        String url = "jdbc:h2:mem:" + nome + ";DB_CLOSE_DELAY=-1"
                   + (extras.isEmpty() ? "" : ";" + extras);
        Connection c = DriverManager.getConnection(url, "sa", "");
        assertNotNull(c);
        return c;
    }

    private static void exec(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) { st.execute(sql); }
    }

    /** O SQL estoura nesta origem? É assim que a sondagem decide o modo. */
    private static boolean falha(Connection c, String sql) {
        try (Statement st = c.createStatement()) { st.execute(sql); return false; }
        catch (SQLException e) { return true; }
    }
}
