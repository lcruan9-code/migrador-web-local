---
name: reference_migrador_repo_ativo
description: "O repo ativo do migrador é migrador-web-local (NÃO migradorweb-deploy, que é espelho defasado)"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 6f322e3f-70bd-45fe-b658-2ebef30b117f
  modified: 2026-09-03T17:59:30.039Z
---

Existem dois diretórios do migrador web. O **ativo** é:

`C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local`
(remote `backup` → github.com/lcruan9-code/migrador-web-local.git)

`C:\PROJETOS\Ruan\migradorweb-deploy` (remote `origin` → migradorWEB.git) é **espelho
defasado** — último commit "chore: sync current state". Não planejar nem editar nada lá.

**Como confirmar em 5s:** `git log --oneline -3` nos dois. O ativo tem commits
específicos e recentes (`fix(syspdv)`, `fix(lcweb)`, `fix(seguranca)`).

**Fatos do projeto ativo** (o defasado difere em todos):
- **Sem Dockerfile.** Deploy = `deploy/Publicar-Producao.ps1` + Cloudflare Tunnel,
  worker nativo no Windows. Ver [[reference_migrador_deploy_vercel_tunnel]].
- **JUnit 5.11.4 já em `worker-java/lib/`**, testes em `worker-java/test/`,
  runner `run-tests.bat` (JDK 17), build `build.bat` → `bin/`.
- `build.bat` compila recursivamente `syspdv` e `host_hotline` via PowerShell.
- **Docker já é usado pelo worker** para subir bancos de origem efêmeros:
  `GerenciadorMysqlDump` (mysql:5.7), `GerenciadorPostgres`, `GerenciadorSqlServer`,
  `GerenciadorDigisat`, `GerenciadorFirebird`. Todos com label `migrador-job`,
  porta livre negociada e `limparOrfaos()`.
- Sistema novo se declara em `syspdv/config/RegistroSistemas.java`:
  `MAP.put("<sistema>", new Origem("<tipo>", "<schema>", "<database>"))`.
- Upload grande usa `/api/chunk` + `/api/finalize` (não multipart direto).
- Front do assistente: `portal/src/app/_assistente/AssistenteMigracao.tsx`
  (6 etapas: Sistema → Empresa → Arquivo → Tabelas → Revisão → Migração);
  o antigo é `portal/src/app/classico/page.tsx`.
- Specs e planos em `docs/superpowers/{specs,plans}/`.

Relacionado: [[skill_migrador]], [[reference_portal_assistente]],
[[reference_unificacao_empresas_lc]], [[feedback_git_local_only]]
