# Gabarito — Invictos

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `invictos` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\INVICTOS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 11.486 |
| `ncm` | 10.491 |
| `unidade` | 36 |
| `grupotributacao` | 4 |
| **TOTAL** | **22.017** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 11.486 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11486 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 11486 (100%) | '000001' · '000002' · '000003' |
| `nome` | 11486 (100%) | 'DANONINHO 480G 15/UNI' · 'HAVAIANA 39/40' · 'TINTURA BRILHO E TON 67' |
| `id_grupotributacao` | 11486 (100%) | 4 · 3 · 2 |
| `id_categoria` | 11486 (100%) | 1 |
| `id_cfop` | 11486 (100%) | 289 |
| `id_cst` | 11486 (100%) | 17 · 14 · 13 |
| `id_ncm` | 11486 (100%) | 163 · 81 · 176 |
| `id_cest` | 11486 (100%) | 1 |
| `id_fabricante` | 11486 (100%) | 1 |
| `id_fornecedor` | 11486 (100%) | 1 |
| `id_unidade` | 11486 (100%) | 1 · 9 · 4 |
| `id_subcategoria` | 11486 (100%) | 1 |
| `id_empresa` | 11486 (100%) | 1 |
| `pode_desconto` | 11486 (100%) | 'S' |
| `pode_fracionado` | 11486 (100%) | 'N' · 'S' |
| `pode_balanca` | 11486 (100%) | 'N' · 'S' |
| `pode_lote` | 11486 (100%) | 'N' |
| `pode_comissao` | 11486 (100%) | 'S' |
| `pode_lerpeso` | 11486 (100%) | 'N' |
| `pode_atualizarncm` | 11486 (100%) | 'S' |
| `datahora_cadastro` | 11486 (100%) | '2022-04-13 10:08:01' · '2022-04-14 10:08:01' · '2022-04-15 10:08:01' |
| `datahora_alteracao` | 11486 (100%) | '2023-02-28 10:09:40' · '2023-02-28 10:14:56' · '2023-02-28 10:15:04' |
| `preco_venda` | 11486 (100%) | 11.490 · 20.000 · 9.990 |
| `qtd_embalagem` | 11486 (100%) | 1.000 |
| `tipo_produto` | 11486 (100%) | 'PRODUTO' |
| `ativo` | 11486 (100%) | '1' |
| `observacoes` | 11486 (100%) | '\nPRODUTO DE MIGRACAO: 2023-02-28 10:10:32' |
| `rms_med` | 11486 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 11486 (100%) | 'S' |
| `trib_pissaida` | 11486 (100%) | '99' |
| `trib_cofinssaida` | 11486 (100%) | '99' |
| `trib_genero` | 11486 (100%) | '22' · '17' · '02' |
| `codigo_barras` | 10879 (95%) | '7891025109907' · '7893249991115' · '7896000791665' |
| `preco_compra` | 3052 (27%) | 7.990 · 4.290 · 1.860 |
| `valor_compra` | 3052 (27%) | 7.990 · 4.290 · 1.860 |
| `preco_custo` | 3052 (27%) | 7.990 · 4.290 · 1.860 |
| `margem_lucro` | 2999 (26%) | 43.810 · 62.940 · 39.790 |
| `referencia` | 607 (5%) | '000015' · '19' · '449' |
| `estoque` | 39 (0%) | 13.640 · 15.000 · 4.000 |
| `trib_icmsaliqsaida` | 37 (0%) | 20.000 · 0.600 · 17.000 |
| `estoque_minimo` | 9 (0%) | 100.000 · 20.000 · 30.000 |
| `local` | 4 (0%) | '1704.90.20' · '1905.90.90' · '3809.91.90' |
| `tipo_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`
 _(+23)_

### `ncm` — 10.491 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10491 (100%) | 1 · 2 · 3 |
| `codigo` | 10491 (100%) | '00000000' · '01011100' · '02013000' |
| `ativo` | 10491 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 7.000 · 20.000 · 18.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 14.890 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 19.450 · 15.450 |
| `descricao` | 10180 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2022-04-20 10:31:31' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'RJ' |
| `id_estado` | 4 (100%) | 14 · 19 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 13 · 17 |
| `id_cfop` | 4 (100%) | 289 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '22' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

