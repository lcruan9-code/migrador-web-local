---
name: reference-lc-jasper-filtros-padrao
description: "Padrão aprovado de filtro por data (e listas) pedido pelo próprio .jasper do LC ERP — modelo pronto em rel\\_modelo_filtros; aplicar quando pedirem \"filtro por data\" num relatório"
metadata:
  node_type: memory
  type: reference
  originSessionId: 41d75f36-8cfd-4465-83bf-c5bb6e11c8b0
  modified: 2026-10-14T14:19:31.543Z
---

Aprovado pelo Ruan em 14/10/2026 ("deu certo tudo, pode deixar salvo"). Quando ele pedir busca/filtro por data num relatório do LC ERP, aplicar este padrão e só perguntar **tabela e coluna**.

**Modelo:** `C:\LC sistemas - relatorio\rel\_modelo_filtros\MODELO_FILTRO_PERIODO.jrxml` + `LEIA-ME.md` (passo a passo). Exemplos no ar: `C_RECEBER_RECIBO_AGRUPADO` (período com `coalesce(rec.data_rec, date(rec.data_hora))`) e `REL_CADASTRO_FORNECEDOR_LISTAGEM` (listas com busca).

**Receita:** copiar o parâmetro `FILTROS` inteiro (depois dos parâmetros do ERP, inclusive o `id_*` que a data padrão usar) + `dt_inicial`/`dt_final` (`java.util.Date`, prompt, `lc.filtro.ordem`) + `and date(T.COL) between $P{dt_inicial} and $P{dt_final}`. Data padrão vem do banco via `new groovy.sql.Sql($P{REPORT_CONNECTION}).firstRow("select min(...) d ...").d ?: new java.util.Date()`. Totais do período = variável `Sum` das linhas, nunca o valor pronto do ERP. Recompilar com o JDK 7 do iReport e fazer backup em `rel\_bak_filtros\`.

**Garantias que o motor já tem e que ele valoriza (não remover):** máscara `__/__/____` (pula a barra, máx. 8 dígitos), validação não leniente com aviso e reabertura da tela, setas ↑/↓ por dia/mês/ano, padrão em texto convertido, **cancelar = relatório sem páginas** (troca `parameter_REPORT_CONNECTION` por proxy que devolve 0 linhas; o ERP mostrava o script inteiro como erro), modo sem tela usa os padrões convertidos.

**Quando mexer no motor:** mudar igual nos 3 arquivos (modelo + os 2 relatórios) para não divergir. O teste com robô (`TesteRecibo`/`TesteFiltros` no scratchpad) às vezes age antes da tela abrir; resultado "só padrão" uma vez não é bug, repetir.

Detalhes técnicos do Jasper 4.6 em [[reference-lc-jasper-relatorios]].
