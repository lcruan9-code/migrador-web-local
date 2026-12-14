# Memória operacional — criar e validar um sistema de migração

> **Este arquivo é o diário**: lições de sistemas específicos e comandos do dia a dia.
> As **regras invariáveis do destino** saíram daqui e moram em
> [`CONTRATO_MIGRACAO.md`](CONTRATO_MIGRACAO.md) — é lá que se lê primeiro. A arquitetura
> dos steps está em [`CATALOGO_STEPS.md`](CATALOGO_STEPS.md); o estado de uma migração em
> andamento, em `estado/<sistema>.md`. O ponto de entrada de tudo é o `CLAUDE.md` da raiz.
>
> Acrescente aqui o que aprender sobre **um** sistema. O que valer para **todos** vai para o
> contrato.
>
> Atualizado: 2026-10-23 (as seções abaixo têm numeração repetida — são do histórico, não
> reordene: há links e lembranças apontando para elas)

---

## 1. Onde ficam as coisas (não procure de novo)

| O quê | Caminho |
|---|---|
| Repositório ativo | `C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local` |
| Pasta de um sistema | `worker-java/src/br/com/lcsistemas/syspdv/<sistema>/` |
| Registro de origem | `syspdv/config/RegistroSistemas.java` — `MAP.put("<sis>", new Origem(tipo, schema, database))` |
| Ligação da migração | `syspdv/adaptador/FabricaMigracao.java` — bloco `if ("<sis>".equalsIgnoreCase(sistema))` |
| Schema de destino | `syspdv/resource/banco_novo.sql` |
| Catálogo do portal | `portal/src/lib/sistemasCatalogados.ts` |
| Assistente (tela) | `portal/src/app/_assistente/AssistenteMigracao.tsx` |
| Pente fino | `worker-java/tools/validar_colunas.ps1` |

**`migradorweb-deploy` é espelho defasado. Nunca edite lá.**

**Firebird não precisa ser instalado:** as 4 versões (2.5.9 / 3.0.14 / 4.0.6 / 5.0.4) já
estão versionadas em `worker-java/FIREBIRD`. As 24 libs Java também, em `worker-java/lib`.

---

## 2. Comandos (use exatamente assim)

```bash
cd "/c/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java"
rm -rf bin && cmd //c ".\build.bat"      # o .\ é obrigatório
cmd //c ".\run-tests.bat"
```

**Três armadilhas do `run-tests.bat`, todas já medidas:**

1. Ele **sempre** devolve código de saída 1 em terminal não interativo (culpa do comando
   `COLOR`). Julgue pela saída do JUnit — `X tests successful, 0 tests failed`.
2. Ele só recompila `src/` se `bin/br` não existir. Depois de criar classes novas, faça
   `rm -rf bin` antes, senão você lê erros de compilação fantasma de um `bin` velho.
3. Ele apaga e regenera `worker-java/test-sources.txt`, que é **rastreado pelo git**.
   Rode `git checkout -- worker-java/test-sources.txt` antes de commitar.

Uma quarta, mais traiçoeira: o `del test-sources.txt` zera o `%ERRORLEVEL%` antes da
checagem de erro de compilação. Um erro de compilação **nos testes** pode passar como
"sucesso" com uma contagem **menor** de testes. **Sempre confira o número total**, não só
a ausência de falhas.

Testes que precisam de banco usam um MySQL descartável, nunca o da máquina:

```bash
docker run -d --name uni-test-mysql -e MYSQL_ROOT_PASSWORD=testpwd -p 3399:3306 mysql:5.7
export UNI_TEST_URL='jdbc:mysql://localhost:3399/?useSSL=false&allowPublicKeyRetrieval=true'
export UNI_TEST_USER='root'; export UNI_TEST_PASS='testpwd'
```

**A porta 3306 desta máquina é produção, com bases de clientes reais.** Nunca aponte
teste para lá.

---

## 3. Armadilhas de tradução do `.txt` (as que já custaram um ciclo)

O `.txt` de mapeamento é escrito para rodar **no MySQL**, depois de o banco de origem já
ter sido importado para lá. O step Java lê **direto da origem** (Firebird, SQL Server,
Postgres). Isso muda o comportamento em pontos que passam despercebidos:

### 3.1 Comparação de texto é sensível a maiúsculas fora do MySQL

No MySQL, `WHERE situacao = 'em aberto'` casa com `EM ABERTO`. **No Firebird não.**
O mesmo `.txt` do GALAGO usava `'em aberto'` no receber e `'EM ABERTO'` no pagar — no
MySQL tanto faz, no Firebird um dos dois retorna zero em silêncio.

**Sempre traduza para:** `WHERE UPPER(TRIM(COLUNA)) = 'VALOR'`
O `TRIM` também cobre `CHAR` do Firebird, que preenche com espaços à direita.

### 3.2 Contagem de colunas do INSERT

Erro `Column count does not match` — o `.txt` tem uma lista longa e é fácil perder um
valor. Antes de compilar, **conte** colunas × valores de cada INSERT. Fazer isso de uma
vez em todos os steps custa um comando e evita descobrir erro a erro numa migração de
horas.

### 3.3 Tabela citada no `.txt` que não existe no banco

Aconteceu com `PRINCIPIO_ATIVO` no GALAGO. Antes de escrever o step, **liste as tabelas
reais** (`RDB$RELATIONS` no Firebird). Se faltar, **não invente**: reporte ao supervisor,
porque pode ser que o banco entregue seja de outra versão ou de outro cliente.

### 3.4 Filtros que o `.txt` aplica antes do INSERT

O `.txt` costuma fazer `UPDATE`s de correção na origem antes de inserir (unidade vazia
→ `UN`, limpar `codigoncm`, `codigo_barra` inválido, etc.). Esses `UPDATE`s viram
**tratamento dentro do step**, não são opcionais.

### 3.5 Registro que não casa FK não pode sumir

Quando o `.txt` faz `UPDATE ... SET id_x = 1 WHERE id_x IS NULL`, ele está dizendo
"quem não casar vai para o padrão". O step tem que fazer o mesmo, **não** descartar a
linha — senão a contagem final não bate com o SQL manual.

### 3.6 CST/CFOP ramifica pelo REGIME

Todo `.txt` que toca tributação tem um bloco para SIMPLES (`tabela='B'`, CSOSN) e outro
para NORMAL (`tabela='A'`, CST). Use o regime que veio da configuração do job. **Nunca
heurística.**

---

## 4. Regras obrigatórias em todo step

- `fit(valor, N)` em **todo** VARCHAR antes de inserir.
- `limparTelefone(x, 14)` em telefone/celular/fax — e telefone vai nos **campos próprios**
  (`telefone`, `tel_comercial`), não só na observação.
- Nunca `getInt`/`getDouble` direto da origem: use `toIntOrNull` (código, barras) e
  `numBR` (valor pt-BR) do `StepBase`.
- `try/catch` por linha, com `guardarAmostraErro(ctx, msg)`.
- Sempre `contarInseridos` / `contarIgnorados` / `contarErros`.
- FKs por mapas do contexto (`ctx.setMapaCliente`, `ctx.setMapaFornecedor`, `ctx.put`).
- Logue diagnóstico quando um filtro puder zerar o step (ex.: distribuição da coluna
  usada no `WHERE`). Um `LOG.info` ali economiza um ciclo inteiro de upload.

---

## 5. Deploy e ambiente

- **Deploy é por push.** Um runner do GitHub Actions espelha para `C:\migrador-worker`
  (produção) e recompila. Se a correção não aparece em produção, o runner ainda não
  espelhou — confira o `.class` lá antes de investigar o código.
- O worker de produção **não** roda do repositório de desenvolvimento.
- O túnel gratuito do Cloudflare **troca de URL a cada reinício**; quando isso acontece o
  site diz "Servidor offline" até `deploy\Publicar-Producao.ps1` rodar. O navegador ainda
  pode servir o JS antigo — `Ctrl+Shift+R`.
- **Nunca rode `next build` com o dev server no ar** — corrompe o `.next` e a página
  perde o estilo.
- Upload aceita `.zip` e `.rar` (o worker extrai). Há **dois** caminhos de upload:
  `ProcessarHandler` (arquivo pequeno, único) e `FinalizeHandler` (em partes, o normal
  para arquivo grande). Mudança no fluxo de upload precisa entrar **nos dois**.

---

## 6. Sistemas com tarja "Mapeado" — o que significa

No catálogo (`sistemasCatalogados.ts`), `status` tem três valores:

- `ok` — o worker migra sozinho.
- `mapeado` — existe `.txt` manual completo, mas **ainda não há steps Java**. É o alvo
  natural do orquestrador: o `.txt` já tem toda a regra, falta traduzir.
- `incompleto` — nem o `.txt` cobre tudo (`faltando` lista o que falta).

Ao concluir um sistema, mude o `status` para `"ok"` — é o que tira a tarja e o aviso de
script manual na tela.

---

## 7. Restaurar dump num schema escolhido (pegadinha do `USE`)

Passar o schema alvo na linha de comando do `mysql` **não garante** que o dump caia
nele. Dump do LC (e de qualquer mysqldump com `--databases`) começa assim:

```sql
CREATE DATABASE IF NOT EXISTS lc_sistemas;
USE lc_sistemas;
```

O `USE` sobrepõe o banco default e **tudo** vai para `lc_sistemas`. Na unificação isso
é destrutivo em silêncio: matriz e filial caem no mesmo schema e a segunda sobrescreve
a primeira. Só apareceu como erro (`Table 'matriz.empresa' doesn't exist`) por sorte —
o inspetor foi ler no schema certo e o achou vazio. Tivesse lido em `lc_sistemas`,
teria devolvido números de dados misturados sem erro nenhum.

`GerenciadorMysqlDump.restaurarEm` corta as duas linhas do stream, ancoradas em linha
inteira (`/^USE[ \`][^;]*;$/Id`) para não pegar dado dentro de `INSERT`.

**Ao restaurar em schema nomeado, sempre confira depois** que a tabela esperada existe
lá — `SHOW TABLES FROM <schema>` — em vez de confiar no exit code do cliente `mysql`.

Medido no caso real (MDV COMERCIAL, 2026-09-05): matriz `.rar` de 180 MB → `.sql` de
2,87 GB (16×). Compactar vale muito no upload; a restauração é a etapa cara.

### 7.1 O outro lado da mesma pegadinha: a migração normal (30/10/2026)

O corte do `USE` acima vale só para `restaurarEm` — o caminho da **unificação**, onde nós
escolhemos o schema. Na migração normal (`prepararInstancia`) o schema não é escolhido: é o
nome fixo do `RegistroSistemas`, passado como banco default do restore. Ali o `USE` do dump
continuava valendo, e o efeito é o mesmo ao contrário: **as tabelas caem no banco do dump e
o registrado fica vazio**.

Foi o que derrubou o I9 AMAZON em produção (job `2bb22357`): `Table 'i9erp.cad_categoria'
doesn't exist`. O dump daquele cliente abre com ``USE `_51056008000100` `` — **o I9 batiza o
banco com o CNPJ do cliente**, então cada cliente traz um nome diferente e nenhum nome fixo
serviria. Medido: 179 tabelas no schema do CNPJ, 0 no `i9erp`.

Aqui **não** dá para cortar o `USE` como o `restaurarEm` faz: há dumps que qualificam o nome
da tabela nos `INSERT` (`INSERT INTO \`banco\`.\`tabela\``), e sem o `USE` esses quebram.
Por isso `ajustarSchemaDoDump` **detecta** em vez de cortar: depois do restore consulta o
`information_schema` e, **só se o schema registrado estiver vazio**, aponta a conexão para o
schema com mais tabelas, dizendo no log que trocou. Dump que já funcionava não muda de
comportamento — o registrado tem tabela, e nada acontece.

Guarda: `test/.../mysqldump/SchemaDoDumpTest.java`.

---

## 8. Os dois ambientes (não confunda)

| Pasta | Papel |
|---|---|
| `C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local` | **Sandbox.** Onde se desenvolve e se sobe local para testar antes. |
| `C:\migrador-worker` | **Produção de fato** — é o que vai ao ar e o que vai para a VPS. |
| `C:\actions-runner-migrador` | O runner que espelha sandbox → produção a cada push. |

**O `Publicar-Producao.ps1` usa `C:\migrador-worker` sempre que ela existe** (e
`MIGRADOR_HOME` sobrepõe o caminho); só cai no repositório se ela não existir.
Subir o worker do repositório à mão para testar **não** é o que o site serve.

### Deploy falho não passa mais em silêncio

O workflow roda os smokes ANTES de reiniciar o worker: código quebrado não sobe e
a versão boa continua servindo. A trava sempre esteve certa — faltava avisar.

Em 2026-09-06 o `GuardaCatalogoSmoke` reprovou **seis pushes seguidos** desde o dia
anterior, e nada apontou isso: produção ficou no bin de 05/09 enquanto tudo era
testado no sandbox.

Agora, ao falhar, o workflow grava `DEPLOY-FALHOU.txt` na pasta de produção, e o
`RECONECTAR.bat` mostra um alerta grande ao encontrá-lo. O arquivo some sozinho no
primeiro deploy que passar. Para conferir na mão:

```bash
gh run list --repo lcruan9-code/migrador-web-local --limit 3
```

O remote do repositório chama-se `backup`, não `origin`.

---

## 9. O que ainda falta validar (e o que trava sozinho)

Três coisas estão escritas e testadas, mas **nunca rodaram contra o banco do
cliente**. Não é o mesmo que estar pronto — e o worker recusa cada uma até que
esteja.

| O que | Como está | O que falta |
|---|---|---|
| **PROSYSTEM** | steps escritos, compilando | um `.sql` real de cliente |
| **Extração p/ novo CNPJ** | validada com dump real de **uma** empresa | um banco com **duas ou mais** empresas |

### Como promover um sistema

**Atualizado em 2026-09-22 — o passo 2 abaixo estava desatualizado e quebra o build.**
`SistemaCatalogado.status` em `sistemasCatalogados.ts` é tipado como
`Exclude<StatusSistema, "ok">` — o TypeScript **rejeita** `status: "ok"` ali (erro só aparece
no build da Vercel, não no `tsc` local se você não rodar `next build`). O correto, pelo próprio
cabeçalho do arquivo ("quando um sistema é mapeado no worker, ele sai deste arquivo e entra em
SISTEMAS — a tarja sobe para 'Ok' sozinha"):

Os lados mudam **juntos**, sempre:

1. tirar o nome de `SEM_VALIDACAO_EM_BANCO_REAL`, em `adaptador/FabricaMigracao.java`;
2. **remover** a linha do sistema em `portal/src/lib/sistemasCatalogados.ts` (não editar
   `status` — o arquivo é só para "mapeado"/"incompleto", e no rodapé diz "ARQUIVO GERADO —
   não editar à mão", mas a remoção pontual de uma linha promovida é segura);
3. **adicionar** o sistema em `portal/src/lib/catalogoSistemas.ts` (array `SISTEMAS`, o
   contrato de verdade com o worker) e, se for origem SQL Server, no `Set`
   `SISTEMAS_SQLSERVER` logo abaixo do array.

Rodar `cd portal && npx next build` antes de dar push é o jeito de pegar esse erro de tipo
**antes** da Vercel — o `next build` local falha exatamente com a mesma mensagem.

O `GuardaCatalogoSmoke` compara os dois e **reprova o deploy** se divergirem. Foi
posto ali porque as duas fontes são separadas: promover num lugar e esquecer do
outro faz o portal anunciar migração automática enquanto o worker recusa — e quem
descobre é o operador, no meio do trabalho.

O multiempresa da extração tem cobertura automática
(`ExtracaoMultiempresaIntegracaoTest`), com um fixture que repete a armadilha da
MDV: empresa 2 usando os locais 3 e 4. Isso reduz o risco, mas não substitui um
banco de verdade — o fixture tem o schema que a extração toca, não os 236 do LC.

---

## 8. Lições do INTERAGE (promovido em 2026-09-09, banco INTEGRADO.GDB)

**8.1 — Confira de qual script o gabarito saiu.** A pasta do INTERAGE tem **quatro**
`.txt` de mapeamento. O gabarito (`docs/gabaritos/interage.md`) veio de uma variante
(`2- SCRIPT BRUNO MARAJO`), não do `3 - Scrip INTERAGE.txt`. Isso produz divergências
reais — no gabarito `produto.codigo` está vazio e `referencia` recebe o código do
produto; no `3 - Scrip` é o contrário. O gabarito decide onde o `.txt` é **ambíguo**;
onde o `.txt` é **explícito**, o `.txt` manda, e a divergência tem de ir documentada no
Javadoc do step. Também é o gabarito que mostra que `estoque`/`ajusteestoque`/
`estoquesaldo`/`grupotributacao` **não vêm do script** — saem dos steps compartilhados
que o adapter acrescenta no fim.

**8.2 — O pacote do sistema pode já existir, escrito de outro script, e estar errado.**
O `syspdv/interage/` tinha 11 arquivos de uma passada anterior. Estavam incompatíveis com
o banco real: colunas que não existem em TABPRO/TABCLI (`REGMSMED`, `UNEMB`, `CODBARCX`,
`NMFIADOR`, `VLMTCLI`…) e `rs.getInt()` em `CODPRO`/`CODCLI`/`GRUPRO`, que são **VARCHAR**
no Firebird do INTERAGE — quebraria só em runtime. **Antes de escrever, liste as colunas
reais** (`RDB$RELATION_FIELDS`) e confira o pacote existente contra elas.

**8.3 — Promover exige um terceiro lugar.** Além dos dois da seção anterior, o
`adaptador/GuardaCatalogoSmoke.java` tem uma **lista hardcoded** dos sistemas que devem
ser recusados. Esquecer dela faz o smoke reprovar e o **deploy travar em silêncio** —
é o mesmo modo de falha dos seis pushes perdidos em 2026-09-06.

**8.4 — Contagem baixa não é bug até você olhar a origem.** O INTERAGE fechou com
NCM=2, CEST=0 e UNIDADE=1, contra 100/1245/153 do gabarito. Parecia filtro comendo linha
(o erro clássico da §3.1). Era o dado: aquele banco tem 2 `CLASFISCAL` válidos, nenhum
`CEST` e um único par `(UNIDADE, QTDEMB)`. **Confira a distribuição na origem antes de
abrir erro** — uma consulta custa segundos, um ciclo de correção custa a migração inteira.

**8.5 — Rodar migração de teste sem portal e sem tocar produção.** Sobe um worker
isolado numa porta própria, com workdir separado (é de lá que sai `logs-migracoes/`):

```bat
set PORT=8099
set ADMIN_SENHA=<qualquer>
java -Dfile.encoding=UTF-8 -cp "<repo>\worker-java\bin;<repo>\worker-java\lib\*" br.com.lcsistemas.syspdv.AppWorker
```

E dispara o job pelo caminho de arquivo único (`ProcessarHandler`), que aceita até o
limite de 80 MB:

```bash
curl -X POST "http://127.0.0.1:8099/api/processar" \
  -F "sistema=interage" -F "uf=PA" -F "cidade=ABAETETUBA" -F "regime=SIMPLES" \
  -F "arquivo=@C:/caminho/BANCO.GDB;filename=BANCO.GDB"
# devolve {"jobId": "..."} → GET /api/status/{jobId} traz os logs e os ins/ign/err por step
```

O `curl -F` precisa de **caminho Windows**; caminho do Git-Bash falha. E o worker de
produção continua na 8080 — confira com `Get-CimInstance Win32_Process` antes de matar
processo Java, para não derrubar o que está no ar.

---

## 9. Lições do C-PLUS (promovido em 2026-09-09, banco CPlus.FDB)

**9.1 — CST que não existe na origem, e a cascata que o script deixa errada.** O C-PLUS não guarda
CST no produto: guarda `CODCALCULOICMS`, cujo *nome* é texto livre digitado pelo operador. O
script deduz o código desse texto em **dois blocos seguidos** — um de CSOSN, um de CST — e o
segundo sobrescreve o primeiro. Rodar os dois em sequência, como está escrito, joga todo cliente
do Simples na tabela de CST. No step, cada bloco é um caminho e a escolha é pelo regime do job
(§3.6). E compare **sem acento e sem caixa**: "Cálculo Não Tributados", "NAO TRIBUTADO" e
"não trib." têm de cair no mesmo lugar.

**9.2 — `ins=0` num cadastro pode ser o certo.** O `UnidadeStep` do C-PLUS fecha em 0: a origem só
tem `UN`, que já é uma das 36 unidades fixas do LC, e o script insere apenas
`where unidade not in (select descricao from lc_sistemas.unidade)`. O produto casa com a que já
existe — por isso o mapa do step tem de **carregar as preexistentes** antes de inserir, senão o
produto sai sem unidade. Vale para qualquer cadastro cujo `DELETE` seja `where id > N`.

**9.3 — Confira quantas tabelas de preço a origem tem.** O script espalha quatro
(`CODPRECO` 000000001/2/4/5) para `preco_venda`..`preco_venda4`. Este banco só tem as tabelas 1 e
2, então venda3/venda4 saem zerados — e isso é o dado. Ler `PRECO` antes de investigar economiza
um ciclo.

**9.4 — Saldo, nunca o valor da nota.** `CONTARECEBER.VALOR` é o valor original; os pagamentos
parciais estão em `CONTARECEBERREC` e o que vai para o LC é `VALOR − SUM(haveres)`. No pagar a
própria origem mantém `VALORPG` acumulado, então o saldo é `VALOR − VALORPG`. Migrar o valor cru
cobra do cliente o que ele já pagou — é o erro mais caro que este tipo de script esconde.

**9.5 — Cadastro com IE e RG trocados.** O C-PLUS grava a inscrição estadual no lugar do RG em
pessoa física e vice-versa em jurídica; o script corrige com quatro `UPDATE` no fim. No step isso
vira decisão na hora de gravar, pelo tamanho do documento — e quando os dois campos vinham iguais,
os dois ficam vazios.

**9.6 — O contador de INSERT precisa entender concatenação Java.** Contar coluna × valor com regex
sobre os literais entre aspas dá **falso positivo** em todo INSERT que concatena constante
(`… + ID_EMPRESA + …`): a constante desaparece e o valor "falta". O script de contagem tem de
trocar cada trecho não-literal por um token antes de contar. Está em
`scratchpad/conta_insert.py` do ciclo do C-PLUS.

---

## 10. Lições do CMM SISTEMAS (promovido em 2026-09-22, banco `Segunda_almeidaDestino.bak`)

**10.1 — O `.txt` deste sistema é MySQL-staging, não SQL Server.** O gabarito e o script
(`docs/gabaritos/cmmsistemas.md`, `2 - SCRIPT.txt`) foram escritos contra uma cópia já importada
no MySQL (schema `cmm_sistemas`, tabelas/colunas minúsculas: `produtos`, `grupos`, `contasreceber`…).
O banco real (SQL Server, schema `dbo`) tem nomes **completamente diferentes**: `Produtos`,
`Grupos`, `Marcas`, `Unidades`, `Tributos`, `EstFil`, `Clientes`, `ContasReceber`, `ContasPagar`
(PascalCase). Sem restaurar o `.bak` e listar `INFORMATION_SCHEMA.COLUMNS` antes de escrever o
step, qualquer suposição de nome bate errado — o de-para column-a-column teve de ser refeito do
zero a partir do schema real, usando o `.txt` só para a **regra de negócio**.

**10.2 — Fornecedor mora dentro de Clientes.** Não há tabela própria de fornecedor: é
`dbo.Clientes WHERE CadFor = 1`. O `ContasPagar.CodFor` referencia `Clientes.CodCli` do mesmo jeito
que `ContasReceber.CodCli` — os dois mapas (`mapaClienteCmm`, `mapaFornecedorCmm`) são chaveados
pelo mesmo `CodCli`, o que evita o join por nome que o `.txt` original fazia (`fornecedor.nome =
clientes.nome`), mais frágil.

**10.3 — CST/CFOP por `id` fixo, não por `codigotributario`.** Diferente do RM (que resolve
dinamicamente via `SELECT codigotributario, tabela FROM lc_sistemas.cst`), o script CMM hardcoda
os `id` da tabela `cst` diretamente (22/19/20/15 para SIMPLES, 10/5/1 para NORMAL). Conferido
contra o seed de `banco_novo.sql`: são os mesmos `id` de sempre (`cst` é dado de referência estático
do app, igual em todo destino), então o hardcode é seguro — só decidiu não duplicar uma consulta
que sempre devolve o mesmo resultado. `id_cfop` é sempre 289, exceto quando `id_cst` é 22 (então
355) — o mesmo par de constantes que RM/Better já usam.

**10.4 — Categoria/Fabricante podem fechar em zero, e é o dado certo.** O SCRIPT exclui
`'PADRAO','GERAL','DIVERSOS'` de `Grupos`/`Marcas`; no banco de teste (`Segunda_almeidaDestino`),
`Grupos` só tinha `GERAL` e `Marcas` só tinha `Diversos` — os dois excluídos, os dois steps
fecharam com `inseridos=0`. Não é bug (mesma lição do INTERAGE, §8.4): o produto ainda resolve
`id_categoria`/`id_fabricante` para os defaults (`id=1`) via `AjusteGeralStep`.

**10.5 — `estoque`/`ajusteestoque`/`estoquesaldo`/`grupotributacao` não têm step próprio.** Igual
ao INTERAGE (§8.1): o `AjusteGeralStep` e o `GrupoTributacaoStep` compartilhados fazem esse
trabalho a partir de `produto.estoque` (preenchido pelo `ProdutoStep` via `LEFT JOIN EstFil ON
CodFil=1`) e de `produto.id_cst`/`id_ncm`. Escrever um step próprio para essas tabelas seria
trabalho duplicado.

**10.6 — Telefone: a regra da casa (§4) vence o SQL literal do script.** O `.txt` original grava
telefone/celular como STRING formatada (`replace(telefone,')',')9')` etc.), incompatível com o
padrão do worker (dígitos via `limparTelefone`). Onde o script mexe em formato de telefone, a regra
geral do worker manda — não o literal do `.txt` (diferente de decisões de negócio como cascata de
CST ou filtro de categoria, onde o `.txt` manda).

**10.7 — Smoke local: teste contra MySQL descartável não reflete o destino real (H2).** O worker
roda em "Modo SQL Output" com destino **H2 embutido** (`MODE=MySQL`), não MySQL de verdade — ver
`MigracaoEngine.migrar()` (bootstrap via `SqlFileRunner.runFromResource(...banco_novo.sql)`). Rodar
o `GrupoTributacaoStep` contra um MySQL 5.7 de teste (o container `uni-test-mysql` do §2) falhou com
`Can't reopen table: 't'` — restrição do cliente/servidor MySQL a `TEMPORARY TABLE` referenciada
duas vezes na mesma query. Contra H2 (o destino real), o mesmo step passou limpo. **Para validar um
sistema novo ponta-a-ponta, monte o destino H2 exatamente como o `MigracaoEngine` monta** (schema
`lc_sistemas` + bootstrap de `banco_novo.sql` + `SET REFERENTIAL_INTEGRITY`), não um MySQL solto —
senão um falso-negativo no `GrupoTributacaoStep` pode custar um ciclo inteiro de investigação em
código que não tem bug nenhum.

**10.8 — `sistemasCatalogados.ts` não aceita `status: "ok"` — é um erro de tipo, não estilo.**
`SistemaCatalogado.status` é `Exclude<StatusSistema, "ok">` de propósito (o cabeçalho do arquivo
já dizia isso: "quando um sistema é mapeado no worker, ele **sai** deste arquivo e entra em
SISTEMAS"). Setar `status:"ok"` ali compila normal no editor e só quebra no `next build` — que é
exatamente o que a Vercel roda no deploy. Aconteceu na promoção do CMM: o primeiro push
publicado ficou com o site na versão antiga porque o build da Vercel falhou (TS2322) e ninguém
tinha rodado `next build` local antes. Corrigido na seção "Como promover um sistema" acima — a
promoção correta é **remover** a linha de `sistemasCatalogados.ts` e **adicionar** em
`catalogoSistemas.ts`.

**10.9 — Vercel não republica sozinha a cada push.** `deploy/Publicar-Producao.ps1` (chamado pelo
`RECONECTAR.bat`) só reaponta/republica o portal na Vercel quando a URL do túnel Cloudflare mudou
desde a última vez — é assim que evita rebuilds desnecessários. Um push que só muda código do
portal (sem reiniciar o worker/túnel) **não** dispara deploy na Vercel sozinho. Para forçar:
`powershell -File deploy\Publicar-Producao.ps1 -Forcar`. Sem isso, o `git push` atualiza o
GitHub (e o worker via Actions) mas o site em produção continua servindo o commit anterior.

---

## 11. Lições do SGA SISTEMAS (promovido em 2026-09-22, banco `SAC4WIN.FDB`)

**11.1 — Colunas "Id" no Firebird podem ser VARCHAR, não int.** `IDPRODUTO`, `IDGRUPO`,
`IDSUBGRUPO`, `IDMARCA`, `IDCLIENTE`, `IDFORNECEDOR`, `IDCEP`, `IDCOMPRA`, `IDPARCELA`,
`IDCARTAO`, `CODIGOBARRA` são todos `VARCHAR(25)` neste banco, apesar do nome. Só
`CODIGOPRODUTO`/`CODIGOCLIENTE`/`CODIGOFORNECEDOR` são `INTEGER` de verdade. Confirmado via
`RDB$RELATION_FIELDS` **antes** de escrever qualquer step — a mesma lição do INTERAGE (§8.2),
de novo confirmada: nunca assuma tipo pelo nome da coluna.

**11.2 — O `.txt` altera a tabela de DESTINO, não só a de origem.** A maioria dos scripts só
faz `ALTER TABLE` na origem (staging). O do SGA faz
`alter table lc_sistemas.fornecedor add column codigo varchar(10)` — usa o próprio destino como
staging para depois casar `PROREFERENCIA.IDFORNECEDOR` com esse `codigo`. Em Java isso não precisa
tocar o schema: virou só um `Map<codigo, id>` construído durante o `INSERT` (via
`RETURN_GENERATED_KEYS`), igual a qualquer outro mapa de resolução.

**11.3 — Duas chaves diferentes para o mesmo fornecedor.** O produto liga a fornecedor por
`PROREFERENCIA.IDFORNECEDOR = FORNECEDORES.CODIGOFORNECEDOR` (código), mas o `pagar` liga por
**nome** (`FORNECEDORES.NOMEFORNECEDOR = lc_sistemas.fornecedor.nome`). O `FornecedorStep` monta
os **dois** mapas (`mapaFornecedorSgaCodigo` e `mapaFornecedorSgaNome`) no mesmo laço de insert —
não dá para adivinhar qual chave usar sem ler os dois blocos do `.txt` até o fim.

**11.4 — `ativo` pode estar invertido na origem.** O SCRIPT faz `IF(ativo=0, 1, 0)` — não é erro
de tradução, é o dado: nesta origem `ATIVO=0` significa "sem baixa" (produto válido) e `ATIVO=1`
é o caso raro (excluído/baixado). Só ficou claro comparando a proporção esperada no gabarito
(97% `ativo='1'` no destino) com o mapeamento — bateria trocado se fosse aplicado sem inverter.

**11.5 — Cliente/fornecedor sem telefone nas colunas do INSERT.** Igual à lição 10.6 do CMM: o
`.txt` do SGA só usa `TELEFONE`/`CELULAR`/`FAX` dentro do texto de `obs`, nunca nos campos
`telefone`/`tel_comercial`/`fone`/`fax` do INSERT. A regra da casa (§4) venceu de novo: os steps
gravam também nos campos próprios via `limparTelefone`, além do texto em `obs`.

**11.6 — CST/CFOP por REGIME aqui é dinâmico (código real), não id fixo.** Diferente do CMM
(que hardcodava `id` da tabela `cst` direto), o SGA computa um **código tributário** de verdade
a partir de `PRODUTOS.CSTPRO` (3 dígitos: origem+CST) — NORMAL usa `substr(cstpro,2,2)`, SIMPLES
faz cascata numérica (`0/10/20→'102'`, `60→'500'`, `41→'400'`, `40/50→'300'`, senão o próprio
valor) — e só **depois** busca o `id` em `lc_sistemas.cst` por `codigotributario`+`tabela`, igual
ao RM/SGBR. `id_cfop` continua fixo por `id_cst` (9 ou 22 → 355, senão 289 — mesmas constantes de
sempre, batidas contra o seed de `banco_novo.sql`).

**11.7 — Firebird 3.0/4.0/5.0 em rede não abrem ODS de versão diferente, mesmo isql local abrindo.**
`isql.exe` conecta local (protocolo IPC/XNET do Windows) e não checa o ODS da mesma forma que o
protocolo de rede (`jdbc:firebirdsql://`). O `SAC4WIN.FDB` é ODS 12.0 (Firebird 3.0): o `isql` do
pacote 3.0.14 abriu de cara em local, mas o Firebird 4.0.6 via rede recusou com
"found 12.0, support 13.0" — a versão do engine tem de bater com o ODS do arquivo pela via de
rede, que é a que o worker de verdade usa (`GerenciadorFirebird` sobe o servidor certo por
detecção de versão). Ao testar manualmente, confirme o ODS antes de escolher qual pasta
`FIREBIRD/Firebird-X.Y.Z.manual` subir como servidor.

**11.8 — Máquina de desenvolvimento já tem um Firebird de produção rodando na 3050.** Existe um
`fbserver.exe` (não o `firebird.exe` deste repo) já ocupando a porta 3050 nesta máquina — é
provavelmente serviço de produção para outros clientes, e `taskkill /IM firebird.exe` não o afeta
(nome de processo diferente). Para testar uma versão específica do Firebird manualmente sem
disputar porta, mude `RemoteServicePort` no `firebird.conf` da pasta escolhida para uma porta livre
(ex.: 3052) — e **reverta o arquivo depois** (`git checkout`), porque `firebird.conf` e os
`security*.fdb` de cada pasta `FIREBIRD/Firebird-X.Y.Z.manual` são versionados no repositório.

**11.9 — BUG REAL DE PRODUÇÃO (corrigido em 22/09/2026): troca de versão ODS podia subir o
Firebird só em IPv6, e o worker travava em "porta não respondeu".** Primeira migração real de SGA
em produção falhou assim: `GerenciadorFirebird` detectou corretamente que o banco precisa de
Firebird 3.0 (ODS 12.0), matou o processo antigo (2.5) que ocupava a porta 3050, e tentou subir o
3.0.14 — mas o `firebird.exe -a` só fez bind em `[::1]` (IPv6), nunca em `127.0.0.1` (IPv4),
provavelmente porque o socket IPv4 da porta recém-liberada ainda estava em TIME_WAIT no Windows.
`portaAtiva("localhost", ...)` resolve "localhost" para IPv4 primeiro nesta máquina, então a
checagem via socket **e** a URL JDBC de conexão real falhavam mesmo com o Firebird genuinamente
de pé — "Porta 3050 não respondeu após 6 tentativas", migração inteira abortada.

Reproduzido de forma determinística com o `SAC4WIN.FDB` real (harness descartável, mesmo fluxo de
`MigracaoEngine.conectarOrigemComAutoRetry`). Corrigido em `GerenciadorFirebird`:
`hostDeLoopbackQueResponde(porta, timeout)` agora testa `127.0.0.1` **e** `::1` explicitamente
(não só o literal "localhost"), e `iniciarInstalacaoObtendoHost` devolve qual dos dois respondeu.
`garantirConectividade` e `trocarParaVersao` usam esse host para **ajustar `config.setFbHost(...)`**
quando a resposta veio só por IPv6 (vira `"[::1]"`, formato pronto para a URL JDBC). Sem isso,
qualquer sistema que precise trocar de versão Firebird em produção (não só SGA — qualquer ODS
diferente de 2.5) tinha risco de cair nesse mesmo travamento, de forma intermitente (só quando o
Windows demorasse a liberar o TIME_WAIT do IPv4).


**11.10 — NAVI Vendas / PDV+ trouxe um TIPO DE ORIGEM NOVO: SQLite (24/09/2026).** O NAVI guarda o
sistema inteiro num arquivo só (`navi_db.db`, 110 MB, `PRAGMA encoding = UTF-8`), sem servidor,
sem restore e sem container — é o primeiro sistema assim no worker. O caminho novo é curto de
propósito: `RegistroSistemas` ganhou o tipo `"sqlite"`, `MigracaoConfig.isOrigemSqlite()`, um ramo
no `MigracaoEngine` e `ConexaoSqlite`, que abre `jdbc:sqlite:<arquivo>` com `open_mode=1`
(SQLITE_OPEN_READONLY) — confirmado na sonda: `CREATE TABLE` volta
`[SQLITE_READONLY] Attempt to write a readonly database`. O driver (`sqlite-jdbc`, org.xerial)
entrou em `worker-java/lib` como qualquer outro JDBC; o `lib\*` do `build.bat` já o alcança.

Três armadilhas do SQLite que valem para o próximo sistema assim:
* **Não existe tipo de data.** O NAVI grava ISO-8601 em texto (`2025-08-26T11:57:56.397689`), e
  `rs.getDate` não serve — a data sai por corte dos 10 primeiros caracteres, que é o mesmo
  `substring_index(campo,"T",1)` do script do setor.
* **Número chega como texto com ponto** (`"9.49"`); `StepBase.numBR` já lida (só converte vírgula),
  mas ler com `getDouble` continua proibido pela regra da casa.
* **A chave primária é UUID em texto**, não inteiro: os mapas entre steps são
  `Map<String,Integer>` (`id_produto`/`id_cliente` → id do LC). No receber isso é uma melhoria
  sobre o script, que casava o título com o cliente **pelo nome**.

Medido no banco de referência (o que um teste real deve bater): produto 856 · cliente 17 (18
menos o deletado) · fornecedor 0 · categoria 43 · subcategoria 241 · unidade 8 · NCM 134 · CEST
107 · receber 27 (dos 205 títulos, só os sem linha em `recebimento_pagamento`). Todo produto tem
exatamente um código de barras, e 724 dos 803 começam com 789 — a dança de três tempos do script
(referência → delete → LEFT JOIN → correção) vira, em memória, "primeiro código é referência;
se for EAN e não houver segundo, sobe para `codigo_barras`". Sem contas a pagar: as 205 linhas de
`conta_pagar_receber` são todas `positiva_negativa = 1`, e PAGAR fica bloqueado no portal.

## 12. Lições do LE STORE / Automatec (promovido em 2026-11-03, banco Postgres 17 `SOFTMOBILE`)

* **O nome do sistema não está no banco.** O backup se chama `SOFTMOBILE` (nome interno da
  Automatec) e o produto é o LE STORE — a única pista dentro do banco é a coluna
  `empresas.utiliza_lestore`. Quem procurar "le store" no dump não acha nada.

* **A pergunta "esse código existe no LC?" é contra a tabela `cst` INTEIRA, não contra a do
  regime.** Essa é a lição que vale para qualquer sistema cujo `.txt` tenha a forma
  `if(x not in (select codigotributario from cst), <padrão>, <cadeia>)` seguido de um join com
  `where tabela = 'A'` (ou `'B'`). A origem grava CSOSN na coluna de CST e vice-versa; é por isso
  que a cadeia troca 400→41 no Normal e 40→300 no Simples. Conferir a existência só na tabela do
  regime faz os dois caírem no padrão e a troca nunca acontecer. E traduzir o `.txt` como um
  `switch` fechado com `default: null` é pior: no LE STORE os **168** produtos usam
  `cst_consumidor = 40` e `cso_codigo = 400`, que existem no LC e por isso **passam direto** pela
  cadeia — com o switch fechado os 168 sairiam sem CST. Travado em `LestoreTributacaoTest`.

* **Coluna `cep_*` que não é CEP.** No `clientes` do LE STORE o endereço mora em `cep_004`
  (logradouro), `cep_003` (bairro) e `cep_002` (o CEP de verdade). E `cli_005` não é telefone: é
  o RG da pessoa física e a IE da jurídica.

* **Telefone vai por prioridade, não por posição.** A origem tem `telefone1/2` e `celular1/2`
  no fornecedor e o destino tem dois campos. O único fornecedor da base tem os dois fixos vazios
  e só o celular preenchido — mandar `telefone1` direto para `fone`, como o script faz, entrega
  fornecedor sem telefone nenhum.

* **Comentário do analista no script é tarefa, não enfeite.** O bloco de estoque vinha com
  `id_setor = 1 AND id_empresa = 1` e, ao lado, `## VERIFICAR OS SETORES E EMPRESAS` escrito pelo
  próprio autor. Medido: um setor só ("LOJA"), 158 linhas, 6.404 unidades. Somar todos dá o mesmo
  número aqui e não perde o estoque de quem tiver dois depósitos.

* **Tabela vazia não é tabela ausente.** `creceber`, `creceber_parcela`, `cpagar` e
  `cpagar_parcela` vieram com 0 linhas neste backup, mas existem, têm FK e o script do setor
  migra o receber. Os steps foram escritos e exercitados com títulos inseridos na cópia
  restaurada (aberto, baixado, cancelado, parcial por `valor_pago`, parcial por parcela, quitado
  só pelas parcelas, sem contraparte). **Isso não substitui a conferência contra o relatório do
  sistema antigo na primeira migração real com financeiro** — está registrado em
  `docs/estado/lestore.md`.

* **O `*_parcela` do LE STORE é pagamento, não carnê.** O que entrega é a estrutura:
  `creceber_parcela` tem `id_formapgto` e `cpagar_parcela` tem `id_contacorrente` e `id_caixa`.
  Por isso o que vai para o LC é o saldo (`valor` menos o maior entre `valor_pago` e a soma das
  parcelas), e título com saldo zero não entra.

## 13. Lições do SUPERNET (promovido em 2026-11-05, banco Postgres 9.1 `supernet`)

* **Duas empresas no mesmo banco, por prefixo de tabela.** São 1.125 tabelas em `supernet_`
  (627) e `deposito_` (486) — o mesmo schema duplicado. Só o `supernet_` tem cadastro;
  `deposito_produtos`, `deposito_clientes` e `deposito_fornec` nem existem. Vale conferir o
  prefixo antes de qualquer coisa: escolher o errado dá migração vazia sem erro nenhum.

* **`sr_deleted` é o apagado lógico, e o script do setor só o usa no financeiro.** Toda tabela
  tem `sr_deleted char(1)`: `''` vivo, `'T'` apagado. Aplicar só no financeiro, como o script
  faz, leva 45 produtos e 3 clientes apagados para o sistema novo — entre eles o próprio
  "CONSUMIDOR". O filtro vale em **todo** cadastro.

* **Origem sem tributação nenhuma.** Não existem colunas `cst`, `csosn` nem `cfop` em
  `supernet_produtos`, e `cstpis`/`nat_pis`/`origemmercadoria` estão vazios ou nulos em 100%
  dos 6.314 produtos. O script do setor resolve com duas linhas fixas — `15, 289` para SIMPLES
  e `1, 289` (comentada) para NORMAL. É o mesmo caso do MODERNIZA. Mas **resolva pelo código**
  ('102' na tabela B, '00' na tabela A), nunca pelo id: 15 e 1 são ids de uma versão do banco
  do LC.

* **`ativo` existe e não serve de filtro.** 6.300 vazios e 14 linhas espalhadas em
  '0','D','2','6','M','C','7','N',',','3' — sem domínio e sem padrão. Quem diz o que está vivo
  é o `sr_deleted`.

* **`00000000` é "sem NCM", não um NCM.** 4.387 dos 6.314 produtos estão assim; só 1.652 têm
  NCM de 8 dígitos de verdade. O `and ncm > 0` do script é obrigatório — sem ele o cadastro
  ganha um NCM zerado com 4.387 produtos pendurados, que a SEFAZ rejeita.

* **O saldo do título tem QUATRO deduções.** `valor − (vlpago + parcial + devoluc + desconto)`.
  Filtrar por `vlpago < valor` traz 4.257 títulos em vez de 533, porque ignora as outras três.

* **O relatório do operador corta o resíduo de um centavo.** A fórmula com `saldo > 0` dá 535
  títulos / R$ 36.463,90; o relatório do sistema antigo mostra 533 / R$ 36.463,88. A diferença
  são dois títulos de R$ 0,01 — um cujo valor total é 0,01 e um resíduo de baixa parcial. O
  corte adotado é `> 0.01`. **Peça o relatório de faturas em aberto antes de escrever o
  `ReceberStep`**: foi ele que revelou o limiar, que nenhum dado do banco explica sozinho.

* **O título aponta para `clientes.codigo`, não para `sr_recno`.** `codigo` casa 28.605/28.605;
  `sr_recno` casa **zero**. É `varchar(6)` com zeros à esquerda (`'000046'`) nas duas pontas —
  a chave do mapa tem que ser a string, não o inteiro.

* **Cliente e fornecedor guardam a cidade por NOME** (`varchar(20)`) mais a UF, sem ligação com
  a `supernet_cidade` do próprio sistema — que ainda traz duas colunas de IBGE que discordam
  entre si (`ibge`=1200011 e `ibge_dig`=1200013 para ACRELANDIA). Casar por nome+UF contra a
  tabela do LC, sem acento e sem caixa; nome que existe em mais de um estado sem UF fica no
  padrão do portal em vez de chutar.

* **A marca de balcão da origem é `consumidor = 'S'`**, e pode cair em cadastro com nome de
  gente. Aqui pegou `000000` "XXX" e `000060` " ANTONIO PATRAO". Antes de excluir, confira:
  os dois estavam sem CPF, sem telefone, sem endereço e **sem título em aberto** — eram as
  contas de balcão/casa da loja.

* **Sigla de unidade torta não se conserta.** 24 siglas distintas, com UND 6.115, UMD 75,
  UM 38, UN 23, UNT 18. Parecem erro de digitação, mas trocar é inventar dado; só o vazio
  vira `UN`. A lista sai no log para o operador decidir no cadastro do LC.

* **O script do setor pode estar desatualizado em relação ao schema do LC.** Este incluía
  `descricao` em `cest` e `obs` em `fornecedor` sem conferir — e montava a categoria por um
  join com `supernet_grupos`, que nesta base está vazia. Rodar o script como está daria produto
  sem categoria. O `validar_colunas.ps1` é quem pega esse tipo de erro.

* **A infra da origem também é parte da migração — e o E2E costuma pular ela.** A primeira
  migração real do SUPERNET morreu em `[Postgres] ❌ Servidor não ficou pronto a tempo` com o
  mapeamento 100% certo: a sonda de prontidão do `GerenciadorPostgres` usava `pg_isready`, que
  **só existe do PostgreSQL 9.3 pra cima**, e o cliente é 9.1.14. O container estava de pé em
  12 s e o worker gastou os 120 s do timeout. A prova contra a base real tinha subido o
  Postgres à mão e chamado os steps direto, pulando justamente o pedaço que quebrou. **Numa
  origem que precisa de Docker, prove a subida pelo `prepararInstancia`, não só os steps.**
  Hoje a sonda é uma conexão JDBC na porta do host — a mesma que a engine abre depois —, vale
  para qualquer versão e não dá "pronto" cedo demais durante o `initdb` (que escuta só no
  socket unix).

* **Lista de de-para comprida com "senão usa a própria coluna" é sinal de campo composto.**
  No VSM (OURO FARMA) o script do setor tem um `IF` de 13 ramos sobre `produtos.FISCAL` e,
  no que sobra, usa o `FISCAL` cru como código tributário. `FISCAL` é `char(3)` e guarda
  **duas coisas**: origem da mercadoria no 1º dígito e CST nos dois últimos — as 25
  combinações medidas na base fecham todas assim. Como CSOSN também tem três dígitos, o
  "senão" casa **por acidente**: `'500'` (origem 5 + CST 00) virava CSOSN 500 em 439
  produtos, e o PDV deixava de cobrar ICMS por achar que já fora retido por ST; `'300'` e
  `'400'` viravam imune e não-tributada. Lendo como origem+CST, os 54.415 caem na regra certa
  e ainda sobra o `origem_produto`, que o script descartava. **Quando a lista for longa e
  tiver fall-through, conte quantos valores da base caem nele e veja com o que eles casam.**

* **Texto torto: meça quantas linhas cada conserto estraga antes de escolher.** O dump do VSM
  tem **dois formatos na mesma coluna**: a maioria dos nomes em cp1252 de um byte (que o JDBC
  já entrega certos) e uns 10 em UTF-8 guardado dentro da coluna cp1252 (`DERMAGLÓS` chega
  `DERMAGLÃ“S`). A correção óbvia — `CONVERT(CAST(col AS BINARY) USING utf8mb4)` — conserta os
  10 e devolve **NULL em 361 dos 373** nomes não-ASCII. Trocar 10 tortos por 361 destruídos é
  péssimo negócio. O conserto certo foi no Java, caso a caso, com três travas: só mexe em
  texto que tenha `Ã`/`Â`, só se os bytes voltarem a cp1252 sem perda, e só se forem UTF-8
  **válido** — essa última salva `MÃOS` (`c3 4f`), que tem a marca do problema mas não é o
  problema. Parente do SISCOMERCIO, com a diferença de que lá a base inteira era um formato só.

* **Expandir sigla por "primeira letra" é como se marca antibiótico de psicotrópico.** A
  tradução da portaria de controlados (A1/A2/A3 amarela, B1/B2 azul, C1..C5 branca) parecia
  um `switch` na primeira letra — e `AN`, que são **200 antibióticos** da base do VSM, viraria
  "R. AMARELA: AN". Erro sanitário, não cosmético. A tradução tem de ser por **lista fechada**,
  e o que não está nela passa com a sigla crua. Quem pegou foi o teste unitário, antes do build.

* **Antes de confiar na coluna de baixa, veja se ela é nula no grupo inteiro.** No SHOFICINA
  (Access, oficina mecânica) o script do setor decide "título em aberto" por
  `saldo = valor − (ecf_dinheiro + ecf_cheque + ecf_cartao + ecf_boleto)`. As colunas `ECF_*`
  são a forma de pagamento **no caixa** — e são **nulas em todos** os 4.931 títulos a pagar.
  O script zera os nulos antes, o saldo vira igual ao valor, e `saldo > 0` passa a ser
  verdadeiro para a tabela inteira: migraria **R$ 1.913.775,61** de contas a pagar quando o
  que está em aberto é **R$ 46.581,42** — **97,6% do valor já estava pago**. Quem marca a
  baixa é a coluna `PAGO` ('S'/'N', preenchida em 100% das 26.708 linhas), que o script nunca
  olha. No receber o mesmo critério errava para o outro lado, deixando entrar 41 títulos
  quitados (quem pagou em duas formas tem cada parcela menor que o total). **Regra: meça a
  distribuição de nulos da coluna de baixa POR GRUPO antes de usá-la como filtro — uma coluna
  que só o PDV preenche não serve para o contas a pagar.**

* **Nome de cidade digitado no balcão precisa de chave sem acento e sem caixa.** No SHOFICINA
  um único município aparece em **15 grafias, 322 linhas**: `CONCEICAO DO JACUIPE`,
  `CONCEIÇÃO DO JACUIPE`, `Conceição do Jacuipe`, `Conceição do Jacuípe`,
  `conceição do jacuipe`… e a UF vem `BA`, `Ba` e `ba`. Comparar o texto cru com a tabela
  `cidades` do LC acha **uma** delas. Detalhe que mostra o tamanho da armadilha: contar o
  problema com `LIKE '%JACUI%'` devolve 307 e não 322, porque as 15 linhas com `JACUÍPE`
  acentuado não casam nem na própria contagem. Normalizar por `Normalizer.NFD` + remoção de
  diacrítico + maiúscula resolveu 372 clientes. **Abreviação e erro de digitação continuam
  sem casar de propósito** — adivinhar município é inventar cadastro.

* **Código de fornecedor pode morar na coluna do cliente.** No SHOFICINA,
  `CONTAS.COD_FORNECEDOR` é **zero nas 26.708 linhas**, e quem guarda o fornecedor do título
  a pagar é `COD_CLIENTE`. Pior: 4.563 títulos têm um código que existe **nas duas** tabelas,
  `CLIENTES` e `FORNECEDORES`. Quem decide onde procurar é o `TIPO` do título, não o código.
  Parece erro de digitação no script do setor, e não é — vale comentário no step, senão
  alguém "conserta".

## HOS (farmácia) — Firebird 4.0, medido em 10/11/2026

* **O script do setor pode estar num dialeto que não é o da origem.** O do HOS é MySQL
  contra um schema `hos` — porque o setor converte a base antes de rodá-lo. O cliente entrega
  um `.FDB` (ODS 13 → FB 4.0). Nada no script pode ser usado sem conferir tabela e coluna
  contra o Firebird: três coisas que ele assume não existem lá.

* **Comparar texto com acento num filtro é bomba-relógio.** O script filtra
  `pago = 'Não'`; a base grava `'NÃO'`. O contas a pagar sairia com **0 linhas, sem erro
  nenhum** — o tipo de falha que passa na conferência e chega ao cliente. São 419 títulos,
  R$ 312.678,68. E `PAGO` nem é coluna armazenada: é **calculada**
  (`TOTAL_PAGO_LIQUIDO >= TOTAL`). Quando existe a conta por trás, filtre pela conta, não
  pelo rótulo.

* **Código numérico em origem que usa DOUBLE não pode passar por `getString`.** No HOS,
  `CODIGO`, `COD_BARRA`, `CODIGO_CEST` e `COD_NBM` são DOUBLE PRECISION. O Jaybird devolve
  `7.896026170635E12` para o EAN `7896026170635`: o produto chega ao LC com um código que não
  bipa. Converter por `BigDecimal` resolve, e vale um teste próprio — foi o primeiro que
  escrevi aqui. Pelo mesmo motivo o **CEST perde o zero à esquerda** (`0300504` gravado
  `300504`), e aí não casa com tabela nenhuma.

* **`numBR` não serve para coluna que é DOUBLE de verdade.** Ele existe para origem que
  guarda número como texto. Num DOUBLE grande o driver devolve notação científica e o
  `numBR` limpa o "E": `1.0E7` vira `1.07`. Em coluna genuinamente numérica, `getDouble`
  com `wasNull` é o certo — e o comentário tem de dizer por quê, senão parece violação da
  regra da casa.

* **A coluna que o script não preenche pode ser a que o grupo de tributação usa.** O script
  do HOS não leva `trib_icmsaliqsaida`. É justamente por ela que o `GrupoTributacaoStep`
  agrupa: sem ela, os 65.817 produtos caem num grupo só com **ICMS 0%** e o PDV do cliente
  para de cobrar imposto. Aqui a alíquota estava escrita dentro do texto da própria origem
  (`ICMS 17,50%`), e foi extraída de lá. **Antes de entregar, olhe o que alimenta o
  `GrupoTributacaoStep`.**

* **"Classificação" quase nunca quer dizer a mesma coisa em duas tabelas.** Em
  `PRODUTOS.CLASSIFICACAO` é a categoria comercial (BOMBONIERE, ÁGUA E BEBIDAS); em
  `CLASSIFICACAO_NBM.CLASSIFICACAO` é o NCM de 8 dígitos. Casar as duas por texto devolve
  **zero**; a ponte certa é `PRODUTOS.COD_NBM = CLASSIFICACAO_NBM.CODIGO`, que casa 65.816
  dos 65.817.

* **Duas fontes de estoque que discordam em 10x.** `ESTOQUES.EST_ATUAL` soma 480.792 em
  4.469 produtos; `PRODUTOS.EST_ATUAL` soma 48.088 em 2.244. Não dá para escolher no
  palpite — é pergunta para o operador. (Aqui ficou `ESTOQUES`, a tabela própria, que é
  também a do script.)

* **Contas a receber que não existe como título.** No HOS o fiado é um livro-caixa
  (`CREDIARIOS`): cada linha é COMPRA, PAGAMENTO, RENEGOCIACAO, ESTORNO ou DESCONTO, e o
  título é o que sobra. Qual crédito abate é **decisão de negócio**, não detalhe técnico: só
  PAGAMENTO dá 4.171 títulos e R$ 81.949,55; abatendo também a renegociação some R$ 652,24
  que o cliente já renegociou. Pergunte antes de escolher.

* **Lista de balcão não se herda de outro sistema.** Além de BALCAO e CONSUMIDOR, esta base
  tem **VENDA A PRAZO** como cadastro de cliente. E a comparação tem de ser **exata sobre o
  nome normalizado**: um `startsWith("BALCAO")` apagaria um cliente de verdade chamado
  "BALCAO DA SORTE" — e o título dele junto.

* **Não complete código fiscal curto.** O CEST de 6 dígitos é zero à esquerda perdido e se
  recupera; o de 5 dígitos (`17097`) não é CEST nenhum, e completar até sete inventa um
  código que ninguém cadastrou. Ficar sem é o resultado certo. Foi um teste que pegou isso
  no meu próprio código.

* **Convênio existe no destino desde sempre e ninguém usava.** `lc_sistemas.convenio` e
  `conveniocliente` já estavam no `banco_novo.sql`, com as colunas certas; o HOS é o primeiro
  sistema do worker a preenchê-las. Quando a tabela da origem vem **vazia** (é o caso desta
  base), o SELECT tem de ser adaptativo (`probeColumns` + `colExpr`): sem nenhuma linha para
  conferir, cravar nome de coluna é apostar na base do próximo cliente.

* **Valor medido numa base só não vira constante no código.** Eu tinha fixado
  `origem_produto = "0"` porque `ORIGEM_CST` é 0 nos 65.817 produtos da base de referência.
  O HOS tem 10 migrações: na primeira farmácia com produto importado isso sairia como
  "nacional" num campo fiscal — e em silêncio, porque ninguém confere coluna que sempre teve
  o mesmo valor. Coluna que existe na origem se **lê**; o padrão é para quando ela falta.

* **Constante "neutra" deixa de ser neutra quando o sistema passa a preencher a tabela.**
  `ID_CONVENIO = 1` é inofensivo nos 68 sistemas em que `convenio` fica vazia — 1 não é
  convênio nenhum. No HOS, que é o primeiro a preencher a tabela, o id 1 vira o primeiro
  convênio migrado, e os títulos de fiado de balcão sairiam todos atribuídos a ele. Ao
  implementar o primeiro sistema que popula uma tabela até então vazia, **revise as
  constantes que apontam para ela**.

* **Plano de contas: lançamento vai em conta ANALÍTICA.** O script do HOS usa
  `id_planocontas = 28`, que no `banco_novo.sql` é "Receitas Operacionais", **sintética** —
  cabeçalho de agrupamento. A constante da casa (`ID_PLANOCONTAS_REC = 29`) é "Vendas",
  analítica. Antes de aceitar um id de plano de contas vindo de script, confira o
  `categoria_conta` da linha.

* **Tirar um sistema implementado do catálogo de 836 quebra a busca da tela.** O
  `sistemasCatalogados.ts` não é lista de "ainda não implementados": é de lá que
  `SISTEMAS_UI` tira `migracoes`/`temScript` do sistema implementado (o status vira "ok"
  sozinho). Apagar a entrada do HOS "por ser duplicada" zerou as 10 migrações dele e a busca
  por "HOS" passou a devolver **"Delphos Sistemas"** (Delp·**hos** contém o termo). Como o
  fluxo de solicitação chama `buscarSistemas(nome, 1)` e **seleciona o topo sozinho**, uma
  migração de cliente real entrou como `delphossistemas` e morreu procurando a tabela
  `C000025` do whitelabel na base do HOS. Travado em `portal/scripts/teste-busca-sistemas.mjs`.

## CONECT PDV — Firebird 2.5, medido em 11/11/2026

* **Tabela com nome de recebível pode não ser o recebível.** O step do CONECT PDV lia
  `CONTA` — nome perfeito, schema perfeito, e **7 linhas**. O crediário estava em `PARCELAS`
  (1.236 linhas, R$ 225 mil). Foi para produção e o cliente recebeu 7 títulos de um total de
  R$ 227 mil. Antes de escolher a tabela do financeiro, **conte as linhas de todas as
  candidatas**: o nome não decide, o volume decide.

* **O relatório que vem junto com a base é a especificação.** O cliente mandou o extrato que
  o próprio sistema emite, e o **filtro impresso no cabeçalho** dizia a resposta:
  "TODAS AS CONTAS A PRAZO **+ PARCELAMENTOS**" — duas origens, e o step só lia uma. O total
  do relatório (R$ 227.083,03) virou o critério de aceite, e foi ele que decidiu que o título
  sai pela coluna `DIVIDA` e não pela `VALOR`.

* **"Em aberto" na boca do cliente pode ser "vencido".** Ele falou em "mais de 100 em aberto";
  o relatório que mandou com esse nome era o de **vencidos** (131 clientes, R$ 106 mil). O
  aberto de verdade eram 190 clientes e R$ 227 mil. Confira qual filtro gerou o número antes
  de persegui-lo.

* **Parcela paga que muda de tabela.** Nesta origem a quitada sai de `PARCELAS` e entra em
  `PARCELASQUITADAS` (3.761 linhas). Onde isso acontece, não existe filtro de "pago" para
  procurar — e quem procura uma coluna de status conclui, errado, que a tabela toda está em
  aberto. Vale o mesmo para `CONTA`/`CONTASQUITADAS`.

* **Relatório Rave/QuickReport que vem no .rar dá para ler sem abrir o sistema.** No HTML
  cada palavra é um DIV absoluto e **metade usa `text-align:right;left:0;width:W`** — o x
  real é o `width`, e ignorar isso some com a coluna de valor inteira. No PDF (Nevrona,
  streams sem compressão) a posição vem de `Td` acumulado: **sem zerar no `BT`** as
  coordenadas explodem (deu y=131340 numa página de 842pt). Scripts em
  `scratchpad/conect/linhas.mjs` e `pdftexto.mjs`.

## O formato do título em aberto — medido em 11/11/2026

* **O `valor_arec` não é o saldo em aberto.** O nome sugere "valor a receber", e é fácil
  mandar o saldo para lá. Não é o que o LC faz: no gabarito `lcsistemas` — uma base em **uso
  diário**, 216.124 títulos — o `valor_arec` aparece preenchido em **203 linhas (0%)**,
  enquanto `valor_rec`/`data_rec` aparecem em **96%** (as baixas). Quem guarda o devido é o
  `valor_original` com a baixa vazia. **O `GigatronReceberStep` copia o saldo para o
  `valor_arec`** (mesmo `?` do `valor_original`) — é o único que faz isso, e ficou pendente de
  conferência com o setor.

* **Coluna fora da lista do INSERT entra NULL, não zero** — e isso não é defeito, é falta de
  uniformidade. 8 steps (Cmm, Cplus, Gfil, Moderniza, Prodo, Rm, Sga, Sw) omitiam o bloco da
  baixa inteiro; 60 gravavam 0,000. Os gabaritos mostram **as duas formas em migrações
  aceitas** — `adminfarma`, `alterdata` e `cplus` com `valor_arec` 0.0000 em 100% das linhas,
  `cmmsistemas` e `jcsistemas` com ele na lista de "sempre vazias". Uniformizados para 0,000
  em 11/11/2026, com a ressalva registrada: **nenhum cliente reclamou do NULL**.

* **O que o `validar_colunas.ps1` pega e o compilador não.** O SQL do step é String: coluna
  com nome errado compila e só estoura na casa do cliente, derrubando a entidade inteira. O
  validador confere os 721 INSERTs contra o `banco_novo.sql` — é ele, não o `javac`, que
  aprova uma edição em massa de INSERT. Complemento barato: `ValoresDoTituloAbertoTest`
  executa o formato de 28 colunas contra o schema real no H2.

## O banco não é parte da marca — R3 Software, 12/11/2026

O motor white-label (`cXXXXXX`) sempre rodou em Firebird, e o `RegistroSistemas` não tinha
entrada para o `r3software`. Resultado: o tipo caiu no default `firebird`, o worker tentou
abrir um `pg_dump` como banco Firebird e a migração morreu em
`is not a valid database` (ISC 335544323). **O arquivo era PostgreSQL 8.4.22** (banco
`C3_NUCLEO`), com as mesmas tabelas `cXXXXXX` de sempre.

Três coisas que valem para o próximo caso parecido:

- **Identificador citado muda tudo, em silêncio.** Em Firebird a tabela criada sem aspas vira
  MAIÚSCULA e é encontrada sem aspas. No Postgres do R3 o DDL veio com aspas: a tabela se
  chama literalmente `"C000025"` e a coluna `"CODIGO"`. Sem aspas o Postgres rebaixa para
  minúscula e responde *relation "c000025" does not exist* — e aí a sondagem conclui que a
  base não tem nenhuma das nove tabelas, cada step sai com `ins=0` "porque o cliente não tem o
  módulo", e a migração termina **verde e vazia**. Por isso o modo é descoberto (tenta sem
  aspas, depois com), nunca configurado: o caminho das 28 marcas Firebird não muda.
- **A imagem Docker mais antiga do Postgres oficial é a 9.1.** `postgres:8.4` e `postgres:9.0`
  não existem no Hub — o `docker manifest inspect` erra. Backup de 8.4 restaura na 9.1 sem
  problema (1 erro inócuo, `language "plpgsql" already exists`); o contrário é que não vai.
  O `DetectorPostgres` agora tem piso.
- **Medir a origem antes evita discussão depois.** Das 16 linhas de `C000017` (grupo), 4 têm o
  nome vazio — a migração entregou 12 categorias e isso **está certo**. Sem a contagem feita
  antes, 12 de 16 parece perda.

## Um dump por tabela — LC DASHBOARD, 13/11/2026

O LC DASHBOARD é o painel na nuvem da própria LC (RDS da AWS). O cliente entrega um `.rar`
com **seis `.sql` separados, um por tabela** — e não um dump só, como todos os outros sistemas
`mysqldump`.

- **O `Descompactador` devolve o MAIOR arquivo aceito.** Com um dump por tabela, isso é o
  `produto.sql`; o `saldoproduto.sql` — onde mora o **estoque inteiro** — nunca seria
  restaurado. Nada falharia: a migração entregaria os 645 produtos certos, todos com saldo 0,
  e o defeito só apareceria na loja. Daí o `dumpPorTabela` no `RegistroSistemas` e o
  `importarIrmaos` no `GerenciadorMysqlDump`. É **opt-in**: os outros dez sistemas
  `mysqldump` entregam arquivo único, e restaurar vizinhos mudaria o que já funciona —
  inclusive num `.rar` que traga dois bancos, caso em que a detecção de schema veria dois
  candidatos.
- **`restaurarEm` não serve para somar.** Ele faz `DROP DATABASE` antes de importar (existe
  para o unificador, que põe cada loja num schema). Para empilhar arquivos no mesmo schema é
  preciso um import aditivo.
- **`produto.estoque` existe e é mentira.** Chega zerado nas 645 linhas; o saldo está em
  `saldoproduto`, por produto e por empresa. O step **soma** entre empresas — o script do setor
  usa `JOIN` direto, que com filial pegaria uma linha qualquer.
- **Contar linha não é contar saldo.** As 625 linhas de `saldoproduto` são 531 com saldo > 0 e
  **94 com saldo exatamente 0**. Com os 20 produtos sem linha, dá 114 produtos com estoque 0.
- **Origem sem nenhuma coluna fiscal.** Deixar `id_cst` nulo faz o `AjusteGeralStep` preencher
  15, que é CSOSN **102 — tabela B, Simples Nacional**: certo no Simples, errado no Normal.
  Quando a origem não tem CST, resolver pelo **regime do portal** (contrato §5), não deixar o
  default decidir.
- O schema do dump carrega o **código do cliente** (`db_23012`), nunca "lc_dashboard", e
  nenhum dos seis arquivos tem `USE` nem `CREATE DATABASE` — quem nomeia o schema é o worker.

## Clipp x Clip Pro: uma entrada, dois motores — 13/11/2026

O arquivo se chama `CLIPP.FDB` no Clipp legado e no Clipp Store / Clip Pro, e as 9 tabelas que
o legado lê são **subconjunto** das 15 do Pro. O operador nunca teve como saber qual é — e
errar custava caro nos dois sentidos: legado num banco Pro deixa contas a receber, a pagar e
lotes de fora **sem avisar**; Pro num banco legado quebra na primeira tabela ausente.

**O que os 23 jobs reais dos logs do worker mostraram:**

- as **13** migrações concluídas rodaram **todas** o `MigracaoClipPro`;
- a entrada `clipp` teve 4 jobs, **todos ERRO, zero concluído**;
- o detector trocou `clipp → Pro` em produção (17/09) e acertou;
- **nenhuma base de cliente era o Clipp legado** — o caminho inverso nunca disparou.

Por isso o portal passou a mostrar **uma entrada só**, "Clipp Store / Clip Pro", e quem escolhe
o motor é o banco. Os **dois motores ficam**: o legado é a saída do detector se um dia aparecer
uma base sem as tabelas do Pro, e parado não custa nada.

**A armadilha que a entrada única criou, e que foi consertada junto.** O detector devolvia
lista vazia em dois casos opostos: "é o legado" e "não consegui ler o `RDB$RELATIONS`". Com
duas opções na tela isso era simétrico; com uma só, **toda falha de leitura cairia no motor
legado** — que some com o financeiro em silêncio porque nem procura por aquelas tabelas. Agora
a sondagem reporta `catalogoLegivel` à parte, e catálogo ilegível segue com o **Pro**: no banco
errado ele falha alto na primeira tabela que não existe, que é o erro certo para se ter.

Lição geral: **"não achei" e "não consegui olhar" não são a mesma resposta.** Toda sondagem que
decide caminho precisa separar as duas, e o lado seguro do empate é o que falha, não o que
entrega menos calado.

## MDF velho demais não abre em container nenhum — SYSMARKET, 13/11/2026

O SYSMARKET chegou como `.MDF` de 2,09 GB + `.LDF`. O attach morreu com
`Msg 950 — cannot be upgraded because its non-release version (539) is not supported`.

**A versão está DENTRO do arquivo.** A *boot page* (página 9, offsets 0x64 e 0x66) trazia 539
nos dois campos — banco criado nessa versão e nunca atualizado. Ler isso custa um `seek`, e
confirma o diagnóstico sem depender da mensagem do engine.

**539 = SQL Server 2000** (compat. 80). O mapeamento número → produto não é documentado pela
Microsoft; é o que a comunidade consolidou: 539=2000 · 611/612=2005 · 655=2008 · 661=2008 R2 ·
706=2012 · 782=2014 · 852=2016 · 869=2017 · 904=2019 · 957=2022.

**Não existe caminho em container.** A imagem 2022 (e a 2025) só anexa banco de **2008 (655)**
para cima, e o **SQL Server para Linux só existe de 2017 em diante** — não há imagem de 2000,
2005 ou 2008 para servir de degrau. A cadeia 2000 → 2005/2008 → 2022 exige uma instância
Windows no meio. Para esses arquivos o worker não tem o que fazer, e o certo é dizer de cara.

**O defeito que o caso expôs.** O `isVersaoMaisNova` do `GerenciadorSqlServer` casava com o par
`"upgrade"` + `"not supported"` — que é **exatamente o texto do Msg 950 do banco velho demais**.
Resultado: "antigo demais" era lido como "mais novo que a imagem", e o worker gastava um
attach, a cópia do `.LDF` (GBs no caso geral), um segundo attach e o **download da imagem 2025
(~1 GB)** para terminar no mesmo erro. Agora o `DetectorMdf` lê a versão antes do container e
barra com um recado que diz **o que pedir ao setor**.

Lição geral, irmã da do Clipp: **o arquivo quase sempre sabe responder antes de você tentar
abri-lo.** `DetectorPostgres` lê o header do `.backup`, o ODS identifica o Firebird, e agora o
`DetectorMdf` lê a boot page. Tentar-e-falhar custa minutos e gigabytes, e devolve a mensagem
do engine em vez da instrução para o operador.

## Backup que traz o cadastro e NÃO traz o financeiro — HIPER, 16/11/2026

O COMERCIAL DIAS mandou `Backup_Hiper_2026-11-16_15-58.bak` (97,9 MB, gerado no próprio
`COMERCIAL-DIAS\HIPER` às 15:58 daquele dia) + o `.MDF`/`.LDF` + dois CSVs exportados da tela
do Hiper. Os CSVs mostravam **285 títulos a receber (R$ 21.863,65) e 27 a pagar (R$ 13.936,82)**.

**No banco, `documento_receber` e `documento_pagar` têm ZERO linhas.** Medido de dois jeitos
independentes: restaurando o `.bak` num SQL Server 2025 e anexando o `.MDF` à parte (as duas
tabelas vazias nos dois), e varrendo os bytes crus dos três arquivos atrás dos textos do
gabarito — `TRANSFRENCIA DE SISTEMA` (a descrição do REC-9) e `DES-50` **não existem em lugar
nenhum** dos arquivos. O resto do banco tem dados: 83 entidades, 778 linhas de
`recebimento_operacao_pdv`. E lá dentro aparece o número `REC-9` apontando para um
`id_documento_receber` que **não existe** na tabela de documentos.

Os 44 nomes de cliente do CSV existem, um a um, em `dbo.entidade`. Ou seja: **o cadastro veio,
o financeiro não.** O Hiper é produto de nuvem; a hipótese é que os títulos vivam lá e o banco
local seja réplica do PDV — mas isso é hipótese, não medição.

**A lição é de processo, não de SQL.** Sem guarda, a migração terminaria **verde com zero
títulos** e o cliente só descobriria depois de importar. É o mesmo risco do R3: o pior
resultado não é o erro, é o sucesso vazio. Hoje `HiperReceberStep`/`HiperPagarStep` contam a
tabela de origem antes de começar e, se ela estiver vazia, **reprovam** com um recado que diz
que falta ARQUIVO, não código.

**Saída prática quando isso se repetir:** o Hiper exporta os dois CSVs, e o importador de
planilha do portal já tem `receber` e `pagar`, ligando por **nome**. Cadastro pelo `.bak`,
contas pela planilha.

### O outro defeito que o gabarito pegou: `valor` × `saldo`

`documento_receber` e `documento_pagar` têm as **duas** colunas, e elas divergem. Os 285
títulos em aberto somam 21.863,65 de face mas só **19.850,69 a receber** — R$ 2.012,96 já
tinham sido recebidos em títulos que continuam abertos (o REC-9: face 2.224,00, recebido
750,00, a receber 1.474,00). O script do setor gravava o `valor`, o que cobraria do cliente
final 2.012,96 que ele já pagou. Vale o `saldo` (CONTRATO §5), e saldo ≤ 0 sem data de
quitação fica de fora. O `n_documento` também mudou: vai o `numero_documento_receber`
("REC-9", "NFVC-2492-1-1/1"), que é a coluna "Número" da tela, e não o
`id_documento_receber` — id interno de 9 dígitos que não aparece para ninguém.

**Versão:** o MDF do Hiper traz `dbi_version` **998 = SQL Server 2025** (`dbi_createVersion`
611: nasceu no 2005 e foi atualizado desde então). 998 entrou na tabela do `DetectorMdf`, e
quando a versão lida passa de 957 o worker vai **direto na imagem 2025**, em vez de subir a
2022 inteira para o RESTORE recusar.

### A saída: banco para o cadastro, planilha para as contas

Em vez de caçar a nuvem do fabricante, o job do HIPER passou a aceitar **o backup MAIS as duas
planilhas de contas**. O cadastro vem do `.bak`, os títulos da planilha, ligados **pelo nome** —
que é exatamente o que bate: os 44 nomes do relatório de receber existem, um a um, em
`dbo.entidade`.

Nada disso é código novo de migração: o portal reconhece o relatório pelo cabeçalho (sem tela de
mapeamento), manda as linhas normalizadas como auxiliar do job (`contas-planilha.json`, mesmo
caminho que o `.LDF` já usava), e o `MigracaoHiper` troca os próprios steps de contas pelos
`ExcelReceberStep`/`ExcelPagarStep`, **que já existiam** e já ligam pelo nome criando a
contraparte que faltar. O mecanismo é genérico; só a lista
(`SISTEMAS_CONTAS_POR_PLANILHA`) é curta, e cada sistema entra depois de conferir o relatório
dele.

**Três armadilhas do relatório do Hiper, todas medidas:**

1. **O fim do cabeçalho é invertido entre as duas listas:** receber termina em
   `… Valor; A receber; Recebido` e pagar em `… Valor; Pago; A pagar`. Ler por POSIÇÃO pegaria,
   no pagar, o valor já pago como se fosse o saldo. Por isso a leitura é por NOME de coluna.
2. **O `;` do `&amp;` parte a linha.** `C &amp; J DISTRIBUIDORA AMAZONIA LTDA` está escapado
   assim no próprio banco, e o CSV não usa aspas — a linha sai com um campo a mais e tudo depois
   do nome anda uma casa. **Contar células não detecta**: o SheetJS iguala todas as linhas à
   largura da planilha, então a quebrada chega do mesmo tamanho das sãs. Na primeira versão o
   título sumiu calado (o campo "Situação" virou a descrição, não casou com "Aberta", e o
   relatório fechou 13.561,87 em vez de 13.936,82). Quem delata é a **data fora do lugar**.
3. **A coluna do valor é o saldo**, "A receber"/"A pagar" — travado no código, fora do alcance
   de um clique errado.

Conferido contra os dois CSVs reais: **285 títulos / R$ 19.850,69** e **27 / R$ 13.936,82**,
idênticos ao que a tela do Hiper mostra.

### A tributação que o script calcula e não insere — HIPER, 17/11/2026

O setor entregou o "10 - SCRIPT ATUALIZADO". Ele monta o de-para de ICMS numa tabela de
staging (`hiper.produto.id_cst`, `id_cfop`) e **o INSERT final em `lc_sistemas.produto` não
leva nenhum dos dois**. O worker tinha copiado o mesmo buraco: o produto do Hiper chegava ao LC
sem situação tributária, e o `GrupoTributacaoStep` — que monta os grupos a partir desses campos
— colapsava a loja inteira num grupo só. É o mesmo defeito da planilha do SEBRAE (16/11/2026),
por outro caminho.

**Onde o dado mora** (base COMERCIAL DIAS, 1.150 produtos):

- `regra_tributacao_icms_personalizada` — 1.059 linhas, **uma por produto**: `id_situacao_tributaria_icms`
  (CST), `id_situacao_tributaria_simples_nacional` (CSOSN) e `aliquota_icms`.
- `regra_tributacao_icms_padrao` — 756 linhas por par de UF. É a regra que o próprio Hiper usa
  para quem não tem regra própria, e cobre os **91 produtos** que faltavam. Sem ela esses 91
  iriam com 0% de ICMS, que é o oposto do que a loja cobra.
- **O id É o código.** `situacao_tributaria_icms` tem id 0 para o código '00', depois 10, 20,
  40, 60… — id e código são o mesmo número. Não há join a fazer; o que há é o **zero à
  esquerda** que o número perde: sem transformar `0` em `'00'`, os 458 produtos tributados
  integralmente cairiam todos no default.

Distribuição: CST 60 / CSOSN 500 / 0% em 593 · CST 00 / CSOSN 102 / 19% em 458 · CST 40 /
CSOSN 102 / 0% em 8 · sem regra 91.

**O regime decide qual coluna vale** (regra permanente): SIMPLES lê o CSOSN (tabela B da
`lc_sistemas.cst`), NORMAL lê o CST (tabela A). Rodando os steps contra a base restaurada, as
1.154 linhas saem assim: SIMPLES → 593 no CSOSN 500 e 561 no 102; NORMAL → 593 no CST 60, 553
no 00 e **8 no CST 40**, que no Simples somem dentro do 102. CFOP 355 nos 593 de ST e 289 no
resto, nos dois regimes. É a diferença entre os regimes aparecendo em dado real.

### A balança que nunca ligava

`pode_balanca` saía de `id_unidade_medida = 3` chumbado no step. **Não existe unidade 3 nesta
base** — o quilo é 16 e o litro 17. Nenhum dos 36 produtos vendidos a quilo ia para a balança.
O script do setor usa 16, que acerta nesta base e erra na próxima.

A saída é a própria origem: `unidade_medida.unidade_medida_pesavel`. Lição que vale para
qualquer sistema: **quando a origem tem a coluna que responde a pergunta, ela ganha de
qualquer id chumbado** — inclusive do id que o script do setor usa, porque o script foi escrito
olhando uma base só.

## "Falha de rede no envio": o túnel, não o arquivo (17/11/2026)

A mesma migração do HIPER que rodou de manhã (job `c5203324`, 98 MB, 285 títulos a receber
e 27 a pagar, totais conferidos) passou a falhar à tarde com **"Falha de rede no envio"**,
três vezes seguidas, sem um byte do `.BAK` chegar ao worker.

**Como achar de que lado está o problema, sem adivinhar:** mande a MESMA requisição pelos
dois caminhos.

```bash
# direto no worker (nunca use a porta 3306; o worker é a 8080)
curl -o /dev/null -w "%{http_code} %{time_total}s\n" --max-time 300 -X POST \
  -H "Content-Type: application/octet-stream" --data-binary @bloco50.bin \
  http://127.0.0.1:8080/api/chunk/teste/0

# pelo túnel (a URL está em deploy/estado/url-atual.txt)
curl -o /dev/null -w "%{http_code} %{time_total}s\n" --max-time 300 -X POST \
  -H "Content-Type: application/octet-stream" --data-binary @bloco50.bin \
  "$(cat deploy/estado/url-atual.txt)/api/chunk/teste/0"
```

Local: **0,11 s**. Túnel: 164 s e morreu. Repetindo 12 vezes com 8 MB: **8 passaram em ~4,5 s
(1,8 MB/s) e 4 travaram a ~40 KB/s e não terminaram** — e a travada abandonada era SEMPRE
seguida de uma rápida. Não é banda; é a requisição que entra num arrasto.

**O que isso ensina sobre upload por túnel:**

1. **Parte grande é aposta.** Nesse estado, 50 MB não cabe nos ~100 s que a Cloudflare dá à
   origem; 8 MB cabe com folga de 20×.
2. **Sem `xhr.timeout` o navegador espera para sempre** e quem corta é a Cloudflare — e o que
   chega ao JS é um erro de rede seco, sem status. Por isso a mensagem não ajudava ninguém.
3. **Retentativa por parte é obrigatória**, não luxo: sem ela uma requisição ruim em treze
   joga fora 98 MB já enviados. Reenviar a mesma parte é seguro porque o worker grava cada
   índice no seu próprio arquivo.
4. **O arquivo pequeno mente.** O auxiliar de 47 KB subia sempre; só o grande falhava. Se a
   conclusão sair de "o pequeno passou, logo a rede está boa", ela sai errada.

### E reiniciar o túnel NÃO cura o arrasto (medido no mesmo dia)

A conclusão óbvia — "o túnel está doente, reinicia" — foi testada e **reprovou**. Túnel novo,
URL nova: **8 de 10** uploads de 8 MB passaram na primeira tentativa, o mesmo índice do túnel
velho. E `connIndex=0` (uma conexão só) é o normal de um quick tunnel, não sintoma.

O que muda é **reaproveitar a conexão TCP**, no mesmo túnel e no mesmo minuto:

| | 1ª tentativa ok | velocidade |
|---|---|---|
| conexão nova a cada parte | 8/10 | 1,8 MB/s |
| **uma conexão só** | **10/10** | **~4,9 MB/s** |

104 MB em 13 partes: **72 s** reusando a conexão, contra 514 s abrindo uma por parte. O
arrasto é de **conexão nova** que cai num caminho ruim da borda da Cloudflare.

Duas consequências práticas:

1. **Medir com `curl` solto subestima o portal.** Cada `curl` abre uma conexão; o navegador
   mantém keep-alive entre as partes. Para medir o que o operador vai sentir, passe várias
   URLs no MESMO `curl` (ele reusa a conexão) — e repare no `%{num_connects}`.
2. **A retentativa continua indispensável**, porque a primeira requisição grande sempre sai
   em conexão fria — e foi exatamente ela que matava o upload do HIPER.

## TCL ERP: o id que casa por número e erra de entidade (18/11/2026)

Dump SQLyog de MySQL 5.1, schema `tclerp`, 465 tabelas, 10.628 produtos.

**O achado que vale para qualquer sistema.** O script do setor lia
`fin_lancamento_pagar.ID_FORNECEDOR` como `pessoa.ID` — e o join **casa**, nos 4.150
lançamentos, porque é número contra número. Só que o id é de `fornecedor.ID`:

| leitura | casam | são mesmo de fornecedor |
|---|---|---|
| `fornecedor.ID` | 4.150 | **4.150** |
| `pessoa.ID` | 4.150 | **1.119** |

Os 3.031 restantes caem em pessoas que não são fornecedor, **2.594 deles no "VENDEDOR
PADRÃO"**. Como esse não existe no cadastro do LC, sairiam em silêncio: **um terço do contas
a pagar faltando, sem um erro no log**. É o mesmo defeito do LSI NS GESTOR, por outro caminho.

**Como pegar isso em qualquer origem:** quando o financeiro aponta um id, nunca basta o join
casar. Conte quantos dos que casam são de fato da entidade certa:

```sql
SELECT COUNT(*) FROM fin_lancamento_pagar l INNER JOIN pessoa p ON p.ID = l.ID_FORNECEDOR
 WHERE p.FORNECEDOR = 'S';     -- 1119 de 4150  → a leitura está errada
```

E confira se os dois ids coincidem por acaso: aqui `fornecedor.ID` **nunca** é igual ao
`ID_PESSOA` (1→3, 2→8, 3→11...), então nada disfarçaria o erro. Quando coincidem, o erro só
aparece no cliente.

### A descrição do grupo tributário mente

Os grupos se chamam "ICMS - 23%", "ICMS - 25%", "ICMS - 30%" e cobram **22,50 / 27 / 33**. A
alíquota de verdade está em `tribut_icms_uf`, por UF de destino, junto com `CSOSN_B` e
`CST_B` — a origem já separa os dois regimes, não é preciso de-para.

Duas armadilhas na leitura dessa tabela: há uma linha por **operação fiscal** e a de cupom
fiscal vem **zerada em todos os grupos** (filtrar por UF antes de descartar as zeradas deixa o
produto com 0% na UF do próprio cliente); e o script mapeava os grupos 1 a 6 enquanto a base
usa 1-5 e **7**, com um deslocamento que dava ao 6 o código do 7. Os 39 produtos do grupo 7
sairiam sem CST nenhum.

### Onde o preço e o estoque NÃO estão

`produto.VALOR_VENDA` é 0 ou nulo nos 10.628, e `produto.QUANTIDADE_ESTOQUE` é NULL nos
10.628. O preço mora em `tabela_preco_produto` e o estoque em `produto_estoque`. Coluna com o
nome certo e conteúdo vazio é pior que coluna inexistente: não dá erro, dá zero.

## HARDCLUB AUTOMAÇÃO: o convênio que nunca chegava ao .sql (14/12/2026)

Farmácia, dump MySQL `cumbica`. Estado completo em `docs/estado/hardclub.md`.

* **Tabela preenchida no H2 não é tabela no dump.** O `SqlFileWriter` só escreve
  `LcSchema.TABLE_ORDER` (16 tabelas). O HOS e o HARDCLUB preenchiam `convenio` e
  `conveniocliente`, o log dizia "ConvenioStep OK, inseridos=39" e o `.sql` saía sem as duas,
  com `receber.id_convenio` apontando para nada. Só apareceu carregando o `.sql` gerado num
  MySQL 5.5 e contando. **A prova é sobre o arquivo entregue, não sobre o log.**
* **E não dava para pôr na lista fixa:** cada tabela do dump sai com `DROP TABLE` + `CREATE`.
  Com `convenio` na lista, a migração de todos os outros sistemas apagaria os convênios que o
  cliente já tem. Saída: `TABELAS_SE_PREENCHIDAS`, exportadas só quando têm linha.
* **Gabarito de outra base.** O `TabelasParaImportação.sql` mandado junto era de uma
  mercearia (ARROZ, TUBO PVC) — 0 nomes em comum com a origem. Cruzar nomes antes de usar
  gabarito como régua.
* **Tabela por item não é tabela de título.** `pdvconv` tem uma linha por produto vendido; o
  `VLR_RECEBIDO` repete o total do documento em cada linha. Título = agrupar por documento e
  somar o `VLR_LIQUIDO` do item.
* **Baixa que parou.** Nenhuma duplicata marcada paga desde 12/2022 (1.676 "abertas" de 2023+,
  R$ 8 mi). Migrou tudo por decisão do Ruan, com aviso no log para o operador conferir.
