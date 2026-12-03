# ATX XPERT — estado

- **Objetivo:** adicionar o sistema **ATX XPERT** ao worker e ao catálogo do portal.
- **Origem:** `ATXDADOS_Data.MDF` (301,8 MB) + `ATXDADOS_Log.LDF` (51,2 MB) — SQL Server,
  schema `dbo`. Em `C:\Users\ruanl\Downloads\DADOS - SQL SERVER - XPERT\...`.
- **Script do setor:** `G:\...\Arquivo\Script\ATX XPERT\1 - SCRIPT.txt` (201 linhas) —
  escrito em MySQL sobre um staging chamado `xpert` (o setor sempre escreve assim; o banco
  real é SQL Server `dbo`).
- **Cliente da base:** CONVENIENCIA POSTO SANTA CECILIA LTDA — CNPJ 49749719000119,
  PARAIBANO/MA, IBGE 2107704, **CRT = 1 (Simples)**.
- **Etapa atual:** **CONCLUÍDO** — portão verde, prova real nos dois regimes, no ar
- **Atualizado:** 2026-12-03

## O que o script do setor cobre

Só **PRODUTO** e os lookups: `localvendas` (→ `produto.local`), `grupoprodutos`
(→ categoria), `marcas` (→ fabricante), `unidade`, NCM, CEST, CST/CFOP,
`produtosporlocalvenda` (→ os 4 preços de venda), `produtoscodbar` (→ código de barras) e o
bloco de `grupotributacao`. **Não há cliente, fornecedor, receber nem pagar** no script —
mas a origem **tem** cliente e receber (ver medição).

## Defeitos do script já visíveis na leitura (conferidos na medição)

| linha | o que está lá | por que é problema |
|---|---|---|
| 43-44 | `delete from unidade where id > 36` seguido de `auto_increment = 1` | o AI tem de voltar para **37**, não 1 (CONTRATO §2) |
| 37 | cria `produtos.id_fabricante` e **nunca** insere em `fabricante` nem preenche a coluna | todo produto sairia sem fabricante. **Sem consequência nesta base**: `MARCAS` está vazia e `ID_MARCAS` é NULL em todos |
| 64 | `inner join cst c on c.codigotributario = p.csosn` **sem filtrar `c.tabela`** | resolve nas tabelas A e B ao mesmo tempo; é o defeito de regime do CONTRATO §5 |
| 68-69 | `CASE id_cst WHEN 10 THEN 355 WHEN 21 THEN 355` | id mágico do destino em vez do código do CST |
| 124-125 | `where v.id_localvendas = 2 and v.id_filial = 15470` | **id do cliente dentro do script**, e **errado nesta base**: a filial é **17878**; com 15470 o preço sai NULL em 100% dos produtos |
| 138 | `LEFT JOIN produtoscodbar b on b.id_produtos = p.id_produtos` | se um produto tiver mais de um código de barras, o produto **duplica**. **Não se materializa nesta base**: 377 códigos para 377 produtos, máx. 1 por produto |
| 152, 161 | `uf = 'MA'`, `id_estado 10` fixos | UF vem do portal, não do script |
| 136 | `concat(date(p.datacadastro),' ',time(now()))` | `TIME()` não existe no H2 — é o defeito que zerou o movimento de estoque em 27/11 |
| 170-199 | cria/dropa a tabela `TRIBUTACAO` no destino | no worker isso é o `GrupoTributacaoStep` compartilhado |

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| origem = `sqlserver`, schema `dbo` | .MDF + .LDF, igual a ESYSTEM e RM | `RegistroSistemas:276,281` |
| pacote espelha o **ESYSTEM** | mesmo perfil: SQL Server, produto + cliente + receber, sem fornecedor/pagar | `syspdv/esystem/` |
| filial é **17878** | medição: `ID_FILIAL = 15470` cobre 0 produtos; a filial não existe em nenhuma das 687 tabelas com `ID_FILIAL` | medição 1º round |
| preço = `PRODUTOSPORLOCALVENDA.VALOR1` do local **que o próprio produto aponta** (`PRODUTOS.ID_LOCALVENDAS`), nunca o literal 2 do script | o local 2 (LOJA CONVENIENCIA) tem VALOR1 > 0 em **532/534**; o local 1 (ESTOQUE) em só 8. O produto já diz em que local vive — usar o literal 2 é id mágico que quebra no próximo cliente | medição 2º round |
| os 2 produtos sem preço vão com **0,000** | não há preço deles em nenhuma fonte (nem nos itens de venda). Não se inventa preço: o operador ajusta no LC | medição 2º round |
| os 3 produtos cujo preço diverge da última venda ficam com o **cadastro** | a venda é histórico (uma de 2024), o cadastro é o preço vigente | medição 2º round |
| `VALOR1` arredondado para 3 casas | a coluna é `real` (float) e tem artefato: 49,900002 · 39,900002 · 0,30000001. O destino é `double(12,3)` | medição 2º round |
| `estoque` = `PRODUTOS.QTDETOTAL` | bate exato com a soma de `ESTOQUE.QTDEATUAL` em **534/534** | medição 2º round |
| **`TIPO_CONTRIBUINTE` é o `indIEDest` da NF-e** (1=contribuinte, 2=isento, 9=não contribuinte) → `ie_indicador` | 9 em 52 e 1 em 2 — e os dois "1" são exatamente os dois documentos de 14 dígitos (CNPJ). `CONSUMIDOR_FINAL` é 1 em todas e não separa nada | medição 2º round |
| migrar **as 54 entidades**, inclusive funcionário/despesa/transferência | `CLIENTE_FORNECEDOR = 0` em todas: não há flag que separe. Filtrar por texto do nome arriscaria perder cliente com título em aberto; um cadastro a mais custa um clique | decisão |
| não há "CONSUMIDOR FINAL" para excluir | busca por CONSUM/BALC/VISTA/PADRAO/FINAL/DIVERS no nome: 0 linhas | medição 2º round |
| cidade por **IBGE** via `ENTIDADES.ID_CIDADES` → `CIDADES` | `CIDADES` traz nome, UF e código IBGE (ex.: 1 PARAIBANO MA 2107704); as 54 entidades apontam para cidade existente | medição 2º round |
| `DTAVCTO` = vencimento, `DTACONTA` = emissão; em aberto = `VALOR > VLRPAGO`, saldo = a diferença | não há marcador de cancelado/estornado (`SIT_CONTA` e `VINCULADO` são constantes) | medição 2º round |

## Números medidos na origem (1º round)

- **809 tabelas**, 145 com linhas.
- `PRODUTOS`: **534** linhas. `CEST` vazio em todos; `NCM` de 8 dígitos em **532**.
- `PRODUTOSCODBAR`: 377 códigos para 377 produtos (máx. 1 por produto; 157 produtos sem código).
- `MARCAS`: **vazia**; `PRODUTOS.ID_MARCAS` NULL em todos.
- `ESTOQUE`: 1.068 linhas (534 × 2 locais). Local 2 = LOJA CONVENIENCIA, soma **27.277,07**,
  19 saldos negativos. `PRODUTOS.QTDETOTAL` bate com a soma de `ESTOQUE` em **534/534**.
- `ENTIDADES`: **54** linhas, `CLIENTE_FORNECEDOR = 0` em todas.
- `CONTASRECEBER`: **4.370** títulos, **275 em aberto**, saldo **16.985,00**.
- **Não há fornecedor nem contas a pagar** (as tabelas existem com 0 linhas).
- `FILIAIS`: 1 linha (o cliente acima).

### 2º round

- `PRODUTOSPORLOCALVENDA`: 1.068 linhas (534 por local). **Local 2**: `VALOR1 > 0` em **532**
  (mín 0,20 · máx 200,00 · média 13,87), `VALOR2 > 0` em 2, `VALOR3`/`VALOR4` zerados.
  **Local 1**: `VALOR1 > 0` em 8. `PRODUTOS.ID_LOCALVENDAS` = **2** nos 534.
- Conferência do preço contra as vendas: dos 372 produtos com venda, o **último preço vendido
  bate com o `VALOR1` do local 2 em 369**. `ITENSMOVPRODUTOS` (108.238) e `ITENSCOMPROVANTE`
  (103.769) concordam entre si nos 372. Vendas de 19/11/2024 a 02/12/2026.
- `VARIACAOVENDA` é **log de alteração de preço** (164 linhas, 110 produtos, 3 usuários,
  até 11 por produto) — não é fonte de preço.
- `ENTIDADES`: 199 colunas. `CNPJCPF` preenchido em 23 (21 com 11 dígitos, 2 com 14);
  `FONE` 4 · `CELULAR` 9 · `FAX` 2 · `EMAIL` 2; endereço 22 · bairro 21 · CEP 34;
  `ATIVO = 0` em 4. Mistura cliente com conta interna (funcionário, despesa,
  transferência, "PRODUTOS VENCIDOS", "BEBIDAS PARA DOSES").
- `CONTASRECEBER`: 34 colunas; `ID_ENTIDADE` NOT NULL e **nenhum** título órfão.
  `DOCUMENTO` preenchido em 4.369, `NRODOC` ≠ 0 em todos, sem coluna de parcela.
  Os **275 em aberto** vencem de 03/01/2025 a 01/12/2026 — **todos já vencidos**.
- `ESTOQUE` tem 5 colunas e **nenhuma de custo**.
- `PRODUTOS` **não tem** descrição de PDV (`APELIDO` vazio), nem coluna de referência,
  nem data de validade.
- `MUNICIPIOIBGE`: 5.566 linhas (`CODIGOMUN` é o IBGE, `NOMEUF` guarda a sigla).
  `CIDADES`: 9 linhas, com IBGE.

### 3º round — a regra fiscal

- `PRODUTOS` tem **159 colunas**. **Não há coluna de CST de ICMS** nem em `PRODUTOS` nem em
  `GRUPOFISCAL`: só `CSOSN` e `TIPOTRIBUTACAO`, preenchidos nos 534.
- Cruzamento: **378** em TIPOTRIBUTACAO 90 / CSOSN 102 · **154** em 60 / 500 · 1 em 0 / 101 ·
  1 em 0 / 500.
- **A alíquota de ICMS não existe com valor em lugar nenhum**: `PRODUTOS.ALIQUOTAICMS` > 0 em
  só 2 produtos, a tabela `ICMS` está vazia, `GRUPOFISCAL` tem 0,0 nos 14 grupos, e os 108.238
  itens de venda e os 51.774 comprovantes têm ICMS zerado. Coerente com **CRT 1 (Simples)**.
- `GRUPOFISCAL` (14 linhas) **não tem chave** para `PRODUTOS`; só casa por nome com
  `GRUPOPRODUTOS`, e em 11 de 26 grupos. Não é usado.
- `CODIGOPRODUTO`: vazio em **533**; o único preenchido é `7896219519012` (um EAN-13).
- `UNIDADE`: `UN` 520 · `UND` 10 · `KG` 2 · `"UN "` 2 (com espaço).
- `CST_PIS`/`CST_COFINS`: 99 em 532, **0 em 2**. `PERCSTPISCOFINS` = 0 nos 534.
- `ORIGEMPRODUTO` = 0 nos 534; `DESCONTOMAXIMO` = 0; `ATIVO` 1 em 353 e 0 em 181;
  `FRACIONAVEL` 1 em 3; `BALANCA` 0 em 514 e NULL em 20; `CODIGOANP` vazio nos 534.
- `GRUPOPRODUTOS`: 26 linhas, 21 usadas, nenhum produto sem grupo.
- Dos 275 títulos em aberto: **R$ 11.267,00 (66%)** estão em 12 entidades de controle interno
  (TRANSFERENCIA 7.987 · BEBIDAS PARA DOSES 1.530 · PRODUTOS VENCIDOS 821 · funcionários);
  o maior devedor real é PAULO AUGUSTO, com 100 títulos e R$ 5.093,00.
- `CONTASRECEBER.HISTORICO`: as 4.370 linhas começam com "Venda para "; 4.259 citam NFC-e.
  Não há coluna de espécie/origem do título.

### 4º round — código de barras

- `PRODUTOS.CODIGOBARRAPRODUTO` é **NULL nos 534**.
- `PRODUTOSCODBAR`: 377 linhas, 377 produtos distintos, 377 códigos distintos — 325 de 13
  dígitos, 43 de 8, 9 de 12; 315 começam com `789`. **Nenhum repetido** entre produtos.
- Resultado: **377 produtos com código de barras, 157 sem**.

## Arquivos criados/alterados

| arquivo | o que é |
|---|---|
| `syspdv/atxxpert/MigracaoAtxXpert.java` | adapter |
| `syspdv/atxxpert/step/AtxXpertUnidadeStep.java` | unidade (texto dentro do produto) |
| `syspdv/atxxpert/step/AtxXpertCategoriaStep.java` | GRUPOPRODUTOS → categoria |
| `syspdv/atxxpert/step/AtxXpertFabricanteStep.java` | MARCAS → fabricante (vazia nesta base) |
| `syspdv/atxxpert/step/AtxXpertNcmStep.java` | NCM do produto |
| `syspdv/atxxpert/step/AtxXpertCstCfopStep.java` | carrega mapaCstA/mapaCstB |
| `syspdv/atxxpert/step/AtxXpertCidadeResolver.java` | ID_CIDADES → IBGE → cidade/estado |
| `syspdv/atxxpert/step/AtxXpertProdutoStep.java` | o núcleo (preço, barras, regra fiscal) |
| `syspdv/atxxpert/step/AtxXpertClienteStep.java` | ENTIDADES → cliente |
| `syspdv/atxxpert/step/AtxXpertReceberStep.java` | CONTASRECEBER em aberto |
| `test/.../atxxpert/step/AtxXpertTributacaoTest.java` | 13 testes da regra fiscal e dos saneamentos |
| `syspdv/config/RegistroSistemas.java` | `atxxpert` → sqlserver/dbo |
| `syspdv/adaptador/FabricaMigracao.java` | wire-up do adapter |
| `portal/src/lib/catalogoSistemas.ts` | cartão, SISTEMAS_SQLSERVER e grupos indisponíveis |
| `docs/CATALOGO_STEPS.md` | linha do sistema |

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 03/12/2026 |
| `run-tests.bat` | **1027 testes, 0 falhas** | 03/12/2026 |
| `validar_colunas.ps1` | 39 problemas, **todos pré-existentes** (Microtech/Paiva); nenhum arquivo do ATX XPERT | 03/12/2026 |
| `npx tsc --noEmit` | exit 0 | 03/12/2026 |
| `npx next build` | exit 0 | 03/12/2026 |
| `teste-planilha.mjs` · `teste-sistemas-registrados.mjs` · `teste-velo-grade.mjs` | OK (118 sistemas na tela, 56 com origem registrada) | 03/12/2026 |
| **prova real contra a base — SIMPLES** | **534 produtos, 0 erros, 0 sem CST** | 03/12/2026 |
| **prova real contra a base — NORMAL** | **534 produtos, 0 erros, 0 sem CST** | 03/12/2026 |

### Os números da prova real (SQL Server → H2 modo MySQL, os dois regimes)

| | SIMPLES | NORMAL |
|---|---|---|
| produto | 534 (0 erros) | 534 (0 erros) |
| sem CST | **0** | **0** |
| sem preço | 2 | 2 |
| sem código de barras | 157 | 157 |
| sem NCM / unidade / categoria | 0 / 0 / 0 | 0 / 0 / 0 |
| inativos | 181 | 181 |
| CST (tabela) | 102 → 378 · **500 → 155 com CFOP 355** · 101 → 1 (**B**) | 00 → 379 · **60 → 155 com CFOP 355** (**A**) |
| cliente | 54 (+2 fixas = 56) | 54 |
| receber | **275 títulos · R$ 16.985,00 · 18 clientes** | idem |
| fornecedor / pagar | 2 fixas / **0** | idem |
| unidade | ids 1 (UN, 522), 37 (UND, 10), 9 (KG, 2) | idem |
| soma do estoque | 27.308,0696 | idem |
| grupotributacao | 16 criados | 16 |

Três diferenças contra a origem **conferidas e explicadas** (não são defeito):

- **Estoque 27.308,0696 no destino contra 27.277,0696 na origem (+31,00).** É o
  `AjusteGeralStep:730`, compartilhado por todos os sistemas, que zera estoque negativo. Os
  **19 saldos negativos** da origem somam exatamente **−31,00**. Bate à casa decimal.
- **cliente 56 e fornecedor 2** são as **linhas fixas do LC** (CONTRATO §2): o step insere 54
  acima da fixa id 2.
- **`UND` entrou como unidade 37** e `UN`/`KG` reaproveitaram as fixas 1 e 9 — o trim segurou
  o `"UN "` com espaço, que sem ele viraria uma 38ª unidade duplicando a nº 1.

O `AtxXpertCidadeResolver` achou a coluna de IBGE sozinho (`CODIGOCIDADE`), casou as 9 cidades
da origem contra as 5.567 do LC e nenhum cliente caiu no padrão do portal.

## Decisões fiscais (o coração do pacote)

A chave é o **CSOSN**, com `TIPOTRIBUTACAO = 60` como reforço da ST, ramificando pelo regime
do portal (CONTRATO §5) — ver `AtxXpertProdutoStep.resolverCstCfop` e os 13 testes:

| origem | SIMPLES (tabela B) | NORMAL (tabela A) | CFOP |
|---|---|---|---|
| CSOSN 500 **ou** TIPOTRIBUTACAO 60 | `500` | `60` | **355** |
| CSOSN 101 | `101` | `00` | 289 |
| CSOSN 400 | `400` | `40` | 289 |
| resto (inclusive 102) | `102` | `00` | 289 |

`trib_icmsaliqsaida` recebe o `ALIQUOTAICMS` real da origem (0 em 532 produtos) — **não se
inventa 18%**: a loja é CRT 1 e o banco inteiro tem ICMS zerado.

## Pendências e bloqueios

- **`GrupoTributacaoStep` emite 3 `DROP TEMPORARY TABLE` que o H2 rejeita** — a sintaxe é
  MySQL. O step termina como "OK" e o `DefeitoSql` grava o aviso no log. É **pendência
  pré-existente, de TODOS os sistemas** (já registrada no AGILIZE), não uma regressão do ATX:
  conserto é `DROP TABLE IF EXISTS`, numa mudança que precisa ser provada contra vários
  sistemas e por isso não entrou neste commit.
- **Nenhum cliente ATX com `MARCAS` preenchida foi testado.** O `AtxXpertFabricanteStep`
  existe, compila e roda, mas nesta base a tabela está vazia — o caminho de insert nunca foi
  exercido contra dado real. Registrado como limitação.
- **O a receber não foi conferido contra relatório do cliente.** Os R$ 16.985,00 saem da
  própria base; ninguém do lado do cliente validou o número.

## PRÓXIMA AÇÃO EXATA

Nada pendente neste sistema. Se voltar um segundo cliente ATX, conferir: `MARCAS` preenchida
(exercita o FabricanteStep pela primeira vez), mais de uma filial (o `ID_FILIAL` não entra em
nenhum filtro) e `CEST` preenchido (nesta base está vazio nos 534, e não há step de CEST).

## Último ponto seguro

ATX XPERT commitado e publicado em 03/12/2026 (worker por push, portal por
`deploy/Publicar-Producao.ps1 -Forcar`).
