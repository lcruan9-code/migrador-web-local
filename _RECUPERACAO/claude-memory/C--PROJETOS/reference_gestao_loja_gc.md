---
name: reference_gestao_loja_gc
description: Sistema GESTÃO LOJA / GC Sistemas (PostgreSQL .backup, schema public, sufixo por tabela): contas a receber em ctasrec com saldo = valor − deduções, e as 3 lacunas do script
metadata:
  type: reference
---

# GESTÃO LOJA / GC SISTEMAS — PostgreSQL (`.backup`, schema `public`)

Chave no portal e no worker: **`gestaoloja`**. Entrou no worker em 08/10/2026 (commit `26e7655`); antes era "incompleto" no catálogo.

**Origem.** `.backup` do `pg_dump` custom — header `PGDMP`, com o nome do banco e a versão em texto (no cliente de referência: banco `Donadi`, **PostgreSQL 9.6**), 217 tabelas no `public`. O `GerenciadorPostgres` já cobre. **Toda coluna tem sufixo da tabela**: `_cli`, `_prod`, `_car`, `_cap`, `_und`, `_for`, `_rfiscal`.

**Contas a receber = `ctasrec`** (contas a pagar = `ctaspag`, cobrança = `ctascob`). A regra saiu do relatório que o próprio GC exporta ("RELATÓRIO FINANCEIRO DE CONTAS A RECEBER - TÍTULOS EM ABERTO", .xlsx):

- **em aberto é `sit_car = 1`** (quitado é `2`, sempre com `datpg_car` preenchido; o filtro mantém os dois);
- **o valor do título é o SALDO**: `val_car + jur_car + desp_car − dedu_car − desc_car`. A **dedução é a baixa parcial** — migrar `val_car` puro cobraria de novo o que o cliente já pagou (no cliente de referência, R$ 3.668,50 em 7 dos 111 títulos). A conta fecha em 111/111 linhas do relatório;
- ligação por `cli_car` → `cliente.id_cli`, que o step guarda em `numero_cartao`.

**As 3 lacunas do script do setor** (corrigidas nos steps):
1. **`id_cst`/`id_cfop`**: o produto aponta para uma regra em **`regrafiscal`** (`reg_fiscal_prod` → `cod_rfiscal`), que traz `csticms_rfiscal` e `cfop_rfiscal`. Sem `id_cst` o `GrupoTributacaoStep` (INNER JOIN em `cst`) gera **zero** grupo.
2. **NCM/CEST/categoria/fabricante/fornecedor** ficavam de fora, todos com dado na origem. A hierarquia é **`secao` → `grupo`** (o grupo declara sua seção em `sec_grp`) → categoria/subcategoria do LC.
3. **Telefone do cliente**: o script monta a obs com `concat('TELEFONE: ','\nCELULAR: ','\nFAX: ')` — **só os rótulos, sem os valores**. `tel1_cli`/`tel2_cli` → `telefone`/`tel_comercial`. Cidade passa a sair do `ibge_cli` (307 de 308) no lugar do JOIN por nome + UF.

**Estoque** vem de `estoque` com **`local_est = 1`** (a origem tem dois locais, com os mesmos produtos nos dois).

**Banco de referência (Donadi, Gov. Nunes Freire/MA, out/2026):** 990 produtos (todos com NCM, CST, fornecedor e unidade; 746 com EAN; 345 com CEST), 308 clientes, 43 fornecedores, 7 seções, 2 grupos, 2 marcas, 19 unidades, 139 grupos de tributação. Tributação: `102/5102` em 610 e `500/5405` em 380. Receber: **111 títulos, R$ 40.583,00, 17 clientes** — idêntico ao relatório, cliente a cliente.

**Contas a pagar ainda não migra** (declarado em `SISTEMA_GRUPOS_INDISPONIVEIS`): `ctaspag` tem 58 títulos em aberto (`sit_cap = 1`, R$ 21.363,39) com a mesma estrutura do receber — falta só um relatório do cliente para servir de gabarito.

Relacionado: [[skill_migrador]] [[reference_tributacao_regime]] [[feedback_telefones_campos_proprios]] [[reference_hera]] [[reference_catalogo_sistemas]]
