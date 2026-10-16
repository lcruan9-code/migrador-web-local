---
name: feedback_consumidor_final
description: "Migração worker — não migrar o cliente genérico \"CONSUMIDOR FINAL\" (balcão); usa o cliente padrão do LC"
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

Em migrações (worker-java), o cliente genérico **"CONSUMIDOR FINAL"** (venda de balcão) NÃO deve ser migrado — o `lc_sistemas` já tem cliente padrão (id 1/2) para isso. Consequência: as **contas a receber** atreladas a ele também não migram (ele fica fora do `mapaCliente` → o ReceberStep ignora quem não está no mapa).

**Por quê:** confirmado contra a migração **manual** (gabarito) do PRODO / R Damacena Santos (jul/2026). O `.fdb` tinha só 1 pessoa CLI='S' = "CONSUMIDOR FINAL" e 1 `CRECEBER` (venda 42, cartão, R$ 7.603,80) atrelado a ele. O manual EXCLUIU o consumidor final (cliente=0 migrado, receber=0); o worker seguia o script literal (`WHERE CLI='S'`) e o incluía indevidamente (cliente +1, receber=1). "não veio o contas a receber" era, na verdade, o worker trazendo 1 a MAIS que o gabarito.

**Como aplicar:** no ClienteStep, após montar o nome, `String n = nome.toUpperCase(); if (n.contains("CONSUMIDOR FINAL") || n.equals("CONSUMIDOR")) { contarIgnorados(ctx,1); continue; }`. Aplicado no `ProdoClienteStep`. Avaliar estender aos demais sistemas se o gabarito manual deles também excluir o consumidor final.

**Técnica de diagnóstico usada:** isql embedded do FB bundled p/ ler o `.fdb` + comparar contagem de tuplas por tabela entre o `.sql` do worker e o `.sql` manual (ver [[project_migrador_web]]). Ver [[skill_migrador]].
