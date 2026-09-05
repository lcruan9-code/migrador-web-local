# Gabarito — DSA Software

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `dsasoftware` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DSA SOFTWARE` |
| Script de mapeamento | `2 - SCRIPT RECENTE.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 13.281 |
| `ncm` | 10.527 |
| `cest` | 1.167 |
| `grupotributacao` | 939 |
| `ajusteestoque` | 362 |
| `estoquesaldo` | 362 |
| `estoque` | 362 |
| `fabricante` | 353 |
| `unidade` | 37 |
| `categoria` | 28 |
| `cst` | 23 |
| `fornecedor` | 15 |
| `subcategoria` | 1 |
| **TOTAL** | **27.457** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 13.281 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13281 (100%) | 100000 · 100001 · 100002 |
| `nome` | 13281 (100%) | 'PX CAVALINHA KG' · 'PX PALOMBETA KG' · 'PX SARDINHA KG' |
| `descricao` | 13281 (100%) | 'PX CAVALINHA KG' · 'PX PALOMBETA KG' · 'PX SARDINHA KG' |
| `id_grupotributacao` | 13281 (100%) | 48 · 50 · 47 |
| `id_categoria` | 13281 (100%) | 2 · 16 · 4 |
| `id_cfop` | 13281 (100%) | 289 · 355 |
| `id_cst` | 13281 (100%) | 15 · 22 |
| `id_ncm` | 13281 (100%) | 31 · 33 · 30 |
| `id_cest` | 13281 (100%) | 1 · 233 · 4 |
| `id_fabricante` | 13281 (100%) | 40 · 141 · 15 |
| `id_fornecedor` | 13281 (100%) | 1 |
| `id_unidade` | 13281 (100%) | 9 · 1 · 37 |
| `id_subcategoria` | 13281 (100%) | 1 |
| `id_empresa` | 13281 (100%) | 1 |
| `pode_desconto` | 13281 (100%) | 'S' |
| `pode_fracionado` | 13281 (100%) | 'S' · 'N' |
| `pode_balanca` | 13281 (100%) | 'S' · 'N' |
| `pode_lote` | 13281 (100%) | 'N' |
| `pode_comissao` | 13281 (100%) | 'S' |
| `pode_lerpeso` | 13281 (100%) | 'N' |
| `pode_atualizarncm` | 13281 (100%) | 'S' |
| `pode_producao_propria` | 13281 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 13281 (100%) | '2026-04-14 17:11:32' |
| `datahora_alteracao` | 13281 (100%) | '2026-04-14 17:11:34' · '2026-04-14 17:15:01' |
| `preco_compra` | 13281 (100%) | 9.9500 · 6.9900 · 100.0000 |
| `valor_compra` | 13281 (100%) | 9.9500 · 6.9900 · 100.0000 |
| `preco_custo` | 13281 (100%) | 9.9500 · 6.9900 · 100.0000 |
| `custo_medio` | 13281 (100%) | 0.0000 |
| `preco_pmc` | 13281 (100%) | 0.0000 |
| `preco_venda` | 13281 (100%) | 10.9900 · 10.7900 · 11.9900 |
| `margem_ideal` | 13281 (100%) | 0.0000 |
| `margem_lucro` | 13281 (100%) | 10.4500 · 54.3600 · 0.0000 |
| `desconto_max` | 13281 (100%) | 0.0000 |
| `preco_venda2` | 13281 (100%) | 0.0000 · 1.5500 · 3.7500 |
| `margem_lucro2` | 13281 (100%) | 0.0000 · 14.8100 · 28.8700 |
| `qtd_minimapv2` | 13281 (100%) | 0.0000 |
| `desconto_max2` | 13281 (100%) | 0.0000 |
| `preco_venda3` | 13281 (100%) | 0.0000 |
| `margem_lucro3` | 13281 (100%) | 0.0000 |
| `qtd_minimapv3` | 13281 (100%) | 0.0000 |
| `desconto_max3` | 13281 (100%) | 0.0000 |
| `preco_venda4` | 13281 (100%) | 0.0000 |
| `margem_lucro4` | 13281 (100%) | 0.0000 |
| `qtd_minimapv4` | 13281 (100%) | 0.0000 |
| `desconto_max4` | 13281 (100%) | 0.0000 |
| `preco_antigo` | 13281 (100%) | 0.0000 |
| `valor_frete` | 13281 (100%) | 0.0000 |
| `ipi` | 13281 (100%) | 0.0000 |
| `preco_promocao` | 13281 (100%) | 0.0000 |
| `comissao` | 13281 (100%) | 0.0000 |
| `comissao_valor` | 13281 (100%) | 0.0000 |
| `fidelidade_pontos` | 13281 (100%) | 0.0000 |
| `estoque` | 13281 (100%) | 0.0000 · 12.0000 · 16.0000 |
| `estoque_minimo` | 13281 (100%) | 0.0000 · 1.0000 · 2.0000 |
| `estoque_max` | 13281 (100%) | 0.0000 |
| `estoque_tara` | 13281 (100%) | 0.0000 |
| `qtd_embalagem` | 13281 (100%) | 1.0000 |
| `peso_bruto` | 13281 (100%) | 0.0000 |
| `peso_liquido` | 13281 (100%) | 0.0000 |
| `tipo_produto` | 13281 (100%) | 'PRODUTO' |
| `ativo` | 13281 (100%) | '1' |
| `observacoes` | 13281 (100%) | '\nPRODUTO DE MIGRACAO: 2026-04-14 17:14:07' |
| `rms_med` | 13281 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 13281 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 13281 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 13281 (100%) | 0.0000 |
| `comb_valorpartida` | 13281 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 13281 (100%) | 0.0000 |
| `med_podeatualizar` | 13281 (100%) | 'S' |
| `med_precovendafpop` | 13281 (100%) | 0.0000 |
| `med_margemfpop` | 13281 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 13281 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 13281 (100%) | 0.0000 |
| `med_apresentacaofpop` | 13281 (100%) | 0.0000 |
| `trib_issaliqsaida` | 13281 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 13281 (100%) | 0.0000 · 17.0000 |
| `trib_icmsaliqredbasecalcsaida` | 13281 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 13281 (100%) | 0.0000 |
| `trib_ipialiqsaida` | 13281 (100%) | 0.0000 |
| `trib_pissaida` | 13281 (100%) | '07' |
| `trib_pisaliqsaida` | 13281 (100%) | 0.0000 |
| `trib_cofinssaida` | 13281 (100%) | '07' |
| `trib_cofinsaliqsaida` | 13281 (100%) | 0.0000 |
| `trib_genero` | 13281 (100%) | '03' · '02' · '16' |
| `trib_fatorunidade` | 13281 (100%) | 0.0000 |
| `codigo_barras` | 13258 (100%) | '00025' · '1465' · '404' |
| `referencia` | 10686 (80%) | '2' · '3' · '4' |
| `trib_ipisaida` | 9783 (74%) | '53' · '00' |
| `codigo` | 173 (1%) | '00025' · '1465' · '404' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.527 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10527 (100%) | 1 · 2 · 3 |
| `codigo` | 10527 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 10527 (100%) | 13.4500 · 0.0000 · 14.3300 |
| `aliquota_internacional` | 10527 (100%) | 15.4500 · 16.4200 · 17.7600 |
| `aliquota_estadual` | 10527 (100%) | 20.0000 · 0.0000 · 19.0000 |
| `aliquota_municipal` | 10527 (100%) | 0.0000 |
| `ativo` | 10527 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 9952 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'ASININOS' · 'BOVINOS REPRODUTORES,DE RACA PURA,PRENHE OU COM CRIA AO PE' |
| `ex` | 483 (5%) | '01' · '03' · '02' |

### `cest` — 1.167 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1167 (100%) | 1 · 2 · 3 |
| `cest` | 1167 (100%) | '0000000' · ' 170920' · '0000001' |
| `ncm` | 1111 (95%) | '00000000' · '40169300' · '853530' |
| `descricao` | 1111 (95%) | 'PADRAO' · 'Juntas, gaxetas e outros elementos com funaao semelhante de · 'Interruptores e seccionadores e comutadores' |

### `grupotributacao` — 939 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 939 (100%) | 1 · 2 · 3 |
| `nome` | 939 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 939 (100%) | 'PA' · 'AL' |
| `id_estado` | 939 (100%) | 14 · 4 |
| `id_ncm` | 939 (100%) | 1 · 2 · 3 |
| `id_cest` | 939 (100%) | 1 · 90 · 26 |
| `id_cst` | 939 (100%) | 14 · 15 · 22 |
| `id_cfop` | 939 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 939 (100%) | 414 |
| `id_cfop_devolucao` | 939 (100%) | 23 |
| `id_cfop_transferencia` | 939 (100%) | 311 |
| `ncm` | 939 (100%) | '00000000' · '01012100' · '01012900' |
| `icms_saida_aliquota` | 939 (100%) | 0.0000 · 17.0000 |
| `icms_saida_aliquota_red_base_calc` | 939 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 939 (100%) | 0.0000 |
| `icms_pode_desonerado` | 939 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 939 (100%) | 0.0000 |
| `pis_saida` | 939 (100%) | '07' |
| `pis_saida_aliquota` | 939 (100%) | 0.0000 |
| `cofins_saida` | 939 (100%) | '07' |
| `cofins_saida_aliquota` | 939 (100%) | 0.0000 |
| `ipi_aliquota` | 939 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 939 (100%) | '999' |
| `preco_cmv` | 939 (100%) | 0.0000 |
| `datahora_alteracao` | 939 (100%) | '2025-10-06 08:30:33' · '2026-04-14 17:14:40' |
| `ativo` | 939 (100%) | '1' |
| `genero` | 938 (100%) | '00' · '01' · '02' |
| `icms_difererimento_aliquota` | 938 (100%) | 0.0000 |
| `ipi_cst` | 545 (58%) | '53' · '00' |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `ajusteestoque` — 362 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 362 (100%) | 1 · 2 · 3 |
| `id_empresa` | 362 (100%) | 1 |
| `id_localestoque` | 362 (100%) | 1 |
| `id_naturezaoperacao` | 362 (100%) | 13 |
| `id_produto` | 362 (100%) | 100075 · 100093 · 100119 |
| `id_usuario` | 362 (100%) | 1 |
| `estoque_desejado` | 362 (100%) | 12.0000 · 16.0000 · 1.0000 |
| `estoque_antigo` | 362 (100%) | 0.0000 |
| `diferenca` | 362 (100%) | 12.0000 · 16.0000 · 1.0000 |
| `data_hora` | 362 (100%) | '2026-04-14 17:14:09' |
| `obs` | 362 (100%) | 'MIGRACAO' |
| `status` | 362 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 362 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 362 (100%) | 1 · 2 · 3 |
| `id_empresa` | 362 (100%) | 1 |
| `id_produto` | 362 (100%) | 100075 · 100093 · 100119 |
| `id_localestoque` | 362 (100%) | 1 |
| `quantidade` | 362 (100%) | 12.0000 · 16.0000 · 1.0000 |
| `datahora_alteracao` | 362 (100%) | '2026-04-14 17:14:09' |

### `estoque` — 362 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 362 (100%) | 1 · 2 · 3 |
| `id_empresa` | 362 (100%) | 1 |
| `id_localestoque` | 362 (100%) | 1 |
| `id_naturezaoperacao` | 362 (100%) | 13 |
| `id_controle` | 362 (100%) | 1 · 2 · 3 |
| `id_produto` | 362 (100%) | 100075 · 100093 · 100119 |
| `quantidade` | 362 (100%) | 12.0000 · 16.0000 · 1.0000 |
| `data_hora` | 362 (100%) | '2026-04-14 17:14:09' |
| `operacao` | 362 (100%) | 'E' |
| `tipo` | 362 (100%) | 'AE' |
| `descricao_tipo` | 362 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 362 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fabricante` — 353 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 353 (100%) | 1 · 2 · 3 |
| `nome` | 353 (100%) | 'PADRAO' · 'FRUTAS' · '17 ERVAS' |
| `datahora_alteracao` | 353 (100%) | '2025-10-06 08:30:33' · '2026-04-14 17:08:24' |
| `ativo` | 353 (100%) | '1' |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 37 (100%) | '2025-10-06 08:30:33' · '2026-04-14 16:49:58' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 21 (57%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 28 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 28 (100%) | 1 · 2 · 3 |
| `nome` | 28 (100%) | 'PADRAO' · 'ACOUGUE' · 'ALIMENTO' |
| `comissao` | 28 (100%) | 0.0000 |
| `datahora_alteracao` | 28 (100%) | '2025-10-06 08:30:33' · '2026-04-14 16:48:54' |
| `ativo` | 28 (100%) | 1 |
| `pode_gourmet` | 1 (4%) | 'SIM' |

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

### `fornecedor` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15 (100%) | 1 |
| `id_estado` | 15 (100%) | 14 · 4 |
| `id_cidade` | 15 (100%) | 184 · 1730 · 1686 |
| `tipo` | 15 (100%) | 'J' |
| `tipo_fornecedor` | 15 (100%) | 'SEL' · 'Outros' |
| `nome` | 15 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'VERDES MARES' |
| `razao_social` | 15 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'VERDES MARES DISTRIBUIDORA LTDA.' |
| `cnpj_cpf` | 15 (100%) | '00.000.000/0000-00' · '02.865.831/0001-51' · '12.363.594/0001-84' |
| `bairro` | 15 (100%) | 'SEM BAIRRO' · 'ANTARES' · 'CANAA' |
| `fone` | 15 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 15 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 15 (100%) | '1' |
| `ie` | 13 (87%) | '240953207' · '240552210' · '242177034' |
| `endereco` | 13 (87%) | 'LOTEAMENTO CASA FORTE QD D' · 'R JEQUIA' · 'V SECUNDARIA 3' |
| `cep` | 13 (87%) | '57048150' · '57080080' · '57081586' |
| `obs` | 13 (87%) | 'TELEFONE: 8221221500\nCELULAR: \nFAX: ' · 'TELEFONE: 8232413065\nCELULAR: \nFAX: ' · 'TELEFONE: 8233771543\nCELULAR: \nFAX: ' |
| `codigo` | 13 (87%) | 5 · 6 · 8 |
| `numero` | 12 (80%) | '5423' · '101' · '185' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

