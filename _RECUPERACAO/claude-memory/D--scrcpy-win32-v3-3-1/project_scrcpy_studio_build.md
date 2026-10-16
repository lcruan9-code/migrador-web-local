---
name: project-scrcpy-studio-build
description: How the Scrcpy Studio wrapper is built into a Windows .exe
metadata: 
  node_type: memory
  type: project
  originSessionId: 3edbe6eb-5046-447e-8902-b0ff6c103056
---

The PySide6 wrapper (see [[project-wrapper-stack-decision]]) is branded **Scrcpy Studio** and ships as a single Windows executable.

**App name:** "Scrcpy Studio" (window title, header, exe ProductName). Version 1.0.0. Entry point `wrapper/main.py:main()`, also runnable as `python -m wrapper.main`.

**Run from source:** `iniciar-wrapper.bat` (installs PySide6 + segno if missing, then `python -m wrapper.main`).

**Build the exe:** `build-exe.bat` at project root. It installs pyinstaller+pillow, generates the icon, runs PyInstaller, copies the exe to the project root, and smoke-tests it. Output: `D:\scrcpy-win32-v3.3.1\ScrcpyStudio.exe` (~49.5 MB, onefile, `console=False`).

**Packaging files** live in `wrapper/packaging/`:
- `ScrcpyStudio.spec` — PyInstaller spec (onefile, excludes heavy Qt modules, bundles `wrapper/assets` if non-empty, embeds icon + version info).
- `launcher.py` — PyInstaller entry (absolute `from wrapper.main import main`; pathex=PROJECT_ROOT).
- `make_icon.py` — converts root `icon.png` → `app.ico` (multi-size) via Pillow.
- `version_info.txt` — Windows VS_VERSION_INFO (pt-BR, 1046/1200).

**Critical frozen-mode rules (already coded, do not regress):**
- The exe MUST sit next to `adb.exe` and `scrcpy.exe` (project root). `adb.py:_project_root()` returns `Path(sys.executable).parent` when `sys.frozen`.
- In frozen mode, `_resolve_binary` prefers the exe-dir binary OVER PATH (avoids adb server version conflicts with a user's platform-tools).
- `theme.py` reads assets from `sys._MEIPASS` when frozen; `apply_theme` ignores disk `theme.qss` when frozen (uses `build_qss()`).
- All `subprocess` calls use `stdin=DEVNULL`; `launch_scrcpy` uses `stdout/stderr=DEVNULL` (no console handle in --windowed; undrained PIPE would deadlock scrcpy).
- `main.py --smoke-test` flag: builds window, `QTimer.singleShot(0, window.close)` (NOT app.quit — must trigger closeEvent→watcher.shutdown or QThread qFatal), returns exec(). Used by build-exe.bat to validate the exe (exit 0 = OK).

**Validated 2026-06-10:** build succeeds on Python 3.14.4 + PySide6 6.11.1; exe smoke-test exits 0. `requirements.txt` pins `PySide6>=6.10.1,<7` (anything <6.10.1 is uninstallable on Python 3.14).

**How to apply:** When changing build/packaging, re-run `build-exe.bat` and confirm the exe smoke-test exits 0. Build intermediates (`wrapper/packaging/build`, `dist`) are disposable and git-ignorable.
