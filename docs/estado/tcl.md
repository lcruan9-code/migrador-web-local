# TCL ERP — novo sistema no worker — estado

**Aberto em 18/11/2026.** Origem: dump MySQL do cliente.

## O que é

| | |
|---|---|
| Arquivo | `BANCO.sql` (134 MB), dump SQLyog de **MySQL 5.1** |
| Schema | `tclerp` (o dump traz `CREATE DATABASE` + `USE`) |
| Charset | latin1 |
| Tabelas | 465 |
| Tipo de origem no worker | `mysqldump` (já existe: `GerenciadorMysqlDump`) |
| Script do setor | `G:\...\Script\TCL\3 - SCRIPT NOVO.txt` |
| No catálogo do portal | já existe como `tcl`, status **mapeado** (`sistemasCatalogados.ts:724`) |

Sistema estruturalmente parecido: **PROSYSTEM** (mysqldump, CstCfop por de-para,
receber + pagar). Copiar a ESTRUTURA, nunca o SQL.

## O que o script do setor faz (leitura, ainda sem medição)

| destino | origem |
|---|---|
| unidade | `unidade_produto.sigla` (descricao) / `.descricao` (nome) |
| categoria | `produto_categoria.nome` |
| subcategoria | `produto_sub_grupo` — **o script declara a coluna e não insere nada** |
| ncm | `ncm.codigo` |
| cest | `produto.codigo_cest` (só `length=7`) |
| fabricante | `produto_marca.nome` (exclui 'padrao','Geral','Diversos') |
| fornecedor | `pessoa WHERE fornecedor='S'` |
| cliente | `pessoa WHERE cliente='S'` |
| produto | `produto` + preço (`tabela_preco_produto` 1=varejo, 2=atacado) + custo (`fornecedor_produto`) + estoque (`produto_estoque` empresa 1) |
| receber | `fin_parcela_receber` + `fin_lancamento_receber` |
| pagar | `fin_parcela_pagar` + `fin_lancamento_pagar` |

### Tributação: de-para FLAT por `id_grupo_tributario` (não por regime)

O script grava id_cst/id_cfop fixos por grupo, **sem olhar o regime do portal**:

| grupo | id_cst | id_cfop | icms |
|---|---|---|---|
| 1 | 15 | 289 | 22,5 |
| 2 | 15 | 289 | 12 |
| 3 | 15 | 289 | 27 |
| 4 | 15 | 289 | 33 |
| 5 | 22 | 355 | 0 |
| 6 | 21 | 355 | 0 |

15 = CSOSN 102, 21 = CSOSN 400, 22 = CSOSN 500 — **todos da tabela B (SIMPLES)**. Ou seja,
o script assume SIMPLES. Decidir se ramifica por regime (padrão do worker,
`reference_tributacao_regime`) ou se fica flat como o MODERNIZA.

### Pontos do script que precisam de decisão (não copiar cego)

1. **`limit 1,1` no custo** (`preco_custo`): pega a **SEGUNDA** linha de `fornecedor_produto`,
   não a primeira. Parece engano — medir quantos produtos têm mais de uma linha.
2. **Título ligado por NOME** (`inner join lc_sistemas.cliente c on c.nome = p.nome`): se
   houver nome duplicado, o título vai para o cliente errado. Medir duplicidade.
3. **Telefone só na obs** (`concat('FONE: ',...)`) — contra a regra do projeto: telefone vai
   nos campos próprios (`cliente.telefone`, `fornecedor.fone`).
4. **`pessoa_endereco` com `default 781/18`** (cidade/estado chumbados) — o worker resolve
   por IBGE e cai no default do portal, não num id fixo de outro cliente.
5. **Receber sem filtro de baixa**: `where saldo_receber is not null` traz também o que já
   foi pago? Medir `saldo_receber > 0` vs `IS NOT NULL`.
6. **`parcela` = `concat(numero_parcela,"/",numero_parcela)`** — 3/3 para a parcela 3 de um
   carnê de 5. Conferir se existe total de parcelas no lançamento.
7. **Pagar com `'1/1'` fixo** e `numero_nf` nulo.
8. **`documento` do receber = `id_fin_lancamento_receber`** no campo `n_documento`.

## Medição da origem (18/11/2026, dump restaurado em mysql:5.7)

| tabela | linhas | | tabela | linhas |
|---|---|---|---|---|
| produto | 10.628 | | pessoa | 60 |
| produto_estoque | 10.628 | | pessoa_endereco | 60 |
| tabela_preco_produto | 21.256 | | pessoa_juridica | 49 |
| fornecedor_produto | 12.904 | | pessoa_fisica | 11 |
| ncm | 10.028 | | fornecedor | 42 |
| produto_marca | 366 | | fin_lancamento_receber | 2.803 |
| produto_categoria | 99 | | fin_parcela_receber | 2.803 |
| unidade_produto | 24 | | fin_lancamento_pagar | 4.150 |
| tribut_grupo_tributario | 8 | | fin_parcela_pagar | 8.684 |
| tabela_preco | 2 (1 VAREJO, 2 ATACADO) | | produto_sub_grupo / produto_grupo | 1 / 1 |

### O que a medição derrubou do script

1. **Grupo tributário 7 fica SEM tributação.** O script mapeia os grupos 1 a 6; a base usa
   1, 2, 3, 4, 5 e **7** (`ICMS - NAO TRIBUTADO`, 39 produtos) — e **não usa o 6**. Os 39
   produtos sairiam com `id_cst` e `id_cfop` NULOS.

   | grupo | descrição na origem | produtos | o que o script grava |
   |---|---|---|---|
   | 1 | ICMS - 23% | 7.836 | CSOSN 102 · 22,5% |
   | 2 | ICMS - 12% | 895 | CSOSN 102 · 12% |
   | 3 | ICMS - 25% | 14 | CSOSN 102 · 27% |
   | 4 | ICMS - 30% | 5 | CSOSN 102 · 33% |
   | 5 | ICMS - SUBST. TRIBUTÁRIA | 1.839 | CSOSN 500 · 0% |
   | 7 | ICMS - NAO TRIBUTADO | 39 | **nada** |

   As alíquotas do script também **não batem com as descrições** (23→22,5, 25→27, 30→33).
   Medindo se a origem guarda a alíquota em outro lugar antes de decidir.

2. **`limit 1,1` no custo não faz o que parece.** 8.731 produtos têm **uma só** linha em
   `fornecedor_produto` — para eles `limit 1,1` não devolve nada, e o custo acaba vindo de
   `produto.VALOR_CUSTO`. Só os **1.827** com 2+ linhas pegam o custo do SEGUNDO fornecedor.
   Ou seja, a regra real do script é "o 2º fornecedor quando existir" — quase certamente
   engano.

3. **O receber é quase todo baixado.** 2.803 parcelas, **14** com `saldo_receber` não nulo e
   **13** com saldo > 0, somando **R$ 6.485,11**. A 14ª tem saldo 0 (R$ 75,00 já recebidos) e
   o script a migraria assim mesmo. Total da tabela: R$ 3.927.803,37 — é isso que estaria em
   jogo se o filtro falhasse.

   `ID_FIN_STATUS_PARCELA` **não serve** de marca de baixa: as 13 com saldo > 0 estão todas
   com status 2 (QUITADO) e `VALOR_RECEBIDO` = 0. E 2.800 linhas "quitadas" não têm
   `DATA_ULTIMO_RECEBIMENTO`. **O campo confiável é `SALDO_RECEBER > 0`.**

4. **Nome não serve para ligar o fornecedor ao título.** Entre os 42 fornecedores há **2
   nomes repetidos** (4 linhas): AVACY DISTRIBUIDORA e TECIDOS E ARMARINHOS MIGUEL BARTOLOMEU.
   O script liga por nome. Entre os 13 clientes não há repetido — mas ligar por id é o padrão
   do projeto desde o LSI NS GESTOR.

5. **Balança nunca liga.** `EXPORTA_PARA_BALANCA` = 'N' nos 10.628 produtos e
   `CODIGO_BALANCA` é nulo em todos. O `codigo` do produto sai sempre do `id`.

6. **Telefone.** `pessoa_endereco.FONE` existe (varchar 14) — vai para os campos próprios,
   não só para a obs como o script faz.

### Outros números que importam

- **13 clientes** (`CLIENTE='S'`) e **42 fornecedores** (`FORNECEDOR='S'`), sem interseção.
  Atenção: `CLIENTE` vem **vazio** em 41 linhas (não 'N') — comparar com `= 'S'`, nunca com
  `<> 'N'`.
- **IBGE**: 54 dos 60 endereços com código de 7 dígitos. Os 6 restantes são pessoas-padrão do
  próprio sistema (VENDEDOR PADRÃO, OPERADOR, GERENTE...) com IBGE 123456 e cidade "Cidade".
- **GTIN** preenchido nos 10.628; **21 GTINs repetidos** em 49 linhas.
- **Estoque**: uma linha por produto, só `id_empresa = 1`, somando 175.975,249.
- **Preço**: 10.628 linhas em cada tabela (varejo e atacado) — todo produto tem os dois.
- `tabela_preco` **não tem** coluna `descricao`, e sim `NOME`.
- Produtos: `INATIVO` = 'N' em todos os 10.628 (nenhum inativo).

### O que as rodadas 2 e 3 fecharam

**A alíquota do script está CERTA — e pelo motivo errado.** A origem guarda a regra em
`tribut_grupo_tributario` → `tribut_configura_of_gt` → `tribut_icms_uf`, e é essa última que
tem `ALIQUOTA`, `CSOSN_B`, `CST_B` e `CFOP`, **por UF de destino**. Os 22,5 / 12 / 27 / 33 que o
script chumba estão lá. Quem mente é a DESCRIÇÃO: o grupo rotulado "ICMS - 23%" cobra 22,50.

| grupo | descrição | MA | PI | CSOSN / CST |
|---|---|---|---|---|
| 1 | ICMS - 23% | 22,50 | 12,00 | 102 / 00 |
| 2 | ICMS - 12% | 12,00 | 12,00 | 102 / 00 |
| 3 | ICMS - 25% | 27,00 | — | 102 / 00 |
| 4 | ICMS - 30% | 33,00 | — | 102 / 00 |
| 5 | SUBST. TRIBUTÁRIA | 0 | 0 | 500 / 60 |
| 6 | ISENTO | 0 | — | 300 / 40 |
| 7 | NÃO TRIBUTADO | 0 | — | 400 / 41 |

E aqui aparece o **deslocamento do script**: ele dá ao grupo 6 o CSOSN 400, que é do grupo 7.
O 6 é ISENTO (300). Ler a tabela resolve os dois problemas de uma vez — e dá o regime de
graça, porque a origem já traz `CSOSN_B` e `CST_B` lado a lado.

> Armadilha medida: há uma linha por **operação fiscal**, e a de cupom fiscal vem com
> alíquota **0,00 em todos os grupos**. Filtrar por UF antes de descartar as zeradas deixaria
> o produto com 0% na UF do próprio cliente.

**`ID_FORNECEDOR` do financeiro é `fornecedor.ID`, não `pessoa.ID`** — e este é o achado mais
caro. Os dois joins casam pelos 4.150 lançamentos, porque é número contra número:

| leitura | lançamentos que casam | que são mesmo de fornecedor |
|---|---|---|
| `fornecedor.ID` (correto) | 4.150 | **4.150** |
| `pessoa.ID` (o do script) | 4.150 | **1.119** |

Os outros **3.031** caem em pessoas que não são fornecedor, e **2.594 deles no "VENDEDOR
PADRÃO"**. Como esse não existe no cadastro de fornecedor do LC, o script os descartaria em
silêncio: a migração sairia com **um terço do contas a pagar faltando**, sem erro nenhum no
log. `fornecedor.ID` e `ID_PESSOA` **nunca** coincidem (1→3, 2→8, 3→11...), então não é um
acaso que salve. Mesma coisa no receber: `ID_CLIENTE` é `cliente.ID`.

**O contas a pagar não tem baixa em lugar nenhum.** 8.684 parcelas, todas ABERTO,
`VALOR_PAGO` = 0 em todas, R$ 3.873.522,79, com 4.736 vencidas há mais de dois anos. A tabela
`fin_parcela_pagamento` — onde o pagamento moraria — está **vazia**, enquanto o lado do
receber tem 972 recebimentos gravados. A loja aparentemente nunca usou o módulo de pagar.
Migramos o que a origem afirma e o log avisa o total; confirmar com o cliente é do operador.

**O custo tem três colunas no próprio cadastro**, e nenhuma precisa do `fornecedor_produto`:
`VALOR_COMPRA` (10.558 preenchidos), `CUSTO_MEDIO_LIQUIDO` (10.495) e `VALOR_CUSTO` (10.558).
Cada uma vai para o seu campo. (Amostra do porquê de não usar o fornecedor: produto 32 tem
`VALOR_CUSTO` 22,99 e uma linha de fornecedor com R$ 743,76.)

**O preço de venda NÃO está no cadastro.** `produto.VALOR_VENDA` é 0 ou NULL nos 10.628; o
preço mora só em `tabela_preco_produto` (varejo 10.610 com preço, atacado só **16**). Mesma
coisa no estoque: `produto.QUANTIDADE_ESTOQUE` é NULL nos 10.628, e o estoque real está em
`produto_estoque` — 706 produtos negativos, somando −21.517,231.

**Dos 13 títulos a receber em aberto, 12 são do CONSUMIDOR FINAL.** Sobra **1 título, de
R$ 4.280,90** (MARIA SOARES DOS SANTOS SILVA). Não é defeito: é o que a loja tem fiado em
nome de cliente. Os 12 do balcão somam R$ 2.204,21 e somem junto com o CONSUMIDOR FINAL, como
manda o padrão do projeto.

**`EXCLUIDO` não marca nada** (NULL nos 10.628) e só existe na tabela `produto` — o script não
filtrar essa coluna não traz produto apagado.

**A parcela tem total de verdade.** `QUANTIDADE_PARCELA` existe nos dois lançamentos, mas
diverge da contagem real em 304 casos — então o total sai contando as parcelas gravadas.

## PROVA CONTRA A BASE REAL (18/11/2026)

Dump restaurado em `mysql:5.7`, steps rodados de verdade contra um H2 em modo MySQL, nos dois
regimes. 10.627 produtos inseridos (1 dos 10.628 sai por nome vazio).

| conferência | SIMPLES (MA) | NORMAL (PI) |
|---|---|---|
| produtos com `id_cst` | **10.627 de 10.627** | **10.627 de 10.627** |
| produtos SEM `id_cst` | 0 | 0 |
| tributado | CSOSN 102 · 8.749 | CST 00 · 8.749 |
| substituição tributária | CSOSN 500 · 1.839 · CFOP 355 | CST 60 · 1.839 · CFOP 355 |
| **não tributado (grupo 7)** | **CSOSN 400 · 39** | **CST 41 · 39** |
| alíquota do grupo 1 | 22,50 (MA) | 12,00 (PI) |
| grupos de tributação gerados | **1.218** | — |

A troca de UF muda a alíquota do grupo 1 de 22,50 para 12,00 em dado real — a ramificação por
UF não é teoria.

| | |
|---|---|
| preço de varejo > 0 | 10.609 |
| preço de atacado > 0 | 16 |
| custo > 0 | 10.557 |
| estoque negativo | 706 (soma total 175.965,249) |
| com NCM / CEST / unidade | 10.110 / 2.533 / 10.618 |
| com categoria | **745** — a origem não categoriza 9.883 produtos |
| com fabricante | 1.571 |
| clientes (telefone no campo próprio) | **12 de 12** |
| fornecedores (telefone no campo próprio) | 42, **39** com fone |
| **receber** | **1 título · R$ 4.280,90** (12 do balcão ignorados, R$ 2.204,21) |
| **pagar** | **8.684 títulos · R$ 3.873.522,79**, todos com fornecedor válido |
| parcela | 1/3, 2/3, 3/3 — não mais "3/3" em tudo |

Os 8.684 do pagar casarem com fornecedor válido é a prova de que a leitura por
`fornecedor.ID` está certa: pela leitura do script seriam 1.119.

**Portão:** build OK · **838 testes encontrados, 823 executados, 0 falhas** (10 novos em
`TclTributacaoTest`) · validador no baseline de 39, **nenhum em `Tcl*`** · tsc limpo ·
`next build` OK · 7 scripts do portal passando.

## PRÓXIMA AÇÃO EXATA

Nada pendente no código. Quando a migração real for rodar, **o operador precisa confirmar com
o cliente os R$ 3,87 milhões de contas a pagar** — a origem não tem uma baixa sequer.

## Último ponto seguro

Commit do sistema TCL completo (ver `git log`).
