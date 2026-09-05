# Gabarito — Mastersys

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `mastersys` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MASTERSYS` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 26.313 |
| `ncm` | 10.601 |
| `cest` | 1.128 |
| `fabricante` | 241 |
| `categoria` | 73 |
| `unidade` | 44 |
| `cst` | 23 |
| `grupotributacao` | 4 |
| `ajusteestoque` | 3 |
| `estoquesaldo` | 3 |
| `estoque` | 3 |
| **TOTAL** | **38.436** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 26.313 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 26313 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 26313 (100%) | '000001' · '000002' · '000006' |
| `nome` | 26313 (100%) | 'PE DE MULEQUE' · 'PRODUTO/SERVICO - ( FORA )' · 'GELO EM CUBO 2KG' |
| `id_grupotributacao` | 26313 (100%) | 3 · 4 · 2 |
| `id_categoria` | 26313 (100%) | 1 · 44 · 45 |
| `id_cfop` | 26313 (100%) | 289 · 355 |
| `id_cst` | 26313 (100%) | 15 · 22 · 14 |
| `id_ncm` | 26313 (100%) | 280 · 309 · 740 |
| `id_cest` | 26313 (100%) | 1 · 206 · 188 |
| `id_fabricante` | 26313 (100%) | 1 |
| `id_fornecedor` | 26313 (100%) | 1 |
| `id_unidade` | 26313 (100%) | 1 · 9 · 37 |
| `id_subcategoria` | 26313 (100%) | 1 |
| `id_empresa` | 26313 (100%) | 1 |
| `pode_desconto` | 26313 (100%) | 'S' |
| `pode_fracionado` | 26313 (100%) | 'N' |
| `pode_balanca` | 26313 (100%) | 'N' · 'S' |
| `pode_lote` | 26313 (100%) | 'N' |
| `pode_comissao` | 26313 (100%) | 'S' |
| `pode_lerpeso` | 26313 (100%) | 'N' |
| `pode_atualizarncm` | 26313 (100%) | 'S' |
| `datahora_cadastro` | 26313 (100%) | '2024-04-10 13:28:34' · '2020-10-04 13:28:11' · '2020-10-05 13:28:11' |
| `datahora_alteracao` | 26313 (100%) | '2024-04-10 13:28:37' · '2024-04-10 13:46:08' |
| `preco_venda` | 26313 (100%) | 1.250 · 2.000 · 7.000 |
| `qtd_embalagem` | 26313 (100%) | 1.000 |
| `tipo_produto` | 26313 (100%) | 'PRODUTO' |
| `ativo` | 26313 (100%) | '1' |
| `observacoes` | 26313 (100%) | '\nPRODUTO DE MIGRACAO: 2024-04-10 13:32:33' |
| `rms_med` | 26313 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 26313 (100%) | 'S' |
| `trib_pissaida` | 26313 (100%) | '07' |
| `trib_cofinssaida` | 26313 (100%) | '07' |
| `trib_genero` | 26310 (100%) | '20' · '21' · '67' |
| `preco_compra` | 22962 (87%) | 0.750 · 1.000 · 4.000 |
| `valor_compra` | 22962 (87%) | 0.750 · 1.000 · 4.000 |
| `preco_custo` | 22962 (87%) | 0.750 · 1.000 · 4.000 |
| `codigo_barras` | 22742 (86%) | '7898911278426' · '7891150051966' · '7891150051973' |
| `margem_lucro` | 20480 (78%) | 66.670 · 100.000 · 75.000 |
| `referencia` | 3579 (14%) | '002' · '6' · '67891075043253' |
| `trib_icmsaliqsaida` | 83 (0%) | 17.000 |
| `preco_promocao` | 80 (0%) | 7.500 · 6.990 · 5.990 |
| `estoque` | 3 (0%) | 2.000 · 1.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |
| `estoque_minimo` | 1 (0%) | 10.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`
 _(+31)_

### `ncm` — 10.601 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10601 (100%) | 1 · 2 · 3 |
| `codigo` | 10601 (100%) | '00000000' · '01029000' · '02005200' |
| `ativo` | 10601 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 19.000 · 7.000 · 21.000 |
| `vigenciainicio` | 10458 (99%) | '2023-11-20' |
| `vigenciafim` | 10458 (99%) | '2024-01-31' |
| `chave` | 10458 (99%) | '2A4940' |
| `versao` | 10458 (99%) | '23.2.F' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 14.830 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 15.450 · 18.690 |
| `descricao` | 9576 (90%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.128 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1128 (100%) | 1 · 2 · 3 |
| `cest` | 1128 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1128 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1128 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `fabricante` — 241 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 241 (100%) | 1 · 2 · 3 |
| `nome` | 241 (100%) | 'PADRAO' · 'SANTENO' · '3F' |
| `datahora_alteracao` | 241 (100%) | '2024-01-11 16:18:27' · '2024-04-10 13:17:31' |
| `ativo` | 241 (100%) | '1' |

### `categoria` — 73 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 73 (100%) | 1 · 2 · 3 |
| `nome` | 73 (100%) | 'PADRAO' · 'ABRACADEIRAS' · 'ACABAMENTO' |
| `pode_gourmet` | 73 (100%) | 'SIM' |
| `datahora_alteracao` | 73 (100%) | '2024-01-11 16:18:27' · '2024-04-10 13:14:36' |
| `ativo` | 73 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `descricao` | 44 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 44 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 44 (100%) | '2024-01-11 16:18:27' · '2024-04-10 13:27:04' |
| `ativo` | 44 (100%) | '1' |
| `nome` | 21 (48%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

_Sempre vazias:_ `icms`

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 4 (100%) | 'PA' |
| `id_estado` | 4 (100%) | 14 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 15 · 22 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' |
| `cofins_saida` | 4 (100%) | '07' |
| `datahora_alteracao` | 4 (100%) | '2024-01-11 16:18:27' · '2024-04-10 13:33:55' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '22' · '20' · '21' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (25%) | '53' |
| `ipi_codigo_enquadramento` | 1 (25%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `ajusteestoque` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3 (100%) | 1 |
| `id_localestoque` | 3 (100%) | 1 |
| `id_produto` | 3 (100%) | 113711 · 118130 · 118161 |
| `id_usuario` | 3 (100%) | 1 |
| `estoque_desejado` | 3 (100%) | 2.000 · 1.000 |
| `diferenca` | 3 (100%) | 2.000 · 1.000 |
| `data_hora` | 3 (100%) | '2024-04-10 13:33:13' |
| `obs` | 3 (100%) | 'MIGRACAO' |
| `status` | 3 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3 (100%) | 1 |
| `id_produto` | 3 (100%) | 113711 · 118130 · 118161 |
| `id_localestoque` | 3 (100%) | 1 |
| `quantidade` | 3 (100%) | 2.000 · 1.000 |
| `datahora_alteracao` | 3 (100%) | '2024-04-10 13:33:13' |

### `estoque` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3 (100%) | 1 |
| `id_localestoque` | 3 (100%) | 1 |
| `id_controle` | 3 (100%) | 1 · 2 · 3 |
| `id_produto` | 3 (100%) | 113711 · 118130 · 118161 |
| `quantidade` | 3 (100%) | 2.000 · 1.000 |
| `data_hora` | 3 (100%) | '2024-04-10 13:33:13' |
| `operacao` | 3 (100%) | 'E' |
| `tipo` | 3 (100%) | 'AE' |
| `descricao_tipo` | 3 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

