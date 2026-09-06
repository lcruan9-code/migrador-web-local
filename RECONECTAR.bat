@echo off
setlocal enabledelayedexpansion
title Migrador Web - Reconectar
color 0B

REM ============================================================================
REM  Reconecta o Migrador Web depois de reiniciar o computador.
REM
REM  Nada disso sobe sozinho com o Windows: sem rodar isto, o site na Vercel
REM  mostra "Servidor offline". E o tunel gratuito do Cloudflare sorteia um
REM  endereco NOVO a cada vez, entao nao basta subir o worker — a Vercel
REM  precisa ser avisada do endereco novo, que e' o que este script faz.
REM
REM  Pode rodar quantas vezes quiser: se ja estiver tudo no ar, ele confere e
REM  sai sem mexer em nada.
REM ============================================================================

echo.
echo  ============================================
echo    MIGRADOR WEB - RECONECTAR
echo  ============================================
echo.

REM --- 1. Docker Desktop -------------------------------------------------------
REM O worker precisa do Docker para os bancos temporarios (MySQL, SQL Server,
REM Postgres). Sem ele a migracao falha no meio, com erro que nao parece ser isso.
docker info >nul 2>&1
if not errorlevel 1 goto docker_ok

echo  [1/2] Docker parado. Iniciando o Docker Desktop...
start "" "C:\Program Files\Docker\Docker\Docker Desktop.exe"
echo        Esperando o Docker responder (pode levar ate 2 minutos)...

set _tentativas=0

:esperar_docker
timeout /t 5 /nobreak >nul
docker info >nul 2>&1
if not errorlevel 1 goto docker_subiu
set /a _tentativas+=1
if !_tentativas! lss 24 goto esperar_docker

echo.
echo  [ERRO] O Docker nao subiu em 2 minutos.
echo         Abra o Docker Desktop na mao, espere ficar verde e rode isto de novo.
echo.
pause
exit /b 1

:docker_subiu
echo        Docker pronto.
goto docker_fim

:docker_ok
echo  [1/2] Docker ja esta rodando.

:docker_fim
echo.

REM --- 2. Worker + tunel + Vercel ----------------------------------------------
REM O Publicar-Producao faz o resto: sobe o worker na 8080 se preciso, abre o
REM tunel, e SO' republica a Vercel se o endereco mudou.
echo  [2/2] Subindo o worker, o tunel e atualizando o site...
echo.
powershell -ExecutionPolicy Bypass -File "%~dp0deploy\Publicar-Producao.ps1"
set ERRO_PUB=%ERRORLEVEL%
echo.

if "%ERRO_PUB%"=="0" goto publicou

echo  ============================================
echo    FALHOU
echo  ============================================
echo.
echo  Veja o motivo acima. O log completo esta em:
echo    deploy\estado\publicar.log
echo.
pause
exit /b %ERRO_PUB%

:publicou
echo  ============================================
echo    PRONTO
echo  ============================================
echo.
if exist "%~dp0deploy\estado\url-atual.txt" type "%~dp0deploy\estado\url-atual.txt"
echo.
echo  Site: https://migrador-web-delta.vercel.app
echo.
echo  Se o site ainda disser "Servidor offline", de Ctrl+Shift+R na pagina:
echo  o navegador costuma guardar o endereco antigo em cache.
echo.

REM --- Producao esta atrasada? -------------------------------------------------
REM O deploy automatico para quando um smoke reprova — de proposito, para nao
REM subir codigo quebrado. Mas em 2026-09-06 isso passou SEIS pushes em silencio,
REM com producao dois dias atras do que estava sendo testado. Agora grita aqui.
set "AVISO=C:\migrador-worker\DEPLOY-FALHOU.txt"
if defined MIGRADOR_HOME set "AVISO=%MIGRADOR_HOME%\DEPLOY-FALHOU.txt"
if not exist "%AVISO%" goto sem_pendencia

color 0E
echo  ############################################################
echo  #                                                          #
echo  #   ATENCAO: O ULTIMO DEPLOY FALHOU                        #
echo  #   A producao esta rodando uma versao ANTIGA.             #
echo  #                                                          #
echo  ############################################################
echo.
type "%AVISO%"
echo.

:sem_pendencia
pause
endlocal
