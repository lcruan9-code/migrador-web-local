---
name: project_canhoto_rastreador
description: "Canhoto Digital — estado real do rastreamento por celular em 13/10/2026 (o que funciona, o que falta para virar rastreador de fato) e o foco que o Ruan quer dar a seguir"
metadata:
  node_type: memory
  type: project
  originSessionId: f2354669-d1b6-4b67-a43e-db09d7aeefdb
  modified: 2026-10-13T03:35:41.184Z
---

Em 13/10/2026 o Ruan pediu um chat dedicado a **transformar o rastreamento do [[project_canhoto_digital]] num rastreador de fato**, usando o app Flutter e o celular do motorista como o equipamento de rastreio (sem rastreador veicular dedicado — que o CLAUDE.md do repo lista como fora do escopo do ciclo MVP 1–5).

**O que existe e foi provado em campo (Galaxy A14, 18/08/2026 — `docs/testes/gate-mvp2.md`):** serviço em primeiro plano sobrevive à tela bloqueada (depois de corrigir a falta de `POST_NOTIFICATIONS`); 30 s em movimento / 3 min parado; descarte acima de 150 m (100 m perdia metade do trajeto de carro); fila SQLite `location_queue` com envio em lote de 200 a cada 1 min ou na volta da rede; 5.000 pontos sem perda nem duplicata; painel `/painel/rastreamento` (Leaflet, última posição + trajeto 24 h); link do cliente com posição + idade + ETA em faixa, atualizando a cada 30 s.

**Lacunas encontradas na revisão de 13/10/2026 (código, não suposição):**
- Rastreamento é **ligado à mão** pelo motorista (botão em `deliveries_screen.dart`); "Iniciar rota" não liga, e após fechar o app não retoma sozinho.
- O painel do gestor carrega a posição **uma vez** — não há atualização automática.
- O ajuste "1 min parado" de 19/08 em `tracking_policy.dart` **não vale em produção**: o `TrackingService` usa `AppConfig.trackingIntervaloParado` = 3 min (`config.dart`); o default de 1 min só roda nos testes.
- Ponto só é ligado a uma entrega quando há exatamente uma EM_EXECUCAO.
- Sem teste: bateria num turno real sem carregador (Gate MVP 2 item 7 aberto — o campo `battery` já é gravado), reinício do celular com fila pendente, rede oscilando, outros aparelhos/iOS.
- MVP 3 (parada prolongada, desvio, alertas) adiado até o rastreamento ser aprovado em movimento.

**Why:** o produto promete acompanhamento da carga; hoje a cadeia funciona mas depende do motorista lembrar de ligar e ninguém mediu se a bateria aguenta o turno.

**How to apply:** no chat do rastreador, partir destas lacunas (verificar no código antes — podem ter mudado); priorizar início automático vinculado à rota/turno + retomada, atualização viva no painel, e a medição de bateria; respeitar offline-first, dois timestamps e idempotência do repo.
