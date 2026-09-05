# Gabarito — RCA Farma

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `rcafarma` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\RCAFARMA` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - SCRIPT 2.txt` |
| Script de mapeamento | `LicenseKey.txt` |
| Script de mapeamento | `OBS.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 45.024 |
| `ajusteestoque` | 5.177 |
| `estoquesaldo` | 5.177 |
| `estoque` | 5.177 |
| `cest` | 1.208 |
| `grupotributacao` | 1.130 |
| `fabricante` | 837 |
| `ncm` | 475 |
| `unidade` | 45 |
| `cst` | 23 |
| `categoria` | 16 |
| `subcategoria` | 3 |
| **TOTAL** | **64.292** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 45.024 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45024 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 45024 (100%) | '1' · '2' · '3' |
| `nome` | 45024 (100%) | 'TRANSPORTE DE FICHA' · 'BENZIFLEX LIS 125+5 MG CPR C/15..' · 'COMBIRON SUSP 120 ML' |
| `descricao` | 45024 (100%) | 'GERAL' · 'CLONIXINATO DE LISINA+CLORIDRATO DE CICLOBENZAPRINA' · 'GLICINATO FERRICO+ASSOCIACOES' |
| `id_grupotributacao` | 45024 (100%) | 395 · 429 · 519 |
| `id_categoria` | 45024 (100%) | 10 · 16 · 15 |
| `id_cfop` | 45024 (100%) | 355 · 289 |
| `id_cst` | 45024 (100%) | 22 · 15 · 20 |
| `id_ncm` | 45024 (100%) | 201 · 216 · 246 |
| `id_cest` | 45024 (100%) | 35 · 32 · 31 |
| `id_fabricante` | 45024 (100%) | 2 · 244 · 8 |
| `id_fornecedor` | 45024 (100%) | 1 |
| `id_unidade` | 45024 (100%) | 1 · 23 · 4 |
| `id_subcategoria` | 45024 (100%) | 2 · 3 |
| `id_empresa` | 45024 (100%) | 1 |
| `pode_desconto` | 45024 (100%) | 'S' |
| `pode_fracionado` | 45024 (100%) | 'N' |
| `pode_balanca` | 45024 (100%) | 'N' |
| `pode_lote` | 45024 (100%) | 'N' |
| `pode_comissao` | 45024 (100%) | 'S' |
| `pode_lerpeso` | 45024 (100%) | 'N' |
| `pode_atualizarncm` | 45024 (100%) | 'S' |
| `pode_producao_propria` | 45024 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 45024 (100%) | '2011-12-30 14:13:44' · '2012-01-20 14:13:44' · '2012-01-27 14:13:44' |
| `datahora_alteracao` | 45024 (100%) | '2026-01-08 14:26:27' · '2026-01-08 14:40:53' |
| `preco_compra` | 45024 (100%) | 0.0700 · 16.1400 · 13.6200 |
| `valor_compra` | 45024 (100%) | 0.0700 · 16.1400 · 13.6200 |
| `preco_custo` | 45024 (100%) | 0.0700 · 16.9800 · 13.0800 |
| `custo_medio` | 45024 (100%) | 0.0700 · 16.9800 · 13.6500 |
| `preco_pmc` | 45024 (100%) | 0.1400 · 35.2200 · 18.1300 |
| `preco_venda` | 45024 (100%) | 0.1400 · 34.9900 · 18.1300 |
| `margem_ideal` | 45024 (100%) | 0.0000 |
| `margem_lucro` | 45024 (100%) | 100.0000 · 106.0700 · 38.6100 |
| `desconto_max` | 45024 (100%) | 0.0000 |
| `preco_venda2` | 45024 (100%) | 0.0000 |
| `margem_lucro2` | 45024 (100%) | 0.0000 |
| `qtd_minimapv2` | 45024 (100%) | 0.0000 |
| `desconto_max2` | 45024 (100%) | 0.0000 |
| `preco_venda3` | 45024 (100%) | 0.0000 |
| `margem_lucro3` | 45024 (100%) | 0.0000 |
| `qtd_minimapv3` | 45024 (100%) | 0.0000 |
| `desconto_max3` | 45024 (100%) | 0.0000 |
| `preco_venda4` | 45024 (100%) | 0.0000 · 1.0000 |
| `margem_lucro4` | 45024 (100%) | 0.0000 |
| `qtd_minimapv4` | 45024 (100%) | 0.0000 |
| `desconto_max4` | 45024 (100%) | 0.0000 |
| `preco_antigo` | 45024 (100%) | 0.0000 |
| `valor_frete` | 45024 (100%) | 0.0000 |
| `ipi` | 45024 (100%) | 0.0000 |
| `preco_promocao` | 45024 (100%) | 0.0000 |
| `comissao` | 45024 (100%) | 0.0000 · 3.0000 · 5.0000 |
| `comissao_valor` | 45024 (100%) | 0.0000 |
| `fidelidade_pontos` | 45024 (100%) | 0.0000 |
| `estoque` | 45024 (100%) | 0.0000 · 2.0000 · 1.0000 |
| `estoque_minimo` | 45024 (100%) | 0.0000 |
| `estoque_max` | 45024 (100%) | 0.0000 |
| `estoque_tara` | 45024 (100%) | 0.0000 |
| `qtd_embalagem` | 45024 (100%) | 1.0000 |
| `peso_bruto` | 45024 (100%) | 0.0000 |
| `peso_liquido` | 45024 (100%) | 0.0000 |
| `tipo_produto` | 45024 (100%) | 'PRODUTO' |
| `observacoes` | 45024 (100%) | '\nPRODUTO DE MIGRACAO: 2026-01-08 14:34:10' |
| `tipo_med` | 45024 (100%) | 'NEGATIVA' · 'POSITIVA' · 'NEUTRA' |
| `rms_med` | 45024 (100%) | ' .    .    .   - ' · '1.0235.1167.002-2' · '1.0573.0373.001-2' |
| `comb_percentualgaspetroleo` | 45024 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 45024 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 45024 (100%) | 0.0000 |
| `comb_valorpartida` | 45024 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 45024 (100%) | 0.0000 |
| `med_podeatualizar` | 45024 (100%) | 'S' |
| `med_precovendafpop` | 45024 (100%) | 0.0000 |
| `med_margemfpop` | 45024 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 45024 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 45024 (100%) | 0.0000 |
| `med_apresentacaofpop` | 45024 (100%) | 0.0000 |
| `trib_issaliqsaida` | 45024 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 45024 (100%) | 0.0000 · 18.0000 · 19.0000 |
| `trib_icmsaliqredbasecalcsaida` | 45024 (100%) | 0.0000 · 61.1100 · 1.0000 |
| `trib_icmsfcpaliq` | 45024 (100%) | 0.0000 |
| `trib_ipisaida` | 45024 (100%) | '53' · '52' · ' ' |
| `trib_ipialiqsaida` | 45024 (100%) | 0.0000 · 1.0000 |
| `trib_pissaida` | 45024 (100%) | '04' · '01' · '06' |
| `trib_pisaliqsaida` | 45024 (100%) | 0.0000 |
| `trib_cofinssaida` | 45024 (100%) | '04' · '01' · '06' |
| `trib_cofinsaliqsaida` | 45024 (100%) | 0.0000 |
| `trib_genero` | 45024 (100%) | '30' · '33' · '96' |
| `trib_fatorunidade` | 45024 (100%) | 0.0000 |
| `codigo_barras` | 44583 (99%) | '7896004753218' · '7896658007255' · '7896658000379' |
| `ativo` | 44556 (99%) | '1' |
| `referencia` | 1 (0%) | '7899640804061' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 5.177 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5177 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5177 (100%) | 1 |
| `id_localestoque` | 5177 (100%) | 1 |
| `id_naturezaoperacao` | 5177 (100%) | 13 |
| `id_produto` | 5177 (100%) | 100010 · 100017 · 100034 |
| `id_usuario` | 5177 (100%) | 1 |
| `estoque_desejado` | 5177 (100%) | 2.0000 · 1.0000 · 28.0000 |
| `estoque_antigo` | 5177 (100%) | 0.0000 |
| `diferenca` | 5177 (100%) | 2.0000 · 1.0000 · 28.0000 |
| `data_hora` | 5177 (100%) | '2026-01-08 14:34:17' |
| `obs` | 5177 (100%) | 'MIGRACAO' |
| `status` | 5177 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 5.177 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5177 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5177 (100%) | 1 |
| `id_produto` | 5177 (100%) | 100010 · 100017 · 100034 |
| `id_localestoque` | 5177 (100%) | 1 |
| `quantidade` | 5177 (100%) | 2.0000 · 1.0000 · 28.0000 |
| `datahora_alteracao` | 5177 (100%) | '2026-01-08 14:34:17' |

### `estoque` — 5.177 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5177 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5177 (100%) | 1 |
| `id_localestoque` | 5177 (100%) | 1 |
| `id_naturezaoperacao` | 5177 (100%) | 13 |
| `id_controle` | 5177 (100%) | 1 · 2 · 3 |
| `id_produto` | 5177 (100%) | 100010 · 100017 · 100034 |
| `quantidade` | 5177 (100%) | 2.0000 · 1.0000 · 28.0000 |
| `data_hora` | 5177 (100%) | '2026-01-08 14:34:17' |
| `operacao` | 5177 (100%) | 'E' |
| `tipo` | 5177 (100%) | 'AEC' |
| `descricao_tipo` | 5177 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 5177 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.208 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1208 (100%) | 1 · 2 · 3 |
| `cest` | 1208 (100%) | '0000000' · '0101600' · '0200400' |
| `ncm` | 1208 (100%) | '00000000' · '70091000' · '220720' |
| `descricao` | 1198 (99%) | 'PADRAO' · 'Espelhos retrovisores' · 'Cachaaa e aguardentes' |

### `grupotributacao` — 1.130 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1130 (100%) | 1 · 2 · 3 |
| `nome` | 1130 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 00000000 CST 102 ICMS 18.0000 RED BC ICMS 0.0000 FCP 0. |
| `uf` | 1130 (100%) | 'PA' · 'RJ' |
| `id_estado` | 1130 (100%) | 14 · 19 |
| `id_ncm` | 1130 (100%) | 1 · 2 · 3 |
| `id_cest` | 1130 (100%) | 1 · 121 · 97 |
| `id_cst` | 1130 (100%) | 14 · 15 · 22 |
| `id_cfop` | 1130 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 1130 (100%) | 414 |
| `id_cfop_devolucao` | 1130 (100%) | 23 |
| `id_cfop_transferencia` | 1130 (100%) | 311 |
| `ncm` | 1130 (100%) | '00000000' · '01011100' · '02021000' |
| `icms_saida_aliquota` | 1130 (100%) | 0.0000 · 18.0000 · 20.0000 |
| `icms_saida_aliquota_red_base_calc` | 1130 (100%) | 0.0000 · 61.1100 · 1.0000 |
| `icms_fcp_aliquota` | 1130 (100%) | 0.0000 |
| `icms_pode_desonerado` | 1130 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 1130 (100%) | 0.0000 |
| `pis_saida` | 1130 (100%) | '07' · '01' · '06' |
| `pis_saida_aliquota` | 1130 (100%) | 0.0000 |
| `cofins_saida` | 1130 (100%) | '07' · '01' · '06' |
| `cofins_saida_aliquota` | 1130 (100%) | 0.0000 |
| `ipi_cst` | 1130 (100%) | '53' · ' ' · '52' |
| `ipi_aliquota` | 1130 (100%) | 0.0000 · 1.0000 |
| `ipi_codigo_enquadramento` | 1130 (100%) | '999' |
| `preco_cmv` | 1130 (100%) | 0.0000 |
| `datahora_alteracao` | 1130 (100%) | '2025-10-06 08:30:33' · '2026-01-08 14:36:23' |
| `ativo` | 1130 (100%) | '1' |
| `genero` | 1129 (100%) | '00' · '90' · '40' |
| `icms_difererimento_aliquota` | 1129 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fabricante` — 837 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 837 (100%) | 1 · 2 · 3 |
| `nome` | 837 (100%) | 'PADRAO' · '3M DO BRASIL' · 'ABBOTT DO BRASIL' |
| `datahora_alteracao` | 837 (100%) | '2025-10-06 08:30:33' · '2026-01-08 11:14:32' |
| `ativo` | 837 (100%) | '1' |

### `ncm` — 475 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 475 (100%) | 1 · 2 · 3 |
| `codigo` | 475 (100%) | '00000000' · '01011100' · '02021000' |
| `aliquota_nacional` | 475 (100%) | 0.0000 |
| `aliquota_internacional` | 475 (100%) | 0.0000 |
| `aliquota_estadual` | 475 (100%) | 0.0000 |
| `aliquota_municipal` | 475 (100%) | 0.0000 |
| `ativo` | 475 (100%) | '1' |
| `descricao` | 1 (0%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' |
| `vigenciainicio` | 1 (0%) | '2022-03-20' |
| `vigenciafim` | 1 (0%) | '2022-04-30' |

_Sempre vazias:_ `ex`, `chave`, `versao`

### `unidade` — 45 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45 (100%) | 1 · 2 · 3 |
| `descricao` | 45 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 45 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 45 (100%) | '2025-10-06 08:30:33' · '2026-01-08 11:22:52' |
| `ativo` | 45 (100%) | '1' |
| `nome` | 21 (47%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `pode_nfe` | 23 (100%) | 'SIM' · 'NAO' |
| `pode_cte` | 23 (100%) | 'NAO' · 'SIM' |
| `ativo` | 23 (100%) | '1' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `categoria` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `nome` | 16 (100%) | 'PADRAO' · 'ANT ETICO' · 'ANT GENERI' |
| `comissao` | 16 (100%) | 0.0000 |
| `pode_gourmet` | 16 (100%) | 'SIM' |
| `datahora_alteracao` | 16 (100%) | '2025-10-06 08:30:33' · '2026-01-08 11:23:11' |
| `ativo` | 16 (100%) | 1 |

### `subcategoria` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `id_categoria` | 3 (100%) | 1 |
| `nome` | 3 (100%) | 'PADRAO' · 'MEDICAMENTO' · 'PERFUMARIA' |
| `datahora_alteracao` | 3 (100%) | '2025-10-06 08:30:33' · '2026-01-08 11:23:27' |
| `ativo` | 3 (100%) | 1 |

