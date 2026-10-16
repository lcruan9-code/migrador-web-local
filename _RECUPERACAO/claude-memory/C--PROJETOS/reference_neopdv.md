---
name: reference-neopdv
description: Sistema NEOPDV (Firebird 2.5) — um produto do LC por código de barras, grade em GRADE.P1..P15, FLUXOCAIXA é o livro-caixa com os dois lados
metadata:
  type: reference
---

**NEOPDV** — Firebird 2.5 (ODS 11.2), pacote isolado em `syspdv/neopdv`, promovido a produção em 13/10/2026 (commit `09458ca`). Banco de referência: 833 produtos, 70 fornecedores, 4 clientes, 393 linhas de FLUXOCAIXA.

**Um produto do LC por código de barras.** O produto é um só e os códigos ficam na `PRODUTO_CODOPCIONAL` (1.360 códigos para 737 produtos; um deles com 22). O LC guarda um código por produto, então o produto se repete — 833 viram **1.456 linhas** (1.360 com barras + 96 sem nenhum). O **estoque fica só na primeira linha**, senão o inventário é multiplicado pelo número de códigos (mesma regra do [[reference-syspdv-dois-bancos]]).

**Grade.** `PRODUTO_CODOPCIONAL.CODGRADETAMANHO` é a posição 1..15 dentro da `GRADE` do produto, e o nome da posição está em `GRADE.P1..P15` (a `GRADE_TAMANHO` existe mas chegou vazia). A cor vem da `CORES` por `CODCOR`. Quando o código aponta posição ou cor, o nome ganha o sufixo: `TEMPEROS - OREGANO`, `TEMPEROS - AÇAFRÃO`. Neste banco só o produto 642 usa, com 10 posições; `TEMCOR` é 0 e `CODCOR` é 0 em todas as 1.360 linhas.

**A SECAO e a SUBSECAO são dados de exemplo de fábrica** ("DIVISAO DE PRODUTOS EXEMPLO FEMININO" / "... REGATA"), uma linha cada, e **todos** os produtos apontam para ela. O script manual manda `secao → categoria`; seguir isso deixa o cliente com uma categoria só. Quem agrupa de verdade é o **DEPARTAMENTO** (51 cadastrados, 49 em uso) — é dele que sai a categoria.

**`FLUXOCAIXA` é o livro-caixa e guarda os dois lados**: é a receber quando aponta `CODCLIENTE`, a pagar quando aponta `CODFORNECEDOR`.

**`DATAPAGTO` sozinha não diz se o título foi pago.** O NEOPDV lança no caixa uma linha por venda do PDV e **não carimba a baixa nela**: quem recebe `DATAPAGTO` é a linha de fechamento do dia ("PDV - VENDA DINHEIRO AGRUPADO", `SITUACAO = 0`, `CODMOVIMENTO = 0`). Nos dias em que essa linha existe ela bate **exatamente** com a soma das vendas sem baixa daquele dia — 23/03: 5 vendas = R$ 108,62 e o agrupado R$ 108,62; em 11 dos 16 dias. Ou seja, a mesma venda aparece duas vezes: o detalhe sem baixa e o fechamento com baixa. As duas são auto-apontadas (`CODFLUXOCAIXAPAI = CODIGO`), então **não há link entre elas** — a conferência é por dia e valor.

Por isso o `NeoReceberStep` corta o par **dinheiro + à vista** (`TIPOPAGTO` 1 / `FORMAPAGTO` 1, resolvidos **pela descrição**, não pelo número). O fiado de verdade tem forma própria — a `TIPOPAGTO` traz 1 DINHEIRO, 2 CHEQUE, 3/4 CARTÃO, 5 PIX e **6 FIADO**. Sem esse corte, um cliente que registre o comprador no balcão levaria venda à vista como dívida: neste banco seriam R$ 12.373,55 de fiado inexistente.

Neste banco os dois lados saem **zerados, e está certo**: as 393 linhas são venda à vista em dinheiro para o `AO CONSUMIDOR` (que o LC não migra — ver [[feedback-consumidor-final]]), nenhuma tem fornecedor, e `ESCRIMOV`/`ESCRIMOV_PARCELA`/`RECEBIMENTO`/`NOTAFISCAL` chegaram vazias. **O a pagar continua sem gabarito de dados**: conferir contra relatório do NEOPDV no primeiro cliente que tiver título.

**Sem CST na origem**: `SITTRIB` vazia nos 833 produtos e `CODALIQUOTA` = 0 em todos. Entra o padrão do regime do portal, como ACMIL e MODERNIZA — ver [[reference-tributacao-regime]].

Dois cadastros a pular no cliente: o `AO CONSUMIDOR` e o `NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO` (exigência do emissor em teste). Endereço por IBGE via `MUNICIPIO.CODMUNIBGE`.

Neste banco **todo o estoque é negativo** (404 linhas, −2.306), e o `AjusteGeralStep` compartilhado zera estoque negativo — por isso o LC fica com estoque 0. É comportamento antigo do migrador, não do pacote NEOPDV.
