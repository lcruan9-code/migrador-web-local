@echo off
SETLOCAL
TITLE Worker Java - Porta 8080
COLOR 0B

SET JAVA_HOME=C:\Program Files\Java\jdk-17
SET JAVA="%JAVA_HOME%\bin\java.exe"
SET PORT=8080

if not exist bin (
    echo [ERRO] Pasta bin nao encontrada. Execute build.bat primeiro!
    pause
    exit /b 1
)

echo ==========================================
echo    WORKER JAVA - http://localhost:%PORT%
echo ==========================================
echo.
echo Iniciando AppWorker...
echo.

%JAVA% -cp "bin;lib\*" br.com.lcsistemas.syspdv.AppWorker
