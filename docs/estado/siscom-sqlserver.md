# "SISCOM" em SQL Server — estado (BLOQUEADO na leitura do arquivo)

**Aberto em 19/11/2026.** Base do cliente NATANAEL.LIANDRO, entregue como
`1795103746497-DADOS - SQL SERVER - SISCOM.rar` → `siscom_Data.MDF` (30,8 MB) + `siscom_Log.LDF`.
O `.rar` trouxe **só os dois arquivos**; a planilha com o de-para (colunas em preto e amarelo)
que o cliente cita **não veio** e ainda não chegou.

## 1. O arquivo é SQL Server 2000 — e nada que temos abre

Lido na boot page (página 9, offset 0x64), duas vezes, por mim e pelo executor:

```
dbi_version       = 539   → SQL Server 2000
dbi_createVersion = 539   → nasceu no 2000 e NUNCA foi atualizado
```

O `DetectorMdf.antigoDemais(539)` já é `true` — o piso do worker é 655 (SQL Server 2008). As
imagens que a Microsoft publica para Linux começam no 2017, e o piso de *attach* delas também é
655. **Não existe imagem que anexe este arquivo.** O erro que sairia é
`Msg 950 — Database cannot be upgraded because its non-release version (539) is not supported`.

O último motor capaz de abrir um banco 539 é o **SQL Server 2008 R2**. Um `.BAK` gerado pelo
próprio 2000 também não resolve: o 2022 não restaura backup de 2000.

## 2. NÃO é o SISCOM que o setor tem mapeado — nem o SIAC

O setor tem SISCOM em `Script/SISCOM/` com versões **DBF, Firebird, MySQL e Excel** (nenhuma em
SQL Server). Todas usam as tabelas `produtos`, `clientes`, `fornece`, `receber`, `pagar`,
`categoria`, `subcategoria`, `fabricante`.

Varri o MDF atrás desses nomes (UTF-16, que é como o SQL Server guarda identificador):

| nome do SISCOM | ocorrências no MDF |
|---|---|
| produtos, clientes, receber, pagar, categoria, subcategoria, fabricante | **0** |

Zero. E as colunas do SIAC (`COD_MERC`, `MERC`, `PR_VENDA`, `SALDO_FIS`...) também não aparecem.
O cliente renomeou o arquivo para "siscom", mas **o sistema dentro é outro** — exatamente a
suspeita do Ruan.

## 3. O schema real, extraído do arquivo cru

Mesmo sem anexar, dá para colher os identificadores UTF-16 do MDF. 8.910 distintos; os que se
repetem são tabela, coluna e índice. O que apareceu:

| área | nomes |
|---|---|
| fiscal | `CST_IPI`, `CST_IPI_NAOTRIB`, `CST_PIS_NAOTRIB`, `ALIQ_ICMS`, `ALIQ_COFINS`, `CFOP`, `CFOPD`, `CEST`, `CODANP`, `TX_IBPT`, `MODALIDADE_ICMS` |
| preço | `PRECO2`, `MARGEM`, `MARGEM1`..`MARGEM4`, `DESC_MINIMA`, `CUSTO`, `CUSTO_ANTERIOR1`, `VENDA`, `VENDA_ANTERIOR`, `VENDA_ANT` |
| estoque | `DEPOSITO`, `ALOCAL`, `SALDO`, `QUANTIDADE`, `ULTIMA_ENTRADA1`, `ULTIMA_QTDE` |
| cadastro | `CODIGO`, `DESCRICAO`, `NOME`, `COD_BARRA`, `GRUPO`, `FOTO`, `FORNECEDOR`, `KFORNECEDOR` |
| financeiro | `DOCUMENTO`, `NUMERO`, `VALOR`, `TOTAL`, `BRUTO`, `LIQUIDO`, `DESCONTO`, `HISTORICO`, `CONDICAO`, `CANCELADO`, `LIBERADO` |
| PDV | `CAIXA`, `TURNO01_INDEX00`, `SEQUENCIA`, `ITEM`, `TRANSACAO`, `MODALIDADE_ICMS`, `TIPO_COMISSAO` |
| multi-loja | `LOJA19` |

Dois sinais de origem: **`RECNUM` aparece 294 vezes** — é vocabulário de Clipper/FoxPro, então
este SQL Server foi convertido de um sistema DBF; e `LOJA19` indica banco de rede com várias
lojas.

### O que isso já responde do que o cliente pediu

| pedido do cliente | achei no arquivo? |
|---|---|
| local do produto | **sim** — `DEPOSITO` e/ou `ALOCAL` |
| código do fornecedor | **sim** — `KFORNECEDOR` / `FORNECEDOR` |
| marca → `referencia` + `fabricante` | não identifiquei coluna de marca |
| QTD mínima do preço 2 e 3 | **não achei** |
| UND atacado 2 e 3 | **não achei** |
| preço 2 | **sim** — `PRECO2`. Preço 3 não apareceu |

Os "não achei" valem como aviso, não como veredito: a varredura pega o que está em texto no
arquivo, não a estrutura. Só confirma abrindo o banco.

## 4. O schema SAIU do arquivo, sem anexar o banco (19/11/2026)

O formato de página do SQL Server 2000 é o mesmo de hoje: 8 KB, cabeçalho de 96 bytes, array
de slots lido de trás para frente no fim da página. Escrevi um leitor que varre as páginas de
dados, separa as do objeto 1 (`sysobjects`) e 3 (`syscolumns`) e decodifica os registros —
`scratchpad/mdf2000_schema.py`.

Resultado: **131 tabelas com suas colunas**, 3.760 páginas lidas. O banco abriu sem abrir.

### O sistema é de POSTO DE COMBUSTÍVEL + varejo

`BOMBA`, `TANQUE`, `ABA001` (abastecimento, com `PLACA`, `MOTORISTA`, `NR_ABAST`, `VLR_LITRO`),
`LEITU1`/`LEITUM` (leituras), `MOVCOMB`, e colunas `ANT_LEIT_ELE` / `ANT_LEIT_LMC` /
`ANT_LEIT_MEC` — LMC é o Livro de Movimentação de Combustíveis. Junto vem varejo comum:
estoque, compras, NF-e, OS, orçamento, caixa.

`RECNUM` em quase toda tabela confirma conversão de um sistema Clipper/DBF.

### O de-para das tabelas

| LC | tabela da origem | linhas (aprox.) |
|---|---|---|
| produto | **ESTO01** (113 colunas) | **8.211** |
| cliente | **INT008** (84 colunas) | **15** |
| fornecedor | **INT003** (35 colunas) | **195** |
| contas a receber | **REC003** (30 colunas) | **0** |
| contas a pagar | **PAG002** (27 colunas) | **0** |
| parâmetros da empresa | INT001 (220 colunas) | 1 |
| movimento de estoque | ESTO06 | 1.241 |
| cidades | CIDADES | 5.565 |

> As linhas são contagem de slots nas páginas de dados, não `COUNT(*)` — servem para ordem de
> grandeza. O **zero** do receber e do pagar precisa de confirmação ao abrir o banco, mas as
> duas tabelas não têm nenhuma página de dados neste arquivo.

`COMPRAR` (77 colunas) é cópia de trabalho do ESTO01 (sugestão de compra), não o cadastro.

### Respostas às perguntas do cliente

| o cliente pediu | existe na origem? | coluna |
|---|---|---|
| **local do produto** | **SIM** | `ESTO01.LOCALIZACAO` (e `DEPOSITO`) |
| **código do fornecedor** | **SIM** | `ESTO01.FORNECEDOR` |
| **marca** | **SIM** | `ESTO01.MARCA` |
| preço 2 | **SIM** | `ESTO01.PRECO2` |
| **preço 3** | **NÃO EXISTE** | só `VENDA` (preço 1), `PRECO2` e `PRECO_MINIMO` |
| **QTD mínima do preço 2 e 3** | **NÃO EXISTE** | — |
| **UND atacado 2 e 3** | **NÃO EXISTE** | — |

Ou seja: a instrução do cliente de **preencher com 1 e com UN** está certa justamente porque
esses campos não existem no sistema antigo. Já o **preço 3 não tem de onde sair**.

### Decisões de negócio já fechadas (Ruan, 19/11/2026)

| campo do LC | valor |
|---|---|
| `qtd_minimapv2`, `qtd_minimapv3` | **1** (fixo — a origem não tem) |
| `id_unidadeatacado2`, `id_unidadeatacado3` | **UN** (fixo — a origem não tem) |
| `produto.referencia` | **o nome da MARCA**, em texto |
| `fabricante` | **a mesma MARCA** — marca e fabricante são a mesma coisa neste sistema |
| `produto.local` | `ESTO01.LOCALIZACAO` — obrigatório, não pode faltar |
| `produto.id_fornecedor` | `ESTO01.FORNECEDOR` — obrigatório, não pode faltar |

### O que mais o ESTO01 tem, e que vale aproveitar

Fiscal completo: `CST_ICMS`, `CST_PIS`, `CST_COFINS`, `CST_IPI`, `ALIQ_ICMS/PIS/COFINS/IPI`,
`CFOP`, `CFOPD`, `ORIGEM`, `MODALIDADE_ICMS`, `MODBCST`, `NCM`, `CEST`, `CODANP`, `TX_IBPT`.
Grade: `COR` e `TAMANHO`. Estoque por loja: `LOJA1` a `LOJA20`.

## 5. IMPLEMENTADO (19/11/2026)

### O worker passou a LER o MDF de 2000

`syspdv/mdf2000/BancoMdf.java` + `ValorMdf.java`, novo tipo de origem **`mdf2000`**. A API é
igual à do `BancoDbf` de propósito — `abrir`/`tem`/`ler`/`esquecer` devolvendo
`List<Map<String,Object>>` — para os steps não saberem de que arquivo veio o dado.

O layout do `syscolumns` foi **medido**, não deduzido: parte fixa de 42 bytes, com
`[0:4] id · [6] type · [8:10] length · [10] prec · [11] escala · [12:14] colid ·
[14:16] xoffset`. A prova é o `xoffset` crescer exatamente pela soma dos `length`
(46+9=55, 55+9=64, 64+5=69...) nas 113 colunas do ESTO01.

**Conferência do leitor Java contra a medição em Python**, número a número:

| | Java | Python |
|---|---|---|
| produtos | 8.211 | 8.211 |
| com LOCALIZACAO | 4.042 | 4.042 |
| CST_ICMS = 60 | 6.283 | 6.283 |
| CST_ICMS vazio | 1.925 | 1.925 |
| estoque zerado | 5.807 | 5.807 |
| soma do estoque | 11.837,000 | 11.837,000 |
| fornecedor / cliente / receber / pagar | 195 / 15 / 0 / 0 | idem |

### Decisões de negócio gravadas no código

| campo do LC | de onde vem | por quê |
|---|---|---|
| `preco_venda` | `VENDAV` | Ruan, 19/11: o balcão é a faixa mais cara |
| `preco_venda2` | `PRECO2` | |
| `preco_venda3` | `PRECO_MINIMO` | atacado desce a partir do balcão, como o LC trata |
| `qtd_minimapv2/3` | **1** | a origem não tem faixa por quantidade |
| `id_unidadeatacado2/3` | **UN** | a origem não tem unidade de atacado |
| `referencia` | **MARCA** | pedido do cliente; a REFERENCIA da origem é só o código com zeros |
| `fabricante` | **MARCA** | marca e fabricante são a mesma coisa neste sistema |
| `local` | `LOCALIZACAO` | obrigatório pelo cliente |
| `id_fornecedor` | `FORNECEDOR` → `INT003.CODIGO` | obrigatório pelo cliente |
| `preco_compra` / `preco_custo` | `C_INICIAL` / `C_FINAL` | `CUSTO` é zero nos 8.211 |
| CST | 60 → ST (CFOP 355); vazio → padrão do REGIME | Ruan, 19/11 |

### PROVA CONTRA A BASE REAL, nos dois regimes

| | SIMPLES | NORMAL |
|---|---|---|
| produtos | **8.211**, 0 erros | **8.211**, 0 erros |
| com `id_cst` | **8.211 de 8.211** | **8.211 de 8.211** |
| ST (CFOP 355) | CSOSN 500 · 6.286 | CST 60 · 6.286 |
| tributado (CFOP 289) | CSOSN 102 · 1.925 | CST 00 · 1.925 |
| grupos de tributação | **182** | 182 |

Os pedidos do cliente, conferidos no destino: **local em 4.042** (o que a origem tem),
**fornecedor em 8.211**, **referencia = MARCA em 8.211**, **fabricante em 8.211**,
**qtd mínima 2 e 3 = 1 em 8.211**, **unidade de atacado 2 e 3 = UN em 8.211**. Preço 1 > 2 > 3
em 7.588. Cadastros: 11 unidades, 49 categorias, 223 fabricantes, 122 NCM, 3 CEST,
195 fornecedores (145 com fone), **14 clientes** (o balcão "CONSUMIDOR" não migra).

### Um defeito meu, pego na conferência

A primeira versão saiu com **8.211 produtos com CEST** e só 7 CESTs cadastrados. O CEST é
`decimal` na origem: o 0103400 chega como `"103400.0"` e extrair só os dígitos dava
`"1034000"` — sete dígitos, portanto **parecia válido**. E o `0` de "sem CEST" virava
`"0000000"`. Corrigido com regra única em `SiscomSqlUtil.cestNormalizado`, travada por teste:
agora são **3 CESTs e 6.273 produtos**, que é exatamente 6.270 + 2 + 1 da medição. Os 13 com
dígito faltando ficam sem CEST — inventar dígito é pior que deixar vazio.

### Limitação registrada

`REC003` e `PAG002` vieram **vazias**: os steps de receber e pagar **nunca rodaram contra dado
real**. Conferir o total contra o relatório do sistema na primeira base que trouxer título, e
só então tirar o aviso do javadoc dos dois steps.

## 6. O operador escolhe os preços (19/11/2026, pedido do Ruan)

O de-para de preço deixou de ser chumbado: **o portal pergunta, depois do upload**, qual coluna
da origem vira o preço 1, 2, 3 e 4 do LC — e permite **não migrar** algum. Motivo: cada loja usa
as quatro faixas de um jeito, e chumbar acertaria num cliente e erraria no seguinte.

O custo **não** entra na escolha porque não é ambíguo: `C_INICIAL` é o preço de compra do LC e
`C_FINAL` é o custo, sempre.

| peça | onde |
|---|---|
| regra + validação | `siscomsql/SiscomSqlPrecos.java` (8 testes) |
| campo no job | `MigracaoConfig.mapaPrecos`, 4 colunas por vírgula; vazio = não migrar |
| tela | painel que já abria para o local de estoque, em `AssistenteMigracao` |
| catálogo | `PRECOS_DA_ORIGEM` / `PRECOS_PADRAO` em `catalogoSistemas.ts` |

Padrão quando ninguém escolhe: a escada inteira, `VENDAV, PRECO2, PRECO_MINIMO, VENDA`.

**Prova contra a base real**, três cenários:

| escolha | preço 1 | preço 2 | preço 3 | preço 4 |
|---|---|---|---|---|
| padrão | 8.211 | 8.211 | 8.211 | 8.210 |
| `VENDAV,PRECO2,,` | 8.211 | 8.211 | **0** | **0** |
| `VENDA,,PRECO2,` | 12,05 | **0** | 20,08 | **0** |

Quando o preço não vai, a **quantidade mínima e a unidade de atacado dele também ficam vazias**
— senão o cadastro fica com faixa de atacado apontando para preço zero.

A tela avisa em dois casos que já custaram caro em outros sistemas: **nenhum preço escolhido**
(o produto iria ao balcão sem preço) e **mesma coluna em mais de um preço**.

## PRÓXIMA AÇÃO EXATA

O Ruan sobe a base no site para testar. Se aparecer outra base deste sistema com contas a
receber ou a pagar, conferir os dois steps contra o relatório antes de entregar.

Continua faltando a planilha do de-para (colunas em preto e amarelo) — os campos que o cliente
citou por escrito estão todos atendidos, mas a planilha pode ter outros.

## Último ponto seguro

Commit do sistema siscomsql + leitor de MDF 2000 (ver `git log`).
