# LC WEB XML Export — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Adicionar ao worker uma saída ADICIONAL "LC WEB" que, quando marcada no portal, entrega um `.rar` contendo o `TabelasParaImportacao.sql` de sempre + um `exportacaoTabelas.zip` (com `exportacaoTabelas.xml` dentro), gerado da mesma migração.

**Architecture:** Novo `XmlFileWriter` (irmão do `SqlFileWriter`) lê a mesma conexão H2 destino ao fim da migração e serializa as tabelas no formato XML do LC WEB (dumper genérico por metadata + overrides por seção). Empacotamento por `ArquivoEmpacotador` (zip via Java, rar via `Rar.exe` com fallback zip). Flag `gerarLcWeb` trafega do portal → `MultipartData` → `MigracaoConfig` → `MigracaoEngine`. Nada do fluxo/.sql atual muda.

**Tech Stack:** Java (worker-java, sem build tool — `build.bat`/javac), H2 (destino), `java.util.zip`, WinRAR `Rar.exe`, Next.js (portal). Testes: JUnit se disponível; senão, mains de teste headless + diff shell (o projeto não tem harness JUnit para steps).

## Global Constraints

- **ADDITIVE ONLY:** nenhuma alteração de comportamento no fluxo atual nem no `TabelasParaImportacao.sql`. Se `gerarLcWeb=false` (default), tudo roda idêntico a hoje.
- **Isolamento:** não tocar em steps de sistemas nem no `SqlFileWriter`. Só adicionar classes novas e ramos `if (gerarLcWeb)`.
- **Encoding do XML:** `ISO-8859-1`, `standalone="yes"`.
- **Formatos de valor:** datetime `yyyy-MM-dd HH:mm:ss.S`; date `yyyy-MM-dd`; decimais estilo `0.0`; vazio como `<tag></tag>`.
- **Fonte de verdade do formato:** o código LC ERP autoritativo em `docs/superpowers/specs/lcweb-erp-reference/` (`EstruturaExportacao.java` = ordem/nomes de seções; `IEArquivo.java` = transforms/encoding; `IEDao.java` = campos por tabela) + a amostra `exportacaoTabelas.xml` da PRODO Super Car (oráculo field-level). Aceite = diff contra a amostra (normalizando timestamps e ordem de linhas).
- **Receber/Pagar:** fazem parte do layout LC WEB (`podeFinanceiro=true`). Emitir quando a migração tiver esses dados.
- **CNPJ:** o `Empresa`/dados de empresa no XML usam o CNPJ já coletado no site (`MigracaoConfig.getCnpjDestino()`, fallback `getEmpresaCnpj()`).
- **Build/validação:** `& .\build.bat` (checar ausência de `error:` no javac — build.bat imprime SUCESSO sempre) e, quando colunas de INSERT mudarem, `tools\validar_colunas.ps1` (não muda aqui — sem novos INSERT em lc_sistemas).

---

### Task 1: Flag `gerarLcWeb` e caminhos de saída no MigracaoConfig

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/config/MigracaoConfig.java`

**Interfaces:**
- Produces: `boolean isGerarLcWeb()` / `void setGerarLcWeb(boolean)`; `String getXmlOutputPath()/setXmlOutputPath(String)`; `String getRarOutputPath()/setRarOutputPath(String)`.

- [ ] **Step 1: Adicionar campos + getters/setters** (ao lado dos demais campos privados, seguindo o padrão do arquivo)

```java
// ── Saída LC WEB (opcional, additive) ──
private boolean gerarLcWeb   = false;
private String  xmlOutputPath = "";
private String  rarOutputPath = "";
```
E no bloco de getters/setters:
```java
public boolean isGerarLcWeb()             { return gerarLcWeb; }
public void    setGerarLcWeb(boolean v)   { this.gerarLcWeb = v; }
public String  getXmlOutputPath()         { return xmlOutputPath; }
public void    setXmlOutputPath(String v) { this.xmlOutputPath = v; }
public String  getRarOutputPath()         { return rarOutputPath; }
public void    setRarOutputPath(String v) { this.rarOutputPath = v; }
```

- [ ] **Step 2: Compilar** — `& .\build.bat`; esperado: `BUILD CONCLUIDO COM SUCESSO!` e nenhuma linha `error:`.

- [ ] **Step 3: Commit** (se repo git) — `feat(worker): flag gerarLcWeb e caminhos de saída LC WEB no MigracaoConfig`

---

### Task 2: Ler `gerarLcWeb` do request (MultipartData + buildConfig)

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java` (classe interna `MultipartData`; método `buildConfig` ~1204; leitura de campos de form no parser multipart)

**Interfaces:**
- Consumes: `MigracaoConfig.setGerarLcWeb(boolean)` (Task 1).
- Produces: `MultipartData.gerarLcWeb` (boolean, default false).

- [ ] **Step 1: Adicionar campo em MultipartData** — junto de `uf`, `cidade`, `regime`, `cnpjDestino`:

```java
boolean gerarLcWeb = false;
```

- [ ] **Step 2: Popular o campo no parser multipart** — no ponto onde os outros campos de texto do form são lidos (mesmo bloco que preenche `data.uf`/`data.regime`/`data.cnpjDestino`), adicionar:

```java
// aceita "true"/"1"/"on" (checkbox do portal)
if ("gerarLcWeb".equals(fieldName)) {
    String v = fieldValue == null ? "" : fieldValue.trim().toLowerCase();
    data.gerarLcWeb = v.equals("true") || v.equals("1") || v.equals("on");
}
```
> Nota p/ o implementador: localizar o switch/if de `fieldName` que já trata `uf`,`cidade`,`regime`,`cnpjDestino` e adicionar o ramo acima no mesmo estilo.

- [ ] **Step 3: Passar para o config em buildConfig** — logo após `c.setRegimeTributario(regime);` (~linha 1274):

```java
c.setGerarLcWeb(data.gerarLcWeb);
```

- [ ] **Step 4: Compilar** — `& .\build.bat`; esperado sucesso, sem `error:`.

- [ ] **Step 5: Commit** — `feat(worker): parse gerarLcWeb do request multipart`

---

### Task 3: `XmlFileWriter` — núcleo genérico (dumper por metadata)

**Files:**
- Create: `worker-java/src/br/com/lcsistemas/syspdv/sql/XmlFileWriter.java`
- Create (teste headless): `worker-java/src/br/com/lcsistemas/syspdv/sql/XmlFileWriterSmoke.java`

**Interfaces:**
- Consumes: conexão H2 destino (`java.sql.Connection`), `MigracaoConfig`.
- Produces: `new XmlFileWriter(Path out, MigracaoConfig cfg)`; `void writeFromConnection(Connection h2)`; registro de seções `SectionSpec` (usado nas Tasks 4-6).

- [ ] **Step 1: Definir a espinha do writer** — declaração, cabeçalho XML, `<Tabelas>`, `<timezone>`, iteração de seções na ORDEM da amostra, footer.

```java
package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/** Serializa lc_sistemas (H2) no formato XML do LC WEB. Additive: só roda se gerarLcWeb. */
public class XmlFileWriter {
    private static final Charset ISO = Charset.forName("ISO-8859-1");
    // Ordem EXATA das seções conforme a amostra:
    private static final String[][] SECOES = {
        // {wrapper, registro, tabelaH2 (ou "" p/ referência/estático)}
        {"Categorias","categoria","categoria"},
        {"Subcategorias","subcategoria","subcategoria"},
        {"Fabricantes","fabricante","fabricante"},
        {"Unidades","unidade","unidade"},
        {"Fornecedores","fornecedor","fornecedor"},
        {"NCMs","ncm","ncm"},
        {"CESTs","cest","cest"},
        {"CFOPs","cfop","cfop"},
        {"CSTs","cst","cst"},
        {"GruposTributacao","grupoTributacao","grupotributacao"},
        {"Produtos","produto","produto"},
        {"EstoqueSaldo","estoqueSaldo","estoquesaldo"},
        {"Cliente","cliente","cliente"},
        {"LocalEstoque","localEstoque","localestoque"},
        {"Empresa","empresa","empresa"},
        {"Pagamento","pagameno","pagamento"},   // typo real "pagameno" preservado (EstruturaExportacao.java)
        {"Receber","receber","receber"},        // LC WEB inclui financeiro (podeFinanceiro=true)
        {"Pagar","pagar","pagar"},
    };

    private final Path out;
    private final MigracaoConfig cfg;
    public XmlFileWriter(Path out, MigracaoConfig cfg) { this.out = out; this.cfg = cfg; }

    public void writeFromConnection(Connection h2) throws IOException, SQLException {
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(out.toFile()), ISO))) {
            w.write("<?xml version=\"1.0\" encoding=\"ISO-8859-1\" standalone=\"yes\"?>\n");
            w.write("<Tabelas>\n");
            w.write("    <timezone>America/Sao_Paulo</timezone>\n");
            for (String[] s : SECOES) writeSecao(w, h2, s[0], s[1], s[2]);
            w.write("</Tabelas>\n");
        }
    }

    /** Genérico: SELECT * da tabela; para cada linha emite <registro> com colunas em ordem alfabética. */
    private void writeSecao(BufferedWriter w, Connection h2, String wrapper, String registro, String tabela)
            throws IOException, SQLException {
        w.write("    <" + wrapper + ">\n");
        if (!tabela.isEmpty()) {
            String sql = "SELECT * FROM lc_sistemas." + tabela;
            try (Statement st = h2.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                ResultSetMetaData md = rs.getMetaData();
                List<String> cols = new ArrayList<>();
                for (int i = 1; i <= md.getColumnCount(); i++) cols.add(md.getColumnLabel(i).toLowerCase());
                Collections.sort(cols);
                while (rs.next()) {
                    w.write("        <" + registro + ">\n");
                    for (String c : cols) {
                        w.write("            <" + c + ">" + esc(fmt(rs, c)) + "</" + c + ">\n");
                    }
                    w.write("        </" + registro + ">\n");
                }
            }
        }
        w.write("    </" + wrapper + ">\n");
    }

    /** Formata o valor conforme o tipo (datetime/date/decimal/inteiro/string). */
    private static String fmt(ResultSet rs, String col) throws SQLException {
        Object v = rs.getObject(col);
        if (v == null) return "";
        if (v instanceof java.sql.Timestamp) return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.S").format((java.util.Date) v);
        if (v instanceof java.sql.Date)      return v.toString();
        if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            if (v instanceof Integer || v instanceof Long || v instanceof Short) return String.valueOf(((Number) v).longValue());
            // decimais: "0.0" style
            if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf(d); // 1.0, 0.0
            return String.valueOf(d);
        }
        return String.valueOf(v);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
}
```
> Observação: este núcleo já produz corretamente as seções cujos nomes de elemento == colunas do `banco_novo` (Categorias, Subcategorias, Fabricantes, Unidades, CESTs, CFOPs, EstoqueSaldo, LocalEstoque). As demais recebem overrides nas Tasks 4-5.

- [ ] **Step 2: Escrever o smoke test headless** — cria um H2 em memória, bootstrap do `banco_novo.sql` (via `SqlFileRunner`), insere 1 categoria, roda o writer, e confere que o XML contém `<Categorias>` e `<categoria>` com os campos em ordem alfabética.

```java
package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.nio.file.*;
import java.sql.*;

public class XmlFileWriterSmoke {
    public static void main(String[] a) throws Exception {
        String url = "jdbc:h2:mem:xmlsmoke;MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
            c.createStatement().execute(
                "INSERT INTO lc_sistemas.categoria(id,nome,comissao,pode_gourmet,datahora_alteracao,ativo) " +
                "VALUES (99,'TESTE',0.0,'SIM','2026-01-01 00:00:00',1)");
            Path out = Files.createTempFile("exportacaoTabelas", ".xml");
            new XmlFileWriter(out, new MigracaoConfig()).writeFromConnection(c);
            String xml = new String(Files.readAllBytes(out), "ISO-8859-1");
            boolean ok = xml.contains("<Categorias>") && xml.contains("<categoria>")
                && xml.indexOf("<ativo>") < xml.indexOf("<comissao>"); // ordem alfabética
            System.out.println(ok ? "SMOKE OK" : "SMOKE FALHOU");
            System.out.println(xml.substring(0, Math.min(600, xml.length())));
        }
    }
}
```

- [ ] **Step 3: Rodar o smoke** — compilar (`& .\build.bat`) e executar:
```bash
java -cp "bin;lib/*" br.com.lcsistemas.syspdv.sql.XmlFileWriterSmoke
```
Esperado: `SMOKE OK` e um trecho de XML com `<Categorias>/<categoria>`.

- [ ] **Step 4: Commit** — `feat(worker): XmlFileWriter núcleo genérico + smoke test`

---

### Task 4: Overrides por seção (renome / extra / typo / empresa-CNPJ)

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/sql/XmlFileWriter.java`

**Interfaces:**
- Consumes: núcleo da Task 3.
- Produces: mecanismo de override `Map<String,String> renome` por seção; hook `extrasDaLinha(...)`; seção Empresa via CNPJ do config.

- [ ] **Step 1: Escrever o teste (diff parcial)** — estender o smoke: inserir 1 cst e verificar que o XML emite `<codigo_tributario>` (renome) e NÃO `<codigotributario>`.

```java
// no XmlFileWriterSmoke.main, após bootstrap:
c.createStatement().execute("DELETE FROM lc_sistemas.cst");
c.createStatement().execute(
    "INSERT INTO lc_sistemas.cst(id,codigotributario,codigofiscal,descricao,icms,tabela,pode_nfe,pode_cte,ativo) " +
    "VALUES (1,'00','0','Tributada',0.0,'A','SIM','NAO',1)");
// ...gerar xml...
boolean cstOk = xml.contains("<codigo_tributario>00</codigo_tributario>") && !xml.contains("<codigotributario>");
System.out.println(cstOk ? "CST RENOME OK" : "CST RENOME FALHOU");
```

- [ ] **Step 2: Rodar — falha esperada** — `CST RENOME FALHOU` (ainda emite o nome da coluna cru).

- [ ] **Step 3: Implementar overrides de nome** — adicionar mapa por seção e aplicar no `writeSecao`:

```java
// renome de coluna → elemento, por tabela
private static final Map<String, Map<String,String>> RENOME = new HashMap<>();
static {
    Map<String,String> cst = new HashMap<>();
    cst.put("codigotributario","codigo_tributario");
    cst.put("codigofiscal","codigo_fiscal");
    RENOME.put("cst", cst);
}
private static String nomeEl(String tabela, String col) {
    Map<String,String> m = RENOME.get(tabela);
    return (m != null && m.containsKey(col)) ? m.get(col) : col;
}
```
No loop de colunas do `writeSecao`, ao computar a ordem alfabética usar o NOME DE ELEMENTO final:
```java
// substituir a montagem de 'cols' por pares (elemento, coluna) e ordenar por elemento:
List<String[]> campos = new ArrayList<>(); // [elemento, coluna]
for (int i = 1; i <= md.getColumnCount(); i++) {
    String col = md.getColumnLabel(i).toLowerCase();
    campos.add(new String[]{ nomeEl(tabela, col), col });
}
campos.sort((x,y) -> x[0].compareTo(y[0]));
// ...e no while: for (String[] f : campos) emitir <f[0]>fmt(rs,f[1])</f[0]>
// + extras (Step 4) intercalados na ordem alfabética.
```

- [ ] **Step 4: Empresa via CNPJ do config + campos extras estáticos** — a seção `Empresa` na amostra vem vazia, mas o CNPJ do site deve ir ao XML. Emitir `empresa` com o CNPJ do config quando presente:

```java
// caso especial no writeSecao quando wrapper.equals("Empresa"):
if (wrapper.equals("Empresa")) {
    w.write("        <empresa>\n");
    String cnpj = cfg.getCnpjDestino() != null && !cfg.getCnpjDestino().isEmpty()
        ? cfg.getCnpjDestino() : cfg.getEmpresaCnpj();
    w.write("            <cnpj>" + esc(cnpj) + "</cnpj>\n");
    w.write("        </empresa>\n");
    w.write("    </Empresa>\n");
    return;
}
```
> Nota: o nome exato do subelemento de CNPJ dentro de `<empresa>` deve ser confirmado contra o importador; a amostra veio vazia. Marcar como PENDÊNCIA de confirmação (ver Task 9 / código LC ERP). Enquanto isso, `<cnpj>` é o palpite documentado.

- [ ] **Step 5: Rodar — passa** — `CST RENOME OK`. Rodar smoke completo, `SMOKE OK`.

- [ ] **Step 6: Commit** — `feat(worker): overrides de nome/typo/empresa no XmlFileWriter`

---

### Task 5: Campos derivados (join) e objetos aninhados — dirigido pelo diff

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/sql/XmlFileWriter.java`
- Create (harness de diff): `scripts/diff_lcweb_xml.sh` (ou `.ps1`) no projeto

**Interfaces:**
- Consumes: writer das Tasks 3-4; conexão H2 (para joins com `cidades`/`estados`).
- Produces: `extrasDaLinha(tabela, rs, h2)` → lista de elementos extras (derivados/aninhados) já formatados, inseridos na ordem alfabética junto às colunas.

- [ ] **Step 1: Harness de diff (o teste de fidelidade)** — normaliza timestamps e ordena linhas por `<id>` dentro de cada seção, depois compara nosso XML com a amostra.

```bash
#!/usr/bin/env bash
# scripts/diff_lcweb_xml.sh  <nosso.xml>  <amostra.xml>
norm() { sed -E 's#<datahora[^>]*>[^<]*#<datahora>X#g; s#<timezone>[^<]*#<timezone>X#g' "$1"; }
diff <(norm "$1") <(norm "$2") | head -120
```

- [ ] **Step 2: Gerar nosso XML da PRODO Super Car** — rodar a migração PRODO com o `.FDB` da Super Car e `gerarLcWeb=true` (após Tasks 7-8) OU, para isolar agora, um main que carrega o `.sql` da amostra num H2 e roda o `XmlFileWriter`. Rodar o diff contra `exportacaoTabelas.xml` da amostra. Esperado: DIVERGÊNCIAS (derivados/aninhados faltando).

- [ ] **Step 3: Implementar derivados de fornecedor/cliente** — `cidade_codigocidade` e `estado_iduf` via join:

```java
// carregado 1x no writeFromConnection: id_cidade → codigocidade(IBGE), id_estado → iduf
private Map<Integer,String> cidadeIbge = new HashMap<>();
private Map<Integer,String> estadoIduf = new HashMap<>();
private void carregarRefs(Connection h2) throws SQLException {
    try (Statement st=h2.createStatement(); ResultSet r=st.executeQuery("SELECT id,codigocidade FROM lc_sistemas.cidades")) {
        while (r.next()) cidadeIbge.put(r.getInt(1), r.getString(2));
    }
    try (Statement st=h2.createStatement(); ResultSet r=st.executeQuery("SELECT id,iduf FROM lc_sistemas.estados")) {
        while (r.next()) estadoIduf.put(r.getInt(1), r.getString(2));
    }
}
```
E em `extrasDaLinha("fornecedor", rs, h2)` retornar `cidade_codigocidade` = `cidadeIbge.get(rs.getInt("id_cidade"))`, `estado_iduf` = `estadoIduf.get(rs.getInt("id_estado"))`, etc. (nomes/valores confirmados pelo diff).

- [ ] **Step 3b: Transforms de produto do LC WEB (autoritativo — `IEArquivo.exportar`)** — aplicar ao emitir cada `produto`: `nome` sem acentos; e, quando `pode_balanca == "S"`, `codigo` sem zeros à esquerda. Adicionar helpers no `XmlFileWriter`:

```java
static String removerAcentos(String s) {
    if (s == null) return "";
    String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD);
    return n.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
}
static String removeZeroEsquerda(String s) {
    if (s == null) return "";
    String t = s.replaceFirst("^0+", "");
    return t.isEmpty() ? "0" : t;
}
```
No caminho de emissão de `produto` (override da seção), computar `nome`/`codigo` transformados ANTES de escrever os elementos. `timezone` já sai como `America/Sao_Paulo` (Task 3). Confirmar o resultado pelo diff contra a amostra (a Super Car tem produtos de balança → dá pra validar o `removeZeroEsquerda`).

- [ ] **Step 4: Implementar objetos aninhados guiado pelo diff** — para `produto` (`<categoria>/<categoriaSub>/<cest>/<fabricante>/<fornecedor>`), `cliente` (`<cidade>/<estado>/<vendedor>`), `grupoTributacao` (`<cest>/<cfop>`) e `pagameno` (`<contaMovimento>`): emitir os blocos aninhados conforme a amostra. **Processo:** rodar o diff (Step 1), pegar o primeiro bloco divergente, implementar o aninhado correspondente, repetir até o diff zerar. Cada aninhado lê os dados do H2 (a própria linha + joins pelas FKs).
  > Este passo é iterativo por design: a amostra é o oráculo. Adicionar um aninhado por vez, rodando o diff a cada mudança, até divergência estrutural = 0.

- [ ] **Step 5: Diff limpo** — `scripts/diff_lcweb_xml.sh nosso.xml amostra.xml` sem divergência estrutural (só timestamps/ordem já normalizados).

- [ ] **Step 6: Commit** — `feat(worker): derivados e aninhados do XML LC WEB (diff-limpo vs amostra)`

---

### Task 6: Tabelas de referência (H2 completo ou snapshot)

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/sql/XmlFileWriter.java`
- Create (se necessário): `worker-java/src/br/com/lcsistemas/syspdv/resource/lcweb_ref_snapshot.xml`

**Interfaces:**
- Consumes: writer; H2.
- Produces: seções CFOPs/CSTs/Pagamento/LocalEstoque completas.

- [ ] **Step 1: Verificar cobertura no H2** — após bootstrap, contar linhas:
```bash
# via um main ou consulta: SELECT count(*) FROM lc_sistemas.cfop / cst / pagamento
```
Esperado da amostra: cfop=615, cst=23, pagamento≥1. Registrar contagens reais.

- [ ] **Step 2a (se H2 já tem tudo):** nenhuma mudança — o dumper genérico já emite. Pular para Step 3.

- [ ] **Step 2b (se faltar):** extrair as seções `<CFOPs>`, `<CSTs>`, `<Pagamento>` da amostra para `lcweb_ref_snapshot.xml` e, no writer, quando a tabela de referência estiver incompleta no H2, copiar o bloco correspondente do snapshot em vez de gerar do H2.

```java
// pseudo: if (isReferencia(wrapper) && h2Count(tabela) < esperado) copiarBlocoSnapshot(w, wrapper);
```

- [ ] **Step 3: Diff** — rodar o harness; seções de referência batem com a amostra.

- [ ] **Step 4: Commit** — `feat(worker): seções de referência do XML (H2/snapshot)`

---

### Task 7: `ArquivoEmpacotador` — zip (Java) + rar (Rar.exe, fallback zip)

**Files:**
- Create: `worker-java/src/br/com/lcsistemas/syspdv/sql/ArquivoEmpacotador.java`

**Interfaces:**
- Produces: `static Path zipar(Path arquivoXml, Path zipOut)`; `static Path empacotarRar(Path sql, Path zip, Path rarOut)` (usa `Rar.exe`; se ausente, gera `.zip` externo e retorna esse caminho).

- [ ] **Step 1: Escrever teste headless** — cria 2 arquivos dummy, chama `zipar` e `empacotarRar`, confere que o arquivo de saída existe e (se rar) tem assinatura `Rar!`.

```java
// ArquivoEmpacotadorSmoke: cria a.sql e b.xml, zipa b.xml, empacota, imprime OK + tamanho.
```

- [ ] **Step 2: Rodar — falha** (classe não existe).

- [ ] **Step 3: Implementar** —

```java
package br.com.lcsistemas.syspdv.sql;

import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

public class ArquivoEmpacotador {
    /** Compacta um único arquivo em .zip (nome interno = nome do arquivo). */
    public static Path zipar(Path arquivo, Path zipOut) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipOut.toFile()))) {
            zos.putNextEntry(new ZipEntry(arquivo.getFileName().toString()));
            Files.copy(arquivo, zos);
            zos.closeEntry();
        }
        return zipOut;
    }

    /** Empacota .sql + .zip num .rar via Rar.exe do WinRAR. Fallback: .zip externo. */
    public static Path empacotarRar(Path sql, Path zip, Path rarOut) throws IOException, InterruptedException {
        Path rarExe = localizarRarExe();
        if (rarExe == null) {
            Path zipExt = rarOut.resolveSibling(rarOut.getFileName().toString().replaceFirst("\\.rar$", ".zip"));
            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipExt.toFile()))) {
                for (Path p : new Path[]{sql, zip}) {
                    zos.putNextEntry(new ZipEntry(p.getFileName().toString()));
                    Files.copy(p, zos); zos.closeEntry();
                }
            }
            return zipExt; // fallback
        }
        // rar a -ep (sem paths) <rarOut> <sql> <zip>
        Process pr = new ProcessBuilder(rarExe.toString(), "a", "-ep", "-y",
                rarOut.toString(), sql.toString(), zip.toString())
                .redirectErrorStream(true).start();
        drena(pr.getInputStream());
        int code = pr.waitFor();
        if (code != 0 || !Files.exists(rarOut)) throw new IOException("Rar.exe falhou (exit " + code + ")");
        return rarOut;
    }

    private static Path localizarRarExe() {
        String env = System.getenv("RAR_EXE");
        String[] cands = { env, "C:/Program Files/WinRAR/Rar.exe", "C:/Program Files (x86)/WinRAR/Rar.exe", "rar" };
        for (String c : cands) if (c != null && (c.equals("rar") || Files.exists(Paths.get(c)))) {
            if (c.equals("rar") || Files.exists(Paths.get(c))) return Paths.get(c);
        }
        return null;
    }
    private static void drena(InputStream in) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in))) { while (r.readLine()!=null){} }
    }
}
```

- [ ] **Step 4: Rodar teste — passa** (arquivo gerado, assinatura `Rar!` se WinRAR presente).

- [ ] **Step 5: Commit** — `feat(worker): ArquivoEmpacotador (zip + rar com fallback)`

---

### Task 8: Disparar XML→zip→rar no fim da migração (MigracaoEngine)

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/engine/MigracaoEngine.java` (~linha 374, após `sqlWriter.writeFromConnection(...)`)

**Interfaces:**
- Consumes: `MigracaoConfig.isGerarLcWeb()`, `XmlFileWriter`, `ArquivoEmpacotador`.
- Produces: escreve `config.getXmlOutputPath()`, gera zip e rar em `config.getRarOutputPath()`.

- [ ] **Step 1: Adicionar ramo additive após a escrita do .sql** — envolto em try/catch que NÃO derruba a migração (o .sql já está pronto):

```java
if (config.isGerarLcWeb()) {
    try {
        java.nio.file.Path xml = java.nio.file.Paths.get(config.getXmlOutputPath());
        new br.com.lcsistemas.syspdv.sql.XmlFileWriter(xml, config).writeFromConnection(destinoConn);
        java.nio.file.Path zip = xml.resolveSibling("exportacaoTabelas.zip");
        br.com.lcsistemas.syspdv.sql.ArquivoEmpacotador.zipar(xml, zip);
        java.nio.file.Path sql = java.nio.file.Paths.get(config.getSqlOutputPath());
        java.nio.file.Path rar = java.nio.file.Paths.get(config.getRarOutputPath());
        java.nio.file.Path entregue = br.com.lcsistemas.syspdv.sql.ArquivoEmpacotador.empacotarRar(sql, zip, rar);
        config.setRarOutputPath(entregue.toString()); // pode virar .zip no fallback
        log("[LC WEB] Pacote gerado: " + entregue.getFileName());
    } catch (Exception e) {
        log("[LC WEB] AVISO: falha ao gerar XML/pacote LC WEB (o .sql padrão está OK): " + e.getMessage());
    }
}
```
> `log(...)` = método de log já usado na engine (usar o mesmo canal do listener).

- [ ] **Step 2: Compilar** — `& .\build.bat`; sucesso, sem `error:`.

- [ ] **Step 3: Commit** — `feat(worker): gerar pacote LC WEB (.rar) ao fim da migração quando marcado`

---

### Task 9: Definir caminhos de saída + download do .rar (AppWorker)

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java` (`executarMigracaoBloqueante` ~1012; `JobState`; `DownloadHandler` ~720; rota de download)

**Interfaces:**
- Consumes: `config.isGerarLcWeb()`, `config.getRarOutputPath()`.
- Produces: `JobState.rarPath` (Path); download serve o `.rar` quando presente.

- [ ] **Step 1: Definir os caminhos ao montar o job** — logo após `config.setSqlOutputPath(sqlOut.toString());` (~1013):

```java
if (config.isGerarLcWeb()) {
    config.setXmlOutputPath(job.tmpDir.resolve("exportacaoTabelas.xml").toString());
    config.setRarOutputPath(job.tmpDir.resolve("MIGRACAO_" + sistema.toUpperCase() + ".rar").toString());
}
```

- [ ] **Step 2: Capturar o pacote no sucesso** — no `onConcluido(ok,...)`, quando `ok` e `gerarLcWeb`, guardar o caminho entregue:

```java
if (ok && config.isGerarLcWeb()) {
    String rp = config.getRarOutputPath();
    if (rp != null && !rp.isEmpty() && java.nio.file.Files.exists(java.nio.file.Paths.get(rp)))
        job.rarPath = java.nio.file.Paths.get(rp);
}
```
E adicionar o campo em `JobState`: `java.nio.file.Path rarPath;`

- [ ] **Step 3: Servir o .rar no DownloadHandler** — additive: se `job.rarPath` existir, servir ele; senão comportamento atual (.sql):

```java
if (job != null && job.rarPath != null && Files.exists(job.rarPath)) {
    byte[] bytes = Files.readAllBytes(job.rarPath);
    String fn = job.rarPath.getFileName().toString();
    ex.getResponseHeaders().add("Content-Type", "application/octet-stream");
    ex.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"" + fn + "\"");
    ex.sendResponseHeaders(200, bytes.length);
    try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    return;
}
// ...abaixo, o bloco atual do .sql permanece intacto...
```

- [ ] **Step 4: Compilar** — `& .\build.bat`; sucesso.

- [ ] **Step 5: Commit** — `feat(worker): saída .rar LC WEB no job e no download`

---

### Task 10: Checkbox "LC WEB" no portal

**Files:**
- Modify: `migrador-web-local/portal/src/app/page.tsx` (form de migração + envio multipart + download)

**Interfaces:**
- Consumes: endpoint atual de processamento (adiciona campo `gerarLcWeb`).
- Produces: campo de form `gerarLcWeb`; nome de arquivo de download conforme header do servidor.

- [ ] **Step 1: Estado do checkbox** — adicionar `const [gerarLcWeb, setGerarLcWeb] = useState(false);` junto aos outros estados do form.

- [ ] **Step 2: UI do checkbox** — perto dos campos de UF/regime/CNPJ:

```tsx
<label className="flex items-center gap-2">
  <input type="checkbox" checked={gerarLcWeb} onChange={(e) => setGerarLcWeb(e.target.checked)} />
  Gerar também LC WEB (.rar com .sql + .zip)
</label>
```

- [ ] **Step 3: Enviar no FormData** — onde os outros campos são anexados ao envio multipart:

```tsx
formData.append("gerarLcWeb", gerarLcWeb ? "true" : "false");
```

- [ ] **Step 4: Download** — garantir que o nome do arquivo baixado respeite o header `Content-Disposition` do servidor (já será `.rar`/`.zip` quando aplicável). Se o portal fixa o nome hoje, ler do header.

- [ ] **Step 5: Rodar o portal** — `preview_start` (ou `npm run dev`) e conferir que o checkbox aparece e o envio inclui o campo (network tab). Sem checkbox marcado → fluxo idêntico ao atual.

- [ ] **Step 6: Commit** — `feat(portal): checkbox LC WEB + envio gerarLcWeb`

---

### Task 11: Aceite end-to-end — diff PRODO Super Car

**Files:**
- Usa: `scripts/diff_lcweb_xml.sh`; amostra em scratchpad; `.FDB` da PRODO Super Car.

- [ ] **Step 1: Rodar a migração real** — reiniciar o worker; no portal, sistema PRODO, enviar o `.FDB` da Super Car, marcar LC WEB, UF/regime/CNPJ como o cliente. Baixar o `.rar`.

- [ ] **Step 2: Extrair e comparar** — extrair o `.rar`, o `.zip` interno, e rodar:
```bash
scripts/diff_lcweb_xml.sh <extraido>/exportacaoTabelas.xml <amostra>/exportacaoTabelas.xml
```
Esperado: sem divergência estrutural (timestamps/ordem normalizados). Divergências restantes → punch-list.

- [ ] **Step 3: Conferir estrutura do .rar** — `UnRAR lb pacote.rar` deve listar `TabelasParaImportacao.sql` e `exportacaoTabelas.zip`; e `unzip -l` do zip deve listar `exportacaoTabelas.xml`.

- [ ] **Step 4: Regressão do fluxo atual** — rodar uma migração com LC WEB DESMARCADO e confirmar que a saída é exatamente o `.sql` de antes (nada mudou).

- [ ] **Step 5: Commit/registro** — anotar contagens e pendências; atualizar memória (`reference_lcweb_xml`).

---

## Self-Review (feita)

- **Cobertura da spec:** entrega additive (Tasks 1-2,8-10), XmlFileWriter núcleo+overrides+derivados+aninhados (3-5), referência (6), empacotamento .rar (7), download (9), portal (10), aceite por diff (11), CNPJ do site (Task 4 Step 4). ✔
- **Placeholders:** os pontos genuinamente dependentes da amostra (aninhados exatos, subelemento de CNPJ, cobertura de referência) estão modelados como passos dirigidos pelo diff/contagem — não como "TODO". O diff é o oráculo. ✔
- **Consistência de tipos/nomes:** `isGerarLcWeb/setGerarLcWeb`, `getXmlOutputPath/getRarOutputPath`, `XmlFileWriter.writeFromConnection`, `ArquivoEmpacotador.zipar/empacotarRar`, `JobState.rarPath` usados de forma consistente entre tasks. ✔
- **Risco conhecido:** fidelidade vem de 1 amostra; nomes seguem o modelo Java do LC ERP. Mitigado pelo diff + pendências para quando o código do "exportar p/ LC WEB" chegar.
