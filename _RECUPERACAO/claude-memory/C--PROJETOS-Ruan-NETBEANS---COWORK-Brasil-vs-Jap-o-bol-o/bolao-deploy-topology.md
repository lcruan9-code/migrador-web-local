---
name: bolao-deploy-topology
description: Topologia de deploy do Bolão Brasil x Japão (GitHub/Render/Neon/Vercel) e o gotcha do e-mail de commit na Vercel
metadata: 
  node_type: memory
  type: project
  originSessionId: 931b0349-d932-4509-af2c-13ff10f2059c
---

Projeto "Brasil vs Japão bolão" — app DataCanvas (.dc.html + support.js, React via CDN) convertido para stack cliente-servidor, tudo no plano gratuito.

Topologia:
- **GitHub**: `lcruan9-code/palpite` (repo). Pasta `frontend/` (Vercel) + `server/` (Render) + `render.yaml` na raiz.
- **Render**: Web Service Node `bolao-brasil-japao-api` → `https://bolao-brasil-japao-api.onrender.com`. Root Directory `server`, criado via Blueprint (render.yaml). Env: `DATABASE_URL`, `ADMIN_PASS=wyd2026`, `CORS_ORIGIN` (opcional). Free tier hiberna ~15min.
- **Neon**: projeto dedicado e SEPARADO do WYD — endpoint `ep-green-frog-acdk34eo` (sa-east-1), database `neondb` (vazio antes deste app). Tabela única `bolao_palpites` (CREATE IF NOT EXISTS). NÃO confundir com o Neon do WYD (`ep-long-silence-ac7tiuzv`).
- **Vercel**: projeto Hobby, domínio `palpite-xi.vercel.app`, Root Directory `frontend`, preset Other (estático). Production Branch `main`.

**Gotcha resolvido (Vercel):** deploy fica com status **Blocked** se o e-mail do autor do commit não pertencer à conta GitHub conectada. Commits neste repo DEVEM usar o e-mail noreply do GitHub: `234424238+lcruan9-code@users.noreply.github.com` (já setado em `git config user.email` local do repo). Não usar `ruan.paiva@lcsistemas.com.br` em commits — a Vercel rejeita.

**Why:** o e-mail corporativo não está verificado na conta GitHub `lcruan9-code`, então a Vercel não identifica o autor e barra o deploy.
**How to apply:** ao commitar neste repo, garantir autor = noreply do GitHub; se um deploy aparecer "Blocked", checar o autor do commit antes de qualquer outra coisa.
