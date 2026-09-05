# Gabarito — TCL

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `tcl` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\TCL` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SCRIPT NOVO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `receber` | 59.897 |
| `produto` | 12.000 |
| `ncm` | 10.522 |
| `ajusteestoque` | 9.655 |
| `estoquesaldo` | 9.655 |
| `estoque` | 9.655 |
| `pagar` | 5.276 |
| `cest` | 1.134 |
| `grupotributacao` | 606 |
| `fabricante` | 411 |
| `categoria` | 129 |
| `fornecedor` | 115 |
| `unidade` | 38 |
| `cst` | 23 |
| `cliente` | 20 |
| `subcategoria` | 1 |
| **TOTAL** | **119.137** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `receber` — 59.897 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 59897 (100%) | 1 · 2 · 3 |
| `id_empresa` | 59897 (100%) | 1 |
| `id_cliente` | 59897 (100%) | 1 |
| `id_usuario` | 59897 (100%) | 1 |
| `id_cobrador` | 59897 (100%) | 1 |
| `id_vendedor` | 59897 (100%) | 1 |
| `id_operador` | 59897 (100%) | 1 |
| `id_pagamento` | 59897 (100%) | 6 |
| `id_planocontas` | 59897 (100%) | 28 |
| `id_contamovimento` | 59897 (100%) | 1 |
| `id_convenio` | 59897 (100%) | 1 |
| `tipo` | 59897 (100%) | 'FD' |
| `status` | 59897 (100%) | 'CA' |
| `documento` | 59897 (100%) | '00' |
| `n_documento` | 59897 (100%) | '1' · '2' · '3' |
| `lancamento` | 59897 (100%) | '2018-10-18' · '2018-10-19' · '2018-10-21' |
| `emissao` | 59897 (100%) | '2018-10-18 08:48:46' · '2018-10-19 08:48:46' · '2018-10-21 08:48:46' |
| `vencimento` | 59897 (100%) | '2018-10-18' · '2018-10-19' · '2018-10-21' |
| `parcela` | 59897 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 59897 (100%) | 14.5000 · 1.8000 · 8.0000 |
| `obs` | 59897 (100%) | 'MIGRACAO TCL: 2026-03-25 08:48:46' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `produto` — 12.000 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12000 (100%) | 116383 · 116384 · 116385 |
| `codigo` | 12000 (100%) | '1' · '2' · '3' |
| `nome` | 12000 (100%) | 'ARROZ ACHEI BRANCO 5KG..' · 'BISCOITO RECHEADO PASSATEMPO 130G' · 'CAFE SANTA CLARA CLASSICO 250G' |
| `descricao` | 12000 (100%) | 'ARROZ ACHEI BRANCO 5KG..' · 'BISCOITO RECHEADO PASSATEMPO 130G' · 'CAFE SANTA CLARA CLASSICO 250G' |
| `id_grupotributacao` | 12000 (100%) | 112 · 208 · 91 |
| `id_categoria` | 12000 (100%) | 1 · 98 · 38 |
| `id_cfop` | 12000 (100%) | 289 · 355 |
| `id_cst` | 12000 (100%) | 15 · 22 · 21 |
| `id_ncm` | 12000 (100%) | 94 · 171 · 75 |
| `id_cest` | 12000 (100%) | 1 · 137 · 178 |
| `id_fabricante` | 12000 (100%) | 1 · 257 · 282 |
| `id_fornecedor` | 12000 (100%) | 1 · 4 · 7 |
| `id_unidade` | 12000 (100%) | 1 · 9 · 17 |
| `id_subcategoria` | 12000 (100%) | 1 |
| `id_empresa` | 12000 (100%) | 1 |
| `pode_desconto` | 12000 (100%) | 'S' |
| `pode_fracionado` | 12000 (100%) | 'N' · 'S' |
| `pode_balanca` | 12000 (100%) | 'N' · 'S' |
| `pode_lote` | 12000 (100%) | 'N' |
| `pode_comissao` | 12000 (100%) | 'S' |
| `pode_lerpeso` | 12000 (100%) | 'N' |
| `pode_atualizarncm` | 12000 (100%) | 'S' |
| `pode_producao_propria` | 12000 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 12000 (100%) | '2019-06-24 08:47:10' · '2019-08-27 08:47:10' · '2019-05-22 08:47:10' |
| `datahora_alteracao` | 12000 (100%) | '2026-03-25 09:14:12' · '2026-03-25 09:20:17' · '2026-03-25 09:20:22' |
| `preco_compra` | 12000 (100%) | 1.0000 · 2.5150 · 270.0000 |
| `valor_compra` | 12000 (100%) | 1.0000 · 2.5150 · 270.0000 |
| `preco_custo` | 12000 (100%) | 1.0000 · 2.2300 · 270.0000 |
| `custo_medio` | 12000 (100%) | 0.0000 · 2.4117 · 76.0105 |
| `preco_pmc` | 12000 (100%) | 0.0000 |
| `preco_venda` | 12000 (100%) | 32.5000 · 3.5000 · 18.5000 |
| `margem_ideal` | 12000 (100%) | 0.0000 |
| `margem_lucro` | 12000 (100%) | 3150.0000 · 56.9500 · 0.0000 |
| `desconto_max` | 12000 (100%) | 0.0000 |
| `preco_venda2` | 12000 (100%) | 0.0000 · 18.7500 · 8.0000 |
| `margem_lucro2` | 12000 (100%) | 0.0000 · 29.2400 · 36.1500 |
| `qtd_minimapv2` | 12000 (100%) | 0.0000 |
| `desconto_max2` | 12000 (100%) | 0.0000 |
| `preco_venda3` | 12000 (100%) | 0.0000 |
| `margem_lucro3` | 12000 (100%) | 0.0000 |
| `qtd_minimapv3` | 12000 (100%) | 0.0000 |
| `desconto_max3` | 12000 (100%) | 0.0000 |
| `preco_venda4` | 12000 (100%) | 0.0000 |
| `margem_lucro4` | 12000 (100%) | 0.0000 |
| `qtd_minimapv4` | 12000 (100%) | 0.0000 |
| `desconto_max4` | 12000 (100%) | 0.0000 |
| `preco_antigo` | 12000 (100%) | 0.0000 |
| `valor_frete` | 12000 (100%) | 0.0000 |
| `ipi` | 12000 (100%) | 0.0000 |
| `preco_promocao` | 12000 (100%) | 0.0000 |
| `comissao` | 12000 (100%) | 0.0000 |
| `comissao_valor` | 12000 (100%) | 0.0000 |
| `fidelidade_pontos` | 12000 (100%) | 0.0000 |
| `estoque` | 12000 (100%) | 0.0000 · 101.0000 · 158.0000 |
| `estoque_minimo` | 12000 (100%) | 0.0000 |
| `estoque_max` | 12000 (100%) | 0.0000 |
| `estoque_tara` | 12000 (100%) | 0.0000 |
| `qtd_embalagem` | 12000 (100%) | 1.0000 |
| `peso_bruto` | 12000 (100%) | 0.0000 |
| `peso_liquido` | 12000 (100%) | 0.0000 |
| `tipo_produto` | 12000 (100%) | 'PRODUTO' |
| `ativo` | 12000 (100%) | '1' |
| `observacoes` | 12000 (100%) | '\nPRODUTO DE MIGRACAO: 2026-03-25 09:16:54' |
| `rms_med` | 12000 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 12000 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 12000 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 12000 (100%) | 0.0000 |
| `comb_valorpartida` | 12000 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 12000 (100%) | 0.0000 |
| `med_podeatualizar` | 12000 (100%) | 'S' |
| `med_precovendafpop` | 12000 (100%) | 0.0000 |
| `med_margemfpop` | 12000 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 12000 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 12000 (100%) | 0.0000 |
| `med_apresentacaofpop` | 12000 (100%) | 0.0000 |
| `trib_issaliqsaida` | 12000 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 12000 (100%) | 12.0000 · 0.0000 · 22.5000 |
| `trib_icmsaliqredbasecalcsaida` | 12000 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 12000 (100%) | 0.0000 |
| `trib_ipisaida` | 12000 (100%) | '53' |
| `trib_ipialiqsaida` | 12000 (100%) | 0.0000 |
| `trib_pissaida` | 12000 (100%) | '07' |
| `trib_pisaliqsaida` | 12000 (100%) | 0.0000 |
| `trib_cofinssaida` | 12000 (100%) | '07' |
| `trib_cofinsaliqsaida` | 12000 (100%) | 0.0000 |
| `trib_genero` | 12000 (100%) | '10' · '19' · '09' |
| `trib_fatorunidade` | 12000 (100%) | 0.0000 |
| `codigo_barras` | 11962 (100%) | '7898907120289' · '7891000241356' · '7896224813082' |
| `referencia` | 10017 (83%) | '000000000012325231' · '000000000012011004' · '4155' |
| `tipo_med` | 4 (0%) | ' ' |
| `tabela_med` | 4 (0%) | ' ' |
| `linha_med` | 4 (0%) | ' ' |
| `portaria_med` | 4 (0%) | ' ' |
| `med_classeterapeutica` | 4 (0%) | ' ' |
| `med_unidademedida` | 4 (0%) | ' ' |
| `med_usoprolongado` | 4 (0%) | ' ' |
| `trib_unidadetributavel` | 4 (0%) | ' ' |
| `local` | 1 (0%) | '12' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.522 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10522 (100%) | 1 · 2 · 3 |
| `codigo` | 10522 (100%) | '00000000' · '02012020' · '02012090' |
| `aliquota_nacional` | 10522 (100%) | 13.4500 · 0.0000 · 15.3200 |
| `aliquota_internacional` | 10522 (100%) | 15.4500 · 20.3500 · 21.2300 |
| `aliquota_estadual` | 10522 (100%) | 5.0000 · 12.0000 · 0.0000 |
| `aliquota_municipal` | 10522 (100%) | 0.0000 |
| `ativo` | 10522 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10015 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '02' · '05' |

### `ajusteestoque` — 9.655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9655 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9655 (100%) | 1 |
| `id_localestoque` | 9655 (100%) | 1 |
| `id_naturezaoperacao` | 9655 (100%) | 13 |
| `id_produto` | 9655 (100%) | 116384 · 116385 · 116386 |
| `id_usuario` | 9655 (100%) | 1 |
| `estoque_desejado` | 9655 (100%) | 101.0000 · 158.0000 · 127.0000 |
| `estoque_antigo` | 9655 (100%) | 0.0000 |
| `diferenca` | 9655 (100%) | 101.0000 · 158.0000 · 127.0000 |
| `data_hora` | 9655 (100%) | '2026-03-25 09:16:55' |
| `obs` | 9655 (100%) | 'MIGRACAO' |
| `status` | 9655 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 9.655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9655 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9655 (100%) | 1 |
| `id_produto` | 9655 (100%) | 116384 · 116385 · 116386 |
| `id_localestoque` | 9655 (100%) | 1 |
| `quantidade` | 9655 (100%) | 101.0000 · 158.0000 · 127.0000 |
| `datahora_alteracao` | 9655 (100%) | '2026-03-25 09:16:55' |

### `estoque` — 9.655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9655 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9655 (100%) | 1 |
| `id_localestoque` | 9655 (100%) | 1 |
| `id_naturezaoperacao` | 9655 (100%) | 13 |
| `id_controle` | 9655 (100%) | 1 · 2 · 3 |
| `id_produto` | 9655 (100%) | 116384 · 116385 · 116386 |
| `quantidade` | 9655 (100%) | 101.0000 · 158.0000 · 127.0000 |
| `data_hora` | 9655 (100%) | '2026-03-25 09:16:55' |
| `operacao` | 9655 (100%) | 'E' |
| `tipo` | 9655 (100%) | 'AEC' |
| `descricao_tipo` | 9655 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 9655 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `pagar` — 5.276 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5276 (100%) | 1 · 2 · 3 |
| `id_usuario` | 5276 (100%) | 1 |
| `id_empresa` | 5276 (100%) | 1 |
| `id_pagamento` | 5276 (100%) | 46 |
| `id_planocontas` | 5276 (100%) | 108 |
| `id_fornecedor` | 5276 (100%) | 2 · 3 · 4 |
| `id_contamovimento` | 5276 (100%) | 1 |
| `tipo` | 5276 (100%) | 'FP' |
| `status` | 5276 (100%) | 'CA' |
| `documento` | 5276 (100%) | '1' · '2' · '3' |
| `lancamento` | 5276 (100%) | '2018-10-13' · '2018-10-11' · '2018-10-15' |
| `emissao` | 5276 (100%) | '2018-10-13 00:00:00' · '2018-10-11 00:00:00' · '2018-10-15 00:00:00' |
| `vencimento` | 5276 (100%) | '2018-11-05' · '2018-11-15' · '2018-11-26' |
| `parcela` | 5276 (100%) | '1/1' |
| `valor_original` | 5276 (100%) | 944.7900 · 944.7800 · 333.3100 |
| `valor` | 5276 (100%) | 944.7900 · 944.7800 · 333.3100 |
| `valor_desc` | 5276 (100%) | 0.0000 |
| `valor_pag` | 5276 (100%) | 0.0000 |
| `juros_pag` | 5276 (100%) | 0.0000 |
| `multa_pag` | 5276 (100%) | 0.0000 |
| `multa` | 5276 (100%) | 0.0000 |
| `juros` | 5276 (100%) | 0.0000 |
| `valor_arec` | 5276 (100%) | 0.0000 |
| `obs` | 5276 (100%) | 'MIGRACAO gestao flex:  2026-03-25 09:07:42' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cest` — 1.134 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1134 (100%) | 1 · 2 · 3 |
| `cest` | 1134 (100%) | '0000000' · '0107000' · '0107500' |
| `ncm` | 1134 (100%) | '00000000' · '853910' · '8708' |
| `descricao` | 1117 (99%) | 'PADRAO' · 'Farais e projetores, em unidades seladas' · 'Partes e acessarios dos veaculos automaveis das posiaaes 87 |

### `grupotributacao` — 606 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 606 (100%) | 1 · 2 · 3 |
| `nome` | 606 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 12.0000 RED BC ICMS 0.0000 FCP 0. · 'NCM 00000000 CST 102 ICMS 22.5000 RED BC ICMS 0.0000 FCP 0. |
| `uf` | 606 (100%) | 'PA' · 'PI' |
| `id_estado` | 606 (100%) | 14 · 18 |
| `id_ncm` | 606 (100%) | 1 · 2 · 3 |
| `id_cest` | 606 (100%) | 1 · 165 · 215 |
| `id_cst` | 606 (100%) | 14 · 15 · 22 |
| `id_cfop` | 606 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 606 (100%) | 414 |
| `id_cfop_devolucao` | 606 (100%) | 23 |
| `id_cfop_transferencia` | 606 (100%) | 311 |
| `ncm` | 606 (100%) | '00000000' · '02012020' · '02012090' |
| `icms_saida_aliquota` | 606 (100%) | 0.0000 · 12.0000 · 22.5000 |
| `icms_saida_aliquota_red_base_calc` | 606 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 606 (100%) | 0.0000 |
| `icms_pode_desonerado` | 606 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 606 (100%) | 0.0000 |
| `pis_saida` | 606 (100%) | '07' |
| `pis_saida_aliquota` | 606 (100%) | 0.0000 |
| `cofins_saida` | 606 (100%) | '07' |
| `cofins_saida_aliquota` | 606 (100%) | 0.0000 |
| `ipi_cst` | 606 (100%) | '53' |
| `ipi_aliquota` | 606 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 606 (100%) | '999' |
| `preco_cmv` | 606 (100%) | 0.0000 |
| `datahora_alteracao` | 606 (100%) | '2025-10-06 08:30:33' · '2026-03-25 09:18:42' |
| `ativo` | 606 (100%) | '1' |
| `genero` | 605 (100%) | '02' · '85' · '33' |
| `icms_difererimento_aliquota` | 605 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fabricante` — 411 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 411 (100%) | 1 · 2 · 3 |
| `nome` | 411 (100%) | 'PADRAO' · '3 CORACOES' · '3M' |
| `datahora_alteracao` | 411 (100%) | '2025-10-06 08:30:33' · '2026-03-25 08:30:41' |
| `ativo` | 411 (100%) | '1' |

### `categoria` — 129 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 129 (100%) | 1 · 2 · 3 |
| `nome` | 129 (100%) | 'PADRAO' · 'AA?AOCAR / SUBSTITUTOS DO AA?AOCAR (NA?O PERE' · 'ABSORVENTE / PROTETOR DIA!RIO' |
| `comissao` | 129 (100%) | 0.0000 |
| `pode_gourmet` | 129 (100%) | 'SIM' |
| `datahora_alteracao` | 129 (100%) | '2025-10-06 08:30:33' · '2026-03-25 08:33:37' |
| `ativo` | 129 (100%) | 1 |

### `fornecedor` — 115 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 115 (100%) | 1 · 2 · 3 |
| `id_empresa` | 115 (100%) | 1 |
| `id_estado` | 115 (100%) | 14 · 18 · 11 |
| `id_cidade` | 115 (100%) | 184 · 781 · 710 |
| `tipo` | 115 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 115 (100%) | 'SEL' · 'Outros' |
| `nome` | 115 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `razao_social` | 115 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `bairro` | 115 (100%) | 'SEM BAIRRO' · 'BAIRRO' · 'LIVRAMENTO' |
| `fone` | 115 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 115 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 115 (100%) | '1' |
| `cnpj_cpf` | 114 (99%) | '00.000.000/0000-00' · '23.439.441/0012-42' · '60.409.075/0133-00' |
| `endereco` | 113 (98%) | 'LOGRADOURO' · 'RUA ENGENHEIRO EDUARDO DE ALMENDRA FREITAS' · 'R SAO FRANCISCO' |
| `cep` | 113 (98%) | '64000000' · '64078840' · '64076450' |
| `obs` | 113 (98%) | 'FONE: \nFAX: ' · 'FONE: 8681824020\nFAX: ' · 'FONE: 8632172450\nFAX: ' |
| `codigo` | 113 (98%) | 3 · 8 · 9 |
| `ie` | 112 (97%) | '194609642' · '194592898' · '194010139' |
| `numero` | 108 (94%) | '123456' · 'sn' · '1630' |
| `email_site` | 1 (1%) | 'email@site.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 38 (100%) | '2025-10-06 08:30:33' · '2026-03-25 08:14:19' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 23 (61%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `cliente` — 20 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 20 (100%) | '9' |
| `nome` | 20 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 20 (100%) | 'SN' · '123456' · '199' |
| `limite_credito` | 20 (100%) | 0.0000 |
| `ativo` | 20 (100%) | '1' |
| `tipo` | 20 (100%) | 'F' · 'J' |
| `id_pais` | 20 (100%) | 34 |
| `id_estado` | 20 (100%) | 22 · 18 · 24 |
| `id_cidade` | 20 (100%) | 51 · 710 · 781 |
| `id_estado2` | 20 (100%) | 22 · 18 · 24 |
| `id_cidade2` | 20 (100%) | 51 · 710 · 781 |
| `id_empresa` | 20 (100%) | 1 |
| `renda_emp` | 20 (100%) | 0.0000 |
| `renda_conj` | 20 (100%) | 0.0000 |
| `data_cadastro` | 20 (100%) | '2019-09-25' · '2015-12-02' · '2019-06-17' |
| `datahora_alteracao` | 20 (100%) | '2025-10-06 08:30:33' · '2026-03-25 09:14:11' · '2026-03-25 09:19:36' |
| `poupanca` | 20 (100%) | 0.0000 |
| `pode_aprazo` | 20 (100%) | 'S' |
| `pode_cartacobranca` | 20 (100%) | 'S' |
| `tabela_preco` | 20 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 20 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 20 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 20 (100%) | 0.0000 |
| `cpf_cnpj` | 19 (95%) | '00000000000' · '01753901000117' · '01825779000147' |
| `avalista_cpf` | 19 (95%) | '   .   .   -  ' |
| `avalista_fone` | 19 (95%) | '(  )    -    ' |
| `endereco` | 18 (90%) | 'LOGRADOURO' · 'PRACA DA BANDEIRA' · 'CENTRO' |
| `cep` | 18 (90%) | '64000000' · '64825000' · '06756360' |
| `bairro` | 18 (90%) | 'CENTRO' · 'RUA 19 DE NOVEMBRO' · 'SIPAUBA' |
| `obs` | 18 (90%) | 'FONE: \nFAX: ' · 'FONE: 000000000\nFAX: ' · 'FONE: 8994350214\nFAX: ' |
| `numero_cartao` | 18 (90%) | '1' · '56' · '66' |
| `razao_social` | 15 (75%) | 'CONSELHO DA UNIDADE ESCOLAR JOAO LEAL' · 'SECRETARIA MUNICIPAL DE SAUDE DE NAZARE DO PIAUI' · 'PREFEITURA DE NAZARE DO PIAUI - PI -SEMED' |
| `referencia` | 10 (50%) | 'COMPLEMENTO' · 'PROXIMO AO FORUM' · 'PROXIMO A IGREJA MATRIZ' |
| `sexo_adi` | 3 (15%) | ' ' |
| `estcivil_adi` | 3 (15%) | ' ' |
| `nascimento_adi` | 2 (10%) | '1900-01-01' · '1939-10-31' |
| `email_adi` | 1 (5%) | 'email@site.com.br' |
| `rg` | 1 (5%) | '8132248' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

