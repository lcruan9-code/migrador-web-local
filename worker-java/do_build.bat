@echo off
SET JAVAC="C:\Program Files\Java\jdk-17\bin\javac.exe"
SET SRC=C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\src\br\com\lcsistemas\syspdv
SET BIN=C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\bin
SET LIB=C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\lib\*
SET SRCRES=C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\src

if exist "%BIN%" rmdir /s /q "%BIN%"
mkdir "%BIN%"

powershell -Command "$src = 'C:/PROJETOS/Ruan/NETBENAS - COWORK/migrador-web-local/worker-java/src/br/com/lcsistemas/syspdv'; Get-ChildItem -Path $src -Recurse -Filter '*.java' | ForEach-Object { '\"' + $_.FullName.Replace('\', '/') + '\"' } | Set-Content -Path '%TEMP%\sources_local.txt' -Encoding ASCII"

%JAVAC% -encoding UTF-8 -cp "%LIB%" -d "%BIN%" @"%TEMP%\sources_local.txt"
IF %ERRORLEVEL% NEQ 0 (
    echo COMPILACAO FALHOU!
    exit /b 1
)

xcopy /s /y /q "%SRCRES%\br\com\lcsistemas\syspdv\resource" "%BIN%\br\com\lcsistemas\syspdv\resource\" >nul 2>&1
xcopy /s /y /q "%SRCRES%\br\com\lcsistemas\syspdv\icon"     "%BIN%\br\com\lcsistemas\syspdv\icon\"     >nul 2>&1

echo BUILD OK
