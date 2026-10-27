# BST SYSTEM — estado

- **Objetivo:** criar o pacote de migração do BST SYSTEM no worker e publicá-lo no portal.
- **Origem:** `Backup RN 24102026.MDB` — **Access 97 / Jet 3**, 6,8 MB, página de 2.048 bytes.
  O backup do cliente sai com extensão **`.sql`**, mas o conteúdo é MDB; o operador renomeava
  à mão. Os dois arquivos entregues são **byte a byte iguais** (`cmp` limpo).
- **Chave do sistema:** `bstsystem` (já existia no catálogo do portal, com 3 migrações).
- **Etapa atual:** entregue — steps escritos, portão rodado e migração provada contra a base real.
- **Atualizado:** 2026-10-27

## Parentesco

BST SYSTEM é **irmão do SUPERMARKET** (Sam System): mesmas tabelas com os mesmos nomes
(`mercadorias`, `mercadorias2`, `clientes`, `clientes2`, `fornecedores`), mesmo Access 97,
mesma troca de extensão. O SUPERMARKET foi resolvido convertendo o `.mdb` para dump MySQL **à
mão** e registrando `Origem("mysqldump","","supermarketdb")`. Aqui o worker lê o `.mdb`
sozinho — o operador sobe o arquivo como ele vem.

Diferença de escopo: BST **tem** `ncm` e `cest` na `mercadorias` (o SUPERMARKET não tinha).

## O tipo de origem `access`

| peça | onde |
|---|---|
| leitor | `syspdv/access/GerenciadorAccess.java` — Jackcess 4.0.5 + H2 em memória |
| smoke | `syspdv/access/AccessOrigemSmoke.java` |
| flag | `MigracaoConfig.isOrigemAccess()` |
| ramo | `MigracaoEngine`, logo antes do `isOrigemMysqlDump` |
| registro | `RegistroSistemas`: `MAP.put("bstsystem", new Origem("access", "", "bst"))` |
| fábrica | `FabricaMigracao` → `MigracaoBst` |
| portal | `SISTEMAS_ACCESS` + `aceitaExtensoes` → `.mdb,.accdb,.sql,.zip,.rar` |
| jars | `worker-java/lib/`: jackcess-4.0.5, commons-lang3-3.14.0, commons-logging-1.2 |

O gerenciador faz com o Access o que o `GerenciadorMysqlDump` faz com um dump: carrega as
tabelas num banco de trabalho (H2 em modo MySQL, schema `bst`) e devolve a `Connection`. Dali
em diante o step escreve SQL comum — por isso não precisou de idioma novo de step.

**A extensão não decide nada.** `ehArquivoAccess()` lê a assinatura a partir do byte 4 do
cabeçalho (`Standard Jet DB` / `Standard ACE DB`). O smoke cobre o arquivo renomeado para
`.sql` e o caso contrário: um dump `.sql` de texto não passa por Access.

## Números medidos na base de referência (out/2026)

| tabela | linhas | colunas |
|---|---|---|
| mercadorias | 1.159 | 35 |
| mercadorias2 | 1.159 | 26 |
| fornecedores | **1** (só o genérico "Diversos") | 17 |
| clientes | **0** | 26 |
| clientes2 | **0** | 33 |

- 100 tabelas de usuário no total. O `getRowCount()` do Jackcess devolve 1.086 para a
  `mercadorias` — é o contador gravado na definição da tabela; **quem vale é a iteração**, que
  dá 1.159, igual à contagem por página de dados.
- **`mercadorias3` e `mercadorias4` NÃO EXISTEM** nesta base, embora o script do setor leia as
  duas. O que ele buscava lá mora em outro lugar: `peso` na `mercadorias2`, `setor` e `cofins`
  na própria `mercadorias`. Ficam sem fonte só `promocao` e `fabr` — o produto nasce sem preço
  de promoção e com o fabricante padrão. O leitor avisa no log e segue.
- **Contas a pagar e a receber: zero linhas** em todas as tabelas financeiras
  (`contas_pagar`, `contas_receber`, `contas_receber2`, `crediario`, `pagamentos`, `cheques`,
  `compra`, `despesa`). Só há histórico de venda à vista.
- `mercadorias2` casa 1.159/1.159 com `mercadorias.codun`; **zero órfãs**.
- `codun`: 1.159 distintos, nenhum vazio, nenhum duplicado. Tamanhos — 13: 1.088 · 8: 22 ·
  **7: 33 (balança)** · 12: 12 · 6: 1 · 11: 1 · 1: 2.
- `ncm` (sem ponto, hífen e barra): 442 linhas com código de verdade, 150 distintos;
  **717 são `00000000`**. `cest`: 304 linhas, 69 distintos; **855 são `0000000`**.
- A coluna do CST se chama **`ST` em maiúsculas**: vazio em 687, `500` em 472.
- `pis` e `cofins`: `04` em 123, `07` em 1.036.
- `tipoun`: `UN` em 1.158, `KG` em 1 — as duas já de fábrica no LC.
- `grupo`: só `Diversos`. `setor`: só `GERAL`. `categoria`: vazia em tudo.
- **Estoque: 191 linhas com `estoqueun` diferente de zero, e TODAS NEGATIVAS** (soma −2.083, a
  menor −1.167). **Nenhum produto tem estoque positivo.**
- `vendacj` (preço de atacado), `peso` e `icmsvenda`: zero em todas as linhas.
- `vendaun` acima de 1.000.000: 1 linha.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| Ler o arquivo pelo conteúdo, não pela extensão | o backup chega como `.sql` sendo MDB | bytes 4..18 = `Standard Jet` |
| Jackcess em vez de leitor próprio | o Jackcess abre este arquivo; um leitor Jet 3 nosso seria ~1.000 linhas | smoke + a base real abrindo |
| Base de teste do smoke em Jet 4 | o Jackcess **lê** Jet 3 mas não **escreve** | `IOException: V1997 does not support writing` |
| Identificadores citados e em MAIÚSCULAS no H2 | `clientes2` tem coluna `natural`, palavra reservada — derrubava o `CREATE TABLE` inteiro | erro 42001 na base real |
| `group by cest` no CEST, não `group by ncm` | o script do setor agrupa pela coluna errada: dois CEST no mesmo NCM perdiam um | leitura do script |
| Sem NCM/CEST o produto fica **sem**, não apontando para a linha 1 | a linha 1 do LC é placeholder; o script usa INNER JOIN justamente por isso | 1.159 com id_ncm antes do conserto |
| Nome sem letra nem dígito não é produto | a base traz um registro cujo nome é só `":"` (codun '0') | 1.159 → 1.158 |
| `tipo_produto = 'PRODUTO'` no insert | as tabelas de movimentação de estoque filtram por isso | leitura do `AjusteGeralStep` |
| Fornecedor genérico "Diversos" não migra | é o cabide de produto sem fornecedor; viraria fantasma no cliente | único registro da tabela |
| Tributação ramifica pelo regime do portal | o script só escreve o caminho do Simples; o contrato manda o regime decidir | contrato |

## Resultado real contra a base do cliente

Rodado pelo caminho de verdade: `.mdb` → `GerenciadorAccess` → H2 schema `bst` → os 11 steps →
H2 `lc_sistemas` montado do `banco_novo.sql`. Regime SIMPLES NACIONAL.

| step | inseridos | ignorados | erros |
|---|---|---|---|
| NcmStep | 149 | 0 | 0 |
| CestStep | 69 | 0 | 0 |
| UnidadeStep | 0 (UN e KG já são de fábrica) | 0 | 0 |
| CategoriaStep | 1 | 0 | 0 |
| SubcategoriaStep | 1 | 0 | 0 |
| FornecedorStep | 0 | 1 (o genérico) | 0 |
| ProdutoStep | **1.158** | 1 (o nome `":"`) | 0 |
| ClienteStep | 0 (tabela vazia) | 0 | 0 |
| GrupoTributacaoStep | 155 | 0 | 0 |

Recortes do produto: 1.122 com código de barras · 33 de balança · 0 sem id_cst · 0 sem
id_unidade · 0 sem id_categoria · 1 com `preco_venda` zerado (o de preço absurdo) · **estoque 0
em todos** — a origem só tem negativo, e a regra da casa zera estoque negativo.

CST/CFOP usados: `102` (tabela B) com CFOP 289 em 686 produtos e `500` com CFOP 355 em 472.
PIS/COFINS: `04/04` em 123 e `07/07` em 1.035.

## Portão

| verificação | resultado |
|---|---|
| `build.bat` | verde |
| `run-tests.bat` | 597 testes, 582 ok, **0 falhas**, 15 pulados (dependem de Docker). `BstRegrasTest` 9/9 |
| `AccessOrigemSmoke` | SMOKE OK |
| os 25 smokes | todos passam |
| `npx tsc --noEmit` | limpo |
| `teste-sistemas-registrados.mjs` · `teste-contrato-api.mjs` · `teste-planilha.mjs` | TESTE OK |
| `npx next build` | 21/21 páginas, sem warning |
| `tools/validar_colunas.ps1` | **exit 1 — 39 colunas inexistentes, nenhuma do BST** |

As 39 estão todas em `syspdv/gerado/` (paiv, paiva, microtech — código que a MIA gerou),
versionadas e não tocadas por esta leva. **Pendência pré-existente**, registrada abaixo.

## Pendências e bloqueios

- **O `validar_colunas.ps1` já estava vermelho antes desta leva**: 39 colunas inexistentes em 8
  arquivos de `syspdv/gerado/` (MicrotechCliente/Fornecedor, PaivaCliente/Fornecedor/Produto,
  PaivCliente/Fornecedor/Produto). Nada a ver com Access nem com BST.
- **Cliente, fornecedor e financeiro nasceram sem prova com dado real**: as tabelas existem na
  base de referência e estão vazias. O código roda e insere zero — o que está certo para esta
  base, mas não exercita o mapeamento.
- `ClippDefeitosSmoke` falhou 1 vez em 9 execuções com `FileNotFoundException` do
  `banco_novo.sql` no classpath. Intermitente, causa não identificada, anterior a esta leva.
- `mercadorias3`/`mercadorias4` nunca foram vistas: se uma base de cliente trouxer as duas,
  `promocao` e `fabr` passam a ter fonte e o mapeamento precisa ser revisto.

## PRÓXIMA AÇÃO EXATA

Nenhuma pendente no BST. Quando aparecer uma base de BST **com cliente e fornecedor
preenchidos**, rodar de novo e conferir telefone, data de cadastro, `ie_indicador` e a
resolução de cidade por IBGE — é o pedaço que hoje não tem prova.
