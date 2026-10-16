---
name: reference_hera
description: Sistema HERA Sistemas / Gestão Fácil (dump MySQL, schema hera): tabela "produotos", pessoas com bit cliente/fornecedor, tributação por aliquotas e as 3 lacunas do script do setor
metadata:
  type: reference
---

# HERA SISTEMAS / GESTÃO FÁCIL — dump MySQL (schema `hera`)

Chave no portal e no worker: **`herasistemas`** (o catálogo tinha também `gestofacilmesmodohera`, removido na promoção — o label do sistema implementado já cobre os dois nomes). Entrou no worker em 08/10/2026 (commit `f0d4b78`); antes era "mapeado", com 11 migrações feitas à mão.

**Origem.** Dump do **MySQL-Front** (cabeçalho `# Host: ... # Generator: MySQL-Front`), com **BOM** e **sem `CREATE DATABASE`/`USE`** — quem cria e nomeia o schema é o `GerenciadorMysqlDump` (o BOM ele já trata). Schema sempre `hera`. Um FK de `nfedetalhe` falha no restore e não atrapalha.

**Nomes que enganam:**
- a tabela de produto é **`produotos`** — com o "o" trocado de lugar, na origem e no script;
- cliente e fornecedor moram na **mesma `pessoas`**, separados por dois **`bit(1)`** (`cliente`, `fornecedor`); a mesma pessoa pode ser os dois. `rs.getString` num `bit` devolve o byte cru — ler com `getBoolean`;
- `inscricaoEstadual` é um campo só: IE quando há CNPJ, RG quando há CPF. Quem não tem documento nenhum não ganha nem um nem outro (só 30 das 334 pessoas têm CNPJ e 63 têm CPF). `registroGeral` existe e vem vazio.

**As 3 lacunas do script do setor** (corrigidas nos steps):
1. **`id_cst`/`id_cfop` não eram preenchidos.** O script só carimba os `trib_*` a partir de `aliquotas` e chama `NOVOGRUPOTRIB2`. Mas o `GrupoTributacaoStep` faz `INNER JOIN cst ON cst.id = p.id_cst` — sem `id_cst` a migração termina com **zero** grupo de tributação. O `aliquotas.icmsCST` (bem populado: 00, 60, 20, 40) vira `id_cst`/`id_cfop` ramificando pelo regime, como [[reference_tributacao_regime]] manda.
2. **`local`**: o script cria a coluna na origem e esquece o UPDATE. Vem de `setores.nome`.
3. **`codigo`**: ficava vazio. Recebe `codigoInterno` (891 valores distintos — é por ele que o operador procura).

**Tributação.** `produotos.idFiscal` → `aliquotas` (as 891 linhas apontam). De lá saem alíquotas, CSTs de PIS/COFINS/IPI, `icmsOrigem` e `percentualReducaoBC`. CST de PIS/COFINS sem valor vira `99`; de IPI, `53` (regra do script). `aliquotas` também tem `idCfopEstadual`/`idCfopInterEstadual`, ainda não usados.

**Contas.** Receber: `valorRestante > 0 AND dataCancelamento IS NULL`, e o valor do título é o **saldo**. Pagar: `dataPagamento IS NULL` (critério diferente, é o do script — e bate, porque nenhum pagar tem baixa parcial). `receber.parcela` é varchar(6) e a `observacao` da origem cabe lá: ela tem no máximo 3 caracteres e é literalmente "1/1". Ligações por `ID_CLIENTE`/`ID_FORNECEDOR` → `numero_cartao`/mapa do fornecedor.

**Endereço** por `pessoas.codigoMunicipio` (IBGE, preenchido nas 334) via `carregarMapaCidade`.

**Banco de referência (Distrib Donadi, out/2026):** 891 produtos (todos com NCM, CST, código, local, unidade e fornecedor; 717 com EAN; 42 inativos), 309 clientes, 26 fornecedores, 133 CESTs, 128 NCMs, 4 grupos (3 migram, `PADRAO` é genérico), 1 subgrupo (genérico — subcategoria sai vazia e isso não é erro), 104 contas a receber (R$ 35.026,50), 221 a pagar (R$ 213.886,53), 210 grupos de tributação. Tributação: `500/5405` em 478, `102/5102` em 409, `300/5102` em 4.

Relacionado: [[skill_migrador]] [[reference_tributacao_regime]] [[reference_sti3]] [[feedback_telefones_campos_proprios]] [[reference_catalogo_sistemas]]
