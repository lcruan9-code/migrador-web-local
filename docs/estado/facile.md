# FACILE — CHS Sistemas (Firebird) — estado

- **Objetivo:** sistema novo no portal. Mapear tudo que a origem permitir, testar e publicar.
- **Origem:** `ANAGELA.fdb` — o cliente entregou com extensão `.chs`; é um Firebird comum e o
  operador renomeou à mão antes de enviar. 113,7 MB, **ODS 12 (engine Firebird 3.0)**,
  página de 16 KB, **210 tabelas de usuário** (89 não vazias). Cópia de trabalho em
  `C:\tmp\facile-origem\ANAGELA.fdb` (o original em `Downloads` não se toca).
- **Cliente de referência:** ANAGELA FIAUX GONÇALVES, CNPJ 00.129.537/0001-56,
  **São Gonçalo/RJ**, **Simples Nacional** (`EMPRESA.REGIME = 1`, e a tabela `REGIME` diz
  `1 = Simples Nacional`). Loja de calçados e confecção. Vendas de 2009-04-10 a **2026-11-30**.
- **Não confundir com `facilsistemas`** (Facil Sistemas, ODS 13.1, 591 tabelas, loja no ES) —
  outro fornecedor, já no worker desde antes. Evidência na tabela de decisões.
- **Escopo confirmado pelo operador:** tudo que a origem tiver, testar e subir com commit.
- **Etapa atual:** implementado, portão verde, prova real feita duas vezes.
- **Atualizado:** 2026-12-07

## Como a origem é por dentro

210 tabelas, **zero chave estrangeira** (8 views, 30 procedures, 20 triggers, 97 PKs) — as
ligações são por convenção e precisam ser conferidas por valor. Charset do banco é **NONE**:
o texto é single-byte **Cp1252**, não UTF-8 (`ã` = 0xE3). A conexão do worker já abre assim
(`ConexaoFirebirdEmbedded.java:68`, `?charSet=Cp1252`) — nada a fazer, mas se alguém trocar
para UTF-8, 34 descrições de produto saem tortas e nenhum teste acusa.

Número é `NUMERIC` nativo gravado como `INT64` com escala (`sc=-2` dinheiro, `sc=-3`
quantidade), **não é texto pt-BR** — ao contrário do CONTROLA ESTOQUE. O `numBR` do
`StepBase` continua sendo usado (CONTRATO §4) e passa esses valores adiante sem mexer,
porque só troca vírgula por ponto quando acha vírgula. Ver o javadoc do `FacileUtil`.

Duas tabelas (`MULTIPDV2`, `TRIBEXT`) são **tabelas externas** apontando para
`c:\erpchs\txt\plubase.txt` e `PLUTRIB.TXT` na máquina do cliente: os dados não estão no
`.fdb` e o servidor recusa a leitura. Ficam fora do escopo — registrado, não ignorado.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| **engine Firebird 3.0.14 do bundle** | ODS do header = 12 | `EngineEmbedded.java:60` mapeia `major == 12` → `Firebird-3.0.14.manual`; o `isql` do bundle abriu a cópia |
| **é sistema NOVO, não o `facilsistemas`** | schema diferente | dos 12 nomes de tabela que os steps do `facilsistemas` usam, só 4 existem aqui, e são genéricos (PRODUTOS, UNIDADES, CLIENTES, CIDADES). Lá: `FORNECEDORES`, `LOCALIDADES`, `ARECEBER`. Aqui: `FORNECEDOR`, `CONTAS_PAGAR`, `TITULO_REC`. E lá são 591 tabelas em ODS 13.1 |
| **CLIENTE não migra — reconfirmado por varredura em 07/12/2026** | a origem não tem cadastro de cliente, e o único comprador do banco é de 2015 | **Não basta olhar a `CLIENTES`** (0 linhas). Varredura das 210 tabelas (208 contadas, 89 não vazias; as 2 restantes são externas e o servidor recusa), cruzando `RDB$RELATION_FIELDS` atrás das 208 colunas com CLIENT/CPF/CNPJ/NOME/FONE/FIADO/CONVENIO: `CAIXA.COD_CLIENTE` nulo ou zero nos **7.579** cupons e `NOME_CLIENTE`/`CNPJ`/`TELEFONE` vazios em todos; `ITENS_VENDA.CLIENTE` vazio nas 10.686; `PGTO_FIADO ≠ 0` em **zero**; `REC_CONTAS`, `ENCOMENDA` e `PEDIDO` vazias. As candidatas que sobraram são outra coisa: `VENDEDOR` (funcionário), `TRANSPORTADORA`, `FORNECEDOR` (migrado) e 6 `NFE` cujo destinatário é o próprio emitente |
| **A RECEBER não migra — decisão do operador em 07/12/2026** | um título de R$ 3,90 de 2015 não é crediário | `TITULO_REC` tem **1 linha**, e ela **carrega nome e CNPJ no próprio registro**: THOR GRANITOS E MARMORES LTDA, `COD_CLIENTE = 48` que não existe em `CLIENTES`. R$ 3,90, vencida em 2015-07-18, `DT_BAIXA` e `VALOR_PAGO` nulos (em aberto). **Este é o único comprador identificável do banco inteiro.** Operador optou por não migrar: um PJ de 2015 e uma cobrança de três reais não ajudam o lojista e entram no LC como cliente que ele não reconhece |
| **A PAGAR não migra — decisão do operador em 07/12/2026** | é log de nota importada, não controle de dívida | `CONTAS_PAGAR` tem 352 linhas e **5 baixas em toda a história**, a última em 2022-12-14. Das 347 sem `DATA_PAGAMENTO`, **247 venceram entre 2016 e 2018** (R$ 152 mil de R$ 195.266,04), enquanto a loja vendeu até 2026-11-30. `VALOR_PAGO` é NULL nas 352. Migrar criaria cobrança inventada. **Liberar quando um cliente trouxer relatório do próprio Facile com as dívidas vivas** |
| **fornecedor deduplicado por CNPJ: 345 linhas → 37 empresas** | a origem recadastra o fornecedor a cada nota | 345 linhas, **37 CNPJ distintos**, nenhum vazio. CALCADOS BEIRA RIO aparece **114×** sob um CNPJ só; o segundo maior tem 56. **Correção de defeito da origem — o operador pode recusar** |
| **o nome não serve de chave de deduplicação** | grafias concorrentes | **2 dos 37 CNPJ têm duas razões sociais** ("VULCABRAS AZALEIA BA CALC E ART ESP SA" × "VULCABRAS BA CALCADOS E ARTIGOS ESPORTIVOS S.A." no 00733658000102; idem no 00954394000117). Vence o menor CODIGO |
| **a ST vem da origem; o código gravado vem do regime** | a origem **tem** CSOSN de verdade | `PRODUTOS.CSOSN`: **102 em 5.343** e **500 em 434** (soma 5.777). CONTRATO §5: ST → CFOP 355, resto → 289. SIMPLES grava pela tabela `B`, NORMAL pela `A` |
| **`PRODUTOS.CST` é ignorada de propósito** | briga com o CSOSN | MEDIDO: CST `'00'` em 2.470 e vazio em 3.307, e **220 produtos têm CST '00' convivendo com CSOSN 500** (que é ST). A empresa é Simples desde sempre, então só o CSOSN foi mantido. Usar o CST perderia a ST de 214 produtos |
| **o saldo de estoque é o da `PRODUTOS_LOJAS`** | o razão desempata | as duas colunas `QTD_ATUAL` divergem em **907 produtos**. Comparando com o SALDO da última linha de cada produto em `ENTRADA_SAIDA`: **PRODUTOS_LOJAS confirma 3.527 e PRODUTOS só 603**. Além disso `PRODUTOS.QTD_ATUAL` é NULL em 2.494 — usá-la zeraria 43% da loja em silêncio |
| **`'SEM GTIN'` é sentinela, não código de barras** | texto no campo numérico | `PRODUTOS.COD_BARRAS` = `'SEM GTIN'` em **163** linhas. `CBARRA` e `GTIN_EMBALAGEM` têm nome de barras e **0 preenchidos** — não servem de reserva |
| **NCM `00000000` e CEST `'00'` são descartados** | não são códigos | 1 NCM `00000000` (produto 2147, "TESTE") e **9 CEST `'00'`** (3 LEGGING, 6 SAPATILHA, todos CSOSN 102 — nem ST têm). Nenhum é código curto a completar: os 5.777 NCM têm 8 dígitos e os CEST reais têm 7 |
| **CEST não é exclusivo de ST** | hipótese natural, e errada | dos 434 com CSOSN 500, só **90** têm CEST; e dos 5.343 com CSOSN 102, **188** têm. As duas colunas são independentes nesta base |
| **CATEGORIA e FABRICANTE ficam no fixo do LC** | não existem na origem | `PRODUTOS.GRUPO` só assume **um** valor (2, em 3.230; NULL nos outros 2.547) e não há tabela de grupo de produto — `SECAO` e `SETOR` têm 1 linha cada, ambas "GERAL", e `CLASSIFICACAO` classifica *pessoas*. `FABRICANTE` tem 0 linhas e `PRODUTOS.FABRICANTE` é vazio nos 5.777 |
| **GRADE não entra** | vazia | `GRADE` e `PRODUTOS_GRADE` com 0 linhas, `UTILIZA_GRADE` = 0 em todos. `PRODUTOS.REFERENCIA` **não** é grade: é referência do fornecedor, confirmada contra `TABREFFORN.COD_REF` e `FORN_PROD.REF_FORNECEDOR` em 2.533 de 2.533 |
| **unidade entra como está** | a tabela da origem se contradiz | `UNIDADES` repete siglas com expansões conflitantes (código 49 = `PC \| PEÇA`, código 76 = `PC \| PC`; idem PAR/PARES e UN). Expandir seria inventar dado (lição do SUPERNET). Só a sigla vazia (1 produto) vira UN |

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produto | 5.777, todos com nome, todos `ATIVO=1` e `LOJA=1` | 5.777 |
| código de barras | 5.592 preenchidos − 163 `SEM GTIN` = **5.429** (5.400 de 13 dígitos, 26 de 8, 3 de 14) | 5.429 com barras |
| NCM | 5.777 preenchidos, todos de 8 dígitos; **69 distintos**, 1 deles `00000000` | 68 (+1 fixo); 67 com descrição do catálogo |
| CEST | 269 produtos com 7 dígitos, mas só **7 códigos distintos**; 9 com `'00'` | 7 (+1 fixo); 269 produtos com CEST |
| unidade | PA 2.707 · PE 1.393 · PR 1.190 · UN 349 · PC 137 · vazio 1 | 3 novas (PA/PE/PR) + 2 reaproveitadas das 36 fixas |
| categoria / fabricante / grade | não existem | 0 (ficam os fixos) |
| cliente | **0** cadastrados; 1 comprador avulso dentro do `TITULO_REC` (PJ, 2015) | não migra |
| fornecedor | 345 linhas / **37 CNPJ** | 37 (+2 fixos) |
| vínculo produto↔fornecedor | `FORN_PROD`: 3.598 linhas, 3.538 produtos, **3.486 casam com fornecedor cadastrado** | 3.486 com fornecedor próprio, 2.291 no PADRÃO |
| a receber | 1 título de R$ 3,90, vencido em 2015-07-18, em aberto (THOR GRANITOS, cód. 48 órfão) | não migra (decisão do operador) |
| a pagar | 347 "em aberto" / R$ 195.266,04 — histórico abandonado | não migra (decisão do operador) |
| estoque | `PRODUTOS_LOJAS` cobre os 5.777, com 794 negativos | negativos zerados pelo `AjusteGeralStep` |

## Arquivos criados/alterados

**Criados** (`worker-java/src/br/com/lcsistemas/syspdv/facile/`):
`MigracaoFacile.java` + `step/` com `FacileUtil`, `FacileFornecedorStep`, `FacileUnidadeStep`,
`FacileNcmStep`, `FacileCestStep`, `FacileCstCfopStep`, `FacileProdutoStep` (8 arquivos).

**Teste:** `worker-java/test/br/com/lcsistemas/syspdv/facile/step/FacileRegrasTest.java`
(13 testes: ST pela origem × código pelo regime, CFOP que acompanha o CST, `SEM GTIN`,
NCM/CEST sem completar zero, origem da mercadoria, unidade preservada, tipo por documento).

**Wire-up:** `adaptador/FabricaMigracao.java`, `portal/src/lib/catalogoSistemas.ts` (entrada +
`SISTEMA_GRUPOS_INDISPONIVEIS`), `docs/CATALOGO_STEPS.md`.
Sistema Firebird **não** precisa de `RegistroSistemas` — esse é só para origem com banco
externo (SQL Server, Postgres, MySQL).

**Corrigido de passagem:** `docs/CONTRATO_MIGRACAO.md` §7 ainda dizia que o
`validar_colunas.ps1` tem "48 linhas de saída conhecidas". Desde 04/12/2026 a baseline é
**zero**.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 07/12/2026 |
| `run-tests.bat` | **1.076 testes, 0 falhas** (eram 1.063; +13 deste sistema) | 07/12/2026 |
| `validar_colunas.ps1` | **OK — nenhum problema** (238 tabelas, 827 INSERTs) | 07/12/2026 |
| `npx tsc --noEmit` | OK (precisou apagar o `.next` corrompido antes — os erros eram todos em `.next/dev/types/*`, arquivo gerado) | 07/12/2026 |
| `npx next build` | OK | 07/12/2026 |
| `teste-sistemas-registrados.mjs` | OK (121 sistemas na tela, 58 com origem que exige registro) | 07/12/2026 |
| `teste-planilha.mjs` / `teste-velo-grade.mjs` | OK | 07/12/2026 |
| **prova real** — `POST /api/processar` no worker de teste (porta 8099) contra `ANAGELA.fdb`, UF RJ / SAO GONCALO / SIMPLES | ver abaixo | 07/12/2026 |

### Prova real — 9 steps, 0 erros

| step | inseridos | esperado | bate? |
|---|---|---|---|
| FornecedorStep | 37 (308 duplicatas colapsadas) | 37 | sim |
| UnidadeStep | 3 novas, 2 reaproveitadas das 36 fixas | 3 | sim |
| NcmStep | 68 (1 descartado: `00000000`); 67 com descrição | 68 | sim |
| CestStep | 7 (1 valor descartado: `'00'`) | 7 | sim |
| ProdutoStep | **5.777** | 5.777 | sim |
| GrupoTributacaoStep | 103 | — | — |

Contadores internos do `ProdutoStep`, todos conferindo com a medição da origem:

```
com ST=434   com barras=5429   com NCM=5776   com CEST=269
com fornecedor proprio=3486 (os outros 2291 no fornecedor PADRAO)   sem unidade=0
regime do portal=SIMPLES (tabela B) | com ST -> 500 CFOP 355 | sem ST -> 102 CFOP 289
FornecedorStep: ... sem cidade pelo IBGE=0
```

Rodada duas vezes (jobs `c8973550` e `b214a0d1`). A segunda foi depois de corrigir um
contador de log do `UnidadeStep` que dizia "reaproveitadas=3" onde o certo é 2 — contava
entradas do mapa (6 valores crus) em vez de siglas distintas (5). Só a mensagem mudou;
nenhum número de migração mudou entre as duas rodadas.

## Pendências e bloqueios

- **Nenhum dos 7 CEST veio com descrição** do catálogo `CEST` da origem (`com descricao=0`).
  Entram só com o código, que é o que a nota precisa. Sem impacto fiscal.
- 1 NCM (`39233090`) entra **sem descrição**: é NCM válido e simplesmente falta no catálogo
  do cliente. Não foi inventada descrição.
- `MULTIPDV2` e `TRIBEXT` dependem de `.txt` na máquina do cliente — se algum dia o PLU ou a
  tributação do PDV precisarem vir, pedir esses arquivos junto com o `.fdb`.
- O banco **não se identifica** como CHS/Facile: a marca não aparece em `EMPRESA`,
  `INFO_COM.OBS` nem `VERSAO_BD` (0 linhas). O nome veio do operador; a única pista no banco
  é o caminho `c:\erpchs\...` das tabelas externas.

## PRÓXIMA AÇÃO EXATA

Nenhuma — publicado em 07/12/2026. "Facile (CHS Sistemas)" aparece no portal de produção
(`https://migrador-web-delta.vercel.app`).

Quando o primeiro cliente real rodar, conferir no `.sql`: 37 fornecedores, 5.777 produtos,
**434 com CFOP 355** (os de substituição tributária) e nenhum produto com o texto `SEMGTIN`
no `codigo_barras`.

## Último ponto seguro

`908db22` — "feat: novo sistema FACILE (CHS Sistemas, Firebird ODS 12)", 15 arquivos,
push em `backup/main` em 07/12/2026. Portal republicado pelo `deploy\Publicar-Producao.ps1`
no mesmo dia (deployment `dpl_DP84ws9hEQ8zKaYsMS79uSCuh3zz`).

**Worker em produção:** o runner self-hosted estava fora do ar quando o push saiu, e o job
"Deploy do worker" ficou em `queued` — o `C:\migrador-worker` seguiu sem o pacote `facile`
por cerca de uma hora, com o portal já oferecendo o sistema. Subindo o runner
(`C:\actions-runner-migrador\run.cmd`, é interativo, **não** é serviço do Windows) o job
`47909998506` rodou e passou; `C:\migrador-worker` recebeu os 7 fontes + classes e o worker
reiniciou (pid novo, `/health` = 200).

> **Armadilha:** push verde não significa worker atualizado. Conferir
> `rtk gh run list -L 1` e, na dúvida, `ls C:\migrador-worker\src\...\<sistema>`.
