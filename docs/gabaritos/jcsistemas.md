# Gabarito — JC Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `jcsistemas` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\JC_SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 24.379 |
| `ajusteestoque` | 11.605 |
| `estoque` | 11.605 |
| `estoquesaldo` | 11.605 |
| `ncm` | 10.615 |
| `cest` | 1.250 |
| `cliente` | 739 |
| `receber` | 511 |
| `unidade` | 57 |
| `categoria` | 44 |
| `pagar` | 34 |
| `fornecedor` | 32 |
| `fabricante` | 6 |
| `grupotributacao` | 3 |
| **TOTAL** | **72.485** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 24.379 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 24379 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 24379 (100%) | '19200' · '00002' · '24640' |
| `nome` | 24379 (100%) | 'LAVATORIO PLASTICO KRONA 36X26BRANCO' · 'UVA VERDE' · 'COCO VERDE' |
| `id_grupotributacao` | 24379 (100%) | 2 · 3 |
| `id_categoria` | 24379 (100%) | 3 · 17 · 13 |
| `id_cfop` | 24379 (100%) | 289 · 355 |
| `id_cst` | 24379 (100%) | 14 · 21 |
| `id_ncm` | 24379 (100%) | 498 · 1 · 102 |
| `id_cest` | 24379 (100%) | 1 |
| `id_fabricante` | 24379 (100%) | 1 · 2 |
| `id_fornecedor` | 24379 (100%) | 1 · 3 · 15 |
| `id_unidade` | 24379 (100%) | 1 · 9 · 46 |
| `id_subcategoria` | 24379 (100%) | 1 |
| `id_empresa` | 24379 (100%) | 1 |
| `pode_desconto` | 24379 (100%) | 'S' |
| `pode_fracionado` | 24379 (100%) | 'N' · 'S' |
| `pode_balanca` | 24379 (100%) | 'N' |
| `pode_lote` | 24379 (100%) | 'N' |
| `pode_comissao` | 24379 (100%) | 'N' |
| `pode_lerpeso` | 24379 (100%) | 'N' |
| `pode_atualizarncm` | 24379 (100%) | 'N' |
| `datahora_cadastro` | 24379 (100%) | '2022-04-21 17:41:40' · '2018-05-28 17:41:40' · '2022-07-16 17:41:40' |
| `datahora_alteracao` | 24379 (100%) | '2022-08-29 18:02:07' · '2022-08-29 18:08:16' · '2022-08-29 18:08:20' |
| `qtd_embalagem` | 24379 (100%) | 1.000 |
| `tipo_produto` | 24379 (100%) | 'PRODUTO' |
| `ativo` | 24379 (100%) | '1' |
| `observacoes` | 24379 (100%) | '\nPRODUTO DE MIGRACAO: 2022-08-29 18:03:49' |
| `rms_med` | 24379 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 24379 (100%) | 'S' |
| `trib_icmsaliqsaida` | 24379 (100%) | 18.000 |
| `trib_pissaida` | 24379 (100%) | '99' |
| `trib_cofinssaida` | 24379 (100%) | '99' |
| `trib_genero` | 24379 (100%) | '39' · '00' · '12' |
| `preco_venda` | 24378 (100%) | 19.950 · 6.000 · 2.000 |
| `preco_compra` | 24377 (100%) | 14.260 · 6.000 · 1.500 |
| `valor_compra` | 24377 (100%) | 14.260 · 6.000 · 1.500 |
| `preco_custo` | 24377 (100%) | 14.260 · 6.000 · 1.500 |
| `codigo_barras` | 22360 (92%) | '7897801302623' · '7899023822590' · '7898530842282' |
| `margem_lucro` | 18740 (77%) | 39.900 · 33.330 · 39.580 |
| `estoque_minimo` | 14475 (59%) | 5.000 · 100.000 · 1.000 |
| `estoque` | 11605 (48%) | 1.000 · 4.366 · 5.000 |
| `preco_promocao` | 5533 (23%) | 2.000 · 0.500 · 0.400 |
| `referencia` | 454 (2%) | '09638' · '7897410113025' · '7898621550512' |
| `tipo_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`
 _(+23)_

### `ajusteestoque` — 11.605 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11605 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11605 (100%) | 1 |
| `id_localestoque` | 11605 (100%) | 1 |
| `id_produto` | 11605 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 11605 (100%) | 1 |
| `estoque_desejado` | 11605 (100%) | 1.000 · 4.366 · 5.000 |
| `diferenca` | 11605 (100%) | 1.000 · 4.366 · 5.000 |
| `data_hora` | 11605 (100%) | '2022-08-29 23:59:59' |
| `status` | 11605 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 11.605 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11605 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11605 (100%) | 1 |
| `id_localestoque` | 11605 (100%) | 1 |
| `id_controle` | 11605 (100%) | 1 · 2 · 3 |
| `id_produto` | 11605 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 11605 (100%) | 1.000 · 4.366 · 5.000 |
| `data_hora` | 11605 (100%) | '2022-08-29 23:59:59' |
| `operacao` | 11605 (100%) | 'E' |
| `tipo` | 11605 (100%) | 'AE' |
| `descricao_tipo` | 11605 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 11605 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 11.605 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11605 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11605 (100%) | 1 |
| `id_produto` | 11605 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 11605 (100%) | 1 |
| `quantidade` | 11605 (100%) | 1.000 · 4.366 · 5.000 |
| `datahora_alteracao` | 11605 (100%) | '2022-08-29 18:04:23' |

### `ncm` — 10.615 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10615 (100%) | 1 · 2 · 3 |
| `codigo` | 10615 (100%) | '00000000' · '00001112' · '01011090' |
| `ativo` | 10615 (100%) | '1' |
| `vigenciainicio` | 10337 (97%) | '2022-02-20' |
| `vigenciafim` | 10337 (97%) | '2022-03-31' |
| `chave` | 10337 (97%) | '2C01C1' |
| `versao` | 10337 (97%) | '22.1.C' |
| `aliquota_nacional` | 10336 (97%) | 7.850 · 13.450 · 17.260 |
| `aliquota_internacional` | 10336 (97%) | 9.850 · 23.490 · 18.230 |
| `aliquota_estadual` | 10336 (97%) | 15.000 · 12.000 · 18.000 |
| `descricao` | 9528 (90%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '01' · '02' · '04' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `cliente` — 739 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 739 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 739 (100%) | '9' |
| `nome` | 739 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'SAMARA RAFAELA DE SOUSA' |
| `ativo` | 739 (100%) | '1' |
| `tipo` | 739 (100%) | 'F' · 'J' |
| `id_pais` | 739 (100%) | 34 |
| `id_estado` | 739 (100%) | 22 · 10 · 27 |
| `id_cidade` | 739 (100%) | 51 · 641 · 646 |
| `id_estado2` | 739 (100%) | 22 · 10 · 27 |
| `id_cidade2` | 739 (100%) | 51 · 641 · 646 |
| `id_empresa` | 739 (100%) | 1 |
| `data_cadastro` | 739 (100%) | '2019-09-25' · '2022-08-29' |
| `pode_aprazo` | 739 (100%) | 'S' |
| `pode_cartacobranca` | 739 (100%) | 'S' |
| `tabela_preco` | 739 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 739 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 739 (100%) | '(  )    -    ' |
| `avalista_cpf` | 737 (100%) | '   .   .   -  ' |
| `avalista_fone` | 737 (100%) | '(  )    -    ' |
| `referencia` | 737 (100%) | 'SUCUPIRADOINORTEMA' · 'Sucupira do Norte' · 'Sucupira' |
| `obs` | 737 (100%) | 'FONE: \nFONE-2: \nCELULAR: \nMIGRACAO JC: 2022-08-29 17:42: · 'FONE: 999183\nFONE-2: 9935591337\nCELULAR: \nMIGRACAO JC: 2 |
| `limite_credito` | 703 (95%) | 300.000 · 25000.000 · 2500.000 |
| `bairro` | 699 (95%) | 'INTERIOR' · 'CENTRO' · 'ZONARURAL' |
| `cep` | 698 (94%) | '65000000' · '65860000' · '01009905' |
| `endereco` | 696 (94%) | 'POVOADO BARRA' · 'RUA MANOEL BENICIO DE OLIVEIRA' · 'RUA SETE DE SETEMBRO' |
| `cpf_cnpj` | 641 (87%) | '00000000000' · '02542281190' · '00312648324' |
| `numero` | 577 (78%) | 'S N' · 'MER JESSÃ' · '5545455' |
| `rg` | 380 (51%) | '0595795320162' · '0404115120102' · '07235010393' |
| `razao_social` | 53 (7%) | 'MARTINS FIDC' · 'ARMAZEM MATEUS S.A' · 'CEREALISTA SANTA FE - EIRELI - ME' |
| `ie` | 28 (4%) | '033778412007 3' · '123236690' · '293630380' |
| `sexo_adi` | 4 (1%) | ' ' |
| `estcivil_adi` | 4 (1%) | ' ' |
| `datahora_alteracao` | 4 (1%) | '2022-04-20 10:31:31' · '2022-08-29 18:07:37' · '2022-08-29 18:07:40' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+36)_

### `receber` — 511 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 511 (100%) | 1 · 2 · 3 |
| `id_empresa` | 511 (100%) | 1 |
| `id_cliente` | 511 (100%) | 39 · 42 · 233 |
| `id_usuario` | 511 (100%) | 1 |
| `id_cobrador` | 511 (100%) | 1 |
| `id_vendedor` | 511 (100%) | 1 |
| `id_operador` | 511 (100%) | 1 |
| `id_pagamento` | 511 (100%) | 6 |
| `id_planocontas` | 511 (100%) | 29 |
| `id_contamovimento` | 511 (100%) | 1 |
| `id_convenio` | 511 (100%) | 1 |
| `tipo` | 511 (100%) | 'FD' |
| `status` | 511 (100%) | 'CA' |
| `documento` | 511 (100%) | '00' |
| `lancamento` | 511 (100%) | '2016-03-17' · '2016-07-08' · '2019-04-24' |
| `emissao` | 511 (100%) | '2016-03-17 17:54:06' · '2016-07-08 17:54:06' · '2019-04-24 17:54:06' |
| `vencimento` | 511 (100%) | '2016-04-16' · '2016-08-07' · '2019-05-24' |
| `parcela` | 511 (100%) | '1/1' |
| `valor_original` | 511 (100%) | 322.250 · 2825.820 · 357.440 |
| `historico` | 511 (100%) | 'Haver: 06/05/16' · 'Haver: 02/07/2022' · 'Haver: 24/11/2021' |
| `obs` | 511 (100%) | 'LIENTE:  ELITANEA PEREIRA DOS SANTOSMigraÃ§Ã£o JC SISTEMAS: · 'LIENTE:  GILMARIO DA SILVA COSTAMigraÃ§Ã£o JC SISTEMAS: 202 · 'LIENTE:  ALZAIZAMigraÃ§Ã£o JC SISTEMAS: 2022-08-29 17:54:06 |
| `n_documento` | 489 (96%) | 'VENDA:0155957' · 'VENDA:0187142' · 'VENDA:0568864' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 57 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 57 (100%) | 1 · 2 · 3 |
| `descricao` | 57 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 57 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 57 (100%) | '2022-04-20 10:31:31' · '2022-08-29 17:34:56' |
| `ativo` | 57 (100%) | '1' |
| `nome` | 21 (37%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `nome` | 44 (100%) | 'PADRAO' · 'CONSTRUCAO DIVERSOS' · 'PIA/JANELA/PORTA' |
| `datahora_alteracao` | 44 (100%) | '2022-04-20 10:31:31' · '2022-08-29 17:35:11' |
| `ativo` | 44 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `pagar` — 34 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 34 (100%) | 1 · 2 · 3 |
| `id_usuario` | 34 (100%) | 1 |
| `id_empresa` | 34 (100%) | 1 |
| `id_pagamento` | 34 (100%) | 46 |
| `id_planocontas` | 34 (100%) | 108 |
| `id_fornecedor` | 34 (100%) | 3 · 7 · 8 |
| `id_contamovimento` | 34 (100%) | 1 |
| `tipo` | 34 (100%) | 'FP' |
| `status` | 34 (100%) | 'CA' |
| `documento` | 34 (100%) | '00' |
| `lancamento` | 34 (100%) | '2016-03-01' · '2016-02-26' · '2016-03-07' |
| `emissao` | 34 (100%) | '2016-03-01 18:01:27' · '2016-02-26 18:01:27' · '2016-03-07 18:01:27' |
| `vencimento` | 34 (100%) | '2016-04-01' · '2016-03-01' · '2016-03-22' |
| `parcela` | 34 (100%) | '1/1' |
| `valor_original` | 34 (100%) | 2893.010 · 3960.730 · 2006.530 |
| `valor` | 34 (100%) | 2893.010 · 3960.730 · 2006.530 |
| `historico` | 34 (100%) | 'BOLETO 2/3 PEDIDO RECEBIDO 050316   NOTA-1216502' · 'BOLETO 3/3 PEDIDO RECEBIDO 050316   NOTA-1216502' · 'BOLETO 1/3 PEDIDO RECEBIDO 050316   NOTA-1216502' |
| `obs` | 34 (100%) | 'FRNECEDOR:  ARMAZEM MATEUS S.A\n\nMIGRACAO JC SISTEMAS:  20 |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fornecedor` — 32 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 32 (100%) | 1 · 2 · 3 |
| `id_empresa` | 32 (100%) | 1 |
| `id_estado` | 32 (100%) | 14 · 9 · 18 |
| `id_cidade` | 32 (100%) | 184 · 5433 · 710 |
| `tipo` | 32 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 32 (100%) | 'SEL' · 'Outros' |
| `nome` | 32 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ARMAZEM MATEUS S.A' |
| `cnpj_cpf` | 32 (100%) | '00.000.000/0000-00' · '23.439.441/0015-95' · '01.838.723/0388-76' |
| `fone` | 32 (100%) | '(  )    -    ' |
| `fax` | 32 (100%) | '(  )    -    ' |
| `ativo` | 32 (100%) | '1' |
| `razao_social` | 31 (97%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ARMAZEM MATEUS S.A' |
| `ie` | 25 (78%) | '123236690' · '195069889' · '293630380' |
| `endereco` | 24 (75%) | 'ANGELIN' · 'RUA LIBERO BADARO' · 'BR 010KM' |
| `cep` | 23 (72%) | '01009905' · '12918001' · '65138000' |
| `bairro` | 22 (69%) | 'SEM BAIRRO' · 'PALMEIRA' · 'SANTA GERTRUDES' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`, `obs`

### `fabricante` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'PADRAO' · 'DIVERSAS' · 'MATERIAL DE CONSTRUCAO' |
| `datahora_alteracao` | 6 (100%) | '2022-04-20 10:31:31' · '2022-08-29 17:38:19' |
| `ativo` | 6 (100%) | '1' |

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 3 (100%) | 'PA' · 'MA' |
| `id_estado` | 3 (100%) | 14 · 10 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 21 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `pis_saida` | 3 (100%) | '07' · '99' |
| `cofins_saida` | 3 (100%) | '07' · '99' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '39' · '32' |
| `icms_saida_aliquota` | 2 (67%) | 18.000 |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

