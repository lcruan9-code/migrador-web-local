package br.com.lcsistemas.syspdv.relatorio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O número do job vai assinado no arquivo entregue e é a ponte com a solicitação do portal.
 * A propriedade que importa é uma só: <b>nunca repetir</b> — duas entregas com o mesmo
 * número desfariam a ligação.
 */
class NumeradorJobsTest {

    @TempDir Path dir;

    private NumeradorJobs numerador() {
        return new NumeradorJobs(dir.resolve("numero-job.txt").toFile(), dir.resolve("logs").toFile());
    }

    @Test
    void semArquivoNemLogs_comecaEm1EPersiste() throws Exception {
        NumeradorJobs n = numerador();
        assertEquals(1, n.proximoNumero());
        assertEquals(2, n.proximoNumero());
        assertEquals("2", new String(Files.readAllBytes(dir.resolve("numero-job.txt")), StandardCharsets.UTF_8));
    }

    @Test
    void outraInstancia_continuaDeOndeParou() {
        numerador().proximoNumero();
        numerador().proximoNumero();
        assertEquals(3, numerador().proximoNumero(), "reiniciar o worker não pode zerar o contador");
    }

    @Test
    void arquivoCorrompido_recomecaDoMaiorNumeroNosLogs() throws Exception {
        Files.write(dir.resolve("numero-job.txt"), "lixo".getBytes(StandardCharsets.UTF_8));
        File logs = dir.resolve("logs").toFile();
        logs.mkdirs();
        Files.write(new File(logs, "20261211_100000_hos_aaaaaaaa_CONCLUIDO.log").toPath(),
            "Sistema: hos\nJob:     aaaa\nNumero:  57\nQuando:  x\n".getBytes(StandardCharsets.UTF_8));
        Files.write(new File(logs, "20261211_110000_hos_bbbbbbbb_ERRO.log").toPath(),
            "Sistema: hos\nJob:     bbbb\nNumero:  12\n".getBytes(StandardCharsets.UTF_8));
        Files.write(new File(logs, "20260901_110000_hos_cccccccc_ERRO.log").toPath(),
            "Sistema: hos\nJob:     cccc\n".getBytes(StandardCharsets.UTF_8));   // log antigo, sem número

        assertEquals(58, numerador().proximoNumero());
    }

    @Test
    void chamadasConcorrentes_naoRepetemNumero() throws Exception {
        NumeradorJobs n = numerador();
        List<Long> obtidos = new CopyOnWriteArrayList<>();
        Thread[] ts = new Thread[8];
        for (int i = 0; i < ts.length; i++) {
            ts[i] = new Thread(() -> { for (int k = 0; k < 25; k++) obtidos.add(n.proximoNumero()); });
            ts[i].start();
        }
        for (Thread t : ts) t.join();
        Set<Long> unicos = new HashSet<>(obtidos);
        assertEquals(200, unicos.size(), "número repetido sob concorrência");
        assertEquals(200L, Collections.max(unicos));
    }

    @Test
    void linhaAssinatura_formatoEstavel() {
        String l = NumeradorJobs.linhaAssinatura(123, "5de9b004-aaaa", "link pro", "2026-12-11T10:00:00");
        assertEquals("-- MIGRADOR-LC job=123 id=5de9b004-aaaa sistema=linkpro gerado=2026-12-11T10:00:00", l);
        assertTrue(l.startsWith("--"), "precisa ser comentário SQL");
    }
}
