@echo off
SETLOCAL
TITLE Worker Java - Tests
COLOR 0B

SET JAVA_HOME=C:\Program Files\Java\jdk-17
SET JAVAC="%JAVA_HOME%\bin\javac.exe"
SET JAVA="%JAVA_HOME%\bin\java.exe"

SET LIB=lib
SET BIN=bin
SET TEST_SRC=test
SET TEST_BIN=build-test
SET JUNIT_JAR=%LIB%\junit-platform-console-standalone-1.11.4.jar

echo ==========================================
echo    WORKER JAVA - TEST SUITE
echo ==========================================
echo.

if not exist "%BIN%\br" (
    echo [1/4] bin/ nao compilado — executando build primeiro...
    call build.bat
    if ERRORLEVEL 1 exit /b 1
) else (
    echo [1/4] bin/ OK.
)

echo [2/4] Compilando testes...
if exist "%TEST_BIN%" rmdir /s /q "%TEST_BIN%"
mkdir "%TEST_BIN%"

powershell -Command "$all=Get-ChildItem -Path 'test' -Recurse -Filter '*.java'; $all | ForEach-Object { '\"' + $_.FullName.Replace('\', '/') + '\"' } | Set-Content -Path 'test-sources.txt' -Encoding ASCII"
%JAVAC% -encoding UTF-8 -cp "%LIB%\*;%BIN%" -d "%TEST_BIN%" @test-sources.txt
REM Guarda o resultado ANTES do del: o del zera o ERRORLEVEL e a falha de
REM compilacao passava batido � a suite rodava as classes que compilaram e
REM terminava com "[OK] Todos os testes passaram".
SET JAVAC_RESULT=%ERRORLEVEL%
del test-sources.txt

if %JAVAC_RESULT% NEQ 0 (
    echo.
    echo [ERRO] Compilacao dos testes falhou!
    exit /b 1
)

echo [3/4] Executando testes...
echo.
REM O pacote e br.com.lcsistemas, NAO .syspdv: host_hotline e gdoor tem pacote proprio e,
REM com o filtro antigo, os testes deles eram compilados e nunca executados - silencio que
REM parecia aprovacao.
%JAVA% -cp "%JUNIT_JAR%;%LIB%\*;%BIN%;%TEST_BIN%" ^
    org.junit.platform.console.ConsoleLauncher ^
    --select-package=br.com.lcsistemas ^
    --details=tree

SET RESULT=%ERRORLEVEL%
echo.
echo [4/4] Concluido.
if %RESULT% NEQ 0 (
    COLOR 0C
    echo [FALHA] Alguns testes falharam — veja o log acima.
    exit /b %RESULT%
) else (
    COLOR 0A
    echo [OK] Todos os testes passaram.
)
