# SYS ALA (Web Systems Technology) — estado

- **Objetivo:** mapear o sistema SYS ALA do zero (não há script do setor), implementar o pacote
  isolado no worker, provar contra a base real e publicar no portal.
- **Origem:** `banco.backup` — dump **PostgreSQL custom** (`PGDMP`), **654,6 MB**, banco
  **`SYS_DADOS`**, gerado por **PostgreSQL 9.3.2**, `client_encoding = LATIN1`.
- **Escopo confirmado pelo operador:** cadastros completos + **receber** + **pagar**
  ("vai ter contas a pagar também").
- **Gabarito do cliente:** `CONTAS A RECEBER.PDF` — 240 páginas, emitido pelo próprio SYS ALA em
  **26/11/2026 16:01**, sem nenhum filtro (todos os tipos, cidades, formas, status, empresas).
- **Etapa atual:** medição (recon do banco delegado).
- **Atualizado:** 2026-11-27

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| origem **postgres**, exige `MAP.put` no `RegistroSistemas` | Firebird é o default do worker; sem registro o `.backup` seria aberto como Firebird | `teste-sistemas-registrados.mjs` trava nisso |
| container **`postgres:9.3`** | é a versão que gerou o dump, e é o que o `DetectorPostgres` faz em produção | header do dump: `SYS_DADOS ... 9.3.2` |
| **sistema novo no catálogo** | SYS ALA não aparece em `SISTEMAS` nem em `SISTEMAS_CATALOGADOS` | `grep -i "sys.ala"` sem resultado |

## Números medidos na origem

### Contas a receber — gabarito do PDF do cliente (26/11/2026)

O rodapé da página 240 fecha o relatório inteiro:

| medida | valor |
|---|---|
| **quantidade de títulos em aberto** | **7.560** |
| vencidos | 862.118,35 |
| a vencer | 204.623,56 |
| **total vencido + a vencer (é o que migra)** | **R$ 1.066.741,91** |
| correção (juros da tela) | 685.543,14 |
| total geral (com correção) | 1.752.285,05 |

**As 240 páginas foram parseadas linha a linha** (script em `scratchpad/gabarito_sysala.py`,
CSV com os 7.560 títulos ao lado). O parser **reproduz o rodapé do relatório ao centavo** — é o
que autoriza usar estes números como gabarito:

| medida | parser | rodapé do PDF |
|---|---:|---:|
| títulos | 7.560 | 7.560 |
| vencidos | 862.118,35 | 862.118,35 |
| a vencer | 204.623,56 | 204.623,56 |
| saldo | 1.066.741,91 | 1.066.741,91 |
| correção | 685.543,14 | 685.543,14 |

Mais: **1.383 clientes distintos** com título em aberto, e a forma de pagamento é crediário puro
— **7.534 PROMISSÓRIA** contra 7 cartão de débito, 7 cartão de crédito, 6 PIX, 4 ordem de
pagamento e 2 boleto.

**Duas leituras do PDF que mudam o step — decidir antes de implementar:**

1. **O que migra é o SALDO, não o "Valor Original".** O relatório traz as duas coisas na mesma
   linha e elas divergem sempre que houve pagamento parcial: medido, são **445 títulos** nessa
   situação (ex.: título `806111` da cliente 2958 — original 949,00, saldo 49,00). A soma dos
   valores originais é **1.171.205,75** contra **1.066.741,91** de saldo: migrar o original
   cobraria **R$ 104.463,84 a mais** do cliente final, e o rodapé do relatório não fecharia.
2. **A "Correção" não migra.** São 685.543,14 de juros calculados *pela tela* no momento da
   emissão (a coluna anda junto com `DAtraso`, que chega a 4.002 dias). O LC recalcula juro pelas
   regras dele — migrar isso quase dobraria a dívida. Mesma decisão já tomada no MEGASYS.

### Contas a receber — o filtro, provado contra o gabarito

O banco tem a view **`sys_creceber_saldo_view`**, com `saldo = valor − Σ(receita − juros + desconto)`
— ou seja, a própria casa já define o saldo, e é ela que o step usa. Cruzamento título a título
(cliente + vencimento + valor) contra o CSV do PDF: **7.560 de 7.560 casam, 0 faltando**.

| filtro | títulos | soma |
|---|---:|---:|
| `saldo <> 0` | 7.561 | 1.066.752,41 |
| **gabarito do PDF** | **7.560** | **1.066.741,91** |
| **`saldo > 0`** ← é o que o step usa | **7.560** | **1.066.768,52** |

**As duas diferenças, ambas explicadas e nenhuma por explicar:**

- **+R$ 10,50** — o título `creceber_codigo` 178932 (cliente 3094, venc. 26/12/2026) é o **maior
  código da view**, foi emitido em 26/11/2026 e é o **único** de 26/11 fora do PDF (os outros 31
  daquele dia estão lá). Nasceu *depois* das 16:01 em que o relatório foi impresso. Não é
  divergência, é relógio.
- **−R$ 16,11** — um título de saldo **negativo**, que é crédito do cliente e não dívida.
  Fica de fora de propósito: é a regra da casa (`CRD_SALDO > 0` no MEGASYS, `VL_RESTANTE > 0` no
  ERP RETAGUARDA, `saldo > 0` no UNIPLUS).

**Armadilha anotada:** `saldo > 0` dá 7.560 títulos **por coincidência** — tira o negativo e põe o
título novo. Quem conferir só a quantidade vai achar que fechou. **É a soma que prova.**

### O vencimento é `dprorrogacao`, não `dvencimento`

O relatório imprime a **data prorrogada**. Prova em dois níveis: o título 16203 (cliente 2482) tem
01/12/2019 em `creceber_dvencimento` e 01/01/2020 no PDF; e, no atacado, o corte vencido/a vencer
por `dprorrogacao <= 26/11/2026` devolve **R$ 862.118,35 de vencido — o número exato do rodapé**.
O step usa `COALESCE(dprorrogacao, dvencimento)`.

### Contas a pagar — migra sem filtro, por decisão do operador

`sys_cpagar` tem **17.289 títulos somando R$ 12.849.273,01**, e **nada no banco diz o que foi
pago**:

| | receber | pagar |
|---|---:|---:|
| títulos | 7.560 em aberto | 17.289 |
| **baixas registradas** | **183.970** (`sys_receita`) | **zero** (`sys_despesa` vazia) |
| coluna de status | — | `cpagar_status` NULL em 100% |

A busca pela baixa foi exaustiva e todas as candidatas caíram: `sys_conta` (2 linhas de caixa),
`sys_deb_cred` (2 linhas de cadastro), `sys_transferencia_conta`, `sys_transferencia_doc`,
`sys_cpagar_avulso` e `sys_apagar_areceber_status`, todas vazias ou sem ligação com o pagar. Não
há FK nem coluna de baixa em `sys_cpagar` além dessas duas. E os **17.289 títulos todos** têm
`cpagar_numero_faturamento` apontando para `sys_entrada_doc`: o pagar é gerado pela entrada de
mercadoria, e nenhuma entrada foi baixada.

**A decisão é do operador (27/11/2026).** Ele foi informado do número e da consequência — o
cliente recebe o histórico inteiro como dívida e terá de limpar à mão no LC — e confirmou que
**a loja tem contas a pagar de verdade**, optando por migrar tudo em vez de deixar de fora. Não
foi possível obter relatório do SYS ALA para conferir.

O que o código faz com isso: o `SysAlaPagarStep` detecta a ausência total de baixa e **grava um
aviso no log da migração**, com quantidade e soma, para que o número apareça para quem acompanha
e não fique só na documentação. A base em que o módulo for usado de verdade não dispara aviso: o
`saldo > 0` filtra sozinho.

### Demais entidades — medido na origem

| entidade | origem |
|---|---:|
| produtos | 35.619 (35.558 ativos, 61 inativos) |
| soma do preço de venda (`prod_preco_1`) | 1.337.373,89 |
| produtos com código de barras | 34.186 (34.183 distintos — 3 repetidos) |
| com NCM | 35.619 (coluna NOT NULL) |
| com CEST | 18.536 |
| estoque (`sys_estoque_atual`) | 33.043 linhas, soma 475.401,504 (1.527 negativas, −15.835,447) |
| clientes | 3.211 (1.060 com CPF, 54 com CNPJ) |
| fornecedores | 564 (514 com CNPJ) |
| categorias (`sys_classe_produto`) | 12, usadas por 748 produtos |
| unidades | 2 distintas no produto: "Uni" (35.618) e "Kil" (1) |
| contas a pagar | 17.289 títulos / 12.849.273,01 — **sem nenhuma baixa** |
| empresas | 1 (sem multi-loja neste backup) |

## Prova real, pelo caminho de produção

PostgreSQL 9.3 do cliente em container → **H2 em modo MySQL** com o `banco_novo.sql`, rodando o
`MigracaoSysAla` completo. **Nos dois regimes**, 12 steps, 0 erros.

| medida | esperado | obtido | |
|---|---:|---:|:--|
| produtos | 35.619 | 35.619 | ✅ |
| soma do preço de venda | 1.337.373,89 | 1.337.373,89 | ✅ |
| `id_cst` nulo | 0 | 0 | ✅ |
| ST (CFOP 355) no **NORMAL** | 1.164 | 1.164 | ✅ |
| ST (CFOP 355) no **SIMPLES** | 1.295 | 1.295 | ✅ |
| clientes | 3.210 + 2 fixos | 3.212 | ✅ |
| fornecedores | 564 + 1 fixo | 565 | ✅ |
| **receber: títulos** | **7.480** | **7.480** | ✅ |
| **receber: soma** | **1.050.116,56** | **1.050.116,56** | ✅ |
| pagar: títulos | 17.289 | 17.289 | ✅ |
| pagar: soma | 12.849.273,01 | 12.849.273,01 | ✅ |
| pagar: fornecedores distintos | 258 | 258 | ✅ |

O receber bate **ao centavo** com o previsto a partir do relatório do cliente, e o step loga a
conta: 7.480 migrados, 80 do balcão fora (R$ 16.651,96), 429 pagos em parte, 0 erros.

### O que o `AjusteGeralStep` muda depois, e que NÃO é divergência

Conferir o destino sem saber disso produz três falsos alarmes. Os três foram medidos dos dois
lados e fecham:

| o que parece | o que é |
|---|---|
| estoque subiu de 475.401,504 para **491.236,951** | o ajuste **zera estoque negativo**; a diferença é exatamente 15.835,447, o módulo da soma das 1.527 linhas negativas da origem. Destino fica com 0 negativos |
| barras caíram de 34.186 para **33.394** | o ajuste **realoca barra que não é GTIN válido** — ver a conta fechada abaixo |
| **todos** os 35.619 com CEST/categoria/fornecedor/unidade | `AjusteGeralStep` linhas 495–502 troca esses quatro FKs **nulos por 1**. Perguntar `IS NOT NULL` não prova nada — o que prova é quantos ficaram com FK **diferente de 1** |

Com a consulta certa: **categoria real 514** ✅ (os 748 com classe menos os 234 da classe
DIVERSOS, que é genérica) e **CEST real 18.427** ✅.

### Código de barras: a conta fecha, e no caminho apareceu um defeito do worker

Conferido com o **`GtinValidator` de verdade** (não com SQL que o imita), rodando a cascata do
`AjusteGeralStep` sobre as 34.186 barras da origem:

| | |
|---|---:|
| origem, com `prod_codbarra` preenchido | 34.186 |
| − longas (>15) movidas para a referência **pelo step** | 3 |
| − viraram vazias ao tirar o zero de enchimento | 1 |
| − não escaneáveis, com referência vazia → **referência** | 788 |
| **= permanecem em `codigo_barras`** | **33.394** ✅ |

33.394 é exatamente o que as duas provas mediram. **Nada se perdeu**: 3 + 1 + 788 = 792 = a
diferença entre 34.186 e 33.394.

**Mas 103 desses 33.394 não deveriam estar lá.** São barras não escaneáveis cujo produto já tinha
`codigo` E `referencia` ocupados, então o terceiro degrau da cascata mandaria o valor para
`observacoes`. Isso **não acontece**, e o motivo é um defeito do `AjusteGeralStep` que vale para
**todos os sistemas**, não só o SYS ALA:

```sql
-- AjusteGeralStep.corrigirGtinSql, terceiro degrau:
UPDATE produto SET observacoes = CONCAT(COALESCE(observacoes,''), CHAR(13,10), 'CODIGO MIGRADO: (...)') ...
```

`CHAR(13,10)` com **dois argumentos** é MySQL. No **H2**, que é o destino real do worker, `CHAR`
aceita **um** argumento e o comando é erro de sintaxe — testado em 27/11/2026:
`Syntax error ... CHAR(13[*],10)`. Como o UPDATE sai por `execIgnore`, a falha é **silenciosa** e
o produto fica com a barra inválida onde estava. É mais um caso da armadilha já conhecida de SQL
só-MySQL quebrando no H2 de produção.

**Consequência prática no SYS ALA: nenhum dado se perde** — os 103 mantêm a barra em vez de
mudá-la de campo. Por isso o sistema foi publicado assim. O conserto (`CHAR(13), CHAR(10)`,
testado e compatível com H2 **e** MySQL) é mudança no step compartilhado, afeta todos os sistemas
já entregues e precisa de decisão e commit próprios.

**Os 109 do CEST: eram o número esperado que estava errado, não o step.** A origem tem 18.536
produtos com `prod_cod_cest` não vazio, mas **109 deles têm exatamente o valor `"0000000"`** — um
único valor, em todos os 109. Não há CEST truncado nem com dígito a mais: é preenchimento. A
regra do `SysAlaUtil.cest()` descarta só-zeros, e está certa. O número real é **18.427**, que é o
que o destino produziu.

### Arquivos criados/alterados

```
worker-java/src/br/com/lcsistemas/syspdv/sysala/MigracaoSysAla.java        (adapter)
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaUtil.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaCidades.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaCategoriaStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaUnidadeStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaNcmStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaCestStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaFornecedorStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaClienteStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaProdutoStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaReceberStep.java
worker-java/src/br/com/lcsistemas/syspdv/sysala/step/SysAlaPagarStep.java
worker-java/test/br/com/lcsistemas/syspdv/sysala/step/SysAlaRegrasTest.java  (19 testes)
worker-java/src/br/com/lcsistemas/syspdv/adaptador/FabricaMigracao.java     (case "sysala")
worker-java/src/br/com/lcsistemas/syspdv/config/RegistroSistemas.java       (MAP.put postgres)
portal/src/lib/catalogoSistemas.ts                                          (SISTEMAS)
docs/CATALOGO_STEPS.md                                                      (linha sysala)
```

## Arquivos criados/alterados

<!-- preencher -->

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|

## Pendências e bloqueios

- **Contas a pagar entra SEM prova.** Não há relatório do SYS ALA para conferir e a origem não
  registra baixa, então o número migrado (17.289 títulos / R$ 12.849.273,01) não tem gabarito
  contra o qual bater. É o único pedaço desta migração sem prova real. Se depois chegar um
  relatório de contas a pagar em aberto, é só rodar o step e comparar a linha que ele loga.

- **Incidente 27/11 — a 1ª tentativa de recon derrubou o Docker.** Restaurar o dump INTEIRO num
  `postgres:9.3` encheu o C:: 269 erros de `Input/output error` no `pg_restore`, banco corrompido
  e Docker Desktop pendurado (nenhum comando respondia). Resolvido com o reset do vhdx aprovado
  pelo operador (19,32 GB → C: voltou a 34,2 GB livres). **O worker de produção e o túnel não
  saíram do ar em momento nenhum.** A medição foi refeita em três passos — `pg_restore -l` (TOC,
  não escreve nada) → `--schema-only` → `--data-only -t` só das tabelas que entram na migração —,
  que é como deve ser feito daqui em diante.

## PRÓXIMA AÇÃO EXATA

Restaurar `banco.backup` num container `postgres:9.3` em porta própria (**não** a 5432, que é o
PostgreSQL local do Ruan) e inventariar o schema: tabelas com linha, colunas das tabelas de
produto/pessoa/financeiro, e a contagem que tem de bater com os 7.560 títulos / R$ 1.066.741,91.

## Último ponto seguro

nada commitado; só este arquivo de estado.
