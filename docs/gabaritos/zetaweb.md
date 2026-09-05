# Gabarito — ZETA WEB

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `zetaweb` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ZETA WEB` |
| Script de mapeamento | `sxript.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 7.386 |
| `ajusteestoque` | 4.645 |
| `estoquesaldo` | 4.645 |
| `estoque` | 4.645 |
| `cest` | 1.250 |
| `ncm` | 85 |
| `fabricante` | 67 |
| `categoria` | 58 |
| `unidade` | 37 |
| `cst` | 23 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **22.844** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 7.386 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7386 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 7386 (100%) | '1' · '2' · '000003' |
| `nome` | 7386 (100%) | 'CADERNO PEQUENO JANDAIA' · 'BISC RECHE VITORIA DE CHOCOL' · 'BISC RECH VITORIA MORANGO' |
| `id_grupotributacao` | 7386 (100%) | 2 |
| `id_categoria` | 7386 (100%) | 1 · 4 · 27 |
| `id_cfop` | 7386 (100%) | 289 |
| `id_cst` | 7386 (100%) | 15 |
| `id_ncm` | 7386 (100%) | 1 · 74 · 19 |
| `id_cest` | 7386 (100%) | 1 |
| `id_fabricante` | 7386 (100%) | 1 · 65 · 9 |
| `id_fornecedor` | 7386 (100%) | 1 |
| `id_unidade` | 7386 (100%) | 1 · 44 · 9 |
| `id_subcategoria` | 7386 (100%) | 1 |
| `id_empresa` | 7386 (100%) | 1 |
| `pode_desconto` | 7386 (100%) | 'S' |
| `pode_fracionado` | 7386 (100%) | 'N' · 'S' |
| `pode_balanca` | 7386 (100%) | 'N' · 'S' |
| `pode_lote` | 7386 (100%) | 'N' |
| `pode_comissao` | 7386 (100%) | 'S' |
| `pode_lerpeso` | 7386 (100%) | 'N' |
| `pode_atualizarncm` | 7386 (100%) | 'S' |
| `datahora_cadastro` | 7386 (100%) | '2022-12-19 07:07:12' · '2022-12-19 07:12:58' · '2022-12-19 07:14:08' |
| `datahora_alteracao` | 7386 (100%) | '2025-06-12 11:05:41' · '2025-06-12 14:26:49' |
| `preco_compra` | 7386 (100%) | 0.0000 · 1.5000 · 2.5000 |
| `valor_compra` | 7386 (100%) | 0.0000 · 1.5000 · 2.5000 |
| `preco_custo` | 7386 (100%) | 0.0000 · 1.5000 · 2.5000 |
| `custo_medio` | 7386 (100%) | 0.0000 |
| `preco_venda` | 7386 (100%) | 5.0000 · 3.0000 · 2.5000 |
| `margem_ideal` | 7386 (100%) | 0.0000 |
| `margem_lucro` | 7386 (100%) | 0.0000 |
| `desconto_max` | 7386 (100%) | 0.0000 |
| `preco_venda2` | 7386 (100%) | 0.0000 |
| `margem_lucro2` | 7386 (100%) | 0.0000 |
| `qtd_minimapv2` | 7386 (100%) | 0.0000 |
| `desconto_max2` | 7386 (100%) | 0.0000 |
| `preco_venda3` | 7386 (100%) | 0.0000 |
| `margem_lucro3` | 7386 (100%) | 0.0000 |
| `qtd_minimapv3` | 7386 (100%) | 0.0000 |
| `desconto_max3` | 7386 (100%) | 0.0000 |
| `preco_venda4` | 7386 (100%) | 0.0000 |
| `margem_lucro4` | 7386 (100%) | 0.0000 |
| `qtd_minimapv4` | 7386 (100%) | 0.0000 |
| `desconto_max4` | 7386 (100%) | 0.0000 |
| `preco_antigo` | 7386 (100%) | 0.0000 |
| `valor_frete` | 7386 (100%) | 0.0000 |
| `ipi` | 7386 (100%) | 0.0000 |
| `preco_promocao` | 7386 (100%) | 0.0000 |
| `comissao` | 7386 (100%) | 0.0000 |
| `comissao_valor` | 7386 (100%) | 0.0000 |
| `fidelidade_pontos` | 7386 (100%) | 0.0000 |
| `estoque` | 7386 (100%) | 0.0000 · 3.1834 · 22.0000 |
| `estoque_minimo` | 7386 (100%) | 0.0000 · 1.0000 · 0.1769 |
| `estoque_max` | 7386 (100%) | 0.0000 · 30.0000 · 21.0000 |
| `estoque_tara` | 7386 (100%) | 0.0000 |
| `qtd_embalagem` | 7386 (100%) | 1.0000 |
| `peso_bruto` | 7386 (100%) | 0.0000 |
| `peso_liquido` | 7386 (100%) | 0.0000 |
| `tipo_produto` | 7386 (100%) | 'PRODUTO' |
| `observacoes` | 7386 (100%) | '\nPRODUTO DE MIGRACAO: 2025-06-12 14:27:17' |
| `rms_med` | 7386 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 7386 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 7386 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 7386 (100%) | 0.0000 |
| `comb_valorpartida` | 7386 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 7386 (100%) | 0.0000 |
| `med_podeatualizar` | 7386 (100%) | 'S' |
| `med_precovendafpop` | 7386 (100%) | 0.0000 |
| `med_margemfpop` | 7386 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 7386 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 7386 (100%) | 0.0000 |
| `med_apresentacaofpop` | 7386 (100%) | 0.0000 |
| `trib_issaliqsaida` | 7386 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 7386 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 7386 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 7386 (100%) | 0.0000 |
| `trib_ipisaida` | 7386 (100%) | '53' |
| `trib_ipialiqsaida` | 7386 (100%) | 0.0000 |
| `trib_pissaida` | 7386 (100%) | '07' |
| `trib_pisaliqsaida` | 7386 (100%) | 0.0000 |
| `trib_cofinssaida` | 7386 (100%) | '07' |
| `trib_cofinsaliqsaida` | 7386 (100%) | 0.0000 |
| `trib_genero` | 7386 (100%) | '00' · '62' · '61' |
| `ativo` | 6939 (94%) | '1' |
| `codigo_barras` | 6684 (90%) | '7894494081125' · '7896219182995' · '7896219183039' |
| `referencia` | 1416 (19%) | '16862' · '789640' · '789100' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 4.645 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4645 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4645 (100%) | 1 |
| `id_localestoque` | 4645 (100%) | 1 |
| `id_produto` | 4645 (100%) | 100002 · 100003 · 100013 |
| `id_usuario` | 4645 (100%) | 1 |
| `estoque_desejado` | 4645 (100%) | 3.1834 · 22.0000 · 2.0000 |
| `estoque_antigo` | 4645 (100%) | 0.0000 |
| `diferenca` | 4645 (100%) | 3.1834 · 22.0000 · 2.0000 |
| `data_hora` | 4645 (100%) | '2025-06-12 14:27:18' |
| `obs` | 4645 (100%) | 'MIGRACAO' |
| `status` | 4645 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.645 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4645 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4645 (100%) | 1 |
| `id_produto` | 4645 (100%) | 100002 · 100003 · 100013 |
| `id_localestoque` | 4645 (100%) | 1 |
| `quantidade` | 4645 (100%) | 3.1834 · 22.0000 · 2.0000 |
| `datahora_alteracao` | 4645 (100%) | '2025-06-12 14:27:18' |

### `estoque` — 4.645 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4645 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4645 (100%) | 1 |
| `id_localestoque` | 4645 (100%) | 1 |
| `id_controle` | 4645 (100%) | 1 · 2 · 3 |
| `id_produto` | 4645 (100%) | 100002 · 100003 · 100013 |
| `quantidade` | 4645 (100%) | 3.1834 · 22.0000 · 2.0000 |
| `data_hora` | 4645 (100%) | '2025-06-12 14:27:18' |
| `operacao` | 4645 (100%) | 'E' |
| `tipo` | 4645 (100%) | 'AE' |
| `descricao_tipo` | 4645 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4645 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `ncm` — 85 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 85 (100%) | 1 · 2 · 3 |
| `codigo` | 85 (100%) | '00000000' · '33030010' · '39199020' |
| `aliquota_nacional` | 85 (100%) | 13.4500 · 0.0000 |
| `aliquota_internacional` | 85 (100%) | 15.4500 · 0.0000 |
| `aliquota_estadual` | 85 (100%) | 19.0000 · 0.0000 |
| `aliquota_municipal` | 85 (100%) | 0.0000 |
| `ativo` | 85 (100%) | '1' |
| `descricao` | 1 (1%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' |
| `vigenciainicio` | 1 (1%) | '2025-04-20' |
| `vigenciafim` | 1 (1%) | '2025-05-31' |
| `chave` | 1 (1%) | '8AFAC7' |
| `versao` | 1 (1%) | '25.1.E' |

_Sempre vazias:_ `ex`

### `fabricante` — 67 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 67 (100%) | 1 · 2 · 3 |
| `nome` | 67 (100%) | 'PADRAO' · 'ALEGRIA' · 'AMANDA' |
| `datahora_alteracao` | 67 (100%) | '2024-12-09 15:45:21' · '2025-06-12 10:35:11' |
| `ativo` | 67 (100%) | '1' |

### `categoria` — 58 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 58 (100%) | 1 · 2 · 3 |
| `nome` | 58 (100%) | 'PADRAO' · 'BERMUDA FEMININO' · 'BERMUDA MASCULINA INFANTIL' |
| `comissao` | 58 (100%) | 0.0000 |
| `pode_gourmet` | 58 (100%) | 'SIM' |
| `datahora_alteracao` | 58 (100%) | '2024-12-09 15:45:21' · '2025-06-12 14:23:35' |
| `ativo` | 58 (100%) | 1 |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 37 (100%) | '2024-12-09 15:45:21' · '2025-06-12 14:24:07' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 21 (57%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|Â  CST 102Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 07 * 07Â  /Â |
| `uf` | 2 (100%) | 'PA' |
| `id_estado` | 2 (100%) | 14 |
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
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-06-12 14:28:20' |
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

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

