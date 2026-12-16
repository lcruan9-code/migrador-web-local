# Estado — sistema BLING

**Status:** em implementação (16/12/2026)
**Origem:** ZIP exportado direto do site do Bling (backup da conta). Sem banco.

## Decisão de arquitetura

O BLING **não ganha pacote de steps próprio**. Ele reusa os 16 steps do caminho `excel`
(`syspdv/excel/step/*`), que já fazem a migração inteira (ncm, cest, categoria, subcategoria,
unidade, fabricante, cst/cfop, fornecedor, produto, cliente, receber, pagar, ajustes, grupo de
tributação).

O ponto de costura é único: `MigracaoEngine` chama `LeitorPlanilha.ler(arquivo)` e injeta
cinco listas no contexto (`excelRegistros`, `...Cliente`, `...Fornecedor`, `...Receber`,
`...Pagar`). O BLING só precisa de **um leitor que devolva a mesma `Planilha`**.

**Como o arquivo chega:** o `Descompactador` já aceita `.xls` e `.csv` e devolve o MAIOR
arquivo aceito do ZIP — que é sempre o `produtos.xls` (1,5 MB). O leitor usa **a pasta** desse
arquivo e lê os irmãos pelo nome. É o mesmo padrão do NEXUSDB (`BancoNex.abrir`), onde "o
caminho que chega é um dos arquivos extraídos — a pasta é o que vale".

## O ZIP do Bling

| arquivo | linhas (base HATAR/Canoas-RS) | vira |
|---|---|---|
| `produtos.xls` | 1.677 produtos, 59 colunas, BIFF/OLE2 real | produtos |
| `contatos.csv` | 295 | clientes **e** fornecedores |
| `contas_receber.csv` | 182 | receber |
| `contas_pagar.csv` | 38 | pagar |
| `saldos_estoque.csv` | 1.677 | **nada — redundante, ver abaixo** |

CSVs: UTF-8 **com BOM**, separador **`;`**, campos entre aspas.

## Medições que decidiram o mapeamento (16/12/2026)

- **`saldos_estoque.csv` é redundante.** A coluna `Estoque` do `produtos.xls` é IGUAL à
  `Movimentação de Estoque*` do CSV em **1.677 de 1.677** linhas. Um depósito só (`Geral`),
  uma linha por produto, `Tipo de lançamento` vazio nas 1.677. O leitor ignora o arquivo.
- **`Preço de compra` (col 53) é cópia literal do `Preço de custo` (col 11)** nas 1.677 linhas.
  Só o custo é lido.
- **`Tipo contato` é furada.** Vazia em 183 dos 295. Dos 34 nomes que REALMENTE aparecem como
  fornecedor (em `produtos.xls` e no contas a pagar), 1 está marcado como *Cliente* e 3 não têm
  marca. Dos 27 com título a receber, 14 não têm marca. **Decisão do Ruan:** fornecedor é quem
  está marcado **OU** é usado como fornecedor (34); cliente são **todos os 295** — quem é os
  dois entra nas duas tabelas, e os 166 sem uso viram cliente (era o que o script do setor fazia).
- **Telefone:** só 44 contatos têm `Fone`, mas **165 têm `Celular`**. O `ExcelClienteStep` não
  lia `celular` — perderia os 165. Campo adicionado (ver "Lacunas" abaixo).
- **`Origem`** (col 5) tem dado real: 0 em 1.601, mas 2 em 50, 5 em 20 e 1 em 6. O
  `ExcelProdutoStep` não lia origem — os 76 sairiam como origem 0.
- **`Código` termina em TAB nas 1.677 linhas** (o Bling usa TAB para forçar texto). 406 ficam
  vazios depois do trim. Os 1.271 não vazios são todos distintos. `GTIN/EAN` tem o mesmo TAB.
- **NCM vem com ponto** (`4202.22.10`) em 1.663; 1.661 ficam com 8 dígitos ao limpar; 14 vazios;
  2 com 7 dígitos. **CEST** preenchido em 158, todos com 7 dígitos ao limpar (`28.059.00`).
- **Financeiro:** `Situação` = `aberto` nas 38 do pagar e nas 182 do receber; `Valor pago` /
  `Valor recebido` = 0,00 em TODAS; `Data liquidação` vazia em todas. Saldo > 0 em 37 de 38
  (pagar; uma linha é 0,00/0,00) e 182 de 182 (receber). Datas `dd/mm/aaaa` em 100%; valores
  pt-BR com ponto de milhar.
- **A contraparte casa 100%** pelos dois lados: os 12 nomes do pagar e os 27 do receber existem
  todos em `contatos.Nome`, e o `CPF/CNPJ` também casa em 100%. Usamos nome + código.
- `Situação` do produto = `Ativo` nas 1.677. `Categoria do produto` preenchida em **1** linha.
  `Marca` em 105 (27 distintas). `Fornecedor` em 1.484 (34 distintos, todos em contatos).
- Sem CST/CSOSN na origem: a tributação ramifica pelo **regime do portal**, como manda o
  contrato §5.

## Lacunas do caminho `excel` que o BLING expôs (mudança aditiva, serve aos 4 sistemas)

1. `celular` no cliente → `cliente.tel_comercial` (o fornecedor já tinha).
2. `origem` no produto → `produto.origem_produto`.

Campo novo default `""`: não muda nada para velosistemas, meuerponline, smbstore e sysmarket.

## Arquivos

- `worker-java/src/br/com/lcsistemas/syspdv/bling/LeitorBling.java` (novo)
- `RegistroSistemas` → `MAP.put("bling", new Origem("bling", "", ""))`
- `MigracaoConfig.isOrigemBling()`
- `MigracaoEngine` → ramo que chama `LeitorBling.ler` e preenche o mesmo `excelPl`
- `FabricaMigracao` → `bling` devolve `MigracaoExcel`
- `portal/src/lib/catalogoSistemas.ts` → entrada `bling` (NÃO entra em `SISTEMAS_PLANILHA`:
  o ZIP sobe pelo fluxo normal, não pela tela `/excel` de mapear coluna à mão)

## Prova real (16/12/2026) — export do cliente de Canoas/RS

`BlingMigracaoRealSmoke <pasta do export> RS 0 0 SIMPLES` roda a migração inteira:
**16 steps, 0 erros.**

| step | inseridos | confere com |
|---|---|---|
| FornecedorStep | 34 | os 34 nomes usados como fornecedor |
| NcmStep | 111 | NCMs distintos |
| CestStep | 8 | CESTs distintos |
| CategoriaStep | 1 | a única categoria preenchida |
| UnidadeStep | 7 | unidades novas (as demais já existem) |
| FabricanteStep | 27 | as 27 marcas distintas |
| ProdutoStep | 1.677 | 1.677 linhas do xls |
| ClienteStep | 294 (1 ignorado) | 295 contatos − "Consumidor Final" (regra do balcão) |
| ReceberStep | 182 | R$ 75.642,60 |
| PagarStep | 37 | R$ 32.356,23 (das 38, uma é 0,00/0,00) |
| GrupoTributacaoStep | 132 | — |

Conferido **dentro do `.sql` gerado**, não só no log:

- `produto.id` começa em 100.000 (contrato §2).
- `origem_produto`: 1.601 / 50 / 20 / 6 nos valores 0 / 2 / 5 / 1 — **idêntico à origem**.
- estoque: 259 positivos e **zero negativos** (o AjusteGeral zerou os 5 da origem, §5).
- `preco_venda` > 0 em 1.669 e `preco_custo` > 0 em 1.483 — iguais à origem.
- `cliente.tel_comercial` preenchido em **165**, `telefone` em 44 — nenhum celular perdido.
- `id_clientecanal` = 0 em todos (§5).
- `id_cst` = 15 (CSOSN 102, Simples sem crédito) e `id_cfop` = 289 nos 1.677 — regime do
  portal, sem ST, como manda o contrato.
- nenhum título órfão e **nenhum caindo no fornecedor PADRÃO** (lição do PALLAS).
- código de barras: 1.142 com 13 dígitos + **15 com 12** = 1.157, o total da origem. Os 15
  são UPC-A que o Bling exportou preenchidos com zero à esquerda; o
  `GtinValidator.normalizar` devolve o comprimento físico correto. Nada se perdeu.

## Portão (16/12/2026)

| verificação | resultado |
|---|---|
| `build.bat` | sucesso |
| `run-tests.bat` | **1.173 testes, 0 falhas** |
| `validar_colunas.ps1` | OK — nenhum problema NOVO (852 INSERTs) |
| 4 smokes sem argumento | exit 0 (o do BLING PULA sem a pasta) |
| portal `tsc` + `next build` | OK |
| 7 scripts de `portal/scripts` | exit 0 |
| mutação em `LeitorBlingTest` | 4 de 4 mordem: regra do fornecedor, saldo, TAB e BOM |

**Armadilha registrada:** `Set-Content -Encoding UTF8` do PowerShell 5.1 grava BOM e
corrompe acento em fonte Java. O `LeitorBling.java` teve de ser reescrito por causa disso —
editar fonte com acento por python/Write, nunca por `Set-Content`.

## Próxima ação

Nenhuma. Pronto para uso no portal.
