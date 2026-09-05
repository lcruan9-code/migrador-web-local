# Gabarito — Databuilder

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `databuilder` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DATABUILDER` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - DATABUILDER.txt` |
| Script de mapeamento | `3 - AEC PNEUS.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 37.285 |
| `cest` | 1.250 |
| `fabricante` | 62 |
| `unidade` | 52 |
| `cliente` | 36 |
| `categoria` | 27 |
| `fornecedor` | 24 |
| `cst` | 23 |
| `subcategoria` | 4 |
| `grupotributacao` | 2 |
| `ncm` | 1 |
| **TOTAL** | **38.766** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 37.285 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37285 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 37285 (100%) | '13720' · '13952' · '11549' |
| `nome` | 37285 (100%) | 'LIXEIRA COM PEDAL 16L MULTBOX' · 'MACARRAO ESP.ESTRELA 500G' · 'GRAN BOX BX C ALCA' |
| `id_grupotributacao` | 37285 (100%) | 2 |
| `id_categoria` | 37285 (100%) | 1 · 2 · 5 |
| `id_cfop` | 37285 (100%) | 289 |
| `id_cst` | 37285 (100%) | 15 |
| `id_ncm` | 37285 (100%) | 1 |
| `id_cest` | 37285 (100%) | 1 |
| `id_fabricante` | 37285 (100%) | 1 · 41 · 54 |
| `id_fornecedor` | 37285 (100%) | 1 · 14 · 3 |
| `id_unidade` | 37285 (100%) | 1 · 47 · 27 |
| `id_subcategoria` | 37285 (100%) | 1 |
| `id_empresa` | 37285 (100%) | 1 |
| `pode_desconto` | 37285 (100%) | 'S' |
| `pode_fracionado` | 37285 (100%) | 'N' |
| `pode_lote` | 37285 (100%) | 'N' |
| `pode_comissao` | 37285 (100%) | 'S' |
| `pode_lerpeso` | 37285 (100%) | 'N' |
| `pode_atualizarncm` | 37285 (100%) | 'S' |
| `datahora_cadastro` | 37285 (100%) | '2025-03-27 08:54:32' |
| `datahora_alteracao` | 37285 (100%) | '2025-03-27 08:54:38' |
| `preco_compra` | 37285 (100%) | 0.0000 · 7.3000 · 2.6700 |
| `valor_compra` | 37285 (100%) | 0.0000 · 7.3000 · 2.6700 |
| `preco_custo` | 37285 (100%) | 0.0000 · 7.3000 · 2.6700 |
| `custo_medio` | 37285 (100%) | 0.0000 |
| `preco_venda` | 37285 (100%) | 0.0000 · 2.8000 · 37.0000 |
| `margem_ideal` | 37285 (100%) | 0.0000 |
| `margem_lucro` | 37285 (100%) | 0.0000 · 153.4200 · 31.0900 |
| `desconto_max` | 37285 (100%) | 0.0000 |
| `preco_venda2` | 37285 (100%) | 0.0000 · 21.5000 · 65.0000 |
| `margem_lucro2` | 37285 (100%) | 0.0000 · 750.0000 |
| `qtd_minimapv2` | 37285 (100%) | 0.0000 · 6.0000 · 12.0000 |
| `desconto_max2` | 37285 (100%) | 0.0000 |
| `preco_venda3` | 37285 (100%) | 0.0000 |
| `margem_lucro3` | 37285 (100%) | 0.0000 |
| `qtd_minimapv3` | 37285 (100%) | 0.0000 |
| `desconto_max3` | 37285 (100%) | 0.0000 |
| `preco_venda4` | 37285 (100%) | 0.0000 |
| `margem_lucro4` | 37285 (100%) | 0.0000 |
| `qtd_minimapv4` | 37285 (100%) | 0.0000 |
| `desconto_max4` | 37285 (100%) | 0.0000 |
| `preco_antigo` | 37285 (100%) | 0.0000 |
| `valor_frete` | 37285 (100%) | 0.0000 |
| `ipi` | 37285 (100%) | 0.0000 |
| `preco_promocao` | 37285 (100%) | 0.0000 · 10.0000 · 250.0000 |
| `comissao` | 37285 (100%) | 6.0000 · 0.0000 · 14.0000 |
| `comissao_valor` | 37285 (100%) | 0.0000 |
| `fidelidade_pontos` | 37285 (100%) | 0.0000 |
| `estoque` | 37285 (100%) | 0.0000 |
| `estoque_minimo` | 37285 (100%) | 0.0000 |
| `estoque_max` | 37285 (100%) | 0.0000 |
| `estoque_tara` | 37285 (100%) | 0.0000 |
| `qtd_embalagem` | 37285 (100%) | 1.0000 |
| `peso_bruto` | 37285 (100%) | 0.0000 |
| `peso_liquido` | 37285 (100%) | 0.0000 |
| `tipo_produto` | 37285 (100%) | 'PRODUTO' |
| `ativo` | 37285 (100%) | '1' |
| `observacoes` | 37285 (100%) | '\nPRODUTO DE MIGRACAO: 2025-03-27 09:02:17' |
| `rms_med` | 37285 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 37285 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 37285 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 37285 (100%) | 0.0000 |
| `comb_valorpartida` | 37285 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 37285 (100%) | 0.0000 |
| `med_podeatualizar` | 37285 (100%) | 'S' |
| `med_precovendafpop` | 37285 (100%) | 0.0000 |
| `med_margemfpop` | 37285 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 37285 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 37285 (100%) | 0.0000 |
| `med_apresentacaofpop` | 37285 (100%) | 0.0000 |
| `trib_issaliqsaida` | 37285 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 37285 (100%) | 0.0000 · 250.0000 · 54.0000 |
| `trib_icmsaliqredbasecalcsaida` | 37285 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 37285 (100%) | 0.0000 |
| `trib_ipisaida` | 37285 (100%) | '53' |
| `trib_ipialiqsaida` | 37285 (100%) | 0.0000 |
| `trib_pissaida` | 37285 (100%) | '07' |
| `trib_pisaliqsaida` | 37285 (100%) | 0.0000 |
| `trib_cofinssaida` | 37285 (100%) | '07' |
| `trib_cofinsaliqsaida` | 37285 (100%) | 0.0000 |
| `trib_genero` | 37285 (100%) | '00' |
| `codigo_barras` | 36108 (97%) | '7898071461225' · '7896264600338' · '7896042027708' |
| `pode_balanca` | 22430 (60%) | 'N' |
| `referencia` | 1177 (3%) | '0000000063281' · '0000000077822' · '0000000077976' |
| `id_unidadeatacado2` | 97 (0%) | 1 · 27 |
| `local` | 3 (0%) | '7894900940015' · '7896048705976' · '7890557699504' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `fabricante` — 62 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 62 (100%) | 1 · 2 · 3 |
| `nome` | 62 (100%) | 'PADRAO' · 'CADERSIL' · 'CARDESIL' |
| `datahora_alteracao` | 62 (100%) | '2024-12-09 15:45:21' · '2025-03-27 08:18:47' |
| `ativo` | 62 (100%) | '1' |

### `unidade` — 52 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 52 (100%) | 1 · 2 · 3 |
| `descricao` | 52 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 52 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 52 (100%) | '2024-12-09 15:45:21' · '2025-03-27 08:18:11' |
| `ativo` | 52 (100%) | '1' |
| `nome` | 21 (40%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 36 (100%) | '9' |
| `nome` | 36 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'BALCAO' |
| `numero` | 36 (100%) | 'SN' · '38' · '121' |
| `limite_credito` | 36 (100%) | 0.0000 · 1000.0000 · 200.0000 |
| `ativo` | 36 (100%) | '1' |
| `tipo` | 36 (100%) | 'F' · 'E' |
| `id_pais` | 36 (100%) | 34 · 78 |
| `id_estado` | 36 (100%) | 22 · 10 · 28 |
| `id_cidade` | 36 (100%) | 51 · 541 · 5565 |
| `id_estado2` | 36 (100%) | 22 · 10 · 28 |
| `id_cidade2` | 36 (100%) | 51 · 541 · 5565 |
| `id_empresa` | 36 (100%) | 1 |
| `renda_emp` | 36 (100%) | 0.0000 |
| `renda_conj` | 36 (100%) | 0.0000 |
| `data_cadastro` | 36 (100%) | '2019-09-25' · '2025-03-27' |
| `datahora_alteracao` | 36 (100%) | '2024-12-09 15:45:21' · '2025-03-27 08:54:21' |
| `poupanca` | 36 (100%) | 0.0000 |
| `pode_aprazo` | 36 (100%) | 'S' |
| `pode_cartacobranca` | 36 (100%) | 'S' |
| `tabela_preco` | 36 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 36 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 36 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 36 (100%) | '   .   .   -  ' |
| `avalista_fone` | 36 (100%) | '(  )    -    ' |
| `avalista_renda` | 36 (100%) | 0.0000 |
| `cpf_cnpj` | 35 (97%) | '00000000000' · '01' · '1' |
| `obs` | 34 (94%) | 'FONE: \nFAX: \nFONE-2: ' · 'FONE: (098)3651-1065/    -\nFAX: (   )    -\nFONE-2: (   )  · 'FONE: (098)8843-3406/    -\nFAX: (   )    -\nFONE-2: (   )  |
| `numero_cartao` | 34 (94%) | '00000' · '00001' · '00002' |
| `bairro` | 32 (89%) | 'CENTRO' · 'PARUA' · 'ZONA RURAL' |
| `apelido_adi` | 30 (83%) | 'RIBA' · 'VELHO SURDO' · 'VICENTE CUNHA' |
| `endereco` | 29 (81%) | 'R 13 MAIO' · 'RUA MARANHAO' · 'RUA DAS FLORES' |
| `cep` | 23 (64%) | '65368000' · '65272000' · '6527200' |
| `referencia` | 8 (22%) | 'CLIENTE D. EZI LACERDA' · 'CLIENTE D. EZI' · 'AO LADO RAIMUNDO PAIVA' |
| `sexo_adi` | 2 (6%) | ' ' |
| `estcivil_adi` | 2 (6%) | ' ' |
| `rg` | 1 (3%) | '11' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `razao_social`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `categoria` — 27 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 27 (100%) | 1 · 2 · 3 |
| `nome` | 27 (100%) | 'PADRAO' · 'ALIMENTOS' · 'ARTIGOS P/ RECEM NASCIDOS' |
| `comissao` | 27 (100%) | 0.0000 |
| `pode_gourmet` | 27 (100%) | 'SIM' |
| `datahora_alteracao` | 27 (100%) | '2024-12-09 15:45:21' · '2025-03-27 08:34:47' |
| `ativo` | 27 (100%) | 1 |

### `fornecedor` — 24 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 24 (100%) | 1 · 2 · 3 |
| `id_empresa` | 24 (100%) | 1 |
| `id_estado` | 24 (100%) | 14 · 10 · 9 |
| `id_cidade` | 24 (100%) | 184 · 541 · 552 |
| `tipo` | 24 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 24 (100%) | 'SEL' · 'Outros' |
| `nome` | 24 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ARMAZEN MATEUS' |
| `razao_social` | 24 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ARMAZEN MATEUS' |
| `fone` | 24 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 24 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 24 (100%) | '1' |
| `obs` | 22 (92%) | 'TELEFONE: (   )    -    /    -\nCELULAR: \nFAX: (   )    -' · 'TELEFONE: (099)3523-2659/3523-3959\nCELULAR: \nFAX: (99 )52 · 'TELEFONE: (098)3515-6300/    -\nCELULAR: \nFAX: (   )    -' |
| `bairro` | 10 (42%) | 'SEM BAIRRO' · 'COCO GRANDE' · 'NOSSA S.DA CONCEICAO' |
| `endereco` | 10 (42%) | 'ROD 010 KM 1350 -10' · 'ROD BR. 230 N. 1975' · 'RUA TR' |
| `cep` | 9 (38%) | '65909170' · '65660000' · '65300000' |
| `cnpj_cpf` | 3 (12%) | '00.000.000/0000-00' · '02.871.155/0001-29' |

_Sempre vazias:_ `id_planocontas`, `ie`, `numero`, `email_site`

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

### `subcategoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_categoria` | 4 (100%) | 1 |
| `nome` | 4 (100%) | 'PADRAO' · 'SHAMPOO' · 'CONDICIONADOR' |
| `datahora_alteracao` | 4 (100%) | '2024-12-09 15:45:21' · '2025-03-27 08:41:35' |
| `ativo` | 4 (100%) | 1 |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'MA' |
| `id_estado` | 2 (100%) | 14 · 10 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 15 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `icms_saida_aliquota` | 2 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 2 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 2 (100%) | 0.0000 |
| `pis_saida` | 2 (100%) | '07' |
| `pis_saida_aliquota` | 2 (100%) | 0.0000 |
| `cofins_saida` | 2 (100%) | '07' |
| `cofins_saida_aliquota` | 2 (100%) | 0.0000 |
| `ipi_aliquota` | 2 (100%) | 0.0000 |
| `preco_cmv` | 2 (100%) | 0.0000 |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-03-27 09:05:54' |
| `ativo` | 2 (100%) | '1' |
| `id_cest` | 1 (50%) | 1 |
| `icms_pode_desonerado` | 1 (50%) | 'NAO' |
| `ipi_cst` | 1 (50%) | '53' |
| `ipi_codigo_enquadramento` | 1 (50%) | '999' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |
| `icms_desonerado_aliquota` | 1 (50%) | 0.0000 |
| `icms_st_aliquota` | 1 (50%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 1 (50%) | 0.0000 |
| `icms_isencao_aliquota` | 1 (50%) | 0.0000 |
| `icms_iva` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `ncm` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `codigo` | 1 (100%) | '00000000' |
| `descricao` | 1 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' |
| `aliquota_nacional` | 1 (100%) | 0.0000 |
| `aliquota_internacional` | 1 (100%) | 0.0000 |
| `aliquota_estadual` | 1 (100%) | 0.0000 |
| `aliquota_municipal` | 1 (100%) | 0.0000 |
| `vigenciainicio` | 1 (100%) | '2022-03-20' |
| `vigenciafim` | 1 (100%) | '2022-04-30' |
| `ativo` | 1 (100%) | '1' |

_Sempre vazias:_ `ex`, `chave`, `versao`

