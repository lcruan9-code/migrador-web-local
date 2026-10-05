package br.com.lcsistemas.syspdv;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Qual gbak o worker usa para restaurar um {@code .fbk}.
 *
 * <p>O caso que motivou: a restauração de um backup do ACMIL morreu com
 * {@code gbak: ERROR:unavailable database} e código 1. O worker só procurava o executável em
 * {@code FIREBIRD/<versao>/bin/}, e desse jeito só encontrava o Firebird 2.5 — a única versão
 * com esse layout. O pacote do 2.5 traz apenas a {@code fbclient.dll}: sem um servidor no ar
 * ele não cria banco nenhum. Do 3 em diante o executável está na raiz da pasta e restaura
 * embedded, sem servidor.
 */
class GbakBundledTest {

    private static void criar(Path base, String versao, String sub, String nome) throws IOException {
        Path dir = sub.isEmpty() ? base.resolve("FIREBIRD").resolve(versao)
                                 : base.resolve("FIREBIRD").resolve(versao).resolve(sub);
        Files.createDirectories(dir);
        Files.createFile(dir.resolve(nome));
    }

    @Test
    void acha_o_executavel_na_raiz_da_pasta(@TempDir Path base) throws IOException {
        criar(base, "Firebird-5.0.4.manual", "", "gbak.exe");

        String[] r = AppWorker.acharGbakBundled(base.toString(), "gbak.exe");
        assertTrue(r[0].endsWith("Firebird-5.0.4.manual" + java.io.File.separator + "gbak.exe"), r[0]);
        assertTrue(r[1].endsWith("Firebird-5.0.4.manual"), r[1]);
    }

    @Test
    void acha_o_executavel_em_bin_no_layout_antigo(@TempDir Path base) throws IOException {
        criar(base, "Firebird-2.5.9.manual", "bin", "gbak.exe");

        String[] r = AppWorker.acharGbakBundled(base.toString(), "gbak.exe");
        assertTrue(r[0].contains("bin"), r[0]);
        // O FIREBIRD home é a pasta da versão, não o bin.
        assertTrue(r[1].endsWith("Firebird-2.5.9.manual"), r[1]);
    }

    @Test
    void a_versao_mais_nova_ganha_do_2_5(@TempDir Path base) throws IOException {
        // É o caso real da máquina: o 2.5 tem bin/gbak.exe e o 5.0 tem gbak.exe na raiz.
        criar(base, "Firebird-2.5.9.manual", "bin", "gbak.exe");
        criar(base, "Firebird-5.0.4.manual", "", "gbak.exe");

        String[] r = AppWorker.acharGbakBundled(base.toString(), "gbak.exe");
        assertTrue(r[0].contains("Firebird-5.0.4"), "deveria preferir o 5.0, veio: " + r[0]);
    }

    @Test
    void o_3_0_14_tambem_e_procurado(@TempDir Path base) throws IOException {
        // A lista de versões não tinha o 3.0.14, que é o empacotado — só o "Firebird-3.0.manual".
        criar(base, "Firebird-3.0.14.manual", "", "gbak.exe");

        String[] r = AppWorker.acharGbakBundled(base.toString(), "gbak.exe");
        assertTrue(r[0].contains("Firebird-3.0.14"), r[0]);
    }

    @Test
    void sem_nenhum_pacote_devolve_nulo(@TempDir Path base) {
        assertNull(AppWorker.acharGbakBundled(base.toString(), "gbak.exe"));
    }

    @Test
    void o_binario_do_linux_tambem_e_achado(@TempDir Path base) throws IOException {
        criar(base, "Firebird-4.0.6.manual", "", "gbak");

        String[] r = AppWorker.acharGbakBundled(base.toString(), "gbak");
        assertEquals("gbak", Path.of(r[0]).getFileName().toString());
    }
}
