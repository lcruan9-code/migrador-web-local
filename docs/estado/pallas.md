# PALLAS (sispallas) / cliente KEROBIS — estado

- **Objetivo:** novo sistema no portal. Cliente quer "todas as informações".
- **Origem:** `bkp-2026-12-02-20-00-44.sql` — mysqldump 10.16 de **MariaDB 10.2.26** (Win64),
  banco `sispallas`, 506,7 MB, 74 tabelas, `DEFAULT CHARSET=utf8`.
  Não há relatório nem script do setor: **o backup é a única fonte**.
- **Escopo confirmado pelo operador:** tudo que der (a confirmar entidade a entidade).
- **Etapa atual:** implementação CONCLUÍDA — portão rodando, prova contra base real pendente
- **Atualizado:** 2026-12-03

## O que o sistema é

PDV de restaurante/lanchonete (comanda, KDS, mesa, delivery, SAT-CFe, NFC-e).
Vendas em `pedido` ⋈ `itens` ⋈ `movimento` ⋈ `movimento_moeda`.

## Mapa inicial origem → destino (a validar com a base restaurada)

| destino | origem | observação |
|---|---|---|
| produto | `produto` (9.257) | `cod_prod` **bigint = código de barras**; `cod_aux` varchar(20) é o código auxiliar |
| estoque | `estoque` (9.257) | 1:1 por `cod_prod`, coluna `estoque_prod` |
| categoria | `grupo` (2) | só "Fabricacao Propria" e "Terceiros" |
| unidade | `unidade_embalagem` (7) | Un/Kg/g/L/ml/m/cm — produto liga por `cod_uni` |
| — | `embalagem` (8) | EMB/LT/GAR/CX/POTE/SACO/VD/GAL — embalagem, não unidade |
| ncm | `ncm` (11.772) | tabela de referência; o worker usa a própria |
| cliente | `cliente` (211) | **entidade única**: flags `cliente_cli` / `fornecedor` / `funcionario` |
| fornecedor | `cliente` com `fornecedor=1` | `produto.cod_forn` → FK para `cliente.cod_cli` |
| pagar | `conta` (3.683) ⋈ `conta_itens` (5.471) | `cod_forn`→cliente; aberto = `data_pagamento_ci IS NULL` |
| receber | **`titulo` está VAZIA** | fiado parece viver em `movimento` (tipo 2 Correntista / 10 Crediario) — A MEDIR |

## Tributação (no próprio produto)

`icms_origem`, `icms_cst` varchar(3), `icms_alq`, `icms_red_bc`, `icms_st_mva`, `cest`,
`ncm_codigo` int, `cfop_estadual`, `cfop_federal`, `pis_cst`/`pis_alq`,
`cofins_cst`/`cofins_alq`, `ipi_cst`/`ipi_alq`.
**A medir:** `icms_cst` traz CST (regime normal) ou CSOSN (simples)? Regra do contrato:
ramificar pelo REGIME do portal, nunca por heurística.

## `tipo_movimento` (15 linhas, extraídas do dump)

1 A Vista · 2 Correntista · 3 Rec. Correntista · 4 Consumo · 5 Perda · 6 Vale · 7 Sangria ·
8 Pagamento · 9 Devolucao · 10 Crediario · 11 Rec. Crediario(12) · 13 Dev. Correntista ·
14 Orcamento · 15 Extravio

## `moeda` (5): Dinheiro · Cartao Debito · Cartao Credito · Voucher · PIX

## Armadilhas já identificadas

- O dump traz **`DROP DATABASE IF EXISTS sispallas`** — nunca importar num servidor com dados.
- Tem **TRIGGERS, FUNCTIONS e PROCEDURES** (`cdpe`, `produto_BUPD`, `movimento_reserva_BINS`).
- Origem MariaDB 10.2, destino de restauração do worker é **mysql:5.7** — conferir o import.
- Tabelas em `utf8mb4` convivendo com `utf8` (`pedido_integrador`, `movimento_pix`…).
- `grupo.cod_prod` tem FK **para `produto`** (grupo que é adicional de um produto).

## Decisões confirmadas pelo operador (03/12/2026)

| pergunta | decisão |
|---|---|
| a receber: um título por venda ou por devedor? | **um título por cliente devedor** (saldo da conta corrente; a origem não marca qual venda foi paga) |
| os 14 cadastros que são **só** funcionário entram como cliente? | **não migrar os 14** (quem é funcionário *e* cliente entra) |
| os 3.660 produtos cujo "fornecedor" é a própria loja | **deixar sem fornecedor** (é o "sem fornecedor" do PALLAS) |

## Próximos passos

1. ~~Restaurar em container isolado e medir~~ — feito (`kerobis-teste`, porta 33306).
2. ~~Decidir com o operador~~ — feito, acima.
3. ~~Implementar o pacote `syspdv/pallas/`~~ — feito (ver abaixo).
4. **Portão** (CONTRATO §7) — em execução.
5. **Prova contra a base real** (CONTRATO §8) — pendente: rodar os steps pelo caminho de
   produção contra o `kerobis-teste` e bater com os números medidos.
6. Limpeza: `docker rm -f kerobis-teste` só depois da prova.

## O que foi implementado

Pacote isolado `worker-java/src/br/com/lcsistemas/syspdv/pallas/`:

| arquivo | papel |
|---|---|
| `MigracaoPallas.java` | adapter; ordem dos steps e dependências de FK |
| `step/PallasUtil.java` | helpers do pacote (`s`, `txt`, `clamp`, `prefixoNumerico`…) |
| `step/PallasEntidade.java` | regras da tabela única `cliente` (quem é a própria loja, PF×PJ) |
| `step/PallasFornecedorStep.java` | `cliente WHERE fornecedor=1`, menos a própria loja |
| `step/PallasCategoriaStep.java` | `grupo` com `cod_prod IS NULL` |
| `step/PallasUnidadeStep.java` | `unidade_embalagem`; mapa `cod_uni` → `unidade.id` |
| `step/PallasNcmStep.java` | recompõe o zero à esquerda perdido pelo `int` |
| `step/PallasCestStep.java` | CEST de 7 dígitos, pareado com o menor NCM |
| `step/PallasCstCfopStep.java` | carrega as tabelas 'A' e 'B' do destino |
| `step/PallasProdutoStep.java` | o núcleo; tributação ramifica pelo regime do portal |
| `step/PallasClienteStep.java` | `cliente_cli=1`, sem os 14 só-funcionário, sem balcão |
| `step/PallasReceberStep.java` | saldo de correntista (`movimento.valor1`) |
| `step/PallasPagarStep.java` | `conta` ⋈ `conta_itens` com `data_pagamento_ci IS NULL` |

Wire-up nos 3 pontos:
`adaptador/FabricaMigracao.java` · `config/RegistroSistemas.java`
(`MAP.put("pallas", new Origem("mysqldump", "", "sispallas"))`) ·
`portal/src/lib/catalogoSistemas.ts` (entrada + `SISTEMAS_MYSQLDUMP`).

Teste: `worker-java/test/br/com/lcsistemas/syspdv/pallas/step/PallasRegrasTest.java` —
tributação nos dois regimes (a ST que não pode sumir), CST de PIS, EAN sujo do `cod_aux`,
zero à esquerda do NCM, CEST e PF×PJ pelo documento.

### Números esperados na prova real

produto 9.257 · cliente 63 · fornecedor ~109 (134 − a própria loja − sem nome) ·
pagar 96 = R$ 75.096,13 · receber 19 = R$ 14.373,94 · categoria 1 · unidade em uso 5.

---

## Números medidos na base restaurada (container `kerobis-teste`, mysql:5.7, porta 33306)

O dump MariaDB 10.2 importou **sem um único erro** no mysql:5.7 — o caminho de produção
(`GerenciadorMysqlDump`) serve. Contagens batem com o dump linha a linha.

| entidade | número |
|---|---|
| produto | 9.257 (todos `stt_prod=1`, nenhum nome vazio) |
| estoque | 4.013 positivo · **3.850 negativo** · 1.394 zero |
| unidade em uso | 5 — Un 7.294 · g 1.412 · ml 319 · Kg 163 · L 69 |
| categoria | **1 só**: os 9.257 estão em "Fabricacao Propria"; "Terceiros" tem 0 |
| NCM no produto | 9.257 (100%) |
| CEST | 2.647 |
| fornecedor | 134 cadastrados, **110 usados** |
| cliente | 63 (`cliente_cli=1`) |
| funcionário | 15 (14 só funcionário, 1 também cliente) |
| pagar em aberto | **96 parcelas · R$ 75.096,13** (venc. 02/12/2026 → 19/12/2027) |
| receber | **19 clientes · R$ 14.373,94** (conta corrente — ver abaixo) |

### Código do produto (MEDIDO)

`cod_prod` bigint é o **código interno**; `cod_aux` varchar(20) é o **EAN**.
Em 5.148 dos 9.257 os dois são iguais (produto cadastrado pelo próprio EAN).
5.043 `cod_prod` têm 13 dígitos; 3.846 têm menos de 8. `cod_aux` preenchido em 8.664,
numérico em 8.656.
→ `codigo` ← `cod_prod`; `codigo_barras` ← `cod_aux`.

### Tributação (MEDIDO) — a origem só tem CSOSN

`icms_cst`: **102 em 8.229 · 500 em 1.028**. Nenhum CST de regime normal.
`cfop_estadual` confirma: 5102 nos 8.229 e 5405 nos 1.028. `icms_origem` 0 em 9.256.
`pis_cst`/`cofins_cst` = 49 em 9.256.
→ Mesmo caso do ATX XPERT: ramificar pelo REGIME do portal. SIMPLES respeita 102/500;
NORMAL converte 102→00 e 500→60, CFOP 355 na ST e 289 no resto.

### O a receber NÃO está em `titulo` (vazia) — é conta corrente

`tipo_movimento` 10 (Crediario) e 12 (Rec. Crediario) têm **zero** lançamentos.
O fiado é "Correntista": tipo 2 (3.214 lanç., R$ 199.427,81) e tipo 3 Rec. Correntista
(841, R$ 293.437,91), mais tipo 13 Dev. Correntista (11).

**`movimento.valor1` guarda o SALDO ACUMULADO depois do lançamento** (negativo = deve).
Provado na sequência do cliente 202: 512,98 (valor1 −512,98) → +85,30 (valor1 −598,28)
→ Rec. de 598,28 (valor1 0,00).

Último movimento de cada cliente: 53 clientes com conta, **19 devedores (R$ 14.373,94)**,
26 zerados, 8 credores. O cálculo alternativo (soma dos lançamentos − recebimentos) dá
22 clientes e R$ 14.343,29 — converge, mas o `valor1` é o número que o próprio PALLAS
grava e exibe, e a diferença vem de saldo anterior ao histórico.

⚠️ O cliente 95 chama-se **"ewxcluir"** e tem saldo CREDOR de R$ 105.003,52 — lixo da base;
fica de fora porque só migramos devedor.

### Fornecedor (MEDIDO)

`produto.cod_forn` aponta para `cliente` em 100% das 9.257 linhas. Mas o maior
"fornecedor" é **`cod_cli=1` = KEROBIS DOCES E CIA, a própria loja**, com 3.660 produtos
(39%) — é o "sem fornecedor" do sistema.

### Charset

Dados em **UTF-8 válido** (`Quissamã` = 51 75 69 73 73 61 6D **C3A3**). Zero linha com
dupla codificação. O que aparece torto no terminal é o console, não o dado.

---

## Prova contra a base real (CONTRATO §8) — 03/12/2026

Rodada pelo **caminho de produção**: `POST /api/processar` num worker de teste na 8099 →
`GerenciadorMysqlDump` sobe o `mysql:5.7` e importa os 506 MB → steps → H2.
Job `741bd50c-a397-4c9d-bed8-17c79fc92f87`, status `CONCLUIDO`.
Não foi chamando os steps direto de propósito: foi assim que a 1ª migração real do SUPERNET
morreu na sonda do container com o mapeamento 100% certo.

| step | inseridos | ignorados | erros |
|---|---|---|---|
| FornecedorStep | 133 | 1 | 0 |
| CategoriaStep | 2 | 0 | 0 |
| UnidadeStep | 3 | 0 | 0 |
| NcmStep | 278 | 0 | 0 |
| CestStep | 174 | 0 | 0 |
| CstCfopStep | 0 | 0 | 0 |
| ProdutoStep | **9.257** | 0 | 0 |
| ClienteStep | **63** | 0 | 0 |
| ReceberStep | **19** | 0 | 0 |
| PagarStep | 94 | 2 | 0 |

**Leitura dos números.** As contagens do `.sql` gerado ficam acima das do log pela diferença
exata das linhas fixas do destino (CONTRATO §2): cliente +2, fornecedor +2, categoria +1,
unidade +36. Somando, batem uma a uma.

- **fornecedor 133** (não ~109): 134 cadastrados com `fornecedor=1`, menos a própria loja,
  que o step pula. O "110 usados" medido antes é quantos aparecem em algum produto, não
  quantos têm cadastro — todos os cadastros vêm.
- **categoria 2**: as duas linhas de `grupo` entram, mesmo a "Terceiros" estando sem produto.
  Categoria vazia continua sendo cadastro do cliente.
- **unidade 3**: o step reaproveita as 36 fixas do LC e só cadastra o que falta. Das 7 da
  origem, 3 não existiam no destino.
- **receber 19 títulos = R$ 14.373,94** — bate ao centavo com o medido na origem.

### O defeito que a prova pegou: 2 parcelas a pagar sumindo

`PagarStep` saiu com 94 inseridos e 2 ignorados, e o total deu **R$ 74.137,89** contra os
**R$ 75.096,13** medidos na origem. Os R$ 958,24 que faltavam são a conta 4551 ("rangel",
classificação "Produto Final"), 2 parcelas de R$ 479,12 vencendo em 03 e 19/12/2027, cujo
`cod_forn` é **1 = KEROBIS DOCES E CIA, a própria loja** — o "sem fornecedor" do PALLAS, que
o `PallasFornecedorStep` não migra.

Consulta que provou (na base restaurada):

```sql
SELECT c.cod_forn, cl.nome_cli, COUNT(*), ROUND(SUM(ci.valor_ci),2)
FROM conta_itens ci JOIN conta c ON c.cod_conta=ci.cod_conta
LEFT JOIN cliente cl ON cl.cod_cli=c.cod_forn
WHERE ci.data_pagamento_ci IS NULL
  AND (cl.cod_cli IS NULL OR cl.fornecedor<>1 OR cl.emissor_nfe_cli=1);
-- 1 | KEROBIS DOCES E CIA | 2 | 958.24
```

**Correção:** título cujo credor é a própria loja vai para o **fornecedor PADRÃO (id 1)** do
LC, com o nome do credor na obs — não é mais descartado. Mesmo caminho que o
`CplusPagarStep` já usava. Dívida de verdade do cliente não some por falta de nome do credor.

### Pendências que a prova deixou registradas

- `GrupoTributacaoStep` emite `DROP TEMPORARY TABLE`, que o H2 recusa; o step termina como
  `OK` com `erros=0` mesmo com 2 comandos que não rodaram. **Defeito do migrador, afeta
  todos os sistemas** — não é do PALLAS.
- Os contadores próprios dos steps (`semCodigoBarras`, `semPreco`, `semNcm`,
  `semFornecedor`) saem por `LOG.info` e **não chegam ao log do portal**: o operador só vê
  inseridos/ignorados/erros. Vale para todos os sistemas.
