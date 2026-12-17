# Catálogo de steps do worker

> Gerado a partir do código em 2026-10-23. Serve para NÃO redescobrir a arquitetura a cada
> sistema novo. Se divergir do código, o código manda.

## Núcleo compartilhado (syspdv/step)

| classe | o que faz | quem usa |
|---|---|---|
| AjusteGeralStep | Ajuste pós-inserção de TODAS as tabelas migradas: fornecedor, produto, categoria | 65 de 68 sistemas (sem: excel, extracao, unificador); núcleo: AjusteParcelaSmoke, AjusteParidadeSmoke |
| AjusteParcelaSmoke | Smoke da normalização de PARCELA em receber/pagar. | ninguém (só teste/smoke) |
| AjustePosMigracaoStep | Limpeza pos-migracao SYSPDV (Firebird). | 65 de 68 sistemas (sem: excel, extracao, unificador); adaptador |
| CategoriaStep | SYSPDV (Firebird) → lc_sistemas.categoria Lê seções da tabela SECAO do | adaptador |
| CestStep | SYSPDV (Firebird) → lc_sistemas.cest Lê CESTs únicos de PRODUTO.PROCEST no | adaptador |
| ClienteStep | SYSPDV (Firebird) -> lc_sistemas.cliente Le CLIENTE do Firebird com blindagem | 28 de 68 sistemas; adaptador; outras pastas: gerado |
| CstCfopStep | SYSPDV (Firebird) — Pré-carrega mapas de CST/CFOP do MySQL e | 1 de 68 sistemas (gdoor); adaptador |
| FabricanteStep | SYSPDV (Firebird) → lc_sistemas.fabricante Lê fabricantes da tabela FABRICANTE do | 21 de 68 sistemas; adaptador |
| FornecedorStep | SYSPDV (Firebird) → lc_sistemas.fornecedor Lê FORNECEDOR do Firebird. | 27 de 68 sistemas; adaptador; outras pastas: gerado |
| GrupoTributacaoStep | Implementa inline a lógica exata da Stored Procedure NOVOGRUPOTRIB2. | 64 de 68 sistemas (sem: excel, extracao, gfil, unificador); adaptador |
| GtinValidator | Validador de GTIN (código de barras) — porta fiel da | 1 de 68 sistemas (excel); núcleo: AjusteGeralStep |
| NcmStep | SYSPDV (Firebird) → lc_sistemas.ncm Lê NCMs únicos de PRODUTO.PRONCM no | adaptador |
| PagarStep | SYSPDV (Firebird) -> lc_sistemas.pagar Le CONTAPAGAR do Firebird. | adaptador |
| ProdutoStep | SYSPDV (Firebird) -> lc_sistemas.produto Le PRODUTO + TRIBUTACAO + ESTOQUE | adaptador |
| ReceberStep | SYSPDV (Firebird) -> lc_sistemas.receber Le CONTARECEBER do Firebird. | adaptador |
| SaneadorTamanho | Saneamento de tamanho de campo no destino (lc_sistemas). | núcleo: SaneadorTamanhoSmoke, StepBase |
| SaneadorTamanhoSmoke | Smoke do saneamento de tamanho de campo. | ninguém (só teste/smoke) |
| StepBase | Classe abstrata base para todos os Steps de migração. | 66 de 68 sistemas (sem: extracao, unificador); adaptador; outras pastas: gerado; núcleo: AjusteBase, AjusteGeralStep, AjustePosMigracaoStep, CategoriaStep, CestStep, ClienteStep, CstCfopStep, FabricanteStep, FornecedorStep, GrupoTributacaoStep, NcmStep, PagarStep, ProdutoStep, ReceberStep, SaneadorTamanho, SubcategoriaStep, UnidadeStep |
| SubcategoriaStep | SYSPDV (Firebird) → lc_sistemas.subcategoria Lê grupos da tabela GRUPO do | adaptador |
| UnidadeStep | SYSPDV (Firebird) → lc_sistemas.unidade Lê unidades únicas de PRODUTO.PROUNID do | 27 de 68 sistemas; adaptador |
| ajuste/AjusteBase | Classe base comum a todos os steps de ajuste pós-migração. | núcleo: AjusteCategoriaStep, AjusteClienteStep, AjusteEstoqueStep, AjusteFornecedorStep, AjusteProdutoStep, AjusteUnidadeStep |
| ajuste/AjusteCategoriaStep | Ajuste pós-inserção das tabelas categoria, subcategoria e fabricante. | adaptador |
| ajuste/AjusteClienteStep | Ajuste pós-inserção da tabela cliente. | adaptador |
| ajuste/AjusteEstoqueStep | Popula as tabelas de movimentação de estoque com base nos | adaptador |
| ajuste/AjusteFornecedorStep | Ajuste pós-inserção da tabela fornecedor. | adaptador |
| ajuste/AjusteParidadeSmoke | Guarda de PARIDADE entre os dois caminhos de ajuste do | ninguém (só teste/smoke) |
| ajuste/AjusteProdutoStep | Ajuste pós-inserção da tabela produto. | adaptador; núcleo: AjusteParidadeSmoke |
| ajuste/AjusteUnidadeStep | Ajuste pós-inserção da tabela unidade. | adaptador |

## Sistemas

| chave (portal) | pasta | origem | adapter | steps |
|---|---|---|---|---|
| acmil | acmil | firebird (padrão) | MigracaoAcmil | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| agilizesistemas | agilize | firebird (padrão) | MigracaoAgilize | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| alterdata | alterdata | postgres | MigracaoAlterdata | Cadastro Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| arpa | arpa | postgres | MigracaoArpa | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| atualsistemas | atualsistemas | postgres | MigracaoAtualSistemas | Cadastro Categoria Cest Cliente Fabricante Fornecedor Ncm Produto Receber Unidade |
| better | better | sqlserver | MigracaoBetter | Categoria Cest Cliente Fabricante Fornecedor Ncm Produto Unidade |
| bstsystem | bst | access | MigracaoBst | Categoria Cest Cliente Fornecedor Ncm Produto Subcategoria Unidade |
| clippro (único no portal) | clipp | firebird (padrão) | MigracaoClipp | Categoria Cest Cliente CstCfop Fornecedor Ncm Produto Subcategoria Unidade |
| clippro (único no portal) | clipppro | firebird (padrão) | MigracaoClipPro | Categoria Cest Cliente CstCfop Fornecedor Lote Ncm Pagar Produto Receber Subcategoria Unidade |
| cmmsistemas | cmm | sqlserver | MigracaoCmm | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| conectpdv | conectpdv | firebird (padrão) | MigracaoConectPdv | Categoria Cliente Fabricante Fornecedor Produto Receber Unidade |
| cplus | cplus | firebird (padrão) | MigracaoCplus | Cadastros Cliente Fornecedor Pagar Produto Receber |
| datacaixatopmaster | datacaixa | firebird (padrão) | MigracaoDatacaixa | Categoria Cliente Empresa Fiscal Fornecedor Produto Receber Unidade |
| digisat (alt: excel) | digisat | mysql | MigracaoDigisat | Cest Cliente CstCfop Estoque Fornecedor Ncm Produto Unidade |
| ecocentauro | ecocentauro | firebird (padrão) | MigracaoEcoCentauro | Categoria Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| satfacil | satfacil | firebird (padrão) | MigracaoSatfacil | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| esystem | esystem | sqlserver | MigracaoEsystem | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Produto Receber Unidade |
| erpretaguarda | erpretaguarda | firebird (padrao) | MigracaoErpRetaguarda | Categoria Cest Cliente Fabricante Fornecedor Ncm Produto Receber Unidade |
| exata | exata | firebird (padrão) | MigracaoExata | Cadastro Categoria Cest Cliente Fornecedor Ncm Pagar Pessoa Produto Receber Unidade |
| excel / velosistemas / meuerponline / smbstore / **bling** | excel | excel (o bling le o ZIP do site pelo LeitorBling, ver docs/estado/bling.md) | MigracaoExcel | AjusteGeral AjustePos Categoria Cest Cliente CstCfop Fabricante FornecedorNome Fornecedor GrupoTributacao Ncm Pagar Produto Receber Subcategoria Unidade |
| — | extracao | — | — | Conferencia Estoque Extracao Nivelamento Pagar Preparo Receber Tributacao |
| farmax | farmax | firebird (padrão) | MigracaoFarmax | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria |
| galago | galago | firebird (padrão) | MigracaoGalago | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| gdoor | gdoor | firebird (padrão) | **MigracaoGdoor5** (a fábrica só instancia este; o 6 e o 7 existem como arquivo e não são chamados) | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| gestaoloja | gestaoloja | postgres | MigracaoGestaoLoja | Categoria Cliente Fiscal Fornecedor Marca Produto Receber Unidade |
| gestores | gestores | postgres | MigracaoGestores | Categoria Cest Cliente Fabricante Fornecedor Ncm Produto Receber Subcategoria Unidade |
| gestorpdv | gestorpdv | sqlite | MigracaoGestorPdv | Categoria Cliente Produto Receber Unidade |
| gigatron | gigatron | firebird (padrao) | MigracaoGigatron | Categoria Cest Cliente Fornecedor Ncm Produto Receber Unidade |
| i9amazon | i9amazon | mysqldump | MigracaoI9 | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| lsinsgestor | lsinsgestor | firebird (padrao) | MigracaoNsGestor | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| gfil | gfil | firebird (padrão) | MigracaoGfil | Categoria Cest Cliente Fabricante Fornecedor GrupoTributacao Ncm Pagar Produto Receber Unidade |
| herasistemas | hera | mysqldump | MigracaoHera | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| ourofarmavsm | ourofarma | mysqldump | MigracaoOurofarma | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| hardclub | hardclub | mysqldump | MigracaoHardclub | Categoria Cliente Convenio ConvenioCliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| rcafarma | rcafarma | sqlserver | MigracaoRcaFarma | Categoria Cest Cliente Ncm Produto Receber Subcategoria Unidade |
| pallas | pallas | mysqldump | MigracaoPallas | Categoria Cest Cliente CstCfop Fornecedor Ncm Pagar Produto Receber Unidade |
| controlaestoque | controlaestoque | sqlserver | MigracaoControlaEstoque | Categoria Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| facile | facile | firebird | MigracaoFacile | Cest CstCfop Fornecedor Ncm Produto Unidade |
| shoficina | shoficina | access | MigracaoShoficina | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| hiper | hiper | sqlserver | MigracaoHiper | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| hos | hos | firebird (padrão) | MigracaoHos | Categoria Cest Cliente **Convenio ConvenioCliente** Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| hotline | **`host_hotline`** (fora de `syspdv`) | firebird (padrão) | MigracaoHostHotline | 25 steps próprios — pacote auto-contido, ver a pasta |
| interage | interage | firebird (padrão) | MigracaoInterage | Cadastros Cliente Fornecedor Pagar Produto Receber |
| jcsistemas | jc | sqlserver | MigracaoJc | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| lcdashboard | lcdashboard | mysqldump | MigracaoLcDashboard | Cadastro Categoria Fabricante Produto Subcategoria |
| lcweb | lcweb | postgres | MigracaoLcWeb | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| lestore | lestore | postgres | MigracaoLestore | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| linkpro | linkpro | postgres | MigracaoLinkPro | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| megasys | megasys | firebird (padrao) | MigracaoMegasys | Categoria Cliente Fabricante Fornecedor Produto Receber Unidade |
| mercadinho | mercadinho | firebird | MigracaoMercadinho | Cadastros Produto |
| uniplus | uniplus | postgres | MigracaoUniplus | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| sysala | sysala | postgres | MigracaoSysAla | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| moderniza | moderniza | sqlserver | MigracaoModerniza | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| navivendas / navi | navi | sqlite | MigracaoNavi | Categoria Cest Cliente Fornecedor Ncm Produto Receber Subcategoria Unidade |
| neopdv | neopdv | firebird (padrão) | MigracaoNeopdv | Categoria Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| nex | nex | nexusdb | MigracaoNex | Categoria Cliente Fornecedor Marca Ncm Pagar Produto Unidade |
| nortesys | nortesys | sqlserver | MigracaoNortesys | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| planasistemasmorpheus / plana | plana | firebird (padrão) | MigracaoPlana | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| pontti | pontti | mysqldump | MigracaoPontti | Categoria Cest Cliente Fornecedor Ncm Produto Unidade |
| prodo | prodo | firebird (padrão) | MigracaoProdo | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| prosystem | prosystem | mysqldump | MigracaoProsystem | Categoria Cest Cliente CstCfop Fabricante Fornecedor Lote Ncm Pagar Produto Receber Subcategoria Unidade |
| quicksys | quicksys | mysqldump | MigracaoQuicksys | Categoria Cest Cliente Fabricante Fornecedor Ncm Produto Subcategoria Unidade |
| raiol | raiol | firebird (padrão) | MigracaoRaiol | Cadastro Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Pessoa Produto Receber Unidade |
| resulth | resulth | firebird (padrão) | MigracaoResulth | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| rm | rm | sqlserver | MigracaoRm | Cest Cliente CstCfop Fornecedor Ncm Pagar Produto Receber Unidade |
| salepro | salepro | firebird (padrão) | MigracaoSalepro | Categoria Cest Cliente CstCfop Fornecedor Ncm Pagar Produto Receber Unidade |
| sgasistemas | sga | firebird (padrão) | MigracaoSga | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| sgbr | sgbr | firebird (padrão) | MigracaoSgbr | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| sgf | sgf | firebird (padrão) | MigracaoSgf | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| siac | siac | dbf | MigracaoSiac | Cadastro Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| sic | sic | paradox | MigracaoSic | Cadastro Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| sicnet | sicnet | sqlserver | MigracaoSicnet | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| sief | sief | firebird (padrão) | MigracaoSief | Categoria Cliente Fornecedor Ncm Produto Subcategoria Unidade |
| sigecomplus | sigecomplus | postgres | MigracaoSigecomPlus | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| smallsoft | smallsoft | firebird (padrão) | MigracaoSmallsoft | Categoria Cest Cliente Fornecedor Ncm Pagar Produto Receber Unidade |
| smallstart | smallstart | firebird (padrão) | MigracaoSmallstart | Cadastros Cliente Financeiro Fornecedor Produto |
| solucaomendes | solucaomendes | firebird (padrão) | MigracaoSolucaoMendes | Cadastro Categoria Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| ssrestro | ssrestro | sqlserver | MigracaoSsrestro | Categoria Cliente Fornecedor Pagar Produto Receber Subcategoria Unidade |
| tcl | tcl | mysqldump | MigracaoTcl | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| siscomsql | siscomsql | mdf2000 | MigracaoSiscomSql | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| ecffs | ecffs | mysqldump | MigracaoEcfFs | Cest CstCfop Fabricante Ncm Produto Unidade |
| atxxpert | atxxpert | sqlserver | MigracaoAtxXpert | Categoria Cliente CstCfop Fabricante Ncm Produto Receber Unidade |
| sti3 | sti3 | mysqldump | MigracaoSti3 | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| supermarket | supermarket | mysqldump | MigracaoSupermarket | Categoria Cliente CstCfop Fornecedor Produto Unidade |
| supernet | supernet | postgres | MigracaoSupernet | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Produto Receber Unidade |
| suportewere | suportewere | sqlserver | MigracaoSuportewere | Categoria Cest Cliente CstCfop Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| sysloja | sysloja | mysqldump | MigracaoSysloja | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| sysonpdv | syson | mysqldump | MigracaoSyson | Categoria Cliente Fabricante Fornecedor Ncm Produto Receber Subcategoria Unidade |
| teksistemas | teksistemas | firebird (padrão) | MigracaoTekSistemas | Cadastro Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| torge | torge | sqlite | MigracaoTorge | Cest Cliente Fornecedor Lookup Ncm Produto Receber Unidade |
| totalcontrol | totalcontrol | firebird | MigracaoTotalControl | Cadastro Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Unidade |
| trido | trido | postgres | MigracaoTrido | Cest Cliente Fabricante Fornecedor Ncm Produto Unidade |
| — | unificador | — | — | CadastroAuxiliar Cliente Conferencia Contagem Estoque Financeiro Fornecedor MapaCliente MapaFornecedor MapaProduto Produto Unificador |
| vrsystem | vrsystem | sqlserver | MigracaoVrSystem | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria |
| 30 marcas (MarcaWhitelabel.contem) | whitelabel | firebird (28) + postgres (r3software, bemasoft) | MigracaoWhitelabel | Categoria Cest Cliente Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |
| yzidro | yzidro | postgres | MigracaoYzidro | Categoria Cliente CstCfop Estado Fabricante Fornecedor Ncm Pagar Produto Receber Subcategoria Unidade |

## Casos que a tabela não cobre sozinha

- **`hotline`** mora em `br.com.lcsistemas.host_hotline`, **fora de `syspdv`** — é um pacote
  auto-contido, com `AppWorker`, `config`, `engine` e `firebird` próprios. Entrou na tabela
  à mão: a varredura por `syspdv/*/step` não o pega.
  **Não tem o realocador de GTIN do `syspdv`** (`corrigirGtin` não existe no pacote): código
  que não é GTIN válido fica parado em `codigo_barras`. O caso de balança é tratado pelo
  `AjusteBalancaStep` (prefixo `200` + 7 dígitos → os 4 finais viram `produto.codigo`, com
  `pode_balanca`/`pode_fracionado` em `'S'`). Ele roda **depois** do `AjusteProdutoStep`, que
  preencheria `pode_balanca='N'` por cima. O prefixo e o tamanho vêm de **uma** medição
  (27/11/2026, um cliente): o step loga quando não acha nada, e nunca cria `codigo` duplicado
  — a `produto` não tem índice único em `codigo`, então duplicata entraria calada.
- **`extracao`** e **`unificador`** não são sistemas do portal: são operações do worker
  (`/api/unificar` e a extração). Por isso a chave é `—`, e eles não herdam `StepBase`.
- **`whitelabel`** é um motor só para **30 marcas**: a chave não vem de um `if` na fábrica,
  vem do mapa em `MarcaWhitelabel` (`put("agnus", …)`, 30 entradas). **O banco não é parte da
  marca:** 28 chegam em Firebird e duas (`r3software`, `bemasoft`) em PostgreSQL, com o mesmo
  padrão `cXXXXXX`. Lá o DDL veio com o nome entre aspas em maiúscula (`"C000025"."CODIGO"`),
  e o `EsquemaWhitelabel` descobre isso sozinho na sondagem — não há configuração.
- **`clipp`/`clippro`**: o portal mostra **uma entrada só** ("Clipp Store / Clip Pro") e
  o **banco** escolhe o motor, pelo `DetectorClipp`. O arquivo se chama `CLIPP.FDB` nos dois
  e as 9 tabelas que o legado lê são **subconjunto** das 15 do Pro — o operador não tem como
  saber qual é. A entrada `clipp` saiu do seletor em 13/11/2026: em 23 jobs reais, as 13
  concluídas rodaram o Pro e nenhuma base de cliente era o legado. O motor legado **fica**:
  é a saída do detector quando o banco realmente não tem as tabelas do Pro. Catálogo
  ilegível **não** conta como legado — aí segue o Pro, que falha alto em vez de entregar o
  financeiro vazio.
- **`digisat`** tem adapter alternativo — o arquivo enviado decide
  qual roda.
- **`syspdv/gerado/`** guarda o que a MIA gera (10 classes de step: microtech,
  microtec_teste, paiv, paiva). Fora da tabela de propósito: não são sistemas publicados.
