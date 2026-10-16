---
name: reference_unificacao_empresas_lc
description: Unificar bancos LC (matriz + filiais) numa base só — regras de dedup validadas e as 5 armadilhas
metadata: 
  node_type: memory
  type: reference
  originSessionId: 6f322e3f-70bd-45fe-b658-2ebef30b117f
  modified: 2026-09-03T17:30:27.824Z
---

Juntar lojas num único `lc_sistemas`: cadastro (produto/cliente/fornecedor) UNIFICADO na
empresa 1; estoque e financeiro SEPARADOS por empresa. Validado em produção 2026-09-03
(MDV COMERCIAL: banco `empresa` → `lc_sistemas`).

**Chaves de dedup** (desempate sempre `MIN(id)`):
- produto: `codigo_barras` não vazio → `nome` exato → novo
- cliente: `cpf_cnpj` válido (≥11 dígitos, não zerado)
- fornecedor: `cnpj_cpf` válido → fallback `nome`

**As 5 armadilhas** (todas custaram análise; não redescobrir):
1. `id_localestoque` NÃO é igual ao `id_empresa` — ler de `localestoque` pela empresa de
   destino. No caso real, a empresa 2 usava o local **3**; o local 2 era da empresa 1 e
   estava inativo.
2. Documento zerado (`00000000000`) como chave liga clientes distintos. Excluir da chave.
   Balcão (`CLIENTE FINAL`/`SAIDAS`) não migra — ver [[feedback_consumidor_final]].
3. Nome ambíguo (1 nome da filial → N produtos da matriz) exige desempate.
4. Nomes repetidos DENTRO da filial casam no mesmo produto destino → agregar o estoque
   com `SUM` antes de gravar, senão um saldo sobrescreve o outro.
5. `documento` herdado aponta para venda de outra empresa — ver
   [[feedback_documento_empresa_multipla]].

**Estoque:** grava o trio `ajusteestoque` → `estoque` → `estoquesaldo` (natureza 13,
ajuste por correção de divergência, entrada). NUNCA alterar `produto.estoque` da matriz —
a separação por empresa vive em `estoquesaldo` (`id_empresa` + `id_localestoque`).

**Financeiro:** só `status = 'CA'` (título em aberto; `CR`/`CP` são baixados). Excluir
`tipo = 'CC'` no receber e `'PC'` no pagar.

Scripts em `C:\Users\ruanl\Downloads\UNIFICACAO_FILIAL_EMPRESA2.sql` (+ REVERTER e
CORRIGIR_DOCUMENTO). Design da feature no migrador web:
`Ruan/migradorweb-deploy/docs/superpowers/specs/2026-09-03-unificador-multiplas-empresas-design.md`.
Cuidado ao testar: [[feedback_mysql_timeout_producao]].

## 6ª armadilha (achada em 2026-09-05, com os bancos reais da MDV)

Restaurar cada dump num schema próprio **não funciona** só passando o schema na linha
de comando do `mysql`: o dump do LC abre com `CREATE DATABASE IF NOT EXISTS lc_sistemas;
USE lc_sistemas;` e o `USE` sobrepõe o banco default. Matriz e filial caem as duas em
`lc_sistemas` e a segunda sobrescreve a primeira — sem erro. Corrigido cortando as duas
linhas do stream em `GerenciadorMysqlDump.restaurarEm`.

Validação do unificador automático contra a decisão manual: propôs sozinho empresa 2 /
local de estoque 3 (o local 2 chama "FILIAL" mas é da empresa 1 e está inativo — a
armadilha nº 1). Dedup da filial: 1663 por barras + 317 só por nome + 701 novos = 2681,
igual ao total de produtos dela.

**Só existe `/api/unificar/inspecionar`.** A execução (gravar o resultado unificado,
equivalente aos 12 blocos do script manual) ainda não foi implementada.
