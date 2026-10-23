<!-- ARQUIVADO EM 2026-10-23.
     Esta era a skill /criador-migracao, removida de C:/PROJETOS/.claude/skills/.
     Gerava um projeto NetBeans standalone por cliente — o modelo anterior ao
     worker-java, em que cada sistema vivia na sua propria pasta.
     Foi substituida pela skill /migrador (steps no worker) e pelo
     docs/CONTRATO_MIGRACAO.md. Guardada so' como historico: NAO siga este
     protocolo. -->

# Skill: criador-migracao

> ⚠️ **LEGADO — Provavelmente você quer usar a skill `migrador` em vez desta.**
>
> Esta skill **gera um projeto standalone NetBeans** em
> `NETBENAS - COWORK/[sistema]-migration/` — o modelo antigo, em que cada
> sistema vive em sua própria pasta.
>
> O **modelo atual (2026)** é adicionar steps prefixados em
> `worker-java/src/br/com/lcsistemas/syspdv/step/[Sistema]*Step.java` +
> adapter em `syspdv/adaptador/Migracao[Sistema].java`. Isso herda toda a
> camada defensiva já validada (limpeza de telefone, truncamento, amostra
> de erros, troca automática de versão Firebird, etc.) — coisa que um
> projeto standalone teria que reimplementar.
>
> **Use esta skill SÓ se o usuário pedir explicitamente um projeto
> standalone**. Caso contrário, redirecione para a skill `migrador`.

## Descrição

Gera a estrutura completa de um novo projeto Java standalone de migração LC
Sistemas a partir do nome do sistema de origem e de um script SQL do banco
destino. **Modelo legado.**

## Gatilhos

Use esta skill quando o usuário pedir EXPLICITAMENTE:
- "criar PROJETO standalone de migração para [SISTEMA]"
- "novo projeto NetBeans de migração"
- "gerar pasta separada de migrador [SISTEMA]"

Para os demais casos ("criar migração", "novo migrador", "adicionar sistema"),
use a skill **`migrador`** que integra ao worker existente.

## Entradas

| Parâmetro | Obrigatório | Exemplo |
|-----------|-------------|---------|
| `SISTEMA` | Sim | `GDOOR`, `AMAZON`, `SHOP9`, `ARPA` |
| `SCRIPT_SQL` | Sim | Conteúdo do `.sql` do banco origem (schema, tabelas, campos) |
| `BANCO_ORIGEM` | Sim | `Firebird`, `MySQL`, `SQLServer`, `PostgreSQL` |

## O que esta skill gera

Cria a pasta `[sistema]-migration/` dentro de `NETBENAS - COWORK/` com a estrutura completa do projeto NetBeans/Java pronto para desenvolvimento.

---

## Protocolo de Execução

### Passo 1 — Analisar o SQL

Leia o script SQL fornecido e extraia:
- Lista de tabelas com seus campos e tipos
- Tabelas candidatas a Steps (produto, cliente, fornecedor, categoria, unidade, ncm, cest, etc.)
- Tipo de banco de origem (Firebird, MySQL, etc.)
- Nome do schema de origem (usar nome do sistema em minúsculas como schema de staging no MySQL)

### Passo 2 — Definir nome de pacote e estrutura

```
SISTEMA  → nome em minúsculas sem espaços/hífens
Exemplo: "SHOP 9" → shop9 | "AMAZON V2" → amazonv2

Pacote base: br.com.lcsistemas.[sistema]
Pasta projeto: C:\PROJETOS\Ruan\NETBENAS - COWORK\[sistema]-migration\
```

### Passo 3 — Gerar os arquivos na ordem abaixo

Gere TODOS os arquivos listados. Não pergunte antes — gere diretamente.

---

## Estrutura de Arquivos a Gerar

```
[sistema]-migration/
├── src/
│   └── br/com/lcsistemas/[sistema]/
│       ├── Main.java
│       ├── config/
│       │   └── MigracaoConfig.java
│       ├── core/
│       │   ├── MigracaoContext.java
│       │   ├── MigracaoException.java
│       │   └── MigracaoStep.java
│       ├── engine/
│       │   └── MigracaoEngine.java
│       ├── firebird/                        ← só se banco origem = Firebird
│       │   └── GerenciadorFirebird.java
│       ├── step/
│       │   ├── StepBase.java
│       │   ├── [Tabela1]Step.java           ← 1 por tabela identificada no SQL
│       │   ├── [Tabela2]Step.java
│       │   └── AjustePosMigracaoStep.java   ← sempre o último
│       └── ui/
│           ├── MainFrame.java
│           └── MainFrame.form
├── lib/                                     ← pasta vazia (JARs adicionados manualmente)
├── nbproject/
│   ├── project.xml
│   └── project.properties
└── manifest.mf
```

---

## Templates de Cada Arquivo

### `Main.java`

```java
package br.com.lcsistemas.SISTEMA;

import br.com.lcsistemas.SISTEMA.ui.MainFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // usa padrão
        }
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
```

---

### `config/MigracaoConfig.java`

```java
package br.com.lcsistemas.SISTEMA.config;

public class MigracaoConfig {

    // ── Banco destino (MySQL lc_sistemas) ─────────────────────────────────
    private String myHost     = "localhost";
    private String myPorta    = "3306";
    private String myDatabase = "lc_sistemas";
    private String myUsuario  = "root";
    private String mySenha    = "";

    // ── Banco origem (BANCO_ORIGEM) ────────────────────────────────────────
    // [adaptar campos conforme o tipo de banco de origem]
    private String origemHost    = "localhost";
    private String origemPorta   = "3050";      // Firebird=3050 | MySQL=3306 | MSSQL=1433
    private String origemArquivo = "";           // só Firebird: caminho do .fdb
    private String origemDatabase = "SISTEMA";  // só MySQL/MSSQL/PG: nome do banco
    private String origemUsuario = "SYSDBA";
    private String origemSenha   = "masterkey";

    // ── Dados do cliente ───────────────────────────────────────────────────
    private String clienteUf      = "";
    private int    cidadeDefaultId = 0;
    private int    estadoDefaultId = 0;
    private int    empresaId       = 1;

    // ── URLs de conexão ────────────────────────────────────────────────────
    public String buildUrlMySQL() {
        return "jdbc:mysql://" + myHost + ":" + myPorta + "/" + myDatabase
             + "?useSSL=false&allowPublicKeyRetrieval=true"
             + "&characterEncoding=UTF-8&serverTimezone=America%2FSao_Paulo"
             + "&allowMultiQueries=true&useOldAliasMetadataBehavior=true";
    }

    public String buildUrlOrigem() {
        // Firebird
        return "jdbc:firebirdsql://" + origemHost + ":" + origemPorta
             + "/" + origemArquivo + "?charSet=Cp1252";
        // MySQL → trocar por: "jdbc:mysql://" + origemHost + ":" + origemPorta + "/" + origemDatabase + "?..."
        // SQLServer → trocar por: "jdbc:sqlserver://" + origemHost + ":" + origemPorta + ";databaseName=" + origemDatabase
    }

    // ── Getters/Setters ────────────────────────────────────────────────────
    public String getMyHost()          { return myHost; }
    public void   setMyHost(String v)  { this.myHost = v; }
    public String getMyPorta()         { return myPorta; }
    public void   setMyPorta(String v) { this.myPorta = v; }
    public String getMyDatabase()      { return myDatabase; }
    public void   setMyDatabase(String v) { this.myDatabase = v; }
    public String getMyUsuario()       { return myUsuario; }
    public void   setMyUsuario(String v) { this.myUsuario = v; }
    public String getMySenha()         { return mySenha; }
    public void   setMySenha(String v) { this.mySenha = v; }

    public String getOrigemHost()       { return origemHost; }
    public void   setOrigemHost(String v) { this.origemHost = v; }
    public String getOrigemPorta()      { return origemPorta; }
    public void   setOrigemPorta(String v) { this.origemPorta = v; }
    public String getOrigemArquivo()    { return origemArquivo; }
    public void   setOrigemArquivo(String v) { this.origemArquivo = v; }
    public String getOrigemDatabase()   { return origemDatabase; }
    public void   setOrigemDatabase(String v) { this.origemDatabase = v; }
    public String getOrigemUsuario()    { return origemUsuario; }
    public void   setOrigemUsuario(String v) { this.origemUsuario = v; }
    public String getOrigemSenha()      { return origemSenha; }
    public void   setOrigemSenha(String v) { this.origemSenha = v; }

    public String getClienteUf()        { return clienteUf; }
    public void   setClienteUf(String v) { this.clienteUf = v; }
    public int    getCidadeDefaultId()  { return cidadeDefaultId; }
    public void   setCidadeDefaultId(int v) { this.cidadeDefaultId = v; }
    public int    getEstadoDefaultId()  { return estadoDefaultId; }
    public void   setEstadoDefaultId(int v) { this.estadoDefaultId = v; }
    public int    getEmpresaId()        { return empresaId; }
    public void   setEmpresaId(int v)   { this.empresaId = v; }
}
```

---

### `core/MigracaoStep.java`

```java
package br.com.lcsistemas.SISTEMA.core;

public interface MigracaoStep {
    String getNome();
    void prepare(MigracaoContext ctx) throws MigracaoException;
    void execute(MigracaoContext ctx) throws MigracaoException;
    void rollback(MigracaoContext ctx);
    void cleanup(MigracaoContext ctx);
}
```

---

### `core/MigracaoException.java`

```java
package br.com.lcsistemas.SISTEMA.core;

public class MigracaoException extends Exception {
    private final String step;

    public MigracaoException(String step, String msg) {
        super("[" + step + "] " + msg);
        this.step = step;
    }

    public MigracaoException(String step, String msg, Throwable cause) {
        super("[" + step + "] " + msg, cause);
        this.step = step;
    }

    public String getStep() { return step; }
}
```

---

### `core/MigracaoContext.java`

```java
package br.com.lcsistemas.SISTEMA.core;

import br.com.lcsistemas.SISTEMA.config.MigracaoConfig;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

public class MigracaoContext {

    private final MigracaoConfig config;
    private Connection origemConn;
    private Connection destinoConn;
    private final Map<String, StepStats> stats = new LinkedHashMap<>();

    public MigracaoContext(MigracaoConfig config) {
        this.config = config;
    }

    public MigracaoConfig getConfig()  { return config; }

    public Connection getOrigemConn()              { return origemConn; }
    public void       setOrigemConn(Connection c)  { this.origemConn = c; }
    public Connection getDestinoConn()             { return destinoConn; }
    public void       setDestinoConn(Connection c) { this.destinoConn = c; }

    public void registrarStats(String step, int inseridos, int ignorados, int erros) {
        stats.put(step, new StepStats(step, inseridos, ignorados, erros));
    }

    public Map<String, StepStats> getStats() { return stats; }

    public static class StepStats {
        public final String nome;
        public final int inseridos;
        public final int ignorados;
        public final int erros;

        public StepStats(String nome, int inseridos, int ignorados, int erros) {
            this.nome = nome; this.inseridos = inseridos;
            this.ignorados = ignorados; this.erros = erros;
        }
    }
}
```

---

### `engine/MigracaoEngine.java`

```java
package br.com.lcsistemas.SISTEMA.engine;

import br.com.lcsistemas.SISTEMA.config.MigracaoConfig;
import br.com.lcsistemas.SISTEMA.core.*;
import br.com.lcsistemas.SISTEMA.step.*;
import java.sql.*;
import java.util.Arrays;
import java.util.List;
import javax.swing.SwingWorker;

public class MigracaoEngine {

    public interface ProgressListener {
        void onLog(String msg);
        void onStepInicio(String nome, int atual, int total);
        void onStepConcluido(String nome, int inseridos, boolean ok);
        void onConcluido(boolean ok, String msg);
    }

    private final MigracaoConfig config;
    private ProgressListener listener;
    private volatile boolean cancelado = false;

    public MigracaoEngine(MigracaoConfig config) { this.config = config; }
    public void setListener(ProgressListener l)  { this.listener = l; }

    public void executar() {
        cancelado = false;
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { migrar(); return null; }
        }.execute();
    }

    public void cancelar() { cancelado = true; }

    private void migrar() {
        Connection origemConn  = null;
        Connection destinoConn = null;
        try {
            log("Conectando MySQL...");
            destinoConn = conectarMySQL();
            destinoConn.setAutoCommit(false);

            log("Conectando BANCO_ORIGEM...");
            origemConn = conectarOrigem();
            origemConn.setAutoCommit(true);

            MigracaoContext ctx = new MigracaoContext(config);
            ctx.setOrigemConn(origemConn);
            ctx.setDestinoConn(destinoConn);

            executarSteps(ctx);

            destinoConn.commit();
            concluido(true, "Migração concluída com sucesso!");

        } catch (Exception e) {
            try { if (destinoConn != null) destinoConn.rollback(); } catch (Exception ignored) {}
            concluido(false, "Erro: " + e.getMessage());
        } finally {
            fechar(origemConn);
            fechar(destinoConn);
        }
    }

    private void executarSteps(MigracaoContext ctx) throws MigracaoException {
        List<MigracaoStep> steps = criarSteps();
        int total = steps.size();
        for (int i = 0; i < total; i++) {
            if (cancelado) break;
            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            if (listener != null) listener.onStepInicio(nome, i + 1, total);
            log("► " + nome + " (" + (i + 1) + "/" + total + ")");
            try {
                step.prepare(ctx);
                step.execute(ctx);
                step.cleanup(ctx);
                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = (s != null) ? s.inseridos : 0;
                log("  ✓ " + ins + " registros");
                if (listener != null) listener.onStepConcluido(nome, ins, true);
            } catch (MigracaoException e) {
                try { step.rollback(ctx); } catch (Exception ignored) {}
                try { step.cleanup(ctx);  } catch (Exception ignored) {}
                if (listener != null) listener.onStepConcluido(nome, 0, false);
                throw e;
            }
        }
    }

    private List<MigracaoStep> criarSteps() {
        // [STEPS_PLACEHOLDER] — substituir pelas tabelas identificadas no SQL
        return Arrays.asList(
            // new CategoriaStep(),
            // new UnidadeStep(),
            // new ProdutoStep(),
            // new ClienteStep(),
            // new FornecedorStep(),
            new AjustePosMigracaoStep()   // sempre o último
        );
    }

    private Connection conectarMySQL() throws SQLException {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) {
            try { Class.forName("com.mysql.jdbc.Driver"); } catch (ClassNotFoundException ignored) {}
        }
        return DriverManager.getConnection(config.buildUrlMySQL(),
                                           config.getMyUsuario(), config.getMySenha());
    }

    private Connection conectarOrigem() throws SQLException {
        // Firebird — trocar se banco origem for diferente
        try { Class.forName("org.firebirdsql.jdbc.FBDriver"); }
        catch (ClassNotFoundException e) { throw new SQLException("Driver Jaybird não encontrado", e); }
        return DriverManager.getConnection(config.buildUrlOrigem(),
                                           config.getOrigemUsuario(), config.getOrigemSenha());
    }

    private void log(String msg) { if (listener != null) listener.onLog(msg); }
    private void concluido(boolean ok, String msg) { if (listener != null) listener.onConcluido(ok, msg); }
    private static void fechar(Connection c) { if (c != null) try { c.close(); } catch (SQLException ignored) {} }
}
```

---

### `step/StepBase.java`

```java
package br.com.lcsistemas.SISTEMA.step;

import br.com.lcsistemas.SISTEMA.core.*;
import java.sql.*;

public abstract class StepBase implements MigracaoStep {

    protected static final int ID_EMPRESA = 1;
    protected static final int ID_PAIS    = 34;

    @Override public void prepare(MigracaoContext ctx) throws MigracaoException {}
    @Override public void cleanup(MigracaoContext ctx) {}
    @Override public void rollback(MigracaoContext ctx) {}

    protected void exec(Connection c, String sql) throws MigracaoException {
        try (Statement st = c.createStatement()) { st.execute(sql); }
        catch (SQLException e) { throw new MigracaoException(getNome(), sql.substring(0, Math.min(80, sql.length())) + " → " + e.getMessage(), e); }
    }

    protected void execIgnore(Connection c, String sql, String desc) {
        try (Statement st = c.createStatement()) { st.execute(sql); }
        catch (SQLException ignored) {}
    }

    protected int execUpdate(Connection c, String sql) throws MigracaoException {
        try (Statement st = c.createStatement()) { return st.executeUpdate(sql); }
        catch (SQLException e) { throw new MigracaoException(getNome(), e.getMessage(), e); }
    }

    protected void addCol(Connection c, String schema, String tabela, String col, String tipo) {
        execIgnore(c, "ALTER TABLE `" + schema + "`.`" + tabela + "` ADD COLUMN `" + col + "` " + tipo, "addCol");
    }

    protected void dropCol(Connection c, String schema, String tabela, String col) {
        execIgnore(c, "ALTER TABLE `" + schema + "`.`" + tabela + "` DROP COLUMN `" + col + "`", "dropCol");
    }

    protected void ok(MigracaoContext ctx, int ins) {
        ctx.registrarStats(getNome(), ins, 0, 0);
    }
}
```

---

### `step/[Tabela]Step.java` — Template por tabela

Para cada tabela identificada no SQL, gerar um arquivo seguindo este padrão:

```java
package br.com.lcsistemas.SISTEMA.step;

import br.com.lcsistemas.SISTEMA.core.*;
import java.sql.Connection;

public class [Tabela]Step extends StepBase {

    @Override
    public String getNome() { return "[Tabela]Step"; }

    @Override
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        // Adicionar colunas temporárias de apoio, se necessário
        // addCol(ctx.getDestinoConn(), "SISTEMA", "t[tabela]", "id_cidade", "INT(11) DEFAULT 0");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection c = ctx.getDestinoConn();

        // 1. Limpar destino
        exec(c, "DELETE FROM lc_sistemas.[tabela_destino] WHERE id > [N_REGISTROS_FIXOS]");
        execIgnore(c, "ALTER TABLE lc_sistemas.[tabela_destino] AUTO_INCREMENT = 1", "reset AI");

        // 2. INSERT baseado no SQL fornecido
        // [MAPEAR campos da tabela origem → tabela destino lc_sistemas]
        int ins = execUpdate(c,
            "INSERT INTO lc_sistemas.[tabela_destino] (...) " +
            "SELECT ... FROM SISTEMA.[tabela_origem]");

        ok(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.[tabela_destino] WHERE id > [N_REGISTROS_FIXOS]",
            "rollback");
    }

    @Override
    public void cleanup(MigracaoContext ctx) {
        // dropCol(ctx.getDestinoConn(), "SISTEMA", "t[tabela]", "id_cidade");
    }
}
```

---

### `step/AjustePosMigracaoStep.java`

```java
package br.com.lcsistemas.SISTEMA.step;

import br.com.lcsistemas.SISTEMA.core.*;
import java.sql.Connection;

public class AjustePosMigracaoStep extends StepBase {

    @Override
    public String getNome() { return "AjustePosMigracaoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection c = ctx.getDestinoConn();
        String uf = ctx.getConfig().getClienteUf();

        // Correção de nulos — produto
        execIgnore(c, "UPDATE lc_sistemas.produto SET custo_medio = 0.000 WHERE custo_medio IS NULL", "nulo custo_medio");
        execIgnore(c, "UPDATE lc_sistemas.produto SET preco_venda = 0.000 WHERE preco_venda IS NULL", "nulo preco_venda");
        execIgnore(c, "UPDATE lc_sistemas.produto SET preco_compra = 0.000 WHERE preco_compra IS NULL", "nulo preco_compra");

        // Correção de nulos — cliente
        execIgnore(c, "UPDATE lc_sistemas.cliente SET bairro = 'CENTRO' WHERE bairro IS NULL OR bairro = ''", "nulo bairro");
        execIgnore(c, "UPDATE lc_sistemas.cliente SET complemento = '' WHERE complemento IS NULL", "nulo complemento");

        // Grupo de tributação
        if (uf != null && !uf.isEmpty()) {
            execIgnore(c,
                "INSERT INTO lc_sistemas.grupotributacao (nome, id_cst, icms_aliquota, id_empresa) " +
                "SELECT DISTINCT CONCAT('NCM ',id_ncms,' CST ',id_cst,' ICMS ',trib_icmsaliqsaida), " +
                "id_cst, trib_icmsaliqsaida, " + ID_EMPRESA + " " +
                "FROM lc_sistemas.produto WHERE uf = '" + uf + "' " +
                "AND id_grupotributacao IS NULL OR id_grupotributacao = 0",
                "insert grupotrib");

            execIgnore(c,
                "UPDATE lc_sistemas.produto p " +
                "INNER JOIN lc_sistemas.grupotributacao gt " +
                "  ON p.id_cst = gt.id_cst AND p.trib_icmsaliqsaida = gt.icms_aliquota " +
                "SET p.id_grupotributacao = gt.id " +
                "WHERE (p.id_grupotributacao IS NULL OR p.id_grupotributacao = 0) AND p.uf = '" + uf + "'",
                "link grupotrib");
        }

        ok(ctx, 0);
    }
}
```

---

### `ui/MainFrame.java` — Estrutura base (completar com NetBeans GUI Builder)

```java
package br.com.lcsistemas.SISTEMA.ui;

import br.com.lcsistemas.SISTEMA.config.MigracaoConfig;
import br.com.lcsistemas.SISTEMA.engine.MigracaoEngine;
import javax.swing.*;
import java.awt.*;

public class MainFrame extends JFrame {

    private MigracaoConfig config = new MigracaoConfig();
    private MigracaoEngine engine;

    // ── Componentes principais ─────────────────────────────────────────────
    // (gerados pelo NetBeans GUI Builder — criar no Designer)
    // JTabbedPane abas
    // Aba 1 - MySQL: txtMyHost, txtMyPorta, txtMyDatabase, txtMyUsuario, txtMySenha, btnTestarMySQL
    // Aba 2 - Origem: txtOrigemHost, txtOrigemPorta, txtOrigemArquivo/txtOrigemDatabase, txtOrigemUsuario, txtOrigemSenha, btnTestarOrigem, btnBrowse
    // Aba 3 - Cliente: txtCnpj, cmbUf, cmbCidade, cmbRegime, txtEmpresaId
    // Aba 4 - Migração: txtLog (JTextArea), progressBar, btnIniciar, btnCancelar

    public MainFrame() {
        setTitle("Migração SISTEMA → LC Sistemas");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        // Gerado pelo NetBeans GUI Builder
        // NÃO editar manualmente — usar o Designer
    }

    private void btnIniciarActionPerformed(java.awt.event.ActionEvent evt) {
        coletarConfigDaTela();
        engine = new MigracaoEngine(config);
        engine.setListener(new MigracaoEngine.ProgressListener() {
            @Override public void onLog(String msg) {
                SwingUtilities.invokeLater(() -> appendLog(msg));
            }
            @Override public void onStepInicio(String nome, int atual, int total) {
                SwingUtilities.invokeLater(() -> {
                    // progressBar.setValue((atual * 100) / total);
                    // lblStatus.setText(nome);
                });
            }
            @Override public void onStepConcluido(String nome, int ins, boolean ok) {}
            @Override public void onConcluido(boolean ok, String msg) {
                SwingUtilities.invokeLater(() -> {
                    appendLog(msg);
                    // btnIniciar.setEnabled(true);
                    // btnCancelar.setEnabled(false);
                    JOptionPane.showMessageDialog(MainFrame.this, msg,
                        ok ? "Sucesso" : "Erro",
                        ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
                });
            }
        });
        engine.executar();
    }

    private void coletarConfigDaTela() {
        // config.setMyHost(txtMyHost.getText().trim());
        // config.setMyPorta(txtMyPorta.getText().trim());
        // config.setMyDatabase(txtMyDatabase.getText().trim());
        // config.setMyUsuario(txtMyUsuario.getText().trim());
        // config.setMySenha(new String(txtMySenha.getPassword()));
        // config.setOrigemHost(txtOrigemHost.getText().trim());
        // config.setOrigemArquivo(txtOrigemArquivo.getText().trim());
        // config.setOrigemUsuario(txtOrigemUsuario.getText().trim());
        // config.setOrigemSenha(new String(txtOrigemSenha.getPassword()));
        // config.setClienteUf((String) cmbUf.getSelectedItem());
    }

    private void appendLog(String msg) {
        // txtLog.append(msg + "\n");
        // txtLog.setCaretPosition(txtLog.getDocument().getLength());
        System.out.println(msg);
    }
}
```

---

### `nbproject/project.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://www.netbeans.org/ns/project/1">
    <type>org.netbeans.modules.java.j2seproject</type>
    <configuration>
        <data xmlns="http://www.netbeans.org/ns/j2se-project/3">
            <name>SISTEMA-migration</name>
            <source-roots>
                <root id="src.dir"/>
            </source-roots>
            <test-roots/>
        </data>
    </configuration>
</project>
```

### `nbproject/project.properties`

```properties
annotation.processing.enabled=true
annotation.processing.enabled.in.editor=false
annotation.processing.run.all.processors=true
annotation.processing.source.output=${build.generated.sources.dir}/ap-source-output
build.classes.dir=${build.dir}/classes
build.classes.excludes=**/*.java,**/*.form
build.dir=build
build.generated.dir=${build.dir}/generated
build.generated.sources.dir=${build.dir}/generated-sources
build.test.classes.dir=${build.dir}/test/classes
build.test.results.dir=${build.dir}/test/results
compile.on.save=true
debug.classpath=${run.classpath}
debug.test.classpath=${run.test.classpath}
dist.dir=dist
dist.jar=${dist.dir}/SISTEMA-migration.jar
excludes=
includes=**
jar.compress=false
javac.classpath=\
    ${file.reference.jaybird.jar}:\
    ${file.reference.mysql-connector.jar}
javac.source=1.8
javac.target=1.8
main.class=br.com.lcsistemas.SISTEMA.Main
manifest.file=manifest.mf
meta.inf.dir=${src.dir}/META-INF
run.classpath=\
    ${javac.classpath}:\
    ${build.classes.dir}
source.encoding=UTF-8
src.dir=src
```

### `manifest.mf`

```
Manifest-Version: 1.0
Main-Class: br.com.lcsistemas.SISTEMA.Main
X-COMMENT: Main-Class will be added automatically by build
```

---

## Passo 4 — Após gerar todos os arquivos

Exibir resumo:

```
✓ Projeto [SISTEMA]-migration criado em:
  C:\PROJETOS\Ruan\NETBENAS - COWORK\[sistema]-migration\

📦 Steps gerados (baseados no SQL fornecido):
  - [lista de Steps criados]
  - AjustePosMigracaoStep (sempre último)

⚠️  Próximos passos manuais:
  1. Abrir projeto no NetBeans (File → Open Project)
  2. Adicionar JARs em lib/ (jaybird, mysql-connector)
  3. Completar MainFrame.java no Designer (abas, campos, botões)
  4. Preencher os INSERTs em cada Step com o mapeamento real dos campos
  5. Registrar os Steps na lista em MigracaoEngine.criarSteps()
```

---

## Notas importantes

- **Substituir `SISTEMA`** pelo nome em minúsculas em todos os arquivos (pacote, classe, pasta)
- **Substituir `BANCO_ORIGEM`** pelo tipo real (Firebird, MySQL, SQLServer, PostgreSQL)
- Os Steps gerados terão o INSERT com `// [MAPEAR campos]` — o desenvolvedor preenche com o mapeamento real após inspecionar os dados
- `AjustePosMigracaoStep` deve ser **sempre o último** da lista — depende de CFOP/CST/CEST já populados
- O `buildUrlOrigem()` em `MigracaoConfig` deve ser adaptado para o banco de origem real
