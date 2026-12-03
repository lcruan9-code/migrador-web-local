# ECF FS — estado

- **Objetivo:** adicionar o sistema **ECF FS** ao worker e ao catálogo do portal.
- **Origem:** `DADOS.sql` — dump MySQL (HeidiSQL, servidor 5.7.26), 235 MB, schema
  **`ecf-local`** (com hífen), 37 tabelas.
- **Escopo confirmado pelo operador:** só cadastro. **Sem financeiro** ("nesse banco não vai
  ter nada de financeiro para uso do cliente, pode pular"). Não há script do setor.
- **Etapa atual:** pronto (portão verde + prova real nos dois regimes); falta commit/push e publicar o portal
- **Atualizado:** 2026-12-03

## O que é o ECF FS

Frente de caixa (SAT/NFC-e) de uma loja de roupa e artigo infantil
(`empresa`: P. S. FARIAS PRESENTES / BOUTIQUE DA MILE, SP, **regime SIMPLES**). Não é
retaguarda: não tem cliente, fornecedor, estoque nem financeiro. O que existe de cadastro é
**produto** (26.806) mais as tabelas fiscais de apoio (`ncm`, `cest`, `cclasstrib`).

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| origem = `mysqldump` | o dump traz `CREATE DATABASE` + `USE`, caso já tratado pelo `GerenciadorMysqlDump` (igual ao STI3) | linhas 16-17 do dump |
| **nunca qualificar a tabela de origem** no SELECT | o schema é `ecf-local`, com hífen: `FROM ecf-local.produto` é erro de sintaxe. Os steps de dump MySQL já consultam sem qualificar e usam o schema default da conexão | `SysonProdutoStep.java:83` |
| `RegistroSistemas` com database `ecf-local` | `MYSQL_DATABASE` vira `CREATE DATABASE IF NOT EXISTS \`ecf-local\`` (crase no entrypoint) e o nome entra como argumento posicional do `mysql` — sem espaço nem glob, passa | `GerenciadorMysqlDump:164,250`; restore conferido em 03/12 (37 tabelas em `ecf-local`) |
| sem `ClienteStep` / `FornecedorStep` | a base não tem tabela de cliente nem de fornecedor. O que existe é `comanda_cliente` (telefone de delivery) e está **vazia** | contagens do dump |
| sem `ReceberStep` / `PagarStep` | decisão do operador + a origem não tem contas | — |
| **sem estoque** | varredura das 640 colunas das 37 tabelas: nenhuma coluna de saldo de produto. As `quantidade_*` são de venda/comanda ou faixa de preço (todas zeradas) | medição item 24 |
| sem `CategoriaStep` | `grupo` tem **0 linhas** e `produto.grupo_produto_id = 0` nas 26.806 | medição itens 13 e 23 |
| descartar `produto.id = -999999` | linha sentinela "RECEBIMENTO PEDIDO" do próprio ECF, não é produto. É a única fora do domínio de `id`, `gtin` e `codigo_interno` | medição itens 1 e 4 |

## Mapeamento `produto` (origem → `lc_sistemas.produto`)

| origem | destino | regra |
|---|---|---|
| `codigo_interno` | `codigo` | único nas 26.806, sem nulo |
| `gtin` (TRIM) | `codigo_barras` | só quando tem 13 dígitos; os 115 curtos são cópia do `codigo_interno` e vão vazios |
| `descricao` | `nome` | vazio ⇒ ignorado (9 linhas) |
| `descricao_pdv` | `descricao` | idêntico à `descricao` nas 26.805 |
| `codigo_fabricante` | `referencia` | **só quando difere do `codigo_interno`** (6.852); nas outras 19.953 é cópia |
| `nome_fabricante` | `id_fabricante` | via mapa NOME→id do `EcfFsFabricanteStep` (77 distintos, 6.916 produtos) |
| `unidade` (TRIM) | `id_unidade` | só valor alfabético (`UN` 26.629, `MT` 1); o resto é lixo (ver pendências) |
| `ncm` (TRIM) | `id_ncm` | só 8 dígitos (11.874 linhas / 294 NCMs) |
| `cest` (TRIM) | `id_cest` | só 7 dígitos (2.582 linhas) |
| `situacao_tributaria_icms` | `id_cst`, `id_cfop` | pelo **regime do portal** — ver abaixo |
| `aliquota_icms` `'18,00'` | `trib_icmsaliqsaida` | texto com vírgula ⇒ `numBR` |
| `aliquota_pis` / `aliquota_cofins` | `trib_pisaliqsaida` / `trib_cofinsaliqsaida` | 0,65 / 3,00 em todas |
| `cst_pis` / `cst_cofins` | `trib_pissaida` / `trib_cofinssaida` | formato `PIS_06` / `COFINS_06`: fica o sufixo (`06`) |
| `origem_tributaria` | `origem_produto` | 0 em todas |
| `preco_venda` / `preco_custo` | `preco_venda` / `preco_custo` + `custo_medio` | |
| `preco_promocional` | `preco_promocao` | preenchido em 120 |
| `STATUS` | `ativo` | `ATIVO`→1 (26.803) · `INATIVO`→0 (3) |
| — | `id_categoria` | fixa 1 (origem não tem grupo) |
| — | `estoque` | 0 — a origem não tem estoque |
| — | `pode_balanca` | **`'N'` em todos** — ver abaixo |
| `dias_validade`, `valor_preco_*`, `quantidade_preco_*`, `codigo_anp`, `cclass_trib`, `p_ibs_*`, `c_benef` | — | zerados/vazios ou reforma tributária: não migram |

### Tributação pelo regime (CONTRATO §5)

A origem traz **CSOSN** em `situacao_tributaria_icms` (a loja é SIMPLES), e ele bate 1:1 com
`tipo_tributacao` e com o CFOP — medido em 03/12/2026, 26.805 linhas:

| `tipo_tributacao` | `situacao_tributaria_icms` | `cfop` | linhas |
|---|---|---|---|
| NORMAL | 102 | 5102 | 26.617 |
| ST | 500 | 5405 | 185 |
| NORMAL | 102 | 5101 | 3 |

Por isso a chave é o **`tipo_tributacao`**, que é independente de regime:

| `tipo_tributacao` | SIMPLES (tabela B) | NORMAL (tabela A) | CFOP |
|---|---|---|---|
| `ST` | CSOSN `500` | CST `60` | **355** |
| `ISENCAO` | CSOSN `400` | CST `40` | 289 |
| resto | CSOSN `102` | CST `00` | 289 |

Nunca as duas tabelas em sequência; o portal manda `SIMPLES` ou `NORMAL`.

### `pode_balanca = 'N'` (medição que contraria o nome da coluna)

`produto.codigo_balanca` **não é PLU de balança**: é cópia do `codigo_interno`. Medido em
03/12/2026 nas 26.805 linhas — **18.068 iguais ao `codigo_interno`, 8.737 em zero e
`0` diferentes**. E o `gtin` é um EAN-13 **gerado** pelo próprio ECF
(`1000000` + `codigo_interno` + DV) em 26.464 das 26.805; só **226** têm EAN-13 de outro
prefixo (código de fábrica de verdade). A loja é boutique infantil, não pesa mercadoria.

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produto | 26.806 − 1 sentinela − 9 sem descrição = **26.796** | 26.796 |
| unidade | `UN` 26.629 · `MT` 1 · lixo 20 · vazio 157 | 36 fixas (UN e MT já existem?) + o que faltar |
| ncm (usados pelo produto) | 294 distintos | 1 fixa + 294 |
| cest (usados pelo produto) | a medir no step | 1 fixa + os usados |
| fabricante | 77 nomes distintos | 1 fixa + 77 |
| categoria | 0 (`grupo` vazia) | 1 (só a fixa) |
| cliente / fornecedor / receber / pagar / estoque | — | não migram |

## Arquivos criados/alterados

| arquivo | o que é |
|---|---|
| `worker-java/src/br/com/lcsistemas/syspdv/ecffs/MigracaoEcfFs.java` | adapter (6 steps + os 3 compartilhados) |
| `.../ecffs/step/EcfFsUnidadeStep.java` | unidade a partir de `produto.unidade`, só valor alfabético |
| `.../ecffs/step/EcfFsNcmStep.java` | só os NCMs usados, com alíquota da tabela oficial da origem |
| `.../ecffs/step/EcfFsCestStep.java` | só os CESTs usados, com descrição da tabela oficial |
| `.../ecffs/step/EcfFsFabricanteStep.java` | fabricante a partir de `produto.nome_fabricante` |
| `.../ecffs/step/EcfFsCstCfopStep.java` | carrega `mapaCstA`/`mapaCstB` do destino |
| `.../ecffs/step/EcfFsProdutoStep.java` | o produto, com a regra fiscal por regime |
| `worker-java/test/.../ecffs/step/EcfFsTributacaoTest.java` | 11 testes: CST/CFOP por regime, sufixo do CST de PIS/COFINS, filtro de unidade, limpeza de NCM/CEST |
| `worker-java/src/.../config/RegistroSistemas.java` | `ecffs` → `mysqldump` no schema `ecf-local` |
| `worker-java/src/.../adaptador/FabricaMigracao.java` | o `if ("ecffs")` |
| `portal/src/lib/catalogoSistemas.ts` | cartão no grupo MySQL, `SISTEMAS_MYSQLDUMP`, grupos indisponíveis |

## Resultado real dos testes

Todos em 03/12/2026.

| verificação | resultado |
|---|---|
| restore do dump em container descartável (3308) | OK — 37 tabelas em `ecf-local`, ~20 s |
| **prova real SIMPLES** (origem MySQL 3308 → H2 modo MySQL com `banco_novo.sql`) | 26.796 produtos · 9 ignorados (descrição vazia) · **0 erros**, 161 s |
| **prova real NORMAL** (mesmo caminho) | idêntico: 26.796 · 9 · 0 erros |
| CST/CFOP no SIMPLES | id 15 = CSOSN `102` tabela B / CFOP 289 → 26.611 · id 22 = CSOSN `500` / CFOP **355** → 185 |
| CST/CFOP no NORMAL | id 1 = CST `00` tabela A / CFOP 289 → 26.611 · id 9 = CST `60` / CFOP **355** → 185. **Nenhum produto sem CST nos dois regimes.** |
| lookups | unidade 37 (36 fixas + `MT`) · ncm 295 (1 + 294) · cest 59 (1 + 58) · fabricante 78 (1 + 77) · categoria 1 |
| nada de financeiro nem estoque | cliente 2 · fornecedor 2 · receber 0 · pagar 0 · ajusteestoque 0 · estoque 0 · estoquesaldo 0 (só as linhas fixas do LC) |
| `pode_balanca` | 0 produtos marcados, como decidido |
| `grupotributacao` | 593 (592 gerados + a fixa) |
| `build.bat` | OK |
| `run-tests.bat` | **1014 testes, 0 falhas** |
| `validar_colunas.ps1` | 48 linhas = baseline conhecida, nenhuma do ECF FS |
| `tsc --noEmit` · `next build` | OK |
| `teste-planilha.mjs` · `teste-sistemas-registrados.mjs` · `teste-velo-grade.mjs` | OK (o de sistemas registrados já conta o `ecffs`: 117 na tela, 55 com origem registrada) |

## Pendências e bloqueios

- `produto.unidade` tem 20 linhas com lixo (`,` `.` `0` `61` `40` `58` `5` `39` `10` `8,`
  `+` `2` `MT` `1`) e 157 só com espaço. Decisão tomada: **só valor alfabético vira
  unidade**; o resto fica sem `id_unidade` (o LC trata como unitário).
- A tabela `ncm` da origem (11.218 linhas, versão única `17.1.B`) é **tabela oficial de
  terceiro**, não cadastro do cliente: os produtos usam só 294 NCMs. O `NcmStep` leva só os
  usados, aproveitando `aliquota_nacional`/`aliquota_importado` da tabela quando existir
  (291 dos 294 estão lá; faltam `39249090`, `66104420`, `94044000`).
- `cest` da origem tem o mesmo caráter (1.326 linhas, com `descricao`), e tem **cest
  repetido** com NCM diferente (`0100100` aparece 2×) — o step tem de pegar um por código.

## PRÓXIMA AÇÃO EXATA

Commit + `git push` (atualiza só o worker pelo runner) e
`powershell -File deploy/Publicar-Producao.ps1 -Forcar` (o portal não sobe no push).

## Último ponto seguro

nada commitado
