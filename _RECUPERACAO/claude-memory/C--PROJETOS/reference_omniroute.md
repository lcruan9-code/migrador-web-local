---
name: reference-omniroute
description: "OmniRoute (gateway de IA, npm global) — instalado e MCP ligado em 2026-08-18; stdio quebrado, roda em HTTP na porta 20128"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 29cfa763-84bc-4adf-b125-c34f4340ae33
  modified: 2026-08-26T23:58:38.421Z
---

OmniRoute (github.com/diegosouzapw/OmniRoute) — gateway open-source que expõe 340+ provedores de IA num endpoint OpenAI-compatível. Instalado global via `npm i -g omniroute` (v3.8.49) em 2026-08-18. Não é plugin/skill do Claude Code. **Setup concluído**: MCP registrado no escopo user, 107 ferramentas, conectado.

- Gateway: `omniroute` → escuta em **0.0.0.0:20128** (dashboard em `/`, API em `/v1`). Atenção: 0.0.0.0 expõe na LAN.
- `/v1/models` e `/v1/chat/completions` funcionam **sem chave**. Rotas de gestão (`/api/*`) exigem `Authorization: Bearer <key do OmniRoute>` — key gerada no dashboard, nada a ver com credencial Anthropic.
- **Primeira requisição após o boot leva 50-120s** (compilação sob demanda); depois normaliza. Não confundir com travamento.
- **`omniroute --mcp` (stdio) está quebrado na 3.8.49**: `SyntaxError: Unexpected reserved word` (top-level await mal empacotado em `dist/open-sse/mcp-server/server.js`) no Node 24. Por isso o transporte é HTTP.
- **Ligar o MCP sem caçar na UI** (o toggle fica no fim da página Endpoints, fácil de não achar) — via API, muito mais rápido:
  `curl -X PATCH http://127.0.0.1:20128/api/settings -H "Authorization: Bearer <key>" -H "Content-Type: application/json" -d '{"mcpEnabled":true,"mcpTransport":"streamable-http"}'`
  Conferir com `GET /api/mcp/status` (`omniroute mcp status` da CLI reporta errado). `/api/settings` aceita PATCH/PUT, não POST.
- Sequência de erros do MCP, cada um com causa distinta: `401 AUTH_001` = sem key · `403 AUTH_SCOPE` = key só com escopo `read`, precisa de Management Access na página API Keys · `503 MCP server is disabled` = falta o `mcpEnabled`.
- Registrado no Claude Code (user scope, vale em todas as sessões): `claude mcp add --transport http --scope user omniroute http://localhost:20128/api/mcp/stream --header "Authorization: Bearer <key>"` → grava em `C:\Users\ruanl\.claude.json`.
- `omniroute autostart` só suporta systemd (Linux); no Windows não serve.
- Autostart no Windows (feito): atalho **`OmniRoute.lnk`** na pasta Startup do usuário, alvo `%APPDATA%\npm\omniroute.cmd`, args `serve --daemon --no-open --tray`, janela minimizada. Testado: sobe sozinho e responde 200 em `/v1/models`.
- **`omniroute stop` nem sempre mata o processo** (diz "Server stopped" e o PID continua na 20128). Conferir com `netstat -ano | grep 20128` e usar `taskkill /PID <pid> /T /F`.
- `omniroute setup-claude` / `omniroute launch` apontam o próprio Claude Code para o gateway (troca o provedor de modelo) — mudança invasiva, não aplicada.

Ver [[reference-claude-code-plugins]].

## Roteamento do Claude Code (ativado 2026-08-19)

- `~/.claude/settings.json` ganhou bloco `env`: `ANTHROPIC_BASE_URL=http://localhost:20128`, `ANTHROPIC_AUTH_TOKEN=<key OmniRoute>`, `CLAUDE_CODE_ENABLE_GATEWAY_MODEL_DISCOVERY=1`. Backup do original em `settings.json.bak-pre-omniroute`.
- **Rollback**: apagar o bloco `env` (ou restaurar o backup) e reiniciar. Env vars sao lidas so no startup.
- Provedor: assinatura Claude propria conectada como `cc` (OAuth pelo dashboard). Catalogo pulou de 115 -> 285 modelos ao conectar. `/api/providers` reporta 0 mesmo conectado — nao confiar nesse endpoint, conferir pelo catalogo `/v1/models`.
- Compressao ligada em **RTK apenas** (`strategy: rtk`, `preserveSystemPrompt: true`), nao `stacked`. Motivo: Caveman reescreve prosa e pode degradar resposta em trabalho de codigo; RTK ataca saida de ferramenta, que e onde estao os tokens numa sessao Claude Code.
- Testes que provaram a rota: `POST /v1/messages` (formato Anthropic, que e o que o Claude Code usa) -> 200 com thinking + usage; `POST /v1/chat/completions` -> SSE com header `x-omniroute-provider=cc`.
- **Respostas vem em SSE**, nao JSON puro — parser que espera JSON falha e parece erro de rota quando nao e.
- Provedores free do catalogo (aug/tllm/ddgw/felo/oc) **nao funcionam**: testei 10, zero responderam (anti-abuse do DuckDuckGo, IP bloqueado pela Vercel, etc). Sao acesso nao-oficial a servicos de terceiros. Decisao do Ruan: so provedores oficiais com contrato.

### Pegadinha: settings.json NAO aplica ANTHROPIC_BASE_URL (2026-08-25)

- Bloco `env` do `~/.claude/settings.json` aplicou `CLAUDE_CODE_ENABLE_GATEWAY_MODEL_DISCOVERY=1` mas **NAO** o `ANTHROPIC_BASE_URL` — no processo, ele vinha `https://api.anthropic.com`. Nao havia config concorrente (sem env de SO, sem env no `.claude.json`, sem settings de projeto/managed).
- Prova de que o roteamento em si funciona: rodar `ANTHROPIC_BASE_URL=http://localhost:20128 ANTHROPIC_AUTH_TOKEN=<key> claude -p "..."` gerou entradas no log do gateway (`/api/usage/logs`).
- **Solucao**: variaveis no nivel User do Windows via `[Environment]::SetEnvironmentVariable(...,'User')`. Rollback: setar para `$null` no mesmo nivel.
- **Efeito colateral**: `ANTHROPIC_BASE_URL` no nivel User vale para QUALQUER processo do usuario que leia essa var (scripts com SDK Anthropic, nao so o Claude Code).
- Verificar se esta mesmo roteando: `/api/usage/logs?limit=N` — se so aparecem testes de curl, nao esta. Nao confiar em `realUsage` do compression_status para isso.

## DESFECHO (2026-08-25): roteamento abandonado, gateway mantido ocioso

**O app desktop do Claude NAO pode ser roteado pelo OmniRoute.** Evidencia acumulada:
- App desktop (pasta AppData/Local/AnthropicClaude/app-*) sobrescreve `ANTHROPIC_BASE_URL` para `https://api.anthropic.com`, venha ela do `settings.json` ou de variavel nivel User. O `ANTHROPIC_AUTH_TOKEN` do mesmo bloco passa — a assimetria indica trava deliberada (login por assinatura OAuth: o token so vale contra a API oficial).
- CLI npm (binario em AppData/Roaming/npm/claude, v2.1.121) **honra** a variavel e roteia normalmente. So o app desktop trava.
- Hooks tambem nao servem de contorno: `PostToolUse` NAO modifica saida de ferramenta (so log/notificacao); `PreToolUse` so modifica entrada via `updatedInput`. Nao ha ponto de intercepcao de saida.
- Unico mecanismo restante seria interceptacao TLS com CA raiz propria (o TPROXY do OmniRoute) — descartado: mexe em seguranca da maquina para grampear o proprio trafego.

**Consequencia**: RTK/compressao do OmniRoute e inutil no app desktop. Pior, o MCP dele custava ~1.975 tokens/sessao so de descricoes (107 ferramentas) sem entregar nada.

**Limpeza feita**: removidas as variaveis nivel User, removido o bloco `env` do `~/.claude/settings.json` (plugins e demais chaves preservados), removido o registro MCP (`claude mcp remove omniroute -s user`). Gateway e atalho de Startup MANTIDOS, ociosos.

**Se um dia quiser retomar**: so faz sentido via CLI no terminal, ou se o app passar a aceitar endpoint customizado. Compressao ja fica configurada em `rtk` no gateway.

**Correcao registrada**: dos 10 provedores free testados, 2 responderam (`oc/big-pickle` e `oc/mimo-v2.5-free`, HTTP 200) — sao lentos, timeout de 65s cortava. Os outros 8 falharam.

## PRIMEIRO: reinicie o servico antes de diagnosticar (2026-08-26)

O processo do OmniRoute **degrada com o tempo** e passa a devolver vazio para
tudo. Reiniciar a maquina (ou so' o servico) resolveu. O Ruan desconfiou disso
desde o inicio ("mais cedo estava funcionando") e estava certo — eu tratei como
erro de configuracao e queimei horas.

Sinais de que e' o processo, nao a config:
- `All credentials for model <x> are cooling down` — backoff travado, estado
  acumulado que so' some com restart.
- O alias `auto/*` escolhendo **sempre o mesmo provedor** (foi `qwen-web` em
  9 de 9 chamadas medidas). Roteador preso, nao roteador escolhendo mal.
- Resposta 200 em ~4ms com `tokens-out=0`. Rapido demais para ser geracao.

**Regra**: ao ver "resposta vazia" vinda do gateway, reiniciar o servico ANTES
de mexer em `.env`, modelo ou prompt.

Nota: com o gateway degradado nao da' pra saber se o travamento do `auto/*` era
defeito do alias ou sintoma do processo doente. Reavaliar com o servico saudavel
antes de condenar o alias.

## A MIA USA o OmniRoute — o erro era o alias auto/* (2026-08-26)

**Config que funciona**: `MIA_LLM_BASE_URL=http://127.0.0.1:20128/v1` +
`MIA_LLM_MODEL=oc/hy3-free`. Testado ponta a ponta pelo `loop.conversar`:
chamou `consultar_fila_migracoes`, tratou o erro do worker e respondeu direito.

**A causa real do "resposta vazia" era o `auto/best-free`.** Ele fixa no
provedor `qwen-web` em **100% das chamadas** (5/5 medidas) e NAO faz failover.
O `qwen-web` devolve `Provider returned empty content` com `tokens-out=0` em
~4ms — e ainda tem `tool_calling: False`, entao nao serviria de todo jeito.
**Nunca usar alias `auto/*` para a MIA; sempre modelo concreto.**

**Nao era tempo de resposta.** Testado com 300s de timeout (padrao e' 120s) e
5 chamadas seguidas com aquecimento: todas em 3,6-4,6s, `x-omniroute-latency-ms`
entre 3 e 8. O gateway nao esta pensando, esta desistindo na hora.

**Como achar provedor que presta**: `GET /api/usage/logs?limit=15` devolve
`timestamp | modelo | PROVEDOR | conta | tokens_in | tokens_out | status`.
Procurar linha com **`tokens_out > 0`** — foi assim que apareceu o `OPENCODE`
(`oc/`), com 163 tokens de saida para 15981 de entrada (o prompt cheio da MIA
com as 13 tools). Testar catalogo por nome de modelo nao acha isso; o log acha.

Situacao dos 6 modelos `oc/` (todos com `tool_calling: True`):
`oc/hy3-free` OK · `oc/mimo-v2.5-free` e `oc/big-pickle` 429 ·
`oc/nemotron-3-ultra-free` e `oc/deepseek-v4-flash-free` 400 ·
`oc/north-mini-code-free` 401.

### Historico: o diagnostico errado que precedeu isso

O `agent/.env` da MIA estava com `MIA_LLM_BASE_URL=http://127.0.0.1:20128/v1` e
`MIA_LLM_MODEL=auto/best-free`. Resultado: **toda** conversa devolvia "O modelo
devolveu uma resposta vazia".

Diagnostico feito na marra (nao supor, testar):
- `auto/best-free` roteia para `qwen3.8-max-preview`, que responde HTTP 200 em
  ~4ms com `completion_tokens: 0` e `finish_reason: "stop"` — ate para "diga
  apenas: oi", sem ferramenta nenhuma.
- Os 12 aliases `auto/*` testados: todos vazios.
- 8 provedores oficiais distintos testados: 418 (anti-abuse DuckDuckGo), 502
  (stream ended), 403, 402 (sem credito), 429 (rate limit). Zero funcionaram.

**Conclusao da epoca (ERRADA, corrigida acima)**: conclui que o gateway nao
tinha provedor util. O erro de metodo foi filtrar os candidatos do catalogo por
nome (`claude`, `gpt`, `gemini`) — o `oc/` nao casava com nenhum e ficou de
fora do teste. **Licao: procurar provedor que funciona pelo LOG de uso
(`tokens_out > 0`), nunca pelo nome no catalogo.** O Ruan insistiu que estava
funcionando mais cedo, e ele estava certo.

**Como confirmar rapido se e' o provedor e nao o codigo**: mandar um
`/chat/completions` com uma mensagem trivial e SEM `tools`. Se voltar
`completion_tokens: 0`, o problema esta no gateway/modelo, nunca no prompt.

### O painel "Resultados do Teste" do OmniRoute engana

O painel marca provedor como **OK** so' por conectar/autenticar — nao testa se
ele gera token. Da' pra ver pela latencia: 3-5ms e' ping, nao geracao.
Testados um por um os que o painel deu OK (2026-08-26):

| provedor | painel | na pratica |
|---|---|---|
| `qwen-web/qwen3.7-plus` | OK 1681ms | 2408ms e **0 chars**; `tool_calling: False` |
| `grok-cli/grok-4.6`, `gc/grok-4.6` | OK 3ms | 429 rate limit |
| `devin-cli/claude-5-fable-max` | OK 4ms | 502 stream ended |
| `kimi-coding/k3` | OK 5ms | 500 |
| `mcode/mimo-auto` | — | 400 unsupported |

O corpo SSE do `qwen-web` traz, depois do primeiro `[DONE]`, um evento
`{"error":{"message":"Provider returned empty content"}}` e o header
`x-omniroute-tokens-out=0` — o proprio gateway admitindo a falha.

**O `llm.py` da MIA agora le esse evento de erro** (`_montar_mensagem_de_sse`)
e estoura `ErroLLM` com a causa, em vez de deixar o usuario com "o modelo
devolveu uma resposta vazia", que joga a culpa no lugar errado.

Ver [[reference_mia_chat_v2]].

**Economia real no app desktop** vem de outro lugar: reduzir superficie de ferramentas/plugins carregados por sessao, higiene de sessao, e `CLAUDE_CODE_AUTO_COMPACT_WINDOW` (essa o app respeita).

## O gateway morre ao SUSPENDER a maquina — nao e' crash (2026-09-01)

Sintoma relatado: "reiniciei o sistema, esperei, e o servidor nao subiu". O
autostart estava certo o tempo todo; o diagnostico e' outro.

Como provar (nesta ordem, e' rapido):
1. `(Get-CimInstance Win32_OperatingSystem).LastBootUpTime` — se o boot for de
   ontem, **nao houve reinicio**; o que o usuario sentiu foi sleep/wake.
2. `~/.omniroute/logs/application/app.log` — o log **para no meio de uma
   requisicao**, sem erro, sem shutdown, sem "heap out of memory". Processo
   evaporado, nao processo que caiu.
3. Event Viewer (Application) na janela seguinte: `Winlogon` **PowerEvent** +
   VSS snapshot. Foi a maquina dormindo.

A recuperacao propria do `serve` (`--max-restarts 2` em 30s) **nao cobre** esse
caso: nao houve crash para ela reagir. Por isso fica morto ate alguem subir na
mao.

**Solucao instalada**: tarefa agendada `OmniRoute Vigia` rodando
`C:\PROJETOS\mia\scripts\omniroute_vigia.ps1`, com 3 gatilhos — logon (+1min),
a cada 3 minutos, e **evento de retomada de energia**
(`Microsoft-Windows-Power-Troubleshooter` ID 1, +20s). Idempotente: se
`/healthz` responde, nao faz nada. Remover com
`Unregister-ScheduledTask -TaskName 'OmniRoute Vigia'`.

Duas pegadinhas descobertas montando isso:
- **A sonda e' `/healthz`, nao `/health`** (`/health` fecha a conexao;
  `/v1/models` responde 401 e tambem serve de prova de vida). Sonda TCP pura
  NAO serve: ja' houve caso de daemon com a porta aberta e HTTP mudo.
- **`omniroute stop` chamado direto derruba quem o chamou.** Ele dispara um
  evento CTRL_C que sobe pelo grupo de processos: pelo Agendador a tarefa
  terminava em `0xC000013A` (STATUS_CONTROL_C_EXIT) antes de subir o gateway.
  Rodando interativamente o bug **nao aparece** — so' falha onde importa.
  Correcao: `Start-Process $Cli -ArgumentList 'stop' -Wait` (console proprio).

## Modelo da MIA: haiku-4.5, e o sufixo `-low` custa MAIS (2026-09-01)

`MIA_LLM_MODEL=claude-haiku-4-5-20251001,opencode/big-pickle,auto/best-free`.
(`oc/hy3-free` saiu da cadeia: devolve 401, o provedor recusa a chave.)

**`-low` nao e' "mais barato", e' raciocinio em esforco baixo — e raciocinio e'
cobrado a parte.** Medido com o prompt real da MIA (nucleo + 31 ferramentas,
2 casos):

| | prompt | saida | reasoning | tempo |
|---|---|---|---|---|
| `claude-haiku-4-5-20251001` | 12.046 | 324 | **0** | ~4s |
| `...-low` | 23.759 | 998 | **533** | ~7,7s |

Preco haiku-4.5: $1/M entrada, $5/M saida, **$7,5/M raciocinio**. Da' ~2,2x mais
caro e 2x mais lento pela mesma resposta. **Usar sempre o ID puro.**

Validado ponta a ponta pelo `/chat` da MIA: 7,7s, chamou
`listar_sistemas_conhecidos`, respondeu certo (33 sistemas). Suite 320 passed.

Proximo ganho, se quiser: o nucleo do prompt e' estavel, entao **cache de
prompt** derrubaria a entrada de $1/M para $0,10/M — nao implementado.
