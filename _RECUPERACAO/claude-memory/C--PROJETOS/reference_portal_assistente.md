---
name: reference_portal_assistente
description: "Portal do migrador: novo front em etapas na rota /assistente (tema claro LC) — aditivo, back intocado; libs compartilhadas + teste de contrato"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-08-21T12:29:09.627Z
---

**Novo front do Migrador (ago/2026, commits 3f6890e + 0ff9b0e):** interface guiada em **6 etapas**, hoje na **rota principal `/`** (e tambem em `/assistente`); a tela anterior segue intacta em **`/classico`**. Implementacao em `app/_assistente/AssistenteMigracao.tsx` (pasta `_` nao gera rota) e rotas finas em `app/page.tsx` e `app/assistente/page.tsx`. Portal do migrador, tema **claro LC** (logo laranja + roxo #6E3FA6), cobrindo os DOIS fluxos: banco (Firebird/Postgres/SQL Server/MySQL) e **planilha Excel**. Nasceu do protótipo `migrador-web-local/portal-visual-teste.html` (HTML standalone aprovado pelo Ruan).

**Estratégia = ADITIVA (o back não pode parar):** só arquivos NOVOS —
- `portal/src/lib/catalogoSistemas.ts` (catálogo de sistemas/grupos de tabelas com `requires`, campos+sinônimos do Excel, `autoMapearColunas`, `ESTADOS_DEFAULT`)
- `portal/src/lib/migracaoApi.ts` (cliente HTTP: mesmos endpoints/campos/chunks das telas atuais; funções puras `montarCorpoFinalize`/`montarFormData`)
- `portal/src/app/assistente/{page.tsx,assistente.css}`
- `portal/scripts/teste-contrato-api.mjs`
**ZERO alteração** em `app/page.tsx`, `app/excel/page.tsx`, `app/api/**`, `lib/worker.ts`, `worker-java/**`. Rotas `/` e `/excel` seguem no ar como estavam.

**Armadilhas resolvidas (valem p/ próximas telas):**
- No App Router **CSS importado é GLOBAL** → todo o CSS novo é escopado em `.lcw` (variáveis em `.lcw`, não `:root`); verificado que `/excel` mantém o tema escuro sem vazamento.
- Next 16 + **React Compiler**: `useMemo`/`useCallback` manuais dão erro de lint (`react-hooks/preserve-manual-memoization`) → escrever cálculo direto, o compiler memoiza. Também proíbe `setState` sincrono no corpo de `useEffect` (`react-hooks/set-state-in-effect`) → mover pra dentro do async.
- Link interno precisa ser `next/link` (`@next/next/no-html-link-for-pages`).
- `preview_start`/launch.json falha com caminho contendo espaços → subir `npm run dev -- -p 3210` via Bash em background e abrir por URL.
- Pré-existentes (NÃO causados pela mudança, não corrigidos): 2 erros de lint em `app/excel/page.tsx` (set-state-in-effect linha ~255, `<a>` p/ `/` linha ~474) e 1 warning `<img>` em `app/page.tsx`.

**Contrato com o back (nunca renomear):** `/api/estados`, `/api/cidades?uf=`, `/api/chunk/{uuid}/{i}`, `/api/chunk-aux/{uuid}/{ldf}/{i}`, `/api/finalize/{uuid}`, `/api/processar`, `/api/status/{jobId}`, `/api/download/{jobId}`, `/api/cancel/{jobId}`; campos `sistema/uf/cidade/regime/filename/cnpjDestino/gruposSelecionados/tabelas/gerarLcWeb/arquivo`; chunk 50MB (banco) e 40MB (planilha), limiar 80MB (ou existir .LDF) p/ upload fatiado, polling 2s; Excel envia `{produtos,clientes,receber}` com `sistema:"excel"` e `filename:"planilha.json"`. Rodar `node scripts/teste-contrato-api.mjs` (dentro de portal/) para provar que o front não divergiu.

**Fase D CONCLUIDA (ago/2026):** `/` = assistente, tela antiga em `/classico` (movida com `git mv`, zero edicao), teste de contrato passou a comparar contra `app/classico/page.tsx`. **Pendente:** deduplicar — `app/classico/page.tsx` e `app/excel/page.tsx` ainda tem copias locais do catalogo de sistemas/campos; quando o assistente estiver validado em producao, faze-las importar de `lib/catalogoSistemas` (ou remover o /classico). Ver [[project_migrador_web]], [[feedback_git_local_only]] (não subir sem pedido).

**Carrossel do seletor de sistemas (2026-09-01, commit `850a66d`):** a etapa 1 mostra no maximo **12 sistemas por pagina** por categoria (`SISTEMAS_POR_PAGINA` em `catalogoSistemas.ts`, com `sistemasDoGrupo`/`paginasDoGrupo`/`nomesResumidos`), em **ordem alfabetica** — e a ordem que define a quebra de paginas. Moldura `.carousel` + trilho `.ctrack` com `translateX` (o slide anima porque o transform vem do estado React, sem tocar no DOM). A altura da moldura acompanha a pagina ativa via ref+effect que so escreve `style.height` (nao e setState, entao passa no react-hooks/set-state-in-effect). Regra de UX combinada com o Ruan: **quatro sinais redundantes** de que existe pagina a frente (contador `14 sistemas · pagina 1/2`, destaque roxo na seta da direita, bolinhas, e texto citando os nomes que faltam) — o medo era o usuario concluir que o sistema dele nao esta na lista. Categoria de pagina unica nao ganha seta nem bolinha. Fluxo usado: desenhar no `mockup-front-atual.html` (retrato funcional do front, CSS copiado verbatim do `assistente.css`), aprovar, depois portar.
