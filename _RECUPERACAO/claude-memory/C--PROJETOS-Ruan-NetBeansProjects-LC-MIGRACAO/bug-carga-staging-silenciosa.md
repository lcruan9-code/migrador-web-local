---
name: bug-carga-staging-silenciosa
description: Por que a migração dizia "sucesso" sem gravar nada — strict mode e charset no carregamento do dump
metadata:
  type: project
---

**Sintoma clássico do LC_MIGRACAO: "rodou mas não alterou nada no banco".** Três causas
independentes, todas no carregamento do dump para o staging (FASE 1), corrigidas em 2026-09-29.

1. **sql_mode estrito na FASE 1.** O `SET SESSION sql_mode=''` existia, mas no
   `MergeScriptBuilder` (FASE 2) — *depois* do `StagingLoader`. Com o servidor em
   `STRICT_TRANS_TABLES` (padrão do MySQL 5.5 instalado), um único INSERT do dump com
   imperfeição comum (coluna sem default → 1364, `''` em coluna numérica → 1366, data
   `0000-00-00`) era rejeitado **inteiro**. Como dumps usam extended-insert, isso é a
   tabela toda. Corrigido: `sql_mode=''` agora em `MigrationEngine.criarStaging()`.

2. **Falha de INSERT virava aviso.** O loader registrava `addAviso` e seguia; o motor
   terminava com `SUCESSO: true` e zero linhas, com o aviso perdido entre outros 27.
   Corrigido: `StagingLoader.ehStatementDeDados()` — INSERT/REPLACE/CREATE TABLE
   rejeitado agora lança SQLException e aborta. Statements não-dados (LOCK/ALTER)
   continuam como aviso.

3. **Charset fixo ISO-8859-1.** `DUMP_CHARSET` era constante. **Todos os 21 dumps reais
   de `C:\1-TABELAS` são UTF-8** — liam-se como latin1 e gravavam mojibake
   ("CONSTRUÇÃO" → "CONSTRUÃ‡ÃƒO"). Corrigido: `detectarCharset()` tenta decodificar
   como UTF-8 estrito (BOM ou `CharsetDecoder` em REPORT); malformado → ISO-8859-1.
   O charset detectado aparece no log da FASE 1.

**Como reproduzir o cenário que expôs tudo:** dump só com `cliente` (mysqldump sem
`--default-character-set`) migrado para destino populado → antes: 0 clientes + "sucesso";
depois: 627 clientes. Ver [[bug-remap-sem-mapa]], que é o outro caminho para o mesmo sintoma.
