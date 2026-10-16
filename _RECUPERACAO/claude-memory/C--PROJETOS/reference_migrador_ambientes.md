---
name: reference_migrador_ambientes
description: "Os dois ambientes do Migrador Web: repositório = sandbox, C:\\migrador-worker = produção (vai para a VPS). Deploy falho nunca mais em silêncio."
metadata: 
  node_type: memory
  type: reference
  originSessionId: 6f322e3f-70bd-45fe-b658-2ebef30b117f
  modified: 2026-09-06T11:59:09.471Z
---

O Migrador Web tem **dois ambientes com papéis distintos**. Confundi-los faz testar
uma coisa e servir outra — aconteceu em 2026-09-06, com produção dois dias atrás
do que estava sendo testado.

| Pasta | Papel |
|---|---|
| `C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local` | **Sandbox.** Onde se desenvolve e se sobe local para testar antes. |
| `C:\migrador-worker` | **Produção de fato** — é o que vai ao ar e o que vai para a VPS. Recebe as atualizações por merge/push. |
| `C:\actions-runner-migrador` | O runner do GitHub Actions que espelha sandbox → produção. |

**O `Publicar-Producao.ps1` usa `C:\migrador-worker` sempre que ela existe**, e só
cai no repositório se ela não existir (`MIGRADOR_HOME` sobrepõe o caminho). Então
subir o worker do repositório à mão para testar NÃO é o que o site serve.

## Deploy falho não pode passar em silêncio

O workflow `deploy-worker.yml` roda os smokes ANTES de reiniciar o worker — e isso
é deliberado: código quebrado não sobe, e a versão boa continua servindo. O
problema nunca foi a trava, foi o silêncio.

Em 2026-09-06 o `GuardaCatalogoSmoke` reprovou **seis pushes seguidos** desde o dia
anterior. Nada avisou; produção ficou no bin de 05/09 01:28 enquanto tudo era
testado no sandbox. Só apareceu porque fui olhar `gh run list`.

**Ao mexer no worker, conferir se o deploy passou:**
```
gh run list --repo lcruan9-code/migrador-web-local --limit 3
```
Um `failure` ali significa que produção está atrasada, por mais que o local esteja
verde. O remote do repositório chama-se `backup`, não `origin`.

Relacionado: [[reference_migrador_repo_ativo]], [[reference_migrador_deploy_vercel_tunnel]].

---

**O runner é self-hosted e morre com a janela** (14/10/2026). O `Deploy do worker` roda num runner em `C:\actions-runner-migrador`, iniciado por `run.cmd` numa janela de cmd. Fechou a janela, o runner cai — e o log registra `Runner execution been cancelled`. O deploy então fica **`queued` indefinidamente**, sem erro e sem aviso: `gh run list` mostra `[pending]`, que é fácil confundir com "está rodando".

**Isso cria uma corrida que já derrubou uma migração.** O `Publicar-Producao.ps1` publica o portal na Vercel **independentemente** do deploy do worker. Com o runner caído, o portal passou a oferecer o sistema TORGE enquanto o worker ainda não o conhecia; o operador escolheu Torge, o worker caiu no default `firebird` do `RegistroSistemas` e tentou abrir um SQLite como Firebird — *"is not a valid database", ISC 335544323*. O erro não tinha nada a ver com o código do sistema novo.

**Como conferir que o deploy realmente passou** (não basta o `[ok]` nem o `/health`, que responde com o build velho): olhar o `.class` do pacote novo em `C:\migrador-worker\bin\...` e comparar o horário.

Ao subir sistema novo: confirmar o `.class` no espelho **antes** de avisar que está disponível. Ver também [[feedback-nao-ficar-esperando]].
