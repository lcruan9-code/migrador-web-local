# Gabarito — Servsic

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `servsic` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SERVSIC` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 36.090 |
| `ncm` | 10.673 |
| `ajusteestoque` | 8.606 |
| `estoquesaldo` | 8.606 |
| `estoque` | 8.606 |
| `fabricante` | 3.034 |
| `receber` | 2.117 |
| `grupotributacao` | 1.471 |
| `cest` | 1.210 |
| `cliente` | 311 |
| `categoria` | 127 |
| `unidade` | 66 |
| `cst` | 23 |
| `fornecedor` | 10 |
| `subcategoria` | 1 |
| `pagar` | 1 |
| **TOTAL** | **80.952** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 36.090 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36090 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 36090 (100%) | '68' · '73' · '76' |
| `nome` | 36090 (100%) | 'NESCAU ACHOCOLATADO LIQUIDO 200ML' · 'TODDY ACHOCO EM PO ORIGINAL 200GR' · 'TODDYNHO 200ML' |
| `id_grupotributacao` | 36090 (100%) | 469 · 307 · 470 |
| `id_categoria` | 36090 (100%) | 8 · 48 · 18 |
| `id_cfop` | 36090 (100%) | 289 · 355 |
| `id_cst` | 36090 (100%) | 15 · 22 · 14 |
| `id_ncm` | 36090 (100%) | 390 · 266 · 383 |
| `id_cest` | 36090 (100%) | 1 · 89 · 6 |
| `id_fabricante` | 36090 (100%) | 1960 · 2798 · 2799 |
| `id_fornecedor` | 36090 (100%) | 1 · 6 · 9 |
| `id_unidade` | 36090 (100%) | 1 · 6 · 4 |
| `id_subcategoria` | 36090 (100%) | 1 |
| `id_empresa` | 36090 (100%) | 1 |
| `pode_desconto` | 36090 (100%) | 'S' |
| `pode_fracionado` | 36090 (100%) | 'N' · 'S' |
| `pode_balanca` | 36090 (100%) | 'N' · 'S' |
| `pode_lote` | 36090 (100%) | 'N' |
| `pode_comissao` | 36090 (100%) | 'S' |
| `pode_lerpeso` | 36090 (100%) | 'N' |
| `pode_atualizarncm` | 36090 (100%) | 'S' |
| `pode_producao_propria` | 36090 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 36090 (100%) | '2026-04-09 10:42:05' · '2010-08-28 10:33:17' · '2010-09-14 10:33:17' |
| `datahora_alteracao` | 36090 (100%) | '2026-04-09 10:42:06' · '2026-04-09 10:55:33' · '2026-04-09 10:49:21' |
| `preco_compra` | 36090 (100%) | 1.8000 · 5.6300 · 1.9900 |
| `valor_compra` | 36090 (100%) | 1.8000 · 5.6300 · 1.9900 |
| `preco_custo` | 36090 (100%) | 1.8000 · 5.6300 · 1.9900 |
| `custo_medio` | 36090 (100%) | 1.6200 · 4.8500 · 1.2900 |
| `preco_pmc` | 36090 (100%) | 0.0000 |
| `preco_venda` | 36090 (100%) | 2.5000 · 9.5000 · 3.0000 |
| `margem_ideal` | 36090 (100%) | 0.0000 |
| `margem_lucro` | 36090 (100%) | 38.8900 · 68.7400 · 50.7500 |
| `desconto_max` | 36090 (100%) | 0.0000 |
| `preco_venda2` | 36090 (100%) | 0.0000 · 5.5000 · 9.5000 |
| `margem_lucro2` | 36090 (100%) | 0.0000 · 53.2000 · 61.0200 |
| `qtd_minimapv2` | 36090 (100%) | 0.0000 · 24.0000 · 27.0000 |
| `desconto_max2` | 36090 (100%) | 0.0000 |
| `preco_venda3` | 36090 (100%) | 0.0000 · 9.9890 · 3.5000 |
| `margem_lucro3` | 36090 (100%) | 0.0000 · 77.4200 · 75.8800 |
| `qtd_minimapv3` | 36090 (100%) | 0.0000 |
| `desconto_max3` | 36090 (100%) | 0.0000 |
| `preco_venda4` | 36090 (100%) | 0.0000 |
| `margem_lucro4` | 36090 (100%) | 0.0000 |
| `qtd_minimapv4` | 36090 (100%) | 0.0000 |
| `desconto_max4` | 36090 (100%) | 0.0000 |
| `preco_antigo` | 36090 (100%) | 0.0000 |
| `valor_frete` | 36090 (100%) | 0.0000 |
| `ipi` | 36090 (100%) | 0.0000 |
| `preco_promocao` | 36090 (100%) | 0.0000 |
| `comissao` | 36090 (100%) | 0.0000 · 12.0000 · 112.0000 |
| `comissao_valor` | 36090 (100%) | 0.0000 |
| `fidelidade_pontos` | 36090 (100%) | 0.0000 |
| `estoque` | 36090 (100%) | 18.0000 · 47.0000 · 15.0000 |
| `estoque_minimo` | 36090 (100%) | 0.0000 · 1.0000 · 3.0000 |
| `estoque_max` | 36090 (100%) | 0.0000 |
| `estoque_tara` | 36090 (100%) | 0.0000 |
| `qtd_embalagem` | 36090 (100%) | 1.0000 |
| `peso_bruto` | 36090 (100%) | 0.0000 · 0.2500 · 170.0000 |
| `peso_liquido` | 36090 (100%) | 0.0000 |
| `tipo_produto` | 36090 (100%) | 'PRODUTO' |
| `ativo` | 36090 (100%) | '1' |
| `observacoes` | 36090 (100%) | '\nPRODUTO DE MIGRACAO: 2026-04-09 10:49:04' |
| `rms_med` | 36090 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 36090 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 36090 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 36090 (100%) | 0.0000 |
| `comb_valorpartida` | 36090 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 36090 (100%) | 0.0000 |
| `med_podeatualizar` | 36090 (100%) | 'S' |
| `med_precovendafpop` | 36090 (100%) | 0.0000 |
| `med_margemfpop` | 36090 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 36090 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 36090 (100%) | 0.0000 |
| `med_apresentacaofpop` | 36090 (100%) | 0.0000 |
| `trib_issaliqsaida` | 36090 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 36090 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 36090 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 36090 (100%) | 0.0000 |
| `trib_ipisaida` | 36090 (100%) | '53' |
| `trib_ipialiqsaida` | 36090 (100%) | 0.0000 |
| `trib_pissaida` | 36090 (100%) | '07' |
| `trib_pisaliqsaida` | 36090 (100%) | 0.0000 |
| `trib_cofinssaida` | 36090 (100%) | '07' |
| `trib_cofinsaliqsaida` | 36090 (100%) | 0.0000 |
| `trib_genero` | 36090 (100%) | '22' · '18' · '96' |
| `trib_fatorunidade` | 36090 (100%) | 0.0000 |
| `codigo_barras` | 35753 (99%) | '7891000379103' · '7894321711171' · '7894321722016' |
| `referencia` | 604 (2%) | ',' · '005,06' · '010,00' |
| `id_unidadeatacado2` | 305 (1%) | 4 · 6 · 1 |
| `origem_produto` | 119 (0%) | '5' · '2' · '3' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_unidadetributavel` | 2 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.673 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10673 (100%) | 1 · 2 · 3 |
| `codigo` | 10673 (100%) | '00000000' · '00110620' · '00110814' |
| `aliquota_nacional` | 10673 (100%) | 13.4500 · 0.0000 · 14.8300 |
| `aliquota_internacional` | 10673 (100%) | 15.4500 · 0.0000 · 16.9800 |
| `aliquota_estadual` | 10673 (100%) | 19.0000 · 0.0000 · 7.0000 |
| `aliquota_municipal` | 10673 (100%) | 0.0000 |
| `ativo` | 10673 (100%) | '1' |
| `vigenciainicio` | 10509 (98%) | '2025-05-20' |
| `vigenciafim` | 10509 (98%) | '2025-06-30' |
| `chave` | 10509 (98%) | '6A0A76' |
| `versao` | 10509 (98%) | '25.1.F' |
| `descricao` | 9390 (88%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'ASININOS' · 'BOVINOS REPRODUTORES,DE RACA PURA,PRENHE OU COM CRIA AO PE' |
| `ex` | 483 (5%) | '01' · '02' · '05' |

### `ajusteestoque` — 8.606 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8606 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8606 (100%) | 1 |
| `id_localestoque` | 8606 (100%) | 1 |
| `id_naturezaoperacao` | 8606 (100%) | 13 |
| `id_produto` | 8606 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 8606 (100%) | 1 |
| `estoque_desejado` | 8606 (100%) | 18.0000 · 47.0000 · 15.0000 |
| `estoque_antigo` | 8606 (100%) | 0.0000 |
| `diferenca` | 8606 (100%) | 18.0000 · 47.0000 · 15.0000 |
| `data_hora` | 8606 (100%) | '2026-04-09 10:49:09' |
| `obs` | 8606 (100%) | 'MIGRACAO' |
| `status` | 8606 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 8.606 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8606 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8606 (100%) | 1 |
| `id_produto` | 8606 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 8606 (100%) | 1 |
| `quantidade` | 8606 (100%) | 18.0000 · 47.0000 · 15.0000 |
| `datahora_alteracao` | 8606 (100%) | '2026-04-09 10:49:09' |

### `estoque` — 8.606 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8606 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8606 (100%) | 1 |
| `id_localestoque` | 8606 (100%) | 1 |
| `id_naturezaoperacao` | 8606 (100%) | 13 |
| `id_controle` | 8606 (100%) | 1 · 2 · 3 |
| `id_produto` | 8606 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 8606 (100%) | 18.0000 · 47.0000 · 15.0000 |
| `data_hora` | 8606 (100%) | '2026-04-09 10:49:09' |
| `operacao` | 8606 (100%) | 'E' |
| `tipo` | 8606 (100%) | 'AE' |
| `descricao_tipo` | 8606 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 8606 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fabricante` — 3.034 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3034 (100%) | 1 · 2 · 3 |
| `nome` | 3034 (100%) | 'PADRAO' · 'BARBARA KRAS' · 'FEWELVY' |
| `datahora_alteracao` | 3034 (100%) | '2025-10-06 08:30:33' · '2026-04-09 10:22:54' |
| `ativo` | 3034 (100%) | '1' |

### `receber` — 2.117 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2117 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2117 (100%) | 1 |
| `id_cliente` | 2117 (100%) | 12 · 11 · 40 |
| `id_usuario` | 2117 (100%) | 1 |
| `id_cobrador` | 2117 (100%) | 1 |
| `id_vendedor` | 2117 (100%) | 1 |
| `id_operador` | 2117 (100%) | 1 |
| `id_pagamento` | 2117 (100%) | 6 |
| `id_planocontas` | 2117 (100%) | 28 |
| `id_contamovimento` | 2117 (100%) | 1 |
| `tipo` | 2117 (100%) | 'FD' |
| `status` | 2117 (100%) | 'CA' |
| `documento` | 2117 (100%) | '2045' · '4100' · '5197' |
| `lancamento` | 2117 (100%) | '2021-01-23' · '2021-02-09' · '2021-02-19' |
| `emissao` | 2117 (100%) | '2021-01-23 10:36:37' · '2021-02-09 10:36:37' · '2021-02-19 10:36:37' |
| `vencimento` | 2117 (100%) | '2021-03-24' · '2021-03-09' · '2021-03-19' |
| `parcela` | 2117 (100%) | '02/02' · '01/01' |
| `valor_original` | 2117 (100%) | 70.0000 · 229.5300 · 28.8500 |
| `valor_rec` | 2117 (100%) | 0.0000 |
| `juros_rec` | 2117 (100%) | 0.0000 |
| `multa_rec` | 2117 (100%) | 0.0000 |
| `retencao_rec` | 2117 (100%) | 0.0000 |
| `valor_arec` | 2117 (100%) | 0.0000 |
| `valor_desconto` | 2117 (100%) | 0.0000 |
| `historico` | 2117 (100%) | 'Migracao: 2026-04-09 10:36:37' |
| `obs` | 2117 (100%) | 'Devedor: WELLINGTON GOMES LIMA\nOrigem: Pedido: 2045' · 'Devedor: JAILSON DOS SANTOS LIMA\nOrigem: ' · 'Devedor: WELLINGTON GOMES LIMA\nOrigem: ' |

_Sempre vazias:_ `id_convenio`, `n_documento`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `grupotributacao` — 1.471 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1471 (100%) | 1 · 2 · 3 |
| `nome` | 1471 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 00000000 CST 500 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 1471 (100%) | 'PA' |
| `id_estado` | 1471 (100%) | 14 |
| `id_ncm` | 1471 (100%) | 1 · 2 · 3 |
| `id_cest` | 1471 (100%) | 1 · 80 · 84 |
| `id_cst` | 1471 (100%) | 14 · 15 · 22 |
| `id_cfop` | 1471 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 1471 (100%) | 414 |
| `id_cfop_devolucao` | 1471 (100%) | 23 |
| `id_cfop_transferencia` | 1471 (100%) | 311 |
| `ncm` | 1471 (100%) | '00000000' · '00110620' · '00110814' |
| `icms_saida_aliquota` | 1471 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 1471 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 1471 (100%) | 0.0000 |
| `icms_pode_desonerado` | 1471 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 1471 (100%) | 0.0000 |
| `pis_saida` | 1471 (100%) | '07' |
| `pis_saida_aliquota` | 1471 (100%) | 0.0000 |
| `cofins_saida` | 1471 (100%) | '07' |
| `cofins_saida_aliquota` | 1471 (100%) | 0.0000 |
| `ipi_cst` | 1471 (100%) | '53' |
| `ipi_aliquota` | 1471 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 1471 (100%) | '999' |
| `preco_cmv` | 1471 (100%) | 0.0000 |
| `datahora_alteracao` | 1471 (100%) | '2025-10-06 08:30:33' · '2026-04-09 10:50:41' |
| `ativo` | 1471 (100%) | '1' |
| `genero` | 1470 (100%) | '00' · '01' · '02' |
| `icms_difererimento_aliquota` | 1470 (100%) | 0.0000 |
| `origem` | 10 (1%) | '2' · '3' · '1' |

_Sempre vazias:_ `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `cest` — 1.210 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1210 (100%) | 1 · 2 · 3 |
| `cest` | 1210 (100%) | '0000000' · '0105600' · '0111400' |
| `ncm` | 1210 (100%) | '00000000' · '85171213' · '841950' |
| `descricao` | 1207 (100%) | 'PADRAO' · 'Telefones maveis do tipo dos utilizados em veaculos automav · 'Trocadores de calor' |

### `cliente` — 311 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 311 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 311 (100%) | '9' |
| `nome` | 311 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MARIA JOSE OLIVEIRA PINTO DE LEAO' |
| `numero` | 311 (100%) | 'SN' · '06' · '120' |
| `limite_credito` | 311 (100%) | 0.0000 · 2000.0000 · 3000.0000 |
| `ativo` | 311 (100%) | '1' |
| `tipo` | 311 (100%) | 'F' · 'E' · 'J' |
| `id_pais` | 311 (100%) | 34 · 78 |
| `id_estado` | 311 (100%) | 22 · 14 · 28 |
| `id_cidade` | 311 (100%) | 51 · 256 · 5565 |
| `id_estado2` | 311 (100%) | 22 · 14 · 28 |
| `id_cidade2` | 311 (100%) | 51 · 256 · 5565 |
| `id_empresa` | 311 (100%) | 1 |
| `sexo_adi` | 311 (100%) | ' ' · 'Masculino' |
| `renda_emp` | 311 (100%) | 0.0000 |
| `renda_conj` | 311 (100%) | 0.0000 |
| `data_cadastro` | 311 (100%) | '2019-09-25' · '2021-01-02' · '2021-01-05' |
| `datahora_alteracao` | 311 (100%) | '2025-10-06 08:30:33' · '2026-04-09 10:42:03' · '2026-04-09 10:47:46' |
| `poupanca` | 311 (100%) | 0.0000 |
| `pode_aprazo` | 311 (100%) | 'S' |
| `pode_cartacobranca` | 311 (100%) | 'S' |
| `tabela_preco` | 311 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 311 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 311 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 311 (100%) | 0.0000 |
| `cpf_cnpj` | 310 (100%) | '00000000000' · '70129181285' · '55450725272' |
| `avalista_cpf` | 310 (100%) | '   .   .   -  ' |
| `avalista_fone` | 310 (100%) | '(  )    -    ' |
| `obs` | 309 (99%) | 'Tel: \nContato: 094991317982\nCel: 094993029307\nMatriculo  · 'Tel: \nContato: 027998260868\nCel: 027998260868\nMatriculo  · 'Tel: \nContato: \nCel: 094999739732\nMatriculo Conv: \nMigr |
| `numero_cartao` | 309 (99%) | '1' · '2' · '3' |
| `endereco` | 302 (97%) | 'TV SAO FRANCISCO' · 'RUA SAO MATEUS' · 'TV APOSTOLO PAULO' |
| `bairro` | 279 (90%) | 'LIBERDADE' · 'SANTA CATRINA' · 'SANTA CATARINA' |
| `apelido_adi` | 269 (86%) | 'MARIA DO ADRIANO' · 'SOBRINHO' · 'MUNDICAO' |
| `cep` | 264 (85%) | '68488000' · '68488800' · '68888000' |
| `nascimento_adi` | 250 (80%) | '1993-09-06' · '1997-05-14' · '1994-11-02' |
| `ie` | 95 (31%) | '3395159' · '3300978' · '8072505' |
| `referencia` | 56 (18%) | 'CASA SOB ESQUINA' · 'AO LADO DO COMERCIAL NOVO BILL' · 'ESQUINA COM A RUA SAO LUZAS' |
| `rg` | 13 (4%) | '5964671' · '227967' · '040734542010 0' |
| `estcivil_adi` | 3 (1%) | ' ' |
| `razao_social` | 1 (0%) | 'UNIAO NORTE BRASILEIRA DA IGREJA ADVENTISTA DO SETIMO DIA' |
| `email_adi` | 1 (0%) | 'fiscal.aspa@adventistas.org' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+29)_

### `categoria` — 127 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 127 (100%) | 1 · 2 · 3 |
| `nome` | 127 (100%) | 'PADRAO' · 'ABSORVENTES' · 'ACOUGUE' |
| `comissao` | 127 (100%) | 0.0000 |
| `pode_gourmet` | 127 (100%) | 'SIM' |
| `datahora_alteracao` | 127 (100%) | '2025-10-06 08:30:33' · '2026-04-09 10:22:32' |
| `ativo` | 127 (100%) | 1 |

### `unidade` — 66 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 66 (100%) | 1 · 2 · 3 |
| `descricao` | 66 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 66 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 66 (100%) | '2025-10-06 08:30:33' · '2026-04-09 10:26:00' · '2026-04-09 10:26:29' |
| `ativo` | 66 (100%) | '1' |
| `nome` | 21 (32%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `fornecedor` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `id_empresa` | 10 (100%) | 1 |
| `id_estado` | 10 (100%) | 14 |
| `id_cidade` | 10 (100%) | 184 · 278 · 182 |
| `tipo` | 10 (100%) | 'J' |
| `tipo_fornecedor` | 10 (100%) | 'SEL' · 'Outros' |
| `nome` | 10 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NORTE FENIX IND E COM LTDA' |
| `razao_social` | 10 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NORTE FENIX IND E COM LTDA' |
| `cnpj_cpf` | 10 (100%) | '00.000.000/0000-00' · '10.702.065/0001-32' · '23.439.441/0034-58' |
| `fone` | 10 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 10 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 10 (100%) | '1' |
| `obs` | 8 (80%) | 'Tel: 9433562709\nFax: \nMigracao: 2026-04-09 10:24:03' · 'Tel: 9821083547\nFax: \nMigracao: 2026-04-09 10:24:03' · 'Tel: 9182994333\nFax: \nMigracao: 2026-04-09 10:24:03' |
| `bairro` | 7 (70%) | 'SEM BAIRRO' · 'BEIRA RIO 2' · 'TENONE' |
| `endereco` | 7 (70%) | 'AV H QUADRA 18 LOTE 01' · 'ROD AUGUSTO MONTENEGRO' · 'RUA ITABIRA' |
| `cep` | 7 (70%) | '68515000' · '66820000' · '67030625' |
| `ie` | 5 (50%) | '152839976' · '155579410' · '152844465' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

### `pagar` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_usuario` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `id_pagamento` | 1 (100%) | 46 |
| `id_planocontas` | 1 (100%) | 108 |
| `id_fornecedor` | 1 (100%) | 7 |
| `id_contamovimento` | 1 (100%) | 1 |
| `tipo` | 1 (100%) | 'FP' |
| `status` | 1 (100%) | 'CA' |
| `documento` | 1 (100%) | '932203' |
| `lancamento` | 1 (100%) | '2024-04-29' |
| `emissao` | 1 (100%) | '2024-04-29 10:36:47' |
| `vencimento` | 1 (100%) | '2024-07-28' |
| `parcela` | 1 (100%) | '3/3' |
| `valor_original` | 1 (100%) | 513.3500 |
| `valor` | 1 (100%) | 513.3500 |
| `historico` | 1 (100%) | 'Migracao: 2026-04-09 10:36:47' |
| `valor_arec` | 1 (100%) | 513.3500 |
| `obs` | 1 (100%) | 'Credor: JC DIST LOG IMP E EXP DE PROD IND S/A\nDoc: 932203\ |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

