---
name: Projeto Migrador Web — Pasta Canônica
description: Portal SaaS de migração de dados — Next.js (porta 3000) + Worker Java (porta 8080). Suporta origem Firebird (binários bundled) e PostgreSQL (Docker multi-versão). Tem fila de migração, limpeza automática e portal admin.
type: project
updatedAt: 2026-06-05
originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---
## REGRA ABSOLUTA — PASTA DE TRABALHO
**Trabalhar SOMENTE em:** `C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\`
- `worker-java/src/br/com/lcsistemas/syspdv/` — pacote principal (todos os sistemas novos entram aqui)
- `worker-java/src/br/com/lcsistemas/host_hotline/` — gêmeo (Hotline)
- `portal/` — Next.js (TypeScript, porta 3000); `/admin` é o portal admin separado
- `worker-java/build.bat` compila `syspdv` + `host_hotline` (JDK 17). NÃO precisa mexer p/ steps novos.
- **NUNCA** editar projetos standalone legados (sgbr-migration, gdoor-migration, etc.)
- Docs vivos: `migrador-web-local/MEMORIA.md` e `migrador-web-local/docs/PLANO_POSTGRES.md`

## Arquitetura
```
Portal Next (3000) → /api/* (proxy) → AppWorker (8080) → fila → MigracaoEngine
  [2-3] sobe ORIGEM:  Firebird (bundled em FIREBIRD/)  OU  Postgres (container Docker)
  [4-5] Steps (JDBC origem → INSERT no H2 staging schema lc_sistemas / banco_novo.sql)
        → SqlFileWriter → TabelasParaImportacao.sql (MySQL 5.5.38) → /api/download/{jobId}
```
- Proxies Next existentes: /api/processar, /api/status, /api/download, /api/chunk, /api/finalize, /api/estados, /api/cidades, /api/metrics, /api/admin/config, /api/admin/jobs, /api/admin/historico.
- Worker carrega drivers via Class.forName (compila sem o jar). lib/ tem jaybird, h2, mysql, mariadb, mssql e **postgresql-42.7.4.jar**.

## Diagnóstico de origem (verificar "faltou X" numa migração)
- **Firebird .fdb**: consultar DIRETO com o isql bundled em modo embedded (sem subir servidor). Versão ODS pelo header (offset 18: `ods & 0x7FFF` → 11=FB2.5, 12=FB3.0, 13=FB4.0/5.0). Ex.: `& "worker-java\FIREBIRD\Firebird-2.5.9.manual\bin\isql.exe" -u SYSDBA -p masterkey -i diag.sql -o out.txt "C:\...\DADOS.FDB"` com `$env:FIREBIRD` = pasta da versão. Rodar COUNT/GROUP BY nas tabelas + `RDB$RELATIONS WHERE RDB$SYSTEM_FLAG=0` p/ listar tabelas.
- **Regra**: antes de "corrigir" um step que trouxe pouco, confirmar nos DADOS da origem se é bug ou se a origem só tem aquilo. Caso PRODO (jul/2026): "não veio contas a receber" → `CRECEBER` tinha só 1 registro (46 vendas, todas à vista Dinheiro/Pix/1 cartão); a migração estava 100% correta, nada a corrigir.
- **DIGISAT (Mongo)**: `restore_to_mongo.py` num `mongo:7` Docker + Studio 3T (ver [[reference_digisat_mongo]]).

## Sistemas (FabricaMigracao.java + RegistroSistemas.java)
| sistema= | Origem | Adaptador | Tabelas/Schema origem |
|---|---|---|---|
| hotline | Firebird | MigracaoHostHotline | host_hotline |
| clipp | Firebird | MigracaoClipp | ESTOQUE/FORNECEDOR/CLIENTE |
| gdoor | Firebird | MigracaoGdoor5 | ESTOQUE/FORNECEDOR/CLIENTE (auto-troca FB 2.5/4.0/5.0 por ODS) |
| sgbr | Firebird | MigracaoSgbr | T-prefix (TESTOQUE/TFORNECEDOR/...) |
| **conectpdv** | **Firebird** | **MigracaoConectPdv** | CADASTRODESCRICAO(produto)/FORNECEDOR/SETORES(categoria)/FABRICANTES/CLIENTE/CONTA(receber); SEM NCM/CEST/CST; un corrige '5'→'UN'; produto.id=CODIGO |
| **arpa** | **Postgres** | **MigracaoArpa** | schema **public** do dump; 15 steps; cidade por CEP; CST por st_fora+regime |
| **gestores** | **Postgres** | **MigracaoGestores** | schema **public**; SEM PAGAR, SEM CST; cidade por nome+UF; v12 |
| **trido** | **Postgres** | **MigracaoTrido** | auto-peças; schema **public** (v9.4); produto=pecas; unidade=pecas.unidade; CST por cod_classesimpostossaida (=5 trib/senão ST); SEM receber/pagar; **obs→ref_cruzada1** |
| **vrsystem** | **SQL Server** | **MigracaoVrSystem** (a fazer) | E-Trade/VR System; schema **dbo**, DB anexado "vr_system"; .MDF/.LDF ou .BAK |
| demais | Firebird | MigracaoSyspdv | PRODUTO (fallback) |

`RegistroSistemas.origem(sistema)` → tipo ("firebird"|"postgres"), schema, database. Default=firebird (preserva tudo). Postgres: arpa→public, gestores→public.

## Origem PostgreSQL (Docker, multi-versão) — infra pronta
- **Pré-requisito: Docker** (Desktop no Windows / engine no Linux). Sem Docker, Postgres não roda.
- `postgres/DetectorPostgres` — lê versão do header do .backup (custom PGDMP) → tag imagem (9.x→9.x; 10+→major).
- `postgres/GerenciadorPostgres` — `docker run postgres:<v>` com **`-p 127.0.0.1:<porta>:5432`** (retry de porta p/ faixa reservada do **WinNAT** no Windows), `pg_restore -n <schema> --no-owner --no-privileges`, espera pg_isready, teardown (`docker rm -f`), `limparOrfaos()` por label no startup.
- `MigracaoConfig`: `tipoOrigem` (default firebird), `pgBackupPath/pgSchema/pgVersaoForcada/pgHost/pgPorta/pgDatabase/pgUsuario(postgres)/pgSenha(migrador)`, `buildUrlPostgres()`. `MigracaoEngine` ramifica só nos passos [2]/[3]; resto idêntico.
- **Técnica p/ achar schema/colunas reais SEM dados:** subir postgres:<v>, `pg_restore --list` (acha schema; tabelas costumam estar em **public**, não no nome do produto) + `pg_restore --schema-only` + query em information_schema. Comandos docker rodam via PowerShell com dangerouslyDisableSandbox.

## Origem SQL Server (Docker, imagem única 2022) — infra pronta (2026-06-05), steps a fazer
- **Decisões**: formatos .BAK **e** .MDF/.LDF; **imagem única** `mcr.microsoft.com/mssql/server:2022-latest` (a nova restaura backups de 2008→2022, não precisa multi-imagem); edição **Express** (env `MSSQL_EDITION` troca p/ Developer sem recompilar, p/ DB > 10GB); pré-2008 (compat<100) não sobe.
- `tipoOrigem` agora aceita **sqlserver** (firebird|postgres|sqlserver). `MigracaoConfig`: campos ms (msBakPath/msMdfPath/msLdfPath/msHost/msPorta/msDatabase/msUsuario=sa/msSenha/msEdicao) + `isOrigemSqlServer()` + `buildUrlSqlServer()` (`jdbc:sqlserver://...;databaseName=...;encrypt=false;trustServerCertificate=true`). Driver `mssql-jdbc-12.4.2.jre8.jar` já na lib (Class.forName com.microsoft.sqlserver.jdbc.SQLServerDriver).
- `RegistroSistemas`: `vrsystem`→(sqlserver, dbo, "vr_system"). `isSqlServer()`.
- `mssql/DetectorSqlServer` (formato BAK/MDF/LDF) + `mssql/GerenciadorSqlServer` (ciclo Docker isolado, próprio): run 2022 (ACCEPT_EULA, MSSQL_SA_PASSWORD fixa `LcMigr@dor2024X`, MSSQL_PID, `-p 127.0.0.1:<porta>:1433` retry WinNAT), espera health via sqlcmd (tools18→tools fallback, `-C`), **.BAK**=RESTORE FILELISTONLY+RESTORE…WITH MOVE,REPLACE / **.MDF**=docker cp + chown mssql:0 + CREATE DATABASE…FOR ATTACH (ou ATTACH_REBUILD_LOG se sem .ldf), teardown `docker rm -f`, limparOrfaos por nome migrador-ms-.
- `MigracaoEngine`: branch `else if (isOrigemSqlServer())` no [2]/[3] (prepara container + `conectarSqlServer()`), teardown `gerenciadorMs.encerrar` no finally, guard de detecção de versão exclui sqlserver. `AppWorker.buildConfig`: branch sqlserver (fdbPath .bak→msBakPath; .mdf→msMdfPath + acha .ldf no tmpDir). **Worker COMPILA**.
- **Schema REAL do ETrade (probado via Docker)**: VR System moderno (SQL 2017, ver 904→957 no attach). FKs por GUID: `Produto.Marca`→Marca.Ide, `Produto.CEST`→Cest.Ide, `Produto.ClasseImposto__Ide`→ClasseImposto.Ide; `Produto.Classe/Subclasse`(int)→Classes/Subclasses.Codigo. **Preços direto na Produto**: Preco1=venda, Custo1=custo/custo_medio, Preco2/3=venda2/3 (zerados no ETrade). Estoque=Estoque_Atual(Filial=1). `Produto_Fornecedores.Produto__Codigo`→Cli_For__Codigo. `Cli_For.Tipo` C/F (44 C+1 F). ClasseImposto: só Tributado/Substituição/Isento. Receber=Financeiro_Conta R+situação A+Filial__Codigo=1+Tipo=P (11). SEM PAGAR. Contagens: produto 8087, cest 1016, marca 25, subclasses 32.
- **Marcos 1-3 FEITOS (2026-06-05, compilam limpos)**: M1 infra (config/registro/detector/gerenciador/engine). M2 = `MigracaoVrSystem` + 10 steps `VrSystem*` (Ncm/Fabricante/Categoria/Subcategoria/Cest/Fornecedor/Produto/Cliente/Receber) + `VrSystemCidadeResolver` (pacote syspdv.step; mapas via ctx.put "vrMapa*"; CST por ClasseImposto.Nome+regime → id_cst(lc cst.codigotributario) + id_cfop 289/355; GrupoTributacaoStep genérico monta a tributação). FabricaMigracao roteia vrsystem. M3 = portal: opção "E-Trade / VR System", `SISTEMAS_SQLSERVER`, input `multiple` aceita .bak/.mdf/.ldf, `aplicarArquivos` separa .mdf/.bak (file) de .ldf (fileLdf); upload do .ldf via novo `/api/chunk-aux/{jobId}/{filename}` (ChunkAuxHandler grava no chunkDir; finalize só reassembla chunk_*, .ldf fica no tmpDir e buildConfig acha). useChunks força chunk+finalize quando há .ldf.
- **Pendente**: Marco 4 = teste real ponta-a-ponta pelo portal (Docker ON). Reiniciar worker p/ pegar o build.

## Fila de migração + limpeza + admin
- **Fila** (AppWorker): dispatcher FIFO, limite `ConfigRuntime.concorrencia` (env `MIGRACOES_SIMULTANEAS`, default 2). Estado novo `FILA`. `executarMigracaoBloqueante` segura a vaga via CountDownLatch (timeout 2h). ETA = média das últimas 20 durações (persistido em `duracoes.json`; default 900s). `/api/status` retorna posicaoFila/etaSegundos/rodando/aguardando; `/api/fila` agregado público.
- **Limpeza** (ScheduledExecutorService, a cada 1h): remove jobs/temp > `RETENCAO_HORAS` (default 48, editável no /admin) + chunks abandonados; `pruneDocker()` = container prune (só label migrador-job) + image prune (só DANGLING, **nunca -a**) + volume prune.
- **Portal admin `/admin`** (separado do cliente, senha `ADMIN_SENHA` default "lcadmin"): **2 abas**. Aba **Painel** = métricas (CPU/RAM/disco/fila/duração via OperatingSystemMXBean) + **fila detalhada com rolagem** (rodando + aguardando, mostra sistema+arquivo; cada item rodando é **expansível p/ ver o log AO VIVO** via /api/status/{idFull} — `idFull` vem em /api/admin/jobs; refresh a cada 5s; botão Copiar log) + edita config em runtime (concorrência, retenção → config-runtime.json). Aba **Histórico** = lista de migrações passadas (/api/admin/historico), cada uma expansível mostra um trecho (últimas 18 linhas) + botão "Copiar log completo" (busca /api/admin/historico?arq=). Proxies /api/metrics, /api/admin/config, /api/admin/jobs, /api/admin/historico encaminham header `X-Admin-Senha`.
- **Logs salvos em disco** (`logs-migracoes/<yyyyMMdd_HHmmss>_<sistema>_<id8>_<STATUS>.log`): `salvarLogMigracao(job)` é **idempotente** (remove versões anteriores `_<id8>_` antes de regravar → 1 arquivo por job, ts estável = enfileiradoEm) e `synchronized(job)`. Chamado em vários pontos do ciclo p/ o arquivo existir **desde o upload** e refletir o andamento: entrada na fila (iniciarMigracao), início do processamento, **a cada step** (onStepConcluido) e no fim (dispatcher finally). `AdminHistoricoHandler` lista até 100 (mais recente primeiro) e serve conteúdo com guarda anti path-traversal.
- **Log "desde o upload"**: o job só existe após o upload, então a recepção das partes vai p/ um buffer `UPLOAD_LOGS` (Map<jobId,List<String>>) no `ChunkHandler` ("[Upload] Parte N recebida — X MB"); o `FinalizeHandler` drena esse buffer p/ o INÍCIO do `job.logs`. Envio único (`ProcessarHandler`) loga "[Upload] Arquivo recebido (envio único): … em Ks" direto (t0 no começo do handler). `limparJobsAntigos` remove o buffer junto do CHUNK_DIRS abandonado.
- Portal cliente: **LogPanel REMOVIDO da tela do cliente** (logs vão só p/ /admin; estado `logs` ainda coletado internamente p/ derivar status/progresso). Layout usa largura cheia (maxWidth 1800, padding 28/40). Botão "Começar Processamento" só habilita após selecionar ≥1 tabela (`selectedTables.size===0` bloqueia + dica âmbar). Estado FILA mostra "posição N · ~M min · X em andamento". `SISTEMA_GRUPOS_INDISPONIVEIS = { gestores: ["pagar"] }` deixa o grupo PAGAR opaco/não-clicável só p/ gestores (prop `unavailable` no ExtractSection).
- **Modal de status (page.tsx)**: upload agora via `xhrUpload()` (XMLHttpRequest com `upload.onprogress` — `fetch` NÃO emite progresso). Estados `uploadPct`/`uploadInfo`/`modalMin`. Componente `Ring` (anel SVG circular, `indeterminado` p/ fila). `statusModal` cobre o ciclo: PENDENTE=enviando (% real byte a byte) → FILA (posição/ETA) → PROCESSANDO (etapa X/Y + duração) → CONCLUIDO (download) / ERRO (últimas linhas + tentar novamente). Botão "Minimizar" → pílula flutuante (bottom-right) com spinner+%, para não travar a tela. Chunk path acumula bytes (start+loaded); FormData path não seta Content-Type (browser põe boundary). Keyframes `lc-spin`/`lc-modal-in`/`lc-overlay-in` em globals.css. **Regra ESLint Next16 `react-hooks/set-state-in-effect`** quebra build → efeitos de mount(sessionStorage)/polling/carga usam `// eslint-disable-next-line`.

## Cancelamento de migração (Fase 1 — cooperativo, 2026-06-05)
- Engine já tinha cancel cooperativo (`MigracaoEngine.cancelar()` + `CancelCheck` checado entre steps; adapters lançam "Cancelado"). Faltava fiar no web worker.
- `JobState` ganhou `volatile boolean cancelSolicitado` + `volatile MigracaoEngine engine` (setado no `executarMigracaoBloqueante`). Novo status **`CANCELADO`** (terminal: limpeza trata, ETA não conta).
- `cancelarJob(jobId, origem)`: na FILA → remove e marca CANCELADO na hora; rodando → `engine.cancelar()` (para no fim do step atual); já terminal → no-op. `cancelarTudo(origem)` p/ "Parar tudo". `onConcluido` mapeia p/ CANCELADO quando `cancelSolicitado`. Dispatcher tem guarda p/ corrida (cancelado após sair da fila).
- Endpoints: `POST /api/cancel/{jobId}` (público — cliente cancela o próprio, jobId=UUID) e `POST /api/admin/cancel` `{jobId}` ou `{all:true}` (header `X-Admin-Senha`). StatusHandler expõe `cancelando` (=cancelSolicitado && !terminal). AdminJobs `fila[]` agora inclui `idFull`.
- Portal cliente: botão "✕ Cancelar migração" no modal (PENDENTE/FILA/PROCESSANDO); no upload aborta o XHR (`uploadCtrlRef`); `canceladoRef` evita tratar abort como erro; estado CANCELADO (cinza) + pílula "Cancelando…". Proxy `/api/cancel/[jobId]`.
- Portal admin: botão "Cancelar" por item (rodando+fila) e "■ Parar tudo" no header da fila. Proxy `/api/admin/cancel`. Histórico mostra selo CANCELADO cinza.
- Ressalva: cooperativo NÃO interrompe um SQL grande no meio (espera o step). Parada dura (Statement.cancel) = Fase 2 não feita.

## Env vars do worker (ajuste sem recompilar)
`MIGRACOES_SIMULTANEAS`=2 · `RETENCAO_HORAS`=48 · `ADMIN_SENHA`=lcadmin (TROCAR em produção)

## Helpers herdados (StepBase syspdv) — todo step novo usa
`fit(v,maxLen)` trunca p/ caber na coluna · `limparTelefone(v,14)` (tira 0xx/(XX)9-/DDD dup) · `guardarAmostraErro(ctx,msg)` (5 primeiros erros no log) · `probeColumns(fb,tab)`+`pick(cols,...)` (SELECT adaptativo) · `carregarMapaCidade` · `contarInseridos/Ignorados/Erros`. Per-row try/catch sempre.

## Regras Críticas
- H2 é só staging; DDL final = `banco_novo.sql` (não sintaxe H2). O `SqlFileWriter` emite o DDL (DROP+CREATE) de cada tabela A PARTIR do `banco_novo.sql` → p/ alargar uma coluna no .sql do cliente, altera-se o `banco_novo.sql` (afeta staging H2 **e** saída). **TRIDO**: `produto.ref_cruzada1` alargado de varchar(50)→**varchar(2380)** no banco_novo.sql (necessidade do TRIDO p/ caber `obs`). **CONECT PDV**: `cliente.apelido_adi` alargado varchar(20)→**varchar(150)** (espelha o .TXT). Ambas são colunas destino mais largas — inofensivas p/ os outros sistemas.
- **unidade.descricao: SEMPRE truncar a 6 chars no INSERT** (>6 quebra a tela de produtos). Aplicado em Arpa/Gestores/Sgbr/Gdoor/host_hotline UnidadeStep. NÃO alterar schema do banco.
- Steps: prefixo do sistema (`ArpaProdutoStep`, `GestoresClienteStep`). Cada sistema = classes próprias e separadas (mexer num não afeta outro).
- buildSteps() respeita `getTabelasSelecionadas()`; GrupoTributacaoStep é SEMPRE o último (depois de AjustePos→AjusteGeral que corrigem nulos).
- UTF-8 sem BOM em todos os .java. dependências: RECEBER→CLIENTE, PAGAR→FORNECEDOR.
- **Firebird: NUNCA comparar coluna de CÓDIGO (COD_NCM, COD_CEST, CST, CFOP) com número no SQL** (`WHERE COD_NCM <> 0`). Se a coluna for texto, o FB tenta `CAST(string AS INT)` em cada linha e estoura em vazio → `conversion error from string "" [SQLState:22018, ISC 335544334]` (no executeQuery, fora do try/catch por linha → aborta o step inteiro). Padrão seguro: `SELECT CAST(col AS VARCHAR(20)) ... WHERE col IS NOT NULL` e filtrar vazio/zerado no Java (`if (s.isEmpty()) continue;` + pular `"00000000"`). Cuidado tb com o pad: `while(len<8) "0"+s` transforma vazio em "00000000". Corrigido em GdoorNcmStep (2026-06-05).

## Pendências / próximos
- Teste real ponta-a-ponta de ARPA (backup 3GB) e GESTORES (48MB) pelo portal — validado por compilação + SELECTs contra schema real, mas falta rodar com dados.
- Servidor físico online: doc de provisionamento (Linux+NVMe+DMZ+Netdata), publicar só 443/TLS, isolar em VLAN. Rede/publicação a definir quando tiver o servidor.
- Persistir fila/jobs (hoje em memória; reinício perde a fila).

## Scripts
`START_ALL.bat` / `STOP_ALL.bat` / `worker-java/build.bat` / `start_portal.bat` (npm run dev --hostname 0.0.0.0 + detecta IP da LAN)
