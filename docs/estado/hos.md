# HOS — estado

- **Objetivo:** subir o sistema HOS (farmácia/drogaria) para o portal — pacote novo no worker.
- **Origem:** `CADASTRO.FDB` — Firebird **ODS 13 → FB 4.0**, 475,9 MB, 1.050 tabelas (300 com
  dados). Cliente da base de referência: BENDITA FARMA, Biritinga/BA, **empresa única**.
- **Script do setor:** `G:\...\Arquivo\Script\HOS\1 - SCRIPT COMPLETO.txt` — escrito em
  **MySQL contra um schema `hos`**, porque o setor converte a base antes. Os steps leem o
  Firebird direto.
- **Escopo:** subcategoria, fabricante, unidade, categoria, ncm, cest, produto, fornecedor,
  cliente, **convênio**, **convênio×cliente**, receber (crediário) e pagar.
- **Etapa atual:** **entregue** — steps escritos, portão verde e migração provada contra a
  base real (duas rodadas; a primeira pegou um defeito, a segunda fechou todos os números).
- **Atualizado:** 2026-11-10

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| origem é Firebird 4.0, não MySQL | o cliente entrega `.FDB` ODS 13; o script é MySQL porque o setor converte antes | header do .FDB |
| **estoque vem de `ESTOQUES`**, filtrado pela empresa | as duas fontes discordam em 10x; `ESTOQUES` é a tabela própria e é a que o script usa | `ESTOQUES` 4.469 produtos / 480.792 un. · `PRODUTOS.EST_ATUAL` 2.244 / 48.088 — **decisão do Ruan** |
| estoque **mínimo** continua vindo de `PRODUTOS.EST_MINIMO` | é o que o script faz; `ESTOQUES.EST_MINIMO` não foi conferido | leitura do script |
| **crediário: só PAGAMENTO abate, linha a linha** | mesmo número que o setor já entregou nas 10 migrações anteriores | 4.171 títulos / R$ 81.949,55 — **decisão do Ruan** |
| renegociação, estorno e desconto **não** abatem | consequência da decisão acima; são 9+2+1 lançamentos, R$ 652,24 de crédito | medição |
| **três balcões fora**: BALCAO, CONSUMIDOR e VENDA A PRAZO | contrato §5; o terceiro é nome de operação, não de pessoa | nenhum dos três tem crediário — **decisão do Ruan** |
| **convênio implementado** mesmo vindo vazio | HOS tem 10 migrações no catálogo; o próximo cliente pode usar | `CONVENIO` e `CLIENTES_CONVENIOS` com 0 linhas — **decisão do Ruan** |
| filtro do pagar é **numérico**, não `PAGO = 'Não'` | o banco grava `'NÃO'`; com o literal do script o step sai **zerado e sem erro** | 0 linhas × 419 linhas |
| `valor` do pagar é `VALOR_TOTAL_ABERTO` | contrato §5 ("só o que está em aberto"); nesta base dá o mesmo, mas protege cliente com pagamento parcial | as duas somas = R$ 312.678,68 |
| tributação sai de `PRODUTOS.ALIQUOTA` (**texto**) | `ORIGEM_CST` é INTEGER e vale 0 em todos; `PRODUTOS.CST` é 0 ou nulo | 65.816 dos 65.817 casam com `TRIBUTACAO_ICMS` |
| **`trib_icmsaliqsaida` preenchida** a partir do texto da alíquota | o script não preenche, e é por ela que o `GrupoTributacaoStep` agrupa: sem ela, tudo num grupo com ICMS 0% e o PDV para de cobrar | 16 descrições medidas, 13 com percentual |
| NCM casa por `COD_NBM`, não por texto | `PRODUTOS.CLASSIFICACAO` é categoria, não NCM | por código 65.816 · por texto **0** |
| CEST só com 6 ou 7 dígitos | completar 5 dígitos inventaria código fiscal | `17097` na base; o teste trava isso |
| `id_planocontas` do receber = **29** (constante), não 28 do script | contrato §3 e os 60+ sistemas do worker | `StepBase.ID_PLANOCONTAS_REC` |
| `DATA_NASC` 01/01/1900 vira nulo | é o preenchimento automático da origem | amostra do inventário |
| telefone nos campos próprios, com `(00)00000-0000` virando vazio | contrato §5; o script joga tudo na obs e só aceita 14 caracteres | 23 dos 69 fornecedores com marcador |
| parcela do pagar usa `NUM_PARCELAS` | o script escreve `parcela/parcela` (mostra "3/3" na 3ª de 3) | coluna calculada da origem |

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produto | 65.817 (65.809 ATIVO) | 65.817 + clones por código de barras extra |
| código de barras | 63.408 no produto + 246 extras em `COD_BARRAS` | 245 produtos ganham `referencia` |
| estoque | 4.469 produtos, 480.792 un. (`ESTOQUES`, empresa 1) | mesma soma |
| cliente | 1.677 | **1.674** (menos os 3 balcões) |
| fornecedor | 69 | 69 |
| receber (crediário) | 5.441 compras, 4.171 com saldo | **4.171 / R$ 81.949,55** |
| pagar | 419 em aberto | **419 / R$ 312.678,68** |
| convênio / vínculo | 0 / 0 | 0 / 0 |
| NCM | 653 cadastros, 637 com 8 dígitos | ~637 |
| CEST | 1.519 produtos com CEST | ~1.509 casados |
| tributação | CSOSN 102 e 500 apenas | SIMPLES: 102/500 · NORMAL: 00/60 |

## Arquivos criados/alterados

- `worker-java/src/.../syspdv/hos/MigracaoHos.java`
- `worker-java/src/.../syspdv/hos/step/` — `HosUtil`, `HosTributacao`, `HosLookupStep` e os
  13 steps (Categoria, Subcategoria, Fabricante, Unidade, Ncm, Cest, Fornecedor, Produto,
  Cliente, Convenio, ConvenioCliente, Receber, Pagar)
- `worker-java/test/.../syspdv/hos/step/HosRegrasTest.java` (16 testes)
- `worker-java/src/.../syspdv/adaptador/FabricaMigracao.java` — case `hos`
- `portal/src/lib/catalogoSistemas.ts` — entrada `hos` (firebird)
- `portal/src/lib/sistemasCatalogados.ts` — linha `hos` removida (saiu de "catalogado" para
  "no ar")
- `docs/estado/hos.md` (este)

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | verde | 10/11/2026 |
| `run-tests.bat` | **765 testes, 0 falhas** (`HosRegrasTest` 16/16) | 10/11/2026 |
| `validar_colunas.ps1` | 48 linhas — a base conhecida, **nenhuma do HOS** | 10/11/2026 |
| `npx tsc --noEmit` | limpo | 10/11/2026 |
| `npx next build` | compilou | 10/11/2026 |
| `teste-sistemas-registrados.mjs` · `teste-planilha.mjs` · `teste-velo-grade.mjs` | TESTE OK | 10/11/2026 |
| **prova contra a base real** (1ª) | rodou inteira, **0 erros em 16 steps**; pegou 1 defeito | 10/11/2026 |
| **prova contra a base real** (reprova pós-conserto) | **tudo bate**, 0 erros | 10/11/2026 |

### Reprova (396 s, 0 erros) — todos os números fechados

| coisa | esperado | obtido |
|---|---|---|
| produto | 65.831 | **65.831** |
| soma de `produto.estoque` | 483.057 | **483.057** |
| estoque das 15 linhas de clone | 0 | **0** |
| receber | 4.164 / R$ 81.949,55 | **igual** |
| pagar | 419 / R$ 312.678,68 | **igual** |
| cliente / fornecedor / convênio | 1.674 / 69 / 0 | **igual** |
| `codigo_barras` em notação científica | 0 | **0** |
| `id_cst` nulo | 0 | **0** |

Os 483.057 decompõem sem sobra: 480.792 da origem + 2.265 dos saldos negativos que o
`AjusteGeralStep` zera. Nada mais entra.

### Prova real — 1ª rodada (407 s, regime SIMPLES, 0 erros)

| step | inseridos | ignorados |
|---|---|---|
| Categoria 6 · Subcategoria 35 · Fabricante 896 (2 ign.) · Unidade 3 · Ncm 349 · Cest 86 (1 ign.) | | |
| Fornecedor | 69 | 0 |
| Produto | 65.831 | 0 |
| Cliente | 1.674 | 3 (os balcões) |
| Convenio / ConvenioCliente | 0 / 0 | 0 |
| Receber | 4.164 | 1.277 (já quitadas) |
| Pagar | 419 | 0 |
| GrupoTributacao | 1.204 | 0 |

Conferências: `codigo_barras` em notação científica **0** · `id_cst` nulo **0** · ncm,
categoria, subcategoria, unidade, fabricante e cest nulos **0** · balcão no destino **0** ·
pagar **R$ 312.678,68** e receber **R$ 81.949,55** (os dois no centavo) · unidade 39 (36 de
fábrica + 3) · CST 500/CFOP 5405 em 36.956 e CST 102/CFOP 5102 em 28.875 ·
`trib_icmsaliqsaida` 18% em 28.875 e 0 nos 36.956 de substituição.

**O defeito que ela pegou:** o clone de código de barras levava o estoque junto — 15 linhas
de clone carregavam **1.017 unidades a mais**. Corrigido em `HosUtil.estoqueDaLinha`
(clone nasce zerado, regra do OURO FARMA e do VELO), com teste.

**Divergências que não eram defeito:**

- **produto 65.831, não 65.817.** São 65.816 (um produto tem `DESCRICAO` nula e é
  descartado) + **15 clones** de código de barras. O "1 ou 2 clones" era chute meu.
- **receber 4.164, não 4.171.** Os 4.171 vieram de medir `DEBITO - PAGO > 0` **sem
  arredondar**: 7 compras têm resíduo de ponto flutuante (ex.: 1,4e-14). O step arredonda a
  2 casas, como o script. A soma é idêntica no centavo.
- **estoque +2.265** são os 323 saldos negativos que o `AjusteGeralStep` zera (contrato §5).
- **113 produtos ficaram sem `codigo_barras`**, com o código em `referencia`. Não é do HOS:
  é o corretor de GTIN do `AjusteGeralStep`, e **111 dos 113 têm dígito verificador inválido
  ou comprimento que não é GTIN** (68 com 11 dígitos, 41 com 13). Ver Pendências.
- `PRODUTOS.ALIQUOTA` só tem dois valores nesta base (SUBSTITUIÇÃO 36.945 e ICMS 18% 28.871).
  As 16 alíquotas medidas antes estão na `TRIBUTACAO_ICMS`, não no produto.

## Pendências e bloqueios

- **A prova real ainda não voltou.** Sem ela nada disto está provado (contrato §8).
- A base está **viva**: última alteração de produto 09/11/2026 15:07. O cutover precisa de
  cópia nova, não deste snapshot.
- `PRODUTOS_PRECOS` (8.116 linhas, 12% dos produtos) não é usada — o preço sai de
  `PRC_VENDA`, como no script. Se algum cliente usar tabela de preço por empresa, é aqui.
- 10 produtos têm CEST que não casa com a tabela da origem; entram com os 7 dígitos que têm.
- **68 produtos com código de barras de 11 dígitos** acabam sem `codigo_barras` (o código vai
  para `referencia`). Hipótese a confirmar com o cliente: como `COD_BARRA` é DOUBLE, um
  EAN-13 que começa com zero perde os zeros e sai com 11 dígitos — o dígito verificador então
  não fecha. **Não inventei o preenchimento**: completar com zero e aceitar quem "passa na
  conta" acertaria uns e criaria código errado noutros, com risco de colidir com produto
  diferente. Os outros 41 (13 dígitos) têm dígito verificador errado na origem mesmo.
- 1 produto (`CODIGO` 0, sem descrição e sem código de barras) é descartado pelo `WHERE` do
  step e não aparece em "ignorados". Some do destino sem deixar rastro no contador.

## PRÓXIMA AÇÃO EXATA

Nada pendente para entregar. Quando chegar a base de um cliente HOS **com convênio
preenchido**, conferir o `HosConvenioStep` contra dado real — ele nunca rodou com linha
nenhuma, e é o único step do pacote sem prova.

## Último ponto seguro

Commitado e empurrado para `backup main`. Último commit anterior a esta tarefa: `b260a9c`
(faxina do temp).
