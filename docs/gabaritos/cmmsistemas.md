# Gabarito — CMM Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `cmmsistemas` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\CMM_SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.462 |
| `produto` | 5.584 |
| `ajusteestoque` | 2.606 |
| `estoquesaldo` | 2.606 |
| `estoque` | 2.606 |
| `cest` | 1.191 |
| `fabricante` | 264 |
| `pagar` | 135 |
| `cliente` | 86 |
| `unidade` | 49 |
| `fornecedor` | 29 |
| `categoria` | 18 |
| `grupotributacao` | 12 |
| `receber` | 1 |
| **TOTAL** | **25.649** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.462 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10462 (100%) | 1 · 2 · 3 |
| `codigo` | 10462 (100%) | '00000000' · '16055100' · '25041000' |
| `ativo` | 10462 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 19.000 · 7.000 · 8.800 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.500 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 24.530 · 11.210 |
| `descricao` | 10261 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '02' · '01' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 5.584 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5584 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 5584 (100%) | '1' · '2' · '3' |
| `nome` | 5584 (100%) | '*EXTRATOR PINO CORR 428-530' · 'ABRAC NY PTO 15 CM (PT 100)' · '*ABRAC NY PTO 20 CM (PT 100)' |
| `descricao` | 5584 (100%) | 'CLBLACK' · 'CLMAROON' |
| `id_grupotributacao` | 5584 (100%) | 12 · 10 · 11 |
| `id_categoria` | 5584 (100%) | 7 · 9 · 2 |
| `id_cfop` | 5584 (100%) | 355 · 289 |
| `id_cst` | 5584 (100%) | 22 · 15 · 19 |
| `id_ncm` | 5584 (100%) | 80 · 28 · 17 |
| `id_cest` | 5584 (100%) | 1 · 83 · 16 |
| `id_fabricante` | 5584 (100%) | 61 · 4 · 256 |
| `id_fornecedor` | 5584 (100%) | 1 |
| `id_unidade` | 5584 (100%) | 16 · 1 · 10 |
| `id_subcategoria` | 5584 (100%) | 1 |
| `id_empresa` | 5584 (100%) | 1 |
| `pode_desconto` | 5584 (100%) | 'S' |
| `pode_fracionado` | 5584 (100%) | 'N' · 'S' |
| `pode_balanca` | 5584 (100%) | 'N' |
| `pode_lote` | 5584 (100%) | 'N' |
| `pode_comissao` | 5584 (100%) | 'S' |
| `pode_lerpeso` | 5584 (100%) | 'N' |
| `pode_atualizarncm` | 5584 (100%) | 'S' |
| `datahora_cadastro` | 5584 (100%) | '2021-10-06 10:05:23' · '2021-10-06 10:12:40' · '2021-10-06 10:14:41' |
| `datahora_alteracao` | 5584 (100%) | '2024-02-02 15:34:12' · '2024-02-02 15:38:53' |
| `preco_compra` | 5584 (100%) | 91.090 · 0.120 · 0.150 |
| `valor_compra` | 5584 (100%) | 91.090 · 0.120 · 0.150 |
| `preco_custo` | 5584 (100%) | 91.090 · 0.120 · 0.150 |
| `preco_venda` | 5584 (100%) | 161.750 · 0.210 · 0.260 |
| `qtd_embalagem` | 5584 (100%) | 1.000 |
| `tipo_produto` | 5584 (100%) | 'PRODUTO' |
| `observacoes` | 5584 (100%) | '\nPRODUTO DE MIGRACAO: 2024-02-02 15:34:47' |
| `rms_med` | 5584 (100%) | ' .    .    .   - ' |
| `med_usoprolongado` | 5584 (100%) | 'NAO' |
| `med_podeatualizar` | 5584 (100%) | 'S' |
| `trib_pissaida` | 5584 (100%) | '49' · '04' · '08' |
| `trib_cofinssaida` | 5584 (100%) | '49' · '04' · '08' |
| `trib_genero` | 5584 (100%) | '82' · '39' · '35' |
| `desconto_max` | 5582 (100%) | 20.000 · 10.000 · 15.000 |
| `margem_lucro` | 5581 (100%) | 77.570 · 75.000 · 73.330 |
| `ativo` | 5579 (100%) | '1' |
| `referencia` | 5565 (100%) | '114771' · '120508' · '120507' |
| `comissao` | 5535 (99%) | 3.000 · 2.000 |
| `codigo_barras` | 5531 (99%) | '7898959893421' · '7898907384926' · '7898907384919' |
| `trib_icmsaliqsaida` | 5296 (95%) | 4.900 · 4.600 · 4.790 |
| `estoque` | 2606 (47%) | 2.000 · 80.000 · 17.000 |
| `estoque_minimo` | 6 (0%) | 30.000 · 2.000 · 1.000 |
| `trib_pisaliqsaida` | 4 (0%) | 0.010 · 4.000 |
| `trib_cofinsaliqsaida` | 4 (0%) | 0.010 · 4.000 |
| `estoque_max` | 3 (0%) | 1000.000 · 5.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`
 _(+26)_

### `ajusteestoque` — 2.606 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2606 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2606 (100%) | 1 |
| `id_localestoque` | 2606 (100%) | 1 |
| `id_produto` | 2606 (100%) | 100000 · 100003 · 100004 |
| `id_usuario` | 2606 (100%) | 1 |
| `estoque_desejado` | 2606 (100%) | 2.000 · 80.000 · 17.000 |
| `diferenca` | 2606 (100%) | 2.000 · 80.000 · 17.000 |
| `data_hora` | 2606 (100%) | '2024-02-02 15:34:58' |
| `obs` | 2606 (100%) | 'MIGRACAO' |
| `status` | 2606 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 2.606 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2606 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2606 (100%) | 1 |
| `id_produto` | 2606 (100%) | 100000 · 100003 · 100004 |
| `id_localestoque` | 2606 (100%) | 1 |
| `quantidade` | 2606 (100%) | 2.000 · 80.000 · 17.000 |
| `datahora_alteracao` | 2606 (100%) | '2024-02-02 15:34:58' |

### `estoque` — 2.606 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2606 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2606 (100%) | 1 |
| `id_localestoque` | 2606 (100%) | 1 |
| `id_controle` | 2606 (100%) | 1 · 2 · 3 |
| `id_produto` | 2606 (100%) | 100000 · 100003 · 100004 |
| `quantidade` | 2606 (100%) | 2.000 · 80.000 · 17.000 |
| `data_hora` | 2606 (100%) | '2024-02-02 15:34:58' |
| `operacao` | 2606 (100%) | 'E' |
| `tipo` | 2606 (100%) | 'AE' |
| `descricao_tipo` | 2606 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2606 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.191 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1191 (100%) | 1 · 2 · 3 |
| `cest` | 1191 (100%) | '0000000' · '0100700' · '0100900' |
| `ncm` | 1191 (100%) | '00000000' · '40169300' · '40169990' |
| `descricao` | 1191 (100%) | 'PADRAO' · 'Juntas, gaxetas e outros elementos com funaao semelhante de · 'Tapetes, revestimentos, mesmo confeccionados, batentes, buc |

### `fabricante` — 264 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 264 (100%) | 1 · 2 · 3 |
| `nome` | 264 (100%) | 'PADRAO' · 'AEROFLEX' · 'ALLEN' |
| `datahora_alteracao` | 264 (100%) | '2024-01-11 16:18:27' · '2024-02-02 14:44:40' |
| `ativo` | 264 (100%) | '1' |

### `pagar` — 135 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 135 (100%) | 1 · 2 · 3 |
| `id_usuario` | 135 (100%) | 1 |
| `id_empresa` | 135 (100%) | 1 |
| `id_pagamento` | 135 (100%) | 46 |
| `id_planocontas` | 135 (100%) | 108 |
| `id_fornecedor` | 135 (100%) | 11 · 19 · 14 |
| `id_contamovimento` | 135 (100%) | 1 |
| `tipo` | 135 (100%) | 'FP' |
| `status` | 135 (100%) | 'CA' |
| `documento` | 135 (100%) | '1502295-004' · '48966-004' · '48829-004' |
| `numero_nf` | 135 (100%) | '13918' · '48966' · '48829' |
| `lancamento` | 135 (100%) | '2023-04-24' · '2023-05-11' · '2023-05-10' |
| `emissao` | 135 (100%) | '2023-04-24 15:30:41' · '2023-05-11 15:30:41' · '2023-05-10 15:30:41' |
| `vencimento` | 135 (100%) | '2023-09-06' · '2023-08-31' · '2023-08-30' |
| `parcela` | 135 (100%) | '1/1' |
| `valor_original` | 135 (100%) | 1498.580 · 2076.510 · 583.110 |
| `valor` | 135 (100%) | 1498.580 · 2076.510 · 583.110 |
| `historico` | 135 (100%) | 'MIGRACAO: 2024-02-02' |
| `valor_arec` | 135 (100%) | 1498.580 · 2076.510 · 583.110 |
| `obs` | 135 (100%) | 'DESCRICAO: Ref. Nota:13918' · 'DESCRICAO: Ref. Nota:48966' · 'DESCRICAO: Ref. Nota:48829' |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 86 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 86 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 86 (100%) | '9' · '1' |
| `nome` | 86 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE' |
| `numero` | 86 (100%) | 'SN' · 'S N' · '1014' |
| `ativo` | 86 (100%) | '1' |
| `tipo` | 86 (100%) | 'F' · 'J' |
| `id_pais` | 86 (100%) | 34 |
| `id_estado` | 86 (100%) | 22 · 14 · 24 |
| `id_cidade` | 86 (100%) | 51 · 253 · 248 |
| `id_estado2` | 86 (100%) | 22 · 14 · 24 |
| `id_cidade2` | 86 (100%) | 51 · 253 · 248 |
| `id_empresa` | 86 (100%) | 1 |
| `data_cadastro` | 86 (100%) | '2019-09-25' · '2015-11-28' · '2021-03-06' |
| `datahora_alteracao` | 86 (100%) | '2024-01-11 16:18:27' · '2024-02-02 15:34:02' · '2024-02-02 15:38:29' |
| `pode_aprazo` | 86 (100%) | 'S' |
| `pode_cartacobranca` | 86 (100%) | 'S' |
| `tabela_preco` | 86 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 86 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 86 (100%) | '(  )    -    ' |
| `obs` | 84 (98%) | 'FONE: (  )    -    \nCEL: (  )     -    \nFAX: \nMIGRACAO C · 'FONE: \nCEL: \nFAX: \nMIGRACAO CMM SISTEMAS: 2024-02-02 15: |
| `numero_cartao` | 84 (98%) | '1' · '2' · '3' |
| `avalista_cpf` | 81 (94%) | '   .   .   -  ' |
| `avalista_fone` | 81 (94%) | '(  )    -    ' |
| `cep` | 80 (93%) | '68360000' · '68371000' · '76970000' |
| `cpf_cnpj` | 76 (88%) | '00000000000' · '00000000000000' · '10573521000191' |
| `endereco` | 69 (80%) | 'TRAVESSA PEDRO REGALADO' · 'RUA CAIRU' · 'RUA DA APRONOP, 617' |
| `bairro` | 68 (79%) | 'CENTRO' · 'BELA VISTA' · 'SETOR INDUSTRIAL' |
| `apelido_adi` | 48 (56%) | 'VENDA AO CONSUMIDOR' · 'CONTABILIDADE' · 'MERCADO PAGO' |
| `rg` | 44 (51%) | 'ISENTO' · '5138639' · '8999841' |
| `razao_social` | 31 (36%) | 'CONTABILIDADE' · 'MERCADO PAGO' · 'CIELO' |
| `ie` | 30 (35%) | 'ISENTO' · '00000000000000' · '00000000907669' |
| `sexo_adi` | 7 (8%) | ' ' |
| `estcivil_adi` | 7 (8%) | ' ' |
| `telefone` | 4 (5%) | '(  )9    -    ' · '(91)93217-8200' · '(94)99119-7031' |
| `email_adi` | 4 (5%) | 'contato@cfaltamira.com.br' · 'elizangelags07@gmail.com' · 'la7392911@gmail.com' |
| `referencia` | 3 (3%) | 'ATRAS DO ESTADIO MUNICIPAL' · 'FAZ AGUA BOA' · 'ZONA RURAL' |
| `limite_credito` | 2 (2%) | 100.000 |

_Sempre vazias:_ `im`, `isuf`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+33)_

### `unidade` — 49 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 49 (100%) | 1 · 2 · 3 |
| `descricao` | 49 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 49 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 49 (100%) | '2024-01-11 16:18:27' · '2024-02-02 14:49:09' |
| `ativo` | 49 (100%) | '1' |
| `nome` | 34 (69%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 29 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 29 (100%) | 1 · 2 · 3 |
| `id_empresa` | 29 (100%) | 1 |
| `id_estado` | 29 (100%) | 14 · 24 · 22 |
| `id_cidade` | 29 (100%) | 184 · 248 · 3896 |
| `tipo` | 29 (100%) | 'J' |
| `tipo_fornecedor` | 29 (100%) | 'SEL' · 'Outros' |
| `nome` | 29 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'CONTABILIDADE' |
| `razao_social` | 29 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'CONTABILIDADE' |
| `cnpj_cpf` | 29 (100%) | '00.000.000/0000-00' · '10.573.521/0001-91' · '01.027.058/0001-91' |
| `fone` | 29 (100%) | '(  )     -   ' · '(  )     -    ' · '(  )    -    ' |
| `fax` | 29 (100%) | '(  )     -   ' · '(  )     -    ' · '(  )    -    ' |
| `ativo` | 29 (100%) | '1' |
| `ie` | 27 (93%) | 'ISENTO' · '00000000000000' · '00000000907669' |
| `obs` | 27 (93%) | 'FONE: \nCEL: \nFAX: \nMIGRACAO CMM SISTEMAS: 2024-02-02 15: |
| `cep` | 25 (86%) | '68371000' · '76970000' · '68193000' |
| `bairro` | 24 (83%) | 'SEM BAIRRO' · 'SETOR INDUSTRIAL' · 'VISTA ALEGRE' |
| `endereco` | 24 (83%) | 'RUA CAIRU' · 'RUA DA APRONOP, 617' · 'RUA PENIDO ROSA' |
| `numero` | 24 (83%) | '601' · '617' · '50' |
| `email_site` | 1 (3%) | 'contato@cfaltamira.com.br' |

_Sempre vazias:_ `id_planocontas`

### `categoria` — 18 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 18 (100%) | 1 · 2 · 3 |
| `nome` | 18 (100%) | 'PADRAO' · 'ACESSÃRIO' · 'ACESSÃRIOS DE BIKE' |
| `pode_gourmet` | 18 (100%) | 'SIM' |
| `datahora_alteracao` | 18 (100%) | '2024-01-11 16:18:27' · '2024-02-02 14:43:47' |
| `ativo` | 18 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 12 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12 (100%) | 1 · 2 · 3 |
| `nome` | 12 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE |
| `uf` | 12 (100%) | 'PA' |
| `id_estado` | 12 (100%) | 14 |
| `id_ncm` | 12 (100%) | 1 |
| `id_cst` | 12 (100%) | 14 · 15 · 19 |
| `id_cfop` | 12 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 12 (100%) | 414 |
| `id_cfop_devolucao` | 12 (100%) | 23 |
| `id_cfop_transferencia` | 12 (100%) | 311 |
| `ncm` | 12 (100%) | '00000000' |
| `pis_saida` | 12 (100%) | '07' · '01' · '04' |
| `cofins_saida` | 12 (100%) | '07' · '01' · '04' |
| `datahora_alteracao` | 12 (100%) | '2024-01-11 16:18:27' · '2024-02-02 15:35:10' |
| `ativo` | 12 (100%) | '1' |
| `genero` | 11 (92%) | '84' · '40' · '82' |
| `icms_observacao_fiscal` | 11 (92%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 5 (42%) | 7.360 · 7.350 · 4.900 |
| `ipi_cst` | 1 (8%) | '53' |
| `ipi_codigo_enquadramento` | 1 (8%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `receber` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `id_cliente` | 1 (100%) | 15 |
| `id_usuario` | 1 (100%) | 1 |
| `id_cobrador` | 1 (100%) | 1 |
| `id_vendedor` | 1 (100%) | 1 |
| `id_operador` | 1 (100%) | 1 |
| `id_pagamento` | 1 (100%) | 6 |
| `id_planocontas` | 1 (100%) | 28 |
| `id_contamovimento` | 1 (100%) | 1 |
| `tipo` | 1 (100%) | 'FD' |
| `status` | 1 (100%) | 'CA' |
| `documento` | 1 (100%) | '00' |
| `lancamento` | 1 (100%) | '2022-06-23' |
| `emissao` | 1 (100%) | '2022-06-23 15:05:32' |
| `vencimento` | 1 (100%) | '2022-06-23' |
| `parcela` | 1 (100%) | '1/1' |
| `valor_original` | 1 (100%) | 842.000 |
| `historico` | 1 (100%) | 'Migracao: 2024-02-02' |
| `obs` | 1 (100%) | 'DESCRICAO: PEÃAS DE MOTO\nNUMERO VENDA: ' |

_Sempre vazias:_ `id_convenio`, `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

