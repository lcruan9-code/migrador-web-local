---
name: bug-remap-sem-mapa
description: Migração abortava (erro 1243) quando o dump de origem não trazia uma tabela-pai; sintoma era "rodou mas não alterou nada"
metadata:
  type: project
---

Bug encontrado em 2026-08-25 no `MergeScriptBuilder.remapFkSeExistir`, reproduzido com a origem
`MIGRAÇÃO - EXCEL - EXCEL - WS DISTRIBUIDORA` (dump sem as tabelas `fornecedor` e `cliente`).

**Mecanismo:** quando a tabela-pai não vem no dump, o `_map_<pai>` não é criado, mas o remap da FK
do filho era tentado igual. O `PREPARE` falhava com **1146** (engolido como aviso por `exec()`,
que ignora 1146/1064) e o `EXECUTE` seguinte estourava com **1243 — Unknown prepared statement
handler**, que NÃO é engolido → abortava toda a migração na FASE 3.

**Sintoma percebido pelo usuário:** "diz que rodou mas não alterou nada no banco". Como a falha
ocorre antes das FASES 4-5, nenhum produto/cliente/financeiro é inserido; só os lookups entram
(já commitados por DDL implícito), então o banco parece intocado.

**Correção:** guarda no início de `remapFkSeExistir` — se `tabelaExisteNoStaging(mapTable)` for
falso, registra aviso ("Remap de 'X.y' pulado — mapa '_map_z' inexistente") e retorna. Protege
todos os remaps (produto→lookups/fornecedor, estoque/ajuste→produto, receber→cliente,
pagar→fornecedor, grupotributacao→ncm/cest/cst). Teste de regressão:
`remap_ePuladoQuandoMapaNaoExiste_semAbortarMigracao`.

**Efeito medido (WS DISTRIBUIDORA):** antes FALHA com 0 produtos; depois SUCESSO com 581 produtos
e 159 estoquesaldo. Bateria de 18 origens reais: 17/18 antes → 18/18 depois.

Ver também [[reforma-tributaria-ibs-cbs]] para o alinhamento do banco v321.
