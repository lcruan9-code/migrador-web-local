---
name: project_lc_tributacao_guia_notion
description: "Guia Notion \"LC Tributação\" — como usar o Tributacao.exe (revenda); 5 prints pendentes"
metadata: 
  node_type: memory
  type: project
  originSessionId: f9dee7d0-8931-43d8-af6e-a21b576acb0c
  modified: 2026-08-13T21:00:22.602Z
---

Página Notion **LC Tributação** (id `33d2da46-a3ce-805f-bb41-eec3102328bd`, https://app.notion.com/p/33d2da46a3ce805fbb41eec3102328bd) guarda um **guia passo a passo de como usar o Tributacao.exe**, criado em 2026-08-04.

- **Tributacao.exe** = a build de exportação do LC_TRIBUTACAO ([[project_lc_tributacao_exportacao]] / [[project_lc_extrator]]): joga o .exe na pasta do sistema → lê o `rede.txt` → conecta ao banco sozinho → botão Exportar gera a planilha de tributação na mesma pasta.
- **Público:** revenda/cliente (linguagem simples, "faça isso depois aquilo"). **Etapas:** todas abertas (não toggle).
- **Design:** inspirado no HTML POP roxo do Ruan (`C:\Users\ruanl\Downloads\POP_RE_1 (1) (1).HTM`) — traduzido pro Notion via callouts coloridos (🟣 destaque / 🟢 pode / 🟡 atenção / 🔵 dica), colunas p/ Objetivo+Quando usar, emojis por seção. CSS puro (gradiente/brilho/barra interativa) não vai pro Notion.
- **Estrutura:** cabeçalho + badge · Objetivo/Quando usar (colunas) · Antes de começar · Passo a passo (6 etapas) · Se algo der errado · rodapé suporte.
- **Conteúdo final (o Ruan enriqueceu no Notion):** link Drive do .exe, exigência Kit PI / LC ERP 3.2.0+, callout vermelho "não deve ser feito" (só editar da coluna D em diante = tributação; não apagar linhas/colunas; não criar produto novo após extrair), 6 etapas (1 copiar, 2 abrir, 3 exportar+escolher local, 4 pegar planilha, 5 pronto/ID_PRODUTO-NOME-BARRAS só identificação, 6 finalização→migração), 4 prints reais nas etapas 1-4. Ícone da página trocado p/ logo PNG LC.
- **Publicado como Notion Site:** https://catnip-sandpaper-1cf.notion.site/Tributa-o-33d2da46a3ce805fbb41eec3102328bd
- **DECISÃO 2026-08-04:** fundo gradiente roxo do POP é IMPOSSÍVEL no Notion Site nativo (sem CSS custom). Notion embed testado (embutir HTML como iframe) mas Ruan pivotou pra **Vercel** com controle total de HTML.
- **✅ MIGRADO PRA VERCEL (2026-08-04) — estado atual canônico:**
  - **Site no ar:** https://lc-tributacao.vercel.app (subdomínio limpo estava livre; aliased no deploy)
  - **Repo GitHub (público):** https://github.com/lcruan9-code/onboarding-tributacao
  - **Projeto Vercel:** `ruan-paivas-projects/lc-tributacao` (conta vercel `lcruan9-8971`); **GitHub conectado = auto-deploy a cada push na `main`**.
  - **Projeto local:** `C:\PROJETOS\onboarding-tributacao` (git, remote origin). Site estático puro: `index.html` + `assets/` (logo.png + step1..4.png). Sem build. CSS inline, SEM JS (design POP `POP_RE_1`: gradiente, cards). Ajuste 2026-08-04: removidos checklist/barra de progresso, accordion/seta (blocos sempre abertos) e legendas dos prints — a pedido do Ruan. Logo LC no cabeçalho + favicon; 4 prints reais (baixados via proxy público notion.site/image/) nas etapas 1-4; botão roxo "Baixar o Tributacao.exe" (link Drive).
  - Verificado: assets 200 na Vercel, gradiente renderiza, 6 etapas, h1 ok.
- **Como editar dali pra frente:** editar arquivos em `C:\PROJETOS\onboarding-tributacao` → `git push` → Vercel redeploya sozinho. OU rodar **`publicar.bat`** (na raiz do projeto, testado 2026-08-04): pergunta a msg do commit (Enter=padrão) e faz `git add/commit/push` + `vercel deploy --prod --yes`; se não houver alteração, sai sem fazer nada.
- **Download do .exe = GitHub Releases (2026-08-04):** Drive dava tela de aviso de vírus (arquivo 20MB) e `/u/0/` amarrava à conta logada — trocado por release. Release `v1.0.0` no repo com asset `Tributacao.exe` (20442568 bytes). Botão do site aponta pra `https://github.com/lcruan9-code/onboarding-tributacao/releases/latest/download/Tributacao.exe` (forma `latest` = link nunca muda). Download direto (Content-Disposition attachment, octet-stream), 1 clique. Fonte local do exe: `C:\PROJETOS\Ruan\NETBENAS - COWORK\LC_TRIBUTACAO_EXPORTACAO\dist\TRIBUTACAO.exe` ([[project_lc_tributacao_exportacao]]). **Publicar nova versão:** `gh release create vX --repo lcruan9-code/onboarding-tributacao --title "..." "caminho/Tributacao.exe"` (mesmo nome de asset → botão do site continua igual).
- **Pendências/observações:** (1) a página Notion original ainda tem o embed do HTML no topo (redundante agora — pode remover). (2) texto "a partir da coluna D2" mantido fiel ao Notion (confirmar se é D2 mesmo ou coluna D). (3) etapas 5-6 sem print (não precisam).
