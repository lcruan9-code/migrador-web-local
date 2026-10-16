---
name: reference-athenas
description: "Sistema ATHENAS - WHITELABEL no worker-java: origem Firebird 2.5, tabelas DESTAK/INFORTEC cXXXXXX; mapeamento e decisões"
metadata: 
  node_type: memory
  type: reference
  originSessionId: d4aaff1a-470a-41b0-99bd-5daa266123b5
---

Sistema **ATHENAS - WHITELABEL** adicionado ao worker-java em 2026-06-22 (key portal/fabrica `athenas`, pacote isolado `br.com.lcsistemas.syspdv.athenas`). Origem **Firebird 2.5 (ODS 11.2)**.

**Naming DESTAK/INFORTEC (cXXXXXX):** as tabelas de origem usam código numérico, não nome. Mapeamento descoberto pelo `1 - SCRIPT.txt`:
- `C000025` = PRODUTO (principal) · `C000017` = GRUPO→categoria · `C000018` = SUBGRUPO→subcategoria
- `C000009` = FORNECEDOR · `C000019` = MARCA/fabricante (não migrado) · `C000007` = CLIENTE
- `C000049` = RECEBER · `C000046` = PAGAR · `C000100` = ESTOQUE (codproduto→produto.estoque)

**Decisões da migração (fonte = script legado MySQL, não o GFIL):**
- FK resolvidas em memória (origem Firebird somente-leitura; NÃO replicar os `ALTER/UPDATE` do script MySQL).
- `id_fabricante` deixado NULL (script não popula); AjustePosMigracaoStep trata nulos.
- CST: NORMAL = `cst.codigotributario = SUBSTRING(cst,2,2)` tabela 'A'; SIMPLES = `csosn` tabela 'B'. id_cfop = 355 se id_cst∈{9,22}, senão 289.
- `unidade.descricao` truncada a 6 chars (regra do worker); lista de valores-lixo zerada.
- `cliente.obs` mantido em `fit(obs,100)` — coluna real é varchar(100) em banco_novo.sql; o `alter ... obs varchar(150)` do script NÃO foi aplicado (mudaria schema global).
- `pagar.data_pag` (PAGAS) lê `C000046.data_pagamento` via `probeColumns`/`pick` (fallback vencimento→hoje).
- GrupoTributacao: usa o **`syspdv.step.GrupoTributacaoStep` COMPARTILHADO** (porte oficial da NOVOGRUPOTRIB2), igual arpa/salepro/conectpdv — o `AthenasGrupoTributacaoStep` custom (modelado no GFIL pré-update) foi REMOVIDO em 2026-06-22 por divergir da estrutura nova. As tabelas de tributação novas (`cclasstrib*`) e `produto.pode_saneamento_fiscal` são populadas pelo `AjusteGeralStep` compartilhado (já no pipeline). Ver [[feedback_isolamento_sistemas]].

**Lição do run real (base salomão, 2026-06-22):** nas tabelas DESTAK cXXXXXX, colunas que parecem numéricas (`codigo`, `codgrupo`, `codsubgrupo`, `codfornecedor`, `codcliente`, `situacao`, `usa_balanca`, `cod_municipio_ibge`) são **VARCHAR** e podem vir vazias/não-numéricas → `rs.getInt()` lança Jaybird "Error converting to int". Se fora do try por linha, aborta o step. CORREÇÃO aplicada em todos os Athenas*Step: helper `iCol(rs,col)` em `AthenasStepBase` (lê String + `numVal`); códigos gravados em coluna VARCHAR destino (numero_Cartao, produto.codigo) lidos como String via `sCol` (preserva alfanumérico/zeros); chaves de mapa FK normalizadas com `numVal` nos dois lados.

Construído sob o protocolo [[skill_migrador]] + orquestrador-migracao (Migração→Validação→Correção). Status 2026-06-22: build verde, `validar_colunas.ps1` verde (Camada 1), Validação APROVADO; run real corrigido (int-conversion blindado em todos os steps). **A verificar no próximo run:** Categoria e Fornecedor vieram ins=0 (conferir se a base salomão realmente não tem grupos não-GERAL/PADRAO nem fornecedores, ou se é filtro). Camada 2 (origem×destino) não existe. Ver [[feedback_isolamento_sistemas]].
