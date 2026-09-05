# Gabarito — Smart Software

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `smartsoftware` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SMART SOFTWARE` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `5 - SEMPRE CONVERTE-LO DIRETO LA.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `receber` | 31.570 |
| `ncm` | 10.515 |
| `produto` | 2.786 |
| `cliente` | 1.473 |
| `cest` | 1.234 |
| `fabricante` | 200 |
| `unidade` | 39 |
| `categoria` | 15 |
| `grupotributacao` | 8 |
| `pagar` | 5 |
| `fornecedor` | 4 |
| **TOTAL** | **47.849** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `receber` — 31.570 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31570 (100%) | 1 · 2 · 3 |
| `id_empresa` | 31570 (100%) | 1 |
| `id_cliente` | 31570 (100%) | 54 · 55 · 56 |
| `id_usuario` | 31570 (100%) | 1 |
| `id_cobrador` | 31570 (100%) | 1 |
| `id_vendedor` | 31570 (100%) | 1 |
| `id_operador` | 31570 (100%) | 1 |
| `id_pagamento` | 31570 (100%) | 6 |
| `id_planocontas` | 31570 (100%) | 29 |
| `id_contamovimento` | 31570 (100%) | 1 |
| `tipo` | 31570 (100%) | 'FD' |
| `status` | 31570 (100%) | 'CA' |
| `documento` | 31570 (100%) | '00' |
| `n_documento` | 31570 (100%) | '517-1' · '518-1' · '527-1' |
| `lancamento` | 31570 (100%) | '2016-02-02' · '2016-02-03' · '2016-02-04' |
| `emissao` | 31570 (100%) | '2016-02-02 17:14:12' · '2016-02-03 17:14:12' · '2016-02-04 17:14:12' |
| `vencimento` | 31570 (100%) | '2016-03-03' · '2016-03-04' · '2016-03-05' |
| `parcela` | 31570 (100%) | '1/1' |
| `valor_original` | 31570 (100%) | 63.000 · 10.300 · 45.900 |
| `historico` | 31570 (100%) | 'MIGRACAO SMART SOFTWARE: 2023-10-19 17:14:12' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `ncm` — 10.515 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10515 (100%) | 1 · 2 · 3 |
| `codigo` | 10515 (100%) | '00000000' · '19021900' · '25059000' |
| `ativo` | 10515 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 19.000 · 12.000 · 7.000 |
| `vigenciainicio` | 10458 (99%) | '2023-08-20' |
| `vigenciafim` | 10458 (99%) | '2023-09-30' |
| `chave` | 10458 (99%) | '87CDAB' |
| `versao` | 10458 (99%) | '23.2.C' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 15.400 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 19.210 · 10.880 |
| `descricao` | 10089 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '02' · '01' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 2.786 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2786 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 2786 (100%) | '2' · '3' · '4' |
| `nome` | 2786 (100%) | 'PEDRA' · 'AREIA' · 'CAL VIRGEM MOTTIN & PAVIN 20 KG' |
| `id_grupotributacao` | 2786 (100%) | 2 · 6 · 4 |
| `id_categoria` | 2786 (100%) | 1 · 4 · 10 |
| `id_cfop` | 2786 (100%) | 289 · 355 |
| `id_cst` | 2786 (100%) | 14 · 21 · 19 |
| `id_ncm` | 2786 (100%) | 5 · 3 · 6 |
| `id_cest` | 2786 (100%) | 1 · 52 · 35 |
| `id_fabricante` | 2786 (100%) | 112 · 126 · 195 |
| `id_fornecedor` | 2786 (100%) | 1 |
| `id_unidade` | 2786 (100%) | 12 · 21 · 1 |
| `id_subcategoria` | 2786 (100%) | 1 |
| `id_empresa` | 2786 (100%) | 1 |
| `pode_desconto` | 2786 (100%) | 'S' |
| `pode_fracionado` | 2786 (100%) | 'S' · 'N' |
| `pode_balanca` | 2786 (100%) | 'N' |
| `pode_lote` | 2786 (100%) | 'N' · 'S' |
| `pode_comissao` | 2786 (100%) | 'S' |
| `pode_lerpeso` | 2786 (100%) | 'N' |
| `pode_atualizarncm` | 2786 (100%) | 'S' |
| `datahora_cadastro` | 2786 (100%) | '2015-10-26 17:03:58' · '2015-11-30 17:03:58' · '2015-12-01 17:03:58' |
| `datahora_alteracao` | 2786 (100%) | '2023-10-19 17:33:23' · '2023-10-19 17:48:40' · '2023-10-19 17:48:56' |
| `qtd_embalagem` | 2786 (100%) | 1.000 |
| `tipo_produto` | 2786 (100%) | 'PRODUTO' |
| `ativo` | 2786 (100%) | '1' |
| `observacoes` | 2786 (100%) | '\nPRODUTO DE MIGRACAO: 2023-10-19 17:33:35' |
| `rms_med` | 2786 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 2786 (100%) | 'S' |
| `trib_pissaida` | 2786 (100%) | '01' · '99' |
| `trib_cofinssaida` | 2786 (100%) | '01' · '99' |
| `trib_genero` | 2786 (100%) | '25' · '69' · '68' |
| `preco_venda` | 2729 (98%) | 122.000 · 180.000 · 22.050 |
| `preco_compra` | 2479 (89%) | 76.500 · 121.500 · 14.700 |
| `valor_compra` | 2479 (89%) | 76.500 · 121.500 · 14.700 |
| `preco_custo` | 2479 (89%) | 76.500 · 121.500 · 14.700 |
| `margem_lucro` | 2479 (89%) | 59.480 · 48.150 · 50.000 |
| `preco_promocao` | 160 (6%) | 60.000 · 61.500 · 89.000 |
| `codigo_barras` | 65 (2%) | '38' · '95' · '139' |
| `estoque_minimo` | 22 (1%) | 10.000 · 1.000 · 72.000 |
| `estoque_max` | 22 (1%) | 500.000 · 300.000 · 200.000 |
| `descricao` | 14 (1%) | 'COM CABO' · 'C ROLO' · '20X14X9' |
| `local` | 8 (0%) | 'ELETROMAR' · 'INCEPA' |
| `referencia` | 6 (0%) | '152' · ',,,,,,,,,,,,,,,,,,,,' · '2022' |
| `peso_bruto` | 3 (0%) | 8.200 · 50.000 · 40.700 |
| `tipo_med` | 3 (0%) | ' ' |
| `tabela_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `trib_ipisaida` | 3 (0%) | '  ' |
| `peso_liquido` | 1 (0%) | 8.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque`, `estoque_tara`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+26)_

### `cliente` — 1.473 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1473 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1473 (100%) | '9' |
| `nome` | 1473 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'SSS' |
| `ativo` | 1473 (100%) | '1' |
| `tipo` | 1473 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 1473 (100%) | 34 |
| `id_estado` | 1473 (100%) | 22 · 17 · 24 |
| `id_cidade` | 1473 (100%) | 51 · 3974 · 3896 |
| `id_estado2` | 1473 (100%) | 22 · 17 · 24 |
| `id_cidade2` | 1473 (100%) | 51 · 3974 · 3896 |
| `id_empresa` | 1473 (100%) | 1 |
| `data_cadastro` | 1473 (100%) | '2019-09-25' · '2010-07-02' · '2015-10-26' |
| `pode_aprazo` | 1473 (100%) | 'S' |
| `pode_cartacobranca` | 1473 (100%) | 'S' |
| `tabela_preco` | 1473 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1473 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1473 (100%) | '(  )    -    ' |
| `sexo_adi` | 1472 (100%) | ' ' · 'Feminino' · 'Masculino' |
| `bairro` | 1471 (100%) | 'CENTRAL' · 'CENTRO' · 'PORTO BANANEIRA' |
| `obs` | 1471 (100%) | 'FONE: \nFAX: \nCEL: \nMIGRACAO SMART SOTWARE: 2023-10-19 17 |
| `numero_cartao` | 1471 (100%) | '-1' · '3' · '6' |
| `estcivil_adi` | 1470 (100%) | ' ' · 'Casado' |
| `avalista_cpf` | 1470 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1470 (100%) | '(  )    -    ' |
| `endereco` | 763 (52%) | 'RUA DUQUE DE CAXIAS' · 'RODOVIA PR 239' · 'PRACA JOAO XXII' |
| `numero` | 606 (41%) | '673' · 'KM 1.5' · '996' |
| `cpf_cnpj` | 515 (35%) | '00000000000' · '05770066903' · '77863223010412' |
| `cep` | 411 (28%) | '87345000' · '87309120' · '85400000' |
| `rg` | 231 (16%) | '99159189' · '34369631' · '99759526' |
| `apelido_adi` | 138 (9%) | 'THIAGO LUZ' · 'DECIO' · 'PAVÃOZINHO' |
| `razao_social` | 101 (7%) | 'C.VALE COOPERATIVA AGROINDUSTRIAL' · 'PREFEITURA MUNICIPAL DE CAMPINA DA LAGOA PR' · 'FUNDO MUNICIPAL SAUDE CAMPINA DA LAGOA' |
| `ie` | 62 (4%) | '9048879869' · '9062639803' · '8110100737' |
| `limite_credito` | 35 (2%) | 1000.000 · 10000000.000 · 1.000 |
| `referencia` | 33 (2%) | 'AP 01' · 'CONJUNTO ANDORINHA' · 'ESTRADA SALES' |
| `email_adi` | 30 (2%) | 'thiago_luzcosta@hotmail.com' · 'rafaela@slavierobsb.com.br' · 'construtoracobrebem@hotmail.com' |
| `nascimento_adi` | 25 (2%) | '2001-07-06' · '1942-08-28' · '2062-01-14' |
| `datahora_alteracao` | 5 (0%) | '2023-07-06 09:38:33' · '2023-10-19 17:42:21' · '2023-10-19 17:42:20' |
| `orgao` | 4 (0%) | 'SSP' · 'SSPR' · '28/11/2005' |
| `pai_adi` | 4 (0%) | 'FATIMO BONARIO SOARES' · 'BERNADINHO JOSE  GONÃALVEZ' · 'OLAVO FERREIRA' |
| `mae_adi` | 4 (0%) | 'MARIA ' · 'JOSEFA MARIA JESUS' · 'EDITE FERREIRA ' |
| `conjuje` | 1 (0%) | 'ANA ALICE CAMARGO VIEIRA' |
| `im` | 1 (0%) | '298840049' |

_Sempre vazias:_ `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`
 _(+27)_

### `cest` — 1.234 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1234 (100%) | 1 · 2 · 3 |
| `cest` | 1234 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1234 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1234 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `fabricante` — 200 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 200 (100%) | 1 · 2 · 3 |
| `nome` | 200 (100%) | 'PADRAO' · 'ADERE' · 'ALESSI' |
| `datahora_alteracao` | 200 (100%) | '2023-07-06 09:38:33' · '2023-10-19 16:57:03' |
| `ativo` | 200 (100%) | '1' |

### `unidade` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `descricao` | 39 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 39 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 39 (100%) | '2023-07-06 09:38:33' · '2023-10-19 16:58:23' |
| `ativo` | 39 (100%) | '1' |
| `nome` | 24 (62%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'PADRAO' · 'ACABAMENTO' · 'BROCAS IRWIN' |
| `datahora_alteracao` | 15 (100%) | '2023-07-06 09:38:33' · '2023-10-19 17:01:41' |
| `ativo` | 15 (100%) | 1 |
| `pode_gourmet` | 1 (7%) | 'SIM' |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 8 (100%) | 'PA' · 'PR' |
| `id_estado` | 8 (100%) | 14 · 17 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 · 19 · 21 |
| `id_cfop` | 8 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `pis_saida` | 8 (100%) | '07' · '01' · '99' |
| `cofins_saida` | 8 (100%) | '07' · '01' · '99' |
| `datahora_alteracao` | 8 (100%) | '2023-07-06 09:38:33' · '2023-10-19 17:41:43' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 7 (88%) | '25' · '39' · '94' |
| `icms_observacao_fiscal` | 7 (88%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (12%) | '53' |
| `ipi_codigo_enquadramento` | 1 (12%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `pagar` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `id_usuario` | 5 (100%) | 1 |
| `id_empresa` | 5 (100%) | 1 |
| `id_pagamento` | 5 (100%) | 46 |
| `id_planocontas` | 5 (100%) | 108 |
| `id_fornecedor` | 5 (100%) | 4 |
| `id_contamovimento` | 5 (100%) | 1 |
| `tipo` | 5 (100%) | 'FP' |
| `status` | 5 (100%) | 'CA' |
| `documento` | 5 (100%) | '00' |
| `lancamento` | 5 (100%) | '2015-10-26' |
| `emissao` | 5 (100%) | '2015-10-26 17:31:39' |
| `vencimento` | 5 (100%) | '2015-11-25' · '2015-12-25' · '2016-01-25' |
| `parcela` | 5 (100%) | '1/1' |
| `valor_original` | 5 (100%) | 2000.000 |
| `valor` | 5 (100%) | 2000.000 |
| `historico` | 5 (100%) | 'Migracao: 2023-10-19' |
| `valor_arec` | 5 (100%) | 2000.000 |
| `obs` | 5 (100%) | 'DATA PAG: 2015-10-26\nRS PAGO: 0\nNOTA: ' · 'DATA PAG: \nRS PAGO: 0\nNOTA: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4 (100%) | 1 |
| `id_estado` | 4 (100%) | 14 · 17 |
| `id_cidade` | 4 (100%) | 184 · 3974 · 4163 |
| `tipo` | 4 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 4 (100%) | 'SEL' · 'Outros' |
| `nome` | 4 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SSS' |
| `bairro` | 4 (100%) | 'SEM BAIRRO' · 'CENTRAL' · 'CENTRO' |
| `fone` | 4 (100%) | '(  )     -   ' |
| `fax` | 4 (100%) | '(  )     -   ' |
| `ativo` | 4 (100%) | '1' |
| `razao_social` | 2 (50%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `cnpj_cpf` | 2 (50%) | '00.000.000/0000-00' |
| `obs` | 2 (50%) | 'FONE: \nFAX: \nMigracao: 2023-10-19' |
| `cep` | 1 (25%) | '87345000' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `email_site`

