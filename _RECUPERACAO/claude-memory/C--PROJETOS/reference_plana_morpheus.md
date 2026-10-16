---
name: reference_plana_morpheus
description: Sistema Plana Sistemas - Morpheus (Firebird .GDB): tributação pela tabela TRIBUTACAO, receber sem filtro de loja, pagar que o script não migrava
metadata:
  type: reference
---

Sistema **Plana Sistemas - Morpheus** (`planasistemasmorpheus`, apelido `plana`) — origem
**Firebird**, entregue como **`.GDB`** (o portal passou a aceitar essa extensão). Pacote
`br.com.lcsistemas.syspdv.plana`, em produção desde 05/10/2026 (commit `242081e`).

Medido no `DADOS.GDB` do cliente (9.478 itens):

- **Tributação**: o item aponta para `TRIBUTACAO` por `ITE_TRIBUTACAO`, e o `TRI_CSTUFPJ` passa
  pela cascata do script → CSOSN: `0→102, 10→201, 20→102, 40→300, 60→500`, código de 4 dígitos
  pelos três últimos (`0400→400`). Isso no SIMPLES (CST tabela 'B'); no NORMAL vai para a 'A'.
  Ver [[reference_tributacao_regime]].
- **`RECEBER` não filtra loja.** O script fixa `loja = 1` e os **62 títulos em aberto deste
  cliente estão todos na loja 99** — do jeito do script, o contas a receber chegaria vazio. Em
  aberto é `SITUACAO IN ('A','P')` e saldo `VALOR - VALORPAG > 0`.
- **`PAGAR` passou a ser migrado**: o script cria a ligação com o fornecedor e para aí. São 2
  títulos em aberto (R$ 41,96) contra 3.237 quitados.
- `GRUPO` (categoria) **vazia** e nenhum item com grupo → produto sem categoria.
- `ESTOQUE`: **nenhuma das 10.543 linhas tem saldo positivo** (lojas 1 e 99). O estoque entra
  como está e o ajuste final zera os negativos.
- Unidade é texto em `ITEM.UM` (22 siglas; 10 novas no LC). NCM em `ITEM.ITEM_CF` (5.976 de
  8 dígitos), CEST em `ITEM.ITE_CEST` (2.171).
- Ligações por **código em texto**: `ITEM.FORNECEDOR → FORNECEDOR.CODIGO` e
  `RECEBER.CLIENTE → CLIENTE.CODIGO` (que vai para `numero_cartao`).

Números de uma migração completa: 9.478 produtos (8.973 com código de barras, 5.898 com
fornecedor), 68 clientes, 38 fornecedores, 62 títulos a receber (R$ 5.386,19, 25 clientes),
2 a pagar. Zero erros.
