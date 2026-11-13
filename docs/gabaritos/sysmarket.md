# SYSMARKET — gabarito

> Extraído das **6 migrações reais já entregues**, nos `.rar` de resultado que ficam em
> `Arquivo/Script/SYSMARKET/` no arquivo de migrações. Mostra **o que a migração deve
> produzir**. Medido em 13/11/2026.

O entregável de cada uma é o mesmo `TabelasParaImportacao.sql` que o worker gera hoje — ou,
nas mais antigas, um `.sql` por tabela.

## O que cada cliente recebeu

| cliente | ano | produto | cliente | **receber** | **fornecedor** | categoria | estoque |
|---|---|---|---|---|---|---|---|
| MERCANTIL N. SRA. DOS NAVEGANTES | 2024 | **28.112** | 118 | — | — | — | 20.962 |
| BOX GUEDES 2 | 2024 | 3.908 | — | — | — | 11 | 3 |
| BOX GUEDES | 2024 | 2.382 | — | — | — | 11 | — |
| COMERCIAL ALVES | 2021 | 2.034 | 70 | — | — | — | 1.036 |
| KD PRIVATE COLLECTION | 2021 | 1.769 | 527 | **834** | — | 24 | 1.024 |
| SANTANA ALIMENTOS | — | 465 | 90 | — | **10** | 3 | — |

As linhas de `unidade` (36), `cst` (23), `subcategoria` (1) e `fabricante` (1) que aparecem em
alguns dumps são as **de fábrica do LC**, não migração.

## O que isso resolve

**`receber` existe e já foi entregue:** 834 títulos no KD PRIVATE COLLECTION. A cobertura que o
catálogo do portal declarava está certa — o `1 - SCRIPT.txt` é que não tem o bloco. Ele está no
`2 - SCRIPT.txt`, lendo a tabela **`contas`**.

**`fornecedor` existe e já foi entregue:** 10 no SANTANA ALIMENTOS. O `1 - SCRIPT.txt` cria a
coluna `id_fornecedor` no produto e nunca a preenche — é lacuna daquele script, não do sistema.

**A cobertura varia por cliente.** Três não levaram cliente nenhum, quatro não levaram
financeiro. Como no white-label: script sem o bloco quase sempre significa que *aquele cliente
não pediu*, não que o sistema não tenha. A migração nova deve contemplar o pipeline inteiro e
deixar a base decidir.

## O financeiro, pelo `2 - SCRIPT.txt`

Tabela **`contas`**: `cliente`, `favorecido`, `caixa`, `nossonumero`, `datavencimento`,
`datapagamento`, `valor`, `valorpago`, `descricao`.

- **Em aberto = `datapagamento IS NULL`** — é o filtro que o script usa.
- A **emissão** não está na `contas`: vem de `caixa.data`, por
  `contas.caixa = caixa.codigo`.
- O `favorecido` vazio é preenchido com o nome do cliente antes de migrar.
- O título liga ao cliente do LC **por nome** (`lc_sistemas.cliente.nome = cliente.nome`), não
  por código — e o próprio script tem um `select ... where id_cliente is null` para conferir
  quem ficou sem ligação.

> **Armadilha no script do setor.** A consulta de conferência dele calcula o aberto como
> `SUM(valor) - SUM(valorpago)`, mas o `INSERT` grava **`valor`** em `valor_original`. Título
> com pagamento parcial entra pelo valor cheio — cobrança a maior. A migração nova deve gravar
> o **saldo**, e isso precisa de confirmação do setor antes de virar regra.

Há ainda uma **segunda fonte de aberto** que o script trata à mão, num bloco comentado
"DADOS DE FATURAS EM ABERTO QUE PRECISAM SER IMPLEMENTADAS NO CONTAS A RECEBER":
`faturamento` ⋈ `caixa` ⋈ `cliente` onde `faturamento.pago = 'NÂO'`, com valor
`caixa.valor - faturamento.valorfaturamento`. Não entra no INSERT — alguém somava depois.

## Tabelas da origem citadas nos três scripts

`cliente` · `produto` · `contas` · `produtos` · `fornecedor` · `categoria` · `itemcaixa` ·
`caixa` · `faturamento` · `empresa`

## Como o setor tira os dados do SQL Server

Com **Full Convert** (Spectral Core) — o `3 - Projeto.fcs` da pasta é o projeto dele (assinatura
`FC10K`), e a ferramenta está instalada nesta máquina (25.10, com `FullConvertConsole.exe`). Os
dados saem do SQL Server para um schema MySQL (`sysmarket`, `sysmarket_1`, … um por cliente) e
só então os scripts rodam. É por isso que os scripts são MySQL, não T-SQL.

**O Full Convert lê de um servidor rodando, não do arquivo `.MDF`.** Ver
`docs/estado/sysmarket.md` para o bloqueio atual.
