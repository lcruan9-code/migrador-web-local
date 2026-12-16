package br.com.lcsistemas.syspdv.mysqldump;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dialeto do dump: a imagem do container e a guarda de restore mentiroso.
 *
 * <p>Caso real que motivou os dois (TORONTO WEB, 16/12/2026): dump de MariaDB 10.6
 * restaurado em mysql:5.7. Todo CREATE TABLE falhou com ERROR 1064 por causa do
 * `DEFAULT unhex(replace(uuid(),'-',''))`, todo INSERT caiu em ERROR 1146 em cascata,
 * e o --force fez o cliente sair com 0 — o restore se declarou "com sucesso" e a
 * migracao so' morreu no 1o step, com recado que nao apontava a causa.
 */
class DialetoDoDumpTest {

    // ── escolherImagem ────────────────────────────────────────────────────────

    @Test
    void cabecalho_de_mariadb_pede_imagem_mariadb(@TempDir Path dir) throws Exception {
        File dump = escrever(dir, "toronto.sql",
            "-- Exportacao gerada pelo painel SQL (somente SELECT/SHOW)\n"
          + "-- Base: vagner_bo (MariaDB 10.6.7) em 45.224.131.51:47438\n"
          + "DROP TABLE IF EXISTS `a045`;\n");

        assertEquals("mariadb:10.6", GerenciadorMysqlDump.escolherImagem(dump, null));
    }

    @Test
    void dump_de_mysql_continua_no_mysql(@TempDir Path dir) throws Exception {
        // Os 20+ sistemas ja em producao passam por aqui: trocar a imagem deles seria
        // regressao silenciosa (charset latin1 por tabela, lower-case-table-names).
        File dump = escrever(dir, "outro.sql",
            "-- MySQL dump 10.13  Distrib 5.7.44, for Win64\n"
          + "-- Server version\t5.7.44\n"
          + "CREATE TABLE `cliente` (`id` int(11) NOT NULL);\n");

        assertEquals("mysql:5.7", GerenciadorMysqlDump.escolherImagem(dump, null));
    }

    @Test
    void sem_arquivo_fica_no_padrao() {
        // O unificador chama prepararInstancia com sqlFile null (sobe servidor vazio).
        assertEquals("mysql:5.7", GerenciadorMysqlDump.escolherImagem(null, null));
    }

    @Test
    void arquivo_vazio_fica_no_padrao(@TempDir Path dir) throws Exception {
        assertEquals("mysql:5.7",
            GerenciadorMysqlDump.escolherImagem(escrever(dir, "vazio.sql", ""), null));
    }

    // ── contarErrosDeSintaxe ──────────────────────────────────────────────────

    @Test
    void erro_1064_e_contado() {
        String saida =
            "ERROR 1064 (42000) at line 18: You have an error in your SQL syntax; check the"
          + " manual that corresponds to your MySQL server version for the right syntax to"
          + " use near 'unhex(replace(uuid(),'-','')) COMMENT 'id uuid',\n"
          + "ERROR 1064 (42000) at line 39: You have an error in your SQL syntax;\n";

        assertEquals(2, GerenciadorMysqlDump.contarErrosDeSintaxe(saida));
    }

    @Test
    void erro_residual_nao_reprova_o_restore() {
        // 1215 (ordem de FK), 1406/1366 (truncamento) e 1146 (cascata) sao o motivo de o
        // --force existir. Contar qualquer ERROR aqui quebraria os sistemas que ja rodam.
        String saida =
            "ERROR 1215 (HY000) at line 90: Cannot add foreign key constraint\n"
          + "ERROR 1146 (42S02) at line 49: Table 'nfce.admcartao' doesn't exist\n"
          + "ERROR 1406 (22001) at line 77: Data too long for column 'nome'\n";

        assertEquals(0, GerenciadorMysqlDump.contarErrosDeSintaxe(saida));
    }

    @Test
    void saida_limpa_ou_nula_nao_conta_nada() {
        assertEquals(0, GerenciadorMysqlDump.contarErrosDeSintaxe(null));
        assertEquals(0, GerenciadorMysqlDump.contarErrosDeSintaxe(""));
        assertEquals(0, GerenciadorMysqlDump.contarErrosDeSintaxe(
            "mysql: [Warning] Using a password on the command line interface can be insecure."));
    }

    // ── apoio ─────────────────────────────────────────────────────────────────

    private static File escrever(Path dir, String nome, String conteudo) throws Exception {
        Path p = dir.resolve(nome);
        Files.write(p, conteudo.getBytes(StandardCharsets.UTF_8));
        assertTrue(Files.exists(p));
        return p.toFile();
    }
}
