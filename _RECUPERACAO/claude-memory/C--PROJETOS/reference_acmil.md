---
name: reference-acmil
description: "Sistema ACMIL (Firebird 2.5, tabelas TB_*, ERP/PDV fiscal): mapeamento, EXCLUIDO='*', NBM→ncm, CEST direto, escopo cadastros"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 98d713c8-5c54-436a-bbdc-669655d0649e
  modified: 2026-07-21T20:39:59.992Z
---

Sistema **ACMIL** adicionado ao worker-java (Migrador Web) via /orquestrador-migracao em 2026-07-21.
Origem: **Firebird 2.5** (ODS 11), backup `.fbk` (~53MB) restaurado com gbak bundled → `.fdb` (~88MB).
ERP/PDV fiscal completo (599 tabelas `TB_*`, PK composta `CODEMP+COD`, empresa única `CODEMP=1`, charset Cp1252).

**Pacote:** `syspdv/acmil/` (isolado) — `MigracaoAcmil` + steps: Ncm, Cest, Unidade, Fabricante, Categoria, Fornecedor, Produto, Cliente, + `AcmilCidadeResolver`. Usa os steps de ajuste COMPARTILHADOS (`syspdv.step.AjustePosMigracaoStep/AjusteGeralStep/GrupoTributacaoStep`). Molde estrutural = **HIPER** (gêmeo de escopo: cadastros sem receber/pagar); dialeto Firebird = GFIL. Wire-up: `FabricaMigracao` case "acmil" + portal `page.tsx` (grupo firebird, `.FDB/.FBK`).

**Escopo:** PRODUTO (+unidade/grupo-subgrupo/ncm/cest/ean/fornecedor-do-produto), CLIENTE, FORNECEDOR. **SEM receber/pagar** (existem TB_MOVRECEBER/TB_DOCTOS_PAGAR mas não foram pedidos).

**Pegadinhas críticas (verificadas no banco real):**
- **Soft-delete `EXCLUIDO` = `*` (asterisco)** significa excluído; NULL=ativo. Filtrar `COALESCE(EXCLUIDO,'')<>'*'`. NÃO é 'S'/'N'.
- **NBM** (char12) = NCM COM PONTOS (`0811.90.00`) ou lixo (`.  .`); tirar não-dígitos, só vira ncm se 8 díg. Ler como texto (não comparar coluna texto com número no WHERE — CAST FB).
- **CEST** (varchar7) direto na TB_PRODUTO (`1708900`); pode ser null/vazio.
- **QTESTOQUE** (estoque) pode ser negativo (52 produtos) → migrar valor real; custos zeram negativo.
- **CODEAN** (TB_PRODUTOEAN) é bigint → String sem decimais; ignorar EAN <8 díg. (lixo tipo `2`).
- CPF/CNPJ/CGC/CEP mascarados → `extrairNumeros`. Fornecedor doc = coluna `CGC`.
- Cliente COD=1 = "CONSUMIDOR FINAL" → pular (ver [[feedback_consumidor_final]]).
- **Categoria em 2 níveis:** `TB_GRUPO` → `categoria`; `TB_SUBGRUPO` → `subcategoria` (id_categoria via `CODGRU`). Produto seta `id_categoria` E `id_subcategoria` a partir de `CODSUB` (subgrupo→grupo). Steps: AcmilCategoriaStep (grupos) + AcmilSubcategoriaStep (subgrupos). Fornecedor do produto via `TB_PRODUTO_FORNECEDOR`.
- **`produto.codigo` = `CODPLU`** quando existir (>0), senão `COD`. Mas o `COD` continua sendo a chave dos lookups de EAN (`TB_PRODUTOEAN.CODPROD`) e fornecedor (`TB_PRODUTO_FORNECEDOR.CODPROD`). (91 produtos têm PLU; 222 usam COD.)
- Coluna destino real é `produto.origem_produto` (não "origem_mercadoria"); `ncm.descricao`/`cest.descricao`/`fornecedor.obs` são `longtext` (sem fit).

**Volumes ativos:** 313 produtos, 6 clientes (−1 consumidor final), 15 fornecedores, 8 grupos/12 subgrupos/21 unidades, 295 EANs válidos.

**Status (2026-07-21):** build limpo + `validar_colunas.ps1` 0 erros novos + validação de regras por revisão OK. **Pendente:** teste real ponta-a-ponta (Camada 2 / run com o `.fdb`) — não há runner headless. `.fdb` de teste: `C:\Users\ruanl\Downloads\ACMIL.fdb`.

Liga com [[skill_migrador]], [[feedback_isolamento_sistemas]], [[reference_hiper]], [[reference_tributacao_regime]], [[reference_banco_novo_schema]], [[project_migrador_web]].

**Balança e o código interno (05/10/2026, commit `040be20`)** — medido no BKPACMIL de 1.440
produtos:

- `CODPLU` é **INTEGER** (1..139 em 41 produtos, nulo nos outros 1.399): vai para `codigo` e já
  sai limpo, sem zeros à esquerda. Ler com `getInt` direto mascarava o nulo como 0 —
  usar `getIntObj`.
- **`PESOVARIAVEL_SIAC` veio `'N'` em todos** neste backup, embora seja o campo "peso variável"
  da tela do ACMIL. Por isso a marcação de balança usa três sinais, qualquer um bastando:
  `PESOVARIAVEL_SIAC = 'S'`, `CODPLU > 0` ou **unidade de peso** (84 em QUILOGRAMA) → 124
  produtos com `pode_balanca`/`pode_fracionado`.
- O **"poluído com 000000 na frente"** é o código interno que o ACMIL gera no lugar do EAN de
  fábrica: `prefixo + 0 + código do produto(4) + peso(6) + dígito` — o produto 1228 tem
  `1012280000005` e `2012280000005`. **Só é descartado no produto de balança** (lá a balança
  remonta o número com o peso a cada pesagem); nos demais fica, porque é o que a loja imprime
  na etiqueta. A conferência é contra o código do produto, não por "começa com 1 ou 2".
- Restaurar o `.fbk` para conferir: o `gbak` embutido precisa de servidor — subir o
  `fbserver.exe` do `FIREBIRD/Firebird-2.5.9.manual` e restaurar via `localhost:<caminho>`.

**Restaurar .fbk no worker (05/10/2026, commit `42f9071`)** — "gbak falhou com código 1" no
portal, antes de abrir o log da migração, era isto: o worker procurava o executável só em
`FIREBIRD/<versao>/bin/`, e **o único pacote com esse layout é o Firebird 2.5** (do 3 em diante
o `gbak.exe` fica na raiz da pasta). Como o 2.5 traz apenas a `fbclient.dll`, sem um `fbserver`
no ar ele morre com `unavailable database`. A busca passou a olhar raiz e `bin/`, e a lista
ganhou o `Firebird-3.0.14.manual`, que é o empacotado — agora cai no gbak 5.0.4, que restaura
embedded. Para conferir à mão: o mesmo comando com o gbak 2.5 dá exit 1 e com o 3/4/5 dá exit 0.


---

**Financeiro (13/10/2026, commit `9eb9e00`)** — receber e pagar entraram, e em dois pontos o pacote **não segue o script manual**, porque o script contraria o próprio ACMIL:

- **`TB_MOVRECEBER` é um extrato, não uma lista de títulos.** `DEBCRE='D'` é o que o cliente deve, `'C'` é o que ele pagou, e `SALDO` é o que sobrou daquele débito. Em aberto = `DEBCRE='D' AND SALDO>0 AND CANCELADO='N' AND COALESCE(EXCLUIDO,'')<>'*'`. O script traz `especie='PD'`, que pega **4 de 54 linhas** (R$ 1.535 de R$ 53.515): a `ESPECIE` é texto livre digitado pelo operador — no banco de referência vem '1' (28x), 'NF' (17x), 'PD' (4x), '12', '16', '08', 'LM' para linhas todas da mesma natureza. Não filtre por ela.
- **`VI_DOCTOS_PAGAR_PENDENTES` é a definição de pendente**: `EXCLUIDO IS NULL AND DTBAIXA IS NULL AND VLRBAIXA >= 0` → 158 documentos, **R$ 403.648,81**, exatamente o "Total Geral" do `.rpf` que o cliente imprimiu. O `numlote is not null` do script derruba 28 documentos e R$ 147.067,21 — o lote é o agrupamento de pagamento, não a condição de o título existir.

**Parcela: agrupe por `NUMAGRUP`, nunca por `NUMDOC`.** O número do documento se repete para o mesmo cliente (o CODCLI 60 tem duas vendas com NUMDOC `0000000001`: uma em 2x quitada e uma à vista em aberto), e agrupar por ele faz a venda à vista sair como "1/2". O `NUMAGRUP` está preenchido nas 54 linhas em aberto e agrupa a venda certa.

O `AcmilClienteStep` passou a publicar `mapaClienteAcmil` (COD → cliente.id). Os 2 títulos do CONSUMIDOR FINAL (R$ 95 cada) ficam de fora pelo padrão do LC — ver [[feedback-consumidor-final]] —, então o resultado real é **52 títulos / R$ 53.325,00** no receber e **158 / R$ 403.648,81** no pagar.

Um `.rpf` é relatório impresso do Report Builder: dá para ler os totais direto, decodificando o arquivo como latin1 e procurando "Total Geral". Foi o gabarito do a pagar.

Para abrir o `.FDB` do cliente sem brigar com o worker, ver [[reference-firebird-server-privado]].
