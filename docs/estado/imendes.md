# iMendes (ALZEMIR + PARAISO, multi-empresa) — estado

- **Objetivo:** migrar DUAS lojas de um mesmo cliente para um único `lc_sistemas`, criando as
  **duas empresas** no padrão do LC e separando o **estoque por empresa**.
- **Origem:** sistema **iMendes** (identificado pela tabela `CONFIGURACOES_IMENDES`), Firebird
  **3.0 / ODS 12**. Dois arquivos `DADOS.FDB`: ALZEMIR VARIEDADES (121 MB, 629 tabelas) e
  PARAISO INFANTIL (39 MB, 582).
- **Escopo confirmado pelo operador:** produto, cliente, fornecedor, estoque e empresa.
  **Fornecedor saiu por falta de origem** (ver abaixo). O resto do sistema fica para depois.
- **Etapa atual:** implementado, portão verde, **prova real nos dois bancos com 0 erros**
- **Atualizado:** 2026-12-01

## Decisões do operador (30/11/2026)

| decisão | o que vale |
|---|---|
| entrada | **um `.rar` com uma pasta por loja**; o worker reconhece vários bancos no pacote |
| empresa 1 | **ALZEMIR VARIEDADES** (é o maior arquivo, e o maior vira a empresa 1) |
| cadastro de produto | **NÃO unificado** — cada loja com os seus |
| `produto.estoque` | cada produto leva **o saldo da sua loja** |
| estoque negativo | **vira 0** |
| item genérico de balcão (código 1) | **migra o cadastro, com saldo zero** |

## O que a medição mostrou

| medida | ALZEMIR | PARAISO |
|---|---:|---:|
| produtos (`ESTOQUE`) | 2.660 | 498 |
| …com nome preenchido | 2.659 | 498 |
| soma de `QTD` | 1.008.810,95 | 1.712,00 |
| …sem o item genérico (código 1) | 9.074,95 | 1.712,00 |
| produtos com saldo negativo | 220 (soma −698) | 0 |
| clientes (`CLIENTES`) | 2 | 2 |
| …reais (fora o CONSUMIDOR) | **1** | **1** |
| fornecedores | **0** | **0** |
| CNPJ | 58032239000123 | 47401959000100 |

**Fornecedor não tem origem.** `FORNECEDORES`, `EST_FORNECEDORES`, `FORNECEDOR_COMPRAS` e
`MOVIMENTACAO_ESTOQUE_COMPRAS`: 0 linhas nas duas bases. Não é mapeamento faltando — o dado
não existe.

**Cliente é varejo de balcão.** Nenhuma outra tabela com CLI/PESSOA/CONSUMIDOR/COMPRADOR no
nome passa de 10 linhas, e `VENDAS_NFCE.CLIENTE` é zero em 43.992 das 43.996 vendas da ALZEMIR.

**As lojas quase não se sobrepõem:** 3 códigos de barras e 1 nome em comum entre os dois
catálogos — o que sustenta a decisão de não unificar.

## Achados que custaram uma rodada de prova cada

1. **O prefixo do CSOSN de 4 dígitos é interno do iMendes.** `"2500"` é o CSOSN **500**
   (substituição), não um código desconhecido. Prova: 1.973 linhas com `2500` + 544 com `0500`
   = 2.517, contra 2.521 produtos com CST `060` e 2.521 com `TIPO_TRIBUTACAO = "Substituição
   Tributária"`. Tratá-lo como desconhecido jogaria 1.973 produtos na tributação normal, e o
   PDV cobraria ICMS de mercadoria já retida. Travado em teste.
2. **A tabela `cidades` do LC não tem `ibge` nem `id_estados`** — o IBGE mora em
   `codigocidade` e o estado se alcança por `iduf`. A consulta escrita à mão falhava em
   silêncio e a cidade caía no default. Corrigido usando `StepBase.carregarMapaCidade`.
3. **O `AjusteGeralStep` compartilhado apaga a `estoquesaldo` inteira** e a reescreve com
   `id_empresa = 1` fixo. Na primeira prova a loja 2 gravou seus 302 saldos e terminou com
   **zero linhas** — sem erro no log. Por isso o `ImendesEstoqueStep` roda **uma vez, depois**
   dos ajustes finais.
4. **`BARRAS` não é código de barras na PARAISO**: 484 valores de até 3 caracteres (número de
   etiqueta). Só 8 têm 13 dígitos. O corretor de GTIN do ajuste geral realoca, como de praxe.
5. **`ESTOQUE_BARRAS` é ignorada**: 1 linha na ALZEMIR, 0 na PARAISO, e essa única linha
   contradiz o `ESTOQUE.BARRAS` do mesmo produto.

## Prova real (01/12/2026) — Firebird 3.0 em servidor privado → H2 em modo MySQL

Os dois bancos num job só, regime SIMPLES, **0 erros em todos os steps**.

| medida | resultado | confere com |
|---|---:|---|
| empresa 1 | ALZEMIR VARIEDADES, CNPJ 58032239000123, MATRIZ | `EMITENTE` |
| empresa 2 | PARAISO INFANTIL, CNPJ 47401959000100, FILIAL | `EMITENTE` |
| cidade das duas | 35 (Sena Madureira, por IBGE 1200500) | origem |
| localestoque | 1 → empresa 1; 2 → empresa 2 | — |
| produtos | 2.659 + 498 = **3.157** | 2.660 − 1 sem nome |
| estoque negativo no destino | **0** | 220 zerados |
| soma do estoque, empresa 1 | **9.771,95** | soma dos positivos sem o genérico e sem o sem-nome |
| soma do estoque, empresa 2 | **1.712,00** | idem origem |
| `estoquesaldo` | 1.090 + 302 = 1.392, **2 locais distintos** | — |
| CFOP 355 (ST) | **2.518** | 2.517 (ALZ) + 1 (PAR) |
| `id_cst` nulo | **0** | — |
| clientes migrados | 2, um em cada empresa | 1 por loja |

## Portão

build ✅ · 976 testes, 0 falhas (16 novos) ✅ · `validar_colunas.ps1` na baseline de 39, com
`imendes` **zero vezes** ✅ · `tsc --noEmit` ✅ · `next build` ✅ · os três testes de contrato ✅

## Limitações registradas

- **Sem fornecedor** — não há origem (0 linhas nas duas bases).
- **Sem receber/pagar** — fora do escopo pedido. O `FLUXOCAIXA` tem 44.662 linhas na ALZEMIR e
  2.784 na PARAISO, com receber e pagar juntos; é o próximo candidato.
- **Grade não migra:** 40 produtos com `USA_GRADE=1` na ALZEMIR e 4 na PARAISO, com o saldo
  guardado em blob (`GRADE_QTD`), que não foi decodificado.
- **Saldo oficial é `ESTOQUE.QTD`.** Ele diverge do `QTD_FINAL` do último movimento de
  `ESTOQUE_MOVIMENTACAO` em 1.425 de 1.967 produtos (ALZEMIR). Foi adotado o do cadastro, que
  é a única coluna de saldo por produto — se o cliente apontar divergência, é aqui que se olha.
- **`docs/CATALOGO_STEPS.md` não foi atualizado** nesta entrega: o arquivo já estava modificado
  por outra sessão e misturar os dois no mesmo commit não seria honesto.
- A numeração das empresas segue o **tamanho do arquivo** (o maior é a empresa 1). O adapter
  loga o CNPJ de cada uma na ordem em que as numerou, para a conferência não exigir abrir o
  banco.
