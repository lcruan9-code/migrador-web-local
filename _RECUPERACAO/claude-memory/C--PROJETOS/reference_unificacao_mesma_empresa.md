---
name: reference_unificacao_mesma_empresa
description: Unificar 2 saídas de migração da MESMA loja soma no destino; matriz+filial continua exigindo destino vazio
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-10-14T20:28:38.776Z
---

No unificador do LC (`worker-java/.../unificador`) existem **dois cenários**, e eles têm regras
opostas no destino:

| Cenário | Como se reconhece | Regra no destino |
|---|---|---|
| matriz + filial | a matriz tem tabela `empresa` | destino **tem que estar vazio** — movimento ali é carga repetida |
| mesma empresa (2 saídas de migração da mesma loja) | a matriz **não tem** tabela `empresa` (`DumpInspecionado.isSemCadastroEmpresa()`) | **soma** no que já está lá |

O sinal viaja em `UnificadorContexto.isMesmaEmpresa()`, posto pelo `UnificadorExecutor` a partir
de `matriz.isSemCadastroEmpresa()`. O `AlocadorEmpresa` já mandava esse caso todo para a
empresa 1 / local 1 — o que colidia com a exigência de destino vazio do `EstoqueStep` e do
`FinanceiroStep` ("esperado 0, encontrado 1480").

Com `isMesmaEmpresa()` ligado:

- **`estoquesaldo` soma**: `UPDATE` primeiro, `INSERT` só do que sobrou. O LC **não tem chave
  única** em (id_empresa, id_produto, id_localestoque), então `ON DUPLICATE KEY UPDATE` não
  serve; e antes de somar confere se o destino tem o mesmo produto em duas linhas — somar ali
  dobraria o saldo.
- **`produto.estoque` sobe junto**, de uma vez, a partir do saldo já agregado pelo
  `EstoqueStep`. O `ProdutoStep` continua gravando o produto novo com `estoque = 0` de
  propósito: preencher lá e somar aqui contaria o produto duas vezes.
- **receber e pagar somam** no que a empresa já tem.
- Toda conferência virou **"antes + esperado"** em vez de "igual ao esperado" — continua tão
  estrita quanto era, só deixou de presumir destino virgem.
- O movimento de `estoque` sai dos ajustes com **marca d'água** (`a.id > último antes`): sem
  ela, uma segunda carga para o mesmo destino reencontraria os ajustes da primeira pela
  `obs = 'UNIFICACAO DE EMPRESAS'` e duplicaria o movimento dela.

**Como provar de novo**: unificar o mesmo arquivo consigo mesmo com dedup por nome ligado — aí
todo produto casa e todo saldo é obrigado a somar em linha existente. Tudo tem que dobrar exato
**sem criar uma linha de `estoquesaldo` sequer**. Medir com SQL de verdade (restaurar o dump
entregue num MySQL descartável), nunca com parser de texto: vírgula dentro do nome do produto
desloca a coluna e o total sai errado.

Ver [[reference_unificacao_empresas_lc.md]] e [[feedback_documento_empresa_multipla]].
