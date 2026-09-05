# Gabarito — Inove

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `inove` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\INOVE` |
| Script de mapeamento | `1 - INOVE.txt` |
| Script de mapeamento | `2 - SCRIPT EXCEL.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 17.424 |
| `ajusteestoque` | 17.084 |
| `estoquesaldo` | 17.084 |
| `estoque` | 17.084 |
| `ncm` | 10.527 |
| `pagar` | 7.116 |
| `cest` | 1.124 |
| `fabricante` | 575 |
| `fornecedor` | 127 |
| `unidade` | 38 |
| `cst` | 23 |
| `pagamento` | 15 |
| `cliente` | 7 |
| `grupotributacao` | 3 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `receber` | 1 |
| **TOTAL** | **88.234** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 17.424 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17424 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 17424 (100%) | '1' · '2' · '3' |
| `nome` | 17424 (100%) | 'PRODUTOS DIVERSOS' · 'OVO BRANCO DUZIA' · 'PIRANHA BORBOLETA' |
| `id_grupotributacao` | 17424 (100%) | 2 · 3 |
| `id_categoria` | 17424 (100%) | 1 |
| `id_cfop` | 17424 (100%) | 289 · 355 |
| `id_cst` | 17424 (100%) | 15 · 22 |
| `id_ncm` | 17424 (100%) | 52 · 1 · 735 |
| `id_cest` | 17424 (100%) | 1 · 211 · 19 |
| `id_fabricante` | 17424 (100%) | 1 · 372 · 428 |
| `id_fornecedor` | 17424 (100%) | 1 · 39 |
| `id_unidade` | 17424 (100%) | 1 · 9 · 37 |
| `id_subcategoria` | 17424 (100%) | 1 |
| `id_empresa` | 17424 (100%) | 1 |
| `pode_desconto` | 17424 (100%) | 'S' |
| `pode_fracionado` | 17424 (100%) | 'N' · 'S' |
| `pode_balanca` | 17424 (100%) | 'N' · 'S' |
| `pode_lote` | 17424 (100%) | 'N' |
| `pode_comissao` | 17424 (100%) | 'S' |
| `pode_lerpeso` | 17424 (100%) | 'N' |
| `pode_atualizarncm` | 17424 (100%) | 'S' |
| `datahora_cadastro` | 17424 (100%) | '2010-02-28 14:22:20' · '2019-01-22 14:22:20' · '2019-01-23 14:22:20' |
| `datahora_alteracao` | 17424 (100%) | '2024-10-09 14:22:20' · '2024-10-09 14:54:15' |
| `preco_compra` | 17424 (100%) | 0.0000 · 0.8370 · 0.7310 |
| `valor_compra` | 17424 (100%) | 0.0000 · 0.8370 · 0.7310 |
| `preco_custo` | 17424 (100%) | 0.0000 · 0.8370 · 0.7310 |
| `custo_medio` | 17424 (100%) | 0.0000 |
| `preco_venda` | 17424 (100%) | 0.0000 · 5.5000 · 1.0000 |
| `margem_ideal` | 17424 (100%) | 0.0000 |
| `margem_lucro` | 17424 (100%) | 0.0000 · 557.1100 · 36.8000 |
| `desconto_max` | 17424 (100%) | 0.0000 |
| `preco_venda2` | 17424 (100%) | 0.0000 · 11.0000 · 2.0000 |
| `margem_lucro2` | 17424 (100%) | 0.0000 · 1214.2200 · 173.6000 |
| `qtd_minimapv2` | 17424 (100%) | 0.0000 |
| `desconto_max2` | 17424 (100%) | 0.0000 |
| `preco_venda3` | 17424 (100%) | 0.0000 · 1.4800 · 1.7400 |
| `margem_lucro3` | 17424 (100%) | 0.0000 · 76.8200 · 102.4600 |
| `qtd_minimapv3` | 17424 (100%) | 0.0000 |
| `desconto_max3` | 17424 (100%) | 0.0000 |
| `preco_venda4` | 17424 (100%) | 0.0000 · 2.0000 · 5.8500 |
| `margem_lucro4` | 17424 (100%) | 0.0000 · 547.2500 · 4.2800 |
| `qtd_minimapv4` | 17424 (100%) | 0.0000 |
| `desconto_max4` | 17424 (100%) | 0.0000 |
| `preco_antigo` | 17424 (100%) | 0.0000 |
| `valor_frete` | 17424 (100%) | 0.0000 |
| `ipi` | 17424 (100%) | 0.0000 |
| `preco_promocao` | 17424 (100%) | 0.0000 |
| `comissao` | 17424 (100%) | 0.0000 |
| `comissao_valor` | 17424 (100%) | 0.0000 |
| `fidelidade_pontos` | 17424 (100%) | 0.0000 |
| `estoque` | 17424 (100%) | 2500.0000 · 36.0000 · 48.0000 |
| `estoque_minimo` | 17424 (100%) | 0.0000 |
| `estoque_max` | 17424 (100%) | 0.0000 |
| `estoque_tara` | 17424 (100%) | 0.0000 |
| `qtd_embalagem` | 17424 (100%) | 1.0000 |
| `peso_bruto` | 17424 (100%) | 0.0000 |
| `peso_liquido` | 17424 (100%) | 0.0000 |
| `tipo_produto` | 17424 (100%) | 'PRODUTO' |
| `observacoes` | 17424 (100%) | '\nPRODUTO DE MIGRACAO: 2024-10-09 14:49:51' |
| `rms_med` | 17424 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 17424 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 17424 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 17424 (100%) | 0.0000 |
| `comb_valorpartida` | 17424 (100%) | 0.0000 |
| `med_podeatualizar` | 17424 (100%) | 'S' |
| `med_precovendafpop` | 17424 (100%) | 0.0000 |
| `med_margemfpop` | 17424 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 17424 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 17424 (100%) | 0.0000 |
| `med_apresentacaofpop` | 17424 (100%) | 0.0000 |
| `trib_issaliqsaida` | 17424 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 17424 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 17424 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 17424 (100%) | 0.0000 |
| `trib_ipisaida` | 17424 (100%) | '53' |
| `trib_ipialiqsaida` | 17424 (100%) | 0.0000 |
| `trib_pissaida` | 17424 (100%) | '07' |
| `trib_pisaliqsaida` | 17424 (100%) | 0.0000 |
| `trib_cofinssaida` | 17424 (100%) | '07' |
| `trib_cofinsaliqsaida` | 17424 (100%) | 0.0000 |
| `trib_genero` | 17412 (100%) | '05' · '00' · '96' |
| `ativo` | 17335 (99%) | '1' |
| `codigo_barras` | 16814 (96%) | '7898929813046' · '7895144899947' · '7622210564337' |
| `referencia` | 387 (2%) | '2000005' · '7896110003222' · '78910228602382' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 17.084 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17084 (100%) | 1 · 2 · 3 |
| `id_empresa` | 17084 (100%) | 1 |
| `id_localestoque` | 17084 (100%) | 1 |
| `id_produto` | 17084 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 17084 (100%) | 1 |
| `estoque_desejado` | 17084 (100%) | 2500.0000 · 36.0000 · 48.0000 |
| `estoque_antigo` | 17084 (100%) | 0.0000 |
| `diferenca` | 17084 (100%) | 2500.0000 · 36.0000 · 48.0000 |
| `data_hora` | 17084 (100%) | '2024-10-09 14:49:59' |
| `obs` | 17084 (100%) | 'MIGRACAO' |
| `status` | 17084 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 17.084 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17084 (100%) | 1 · 2 · 3 |
| `id_empresa` | 17084 (100%) | 1 |
| `id_produto` | 17084 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 17084 (100%) | 1 |
| `quantidade` | 17084 (100%) | 2500.0000 · 36.0000 · 48.0000 |
| `datahora_alteracao` | 17084 (100%) | '2024-10-09 14:49:59' |

### `estoque` — 17.084 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17084 (100%) | 1 · 2 · 3 |
| `id_empresa` | 17084 (100%) | 1 |
| `id_localestoque` | 17084 (100%) | 1 |
| `id_controle` | 17084 (100%) | 1 · 2 · 3 |
| `id_produto` | 17084 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 17084 (100%) | 2500.0000 · 36.0000 · 48.0000 |
| `data_hora` | 17084 (100%) | '2024-10-09 14:49:59' |
| `operacao` | 17084 (100%) | 'E' |
| `tipo` | 17084 (100%) | 'AE' |
| `descricao_tipo` | 17084 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 17084 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `ncm` — 10.527 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10527 (100%) | 1 · 2 · 3 |
| `codigo` | 10527 (100%) | '00000000' · '02011000' · '02012010' |
| `aliquota_nacional` | 10527 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10527 (100%) | 6.2000 · 18.0500 · 18.5200 |
| `aliquota_estadual` | 10527 (100%) | 0.0000 · 19.0000 · 12.0000 |
| `aliquota_municipal` | 10527 (100%) | 0.0000 |
| `ativo` | 10527 (100%) | '1' |
| `vigenciainicio` | 10458 (99%) | '2024-05-20' |
| `vigenciafim` | 10458 (99%) | '2024-06-30' |
| `chave` | 10458 (99%) | '691A69' |
| `versao` | 10458 (99%) | '24.1.E' |
| `descricao` | 9787 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `pagar` — 7.116 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7116 (100%) | 1 · 2 · 3 |
| `id_usuario` | 7116 (100%) | 1 |
| `id_empresa` | 7116 (100%) | 1 |
| `id_pagamento` | 7116 (100%) | 46 |
| `id_planocontas` | 7116 (100%) | 51 |
| `id_fornecedor` | 7116 (100%) | 40 · 12 · 120 |
| `id_contamovimento` | 7116 (100%) | 1 |
| `tipo` | 7116 (100%) | 'FP' |
| `status` | 7116 (100%) | 'CA' |
| `documento` | 7116 (100%) | '00' |
| `lancamento` | 7116 (100%) | '2019-01-22' · '2019-01-23' · '2019-01-24' |
| `emissao` | 7116 (100%) | '2019-01-22 14:46:06' · '2019-01-23 14:46:06' · '2019-01-24 14:46:06' |
| `vencimento` | 7116 (100%) | '2019-01-22' · '2019-01-14' · '2019-02-06' |
| `parcela` | 7116 (100%) | '1/1' |
| `valor_original` | 7116 (100%) | 850.7700 · 1563.9200 · 320.5500 |
| `valor` | 7116 (100%) | 850.7700 · 1563.9200 · 320.5500 |
| `obs` | 7116 (100%) | 'NF 274011 BA PEROLA DISTRIB E LOGISTICA SA\nMIGRACAO INOVE' · 'NF 273629 BA PEROLA DISTRIB E LOGISTICA SA\nMIGRACAO INOVE' · 'NF 5273006 BRF S.A.\nMIGRACAO INOVE' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`, `valor_arec`

### `cest` — 1.124 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1124 (100%) | 1 · 2 · 3 |
| `cest` | 1124 (100%) | '0000000' · '0100200' · '0100700' |
| `ncm` | 1124 (100%) | '00000000' · '3917' · '40169300' |
| `descricao` | 1122 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Juntas, gaxetas e outros elementos com funaao semelhante de |

### `fabricante` — 575 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 575 (100%) | 1 · 2 · 3 |
| `nome` | 575 (100%) | 'PADRAO' · 'ACRILEX' · 'ALFAPARF' |
| `datahora_alteracao` | 575 (100%) | '2024-06-26 15:30:26' · '2024-10-09 14:12:11' |
| `ativo` | 575 (100%) | '1' |

### `fornecedor` — 127 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 127 (100%) | 1 · 2 · 3 |
| `id_empresa` | 127 (100%) | 1 |
| `id_estado` | 127 (100%) | 14 · 7 · 5 |
| `id_cidade` | 127 (100%) | 184 · 5564 · 1827 |
| `tipo` | 127 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 127 (100%) | 'SEL' · 'Outros' |
| `nome` | 127 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'KATO E CIA LTDA' |
| `razao_social` | 127 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'KATO E CIA LTDA' |
| `cnpj_cpf` | 127 (100%) | '00.000.000/0000-00' · '00.437.889/0001-79' · '00.506.346/0015-61' |
| `fone` | 127 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 127 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 127 (100%) | '1' |
| `obs` | 125 (98%) | 'FONE_1: (61)3233-3453\nFONE_2: \nFAX: \nRAMAL: \nCONTATO: ' · 'FONE_1: (34)3233-9000\nFONE_2: \nFAX: \nRAMAL: \nCONTATO: ' · 'FONE_1: \nFONE_2: \nFAX: \nRAMAL: \nCONTATO: ' |
| `ie` | 124 (98%) | '0733250200148' · '83329870' · '161068164' |
| `endereco` | 124 (98%) | 'S.I.A SUL TRECHO 10 LOTE 10-5 PAV B7-2 BOX 8- 9 E' · 'AV. ANTONIO CARLOS MAGALHAES' · 'QD 62 LT P/24 R. 26 DE MAIO' |
| `cep` | 124 (98%) | '71208900' · '47803000' · '47800145' |
| `numero` | 112 (88%) | '010' · '4740' · '541' |
| `bairro` | 2 (2%) | 'SEM BAIRRO' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 38 (100%) | '2024-06-26 15:30:26' · '2024-10-09 14:11:38' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-06-26 15:30:26' |
| `id_contamovimento` | 12 (80%) | 1 |
| `tipo_fpag` | 12 (80%) | '01' · '99' · '05' |
| `retencao` | 12 (80%) | 0.0000 |
| `comissao_percentual` | 12 (80%) | 0.0000 |
| `pode_vercredito` | 12 (80%) | 'N' · 'S' |
| `pode_caixa` | 12 (80%) | 'N' · 'S' |
| `pode_tef` | 12 (80%) | 'N' |
| `pode_rpt` | 12 (80%) | 'T' · 'R' · 'P' |
| `pode_rectit` | 12 (80%) | 'S' · 'N' |
| `pode_pagtit` | 12 (80%) | 'S' · 'N' |
| `pode_nsu` | 12 (80%) | 'N' |
| `ativo` | 11 (73%) | '1' · '2' |

_Sempre vazias:_ `ind_pag`, `mensagem_cupom`, `cartao_tpintegra`, `cartao_codoperadora`, `cartao_codbandeira`, `cartao_cnpjoperadora`, `cartao_tband`, `shipay_carteiradigital`, `shipay_psp`, `mppoint_pagamentometodoid`

### `cliente` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 7 (100%) | '00000000000' · '02439274526' · '05997742001390' |
| `ie_indicador` | 7 (100%) | '9' · '1' |
| `nome` | 7 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 7 (100%) | 'SN' |
| `limite_credito` | 7 (100%) | 0.0000 · 7000.0000 |
| `ativo` | 7 (100%) | '1' |
| `tipo` | 7 (100%) | 'F' · 'J' |
| `id_pais` | 7 (100%) | 34 |
| `id_estado` | 7 (100%) | 22 · 5 |
| `id_cidade` | 7 (100%) | 51 · 1827 · 1940 |
| `id_estado2` | 7 (100%) | 22 · 5 |
| `id_cidade2` | 7 (100%) | 51 · 1827 · 1940 |
| `id_empresa` | 7 (100%) | 1 |
| `renda_emp` | 7 (100%) | 0.0000 |
| `renda_conj` | 7 (100%) | 0.0000 |
| `data_cadastro` | 7 (100%) | '2019-09-25' · '2024-10-09' |
| `datahora_alteracao` | 7 (100%) | '2024-06-26 15:30:26' · '2024-10-09 14:47:19' · '2024-10-09 14:52:41' |
| `poupanca` | 7 (100%) | 0.0000 |
| `pode_aprazo` | 7 (100%) | 'S' |
| `pode_cartacobranca` | 7 (100%) | 'S' |
| `tabela_preco` | 7 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 7 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 7 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 7 (100%) | 0.0000 |
| `avalista_cpf` | 5 (71%) | '   .   .   -  ' |
| `avalista_fone` | 5 (71%) | '(  )    -    ' |
| `obs` | 5 (71%) | 'CONTATO: \nFONE_1: \nFONE_2: \nFAX: \nMIGRACAO INOVE' · 'CONTATO: 77998253728\nFONE_1: \nFONE_2: \nFAX: \nMIGRACAO I · 'CONTATO: \nFONE_1: (75)3623-6733\nFONE_2: \nFAX: \nMIGRACAO |
| `sexo_adi` | 4 (57%) | ' ' |
| `estcivil_adi` | 4 (57%) | ' ' |
| `endereco` | 4 (57%) | 'RUA JOAQUIM NABUCO' · 'AV DEP LUIS EDUARDO MAGAL.GP' · 'AVENIDA DEPUTADO LUIS EDUARDO MAGAL' |
| `referencia` | 4 (57%) | 'SANTA LUZIA' · 'LIMOEIRO' · 'AVIARIO' |
| `cep` | 4 (57%) | '47800780' · '44097324' · '44096486' |
| `apelido_adi` | 4 (57%) | 'CONSUMIDOR FINAL' · 'UNIMARKA - UNISUL FE' · 'MULTICOM DISTRIBUICA' |
| `ie` | 3 (43%) | '111726822' · '182066502' · '074334255' |
| `razao_social` | 3 (43%) | 'UNIMARKA DISTRIBUIDORA S/A' · 'MULTICOM ATACADO E VAREJO LTDA' · 'NESTLE BRASIL LTDA' |
| `rg` | 1 (14%) | '1385211318' |

_Sempre vazias:_ `im`, `isuf`, `bairro`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`
 _(+33)_

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 3 (100%) | 'PA' · 'BA' |
| `id_estado` | 3 (100%) | 14 · 5 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cest` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 · 22 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `icms_saida_aliquota` | 3 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 3 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 3 (100%) | 0.0000 |
| `pis_saida` | 3 (100%) | '07' |
| `pis_saida_aliquota` | 3 (100%) | 0.0000 |
| `cofins_saida` | 3 (100%) | '07' |
| `cofins_saida_aliquota` | 3 (100%) | 0.0000 |
| `ipi_cst` | 3 (100%) | '53' |
| `ipi_aliquota` | 3 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 3 (100%) | '999' |
| `preco_cmv` | 3 (100%) | 0.0000 |
| `datahora_alteracao` | 3 (100%) | '2024-06-26 15:30:26' · '2024-10-09 14:50:21' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '00' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 2 (67%) | 0.0000 |
| `icms_pode_desonerado` | 2 (67%) | 'NAO' |
| `icms_desonerado_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 2 (67%) | 0.0000 |
| `icms_st_aliquota` | 2 (67%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 2 (67%) | 0.0000 |
| `icms_isencao_aliquota` | 2 (67%) | 0.0000 |
| `icms_iva` | 2 (67%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `comissao` | 1 (100%) | 0.0000 |
| `pode_gourmet` | 1 (100%) | 'SIM' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | 1 |

### `receber` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `id_cliente` | 1 (100%) | 4 |
| `id_usuario` | 1 (100%) | 1 |
| `id_cobrador` | 1 (100%) | 1 |
| `id_vendedor` | 1 (100%) | 1 |
| `id_operador` | 1 (100%) | 1 |
| `id_pagamento` | 1 (100%) | 6 |
| `id_planocontas` | 1 (100%) | 29 |
| `id_contamovimento` | 1 (100%) | 1 |
| `id_convenio` | 1 (100%) | 1 |
| `tipo` | 1 (100%) | 'FD' |
| `status` | 1 (100%) | 'CA' |
| `documento` | 1 (100%) | '00' |
| `n_documento` | 1 (100%) | '364660' |
| `lancamento` | 1 (100%) | '2022-04-04' |
| `emissao` | 1 (100%) | '2022-04-04 23:59:59' |
| `vencimento` | 1 (100%) | '2022-05-04' |
| `parcela` | 1 (100%) | '1/1' |
| `valor_original` | 1 (100%) | 28.9200 |
| `obs` | 1 (100%) | 'MIGRCAO INOVE' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

