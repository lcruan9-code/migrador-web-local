---
name: reference_meu_erp_online
description: "Sistema MEU ERP Online (planilha): relatório com logo + 2 linhas de título, contraparte \"cod - nome\" numa coluna só e linha de total no fim"
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-10-05T11:43:47.229Z
---

Sistema **MEU ERP Online** (`meuerponline`) — origem **planilha**, no mesmo pipeline do
[[reference_excel_importer]] (portal lê com SheetJS → JSON → steps `excel` do worker). Entrou em
produção em 05/10/2026 (commit `a85b660`), saindo do catálogo de não-mapeados.

São 5 relatórios (.xlsx), um por entidade: mercadorias, clientes, fornecedores, contas a receber
e contas a pagar. O que o formato dele ensinou — e que agora vale para **qualquer** planilha:

- **O relatório não começa no cabeçalho**: abre com o logo da loja (imagem ancorada em A1) e
  duas linhas mescladas de título ("CADASTROS DE CLIENTES / Emitido por Meu ERP Online…" e os
  filtros); o cabeçalho real é a 3ª linha. `acharCabecalho` (em `portal/src/lib/planilha.ts`)
  acha a primeira das 10 primeiras linhas com ao menos metade das colunas da linha mais cheia.
- **A contraparte das contas vem numa coluna só**: `Cliente/Fornecedor = "7768 - FULANO"`.
  Separada em código + nome; sem isso nenhum título acha o cadastro.
- **A última linha é o TOTAL** (tem valor, não tem contraparte) — descartada, senão entra um
  título fantasma com a soma de todos.
- `Código` é o número do título (`18-6-1`), **nunca** o código do fornecedor; o que entra no LC
  é o saldo (`Pend R$`), não `Base R$` nem `Pago R$`.
- Data de célula vira ISO no portal: `String(new Date())` viraria "Mon Dec 05 2026 …".
- Cliente não tem telefone nem e-mail nesse relatório; CPF em 8.480 dos 8.503.

Feature que nasceu aqui e serve a todos: **fornecedor e contas a pagar na importação por
planilha** (`ExcelFornecedorStep` / `ExcelPagarStep`). Fornecedor que só existe no contas a
pagar é criado na hora — 18 das 37 contrapartes (bancos, impostos, adiantamentos) não estão no
cadastro —, mesma regra que já valia para o cliente do contas a receber.

Números da base de referência (02/10/2026): 4.416 produtos (3.699 com código de barras, NCM em
todos, CST vazio → tributação pelo regime), 8.503 clientes (o CONSUMIDOR FINAL não migra),
57 fornecedores, 31 títulos a receber (R$ 1.506,97) e 411 a pagar (R$ 826.342,73). O estoque
soma 7.027 na planilha e 7.672 no LC: o AjusteGeral zera os 190 produtos com saldo negativo.

Regressão: `node portal/scripts/teste-planilha.mjs` (monta a planilha no formato dele, sem
binário no repo) e `ExcelPagarRegrasTest` no worker.

**Sistema novo precisa de registro nos DOIS lados.** Pôr só no catálogo do portal faz o worker
cair no default (Firebird) e abortar com "file PLANILHA.JSON is not a valid database" — depois
do cliente já ter subido o arquivo. Todo sistema cujo grupo não é firebird precisa de
`MAP.put` em `RegistroSistemas.java` **e** do `if` na `FabricaMigracao.java`. A guarda é
`node portal/scripts/teste-sistemas-registrados.mjs`, que compara as duas listas (deixou
`bemasoft` e `r3software` como PENDENTES conhecidas).

