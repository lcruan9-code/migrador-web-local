# Gabarito — Lions Software

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `lionssoftware` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\LIONS SOFTWARE` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS SISTEMA.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.593 |
| `cest` | 1.250 |
| `produto` | 154 |
| `unidade` | 36 |
| `cst` | 23 |
| `grupotributacao` | 2 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **12.061** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.593 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10593 (100%) | 1 · 2 · 3 |
| `codigo` | 10593 (100%) | '00000000' · '04011010' · '04022130' |
| `aliquota_nacional` | 10593 (100%) | 4.2000 · 13.4500 · 7.8500 |
| `aliquota_internacional` | 10593 (100%) | 6.2000 · 24.2400 · 23.6900 |
| `aliquota_estadual` | 10593 (100%) | 0.0000 · 12.0000 · 17.5000 |
| `aliquota_municipal` | 10593 (100%) | 0.0000 |
| `vigenciainicio` | 10593 (100%) | '2024-09-20' |
| `vigenciafim` | 10593 (100%) | '2024-10-31' |
| `chave` | 10593 (100%) | 'AB35A7' |
| `versao` | 10593 (100%) | '24.2.C' |
| `ativo` | 10593 (100%) | '1' |
| `descricao` | 10580 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aÃ§o; esponjas para limpeza, polimento |

### `produto` — 154 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 154 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 154 (100%) | '1' · '2' · '3' |
| `nome` | 154 (100%) | 'FARINHA DE TRIGO DONA BENTA SEM FERMETO 1KG' · 'ÃLEO DE SOJA CONCÃRDIA 900ML' · 'ACUCAR DOCE DIA 2KG' |
| `id_grupotributacao` | 154 (100%) | 2 |
| `id_categoria` | 154 (100%) | 1 |
| `id_cfop` | 154 (100%) | 289 |
| `id_cst` | 154 (100%) | 15 |
| `id_ncm` | 154 (100%) | 8 · 10 · 11 |
| `id_cest` | 154 (100%) | 1 |
| `id_fabricante` | 154 (100%) | 1 |
| `id_fornecedor` | 154 (100%) | 1 |
| `id_unidade` | 154 (100%) | 1 |
| `id_subcategoria` | 154 (100%) | 1 |
| `id_empresa` | 154 (100%) | 1 |
| `pode_desconto` | 154 (100%) | 'S' |
| `pode_fracionado` | 154 (100%) | 'N' · 'S' |
| `pode_balanca` | 154 (100%) | 'N' · 'S' |
| `pode_lote` | 154 (100%) | 'N' |
| `pode_comissao` | 154 (100%) | 'S' |
| `pode_lerpeso` | 154 (100%) | 'N' |
| `pode_atualizarncm` | 154 (100%) | 'S' |
| `datahora_cadastro` | 154 (100%) | '2024-11-16 16:56:06' · '2024-11-18 16:56:06' · '2024-11-19 16:56:06' |
| `datahora_alteracao` | 154 (100%) | '2024-12-30 16:57:04' · '2024-12-30 17:02:24' · '2024-12-30 17:02:52' |
| `preco_compra` | 154 (100%) | 0.0000 · 6.4900 · 4.3300 |
| `valor_compra` | 154 (100%) | 0.0000 · 6.4900 · 4.3300 |
| `preco_custo` | 154 (100%) | 0.0000 · 6.4900 · 4.3300 |
| `custo_medio` | 154 (100%) | 0.0000 |
| `preco_venda` | 154 (100%) | 4.9900 · 8.4900 · 6.9900 |
| `margem_ideal` | 154 (100%) | 0.0000 |
| `margem_lucro` | 154 (100%) | 0.0000 · 23.1100 · 38.3400 |
| `desconto_max` | 154 (100%) | 0.0000 |
| `preco_venda2` | 154 (100%) | 0.0000 |
| `margem_lucro2` | 154 (100%) | 0.0000 |
| `qtd_minimapv2` | 154 (100%) | 0.0000 |
| `desconto_max2` | 154 (100%) | 0.0000 |
| `preco_venda3` | 154 (100%) | 0.0000 |
| `margem_lucro3` | 154 (100%) | 0.0000 |
| `qtd_minimapv3` | 154 (100%) | 0.0000 |
| `desconto_max3` | 154 (100%) | 0.0000 |
| `preco_venda4` | 154 (100%) | 0.0000 |
| `margem_lucro4` | 154 (100%) | 0.0000 |
| `qtd_minimapv4` | 154 (100%) | 0.0000 |
| `desconto_max4` | 154 (100%) | 0.0000 |
| `preco_antigo` | 154 (100%) | 0.0000 |
| `valor_frete` | 154 (100%) | 0.0000 |
| `ipi` | 154 (100%) | 0.0000 |
| `preco_promocao` | 154 (100%) | 0.0000 |
| `comissao` | 154 (100%) | 0.0000 |
| `comissao_valor` | 154 (100%) | 0.0000 |
| `fidelidade_pontos` | 154 (100%) | 0.0000 |
| `estoque` | 154 (100%) | 0.0000 · 5.0000 · 14.0000 |
| `estoque_minimo` | 154 (100%) | 1.0000 |
| `estoque_max` | 154 (100%) | 0.0000 |
| `estoque_tara` | 154 (100%) | 0.0000 |
| `qtd_embalagem` | 154 (100%) | 1.0000 |
| `peso_bruto` | 154 (100%) | 1.0000 · 0.0000 · 5.0000 |
| `peso_liquido` | 154 (100%) | 0.0000 |
| `tipo_produto` | 154 (100%) | 'PRODUTO' |
| `ativo` | 154 (100%) | '1' |
| `observacoes` | 154 (100%) | '\nPRODUTO DE MIGRACAO: 2024-12-30 16:57:04' |
| `rms_med` | 154 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 154 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 154 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 154 (100%) | 0.0000 |
| `comb_valorpartida` | 154 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 154 (100%) | 0.0000 |
| `med_podeatualizar` | 154 (100%) | 'S' |
| `med_precovendafpop` | 154 (100%) | 0.0000 |
| `med_margemfpop` | 154 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 154 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 154 (100%) | 0.0000 |
| `med_apresentacaofpop` | 154 (100%) | 0.0000 |
| `trib_issaliqsaida` | 154 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 154 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 154 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 154 (100%) | 0.0000 |
| `trib_ipisaida` | 154 (100%) | '53' |
| `trib_ipialiqsaida` | 154 (100%) | 0.0000 |
| `trib_pissaida` | 154 (100%) | '07' |
| `trib_pisaliqsaida` | 154 (100%) | 0.0000 |
| `trib_cofinssaida` | 154 (100%) | '07' |
| `trib_cofinsaliqsaida` | 154 (100%) | 0.0000 |
| `trib_genero` | 154 (100%) | '11' · '15' · '17' |
| `codigo_barras` | 150 (97%) | '7896005202074' · '7898247780075' · '7896984700028' |
| `tipo_med` | 2 (1%) | ' ' |
| `tabela_med` | 2 (1%) | ' ' |
| `linha_med` | 2 (1%) | ' ' |
| `portaria_med` | 2 (1%) | ' ' |
| `med_classeterapeutica` | 2 (1%) | ' ' |
| `med_unidademedida` | 2 (1%) | ' ' |
| `med_usoprolongado` | 2 (1%) | ' ' |
| `referencia` | 1 (1%) | '630941227169' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'RO' |
| `id_estado` | 2 (100%) | 14 · 22 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cest` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 15 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `icms_saida_aliquota` | 2 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 2 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 2 (100%) | 0.0000 |
| `icms_pode_desonerado` | 2 (100%) | 'NAO' |
| `pis_saida` | 2 (100%) | '07' |
| `pis_saida_aliquota` | 2 (100%) | 0.0000 |
| `cofins_saida` | 2 (100%) | '07' |
| `cofins_saida_aliquota` | 2 (100%) | 0.0000 |
| `ipi_cst` | 2 (100%) | '53' |
| `ipi_aliquota` | 2 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 2 (100%) | '999' |
| `preco_cmv` | 2 (100%) | 0.0000 |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2024-12-30 16:58:03' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |
| `icms_desonerado_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 1 (50%) | 0.0000 |
| `icms_st_aliquota` | 1 (50%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 1 (50%) | 0.0000 |
| `icms_isencao_aliquota` | 1 (50%) | 0.0000 |
| `icms_iva` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `comissao` | 1 (100%) | 0.0000 |
| `pode_gourmet` | 1 (100%) | 'SIM' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | '1' |

