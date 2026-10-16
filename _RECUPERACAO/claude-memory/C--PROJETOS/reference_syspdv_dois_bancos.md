---
name: reference_syspdv_dois_bancos
description: SYSPDV tem versão Firebird E SQL Server; mesmos steps, extensão do arquivo decide, variantes evoluem separadas
metadata:
  type: reference
---

O SYSPDV é vendido em **duas versões** — Firebird e SQL Server — e a fábrica não abandonou a
primeira. O mesmo cliente pode estar em qualquer uma.

**Tabelas e colunas são as mesmas.** Conferido em 2026-09-10 contra backup real: as **77 colunas**
que os steps do syspdv leem existem nas duas, **sem uma divergência**. Só o dialeto de duas
funções de texto muda, e isso está em `StepBase`:
- `tamTexto(ctx, expr)` → `CHAR_LENGTH()` (FB) / `LEN()` (MS)
- `trimSql(ctx, expr)` → `TRIM()` (FB) / `LTRIM(RTRIM())` (MS — `TRIM()` só existe no 2017+)

`TB_MUNICIPIO` **não** é do syspdv (é do clipp, via `StepBase.carregarMunicipioClipp`).

**Quem decide a origem é o ARQUIVO, não o nome do sistema:**
`RegistroSistemas.origem(sistema, arquivo)` + mapa `VARIANTES`. `.FDB/.FBK/.GDB` → firebird;
`.BAK/.TRN/.MDF` → sqlserver (schema `dbo`, banco restaurado `syspdv`). `.rar/.zip` não decide —
vale o arquivo de dentro, e a decisão roda depois de descompactar. Sistema com uma origem só
ignora a extensão de propósito.

**REGRA DO RUAN (2026-09-10): as variantes evoluem SEPARADAMENTE.** Mexer no mapeamento da versão
Firebird não deve alterar a SQL Server, nem o contrário — ele diz de qual variante é cada pedido.
Divergência entra **no ponto exato** ramificando por `origemSqlServer(ctx)`, nunca alterando SQL
compartilhado (que mudaria as duas). Não duplicar o pacote enquanto a divergência for pequena:
1.351 linhas duplicadas por 2 funções faria toda correção ser aplicada duas vezes, e a segunda
seria esquecida.

Ver [[feedback_isolamento_sistemas]] (a regra de isolar sistema vale para sistemas diferentes;
aqui é o mesmo sistema em dois bancos) e [[reference_mssql_imagem]].

**A variante SQL Server tem 12 tabelas (amostra de out/2026):** `CLIENTE`, `CONTAPAGAR`, `CONTARECEBER`, `ESTOQUE`, `FABRICANTE`, `FORNECEDOR`, `GRUPO`, `PRODUTO`, `PRODUTOAUX`, `SECAO`, `TRIBUTACAO`, `UNIDADE` — os mesmos nomes do Firebird, então os steps compartilhados rodam sem adaptação (os helpers `tamTexto`/`trimSql` já cobrem o dialeto). Medido: 85.426 produtos → 99.786 linhas, 2.590 clientes, 1.007 fornecedores, 332.647 contas a receber.

**Nome x nome abreviado:** `PRODES` varchar(80) é a descrição completa e vai para `produto.nome`; `PRODESRDZ` varchar(20) é a reduzida e vai para `produto.descricao` (caindo para a completa quando vem vazia). Já estava invertido e foi corrigido em 10/09/2026. Prova fácil de repetir no destino: **nenhuma** `descricao` passa de 20 caracteres e dezenas de milhares de `nome` passam.

**Código de barras de caixa (`PRODUTOAUX.PROFATORMULT`):** o fator é 1 (unidade) em 91.595 das 91.640 linhas. Só **35** têm fator entre 2 e 50 — caixas de verdade (cerveja ×6, talher ×12, arroz ×10, Serenata ×50) — e o campo também recebe lixo (código de barras gravado como fator: 7909171436010). Preço próprio da embalagem (`PROVLTAB1`) existe em **3** linhas. Hoje cada código vira uma linha com o preço da unidade: bipar a caixa cobra o preço de uma unidade.

**Estoque repetido nas linhas extras:** a decisão de uma linha por código de barras (10/09/2026) duplica o estoque — 3.785 produtos com estoque e 2+ códigos põem **619.578 unidades fantasma** no LC (1.796.269 reais → 2.415.848). Decisão pendente com o Ruan.

---

**Código de balança (13/10/2026, commits `fdb1630` e `d07d4f3`)** — a balança do cliente não lê o código como ele sai da migração. A regra final é **completar com zero à esquerda até seis dígitos**: `17` (BATATA DOCE KG) → `000017`; `12345` → `012345`.

> O operador descreveu a correção que fazia à mão em quatro casos (2 dígitos levam 3 zeros à esquerda **e 1 à direita**, 3 levam 2 e 1, 4 levam 1 e 1, 5 levam só o da direita) e a primeira versão seguiu isso ao pé da letra. **O cliente desistiu do zero à direita no mesmo dia.** Se ressurgir a conversa, o que vale é só o preenchimento à esquerda.

Vai no **`produto.codigo`** (decisão do Ruan em 13/10): 286 dos 771 itens de balança já têm EAN de verdade na `PRODUTOAUX` ocupando o `codigo_barras`. E o item de balança passou a ser **exceção à regra do `.txt`** que zera o `codigo` quando ele é igual ao código de barras — sem código, a balança não acha o produto.

Código com **mais de 5 dígitos fica intacto** (11 itens, 7 e 8 dígitos, como `9510332` = MAMAO KG): aplicar a regra daria 8 ou 9 dígitos, que a balança também não lê.

**`PROPESVAR` não é sim/não.** No banco do cliente traz cinco valores — S (771), N (84.640), P (11), D (3), U (1) — e ia **cru** para `pode_balanca` **e** `pode_fracionado`, duas colunas `varchar(1)` que o LC lê como 'S'/'N'. Os 15 de D/P/U são produtos de unidade comuns (prato raso, pente, shampoo), não são balança: só `'S'` vira `'S'`.

Para medir o `.bak` deste sistema, ver [[feedback-porta-mssql-local]] — a 1434 não é do container.
