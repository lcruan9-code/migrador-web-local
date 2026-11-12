# R3 SOFTWARE / R3 NUCLEO — motor white-label em PostgreSQL — estado

- **Objetivo:** a migração do R3 falhou na 1ª tentativa ("is not a valid database"). O arquivo
  é PostgreSQL e o worker tentou abrir como Firebird. Fazer o motor white-label funcionar
  também em Postgres.
- **Origem:** `1794428673314-copia de segurança.backup`, 16,5 MB, **pg_dump custom (PGDMP)**,
  servidor **PostgreSQL 8.4.22**, banco `C3_NUCLEO`, schema `public`, 239 tabelas.
  Cópia de trabalho em `C:\tmp\r3prova\r3.backup` (original em `C:\Users\ruanl\Downloads`).
- **Escopo confirmado pelo operador (log do job que falhou):** PRODUTO, UNIDADE, CATEGORIA,
  SUBCATEGORIA, FABRICANTE, CST, NCM, CEST, GRUPO_TRIBUTACAO, FORNECEDORES, CLIENTE.
  UF=BA, Cidade=FEIRA DE SANTANA, Regime=SIMPLES.
- **Etapa atual:** **entregue e provado contra a base real em 12/11/2026.**
- **Atualizado:** 12/11/2026

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| R3 **é** o padrão white-label `cXXXXXX`, só que em Postgres | o dump tem C000007/C000017/C000025/C000049 com as colunas de sempre (CODIGO, CODBARRA, PRODUTO, UNIDADE, CODGRUPO…) | `CREATE TABLE "C000025"` lido do TOC do backup |
| tipo de origem = `postgres` no `RegistroSistemas` | sem entrada, o default é `firebird` e o worker nem chama o restore | foi a causa da falha: ISC 335544323 |
| a origem exige **identificador entre aspas** | o DDL veio citado em maiúscula; sem aspas o Postgres rebaixa p/ minúscula e responde *relation "c000025" does not exist* | `CREATE TABLE "C000025" ("CODIGO" character varying(6), …)` |
| modo com aspas é **descoberto**, não configurado | não mexer no caminho das 28 marcas Firebird, que respondem ao teste sem aspas | `EsquemaWhitelabel.precisaDeAspas` tenta sem aspas primeiro |
| piso da imagem Docker = `postgres:9.1` | `postgres:8.4` e `postgres:9.0` **não existem** no Docker Hub (`docker manifest inspect` erra) | conferido 11/11/2026; a 9.1 restaurou o dump 8.4 com 1 erro inócuo (`language "plpgsql" already exists`) |
| saldo do receber = `VALOR_ATUAL` com `SITUACAO=1` | é o que o motor já faz, e bate com a medição | 378 títulos com VALOR_ATUAL>0 de 379 com SITUACAO=1 |
| tributação pelo regime do portal | contrato §5; o motor já ramifica A/B | a base tem `CST='000'` e `CSOSN='102'` em 1.760 produtos — encaixa direto |

## Números medidos na origem

| entidade | tabela | origem | esperado no destino |
|---|---|---|---|
| cliente | C000007 | 50 | 50 |
| fornecedor | C000009 | 104 | 104 |
| categoria (grupo) | C000017 | 16 | 16 |
| subcategoria | C000018 | 9 | 9 |
| fabricante (marca) | C000019 | **0** | 0 — step pulado com a razão no log |
| produto | C000025 | 3.523 | 3.523 |
| estoque | C000100 | 3.558 | — |
| contas a pagar | C000046 | 1.327 (120 em aberto, SITUACAO=1) | **120 · R$ 425.678,72** |
| contas a receber | C000049 | 2.966 (379 em aberto) | **378 · R$ 97.022,58** |

Detalhes do produto: 813 com código de barras (806 distintos), `CODALIQUOTA` **100% NULL**
(não é por aí que vem a tributação), `CST`/`CSOSN` preenchidos em 1.760, `NCM`/`CFOP`/`CEST`
vazios em todas as linhas.

Receber: 89 dos 379 abertos têm `CODCLIENTE` que não existe no C000007 (R$ 13.641,60) — o
motor já joga esses no cliente de fallback quando o título está aberto.

## Arquivos criados/alterados (NÃO COMMITADOS)

- `syspdv/config/RegistroSistemas.java` — registra `r3software` e `bemasoft` como postgres.
- `syspdv/postgres/DetectorPostgres.java` — piso `TAG_MAIS_ANTIGA = "9.1"`.
- `syspdv/whitelabel/EsquemaWhitelabel.java` — descobre o modo com aspas; `tabela()` e
  `coluna()` citam o identificador; guarda a grafia real das colunas.
- `syspdv/whitelabel/step/Wl*.java` (11 arquivos) — o `FROM` passa por `esq.tabela(...)`;
  `WlNcmStep` passa a citar também a coluna.
- `test/.../whitelabel/EsquemaWhitelabelCitacaoTest.java` — **novo**, 5 testes, exercita as
  duas convenções contra um banco de verdade (H2 em `MODE=PostgreSQL` e no modo padrão).

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 11/11/2026 |
| `run-tests.bat` | **794 testes, 0 falhas** (+5 do teste novo) | 11/11/2026 |
| `validar_colunas.ps1` | baseline de sempre: 238 tabelas, 721 INSERTs, 39 problemas, todos em `syspdv/gerado/` | 11/11/2026 |
| `WhitelabelSmoke` | SMOKE OK | 11/11/2026 |
| portal (`tsc` / `next build`) | não rodado — o portal não foi tocado por esta tarefa | — |
| **prova contra a base real** | **OK — 14 steps, 0 erros** | 12/11/2026 |

> O `run-tests.bat` mostra 805 testes na última rodada, mas isso já inclui os commits
> `760aa80` e `b6198d2` do importador de Excel, que são outra tarefa.

## Prova contra a base real (12/11/2026)

Migração completa pelo caminho de produção (worker na porta 8099, para não encostar no de
produção na 8080), base `C:\tmp\r3prova\r3.backup`, UF=BA, regime SIMPLES.
**14 steps, 0 erros.** O container Postgres foi removido pelo próprio worker no fim.

As três correções aparecem no log, nesta ordem:

```
[Postgres] Versão do backup: 8.4.22 → imagem postgres:9.1
[Postgres] ✅ Restore concluído.
[Whitelabel] R3 Software / R3 Nucleo Whitelabel — tabelas encontradas:
            C000007, C000009, C000017, C000018, C000019, C000025, C000046, C000049, C000100
```

As **nove** tabelas foram encontradas. Antes da citação de identificador, a sondagem não
acharia nenhuma e a migração terminaria verde e vazia.

| entidade | medido na origem | migrado | confere |
|---|---|---|---|
| produto | 3.523 | **3.523** | ✓ |
| cliente | 50 | **50** | ✓ |
| fornecedor | 104 | **104** | ✓ |
| categoria | 16 linhas, **4 com nome vazio** | **12** | ✓ |
| subcategoria | 9 | **9** | ✓ |
| fabricante | 0 (C000019 vazia) | **0** | ✓ |
| NCM | — | 111 | — |
| unidade | — | 12 (3 ignoradas) | — |
| **receber em aberto** (`CA`) | 378 · R$ 97.022,58 | **378 · R$ 97.022,58** | ✓ |
| **pagar em aberto** (`CA`) | 120 · R$ 425.678,72 | **120 · R$ 425.678,72** | ✓ |

As 4 categorias que não migraram são os códigos 000018, 000020, 000023 e 000024, todas com
`GRUPO` vazio na origem — conferido linha a linha num container à parte. O step descarta
nome vazio de propósito.

**Títulos já baixados entram como histórico, não como cobrança.** Além dos abertos, o motor
traz 2.320 do receber (`CR`, R$ 848.990,91) e 1.206 do pagar (`CP`, R$ 5.163.783,91), todos
marcados como baixados. Ou seja, o saldo devido que aparece para o lojista é só o `CA`, que
bate no centavo com o relatório da origem. Continua valendo a pergunta ao setor de **se** o
histórico deve vir, mas não é cobrança inventada — e é o mesmo comportamento das 28 marcas
Firebird que já estão em produção.

## Pendências e bloqueios

- **`bemasoft` entra sem prova.** Está registrada como postgres porque o catálogo do portal
  diz isso e porque hoje ela falha do mesmo jeito que o R3 falhava — mas não há backup dela
  em mãos. Limitação registrada de propósito.
- **O motor white-label migra título JÁ BAIXADO** (`paga = valor_pago > 0 && situacao == 2`,
  no `WlReceberStep`). O `CONTRATO_MIGRACAO.md` §5 diz "nunca migre título já baixado — vira
  cobrança inventada", mas a prova real mostrou que **não vira**: o baixado entra com status
  `CR`/`CP` e só o `CA` conta como saldo devido. São 2.320 no receber e 1.206 no pagar.
  Comportamento antigo, valendo para as 28 marcas já em produção — **não mexi**. O que falta
  é a decisão do setor sobre **querer ou não** esse histórico, não um conserto.
- `C000034` (123 linhas, 122 marcadas CLIENTE, sem interseção de código com o C000007) e a
  tabela minúscula `fornec` (113 linhas, com endereço e telefone) existem e **não** são lidas
  pelo motor. Pelo padrão `cXXXXXX`, cliente é o C000007. Vale confirmar com o cliente se os
  50 do C000007 são mesmo a base de clientes dele.
- 3 marcas do `MarcaWhitelabel` não estão no catálogo do portal: `maissimples`, `martesys`,
  `sige`. Não investigado.

## PRÓXIMA AÇÃO EXATA

Nada pendente desta tarefa. Rodar a migração do R3 pelo portal, para o cliente, quando o
setor pedir — o sistema já aparece na tela e o worker de produção já tem o código.

Para repetir a prova: subir o worker do sandbox na porta 8099 (`PORT=8099 java -cp
"bin;lib/*" br.com.lcsistemas.syspdv.AppWorker`, a partir de `worker-java/`) e postar em
`/api/processar` com `sistema=r3software`, `uf=BA`, `cidade=FEIRA DE SANTANA`,
`regime=SIMPLES` e o arquivo. O status é `GET /api/status/<jobId>` — **segmento de caminho,
não query string** — e os logs vêm na chave `logs`.

## Último ponto seguro

Commit da entrega do R3 (ver `git log`). Antes dele: `b6198d2` (importador de Excel, outra
tarefa).
