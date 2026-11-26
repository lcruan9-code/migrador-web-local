# UNIPLUS — estado

- **Objetivo:** sistema novo no worker (`syspdv/uniplus/`) + promover no portal de "Incompleto"
  para "Ok". Era o sistema com mais entregas manuais do catálogo: **17 migrações**.
- **Origem:** `bazar.backup` — dump **PostgreSQL custom** (`PGDMP`), 73,5 MB, banco `unico`,
  schema `public`, **813 tabelas** (103 com linha). Gerado por **PostgreSQL 9.4.4** → o worker
  sobe `postgres:9.4` pelo `DetectorPostgres`.
- **Cliente da base:** mercadinho/bazar em **Quissamã/RJ** — 3.376 produtos, 5 entidades.
- **Escopo:** produto / cliente / fornecedor + lookups + **receber e pagar** (liberados em 26/11/2026
  por decisao do operador, com a limitacao registrada — ver abaixo).
- **Etapa atual:** publicado — portão verde e prova real nos dois regimes.
- **Atualizado:** 2026-11-26

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| origem **postgres**, schema `public`, `MAP.put` no `RegistroSistemas` | Firebird é o default; sem registro o worker abriria o `.backup` como Firebird | `teste-sistemas-registrados.mjs` |
| recon em container `postgres:9.4`, porta 55432 | é o que o `GerenciadorPostgres` faz em produção | `pg_restore` com **0 erros** |
| **os nomes do script existem iguais** no PostgreSQL | o script roda sobre staging MySQL; podia ter renomeado | conferência nome a nome: 24/24 em `entidade`, 32/32 em `produto`, 2/2 em `cidade`, `produtoean`, 3/3 em `hierarquia` e `saldoestoque` |
| **adapter detecta a variante de schema** | existe um UNIPLUS com tabelas `est_produto`/`est_departamento` (script `3 - ...OUTRO TIPO DE NOME.txt`); sem a trava, essa base passaria por todos os steps e sairia vazia **sem aviso** | `MigracaoUniplus.conferirVariante` |
| **receber e pagar liberados na tela** | decisão do operador em 26/11/2026, ciente de que só o caminho de exclusão está provado | ver a seção própria |
| fornecedor do produto **pelo código** (`idfornecedor`), não pelo nome | código não erra por grafia; o script casava `razao_social` | — |
| **o balcão não migra** | contrato §5 | nesta base não existe nenhum com nome de balcão |

## O financeiro: mapeado a partir do banco (não há script)

Nenhum dos 4 scripts do setor toca em receber ou pagar. O modelo saiu da estrutura — e o que o
sustenta **não é dedução por nome de coluna**: são os **comentários que o próprio UNIPLUS grava no
catálogo** (`pg_description`), lidos em 26/11/2026:

| o que o banco declara | valor |
|---|---|
| `financeiro.tipo` | **"P=Pagar; R=Receber"** |
| `financeiro.status` | **"A=Aberto; Q=Quitado; E=Excluído"** |
| `financeiro.saldo` | **"saldo restante para quitação"** |
| `financeiro.juros` / `multa` | **percentuais**, não valor realizado |
| `financeiro.tipoorigem` | "0 Manual, 1 PDV, 2 Faturamento, 3 Compra, 4 Devolução, 5 Negociação" |
| `tipodocumentofinanceiro.acao` | **"0=ContaCorrente; 2=Receber; 3=Pagar; 10=Cheques; 11=Cheques Terc"** |

**Receber e pagar são a MESMA tabela** (`financeiro`), separados pelo `tipo`. O filtro dos steps é
`tipo = 'R'|'P' AND status = 'A' AND saldo > 0 AND tipodocumentofinanceiro.acao = 2|3`.

**O `acao` é o que separa dívida de cliente de recebível de cartão** — por estrutura, não por lista
de nomes de empresa. É o que importa aqui: os 9.963 títulos em aberto (R$ 308.570,38) são
**todos** de cartão (`acao = 20`), com a **CIELO** e a **CEF MATRIZ** no lugar do devedor.

Outros achados do mapeamento, que valem para o próximo cliente:

- **Não existe uma única FK nem CHECK** em `financeiro`: `idorigem`, `identidade` e
  `idtipodocumentofinanceiro` ligam por convenção de nome. Nada no banco impede um `tipo` fora de
  R/P — por isso o filtro é explícito.
- `eventofinanceiro` + `eventofinanceirodestino` são a **criação** do título, não a baixa
  (`eventofinanceirodestino.idfinanceirolancamento` → `financeiro.id`, bate em 9.963 de 9.963).
  A baixa moraria em `financeirolancamento` e `eventofinanceiroorigem`, **as duas vazias**.
- `contacorrente` é o **caixa da loja** (1 linha, "Caixa(padrão)"), não conta de cliente: os 3.743
  lançamentos são sangria e suprimento.
- A única venda a prazo do PDV (finalizador "Crediário") está **cancelada** e não gerou título —
  então nem por ela dá para ver a mecânica do crediário.

### Estado dos dois steps

Os steps **existem** (`UniReceberStep`, `UniPagarStep`), o adapter os chama e os grupos estão
**liberados na tela do portal** (decisão do operador em 26/11/2026). O que está e o que não está
provado:

- **O caminho de exclusão está PROVADO contra dado real:** o `UniReceberStep` roda sobre os 9.963
  títulos e leva zero, logando o porquê — `acao=20 (Cartão débito): 7.876 títulos, R$ 229.636,06`
  e `acao=20 (Cartão crédito): 2.087, R$ 78.934,32`, que somam exatamente os 9.963 e os
  R$ 308.570,38 medidos.
- **O caminho de inclusão NUNCA processou uma linha:** zero crediário, zero duplicata, zero
  cheque, zero `tipo = 'P'`, zero título quitado ou excluído (o `status` 'Q'/'E' também não foi
  exercitado).

**O que fazer na primeira base com crediário:** rodar o step e conferir a linha que ele loga
(quantidade e soma) contra o relatório do próprio UNIPLUS **antes** de entregar ao cliente. É a
primeira vez que o caminho de inclusão vai rodar de verdade. A limitação está registrada no javadoc
do `UniReceberStep` e do `UniPagarStep`, e o motivo de o sistema **não** estar em
`SISTEMA_GRUPOS_INDISPONIVEIS` está comentado lá.

## As 4 correções sobre o script do setor

| # | o script faz | o worker faz | por quê |
|---|---|---|---|
| 1 | resolve o SIMPLES e **logo depois** o NORMAL por cima, sobrescrevendo | o regime da tela escolhe a coluna (`tributacaosn` / `situacaotributaria`) e a tabela ('B' / 'A') | é o defeito do LC WEB que o contrato §5 proíbe |
| 2 | `precominimovenda` → `preco_venda2` | **não migra** | é um **piso** de preço; no `preco_venda2` o PDV venderia por ele. O LC não tem coluna de preço mínimo |
| 3 | cliente **sem filtro** (toda entidade vira cliente) | só `entidade.cliente = 1` | a origem já tem a informação |
| 4 | fornecedor do produto por **nome** (`razao_social`) | por **código** (`idfornecedor`) | nome erra por grafia |

Também: o telefone do fornecedor vai nos campos próprios (o script gravava só dentro de um
`concat(...)` na obs, deixando `fone` e `fax` em branco — contrato §5), e o descarte de categoria
genérica é por **igualdade**, nunca por `LIKE`: a base tem "ACESSÓRIOS EM GERAL" (185 produtos) e
"DOCES EM GERAL" (16), e um `LIKE '%GERAL%'` jogaria fora **201 produtos** de categoria boa.

## Números medidos na origem × obtidos no destino

| entidade | origem | destino (prova real) | bate |
|---|---:|---:|:--:|
| produtos | 3.376 | **3.376** | ✅ |
| soma do preço de venda | 30.482,62 | **30.482,62** | ✅ |
| produtos com ST (CSOSN 500 → CFOP 355) | 124 | **124** | ✅ |
| produtos sem ST (CFOP 289) | 3.252 | **3.252** | ✅ |
| produtos com NCM | 3.376 | 3.376 | ✅ |
| NCMs distintos | 16 | 16 (+1 fixo = 17) | ✅ |
| categorias (16 hierarquias, nenhuma genérica) | 16 | 16 (+1 fixo = 17) | ✅ |
| unidades novas (13 siglas, 10 já no LC) | 3 | 3 (+36 fixas = 39) | ✅ |
| clientes (5 entidades com `cliente = 1`) | 5 | 5 (+2 fixos = 7) | ✅ |
| fornecedores | 0 | 0 | ✅ |
| clientes com telefone | 2 | 2 | ✅ |
| CEST | 0 válidos | 0 (só o fixo) | ✅ |
| receber / pagar | 0 (todos de cartão) | 0 / 0 | ✅ |
| soma do estoque | −209.158,09 | **0,00** | ✅ ver nota |

**Nota do estoque — a origem não tem estoque.** O `saldoestoque` traz 2.908 linhas, **todas
negativas**. Não é convenção de sinal: medi que o saldo gravado é igual a `entradas − saídas` em
**2.908 de 2.908**, e o `movimentoestoque` (110.193 linhas) tem **0,00 de entrada** contra
209.158,09 de saída — este cliente nunca registrou entrada de mercadoria no UNIPLUS, só vendeu.
O `AjusteGeralStep` zera os negativos e o produto chega com 0. É o que a origem tem, não perda da
migração.

**Nota do código de barras:** chegaram 3.200 dos 3.376. Dos 176 sem barra, **162 já vêm assim da
origem** (156 sem `ean`, 4 cujo `ean` só repetia a `referencia`, 2 com código maior que o campo do
destino); os outros 14 foram recusados pelo corretor de GTIN do `AjusteGeralStep` por não serem
GTIN escaneável. **21 produtos carregam o código original na `referencia`** e nenhum foi parar na
observação.

**Acento:** a origem é UTF-8 limpo (0 mojibake). "limão" chega como "LIMAO" porque a tabela `SUBS`
do `AjusteGeralStep` tira acento de todo texto de **todos** os sistemas, de propósito — mesma
constatação do ERP RETAGUARDA.

## Arquivos criados/alterados

```
worker-java/src/br/com/lcsistemas/syspdv/uniplus/MigracaoUniplus.java          (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniUtil.java             (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniCidades.java          (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniEntidadeSql.java      (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniCategoriaStep.java    (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniUnidadeStep.java      (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniNcmStep.java          (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniCestStep.java         (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniFornecedorStep.java   (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniClienteStep.java      (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniProdutoStep.java      (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniFinanceiroSql.java    (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniReceberStep.java      (novo)
worker-java/src/br/com/lcsistemas/syspdv/uniplus/step/UniPagarStep.java        (novo)
worker-java/test/.../uniplus/step/UniRegrasTest.java              (novo, 21 testes)
worker-java/src/br/com/lcsistemas/syspdv/adaptador/FabricaMigracao.java  (case "uniplus")
worker-java/src/br/com/lcsistemas/syspdv/config/RegistroSistemas.java    (MAP.put postgres)
portal/src/lib/catalogoSistemas.ts                                (SISTEMAS; receber/pagar LIBERADOS)
docs/CATALOGO_STEPS.md                                            (linha uniplus)
```

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | BUILD CONCLUIDO COM SUCESSO | 2026-11-26 |
| `run-tests.bat` | **900 testes, 0 falhas** (21 novos) | 2026-11-26 |
| `validar_colunas.ps1` | **39 = a baseline exata**; `uniplus` aparece 0 vezes | 2026-11-26 |
| `npx tsc --noEmit` / `npx next build` | exit 0 | 2026-11-26 |
| 3 testes de contrato do portal | OK | 2026-11-26 |
| **prova real SIMPLES** | 12 steps, **0 erros**; CST 'B' 102/289 em 3.252 e 500/355 em 124 | 2026-11-26 |
| **prova do filtro do receber** | roda sobre os 9.963 titulos reais e leva **0**, logando os 9.963/R$ 308.570,38 excluidos por `acao=20` | 2026-11-26 |
| **prova real NORMAL** | 3.376 produtos com CST 'A' 00/289; nenhum `id_cst` nulo | 2026-11-26 |

## Pendências e bloqueios

- **Receber e pagar** — liberados na tela desde 26/11/2026, mas o **caminho de inclusão nunca
  processou uma linha**. A primeira base com crediário precisa de conferência contra o relatório
  do cliente antes da entrega. Ver "O financeiro" acima.
- **Variante `est_`** — o adapter detecta e falha com mensagem clara, mas **não migra**. Quando
  chegar uma base dessa variante, implementar a partir do script
  `3 - UNIPLUS - TABELAS COM OUTRO TIPO DE NOME.txt`.
- **`produtoean` (clone por EAN extra)** — o script cria **um produto novo** para cada EAN extra.
  A tabela chegou com **0 linhas**, então não há como provar a regra; o step só usa o
  `produtoean` para **completar** a barra vazia. Quando chegar base com `produtoean` preenchido,
  implementar o clone com dado real.
- **Fornecedor** — nunca exercitado contra dado real (esta base tem zero); o log da distribuição
  do `entidade.fornecedor` está lá para isso.
- **Esta base é atípica:** 5 entidades (2 delas operadora de cartão e banco), nenhum fornecedor,
  nenhuma entrada de estoque, `precocusto` e `customedio` zerados nos 3.376 produtos. Serve para
  provar o caminho do produto e da tributação, não o cadastro de clientes.

## PRÓXIMA AÇÃO EXATA

Nenhuma — o sistema está no ar. Na primeira migração real, conferir no log do job a linha do
`UniProdutoStep` (quantidade, barras e distribuição de CST) contra o que o cliente espera.

## Último ponto seguro

Commit `uniplus` em `main`, no runner e no portal publicado.
