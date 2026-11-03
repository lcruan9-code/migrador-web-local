<!-- rtk-instructions v2 -->
# RTK (Rust Token Killer) - Token-Optimized Commands

## Golden Rule

**Always prefix commands with `rtk`**. If RTK has a dedicated filter, it uses it. If not, it passes through unchanged. This means RTK is always safe to use.

**Important**: Even in command chains with `&&`, use `rtk`:
```bash
# ❌ Wrong
git add . && git commit -m "msg" && git push

# ✅ Correct
rtk git add . && rtk git commit -m "msg" && rtk git push
```

## RTK Commands by Workflow

### Build & Compile (80-90% savings)
```bash
rtk cargo build         # Cargo build output
rtk cargo check         # Cargo check output
rtk cargo clippy        # Clippy warnings grouped by file (80%)
rtk tsc                 # TypeScript errors grouped by file/code (83%)
rtk lint                # ESLint/Biome violations grouped (84%)
rtk prettier --check    # Files needing format only (70%)
rtk next build          # Next.js build with route metrics (87%)
```

### Test (60-99% savings)
```bash
rtk cargo test          # Cargo test failures only (90%)
rtk go test             # Go test failures only (90%)
rtk jest                # Jest failures only (99.5%)
rtk vitest              # Vitest failures only (99.5%)
rtk playwright test     # Playwright failures only (94%)
rtk pytest              # Python test failures only (90%)
rtk rake test           # Ruby test failures only (90%)
rtk rspec               # RSpec test failures only (60%)
rtk test <cmd>          # Generic test wrapper - failures only
```

### Git (59-80% savings)
```bash
rtk git status          # Compact status
rtk git log             # Compact log (works with all git flags)
rtk git diff            # Compact diff (80%)
rtk git show            # Compact show (80%)
rtk git add             # Ultra-compact confirmations (59%)
rtk git commit          # Ultra-compact confirmations (59%)
rtk git push            # Ultra-compact confirmations
rtk git pull            # Ultra-compact confirmations
rtk git branch          # Compact branch list
rtk git fetch           # Compact fetch
rtk git stash           # Compact stash
rtk git worktree        # Compact worktree
```

Note: Git passthrough works for ALL subcommands, even those not explicitly listed.

### GitHub (26-87% savings)
```bash
rtk gh pr view <num>    # Compact PR view (87%)
rtk gh pr checks        # Compact PR checks (79%)
rtk gh run list         # Compact workflow runs (82%)
rtk gh issue list       # Compact issue list (80%)
rtk gh api              # Compact API responses (26%)
```

### JavaScript/TypeScript Tooling (70-90% savings)
```bash
rtk pnpm list           # Compact dependency tree (70%)
rtk pnpm outdated       # Compact outdated packages (80%)
rtk pnpm install        # Compact install output (90%)
rtk npm run <script>    # Compact npm script output
rtk npx <cmd>           # Compact npx command output
rtk prisma              # Prisma without ASCII art (88%)
rtk uv run <cmd>        # Compact uv project command output
```

### Files & Search (60-75% savings)
```bash
rtk ls <path>           # Tree format, compact (65%)
rtk read <file>         # Code reading with filtering (60%)
rtk grep <pattern>      # Search grouped by file (75%). Format flags (-c, -l, -L, -o, -Z) run raw.
rtk find <pattern>      # Find grouped by directory (70%)
```

### Analysis & Debug (70-90% savings)
```bash
rtk err <cmd>           # Filter errors only from any command
rtk log <file>          # Deduplicated logs with counts
rtk json <file>         # JSON structure without values
rtk deps                # Dependency overview
rtk env                 # Environment variables compact
rtk summary <cmd>       # Smart summary of command output
rtk diff                # Ultra-compact diffs
```

### Infrastructure (85% savings)
```bash
rtk docker ps           # Compact container list
rtk docker images       # Compact image list
rtk docker logs <c>     # Deduplicated logs
rtk kubectl get         # Compact resource list
rtk kubectl logs        # Deduplicated pod logs
```

### Network (65-70% savings)
```bash
rtk curl <url>          # Compact HTTP responses (70%)
rtk wget <url>          # Compact download output (65%)
```

### Meta Commands
```bash
rtk gain                # View token savings statistics
rtk gain --history      # View command history with savings
rtk discover            # Analyze Claude Code sessions for missed RTK usage
rtk proxy <cmd>         # Run command without filtering (for debugging)
rtk init                # Add RTK instructions to CLAUDE.md
rtk init --global       # Add RTK to ~/.claude/CLAUDE.md
```

## Token Savings Overview

| Category | Commands | Typical Savings |
|----------|----------|-----------------|
| Tests | vitest, playwright, cargo test | 90-99% |
| Build | next, tsc, lint, prettier | 70-87% |
| Git | status, log, diff, add, commit | 59-80% |
| GitHub | gh pr, gh run, gh issue | 26-87% |
| Package Managers | pnpm, npm, npx | 70-90% |
| Files | ls, read, grep, find | 60-75% |
| Infrastructure | docker, kubectl | 85% |
| Network | curl, wget | 65-70% |

Overall average: **60-90% token reduction** on common development operations.
<!-- /rtk-instructions -->

---

# migrador-web-local

SaaS de migracao de dados para o LC Sistemas: **portal** Next.js (Vercel) + **worker** Java
(nativo no Windows, exposto por tunel Cloudflare). O worker le o banco do sistema antigo do
cliente e escreve num H2 em modo MySQL, que vira o `.sql` que o cliente importa.

## Ordem de leitura antes de implementar

Nao investigue o projeto do zero. Leia nesta ordem, e so o que a tarefa exigir:

| arquivo | para que |
|---|---|
| `docs/CONTRATO_MIGRACAO.md` | **as regras invariaveis do destino.** Fonte de verdade |
| `docs/CATALOGO_STEPS.md` | o que ja existe e da para reusar (68 sistemas) |
| `docs/estado/<tarefa>.md` | o estado da migracao em andamento, se houver |
| `docs/MEMORIA_MIGRACAO.md` | licoes por sistema e comandos do dia a dia |
| `docs/gabaritos/<sistema>.md` | inventario ja medido daquela origem |

Para **criar** um sistema novo existe a skill `/migrador`; para **executar e validar** uma
migracao existe a `/orquestrador-migracao`.

## Depois de uma compactacao, ou numa sessao nova

O resumo da conversa e um indice, nao a fonte de verdade. Antes de continuar:

1. Leia este arquivo e siga as referencias acima.
2. Leia `docs/estado/<tarefa>.md` — e la que esta a **proxima acao exata**.
3. Confira o estado real do repositorio: `git status --short` e `git log --oneline -5`.
4. Confirme que as evidencias registradas no estado batem com os arquivos de hoje.
5. Retome da proxima acao pendente. **Nao repita etapa ja validada.**

Se o resumo, a documentacao e o codigo discordarem, **investigue e registre a divergencia**
— nao escolha um no palpite.

## Regras que valem sempre

- **Nada e "pronto" sem o portao** (`docs/CONTRATO_MIGRACAO.md` secao 7) e sem prova contra
  a base real (secao 8). Teste nao rodado nao e teste aprovado — registre a limitacao.
- **Porta 3306 e producao.** Nunca teste nela.
- O push atualiza **so o worker**. O portal precisa de
  `powershell -File deploy/Publicar-Producao.ps1 -Forcar`.

## Ponytail: onde usar e onde nao usar

O plugin `ponytail` esta instalado neste projeto (escopo project, `.claude/` fica fora do
git). Ele manda escrever "a solucao mais preguicosa que funciona" e protege validacao,
erro, seguranca e acessibilidade — **mas nao protege teste nem comentario**. Aqui essas
duas coisas nao sao enfeite, e ja evitaram entrega furada mais de uma vez.

**Nao podam, em nenhum nivel do ponytail:**

- **Teste de regra de negocio.** Foi teste que pegou o CST 60 virando 102 no SIMPLES (ST
  perdida, PDV cobrando ICMS ja retido) e a tabela `IDCLIENTEFORNECEDOR` que nao era ponte
  no LSI NS GESTOR — esse foi para producao antes do teste existir.
- **Comentario que registra MEDICAO.** O numero e a data sao a prova: "1.602 EAN-13 com
  digito invalido", "impProSE parada desde 04/09, 0 dos 603 produtos novos", "status 0
  coincide com datpag nula em 27.771 titulos nos dois sentidos". Sem isso, o proximo a
  mexer refaz a medicao ou, pior, confia no nome da coluna.
- **Comentario que diz POR QUE a regra e contraintuitiva.** `pro00_codfab` se chama
  fabricante e e fornecedor; `pro00_tipo = 't'` e o campo ativo. Codigo sem esse recado
  parece errado e alguem "conserta".
- O **portao** (`docs/CONTRATO_MIGRACAO.md` secao 7) e a **prova contra a base real**
  (secao 8).

**Onde o ponytail ajuda:** tela e componente do portal, script de apoio, consulta de
conferencia, refatoracao de codigo repetido, escolha de dependencia, e revisao de excesso
em codigo que ja funciona (`/ponytail-review`).

**Na pratica:** ao escrever step de migracao ou regra fiscal, `/ponytail lite` ou
`/ponytail off`. No resto, pode deixar no padrao.

## Delegacao (Opus orquestra, Haiku executa)

**GATILHO — vale sem o usuario pedir.** Quando a mensagem trouxer um **banco de origem**
(`.fdb`, `.gdb`, `.bak`, `.backup`, `.tar`, `.sql`, pasta `.dbf`/`.DB`, dump) e pedir
analise, mapeamento ou um sistema novo:

1. **NAO meca o banco voce mesmo.** Delegue ao subagente `migracao-executor` (Agent tool,
   `subagent_type: "migracao-executor"`), que roda em haiku.
2. Antes de delegar, leia `docs/CONTRATO_MIGRACAO.md` e procure um sistema parecido em
   `docs/CATALOGO_STEPS.md`. Nao varra o `worker-java` atras da arquitetura.
3. Abra `docs/estado/<sistema>.md` a partir de `docs/estado/_MODELO.md`.
4. Delegue tambem **o portao** (`build.bat`, `run-tests.bat`, `validar_colunas.ps1`, smokes).
5. Fique com: decidir o mapeamento, revisar a evidencia, escrever os steps que exigirem
   julgamento, e atualizar o estado.

A tarefa delegada e sempre **autocontida**: objetivo, arquivos de referencia, o que pode
mudar, restricoes, criterio de aceite e formato do relatorio. O executor nao tem acesso ao
historico da conversa — se o brief nao disser, ele nao sabe.

Se o `migracao-executor` nao aparecer na lista de agentes (ele so' carrega no inicio da
sessao), use `general-purpose` com `model: haiku` e repita no brief as regras do arquivo
`C:/PROJETOS/.claude/agents/migracao-executor.md`.

**Nao delegue** o que exige decisao de negocio: qual coluna vira qual campo, o que fazer
com dado ambiguo, se um defeito da origem se corrige ou se migra como esta.
