---
name: project-wrapper-stack-decision
description: Wrapper will be built with Python + Qt; MVP is just device picker + quick mirror
metadata: 
  node_type: memory
  type: project
  originSessionId: 3edbe6eb-5046-447e-8902-b0ff6c103056
---

**Stack chosen: Python + Qt (PySide6 ou PyQt6)** for the scrcpy GUI wrapper.

**Why:** User picked Python+Qt on 2026-06-09 when shown options (Electron / Tauri / WPF / Python+Qt). Reasoning aligned with "rápido de prototipar" and they likely already know Python.

**MVP scope (chosen by user):** **Just one screen** — Device picker + Quick mirror. The user explicitly checked only this option, leaving sessions/logs, recording, and presets for later phases.

**How to apply:**
- Default to PySide6 (LGPL, modern, official Qt for Python) unless user says PyQt6.
- Package with PyInstaller or briefcase when distribution becomes a concern.
- Don't pre-build telas the user didn't ask for (no recording panel, no presets, no sessions list yet). Add only what MVP needs.
- The wrapper subprocess-spawns `D:\scrcpy-win32-v3.3.1\scrcpy.exe` — adb device enumeration via `adb devices -l`, not via scrcpy. See [[reference-scrcpy-wrapper-contract]].
- Communication with scrcpy: argv only, parse stdout line-by-line, watch exit code.
