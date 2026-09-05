# Gabarito — Rensoftware

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `rensoftware` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\RENSOFTWARE` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 39.612 |
| `ncm` | 10.812 |
| `fabricante` | 3.186 |
| `cest` | 1.231 |
| `unidade` | 45 |
| `grupotributacao` | 4 |
| **TOTAL** | **54.890** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 39.612 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39612 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 39612 (100%) | '1' · '2' · '3' |
| `nome` | 39612 (100%) | 'CAPPUCCINO 3 CORACOES 140G DIET' · 'CAPPUCCINO 3 CORACOES 400G' · 'SHAMPOO DAVENE SNOOPY 220ML ALOE/CALENDULA' |
| `id_grupotributacao` | 39612 (100%) | 2 · 4 · 3 |
| `id_categoria` | 39612 (100%) | 1 |
| `id_cfop` | 39612 (100%) | 289 · 355 |
| `id_cst` | 39612 (100%) | 14 · 21 · 20 |
| `id_ncm` | 39612 (100%) | 1 · 235 · 412 |
| `id_cest` | 39612 (100%) | 1 · 137 · 86 |
| `id_fabricante` | 39612 (100%) | 30 · 201 · 1101 |
| `id_fornecedor` | 39612 (100%) | 1 |
| `id_unidade` | 39612 (100%) | 10 · 24 · 1 |
| `id_subcategoria` | 39612 (100%) | 1 |
| `id_empresa` | 39612 (100%) | 1 |
| `pode_desconto` | 39612 (100%) | 'S' |
| `pode_fracionado` | 39612 (100%) | 'N' · 'S' |
| `pode_balanca` | 39612 (100%) | 'N' |
| `pode_lote` | 39612 (100%) | 'N' |
| `pode_comissao` | 39612 (100%) | 'S' |
| `pode_lerpeso` | 39612 (100%) | 'N' |
| `pode_atualizarncm` | 39612 (100%) | 'S' |
| `datahora_cadastro` | 39612 (100%) | '2023-05-08 09:28:15' |
| `datahora_alteracao` | 39612 (100%) | '2023-05-08 09:28:18' · '2023-05-08 09:53:56' · '2023-05-08 09:53:43' |
| `qtd_embalagem` | 39612 (100%) | 1.000 |
| `tipo_produto` | 39612 (100%) | 'PRODUTO' |
| `observacoes` | 39612 (100%) | '\nPRODUTO DE MIGRACAO: 2023-05-08 09:30:54' |
| `rms_med` | 39612 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 39612 (100%) | 'S' |
| `trib_pissaida` | 39612 (100%) | '99' |
| `trib_cofinssaida` | 39612 (100%) | '99' |
| `trib_genero` | 39612 (100%) | '00' · '33' · '54' |
| `ativo` | 39499 (100%) | '1' |
| `preco_venda` | 38976 (98%) | 7.500 · 13.550 · 1.000 |
| `codigo_barras` | 36678 (93%) | '7896005800232' · '7896005800140' · '7891523485268' |
| `preco_compra` | 27770 (70%) | 6.580 · 9.540 · 0.750 |
| `valor_compra` | 27770 (70%) | 6.580 · 9.540 · 0.750 |
| `preco_custo` | 27770 (70%) | 6.580 · 9.540 · 0.750 |
| `margem_lucro` | 26464 (67%) | 13.980 · 42.030 · 33.330 |
| `estoque` | 3674 (9%) | 6.000 · 4491.000 · 40.000 |
| `referencia` | 2652 (7%) | '9591' · '90' · '872' |
| `preco_venda2` | 15 (0%) | 3.000 · 1.500 · 1.450 |
| `margem_lucro2` | 4 (0%) | 54.480 · 160.220 · 448.650 |
| `tipo_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`
 _(+24)_

### `ncm` — 10.812 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10812 (100%) | 1 · 2 · 3 |
| `codigo` | 10812 (100%) | '00000000' · '10039100' · '10059000' |
| `ativo` | 10812 (100%) | '1' |
| `vigenciainicio` | 10443 (97%) | '2022-11-20' |
| `vigenciafim` | 10443 (97%) | '2023-01-31' |
| `chave` | 10443 (97%) | 'BEA5CD' |
| `versao` | 10443 (97%) | '22.2.G' |
| `aliquota_estadual` | 10442 (97%) | 18.000 · 29.000 · 5.600 |
| `aliquota_nacional` | 10439 (97%) | 4.200 · 13.450 · 14.460 |
| `aliquota_internacional` | 10439 (97%) | 6.200 · 17.840 · 18.270 |
| `descricao` | 10049 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (4%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `fabricante` — 3.186 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3186 (100%) | 1 · 2 · 3 |
| `nome` | 3186 (100%) | 'PADRAO' · 'INTELBRAS' · 'LAILA' |
| `datahora_alteracao` | 3186 (100%) | '2022-04-20 10:31:31' · '2023-05-08 08:52:48' |
| `ativo` | 3186 (100%) | '1' |

### `cest` — 1.231 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1231 (100%) | 1 · 2 · 3 |
| `cest` | 1231 (100%) | '0000000' · '0100100' · '0100400' |
| `ncm` | 1231 (100%) | '00000000' · '38151210' · '39233000' |
| `descricao` | 1222 (99%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Reservatarios de aleo' |

### `unidade` — 45 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45 (100%) | 1 · 2 · 3 |
| `descricao` | 45 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 45 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 45 (100%) | '2022-04-20 10:31:31' · '2023-05-08 08:56:29' |
| `ativo` | 45 (100%) | '1' |
| `nome` | 21 (47%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 400  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'TO' |
| `id_estado` | 4 (100%) | 14 · 27 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 20 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '00' · '20' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

