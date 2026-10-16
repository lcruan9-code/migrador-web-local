---
name: reference-mia-chat-v2
description: Chat da MIA v2 — protocolo mia-opcoes para cartões clicáveis e parsers próprios no front
metadata: 
  node_type: memory
  type: reference
  originSessionId: 29cfa763-84bc-4adf-b125-c34f4340ae33
  modified: 2026-08-26T23:58:46.919Z
---

O chat da MIA (`C:\PROJETOS\mia\chat`, Next 15 + React 19) renderiza as
respostas com componentes próprios, não com markdown cru.

**Protocolo `mia-opcoes`.** Quando a MIA faz uma pergunta de escolha, ela
encerra a resposta com um bloco cercado ```` ```mia-opcoes ```` contendo
`{pergunta, multipla, opcoes[{id, titulo, descricao, tom, envia}]}`. O front
remove o bloco do texto e monta cartões clicáveis; clicar envia o campo
`envia` como mensagem normal do usuário. `envia: null` é a opção de escape,
que só devolve o foco ao campo de digitação. O contrato vive em
`lib/parseOpcoes.ts` e a instrução correspondente está na constante
`IDENTIDADE` de `agent/app/loop.py`, seção "COMO VOCE PERGUNTA".

**Falha em silêncio por design.** Bloco malformado devolve `opcoes: null` e a
mensagem renderiza normal, sem cartões. O modelo do free tier erra o formato
às vezes e isso não pode quebrar a conversa nem mostrar erro na tela.

**Sem dependência de markdown.** `lib/parseResposta.ts` é um parser próprio
(~180 linhas) que cobre só o que a MIA emite: `**negrito**`, `` `codigo` ``,
`##` títulos, listas, tabelas `|...|`, cercas de código, `---`, e linhas
começando com ✅/⚠️/❌ que viram caixas de destaque. As dependências de
runtime são só `next`, `react`, `react-dom` — manter assim.

Rota `/demo` mostra todos os blocos com dados fixos, sem precisar do backend.
Testes dos parsers: `npm test` (vitest) em `mia/chat`.

**Modelos que servem para a MIA** (testados 2026-08-26 nos 3 requisitos: gerar
texto, chamar a ferramenta certa com as 13 tools, emitir bloco `mia-opcoes`):

- **ATIVO: `oc/hy3-free` via OmniRoute** (`http://127.0.0.1:20128/v1`).
- Reserva: `minimax/minimax-m2.7:free` via OpenRouter direto.

**Nunca usar alias `auto/*` do OmniRoute** — fixa num provedor morto e nao faz
failover. Ver [[reference_omniroute]].

A saida real desse modelo esta congelada como fixture em
`lib/parseOpcoes.test.ts` ("aceita a resposta real do modelo em producao"). Se
alguem mexer no prompt ou no validador, esse teste avisa se o contrato quebrou.

Spec: `mia/docs/specs/2026-08-26-chat-mia-v2-design.md`
Plano: `mia/docs/plans/2026-08-26-chat-mia-v2.md`

Relacionado: [[feedback_next_build_quebra_dev]]

## Cartao de acompanhamento (`mia-acompanha`) — 2026-08-26

Segundo bloco do protocolo, alem do `mia-opcoes`. A MIA emite depois de
disparar migracao:

```mia-acompanha
{"jobId": "<uuid do motor>", "titulo": "198 produtos"}
```

O CHAT vigia sozinho: `GET /status/{jobId}` no agente a cada **10s**, barra de
progresso, e ao concluir troca por um `<a download>` verde apontando para
`/download/{jobId}`. O usuario nunca mais precisa perguntar "ficou pronta?".

- **Rota nova no agente**: `GET /status/{job_id}` em `agent/app/main.py` —
  proxy fino do `worker.consultar_status`, payload enxuto
  (`terminou`, `sucesso`, `progresso`, `total`, `ultimoPasso`).
- **Quem vigia e' o front, nao a MIA.** De proposito: cada consulta pela MIA
  gastaria uma rodada de LLM, e de 10 em 10s isso queima a cota do free tier
  numa migracao so'.
- **Parser desiste depois de 6 falhas seguidas.** Job inexistente devolve
  `INDISPONIVEL` sem estado terminal — sem o contador, o cartao consultaria
  para sempre.
- **`total` do worker sao PASSOS, nao registros.** Numa migracao de 198
  clientes o `total` vem 10 (os steps). Nunca escrever "N registros" a partir
  dele; a contagem real vem do `titulo` que a MIA passa.
- `jobId` e' validado como UUID no parser, senao o chat consultaria lixo.

Verificado no navegador contra stub: cartao renderiza, botao com atributo
`download`, JSON nao vaza, zero `**` e zero `|` na tela, console limpo.
