---
name: reference-scrcpy-wrapper-contract
description: The external contract scrcpy.exe exposes — what a wrapper can observe and control
metadata: 
  node_type: memory
  type: reference
  originSessionId: 3edbe6eb-5046-447e-8902-b0ff6c103056
---

The contract a GUI wrapper has with `scrcpy.exe` when spawning it as a subprocess. See [[project-scrcpy-wrapper]] for the bigger goal.

**Configuration surface**: CLI args only. `source/app/src/cli.c` lines 147-1052 enumerate every option in a single `options[]` array; defaults in `source/app/src/options.c:5-124`. No config file is read.

**Environment vars** read by scrcpy: `ADB` (adb path), `ANDROID_SERIAL` (default serial), `SCRCPY_SERVER_PATH` (jar location), `SCRCPY_ICON_DIR`.

**Exit codes** (`source/app/src/scrcpy.h:8-17`):
- `0` = `SCRCPY_EXIT_SUCCESS` — user closed window, time-limit reached, Ctrl+C clean
- `1` = `SCRCPY_EXIT_FAILURE` — start/connection error, decoder failure
- `2` = `SCRCPY_EXIT_DISCONNECTED` — device disappeared during execution (worth auto-retry)

**Stdout/stderr format** (`source/app/src/util/log.c:131-150`): every log line is `LEVEL: message\n` where `LEVEL` ∈ {`VERBOSE`,`DEBUG`,`INFO`,`WARN`,`ERROR`,`CRITICAL`}. INFO and below go to stdout; WARN and above to stderr. FFmpeg lines get `[FFmpeg]` prefix. Banner `scrcpy 3.3.1 <https://github.com/Genymobile/scrcpy>` is `printf` without a prefix. On Windows stdout/stderr buffering is disabled (`main.c:31-32`) — wrapper can read line-by-line in real time. `-V debug` reveals more events.

**Useful signal lines for a wrapper**:
- Process started: banner line on stdout
- Connected & rendering: `INFO: Renderer: <name>` (`texture.c:13`) or `INFO: Texture: WxH` (`texture.c:183`)
- Connect failed: `ERROR: Server connection failed` (`scrcpy.c:477`) + exit code 1
- Device dropped: `WARN: Device disconnected` (`scrcpy.c:120`) + exit code 2

**Device discovery is NOT through scrcpy**. There is no `--list-devices`. The wrapper should run `adb devices -l` directly and parse it; states are enumerated in `source/app/src/adb/adb_parser.c:41-51`.

**Populating dropdowns** uses scrcpy's `--list-*` sub-commands: `--list-encoders`, `--list-displays`, `--list-cameras`, `--list-camera-sizes`, `--list-apps`. These flags get forwarded to the server JAR (`source/app/src/server.c:436`), the server prints the result on the client's stdout, and the client exits. Output is intermixed with `INFO:` lines — filter by indented `--<flag>=...` pattern.

**No IPC channel exists** between scrcpy and an external wrapper. No control socket, no shared memory, no JSON-RPC. The only inputs are CLI args + env; the only outputs are stdout, stderr, exit code, and the SDL window (which the wrapper cannot reach into). Configuration **cannot be changed at runtime** — you stop and restart with new args.

**Windows process termination**: scrcpy registers `SetConsoleCtrlHandler` (`scrcpy.c:104-111`) for clean Ctrl+C. To kill cleanly from a wrapper, use `GenerateConsoleCtrlEvent(CTRL_C_EVENT, pid)` or send EOF on stdin pipe. `TerminateProcess` does NOT trigger `CleanUp.java` on the device — show_touches and stay-awake state will leak.

**Recording is fully decoupled** from playback. `--no-window --no-playback --record=out.mp4` runs headless. A wrapper can spawn multiple scrcpy instances (different `--port` ranges) to mirror + record + camera simultaneously, though each is a fresh `app_process` on the device.

**Why this matters**: The wrapper is a CLI orchestrator with a pretty face. Every feature it exposes maps to flags. Every status it shows is parsed from stdout. There is no "deeper" integration possible without forking scrcpy itself — and the user's design choice was explicitly to NOT do that ([[project-scrcpy-wrapper]]).

**How to apply**: When designing a wrapper screen, ask "which CLI flags does this control, and what stdout signals confirm it worked?" If the answer is "none," the feature can't exist in the wrapper without source modification.
