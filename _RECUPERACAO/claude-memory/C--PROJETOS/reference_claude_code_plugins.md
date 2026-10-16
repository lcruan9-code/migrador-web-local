---
name: reference-claude-code-plugins
description: Como gerenciar plugins/marketplaces do Claude Code na máquina do Ruan (o /plugin não funciona neste ambiente; usar a CLI claude plugin)
metadata: 
  node_type: memory
  type: reference
  originSessionId: d741be1a-f144-446d-be5b-7638d0499e0f
  modified: 2026-08-13T18:40:08.404Z
---

Neste ambiente do Ruan o slash command interativo `/plugin` **não está disponível** (retorna "/plugin isn't available in this environment"). Para gerenciar plugins/marketplaces, usar o subcomando de CLI `claude plugin ...` no PowerShell/Bash normal:

- Adicionar marketplace: `claude plugin marketplace add <owner>/<repo>` (faz git clone via HTTPS)
- Listar marketplaces: `claude plugin marketplace list`
- Instalar: `claude plugin install <plugin>@<marketplace>` (default `--scope user` = **global, todos os chats**)
- Listar instalados: `claude plugin list`
- Habilitar/desabilitar: `claude plugin enable|disable <plugin>@<marketplace>`

Estado (2026-08-13): marketplaces `ecc` (affaan-m/ECC), `superpowers-marketplace` (obra/superpowers-marketplace), `thedotmack` (thedotmack/claude-mem), `claude-plugins-official` (anthropics/claude-plugins-official). Plugins scope=user: `superpowers` (enabled), `ecc` (**disabled** — regras/agents ECC em ~/.claude/rules e ~/.claude/agents carregam à parte), `claude-mem@thedotmack` v13.15.0 (memória/knowledge-graph, bundle auto-contido, precisa reiniciar p/ carregar hooks+MCP), `claude-code-setup@claude-plugins-official` v1.0.0.

O marketplace oficial da Anthropic chama-se `claude-plugins-official` e vem do repo `anthropics/claude-plugins-official` (NÃO é embutido — precisa `marketplace add`). Config física em `~/.claude/plugins/` (`installed_plugins.json`, `known_marketplaces.json`, `cache/`). Plugins novos só carregam em sessão nova. Ver [[project_ecc_setup]].
