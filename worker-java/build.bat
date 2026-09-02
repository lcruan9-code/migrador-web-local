@echo off
SETLOCAL
TITLE Worker Java - Build
COLOR 0A

REM Ancorado em %~dp0 (a pasta deste .bat). Antes o caminho da maquina de
REM desenvolvimento estava fixo aqui, entao o build no runner compilaria os
REM fontes do PC do dev em vez do commit que esta sendo publicado - o CI seria
REM teatro. Com %~dp0 o mesmo script serve dev, producao e runner.
cd /d "%~dp0"
SET "RAIZ=%~dp0"
SET "SRC=%RAIZ%src"

SET JAVA_HOME=C:\Program Files\Java\jdk-17
SET JAVAC="%JAVA_HOME%\bin\javac.exe"

if not exist %JAVAC% (
    echo [ERRO] JDK 17 nao encontrado em %JAVA_HOME%.
    exit /b 1
)

echo ==========================================
echo    BUILD WORKER JAVA (syspdv + host_hotline)
echo ==========================================
echo.

echo [1/3] Limpando pasta bin...
if exist bin rmdir /s /q bin
mkdir bin

echo [2/3] Compilando fontes Java (syspdv + host_hotline)...
powershell -NoProfile -Command "$base = Join-Path $env:SRC 'br/com/lcsistemas'; $all = @('syspdv','host_hotline') | ForEach-Object { Get-ChildItem -Path (Join-Path $base $_) -Recurse -Filter '*.java' }; if (-not $all) { exit 1 }; $all | ForEach-Object { '\"' + $_.FullName.Replace('\', '/') + '\"' } | Set-Content -Path 'sources.txt' -Encoding ASCII"
if %ERRORLEVEL% NEQ 0 (
    echo [ERRO] Nao consegui listar os fontes em %SRC%.
    exit /b 1
)

%JAVAC% -encoding UTF-8 -cp "lib\*" -d bin @sources.txt
REM Guarda o codigo do javac ANTES do del: antes a checagem vinha depois, e
REM acabava lendo o resultado do `del` - uma compilacao quebrada passava como
REM sucesso, que e' exatamente o que o portao do CI precisa impedir.
SET "ERRO_JAVAC=%ERRORLEVEL%"
del sources.txt >nul 2>&1

if not "%ERRO_JAVAC%"=="0" (
    echo.
    echo [ERRO] Compilacao falhou^! Verifique os erros acima.
    exit /b 1
)

echo [3/3] Copiando recursos...
xcopy /s /y /q "%SRC%\br\com\lcsistemas\syspdv\resource" "bin\br\com\lcsistemas\syspdv\resource\" >nul 2>&1
xcopy /s /y /q "%SRC%\br\com\lcsistemas\syspdv\icon"     "bin\br\com\lcsistemas\syspdv\icon\"     >nul 2>&1
xcopy /s /y /q "%SRC%\br\com\lcsistemas\syspdv\sql"      "bin\br\com\lcsistemas\syspdv\sql\"      >nul 2>&1

if not exist "bin\br\com\lcsistemas\syspdv\AppWorker.class" (
    echo [ERRO] O build terminou mas AppWorker.class nao foi gerado^!
    exit /b 1
)

echo.
echo ==========================================
echo    BUILD CONCLUIDO COM SUCESSO!
echo ==========================================
