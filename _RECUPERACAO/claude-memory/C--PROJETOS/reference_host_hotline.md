---
name: reference_host_hotline
description: "Sistema HOST/HOTLINE (Firebird) — pacote isolado auto-contido, ponte de config, regime tributário e telefones"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

Sistema **HOST - HOTLINE** (origem Firebird `.FDB`), key no portal/FabricaMigracao = `hotline`.

## Estrutura (não-óbvia)
Pacote **isolado e auto-contido**: `br.com.lcsistemas.host_hotline` — tem `core/`, `engine/`, `firebird/`, `sql/`, `step/`, `config/`, `ui/` PRÓPRIOS, inclusive um `StepBase` próprio e seu próprio `resource/banco_novo.sql`. NÃO segue o layout `syspdv/[sistema]/` dos demais (ver [[feedback_isolamento_sistemas]]). Os `Clipp*Step` dentro do pacote são código morto (não entram no `buildSteps()`).

Roteamento: `FabricaMigracao` do syspdv (case `"hotline"`) → `MigracaoHostHotline`, que faz **PONTE**: recebe `syspdv.core.MigracaoContext` e cria um `host_hotline.core.MigracaoContext` reusando as conexões já abertas. **A ponte (construtor) DEVE copiar todos os campos de config relevantes** — bug histórico: esquecia `regimeTributario` (corrigido 2026-06-30).

## Regime tributário (produtos.cst vs produtos.csosn)
`host.produtos` tem 2 colunas: `cst` (Regime Normal) e `csosn` (Simples). O regime é escolhido no portal (seletor SIMPLES/NORMAL, já existente) e o `ProdutoStep` ramifica (corrigido 2026-06-30, antes usava heurística "NORMAL vence"):
- **SIMPLES** → `mapaCstB` (join `csosn` na `lc_sistemas.cst` tabela `'B'`); CFOP 355 p/ csosn 60/500, senão 289.
- **NORMAL** → `mapaCstA` (join `cst` tratado: 3 díg tira o 1º, vazio='00', na tabela `'A'`); CFOP 355 p/ csosn 60/500/560/260/160, senão 289.
`CstCfopStep` monta SEMPRE os dois mapas (A e B); o regime decide em runtime. Padrão idêntico ao ArpaProdutoStep/TridoProdutoStep/VrSystemProdutoStep (`getRegimeTributario()`).

## Telefones (corrigido 2026-06-30)
Antes iam só para `obs`. Agora nos campos próprios via `limparTelefone(x,14)`:
- **cliente**: `telefone`←FONE, `tel_comercial`←CELULAR, `fax`←CELULAR2 (obs mantida).
- **fornecedor**: `fone`←FONE, `fax`←FAX (CELULAR fica na obs — sem campo próprio).
O StepBase do host_hotline ganhou `fit(v,maxLen)` em 2026-06-30 (não tinha; o dos demais sistemas tem). `razao_social`/`bairro` do cliente: o `.txt` ampliava a coluna p/ varchar(100); no worker optou-se por `fit()` ao tamanho do schema (80/45).

Ver [[skill_migrador]] e [[skill_orquestrador_migracao]].
