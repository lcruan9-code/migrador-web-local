package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.*;

import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * O resgate de telefone e a correcao de GTIN pelo caminho SQL de producao, contra H2 em
 * modo MySQL — que e' o destino real do worker ({@code CONTRATO_MIGRACAO.md} secao 1).
 *
 * <p><b>Por que H2 e nao so' o Map:</b> o {@link AjusteTelefoneTest} cobre o caminho em
 * memoria. O caminho SQL monta UPDATE por concatenacao de string e ja' quebrou antes neste
 * projeto por sintaxe so'-MySQL que o H2 engole calado ({@code CHAR(13,10)} no corretor de
 * GTIN). "Rodou sem erro" nao prova nada aqui: a conferencia e' por VALOR lido de volta.
 */
class AjusteTelefoneH2Test {

    private static Connection h2;
    private AjusteGeralStep step;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:telsql;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            // tamanhos iguais aos do banco_novo.sql
            s.execute("CREATE TABLE lc_sistemas.fornecedor ("
                + "id INT PRIMARY KEY, nome VARCHAR(80), fone VARCHAR(14), fax VARCHAR(14), obs CLOB)");
            s.execute("CREATE TABLE lc_sistemas.cliente ("
                + "id INT PRIMARY KEY, nome VARCHAR(80), telefone VARCHAR(14), "
                + "tel_comercial VARCHAR(25), obs VARCHAR(100))");
        }
    }

    @AfterAll
    static void fechar() throws Exception { if (h2 != null) h2.close(); }

    @BeforeEach
    void limpar() throws Exception {
        step = new AjusteGeralStep();
        try (Statement s = h2.createStatement()) {
            s.execute("DELETE FROM lc_sistemas.fornecedor");
            s.execute("DELETE FROM lc_sistemas.cliente");
        }
    }

    @Test
    @DisplayName("fornecedor do SYSPDV: TELEFONE/FAX da obs sobem para fone/fax")
    void fornecedorPeloSql() throws Exception {
        // Formato literal do FornecedorStep do SYSPDV, que nao tem fone no INSERT.
        semearForn(1, "FORNECEDOR A", "", "", "TELEFONE: 7536112233\nFAX: 7536114455");
        semearForn(2, "FORNECEDOR B", "", "", "TELEFONE: \nFAX: ");
        semearForn(3, "FORNECEDOR C", "7599990000", "", "TELEFONE: 7536112233\nFAX: ");

        step.resgatarTelefoneSql(h2, "lc_sistemas.fornecedor", "fone", "fax");

        assertEquals("7536112233", campo("fornecedor", 1, "fone"));
        assertEquals("7536114455", campo("fornecedor", 1, "fax"));
        assertEquals("", campo("fornecedor", 2, "fone"), "sem numero na obs, nada a resgatar");
        assertEquals("7599990000", campo("fornecedor", 3, "fone"), "nao sobrescreve o que o step ja pos");
    }

    @Test
    @DisplayName("cliente: fixo em telefone, celular em tel_comercial")
    void clientePeloSql() throws Exception {
        semearCli(1, "CLIENTE A", "", "", "FONE: 5133334444 CEL: 51999887766");

        step.resgatarTelefoneSql(h2, "lc_sistemas.cliente", "telefone", "tel_comercial");

        assertEquals("5133334444",  campo("cliente", 1, "telefone"));
        assertEquals("51999887766", campo("cliente", 1, "tel_comercial"));
    }

    @Test
    @DisplayName("a obs nao e apagada e rodar duas vezes nao muda nada")
    void idempotenteEObsIntacta() throws Exception {
        String obs = "TELEFONE: 7536112233\nFAX: 7536114455";
        semearForn(1, "FORNECEDOR A", "", "", obs);

        step.resgatarTelefoneSql(h2, "lc_sistemas.fornecedor", "fone", "fax");
        step.resgatarTelefoneSql(h2, "lc_sistemas.fornecedor", "fone", "fax");

        assertEquals("7536112233", campo("fornecedor", 1, "fone"));
        assertEquals(obs, campo("fornecedor", 1, "obs"), "a obs e historico, nao substituta");
    }

    @Test
    @DisplayName("apostrofo na obs nao quebra o UPDATE montado por concatenacao")
    void apostrofoNaObs() throws Exception {
        semearForn(1, "D'AVILA", "", "", "CONTATO: D'AVILA\nTELEFONE: 7536112233");

        step.resgatarTelefoneSql(h2, "lc_sistemas.fornecedor", "fone", "fax");

        assertEquals("7536112233", campo("fornecedor", 1, "fone"));
    }

    // ── apoio ───────────────────────────────────────────────────────────────

    private static void semearForn(int id, String nome, String fone, String fax, String obs) throws SQLException {
        try (PreparedStatement p = h2.prepareStatement(
                "INSERT INTO lc_sistemas.fornecedor(id,nome,fone,fax,obs) VALUES (?,?,?,?,?)")) {
            p.setInt(1, id); p.setString(2, nome); p.setString(3, fone);
            p.setString(4, fax); p.setString(5, obs); p.executeUpdate();
        }
    }

    private static void semearCli(int id, String nome, String tel, String com, String obs) throws SQLException {
        try (PreparedStatement p = h2.prepareStatement(
                "INSERT INTO lc_sistemas.cliente(id,nome,telefone,tel_comercial,obs) VALUES (?,?,?,?,?)")) {
            p.setInt(1, id); p.setString(2, nome); p.setString(3, tel);
            p.setString(4, com); p.setString(5, obs); p.executeUpdate();
        }
    }

    private static String campo(String tabela, int id, String coluna) throws SQLException {
        try (Statement s = h2.createStatement();
             ResultSet rs = s.executeQuery("SELECT " + coluna + " FROM lc_sistemas." + tabela
                                           + " WHERE id=" + id)) {
            assertTrue(rs.next(), "linha " + id + " sumiu de " + tabela);
            String v = rs.getString(1);
            return v == null ? "" : v;
        }
    }
}
