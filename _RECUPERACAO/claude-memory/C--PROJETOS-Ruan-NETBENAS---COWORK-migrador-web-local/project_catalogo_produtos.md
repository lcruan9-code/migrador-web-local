---
name: project_catalogo_produtos
description: "Catálogo de produtos capturado das migrações → BigQuery; regra de ouro: só 1 linha no MigracaoEngine, migrador intocado"
metadata:
  node_type: memory
  type: project
  originSessionId: b6387d82-430a-4d9d-8329-3dbc390a5456
  modified: 2026-09-29T19:41:58.104Z
---

Em 29/09/2026 foi desenhado (spec `docs/superpowers/specs/2026-09-29-catalogo-produtos-design.md`, branch `feat/catalogo-produtos`) um catálogo de produtos alimentado por cada migração: bruto por cliente + consolidado por EAN, segmentado por NCM (reforço por palavra no nome), guardado no **BigQuery** (online; o PC só faz de área de passagem e apaga após confirmar o envio).

**Why:** o usuário quer uma base grande de produtos (nome, preços, EAN, NCM, CEST, IBS/CBS, referências) sem arriscar o migrador, que funciona bem.

**How to apply:** a ÚNICA alteração permitida em código existente é 1 linha após `ExecutorMigracao.executar` em `MigracaoEngine.java` (~378). Código da captura vai em `syspdv/catalogo/` (o `build.bat` só compila `syspdv/` e `host_hotline/`), sem jar novo. O enviador é programa separado em `catalogo-online/` (tarefa agendada do Windows, REST puro). Google Sheets foi descartado como base (limite de 10M células). Ver [[project_migrador_fila_testes]].
