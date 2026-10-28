# LSI NS GESTOR — estado

- **Objetivo:** levar o LSI NS GESTOR do script manual para um pacote de migração no
  worker, **incluindo contas a pagar**, e atender as **duas versões do produto** — Firebird
  num cliente, SQL Server noutro.
- **Origens provadas:**
  - `NSGESTOR.FDB` — **Firebird ODS 11** (engine 2.5), 72,6 MB, 593 tabelas.
  - `NSGESTOR.mdf` + `.ldf` — **SQL Server** (attach com os dois arquivos), 1,3 GB, 630
    tabelas, schema `dbo`, collation `Latin1_General_CI_AS`.
- **Escopo:** produto, categoria, subcategoria, unidade, NCM, CEST, cliente, fornecedor,
  receber e pagar. No portal como **LSI Nsgestor / NS Gestor**.
- **Etapa atual:** entregue — provado contra as **duas** bases reais.
- **Atualizado:** 2026-10-28

## ⚠ Correção de rota (28/10/2026, no mesmo dia da primeira entrega)

A primeira versão deste pacote resolvia a pessoa do título pela tabela
`IDCLIENTEFORNECEDOR`, tratando-a como ponte. **Estava errado**, e chegou a ir para
produção. A conclusão tinha sido tirada de uma evidência fraca (o atalho
`ID_PESSOA = CLIENTE.ID` quase nunca coincidir com o que a tabela dizia), sem provar que a
tabela era a fonte certa.

**O que prova o contrário**, medido nas duas bases:

1. **As views do próprio sistema**, iguais nas duas versões:
   ```sql
   VW_LST_CONTAS_RECEBER ... WHERE C.TIPO='R'
       INNER JOIN CLIENTE CL ON CL.ID = C.ID_PESSOA
   VW_LST_CONTAS_PAGAR   ... WHERE C.TIPO='P'
       INNER JOIN FORNECEDOR F ON F.ID = C.ID_PESSOA
   ```
2. **A nota fiscal.** Ligando a parcela à nota por `ID_MOVIMENTACAO`,
   `NOTA_FISCAL_CABECALHO.ID_CLIENTE` é igual ao `ID_PESSOA` em **65 de 65** títulos a
   receber em aberto do Firebird (275 de 280 no total) e em **11.330 de 11.341** do SQL
   Server. Pelo caminho da "ponte": **0 em ambas**.
3. **Ninguém usa a tabela.** Não há chave estrangeira em nenhuma das duas bases, e o único
   módulo que cita `IDCLIENTEFORNECEDOR` é uma trigger de log sobre ela mesma.
4. **O balcão denuncia.** Na base SQL Server, 10.165 parcelas a receber têm
   `ID_PESSOA = 1` — o "CLIENTE CONSUMIDOR", como se espera de uma loja. Pela "ponte" elas
   apontariam para o cliente 3, **que não existe**.

**Consequências da correção:** o "cruzamento" (títulos a pagar de clientes, a receber de
fornecedores) era artefato do erro e sumiu, junto com os 12 cadastros que ele criava. Os
valores migrados **não mudaram** — mudou de quem é cada título. Nenhuma conferência por
total teria pegado isso.

Há um **teste de regressão** (`NsGestorRegrasTest`) que falha se o SQL do financeiro voltar
a citar `IDCLIENTEFORNECEDOR`.

## As duas origens, um pacote só

Padrão do SYSPDV (ver `reference_syspdv_dois_bancos` na memória): **quem decide é o
arquivo**, não o nome do sistema.

| peça | onde |
|---|---|
| variante | `RegistroSistemas.VARIANTES`: `lsinsgestor` + `.BAK/.MDF` → `sqlserver`/`dbo`/`nsgestor` |
| dialeto | `StepBase.tamTexto` / `trimSql` — só NCM e CEST precisavam |
| portal | `SISTEMAS_DOIS_BANCOS` aceita `.fdb .fbk .gdb .bak .mdf .ldf` e upload de 2 arquivos |
| trava | `teste-sistemas-registrados.mjs` exige `VARIANTES.put` para todo sistema de duas origens |

**O schema é o mesmo: 104 de 104 pares tabela.coluna existem nas duas**, com os mesmos
nomes. A única diferença de tipo que importa é `CLIENTE.CODIGO_IBGE_CIDADE`, `varchar` no
Firebird e `int` no SQL Server — lido como texto nos dois casos.

> **Regra do Ruan:** as variantes evoluem separadas. Divergência entra ramificando por
> `origemSqlServer(ctx)` no ponto exato, nunca alterando SQL compartilhado.

## De-para das tabelas

| destino | origem |
|---|---|
| produto | `PRODUTO` |
| categoria | `GRUPO_PRODUTO`, pulando o id 1 ("PADRÃO" do sistema) |
| subcategoria | `SUBGRUPO_PRODUTO`, pulando o id 1; **sem hierarquia** (a origem não liga subgrupo a grupo) |
| unidade | `UNIDADE_PRODUTO`, **só as que algum produto usa** (a tabela tem 70 linhas de catálogo SI) |
| ncm / cest | `PRODUTO.NCM` e `PRODUTO.CEST` |
| cliente | `CLIENTE` sem o balcão |
| fornecedor | `FORNECEDOR` sem o "FORNECEDOR PADRAO" |
| receber | `CONTAS_DETALHE` ⋈ `CONTAS_PARCELAS` com `TIPO='R'`; cliente = `ID_PESSOA` |
| pagar | o mesmo com `TIPO='P'`; fornecedor = `ID_PESSOA` |

## Resultado real contra as DUAS bases

Regime SIMPLES. Firebird por fbserver 2.5 próprio; SQL Server por container 2022 com attach
do MDF+LDF. Destino H2 montado do `banco_novo.sql`. **0 erros em todos os steps, nas duas.**

| step | Firebird | SQL Server |
|---|---|---|
| CategoriaStep | 0 | 0 |
| SubcategoriaStep | 0 | 0 |
| UnidadeStep | 3 | 3 |
| NcmStep | 26 | 121 |
| CestStep | 24 | 42 |
| FornecedorStep | 16 (1 fora: o PADRAO) | 13 (1 fora) |
| ProdutoStep | 116 | 818 |
| ClienteStep | 339 (1 fora: o balcão) | 41 (1 fora) |
| **ReceberStep** | **369 · R$ 226.165,84** | **0** |
| **PagarStep** | **80 · R$ 422.435,92** | **150 · R$ 136.761,52** |
| GrupoTributacaoStep | 31 | 176 |

Todos os números bateram com a medição feita **antes** de escrever o código, nas duas bases.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| **A pessoa do título é o `ID_PESSOA` direto** | cliente no R, fornecedor no P | as views do sistema + a nota fiscal (65/65 e 11.330/11.341) |
| A tabela `IDCLIENTEFORNECEDOR` **não** entra | nenhuma FK, view ou procedure a usa | 0 de 11.341 batem com a nota |
| Em aberto = data de baixa nula **e** situação 1 ou 4, com saldo > 0 | 1 EM ABERTO, 2 PAGO, 3 CANCELADO, 4 RENEGOCIADO; o status mora no detalhe | na SQL Server há 2 detalhes CANCELADO sem data — não são dívida |
| Tributação só pelo regime do portal | `CST`/`CSOSN` são `'0'` ou NULL nas **duas** bases | 665 de 818 com `'0'`, resto NULL |
| Telefone em campo próprio | contrato, seção 5 | o script do setor joga tudo na obs |
| Telefone só de zeros entra vazio | `limparTelefone` mantém zeros, que são dígitos | um cadastro da SQL Server vinha `'0000000000'` |
| `codigo` ← `CODIGO_INTERNO`, `referencia` ← `REFERENCIA` | `CODIGO_BALANCA` é nulo ou zero nas duas bases | medição |
| Só unidade usada por produto | a tabela é o catálogo SI de fábrica | 70 linhas, 3 usadas em cada base |
| IBGE só com 7 dígitos | MANACAPURU tem 8 (`13026013`) nas duas | listagem de `CIDADE` |
| Produto inativo migra com `ativo = '0'` | o operador enxerga a situação no LC em vez de perder o cadastro | 174 de 818 na SQL Server; na Firebird todos ativos |
| Para pessoa física, `INSCRICAO_ESTADUAL` é o **RG** | é como o sistema usa a coluna | 339 dos 340 clientes da Firebird |

## Portão

| verificação | resultado |
|---|---|
| `build.bat` | verde |
| `run-tests.bat` | 614 ok, **0 falhas**, 15 pulados (Docker). `NsGestorRegrasTest` 11/11 |
| os 25 smokes | 25/25 |
| `tools/validar_colunas.ps1` | 48 linhas — a baseline conhecida, nenhuma do NS GESTOR |
| `npx tsc --noEmit` / `npx next build` | limpo / 21/21 |
| os 4 `.mjs` do portal | exit 0 nos quatro |

## Pendências e bloqueios

- **Migrações feitas com a versão errada precisam ser refeitas.** Qualquer job de
  `lsinsgestor` rodado entre a primeira publicação e a correção (ambas em 28/10/2026) tem
  os recebíveis pendurados nas pessoas erradas. Os totais estão certos, então só a
  conferência nome a nome mostra.
- **Produtos sem preço de venda**: 84 de 116 na Firebird e 151 de 818 na SQL Server. Foi
  conferido que o preço não está em nenhuma coluna da origem (`VALOR_ATACADO`,
  `VALOR_MINIMO_VENDA`, `PRECO_PRODUTO` — todas zeradas). Não é perda da migração.
- **Produto sem fornecedor cai no fornecedor 1** do LC: 12 na base SQL Server. Não é
  decisão deste pacote — o `AjusteGeralStep`, compartilhado, faz
  `SET id_fornecedor = 1 WHERE id_fornecedor IS NULL` (o mesmo que faz com `id_ncm`).
- **A base SQL Server não tem nenhum título a receber em aberto** (as 11.341 parcelas estão
  pagas). Se o cliente afirmar que tem, o dado está fora desta base.
- A base SQL Server traz 6 parcelas de **tipo `C`**, sem significado conhecido. Não entram,
  porque o filtro é por igualdade a `R` ou `P`.
- O telefone `(  )     -    ` de quem não tem telefone vem do `AjusteGeralStep`
  compartilhado, não deste pacote.

## PRÓXIMA AÇÃO EXATA

Nenhuma pendente. Em outra base de NS GESTOR, **não** reintroduzir a ponte: conferir pela
view `VW_LST_CONTAS_RECEBER` e pela nota fiscal, como está registrado acima.

## Último ponto seguro

Ver `git log`; `9bec584` foi a entrega com o defeito da ponte, corrigida no commit seguinte.
