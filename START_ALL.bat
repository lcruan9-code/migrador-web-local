@echo off
SETLOCAL ENABLEDELAYEDEXPANSION
TITLE Migrador Web - Full System Starter
COLOR 0B

REM ATENCAO: mantenha este arquivo em ASCII puro (sem acentos e sem caracteres
REM de moldura tipo box-drawing). O cmd.exe rele o .bat por posicao de byte:
REM com caracteres multi-byte (UTF-8) ele perde o sincronismo e passa a executar
REM pedacos de linha, quebrando o script.

echo ==========================================
echo    INICIANDO SISTEMA MIGRADOR COMPLETO
echo ==========================================
echo.

REM Trabalha sempre a partir da pasta do proprio script.
cd /d "%~dp0"

REM --- Detecta IP da LAN (exclui loopback e WSL/Hyper-V) ---
set LOCAL_IP=
for /f "tokens=2 delims=:" %%A in ('ipconfig ^| findstr /i "IPv4" ^| findstr /v " 127\." ^| findstr /v " 172\."') do (
    if not defined LOCAL_IP (
        set _RAW=%%A
        set LOCAL_IP=!_RAW: =!
    )
)

REM --- 1. Limpar processos antigos nas portas 3000 e 8080 ---
echo [1/5] Limpando processos nas portas 3000 e 8080...
REM O espaco depois da porta evita casar 30000/80800 e a coluna de endereco remoto.
for /f "tokens=5" %%a in ('netstat -aon ^| findstr /C:":3000 " ^| findstr /C:"LISTENING"') do taskkill /f /pid %%a >nul 2>&1
for /f "tokens=5" %%a in ('netstat -aon ^| findstr /C:":8080 " ^| findstr /C:"LISTENING"') do taskkill /f /pid %%a >nul 2>&1

REM --- 2. Compilar Worker Java ---
echo [2/5] Compilando Worker Java...
REM pushd garante o cwd que o build.bat espera (ele usa bin/ e sources.txt
REM relativos); o caminho completo no call evita depender da resolucao por cwd.
pushd "%~dp0worker-java"
call "%~dp0worker-java\build.bat"
set BUILD_ERR=!ERRORLEVEL!
popd
if not "!BUILD_ERR!"=="0" (
    echo.
    echo ERRO: Falha na compilacao do Worker Java^!
    echo Rode worker-java\build.bat manualmente para ver os erros.
    pause
    exit /b 1
)
if not exist "%~dp0worker-java\bin\br\com\lcsistemas\syspdv\AppWorker.class" (
    echo.
    echo ERRO: o build terminou mas AppWorker.class nao foi gerado^!
    pause
    exit /b 1
)
echo Worker Java compilado com sucesso.
echo.

REM --- 3. Verificar dependencias do Portal ---
echo [3/5] Verificando dependencias do Portal...
if not exist "%~dp0portal\node_modules" (
    echo Instalando dependencias npm...
    pushd "%~dp0portal"
    call npm install
    set NPM_ERR=!ERRORLEVEL!
    popd
    if not "!NPM_ERR!"=="0" (
        echo ERRO: Falha ao instalar dependencias^!
        pause
        exit /b 1
    )
)
echo Dependencias OK.
echo.

REM --- 4. Iniciar Worker Java (porta 8080) ---
echo [4/5] Iniciando Worker Java (Porta 8080)...
if exist "%~dp0worker-java\run_worker_new.bat" (
    start "Worker Java" cmd /c "cd /d "%~dp0worker-java" && call "%~dp0worker-java\run_worker_new.bat""
) else (
    start "Worker Java" cmd /c "cd /d "%~dp0worker-java" && call "%~dp0worker-java\run_worker.bat""
)

REM --- 5. Iniciar Portal Next.js (porta 3000) ---
echo [5/5] Iniciando Portal Next.js (Porta 3000)...
start "Portal Migrador" cmd /c ""%~dp0start_portal.bat""

REM --- Aguarda os servicos subirem e confirma ---
echo.
echo Aguardando os servicos responderem (ate 60s)...
set WORKER_OK=0
set PORTAL_OK=0
for /l %%i in (1,1,30) do (
    if "!WORKER_OK!"=="0" (
        netstat -an | findstr /C:":8080 " | findstr /C:"LISTENING" >nul 2>&1 && set WORKER_OK=1
    )
    if "!PORTAL_OK!"=="0" (
        netstat -an | findstr /C:":3000 " | findstr /C:"LISTENING" >nul 2>&1 && set PORTAL_OK=1
    )
    if "!WORKER_OK!!PORTAL_OK!"=="11" goto :pronto
    timeout /t 2 /nobreak >nul
)

:pronto
echo.
echo ==========================================
echo    SISTEMA EM INICIALIZACAO
echo ==========================================
if "!WORKER_OK!"=="1" (echo   [OK]     Worker 8080 respondendo) else (echo   [FALHOU] Worker 8080 - veja a janela "Worker Java")
if "!PORTAL_OK!"=="1" (echo   [OK]     Portal 3000 respondendo) else (echo   [FALHOU] Portal 3000 - veja a janela "Portal Migrador")
echo.
echo   Local:      http://localhost:3000
echo   Assistente: http://localhost:3000/assistente
if defined LOCAL_IP (
    echo   Rede:       http://!LOCAL_IP!:3000
    echo   Worker:     http://!LOCAL_IP!:8080
)
echo.
echo Pode fechar esta janela. Os servicos continuarao rodando.
pause
