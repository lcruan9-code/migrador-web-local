# Resumo numérico da migração — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fazer a migração terminar dizendo quanto migrou, por step, com destaque para os steps que fecharam em zero.

**Architecture:** Uma classe nova e isolada (`ResumoJob`) acumula os números que o listener do `AppWorker` já recebe e hoje descarta. O `JobState` ganha uma referência a ela; o `/api/status` serve um campo `resumo` a mais; o portal desenha esse campo no painel final. Nada é removido, nada é renomeado, nenhuma linha gravada no banco destino muda.

**Tech Stack:** Java 17 (worker, sem framework — `com.sun.net.httpserver` + Jackson), Next.js 16.2.4 / React 19.2.4 (portal).

## Global Constraints

- **Java 17.** JDK em `C:\Program Files\Java\jdk-17`. Build por `worker-java\build.bat`.
- **`build.bat` imprime `SUCESSO` mesmo quando falha.** Nunca confiar na última linha — procurar `error:` na saída.
- **Smokes são descobertos por nome.** Qualquer `*Smoke.java` sob `worker-java/src` entra no portão do deploy sozinho, sem registro em lista.
- **Não usar `run-tests.bat`** — ele sobrescreve o `worker-java/test-sources.txt` rastreado com caminhos absolutos e quebra o `javac @file`.
- **Aditivo obrigatório.** Campo novo no JSON, linha nova no log, bloco novo na tela. Nenhum campo existente pode ser renomeado, removido ou ter o formato alterado.
- **Nenhuma alteração no que é gravado no banco destino.** Nenhum `INSERT`, `UPDATE` ou `DELETE` é tocado por este plano.
- **Portal: CSS importado é global.** Não criar classes novas — usar estilo inline com as variáveis já definidas em `assistente.css` (`--muted`, `--border`, `--green`, `--amber`, `--text`, `--surface`, `--radius-sm`).
- **Portal: React Compiler trata `set-state-in-effect` como erro.** `setState` só dentro de callbacks (o `setInterval` do poll já é um), nunca no corpo do `useEffect`.
- **Portal: nunca rodar `npm run build` com o `npm run dev` no ar** — corrompe o `.next` e a página volta sem estilo.
- **Comentários em português**, explicando o *porquê* e citando o incidente que motivou a decisão, no padrão do restante do repositório.
- Todos os comandos rodam a partir da raiz do repositório: `C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local`.

---

## File Structure

| Arquivo | Responsabilidade |
|---|---|
| `worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJob.java` | **Criar.** Acumula o que cada step fez e deriva o rótulo legível. Única responsabilidade; sem dependência de HTTP, JDBC ou do engine. |
| `worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJobSmoke.java` | **Criar.** Fixa ordem, soma, preservação do zero e derivação de rótulo. |
| `worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java` | **Modificar** em 3 pontos: campo no `JobState` (~2471), registro em `onStepConcluido` (~1660), campo no `StatusHandler` (~623). |
| `worker-java/src/br/com/lcsistemas/syspdv/engine/MigracaoEngine.java` | **Modificar** o bloco de resumo final (~438-441) para imprimir os números que já percorre. |
| `portal/src/app/_assistente/AssistenteMigracao.tsx` | **Modificar** em 4 pontos: tipo + estado (~190), leitura no poll (~306), limpeza no `reiniciar` (~656), bloco novo no painel final (~1297). |

`ResumoJob` nasce em pacote próprio (`job`), fora do `AppWorker`, deliberadamente: o `AppWorker` tem 2.749 linhas e a regra do projeto é que coisa nova nasça fora dele — o pacote `relatorio` foi criado assim. O pacote `job` passa a ser o lugar de tudo que descreve um job em execução.

---

### Task 1: `ResumoJob` — a classe que acumula

Classe pura, sem dependências. Testável isoladamente, sem servidor e sem banco.

**Files:**
- Create: `worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJob.java`
- Test: `worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJobSmoke.java`

**Interfaces:**
- Consumes: nada.
- Produces:
  - `class ResumoJob` com `void registrar(String step, int inseridos, int ignorados, int erros)`, `List<ResumoJob.Linha> linhas()`, `boolean vazio()`, `int totalInseridos()`, `static String rotuloDe(String nomeStep)`
  - `class ResumoJob.Linha` com os campos públicos finais `String step`, `String rotulo`, `int inseridos`, `int ignorados`, `int erros`

- [ ] **Step 1: Escrever o smoke que falha**

O smoke é a ferramenta certa aqui (e não JUnit): o portão do deploy roda smokes por descoberta de nome, então este teste entra no CI sozinho, e o runner de JUnit do projeto está quebrado.

Criar `worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJobSmoke.java`:

```java
package br.com.lcsistemas.syspdv.job;

import java.util.List;

/**
 * Fixa o resumo do job: ordem de execução, soma, rótulo — e, acima de tudo, que
 * step com zero CONTINUA aparecendo.
 *
 * <p>Esse último caso é o motivo de a classe existir. Até 11/09/2026 um step que
 * fechava em zero era indistinguível de um step que deu certo, e foi assim que
 * passaram 14.269 códigos de barras descartados em silêncio e o CFOP errado do
 * Clipp. Se alguém um dia "limpar" o resumo filtrando os zeros, este teste quebra.
 */
public class ResumoJobSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        aOrdemEOsNumeros();
        oZeroContinuaNaLista();
        stepRepetidoSobrescreve();
        osRotulos();

        System.out.println(falhas == 0 ? "\nSMOKE OK — resumo do job conforme.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void aOrdemEOsNumeros() {
        System.out.println("=== ordem e soma ===");
        ResumoJob r = new ResumoJob();
        check(r.vazio(), "resumo novo comeca vazio");

        r.registrar("NcmStep", 1297, 3, 0);
        r.registrar("ProdutoStep", 85053, 120, 0);
        r.registrar("ClienteStep", 2587, 1, 0);

        List<ResumoJob.Linha> l = r.linhas();
        check(!r.vazio(), "depois de registrar, nao esta vazio");
        check(l.size() == 3, "3 steps registrados -> 3 linhas (deu " + l.size() + ")");
        check("NcmStep".equals(l.get(0).step),     "a ordem e a de execucao: 1o NcmStep");
        check("ProdutoStep".equals(l.get(1).step), "2o ProdutoStep");
        check("ClienteStep".equals(l.get(2).step), "3o ClienteStep");
        check(l.get(1).inseridos == 85053, "ProdutoStep guardou 85053 inseridos");
        check(l.get(1).ignorados == 120,   "ProdutoStep guardou 120 ignorados");
        check(l.get(0).erros == 0,         "NcmStep guardou 0 erros");
        check(r.totalInseridos() == 1297 + 85053 + 2587,
              "total = 88937 (deu " + r.totalInseridos() + ")");
    }

    private static void oZeroContinuaNaLista() {
        System.out.println("\n=== o zero nao pode sumir ===");
        ResumoJob r = new ResumoJob();
        r.registrar("ProdutoStep", 85053, 0, 0);
        r.registrar("CestStep", 0, 0, 0);          // a origem nao tinha CEST
        r.registrar("CfopStep", 0, 4312, 0);       // leu 4312 e descartou tudo

        List<ResumoJob.Linha> l = r.linhas();
        check(l.size() == 3, "os 3 steps aparecem, inclusive os zerados (deu " + l.size() + ")");
        check(l.get(1).inseridos == 0, "CestStep aparece com 0, nao sumiu");
        check(l.get(2).inseridos == 0 && l.get(2).ignorados == 4312,
              "CfopStep aparece com 0 inseridos e 4312 ignorados");
        check(r.totalInseridos() == 85053, "zero nao atrapalha a soma");
    }

    private static void stepRepetidoSobrescreve() {
        System.out.println("\n=== step registrado duas vezes ===");
        ResumoJob r = new ResumoJob();
        r.registrar("ProdutoStep", 10, 0, 0);
        r.registrar("ProdutoStep", 85053, 120, 0);
        check(r.linhas().size() == 1, "continua uma linha so (deu " + r.linhas().size() + ")");
        check(r.linhas().get(0).inseridos == 85053, "vale o ultimo valor registrado");
    }

    private static void osRotulos() {
        System.out.println("\n=== rotulo derivado do nome da classe ===");
        check("Produto".equals(ResumoJob.rotuloDe("ProdutoStep")),   "ProdutoStep -> Produto");
        check("Ncm".equals(ResumoJob.rotuloDe("NcmStep")),           "NcmStep -> Ncm");
        check("Cplus Receber".equals(ResumoJob.rotuloDe("CplusReceberStep")),
              "CplusReceberStep -> Cplus Receber");
        check("Ajuste Pos Migracao".equals(ResumoJob.rotuloDe("AjustePosMigracaoStep")),
              "AjustePosMigracaoStep -> Ajuste Pos Migracao");
        check("NCM".equals(ResumoJob.rotuloDe("NCMStep")), "sigla em caixa alta nao vira N C M");
        check("Conferencia".equals(ResumoJob.rotuloDe("Conferencia")),
              "nome sem sufixo Step passa inteiro");
        check("".equals(ResumoJob.rotuloDe(null)), "nulo vira string vazia, nao estoura");
        check("".equals(ResumoJob.rotuloDe("   ")), "so espaco vira string vazia");
        check("Step".equals(ResumoJob.rotuloDe("Step")), "o nome ser exatamente Step nao some");
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}
```

- [ ] **Step 2: Rodar o smoke para confirmar que falha**

Compilar e rodar. Esperado: **falha de compilação**, porque `ResumoJob` ainda não existe.

```bash
cd worker-java && ./build.bat 2>&1 | grep -i "error:" | head -20
```

Esperado: pelo menos uma linha contendo `error: package br.com.lcsistemas.syspdv.job does not exist` ou `cannot find symbol ... ResumoJob`.

- [ ] **Step 3: Escrever a implementação mínima**

Criar `worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJob.java`:

```java
package br.com.lcsistemas.syspdv.job;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O que um job migrou, step a step — para ser mostrado ao operador no fim.
 *
 * <p><b>Por que existe.</b> Até 11/09/2026 esses números já eram calculados e jogados
 * fora: o listener do AppWorker recebia {@code ins}, {@code ign} e {@code err} e só os
 * concatenava numa linha de log que ninguém somava, e o resumo final do MigracaoEngine
 * imprimia apenas "OK" ao lado de cada step. A tela terminava com "Migração concluída!"
 * e nenhum número, então o operador só descobria um step vazio depois, no cliente. Foi
 * assim que passaram 14.269 códigos de barras descartados em silêncio (SYSPDV) e o CFOP
 * fiscalmente errado em 4 de 5 produtos (Clipp).
 *
 * <p>Esta classe não calcula nada novo — ela guarda o que já era calculado.
 *
 * <p><b>Concorrência.</b> Os steps escrevem pela thread do job e o {@code /api/status} lê
 * pela thread do HTTP. Todo acesso é sincronizado no próprio mapa, no mesmo padrão de
 * {@code JobState.logs}.
 */
public class ResumoJob {

    /** Uma linha do resumo: o que aquele step fez. */
    public static class Linha {
        /** Nome da classe do step, como o engine reporta: {@code "ProdutoStep"}. */
        public final String step;
        /** Nome legível derivado do anterior: {@code "Produto"}. */
        public final String rotulo;
        public final int inseridos;
        public final int ignorados;
        public final int erros;

        Linha(String step, String rotulo, int inseridos, int ignorados, int erros) {
            this.step      = step;
            this.rotulo    = rotulo;
            this.inseridos = inseridos;
            this.ignorados = ignorados;
            this.erros     = erros;
        }
    }

    /** step → linha. LinkedHashMap porque a ordem do resumo é a ordem de execução. */
    private final Map<String, Linha> linhas = new LinkedHashMap<String, Linha>();

    /**
     * Registra o que um step fez. Chamado uma vez por step, quando ele termina.
     * Step registrado de novo sobrescreve — vale o último resultado.
     *
     * <p>Zero é registrado como qualquer outro número. Nunca filtrar: o step que fecha
     * em zero é exatamente o caso que esta classe existe para tornar visível.
     */
    public void registrar(String step, int inseridos, int ignorados, int erros) {
        if (step == null || step.trim().isEmpty()) return;
        String nome = step.trim();
        synchronized (linhas) {
            linhas.put(nome, new Linha(nome, rotuloDe(nome), inseridos, ignorados, erros));
        }
    }

    /** Cópia das linhas, na ordem de execução. */
    public List<Linha> linhas() {
        synchronized (linhas) { return new ArrayList<Linha>(linhas.values()); }
    }

    public boolean vazio() {
        synchronized (linhas) { return linhas.isEmpty(); }
    }

    /** Soma dos inseridos de todos os steps. */
    public int totalInseridos() {
        int total = 0;
        for (Linha l : linhas()) total += l.inseridos;
        return total;
    }

    /**
     * Nome da classe → rótulo legível: {@code "ProdutoStep"} → {@code "Produto"},
     * {@code "AjustePosMigracaoStep"} → {@code "Ajuste Pos Migracao"}.
     *
     * <p>Derivado do nome de propósito. Um dicionário com os 424 steps ficaria
     * desatualizado no primeiro sistema novo, e o step que faltasse apareceria sem
     * rótulo nenhum para o operador.
     *
     * <p>Sequência de maiúsculas é preservada ({@code "NCMStep"} → {@code "NCM"}, não
     * {@code "N C M"}) porque as siglas fiscais aparecem assim nos nomes dos steps.
     */
    public static String rotuloDe(String nomeStep) {
        if (nomeStep == null) return "";
        String s = nomeStep.trim();
        if (s.isEmpty()) return "";
        if (s.endsWith("Step") && s.length() > 4) s = s.substring(0, s.length() - 4);

        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && !Character.isUpperCase(s.charAt(i - 1))) {
                sb.append(' ');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
```

- [ ] **Step 4: Rodar o smoke e confirmar que passa**

```bash
cd worker-java && ./build.bat 2>&1 | grep -ci "error:"
```

Esperado: `0`.

```bash
cd worker-java && "/c/Program Files/Java/jdk-17/bin/java.exe" -cp "bin;lib/*" br.com.lcsistemas.syspdv.job.ResumoJobSmoke
```

Esperado: todas as linhas com `ok`, terminando em `SMOKE OK — resumo do job conforme.` e código de saída 0.

- [ ] **Step 5: Confirmar que nenhum smoke existente quebrou**

```bash
cd worker-java && for c in $(find src -name '*Smoke.java' | sed 's|^src/||; s|/|.|g; s|\.java$||'); do "/c/Program Files/Java/jdk-17/bin/java.exe" -cp "bin;lib/*" "$c" > /dev/null 2>&1 && echo "  OK     $c" || echo "  FALHOU $c"; done
```

Esperado: 16 linhas `OK` (os 15 de antes + `ResumoJobSmoke`), nenhuma `FALHOU`.

- [ ] **Step 6: Commit**

```bash
git add worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJob.java worker-java/src/br/com/lcsistemas/syspdv/job/ResumoJobSmoke.java
git commit -m "feat: ResumoJob acumula o que cada step migrou

Os numeros ja existiam e eram descartados: o listener do AppWorker recebia
ins/ign/err e so concatenava numa linha de log, e o resumo final do engine
imprimia apenas OK. Esta classe guarda o que ja era calculado.

Step que fecha em zero continua na lista — e o caso que a classe existe para
tornar visivel (14.269 codigos de barras do SYSPDV, CFOP do Clipp).

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 2: Ligar o resumo ao job e servir no `/api/status`

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java` (3 pontos)

**Interfaces:**
- Consumes: `ResumoJob` da Task 1 — `registrar(String,int,int,int)`, `linhas()`, `vazio()`.
- Produces: campo `resumo` na resposta de `GET /api/status/{jobId}` — array de objetos `{ step: string, rotulo: string, ins: number, ign: number, err: number }`, na ordem de execução. Ausente quando nenhum step terminou ainda. Consumido pela Task 4.

- [ ] **Step 1: Adicionar o campo ao `JobState`**

Em `AppWorker.java`, na classe `JobState` (por volta da linha 2471), localizar:

```java
        final List<String> logs   = new ArrayList<>();
```

Substituir por:

```java
        final List<String> logs   = new ArrayList<>();
        /** O que cada step migrou — servido no /api/status e desenhado no fim pelo portal. */
        final br.com.lcsistemas.syspdv.job.ResumoJob resumo = new br.com.lcsistemas.syspdv.job.ResumoJob();
```

- [ ] **Step 2: Registrar no listener**

Em `AppWorker.java` (por volta da linha 1660), localizar:

```java
                @Override public void onStepConcluido(String nome, int ins, int ign, int err, boolean ok) {
                    job.addLog("[" + nome + "] " + (ok ? "✓" : "✗")
                        + " ins=" + ins + " ign=" + ign + " err=" + err);
                    salvarLogMigracao(job);   // mantém o arquivo do histórico atualizado a cada step
                }
```

Substituir por:

```java
                @Override public void onStepConcluido(String nome, int ins, int ign, int err, boolean ok) {
                    job.addLog("[" + nome + "] " + (ok ? "✓" : "✗")
                        + " ins=" + ins + " ign=" + ign + " err=" + err);
                    // Os mesmos numeros da linha acima, guardados em vez de so escritos:
                    // e isso que permite a tela terminar com o resumo em vez de "concluida!".
                    job.resumo.registrar(nome, ins, ign, err);
                    salvarLogMigracao(job);   // mantém o arquivo do histórico atualizado a cada step
                }
```

- [ ] **Step 3: Servir no `StatusHandler`**

Em `AppWorker.java`, no `StatusHandler` (por volta da linha 623), localizar:

```java
            ArrayNode logsArr = resp.putArray("logs");
            synchronized (job.logs) { for (String l : job.logs) logsArr.add(l); }
            respond(ex, 200, JSON.writeValueAsString(resp));
```

Substituir por:

```java
            ArrayNode logsArr = resp.putArray("logs");
            synchronized (job.logs) { for (String l : job.logs) logsArr.add(l); }
            // Campo aditivo: portal antigo ignora, portal novo desenha o resumo final.
            // Fica de fora enquanto nenhum step terminou, para a tela nao piscar um
            // resumo vazio no comeco do job.
            if (!job.resumo.vazio()) {
                ArrayNode resumoArr = resp.putArray("resumo");
                for (br.com.lcsistemas.syspdv.job.ResumoJob.Linha l : job.resumo.linhas()) {
                    ObjectNode o = resumoArr.addObject();
                    o.put("step",   l.step);
                    o.put("rotulo", l.rotulo);
                    o.put("ins",    l.inseridos);
                    o.put("ign",    l.ignorados);
                    o.put("err",    l.erros);
                }
            }
            respond(ex, 200, JSON.writeValueAsString(resp));
```

- [ ] **Step 4: Compilar**

```bash
cd worker-java && ./build.bat 2>&1 | grep -ci "error:"
```

Esperado: `0`.

- [ ] **Step 5: Rodar todos os smokes**

```bash
cd worker-java && for c in $(find src -name '*Smoke.java' | sed 's|^src/||; s|/|.|g; s|\.java$||'); do "/c/Program Files/Java/jdk-17/bin/java.exe" -cp "bin;lib/*" "$c" > /dev/null 2>&1 && echo "  OK     $c" || echo "  FALHOU $c"; done
```

Esperado: 16 `OK`, nenhuma `FALHOU`.

- [ ] **Step 6: Verificar com um job real no worker de teste**

Conferir primeiro que a produção está livre — **nunca derrubar nem publicar com job rodando**, a fila é em memória:

```bash
curl -s http://127.0.0.1:8080/api/fila
```

Esperado: `"rodando":0`. Se for diferente, parar aqui e esperar.

Subir o worker de teste em porta própria (não mexe na produção da 8080):

```bash
cd worker-java && "/c/Program Files/Java/jdk-17/bin/java.exe" -cp "bin;lib/*" -DPORT=8099 br.com.lcsistemas.syspdv.AppWorker
```

Em outro terminal, apontar o portal para ele. Criar/editar `portal/.env.local` com:

```
NEXT_PUBLIC_WORKER_URL=http://127.0.0.1:8099
```

e subir o dev server (**não rodar `npm run build` enquanto este dev estiver no ar**):

```bash
cd portal && npm run dev
```

Enviar pelo portal a migração mais rápida disponível — origem Excel, que roda em segundos. Assim que o job terminar, conferir o campo novo:

```bash
curl -s http://127.0.0.1:8099/api/status/COLE_O_JOB_ID_AQUI
```

Esperado: um campo `"resumo"` com um objeto por step executado, cada um com `step`, `rotulo`, `ins`, `ign` e `err`, na ordem em que rodaram. Conferir que os valores de `ins` batem com as linhas `[XStep] ✓ ins=...` do array `logs` da mesma resposta — é a mesma origem, têm de ser idênticos.

Encerrar o worker de teste **pelo PID** (filtro por nome já falhou antes: a linha de comando do java usa caminhos do repositório, não o nome da porta):

```bash
netstat -ano | grep ":8099" | head -1
```

e então `taskkill //PID <o_pid> //F`.

- [ ] **Step 7: Commit**

```bash
git add worker-java/src/br/com/lcsistemas/syspdv/AppWorker.java
git commit -m "feat: /api/status passa a servir o resumo por step

Campo aditivo 'resumo': portal antigo ignora, portal novo desenha. Omitido
enquanto nenhum step terminou, para a tela nao piscar resumo vazio.

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 3: Números no resumo final do log

O bloco de resumo do engine já percorre os `StepStats` e descarta o campo de inseridos. Isso conserta o histórico: os `.log` gravados passam a permitir comparação entre execuções.

**Files:**
- Modify: `worker-java/src/br/com/lcsistemas/syspdv/engine/MigracaoEngine.java:438-441`

**Interfaces:**
- Consumes: `MigracaoContext.StepStats` (`nome`, `inseridos`, `ignorados`, `erros`) — já existente.
- Produces: nada consumido por código. Altera só o texto do log.

- [ ] **Step 1: Trocar o bloco de resumo**

Em `MigracaoEngine.java`, localizar:

```java
            for (MigracaoContext.StepStats s : ctx.getStats().values()) {
                log(String.format("    %-25s %s",
                    s.nome, s.erros == 0 ? "OK" : "Com erros (" + s.erros + ")"));
            }
```

Substituir por:

```java
            for (MigracaoContext.StepStats s : ctx.getStats().values()) {
                // Os numeros ja estavam aqui e eram descartados: o resumo imprimia so "OK",
                // entao um step que fechou em zero ficava igual a um que migrou 85 mil. Com a
                // contagem no log, o historico passa a permitir comparar execucoes.
                log(String.format("    %-25s ins=%-9d ign=%-9d %s",
                    s.nome, s.inseridos, s.ignorados,
                    s.erros == 0 ? "OK" : "Com erros (" + s.erros + ")"));
            }
```

- [ ] **Step 2: Compilar**

```bash
cd worker-java && ./build.bat 2>&1 | grep -ci "error:"
```

Esperado: `0`.

- [ ] **Step 3: Confirmar que os relatórios não leem esse bloco**

`RegistroMigracao` deriva sistema, data e status do **nome do arquivo** e a duração da linha `Quando:` — não deste bloco. O smoke de relatório prova isso:

```bash
cd worker-java && "/c/Program Files/Java/jdk-17/bin/java.exe" -cp "bin;lib/*" br.com.lcsistemas.syspdv.relatorio.RelatorioSmoke
```

Esperado: `SMOKE OK` e código de saída 0. Se falhar, o bloco de resumo **é** lido em algum ponto e esta task precisa parar para reavaliação.

- [ ] **Step 4: Rodar todos os smokes**

```bash
cd worker-java && for c in $(find src -name '*Smoke.java' | sed 's|^src/||; s|/|.|g; s|\.java$||'); do "/c/Program Files/Java/jdk-17/bin/java.exe" -cp "bin;lib/*" "$c" > /dev/null 2>&1 && echo "  OK     $c" || echo "  FALHOU $c"; done
```

Esperado: 16 `OK`, nenhuma `FALHOU`.

- [ ] **Step 5: Commit**

```bash
git add worker-java/src/br/com/lcsistemas/syspdv/engine/MigracaoEngine.java
git commit -m "feat: resumo final do log traz a contagem de cada step

O laco ja percorria os StepStats e imprimia so OK, descartando o numero que
tinha na mao. Com a contagem gravada, o historico permite comparar execucoes.

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 4: Painel de resumo no portal, com o zero em destaque

**Files:**
- Modify: `portal/src/app/_assistente/AssistenteMigracao.tsx` (4 pontos)

**Interfaces:**
- Consumes: campo `resumo` de `GET /api/status/{jobId}`, produzido na Task 2 — `{ step, rotulo, ins, ign, err }[]`.
- Produces: nada consumido por outro código.

- [ ] **Step 1: Declarar o tipo e o estado**

Em `AssistenteMigracao.tsx`, localizar (perto da linha 190):

```tsx
  const [status, setStatus] = useState<JobStatus>("idle");
  const [logs, setLogs] = useState<string[]>([]);
  const [progresso, setProgresso] = useState(0);
```

Substituir por:

```tsx
  const [status, setStatus] = useState<JobStatus>("idle");
  const [logs, setLogs] = useState<string[]>([]);
  const [progresso, setProgresso] = useState(0);
  const [resumo, setResumo] = useState<LinhaResumo[]>([]);
```

E acrescentar o tipo junto das demais declarações de tipo do arquivo, logo acima de `const STATUS_FINAIS` (linha 140):

```tsx
/** Uma linha do resumo por step, como o worker serve em /api/status. */
type LinhaResumo = { step: string; rotulo: string; ins: number; ign: number; err: number };

```

- [ ] **Step 2: Ler o campo no poll**

Localizar (perto da linha 306):

```tsx
        const lg = data.logs as string[] | undefined;
        if (lg && lg.length > 0) setLogs(lg);
```

Substituir por:

```tsx
        const lg = data.logs as string[] | undefined;
        if (lg && lg.length > 0) setLogs(lg);
        // Campo novo do worker. Worker antigo nao manda: o resumo fica vazio e o bloco
        // simplesmente nao aparece — por isso os dois lados podem subir em momentos diferentes.
        const rs = data.resumo as LinhaResumo[] | undefined;
        if (rs && rs.length > 0) setResumo(rs);
```

- [ ] **Step 3: Limpar ao reiniciar**

Localizar (perto da linha 656):

```tsx
    setJobId(null); setStatus("idle"); setLogs([]); setProgresso(0);
```

Substituir por:

```tsx
    setJobId(null); setStatus("idle"); setLogs([]); setProgresso(0); setResumo([]);
```

Sem isso, a segunda migração da sessão mostraria os números da primeira.

- [ ] **Step 4: Desenhar o bloco no painel final**

Localizar, dentro do `done-card` (perto da linha 1297):

```tsx
                    </p>
                    <div className="dl-row">
                      {downloadUrl && status === "CONCLUIDO" && (!isUnificar || faseUni === "pronto") && (
```

Substituir por:

```tsx
                    </p>

                    {status === "CONCLUIDO" && resumo.length > 0 && (
                      <div style={{ marginTop: 16, textAlign: "left" }}>
                        <div style={{ fontSize: 12, fontWeight: 700, color: "var(--muted)", marginBottom: 8, textTransform: "uppercase", letterSpacing: ".4px" }}>
                          O que foi migrado
                        </div>
                        <div style={{ border: "1px solid var(--border)", borderRadius: "var(--radius-sm)", overflow: "hidden", background: "var(--surface)" }}>
                          {resumo.map((l, i) => (
                            <div
                              key={l.step}
                              style={{
                                display: "flex", alignItems: "baseline", justifyContent: "space-between",
                                gap: 12, padding: "8px 12px", fontSize: 13.5,
                                borderTop: i === 0 ? "none" : "1px solid var(--border)",
                                // Ambar quando o step fechou em zero: e o caso que passava
                                // despercebido no meio do log e chegava ao cliente.
                                background: l.ins === 0 ? "#fff8ea" : "transparent",
                              }}
                            >
                              <span style={{ color: "var(--text)" }}>
                                {l.rotulo}
                                {l.err > 0 && (
                                  <span style={{ color: "var(--red)", marginLeft: 8, fontSize: 12 }}>
                                    {l.err} erro(s)
                                  </span>
                                )}
                              </span>
                              <span style={{ fontVariantNumeric: "tabular-nums", whiteSpace: "nowrap" }}>
                                {l.ins === 0 ? (
                                  <span style={{ color: "var(--amber)", fontWeight: 600 }}>nada foi migrado</span>
                                ) : (
                                  <>
                                    <b style={{ color: "var(--text)" }}>{l.ins.toLocaleString("pt-BR")}</b>
                                    {l.ign > 0 && (
                                      <span style={{ color: "var(--muted)", marginLeft: 8, fontSize: 12 }}>
                                        {l.ign.toLocaleString("pt-BR")} ignorado(s)
                                      </span>
                                    )}
                                  </>
                                )}
                              </span>
                            </div>
                          ))}
                        </div>
                        {resumo.some((l) => l.ins === 0) && (
                          <p style={{ margin: "8px 0 0", fontSize: 12.5, color: "var(--amber)" }}>
                            Um ou mais steps não migraram nada. Confira se a origem realmente não
                            tinha esses dados antes de entregar o arquivo.
                          </p>
                        )}
                      </div>
                    )}

                    <div className="dl-row">
                      {downloadUrl && status === "CONCLUIDO" && (!isUnificar || faseUni === "pronto") && (
```

- [ ] **Step 5: Conferir o lint e a tipagem**

O eslint **não** pega erro de tipo — só o `next build` pega, e foi exatamente isso que derrubou três deploys da Vercel em silêncio. Rodar os dois, com o `npm run dev` **parado**:

```bash
cd portal && npm run lint
```

Esperado: nenhum erro novo (dois erros pré-existentes em `src/app/excel/page.tsx` continuam aparecendo — não são desta task).

```bash
cd portal && npm run build
```

Esperado: `Compiled successfully`, sem nenhuma linha `Type error:`.

- [ ] **Step 6: Verificar na tela**

Subir o worker de teste na 8099 e o portal em dev apontado para ele (mesmo procedimento do Step 6 da Task 2), rodar uma migração e conferir no painel final:

1. o bloco **O que foi migrado** aparece com uma linha por step;
2. os números batem com as linhas `ins=` do log logo abaixo;
3. um step que fechou em zero aparece em âmbar com **nada foi migrado**, e o aviso surge embaixo;
4. clicar em **Nova migração** e rodar outra: o resumo da primeira não reaparece.

Encerrar o worker de teste pelo PID, como no Step 6 da Task 2.

- [ ] **Step 7: Commit**

```bash
git add portal/src/app/_assistente/AssistenteMigracao.tsx
git commit -m "feat: painel final mostra o que foi migrado, por step

Antes a migracao terminava com 'Migracao concluida!' e nenhum numero, e o
operador so conferia o resultado depois, no cliente. Step que fechou em zero
aparece em ambar — e o modo de falha que parece sucesso.

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

## Deploy

Publicar **só depois das quatro tasks**, e nunca com job rodando — o deploy reinicia o worker e a fila é em memória.

- [ ] Conferir que a produção está livre: `curl -s http://127.0.0.1:8080/api/fila` → `"rodando":0`
- [ ] `git push` (dispara o GitHub Actions do worker e o deploy da Vercel)
- [ ] Conferir que o Actions passou pelos 16 smokes **antes** de reiniciar o worker — a ordem do workflow é compilar → smokes → reiniciar
- [ ] Conferir que a Vercel publicou o commit novo, e não ficou num anterior
- [ ] Rodar **um** job real em produção e comparar o resumo com a contagem na origem. Se bater, a fase está validada.

---

## Self-Review

**1. Cobertura.** As quatro ações da Fase 1 do plano incremental estão cobertas: A1.1 na Task 1 + Steps 1-2 da Task 2, A1.2 nas Tasks 2 e 4, A1.3 na Task 3, A1.4 na Task 4 (Step 4). Nada da Fase 1 ficou sem task.

**2. Placeholders.** Todos os steps que mudam código trazem o código inteiro, o trecho a localizar e o trecho que o substitui. Todos os comandos trazem a saída esperada. O único valor que o executor preenche é o job id no `curl` do Step 6 da Task 2, e ele é obtido na própria tela.

**3. Consistência de tipos.** `registrar(String,int,int,int)`, `linhas()`, `vazio()`, `totalInseridos()` e `rotuloDe(String)` são usados na Task 2 exatamente com os nomes definidos na Task 1. Os campos `Linha.step/rotulo/inseridos/ignorados/erros` viram as chaves JSON `step/rotulo/ins/ign/err` na Task 2, e o tipo `LinhaResumo` da Task 4 declara essas mesmas cinco chaves — a troca de nome acontece num ponto só, o `StatusHandler`, e está escrita nos dois lados.

**Limite conhecido.** `totalInseridos()` fica sem uso depois da Task 4: o portal soma o que precisa na própria tela. Mantido porque a Fase 4 (extrato de uma linha por job) consome exatamente esse total, e o smoke já o cobre.

---

## Fora do escopo deste plano

Cada um vira seu próprio plano, e cada um produz software funcionando sozinho:

- **Fase 2 — Confiabilidade:** separar "origem vazia" de "descartei tudo" (contador de lidos no `StepBase`), falha com contexto, dicionário de erros, descarte narrado.
- **Fase 3 — Deploy e estado:** versão do worker no painel, resultado da última publicação, três diagnósticos de offline, aviso de disco no envio.
- **Fase 4 — Débito estrutural:** smoke de contrato portal↔worker, guarda de promoção nos três lugares, extrato por job, classificação do Excel no worker.
- **Fase 5 — Inteligência:** pré-voo, comparação com histórico, nome de cliente no job, ETA por sistema.

A unificação e a extração têm handlers de status próprios (`UnificarExecucaoStatusHandler`, `ExtrairExecucaoStatusHandler`) e **não** recebem o resumo nesta fase — o bloco do portal simplesmente não aparece nesses fluxos, que é o comportamento correto para agora.
