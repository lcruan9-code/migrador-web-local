# Gabarito — HOS

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `hos` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\HOS` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 127.098 |
| `ncm` | 10.554 |
| `fabricante` | 4.256 |
| `fornecedor` | 2.516 |
| `cest` | 1.127 |
| `cliente` | 440 |
| `subcategoria` | 83 |
| `unidade` | 43 |
| `categoria` | 36 |
| `cst` | 23 |
| `grupotributacao` | 15 |
| **TOTAL** | **146.191** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 127.098 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 127098 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 127098 (100%) | '1' · '2' · '3' |
| `nome` | 127098 (100%) | 'ORENCIA S 250 MG SOL INJ' · 'ORENCIA 125 MG/ML SOL INJ CT 1 SER PREENCHIDA' · 'ORENCIA 125 MG/ML SOL INJ CT 4 SER PREENCHIDA' |
| `id_grupotributacao` | 127098 (100%) | 12 · 11 · 14 |
| `id_categoria` | 127098 (100%) | 21 · 27 · 30 |
| `id_cfop` | 127098 (100%) | 355 · 289 |
| `id_cst` | 127098 (100%) | 22 · 15 · 14 |
| `id_ncm` | 127098 (100%) | 321 · 295 · 281 |
| `id_cest` | 127098 (100%) | 66 · 67 · 68 |
| `id_fabricante` | 127098 (100%) | 603 · 662 · 1264 |
| `id_fornecedor` | 127098 (100%) | 1 |
| `id_unidade` | 127098 (100%) | 1 · 4 · 9 |
| `id_subcategoria` | 127098 (100%) | 51 · 28 · 36 |
| `id_empresa` | 127098 (100%) | 1 |
| `pode_desconto` | 127098 (100%) | 'S' |
| `pode_fracionado` | 127098 (100%) | 'N' |
| `pode_balanca` | 127098 (100%) | 'N' |
| `pode_lote` | 127098 (100%) | 'N' |
| `pode_comissao` | 127098 (100%) | 'S' |
| `pode_lerpeso` | 127098 (100%) | 'N' |
| `pode_atualizarncm` | 127098 (100%) | 'S' |
| `datahora_cadastro` | 127098 (100%) | '2016-02-05 10:29:31' · '2022-12-29 10:29:31' · '2024-07-24 10:43:49' |
| `datahora_alteracao` | 127098 (100%) | '2024-07-24 10:43:52' · '2024-07-24 11:20:49' |
| `preco_compra` | 127098 (100%) | 0.0100 · 1599.8500 · 47.4900 |
| `valor_compra` | 127098 (100%) | 0.0100 · 1599.8500 · 47.4900 |
| `preco_custo` | 127098 (100%) | 0.0100 · 1599.8500 · 47.4900 |
| `custo_medio` | 127098 (100%) | 0.0100 · 15.1700 · 28.5300 |
| `preco_venda` | 127098 (100%) | 0.0100 · 2211.6800 · 65.6400 |
| `margem_ideal` | 127098 (100%) | 0.0000 |
| `margem_lucro` | 127098 (100%) | 0.0000 · 38.2400 · 38.2200 |
| `desconto_max` | 127098 (100%) | 22.0000 · 20.0000 · 15.0000 |
| `preco_venda2` | 127098 (100%) | 0.0000 |
| `margem_lucro2` | 127098 (100%) | 0.0000 |
| `qtd_minimapv2` | 127098 (100%) | 0.0000 |
| `desconto_max2` | 127098 (100%) | 0.0000 |
| `preco_venda3` | 127098 (100%) | 0.0000 |
| `margem_lucro3` | 127098 (100%) | 0.0000 |
| `qtd_minimapv3` | 127098 (100%) | 0.0000 |
| `desconto_max3` | 127098 (100%) | 0.0000 |
| `preco_venda4` | 127098 (100%) | 0.0000 · 40.2700 · 3031.6900 |
| `margem_lucro4` | 127098 (100%) | 0.0000 · 622.9800 · 45974.3200 |
| `qtd_minimapv4` | 127098 (100%) | 0.0000 |
| `desconto_max4` | 127098 (100%) | 0.0000 |
| `preco_antigo` | 127098 (100%) | 0.0000 |
| `valor_frete` | 127098 (100%) | 0.0000 |
| `ipi` | 127098 (100%) | 0.0000 |
| `preco_promocao` | 127098 (100%) | 0.0000 · 40.8500 · 4.5000 |
| `comissao` | 127098 (100%) | 0.0000 · 5.0000 · 2.5000 |
| `comissao_valor` | 127098 (100%) | 0.0000 |
| `fidelidade_pontos` | 127098 (100%) | 0.0000 |
| `estoque` | 127098 (100%) | 0.0000 |
| `estoque_minimo` | 127098 (100%) | 0.0000 · 1.0000 · 4.0000 |
| `estoque_max` | 127098 (100%) | 0.0000 · 1.0000 · 5.0000 |
| `estoque_tara` | 127098 (100%) | 0.0000 |
| `qtd_embalagem` | 127098 (100%) | 1.0000 · 5.0000 · 20.0000 |
| `peso_bruto` | 127098 (100%) | 0.0000 |
| `peso_liquido` | 127098 (100%) | 0.0000 |
| `tipo_produto` | 127098 (100%) | 'PRODUTO' |
| `observacoes` | 127098 (100%) | 'APRESENTAcao: 250 MG PO LIOF INJ CT FA + SER DESC\nTERAPEUT · 'APRESENTAcao: 125 MG/ML SOL INJ CT 1 SER PREENCHIDA\nTERAPE · 'APRESENTAcao: 125 MG/ML SOL INJ CT 4 SER PREENCHIDA\nTERAPE |
| `rms_med` | 127098 (100%) | '1.0180.0390.001-9' · '1.0180.0390.002-7' · '1.0180.0390.003-5' |
| `comb_percentualgaspetroleo` | 127098 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 127098 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 127098 (100%) | 0.0000 |
| `comb_valorpartida` | 127098 (100%) | 0.0000 |
| `med_usoprolongado` | 127098 (100%) | 'NAO' · 'SIM' |
| `med_podeatualizar` | 127098 (100%) | 'S' |
| `med_precovendafpop` | 127098 (100%) | 0.0000 · 7.8000 · 8.9900 |
| `med_margemfpop` | 127098 (100%) | 0.0000 |
| `med_apresentacaofpop` | 127098 (100%) | 0.0000 |
| `trib_issaliqsaida` | 127098 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 127098 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 127098 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 127098 (100%) | 0.0000 |
| `trib_ipisaida` | 127098 (100%) | '53' |
| `trib_ipialiqsaida` | 127098 (100%) | 0.0000 |
| `trib_pissaida` | 127098 (100%) | '04' · '01' · '07' |
| `trib_pisaliqsaida` | 127098 (100%) | 0.0000 · 1.6500 |
| `trib_cofinssaida` | 127098 (100%) | '04' · '01' · '07' |
| `trib_cofinsaliqsaida` | 127098 (100%) | 0.0000 · 7.6000 |
| `trib_genero` | 127098 (100%) | '30' · '21' · '35' |
| `ativo` | 127086 (100%) | '1' |
| `codigo_barras` | 127084 (100%) | '7896016806469' · '7896016807442' · '7896016807466' |
| `descricao` | 48139 (38%) | 'ABATACEPTE' · 'ABCIXIMAB' · 'ACARBOSE' |
| `med_classeterapeutica` | 4176 (3%) | 'CONTROLE ESPECIAL' · ' ' |
| `referencia` | 329 (0%) | '7896316101424' · '7899095201330' · '7896006202660' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_precovendafpopbolsafamilia` | 1 (0%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 1 (0%) | 0.0000 |
| `origem_produto` | 1 (0%) | '1' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.554 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10554 (100%) | 1 · 2 · 3 |
| `codigo` | 10554 (100%) | '00000000' · '04011010' · '04015021' |
| `aliquota_nacional` | 10554 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10554 (100%) | 6.2000 · 23.0300 · 30.2800 |
| `aliquota_estadual` | 10554 (100%) | 0.0000 · 12.0000 · 18.0000 |
| `aliquota_municipal` | 10554 (100%) | 0.0000 |
| `ativo` | 10554 (100%) | '1' |
| `vigenciainicio` | 10458 (99%) | '2024-05-20' |
| `vigenciafim` | 10458 (99%) | '2024-06-30' |
| `chave` | 10458 (99%) | '691A69' |
| `versao` | 10458 (99%) | '24.1.E' |
| `descricao` | 9914 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `fabricante` — 4.256 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4256 (100%) | 1 · 2 · 3 |
| `nome` | 4256 (100%) | 'PADRAO' · '05836881/0001-07' · '101 DO BRASIL INDUSTRIAL' |
| `datahora_alteracao` | 4256 (100%) | '2024-06-26 15:30:26' · '2024-07-24 09:29:31' |
| `ativo` | 4256 (100%) | '1' |

### `fornecedor` — 2.516 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2516 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2516 (100%) | 1 |
| `id_estado` | 2516 (100%) | 14 · 24 · 9 |
| `id_cidade` | 2516 (100%) | 184 · 3896 · 3796 |
| `tipo` | 2516 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 2516 (100%) | 'SEL' · 'Outros' |
| `nome` | 2516 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DIMED' |
| `fone` | 2516 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 2516 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 2516 (100%) | '1' |
| `obs` | 2514 (100%) | 'FONE: \nFAX: ' · 'FONE: 434-8899\nFAX:  ' · 'FONE: 457-3999\nFAX: 457-3196' |
| `endereco` | 2037 (81%) | 'R BARONEZA DE JAPY, 264' · 'VIA ANCHIETA, KM 13,5 CXP 5224' · 'R MANOEL DOMIN. OLIVEIRA, 360' |
| `cnpj_cpf` | 1946 (77%) | '00.000.000/0000-00' · '77.059.835/0001-41' · '65.310.785/0001-44' |
| `razao_social` | 1926 (77%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DIMED' |
| `bairro` | 1779 (71%) | 'SEM BAIRRO' · 'CENTRO' · 'RUDGE RAMOS' |
| `cep` | 1492 (59%) | '31980000' · '38402329' · '35585000' |
| `ie` | 1175 (47%) | '0620094660092' · '7020270720090' · '5057827920060' |
| `email_site` | 830 (33%) | ' ' · 'WWW.PHARMASPECIAL.COM.BR' · 'VENDAS@VITALESPECIALIDADES.COM.BR' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `cest` — 1.127 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1127 (100%) | 1 · 2 · 3 |
| `cest` | 1127 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1127 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1109 (98%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `cliente` — 440 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 440 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 440 (100%) | '9' |
| `nome` | 440 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR' |
| `numero` | 440 (100%) | 'SN' · '170' · '124' |
| `limite_credito` | 440 (100%) | 0.0000 · 60.0000 · 300.0000 |
| `ativo` | 440 (100%) | '1' |
| `tipo` | 440 (100%) | 'F' · 'J' |
| `id_pais` | 440 (100%) | 34 |
| `id_estado` | 440 (100%) | 22 · 11 |
| `id_cidade` | 440 (100%) | 51 · 2440 · 2559 |
| `id_estado2` | 440 (100%) | 22 · 11 |
| `id_cidade2` | 440 (100%) | 51 · 2440 · 2559 |
| `id_empresa` | 440 (100%) | 1 |
| `renda_emp` | 440 (100%) | 0.0000 |
| `renda_conj` | 440 (100%) | 0.0000 |
| `data_cadastro` | 440 (100%) | '2019-09-25' · '2021-09-14' · '1993-08-13' |
| `datahora_alteracao` | 440 (100%) | '2024-06-26 15:30:26' · '2024-07-24 10:41:33' · '2024-07-24 11:19:04' |
| `poupanca` | 440 (100%) | 0.0000 |
| `pode_aprazo` | 440 (100%) | 'S' |
| `pode_cartacobranca` | 440 (100%) | 'S' |
| `tabela_preco` | 440 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 440 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 440 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 440 (100%) | 0.0000 |
| `obs` | 438 (100%) | 'FONE: \nCEL: 0' · 'FONE: \nCEL: 34' · 'FONE: \nCEL: (21)99673-8943' |
| `nascimento_adi` | 438 (100%) | '2000-01-01' · '1993-08-13' · '1999-01-13' |
| `numero_cartao` | 438 (100%) | '1' · '4' · '5' |
| `avalista_cpf` | 437 (99%) | '   .   .   -  ' |
| `avalista_fone` | 437 (99%) | '(  )    -    ' |
| `endereco` | 402 (91%) | 'RUA JAGUARUNDI' · 'INHABU XITAN' · 'CUTIA' |
| `bairro` | 390 (89%) | 'SEM BAIRRO' · 'JARDIM PATRICIA' · 'DONA ZULMIRA' |
| `cep` | 226 (51%) | '38400000' · '38414123' · '38414078' |
| `rg` | 195 (44%) | '4862322' · '3454879' · '7874281' |
| `telefone` | 170 (39%) | '(21)99673-8943' · '(21)99152-7460' · '(21)93217-3125' |
| `cpf_cnpj` | 66 (15%) | '00000000000' · '12636766693' · '12764956681' |
| `tel_comercial` | 17 (4%) | '(34)93217-2430' · '(34)93255-1685' · '(34)93210-1141' |
| `razao_social` | 8 (2%) | 'STOCKFARMA LTDA - EPP' · 'DISTRIBUIDORA DE MEDICAMENTOS SANTA CRUZ LTDA' · 'FARMIX DISTR. DE MEDICAMENTOS EIRELI' |
| `sexo_adi` | 5 (1%) | ' ' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `email_adi` | 3 (1%) | 'escolamunicipalboavista@yahoo.com.br' · 'escola.franceabadia@yahoo.com.br' · 'emei.mansour@sme.udi.br' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `referencia`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+30)_

### `subcategoria` — 83 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 83 (100%) | 1 · 2 · 3 |
| `id_categoria` | 83 (100%) | 1 |
| `nome` | 83 (100%) | 'PADRAO' · 'ACESSORIOS' · 'ALIMENTO INFANTIL' |
| `datahora_alteracao` | 83 (100%) | '2024-06-26 15:30:26' · '2024-07-24 08:52:34' |
| `ativo` | 83 (100%) | 1 |

### `unidade` — 43 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 43 (100%) | 1 · 2 · 3 |
| `descricao` | 43 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 43 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 43 (100%) | '2024-06-26 15:30:26' · '2024-07-24 09:35:23' |
| `ativo` | 43 (100%) | '1' |
| `nome` | 21 (49%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `nome` | 36 (100%) | 'PADRAO' · 'ALIMENTOS' · 'BEBIDA' |
| `comissao` | 36 (100%) | 0.0000 |
| `pode_gourmet` | 36 (100%) | 'SIM' |
| `datahora_alteracao` | 36 (100%) | '2024-06-26 15:30:26' · '2024-07-24 09:44:28' |
| `ativo` | 36 (100%) | 1 |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `grupotributacao` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE |
| `uf` | 15 (100%) | 'PA' · 'MG' |
| `id_estado` | 15 (100%) | 14 · 11 |
| `id_ncm` | 15 (100%) | 1 |
| `id_cest` | 15 (100%) | 1 |
| `id_cst` | 15 (100%) | 14 · 15 · 22 |
| `id_cfop` | 15 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 15 (100%) | 414 |
| `id_cfop_devolucao` | 15 (100%) | 23 |
| `id_cfop_transferencia` | 15 (100%) | 311 |
| `ncm` | 15 (100%) | '00000000' |
| `icms_saida_aliquota` | 15 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 15 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 15 (100%) | 0.0000 |
| `pis_saida` | 15 (100%) | '07' · '01' · '04' |
| `pis_saida_aliquota` | 15 (100%) | 0.0000 · 1.6500 |
| `cofins_saida` | 15 (100%) | '07' · '01' · '04' |
| `cofins_saida_aliquota` | 15 (100%) | 0.0000 · 7.6000 |
| `ipi_cst` | 15 (100%) | '53' |
| `ipi_aliquota` | 15 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 15 (100%) | '999' |
| `preco_cmv` | 15 (100%) | 0.0000 |
| `datahora_alteracao` | 15 (100%) | '2024-06-26 15:30:26' · '2024-07-24 11:14:22' |
| `ativo` | 15 (100%) | '1' |
| `genero` | 14 (93%) | '00' |
| `icms_observacao_fiscal` | 14 (93%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 14 (93%) | 0.0000 |
| `icms_pode_desonerado` | 14 (93%) | 'NAO' |
| `icms_desonerado_aliquota` | 14 (93%) | 0.0000 |
| `icms_efetivo_aliquota` | 14 (93%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 14 (93%) | 0.0000 |
| `icms_st_aliquota` | 14 (93%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 14 (93%) | 0.0000 |
| `icms_isencao_aliquota` | 14 (93%) | 0.0000 |
| `icms_iva` | 14 (93%) | 0.0000 |
| `origem` | 1 (7%) | '1' |

_Sempre vazias:_ `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

