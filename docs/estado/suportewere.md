# SUPORTEWERE (SQL Server, ERP `sg01*`) — estado

- **Objetivo:** mapear e implementar um sistema de origem novo. **Não há script do setor** —
  o mapeamento sai da medição, do zero.
- **Origem:** `DADOS - SUPORTEWERE - SQL SERVER.rar`, 3,7 GB · **52 backups `.bak`** em
  `BK_DIA20261024190000\`, prefixo de host `WIN-TLD5IT3A43K_`. Backup escrito por **SQL
  Server 2017**, compatibilidade 100.
- **Escopo confirmado pelo operador (01/11/2026):** produto, cliente, fornecedor, estoque,
  **receber e pagar** — tudo do `sg01*`.
- **Etapa atual:** implementado, portão verde e **provado contra a base real** — falta
  commitar e publicar
- **Atualizado:** 01/11/2026

## São DOIS ERPs no pacote — e só um entra

| | `sg01*` (49 bancos) | `dbERP_Apogeu` |
|---|---|---|
| estado | **vivo**, backup de 24/10/2026 | **parado desde 20/02/2026** |
| versão | `3.999.709_20261006.1130` (`sg01systems.sysvariable`) | compat. 120 |
| schema | Delphi, `cadpro00.pro00_*`, partido por módulo | CamelCase, `Produtos`, `_PRO` |
| tabelas em comum | — | **zero** (1891 nomes × 304) |
| produto | 33.581 | 32.311 |
| receber em aberto | 27.771 · R$ 1.871.713,98 | 16.779 · R$ 1.506.916,86 (2022→fev/26) |

O cliente **trocou de Apogeu para o sg01 em fevereiro de 2026** e a dívida velha ficou lá.
**Decisão do operador: só o `sg01`.** O Apogeu fica de fora inteiro — o sg01 já herdou o
catálogo (33.581 contra 32.311), e lá a baixa quase não é registrada (só 4 títulos de
16.783 têm pagamento), então "em aberto" não é confiável e migraria dívida já paga.

⚠️ **O nome comercial do ERP não está no backup.** Busca por `WERE`/`SISTEMA` no
`sg01systems` não achou nome de produto. Pistas: as tabelas de usuário são `swrusr01..22`
(prefixo `swr`) e a pasta que o operador mandou diz "SUPORTEWERE". **Confirmar com a
revenda antes de registrar no catálogo do portal.**

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| só o `sg01`, Apogeu fora | o Apogeu está parado desde fev/26 e o sg01 herdou o catálogo; migrar os dois duplicaria produto | contagens + última nota do Apogeu em 20/02/2026 |
| escopo inclui receber e pagar | a regra de "em aberto" é limpa neste ERP | `dup00_status=0` coincide **100%** com `dup00_datpag IS NULL` (27.771 nos dois sentidos, 0 divergências) |
| **local de estoque escolhido pelo operador na hora** | o saldo está partido em dois locais com sinais opostos | `estpro01`: codvar 1 "ESTOQUE LOJA" soma −186.071,139 · codvar 2 "ESTOQUE DEPOSITO" soma +132.392,829 |
| fabricante do LC ← `cadmar00` (marca), **não** `pro00_codfab` | `pro00_codfab` aponta para `cadfor00` (é o FORNECEDOR) e `cadfab00` está **vazia** | 33.577 valores de `codfab` existem todos em `cadfor00.for00_codigo`; `cadfab00` = 0 linhas |
| fornecedor do produto ← `pro00_codfab` | mesma evidência acima, lida ao contrário | idem |
| extrair só os bancos necessários | 52 bancos não cabem: o C: caiu de 77 para 63 GB só com 6 | medição 01/11 |
| **o balcão fica de fora, e o título dele junto** | o "a receber" dele não é fiado: é acerto de caixa | cliente 99999 "VENDA DIRETA AO CONSUMIDOR" tem **25.783 títulos / R$ 1.619.397,12 (86,5% do total)**, histórico "PDV: 15 TURNO: 1 NFC-e: 6670" e documento terminando em `PIX1` (51.904) ou `CT1` (29.007) |
| **cada código de barras vira um produto** | decisão do operador (01/11), padrão do NEOPDV | 1.933 produtos têm EAN-13 real além do principal (3.968 linhas); 1.884 têm dois ou mais |
| as barras extras **não** são embalagem | não existe fator de conversão em lugar nenhum | `emb00_mulemb` = 1,00000 em **102.996 de 102.996**; `emb02_mulemb` = 1 em 400.030; `pro00_qtdundemb` e `pro00_mulembpro` zerados em 100% |
| preço vem do `sg01estoque`, não do cadastro | todas as colunas de preço de `cadpro00` estão mortas | `pro00_perdescom`, `perpis_lpre`, `percof_lpre`, `pervenund`, `permarsub`, `juros`: zero ou NULL em 33.581 |
| cidade por **nome + UF**, não pelo IBGE da origem | o IBGE de `cadcid00` não é confiável | 1.982 códigos de IBGE servem 6.243 linhas com nomes diferentes; o IBGE 3550308 (São Paulo capital) aparece em **98 cidades distintas de SP** |
| **tributação ← `cadgrptrb02`; `impProSE` é sobra e NÃO se usa** | o `impProSE` está parado e o ERP continuou mudando tributação depois dele | criada em 04/09/2026; **0 dos 603 produtos cadastrados depois dessa data** estão nela (0 de 1.029 de ago a out); **nenhum objeto do banco a lê** (nenhuma view, trigger, procedure ou dependência); concorda com o grupo atual em só 81,8%; e **8.446 produtos mudaram de grupo desde 04/09**. Já a `cadgrptrb02` é lida por 8 procedures de cálculo (`fc_calcproimp00_00`, `fc_proc_findaliquotas_001`, `fc_estpedmov00_sub_000`…) |
| `pro00_tipo = 't'` é o campo **ativo** | o próprio código do ERP faz `active = CASE WHEN pro00_tipo='t'` | 33.577 't' · 2 'f' · 2 NULL |
| `preco_venda2` ← `pro01_pcoata` (atacado) | provado pela fórmula e pelo código | `pcoata = ROUND(pcoven − pcoven × perbasredata/100, 2)` vale em **33.280 de 33.534** (99,2%), com `perbasredata` = 5,00 em 30.675; procedures chamam o campo de "preço atual de venda atacado" e "preço do atacarejo" |
| custo é `pro00_pcocus` mesmo | o enum de `typpco` saiu do código | `fc_rel_uestfilpro00_custo_enc_000`: 0 inicial, 1 médio, **3 custo final**… `typpco 3` = `pcocus` em 6.720 de 7.532 e = `pcoven` em 47. `fil00_typpcocns` é o *tipo de custo* da filial, não um preço |

## Mapeamento decidido (o que vira o quê)

Fonte: `sg01cadastro`, salvo onde indicado.

| campo do LC | origem | observação |
|---|---|---|
| `produto.codigo` | `cadpro00.pro00_codigo` | int, 2..34834, **sem duplicado** |
| `produto.nome` | `pro00_descri` varchar(40) | 2 vazias; 92 com espaço duplo |
| `produto.codigo_barras` | `pro00_codbar` varchar(20) | ver "dado sujo" |
| `id_unidade` | `pro00_codund` → `cadund00.und00_sigla` | 13 unidades, sem órfão |
| `id_categoria` | `pro00_codgrp` → `cadgru00` | 19 grupos, sem órfão |
| `id_subcategoria` | `pro00_codsgr` → `cadsgr00` | 227, sem órfão |
| `id_fabricante` | `pro00_codmar` → `cadmar00` | 2.270 marcas; **67 órfãos** |
| `id_fornecedor` | `pro00_codfab` → `cadfor00` | sim, `codfab` é fornecedor |
| `id_ncm` | `pro00_codncm` → `cadncm00` | 8 dígitos, sem pontuação; 10 órfãos |
| `id_cest` | `pro00_codces` → `cadces01` | 7 dígitos; **7.862 linhas órfãs** |
| `id_cst` / alíquota | `pro00_codtrb` → `cadgrptrb02` com `estori=10` + `estdes=10` + `codcat=1` | a tributação **não está no produto** (`pro00_codcst`, `pro00_codfis`, `pro00_icms_01` NULL nas 33.581). `trb02_csticm` (0/20/40/41), `trb02_cstsub` (0/10/41/60), `trb02_aliicm`. `pro00_codcat` = 1 em 33.581, e `estdes` = 10 (MA) em 100% das 4.968 linhas |
| `id_cfop` | derivado do CST, como nos outros sistemas | a origem **não tem CFOP por produto** — o único candidato era o `impProSE`, descartado |
| `ativo` | `pro00_tipo = 't'` | 2 inativos só |
| `pode_fracionado` | `pro00_indfrac = 't'` | 105 produtos. `pro00_balanca` é NULL em 100%, não serve |
| `preco_custo` | `sg01estoque.estpcopro00.pro00_pcocus` | 1 linha por produto (33.534), `clscod`=1 em 100%; 10.723 zerados; máx 380.000 (é um caminhão, dado real) |
| `preco_venda` | `sg01estoque.estpcopro01.pro01_pcoven` | 383 zerados; `pcoven > pcocus` em 22.526 de 22.682 pares |
| `preco_venda2` | `pro01_pcoata` (atacado) | = venda − 5% em 99,2% das linhas |
| `estoque` | `sg01estoque.estpro01` pelo local escolhido | `estpro00` é a soma (−53.678) |
| `cliente` | `cadcli00` (168) | `cli00_pessoa`: F 123 / J 45 |
| cidade do cliente | `cli00_cidade` + `cli00_uf` **por nome**, com fallback para o padrão do portal | o texto bate com `cadcid00.cid00_descri` em 159/159; 162 dos 168 são do MA |
| `fornecedor` | `cadfor00` (347) | tabelas separadas, **sem flag de tipo** |
| `receber` | `finrecdup00` com `dup00_status = 0`, **menos o cliente 99999** | valor ← `dup00_valdev` (saldo) · emissão `dup00_datemi` · venc. `dup00_datven` · documento `dup00_numfat` · histórico `dup00_observ` · cliente `dup00_codcli` (0 órfãos) |
| `pagar` | `finpagdup00` com status 0 | mesmas colunas; **parcela** sai do sufixo de `dup00_codigo` (`12627615/1`) · fornecedor `dup00_codfor` (0 órfãos) |

**A tributação é por GRUPO, não por produto** — é o ponto mais diferente deste ERP.
`cadgrptrb02` cruza grupo × UF de origem e traz `trb02_aliicm`, `trb02_csticm` e
`trb02_cstsub`. Os clientes medidos são do **MA**, então é a linha de MA que vale. Isso
difere do padrão de [reference_tributacao_regime]: aqui a origem **tem** CST de verdade,
e CST da origem sempre manda sobre o regime.

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| produto | 33.581 | 33.581 **+ as barras extras** (3.968 linhas de EAN real diferente do principal — o número exato se confirma na implementação) |
| unidade | 13 | 13 + a 36 fixa |
| categoria (grupo) | 19 usados: 18 | 19 |
| subcategoria | 227 usados: 160 | 227 |
| marca → fabricante | 2.270 | 2.270 |
| NCM distintos no produto | 1.037 | — |
| CEST distintos no produto | 429 | — |
| cliente | 168 (−2 de balcão) | 166 |
| fornecedor | 347 | 347 |
| receber em aberto (origem) | 27.771 · R$ 1.871.713,98 | — |
| receber **sem o balcão** | 1.988 · **R$ 252.316,86** | é este o número que tem que bater |
| └ só o cliente 99999 | 25.783 · R$ 1.619.397,12 | **não migra** |
| pagar em aberto | 1.052 · R$ 1.198.772,61 | mesmo |
| estoque | depende do local escolhido | — |

## Dado sujo medido (decisões pendentes de implementação)

| achado | tamanho | tratamento previsto |
|---|---|---|
| EAN-13 com dígito verificador inválido | **1.602** | não vira `codigo_barras`; original preservado em `observacoes` (padrão do importador de Excel) |
| barra que é o código interno com zeros (`0000000000003`) | 1.676 | mesma regra — o código interno já vai em `produto.codigo` |
| barras repetidas entre produtos | 6 códigos / 12 produtos | o segundo fica sem barra |
| CEST fora de `cadces01` | 7.862 linhas / 88 códigos | criar o CEST a partir dos valores distintos (padrão) |
| NCM fora de `cadncm00` | 10 produtos | `id_ncm = 1` pelo AjusteGeral |
| unidade `SA` e `78` fora de `cadund00` | 2 produtos | cai no default UN |
| estoque negativo | 1.593 produtos | zerado pelo AjusteGeral |
| cliente de balcão | códigos 99999 ("VENDA…") e 150 | não migrar ([feedback_consumidor_final]) |

## Arquivos criados/alterados

**Motor (3 arquivos, mudança genérica — nenhum importa o pacote do sistema):**
- `mssql/GerenciadorSqlServer.java` — novo `restaurarEm(db, bak, log)`: restaura **mais um**
  banco na instância de pé. O restore já existia; só o nome do arquivo dentro do container
  era fixo (`origem.bak`), e dois companheiros se sobrescreveriam.
- `config/RegistroSistemas.java` — registra `suportewere` e declara os **bancos
  companheiros** (`sistema → nome do banco → trecho do nome do arquivo`). Declarativo: um
  sistema novo com a mesma forma entra aqui sem tocar no motor.
- `engine/MigracaoEngine.java` — `restaurarCompanheirosSqlServer`: acha o arquivo irmão na
  mesma pasta do principal e restaura. **Falta de companheiro é erro, não aviso** — seguir
  sem o `sg01estoque` daria 33 mil produtos valendo zero.

**Pacote `syspdv/suportewere/` (12 arquivos):** `MigracaoSuportewere` + `SwUtil`,
`SwCidadeResolver`, `SwUnidadeStep`, `SwCategoriaStep`, `SwSubcategoriaStep`,
`SwFabricanteStep`, `SwNcmStep`, `SwCestStep`, `SwCstCfopStep`, `SwFornecedorStep`,
`SwClienteStep`, `SwProdutoStep`, `SwReceberStep`, `SwPagarStep`.

**Fiação:** `FabricaMigracao` (case `suportewere`); portal `catalogoSistemas.ts`
(entrada "Suporte Were (sg01)" + `SISTEMAS_SQLSERVER`).

**Teste:** `test/.../suportewere/step/SuportewereRegrasTest.java` (11 testes).

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | verde | 01/11 |
| `run-tests.bat` | **648 testes, 0 falhas** (+11 do sistema novo) | 01/11 |
| `validar_colunas.ps1` | **48 linhas**, a linha de base; 0 do suportewere | 01/11 |
| 4 scripts `.mjs` do portal | todos OK | 01/11 |
| `npx tsc --noEmit` | limpo | 01/11 |
| `npx next build` | verde | 01/11 |
| **prova contra a base real** | **PASSOU** — 15 steps, 0 erros, 504s | 01/11 |

### A prova real (01/11/2026, base de 24/10)

Rodada pelo **caminho do worker** (`MigracaoEngine`), não por harness de step: o restore dos
companheiros só existe dentro do ramo sqlserver do motor, e era o código mais novo do lote.

```
Este sistema usa 2 banco(s) além do principal.
Restaurando banco companheiro 'sg01estoque' (...)
Restaurando banco companheiro 'sg01financeiro' (...)
```

| entidade | esperado | saiu | |
|---|---|---|---|
| produto | 33.577 + extras | **37.495** = 33.577 + 3.918 | ✅ fecha com o contador do step |
| unidade | 13 da origem | 1 inserida, **12 reaproveitadas** por sigla | ✅ só `KT` era nova |
| categoria / subcategoria | 19 / 227 | 19 / 227 | ✅ |
| fabricante / fornecedor | 2.270 / 347 | 2.270 / 347 | ✅ |
| cliente | 168 − balcão | **167** | ✅ |
| **receber** | 1.988 · R$ 252.316,86 | **1.988 · R$ 252.316,86** | ✅ no centavo |
| **pagar** | 1.052 · R$ 1.198.772,61 | **1.052 · R$ 1.198.772,61** | ✅ no centavo |
| barras repetidas | 0 | **0** (35.571 barras, todas distintas) | ✅ |

**Conciliação do produto:** 33.581 cadastros − 2 inativos (`pro00_tipo='f'`, códigos 2705 e
6744) = 33.579; − 2 sem descrição = **33.577 principais**; + **3.918** barras extras =
37.495. Os 13 ignorados são os 2 sem descrição + 11 barras repetidas não-primeiras.

### Dois bugs que só a base real mostrou

1. **`lancamento` × `emissao` invertidos** — `lancamento` é DATE e `emissao` é DATETIME no
   destino; mandar o datetime para o DATE fez o H2 recusar a linha inteira
   ("Cannot parse DATE constant"). **1.988 + 1.052 títulos perdidos**, e o motor ainda
   declarou sucesso. O `RmReceberStep` já fazia certo — era erro só deste pacote.
2. **Deduplicação da barra antes da normalização** — o `AjusteGeralStep` roda depois e tira
   os zeros de enchimento (`0000000000505` → `505`), então a duplicata nascia DEPOIS do
   controle: 48 barras repetidas no arquivo entregue. A chave passou a ser
   `GtinValidator.normalizar(barra)`, nos dois pontos.

## Pendências e bloqueios

⚠️ **O motor declara SUCESSO com step em erro — e isso vale para os 68 sistemas.**
Na primeira prova real os dois steps de título gravaram **zero linhas** e registraram 3.040
erros, e mesmo assim o motor fechou com `Migração concluída com sucesso!` e `ok=true`. O
log por step dizia "Com erros (1988)", mas o veredito final foi sucesso. Sem conferir as
contagens, aquela base iria ao cliente com o financeiro vazio e o carimbo de aprovada.
**Não mexi no critério de sucesso do motor** porque muda o comportamento de todos os
sistemas — é decisão do Ruan. Sugestão: step com erro em título financeiro reprova.

Decisões que ficaram por minha conta e o operador deve saber:

- **Cliente 150 continua migrando.** Só o 99999 tem nome de balcão provado ("VENDA DIRETA
  AO CONSUMIDOR"); o 150 foi palpite de uma rodada de medição, sem nome que sustente.
- **DDD padrão 98** (capital do MA) quando o da origem não tem 2 dígitos. O DDD da origem
  manda quando é válido — 99, do interior, é a maioria destes clientes.

- **`pode_balanca` não tem fonte confiável.** `pro00_balanca` é NULL em 100%. Vou ligar
  pela unidade **KG** (232 produtos) somada ao `pro00_indfrac` (105). É inferência, não
  medição — se o cliente reclamar da balança, é aqui que se mexe.
- **`pro00_sittrib` (1–4) continua sem dicionário:** a tabela de domínio está em
  `sg01cadpdv.sittributaria`, que não foi restaurada. Não bloqueia, porque o campo é
  redundante com o grupo (coincide com `trb00_sittrb` em **33.576 de 33.579**) e quem
  manda é o grupo.
- **Telefone precisa de limpeza:** `cli00_ddd1` tem 2 e 3 dígitos; `cli00_fone1` varia de
  5 a 9 dígitos; `for00_fone` às vezes vem formatado (`(11)5508-…`) e o DDD chega a 4
  dígitos (`0000`). DDD padrão do MA.
- **Nome comercial do ERP: não existe no backup.** Procurado em `sysvariable`,
  `sysmenu00/02`, `sysimg00`, `sysrelsrc00` e `sysserial`. O que há é o nome do **cliente**
  ("SANTA MARIA", no logo e no e-mail de negócio), o prefixo `csystem_prefix_dbase` =
  `sg01` e o caminho `D:\sys.run\`. **Confirmar com a revenda.**
- `docker_data.vhdx` está em 22,1 GB e não encolhe sozinho; 5,36 GB de imagens
  recuperáveis. Ver [reference_limpeza_disco_c].

## PRÓXIMA AÇÃO EXATA

Commitar e publicar (push do worker + `Publicar-Producao.ps1` para o portal, porque a
entrada no catálogo é do portal). Depois, avisar a revenda sobre o balcão: o "a receber"
sai **R$ 252.316,86** contra os R$ 1.871.713,98 que o sistema antigo mostra, e a diferença
é o cliente 99999, de propósito.

## Último ponto seguro

Nada commitado; este documento é o único arquivo novo.
