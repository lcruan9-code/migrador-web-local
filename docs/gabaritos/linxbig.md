# Gabarito — LINX BIG

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `linxbig` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\LINX_BIG` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS BANCO DE DADOS.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 180.864 |
| `ncm` | 10.652 |
| `fabricante` | 5.840 |
| `ajusteestoque` | 4.150 |
| `estoquesaldo` | 4.150 |
| `estoque` | 4.150 |
| `cest` | 1.244 |
| `categoria` | 148 |
| `pagar` | 88 |
| `receber` | 60 |
| `subcategoria` | 49 |
| `unidade` | 37 |
| `fornecedor` | 34 |
| `cst` | 23 |
| `grupotributacao` | 15 |
| `cliente` | 6 |
| **TOTAL** | **211.510** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 180.864 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 180864 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 180864 (100%) | '1' · '2' · '3' |
| `nome` | 180864 (100%) | 'PARACETAMOL>>>>> 500 MG PO C/ 1 ENV 5 G' · 'CLORIDRATO DE LOPERAMIDA>>>>> 2 MG C/ 4 CP' · 'SALIPIRIN>>>>> 100 MG INF C/ 10 CP' |
| `id_grupotributacao` | 180864 (100%) | 5 · 6 · 4 |
| `id_categoria` | 180864 (100%) | 76 · 112 · 113 |
| `id_cfop` | 180864 (100%) | 289 · 355 |
| `id_cst` | 180864 (100%) | 15 · 22 · 16 |
| `id_ncm` | 180864 (100%) | 447 · 459 · 432 |
| `id_cest` | 180864 (100%) | 6 · 8 · 11 |
| `id_fabricante` | 180864 (100%) | 4489 · 3022 · 2266 |
| `id_fornecedor` | 180864 (100%) | 1 |
| `id_unidade` | 180864 (100%) | 37 |
| `id_subcategoria` | 180864 (100%) | 36 · 25 · 3 |
| `id_empresa` | 180864 (100%) | 1 |
| `pode_desconto` | 180864 (100%) | 'S' |
| `pode_fracionado` | 180864 (100%) | 'N' |
| `pode_balanca` | 180864 (100%) | 'N' |
| `pode_lote` | 180864 (100%) | 'N' |
| `pode_comissao` | 180864 (100%) | 'S' |
| `pode_lerpeso` | 180864 (100%) | 'N' |
| `pode_atualizarncm` | 180864 (100%) | 'S' |
| `datahora_cadastro` | 180864 (100%) | '2021-07-16 15:49:19' · '2021-08-26 15:49:19' · '2021-08-27 15:49:19' |
| `datahora_alteracao` | 180864 (100%) | '2025-06-27 15:50:43' |
| `preco_compra` | 180864 (100%) | 0.0100 · 0.8200 · 0.8600 |
| `valor_compra` | 180864 (100%) | 0.0100 · 0.8200 · 0.8600 |
| `preco_custo` | 180864 (100%) | 0.0100 · 0.8200 · 0.8600 |
| `custo_medio` | 180864 (100%) | 0.0000 |
| `preco_venda` | 180864 (100%) | 0.0100 · 2.9900 · 1.0900 |
| `margem_ideal` | 180864 (100%) | 0.0000 |
| `margem_lucro` | 180864 (100%) | 0.0000 · 29800.0000 · 32.9268 |
| `desconto_max` | 180864 (100%) | 0.0000 · 3.0000 |
| `preco_venda2` | 180864 (100%) | 0.0000 · 0.4500 · 0.9800 |
| `margem_lucro2` | 180864 (100%) | 0.0000 · 2861.2805 · 422.0000 |
| `qtd_minimapv2` | 180864 (100%) | 0.0000 |
| `desconto_max2` | 180864 (100%) | 0.0000 |
| `preco_venda3` | 180864 (100%) | 0.0000 · 0.0100 · 26.4900 |
| `margem_lucro3` | 180864 (100%) | 0.0000 · 430.8617 |
| `qtd_minimapv3` | 180864 (100%) | 0.0000 |
| `desconto_max3` | 180864 (100%) | 0.0000 |
| `preco_venda4` | 180864 (100%) | 0.0000 |
| `margem_lucro4` | 180864 (100%) | 0.0000 |
| `qtd_minimapv4` | 180864 (100%) | 0.0000 |
| `desconto_max4` | 180864 (100%) | 0.0000 |
| `preco_antigo` | 180864 (100%) | 0.0000 |
| `valor_frete` | 180864 (100%) | 0.0000 |
| `ipi` | 180864 (100%) | 0.0000 |
| `preco_promocao` | 180864 (100%) | 0.0000 · 2.7300 · 3.4700 |
| `comissao` | 180864 (100%) | 0.0000 |
| `comissao_valor` | 180864 (100%) | 0.0000 |
| `fidelidade_pontos` | 180864 (100%) | 0.0000 |
| `estoque` | 180864 (100%) | 0.0000 · 10.0000 · 30.0000 |
| `estoque_minimo` | 180864 (100%) | 0.0000 |
| `estoque_max` | 180864 (100%) | 0.0000 |
| `estoque_tara` | 180864 (100%) | 0.0000 |
| `qtd_embalagem` | 180864 (100%) | 50.0000 · 20.0000 · 10.0000 |
| `peso_bruto` | 180864 (100%) | 0.0000 |
| `peso_liquido` | 180864 (100%) | 0.0000 |
| `tipo_produto` | 180864 (100%) | 'PRODUTO' |
| `observacoes` | 180864 (100%) | 'DCB: 6827\nVALIDADE: \n\nPRODUTO DE MIGRACAO: 2025-06-27 16 · 'DCB: 5405\nVALIDADE: \n\nPRODUTO DE MIGRACAO: 2025-06-27 16 · 'DCB: 89\nVALIDADE: \n\nPRODUTO DE MIGRACAO: 2025-06-27 16:3 |
| `rms_med` | 180864 (100%) | '1.2568.0189.002-4' · '1.0535.0159.003-6' · '1.5423.0034.001-2' |
| `comb_percentualgaspetroleo` | 180864 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 180864 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 180864 (100%) | 0.0000 |
| `comb_valorpartida` | 180864 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 180864 (100%) | 0.0000 |
| `med_podeatualizar` | 180864 (100%) | 'S' |
| `med_precovendafpop` | 180864 (100%) | 0.0000 |
| `med_margemfpop` | 180864 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 180864 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 180864 (100%) | 0.0000 |
| `med_apresentacaofpop` | 180864 (100%) | 0.0000 |
| `trib_issaliqsaida` | 180864 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 180864 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 180864 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 180864 (100%) | 0.0000 |
| `trib_ipisaida` | 180864 (100%) | '53' |
| `trib_ipialiqsaida` | 180864 (100%) | 0.0000 |
| `trib_pissaida` | 180864 (100%) | '04' · '06' · '01' |
| `trib_pisaliqsaida` | 180864 (100%) | 0.0000 |
| `trib_cofinssaida` | 180864 (100%) | '04' · '06' · '01' |
| `trib_cofinsaliqsaida` | 180864 (100%) | 0.0000 |
| `trib_genero` | 180849 (100%) | '30' · '34' · '33' |
| `codigo_barras` | 180838 (100%) | '7898148293605' · '7898060132624' · '7899095220089' |
| `tabela_med` | 180440 (100%) | 'LIBERADO' · 'CONTROLADO' |
| `tipo_med` | 180322 (100%) | 'NEGATIVA' · 'POSITIVA' · 'OUTROS' |
| `referencia` | 30770 (17%) | '0000072270028' · '0000000125345' · '0000000165129' |
| `descricao` | 25020 (14%) | 'ACIDO ACETILSALICILICO' · 'DIMETICONA' · 'DIPIRONA SODICA+MUCATO DE ISOMETEPTENO+CAFEINA' |
| `ativo` | 23164 (13%) | '1' |
| `portaria_med` | 2585 (1%) | 'R. AZUL: B1' · 'R. BRANCA: C1' · 'R. BRANCA: C5' |
| `data_promocaoinicial` | 1998 (1%) | '2021-01-01' · '2021-10-07' · '2004-01-01' |
| `data_promocaofinal` | 1998 (1%) | '2022-02-01' · '2021-10-30' · '2021-10-31' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `linha_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.652 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10652 (100%) | 1 · 2 · 3 |
| `codigo` | 10652 (100%) | '00000000' · '10019090' · '10030091' |
| `aliquota_nacional` | 10652 (100%) | 13.4500 · 0.0000 · 15.6500 |
| `aliquota_internacional` | 10652 (100%) | 15.4500 · 0.0000 · 18.4000 |
| `aliquota_estadual` | 10652 (100%) | 19.0000 · 0.0000 · 7.0000 |
| `aliquota_municipal` | 10652 (100%) | 0.0000 |
| `ativo` | 10652 (100%) | '1' |
| `vigenciainicio` | 10509 (99%) | '2025-04-20' |
| `vigenciafim` | 10509 (99%) | '2025-05-31' |
| `chave` | 10509 (99%) | '8AFAC7' |
| `versao` | 10509 (99%) | '25.1.E' |
| `descricao` | 9095 (85%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '02' · '05' |

### `fabricante` — 5.840 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5840 (100%) | 1 · 2 · 3 |
| `nome` | 5840 (100%) | 'PADRAO' · '1ML DESIGN & MILK-B (ANALEA)' · '2GO NUTRICAO SAUDAVEL' |
| `datahora_alteracao` | 5840 (100%) | '2024-12-09 15:45:21' · '2025-06-27 11:01:21' |
| `ativo` | 5840 (100%) | '1' |

### `ajusteestoque` — 4.150 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4150 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4150 (100%) | 1 |
| `id_localestoque` | 4150 (100%) | 1 |
| `id_produto` | 4150 (100%) | 100001 · 100003 · 100004 |
| `id_usuario` | 4150 (100%) | 1 |
| `estoque_desejado` | 4150 (100%) | 10.0000 · 30.0000 · 58.0000 |
| `estoque_antigo` | 4150 (100%) | 0.0000 |
| `diferenca` | 4150 (100%) | 10.0000 · 30.0000 · 58.0000 |
| `data_hora` | 4150 (100%) | '2025-06-27 15:35:16' |
| `obs` | 4150 (100%) | 'MIGRACAO' |
| `status` | 4150 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.150 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4150 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4150 (100%) | 1 |
| `id_produto` | 4150 (100%) | 100001 · 100003 · 100004 |
| `id_localestoque` | 4150 (100%) | 1 |
| `quantidade` | 4150 (100%) | 10.0000 · 30.0000 · 58.0000 |
| `datahora_alteracao` | 4150 (100%) | '2025-06-27 15:35:16' |

### `estoque` — 4.150 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4150 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4150 (100%) | 1 |
| `id_localestoque` | 4150 (100%) | 1 |
| `id_controle` | 4150 (100%) | 1 · 2 · 3 |
| `id_produto` | 4150 (100%) | 100001 · 100003 · 100004 |
| `quantidade` | 4150 (100%) | 10.0000 · 30.0000 · 58.0000 |
| `data_hora` | 4150 (100%) | '2025-06-27 15:35:16' |
| `operacao` | 4150 (100%) | 'E' |
| `tipo` | 4150 (100%) | 'AE' |
| `descricao_tipo` | 4150 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4150 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.244 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1244 (100%) | 1 · 2 · 3 |
| `cest` | 1244 (100%) | '0000000' · '1300100' · '1300101' |
| `ncm` | 1244 (100%) | '00000000' · '3003' · '30066000' |
| `descricao` | 1234 (99%) | 'PADRAO' · 'Medicamentos de referancia - positiva, exceto para uso vete · 'Medicamentos de referancia - negativa, exceto para uso vete |

### `categoria` — 148 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 148 (100%) | 1 · 2 · 3 |
| `nome` | 148 (100%) | 'PADRAO' · 'ANTCONCEPCIONAL' · 'CALMANTE' |
| `comissao` | 148 (100%) | 0.0000 |
| `pode_gourmet` | 148 (100%) | 'SIM' |
| `datahora_alteracao` | 148 (100%) | '2024-12-09 15:45:21' · '2025-06-27 10:50:01' |
| `ativo` | 148 (100%) | 1 |

### `pagar` — 88 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 88 (100%) | 1 · 2 · 3 |
| `id_usuario` | 88 (100%) | 1 |
| `id_empresa` | 88 (100%) | 1 |
| `id_pagamento` | 88 (100%) | 46 |
| `id_planocontas` | 88 (100%) | 108 |
| `id_fornecedor` | 88 (100%) | 24 · 25 · 28 |
| `id_contamovimento` | 88 (100%) | 1 |
| `tipo` | 88 (100%) | 'FP' |
| `status` | 88 (100%) | 'CA' |
| `documento` | 88 (100%) | '00' |
| `lancamento` | 88 (100%) | '2025-03-18' · '2025-03-31' · '2025-04-10' |
| `emissao` | 88 (100%) | '2025-03-18 11:33:00' · '2025-03-31 11:33:00' · '2025-04-10 11:33:00' |
| `vencimento` | 88 (100%) | '2025-06-17' · '2025-06-09' · '2025-06-10' |
| `parcela` | 88 (100%) | '3/3' · '4/4' · '2/2' |
| `valor_original` | 88 (100%) | 208.6600 · 488.6600 · 40.4500 |
| `valor` | 88 (100%) | 208.6600 · 488.6600 · 40.4500 |
| `historico` | 88 (100%) | 'MIGRACAO LINX BIG: 2025-06-27 11:33:00' |
| `obs` | 88 (100%) | 'HISTORICO: \nNF-e: 262872\nDUPLICATA: 003\nBOLETO: ' · 'HISTORICO: \nNF-e: 516855\nDUPLICATA: 004\nBOLETO: ' · 'HISTORICO: \nNF-e: 264136\nDUPLICATA: 002\nBOLETO: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `receber` — 60 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 60 (100%) | 1 · 2 · 3 |
| `id_empresa` | 60 (100%) | 1 |
| `id_cliente` | 60 (100%) | 4 · 6 |
| `id_usuario` | 60 (100%) | 1 |
| `id_cobrador` | 60 (100%) | 1 |
| `id_vendedor` | 60 (100%) | 1 |
| `id_operador` | 60 (100%) | 1 |
| `id_pagamento` | 60 (100%) | 6 |
| `id_planocontas` | 60 (100%) | 29 |
| `id_contamovimento` | 60 (100%) | 1 |
| `id_convenio` | 60 (100%) | 1 |
| `tipo` | 60 (100%) | 'FD' |
| `status` | 60 (100%) | 'CA' |
| `documento` | 60 (100%) | '1370' · '1383' · '1452' |
| `lancamento` | 60 (100%) | '2025-04-24' · '2025-04-29' · '2025-05-08' |
| `emissao` | 60 (100%) | '2025-04-24 08:19:56' · '2025-04-24 11:55:37' · '2025-04-29 11:36:58' |
| `vencimento` | 60 (100%) | '2025-04-24' · '2025-04-29' · '2025-05-08' |
| `parcela` | 60 (100%) | '1/1' |
| `valor_original` | 60 (100%) | 31.0000 · 17.0000 · 24.0000 |
| `historico` | 60 (100%) | 'MIGRACAO LINX BIG: 2025-06-27 11:32:47' |
| `obs` | 60 (100%) | 'PRODUTO: 180668\nQUANTIDADE: 1\nLANCAMENTO: 1656' · 'PRODUTO: 117986\nQUANTIDADE: 1\nLANCAMENTO: 1656' · 'PRODUTO: 180425\nQUANTIDADE: 2\nLANCAMENTO: 1674' |

_Sempre vazias:_ `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `subcategoria` — 49 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 49 (100%) | 1 · 2 · 3 |
| `id_categoria` | 49 (100%) | 1 |
| `nome` | 49 (100%) | 'PADRAO' · 'ANTCONCEPCIONAL' · 'COLETOR' |
| `datahora_alteracao` | 49 (100%) | '2024-12-09 15:45:21' · '2025-06-27 10:53:24' |
| `ativo` | 49 (100%) | 1 |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 37 (100%) | '2024-12-09 15:45:21' · '2025-06-27 10:58:50' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 21 (57%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 34 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 34 (100%) | 1 · 2 · 3 |
| `id_empresa` | 34 (100%) | 1 |
| `id_estado` | 34 (100%) | 14 · 26 · 9 |
| `id_cidade` | 34 (100%) | 184 · 4552 · 4457 |
| `tipo` | 34 (100%) | 'J' |
| `tipo_fornecedor` | 34 (100%) | 'SEL' · 'Outros' |
| `nome` | 34 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISTRIBUIDORA DE MEDICAMENTOS SANTA CRUZ LTDA' |
| `razao_social` | 34 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISTRIBUIDORA DE MEDICAMENTOS SANTA CRUZ LTDA' |
| `cnpj_cpf` | 34 (100%) | '00.000.000/0000-00' · '61.940.292/0058-72' · '00.577.604/0003-67' |
| `fone` | 34 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 34 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 34 (100%) | '1' |
| `bairro` | 32 (94%) | 'SEM BAIRRO' · 'FAZENDA SANTO ANTONIO' · 'SAO FRANCISCO' |
| `endereco` | 32 (94%) | 'TENENTE LEOVEGILDO PINHEIRO' · 'ROD ROD ESTADUAL SC 451' · 'RODOVIA BR-470 - DO KM 142-001 AO KM 143' |
| `cep` | 32 (94%) | '88104732' · '89520000' · '89163244' |
| `obs` | 32 (94%) | 'FONE: 4838784600\nFAX: \nCONTATO: \nMIGRACAO LINX: 2025-06- · 'FONE: 800493535\nFAX: \nCONTATO: \nMIGRACAO LINX: 2025-06-2 · 'FONE: \nFAX: 4735318000\nCONTATO: \nMIGRACAO LINX: 2025-06- |
| `ie` | 31 (91%) | '256055840' · '258178124' · '250100967' |
| `numero` | 5 (15%) | '14795' · '127' · '1377' |
| `email_site` | 1 (3%) | 'suporte@riomeddistribuidora.com.br' |

_Sempre vazias:_ `id_planocontas`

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

### `grupotributacao` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'GRUPO PADRAO' · '\|Â  CST 101Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 01 * 01Â  /Â · '\|Â  CST 101Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 04 * 04Â  /Â |
| `uf` | 15 (100%) | 'PA' |
| `id_estado` | 15 (100%) | 14 |
| `id_ncm` | 15 (100%) | 1 |
| `id_cest` | 15 (100%) | 1 |
| `id_cst` | 15 (100%) | 14 · 15 · 16 |
| `id_cfop` | 15 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 15 (100%) | 414 |
| `id_cfop_devolucao` | 15 (100%) | 23 |
| `id_cfop_transferencia` | 15 (100%) | 311 |
| `ncm` | 15 (100%) | '00000000' |
| `icms_saida_aliquota` | 15 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 15 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 15 (100%) | 0.0000 |
| `icms_pode_desonerado` | 15 (100%) | 'NAO' |
| `pis_saida` | 15 (100%) | '07' · '01' · '04' |
| `pis_saida_aliquota` | 15 (100%) | 0.0000 |
| `cofins_saida` | 15 (100%) | '07' · '01' · '04' |
| `cofins_saida_aliquota` | 15 (100%) | 0.0000 |
| `ipi_cst` | 15 (100%) | '53' |
| `ipi_aliquota` | 15 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 15 (100%) | '999' |
| `preco_cmv` | 15 (100%) | 0.0000 |
| `datahora_alteracao` | 15 (100%) | '2024-12-09 15:45:21' · '2025-06-27 16:39:12' |
| `ativo` | 15 (100%) | '1' |
| `genero` | 14 (93%) | '00' |
| `icms_observacao_fiscal` | 14 (93%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 14 (93%) | 0.0000 |
| `icms_desonerado_aliquota` | 14 (93%) | 0.0000 |
| `icms_efetivo_aliquota` | 14 (93%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 14 (93%) | 0.0000 |
| `icms_st_aliquota` | 14 (93%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 14 (93%) | 0.0000 |
| `icms_isencao_aliquota` | 14 (93%) | 0.0000 |
| `icms_iva` | 14 (93%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `cliente` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 6 (100%) | '00000000000' · '02286864233' · '95999981204' |
| `ie_indicador` | 6 (100%) | '9' · '1' |
| `nome` | 6 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ADONIS' |
| `numero` | 6 (100%) | 'SN' · '362' |
| `limite_credito` | 6 (100%) | 0.0000 · 1000.0000 |
| `ativo` | 6 (100%) | '1' |
| `tipo` | 6 (100%) | 'F' · 'J' |
| `id_pais` | 6 (100%) | 34 |
| `id_estado` | 6 (100%) | 22 · 14 |
| `id_cidade` | 6 (100%) | 51 · 169 |
| `id_estado2` | 6 (100%) | 22 · 14 |
| `id_cidade2` | 6 (100%) | 51 · 169 |
| `id_empresa` | 6 (100%) | 1 |
| `sexo_adi` | 6 (100%) | ' ' · 'Masculino' · 'Feminino' |
| `renda_emp` | 6 (100%) | 0.0000 |
| `renda_conj` | 6 (100%) | 0.0000 |
| `data_cadastro` | 6 (100%) | '2019-09-25' · '2025-02-26' · '2025-03-06' |
| `datahora_alteracao` | 6 (100%) | '2024-12-09 15:45:21' · '2025-06-27 11:33:31' |
| `poupanca` | 6 (100%) | 0.0000 |
| `pode_aprazo` | 6 (100%) | 'S' |
| `pode_cartacobranca` | 6 (100%) | 'S' |
| `tabela_preco` | 6 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 6 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 6 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 6 (100%) | '   .   .   -  ' |
| `avalista_fone` | 6 (100%) | '(  )    -    ' |
| `avalista_renda` | 6 (100%) | 0.0000 |
| `obs` | 4 (67%) | 'FONE-1: \nFONE-2: \nFAX: \nCELULAR: ' |
| `numero_cartao` | 4 (67%) | '1002' · '3002' · '4002' |
| `estcivil_adi` | 2 (33%) | ' ' |
| `ie` | 2 (33%) | '156680912' |
| `razao_social` | 2 (33%) | 'COMPANY' · 'PACHECO CONSTRUCOES E SERVICOS LTDA' |
| `endereco` | 2 (33%) | 'PS JARBAS PASSARINHO' |
| `cep` | 2 (33%) | '6848000' |
| `bairro` | 2 (33%) | 'CENTRO' |
| `nascimento_adi` | 1 (17%) | '1988-03-16' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

