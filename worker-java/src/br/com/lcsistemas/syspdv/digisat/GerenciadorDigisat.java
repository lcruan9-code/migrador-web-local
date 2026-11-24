package br.com.lcsistemas.syspdv.digisat;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Gerencia o ciclo de vida de uma instância efêmera de <b>MySQL 8.0</b> em Docker,
 * usada para importar o dump MongoDB do <b>DIGISAT</b> (arquivos {@code <Colecao>.bson.gz})
 * num schema relacional que os steps Digisat* leem.
 *
 * <p>É o equivalente MySQL do {@link br.com.lcsistemas.syspdv.postgres.GerenciadorPostgres}:
 * sobe um container {@code mysql:8.0}, espera o servidor aceitar conexões JDBC, roda o
 * {@link DigisatDumpImporter} e ajusta {@code config.mysqlOrigemPorta}. Destruído ao final.
 *
 * <p><b>Instância por job</b> (não estático): cada migração cria seu próprio gerenciador
 * com nome de container único, permitindo jobs concorrentes sem conflito de porta.
 *
 * <p>Fluxo:
 * <pre>
 *   GerenciadorDigisat gd = new GerenciadorDigisat(null);
 *   gd.prepararInstancia(config, zip, log);   // sobe + importa + seta config.mysqlOrigemPorta
 *   // ... engine conecta via JDBC e lê ...
 *   gd.encerrar(log);                          // docker rm -f
 * </pre>
 */
public class GerenciadorDigisat {

    private static final Logger LOG = Logger.getLogger(GerenciadorDigisat.class.getName());

    /** Mesmo label dos demais gerenciadores — usado p/ limpeza de órfãos. */
    public static final String LABEL = "migrador-job";

    private static final String IMAGEM   = "mysql:8.0";
    private static final String DATABASE = "digisat";

    // Timeouts (segundos)
    private static final long TIMEOUT_RUN   = 600;   // inclui pull da imagem na 1ª vez
    private static final long TIMEOUT_CURTO = 30;

    // Espera de readiness via JDBC
    private static final long   READY_TIMEOUT_MS = 60_000;
    private static final long   READY_SLEEP_MS   = 2_000;

    private final String  containerName;
    private volatile boolean iniciado = false;

    /**
     * @param jobId identificador opcional para rastreabilidade; se nulo, gera um único.
     */
    public GerenciadorDigisat(String jobId) {
        String base = (jobId != null && !jobId.trim().isEmpty())
            ? jobId.trim().replaceAll("[^A-Za-z0-9_-]", "")
            : Long.toHexString(System.nanoTime());
        if (base.length() > 16) base = base.substring(0, 16);
        this.containerName = "migrador-mysql-" + base;
    }

    public String getContainerName() { return containerName; }

    // =========================================================================
    //  API pública
    // =========================================================================

    /** Verifica se o Docker está disponível e respondendo. */
    public static boolean dockerDisponivel(LogCallback log) {
        try {
            DockerResult r = exec(log, false, TIMEOUT_CURTO, "docker", "version", "--format", "{{.Server.Version}}");
            if (r.exit == 0) {
                if (log != null) log.log("[Digisat] Docker disponível (server " + r.out.trim() + ").");
                return true;
            }
            if (log != null) log.log("[Digisat] Docker não respondeu (exit " + r.exit + ").");
            return false;
        } catch (Exception e) {
            if (log != null) log.log("[Digisat] Docker não encontrado: " + e.getMessage());
            return false;
        }
    }

    /**
     * Remove containers órfãos de jobs anteriores que crasharam (mesmo label).
     * Deve ser chamado no startup do worker.
     */
    public static void limparOrfaos(LogCallback log) {
        try {
            DockerResult ls = exec(log, false, TIMEOUT_CURTO,
                "docker", "ps", "-aq", "--filter", "label=" + LABEL);
            String ids = ls.out.trim();
            if (ids.isEmpty()) return;
            List<String> args = new ArrayList<>();
            args.add("docker"); args.add("rm"); args.add("-f");
            for (String id : ids.split("\\r?\\n")) {
                if (!id.trim().isEmpty()) args.add(id.trim());
            }
            exec(log, false, TIMEOUT_CURTO, args.toArray(new String[0]));
            if (log != null) log.log("[Digisat] Containers órfãos removidos.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorDigisat] limparOrfaos: " + e.getMessage());
        }
    }

    /**
     * Descompacta o ZIP, sobe o container MySQL, importa o dump DIGISAT e ajusta
     * {@code config.mysqlOrigemPorta}/{@code mysqlOrigemHost}.
     *
     * @return {@code true} se a instância ficou pronta para conexão.
     */
    public boolean prepararInstancia(MigracaoConfig config, File zip, java.util.function.Consumer<String> logSink) {
        final LogCallback log = (logSink != null)
            ? logSink::accept
            : msg -> {};

        if (!dockerDisponivel(log)) {
            log.log("[Digisat] ❌ Docker é obrigatório para migrar DIGISAT (MySQL). "
                + "Instale o Docker Desktop (Windows) ou docker engine (Linux).");
            return false;
        }

        if (zip == null || !zip.isFile()) {
            log.log("[Digisat] ❌ Arquivo ZIP não encontrado: " + zip);
            return false;
        }

        // 1. Descompactar o ZIP num diretório temporário (os .bson.gz ficam na raiz)
        Path dumpDir;
        try {
            dumpDir = descompactar(zip, log);
        } catch (Exception e) {
            log.log("[Digisat] ❌ Falha ao descompactar o ZIP: " + e.getMessage());
            return false;
        }

        // 2. docker run -d com retry de porta (Windows/WinNAT pode reservar faixas)
        int porta = -1;
        for (int tentativa = 1; tentativa <= 8 && porta < 0; tentativa++) {
            int p = portaLivre();
            if (p <= 0) continue;
            // Limpa qualquer resíduo da tentativa anterior com este nome
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            log.log("[Digisat] Subindo container " + containerName + " (porta " + p
                + ") — pode levar minutos no 1º uso (download da imagem)...");
            DockerResult run = exec(log, true, TIMEOUT_RUN,
                "docker", "run", "-d",
                "--name", containerName,
                "--label", LABEL + "=" + containerName,
                "-e", "MYSQL_ROOT_PASSWORD=" + config.getMysqlOrigemSenha(),
                "-e", "MYSQL_DATABASE=" + DATABASE,
                "-p", "127.0.0.1:" + p + ":3306",
                IMAGEM);
            if (run.exit == 0) { porta = p; break; }
            String o = (run.out == null ? "" : run.out.toLowerCase());
            boolean erroPorta = o.contains("ports are not available")
                             || o.contains("bind") || o.contains("address already in use")
                             || o.contains("permission");
            if (erroPorta) {
                log.log("[Digisat] Porta " + p + " indisponível (WinNAT?) — tentando outra...");
                continue;
            }
            log.log("[Digisat] ❌ Falha ao subir container: " + run.out.trim());
            return false;   // erro não relacionado a porta — aborta
        }
        if (porta < 0) {
            log.log("[Digisat] ❌ Não foi possível alocar porta para o container após várias tentativas.");
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            return false;
        }
        iniciado = true; // container existe — precisa de teardown mesmo se etapas seguintes falharem

        // Ajusta a porta/host na config para que buildUrlMysqlOrigem aponte ao container
        config.setMysqlOrigemPorta(porta);
        config.setMysqlOrigemHost("localhost");

        // 3. Esperar o servidor aceitar conexões JDBC (retry por ~60s) e importar
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try { Class.forName("com.mysql.jdbc.Driver"); } catch (ClassNotFoundException ignored) {}
        }

        Connection conn = esperarPronto(config, log);
        if (conn == null) {
            log.log("[Digisat] ❌ Servidor MySQL não ficou pronto a tempo.");
            return false;
        }

        try {
            conn.setAutoCommit(false);
            log.log("[Digisat] Importando dump DIGISAT para o MySQL...");
            new DigisatDumpImporter(dumpDir, conn, log::log).importar();
            conn.commit();
            log.log("[Digisat] ✅ Importação concluída.");
        } catch (Exception e) {
            log.log("[Digisat] ❌ Falha ao importar o dump: " + e.getMessage());
            try { conn.rollback(); } catch (Exception ignored) {}
            return false;
        } finally {
            try { conn.close(); } catch (Exception ignored) {}
        }

        log.log("[Digisat] Instância pronta: " + config.buildUrlMysqlOrigem());
        return true;
    }

    /** Para e remove o container desta instância (se foi iniciado por este gerenciador). */
    public void encerrar(LogCallback log) {
        if (!iniciado) return;
        try {
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            if (log != null) log.log("[Digisat] Container " + containerName + " removido.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorDigisat] encerrar: " + e.getMessage());
        } finally {
            iniciado = false;
        }
    }

    // =========================================================================
    //  Internos
    // =========================================================================

    /** Tenta abrir uma conexão JDBC repetidamente até o MySQL aceitar (ou timeout). */
    private Connection esperarPronto(MigracaoConfig config, LogCallback log) {
        long fim = System.currentTimeMillis() + READY_TIMEOUT_MS;
        int tentativa = 0;
        String url = config.buildUrlMysqlOrigem();
        while (System.currentTimeMillis() < fim) {
            tentativa++;
            try {
                Connection c = DriverManager.getConnection(url,
                    config.getMysqlOrigemUsuario(), config.getMysqlOrigemSenha());
                log.log("[Digisat] Servidor MySQL pronto (tentativa " + tentativa + ").");
                return c;
            } catch (Exception ignored) {
                dormir(READY_SLEEP_MS);
            }
        }
        return null;
    }

    /** Descompacta o ZIP num diretório temporário; os .bson.gz ficam na raiz. */
    private Path descompactar(File zip, LogCallback log) throws Exception {
        Path destino = Files.createTempDirectory("digisat-dump-");
        int total = 0;
        // Files.copy(InputStream, Path) NÃO fecha o stream de origem — o ZipInputStream
        // permanece aberto para a próxima entrada.
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zip.toPath()))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) { zis.closeEntry(); continue; }
                // Usa só o nome do arquivo (achata qualquer subpasta) — os .bson.gz estão na raiz
                String nome = new File(entry.getName()).getName();
                Path alvo = destino.resolve(nome);
                Files.copy(zis, alvo, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                total++;
                zis.closeEntry();
            }
        }
        log.log("[Digisat] ZIP descompactado: " + total + " arquivo(s) em " + destino);
        return destino;
    }

    private static int portaLivre() {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        } catch (Exception e) {
            return -1;
        }
    }

    private static void dormir(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    /** Resultado de um comando externo. */
    private static final class DockerResult {
        final int exit;
        final String out;
        DockerResult(int exit, String out) { this.exit = exit; this.out = out; }
    }

    /**
     * Executa um comando externo (docker/...), captura stdout+stderr e aguarda
     * até {@code timeoutSec}. Se {@code streamToLog}, ecoa cada linha no log.
     * Nunca lança: falhas viram {@code DockerResult} com exit -1.
     */
    private static DockerResult exec(LogCallback log, boolean streamToLog, long timeoutSec, String... args) {
        try {
            ProcessBuilder pb = new ProcessBuilder(args);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            final StringBuilder sb = new StringBuilder();
            // A saida e' drenada em OUTRA thread de proposito. Lendo aqui, o readLine() fica
            // preso ate' o processo morrer — e entao o waitFor abaixo NUNCA e' alcancado,
            // deixando o timeout declarado inalcancavel. Foi assim que um `docker version`
            // pendurado (Docker Desktop meio morto) travou o worker em 24/11/2026: a
            // requisicao nunca respondia, a Cloudflare cortava em 524, e o portal so' dizia
            // "Failed to fetch".
            Thread dreno = new Thread(() -> {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(p.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        synchronized (sb) { sb.append(line).append('\n'); }
                        if (streamToLog && log != null) log.log("    " + line);
                    }
                } catch (Exception ignorado) { /* processo morreu: fim da leitura */ }
            });
            dreno.setDaemon(true);
            dreno.start();

            boolean done = p.waitFor(timeoutSec, TimeUnit.SECONDS);
            if (!done) {
                p.destroyForcibly();   // fecha o cano e solta o dreno
                dreno.join(2000);
                return new DockerResult(-1, textoDe(sb) + "\n[timeout após " + timeoutSec + "s]");
            }
            dreno.join(5000);   // deixa terminar de ler o que ja' saiu
            return new DockerResult(p.exitValue(), textoDe(sb));
        } catch (Exception e) {
            return new DockerResult(-1, "exec falhou: " + e.getMessage());
        }
    }

    /** Le o buffer que o dreno preenche, sem corrida. */
    private static String textoDe(StringBuilder sb) {
        synchronized (sb) { return sb.toString(); }
    }
}
