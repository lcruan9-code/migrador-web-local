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

## 2a tentativa real (job nº 10, 16/12/2026 10:39) — restore OK, 2 steps quebraram

O restore passou limpo (a correcao do dialeto funcionou). Quebrou depois, e as duas
causas eram coluna que eu ASSUMI sem conferir:

| step | erro | causa medida |
|---|---|---|
| FornecedorStep | `NULL not allowed for column "id_estado"` nos 44 | `fornecedor.id_estado` e `id_cidade` sao **NOT NULL** no LC e o INSERT nao os mandava |
| ProdutoStep | `Unknown column 'p.cst_pis'` | esta origem **nao tem** coluna de CST de PIS/COFINS |

**Por que o portao nao pegou:** o `validar_colunas.ps1` confere que toda coluna USADA
num INSERT existe no destino. Ele nao confere (a) que as colunas NOT NULL foram
preenchidas, nem (b) que as colunas lidas existem na ORIGEM — a origem nem esta
disponivel quando ele roda. Os dois buracos so' aparecem contra a base real.

### Medido na base restaurada (16/12, MariaDB 10.6 local, porta 53218)

| pergunta | resposta |
|---|---|
| `produto` tem CST de PIS/COFINS? | **Nao.** So' `pRetPIS`/`pRetCOFINS`, que sao % de RETENCAO |
| `produto.cod_cst_Icms` (que existe) | **NULL nos 1.079.** A origem nao tributa nada: quem decide e' o regime |
| `fontederecursos` tem endereco? | 35 dos 44 com `codigoIBGE` e `UF`, em 6 estados (MG 24, SP 3, SC 3, ES 2, PR 2, AM 1) |
| DDD do fornecedor | colunas separadas, e os nomes sao `DDDFone`, **`DDDCEL`**, **`DDDFAX`** |
| unidades em uso | 28 (22 nascem no destino, 6 ja existiam por sigla) |

### Correcoes

- **Fornecedor:** `id_cidade`/`id_estado` no INSERT, resolvidos pelo IBGE da linha
  (`carregarMapaCidade`), caindo na cidade do operador quando nao casa. Telefone passa a
  juntar DDD + numero, nos campos proprios.
- **Produto:** o SELECT nao le mais `cst_pis`/`cst_cofins`; `trib_pissaida` e
  `trib_cofinssaida` recebem **99** ("Outras Operacoes"), que e' o que o projeto ja usa
  nesse caso (`AtProdutoStep.CST_PIS_SEM`).
- **Cliente:** sem IBGE que case, ia para cidade/estado **0** — satisfaz o NOT NULL e
  deixa o cadastro sem municipio. Agora cai na cidade do operador, igual ao fornecedor.

## 3a execucao — AQUI, contra o dump real, ANTES de subir

`TorontoMigracaoRealSmoke` roda o engine inteiro fora do portal (sobe o container,
restaura, roda os 8 steps, gera o .sql). Nao entra no `run-tests.bat` porque depende do
arquivo do cliente e do Docker:

```
java -cp "bin;lib/*" br.com.lcsistemas.syspdv.torontoweb.TorontoMigracaoRealSmoke \
     "<dump>.sql" MG 2686 11 SIMPLES
```

Resultado: **8 steps OK, 0 erros**, e os numeros batem com a origem:

| step | previsto | obtido |
|---|---|---|
| Unidade | 22 novas (28 em uso) | **22** |
| Ncm | 80 | **80** |
| Cest | 1 | **1** |
| Fornecedor | 44 | **44** |
| Produto | 1.079 | **1.079** |
| Cliente | ~21-25 | **21** (+23 ignorados das 44 notas de saida) |

Conferido tambem o CONTEUDO do `.sql` entregue (948 KB), nao so' a contagem:

| conferencia | esperado | no arquivo |
|---|---|---|
| produto sem `codigo_barras` | 126 (10 vazios + 116 `SEM GTIN`) | **126** |
| literal `SEM GTIN` gravado | 0 | **0** |
| `preco_venda <= 0` | 30 | **30** |
| `estoque > 0` | 772 | **772** |
| `estoque < 0` | 0 (negativo zera, decisao do operador) | **0** |
| `id_cst` | 15 = CSOSN **102** tabela B (SIMPLES) | 15 nos 1.079 |
| `trib_pissaida` | 99 | 99 nos 1.079 |
| `id_ncm` / `id_unidade` nulos | 0 | **0** |
| fornecedor por estado | 7 estados, nao so' MG | 11(MG)=33, 24=3, 26=3, 14=2, 8=2, 17=2, 1=1 |
| fornecedor/cliente com `id_cidade = 0` | nenhum | **0** |
| `tipo_fornecedor` | todos `Outros` | **46/46** |
| cliente com telefone | 3 (a origem so' tem 4 com fone nas 44) | **3** |

(fornecedor 46 e cliente 23 no arquivo = os migrados + as 2 linhas de fabrica do LC.)

Portao: build OK | **1.147 testes, 0 falhas** | `validar_colunas` OK | 2 smokes OK.

## PROXIMA ACAO EXATA

Rodar pelo portal com a MESMA config (Toronto Web, MG, IPATINGA, **SIMPLES**) e conferir
contra a tabela acima. Na 1a vez o Docker baixa a `mariadb:10.6` — o passo do container
demora alguns minutos a mais so' nessa rodada.

Depois disso, entregar ao cliente e abrir o escopo seguinte (receber, pagar, grupo de
tributacao) se ele pedir.

## Pendencias que a execucao real NAO resolveu

- **O regime NORMAL nunca rodou contra a base.** A ramificacao tem teste proprio
  (`TorontoRegrasTest.cst_ramifica_pelo_regime`), mas a prova real so' cobriu SIMPLES.
- **844 x 989.** O relatorio impresso do cliente tem 844 linhas; o local 1 tem 989
  produtos e 816 com saldo <> 0. A diferenca continua sem explicacao.
- **`tributacao.pdf` nao lido** (codificacao CID). Fora do escopo atual.
- O cabecalho do dump avisa `tabelas bloqueadas pelo painel ficam sem dados`. Nenhum step
  do escopo atual bateu nisso, mas se um step novo vier com 0 inseridos, conferir essa
  lista no fim do .sql antes de culpar o mapeamento.

## Ultimo ponto seguro


Nada commitado deste sistema. Último commit do repo: `8496fc7` (espelho do schema v321_19_30_11).
Commit do sistema TORONTO WEB (ver git log). Anterior: `8496fc7`.

## 4a rodada — auditoria contra o PADRAO do projeto (16/12/2026)

O operador apontou, depois da migracao rodar: *"nao seguiu as regras de criacao dos steps
como e sanitizado ou como sao feitos os outros steps... a ordem e numero dos ids e tipo de
produto, muitos pontos estao fora do padrao"*. Estava certo. Em vez de adivinhar, comparei
os steps do TORONTO com os dos outros sistemas (script de auditoria: para cada tabela de
cadastro, quais colunas a MAIORIA dos steps grava e o TORONTO nao).

### O que a comparacao mostrou

| achado | medida |
|---|---|
| **Nenhum AUTO_INCREMENT reiniciado** | 51 sistemas fazem `produto AUTO_INCREMENT = 100000`; cliente 67, fornecedor 66, unidade 53, ncm 43, cest 35. O TORONTO: **zero**. Os ids do produto saiam em 1..1079 |
| **`tipo_produto = 'MERCADORIA'`** | so' o TORONTO usava; o projeto inteiro usa **`'PRODUTO'`** (o outro valor e' `'SERVICO'`) |
| **colunas que a maioria grava e o TORONTO nao** | produto: `preco_custo` 98/102, `id_categoria` 90/102, `estoque_minimo` 70/102, `id_fabricante` 66/102, `pode_balanca` 66/102, `trib_genero` 64/102, `id_fornecedor` 63/102, `pode_fracionado` 53/102, `preco_compra` 51/102. cliente: `numero_cartao` 81/97, `obs` 82/97, `referencia` 63/97, `tipo` 52/97, `nascimento_adi` 56/97. fornecedor: `obs` 74/85 |
| **estoque negativo zerado no step** | o contrato (secao 5) diz que quem zera e' o `AjusteGeralStep`, no fim, para todos |
| **`id_fornecedor` calculado e jogado fora** | o step carregava `produtofornecedor` e so' logava o tamanho do mapa |

### Medido na origem antes de corrigir (a origem era bem mais rica do que eu usei)

| coluna da origem | medida | para onde vai |
|---|---|---|
| `GENERO` | **1.079 preenchidos, e BATE com os 2 primeiros digitos do NCM nos 1.079** | `trib_genero` (dado da origem, nao derivado) |
| `referencia` | 1.028 de 1.079 | `referencia` (eu gravava o `codigo` nos dois) |
| `AceitaFracao` | 100 produtos | `pode_fracionado` |
| `LePeso` | 0 | `pode_balanca` = N |
| `Origem` | NULL em 976, `'0'` em 103 | `origem_produto` (nacional em todos) |
| `valorCusto` | **zerado nos 1.079** | `preco_custo`/`custo_medio`/`preco_compra` (vai 0, mas lido da coluna) |
| `Desativado` | 0 desativados | `ativo` |
| `produtofornecedor` | 1.023 ligacoes, 998 produtos, 13 fornecedores; `IDProduto` casa com `produto.codigo` em 1.014 | `id_fornecedor` |
| `descAbrev` | 1 de 1.079 | `descricao` (cai no nome) |

**`sr_deleted` — o achado que mais pesou.** Esta origem apaga por marcacao: a coluna fica
`'T'` e a linha continua na tabela. MEDIDO: `consumidorvenda` tem 2 linhas marcadas, e
**as 2 estao entre as 44 notas de saida** — eu estava migrando registro apagado como
cliente. O filtro foi para todas as tabelas do escopo.

**Fornecedor do produto, quando ha mais de um:** 974 produtos tem um, 23 tem dois, 1 tem
tres. A tabela nao tem data; o criterio possivel e' a ordem de cadastro (`sr_recno`), e
fica o **ultimo cadastrado**.

### Erro meu que o smoke pegou antes de subir

`cliente.complemento` **nao existe** no LC — eu supus. O smoke real reprovou no
`ClienteStep` e o `validar_colunas` confirmou. O complemento da origem (8 dos 44) foi para
a `obs`, que e' complementar por definicao.

### Resultado da 4a execucao real

8 steps, **0 erros**, e agora dentro do padrao:

| conferencia | antes | agora |
|---|---|---|
| ids do produto | 1..1.079 | **100000..101078** |
| `tipo_produto` | MERCADORIA | **PRODUTO** nos 1.079 |
| `trib_genero` | vazio | 87(784), 40(110), 65(26), 61(26)… |
| `id_fornecedor` | vazio | **13 fornecedores distintos**; 136 caem no PADRAO pelo AjustePosMigracao |
| `pode_fracionado` | vazio | 100 em S |
| `referencia` | igual ao codigo | **diferente do codigo nos 1.079** |
| estoque negativo | zerado no step | **zerado pelo AjusteGeralStep** (0 no arquivo) |
| cliente apagado | migrava | **fora** (42 linhas validas → 21 + 21 ignorados) |
| cliente `numero_cartao` / `tipo` / `obs` | vazios | 21 / F19-J4 / 18 |
| fornecedor `obs` / `ativo` | vazios | 35 / todos ativos |

Portao: build OK | **1.149 testes, 0 falhas** | `validar_colunas` OK | 2 smokes OK.
