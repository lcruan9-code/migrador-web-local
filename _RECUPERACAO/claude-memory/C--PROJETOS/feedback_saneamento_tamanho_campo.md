---
name: feedback_saneamento_tamanho_campo
description: "Migração - campo maior que a coluna do LC deve ser AJUSTADO, nunca rejeitar o registro; usar StepBase.prepararInsert"
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 9ddab430-3283-4555-b1ba-2836a0b39a3e
  modified: 2026-09-02T13:11:44.732Z
---

No worker-java, "Value too long for column" (RG de 19 dígitos em VARCHAR(17), e-mail/nome longo)
NÃO pode virar erro que descarta a linha inteira: o cadastro tem que entrar, com o valor ajustado.

**Why:** um campo secundário derrubava o cliente inteiro (job SYSPDV 48215651: 2 clientes perdidos
por causa do RG). Rejeitar o registro é pior do que guardar o campo aparado — e "ignorar" o erro no
log também não serve: o ajuste precisa aparecer.

**How to apply:** trocar `pst = my.prepareStatement(...)` por `pst = prepararInsert(my, ...)`
(StepBase). Isso envolve o PreparedStatement no `SaneadorTamanho`, que lê os tamanhos reais das
colunas do destino e ajusta cada `setString` na escada: espaço duplicado → separadores de
documento → zeros à esquerda (se sobrar só zero, vira vazio) → corte. Cada ajuste sai como WARNING
na 1ª ocorrência e como resumo `Saneamento: N valor(es)...` no fim do step. Smoke:
`br.com.lcsistemas.syspdv.step.SaneadorTamanhoSmoke`. Já aplicado em 220 INSERTs da árvore syspdv;
gdoor e host_hotline têm StepBase próprio e ficaram de fora. Ver [[feedback_isolamento_sistemas]].
