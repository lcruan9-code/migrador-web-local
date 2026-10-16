---
name: feedback_errorlevel_apagado_por_del
description: Em .bat, qualquer comando entre o build e o teste de ERRORLEVEL apaga a falha — o portão passa a mentir
metadata:
  type: feedback
---

No `worker-java/run-tests.bat` o `javac` dos testes falhava e **ninguém via**: a suíte rodava só
as classes que compilaram e terminava com `[OK] Todos os testes passaram`. Foram 15 testes
sumindo em silêncio.

A causa é batch puro: havia um `del test-sources.txt` **entre** o `javac` e o
`if %ERRORLEVEL% NEQ 0`. O `del` deu certo, então zerou o ERRORLEVEL e engoliu a falha do
compilador.

**Why:** um portão que não falha é pior que não ter portão — ele dá confiança falsa, e foi
exatamente por isso que uma mudança de assinatura passou do build para o commit sem que a
suíte real tivesse rodado.

**How to apply:** em `.bat`, capture o resultado na linha seguinte ao comando que importa
(`SET RESULT=%ERRORLEVEL%`) e só depois faça limpeza; teste `%RESULT%`, nunca `%ERRORLEVEL%`
depois de outro comando. E quando a contagem de testes **cair** entre duas rodadas, desconfie
do compilador antes de comemorar o verde.
