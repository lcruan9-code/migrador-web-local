---
name: reference_syson
description: "Sistema SYSON PDV (dump MySQL, schema `banco`): código do produto é o EAN, tributação por regime (CTS zerada), receber = venda a prazo com saldo"
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-30T12:21:47.468Z
---

Sistema **SYSON PDV** no worker-java (`br.com.lcsistemas.syspdv.syson`), chave `sysonpdv`,
origem `mysqldump` — o dump já traz `CREATE DATABASE \`banco\`` + `USE \`banco\``, então o
schema restaurado se chama **sempre `banco`**, seja qual for o cliente.

O que a base de referência (4.973 produtos, 694 clientes, 15.557 vendas) ensinou:

- **`cadproduto.id` é o código de barras** (decimal(15,0) com o EAN), mas não em todos: 44
  produtos têm código de 2 dígitos, que é numeração interna. Só vira `codigo_barras` com 8 a
  15 dígitos; o `codigo` do LC recebe sempre.
- **unidade, grupo, subgrupo e marca são texto dentro do produto**, e o valor mais comum é o
  preenchimento automático do PDV (`PADRAO`/`PADRÃO`) — esses não viram cadastro. A unidade
  aceita lixo: um produto tinha o próprio EAN gravado ali (corte em 9 caracteres).
- Categoria tem **duas fontes**: a tabela `categorias` (ligada por `cadproduto.idcategoria`) e
  o texto `cadproduto.grupo`.
- **A coluna `CTS` (CST) vem `'0'` em todos os produtos** → tributação pelo regime do portal,
  ver [[reference_tributacao_regime]].
- **Datas são varchar em dois formatos**: `dd/MM/yyyy` no cadastro (`datacadastro`,
  `aprazo.dataVenda`) e `yyyy-MM-dd` na venda (`venda.data_venda`).
- **Receber = venda a prazo com saldo**: `venda` ⋈ `aprazo` com FormaPagamento 'A PRAZO',
  status ABERTA/VENCIDA, `vencimento IS NULL`, `restante > 0`, `TipoCartao IS NULL`,
  `TipoPagamento = 'APRAZO'` e `ForaDeUso <> 'SIM'` (conferido em Java, não no SQL, por causa
  do acento do `NÃO` em dump latin1/utf8). Na referência: 644 títulos, R$ 83.899,21, 325
  clientes. **O vencimento é a data da venda + `PrazoDias`** — o script do setor copiava a data
  da venda, o que fazia todo o fiado nascer vencido.
- `contapagar` existe no schema mas chegou vazia: **sem contas a pagar** (bloqueado no portal).
- Cidade não tem IBGE: é nome digitado (+ UF só no cliente), resolvido por
  `SysonCidadeResolver` contra `lc_sistemas.cidades`; nome ambíguo sem UF cai no padrão da tela.

Entrou em produção em 30/09/2026 (commit `037e5df`), saindo de `sistemasCatalogados` (estava
como `sysonpdv`, 16 migrações). Ainda **sem teste real pelo portal** — ver
[[project_migrador_fila_testes]].

**Vazio não é nulo no `aprazo` (out/2026, 2º cliente).** O script do setor escreve `TipoCartao IS NULL` e `vencimento IS NULL`, mas o SYSON grava essas colunas ora como `NULL`, ora como **string vazia**, conforme a versão que gravou a venda. No segundo cliente o `TipoCartao` veio `''` em **1.373 das 1.385** linhas do `aprazo`: o `IS NULL` puro derrubava **326 dos 331** títulos em aberto (R$ 11.403,84) e a migração voltava "concluída" com 5 títulos, sem erro nenhum. `SysonReceberStep` usa `TRIM(IFNULL(x,'')) = ''` nas duas. Cartão de verdade não é afetado: `CREDITO`/`DEBITO`/`OUTROS` só aparecem com `TipoPagamento` `CARTÃO` ou `PIX`, nunca `APRAZO`. Mesma armadilha de [[feedback_ie_indicador_vazio]] — **num filtro sobre coluna de texto da origem, nunca `IS NULL` sozinho**.

**Os dois clientes de referência, para comparar:** o 1º (`BBackup_Dia30.sql`) deu 646 títulos / R$ 83.972,51 / 327 clientes; o 2º (`banco.sql`, 88 tabelas, 2.541 vendas) deu **320 títulos / R$ 11.248,56 / 74 clientes**, 1.662 produtos e 170 clientes, com 11 títulos ignorados (10 `ForaDeUso='SIM'` e 1 sem cliente no cadastro). O 2º não tem NCM nenhum (NcmStep insere 0).
