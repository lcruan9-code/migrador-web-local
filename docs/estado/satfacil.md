# SATFACIL — estado

- **Objetivo:** sistema novo no migrador: ler o Firebird do SAT FÁCIL e migrar para o LC.
- **Origem:** `DB_SAT_FACIL.FDB`, Firebird **ODS 11 → 2.5**, page size 8192, 42,9 MB.
  Cópia de trabalho em `C:\tmp\satfacil\SATFACIL.FDB` (o original fica intocado em
  `C:\Users\ruanl\Downloads\1797526111351-Dados\Dados\`).
- **Escopo confirmado pelo operador:** (a confirmar — pedido foi "mapear, criar os steps e
  testar", sem recorte; assumo o padrão produto / cliente / fornecedor / receber / pagar)
- **Etapa atual:** inventário PRONTO — aguardando decisão de escopo
- **Atualizado:** 2026-12-17

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| engine Firebird **2.5** | header da base: ODS 11 (`0x800b` no offset 18) | `python` sobre os 64 primeiros bytes, 17/12 |
| servidor privado na porta **3051** | a 3050 está ocupada pelo worker de produção e não pode ser derrubada | `netstat`: `127.0.0.1:3050 LISTENING 31956` |

## Números medidos na origem (17/12/2026)

465 tabelas, 0 views; **79 com linhas e 386 vazias**. É uma padaria/lanchonete pequena que
usa o sistema só como PDV: 3.785 cupons entre 14/07/2026 e 17/12/2026.

| entidade | origem | observação |
|---|---|---|
| produto | **114** (PRODUTOS, 172 colunas) | todos ATIVO='S' |
| cliente | **1** (CLIENTES) | é o `CONSUMIDOR` do balcão → **não se migra** (regra do contrato) |
| fornecedor | **0** (FORNECEDORES) | tabela existe, vazia |
| receber | **0** (CONTAS_RECEBER) | vazia; sem coluna de status nem de saldo |
| pagar | **0** (CONTAS_PAGAR) | vazia |
| categoria | **5** (SECAO) | PAES, DOCES E SOBREMESAS, FRIOS, BEBIDAS, COMBOS |
| unidade | **2** (UNIDADES) | KG=KILO, UN=UNIDADE; no produto: KG 31, UN 83 |
| marca / fabricante / família | **1 cada** | "DIVERSAS" / "DIVERSOS" / "DIVERSAS" |
| NCM | 114/114 preenchidos | 8 caracteres, todos existem na TABELA_IBPT |
| CEST | 110/114 preenchidos | 101 existem na TABELA_CEST |
| grade | **0** | GRADES e GRADES_ITENS existem e estão vazias |
| empresa | **1** (MULT_EMITENTES) | |

**Estoque:** `PRODUTOS.ESTOQUE_ATUAL` e `PRODUTOS_ESTOQUE.ESTOQUE_ATUAL` batem em 114/114.
Saldo **> 0 em 9 · = 0 em 19 · < 0 em 86** — o `AjusteGeralStep` zera os negativos, então o
destino fica com 9 produtos com saldo.

**Preço:** no cadastro, `VALOR_VENDA_1..5` (venda_1 > 0 em 114/114); custo > 0 em 112.
Não há tabela de preço separada. Atacado em `ATACADO_VALOR_1..5`.

**Tributação:** `PRODUTOS` **não tem CST ICMS nem CFOP**. Tem `ORIGEM='0'` (114/114),
`CST_PIS_COFINS='49'` (114/114) e `ALIQUOTA_ICMS=0,00` (114/114). Existe `PERFIL_FISCAL`
(4 perfis, ICMS_CST 102/400/500) mas **nenhuma coluna liga produto a perfil** →
a tributação sai do **REGIME do portal**, como manda o contrato.

**Código de barras:** preenchido em 114/114, mas **113 são o próprio CODIGO interno**
(1, 2, 5…) e nenhum tem 13 dígitos. A única exceção é o código 38 (PAO DE LEITE) com
152968, que também não é EAN.

**Encoding:** não há acento no dado de negócio (0 bytes > 127 em descrição, seção, nome de
cliente, fabricante e unidade). `Cp1252` confirmado correto pela TABELA_CEST, que tem
acento e sai certo.

## Arquivos criados/alterados

(nenhum ainda)

## Resultado real dos testes

Prova contra a base real do cliente (`C:\tmp\satfacil\SATFACIL.FDB`, cópia; o original em
Downloads não foi tocado), por
`java -cp "bin;lib/*" br.com.lcsistemas.syspdv.satfacil.SatfacilMigracaoRealSmoke <fdb> PA 0 0 SIMPLES 3053`.

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | BUILD CONCLUIDO COM SUCESSO | 17/12/2026 |
| `run-tests.bat` | 1192 testes, 0 falhas | 17/12/2026 |
| `validar_colunas.ps1` | OK — nenhum problema NOVO (240 tabelas, 1417 arquivos, 862 INSERTs) | 17/12/2026 |
| 5 smokes sem argumento | todos exit 0 (o novo PULA sem argumento) | 17/12/2026 |
| portal `tsc` / `next build` | No errors / Errors: 0 Warnings: 0 | 17/12/2026 |
| 7 scripts `.mjs` do portal | todos exit 0 | 17/12/2026 |
| **migração real** | **13 steps, engine concluiu** | 17/12/2026 |

### O que cada step entregou na base real

| step | inseridos | confere com |
|---|---|---|
| CategoriaStep | 5 | SECAO = 5 |
| UnidadeStep | 0 | KG e UN já estão entre as 36 de fábrica |
| FabricanteStep | 1 | FABRICANTES = 1 |
| NcmStep | 11 | NCMs distintos dos 114 produtos |
| CestStep | 14 | CESTs distintos (110 dos 114 produtos têm CEST) |
| FornecedorStep | 0 | FORNECEDORES vazia |
| **ProdutoStep** | **114** | PRODUTOS = 114, 0 erro |
| ClienteStep | 0 | o único registro é o CONSUMIDOR do balcão, que não se migra |
| ReceberStep / PagarStep | 0 | as duas tabelas estão vazias |
| GrupoTributacaoStep | 17 | — |

### Conferido dentro do `.sql` gerado

- **estoque:** 0 negativo, 105 zerados, **9 com saldo** — os 86 negativos da origem foram
  zerados pelo `AjusteGeralStep`, e `estoquesaldo` tem exatamente essas 9 linhas.
- **código de barras:** `codigo_barras` vazio em 114 de 114 e `referencia` preenchida em
  114 — a regra global de GTIN (17/12/2026) reprovou todos os códigos da origem (que eram o
  código interno) e realocou, que foi a decisão do Ruan.
- **tributação:** `id_cst = 15` (CSOSN 102, tabela B) e `id_cfop = 289` nos 114, vindo do
  REGIME SIMPLES do portal — a origem não tem CST de ICMS.
- **unidade:** 83 em UN (id 1) e 31 em KG (id 9), as duas de fábrica.
- **cliente e fornecedor:** só as 2 linhas de fábrica cada.
- **descrição `,`:** os 16 produtos placeholder migraram como estão, por decisão do Ruan.

## Pendências e bloqueios

- **Financeiro e pessoas nunca rodaram contra dado real.** `CLIENTES` tem 1 linha (balcão),
  `FORNECEDORES`, `CONTAS_RECEBER` e `CONTAS_PAGAR` estão vazias. Os steps estão escritos
  contra o schema real (66, 34, 35 e 17 colunas lidas do RDB$) e passam no caminho de 0
  linha, mas **a primeira base de SATFACIL com cadastro ou financeiro tem de ser conferida
  antes de entregar.**
- **O critério de "em aberto" do receber é uma suposição.** `CONTAS_RECEBER` não tem coluna
  de status, de baixa nem de saldo — os pagamentos moram em `CONTAS_RECEBER_PAGAMENTOS`
  (também vazia). O step migra tudo que estiver na tabela, com
  `valor_original = VALOR_PARCELA`. Quando vier base com dado, conferir se títulos já pagos
  continuam lá.
- **O pagar filtra por `DATA_PAGTO IS NULL` e saldo > 0**, não por `SITUACAO` (que está
  vazia nesta base e, noutros sistemas, já mentiu). Também não provado.
- Sem `.txt` do setor para este sistema: o mapeamento saiu da **medição da base**, conferido
  contra `banco_novo.sql`.

## PRÓXIMA AÇÃO EXATA

Nenhuma dentro desta tarefa: o sistema está no ar (worker + portal). Quando chegar a próxima
base de SATFACIL, rodar o smoke contra ela e conferir cliente, fornecedor, receber e pagar —
que é o que falta provar.
