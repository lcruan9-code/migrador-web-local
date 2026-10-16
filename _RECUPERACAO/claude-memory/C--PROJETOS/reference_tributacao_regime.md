---
name: reference_tributacao_regime
description: "Padrão worker — tributação do produto (id_cst/id_cfop) deve ramificar pelo REGIME do portal, nunca por heurística"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-07-29T19:23:11.653Z
---

**Regra geral (todos os sistemas do worker-java):** a definição de `id_cst`/`id_cfop` do produto deve seguir o **regime tributário selecionado no portal**, não uma heurística "tenta um, senão o outro".

## Infra (já existe end-to-end, NÃO recriar)
- Portal `page.tsx`: seletor "Regime Tributário" (SIMPLES/NORMAL) → envia `regime` no request.
- `syspdv.AppWorker` (~linha 1270): `c.setRegimeTributario(regime)` (uppercase, default SIMPLES).
- `MigracaoConfig.getRegimeTributario()` (syspdv e host_hotline).
- No ProdutoStep: `boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());`
- **Sistemas com PONTE de config** (ex.: HOST/HOTLINE via `MigracaoHostHotline`) precisam copiar o regime na ponte (`hhCfg.setRegimeTributario(src.getRegimeTributario())`) — senão o step vê sempre o default. Sistemas sem ponte (SYSPDV e os de `syspdv/[sistema]/`) recebem o config direto.
- Já usam o padrão: ArpaProdutoStep, TridoProdutoStep, VrSystemProdutoStep, gdoor, EsystemProdutoStep, RmProdutoStep; corrigidos 2026-06-30: HOST/HOTLINE e SYSPDV.
- **PRODO — corrigido jul/2026:** `ProdoProdutoStep` lia `CSOSN` e `CSTICMS` (colunas separadas) e aplicava SIMPLES primeiro, mas o bloco NORMAL **sobrescrevia sempre que havia CSTICMS** ("NORMAL prevalece se presente") → em SIMPLES entregava o CST 41 (CSTICMS 400→'41'/tabela A). Fix: ramificar por `getRegimeTributario()` (`if (simples) csosn→cstB else csticms→cstA`), sem um regime invadir o outro; fallback final coerente com o regime (SIMPLES '102'/B, NORMAL '00'/A). Padrão espelhado do EsystemProdutoStep.resolverCst.

## A regra do mapeamento vem do .txt de CADA sistema
SIMPLES sempre liga pelo **CSOSN** na `lc_sistemas.cst` tabela `'B'`; NORMAL liga pelo **CST** na tabela `'A'`. Os detalhes (default do csosn, quais CFOP viram 355) são do `.txt`. Exemplos reais:
- **HOST** (csosn/cst direto no produto): SIMPLES→csosn/B (CFOP 355 p/ 60,500); NORMAL→cst tratado (3 díg tira o 1º, vazio='00')/A (CFOP 355 p/ csosn 60,500,560,260,160).
- **SYSPDV** (via tabela `tributacao`/`trbid`): SIMPLES→`trbcsosn` (default '102')/B (CFOP 355 p/ 60,500); NORMAL→`trbtabb`/A — **CFOP 355 quando o id_cst do DESTINO é 9 ou 22** (o `.txt` faz `CASE id_cst`, valor recém-setado = c.id; NÃO comparar com o código de origem). `aliq_icmssaida`←`trbalq`.

## Armadilha
No `UPDATE ... SET p.id_cst=c.id, p.id_cfop=CASE id_cst WHEN 9...` do MySQL, o `id_cst` do CASE é o valor JÁ atribuído (c.id, id do destino), não a coluna de origem. Traduzir para Java comparando `idCst` (resultado do mapa), não o código-fonte.

Ver [[reference_host_hotline]], [[skill_migrador]].
