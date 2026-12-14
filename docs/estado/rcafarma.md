# RCA FARMA — estado

**Atualizado:** 2026-12-14
**Situação:** código completo, portão verde. Prova contra a base real em execução.

O nome é do **fabricante do software**, não do ramo do cliente. A base entregue é de um
**supermercado**: SUPERMERCADO LAC LTDA / AUTO SERVIÇOS SERVE BEM, CNPJ 63.552.534/0001-40,
Simples Nacional, São Francisco de Itabapoana/RJ. Quem esperar coisa de farmácia (convênio,
princípio ativo) não vai achar — a tabela `Produto` até tem `IdProdutoPrincipioAtivo`, mas
este cliente não usa.

## Origem

| item | valor |
|---|---|
| arquivo | `C:\Users\ruanl\Downloads\DADOS - RCA - SLQ SERVER\DADOS - RCA - SLQ SERVER\Comercio_111226025643.bak` (3,4 GB) |
| banco | SQL Server, schema `dbo`, banco do cliente `Comercio` |
| nome no worker | `rcafarma` (o restore renomeia — o nome do cliente não vaza para o código) |
| script do setor | `G:\...\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\RCAFARMA\3 - SCRIPT RECENTE.txt` |
| gabarito do receber | `Contas a Receber Por Cliente.xlsx` (entregue com a base — **conta errado**, ver abaixo) |

`4 - PROJETO COMPLETO.fcs` é binário e não foi usado.

## A pergunta do Ruan sobre preço: respondida, e é uma não-pergunta

> *"esse sistema pode ter uma peculiaridade sobre os preços de vendas ainda não sei quem sai
> ou quantos são"*

**Não sai ninguém.** MEDIDO: `Empresa` tem **1 linha** (`B2F40DF04B`). `ProdutoPreco` tem
8.347 linhas para 8.347 produtos — **uma por produto, zero duplicados**, todas com
`PrecoVenda > 0`. O mesmo em `ProdutoImpostoEmpresa`. Não há preço concorrente para escolher,
e o operador não precisa decidir nada.

**Mas o id não foi fixado no código.** O script do setor põe `B2F40DF04B` no WHERE. Esse é o
id *desta* base; noutro cliente do RCA seria outro, e com duas empresas o JOIN duplicaria o
produto. O `RcaFarmaProdutoStep` carrega preço, estoque, EAN e imposto em **mapas** antes do
laço, pegando a primeira linha de cada produto e sem filtrar empresa.

## O gabarito do receber está errado — o banco está certo

A planilha entregue com a base soma **R$ 159.644,99** em 111 clientes. O banco soma
**R$ 148.286,54** nos mesmos 111. A diferença de **R$ 11.358,45** está em **5 clientes**, e
só neles; os outros 106 batem ao centavo.

Causa MEDIDA: o relatório junta `VendasCrediario` com `VendasCrediarioRecebido` — uma linha
por recebimento — e soma o saldo **uma vez por pagamento**. Título parcialmente pago entra 2,
3 ou 4 vezes. Reproduzindo essa conta no banco dá R$ 159.644,99 ao centavo.

| cliente | título | recebimentos | saldo | contado |
|---|---|---|---|---|
| SABRINA OLIVEIRA | 4801F8051A | 4 | 1.727,38 | 4× |
| WEDSON | A4FF841780 | 3 | 2.043,32 | 3× |
| MACILEIA | E5FDB0A37D | 3 | 734,18 | 3× |
| MANOEL DE JESUS MELO | 0716D8836F | 2 | 553,79 | 2× |
| DIELMA/ CAROL | 7EB1D2C996 | 2 | 67,52 | 2× |

**Aceite = R$ 148.286,54 / 939 títulos / 111 clientes.** Quem conferir pela planilha vai
achar que faltou dinheiro — não faltou. **Vale avisar o setor:** o relatório infla a cobrança.

## Decisões do operador (14/12/2026)

| decisão | o que foi escolhido | por quê |
|---|---|---|
| fornecedor e contas a pagar | **ficam de fora** | a origem não tem o dado: `PessoaFornecedor` 0 linhas; `ContasAPagar`, `VendasDuplicatas`, `Conta`, `EntradaNF`, `ContaMovimentacao` todas 0 |
| `produto.codigo` | **balança quando houver, sequencial no resto** | a tabela `Produto` **não tem coluna de código**; 272 produtos têm `CodigoBalanca > 0` e a balança da loja está programada com esse número |
| estoque | **migrar só os 12 plausíveis** (saldo entre 1 e 100.000) | dos 1.728 positivos, ~1.716 são valor-sentinela; a soma total dá 1,6 trilhão de unidades |

Declarado em `SISTEMA_GRUPOS_INDISPONIVEIS.rcafarma = ["fornecedores", "pagar"]` — sem isso o
operador marcaria o grupo e o job voltaria CONCLUÍDO com zero linhas, calado.

## Números medidos na origem (14/12/2026)

- **Produto** 8.347 · 629 inativos · 7.119 com EAN · **4.778 com saldo negativo**, 1.841 zero, 1.728 positivo
- **CodigoBalanca > 0** 272 (de 1 a 486.271); **22 valores repetidos em 73 produtos** → 221 ficam com o código, 51 caem no sequencial
- **SolicitarPesoBalanca = 1** 214 (todos dentro dos 272)
- **ProdutoEan** 10.021 linhas / 9.998 EANs; **23 repetidos entre produtos diferentes — somem com `Inativo = 0`**
- **NCM** 16.472 no catálogo, **307 usados**, todos com 8 dígitos
- **CEST** 984 no catálogo, **5 usados**, 22 produtos
- **Tributação** 3 impostos, 2 em uso: `Cst40/Csosn102` em 8.325 e `Cst60/Csosn500` em 22 (os 22 com CEST)
- **PrecoCusto** 8.313 dos 8.347 são exatamente **R$ 0,01** — custo é lixo, só 34 são reais
- **Pessoa** 174 · **PessoaCliente** 162 · **PessoaFornecedor 0**
- **CNPJ_CPF** só 30 das 174 têm número; 142 trazem só a máscara `.   .   -`
- **PessoaEndereco** 176 linhas, 174 com `Principal = 1`, **`CodigoMunicipio` com 7 dígitos nas 176**
- **VendasCrediario** 20.762 · 939 em aberto não cancelados · 938 cancelados com saldo (R$ 99.407,83, não migram)
- **`DiasVencimento` = 30** nos 939 (e em 20.761 dos 20.762; um cancelado tem −31)

## Armadilhas da origem

1. **O cliente tem dois ids.** `Pessoa.idPessoa` e `PessoaCliente.idCliente` são **sempre
   diferentes**. `VendasCrediario.idCliente` aponta para **`idCliente`** — os 20.762 títulos
   acham cliente por ele e **nenhum** por `idPessoa`.
2. **Não existe coluna de vencimento.** Só `DataVenda` + `DiasVencimento`. O script do setor
   inventava "emissão + 30 dias"; aqui o prazo é lido do dado.
3. **Não existe coluna de código do produto.** O script do setor faz
   `if(codigobalanca>0, codigobalanca, codigo)` supondo uma coluna que não existe aqui.
4. **`varchar(max)`** em `ProdutoNCM.NCM`, `ProdutoCEST.Descricao`, `PessoaEndereco.Logradouro`
   e `Bairro`: SQL Server **não aceita ORDER BY nem DISTINCT** nessas colunas.

## O script do setor: o que NÃO copiar

- `update produtoqtd set qtd = 0 where qtd > 1000` — joga fora saldo bom de qualquer produto
  acima de mil unidades. Não corrige o sentinela e destrói o que é real.
- `delete from produtoean where inativo = 1` — apaga da origem. Aqui é filtro de leitura.
- vencimento = emissão + 30 fixo — ver armadilha 2.
- `B2F40DF04B` fixo no WHERE — ver acima.

## Arquivos criados/alterados

**Worker** (`worker-java/src/br/com/lcsistemas/syspdv/rcafarma/`)
`MigracaoRcaFarma.java` · `step/RcaUtil.java` · `step/RcaFarmaUnidadeStep.java` ·
`RcaFarmaCategoriaStep` · `RcaFarmaSubcategoriaStep` · `RcaFarmaNcmStep` · `RcaFarmaCestStep` ·
`RcaFarmaProdutoStep` · `RcaFarmaClienteStep` · `RcaFarmaReceberStep`

**Teste** `worker-java/test/br/com/lcsistemas/syspdv/rcafarma/step/RcaFarmaRegrasTest.java` (13 testes)

**Registro** `FabricaMigracao.java` · `config/RegistroSistemas.java` ·
`portal/src/lib/catalogoSistemas.ts` (entrada + grupos indisponíveis) · `docs/CATALOGO_STEPS.md`

## Resultado real dos testes (14/12/2026)

| etapa | resultado |
|---|---|
| `build.bat` | BUILD CONCLUIDO COM SUCESSO |
| `run-tests.bat` | **1128 tests successful, 0 failed** — `RcaFarmaRegrasTest [OK]` |
| `validar_colunas.ps1` | OK — 238 tabelas, 1400 arquivos, 846 INSERTs |
| `npx tsc --noEmit` | sem erro |
| `npx next build` | Compiled successfully |
| 4 scripts de contrato | todos OK |
| **prova contra a base real** | **APROVADA** (job 211a714d) |

## Aceite da prova real

| step | esperado |
|---|---|
| Categoria / Subcategoria | 1 cada (VELA); 1 ignorada cada (GERAL) |
| Ncm | 307 |
| Cest | 5 |
| Produto | 8.347 · 0 erros · 22 com ST · 221 com código de balança · 51 duplicados · 12 com estoque |
| Cliente | 162 · 0 erros |
| Receber | **939 · R$ 148.286,54 · 111 clientes** |

Mais: `codigo` sem repetição, `codigo_barras` sem repetição, `id_cfop` 355 em 22 e 289 em 8.325.

## 1ª prova real (14/12/2026, job 13544825) — achou um defeito

Todos os números bateram, **menos o código de balança**: saíram 113 preservados e 159
perdidos, contra os 221/51 esperados.

**Causa:** o menor `CodigoBalanca` da base é **1**, e o sequencial também começava em 1.
Percorrendo por `idProduto`, um produto sem balança tomava o número antes de o dono dele
aparecer. O sequencial canibalizava justamente o que o operador mandou preservar.

**Correção:** `RcaUtil.DistribuidorCodigo.reservar()` + um pré-passe
(`RcaFarmaProdutoStep.reservarCodigosBalanca`) que marca TODOS os códigos de balança antes
de distribuir qualquer sequencial. Dois testes de regressão travam a regra.

Também saiu desta prova uma correção **fora do RCA**: `copyTillDelim` (AppWorker.java)
gravava o upload byte a byte num `FileOutputStream` sem buffer — **0,38 MB/s** num `.bak`
de 3,6 GB em `127.0.0.1`, e a conexão chegava a cair antes do fim. Com
`BufferedOutputStream`: **28 MB/s**. Atinge os dois AppWorker e toda migração com base
grande. Vai em commit separado.

## 2ª prova real (14/12/2026, job 211a714d) — APROVADA

| step | esperado | saiu |
|---|---|---|
| Unidade | 9 mapeadas | 9 mapeadas, 5 criadas, 30 reusadas |
| Categoria / Subcategoria | 1 ins + 1 ign cada | igual |
| Ncm / Cest | 307 / 5 | igual |
| Produto | 8.347 · 0 erros · 22 ST · **221 balança / 51 perdidos** · 12 estoque | igual |
| Cliente | 162 · 0 erros | igual |
| Receber | 939 · R$ 148.286,54 | igual, ao centavo |

Conferido no `.sql` gerado (6,9 MB): `codigo` 0 repetido, `id_cfop` 355 em 22 e 289 em
8.325, 162 clientes, 939 títulos.

**1 código de barras repetido — defeito da ORIGEM, migrado como está.** `700083275059`
está em dois produtos diferentes e ativos (`PANO DE PRATO 65X44CM` id 84 e `PANO DE COPA
APLIC` id 2721), os dois a R$ 9,99 e sem estoque. O filtro `ProdutoEan.Inativo = 0` tira os
outros 22 pares; este sobrou porque os dois lados estão ativos na origem. `produto` não tem
índice único em `codigo_barras`, então **a importação do cliente não quebra** — ao bipar,
o PDV acha dois. Decisão do operador pendente: deixar assim ou zerar o barras de um.

## Pendências
- Commit e publicação pendentes (o portal precisa de `deploy/Publicar-Producao.ps1 -Forcar`).
- Limpeza: worker de teste na 8091 e cópia de 3,6 GB do `.bak` no scratchpad.
- Avisar o setor que o relatório "Contas a Receber Por Cliente" conta título parcialmente
  pago mais de uma vez.

## PRÓXIMA AÇÃO EXATA

Ler o relatório da prova real. Se os números baterem, commitar e publicar. Se divergirem,
corrigir o step culpado e rodar o portão de novo — **não ajustar o número esperado**.

## Último ponto seguro

Portão completo verde com o RCA e as duas correções dentro (1130 testes). Nada commitado ainda.
