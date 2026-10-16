---
name: project_migrador_fila_testes
description: Sistemas que subiram para produção em set/2026 sem nunca ter rodado contra banco real pelo portal — e o número esperado de cada um
metadata:
  node_type: memory
  type: project
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-28T13:18:29.947Z
---

Entre 24 e 28/09/2026 entraram **oito sistemas novos + três correções** no migrador. Todos passaram pelo gate (build, testes, `validar_colunas`, tsc, next build) e foram medidos contra o banco do cliente com sonda, mas **nenhum rodou pelo portal com banco real até 28/09**. Esta é a fila de conferência — o log tem de bater com a coluna da direita. Ver [[project_migrador_web]], [[skill_migrador]].

| Sistema | Origem | Esperado no log |
|---|---|---|
| NAVI Vendas / PDV+ (`navivendas`) | SQLite `.db` | produto 856 · cliente 17 · fornecedor 0 · categoria 43 · subcategoria 241 · unidade 8 · NCM 134 · CEST 107 · receber 27 |
| JC Sistemas (`jcsistemas`) | SQL Server `.BAK` (banco `Agenda`) | produto 35.009 · cliente 224 · fornecedor 2 · categoria 39 · fabricante 47 · NCM 1.394 · CEST 39 · receber 57 (52 com valor) · **pagar 0** |
| Quicksys (`quicksys`) | dump MySQL | produto 171 · cliente 35 · fornecedor 5 · NCM 115 · CEST 53 · unidade 6 · **categoria/subcategoria/fabricante 0** (só "GERAL"; marca vazia) |
| Gestor PDV (`gestorpdv`) | SQLite `pdv.db` | produto 220 · cliente 107 · **receber 95 (R$ 18.070,72)** · categoria/unidade 0 |
| Sigecom Plus (`sigecomplus`) | PostgreSQL `.backup` | produto 166 · cliente 65 · fornecedor 0 · pagar 5 (R$ 1.435,32) · **receber 0** (as 2.376 vendas são à vista) |
| Link Pro — financeiro | PostgreSQL | receber 269 (R$ 20.298,15) · pagar 40 (R$ 32.199,95) — já batido contra o `Itens.xls` do cliente |
| VELO (`velosistemas`) | 3 planilhas | produto 10.307 · cliente 167 **+ 3 criados pelo receber** · receber 4.719 |
| ECO Centauro, SGF, PONTTI, SYS LOJA, FARMAX, NORTESYS | (set/2026, anteriores) | continuam sem teste real |

**Duas correções aguardando o log do cliente:**
- **E-TRADE / vrsystem — preço de venda** (commit `57d74b0`): vinha zerado porque o preço mora em `ProdutoPreco`, não em `Produto.Preco1`. Como não havia banco à mão, as colunas são **sondadas em execução** e a escolha vai para o log: `[VrSystemProdutoStep] precos de dbo.ProdutoPreco: produto=... venda=...`. **Peça essa linha**: se algum nome vier `null` ou a contagem de produtos com preço vier baixa, é só acrescentar o candidato certo na lista do `pick`.
- **Clip Pro — CSOSN** (commit `6a7595a`): passou a ler `p.CSOSN_CFE` com sondagem, caindo em `CSOSN` nas bases antigas.

**Pendência antiga que continua aberta:** `docs/MEMORIA_MIGRACAO.md` só recebeu a lição do NAVI (seção 11.10); JC, Quicksys, Gestor PDV, Sigecom Plus e o financeiro do Link Pro ainda não foram documentados lá.

- **SYSON PDV** (`sysonpdv`, dump MySQL, 30/09/2026): esperado 4.973 produtos (4.913 com código
  de barras), 693 clientes, 12 fornecedores, 155 categorias, 428 fabricantes, 2 unidades,
  **644 títulos a receber somando R$ 83.899,21** de 325 clientes. Ver [[reference_syson]].
