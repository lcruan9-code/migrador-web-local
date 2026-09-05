# Gabarito — Galago WEB

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `galagoweb` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GALAGO WEB` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 26.541 |
| `ncm` | 10.567 |
| `pagar` | 1.338 |
| `cest` | 1.223 |
| `categoria` | 451 |
| `fornecedor` | 207 |
| `receber` | 157 |
| `grupotributacao` | 74 |
| `cliente` | 47 |
| `unidade` | 36 |
| `cst` | 23 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **40.666** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 26.541 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 26541 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 26541 (100%) | '1' · '2' · '3' |
| `nome` | 26541 (100%) | 'F.L.V ABACATE KG' · 'ABACAXI KG POTE' · 'ABACAXI KG SUP FACIL' |
| `id_grupotributacao` | 26541 (100%) | 43 · 42 · 54 |
| `id_categoria` | 26541 (100%) | 215 · 125 · 243 |
| `id_cfop` | 26541 (100%) | 289 · 355 |
| `id_cst` | 26541 (100%) | 5 · 9 · 1 |
| `id_ncm` | 26541 (100%) | 141 · 150 · 330 |
| `id_cest` | 26541 (100%) | 1 · 73 · 68 |
| `id_fabricante` | 26541 (100%) | 1 |
| `id_fornecedor` | 26541 (100%) | 1 |
| `id_unidade` | 26541 (100%) | 1 |
| `id_subcategoria` | 26541 (100%) | 1 |
| `id_empresa` | 26541 (100%) | 1 |
| `pode_desconto` | 26541 (100%) | 'S' |
| `pode_fracionado` | 26541 (100%) | 'S' · 'N' |
| `pode_balanca` | 26541 (100%) | 'S' · 'N' |
| `pode_lote` | 26541 (100%) | 'N' |
| `pode_comissao` | 26541 (100%) | 'S' |
| `pode_lerpeso` | 26541 (100%) | 'N' |
| `pode_atualizarncm` | 26541 (100%) | 'S' |
| `datahora_cadastro` | 26541 (100%) | '2024-09-26 09:13:07' · '2024-09-27 09:13:07' · '2024-09-28 09:13:07' |
| `datahora_alteracao` | 26541 (100%) | '2025-09-01 09:17:17' |
| `preco_compra` | 26541 (100%) | 6.3000 · 5.0000 · 4.0000 |
| `valor_compra` | 26541 (100%) | 6.3000 · 5.0000 · 4.0000 |
| `preco_custo` | 26541 (100%) | 6.3000 · 5.0000 · 4.0000 |
| `custo_medio` | 26541 (100%) | 0.0000 |
| `preco_venda` | 26541 (100%) | 8.4900 · 17.9900 · 11.9900 |
| `margem_ideal` | 26541 (100%) | 0.0000 |
| `margem_lucro` | 26541 (100%) | 34.7600 · 259.8000 · 349.7500 |
| `desconto_max` | 26541 (100%) | 0.0000 |
| `preco_venda2` | 26541 (100%) | 0.0000 |
| `margem_lucro2` | 26541 (100%) | 0.0000 |
| `qtd_minimapv2` | 26541 (100%) | 0.0000 |
| `desconto_max2` | 26541 (100%) | 0.0000 |
| `preco_venda3` | 26541 (100%) | 0.0000 |
| `margem_lucro3` | 26541 (100%) | 0.0000 |
| `qtd_minimapv3` | 26541 (100%) | 0.0000 |
| `desconto_max3` | 26541 (100%) | 0.0000 |
| `preco_venda4` | 26541 (100%) | 0.0000 |
| `margem_lucro4` | 26541 (100%) | 0.0000 |
| `qtd_minimapv4` | 26541 (100%) | 0.0000 |
| `desconto_max4` | 26541 (100%) | 0.0000 |
| `preco_antigo` | 26541 (100%) | 0.0000 |
| `valor_frete` | 26541 (100%) | 0.0000 |
| `ipi` | 26541 (100%) | 0.0000 |
| `preco_promocao` | 26541 (100%) | 0.0000 |
| `comissao` | 26541 (100%) | 0.0000 |
| `comissao_valor` | 26541 (100%) | 0.0000 |
| `fidelidade_pontos` | 26541 (100%) | 0.0000 |
| `estoque` | 26541 (100%) | 0.0000 |
| `estoque_minimo` | 26541 (100%) | 0.0000 |
| `estoque_max` | 26541 (100%) | 0.0000 |
| `estoque_tara` | 26541 (100%) | 0.0000 |
| `qtd_embalagem` | 26541 (100%) | 1.0000 |
| `peso_bruto` | 26541 (100%) | 0.0000 |
| `peso_liquido` | 26541 (100%) | 0.0000 |
| `tipo_produto` | 26541 (100%) | 'PRODUTO' · 'SERVICO' |
| `observacoes` | 26541 (100%) | 'CBENEF: GO811003\n\nPRODUTO DE MIGRACAO: 2025-09-01 09:22:3 |
| `rms_med` | 26541 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 26541 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 26541 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 26541 (100%) | 0.0000 |
| `comb_valorpartida` | 26541 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 26541 (100%) | 0.0000 |
| `med_podeatualizar` | 26541 (100%) | 'S' |
| `med_precovendafpop` | 26541 (100%) | 0.0000 |
| `med_margemfpop` | 26541 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 26541 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 26541 (100%) | 0.0000 |
| `med_apresentacaofpop` | 26541 (100%) | 0.0000 |
| `trib_issaliqsaida` | 26541 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 26541 (100%) | 0.0000 · 19.0000 · 12.0000 |
| `trib_icmsaliqredbasecalcsaida` | 26541 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 26541 (100%) | 0.0000 · 12.0000 |
| `trib_ipialiqsaida` | 26541 (100%) | 0.0000 |
| `trib_pissaida` | 26541 (100%) | '07' · '06' · '01' |
| `trib_pisaliqsaida` | 26541 (100%) | 0.0000 · 1.6500 · 7.0000 |
| `trib_cofinssaida` | 26541 (100%) | '07' · '06' · '01' |
| `trib_cofinsaliqsaida` | 26541 (100%) | 0.0000 · 7.6000 · 1.6000 |
| `trib_genero` | 26540 (100%) | '08' · '20' · '07' |
| `trib_ipisaida` | 24229 (91%) | '53' · '49' · '51' |
| `codigo_barras` | 23651 (89%) | '7891032016601' · '7896434920174' · '7896521412001' |
| `ativo` | 18763 (71%) | '1' |
| `referencia` | 733 (3%) | '027' · '013820' · '012424' |
| `origem_produto` | 7 (0%) | '3' · '1' · '2' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.567 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10567 (100%) | 1 · 2 · 3 |
| `codigo` | 10567 (100%) | '00000000' · '00815000' · '01219090' |
| `aliquota_nacional` | 10567 (100%) | 13.4500 · 0.0000 · 13.9500 |
| `aliquota_internacional` | 10567 (100%) | 15.4500 · 0.0000 · 16.7500 |
| `aliquota_estadual` | 10567 (100%) | 19.0000 · 0.0000 · 12.0000 |
| `aliquota_municipal` | 10567 (100%) | 0.0000 |
| `ativo` | 10567 (100%) | '1' |
| `vigenciainicio` | 10509 (99%) | '2025-05-20' |
| `vigenciafim` | 10509 (99%) | '2025-06-30' |
| `chave` | 10509 (99%) | '6A0A76' |
| `versao` | 10509 (99%) | '25.1.F' |
| `descricao` | 9745 (92%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '02' · '05' |

### `pagar` — 1.338 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1338 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1338 (100%) | 1 |
| `id_empresa` | 1338 (100%) | 1 |
| `id_pagamento` | 1338 (100%) | 46 |
| `id_planocontas` | 1338 (100%) | 108 |
| `id_fornecedor` | 1338 (100%) | 194 · 201 · 134 |
| `id_contamovimento` | 1338 (100%) | 1 |
| `tipo` | 1338 (100%) | 'FP' |
| `status` | 1338 (100%) | 'CA' |
| `documento` | 1338 (100%) | '535662-3' · '9400106436' · '9400106307' |
| `lancamento` | 1338 (100%) | '2024-10-27' · '2024-11-09' · '2024-11-11' |
| `emissao` | 1338 (100%) | '2024-10-27 09:15:51' · '2024-11-09 09:15:51' · '2024-11-11 09:15:51' |
| `vencimento` | 1338 (100%) | '2024-10-23' · '2024-11-14' · '2024-11-11' |
| `parcela` | 1338 (100%) | '1/1' |
| `valor_original` | 1338 (100%) | 5499.6500 · 1424.9000 · 1599.0000 |
| `valor` | 1338 (100%) | 5499.6500 · 1424.9000 · 1599.0000 |
| `valor_desc` | 1338 (100%) | 0.0000 |
| `valor_pag` | 1338 (100%) | 0.0000 |
| `juros_pag` | 1338 (100%) | 0.0000 |
| `multa_pag` | 1338 (100%) | 0.0000 |
| `multa` | 1338 (100%) | 0.0000 |
| `juros` | 1338 (100%) | 0.0000 |
| `historico` | 1338 (100%) | 'Migracao: 2025-09-01' |
| `valor_arec` | 1338 (100%) | 0.0000 |
| `obs` | 1338 (100%) | 'Fornecedor: 73-CAFE EXPORT INDUSTRIA E COMERCIO LTDA\nOBS:  · 'Fornecedor: 83-SAO SALVADOR ALIMENTOS S/A\nOBS: ' · 'Fornecedor: 4-QUALITY INDUSTRIA DE ALIMENTOS LTDA\nOBS: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.223 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1223 (100%) | 1 · 2 · 3 |
| `cest` | 1223 (100%) | '0000000' · '0200400' · '0202300' |
| `ncm` | 1223 (100%) | '00000000' · '220720' · '2205' |
| `descricao` | 1219 (100%) | 'PADRAO' · 'Cachaaa e aguardentes' · 'Sangrias e coquetais' |

### `categoria` — 451 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 451 (100%) | 1 · 2 · 3 |
| `nome` | 451 (100%) | 'PADRAO' · 'ABSORVENTES C/ ABAS' · 'ABSORVENTES ESPECIAIS' |
| `comissao` | 451 (100%) | 0.0000 |
| `datahora_alteracao` | 451 (100%) | '2025-07-07 10:57:25' · '2025-09-01 08:36:46' |
| `ativo` | 451 (100%) | 1 |
| `pode_gourmet` | 1 (0%) | 'SIM' |

### `fornecedor` — 207 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 207 (100%) | 1 · 2 · 133 |
| `id_empresa` | 207 (100%) | 1 |
| `id_estado` | 207 (100%) | 14 · 7 · 9 |
| `id_cidade` | 207 (100%) | 184 · 5564 · 5464 |
| `tipo` | 207 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 207 (100%) | 'SEL' · 'Outros' |
| `nome` | 207 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NACIONAL AUTOMACAO COMERCIAL' |
| `razao_social` | 207 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NACIONAL COM. EQUIP P/ AUTOMACAO COMERCIAL LTDA' |
| `bairro` | 207 (100%) | 'SEM BAIRRO' · 'SUDOESTE' · 'AREA DE DESENVOLVIMENTO ECONOM' |
| `fone` | 207 (100%) | '(  )     -   ' · '(  )     -    ' · '(62)93324-1492' |
| `fax` | 207 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 207 (100%) | '1' |
| `cnpj_cpf` | 205 (99%) | '00.000.000/0000-00' · '08.906.799/0003-53' · '27.122.367/0001-34' |
| `endereco` | 205 (99%) | 'CLSW 504 BLOCO B LOJA' · 'AREA ADE CONJUNTO 12' · 'SETOR SIA TRECHO 10' |
| `cep` | 205 (99%) | '70673642' · '71987540' · '71200100' |
| `obs` | 205 (99%) | 'Fone: \nFone-2: \nFax: ' · 'Fone: (62) 3324-1492\nFone-2: \nFax: ' · 'Fone: (61) 3361-7449 \nFone-2: \nFax: ' |
| `numero` | 203 (98%) | '14' · 'SN' · 'S N' |
| `ie` | 13 (6%) | '2733100260' · '0779986900132' · '0749396700150' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `receber` — 157 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 157 (100%) | 1 · 2 · 3 |
| `id_empresa` | 157 (100%) | 1 |
| `id_cliente` | 157 (100%) | 25 · 4 · 13 |
| `id_usuario` | 157 (100%) | 1 |
| `id_cobrador` | 157 (100%) | 1 |
| `id_vendedor` | 157 (100%) | 1 |
| `id_operador` | 157 (100%) | 1 |
| `id_pagamento` | 157 (100%) | 6 |
| `id_planocontas` | 157 (100%) | 28 |
| `id_contamovimento` | 157 (100%) | 1 |
| `tipo` | 157 (100%) | 'FD' |
| `status` | 157 (100%) | 'CA' |
| `documento` | 157 (100%) | '1/1' |
| `n_documento` | 157 (100%) | '138716' · '295166' · '295191' |
| `lancamento` | 157 (100%) | '2025-01-24' · '2025-08-01' · '2025-08-02' |
| `emissao` | 157 (100%) | '2025-01-24 17:20:08' · '2025-08-01 17:20:08' · '2025-08-02 17:20:08' |
| `vencimento` | 157 (100%) | '2025-01-24' · '2025-08-01' · '2025-08-02' |
| `parcela` | 157 (100%) | '1/1' |
| `valor_original` | 157 (100%) | 1434.0100 · 248.1800 · 266.0900 |
| `valor_rec` | 157 (100%) | 0.0000 |
| `juros_rec` | 157 (100%) | 0.0000 |
| `multa_rec` | 157 (100%) | 0.0000 |
| `retencao_rec` | 157 (100%) | 0.0000 |
| `valor_arec` | 157 (100%) | 0.0000 |
| `valor_desconto` | 157 (100%) | 0.0000 |
| `historico` | 157 (100%) | 'migracao: 2025-09-01' |
| `obs` | 157 (100%) | 'Portador: 26-NIVELAR ENGENHARIA LTDA\nOBS: ' · 'Portador: 3-ERINALDO SANTOS LIMA\nOBS: ' · 'Portador: 12-MARIA FRANCISCA SILVA GOMES\nOBS: ' |

_Sempre vazias:_ `id_convenio`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `grupotributacao` — 74 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 74 (100%) | 1 · 2 · 3 |
| `nome` | 74 (100%) | 'GRUPO PADRAO' · '\|Â  CST 00Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 01 * 08Â  /Â  · '\|Â  CST 00Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 01 * 01Â  /Â  |
| `uf` | 74 (100%) | 'PA' · 'GO' |
| `id_estado` | 74 (100%) | 14 · 9 |
| `id_ncm` | 74 (100%) | 1 |
| `id_cest` | 74 (100%) | 1 |
| `id_cst` | 74 (100%) | 14 · 1 · 2 |
| `id_cfop` | 74 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 74 (100%) | 414 |
| `id_cfop_devolucao` | 74 (100%) | 23 |
| `id_cfop_transferencia` | 74 (100%) | 311 |
| `ncm` | 74 (100%) | '00000000' |
| `icms_saida_aliquota` | 74 (100%) | 0.0000 · 19.0000 · 12.0000 |
| `icms_saida_aliquota_red_base_calc` | 74 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 74 (100%) | 0.0000 |
| `icms_pode_desonerado` | 74 (100%) | 'NAO' |
| `pis_saida` | 74 (100%) | '07' · '01' · '04' |
| `pis_saida_aliquota` | 74 (100%) | 0.0000 · 1.5000 · 1.6500 |
| `cofins_saida` | 74 (100%) | '07' · '08' · '01' |
| `cofins_saida_aliquota` | 74 (100%) | 0.0000 · 7.6000 · 1.6500 |
| `ipi_cst` | 74 (100%) | '53' · '99' |
| `ipi_aliquota` | 74 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 74 (100%) | '999' |
| `preco_cmv` | 74 (100%) | 0.0000 |
| `datahora_alteracao` | 74 (100%) | '2025-07-07 10:57:25' · '2025-09-01 09:28:07' |
| `ativo` | 74 (100%) | '1' |
| `genero` | 73 (99%) | '00' |
| `icms_observacao_fiscal` | 73 (99%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 73 (99%) | 0.0000 |
| `icms_desonerado_aliquota` | 73 (99%) | 0.0000 |
| `icms_efetivo_aliquota` | 73 (99%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 73 (99%) | 0.0000 |
| `icms_st_aliquota` | 73 (99%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 73 (99%) | 0.0000 |
| `icms_isencao_aliquota` | 73 (99%) | 0.0000 |
| `icms_iva` | 73 (99%) | 0.0000 |
| `origem` | 7 (9%) | '1' · '8' · '3' |

_Sempre vazias:_ `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `cliente` — 47 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 47 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 47 (100%) | '9' · '1' |
| `nome` | 47 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'TESTE' |
| `numero` | 47 (100%) | 'SN' · '10' · '2' |
| `limite_credito` | 47 (100%) | 0.0000 · 1.0000 · 800.0000 |
| `ativo` | 47 (100%) | '1' |
| `tipo` | 47 (100%) | 'F' · 'J' |
| `id_pais` | 47 (100%) | 34 |
| `id_estado` | 47 (100%) | 22 · 19 · 9 |
| `id_cidade` | 47 (100%) | 51 · 3194 · 5464 |
| `id_estado2` | 47 (100%) | 22 · 19 · 9 |
| `id_cidade2` | 47 (100%) | 51 · 3194 · 5464 |
| `id_empresa` | 47 (100%) | 1 |
| `renda_emp` | 47 (100%) | 0.0000 |
| `renda_conj` | 47 (100%) | 0.0000 |
| `data_cadastro` | 47 (100%) | '2019-09-25' · '2012-08-20' · '2024-09-28' |
| `datahora_alteracao` | 47 (100%) | '2025-07-07 10:57:25' · '2025-09-01 17:23:09' · '2025-09-01 17:23:21' |
| `poupanca` | 47 (100%) | 0.0000 |
| `pode_aprazo` | 47 (100%) | 'S' |
| `pode_cartacobranca` | 47 (100%) | 'S' |
| `tabela_preco` | 47 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 47 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 47 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 47 (100%) | 0.0000 |
| `avalista_cpf` | 46 (98%) | '   .   .   -  ' |
| `avalista_fone` | 46 (98%) | '(  )    -    ' |
| `cpf_cnpj` | 45 (96%) | '00000000000' · '61204843376' · '06814731185' |
| `razao_social` | 45 (96%) | 'TESTE' · 'ERINALDO SANTOS LIMA' · 'VALDEMAR DE SOUSA SOARES' |
| `obs` | 45 (96%) | 'Fone: \nFone-2: \nFax: \nSISTEMA GALAGO WEB' · 'Fone: 61 85498950\nFone-2: \nFax: \nSISTEMA GALAGO WEB' · 'Fone: 6232269064\nFone-2: \nFax: \nSISTEMA GALAGO WEB' |
| `numero_cartao` | 45 (96%) | '1' · '3' · '4' |
| `cep` | 9 (19%) | '72918074' · '72405610' · '72917567' |
| `endereco` | 8 (17%) | 'SETOR 10RUA 9 CONJ 5 LOTE' · 'QUADRA F-07 LOTE 06 SALA 02' · 'ESPECIAL 1, LADO LESTE,' |
| `nascimento_adi` | 8 (17%) | '2004-10-10' · '1997-12-24' · '2006-02-13' |
| `bairro` | 6 (13%) | 'MANSOES TIJUCA' · 'SETOR CENTRAL (GAMA)' · 'JARDIM BRASILIA II' |
| `ie` | 4 (9%) | '105019887' · '780020500109' · '20.176.193 9' |
| `im` | 4 (9%) | '105019887' · '780020500109' · '20.176.193-9' |
| `rg` | 4 (9%) | '3291235' · '0000000' · '5963652' |
| `sexo_adi` | 3 (6%) | ' ' |
| `estcivil_adi` | 3 (6%) | ' ' |
| `endereco2` | 1 (2%) | 'QUADRA F-07 N 06 LOTE 06 SALA 02' |
| `cep2` | 1 (2%) | '72.918-074' |
| `bairro2` | 1 (2%) | 'MANSOES TIJUCA ' |

_Sempre vazias:_ `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `numero2`, `referencia2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+28)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2025-07-07 10:57:25' |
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

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-07-07 10:57:25' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-07-07 10:57:25' |
| `ativo` | 1 (100%) | '1' |

