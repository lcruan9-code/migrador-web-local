---
name: reference_migrador_relatorios
description: Relatórios/dashboards do /admin do migrador vêm dos .log (sem índice paralelo); duração = fila→fim; POI precisa de 5 jars
metadata: 
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-09T11:20:18.264Z
---

Camada de relatórios do migrador (`worker-java/src/.../relatorio/` + `/admin` do portal).

**Fonte única:** os relatórios são derivados dos arquivos de `logs-migracoes/`, com cache em
memória invalidado por `lastModified`+tamanho (`IndiceRelatorio`). Não existe `.jsonl` nem tabela
paralela de propósito — índice paralelo dessincroniza do log e o relatório passa a mentir. Apagar
a pasta zera o relatório, que é o comportamento certo.

**Semântica da duração (contraintuitiva):** `salvarLogMigracao` grava o nome do arquivo com
`job.enfileiradoEm` e a linha `Quando:` com `job.finalizadoEm`. Logo
`duracao = Quando − timestamp do nome` = **entrada na fila → conclusão**. Inclui espera na fila e
**exclui o upload** (que acontece antes do job existir). Origem sem chunks (planilha/excel) não tem
linha `[Upload]` e fica com tamanho 0.

**Excel via POI 5.2.5 no worker:** `lib/` tinha poi + poi-ooxml + poi-ooxml-lite + xmlbeans, mas
POI não escrevia. O conjunto mínimo que funciona exige também `commons-io`, `commons-collections4`,
`SparseBitSet`, `log4j-api` e **commons-compress 1.25.0** (a 1.24.0 quebra em
`putArchiveEntry` — assinatura estreitada). Nenhum código do worker usa commons-compress, então a
troca foi segura. Para não trazer log4j-core, `ExportadorRelatorio` seta
`log4j2.loggerContextFactory=...SimpleLoggerContextFactory` num bloco estático.

**Auth:** `X-Admin-Senha` (painel) OU token de API (`X-Api-Token` / `Bearer`). Tokens ficam em
`api-tokens.json` como SHA-256 + prefixo — o valor em claro só sai na criação. Env
`RELATORIO_TOKENS` aceita tokens fixos. Consumidor externo chama o **portal** (Vercel), que
repassa a credencial via `src/lib/relatorioProxy.ts` — o worker está atrás do túnel.

**Pegadinha de teste:** `run-tests.bat` reescreve o rastreado `worker-java/test-sources.txt` com
caminhos absolutos contendo espaço, e aí `javac @arquivo` falha. Rodar o JUnit à mão listando
`test/**/*.java` e depois `git checkout -- worker-java/test-sources.txt`.
Ver [[reference_migrador_ambientes]].
