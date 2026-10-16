---
name: project-workspace-layout
description: Where the scrcpy binaries and source live on this machine
metadata: 
  node_type: memory
  type: project
  originSessionId: 3edbe6eb-5046-447e-8902-b0ff6c103056
---

- `D:\scrcpy-win32-v3.3.1\` — official Windows binary distribution v3.3.1 (scrcpy.exe, SDL2.dll, ffmpeg DLLs, scrcpy-server APK, adb.exe). This is the primary working directory.
- `D:\scrcpy-win32-v3.3.1\source\` — shallow clone of https://github.com/Genymobile/scrcpy (cloned 2026-06-09 for analysis). Originally cloned to `D:\scrcpy-source` but moved inside the working directory because subagents are sandboxed to it.

**Why:** User had only the binaries locally; source was cloned on request so we can analyze the codebase before designing the wrapper. Subagents could not Read/Grep files outside the working directory, so the source was moved inside it.

**How to apply:**
- For source analysis, read from `D:\scrcpy-win32-v3.3.1\source\` (paths like `source/app/src/scrcpy.c`).
- The wrapper, when built, will invoke `D:\scrcpy-win32-v3.3.1\scrcpy.exe` as a subprocess.
- Don't confuse `source/` (read-only reference) with the binary files at the root (deployed runtime).
- Subagents spawned in this project DO have access to `source/` because it's now inside the working directory.
