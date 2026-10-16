---
name: Projeto RTK — Rust Token Killer
description: CLI proxy em Rust v0.28.2 que minimiza consumo de tokens LLM filtrando output de comandos
type: project
originSessionId: 103170b9-4547-4493-a307-aff37540eda0
---
**Localização:** `C:\PROJETOS\Ruan\NETBENAS - COWORK\rtk-master\rtk-master\`

**Versão:** v0.28.2

**Propósito:** Proxy de linha de comando que intercepta output de ferramentas (git, npm, pytest, etc.) e filtra/comprime para reduzir consumo de tokens LLM.

**Tecnologias:**
- Rust 1.70+
- Clap (CLI parsing)
- Regex + lazy_static (compilação lazy obrigatória)
- SQLite (tracking de token savings — `~/.local/share/rtk/history.db`)
- anyhow (error handling com `.context()?`)

**Arquitetura (6 fases):**
```
PARSE (Clap) → ROUTE (Commands enum) → EXECUTE (processo real)
    → FILTER (compress) → PRINT (terminal) → TRACK (SQLite)
```

**67 módulos** cobrindo: Git, JS/TS (Next.js, Vitest, Playwright, Prisma), Python (Ruff, Pytest), Go, grep/diff/find, ls/read, containers, AWS, PostgreSQL, etc.

**12 estratégias de filtragem:** Stats Extraction, Error Only, Grouping by Pattern, Deduplication, Structure Only, Code Filtering, Failure Focus, Tree Compression, Progress Filtering, JSON/Text Dual Mode, State Machine Parsing, NDJSON Streaming.

**Performance alvo:**
- Binary: ~4.1 MB (stripped release)
- Startup: 5-10ms
- Overhead: 5-15ms por comando
- Memory: ~2-5 MB

**Deployment:**
- Hook mode: Claude Code PreToolUse reescreve comandos para `rtk <cmd>` (100% adoption)
- Suggest mode: ~70-85% adoption (não-intrusivo)
- Retenção SQLite: 90 dias

**Regras de desenvolvimento (imutáveis):**
- Zero async — sem tokio, sem async-std
- Sem `unwrap()` em produção — usar `.context()?`
- Lazy regex obrigatório com `lazy_static!`
- Fallback obrigatório: se filtro falha, executa comando raw
- Exit code propagation obrigatório

**Skills disponíveis para RTK:** code-simplifier, design-patterns, performance, rtk-tdd, tdd-rust, rtk-triage, issue-triage, pr-triage

**Documentação:** `ARCHITECTURE.md` (1492 linhas) — referência completa de arquitetura

**Why:** Ferramenta auxiliar para reduzir custo de tokens ao usar Claude Code com comandos CLI frequentes.
**How to apply:** Ao trabalhar no RTK, nunca introduzir async, sempre testar fallback, e verificar performance com o skill `performance` antes de adicionar dependências.
