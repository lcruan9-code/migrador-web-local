---
name: reference_limpeza_disco_c
description: "Onde o disco C: entope de verdade nesta máquina e o que é seguro apagar (limpeza de 2026-08-27)"
metadata: 
  node_type: memory
  type: reference
  originSessionId: b8adfdd9-e762-4dbf-881d-ed2966f43ff3
  modified: 2026-10-09T22:09:47.402Z
---

Disco C: tem 389 GB e vive entupindo por causa dos testes de migração. Em 2026-08-27 chegou a **0,18 GB livres** — nesse estado o Docker engine retorna HTTP 500 em toda a API e o pytest quebra com MemoryError/ENOSPC. **Erro 500 do Docker aqui costuma ser sintoma de disco cheio, não defeito do Docker.**

Ordem real dos vilões (medida, não chutada):

| Alvo | Tamanho | Seguro apagar? |
|---|---|---|
| `%LOCALAPPDATA%\Docker\wsl\disk\docker_data.vhdx` | 34 GB | Sim — parar Docker, `wsl --shutdown`, apagar o .vhdx. Docker Desktop recria vazio e volta normal. Perde imagens/containers/volumes. |
| `C:\DB` (.bak/.mdf de cliente) | 11 GB | Só depois da migração entregue. Costuma ter pasta duplicada tipo `DADOS - X` + `DADOS - X (1)`. |
| `%LOCALAPPDATA%\Temp` | 5-6 GB | Sim, **exceto `chunks-*`** (staging de upload da MIA, um deles tinha um .FDB de 541 MB) e a pasta `claude`. |
| `.gradle` (caches + wrapper) | 5 GB | Sim, recriável. O `wrapper` falha em `Remove-Item` por caminho > 260 chars — usar `robocopy <pasta_vazia> <alvo> /MIR` e depois remover. |
| `.android\avd` | 4,4 GB | Sim, emuladores são recriáveis. |
| `npm-cache\_cacache` + `pip\cache` | 4 GB | Sim. Não confundir com `Roaming\npm`, que é pacote global instalado. |
| `ProgramData\MySQL\MySQL Server 5.5\data\ibdata1` | **9 GB** | **Pendente.** Os bancos somam ~50 MB; o resto é inchaço de InnoDB por imports repetidos das migrações. Só encolhe com mysqldump de tudo → parar serviço → apagar ibdata1/ib_logfile* → reimportar. Nunca apagar o ibdata1 sozinho. |

Fora do escopo por decisão do Ruan: Steam (82 GB), Roblox (7,7 GB), hibernação (`hiberfil.sys` 15,9 GB) e `pagefile.sys` (27,8 GB) ficam como estão.

Resultado da passada de 2026-08-27: 0,18 GB → 62 GB livres, sem tocar em código, jogos ou arquivos do Windows. Relacionado: [[project_migrador_web]], [[reference_mssql_imagem]].

## Passada de 2026-09-05: 0,5 GB → 32,3 GB livres

Reincidência: em ~9 dias o C: voltou de 62 GB para 0,5 GB livres. O vilão mudou de posto — **`%LOCALAPPDATA%\Temp` chegou a 22,7 GB, sendo 17,5 GB só de pastas `chunks-*`** (15 delas, de 03 a 05/09). Correção da nota anterior: `chunks-*` **é seguro apagar** quando não há upload da MIA em andamento — basta conferir o `LastWriteTime`, são staging de uploads já concluídos. Só a pasta `claude` do Temp precisa ficar.

Outros: `npm-cache\_cacache` (1,4 GB) e Roblox (7,7 GB, removido a pedido do Ruan nesta passada).

Decisões do Ruan em 2026-09-05 — **não mexer**: Downloads com ~10 GB de .FDB/.rar de cliente (SIACO, COMMERCE_XML/LOG, INICIALIZADOR, Dados.rar, banco hiper), Docker vhdx (7,2 GB), Android SDK+AVD (7,4 GB, o Canhoto Digital depende), e o `ibdata1` do MySQL 5.5 (**9,8 GB, segue pendente** — ele preferiu não arriscar o dump/reimport). Steam/Dota (`Program Files (x86)` = 116 GB), `hiberfil.sys` e `pagefile.sys` seguem fora de escopo.

**Rotina sugerida:** limpar `Temp` (menos `claude`) é o único passo necessário na maioria das vezes — sozinho rendeu 22,7 dos 31,8 GB desta passada.


**Atualização 2026-09-25 — o vhdx não encolhe sozinho, e as saídas fáceis não existem.** Restaurar bancos de cliente em container (um .BAK de 3,9 GB do JC Sistemas + um Postgres) levou o C: de 15 GB para **0,16 GB livres** no meio da sessão. O que NÃO resolve: `docker rm` do container e `docker system prune -f --volumes` liberam espaço *dentro* do vhdx (1,2 GB recuperados) mas o arquivo de 22 GB no host continua do mesmo tamanho; `wsl --manage docker-desktop --set-sparse true` é **recusado** ("suporte a VHD esparso desabilitado por possível corrupção de dados" — só com `--allow-unsafe`, que não vale a pena); `diskpart compact vdisk` precisa de elevação e não roda na sessão comum. O que sobra: purgar os dados do Docker Desktop (Troubleshoot → Clean/Purge data, ~20 GB de volta, imagens baixam de novo na próxima migração) ou tirar os backups de cliente do `Downloads` (61,9 GB lá em set/2026).

**Passada de 2026-10-09: 4 GB → 28,4 GB livres.** O vhdx do Docker estava com 22 GB para só 7,8 GB de imagens (nenhum container/volume). Ruan aprovou resetar: matar os processos do Docker → `wsl --shutdown` → apagar `docker_data.vhdx` → reabrir o Docker Desktop, que recriou o disco vazio e respondeu em menos de 2 min. Esse é o caminho que funciona sem elevação. Temp + gradle + npm-cache deram mais 4,6 GB. Downloads já estava vazio (0,05 GB).

**Antes de restaurar qualquer banco de cliente, olhe o espaço livre.** E cuidado ao limpar `%TEMP%`: as pastas `chunks-*` grandes e recentes são upload EM ANDAMENTO do portal — uma delas tinha 8,8 GB escrita 8 minutos antes. Só as antigas (horas) são lixo.
