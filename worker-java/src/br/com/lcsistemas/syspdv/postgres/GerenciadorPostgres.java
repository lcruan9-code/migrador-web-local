package br.com.lcsistemas.syspdv.postgres;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Gerencia o ciclo de vida de uma instância efêmera de PostgreSQL em <b>Docker</b>,
 * usada para restaurar e ler um backup do cliente. É o equivalente Postgres do
 * {@code GerenciadorFirebird}, mas em vez de iniciar um binário local, sobe um
 * container {@code postgres:<versão>} da versão exata que gerou o backup.
 *
 * <p><b>Por que Docker:</b> cobre todas as versões (9.1 → 17) com imagens oficiais,
 * roda idêntico no Windows (Docker Desktop) e no servidor Linux (online), e isola
 * cada job em seu próprio container + porta — destruído ao final.
 *
 * <p><b>Nada aqui pode depender de ferramenta que só existe em versão nova.</b> O
 * {@code pg_isready} nasceu no PostgreSQL 9.3; a sonda de prontidão usava ele e, no primeiro
 * cliente em 9.1 (SUPERNET, 05/11/2026), o container subiu em 12 segundos e a migração morreu
 * assim mesmo — 120 s perguntando por um binário ausente, com a mensagem inútil "servidor não
 * ficou pronto a tempo". Medido no container: {@code pg_wrapper: pg_isready was not found in
 * /usr/lib/postgresql/9.1/bin}. Hoje a sonda é uma conexão JDBC de verdade (ver
 * {@link #sondar}).
 *
 * <p><b>Instância por job</b> (não estático): cada migração cria seu próprio
 * gerenciador com nome de container único, permitindo jobs concorrentes sem
 * conflito de porta.
 *
 * <p>Fluxo:
 * <pre>
 *   GerenciadorPostgres gp = new GerenciadorPostgres(null);
 *   gp.prepararInstancia(config, backupFile, log);   // sobe + restaura + seta config.pgPorta
 *   // ... engine conecta via JDBC e lê ...
 *   gp.encerrar(log);                                  // docker rm -f
 * </pre>
 */
public class GerenciadorPostgres {

    private static final Logger LOG = Logger.getLogger(GerenciadorPostgres.class.getName());

    /** Label aplicado a todo container desta aplicação — usado p/ limpeza de órfãos. */
    public static final String LABEL = "migrador-job";

    /** Senha fixa do superusuário no container efêmero (nunca exposto à rede externa). */
    private static final String PG_PASSWORD = "migrador";

    // Timeouts (segundos)
    private static final long TIMEOUT_RUN     = 600;   // inclui pull da imagem na 1ª vez
    private static final long TIMEOUT_READY    = 120;  // espera o servidor aceitar conexão
    private static final long TIMEOUT_RESTORE = 3600;  // restore de bancos grandes (até 1h)
    private static final long TIMEOUT_CURTO    = 30;

    private final String  containerName;
    private volatile boolean iniciado = false;

    /**
     * @param jobId identificador opcional para rastreabilidade; se nulo, gera um único.
     */
    public GerenciadorPostgres(String jobId) {
        String base = (jobId != null && !jobId.trim().isEmpty())
            ? jobId.trim().replaceAll("[^A-Za-z0-9_-]", "")
            : Long.toHexString(System.nanoTime());
        if (base.length() > 16) base = base.substring(0, 16);
        this.containerName = "migrador-pg-" + base;
    }

    public String getContainerName() { return containerName; }

    /**
     * Restaura SO' estas tabelas, em vez do backup inteiro.
     *
     * Existe para a inspecao: para listar os locais de estoque do GESTORES basta
     * uma tabela de algumas dezenas de linhas, e restaurar 645 MB para le-la seria
     * pagar o custo da migracao inteira so' para montar uma combo. Vazio = restaura
     * tudo, que e' o comportamento de sempre.
     */
    public void setSomenteTabelas(List<String> tabelas) {
        this.somenteTabelas = (tabelas == null) ? new ArrayList<String>() : tabelas;
    }
    private List<String> somenteTabelas = new ArrayList<String>();

    // =========================================================================
    //  API pública
    // =========================================================================

    /** Verifica se o Docker está disponível e respondendo. */
    public static boolean dockerDisponivel(LogCallback log) {
        try {
            DockerResult r = exec(log, false, TIMEOUT_CURTO, "docker", "version", "--format", "{{.Server.Version}}");
            if (r.exit == 0) {
                if (log != null) log.log("[Postgres] Docker disponível (server " + r.out.trim() + ").");
                return true;
            }
            if (log != null) log.log("[Postgres] Docker não respondeu (exit " + r.exit + ").");
            return false;
        } catch (Exception e) {
            if (log != null) log.log("[Postgres] Docker não encontrado: " + e.getMessage());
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
            if (log != null) log.log("[Postgres] Containers órfãos removidos.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorPostgres] limparOrfaos: " + e.getMessage());
        }
    }

    /**
     * Sobe o container da versão correta, restaura o schema do backup e ajusta
     * {@code config.pgPorta} para a porta exposta no host.
     *
     * @return {@code true} se a instância ficou pronta para conexão.
     */
    public boolean prepararInstancia(MigracaoConfig config, File backup, LogCallback log) {
        if (!dockerDisponivel(log)) {
            log.log("[Postgres] ❌ Docker é obrigatório para migrar PostgreSQL. "
                + "Instale o Docker Desktop (Windows) ou docker engine (Linux).");
            return false;
        }

        if (backup == null || !backup.isFile()) {
            log.log("[Postgres] ❌ Backup não encontrado: " + backup);
            return false;
        }

        // 1. Resolver imagem (override do portal tem prioridade; senão auto-detecta)
        String imagem = DetectorPostgres.resolverImagem(backup, config.getPgVersaoForcada());
        if (imagem == null) {
            log.log("[Postgres] ❌ Não foi possível detectar a versão do backup. "
                + "Informe a versão manualmente no portal (override).");
            return false;
        }
        String versaoDetectada = DetectorPostgres.detectarVersao(backup);
        log.log("[Postgres] Versão do backup: "
            + (versaoDetectada != null ? versaoDetectada : "(override)")
            + " → imagem " + imagem);

        // 2-3. docker run -d com retry de porta (Windows/WinNAT pode reservar faixas)
        int porta = -1;
        DockerResult run = null;
        for (int tentativa = 1; tentativa <= 8 && porta < 0; tentativa++) {
            int p = portaLivre();
            if (p <= 0) continue;
            // Limpa qualquer resíduo da tentativa anterior com este nome
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            log.log("[Postgres] Subindo container " + containerName + " (porta " + p
                + ") — pode levar minutos no 1º uso (download da imagem)...");
            run = exec(log, true, TIMEOUT_RUN,
                "docker", "run", "-d",
                "--name", containerName,
                "--label", LABEL + "=" + containerName,
                "--shm-size=256m",
                "-e", "POSTGRES_PASSWORD=" + PG_PASSWORD,
                "-p", "127.0.0.1:" + p + ":5432",
                imagem);
            if (run.exit == 0) { porta = p; break; }
            String o = (run.out == null ? "" : run.out.toLowerCase());
            boolean erroPorta = o.contains("ports are not available")
                             || o.contains("bind") || o.contains("address already in use")
                             || o.contains("permission");
            if (erroPorta) {
                log.log("[Postgres] Porta " + p + " indisponível (WinNAT?) — tentando outra...");
                continue;
            }
            log.log("[Postgres] ❌ Falha ao subir container: " + run.out.trim());
            return false;   // erro não relacionado a porta — aborta
        }
        if (porta < 0) {
            log.log("[Postgres] ❌ Não foi possível alocar porta para o container após várias tentativas.");
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            return false;
        }
        iniciado = true; // container existe — precisa de teardown mesmo se etapas seguintes falharem

        // 4. Esperar o servidor aceitar conexões
        if (!esperarPronto(log, porta)) {
            log.log("[Postgres] ❌ Servidor não ficou pronto a tempo (" + TIMEOUT_READY + "s).");
            return false;
        }

        // 5. Copiar o backup para dentro do container
        log.log("[Postgres] Copiando backup para o container...");
        DockerResult cp = exec(log, false, TIMEOUT_RUN,
            "docker", "cp", backup.getAbsolutePath(), containerName + ":/tmp/dump.backup");
        if (cp.exit != 0) {
            log.log("[Postgres] ❌ Falha ao copiar backup: " + cp.out.trim());
            return false;
        }

        // 6. Restaurar (só o schema necessário, ignorando owners/privilégios)
        String schema = config.getPgSchema();

        // Com filtro de tabelas (-t) o pg_restore pula a entrada CREATE SCHEMA do archive e
        // todo COPY morre com "schema não existe". Criar antes resolve; sem filtro nada muda.
        if (!somenteTabelas.isEmpty() && !schema.isEmpty()) {
            exec(log, true, TIMEOUT_CURTO, "docker", "exec", containerName,
                "psql", "-U", config.getPgUsuario(), "-d", config.getPgDatabase(),
                "-c", "CREATE SCHEMA IF NOT EXISTS \"" + schema + "\"");
        }
        criarExtensoes(config, log);

        log.log("[Postgres] Restaurando " + (schema.isEmpty() ? "(backup inteiro)" : "schema '" + schema + "'")
            + " — isso pode demorar em bancos grandes...");
        List<String> restore = new ArrayList<>();
        restore.add("docker"); restore.add("exec"); restore.add(containerName);
        restore.add("pg_restore");
        restore.add("-U"); restore.add(config.getPgUsuario());
        restore.add("-d"); restore.add(config.getPgDatabase());
        if (!schema.isEmpty()) { restore.add("-n"); restore.add(schema); }
        for (String t : somenteTabelas) { restore.add("-t"); restore.add(t); }
        restore.add("--no-owner");
        restore.add("--no-privileges");
        restore.add("-j"); restore.add("2");          // tentativa de restore paralelo (custom seekable)
        restore.add("/tmp/dump.backup");
        DockerResult rs = exec(log, true, TIMEOUT_RESTORE, restore.toArray(new String[0]));

        // Fallback ADITIVO e ISOLADO: custom archives NÃO-seekable (gerados via pipe) não
        // suportam restore paralelo → "parallel restore is not supported with this archive
        // file format" e NADA é restaurado. SÓ nesse caso específico repetimos SEM -j
        // (sequencial). Sistemas cujo restore paralelo já funciona ficam 100% inalterados.
        if (rs.exit != 0 && rs.out != null
                && rs.out.toLowerCase().contains("parallel restore is not supported")) {
            log.log("[Postgres] Archive não suporta restore paralelo (-j) — repetindo em modo sequencial...");
            List<String> seq = new ArrayList<>();
            seq.add("docker"); seq.add("exec"); seq.add(containerName);
            seq.add("pg_restore");
            seq.add("-U"); seq.add(config.getPgUsuario());
            seq.add("-d"); seq.add(config.getPgDatabase());
            if (!schema.isEmpty()) { seq.add("-n"); seq.add(schema); }
            for (String t : somenteTabelas) { seq.add("-t"); seq.add(t); }
            seq.add("--no-owner");
            seq.add("--no-privileges");
            seq.add("/tmp/dump.backup");
            rs = exec(log, true, TIMEOUT_RESTORE, seq.toArray(new String[0]));
        }

        if (rs.exit != 0) {
            // pg_restore retorna !=0 mesmo com avisos não-fatais (ex: role inexistente).
            // Logamos mas NÃO abortamos — os dados normalmente foram criados.
            int tabelasPerdidas = contarTabelasQueNaoNasceram(rs.out);
            if (tabelasPerdidas > 0) {
                // "Prosseguindo" vale para aviso de role/privilegio. CREATE TABLE que falha e'
                // outra coisa: a tabela NAO existe, e a migracao vai morrer depois sem dizer
                // por que. Pelo menos o log passa a apontar a causa.
                log.log("[Postgres] ❌ " + tabelasPerdidas + " tabela(s) NAO foram criadas no"
                    + " restore (CREATE TABLE falhou). A migracao vai falhar ao ler alguma delas."
                    + " Causa tipica: funcao/extensao que o dump usa e o container nao tem.");
            }
            log.log("[Postgres] ⚠ pg_restore terminou com código " + rs.exit
                + " (avisos são comuns: roles/privilégios do cluster origem). Prosseguindo.");
        } else {
            log.log("[Postgres] ✅ Restore concluído.");
        }

        // 7. Ajustar porta de conexão na config
        config.setPgPorta(String.valueOf(porta));
        config.setPgHost("localhost");
        log.log("[Postgres] Instância pronta: " + config.buildUrlPostgres());
        return true;
    }

    /**
     * Cria no container as extensões que o backup declara, ANTES do restore.
     *
     * <p>MEDIDO EM 20/10/2026 (ATUAL SISTEMAS, backup de 124 MB): o dump declara
     * {@code citext}, {@code unaccent} e {@code uuid-ossp}, e 15 tabelas — entre elas a
     * {@code cadpro} e a {@code estsal}, que a migração lê — têm coluna
     * {@code DEFAULT public.uuid_generate_v4()}. Restaurando com {@code -n public} o
     * pg_restore <b>pula as entradas EXTENSION</b> (extensão não pertence a schema), a função
     * não existe e esses CREATE TABLE falham em cascata: as tabelas simplesmente não nascem, o
     * restore segue com "erros ignorados" e a migração morre depois dizendo que a tabela não
     * existe — um recado que não aponta para a causa.
     *
     * <p>A lista sai do próprio archive, não de uma constante: o que o backup pedir, o
     * container passa a ter.
     */
    private void criarExtensoes(MigracaoConfig config, LogCallback log) {
        DockerResult toc = exec(log, true, TIMEOUT_CURTO, "docker", "exec", containerName,
            "pg_restore", "-l", "/tmp/dump.backup");
        if (toc.exit != 0 || toc.out == null) return;

        List<String> nomes = new ArrayList<>();
        for (String linha : quebrarLinhas(toc.out)) {
            String nome = extensaoDaLinha(linha);
            if (nome != null && !nomes.contains(nome)) nomes.add(nome);
        }
        if (nomes.isEmpty()) return;

        log.log("[Postgres] Extensões que o backup pede: " + String.join(", ", nomes));
        for (String nome : nomes) {
            DockerResult r = exec(log, true, TIMEOUT_CURTO, "docker", "exec", containerName,
                "psql", "-U", config.getPgUsuario(), "-d", config.getPgDatabase(),
                "-c", sqlCriarExtensao(nome));
            if (r.exit != 0) {
                log.log("[Postgres] ⚠ Não consegui criar a extensão '" + nome + "' — tabela que"
                    + " dependa dela não vai nascer. " + (r.out == null ? "" : r.out.trim()));
            }
        }
    }

    /**
     * O nome da extensão numa linha do {@code pg_restore -l}, ou {@code null}.
     *
     * <p>O formato é {@code "2; 3079 62336 EXTENSION - citext "}: o nome vem depois do
     * {@code "EXTENSION - "}. A linha de COMMENT ({@code "COMMENT - EXTENSION citext"}) não
     * conta.
     */
    static String extensaoDaLinha(String linha) {
        if (linha == null) return null;
        String l = linha.trim();
        if (l.startsWith(";") || l.contains("COMMENT")) return null;
        int i = l.indexOf("EXTENSION - ");
        if (i < 0) return null;
        String resto = l.substring(i + "EXTENSION - ".length()).trim();
        if (resto.isEmpty()) return null;
        // Depois do nome pode vir o owner; fica so' o primeiro token.
        int esp = resto.indexOf(' ');
        String nome = (esp < 0 ? resto : resto.substring(0, esp)).trim();
        return nome.isEmpty() ? null : nome;
    }

    /**
     * O SQL que cria uma extensão <b>sem usar aspas duplas</b>.
     *
     * <p>MEDIDO EM 20/10/2026: o nome {@code uuid-ossp} tem hífen e precisa de aspas no
     * Postgres, mas escrever {@code CREATE EXTENSION ... "uuid-ossp"} daqui não chega inteiro —
     * no Windows o {@code ProcessBuilder} monta a linha de comando e <b>come as aspas duplas
     * do argumento</b>. O psql recebia {@code uuid-ossp} pelado e respondia "syntax error at
     * or near -"; a extensão não nascia e 16 tabelas iam junto, entre elas cadpro e estsal.
     *
     * <p>A saída é não ter aspa dupla nenhuma no comando: o {@code quote_ident} põe a aspa do
     * lado do servidor, e o {@code DO $$ ... $$} só usa aspa simples, que passa inteira.
     */
    static String sqlCriarExtensao(String nome) {
        return "DO $$ BEGIN EXECUTE 'CREATE EXTENSION IF NOT EXISTS ' || quote_ident('"
             + nome.replace("'", "''") + "'); END $$;";
    }

    /** Quantos {@code CREATE TABLE} o restore deixou pelo caminho. */
    static int contarTabelasQueNaoNasceram(String saida) {
        if (saida == null) return 0;
        int n = 0;
        for (String linha : quebrarLinhas(saida)) {
            if (linha.contains("Command was: CREATE TABLE")) n++;
        }
        return n;
    }

    /** Quebra a saída em linhas sem depender do fim de linha do container. */
    static String[] quebrarLinhas(String texto) {
        if (texto == null) return new String[0];
        return texto.replace("\r", "").split("\n", -1);
    }

    /**
     * Restaura <b>mais um</b> backup no container já de pé, num banco próprio, e devolve o
     * nome desse banco (ou {@code null} se não deu).
     *
     * <p>Serve à migração que traz o estoque das filiais: cada loja do ARPA é um banco
     * separado, e todos precisam estar acessíveis ao mesmo tempo para o step casar produto por
     * produto. Reaproveitar o container do principal evita subir um Postgres por loja.
     *
     * <p>Restaura <b>só o schema e as tabelas que o filtro já definiu</b> para o principal —
     * numa migração de estoque de filial isso costuma ser uma tabela só. Erro aqui
     * <b>não derruba a migração</b>: o estoque daquela filial simplesmente não vem, e o step
     * avisa. O cadastro da matriz, que é o grosso do trabalho, não pode ser perdido por causa
     * de um backup de filial corrompido.
     */
    public String restaurarBancoAdicional(MigracaoConfig config, File backup, String nomeBanco,
                                          LogCallback log) {
        if (!iniciado) {
            if (log != null) log.log("[Postgres] container nao esta' de pe' — filial ignorada.");
            return null;
        }
        if (backup == null || !backup.isFile()) {
            if (log != null) log.log("[Postgres] backup da filial nao encontrado: " + backup);
            return null;
        }

        String destino = "/tmp/filial_" + nomeBanco + ".backup";
        try {
            if (log != null) {
                log.log("[Postgres] Filial: copiando " + backup.getName() + " para o container...");
            }
            DockerResult cp = exec(log, true, TIMEOUT_RESTORE,
                "docker", "cp", backup.getAbsolutePath(), containerName + ":" + destino);
            if (cp.exit != 0) {
                if (log != null) log.log("[Postgres] Filial: docker cp falhou — " + cp.out);
                return null;
            }

            exec(log, false, TIMEOUT_CURTO, "docker", "exec", containerName,
                "createdb", "-U", config.getPgUsuario(), nomeBanco);

            List<String> restore = new ArrayList<>();
            restore.add("docker"); restore.add("exec"); restore.add(containerName);
            restore.add("pg_restore");
            restore.add("-U"); restore.add(config.getPgUsuario());
            restore.add("-d"); restore.add(nomeBanco);
            String schema = config.getPgSchema() == null ? "" : config.getPgSchema().trim();
            if (!schema.isEmpty()) { restore.add("-n"); restore.add(schema); }
            for (String t : somenteTabelas) { restore.add("-t"); restore.add(t); }
            restore.add("--no-owner");
            restore.add("--no-privileges");
            // --disable-triggers: a base da filial entra SEM o resto do cadastro, entao as
            // chaves estrangeiras do proprio ARPA nao fecham e o restore abortaria no meio.
            restore.add("--disable-triggers");
            restore.add(destino);
            DockerResult rs = exec(log, true, TIMEOUT_RESTORE, restore.toArray(new String[0]));
            if (rs.exit != 0 && log != null) {
                log.log("[Postgres] Filial: pg_restore terminou com codigo " + rs.exit
                    + " (avisos sao comuns; o step confere se os dados vieram).");
            }
            if (log != null) log.log("[Postgres] Filial restaurada no banco '" + nomeBanco + "'.");
            return nomeBanco;
        } catch (Exception e) {
            if (log != null) log.log("[Postgres] Filial: falha ao restaurar — " + e.getMessage());
            LOG.warning("[GerenciadorPostgres] restaurarBancoAdicional: " + e.getMessage());
            return null;
        }
    }

    /** Para e remove o container desta instância (se foi iniciado por este gerenciador). */
    public void encerrar(LogCallback log) {
        if (!iniciado) return;
        try {
            exec(log, false, TIMEOUT_CURTO, "docker", "rm", "-f", containerName);
            if (log != null) log.log("[Postgres] Container " + containerName + " removido.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorPostgres] encerrar: " + e.getMessage());
        } finally {
            iniciado = false;
        }
    }

    // =========================================================================
    //  Internos
    // =========================================================================

    /**
     * Espera o servidor do container aceitar conexão <b>na porta do host</b>.
     *
     * <p>A sonda é a própria conexão JDBC que a engine vai abrir logo depois — não um
     * utilitário de linha de comando de dentro do container. Isso resolve duas coisas de uma
     * vez: funciona em qualquer versão (o {@code pg_isready} só existe de 9.3 pra cima, e foi
     * o que derrubou o primeiro cliente em 9.1) e testa o caminho que importa. Durante o
     * {@code initdb} a imagem oficial sobe um servidor temporário que escuta <b>só no socket
     * unix</b>, com {@code listen_addresses=''}; uma sonda de dentro do container daria
     * "pronto" cedo demais, e a conexão de fora ainda falharia. Daqui, não dá.
     */
    private boolean esperarPronto(LogCallback log, int porta) {
        long fim = System.currentTimeMillis() + TIMEOUT_READY * 1000L;
        int tentativa = 0;
        String ultimoErro = "(nenhuma resposta)";
        while (System.currentTimeMillis() < fim) {
            tentativa++;
            // Container que morreu não vai ficar pronto: aborta já, em vez de gastar o timeout.
            if (!containerRodando(log)) {
                log.log("[Postgres] ❌ O container parou sozinho durante a subida.");
                despejarLogDoContainer(log);
                return false;
            }
            String erro = sondar("127.0.0.1", porta, PG_PASSWORD);
            if (erro == null) {
                log.log("[Postgres] Servidor pronto (tentativa " + tentativa + ").");
                return true;
            }
            ultimoErro = erro;
            dormir(2000);
        }
        // Falha de subida nunca em silêncio: o log do container diz o que a sonda não sabe.
        log.log("[Postgres] Último erro da sonda: " + ultimoErro);
        despejarLogDoContainer(log);
        return false;
    }

    /**
     * Tenta uma conexão JDBC e um {@code SELECT 1}.
     *
     * @return {@code null} se o servidor respondeu; a mensagem do erro, se não.
     */
    static String sondar(String host, int porta, String senha) {
        Properties p = new Properties();
        p.setProperty("user", "postgres");
        p.setProperty("password", senha);
        p.setProperty("connectTimeout", "3");   // segundos — não trava a espera
        p.setProperty("socketTimeout", "5");
        p.setProperty("loginTimeout", "3");
        // Banco 'postgres' sempre existe; o banco de destino do restore pode ainda não existir.
        String url = "jdbc:postgresql://" + host + ":" + porta + "/postgres";
        try (Connection c = DriverManager.getConnection(url, p);
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT 1")) {
            return r.next() ? null : "SELECT 1 não devolveu linha";
        } catch (Throwable e) {
            String m = e.getMessage();
            return (m == null || m.trim().isEmpty()) ? e.getClass().getName() : m.trim();
        }
    }

    private boolean containerRodando(LogCallback log) {
        DockerResult r = exec(log, false, TIMEOUT_CURTO,
            "docker", "inspect", "-f", "{{.State.Running}}", containerName);
        return r.exit == 0 && r.out != null && r.out.toLowerCase().contains("true");
    }

    private void despejarLogDoContainer(LogCallback log) {
        DockerResult r = exec(log, false, TIMEOUT_CURTO,
            "docker", "logs", "--tail", "20", containerName);
        if (r.out == null || r.out.trim().isEmpty()) return;
        log.log("[Postgres] Últimas linhas do container:");
        for (String linha : quebrarLinhas(r.out)) {
            if (!linha.trim().isEmpty()) log.log("    " + linha);
        }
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
