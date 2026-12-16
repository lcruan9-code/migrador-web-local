package br.com.lcsistemas.syspdv.mysqldump;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Gerencia o ciclo de vida de uma instância efêmera de <b>MySQL 5.7</b> em Docker,
 * usada para restaurar um <b>dump {@code .sql}</b> (mysqldump) e servir os steps de
 * migração que leem do banco restaurado.
 *
 * <p>É o equivalente "dump .sql" do {@link br.com.lcsistemas.syspdv.digisat.GerenciadorDigisat}
 * (que importa um dump MongoDB): sobe um container {@code mysql:5.7}, espera o servidor
 * aceitar conexões JDBC (SEM database — o dump ainda não criou o schema), roda
 * {@code mysql -uroot -p<senha>} com o {@code .sql} inteiro no stdin e ajusta
 * {@code config.mysqlOrigemPorta}. Destruído ao final.
 *
 * <p><b>Caso STI3 Power Stock:</b> o próprio dump contém {@code CREATE DATABASE sti3database}
 * e {@code CREATE TABLE `sti3database`.`x`}, logo NÃO passamos {@code MYSQL_DATABASE}. A
 * imagem 5.7 casa com o dump (charset latin1 preservado pelos CHARSET por tabela).
 *
 * <p><b>Instância por job</b> (não estático): cada migração cria seu próprio gerenciador
 * com nome de container único, permitindo jobs concorrentes sem conflito de porta.
 *
 * <p>Fluxo:
 * <pre>
 *   GerenciadorMysqlDump gd = new GerenciadorMysqlDump(null);
 *   gd.prepararInstancia(config, sqlFile, log);  // sobe + restaura + seta config.mysqlOrigemPorta
 *   // ... engine conecta via JDBC (database=sti3database) e lê ...
 *   gd.encerrar(log);                             // docker rm -f
 * </pre>
 */
public class GerenciadorMysqlDump {

    private static final Logger LOG = Logger.getLogger(GerenciadorMysqlDump.class.getName());

    /** Mesmo label dos demais gerenciadores — usado p/ limpeza de órfãos. */
    public static final String LABEL = "migrador-job";

    private static final String IMAGEM = "mysql:5.7";

    // MEDIDO EM 16/12/2026 (TORONTO WEB, dump de 47 MB gerado por painel web): o cabecalho
    // dizia "Base: vagner_bo (MariaDB 10.6.7)" e TODO CREATE TABLE trazia
    // `DEFAULT unhex(replace(uuid(),'-',''))` — default por expressao, que o MariaDB 10.2+
    // aceita e o MySQL 5.7 nao. Resultado: ERROR 1064 em cada tabela, ERROR 1146 em cada
    // INSERT, e o restore se declarou "com sucesso" por causa do --force. A migracao so'
    // morreu no 1o step ("Table 'nfce.unidade' doesn't exist"), sem apontar a causa.
    // O dump decide a imagem: dialeto de MariaDB so' restaura em servidor MariaDB.
    private static final String IMAGEM_MARIADB = "mariadb:10.6";

    /** Quantos bytes do inicio do dump lemos para descobrir o dialeto. */
    private static final int BYTES_CABECALHO = 4096;

    // Timeouts (segundos)
    private static final long TIMEOUT_RUN     = 600;    // inclui pull da imagem na 1ª vez
    private static final long TIMEOUT_CURTO   = 30;
    private static final long TIMEOUT_RESTORE = 1200;   // dump grande (74 MB) no stdin

    // Espera de readiness via JDBC
    // 5 min, nao 2. O servidor sobe junto com um upload de centenas de MB e, no
    // unificador, logo depois de extrair GBs de .rar — sob essa carga o MySQL ja
    // ficou pronto so' na 8a tentativa. Estourar aqui joga fora o upload inteiro,
    // entao esperar mais e' muito mais barato que falhar.
    private static final long READY_TIMEOUT_MS = 300_000;
    private static final long READY_SLEEP_MS   = 2_000;

    private final String  containerName;
    private volatile boolean iniciado = false;
    /** Senha root usada ao subir o container em prepararInstancia — reaproveitada por restaurarEm. */
    private volatile String senhaRoot;

    /**
     * @param jobId identificador opcional para rastreabilidade; se nulo, gera um único.
     */
    public GerenciadorMysqlDump(String jobId) {
        String base = (jobId != null && !jobId.trim().isEmpty())
            ? jobId.trim().replaceAll("[^A-Za-z0-9_-]", "")
            : Long.toHexString(System.nanoTime());
        if (base.length() > 16) base = base.substring(0, 16);
        this.containerName = "migrador-mysqldump-" + base;
    }

    public String getContainerName() { return containerName; }

    // =========================================================================
    //  API pública
    // =========================================================================

    /** Verifica se o Docker está disponível e respondendo. */
    public static boolean dockerDisponivel(LogCallback log) {
        try {
            DockerResult r = exec(log, false, TIMEOUT_CURTO, null, "docker", "version", "--format", "{{.Server.Version}}");
            if (r.exit == 0) {
                if (log != null) log.log("[MysqlDump] Docker disponível (server " + r.out.trim() + ").");
                return true;
            }
            if (log != null) log.log("[MysqlDump] Docker não respondeu (exit " + r.exit + ").");
            return false;
        } catch (Exception e) {
            if (log != null) log.log("[MysqlDump] Docker não encontrado: " + e.getMessage());
            return false;
        }
    }

    /**
     * Remove containers órfãos de jobs anteriores que crasharam (mesmo label).
     * Deve ser chamado no startup do worker.
     */
    public static void limparOrfaos(LogCallback log) {
        try {
            DockerResult ls = exec(log, false, TIMEOUT_CURTO, null,
                "docker", "ps", "-aq", "--filter", "label=" + LABEL);
            String ids = ls.out.trim();
            if (ids.isEmpty()) return;
            List<String> args = new ArrayList<>();
            args.add("docker"); args.add("rm"); args.add("-f");
            for (String id : ids.split("\\r?\\n")) {
                if (!id.trim().isEmpty()) args.add(id.trim());
            }
            exec(log, false, TIMEOUT_CURTO, null, args.toArray(new String[0]));
            if (log != null) log.log("[MysqlDump] Containers órfãos removidos.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorMysqlDump] limparOrfaos: " + e.getMessage());
        }
    }

    /**
     * Sobe o container MySQL 5.7, restaura o dump {@code .sql} e ajusta
     * {@code config.mysqlOrigemPorta}/{@code mysqlOrigemHost}.
     *
     * @return {@code true} se a instância ficou pronta para conexão.
     */
    public boolean prepararInstancia(MigracaoConfig config, File sqlFile, java.util.function.Consumer<String> logSink) {
        final LogCallback log = (logSink != null) ? logSink::accept : msg -> {};

        if (!dockerDisponivel(log)) {
            log.log("[MysqlDump] ❌ Docker é obrigatório para restaurar o dump .sql. "
                + "Instale o Docker Desktop (Windows) ou docker engine (Linux).");
            return false;
        }

        // sqlFile == null: sobe o servidor vazio e para por aí. O unificador precisa disso
        // — ele coloca cada dump no seu próprio schema via restaurarEm(), e importar um
        // deles aqui antes seria só repetir o passo mais caro (a matriz costuma ter GBs).
        if (sqlFile != null && !sqlFile.isFile()) {
            log.log("[MysqlDump] ❌ Arquivo .sql não encontrado: " + sqlFile);
            return false;
        }

        // O dialeto do dump escolhe a imagem. Sem isso um dump MariaDB entra pela metade
        // num servidor MySQL (ver IMAGEM_MARIADB). As flags abaixo (--sql-mode,
        // --lower-case-table-names, --max-allowed-packet) valem nos dois servidores.
        final String imagem = escolherImagem(sqlFile, log);

        // 1. docker run -d com retry de porta (Windows/WinNAT pode reservar faixas)
        int porta = -1;
        for (int tentativa = 1; tentativa <= 8 && porta < 0; tentativa++) {
            int p = portaLivre();
            if (p <= 0) continue;
            // Limpa qualquer resíduo da tentativa anterior com este nome
            exec(log, false, TIMEOUT_CURTO, null, "docker", "rm", "-f", containerName);
            log.log("[MysqlDump] Subindo container " + containerName + " (porta " + p
                + ") — pode levar minutos no 1º uso (download da imagem)...");
            // Cria o schema no init (MYSQL_DATABASE) para que os INSERTs NÃO-qualificados
            // do dump (MySQL-Front não emite USE) tenham um database default. O
            // CREATE DATABASE IF NOT EXISTS do próprio dump vira no-op (idempotente).
            DockerResult run = exec(log, true, TIMEOUT_RUN, null,
                "docker", "run", "-d",
                "--name", containerName,
                "--label", LABEL + "=" + containerName,
                "-e", "MYSQL_ROOT_PASSWORD=" + config.getMysqlOrigemSenha(),
                "-e", "MYSQL_DATABASE=" + config.getMysqlOrigemDatabase(),
                "-p", "127.0.0.1:" + p + ":3306",
                imagem,
                // sql_mode não-estrito NO SERVIDOR (arg do mysqld, sem shell/aspas): tolera
                // truncamento em vez de abortar (ERROR 1406/1366) — evita o inferno de aspas
                // de um --init-command dentro do sh -c.
                "--sql-mode=NO_ENGINE_SUBSTITUTION",
                // Nome de tabela sem diferenciar maiúscula (como no Windows, de onde vêm os
                // dumps). O servidor do cliente é Windows: lá `Safqdt` e `safqdt` são a mesma
                // tabela, e o dump sai com as duas grafias. No container (Linux) isso é erro
                // — no Quicksys uma VIEW referencia `Safqdt.CCU001` e o restore ABORTA ali,
                // levando junto todas as tabelas seguintes (safgpr e safcve ficaram vazias no
                // teste). O flag vale porque o data dir nasce com o container: em MySQL 5.7 a
                // opção só é segura quando definida antes da inicialização, que é o caso.
                "--lower-case-table-names=1",
                // MEDIDO EM 20/10/2026 (QUICKSYS, base hidroponia de 321 MB): o dump tinha uma
                // linha de 6,2 MB — um INSERT com o logo da empresa dentro da safemp. O padrao
                // do mysql:5.7 e' 4 MB, entao o servidor derrubava a conexao ali ("server has
                // gone away") e TUDO depois daquela linha ficava de fora, inclusive a saffrn
                // que o step de fornecedor le. Dump de cliente carrega imagem em blob; 512 MB
                // cobre com folga e so' custa memoria quando uma linha grande aparece.
                "--max-allowed-packet=512M");
            if (run.exit == 0) { porta = p; break; }
            String o = (run.out == null ? "" : run.out.toLowerCase());
            boolean erroPorta = o.contains("ports are not available")
                             || o.contains("bind") || o.contains("address already in use")
                             || o.contains("permission");
            if (erroPorta) {
                log.log("[MysqlDump] Porta " + p + " indisponível (WinNAT?) — tentando outra...");
                continue;
            }
            log.log("[MysqlDump] ❌ Falha ao subir container: " + run.out.trim());
            return false;   // erro não relacionado a porta — aborta
        }
        if (porta < 0) {
            log.log("[MysqlDump] ❌ Não foi possível alocar porta para o container após várias tentativas.");
            exec(log, false, TIMEOUT_CURTO, null, "docker", "rm", "-f", containerName);
            return false;
        }
        iniciado = true; // container existe — precisa de teardown mesmo se etapas seguintes falharem
        senhaRoot = config.getMysqlOrigemSenha(); // guardada para restaurarEm usar a mesma senha do container

        // Ajusta a porta/host na config para que buildUrlMysqlOrigem aponte ao container
        config.setMysqlOrigemPorta(porta);
        config.setMysqlOrigemHost("localhost");

        // 2. Esperar o servidor aceitar conexões JDBC (SEM database — sti3database ainda não existe)
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try { Class.forName("com.mysql.jdbc.Driver"); } catch (ClassNotFoundException ignored) {}
        }

        if (!esperarPronto(config, log)) {
            log.log("[MysqlDump] ❌ Servidor MySQL não ficou pronto a tempo.");
            return false;
        }

        if (sqlFile == null) {
            log.log("[MysqlDump] Instância pronta (sem dump inicial): " + config.buildUrlMysqlOrigem());
            return true;
        }

        // 3. Restaurar o dump .sql via stdin do cliente mysql dentro do container
        log.log("[MysqlDump] Restaurando dump .sql (" + (sqlFile.length() / 1_048_576) + " MB) — pode levar minutos...");
        // Restauração robusta para dumps MySQL-Front (sem SET NAMES):
        //  - database default (positional) para os INSERTs NÃO-qualificados do dump;
        //  - --default-character-set=utf8mb4: o dump é majoritariamente utf8; sem isso o
        //    cliente 5.7 assume latin1 e lê os bytes utf8 inflados → "Data too long";
        //  - SET sql_mode='' (init-command): desliga o strict mode do 5.7 (STRICT_TRANS_TABLES),
        //    tolerando truncamento de valores residuais em vez de abortar (ERROR 1406/1366).
        // Prepend SET FOREIGN_KEY_CHECKS=0 ao stream: o dump MySQL-Front cria tabelas em
        // ordem alfabética, então FKs referenciam tabelas ainda não criadas (ERROR 1215).
        // Como só LEMOS os dados, desligar as checagens de FK/unique resolve a ordem sem
        // precisar de --init-command (que quebra por aspas dentro do sh -c). `cat` injeta o
        // dump (stdin do redirectInput) logo após os SETs, tudo canalizado para o mysql.
        // O `sed '1s/^\xef\xbb\xbf//'` remove o BOM UTF-8 da 1ª linha do dump: como o
        // prepend do echo tira o BOM da 1ª posição do stream, o cliente mysql não o
        // descarta mais e quebraria (ERROR 1064 near 'ï»¿ ... CREATE DATABASE').
        DockerResult rest = exec(log, true, TIMEOUT_RESTORE, sqlFile,
            "docker", "exec", "-i", containerName,
            "sh", "-c", "{ echo 'SET FOREIGN_KEY_CHECKS=0; SET UNIQUE_CHECKS=0;'; sed '1s/^\\xef\\xbb\\xbf//'; } | "
                + "mysql --force --max-allowed-packet=512M -uroot -p" + config.getMysqlOrigemSenha()
                + " --default-character-set=utf8mb4 "
                + config.getMysqlOrigemDatabase());
        if (rest.exit != 0) {
            log.log("[MysqlDump] ❌ Restauração falhou (exit " + rest.exit + "): " + abbrev(rest.out));
            return false;
        }
        // O --force existe para tolerar erro residual (ordem de FK, truncamento), mas ele
        // tambem faz o cliente SAIR COM 0 depois de perder o servidor. Em 20/10/2026 um dump
        // derrubou a conexao na linha 13.811 e o restore se declarou "com sucesso" com
        // metade das tabelas vazias; a migracao so' morreu steps depois, com um recado que
        // nao apontava para a causa. Perder o servidor nao e' erro residual: e' restore
        // perdido, e tem que falhar aqui.
        if (perdeuOServidor(rest.out)) {
            log.log("[MysqlDump] ❌ O servidor caiu durante o restore (\"server has gone away\"):"
                + " o dump entrou pela metade. Causa tipica: uma linha maior que o"
                + " max_allowed_packet, ou falta de memoria no container.");
            return false;
        }
        // Mesmo motivo do "server has gone away": ERROR 1064 em CREATE TABLE nao e' erro
        // residual, e' o servidor nao entendendo o dialeto do dump — a tabela nao nasce e
        // todo INSERT dela vira ERROR 1146. O --force engole os dois e sai 0. Falhar aqui,
        // nomeando a causa, custa um log; deixar passar custa a migracao inteira.
        int sintaxe = contarErrosDeSintaxe(rest.out);
        if (sintaxe > 0) {
            log.log("[MysqlDump] ❌ O servidor nao entendeu o dump: " + sintaxe
                + " tabela(s) nao foram criadas (ERROR 1064). Isso e' incompatibilidade de"
                + " dialeto, nao erro residual — confira se o dump e' MariaDB e a imagem"
                + " usada foi " + IMAGEM_MARIADB + ".");
            return false;
        }
        log.log("[MysqlDump] ✅ Dump restaurado com sucesso.");
        if (!importarIrmaos(config, sqlFile, log)) return false;
        ajustarSchemaDoDump(config, log);
        log.log("[MysqlDump] Instância pronta: " + config.buildUrlMysqlOrigem());
        return true;
    }

    /**
     * Restaura os OUTROS {@code .sql} da mesma pasta, para o sistema que entrega
     * <b>um dump por tabela</b>.
     *
     * <p><b>Por que existe.</b> O {@code Descompactador.extrair} devolve o MAIOR arquivo
     * aceito do {@code .rar}. O LC DASHBOARD entrega seis dumps separados, e o maior é o
     * {@code produto.sql} — o {@code saldoproduto.sql}, que guarda o <b>estoque inteiro</b>,
     * jamais seria restaurado. E não daria erro nenhum: a migração terminaria com os produtos
     * certos e saldo zero em todos, que é o tipo de defeito que só aparece na loja do cliente.
     *
     * <p><b>Por que é opt-in</b> ({@code RegistroSistemas.Origem.dumpPorTabela}): os outros
     * dez sistemas {@code mysqldump} entregam um arquivo só. Restaurar os vizinhos sem pedir
     * mudaria o comportamento deles — inclusive num {@code .rar} que por acaso traga o dump de
     * dois bancos diferentes, caso em que a detecção de schema passaria a ver dois candidatos.
     *
     * <p>Não usa o {@link #restaurarEm}: aquele faz {@code DROP DATABASE} antes de importar,
     * e aqui cada arquivo tem de SOMAR ao schema que já está de pé.
     */
    private boolean importarIrmaos(MigracaoConfig config, File sqlFile, LogCallback log) {
        if (sqlFile == null) return true;
        br.com.lcsistemas.syspdv.config.RegistroSistemas.Origem origem =
            br.com.lcsistemas.syspdv.config.RegistroSistemas.origem(config.getSistema());
        if (!origem.dumpPorTabela) return true;

        File pasta = sqlFile.getParentFile();
        File[] todos = (pasta == null) ? null : pasta.listFiles();
        if (todos == null) return true;

        java.util.List<File> irmaos = new java.util.ArrayList<File>();
        for (File f : todos) {
            if (!f.isFile()) continue;
            if (f.getName().equalsIgnoreCase(sqlFile.getName())) continue;
            if (f.getName().toLowerCase().endsWith(".sql")) irmaos.add(f);
        }
        if (irmaos.isEmpty()) {
            log.log("[MysqlDump] Sistema entrega um dump por tabela, mas só veio "
                + sqlFile.getName() + " — nada mais a restaurar.");
            return true;
        }
        // Ordem fixa para o log ser comparável entre execuções. A ordem em si não importa:
        // FOREIGN_KEY_CHECKS está desligado e estes dumps não têm FK declarada.
        java.util.Collections.sort(irmaos, new java.util.Comparator<File>() {
            @Override public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); }
        });

        log.log("[MysqlDump] Dump partido por tabela: mais " + irmaos.size()
            + " arquivo(s) .sql na pasta para restaurar.");
        for (File f : irmaos) {
            log.log("[MysqlDump]   restaurando " + f.getName() + "...");
            DockerResult r = exec(log, true, TIMEOUT_RESTORE, f,
                "docker", "exec", "-i", containerName,
                "sh", "-c", "{ echo 'SET FOREIGN_KEY_CHECKS=0; SET UNIQUE_CHECKS=0;'; "
                    + "sed '1s/^\\xef\\xbb\\xbf//'; } | "
                    + "mysql --force --max-allowed-packet=512M -uroot -p" + config.getMysqlOrigemSenha()
                    + " --default-character-set=utf8mb4 "
                    + config.getMysqlOrigemDatabase());
            if (r.exit != 0) {
                log.log("[MysqlDump] ❌ Falha restaurando " + f.getName() + " (exit " + r.exit + "): "
                    + abbrev(r.out));
                return false;
            }
            // Mesmo motivo do restore principal: com --force o cliente sai 0 mesmo depois de
            // perder o servidor, e aí o dump entrou pela metade.
            if (perdeuOServidor(r.out)) {
                log.log("[MysqlDump] ❌ O servidor caiu restaurando " + f.getName()
                    + " (\"server has gone away\"): o dump entrou pela metade.");
                return false;
            }
        }
        log.log("[MysqlDump] ✅ " + (irmaos.size() + 1) + " arquivo(s) restaurado(s) em "
            + config.getMysqlOrigemDatabase() + ".");
        return true;
    }

    /**
     * Aponta a conexão para o schema em que o dump <b>realmente</b> caiu.
     *
     * <p>O container nasce com {@code MYSQL_DATABASE} no nome registrado em
     * {@code RegistroSistemas}, e o restore roda com esse nome como banco default. Só que um
     * dump que traz {@code USE `outro_banco`} <b>sobrepõe esse default</b>: as tabelas vão
     * para o banco do dump e o registrado fica vazio. A migração conecta no vazio e morre no
     * primeiro step com "Table ... doesn't exist", sem dizer o porquê.
     *
     * <p>Foi o que aconteceu com o I9 em 30/10/2026: ele <b>batiza o banco com o CNPJ do
     * cliente</b> ({@code _51056008000100}), então cada cliente traz um nome diferente e
     * nenhum nome fixo serviria.
     *
     * <p>A escolha é conservadora: se o schema registrado tem tabela, nada muda — é o caso
     * de STI3, SYSON e dos outros dumps que já funcionam. Só quando ele está vazio é que a
     * conexão migra para o schema com mais tabelas, e o log diz que isso aconteceu.
     */
    private void ajustarSchemaDoDump(MigracaoConfig config, LogCallback log) {
        String registrado = config.getMysqlOrigemDatabase();
        DockerResult r = exec(log, false, TIMEOUT_CURTO, null,
            "docker", "exec", containerName,
            "mysql", "-uroot", "-p" + config.getMysqlOrigemSenha(), "-N", "-B", "-e",
            "SELECT TABLE_SCHEMA, COUNT(*) FROM information_schema.TABLES"
          + " WHERE TABLE_TYPE = 'BASE TABLE'"
          + " AND TABLE_SCHEMA NOT IN ('mysql','information_schema','performance_schema','sys')"
          + " GROUP BY TABLE_SCHEMA ORDER BY COUNT(*) DESC");

        if (r.exit != 0) {
            log.log("[MysqlDump] Nao consegui listar os schemas do container; sigo com '"
                  + registrado + "'.");
            return;
        }

        java.util.LinkedHashMap<String, Integer> contagem = lerContagemDeTabelas(r.out);
        String escolhido = escolherSchema(registrado, contagem);
        if (escolhido.equals(registrado)) return;

        log.log("[MysqlDump] O dump criou o proprio banco: as tabelas cairam em '" + escolhido
              + "' (" + contagem.get(escolhido) + " tabelas) e nao em '" + registrado
              + "'. Conectando em '" + escolhido + "'.");
        config.setMysqlOrigemDatabase(escolhido);
    }

    /** Lê a saída {@code -N -B} do mysql (schema TAB contagem) preservando a ordem. */
    static java.util.LinkedHashMap<String, Integer> lerContagemDeTabelas(String saida) {
        java.util.LinkedHashMap<String, Integer> contagem = new java.util.LinkedHashMap<String, Integer>();
        if (saida == null) return contagem;
        for (String linha : saida.split("\\r?\\n")) {
            int tab = linha.indexOf('\t');
            if (tab <= 0) continue;
            String schema = linha.substring(0, tab).trim();
            if (schema.isEmpty()) continue;
            try {
                contagem.put(schema, Integer.valueOf(linha.substring(tab + 1).trim()));
            } catch (NumberFormatException ignored) {
                // linha de aviso do cliente mysql; nao e' contagem
            }
        }
        return contagem;
    }

    /**
     * Qual schema usar: o registrado quando ele tem tabela, senão o maior que houver.
     *
     * <p>Separado do Docker de propósito, para poder ser testado sem container.
     */
    static String escolherSchema(String registrado, java.util.Map<String, Integer> contagem) {
        if (contagem == null || contagem.isEmpty()) return registrado;

        Integer doRegistrado = contagem.get(registrado);
        if (doRegistrado != null && doRegistrado.intValue() > 0) return registrado;

        String melhor = registrado;
        int maior = 0;
        for (java.util.Map.Entry<String, Integer> e : contagem.entrySet()) {
            int n = e.getValue() == null ? 0 : e.getValue().intValue();
            if (n > maior) { maior = n; melhor = e.getKey(); }
        }
        return maior > 0 ? melhor : registrado;
    }

    /** Abertura no formato do dump do LC (MySQL Administrator 1.4). */
    private static void escreverCabecalhoLc(File destino) throws java.io.IOException {
        StringBuilder h = new StringBuilder();
        h.append("-- MySQL Administrator dump 1.4\n");
        h.append("--\n");
        h.append("-- ------------------------------------------------------\n");
        h.append("-- Server version\t5.5.38\n\n\n");
        h.append("/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;\n");
        h.append("/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;\n");
        h.append("/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;\n");
        h.append("/*!40101 SET NAMES utf8 */;\n\n");
        h.append("/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;\n");
        h.append("/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;\n");
        h.append("/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;\n\n\n");
        // SEM "CREATE DATABASE" e SEM "USE": quem escolhe o banco de destino e' quem
        // restaura. Fixar o lc_sistemas aqui tirava essa escolha - o arquivo caia sempre
        // no mesmo banco, e exportar para um CNPJ novo exigia editar o .sql na mao.
        // O corpo nao qualifica tabela (o mysqldump roda sem --databases), entao o script
        // aplica no banco que estiver selecionado na hora de importar.
        java.nio.file.Files.write(destino.toPath(),
                h.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /** Fechamento no padrao do LC: devolve as variaveis de sessao que o cabecalho trocou. */
    private static void escreverRodapeLc(File destino) throws java.io.IOException {
        StringBuilder r = new StringBuilder();
        r.append("\n\n");
        r.append("/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;\n");
        r.append("/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;\n");
        r.append("/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;\n");
        r.append("/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;\n");
        r.append("/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;\n");
        r.append("/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;\n");
        java.nio.file.Files.write(destino.toPath(),
                r.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),
                java.nio.file.StandardOpenOption.APPEND);
    }

    /** Para e remove o container desta instância (se foi iniciado por este gerenciador). */
    public void encerrar(LogCallback log) {
        if (!iniciado) return;
        try {
            exec(log, false, TIMEOUT_CURTO, null, "docker", "rm", "-f", containerName);
            if (log != null) log.log("[MysqlDump] Container " + containerName + " removido.");
        } catch (Exception e) {
            LOG.warning("[GerenciadorMysqlDump] encerrar: " + e.getMessage());
        } finally {
            iniciado = false;
        }
    }

    /**
     * Restaura um dump adicional num schema próprio, dentro do container já iniciado.
     *
     * O unificador usa isto para colocar matriz e filiais lado a lado no mesmo
     * container: `restaurarEm("matriz", ...)`, `restaurarEm("f1", ...)` e assim por
     * diante. O `prepararInstancia` continua servindo os sistemas de um dump só.
     *
     * @return true se o schema foi criado e o dump importado sem erro.
     */
    public boolean restaurarEm(String schema, File sqlFile, LogCallback log) {
        if (!iniciado) {
            log.log("[MysqlDump] restaurarEm chamado antes de prepararInstancia — abortando.");
            return false;
        }
        if (!schema.matches("[A-Za-z0-9_]{1,60}")) {
            log.log("[MysqlDump] Nome de schema invalido: " + schema);
            return false;
        }

        log.log("[MysqlDump] Criando schema " + schema + "...");
        DockerResult criar = exec(log, false, TIMEOUT_CURTO, null,
                "docker", "exec", containerName,
                "mysql", "-uroot", "-p" + senhaRoot, "-e",
                "DROP DATABASE IF EXISTS `" + schema + "`; "
              + "CREATE DATABASE `" + schema + "` DEFAULT CHARACTER SET latin1;");
        if (criar.exit != 0) {
            log.log("[MysqlDump] Falha ao criar schema " + schema + ": " + criar.out);
            return false;
        }

        log.log("[MysqlDump] Importando " + sqlFile.getName() + " em " + schema + "...");
        // O schema alvo so vale se o dump nao trocar de banco no meio do caminho. Dump do
        // LC comeca com "CREATE DATABASE IF NOT EXISTS lc_sistemas; USE lc_sistemas;" — o
        // USE sobrepoe o banco default da linha de comando e TUDO cai em lc_sistemas.
        // Na unificacao isso e destrutivo em silencio: matriz e filial vao para o mesmo
        // schema e a segunda sobrescreve a primeira. Por isso as duas linhas sao cortadas
        // do stream (ancoradas em linha inteira, para nao pegar dado dentro de INSERT).
        // FOREIGN_KEY_CHECKS=0: o dump cria tabelas em ordem alfabetica, entao ha FK
        // apontando para tabela ainda inexistente (mesmo motivo do prepararInstancia).
        DockerResult imp = exec(log, false, TIMEOUT_RESTORE, sqlFile,
                "docker", "exec", "-i", containerName,
                "sh", "-c", "{ echo 'SET FOREIGN_KEY_CHECKS=0; SET UNIQUE_CHECKS=0;'; "
                    + "sed -E '1s/^\\xef\\xbb\\xbf//; "
                    + "/^USE[ `][^;]*;[[:space:]]*$/Id; "
                    + "/^CREATE DATABASE[ `][^;]*;[[:space:]]*$/Id'; } | "
                    + "mysql -uroot -p" + senhaRoot + " --default-character-set=latin1 " + schema);
        if (imp.exit != 0) {
            log.log("[MysqlDump] Falha ao importar em " + schema + ": " + imp.out);
            return false;
        }

        log.log("[MysqlDump] Schema " + schema + " pronto.");
        return true;
    }

    /**
     * Exporta um schema do container para um arquivo {@code .sql} local.
     *
     * Usado pelo unificador para entregar a matriz já unificada. O dump sai SEM
     * {@code CREATE DATABASE} e SEM {@code USE} (é {@code mysqldump <schema>}, não
     * {@code --databases}), no mesmo formato que a migração normal entrega — quem
     * importa escolhe o banco de destino.
     *
     * A saída vai direto para o arquivo, nunca para memória: a matriz real do caso
     * de 2026-09-05 rendeu 2,87 GB, e ler isso num {@code String} derruba o worker.
     *
     * @return true se o arquivo foi gerado e não ficou vazio
     */
    /**
     * Nome do banco escrito no dump entregue. O schema no container é "matriz", mas
     * quem recebe o arquivo espera restaurar em {@code lc_sistemas} — é o nome que o
     * dump de origem traz e o que o LC procura.
     */
    public static final String BANCO_LC = "lc_sistemas";

    public boolean exportarSchema(String schema, File destino, LogCallback log) {
        return exportarSchema(schema, destino, null, log);
    }

    /**
     * Exporta o schema no MESMO formato do dump que o LC produz e consome.
     *
     * O mysqldump cru entrega um arquivo que se identifica como
     * "MySQL dump 10.13 Distrib 5.7.44, for Linux" e sem {@code CREATE DATABASE} —
     * o dump do LC é "MySQL Administrator dump 1.4", declara {@code SET NAMES utf8}
     * Entregar o formato do LC é o que faz o arquivo ser restaurável do jeito que o
     * pessoal já conhece, sem passo manual nenhum.
     *
     * <p><b>O cabeçalho NÃO traz {@code CREATE DATABASE} nem {@code USE}</b> (mudou em
     * 23/10/2026). Trazia, para imitar o dump do LC ao pé da letra — mas isso prendia o
     * arquivo ao banco {@code lc_sistemas}: na exportação para um CNPJ novo, ou em qualquer
     * restauração num banco de outro nome, o operador tinha de editar o {@code .sql} à mão.
     * Sem as duas linhas, quem escolhe o destino é quem restaura.
     *
     * <p>Isso só é seguro porque o corpo <b>não qualifica as tabelas</b>: o
     * {@code mysqldump} é chamado sem {@code --databases}, com o schema como argumento
     * posicional, e os {@code INSERT INTO `tabela`} saem sem prefixo de banco.
     *
     * O charset acompanha o cabeçalho: se o arquivo declara utf8, os dados precisam
     * sair em utf8, senão acento vira lixo na restauração.
     *
     * @param tabelas quais exportar; {@code null} ou vazio exporta o schema inteiro.
     */
    public boolean exportarSchema(String schema, File destino, java.util.List<String> tabelas,
                                  LogCallback log) {
        if (!iniciado) {
            if (log != null) log.log("[MysqlDump] exportarSchema antes de prepararInstancia — abortando.");
            return false;
        }
        if (!schema.matches("[A-Za-z0-9_]{1,60}")) {
            if (log != null) log.log("[MysqlDump] Nome de schema invalido: " + schema);
            return false;
        }

        if (log != null) {
            log.log("[MysqlDump] Gerando o dump de " + schema
                    + (tabelas == null || tabelas.isEmpty()
                        ? " (schema inteiro)" : " (" + tabelas.size() + " tabelas)")
                    + " — pode levar minutos...");
        }
        File erros = new File(destino.getAbsolutePath() + ".err");
        try {
            escreverCabecalhoLc(destino);

            List<String> cmd = new ArrayList<>(java.util.Arrays.asList(
                    "docker", "exec", containerName,
                    "mysqldump", "-uroot", "-p" + senhaRoot,
                    "--default-character-set=utf8",
                    "--single-transaction", "--skip-lock-tables",
                    "--no-tablespaces", "--set-gtid-purged=OFF",
                    "--skip-comments",          // o cabeçalho é o nosso, não o do mysqldump
                    "--skip-set-charset",       // idem: o SET NAMES já está no cabeçalho
                    schema));
            if (tabelas != null && !tabelas.isEmpty()) {
                for (String t : tabelas) {
                    if (!t.matches("[A-Za-z0-9_]{1,64}")) {
                        if (log != null) log.log("[MysqlDump] Nome de tabela invalido: " + t);
                        return false;
                    }
                    cmd.add(t);
                }
            }
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(destino));
            pb.redirectError(erros);
            Process p = pb.start();
            boolean done = p.waitFor(TIMEOUT_RESTORE, TimeUnit.SECONDS);
            if (!done) {
                p.destroyForcibly();
                if (log != null) log.log("[MysqlDump] ❌ mysqldump estourou o tempo limite.");
                return false;
            }
            if (p.exitValue() != 0) {
                if (log != null) log.log("[MysqlDump] ❌ mysqldump falhou (exit " + p.exitValue()
                        + "): " + abbrev(lerInicio(erros)));
                return false;
            }
            if (!destino.isFile() || destino.length() == 0) {
                if (log != null) log.log("[MysqlDump] ❌ O dump gerado ficou vazio.");
                return false;
            }
            escreverRodapeLc(destino);
            if (log != null) {
                log.log("[MysqlDump] ✅ Dump de " + schema + " gerado ("
                        + (destino.length() / 1_048_576) + " MB).");
            }
            return true;
        } catch (Exception e) {
            if (log != null) log.log("[MysqlDump] ❌ Falha ao exportar " + schema + ": " + e.getMessage());
            return false;
        } finally {
            if (erros.exists() && erros.length() == 0) erros.delete();
        }
    }

    /** Primeiros 4 KB de um arquivo de erro — o suficiente para o diagnóstico. */
    private static String lerInicio(File f) {
        if (f == null || !f.isFile()) return "";
        try (BufferedReader br = new BufferedReader(new java.io.FileReader(f))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null && sb.length() < 4096) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    // =========================================================================
    //  Internos
    // =========================================================================

    /**
     * Tenta abrir uma conexão JDBC ao servidor SEM database (usa "mysql") até aceitar.
     * NÃO usa sti3database no readiness — o dump ainda não o criou.
     */
    private boolean esperarPronto(MigracaoConfig config, LogCallback log) {
        long fim = System.currentTimeMillis() + READY_TIMEOUT_MS;
        int tentativa = 0;
        String url = "jdbc:mysql://" + config.getMysqlOrigemHost() + ":" + config.getMysqlOrigemPorta()
            + "/mysql?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        while (System.currentTimeMillis() < fim) {
            tentativa++;
            try (Connection c = DriverManager.getConnection(url,
                    config.getMysqlOrigemUsuario(), config.getMysqlOrigemSenha())) {
                log.log("[MysqlDump] Servidor MySQL pronto (tentativa " + tentativa + ").");
                return true;
            } catch (Exception ignored) {
                dormir(READY_SLEEP_MS);
            }
        }
        return false;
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

    /**
     * O restore perdeu o servidor no meio do caminho?
     *
     * <p>O cliente {@code mysql --force} segue adiante e sai com 0 mesmo depois de a conexao
     * morrer, entao o codigo de saida nao serve de prova. O recado do erro 2006, sim.
     */
    static boolean perdeuOServidor(String saida) {
        if (saida == null) return false;
        String s = saida.toLowerCase();
        return s.contains("server has gone away") || s.contains("lost connection to mysql server");
    }

    /**
     * Quantas linhas da saida do cliente sao erro de SINTAXE (ERROR 1064).
     *
     * <p>Conta so' o 1064 de proposito. Os outros erros que o {@code --force} engole sao
     * residuais e esperados em dump de cliente (1215 ordem de FK, 1406/1366 truncamento,
     * 1146 em cascata). O 1064 nunca e' residual: o servidor nao entendeu o comando.
     */
    static int contarErrosDeSintaxe(String saida) {
        if (saida == null) return 0;
        int n = 0;
        for (String linha : saida.split("\\R")) {
            if (linha.contains("ERROR 1064")) n++;
        }
        return n;
    }

    /**
     * Imagem do container, decidida pelo cabecalho do dump.
     *
     * <p>Dump de MariaDB so' restaura em MariaDB. Na duvida (arquivo ausente, ilegivel, ou
     * sem a marca) fica no {@link #IMAGEM}, que e' o que os demais sistemas ja usam.
     */
    static String escolherImagem(File sqlFile, LogCallback log) {
        if (sqlFile == null || !sqlFile.isFile()) return IMAGEM;
        byte[] buf = new byte[BYTES_CABECALHO];
        int lidos;
        try (java.io.InputStream in = new java.io.FileInputStream(sqlFile)) {
            lidos = in.read(buf);
        } catch (java.io.IOException e) {
            LOG.warning("[GerenciadorMysqlDump] escolherImagem: " + e.getMessage());
            return IMAGEM;
        }
        if (lidos <= 0) return IMAGEM;
        String cabecalho = new String(buf, 0, lidos, java.nio.charset.StandardCharsets.ISO_8859_1)
                .toLowerCase();
        if (cabecalho.contains("mariadb")) {
            if (log != null) {
                log.log("[MysqlDump] Dump e' MariaDB (visto no cabecalho) — usando "
                    + IMAGEM_MARIADB + " em vez de " + IMAGEM + ".");
            }
            return IMAGEM_MARIADB;
        }
        return IMAGEM;
    }

    private static String abbrev(String s) {
        if (s == null) return "";
        return s.length() > 1500 ? s.substring(0, 1000) + "\n...\n" + s.substring(s.length() - 400) : s.trim();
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
     * Se {@code stdinFile} != null, redireciona o arquivo para o stdin do processo
     * (usado para restaurar o dump .sql via {@code mysql} no container).
     * Nunca lança: falhas viram {@code DockerResult} com exit -1.
     */
    private static DockerResult exec(LogCallback log, boolean streamToLog, long timeoutSec,
                                     File stdinFile, String... args) {
        try {
            ProcessBuilder pb = new ProcessBuilder(args);
            pb.redirectErrorStream(true);
            if (stdinFile != null) pb.redirectInput(stdinFile);
            Process p = pb.start();
            final StringBuilder sb = new StringBuilder();
            // A saída é drenada em OUTRA thread de propósito. Lendo aqui, o readLine() fica
            // preso até o processo morrer — e então o waitFor abaixo NUNCA é alcançado,
            // deixando o timeout declarado inalcançável.
            //
            // Foi assim que um `docker version` pendurado (Docker Desktop meio morto, com o
            // `docker ps` ainda respondendo) travou a extração em 24/11/2026: o POST de
            // /api/extrair/executar não respondia nunca, a Cloudflare cortava em 524 e o
            // portal mostrava só "Failed to fetch", sem dizer que o problema era o Docker.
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
            dreno.join(5000);          // deixa terminar de ler o que já saiu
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
