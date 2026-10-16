---
name: reference-inspecao-antes-de-migrar
description: "Padrão para o operador escolher algo que só existe DENTRO do backup enviado, sem pagar a restauração completa duas vezes"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-15T13:41:48.870Z
---

Quando a migração precisa de uma decisão que só pode ser tomada olhando o conteúdo do
backup (qual depósito, qual filial, qual empresa), o padrão é **inspecionar entre o
upload e o finalize** — não antes, não durante o job.

**O gancho.** `enviarMigracaoBanco` (portal, `lib/migracaoApi.ts`) aceita
`antesDeFinalizar?: (jobUuid) => Promise<Partial<OpcoesBanco>>`. Ele roda com o arquivo
já no worker e o job ainda não iniciado; o que devolver é mesclado no corpo do
`/api/finalize`. Quando presente, **força o caminho fatiado** — no POST único upload e
finalize são a mesma requisição e não existe momento para perguntar nada.

Isso permite manter o upload no fim do assistente (como o Ruan pediu em 14/09/2026) sem
que a escolha vire adivinhação.

**A leitura barata.** `GerenciadorPostgres.setSomenteTabelas(List)` acrescenta `-t` ao
`pg_restore`. O backup do cliente GESTORES tem 645 MB e restaurá-lo é a parte cara da
migração; `est_local_estoque` tem dezenas de linhas e sai em segundos. O container é
removido no `finally` inclusive em erro — inspeção abandonada não pode deixar container
de pé (mesmo vazamento dos H2 esquecidos, ver [[reference_migrador_relatorios]]).

**Onde o isolamento mora.** `SISTEMAS_COM_LOCAL_ESTOQUE = new Set(["gestores"])` no
portal e a classe no pacote do próprio sistema no worker. Quando o segundo sistema
precisar, entra no Set e em lugar nenhum mais — nunca `if (sistema === "x")` espalhado
pela tela. Ver [[feedback_isolamento_sistemas]].

**Regra de produto que veio junto:** a inspeção nunca pode ser o que impede a migração.
Se falhar, a tela mostra a causa real, um botão de tentar de novo, e uma saída manual
(digitar o código / somar todos). Bloquear sem saída deixa o operador encurralado.

**Caso concreto (GESTORES/BRAJAN, 14/09/2026).** `est_estoque` tem uma linha de
`saldo_atual` por (`id_produto`, `id_local`); `est_local_estoque(id_local, cod_local,
desc_local)` dá o nome. O script do setor fixava `cod_local = 2` — o depósito DAQUELE
cliente. A consulta virou `SUM(saldo_atual) GROUP BY id_produto` com filtro opcional de
local: um caminho só serve escolher e somar, porque dois caminhos divergem na primeira
manutenção.
