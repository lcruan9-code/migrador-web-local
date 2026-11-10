package br.com.lcsistemas.syspdv;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A faxina que roda no fim de cada job — e a coisa que ela nunca pode apagar.
 *
 * <p>Terminada a migração, o arquivo que o operador subiu e o banco extraído dele viram
 * peso morto: no caso medido em 10/11/2026 eram <b>8 GB por job</b>, e duas tentativas do
 * mesmo arquivo levaram o disco a 94%. Quando o disco lota, o H2 se autofecha no meio da
 * migração e a falha não parece ser de disco.
 *
 * <p><b>Mas o .sql entregue nasce DENTRO da mesma pasta</b>
 * ({@code sqlOut = job.tmpDir.resolve("TabelasParaImportacao.sql")}). Apagar a pasta
 * inteira ao fim do job destruiria o download do cliente — um conserto pior que o problema.
 * Por isso a regra é por exclusão, e por isso este teste existe.
 */
class FaxinaEntradasTest {

    /** Monta uma pasta de job com o que um job real deixa lá. */
    private static AppWorker.JobState jobComArquivos(Path dir) throws Exception {
        Files.write(dir.resolve("syspdv_srv.zip"), new byte[2048]);          // o upload
        Path extraido = Files.createDirectories(dir.resolve("extraido"));
        Files.write(extraido.resolve("syspdv_srv.fdb"), new byte[4096]);     // o banco extraido
        Path sql = dir.resolve("TabelasParaImportacao.sql");
        Files.write(sql, "INSERT INTO produto...".getBytes("UTF-8"));        // A ENTREGA

        AppWorker.JobState job = new AppWorker.JobState("teste-faxina", dir);
        job.sqlPath = sql;
        return job;
    }

    /**
     * <b>A trava principal.</b> O .sql que o cliente baixa tem de sobreviver, e o resto
     * tem de sair.
     */
    @Test
    void apaga_as_entradas_e_preserva_a_entrega() throws Exception {
        Path dir = Files.createTempDirectory("chunks-teste-");
        AppWorker.JobState job = jobComArquivos(dir);

        AppWorker.liberarEntradasDoJob(job);

        assertTrue(Files.exists(job.sqlPath),
            "a ENTREGA foi apagada — isso quebra o download do cliente");
        assertTrue(Files.exists(dir), "a pasta do job nao pode sumir antes da retencao");
        assertFalse(Files.exists(dir.resolve("syspdv_srv.zip")), "o upload devia ter saido");
        assertFalse(Files.exists(dir.resolve("extraido")), "o banco extraido devia ter saido");

        apagar(dir.toFile());
    }

    /**
     * O pacote LC WEB também é entrega: quando o job o gera, ele fica na mesma pasta e
     * precisa do mesmo cuidado que o .sql.
     */
    @Test
    void o_pacote_lc_web_tambem_e_preservado() throws Exception {
        Path dir = Files.createTempDirectory("chunks-teste-");
        AppWorker.JobState job = jobComArquivos(dir);
        Path rar = dir.resolve("exportacaoTabelas.zip");
        Files.write(rar, new byte[512]);
        job.rarPath = rar;

        AppWorker.liberarEntradasDoJob(job);

        assertTrue(Files.exists(rar), "o pacote LC WEB foi apagado");
        assertTrue(Files.exists(job.sqlPath), "o .sql foi apagado");
        assertFalse(Files.exists(dir.resolve("syspdv_srv.zip")), "o upload devia ter saido");

        apagar(dir.toFile());
    }

    /**
     * Job que falhou antes de gerar qualquer entrega: aí não há nada a preservar, e a
     * faxina pode levar tudo. É justamente o job que falha o que mais deixava lixo.
     */
    @Test
    void job_sem_entrega_tem_as_entradas_removidas_do_mesmo_jeito() throws Exception {
        Path dir = Files.createTempDirectory("chunks-teste-");
        Files.write(dir.resolve("syspdv_srv.zip"), new byte[2048]);
        AppWorker.JobState job = new AppWorker.JobState("teste-faxina-erro", dir);
        // sqlPath e rarPath ficam nulos, como num job que morreu no meio.

        AppWorker.liberarEntradasDoJob(job);

        assertFalse(Files.exists(dir.resolve("syspdv_srv.zip")), "o upload devia ter saido");
        assertTrue(Files.exists(dir), "a pasta em si continua, para a retencao decidir");

        apagar(dir.toFile());
    }

    /** Pasta que não existe mais, ou job sem pasta, não pode explodir no finally do job. */
    @Test
    void nao_explode_quando_nao_ha_o_que_limpar() throws Exception {
        AppWorker.liberarEntradasDoJob(null);
        AppWorker.liberarEntradasDoJob(new AppWorker.JobState("sem-pasta", null));
        Path sumiu = Files.createTempDirectory("chunks-teste-");
        apagar(sumiu.toFile());
        AppWorker.liberarEntradasDoJob(new AppWorker.JobState("pasta-apagada", sumiu));
    }

    /**
     * A faxina de pastas inteiras passou a rodar de hora em hora, e nao mais so' na subida
     * do worker. Como o .sql entregue mora dentro da pasta do job, ela nunca pode alcancar
     * uma pasta que a retencao ainda considera valida — senao o portal anuncia um download
     * que o disco ja nao tem.
     */
    @Test
    void a_faxina_de_pastas_nunca_e_mais_curta_que_a_retencao() {
        long retencaoMs = (long) ConfigRuntime.getRetencaoHoras() * 3600_000L;
        assertTrue(AppWorker.validadeTempMs() >= retencaoMs,
            "faxina apagaria a pasta antes do fim da retencao — o .sql entregue sumiria do download");
        assertTrue(AppWorker.validadeTempMs() >= 24L * 3600_000L,
            "o piso de 24h continua valendo mesmo com retencao curta");
    }

    /** Apagador proprio do teste: o de producao e' privado e nao se alarga por causa de teste. */
    private static void apagar(java.io.File f) {
        java.io.File[] filhos = f.listFiles();
        if (filhos != null) for (java.io.File c : filhos) apagar(c);
        f.delete();
    }
}
