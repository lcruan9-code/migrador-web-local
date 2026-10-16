---
name: reference_digisat_mongo
description: Sistema DIGISAT — origem em dump MongoDB (mongodump --gzip); scripts de decode e ETL normalizado p/ MySQL 5.5
metadata: 
  node_type: memory
  type: reference
  originSessionId: 9e7f781a-e5a4-41fc-83f9-f3c6ea320979
---

DIGISAT (ERP de varejo/PDV/fiscal) exporta os dados como **dump MongoDB** (`mongodump --gzip`): pares `*.bson.gz` (dados) + `*.metadata.json.gz` (índices). Banco = `DigisatServer`. Dataset exemplo (cliente jun/2026): 161 coleções, 46 com dados, ~15k docs. Coleções vazias indicam recursos não usados (ex.: `Bicos`/`Tanques` vazias = sem posto; `Mesas`/`Cardapios` vazias = sem restaurante).

Características da modelagem (driver C# MongoDB):
- Polimorfismo via campo `_t` (array de tipos; o último é o tipo concreto).
- Objetos embutidos 1:1 (ex.: `UnidadeMedida` dentro do produto, `Carteira.EnderecoPrincipal` na pessoa).
- Arrays 1:N (itens de movimentação, telefones, etc.).
- Campos `InformacoesPesquisa` (arrays de tokens de busca) em quase toda coleção.
- `_id` ObjectId; valores monetários em Decimal128.

Scripts prontos em `C:\PROJETOS\digisat-migracao\` (não versionado em git):
- `decode_dump.py` — lê os .bson.gz e gera JSON/CSV por coleção + `out/_schema.json` (sem precisar de Mongo no ar). Requer `pip install pymongo`.
- `restore_to_mongo.py` — restaura o dump num MongoDB local via pymongo (sem mongorestore). Container: `docker run -d --name digisat-mongo -p 27017:27017 -v digisat-mongo-data:/data/db mongo:7`.
- `etl_normalize.py` — ETL genérico recursivo dump→MySQL **normalizado**. Regras: 1 coleção=1 tabela (`id` CHAR(24) PK), objeto embutido→colunas com prefixo, array→tabela-filha (`cid`/`parent_id`/`idx` + FK), `_t`→coluna `tipo`. Saída: `out/digisat_schema.sql` + `out/mapping.csv` (mapa Mongo→MySQL). Resultado no cliente exemplo: 198 tabelas, 100k linhas, 152 FKs.

Pegadinhas MySQL 5.5 resolvidas (ver [feedback_workflow]):
- Sem tipo JSON nativo → aninhado vira tabela-filha (normalizado) ou `LONGTEXT`.
- Limite InnoDB ~8126 bytes/linha (Antelope): ativar `innodb_file_per_table=1` + `innodb_file_format=Barracuda` e usar `ROW_FORMAT=DYNAMIC` (TEXT/BLOB off-page). Tabelas patológicas (ex.: `Configuracoes`, 565 colunas) caem em fallback `documento_json LONGTEXT`.
- `DATETIME` sem fração de segundo; `Decimal128`→`DECIMAL`; charset utf8.

## Migração DIGISAT → LC Sistemas (mapeamento, jun/2026)

Escopo definido com Ruan: migrar **PRODUTO, CLIENTE, FORNECEDOR + tributos** (NCM, CEST, PIS/COFINS, CST/CSOSN, CFOP); **pular financeiro** (receber/pagar). Cliente é **UF=PA**, regime **Simples Nacional** (ICMS sai como CSOSN).

Entregáveis em `C:\PROJETOS\digisat-migracao\`:
- `MAPEAMENTO_DIGISAT.md` — mapa origem→destino (rascunho do `.txt`, fonte de verdade nº2): colunas, transforms, cadeia de joins tributária, ordem dos steps.
- `testes_origem_digisat.sql` — SELECT-fonte de cada step + diagnósticos (roda em `mysql digisat`).

Estrutura da origem: produto = `produtos_servicos` + `produtos_servicos_empresa` (NCM em `ncm_nbs_codigo`, CEST em `codigo_especificador_substituicao_tributaria`) + `precos` + `estoques`. Cliente/fornecedor = `pessoas` (papel perdido no ETL do `_t`; derivar por campos `cliente_*`/`fornecedor_data_ultima_compra`). Tributação ICMS: `produtos_servicos_empresa.tributacao_estadual_referencia`→`tributacoes_estadual_ufs_tributacao` (perfil `*_simples_nacional_*`, só UF PA)→`operacoes_fiscais` (CFOP). PIS/COFINS via `tributacao_federal_referencia`→`tributacoes_piscofins`.

Tributação é AUTOMÁTICA no worker: o `GrupoTributacaoStep` (compartilhado) lê `produto.(id_ncm,id_cst,id_cfop,id_cest,origem_produto)` já inseridos e monta `grupotributacao`. NCM/CEST/CFOP/CST no destino são tabelas nacionais pré-carregadas (resolve por código).

Validação Camada 1 (lc_sistemas carregado local de banco_novo.sql): NCM 43/43 OK, CSOSN 102/500 OK, CFOP 5102/5405 OK. **CEST: 3 códigos ausentes** (2240100/2700100/2700200, 5 produtos) → decisão: fallback id_cest=NULL.

**Fase 1 do sistema DIGISAT no worker (jun/2026) — FEITA e VERDE:** pacote isolado `syspdv/digisat/` com `MigracaoDigisat` + 8 steps (Ncm/Cest/CstCfop/Unidade/Fornecedor/Cliente/Produto/CidadeResolver), espelhando o ARPA (origem SQL). Wireup: `FabricaMigracao` case `digisat`, `RegistroSistemas` origem `mysql`, `portal/page.tsx` aceita `.zip`. Decisões: CSOSN perfil SN, CEST→NULL fallback, split fornecedor=`fornecedor_data_ultima_compra`/cliente=`cliente_*`|Consumidor (exclui Matriz). Ordem real: Fornecedor antes de Produto. **build.bat (JDK17) = 0 erros · validar_colunas.ps1 = 0 problemas novos.**

**Fase 2 (infra de ingestão) — FEITA e PROVADA:** `lib/bson-4.11.1.jar` adicionado. `syspdv/digisat/DigisatDumpImporter.java` (decodifica .bson.gz com bson 4.x e reproduz EXATAMENTE a estrutura normalizada do ETL Python p/ as 11 coleções que os steps usam — verificado: todas as colunas batem com o `digisat` de referência). `syspdv/digisat/GerenciadorDigisat.java` (espelha GerenciadorPostgres: unzip ZIP → sobe `mysql:8.0` Docker porta livre + retry → espera readiness por JDBC → roda o importer → expõe origem). Wireup: `MigracaoConfig` (mysqlOrigem*, isOrigemMysql, buildUrlMysqlOrigem, senha fixa LcMigr@dor2024X), `MigracaoEngine` (branch isOrigemMysql + conectarMysqlOrigem + teardown + guard p/ não cair no DetectorFirebird), `AppWorker.buildConfig` (tipo mysql → setMysqlBackupPath). **Teste integração ponta-a-ponta OK:** ZIP→Docker mysql:8→importer→origem; produtos_servicos=723, join tributação retorna ncm 34060000/csosn 102/cfop 5102. **build.bat (311 fontes) 0 erros · validar_colunas 0 problemas novos.**

**Teste ponta-a-ponta pelo worker HTTP real — VERDE (jun/2026):** `POST /api/processar` (sistema=digisat, uf=PA, regime=SimplesNacional, arquivo=ZIP) → sobe mysql:8 Docker → importa → 10 steps todos OK, 0 erros: Fornecedor=13, Cliente=4, **Produto=723**, GrupoTributacao=61 grupos (NCM/CST/CFOP/CSOSN). `.sql` de 2,3MB gerado em `/api/download/{job}`. **Fechou o critério "execução" do protocolo.**

Correção aplicada no teste: mysql:8 tem `ONLY_FULL_GROUP_BY` ativo e o ProdutoStep usa GROUP BY (1 fornecedor/produto) → quebrava. Fix em `MigracaoConfig.buildUrlMysqlOrigem()`: `&sessionVariables=sql_mode%3D''` (origem é MySQL descartável nosso; casa a permissividade do 5.5 onde os SELECTs foram validados).

DIGISAT está FUNCIONAL no site: cliente sobe o ZIP → worker converte e migra → baixa o .sql. Harness de teste em `C:\PROJETOS\digisat-migracao\javatest\`.

**Validação vs relatórios oficiais (CSVs `Lista de produtos` e `Lista de produtos com tributos`, jun/2026):** TRIBUTAÇÃO 723/723 batem (NCM, CST ICMS=CSOSN 102, PIS 99, COFINS 08, IPI 53) — mapeamento §6 confirmado 100%. `referencia` zerado CORRIGIDO em DigisatProdutoStep (sub_grupo_referencia vinha "000...0"; normalizado p/ null → sai em branco). 

**ESTOQUE — IMPLEMENTADO e verificado:** `DigisatEstoqueStep` (novo, roda após DigisatProdutoStep) faz `UPDATE lc_sistemas.produto SET estoque=? WHERE codigo=? AND id_empresa=1`. Saldo = Σ `estoques_quantidades.quantidade` por produto (via `produtos_servicos_empresa.estoque_referencia=estoques.id`, `eq.parent_id=estoques.id`) com sinal: tipo LIKE '%Entrada%' (+), '%Saida%' (−). Segue o padrão dos outros sistemas (estoque em produto.estoque; estoquesaldo fica vazia). Teste e2e: 686 produtos atualizados, valores batem com CSV (cod 1=10, 2=9, 3=25). build 312 fontes 0 erros · validar_colunas verde. SQL no §7-ter de MAPEAMENTO_DIGISAT.md.

**Schema DINÂMICO varia por dump — SELECT adaptativo obrigatório (jul/2026):** o `DigisatDumpImporter` normaliza colunas dinamicamente — uma coluna só existe se ALGUM documento tinha o campo. Dump de cliente PJ-only (3 pessoas, todas com `Cnpj`, sem `Cpf`, e sem nenhum campo `Fornecedor_*`) quebrava `DigisatFornecedorStep`/`DigisatClienteStep` com `Unknown column 'p.cpf'`. Fix: SELECT adaptativo — `probeColumns` (consertado p/ **cross-db**: `SELECT * ... WHERE 1=0` no lugar de `SELECT FIRST 0 *`, que era Firebird-only e retornava vazio no MySQL) + novo helper `StepBase.colExpr(cols,"p","coluna")` (retorna `p.coluna` se existe, senão `NULL`). `DigisatFornecedorStep` faz early-return 0 se falta a sentinela `fornecedor_data_ultima_compra`; `DigisatClienteStep` monta o WHERE de split só com colunas presentes. Steps de lookup (Ncm/Unidade/Cest/CstCfop) inserem 0 POR DESIGN (montam mapa do destino nacional; não é bug). **Dumps recentes são versão nova (reforma tributária): `produtos_servicos_empresa` agora tem `TributacaoIbsCbsReferencia`/`DataUltimaAlteracaoTributacaoIbsCbs`.** DigisatProdutoStep também adaptado (jul/2026): `tributacoes_piscofins.pis_saida_percentual` NÃO existe nesta versão (só os `*_cst_piscofins_codigo` + `*_natureza_receita_*`) → `pis_aliq` sai 0 via colExpr; `relacoes_produto_fornecedor` com 0 docs vira tabela só-`id` → JOIN `rpf` e `fornecedor_referencia` ficam condicionais (`temRpf`). csosn/origem/cfop/cst PIS-COFINS-IPI seguem existindo. EstoqueStep (estoques_quantidades.tipo/quantidade) e GrupoTributacaoStep (lê do destino) sem alteração.

**Código de barras (jul/2026):** nesta versão o `CodigoBarras` (topo do produto) é quase sempre vazio (9/1134); o EAN real está no array `CodigosBarrasAlternativos` (cada item `{CodigoBarras, FatorConversaoVenda}`) → tabela-filha `produtos_servicos_codigos_barras_alternativos` (parent_id→produtos_servicos.id, idx, codigo_barras, fator_conversao_venda). DigisatProdutoStep passou a montar um mapa `parent_id→codigo_barras` = 1º item (menor idx) com `fator_conversao_venda=1`, fallback no CodigoBarras topo. Cobertura: ~878/1134 (247 sem EAN = granel/serviço/itens financeiros — esperado). **Além do principal, TODOS os códigos do produto vão para `produto.observacoes` (longtext), um por linha (fator≠1 anotado `(xN)`), p/ identificação posterior — decisão do Ruan, já que a `produto` do LC só tem 1 campo de barras. O `AjusteGeralStep` compartilhado só carimba `observacoes` quando vazia (`WHERE observacoes IS NULL OR = ''`), então NÃO sobrescreve os códigos.** LC `produto` tem 1 só `codigo_barras` varchar(15), SEM tabela de códigos adicionais — os EANs extras do mesmo produto (genérico, ex. açúcar tinha 10 marcas) não migram. Análise via Studio 3T: `restore_to_mongo.py <dump> mongodb://localhost:27017` num `mongo:7` Docker (banco `DigisatServer`; imagem não traz mongorestore, usar o script pymongo). Inspeção do dump real (campos por coleção): dump descompactado fica em `%TEMP%\digisat-dump-*` + `decode_dump.py` em `C:\PROJETOS\digisat-migracao\`.

**Segunda origem: os relatórios exportados (out/2026).** Cliente sem o banco manda dois .xlsx do próprio Digisat — "Lista de produtos" (Código, Barras, Descrição, Un, Qtde, Mínima, Máxima, Custo, Total Custo, Venda, Total Venda) e "Lista de produtos com tributos" (Código, Descrição, NCM, CEST, CST IPI, % IPI, CST PIS, % PIS, CST COFINS, % COFINS, CST ICMS, % BC ICMS, % ICMS). Cabeçalho na **linha 5** (4 linhas de título: razão social, CNPJ, nome do relatório, filtros) e **2 linhas de rodapé** ("Gerado em…" cai na coluna Código; a outra traz o crédito do fabricante) — somem sozinhas porque `linhasDaPlanilha` descarta produto sem nome. Os dois casam 1:1 pelo Código, e o portal junta com `juntarPlanilhas` (lib/planilha.ts) antes de mapear. Na tela o Digisat ganhou **seletor de origem** (banco | relatórios), como o LC Sistemas; no worker quem decide é o arquivo — `planilha.json` é família "excel" e `digisat` tem variante em `RegistroSistemas.VARIANTES`, caindo em `MigracaoExcel`. Armadilhas que custaram sinônimo novo: o normalizador **tira o "%"**, então "% PIS" vira "pis" e disputava com "CST PIS"; e "CST" por "contém" casava o **CST IPI** (vem antes do ICMS no cabeçalho) — daí "cst icms" primeiro na lista. Medido no cliente real (PA, Simples): 1.186 produtos, 0 erros, CSOSN 500/CFOP 5405 em todos, 1.155 com EAN, 1.131 com CEST próprio, 102 NCMs, 42 unidades (origem tem "1000UN", "DUZIA", "cart", "1102" — dado do cliente, não erro de leitura).

Relacionado: [[reference_excel_importer]] [[reference_meu_erp_online]]

Pontos de integração (de MigracaoEngine.java): destino é H2 file-backed seeded de banco_novo.sql (modo SQL Output) ou MySQL direto; origem por `RegistroSistemas.origem(sistema).tipo`; chunks via AppWorker ChunkHandler/FinalizeHandler; padrão Docker em `postgres/GerenciadorPostgres`.

Relacionado: [[project_java_migrations]] [[skill_migrador]] [[reference_banco_novo_schema]]
