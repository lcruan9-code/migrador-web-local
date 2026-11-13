# LC DASHBOARD — estado

- **Objetivo:** implementar o sistema `lcdashboard` no worker (hoje está no catálogo do portal
  como **"incompleto"**, então a guarda do portal impede migrar) e entregar a migração do
  cliente `db_23012`.
- **Origem:** `.rar` de 27 KB com **6 arquivos `.sql` separados, um por tabela** —
  `db_23012_{produto,saldoproduto,categoria,subcategoria,fabricante,empresa}.sql`.
  mysqldump 10.13, servidor **MySQL 8.4.8**, host `dashboard.*.sa-east-1.rds.amazonaws.com`,
  banco **`db_23012`** (o nome carrega o código do cliente, não é `lc_dashboard`).
  Cópia de trabalho em `C:\tmp\lcdash\entrada\`.
- **Escopo real:** só **produto + estoque**. A base não tem cliente, fornecedor, receber,
  pagar, NCM, CEST nem CST. É o que o catálogo já dizia.
- **Etapa atual:** **entregue e provado contra a base real em 13/11/2026.**
- **Atualizado:** 13/11/2026

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| origem é `mysqldump` | são dumps mysqldump de verdade, restauráveis num container | cabeçalho `-- MySQL dump 10.13 ... Server version 8.4.8` nos 6 |
| schema do restore tem de ser explícito | **nenhum dos 6 tem `USE` nem `CREATE DATABASE`** | `grep -c "^USE "` = 0 nos 6 arquivos |
| estoque vem de `saldoproduto`, nunca de `produto.estoque` | `produto.estoque` está **zerado nas 645 linhas**; o script do setor faz `set estoque = 0` e depois puxa do saldo | contagem na origem + linhas 107-111 do script |
| categoria/subcategoria/fabricante **não migram** | as três têm **1 linha só, chamada `PADRAO`**, e o script filtra `nome not in ('PADRAO')` | contagem na origem |
| tributação pelo regime do portal | a origem não tem CST/NCM/CEST nenhum | contrato §5 |

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produto | 645 (todos `ativo='1'`) | **645** |
| estoque | 625 linhas em `saldoproduto`, 1 empresa, **soma 6.498 un** | **531 produtos com estoque; 114 com 0** |
| categoria | 1 (`PADRAO`) | 0 — todos no padrão do LC |
| subcategoria | 1 (`PADRAO`) | 0 |
| fabricante | 1 (`PADRAO`) | 0 |
| empresa | 1 (CNPJ 65.055.621/0001-18) | — (não é entidade migrada) |
| código de barras | 115 de 645 preenchidos | 115 |

`produto.id_unidade` é **1 em todas as 645 linhas**, e 1 é `UN` no LC.

**Cuidado com a contagem do estoque.** As 625 linhas de `saldoproduto` NÃO são 625 produtos
com saldo: **531 têm saldo > 0 e 94 têm saldo exatamente 0** (nenhuma negativa). Somando os
20 produtos que não têm linha nenhuma, são **114 produtos com estoque 0** no destino.

## A lacuna que decide a implementação

O `Descompactador.extrair` devolve o **MAIOR** arquivo aceito do `.rar`. Com um dump por
tabela, ele escolheria o `produto.sql` (99 KB) e o `saldoproduto.sql` nunca seria restaurado —
**o estoque inteiro sumiria sem erro nenhum no log**. O `GerenciadorMysqlDump` também restaura
um arquivo só.

Decisão: **opt-in por sistema** (os ~10 sistemas `mysqldump` já existentes não podem mudar de
comportamento), restaurando TODOS os `.sql` da pasta extraída quando o sistema estiver marcado
como "dump partido por tabela".

## Arquivos criados/alterados

- `syspdv/lcdashboard/MigracaoLcDashboard.java` — **novo**, adapter.
- `syspdv/lcdashboard/step/LdCadastroStep.java` — **novo**, base dos três cadastros (têm forma
  idêntica na origem e no destino).
- `syspdv/lcdashboard/step/Ld{Categoria,Subcategoria,Fabricante}Step.java` — **novos**.
- `syspdv/lcdashboard/step/LdProdutoStep.java` — **novo**, produto + estoque do `saldoproduto`.
- `syspdv/config/RegistroSistemas.java` — registra `lcdashboard` e cria o `dumpPorTabela`.
- `syspdv/mysqldump/GerenciadorMysqlDump.java` — `importarIrmaos`, o restore aditivo.
- `syspdv/adaptador/FabricaMigracao.java` — roteia a chave.
- `portal/src/lib/catalogoSistemas.ts` — promove para implementado (arquivo `.rar`/`.zip`).
- `portal/src/lib/sistemasCatalogados.ts` — remove de lá, senão `estaImplementado()` diz NÃO.
- `test/.../lcdashboard/LcDashboardOrigemTest.java` — **novo**, 4 testes.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 13/11/2026 |
| `run-tests.bat` | **809 testes, 0 falhas** (+4) | 13/11/2026 |
| `validar_colunas.ps1` | 725 INSERTs, baseline de 39, todos em `syspdv/gerado/` | 13/11/2026 |
| portal `tsc` / `next build` | OK | 13/11/2026 |
| os 4 `.mjs` do portão | OK | 13/11/2026 |
| **prova contra a base real** | **OK — 7 steps, 0 erros** | 13/11/2026 |

## Prova contra a base real (13/11/2026)

Migração completa pelo caminho de produção (worker na porta 8099, sem encostar no de produção
na 8080), `.rar` do cliente, UF=BA, regime SIMPLES. **7 steps, 0 erros.**

A cadeia que importa, no log:

```
[Descompactador] Arquivo escolhido: db_23012_produto.sql     <- pegou so' o maior
[MysqlDump] Dump partido por tabela: mais 5 arquivo(s) .sql na pasta para restaurar.
[MysqlDump] ✅ 6 arquivo(s) restaurado(s) em lc_dashboard.
```

| entidade | medido na origem | migrado | confere |
|---|---|---|---|
| produto | 645 | **645** | ✓ |
| **soma do estoque** | **6.498,000** | **6.498,000** | ✓ |
| produtos com estoque > 0 | 531 | **531** | ✓ |
| produtos com estoque 0 | 94 (saldo 0) + 20 (sem linha) | **114** | ✓ |
| estoque negativo | 0 | **0** | ✓ |
| código de barras preenchido | 115 | **115** | ✓ |
| categoria / subcategoria / fabricante | 1 linha cada, 'PADRAO' | **0 inseridos**, 1 ignorado em cada | ✓ |

Todos os 645 saíram com `id_unidade=1` (UN), `id_cst=15` (**CSOSN 102**, pelo regime SIMPLES),
`id_cfop=289`, `ativo='1'` e categoria/subcategoria/fabricante no padrão 1 do LC — que é o
destino certo numa base cujos três cadastros só têm a linha 'PADRAO'.

## Pendências e bloqueios

- `produto.id_unidade` chega como id numérico e o script do setor o insere **cru** no
  `lc_sistemas.produto`, sem de-para — diferente de categoria/fabricante/subcategoria, que o
  script remapeia por nome. Nesta base não dá para saber se é coincidência (todos são 1, e
  1 = UN no LC) ou se o LC_DASHBOARD já guarda o id do `lc_sistemas`. Tratar defensivamente:
  usar o id da origem quando ele existir na `unidade` do LC, senão cair para UN, e registrar a
  distribuição no log.
- O bloco de `grupotributacao` do script do setor depende de `produto.id_cst`/`id_cfop` já
  preenchidos, que **não vêm da origem** — os `inner join` não casariam nada. É boilerplate
  que o setor cola em todo script; aqui vale o padrão do worker (regime do portal).
- O script do setor tem um erro próprio: o comentário diz `uf = 'PI' ## 14` e o INSERT
  hardcoda `'PI', 18`. Não copiar.

## PRÓXIMA AÇÃO EXATA

Nada pendente desta tarefa. O sistema aparece na tela e o worker sabe migrá-lo. **O portal
precisa de `Publicar-Producao.ps1 -Forcar`** para o `lcdashboard` aparecer no seletor — o push
atualiza só o worker.

## Último ponto seguro

Commit `5d3af4d` (entrega do R3 — outra tarefa).
