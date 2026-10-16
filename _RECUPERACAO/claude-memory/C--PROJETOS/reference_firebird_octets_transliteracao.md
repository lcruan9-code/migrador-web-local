---
name: reference_firebird_octets_transliteracao
description: "Firebird 'Cannot transliterate character' (ISC 335544565) ao ler texto legado: castar coluna p/ CHARACTER SET OCTETS na SQL + decodificar via StepBase.octets() (WIN-1252 leniente)"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-08-12T14:24:14.848Z
---

**Sintoma:** ao migrar sistema Firebird, um step falha com `arithmetic exception, numeric overflow, or string truncation; Cannot transliterate character between character sets [SQLState:22018, ISC error code:335544565]` na LEITURA de uma tabela (ex.: TB_FORNECEDOR). Outros steps do mesmo banco passam — é **dado legado com bytes fora do WIN-1252** só naquela(s) tabela(s).

**Causa raiz:** a conexão usa `charSet=Cp1252` (WIN1252). No fetch, o Firebird transliterata a coluna (charset NONE/origem) → WIN1252 e estoura quando um byte não é válido em WIN1252. O erro acontece no `rs.next()`/fetch — **mudar getString ou o charset da conexão NÃO resolve** (a transliteração é no wire, e a conexão é compartilhada por todos os sistemas em `MigracaoConfig.buildUrlOrigem` → não trocar globalmente).

**Correção (isolada por step):** castar cada coluna de TEXTO para OCTETS na própria consulta e decodificar os bytes crus em Java:
- SQL: `CAST(COLUNA AS VARCHAR(n) CHARACTER SET OCTETS) AS COLUNA` (CAST trunca em silêncio, sem erro; usar n ≥ tamanho de origem/destino). Colunas numéricas/data ficam como estão.
- Java: helper compartilhado **`StepBase.octets(rs, "COLUNA")`** → `new String(rs.getBytes(col), Charset.forName("windows-1252")).trim()` (leniente, nunca lança; "" se nulo). Substitui `s(rs.getString(col))`; segue funcionando dentro de `extrairNumeros(...)`/`fit(...)`.

**Verificação barata:** probe standalone conectando ao FDB real (SYSDBA/masterkey) rodando (a) SELECT original → reproduz o erro, (b) SELECT com OCTETS → conta linhas + amostra decodificada. Feito no ACMIL: Fornecedor 339, Cliente 266, Produto 3062 OK; um produto tinha `PACH�` (byte inválido) agora tratado.

Aplicado no [[reference_acmil]] (AcmilFornecedorStep/ClienteStep/ProdutoStep, commit c2c6c0d, branch feature/lcweb-xml). Proativamente hardening os 3 steps que leem texto da origem, pois cada re-teste é upload de 320MB. Reutilizável em qualquer sistema Firebird legado. Liga com [[feedback_leitura_numerica]] (leitura defensiva) e [[skill_migrador]]. Não subir até o Ruan pedir ([[feedback_git_local_only]]).
