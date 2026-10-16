---
name: reference_esystem
description: "Sistema ESYSTEM / AMAZON SYSTEM (AM GERENCIADOR) — SQL Server .MDF+.LDF, schema dbo: produto/cliente/fornecedor + receber, SEM pagar, CST por regime"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-07-23T17:51:47.554Z
---

**ESYSTEM / AMAZON SYSTEM** (aka AM GERENCIADOR) — sistema de migração no worker-java (criado jul/2026 via `/orquestrador-migracao`). Origem **SQL Server** via **par .MDF+.LDF** (attach, como o VR System), schema `dbo`, banco anexado "esystem". Ver [[skill_migrador]], [[reference_hiper]], [[reference_sicnet]], [[reference_tributacao_regime]], [[feedback_consumidor_final]].

**Infra:** .MDF+.LDF já suportado (attach via `GerenciadorSqlServer.anexarMdf`). O MDF é **SQL Server 2025 (v998)** → depende da imagem `2025-latest` (default do worker já subiu p/ 2025 por causa do [[reference_hiper]]). `RegistroSistemas` `MAP.put("esystem", new Origem("sqlserver","dbo","esystem"))`; `FabricaMigracao` case `esystem`; portal dropdown "ESystem / Amazon System" + `SISTEMAS_SQLSERVER.add("esystem")` (aceita par .mdf+.ldf).

**Pacote isolado** `br.com.lcsistemas.syspdv.esystem` (+ `.esystem.step`): MigracaoEsystem + EsystemFornecedor/Unidade/Categoria/Fabricante/Ncm/Cest/CstCfop/Produto/Cliente/Receber Step + EsystemCidadeResolver. Compartilhados: AjustePos/AjusteGeral/GrupoTributacao.

**Origem (dbo)** — o script "2 - SCRIPT NOVO 2.txt" usa schemas MySQL `goes` (cadastros) + `goes2` (financeiro), mas **no SQL Server tudo está em dbo** do mesmo MDF:
- `produto`: cdproduto, descricao, barra(VAZIO — usar tabela `barra`), base(preço venda), custo, precominimo(→preco_venda2), custo(→preco_custo), customedio, preco3/4, desconto, comissao, tecnica(→referencia), lote(→pode_lote S/N), minimo/maximo, pis/cofins(alíq), codpis/codcofins(CST pis/cofins), classificacao(NCM 8díg), cest, cst(CSOSN "0400"...), vltrib(icms alíq), localizacao(→local), cdfab(→fornecedor), unvenda(→unidade cdund), cdcat(→categoria), marca(→fabricante texto).
- `barra`: cdproduto, barra (código de barras real; só 45 produtos têm).
- `movest`: cdprod, quant, cdest, tipo → **estoque = SUM(quant) WHERE cdest=1 AND tipo=1** (7711, 1 por produto).
- `fornecedor` (cdfor, nome, fantasia, cgc, ie, contato, fone, fax, cdcidade...), `cliente` (cdcliente, nome, fantasia, cgc, ie, natureza[FISICA/JURIDICA], data, telefones, fax, contato, praca, referencia, im, numero, cdbairro, cdcidade), `bairro` (cdbairro→nome), `categoria` (cdcat, descricao), `unidade` (cdund, descricao, fator), `cidade` (cdcidade, cdibge), `titulo` (=goes2, receber: cdcliente, cdpedido, total, pago, emissao, vencimento).

**Mapeamento (fiel ao script):** fornecedor: nome=IF(fantasia='',nome,fantasia), razao_social=IF(len(cgc)=14,nome,''), cgc só dígitos ('0'→''), obs bloco CONTATO/FONE/FAX + telefones nos campos próprios (fone/fax). Cliente: numero_cartao=cdcliente, rg/ie trocam por natureza (JURIDICA→ie em ie; senão ie em rg), tipo J/E/F, bairro via cdbairro→bairro.nome, referencia=praca+' - '+referencia, telefone←telefones/fax←fax + obs. Produto: codigo=cdproduto, codigo_barras da tabela `barra` (blank se >14, o resto vai p/ referencia), estoque do `movest`. **CST por REGIME** (SIMPLES→tabela B: cod=vazio?'102':substr(cst,2,3) — "0400"→"400"; NORMAL→tabela A: normaliza 0102/0/0101→00,0500→60, cod=len3?substr(2,2):cst); id_cfop=id_cst(destino) 10|22→355 senão 289 (ver [[reference_tributacao_regime]]). Endereço por **IBGE** (cidade.cdibge→codigocidade), default da tela. **Receber**: titulo saldo=round(total,2)-round(pago,2)>0,02, id_cliente por cdcliente→numero_cartao.

**Decisões:** (1) **SEM contas a pagar** — pedido do Ruan E a tabela pagar NÃO está no MDF (veio de Excel do QB no script). (2) receber SIM (154 em aberto). (3) coluna `estoque` do produto é código, não saldo → saldo vem do movest.

**Contagens (MDF real esystem, attach em SQL 2025):** produto 7711, fornecedor 156, cliente 1943 (FISICA 1895/JURIDICA 48), categoria 427 distinct, unidade 22, receber em aberto 154, barra 45, movest(cdest1/tipo1) 7711. Sem CONSUMIDOR. cidade.cdibge só 26/69 preenchidos (resto cai no default da tela).

**FIX CST/figura tributária (jul/2026, feedback do cliente):** o CST NÃO vem de `produto.cst` (está "0400" na maioria — errado). Vem da **FIGURA TRIBUTÁRIA**: `produto.codfig` → `dbo.CABFIGTRIBUTARIA` (2 figuras: codfig 1="VENDA TRIBUTADA 0102", codfig 2="VENDA NAO TRIBUTADA 0500"). O `EsystemProdutoStep.carregarFiguras()` lê CABFIGTRIBUTARIA e extrai o CST do FINAL da descrição por regex `(\d{3,4})\s*$` (0102/0500); `cstSource = figura[codfig]` (fallback produto.cst) → `resolverCst` (SIMPLES sub(2,3): 0102→102, 0500→500). Resultado: 5246 produtos CST 500, 2465 CST 102 (as 2 figuras). ICMS aliquota mantida (=vltrib; cliente tem ICMS 0). Tabela `FIGTRIBUTARIA` (detalhe por produto/uf) NÃO reflete a figura atual — usar CABFIGTRIBUTARIA via codfig. codfig pode vir float ("2.0") → `limpaCodfig` remove ".0".

**Status jul/2026:** build worker verde + pente fino verde (0 novos, `data_cadastro`/`local`/`trib_*` OK); SQL de origem de todos os steps executado contra o MDF real (contagens certas, JOIN cliente×bairro sem multiplicar, receber 154); CST corrigido p/ figura (5246×500 + 2465×102). Falta reteste E2E no site (Ruan sobe worker, seleciona "ESystem / Amazon System", envia o par .MDF+.LDF, cidade/UF default + regime; precisa imagem mssql 2025 no host).
