---
name: reference_nex_nexusdb
description: "Sistema NEX (NexusDB .nx1): formato decifrado (dicionário no header, blocos NXDH, slot deduzido) e o leitor TabelaNexus no worker"
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-10-05T12:19:03.166Z
---

Sistema **NEX** — origem é uma pasta `Dados` com um arquivo `.nx1` por tabela (112 no cliente de
referência, 1,27 GB). **Não existe driver JDBC livre para NexusDB** e o cliente não entrega dump,
então o worker lê o arquivo direto: `br.com.lcsistemas.syspdv.nexusdb.TabelaNexus`
(commit `b3ce82e`, 05/10/2026).

**O formato**, medido nos arquivos do cliente:

- O header começa com `NX!2` e traz o **dicionário de campos em texto claro**: um
  `TnxFieldDescriptor` por campo, serializado estilo Delphi (`0x06 <tam> <texto>` para string,
  `0x02/0x03/0x04` para inteiros), com nome, tipo (`nxtWideString`, `nxtNullString`,
  `nxtCurrency`, `nxtAutoInc`, `nxtGuid`…), **offset dentro do registro** e tamanho em bytes.
- O arquivo é dividido em **blocos de 4096** com assinatura nos 4 primeiros bytes:
  `NXDH` dados · `NXIH` índice · `NXSH` stream · `NXHD`/`NXHM` heap de blob.
- Num bloco de dados os registros ficam **no fim**: `n = (4092-60) / slot` registros, o primeiro
  em `4092 - n*slot`.
- **O slot não está escrito**: é deduzido testando os múltiplos de 32 e ficando com o layout em
  que *todos* os slots do bloco têm registro plausível (ID > 0 + algum texto legível). Somar os
  tamanhos do dicionário é frágil — um campo mal lido desalinha tudo e produz lixo convincente.
  Medidos: Produto slot 3.072 (1/bloco), Cliente 2.016 (2/bloco), ncm 1.056 (3/bloco).
- Moeda (`nxtCurrency`) é inteiro de 8 bytes com 4 casas implícitas; texto é UTF-16LE terminado
  em zero.
- **Data não é TDateTime do Delphi.** `nxtDate` conta dias desde **01/01/0001** e `nxtDateTime`
  guarda **milissegundos** da mesma origem (double). O vencimento 738.626 é 16/04/2023 — pela
  conta do Delphi (base 30/12/1899) daria o ano 3921.
- Nem toda tabela começa com contador, e tabela vazia é normal (60 das 112 do cliente): o leitor
  abre com zero registros em vez de recusar o arquivo.

**O que o banco de referência tem**: Produto 2.377 (código, EAN em 2.320, descrição e preço em
todos, estoque em 1.093); Cliente 582 — **cliente e fornecedor na mesma tabela**, separados pelo
booleano `Fornecedor` (42 fornecedores); ncm 1.875. Categoria, marca e unidade ligam por **GUID**
(`uid_categoria`…), e os campos redundantes `fk_descr_*` vêm quase sempre vazios: para esses
cadastros é preciso ler `Categoria.nx1`, `Marca.nx1` e `Unidade.nx1` e casar o GUID.

**A pasta completa** (recebida em .rar, 1,27 GB) lê inteira: Produto 2.377, Cliente 582,
CP 4.774 títulos de contas a pagar (**12 em aberto, R$ 4.842,64**), stock 43.497, Tran 30.019,
MovEst 17.085, ncm 1.875, MunBr 1.284, endereco 4.206. **Sem contas a receber**: `Debito.nx1` e
`Recebiveis.nx1` vieram vazias e `Credito.nx1` (35) é crédito de fidelidade.

Produto: `Codigo` e `Descricao` em todos, `EanGtin` em 2.320, `Preco` em todos,
`CustoUnitario`, `EstoqueAtual` em 1.093, `Fornecedor` (Word32 → ID do Cliente).
CP: `Fornecedor`, `numDoc` (o código de barras do boleto), `Vencimento`, `Valor`, `ValorPago`,
`Descr` e o booleano `Baixado` — título em aberto é `!Baixado` **e** `Valor - ValorPago > 0`
(há baixados sem a flag).

**No ar desde 05/10/2026** (commits `4339e54` + `31e3cb0`): tipo de origem **`nexusdb`**
(`RegistroSistemas`), pacote `br.com.lcsistemas.syspdv.nex` (BancoNex + steps) e o sistema `nex`
no catálogo do portal, grupo **NexusDB (pasta de arquivos)**, aceitando `.zip`/`.rar` — o
`Descompactador` passou a aceitar `.nx1` e o `BancoNex` usa a pasta do arquivo extraído.

Resultado da migração contra a pasta do cliente: 42 fornecedores, 2.377 produtos (2.321 com
código de barras), 540 clientes (482 com telefone) e 10 títulos a pagar somando R$ 4.842,64,
zero erros nos dois regimes. O script do setor (`3 - SCRIPT EXCEL OUTRO.txt`) migrava NEX **por
planilha** — agora é pelo banco.

**Pegadinha do deploy**: `GuardaCatalogoSmoke` (worker) lista sistemas do catálogo que a fábrica
deve **recusar**. Sistema promovido tem que sair dessa lista, senão o smoke derruba o deploy
cobrando que o worker recuse o que ele acabou de aprender a migrar.
