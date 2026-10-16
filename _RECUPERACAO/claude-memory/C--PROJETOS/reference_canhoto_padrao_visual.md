---
name: reference_canhoto_padrao_visual
description: "Canhoto Digital — padrão visual de 12/10/2026: onde moram tokens e peças (web e Flutter), regras de uso e as armadilhas do Tailwind v4 que apareceram"
metadata:
  node_type: memory
  type: reference
  originSessionId: f2354669-d1b6-4b67-a43e-db09d7aeefdb
  modified: 2026-10-13T02:41:27.988Z
---

Padrão visual do [[project_canhoto_digital]], aprovado pelo Ruan em 12/10/2026. Spec: `docs/superpowers/specs/2026-10-12-padrao-visual-design.md`; guia de migração de tela: `docs/superpowers/plans/2026-10-12-guia-de-migracao-web.md`; referência visual no canvas do Claude Design "Canhoto Digital — Padrão Visual" (claude.ai/artifact/7pwf7QGWYT5xEp12xaLaQu).

**Onde mora cada coisa (web):** tokens em `web/src/app/globals.css` (`@theme inline`: semânticas `sucesso/alerta/erro/info` com `-bg`/`-line`, `text-dense` 13, `text-overline` 11, `text-kpi` 28); receitas de classe testáveis em `web/src/lib/ui-classes.ts`; peças em `web/src/components/ui.tsx` (Botao, BotaoLink, Campo, Etiqueta, Aviso, Bloco, TituloDaPagina com `trilha`, Indicador + FaixaDeIndicadores), `Dialogo.tsx` (Dialogo, ConfirmarAcao, ConfirmacaoDaPagina), `Icone.tsx`, `TelaDeLogin.tsx`. `PortalShell` é a moldura dos 3 portais e re-exporta as peças antigas. **App:** `mobile/lib/theme.dart` (`Marca`, `StatusStyle.textColor`) + `mobile/lib/widgets/status_pill.dart`.

**Regras que não se deduzem do código:** verde #00e676 só em ação principal/ativo/confirmação; raios só 8 (controle) e 12 (contêiner); sombra só em diálogo; ação irreversível passa por `ConfirmarAcao`; clique no véu do diálogo NÃO fecha (protege formulário); erro de ação feita em diálogo vai pela prop `erro` do Dialogo, senão fica atrás do véu.

**Armadilhas do Tailwind v4 vistas aqui:** CSS fora de `@layer` vence qualquer utilitário (era o caso de `h1-h3`, `:focus-visible` e `body`); classes conflitantes não se resolvem pela ordem no `className` — `classeCampo()` traz `w-full`, então largura fixa precisa de `<div>` em volta, e `text-brand-gray` perde para o `text-brand-gray-2` do `CLASSE_TD`.

**Verificação no navegador:** o modo mock (`NEXT_PUBLIC_USE_MOCK=true`, config `painel-mock` no `C:\PROJETOS\.claude\launch.json`, porta 3005) só simula login, resumo, lista/detalhe/foto de entrega; o resto das telas mostra o estado de erro. Login de mock: usuários `@distribuidoranorte.test` do `web/src/lib/mock/api.ts`.
