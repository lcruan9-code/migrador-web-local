---
name: project-scrcpy-wrapper
description: "User wants to build a new GUI wrapper around scrcpy, not modify the mirror window itself"
metadata: 
  node_type: memory
  type: project
  originSessionId: 3edbe6eb-5046-447e-8902-b0ff6c103056
---

User goal: build a **new GUI wrapper** around scrcpy v3.3.1 (settings panel, device list, presets, etc.). Scrcpy today is CLI + a bare mirror window — the wrapper adds the missing user-facing screens.

The wrapper is a NEW layer on top of scrcpy. The plan is NOT to fork scrcpy and modify its C source. Treat scrcpy.exe as a subprocess the wrapper drives.

**Why:** The user explicitly chose "Interface gráfica wrapper (GUI nova)" over "modificar a janela de mirror existente" or "modificar o servidor Android" when asked.

**How to apply:**
- When designing changes, default to wrapping/spawning scrcpy.exe with arguments, not patching scrcpy internals.
- The CLI surface of scrcpy (`scrcpy --help`) is the contract — invest in cataloging it.
- Only suggest source-level modifications if the wrapper approach genuinely can't deliver something the user needs.
- The user wants deep analysis FIRST, modifications LATER — don't jump to coding.
