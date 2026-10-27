# SS RESTRO — estado

- **Objetivo:** criar o pacote de migração do SS RESTRO no worker e publicá-lo no portal.
- **Origem:** `zss_20261027095743.RECANTO CASEIRO.bak` — **SQL Server** (origem 2014,
  MSSQL12.SQLEXPRESS), 129,8 MB, 109 tabelas no schema `dbo`, collation
  `Latin1_General_CI_AS`. O backup tem **2 conjuntos**: vale o último.
  Vieram junto 5 relatórios tirados do sistema — o operador foi explícito de que **o padrão é
  o backup**; os relatórios serviram só para conferir.
- **Chave do sistema:** `ssrestro` (já existia no catálogo do portal como *incompleto*, com 2
  migrações; o script do setor **nunca esteve** no repositório).
- **Escopo:** produto, categoria, subcategoria, unidade, cliente, fornecedor, **receber e
  pagar**. Sem NCM, CEST e fabricante — a origem não tem.
- **Etapa atual:** **no ar** — steps escritos, portão rodado, migração provada contra a base
  real, commit empurrado e portal republicado em 27/10/2026.
- **Atualizado:** 2026-10-27

## O que este sistema é

Sistema de **restaurante**. O grosso do banco é movimento de salão — 99.646 pedidos e 123.815
itens — e nada disso é migrado. Migra-se cadastro e financeiro em aberto, como em todo sistema
da casa. Não há mesa nem ambiente preenchido (`Unidades_Ambientes`, `Produtos_Ambientes`
vazias, `Pedidos.Ambiente` sempre NULL).

| peça | onde |
|---|---|
| adapter | `syspdv/ssrestro/MigracaoSsrestro.java` |
| regras sem banco | `syspdv/ssrestro/step/SsrestroUtil.java` |
| regras do financeiro | `syspdv/ssrestro/step/SsrestroContas.java` |
| cidade por nome+UF | `syspdv/ssrestro/step/SsrestroCidadeResolver.java` |
| teste | `test/.../ssrestro/step/SsrestroRegrasTest.java` (10 testes) |
| registro | `RegistroSistemas`: `MAP.put("ssrestro", new Origem("sqlserver", "dbo", "ssrestro"))` |
| fábrica | `FabricaMigracao` → `MigracaoSsrestro` |
| portal | `SISTEMAS` + `SISTEMAS_SQLSERVER`; saiu de `sistemasCatalogados` |

## De-para das tabelas

| destino | origem |
|---|---|
| categoria | `Categorias` (4: PRODUTOS, BEBIDAS, SUCOS, PIZZAS) |
| subcategoria | `Setores` (7: COZINHA, BAR, LOJINHA, ADMINISTRACAO, CAIXA, FRITURA…) |
| unidade | `Produtos.UNA` — **não** `Unidades`, que é a *loja* |
| produto | `Produtos` ⋈ soma do último período de `Produtos_Inventários` |
| fornecedor | `Fornecedores` (também o cadastro de funcionário) |
| cliente | `Clientes`, sem o `Código = 0` "(GERAL)" |
| receber / pagar | `Contas` ⋈ `Lançamentos` ⋈ `Históricos` — a **mesma** tabela para os dois |

## Números medidos na origem

| tabela | linhas | tabela | linhas |
|---|---|---|---|
| Pedidos_Produtos | 123.815 | Produtos | 276 |
| Pedidos | 99.646 | Clientes | 211 |
| **Contas** | 46.484 | **Fornecedores** | 135 |
| Lançamentos | 41.960 | Históricos | 130 |
| CEPs | 16.577 | Produtos_Inventários | 746 |

- 43 tabelas com linhas, 66 vazias.
- **Produto:** 276, todos com nome, 0 com código de barras (a coluna não existe), 0 com
  NCM/CEST/CST/CSOSN (não existem em nenhuma das 109 tabelas), `Tributação = 'I'` em 100%,
  `UNA = 'UN'` em 100%, 5 inativos, 2 com preço zero, maior preço R$ 2.300,00.
- **Estoque:** `Produtos.Estoque` é NULL nos 276 — o saldo mora em `Produtos_Inventários`, por
  período `AAAAMM00`. Último período da base: **2024-06**, dois anos antes do backup.
  Somando o último período de cada produto: **180 produtos, 31 positivos, 149 negativos**;
  96 produtos sem nenhuma linha de inventário.
- **Cliente:** 211, nenhum "CONSUMIDOR FINAL"; o balcão é o `Código = 0` "(GERAL)", com 39.746
  títulos pendurados (R$ 2,14 mi), **nenhum em aberto**. 34 com telefone, 5 com CNPJ, 0 com CPF,
  27 com cidade (com erro de digitação: "TEREISNA", "COLINAS DO TOCANITNS").
- **Fornecedor:** 135, nenhum genérico. 22 com papel de gente da casa — Funcionário 13,
  Vendedor 14, Garçon 10, Usuário 4, Entregador 1, Transportador 1 (13 acumulam mais de um).
- **Contas:** Natureza 1 = 45.251 · -1 = 654 · **0 = 579** (R$ 107.236,57).

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| A fonte é o `.bak`, não as planilhas | o operador mandou usar "o padrão do backup" | pedido do operador |
| **Em aberto = saldo > 0**, não data de baixa nula | `Contas.Status` é 0 nos 46.484; há título com `ValorPago` cobrindo o valor e data nula | as 4 candidatas medidas lado a lado |
| **A direção vem de `Históricos.Natureza`**, com `Contas.Natureza` de reserva | resolve os 579 de natureza 0 sem palpite | concorda 100% com `Contas.Natureza` nos 45.905 em que as duas se pronunciam, 0 discordância |
| Os 54 do `oagar.xls` **não** entram | todos têm `ValorPago = ValorDaConta`: pagos sem data | medição título a título |
| O `receber.xls` do operador **não** serve de gabarito | foi tirado por `DataDePagamento IS NULL`, que é a coluna do *pagar*; 2.265 dos 2.577 já têm `DataDeRecebimento` | cruzamento 100% com o banco |
| Os 135 fornecedores entram, com o papel na `obs` | o restaurante paga essas pessoas (SALARIO, PRO LABORE, FERIAS nos históricos); excluir as 22 derrubaria títulos reais | nenhum é placeholder |
| Cliente "(GERAL)" não entra | é o balcão; o LC já tem o seu (contrato, seção 5) | 0 títulos em aberto nele |
| `ehBalcao` compara palavra inteira | a base tem o cliente 86 **GERALDO**, que com `contains` viraria balcão | consulta direta na origem |
| Tributação só pelo regime: 102 (Simples) / 00 (Normal), CFOP 289 | a origem não tem CST nenhum e `Tributação` é 'I' em tudo | busca em INFORMATION_SCHEMA |
| CNPJ/CPF recompõem o zero à esquerda | são `decimal(18,0)`: os 5 CNPJs chegaram com 12 e 13 dígitos | medição |
| Estoque = soma do **último** período por produto | um produto tem várias linhas no mesmo período (uma por loja/setor) | 746 linhas para 180 produtos |
| Serviço (ALUGUEL, TAXA, LUCRO FEIJOADA) entra como produto | `Tipo` não separa ('P' em 275, 'G' em 1) e o restaurante vende mesmo | medição |
| Identificador entre colchetes, apelido ASCII | o schema é acentuado (`Produtos_Inventários`, `Descrição`, `Garçon`) | o próprio schema |

## Resultado real contra a base do cliente

Rodado pelo caminho de verdade: `.bak` restaurado em container SQL Server 2022 → JDBC →
os 11 steps → H2 `lc_sistemas` montado do `banco_novo.sql`. Regime SIMPLES NACIONAL.

| step | inseridos | ignorados | erros |
|---|---|---|---|
| CategoriaStep | 4 | 0 | 0 |
| SubcategoriaStep | 7 | 0 | 0 |
| UnidadeStep | 0 (UN já é de fábrica) | 0 | 0 |
| FornecedorStep | 135 | 0 | 0 |
| ProdutoStep | 276 | 0 | 0 |
| ClienteStep | 210 | 1 (o balcão) | 0 |
| **ReceberStep** | **657** | 45.827 | 0 |
| **PagarStep** | **77** | 46.407 | 0 |
| GrupoTributacaoStep | 1 | 0 | 0 |

- **Receber: R$ 88.114,10** em 657 títulos de 128 clientes, vencendo de 2009-02-02 a
  2026-10-26. Por histórico: VENDAS 340 (R$ 39.634,10), SUPORTE 299 (R$ 47.280,00), ALUGUEL DE
  EQUIPAMENTOS 18 (R$ 1.200,00). Bate com a medição (293 de natureza 1 + 364 de natureza 0).
- **Pagar: R$ 24.131,89** em 77 títulos de 9 fornecedores, vencendo de 2009-01-29 a 2023-11-01.
  Todos vêm dos títulos de natureza 0 — nenhum dos 654 de natureza -1 tem saldo.
- Produto: 0 sem id_cst, id_unidade, id_categoria ou id_subcategoria; CST 102 tabela B com
  CFOP 289 nos 276; 31 com estoque (os negativos zerados pelo `AjusteGeralStep`); 5 inativos.
- Cliente: 34 com telefone, 5 com documento, 23 com cidade casada por nome+UF e 187 na cidade
  padrão do portal.

## Portão

| verificação | resultado |
|---|---|
| `build.bat` | verde |
| `run-tests.bat` | 608 testes, 593 ok, **0 falhas**, 15 pulados (dependem de Docker). `SsrestroRegrasTest` 10/10 |
| os 25 smokes | todos passam |
| `tools/validar_colunas.ps1` | exit 1 com **48 linhas — a baseline conhecida do contrato**, nenhuma do SS RESTRO |
| `npx tsc --noEmit` | limpo |
| `npx next build` | 21/21 páginas |
| os 4 `.mjs` do portal | TESTE OK nos quatro |

## Pendências e bloqueios

- **O `id_ncm` dos 276 produtos sai apontando para a linha 1 do LC.** Não é decisão deste
  pacote: o `ProdutoStep` grava NULL, e o `AjusteGeralStep` — compartilhado por 65 sistemas —
  preenche `id_ncm = 1` quando vem nulo. Como a origem não tem NCM nenhum, não há o que fazer
  aqui; a classificação fiscal é trabalho do cliente no LC.
- **O inventário desta base para em junho de 2024** e 149 dos 180 produtos inventariados estão
  negativos. O resultado migrado é 31 produtos com estoque. Fiel à origem, mas pouco útil — o
  operador deveria avaliar não marcar estoque.
- **Natureza 0 resolvida por histórico ainda não foi vista em outra base.** Se um cliente
  trouxer `Históricos.Natureza` discordando da `Contas.Natureza`, a premissa cai e o
  mapeamento precisa ser revisto.
- `Produtos.Status`, `Lançamentos.Status` e o significado de `Contas.Natureza = 0` não têm
  dicionário: o que se sabe veio dos dados.
- O par cliente×fornecedor com **nome igual** (13 pares) não é deduplicado — nome não é
  documento, e os CPF/CNPJ não têm interseção nenhuma.

## PRÓXIMA AÇÃO EXATA

Nenhuma pendente. Quando aparecer outra base de SS RESTRO, conferir primeiro se
`Históricos.Natureza` continua concordando com `Contas.Natureza` e se `Produtos_Inventários`
tem período recente.

## Último ponto seguro

Commit `f25efc9` (SS RESTRO), empurrado para `backup/main` em 27/10/2026; `02233b3` era o
anterior (BST). O workflow **Deploy do worker** passou (compilar → smokes → publicar e
reiniciar), as 11 classes `Ssrestro*` estão em `C:/migrador-worker/bin` e o worker responde
na 8080. O portal foi republicado pelo `deploy\Publicar-Producao.ps1 -Forcar` (deployment
`dpl_D6C3nafa5fLygim8SfkuBGCUQBqc`) e o sistema já aparece como **SS Restro** no site.
