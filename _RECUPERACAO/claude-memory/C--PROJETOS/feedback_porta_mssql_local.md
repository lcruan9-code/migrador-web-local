---
name: feedback-porta-mssql-local
description: A máquina tem MSSQLSERVER local no ar e ele responde em 127.0.0.1:1434 — container de teste tem de usar porta conferida livre
metadata:
  type: feedback
---

**A porta 1434 não é do container.** Esta máquina tem o serviço `MSSQLSERVER` local rodando, e ele mantém um listener em `127.0.0.1:1434`. O Docker publica em `0.0.0.0:1434` e sobe sem reclamar, mas quem atende `127.0.0.1:1434` é **o SQL Server local** — o JDBC cai nele e devolve "Falha de logon do usuário 'sa'", que parece senha errada do container.

**Why:** perdi uma rodada achando que era a senha (o `sqlcmd` dentro do container aceitava, o JDBC do host não). E é pior que perder tempo: um teste que escrevesse teria escrito no SQL Server do próprio Ruan. Mesma família do [[feedback-mysql-timeout-producao]].

**How to apply:** antes de subir container de teste, escolher porta **conferida livre** com `netstat -ano | grep ":<porta> "` e só então publicar. Se um login JDBC falhar com credencial que o `sqlcmd` interno aceita, conferir primeiro quem está na porta — `netstat -ano | grep ":1434"` mostrando dois listeners é o sintoma. Portas 14833+ estavam livres em 13/10/2026.
