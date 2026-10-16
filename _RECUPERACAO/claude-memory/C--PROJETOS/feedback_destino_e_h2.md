---
name: feedback_destino_e_h2
description: O worker escreve em H2 (modo MySQL), não em MySQL — SQL só-MySQL passa no build e quebra em produção
metadata:
  type: feedback
---

O worker do migrador **não escreve num MySQL**. Ele monta o resultado num **H2 embutido em modo
MySQL** (`MigracaoConfig.setSqlOutputPath` liga isso) e exporta um `.sql`. O MySQL 5.5.38 do LC é
onde o **cliente importa** o arquivo depois — não é o caminho do worker.

Em 15/10/2026 reescrevi o `UPDATE` final do `GrupoTributacaoStep` como
`UPDATE ... JOIN ... SET`, que o MySQL aceita e o H2 recusa:

```
Syntax error in SQL statement "UPDATE lc_sistemas.produto p [*]JOIN TRIBUTACAO t ..."; expected "SET"
```

Derrubou o último passo de **todos** os sistemas em produção.

**Why:** passou no build, em 508 testes e em 21 smokes — **nenhum deles executava o SQL**. E eu
"provei" a mudança contra um MySQL descartável, que era o banco errado. Verde em tudo e quebrado
no cliente.

**How to apply:**
- Ao mexer em SQL de step, rodar a migração pelo **caminho real**: `setSqlOutputPath(...)` ligado,
  com uma base de cliente de verdade. Teste contra MySQL/MariaDB não prova nada aqui.
- SQL que só uma engine aceita precisa de teste que **execute** a string. O
  `GrupoTributacaoH2Test` faz isso: roda a constante real do step contra um H2 em `MODE=MySQL`.
- Desconfiar de sintaxe específica de fornecedor: `UPDATE ... JOIN`, hints, `LIMIT` em subquery.

Ver [[reference_migrador_ambientes]], [[feedback_errorlevel_apagado_por_del]].
