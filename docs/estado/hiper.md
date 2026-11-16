# HIPER — contas a receber e a pagar (base COMERCIAL DIAS) — estado

- **Objetivo:** provar e corrigir `HiperReceberStep` / `HiperPagarStep` contra a primeira base
  real com financeiro, e garantir que o worker identifique sozinho a versão do SQL Server.
- **Origem:** `Backup_Hiper_2026-11-16_15-58.bak` (97,9 MB) + `Hiper.mdf`/`Hiper_log.ldf`
  (98,0 / 13,3 MB). **Versão de formato 998 = SQL Server 2025** (`dbi_createVersion` 611:
  nasceu no 2005 e foi atualizado até hoje). Entregue com dois CSVs exportados do próprio
  Hiper, que são o **gabarito**.
- **Escopo confirmado pelo operador:** receber e pagar.
- **Etapa atual:** portão verde; **bloqueado para prova real** — o backup não tem os títulos.
- **Atualizado:** 16/11/2026

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| 998 entra na tabela do `DetectorMdf` como SQL Server 2025 | sem ele o detector devolvia 0 ("não sei") e o worker subia a imagem 2022 inteira só para o RESTORE recusar | boot page do `Hiper.mdf`: `dbi_version` 998, `dbi_createVersion` 611; `RESTORE HEADERONLY` do `.bak`: DatabaseVersion 998, SoftwareVersionMajor 17 |
| versão conhecida > 957 inverte a ordem das imagens (2025 primeiro) | antecipa a decisão que o worker já tomava depois pelo texto do erro, sem gastar um container | `DetectorMdf.precisaImagem2025` + `GerenciadorSqlServer` |
| o `.BAK` continua na ordem padrão (2022 → 2025) | a versão não é lida do `.bak`, e um arquivo só não prova offset estável no MTF | existe um `.bak` do Hiper para conferir |
| **`valor_original` = `saldo`, não `valor`** | as duas colunas existem e divergem; gravar a face cobra do cliente o que ele já pagou | CSV: 285 títulos, face 21.863,65, **a receber 19.850,69**, recebido 2.012,96. REC-9: face 2.224,00 / recebido 750,00 / a receber 1.474,00 |
| saldo ≤ 0 sem data de quitação fica de fora | já foi pago por outro caminho — CONTRATO §5 | mesmo padrão de `GcReceberStep` e `SsrestroContas` |
| **`n_documento` = `numero_documento_receber`** | é a coluna "Número" da tela do Hiper, que o operador confere | CSV traz `REC-9`, `NFVC-2492-1-1/1`, `NFE-29-1-5/10`; o `id_documento_receber` é id interno (183647308) |
| `fit(n_documento, 15)`, não 20 | `lc_sistemas.receber.n_documento` é `varchar(15)` | `banco_novo.sql` |
| tabela de origem vazia **reprova** o step | senão a migração sai verde com zero títulos e o cliente descobre depois de importar | o caso abaixo |

## Números medidos na origem

| entidade | CSV (gabarito) | no backup entregue |
|---|---|---|
| receber (títulos) | 285 | **0** |
| receber face / a receber | 21.863,65 / **19.850,69** | — |
| pagar (títulos) | 27 | **0** |
| pagar face = a pagar | **13.936,82** | — |
| entidades (`dbo.entidade`) | 44 nomes do CSV | 83 linhas — os 44 existem, um a um |
| `recebimento_operacao_pdv` | — | 778 linhas, 324 títulos distintos |

## O bloqueio: o backup não traz o financeiro

`dbo.documento_receber` e `dbo.documento_pagar` têm **zero linhas**. Medido de dois jeitos
independentes:

1. `.bak` restaurado num SQL Server 2025 e `.MDF` anexado à parte — vazias nos dois.
2. Varredura dos bytes crus dos três arquivos: `TRANSFRENCIA DE SISTEMA` (descrição do REC-9 no
   CSV) e `DES-50` (número do primeiro título a pagar) **não aparecem em lugar nenhum**.
   `REC-9` aparece 6 vezes — todas em `recebimento_operacao_pdv`, apontando para um
   `id_documento_receber` que não existe na tabela de documentos.

O cadastro veio inteiro; só o financeiro que não. O Hiper é produto de nuvem — a hipótese é que
os títulos fiquem lá e o banco local seja réplica do PDV. **É hipótese, não medição.**

**Saída prática:** o importador de planilha do portal já tem `receber` e `pagar`, ligando por
**nome** (`CAMPOS_RECEBER.cliente_nome` / `CAMPOS_PAGAR.fornecedor_nome`), e o campo de valor
do pagar é literalmente "Valor em aberto". Cadastro pelo `.bak`, contas pelos CSVs.

Duas armadilhas dos CSVs, se for por esse caminho:
- o nome `C &amp; J DISTRIBUIDORA AMAZONIA LTDA` está **escapado em HTML no próprio banco**
  (`dbo.entidade` id 17), e o `;` dentro dele desloca a linha do CSV de pagar (11 campos contra
  10 do cabeçalho);
- a coluna a mapear é "A receber"/"A pagar", **nunca** "Valor".

## Arquivos criados/alterados

- `worker-java/src/.../mssql/DetectorMdf.java` — 998 na tabela, `VERSAO_MAXIMA_IMAGEM_2022`,
  `precisaImagem2025`.
- `worker-java/src/.../mssql/GerenciadorSqlServer.java` — ordem das imagens pela versão lida.
- `worker-java/src/.../hiper/step/HiperReceberStep.java` — saldo, `n_documento`, guarda.
- `worker-java/src/.../hiper/step/HiperPagarStep.java` — saldo, guarda.
- `worker-java/src/.../hiper/step/HiperFinanceiroSmoke.java` — coluna `saldo` na origem
  sintética, casos de baixa parcial e saldo zerado, e o caso do backup sem financeiro.
- `worker-java/test/.../mssql/DetectorMdfTest.java` — 2 testes novos.
- `docs/MEMORIA_MIGRACAO.md` — a lição.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 16/11/2026 |
| `run-tests.bat` | 821 encontrados, 806 executados, **0 falhas** | 16/11/2026 |
| `validar_colunas.ps1` | 725 INSERTs, 39 problemas (o baseline de `syspdv/gerado/`) | 16/11/2026 |
| `HiperFinanceiroSmoke` | **20 checks, 0 falhas** | 16/11/2026 |
| portal (`tsc`, `next build`, scripts) | não rodado — **nenhum arquivo do portal foi tocado** | — |
| prova contra a base real | **não feita: a base não tem títulos** | — |

## Pendências e bloqueios

- **BLOQUEIO:** sem base com títulos, nada de receber/pagar do Hiper está provado contra dado
  real. O smoke prova a lógica; não prova nome de coluna no SQL Server de outro cliente.
- `id_planocontas = 28` no receber contra o padrão 29 do worker — veio do script do setor,
  segue pendente de confirmação.
- `numero_documento_receber` é `varchar(30)` na origem e `varchar(15)` no destino: números
  longos (`NFVC-2492-1-10/12` tem 17) vão ser cortados pelo `fit`. Não houve caso real para
  medir quantos.
- A parcela continua chumbada em `1/1`: **não existe coluna de parcela** em
  `documento_receber`/`documento_pagar` (27 e 22 colunas conferidas). O "5/10" do CSV vem
  dentro do próprio `numero_documento_receber`, que vai inteiro para o `n_documento`.

## PRÓXIMA AÇÃO EXATA

Perguntar ao setor/cliente onde estão os títulos do Hiper (outra base do mesmo servidor? nuvem?)
— ou decidir migrar as contas pelos dois CSVs no importador de planilha.

## Último ponto seguro

Commit das correções do Hiper + detector de versão (ver `git log`).
