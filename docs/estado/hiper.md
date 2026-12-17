# HIPER — contas a receber e a pagar (base COMERCIAL DIAS) — estado

- **Objetivo:** provar e corrigir `HiperReceberStep` / `HiperPagarStep` contra a primeira base
  real com financeiro, e garantir que o worker identifique sozinho a versão do SQL Server.
- **Origem:** `Backup_Hiper_2026-11-16_15-58.bak` (97,9 MB) + `Hiper.mdf`/`Hiper_log.ldf`
  (98,0 / 13,3 MB). **Versão de formato 998 = SQL Server 2025** (`dbi_createVersion` 611:
  nasceu no 2005 e foi atualizado até hoje). Entregue com dois CSVs exportados do próprio
  Hiper, que são o **gabarito**.
- **Escopo confirmado pelo operador:** receber e pagar.
- **Etapa atual:** portão verde; **bloqueado para prova real** — o backup não tem os títulos.
- **Atualizado:** 16/11/2026

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| 998 entra na tabela do `DetectorMdf` como SQL Server 2025 | sem ele o detector devolvia 0 ("não sei") e o worker subia a imagem 2022 inteira só para o RESTORE recusar | boot page do `Hiper.mdf`: `dbi_version` 998, `dbi_createVersion` 611; `RESTORE HEADERONLY` do `.bak`: DatabaseVersion 998, SoftwareVersionMajor 17 |
| versão conhecida > 957 inverte a ordem das imagens (2025 primeiro) | antecipa a decisão que o worker já tomava depois pelo texto do erro, sem gastar um container | `DetectorMdf.precisaImagem2025` + `GerenciadorSqlServer` |
| o `.BAK` continua na ordem padrão (2022 → 2025) | a versão não é lida do `.bak`, e um arquivo só não prova offset estável no MTF | existe um `.bak` do Hiper para conferir |
| **`valor_original` = `saldo`, não `valor`** | as duas colunas existem e divergem; gravar a face cobra do cliente o que ele já pagou | CSV: 285 títulos, face 21.863,65, **a receber 19.850,69**, recebido 2.012,96. REC-9: face 2.224,00 / recebido 750,00 / a receber 1.474,00 |
| saldo ≤ 0 sem data de quitação fica de fora | já foi pago por outro caminho — CONTRATO §5 | mesmo padrão de `GcReceberStep` e `SsrestroContas` |
| **`n_documento` = `numero_documento_receber`** | é a coluna "Número" da tela do Hiper, que o operador confere | CSV traz `REC-9`, `NFVC-2492-1-1/1`, `NFE-29-1-5/10`; o `id_documento_receber` é id interno (183647308) |
| `fit(n_documento, 15)`, não 20 | `lc_sistemas.receber.n_documento` é `varchar(15)` | `banco_novo.sql` |
| tabela de origem vazia **reprova** o step | senão a migração sai verde com zero títulos e o cliente descobre depois de importar | o caso abaixo |

## Números medidos na origem

| entidade | CSV (gabarito) | no backup entregue |
|---|---|---|
| receber (títulos) | 285 | **0** |
| receber face / a receber | 21.863,65 / **19.850,69** | — |
| pagar (títulos) | 27 | **0** |
| pagar face = a pagar | **13.936,82** | — |
| entidades (`dbo.entidade`) | 44 nomes do CSV | 83 linhas — os 44 existem, um a um |
| `recebimento_operacao_pdv` | — | 778 linhas, 324 títulos distintos |

## O bloqueio: o backup não traz o financeiro

`dbo.documento_receber` e `dbo.documento_pagar` têm **zero linhas**. Medido de dois jeitos
independentes:

1. `.bak` restaurado num SQL Server 2025 e `.MDF` anexado à parte — vazias nos dois.
2. Varredura dos bytes crus dos três arquivos: `TRANSFRENCIA DE SISTEMA` (descrição do REC-9 no
   CSV) e `DES-50` (número do primeiro título a pagar) **não aparecem em lugar nenhum**.
   `REC-9` aparece 6 vezes — todas em `recebimento_operacao_pdv`, apontando para um
   `id_documento_receber` que não existe na tabela de documentos.

O cadastro veio inteiro; só o financeiro que não. O Hiper é produto de nuvem — a hipótese é que
os títulos fiquem lá e o banco local seja réplica do PDV. **É hipótese, não medição.**

**A saída, já implementada (16/11/2026):** o job do HIPER aceita o banco **mais** as duas
planilhas de contas. Cadastro pelo `.bak`, títulos pela planilha, ligados **pelo nome** — e os
44 nomes do relatório de receber conferem um a um com `dbo.entidade`.

Como funciona: o portal reconhece o relatório pelo cabeçalho (sem tela de mapeamento), envia as
linhas normalizadas como auxiliar do job (`contas-planilha.json`, mesmo caminho do `.LDF`), e o
`MigracaoHiper` troca `HiperReceberStep`/`HiperPagarStep` por `ExcelReceberStep`/`ExcelPagarStep`
— que já ligam pelo nome e **criam a contraparte que faltar**, em vez de perder dívida.

Três armadilhas dos CSVs, todas resolvidas e travadas em teste:
- **o fim do cabeçalho é invertido** entre as duas listas (`…Valor; A receber; Recebido` contra
  `…Valor; Pago; A pagar`). Ler por posição pegaria, no pagar, o valor JÁ PAGO como saldo;
- o nome `C &amp; J DISTRIBUIDORA AMAZONIA LTDA` está **escapado em HTML no próprio banco**
  (`dbo.entidade` id 17), e o `;` do `&amp;` desloca a linha inteira no CSV. **Contar células
  não detecta**: o SheetJS iguala todas as linhas à largura da planilha. Quem delata é a data
  fora do lugar;
- a coluna do valor é "A receber"/"A pagar", **nunca** "Valor" — e isso está travado no código,
  fora do alcance de um clique errado.

## Arquivos criados/alterados

- `worker-java/src/.../mssql/DetectorMdf.java` — 998 na tabela, `VERSAO_MAXIMA_IMAGEM_2022`,
  `precisaImagem2025`.
- `worker-java/src/.../mssql/GerenciadorSqlServer.java` — ordem das imagens pela versão lida.
- `worker-java/src/.../hiper/step/HiperReceberStep.java` — saldo, `n_documento`, guarda.
- `worker-java/src/.../hiper/step/HiperPagarStep.java` — saldo, guarda.
- `worker-java/src/.../hiper/step/HiperFinanceiroSmoke.java` — coluna `saldo` na origem
  sintética, casos de baixa parcial e saldo zerado, e o caso do backup sem financeiro.
- `worker-java/test/.../mssql/DetectorMdfTest.java` — 2 testes novos.
- `docs/MEMORIA_MIGRACAO.md` — a lição.

### Contas por planilha junto com o banco

- `portal/src/lib/hiperContas.ts` — **novo**: reconhece o relatório e normaliza as linhas.
- `portal/src/lib/catalogoSistemas.ts` — `SISTEMAS_CONTAS_POR_PLANILHA`, `aceitaContasPlanilha`,
  `CONTAS_HIPER_SLOTS`.
- `portal/src/lib/migracaoApi.ts` — `contasPlanilha` no `EnvioBanco`, enviado como auxiliar.
- `portal/src/app/_assistente/AssistenteMigracao.tsx` — as duas vagas de upload.
- `portal/scripts/teste-hiper-contas.mjs` — **novo**.
- `worker-java/src/.../config/MigracaoConfig.java` — `contasPlanilhaPath`.
- `worker-java/src/.../AppWorker.java` — acha o auxiliar `contas-planilha.json`.
- `worker-java/src/.../engine/MigracaoEngine.java` — lê e publica no contexto.
- `worker-java/src/.../hiper/MigracaoHiper.java` — troca os steps conforme a origem das contas.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 16/11/2026 |
| `run-tests.bat` | 821 encontrados, 806 executados, **0 falhas** | 16/11/2026 |
| `validar_colunas.ps1` | 725 INSERTs, 39 problemas (o baseline de `syspdv/gerado/`) | 16/11/2026 |
| `HiperFinanceiroSmoke` | **20 checks, 0 falhas** | 16/11/2026 |
| `npx tsc --noEmit` · `npx next build` | OK | 16/11/2026 |
| 7 scripts `.mjs` do portal | OK (inclui o novo `teste-hiper-contas`) | 16/11/2026 |
| **leitura dos 2 CSVs reais do cliente** | **receber 285 / R$ 19.850,69 · pagar 27 / R$ 13.936,82 — bate com o gabarito** | 16/11/2026 |
| migração ponta a ponta (banco + planilhas) | **não rodada** | — |
| receber/pagar lidos do BANCO do Hiper | **não provados: nenhuma base tem títulos** | — |

## Pendências e bloqueios

- **BLOQUEIO:** sem base com títulos, nada de receber/pagar do Hiper está provado contra dado
  real. O smoke prova a lógica; não prova nome de coluna no SQL Server de outro cliente.
- `id_planocontas = 28` no receber contra o padrão 29 do worker — veio do script do setor,
  segue pendente de confirmação.
- `numero_documento_receber` é `varchar(30)` na origem e `varchar(15)` no destino: números
  longos (`NFVC-2492-1-10/12` tem 17) vão ser cortados pelo `fit`. Não houve caso real para
  medir quantos.
- A parcela continua chumbada em `1/1`: **não existe coluna de parcela** em
  `documento_receber`/`documento_pagar` (27 e 22 colunas conferidas). O "5/10" do CSV vem
  dentro do próprio `numero_documento_receber`, que vai inteiro para o `n_documento`.

## Tributação do produto (17/11/2026)

O script novo do setor ("10 - SCRIPT ATUALIZADO") trouxe o de-para de ICMS. O
`HiperProdutoStep` **não migrava tributação nenhuma** — o INSERT não tinha `id_cst`,
`id_cfop` nem `trib_icmsaliqsaida`, e o `GrupoTributacaoStep` colapsava a loja num grupo só.
O próprio script calcula o de-para numa tabela de staging e **não o insere no destino**.

Onde o dado mora, medido na base (1.150 produtos):

| tabela | o que tem |
|---|---|
| `regra_tributacao_icms_personalizada` | 1.059 linhas, **uma por produto**: CST, CSOSN e alíquota |
| `regra_tributacao_icms_padrao` | 756 linhas por par de UF — é a regra dos **91 produtos** sem regra própria |
| `situacao_tributaria_icms` / `_simples_nacional` | **o id É o código** (id 0 = CST '00'), por isso não há join |

Distribuição na origem: CST 60 / CSOSN 500 / 0% em **593** · CST 00 / CSOSN 102 / 19% em
**458** · CST 40 / CSOSN 102 / 0% em **8** · sem regra própria **91**.

**Resultado real, rodando os steps contra a base restaurada** (1.154 linhas = 1.150 produtos +
4 variações de grade):

| | SIMPLES (tabela B) | NORMAL (tabela A) |
|---|---|---|
| ST | CSOSN 500 → id 22 · **593** | CST 60 → id 9 · **593** |
| tributado | CSOSN 102 → id 15 · **561** | CST 00 → id 1 · **553** |
| isento | (cai no 102) | CST 40 → id 5 · **8** |
| CFOP | 355 em 593 · 289 em 561 | igual |
| `trib_icmsaliqsaida` | 19% em **553** · 0% em **601** | igual |

Os 553 com 19% são os 458 da regra própria + os 91 da regra padrão da UF (PA/PA = 19%) + as
4 variações de grade. Os 601 com 0% são os 593 de ST + os 8 isentos. **Todo produto sai com
situação tributária** — antes nenhum saía.

### A balança, que nunca ligava

`pode_balanca` saía de um id chumbado (`id_unidade_medida = 3`). **Não existe unidade 3 nesta
base**: o quilo é o 16 e o litro o 17 — ou seja, nenhum dos 36 produtos vendidos a quilo ia
para a balança. O script do setor usa 16, que acerta aqui e erra na próxima base. Agora sai da
coluna `unidade_medida_pesavel` da própria origem: **36 produtos** com balança, conferido.

### O que NÃO foi trazido, e por quê

PIS/COFINS. O script lê `situacao_tributaria_pis`/`_cofins` para colunas de staging e também
**não as insere no destino**. Na base, `aliquota_pis` e `aliquota_cofins` são **0,00 nos 1.150
produtos**, e o CST é 49 ("Outras Operações de Saída") em 629 e nulo em 521. Migrar isso não
mudaria um grupo de tributação e gravaria um CST de saída que ninguém conferiu.

## A migração rodou — e os dois números bateram (17/11/2026, 09:47)

Job `c5203324` (`logs-migracoes/20261117_094659_hiper_c5203324_CONCLUIDO.log`), `.BAK` de
98 MB + `contas-planilha.json` de 47.417 bytes, UF=AL · Inhapi · SIMPLES:

| step | inseridos |
|---|---|
| ProdutoStep | 1.154 |
| ClienteStep | 46 |
| FornecedorStep | 25 |
| ReceberStep (planilha) | **285** |
| PagarStep (planilha) | **27** |

Somando o valor dos títulos direto no `TabelasParaImportacao.sql` gerado:
**receber R$ 19.850,69** e **pagar R$ 13.936,82** — exatamente o que o relatório do Hiper
mostra. O desenho banco-para-o-cadastro + planilha-para-as-contas está provado ponta a ponta.

(Os 46 clientes e 25 fornecedores vêm do CADASTRO do banco; os 44/10 estimados antes eram
só as contrapartes que aparecem nas duas listas de contas.)

## O upload que falhava depois disso (17/11/2026, tarde)

As três tentativas seguintes morreram com **"Falha de rede no envio"** sem um byte do `.BAK`
chegar — e o `contas-planilha.json` de 47 KB chegava sempre (está nos três `chunks-*` do
TEMP). **Não era o worker nem o arquivo: era o túnel.** Medido com `curl`, com o worker de pé:

| caminho | resultado |
|---|---|
| worker local `127.0.0.1:8080`, 50 MB | HTTP 200 em **0,11 s** |
| túnel, 8 MB, 12 tentativas | 8 ok em ~4,5 s (1,8 MB/s) · **4 travadas a ~40 KB/s** |
| túnel, 12 / 16 / 24 / 50 MB | travaram e morreram |

Cerca de **1/3 das requisições entra num arrasto de ~40 KB/s e nunca termina**, e a travada
abandonada é sempre seguida de uma rápida. Com parte de 50 MB nesse estado nada cabe nos
~100 s que a Cloudflare dá à origem; e **uma parte ruim derrubava o upload inteiro**, porque
não havia retentativa nenhuma — o operador recomeçava do zero.

Correção no portal (`lib/migracaoApi.ts`, usada também por `/classico` e `/excel`):
parte de **8 MB** (era 50/40), teto de **45 s por tentativa** (`xhr.timeout`, que não existia)
e até **6 tentativas por parte**. Reenviar a mesma parte é seguro: o worker grava cada índice
no seu próprio arquivo.

**Prova com o `.BAK` real pelo túnel real** (mesma política, por `curl`): **as 13 partes
subiram, em 514 s, com 9 retentativas** — e as 13 caíram no MESMO diretório do job
(`chunk_00000..00012`, 98 MB), ou seja, reenviar uma parte sobrescreve e não duplica.
Toda tentativa travada se recuperou na seguinte. A política funciona no túnel no estado
ruim em que ele está hoje.

Conferido no bundle servido em produção: `8388608` (8 MB) e a mensagem de retentativa
presentes, `52428800` (50 MB) ausente.

### Reiniciar o túnel NÃO resolve — quem resolve é reaproveitar a conexão

Suspeitei que o túnel estivesse doente (só uma conexão registrada, `connIndex=0`) e que
reiniciá-lo curaria. **Testei, e as duas coisas estavam erradas:**

- Túnel novo, URL nova (`deploy/Publicar-Producao.ps1`, 12:03): **8 de 10** uploads de 8 MB
  na primeira tentativa — o MESMO índice de antes (8 de 12). O arrasto continuou.
- `connIndex=0` sozinho é o normal de um quick tunnel, não sinal de doença: o túnel novo
  registrou exatamente uma conexão também.

O que muda tudo é **reaproveitar a conexão TCP**. Mesmo túnel, mesmo momento:

| | 1ª tentativa ok | velocidade |
|---|---|---|
| conexão NOVA a cada parte (`curl` solto) | 8/10 | 1,8 MB/s |
| **uma conexão só** (10 POSTs no mesmo `curl`) | **10/10** | **~4,9 MB/s** |

13 partes (104 MB) numa conexão só: **72 s**. As mesmas 13 com conexão nova a cada parte e
retentativa: 514 s. O arrasto é de **conexão nova** que cai num caminho ruim da borda —
quem reusa não pega.

O navegador mantém keep-alive entre as partes, então o caminho real é o de cima. A
retentativa continua sendo o que salva quando a conexão da vez é a ruim — e foi exatamente
a PRIMEIRA requisição grande, em conexão fria, que matava o upload antes.

## 17/12/2026 — um produto por código de barras

**Relato do Ruan, com print da tela do Hiper 2017:** o produto `4740 - MUCILON MULTICEREAIS
NESTLE SACHE 360G` tem **dois** códigos de barras (`7891000035832` e `7891000356890`) e só
um chegava ao LC.

**Regra que ele decidiu:** cada código de barras vira **um produto do LC**, com o **mesmo
estoque** em cada. Consequência aceita por ele: a soma do estoque no destino fica maior que
a da origem.

**Como ficou** (`HiperProdutoStep.barrasQueViramProduto`):

- Multiplica só por código que o `GtinValidator` aprova — comprimento (8/12/13/14) **e**
  dígito verificador. Sem esse filtro o código interno de 4 dígitos (6.971 deles na base de
  julho) e o EAN com DV errado criariam um produto repetido que o corretor do
  `AjusteGeralStep` deixaria **sem código de barras nenhum**.
- Produto sem nenhum GTIN válido continua com **uma** linha, com o melhor palpite — o
  corretor decide se ele fica no campo ou vai para `referencia`.
- O mesmo EAN repetido na origem não duplica.
- `codigo`, `nome`, preços, estoque e FKs são iguais em todas as linhas. `produto.codigo` do
  destino não tem índice único, então repetir é aceito pelo banco.

**Provado por** `HiperProdutoBarrasSmoke` (novo): monta a origem `dbo` em H2 com o caso do
MUCILON, roda o `HiperProdutoStep` de verdade contra o `banco_novo` e confere as 7 linhas que
saem dos 6 produtos. Mais o `HiperBarrasSmoke`, que ganhou 7 conferências da regra.

### Contra o backup real do cliente (`Hiper.bak` de 16/12/2026, 3,6 GB)

Restaurado em container efêmero (`mssql/server:2022-latest`, porta 14399 — nunca 1433/1434) e
o `HiperProdutoStep` rodado contra ele:

| | |
|---|---|
| pares (produto, variação) na origem | 4.878 |
| **linhas de produto no destino** | **7.355** (0 ignorado, 0 erro) |
| códigos com mais de uma linha | 1.052 |
| linhas com `codigo_barras` preenchido | 7.349 |
| o mesmo EAN em produtos diferentes | **0** |

O **4740 MUCILON** saiu exatamente como na tela do Hiper: duas linhas, `7891000035832` e
`7891000356890`, mesmo código, mesmo preço e mesmo estoque.

**Os 20 que faltam para o total "teórico" de 7.375.** Contando só comprimento + dígito
verificador dariam 6.167 GTINs; com a **4ª regra do `GtinValidator` — prefixo GS1 nos 3
primeiros dígitos** — são 6.120. Os 47 reprovados são **DUN-14 e UPC-A legítimos**
(`17891645107199` tem prefixo lido como "178" porque o 1º dígito do GTIN-14 é o indicador de
embalagem; `602883933576` é UPC-A, que em GTIN-13 seria "060…"). 27 deles eram o único código
do seu produto, que por isso ficou com uma linha só. **Isso é limitação do validador global,
não da regra nova, e vale para todos os sistemas** — mexer nele é decisão à parte.

## 17/12/2026 — migração COMPLETA contra o backup do cliente

Engine real de ponta a ponta (container próprio, `.BAK` restaurado, 13 steps, `.sql` escrito),
regime SIMPLES, UF PA. **328 s, 13 steps, 0 erro, 0 ignorado, .sql de 6 MB.**

| step | migrou | confere com a origem |
|---|---|---|
| CategoriaStep | 17 | 18 em `hierarquia_produto` − "DIVERSOS", que o step exclui de propósito |
| FabricanteStep | **0** | a única `marca_produto` é "Geral", também na lista de exclusão |
| UnidadeStep | 14 | 25 na origem; 11 já estão entre as 36 de fábrica |
| NcmStep | 415 | 415 NCMs distintos no produto — exato |
| CestStep | 691 | — |
| FornecedorStep | 4 | 4 com `flag_fornecedor = 1` — exato |
| **ProdutoStep** | **7.354** | 4.878 pares, pela regra de um produto por código de barras |
| ClienteStep | 147 | 147 com `flag_cliente = 1` — exato, e nenhum CONSUMIDOR FINAL |
| ReceberStep | 521 | 42.659 = 41.938 quitados + 200 estornados + **521 em aberto**, todos com cliente |
| PagarStep | 1 | 1 na origem — exato |
| GrupoTributacaoStep | 415 | — |

Conferido **dentro do `.sql`** (parser próprio, soma todos os lotes de 500 tuplas): 0 produto
sem código, **0 estoque negativo**, 6.119 com código de barras, `id_cst`/`id_cfop`/`id_unidade`/
`id_subcategoria` preenchidos em 100%, `id_cst = 15` e `id_cfop = 289` nos 7.354 (SIMPLES),
**0 código de barras repetido entre produtos diferentes**, 132 dos 147 clientes com telefone em
campo próprio, 521 títulos somando **R$ 54.827,37** e nenhum apontando para cliente inexistente.

### O defeito que a migração completa pegou

O produto 7363 (MOLHO DE TUCUPI 330ML PAI DEGUA) tem os sinônimos `0619205609668` e
`619205609668`: **o mesmo UPC-A com e sem o zero de enchimento**. Pelo texto eram dois códigos
e viravam dois produtos idênticos — o corretor do `AjusteGeral` normalizava os dois e a
duplicata só aparecia no `.sql` final. `barrasQueViramProduto` passou a deduplicar pela forma
de `GtinValidator.normalizar`, não pelo texto. Antes 7.355 linhas com 1 EAN repetido, depois
**7.354 com 0**.

### Alerta sobre a base deste cliente, não sobre o migrador

`saldo_estoque` tem 4.498 pares e **4.490 são negativos** (soma −R$ 2.940.274,94); só **6** são
positivos. O `saldo_estoque_diario` confirma: o saldo do MUCILON cai desde sempre, −719, −720,
−721, −722, −723 — o cliente vende sem nunca dar entrada. Pela regra do contrato o
`AjusteGeralStep` zera negativo, então o cliente recebe **estoque zerado em 7.348 dos 7.354
produtos**. Não há outra fonte de saldo na base; se ele quiser estoque de verdade, o caminho é
inventário depois da migração.

## 17/12/2026 — produto sem código: 7.342 de 7.355

Achado na mesma medição. Esta base é da **geração antiga** do Hiper: não tem `produto.codigo`,
e o worker caía em `referencia_interna_produto` — que está **vazia em 7.342 das 7.355 linhas**.
Quase todo o cadastro ia para o LC sem código, e o operador não reconheceria o próprio produto.

`HiperVariante.exprCodigoProduto` passou a ter o **`id_produto` como reserva**
(`COALESCE(NULLIF(TRIM(preferido),''), id_produto)`), que é o número que a tela do Hiper
mostra como código — o "4740" do print. Depois da correção: **0 produto sem código**, 4.877
códigos distintos. Onde o campo preferido está preenchido nada muda (no backup de jul/2026,
`produto.codigo` estava em 100% dos 12.211).

## PRÓXIMA AÇÃO EXATA

Nada pendente no HIPER. Se aparecer outro cliente Hiper, o caminho é o mesmo: `.BAK` no
primeiro campo e os dois relatórios de contas nos outros dois.

## Último ponto seguro

Commit do upload resiliente (parte de 8 MB + retentativa) — ver `git log`.
