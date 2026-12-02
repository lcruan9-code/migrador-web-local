# AGILIZE SISTEMAS — estado

- **Objetivo:** promover o `agilizesistemas` de catalogado para **migrável pelo portal**.
- **Origem:** Firebird 4.0 (ODS 13), `BANCO.FDB` (47,8 MB).
- **Escopo:** produto, cliente, fornecedor, estoque, receber, pagar.
- **Etapa atual:** **CONCLUÍDO** — pacote próprio no worker, portão verde, prova real nos
  dois regimes. Falta só o teste do operador com uma base de cliente que tenha balança.
- **Atualizado:** 2026-12-02

## A hipótese, confirmada

O setor deixou na pasta do script um arquivo chamado literalmente
**`2 - ESTRUTURA DO BANCO É O MESMO PRODO.txt`**. A medição confirmou:
**as 95 colunas que os 11 steps do PRODO leem existem no AGILIZE com o mesmo nome.**

| | PRODO | AGILIZE |
|---|---|---|
| produto | `FROM PRODUTO` (`GRUPO, UNIDADE, FK_MARCA`) | idem |
| categoria | `FROM GRUPO` | idem |
| fabricante | `FROM MARCA` | idem |
| cliente/fornecedor | `FROM PESSOA` (`CLI='S'` / `FORN='S'`) | idem |
| receber | `FROM CRECEBER` (`SITUACAO IN ('A','P')`) | idem |
| pagar | `FROM CPAGAR` (`DATA_PAGAMENTO IS NULL`) | idem |

## A decisão: pacote próprio, não um "case" apontando para o PRODO

Os steps nasceram cópia dos do PRODO, mas moram em `syspdv/agilize/`. A regra da casa é um
pacote por sistema: um ajuste no AGILIZE não pode mudar o PRODO de um cliente que já roda.

**A primeira divergência já apareceu** — três colunas que o script do setor usa e o PRODO
ignora, todas no `AgilizeProdutoStep`:

| coluna | o que o script faz | o PRODO |
|---|---|---|
| `PREFIXO_BALANCA` | vira o `codigo` quando preenchida; e o `20` inicial perde o 1º dígito se for balança | ignora |
| `PR_CUSTO2` | vai para `preco_custo`; `PR_CUSTO` vai para `preco_compra` | manda `PR_CUSTO` para `preco_custo` e deixa `preco_compra` nulo |
| `ULTFORN` | vira `produto.id_fornecedor` pelo `fornecedor.codigo` | ignora |

O `PR_CUSTO2` não é detalhe: nesta base ele difere do `PR_CUSTO` em **90 dos 362 produtos**.

## Prova real (02/12/2026)

Firebird 4.0.6 em porta própria sobre **cópia** do `BANCO.FDB`; destino H2 em modo MySQL
com o `banco_novo.sql`; adapter `MigracaoAgilize`; os dois regimes.

| destino | migrado |
|---|---:|
| produto | 362 |
| ajusteestoque / estoque / estoquesaldo | 326 cada |
| fabricante | 51 |
| categoria | 6 |
| cliente | 3 |
| grupotributacao | 2 |
| fornecedor / receber / pagar / subcategoria / unidade | 0 |

**Tributação pelo regime (contrato §5), conferida nas duas pontas:**

- SIMPLES → `cst.id = 15` (CSOSN **102**, tabela **B**) nos 362;
- NORMAL → `cst.id = 1` (CST **00**, tabela **A**) em 2 e `cst.id = 6` (CST **41**) em 360.

`id_cfop = 289` nos dois (nenhum produto é ST). Estoque todo em empresa 1 / local 1, **zero
negativo**. `preco_compra` e `preco_custo` preenchidos em 361.

**Os zeros são da base, não do migrador** — conferido na origem:

- `PESSOA` tem **4** linhas, todas `CLI='S'` e **nenhuma** `FORN='S'`; a 4ª é
  **CONSUMIDOR FINAL**, que a casa não migra → 3 clientes, 0 fornecedores;
- `CRECEBER` tem **3** linhas e as 3 com `SITUACAO='T'` (baixadas) → 0 a receber;
- `CPAGAR` está **vazia** → 0 a pagar;
- `PRODUTO_PESADO = 'N'` nos 362 e `PREFIXO_BALANCA` vazia → 0 produtos de balança;
- `SUBGRUPO` tem 6 linhas, mas `FK_GRUPO = 0` em 5 e `PRODUTO.FK_SUBGRUPO` é NULL nos 362 →
  um step de subcategoria renderia 0. **Por isso não existe** (o PRODO também não tem).

## Portão (02/12/2026)

`build.bat` limpo · `run-tests.bat` **1.001 testes, 0 falhas** (+8 do
`AgilizeCodigoProdutoTest`) · `validar_colunas.ps1` **39**, a baseline, e nenhum achado em
arquivo `Agilize*` · `npx tsc --noEmit` 0 · `npx next build` 0 · os 3 scripts do portal OK
(`teste-sistemas-registrados` passou a ver **116** sistemas na tela).

## O que ficou PENDENTE, e é decisão do operador

**1. A tabela `ncm` do destino sai com 2 linhas.** O `AgilizeNcmStep` faz
`DELETE FROM lc_sistemas.ncm WHERE id > 1` — e o `banco_novo.sql` traz **10.451** NCMs.
Como o `PRODUTO.NCM` do AGILIZE é `'00000000'` nos 362, o resultado é uma tabela de NCM com
2 linhas zeradas. Mesma coisa no `cest` (1.250 → 1).

Isso **não é defeito do AGILIZE**: é a convenção de **todos os 69 steps de NCM da árvore**, e
o `CONTRATO_MIGRACAO.md` §2 registra `ncm` e `cest` como tendo **1** linha fixa. Mas o
gabarito da migração AGILIZE que o setor entregou à mão mostra `ncm = 10.469`
(= 10.451 + 18) e `cest = 1.251` — ou seja, **o script do setor soma à tabela base e o
worker a substitui**. Os dois caminhos entregam coisas diferentes ao cliente.

Resolve a dúvida que estava aberta neste documento ("ncm com 10.469 para 10.244 produtos"):
o número do gabarito é base + origem, não origem sozinha.

**Não mexi**, porque mudar isso altera os 32 sistemas em produção de uma vez. Precisa de uma
decisão: o LC do cliente precisa da tabela nacional de NCM depois da importação, ou não?

**2. `GrupoTributacaoStep` manda 3 `DROP TEMPORARY TABLE` que o H2 recusa.** O `DefeitoSql`
(commit 4426765) os expõe no log. São só os `drop` de limpeza da temp `TRIBUTACAO`, então o
step entrega os grupos certos — mas a temp fica no banco. Conserto é trocar por
`DROP TABLE IF EXISTS`. **Vale para todos os sistemas**, não só o AGILIZE.

O teste de guarda (`SqlDoDestinoNoH2Test`) não pegou porque filtra por comandos que citam
`lc_sistemas`, e esses três não citam. É uma lacuna conhecida do extrator.

**3. A regra de balança nunca rodou contra dado real.** Nesta base há 0 produtos de balança.
A regra está coberta por 8 testes unitários (`AgilizeCodigoProdutoTest`) e espelha o script
do setor comando a comando, mas **teste não rodado contra base real não é teste aprovado**:
quando aparecer um cliente AGILIZE com balança, conferir os códigos no LC antes de entregar.
