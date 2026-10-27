# GIGATRON (GIGAERP) — estado

- **Objetivo:** levar o GIGATRON do script manual para um pacote de migração no worker.
- **Origem:** `GIGAERP - Copia.FDB` — **Firebird ODS 11** (engine 2.5), 264,2 MB, **506
  tabelas** (228 com dados). Veio junto o script do setor
  `D:\servidor\MIGRAÇÃO\...\Script\GIGATRON\2 - SCRIPT.txt`, escrito contra um **staging
  MySQL** — serviu de pista, não de fonte.
- **Escopo confirmado pelo operador:** produto (por grade), cliente, fornecedor, receber,
  categoria, unidade, NCM, CEST. Sem pagar (a origem não tem) e sem subcategoria.
- **Etapa atual:** entregue — steps escritos, portão rodado e migração provada contra a
  base real.
- **Atualizado:** 2026-10-27

## O que este sistema é

GIGAERP de uma **vidraçaria** em Botucatu/SP. O banco é grande e cheio de módulo ligado
(iFood, GigaChef, MDF-e, catraca, comanda), quase tudo vazio. Migra-se cadastro e
financeiro em aberto; os 170.532 lançamentos de kardex, 25.892 vendas e 75.808 itens de
venda ficam onde estão.

| peça | onde |
|---|---|
| adapter | `syspdv/gigatron/MigracaoGigatron.java` |
| regras sem banco | `syspdv/gigatron/step/GigatronUtil.java` |
| consulta de pessoa (cliente+fornecedor) | `syspdv/gigatron/step/GigatronPessoas.java` |
| teste | `test/.../gigatron/step/GigatronRegrasTest.java` (10 testes) |
| registro de origem | nenhum — Firebird é o default do `RegistroSistemas` |
| fábrica | `FabricaMigracao` → `MigracaoGigatron` |
| portal | entrou em `catalogoSistemas` (SISTEMAS); saiu de `sistemasCatalogados` |

## A decisão que molda tudo: o produto é o PAR (produto, grade)

`PRODUTOS` tem 3.200 linhas, mas **preço, custo, saldo, unidade, código de barras e
referência têm `COD_GRADE` na chave primária**. São 4.575 pares (produto, grade).

O que fecha a questão: entre os 689 produtos com mais de uma grade, **o preço da tabela 1
é diferente entre as grades em 267 deles** (271 na tabela 2). Migrar por `COD_PRODUTO`
jogaria fora preço e código de barras das outras grades.

`COD_GRADE` **não é único no banco** — 93 valores (`PT`, `BC`, `PRETO`…) aparecem em mais
de um produto. A chave é sempre o par. O valor `*` é o marcador de "sem grade" (2.234
produtos).

## De-para das tabelas

| destino | origem |
|---|---|
| produto | `PRODUTOS` ⋈ `PRODUTOS_GRADE` (+ preços, custo, saldo, unidade e apelidos por par) |
| categoria | `GRUPOS_PRODUTO` (84) |
| subcategoria | **não existe na origem** — produto sai com `id_subcategoria = 1` |
| unidade | `PRODUTOS_GRADE_UND.UNIDADE` com `FLAG_PADRAO = 1` — **não** `PRODUTOS.UND_TRIB`, que é NULL em tudo |
| ncm | `PRODUTOS.COD_CLASS` (45 distintos) |
| cest | `PRODUTOS.COD_CEST` (4 distintos) |
| cliente | `PESSOAS` com `FLAG_CLIENTE = 1`, sem o balcão |
| fornecedor | `PESSOAS` com `FLAG_FORNECEDOR = 1` (7) |
| receber | `FATURAS_RECEBER_PARCELAS` ⋈ `FATURAS_RECEBER` |
| pagar | **as sete tabelas `FATURAS_PAGAR*` existem e estão vazias** |

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produtos ativos | 2.613 de 3.200 | — |
| pares (produto, grade) | 4.575 | — |
| pares com produto ativo | 3.977 | — |
| pares com produto **e** grade ativos | **3.910** | 3.910 produtos |
| grupos | 84 | 84 categorias |
| unidades distintas (padrão) | 8 (un 3.887, pct 31, m 25, m2 13, cx 8, kg 6, metro 5, pc 1) | 3 novas (36 são seed) |
| NCM distintos | 45 | 45 |
| CEST distintos | 4 | 4 |
| pessoas | 1.006 (995 cliente, 7 fornecedor, 4 os dois) | 986 clientes + 7 fornecedores |
| parcelas a receber em aberto | 136 · **R$ 131.321,40** | 136 |
| contas a pagar | 0 | — |

Outros números úteis: `COD_IMPOSTO` 2 em 3.187 produtos (= CSOSN 500, substituição);
`FLAG_PESO` > 0 em 3; estoque por par ativo 1.766 positivos / 688 zerados / 1.520
negativos; apelido 2 (barras) vazio em 626 pares ativos e apelido 3 (referência) em 465.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| Engine Firebird 2.5 | header do `.FDB` traz ODS 11 (`0x800B` no offset 18) | leitura dos bytes |
| **O produto é o par (produto, grade)** | é onde moram preço, custo, saldo, unidade e os códigos | preço difere entre grades em 267 dos 689 multigrade |
| O nome leva a grade entre parênteses | `DESC_PRODUTO` é por produto: as 3 grades do 0000000004428 teriam nome idêntico | 2.320 produtos saem com sufixo |
| Só `FLAG_ATIVO = 1` nas **duas** pontas | pedido do operador; a grade inativa é variação que a loja não vende mais | 598 pares caem pelo produto, 67 pela grade |
| `codigo` sai **vazio** | o operador foi expresso: o código interno não precisa ser importado | pedido do operador |
| Referência = apelido **3**, barras = apelido **2** | pedido do operador, e a tabela `PRODUTOS_APELIDOS` confirma (1=Código, 2=CodBarra, 3=Referência) | conteúdo da tabela |
| Código de barras com mais de 15 entra **vazio** | a coluna destino é `varchar(15)`; cortar faz o produto responder pelo código de outro | 3 códigos de 16 dígitos na origem |
| `pode_fracionado = 'S'` em todos | pedido do operador | — |
| `pode_balanca` pelo `FLAG_PESO` da origem | o script antigo marcava 'S' em tudo, o que não é o que a origem diz | `FLAG_PESO` > 0 em 3 produtos |
| Grupos → categorias, sem subcategoria | pedido do operador; `GRUPOS_PRODUTO` não tem coluna de pai | 84 grupos, 0 subgrupos |
| Tributação: ST da origem, código pelo regime | a origem tem CST, mas só em CSOSN (`IMPOSTOS_VARIACOES`: 102, 500, 101) — o contrato manda o regime vir do portal | `PRODUTOS.PIS_CST` é NULL nos 3.200; o CST real está no `COD_IMPOSTO` |
| Em aberto = `DATA_RECEBIMENTO` nula **e** saldo > 0 | não há coluna de status nem de saldo; o valor é a segunda trava | das 136, nenhuma tem `VR_BAIXA` — a trava não corta nada aqui, mas é a armadilha de outros sistemas |
| Balcão fora: `COD_PESSOA = 2` "VENDA A CONSUMIDOR" | contrato, seção 5 | 0 dos 136 títulos em aberto são dele |
| Comparação de balcão por nome inteiro | a base tem "CONDOMINIO ALTO DA BOA VISTA", que um `contains("A VISTA")` derrubaria | consulta direta |
| Texto lido em **OCTETS** | a base tem byte que o Firebird recusa transliterar (ISC 335544565) | a medição bateu nisso contando `NOME_FANTASIA` |
| Documento só com 11 ou 14 dígitos | 21 pessoas têm 1, 2, 10 ou 13 dígitos — não é documento | distribuição de tamanho |
| Complemento vai junto do ponto de referência | nem cliente nem fornecedor têm coluna de complemento no LC | `banco_novo.sql` |

## Resultado real contra a base do cliente

Rodado pelo caminho de verdade: cópia do `.FDB` → Firebird 2.5 próprio na porta 3055 →
JDBC → os 11 steps → H2 `lc_sistemas` montado do `banco_novo.sql`. Regime SIMPLES.

| step | inseridos | ignorados | erros |
|---|---|---|---|
| CategoriaStep | 84 | 0 | 0 |
| UnidadeStep | 3 (as outras 5 já são seed) | 0 | 0 |
| NcmStep | 45 | 0 | 0 |
| CestStep | 4 | 0 | 0 |
| FornecedorStep | 7 | 0 | 0 |
| **ProdutoStep** | **3.910** | 67 (grade inativa) | 0 |
| ClienteStep | 986 | 9 (1 balcão + 8 sem nome nenhum) | 0 |
| **ReceberStep** | **136** | 0 | 0 |
| GrupoTributacaoStep | 54 | 0 | 0 |

- **Receber: R$ 131.321,40** em 136 títulos de 49 clientes, vencendo de 2020-10-11 a
  2024-10-05. Bate exatamente com a medição.
- Produto: 0 sem `id_cst`, `id_ncm`, `id_cest`, `id_unidade` ou `id_categoria`; CSOSN 500
  com CFOP 355 em 3.895 e CSOSN 102 com CFOP 289 em 15; 2.320 com a grade no nome;
  `pode_fracionado = 'S'` nos 3.910; 1.739 com estoque positivo (soma 135.012) e **0
  negativos** (o `AjusteGeralStep` zera); 3.907 com preço de venda.
- **Códigos:** 512 ficam com código de barras (GTIN válido), 3.460 com referência e
  **2.790 ganham `codigo`** — é o `AjusteGeralStep` que promove para `codigo` o "código de
  barras" que não é GTIN válido, e aqui ele cabe porque o `codigo` sai vazio da migração.
  **302 produtos (7,7%) chegam sem código, sem barras e sem referência.**
- Cliente: 102 com telefone, 848 com documento, 949 com CEP; 982 com cidade resolvida pelo
  IBGE (823 em Botucatu, que é a cidade `id = 3528` do LC) e 4 na cidade padrão do portal.

## Portão

| verificação | resultado |
|---|---|
| `build.bat` | verde |
| `run-tests.bat` | 603 ok, **0 falhas**, 15 pulados (dependem de Docker). `GigatronRegrasTest` 10/10 |
| os 25 smokes | 25/25 com exit 0 |
| `tools/validar_colunas.ps1` | exit 1 com **48 linhas — a baseline conhecida do contrato**, nenhuma do GIGATRON |
| `npx tsc --noEmit` | limpo |
| `npx next build` | 21/21 páginas |
| os 4 `.mjs` do portal | TESTE OK nos quatro |

## Pendências e bloqueios

- **302 produtos sem código nenhum** (nem `codigo`, nem barras, nem referência). É
  consequência direta de não importar o `COD_PRODUTO`, como o operador pediu. Se ele
  preferir, usar o `COD_PRODUTO` como `codigo` nesses casos é uma linha no
  `GigatronProdutoStep`.
- **O estoque não foi conferido com o operador.** Vem de `PRODUTOS_SALDOS.ESTOQUE`, que é
  a tabela de saldo do próprio sistema. O kardex `PRODUTOS_ESTOQUE` **não reconcilia** com
  ela (852 de 4.195 pares divergem na convenção mais provável de `FLAG_TIPO`), e o sinal do
  `FLAG_TIPO` não está documentado no banco — por isso o saldo veio da tabela de saldo, não
  do kardex.
- `TIPO_FATURA` (`VE`, `CF`, `1`, `2`), `PESSOAS.TIPO_CLASSIFICACAO` (0/1) e
  `FATURAS_RECEBER_PARCELAS_BX.TIPO_BAIXA` não têm dicionário no banco. Nenhum é usado no
  mapeamento, mas se um dia precisarem, é pergunta para o setor.
- Os 4 produtos sem linha em `PRODUTOS_GRADE` não entram (não têm par, nem preço, nem
  custo). 1 par ficou sem unidade e caiu no `UN` padrão; 3 ficaram sem saldo e entraram
  com estoque 0.
- O script antigo do setor escrevia `historico = "MIGRACAO GESTOR FLEX"` nos títulos — nome
  de outro sistema, copiado junto. Aqui está `MIGRACAO GIGATRON`.

## PRÓXIMA AÇÃO EXATA

Nenhuma pendente de código. Quando aparecer outra base de GIGATRON, conferir primeiro se
`IMPOSTOS_VARIACOES` continua trazendo CSOSN e se o `COD_MUNIC` das pessoas é IBGE.

## Último ponto seguro

Nada commitado ainda; alterações em `syspdv/gigatron/**`, `FabricaMigracao.java`,
`test/.../gigatron/**`, `portal/src/lib/catalogoSistemas.ts`,
`portal/src/lib/sistemasCatalogados.ts`, `docs/CATALOGO_STEPS.md` e este arquivo.
`882a41a` é o HEAD (deploy do SS RESTRO).
