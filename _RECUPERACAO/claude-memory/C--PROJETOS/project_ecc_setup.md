---
name: project_ecc_setup
description: "ECC framework setup para LC Sistemas — 5 projetos, 8 fases, timeline 2026-06-22 a 2026-07-06"
metadata: 
  node_type: memory
  type: project
  originSessionId: 1cba8687-4aa3-4008-88d7-e5a347bc8e5d
---

# ECC Setup — Projeto Organizacional LC Sistemas

**Status:** Fase 1 CONCLUÍDA (2026-06-22) — regras instaladas + plugin ativado via settings.json  
**Owner:** Ruan  
**Scope:** 5 tipos de projetos (21 repos total)

## ⚙️ Progresso de Instalação

- **Repo real:** `https://github.com/affaan-m/ECC.git` (v2.0.0) — NÃO é `everything-claude-code`
- **Regras: ✅ INSTALADAS** em `~/.claude/rules/ecc/` (36 arquivos): common(10), typescript(5), react(5), java(5), python(6), rust(5)
- **Método oficial:** namespace `~/.claude/rules/ecc/`, copiar DIRETÓRIOS INTEIROS com `cp -r` (NUNCA `/*` flatten — quebra refs `../common/`)
- **`/plugin` NÃO existe neste ambiente** ("isn't available in this environment"). Sistema de plugins indisponível → usamos o INSTALADOR (arquivos diretos), não o plugin. Chaves `enabledPlugins`/`extraKnownMarketplaces` foram removidas do settings.json p/ evitar carga dupla se usar a CLI depois
- **Ferramentas: ✅ INSTALADAS via instalador** (`node scripts/install-apply.js --target claude --modules agents-core,commands-core,workflow-quality`, opção C = 291 arquivos):
  - **92 commands** em `~/.claude/commands/` (flat): /code-review, /security-scan, /feature-dev, /build-fix, /plan, /multi-plan, /test-coverage, /epic-*, etc.
  - **67 agents** em `~/.claude/agents/`: todos os 10 do agents.md presentes (planner, architect, tdd-guide, code-reviewer, security-reviewer, build-error-resolver, e2e-runner, refactor-cleaner, doc-updater, rust-reviewer)
  - **21 skills** em `~/.claude/skills/ecc/`: tdd-workflow, production-audit, verification-loop, etc.
  - **install-state:** `~/.claude/ecc/install-state.json` (148KB) → permite desinstalação limpa
- **Aliases:** `/tdd` não existe → usar skill `tdd-workflow` + agent tdd-guide. `/security-review` → é `/security-scan`
- **Hooks NÃO instalados** (pulei hooks-runtime: 146 scripts + atrito bash/Windows). Adicionar depois com `--modules hooks-runtime` se quiser
- **Decisão: Instalador > Plugin** neste ambiente. Pulei `rules-core` (instalaria TODAS as 20+ linguagens; já temos as 6 manuais). Profiles: developer=656, core=551, minimal=405 ops
- **Clone temporário:** `scratchpad/ECC` (v2.0.0, +node_modules) — descartável; re-clonar p/ reinstalar/atualizar
- **Customização PT-BR:** campo `description:` das 21 skills em `~/.claude/skills/ecc/*/SKILL.md` traduzido p/ português (aspas duplas, frontmatter íntegro). ⚠️ Será SOBRESCRITO numa reinstalação/atualização do ECC — re-rodar `scratchpad/translate-skills.js` se preciso. Guia de referência: `C:\PROJETOS\ECC_SKILLS_PT-BR.md`

## O Que É

ECC = Everything Claude Code — framework que padroniza como Claude Code funciona em seus projetos via:
- **Regras globais** (`~/.claude/rules/{common,typescript,java,python,rust}/`)
- **Config por projeto** (`.claude/settings.json` + `.claude/hooks/hooks.json`)
- **Fluxos automáticos** (`/ecc:plan`, `/tdd`, `/code-review`, `/security-scan`)

## Benefícios por Projeto

| Projeto | Benefício Principal | Ganho |
|---------|---------------------|-------|
| **Migrador Web** | Sem console.log/System.out em produção | Menos bugs em deploy |
| **Java x17** | Isolamento StepBase/ClienteX + testes obrigatórios | Segurança de refactor |
| **RTK** | Token accuracy validated + unsafe blocks justified | Confiança em otimizações |
| **Python** | Type hints + logging estruturado automático | Código mais robusto |
| **BI** | TypeScript + Python coordenados | Consistência |

## Timeline (8 Fases)

```
Fase 1 (22-23 jun): Plugin global + regras globais em ~/.claude/rules/
Fase 2 (23-25 jun): Migrador Web piloto
Fase 3 (25-27 jun): 1 Java Migration piloto
Fase 4 (27-28 jun): RTK piloto
Fase 5 (29 jun-3 jul): 14 Java Migrations restantes (script/paralelo)
Fase 6 (3-5 jul): Python Tools + Relatório BI
Fase 7 (5-6 jul): Validação + Documentação
Fase 8 (contínuo): Feedback + Iterate
```

## Documentação Criada

- **COMECE_AQUI.md** — Mapa de navegação (5 min)
- **ECC_RESUMO_EXECUTIVO.md** — Visão geral (15 min)
- **ECC_SETUP_LC_SISTEMAS.md** — Guia técnico completo (30 min)
- **ECC_TEMPLATES_PROJEKTOS.md** — Templates prontos (5 min, referência)
- **ECC_PLANO_IMPLEMENTACAO.md** — Plano fase a fase (20 min, guia)

## Risco & Mitigação

| Risco | Mitigação |
|-------|-----------|
| Avisos demais (ruído) | Testar 3 pilotos primeiro, customizar por projeto |
| Divergência entre repos | Implementar gradualmente, documentar, `.claude/settings.json` commitado |
| Quebrar build | Hooks são avisos (não bloqueadores), fácil desabilitar |
| Curva aprendizado | Documentar em `CLAUDE.md` de cada projeto, regras têm "por quê" |

## Decisão Requerida

**Ponto de Decisão (22 jun):**
- [ ] **Seguir** com Fase 1 (plugin + regras globais)?
- [ ] **Não seguir** por quê? (bloqueadores?)
- [ ] **Customizar** antes de começar?

**Próximo passo:** Ruan lê ECC_RESUMO_EXECUTIVO.md + ECC_SETUP_LC_SISTEMAS.md seções 1-5 → Decide se vai adiante.

## Contexto Relacionado

- `[[feedback_isolamento_sistemas.md]]` — Critical para Java Migrations (isolamento StepBase)
- `[[feedback_workflow.md]]` — Padrões de dev que ECC reforça
- `[[project_migrador_web.md]]` — Contexto Next.js + Java Worker
- `[[project_java_migrations.md]]` — Contexto 17 projetos Swing
- `[[project_rtk.md]]` — Contexto Rust token killer

## Próximos Passos Internos

1. Ruan faz leitura segura (Estilo 2 recomendado)
2. Ruan coleta dúvidas/concerns
3. Ruan toma decisão: implementar ou não?
4. Se SIM: Fase 1 segunda-feira
5. Se NÃO: Documentar por quê, remoção arquivos ECC_*.md
