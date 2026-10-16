---
name: reference_linkpro
description: "Sistema Link PRO (PostgreSQL 9.5): schema public, mapeamento, fone é array, e como o receber/pagar foi resolvido (set/2026)"
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

Sistema **Link PRO** no worker-java (criado jul/2026). Origem **PostgreSQL 9.5** (`.backup`), pacote isolado `syspdv/linkpro/` + `linkpro/step/`. Template usado: ARPA/LCWEB (Postgres). Ver [[skill_migrador]], [[reference_tributacao_regime]], [[feedback_telefones_campos_proprios]], [[feedback_consumidor_final]].

**Schema:** o `.backup` tem 3 schemas (`audit`, `public`, `sync`); as tabelas do sistema estão em **`public`**. O prefixo `link_pro.` do `.txt` é só o nome do database no processo manual — NÃO existe como schema. `RegistroSistemas`: `new Origem("postgres","public","postgres")`; key do sistema = `linkpro`. Portal: `SISTEMAS` + `SISTEMAS_POSTGRES`.

**Mapeamento (public → lc_sistemas):** produto→produto (+ produto_setor_estoque.qtd_estoque→estoque; prod_cod_barras.**codigo_barra**→referência/alternativos; cean→codigo_barras via substring antes de '/'; desconto_condicional_produto id 3/12→preco_venda2/qtd_minimapv2); cliente→cliente; fornecedor→fornecedor; marca→fabricante; prod_grupo→categoria; prod_subgrupo→subcategoria; prod_unidade→unidade; cod_ncm→ncm; cest→cest; sit_trib_icms_simples→cst/cfop. Cidade por IBGE: `cidade.cod_cidade`→`lc_sistemas.cidades.codigocidade`. Grupo tributação = `GrupoTributacaoStep` compartilhado (procedure NOVOGRUPOTRIB2), NÃO o SQL inline do `.txt`. Exclusões: cliente `Não cadastrado`/`Consumidor`/`Diversos`; fornecedor `FORNECEDOR PADRÃO`; categoria/subcategoria/fabricante `SUBGRUPO PADRÃO`/`SUBGRUPO 01`/`GERAL`. Tributação por regime SIMPLES(cst tab B)/NORMAL(cst tab A), CFOP = id_cst do DESTINO 9|22→355 else 289.

**Pegadinha — `cliente.fone` e `fornecedor.fone` são `varchar[]` (ARRAY):** `getString("fone")` traria `{"...","..."}` e mangleria o telefone. Os steps indexam `fone[1]`→telefone/fone e `fone[2]`→tel_comercial/fax (com fallback escalar defensivo). (Neste 1º cliente os arrays vieram vazios.)

**Receber/Pagar — MIGRADOS desde 25/09/2026** (commit `1c257a8`; a decisão de jul/2026 de deixar manual caiu). `LinkProReceberStep` + `LinkProPagarStep` + `LinkProFinanceiro` (o SQL dos dois lados num arquivo só). Regras confirmadas contra o relatório `Itens.xls` que o cliente extraiu do sistema — **269 títulos, R$ 20.298,15, documento a documento, zero divergência**; pagar 40, R$ 32.199,95.
- Universo = `pc_lancamento_parcela` com `flutuante_destino AND destino_positiva`. Lado pelo `pc_itens.credito_ou_debito` (crédito = receber).
- **Em aberto = `NOT liquidada`**: comparei a coluna com a regra completa da view (liquidação por fonte OU por parcela-filha) nas 4.675 parcelas → **zero divergência**, então não precisa das funções plpgsql.
- **A contraparte é uma cascata**, e quase nunca é direta: dos 269 a receber, **181 chegam ao cliente pela entrega** (`id_exp_entrega` é um id de `negociacao`!), 60 direto, 28 sem contraparte (o próprio sistema mostra "&lt;Não identificado&gt;" — lançamento manual de caixa, não entram). No pagar, 21 dos 40 vêm por `compra.id_fornecedor`. `DISTINCT ON` + `ORDER BY (contraparte IS NULL)` escolhe, entre as fontes do mesmo lançamento, a primeira que identifica alguém.
- `LinkProClienteStep` agora publica `mapaClienteLinkPro` (id_cliente da origem → id do LC); antes não gerava mapa nenhum.

**Contexto histórico (por que ficou de fora até set/2026):**
- A view **`vw_contas_pagar_receber`** É a regra oficial do fornecedor: `valor_ativo` já vem com sinal → **> 0 = contas a receber, < 0 = contas a pagar**; identifica a fonte por `tipo_fonte` (cliente/fornecedor/credor/funcionario) + `id_fonte` (= `cliente.id_cliente` / `fornecedor.id_fornecedor`), sem parse de texto. É uma view gigante (975 KB, dezenas de CTEs) — se um dia for usar, o step deve só fazer `SELECT ... FROM vw_contas_pagar_receber` (o worker restaura o PG, a view fica disponível), NÃO reimplementar.
- **Porém a view filtra `WHERE flutuante_destino AND destino_positiva`** (parcelas de crédito/parcelamento). No 1º cliente ela retornou **0 linhas** porque o negócio é **à vista/caixa**: as 44.142 `pc_lancamento_parcela` são lançamentos contábeis automáticos de venda (`pc_codigo_destino` = plano de contas: `1.1.1.01` Caixa, `1.1.6.01` CMV; obs "Venda - Caixa. Lançamento automático"), com `data_vencimento` NULL, `liquidada=true`, `flutuante_destino=false`. Por isso o `.txt` puxava receber/pagar do **Excel** (colunas `VALOR R$/EMISSÃO/VENCIMENTO/FONTE/DOCUMENTO`, cliente/fornecedor parseados do texto `FONTE`).

**Diagnóstico usado (reutilizável p/ Postgres):** restaurar `.backup` em container `postgres:9.5` (`docker run -d ... ; pg_restore -n public --no-owner --no-acl`), inspecionar colunas via `information_schema.columns`, ver definição de view com `pg_get_viewdef('...', true)`, e checar por que uma view vem vazia lendo os CTEs base (WHERE/joins). Ver [[project_migrador_web]].
