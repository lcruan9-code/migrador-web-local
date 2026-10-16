---
name: feedback_ie_indicador_vazio
description: Campo de cadastro vazio não é o mesmo que NULL — o ajuste do migrador tratava só NULL e o suporte corrigia ie_indicador à mão
metadata:
  node_type: memory
  type: feedback
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-10-05T14:04:09.529Z
---

No LC, `cliente.ie_indicador` em branco faz o **LC Web recusar a venda**. O ajuste pós-migração
só tratava `IS NULL`, e há origem que copia o indicador da origem como vem e grava a **string
vazia** (o `IND_IE` do ACMIL é assim) — então o suporte vinha rodando
`update cliente set ie_indicador = 9 where ie_indicador = ''` à mão em cada base testada.

**Why:** num campo de cadastro legado, "vazio" e NULL são o mesmo estado — quem preencheu não
informou nada. Tratar só NULL deixa passar metade dos casos, e o erro só aparece no cliente
usando o sistema, não na migração.

**How to apply:** em ajuste/saneamento, a condição é sempre `IS NULL OR TRIM(campo) = ''`
(e `isNullOrEmpty`, não `isNull`, no lado Java). A regra do indicador virou
`StepBase.indicadorIe` (commit `e6d0eb2`, 05/10/2026), usada pelas três cópias do ajuste
(`AjusteGeralStep`, `step/ajuste/AjusteClienteStep`, `excel/.../ExcelAjusteGeralStep`):
PJ com IE → `1`, vazio/nulo → `9`, e o que a origem informou (ex.: `2` = isento) é respeitado.
A ordem importa: a versão anterior transformava NULL em `9` **antes** de olhar o tipo, e um
contribuinte com inscrição estadual acabava marcado como não contribuinte.

O script do setor (`C:\Users\ruanl\Documents\SCRIPT\AJUTES 3.2.1.sql`) foi corrigido do mesmo
jeito — ver [[reference_migrador_ambientes]] para o que roda onde.
