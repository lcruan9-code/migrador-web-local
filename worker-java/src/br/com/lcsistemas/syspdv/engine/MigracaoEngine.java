package br.com.lcsistemas.syspdv.engine;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.adaptador.ExecutorMigracao;
import br.com.lcsistemas.syspdv.adaptador.FabricaMigracao;
import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.firebird.FirebirdDonoBanco;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird;
import br.com.lcsistemas.syspdv.postgres.GerenciadorPostgres;
import br.com.lcsistemas.syspdv.mssql.GerenciadorSqlServer;
import br.com.lcsistemas.syspdv.digisat.GerenciadorDigisat;
import br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;
import br.com.lcsistemas.syspdv.sql.SqlFileWriter;
import br.com.lcsistemas.syspdv.versao.DetectorFirebird;
import br.com.lcsistemas.syspdv.versao.VersaoFirebird;

import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import java.util.List;

import java.util.logging.Logger;

/**
 * Orquestra toda a migração Firebird → MySQL / H2.
 * Roda em uma thread própria para não bloquear o worker HTTP.
 */
public class MigracaoEngine {

    private static final Logger LOG = Logger.getLogger(MigracaoEngine.class.getName());

    /**
     * Chave de contexto: as contas deste job vieram de PLANILHA anexada, não do banco.
     *
     * <p>Quem olha é o adapter do sistema, para trocar o próprio step de receber/pagar pelo do
     * Excel. Fica aqui, e não no adapter, porque a decisão é da engine (foi ela que leu o
     * arquivo) e porque o segundo sistema a precisar disto só vai ler a mesma constante.
     */
    public static final String CONTAS_DE_PLANILHA = "contasDePlanilha";

    /** Este job trouxe contas por planilha anexada? */
    public static boolean contasDePlanilha(MigracaoContext ctx) {
        return Boolean.TRUE.equals(ctx.get(CONTAS_DE_PLANILHA));
    }

    // ── Interface de callbacks para a UI ──────────────────────────────────────

    public interface ProgressListener {
        void onLog(String msg);
        void onStepInicio(String nome, int atual, int total);
        void onStepConcluido(String nome, int inseridos, int ignorados, int erros, boolean ok);
        void onConcluido(boolean ok, String mensagemFinal);
    }

    // ── Estado ────────────────────────────────────────────────────────────────

    private final MigracaoConfig  config;
    private ProgressListener      listener;
    private volatile boolean      cancelado = false;
    private Thread workerThread;
    /** Instância Docker PostgreSQL (só quando tipoOrigem=postgres); null caso contrário. */
    private GerenciadorPostgres   gerenciadorPg = null;
    /** Instância Docker SQL Server (só quando tipoOrigem=sqlserver); null caso contrário. */
    private GerenciadorSqlServer  gerenciadorMs = null;
    /** Instância Docker MySQL DIGISAT (só quando tipoOrigem=mysql); null caso contrário. */
    private GerenciadorDigisat    gerenciadorDigisat = null;
    /** Instância Docker MySQL para dump .sql (só quando tipoOrigem=mysqldump); null caso contrário. */
    private GerenciadorMysqlDump  gerenciadorMysqlDump = null;

    public MigracaoEngine(MigracaoConfig config) {
        this.config = config;
    }

    public void setListener(ProgressListener l) { this.listener = l; }

    // ── API pública ───────────────────────────────────────────────────────────

    /** Inicia a migração em thread de background. */
    public void executar() {
        cancelado = false;
        workerThread = new Thread(() -> {
            // Enquanto a migracao roda, os avisos dos steps sobem para o log do
            // job. Sem isto o portal recebe "err=42" e nenhuma causa.
            CaptorDeCausas captor = CaptorDeCausas.instalar(this::log);
            try {
                migrar();
            } catch (Throwable t) {
                LOG.warning("Falha inesperada na thread da migração: " + t.getMessage());
            } finally {
                captor.remover();
            }
        }, "migracao-engine");
        workerThread.setDaemon(true);
        workerThread.start();
    }

    /** Sinaliza cancelamento (o engine verifica entre steps). */
    public void cancelar() {
        cancelado = true;
        if (workerThread != null) workerThread.interrupt();
    }

    // =========================================================================
    //  Fluxo principal de migração
    // =========================================================================

    private void migrar() {
        log("=================================================");
        log("  LC Sistemas — Migration Engine v2.1-local");
        log("  CNPJ Empresa: " + config.getEmpresaCnpj());
        log("=================================================");

        Connection origemConn  = null;
        Connection destinoConn = null;

        // Excel: registros normalizados lidos do JSON (não há conexão de origem).
        br.com.lcsistemas.syspdv.excel.LeitorPlanilha.Planilha excelPl = null;
        br.com.lcsistemas.syspdv.nex.BancoNex nexBanco = null;
        br.com.lcsistemas.syspdv.dbf.BancoDbf dbfBanco = null;
        br.com.lcsistemas.syspdv.mdf2000.BancoMdf mdfBanco = null;
        br.com.lcsistemas.syspdv.paradox.BancoParadox paradoxBanco = null;

        SqlFileWriter  sqlWriter = null;
        String         h2DbDir  = null;  // para limpeza no finally

        // Callback de log reutilizado pelo GerenciadorFirebird e ExecutorMigracao
        final GerenciadorFirebird.LogCallback logCallback = new GerenciadorFirebird.LogCallback() {
            @Override
            public void log(String msg) {
                MigracaoEngine.this.log(msg);
            }
        };

        try {
            // ── 1. Destino ────────────────────────────────────────────────────
            if (config.isModoSqlOutput()) {
                // ── Modo SQL Output: usa H2 Embutido em modo MySQL ────────────
                log("[1/5] Modo SQL Output: Inicializando H2 Embutido (MySQL Mode)...");
                log("      Arquivo de saída final: " + config.getSqlOutputPath());

                // H2 FILE-BACKED: dados em /tmp para não inflar o heap Java.
                String h2DbId = java.util.UUID.randomUUID().toString().replace("-", "");
                h2DbDir = "/tmp/h2-" + h2DbId;
                new java.io.File(h2DbDir).mkdirs();
                String h2Url = "jdbc:h2:file:" + h2DbDir + "/db"
                    + ";MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE"
                    + ";CACHE_SIZE=16384;DB_CLOSE_ON_EXIT=FALSE";
                log("[H2] Banco FILE-BACKED: " + h2DbDir + "/db");
                try {
                    Class.forName("org.h2.Driver");
                    destinoConn = DriverManager.getConnection(h2Url, "sa", "");
                    // Bootstrap em transação única: 511 DDL → 1 commit no disco (era 511)
                    destinoConn.setAutoCommit(false);
                    destinoConn.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
                    destinoConn.createStatement().execute("SET SCHEMA lc_sistemas");
                } catch (Exception e) {
                    throw new MigracaoException("Engine", "Erro ao iniciar H2: " + e.getMessage(), e);
                }

                // Bootstrap: Executa o SCRIPT inicial (banco_novo.sql)
                try {
                    log("      Executando bootstrap do schema (banco_novo.sql)...");
                    try { destinoConn.createStatement().execute("SET REFERENTIAL_INTEGRITY FALSE"); }
                    catch (Exception eignored) { }
                    SqlFileRunner.LogCallback bootstrapLog = new SqlFileRunner.LogCallback() {
                        @Override public void log(String msg) { MigracaoEngine.this.log(msg); }
                    };
                    SqlFileRunner.runFromResource(destinoConn, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", bootstrapLog);
                    try { destinoConn.createStatement().execute("SET REFERENTIAL_INTEGRITY TRUE"); }
                    catch (Exception eignored) { }
                    // Commita todo o bootstrap de uma vez (reduz de 511 syncs → 1)
                    destinoConn.commit();
                    // Diagnóstico: distribuição de tabelas por schema
                    java.sql.ResultSet rsDiag = destinoConn.createStatement().executeQuery(
                        "SELECT TABLE_SCHEMA, COUNT(*) FROM INFORMATION_SCHEMA.TABLES " +
                        "WHERE TABLE_TYPE='BASE TABLE' GROUP BY TABLE_SCHEMA ORDER BY TABLE_SCHEMA");
                    int totalCriadas = 0;
                    while (rsDiag.next()) {
                        String sch = rsDiag.getString(1);
                        int cnt = rsDiag.getInt(2);
                        if (!"INFORMATION_SCHEMA".equalsIgnoreCase(sch)) {
                            totalCriadas += cnt;
                            log("      [H2] schema=" + sch + " -> " + cnt + " tabelas");
                        }
                    }
                    rsDiag.close();
                    String[] chave = {"empresa","unidade","produto","cliente","fornecedor","ncm","cst","cest"};
                    for (String t : chave) {
                        try { destinoConn.createStatement().executeQuery("SELECT 1 FROM lc_sistemas." + t + " LIMIT 1").close();
                        } catch (Exception ex) { log("      [H2] FALTANDO: lc_sistemas." + t); }
                    }
                    log("      Bootstrap concluido. Total tabelas: " + totalCriadas);
                    // autoCommit já é false — pronto para os steps de migração
                } catch (Exception e) {
                    throw new MigracaoException("Engine", "Erro no bootstrap do H2: " + e.getMessage(), e);
                }

                sqlWriter = new SqlFileWriter(Paths.get(config.getSqlOutputPath()));
                sqlWriter.setAssinatura(config.getAssinatura());
            } else {
                log("[1/5] Conectando ao banco de destino (MySQL)...");
                destinoConn = conectarMySQL();
                destinoConn.setAutoCommit(false);
                log("      Destino OK: " + config.buildUrlMySQL());
            }

            if (cancelado) { concluido(false, "Cancelado."); return; }

            // ── 2-3. Firebird (ignorado no modo SYSPDV — origem é MySQL) ────────
            if (config.isModoSyspdv()) {
                log("[2/5] Modo SYSPDV: Firebird ignorado (origem é o próprio MySQL).");
                log("[3/5] Modo SYSPDV: usando conexão MySQL como origem.");
            } else if (config.isOrigemExcel()) {
                // ── Origem EXCEL: registros normalizados (JSON) — sem banco de origem ──
                log("[2/5] Origem Excel — lendo planilha normalizada (JSON)...");
                excelPl = br.com.lcsistemas.syspdv.excel.LeitorPlanilha.ler(config.getFbArquivo());
                log("[3/5] Planilha lida: produtos=" + excelPl.produtos.size()
                    + " clientes=" + excelPl.clientes.size()
                    + " fornecedores=" + excelPl.fornecedores.size()
                    + " receber=" + excelPl.receber.size()
                    + " pagar=" + excelPl.pagar.size()
                    + ". Sem conexão de banco de origem.");
                // origemConn permanece null — os steps Excel leem os registros do contexto.
            } else if (config.isOrigemBling()) {
                // BLING: o Descompactador devolveu o MAIOR arquivo do ZIP (o produtos.xls) —
                // a PASTA dele e' que vale, igual ao NexusDB logo abaixo.
                log("[2/5] Origem BLING — lendo o export do site (produtos.xls + .csv)...");
                excelPl = br.com.lcsistemas.syspdv.bling.LeitorBling.ler(config.getFbArquivo());
                log("[3/5] Export lido: produtos=" + excelPl.produtos.size()
                    + " clientes=" + excelPl.clientes.size()
                    + " fornecedores=" + excelPl.fornecedores.size()
                    + " receber=" + excelPl.receber.size()
                    + " pagar=" + excelPl.pagar.size()
                    + ". Sem conexão de banco de origem.");
                // origemConn permanece null — os steps Excel leem os registros do contexto.
            } else if (config.isOrigemNexusdb()) {
                // ── Origem NexusDB (NEX): a pasta com os .nx1 e' o banco ───────
                // Nao ha' servidor nem driver; o worker le' os arquivos direto. O caminho que
                // chega aqui e' um dos .nx1 extraidos do compactado — a pasta e' o que vale.
                log("[2/5] Origem NexusDB (NEX) — a pasta dos .nx1 e' o proprio banco.");
                nexBanco = br.com.lcsistemas.syspdv.nex.BancoNex.abrir(config.getFbArquivo());
                log("[3/5] Pasta aberta: " + nexBanco.tabelas().size() + " tabela(s) .nx1. "
                    + "Sem conexao de banco de origem.");
            } else if (config.isOrigemDbf()) {
                // ── Origem DBF (FoxPro/dBase): a pasta com os .DBF e' o banco ──
                // Mesma ideia do NexusDB: sem servidor e sem driver, o worker le' os arquivos.
                log("[2/5] Origem DBF (FoxPro/dBase) — a pasta dos .DBF e' o proprio banco.");
                dbfBanco = br.com.lcsistemas.syspdv.dbf.BancoDbf.abrir(config.getFbArquivo());
                log("[3/5] Pasta aberta: " + dbfBanco.tabelas().size() + " tabela(s) .DBF. "
                    + "Sem conexao de banco de origem.");
            } else if (config.isOrigemMdf2000()) {
                // ── Origem .MDF de SQL Server 2000: o arquivo e' o proprio banco ──
                // Nenhum container anexa um banco 539 (o piso do 2017+ e' 655), entao o worker
                // le' o arquivo, igual ao DBF e ao Paradox. Ver BancoMdf.
                log("[2/5] Origem MDF SQL Server 2000 — o arquivo e' o proprio banco.");
                mdfBanco = br.com.lcsistemas.syspdv.mdf2000.BancoMdf.abrir(config.getFbArquivo());
                log("[3/5] MDF aberto: " + mdfBanco.tabelas().size() + " tabela(s). "
                    + "Sem conexao de banco de origem.");
            } else if (config.isOrigemParadox()) {
                // ── Origem Paradox (Borland/BDE): a pasta dos .DB e' o banco ───
                // Mesma ideia do DBF: sem servidor e sem driver, o worker le' os arquivos.
                // O memo de cada tabela fica num .MB de mesmo nome, ao lado.
                log("[2/5] Origem Paradox (Borland/BDE) — a pasta dos .DB e' o proprio banco.");
                paradoxBanco = br.com.lcsistemas.syspdv.paradox.BancoParadox
                        .abrir(config.getFbArquivo());
                log("[3/5] Pasta aberta: " + paradoxBanco.tabelas().size() + " tabela(s) .DB. "
                    + "Sem conexao de banco de origem.");
            } else if (config.isOrigemSqlite()) {
                // ── Origem SQLite: o proprio arquivo enviado e' o banco ────────
                // Nao ha servidor, container nem restore — o driver abre o .db no disco.
                log("[2/5] Origem SQLite — arquivo e' o proprio banco (sem servidor).");
                log("[3/5] Abrindo o banco de origem (SQLite)...");
                origemConn = br.com.lcsistemas.syspdv.sqlite.ConexaoSqlite
                    .conectar(config.getFbArquivo(), m -> logCallback.log(m));
                origemConn.setAutoCommit(true);
            } else if (config.isOrigemPostgres()) {
                // ── Origem PostgreSQL (container Docker efêmero) ──────────────
                log("[2/5] Origem PostgreSQL — preparando instância Docker...");
                gerenciadorPg = new GerenciadorPostgres(null);
                // Sistema que declara a lista de tabelas no RegistroSistemas restaura so' elas
                // (o ALTERDATA tem 546 no schema do varejo e usa 13). Quem nao declara, nada muda.
                java.util.List<String> tabelasPg =
                    br.com.lcsistemas.syspdv.config.RegistroSistemas.origem(config.getSistema()).tabelas;
                if (!tabelasPg.isEmpty()) {
                    log("      Restore limitado a " + tabelasPg.size() + " tabela(s) do schema '"
                        + config.getPgSchema() + "' (as que a migração lê).");
                    gerenciadorPg.setSomenteTabelas(tabelasPg);
                }
                java.io.File pgBackup = new java.io.File(config.getPgBackupPath());
                boolean pgOk = gerenciadorPg.prepararInstancia(config, pgBackup, logCallback);
                if (!pgOk) {
                    throw new MigracaoException("Postgres",
                        "Não foi possível preparar a instância PostgreSQL via Docker.");
                }
                // Estoque das FILIAIS: cada loja e' um banco separado. Restaura cada backup
                // extra no MESMO container, com um banco por loja, para o step poder ler todos
                // ao mesmo tempo. Falha aqui nao derruba a migracao da matriz.
                if (config.isMigrarEstoqueFiliais() && config.temMultiplasEmpresas()) {
                    java.util.List<String> bancos = new java.util.ArrayList<String>();
                    for (String extra : config.getArquivosExtras()) {
                        String nome = "filial_" + (bancos.size() + 2);
                        String ok = gerenciadorPg.restaurarBancoAdicional(
                            config, new java.io.File(extra), nome, logCallback);
                        bancos.add(ok);   // null marca a filial que nao veio; o step avisa
                    }
                    config.setBancosFiliais(bancos);
                }

                log("[3/5] Conectando ao banco de origem (PostgreSQL)...");
                origemConn = conectarPostgres();
                origemConn.setAutoCommit(true);
                log("      Origem OK: " + config.buildUrlPostgres());
            } else if (config.isOrigemSqlServer()) {
                // ── Origem SQL Server (container Docker efêmero) ──────────────
                log("[2/5] Origem SQL Server — preparando instância Docker...");
                gerenciadorMs = new GerenciadorSqlServer(null);
                boolean msOk = gerenciadorMs.prepararInstancia(config, logCallback);
                if (!msOk) {
                    throw new MigracaoException("SqlServer",
                        "Não foi possível preparar a instância SQL Server via Docker.");
                }
                restaurarCompanheirosSqlServer(config, logCallback);
                log("[3/5] Conectando ao banco de origem (SQL Server)...");
                origemConn = conectarSqlServer();
                origemConn.setAutoCommit(true);
                log("      Origem OK: " + config.buildUrlSqlServer());
            } else if (config.isOrigemMysql()) {
                // ── Origem MySQL/DIGISAT (container Docker efêmero) ───────────
                log("[2/5] Origem MySQL (DIGISAT) — preparando instância Docker...");
                gerenciadorDigisat = new GerenciadorDigisat(null);
                java.io.File zip = new java.io.File(config.getMysqlBackupPath());
                boolean myOk = gerenciadorDigisat.prepararInstancia(config, zip, m -> logCallback.log(m));
                if (!myOk) {
                    throw new MigracaoException("Digisat",
                        "Não foi possível preparar a instância MySQL (DIGISAT) via Docker.");
                }
                log("[3/5] Conectando ao banco de origem (MySQL/DIGISAT)...");
                origemConn = conectarMysqlOrigem();
                origemConn.setAutoCommit(true);
                log("      Origem OK: " + config.buildUrlMysqlOrigem());
            } else if (config.isOrigemAccess()) {
                // ── Origem Access (.mdb/.accdb): carregada num H2 em memoria ───
                // O Access nao tem driver JDBC aqui. Em vez de um jeito novo de ler origem, o
                // GerenciadorAccess copia as tabelas para um H2 em modo MySQL e devolve a
                // conexao — dali em diante o step escreve SQL como faria contra um dump.
                log("[2/5] Origem Access — carregando o .mdb num banco de trabalho...");
                java.io.File mdb = new java.io.File(config.getFbArquivo());
                origemConn = br.com.lcsistemas.syspdv.access.GerenciadorAccess
                        .abrirComoH2(mdb, config.getMysqlOrigemDatabase(),
                                     br.com.lcsistemas.syspdv.access.GerenciadorAccess
                                         .tabelasDoSistema(config.getMysqlOrigemDatabase()));
                origemConn.setAutoCommit(true);
                log("[3/5] Access carregado: " + mdb.getName() + " -> schema "
                    + config.getMysqlOrigemDatabase());
            } else if (config.isOrigemMysqlDump()) {
                // ── Origem MySQL via dump .sql (container Docker efêmero) ──────
                log("[2/5] Origem MySQL (dump) — preparando instância Docker...");
                gerenciadorMysqlDump = new GerenciadorMysqlDump(null);
                java.io.File sqlFile = new java.io.File(config.getMysqlBackupPath());
                boolean mdOk = gerenciadorMysqlDump.prepararInstancia(config, sqlFile, m -> logCallback.log(m));
                if (!mdOk) {
                    throw new MigracaoException("MysqlDump",
                        "Não foi possível preparar a instância MySQL (dump .sql) via Docker.");
                }
                log("[3/5] Conectando ao banco de origem (MySQL dump)...");
                origemConn = conectarMysqlOrigem();
                origemConn.setAutoCommit(true);
                log("      Origem OK: " + config.buildUrlMysqlOrigem());
            } else if ("gfil".equalsIgnoreCase(config.getSistema())) {
                // GFIL: banco travado pelo fornecedor (role SYSDBA + trigger anti-tamper GET_DADOS_DIV).
                // Acesso NATIVO e não-destrutivo via Firebird EMBEDDED como o DONO (GFILMASTER) — sem
                // servidor, sem GUI/ferramenta externa, sem senha do fornecedor; roda igual no Linux.
                log("[2/5] GFIL: acesso direto via Firebird embedded (sem servidor).");
                log("[3/5] Conectando ao banco GFIL (embedded, como dono)...");
                origemConn = new br.com.lcsistemas.syspdv.gfil.GfilConexao()
                    .conectarEmbedded(config, m -> logCallback.log(m));
                origemConn.setAutoCommit(true);
            } else {
                log("[2/5] Verificando serviço Firebird em "
                    + config.getFbHost() + ":" + config.getFbPorta() + "...");
                boolean fbOk = GerenciadorFirebird.garantirConectividade(config, logCallback);
                if (!fbOk) {
                    log("[2/5] ⚠ Firebird não pôde ser iniciado automaticamente — tentando conexão direta...");
                }

                // syspdv usa ODS 11.2 (FB 2.5) — no Linux/Docker converte via gbak
                if ("syspdv".equalsIgnoreCase(config.getSistema())) {
                    boolean isWindows = System.getProperty("os.name", "")
                                              .toLowerCase().contains("windows");
                    if (isWindows) {
                        log("[2.5/5] syspdv Windows: FB 2.5 local ativo — conexão direta, sem conversão ODS.");
                    } else {
                        log("[2.5/5] syspdv detectado: convertendo banco ODS 11.2 → 12.2 via gbak...");
                        realizarGbakConversao(logCallback);
                    }
                }

                log("[3/5] Conectando ao banco de origem (Firebird)...");
                origemConn = conectarOrigemComAutoRetry(logCallback);
                origemConn.setAutoCommit(true);
                log("      Origem OK: " + config.buildUrlFirebird());
            }

            if (cancelado) { concluido(false, "Cancelado."); return; }

            // ── 4. Montar contexto ────────────────────────────────────────────
            log("[4/5] Montando contexto...");
            MigracaoContext ctx = new MigracaoContext(config);
            ctx.setOrigemConn(config.isModoSyspdv() ? destinoConn : origemConn);
            ctx.setDestinoConn(destinoConn);

            // NEX: os steps leem as tabelas .nx1 por aqui.
            if (config.isOrigemNexusdb() && nexBanco != null) ctx.put("bancoNex", nexBanco);

            // SIAC: os steps leem as tabelas .DBF por aqui.
            if (config.isOrigemDbf() && dbfBanco != null) ctx.put("bancoDbf", dbfBanco);

            // SQL Server 2000: os steps leem as tabelas do .MDF por aqui.
            if (config.isOrigemMdf2000() && mdfBanco != null) ctx.put("bancoMdf", mdfBanco);

            // SIC: os steps leem as tabelas .DB do Paradox por aqui.
            if (config.isOrigemParadox() && paradoxBanco != null) {
                ctx.put("bancoParadox", paradoxBanco);
            }

            // Excel: disponibiliza os registros de produto e/ou cliente aos steps.
            // O BLING entra aqui tambem: a origem e' outra (ZIP do site, lido pelo
            // LeitorBling), mas o que sai e' a MESMA Planilha e sao os mesmos steps.
            if ((config.isOrigemExcel() || config.isOrigemBling()) && excelPl != null) {
                ctx.put("excelRegistros", excelPl.produtos);
                ctx.put("excelRegistrosCliente", excelPl.clientes);
                ctx.put("excelRegistrosFornecedor", excelPl.fornecedores);
                ctx.put("excelRegistrosReceber", excelPl.receber);
                ctx.put("excelRegistrosPagar", excelPl.pagar);
            }

            // Contas por planilha ANEXADA a um job de banco. O cadastro vem do backup e o
            // financeiro da planilha — caso do HIPER, cujo backup traz as tabelas de documento
            // vazias porque os títulos ficam na nuvem do fabricante. Mesmas chaves de contexto
            // do fluxo de planilha pura, para os mesmos steps consumirem.
            if (config.temContasDePlanilha()) {
                log("[4/5] Lendo a planilha de contas anexada ao job...");
                br.com.lcsistemas.syspdv.excel.LeitorPlanilha.Planilha contas =
                    br.com.lcsistemas.syspdv.excel.LeitorPlanilha.ler(config.getContasPlanilhaPath());
                ctx.put("excelRegistrosReceber", contas.receber);
                ctx.put("excelRegistrosPagar", contas.pagar);
                ctx.put(CONTAS_DE_PLANILHA, Boolean.TRUE);
                log("      Contas da planilha: receber=" + contas.receber.size()
                    + " pagar=" + contas.pagar.size());
            }

            // ── Atualizar CNPJ da empresa no destino ──────────────────────────
            String cnpj = config.getEmpresaCnpj();
            log("[PRÉ] Atualizando CNPJ da empresa (id=" + config.getEmpresaId() + "): " + cnpj);
            try {
                PreparedStatement psEmpresa = destinoConn.prepareStatement(
                    "UPDATE lc_sistemas.empresa SET cnpj = ? WHERE id = ?");
                psEmpresa.setString(1, cnpj);
                psEmpresa.setInt(2, config.getEmpresaId());
                int rows = psEmpresa.executeUpdate();
                psEmpresa.close();
                destinoConn.commit();
                log("[PRÉ] empresa.cnpj atualizado — " + rows + " linha(s).");
            } catch (SQLException eCnpj) {
                log("[PRÉ] AVISO: não foi possível atualizar empresa.cnpj: " + eCnpj.getMessage());
            }

            if (cancelado) { concluido(false, "Cancelado."); return; }

            // ── Detectar versão do Firebird em execução ───────────────────────
            VersaoFirebird versao;
            if (origemConn != null && !config.isOrigemPostgres() && !config.isOrigemSqlServer()
                    && !config.isOrigemMysql() && !config.isOrigemMysqlDump()
                    && !config.isOrigemAccess()) {
                log("[PRÉ] Detectando versão do Firebird...");
                versao = DetectorFirebird.detectar(origemConn);
                log("      Versão detectada: " + versao);
            } else {
                versao = VersaoFirebird.DESCONHECIDA;
                String origemLbl = config.isOrigemPostgres() ? "PostgreSQL"
                    : config.isOrigemSqlServer() ? "SQL Server"
                    : config.isOrigemMysql() ? "MySQL (DIGISAT)"
                    : config.isOrigemMysqlDump() ? "MySQL (dump)"
                    : config.isOrigemAccess() ? "Access (.mdb)"
                    : config.isOrigemExcel() ? "Excel (planilha)" : "SQL Output";
                log("[PRÉ] Origem " + origemLbl + " — versão Firebird: DESCONHECIDA (roteada pelo sistema)");
            }

            if (cancelado) { concluido(false, "Cancelado."); return; }

            // ── 5. Executar migração adaptada ─────────────────────────────────
            log("[5/5] Iniciando migração adaptada para " + versao + "...");

            final AdaptadorMigracao.CancelCheck cancelCheck = new AdaptadorMigracao.CancelCheck() {
                @Override
                public boolean isCancelado() {
                    return cancelado;
                }
            };

            List<AdaptadorMigracao> migradores =
                FabricaMigracao.getMigradores(versao, ctx, listener, cancelCheck);

            ExecutorMigracao.LogCallback execLogCallback = new ExecutorMigracao.LogCallback() {
                @Override
                public void log(String msg) {
                    MigracaoEngine.this.log(msg);
                }
            };

            Connection execOrigem = config.isModoSyspdv() ? destinoConn : origemConn;
            ExecutorMigracao.executar(execOrigem, migradores, execLogCallback);

            conferirEntidadePerdida(ctx);

            // ── Escrever dump SQL se modo SQL Output ──────────────────────────
            if (config.isModoSqlOutput() && sqlWriter != null && destinoConn != null) {
                log("[SQL] Gerando arquivo dump final no padrão MySQL 5.5.38...");
                java.util.Set<String> sqlTables = br.com.lcsistemas.syspdv.sql.LcSchema
                    .toSqlNames(config.getTabelasSelecionadas());
                if (!sqlTables.isEmpty())
                    log("[SQL] Tabelas no dump: " + sqlTables);
                sqlWriter.writeFromConnection(destinoConn, sqlTables);
                log("[SQL] Dump gerado com sucesso em: " + config.getSqlOutputPath());

                // ── Injetar UPDATE CNPJ no final do arquivo ───────────────────
                String cnpjDestino = config.getCnpjDestino();
                if (cnpjDestino != null && !cnpjDestino.isEmpty()) {
                    try {
                        java.nio.file.Path sqlPath = Paths.get(config.getSqlOutputPath());
                        String updateSql = "\n-- CNPJ da empresa destino\n"
                            + "UPDATE `empresa` SET `cnpj` = '"
                            + cnpjDestino.replace("'", "''") + "' WHERE `id` = 1;\n";
                        java.nio.file.Files.write(sqlPath,
                            updateSql.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                            java.nio.file.StandardOpenOption.APPEND);
                        log("[SQL] UPDATE empresa.cnpj='" + cnpjDestino + "' adicionado ao final do arquivo.");
                    } catch (Exception eCnpj) {
                        log("[SQL] AVISO: não foi possível adicionar UPDATE CNPJ: " + eCnpj.getMessage());
                    }
                }

                // ── LC WEB 3.2.1: vários XMLs → _lcweb.zip → rar (additive, nunca derruba a migração) ─
                if (config.isGerarLcWeb()) {
                    java.nio.file.Path pastaTmp = null;
                    try {
                        java.nio.file.Path xml = java.nio.file.Paths.get(config.getXmlOutputPath());
                        // Base do nome igual ao ERP (<fantasia>_<datahora>); aqui a fantasia da
                        // Empresa de migração é fixa ("MIGRACAO").
                        String base = "MIGRACAO_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss")
                            .format(new java.util.Date());
                        pastaTmp = xml.resolveSibling("temp_" + base);
                        java.util.List<java.nio.file.Path> arquivos =
                            new br.com.lcsistemas.syspdv.sql.XmlFileWriter(xml, config)
                                .escreverPacoteWeb(pastaTmp, destinoConn);
                        java.nio.file.Path zip = xml.resolveSibling(base + "_lcweb.zip");
                        br.com.lcsistemas.syspdv.sql.ArquivoEmpacotador.ziparPasta(pastaTmp, zip);
                        log("[LC WEB] " + arquivos.size() + " XML(s) gerados em " + zip.getFileName());
                        java.nio.file.Path sql = java.nio.file.Paths.get(config.getSqlOutputPath());
                        java.nio.file.Path rar = java.nio.file.Paths.get(config.getRarOutputPath());
                        java.nio.file.Path entregue = br.com.lcsistemas.syspdv.sql.ArquivoEmpacotador.empacotarRar(sql, zip, rar);
                        config.setRarOutputPath(entregue.toString()); // pode virar .zip no fallback
                        log("[LC WEB] Pacote gerado: " + entregue.getFileName());
                    } catch (Exception eLcWeb) {
                        log("[LC WEB] AVISO: falha ao gerar XML/pacote LC WEB (o .sql padrão está OK): " + eLcWeb.getMessage());
                    } finally {
                        // limpa a pasta temporária dos XMLs (o zip já os contém)
                        if (pastaTmp != null) {
                            try (java.nio.file.DirectoryStream<java.nio.file.Path> itens =
                                     java.nio.file.Files.newDirectoryStream(pastaTmp)) {
                                for (java.nio.file.Path p : itens) java.nio.file.Files.deleteIfExists(p);
                            } catch (Exception ignored) { }
                            try { java.nio.file.Files.deleteIfExists(pastaTmp); } catch (Exception ignored) { }
                        }
                    }
                }
            }

            // ── Resumo final ──────────────────────────────────────────────────
            // O total de erros vai no veredito, e não só ao lado de cada step: um resumo
            // que termina em "sucesso!" com centenas de linhas perdidas no meio faz o
            // operador entregar sem conferir.
            int errosTotais = 0;
            for (MigracaoContext.StepStats s : ctx.getStats().values()) errosTotais += s.erros;

            log("=================================================");
            log(errosTotais == 0
                ? "  Migração concluída com sucesso!"
                : "  Migração concluída COM " + errosTotais + " ERRO(S) — confira abaixo "
                  + "quais registros ficaram de fora antes de entregar.");
            for (MigracaoContext.StepStats s : ctx.getStats().values()) {
                log(String.format("    %-25s %s",
                    s.nome, s.erros == 0 ? "OK" : "Com erros (" + s.erros + ")"));
            }
            if (config.isModoSqlOutput()) {
                log("  Dump SQL: " + config.getSqlOutputPath());
            }
            log("=================================================");
            concluido(true, errosTotais == 0
                ? "Migração concluída com sucesso! " + ctx.getStats().size() + " steps."
                : "Migração concluída com " + errosTotais + " erro(s) em "
                  + ctx.getStats().size() + " steps — confira o log antes de entregar.");

        } catch (MigracaoException e) {
            log("ERRO NA MIGRAÇÃO: " + e.getMessage());
            logCausas(e);
            concluido(false, "Migração falhou: " + e.getMessage());

        } catch (Exception e) {
            log("ERRO INESPERADO: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            logCausas(e);
            concluido(false, "Erro inesperado: " + e.getMessage());

        } finally {
            fechar(origemConn,  "origem");
            fechar(destinoConn, "destino");
            // Limpa arquivos temporários do H2 file-backed
            if (h2DbDir != null) {
                deletarDiretorio(new java.io.File(h2DbDir));
                log("[H2] Arquivos temporários removidos: " + h2DbDir);
            }
            GerenciadorFirebird.pararSeIniciado(logCallback);
            if (gerenciadorPg != null) gerenciadorPg.encerrar(logCallback);
            if (gerenciadorMs != null) gerenciadorMs.encerrar(logCallback);
            if (gerenciadorDigisat != null) gerenciadorDigisat.encerrar(logCallback);
            if (gerenciadorMysqlDump != null) gerenciadorMysqlDump.encerrar(logCallback);
        }
    }

    // ── Conexões ──────────────────────────────────────────────────────────────

    private Connection conectarMySQL() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try { Class.forName("com.mysql.jdbc.Driver"); } catch (ClassNotFoundException ignored) {}
        }
        return DriverManager.getConnection(config.buildUrlMySQL(),
            config.getMyUsuario(), config.getMySenha());
    }

    private Connection conectarPostgres() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            LOG.warning("Driver PostgreSQL (org.postgresql.Driver) não encontrado no classpath!");
        }
        return DriverManager.getConnection(config.buildUrlPostgres(),
            config.getPgUsuario(), config.getPgSenha());
    }

    /**
     * Restaura os bancos COMPANHEIROS declarados pelo sistema, na instância que acabou de subir.
     *
     * <p>Há ERP partido em vários bancos no mesmo servidor — no SUPORTEWERE o preço do produto
     * está em {@code sg01estoque} e os títulos em {@code sg01financeiro}, e os steps cruzam os
     * três por {@code [banco].dbo.tabela}. O arquivo irmão é procurado <b>na mesma pasta</b> do
     * principal, por um trecho do nome, porque o backup do cliente carrega host e data no nome.
     *
     * <p><b>Falta de companheiro é erro, não aviso.</b> Seguir sem o {@code sg01estoque} daria
     * uma migração com 33 mil produtos valendo zero — e o operador só descobriria depois de
     * entregar. Quem não declara companheiro não passa por aqui.
     */
    private void restaurarCompanheirosSqlServer(MigracaoConfig config,
            GerenciadorFirebird.LogCallback logCallback) throws MigracaoException {
        java.util.Map<String, String> comp =
            br.com.lcsistemas.syspdv.config.RegistroSistemas.bancosCompanheiros(config.getSistema());
        if (comp.isEmpty()) return;

        java.io.File principal = new java.io.File(config.getFbArquivo());
        java.io.File pasta = principal.getParentFile();
        if (pasta == null || !pasta.isDirectory()) {
            throw new MigracaoException("SqlServer",
                "Não consegui achar a pasta do backup para procurar os bancos companheiros: " + pasta);
        }
        java.io.File[] irmaos = pasta.listFiles();
        if (irmaos == null) irmaos = new java.io.File[0];

        log("      Este sistema usa " + comp.size() + " banco(s) além do principal.");
        for (java.util.Map.Entry<String, String> e : comp.entrySet()) {
            String banco  = e.getKey();
            String trecho = e.getValue().toLowerCase();
            java.io.File achado = null;
            for (java.io.File f : irmaos) {
                if (f.isFile() && f.getName().toLowerCase().contains(trecho)) { achado = f; break; }
            }
            if (achado == null) {
                throw new MigracaoException("SqlServer",
                    "O backup do banco '" + banco + "' não veio junto (procurei por um arquivo com '"
                    + e.getValue() + "' no nome, dentro de " + pasta.getName() + "). "
                    + "Sem ele a migração sairia incompleta — reenvie o pacote com esse banco.");
            }
            log("      Restaurando banco companheiro '" + banco + "' (" + achado.getName() + ")...");
            if (!gerenciadorMs.restaurarEm(banco, achado, logCallback)) {
                throw new MigracaoException("SqlServer",
                    "Falhou o restore do banco companheiro '" + banco + "'.");
            }
        }
    }

    /**
     * Reprova a migração quando um step <b>perdeu a entidade inteira</b>.
     *
     * <p>Existia um buraco entre "o step registrou erro" e "a migração falhou": o step
     * registrava os erros, o resumo escrevia "Com erros (1988)" ao lado dele, e no fim o
     * motor declarava <i>"Migração concluída com sucesso!"</i> assim mesmo. O arquivo saía,
     * o portal oferecia o download, e o operador entregava.
     *
     * <p>Aconteceu de verdade em 01/11/2026, no SUPORTEWERE: um tipo trocado em duas
     * colunas de data fez o H2 recusar <b>todos</b> os 3.040 títulos — 1.988 a receber e
     * 1.052 a pagar. A base teria ido ao cliente com o financeiro vazio e o carimbo de
     * aprovada, e só um conferente desconfiado pegaria.
     *
     * <p>A regra é estreita de propósito: reprova só quando um step <b>não inseriu
     * nada</b> E registrou erro — ou seja, a entidade se perdeu por completo. Erro em
     * algumas linhas continua sendo aviso, porque é o que já acontece há muito tempo nos
     * demais sistemas e nem sempre é defeito (dado sujo da origem que não tem conserto).
     * Step que insere zero <b>sem</b> erro também passa, porque é legítimo — é o caso dos
     * steps que só carregam dicionário em memória.
     */
    private void conferirEntidadePerdida(MigracaoContext ctx) throws MigracaoException {
        StringBuilder perdidas = new StringBuilder();
        int total = 0;
        for (MigracaoContext.StepStats s : ctx.getStats().values()) {
            if (s.erros > 0 && s.inseridos == 0) {
                if (perdidas.length() > 0) perdidas.append("; ");
                perdidas.append(s.nome).append(" (").append(s.erros).append(" erros)");
                total += s.erros;
            }
        }
        if (perdidas.length() == 0) return;

        throw new MigracaoException("Conferencia",
            "A migração não gerou arquivo porque um ou mais steps perderam a entidade "
          + "INTEIRA — nenhum registro inserido e só erros: " + perdidas + ". "
          + "São " + total + " registros que ficariam de fora sem aviso. "
          + "Veja a amostra de erros do step acima no log: entregar esta base deixaria o "
          + "cliente sem esses dados.");
    }

    private Connection conectarSqlServer() throws SQLException {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            LOG.warning("Driver SQL Server (com.microsoft.sqlserver.jdbc.SQLServerDriver) não encontrado no classpath!");
        }
        return DriverManager.getConnection(config.buildUrlSqlServer(),
            config.getMsUsuario(), config.getMsSenha());
    }

    private Connection conectarMysqlOrigem() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try { Class.forName("com.mysql.jdbc.Driver"); } catch (ClassNotFoundException ignored) {}
        }
        return DriverManager.getConnection(config.buildUrlMysqlOrigem(),
            config.getMysqlOrigemUsuario(), config.getMysqlOrigemSenha());
    }

    private Connection conectarFirebird() throws SQLException {
        try {
            Class.forName("org.firebirdsql.jdbc.FBDriver");
        } catch (ClassNotFoundException e) {
            LOG.warning("Driver Jaybird não encontrado no classpath!");
        }
        try {
            return DriverManager.getConnection(config.buildUrlFirebird(),
                config.getFbUsuario(), config.getFbSenha());
        } catch (SQLException e) {
            // Banco com ROLE SYSDBA (TEK Sistemas, SYMAC): o login do SYSDBA e' recusado e a
            // porta que sobra e' o dono do banco. Ver FirebirdDonoBanco.
            if (FirebirdDonoBanco.ehColisaoDeRole(e)) return FirebirdDonoBanco.conectar(config, e);
            throw e;
        }
    }

    private Connection conectarOrigemComAutoRetry(
            GerenciadorFirebird.LogCallback logCallback) throws Exception {
        // ── Retry iterativo ──────────────────────────────────────────────────
        // FB 2.5 pode reportar "found 13.0" para um banco que na verdade é 13.1
        // (Jaybird reporta o major ODS, não o minor). Depois de trocar para FB 4.0
        // o erro real "found 13.1, support 13.0" aparece e precisamos trocar de novo
        // para FB 5.0. Esse loop tenta até 4 vezes, marcando versões já testadas
        // para evitar ciclo infinito.
        final int MAX_TENTATIVAS = 4;
        java.util.Set<VersaoFirebird> versoesTentadas = new java.util.HashSet<VersaoFirebird>();
        SQLException ultimoErro = null;

        for (int tentativa = 1; tentativa <= MAX_TENTATIVAS; tentativa++) {
            try {
                Connection conn = conectarFirebird();
                if (tentativa > 1) {
                    logCallback.log("[3/5] Reconexão OK na tentativa " + tentativa + ".");
                }
                return conn;
            } catch (SQLException e) {
                ultimoErro = e;
                String msg = e.getMessage() != null ? e.getMessage() : "";

                // O servidor que acabamos de subir pode não ter login definido: as
                // instalações oficiais do FB4/FB5 vêm com o banco de segurança de fábrica,
                // sem SYSDBA. O banco do cliente está bom — quem não abre é o servidor.
                // Nesse caso vale o engine embedded, que lê o arquivo sem autenticação.
                if (br.com.lcsistemas.syspdv.firebird.ConexaoFirebirdEmbedded.ehLoginNaoDefinido(msg)) {
                    logCallback.log("[Firebird] O servidor não tem login SYSDBA definido "
                        + "(banco de segurança de fábrica). Tentando pelo engine embedded...");
                    GerenciadorFirebird.pararSeIniciado(logCallback);   // embedded e servidor não dividem o arquivo
                    try {
                        return br.com.lcsistemas.syspdv.firebird.ConexaoFirebirdEmbedded
                            .conectar(config, logCallback);
                    } catch (Exception emb) {
                        throw new MigracaoException("Conexão Firebird",
                            "O servidor Firebird não tem login definido e o acesso embedded "
                            + "também falhou: " + emb.getMessage(), emb);
                    }
                }

                // Auto-retry para erro de ODS incompatível — e tambem para o "is not a
                // valid database" (335544323), que e' o que o Firebird 2.5 responde quando o
                // arquivo e' ODS 10 (Firebird 1.x/InterBase). Ali ele NAO diz que o problema
                // e' o ODS, entao sem este caso o TOTAL CONTROL morria sem diagnostico.
                boolean ehOds = msg.contains("335544379") || msg.contains("on-disk structure");
                boolean ehBancoInvalido = msg.contains("335544323")
                                       || msg.contains("is not a valid database");
                if (!ehOds && !ehBancoInvalido) {
                    throw new MigracaoException("Conexão Firebird",
                        traduzirErroFirebird(msg), e);
                }

                VersaoFirebird necessaria = GerenciadorFirebird.detectarVersaoPorODS(msg);
                if (necessaria == VersaoFirebird.DESCONHECIDA) {
                    // A mensagem nao disse — pergunta ao proprio arquivo.
                    necessaria = GerenciadorFirebird.detectarVersaoPorArquivo(
                        new java.io.File(config.getFbArquivo()));
                }
                if (necessaria == VersaoFirebird.DESCONHECIDA) {
                    logCallback.log("[Firebird] ODS não reconhecido na mensagem nem no header: " + msg);
                    throw new MigracaoException("Conexão Firebird",
                        traduzirErroFirebird(msg), e);
                }

                if (versoesTentadas.contains(necessaria)) {
                    logCallback.log("[Firebird] Versão " + necessaria.getDescricao()
                        + " já foi tentada — esgotando alternativas.");
                    throw new MigracaoException("Conexão Firebird",
                        traduzirErroFirebird(msg), e);
                }
                versoesTentadas.add(necessaria);

                logCallback.log("[Firebird] ODS incompatível (tentativa " + tentativa
                    + "/" + MAX_TENTATIVAS + ") — versão necessária: "
                    + necessaria.getDescricao() + ". Trocando...");

                boolean trocou = GerenciadorFirebird.trocarParaVersao(necessaria, config, logCallback);
                if (!trocou) {
                    throw new MigracaoException("Conexão Firebird",
                        "Não foi possível iniciar " + necessaria.getDescricao()
                        + ". Verifique se a instalação existe em FIREBIRD/.", e);
                }
                logCallback.log("[3/5] Reconectando ao Firebird após troca de versão...");
                // Loop volta e tenta conectar novamente
            }
        }

        // Esgotou MAX_TENTATIVAS — propaga último erro
        String msgFinal = ultimoErro != null && ultimoErro.getMessage() != null
            ? ultimoErro.getMessage() : "Esgotadas tentativas de troca de versão";
        throw new MigracaoException("Conexão Firebird",
            traduzirErroFirebird(msgFinal), ultimoErro);
    }

    private String traduzirErroFirebird(String msg) {
        if (msg.contains("335544653") || msg.contains("password database")) {
            return "Falha de autenticação: o servidor Firebird "
                + "não encontrou o banco de senhas (security2.fdb). "
                + "SOLUÇÃO: inicie o servidor Firebird manualmente na sua máquina e tente novamente.";
        }
        if (msg.contains("335544379") || msg.contains("on-disk structure")) {
            VersaoFirebird necessaria = GerenciadorFirebird.detectarVersaoPorODS(msg);
            return "Versão do Firebird incompatível com este banco de dados. "
                + "O banco requer " + necessaria.getDescricao() + ". "
                + "SOLUÇÃO: use a versão correta do Firebird e tente novamente.";
        }
        if (msg.toLowerCase().contains("connection refused")
                || msg.toLowerCase().contains("io error")
                || msg.toLowerCase().contains("could not connect")
                || msg.toLowerCase().contains("connection reset")) {
            return "O servidor Firebird não está respondendo em "
                + config.getFbHost() + ":" + config.getFbPorta() + ". "
                + "Verifique se o Firebird está ativo e acessível.";
        }
        return msg;
    }

    // ── Conversão ODS 11.2 → 12.2 via gbak (para syspdv / Firebird 2.5) ─────────

    private void realizarGbakConversao(GerenciadorFirebird.LogCallback logCallback)
            throws Exception {

        String origPath = config.getFbArquivo();
        if (origPath.contains(":")) {
            origPath = origPath.substring(origPath.lastIndexOf(':') + 1);
        }

        String fbkPath      = origPath + ".bak.fbk";
        String restoredPath = origPath + ".fb30.fdb";

        new java.io.File(fbkPath).delete();
        new java.io.File(restoredPath).delete();

        log("[gbak] 1/2 — backup ODS 11.2 com FB 2.5 embedded");
        log("[gbak]   entrada : " + origPath);
        log("[gbak]   backup  : " + fbkPath);
        {
            ProcessBuilder pb = new ProcessBuilder(
                "/opt/fb25/bin/gbak25",
                "-b",
                origPath, fbkPath
            );
            pb.environment().put("LD_LIBRARY_PATH", "/opt/fb25/lib");
            pb.environment().put("FIREBIRD",         "/opt/fb25");
            pb.environment().put("FIREBIRD_TMP",     "/tmp");
            pb.environment().put("HOME",             "/tmp");
            pb.redirectErrorStream(true);

            Process proc = pb.start();
            String out = new String(proc.getInputStream().readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8);
            int exit = proc.waitFor();

            if (!out.isEmpty()) {
                String trimmed = out.length() > 1500
                    ? out.substring(0, 1000) + "\n...\n" + out.substring(out.length() - 400)
                    : out;
                log("[gbak] " + trimmed.trim());
            }

            if (exit != 0 || !new java.io.File(fbkPath).exists()) {
                throw new Exception(
                    "gbak25 -backup falhou (exit=" + exit + "). "
                    + "Verifique se /opt/fb25/bin/gbak25 existe e o arquivo .fdb é acessível.");
            }
            log("[gbak] ✅ Backup gerado: " + new java.io.File(fbkPath).length() + " bytes");
        }

        log("[gbak] 2/2 — restaurando como ODS 12.2 via FB 3.0");
        log("[gbak]   restaurado: " + restoredPath);
        {
            try {
                String parentDir = new java.io.File(restoredPath).getParent();
                new ProcessBuilder("chmod", "777", parentDir)
                    .start().waitFor();
                log("[gbak] chmod 777 " + parentDir);
            } catch (Exception ex) {
                log("[gbak] AVISO: não foi possível chmod no diretório pai: " + ex.getMessage());
            }

            ProcessBuilder pb = new ProcessBuilder(
                "/usr/bin/gbak",
                "-create",
                "-replace",
                "-user",     "SYSDBA",
                "-password", "masterkey",
                fbkPath,
                "localhost:" + restoredPath
            );
            pb.redirectErrorStream(true);

            Process proc = pb.start();
            String out = new String(proc.getInputStream().readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8);
            int exit = proc.waitFor();

            if (!out.isEmpty()) {
                String trimmed = out.length() > 1500
                    ? out.substring(0, 1000) + "\n...\n" + out.substring(out.length() - 400)
                    : out;
                log("[gbak] " + trimmed.trim());
            }

            if (exit != 0 || !new java.io.File(restoredPath).exists()) {
                throw new Exception("gbak -create falhou (exit=" + exit + ")");
            }
            log("[gbak] ✅ Banco restaurado: " + new java.io.File(restoredPath).length() + " bytes");
        }

        config.setFbArquivo(restoredPath);

        boolean fbkDel = new java.io.File(fbkPath).delete();
        log("[gbak] backup .fbk removido: " + fbkDel);
        log("[gbak] ✅ Conversão concluída — conectando via FB 3.0 (ODS 12.2)");
    }

    // ── Helpers de notificação ────────────────────────────────────────────────

    private void log(String msg) {
        LOG.info(msg);
        if (listener != null) listener.onLog(msg);
    }

    private void concluido(boolean ok, String msg) {
        if (listener != null) listener.onConcluido(ok, msg);
    }

    private void fechar(Connection conn, String nome) {
        if (conn != null) {
            try { conn.close(); }
            catch (Exception e) { LOG.warning("Erro ao fechar " + nome + ": " + e.getMessage()); }
        }
    }

    private void logCausas(Throwable t) {
        Throwable cause = t.getCause();
        int depth = 0;
        while (cause != null && depth < 4) {
            log("  Causado por: " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
            cause = cause.getCause();
            depth++;
        }
    }

    private void deletarDiretorio(java.io.File dir) {
        if (dir == null || !dir.exists()) return;
        java.io.File[] files = dir.listFiles();
        if (files != null) {
            for (java.io.File f : files) {
                if (f.isDirectory()) deletarDiretorio(f);
                else f.delete();
            }
        }
        dir.delete();
    }
}
