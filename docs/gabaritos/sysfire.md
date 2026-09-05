# Gabarito — Sysfire

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sysfire` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SYSFIRE` |
| Script de mapeamento | `1 - SCRIPT -.txt` |
| Script de mapeamento | `ESSE BANO EM FIREBIRD VEM COM COLUNAS BOLEANAS.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 17.272 |
| `ajusteestoque` | 15.870 |
| `estoquesaldo` | 15.870 |
| `estoque` | 15.870 |
| `ncm` | 10.127 |
| `receber` | 5.012 |
| `pagar` | 4.430 |
| `cest` | 1.250 |
| `cliente` | 466 |
| `fornecedor` | 380 |
| `unidade` | 41 |
| `categoria` | 25 |
| `cst` | 23 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **86.640** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 17.272 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17272 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 17272 (100%) | '000061' · '000227' · '000228' |
| `nome` | 17272 (100%) | 'MARMITA TERM REDONDA 14 MSR' · 'ASSADEIRA MARINEX OVAL MINI 0,7LT' · 'ASSADEIRA OVAL MINI C/TAMPA MARINEX 0,7LT' |
| `id_grupotributacao` | 17272 (100%) | 2 |
| `id_categoria` | 17272 (100%) | 1 · 9 · 15 |
| `id_cfop` | 17272 (100%) | 289 |
| `id_cst` | 17272 (100%) | 15 |
| `id_ncm` | 17272 (100%) | 333 · 1 · 331 |
| `id_cest` | 17272 (100%) | 1 |
| `id_fabricante` | 17272 (100%) | 1 |
| `id_fornecedor` | 17272 (100%) | 1 |
| `id_unidade` | 17272 (100%) | 1 · 16 · 4 |
| `id_subcategoria` | 17272 (100%) | 1 |
| `id_empresa` | 17272 (100%) | 1 |
| `pode_desconto` | 17272 (100%) | 'S' |
| `pode_fracionado` | 17272 (100%) | 'N' · 'S' |
| `pode_balanca` | 17272 (100%) | 'N' · 'S' |
| `pode_lote` | 17272 (100%) | 'N' |
| `pode_comissao` | 17272 (100%) | 'S' |
| `pode_lerpeso` | 17272 (100%) | 'N' |
| `pode_atualizarncm` | 17272 (100%) | 'S' |
| `datahora_cadastro` | 17272 (100%) | '2025-03-31 08:33:32' |
| `datahora_alteracao` | 17272 (100%) | '2025-03-31 08:33:36' |
| `preco_compra` | 17272 (100%) | 14.9100 · 6.8500 · 0.0000 |
| `valor_compra` | 17272 (100%) | 14.9100 · 6.8500 · 0.0000 |
| `preco_custo` | 17272 (100%) | 10.7300 · 6.8500 · 0.0000 |
| `custo_medio` | 17272 (100%) | 0.0000 |
| `preco_venda` | 17272 (100%) | 24.9900 · 11.9900 · 14.9900 |
| `margem_ideal` | 17272 (100%) | 0.0000 |
| `margem_lucro` | 17272 (100%) | 132.9000 · 75.0400 · 0.0000 |
| `desconto_max` | 17272 (100%) | 0.0000 |
| `preco_venda2` | 17272 (100%) | 0.0000 · 427.4900 · 114.9900 |
| `margem_lucro2` | 17272 (100%) | 0.0000 · 3131.2200 · 1037.3900 |
| `qtd_minimapv2` | 17272 (100%) | 0.0000 |
| `desconto_max2` | 17272 (100%) | 0.0000 |
| `preco_venda3` | 17272 (100%) | 0.0000 |
| `margem_lucro3` | 17272 (100%) | 0.0000 |
| `qtd_minimapv3` | 17272 (100%) | 0.0000 |
| `desconto_max3` | 17272 (100%) | 0.0000 |
| `preco_venda4` | 17272 (100%) | 0.0000 |
| `margem_lucro4` | 17272 (100%) | 0.0000 |
| `qtd_minimapv4` | 17272 (100%) | 0.0000 |
| `desconto_max4` | 17272 (100%) | 0.0000 |
| `preco_antigo` | 17272 (100%) | 0.0000 |
| `valor_frete` | 17272 (100%) | 0.0000 |
| `ipi` | 17272 (100%) | 0.0000 |
| `preco_promocao` | 17272 (100%) | 0.0000 |
| `comissao` | 17272 (100%) | 0.0000 |
| `comissao_valor` | 17272 (100%) | 0.0000 |
| `fidelidade_pontos` | 17272 (100%) | 0.0000 |
| `estoque` | 17272 (100%) | 12.0000 · 4.0000 · 1.0000 |
| `estoque_minimo` | 17272 (100%) | 0.0000 |
| `estoque_max` | 17272 (100%) | 0.0000 |
| `estoque_tara` | 17272 (100%) | 0.0000 |
| `qtd_embalagem` | 17272 (100%) | 1.0000 |
| `peso_bruto` | 17272 (100%) | 0.0000 |
| `peso_liquido` | 17272 (100%) | 0.0000 |
| `tipo_produto` | 17272 (100%) | 'PRODUTO' |
| `ativo` | 17272 (100%) | '1' |
| `observacoes` | 17272 (100%) | '\nPRODUTO DE MIGRACAO: 2025-03-31 08:36:51' |
| `rms_med` | 17272 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 17272 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 17272 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 17272 (100%) | 0.0000 |
| `comb_valorpartida` | 17272 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 17272 (100%) | 0.0000 |
| `med_podeatualizar` | 17272 (100%) | 'S' |
| `med_precovendafpop` | 17272 (100%) | 0.0000 |
| `med_margemfpop` | 17272 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 17272 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 17272 (100%) | 0.0000 |
| `med_apresentacaofpop` | 17272 (100%) | 0.0000 |
| `trib_issaliqsaida` | 17272 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 17272 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 17272 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 17272 (100%) | 0.0000 |
| `trib_ipisaida` | 17272 (100%) | '53' |
| `trib_ipialiqsaida` | 17272 (100%) | 0.0000 |
| `trib_pissaida` | 17272 (100%) | '07' |
| `trib_pisaliqsaida` | 17272 (100%) | 0.0000 |
| `trib_cofinssaida` | 17272 (100%) | '07' |
| `trib_cofinsaliqsaida` | 17272 (100%) | 0.0000 |
| `trib_genero` | 17272 (100%) | '76' · '00' · '83' |
| `codigo_barras` | 9089 (53%) | '040232762550' · '049932622195' · '049932622249' |
| `referencia` | 8182 (47%) | '61' · '227' · '228' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 15.870 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15870 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15870 (100%) | 1 |
| `id_localestoque` | 15870 (100%) | 1 |
| `id_produto` | 15870 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 15870 (100%) | 1 |
| `estoque_desejado` | 15870 (100%) | 12.0000 · 4.0000 · 1.0000 |
| `estoque_antigo` | 15870 (100%) | 0.0000 |
| `diferenca` | 15870 (100%) | 12.0000 · 4.0000 · 1.0000 |
| `data_hora` | 15870 (100%) | '2025-03-31 08:37:00' |
| `obs` | 15870 (100%) | 'MIGRACAO' |
| `status` | 15870 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 15.870 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15870 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15870 (100%) | 1 |
| `id_produto` | 15870 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 15870 (100%) | 1 |
| `quantidade` | 15870 (100%) | 12.0000 · 4.0000 · 1.0000 |
| `datahora_alteracao` | 15870 (100%) | '2025-03-31 08:37:01' |

### `estoque` — 15.870 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15870 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15870 (100%) | 1 |
| `id_localestoque` | 15870 (100%) | 1 |
| `id_controle` | 15870 (100%) | 1 · 2 · 3 |
| `id_produto` | 15870 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 15870 (100%) | 12.0000 · 4.0000 · 1.0000 |
| `data_hora` | 15870 (100%) | '2025-03-31 08:37:00' |
| `operacao` | 15870 (100%) | 'E' |
| `tipo` | 15870 (100%) | 'AE' |
| `descricao_tipo` | 15870 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 15870 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `ncm` — 10.127 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10127 (100%) | 1 · 2 · 3 |
| `codigo` | 10127 (100%) | '00000000' · '00264300' · '01011090' |
| `aliquota_nacional` | 10127 (100%) | 7.8500 · 0.0000 · 13.4500 |
| `aliquota_internacional` | 10127 (100%) | 9.8500 · 0.0000 · 16.3200 |
| `aliquota_estadual` | 10127 (100%) | 17.0000 · 0.0000 · 12.0000 |
| `aliquota_municipal` | 10127 (100%) | 0.0000 |
| `ativo` | 10127 (100%) | '1' |
| `vigenciainicio` | 10018 (99%) | '2025-01-20' |
| `vigenciafim` | 10018 (99%) | '2025-02-28' |
| `chave` | 10018 (99%) | '8524C6' |
| `versao` | 10018 (99%) | '25.1.B' |
| `descricao` | 9527 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 414 (4%) | '02' · '01' · '11' |

### `receber` — 5.012 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5012 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5012 (100%) | 1 |
| `id_cliente` | 5012 (100%) | 3 · 21 · 28 |
| `id_usuario` | 5012 (100%) | 1 |
| `id_cobrador` | 5012 (100%) | 1 |
| `id_vendedor` | 5012 (100%) | 1 |
| `id_operador` | 5012 (100%) | 1 |
| `id_pagamento` | 5012 (100%) | 6 |
| `id_planocontas` | 5012 (100%) | 29 |
| `id_contamovimento` | 5012 (100%) | 1 |
| `id_convenio` | 5012 (100%) | 1 |
| `tipo` | 5012 (100%) | 'FD' |
| `status` | 5012 (100%) | 'CA' |
| `documento` | 5012 (100%) | '00' |
| `n_documento` | 5012 (100%) | '3005' · '3110' · '3111' |
| `lancamento` | 5012 (100%) | '2018-01-18' · '2018-01-30' · '2018-01-31' |
| `emissao` | 5012 (100%) | '2018-01-18 08:32:10' · '2018-01-30 08:32:10' · '2018-01-31 08:32:10' |
| `vencimento` | 5012 (100%) | '2018-01-21' · '2018-02-02' · '2018-02-03' |
| `parcela` | 5012 (100%) | '1/1' |
| `valor_original` | 5012 (100%) | 17.9400 · 22.9900 · 41.9900 |
| `valor_rec` | 5012 (100%) | 0.0000 |
| `juros_rec` | 5012 (100%) | 0.0000 |
| `multa_rec` | 5012 (100%) | 0.0000 |
| `retencao_rec` | 5012 (100%) | 0.0000 |
| `valor_arec` | 5012 (100%) | 0.0000 |
| `valor_desconto` | 5012 (100%) | 0.0000 |
| `obs` | 5012 (100%) | 'MIGRACAO SYSFIRE: 2025-03-31 08:32:10' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `pagar` — 4.430 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4430 (100%) | 1 · 2 · 3 |
| `id_usuario` | 4430 (100%) | 1 |
| `id_empresa` | 4430 (100%) | 1 |
| `id_pagamento` | 4430 (100%) | 46 |
| `id_planocontas` | 4430 (100%) | 108 |
| `id_fornecedor` | 4430 (100%) | 3 · 4 · 8 |
| `id_contamovimento` | 4430 (100%) | 1 |
| `tipo` | 4430 (100%) | 'FP' |
| `status` | 4430 (100%) | 'CA' |
| `documento` | 4430 (100%) | '41' · '51' · '53' |
| `lancamento` | 4430 (100%) | '2016-07-05' · '2016-10-10' · '2016-10-30' |
| `emissao` | 4430 (100%) | '2016-07-05 00:00:00' · '2016-10-10 00:00:00' · '2016-10-30 00:00:00' |
| `vencimento` | 4430 (100%) | '2016-08-05' · '2016-10-10' · '2016-11-30' |
| `parcela` | 4430 (100%) | '1' · '2' · '3' |
| `valor_original` | 4430 (100%) | 252.2400 · 137.1600 · 228.6000 |
| `valor` | 4430 (100%) | 252.2400 · 137.1600 · 228.6000 |
| `valor_desc` | 4430 (100%) | 0.0000 |
| `valor_pag` | 4430 (100%) | 0.0000 |
| `juros_pag` | 4430 (100%) | 0.0000 |
| `multa_pag` | 4430 (100%) | 0.0000 |
| `multa` | 4430 (100%) | 0.0000 |
| `juros` | 4430 (100%) | 0.0000 |
| `valor_arec` | 4430 (100%) | 0.0000 |
| `obs` | 4430 (100%) | 'MIGRACAO SYSFIRE:  2025-03-31 08:32:36' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `cliente` — 466 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 466 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 466 (100%) | '00000000000' · '11111111111' · '3202569000128' |
| `ie_indicador` | 466 (100%) | '9' · '1' |
| `nome` | 466 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR' |
| `numero` | 466 (100%) | 'SN' |
| `limite_credito` | 466 (100%) | 0.0000 · 1000.0000 |
| `ativo` | 466 (100%) | '1' |
| `tipo` | 466 (100%) | 'F' · 'E' · 'J' |
| `id_pais` | 466 (100%) | 34 · 78 |
| `id_estado` | 466 (100%) | 22 · 9 · 28 |
| `id_cidade` | 466 (100%) | 51 · 5440 · 5565 |
| `id_estado2` | 466 (100%) | 22 · 9 · 28 |
| `id_cidade2` | 466 (100%) | 51 · 5440 · 5565 |
| `id_empresa` | 466 (100%) | 1 |
| `renda_emp` | 466 (100%) | 0.0000 |
| `renda_conj` | 466 (100%) | 0.0000 |
| `data_cadastro` | 466 (100%) | '2019-09-25' · '2009-02-19' · '2015-04-10' |
| `datahora_alteracao` | 466 (100%) | '2024-12-09 15:45:21' · '2025-03-31 08:33:15' |
| `poupanca` | 466 (100%) | 0.0000 |
| `pode_aprazo` | 466 (100%) | 'S' |
| `pode_cartacobranca` | 466 (100%) | 'S' |
| `tabela_preco` | 466 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 466 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 466 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 466 (100%) | '   .   .   -  ' |
| `avalista_fone` | 466 (100%) | '(  )    -    ' |
| `avalista_renda` | 466 (100%) | 0.0000 |
| `razao_social` | 464 (100%) | 'CONSUMIDOR' · 'DISK LIMP COMERCIAL LTDA EPP' · 'CAIXA ESCOLAR ANTONIO ALVES NETO' |
| `endereco` | 464 (100%) | 'GOIANIA' · 'AVENIDA DAS BANDEIRAS QD.100 LT-19B 000' · 'AVENIDA JUSCELINO KUBITSCHEK SN' |
| `cep` | 464 (100%) | '74000000' · '74340215' · '74966679' |
| `bairro` | 464 (100%) | 'CENTRO' · 'VILA BRASILIA' · 'JARDIM RIVIERA' |
| `numero_cartao` | 464 (100%) | '1' · '4' · '5' |
| `ie` | 462 (99%) | 'ISENTO' · '103162283' · '100037461' |
| `telefone` | 215 (46%) | '(62)93236-1240' · '(62)93926-1061' · '(62)93095-2184' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `tel_comercial`, `fax`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`
 _(+34)_

### `fornecedor` — 380 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 380 (100%) | 1 · 2 · 3 |
| `id_empresa` | 380 (100%) | 1 |
| `id_estado` | 380 (100%) | 14 · 9 · 21 |
| `id_cidade` | 380 (100%) | 184 · 5440 · 5009 |
| `tipo` | 380 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 380 (100%) | 'SEL' · 'Outros' |
| `nome` | 380 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'IVANEUSA' |
| `razao_social` | 380 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'IVANEUSA MENDES DA COSTA' |
| `fone` | 380 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 380 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 380 (100%) | '1' |
| `cnpj_cpf` | 379 (100%) | '00.000.000/0000-00' · '18.365.084/0001-22' · '142240000120' |
| `ie` | 378 (99%) | '105755524' · 'ISENTO' · '0430003781' |
| `endereco` | 371 (98%) | 'RUA C-0152' · 'R. BOM SUCESSO 051' · 'AV.INDEPENDECIA INDUSTRIAL 8885' |
| `cep` | 368 (97%) | '74275120' · '74453050' · '93270010' |
| `bairro` | 365 (96%) | 'SEM BAIRRO' · 'JARDIM AMERICA' · 'IPIRANGA' |
| `obs` | 188 (49%) | '6234349420' · 'COMER: 3272 2100 FAX:  CELULAR:' · 'COMER: 513458 0006 FAX: 513473 9560 CELULAR:' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`

### `unidade` — 41 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 41 (100%) | 1 · 2 · 3 |
| `descricao` | 41 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 41 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 41 (100%) | '2024-12-09 15:45:21' · '2025-03-31 08:27:16' |
| `ativo` | 41 (100%) | '1' |
| `nome` | 21 (51%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 25 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25 (100%) | 1 · 2 · 3 |
| `nome` | 25 (100%) | 'PADRAO' · 'BACIAS' · 'BANDEIJAS' |
| `comissao` | 25 (100%) | 0.0000 |
| `pode_gourmet` | 25 (100%) | 'SIM' |
| `datahora_alteracao` | 25 (100%) | '2024-12-09 15:45:21' · '2025-03-31 08:26:07' |
| `ativo` | 25 (100%) | 1 |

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
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'GO' |
| `id_estado` | 2 (100%) | 14 · 9 |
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
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-03-31 08:37:57' |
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

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | '1' |

