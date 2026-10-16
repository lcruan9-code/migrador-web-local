---
name: feedback_documento_empresa_multipla
description: "Migração LC entre empresas: campo `documento` de receber/pagar vai como '00' para empresa >= 2"
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 6f322e3f-70bd-45fe-b658-2ebef30b117f
  modified: 2026-09-03T17:30:03.201Z
---

Ao migrar contas a receber/pagar de uma filial para uma empresa `>= 2` no LC, o campo
`documento` **deve ir como `'00'`**. No receber, o número original vai para
`n_documento` (quando vazio); no pagar nada se perde, porque o número da nota já vive
em `numero_nf`.

**Why:** no LC o `documento` guarda o id da VENDA (receber) ou da ENTRADA (pagar) que
originou o título. Como vendas e entradas nunca são migradas entre empresas, qualquer
número herdado passa a apontar para uma venda/entrada REAL de outra empresa — abrir o
título mostra o documento de outro cliente. Medido em produção (MDV COMERCIAL,
2026-09-03): 164 de 164 títulos a receber e 77 de 125 a pagar apontavam para registros
da empresa 1. O script `message (1).txt` do Ruan já fazia isso certo; foi eu quem
preservou o documento original e errou.

**How to apply:** no INSERT do financeiro, `'00'` literal na coluna `documento` sempre
que a empresa de destino for diferente de 1. Conferência: nenhum título de empresa
`>= 2` pode ter `documento` que exista como `venda.id` ou `entrada.id`.

Relacionado: [[reference_unificacao_empresas_lc]], [[feedback_consumidor_final]]
