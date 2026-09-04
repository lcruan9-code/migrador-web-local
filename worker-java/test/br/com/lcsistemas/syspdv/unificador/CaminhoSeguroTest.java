package br.com.lcsistemas.syspdv.unificador;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Resolucao segura de nome de arquivo dentro do diretorio de um job: o cliente
 * escolhe apenas o NOME, nunca o caminho — o worker nunca abre um caminho
 * arbitrario vindo do corpo da requisicao.
 */
class CaminhoSeguroTest {

    @Test
    void nome_simples_resolve_para_dentro_do_diretorio(@TempDir Path dir) throws Exception {
        Path arquivo = dir.resolve("matriz.sql");
        Files.write(arquivo, "conteudo".getBytes());

        Path resolvido = CaminhoSeguro.resolverDentroDe(dir, "matriz.sql");

        assertEquals(arquivo.normalize(), resolvido);
        assertTrue(resolvido.startsWith(dir.normalize()));
    }

    @Test
    void tentativa_de_subir_diretorio_nunca_escapa_da_base(@TempDir Path dir) throws Exception {
        Path resolvido = CaminhoSeguro.resolverDentroDe(dir, "../../etc/senha");

        // A sanitizacao troca os separadores e pontos por "_", entao o resultado
        // continua sendo relativo ao diretorio base — mas a garantia real que
        // importa e essa: nunca escapa de "dir", exista o arquivo ou nao.
        if (resolvido != null) {
            assertTrue(resolvido.normalize().startsWith(dir.normalize()));
        }
    }

    @Test
    void caminho_absoluto_windows_nao_escapa_da_base(@TempDir Path dir) throws Exception {
        Path resolvido = CaminhoSeguro.resolverDentroDe(dir, "C:\\Windows\\System32\\drivers\\etc\\hosts");

        if (resolvido != null) {
            assertTrue(resolvido.normalize().startsWith(dir.normalize()));
        }
    }

    @Test
    void caminho_absoluto_unix_nao_escapa_da_base(@TempDir Path dir) throws Exception {
        Path resolvido = CaminhoSeguro.resolverDentroDe(dir, "/etc/passwd");

        if (resolvido != null) {
            assertTrue(resolvido.normalize().startsWith(dir.normalize()));
        }
    }

    @Test
    void nome_com_caracteres_especiais_e_sanitizado(@TempDir Path dir) throws Exception {
        Path resolvido = CaminhoSeguro.resolverDentroDe(dir, "arquivo com espaço!@#.sql");

        assertTrue(resolvido != null);
        assertTrue(resolvido.startsWith(dir.normalize()));
        assertTrue(resolvido.getFileName().toString().matches("[\\w.\\-]+"));
    }

    @Test
    void nome_vazio_devolve_null(@TempDir Path dir) {
        assertNull(CaminhoSeguro.resolverDentroDe(dir, ""));
    }

    @Test
    void nome_nulo_devolve_null(@TempDir Path dir) {
        assertNull(CaminhoSeguro.resolverDentroDe(dir, null));
    }

    @Test
    void base_nula_devolve_null() {
        assertNull(CaminhoSeguro.resolverDentroDe(null, "matriz.sql"));
    }
}
