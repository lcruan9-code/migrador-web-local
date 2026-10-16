---
name: reference-sief
description: "Sistema SIEF (Firebird 3.0 / ODS 12) — mapeamento origem×destino, schema real, e fix do engine FB3 que faltava no worker"
metadata: 
  node_type: memory
  type: reference
  originSessionId: b57e14ab-fdb8-4e7d-8b1a-661de0b46f68
---

Sistema **SIEF** (PDV/varejo, origem Firebird). Migração criada via /orquestrador-migracao em 2026-06-23.

## ⚠️ FB 3.0 — engine que FALTAVA no worker
SIEF.FDB é **ODS 12.0 = Firebird 3.0**. O `GerenciadorFirebird` já mapeava `ODS 12 → FB30` (e `detectarVersaoPorODS`), mas a pasta `worker-java/FIREBIRD/` só tinha 2.5.9/4.0.6/5.0.3 — **sem FB3**. Foi baixado o portátil oficial `Firebird-3.0.14.33856-0-x64.zip` e extraído em `worker-java/FIREBIRD/Firebird-3.0.14.manual/` (layout ROOT_THREAD: `firebird.exe` na raiz; prioridade 3). Sem isso, NENHUM banco ODS 12 conecta. Outros clientes SIEF/FB3 dependem desse engine estar lá.

## ⚠️ FB 3.0 — security3.fdb precisa ser INICIALIZADO (senão erro "Install incomplete")
O zip portátil do FB3 vem com `security3.fdb` SEM o usuário SYSDBA. Introspecção embedded (isql sem host) funciona sem auth, MAS o worker conecta via jaybird **TCP localhost:3050** como SYSDBA/masterkey → falha com `Install incomplete... CREATE USER [ISC 335545029]`. **Fix (feito 2026-06-23):** criar SYSDBA/masterkey via Srp. Procedimento que funciona (attach direto na security3.fdb NÃO tem privilégio — "CREATE TABLE PLG$SRP failed"): criar um DB temporário como SYSDBA (embedded) e rodar `create or alter user SYSDBA password 'masterkey'` — isso inicializa o `PLG$SRP` na security3.fdb. Verificado por login TCP (`WHOAMI=SYSDBA, ENGINE=3.0.14`). **DEPLOY no servidor:** copiar a pasta `Firebird-3.0.14.manual/` JÁ COM a security3.fdb inicializada (ela carrega o SYSDBA); se recriar do zip limpo, repetir a init. Worker conecta com SYSDBA/masterkey (MigracaoConfig defaults).

## Introspecção (sem servidor)
`isql.exe` embedded do FB3: `& "<...>/Firebird-3.0.14.manual/isql.exe" -u SYSDBA -p masterkey -i query.sql "<db.fdb>"` com `$env:FIREBIRD` apontando pra pasta. SYSDBA/masterkey funciona.

## Decisão de escopo
**SEM contas a receber / pagar** (CONTASRECEBER/CONTASPAGAR existem mas o usuário pediu para não migrar). Steps: Ncm, Unidade, Categoria, Subcategoria, Fornecedor, Produto, Cliente + GRUPO_TRIBUTACAO ('AP', via shared `GrupoTributacaoStep`). Pipeline final padrão: …Produto → AjustePosMigracao → AjusteGeral → GrupoTributacao.

## Schema real (origem Firebird) × .txt
O `.txt` (SIEF PDV) usa nomes MySQL `siaf.*` que batem com as colunas reais (UPPERCASE no FB). Tabelas/colunas-chave:
- **PRODUTOS**: `ID`(int)=codigo, `REFERENCIA`(vc30), `DESCRICAO`(vc40), `COMPLEMENTO`(vc20)→subcategoria, `GRUPO`(vc40)→categoria, `UNIDADE`(vc3), `CLASSIFICACAOFISCAL`(vc20)→ncm(8díg), `CST`(**INT**), `CFOP`(vc5), `CNPJFORNECEDOR`(vc14), `PRECOVENDA`(BIGINT sc-2), `PRECOCUSTO`(DOUBLE sc-2).
- **CLIENTES**/**FORNECEDORES**: campos de endereço são **CHAR fixo (space-padded → TRIM!)**. Cliente: `CODIGO`(int), `CNPJ_CPF`, `NOMEFANTASIA`, `NOMERAZAOSOCIAL`, `LOGRADOURO`, `INSCRICAOESTADUAL`, `NUMERO`, `BAIRRO`, `CEP`, `FONE1/2/3`, `EMAIL`, `CIDADE`, `UF`. Fornecedor: `CNPJ`, `NOMEFANTASIA`, `NOMERAZAOSOCIAL`, `LOGRADOURO`, `NUMERO`, `BAIRRO`, `CEP`, `FONE1`, `CIDADE`, `UF`.
- **ESTOQUES**: `REFERENCIA`+`ESTOQUE`(INT sc-3), tem `FILIAL` mas **só 1 filial** → join simples por referencia OK.
- **CODIGOS_BARRAS**: `REFERENCIA`+`CODIGOBARRAS` (só 2 linhas no dump → quase nenhum produto tem barras).

## Baseline (expectativas de validação)
PRODUTOS=10418 (10399 c/ descrição) · CLIENTES=41 · FORNECEDORES=3 · ESTOQUES=10418(1 filial) · CODBARRAS=2 · DISTINCT GRUPO=16 · UNIDADE=22 · **COMPLEMENTO=1** (subcategoria insere ~0 — ESPERADO, não é falha) · NCM 8díg=383 · **TODOS os 10418 com CST=40** → pelo CASE do .txt: codigotributario `'300'`, cfop `289`.

## produto destino (banco_novo.sql ~L28473)
`produto` tem `id_cst`,`id_cfop`,`id_ncm`,`id_subcategoria`,`id_categoria`,`id_unidade`,`id_fornecedor`,`id_cest`. INSERT do .txt = 14 colunas (codigo,referencia,nome,descricao,preco_venda,preco_custo,estoque,codigo_barras,id_subcategoria,id_fornecedor,id_unidade,id_categoria,id_ncm,id_empresa). O .txt comenta "falta adicionar cest, marca, cst, cfop" — cst/cfop foram portados (CST=40→'300'/cfop 289); cest/marca omitidos (não inventar).

Liga com [[skill_migrador]], [[feedback_isolamento_sistemas]], [[reference_banco_novo_schema]], [[project_migrador_web]].
