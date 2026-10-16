---
name: reference_mysqldump_caixa_windows
description: Dump MySQL vindo de Windows aborta o restore no container Linux por causa de maiúscula em nome de tabela — corrigido com --lower-case-table-names=1
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-28T13:18:09.728Z
---

**Bug real encontrado no Quicksys (28/09/2026) que valia para qualquer dump vindo de Windows.** O `GerenciadorMysqlDump` restaurava o `.sql` num `mysql:5.7` Linux, onde **nome de tabela diferencia maiúscula**. O servidor do cliente é Windows, onde não diferencia — e o dump saía com as duas grafias: uma VIEW referenciando `` `Safqdt`.CCU001 `` enquanto a tabela é `safqdt`.

**O estrago era silencioso:** o `mysql` para na primeira linha com erro, e **tudo que vem depois não carrega**. No teste, `safgpr` e `safcve` ficaram VAZIAS — a migração terminaria "com sucesso", sem categoria nenhuma, e ninguém saberia por quê.

**Correção (commit `22c60c9`):** o container sobe com `--lower-case-table-names=1`, junto do `--sql-mode=NO_ENGINE_SUBSTITUTION` que já existia. É seguro porque o data dir nasce com o container — em MySQL 5.7 a opção só vale quando definida antes da inicialização, que é exatamente o caso. Com o flag, o dump importa inteiro.

**Sintoma a reconhecer:** restore "termina" mas alguma tabela do meio do dump vem com 0 linhas. Confira a contagem de TODAS as tabelas que os steps usam, não só a de produto. Ver [[reference_sti3]] (a infra de mysqldump) e [[project_migrador_web]].
