# MEMORIA.md — Handover do Migrador Web (LC Sistemas)

> Documento de passagem de bastão. Escrito em **18/09/2026**, ao fim de uma sessão longa.
> O próximo agente começa sem histórico: tudo que é preciso saber para não quebrar produção
> está aqui. Leia as seções 4 e 5 **antes** de rodar qualquer comando.

---

## 1. Visão Geral do Projeto e Stack

### O que o sistema faz

SaaS interno de **migração de dados**: o operador do setor de migração envia o backup do
sistema antigo de um cliente (Firebird, PostgreSQL, SQL Server, MySQL dump ou planilha) e o
migrador devolve um `TabelasParaImportacao.sql` no padrão **MySQL 5.5.38** pronto para
importar no ERP **LC Sistemas** (schema `lc_sistemas`, 235 tabelas). Opcionalmente entrega
também o pacote **LC WEB** (`exportacaoTabelas.xml` dentro de um `.rar`).

Antes disso, cada migração era um script SQL manual rodado à mão por cliente. Os scripts
legados continuam sendo a **fonte de verdade do mapeamento** e vivem em:

```
D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\<SISTEMA>\*.txt
```

### Repositório

```
C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\
├── portal\        Next.js (front + rotas de API que fazem proxy para o worker)
├── worker-java\   Motor de migração (Java 17, sem Maven/Gradle — build por .bat)
├── deploy\        Publicar-Producao.ps1 e estado do deploy
├── docs\          Planos, specs, memória de migração
└── .github\workflows\deploy-worker.yml
```

> **Atenção:** este é o repo ativo. Existe um `migradorweb-deploy` que é **espelho defasado** —
> não trabalhe nele.

### Stack

| Camada | Tecnologia | Versão |
|---|---|---|
| Portal | Next.js | **16.2.4** (App Router, Turbopack) |
| | React / React DOM | **19.2.4** (React Compiler ligado) |
| | TypeScript | ^5 |
| | SheetJS (`xlsx`) | ^0.18.5 |
| Worker | Java | **JDK 17** (`C:\Program Files\Java\jdk-17`) |
| | Estilo do código | Java 6/7-ish (`new HashMap<String,Integer>()`), sem streams |
| | Staging | H2 embutido em modo MySQL, **file-backed** |
| | Origens | Jaybird (Firebird), pgJDBC, mssql-jdbc, MySQL Connector |
| Infra | Worker | **nativo no Windows**, não Docker |
| | Túnel | Cloudflare **quick tunnel** (URL volátil!) |
| | Portal | Vercel |
| | Docker | usado só para subir Postgres/SQL Server de origem |

### Números do worker hoje

- **428** arquivos `*Step.java`
- **34** sistemas roteados na `FabricaMigracao`
- **19** smokes (portão de qualidade)
- `AppWorker.java` ~2.750 linhas, ~27 handlers HTTP

---

## 2. Estado Atual e Últimas Entregas

### Git

- Remote chama-se **`backup`**, NÃO `origin`. `git push backup main`.
- Tudo commitado e empurrado. `HEAD == backup/main == 48e7d78`.

Últimos 12 commits (mais recente primeiro):

```
48e7d78 fix(interage): telefone que so' aparecia na obs agora vai para o campo proprio
07d2642 fix(portal): filtro de ativos aparece na Revisao, nao depois do upload
64809cc feat(interage): filtro de ativos para produtos e clientes
6a3c940 fix(deploy): publicacao gravava a env vazia e declarava sucesso
dc44ac8 feat(gestores): operador filtra a base — produtos ativos e estoque positivo
0f7adfc fix(clippro): produto tambem quebrava na versao sem subgrupo
bcf9ddf fix(clippro): versao sem subgrupo derrubava a migracao inteira
f22f4fc feat(whitelabel): um motor para as 29 marcas do padrao cXXXXXX
84fd4b9 fix(deploy): o espelhamento apagava o estado que o worker escreve sozinho
939bfb9 feat(hiper): rodar tambem o backup da geracao antiga, detectando o schema
003f169 feat(admin): marcar migracao como entregue, com relatorio proprio
1a0b79c feat(gestores): operador escolhe o local de estoque; receber so' o que e' divida
```

### 2.1 — Motor WHITELABEL: 29 marcas, uma implementação (`f22f4fc`)

**O problema.** Dezenas de sistemas são a MESMA aplicação vendida sob marcas diferentes
(padrão DESTAK/INFORTEC, tabelas chamadas `cXXXXXX`). Medindo os **27 scripts** que citam
`c000025`, a numeração é **idêntica em todos**:

```
C000007 cliente · C000009 fornecedor · C000017 grupo · C000018 subgrupo
C000019 marca   · C000025 produto    · C000046 pagar · C000049 receber · C000100 estoque
```

O que varia são as **colunas**: `precoatacado1` aparece em 6 dos 27, `data_promocao` em 8,
`preco_promocao` em 13, `peso_liquido` em 17.

**A solução.** Pacote `syspdv.whitelabel`:

- `MarcaWhitelabel` — registro chave→nome das 29 marcas. **Não existe código por marca.**
- `EsquemaWhitelabel` — sonda a origem (`SELECT * FROM t WHERE 1=0`) e monta **projeção
  adaptativa**: `coluna AS apelido` quando existe, `CAST(NULL AS tipo) AS apelido` quando não.
  O `CAST` é obrigatório: Firebird recusa `NULL` sem tipo na lista do SELECT.
- `MigracaoWhitelabel` — sonda ANTES de qualquer step; tabela ausente pula o step com a razão
  no log (WARNING), em vez de derrubar o job no meio.
- `step/Wl*Step.java` — 11 steps.

**O ATHENAS foi absorvido** (pacote `syspdv.athenas` removido; a chave continua roteando).

**Provado contra a base real do MASTERSYS** (`BASE.FDB`, 2,49 GB, 35.596 produtos):
- as 9 tabelas existem;
- `precoatacado1` **não existe** → o motor antigo quebraria em "Column unknown";
- `classificacao_fiscal` tem **0** NCMs válidos e `ncm` tem **26.759**. O ATHENAS lia sempre
  `classificacao_fiscal` → migraria 35.596 produtos sem NCM, **em silêncio**. Por isso o
  `WlNcmStep` **conta** os válidos de cada coluna candidata e publica a vencedora no contexto
  (`WlNcmStep.CHAVE_COLUNA`) para o ProdutoStep usar a MESMA.

**Ganhos sobre o ATHENAS:** `WlFabricanteStep` e `WlCestStep` (novos), telefone em campo
próprio, balcão fora, tributação pelo **regime do portal** (o ATHENAS decidia por heurística —
`csosn` preenchido vencia, dando Simples em empresa do Normal), e escada de preços por
prioridade.

**Portal:** 26 marcas promovidas ao seletor (24 Firebird + 2 Postgres).

### 2.2 — HIPER: duas gerações no mesmo sistema (`939bfb9`)

`hiper/HiperVariante.java` sonda `dbo.produto`. A geração antiga não tem `excluido` nem
`produto.codigo`. `filtroExcluido()` devolve **vazio** quando a coluna não existe;
`exprCodigoProduto()` cai em `referencia_interna_produto`. Quando a geração não é a nova, o
aviso sai em **WARNING** (único nível que chega ao log do operador).

### 2.3 — CLIP PRO: versões sem subgrupo (`bcf9ddf`, `0f7adfc`)

Duas correções em sequência, mesma causa:
1. `MigracaoClipPro.buildSteps(Connection)` monta a lista **a partir do que a base tem**
   (`seTiver(...)` + `StepBase.existeTabela`). Módulo ausente → step fora, com razão no log.
   `TB_EST_PRODUTO` é núcleo: ausente, falha alto.
2. `ClipProProdutoStep` projeta `CAST(NULL AS INTEGER) AS ID_SUBGRUPO` quando a coluna falta.

Medido na base do job: das 15 tabelas usadas, **só `TB_EST_SUBGRUPO` faltava**, e a única
coluna ausente era `TB_ESTOQUE.ID_SUBGRUPO`.

### 2.4 — Filtros da base: GESTORES e INTERAGE (`dc44ac8`, `64809cc`, `07d2642`)

Controles no portal, cada um só aparece se o worker **daquele** sistema souber obedecer:

| controle | sistemas | onde aparece |
|---|---|---|
| local de estoque | gestores | painel **pós-upload** (a lista vive dentro do backup) |
| estoque positivo | gestores | painel pós-upload (depende do local) |
| produtos ativos | gestores, interage | **Revisão** (etapa 4) |
| clientes ativos | interage | **Revisão** (etapa 4) |

Campos no contrato: `somenteAtivos`, `somenteComEstoque`, `somenteClientesAtivos`,
`localEstoque` (`LOCAL_ESTOQUE_TODOS = -1`).

**Padrões são POR SISTEMA** (`filtrosPadrao()` em `migracaoApi.ts`), e não uniformes: cada um
começa no que já praticava. `gestores` → todos; `interage` → produtos "só ativos" (ele já
descartava `RGEVENTO='3'`).

**Medido na base real do Gestores** (restaurando só `est_produto`/`est_estoque`):

```
Todos / Todos                44807
So ativos / Todos            44807   (essa base nao tem nenhum inativo)
Todos / So positivos         13941
local "1 - SECAO" / positivos    16   <<< armadilha
```

A última linha virou um **alerta âmbar na tela** quando as duas escolhas se cruzam.

**Corrigido de quebra:** `GestoresProdutoStep` nunca preenchia `produto.ativo`;
`InterageClienteStep` nunca preenchia `cliente.ativo`.

### 2.5 — Telefones do INTERAGE (`48e7d78`)

A origem tem mais lugares de telefone do que o destino tem colunas:

| | mapeamento antigo | ficava fora |
|---|---|---|
| cliente | FONE1→telefone, FONE2→tel_comercial, FAX→fax | **CONTATO** |
| fornecedor | FONE1→fone, FAX→fax | **FONE2** |

`InterageStepBase.primeiroFone(maxLen, ...)` pega o primeiro campo dedicado com dígitos.
`foneDeTextoLivre(texto, maxLen)` recupera número do CONTATO **exigindo ≥ 8 dígitos** — sem
esse piso, um contato "JOAO 2" viraria o telefone "2". `InterageFonesSmoke` (14 verificações)
trava isso.

### 2.6 — Infra que quebrou e foi corrigida

- **`84fd4b9`** — o `robocopy /MIR` do deploy apagava `entregues.json` (gitignored → "sobra no
  destino"). Agora o passo preserva **todo arquivo solto na raiz do destino que não vem do
  checkout**, com restauro em `finally`.
- **`6a3c940`** — a CLI da Vercel 54.x entra em modo não-interativo sozinha e **ignora stdin**:
  gravava as envs VAZIAS e saía com código 0. Site ficou offline ~10 min com worker e túnel
  perfeitos. Agora usa `--value` e o script **confere `/api/estados` no domínio público** antes
  de dizer "Concluído".

---

## 3. Decisões Técnicas e Padrões de Código

### 3.1 Arquitetura do worker

```
AppWorker (HTTP, ~27 handlers)
   └── MigracaoEngine        prepara H2 + origem, detecta versão
        └── ExecutorMigracao N estratégias com fallback
             └── FabricaMigracao   roteia por `sistema` (34 casos)
                  └── Migracao<Sistema>  implements AdaptadorMigracao
                       └── steps (prepare → execute → cleanup / rollback)
```

O destino é um **H2 file-backed** em `/tmp/h2-<uuid>` (no Windows, `C:\tmp`) com o
`lc_sistemas` inteiro (bootstrap de `banco_novo.sql`, 235 tabelas). No fim é despejado como
dump MySQL.

### 3.2 Isolamento por sistema (regra do Ruan)

> **Cada sistema isolado em seu próprio pacote/steps.** Reusar só `StepBase` + núcleo
> (`AjustePosMigracaoStep`, `AjusteGeralStep`, `GrupoTributacaoStep`).

**Exceção combinada:** a família whitelabel. 29 marcas, um motor, **zero código por marca** —
porque o que varia é descoberto na origem, não na marca. Se algum dia aparecer código
específico de marca, essa decisão deve ser reaberta.

### 3.3 O idioma da casa: sondar, não assumir

Este é o padrão mais importante do projeto hoje. Schema de origem varia entre versões do
mesmo sistema. **Nunca fixe lista de colunas.** Helpers em `StepBase`:

```java
Set<String> probeColumns(Connection, String tabela)   // SELECT * WHERE 1=0, cross-db
String      colExpr(Set<String> cols, String prefixo, String coluna)
String      pick(Set<String> cols, String... candidatos)
boolean     existeTabela(Connection fb, String tabela) // RDB$RELATIONS (Firebird)
```

Três implementações completas para copiar: `HiperVariante`, `EsquemaWhitelabel`,
`MigracaoClipPro.seTiver`.

**Regra de ouro ao degradar:** trazer demais é o lado seguro do erro. Coluna ausente vira
`CAST(NULL AS tipo)`; tabela ausente pula o step **com a razão no log**; nunca derruba o job.

### 3.4 Leitura de dados da origem (regra do Ruan)

> **NUNCA** `rs.getInt()` / `rs.getDouble()` direto na origem.

Nessas bases, colunas que parecem numéricas são VARCHAR e vêm vazias/não-numéricas. Use
`StepBase.toIntOrNull`, `numBR` (valor pt-BR), ou os helpers locais `iCol`/`dCol`/`sCol`.
Um `getInt` fora do try por linha **aborta o step inteiro**.

Outros helpers: `fit(v, maxLen)` (nunca rejeite registro por tamanho — ajuste),
`limparTelefone(v, maxLen)`, `safeGetDate`, `octets` (transliteração Firebird),
`guardarAmostraErro`, `contarInseridos/Ignorados/Erros`, `prepararInsert`,
`carregarMapaCidade`.

### 3.5 Regras de negócio fixas

- **Telefone SEMPRE em campo próprio** (`cliente.telefone`/`tel_comercial`/`fax`,
  `fornecedor.fone`/`fax`), nunca só na obs — mesmo que o script legado jogue na obs.
- **Não migrar "CONSUMIDOR FINAL"** (cliente balcão) nem as contas a receber dele.
- **Tributação ramifica pelo REGIME do portal** (SIMPLES/NORMAL), nunca por heurística:
  `boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());`
- **CFOP:** ancorar no **código tributário** (`'60'` normal / `'500'` simples → CFOP 355),
  não em `id_cst`. Os ids do seed envelheceram e os scripts trazem três versões conflitantes.

### 3.6 Portal

- CSS importado é **global** → tudo escopado sob `.lcw`.
- React Compiler: `set-state-in-effect` é **erro**, não aviso.
- `next build` pega erro de tipo que `lint` não pega. **Sempre rode os dois.**
- `migracaoApi.ts` é **o contrato HTTP** — front e worker leem dele.
- **Armadilha do closure:** `antesDeFinalizar` fica parado num `await`. Ler estado depois dele
  pega o valor do render em que o envio começou. As escolhas viajam pelo `resolve` da promessa
  (`EscolhaBase`), resolvido por `confirmarLocal`, que roda em closure novo a cada render.
- `SISTEMAS_UI` concatena implementados + catalogados e `Object.fromEntries` faz o **último
  vencer** — promover para `SISTEMAS` sem tratar a precedência faz `estaImplementado()` dizer
  NÃO para sistema que o worker migra. Já corrigido; não reintroduza.

### 3.7 Portão de qualidade (rode ANTES de qualquer commit)

```bash
cd worker-java && .\build.bat          # 0 ocorrências de "error:"
# smokes: descobertos por *Smoke.java sob src/, rodados com java -cp "bin;lib/*" <FQCN>
powershell -File tools\validar_colunas.ps1
cd ..\portal && npx tsc --noEmit && npx next build
```

- **19 smokes**, todos devem passar.
- `validar_colunas.ps1` **termina com exit 1** — são 49 linhas de baseline dos `Paiva*Step`.
  Só se preocupe com ocorrências **novas**, do que você tocou.
- JUnit: 187 testes existem em `test\`, mas o **runner está quebrado**. Os smokes são o portão
  de fato.

**Padrão de smoke:** classe com `main`, sem framework, imprime `ok`/`FALHA` por verificação e
`System.exit(falhas == 0 ? 0 : 1)`. Testa **função pura** — se a regra precisa de banco, o
teste útil é sondar o arquivo real, não um mock.

---

## 4. Contexto de Ferramentas

### RTK (Rust Token Killer)

Proxy CLI que corta até 90% da saída de bash. **Um hook reescreve os comandos
automaticamente** (`git status` → `rtk git status`) — você não precisa fazer nada.

```bash
rtk gain              # analytics de economia
rtk gain --history
rtk proxy <cmd>       # executa sem filtrar (debug)
```

⚠️ Colisão de nome: se `rtk gain` falhar, pode ser o `reachingforthejack/rtk` instalado.

### Superpowers

Plugin de skills ativo. A regra: **invocar a skill relevante ANTES de qualquer resposta ou
ação**, inclusive antes de perguntas de esclarecimento. Skills de processo vêm antes das de
implementação (`brainstorming` antes de construir; `systematic-debugging` antes de propor
correção de bug). Instruções do usuário têm precedência sobre skills.

### Ambiente de shell — pegadinhas reais

| Problema | Solução |
|---|---|
| `build.bat` → "não é reconhecido" | Esta máquina tem `NoDefaultCurrentDirectoryInExePath=1`. Use **`.\build.bat`** |
| PowerShell **5.1** | Sem ternário `?:`, sem `&&`/`\|\|`, sem `??`. Use `if/else` e `;` |
| Heredoc do bash comendo `\\` | Escreva arquivos com a ferramenta Write, ou use Python para patch |
| `docker exec` com caminho `/opt/...` | `export MSYS_NO_PATHCONV=1` antes |
| `-DPORT=8099` não funciona | O worker lê `System.getenv("PORT")`: use `PORT=8099 java ...` |
| Arquivo temporário | Use o scratchpad da sessão, nunca `/tmp` |

---

## 5. Avisos e Workarounds

### 5.1 REGRAS OPERACIONAIS — leia duas vezes

1. **`git push` SÓ QUANDO O RUAN PEDIR.** Push dispara deploy do worker (GitHub Actions, filtro
   de path `worker-java/**`) e **reinicia o worker em produção**.
2. **Antes de qualquer push, confira a fila:** `curl -s http://127.0.0.1:8080/api/fila`.
   Se `rodando > 0`, **espere** — o deploy mata o processo java.
3. **"o back não pode parar de funcionar".**
4. **Commit ≠ produção.** Já aconteceu de código commitado e não empurrado gerar "não mudou"
   no teste do Ruan. Verifique por **efeito observável** (classe presente em
   `C:\migrador-worker\bin`, rota respondendo, contador mudando) — nunca confie em
   "deploy success".
5. **A porta 3306 desta máquina é PRODUÇÃO com bancos de clientes reais.** Nunca aponte teste
   para lá. `mysql` que estoura o timeout do Bash **sobrevive ao kill e continua rodando**.
6. **Não fique esperando deploy.** Dispara, verifica uma vez, reporta. Nada de polling.

### 5.2 Duas pontas de deploy, caminhos diferentes

```bash
# Worker: git push backup main   → GitHub Actions → C:\migrador-worker → reinicia
# Portal: NÃO sobe por push.
powershell -File deploy\Publicar-Producao.ps1 -Forcar
```

O `-Forcar` é necessário: sem ele o script pula quando a URL do túnel não mudou.

### 5.3 Vercel — duas armadilhas conhecidas

- **`vercel env add` por stdin grava VAZIO** (CLI 54.x, modo não-interativo automático).
  Use `--value <v> --force --yes`. Já corrigido no script; **não volte para stdin**.
- **`vercel env pull` devolve `""` para variável sensível**, mesmo com valor. Ler de volta por
  ali **não prova nada** — a prova é a chamada fim-a-fim (`/api/estados` no domínio público),
  que o script já faz.

### 5.4 Limites de infra que moldam o código

- **Cloudflare quick tunnel: 100 s** de timeout de resposta → HTTP 524. Foi por isso que
  `LIMIAR_CHUNK` caiu para **20 MB** (um POST único de 70 MB levou 133,4 s).
- **Vercel serverless: 4,5 MB** de corpo → upload pesado **não passa pela Vercel**, vai direto
  ao worker pelo túnel (`/api/chunk/...`).
- **URL do túnel é volátil.** Depois de reiniciar o PC ou trocar de rede, ela muda e o portal
  precisa ser republicado. `RECONECTAR.bat` na raiz faz isso (tem guarda que verifica
  `%~dp0portal\.vercel\project.json` — não rode a cópia do checkout do runner).

### 5.5 Estado de produção que NÃO pode ser apagado

Na raiz de `C:\migrador-worker`:

| arquivo | o que é |
|---|---|
| `entregues.json` | migrações marcadas como entregues no /admin |
| `duracoes.json` | médias que alimentam o ETA da fila |
| `config-runtime.json` | concorrência/retenção editadas pelo /admin |
| `logs-migracoes\` | histórico (tem retenção automática) |

O passo de publicação preserva arquivos soltos na raiz que não vêm do checkout. **Não
"simplifique" esse bloco.**

### 5.6 Coisas que parecem bug e NÃO são

- `validar_colunas.ps1` sair com **exit 1** → baseline dos `Paiva*Step`.
- **MERCADINHO:** `produto.descricao` fica vazia nos 5.979 produtos. É fiel ao script (ele põe
  o `principio_ativo` vazio ali e o nome real em `produto.nome`). **Pergunta em aberto**, não
  conserte sem confirmar.
- **MERCADINHO** tem `fornecedor`, `cliente`, `receber`, `pagar` deliberadamente bloqueados
  (`SISTEMA_GRUPOS_INDISPONIVEIS`), com aviso visível.
- **Excel:** o CNPJ ficou aninhado dentro do toggle "Gerar LC WEB", então não dá para definir
  sem ligar o LC WEB — embora `cnpjDestino` dirija o `UPDATE empresa` de qualquer jeito.
  **Consequência conhecida, sinalizada, não corrigida.**
- Step com `ins=0` costuma ser **fiel à origem**. Meça antes de chamar de bug.

### 5.7 Senha do /admin

`"lc" + (dia + 10)` — ex.: dia 18 → `lc28`.

---

## 6. Próximas Tarefas (Backlog)

### 6.1 — Verificar o teste do INTERAGE que ficou rodando (IMEDIATO)

O Ruan ia reenviar `INTEGRADO.rar` logo após o último deploy. **Duas linhas do log decidem
duas tarefas:**

```
[InterageClienteStep] ... telefone recuperado do CONTATO=N ...
```
Se `N = 0` e ainda houver telefone só na obs → o número está em outro campo; pedir um exemplo
de cadastro e ajustar a escada em `InterageStepBase.primeiroFone`.

```
[InterageClienteStep] Clientes: TODOS — inativos entram marcados como inativos.
   ou
TABCLI nao tem coluna de situacao (procurei rgevento/situacao/inativo/ativo) ...
```
Se vier a segunda, o rádio "Clientes: só ativos" **não tem efeito real** nessa origem — ou
descobrir o nome certo da coluna com o Ruan, ou esconder o controle para `interage`.

### 6.2 — Upload paralelo (PARADO A PEDIDO — não retome sem autorização)

Levantamento já feito, nada escrito:
- `portal/src/lib/migracaoApi.ts`, `enviarMigracaoBanco`: os chunks sobem **em fila**, um
  `await xhrUpload` por vez (13 requisições sequenciais para 615 MB).
- `CHUNK_BANCO = 50 MB`, `CHUNK_PLANILHA = 40 MB`, `LIMIAR_CHUNK = 20 MB`.
- `AppWorker.ChunkHandler` grava `chunk_%05d` por índice e o executor HTTP é
  `Executors.newCachedThreadPool()` → **ordem de chegada não importa**, paralelizar é seguro
  do lado do servidor.
- Plano sugerido: 3–4 chunks simultâneos + chunk menor (16–24 MB, para retry custar menos) +
  progresso agregado por bytes em voo.

O Ruan disse **"o upload pode deixar de lado"**. Não retome sem ele pedir.

### 6.3 — Reconectar túnel/Vercel depois de troca de rede (PENDENTE)

O Ruan avisou que ia trocar de rede. Se a URL do túnel mudou, o portal aponta para endereço
morto. Rodar:

```bash
powershell -File deploy\Publicar-Producao.ps1 -Forcar
```

O script agora confere `/api/estados` no fim e **falha** se o site não alcançar o worker.

### 6.4 — Testes contra banco real que faltam

| sistema | o que falta |
|---|---|
| **MASTERSYS** | migração completa pelo portal (só a sondagem foi feita). 35.596 produtos; NCM deve sair de `C000025.ncm` |
| whitelabel (25 marcas) | nunca rodaram contra banco real — liberadas sem distinção, decisão do Ruan |
| HIPER geração antiga | `AutoBackup_Hiper_2026-05-16_08-39.bak` |
| GESTORES | combo de local + os dois filtros novos |
| `produtos.csv` | fluxo Excel com as correções de NCM/CEST |

### 6.5 — Whitelabel: 3 marcas fora do portal

`sige`, `maissimples`, `martesys` estão **roteadas no worker** mas fora do seletor: o catálogo
diz "origem a confirmar" e não se sabe qual arquivo pedir. Confirmar a origem com o Ruan e
adicionar em `SISTEMAS` (`portal/src/lib/catalogoSistemas.ts`).

### 6.6 — Decisão de CFOP a revisar com o Ruan

Os scripts trazem `id_cst IN (9,22)`, `(10,22)` e `(10,21)` → CFOP 355. Ancorei no código
tributário `'60'`/`'500'`. **Confirmar** se algum cliente antigo esperava `{10,21}`/`{10,22}`.

### 6.7 — Filtro de cliente do GESTORES

Ficou de fora porque o cliente vem de `pes_pessoa` (estrutura diferente de `est_produto`, não
medida). Medir num próximo backup e, havendo coluna de situação, adicionar `gestores` a
`SISTEMAS_COM_FILTRO_CLIENTE`.

### 6.8 — Carrossel do seletor com 278 sistemas Firebird

`sistemasDoGrupo("firebird")` devolve **278** sistemas (implementados + catalogados na mesma
lista alfabética), 24 páginas de 12. O Mastersys cai na **página 14**. A busca funciona
(ordena implementados primeiro), mas paginar 24 páginas é ruim de usar. **Sugestão já feita ao
Ruan, ainda não aprovada:** separar implementados dos catalogados no carrossel.

### 6.9 — Dívidas menores

- Commitar `docs/superpowers/plans/2026-09-11-resumo-numerico-migracao.md` (plano da Fase 1,
  ainda não versionado).
- Pasta de backup do projeto: `entregas\` está vazia e falta `LEIA-ME.md`; a divergência de
  contagem em `worker-java\FIREBIRD` (722 origem × 954 cópia, provável junction seguida pelo
  robocopy) nunca foi confirmada.
- `worker-java/FIREBIRD/Firebird-2.5.9.manual/security2.fdb` aparece como modificado toda vez
  que o Firebird sobe localmente. Descarte com `git checkout --` antes de commitar.

---

## Apêndice — Onde ficam as coisas

```
Produção do worker      C:\migrador-worker
Tarefa agendada         "Migrador Web - Worker" (WorkingDirectory fixado)
Health local            http://127.0.0.1:8080/health
Fila                    http://127.0.0.1:8080/api/fila
Portal                  https://migrador-web-delta.vercel.app
H2 temporário           C:\tmp\h2-<uuid>
Engines Firebird        worker-java\FIREBIRD\Firebird-{2.5.9,3.0.14,4.0.6,5.0.4}.manual
Schema do destino       worker-java\src\...\syspdv\resource\banco_novo.sql (235 tabelas)
Scripts legados         D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\
Memória do agente       C:\Users\ruanl\.claude\projects\C--PROJETOS\memory\
```

**Memórias mais relevantes para este projeto:** `reference_whitelabel_cxxxxxx.md`,
`reference_migrador_ambientes.md`, `reference_migrador_deploy_vercel_tunnel.md`,
`feedback_isolamento_sistemas.md`, `feedback_leitura_numerica.md`,
`feedback_telefones_campos_proprios.md`, `feedback_consumidor_final.md`,
`reference_tributacao_regime.md`, `feedback_nao_ficar_esperando.md`,
`reference_inspecao_antes_de_migrar.md`.
