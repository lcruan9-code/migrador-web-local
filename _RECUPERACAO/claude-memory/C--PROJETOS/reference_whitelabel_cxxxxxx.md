---
name: reference-whitelabel-cxxxxxx
description: "Motor único whitelabel (padrão cXXXXXX DESTAK/INFORTEC) no worker: 29 marcas, projeção adaptativa, athenas absorvido"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-16T18:06:44.292Z
---

Família **WHITELABEL** no worker-java (pacote `br.com.lcsistemas.syspdv.whitelabel`, criada em 16/09/2026). Um único motor atende **29 marcas** do padrão DESTAK/INFORTEC, onde as tabelas de origem se chamam `cXXXXXX`.

**A medição que decidiu a arquitetura.** Levantando os 27 scripts em `D:\servidor\MIGRAÇÃO\...\Script\*` que citam `c000025`, a **numeração das tabelas é idêntica nos 27**: C000007 cliente · C000009 fornecedor · C000017 grupo · C000018 subgrupo · C000019 marca · C000025 produto · C000046 pagar · C000049 receber · C000100 estoque. Nenhuma marca chama a mesma coisa por outro número. O que varia são as **colunas** e quais entidades o script daquele cliente contemplou.

Por isso: **motor único + registro de marcas** (`MarcaWhitelabel` = lista chave→nome), não 29 pacotes. Não existe código por marca — se passar a existir, a decisão muda. O `athenas` era esse motor amarrado a uma marca e foi **absorvido** (pacote removido; a chave continua roteando). Ver [[feedback_isolamento_sistemas]] — a exceção foi combinada com o Ruan.

**Projeção adaptativa** (`EsquemaWhitelabel`): sonda `SELECT * ... WHERE 1=0` e monta cada campo como `coluna AS apelido` ou `CAST(NULL AS tipo) AS apelido`. O CAST é obrigatório — Firebird recusa `NULL` sem tipo na lista do SELECT. **Confirmado contra Firebird 2.5.9 real**, não só em teoria.

**Provas na base real do MASTERSYS** (BASE.FDB, 2,49 GB, 35.596 produtos):
- as 9 tabelas do padrão existem;
- `precoatacado1` **não existe** — era coluna fixa no SELECT do athenas, que teria quebrado em "Column unknown";
- `classificacao_fiscal` tem **0** NCMs válidos e `ncm` tem **26.759**. O athenas lia sempre `classificacao_fiscal` → migraria 35.596 produtos sem NCM, **em silêncio**. Daí o `WlNcmStep` escolher a coluna **contando** os válidos (o próprio script manda "VERIFICAR QUAL TEM MENOS null") e publicar a escolhida no contexto para o ProdutoStep usar a mesma;
- fornecedor/pagar vêm com 0 linhas nessa base: step com ins=0 ali é fiel, não defeito.

**Decisão a revisar:** o CFOP. Os scripts trazem `id_cst IN (9,22)`, `(10,22)` e `(10,21)` → 355. São ids do seed `cst`, que envelheceu. No seed atual id 9='60' e id 22='500' (ICMS já cobrado por ST, o mesmo conceito nos dois regimes); id 10='61' é monofásica de combustível. O motor ancora no **código tributário** '60'/'500', não no id.

**O que o motor ganhou sobre o athenas:** FabricanteStep (C000019) e CestStep; telefone em campo próprio (ver [[feedback_telefones_campos_proprios]]); balcão fora (ver [[feedback_consumidor_final]]); tributação pelo **regime do portal** e não por heurística (ver [[reference_tributacao_regime]]); escada de preços por prioridade.

**Pendente:** `sige`, `maissimples` e `martesys` estão roteadas no worker mas fora do seletor do portal — o catálogo diz "origem a confirmar" e não dá para saber que arquivo pedir.

**Armadilha do portal encontrada aqui:** `SISTEMAS_UI` concatena implementados + catalogados e o `Object.fromEntries` faz o ÚLTIMO vencer — promover para `SISTEMAS` sem tirar de `SISTEMAS_CATALOGADOS` fazia `estaImplementado()` dizer NÃO. Corrigido com precedência explícita. Ver [[reference_catalogo_sistemas]].
