@echo off
REM Conferencia pos-instalacao do Migrador Web na VPS.
REM Rode a partir da pasta do projeto (onde estao worker-java e portal).
setlocal
echo ==========================================
echo   MIGRADOR WEB - conferencia da instalacao
echo ==========================================
echo.

set ERROS=0

if exist "C:\Program Files\Java\jdk-17\bin\javac.exe" (echo [ OK ] JDK 17) else (echo [FALHA] JDK 17 nao esta em C:\Program Files\Java\jdk-17 & set /a ERROS+=1)
where node >nul 2>&1 && (echo [ OK ] Node.js) || (echo [FALHA] Node.js nao encontrado & set /a ERROS+=1)
where git  >nul 2>&1 && (echo [ OK ] Git) || (echo [FALHA] Git nao encontrado & set /a ERROS+=1)
docker ps >nul 2>&1 && (echo [ OK ] Docker respondendo) || (echo [FALHA] Docker nao esta rodando & set /a ERROS+=1)
if exist "C:\Program Files\WinRAR\UnRAR.exe" (echo [ OK ] WinRAR) else (echo [AVISO] WinRAR ausente - uploads .rar nao funcionam)
if exist "C:\Program Files (x86)\cloudflared\cloudflared.exe" (echo [ OK ] cloudflared) else (echo [FALHA] cloudflared ausente & set /a ERROS+=1)

if exist "worker-java\FIREBIRD\Firebird-2.5.9.manual" (echo [ OK ] Firebird embutido) else (echo [FALHA] pasta worker-java\FIREBIRD incompleta & set /a ERROS+=1)
if exist "worker-java\lib\mysql-connector-j-8.0.33.jar" (echo [ OK ] libs Java) else (echo [FALHA] worker-java\lib incompleto & set /a ERROS+=1)
if exist "deploy\estado\admin-senha.txt" (echo [ OK ] admin-senha.txt) else (echo [AVISO] deploy\estado\admin-senha.txt ausente - veja a pasta SEGREDOS)
if exist "portal\.vercel\project.json" (echo [ OK ] vinculo da Vercel) else (echo [AVISO] portal\.vercel ausente - veja a pasta SEGREDOS)
if exist "worker-java\bin\br" (echo [ OK ] worker compilado) else (echo [AVISO] worker nao compilado - rode worker-java\build.bat)
if exist "portal\node_modules" (echo [ OK ] portal com dependencias) else (echo [AVISO] rode: cd portal ^&^& npm ci)

echo.
curl -s -m 5 http://127.0.0.1:8080/health >nul 2>&1 && (echo [ OK ] worker respondendo na 8080) || (echo [INFO] worker fora do ar - rode START_ALL.bat)
curl -s -m 5 -o nul http://127.0.0.1:3000 && (echo [ OK ] portal respondendo na 3000) || (echo [INFO] portal fora do ar - rode START_ALL.bat)

echo.
if %ERROS%==0 (echo RESULTADO: pre-requisitos OK.) else (echo RESULTADO: %ERROS% item^(ns^) obrigatorio^(s^) faltando.)
echo.
if "%~1"=="" pause
