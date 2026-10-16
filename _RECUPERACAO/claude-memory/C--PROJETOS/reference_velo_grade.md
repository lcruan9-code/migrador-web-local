---
name: reference_velo_grade
description: VELO exporta produto em bloco de 3 linhas com a grade numa célula; vira 1 produto do LC por código
metadata:
  type: reference
---

O relatório de produtos do **VELO Sistemas** (origem `excel`) **não é uma tabela**: é um bloco de
três linhas que se repete, e a grade inteira de um produto vem numa célula só.

```
A="Código de Barras:"   E="103,PG706,PG707,7891235002678,PG709"
A="Código" C="Produto" G="Referência" I="Estoque" ...   <- cabeçalho, de novo
A=103      C="SAPATILHA ..."          I=5 ...           <- o produto
```

Lido como tabela comum, o cabeçalho repetido vira linha de dado e a linha de barras vira um
produto chamado "Código de Barras:".

**A regra** (em `portal/src/lib/planilha.ts`, `ehRelatorioEmBlocos` + `expandirRelatorioEmBlocos`,
chamadas no leitor do assistente antes do `acharCabecalho`):
- cada código da grade vira **um produto do LC**, repetindo o resto — mesma regra do NEOPDV e do
  HIPER;
- **o estoque fica só na primeira linha** da grade, senão o saldo da loja é multiplicado pelo
  tamanho dela (5 pares viram 35 numa peça com 7 numerações);
- o primeiro item da lista é o código do produto e sai fora — **só quando confere** com a coluna
  "Código". No produto 8 do arquivo de referência a lista começa com `7890000000086`, um GTIN de
  13 dígitos; descartar sempre jogaria essa barra fora;
- relatório comum passa intocado: a expansão só roda quando o arquivo tem cara de blocos.

**Números do arquivo de referência (out/2026):** 617 produtos em 1.851 linhas → **4.964 produtos
no LC**; 4.962 códigos de grade, sendo 3.394 GTIN e 1.568 código interno do sistema (`PG706` e
parentes — quem separa o que é barra legível é o `AjusteGeralStep`). Estoque total 1.795 antes e
depois.

Prova: `node portal/scripts/teste-velo-grade.mjs`, que roda contra a planilha real do cliente.
