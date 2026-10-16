---
name: reference_migrador_integracao_portal
description: "Migrador web ↔ Portal LC — puxar solicitação por id, baixar base anexa, postar no chat (sem IA)"
metadata:
  node_type: memory
  type: reference
  originSessionId: 9a0582b4-3eef-4291-97a9-96110855168d
  modified: 2026-10-08T12:16:54.963Z
---

Feature no [[reference_migrador_repo_ativo]] (migrador-web-local/portal) que conecta o migrador à fila de migrações do Portal LC — **sem IA/MIA, só HTTP**. Isolada, só arquivos novos.

**API do portal** (`portal-api.lcsistemas.com.br`, Spring Boot):
- Login: `POST /autenticacao/login` `{login,senha}` → `{token,usuario,config}`. Token já vem com prefixo `Bearer `, usar verbatim no header `Authorization`. HS512, expira ~4h.
- Dados da solicitação: `GET /api/migracoes?id={id}&size=1` → item com nomeCliente, cnpjCliente, cidadeCliente, estadoCliente, regimeEmpresa, nomeSistemaAntigo, tipoBaseAntiga, tabelasMigrar, tipoRecebimentoBase (ANEXO|LINK), linkRecebimentoBase. (o GET /api/migracoes/{id} NÃO traz cnpj/cidade/uf — usar a lista filtrada.)
- Base anexa (entrada): `GET /file/migracao/baseParaMigracao/{id}` → octet-stream (serve SEM auth). Só para tipoRecebimentoBase=ANEXO; LINK é Drive/externo (fora do escopo v1).
- Postar no chat: `POST /api/migracoes/{id}/mensagens` multipart `idMigracao`, `mensagem`, `files` (≤25MB total). Saída do migrador = exportacaoTabelas.zip (mesmo artefato que baseMigrada no portal).

**Arquivos criados** (portal/src):
- `lib/respostaPadrao.ts` — texto padrão do chat (fonte única client+server)
- `lib/lcPortal.ts` — cliente server-only: login c/ cache de token + retry 401, getSolicitacao, baixarBaseAnexo, postarMensagem
- `app/api/solicitacao/[id]/route.ts` (GET puxar), `.../base/route.ts` (GET baixa base), `.../mensagem/route.ts` (POST chat)
- `app/solicitacao/page.tsx` — tela avulsa (puxar + baixar base + postar resultado); mantida mas a UX principal virou o modal
- **Integrado no wizard**: `_assistente/AssistenteMigracao.tsx` ganhou botão `🔎 Buscar Solicitação` no `card-head` da etapa 1 (estilo `.btn .btn-ghost`, `marginLeft:auto`) que abre um MODAL: digita id → Verificar (GET /api/solicitacao/{id}) → mostra campos (mockup de verificação) + baixar base anexa → "Continuar nas etapas". Estado/função `verificarSolicitacao` adicionados após `modoLc`; tipo local `SolicitacaoPortal` (NÃO importar lcPortal no client — é server-only). Modal inserido antes do fechamento do `.lcw`.
- `.env.local.example` + `.env.local` — LC_PORTAL_API/LOGIN/SENHA.
- ⚠️ **Decisão out/2026**: o Ruan pediu p/ commitar o `.env.local` COM credenciais (force-add, repo é PRIVADO) p/ a Vercel ler no build — commit `50dccd8`. Next carrega `.env.local` também em produção (só ignora em NODE_ENV=test), então o deploy do migrador-web-delta.vercel.app passa a ter as credenciais sem mexer no painel. Dívida de segurança: segredo fica no histórico do git; ideal depois mover p/ Environment Variables da Vercel E ROTACIONAR a senha. Deploy é por push na branch main (remote `backup` = github lcruan9-code).
- **"Usar na migração →"** (commit 20a13e3): o modal passou de só-verificação p/ emendar no wizard. Sugere o sistema via `buscarSistemas(nomeSistemaAntigo)` (ex "SYSON PDV"→catálogo, casou com label "SYSON PDV" Ok), e ao clicar: `selecionarSistema`, `setRegime` (SIMPLES se regimeEmpresa contém "SIMPLES", senão NORMAL), `setUf(estadoCliente)`, `setCidade(cidadeCliente)`, e p/ ANEXO baixa `/api/solicitacao/{id}/base` → `new File()` → `setArquivo`; fecha modal e `setEtapa(0)` p/ confirmar. Empresa do wizard = uf/cidade/regime (NÃO tem campo CNPJ — nasce com o LC). Validado ao vivo com 5228: etapa1 SYSON PDV selecionado, etapa2 CE/VARJOTA/Simples. Carga da base só testada no endpoint (5228 é LINK).
- **Fix (commit 1748a62)**: "Usar na migração" ANTES parava na etapa 1 (parecia não fazer nada, card do sistema sumia no meio de 831); AGORA `setMaxEtapa(max(m,1))` + `setEtapa(1)` → avança p/ Empresa já preenchida (Sistema fica visitado p/ conferir). Download da base isolado em try/catch próprio: se falhar NÃO trava o avanço, só `setErro(...)` pedindo p/ anexar na etapa Arquivo (cobre teto ~4,5 MB da Vercel).
- **Validado na Vercel (migrador-web-delta)**: 5228 (LINK) → avança Empresa CE/VARJOTA/Simples, SYSON PDV selecionado. 5221 (ANEXO, Host-Hotline, FB2.5.9) → sugeriu "Host — Hotline" Ok, avançou ALTAMIRA/PA/Simples E carregou a base sozinha na etapa 3 (1791232898301-HOST.rar, 4,6 MB — passou pela Vercel). Fluxo pronto até "Iniciar migração" (não disparado).
- Pendente: live-test do fallback com base GRANDE (>limite Vercel); download de LINK/Drive; postar resultado no chat ao fim; mover segredo p/ Vercel env + rotacionar.

**Decisões (out/2026):** credencial em .env; botão por id digitado; só posta no chat (NÃO muda status); só ANEXO nesta v1; LINK/Drive fase 2. Next 16.2.4 (params é Promise, await). Ainda não testado ao vivo (falta preencher .env.local).

⚠️ Os arquivos `file/migracao/*` do portal são públicos sem auth (qualquer id baixa a base do cliente) — vazamento a reportar ao time do portal.
