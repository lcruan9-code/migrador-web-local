---
name: project_pocket_luna
description: Pocket Luna — desktop pet (WPF/.NET 8) inspirado na cachorra Husky do Ruan
metadata: 
  node_type: memory
  type: project
  originSessionId: a62de41b-aeec-4296-b982-3b79c9ae4494
  modified: 2026-07-28T21:53:42.328Z
---

**Pocket Luna** = mascote de desktop para Windows (husky siberiano branco, máscara marrom no rosto/orelhas), inspirado na cachorra real do Ruan. Vive na tela, anda pela barra de tarefas, reage ao mouse/sistema. Metas de performance ambiciosas: <40MB RAM, <1% CPU ocioso, 30fps, boot <2s.

- **Git:** https://github.com/lcruan9-code/pocket-luna (PÚBLICO, branch main). gh autenticado como lcruan9-code; git user lcruan9@gmail.com. `.gitignore` exclui bin/obj, `_assets_v1_backup/` e `/assets/` (top-level antigo). README.md apresentável no repo. Atribuição de commit desativada (padrão do Ruan).
- **Local:** `C:\PROJETOS\Ruan\Pocket Luna\`
  - `luna.md` = visão completa do produto (estados internos, ciclo de vida, interações, roadmap MVP→v2.0)
  - `luna 2.md` = spec do MVP com código WPF de referência
  - `luna.png` (816x816, sem alpha) = sprite sheet novo; `luna-removebg-preview.png` (500x500 RGBA) = mesma folha com fundo transparente
  - `assets\` = 19 sprites recortados por Python/Pillow do removebg: `luna_idle_1..3` (+`luna_idle`), `luna_walk_1..4`, `luna_run_1..6`, `luna_sit/sleep/bite/dig/ball`
  - `PocketLuna\` = projeto WPF .NET 8 (MainWindow: janela transparente topmost + posição na taskbar via SystemParameters.WorkArea + flip por direção + menu direito "Sair" + tool-window para sumir do Alt+Tab). `Behavior.cs` = lógica PURA (enum LunaState Idle/Walk/Run/Sit + energia 0-100 + decisão ponderada por energia, "não corre 2x seguidas"). 3 DispatcherTimers: movimento(30ms) / animação(por estado) / comportamento(duração do estado)
  - `PocketLuna.Tests\` = xUnit (net8.0-windows), 8 testes da Behavior, todos passando
- **Stack:** C# / .NET 8 / WPF. SDK 8.0.423 instalado via winget (só havia runtime antes). Sem Visual Studio — build por CLI `dotnet`.
- **Extração de sprites:** scripts em scratchpad detectam bounding box por canal alpha (projeção horizontal→bandas, vertical→frames) e aparam com `getbbox()`. Fonte boa = removebg transparente, NÃO a folha RGB de fundo branco (husky é branco → flood-fill vaza).
- **Regeneração de sprites (FEITO — v2 integrada):** Ruan gerou no **Gemini (Nano Banana)** 14 sheets (idle/walk/run/sit/sitdown/sleep/dig/ball/roll/paw/bite/carry/held/land) com fundo **verde chroma** (não #00FF00 exato → chroma-key tolerante por dominância de verde + despill). Frame counts casaram (2544px=6q, 2064px=4q, 1792px=3q). Slicer final `process_v4.py` = chroma-key vetorizado (numpy) + **componentes conectados (BFS próprio, sem scipy) p/ isolar o BLOB do cachorro** por quadro (sementes em espaçamento uniforme N conhecido; ancora pelo maior componente; acessórios tipo bola/terra ficam no cluster mas não deslocam o cão). Corrigiu bugs relatados: "sem cabeça"/"dois cães" (fatia por célula igual quebrava em animações de muito movimento) e deslize do cavar. run descarta 2 quadros ruins (KEEP). App aplica **AnimMult por animação** (Gemini desenhou cada sheet com zoom diferente) p/ igualar o TAMANHO DO CORPO: idle1.0 walk1.18 run1.20 sit0.9 sleep1.0 dig1.15 ball1.15 roll1.15 bite0.98 carry1.18. Assets v1 (500px) backupados em `_assets_v1_backup\`; novos em `PocketLuna\assets\` (luna_<anim>_<n>.png). App exibe com Scale=0.28 (mantém tamanho constante). run usa só quadros [1,2,3,6] (2 quadros ruins). Specs: `SPRITES_SPEC.md` + `PROMPTS_GEMINI.md`. Falta gerar: variações/expressões extras. IMPORTANTE: Claude Code NÃO gera imagem raster aqui; só manipula/integra.
- **Pendente (Step B):** interações com os novos sprites — arrastar a Luna pelo cangote (held+land no MouseDown/Move/Up), dar patinha no clique, transição sitdown→sit. Cursor-catch já usa bite/carry reais mas verificação real ficou pendente (multi-monitor + mouse do usuário).
- **Nota multi-monitor:** máquina do Ruan tem 2+ monitores (cursor chegou a x≈2743); Luna hoje só no monitor primário — pegar-cursor cross-monitor fica p/ depois.
- **Status (2026-07-27):** 1º teste real OK + máquina de estados de comportamento (idle/walk/run/sit + energia) rodando. CPU 0,04–0,31% ✅; RAM ~110MB private ⚠️ (WPF tem piso alto; 40MB exigiria stack Win32 layered + Direct2D/Skia). Faltam: pegar cursor, ações (dormir/cavar/bolinha/morder), tray+iniciar-com-Windows+config, otimização Release, sons.
- Ferramentas de imagem: **Python 3.14 + Pillow 12** disponíveis na máquina.

Relacionado: [[user_profile]], [[feedback_workflow]].
