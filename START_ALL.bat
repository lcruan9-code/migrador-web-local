@echo off
SETLOCAL ENABLEDELAYEDEXPANSION
TITLE Migrador Web - Full System Starter
COLOR 0B

echo ==========================================
echo    INICIANDO SISTEMA MIGRADOR COMPLETO
echo ==========================================
echo.

:: ── Detecta IP da LAN (exclui loopback e WSL/Hyper-V) ─────────────────────
set LOCAL_IP=
for /f "tokens=2 delims=:" %%A in ('ipconfig ^| findstr /i "IPv4" ^| findstr /v " 127\." ^| findstr /v " 172\."') do (
    if not defined LOCAL_IP (
        set _RAW=%%A
        set LOCAL_IP=!_RAW: =!
    )
)

:: ── 1. Limpar processos antigos ────────────────────────────────────────────
echo [1/5] Limpando processos nas portas 3000 e 8080...
for /f "tokens=5" %%a in ('netstat -aon ^| findstr :3000 ^| findstr LISTENING') do taskkill /f /pid %%a >nul 2>&1
for /f "tokens=5" %%a in ('netstat -aon ^| findstr :8080 ^| findstr LISTENING') do taskkill /f /pid %%a >nul 2>&1

:: ── 2. Compilar Worker Java ────────────────────────────────────────────────
echo [2/5] Compilando Worker Java...
cd worker-java
call build.bat
if errorlevel 1 (
    echo ERRO: Falha na compilacao do Worker Java!
    pause
    exit /b 1
)
cd ..
echo Worker Java compilado com sucesso.
echo.

:: ── 3. Verificar dependencias do Portal ───────────────────────────────────
echo [3/5] Verificando dependencias do Portal...
cd portal
if not exist "node_modules" (
    echo Instalando dependencias npm...
    call npm install
    if errorlevel 1 (
        echo ERRO: Falha ao instalar dependencias!
        cd ..
        pause
        exit /b 1
    )
)
cd ..
echo Dependencias OK.
echo.

:: ── 4. Iniciar Worker Java ─────────────────────────────────────────────────
echo [4/5] Iniciando Worker Java (Porta 8080)...
if exist "worker-java\run_worker_new.bat" (
    start "Worker Java" cmd /c "cd /d "%~dp0worker-java" && run_worker_new.bat"
) else (
    start "Worker Java" cmd /c "cd /d "%~dp0worker-java" && run_worker.bat"
)

:: ── 5. Iniciar Portal Next.js (com LOCAL_IP disponivel) ───────────────────
echo [5/5] Iniciando Portal Next.js (Porta 3000)...
start "Portal Migrador" cmd /c ""%~dp0start_portal.bat""

echo.
echo ==========================================
echo    SISTEMA EM INICIALIZACAO
echo ==========================================
echo   Local:  http://localhost:3000
if defined LOCAL_IP (
    echo   Rede:   http://!LOCAL_IP!:3000
    echo   Worker: http://!LOCAL_IP!:8080
)
echo.
echo Pode fechar esta janela. Os servicos continuarao rodando.
pause
