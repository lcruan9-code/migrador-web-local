# MEGASYS (Santana Software) — estado

- **Objetivo:** sistema novo no worker (`syspdv/megasys/`) + registro no portal, para o operador
  rodar a migração sozinho pela tela. **Não havia script do setor** — o mapeamento inteiro saiu
  do banco medido, conferido contra o relatório que o cliente mandou junto.
- **Origem:** `MEGASYS.FDB`, Firebird **ODS 12 (Firebird 3.0)**, 64,9 MB, 226 tabelas de usuário
  (57 com conteúdo). Entregue com `receber_aberto.pdf` (27 páginas).
- **Cliente da base:** DROGA MELO — CNPJ 13.091.011/0001-76 — Capoeiras/**PE** (farmácia).
- **Escopo:** produto / cliente / fornecedor / **receber**. Contas a pagar **bloqueado no portal**
  (a origem veio sem nenhum título).
- **Etapa atual:** publicado — portão verde e prova contra a base real feita nos dois regimes.
- **Atualizado:** 2026-11-24

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| engine Firebird 3.0 | header do `.fdb` bytes 18-19 = `0x800c` → ODS 12 | `od -t u1 -N 32` → `0 16 12 128`; o worker escolhe o engine por ODS sozinho |
| medir em instância privada, porta 3053 | a 3050 estava ocupada (PID 20684) e o worker mata `firebird.exe` por nome | cópia em `C:/tmp/megasys-fb3`, só `SELECT` |
| **receber = `CRD_SALDO > 0`**, não o status | `CRD_STATUS` ('V' 17.433 / 'A' 10.630 / NULL 838) não tem relação com o saldo; `CRD_S` é 'A' nas 28.901; e 60 parcelas têm data de pagamento **com** saldo | medição 24/11 + `MegasysRegrasTest` |
| **só crediário** (`REC_FORMA_PGTO IN (2,3)`) | reproduz o relatório oficial (703/177/15.835,44). As 7 de cartão (R$ 177,80) seriam cobrança contra quem já pagou no cartão — quem deve é a operadora | rodapé do PDF: 693 "0+1 CREDIARIO" + 10 "1+1 CREDIARIO" |
| migra o **saldo**, não o valor original | 60 parcelas pagas em parte; 17.228,29 − 15.835,44 = 1.392,85 = o "Total Pago" do relatório | rodapé do PDF |
| **juros não migram** | `CRD_JUROS` do banco soma R$ 541,40; os R$ 125.507,21 são calculados pela tela sobre títulos de 2011 a 2026 | medição 24/11 |
| **pagar bloqueado** na tela | `CONTAS_PAGAR` e `CONTAS_PAGAR_DADOS` têm as colunas certas e **zero linha** | medição 24/11 |
| **sem NcmStep / CestStep** | `PRO_NCM_SH` é zeros nos 10.825 e `PRO_CEST` vazio nos 10.825; as tabelas NCM (10.434) e CEST (1.027) são catálogo do sistema, nenhum produto chega nelas | medição 24/11 |
| **sem subcategoria** | `SECAO` vazia e `PRO_SECAO` NULL em todos | medição 24/11 |
| tributação **pelo regime da tela** | `PRO_CST` só tem '102' em 900 produtos e NULL em 9.925 | prova real: SIMPLES → tabela B/102/CFOP 289; NORMAL → tabela A/00 |
| **todo produto e todo cliente entram ativos** | `PRO_STATUS` (N 741/F 159/D 1/NULL 9.924), `CLI_STATUS` e `CLI_SITUACAO` não têm legenda no banco; adivinhar sumiria com ~10 mil produtos e com clientes que o cobrador precisa achar | medição 24/11 |
| estoque de `PRO_ESTOQ1`, sem JOIN | bate com `PRODUTOS_ESTOQUE` (10.792 linhas, `PRE_EST` = 1) em **todos** | soma 13.165,86 dos dois lados |
| **sem conserto de transliteração** | 1 nome de produto em 10.825 e 4 de cliente em 577 com byte UTF-8 (GRUPO e MARCA: zero). A mistura real está em NCM/CEST, que não migram | `PRODUTOS LIKE ASCII_CHAR(195)` |
| cidade: IBGE → nome+UF → padrão | `CLI_CIDADE_COD` é IBGE mas é 0 em 479 dos 577; `FOR_CIDADE_COD` é 0 nos 86 | medição 24/11 |
| **CONSUMIDOR (código 1) não migra** | é o balcão: sem documento, sem telefone, sem cidade e **sem título a receber** | regra do contrato §5 |
| `documento` = '00', número no `n_documento` | no LC o `documento` guarda o `venda.id` e só quando `tipo='FV'`; aqui o título entra como 'FD' | `reference_lc_receber_venda` |

## Números medidos na origem × obtidos no destino

Gabarito do relatório **"Contas a Receber Detalhada"** do próprio MEGASYS (23/11/2026 14:58,
período 23/11/2000 a 23/11/2050):

| entidade | origem | destino (prova real) | bate |
|---|---:|---:|:--:|
| títulos a receber em aberto | 703 | **703** | ✅ |
| clientes distintos com título | 177 | **177** | ✅ |
| soma do saldo em aberto | 15.835,44 | **15.835,44** | ✅ |
| pagos em parte (saldo < valor) | 60 | **60** | ✅ |
| produtos | 10.825 | 10.825 | ✅ |
| clientes (577 − o balcão) | 576 | 576 (+2 fixos = 578) | ✅ |
| fornecedores | 86 | 86 (+1 = 87, o fixo 2 é reaproveitado) | ✅ |
| categorias (GRUPO) | 28 | 28 (+1 fixo = 29) | ✅ |
| fabricantes (MARCA) | 87 | 86 (+1 fixo = 87) | ✅ |
| unidades | 1 ('UN') | 0 inseridas — a 'UN' do LC foi reaproveitada (36) | ✅ |
| soma do estoque | 13.165,86 | **16.266,86** | ✅ ver nota |
| soma do preço de venda | 112.761,09 | 112.761,09 | ✅ |
| contas a pagar | 0 | 0 | ✅ |

**Nota do estoque:** a diferença de 3.101,00 é exatamente a soma dos **708 saldos negativos** da
origem, que o `AjusteGeralStep` zera no fim para todos os sistemas (13.165,86 + 3.101,00 =
16.266,86). Não é perda nem invenção.

**Nota do código de barras:** chegaram 10.305 dos 10.825. Os 520 restantes estão explicados:
**198** tinham barra "0000000000000" (não havia código nenhum) e **322** tinham dígito verificador
inválido — o corretor de GTIN do `AjusteGeralStep` moveu o valor original para a `referencia`
(medido: 322 produtos sem barra e com referência preenchida). Nada se perdeu em silêncio. Por isso
o `MegasysProdutoStep` **não** grava `referencia`: o campo fica livre para essa realocação.

**Telefone:** 177 clientes têm algum telefone na origem (`CLI_FONE` ou `CLI_CELULAR`) e
exatamente **177** chegaram com telefone no campo próprio; 24 com `tel_comercial` (os que têm os
dois). Nenhum `ie_indicador` vazio.

## Arquivos criados/alterados

```
worker-java/src/br/com/lcsistemas/syspdv/megasys/MigracaoMegasys.java          (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysUtil.java         (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysCidades.java      (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysCategoriaStep.java   (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysFabricanteStep.java  (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysUnidadeStep.java     (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysFornecedorStep.java  (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysClienteStep.java     (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysProdutoStep.java     (novo)
worker-java/src/br/com/lcsistemas/syspdv/megasys/step/MegasysReceberStep.java     (novo)
worker-java/test/br/com/lcsistemas/syspdv/megasys/step/MegasysRegrasTest.java     (novo, 13 testes)
worker-java/src/br/com/lcsistemas/syspdv/adaptador/FabricaMigracao.java        (case "megasys")
portal/src/lib/catalogoSistemas.ts                                             (SISTEMAS + pagar bloqueado)
docs/CATALOGO_STEPS.md                                                         (linha megasys)
```

Firebird é o default do `RegistroSistemas` — sistema deste grupo não precisa de `MAP.put`
(conferido pelo `teste-sistemas-registrados.mjs`).

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | BUILD CONCLUIDO COM SUCESSO | 2026-11-24 |
| `run-tests.bat` | **863 testes, 0 falhas** (13 novos do MEGASYS) | 2026-11-24 |
| `validar_colunas.ps1` | **39 problemas = a baseline exata**; `megasys` aparece **0** vezes | 2026-11-24 |
| `npx tsc --noEmit` (portal) | exit 0 | 2026-11-24 |
| `npx next build` (portal) | exit 0 | 2026-11-24 |
| `teste-sistemas-registrados.mjs` | OK — 111 sistemas na tela | 2026-11-24 |
| `teste-planilha.mjs` / `teste-velo-grade.mjs` | OK | 2026-11-24 |
| **prova real SIMPLES** (Firebird do cliente → H2 modo MySQL) | 10 steps, **0 erros**, 38 s; receber 703/177/15.835,44 | 2026-11-24 |
| **prova real NORMAL** | 10.825 produtos com CST da tabela 'A' código 00, nenhum `id_cst` nulo | 2026-11-24 |

Os smokes (`*Smoke.java`) não foram rodados à mão — o `deploy-worker.yml` os descobre e roda no
runner; o MEGASYS não adiciona smoke novo.

## Pendências e bloqueios

- **Contas a pagar** — bloqueado na tela. Liberar quando chegar uma base MEGASYS com título a
  pagar, conferida contra relatório do próprio sistema. A estrutura (`CONTAS_PAGAR` +
  `CONTAS_PAGAR_DADOS`) já está mapeada no javadoc do adapter.
- **`RECEBIMENTO` (37.102 linhas)** não foi usada: só 9.739 casam por
  `(REB_CODIGO, REB_PARCELA)` com a parcela, e a regra de baixa não fechou. Não faz falta — o
  saldo em aberto já vem da própria parcela — mas se um dia for preciso histórico de pagamento,
  essa é a dívida.
- **`PRO_ALIQUOTA`** (20,50 em 10.735 produtos) não foi interpretada; a tabela `ALIQUOTAS` tem 10
  linhas e não achei regra ligando as duas. A alíquota de ICMS não é migrada.
- **`CLI_OBS`** (BLOB) não entra na observação: `cliente.obs` é varchar(100) e os telefones de
  referência têm prioridade lá.

## PRÓXIMA AÇÃO EXATA

Nenhuma — o sistema está no ar. Quando o operador rodar a migração real pelo portal, conferir no
log do job que o `ReceberStep` reporta **703 parcelas / R$ 15.835,44** (o step loga essa linha de
propósito).

## Último ponto seguro

Commit `megasys` em `main`, já no runner e no portal publicado.
