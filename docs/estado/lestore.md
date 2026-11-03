# LE STORE (Automatec Sistemas) — estado

- **Objetivo:** adicionar o sistema LE STORE ao worker, pacote isolado `syspdv/lestore/`.
- **Origem:** `backup_2026-11-03_09-53-19.backup` — pg_dump custom (PGDMP), servidor
  **PostgreSQL 17.2**, banco de origem chamado **SOFTMOBILE**, schema `public`, 149 tabelas
  (57 com linha, 92 vazias), 1,8 MB.
- **Referência do setor:** `2 - SCRIPT NOVO 2.txt` (Drive, pasta `LE STORE - AUTOMATEC
  SISTEMAS`). O `3 - PROJETO.fcs` é binário de ferramenta do analista — não é fonte de
  mapeamento.
- **Escopo:** produto, cliente, fornecedor, lookups e o financeiro (receber e pagar).
- **Etapa atual:** publicado
- **Atualizado:** 2026-11-03

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| sistema irmão = **LINK PRO** | mesma forma: Postgres, cidade por IBGE, CST por regime, fornecedor→produto | `syspdv/linkpro/` |
| o de-para fiscal pergunta a existência na **tabela cst inteira**, não na do regime | é o que faz a cadeia existir: a origem grava CSOSN na coluna de CST e vice-versa | `LestoreTributacaoTest` |
| `historico` = "MIGRACAO LE STORE" | o script diz **"MIGRACAO GESTOR FLEX"** — sobra de copiar/colar | script linha 292 |
| fornecedor **sem** coluna `codigo` | o script faz `alter table ... add column codigo` como rascunho; o destino não tem a coluna | `banco_novo.sql` |
| telefone por **prioridade**, não por posição | o único fornecedor da base tem telefone1/2 vazios e só celular1 — pela regra do script chegaria sem telefone | medição item 8 |
| estoque **somado**, não filtrado por setor | resolve o "## VERIFICAR OS SETORES E EMPRESAS" que o próprio analista deixou escrito | 1 setor (LOJA), 158 linhas, 6.404 un |
| produto→fornecedor pelo **id**, não pelo nome fantasia | nome é chave frágil; o mapa do FornecedorStep já dá o id | contrato §4 |
| `pode_lerpeso` ← `b_peso_balanca` | o script não mapeia o campo; a coluna da origem existe e casa (ambas falsas nos 168, então não muda esta base) | inferência registrada |
| todos os produtos entram **ativos** | não há coluna de ativo/excluído; o único status é `sit_001`, sem domínio documentado, e o script não filtra por ele | medição item 4 |

## Números medidos na origem × obtidos no destino

| entidade | origem | destino | bate |
|---|---|---|---|
| produto | 168 | 168 (0 erro) | sim |
| cliente | 15 | 15 (+2 fixos = 17) | sim |
| fornecedor | 1 | 1 (+2 fixos = 3) | sim |
| soma do estoque | 6.404 | 6.404 | sim |
| produto sem NCM | 6 (NCM de 4 dígitos) | 6 | sim |
| produto sem CEST | 13 | 13 | sim |
| código de barras > 14 | 1 (`3130003E8070B3C`) | 1 campo de barras vazio, valor na referencia | sim |
| barras duplicado | — | 0 | sim |
| cliente com telefone / celular / 2º fixo | 10 / 2 / 5 | 10 / 2 / 5 | sim |
| cliente com cpf-cnpj | 14 de 15 | 14 | sim |
| cliente PJ / PF | 12 / 3 | 12 / 3 | sim |
| cidade (Brasiléia / Epitaciolândia / Rio Branco) | 7+1 sem cidade / 5 / 2 | 8 / 5 / 2 | sim |
| categoria | 1, chamada `PADRAO` | 0 inserida, casa com a fixa id 1 do LC (também `PADRAO`) | sim |
| unidade | 4 linhas, 3 siglas (UN, KG, PC) | 0 inserida, as 3 já existem entre as 36 fixas | sim |
| fabricante | `marca` vazia nos 168 | 0 inserida | sim |
| receber / pagar | **0 linhas** nas 4 tabelas | 0 | sim |

### Tributação, nos dois regimes (base real, 168 produtos)

| regime do portal | id_cst no destino | significado | CFOP |
|---|---|---|---|
| SIMPLES | 21 nos 168 | CSOSN **400** — Não tributada pelo Simples | 289 nos 168 |
| NORMAL  | 5 nos 168  | CST **40** — Isenta | 289 nos 168 |

Nenhum produto sem CST nem sem CFOP nos dois regimes. **Era aqui que a cópia de outro
sistema teria quebrado**: um `switch` fechado com `default: null` devolveria nulo para os 168,
porque 40 e 400 não estão na cadeia de troca — eles passam direto por já existirem no LC.

## Arquivos criados/alterados

- `worker-java/src/br/com/lcsistemas/syspdv/lestore/` — 13 arquivos (adapter + 12 em `step/`)
- `worker-java/test/br/com/lcsistemas/syspdv/lestore/step/` — `LestoreTributacaoTest` (6),
  `LestoreRegrasTest` (6)
- `worker-java/src/br/com/lcsistemas/syspdv/config/RegistroSistemas.java` — `MAP.put("lestore", …)`
- `worker-java/src/br/com/lcsistemas/syspdv/adaptador/FabricaMigracao.java` — case `lestore`
- `portal/src/lib/catalogoSistemas.ts` — entra em `SISTEMAS` e `SISTEMAS_POSTGRES`
- `portal/src/lib/sistemasCatalogados.ts` — sai de lá (era `lestoreautomatecsistemas`,
  tarja "Incompleto"); agora a tarja sobe para "Ok" sozinha
- `docs/CATALOGO_STEPS.md`, `docs/MEMORIA_MIGRACAO.md`

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | sucesso | 03/11 |
| `run-tests.bat` | **684 testes, 0 falhas** (+11 novos) | 03/11 |
| `validar_colunas.ps1` | **48 linhas** (o baseline), sem `lestore` | 03/11 |
| `tsc --noEmit` | exit 0 | 03/11 |
| `next build` | sucesso | 03/11 |
| 3 scripts `.mjs` do portal | OK | 03/11 |
| **prova contra a base real** (Postgres 17 em Docker → H2 modo MySQL) | tabela acima, SIMPLES e NORMAL, 0 erro em todos os steps | 03/11 |
| **financeiro com títulos montados à mão** | os 7 casos saíram como previsto (ver abaixo) | 03/11 |

### O financeiro, caso a caso

As quatro tabelas do financeiro vieram **vazias** no backup do cliente, então a regra de "em
aberto" foi exercitada com títulos inseridos na cópia restaurada:

| caso | esperado | obtido |
|---|---|---|
| em aberto, cheio (R$ 500) | entra inteiro | R$ 500,00 |
| baixado (`data_pagamento`) | não entra | não entrou |
| cancelado (`data_cancelamento`) | não entra | não entrou |
| pago em parte por `valor_pago` (1000 − 700) | entra o saldo | R$ 300,00 |
| pago em parte por `creceber_parcela` (400 − 150) | entra o saldo | R$ 250,00 |
| quitado só pelas parcelas (200 − 200) | não entra | não entrou |
| em aberto sem cliente | ignorado, com aviso no log | ignorado |

No pagar: cheio R$ 2.000, baixado fora, parcial 1.500 − 500 = R$ 1.000. 

## Pendências e bloqueios

- **O financeiro nunca viu dado real deste cliente.** O backup de 03/11 tem 0 linhas em
  `creceber`, `creceber_parcela`, `cpagar` e `cpagar_parcela`, e `contacorrente` e
  `movimentocontacliente` também estão zeradas. O mapeamento veio do script do setor (que
  migra `creceber`) e da estrutura. **Na primeira migração real com financeiro, confira o
  total em aberto contra o relatório do sistema antigo antes de entregar.**
- A dedução do saldo assume que `creceber_parcela`/`cpagar_parcela` guardam **pagamentos**, não
  carnê. A evidência é a estrutura: `id_formapgto` numa, `id_contacorrente` e `id_caixa` na
  outra. Não deu para conferir contra dado.
- `sit_001 = 3` em 1 produto (`mat_001` 41, "FONTE 12V 10A MAX AMPER"), contra 4 nos outros
  167. Sem domínio documentado no banco. Entrou ativo, como o script faz.
- A tabela `cidades` da origem traz 21 municípios em que `est_001` discorda do prefixo do
  código IBGE (erro de fábrica do LE STORE). A resolução é pelo IBGE, então não afeta; nenhum
  cliente ou fornecedor da base cai nessas 21.
- `subcategoria` existe na origem com 1 linha e o produto tem `sub_001`. O script do setor não
  cobre, e não há step. Se aparecer cliente usando, é daí que sai.

## PRÓXIMA AÇÃO EXATA

Nada pendente. Na próxima base de LE STORE **com** contas a receber/pagar, conferir o total
em aberto contra o relatório do sistema antigo (é a única parte sem prova em dado real).

## Último ponto seguro

Commit no `main`, publicado no worker de produção pelo runner e no portal pela Vercel.
