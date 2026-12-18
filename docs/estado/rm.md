# RM SISTEMAS — estado

## 18/12/2026 — o RM não classificava o produto (categoria, subcategoria, fabricante)

Achado ao investigar a locação: **o RM não tinha step de categoria, subcategoria nem
fabricante**, e o `RmProdutoStep` não gravava nenhum dos três campos. Todo produto migrado
chegava ao LC **na categoria PADRÃO**, sem subcategoria e sem fabricante — o mesmo defeito
que a loja Tiburcio relatou no HARDCLUB, esperando a próxima migração do RM.

No RM a classificação é **texto no próprio cadastro de produto** (`dbo.tab_estoque`), não
tabela com código: `GrupoEstoque`, `SubGrupoEstoque`, `MarcaEstoque`, `ClasseEstoque`.

| origem | destino | step novo |
|---|---|---|
| `GrupoEstoque` | `categoria` | `RmCategoriaStep` |
| `SubGrupoEstoque` | `subcategoria` (pai = o grupo da mesma linha) | `RmSubcategoriaStep` |
| `MarcaEstoque` | `fabricante` | `RmFabricanteStep` |
| `ClasseEstoque` | — | não migrado (o LC não tem o eixo) |

**Decisões tomadas:**

- **Marca vira fabricante.** A tela do RM tem os dois campos, mas em `tab_estoque` só a marca
  é texto — o fabricante existe apenas como FK (`ID_FABRICANTE` → `TAB_FABRICANTE`) no
  cadastro novo. O LC tem um campo só, e no PDV é a marca que o operador procura.
- **A grafia que fica é a que a loja mais usa.** `FERRAMENTAS` e ` ferramentas ` são a mesma
  categoria; gravar a primeira em ordem alfabética deixava o cadastro do cliente minúsculo.
  Com empate exato de contagem a caixa é arbitrária — o que importa é cair na mesma linha.
- **Subgrupo sem grupo fica na categoria 1** em vez de virar órfão: `id_categoria` é NOT NULL
  e perder a subcategoria seria pior.
- **Grupo/marca escritos "PADRAO" na origem apontam para a linha 1 de fábrica**, sem criar uma
  segunda PADRÃO.
- Produto sem classificação migra com os campos nulos, como o resto do worker faz.

`RmClassificacaoSmoke` roda os quatro steps de verdade contra o `banco_novo` real, com uma
origem `dbo` sintética de 7 produtos, e confere onde cada um foi parar.

### Ainda NÃO provado contra a base real

Vale o mesmo da locação: falta o `.ldf`. Quando chegar, medir quantas categorias,
subcategorias e fabricantes a RSV tem, e quantos produtos ficam sem classificação. Conferir
também se esta base usa o texto do `tab_estoque` ou as FKs do cadastro novo — se for o
segundo, a sonda cai na constante vazia e os três eixos saem zerados (o log avisa).

## 18/12/2026 — Locação (local do produto) passou a migrar

**Pergunta do cliente (base RSV / R M Sistemas):** "o local do produto está em locação,
esse sistema já migra essas informações?"

**Resposta medida: não migrava.** O destino tem o campo (`produto.local`, varchar 80), mas o
`RmProdutoStep` não o incluía no INSERT. Nenhuma locação chegava ao LC.

### Onde a locação mora na origem

Lendo o dicionário do `_DadosRSV.mdf` direto do arquivo (o banco não abre — ver abaixo), a
mesma informação aparece em **três formas**, e cada versão do RM usa uma:

| forma | o que é |
|---|---|
| `tab_estoque.ID_LOCACAO` → `TAB_LOCACAO(ID_LOCACAO, DESCRICAO)` | FK para cadastro próprio |
| `tab_estoque.LocacaoEstoque` | texto direto |
| `tab_estoque.LocalizacaoEstoque` | texto direto, nome mais antigo |

As telas do cliente batem com um cadastro: o campo Locação tem botão "..." e mostra
`0016` num produto e `SALÃO` noutro.

**Conserto:** `RmProdutoStep.exprLocal`/`joinLocal` sondam `INFORMATION_SCHEMA` e montam o
SELECT conforme o que a base tem — FK (com `LEFT JOIN`, para produto sem locação não sumir),
texto, nome antigo, ou constante vazia. A constante importa: pedir uma coluna que não existe
derruba o SELECT inteiro e leva junto o cadastro de produtos.

`RmLocacaoSmoke` cobre as cinco situações (as três formas, base sem nenhuma, e `ID_LOCACAO`
sem a tabela de cadastro) num H2 em modo SQL Server, sem precisar da base do cliente.

### NÃO PROVADO contra a base real — falta o `.ldf`

O cliente mandou só o `_DadosRSV.mdf` (48,9 MB). Ele **não abre sozinho**, e não é limitação
de ferramenta — foi copiado com transação aberta e sem checkpoint:

- `CREATE DATABASE ... FOR ATTACH_REBUILD_LOG` → "The log cannot be rebuilt because there
  were open transactions/users when the database was shutdown".
- Banco de fachada + troca de arquivo + `SET EMERGENCY` + `DBCC CHECKDB REPAIR_ALLOW_DATA_LOSS`
  (com e sem o log de fachada) → "The system could not activate enough of the database to
  rebuild the log. The emergency-mode repair failed."

Precisa do `_DadosRSV_log.ldf` **daquela mesma cópia**. Quando chegar, falta medir: qual das
três colunas está preenchida nesta base, quantos dos produtos têm locação, e se o
`TAB_LOCACAO` tem os nomes que a tela mostra.

### Observação para quando o banco abrir

O dicionário do `.mdf` mostra, além do `tab_estoque`, um cadastro de produto com FKs
(`ID_MARCA, ID_GRUPO, ID_SUBGRUPO, ID_FABRICANTE, ID_CLASSFISCAL, ID_UNIDADE, ID_LOCACAO`) —
o mesmo conjunto que aparece no rodapé da tela do RM 2025. Os steps atuais leem só
`dbo.tab_estoque`. Vale conferir qual das duas está populada nesta base antes de migrar:
pode ser que esta geração guarde marca, grupo e fabricante onde o worker ainda não olha.

