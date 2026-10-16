---
name: feedback-next-build-quebra-dev
description: "Rodar `npm run build` com o `next dev` no ar corrompe o .next e derruba o CSS da sessão que está rodando"
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 29cfa763-84bc-4adf-b125-c34f4340ae33
  modified: 2026-08-26T23:09:37.359Z
---

Em projeto Next.js, rodar `npm run build` enquanto um `next dev` está no ar
sobrescreve o `.next` compartilhado. O dev server continua respondendo, mas
passa a servir 404 em `_next/static/css/app/layout.css`, `main-app.js` e
`app-pages-internals.js` — a página carrega sem estilo nenhum e parece que o
CSS novo não funcionou.

**Why:** aconteceu no `mia/chat` (2026-08-26). Perdi tempo investigando o CSS
achando que era erro meu, quando o problema era o build ter clobberado o cache
do dev server que o Ruan já tinha aberto.

**How to apply:** antes de rodar `npm run build` para validar, conferir se já
existe dev server na porta do projeto. Se existir: ou validar só com
`tsc --noEmit` + testes, ou avisar o Ruan que o dev dele vai precisar de
restart. Nunca concluir que "o CSS não aplicou" sem antes checar 404 em
`layout.css` no painel de rede.

Relacionado: [[reference_portal_assistente]]
