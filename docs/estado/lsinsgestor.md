# LSI NS GESTOR — estado

- **Objetivo:** levar o LSI NS GESTOR do script manual para um pacote de migração no
  worker, **incluindo contas a pagar**, que o script do setor não migra.
- **Origem:** `NSGESTOR.FDB` — **Firebird ODS 11** (engine 2.5), 72,6 MB, página de 16 KB,
  **593 tabelas** (319 com dados). Veio junto o script do setor
  `D:\servidor\MIGRAÇÃO\...\Script\LSI_NSGESTOR\2 - SCRIPT FIREBIRD.txt`, escrito contra um
  staging MySQL chamado `lsi_007` — serviu de pista, não de fonte.
- **Escopo:** produto, categoria, subcategoria, unidade, NCM, CEST, cliente, fornecedor,
  **receber e pagar**. No portal como **LSI Nsgestor / NS Gestor**.
- **Etapa atual:** entregue — steps escritos, portão rodado e migração provada contra a
  base real.
- **Atualizado:** 2026-10-28

## Situação de partida

Já existia no catálogo do portal como `lsinsgestor`, marcado **incompleto**, com **10
migrações** feitas à mão e `faltando: ["pagar"]`. Nenhum pacote no worker — criação do zero.

| peça | onde |
|---|---|
| adapter | `syspdv/lsinsgestor/MigracaoNsGestor.java` |
| regras sem banco | `syspdv/lsinsgestor/step/NsGestorUtil.java` |
| ponte de pessoa e consultas | `syspdv/lsinsgestor/step/NsGestorPessoas.java` |
| teste | `test/.../lsinsgestor/step/NsGestorRegrasTest.java` (10 testes) |
| registro de origem | nenhum — Firebird é o default do `RegistroSistemas` |
| fábrica | `FabricaMigracao` → `MigracaoNsGestor` |

## A armadilha desta origem: o título não aponta para o cliente

`CONTAS_PARCELAS.ID_PESSOA` aponta para **`IDCLIENTEFORNECEDOR`**, uma tabela-ponte de 358
linhas em que cada linha tem `ID_CLIENTE` **ou** `ID_FORNECEDOR` (340 de cliente, 18 de
fornecedor, nenhuma com os dois). As sequências não coincidem: `CLIENTE.ID` vai a 340,
`FORNECEDOR.ID` a 17 e a ponte a 358.

**O script do setor faz `id_cliente = id_pessoa` direto.** Medido: só **2 dos 369**
lançamentos a receber em aberto têm `ID_PESSOA` igual ao id do cliente. Nos outros o título
foi para a ficha de outra pessoa — nas 10 migrações já feitas.

### E o título cruza de lado

| | títulos | valor |
|---|---|---|
| a **receber** cuja pessoa é fornecedor | 9 (8 fornecedores) | R$ 33.650,00 |
| a **pagar** cuja pessoa é cliente | 29 (4 clientes) | **R$ 306.351,67** |

24 dos 29 são a mesma pessoa (cliente 2, GILSON MONTEIRO CARNEIRO). Como no LC o `receber`
exige cliente e o `pagar` exige fornecedor, **quem tem título do lado que não é o seu ganha
o cadastro correspondente**. Descartar jogaria fora três quartos do contas a pagar.

## De-para das tabelas

| destino | origem |
|---|---|
| produto | `PRODUTO` |
| categoria | `GRUPO_PRODUTO`, pulando o id 1 ("PADRÃO" do sistema) |
| subcategoria | `SUBGRUPO_PRODUTO`, pulando o id 1; **sem hierarquia** (a origem não liga subgrupo a grupo) |
| unidade | `UNIDADE_PRODUTO`, **só as que algum produto usa** (a tabela tem 70 linhas de catálogo SI) |
| ncm / cest | `PRODUTO.NCM` e `PRODUTO.CEST` |
| cliente | `CLIENTE` sem o balcão + os fornecedores com título a receber |
| fornecedor | `FORNECEDOR` sem o "FORNECEDOR PADRAO" + os clientes com título a pagar |
| receber / pagar | `CONTAS_DETALHE` ⋈ `CONTAS_PARCELAS`, separados pelo `TIPO` (`R`/`P`) |

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produtos | 116 (todos ativos) | 116 |
| grupos / subgrupos | 1 / 1, os dois "PADRÃO" | 0 categorias, 0 subcategorias |
| unidades usadas por produto | 3 | 3 novas |
| NCM / CEST distintos | 26 / 24 | 26 / 24 |
| clientes | 340 (1 é o balcão) | 339 + 8 vindos de fornecedor |
| fornecedores | 17 (1 é o PADRAO) | 16 + 4 vindos de cliente |
| **parcelas a receber em aberto** | 369 · **R$ 226.165,84** | 369 |
| **parcelas a pagar em aberto** | 80 · **R$ 422.435,92** | 80 |

Outros: GTIN preenchido em 107 (13 ou 14 dígitos); `VALOR_VENDA` **zerado em 84 dos 116**;
estoque positivo em 89 (soma 1.137), negativo em 3; telefone em 146 clientes e celular em
197; `CODIGO_BALANCA` nulo ou zero nos 116.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| Engine Firebird 2.5 | header do `.FDB` traz ODS 11 | leitura dos bytes |
| **A pessoa do título sai da ponte** | tratar `ID_PESSOA` como id de cliente erra o cadastro | só 2 de 369 casariam |
| **Quem tem título do outro lado ganha cadastro** | o LC exige cliente no receber e fornecedor no pagar | 29 títulos a pagar (R$ 306 mil) seriam perdidos |
| Em aberto = data de baixa nula **e** situação 1 ou 4, com saldo > 0 | `SITUACAO_PARCELA`: 1 EM ABERTO, 2 PAGO, 3 CANCELADO, 4 RENEGOCIADO; o status mora no detalhe | os três critérios possíveis dão o mesmo nesta base, e nenhum aberto tem valor pago |
| Tributação só pelo regime do portal | a origem não tem CST aproveitável | `CST`/`CSOSN` são `'0'` em 34 e NULL em 82; `LEI_FISCAL_CST` e `CSTICMS_PRODUTO` vazias |
| Telefone em campo próprio | contrato, seção 5 | o script do setor joga tudo na obs |
| `codigo` ← `CODIGO_INTERNO`, `referencia` ← `REFERENCIA` | `CODIGO_BALANCA` é nulo ou zero nos 116 | medição |
| `pode_balanca = 'N'` | não há código de balança na origem | medição |
| Só unidade usada por produto | a tabela é o catálogo SI de fábrica (mmHg, rad, lux) | 70 linhas, 3 usadas |
| Grupo e subgrupo de id 1 ficam fora | são o "PADRÃO" do próprio NS GESTOR | conteúdo das tabelas |
| IBGE só com 7 dígitos | MANACAPURU tem 8 (`13026013`) e 3 cidades estão sem código | listagem das 18 linhas de `CIDADE` |
| Balcão e "FORNECEDOR PADRAO" fora | contrato, seção 5 | nenhum tem título |
| Para pessoa física, `INSCRICAO_ESTADUAL` é o **RG** | é como o sistema usa a coluna, e o script do setor já fazia assim | 339 dos 340 clientes são físicos com a coluna preenchida |

## Resultado real contra a base do cliente

Cópia do `.FDB` → Firebird 2.5 próprio na porta 3055 → JDBC → os 13 steps → H2
`lc_sistemas` montado do `banco_novo.sql`. Regime SIMPLES, cidade padrão AUTAZES/AM.

| step | inseridos | ignorados | erros |
|---|---|---|---|
| CategoriaStep | 0 (só existe o PADRÃO) | 0 | 0 |
| SubcategoriaStep | 0 (idem) | 0 | 0 |
| UnidadeStep | 3 | 0 | 0 |
| NcmStep | 26 | 0 | 0 |
| CestStep | 24 | 0 | 0 |
| **FornecedorStep** | **20** (16 + 4 clientes com conta a pagar) | 1 (o PADRAO) | 0 |
| ProdutoStep | 116 | 0 | 0 |
| **ClienteStep** | **347** (339 + 8 fornecedores com conta a receber) | 1 (o balcão) | 0 |
| **ReceberStep** | **369** | 0 | 0 |
| **PagarStep** | **80** | 0 | 0 |
| GrupoTributacaoStep | 31 | 0 | 0 |

- **Receber: R$ 226.165,84** em 369 parcelas de 62 clientes, vencendo de 2023-02-27 a
  2025-08-06. **Pagar: R$ 422.435,92** em 80 parcelas de 5 fornecedores, de 2022-08-10 a
  2025-03-10. Os dois batem com a medição ao centavo.
- Conferido que o `PagarStep` não encosta no `receber`: 369 antes e depois (é a armadilha
  do EXATA).
- Produto: 0 sem `id_cst`, `id_ncm`, `id_cest`, `id_unidade` ou `id_fornecedor`; CFOP 289
  nos 116; estoque positivo em 89 e **0 negativos** (o `AjusteGeralStep` zera).
- Cliente: 150 com telefone e 197 com celular **em campo próprio**, 347 com documento, 339
  com RG, só 4 na cidade padrão. Balcão e FORNECEDOR PADRAO não vazaram.

## Portão

| verificação | resultado |
|---|---|
| `build.bat` | verde |
| `run-tests.bat` | 613 ok, **0 falhas**, 15 pulados (Docker). `NsGestorRegrasTest` 10/10 |
| os 25 smokes | 25/25 com exit 0 |
| `tools/validar_colunas.ps1` | exit 1 com **48 linhas — a baseline conhecida**, nenhuma do NS GESTOR |
| `npx tsc --noEmit` | limpo |
| `npx next build` | 21/21 páginas |
| os 4 `.mjs` do portal | TESTE OK nos quatro |

## Pendências e bloqueios

- **84 dos 116 produtos chegam com preço de venda zero.** Não é perda da migração: foi
  medido que o preço não está em nenhuma coluna da base (`VALOR_ATACADO`,
  `VALOR_MINIMO_VENDA`, `PRECO_PRODUTO` — todas zeradas para esses 84). O custo veio.
- **MANACAPURU fica na cidade padrão**: o `CODIGO_IBGE` dela tem 8 dígitos (`13026013`) e
  não dá para deduzir o correto sem inventar município. Outras 3 cidades estão sem código.
- O cruzamento cliente↔fornecedor cria cadastro duplicado por desenho (a mesma pessoa em
  duas tabelas). É o que o LC exige; o operador vê de onde veio pela observação.
- `CONTAS_PAGAMENTO` (298 linhas) e `TABELAIBGE` (5.562) não foram medidas — nenhuma entra
  no mapeamento.

## PRÓXIMA AÇÃO EXATA

Nenhuma pendente. Em outra base de NS GESTOR, conferir primeiro se a ponte
`IDCLIENTEFORNECEDOR` continua sendo a única ligação do título com a pessoa.

## Último ponto seguro

Ver `git log`; `c4ac68a` era o anterior (GIGATRON, já no ar).
