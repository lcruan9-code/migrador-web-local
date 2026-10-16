---
name: feedback-isolamento-sistemas
description: "Cada sistema do worker-java deve ter pasta/pacote e steps próprios; reusar só StepBase + núcleo, nunca steps de negócio de outro sistema"
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

No worker-java do Migrador Web, **cada sistema de origem deve ser ISOLADO**: pasta/pacote próprio (ex.: `br.com.lcsistemas.syspdv.gfil`) e steps próprios — incluindo grupo de tributação e ajustes.

**Why:** mudança ou quebra num sistema não pode derrubar outro. O usuário reforçou em 2026-06-18: "não deve reutilizar de outros sistemas, todos devem ser isolados, cada um sua pasta própria e seus steps próprios, e assim para todos".

**How to apply:** reutilizar APENAS o framework — `StepBase` (helpers JDBC genéricos: fit, carregarMapaCidade, close, contar*, guardarAmostraErro) e as interfaces do núcleo (`MigracaoStep`, `MigracaoContext`, `MigracaoException`, `AdaptadorMigracao`, `MigracaoEngine`). Os steps de NEGÓCIO específicos (Produto/Cliente/Fornecedor/Receber/Pagar/Categoria/Ncm/Unidade…) são próprios de cada sistema. Como o `build.bat` só compila `syspdv` + `host_hotline`, crie o pacote como subpasta de `syspdv` (`syspdv/<sistema>/...`).

**CORREÇÃO 2026-06-22 — `GrupoTributacaoStep`/`AjusteGeralStep`/`AjustePosMigracaoStep` SÃO framework compartilhado, NÃO steps de negócio por sistema.** A versão anterior desta nota mandava portar NOVOGRUPOTRIB2 como classe própria (`GfilGrupoTributacaoStep`) — isso está SUPERADO. Os sistemas ATUAIS (arpa/salepro/conectpdv/gestores/trido/…) usam DIRETO o `syspdv.step.GrupoTributacaoStep` (porte oficial e mantido da NOVOGRUPOTRIB2, com caminho in-memory via SqlMemoryStore) e o `AjusteGeralStep` (que popula as tabelas de tributação NOVAS — `cclasstrib*`/`grupotributacaocclasstrib` — e `produto.pode_saneamento_fiscal`). Pipeline final padrão: `…ProdutoStep → AjustePosMigracaoStep → AjusteGeralStep → GrupoTributacaoStep` (gate `if (comProduto || sel.contains("GRUPO_TRIBUTACAO"))`). `GfilGrupoTributacaoStep` foi um caso especial; NÃO é o modelo. **Para um sistema novo: use o `GrupoTributacaoStep` compartilhado** (não crie um `XxxGrupoTributacaoStep`). Liga com [[skill_migrador]], [[reference_banco_novo_schema]] e [[feedback_workflow]].

**STATUS: CONCLUÍDO em 2026-06-22.** A reorganização foi aplicada a todos os 13 sistemas existentes. Cada sistema agora segue a estrutura `syspdv/[sistema]/step/` para os steps e `syspdv/[sistema]/Migracao[Sistema].java` para o adaptador. Não há mais steps de negócio compartilhados entre sistemas.

**REFINAMENTO 2026-07-09 — copiar até os ajustes/tributação por sistema.** O Ruan reforçou a regra geral: "caso algo seja reaproveitado, ele precisa ser copiado para a pasta dele, para quando eu editar não afetar outro que está usando". Aplicado ao importador de Excel (ver [[reference_excel_importer]]): os 3 steps que a CORREÇÃO 2026-06-22 tratava como framework compartilhado (`GrupoTributacaoStep`/`AjusteGeralStep`/`AjustePosMigracaoStep`) foram COPIADOS para `syspdv/excel/step/` como `ExcelAjustePosStep`/`ExcelAjusteGeralStep`/`ExcelGrupoTributacaoStep` (cópia via filesystem trocando só `package` + nome de classe — evita erro de transcrição). **Preferência atual:** ao criar sistema novo, se for reaproveitar um step de negócio (inclui ajuste/grupo de tributação), COPIE para a pasta do sistema em vez de referenciar o compartilhado. Só o núcleo puro (StepBase, core/engine/adaptador, sql.SqlMemoryStore) fica compartilhado. Os sistemas antigos (arpa/linkpro/sicnet/…) ainda usam os 3 steps compartilhados — isso é legado anterior a esta regra; migrar sob demanda, não em massa. Se houver dúvida do que copiar num caso específico, confirmar com o Ruan.

**Lesson learned — BOM em arquivos Java gerados por PowerShell:** ao usar `[System.Text.Encoding]::UTF8` para escrever arquivos `.java` via PowerShell, o .NET injeta um BOM (Byte Order Mark) no início do arquivo. O compilador Java interpreta o BOM como o caractere `﻿` e falha com erro de símbolo inválido. Solução: usar `New-Object System.Text.UTF8Encoding($false)` para obter um `UTF8Encoding` sem BOM:

```powershell
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($caminho, $conteudo, $utf8NoBom)
```
