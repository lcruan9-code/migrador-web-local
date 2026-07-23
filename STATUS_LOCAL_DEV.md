# Migrador Web — Status Local Dev

> **Data de início local:** 2026-04-29
> **Versão web estável (congelada):** `migrador-web-web-ready/`
> **Versão local (em evolução):** `migrador-web-local/` ← você está aqui

---

## 1. Por que existe esta pasta

A versão web (`migrador-web-web-ready`) está funcional no **Vercel + Render** e foi
**congelada** para não ser quebrada durante a evolução do sistema.

Esta pasta (`migrador-web-local`) é uma cópia local onde:
- O worker Java roda na porta **8080** (sem Docker, direto no Windows)
- O portal Next.js roda na porta **3000** (`npm run dev`)
- Tudo aponta para `localhost` — sem Vercel, sem Render
- Mudanças são testadas aqui **antes** de subir para web/GitHub

---

## 2. Diferenças desta versão vs versão web

### 2.1 Portal Next.js — `portal/src/lib/worker.ts`

| Versão | Como aponta para o worker |
|--------|--------------------------|
| Web (Vercel) | Variável de ambiente `WORKER_URL` definida no painel Vercel → URL do Render |
| Local | Sem variável → fallback automático para `http://localhost:8080` |

**Não há mudança de código.** O `worker.ts` já tem o fallback embutido:
```ts
process.env.WORKER_URL || process.env.NEXT_PUBLIC_WORKER_URL || "http://localhost:8080"
```

### 2.2 Worker Java — `MigracaoEngine.java`

**Arquivo:** `worker-java/src/br/com/lcsistemas/syspdv/engine/MigracaoEngine.java`
**Linha ~199** — bloco de conversão ODS 11.2 → 12.2

#### Versão WEB (Docker/Linux) — comportamento original:
```java
if ("syspdv".equalsIgnoreCase(config.getSistema())) {
    log("[2.5/5] syspdv detectado: convertendo banco ODS 11.2 → 12.2 via gbak...");
    realizarGbakConversao(logCallback);  // usa /opt/fb25/bin/gbak25
}
```

#### Versão LOCAL (Windows) — com detecção de OS:
```java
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
```

> ✅ **Esta mudança é compatível com o deploy web.** O `os.name` no container Docker é Linux,
> então o caminho `else` (gbak25) continua sendo executado normalmente.
> **Não precisa reverter ao subir.**

### 2.3 Compilação do worker

| Versão | Como compila |
|--------|-------------|
| Web (Render) | Dockerfile faz `javac` dentro do container Linux |
| Local | `build.bat` compila com `C:\Program Files\Java\jdk-17\bin\javac.exe` |

**Fontes usadas para compilar localmente:**
- `migrador-web-web-ready\worker-java\src\br\com\lcsistemas\syspdv\**` (60 arquivos)
- Output vai para `migrador-web-local\worker-java\bin\`

### 2.4 JARs adicionados ao `lib\` local

Os JARs abaixo **estavam faltando** no worktree `quizzical-lamport` e foram copiados
do worktree `zen-euclid-83b8a1`:

| JAR | Motivo |
|-----|--------|
| `jaybird-4.0.10.java8.jar` | Driver JDBC Firebird — lê o `.fdb` |
| `h2-2.1.214.jar` | Banco H2 in-memory para staging |
| `ikonli-swing-2.6.0.jar` | UI icons |
| `poi-ooxml-5.2.5.jar` | Suporte Excel completo |

> ⚠️ **Ao subir para web:** verificar se o `Dockerfile` já inclui esses JARs.
> No Render o build usa Docker, então confirmar que o `lib/` do repositório tem todos.

### 2.5 Arquivo `cidades.csv`

**Local:** `worker-java/bin/br/com/lcsistemas/syspdv/sql/cidades.csv`
(5566 municípios IBGE)

No web o `cidades.csv` é incluído via `src/` e o Dockerfile o copia junto com as classes.
Localmente foi necessário copiar manualmente para `bin/` após compilar.
O `build.bat` já está atualizado para fazer isso automaticamente.

### 2.6 Scripts criados localmente (não existem no web-ready)

| Arquivo | Função |
|---------|--------|
| `worker-java\build.bat` | Compila fontes syspdv com Java 17, copia recursos para `bin\` |
| `worker-java\run_worker.bat` | Sobe o worker em 8080 (`java -cp "bin;lib\*" AppWorker`) |

---

## 3. Como subir esta versão para web (checklist)

Quando a versão local estiver validada e pronta para ir ao GitHub + deploy:

### 3.1 Código Java (worker)
- [ ] Confirmar que a mudança do `isWindows` em `MigracaoEngine.java` está no source
  - Esta mudança é cross-platform — não precisa reverter
- [ ] Confirmar que todos os JARs estão em `worker-java/lib/` no repositório git
  - jaybird, h2, ikonli-swing, poi-ooxml
- [ ] Confirmar que `worker-java/src/br/com/lcsistemas/syspdv/sql/cidades.csv` está commitado
- [ ] `build.bat` e `run_worker.bat` podem ser commitados (úteis para outros devs Windows)

### 3.2 Docker / Render
- O `Dockerfile` do worker já faz a compilação — não precisa commitar `bin/`
- Confirmar que o `Dockerfile` usa `javac` com todos os JARs do `lib/`
- Confirmar `docker-entrypoint.sh` está com `/opt/fb25/bin/gbak25` (Linux — não alterar)

### 3.3 Portal (Vercel)
- O `portal/src/lib/worker.ts` usa `WORKER_URL` automaticamente
- No Vercel: Environment Variable `WORKER_URL` = URL do novo serviço Render
- Zero mudança de código no portal

### 3.4 Sequência de deploy
```
1. git add / commit / push → GitHub
2. Render detecta push → build Dockerfile → sobe worker
3. Copiar URL do worker no Render
4. Vercel → Settings → Env Vars → WORKER_URL = <url render>
5. Vercel redeploy
6. Testar /api/estados e /api/cidades?uf=XX
```

---

## 4. Arquitetura de sistemas — plano de containers

### Situação atual
Todos os sistemas de migração estão no **mesmo pacote Java**:

```
worker-java/src/br/com/lcsistemas/
├── syspdv/        ← sistema Syspdv (.FDB ODS 11.2)
│   ├── engine/    MigracaoEngine.java
│   ├── step/      25+ steps (Produto, Categoria, CST, NCM...)
│   ├── firebird/  GerenciadorFirebird.java
│   └── AppWorker.java ← HTTP server (porta 8080)
│
└── gdoor/         ← sistema Gdoor (outro .FDB, outro Firebird)
    ├── engine/
    ├── step/
    └── firebird/
```

### Problema
Editar steps do `gdoor` pode quebrar compilação do `syspdv` e vice-versa.
O source do gdoor não estava compilando junto (deps cruzadas de FlatLaf etc.).

### Plano: containers isolados por sistema

Cada sistema vira um **módulo independente** com:
- Seu próprio `engine/` e `step/`
- Seu próprio `AppWorker` ou registro no worker principal
- Compilado e testado separadamente
- No Render: cada sistema pode ser um serviço separado **ou** uma rota no mesmo worker

#### Fase 1 — Local (em andamento)
```
migrador-web-local/worker-java/
├── src/br/com/lcsistemas/syspdv/   ← compilando ✅ testando agora
└── src/br/com/lcsistemas/gdoor/    ← próximo
```

Compilar **só o sistema em teste** evita erros de deps cruzadas:
```batch
rem build.bat compila só syspdv por enquanto
rem Para gdoor, criar build_gdoor.bat separado
```

#### Fase 2 — Web (quando gdoor estiver pronto)
Opção A — **mesmo worker, rota por sistema:**
```
POST /api/processar?sistema=syspdv  → SyspdvEngine
POST /api/processar?sistema=gdoor   → GdoorEngine
```
O `AppWorker.java` roteia pelo campo `sistema` do form.

Opção B — **workers separados no Render:**
```
Render service: migrador-worker-syspdv  → porta 8080
Render service: migrador-worker-gdoor   → porta 8081
```
Vercel roteia por sistema para o worker correto.

> **Recomendação:** Opção A (mesmo worker) é mais simples e barata no plano free do Render.
> Opção B dá mais isolamento mas custa 2 serviços.

---

## 5. Status dos sistemas de migração

| Sistema | Local | Steps validados | Web |
|---------|-------|-----------------|-----|
| syspdv  | ✅ rodando | 🔄 em teste | ✅ funcional |
| gdoor   | ⏳ próximo | ❌ não iniciado | ❌ não no Render |

---

## 6. Correções aplicadas no source (histórico)

| Data | Arquivo | O que mudou | Motivo |
|------|---------|-------------|--------|
| 2026-04-29 | `portal/src/lib/worker.ts` | Criado (faltava no worktree) | Build error `@/lib/worker` |
| 2026-04-29 | `engine/MigracaoEngine.java` linha ~199 | Adicionado `isWindows` check para pular gbak | `/opt/fb25/bin/gbak25` não existe no Windows |
| 2026-04-29 | `step/ajuste/AjusteEstoqueStep.java` | `execIgnore` → `execUpdate` com try-catch + log `WARNING` + `AUTO_INCREMENT` reset | `execIgnore` engolia erros das tabelas `estoque` e `estoquesaldo` silenciosamente; apenas `ajusteestoque` tinha dados no `.sql` final |
| 2026-04-29 | `step/ajuste/AjusteEstoqueStep.java` linha ~144 | `CONCAT(DATE(NOW()),' ',TIME(NOW()))` → `NOW()` | H2 MySQL mode não suporta `TIME()` — o INSERT de `ajusteestoque` jogava exceção silenciosa; apenas `estoquesaldo` (que usa `NOW()`) era populado no dump |
| 2026-04-29 | `sql/LcSchema.java` — `toSqlNames()` | Adicionado agrupamento automático das 3 tabelas de estoque | Selecionar só `ESTOQUE_SALDO` no portal excluía `ajusteestoque` e `estoque` do dump mesmo estando no H2 (FK: `estoque.id_controle` → `ajusteestoque.id`) |
| 2026-04-29 | `worker-java/build.bat` | Reescrito para compilar só syspdv do `migrador-web-web-ready/` | O `src/` local estava incompleto (sem pacote `engine`) e misturava gdoor com JARs faltando |

### Detalhe 2: LcSchema — agrupamento de estoque

As 3 tabelas de estoque formam uma unidade lógica com FK entre elas:
```
estoque.id_controle → ajusteestoque.id
```
O método `LcSchema.toSqlNames()` agora inclui automaticamente `ajusteestoque`, `estoque`
e `estoquesaldo` sempre que qualquer uma das três opções de portal for selecionada.
Isso garante que o dump final tenha todas as 3 tabelas consistentes.

### Detalhe 1: AjusteEstoqueStep — 3 tabelas obrigatórias

O step popula 3 tabelas em sequência:
1. `ajusteestoque` — registro do ajuste por produto (origem: `produto`)
2. `estoque` — movimentação de entrada tipo `AE` (origem: `ajusteestoque` recém inserido)
3. `estoquesaldo` — saldo atual por produto/local (origem: `produto`)

**Antes da correção:** `execIgnore` logava erros em `LOG.fine()` (invisível).
Qualquer FK violation ou mismatch de coluna em `estoque`/`estoquesaldo` era descartado.

**Depois da correção:** cada bloco usa `execUpdate` dentro de `try-catch` com `LOG.warning()`,
expondo o erro exato no log do worker. Também adicionado `ALTER TABLE ... AUTO_INCREMENT = 1`
entre DELETE e INSERT para garantir sequência limpa.

---

## 7. Ambiente local — requisitos

| Componente | Versão | Caminho |
|------------|--------|---------|
| Java JDK | 17 | `C:\Program Files\Java\jdk-17\` |
| Java JRE | 8 (não usar para este projeto) | `C:\Program Files (x86)\Java\jre1.8.0_311\` |
| Firebird | 2.5.9 | `C:\PROJETOS\Ruan\VS CODE PYTHON\GERENCIADOR DE VERSAO FIREBIRD\...\Firebird-2.5.9.manual\` |
| Node.js | 16+ | em PATH |
| npm | qualquer | em PATH |
| NetBeans | 28 | `C:\netbeans\` |
| Ant (build tool) | incluso no NetBeans | `C:\netbeans\ant\` (verificar) |

**Firebird 3.0** disponível em: `...\Firebird-3.0.13. manual\gbak.exe`
(não precisa rodar — FB 2.5 na porta 3050 é suficiente para syspdv local)

---

## 7. Como iniciar o ambiente local

```batch
rem Na pasta migrador-web-local\:
START_ALL.bat

rem Isso faz:
rem  1. Mata processos nas portas 3000 e 8080
rem  2. Inicia worker: worker-java\run_worker.bat → java -cp "bin;lib\*" AppWorker
rem  3. Inicia portal: start_portal.bat → npm run dev

rem Se precisar recompilar o worker após mudanças no source:
worker-java\build.bat
```

Portal: http://localhost:3000
Worker: http://localhost:8080
