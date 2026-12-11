package br.com.lcsistemas.syspdv.sql;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.sql.*;
import java.util.Calendar;

class SqlFileWriterTest {

    @Test
    void formatValue_null_returnsNULL() {
        assertEquals("NULL", SqlFileWriter.formatValue(null));
    }

    @Test
    void formatValue_integer_returnsString() {
        assertEquals("42", SqlFileWriter.formatValue(42));
    }

    @Test
    void formatValue_long_returnsString() {
        assertEquals("1234567890", SqlFileWriter.formatValue(1234567890L));
    }

    @Test
    void formatValue_double_formatsToFourDecimals() {
        assertEquals("3.1400", SqlFileWriter.formatValue(3.14));
    }

    @Test
    void formatValue_doubleNaN_returnsZero() {
        assertEquals("0.0000", SqlFileWriter.formatValue(Double.NaN));
    }

    @Test
    void formatValue_doubleInfinity_returnsZero() {
        assertEquals("0.0000", SqlFileWriter.formatValue(Double.POSITIVE_INFINITY));
    }

    @Test
    void formatValue_booleanTrue_returns1() {
        assertEquals("1", SqlFileWriter.formatValue(Boolean.TRUE));
    }

    @Test
    void formatValue_booleanFalse_returns0() {
        assertEquals("0", SqlFileWriter.formatValue(Boolean.FALSE));
    }

    @Test
    void formatValue_string_wrapsInSingleQuotes() {
        assertEquals("'hello'", SqlFileWriter.formatValue("hello"));
    }

    @Test
    void formatValue_string_escapesApostrophe() {
        assertEquals("'it\\'s'", SqlFileWriter.formatValue("it's"));
    }

    @Test
    void formatValue_string_escapesBackslash() {
        assertEquals("'a\\\\b'", SqlFileWriter.formatValue("a\\b"));
    }

    @Test
    void formatValue_string_escapesNewline() {
        assertEquals("'a\\nb'", SqlFileWriter.formatValue("a\nb"));
    }

    @Test
    void formatValue_string_escapesCarriageReturn() {
        assertEquals("'a\\rb'", SqlFileWriter.formatValue("a\rb"));
    }

    @Test
    void formatValue_string_escapesTab() {
        assertEquals("'a\\tb'", SqlFileWriter.formatValue("a\tb"));
    }

    @Test
    void formatValue_string_escapesNullChar() {
        assertEquals("'a\\0b'", SqlFileWriter.formatValue("a\0b"));
    }

    @Test
    void formatValue_sqlLiteral_returnsExpressionAsIs() {
        SqlFileWriter.SqlLiteral lit = new SqlFileWriter.SqlLiteral("NOW()");
        assertEquals("NOW()", SqlFileWriter.formatValue(lit));
    }

    @Test
    void formatValue_date_returnsIso8601Format() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.JANUARY, 15, 10, 30, 0);
        cal.set(Calendar.MILLISECOND, 0);
        assertEquals("'2026-01-15 10:30:00'", SqlFileWriter.formatValue(cal.getTime()));
    }

    @Test
    void formatValue_clob_returnsContent() throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection conn = DriverManager.getConnection(
                "jdbc:h2:mem:clobtest_fw;MODE=MySQL;DATABASE_TO_UPPER=FALSE", "sa", "")) {
            Clob clob = conn.createClob();
            clob.setString(1, "conteudo da observacao");
            assertEquals("'conteudo da observacao'", SqlFileWriter.formatValue(clob));
        }
    }

    @Test
    void formatValue_emptyClob_returnsEmptyQuotes() throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection conn = DriverManager.getConnection(
                "jdbc:h2:mem:clobtest_empty;MODE=MySQL;DATABASE_TO_UPPER=FALSE", "sa", "")) {
            Clob clob = conn.createClob();
            clob.setString(1, "");
            assertEquals("''", SqlFileWriter.formatValue(clob));
        }
    }

    @Test
    void formatValue_clobWithSpecialChars_escapesCorrectly() throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection conn = DriverManager.getConnection(
                "jdbc:h2:mem:clobtest_special;MODE=MySQL;DATABASE_TO_UPPER=FALSE", "sa", "")) {
            Clob clob = conn.createClob();
            clob.setString(1, "obs com 'aspas'");
            assertEquals("'obs com \\'aspas\\''", SqlFileWriter.formatValue(clob));
        }
    }

    // ── Assinatura do job (Fase 2 do relatório de migrações, 11/12/2026) ─────────
    // O relatório baixa o arquivo anexado à solicitação do portal e procura esta linha
    // nas primeiras linhas do .sql para saber qual execução do worker foi entregue.

    private static String dumpVazio(String assinatura) throws Exception {
        Class.forName("org.h2.Driver");
        java.nio.file.Path out = java.nio.file.Files.createTempFile("assinatura", ".sql");
        try (Connection conn = DriverManager.getConnection(
                "jdbc:h2:mem:assinatura_" + System.nanoTime() + ";MODE=MySQL;DATABASE_TO_UPPER=FALSE", "sa", "")) {
            SqlFileWriter w = new SqlFileWriter(out);
            w.setAssinatura(assinatura);
            // Filtro com tabela inexistente: só cabeçalho e rodapé, sem depender do schema.
            w.writeFromConnection(conn, java.util.Collections.singleton("__nenhuma__"));
            return new String(java.nio.file.Files.readAllBytes(out), java.nio.charset.StandardCharsets.UTF_8);
        } finally {
            java.nio.file.Files.deleteIfExists(out);
        }
    }

    @Test
    void assinatura_vaiNoCabecalhoComoComentario() throws Exception {
        String linha = "-- MIGRADOR-LC job=42 id=abc sistema=hos gerado=2026-12-11T10:00:00";
        String sql = dumpVazio(linha);
        String[] linhas = sql.split("\n");
        int idx = java.util.Arrays.asList(linhas).indexOf(linha);
        assertTrue(idx >= 0 && idx < 10, "assinatura precisa estar nas 10 primeiras linhas, achei em " + idx);
    }

    @Test
    void semAssinatura_cabecalhoNaoMuda() throws Exception {
        assertFalse(dumpVazio(null).contains("MIGRADOR-LC"));
    }

    @Test
    void assinaturaComQuebraDeLinha_naoViraSqlExecutavel() throws Exception {
        String sql = dumpVazio("MIGRADOR-LC job=1\nDROP TABLE produto;");
        assertTrue(sql.contains("-- MIGRADOR-LC job=1\n"));
        assertFalse(sql.contains("DROP TABLE produto"));
    }
}
