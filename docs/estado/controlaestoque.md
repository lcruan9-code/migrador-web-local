# CONTROLA ESTOQUE (SQL Server) — estado

- **Objetivo:** sistema novo no portal. Mapear tudo que a origem permitir, testar e publicar.
- **Origem:** `BancoEstoque.bak` — backup SQL Server, 6,3 MB, DatabaseVersion 782 (compat 120),
  restaurado no `mssql/server:2022` sem erro. Cliente de referência: loja de móveis e
  eletrodomésticos de **Itarantim/BA**, CNPJ 30.994.323/0001-09, **Simples Nacional**.
  **Sem script do setor e sem relatório: o backup é a única fonte.**
- **Escopo confirmado pelo operador:** tudo que a origem tiver ("pode mapear todas as informações").
- **Etapa atual:** implementado, portão verde, prova real feita.
- **Atualizado:** 2026-12-04

## Como a origem é por dentro

46 tabelas, **zero FK, zero views, zero procedures, zero triggers** — as ligações são por
convenção, e **duas delas estão erradas** (ver decisões 1 e 2). Toda coluna de valor é
`varchar` em pt-BR (`"2.800,08"`), então nenhum número é lido com `getDouble`: tudo passa
por `numBR` (regra da memória "Nunca getInt/getDouble direto na origem").

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| **1. O a pagar liga ao fornecedor por CNPJ, nunca por `idFornecedor`** | o `tbEntrada.idFornecedor` existe na `tbFornecedor` nas 157 entradas — um JOIN por id roda liso — mas nomeia **outra empresa em 112 delas** | entrada 15: `idFornecedor=1`, nome na entrada "Maxi Vendas Brasil Televendas Ltda", cadastro 1 = "DEMOBILE". `cnpjDeclarado` preenchido em 157/157 e existente na `tbFornecedor.cpfCnpj` em 157/157. **Na prova real: 157 credores achados por CNPJ, 0 por nome, 0 no PADRÃO.** |
| **2. O devedor do crediário só usa o `idCliente` quando o nome do cadastro confirma** | mesmo defeito do lado do cliente | 44 aprazos: 39 com id e nome batendo, **1 com o id de outra pessoa** (aprazo 38, `idCliente=23`, nome "EDUARDO CARVALHO FREIRE", cadastro 23 = "EDJANE HONORATO ARRUDA" → 6 parcelas, R$ 910,02 iriam para quem não deve), 3 com `idCliente='0'`. Usar só o nome também erraria: CARLOS ROBERTO SOARES e EDJANE HONORATO ARRUDA se repetem no cadastro. |
| **3. Fornecedor deduplicado por CNPJ: 140 linhas → 26 empresas** | a origem recadastra o fornecedor a cada nota. GAZIN aparece **54×** com um único CNPJ; Maxi Vendas 13×; DJ-INDUSTRIA 12× | 140 linhas, **26 CNPJ distintos**, documento preenchido em 140/140. O nome não serve de chave: 2 CNPJ têm 2 grafias cada e a grafia "ITATIAIA ELETRO E MOVEIS S A" aparece sob 2 CNPJ. **Correção de defeito da origem — o operador pode recusar.** |
| **4. Tributação 100% pelo regime do portal** | a origem **não tem coluna de CST nem de CSOSN** em nenhuma das 46 tabelas | `tbProduto.icms` = '0,00' em 657/658 (é alíquota, não situação); `cest` vazio nos 658; `cfop` = '5102' em 656. SIMPLES → CSOSN 102 (tabela B), NORMAL → CST 00 (tabela A), CFOP 289. Sem ST na origem. |
| **5. NCM curto NÃO é completado com zero** | aqui o truncamento é **à direita**, ao contrário do PALLAS | `852910`/`8517702` em produtos "ANTENA", `871200` em "BICICLETA", `841510` em "ARCOND SPLIT" — capítulo e posição confirmados pelo nome. Completar daria `85291000`/`87120000`, que não são itens válidos: a SEFAZ rejeitaria a nota. Os 5 entram **sem NCM** (caem no NCM fixo 1) e o cliente corrige 5 cadastros. |
| **6. Devedor do crediário sem cadastro vira cliente novo** | CELIA DA CRUZ tem 4 parcelas (R$ 1.060,00) e **não existe em cadastro nenhum** | sem isso a parcela ficaria órfã e seria descartada — apagar dívida é o pior defeito de um a receber. |
| **7. Unidade da origem não se "conserta"** | UNID (18) e UNI (6) são siglas do cliente | lição do SUPERNET. Só a sigla **vazia** (2 produtos) vira UN. UN/PC/CJ já são fixas do LC; só UNID, UNI e KIT entram como cadastro novo. |
| **8. A pagar e a receber migram **tudo** em aberto | decisão do operador em 04/12/2026 (diálogo) | a `tbEntrada` é 'PENDENTE' nas 157 e não tem campo de baixa; as 345 parcelas são 'Não Quitado'. `dataPagamento` **não** marca pagamento (vem igual à data de cadastro em parcela que ninguém pagou). |

## Números medidos na origem

| entidade | origem | esperado no destino |
|---|---|---|
| fornecedor | 140 linhas / **26 CNPJ** | 26 (+2 fixos no `.sql`) |
| categoria | `tbCategoria` vazia; 1 produto com texto | 1 (+1 fixo) |
| fabricante (marca) | `tbMarca` vazia; 1 produto com "realce" | 1 (+1 fixo) |
| unidade | UN 447 · PC 136 · CJ 48 · UNID 18 · UNI 6 · KIT 1 · vazio 2 | 3 novas (+36 fixas) |
| NCM | 69 códigos de 8 dígitos; 5 inválidos; 2 vazios | 69 (+1 fixo) |
| produto | 658, sendo **1 sem nome** | 657 |
| cliente | 30 cadastros + 2 devedores só no crediário | 32 (+2 fixos) |
| a receber | **345 parcelas / R$ 169.646,33** | 345 / R$ 169.646,33 |
| a pagar | 158 entradas − 1 semente = **157 / R$ 670.736,92** | 157 / R$ 670.736,92 |
| estoque | 127 saldos negativos, 100 zerados | negativos zerados pelo `AjusteGeralStep` |

## Arquivos criados/alterados

**Criados** (`worker-java/src/br/com/lcsistemas/syspdv/controlaestoque/`):
`MigracaoControlaEstoque.java` + `step/` com `ControlaEstoqueUtil`, `…FornecedorStep`,
`…CategoriaStep`, `…FabricanteStep`, `…UnidadeStep`, `…NcmStep`, `…CstCfopStep`,
`…ProdutoStep`, `…ClienteStep`, `…ReceberStep`, `…PagarStep` (12 arquivos).

**Teste:** `worker-java/test/br/com/lcsistemas/syspdv/controlaestoque/step/ControlaEstoqueRegrasTest.java`
(16 testes: regime, NCM sem completar zero, barras com reserva no `ean`, unidade preservada,
tipo por documento, e o id do aprazo que só vale com o nome confirmado).

**Wire-up:** `adaptador/FabricaMigracao.java`, `config/RegistroSistemas.java`,
`portal/src/lib/catalogoSistemas.ts` (entrada + `SISTEMAS_SQLSERVER`), `docs/CATALOGO_STEPS.md`.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 04/12/2026 |
| `run-tests.bat` | **1063 testes, 0 falhas** | 04/12/2026 |
| `validar_colunas.ps1` | **OK — nenhum problema** (238 tabelas, 822 INSERTs) | 04/12/2026 |
| `npx tsc --noEmit` | OK | 04/12/2026 |
| `npx next build` | OK | 04/12/2026 |
| `teste-sistemas-registrados.mjs` | OK (120 sistemas, 58 com origem que exige registro) | 04/12/2026 |
| `teste-planilha.mjs` / `teste-velo-grade.mjs` | OK | 04/12/2026 |
| **prova real** — `POST /api/processar` no worker de teste (porta 8099) contra `BancoEstoque.bak`, UF BA / ITARANTIM / SIMPLES | ver abaixo | 04/12/2026 |

### Prova real — 13 steps, 0 erros

| step | inseridos | esperado | bate? |
|---|---|---|---|
| FornecedorStep | 26 (114 duplicatas colapsadas) | 26 | sim |
| CategoriaStep | 1 | 1 | sim |
| FabricanteStep | 1 | 1 | sim |
| UnidadeStep | 3 | 3 | sim |
| NcmStep | 69 (5 descartados por formato) | 69 | sim |
| ProdutoStep | 657 | 657 | sim |
| ClienteStep | 32 (2 criados do crediário) | 32 | sim |
| ReceberStep | 345 — **R$ 169.646,33** | 345 / R$ 169.646,33 | sim |
| PagarStep | 157 — **R$ 670.736,92** (157 credores por CNPJ, 0 no PADRÃO) | 157 / R$ 670.736,92 | sim |
| GrupoTributacaoStep | 70 | — | — |

A **primeira** prova real (job `4b515e29`) revelou a decisão 2: o `ReceberStep` resolvia o
devedor pelo `idCliente` primeiro e mandava 6 parcelas de EDUARDO para EDJANE. Corrigido e
**reprovado** no job `f0209a45`.

## Pendências e bloqueios

- `tbEntradaProduto` (689 linhas, os itens das notas de entrada) **não é migrada**: o LC
  recomeça o movimento, como em todos os sistemas.
- 11 códigos de barras se repetem em mais de um produto. A coluna do LC não é única, então
  entram como estão — é trabalho de cadastro, não de migração.
- Container `controlaestoque-teste` (porta 11433) só existiu para a medição; remover.

## PRÓXIMA AÇÃO EXATA

Nenhuma — publicado em 04/12/2026. O sistema aparece no portal de produção
(`https://migrador-web-delta.vercel.app`) e o worker de produção
(`C:\migrador-worker`) já tem o pacote espelhado e compilado pelo runner.

Quando o primeiro cliente real rodar, conferir no `.sql` gerado: 26 fornecedores,
345 títulos a receber (R$ 169.646,33) e 157 a pagar (R$ 670.736,92) **com nenhum**
`id_fornecedor = 1` — fornecedor PADRÃO neste sistema significa CNPJ que não casou.

## Último ponto seguro

`cf99ad3` — "feat: novo sistema CONTROLA ESTOQUE (SQL Server .bak)", 19 arquivos,
push em `backup/main` em 04/12/2026. Portal republicado pelo
`deploy\Publicar-Producao.ps1` no mesmo dia (deployment `dpl_EwihBtvdHpTDAaC8sd2Hk1KizNYj`).
