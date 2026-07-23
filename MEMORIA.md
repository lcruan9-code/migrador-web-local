# MEMÓRIA DO PROJETO — Migrador Web LC Sistemas

> Criado em: 2026-05-07  
> Atualizado em: 2026-05-07

---

## 1. REGRA ABSOLUTA — PASTA CANÔNICA

```
C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\
```

**ESTA É A ÚNICA PASTA DE TRABALHO DO MIGRADOR.**

- Todos os ajustes, correções, novos sistemas e evoluções do migrador acontecem AQUI.
- Qualquer código produzido em sessão anterior que esteja em outra pasta deve ser tratado como **legado/referência** e migrado para cá quando necessário.
- **NUNCA** editar os projetos standalone legados listados na seção 7 para fins de produção.

---

## 2. ARQUITETURA DO SISTEMA

```
migrador-web-local/
├── portal/                   ← Front-end Next.js (TypeScript)
│   └── src/app/
│       ├── page.tsx          ← UI: upload .FDB, seleção UF/cidade/sistema/tabelas
│       └── api/
│           ├── processar/    ← Envia job para o worker
│           ├── status/       ← Polling de progresso
│           └── download/     ← Download do SQL gerado
│
└── worker-java/              ← Engine Java (JDK 17, compilado com build.bat)
    ├── build.bat             ← Compila syspdv + host_hotline
    ├── lib/                  ← JARs: Jaybird, MySQL, H2, Jackson, etc.
    └── src/br/com/lcsistemas/
        ├── syspdv/           ← Pacote principal (GDoor, SGBR, Clipp, Syspdv)
        └── host_hotline/     ← Host / Hotline / sistemas legados Firebird 2.5
```

**Fluxo de execução:**
```
Portal (3000) → POST /api/processar → AppWorker (8080)
    → MigracaoEngine
    → H2 in-memory (staging, schema lc_sistemas)
    → Steps de migração (Firebird JDBC → INSERT H2)
    → SqlFileWriter → TabelasParaImportacao.sql (MySQL 5.5.38)
    → Download via GET /api/download/{jobId}
```

---

## 3. SISTEMAS SUPORTADOS (FabricaMigracao.java)

| sistema= | Adaptador | Tabelas Firebird de Origem |
|----------|-----------|---------------------------|
| `hotline` | `MigracaoHostHotline` | (host_hotline package) |
| `clipp` | `MigracaoClipp` | ESTOQUE, FORNECEDOR, CLIENTE |
| `gdoor` | `MigracaoGdoor5` | ESTOQUE, FORNECEDOR, CLIENTE |
| `sgbr` | `MigracaoSgbr` | TESTOQUE, TFORNECEDOR, TCLIENTE, TRECEBER, TPAGAR |
| demais/syspdv | `MigracaoSyspdv` | PRODUTO (fallback) |

**Arquivo de roteamento:**
`worker-java/src/br/com/lcsistemas/syspdv/adaptador/FabricaMigracao.java`

---

## 4. COMO ADICIONAR UM NOVO SISTEMA

### Passo 1 — Criar os Steps no pacote syspdv

```
worker-java/src/br/com/lcsistemas/syspdv/step/
    [Sistema]NcmStep.java
    [Sistema]UnidadeStep.java
    [Sistema]CestStep.java
    [Sistema]CategoriaStep.java
    [Sistema]CstCfopStep.java
    [Sistema]FabricanteStep.java        ← se houver marca
    [Sistema]SubcategoriaStep.java      ← se houver subgrupo
    [Sistema]FornecedorStep.java
    [Sistema]ProdutoStep.java
    [Sistema]ClienteStep.java
    [Sistema]ReceberStep.java           ← se houver contas a receber
    [Sistema]PagarStep.java             ← se houver contas a pagar
```

**Herdar sempre de `StepBase`.**  
**Nomes dos steps DEVEM usar o prefixo do sistema** — ex: `SgbrProdutoStep`, `GdoorClienteStep`.

### Passo 2 — Criar o Adaptador

```
worker-java/src/br/com/lcsistemas/syspdv/adaptador/Migracao[Sistema].java
```

Modelo: copiar `MigracaoSgbr.java` ou `MigracaoGdoor5.java` e adaptar:
- `buildSteps()` respeitando `ctx.getConfig().getTabelasSelecionadas()`
- Índices Firebird temporários nas tabelas de origem
- Steps na ordem canônica: lookup → produto → cliente → financeiro → ajustes

### Passo 3 — Registrar na Fábrica

`FabricaMigracao.java` — adicionar `if "[sistema]".equalsIgnoreCase(sistema)` antes do fallback.

### Passo 4 — Registrar no Portal

`portal/src/app/page.tsx` — adicionar entrada no dropdown de sistemas.

### Passo 5 — Compilar

```bat
cd worker-java
build.bat
```

---

## 5. CONVENÇÕES DE CÓDIGO OBRIGATÓRIAS

### Nomenclatura
- Steps: `[Sistema][Entidade]Step.java` — ex: `SgbrProdutoStep`, `GdoorClienteStep`
- Adaptadores: `Migracao[Sistema].java` — ex: `MigracaoSgbr`, `MigracaoGdoor5`
- Prefixo obrigatório: sistema ao qual o arquivo pertence (NUNCA misturar prefixos)

### Isolamento
- Steps de um sistema **NUNCA** lêem tabelas de outro sistema
- Mapas de FK específicos do sistema: usar `ctx.put("mapa[X][Sistema]", mapa)` e `ctx.get(...)`
- Mapas padrão (NCM, Unidade, CEST, Categoria): usar setters/getters tipados do `MigracaoContext`

### Encoding
- **UTF-8 sem BOM** obrigatório em todos os arquivos `.java`
- Strings Firebird em Cp1252 — configurado na URL JDBC

### Seleção de tabelas
- `buildSteps()` SEMPRE respeitar `ctx.getConfig().getTabelasSelecionadas()`
- Se `temSelecao()` == false → migrar tudo
- Dependências de FK são incluídas automaticamente (ex: NCM/Unidade/CEST junto com Produto)

---

## 6. CONSTANTES ÚTEIS (StepBase.java)

```java
// IDs fixos no banco destino (lc_sistemas)
ID_EMPRESA           = 1
ID_PAIS              = 34    // Brasil

// Pagar
ID_PAGAMENTO_PAGAR   = 46
ID_PLANOCONTAS_PAGAR = 108
ID_CONTAMOV_PAGAR    = 1

// Receber
ID_PAGAMENTO_REC     = 6
ID_PLANOCONTAS_REC   = 29
ID_CONTAMOV_REC      = 1
ID_CONVENIO          = 1
```

**Helpers disponíveis no StepBase:**
- `carregarMapaCidade(Connection my, String stepNome)` → `Map<Integer, int[]>` IBGE→{id_cidade, id_estado}
- `exec()`, `execIgnore()`, `execUpdate()` — wraps JDBC
- `contarInseridos()`, `contarErros()`, `contarIgnorados()` — stats no contexto

---

## 7. PROJETOS LEGADOS (NÃO EDITAR PARA PRODUÇÃO)

Estes projetos existem como referência histórica ou para casos pontuais standalone.  
**Todo desenvolvimento novo acontece no `migrador-web-local`.**

| Pasta | Status | Observação |
|-------|--------|------------|
| `sgbr-migration/` | Legado | Código SGBR agora em worker-java/step/Sgbr* |
| `gdoor-migration/` | Legado | GDoor agora em worker-java/step/Gdoor* |
| `LC_MIGRACAO_SGBR/` | Legado | Substituído por SgbrXxxStep no worker |
| `clipp-migration/` | Legado | Clipp em worker-java/step/Clipp* |
| `host-migration/` | Legado | host_hotline integrado no worker |
| `amazon-migration/` | Standalone | Ainda isolado — migrar se necessário |
| `arpa-postgres-migration/` | Standalone | PostgreSQL destino, caso especial |
| `galago-migration/` | Standalone | — |
| `prodo-migration/` | Standalone | — |
| `sismoura-migration2/` | Standalone | — |
| `shop9 - migration/` | Standalone | — |
| `migration-engine/` | Legado/Ref | Framework genérico de referência |
| `migrador-web-web-ready/` | Legado | Versão anterior do portal SaaS |
| `migrador-web-base-syspdv/` | Legado | Base para o projeto atual |

---

## 8. SCRIPTS DE OPERAÇÃO

| Script | Localização | O que faz |
|--------|-------------|-----------|
| `build.bat` | `worker-java/` | Compila syspdv + host_hotline → `bin/` |
| `START_ALL.bat` | raiz do projeto | Sobe portal (3000) + worker (8080) |
| `STOP_ALL.bat` | raiz do projeto | Encerra ambos |

---

## 9. DOCUMENTAÇÃO TÉCNICA INTERNA

| Arquivo | Conteúdo |
|---------|----------|
| `worker-java/SDD.md` | Spec técnica do engine H2 + steps |
| `worker-java/.agent/workflows/arquitetura-etl.md` | Regras ETL, ordem de steps |
| `worker-java/.agent/workflows/parser-jdbc.md` | Regras JDBC Firebird |
| `worker-java/.agent/workflows/swing-ux.md` | Regras UI Swing |
| `worker-java/src/.../host_hotline/DIRETRIZES.md` | Histórico host_hotline (template) |
| `portal/CLAUDE.md` | Instruções para IA no portal Next.js |

---

## 10. MEMÓRIA CLAUDE (arquivos externos)

Memórias de projeto salvas em:
`C:\Users\ruanl\.claude\projects\C--PROJETOS\memory\`

| Arquivo | Conteúdo |
|---------|----------|
| `project_migrador_web.md` | Regra canônica do projeto, arquitetura |
| `project_java_migrations.md` | Projetos Java standalone (legado) |
| `skill_migrador.md` | Protocolo /migrador para novo sistema |
| `user_profile.md` | Perfil do desenvolvedor |
| `feedback_workflow.md` | Padrões documentados |
