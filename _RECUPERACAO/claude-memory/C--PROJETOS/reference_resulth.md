---
name: reference_resulth
description: "Sistema RESULTH (RESULT BUSINESS) — Firebird 2.5 ODS 11.2 dialeto 1: mapeamento, pacote isolado resulth/, decisões e recon"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-07-29T12:46:20.052Z
---

**RESULTH / RESULT BUSINESS** — novo sistema de migração no worker-java (jul/2026). Origem **Firebird 2.5** (ODS 11.2, page 4096, **dialeto 1**, charset NONE), arquivo `.FB` (~1.86GB no cliente Vale do Sol). Firebird é o tipo default → NÃO precisa de entrada em RegistroSistemas. Fonte de verdade do mapeamento: `G:\...\Script\RESULTH\2 - SCRIPT NOVO.txt` (MySQL-dialect contra staging `resulth`; portado para os nomes reais MAIÚSCULOS do FB).

**Pacote isolado:** `syspdv/resulth/` — `MigracaoResulth` (implements AdaptadorMigracao) + `resulth/step/` com `ResulthStepBase` + 11 steps (Categoria, Subcategoria, Ncm, Cest, Fabricante, Unidade, Fornecedor, Produto, Cliente, Receber, Pagar). Tail compartilhado: AjustePosMigracaoStep, AjusteGeralStep, GrupoTributacaoStep (NOVOGRUPOTRIB2, UF do config). Wire-up: case `"resulth"` em FabricaMigracao + entry no array SISTEMAS do portal (grupo firebird, sigla RB, arquivo ".FB / .FDB"). Espelha o padrão **GFIL**.

**Mapa origem→destino (essência):**
- Categoria ← GRUPROD.DESCRICAO (exceto Padrao/Diversos/Geral). Subcategoria ← SUBGRUP.DESCRICAO usada por produtos (id_categoria fixo=1, como o .txt). Ncm ← CLASFISC.CODIGONCM (8 díg). Cest ← PRODUTO.CODCEST (7 díg). Fabricante ← CADFABR.DESCRICAO. Unidade ← PRODUTO.UNIDADESAIDA (mantém as 36 fixas, delete id>36).
- Produto ← PRODUTO: codigo=CODPROD, codigo_barras=REFERENCIA, nome=DESCRICAO, descricao=DESCRICAO2, precos PRECO/2/3/4/PROMO, trib_icmsaliqsaida=ALIQICMSREG00. FKs resolvidas em Java (prepare carrega lookups do destino + origem), igual GfilProdutoStep.
- **Tributação:** PRODUTODETALHE por CODPROD → trib_pissaida=PIS_CST, pisaliq=ALIQPIS, cofinssaida=COFINS_CST, cofinsaliq=ALIQCOFINS. id_cst = cst.codigotributario derivado do CODCSOSN (len4 → substr(2,3), senão '102') buscado na tabela **B (SIMPLES)** com fallback A — cliente é SIMPLES (regime do portal); alinhado a [[reference_tributacao_regime]] (lê o CSOSN real da origem, não heurística). id_cfop = CASE CODCSOSN '060'/'0500'→355 ELSE 289. Produtos sem PRODUTODETALHE ficam com cst/cfop nulos (INNER JOIN do .txt → AjusteGeral aplica default).
- **Estoque (DESVIO do .txt):** COMPPROD tem PK (CODPROD, CODEMPRESA, **CODGRADE**) → várias linhas/produto; agrego por CODPROD: SUM(ESTOQUE) (negativo→0), MAX(ESTMINIMO/ESTMAXIMO/PRECOCUSTO/PRECOMEDIO). O join ingênuo do .txt multiplicaria linhas.
- Cliente ← CLIENTE: numero_cartao=CODCLIENTE (chave FK do Receber), obs concatenada (fit 100). Fornecedor ← FORNECE.
- **Telefone (regra obrigatória):** fornecedor.fone/fax e cliente.telefone/tel_comercial/fax vão nos CAMPOS PRÓPRIOS via limparTelefone (o .txt jogava só na obs) — ver [[feedback_telefones_campos_proprios]]. obs fica complementar.
- **FK sem alterar destino (DESVIO):** o .txt adiciona coluna `fornecedor.codigo` (inexistente) só p/ FK do Pagar; aqui uso mapas em memória `ctx.put("mapaFornResulth"/"mapaCliResulth", Map<String,Integer>)` (chave = código trimado) — evita ALTER no destino e overflow de int ([[feedback_leitura_numerica]]). Receber ← DOCUREC (SITUACAO IN '1','3'), Pagar ← DOCUPAG (idem). valor_original = VALORDOCTO-(VALORPAGO+VALORDESC).

**Recon do FB (técnica reutilizável p/ FB 2.5 travado por versão):** o server FB de 3050 era mais novo (rejeita cliente 2.5 e não abre ODS 11.2). Subi o **fbserver.exe 2.5 bundled** numa porta própria: backup do `FIREBIRD/Firebird-2.5.9.manual/firebird.conf`, adiciona `RemoteServicePort = 3099`, `fbserver.exe -a`, `isql -x localhost/3099:<arquivo> > ddl.sql` (extrai DDL completa), depois `taskkill /IM fbserver.exe` + restaura o conf. `gstat -h <arquivo>` dá ODS/page/dialeto sem servidor. Domínios do FB embutem o tamanho no nome (VARCHAR30, CHAR6, NUMERICO, DATA).

**Validação (orquestrador, Camada 1):** build.bat OK (13 classes resulth), `validar_colunas.ps1` = 0 problemas novos. Camada 2 (origem×destino) = teste do Ruan no site (worker reiniciado + upload do .FB). Ver [[skill_migrador]], [[project_migrador_web]], [[feedback_isolamento_sistemas]].
