package br.com.lcsistemas.syspdv.sql;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SqlFileRunnerH2ifyTest {

    @Test
    void h2ify_backticks_convertsToDoubleQuotes() {
        assertEquals(
            "CREATE TABLE \"foo\" (\"id\" int)",
            SqlFileRunner.h2ify("CREATE TABLE `foo` (`id` int)"));
    }

    @Test
    void h2ify_longtext_convertsToClob() {
        assertEquals("observacoes clob", SqlFileRunner.h2ify("observacoes longtext"));
    }

    @Test
    void h2ify_mediumtext_convertsToClob() {
        assertEquals("campo clob NOT NULL", SqlFileRunner.h2ify("campo mediumtext NOT NULL"));
    }

    @Test
    void h2ify_tinytext_convertsToVarchar255() {
        assertEquals("campo varchar(255)", SqlFileRunner.h2ify("campo tinytext"));
    }

    @Test
    void h2ify_doubleWithPrecision_convertsToDouble() {
        assertEquals("preco double", SqlFileRunner.h2ify("preco DOUBLE(10,2)"));
    }

    @Test
    void h2ify_floatWithPrecision_convertsToFloat() {
        assertEquals("val float", SqlFileRunner.h2ify("val FLOAT(7,3)"));
    }

    @Test
    void h2ify_intWithWidth_removesWidth() {
        assertEquals("id int", SqlFileRunner.h2ify("id int(11)"));
    }

    @Test
    void h2ify_bigintWithWidth_removesWidth() {
        assertEquals("id bigint", SqlFileRunner.h2ify("id bigint(20)"));
    }

    @Test
    void h2ify_engineInnoDB_removed() {
        String result = SqlFileRunner.h2ify("CREATE TABLE foo () ENGINE=InnoDB");
        assertFalse(result.contains("ENGINE"), "ENGINE deve ser removido");
    }

    @Test
    void h2ify_autoIncrementSeed_removed() {
        String result = SqlFileRunner.h2ify("CREATE TABLE foo () AUTO_INCREMENT=100");
        assertFalse(result.contains("AUTO_INCREMENT="), "AUTO_INCREMENT seed deve ser removido");
    }

    @Test
    void h2ify_defaultCharset_removed() {
        String result = SqlFileRunner.h2ify("CREATE TABLE foo () DEFAULT CHARSET=utf8mb4");
        assertFalse(result.contains("CHARSET"), "CHARSET deve ser removido");
    }

    @Test
    void h2ify_collate_removed() {
        String result = SqlFileRunner.h2ify("nome varchar(50) COLLATE utf8_general_ci");
        assertFalse(result.contains("COLLATE"), "COLLATE deve ser removido");
    }

    @Test
    void h2ify_unsigned_removed() {
        String result = SqlFileRunner.h2ify("id int UNSIGNED");
        assertFalse(result.contains("UNSIGNED"), "UNSIGNED deve ser removido");
    }

    @Test
    void h2ify_characterSet_removed() {
        String result = SqlFileRunner.h2ify("nome varchar(50) CHARACTER SET utf8");
        assertFalse(result.contains("CHARACTER SET"), "CHARACTER SET deve ser removido");
    }

    @Test
    void h2ify_longblob_convertsToBlob() {
        assertEquals("imagem blob", SqlFileRunner.h2ify("imagem longblob"));
    }

    @Test
    void h2ify_preservesRegularContent() {
        String input = "CREATE TABLE pedido (id int NOT NULL, valor decimal(10,2))";
        String result = SqlFileRunner.h2ify(input);
        assertTrue(result.contains("pedido"), "nome da tabela preservado");
        assertTrue(result.contains("decimal(10,2)"), "decimal preservado");
    }
}
