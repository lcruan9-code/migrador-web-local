package br.com.lcsistemas.syspdv.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Extração de .zip: entre um .fdb "grande" (alguns MB) e um .txt pequeno no
 * mesmo pacote, o worker tem que devolver o .fdb — é o maior arquivo cuja
 * extensão está na lista aceita.
 */
class DescompactadorTest {

    @Test
    void extrai_zip_e_devolve_o_maior_arquivo_com_extensao_aceita(@TempDir Path dir) throws Exception {
        Path zip = dir.resolve("banco.zip");
        byte[] fdbConteudo = new byte[5 * 1024 * 1024]; // 5 MB "fdb falso"
        Arrays.fill(fdbConteudo, (byte) 42);
        byte[] txtConteudo = "log de exportacao, nao interessa".getBytes();

        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip))) {
            zos.putNextEntry(new ZipEntry("dump/banco.fdb"));
            zos.write(fdbConteudo);
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("dump/relatorio.txt"));
            zos.write(txtConteudo);
            zos.closeEntry();
        }

        Path destino = dir.resolve("extraido");
        Path resultado = Descompactador.extrair(zip, destino,
            Arrays.asList(".fdb", ".fbk", ".gbk", ".bak", ".mdf", ".backup", ".dump", ".sql"),
            msg -> System.out.println(msg));

        assertEquals("banco.fdb", resultado.getFileName().toString());
        assertEquals(fdbConteudo.length, Files.size(resultado));
        assertTrue(resultado.startsWith(destino.normalize()));
    }

    @Test
    void zip_sem_extensao_aceita_lanca_erro_claro(@TempDir Path dir) throws Exception {
        Path zip = dir.resolve("so-log.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip))) {
            zos.putNextEntry(new ZipEntry("relatorio.txt"));
            zos.write("nada de banco aqui".getBytes());
            zos.closeEntry();
        }

        Path destino = dir.resolve("extraido2");
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            Descompactador.extrair(zip, destino, Arrays.asList(".fdb", ".fbk"), msg -> {}));
        assertTrue(ex.getMessage().contains("extensões esperadas"));
    }

    @Test
    void entrada_com_path_traversal_e_descartada_sem_escapar_do_destino(@TempDir Path dir) throws Exception {
        Path zip = dir.resolve("malicioso.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip))) {
            zos.putNextEntry(new ZipEntry("../../fora.fdb"));
            zos.write("nao pode escapar".getBytes());
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("dentro.fdb"));
            zos.write("este sim pode ficar".getBytes());
            zos.closeEntry();
        }

        Path destino = dir.resolve("extraido3");
        Path resultado = Descompactador.extrair(zip, destino, Arrays.asList(".fdb"), msg -> {});

        assertEquals("dentro.fdb", resultado.getFileName().toString());
        assertTrue(resultado.startsWith(destino.normalize()));
        // Garantia extra: nada foi criado fora do diretorio de destino.
        assertTrue(!Files.exists(dir.resolve("fora.fdb")));
    }

    @Test
    void ehCompactado_reconhece_zip_e_rar_case_insensitive() {
        assertTrue(Descompactador.ehCompactado("banco.ZIP"));
        assertTrue(Descompactador.ehCompactado("banco.rar"));
        assertTrue(!Descompactador.ehCompactado("banco.fdb"));
        assertTrue(!Descompactador.ehCompactado(null));
    }
}
