---
name: feedback_runner_actions_quebrado
description: Base de cliente infectada (Grenam+Grandoreiro) quebrou o runner do Actions; como reconhecer e limpar
metadata:
  type: feedback
---

Em 15/10/2026 o deploy do migrador parou de sair. Sintoma: o job fica **`in_progress` para
sempre** e `gh run cancel` não resolve (o GitHub espera o runner confirmar, e quem confirmaria
morreu). No `_diag\Worker_*.log`:

```
ERR Worker] System.ArgumentOutOfRangeException: Expected '3'. Actual '0'. (Parameter 'Length')
```

**A causa não era o runner — era vírus.** A base do cliente SIC (solicitação 5258 do portal LC)
vinha com `sic.exe`, `pdv.exe` e `backup.exe` infectados por **Virus:Win32/Grenam.VA** (infector
de arquivo) e **Trojan:Win32/Grandoreiro** (trojan bancário brasileiro). O Grenam substituiu 59
arquivos dentro de `C:\actions-runner-migrador`, incluindo o `Runner.Worker.exe` — por isso ele
subia sem argumento.

**Como reconhecer o Grenam nesta máquina:**
- Todo arquivo infectado fica com **exatamente 534.016 bytes** e começa com `MZP` (cabeçalho
  Delphi). Pega até `.txt`: um README de documentação virou executável.
- Ele renomeia o original para **`g<nome>`** e se põe no lugar. Então `gfbguard.exe` ao lado de
  `fbguard.exe` é a marca. Cuidado: o Firebird tem `gbak.exe`, `gfix.exe`, `gsec.exe` e
  `gstat.exe` legítimos — o que denuncia é existir o par (`g<nome>` **e** `<nome>`).
- O processo ativo era `%APPDATA%\Ground.exe`. Sem persistência em Run key nem Winlogon.

**Limpeza que funcionou:**
1. `Get-MpThreatDetection` para ver o estrago e a origem; `Remove-MpThreat` + `Start-MpScan`.
2. Repositório: `git checkout -- <pasta>` restaura os binários; apagar as sobras `g*` à mão.
3. Produção: republicar do checkout limpo — o `robocopy /MIR` purga as sobras junto.
4. Runner: **reinstalar inteiro**. Reextrair só o `bin/` NÃO resolve. Guardar `.runner`,
   `.credentials`, `.credentials_rsaparams` e `.env`, apagar o resto (o `_work` é só cache) e
   extrair o pacote oficial por cima.

**Why:** a LC recebe base de cliente todo dia e extrai na mesma máquina que compila e publica o
migrador. Uma base infectada chega ao runner e à produção pelo caminho normal de trabalho.

**How to apply:** quando um deploy passar de ~2 minutos (o normal é ~1m10s), ler o
`Worker_*.log` mais novo antes de esperar mais. E ao ver `.exe` modificado sem motivo no
`git status` do migrador, conferir o tamanho: 534.016 bytes é o Grenam.
Ver [[feedback_nao_ficar_esperando]], [[reference_paradox_sic]].
