package br.com.lcsistemas.syspdv.mssql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Gerencia o ciclo de vida de uma instância efêmera de <b>SQL Server</b> em Docker,
 * usada para restaurar (.BAK) ou anexar (.MDF/.LDF) o banco do cliente e lê-lo via JDBC.
 * É o equivalente SQL Server do {@code GerenciadorPostgres} — classe própria e isolada
 * (alterar SQL Server não toca Firebird/Postgres).
 *
 * <p><b>Estratégia de versão:</b> usamos SEMPRE a imagem mais recente
 * ({@code mcr.microsoft.com/mssql/server:2022-latest}), que restaura/anexa bancos de
 * 2008 → 2022 (a versão nova lê as antigas). Não precisa de uma imagem por versão.
 *
 * <p><b>Edição:</b> Express por padrão (grátis p/ qualquer uso, limite de 10 GB/banco);
 * configurável por env {@code MSSQL_EDITION} (ex: Developer, sem limite de tamanho).
 *
 * <p><b>Instância por job</b> (não estático): nome de container único permite jobs
 * concorrentes sem conflito de porta. Destruído ao final.
 */
public class GerenciadorSqlServer {

    private static final Logger LOG = Logger.getLogger(GerenciadorSqlServer.class.getName());

    /** Label aplicado a todo container desta aplicação (compartilhado c/ Postgres p/ limpeza). */
    public static final String LABEL = "migrador-job";

    /** Senha do sa no container efêmero (atende complexidade; nunca exposta à rede externa). */
    private static final String SA_PASSWORD = "LcMigr@dor2024X";

    private static final String DATA_DIR   = "/var/opt/mssql/data";
    private static final String BACKUP_DIR = "/var/opt/mssql/backup";

    // Timeouts (segundos)
    private static final long TIMEOUT_RUN     = 900;   // inclui pull da imagem na 1ª vez
    private static final long TIMEOUT_READY   = 180;   // SQL Server sobe devagar (~15-30s+)
    private static final long TIMEOUT_RESTORE = 3600;  // restore/attach de bancos grandes (até 1h)
    private static final long TIMEOUT_COPY    = 1800;  // docker cp de arquivos grandes (.mdf GB)
    private static final long TIMEOUT_CURTO   = 30;

    private final String  containerName;
    private volatile boolean iniciado = false;
    /** Caminho do sqlcmd dentro do container (2022 = tools18; resolve em runtime). */
    private String sqlcmdPath = "/opt/mssql-tools18/bin/sqlcmd";

    public GerenciadorSqlServer(String jobId) {
        String base = (jobId != null && !jobId.trim().isEmpty())
            ? jobId.trim().replaceAll("[^A-Za-z0-9_-]", "")
            : Long.toHexString(System.nanoTime());
        if (base.length() > 16) base = base.substring(0, 16);
        this.containerName = "migrador-ms-" + base;
    }

    public String getContainerName() { return containerName; }

    // =========================================================================
    //  API pública
    // =========================================================================

    public static boolean dockerDisponivel(LogCallback log) {
        try {
            DockerResult r = exec(log, false, TIMEOUT_CURTO, "docker", "version", "--format", "{{.Server.Version}}");
            if (r.exit == 0) {
                if (log != null) log.log("[SqlServer] Docker disponível (server " + r.out.trim() + ").");
                return true;
            }
            if (log != null) log.log("[SqlServer] Docker não respondeu (exit " + r.exit + ").");
            return false;
        } catch (Exception e) {
            if (log != null) log.log("[SqlServer] Docker não encontrado: " + e.getMessage());
            return false;
        }
    }

    public static void limparOrfaos(LogCallback log) {
        try {
            DockerResult ls = exec(log, false, TIMEOUT_CURTO,
                "docker", "ps", "-aq", "--filter", "name=migrador-ms-");
            String ids = ls.out.trim();
            if (ids.isEmpty()) return;
            List<String> args = new ArrayList<>();
            args.add("docker"); args.add("rm"); args.add("-f");
            for (String id : ids.split("\\r?\\n")) if (!id.trim().isEmpty()) args.add(id.trim());
            exec(log, false, TIMEOUT_CURTO, args.toArray(new String[0]));
            if (log != null) log.log("[SqlServer] Containers órfãos removidos.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorSqlServer] limparOrfaos: " + e.getMessage());
        }
    }

    /**
     * Sobe o container 2022, restaura (.BAK) ou anexa (.MDF/.LDF) o banco e ajusta
     * {@code config.msPorta/msSenha} para a porta/credencial de conexão.
     * @return true se ficou pronto para conexão JDBC.
     */
    public boolean prepararInstancia(MigracaoConfig config, LogCallback log) {
        if (!dockerDisponivel(log)) {
            log.log("[SqlServer] ❌ Docker é obrigatório para migrar SQL Server. Inicie o Docker Desktop.");
            return false;
        }

        boolean usarBak = config.getMsBakPath() != null && !config.getMsBakPath().isEmpty();
        File bak = usarBak ? new File(config.getMsBakPath()) : null;
        File mdf = usarBak ? null : new File(config.getMsMdfPath());
        File ldf = (!usarBak && config.getMsLdfPath() != null && !config.getMsLdfPath().isEmpty())
            ? new File(config.getMsLdfPath()) : null;

        if (usarBak) {
            if (bak == null || !bak.isFile()) { log.log("[SqlServer] ❌ .BAK não encontrado: " + bak); return false; }
        } else {
            if (mdf == null || !mdf.isFile()) { log.log("[SqlServer] ❌ .MDF não encontrado: " + mdf); return false; }
        }

        String edicao = config.getMsEdicao();
        if (edicao == null || edicao.isEmpty()) {
            String env = System.getenv("MSSQL_EDITION");
            edicao = (env != null && !env.trim().isEmpty()) ? env.trim() : "Express";
        }
        String imagem = System.getenv("MSSQL_IMAGE");
        // 2025-latest: restaura/anexa bancos de 2008 → 2025 (a versão nova lê as antigas).
        // Necessário p/ backups feitos em SQL Server 2025 (database version 998), ex.: HIPER —
        // o 2022 (v958) recusa restore de versão mais nova. Configurável por env MSSQL_IMAGE.
        if (imagem == null || imagem.trim().isEmpty()) imagem = "mcr.microsoft.com/mssql/server:2025-latest";

        // 1-2. docker run -d com retry de porta (Windows/WinNAT pode reservar faixas)
        int porta = -1;
        for (int tentativa = 1; tentativa <= 8 && porta < 0; tentativa++) {
            int p = portaLivre();
            if (p <= 0) continue;
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            log.log("[SqlServer] Subindo container " + containerName + " (porta " + p + ", edição " + edicao
                + ") — pode levar minutos no 1º uso (download da imagem)...");
            DockerResult run = exec(log, true, TIMEOUT_RUN,
                "docker", "run", "-d",
                "--name", containerName,
                "--label", LABEL + "=" + containerName,
                "-e", "ACCEPT_EULA=Y",
                "-e", "MSSQL_SA_PASSWORD=" + SA_PASSWORD,
                "-e", "MSSQL_PID=" + edicao,
                "-p", "127.0.0.1:" + p + ":1433",
                imagem);
            if (run.exit == 0) { porta = p; break; }
            String o = (run.out == null ? "" : run.out.toLowerCase());
            boolean erroPorta = o.contains("ports are not available")
                             || o.contains("bind") || o.contains("address already in use")
                             || o.contains("permission");
            if (erroPorta) { log.log("[SqlServer] Porta " + p + " indisponível (WinNAT?) — tentando outra..."); continue; }
            log.log("[SqlServer] ❌ Falha ao subir container: " + run.out.trim());
            return false;
        }
        if (porta < 0) {
            log.log("[SqlServer] ❌ Não foi possível alocar porta para o container.");
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            return false;
        }
        iniciado = true;

        // 3. Esperar o SQL Server aceitar conexões (e resolver o caminho do sqlcmd)
        if (!esperarPronto(log)) {
            log.log("[SqlServer] ❌ SQL Server não ficou pronto a tempo (RAM < 2GB? imagem baixando?).");
            return false;
        }

        // 4. Restaurar ou anexar
        String db = config.getMsDatabase();
        boolean ok = usarBak ? restaurarBak(bak, db, log) : anexarMdf(mdf, ldf, db, log);
        if (!ok) return false;

        // 5. Ajustar conexão na config
        config.setMsHost("localhost");
        config.setMsPorta(String.valueOf(porta));
        config.setMsSenha(SA_PASSWORD);
        log.log("[SqlServer] Instância pronta: " + config.buildUrlSqlServer());
        return true;
    }

    public void encerrar(LogCallback log) {
        if (!iniciado) return;
        try {
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            if (log != null) log.log("[SqlServer] Container " + containerName + " removido.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorSqlServer] encerrar: " + e.getMessage());
        } finally {
            iniciado = false;
        }
    }

    // =========================================================================
    //  Restore / Attach
    // =========================================================================

    /** RESTORE DATABASE a partir de um .BAK (descobre os arquivos lógicos via FILELISTONLY). */
    private boolean restaurarBak(File bak, String db, LogCallback log) {
        exec(log, false, TIMEOUT_CURTO, "docker", "exec", containerName, "mkdir", "-p", BACKUP_DIR);
        String bakCont = BACKUP_DIR + "/origem.bak";
        log.log("[SqlServer] Copiando .BAK para o container (pode demorar em arquivos grandes)...");
        DockerResult cp = exec(log, false, TIMEOUT_COPY, "docker", "cp", bak.getAbsolutePath(), containerName + ":" + bakCont);
        if (cp.exit != 0) { log.log("[SqlServer] ❌ Falha ao copiar .BAK: " + cp.out.trim()); return false; }

        // Descobre nomes lógicos (Type D=dados, L=log)
        DockerResult fl = sqlcmd(log, "SET NOCOUNT ON; RESTORE FILELISTONLY FROM DISK=N'" + bakCont + "'", true);
        if (fl.exit != 0) { log.log("[SqlServer] ❌ FILELISTONLY falhou: " + fl.out.trim()); return false; }

        StringBuilder moves = new StringBuilder();
        int dataIdx = 0, logIdx = 0;
        for (String line : fl.out.split("\\r?\\n")) {
            if (!line.contains("|")) continue;
            String[] cols = line.split("\\|");
            if (cols.length < 3) continue;
            String logical = cols[0].trim();
            String tipo    = cols[2].trim().toUpperCase();
            if (logical.isEmpty() || tipo.isEmpty()) continue;
            String alvo;
            if (tipo.startsWith("L")) {
                alvo = DATA_DIR + "/" + db + (logIdx++ == 0 ? "_log.ldf" : "_log" + logIdx + ".ldf");
            } else {
                alvo = DATA_DIR + "/" + db + (dataIdx++ == 0 ? ".mdf" : "_" + dataIdx + ".ndf");
            }
            if (moves.length() > 0) moves.append(", ");
            moves.append("MOVE N'").append(logical.replace("'", "''")).append("' TO N'").append(alvo).append("'");
        }
        if (moves.length() == 0) { log.log("[SqlServer] ❌ Não consegui ler os arquivos lógicos do backup."); return false; }

        log.log("[SqlServer] Restaurando banco '" + db + "' — pode demorar em backups grandes...");
        String restore = "RESTORE DATABASE [" + db + "] FROM DISK=N'" + bakCont + "' WITH "
            + moves + ", REPLACE, RECOVERY";
        DockerResult rs = sqlcmd(log, restore, false, TIMEOUT_RESTORE);
        if (rs.exit != 0) { log.log("[SqlServer] ❌ RESTORE falhou: " + rs.out.trim()); return false; }
        log.log("[SqlServer] ✅ Restore concluído.");
        return true;
    }

    /** CREATE DATABASE … FOR ATTACH a partir de .MDF (+ .LDF opcional). */
    private boolean anexarMdf(File mdf, File ldf, String db, LogCallback log) {
        String mdfCont = DATA_DIR + "/" + db + ".mdf";
        String ldfCont = DATA_DIR + "/" + db + "_log.ldf";

        log.log("[SqlServer] Copiando .MDF para o container (pode demorar em arquivos grandes)...");
        DockerResult cpm = exec(log, false, TIMEOUT_COPY, "docker", "cp", mdf.getAbsolutePath(), containerName + ":" + mdfCont);
        if (cpm.exit != 0) { log.log("[SqlServer] ❌ Falha ao copiar .MDF: " + cpm.out.trim()); return false; }

        boolean comLog = ldf != null && ldf.isFile();
        if (comLog) {
            log.log("[SqlServer] Copiando .LDF...");
            DockerResult cpl = exec(log, false, TIMEOUT_COPY, "docker", "cp", ldf.getAbsolutePath(), containerName + ":" + ldfCont);
            if (cpl.exit != 0) { log.log("[SqlServer] ⚠ Falha ao copiar .LDF — vou reconstruir o log."); comLog = false; }
        }

        // O processo do SQL Server roda como uid 'mssql'; arquivos copiados ficam como root.
        List<String> arquivos = new ArrayList<>();
        arquivos.add(mdfCont);
        if (comLog) arquivos.add(ldfCont);
        List<String> chown = new ArrayList<>();
        chown.add("docker"); chown.add("exec"); chown.add("-u"); chown.add("root"); chown.add(containerName);
        chown.add("chown"); chown.add("mssql:0"); chown.addAll(arquivos);
        exec(log, false, TIMEOUT_CURTO, chown.toArray(new String[0]));

        log.log("[SqlServer] Anexando banco '" + db + "'" + (comLog ? " (com log)" : " (reconstruindo log)") + "...");
        String attach;
        if (comLog) {
            attach = "CREATE DATABASE [" + db + "] ON (FILENAME=N'" + mdfCont + "'), (FILENAME=N'" + ldfCont + "') FOR ATTACH";
        } else {
            attach = "CREATE DATABASE [" + db + "] ON (FILENAME=N'" + mdfCont + "') FOR ATTACH_REBUILD_LOG";
        }
        DockerResult at = sqlcmd(log, attach, false, TIMEOUT_RESTORE);
        if (at.exit != 0) { log.log("[SqlServer] ❌ Attach falhou: " + at.out.trim()); return false; }
        log.log("[SqlServer] ✅ Banco anexado.");
        return true;
    }

    // =========================================================================
    //  Internos
    // =========================================================================

    /** Espera o SQL Server responder e resolve o caminho do sqlcmd (tools18 → tools). */
    private boolean esperarPronto(LogCallback log) {
        long fim = System.currentTimeMillis() + TIMEOUT_READY * 1000L;
        int tentativa = 0;
        boolean resolveuPath = false;
        while (System.currentTimeMillis() < fim) {
            tentativa++;
            DockerResult r = sqlcmd(log, "SELECT 1", false, TIMEOUT_CURTO);
            if (r.exit == 0) {
                log.log("[SqlServer] Servidor pronto (tentativa " + tentativa + ").");
                return true;
            }
            if (!resolveuPath) {
                String o = (r.out == null ? "" : r.out.toLowerCase());
                if (o.contains("no such file") || o.contains("not found") || o.contains("cannot find")) {
                    sqlcmdPath = "/opt/mssql-tools/bin/sqlcmd";   // imagens mais antigas
                    resolveuPath = true;
                }
            }
            dormir(3000);
        }
        return false;
    }

    private DockerResult sqlcmd(LogCallback log, String query, boolean filelist) {
        return sqlcmd(log, query, filelist, TIMEOUT_RESTORE);
    }

    /** Executa um T-SQL via sqlcmd dentro do container. filelist=true formata p/ parsing (| separado). */
    private DockerResult sqlcmd(LogCallback log, String query, boolean filelist, long timeoutSec) {
        List<String> a = new ArrayList<>();
        a.add("docker"); a.add("exec"); a.add(containerName);
        a.add(sqlcmdPath);
        a.add("-S"); a.add("localhost");
        a.add("-U"); a.add("sa");
        a.add("-P"); a.add(SA_PASSWORD);
        a.add("-C");                 // confia no certificado self-signed (sqlcmd 18+)
        a.add("-b");                 // retorna erro no exit code
        if (filelist) { a.add("-h"); a.add("-1"); a.add("-W"); a.add("-s"); a.add("|"); }
        a.add("-Q"); a.add(query);
        return exec(log, false, timeoutSec, a.toArray(new String[0]));
    }

    private static int portaLivre() {
        try (ServerSocket s = new ServerSocket(0)) { return s.getLocalPort(); }
        catch (Exception e) { return -1; }
    }

    private static void dormir(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static final class DockerResult {
        final int exit; final String out;
        DockerResult(int exit, String out) { this.exit = exit; this.out = out; }
    }

    private static DockerResult exec(LogCallback log, boolean streamToLog, long timeoutSec, String... args) {
        try {
            ProcessBuilder pb = new ProcessBuilder(args);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                    if (streamToLog && log != null) log.log("    " + line);
                }
            }
            boolean done = p.waitFor(timeoutSec, TimeUnit.SECONDS);
            if (!done) { p.destroyForcibly(); return new DockerResult(-1, sb.toString() + "\n[timeout após " + timeoutSec + "s]"); }
            return new DockerResult(p.exitValue(), sb.toString());
        } catch (Exception e) {
            return new DockerResult(-1, "exec falhou: " + e.getMessage());
        }
    }
}
