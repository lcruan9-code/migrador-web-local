---
name: project_rel_migracao_bi
description: Relatório mensal de migração (Portal + Chat Octachat) → dashboard BI HTML standalone
metadata: 
  node_type: memory
  type: project
  originSessionId: 55f6d906-f229-496f-a064-af275d4b65c9
---

Relatório mensal recorrente da migração (LC Sistemas). Ruan exporta planilhas e pede um dashboard BI em HTML standalone (tema escuro, Chart.js via CDN, filtros multiselect, export CSV). Pasta de trabalho: `C:\Users\ruanl\Downloads\RELATORIO MIGRAÇÃO\`.

**Duas fontes, dois dashboards no mesmo HTML** (alternados por botões no topo — módulos JS isolados em IIFE, re-render do Chart.js ao trocar de view):

1. **Solicitações (Portal)** — `.xls` cru com colunas: id, revenda, cliente, data_hora, status, aberto_em, em_desenvolvimento_em, para_teste_revenda_em (e às vezes concluido_em/cancelado_em). Eu gero `.xlsx` com aba "TEMPO TOTAL ATUALIZADO" + colunas: TEMPO TOTAL (fórmula `[h]:mm:ss`), OBS (ajustes manuais dele), INICIO AJUSTADO, FINAL DE SEMANA.

2. **Chat & Avaliações** — export Octachat ("Pesquisa de satisfação"). Colunas úteis: Nome/Organização do solicitante, Data entrada/encerramento, Tempo de espera, Duração, Responsável, Total interações, Pesquisa de satisfação (Satisfeito/Não respondeu/Não enviado), Comentário, Ticket, Origem (Inbound/Outbound). Ignorar colunas constantes/vazias (Status=Realizada, Organização=Octachat, Grupo=Migração, Participantes, e as col. ~17-22).

**Regras de negócio fixas (definidas por ele):**
- Fim do ciclo das solicitações = `para_teste_revenda_em` quando não há `concluido_em`.
- TEMPO TOTAL = fim − INICIO AJUSTADO. Formato exibição = **HH:MM:SS de horas totais** (igual `[h]:mm:ss`), com precisão de segundos (NÃO arredondar horas a 2 casas — usar 6).
- **Deslocamento fora de expediente** → segunda 08:00: sáb/dom, sexta ≥18:00, segunda <08:00. Marca "FORA DO EXPEDIENTE" (destaque roxo). Feriados NÃO são tratados automaticamente — ele ajusta manualmente via OBS/INICIO AJUSTADO.
- **CANCELADO e DADOS INVALIDOS** aparecem na tabela (esmaecidos) mas ficam FORA dos KPIs de tempo (médio/máximo).
- Chat: **CSAT = Satisfeitos / (Satisfeitos + Não respondeu)** — "Não enviado" não conta no denominador.

**Preferências dele:** datas em pt-br (dd/mm/aaaa); BI deve ler valores direto do Excel (ele edita OBS/INICIO AJUSTADO à mão e o BI reflete fielmente, sem recalcular); novos meses NÃO substituem — convivem. Recalc de fórmula via LibreOffice NÃO funciona no Windows dele (erro AF_UNIX) — o Excel calcula ao abrir; para o BI eu calculo/leio em Python. Ver [[feedback_workflow]].
