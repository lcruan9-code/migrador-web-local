---
name: reference-lc-jasper-relatorios
description: "Como editar, compilar e conferir os relatórios .jrxml/.jasper do LC ERP (iReport 4.6.0)"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 7782abb8-6563-4884-81fa-65996ffc8bcb
  modified: 2026-09-29T18:36:08.514Z
---

Os relatórios do LC ERP ficam em `C:\LC sistemas - relatorio\rel\` (~330 arquivos; só ~35 têm o `.jrxml` junto — os demais só o `.jasper` compilado). O `.jasper` é o que o ERP carrega em runtime; editar o `.jrxml` sem recompilar não muda nada.

**Compilar:** o LC ERP roda em **Java 8** (`C:\LC sistemas - relatorio\java` = 1.8.0_311). Use o **JDK 7 que vem no iReport** (`C:\iReport-4.6.0\jdk1.7.0_01\bin`) para o bytecode Groovy embutido no `.jasper` ficar compatível. Classpath mínimo, todo dentro de `C:\LC sistemas - relatorio\lib`:
`jasperreports-4.6.0.jar`, `groovy-all-1.7.5.jar`, `commons-beanutils-1.8.2.jar`, `commons-collections-3.2.1.jar`, `commons-digester-2.1.jar`, `commons-lang-2.4.jar`, `iText-2.1.7.jar` e `lib/commons-logging-1.1.1.jar` (repare: o commons-logging está na subpasta `lib/lib`, não na raiz). Para preencher com dados, some `mysql-connector-java-5.1.36-bin.jar`.

Basta uma classe de 3 linhas chamando `JasperCompileManager.compileReportToFile(jrxml, jasper)`.

**Conferir sem abrir o ERP:** `JasperFillManager.fillReport(jasper, params, conn)` e depois
- `JRCsvExporter` → dá pra `grep`/`tail` os totais do rodapé e comparar com SQL puro;
- `JasperPrintManager.printPageToImage(jp, pagina, 2.0f)` → PNG pra checar o layout (`JRGraphics2DExporterParameter.GRAPHIC_CONTEXT` **não existe** na 4.6; use `printPageToImage`).

**Banco de teste local:** `C:\LC sistemas - relatorio\rede.txt` aponta pro MySQL 5.5 em 127.0.0.1 (base `lc_relatorio`). Cliente em `C:\Program Files\MySQL\MySQL Server 5.5\bin\mysql`. É base de amostra, não produção — ver [[feedback-mysql-timeout-producao]].

**Parâmetros típicos** dos relatórios: `empresa`, `empresas`, `sistema`, `url_logo`, `dt_inicial`, `dt_final`, `id_usuario`, `id_pagamento`, `id_cliente`, `tipo_comissao`. Os filtros `id_*` usam `like` e recebem `'%%'` para "todos".

**Recuperar a fonte de um `.jasper` sem `.jrxml`** (a maioria dos ~330 relatórios): `JRXmlWriter.writeReport((JasperReport) JRLoader.loadObjectFromFile(x), destino, "UTF-8")`. O objeto serializado guarda o design inteiro, então o `.jrxml` volta completo — query, campos, expressões e coordenadas.

**Armadilha do `staticText`:** ele **não tem** `isStretchWithOverflow`. Quando o texto não cabe na caixa, o JasperReports descarta o excedente **em silêncio**, sem erro nem warning. E `JRPrintText.getFullText()` devolve o texto **já truncado** — conferir o que foi impresso nunca acusa o corte. Para detectar, compare o impresso com o texto do **design** (`JRStaticText.getText()` lido do `.jasper`). Para evitar, use `<textField isStretchWithOverflow="true">` com a string literal na expressão.

**Bobina 80mm:** 203pt de largura, margens zero, `isIgnorePagination="true"` (= 71,6mm = os 576 dots úteis; ~48 colunas em Monospaced 7). Referência pronta: `REL_CAIXA_FLUXO_PDV_SINTETICO_BOBINA`. Todo elemento precisa de `positionType="Float"`, senão um campo que quebra em duas linhas escreve por cima da linha seguinte. O `DANFE_NFCE_BOBINA_80` é mais conservador (190pt).

Coordenadas no `JasperPrint` já vêm **somadas à margem esquerda** — num relatório com `leftMargin=20`, o elemento desenhado em x=25 aparece em x=45. E o limite útil de largura é `leftMargin + columnWidth`, não `columnWidth`.

**Conteúdo de `jr:list` / subrelatório fica dentro de `JRPrintFrame`.** `page.getElements()` devolve só o frame, e as coordenadas dos filhos são **relativas a ele**. Qualquer varredura do `JasperPrint` precisa descer recursivamente nos frames somando o deslocamento — senão o conteúdo das listas some da conferência (num caso real: 665 textos vistos em vez de 2002, acusando "0 linhas" com o bloco impresso na tela).

**`<summary>` preenchido tira o rodapé da última página.** Por padrão o JasperReports não imprime cabeçalho/rodapé nas páginas geradas pelo summary, então o `pageFooter`/`lastPageFooter` fica na penúltima e a última sai sem nada. Corrige-se com `isSummaryWithPageHeaderAndFooter="true"` na raiz. Ao mexer em `summary`, gere a última página do relatório **original** e compare — é a única forma de ver isso.

**`<groupHeader>` e `<summary>` aceitam UMA banda só**; `<detail>` aceita várias. Para repetir um relatório inteiro (ex.: 2 vias), mover as bandas para dentro do `<detail>` e fazer a consulta devolver N linhas evita refazer coordenada.

**Linha repetida N vezes = `sum()` sem `GROUP BY` no subrelatório.** MySQL 5.5 aceita e devolve 1 linha com o total de tudo e um `v.id` qualquer; chamado uma vez por linha do principal, imprime "a mesma venda" N vezes. Caso real: `REL_VENDAS_TIPO_PRECO` (set/2026), resolvido com a consulta agrupada direto no principal, sem subrelatório — o que também evita 1 varredura inteira do `vendadet` por venda (não tem índice em `id_venda`).

Ver também [[reference-lc-receber-venda]], [[reference-lc-os-impressao]] e [[project-lc-tributacao-exportacao]].

**Filtros pedidos pelo próprio `.jasper` (out/2026, protótipo em `REL_CADASTRO_FORNECEDOR_LISTAGEM`):** o ERP manda só `empresa/empresas/sistema/url_logo`, e o `isForPrompting` só vale no preview do iReport. O truque é um parâmetro `FILTROS` (Map, declarado **antes** dos filtros) cujo `defaultValueExpression` abre um diálogo Swing com todo parâmetro de prompt que **não veio** no mapa (`containsKey`) e grava as respostas em `$P{REPORT_PARAMETERS_MAP}`. Esse mapa é o mesmo que o filler lê logo em seguida, então os parâmetros seguintes pegam o valor digitado. Os parâmetros do relatório se acham por reflexão nos campos `parameter_*` do evaluator (`JRFillParameter`: descrição, classe, properties `lc.filtro.*`). **Groovy do JR 4.6 não aceita closure em expressão** ("Too many groovy classes were generated"): o motor vai como string `'''...'''` dentro de `new GroovyShell(new Binding([mapa:..., ev: this, conn: $P{REPORT_CONNECTION}])).evaluate(...)`, sem nenhum `$P{` dentro da string. `if (x) a() else b()` numa linha só também quebra no Groovy 1.7.5.
Segundo caso aplicado: `C_RECEBER_RECIBO_AGRUPADO` (filtro de período em `rec.data_hora`; totais do quadro trocados para a soma de `rec_valor`; extenso calculado no relatório quando o período corta pagamentos, senão usa o `$P{extenso}` do ERP). O padrão de um filtro pode vir do banco numa expressão só, sem closure: `new groovy.sql.Sql($P{REPORT_CONNECTION}).firstRow("select min(...) d ...").d`. Cuidado: `min(date(...))` volta como **String** pelo connector, e o motor converte `yyyy-MM-dd`.
**Cancelar a tela de filtros = relatório sem páginas, não erro** (pedido do Ruan: o ERP mostrava o script inteiro na tela "Erro ao gerar Recibo"). O `REPORT_MAX_COUNT` é lido em `setParameterValues` ANTES dos defaults, então não serve. O motor troca o valor do `parameter_REPORT_CONNECTION` (`JRFillParameter.setValue`) por um Proxy de `Connection`, que embrulha o `PreparedStatement` e devolve um `ResultSet` com `next()` = false: a consulta roda, os campos existem, e saem 0 linhas. No cancelamento, os parâmetros de prompt recebem o padrão convertido (data em texto → Date), senão dá ClassCastException.
