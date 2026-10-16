---
name: dedup-clientes-documento
description: Regras de deduplicação de cliente/fornecedor na migração e o que elas consolidam
metadata:
  type: project
---

`MergeScriptBuilder.execClienteFornecedorDinamico()` decide se um cliente da origem é
"o mesmo" de um do destino. Regras atuais (corrigidas em 2026-09-29):

- **Documento normalizado**: `cpf_cnpj`/`cnpj_cpf` sem `.`, `-`, `/` e espaço. Faz
  `123.456.789-00` casar com `12345678900` — antes duplicava. Ver `docNormalizado()`.
- **Documento-marcador não identifica ninguém**: exige `doc + 0 <> 0`. Antes, qualquer
  cliente com `00000000000` casava com o **CLIENTE FINAL (id 1)** do destino e era
  descartado silenciosamente, com os títulos dele indo para o CLIENTE FINAL. Sem
  documento válido, cai em `TRIM(d.nome)<=>TRIM(s.nome)`.
- **Duplicatas dentro do próprio dump** são colapsadas antes do INSERT
  (`JOIN (SELECT MIN(s.id) ... GROUP BY <chave>)`). Antes todas as cópias entravam no
  cadastro, mas o `_map_` apontava só para a primeira — as demais ficavam sem movimento.
- `s.id NOT IN (1,2)` exclui CLIENTE FINAL/SAIDAS da origem (ids de sistema do LC).

**Consequência que o usuário precisa saber:** cadastros distintos com **CNPJ idêntico**
são consolidados num só. Medido em lc_relatorio: 16 grupos / 38 cadastros → 16 clientes.
Nenhuma perda financeira (títulos somam igual), mas nomes de "filiais" desaparecem
(ex.: MEIO A MEIO CONSTRUCAO + DISTRIBUIDORA → um cadastro, R$ 30.313,00 em ambos).
Se for preciso manter separado, a chave teria de incluir o nome.
