@echo off
SETLOCAL ENABLEDELAYEDEXPANSION
TITLE Migrador Web - Portal Starter
COLOR 0B

echo ==========================================
echo    INICIANDO PORTAL MIGRADOR WEB
echo ==========================================
echo.

echo [1/3] Detectando IP da maquina na rede local...

:: Detecta o primeiro IPv4 da LAN (exclui 127.x loopback e 172.x WSL/Hyper-V)
set LOCAL_IP=
for /f "tokens=2 delims=:" %%A in ('ipconfig ^| findstr /i "IPv4" ^| findstr /v " 127\." ^| findstr /v " 172\."') do (
    if not defined LOCAL_IP (
        set _RAW=%%A
        set LOCAL_IP=!_RAW: =!
    )
)

echo [2/3] Navegando para a pasta portal...
cd /d "%~dp0portal"

echo [3/3] Executando npm run dev...
echo.
echo ==========================================
echo   URLS DE ACESSO:
echo   - Local:   http://localhost:3000
if defined LOCAL_IP (
    echo   - Rede:    http://!LOCAL_IP!:3000
    echo   - Worker:  http://!LOCAL_IP!:8080
) else (
    echo   - Rede:    Execute ipconfig para ver seu IP
)
echo   (LOCAL_IP repassado ao next.config para allowedDevOrigins)
echo ==========================================
echo.

npm run dev -- --hostname 0.0.0.0

pause
