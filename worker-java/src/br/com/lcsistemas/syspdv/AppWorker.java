package br.com.lcsistemas.syspdv;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.relatorio.*;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird;
import br.com.lcsistemas.syspdv.sql.ReferenceData;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Servidor HTTP local para o Portal de Migração LC.
 * Porta 8080. Recebe upload do .FDB, roda a engine e serve o .sql gerado.
 *
 * POST /api/processar   — multipart com campo "sistema" + "arquivo" (.fdb/.fbk)
 * GET  /api/status/:id  — status, progresso e logs do job
 * GET  /api/download/:id — download do TabelasParaImportacao.sql
 */
public class AppWorker {

    private static final int    PORT = resolvePort();
    private static final ObjectMapper JSON = new ObjectMapper();

    static final Map<String, JobState> JOBS      = new ConcurrentHashMap<>();
    static final Map<String, Path>     CHUNK_DIRS = new ConcurrentHashMap<>();
    // Buffer de logs da RECEPÇÃO do upload (por jobId), drenado para o job no finalize.
    // Assim o histórico do job começa "desde o upload", sem criar JobState antes da hora.
    static final Map<String, List<String>> UPLOAD_LOGS = new ConcurrentHashMap<>();

    // ── Fila de migração (limite = ConfigRuntime.concorrencia) ────────────────
    static final BlockingQueue<String>          FILA     = new LinkedBlockingQueue<>();
    static final Map<String, TarefaInfo>        TAREFAS  = new ConcurrentHashMap<>();
    static final AtomicInteger                  RODANDO  = new AtomicInteger(0);
    /** Histórico das últimas durações (segundos) — base do ETA; persistido. */
    static final Deque<Long>                    DURACOES = new ArrayDeque<>();
    static final int                            HIST_MAX = 20;
    static final long                           ETA_DEFAULT_SEG = 900; // 15 min sem histórico
    private static final File DURACOES_ARQ =
        new File(System.getProperty("user.dir"), "duracoes.json");
    /** Pasta com o log completo de cada migração (para análise; pode apagar depois). */
    static final File LOGS_DIR = new File(System.getProperty("user.dir"), "logs-migracoes");

    /** Parâmetros de uma migração enfileirada, executados quando há vaga. */
    static class TarefaInfo {
        final String sistema; final String path; final MultipartData data;
        TarefaInfo(String sistema, String path, MultipartData data) {
            this.sistema = sistema; this.path = path; this.data = data;
        }
    }

    public static void main(String[] args) throws IOException {
        // Escuta so' em loopback por padrao. Antes era 0.0.0.0, ou seja, o worker
        // ficava alcancavel por QUALQUER maquina da rede local (escritorio, Wi-Fi de
        // cliente), sem passar pelo tunel — e sem autenticacao de usuario. O
        // cloudflared conecta de dentro da propria maquina, entao o tunel continua
        // funcionando. BIND_ADDR=0.0.0.0 reabre o acesso pela LAN quando for
        // deliberado (ex.: testar pelo celular na rede local).
        String bindAddr = System.getenv("BIND_ADDR");
        if (bindAddr == null || bindAddr.trim().isEmpty()) bindAddr = "127.0.0.1";
        HttpServer server = HttpServer.create(new InetSocketAddress(bindAddr, PORT), 0);
        System.out.println("[Worker] Escutando em " + bindAddr + ":" + PORT);
        server.createContext("/health",       new HealthHandler());
        server.createContext("/diag",         new DiagHandler());
        server.createContext("/api/processar", new ProcessarHandler());
        server.createContext("/api/status",    new StatusHandler());
        server.createContext("/api/download",  new DownloadHandler());
        server.createContext("/api/cidades",   new CidadesHandler());
        server.createContext("/api/estados",   new EstadosHandler());
        server.createContext("/api/chunk",     new ChunkHandler());
        server.createContext("/api/chunk-aux", new ChunkAuxHandler());
        server.createContext("/api/finalize",  new FinalizeHandler());
        server.createContext("/api/gestores/locais", new GestoresLocaisHandler());
        server.createContext("/api/fila",         new FilaHandler());
        server.createContext("/api/metrics",      new MetricsHandler());
        server.createContext("/api/admin/config",    new AdminConfigHandler());
        server.createContext("/api/admin/jobs",      new AdminJobsHandler());
        server.createContext("/api/admin/historico", new AdminHistoricoHandler());
        server.createContext("/api/admin/entregas",  new AdminEntregasHandler());
        server.createContext("/api/admin/tokens",    new AdminTokensHandler());
        server.createContext("/api/relatorio/resumo",    new RelatorioResumoHandler());
        server.createContext("/api/relatorio/migracoes", new RelatorioMigracoesHandler());
        server.createContext("/api/relatorio/migracao",  new RelatorioMigracaoHandler());
        server.createContext("/api/relatorio/status",     new RelatorioStatusHandler());
        server.createContext("/api/cancel",           new CancelHandler());
        server.createContext("/api/admin/cancel",     new AdminCancelHandler());
        server.createContext("/api/unificar/inspecionar", new UnificarInspecionarHandler());
        server.createContext("/api/unificar/inspecao", new UnificarInspecaoStatusHandler());
        server.createContext("/api/unificar/executar", new UnificarExecutarHandler());
        server.createContext("/api/unificar/execucao", new UnificarExecucaoStatusHandler());
        server.createContext("/api/extrair/executar",  new ExtrairExecutarHandler());
        server.createContext("/api/extrair/execucao",  new ExtrairExecucaoStatusHandler());
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        System.out.println("[AppWorker] Rodando em http://localhost:" + PORT);
        System.out.println("[AppWorker] Aguardando jobs do portal...");

        // Fila de migração (limite ConfigRuntime.concorrencia) + limpeza agendada
        carregarDuracoes();
        iniciarDispatcher();
        iniciarLimpezaAgendada();

        // Pré-aquece o Firebird em background para evitar a primeira migração ficar
        // parada aguardando subida/verificação do serviço.
        Thread warmup = new Thread(() -> {
            try {
                MigracaoConfig warmConfig = new MigracaoConfig();
                String baseDir = System.getProperty("user.dir");
                warmConfig.setFbHost("localhost");
                warmConfig.setFbPorta("3050");
                warmConfig.setPastaFirebird(new java.io.File(baseDir, "FIREBIRD").getAbsolutePath());
                GerenciadorFirebird.garantirConectividade(warmConfig, msg -> System.out.println("[AppWorker] " + msg));
            } catch (Exception e) {
                System.out.println("[AppWorker] Warmup Firebird ignorado: " + e.getMessage());
            }
        }, "firebird-warmup");
        warmup.setDaemon(true);
        warmup.start();

        // Limpa containers PostgreSQL órfãos de jobs anteriores (se Docker existir).
        Thread pgCleanup = new Thread(() -> {
            try {
                br.com.lcsistemas.syspdv.postgres.GerenciadorPostgres.limparOrfaos(
                    msg -> System.out.println("[AppWorker] " + msg));
            } catch (Exception e) {
                System.out.println("[AppWorker] Limpeza Postgres ignorada: " + e.getMessage());
            }
        }, "postgres-cleanup");
        pgCleanup.setDaemon(true);
        pgCleanup.start();

        Thread faxina = new Thread(() -> limparTemporariosAntigos(), "faxina-temp");
        faxina.setDaemon(true);
        faxina.start();
    }

    /** Onde fica o arquivo entregue de um job de unificação. */
    static Path pastaEntrega(String jobId) {
        String seguro = jobId.replaceAll("[^A-Za-z0-9_-]", "_");
        return resolverWorkDir().resolve("entregas").resolve(seguro);
    }

    /** Procura o arquivo entregue em disco, para o caso de o mapa ter se perdido. */
    static Path procurarEntrega(String jobId) {
        try {
            java.io.File dir = pastaEntrega(jobId).toFile();
            java.io.File[] arquivos = dir.listFiles(f -> f.isFile()
                    && (f.getName().endsWith(".zip") || f.getName().endsWith(".sql")));
            if (arquivos == null || arquivos.length == 0) return null;
            java.io.File escolhido = arquivos[0];
            for (java.io.File f : arquivos) {          // o .zip tem prioridade
                if (f.getName().endsWith(".zip")) { escolhido = f; break; }
            }
            return escolhido.toPath();
        } catch (Exception e) {
            return null;
        }
    }

    /** Um dia — piso da faxina; o teto quem manda e' a retencao configurada. */
    private static final long VALIDADE_TEMP_MS = 24L * 60 * 60 * 1000;

    /**
     * Idade minima para uma pasta de job poder ser apagada inteira.
     *
     * <p><b>Nunca menor que a retencao configurada</b> ({@code RETENCAO_HORAS}, 48h por
     * padrao): o {@code TabelasParaImportacao.sql} entregue mora DENTRO da pasta do job,
     * entao varrer com 24h apagaria um download que o portal ainda anuncia por mais 24h.
     *
     * <p>Antes de 10/11/2026 isso nao doia porque esta faxina so' rodava na subida do
     * worker, e quase nunca pegava um job exatamente nessa janela. Ao passar a rodar de
     * hora em hora ela ficaria certeira — por isso o piso virou o maior dos dois.
     */
    static long validadeTempMs() {
        return Math.max(VALIDADE_TEMP_MS, (long) ConfigRuntime.getRetencaoHoras() * 3600_000L);
    }

    /**
     * Apaga as pastas de trabalho de jobs velhos ({@code chunks-*} e {@code mig-*}).
     *
     * Cada unificação deixa em disco o backup enviado, os .sql extraídos dele e o
     * arquivo entregue — no caso real da MDV isso passa de 6 GB por rodada. Sem
     * faxina o disco lota em poucos testes, e quando lota o Docker começa a
     * responder erro 500 e a migração falha por um motivo que não parece ser disco.
     */
    static void limparTemporariosAntigos() {
        long liberadoMb = 0;
        int apagadas = 0;
        // Duas bases, de proposito: chunks-/mig- ficam no workdir, mas o H2 do modo SQL
        // grava em "/tmp/h2-<uuid>" (MigracaoEngine), que no Windows cai em C:\tmp — fora
        // do workdir. Varrer so' uma das duas foi o que deixou o disco encher.
        for (java.io.File base : basesTemporarias()) {
            try {
                java.io.File[] pastas = base.listFiles(f -> f.isDirectory() && ehPastaDeJob(f.getName()));
                if (pastas == null) continue;

                long limite = System.currentTimeMillis() - validadeTempMs();
                for (java.io.File pasta : pastas) {
                    if (pasta.lastModified() >= limite) continue;   // ainda pode estar em uso
                    long mb = tamanhoMb(pasta);
                    if (apagarRecursivo(pasta)) { apagadas++; liberadoMb += mb; }
                }
            } catch (Exception e) {
                System.out.println("[AppWorker] Faxina ignorada em " + base + ": " + e.getMessage());
            }
        }
        if (apagadas > 0) {
            System.out.println("[AppWorker] Faxina: " + apagadas + " pasta(s) de job antiga(s) removida(s), "
                    + liberadoMb + " MB liberados.");
        }
    }

    /**
     * Pastas de trabalho que a faxina pode apagar.
     *
     * <p>{@code h2-} entrou em 14/09/2026. O engine apaga o diretorio do H2 no finally,
     * mas job que morre feio (worker reiniciado, processo morto) nunca chega la' e deixa
     * o banco inteiro no disco — media de 4 a 5 GB por job grande. Em 14/09 havia 14 GB
     * de sobras de jobs de 09 e 10/09, com 3,5 GB livres em C:, e a migracao do cliente
     * falhou com "MVStoreException: This store is closed": o H2 ficou sem disco no meio
     * e se autofechou. A falha se realimenta — cada job que morre deixa mais lixo e
     * aumenta a chance do proximo morrer.
     */
    private static boolean ehPastaDeJob(String nome) {
        return nome.startsWith("chunks-") || nome.startsWith("mig-") || nome.startsWith("h2-");
    }

    /** Workdir (chunks-/mig-) + a raiz onde o H2 do modo SQL grava ("/tmp"), sem repetir. */
    private static java.util.List<java.io.File> basesTemporarias() {
        java.util.LinkedHashMap<String, java.io.File> bases = new java.util.LinkedHashMap<>();
        for (java.io.File b : new java.io.File[]{ resolverWorkDir().toFile(), new java.io.File("/tmp") }) {
            try {
                if (b != null && b.isDirectory()) bases.put(b.getCanonicalPath(), b);
            } catch (Exception ignored) { }
        }
        return new java.util.ArrayList<>(bases.values());
    }

    private static long tamanhoMb(java.io.File f) {
        long bytes = 0;
        java.io.File[] filhos = f.listFiles();
        if (filhos != null) for (java.io.File c : filhos) {
            bytes += c.isDirectory() ? tamanhoMb(c) * 1_048_576L : c.length();
        }
        return bytes / 1_048_576L;
    }

    private static boolean apagarRecursivo(java.io.File f) {
        java.io.File[] filhos = f.listFiles();
        if (filhos != null) for (java.io.File c : filhos) apagarRecursivo(c);
        return f.delete();
    }

    private static int resolvePort() {
        String raw = System.getenv("PORT");
        if (raw == null || raw.trim().isEmpty()) {
            return 8080;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return 8080;
        }
    }

    // =========================================================================
    //  GET /health
    // =========================================================================

    static class HealthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
                respond(ex, 405, err("Método não permitido")); return;
            }
            respond(ex, 200, "{\"ok\":true,\"build\":\"2025-04-25-gbak-v13\"}");
        }
    }

    // =========================================================================
    //  GET /diag  — diagnóstico do ambiente (Firebird, binários, portas)
    // =========================================================================

    static class DiagHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            // SEM ISTO O /diag ERA PUBLICO. Medido em 2026-09-02 pelo tunel: HTTP 200
            // para qualquer visitante, devolvendo portas, processos, caminhos internos
            // e — o pior — o resultado do teste de senhas do SYSDBA
            // ("senha='masterkey' -> Auth OK"), ou seja, publicando a credencial do
            // banco na internet. Ferramenta de diagnostico exige admin.
            if (!adminOk(ex)) { respond(ex, 401, err("nao autorizado")); return; }

            StringBuilder sb = new StringBuilder();
            sb.append("=== DIAG AppWorker ===\n\n");

            sb.append("--- Resolução de localhost ---\n");
            try {
                java.net.InetAddress[] addrs = java.net.InetAddress.getAllByName("localhost");
                for (java.net.InetAddress a : addrs) sb.append("  " + a + "\n");
            } catch (Exception e) {
                sb.append("  erro: " + e.getMessage() + "\n");
            }

            sb.append("\n--- Porta 3050 ---\n");
            // IPv4 explícito
            try (java.net.Socket s = new java.net.Socket()) {
                s.connect(new java.net.InetSocketAddress("127.0.0.1", 3050), 1000);
                sb.append("127.0.0.1:3050 = ABERTA\n");
            } catch (Exception e) {
                sb.append("127.0.0.1:3050 = FECHADA (" + e.getMessage() + ")\n");
            }
            // IPv6 explícito
            try (java.net.Socket s = new java.net.Socket()) {
                s.connect(new java.net.InetSocketAddress("::1", 3050), 1000);
                sb.append("::1:3050 = ABERTA\n");
            } catch (Exception e) {
                sb.append("::1:3050 = FECHADA (" + e.getMessage() + ")\n");
            }
            // localhost genérico
            try (java.net.Socket s = new java.net.Socket()) {
                s.connect(new java.net.InetSocketAddress("localhost", 3050), 1000);
                sb.append("localhost:3050 = ABERTA\n");
            } catch (Exception e) {
                sb.append("localhost:3050 = FECHADA (" + e.getMessage() + ")\n");
            }

            sb.append("\n--- /proc/net/tcp (porta 3050 = 0BEA hex) ---\n");
            try (java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.FileReader("/proc/net/tcp"))) {
                String line;
                sb.append(br.readLine() + "\n"); // header
                while ((line = br.readLine()) != null) {
                    if (line.contains(":0BEA") || line.contains(":0bea")) {
                        sb.append(line + "\n");
                    }
                }
            } catch (Exception e) {
                sb.append("/proc/net/tcp error: " + e.getMessage() + "\n");
            }
            try (java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.FileReader("/proc/net/tcp6"))) {
                String line;
                sb.append("\n/proc/net/tcp6 (porta 3050):\n");
                sb.append(br.readLine() + "\n");
                while ((line = br.readLine()) != null) {
                    if (line.contains(":0BEA") || line.contains(":0bea")) {
                        sb.append(line + "\n");
                    }
                }
            } catch (Exception e) {
                sb.append("/proc/net/tcp6 error: " + e.getMessage() + "\n");
            }

            sb.append("\n--- Binários Firebird ---\n");
            for (String p : new String[]{
                    "/usr/sbin/firebird", "/usr/sbin/fbguard", "/usr/sbin/fb_inet_server",
                    "/usr/lib/firebird/3.0/bin/fbguard", "/usr/lib/firebird/3.0/bin/fb_inet_server",
                    "/usr/bin/gbak", "/usr/bin/isql-fb", "/usr/bin/gsec"}) {
                java.io.File f = new java.io.File(p);
                if (f.exists()) sb.append(p + " [" + (f.canExecute() ? "exec" : "no-exec") + "]\n");
            }

            sb.append("\n--- /app/FIREBIRD ---\n");
            appendDir(sb, new java.io.File("/app/FIREBIRD"), 3, "");

            sb.append("\n--- Security DB ---\n");
            for (String p : new String[]{
                    "/var/lib/firebird/3.0/system/security3.fdb",
                    "/var/lib/firebird/3.0/security/security3.fdb",
                    "/var/lib/firebird/3.0/security3.fdb"}) {
                java.io.File f = new java.io.File(p);
                sb.append(p + ": " + (f.exists() ? "OK (" + f.length() + " bytes)" : "MISSING") + "\n");
            }

            sb.append("\n--- Processos ---\n");
            try {
                Process proc = new ProcessBuilder("ps", "aux").redirectErrorStream(true).start();
                java.io.BufferedReader br = new java.io.BufferedReader(
                        new java.io.InputStreamReader(proc.getInputStream()));
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.toLowerCase().contains("firebird") || line.contains("fbguard")
                            || line.contains("fb_inet") || line.contains("fbserver")) {
                        sb.append(line + "\n");
                    }
                }
                proc.waitFor();
            } catch (Exception e) {
                sb.append("ps error: " + e.getMessage() + "\n");
            }

            sb.append("\n--- init.d status ---\n");
            try {
                Process proc = new ProcessBuilder("/etc/init.d/firebird3.0", "status")
                        .redirectErrorStream(true).start();
                java.io.BufferedReader br = new java.io.BufferedReader(
                        new java.io.InputStreamReader(proc.getInputStream()));
                String line;
                while ((line = br.readLine()) != null) sb.append(line + "\n");
                proc.waitFor();
            } catch (Exception e) {
                sb.append("init.d error: " + e.getMessage() + "\n");
            }

            sb.append("\n--- Sockets TCP ouvindo ---\n");
            for (String[] cmd : new String[][]{{"ss", "-tlnp"}, {"netstat", "-tlnp"}}) {
                try {
                    Process proc = new ProcessBuilder(cmd).redirectErrorStream(true).start();
                    java.io.BufferedReader br = new java.io.BufferedReader(
                            new java.io.InputStreamReader(proc.getInputStream()));
                    String line;
                    boolean found = false;
                    while ((line = br.readLine()) != null) {
                        sb.append(line + "\n");
                        found = true;
                    }
                    proc.waitFor();
                    if (found) break;
                } catch (Exception e) {
                    sb.append(cmd[0] + " error: " + e.getMessage() + "\n");
                }
            }

            sb.append("\n--- Firebird log ---\n");
            for (String logPath : new String[]{
                    "/var/log/firebird/firebird3.0.log",
                    "/var/lib/firebird/3.0/firebird.log",
                    "/tmp/firebird.log"}) {
                java.io.File f = new java.io.File(logPath);
                if (f.exists()) {
                    sb.append("=== " + logPath + " (last 30 lines) ===\n");
                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r")) {
                        long len = raf.length();
                        long pos = Math.max(0, len - 4096);
                        raf.seek(pos);
                        byte[] buf = new byte[(int)(len - pos)];
                        raf.readFully(buf);
                        String[] lines = new String(buf, StandardCharsets.UTF_8).split("\n");
                        int start = Math.max(0, lines.length - 30);
                        for (int i = start; i < lines.length; i++) sb.append(lines[i] + "\n");
                    } catch (Exception e) {
                        sb.append("read error: " + e.getMessage() + "\n");
                    }
                    break;
                } else {
                    sb.append(logPath + ": MISSING\n");
                }
            }

            sb.append("\n--- Teste Auth SYSDBA (Jaybird) ---\n");
            try { Class.forName("org.firebirdsql.jdbc.FBDriver"); } catch (Exception ignore) {}
            String[] testPasswords = {"masterkey", "", "masterke", "sysdba", "SYSDBA"};
            String[] authPlugins   = {"Srp256", "Legacy_Auth"};
            for (String plugin : authPlugins) {
                for (String pass : testPasswords) {
                    String testUrl = "jdbc:firebirdsql://localhost:3050/tmp/auth_test_"
                        + System.currentTimeMillis() + ".fdb?authPlugins=" + plugin + "&wireCrypt=DISABLED";
                    try {
                        java.sql.DriverManager.setLoginTimeout(3);
                        java.sql.Connection tc = java.sql.DriverManager.getConnection(testUrl, "SYSDBA", pass);
                        tc.close();
                        sb.append("[" + plugin + "] senha='" + pass + "' → AUTH+DB OK\n");
                    } catch (Exception e) {
                        String msg = e.getMessage() == null ? "" : e.getMessage();
                        boolean authFail = msg.contains("335544472") || msg.contains("not defined") || msg.contains("isc_login");
                        sb.append("[" + plugin + "] senha='" + pass + "' → " +
                            (authFail ? "AUTH FAIL" : "Auth OK / DB err: " + msg.substring(0, Math.min(100, msg.length()))) + "\n");
                    }
                }
            }

            sb.append("\n--- firebird.conf (sem comentários) ---\n");
            try (java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.FileReader("/etc/firebird/3.0/firebird.conf"))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String t = line.trim();
                    if (!t.isEmpty() && !t.startsWith("#")) sb.append(line + "\n");
                }
            } catch (Exception e) {
                sb.append("firebird.conf error: " + e.getMessage() + "\n");
            }

            byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
        }

        private void appendDir(StringBuilder sb, java.io.File dir, int depth, String indent) {
            if (!dir.exists()) { sb.append(indent + dir.getAbsolutePath() + ": NOT FOUND\n"); return; }
            java.io.File[] files = dir.listFiles();
            if (files == null) return;
            for (java.io.File f : files) {
                sb.append(indent + f.getName() + (f.isDirectory() ? "/" : "") + "\n");
                if (f.isDirectory() && depth > 1) appendDir(sb, f, depth - 1, indent + "  ");
            }
        }
    }

    // =========================================================================
    //  POST /api/processar  (multipart/form-data)
    // =========================================================================

    static class ProcessarHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                respond(ex, 405, err("Método não permitido")); return;
            }

            try {
                long t0 = System.currentTimeMillis();
                String contentType = ex.getRequestHeaders().getFirst("Content-Type");
                String boundary    = extractBoundary(contentType);

                // Cria workdir antes do parse para que o streaming grave direto nele.
                // No Linux/Docker: /app/fdb-work (chmod 777) — acessível pelo Firebird user.
                // No Windows: temp padrão do sistema.
                java.nio.file.Path workBase = resolverWorkDir();
                Path tmpDir = Files.createTempDirectory(workBase, "migrador-");
                tmpDir.toFile().setReadable(true, false);
                tmpDir.toFile().setExecutable(true, false);

                // Streaming multipart: grava o .fdb direto em disco — sem readAllBytes() em memória.
                MultipartData data = parseMultipartStreaming(ex.getRequestBody(), boundary, tmpDir);
                String sistema  = data.sistema  != null ? data.sistema  : "syspdv";
                String filename = data.filename != null ? data.filename : "banco.fdb";

                if (data.fileStreamPath == null) {
                    respond(ex, 400, err("Arquivo não recebido")); return;
                }

                Path uploadPath = java.nio.file.Paths.get(data.fileStreamPath);
                if (!Files.exists(uploadPath) || Files.size(uploadPath) == 0) {
                    respond(ex, 400, err("Arquivo vazio ou não recebido")); return;
                }
                uploadPath.toFile().setReadable(true, false);

                String jobId = UUID.randomUUID().toString();
                JobState job = new JobState(jobId, tmpDir);
                JOBS.put(jobId, job);

                // Registra a recepção do upload (histórico "desde o upload")
                long upSecs = (System.currentTimeMillis() - t0) / 1000;
                long upMb = 0; try { upMb = Files.size(uploadPath) / 1048576; } catch (Exception ignored) {}
                job.addLog("[Upload] Arquivo recebido (envio único): " + filename + " — " + upMb + " MB em " + upSecs + "s.");

                // Se for .zip/.rar, extrai antes de qualquer outro tratamento — o
                // fluxo original (inclusive a restauração .fbk abaixo) segue com o
                // arquivo de dentro, sem saber que veio compactado.
                if (br.com.lcsistemas.syspdv.util.Descompactador.ehCompactado(filename)) {
                    Path extractDir = tmpDir.resolve("extraido");
                    job.addLog("[Descompactador] Arquivo compactado recebido: " + filename);
                    Path escolhido = br.com.lcsistemas.syspdv.util.Descompactador.extrair(
                        uploadPath, extractDir,
                        br.com.lcsistemas.syspdv.util.Descompactador.extensoesDoSistema(sistema),
                        job::addLog);
                    long escolhidoMb = 0;
                    try { escolhidoMb = Files.size(escolhido) / 1048576; } catch (Exception ignored) {}
                    job.addLog("[Descompactador] Arquivo escolhido: " + escolhido.getFileName() + " — " + escolhidoMb + " MB.");
                    uploadPath = escolhido;
                    filename = escolhido.getFileName().toString();
                }

                // Se for .FBK, restaura para .FDB antes de migrar
                Path fdbPath;
                String lname = filename.toLowerCase();
                if (lname.endsWith(".fbk") || lname.endsWith(".gbk")) {
                    // O nome do upload e' CRU (vem do header Content-Disposition). Ele ja'
                    // era sanitizado para gravar os bytes (safeName, no parse multipart),
                    // mas aqui era usado sem tratamento para montar o destino do gbak —
                    // um filename com "..\" escapava de tmpDir e escrevia em qualquer
                    // pasta gravavel, por um usuario NAO autenticado da internet. Pior:
                    // um caminho UNC ("\\atacante\share\x.fbk") faria a maquina
                    // autenticar contra o servidor do atacante.
                    String base = filename.substring(0, filename.lastIndexOf('.'));
                    String fdbName = base.replaceAll("[^\\w.\\-]", "_") + ".fdb";
                    if (fdbName.isEmpty() || fdbName.equals(".fdb")) fdbName = "restaurado.fdb";
                    Path restoredPath = tmpDir.resolve(fdbName).normalize();
                    // Barreira final: o destino TEM que ficar dentro de tmpDir.
                    if (!restoredPath.startsWith(tmpDir.normalize())) {
                        throw new IOException("Nome de arquivo invalido.");
                    }
                    job.addLog("[Worker] Arquivo .FBK detectado — iniciando restauração gbak...");
                    restaurarFbk(uploadPath, restoredPath, job);
                    fdbPath = restoredPath;
                } else {
                    fdbPath = uploadPath;
                }

                iniciarMigracao(jobId, job, sistema, fdbPath.toString(), data);

                ObjectNode resp = JSON.createObjectNode();
                resp.put("jobId", jobId);
                respond(ex, 200, JSON.writeValueAsString(resp));

            } catch (Exception e) {
                e.printStackTrace();
                respond(ex, 500, err(e.getMessage()));
            }
        }
    }

    // =========================================================================
    //  GET /api/status/{jobId}
    // =========================================================================

    static class StatusHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            String jobId = lastSegment(ex.getRequestURI().getPath());
            JobState job = JOBS.get(jobId);
            if (job == null) { respond(ex, 404, err("Job não encontrado")); return; }

            ObjectNode resp = JSON.createObjectNode();
            resp.put("jobId",       job.id);
            resp.put("numero",      job.numero);   // 0 = ainda não começou a processar
            resp.put("status",      job.status);
            resp.put("progresso",   job.progresso);
            resp.put("total",       job.total);
            resp.put("posicaoFila", posicaoNaFila(job.id));  // -1 = não está aguardando
            resp.put("etaSegundos", etaSegundos(job.id));
            resp.put("rodando",     RODANDO.get());
            resp.put("aguardando",  FILA.size());
            boolean term = "CONCLUIDO".equals(job.status) || "ERRO".equals(job.status) || "CANCELADO".equals(job.status);
            resp.put("cancelando",  job.cancelSolicitado && !term);
            ArrayNode logsArr = resp.putArray("logs");
            synchronized (job.logs) { for (String l : job.logs) logsArr.add(l); }
            respond(ex, 200, JSON.writeValueAsString(resp));
        }
    }

    // =========================================================================
    //  GET /api/fila  — agregado público (cliente vê quantos na frente)
    // =========================================================================

    static class FilaHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            ObjectNode r = JSON.createObjectNode();
            r.put("rodando",         RODANDO.get());
            r.put("aguardando",      FILA.size());
            r.put("concorrencia",    ConfigRuntime.getConcorrencia());
            r.put("mediaDuracaoSeg", mediaDuracaoSeg());
            respond(ex, 200, JSON.writeValueAsString(r));
        }
    }

    // =========================================================================
    //  GET /api/metrics  — métricas do servidor (PROTEGIDO: header X-Admin-Senha)
    // =========================================================================

    static class MetricsHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            if (!adminOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            ObjectNode r = JSON.createObjectNode();
            try {
                com.sun.management.OperatingSystemMXBean os =
                    (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
                r.put("cpuProcessoPct", round1(os.getProcessCpuLoad() * 100));
                r.put("cpuSistemaPct",  round1(os.getCpuLoad() * 100));
                long tot = os.getTotalMemorySize();
                long liv = os.getFreeMemorySize();
                r.put("memTotalMB", tot / 1048576);
                r.put("memUsadaMB", (tot - liv) / 1048576);
            } catch (Throwable t) {
                r.put("cpuSistemaPct", -1);
            }
            try {
                File work = resolverWorkDir().toFile();
                r.put("discoLivreGB", round1(work.getUsableSpace() / 1073741824.0));
                r.put("discoTotalGB", round1(work.getTotalSpace() / 1073741824.0));
            } catch (Throwable t) { /* ignora */ }

            r.put("rodando",         RODANDO.get());
            r.put("aguardando",      FILA.size());
            r.put("totalJobs",       JOBS.size());
            r.put("concorrencia",    ConfigRuntime.getConcorrencia());
            r.put("retencaoHoras",   ConfigRuntime.getRetencaoHoras());
            r.put("mediaDuracaoSeg", mediaDuracaoSeg());
            respond(ex, 200, JSON.writeValueAsString(r));
        }
    }

    // =========================================================================
    //  /api/admin/config  — GET (lê) / POST (atualiza). PROTEGIDO por senha.
    // =========================================================================

    static class AdminConfigHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            String metodo = ex.getRequestMethod();

            if ("GET".equalsIgnoreCase(metodo)) {
                if (!adminOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }
                respond(ex, 200, JSON.writeValueAsString(configJson(true)));
                return;
            }
            if ("POST".equalsIgnoreCase(metodo)) {
                com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());
                String senha = body.has("senha") ? body.get("senha").asText() : "";
                if (!ConfigRuntime.senhaValida(senha)) { respond(ex, 401, err("Senha inválida")); return; }
                Integer conc = body.has("concorrencia")  ? body.get("concorrencia").asInt()  : null;
                Integer ret  = body.has("retencaoHoras") ? body.get("retencaoHoras").asInt() : null;
                ConfigRuntime.atualizar(conc, ret);
                respond(ex, 200, JSON.writeValueAsString(configJson(true)));
                return;
            }
            respond(ex, 405, err("Método não permitido"));
        }

        private ObjectNode configJson(boolean ok) {
            ObjectNode r = JSON.createObjectNode();
            if (ok) r.put("ok", true);
            r.put("concorrencia",  ConfigRuntime.getConcorrencia());
            r.put("retencaoHoras", ConfigRuntime.getRetencaoHoras());
            return r;
        }
    }

    /**
     * Autorização admin via header {@code X-Admin-Senha}.
     *
     * <p>A senha é a do dia ({@code "lc" + dia + 10}) — ver
     * {@link ConfigRuntime#senhaDoDia()}. Conferida <b>aqui, no servidor</b>: fazer isso no
     * navegador colocaria a fórmula no bundle do portal, e aí não haveria senha nenhuma.
     */
    private static boolean adminOk(HttpExchange ex) {
        String h = ex.getRequestHeaders().getFirst("X-Admin-Senha");
        return ConfigRuntime.senhaValida(h);
    }

    private static double round1(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return -1;
        return Math.round(v * 10) / 10.0;
    }

    // =========================================================================
    //  GET /api/admin/jobs  — fila detalhada (PROTEGIDO). Mostra banco/arquivo.
    // =========================================================================

    static class AdminJobsHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            if (!adminOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            ObjectNode r = JSON.createObjectNode();
            ArrayNode rodando = r.putArray("rodando");
            ArrayNode fila    = r.putArray("fila");
            long agora = System.currentTimeMillis();

            // Em andamento (status PROCESSANDO), ordenados por início
            List<JobState> ativos = new ArrayList<>();
            for (JobState j : JOBS.values()) if ("PROCESSANDO".equals(j.status)) ativos.add(j);
            ativos.sort((a, b) -> Long.compare(a.iniciadoEm, b.iniciadoEm));
            for (JobState j : ativos) {
                ObjectNode o = rodando.addObject();
                o.put("jobId",        j.id.substring(0, 8));
                o.put("idFull",       j.id);
                o.put("numero",       j.numero);
                o.put("sistema",      j.sistema);
                o.put("arquivo",      j.arquivo);
                o.put("progresso",    j.progresso);
                o.put("total",        j.total);
                o.put("decorridoSeg", j.iniciadoEm > 0 ? (agora - j.iniciadoEm) / 1000 : 0);
            }

            // Aguardando (ordem FIFO real da fila)
            int pos = 0;
            for (String id : FILA) {
                JobState j = JOBS.get(id);
                if (j == null) continue;
                ObjectNode o = fila.addObject();
                o.put("jobId",   id.substring(0, 8));
                o.put("idFull",  id);
                o.put("sistema", j.sistema);
                o.put("arquivo", j.arquivo);
                o.put("posicao", pos);
                o.put("etaSeg",  etaSegundos(id));
                pos++;
            }
            respond(ex, 200, JSON.writeValueAsString(r));
        }
    }

    // =========================================================================
    //  /api/admin/historico  — lista logs salvos; ?arq=<file> devolve o conteúdo
    // =========================================================================

    static class AdminHistoricoHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            if (!adminOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            String arq = queryParam(ex.getRequestURI().getQuery(), "arq");
            if (arq != null && !arq.isEmpty()) {
                if (arq.contains("/") || arq.contains("\\") || arq.contains("..") || !arq.endsWith(".log")) {
                    respond(ex, 400, err("Nome inválido")); return;
                }
                File f = new File(LOGS_DIR, arq);
                if (!f.isFile()) { respond(ex, 404, err("Log não encontrado")); return; }
                String txt = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
                ObjectNode r = JSON.createObjectNode();
                r.put("arquivo", arq);
                r.put("conteudo", txt);
                respond(ex, 200, JSON.writeValueAsString(r));
                return;
            }

            ObjectNode resp = JSON.createObjectNode();
            ArrayNode itens = resp.putArray("itens");
            File[] fs = LOGS_DIR.exists() ? LOGS_DIR.listFiles((d, n) -> n.endsWith(".log")) : null;
            if (fs != null) {
                java.util.Arrays.sort(fs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
                int max = Math.min(fs.length, 100);
                for (int i = 0; i < max; i++) {
                    File f = fs[i];
                    String base = f.getName().replaceAll("\\.log$", "");
                    String[] p = base.split("_");
                    ObjectNode o = itens.addObject();
                    o.put("arquivo", f.getName());
                    o.put("sistema", p.length >= 3 ? p[2] : "");
                    o.put("status",  p.length >= 5 ? p[4] : "");
                    o.put("quando",  f.lastModified());
                    o.put("tamanho", f.length());
                    o.put("trecho",  ultimasLinhas(f, 18));
                }
            }
            respond(ex, 200, JSON.writeValueAsString(resp));
        }
    }

    private static String queryParam(String query, String chave) {
        if (query == null) return null;
        for (String kv : query.split("&")) {
            int i = kv.indexOf('=');
            if (i > 0 && chave.equals(kv.substring(0, i))) {
                try { return java.net.URLDecoder.decode(kv.substring(i + 1), "UTF-8"); }
                catch (Exception e) { return kv.substring(i + 1); }
            }
        }
        return null;
    }

    private static String ultimasLinhas(File f, int n) {
        try {
            java.util.List<String> linhas = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            int from = Math.max(0, linhas.size() - n);
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < linhas.size(); i++) sb.append(linhas.get(i)).append('\n');
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    // =========================================================================
    //  GET /api/download/{jobId}
    // =========================================================================

    static class DownloadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }

            String jobId = lastSegment(ex.getRequestURI().getPath());
            JobState job = JOBS.get(jobId);

            if (job != null && job.rarPath != null && Files.exists(job.rarPath)) {
                enviarArquivo(ex, job.rarPath, job.rarPath.getFileName().toString());
                return;
            }

            // Unificação: o job não passa pela fila de migração, então não existe em
            // JOBS. O arquivo dele é registrado ao fim da execução — e, se o worker
            // reiniciou desde então, procurado na pasta de entrega do job.
            Path unificado = UNIFICACAO_ARQUIVO.get(jobId);
            if (unificado == null || !Files.exists(unificado)) {
                unificado = procurarEntrega(jobId);
            }
            if (unificado != null && Files.exists(unificado)) {
                // Nome real do arquivo: a unificacao entrega .zip, e servir um zip
                // com extensao .sql faz o Windows abrir o programa errado.
                enviarArquivo(ex, unificado, unificado.getFileName().toString());
                return;
            }

            if (job == null || job.sqlPath == null || !Files.exists(job.sqlPath)) {
                respond(ex, 404, err("Arquivo SQL não disponível. Certifique-se que a migração concluiu.")); return;
            }

            enviarArquivo(ex, job.sqlPath, "TabelasParaImportacao.sql");
        }
    }

    /**
     * Envia um arquivo em STREAMING, nunca via {@code Files.readAllBytes}.
     *
     * O dump da unificação tem gigabytes — a matriz real do caso de 2026-09-05 deu
     * 2,87 GB. Carregar isso em memória estoura o heap do worker e derruba TODOS os
     * jobs em andamento, não só o download. {@code Files.copy} passa o arquivo em
     * blocos, e o tamanho anunciado no cabeçalho deixa o navegador mostrar barra de
     * progresso em vez de "tamanho desconhecido".
     */
    static void enviarArquivo(HttpExchange ex, Path arquivo, String nomeSaida) throws IOException {
        long tamanho = Files.size(arquivo);
        ex.getResponseHeaders().add("Content-Type", "application/octet-stream");
        ex.getResponseHeaders().add("Content-Disposition",
                "attachment; filename=\"" + nomeSaida + "\"");
        ex.sendResponseHeaders(200, tamanho);
        try (OutputStream os = ex.getResponseBody()) {
            Files.copy(arquivo, os);
        }
    }

    // =========================================================================
    //  Restauração de .FBK → .FDB via gbak bundled
    // =========================================================================

    /**
     * Localiza o gbak bundled na pasta FIREBIRD/ relativa ao diretório da aplicação.
     * Detecta o OS para usar o nome correto do binário (.exe no Windows, sem extensão no Linux).
     * A pasta FIREBIRD/ com todos os binários é responsabilidade do deployment.
     *
     * Retorna [caminho_gbak, caminho_fbhome].
     */
    private static String[] resolverGbak() throws Exception {
        String baseDir   = System.getProperty("user.dir");
        boolean isWin    = System.getProperty("os.name", "").toLowerCase().contains("win");
        String  binName  = isWin ? "gbak.exe" : "gbak";

        // 1. Verifica paths do sistema (Linux/Docker com Firebird instalado via apt)
        if (!isWin) {
            String[] systemPaths = { "/usr/bin/gbak", "/usr/local/bin/gbak", "/usr/sbin/gbak" };
            for (String sp : systemPaths) {
                java.nio.file.Path p = java.nio.file.Paths.get(sp);
                if (Files.exists(p)) {
                    // fbHome = diretório pai de 'bin' (ex: /usr → usado como FIREBIRD env)
                    String fbHome = p.getParent().getParent().toAbsolutePath().toString();
                    return new String[]{ p.toAbsolutePath().toString(), fbHome };
                }
            }
        }

        // 2. Procura na pasta FIREBIRD/ bundled (ambiente Windows local)
        // Ordem: versões mais novas primeiro, e isso IMPORTA. O gbak do 2.5 so' fala com um
        // servidor: o pacote traz apenas a fbclient.dll, e sem fbserver no ar ele morre com
        // "unavailable database / failed to create database" (exit 1) — foi o que derrubou a
        // restauracao de um .fbk do ACMIL. Do 3 em diante o mesmo binario abre o banco
        // embedded e restaura sozinho.
        String[] achado = acharGbakBundled(baseDir, binName);
        if (achado != null) return achado;

        throw new Exception(
            "gbak não encontrado. No Docker: instale firebird3.0-server. " +
            "No Windows: coloque a pasta FIREBIRD/ em " + baseDir);
    }

    /** As versões empacotadas, da mais nova para a mais antiga. */
    static final String[] VERSOES_FIREBIRD = {
        "Firebird-5.0.4.manual",
        "Firebird-4.0.6.manual",
        "Firebird-4.0.manual",
        "Firebird-3.0.14.manual",
        "Firebird-3.0.manual",
        "Firebird-2.5.9.manual",
        "Firebird-2.5.manual"
    };

    /**
     * Acha o gbak empacotado em {@code FIREBIRD/<versao>/[bin/]<binario>}.
     *
     * <p>Devolve {@code [caminho, FIREBIRD home]}, ou null quando não há nenhum.
     *
     * <p><b>O layout mudou entre as versões</b>: no 2.5 o executável fica em {@code bin/}, do 3
     * em diante na raiz da pasta. Procurar só em {@code bin/} fazia o worker achar apenas o
     * 2.5 — e o gbak do 2.5 não restaura sozinho: o pacote traz só a {@code fbclient.dll}, então
     * sem um fbserver no ar ele morre com "unavailable database" e código 1. Do 3 em diante o
     * mesmo binário abre o banco embedded e restaura o .fbk sem servidor nenhum.
     */
    static String[] acharGbakBundled(String baseDir, String binName) {
        for (String versao : VERSOES_FIREBIRD) {
            for (String sub : new String[]{ "bin", "" }) {
                java.nio.file.Path p = sub.isEmpty()
                    ? java.nio.file.Paths.get(baseDir, "FIREBIRD", versao, binName)
                    : java.nio.file.Paths.get(baseDir, "FIREBIRD", versao, sub, binName);
                if (!Files.exists(p)) continue;
                java.nio.file.Path home = sub.isEmpty() ? p.getParent() : p.getParent().getParent();
                return new String[]{ p.toAbsolutePath().toString(), home.toAbsolutePath().toString() };
            }
        }
        return null;
    }

    private static java.nio.file.Path resolverWorkDir() {
        boolean isWin = System.getProperty("os.name", "").toLowerCase().contains("win");
        if (!isWin) {
            // No Linux/Docker: usa /app/fdb-work (chmod 777) para que o processo
            // Firebird (user 'firebird') consiga abrir o arquivo enviado pelo usuário.
            java.nio.file.Path linuxWork = java.nio.file.Paths.get("/app/fdb-work");
            if (Files.exists(linuxWork) && linuxWork.toFile().canWrite()) {
                return linuxWork;
            }
        }
        return java.nio.file.Paths.get(System.getProperty("java.io.tmpdir"));
    }

    private static void restaurarFbk(Path fbkPath, Path fdbPath, JobState job)
            throws Exception {

        String[] gbakInfo = resolverGbak();
        String gbakExe = gbakInfo[0];
        String fbHome  = gbakInfo[1];

        job.addLog("[gbak] Usando: " + gbakExe);
        job.addLog("[gbak] Origem: " + fbkPath.getFileName());
        job.addLog("[gbak] Destino: " + fdbPath.getFileName());

        ProcessBuilder pb = new ProcessBuilder(
            gbakExe,
            "-create",
            fbkPath.toAbsolutePath().toString(),
            fdbPath.toAbsolutePath().toString(),
            "-user",     "SYSDBA",
            "-password", "masterkey"
        );
        pb.environment().put("FIREBIRD", fbHome);
        pb.redirectErrorStream(true);

        Process proc = pb.start();
        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(proc.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) {
                job.addLog("[gbak] " + line);
            }
        }

        int exitCode = proc.waitFor();
        if (exitCode != 0) {
            throw new Exception("gbak falhou com código " + exitCode
                + ". Verifique os logs acima.");
        }

        if (!Files.exists(fdbPath) || Files.size(fdbPath) == 0) {
            throw new Exception("gbak concluiu mas o .fdb não foi criado em: " + fdbPath);
        }

        job.addLog("[gbak] Restauração concluída — "
            + String.format("%.1f MB", Files.size(fdbPath) / 1_048_576.0));
    }

    // =========================================================================
    //  Engine em thread de background
    // =========================================================================

    /** Enfileira a migração; o dispatcher executa quando houver vaga. */
    private static void iniciarMigracao(String jobId, JobState job,
                                        String sistema, String fdbPath,
                                        MultipartData data) {
        job.status = "FILA";
        job.enfileiradoEm = System.currentTimeMillis();
        job.sistema = (sistema != null) ? sistema : "";
        job.arquivo = (data != null && data.filename != null && !data.filename.isEmpty())
                      ? data.filename : new File(fdbPath).getName();
        TAREFAS.put(jobId, new TarefaInfo(sistema, fdbPath, data));
        FILA.offer(jobId);
        int pos = posicaoNaFila(jobId);
        job.addLog("[Fila] Enfileirada (posição " + (pos + 1) + " · "
            + RODANDO.get() + " em andamento). Aguardando vaga...");
        // Gera o arquivo de log JÁ AQUI (logo após o upload), atualizado depois no fim do job.
        salvarLogMigracao(job);
    }

    /**
     * Junta os pedacos do upload, descompacta, restaura .fbk se houver e enfileira a
     * migracao — <b>fora</b> da requisicao HTTP do /api/finalize.
     *
     * <p>Esta era a parte sincrona do finalize, e por isso o portal via "Falha ao finalizar
     * chunks no worker" em arquivo grande: juntar 2,3 GB e extrair 5,7 GB leva minutos, e
     * tres tetos diferentes derrubam a requisicao antes — o fetch do portal, a funcao da
     * Vercel e os 100 s do tunel da Cloudflare. Aumentar o tempo de espera nao resolveria:
     * o teto mais curto nao e' nosso.
     *
     * <p>Quem chama ja' respondeu ao portal e ja' criou o job, entao <b>falha aqui vira
     * ERRO no job</b>, que aparece na tela de acompanhamento. Nao ha mais a quem responder.
     */
    private static void prepararEIniciar(String jobId, JobState job, Path chunkDir,
                                         java.io.File[] chunkFiles, Path fdbPath,
                                         String safeName, String filename, String sistema,
                                         MultipartData data) throws Exception {
        try (OutputStream out = new FileOutputStream(fdbPath.toFile())) {
            for (java.io.File chunk : chunkFiles) {
                try (InputStream in = new FileInputStream(chunk)) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
                chunk.delete();
            }
        }
        fdbPath.toFile().setReadable(true, false);

        long totMb = 0; try { totMb = Files.size(fdbPath) / 1048576; } catch (Exception ignored) {}
        job.addLog("[Upload] Upload concluído (" + chunkFiles.length + " parte(s), " + totMb + " MB). Arquivo montado: " + safeName);

        // .zip/.rar → extrai antes de qualquer outro tratamento. O fluxo
        // original (inclusive a restauração .fbk abaixo) segue com o arquivo
        // de dentro, sem saber que veio compactado.
        if (br.com.lcsistemas.syspdv.util.Descompactador.ehCompactado(filename)) {
            Path extractDir = chunkDir.resolve("extraido");
            job.addLog("[Descompactador] Arquivo compactado recebido: " + filename);
            Path escolhido = br.com.lcsistemas.syspdv.util.Descompactador.extrair(
                fdbPath, extractDir,
                br.com.lcsistemas.syspdv.util.Descompactador.extensoesDoSistema(sistema),
                job::addLog);
            long escMb = 0;
            try { escMb = Files.size(escolhido) / 1048576; } catch (Exception ignored) {}
            job.addLog("[Descompactador] Arquivo escolhido: " + escolhido.getFileName() + " — " + escMb + " MB.");
            fdbPath  = escolhido;
            filename = escolhido.getFileName().toString();
        }

        // .FBK → restaura antes de migrar
        Path finalPath = fdbPath;
        String lname = filename.toLowerCase();
        if (lname.endsWith(".fbk") || lname.endsWith(".gbk")) {
            String fdbName = filename.substring(0, filename.lastIndexOf('.')) + ".fdb";
            Path restoredPath = chunkDir.resolve(fdbName);
            job.addLog("[Worker] Arquivo .FBK detectado — iniciando restauração gbak...");
            restaurarFbk(fdbPath, restoredPath, job);
            finalPath = restoredPath;
        }

        iniciarMigracao(jobId, job, sistema, finalPath.toString(), data);
    }

    /**
     * Apaga as ENTRADAS pesadas do job assim que ele termina, preservando a entrega.
     *
     * <p>A pasta do job guarda o arquivo que o operador subiu (um .zip de 2,3 GB no caso
     * medido), o banco extraido dele (5,7 GB) e — no mesmo lugar — o
     * {@code TabelasParaImportacao.sql} que o cliente vai baixar. Terminada a migracao as
     * duas primeiras coisas nao servem mais para nada, mas ficavam ali ate' a janela de
     * retencao, somando ~8 GB por job.
     *
     * <p><b>Nao da' para simplesmente apagar a pasta</b>: o .sql entregue nasce DENTRO dela
     * ({@code sqlOut = job.tmpDir.resolve(...)}). Por isso aqui a regra e' por exclusao —
     * some tudo MENOS o que o job aponta como entrega ({@code sqlPath} e {@code rarPath}).
     * A pasta e o .sql continuam vivos ate' a faxina por retencao levar os dois.
     *
     * <p>Em 10/11/2026 o disco chegou a 94% com 16 GB de sobras de duas tentativas do mesmo
     * arquivo; quando lota, o H2 se autofecha no meio da migracao e a falha nao parece ser
     * de disco.
     */
    static void liberarEntradasDoJob(JobState job) {
        if (job == null || job.tmpDir == null) return;
        java.io.File dir = job.tmpDir.toFile();
        java.io.File[] itens = dir.listFiles();
        if (itens == null) return;

        java.util.Set<String> manter = new java.util.HashSet<>();
        if (job.sqlPath != null) manter.add(job.sqlPath.toAbsolutePath().normalize().toString());
        if (job.rarPath != null) manter.add(job.rarPath.toAbsolutePath().normalize().toString());

        long liberadoMb = 0;
        for (java.io.File item : itens) {
            String caminho = item.toPath().toAbsolutePath().normalize().toString();
            if (manter.contains(caminho)) continue;
            long mb = tamanhoMb(item);
            if (apagarRecursivo(item)) liberadoMb += mb;
        }
        if (liberadoMb > 0) {
            job.addLog("[Faxina] Arquivos de entrada removidos — " + liberadoMb
                + " MB liberados. A entrega continua disponivel para download.");
            salvarLogMigracao(job);
        }
    }

    /** Cancela um job (na fila ou em execução). origem = "cliente" | "admin". Retorna mensagem. */
    static String cancelarJob(String jobId, String origem) {
        if (jobId == null || jobId.isEmpty()) return "jobId ausente";
        JobState job = JOBS.get(jobId);
        if (job == null) return "Job não encontrado";
        String st = job.status;
        if ("CONCLUIDO".equals(st) || "ERRO".equals(st) || "CANCELADO".equals(st))
            return "Job já finalizado (" + st + ")";

        job.cancelSolicitado = true;
        boolean estavaNaFila = FILA.remove(jobId);
        if (estavaNaFila) {
            // Ainda não saiu da fila — cancelamento instantâneo, sem vaga ocupada.
            TAREFAS.remove(jobId);
            job.status = "CANCELADO";
            job.finalizadoEm = System.currentTimeMillis();
            job.addLog("[Cancel] Cancelado na fila por " + origem + ".");
            salvarLogMigracao(job);
            return "Cancelado (estava na fila)";
        }
        // Em execução (ou transição fila→execução): sinaliza o engine; para ao fim do passo atual.
        job.addLog("[Cancel] Cancelamento solicitado por " + origem + " — parando ao fim do passo atual...");
        MigracaoEngine eng = job.engine;
        if (eng != null) eng.cancelar();
        salvarLogMigracao(job);
        return "Cancelamento solicitado (parando ao fim do passo atual)";
    }

    /** Cancela TODOS os jobs em fila/execução (botão "Parar tudo" do admin). Retorna quantos. */
    static int cancelarTudo(String origem) {
        int n = 0;
        for (Map.Entry<String, JobState> e : new ArrayList<>(JOBS.entrySet())) {
            String st = e.getValue().status;
            if ("FILA".equals(st) || "PROCESSANDO".equals(st) || "PENDENTE".equals(st)) {
                if (!cancelarJob(e.getKey(), origem).startsWith("Job ")) n++;
            }
        }
        return n;
    }

    /** POST /api/cancel/{jobId} — cliente cancela o PRÓPRIO job (jobId é UUID imprevisível). */
    static class CancelHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 405, err("Método não permitido")); return; }
            String jobId = lastSegment(ex.getRequestURI().getPath());
            String msg = cancelarJob(jobId, "cliente");
            ObjectNode r = JSON.createObjectNode();
            r.put("ok", !msg.startsWith("Job "));
            r.put("mensagem", msg);
            respond(ex, 200, JSON.writeValueAsString(r));
        }
    }

    /** POST /api/admin/cancel — body {jobId} ou {all:true}. Requer X-Admin-Senha. */
    static class AdminCancelHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 405, err("Método não permitido")); return; }
            if (!adminOk(ex)) { respond(ex, 401, err("Senha admin inválida")); return; }
            ObjectNode r = JSON.createObjectNode();
            try {
                com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());
                if (body.has("all") && body.get("all").asBoolean()) {
                    int n = cancelarTudo("admin");
                    r.put("ok", true); r.put("total", n);
                    r.put("mensagem", "Cancelado(s) " + n + " job(s).");
                } else {
                    String jobId = body.has("jobId") ? body.get("jobId").asText() : "";
                    String msg = cancelarJob(jobId, "admin");
                    r.put("ok", !msg.startsWith("Job "));
                    r.put("mensagem", msg);
                }
            } catch (Exception e) {
                r.put("ok", false); r.put("mensagem", "Erro: " + e.getMessage());
            }
            respond(ex, 200, JSON.writeValueAsString(r));
        }
    }

    /** POST /api/unificar/inspecionar — etapa 1 do unificador de empresas. */
    /**
     * Resultado da inspecao do unificador, por jobId. A inspecao leva de 10 a 15
     * minutos (extrair GBs de .rar + restaurar cada dump) e NAO cabe numa unica
     * resposta HTTP: o tunel do Cloudflare corta a conexao muito antes, e o
     * navegador mostra "Failed to fetch" com o worker ainda trabalhando. Entao o
     * POST responde na hora e o portal acompanha por GET, igual a migracao.
     *
     * Valor: JSON pronto da inspecao, ou {"erro": "..."}. Ausente = ainda rodando.
     */
    static final java.util.Map<String, String> UNIFICACAO_RESULTADO = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Valor enquanto a inspecao roda. Existir no mapa e' o que separa "ainda
     * trabalhando" de "nunca ouvi falar deste job" — sem essa marca, um jobId
     * desconhecido (worker reiniciado no meio, por exemplo) responderia
     * "processando" para sempre e o portal ficaria preso sem erro nenhum.
     */
    static final String UNIFICACAO_EM_ANDAMENTO = " processando";

    /**
     * GET /api/unificar/inspecao/{jobId} — acompanha a inspecao disparada pelo POST.
     * Enquanto roda devolve {"status":"processando"}; no fim, o JSON da inspecao
     * (ou o erro). O portal faz polling: uma resposta so' no fim nao sobreviveria
     * ao tunel, que derruba conexoes longas.
     */
    static class UnificarInspecaoStatusHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 204, ""); return; }
            String[] parts = ex.getRequestURI().getPath().split("/");
            if (parts.length < 5) { respond(ex, 400, err("Use /api/unificar/inspecao/{jobId}")); return; }
            String jobId = parts[4];
            String pronto = UNIFICACAO_RESULTADO.get(jobId);
            if (pronto == null) {
                respond(ex, 404, err("Inspecao nao encontrada para este job. "
                        + "Se o servidor foi reiniciado, refaca o envio."));
                return;
            }
            if (UNIFICACAO_EM_ANDAMENTO.equals(pronto)) {
                respond(ex, 200, "{\"status\":\"processando\"}");
                return;
            }
            respond(ex, 200, pronto);
        }
    }

    static class UnificarInspecionarHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 204, ""); return; }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod()))   { respond(ex, 405, err("Use POST")); return; }

            // Guarda as linhas de diagnostico (as com X) para devolve-las ao portal se
            // algo falhar. Sem isso o operador ve so "nao foi possivel subir o banco
            // temporario" e o motivo real (Docker fora, sem porta, MySQL nao ficou
            // pronto a tempo) fica preso no console do worker.
            final java.util.List<String> diagnostico =
                    java.util.Collections.synchronizedList(new java.util.ArrayList<String>());
            br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback log = msg -> {
                System.out.println("[Unificador] " + msg);
                if (msg != null && msg.indexOf('❌') >= 0) diagnostico.add(msg.trim());
            };

            if (!br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump.dockerDisponivel(log)) {
                respond(ex, 503, err("Docker indisponivel: o unificador precisa dele para "
                        + "restaurar os dumps num banco temporario."));
                return;
            }

            try {
                com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());

                String jobId = body.path("jobId").asText("");
                if (jobId.isEmpty()) { respond(ex, 400, err("jobId obrigatorio")); return; }

                Path chunkDir = CHUNK_DIRS.get(jobId);
                if (chunkDir == null) { respond(ex, 404, err("Sessão de upload não encontrada: " + jobId)); return; }

                // Nomes de arquivo, nunca caminhos: o cliente so escolhe DENTRO do
                // diretorio do proprio job. Mesmo padrao do FinalizeHandler — o worker
                // nao abre caminho arbitrario vindo do corpo da requisicao.
                java.util.List<String> arquivos = new java.util.ArrayList<>();
                for (com.fasterxml.jackson.databind.JsonNode n : body.path("arquivos")) {
                    String nomeInformado = n.asText();
                    Path p = br.com.lcsistemas.syspdv.unificador.CaminhoSeguro.resolverDentroDe(chunkDir, nomeInformado);
                    if (p == null) {
                        respond(ex, 400, err("Nome de arquivo invalido: " + nomeInformado));
                        return;
                    }
                    if (!Files.isRegularFile(p)) {
                        respond(ex, 400, err("Arquivo nao encontrado: " + nomeInformado));
                        return;
                    }

                    // A extracao NAO acontece aqui: um .rar de 172 MB rende 2,8 GB e
                    // leva minutos. O POST so' confere que os arquivos existem.
                    arquivos.add(p.toString());
                }
                if (arquivos.size() < 2) {
                    respond(ex, 400, err("Envie a matriz e ao menos uma filial."));
                    return;
                }

                // A partir daqui e' trabalho longo: responde ja e segue em background.
                UNIFICACAO_RESULTADO.put(jobId, UNIFICACAO_EM_ANDAMENTO);
                final List<String> arqs = arquivos;
                final Path dirDoJob = chunkDir;
                Thread t = new Thread(() -> {
                    try {
                        // .zip/.rar → extrai antes de inspecionar. Cada arquivo ganha sua
                        // propria pasta: dois compactados com "dump.sql" dentro se
                        // sobrescreveriam se dividissem o destino.
                        List<String> prontos = new ArrayList<>();
                        for (String caminho : arqs) {
                            Path p2 = java.nio.file.Paths.get(caminho);
                            if (br.com.lcsistemas.syspdv.util.Descompactador.ehCompactado(
                                    p2.getFileName().toString())) {
                                Path destino = dirDoJob.resolve("extraido-uni")
                                        .resolve(String.valueOf(prontos.size()));
                                log.log("Arquivo compactado recebido: " + p2.getFileName());
                                p2 = br.com.lcsistemas.syspdv.util.Descompactador.extrair(
                                        p2, destino,
                                        java.util.Arrays.asList(".sql", ".dump"),
                                        log::log);
                                log.log("Arquivo escolhido: " + p2.getFileName());
                            }
                            prontos.add(p2.toString());
                        }
                        // Guarda os .sql JÁ extraídos: a execução (etapa 2) usa
                        // exatamente estes arquivos. Extrair 2,8 GB de novo custaria
                        // minutos e não mudaria nada.
                        UNIFICACAO_DUMPS.put(jobId, prontos);
                        UNIFICACAO_RESULTADO.put(jobId,
                            br.com.lcsistemas.syspdv.unificador.UnificadorRunner
                                .inspecionar(jobId, prontos, log));
                    } catch (Exception e) {
                        StringBuilder msg = new StringBuilder("Falha na inspecao: ").append(e.getMessage());
                        synchronized (diagnostico) {
                            for (String d : diagnostico) msg.append(" | ").append(d);
                        }
                        UNIFICACAO_RESULTADO.put(jobId, err(msg.toString()));
                    }
                }, "unificador-" + jobId.substring(0, Math.min(8, jobId.length())));
                t.setDaemon(true);
                t.start();

                ObjectNode aceito = JSON.createObjectNode();
                aceito.put("jobId", jobId);
                aceito.put("status", "processando");
                respond(ex, 202, JSON.writeValueAsString(aceito));
            } catch (Exception e) {
                StringBuilder msg = new StringBuilder("Falha na inspecao: ").append(e.getMessage());
                synchronized (diagnostico) {
                    for (String d : diagnostico) msg.append(" | ").append(d);
                }
                respond(ex, 500, err(msg.toString()));
            }
        }
    }

    // =========================================================================
    //  Unificador — etapa 2 (execução)
    // =========================================================================

    /**
     * Os {@code .sql} já extraídos de cada job, na ordem (matriz primeiro).
     * Preenchido pela inspeção; a execução reusa em vez de extrair GBs de novo.
     */
    static final java.util.Map<String, List<String>> UNIFICACAO_DUMPS =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** Resultado da execução por jobId. Mesmo contrato da inspeção. */
    static final java.util.Map<String, String> UNIFICACAO_EXECUCAO =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** Dump unificado pronto, por jobId — servido pelo {@code DownloadHandler}. */
    static final java.util.Map<String, Path> UNIFICACAO_ARQUIVO =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * GET /api/unificar/execucao/{jobId} — acompanha a execução disparada pelo POST.
     *
     * jobId desconhecido responde 404, NUNCA "processando": um job que o worker não
     * conhece (reiniciado no meio, por exemplo) prenderia o portal em polling eterno,
     * sem erro nenhum na tela.
     */
    static class UnificarExecucaoStatusHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 204, ""); return; }
            String[] parts = ex.getRequestURI().getPath().split("/");
            if (parts.length < 5) { respond(ex, 400, err("Use /api/unificar/execucao/{jobId}")); return; }
            String jobId = parts[4];

            String pronto = UNIFICACAO_EXECUCAO.get(jobId);
            if (pronto == null) {
                respond(ex, 404, err("Execucao nao encontrada para este job. "
                        + "Se o servidor foi reiniciado, refaca o envio."));
                return;
            }
            if (UNIFICACAO_EM_ANDAMENTO.equals(pronto)) {
                respond(ex, 200, "{\"status\":\"processando\"}");
                return;
            }
            respond(ex, 200, pronto);
        }
    }

    /** POST /api/unificar/executar — etapa 2: grava a unificação e gera o arquivo. */
    static class UnificarExecutarHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 204, ""); return; }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod()))   { respond(ex, 405, err("Use POST")); return; }

            final java.util.List<String> diagnostico =
                    java.util.Collections.synchronizedList(new java.util.ArrayList<String>());
            br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback log = msg -> {
                System.out.println("[Unificador] " + msg);
                if (msg != null && msg.indexOf('❌') >= 0) diagnostico.add(msg.trim());
            };

            if (!br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump.dockerDisponivel(log)) {
                respond(ex, 503, err("Docker indisponivel: o unificador precisa dele para "
                        + "restaurar os dumps num banco temporario."));
                return;
            }

            try {
                com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());

                String jobId = body.path("jobId").asText("");
                if (jobId.isEmpty()) { respond(ex, 400, err("jobId obrigatorio")); return; }

                final List<String> dumps = UNIFICACAO_DUMPS.get(jobId);
                if (dumps == null || dumps.size() < 2) {
                    respond(ex, 404, err("Os bancos deste job nao estao mais no servidor. "
                            + "Refaca o envio e a inspecao."));
                    return;
                }

                final java.util.List<br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta> alocacao =
                        br.com.lcsistemas.syspdv.unificador.UnificadorExecucao.lerAlocacao(body);
                if (alocacao.size() != dumps.size() - 1) {
                    respond(ex, 400, err("Confirme o destino de cada filial: "
                            + (dumps.size() - 1) + " filial(is) enviada(s), "
                            + alocacao.size() + " alocada(s)."));
                    return;
                }

                final boolean dedupNome =
                        br.com.lcsistemas.syspdv.unificador.UnificadorExecucao.lerDedupPorNome(body);
                final java.util.Set<String> tabelas =
                        br.com.lcsistemas.syspdv.unificador.UnificadorExecucao.lerTabelas(body);

                // Diretorio PREVISIVEL por job, nao a pasta temporaria do upload: o
                // caminho do arquivo entregue vive num mapa em memoria, entao um
                // restart do worker deixava o download orfao ("arquivo nao
                // disponivel") com o arquivo ali, intacto, em disco.
                Path dirSaida = pastaEntrega(jobId);
                Files.createDirectories(dirSaida);
                final Path saida = dirSaida.resolve("TabelasParaImportacao.sql");

                // Trabalho longo (restaurar GBs + rodar os steps + gerar o dump):
                // responde na hora e segue em background, igual à inspeção.
                UNIFICACAO_EXECUCAO.put(jobId, UNIFICACAO_EM_ANDAMENTO);
                final String job = jobId;
                Thread t = new Thread(() -> {
                    try {
                        br.com.lcsistemas.syspdv.unificador.modelo.ResultadoUnificacao r =
                                br.com.lcsistemas.syspdv.unificador.UnificadorExecutor.executar(
                                        job, dumps, alocacao, dedupNome, tabelas, saida.toFile(), log);
                        // O caminho que o executor DEVOLVE, nao o que planejamos: ele
                        // entrega o .zip e apaga o .sql cru. Registrar o .sql deixava
                        // o download apontando para arquivo que nao existe mais.
                        UNIFICACAO_ARQUIVO.put(job, java.nio.file.Paths.get(r.getCaminhoArquivo()));
                        UNIFICACAO_EXECUCAO.put(job,
                                br.com.lcsistemas.syspdv.unificador.UnificadorExecucao.montarJson(r));
                    } catch (Exception e) {
                        StringBuilder msg = new StringBuilder("Falha na unificacao: ").append(e.getMessage());
                        synchronized (diagnostico) {
                            for (String d : diagnostico) msg.append(" | ").append(d);
                        }
                        UNIFICACAO_EXECUCAO.put(job, err(msg.toString()));
                    }
                }, "unificar-exec-" + jobId.substring(0, Math.min(8, jobId.length())));
                t.setDaemon(true);
                t.start();

                ObjectNode aceito = JSON.createObjectNode();
                aceito.put("jobId", jobId);
                aceito.put("status", "processando");
                respond(ex, 202, JSON.writeValueAsString(aceito));
            } catch (Exception e) {
                StringBuilder msg = new StringBuilder("Falha na unificacao: ").append(e.getMessage());
                synchronized (diagnostico) {
                    for (String d : diagnostico) msg.append(" | ").append(d);
                }
                respond(ex, 500, err(msg.toString()));
            }
        }
    }

    // =========================================================================
    //  Extracao para novo CNPJ
    // =========================================================================

    /** Resultado da extracao por jobId. Mesmo contrato da execucao do unificador. */
    static final java.util.Map<String, String> EXTRACAO_EXECUCAO =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * GET /api/extrair/execucao/{jobId} - acompanha a extracao disparada pelo POST.
     *
     * jobId desconhecido responde 404, NUNCA "processando": um job que o worker nao
     * conhece (reiniciado no meio, por exemplo) prenderia o portal em polling eterno,
     * sem erro nenhum na tela.
     */
    static class ExtrairExecucaoStatusHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 204, ""); return; }
            String[] parts = ex.getRequestURI().getPath().split("/");
            if (parts.length < 5) { respond(ex, 400, err("Use /api/extrair/execucao/{jobId}")); return; }
            String jobId = parts[4];

            String pronto = EXTRACAO_EXECUCAO.get(jobId);
            if (pronto == null) {
                respond(ex, 404, err("Extracao nao encontrada para este job. "
                        + "Se o servidor foi reiniciado, refaca o envio."));
                return;
            }
            if (UNIFICACAO_EM_ANDAMENTO.equals(pronto)) {
                respond(ex, 200, "{\"status\":\"processando\"}");
                return;
            }
            respond(ex, 200, pronto);
        }
    }

    /** POST /api/extrair/executar - sanea o banco enviado e gera o arquivo do CNPJ novo. */
    static class ExtrairExecutarHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 204, ""); return; }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod()))   { respond(ex, 405, err("Use POST")); return; }

            // Guarda as linhas de diagnostico (as com X) para devolve-las ao portal se
            // algo falhar: sem isso o motivo real (Docker fora, sem porta, MySQL nao
            // ficou pronto a tempo) fica preso no console do worker.
            final java.util.List<String> diagnostico =
                    java.util.Collections.synchronizedList(new java.util.ArrayList<String>());
            br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback log = msg -> {
                System.out.println("[Extracao] " + msg);
                if (msg != null && msg.indexOf('\u274c') >= 0) diagnostico.add(msg.trim());
            };

            if (!br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump.dockerDisponivel(log)) {
                respond(ex, 503, err("Docker indisponivel: a extracao precisa dele para "
                        + "restaurar o banco num MySQL temporario."));
                return;
            }

            try {
                com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());

                String jobId = body.path("jobId").asText("");
                if (jobId.isEmpty()) { respond(ex, 400, err("jobId obrigatorio")); return; }

                Path chunkDir = CHUNK_DIRS.get(jobId);
                if (chunkDir == null) {
                    respond(ex, 404, err("Sessao de upload nao encontrada: " + jobId));
                    return;
                }

                // Nome de arquivo, nunca caminho: o cliente so escolhe DENTRO do
                // diretorio do proprio job, mesmo padrao do FinalizeHandler.
                String nomeInformado =
                        br.com.lcsistemas.syspdv.extracao.ExtracaoExecucao.lerArquivo(body);
                if (nomeInformado.isEmpty()) {
                    respond(ex, 400, err("Informe o banco a extrair."));
                    return;
                }
                Path enviado = br.com.lcsistemas.syspdv.unificador.CaminhoSeguro
                        .resolverDentroDe(chunkDir, nomeInformado);
                if (enviado == null) {
                    respond(ex, 400, err("Nome de arquivo invalido: " + nomeInformado));
                    return;
                }
                if (!Files.isRegularFile(enviado)) {
                    respond(ex, 400, err("Arquivo nao encontrado: " + nomeInformado));
                    return;
                }

                final java.util.Set<String> tabelas =
                        br.com.lcsistemas.syspdv.extracao.ExtracaoExecucao.lerTabelas(body);

                // Diretorio PREVISIVEL por job, nao a pasta temporaria do upload: o
                // caminho do arquivo entregue vive num mapa em memoria, entao um
                // restart do worker deixava o download orfao com o arquivo em disco.
                Path dirSaida = pastaEntrega(jobId);
                Files.createDirectories(dirSaida);
                final Path saida = dirSaida.resolve("TabelasParaImportacao.sql");

                // Trabalho longo (extrair o compactado + restaurar + rodar os steps +
                // gerar o dump): responde na hora e segue em background.
                EXTRACAO_EXECUCAO.put(jobId, UNIFICACAO_EM_ANDAMENTO);
                final String job = jobId;
                final Path arquivoEnviado = enviado;
                final Path dirDoJob = chunkDir;
                Thread t = new Thread(() -> {
                    try {
                        // .zip/.rar sao extraidos aqui, e nao no POST: um .rar de
                        // 172 MB rende GBs e leva minutos - a resposta HTTP nao espera.
                        Path sql = arquivoEnviado;
                        if (br.com.lcsistemas.syspdv.util.Descompactador.ehCompactado(
                                sql.getFileName().toString())) {
                            log.log("Arquivo compactado recebido: " + sql.getFileName());
                            sql = br.com.lcsistemas.syspdv.util.Descompactador.extrair(
                                    sql, dirDoJob.resolve("extraido-ext").resolve("0"),
                                    java.util.Arrays.asList(".sql", ".dump"), log::log);
                            log.log("Arquivo escolhido: " + sql.getFileName());
                        }
                        br.com.lcsistemas.syspdv.extracao.modelo.ResultadoExtracao r =
                                br.com.lcsistemas.syspdv.extracao.ExtracaoExecutor.executar(
                                        job, sql.toString(), tabelas, saida.toFile(), log);
                        // O caminho que o executor DEVOLVE, nao o que planejamos: ele
                        // entrega o .zip e apaga o .sql cru. Registrar o .sql deixava
                        // o download apontando para arquivo que nao existe mais.
                        UNIFICACAO_ARQUIVO.put(job, java.nio.file.Paths.get(r.getCaminhoArquivo()));
                        EXTRACAO_EXECUCAO.put(job,
                                br.com.lcsistemas.syspdv.extracao.ExtracaoExecucao.montarJson(r));
                    } catch (Exception e) {
                        StringBuilder msg = new StringBuilder("Falha na extracao: ").append(e.getMessage());
                        synchronized (diagnostico) {
                            for (String d : diagnostico) msg.append(" | ").append(d);
                        }
                        EXTRACAO_EXECUCAO.put(job, err(msg.toString()));
                    }
                }, "extrair-exec-" + jobId.substring(0, Math.min(8, jobId.length())));
                t.setDaemon(true);
                t.start();

                ObjectNode aceito = JSON.createObjectNode();
                aceito.put("jobId", jobId);
                aceito.put("status", "processando");
                respond(ex, 202, JSON.writeValueAsString(aceito));
            } catch (Exception e) {
                StringBuilder msg = new StringBuilder("Falha na extracao: ").append(e.getMessage());
                synchronized (diagnostico) {
                    for (String d : diagnostico) msg.append(" | ").append(d);
                }
                respond(ex, 500, err(msg.toString()));
            }
        }
    }

    /** Dispatcher: respeita o limite de migrações simultâneas (runtime-editável). */
    static void iniciarDispatcher() {
        Thread d = new Thread(() -> {
            while (true) {
                try {
                    final String jobId = FILA.take();           // FIFO; bloqueia até haver job
                    while (RODANDO.get() >= ConfigRuntime.getConcorrencia()) {
                        Thread.sleep(500);
                    }
                    RODANDO.incrementAndGet();
                    Thread w = new Thread(() -> {
                        JobState job = JOBS.get(jobId);
                        TarefaInfo ti = TAREFAS.remove(jobId);
                        long t0 = System.currentTimeMillis();
                        try {
                            if (job != null && job.cancelSolicitado) {
                                job.status = "CANCELADO";
                                job.addLog("[Cancel] Cancelado antes de iniciar o processamento.");
                            } else if (job != null && ti != null) {
                                job.iniciadoEm = t0;
                                executarMigracaoBloqueante(jobId, job, ti.sistema, ti.path, ti.data);
                            }
                        } catch (Exception e) {
                            if (job != null) { job.status = "ERRO"; job.addLog("[Fila] erro: " + e.getMessage()); }
                        } finally {
                            if (job != null) {
                                job.finalizadoEm = System.currentTimeMillis();
                                if ("CONCLUIDO".equals(job.status))
                                    registrarDuracao((job.finalizadoEm - t0) / 1000);
                                salvarLogMigracao(job);   // histórico persistido em logs-migracoes/
                            }
                            RODANDO.decrementAndGet();
                        }
                    }, "migrador-" + jobId.substring(0, 8));
                    w.setDaemon(true);
                    w.start();
                } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
                catch (Exception e) { System.out.println("[Fila] dispatcher: " + e.getMessage()); }
            }
        }, "fila-dispatcher");
        d.setDaemon(true);
        d.start();
    }

    /** Executa a migração e BLOQUEIA até concluir (mantém a vaga ocupada). */
    private static void executarMigracaoBloqueante(String jobId, JobState job,
                                                   String sistema, String fdbPath,
                                                   MultipartData data) {
        job.status = "PROCESSANDO";
        // Número sequencial da execução: é ele que vai assinado no .sql entregue e que o
        // relatório cruza com a solicitação do portal (ver relatorio.NumeradorJobs).
        if (job.numero == 0) job.numero = br.com.lcsistemas.syspdv.relatorio.NumeradorJobs.proximo();
        job.addLog("[Worker] Job nº " + job.numero + " (" + jobId.substring(0, 8) + ") — sistema=" + sistema);
        job.addLog("[Worker] Arquivo: " + fdbPath);
        salvarLogMigracao(job);   // marca o início do processamento no histórico
        final CountDownLatch latch = new CountDownLatch(1);
        try {
            MigracaoConfig config = buildConfig(sistema, fdbPath, job, data);
            final Path sqlOut = job.tmpDir.resolve("TabelasParaImportacao.sql");
            config.setSqlOutputPath(sqlOut.toString());
            config.setAssinatura(br.com.lcsistemas.syspdv.relatorio.NumeradorJobs.linhaAssinatura(
                job.numero, job.id, sistema,
                new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new java.util.Date())));
            if (config.isGerarLcWeb()) {
                config.setXmlOutputPath(job.tmpDir.resolve("exportacaoTabelas.xml").toString());
                config.setRarOutputPath(job.tmpDir.resolve("MIGRACAO_" + sistema.toUpperCase() + ".rar").toString());
            }

            MigracaoEngine engine = new MigracaoEngine(config);
            job.engine = engine;   // permite cancelamento externo (HTTP /api/cancel)
            engine.setListener(new MigracaoEngine.ProgressListener() {
                @Override public void onLog(String msg) { job.addLog(msg); }
                @Override public void onStepInicio(String nome, int atual, int total) {
                    job.progresso = atual; job.total = total;
                }
                @Override public void onStepConcluido(String nome, int ins, int ign, int err, boolean ok) {
                    job.addLog("[" + nome + "] " + (ok ? "✓" : "✗")
                        + " ins=" + ins + " ign=" + ign + " err=" + err);
                    salvarLogMigracao(job);   // mantém o arquivo do histórico atualizado a cada step
                }
                @Override public void onConcluido(boolean ok, String msg) {
                    if (job.cancelSolicitado) {
                        job.status = "CANCELADO";
                        job.addLog("[Cancel] Migração cancelada — recursos liberados.");
                    } else {
                        job.status = ok ? "CONCLUIDO" : "ERRO";
                        if (ok) job.sqlPath = sqlOut;
                        if (ok && config.isGerarLcWeb()) {
                            String rp = config.getRarOutputPath();
                            if (rp != null && !rp.isEmpty() && Files.exists(java.nio.file.Paths.get(rp)))
                                job.rarPath = java.nio.file.Paths.get(rp);
                        }
                        job.addLog("[Worker] " + msg);
                    }
                    latch.countDown();
                }
            });
            engine.executar();                       // async internamente
            if (!latch.await(2, TimeUnit.HOURS)) {    // trava de segurança
                job.status = "ERRO";
                job.addLog("[Worker] ⚠ Timeout de 2h — liberando a vaga da fila.");
            }
        } catch (Exception e) {
            job.status = "ERRO";
            job.addLog("[Worker] ERRO: " + e.getMessage());
            latch.countDown();
        } finally {
            // Terminou de um jeito ou de outro: o .zip enviado e o banco extraido dele nao
            // servem mais. Sai no finally para valer tambem no erro e no timeout de 2h —
            // job que falha e' justamente o que mais deixava lixo (ver liberarEntradasDoJob).
            try { liberarEntradasDoJob(job); }
            catch (Exception e2) { job.addLog("[Faxina] ignorada: " + e2.getMessage()); }
        }
    }

    // ── Histórico de durações + ETA ──────────────────────────────────────────
    static synchronized void registrarDuracao(long segundos) {
        if (segundos <= 0) return;
        DURACOES.addLast(segundos);
        while (DURACOES.size() > HIST_MAX) DURACOES.removeFirst();
        salvarDuracoes();
    }

    static synchronized long mediaDuracaoSeg() {
        if (DURACOES.isEmpty()) return ETA_DEFAULT_SEG;
        long soma = 0; for (long d : DURACOES) soma += d;
        return Math.max(60, soma / DURACOES.size());
    }

    /** Posição 0-based do job na fila de espera; -1 se não está aguardando. */
    static int posicaoNaFila(String jobId) {
        int i = 0;
        for (String id : FILA) { if (id.equals(jobId)) return i; i++; }
        return -1;
    }

    /** Estimativa (segundos) até a vez do job começar. 0 se já saiu da fila. */
    static long etaSegundos(String jobId) {
        int pos = posicaoNaFila(jobId);
        if (pos < 0) return 0;
        int conc = Math.max(1, ConfigRuntime.getConcorrencia());
        long ondas = (long) Math.ceil((pos + 1.0) / conc);
        return mediaDuracaoSeg() * ondas;
    }

    static synchronized void carregarDuracoes() {
        try {
            if (DURACOES_ARQ.exists()) {
                com.fasterxml.jackson.databind.JsonNode n = JSON.readTree(DURACOES_ARQ);
                if (n.isArray()) for (com.fasterxml.jackson.databind.JsonNode v : n) DURACOES.addLast(v.asLong());
                while (DURACOES.size() > HIST_MAX) DURACOES.removeFirst();
            }
        } catch (Exception ignored) {}
    }

    private static synchronized void salvarDuracoes() {
        try {
            ArrayNode arr = JSON.createArrayNode();
            for (long d : DURACOES) arr.add(d);
            JSON.writeValue(DURACOES_ARQ, arr);
        } catch (Exception ignored) {}
    }

    /** Persiste o log completo da migração em logs-migracoes/ (nome: ts_sistema_id_STATUS.log). */
    static void salvarLogMigracao(JobState job) {
        synchronized (job) {
            try {
                if (!LOGS_DIR.exists()) LOGS_DIR.mkdirs();
                String id8 = job.id.substring(0, 8);
                // Idempotente: 1 arquivo por job. Como pode ser chamado várias vezes (fila → fim),
                // remove a versão anterior (status antigo) deste mesmo job antes de regravar.
                File[] olds = LOGS_DIR.listFiles((d, n) -> n.contains("_" + id8 + "_") && n.endsWith(".log"));
                if (olds != null) for (File f : olds) { try { f.delete(); } catch (Exception ignored) {} }

                // ts ESTÁVEL (momento da entrada na fila) p/ o nome não mudar entre gravações.
                long tsBase = job.enfileiradoEm > 0 ? job.enfileiradoEm : System.currentTimeMillis();
                String ts  = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date(tsBase));
                String sis = (job.sistema == null || job.sistema.isEmpty())
                    ? "sistema" : job.sistema.replaceAll("[^A-Za-z0-9-]", "");
                String st  = (job.status == null || job.status.isEmpty()) ? "INDEF" : job.status;
                String nome = ts + "_" + sis + "_" + id8 + "_" + st + ".log";

                long when = job.finalizadoEm > 0 ? job.finalizadoEm : System.currentTimeMillis();
                StringBuilder sb = new StringBuilder();
                sb.append("Sistema: ").append(job.sistema).append('\n');
                sb.append("Arquivo: ").append(job.arquivo).append('\n');
                sb.append("Status:  ").append(st).append('\n');
                sb.append("Job:     ").append(job.id).append('\n');
                if (job.numero > 0) sb.append("Numero:  ").append(job.numero).append('\n');
                sb.append("Quando:  ").append(new java.util.Date(when)).append('\n');
                sb.append("=========================================================\n");
                synchronized (job.logs) { for (String l : job.logs) sb.append(l).append('\n'); }

                Files.write(new File(LOGS_DIR, nome).toPath(),
                    sb.toString().getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                System.out.println("[Hist] erro salvando log de " + job.id.substring(0, 8) + ": " + e.getMessage());
            }
        }
    }

    // ── Limpeza agendada (jobs antigos + prune Docker) ────────────────────────
    static void iniciarLimpezaAgendada() {
        ScheduledExecutorService sch = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "limpeza"); t.setDaemon(true); return t;
        });
        sch.scheduleAtFixedRate(() -> {
            try { limparJobsAntigos(); } catch (Exception e) { System.out.println("[Limpeza] jobs: " + e.getMessage()); }
            // Tambem de hora em hora, nao so' na subida: pasta orfa de job perdido num
            // restart do worker nao tem JobState nenhum, entao limparJobsAntigos() nao a
            // enxerga. Era o caso das duas pastas de 8 GB de 10/11/2026 — elas esperariam
            // o proximo restart E as 24h de validade para sumir.
            try { limparTemporariosAntigos(); } catch (Exception e) { System.out.println("[Limpeza] temp: " + e.getMessage()); }
            try { pruneDocker();       } catch (Exception e) { System.out.println("[Limpeza] docker: " + e.getMessage()); }
        }, 10, 60, TimeUnit.MINUTES);   // 1ª após 10min; depois a cada 1h
        System.out.println("[Limpeza] Agendador ativo (retenção " + ConfigRuntime.getRetencaoHoras() + "h).");
    }

    /** Remove jobs finalizados/erro e uploads abandonados além da janela de retenção. */
    static void limparJobsAntigos() {
        long agora  = System.currentTimeMillis();
        long limite = (long) ConfigRuntime.getRetencaoHoras() * 3600_000L;
        int removidos = 0;

        for (Map.Entry<String, JobState> e : new ArrayList<>(JOBS.entrySet())) {
            JobState j = e.getValue();
            boolean terminal = "CONCLUIDO".equals(j.status) || "ERRO".equals(j.status) || "CANCELADO".equals(j.status);
            long ref = j.finalizadoEm > 0 ? j.finalizadoEm : j.enfileiradoEm;
            if (terminal && ref > 0 && (agora - ref) > limite) {
                apagarRecursivo(j.tmpDir);
                JOBS.remove(e.getKey());
                removidos++;
            }
        }
        for (Map.Entry<String, Path> e : new ArrayList<>(CHUNK_DIRS.entrySet())) {
            File d = e.getValue().toFile();
            if (d.exists() && (agora - d.lastModified()) > limite) {
                apagarRecursivo(e.getValue());
                CHUNK_DIRS.remove(e.getKey());
                UPLOAD_LOGS.remove(e.getKey());   // buffer de log do upload abandonado
                removidos++;
            }
        }
        if (removidos > 0)
            System.out.println("[Limpeza] " + removidos + " job(s)/upload(s) > "
                + ConfigRuntime.getRetencaoHoras() + "h removidos.");
    }

    /** Prune Docker seguro: containers NOSSOS parados + imagens dangling + volumes órfãos.
     *  NUNCA usa `image prune -a` (preservaria-se as imagens postgres:X em cache). */
    static void pruneDocker() {
        execShell("docker", "container", "prune", "-f", "--filter", "label=" + br.com.lcsistemas.syspdv.postgres.GerenciadorPostgres.LABEL);
        execShell("docker", "image",  "prune", "-f");   // só dangling
        execShell("docker", "volume", "prune", "-f");   // só não-usados
    }

    private static void apagarRecursivo(Path dir) {
        if (dir == null) return;
        try {
            File d = dir.toFile();
            if (!d.exists()) return;
            File[] fs = d.listFiles();
            if (fs != null) for (File f : fs) {
                if (f.isDirectory()) apagarRecursivo(f.toPath()); else f.delete();
            }
            d.delete();
        } catch (Exception ignored) {}
    }

    private static void execShell(String... args) {
        try { new ProcessBuilder(args).redirectErrorStream(true).start().waitFor(60, TimeUnit.SECONDS); }
        catch (Exception ignored) {}
    }

    private static MigracaoConfig buildConfig(String sistema, String fdbPath, JobState job,
                                               MultipartData data) {
        MigracaoConfig c = new MigracaoConfig();
        c.setFbArquivo(fdbPath);
        c.setFbHost("localhost");
        c.setFbPorta("3050");
        c.setFbUsuario("SYSDBA");
        c.setFbSenha("masterkey");

        c.setMyHost("localhost");
        c.setMyPorta("3306");
        c.setMyDatabase("lc_sistemas");
        c.setMyUsuario("root");
        c.setMySenha("");

        c.setSistema(sistema);
        // Modo web: sistemas Firebird usam o .fdb como origem.
        // modoSyspdv=false garante que a engine conecte ao Firebird (não MySQL) como origem.
        c.setModoSyspdv(false);

        // ── Origem: do registro do sistema E do arquivo que chegou ────────────
        // O arquivo entra na decisão porque um sistema pode existir em mais de um banco: o
        // SYSPDV ganhou versão em SQL Server sem deixar de vender a de Firebird, e o mesmo
        // cliente pode estar em qualquer uma. Aqui o caminho já é o do arquivo real (o
        // descompactador e o restore de .fbk já rodaram), então a extensão é confiável.
        br.com.lcsistemas.syspdv.config.RegistroSistemas.Origem origem =
            br.com.lcsistemas.syspdv.config.RegistroSistemas.origem(sistema, fdbPath);
        c.setTipoOrigem(origem.tipo);

        // Planilha de contas enviada JUNTO com o banco (auxiliar do upload, mesmo diretório).
        // Backup nem sempre traz o financeiro: o do HIPER veio com o cadastro inteiro e as duas
        // tabelas de documento VAZIAS, porque os títulos ficam na nuvem do fabricante. Quando o
        // operador anexa a planilha, ela entra por aqui e os steps de contas do Excel assumem.
        localizarContasDePlanilha(c, fdbPath, job);
        localizarBancosIrmaos(c, fdbPath, job);
        if (c.isOrigemPostgres()) {
            c.setPgBackupPath(fdbPath);          // o "arquivo" recebido é o .backup
            c.setPgSchema(origem.schema);
            c.setPgDatabase(origem.database);
            if (data.pgVersao != null && !data.pgVersao.trim().isEmpty())
                c.setPgVersaoForcada(data.pgVersao.trim());
            job.addLog("[Config] Origem=PostgreSQL | schema=" + origem.schema
                + " | backup=" + fdbPath
                + (c.getPgVersaoForcada().isEmpty() ? " | versão=auto" : " | versão=" + c.getPgVersaoForcada()));
        } else if (c.isOrigemSqlServer()) {
            c.setMsDatabase(origem.database);    // ex: "vr_system" (anexado/restaurado no container)
            String low = fdbPath.toLowerCase();
            if (low.endsWith(".bak") || low.endsWith(".trn")) {
                c.setMsBakPath(fdbPath);          // o arquivo recebido é o .BAK
                job.addLog("[Config] Origem=SQLServer | db=" + origem.database + " | backup(.BAK)=" + fdbPath);
            } else {
                c.setMsMdfPath(fdbPath);          // o arquivo recebido é o .MDF
                // O .LDF (se enviado) fica no mesmo tmpDir do upload — localiza por extensão.
                java.io.File dir = new java.io.File(fdbPath).getParentFile();
                if (dir != null) {
                    java.io.File[] ldfs = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".ldf"));
                    if (ldfs != null && ldfs.length > 0) c.setMsLdfPath(ldfs[0].getAbsolutePath());
                }
                job.addLog("[Config] Origem=SQLServer | db=" + origem.database + " | mdf=" + fdbPath
                    + (c.getMsLdfPath().isEmpty() ? " | ldf=(ausente — log reconstruído)" : " | ldf=" + c.getMsLdfPath()));
            }
        } else if (c.isOrigemMysql()) {
            c.setMysqlBackupPath(fdbPath);       // o "arquivo" recebido é o ZIP do dump DIGISAT
            c.setMysqlOrigemDatabase(origem.database);
            job.addLog("[Config] Origem=MySQL(DIGISAT) | db=" + origem.database + " | zip=" + fdbPath);
        } else if (c.isOrigemMysqlDump()) {
            c.setMysqlBackupPath(fdbPath);       // o arquivo recebido é o dump .sql (mysqldump)
            c.setMysqlOrigemDatabase(origem.database);
            job.addLog("[Config] Origem=MySQL (dump) | db=" + origem.database + " | sql=" + fdbPath);
        } else if (c.isOrigemAccess()) {
            // O BST SYSTEM entrega o backup com nome .sql e conteúdo Access. Quem decide o
            // formato é a assinatura do cabeçalho, não a extensão — por isso aqui não há
            // nenhuma checagem de nome de arquivo.
            c.setMysqlOrigemDatabase(origem.database);   // o schema onde as tabelas vão nascer
            boolean ehAccess = br.com.lcsistemas.syspdv.access.GerenciadorAccess
                    .ehArquivoAccess(new java.io.File(fdbPath));
            job.addLog("[Config] Origem=Access | schema=" + origem.database + " | arquivo=" + fdbPath
                + (ehAccess ? "" : " | ATENÇÃO: a assinatura do arquivo não é de banco Access"));
        }

        // Pasta com as instalações bundled do Firebird (gbak, fbserver, etc.)
        String baseDir = System.getProperty("user.dir");
        c.setPastaFirebird(new java.io.File(baseDir, "FIREBIRD").getAbsolutePath());

        // UF, cidade e regime do formulário
        String uf     = data.uf     != null ? data.uf.trim().toUpperCase()     : "PA";
        String cidade = data.cidade != null ? data.cidade.trim()               : "";
        String regime = data.regime != null ? data.regime.trim().toUpperCase() : "SIMPLES";

        c.setClienteUf(uf);
        c.setRegimeTributario(regime);
        c.setGerarLcWeb(data.gerarLcWeb);
        c.setLocalEstoque(data.localEstoque);
        c.setSomenteAtivos(data.somenteAtivos);
        c.setSomenteComEstoque(data.somenteComEstoque);
        c.setSomenteClientesAtivos(data.somenteClientesAtivos);
        c.setMigrarEstoqueFiliais(data.migrarEstoqueFiliais);
        c.setCodigoBalanca(data.codigoBalanca);
        c.setMapaPrecos(data.mapaPrecos);

        // Resolve id_estado pelo UF
        int idEstado = ReferenceData.getEstadoId(uf);
        c.setEstadoDefaultId(idEstado);

        // Resolve id_cidade pelo nome e iduf do estado
        if (!cidade.isEmpty() && idEstado > 0) {
            // Precisa do iduf do estado (campo iduf em ESTADOS)
            String idufStr = "";
            for (String[] e : ReferenceData.getEstados())
                if (e[1].equalsIgnoreCase(uf)) { idufStr = e[3]; break; }
            int idCidade = ReferenceData.getCidadeId(idufStr, cidade);
            c.setCidadeDefaultId(idCidade);
        }

        // CNPJ de destino — se preenchido, substitui o padrão; UPDATE gerado no final do SQL
        String cnpjDestino = data.cnpjDestino != null ? data.cnpjDestino.trim() : "";
        if (!cnpjDestino.isEmpty()) {
            c.setCnpjDestino(cnpjDestino);
        }

        // Tabelas selecionadas — lista CSV vinda do portal (ex: "PRODUTO,UNIDADE,NCM,...")
        // Se vazia, a engine roda todos os steps (comportamento padrão)
        String tabelasStr = data.tabelas != null ? data.tabelas.trim() : "";
        if (!tabelasStr.isEmpty()) {
            java.util.Set<String> sel = new java.util.HashSet<>();
            for (String t : tabelasStr.split(",")) {
                String tt = t.trim().toUpperCase();
                if (!tt.isEmpty()) sel.add(tt);
            }
            c.setTabelasSelecionadas(sel);
        }

        job.addLog("[Config] UF=" + uf + " | Cidade=" + cidade + " | Regime=" + regime
            + " | id_estado=" + c.getEstadoDefaultId() + " | id_cidade=" + c.getCidadeDefaultId());
        if (!"NENHUM".equals(c.getCodigoBalanca()))
            job.addLog("[Config] Codigo de balanca=" + c.getCodigoBalanca());
        job.addLog("[Config] Sistema=" + sistema + " | Arquivo=" + fdbPath
            + " | pastaFB=" + c.getPastaFirebird());
        if (!cnpjDestino.isEmpty())
            job.addLog("[Config] CNPJ destino=" + cnpjDestino);
        if (!tabelasStr.isEmpty())
            job.addLog("[Config] Tabelas selecionadas=" + tabelasStr);
        return c;
    }

    // =========================================================================
    //  GET /api/estados  — lista todos os estados
    //  GET /api/cidades?uf=XX  — cidades de um estado
    // =========================================================================

    static class EstadosHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (String[] e : ReferenceData.getEstados()) {
                if (!first) sb.append(',');
                first = false;
                sb.append("{\"id\":").append(e[0])
                  .append(",\"uf\":\"").append(e[1])
                  .append("\",\"nome\":\"").append(e[2])
                  .append("\",\"iduf\":\"").append(e[3]).append("\"}");
            }
            sb.append("]");
            respond(ex, 200, sb.toString());
        }
    }

    static class CidadesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            // Extrai uf do query string
            String query = ex.getRequestURI().getQuery();
            String uf = "";
            if (query != null) {
                for (String p : query.split("&")) {
                    if (p.startsWith("uf=")) { uf = p.substring(3).trim().toUpperCase(); break; }
                }
            }
            // Acha iduf do estado
            String iduf = "";
            for (String[] e : ReferenceData.getEstados())
                if (e[1].equals(uf)) { iduf = e[3]; break; }
            java.util.List<String[]> cidades = ReferenceData.getCidadesPorIduf(iduf);
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (String[] c : cidades) {
                if (!first) sb.append(',');
                first = false;
                sb.append("{\"id\":").append(c[0])
                  .append(",\"nome\":\"").append(c[1].replace("\"","\\\"")).append("\"}");
            }
            sb.append("]");
            respond(ex, 200, sb.toString());
        }
    }

    // =========================================================================
    //  POST /api/chunk/{jobId}/{index}  — recebe um chunk (octet-stream)
    // =========================================================================

    static class ChunkHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                respond(ex, 405, err("Método não permitido")); return;
            }
            // Path: /api/chunk/{jobId}/{index}
            String[] parts = ex.getRequestURI().getPath().split("/");
            if (parts.length < 5) { respond(ex, 400, err("Path inválido: /api/chunk/{jobId}/{index}")); return; }
            String jobId = parts[3];
            int index;
            try { index = Integer.parseInt(parts[4]); }
            catch (NumberFormatException e) { respond(ex, 400, err("Índice de chunk inválido")); return; }

            try {
                Path chunkDir = CHUNK_DIRS.computeIfAbsent(jobId, id -> {
                    try {
                        Path base = resolverWorkDir();
                        Path dir  = Files.createTempDirectory(base, "chunks-");
                        dir.toFile().setReadable(true, false);
                        dir.toFile().setExecutable(true, false);
                        return dir;
                    } catch (IOException e2) { throw new RuntimeException(e2); }
                });

                Path chunkFile = chunkDir.resolve(String.format("chunk_%05d", index));
                long written = 0;
                try (OutputStream out = new FileOutputStream(chunkFile.toFile())) {
                    byte[] buf = new byte[65536];
                    InputStream in = ex.getRequestBody();
                    int n;
                    while ((n = in.read(buf)) != -1) { out.write(buf, 0, n); written += n; }
                }
                // Registra a recepção da parte (histórico "desde o upload")
                List<String> upBuf = UPLOAD_LOGS.computeIfAbsent(jobId, k -> new ArrayList<>());
                synchronized (upBuf) {
                    if (upBuf.isEmpty()) upBuf.add("[Upload] Recebendo arquivo em partes (chunks)...");
                    upBuf.add("[Upload] Parte " + (index + 1) + " recebida — " + (written / 1048576) + " MB.");
                }
                respond(ex, 200, "{\"chunk\":" + index + ",\"size\":" + written + "}");
            } catch (Exception e) {
                e.printStackTrace();
                respond(ex, 500, err(e.getMessage()));
            }
        }
    }

    /** Nome fixo do auxiliar de contas, combinado com o portal. */
    static final String ARQUIVO_CONTAS_PLANILHA = "contas-planilha.json";

    /**
     * Procura, no mesmo diretório do backup, a planilha de contas que o portal anexou.
     *
     * <p>Mesma mecânica do {@code .LDF}: o auxiliar fica no {@code tmpDir} do upload e é achado
     * pelo nome. Ausente é o caso normal — a esmagadora maioria dos jobs não tem planilha de
     * contas, e o silêncio aqui é de propósito: só loga quando ACHA, para o log do job dizer
     * de onde vieram os títulos.
     */
    private static void localizarContasDePlanilha(
            br.com.lcsistemas.syspdv.config.MigracaoConfig c, String arquivoPrincipal, JobState job) {
        if (arquivoPrincipal == null || arquivoPrincipal.isEmpty()) return;
        java.io.File dir = new java.io.File(arquivoPrincipal).getParentFile();
        if (dir == null) return;
        java.io.File json = new java.io.File(dir, ARQUIVO_CONTAS_PLANILHA);
        if (!json.isFile()) return;
        c.setContasPlanilhaPath(json.getAbsolutePath());
        job.addLog("[Config] Contas por PLANILHA anexada ao job: " + json.getName()
            + " (" + json.length() + " bytes). O receber/pagar do banco não será usado.");
    }

    /**
     * Procura OUTROS bancos no mesmo pacote — migração multi-empresa (uma loja por banco).
     *
     * <p>Um cliente com duas lojas manda um {@code .rar} com uma pasta por loja. O
     * descompactador já escolheu o maior arquivo como principal; aqui varremos a mesma árvore
     * de extração atrás dos irmãos, que ficam em {@code config.arquivosExtras} na ordem do
     * maior para o menor.
     *
     * <p><b>Só o adapter de um sistema multi-empresa lê essa lista.</b> Para todos os outros a
     * lista existe e é ignorada — nenhum comportamento muda, e por isso este método não
     * pergunta qual é o sistema.
     *
     * <p>Varre a partir da pasta {@code extraido/} quando o arquivo veio de um compactado, e
     * não do diretório do arquivo: as lojas estão em subpastas irmãs
     * ({@code extraido/ALZEMIR VARIEDADES/DADOS/DADOS.FDB}), então olhar só o diretório do
     * principal não acharia nada.
     */
    private static void localizarBancosIrmaos(
            br.com.lcsistemas.syspdv.config.MigracaoConfig c, String arquivoPrincipal, JobState job) {
        if (arquivoPrincipal == null || arquivoPrincipal.isEmpty()) return;
        java.io.File principal = new java.io.File(arquivoPrincipal);
        String nome = principal.getName().toLowerCase();
        int ponto = nome.lastIndexOf('.');
        if (ponto < 0) return;
        final String ext = nome.substring(ponto);

        // Sobe até a pasta "extraido"; sem ela, não houve descompactação e não há irmãos.
        java.io.File raiz = principal.getParentFile();
        while (raiz != null && !"extraido".equalsIgnoreCase(raiz.getName())) raiz = raiz.getParentFile();
        if (raiz == null) return;

        final java.util.List<java.io.File> achados = new java.util.ArrayList<java.io.File>();
        coletarPorExtensao(raiz, ext, achados);
        if (achados.size() <= 1) return;

        java.util.Collections.sort(achados, new java.util.Comparator<java.io.File>() {
            @Override public int compare(java.io.File a, java.io.File b) {
                return Long.compare(b.length(), a.length());   // maior primeiro
            }
        });

        java.util.List<String> extras = new java.util.ArrayList<String>();
        for (java.io.File f : achados) {
            if (f.getAbsolutePath().equalsIgnoreCase(principal.getAbsolutePath())) continue;
            extras.add(f.getAbsolutePath());
        }
        if (extras.isEmpty()) return;

        c.setArquivosExtras(extras);
        job.addLog("[Config] MULTI-EMPRESA: " + (extras.size() + 1) + " banco(s) " + ext
            + " no mesmo pacote. Empresa 1 = " + principal.getName()
            + " (" + (principal.length() / 1048576) + " MB, o maior).");
        int n = 2;
        for (String e : extras) {
            java.io.File f = new java.io.File(e);
            job.addLog("[Config] MULTI-EMPRESA: empresa " + (n++) + " = " + f.getName()
                + " (" + (f.length() / 1048576) + " MB) em " + f.getParentFile().getName());
        }
    }

    /** Varredura recursiva simples: todo arquivo com a extensão dada, abaixo de dir. */
    private static void coletarPorExtensao(java.io.File dir, String ext, java.util.List<java.io.File> out) {
        java.io.File[] filhos = dir.listFiles();
        if (filhos == null) return;
        for (java.io.File f : filhos) {
            if (f.isDirectory()) coletarPorExtensao(f, ext, out);
            else if (f.getName().toLowerCase().endsWith(ext)) out.add(f);
        }
    }

    // =========================================================================
    //  POST /api/chunk-aux/{jobId}/{filename}[/{index}] — arquivo auxiliar (ex: .LDF do SQL Server)
    //  Grava direto no chunkDir do job; o finalize só reassembla os "chunk_*", então
    //  o auxiliar permanece no tmpDir e é localizado pelo buildConfig (par .MDF + .LDF).
    //
    //  Suporta upload EM PARTES para auxiliares grandes (ex.: .LDF de vários GB — RM Sistemas):
    //  quando o {index} é informado, a parte 0 cria/trunca o arquivo e as partes seguintes
    //  são anexadas (append). Sem {index} = escrita única (compatível com o fluxo antigo de
    //  .LDF pequenos). Assim nenhuma requisição isolada carrega o arquivo inteiro — igual ao
    //  .MDF, que já sobe em chunks de 50 MB (o proxy do portal bufferizava o corpo inteiro
    //  via arrayBuffer(), estourando a memória do Node com um .LDF de 2,5 GB).
    // =========================================================================
    static class ChunkAuxHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) { respond(ex, 405, err("Método não permitido")); return; }
            String[] parts = ex.getRequestURI().getPath().split("/");
            if (parts.length < 5) { respond(ex, 400, err("Path inválido: /api/chunk-aux/{jobId}/{filename}[/{index}]")); return; }
            String jobId = parts[3];
            String filename = java.net.URLDecoder.decode(parts[4], StandardCharsets.UTF_8).replaceAll("[^\\w.\\-]", "_");
            if (filename.isEmpty()) filename = "aux.dat";
            // {index} opcional (6º segmento): parte 0 trunca, partes >0 anexam.
            int index = -1;
            if (parts.length >= 6) {
                try { index = Integer.parseInt(parts[5]); }
                catch (NumberFormatException e) { respond(ex, 400, err("Índice de parte auxiliar inválido")); return; }
            }
            boolean append = index > 0;
            try {
                Path chunkDir = CHUNK_DIRS.computeIfAbsent(jobId, id -> {
                    try {
                        Path base = resolverWorkDir();
                        Path dir  = Files.createTempDirectory(base, "chunks-");
                        dir.toFile().setReadable(true, false);
                        dir.toFile().setExecutable(true, false);
                        return dir;
                    } catch (IOException e2) { throw new RuntimeException(e2); }
                });
                Path dest = chunkDir.resolve(filename);
                long written = 0;
                try (OutputStream out = new FileOutputStream(dest.toFile(), append)) {
                    byte[] buf = new byte[65536]; InputStream in = ex.getRequestBody(); int n;
                    while ((n = in.read(buf)) != -1) { out.write(buf, 0, n); written += n; }
                }
                dest.toFile().setReadable(true, false);
                if (index >= 0) {
                    List<String> upBuf = UPLOAD_LOGS.computeIfAbsent(jobId, k -> new ArrayList<>());
                    synchronized (upBuf) {
                        upBuf.add("[Upload] Log auxiliar (" + filename + ") — parte " + (index + 1)
                            + " recebida (" + (written / 1048576) + " MB).");
                    }
                }
                respond(ex, 200, "{\"aux\":\"" + filename + "\",\"index\":" + index + ",\"size\":" + written + "}");
            } catch (Exception e) {
                e.printStackTrace();
                respond(ex, 500, err(e.getMessage()));
            }
        }
    }

    // =========================================================================
    //  POST /api/finalize/{jobId}  — reassembla chunks e inicia migração
    // =========================================================================

    // =========================================================================
    //  GET /api/gestores/locais/{jobId}  — locais de estoque, antes de migrar
    //
    //  Roda ENTRE o upload e o finalize: o arquivo ja' esta' no servidor, o job
    //  ainda nao comecou. Monta o backup a partir dos chunks e le' so' a tabela
    //  de locais (pg_restore -t), que custa segundos — restaurar os 645 MB do
    //  cliente para desenhar uma combo seria pagar a migracao inteira duas vezes.
    // =========================================================================

    // =========================================================================
    //  /api/admin/entregas  — quais migracoes foram ENTREGUES de fato
    //
    //  GET  devolve a lista marcada + as agregacoes do relatorio.
    //  POST {arquivo, entregue, sistema, quando} marca ou desmarca.
    //
    //  O registro NAO vive dentro do .log: a retencao apaga os logs, e a marca
    //  sumiria junto com o controle que ela existe para dar. Ver Entregas.java.
    // =========================================================================

    static class AdminEntregasHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }
            if (!adminOk(ex)) { respond(ex, 401, err("Senha do painel incorreta.")); return; }

            try {
                if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
                    com.fasterxml.jackson.databind.JsonNode b = JSON.readTree(ex.getRequestBody());
                    br.com.lcsistemas.syspdv.relatorio.Entregas.marcar(
                        b.path("arquivo").asText(""),
                        b.path("entregue").asBoolean(false),
                        b.path("sistema").asText(""),
                        b.path("quando").asLong(0L));
                }

                ObjectNode r = JSON.createObjectNode();
                ArrayNode arr = r.putArray("entregues");
                for (String a : br.com.lcsistemas.syspdv.relatorio.Entregas.arquivosEntregues()) arr.add(a);

                // Cada entrega com sistema e data da migracao: o painel aplica os mesmos filtros
                // de periodo e sistema dos outros relatorios em cima disto, sem outra rota.
                ArrayNode itensEnt = r.putArray("itens");
                for (br.com.lcsistemas.syspdv.relatorio.Entregas.Entrega e
                         : br.com.lcsistemas.syspdv.relatorio.Entregas.listar()) {
                    ObjectNode it = itensEnt.addObject();
                    it.put("arquivo", e.arquivo);
                    it.put("sistema", e.sistema == null ? "" : e.sistema);
                    it.put("quando", e.quando);
                }

                ObjectNode mes = r.putObject("porMes");
                for (java.util.Map.Entry<String, Integer> e
                         : br.com.lcsistemas.syspdv.relatorio.Entregas.porMes().entrySet()) {
                    mes.put(e.getKey(), e.getValue().intValue());
                }
                ObjectNode sis = r.putObject("porSistema");
                for (java.util.Map.Entry<String, Integer> e
                         : br.com.lcsistemas.syspdv.relatorio.Entregas.porSistema().entrySet()) {
                    sis.put(e.getKey(), e.getValue().intValue());
                }
                r.put("total", br.com.lcsistemas.syspdv.relatorio.Entregas.arquivosEntregues().size());
                respond(ex, 200, JSON.writeValueAsString(r));
            } catch (Exception e) {
                respond(ex, 500, err(e.getMessage() == null ? e.toString() : e.getMessage()));
            }
        }
    }

    static class GestoresLocaisHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return; }

            String jobId = lastSegment(ex.getRequestURI().getPath());
            Path chunkDir = CHUNK_DIRS.get(jobId);
            if (chunkDir == null) { respond(ex, 404, err("Sessão de upload não encontrada: " + jobId)); return; }

            try {
                java.io.File backup = montarDosChunks(chunkDir, "backup.backup").toFile();
                java.util.List<br.com.lcsistemas.syspdv.gestores.LocaisEstoque.Local> locais =
                    br.com.lcsistemas.syspdv.gestores.LocaisEstoque.ler(
                        backup, m -> System.out.println("[Locais] " + m));

                ObjectNode r = JSON.createObjectNode();
                ArrayNode arr = r.putArray("locais");
                for (br.com.lcsistemas.syspdv.gestores.LocaisEstoque.Local l : locais) {
                    ObjectNode o = arr.addObject();
                    o.put("cod", l.cod);
                    o.put("desc", l.desc);
                }
                respond(ex, 200, JSON.writeValueAsString(r));
            } catch (Exception e) {
                // Mensagem legivel: ela vai DIRETO para a tela do operador, que decide
                // entre tentar de novo e a saida manual. "Confira o log" nao serve aqui.
                respond(ex, 500, err(e.getMessage() == null ? e.toString() : e.getMessage()));
            }
        }
    }

    /**
     * Junta os chunks num arquivo unico dentro do diretorio do job.
     *
     * Reaproveita quando ja' existe: a inspecao dos locais monta antes do finalize,
     * e remontar 72 MB duas vezes por job seria I/O a toa.
     */
    static Path montarDosChunks(Path chunkDir, String filename) throws IOException {
        String safeName = filename.replaceAll("[^\\w.\\-]", "_");
        if (safeName.isEmpty()) safeName = "upload.fdb";
        Path destino = chunkDir.resolve(safeName);
        if (Files.exists(destino) && Files.size(destino) > 0) return destino;

        java.io.File[] chunkFiles = chunkDir.toFile().listFiles(f -> f.getName().startsWith("chunk_"));
        if (chunkFiles == null || chunkFiles.length == 0) {
            throw new IOException("Nenhuma parte do arquivo foi recebida.");
        }
        java.util.Arrays.sort(chunkFiles, (a, b) -> a.getName().compareTo(b.getName()));
        try (OutputStream out = new FileOutputStream(destino.toFile())) {
            for (java.io.File chunk : chunkFiles) {
                try (InputStream in = new FileInputStream(chunk)) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
            }
        }
        return destino;
    }

    static class FinalizeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1); return;
            }
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                respond(ex, 405, err("Método não permitido")); return;
            }

            String jobId = lastSegment(ex.getRequestURI().getPath());
            Path chunkDir = CHUNK_DIRS.get(jobId);
            if (chunkDir == null) { respond(ex, 404, err("Sessão de upload não encontrada: " + jobId)); return; }

            try {
                // Metadata via JSON: {"sistema","uf","cidade","regime","filename"}
                com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());
                String sistema  = body.has("sistema")  ? body.get("sistema").asText()  : "syspdv";
                String uf       = body.has("uf")       ? body.get("uf").asText()       : "PA";
                String cidade   = body.has("cidade")   ? body.get("cidade").asText()   : "";
                String regime   = body.has("regime")   ? body.get("regime").asText()   : "SIMPLES";
                String filename = body.has("filename") ? body.get("filename").asText() : "banco.fdb";

                // Ordena e reassembla chunks
                java.io.File[] chunkFiles = chunkDir.toFile().listFiles(
                    f -> f.getName().startsWith("chunk_"));
                if (chunkFiles == null || chunkFiles.length == 0) {
                    respond(ex, 400, err("Nenhum chunk recebido para jobId=" + jobId)); return;
                }
                java.util.Arrays.sort(chunkFiles, (a, b) -> a.getName().compareTo(b.getName()));

                String safeName = filename.replaceAll("[^\\w.\\-]", "_");
                if (safeName.isEmpty()) safeName = "upload.fdb";
                Path fdbPath = chunkDir.resolve(safeName);

                // A juncao dos pedacos e tudo o que vem depois rodam FORA da requisicao
                // (ver o comentario em prepararEIniciar).

                // Monta MultipartData artificial com os campos do formulário
                MultipartData data = new MultipartData();
                data.uf           = uf;
                data.cidade       = cidade;
                data.regime       = regime;
                data.filename     = filename;
                data.cnpjDestino  = body.has("cnpjDestino")  ? body.get("cnpjDestino").asText()  : "";
                data.codigoBalanca = body.has("codigoBalanca") ? body.get("codigoBalanca").asText() : "";
                data.mapaPrecos    = body.has("mapaPrecos")    ? body.get("mapaPrecos").asText()    : "";
                data.gerarLcWeb   = body.has("gerarLcWeb") && (
                        body.get("gerarLcWeb").asBoolean(false)
                        || body.get("gerarLcWeb").asText("").equalsIgnoreCase("true")
                        || body.get("gerarLcWeb").asText("").equals("1")
                        || body.get("gerarLcWeb").asText("").equalsIgnoreCase("on"));
                data.localEstoque = body.has("localEstoque") && !body.get("localEstoque").isNull()
                        ? Integer.valueOf(body.get("localEstoque").asInt()) : null;
                // Ausente = false = TODOS. Job antigo reenviado nao muda de resultado.
                data.somenteAtivos     = body.path("somenteAtivos").asBoolean(false);
                data.somenteComEstoque = body.path("somenteComEstoque").asBoolean(false);
                data.somenteClientesAtivos = body.path("somenteClientesAtivos").asBoolean(false);
                // Ausente = false: um job antigo reenviado nao passa a trazer filial sozinho.
                data.migrarEstoqueFiliais  = body.path("migrarEstoqueFiliais").asBoolean(false);
                data.pgVersao     = body.has("pgVersao")     ? body.get("pgVersao").asText()     : "";
                // tabelas pode chegar como JSON array ["PRODUTO","NCM",...] ou CSV string "PRODUTO,NCM,..."
                // Jackson retorna "" para .asText() em ArrayNode, por isso tratamos os dois casos
                if (body.has("tabelas") && body.get("tabelas").isArray()) {
                    ArrayNode arr = (ArrayNode) body.get("tabelas");
                    StringBuilder tabelasSb = new StringBuilder();
                    for (int ti = 0; ti < arr.size(); ti++) {
                        if (tabelasSb.length() > 0) tabelasSb.append(",");
                        tabelasSb.append(arr.get(ti).asText());
                    }
                    data.tabelas = tabelasSb.toString();
                } else {
                    data.tabelas = body.has("tabelas") ? body.get("tabelas").asText() : "";
                }

                JobState job = new JobState(jobId, chunkDir);
                JOBS.put(jobId, job);
                CHUNK_DIRS.remove(jobId);

                // Traz os logs da recepção (upload em partes) para o INÍCIO do log do job
                List<String> upBuf = UPLOAD_LOGS.remove(jobId);
                if (upBuf != null) synchronized (upBuf) { for (String l : upBuf) job.addLog(l); }
                // ===== RESPONDE AGORA, antes de juntar e extrair =====================
                // O que vinha depois deste ponto — juntar 47 pedacos de 50 MB, extrair um
                // .zip de 2,3 GB em 5,7 GB, as vezes ainda restaurar um .fbk com gbak —
                // levava MINUTOS, e a requisicao ficava aberta esperando. Tres tetos
                // diferentes matavam ela antes: o fetch do portal (60 s), a funcao
                // serverless da Vercel e os 100 s que o tunel da Cloudflare da a uma
                // origem que ainda nao respondeu. O portal entao dizia "Falha ao finalizar
                // chunks no worker" — culpando o worker por um trabalho que ele estava
                // fazendo certo, e que terminava sozinho depois (medido em 10/11/2026: o
                // operador viu o erro e a migracao rodou assim mesmo).
                //
                // Agora o job ja' existe e o portal ja' pode acompanhar pelo /api/status;
                // o preparo acontece numa thread e qualquer falha dele vira ERRO no job,
                // visivel na tela — em vez de um HTTP 500 que o operador nao sabe ler.
                // PENDENTE, e nao um status novo: o portal ja' publicado so' conhece
                // PENDENTE/FILA/PROCESSANDO/CONCLUIDO/ERRO/CANCELADO, e o `isRunning` dele
                // inclui PENDENTE. Inventar "PREPARANDO" deixaria a tela sem o progresso
                // ate' o portal ser republicado; assim a correcao vale com o portal de hoje.
                job.status = "PENDENTE";
                job.addLog("[Upload] " + chunkFiles.length + " parte(s) recebida(s). Montando o arquivo...");
                salvarLogMigracao(job);

                ObjectNode resp = JSON.createObjectNode();
                resp.put("jobId", jobId);
                respond(ex, 200, JSON.writeValueAsString(resp));

                final String  fSistema  = sistema;
                final String  fFilename = filename;
                final String  fSafeName = safeName;
                final Path    fFdbPath  = fdbPath;
                final java.io.File[] fChunks = chunkFiles;
                Thread preparo = new Thread(() -> {
                    try {
                        prepararEIniciar(jobId, job, chunkDir, fChunks, fFdbPath,
                                         fSafeName, fFilename, fSistema, data);
                    } catch (Throwable t) {
                        job.status = "ERRO";
                        job.finalizadoEm = System.currentTimeMillis();
                        job.addLog("[Worker] Falha ao preparar o arquivo: " + t);
                        salvarLogMigracao(job);
                    }
                }, "preparo-" + jobId.substring(0, 8));
                preparo.setDaemon(true);
                preparo.start();

            } catch (Exception e) {
                e.printStackTrace();
                respond(ex, 500, err(e.getMessage()));
            }
        }
    }

    // =========================================================================
    //  Multipart streaming parser — grava o arquivo direto em disco (sem OOM)
    // =========================================================================

    static class MultipartData {
        String sistema;
        String filename;
        String fileStreamPath; // caminho do arquivo gravado em disco pelo streaming parser
        String uf;
        String cidade;
        String regime;
        String cnpjDestino;   // CNPJ da empresa destino (opcional) — gera UPDATE no final do SQL
        String tabelas;       // tabelas selecionadas, separadas por vírgula (opcional — vazio = todas)
        String pgVersao;      // override da versão Postgres (vazio = auto-detecta do header)
        boolean gerarLcWeb = false; // checkbox do portal — gera exportacaoTabelas.xml (LC WEB)
        Integer localEstoque = null; // combo do portal; null = nao se aplica, -1 = somar todos
        boolean somenteAtivos     = false; // radio do portal; false = trazer TODOS
        boolean somenteComEstoque = false; // radio do portal; false = trazer TODOS
        boolean somenteClientesAtivos = false; // radio do portal; false = trazer TODOS
        boolean migrarEstoqueFiliais = false;  // caixa do portal; false = so' a matriz
        String codigoBalanca; // combo do portal; vazio/NENHUM = nao completa o codigo
        String mapaPrecos; // de-para de preco escolhido na tela; vazio = padrao do sistema
    }

    /**
     * Faz o parse do multipart sem carregar o arquivo na memória RAM.
     * Campos de texto são bufferizados (pequenos). O campo "arquivo" é gravado
     * diretamente em outDir usando um ring-buffer de tamanho do delimitador.
     */
    static MultipartData parseMultipartStreaming(InputStream httpBody, String boundary, Path outDir)
            throws IOException {
        MultipartData result = new MultipartData();
        // Delimitador entre partes: \r\n--boundary
        byte[] delim = ("\r\n--" + boundary).getBytes(StandardCharsets.ISO_8859_1);
        BufferedInputStream in = new BufferedInputStream(httpBody, 65536);

        // Pula a linha de abertura: --boundary\r\n
        skipLn(in);

        while (true) {
            Map<String, String> hdrs = readHdrs(in);
            if (hdrs == null || hdrs.isEmpty()) break;

            String disp  = hdrs.getOrDefault("content-disposition", "");
            String name  = dispParam(disp, "name");
            String fname = dispParam(disp, "filename");
            boolean isFile = (fname != null && !fname.isEmpty());

            if (isFile) {
                // Grava diretamente em disco — zero alocação do arquivo em heap
                if (result.filename == null) result.filename = fname;
                String safeName = fname.replaceAll("[^\\w.\\-]", "_");
                if (safeName.isEmpty()) safeName = "upload.fdb";
                Path dest = outDir.resolve(safeName);
                // O upload chega byte a byte (copyTillDelim varre o delimitador do
                // multipart), entao a saida PRECISA de buffer: sem ele cada byte vira uma
                // chamada de escrita. MEDIDO em 14/12/2026 com um .bak de 3,6 GB em
                // 127.0.0.1: 0,38 MB/s, ~2h so' para receber o arquivo.
                try (OutputStream fos = new BufferedOutputStream(
                        new FileOutputStream(dest.toFile()), 1 << 16)) {
                    boolean more = copyTillDelim(in, delim, fos);
                    result.fileStreamPath = dest.toAbsolutePath().toString();
                    if (!more) break;
                }
            } else {
                // Campo de texto: bufferiza em memória (normalmente < 1 KB)
                ByteArrayOutputStream baos = new ByteArrayOutputStream(256);
                boolean more = copyTillDelim(in, delim, baos);
                String value = baos.toString("UTF-8").trim();
                if (name != null) {
                    switch (name) {
                        case "sistema":      result.sistema      = value; break;
                        case "uf":           result.uf           = value; break;
                        case "cidade":       result.cidade       = value; break;
                        case "regime":       result.regime       = value; break;
                        case "cnpjDestino":  result.cnpjDestino  = value; break;
                        case "tabelas":      result.tabelas      = value; break;
                        case "codigoBalanca": result.codigoBalanca = value; break;
                        case "mapaPrecos":   result.mapaPrecos   = value; break;
                        case "somenteAtivos":
                            result.somenteAtivos = Boolean.parseBoolean(value.trim());
                            break;
                        case "somenteComEstoque":
                            result.somenteComEstoque = Boolean.parseBoolean(value.trim());
                            break;
                        case "somenteClientesAtivos":
                            result.somenteClientesAtivos = Boolean.parseBoolean(value.trim());
                            break;
                        case "localEstoque":
                            try { result.localEstoque = Integer.valueOf(value.trim()); }
                            catch (NumberFormatException ignored) { result.localEstoque = null; }
                            break;
                        // checkbox do portal — aceita "true"/"1"/"on"
                        case "gerarLcWeb":   result.gerarLcWeb   = "true".equalsIgnoreCase(value)
                                                                    || "1".equals(value)
                                                                    || "on".equalsIgnoreCase(value); break;
                    }
                }
                if (!more) break;
            }

            // Após o delimitador lê 2 bytes: \r\n = mais partes, -- = final
            int b1 = in.read();
            int b2 = in.read();
            if (b1 == '-' && b2 == '-') break;
            // \r\n → continua para a próxima parte
        }

        return result;
    }

    /**
     * Copia bytes de `in` para `out` até encontrar `delim` usando ring-buffer.
     * Retorna true se o delimitador foi encontrado, false em EOF.
     * Nunca aloca mais do que delim.length bytes de overhead.
     */
    private static boolean copyTillDelim(InputStream in, byte[] delim, OutputStream out)
            throws IOException {
        int dlen  = delim.length;
        byte[] ring = new byte[dlen];
        int head  = 0; // índice do byte mais antigo no ring
        int count = 0; // quantos bytes estão no ring

        while (true) {
            int b = in.read();
            if (b == -1) {
                // EOF: descarrega o conteúdo restante do ring
                for (int i = 0; i < count; i++) out.write(ring[(head + i) % dlen] & 0xFF);
                return false;
            }

            if (count < dlen) {
                ring[(head + count) % dlen] = (byte) b;
                count++;
                if (count == dlen) {
                    // Ring acabou de encher: verifica match imediato
                    boolean match = true;
                    for (int i = 0; i < dlen; i++) {
                        if (ring[(head + i) % dlen] != delim[i]) { match = false; break; }
                    }
                    if (match) return true;
                }
            } else {
                // Ring cheio: emite o byte mais antigo antes de sobrescrevê-lo
                byte oldest = ring[head];
                out.write(oldest & 0xFF);
                ring[head] = (byte) b;
                head = (head + 1) % dlen;

                // Verifica se o ring agora contém o delimitador
                boolean match = true;
                for (int i = 0; i < dlen; i++) {
                    if (ring[(head + i) % dlen] != delim[i]) { match = false; break; }
                }
                if (match) return true;
            }
        }
    }

    /** Lê e descarta bytes até (e incluindo) o próximo '\n'. */
    private static void skipLn(InputStream in) throws IOException {
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') return;
        }
    }

    /**
     * Lê cabeçalhos HTTP de uma parte multipart até a linha em branco.
     * Retorna mapa lowercase-nome → valor, ou null em EOF.
     */
    private static Map<String, String> readHdrs(InputStream in) throws IOException {
        Map<String, String> hdrs = new LinkedHashMap<>();
        StringBuilder line = new StringBuilder();
        while (true) {
            int b = in.read();
            if (b == -1) return null;
            if (b == '\r') continue; // ignora CR
            if (b == '\n') {
                String s = line.toString();
                if (s.isEmpty()) break; // linha em branco = fim dos cabeçalhos
                int colon = s.indexOf(':');
                if (colon > 0) {
                    hdrs.put(s.substring(0, colon).trim().toLowerCase(),
                             s.substring(colon + 1).trim());
                }
                line.setLength(0);
            } else {
                line.append((char) b);
            }
        }
        return hdrs;
    }

    /** Extrai o valor de um parâmetro nomeado de um cabeçalho Content-Disposition. */
    private static String dispParam(String disp, String paramName) {
        String search = paramName + "=\"";
        int idx = disp.indexOf(search);
        if (idx < 0) return null;
        int start = idx + search.length();
        int end   = disp.indexOf('"', start);
        return end < 0 ? disp.substring(start) : disp.substring(start, end);
    }

    private static String extractBoundary(String contentType) {
        if (contentType == null) return "";
        for (String part : contentType.split(";")) {
            part = part.trim();
            if (part.startsWith("boundary="))
                return part.substring("boundary=".length()).trim();
        }
        return "";
    }

    // =========================================================================
    //  Helpers
    // =========================================================================

    static class JobState {
        final String id;
        final Path   tmpDir;
        volatile String status    = "PENDENTE";
        volatile int   progresso  = 0;
        volatile int   total      = 15;
        volatile Path  sqlPath    = null;
        volatile Path  rarPath    = null;
        volatile long  numero     = 0L;   // sequencial, atribuído ao começar a processar
        final List<String> logs   = new ArrayList<>();
        // ── Identificação (exibida no portal admin) ──
        volatile String sistema   = "";
        volatile String arquivo   = "";
        // ── Tempos para fila/limpeza/ETA ──
        volatile long  enfileiradoEm = 0L;
        volatile long  iniciadoEm    = 0L;
        volatile long  finalizadoEm  = 0L;
        // ── Cancelamento ──
        volatile boolean        cancelSolicitado = false;   // ligado pelo /api/cancel
        volatile MigracaoEngine engine           = null;    // setado ao iniciar; permite cancelar()

        JobState(String id, Path tmpDir) { this.id = id; this.tmpDir = tmpDir; }

        void addLog(String msg) {
            synchronized (logs) { logs.add(msg); }
            System.out.println("[" + id.substring(0, 8) + "] " + msg);
        }
    }

    // =========================================================================
    //  RELATÓRIOS  — /api/relatorio/*
    //  Autorização: senha do admin (X-Admin-Senha) OU token do portal de API.
    //  Os dados vêm dos próprios logs de logs-migracoes/ (fonte única de verdade).
    // =========================================================================

    /** Índice derivado dos logs; cada arquivo é relido só quando muda. */
    static final IndiceRelatorio INDICE_RELATORIO = new IndiceRelatorio(LOGS_DIR);

    /**
     * Autorização dos relatórios: senha do admin ou token de API
     * ({@code X-Api-Token} ou {@code Authorization: Bearer ...}).
     *
     * <p>Token só em header — de propósito. Em query string ele fica no log do proxy, no
     * histórico do navegador e no Referer.
     */
    private static boolean relatorioOk(HttpExchange ex) {
        if (adminOk(ex)) return true;
        String t = ex.getRequestHeaders().getFirst("X-Api-Token");
        if (t == null || t.trim().isEmpty()) {
            String auth = ex.getRequestHeaders().getFirst("Authorization");
            if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) t = auth.substring(7).trim();
        }
        return TokensApi.valido(t);
    }

    /** Trata o preflight do CORS. @return true quando a requisição já foi respondida. */
    private static boolean preflight(HttpExchange ex) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return true; }
        return false;
    }

    private static FiltroRelatorio filtroDaRequisicao(HttpExchange ex) {
        final String q = ex.getRequestURI().getQuery();
        return FiltroRelatorio.daQuery(new FiltroRelatorio.Leitor() {
            @Override public String valor(String chave) { return queryParam(q, chave); }
        });
    }

    // ── GET /api/relatorio/resumo — os números do dashboard ──────────────────

    static class RelatorioResumoHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (preflight(ex)) return;
            if (!relatorioOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            FiltroRelatorio f = filtroDaRequisicao(ex);
            java.util.List<RegistroMigracao> regs = INDICE_RELATORIO.filtrar(f);
            ObjectNode r = ResumoRelatorio.calcular(regs, f);
            ArrayNode sis = r.putArray("sistemasDisponiveis");
            for (String s : INDICE_RELATORIO.sistemas()) sis.add(s);
            ObjectNode agora = r.putObject("agora");
            agora.put("rodando",         RODANDO.get());
            agora.put("aguardando",      FILA.size());
            agora.put("concorrencia",    ConfigRuntime.getConcorrencia());
            agora.put("mediaDuracaoSeg", mediaDuracaoSeg());
            respond(ex, 200, JSON.writeValueAsString(r));
        }
    }

    // ── GET /api/relatorio/migracoes — lista; formato=json|csv|xlsx ──────────

    static class RelatorioMigracoesHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (preflight(ex)) return;
            if (!relatorioOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            String q = ex.getRequestURI().getQuery();
            FiltroRelatorio f = filtroDaRequisicao(ex);
            java.util.List<RegistroMigracao> regs = INDICE_RELATORIO.filtrar(f);
            String formato = queryParam(q, "formato");
            if (formato == null || formato.trim().isEmpty()) formato = "json";

            if ("xlsx".equalsIgnoreCase(formato) || "excel".equalsIgnoreCase(formato)) {
                byte[] bytes;
                try {
                    bytes = ExportadorRelatorio.xlsx(regs, ResumoRelatorio.calcular(regs, f));
                } catch (Exception e) {
                    respond(ex, 500, err("Falha ao gerar a planilha: " + e.getMessage()));
                    return;
                }
                enviarArquivo(ex, bytes,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "migracoes_" + selo() + ".xlsx");
                return;
            }
            if ("csv".equalsIgnoreCase(formato)) {
                enviarArquivo(ex, ExportadorRelatorio.csv(regs),
                    "text/csv; charset=utf-8", "migracoes_" + selo() + ".csv");
                return;
            }

            int limite = inteiroDaQuery(q, "limite", 200);
            int offset = inteiroDaQuery(q, "offset", 0);
            respond(ex, 200, JSON.writeValueAsString(RelatorioJson.lista(regs, limite, offset)));
        }
    }

    // ── GET /api/relatorio/migracao/{job} — uma migração, com os steps ───────

    static class RelatorioMigracaoHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (preflight(ex)) return;
            if (!relatorioOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            String job = lastSegment(ex.getRequestURI().getPath());
            RegistroMigracao r = INDICE_RELATORIO.porJob(job);
            if (r == null) { respond(ex, 404, err("Migração não encontrada no histórico")); return; }
            respond(ex, 200, JSON.writeValueAsString(RelatorioJson.migracao(r, true)));
        }
    }

    // ── GET /api/relatorio/status/{job} — status para consumo externo ────────

    /**
     * Status de um job para quem consome a API: responde tanto do que está rodando agora (em
     * memória) quanto do que já terminou (histórico em disco). O {@code /api/status/id} público
     * só conhece o primeiro caso, e some quando a retenção limpa o job.
     */
    static class RelatorioStatusHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (preflight(ex)) return;
            if (!relatorioOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            String pedido = lastSegment(ex.getRequestURI().getPath());
            if (pedido == null || pedido.trim().isEmpty() || "status".equals(pedido)) {
                respond(ex, 400, err("Informe o job: /api/relatorio/status/{jobId}")); return;
            }
            JobState job = acharJobVivo(pedido);
            if (job != null) {
                ObjectNode o = JSON.createObjectNode();
                o.put("job",         job.id);
                o.put("origem",      "memoria");
                o.put("sistema",     job.sistema);
                o.put("arquivo",     job.arquivo);
                o.put("status",      job.status);
                o.put("progresso",   job.progresso);
                o.put("total",       job.total);
                o.put("posicaoFila", posicaoNaFila(job.id));
                o.put("etaSegundos", etaSegundos(job.id));
                o.put("inicio",      job.iniciadoEm);
                o.put("fim",         job.finalizadoEm);
                boolean term = "CONCLUIDO".equals(job.status) || "ERRO".equals(job.status) || "CANCELADO".equals(job.status);
                o.put("cancelando",  job.cancelSolicitado && !term);
                respond(ex, 200, JSON.writeValueAsString(o));
                return;
            }
            RegistroMigracao r = INDICE_RELATORIO.porJob(pedido);
            if (r == null) { respond(ex, 404, err("Job não encontrado (nem em execução, nem no histórico)")); return; }
            ObjectNode o = RelatorioJson.migracao(r, true);
            o.put("origem", "historico");
            respond(ex, 200, JSON.writeValueAsString(o));
        }

        /** Aceita id completo ou os 8 primeiros caracteres, como o painel mostra. */
        private JobState acharJobVivo(String pedido) {
            JobState direto = JOBS.get(pedido);
            if (direto != null) return direto;
            String curto = pedido.length() > 8 ? pedido.substring(0, 8) : pedido;
            for (JobState j : JOBS.values()) if (j.id.startsWith(curto)) return j;
            return null;
        }
    }

    // ── /api/admin/tokens — gerência das credenciais da API (só admin) ──────

    static class AdminTokensHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (preflight(ex)) return;
            if (!adminOk(ex)) { respond(ex, 401, err("Não autorizado")); return; }

            String metodo = ex.getRequestMethod();
            if ("GET".equalsIgnoreCase(metodo)) { respond(ex, 200, JSON.writeValueAsString(listaTokens())); return; }
            if (!"POST".equalsIgnoreCase(metodo)) { respond(ex, 405, err("Método não permitido")); return; }

            com.fasterxml.jackson.databind.JsonNode body = JSON.readTree(ex.getRequestBody());
            String acao = body.path("acao").asText("");
            if ("criar".equals(acao)) {
                TokensApi.Criado c;
                try { c = TokensApi.criar(body.path("nome").asText("")); }
                catch (IllegalStateException e) { respond(ex, 409, err(e.getMessage())); return; }
                ObjectNode r = JSON.createObjectNode();
                r.put("ok", true);
                r.put("id", c.id);
                r.put("nome", c.nome);
                r.put("token", c.token);   // única vez que o valor em claro sai daqui
                r.put("aviso", "Copie agora: o token não pode ser exibido novamente.");
                r.set("tokens", TokensApi.listar());
                respond(ex, 200, JSON.writeValueAsString(r));
                return;
            }
            if ("revogar".equals(acao)) {
                boolean removeu = TokensApi.revogar(body.path("id").asText(""));
                ObjectNode r = listaTokens();
                r.put("ok", removeu);
                if (!removeu) r.put("mensagem", "Token não encontrado (já revogado?)");
                respond(ex, removeu ? 200 : 404, JSON.writeValueAsString(r));
                return;
            }
            respond(ex, 400, err("Ação inválida — use criar ou revogar"));
        }

        private ObjectNode listaTokens() {
            ObjectNode r = JSON.createObjectNode();
            r.set("tokens", TokensApi.listar());
            r.put("doAmbiente", TokensApi.quantidadeDoAmbiente());
            return r;
        }
    }

    // ── apoio dos relatórios ────────────────────────────────────────────────

    private static int inteiroDaQuery(String query, String chave, int padrao) {
        String v = queryParam(query, chave);
        if (v == null) return padrao;
        try { return Integer.parseInt(v.trim()); } catch (NumberFormatException e) { return padrao; }
    }

    /** Selo de data para o nome do arquivo exportado. */
    private static String selo() {
        return new java.text.SimpleDateFormat("yyyyMMdd_HHmm").format(new java.util.Date());
    }

    private static void enviarArquivo(HttpExchange ex, byte[] bytes, String tipo, String nome) throws IOException {
        ex.getResponseHeaders().add("Content-Type", tipo);
        ex.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"" + nome + "\"");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static void addCors(HttpExchange ex) {
        ex.getResponseHeaders().add("Access-Control-Allow-Origin",  "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers",
            "Content-Type, X-Admin-Senha, X-Api-Token, Authorization");
    }

    private static void respond(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static String lastSegment(String path) {
        String[] parts = path.split("/");
        return parts[parts.length - 1];
    }

    private static String err(String msg) {
        return "{\"erro\":\"" + (msg == null ? "erro" : msg.replace("\"","'")) + "\"}";
    }

}
