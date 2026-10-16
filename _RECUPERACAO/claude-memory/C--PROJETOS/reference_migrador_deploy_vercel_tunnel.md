---
name: reference-migrador-deploy-vercel-tunnel
description: "Deploy do Migrador Web: portal na Vercel + worker nativo no Windows exposto por Cloudflare Tunnel; por que o upload nao pode passar pelo proxy Next"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 1da180ed-c4af-495f-9f54-d7f8c3b160bf
  modified: 2026-09-02T14:02:28.295Z
---

Arquitetura de producao decidida e validada em 2026-09-02.

```
Navegador ─┬─(leve: estados/cidades/status/finalize/cancel)─► Vercel (portal Next 16)
           │                                                     └─proxy─► worker
           └─(PESADO: chunk, chunk-aux, processar, download)───► Cloudflare Tunnel ─► worker
                                                                  Windows, :8080, NATIVO
                                                                  + Docker so p/ as origens
```

## Por que o upload nao pode passar pela Vercel

Funcao serverless da Vercel tem teto de **4,5 MB de corpo por requisicao**. O
portal enviava chunks de **50 MB** por `app/api/chunk/[jobId]/[chunkIndex]`
(que faz `request.arrayBuffer()`), e o `.sql` gerado (centenas de MB) voltava
por `app/api/download`. Os dois estouram. Solucao: essas chamadas vao **direto
ao worker**; so as leves continuam no proxy (assim o `X-Admin-Senha` nao vai
para o navegador).

## O que mudou no codigo

- `portal/src/lib/migracaoApi.ts`: `BASE_WORKER` (de `NEXT_PUBLIC_WORKER_URL`,
  vazia = mesmo dominio) + helper exportado **`urlPesada(caminho)`**. Aplicado
  em chunk, chunk-aux, processar e `urlDownload`.
- `portal/src/app/classico/page.tsx` e `portal/src/app/excel/page.tsx`: importam
  `urlPesada` e envolvem os mesmos endpoints. Em `classico` tambem corrigido o
  `workerBase`, que ignorava `NEXT_PUBLIC_WORKER_URL` quando ela existia.
- O worker **ja tinha CORS** (`Access-Control-Allow-Origin: *` em
  `AppWorker.java:1847` + `OPTIONS` em todos os handlers). Nada a fazer la.

Rede de regressao: `node scripts/teste-contrato-api.mjs` (compara a lib nova com
as telas legadas; envolver com `urlPesada` preserva as strings `/api/...` que
ele procura).

## Pegadinha: `NEXT_PUBLIC_*` e inlinada em BUILD TIME

Trocar a URL do tunel exige **novo deploy**, nao basta editar a env na Vercel.
Conferir depois do deploy procurando o host do tunel dentro de
`/_next/static/chunks/*.js`.

## Firebird do worker e auto-contido (nao depende de instalacao)

Verificado: nenhum caminho para `C:\Program Files\Firebird`; tudo resolve de
`worker-java/FIREBIRD/<versao>` (`AppWorker.java:1285`). PATH sem Firebird,
sem chave `HKLM\SOFTWARE\Firebird Project`, sem env `FIREBIRD`, e as runtimes
VC++ estao dentro da pasta do bundle. **Pode desinstalar o Firebird da maquina.**
Barreira: `java -cp "bin;lib/*" br.com.lcsistemas.syspdv.firebird.EngineEmbeddedSmoke <arquivo.fdb>`.
Por isso o worker fica **nativo** no Windows (NSSM) e nao em container Linux —
portar os 4 engines embedded seria projeto proprio. Ver [[reference_gfil_migracao]].

## Limites medidos

- Chunk de **50 MB pelo Cloudflare Tunnel: HTTP 200 em 15,5s**. O teto de ~100 MB
  por requisicao da Cloudflare nao incomoda com chunk de 50 MB.
- `LIMIAR_CHUNK` segue 80 MB (abaixo disso vai em requisicao unica) — ainda
  dentro dos 100 MB, mas e a margem mais apertada do desenho.

## Estado (2026-09-02)

- Vercel: projeto `ruan-paivas-projects/migrador-web` -> `migrador-web-delta.vercel.app`.
  **Ligado ao GitHub** (repo `lcruan9-code/migrador-web-local`, Root Directory
  `portal`, branch de producao `main`). O Root Directory nasceu como `.` no
  `vercel link` e PRECISOU ser corrigido via API (`PATCH /v9/projects/{id}`) --
  com `.` o build por git quebra, porque a raiz do repo nao tem package.json.
- Worker: deploy por **self-hosted runner** (`.github/workflows/deploy-worker.yml`).
  Runner da nuvem nao serve: sem porta aberta (tudo via tunel), nao ha SSH.
  Producao do worker fica em pasta separada da copia de dev.
- Tunel ainda e' **quick tunnel** (hostname novo a cada boot). Tarefa agendada
  "Migrador Web - Publicar" roda no logon (+40s) e republica. Ciclo medido
  ponta a ponta: **57s**.

## BLOCKED na Vercel: autor do commit nao identificado

Deploy por git ficou `BLOCKED` sem mensagem. Causa: `git user.email` e'
`ruan.paiva@lcsistemas.com.br`, que **nao esta cadastrado na conta do GitHub** ->
o GitHub nao atribui o commit a nenhum usuario (`githubCommitAuthorLogin`
ausente) -> a Vercel nao confirma que o autor e' membro e bloqueia.
Correcao: cadastrar o e-mail em GitHub > Settings > Emails (ou trocar o
`user.email` do repo para o e-mail da conta Vercel).
Diagnostico: `meta.githubCommitAuthorLogin` no `GET /v13/deployments/{url}`.

## CI do worker: 4 armadilhas medidas (2026-09-02)

1. **O runner mata a arvore de processos do job.** Subir o worker com
   Start-Process de dentro do job fazia o /health passar, o job fechar VERDE e o
   worker morrer logo depois - falha disfarcada de sucesso. Solucao: tarefa
   `Migrador Web - Worker` (sem gatilho), disparada por `schtasks /Run`.
   O `Publicar-Producao.ps1` usa a MESMA tarefa: um unico caminho de subida.
2. **Label com caixa diferente prende o job.** O runner se auto-rotula `Windows`
   (maiusculo); `runs-on: [self-hosted, windows, migrador]` deixou o job 7 min em
   *queued* com o runner online e ocioso. Nenhum log local mostra isso - so
   `gh api repos/<owner>/<repo>/actions/runners`. Hoje: `[self-hosted, migrador]`.
3. **Runner como servico nao sobe**: `--runasservice` (conta SERVICO DE REDE) da
   erro 1068 sem dependencia configurada; e essa conta nao alcanca o pipe do
   Docker Desktop. Roda por tarefa de logon.
4. **`cmd` nao acha .bat do diretorio atual** nesta maquina
   (`NoDefaultCurrentDirectoryInExePath=1`): `run: build.bat` morria em 0,06s.
   Usar `.uild.bat`.

Bonus (defeitos antigos do `build.bat` que so o CI expos): tinha o caminho
absoluto da pasta de dev fixo dentro dele (o CI compilaria os fontes do PC do dev
em vez do commit), e a checagem `if %ERRORLEVEL%` vinha DEPOIS do
`del sources.txt`, lendo o resultado do del - compilacao quebrada passava como
sucesso. Ambos corrigidos com ancoragem em `%~dp0`.

**Licao geral:** status verde no GitHub nao prova servico no ar. Conferir a
maquina depois do job.

## Root Directory "portal" quebra o `vercel --prod` do CLI

No primeiro boot real o script falhou em:
  "The provided path ...\portal\portal does not exist"
O projeto tem Root Directory = `portal` (obrigatorio para o build por git achar
o package.json) e o CLI roda de dentro de `portal/` e SOMA o root. As duas
coisas sao incompativeis. O script passou a criar o deployment pela **API**
(`POST /v13/deployments` com `gitSource {repoId, ref:main}`), lendo projectId e
orgId de `portal/.vercel/project.json` e o token de
`%APPDATA%\xdg.data\com.vercel.cli\auth.json`, e espera `readyState=READY`.
Isso tambem tornou o Deploy Hook opcional.

## Teste de reboot real (2026-09-02, 15:29)

Maquina reiniciada, nada aberto na mao. Tempos a partir do disparo da tarefa:
worker de pe em 5s, tunel novo em 13s, health pelo tunel em 1s (o DNS 8.8.8.8
resolveu a cegueira medida antes), envs atualizadas em 30s. So o passo final
falhou, pelo caso do portal\portal acima - corrigido e revalidado: deployment
READY em 42s e a URL no bundle publicado batendo com o tunel vivo.

O `trap` do script provou-se: a falha apareceu como "FALHOU (linha 280)" no log
em vez de truncar em silencio, que era o comportamento anterior.

## Validado com migracao REAL (2026-09-02)

Sistema syspdv, `SYSPDV_SRV.FDB` de **1838 MB**: subiu em **37 chunks de 50 MB
pelo tunel Cloudflare**, sem falha. Isso valida a decisao central do desenho -
upload direto ao worker; pela Vercel teria barrado no primeiro chunk (teto de
4,5 MB). 20 steps OK: 11.474 produtos, 592 clientes, 828 receber, 2391 pagar,
557 grupos de tributacao.

No mesmo log, o `SaneadorTamanho` apareceu funcionando em producao:
`cliente.rg excede 17 caractere(s): "0000000000000000000" -> "" (valor
ajustado, registro mantido)` - antes esse registro era rejeitado.

Nao confundir com falha: `CstCfopStep` insere 0 POR DESENHO (so monta mapas em
ctx para o ProdutoStep; quem grava tributacao e' o GrupoTributacaoStep).

## Passos manuais pendentes (deploy/README.md tem o passo a passo)

1. (opcional) Deploy Hook da Vercel -> `deploy/deploy-hook.txt`; sem ele a API ja resolve
2. Conferir se o e-mail cadastrado no GitHub destravou o deploy por git
   (o commit 0b75e98 ficou BLOCKED por autor nao identificado)

Runner: JA instalado e validado - pipeline push -> compila -> smokes -> worker
reiniciado fechou verde com o worker sobrevivendo ao fim do job.

Ver [[project_migrador_web]], [[feedback_next_build_quebra_dev]] e
[[feedback_git_local_only]] (a regra de git mudou POR PROJETO por causa disto).
