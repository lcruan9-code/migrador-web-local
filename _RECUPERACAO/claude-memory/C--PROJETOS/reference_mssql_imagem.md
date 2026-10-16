---
name: reference_mssql_imagem
description: "GerenciadorSqlServer: escolha de imagem 2022→2025 (fallback por versão), attach de MDF sem copiar LDF, e diagnóstico de readiness"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-07-28T21:45:52.007Z
---

**Estratégia de imagem do SQL Server no worker** (`syspdv/mssql/GerenciadorSqlServer.java`, jul/2026):

- **`prepararInstancia` tenta uma LISTA de imagens**: `2022-latest` PRIMEIRO, `2025-latest` como FALLBACK. Env `MSSQL_IMAGE` força uma única. Método `provisionarComImagem` retorna 0=OK · 1=backup de versão mais nova (tenta próxima) · 2=falha.
- **Por quê 2022 primeiro:** o 2025-latest é mais pesado e, sob carga, dá **erro 17836 "Length specified in network packet payload did not match"** (handshake TDS) — o container fica "Up" mas as conexões falham por minutos até quase estourar o timeout. O 2022 é leve/estável e cobre bancos 2008→2022. O 2025 só é necessário p/ backups **v998** (SQL Server 2025, ex.: HIPER, e alguns ESYSTEM) — nesse caso o attach/restore no 2022 falha com "incompatible/cannot be opened because it is version" e o worker troca p/ 2025 automaticamente (`isVersaoMaisNova`).
- **RAIZ REAL do "não ficou pronto a tempo" (jul/2026):** o probe de readiness usava `sqlcmd -C` (encrypt=ON → handshake TLS), mas a migração real conecta via JDBC `encrypt=false;trustServerCertificate=true` (SEM TLS). O TLS de cold-start falha intermitente (erro 17836 "Length specified in network packet payload…"), então o probe estourava o timeout MESMO com o banco já pronto e acessível por texto puro. **Fix:** `esperarPronto(porta, log)` agora testa por **JDBC plaintext** (mesmo caminho da migração, `loginTimeout=5`, retry 2s) — se conecta, roda. O caminho do sqlcmd (usado depois no restore/attach, que segue com `-C`) é resolvido com `docker exec ... test -f` (instantâneo, sem TLS). Isso torna a escolha de imagem (2022 vs 2025) quase irrelevante para o readiness — o gargalo era o probe, não o SQL Server (que fica pronto em <1min).
- **Diagnóstico:** quando o SQL Server não fica pronto, o worker imprime status do container + `docker logs --tail 20` (em vez de só "RAM < 2GB?"). Timeout de readiness = 360s.
- **Attach de .MDF (opção A do Ruan):** `anexarMdf` copia SÓ o MDF e usa `FOR ATTACH_REBUILD_LOG` (recria o log) — NÃO copia o .LDF (economiza GBs). Fallback: se o attach precisar do log original (banco "sujo"), copia o LDF e usa `FOR ATTACH`. Se falhar por versão, nem tenta o LDF (troca de imagem).
- **Ambas imagens já baixadas** na máquina do Ruan (2022 + 2025) — reaproveitadas, sem download novo.
- **Memória/WSL:** `.wslconfig` (memory=12GB, autoMemoryReclaim=gradual) evita o VmmemWSL estourar; aplicar com `wsl --shutdown` + reabrir Docker. Ver [[reference_hiper]], [[reference_esystem]], [[project_migrador_web]].
