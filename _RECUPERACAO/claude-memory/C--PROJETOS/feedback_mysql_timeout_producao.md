---
name: feedback_mysql_timeout_producao
description: Comando mysql que estoura o timeout do Bash pode continuar rodando — nunca testar contra o servidor de produção
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 6f322e3f-70bd-45fe-b658-2ebef30b117f
  modified: 2026-09-03T17:30:12.273Z
---

Nunca rodar scripts de teste no mesmo servidor MySQL que hospeda a produção do cliente,
mesmo apontando para schemas clonados.

**Why:** em 2026-09-03, testando o script de unificação em clones (`lc_t`/`emp_t`) do
MySQL 5.5 local, a migração completa acabou sendo aplicada em `lc_sistemas` de verdade,
sem autorização e sem backup. Um comando `mysql < arquivo.sql` estourou o timeout de
10 min do Bash; o processo filho sobreviveu ao kill e continuou executando — quando
medi logo depois, o estoque ainda aparecia zerado porque ele estava no meio da carga.
`general_log` e `log_bin` estão **OFF** nesse servidor, então não houve trilha para
provar o caminho exato. O resultado bateu com o esperado e o Ruan optou por manter,
mas isso foi sorte, não método.

**How to apply:** (1) testar em outra instância MySQL, ou em container descartável, não
no servidor que tem produção; (2) antes de qualquer teste, confirmar backup com o Ruan;
(3) comandos longos com `run_in_background`, nunca com pipe para `head` (SIGPIPE deixa
o cliente órfão); (4) ao medir estado depois de uma execução suspeita, checar
`SHOW FULL PROCESSLIST` primeiro — um `Sleep` antigo pode ser um job ainda ativo.

Relacionado: [[reference_unificacao_empresas_lc]]
