---
name: feedback_nao_ficar_esperando
description: Nunca fazer polling de deploy/CI/build — cada volta custa tokens do Ruan; disparar e reportar
metadata:
  type: feedback
---

Ruan cobrou duas vezes no mesmo dia (2026-09-09): eu ficava em laço de `gh run watch`,
`vercel list` e `curl` esperando deploy terminar, gastando tokens sem produzir nada.

**Regra:** dispara a ação, faz **uma** verificação, e reporta. Se ainda estiver em curso, digo
em que estado está e qual é o comando de uma linha para ele conferir depois. Não fico esperando.

**Por que:** o resultado do deploy não muda porque eu olhei — mas cada volta do laço custa uma
rodada de contexto inteira. Vale mais entregar o diagnóstico e o comando do que o carimbo de
"pronto".

**Nunca:** `until ... sleep`, `gh run watch`, polling de `/api/status`, `sleep` encadeado para
"dar tempo". Se realmente precisar acompanhar algo longo, usar background e seguir com outra
coisa — não bloquear.

**Corolário (mesma sessão):** ao subir worker de teste, matar pelo **PID guardado na hora de
subir**, não por filtro de linha de comando. Meu filtro `*wtest*` não pegou o processo (a linha
usa os caminhos do repo, não do workdir) e o worker de teste na 8099 ficou vivo horas —
enquanto o de produção na 8080 estava parado e o site dizia "servidor offline".
