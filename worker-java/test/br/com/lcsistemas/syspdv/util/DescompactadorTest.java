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

    /**
     * O caso que derrubou o upload do NORTESYS: um .zip cujas entradas estão
     * "guardadas" (STORED) com o tamanho num descritor DEPOIS dos dados — o que
     * o WinRAR gera quando o conteúdo já é incompressível. O ZipInputStream do
     * Java recusa isso com "only DEFLATED entries can have EXT descriptor"; o
     * ZipFile lê o diretório central e passa.
     */
    @Test
    void zip_stored_com_descritor_e_extraido(@TempDir Path dir) throws Exception {
        byte[] conteudo = new byte[64 * 1024];
        Arrays.fill(conteudo, (byte) 7);
        Path zip = zipStoredComDescritor(dir.resolve("one.zip"), "NORTESYS_D.MDF", conteudo);

        // Sanidade do fixture: é exatamente o zip que o leitor antigo recusava.
        try (java.util.zip.ZipInputStream zis =
                 new java.util.zip.ZipInputStream(Files.newInputStream(zip))) {
            assertThrows(java.util.zip.ZipException.class, () -> {
                zis.getNextEntry();
                byte[] buf = new byte[8192];
                while (zis.read(buf) > 0) { /* consome até estourar */ }
            });
        }

        Path destino = dir.resolve("extraido-stored");
        Path resultado = Descompactador.extrair(zip, destino,
            Arrays.asList(".mdf", ".fdb"), msg -> System.out.println(msg));

        assertEquals("NORTESYS_D.MDF", resultado.getFileName().toString());
        assertEquals(conteudo.length, Files.size(resultado));
    }

    // ── fixture: zip cru, entrada STORED com data descriptor (flag bit 3) ────

    private static Path zipStoredComDescritor(Path destino, String nome, byte[] dados)
            throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] nomeBytes = nome.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(dados);
        int crcValor = (int) crc.getValue();

        // Cabeçalho local: sem crc/tamanhos (vão no descritor, logo após os dados).
        int32(out, 0x04034b50); int16(out, 20); int16(out, 0x0008); int16(out, 0);
        int16(out, 0); int16(out, 0);
        int32(out, 0); int32(out, 0); int32(out, 0);
        int16(out, nomeBytes.length); int16(out, 0);
        out.write(nomeBytes);
        out.write(dados);

        // Data descriptor (o "EXT descriptor" da mensagem de erro).
        int32(out, 0x08074b50); int32(out, crcValor);
        int32(out, dados.length); int32(out, dados.length);

        // Diretório central: aqui os tamanhos estão corretos — é o que salva o ZipFile.
        int offsetCd = out.size();
        int32(out, 0x02014b50); int16(out, 20); int16(out, 20);
        int16(out, 0x0008); int16(out, 0); int16(out, 0); int16(out, 0);
        int32(out, crcValor); int32(out, dados.length); int32(out, dados.length);
        int16(out, nomeBytes.length); int16(out, 0); int16(out, 0);
        int16(out, 0); int16(out, 0); int32(out, 0); int32(out, 0);
        out.write(nomeBytes);
        int tamanhoCd = out.size() - offsetCd;

        // Fim do diretório central.
        int32(out, 0x06054b50); int16(out, 0); int16(out, 0);
        int16(out, 1); int16(out, 1);
        int32(out, tamanhoCd); int32(out, offsetCd); int16(out, 0);

        Files.write(destino, out.toByteArray());
        return destino;
    }

    private static void int16(java.io.ByteArrayOutputStream out, int v) {
        out.write(v & 0xFF); out.write((v >>> 8) & 0xFF);
    }

    private static void int32(java.io.ByteArrayOutputStream out, int v) {
        out.write(v & 0xFF); out.write((v >>> 8) & 0xFF);
        out.write((v >>> 16) & 0xFF); out.write((v >>> 24) & 0xFF);
    }
}
