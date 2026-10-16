---
name: reference_excel_importer
description: "Importador genérico de Excel no migrador: portal lê planilha (SheetJS) e envia JSON; worker tem tipo de origem 'excel' (sem banco)"
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

**Importador genérico de Excel/planilha** no migrador-web (criado jul/2026). Ideia do Ruan: em vez de um pacote Java por sistema, o cliente mapeia visualmente "coluna da planilha → campo do LC". **Escopo v1: só PRODUTOS.** Ver [[project_migrador_web]], [[skill_migrador]], [[reference_tributacao_regime]].

**Arquitetura (decidida por brainstorming):** o **portal lê a planilha no navegador** (lib `xlsx`/SheetJS, instalada no portal) e envia as linhas **já normalizadas e chaveadas por campo do LC** como um `.json` — reusa 100% o pipeline de upload/fila/download e **elimina dependência de POI no Java**. O worker tem um novo **tipo de origem `excel`** que NÃO conecta banco: lê o JSON e roda os steps.

**Fluxo:** `/excel` (portal) → parse + tela de mapeamento (dropdown por campo, auto-sugestão por sinônimo do cabeçalho) + regime/UF/cidade/NCM padrão/CNPJ → monta `{registros:[{nome,referencia,codigo_barras,descricao,ncm,cest,cst,preco_custo,preco_venda,estoque,unidade,categoria,fabricante}]}` → upload via `/api/chunk` + `/api/finalize` com **`sistema:"excel"`, `filename:"planilha.json"`** → worker.

**Worker (arquivos):**
- `syspdv/excel/`: `ExcelValores` (campo/parseNumero pt-BR‧us/digits), `LeitorPlanilha` (lê o JSON via Jackson → `List<Map<String,String>>`), `MigracaoExcel` (adapter). `syspdv/excel/step/`: `ExcelNcm/Cest/Categoria/Unidade/Fabricante/CstCfop/ProdutoStep` (espelham os do Link PRO, mas lêem dos registros em memória do ctx `"excelRegistros"`; lookups criam cadastros a partir dos valores distintos; produto resolve FK por texto UPPER p/ categoria/unidade/fabricante e por código p/ ncm/cest).
- **Isolamento TOTAL (decisão do Ruan 2026-07-09):** os 3 steps de ajuste/tributação foram COPIADOS para dentro do pacote — `ExcelAjustePosStep`, `ExcelAjusteGeralStep`, `ExcelGrupoTributacaoStep` (cópias fiéis de AjustePosMigracaoStep/AjusteGeralStep/GrupoTributacaoStep, só `package` + nome de classe trocados). O `excel/` NÃO referencia nenhum step de negócio compartilhado; só usa framework/núcleo (StepBase, core, engine, adaptador, sql.SqlMemoryStore). Regra: se reaproveitar, copiar p/ a pasta do sistema (ver [[feedback_isolamento_sistemas]]).
- Fiação: `RegistroSistemas` `MAP.put("excel", new Origem("excel","",""))` + `isExcel()`; `MigracaoConfig.isOrigemExcel()`; `MigracaoEngine` ramo `isOrigemExcel()` (não conecta origem; `LeitorPlanilha.ler(config.getFbArquivo())` → `ctx.put("excelRegistros", ...)`); `FabricaMigracao` case `excel`. **AppWorker: ZERO mudanças** (pipeline genérico; `.json` não é `.fbk`).

**Regras aplicadas:** tributação por regime SIMPLES(CST tab B)/NORMAL(tab A), CFOP = id_cst destino 9/22→355; CST opcional (fallback regime: SIMPLES→102, NORMAL→00); unidade default "UN" (descricao≤6); categoria/unidade/fabricante criados por nome (dedup); NCM padrão opcional preenche linha sem NCM; nome obrigatório (linha sem nome é ignorada); `SqlFileWriter` com seleção vazia = exporta TODAS as tabelas.

**Portal (arquivos):** `portal/src/app/excel/page.tsx` (client component, self-contained: parse + mapeamento + upload + status + download), link na home (`page.tsx`). Portal é monólito inline-style; a rota `/excel` usa Tailwind (ativo via globals.css). **AVISO** `portal/AGENTS.md`: Next 16.2 tem breaking changes — ler `node_modules/next/dist/docs/` antes de mexer em Server Components/rotas.

**Clientes + fluxo combinado (evolução jul/2026):** produtos e clientes **convivem numa mesma geração** (cada um opcional) — o `.sql` sai com os dois. Portal `/excel`: **abas Produtos/Clientes**, cada uma com seu próprio dataset (`dsProduto`/`dsCliente`: fileName/headers/rows/mapping) — trocar de aba NÃO perde o outro. JSON enviado = `{produtos:[...], clientes:[...]}` (ambos opcionais; sem tocar AppWorker). Worker: `LeitorPlanilha.ler` retorna `Planilha{produtos, clientes}` (aceita legado `{entidade,registros}` e array puro); engine faz `ctx.put("excelRegistros", produtos)` + `ctx.put("excelRegistrosCliente", clientes)`; `MigracaoExcel.buildSteps` roda por PRESENÇA — se produtos: Ncm..Produto (+GrupoTributacao); se clientes: `ExcelClienteStep`; sempre AjustePos+AjusteGeral (cópias próprias).
**Contas a receber em aberto (evolução jul/2026):** 3ª aba "Contas a Receber" no importador (produtos+clientes+receber convivem numa geração; JSON `{produtos,clientes,receber}`). Worker: `ExcelReceberStep` (roda DEPOIS do cliente) → `lc_sistemas.receber` (espelha `SicnetReceberStep`: valor→valor_original, vencimento/emissao(lancamento), documento→n_documento, parcela, historico, obs; defaults id_pagamento=6/planocontas=29/contamov=1, tipo='FD', status='CA'). **Ligação cliente↔receber (ponto de atenção):** o step lê `lc_sistemas.cliente` e monta `numero_cartao→id` e `nome(UPPER)→id`; por linha resolve por **código do cliente** (→numero_cartao) e, se não achar, por **nome**; sem match → ignora + amostra de erro. Campos receber: cliente_codigo, cliente_nome, documento, parcela, emissao, vencimento, valor(obrig.), obs. **Datas:** portal lê com `cellDates:true` e `cell()` formata Date→ISO; `ExcelReceberStep.parseData` aceita ISO/dd-mm-yyyy/serial Excel. **Importante:** os clientes precisam vir na MESMA geração (H2 é fresco) p/ os ids casarem — receber liga aos clientes recém-inseridos. Validação no portal: valor + (código OU nome) obrigatórios.

**Fallback cidade/estado (clientes):** o portal carrega **Estado (dropdown /api/estados) + Cidade (dropdown /api/cidades?uf=)** como na home; a cidade/UF selecionadas são o **fallback** — quando a LINHA do cliente não traz cidade/UF (ou não casa por nome via `ReferenceData`), o `ExcelClienteStep` usa o default em **id_cidade/id_estado E id_cidade2/id_estado2** (os 4). A UF também define a tributação dos produtos. Campos de cliente (cadastro básico): codigo(→**numero_cartao**), nome(→nome+razao_social se PJ), apelido(→apelido_adi), cpf_cnpj, tipo(F/J), logradouro(+complemento → **endereco**, pois cliente não tem coluna complemento), numero, referencia, bairro, cidade, estado(UF), cep, telefone, email(→email_adi), ativo. **Cidade/estado resolvidos por NOME+UF via `ReferenceData`** (getEstados/getCidadesPorIduf, cache por UF; fallback = default do portal). tipo e formatação de CPF/CNPJ finalizados pelo `AjusteGeral` (por tamanho do doc). Consumidor final excluído. Portal: `CAMPOS_PRODUTO`/`CAMPOS_CLIENTE` + `SINONIMOS_*`; `autoMap(headers,campos,sinonimos)` em 2 passadas (exato→contém≥4).

**Produto — PIS/COFINS (jul/2026):** adicionados 4 campos mapeáveis (pis/pis_aliquota/cofins/cofins_aliquota → produto.trib_pissaida/trib_pisaliqsaida/trib_cofinssaida/trib_cofinsaliqsaida).

**Produto — Código (jul/2026):** campo mapeável `codigo` → `produto.codigo` (varchar 50), código interno do sistema origem — DISTINTO de `codigo_barras` e de `referencia` (antes gravava `""`).

**Produto — Balança (jul/2026):** campo mapeável `balanca` → seta **pode_balanca E pode_fracionado** juntos ('S'/'N'). `parseSN` no ExcelProdutoStep (S/SIM/1/TRUE/Y/"balança"→S; default N). pode_lerpeso continua 'N'.

**Produto — tratamento de código de barras (jul/2026):** a coluna de código de barras pode vir com **1-2+ códigos juntos** (ex.: `0001010000173,7898914262019`) e/ou **dígitos demais**. `ExcelValores.codigosBarrasValidos(raw)` quebra por qualquer não-dígito e mantém só GTIN válidos (8/12/13/14 díg.). No `ExcelProdutoStep`: **último válido → codigo_barras**; **outro válido → referencia** (se vazia); e o **valor ORIGINAL completo vai para `produto.observacoes`** ("COD. BARRAS ORIGINAL: ...") sempre que houve tratamento (múltiplos códigos, sujeira ou dígitos demais). Replica o fluxo manual `codigo_barras2`/substring_index do Ruan, generalizado. `ExcelAjusteGeralStep` só carimba observacoes vazias (`WHERE observacoes IS NULL OR =''`), então o original é preservado. É worker-only (portal envia o valor bruto).

**Filtros por aba (evolução jul/2026):** cada aba tem uma seção "Filtros (opcional)" — **tudo client-side no portal** (o worker recebe as linhas já filtradas/calculadas; zero mudança no worker). Estado `Filtro` por aba (filtroProduto/Cliente/Receber). Duas partes: (1) **cálculo entre 2 colunas** `resultado = colA [−+×÷] colB` que pode ser **salvo num campo do LC** (ex.: receber `valor` = `Valor parcela − Valor pago`) e/ou usado como pseudo-coluna `__calc__`; (2) **condições de linha** (regras `coluna|__calc__` × operador × valor; operadores =,≠,>,<,≥,≤,contém,não contém,vazio,não vazio; combinar por TODAS/QUALQUER) — só linhas que passam entram. `construir()` pula `!linhaPassa` e grava `reg[destino]=resultado`. Contagem ao vivo "X de Y linhas passam". Caso de uso (a planilha "Contas a Receber em Aberto" tem linhas pagas/parciais): calcular saldo = parcela − pago, salvar em `valor`, e filtrar `__calc__ > 0` (só em aberto). `parseNum` pt-BR/us no portal p/ o cálculo e comparações numéricas.

**Fixes (jul/2026):** UUID via `safeUuid()` (crypto.randomUUID só existe em contexto seguro; site roda HTTP em IP de LAN → fallback getRandomValues); colunas 100% em branco são descartadas no load; página `/excel` retematizada (paleta escura do portal, largura 1400px) + botão de acesso na home (estilo regime, abre em nova aba).

**Status jul/2026:** build worker verde + pente fino verde; build Next verde. Produto testado no site (5.984 linhas, auto-mapa ok). **Falta teste E2E real dos CLIENTES no site** (subir worker rebuildado + portal). Extensões futuras: fornecedor, contas.

**Relatório só com CFOP, subgrupo e fornecedor por nome (06/10/2026, commit `0aa6236`)** — medido
num relatório unificado de 9.249 produtos:

- **O CFOP decide o CST quando a planilha não tem situação tributária** (`ExcelCfopCst`): final
  **405** = mercadoria com ST retida → CSOSN 500 / CST 60; **401 e 403** = venda como substituto
  → 201 / 10; o resto → 102 / 00. O primeiro dígito (5/6/7) só diz onde a operação acontece.
  Sem isso, os 4.725 produtos em 5405 entravam como venda tributada e o PDV cobraria de novo o
  ICMS já retido. O `id_cfop` passou a apontar para o CFOP da planilha (tabela `cfop` do LC), não
  mais 289/355 fixo. **Isenção e redução de base não se deduzem do CFOP** — quem tem CST na
  planilha continua mandando nele.
- **Subcategoria** (`ExcelSubcategoriaStep`) entra toda sob a categoria 1: a planilha traz grupo
  e subgrupo soltos em cada linha e não diz a hierarquia.
- **Fornecedor só com o nome** (`ExcelFornecedorNomeStep`): é uma coluna de texto dentro do
  produto. Roda **depois** do `ExcelFornecedorStep` (que apaga e recria o cadastro) e não apaga
  nada; o AjusteGeral completa os padrões. No pipeline, o fornecedor da planilha própria passou a
  vir **antes** do produto por causa dessa dependência.
- **`estoque_minimo` e `estoque_max` viraram campos próprios**: sem eles, "Estoque Mínimo" era
  reivindicado por `estoque` no automap (que casa por "contém") e o mínimo virava saldo.

**Data de planilha não tem fuso, mas o `Date` tem (out/2026).** O SheetJS ancora a célula de data ora na **meia-noite UTC** (arquivos `.xls`), ora na **meia-noite local** (`.xlsx`). Lendo sempre pelos getters locais, a primeira forma volta **um dia antes** a oeste de Greenwich — 52 títulos de um cliente chegaram ao LC vencendo 29/08 quando a planilha dizia 30/08. Regra em `valorCelula`: se em **UTC** a célula está exatamente na meia-noite, o dia certo é o dia UTC; senão, o local. Célula com hora de verdade (lançamento às 14:31) cai no caminho local e dá o mesmo dia nos dois.

**O valor do título é a parcela, não o desconto (out/2026).** No cabeçalho `VALOR_PARCELA | VALOR_DESCONTO | VALOR_JUROS`, o campo `parcela` reivindicava `VALOR_PARCELA` por "contém" e o `valor` herdava a coluna seguinte — zero. Os títulos entrariam valendo nada, e as linhas com desconto em branco sumiriam em silêncio. `"valor parcela"` virou sinônimo **exato** de `valor`, no receber e no pagar. Lição geral: no auto-mapeamento, **campo que casa por "contém" rouba a coluna do vizinho** — quando duas colunas compartilham prefixo, a certa precisa de sinônimo exato (mesma armadilha de `estoque` x `estoque_minimo`).
