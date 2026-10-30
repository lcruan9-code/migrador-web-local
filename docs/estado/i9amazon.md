# I9 AMAZON / I9 EMPRESA — estado

- **Objetivo:** levar o I9 do script manual para um pacote de migração no worker.
- **Origem:** **dump do MariaDB, gerado pelo HeidiSQL**, do schema `i9erp` (confirmado pelo
  operador em 29/10/2026). No worker é o tipo **`mysqldump`**, o mesmo de STI3, SYSON, HERA
  e PONTTI.
- **Escopo do script do setor:** produto (com farmácia/SNGPC), categoria, subcategoria,
  unidade, NCM, CEST, fabricante, fornecedor, cliente, receber e pagar — cobertura
  completa.
- **Etapa atual:** **entregue** — steps escritos, portão rodado e migração provada contra
  a base real do cliente açougue.
- **Atualizado:** 2026-10-29

## Situação de partida

No catálogo do portal como `i9amazon`, rótulo "I9 Amazon / I9 Empresa", **status
`mapeado`** (o script cobre os 6 grupos) e **49 migrações** feitas à mão — é um dos
sistemas mais rodados do setor. Não há pacote nenhum no worker.

Veio junto um `0 - PROJETO.fcs`, que é projeto do **Full Convert**. O arquivo é cifrado e
não dá para ler a conexão de origem dele. Ele indica que **em algum cliente a base nativa
não é MySQL** e o setor converte antes — o que chega ao worker, de qualquer forma, é o dump
de `i9erp`. **A confirmar com o operador** (ver Perguntas).

## De-para das tabelas (extraído do script)

| destino | origem |
|---|---|
| produto | `cad_produto` (+ `cad_produto_medicamento`, `cad_produto_gtin`, `cad_produto_fornecedor`) |
| categoria | `cad_categoria`, alcançada pelo caminho `cad_produto` → `cad_subcategoria` → `cad_categoria` |
| subcategoria | `cad_subcategoria`, **todas na categoria 1** |
| unidade | `cad_produto.unidade` (texto no próprio produto) |
| ncm / cest | `cad_produto.ncm` e `cad_produto.cest` |
| fabricante | `cad_cliente` com `isfabricante = 1`; `cad_produto.fabricante` é FK para `cad_cliente.id` |
| fornecedor | `cad_cliente` com `isfornecedor = 1`; o vínculo com o produto é a tabela `cad_produto_fornecedor` |
| cliente | `cad_cliente` com `iscliente = 1` |
| receber | `fin_receber` |
| pagar | `fin_pagar` |
| tributação | `cad_trib_icms`, `cad_trib_pis`, `cad_trib_cofins` |

**Um cadastro só para três papéis:** `cad_cliente` é cliente, fornecedor e fabricante ao
mesmo tempo, separados pelas flags `iscliente` / `isfornecedor` / `isfabricante`. A mesma
pessoa pode ser mais de um — e aí entra nas duas (ou três) tabelas do LC, que é como o LC
trabalha.

## Regras de negócio que o script carrega

### 1. Farmácia (SNGPC) — este sistema atende drogaria

`cad_produto_medicamento` alimenta os campos de medicamento do LC. Três de-paras:

| campo | origem → destino |
|---|---|
| `sngpcclasse` → `med_classeterapeutica` | `1-Antimicrobiano` → `ANTIMICROBIANO`; `2-Psicotropicos` → `CONTROLE ESPECIAL`; o resto passa como está |
| `sngpclista` → `portaria_med` | `A-1` → `R. AMARELA: A1`; `A-2` → `R. AMARELA: A2`; `B-1`/`B-2` → `R. AZUL: B1`/`B2`; `C-1`..`C-5` → `R. BRANCA: C1`..`C5`; o resto passa |
| `sngpcum` → `med_unidademedida` | `2-frasco` → `FRASCOS`; **qualquer outra coisa** → `CAIXAS` |

E `sngpcprolongado` → `med_usoprolongado`: `Nao` → `NAO`, `Sim` → `SIM`.

### 2. A cascata de código de barras (a parte mais trabalhosa do script)

`cad_produto_gtin` tem **vários códigos por produto**. O script distribui em cascata e, no
fim, **gera uma planilha dos códigos que sobraram** para mandar junto com a migração:

1. o 1º GTIN vai para `cod_barras` → `produto.codigo_barras`
2. o próximo vai para `cod_referencia` (se estiver vazia) → `produto.codigo`
3. o próximo vai para `cod_fabricante` (se estiver vazio) → `produto.referencia`
4. os seguintes vão **concatenados** no `cod_fabricante`, separados por espaço
5. se o `cod_fabricante` passar de 15 caracteres, ele é zerado e a cascata recomeça
6. o que ainda sobrar sai numa consulta final, salva em Excel e entregue com a migração

> **Isto não cabe no destino como está.** O script faz
> `alter table lc_sistemas.produto modify column referencia varchar(150)`, e o worker não
> pode alterar o schema — o destino é H2 montado do `banco_novo.sql`, onde `referencia` é
> `varchar(50)`.

**Decisão do operador (29/10/2026): o que sobrar vira produto novo, como grade.** É o padrão
da casa — cada código de barras adicional vira um produto no LC, igual ao VELO e ao NEOPDV.
Some a concatenação, some a planilha de sobras, e nenhum código se perde.

Como isso sai:

| | produto principal | produtos extras (um por código que sobrar) |
|---|---|---|
| `codigo_barras` | 1º GTIN | o GTIN daquele produto |
| `codigo` / `referencia` | `cod_referencia` / `cod_fabricante` | **vazios** — o código do LC não se repete |
| `estoque` | `est_qtd` | **0** |
| resto (nome, preços, fiscal, categoria) | da origem | igual ao principal |

> **O estoque só no primeiro** não é detalhe: no SYSPDV, repetir o saldo nas linhas extras
> pôs 619.578 unidades fantasma no LC. Ver `reference_syspdv_dois_bancos` e
> `reference_velo_grade` na memória.

### 3. CST e CFOP

O CST vem de `cad_trib_icms.icms_cst_nfce`, via `cad_produto.id_trib_icms`. O de-para do
script é **só da tabela B (Simples)**:

| origem | vira |
|---|---|
| 0, 10, 20 | 102 |
| 40, 50, 51 | 300 |
| 60 | 500 |
| 90 | 900 |
| não existe na tabela `cst` | 102 |
| o resto | ele mesmo |

CFOP: **355** quando o código é 60 ou 500, **289** no resto — que é a regra da casa.

> O script **não trata o regime NORMAL**. Pelo contrato (seção 5), a tributação ramifica
> pelo regime do portal: `SIMPLES` → tabela B, `NORMAL` → tabela A. O de-para acima vale
> para o Simples; falta o equivalente para o Normal (ver Perguntas).

### 4. Cadastros excluídos

- Categoria: fora `Geral`, `Diversos`, `padrao`.
- Subcategoria: fora `1`, `9999`, `0`.
- Cliente: fora `DIVERSOS`, `1`, `CONSUMIDOR FINAL` — é o balcão, e bate com o contrato.

### 5. Financeiro

| | receber | pagar |
|---|---|---|
| tabela | `fin_receber` | `fin_pagar` |
| filtro | `situacao in ('ABERTO','VENCIDO')` **e** `dt_quitacao is null` | `situacao in ('ABERTO','VENCIDO')` |
| valor | `v_principal - v_pago` | `v_principal` |
| contraparte | `cliente_id` → cliente | `fornecedor_id` → fornecedor |
| documento | `numero`, vazio quando contém `/` | `origem` |
| tipo / status | `FD` / `CA` | `FP` / `CA` |

> **Os dois lados não usam o mesmo critério, e está certo** (confirmado pelo operador em
> 29/10/2026): no I9 a conta a pagar **ou está paga por inteiro, ou está em aberto** — não
> há pagamento parcial. Por isso o pagar leva o `v_principal` cheio e a `situacao` basta
> como critério. O receber, esse sim, admite parcial e desconta o `v_pago`.

### 6. Endereço e telefone

- Cidade por IBGE: `cad_cliente.cod_cidade` → `lc_sistemas.cidades.codigocidade`. O padrão
  do script é **BRAGANÇA/PA** (cidade 206, estado 14) — isso é do cliente daquela migração,
  não do sistema: no worker vem do portal.
- Telefone: o script preenche **os campos próprios e a obs**, com
  `formatar_telefone(x, 91)` — o 91 é o DDD de Belém, do cliente daquela migração.
  **Decisão: o DDD vem do estado do cliente**, que o portal já informa, via
  `I9Util.dddDaUf` + `StepBase.formatarTelefone`. É o DDD da capital, porque um estado tem
  mais de um (o Pará tem 91 e 93) e a origem não diz a região. Número que já vem com DDD
  não é tocado.

## O cliente açougue: código de balança

O próximo cliente em prospecção é **açougue**, e aí o `produto.codigo` do LC deixa de ser
cadastro e vira o que a balança lê. Três exigências, e **parte já está no script**:

1. o código precisa ter **4 ou 6 dígitos**;
2. `pode_balanca = 'S'`;
3. `pode_fracionado = 'S'`.

### A escolha é do operador, na tela

O tamanho que a balança espera **muda de cliente para cliente**, e errar faz a balança
simplesmente não achar o produto. Por isso virou opção no portal, e não regra fixa — o
assistente mostra quatro escolhas na Revisão, e só para quem vende por peso
(`SISTEMAS_CODIGO_BALANCA`):

| modo | o que faz | exemplo |
|---|---|---|
| `NENHUM` (padrão) | não mexe | `17` → `17` |
| `PROXIMO` | até 4 vira 4; 5 ou 6 vira 6 | `17` → `0017`; `12345` → `012345` |
| `SEIS` | completa para 6 | `17` → `000017` |
| `QUATRO` | completa para 4 | `17` → `0017` |

Duas travas vieram da experiência do SYSPDV (13/10/2026, ver
`reference_syspdv_dois_bancos`):

- **Só zero à esquerda.** Lá o operador descreveu uma regra com zero à direita também, foi
  implementada ao pé da letra, e o cliente desistiu no mesmo dia.
- **Código que já passou do tamanho fica intacto.** Completar um de 7 dígitos daria 8 ou 9,
  que a balança também não lê; e cortar mudaria o produto. Código com letra também não é
  tocado — balança lê número.

### A quem se aplica

**Só aos produtos que a origem marca como balança** (`adi_pode_balanca = 1`), decisão do
operador em 29/10/2026. Esses recebem as duas flags em `'S'` e o código completado; o resto
do açougue — carvão, tempero, enlatado — mantém o que a origem diz. O script já traz as
flags de `adi_pode_balanca` e `adi_pode_fracionado`, então essa parte é só respeitar a
origem e forçar `'S'` no subconjunto certo.

### Uma interação que some sozinha

O script preenchia `cod_referencia` com um GTIN quando ela vinha vazia — e o
`cod_referencia` é justamente o que vira `produto.codigo`. Num açougue isso daria **um
código de barras de 13 dígitos como código de balança**, que a balança nunca leria. Como os
GTINs que sobram agora viram produtos próprios (decisão 2), esse caminho deixa de existir:
o `codigo` fica só com o código do próprio I9.

> **A medir quando a base chegar:** quantos itens de balança têm `cod_referencia` vazio. Um
> item de balança sem código é um item que a balança não acha, e nenhuma regra de
> completar resolve isso.

## Decisões do operador (29/10/2026)

As seis perguntas foram respondidas. Nada mais está em aberto no mapeamento.

| # | pergunta | resposta |
|---|---|---|
| 1 | o que o cliente entrega | **dump do MariaDB gerado pelo HeidiSQL** → origem `mysqldump` |
| 2 | os GTINs que sobram | **viram produtos novos, como grade** — o padrão da casa |
| 3 | o pagar não desconta o pago | **é assim mesmo**: no I9 a conta ou está paga por inteiro, ou em aberto |
| 4 | DDD do telefone | usa o **DDD do estado** do cliente, que o portal já informa |
| 5 | custo aparentemente invertido | **segue como está no script**; confirmar com a base na mão |
| 6 | de-para do regime NORMAL | **confirmado** — a origem já guarda CST da tabela A |

### O que a resposta 1 traz de risco

Dump do HeidiSQL tem jeito próprio, e já derrubou restore nesta casa. Conferir, quando o
arquivo chegar:

- **Se o dump declara o banco.** HeidiSQL pode exportar sem `CREATE DATABASE` / `USE` — foi
  a pegadinha do STI3. O worker sabe o schema pelo `RegistroSistemas`, mas vale confirmar.
- **Se vem com rotina, view ou trigger.** Esses blocos usam `DELIMITER`, que não é comando
  de servidor e sim do cliente — e quebram o restore. O ideal é pedir ao operador a
  exportação **só de tabelas e dados**.
- **Caixa dos nomes de tabela.** Maiúscula em nome de tabela aborta o restore no meio e
  deixa tabela vazia em silêncio (ver `reference_mysqldump_caixa_windows`). As tabelas do
  `i9erp` são minúsculas, então o risco é baixo — mas a conferência é barata.
- **Marcadores de MariaDB** (`/*M!...*/`) que o MySQL ignora, mas que mudam o conteúdo de
  CREATE TABLE se o Gerenciador restaurar num MySQL em vez de um MariaDB.

## Medição da base real (30/10/2026)

Dump `dados.sql`, 350 MB, HeidiSQL 12.6 sobre **MySQL 5.5.38** (não MariaDB). Restaurado
limpo: os 4 riscos do HeidiSQL deram todos negativos (declara `CREATE DATABASE i9erp` +
`USE`, nenhuma rotina/view/trigger, nenhum marcador MariaDB, tabelas minúsculas). 181
tabelas, todas InnoDB, **254 chaves estrangeiras declaradas**.

### Esta base é a do açougue — e está quase vazia

| tabela | linhas | | tabela | linhas |
|---|---|---|---|---|
| `cad_produto` | **15.321** | | `cad_cliente` | **12** |
| `cad_produto_gtin` | 14.236 | | `cad_produto_fornecedor` | **0** |
| `venda` | 117.936 | | `fin_receber` | **0** |
| `est_movimento` | 214.224 | | `fin_pagar` | **0** |
| `cad_trib_icms` | 61 | | `cad_produto_medicamento` | **0** |
| `cad_categoria` | **1** | | `cad_subcategoria` | **1** |

A loja **opera** — 117.936 vendas — mas os cadastros de apoio estão vazios. Também estão
zerados: `cod_referencia` (0 de 15.321), `cod_barras` (0 — o EAN mora no
`cad_produto_gtin`), `est_local`, `pre_vCusto_medio`, `pre_vCusto_Inicial`,
`pre_vPreco_venda3`, `pre_vPreco_prazo`, e os telefones dos 12 clientes.

**`est_qtd` não tem nenhum positivo**: 14.898 zerados e 423 negativos (soma dos positivos =
0). Como o `AjusteGeralStep` zera negativo, o estoque migrado seria **tudo zero**.

**Consequência:** esta base prova produto, tributação e GTIN. **Não prova** cliente,
fornecedor, estoque, receber, pagar nem farmácia — não há dado neles.

### O PLU do açougue é o `cod`, não o `cod_referencia`

O script mapeia `produto.codigo ← cod_referencia`, que está **vazio nos 15.321**. O código
de verdade é **`cad_produto.cod`** (`varchar(60) NOT NULL`).

Dos 77 itens com `adi_pode_balanca = 1` — e são açougue mesmo: ALCATRA KG, CHÃ KG, CONTRA
FILÉ KG, CABEÇA DE LOMBO KG, CHARQUE KG, CHEIRO VERDE KG —, o `cod` tem **4 dígitos em 70 e
6 em 7**, todos numéricos, e **já vêm com o zero à esquerda** (`0001`, `0002`, `0029`).

Ou seja: **o cadastro do açougue já está no formato que a balança quer.** A opção de
completar não muda nada nesta base — serve de rede para os 3 produtos do resto do cadastro
com 3 ou 5 dígitos, e para o próximo cliente.

`cod` em geral: 6 dígitos em 15.073, 4 em 71, 13 em 168 (parecem EAN no campo errado) e 26
em 2.

### Tributação: a origem já fala o idioma do regime

`cad_trib_icms` é um catálogo das duas tabelas ao mesmo tempo — tem "SIMPLES NACIONAL
TRIBUTADO FAIXA ATE 180 MIL" (CSOSN 102) e "SAIDAS TRIBUTADAS NO REGIME NORMAL 17%" (CST
00) lado a lado. O produto aponta para a linha que o contador escolheu.

Nesta base: **15.305 produtos no id 80 (CSOSN 102)**, 14 no id 28 (**CSOSN 500**, ST) e 2 no
id 79. O `cfop_saida_interno` da própria origem concorda: 5102 em 15.304 e **5405 em 13**.

> **Isto achou um defeito no código que eu já tinha commitado.** A primeira versão
> convertia sempre, e os 14 produtos de CSOSN 500 cairiam em 102 — perdendo a substituição
> tributária e o CFOP 355 junto. Corrigido: código que já é da tabela do regime passa
> intacto, e só o da outra tabela é convertido. Tem teste.

PIS e COFINS: todos os 15.321 no id 3, que é CST **08** (sem incidência).

### Dois achados que mudam o script do setor

1. **NCM com 7 dígitos em 12 produtos** (`1041011`, `2099000`). É o zero da frente perdido:
   com ele voltam a ser `01041011` (ovino) e `02099000` (toucinho) — NCM reais, e de
   açougue. O step completa; o script deixava passar e o produto ficava sem NCM.
2. **`situacao` do financeiro tem DEFAULT `'VINCENDO'`**, e o filtro do script é
   `in ('ABERTO','VENCIDO')`. Um título a vencer — que é dívida em aberto — **não entraria
   na migração**. Não deu para confirmar aqui (0 linhas), mas o schema é evidência forte.
   Ver Pendências.

### Outros números

- GTIN: 14.208 produtos têm, 1.113 não têm; 1 GTIN por produto em 14.181, 2 em 26, 3 em 1
  (máximo 3). 13.934 com 13 dígitos. **8 com caractere inválido** (`ETTI`, `0001,1`,
  `...697A`). Nenhum repetido entre produtos (há UNIQUE na coluna).
- `cad_cliente`: 12, todos CPF, todos em Abaetetuba/PA, **nenhum** registro de sistema
  (DIVERSOS/CONSUMIDOR/BALCÃO) para excluir. Só 1 é fornecedor, fabricante e transportador.
- Unidade: UN 15.251, KG 61, e mais 7 valores com 1 ou 2 produtos cada.
- `descricao` preenchida nos 15.321 (o filtro do script não corta ninguém).

## O que medir quando a base chegar

Pronto para delegar ao `migracao-executor`:

- Panorama: tabelas com linhas; estrutura de `cad_produto`, `cad_cliente`,
  `cad_categoria`, `cad_subcategoria`, `cad_produto_gtin`, `cad_produto_fornecedor`,
  `cad_produto_medicamento`, `cad_trib_icms`, `cad_trib_pis`, `cad_trib_cofins`,
  `fin_receber`, `fin_pagar`.
- `cad_cliente`: contagem por flag (`iscliente`, `isfornecedor`, `isfabricante`) e quantos
  acumulam mais de um papel; o balcão; documento e telefone preenchidos; `cod_cidade`
  resolvendo em `cidades`.
- `cad_produto_gtin`: quantos códigos por produto (distribuição), e quantos produtos
  passariam de 3 códigos — é o que dimensiona a decisão da pergunta 2.
- `cad_trib_icms`: conteúdo inteiro, e a distribuição de `icms_cst_nfce` nos produtos.
- `cad_produto_medicamento`: quantas linhas, e a distribuição de `sngpcclasse`,
  `sngpclista` e `sngpcum` — para ver se os de-paras do script cobrem tudo.
- Financeiro: por `situacao`, quantidade e soma; quantos com `dt_quitacao` preenchida e
  `situacao` ainda ABERTO/VENCIDO; quantos com `v_pago > 0` entre os abertos — é o que
  responde a pergunta 4.
- **A pergunta que as duas últimas entregas ensinaram:** antes de aceitar que
  `fin_receber.cliente_id` é o `cad_cliente.id`, procurar a **view ou procedure do próprio
  sistema** que lista o contas a receber e conferir com um documento (nota/venda). Ver
  `reference_lsinsgestor` na memória.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| Origem `mysqldump`, schema `i9erp` | dump do MariaDB pelo HeidiSQL | operador, 29/10/2026 |
| GTIN que sobra vira produto novo, com estoque só no primeiro | é o padrão da casa, e repetir saldo cria estoque fantasma | operador + `reference_syspdv_dois_bancos` (619.578 unidades fantasma) |
| Pagar leva o valor cheio, sem conferir quitação | no I9 a conta a pagar não tem pagamento parcial | operador, 29/10/2026 |
| DDD do telefone vem do estado do cliente | o 91 do script era do cliente daquela migração, não do sistema | operador, 29/10/2026 |
| A origem guarda CST (tabela A) | os valores são 00/10/20/40/50/51/60/90, que é a tabela A | o de-para do próprio script, confirmado pelo operador |
| Nada de step antes de medir | as duas entregas anteriores provaram que presumir custa caro | ver `docs/estado/lsinsgestor.md` |

## Resultado real contra a base do cliente (30/10/2026)

Dump restaurado num `mysql:5.7` → JDBC → os 14 steps → H2 `lc_sistemas` montado do
`banco_novo.sql`. Regime SIMPLES. **0 erros em todos os steps**, migração em 68 segundos.

| step | inseridos | | step | inseridos |
|---|---|---|---|---|
| CategoriaStep | 0 (a única é "do sistema") | | FornecedorStep | 1 |
| SubcategoriaStep | 1 | | **ProdutoStep** | **15.349** |
| UnidadeStep | 0 (as 9 já são seed) | | ClienteStep | 12 |
| NcmStep | 527 | | ReceberStep | 0 |
| CestStep | 88 | | PagarStep | 0 |
| FabricanteStep | 1 | | GrupoTributacaoStep | 622 |

**Todos os números bateram com a medição feita antes do código.** Os 15.349 produtos são os
15.321 da origem mais os **28 extras** de código de barras (26 produtos com 2 GTINs e 1 com 3).

### A balança, que era o foco

| | |
|---|---|
| `pode_balanca = 'S'` e `pode_fracionado = 'S'` | **77** |
| código com 4 dígitos | 70 |
| código com 6 dígitos | 7 |
| código com outro tamanho | **0** |

Amostra do que o açougue recebe: `0001 ALCATRA KG`, `0002 CHÃ KG`, `0005 CONTRA FILE KG`,
`0008 PICANHA KG` — código, nome e preço no lugar, as duas flags ligadas.

**A opção do portal foi provada nos dois modos**, rodando a mesma base duas vezes:

| modo | 4 dígitos | 6 dígitos | log do step |
|---|---|---|---|
| `PROXIMO` | 70 | 7 | `codigo completado=0` |
| `SEIS` | 0 | **77** | `codigo completado=70` |

No modo "4 ou 6" nada muda, porque o cadastro já está no formato certo; no "sempre 6" as 70
sobem para seis dígitos, e o total de produtos não muda.

### Outros números do destino

- Produto: 15.321 com código, 14.193 com código de barras, 10.223 com referência, **0 sem
  código e sem barras**; 0 sem `id_cst`, `id_ncm` ou `id_unidade`.
- Tributação: **CSOSN 102 em 15.335 e CSOSN 500 em 14**, com CFOP 355 nos 14 — a
  substituição tributária sobreviveu, que era o defeito corrigido na véspera.
- NCM: 527 inseridos, **2 com o zero da frente recuperado** (`01041011` e `02099000`),
  confirmados no destino.
- Estoque: **0 produtos com estoque diferente de zero** — a origem não tem saldo positivo.
- Cliente: 12, todos com documento, **nenhum com telefone** (a origem não tem), todos na
  cidade resolvida pelo IBGE, nenhum na padrão.

### O que esperar que o cliente comente

- **622 grupos de tributação**, consequência da diversidade de NCM (527) combinada com o
  gênero do produto. O passo é compartilhado por toda a casa; não é defeito, mas é bastante
  grupo para revisar.
- **Nada de estoque, custo, fornecedor de verdade ou financeiro.** Essa instalação usa o I9
  como PDV: 117.936 vendas e os cadastros de apoio vazios.

## O banco tem o nome do CNPJ do cliente (30/10/2026, empresa 4)

A primeira migração deste sistema em produção (job `2bb22357`) morreu no primeiro step:

```
Table 'i9erp.cad_categoria' doesn't exist
```

A suspeita do Ruan estava certa — e o caso é pior que um nome errado. O dump desta empresa
abre assim:

```sql
CREATE DATABASE IF NOT EXISTS `_51056008000100`;
USE `_51056008000100`;
```

`51056008000100` é o CNPJ do cliente (51.056.008/0001-00). **Cada cliente do I9 traz um nome
de banco diferente**, então não existe nome fixo que sirva — nem `i9erp`, nem nenhum outro.

Por que isso derruba a migração: o container nasce com `MYSQL_DATABASE` no nome registrado
no `RegistroSistemas` e o restore roda com esse nome como banco *default*. Só que o `USE` do
próprio dump **sobrepõe o default**. As tabelas vão todas para o banco do dump e o
registrado fica vazio — medido nesta base: **179 tabelas em `_51056008000100`, 0 em
`i9erp`**. A migração conecta no vazio e morre no primeiro step, com um recado que não
aponta para a causa.

### A correção

Em `GerenciadorMysqlDump.ajustarSchemaDoDump`, logo depois do restore: consulta o
`information_schema` e, **só se o schema registrado estiver vazio**, aponta a conexão para o
schema com mais tabelas, dizendo no log que isso aconteceu.

Não é remoção do `USE` do dump: alguns dumps qualificam o nome da tabela nos `INSERT`, e
tirar o `USE` quebraria esses. Detectar é seguro para os dois formatos.

A escolha é conservadora de propósito — **se o registrado tem tabela, nada muda**. É o caso
de STI3, SYSON, HERA e dos outros dumps que já funcionavam; nenhum deles muda de
comportamento.

Guarda de regressão: `test/.../mysqldump/SchemaDoDumpTest.java` (6 testes), incluindo o caso
do registrado populado (nada muda), o caso do I9 (registrado vazio → vai no do dump) e o
aviso de senha do cliente `mysql` que escreve na mesma saída e não pode virar contagem.

## Pendências

- **Receber e pagar não foram exercitados contra dado real** — as duas tabelas estão vazias
  nesta base. O filtro inclui `VINCENDO` por causa do `DEFAULT` do schema, e cada step loga
  a distribuição de `situacao` que encontrou: se um cliente trouxer vocabulário novo, ele
  aparece no log do job em vez de sumir calado.
- O mesmo vale para **farmácia**: `cad_produto_medicamento` está vazia, então os de-paras de
  SNGPC (testados em unidade) nunca rodaram contra dado real.
- **Custo:** `preco_custo ← pre_vCusto_medio` e `custo_medio ← pre_vCusto_Inicial`, como o
  script faz. Parece invertido, mas as duas colunas estão zeradas nesta base e não houve
  como confirmar.

- **Nenhuma das duas bases tinha financeiro.** A base do açougue e a da empresa 4 estão
  as duas com `fin_receber` e `fin_pagar` zeradas — o próprio dump da empresa 4 marca
  `~0 rows` nas duas. `VINCENDO` continua sem prova contra dado real.
- **`fin_movimentos` (109.054 linhas na empresa 4) não é migrada.** É movimento de caixa,
  não título: não tem a contraparte nem o saldo em aberto que `receber`/`pagar` do LC
  pedem. Se o cliente reclamar de "falta o financeiro", é daqui que ele está falando — e
  é decisão de negócio, não de código.
- **Código de balança repetido na origem.** Na empresa 4, dois produtos diferentes dividem
  o `cod` `000007` (PICANHA KG, preços e unidades diferentes). A balança não distingue os
  dois. Não é defeito da migração — já vem assim do I9 — mas vira dois produtos no LC com
  o mesmo código, e o operador precisa saber. No modo "sempre 6 dígitos" o risco aumenta:
  um `7` completado vira `000007` e colide com um `000007` que já existia.

## O que já está escrito

`syspdv/i9amazon/` com 14 steps, ligado na `FabricaMigracao`, com `I9Util` +
`I9RegrasTest` (12 testes). No portal: entrada no catálogo, origem `mysqldump` e o botão de
modo de código de balança na tela de revisão.

Fora do pacote do I9, por ser do motor e não do sistema:
`mysqldump/GerenciadorMysqlDump.ajustarSchemaDoDump` + `SchemaDoDumpTest`.

## PRÓXIMA AÇÃO EXATA

Nenhuma pendente de código. Numa base de I9 com financeiro, conferir a distribuição de
`situacao` no log do job antes de aceitar o resultado.
