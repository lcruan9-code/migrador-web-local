package br.com.lcsistemas.syspdv.config;

/**
 * Configurações centralizadas da migração.
 * Preenchida pela MainFrame antes de executar a migração.
 */
public class MigracaoConfig {

    // ── Dados do Cliente / Empresa ────────────────────────────────────────────
    private String empresaCnpj   = "14.988.683/0001-41";  // default
    private String clienteUf     = "";
    private int    empresaId     = 1;
    private int    cidadeDefaultId  = 0;
    private int    estadoDefaultId  = 0;
    private String regimeTributario = "SIMPLES";

    // ── Banco de Origem (Firebird) ────────────────────────────────────────────
    private String fbHost        = "localhost";
    private String fbPorta       = "3050";
    private String fbArquivo     = "";
    private String fbUsuario     = "SYSDBA";
    private String fbSenha       = "masterkey";

    /**
     * Caminho para a pasta com as instalações manuais do Firebird (pasta "FIREBIRD" do projeto).
     * Se vazio, o GerenciadorFirebird tentará descobrir automaticamente.
     * Se null/vazio, o auto-start é tentado via detecção automática de pastas.
     */
    private String pastaFirebird = "";

    // ── Tipo de banco de ORIGEM ───────────────────────────────────────────────
    /**
     * Tipo do banco de origem: "firebird" (default) ou "postgres".
     * Default "firebird" garante que TODO o fluxo existente continue idêntico.
     * Enum aberto (String) para acomodar "mysql" como origem no futuro.
     */
    private String tipoOrigem = "firebird";

    /**
     * Como completar o codigo de balanca do produto: NENHUM (padrao), PROXIMO (ate 4 vira
     * 4, 5 ou 6 vira 6), SEIS ou QUATRO. Escolhido pelo operador no portal, porque depende
     * de como a balanca daquele cliente esta configurada.
     */
    private String codigoBalanca = "NENHUM";

    // ── Banco de Origem (PostgreSQL — restaurado em container Docker) ──────────
    /** Caminho do arquivo de backup PostgreSQL (.backup/.dump custom format). */
    private String pgBackupPath   = "";
    /** Schema dentro do dump a restaurar (ex: "arpa"). pg_restore -n <schema>. */
    private String pgSchema       = "";
    /** Versão forçada da imagem Docker (override). Vazio = auto-detecta do header. */
    private String pgVersaoForcada = "";
    /** Host de conexão (sempre localhost — o container expõe porta no host). */
    private String pgHost         = "localhost";
    /** Porta atribuída em runtime pelo GerenciadorPostgres (container -> host). */
    private String pgPorta        = "5432";
    /** Banco onde o schema foi restaurado dentro do container (default "postgres"). */
    private String pgDatabase     = "postgres";
    private String pgUsuario      = "postgres";
    private String pgSenha        = "migrador";

    // ── Banco de Origem (SQL Server — restaurado/anexado em container Docker) ──
    /** Caminho do .BAK (restore). Se vazio, usa msMdfPath/msLdfPath (attach). */
    private String msBakPath   = "";
    /** Caminho do .MDF (attach). */
    private String msMdfPath   = "";
    /** Caminho do .LDF (attach; opcional — log é reconstruído se ausente). */
    private String msLdfPath   = "";

    /**
     * JSON de contas (receber/pagar) que veio <b>junto com o banco</b>, no mesmo job.
     *
     * <p>Existe porque backup nem sempre traz o financeiro. O do HIPER (COMERCIAL DIAS,
     * 16/11/2026) chegou com o cadastro inteiro e {@code documento_receber}/{@code
     * documento_pagar} <b>vazias</b> — os títulos moram na nuvem do fabricante, e o que o
     * cliente consegue exportar é a planilha da tela. Aqui o job carrega as duas coisas: o
     * banco para o cadastro, a planilha para as contas.
     *
     * <p>Mesmo formato que o fluxo de planilha pura usa ({@code {"receber":[…],"pagar":[…]}}),
     * lido pelo mesmo {@code LeitorPlanilha} e consumido pelos mesmos
     * {@code ExcelReceberStep}/{@code ExcelPagarStep} — que já ligam o título ao cadastro pelo
     * nome e criam a contraparte que faltar, em vez de perder dívida.
     */
    private String contasPlanilhaPath = "";

    /**
     * Outros bancos de origem que vieram no MESMO pacote, além do principal — migração
     * <b>multi-empresa</b>.
     *
     * <p>Um cliente com duas lojas manda um {@code .rar} com uma pasta por loja, cada uma com
     * seu banco. O descompactador escolhe o maior como principal; os demais ficam aqui, na
     * ordem do maior para o menor, e <b>só o adapter do sistema multi-empresa lê esta lista</b>.
     * Para todos os outros sistemas ela fica vazia e nada muda.
     *
     * <p>A empresa 1 do LC é sempre a do arquivo principal. Isso é consequência do critério do
     * descompactador (o maior arquivo), não de uma escolha do operador — por isso o adapter
     * <b>loga o CNPJ de cada empresa</b> na ordem em que as numerou, para a conferência ser
     * possível sem abrir o banco.
     */
    private java.util.List<String> arquivosExtras = new java.util.ArrayList<String>();

    /**
     * O operador pediu para trazer <b>o estoque das filiais</b> junto com o da matriz?
     *
     * <p>Diferente do multi-empresa completo: aqui as filiais entram <b>só com o saldo</b>. O
     * cadastro (produto, cliente, fornecedor, contas) é o da matriz, e o que cada filial
     * acrescenta é uma linha em {@code estoquesaldo} com o {@code id_empresa} dela. A empresa
     * da filial <b>não</b> é criada — quem montar o LC depois é que a cadastra.
     *
     * <p>Opcional porque custa um banco a mais por filial no pacote, e nem todo cliente ARPA
     * com várias lojas quer o estoque delas na mesma base.
     */
    private boolean migrarEstoqueFiliais = false;

    /**
     * Nomes dos bancos das filiais já restaurados no servidor de origem, na mesma ordem de
     * {@link #arquivosExtras}.
     *
     * <p>Preenchido pelo engine depois de restaurar cada backup extra no <b>mesmo</b> container
     * do principal. O step de estoque da filial só lê daqui — ele não sabe nada de Docker.
     */
    private java.util.List<String> bancosFiliais = new java.util.ArrayList<String>();

    private String msHost      = "localhost";
    /** Porta atribuída em runtime pelo GerenciadorSqlServer (container -> host). */
    private String msPorta     = "1433";
    /** Nome do banco dentro do container (restaurado/anexado). */
    private String msDatabase  = "origem";
    private String msUsuario   = "sa";
    /** Senha do sa — definida em runtime pelo gerenciador (nunca exposta à rede). */
    private String msSenha     = "";
    /** Edição: "" = default do gerenciador (env MSSQL_EDITION, default Express). */
    private String msEdicao    = "";

    // ── Banco de Origem (MySQL — DIGISAT, importado em container Docker) ───────
    /** Caminho do arquivo ZIP do dump DIGISAT (.bson.gz na raiz). */
    private String mysqlBackupPath    = "";
    /** Host de conexão (sempre localhost — o container expõe porta no host). */
    private String mysqlOrigemHost    = "localhost";
    /** Porta atribuída em runtime pelo GerenciadorDigisat (container -> host). */
    private int    mysqlOrigemPorta   = 3306;
    /** Banco onde o dump foi importado dentro do container (default "digisat"). */
    private String mysqlOrigemDatabase = "digisat";
    private String mysqlOrigemUsuario  = "root";
    /** Senha fixa do root no container efêmero (nunca exposta à rede externa). */
    private String mysqlOrigemSenha    = "LcMigr@dor2024X";

    // ── Modo MySQL-apenas (SYSPDV — sem Firebird) ──────────────────────────────
    private boolean modoSyspdv     = false;

    /** Identificador do sistema de origem: "syspdv", "gdoor", "clipp", "sgbr", etc. */
    private String  sistema        = "gdoor";

    // ── Banco de Destino (MySQL) ──────────────────────────────────────────────
    private String myHost        = "localhost";
    private String myPorta       = "3306";
    private String myDatabase    = "lc_sistemas";
    private String myUsuario     = "root";
    private String mySenha       = "";

    // ── Seleção de tabelas (portal web) ──────────────────────────────────────
    /** Conjunto de tabelas a migrar (MAIÚSCULAS). Vazio = migrar tudo. */
    private java.util.Set<String> tabelasSelecionadas = new java.util.HashSet<>();

    /** CNPJ de destino — se preenchido, gera UPDATE empresa SET cnpj=... no fim do SQL. */
    private String cnpjDestino = "";

    public java.util.Set<String> getTabelasSelecionadas() { return tabelasSelecionadas; }
    public void setTabelasSelecionadas(java.util.Set<String> v) { this.tabelasSelecionadas = v != null ? v : new java.util.HashSet<>(); }
    public boolean temSelecao() { return !tabelasSelecionadas.isEmpty(); }

    public String getCnpjDestino()          { return cnpjDestino; }
    public void   setCnpjDestino(String v)  { this.cnpjDestino = v != null ? v.trim() : ""; }

    // ── Modo Web: geração de .SQL em vez de executar contra MySQL ─────────────
    private String sqlOutputPath = ""; // se preenchido, a engine gera .sql em vez de inserir

    public String getSqlOutputPath()         { return sqlOutputPath; }
    public void   setSqlOutputPath(String v) { this.sqlOutputPath = (v == null) ? "" : v; }
    public boolean isModoSqlOutput()         { return sqlOutputPath != null && !sqlOutputPath.isEmpty(); }

    // ── Saída LC WEB (opcional, additive) ──
    private boolean gerarLcWeb   = false;
    private Integer localEstoque = null;  // ver getLocalEstoque()
    private boolean somenteAtivos     = false;  // ver isSomenteAtivos()
    private boolean somenteComEstoque = false;  // ver isSomenteComEstoque()
    private boolean somenteClientesAtivos = false;  // ver isSomenteClientesAtivos()
    private String  xmlOutputPath = "";
    private String  rarOutputPath = "";

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getEmpresaCnpj()            { return empresaCnpj; }
    public void   setEmpresaCnpj(String v)    { this.empresaCnpj = (v == null || v.isEmpty()) ? "14.988.683/0001-41" : v; }

    public String getClienteUf()              { return clienteUf; }
    public void   setClienteUf(String v)      { this.clienteUf = v; }

    public int    getEmpresaId()              { return empresaId; }
    public void   setEmpresaId(int v)         { this.empresaId = v; }

    public int    getCidadeDefaultId()        { return cidadeDefaultId; }
    public void   setCidadeDefaultId(int v)   { this.cidadeDefaultId = v; }

    public int    getEstadoDefaultId()        { return estadoDefaultId; }
    public void   setEstadoDefaultId(int v)   { this.estadoDefaultId = v; }

    public String getRegimeTributario()       { return regimeTributario; }
    public void   setRegimeTributario(String v) { this.regimeTributario = v; }

    public String getFbHost()                 { return fbHost; }
    public void   setFbHost(String v)         { this.fbHost = v; }

    public String getFbPorta()                { return fbPorta; }
    public void   setFbPorta(String v)        { this.fbPorta = v; }

    public String getFbArquivo()              { return fbArquivo; }
    public void   setFbArquivo(String v)      { this.fbArquivo = v; }

    public String getFbUsuario()              { return fbUsuario; }
    public void   setFbUsuario(String v)      { this.fbUsuario = v; }

    public String getFbSenha()                { return fbSenha; }
    public void   setFbSenha(String v)        { this.fbSenha = v; }

    public String getPastaFirebird()          { return pastaFirebird; }
    public void   setPastaFirebird(String v)  { this.pastaFirebird = (v == null) ? "" : v.trim(); }

    // ── Origem: tipo + Postgres ───────────────────────────────────────────────
    public String  getCodigoBalanca()         { return codigoBalanca; }
    public void    setCodigoBalanca(String v) { this.codigoBalanca = (v == null || v.trim().isEmpty())
                                                  ? "NENHUM" : v.trim().toUpperCase(); }
    public String  getTipoOrigem()            { return tipoOrigem; }
    public void    setTipoOrigem(String v)    { this.tipoOrigem = (v == null || v.trim().isEmpty()) ? "firebird" : v.trim().toLowerCase(); }
    public boolean isOrigemPostgres()         { return "postgres".equalsIgnoreCase(tipoOrigem); }
    public boolean isOrigemSqlServer()        { return "sqlserver".equalsIgnoreCase(tipoOrigem); }
    public boolean isOrigemMysql()            { return "mysql".equalsIgnoreCase(tipoOrigem); }
    /** Origem = dump {@code .sql} (mysqldump) restaurado em container MySQL 5.7 (ex: STI3). */
    public boolean isOrigemMysqlDump()        { return "mysqldump".equalsIgnoreCase(tipoOrigem); }
    public boolean isOrigemExcel()            { return "excel".equalsIgnoreCase(tipoOrigem); }
    /** Origem = ZIP exportado do site do BLING (produtos.xls + contatos/contas em .csv). */
    public boolean isOrigemBling()            { return "bling".equalsIgnoreCase(tipoOrigem); }
    /** Origem = arquivo SQLite lido direto do disco, sem servidor (ex: NAVI Vendas / PDV+). */
    public boolean isOrigemSqlite()           { return "sqlite".equalsIgnoreCase(tipoOrigem); }
    /**
     * Origem = pasta {@code Dados} do NexusDB, com um {@code .nx1} por tabela (sistema NEX).
     * Não há servidor nem driver: o worker lê os arquivos direto.
     */
    public boolean isOrigemNexusdb()          { return "nexusdb".equalsIgnoreCase(tipoOrigem); }

    /**
     * Origem = pasta de arquivos {@code .DBF} (FoxPro/dBase), um por tabela (sistema SIAC).
     * Não há servidor nem driver: o worker lê os arquivos direto, como no NexusDB.
     */
    public boolean isOrigemDbf()              { return "dbf".equalsIgnoreCase(tipoOrigem); }
    public boolean isOrigemParadox()          { return "paradox".equalsIgnoreCase(tipoOrigem); }

    /**
     * Origem = arquivo {@code .MDF} de <b>SQL Server 2000</b>, lido direto do disco.
     *
     * <p>Existe porque nenhum container anexa um banco 539: o piso de attach do SQL Server
     * 2017+ é 655 (2008) e o último motor capaz de abrir o 2000 é o 2008 R2, que a Microsoft
     * não publica em imagem. Em vez de exigir um SQL Server antigo instalado na máquina de
     * quem publica, o worker lê o arquivo — mesma saída do Paradox, do NexusDB e do DBF.
     * Ver {@code br.com.lcsistemas.syspdv.mdf2000.BancoMdf}.
     */
    public boolean isOrigemMdf2000()          { return "mdf2000".equalsIgnoreCase(tipoOrigem); }

    /**
     * Origem = banco Access ({@code .mdb} / {@code .accdb}), carregado num H2 em memória pelo
     * {@code GerenciadorAccess} e entregue aos steps como conexão JDBC (sistema BST SYSTEM).
     * O arquivo do cliente pode chegar com qualquer nome: quem decide é a assinatura.
     */
    public boolean isOrigemAccess()           { return "access".equalsIgnoreCase(tipoOrigem); }

    // ── Origem MySQL (DIGISAT) ────────────────────────────────────────────────
    public String getMysqlBackupPath()           { return mysqlBackupPath; }
    public void   setMysqlBackupPath(String v)   { this.mysqlBackupPath = (v == null) ? "" : v; }

    public String getMysqlOrigemHost()           { return mysqlOrigemHost; }
    public void   setMysqlOrigemHost(String v)   { this.mysqlOrigemHost = (v == null || v.trim().isEmpty()) ? "localhost" : v.trim(); }

    public int    getMysqlOrigemPorta()          { return mysqlOrigemPorta; }
    public void   setMysqlOrigemPorta(int v)     { this.mysqlOrigemPorta = v; }

    public String getMysqlOrigemDatabase()       { return mysqlOrigemDatabase; }
    public void   setMysqlOrigemDatabase(String v) { this.mysqlOrigemDatabase = (v == null || v.trim().isEmpty()) ? "digisat" : v.trim(); }

    public String getMysqlOrigemUsuario()        { return mysqlOrigemUsuario; }
    public void   setMysqlOrigemUsuario(String v) { this.mysqlOrigemUsuario = (v == null || v.trim().isEmpty()) ? "root" : v.trim(); }

    public String getMysqlOrigemSenha()          { return mysqlOrigemSenha; }
    public void   setMysqlOrigemSenha(String v)  { this.mysqlOrigemSenha = v; }

    public String getPgBackupPath()           { return pgBackupPath; }
    public void   setPgBackupPath(String v)   { this.pgBackupPath = (v == null) ? "" : v; }

    public String getPgSchema()               { return pgSchema; }
    public void   setPgSchema(String v)       { this.pgSchema = (v == null) ? "" : v.trim(); }

    public String getPgVersaoForcada()        { return pgVersaoForcada; }
    public void   setPgVersaoForcada(String v){ this.pgVersaoForcada = (v == null) ? "" : v.trim(); }

    public String getPgHost()                 { return pgHost; }
    public void   setPgHost(String v)         { this.pgHost = v; }

    public String getPgPorta()                { return pgPorta; }
    public void   setPgPorta(String v)        { this.pgPorta = v; }

    public String getPgDatabase()             { return pgDatabase; }
    public void   setPgDatabase(String v)     { this.pgDatabase = (v == null || v.trim().isEmpty()) ? "postgres" : v.trim(); }

    public String getPgUsuario()              { return pgUsuario; }
    public void   setPgUsuario(String v)      { this.pgUsuario = v; }

    public String getPgSenha()                { return pgSenha; }
    public void   setPgSenha(String v)        { this.pgSenha = v; }

    // ── SQL Server ────────────────────────────────────────────────────────────
    public String getMsBakPath()              { return msBakPath; }
    public void   setMsBakPath(String v)      { this.msBakPath = (v == null) ? "" : v; }
    public String getMsMdfPath()              { return msMdfPath; }
    public void   setMsMdfPath(String v)      { this.msMdfPath = (v == null) ? "" : v; }
    public String getMsLdfPath()              { return msLdfPath; }
    public void   setMsLdfPath(String v)      { this.msLdfPath = (v == null) ? "" : v; }

    public String getContasPlanilhaPath()         { return contasPlanilhaPath; }
    public void   setContasPlanilhaPath(String v) { this.contasPlanilhaPath = (v == null) ? "" : v; }
    /** O job trouxe contas a receber/pagar por planilha, além do banco? */
    public boolean temContasDePlanilha()          { return !contasPlanilhaPath.isEmpty(); }

    public java.util.List<String> getArquivosExtras() { return arquivosExtras; }
    public void setArquivosExtras(java.util.List<String> v) {
        this.arquivosExtras = (v == null) ? new java.util.ArrayList<String>() : v;
    }
    /** O job trouxe mais de um banco no mesmo pacote (uma loja por banco)? */
    public boolean temMultiplasEmpresas()         { return !arquivosExtras.isEmpty(); }

    public boolean isMigrarEstoqueFiliais()       { return migrarEstoqueFiliais; }
    public void setMigrarEstoqueFiliais(boolean v) { this.migrarEstoqueFiliais = v; }

    public java.util.List<String> getBancosFiliais() { return bancosFiliais; }
    public void setBancosFiliais(java.util.List<String> v) {
        this.bancosFiliais = (v == null) ? new java.util.ArrayList<String>() : v;
    }
    public String getMsHost()                 { return msHost; }
    public void   setMsHost(String v)         { this.msHost = v; }
    public String getMsPorta()                { return msPorta; }
    public void   setMsPorta(String v)        { this.msPorta = v; }
    public String getMsDatabase()             { return msDatabase; }
    public void   setMsDatabase(String v)     { this.msDatabase = (v == null || v.trim().isEmpty()) ? "origem" : v.trim(); }
    public String getMsUsuario()              { return msUsuario; }
    public void   setMsUsuario(String v)      { this.msUsuario = v; }
    public String getMsSenha()                { return msSenha; }
    public void   setMsSenha(String v)        { this.msSenha = v; }
    public String getMsEdicao()               { return msEdicao; }
    public void   setMsEdicao(String v)       { this.msEdicao = (v == null) ? "" : v.trim(); }

    public String getMyHost()                 { return myHost; }
    public void   setMyHost(String v)         { this.myHost = v; }

    public String getMyPorta()                { return myPorta; }
    public void   setMyPorta(String v)        { this.myPorta = v; }

    public String getMyDatabase()             { return myDatabase; }
    public void   setMyDatabase(String v)     { this.myDatabase = v; }

    public boolean isModoSyspdv()                { return modoSyspdv; }
    public void    setModoSyspdv(boolean v)     { this.modoSyspdv = v; }

    public String  getSistema()                 { return sistema; }
    public void    setSistema(String v)         { this.sistema = v != null ? v.toLowerCase() : "gdoor"; }

    public String getMyUsuario()              { return myUsuario; }
    public void   setMyUsuario(String v)      { this.myUsuario = v; }

    public String getMySenha()                { return mySenha; }
    public void   setMySenha(String v)        { this.mySenha = v; }

    public boolean isGerarLcWeb()             { return gerarLcWeb; }
    public void    setGerarLcWeb(boolean v)   { this.gerarLcWeb = v; }

    /**
     * Local de estoque escolhido no portal, para origens que guardam saldo por
     * deposito. {@code null} = nao se aplica ao sistema; {@code -1} = somar todos.
     *
     * Hoje so' o GESTORES usa: est_estoque tem uma linha de saldo_atual por
     * (produto, local). O script do setor fixava "cod_local = 2", que e' o
     * deposito DAQUELE cliente — em outro o 2 e' outra coisa, ou nem existe, e o
     * estoque vinha zerado sem ninguem notar.
     */
    /**
     * De-para de preco escolhido pelo operador, quando o sistema tem mais faixas de preco do
     * que o LC e nao da' para adivinhar qual e' qual. Quatro nomes de coluna separados por
     * virgula, na ordem preco 1, 2, 3, 4; posicao vazia = nao migrar aquele preco.
     *
     * <p>Hoje so' o "SISCOM" em SQL Server 2000 usa: ele tem quatro faixas calculadas sobre o
     * mesmo custo e os nomes das colunas mentem ({@code PRECO_MINIMO} nao e' o menor). Ver
     * {@code br.com.lcsistemas.syspdv.siscomsql.SiscomSqlPrecos}.
     */
    private String mapaPrecos = "";

    public String  getMapaPrecos()              { return mapaPrecos; }
    public void    setMapaPrecos(String v)      { this.mapaPrecos = v == null ? "" : v.trim(); }

    public Integer getLocalEstoque()            { return localEstoque; }
    public void    setLocalEstoque(Integer v)   { this.localEstoque = v; }

    /**
     * Trazer só os produtos ATIVOS, ou todos.
     *
     * <p>O padrão é <b>todos</b> e não é por acaso: é o que o migrador sempre fez, e um job
     * antigo reprocessado não pode passar a entregar menos produto por causa de um campo que
     * ninguém marcou. Quem filtra é o operador, na tela, de propósito.
     */
    public boolean isSomenteAtivos()            { return somenteAtivos; }
    public void    setSomenteAtivos(boolean v)  { this.somenteAtivos = v; }

    /**
     * Trazer só os produtos com estoque POSITIVO, ou todos.
     *
     * <p>"Positivo" é medido no local já escolhido em {@link #getLocalEstoque()}: somando todos
     * os locais, vale a soma. Um produto zerado naquele depósito mas cheio em outro depende
     * dessa escolha — por isso os dois controles ficam na mesma tela.
     */
    public boolean isSomenteComEstoque()           { return somenteComEstoque; }
    public void    setSomenteComEstoque(boolean v) { this.somenteComEstoque = v; }

    /**
     * Trazer só os CLIENTES ativos, ou todos.
     *
     * <p>Decisão separada da de produto: e' comum querer o cadastro inteiro de clientes (que
     * ainda tem historico de contas) e so' os produtos que ainda se vende.
     */
    public boolean isSomenteClientesAtivos()           { return somenteClientesAtivos; }
    public void    setSomenteClientesAtivos(boolean v) { this.somenteClientesAtivos = v; }
    public String  getXmlOutputPath()         { return xmlOutputPath; }
    public void    setXmlOutputPath(String v) { this.xmlOutputPath = v; }
    public String  getRarOutputPath()         { return rarOutputPath; }
    public void    setRarOutputPath(String v) { this.rarOutputPath = v; }

    /**
     * Linha de comentário gravada no cabeçalho do .sql (e, por consequência, dentro do .rar)
     * com o número do job. Ver {@code relatorio.NumeradorJobs}. Nula = sem assinatura
     * (UI desktop e smokes).
     */
    private String assinatura;
    public String  getAssinatura()            { return assinatura; }
    public void    setAssinatura(String v)    { this.assinatura = v; }

    // ── Helpers para montar as JDBC URLs ──────────────────────────────────────

    /**
     * Monta a JDBC URL para o Firebird (Jaybird).
     *
     * syspdv → Firebird 2.5 na porta 3051 (ODS 11.2, sem SRP)
     * outros → Firebird 3.0 na porta fbPorta/3050 (ODS 12+, Legacy_Auth)
     *
     * Auth: tenta Srp/Srp256 primeiro (FB 3.0+ default) e cai em Legacy_Auth
     *       (FB 2.5 + GDoor antigo). Jaybird ignora plugins não suportados pelo servidor.
     * WireCrypt: Enabled = aceita conexão com ou sem criptografia (compat. FB 2.5 e 4.0).
     */
    public String buildUrlFirebird() {
        return "jdbc:firebirdsql://" + fbHost + ":" + fbPorta + "/" + fbArquivo
             + "?charSet=Cp1252"
             + "&authPlugins=Srp256,Srp,Legacy_Auth"
             + "&wireCrypt=Enabled";
    }

    /**
     * Monta a JDBC URL para o PostgreSQL (driver org.postgresql.Driver).
     * Conecta no container Docker exposto em localhost:pgPorta.
     * stringtype=unspecified evita problemas de cast em colunas de tipo incerto.
     */
    public String buildUrlPostgres() {
        return "jdbc:postgresql://" + pgHost + ":" + pgPorta + "/" + pgDatabase
             + "?stringtype=unspecified";
    }

    /**
     * Monta a JDBC URL para o SQL Server (driver com.microsoft.sqlserver.jdbc.SQLServerDriver).
     * Conecta no container Docker exposto em localhost:msPorta.
     * encrypt=false + trustServerCertificate=true: container efêmero local, sem TLS.
     */
    public String buildUrlSqlServer() {
        return "jdbc:sqlserver://" + msHost + ":" + msPorta
             + ";databaseName=" + msDatabase
             + ";encrypt=false;trustServerCertificate=true";
    }

    /**
     * Monta a JDBC URL para o MySQL.
     */
    public String buildUrlMySQL() {
        return "jdbc:mysql://" + myHost + ":" + myPorta + "/" + myDatabase
             + "?useSSL=false&allowPublicKeyRetrieval=true"
             + "&characterEncoding=UTF-8&serverTimezone=America%2FSao_Paulo"
             + "&allowMultiQueries=true&useOldAliasMetadataBehavior=true";
    }

    /**
     * Monta a JDBC URL para o MySQL de ORIGEM (DIGISAT) no container Docker
     * exposto em localhost:mysqlOrigemPorta.
     */
    public String buildUrlMysqlOrigem() {
        return "jdbc:mysql://" + mysqlOrigemHost + ":" + mysqlOrigemPorta + "/" + mysqlOrigemDatabase
             + "?useSSL=false&allowPublicKeyRetrieval=true"
             + "&serverTimezone=UTC&rewriteBatchedStatements=true"
             // origem é um MySQL descartável que nós controlamos: desliga ONLY_FULL_GROUP_BY
             // (e demais modos estritos) para casar a permissividade do MySQL 5.5 em que os
             // SELECTs dos steps (com GROUP BY) foram validados.
             + "&sessionVariables=sql_mode%3D''";
    }
}
