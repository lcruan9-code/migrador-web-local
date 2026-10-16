---
name: reference_jc_sistemas
description: Sistema JC SISTEMAS (SQL Server, banco Agenda): o schema muda por cliente — NCM/CEST/CST em colunas de nome enganoso na versão antiga, nomeadas na nova; U+FFFD no texto derruba a linha
metadata:
  type: reference
---

# JC SISTEMAS — SQL Server (banco `Agenda`, schema dbo)

**O schema muda de cliente para cliente, e isso derruba a migração inteira.** Há pelo menos duas versões do cadastro `dbo.Produtos`:

| informação | versão antiga | versão nova |
|---|---|---|
| NCM | `PROPRZCON` | `NCM` |
| CEST | `FREQCOMP` | `CEST` |
| CST/CSOSN | `DARF` | `CSOSN` **e** `CST` (+ `CFOP`, `ORIGEM`, `ALIQICMS`, `TIPOTRIB`) |
| fabricante | `CODLAB` | `MARCA` |
| data de cadastro | `DTREACOM` | `DATAENTRADA` / `DATAALTERACAO` |
| preço de promoção | `PROMOCAO` | **não existe** |

Nenhum cliente tem as duas. Pedir a coluna errada é `Invalid column name` e o job morre no meio (out/2026: morreu no 4º de 13 steps, com produto, cliente e contas por migrar). Solução: `JcUtil.proj(cols, alias, candidatas...)` monta o SELECT a partir de `StepBase.probeColumns`, com **alias fixo** e `CAST(NULL AS VARCHAR(50))` para o que falta — nome antigo primeiro, que é o que o script do setor validou. Mesma ideia do `colExpr` do DIGISAT.

**Tributação quando há CSOSN e CST juntos:** os dois são float e os dois vêm preenchidos, mas um deles com **zero**, que ali quer dizer "não é esta a tabela". `JcUtil.darf()` corta a parte decimal e os zeros à esquerda, então zero vira vazio e basta pegar o primeiro que sobrar (DARF → CSOSN → CST). Dali em diante é a escada de regime de sempre (`resolverSimples`/`resolverNormal`). Conferido contra a coluna `CFOP` da origem no cliente do MA: 3.066 produtos em ST pela regra, 2.972 em 5405 + 95 em 5403 na origem.

**U+FFFD custa o cadastro inteiro.** As colunas de texto do JC são `nvarchar` e guardam o **caractere de substituição** onde o acento já se perdeu dentro do próprio JC — os bytes no banco são literalmente `FD FF` (UTF-16LE de U+FFFD), nada a recuperar. As colunas de texto do LC são **latin1**, e o MySQL responde `Incorrect string value` e **recusa a linha**: 29 clientes perdidos por um caractere no nome, no endereço ou no bairro. `JcUtil.txt()` agora passa por `latin1()`, que descarta tudo acima de U+00FF (acento português cabe; o losango não). Mesma regra de [[feedback_saneamento_tamanho_campo]]: ajusta o valor, nunca rejeita o registro.

**Tabelas da origem (iguais nas duas versões):** `Produtos`, `Grupos` (CODGRU/DESCGRU → categoria), `Marca` (Codigo/Descricao → fabricante), `CadCli` (C1..C35; `C18='Fornecedor'` separa fornecedor de cliente), `CadContas` (D1..D15; `D5` = 'RECEBER'/'PAGAR'). Códigos de ligação vêm com zero à esquerda inconsistente (`001` x `0001`), então nem todo produto acha fornecedor.

**Banco de referência (cliente do MA, Simples, backup de 579 MB):** 21.719 produtos, 678 clientes, 59 fornecedores, 750 NCMs, 381 CESTs, 25 categorias, 24 unidades, 498 contas a receber (R$ 74.752,04), 2.491 grupos de tributação, contas a pagar **zero**. `Marca` e `Fabricante` têm 1 registro cada — fabricante é quase decorativo aqui.

Relacionado: [[reference_digisat_mongo]] [[reference_tributacao_regime]] [[feedback_isolamento_sistemas]] [[reference_migrador_repo_ativo]]
