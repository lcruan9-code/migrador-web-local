# SHOFICINA — estado

- **Objetivo:** mapear o **SHOFICINA** (oficina mecânica) no worker, conferindo o script do
  setor (`2 - SCRIPT.txt`), e publicar.
- **Origem:** **Microsoft Access** — `Dados.MDB`, 39,6 MB, extraído de
  `DADOS - ACCESS - SHOFICINA (1).zip` para `C:\tmp\shoficina-base\C_\SHARMAQ\SHOficina\`.
- **Chave no portal:** `shoficina` (já no catálogo, grupo `access`, status "mapeado",
  **11 migrações** feitas à mão, `faltando: []`).
- **Etapa atual:** implementado e provado contra a base real; falta commit e deploy do portal
- **Atualizado:** 2026-11-06

## A infra de Access já existe

`access/GerenciadorAccess.abrirComoH2(arquivo, schema, tabelas)` carrega as tabelas do
Access num **H2 em memória** (MODE=MySQL) sob o schema pedido — é o que o `bstsystem` usa
(`new Origem("access", "", "bst")`). Para o SHOFICINA o schema é **`shoficina`**, que é
justamente o nome que o script do setor usa. Ver [[reference_bst_access]] e
[[reference_supermarket]].

## Mapa do script do setor → tabelas da origem

| destino LC | origem | observação |
|---|---|---|
| `categoria` | `itens.grupo` | texto solto no produto |
| `subcategoria` | `itens.subgrupo` | script crava `id_categoria = 1` |
| `fabricante` | `itens.fabricante` | texto solto no produto |
| `unidade` | `itens.unidade` | script corrige 10 siglas-lixo à mão (ver abaixo) |
| `ncm` | `itens.nc_mercosul` | só os de 8 |
| `cest` | `itens.cest` | só os de 7 |
| `produto` | `itens` | inclui **`local`** → `produto.local` |
| `cliente` | `clientes` | cidade por **nome + UF** |
| `fornecedor` | `fornecedores` | idem |
| `receber` | `contas` com `tipo='R'` | |
| `pagar` | `contas` com `tipo='P'` | |

## O que o script já desmente ou complica

- **Só tem o ramo SIMPLES.** O script converte o CST com
  `if(c_cst=0,'102', 40→'300', 10→'201', 53→'102', 99→'900')` e junta **só em
  `tabela='B'`**. Não existe caminho para Regime Normal. O contrato §5 exige os dois —
  tem de ser construído. Ver [[reference_tributacao_regime]].
- **`c_cst_o` é lido e jogado fora.** O `SELECT` de conferência traz `c_cst_o, c_cst`
  lado a lado; o `_o` tem cara de **origem da mercadoria**, e nada no script o usa.
  Mesmo desperdício do OURO FARMA ([[reference_ourofarma_vsm]]) — medir antes de afirmar.
- **O filtro do RECEBER não é o saldo.** O script calcula `saldo = valor − (ecf_dinheiro +
  ecf_cheque + ecf_cartao + ecf_boleto)`, usa esse saldo para *analisar*, e aí filtra o
  `INSERT` por `ecf_dinheiro < valor AND ecf_cheque < valor AND ...` — condição diferente.
  Pior: grava `valor_original = valor`, **não o saldo**, então título com baixa parcial
  entra pelo valor cheio. No PAGAR ele usa `saldo > 0` (e também grava `valor`).
  **Medir a diferença entre os dois critérios antes de escolher.**
- **Cidade cravada.** `BRASILIA` / `DF` (ids 5564 / 7) como padrão, e o grupo de tributação
  sai com `'DF', 7` fixos. Isso é do cliente, não do sistema: no worker vem do portal.
- **Telefone na obs.** O script joga telefone/contato/celular na `obs` e põe o telefone
  fixo em **`fax`**. Contrato §5 manda campo próprio
  ([[feedback_telefones_campos_proprios]]).
- **O script ALTERA o schema do destino** (`alter table lc_sistemas.cliente modify column
  obs varchar(110)`, `rg varchar(50)`, `bairro varchar(60)`). Não se faz: o destino é
  contrato. Usar `fit()` ([[feedback_saneamento_tamanho_campo]]).
- **`fornecedor` com id explícito.** O script insere `id` na mão e remenda os códigos 1 e 2
  (que colidem com as 2 linhas de fábrica do LC) somando `max(codigo)`. No worker isso vira
  mapa em memória.
- **Preço 2 e 3 trocados de lugar:** `preco_venda2 ← preco_1` e
  `preco_venda3 ← preco_2` (zerado quando igual ao `venda`). Conferir se é intencional.
- **Código de barras:** `gtin`, senão `numero`; depois zera quando ficou igual ao `codigo`.

## Inventário medido da origem (06/11/2026)

114 tabelas, 144.231 linhas. As quatro que importam: `ITENS` **193**, `CLIENTES` **4.873**,
`FORNECEDORES` **213**, `CONTAS` **26.708**.

**O catálogo de produtos está vazio de preço.** `VENDA`, `PRECO_1` e `PRECO_2` são **zero
nos 193**; só `CUSTO` tem valor. `GRUPO`, `SUBGRUPO`, `FABRICANTE`, `LOCAL` e `CEST` vêm
vazios em 100%. Não há de onde tirar preço: `ITENS_NOTA.PRECO` tem valores mas sua chave
`COD_ITEM` é **zero em 4.460 das 4.476 linhas**, e `OS_PECAS.COD_PECA` é zero nas 677 — só
**9** dos 193 itens aparecem em alguma nota. É oficina que fatura serviço por OS.
**Decisão do Ruan (06/11): migrar assim mesmo, com aviso no log.**

**O que a origem tem de bom:** `NC_MERCOSUL` preenchido nos 193 com 8 dígitos (103
distintos), `C_CST` (20→130, 60→49, 400→6, 00→5, 10→2, 90→1) e `C_CST_O` (0→172, 2→18,
5→2, 4→1), que é a **origem da mercadoria** e o script descarta.

**`PAGO` é quem marca a baixa** — `'S'`/`'N'` em 100% das 26.708 linhas, batendo com
`DATA_PGTO`. Em aberto: **R 293 / R$ 67.020,66**, **P 106 / R$ 46.581,42**, F 36 /
R$ 63.020,99.

**`CONTAS.TIPO` tem três valores:** R 21.163, P 4.931 e **F 614** — este último é folha de
pagamento ("SALARIO OUT/26"), com favorecido que nem existe no cadastro.
**Decisão do Ruan: fica de fora**, como o script já fazia.

**A ponte do pagar é `COD_CLIENTE`**, não `COD_FORNECEDOR` (que é **zero nas 26.708
linhas**). Dos 106 em aberto, 106 casam com `FORNECEDORES.CODIGO`. O código é ambíguo: 4.563
títulos têm um código que existe nas duas tabelas — quem decide é o `TIPO`.

**Cidade:** 4.435 dos 4.873 clientes não têm cidade. Dos que têm, um único município aparece
em **15 grafias, 322 linhas**.

## Os dois defeitos do script, medidos

| | script do setor | o certo | diferença |
|---|---|---|---|
| **contas a pagar** | 4.931 / **R$ 1.913.775,61** | 106 / **R$ 46.581,42** | **R$ 1,87 mi de contas já pagas** |
| contas a receber | 338 / R$ 84.679,94 | 293 / R$ 67.020,66 | 41 títulos quitados entravam |
| **produtos com CST** | 13 de 193 | **193 de 193** | **180 sem tributação** |

No pagar, as cinco colunas `ECF_*` são nulas em **todos** os 4.931 títulos; o script as zera,
o saldo vira igual ao valor e `saldo > 0` fica verdadeiro para a tabela inteira.

Na tributação, o de-para do script cobre só 0/40/10/53/99 e junta apenas na tabela B — os
CST **20** (130 itens), **60** (49) e **90** (1) não viram CSOSN nenhum. E não existe ramo
para o Regime Normal.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | SUCESSO | 06/11/2026 |
| `run-tests.bat` | **738 testes, 0 falhas**; `ShoficinaRegrasTest` e `ShoficinaTributacaoTest` [OK] | 06/11/2026 |
| `validar_colunas.ps1` | **48 linhas** (a linha de base), 0 menções ao sistema novo | 06/11/2026 |
| `npx tsc --noEmit` / `npx next build` | OK | 06/11/2026 |
| os 3 `.mjs` do portal | OK | 06/11/2026 |
| **prova contra a base real** (Access → H2 modo MySQL) | tabela abaixo; **14 steps, 0 erros**, 14,3 s | 06/11/2026 |

### Origem × destino na prova real

| entidade | origem | destino | bate |
|---|---|---|---|
| produto | 193 | 193 | ✅ |
| cliente | 4.873 (−1 sem nome) | 4.872 | ✅ |
| fornecedor | 213 | 213 | ✅ |
| ncm | 103 distintos | 103 | ✅ |
| unidade | 11 siglas (9 já existiam) | 2 novas, 38 no total | ✅ |
| categoria / subcategoria / fabricante / cest | 0 (origem vazia) | 0 | ✅ esperado |
| **receber** | **293 / R$ 67.020,66** | **293 / R$ 67.020,66** | ✅ |
| **pagar** | **106 / R$ 46.581,42** | **106 / R$ 46.581,42** | ✅ |
| produtos sem CST | — | **0** | ✅ (eram 180 no script) |
| CSOSN no destino | — | 102→135, 500→49, 400→6, 201→2, 900→1 | ✅ soma 193 |
| CFOP 355 (ST) | 51 itens (CST 60 e 10) | 51 | ✅ |
| `origem_produto` | 0→172, 2→18, 5→2, 4→1 | idêntico | ✅ |
| cidade por nome+UF | — | **372 resolvidas**, 4.500 no padrão | ✅ |
| receber / pagar órfão | — | **0 / 0** | ✅ |
| produtos com preço zero | 193 | 193 + aviso no log | ✅ esperado |

## Pendências e bloqueios

- **O portal não sobe no push.** Sem `deploy/Publicar-Producao.ps1 -Forcar`, o `shoficina`
  continua com a tarja antiga na tela.
- **O catálogo de produtos entrega 193 itens a R$ 0,00.** O step avisa no log; o operador
  precisa falar com a revenda antes de entregar.
- **`CX6` e `UN1`** (4 itens) não foram normalizados para CX e UN — têm cara de erro de
  digitação, mas corrigir seria adivinhar.
- **Abreviação e erro de digitação de cidade** (`CONC. DO JACUIPE`, `CONCEIÃO`) caem no
  padrão do portal, de propósito.
- O tipo **F** (folha, 36 títulos / R$ 63.020,99) ficou fora por decisão do Ruan.

## PRÓXIMA AÇÃO EXATA

Nenhuma no código. Publicar o portal e pedir ao operador que repita a migração (a dele
falhou em 06/11 porque o worker ainda não conhecia o sistema). Os números a cobrar são os da
tabela acima — em especial **293 / R$ 67.020,66** no receber e **106 / R$ 46.581,42** no
pagar, que é onde o script errava por R$ 1,87 milhão.

## Último ponto seguro

Commit do mapeamento do SHOFICINA (ver `git log`).
