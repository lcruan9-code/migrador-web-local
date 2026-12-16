# TORONTO WEB — estado

- **Objetivo:** adicionar o sistema TORONTO WEB ao worker-java, **somente cadastros básicos**.
- **Origem:** `vagner_bo_2026-12-15_painel_v3.sql` — dump MySQL, 47,8 MB, **405 tabelas**.
  Entregue junto: `estoque.xlsx` (relatório impresso), `tributacao.pdf`, e o script do
  setor `2 - SCRIPT via pasta data.txt`.
- **Escopo confirmado pelo operador (16/12/2026):** PRODUTO (+ categoria, subcategoria,
  fabricante, unidade, ncm, cest), ESTOQUE, CLIENTE, FORNECEDOR.
  **FORA do escopo agora:** receber, pagar, tributação/grupo de tributação.
- **Etapa atual:** implementado e no portão; **falta a prova contra a base real**
- **Atualizado:** 16/12/2026

## Cliente da base

HERCULANO BIKE LTDA — CNPJ 39.695.956/0001-90 — Ipatinga/MG.
Bate com o `CALL mysql.BuscarCidade('IPATINGA/MG')` do script do setor.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| origem é `mysqldump` (GerenciadorMysqlDump) | é dump MySQL, igual a i9amazon/ourofarma/hera | `CATALOGO_STEPS.md`: 8 sistemas já usam essa origem |
| estrutura a espelhar: `i9amazon` ou `ourofarmavsm` | são os mysqldump com o MESMO conjunto de steps do escopo (Categoria Cest Cliente Fabricante Fornecedor Ncm Produto Subcategoria Unidade) | `CATALOGO_STEPS.md` |

## Medido por mim antes de delegar (16/12)

| fato | valor | por que importa |
|---|---|---|
| tabelas no dump | 405 | — |
| `USE` / `CREATE DATABASE` no dump | **ZERO** | sem isso o restore cai no schema default do cliente mysql. É a pegadinha conhecida do STI3. O worker tem de nomear o schema. |
| tabela `cliente` | **não existe** | cliente sai de `consumidorvenda`, agrupado por `razaosocial` (é o que o script do setor faz) |
| tabela `fornecedor` | **não existe** | só há `produtofornecedor`, que parece ligação. **Risco real de o escopo FORNECEDOR não ter origem.** |
| candidatas do escopo | produto, produtoestoque, produtoprecobase, produtofornecedor, categorias, grupos, subgrupos, marcas, unidade, tabelancm, tabelacest, consumidorvenda | — |
| `estoque.xlsx` | relatório impresso de 20 páginas, **844 linhas de produto**, filtro "estoque 1" | é o local de estoque 1, não a base toda. Tem qtde NEGATIVA. |
| colunas do xlsx | Cód.Livre, NCM, DESCRIÇÃO, Qtde Estoque, R$, Total R$, Est.Mínimo, Est.Máximo | — |
| `tributacao.pdf` | **NÃO LIDO** | texto em codificação CID; sem pdftotext/poppler na máquina. Fora do escopo atual de qualquer forma. |

## O que o script do setor cobre (e o que NÃO cobre)

O `2 - SCRIPT via pasta data.txt` roda sobre o schema `nfce` e trata: ncm, cest, unidade,
estoque, produto, cliente, grupotributação.

**Não trata: categoria, subcategoria, fabricante nem fornecedor** — que estão no escopo
pedido. Esses 4 têm de ser mapeados do zero contra a origem, não há gabarito do setor.

Pontos úteis do script:
- barras: `if(codigobarras='SEM GETIN', '', codigobarras)` — literal a tratar.
- unidade: `produto.idunidade` → `unidade.sr_recno`, sigla em `unidade.mnemonico`.
- estoque: `produtoestoque.idproduto = produto.codigo`, saldo em `qestoqueatual`.
- cliente: `id_clientecanal` já vai **0** — bate com a regra do CONTRATO.
- produto manda `cst_pis`/`cst_cofins` para `trib_pissaida`/`trib_cofinssaida`.

## Inventario (executor, 16/12/2026) - achados que mudam decisao

Restaurado no schema `toronto_inv`, MariaDB em container temporario na **porta 13306**
(a 3306 nao foi tocada); container ja' derrubado. 405 tabelas restauradas.

| achado | consequencia |
|---|---|
| **O literal de barras e' `SEM GTIN`, nao `SEM GETIN`** - 116 linhas; `SEM GETIN` da' **zero** ocorrencias | o `if(codigobarras='SEM GETIN', ...)` do **script do setor nunca casou**. Rodando o script, essas 116 linhas levam o literal como codigo de barras. Nosso step usa `SEM GTIN`. |
| `produtoestoque` liga por **`produto.codigo`**, nao por `produto.IDProduto` (NULL em todas) | confirma o `p.codigo = e.idproduto` do script. `IDProduto` e' armadilha: tem nome de chave e nao serve. |
| **9 linhas de estoque orfas** (sem produto) | decidir: ignorar (provavel) ou reportar |
| **17 produtos com NCM `65061090` fora da `tabelancm`** | o NCM tem de entrar mesmo assim, senao 17 produtos ficam sem NCM |
| nao existe cadastro de fornecedor dedicado; o cadastro de pessoa e' **`fontederecursos`** (44 linhas, chave `sr_recno`; a coluna `ID` e' NULL em todas) | FORNECEDOR tem origem, mas e' tabela de "fontes de recurso" - 12 estao ligadas a produto por `produtofornecedor.IDFonte`, todas PJ |
| **`consumidorvenda` tem 207 linhas, e 163 sao de NOTA DE ENTRADA (`venda.tpNF=0`)** | **nao e' tabela de cliente.** Migrar as 207 como cliente traz 163 contrapartes de entrada (= fornecedores) para dentro do cadastro de cliente. O script do setor migra todas. |

### A decisao de fundo que isto cria

A origem nao separa cliente de fornecedor: `consumidorvenda` mistura os dois pelo tipo da
nota, e `fontederecursos` e' um cadastro de "fontes" com 12 fornecedores dentro de 44 linhas.
O mapeamento tem de ser por **papel**, nao por tabela:

- CLIENTE    <- `consumidorvenda` **filtrado por `venda.tpNF` de saida**
- FORNECEDOR <- `fontederecursos` (os ligados por `produtofornecedor.IDFonte`) e/ou as
  contrapartes de nota de entrada

Confirmar com os numeros antes de escrever o step.

## Decisoes do operador (16/12/2026)

| decisao | escolha | consequencia |
|---|---|---|
| categoria / subcategoria / fabricante | **usar os padroes do destino** | nao ha step dessas 3 entidades; a origem tem 0, 1 e 1 linhas para 1.079 produtos |
| local de estoque | **so' o local 1** ("Estoque Loja (Padrao)") | 998 das 1.026 linhas; e' o local do relatorio que o cliente mandou |
| saldo negativo | **ZERAR** | 44 produtos do local 1 entram com 0 (o operador preferiu zerar) |
| cliente | **so' os identificados** | 39 das 44 linhas de nota de saida sao balcao sem nome e nao viram cadastro |

## Numeros medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produto | 1.079, todos ativos | **1.079** inseridos, 0 ignorados |
| codigo de barras vazio | 10 vazios + 116 com `SEM GTIN` | **126** produtos sem barras |
| preco | 1.049 com valor, 30 zerados | 30 produtos com preco 0 |
| unidade | 92 na origem, **28 em uso** | 28 no mapa (inseridas + reaproveitadas das 36 fixas) |
| ncm | **80** distintos de 8 digitos (inclui o 65061090 que falta na tabelancm) | **80** |
| cest | **1** distinto de 7 digitos | **1** |
| estoque (local 1) | 989 produtos com linha; 772 positivos, 44 negativos, 173 zero | 772 com saldo > 0; os 44 negativos **zerados**; 90 produtos sem linha ficam em 0 |
| fornecedor | `fontederecursos`: 44 linhas, 29 com RazaoSocial | **<= 44** (so' os com nome) |
| cliente | 44 linhas de nota de saida; 21 documentos distintos, 4 razoes sociais | **~21-25** (dedup por documento, balcao fora) |

## Arquivos criados/alterados

Criados em `worker-java/src/br/com/lcsistemas/syspdv/torontoweb/`:
`MigracaoTorontoweb.java`, `step/TorontoUtil.java`, `step/TorontoUnidadeStep.java`,
`step/TorontoNcmStep.java`, `step/TorontoCestStep.java`, `step/TorontoFornecedorStep.java`,
`step/TorontoProdutoStep.java`, `step/TorontoClienteStep.java`.

Teste: `worker-java/test/br/com/lcsistemas/syspdv/torontoweb/step/TorontoRegrasTest.java`.

Wire-up: `config/RegistroSistemas.java` (origem mysqldump, schema `nfce`),
`adaptador/FabricaMigracao.java`, `portal/src/lib/catalogoSistemas.ts` (entrada + SISTEMAS_MYSQLDUMP).

## Resultado real dos testes

| verificacao | resultado | quando |
|---|---|---|
| `build.bat` | BUILD CONCLUIDO COM SUCESSO | 16/12 |
| `run-tests.bat` | **1.140** testes, 0 falhas (eram 1.135; +5 do TorontoRegrasTest) | 16/12 |
| guarda do `SEM GTIN` nao e' vazio | **provado**: troquei o literal pela grafia do setor e 2 testes ficaram VERMELHOS; restaurado e verde | 16/12 |
| `validar_colunas.ps1` | pegou 3 colunas erradas minhas no FornecedorStep (`cnpj`->`cnpj_cpf`, `ie_indicador` e `id_pais` nao existem la'); corrigido e **OK - nenhum problema NOVO** | 16/12 |
| `npx tsc --noEmit` | TSC OK | 16/12 |
| `npx next build` | Compiled successfully | 16/12 |
| 4 scripts de contrato do portal | todos OK / contrato PRESERVADO | 16/12 |
| **prova contra a base real** | **NAO RODADA** | — |

## Pendencias e bloqueios

1. **A prova real nao foi feita.** Nenhum job rodou contra o dump. Os numeros da tabela
   acima sao o que se espera; nada disso esta confirmado fim-a-fim.
2. **Reconciliacao do estoque com o relatorio do cliente.** O xlsx tem 844 linhas de
   produto; o local 1 tem 989 produtos e 816 com saldo != 0. A diferenca nao foi explicada
   - conferir na prova real.
3. `tributacao.pdf` nao lido (codificacao CID, sem extrator na maquina). Fora do escopo
   atual; pendente para quando a tributacao entrar.
4. Fora do escopo por decisao do operador: receber, pagar, grupo de tributacao.
5. O `produtoprecobase` (1.003 linhas) **nao e' fonte de preco** - provado contra o
   relatorio do cliente. Se um dia precisarem dele, o papel dele continua desconhecido.

## 1a tentativa real (job nº 9, 16/12/2026 10:28) — FALHOU no restore

Config usada: UF=MG, Cidade=IPATINGA, **Regime=SIMPLES**, id_estado=11, id_cidade=2686.
Upload OK (47 MB em 6 partes). Morreu no `UnidadeStep`:
`Table 'nfce.unidade' doesn't exist`.

**Causa (medida, nao suposta):** o dump e' **MariaDB**, o container era **mysql:5.7**.
O cabecalho do arquivo diz `-- Base: vagner_bo (MariaDB 10.6.7)`, e todo `CREATE TABLE`
traz `DEFAULT unhex(replace(uuid(),'-','')) COMMENT 'id uuid'` — default por expressao,
que o MariaDB 10.2+ aceita e o MySQL 5.7 nao. Dai `ERROR 1064` em cada tabela e
`ERROR 1146` em cada INSERT, em cascata. O inventario do executor passou porque ele
subiu MariaDB 10.6.28; a migracao real nao.

**Segundo defeito, independente:** o `mysql --force` sai com 0 mesmo assim, entao o
worker logou `✅ Dump restaurado com sucesso` com o banco praticamente vazio. Mesma
armadilha do incidente de 20/10 (`perdeuOServidor`), em outra forma.

**Corrigido em `GerenciadorMysqlDump`:**

| mudanca | o que faz |
|---|---|
| `escolherImagem(sqlFile)` | le os 4 KB iniciais; se o cabecalho tem "mariadb", usa `mariadb:10.6`, senao fica em `mysql:5.7` (os 20+ sistemas em producao nao mudam) |
| `contarErrosDeSintaxe(saida)` | conta so' `ERROR 1064`; > 0 reprova o restore nomeando a causa. 1215/1406/1366/1146 continuam tolerados — e' para isso que o `--force` existe |

Provado com container descartavel `mariadb:10.6` (porta 53217, removido depois):
`MYSQL_ROOT_PASSWORD`/`MYSQL_DATABASE` sao honrados, `lower_case_table_names=1`,
`max_allowed_packet=536870912` e `sql_mode=NO_ENGINE_SUBSTITUTION` aplicam, e o DDL
exato que quebrava criou a tabela e inseriu.

Testes: `DialetoDoDumpTest` (7 casos) — suite 1.140 -> **1.147, 0 falhas**.

## PROXIMA ACAO EXATA

Repetir o job pelo portal com a MESMA config do job nº 9 (Toronto Web, MG, IPATINGA,
**SIMPLES**) e conferir contra a tabela "Numeros medidos na origem" acima.
Na 1a vez o Docker vai baixar a imagem `mariadb:10.6` — o passo do container demora
alguns minutos a mais, so' nessa rodada.

Atencao a uma pendencia nova do proprio dump: o cabecalho avisa
`tabelas bloqueadas pelo painel ficam sem dados`. Se algum step vier com 0 inseridos,
conferir essa lista no fim do .sql antes de culpar o mapeamento.

## Ultimo ponto seguro


Nada commitado deste sistema. Último commit do repo: `8496fc7` (espelho do schema v321_19_30_11).
Commit do sistema TORONTO WEB (ver git log). Anterior: `8496fc7`.
