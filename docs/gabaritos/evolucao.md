# Gabarito — Evolucao

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `evolucao` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\EVOLUCAO` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.458 |
| `cest` | 1.250 |
| `produto` | 951 |
| `ajusteestoque` | 818 |
| `estoquesaldo` | 818 |
| `estoque` | 818 |
| `fabricante` | 121 |
| `cliente` | 90 |
| `receber` | 80 |
| `unidade` | 38 |
| `fornecedor` | 5 |
| `pagar` | 4 |
| `categoria` | 2 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **15.456** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.458 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10458 (100%) | 1 · 2 · 3 |
| `codigo` | 10458 (100%) | '00000000' · '13021190' · '82055900' |
| `aliquota_estadual` | 10458 (100%) | 17.500 · 12.000 · 7.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `ativo` | 10458 (100%) | '1' |
| `descricao` | 10455 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 16.200 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 18.790 · 25.190 |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aÃ§o; esponjas para limpeza, polimento |

### `produto` — 951 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 951 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 951 (100%) | '1' · '9' · '96' |
| `nome` | 951 (100%) | 'CARBURADOR BIX 100' · 'BIELA 160' · 'PEDAL PARTIDA 125/150 09' |
| `id_grupotributacao` | 951 (100%) | 2 |
| `id_categoria` | 951 (100%) | 1 · 2 |
| `id_cfop` | 951 (100%) | 355 |
| `id_cst` | 951 (100%) | 21 |
| `id_ncm` | 951 (100%) | 2 · 3 · 4 |
| `id_cest` | 951 (100%) | 1 |
| `id_fabricante` | 951 (100%) | 97 · 50 · 37 |
| `id_fornecedor` | 951 (100%) | 1 · 4 · 5 |
| `id_unidade` | 951 (100%) | 38 · 37 · 16 |
| `id_subcategoria` | 951 (100%) | 1 |
| `id_empresa` | 951 (100%) | 1 |
| `pode_desconto` | 951 (100%) | 'S' |
| `pode_fracionado` | 951 (100%) | 'N' · 'S' |
| `pode_balanca` | 951 (100%) | 'N' · 'S' |
| `pode_lote` | 951 (100%) | 'N' |
| `pode_comissao` | 951 (100%) | 'S' |
| `pode_lerpeso` | 951 (100%) | 'N' |
| `pode_atualizarncm` | 951 (100%) | 'S' |
| `datahora_cadastro` | 951 (100%) | '2024-01-11 09:04:34' |
| `datahora_alteracao` | 951 (100%) | '2024-01-11 09:04:35' |
| `qtd_embalagem` | 951 (100%) | 1.000 |
| `tipo_produto` | 951 (100%) | 'PRODUTO' |
| `ativo` | 951 (100%) | '1' |
| `observacoes` | 951 (100%) | '\nPRODUTO DE MIGRACAO: 2024-01-11 09:04:37' |
| `rms_med` | 951 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 951 (100%) | 'S' |
| `trib_pissaida` | 951 (100%) | '07' |
| `trib_cofinssaida` | 951 (100%) | '07' |
| `trib_genero` | 951 (100%) | '13' · '82' · '84' |
| `referencia` | 950 (100%) | '10' · '100' · '101' |
| `preco_venda` | 947 (100%) | 198.000 · 148.000 · 48.000 |
| `estoque` | 818 (86%) | 1.000 · 2.000 · 3.000 |
| `preco_compra` | 360 (38%) | 92.000 · 25.510 · 22.050 |
| `valor_compra` | 360 (38%) | 92.000 · 25.510 · 22.050 |
| `preco_custo` | 360 (38%) | 92.000 · 25.510 · 22.050 |
| `margem_lucro` | 355 (37%) | 133.700 · 64.640 · 45.130 |
| `preco_venda2` | 1 (0%) | 129.900 |
| `preco_venda3` | 1 (0%) | 286.820 |
| `margem_lucro3` | 1 (0%) | 17.070 |

_Sempre vazias:_ `codigo_barras`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`
 _(+38)_

### `ajusteestoque` — 818 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 818 (100%) | 1 · 2 · 3 |
| `id_empresa` | 818 (100%) | 1 |
| `id_localestoque` | 818 (100%) | 1 |
| `id_produto` | 818 (100%) | 100000 · 100001 · 100003 |
| `id_usuario` | 818 (100%) | 1 |
| `estoque_desejado` | 818 (100%) | 1.000 · 2.000 · 3.000 |
| `diferenca` | 818 (100%) | 1.000 · 2.000 · 3.000 |
| `data_hora` | 818 (100%) | '2024-01-11 09:04:45' |
| `obs` | 818 (100%) | 'MIGRACAO' |
| `status` | 818 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 818 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 818 (100%) | 1 · 2 · 3 |
| `id_empresa` | 818 (100%) | 1 |
| `id_produto` | 818 (100%) | 100000 · 100001 · 100003 |
| `id_localestoque` | 818 (100%) | 1 |
| `quantidade` | 818 (100%) | 1.000 · 2.000 · 3.000 |
| `datahora_alteracao` | 818 (100%) | '2024-01-11 09:04:45' |

### `estoque` — 818 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 818 (100%) | 1 · 2 · 3 |
| `id_empresa` | 818 (100%) | 1 |
| `id_localestoque` | 818 (100%) | 1 |
| `id_controle` | 818 (100%) | 1 · 2 · 3 |
| `id_produto` | 818 (100%) | 100000 · 100001 · 100003 |
| `quantidade` | 818 (100%) | 1.000 · 2.000 · 3.000 |
| `data_hora` | 818 (100%) | '2024-01-11 09:04:45' |
| `operacao` | 818 (100%) | 'E' |
| `tipo` | 818 (100%) | 'AE' |
| `descricao_tipo` | 818 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 818 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fabricante` — 121 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 121 (100%) | 1 · 2 · 3 |
| `nome` | 121 (100%) | 'PADRAO' · '2 BARRAS' · 'ARS' |
| `datahora_alteracao` | 121 (100%) | '2023-07-06 09:38:33' · '2024-01-11 08:27:12' |
| `ativo` | 121 (100%) | '1' |

### `cliente` — 90 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 90 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 90 (100%) | '9' · '1' |
| `nome` | 90 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ELIAS DA SILVA' |
| `numero` | 90 (100%) | 'SN' · '5043' · '4284' |
| `ativo` | 90 (100%) | '1' |
| `tipo` | 90 (100%) | 'F' · 'J' |
| `id_pais` | 90 (100%) | 34 |
| `id_estado` | 90 (100%) | 22 · 13 |
| `id_cidade` | 90 (100%) | 51 · 5 · 1 |
| `id_estado2` | 90 (100%) | 22 · 13 |
| `id_cidade2` | 90 (100%) | 51 · 5 · 1 |
| `id_empresa` | 90 (100%) | 1 |
| `data_cadastro` | 90 (100%) | '2019-09-25' · '2023-03-09' · '2023-03-14' |
| `pode_aprazo` | 90 (100%) | 'S' |
| `pode_cartacobranca` | 90 (100%) | 'S' |
| `tabela_preco` | 90 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 90 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 90 (100%) | '(  )    -    ' |
| `endereco` | 88 (98%) | 'AVENIDA MATO GROSO' · 'AVENIDA MINAS GERAIS' · 'AV BRASIL' |
| `cep` | 88 (98%) | '76954000' · '76958000' · '78700002' |
| `bairro` | 88 (98%) | 'CENTRO' · 'LIBERDADE' · 'PRINCESA ISABEL' |
| `obs` | 88 (98%) | 'OBS1: \nOBS2: \nTEL01: \nTEL02: \nTEL03: \nMIGRACAO SIGECOM · 'OBS1: \nOBS2: \nTEL01: \nTEL02: \nTEL03: 69999081753\nMIGRA |
| `numero_cartao` | 88 (98%) | '00001' · '00002' · '00003' |
| `avalista_cpf` | 87 (97%) | '   .   .   -  ' |
| `avalista_fone` | 87 (97%) | '(  )    -    ' |
| `cpf_cnpj` | 83 (92%) | '00000000000' · '02265526240' · '63176483287' |
| `rg` | 60 (67%) | '00001116111' · '206478' · '366812' |
| `nascimento_adi` | 46 (51%) | '1978-09-06' · '1962-12-10' · '1960-07-06' |
| `pai_adi` | 18 (20%) | 'NERONI ANTERO DA SILVA' · 'FRANCISCO DE SOUZA PAULA' · 'ALFREDO CONCEIÃÃO ' |
| `mae_adi` | 17 (19%) | 'SILVANI SOUZA SILVA' · 'SELMA DE SOUZA PIMENTA' · 'NELCI MORAES ' |
| `razao_social` | 7 (8%) | 'W. O. DOS SANTOSCOMERCIO DE GAS LTDA' · 'SUPERMERCADO AMERICA' · 'GAS FAMILIA' |
| `sexo_adi` | 5 (6%) | ' ' |
| `estcivil_adi` | 5 (6%) | ' ' |
| `datahora_alteracao` | 5 (6%) | '2023-07-06 09:38:33' · '2024-01-11 09:17:06' · '2024-01-11 09:17:04' |
| `referencia` | 4 (4%) | 'IGREJA' · 'NOVA GEAZE' · '4129' |
| `ie` | 1 (1%) | '00000004342003' |
| `email_adi` | 1 (1%) | 'liquigasaltafloresta@gmail.com' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+32)_

### `receber` — 80 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 80 (100%) | 1 · 2 · 3 |
| `id_empresa` | 80 (100%) | 1 |
| `id_cliente` | 80 (100%) | 24 · 7 · 32 |
| `id_usuario` | 80 (100%) | 1 |
| `id_cobrador` | 80 (100%) | 1 |
| `id_vendedor` | 80 (100%) | 1 |
| `id_operador` | 80 (100%) | 1 |
| `id_pagamento` | 80 (100%) | 6 |
| `id_planocontas` | 80 (100%) | 28 |
| `id_contamovimento` | 80 (100%) | 1 |
| `tipo` | 80 (100%) | 'FD' |
| `status` | 80 (100%) | 'CA' |
| `documento` | 80 (100%) | '00' |
| `n_documento` | 80 (100%) | '101/1' · '123/1' · '151/1' |
| `lancamento` | 80 (100%) | '2023-04-13' · '2023-04-17' · '2023-05-15' |
| `emissao` | 80 (100%) | '2023-04-13 23:59:59' · '2023-04-17 23:59:59' · '2023-05-15 23:59:59' |
| `vencimento` | 80 (100%) | '2023-05-13' · '2023-05-17' · '2023-05-26' |
| `parcela` | 80 (100%) | '1/1' |
| `valor_original` | 80 (100%) | 45.000 · 164.000 · 253.000 |
| `historico` | 80 (100%) | 'MIGRAÃÃO SINGECOM' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2023-07-06 09:38:33' · '2024-01-11 08:37:28' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5 (100%) | 1 |
| `id_estado` | 5 (100%) | 14 · 22 |
| `id_cidade` | 5 (100%) | 184 · 5 · 15 |
| `tipo` | 5 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 5 (100%) | 'SEL' · 'Outros' |
| `nome` | 5 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SMART FOX' |
| `fone` | 5 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 5 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 5 (100%) | '1' |
| `razao_social` | 4 (80%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'M PARTS DISTRIBUIDORA DE COMPONENTES AUTOMOTIVOS LTDA EPP' |
| `cnpj_cpf` | 4 (80%) | '00.000.000/0000-00' · '13.641.635/0003-81' · '02.513.526/0002-81' |
| `bairro` | 4 (80%) | 'SEM BAIRRO' · 'SAO PAULO' · 'SETOR INDUSTRIAL' |
| `ie` | 2 (40%) | '00000004845447' · '00000001366904' |
| `endereco` | 2 (40%) | 'AVENIDA PARANA' · 'RUA CAIRU' |
| `numero` | 2 (40%) | '1140' · '601' |
| `cep` | 2 (40%) | '76987300' · '76970000' |

_Sempre vazias:_ `id_planocontas`, `email_site`, `obs`

### `pagar` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_usuario` | 4 (100%) | 1 |
| `id_empresa` | 4 (100%) | 1 |
| `id_pagamento` | 4 (100%) | 1 |
| `id_planocontas` | 4 (100%) | 38 |
| `id_fornecedor` | 4 (100%) | 4 · 5 |
| `id_contamovimento` | 4 (100%) | 1 |
| `tipo` | 4 (100%) | 'FP' |
| `status` | 4 (100%) | 'CA' |
| `documento` | 4 (100%) | '9463/1' · '9463/2' · '9463/3' |
| `lancamento` | 4 (100%) | '2023-03-27' · '2023-05-19' |
| `emissao` | 4 (100%) | '2023-03-27 00:00:00' · '2023-05-19 00:00:00' |
| `vencimento` | 4 (100%) | '2023-04-26' · '2023-05-11' · '2023-05-26' |
| `parcela` | 4 (100%) | '1/1' |
| `valor_original` | 4 (100%) | 339.580 · 339.560 · 63.980 |
| `valor` | 4 (100%) | 339.580 · 339.560 · 63.980 |
| `obs` | 4 (100%) | 'MIGRAÃÃO SIGECOM' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`, `valor_arec`

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'FERRAMENTA' |
| `pode_gourmet` | 2 (100%) | 'SIM' |
| `datahora_alteracao` | 2 (100%) | '2023-07-06 09:38:33' · '2024-01-11 08:27:01' |
| `ativo` | 2 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'RO' |
| `id_estado` | 2 (100%) | 14 · 22 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 21 |
| `id_cfop` | 2 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' |
| `cofins_saida` | 2 (100%) | '07' |
| `datahora_alteracao` | 2 (100%) | '2023-07-06 09:38:33' · '2024-01-11 09:15:18' |
| `ativo` | 2 (100%) | '1' |
| `ipi_cst` | 1 (50%) | '53' |
| `ipi_codigo_enquadramento` | 1 (50%) | '999' |
| `genero` | 1 (50%) | '13' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2023-07-06 09:38:33' |
| `ativo` | 1 (100%) | 1 |

