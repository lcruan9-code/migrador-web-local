---
name: project_wyd_imperium
description: "WYD Imperium — app de gestão de contas da guilda (Next.js + Postgres), reconstruído de protótipo Claude Design para produção (Vercel + Render)"
metadata: 
  node_type: memory
  type: project
  originSessionId: fc20e0b1-de75-4bdc-88cd-ad72d879b85b
---

App **WYD Guild Imperium management system**. Origem: protótipo Claude Design (`Sistema WYD Imperium.dc.html` + `support.js`, dados mock em memória). Em 2026-06-23 foi reconstruído como app real.

**Pasta do app:** `C:\PROJETOS\Ruan\NETBEANS - COWORK\WYD Guild Imperium management system\imperium-app` (repo git próprio; o protótipo `.dc.html` fica na pasta-pai como referência).

**Stack/arquitetura:** Next.js 16 (App Router, TS) — UI + rotas /api juntas → **Vercel**. **PostgreSQL no Render** (blueprint `render.yaml`, plano free, via repositório GitHub). Deps: `pg`, `bcryptjs`, `jose`.

**Domínio:** papéis ADMIN/MEMBRO. `users` (nome, role, senha_hash), `accounts` (login, senha, senha_interna, classe FOEMA/BM/TK/HT, especializacao, status DISPONIVEL/EM_USO, user_id), `coletas` (histórico). Admin: CRUD contas + liberar + histórico. Membro: ver disponíveis, coletar (vincula a si), ver as próprias.

**Decisões de segurança:**
- Login: hash **bcrypt**; sessão = **JWT** em cookie httpOnly (`lib/auth.ts`).
- Senhas das contas de jogo são **reveláveis** → cifradas em repouso com **AES-256-GCM** (`lib/crypto.ts`, chave de `CREDS_KEY` via scrypt). NÃO usar hash nelas. Se `CREDS_KEY` mudar, as senhas já cifradas ficam ilegíveis.
- API impõe papel no servidor; membro só recebe credenciais das contas que são dele.

**Env vars:** `DATABASE_URL`, `JWT_SECRET`, `CREDS_KEY` (secrets já gerados em `.env.local`, gitignored), `NEXT_PUBLIC_GUILD_NAME/REINO/SERVIDOR`. `.env.example` versionado.

**Seed:** `npm run db:init` (scripts/init-db.mjs) — idempotente (só popula se vazio); recria os 4 usuários / 12 contas / 3 coletas do protótipo. Logins demo: Imperador/imperium (ADMIN), Kaorin|Drako|Selena / guild (MEMBRO).

**Status (2026-06-23): EM PRODUÇÃO E FUNCIONANDO.**
- Repo privado: `github.com/lcruan9-code/imperium-app` (branch main).
- Projeto Vercel: `ruan-paivas-projects/imperium-app`, conectado ao repo (auto-deploy no push).
- **URL de produção: https://imperium-app-eosin.vercel.app**
- Postgres Render `imperium-db` (Oregon, free) provisionado via blueprint; db:init rodado (seed ok).
- Validado por smoke test: login admin/membro, decrypt das senhas (CREDS_KEY ok), histórico, bloqueio 403 p/ membro, isolamento de credenciais (membro não vê senha de conta alheia).

**GOTCHA Vercel env vars:** `vercel env add` cria a var como tipo **Sensitive** → `vercel env pull` retorna VAZIO (não dá pra ler de volta) — isso NÃO significa que está vazia. E o **pipe do PowerShell** (`'val' | vercel env add`) entrega valor VAZIO; use **Git Bash** com `printf '%s' "$val" | vercel env add NAME production` (PATH += `/c/Users/ruanl/AppData/Roaming/npm`). Verificação real = redeploy + testar a API.

**AVISO Render free Postgres:** expira/é apagado ~30 dias após criação (≈ 2026-07-23) no plano free. Para manter dados, subir para plano pago (~US$7/mês) antes disso.

**Atualização 2026-06-23 (2ª rodada):** login removeu "Acesso rápido (demo)" e o nome do servidor (login + cabeçalho; só REINO permanece). Início limpo: base resetada (sem dados demo) com **um único admin, login/senha `admin`/`admin`**. Quem loga no admin troca o próprio acesso via botão "Alterar acesso" → modal → `PATCH /api/auth/credentials` (reemite sessão). Seed/`db:reset` agora são admin-only (`scripts/reset-admin.mjs`, `npm run db:reset`; aceita ADMIN_LOGIN/ADMIN_SENHA). NÃO há mais membros demo — fluxo de membro precisa de CRUD de usuários (a fazer, se quiserem que membros coletem contas).

**Atualização 2026-06-23 (3ª rodada — coleta pública):** página **`/coletar`** (sem login, pública) — painel de TODAS as contas (sem credenciais, só classe/espec/status), pega uma disponível informando nome + servidor de origem → recebe as credenciais na hora (modal) e a conta vira EM_USO imediatamente (trava `FOR UPDATE` contra coleta simultânea; 2º pega → 409). Rotas: `GET /api/public/accounts`, `POST /api/public/accounts/[id]/collect` (sem auth; coleta com user_id NULL). Painel atualiza por polling (8s). Admin tem botão "Copiar link de coleta" no cabeçalho. Link p/ compartilhar: **https://imperium-app-eosin.vercel.app/coletar**. Sem gate de acesso (qualquer um com o link pega) — pode-se adicionar um código simples depois se quiserem.

**Atualização 2026-06-24 (4ª rodada — feita pelo Ruan em casa, commits 5164b97/9351a81/2521a48):** schema cresceu: `accounts.servidor` (INFINITY|ROGUE, default INFINITY), `coletas.data_entrega`, tabela `settings` (key/value). Novidades: senha de acesso ao `/coletar` (hash bcrypt em settings `coletar_senha_hash`; rotas `coletar-status`/`coletar-login`/`coletar-password`; `lib/coletar-auth.ts`), "Entregar" conta no `/coletar` (release público + `data_entrega`), filtro por servidor no `/coletar` (?servidor=), copiar credencial no card admin, exportar histórico em Excel (`lib/export.ts`), `ShareLinkModal`/`ColetarPasswordModal`, `.vercelignore`. Base de PROD **já migrada** (tem as colunas/tabela novas) e consistente com o código. Estado em 2026-06-24: users=1 (admin), accounts=2 (ursadas4 INFINITY EM_USO, xathena ROGUE DISPONIVEL), coletas=5, settings tem coletar_senha_hash. Obs.: coletas antigas marcadas inativas estão com `data_entrega` nulo (path de entrega antigo). HEAD sincronizado neste micro = 2521a48.

**Atualização 2026-06-24 (5ª rodada — sessões):** sessão de **10 min** (admin cookie `imperium_session` e gate `/coletar` cookie `coletar_access`; antes 7d/30d). **Troca de senha derruba todas as sessões abertas:** o JWT carrega `pv` = fingerprint sha256(hash_senha).slice(16); `getSession` (admin) lê `users.senha_hash` e `hasColetarAccess` lê `settings.coletar_senha_hash`, recomputam o fingerprint e comparam — se a senha mudou, cai. `createSession(user, senhaHash)` agora exige o hash (login passa `user.senha_hash`, credentials passa o novo hash; quem troca recebe cookie novo e segue logado). `api-client` expõe `err.status`; Imperium faz auto-logout checando `/api/auth/me` a cada 60s; `/coletar` volta ao gate de senha ao receber 401. getSession passou a fazer 1 query no banco por request (ok p/ volume baixo). Verificado em prod: sessão antiga cai após troca, quem troca segue, login admin/admin intacto. Commit 3509f72.

**Atualização 2026-06-24 (6ª rodada — banco migrado p/ Neon):** banco movido do Render para **Neon** (free permanente, região São Paulo / sa-east-1). Connection string (pooled, p/ Vercel): `...@ep-long-silence-ac7tiuzv-pooler.sa-east-1.aws.neon.tech/neondb?sslmode=require` (a direct é sem `-pooler`). Migração por cópia fiel via `scripts/migrate-db.mjs` (SOURCE_URL/TARGET_URL → aplica schema + copia users/accounts/coletas/settings; ON CONFLICT DO NOTHING). `DATABASE_URL` trocado no `.env.local` e na Vercel (prod). Validado: login admin/admin, 2 contas com senha decifrando, senha do /coletar e 5 coletas presentes. **Render pode ser desligado.** Obs.: Neon free escala a zero quando ocioso (1ª request após inatividade tem cold start ~1s). Aviso antigo do Render (expira ~30d) não se aplica mais. Commit 0dbb7ff.

**Atualização 2026-06-24 (7ª rodada — uma conta por usuário no /coletar):** sem login individual, cada navegador = um "portador" via cookie `coletar_holder` (UUID, httpOnly, 1 ano; `lib/holder.ts` get/ensure). Nova coluna `coletas.holder_id` (schema.sql com ALTER ... ADD COLUMN IF NOT EXISTS idempotente; aplicada na Neon via db:init). `collectAccountPublic(id, holderId, ...)` bloqueia (409 "Você já está com uma conta...") se o portador tem coleta ativa; grava holder_id. `getHeldAccount(holderId)` → conta segurada com credenciais (`GET /api/public/mine`). `releaseAccountPublic(accountId, holderId)` → só o portador que pegou devolve (senão 403). Página `/coletar`: card "Sua conta" com credenciais + Entregar; botões "Pegar" desabilitados enquanto segura uma. Limitação conhecida: limpar cookies / outro navegador contorna (sem login real não dá 100%). Commit 0b25710. Obs.: `ursadas4` ficou EM_USO com holder_id nulo (coleta de teste antiga) → só admin libera pelo painel.

**Atualização 2026-06-24 (8ª rodada — campo Char):** nova coluna `accounts.personagem` (Char), nullable, ALTER idempotente no schema.sql (aplicada na Neon). No cadastro/edição admin o campo "Char (personagem)" vem ANTES do Login (obrigatório na validação). Exibido como título do card no painel admin (login vira sub-linha) e no `/coletar` (título do card = nome do personagem, ex.: "Star"). Tipos AccountDTO/PublicAccountDTO/HeldAccountDTO + AccountForm ganharam `personagem`; create/update e listPublicAccounts/getHeldAccount incluem. `ursadas4` setada com char "Star". Contas sem char ainda: Ursadas13, xathena (admin preenche editando). Commit ea4bbe5.

**Atualização 2026-06-24 (9ª rodada — ativar/inativar conta):** nova coluna `accounts.ativo BOOLEAN NOT NULL DEFAULT true` (ALTER idempotente; aplicada na Neon). `listPublicAccounts` filtra `ativo=true` → conta inativa NÃO aparece no `/coletar` (mas continua no painel admin, esmaecida com selo "INATIVA"). Botão Inativar/Ativar no card admin (`btn-toggle-off`/`btn-toggle-on`); rota `POST /api/accounts/[id]/active {ativo}` (admin) → `setAccountActive`. AccountDTO.ativo; toggle propagado Imperium→AdminPanel→AccountCard. Verificado em prod. Commit 729b059. (Ruan já cadastrou ~16 contas reais com chars; admin/admin segue.)

**Atualização 2026-07-08 (10ª rodada — histórico zerado p/ teste real):** antes do teste "valendo" da noite, apagadas TODAS as coletas de produção (13 → 0) mantendo intactos os cadastros de contas e o admin. Verificado: nenhuma conta estava EM_USO, então apagar coletas não travou nada (status EM_USO mora em `accounts`, não em `coletas`). Helper criado: `scripts/clean-coletas.mjs` (lê `.env.local` sozinho; dry-run por padrão, só apaga com `CONFIRM=CLEAN`; também libera contas EM_USO→DISPONIVEL se houver). Reutilizável antes de futuros testes. NÃO versionado (fica untracked). Rodar migração/scripts na Neon: `node --env-file=.env.local scripts/<script>.mjs` (Node 24 suporta --env-file).

**Atualização 2026-07-08 (11ª rodada — TIER nas contas):** commit `f6b83f3` (pushed main → deploy Vercel). Nova coluna `accounts.tier SMALLINT NOT NULL DEFAULT 3 CHECK (tier IN (1,2,3))` (ALTER idempotente no schema.sql; aplicada na Neon via init-db). Tier 1 = melhor (topo). Admin define o tier no cadastrar/editar (select 1/2/3) e vê badge de tier no card (T1 dourado, T2 prata, T3 bronze — helpers `tierColor/tierBg/tierLabel` em lib/ui). No **/coletar** as contas agora aparecem em **blocos por tier** (Tier 1→2→3, cada bloco com título colorido + contador "X disp. de Y"); filtro por servidor e regra 1-conta-por-portador seguem iguais. Backend: `tier` em AccountDTO/PublicAccountDTO/AccountForm/AccountInput, validação 1..3 (fallback 3), create/update e `listPublicAccounts` (ORDER BY tier ASC) incluem. As 23 contas de mais cedo caíram p/ **18 contas** (Ruan excluiu ~5 de teste) — todas backfill em Tier 3 no deploy.

**Pendências abertas:** opcional: CRUD de usuários/membros. Ideias especuladas (não implementadas): integração Discord (login OAuth p/ substituir o cookie de portador, webhook de notificação, gate por cargo) e TeamSpeak (depende de acesso ServerQuery/WebQuery no servidor alugado ts3br).
