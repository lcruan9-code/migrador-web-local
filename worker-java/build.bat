@echo off
SETLOCAL
TITLE Worker Java - Build
COLOR 0A

SET JAVA_HOME=C:\Program Files\Java\jdk-17
SET JAVAC="%JAVA_HOME%\bin\javac.exe"

echo ==========================================
echo    BUILD WORKER JAVA (syspdv + host_hotline)
echo ==========================================
echo.

echo [1/3] Limpando pasta bin...
if exist bin rmdir /s /q bin
mkdir bin

echo [2/3] Compilando fontes Java (syspdv + host_hotline)...
powershell -Command "$base='C:/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java/src/br/com/lcsistemas'; $all=@('syspdv','host_hotline') | ForEach-Object { Get-ChildItem -Path ($base+'/'+$_) -Recurse -Filter '*.java' }; $all | ForEach-Object { '\"' + $_.FullName.Replace('\', '/') + '\"' } | Set-Content -Path 'sources.txt' -Encoding ASCII"
%JAVAC% -encoding UTF-8 -cp "lib\*" -d bin @sources.txt
del sources.txt

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERRO] Compilacao falhou! Verifique os erros acima.
    exit /b 1
)

echo [3/3] Copiando recursos...
set "SRC=C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\src"
xcopy /s /y /q "%SRC%\br\com\lcsistemas\syspdv\resource" "bin\br\com\lcsistemas\syspdv\resource\" >nul 2>&1
xcopy /s /y /q "%SRC%\br\com\lcsistemas\syspdv\icon"     "bin\br\com\lcsistemas\syspdv\icon\"     >nul 2>&1
xcopy /s /y /q "%SRC%\br\com\lcsistemas\syspdv\sql"      "bin\br\com\lcsistemas\syspdv\sql\"      >nul 2>&1

echo.
echo ==========================================
echo    BUILD CONCLUIDO COM SUCESSO!
echo ==========================================
