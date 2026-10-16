---
name: project_canhoto_digital
description: "Canhoto Digital — SaaS de última milha (prova de entrega, rastreamento e integração com ERP); MVP 1, 2, 4 e 5 com Gate aprovado; repo lcruan9-code/canhoto-digital, clone em C:\\PROJETOS\\canhoto-digital"
metadata: 
  node_type: memory
  type: project
  originSessionId: 2135f41d-8416-4e55-8dd5-0f2c02e148ea
  modified: 2026-10-13T02:41:17.401Z
---

**Canhoto Digital** — plataforma de última milha para comprovação, rastreamento e acompanhamento de entregas. Projeto pessoal do Ruan, iniciado em 17/08/2026, repo privado `lcruan9-code/canhoto-digital`. Clone local nesta máquina: `C:\PROJETOS\canhoto-digital` (clonado em 18/08/2026; a memória do repo cita `C:\Users\User\claude\canhoto-digital`, que é o outro PC).

Stack: Spring Boot 4.1 / Java 21 + PostgreSQL (Neon) + Flyway · Flutter + SQLite offline-first · Next.js (Vercel) · Render para a API.

**Estado em 19/08/2026: MVP 1, 2, 4 e 5 fechados.** Gates registrados em `docs/testes/`. O **MVP 5 (plataforma + integração ERP)** passou **19/19** em 19/08: API de carga em lote com idempotência, webhooks com escada de retry e assinatura HMAC, importação de NF-e, rotas com versionamento, dashboard e Kanban do gestor. O MVP 3 está adiado por decisão (depende de trajeto real para calibrar). O MVP 2 fechou 6/7 — falta só a medição de bateria, que exige trajeto sem carregador.

O Gate do MVP 5 achou dois defeitos que nenhum teste unitário pegaria, porque viviam **entre** componentes internamente corretos: erro de rede do webhook aparecendo como "null" no painel, e a consulta REST devolvendo `publicToken` enquanto o webhook e o manual do integrador usavam `trackingToken`. Daí veio `ContratoDaIntegracaoTest`, que compara as duas superfícies.

**Comercialização em três camadas (15/09/2026).** O produto passou a ser vendido como **Dono → Revenda → Cliente final**, decisão do Ruan. O painel do dono (`/admin`) gerencia **revendas**, não mais clientes diretos — a venda direta saiu por decisão explícita dele (havia um único cliente direto, de teste). Cada revenda entra em `/revenda/login`, define os **próprios planos e preços** e provisiona o cliente final, que ganha um database isolado no Neon (`canhoto_<documento>`, migrations rodadas pelo Flyway na criação). Tabelas em `V16__reseller.sql`; código no pacote `br.com.canhotodigital.reseller`. Verificado ponta a ponta em produção em 15/09: dono cria revenda → revenda loga → cria plano próprio → provisiona cliente com banco isolado.

**Portal de canal (PRM), 17/09/2026.** Sobre as três camadas foi construído um PRM: níveis de parceiro (BRONZE/PRATA/OURO), registro de oportunidade com trava de conflito de canal (índice único parcial em `partner_lead.document` enquanto REGISTRADO ou APROVADO — a 2ª revenda recebe 409), fila de aprovação da matriz, funil de 5 etapas, comissionamento, faturamento e capacitação. Migration `V17__prm_canal.sql`; pacotes `br.com.canhotodigital.prm.{deal,commission,billing,enablement}`. Decisões do `CommissionEngine` que não se deduzem do código: percentual em **basis points inteiros** com arredondamento meio-para-cima em aritmética inteira (double acumula erro no que alguém recebe); quando várias regras casam, **vence a mais específica** (nível+plano > um só > curinga), empate fica com a mais recente; o percentual usado é **gravado na linha do extrato**, não só o id da regra, para que mudar a regra não reescreva o já apurado; sem regra vigente a apuração é recusada em vez de comissionar zero. No LMS, a pergunta tem dois DTOs — o da revenda não tem campo de gabarito, e um teste confere isso no JSON serializado.

**Pendências abertas:** medição de bateria, backfill das fotos antigas, URL assinada do comprovante, rotação dos três segredos que circularam em chat, keystore de release do APK, cron de keep-alive, rate limit na API, teste de carga (o lote do Gate foi de 3 contra um teto de 500), pular parada no app, e a landing. Da camada de revenda: as faturas (`reseller_invoice`, `owner_reseller_invoice`) existem no banco e têm endpoint, mas não têm tela.

**Padrão visual único (12/10/2026)** — ver [[reference_canhoto_padrao_visual]]. Os três portais (painel, matriz, revenda) e o app passaram a um sistema só; o portal do dono deixou de ser escuro.

**Why:** o Ruan trabalha de várias máquinas, então o repo carrega o próprio contexto — `.claude/CLAUDE.md`, `.claude/memory/`, `.claude/skills/` e `CONTINUAR-EM-OUTRO-PC.md` viajam dentro dele. Documento-mestre e fonte de verdade de escopo: `docs/PLANO-COMPLETO-MVP1-MVP5.md`.

**How to apply:** responder em pt-BR, código em inglês. Regras inegociáveis: offline-first, isolamento por `tenant_id`, idempotência (`tenant_id + external_id`, `event_id`), dois timestamps (`device_captured_at` + `server_received_at`), auditoria imutável, e não fechar MVP sem passar pelo Gate. Ver [[reference_canhoto_toolchain_local]] para o ambiente desta máquina.

Relacionado: [[user_profile]], [[feedback_git_local_only]]
