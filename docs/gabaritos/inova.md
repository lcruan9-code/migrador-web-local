# Gabarito — Inova

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `inova` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\INOVA` |
| Script de mapeamento | `SCRIPT COMPLETO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.552 |
| `produto` | 9.730 |
| `pagar` | 3.349 |
| `receber` | 1.341 |
| `cest` | 1.250 |
| `grupotributacao` | 1.166 |
| `cliente` | 655 |
| `fornecedor` | 225 |
| `unidade` | 139 |
| `cst` | 23 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **28.433** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.552 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10552 (100%) | 1 · 2 · 3 |
| `codigo` | 10552 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 10552 (100%) | 13.4500 · 0.0000 · 14.4100 |
| `aliquota_internacional` | 10552 (100%) | 15.4500 · 16.5100 · 17.9700 |
| `aliquota_estadual` | 10552 (100%) | 20.5000 · 0.0000 · 12.0000 |
| `aliquota_municipal` | 10552 (100%) | 0.0000 |
| `ativo` | 10552 (100%) | '1' |
| `vigenciainicio` | 10549 (100%) | '2025-05-20' · '2022-03-20' |
| `vigenciafim` | 10549 (100%) | '2025-06-30' · '2022-04-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10015 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 484 (5%) | '01' · '02' · '03' |

### `produto` — 9.730 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9730 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 9730 (100%) | '000167' · '000168' · '000169' |
| `nome` | 9730 (100%) | 'VERNIZ IQUINE SINT 3600 MOGNO' · 'VERNIZ IQUINE SINT 900 CEREJEIRA EXTRA RAP' · 'VERNIZ IQUINE SINT 900 IMBUIA EXTRA RAP' |
| `id_grupotributacao` | 9730 (100%) | 104 · 245 · 133 |
| `id_categoria` | 9730 (100%) | 18 · 1 · 19 |
| `id_cfop` | 9730 (100%) | 355 · 289 |
| `id_cst` | 9730 (100%) | 22 · 15 · 23 |
| `id_ncm` | 9730 (100%) | 61 · 133 · 73 |
| `id_cest` | 9730 (100%) | 1 · 25 · 60 |
| `id_fabricante` | 9730 (100%) | 77 · 1 · 87 |
| `id_fornecedor` | 9730 (100%) | 1 |
| `id_unidade` | 9730 (100%) | 135 · 1 · 88 |
| `id_subcategoria` | 9730 (100%) | 1 |
| `id_empresa` | 9730 (100%) | 1 |
| `pode_desconto` | 9730 (100%) | 'S' |
| `pode_fracionado` | 9730 (100%) | 'N' |
| `pode_balanca` | 9730 (100%) | 'N' |
| `pode_lote` | 9730 (100%) | 'N' |
| `pode_comissao` | 9730 (100%) | 'S' |
| `pode_lerpeso` | 9730 (100%) | 'N' |
| `pode_atualizarncm` | 9730 (100%) | 'S' |
| `pode_producao_propria` | 9730 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 9730 (100%) | '2026-01-12 08:18:46' |
| `datahora_alteracao` | 9730 (100%) | '2026-01-12 08:18:47' · '2026-01-12 08:21:39' |
| `preco_compra` | 9730 (100%) | 60.9300 · 32.2100 · 39.8000 |
| `valor_compra` | 9730 (100%) | 60.9300 · 32.2100 · 39.8000 |
| `preco_custo` | 9730 (100%) | 60.9300 · 32.2100 · 39.8000 |
| `custo_medio` | 9730 (100%) | 0.0000 |
| `preco_pmc` | 9730 (100%) | 0.0000 |
| `preco_venda` | 9730 (100%) | 105.0000 · 55.0000 · 39.0000 |
| `margem_ideal` | 9730 (100%) | 0.0000 |
| `margem_lucro` | 9730 (100%) | 72.3300 · 70.7500 · 38.1900 |
| `desconto_max` | 9730 (100%) | 0.0000 |
| `preco_venda2` | 9730 (100%) | 0.0000 · 252.3500 · 38.8890 |
| `margem_lucro2` | 9730 (100%) | 0.0000 · 76.4700 · 90.6300 |
| `qtd_minimapv2` | 9730 (100%) | 0.0000 |
| `desconto_max2` | 9730 (100%) | 0.0000 |
| `preco_venda3` | 9730 (100%) | 0.0000 |
| `margem_lucro3` | 9730 (100%) | 0.0000 |
| `qtd_minimapv3` | 9730 (100%) | 0.0000 |
| `desconto_max3` | 9730 (100%) | 0.0000 |
| `preco_venda4` | 9730 (100%) | 0.0000 |
| `margem_lucro4` | 9730 (100%) | 0.0000 |
| `qtd_minimapv4` | 9730 (100%) | 0.0000 |
| `desconto_max4` | 9730 (100%) | 0.0000 |
| `preco_antigo` | 9730 (100%) | 0.0000 |
| `valor_frete` | 9730 (100%) | 0.0000 |
| `ipi` | 9730 (100%) | 0.0000 |
| `preco_promocao` | 9730 (100%) | 0.0000 |
| `comissao` | 9730 (100%) | 0.0000 |
| `comissao_valor` | 9730 (100%) | 0.0000 |
| `fidelidade_pontos` | 9730 (100%) | 0.0000 |
| `estoque` | 9730 (100%) | 0.0000 |
| `estoque_minimo` | 9730 (100%) | 0.0000 |
| `estoque_max` | 9730 (100%) | 0.0000 |
| `estoque_tara` | 9730 (100%) | 0.0000 |
| `qtd_embalagem` | 9730 (100%) | 1.0000 |
| `peso_bruto` | 9730 (100%) | 0.0000 |
| `peso_liquido` | 9730 (100%) | 0.0000 |
| `tipo_produto` | 9730 (100%) | 'PRODUTO' |
| `ativo` | 9730 (100%) | '1' |
| `observacoes` | 9730 (100%) | '\nPRODUTO DE MIGRACAO: 2026-01-12 08:20:35' |
| `rms_med` | 9730 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 9730 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 9730 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 9730 (100%) | 0.0000 |
| `comb_valorpartida` | 9730 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 9730 (100%) | 0.0000 |
| `med_podeatualizar` | 9730 (100%) | 'S' |
| `med_precovendafpop` | 9730 (100%) | 0.0000 |
| `med_margemfpop` | 9730 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 9730 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 9730 (100%) | 0.0000 |
| `med_apresentacaofpop` | 9730 (100%) | 0.0000 |
| `trib_issaliqsaida` | 9730 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 9730 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 9730 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 9730 (100%) | 0.0000 |
| `trib_ipisaida` | 9730 (100%) | '53' |
| `trib_ipialiqsaida` | 9730 (100%) | 0.0000 |
| `trib_pissaida` | 9730 (100%) | '09' · '99' |
| `trib_pisaliqsaida` | 9730 (100%) | 0.0000 |
| `trib_cofinssaida` | 9730 (100%) | '09' · '99' |
| `trib_cofinsaliqsaida` | 9730 (100%) | 0.0000 |
| `trib_genero` | 9730 (100%) | '02' · '03' · '00' |
| `trib_fatorunidade` | 9730 (100%) | 0.0000 |
| `descricao` | 9149 (94%) | 'TINTAS IQUINE LTDA' · 'V.S.DISTRIBUIDORA LTDA' · 'SAINT-GOBAIN DO BRASIL PRODUTOS IND USTRIAIS E PARA CONSTRU |
| `codigo_barras` | 7196 (74%) | '7892948000388' · '7892948000258' · '7892948000180' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `referencia`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `pagar` — 3.349 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3349 (100%) | 1 · 2 · 3 |
| `id_usuario` | 3349 (100%) | 1 |
| `id_empresa` | 3349 (100%) | 1 |
| `id_pagamento` | 3349 (100%) | 46 |
| `id_planocontas` | 3349 (100%) | 108 |
| `id_fornecedor` | 3349 (100%) | 43 · 39 · 19 |
| `id_contamovimento` | 3349 (100%) | 1 |
| `tipo` | 3349 (100%) | 'FP' |
| `status` | 3349 (100%) | 'CA' |
| `documento` | 3349 (100%) | '150707' · '153418' · '142431' |
| `lancamento` | 3349 (100%) | '2018-04-17' · '2019-02-21' · '2019-05-09' |
| `emissao` | 3349 (100%) | '2018-04-17 00:00:00' · '2019-02-21 00:00:00' · '2019-05-09 00:00:00' |
| `vencimento` | 3349 (100%) | '2018-03-28' · '2019-10-29' · '2018-10-05' |
| `parcela` | 3349 (100%) | '1/1' |
| `valor_original` | 3349 (100%) | 355.6200 · 781.7600 · 555.7400 |
| `valor` | 3349 (100%) | 355.6200 · 781.7600 · 555.7400 |
| `valor_desc` | 3349 (100%) | 0.0000 |
| `valor_pag` | 3349 (100%) | 0.0000 |
| `juros_pag` | 3349 (100%) | 0.0000 |
| `multa_pag` | 3349 (100%) | 0.0000 |
| `multa` | 3349 (100%) | 0.0000 |
| `juros` | 3349 (100%) | 0.0000 |
| `valor_arec` | 3349 (100%) | 0.0000 |
| `obs` | 3349 (100%) | 'MIGRACAO INOVA:  2026-01-09 16:48:28' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `receber` — 1.341 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1341 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1341 (100%) | 1 |
| `id_cliente` | 1341 (100%) | 72 · 6 · 5 |
| `id_usuario` | 1341 (100%) | 1 |
| `id_cobrador` | 1341 (100%) | 1 |
| `id_vendedor` | 1341 (100%) | 1 |
| `id_operador` | 1341 (100%) | 1 |
| `id_pagamento` | 1341 (100%) | 6 |
| `id_planocontas` | 1341 (100%) | 29 |
| `id_contamovimento` | 1341 (100%) | 1 |
| `id_convenio` | 1341 (100%) | 1 |
| `tipo` | 1341 (100%) | 'FD' |
| `status` | 1341 (100%) | 'CA' |
| `documento` | 1341 (100%) | '00' |
| `n_documento` | 1341 (100%) | '000002/01' · '000003/01' · '000004/01' |
| `vencimento` | 1341 (100%) | '2018-04-14' · '2018-04-05' · '2018-08-27' |
| `parcela` | 1341 (100%) | '1/1' |
| `valor_original` | 1341 (100%) | 44.0000 · 315.0000 · 525.0000 |
| `valor_rec` | 1341 (100%) | 0.0000 |
| `juros_rec` | 1341 (100%) | 0.0000 |
| `multa_rec` | 1341 (100%) | 0.0000 |
| `retencao_rec` | 1341 (100%) | 0.0000 |
| `valor_arec` | 1341 (100%) | 0.0000 |
| `valor_desconto` | 1341 (100%) | 0.0000 |
| `obs` | 1341 (100%) | 'MIGRACAO GESTOR FLEX: 2026-01-09 17:33:53' |
| `lancamento` | 1051 (78%) | '2018-03-14' · '2018-08-27' · '2018-03-23' |
| `emissao` | 1051 (78%) | '2018-03-14 17:33:53' · '2018-08-27 17:33:53' · '2018-03-23 17:33:53' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `grupotributacao` — 1.166 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1166 (100%) | 1 · 2 · 3 |
| `nome` | 1166 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 1166 (100%) | 'PA' · 'BA' |
| `id_estado` | 1166 (100%) | 14 · 5 |
| `id_ncm` | 1166 (100%) | 1 · 2 · 3 |
| `id_cest` | 1166 (100%) | 1 · 7 · 88 |
| `id_cst` | 1166 (100%) | 14 · 15 · 23 |
| `id_cfop` | 1166 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 1166 (100%) | 414 |
| `id_cfop_devolucao` | 1166 (100%) | 23 |
| `id_cfop_transferencia` | 1166 (100%) | 311 |
| `ncm` | 1166 (100%) | '00000000' · '01012100' · '01012900' |
| `icms_saida_aliquota` | 1166 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 1166 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 1166 (100%) | 0.0000 |
| `icms_pode_desonerado` | 1166 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 1166 (100%) | 0.0000 |
| `pis_saida` | 1166 (100%) | '07' · '09' · '99' |
| `pis_saida_aliquota` | 1166 (100%) | 0.0000 |
| `cofins_saida` | 1166 (100%) | '07' · '09' · '99' |
| `cofins_saida_aliquota` | 1166 (100%) | 0.0000 |
| `ipi_cst` | 1166 (100%) | '53' |
| `ipi_aliquota` | 1166 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 1166 (100%) | '999' |
| `preco_cmv` | 1166 (100%) | 0.0000 |
| `datahora_alteracao` | 1166 (100%) | '2025-10-03 14:18:51' · '2026-01-12 08:21:04' |
| `ativo` | 1166 (100%) | '1' |
| `genero` | 1165 (100%) | '00' · '01' · '02' |
| `icms_difererimento_aliquota` | 1165 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `cliente` — 655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 655 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 655 (100%) | '9' · '1' |
| `nome` | 655 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'VENDA A VISTA' |
| `numero` | 655 (100%) | 'SN' · '155' · '107' |
| `limite_credito` | 655 (100%) | 0.0000 |
| `ativo` | 655 (100%) | '1' |
| `tipo` | 655 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 655 (100%) | 34 · 78 |
| `id_estado` | 655 (100%) | 22 · 5 · 28 |
| `id_cidade` | 655 (100%) | 51 · 2206 · 5565 |
| `id_estado2` | 655 (100%) | 22 · 5 · 28 |
| `id_cidade2` | 655 (100%) | 51 · 2206 · 5565 |
| `id_empresa` | 655 (100%) | 1 |
| `renda_emp` | 655 (100%) | 0.0000 |
| `renda_conj` | 655 (100%) | 0.0000 |
| `data_cadastro` | 655 (100%) | '2019-09-25' · '2026-01-09' |
| `datahora_alteracao` | 655 (100%) | '2025-10-03 14:18:51' · '2026-01-09 17:34:38' · '2026-01-12 08:14:43' |
| `poupanca` | 655 (100%) | 0.0000 |
| `pode_aprazo` | 655 (100%) | 'S' |
| `pode_cartacobranca` | 655 (100%) | 'S' |
| `tabela_preco` | 655 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 655 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 655 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_fone` | 655 (100%) | '(  )    -    ' |
| `avalista_renda` | 655 (100%) | 0.0000 |
| `avalista_cpf` | 654 (100%) | '   .   .   -  ' |
| `razao_social` | 653 (100%) | 'VENDA A VISTA' · 'ANA VIANA' · 'ADAILTOM PASTOR' |
| `obs` | 653 (100%) | 'TELEFONE: \nMIGRAÃAO: SISTEMA INOVA' · 'TELEFONE: (73)3016-2222\nMIGRAÃAO: SISTEMA INOVA' · 'TELEFONE: 7332382027\nMIGRAÃAO: SISTEMA INOVA' |
| `numero_cartao` | 653 (100%) | '00001' · '00002' · '00003' |
| `cep` | 412 (63%) | '45570000' · '45630000' · '45600000' |
| `endereco` | 403 (62%) | 'RUA JOAO EVANGELISTA' · 'RUA JOAO CUNHA FILHO' · 'RUA OSVALD CRUZ' |
| `bairro` | 360 (55%) | 'CENTRO' · 'SANTO ANTONIO' · 'BEIRA RIO' |
| `tel_comercial` | 109 (17%) | '(73)98131-4100' · '(73)98126-0030' · '(73)98102-5162' |
| `cpf_cnpj` | 102 (16%) | '00000000000' · '16241044000143' · '15028822000158' |
| `telefone` | 30 (5%) | '(73)93016-2222' · '(73)93238-2027' · '(73)93238-2690' |
| `ie` | 11 (2%) | '122.883.123' · '009236488' · '55903521' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |
| `rg` | 1 (0%) | '0891667369' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `fornecedor` — 225 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 225 (100%) | 1 · 2 · 3 |
| `id_empresa` | 225 (100%) | 1 |
| `id_estado` | 225 (100%) | 14 · 5 |
| `id_cidade` | 225 (100%) | 184 · 2206 |
| `tipo` | 225 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 225 (100%) | 'SEL' · 'Outros' |
| `nome` | 225 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'V.S.DISTRIBUIDORA LTDA' |
| `razao_social` | 225 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DIMACOL ATACADO 2' |
| `fone` | 225 (100%) | '(  )     -   ' · '(77)93455-3100' · '0034036614740' |
| `fax` | 225 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 225 (100%) | '1' |
| `cnpj_cpf` | 223 (99%) | '00.000.000/0000-00' · '16.163.057/0005-75' · '4620196000178' |
| `codigo` | 223 (99%) | 1 · 5 · 6 |
| `bairro` | 222 (99%) | 'SEM BAIRRO' · 'KM 01' · 'DISTRITO INDUSTRIAL' |
| `ie` | 214 (95%) | '41492064' · '0401403810071' · '083326820' |
| `cep` | 212 (94%) | '46300000' · '38183970' · '29168089' |
| `endereco` | 210 (93%) | 'RODOVIA BA 617 CACULE/IBIASSUCE, S/N' · 'RUA ARAXA, 715' · 'AVENIDA TALMA RODRIGUES RIBEIRO, 1781' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`, `obs`

### `unidade` — 139 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 139 (100%) | 1 · 2 · 3 |
| `descricao` | 139 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 139 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 139 (100%) | '2025-10-03 14:18:51' · '2026-01-12 08:17:56' |
| `ativo` | 139 (100%) | '1' |
| `nome` | 21 (15%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `categoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `comissao` | 1 (100%) | 0.0000 |
| `pode_gourmet` | 1 (100%) | 'SIM' |
| `datahora_alteracao` | 1 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 1 (100%) | '1' |

