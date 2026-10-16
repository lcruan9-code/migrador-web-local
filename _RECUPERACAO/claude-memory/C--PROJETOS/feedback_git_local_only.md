---
name: feedback_git_local_only
description: "Regra git por projeto: no migrador-web-local o git virou a fonte da verdade (deploy por push); nos demais projetos de C:\\PROJETOS o local ainda manda e o GitHub é só cópia"
metadata:
  type: feedback
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-02T14:53:25.840Z
---

**A regra deixou de ser única. Depende do projeto.**

## migrador-web-local — git É a fonte da verdade (mudou em 2026-09-02)

O Ruan aprovou inverter o modelo neste projeto, para não precisar acessar o
servidor no futuro: **todo deploy passa a sair de push no git**.

- Portal → Vercel conectada ao repositório (publica sozinha a cada push).
- Worker → agente na máquina puxando do git (self-hosted runner do GitHub
  Actions, conexão de SAÍDA — não há porta aberta no servidor, todo o acesso é
  por Cloudflare Tunnel, então deploy por SSH está fora).
- Commitar e empurrar passa a ser parte normal do trabalho, não evento raro.
- `worker-java/bin/` saiu do versionamento (o CI compila). A regra no
  `.gitignore` é **ancorada** (`/worker-java/bin/`) de propósito: um `bin/`
  genérico apagaria `worker-java/FIREBIRD/*/bin`, que são os binários do
  Firebird embedded e PRECISAM continuar versionados.

Ver [[reference_migrador_deploy_vercel_tunnel]].

## Demais projetos de C:\PROJETOS — regra antiga continua valendo

A **fonte da verdade é a máquina local**; o GitHub é **cópia/backup** e deve ser
**IGNORADO** — nunca tratar o remoto como autoritativo, nunca `git pull`/`fetch`
para reconciliar, nunca assumir que o GitHub reflete o estado atual.

**Why:** o Ruan subiu cópias pro GitHub, mas o desenvolvimento acontece
localmente e o remoto fica desatualizado de propósito.

**How to apply:**
- Trabalhar e commitar SEMPRE localmente.
- **NÃO fazer push** por conta própria. Só publicar quando ele **pedir**.
- Quando pedir pra "subir": substituir/sobrescrever o que está no GitHub
  (semântica de replace total). Confirmar o alvo antes de forçar.
- Ao investigar estado, confiar em `git log`/working tree LOCAL.

Liga com [[career_presence]] (lá o GitHub curado é presença pública; aqui é
infraestrutura de trabalho — coisas diferentes) e [[project_migrador_web]].
