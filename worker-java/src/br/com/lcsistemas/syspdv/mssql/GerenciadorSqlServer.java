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
    private static final long TIMEOUT_READY   = 360;   // SQL Server 2025 sobe devagar em máquina sob pressão de RAM (~15-30s normal, mas pode passar de 180s)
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
    /** Último erro de restore/attach (para decidir troca de imagem por incompatibilidade de versão). */
    private String ultimoErroProvisao = "";

    /** true se o erro indica que o backup/MDF é de versão MAIS NOVA que a imagem atual do SQL Server. */
    private static boolean isVersaoMaisNova(String out) {
        if (out == null) return false;
        String o = out.toLowerCase();
        // "non-release version (N) is not supported" (Msg 950) é o banco ANTIGO DEMAIS, não o
        // mais novo — e ele casa com o par "upgrade"+"not supported" abaixo. Até 13/11/2026 o
        // SYSMARKET (versão 539, SQL Server 2000) era classificado como "mais novo" e fazia o
        // worker baixar a imagem 2025 de ~1 GB para falhar exatamente igual. Quem barra esse
        // caso agora é o DetectorMdf, antes do container; aqui só garantimos que o texto dele
        // não dispare a troca de imagem se chegar por outro caminho (um .BAK, por exemplo).
        if (o.contains("non-release version")) return false;
        return (o.contains("database version") && o.contains("incompatible"))
            || o.contains("cannot be opened because it is version")
            || o.contains("was backed up on a server running database version")
            || (o.contains("upgrade") && o.contains("not supported"));
    }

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

        int versaoMdf = 0;
        if (usarBak) {
            if (bak == null || !bak.isFile()) { log.log("[SqlServer] ❌ .BAK não encontrado: " + bak); return false; }
        } else {
            if (mdf == null || !mdf.isFile()) { log.log("[SqlServer] ❌ .MDF não encontrado: " + mdf); return false; }
            // Antes de subir container: a versão de formato está DENTRO do arquivo. Banco
            // antigo demais não abre em imagem nenhuma, e tentar custa um attach, a cópia do
            // .LDF (que costuma ter GBs) e o download da imagem de fallback (~1 GB) — tudo
            // para terminar no mesmo Msg 950, que não diz ao operador o que pedir ao setor.
            versaoMdf = DetectorMdf.versaoDoArquivo(mdf);
            if (DetectorMdf.antigoDemais(versaoMdf)) {
                log.log(DetectorMdf.recadoAntigoDemais(versaoMdf));
                return false;
            }
        }

        String edicao = config.getMsEdicao();
        if (edicao == null || edicao.isEmpty()) {
            String env = System.getenv("MSSQL_EDITION");
            edicao = (env != null && !env.trim().isEmpty()) ? env.trim() : "Express";
        }

        // Imagens candidatas: 2022 PRIMEIRO (mais leve/estável, cobre bancos 2008→2022; evita o
        // handshake TDS instável — erro 17836 — do 2025 sob carga). 2025 entra como FALLBACK se o
        // backup/MDF for de versão mais nova (v998). Env MSSQL_IMAGE força uma imagem única.
        //
        // EXCEÇÃO: quando o .MDF já disse no cabeçalho que é mais novo que a 2022 (v998 = SQL
        // Server 2025, que é o caso do HIPER), começar pela 2022 é subir um container inteiro
        // para falhar no RESTORE. Aí a ordem se inverte — mesma lista, decisão antecipada.
        java.util.List<String> imagens = new java.util.ArrayList<String>();
        String envImg = System.getenv("MSSQL_IMAGE");
        if (envImg != null && !envImg.trim().isEmpty()) {
            imagens.add(envImg.trim());
        } else if (DetectorMdf.precisaImagem2025(versaoMdf)) {
            log.log("[SqlServer] O .MDF é " + DetectorMdf.nome(versaoMdf) + " (versão de formato "
                + versaoMdf + ") — mais novo que a imagem 2022. Indo direto na 2025.");
            imagens.add("mcr.microsoft.com/mssql/server:2025-latest");
            imagens.add("mcr.microsoft.com/mssql/server:2022-latest");
        } else {
            imagens.add("mcr.microsoft.com/mssql/server:2022-latest");
            imagens.add("mcr.microsoft.com/mssql/server:2025-latest");
        }

        for (int i = 0; i < imagens.size(); i++) {
            String img = imagens.get(i);
            boolean ehUltima = (i == imagens.size() - 1);
            int status = provisionarComImagem(config, img, edicao, usarBak, bak, mdf, ldf, log);
            if (status == 0) return true;                 // OK
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            iniciado = false;
            if (status == 1 && !ehUltima) {               // backup de versão mais nova → próxima imagem
                log.log("[SqlServer] Backup/MDF é de versão mais nova que " + img + " — tentando a imagem mais recente...");
                continue;
            }
            return false;
        }
        return false;
    }

    /** Sobe container com a imagem dada, espera ficar pronto e restaura/anexa.
     *  @return 0=OK · 1=backup de versão mais nova (tentar próxima imagem) · 2=falha definitiva. */
    private int provisionarComImagem(MigracaoConfig config, String imagem, String edicao,
                                     boolean usarBak, File bak, File mdf, File ldf, LogCallback log) {
        // docker run -d com retry de porta (Windows/WinNAT pode reservar faixas)
        int porta = -1;
        for (int tentativa = 1; tentativa <= 8 && porta < 0; tentativa++) {
            int p = portaLivre();
            if (p <= 0) continue;
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            log.log("[SqlServer] Subindo container " + containerName + " (porta " + p + ", edição " + edicao
                + ", imagem " + imagem + ") — pode levar minutos no 1º uso (download da imagem)...");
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
            return 2;
        }
        if (porta < 0) { log.log("[SqlServer] ❌ Não foi possível alocar porta para o container."); return 2; }
        iniciado = true;

        // Esperar o SQL Server aceitar conexões (e resolver o caminho do sqlcmd)
        if (!esperarPronto(porta, log)) {
            log.log("[SqlServer] ❌ SQL Server não ficou pronto a tempo. Estado do container e últimas linhas do log:");
            DockerResult est = exec(log, false, TIMEOUT_CURTO, "docker", "ps", "-a", "--filter", "name=" + containerName, "--format", "{{.Status}}");
            log.log("    status: " + (est.out == null ? "" : est.out.trim()));
            DockerResult lg = exec(log, false, TIMEOUT_CURTO, "docker", "logs", "--tail", "20", containerName);
            if (lg.out != null) for (String line : lg.out.split("\\r?\\n")) if (!line.trim().isEmpty()) log.log("    " + line);
            log.log("[SqlServer] Dica: se persistir, feche apps pesados OU rode 'wsl --shutdown' e reabra o Docker Desktop (libera RAM/CPU).");
            return 2;
        }

        // Restaurar ou anexar
        String db = config.getMsDatabase();
        ultimoErroProvisao = "";
        boolean ok = usarBak ? restaurarBak(bak, db, log) : anexarMdf(mdf, ldf, db, log);
        if (ok) {
            config.setMsHost("localhost");
            config.setMsPorta(String.valueOf(porta));
            config.setMsSenha(SA_PASSWORD);
            log.log("[SqlServer] Instância pronta: " + config.buildUrlSqlServer());
            return 0;
        }
        if (isVersaoMaisNova(ultimoErroProvisao)) {
            log.log("[SqlServer] (backup/MDF de versão mais nova que " + imagem + ")");
            return 1;
        }
        return 2;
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

    /**
     * Qual conjunto de backup restaurar de dentro do .BAK: sempre o <b>mais recente</b>.
     *
     * <p>Um .BAK e' um container — pode ter varios backups anexados. O RESTORE sem {@code FILE=N}
     * pega o primeiro (o mais antigo), enquanto o assistente do SSMS lista todos e o humano
     * escolhe o ultimo. Era essa divergencia que fazia a mesma migracao dar numeros diferentes
     * no portal e no SSMS, com o portal sempre atras.
     *
     * <p>Devolve 1 quando nao consegue ler o cabecalho: e' o comportamento antigo, e nesse caso
     * o log avisa. Melhor restaurar algo com aviso do que falhar por nao conseguir contar.
     */
    private int ultimoConjunto(String bakCont, LogCallback log) {
        DockerResult h = sqlcmd(log,
            "SET NOCOUNT ON; RESTORE HEADERONLY FROM DISK=N'" + bakCont + "'", true);
        if (h.exit != 0) {
            log.log("[SqlServer] ⚠️ Nao consegui ler o cabecalho do .BAK (RESTORE HEADERONLY); "
                  + "restaurando o primeiro conjunto. Se o arquivo tiver mais de um backup, o "
                  + "migrado pode ser uma versao antiga.");
            return 1;
        }

        // A saida vem separada por '|'. Position e' a 35a coluna no SQL Server 2019+, mas a
        // posicao muda entre versoes: em vez de contar colunas, pegamos o maior inteiro da
        // coluna que tambem casa com a contagem de linhas — ou, mais simples e estavel, o
        // numero de linhas de dados, que E' a quantidade de conjuntos.
        int linhas = 0;
        String ultimaData = "";
        for (String line : h.out.split("\\r?\\n")) {
            if (!line.contains("|")) continue;
            String[] cols = line.split("\\|");
            if (cols.length < 10) continue;      // cabecalho/ruido
            linhas++;
            for (String col : cols) {
                String d = dataPlausivel(col.trim());
                if (d != null) ultimaData = d;
            }
        }

        if (linhas <= 1) {
            log.log("[SqlServer] Arquivo com 1 conjunto de backup.");
            return 1;
        }
        log.log("[SqlServer] ⚠️ O .BAK contem " + linhas + " conjuntos de backup. Restaurando o "
              + "MAIS RECENTE (posicao " + linhas + (ultimaData.isEmpty() ? "" : ", de " + ultimaData)
              + "). Os anteriores sao versoes antigas da mesma base e foram ignorados.");
        return linhas;
    }

    /**
     * Uma data de backup plausivel, ou null.
     *
     * <p>O RESTORE HEADERONLY devolve ~50 colunas e varias parecem data. A primeira versao disto
     * aceitava qualquer coisa no formato aaaa-mm-dd e anunciou ao operador "restaurando o de
     * 7296-01-08" — o cabecalho tem campos de expiracao e checkpoint com valores fora de
     * calendario. Um aviso com data errada e' pior que um aviso sem data: ele parece conferido.
     */
    static String dataPlausivel(String v) {
        if (v == null) return null;
        v = v.trim();   // nao depende de quem chama ter trimado
        if (v.length() < 10 || v.charAt(4) != '-' || v.charAt(7) != '-') return null;
        try {
            int ano = Integer.parseInt(v.substring(0, 4));
            if (ano < 1990 || ano > 2100) return null;      // expiracao/9999 e lixo de checkpoint
        } catch (NumberFormatException e) { return null; }
        return v.length() > 19 ? v.substring(0, 19) : v;    // corta os milissegundos
    }

    /**
     * Restaura MAIS UM banco na instância que já está de pé.
     *
     * <p>Existe porque há ERP partido em vários bancos no mesmo servidor, e os steps
     * precisam dos três ao mesmo tempo: no SUPORTEWERE o cadastro do produto está num
     * banco, o <b>preço</b> em outro e os <b>títulos</b> num terceiro, e uma consulta
     * cruza os três por {@code [banco].dbo.tabela}. Restaurar só o principal entregaria
     * produto sem preço.
     *
     * <p>Quem declara os companheiros é o {@code RegistroSistemas}, não este gerenciador:
     * assim um sistema novo com a mesma forma não mexe aqui.
     *
     * @return {@code true} se o banco ficou restaurado e pronto para consulta.
     */
    public boolean restaurarEm(String db, File bak, LogCallback log) {
        if (!iniciado) {
            log.log("[SqlServer] ❌ restaurarEm chamado sem instância de pé.");
            return false;
        }
        if (bak == null || !bak.isFile()) {
            log.log("[SqlServer] ❌ Backup do banco '" + db + "' não encontrado: " + bak);
            return false;
        }
        // Nome próprio dentro do container: dois companheiros copiados como "origem.bak"
        // sobrescreveriam um ao outro, e o segundo restore leria o backup do primeiro.
        return restaurarBak(bak, db, db + ".bak", log);
    }

    /** RESTORE DATABASE a partir de um .BAK (descobre os arquivos lógicos via FILELISTONLY). */
    private boolean restaurarBak(File bak, String db, LogCallback log) {
        return restaurarBak(bak, db, "origem.bak", log);
    }

    private boolean restaurarBak(File bak, String db, String nomeNoContainer, LogCallback log) {
        exec(log, false, TIMEOUT_CURTO, "docker", "exec", containerName, "mkdir", "-p", BACKUP_DIR);
        String bakCont = BACKUP_DIR + "/" + nomeNoContainer;
        log.log("[SqlServer] Copiando .BAK para o container (pode demorar em arquivos grandes)...");
        DockerResult cp = exec(log, false, TIMEOUT_COPY, "docker", "cp", bak.getAbsolutePath(), containerName + ":" + bakCont);
        if (cp.exit != 0) { log.log("[SqlServer] ❌ Falha ao copiar .BAK: " + cp.out.trim()); return false; }

        // QUAL conjunto restaurar. Um .BAK pode conter VARIOS backups anexados no mesmo
        // arquivo — e' o que ferramentas de "AutoBackup" fazem, acrescentando um atras do
        // outro. Sem FILE=N, o RESTORE pega o PRIMEIRO, que e' o mais ANTIGO.
        //
        // Em 18/09/2026 isso entregou um retrato de quatro meses atras: o
        // AutoBackup_Hiper_2026-05-16_08-39.bak tinha dois conjuntos (16/05 e 15/09) e a
        // migracao levou 7070 produtos em vez de 7357. Sem erro, sem aviso — o operador
        // entregaria a base velha ao cliente sem ter como desconfiar.
        int conjunto = ultimoConjunto(bakCont, log);

        // FILELISTONLY tambem precisa do FILE: os nomes logicos podem mudar entre conjuntos.
        DockerResult fl = sqlcmd(log, "SET NOCOUNT ON; RESTORE FILELISTONLY FROM DISK=N'" + bakCont
            + "' WITH FILE=" + conjunto, true);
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
        String restore = "RESTORE DATABASE [" + db + "] FROM DISK=N'" + bakCont + "' WITH FILE="
            + conjunto + ", " + moves + ", REPLACE, RECOVERY";
        DockerResult rs = sqlcmd(log, restore, false, TIMEOUT_RESTORE);
        if (rs.exit != 0) { ultimoErroProvisao = rs.out; log.log("[SqlServer] ❌ RESTORE falhou: " + rs.out.trim()); return false; }
        log.log("[SqlServer] ✅ Restore concluído.");
        return true;
    }

    /**
     * CREATE DATABASE … FOR ATTACH a partir de .MDF.
     *
     * <p><b>Otimização (opção A):</b> por padrão anexa SÓ com o MDF, recriando um log novo
     * ({@code FOR ATTACH_REBUILD_LOG}) — assim NÃO copia o .LDF (que costuma ter GBs), cortando
     * bastante tempo/IO. Se o rebuild falhar (banco desanexado "sujo", que precisa do log
     * original para recovery) e houver .LDF disponível, faz fallback: copia o .LDF e tenta de
     * novo com {@code FOR ATTACH} (comportamento antigo). Sem .LDF, retorna o erro do rebuild.
     */
    private boolean anexarMdf(File mdf, File ldf, String db, LogCallback log) {
        String mdfCont = DATA_DIR + "/" + db + ".mdf";
        String ldfCont = DATA_DIR + "/" + db + "_log.ldf";

        log.log("[SqlServer] Copiando .MDF para o container (pode demorar em arquivos grandes)...");
        DockerResult cpm = exec(log, false, TIMEOUT_COPY, "docker", "cp", mdf.getAbsolutePath(), containerName + ":" + mdfCont);
        if (cpm.exit != 0) { log.log("[SqlServer] ❌ Falha ao copiar .MDF: " + cpm.out.trim()); return false; }
        chownArquivos(log, mdfCont);

        // 1ª tentativa: anexar SÓ com o MDF, recriando o log (não copia o .LDF de GBs).
        log.log("[SqlServer] Anexando banco '" + db + "' (só MDF, recriando o log — sem copiar o .LDF)...");
        String attachRebuild = "CREATE DATABASE [" + db + "] ON (FILENAME=N'" + mdfCont + "') FOR ATTACH_REBUILD_LOG";
        DockerResult at = sqlcmd(log, attachRebuild, false, TIMEOUT_RESTORE);
        if (at.exit == 0) { log.log("[SqlServer] ✅ Banco anexado (log recriado, .LDF não foi copiado)."); return true; }

        // Se o MDF é de versão MAIS NOVA que a imagem, o .LDF não resolve — sinaliza p/ trocar de imagem.
        if (isVersaoMaisNova(at.out)) {
            ultimoErroProvisao = at.out;
            log.log("[SqlServer] ❌ Attach falhou (MDF de versão mais nova): " + at.out.trim());
            return false;
        }

        // Falhou o rebuild — o banco provavelmente precisa do log original.
        boolean temLdf = ldf != null && ldf.isFile();
        if (!temLdf) {
            ultimoErroProvisao = at.out;
            log.log("[SqlServer] ❌ Attach (rebuild log) falhou e não há .LDF disponível: " + at.out.trim());
            return false;
        }
        log.log("[SqlServer] ⚠ Attach só com MDF falhou — o banco precisa do log original. Copiando o .LDF e tentando de novo...");
        log.log("    (motivo: " + at.out.trim() + ")");
        execIgnoreSql(log, "IF DB_ID('" + db + "') IS NOT NULL DROP DATABASE [" + db + "]");
        DockerResult cpl = exec(log, false, TIMEOUT_COPY, "docker", "cp", ldf.getAbsolutePath(), containerName + ":" + ldfCont);
        if (cpl.exit != 0) { log.log("[SqlServer] ❌ Falha ao copiar .LDF: " + cpl.out.trim()); return false; }
        chownArquivos(log, mdfCont, ldfCont);
        String attachFull = "CREATE DATABASE [" + db + "] ON (FILENAME=N'" + mdfCont + "'), (FILENAME=N'" + ldfCont + "') FOR ATTACH";
        DockerResult at2 = sqlcmd(log, attachFull, false, TIMEOUT_RESTORE);
        if (at2.exit != 0) { ultimoErroProvisao = at2.out; log.log("[SqlServer] ❌ Attach (com log) falhou: " + at2.out.trim()); return false; }
        log.log("[SqlServer] ✅ Banco anexado (com o .LDF original).");
        return true;
    }

    /** chown dos arquivos copiados para o uid 'mssql' do container (rodam como root ao copiar). */
    private void chownArquivos(LogCallback log, String... arquivos) {
        List<String> chown = new ArrayList<>();
        chown.add("docker"); chown.add("exec"); chown.add("-u"); chown.add("root"); chown.add(containerName);
        chown.add("chown"); chown.add("mssql:0");
        for (String a : arquivos) chown.add(a);
        exec(log, false, TIMEOUT_CURTO, chown.toArray(new String[0]));
    }

    /** Executa um T-SQL best-effort (ignora erro) — usado p/ limpar DB parcial antes do fallback. */
    private void execIgnoreSql(LogCallback log, String sql) {
        try { sqlcmd(log, sql, false, TIMEOUT_CURTO); } catch (Exception ignored) {}
    }

    // =========================================================================
    //  Internos
    // =========================================================================

    /**
     * Espera o SQL Server aceitar conexões — via <b>JDBC</b>, o MESMO caminho que a migração usa
     * ({@code encrypt=false;trustServerCertificate=true}, SEM TLS). Antes usávamos {@code sqlcmd -C}
     * (encrypt=ON), que força um handshake TLS na janela de cold-start; esse handshake é justamente
     * o que falha de forma intermitente (erro 17836 "Length specified in network packet payload…"),
     * fazendo o probe estourar o timeout mesmo com o banco já pronto e acessível por texto puro.
     * Testar pelo caminho real (JDBC plaintext) elimina o TLS do probe: se conecta, a migração roda.
     */
    private boolean esperarPronto(int porta, LogCallback log) {
        resolverSqlcmdPath(log);   // p/ o restore/attach que ainda usa sqlcmd (test -f: instantâneo, sem TLS)

        String url = "jdbc:sqlserver://localhost:" + porta
                   + ";databaseName=master;encrypt=false;trustServerCertificate=true;loginTimeout=5";
        try { Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver"); } catch (Throwable ignored) {}

        long fim = System.currentTimeMillis() + TIMEOUT_READY * 1000L;
        int tentativa = 0;
        String ultErro = "";
        while (System.currentTimeMillis() < fim) {
            tentativa++;
            try (java.sql.Connection c = java.sql.DriverManager.getConnection(url, "sa", SA_PASSWORD);
                 java.sql.Statement st = c.createStatement();
                 java.sql.ResultSet rs = st.executeQuery("SELECT 1")) {
                if (rs.next()) {
                    log.log("[SqlServer] Servidor pronto via JDBC (tentativa " + tentativa + ").");
                    return true;
                }
            } catch (Exception e) {
                ultErro = e.getMessage();
            }
            dormir(2000);
        }
        if (!ultErro.isEmpty()) log.log("[SqlServer] (último erro de conexão JDBC: " + ultErro.trim() + ")");
        return false;
    }

    /**
     * Resolve o caminho do sqlcmd dentro do container (tools18 nas imagens novas, tools nas antigas).
     * Usa {@code test -f} via shell — instantâneo e SEM TLS (não depende do SQL Server estar pronto).
     */
    private void resolverSqlcmdPath(LogCallback log) {
        String[] candidatos = { "/opt/mssql-tools18/bin/sqlcmd", "/opt/mssql-tools/bin/sqlcmd" };
        for (String path : candidatos) {
            DockerResult r = exec(log, false, TIMEOUT_CURTO, "docker", "exec", containerName, "test", "-f", path);
            if (r.exit == 0) { sqlcmdPath = path; return; }
        }
        // Nenhum respondeu ainda — mantém o default (tools18); o restore/attach tentará mesmo assim.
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
            if (!done) { p.destroyForcibly();   // fecha o cano e solta o dreno
                dreno.join(2000); return new DockerResult(-1, textoDe(sb) + "\n[timeout após " + timeoutSec + "s]"); }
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
