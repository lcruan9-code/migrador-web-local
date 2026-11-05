# OURO FARMA (VSM) — estado

- **Objetivo:** mapear o sistema **VSM** (farmácia, cliente OURO FARMA) no worker, conferindo
  o script do setor (`2 - SCRIPT.txt`), e publicar.
- **Origem:** dump **mysqldump** de 2,4 GB, `C:\Users\ruanl\Downloads\backup202611041122.sql`.
  Charset `latin1`, **1.056 tabelas**.
- **Etapa atual:** schema lido; medição da base delegada
- **Atualizado:** 2026-11-05

## O nome do banco não é o do script

O dump traz `CREATE DATABASE \`myouro\`` + `USE \`myouro\``. O script do setor fala em
`ouro_farma` — esse é o nome que **ele** dá ao restaurar à mão. No `RegistroSistemas` o banco
tem de ser **`myouro`**, senão o step lê schema que não existe e a migração sai vazia.
Mesma armadilha de [[reference_mysqldump_schema_do_dump]] (I9, que nomeia o banco com o CNPJ).

## Mapa do script do setor → tabelas da origem

| destino LC | origem | observação |
|---|---|---|
| `categoria` | `classes` (CODCLASS, NOMECLASS, COMISSAO) | |
| `fabricante` | `laboratorios` (CODLAB, NOMELAB) | |
| `subcategoria` | `seccoes` (CODSEC, NOMESEC) | script crava `id_categoria = 1` |
| `unidade` | `produtos.UNIAPRESENTA` (char(2)) | existe tabela `unidades` que o script ignora |
| `ncm` | `produtos.NBM` varchar(10) | só os de 8 dígitos |
| `cest` | `produtos.CEST` varchar(10) | só os de 7 dígitos |
| `fornecedor` | `fornecedores` + `cidades` | |
| `produto` | `produtos` (299 colunas) + `stock` + `codigos` + `promocoes` | |
| `cliente` | `clientes` + `endcli` + `telcli` + `cidades` | |
| `receber` | `pendentes` (`saldo>0 and status='A' and tipovenda='P'`) | |
| `pagar` | — | **o script não migra; a origem TEM tabela `pagar`** |

## Pontos que o schema já desmente ou complica

- **Uma loja só — alarme falso.** `lojas` tem 1 linha ("DROGARIA POPULAR", CNPJ
  10959473000174); `stock.CODLOJA` e `pendentes.CODLOJA` são `1` em 100% das linhas, e
  **0** produtos têm estoque em mais de uma loja. O `JOIN` sem filtro do script não
  duplica nada **nesta base**. Ainda assim o estoque vai **somado por produto**
  (`GROUP BY CODPROD`): é o que impede a duplicação se um próximo cliente do VSM tiver
  duas lojas. Mesma decisão do [[reference_hiper]].
- **Vários códigos de barras por produto:** `codigos(CODPROD, CODIGO, IDPBM)`. O script
  **clona o produto** por código extra (dropa a PK de `produtos` e insere de novo) — padrão
  já vivido em [[reference_neopdv]] e [[reference_gigatron]].
- **DDD cravado no script.** Os `UPDATE telcli` metem `(16)` em telefone de 8 dígitos e
  cidade `RIBEIRAO PRETO` (3428) / `SP` (24) como padrão. **Isso é do cliente, não do
  sistema:** no worker vem do portal (`cidadeDefaultId`/`estadoDefaultId`), nunca cravado.
- **Tributação:** `produtos.FISCAL` char(3) com de-para gigante no SIMPLES e
  `substr(fiscal,2,2)` no NORMAL — ramifica pelo **regime do portal**
  ([[reference_tributacao_regime]]). O script escolhe à mão qual bloco rodar.
- **`portariaprod` char(2)** é lista de controlados (A1/A2/A3/B1/B2/C1..C5) → o script
  expande para "R. AMARELA: A1" etc. em `produto.portaria_med`.
- **`telcli.NUMEROSEMCARACTER` é coluna gerada (STORED)** — pode travar restore em MySQL
  velho. Confirmar no restore.
- **Telefone em campo próprio:** o script joga TEL/FAX/CONTATO/SAC do fornecedor só na `obs`.
  Contrato §5 manda campo próprio ([[feedback_telefones_campos_proprios]]).

## Inventário medido da origem (05/11/2026)

| tabela | linhas | | tabela | linhas |
|---|---|---|---|---|
| `produtos` | **54.415** | | `pendentes` | 68.948 |
| `codigos` | 58.626 | | `pagar` | **12.231** |
| `stock` | 54.415 | | `clientes` | 1.958 |
| `laboratorios` | 1.711 | | `endcli` | 1.154 |
| `seccoes` | 154 | | `telcli` | 457 |
| `classes` | **7** | | `fornecedores` | **106** |
| `promocoes` | 1.412 | | `lojas` | **1** |

**Produto** — `NOMEPROD` preenchido em 100%; `BARRAS` vazio em 372; preço zero/nulo em 25;
`SITUACAO` = `A` em 54.414 e `X` em **1**; `TIPOPROD` = `R` em 54.412 e `M` em 3.
NBM com 8 dígitos em 28.723 (**645 distintos**); CEST com 7 em 28.543 (235 distintos).
`CSTPIS` e `CSTCOFINS` são **NULL em 100%** dos 54.415.
Estoque: soma 106.327,17, **2.265 negativos**, 46.054 zerados.

**Unidade** — 20 siglas em `UNIAPRESENTA` (UN 33.966, CP 9.136, FR 4.427, CA 1.839, BG 1.606,
FA 1.345, AM 876…) e 20 vazias. Existe tabela `unidades` (24 linhas) que o script ignora.

**Cidade** — resolução limpa: **1.154 de 1.154** `endcli.CODCID` casam com `cidades`, e
**todos** os 1.154 têm `CODIBGE` de 7 dígitos. Não precisa de cidade padrão para endereço.

**Cliente** — 1.958, **todos `FJ='F'`** (drogaria de bairro); 310 sem CPF; **nenhum cadastro
de balcão** (busca por CONSUMIDOR/BALCÃO/À VISTA deu zero, com e sem acento). 1.136 têm
endereço, 18 têm mais de um. Telefone: `TIPOTEL` CELULAR 327, RESIDENCIAL 106, CONTATO 14,
COMERCIAL 9.

**Receber** — `STATUS` L 67.767 / A 1.181; `TIPOVENDA` P 67.004 / C 1.937 / V 7.
O filtro do script (`SALDO>0 AND STATUS='A' AND TIPOVENDA='P'`) dá **1.167 títulos /
R$ 51.074,11**. `SALDO>0` sozinho dá 1.181 / R$ 52.155,00 — ou seja, **o filtro de `STATUS`
não corta nada** (saldo positivo e `A` são a mesma coisa aqui) e o de `TIPOVENDA` corta
**14 títulos de `TIPOVENDA='C'`, R$ 1.080,89**. Nenhum órfão: 0 títulos com `CODCLI`
inexistente ou zero.

**Pagar — o que o script joga fora.** 12.231 títulos, dos quais **65 em aberto
(`STATUS='0'`, `DATABAIXA IS NULL`, `SALDO>0`) somando R$ 26.150,75**. Os 12.137 com
`STATUS='9'` estão todos baixados (saldo 0, `DATABAIXA` preenchida) e os 29 com `STATUS='3'`
têm saldo 0. `DATAVENC` tem valor anômalo (máx. **8070-01-23**) — sanear.

## `FISCAL` é origem + CST num campo só — e o script erra 477 produtos

`produtos.FISCAL` é `char(3)`. As 25 combinações medidas provam a leitura: **1º dígito =
origem da mercadoria (0-8), 2º e 3º = CST**. Nenhum dos 25 valores escapa disso.

```
000 31494   060 22320   500 439   200 51   300 28   520 13   020 11   400 10
800 9       290 8       010 7     560 5    260 3    220 2    600 2    700 2
790 1       051 1       530 1     240 1    510 1    540 1    090 1    190 1   210 1
```

O script do setor enumera 13 combinações e, **no que sobra, usa o próprio `FISCAL` como se
fosse o código tributário**. Isso casa por acidente com códigos CSOSN que existem:

| FISCAL | o que é | o script grava | o certo |
|---|---|---|---|
| `500` (439 prod.) | origem 5, CST 00 | CSOSN **500** = ICMS já retido por ST | CSOSN 102 |
| `300` (28 prod.) | origem 3, CST 00 | CSOSN **300** = imune | CSOSN 102 |
| `400` (10 prod.) | origem 4, CST 00 | CSOSN **400** = não tributada | CSOSN 102 |
| `010`,`090`,`190`,`290`,`790`,`051`… | CST 10 / 90 / 51 | **não casa → `id_cst` NULL** | pelo CST |

São **439 produtos que o PDV deixaria de tributar** por achar que o ICMS já foi retido, mais
28 tratados como imunes e 10 como não tributados. Lendo `FISCAL` como origem+CST, todos os
54.415 caem na regra certa — e ainda sobra o **`origem_produto`**, que o script descarta.

**De-para adotado** (ramifica pelo regime do portal, ver [[reference_tributacao_regime]]):

| CST da origem | NORMAL (tab. A) | SIMPLES (tab. B) | CFOP | de onde vem |
|---|---|---|---|---|
| 00 | `00` | `102` | 289 | script |
| 20 | `20` | `400` | 289 | script (contraintuitivo, mas é a regra do setor) |
| 40 | `40` | `300` | 289 | script |
| **60** (22.328 prod.) | `60` | `500` | **355** | script + contrato §5 (ST) |
| 10 (9 prod.), 30 (1) | `10` / `30` | `202` | **355** | derivado: é ST, mesma convenção do 70→202 |
| 51, 90 (12 prod.) | `51` / `90` | `102` | 289 | padrão do script para o que não tem regra |
| vazio / NULL | `00` | `102` | 289 | script |

`origem_produto` = 1º dígito do `FISCAL` (`'0'` quando vazio).

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| banco é `myouro`, não `ouro_farma` | o `USE` do dump sobrepõe o banco padrão | `CREATE DATABASE \`myouro\`` na linha 13 do dump; único `USE` do arquivo |
| ler `FISCAL` como **origem + CST** | as 25 combinações medidas só fecham assim | `OurofarmaTributacaoTest`; 1º dígito sempre em 0-8, par final sempre um CST válido |
| estoque **somado** por `CODPROD` | protege contra duplicação se houver 2 lojas | `stock` tem PK `(CODLOJA, CODPROD)`; hoje 1 loja, 0 produtos em duas |
| clone por código de barras, **estoque só no principal** | o script copia o estoque em cada clone e multiplica o saldo | 4.575 códigos extras; um produto tem 71 → entraria com 71× o estoque |
| `pagar` entra, ligado por `IDFAVORECIDO` | o script não migra, e o `CODFORN` perde títulos | 65 de 65 casam por `IDFAVORECIDO`; só **55** por `CODFORN` |
| receber: só `TIPOVENDA='P'` | decisão do operador em 05/11/2026 | corta 14 títulos de `'C'`, R$ 1.080,89 |
| `SITUACAO='X'` entra **inativo**, não sumido | o cliente não perde cadastro e a origem é respeitada | 1 produto em 54.415 |
| acento consertado no **Java**, não no SQL | o `CONVERT` destrói o que está certo | devolve NULL em **361 dos 373** nomes não-ASCII |
| `AN` **não** vira "R. AMARELA" | são 200 antibióticos, não psicotrópicos da lista A | distribuição de `PORTARIAPROD`; a origem tem coluna `ANTIBIOTICO` |
| `nome` continua sendo o `NOMEPROD` | é o que o balconista lê no PDV há anos | `NOMECOMPLETO` difere em 18.681 produtos e foi para a `descricao` |
| endereço: RESIDENCIAL primeiro, depois menor id | 18 clientes têm mais de um e o script não escolhe | `TIPOEND`: RESIDENCIAL 1.125 de 1.154 |
| promoção: a de início mais recente | 209 produtos têm mais de uma vigente (um tem 10) | preço vem de `promocoes_detalhes` com `ATIVO='S'` |
| `id_planocontas` = 29 (`ID_PLANOCONTAS_REC`) | contrato §3 manda herdar | o script do setor usa 28 — **confirmar com o operador** |

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | SUCESSO | 05/11/2026 |
| `run-tests.bat` | **710 testes, 0 falhas**; `OurofarmaRegrasTest` e `OurofarmaTributacaoTest` [OK] | 05/11/2026 |
| `validar_colunas.ps1` | **48 linhas** (a linha de base), **0** menções a ourofarma | 05/11/2026 |
| `npx tsc --noEmit` | OK | 05/11/2026 |
| `npx next build` | OK | 05/11/2026 |
| os 3 `.mjs` do portal | OK | 05/11/2026 |
| restore do dump pelo `GerenciadorMysqlDump` | `true` em **211 s**, 1.056 tabelas, contagens idênticas à medição | 05/11/2026 |
| **prova contra a base real** (myouro → H2 modo MySQL) | tabela abaixo; **0 erros em todos os 14 steps**, 537 s | 05/11/2026 |
| reprova do `ClienteStep` depois da correção do telefone | 1.958 clientes, **397 com telefone** (era 392), 1.136 com endereço | 05/11/2026 |

### Origem × destino na prova real

| entidade | origem | destino | bate |
|---|---|---|---|
| categoria / subcategoria / fabricante | 7 / 154 / 1.711 | 7 / 154 / 1.711 | ✅ |
| unidade | 20 siglas (8 já existiam) | 12 novas, 48 no total | ✅ |
| ncm / cest | 645 / 235 | 645 / 235 | ✅ |
| fornecedor | 106 (99 com `IDFAVORECIDO`) | 106 | ✅ |
| **produto** | 54.415 + 4.574 códigos extras | **58.989** | ✅ |
| cliente | 1.958 | 1.958 | ✅ |
| **receber** | **1.167 / R$ 51.074,11** | **1.167 / R$ 51.074,11** | ✅ |
| **pagar** | **65 / R$ 26.150,75** | **65 / R$ 26.150,75** | ✅ |
| produtos sem CST | — | **0** | ✅ |
| receber / pagar órfão | — | **0 / 0** | ✅ |
| estoque | soma 106.327,17 (−17.970 negativos) | 124.297,17 | ✅ esperado: o `AjusteGeralStep` zera negativo (contrato §5) |
| grupos de tributação | — | 1.808 (`GrupoTributacaoStep`, compartilhado) | — |

**A correção fiscal, provada:** `FISCAL='300'` tem **28** produtos na origem e no destino só
**2** caíram em CSOSN 300 — exatamente os 2 de CST 40, que é a regra do setor. Os 28 foram
para 102, como deviam. Mesma coisa nos 439 do `FISCAL='500'`. CFOP 355 em 22.680 linhas
(22.669 de CSOSN 500 + 11 de CSOSN 202).

### O acento some — e o defeito não é deste pacote

`ADOÇANTE` chega ao destino como `ADOCANTE`. Rastreado byte a byte: o JDBC lê `c3 87` (Ç
correto), `OfUtil.txt` preserva e `fit` preserva. Quem tira é o **`AjusteGeralStep`**
(compartilhado), que tem a tabela `SUBS` removendo acento de `nome`, `razao_social`,
`endereco` e `bairro` — de propósito, em todos os sistemas.

A tabela tem um buraco: cobre `À Á Ã Â`, `È É Ê`, `Ì Í Î`, `Ù Ú Û Ü`, `Ç` e `Õ`, e **esquece
`Ó`, `Ô`, `Ò` e `Ö`**. É por isso que `DERMAGLÓS` manteve o acento e `ADOÇANTE` perdeu.
Inconsistência que vale para 70+ sistemas; **fora do escopo deste commit**, anotada como
tarefa à parte.

**O que o teste pegou antes de ir para produção:** a primeira versão do `OfUtil.portaria`
mandava todo `A*` para "R. AMARELA" e marcaria os **200 produtos `AN`** (antibióticos) como
psicotrópico de lista A. E o `validar_colunas.ps1` pegou `ie_indicador` e `id_pais` no INSERT
de `fornecedor` — colunas que só existem na `cliente`.

## Pendências e bloqueios

- **O financeiro não tem gabarito externo.** O operador não tem o relatório de contas a
  receber em aberto do VSM. Os R$ 51.074,11 batem com a conta da origem, mas não foram
  conferidos contra o que o sistema antigo mostra ao lojista — que foi exatamente o que
  revelou o corte de um centavo no [[reference_supernet]].
- **`id_planocontas` 29 × 28.** O contrato manda 29 e o script do setor usa 28. Adotado o 29;
  confirmar com quem conhece o plano de contas do LC.
- **`TESTE VSM` (CODCLI 1) foi migrado**, com 3 títulos somando R$ 28,30. Não é balcão, então
  o contrato não manda excluir. Se o operador não quiser, apaga no LC.
- **Data anômala em `pagar`:** `DATAVENC` chega a **8070-01-23**. Migrada como está.
- **O catálogo tem uma segunda entrada `vsm`** (1 migração, ainda "incompleto"). É o mesmo
  sistema, outro cliente — dá para reusar este pacote assim que aparecer uma base; o único
  desconhecido é o nome do banco dentro do dump.

## PRÓXIMA AÇÃO EXATA

Nenhuma no código. Pedir ao operador uma **migração de verdade pelo portal** (sistema
"OURO Farma VSM", regime do cliente) e conferir com ele produto / cliente / receber / pagar.
Os números a cobrar são os da tabela acima — em especial **1.167 / R$ 51.074,11** no receber
e **65 / R$ 26.150,75** no pagar, que é step novo e nunca passou por conferência humana.

## Último ponto seguro

Commit do mapeamento do VSM / OURO FARMA (ver `git log`).
