---
name: reference_vercel_lockfile_rolldown
description: "Deploy Vercel falha com \"npm error Invalid Version:\" — package-lock com entradas @rolldown/binding-* sem versão (vitest 4); Windows não sente"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 45e493c1-f451-4319-a014-9056d863d6a4
  modified: 2026-08-19T20:46:54.960Z
---

Sintoma: todo deploy da Vercel falha em 4–11 s, log só com
`npm error Invalid Version:` em `npm install`. O site fica no ar com um build
antigo, então nada aparenta estar quebrado — só as correções não chegam.

Causa: `package-lock.json` com entradas de binário opcional sem `version`,
`resolved` e `integrity` — visto com `vitest ^4` → `rolldown`:

```
node_modules/rolldown/node_modules/@rolldown/binding-darwin-x64  {"dev":true,"optional":true}
node_modules/rolldown/node_modules/@rolldown/binding-linux-arm64-gnu
```

O npm carrega essas entradas do **próprio lock** e quebra no `canDedupe`
(semver comparando string vazia). Por isso `npm install --package-lock-only`
falha igual — o defeito se auto-perpetua. Windows não sente porque não
reinstala do zero.

Correção: **apagar** o `package-lock.json` e regenerar
(`npm install --package-lock-only`), depois conferir:

```bash
node -e "const l=require('./package-lock.json');console.log(Object.entries(l.packages).filter(([k,v])=>k&&!v.version).map(([k])=>k))"
```

Deve imprimir `[]`. Provar com `npm ci` numa cópia do package.json+lock em
diretório separado (não em cima do `node_modules` do projeto — `next dev`
segura `lightningcss-win32-x64-msvc.node` e o `npm ci` morre com EPERM no
meio, deixando o node_modules pela metade).

Vale para qualquer projeto Vercel com vitest 4: migrador-web-portal, guerra,
lc-tributacao. Ver [[project_canhoto_digital]].

**Lição maior:** build local verde não é prova de deploy verde. Depois de
`git push`, conferir `npx vercel ls <projeto>` — deploy quebrado é silencioso.
