# Catálogo de Produtos — Design

**Data:** 29/09/2026
**Status:** aprovado em brainstorming, aguardando revisão da spec

## 1. Objetivo

Aproveitar cada migração para capturar os produtos que ela produziu e acumulá-los numa base **online** (BigQuery), classificada por segmento, com duas visões:

- **Bruto:** cada produto como saiu de cada migração (cliente, sistema, data).
- **Consolidado:** uma linha por EAN válido, com o nome/NCM/CEST mais frequentes, o grau de concordância entre clientes e a faixa de preço.

A partir do consolidado saem as planilhas por segmento (Looker Studio / Google Sheets).

## 2. Restrição inegociável: o migrador não muda

- A **única** alteração em código existente é **uma linha** em `worker-java/src/br/com/lcsistemas/syspdv/engine/MigracaoEngine.java`, logo após `ExecutorMigracao.executar(execOrigem, migradores, execLogCallback);` (linha 378) e antes do bloco `// ── Escrever dump SQL`.
- Nenhum step, ajuste, `AppWorker`, `build.bat`, `.github/workflows/deploy-worker.yml`, `lib/` ou portal é alterado.
- Código novo do lado do worker fica em **arquivos novos** no pacote `br.com.lcsistemas.syspdv.catalogo`. Motivo: o `build.bat` só compila `syspdv/` e `host_hotline/`; um pacote fora disso exigiria mexer no build.
- O código novo do worker usa **só JDK 17 + JDBC já presente**. Nenhum jar novo entra em `worker-java/lib`.
- O migrador continua rodando na máquina Windows onde está hoje. Só o catálogo vai para o online.

## 3. Arquitetura

```
WORKER (intocado, exceto 1 linha)             ENVIADOR (programa separado)          GOOGLE CLOUD
─────────────────────────────────             ───────────────────────────           ────────────
MigracaoEngine:378                             tarefa agendada, a cada 5 min
  CapturaProdutos.capturarSemFalhar(...)       lê catalogo/pendentes/*.jsonl.gz
    SELECT só-leitura no H2 destino       ──►  load job REST no BigQuery       ──►  catalogo.produto_bruto
    grava catalogo/pendentes/<lote>.tmp        confirma DONE + contagem              catalogo.lote
    renomeia para .jsonl.gz                    apaga o arquivo local                 visões + consolidado
    qualquer erro → log de aviso, segue
dump .sql → download (igual hoje)
```

A única ligação entre worker e enviador é a pasta `catalogo/` no diretório de trabalho do worker (`user.dir`, em produção `C:\migrador-worker\catalogo\`):

| Pasta/arquivo | Uso |
|---|---|
| `pendentes/` | lotes prontos para envio (`.jsonl.gz`) e em gravação (`.tmp`) |
| `erro/` | lotes que falharam 5 vezes no envio (nunca apagados automaticamente) |
| `DESLIGADO` | se existir, a captura não faz nada |
| `enviador.lock` | trava contra duas execuções simultâneas do enviador |

## 4. Captura (dentro do worker)

### 4.1 A linha em `MigracaoEngine`

```java
br.com.lcsistemas.syspdv.catalogo.CapturaProdutos.capturarSemFalhar(destinoConn, config, this::log, () -> cancelado);
```

### 4.2 `CapturaProdutos.capturarSemFalhar`

Contrato: **nunca lança exceção nem erro**, nunca escreve no destino, nunca passa de 60 s.

1. Sai sem fazer nada se: existe `catalogo/DESLIGADO`, `destinoConn == null`, conexão fechada, ou job cancelado.
2. Executa **um** `SELECT` em `lc_sistemas.produto` com `LEFT JOIN` em `ncm`, `cest`, `cst`, `cfop`, `categoria`, `subcategoria`, `fabricante`, `unidade`. `setFetchSize(1000)`, `setQueryTimeout(60)`.
3. Grava em streaming (`GZIPOutputStream`, UTF-8) em `pendentes/<lote_id>.tmp` — uma linha JSON por produto. Memória constante, independente do tamanho.
4. Cronômetro de 60 s verificado a cada linha; estourou → apaga o `.tmp`, loga aviso, retorna.
5. Ao terminar, renomeia para `pendentes/<lote_id>__<qtd>.jsonl.gz` (a contagem no nome é a prova usada pelo enviador).
6. Envolve tudo em `try/catch (Throwable)`; em falha apaga o `.tmp` e loga `[CATALOGO] aviso: <mensagem>`. Em sucesso loga `[CATALOGO] <qtd> produtos capturados (lote <lote_id>)`.
7. `lote_id` = UUID aleatório. Se o job tiver 0 produtos, não gera arquivo.

JSON montado à mão por um escritor pequeno (`JsonLinha`) que escapa aspas, barra, controles e troca `NaN/Infinity` por `null`.

### 4.3 Campos de cada linha

**Lote (repetido em toda linha):** `lote_id`, `capturado_em` (ISO-8601 UTC), `cnpj` (`config.getEmpresaCnpj()`, caindo em `getCnpjDestino()`; só dígitos), `sistema` (`config.getSistema()`), `tipo_origem`, `job_ref` (nome da pasta de `getSqlOutputPath()`, se houver).

**Produto:**

| Grupo | Campos |
|---|---|
| Identificação | `produto_id`, `id_empresa`, `codigo`, `referencia`, `codigo_barras`, `cod_ean`, `ref_cruzada1`…`ref_cruzada6` |
| Nome | `nome`, `descricao` |
| Preços | `preco_custo`, `preco_compra`, `custo_medio`, `preco_venda`, `preco_venda2`, `preco_venda3`, `preco_venda4`, `preco_pmc`, `margem_lucro` |
| Fiscal | `ncm`, `cest`, `cst` (`cst.codigotributario`), `cfop`, `origem_produto`, `ex_tipi`, `trib_icmsaliqsaida`, `trib_icmsaliqredbasecalcsaida`, `trib_pissaida`, `trib_pisaliqsaida`, `trib_cofinssaida`, `trib_cofinsaliqsaida`, `trib_ipisaida`, `trib_ipialiqsaida`, `trib_genero` |
| IBS/CBS (reservado) | `cst_ibscbs`, `cclasstrib` — sempre `null` nesta versão (o LC não liga IBS/CBS ao produto) |
| Classificação origem | `categoria`, `subcategoria`, `fabricante`, `unidade` (nomes, não ids) |
| Outros | `peso_bruto`, `peso_liquido`, `tipo_produto`, `ativo`, `ref_anvisa_med`, `codigo_med`, `comb_cprodanp`, `estoque` |

Números lidos com `getBigDecimal` e escritos como número JSON. Nomes de coluna dos lookups (`ncm`, `cest`, `cfop`, `unidade`, `fabricante`...) são confirmados contra `syspdv/resource/banco_novo.sql` na implementação.

## 5. Enviador (`catalogo-online/`, programa separado)

- Pasta nova na raiz do repositório com `src/`, `build.bat`, `enviar.bat` próprios. Java 17 puro: `HttpClient` + assinatura RS256 do JWT da conta de serviço (`java.security`). Sem SDK do Google.
- Configuração em `catalogo-online/enviador.properties` (fora do git; o repo guarda `enviador.properties.example`): `pasta_catalogo`, `projeto_gcp`, `dataset`, `caminho_chave_json`.
- A chave da conta de serviço fica **fora do repositório** (ex.: `C:\migrador-worker\segredos\bigquery.json`). Permissões mínimas: `BigQuery Data Editor` no dataset + `BigQuery Job User` no projeto.
- Roda por **Tarefa Agendada do Windows** a cada 5 min (instalação manual, uma vez, documentada no README da pasta).

Ciclo:

1. Pega `enviador.lock` (arquivo com `FileChannel.tryLock`); se ocupado, sai.
2. Para cada `pendentes/*.jsonl.gz` (ignora `.tmp`), do mais antigo ao mais novo:
   1. Load job multipart (`uploadType=multipart`) em `catalogo.produto_bruto`, `sourceFormat=NEWLINE_DELIMITED_JSON`, `writeDisposition=WRITE_APPEND`, `ignoreUnknownValues=false`, `maxBadRecords=0`.
   2. Consulta o job até `DONE` (timeout 10 min).
   3. **Só apaga o arquivo** se `status.errorResult` for nulo **e** `statistics.load.outputRows` == `<qtd>` do nome do arquivo.
   4. Em seguida insere a linha do lote em `catalogo.lote` (load job de 1 linha).
   5. Falhou → incrementa contador em `pendentes/<arquivo>.falhas`; na 5ª falha move arquivo + contador para `erro/`.
3. Log em `catalogo-online/logs/enviador-AAAA-MM-DD.log`.

Idempotência: `lote_id` é único; se o arquivo já foi carregado mas o apagamento falhou, o reenvio duplicaria linhas — por isso antes do load o enviador consulta `SELECT COUNT(*) FROM catalogo.lote WHERE lote_id=@id`; se existir, só apaga o local.

## 6. BigQuery (dataset `catalogo`)

Pré-requisito manual: projeto no Google Cloud **com faturamento ativo** (no sandbox as tabelas expiram em 60 dias) e alerta de orçamento de R$ 10. Uso previsto dentro da camada gratuita (10 GB armazenados, 1 TB consultado/mês; load jobs gratuitos).

Os DDLs ficam versionados em `catalogo-online/sql/` e são aplicados à mão no console.

| Objeto | Tipo | Conteúdo |
|---|---|---|
| `produto_bruto` | tabela | colunas da seção 4.3; particionada por `DATE_TRUNC(capturado_em, MONTH)`, cluster por `codigo_barras, ncm` |
| `lote` | tabela | `lote_id`, `capturado_em`, `cnpj`, `sistema`, `tipo_origem`, `job_ref`, `qtd_produtos`, `enviado_em` |
| `regra_segmento` | tabela | `tipo` (`NCM` / `PALAVRA`), `padrao`, `segmento`, `subsegmento`, `prioridade` |
| `produto_atual` | visão | só o lote mais recente de cada `(cnpj, sistema)` — refazer migração substitui sem apagar |
| `produto_classificado` | visão | `produto_atual` + `segmento`, `subsegmento`, `regra_aplicada` |
| `produto_consolidado` | tabela | recalculada por **consulta agendada diária** do BigQuery a partir de `produto_classificado` |

### 6.1 Classificação de segmento

Ordem de decisão:

1. **NCM:** regra `NCM` de maior prefixo que casa com o NCM (8 dígitos, só números). NCM vazio, com menos de 8 dígitos ou genérico (`00000000`, `99999999`) não conta.
2. **Palavra no nome:** se o NCM não decidiu, a regra `PALAVRA` de maior `prioridade` cuja palavra aparece no nome normalizado (maiúsculo, sem acento, palavra inteira).
3. Nenhuma → segmento `NAO_CLASSIFICADO`.

Editar `regra_segmento` reclassifica tudo na hora (é visão). Semente inicial por capítulo do NCM, entre elas: 01–05, 07–11, 15–21 Alimentos · 22 Bebidas · 24 Tabacaria · 30 Farmácia · 33 Perfumaria/Cosméticos · 34 Higiene/Limpeza · 39–40 Plásticos/Borracha · 61–64 Vestuário/Calçados · 69–70 Utilidades/Vidro · 73 Ferragens · 84 Máquinas · 85 Elétrico/Eletrônico · 87 Autopeças · 94 Móveis · 95 Brinquedos/Esporte · 96 Papelaria/Diversos. Posições mais específicas (ex.: `4011` Pneus, `3004` Medicamentos, `2203` Cervejas) entram como subsegmento. Palavras iniciais: PARAFUSO, PORCA, ARRUELA → Ferragens; DIPIRONA, AMOXICILINA → Farmácia; RACAO → Pet, entre outras.

### 6.2 `produto_consolidado`

Uma linha por `codigo_barras` que passa em GTIN válido (8, 12, 13 ou 14 dígitos com dígito verificador correto):

`codigo_barras`, `nome_mais_frequente`, `ncm_mais_frequente`, `ncm_concordancia_pct`, `cest_mais_frequente`, `cest_concordancia_pct`, `segmento`, `subsegmento`, `preco_venda_min`, `preco_venda_mediana`, `preco_venda_max` (ignorando preço ≤ 0), `qtd_clientes` (CNPJs distintos), `sistemas` (lista), `primeira_captura`, `ultima_captura`.

Produtos sem EAN válido ficam só em `produto_bruto` / `produto_classificado`.

### 6.3 Planilhas por segmento

Não são geradas por código. Saem de `produto_consolidado` filtrado por `segmento`: painel no **Looker Studio** (online, sempre atualizado) ou "Salvar resultados → Google Sheets" no console. O README de `catalogo-online/` traz as consultas prontas.

## 7. Erros e garantias

| Situação | Comportamento |
|---|---|
| Qualquer falha na captura | aviso no log, migração segue, `.tmp` apagado |
| Captura > 60 s | abortada, aviso no log |
| Disco cheio / pasta sem permissão | idem |
| BigQuery fora / sem internet | arquivo fica em `pendentes/`, reenviado no próximo ciclo |
| Contagem divergente | arquivo **não** é apagado; conta como falha |
| 5 falhas | vai para `erro/`, nunca apagado automaticamente |
| Enviador parado | pendentes acumulam; worker nem percebe |
| Chave inválida | enviador falha e loga; nada é apagado |

## 8. Testes

- **Captura:** H2 em memória com o schema de `banco_novo.sql` (tabelas usadas) e produtos de exemplo → confere campos, JSON válido, gzip, renomeação `.tmp` → `.jsonl.gz`, contagem no nome, 0 produtos não gera arquivo, `DESLIGADO` desliga.
- **Falha não propaga:** conexão fechada, pasta sem permissão, estouro de tempo, cancelado → método retorna normalmente, sem arquivo sobrando.
- **JSON:** escape de aspas, barra invertida, quebra de linha, latin1 acentuado, `NaN`.
- **Enviador:** servidor HTTP falso (`com.sun.net.httpserver`) → sucesso apaga; `outputRows` divergente não apaga; erro incrementa falhas; 5ª falha move para `erro/`; lote já existente só apaga o local; lock impede execução dupla.
- **SQL de segmento:** consulta de teste no BigQuery com casos fixos (`30049099` → Farmácia; `22021000` → Bebidas; NCM vazio + "PARAFUSO SEXTAVADO" → Ferragens; nada → `NAO_CLASSIFICADO`).
- **Não-regressão:** suíte existente do worker e todos os `*Smoke.java` passam sem falha nova; diff do PR mostra `MigracaoEngine.java` com exatamente +1 linha.
- **Ponta a ponta:** uma migração real (ex.: NAVI, 856 produtos) gera o lote, o enviador sobe, `SELECT COUNT(*)` no BigQuery = 856, arquivo local apagado.

## 9. Fora do escopo desta versão

- Preenchimento de IBS/CBS / cClassTrib a partir do NCM (colunas já reservadas).
- Classificação por IA dos `NAO_CLASSIFICADO`.
- Tela de consulta no portal.
- Recuperar migrações anteriores (o H2 delas já foi apagado).
