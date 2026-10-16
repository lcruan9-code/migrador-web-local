---
name: reference_alterdata
description: "Sistema ALTERDATA SHOP (PostgreSQL, 16 schemas, usar wshop) - mapeamento, o estoque que vive num razão diário e a lista de tabelas no restore"
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-10-16T14:42:11.142Z
---

Sistema **ALTERDATA SHOP** entrou no worker em 16/10/2026 (commit `8653d34`), pacote isolado
`br.com.lcsistemas.syspdv.alterdata`, prefixo `Ad`. Base de referência:
`ALTERDATA_SHOP_20261016_102813.backup`, PostgreSQL **9.6**, 511 MB.

**O banco é a empresa inteira: 16 schemas** (alterdata, ishop, spice, system, temp, wativo,
wcash, wcont, wdp, wfiscal, wguias, winss, wponto, **wshop**, wshop_backup_inventario, public).
O varejo é o `wshop` — e só ele tem **546 tabelas**. A migração lê 13.

Por isso `RegistroSistemas.Origem` ganhou um 4º campo opcional, `tabelas`: quando o sistema
declara a lista, o `GerenciadorPostgres` restaura só ela (`pg_restore -t`). **Pegadinha:** com
`-t` o pg_restore pula a entrada `CREATE SCHEMA` do archive e todo `COPY` morre com "schema não
existe" — por isso o gerenciador cria o schema antes quando há filtro. Sistema que não declara a
lista segue idêntico.

## Mapeamento (o que cada tabela é)

| origem | destino | observação |
|---|---|---|
| `produto` + `detalhe` | `produto` | cadastro de 2 níveis; **a grade mora no detalhe** (1 linha por combinação). A base de referência não tem grade: 933 produtos, 933 detalhes |
| `codigos` | `codigo_barras` | por tipo: `Chamada` (= `produto.cdchamada` = `detalhe.cdprincipal`), `EAN13`/`EAN8`/`EAN12`, `Personalizado`. Um produto do LC por barra, estoque só na primeira → 933 produtos viram **937 linhas**, 688 barras (6 delas o `AjusteGeralStep` tira por não serem GTIN válido) |
| `estoque` | `produto.estoque` | **razão diário**, não cadastro: saldo acumulado em `qtestoque` por dia e por empresa. Vale a linha mais recente (`DISTINCT ON (iddetalhe) ... ORDER BY dtreferencia DESC`) |
| `precos` | `preco_venda` | só quando `detalhe.vlprecovenda = 0` (4 de 6 casos na base) |
| `grupo` | `categoria` | 8; o produto aponta por `idgrupo` |
| `familia` | `subcategoria` | 2; **não pertence a grupo nenhum** (duas listas independentes) e quem aponta é o `detalhe.idfamilia` → tudo na categoria 1 |
| `unidade` | `unidade` | pela **sigla** (`dssigla`): UN, KG, G. A descrição vem com ponto ("KG.") e viraria unidade nova |
| `produto.cdipi` | `ncm` | NCM mora dentro do produto (130 distintos) |
| `produto.cest` | `cest` | idem (97) |
| `pessoas` | `cliente`/`fornecedor` | **os dois na mesma tabela**, pelo `sttipopessoa`: `C` cliente (75), `F` fornecedor (4), `U` usuário do sistema (2, não é cadastro do LC). `stpessoa` diz física/jurídica **por extenso** |
| `fluxo` | `receber`/`pagar` | **os dois na mesma tabela**, pelo `tptitulo` (`R`/`P`) |
| `natlanc` | — | natureza do lançamento; vira histórico quando `dshistorico` está vazio. Vazia na base |

## O estoque da base de referência é todo negativo

`detalhe.qtestoque` vem **zerada nas 933 linhas** — o saldo só existe no razão da `estoque`. E lá
os 757 itens com movimento estão **todos negativos**, nenhum positivo: é loja que vende sem nunca
ter dado entrada (só há `qtvenda`, nunca `qtcompra`/`qtentrada`). O `AjusteGeralStep` zera o
negativo no fim, então o cliente começa com tudo zerado e as tabelas `estoque`/`ajusteestoque` do
LC saem vazias. A `posicaoestoque` do ALTERDATA existe e está vazia — não adianta procurar lá.

## O financeiro está no banco, não só no Excel

O script do setor trazia receber/pagar de uma planilha exportada. As colunas daquela planilha são,
uma a uma, as da `fluxo`: "Título - Fornecedor/Cliente" = `nmtitulo`, "número" = `nrtitulo`,
"Emissão" = `dtemissao`, "Valor do título" = `vltitulo`, "Valor pago" = `vlpago`, "Exclusão" =
`dtexclusao`, "Natureza de lançamento" = `natlanc`. **Em aberto = sem `dtbaixa` e sem
`dtexclusao`.** Na base: 47.549 títulos, **129 em aberto** (128 a receber = R$ 18.176,60; 1 a
pagar = R$ 164,21), todos com pessoa de verdade no cadastro, nenhum balcão. Saldo =
`vltitulo − vlpago − vldesconto`.

## Tributação

A origem grava sempre **CSOSN** em `detalhe.cdsituacaooperacao` (102 em 918 produtos, mais 101,
400 e 900). No SIMPLES vale direto (tabela B); no NORMAL passa pelo de-para de
`AdUtil.cstNormalDoCsosn`: 101/102/201/202 → 00, 400 → 41, 500 → 60, 900 → 90. Ver
[[reference_tributacao_regime]].

Ver também [[reference_migrador_repo_ativo]], [[feedback_destino_e_h2]],
[[feedback_isolamento_sistemas]].
