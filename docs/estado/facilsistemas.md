# FACIL SISTEMAS — estado

- **Objetivo:** implementar o sistema `facilsistemas` no worker (origem Firebird) — antes
  disto ele só existia como script manual no catálogo do portal.
- **Origem:** `C:\Users\ruanl\Downloads\DADOS - FACIL SISTMAS - FIREBIRD\DADOS - FACIL SISTMAS - FIREBIRD\DB.FDB`
  — 474 MB, Firebird **ODS 13.1** (engine 5.0), 591 tabelas, 1.969.411 linhas.
  Loja no Espírito Santo (CEPs 299xx), em operação desde 2025-05.
- **Script do setor:** `G:\...\Arquivo\Script\FACIL_SISTEMAS\1 - SCRIPT.txt` (07/05/2026).
  O `2 - SCRIPT.txt` de que o gabarito saiu **não existe mais** na pasta.
- **Escopo:** produto, cliente, fornecedor, receber, pagar + lookups (unidade, categoria,
  subcategoria, fabricante, NCM, CEST) + grupo de tributação pelo step do núcleo.
- **Etapa atual:** **promovido** — portão verde, prova contra a base real feita (contrato
  seção 8) e sistema liberado no portal e no worker. Falta commitar.
- **Atualizado:** 2026-10-23

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| chave `facilsistemas`, origem Firebird sem `MAP.put` | Firebird é o default do `RegistroSistemas`; só origem não-Firebird exige registro | `RegistroSistemas.FIREBIRD_DEFAULT`; `teste-sistemas-registrados.mjs` passou |
| **promovido em 23/10/2026**: fora de `SEM_VALIDACAO_EM_BANCO_REAL`, dentro de `SISTEMAS` em `catalogoSistemas.ts`, fora de `sistemasCatalogados.ts` | a prova contra o banco real passou e o Ruan liberou | `GuardaCatalogoSmoke` OK (só o `prosystem` segue bloqueado); `FacilSistemasSmoke` agora assegura `facilsistemas -> MigracaoFacilSistemas`; conferido no portal rodando: tarja **"Ok"**, título "Migração automática disponível" |
| **migrar os 1.693 títulos a pagar como estão** | decisão do Ruan em 23/10/2026, com a medição à vista (a origem nunca registra baixa de fornecedor) | ver pendência 1 |
| **`CST_ID` tem 3 dígitos: 1º = origem da mercadoria, 2º-3º = CST** | a tabela `CST` da **própria origem** nomeia `000` = "NACIONAL TRIBUTADA INTEGRALMENTE", `100` = "ESTRANGEIRA - IMPORTACAO DIRETA", `500` = "NACIONAL - CONTEUDO DE IMPORTACAO ≤ 40%" | medição; e `CSOSN_ID='500'` (1.583) coincide **exatamente** com `CST_ID='060'` (1.583) — 500 e 60 são a mesma ST |
| os dois regimes resolvidos, não só o SIMPLES | contrato seção 5 — o script só escreve `where c.tabela='B'` e deixa o NORMAL sem resposta | `FsProdutoStep.csosnDoScript` / `cstDoCstId`; `FacilSistemasSmoke` |
| `origem_produto` preenchido pelo 1º dígito do `CST_ID` | **divergência deliberada do script e do gabarito.** 329 produtos têm origem ≠ 0; deixar vazio faz produto importado sair como nacional na NF-e | distribuição do 1º dígito: 0=5.644, 5=179, 2=130, 1=9, 4=4, 3=4, 7=2, 8=1 |
| telefone em coluna própria, **sem** DDD inventado | contrato seção 5 (telefone em campo próprio). O script manda `formatar_telefone(x, 61)` — DDD de Brasília, default do modelo do setor; esta loja é do ES | gabarito mostra `telefone`/`tel_comercial`/`fax` "sempre vazias"; CEPs 299xx |
| código de barras só de 8 a 14 dígitos | regra da casa; 194 produtos têm 3 a 6 dígitos — numeração interna, no PDV vira leitura errada | distribuição: 13=5.503, 4=100, 8=91, 12=85, 6=75, 14=52, 3=13, 5=6 |
| balcão fora do cadastro, por **nome inteiro** | contrato seção 5; e o filtro por "contém" pegaria GERALDO (fornecedor 172, cliente 91) | `CONSUMIDOR FINAL` (cliente 1) e `SAIDA DE ESTOQUE` (57) têm **0 títulos em aberto** — nada de financeiro se perde |
| `ENTRADA DE ESTOQUE` (fornecedor 1) **fica** | é o fornecedor das compras, não é balcão; excluí-lo derrubaria títulos a pagar | 0 títulos em aberto hoje, mas o risco não se justifica |
| CST de PIS/COFINS/IPI pelos **dois últimos** dígitos | origem é `VARCHAR(3)`, destino é `varchar(2)`; `fit` cortaria `'099'` em `'09'` — outro código | `FsUtil.normCstDoisDigitos`; `FacilSistemasSmoke` |

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produtos | 5.973 (nome em branco: 0) | 5.973 em `produto` |
| — com ST (CSOSN 500 / CST 60) | 1.583 | `id_cfop` = 355; os outros 4.390 com 289 |
| — origem de mercadoria ≠ 0 | 329 | `origem_produto` 1,2,3,4,5,7,8 |
| — desativados (`PRODUTO_DESATIVADO`) | 1 | `ativo` = '0' |
| NCM de 8 dígitos | 5.971 de 5.973 (2 vazios) | distintos em `ncm` |
| CEST de 7 dígitos | 4.897 (1.075 nulos, 1 = '0') | distintos em `cest` |
| unidades **em uso** | 26 das 32 (UN=5.445, CX=135, KG=113...) | só as que o LC ainda não tem, acima das 36 fixas |
| departamentos | 3 (GERAL, INTERMEDIARIO, SETOR) | `categoria` = 1 fixa + 2 (GERAL é excluída por genérica) |
| subgrupos | 6, todos em uso | `subcategoria` = 1 fixa + 6 |
| fabricantes | **0** — os 203 fornecedores têm `FORNECEDOR_FABRICANTE = 0` | `fabricante` só a linha 1 de fábrica |
| clientes | 186 (2 de balcão) | 184 em `cliente` |
| fornecedores | 203 | 203 em `fornecedor` |
| **receber em aberto** | 1.053 de 210.385 — **R$ 24.640,50** | 1.053 em `receber` |
| **pagar em aberto** | 1.693 de 1.693 — **R$ 1.477.387,55** | ver "Pendências" |
| CEP que casa com `LOCALIDADES` | 186/186 clientes e 203/203 fornecedores | ninguém cai na cidade padrão |
| órfãos no financeiro | 0 em receber e em pagar | — |

Fatos que explicam contagem "estranha" e **não** são defeito:
- `DEPARTAMENTOS_ID = 1` (GERAL) nos **5.973** produtos, e GERAL é o nome que o script
  exclui → todo produto fica com `id_categoria` nulo e o `AjusteGeralStep` manda para a 1.
- `FABRICANTES_ID` é **NULL** nos 5.973 produtos — o campo não é usado nesta base.
- Os dois casos saem no log do `FsProdutoStep` (contrato seção 4).

## Arquivos criados/alterados

| arquivo | o que mudou |
|---|---|
| `worker-java/.../syspdv/facilsistemas/MigracaoFacilSistemas.java` | adapter, 14 steps |
| `worker-java/.../facilsistemas/step/Fs*.java` (14 arquivos) | util, cidades por CEP, base de cadastro, 6 cadastros, pessoa, fornecedor, cliente, produto, receber, pagar |
| `worker-java/.../facilsistemas/step/FacilSistemasSmoke.java` | smoke próprio, 59 asserções (o CI descobre pelos fontes) |
| `worker-java/.../adaptador/FabricaMigracao.java` | branch `facilsistemas` (e **não** entra em `SEM_VALIDACAO_EM_BANCO_REAL`: foi validado) |
| `portal/src/lib/catalogoSistemas.ts` | `facilsistemas` entra em `SISTEMAS`, grupo firebird, sigla FS |
| `portal/src/lib/sistemasCatalogados.ts` | linha do `facilsistemas` removida — sistema implementado sobe a tarja para "Ok" sozinho |
| `docs/estado/facilsistemas.md` | este arquivo |

O `sistemasCatalogados.ts` diz no cabeçalho que é arquivo gerado; a remoção à mão é o que já
foi feito com `raiol`, `exata` e `teksistemas`, que também não estão lá. Na próxima regeração
por `scan_scripts.py` + `gerar_catalogo_ts.py`, conferir que ele não volta.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `worker-java/build.bat` | **OK** | 2026-10-23 |
| `worker-java/run-tests.bat` (JUnit) | **OK** — 573 testes, 0 falhas | 2026-10-23 |
| `tools/validar_colunas.ps1` | **OK** — 48 linhas (a contagem conhecida), nenhum arquivo `Fs*` na lista; os 39 problemas são do Microtech/Paiva, pré-existentes | 2026-10-23 |
| 21 smokes (+ o novo = 22) | **OK** — todos, incluindo `GuardaCatalogoSmoke` | 2026-10-23 |
| `FacilSistemasSmoke` | **OK** — 61 asserções (inclui `facilsistemas -> MigracaoFacilSistemas` pela fábrica) | 2026-10-23 |
| portal rodando, tela do assistente | **OK** — `FS · Facil Sistemas · .FDB / .FBK · Ok`, título "Migração automática disponível"; `prosystem` segue "Mapeado"; sem entrada duplicada | 2026-10-23 |
| aridade dos INSERT | **OK** — produto: 37 colunas = 35 `?` + `NOW()` + `ID_EMPRESA`, parâmetros 1..35 sem buraco | 2026-10-23 |
| `teste-planilha.mjs` / `teste-sistemas-registrados.mjs` / `teste-velo-grade.mjs` | **OK** | 2026-10-23 |
| `npx tsc --noEmit` + `npx next build` | **OK** — ambos exit 0 (portal não foi alterado) | 2026-10-23 |
| **steps rodados contra o `DB.FDB` real, regime SIMPLES** | **OK** — 14 steps, 5.973 produtos, **0 erros** | 2026-10-23 |
| **steps rodados contra o `DB.FDB` real, regime NORMAL** | **OK** — 0 erros, tabela A conferida | 2026-10-23 |

### A prova contra a base real

Rodada com o harness `ProvaFacil` (scratchpad): cópia do `DB.FDB` → engine **embedded**
(ODS 13.1 → FB 5.0) → H2 em modo MySQL com o `banco_novo.sql`, e o
`MigracaoFacilSistemas` executado inteiro. A cópia foi usada, o original ficou intacto.

> **Por que não o `MigracaoEngine` inteiro:** nesta máquina o worker de **produção está no
> ar** — `fbserver` na 3050 (FB 2.5) e o túnel do Cloudflare. O ramo Firebird do engine veria
> a 3050 ocupada, levaria erro de ODS (o banco é 13.1) e cairia em
> `GerenciadorFirebird.trocarParaVersao` → `liberarPorta` → **`taskkill /F /IM fbserver.exe`**,
> que mata o Firebird de produção **por nome de imagem**, não por porta. O
> `ConexaoFirebirdEmbedded` é o mesmo caminho embedded que o próprio engine usa como
> alternativa: sem servidor, sem porta, sem tocar em nada que esteja rodando.

**Destino × origem — tudo conferido, nada estimado:**

| medida | origem | destino | |
|---|---:|---:|---|
| produto | 5.973 | 5.973 | ✅ |
| cliente migrado | 186 − 2 de balcão | 184 | ✅ |
| fornecedor migrado | 203 | 203 | ✅ |
| receber em aberto | 1.053 / R$ 24.640,50 | 1.053 / **24640.50** | ✅ |
| pagar em aberto | 1.693 / R$ 1.477.387,55 | 1.693 / **1477387.55** | ✅ |
| produto com ST → CFOP 355 | 1.583 | 1.583 | ✅ |
| produto sem ST → CFOP 289 | 4.390 | 4.390 | ✅ |
| produto inativo | 1 | 1 | ✅ |
| origem da mercadoria | 0=5.644 5=179 2=130 1=9 3=4 4=4 7=2 8=1 | idêntico | ✅ |
| NCM distintos | 637 | 637 (+1 de fábrica) | ✅ |
| produto com NCM | 5.971 − 2 (`'00000000'`) = 5.969 | 5.969 | ✅ |
| CEST distintos | 344 | 344 (+1 de fábrica) | ✅ |
| produto com CEST | 4.897 − 6 (`'0000000'`) = 4.891 | 4.891 | ✅ |
| unidade em uso | 26, sendo 8 novas para o LC | 44 (36 de fábrica + 8) | ✅ |
| subcategoria | 6 | 7 (1 de fábrica + 6) | ✅ |
| categoria | 3 − GERAL genérica | 3 (1 de fábrica + 2) | ✅ |
| fabricante | 0 | 1 (só a de fábrica) | ✅ |
| cliente com telefone | 2 | 2 | ✅ |
| cliente com tel. comercial | 8 | 8 | ✅ |
| fornecedor com fone real | 96 | 96 (+107 com a máscara que o núcleo preenche) | ✅ |
| cliente na cidade padrão | 0 (todo CEP casa) | 0 | ✅ |
| balcão migrado | — | 0 | ✅ |

**Código de barras:** origem 5.928 preenchidos → 195 descartados pela regra de 8 a 14 dígitos
(numeração interna) → 13 descartados pelo `GtinValidator` do núcleo (dígito verificador) →
**5.720** no destino. Fecha.

**Os dois regimes, e eles não se atropelam** (contrato seção 5). O mesmo banco nos dois:

| regime | CST usados no destino | soma |
|---|---|---:|
| SIMPLES (tabela B) | 102=4.389 · 500=1.583 · 900=1 | 5.973 |
| NORMAL (tabela A) | 00=3.296 · 60=1.583 · 20=975 · 90=111 · 40=4 · 41=4 | 5.973 |

O NORMAL reproduz exatamente a soma do 2º/3º dígito do `CST_ID` medido na origem
(`0+00`=3.127 + `2+00`=90 + `5+00`=65 + `1+00`=9 + `4+00`=4 + `7+00`=1 = **3.296**), e a
substituição tributária dá **1.583 nos dois regimes** — que é o ponto do contrato.

## Pendências e bloqueios

### 1. RESOLVIDO — o contas a pagar entra como está (R$ 1,47 milhão)

**Decisão do Ruan em 23/10/2026: migrar os 1.693 títulos como estão.** Fica registrado o que
se sabia na hora de decidir, porque é o tipo de número que volta como reclamação:

Medido na origem, sem margem de dúvida:

- `APAGAR_PAGO` = 0,00 nas **1.693** linhas; `APAGAR_PAGAMENTO` é NULL em todas;
- não existe coluna de status, situação ou cancelamento na `APAGAR`;
- a tabela `PAGAMENTOS` tem **0 linhas**, e nenhuma tabela referencia `APAGAR_ID`;
- a `LANCAMENTOS` (188.035 linhas) tem `FORNECEDORES_ID` **nulo em todas** — é só o lado do
  caixa e do cliente;
- a `APAGAR` é cópia 1:1 da `COMPRAS`: data, fornecedor e valor batem nos 1.693 títulos.

Para comparar: o contas a **receber** registra baixa direitinho — 209.345 títulos recebidos,
com linha na `RECEBIMENTOS`. A loja usa o sistema para vender e receber, e **nunca dá baixa
em fornecedor dentro dele**.

O banco não consegue dizer se a dívida é real: o pagamento pode sair pelo banco, fora do
sistema. O contrato (seção 5) proíbe migrar título já baixado — e aqui não dá para saber qual
foi.

O step migra o que tem saldo e **avisa no log** o total que está trazendo (`FsPagarStep`
mede a baixa na hora e emite `WARNING` quando a origem não registra nenhuma). Se o cliente
reclamar da dívida depois, o caminho é **desmarcar PAGAR na tela do portal** e migrar de
novo: o adapter não monta o step quando ele não está selecionado.

### 2. Outros pontos levantados pela medição, sem impacto no código de hoje

- 6 compras (de 1.559) em que a soma dos títulos não bate com `NOTA_VALOR_TOTAL`.
- 1 compra com `NOTA_SITUACAO = 4` (significado não documentado no banco).
- `PRODUTO_STATUS` vale 1 (5.818) ou 3 (155), sem documentação. **Não foi usado**: o critério
  de ativo é o `PRODUTO_DESATIVADO`, que é explícito.
- `CLIENTE_CADASTRO` é nulo em 165 dos 186 clientes — `data_cadastro` nasce nulo.

### 3. DEFEITO DO NÚCLEO, fora deste sistema: `ajusteestoque` e `estoque` saem VAZIOS

Descoberto pela prova real, **não é do FACIL** — atinge todo sistema que roda o
`AjusteGeralStep`, que são 65 dos 68.

Na prova: `estoquesaldo` = 2.204 linhas, mas `ajusteestoque` = **0** e `estoque` = **0** —
com os três usando o **mesmo** `WHERE estoque > 0 AND tipo_produto = 'PRODUTO'`.

A causa, medida contra o H2:

```
SELECT DATE(NOW())                        -> 2026-10-23
SELECT TIME(NOW())                        -> ERRO: Function "TIME" not found
SELECT CONCAT(DATE(NOW()),' ',TIME(NOW()))-> ERRO: Function "TIME" not found
```

`TIME()` **não existe no H2**, nem em modo MySQL. O INSERT do `ajusteestoque` usa
`CONCAT(DATE(NOW()),' ',TIME(NOW()))` no `data_hora`, falha, e o `execIgnore` **engole o erro
em silêncio**. O `estoque` então lê de um `ajusteestoque` vazio e também fica em zero. O
`estoquesaldo` escapa porque usa `NOW()` puro.

É o modo de falha literal do contrato seção 1: *"SQL que só o MySQL entende passa no build e
quebra em produção"*.

**Não é hipótese de que o caminho in-memory salvaria:** `MigracaoContext.getMemoryStore()` é
um stub que sempre devolve `null` (*"AjusteGeralStep usa H2 via JDBC"*), então o ramo
in-memory é código morto e toda migração passa pelo SQL contra o H2.

A correção é trocar a expressão por `NOW()`. **Demonstrada** no H2 da prova: os dois INSERTs
passam a gravar **2.204** linhas cada, deixando os três iguais, como o gabarito mostra.
A mesma expressão está em **três lugares**:

| arquivo | linha |
|---|---|
| `step/AjusteGeralStep.java` | 1287 |
| `step/ajuste/AjusteEstoqueStep.java` | 138 |
| `excel/step/ExcelAjusteGeralStep.java` | 1255 |

**Não corrigi**: é núcleo compartilhado por 65 sistemas, e o push leva direto para o worker de
produção. Precisa de decisão e de validação própria (o `AjusteParidadeSmoke` guarda a paridade
entre o `AjusteGeralStep` e os steps separados — os dois têm que mudar juntos).

### 4. Observação, não defeito: `grupotributacao` com 1.428 grupos

O `GrupoTributacaoStep` do núcleo monta um grupo por combinação distinta de
NCM + CST + alíquotas. Aqui são 637 NCMs e 375 combinações de
`genero|cst|icms|pis|cofins|ipi`, o que dá 1.428 grupos — e **todo** produto ficou com grupo
(`id_grupotributacao` nulo = 0). O gabarito tem 16 porque naquela base o nome do grupo saiu
com `NCM 00000000`. É comportamento do step do núcleo, igual para todos os sistemas; fica
registrado porque o número assusta.

## PRÓXIMA AÇÃO EXATA

Commitar. O trabalho está pronto e o portão inteiro passou depois da promoção, mas **nada foi
commitado** — e o push leva direto para o worker de produção, então é decisão do Ruan quando.

Depois disso, o defeito do núcleo (pendência 3) é trabalho à parte, com validação própria.

## Último ponto seguro

Nada commitado. Alterações em `worker-java/src/br/com/lcsistemas/syspdv/facilsistemas/`
(16 arquivos novos), `adaptador/FabricaMigracao.java`, `portal/src/lib/catalogoSistemas.ts`,
`portal/src/lib/sistemasCatalogados.ts` e `docs/estado/facilsistemas.md`.
Base do trabalho: commit `1bf4f50`.
