# Gabarito — Peggasus

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `peggasus` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\PEGGASUS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 32.043 |
| `cliente` | 12.565 |
| `ajusteestoque` | 12.294 |
| `estoque` | 12.294 |
| `estoquesaldo` | 12.294 |
| `ncm` | 10.459 |
| `receber` | 3.665 |
| `fornecedor` | 1.545 |
| `fabricante` | 1.249 |
| `cest` | 1.231 |
| `pagar` | 1.154 |
| `unidade` | 123 |
| `categoria` | 54 |
| `grupotributacao` | 36 |
| **TOTAL** | **101.006** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 32.043 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 32043 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 32043 (100%) | '00000001' · '00000002' · '00000003' |
| `nome` | 32043 (100%) | 'FARELO DE MILHO 40KG ***' · 'NITRO LIMPEX 10 67KG' · 'CORREIA TRANSMISSAO VB-078' |
| `id_grupotributacao` | 32043 (100%) | 19 · 8 · 2 |
| `id_categoria` | 32043 (100%) | 40 · 8 · 32 |
| `id_cfop` | 32043 (100%) | 289 · 355 |
| `id_cst` | 32043 (100%) | 5 · 1 · 3 |
| `id_ncm` | 32043 (100%) | 1 · 987 · 693 |
| `id_cest` | 32043 (100%) | 1 · 14 · 3 |
| `id_fabricante` | 32043 (100%) | 342 · 976 · 363 |
| `id_fornecedor` | 32043 (100%) | 732 · 366 · 337 |
| `id_unidade` | 32043 (100%) | 21 · 119 · 117 |
| `id_subcategoria` | 32043 (100%) | 1 |
| `id_empresa` | 32043 (100%) | 1 |
| `pode_desconto` | 32043 (100%) | 'S' |
| `pode_fracionado` | 32043 (100%) | 'N' · 'S' |
| `pode_balanca` | 32043 (100%) | 'N' |
| `pode_lote` | 32043 (100%) | 'N' |
| `pode_comissao` | 32043 (100%) | 'S' |
| `pode_lerpeso` | 32043 (100%) | 'N' |
| `pode_atualizarncm` | 32043 (100%) | 'S' |
| `datahora_cadastro` | 32043 (100%) | '2007-11-03 23:14:23' · '2007-12-10 12:16:43' · '2007-12-10 10:12:56' |
| `datahora_alteracao` | 32043 (100%) | '2023-07-27 11:36:22' · '2023-07-27 11:49:21' |
| `qtd_embalagem` | 32043 (100%) | 1.000 |
| `tipo_produto` | 32043 (100%) | 'PRODUTO' |
| `observacoes` | 32043 (100%) | '\nPRODUTO DE MIGRACAO: 2023-07-27 11:39:23' |
| `rms_med` | 32043 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 32043 (100%) | 'S' |
| `trib_pissaida` | 32043 (100%) | '01' · '07' · '06' |
| `trib_cofinssaida` | 32043 (100%) | '01' · '07' · '06' |
| `trib_genero` | 32043 (100%) | '00' · '85' · '73' |
| `referencia` | 31066 (97%) | 'MOINHO S.CLARA' · '0030P50-PRODUQUIMICA' · 'DISMATAL' |
| `preco_compra` | 30380 (95%) | 4.460 · 54.830 · 5.840 |
| `valor_compra` | 30380 (95%) | 4.460 · 54.830 · 5.840 |
| `preco_custo` | 30380 (95%) | 20.410 · 54.830 · 5.430 |
| `trib_pisaliqsaida` | 28620 (89%) | 1.650 · 7.600 · 1.600 |
| `trib_cofinsaliqsaida` | 28620 (89%) | 7.600 · 1.650 · 7.650 |
| `ativo` | 28542 (89%) | '1' |
| `trib_icmsaliqsaida` | 25337 (79%) | 20.000 · 12.000 · 18.000 |
| `custo_medio` | 21296 (66%) | 20.410 · 5.430 · 64.260 |
| `preco_venda` | 20791 (65%) | 24.000 · 14.500 · 47.620 |
| `margem_lucro` | 19576 (61%) | 17.590 · 73.650 · 78.620 |
| `estoque` | 12294 (38%) | 56.000 · 150.900 · 458.080 |
| `preco_venda2` | 7805 (24%) | 114.100 · 68.580 · 20.300 |
| `margem_lucro2` | 7464 (23%) | 77.560 · 45.880 · 267.090 |
| `codigo_barras` | 3260 (10%) | '7898471191067' · '7891268211733' · '7898006194358' |
| `comissao` | 27 (0%) | 15.000 · 10.000 |
| `descricao` | 6 (0%) | 'BOMBA SUBMERSA FAZAGUA ALTERADA P/ CORPO BOMBA IN 2020' · 'SUBSTITUIDO CORDA DE LACO BRANCA P/ CORDA DE LACO JUAZEIRO' · 'SUBST. CORPO CONECTOR L YAMHO 1/2' |
| `estoque_minimo` | 1 (0%) | 1.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+23)_

### `cliente` — 12.565 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12565 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 12565 (100%) | '9' |
| `ativo` | 12565 (100%) | '1' |
| `tipo` | 12565 (100%) | 'F' · 'E' · 'J' |
| `id_pais` | 12565 (100%) | 34 |
| `id_estado` | 12565 (100%) | 22 · 20 · 18 |
| `id_cidade` | 12565 (100%) | 51 · 1230 · 1077 |
| `id_estado2` | 12565 (100%) | 22 · 20 · 18 |
| `id_cidade2` | 12565 (100%) | 51 · 1230 · 1077 |
| `id_empresa` | 12565 (100%) | 1 |
| `data_cadastro` | 12565 (100%) | '2019-09-25' · '2007-10-29' · '2007-11-03' |
| `pode_aprazo` | 12565 (100%) | 'S' |
| `pode_cartacobranca` | 12565 (100%) | 'S' |
| `tabela_preco` | 12565 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 12565 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 12565 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 12564 (100%) | '00000000000' · '00000000000000' · '00000000003611' |
| `nome` | 12564 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'FRANCINILDO ANTAO DA SILVA' |
| `avalista_cpf` | 12563 (100%) | '   .   .   -  ' |
| `avalista_fone` | 12563 (100%) | '(  )    -    ' |
| `obs` | 12563 (100%) | 'Tel: \nFax: \nCel: \nTel Cob: \nOBS: \nMigracao: 2023-07-26 |
| `numero` | 12558 (100%) | 'SN' · '312' · '111' |
| `endereco` | 12249 (97%) | 'FAZENDAMARQUES,SN' · 'PCAVIGARIANTONIOJOAQUIM,22' · 'RUAJOSUEDIAS,138' |
| `bairro` | 12028 (96%) | 'CENTRO' · 'COSTAESILVA' · 'ILHOTAS' |
| `cep` | 11483 (91%) | '59600000' · '59790000' · '64000000' |
| `numero_cartao` | 7337 (58%) | '00001' · '00017' · '02261' |
| `limite_credito` | 7275 (58%) | 50.000 · 380.000 · 1000.000 |
| `razao_social` | 2417 (19%) | 'ANTONIO CLAUDECIR ALMEIDA SANT' · 'BANCO DO BRASIL S/A' · 'CIA. DE PESQUISA DE RECURSOS MINERAIS' |
| `endereco2` | 2314 (18%) | 'AV WILSON ROSADO' · 'RN 015,KM-13                                                · 'AV. HILDEBRANDO DE GOIS                                     |
| `cep2` | 2310 (18%) | '59600-000' · '59000-000' · '59607-310' |
| `bairro2` | 2264 (18%) | 'ABOLICAO' · 'ALTO DO SUMARE' · 'ZONA RURAL                              ' |
| `numero2` | 2204 (18%) | '820' · 'SN' · '150' |
| `email_adi` | 1679 (13%) | 'cont.gilmario' · '3297*2946' · '(084)    -' |
| `referencia` | 406 (3%) | 'SALA 510, EDIF. BARAO DO RIO BRANCO' · 'AP 11' · 'PARQUE DAS ROSAS' |
| `referencia2` | 181 (1%) | 'SALA 04 / ED. EDERALDO' · 'EDF.METROPOLITAN CENTER,SL 303' · 'AP 11' |
| `sexo_adi` | 4 (0%) | ' ' |
| `estcivil_adi` | 4 (0%) | ' ' |
| `datahora_alteracao` | 4 (0%) | '2023-07-06 09:38:33' · '2023-07-27 11:44:04' · '2023-07-27 11:44:07' |

_Sempre vazias:_ `ie`, `im`, `rg`, `telefone`, `tel_comercial`, `fax`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+31)_

### `ajusteestoque` — 12.294 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12294 (100%) | 1 · 2 · 3 |
| `id_empresa` | 12294 (100%) | 1 |
| `id_localestoque` | 12294 (100%) | 1 |
| `id_produto` | 12294 (100%) | 100013 · 100022 · 100024 |
| `id_usuario` | 12294 (100%) | 1 |
| `estoque_desejado` | 12294 (100%) | 56.000 · 150.900 · 458.080 |
| `diferenca` | 12294 (100%) | 56.000 · 150.900 · 458.080 |
| `data_hora` | 12294 (100%) | '2023-07-27 11:40:17' |
| `obs` | 12294 (100%) | 'MIGRACAO' |
| `status` | 12294 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 12.294 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12294 (100%) | 1 · 2 · 3 |
| `id_empresa` | 12294 (100%) | 1 |
| `id_localestoque` | 12294 (100%) | 1 |
| `id_controle` | 12294 (100%) | 1 · 2 · 3 |
| `id_produto` | 12294 (100%) | 100013 · 100022 · 100024 |
| `quantidade` | 12294 (100%) | 56.000 · 150.900 · 458.080 |
| `data_hora` | 12294 (100%) | '2023-07-27 11:40:17' |
| `operacao` | 12294 (100%) | 'E' |
| `tipo` | 12294 (100%) | 'AE' |
| `descricao_tipo` | 12294 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 12294 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 12.294 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12294 (100%) | 1 · 2 · 3 |
| `id_empresa` | 12294 (100%) | 1 |
| `id_produto` | 12294 (100%) | 100013 · 100022 · 100024 |
| `id_localestoque` | 12294 (100%) | 1 |
| `quantidade` | 12294 (100%) | 56.000 · 150.900 · 458.080 |
| `datahora_alteracao` | 12294 (100%) | '2023-07-27 11:40:17' |

### `ncm` — 10.459 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10459 (100%) | 1 · 2 · 3 |
| `codigo` | 10459 (100%) | '00000000' · '01051190' · '05069000' |
| `ativo` | 10459 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 20.000 · 7.000 · 29.000 |
| `vigenciainicio` | 10458 (100%) | '2023-05-20' |
| `vigenciafim` | 10458 (100%) | '2023-06-30' |
| `chave` | 10458 (100%) | 'FADD79' |
| `versao` | 10458 (100%) | '23.1.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.080 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 18.570 |
| `descricao` | 9344 (89%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '05' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `receber` — 3.665 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3665 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3665 (100%) | 1 |
| `id_cliente` | 3665 (100%) | 12021 · 2202 · 1578 |
| `id_usuario` | 3665 (100%) | 1 |
| `id_cobrador` | 3665 (100%) | 1 |
| `id_vendedor` | 3665 (100%) | 1 |
| `id_operador` | 3665 (100%) | 1 |
| `id_pagamento` | 3665 (100%) | 6 |
| `id_planocontas` | 3665 (100%) | 28 |
| `id_contamovimento` | 3665 (100%) | 1 |
| `tipo` | 3665 (100%) | 'FD' |
| `status` | 3665 (100%) | 'CA' |
| `documento` | 3665 (100%) | '00' |
| `n_documento` | 3665 (100%) | '000051/18' · '000100/12/1' · '000531/07' |
| `lancamento` | 3665 (100%) | '2018-10-29' · '2012-09-10' · '2007-12-12' |
| `emissao` | 3665 (100%) | '2018-10-29 00:00:00' · '2012-09-10 00:00:00' · '2007-12-12 11:03:06' |
| `vencimento` | 3665 (100%) | '2018-10-29' · '2012-10-10' · '2008-01-11' |
| `parcela` | 3665 (100%) | '1/1' · '2/2' · '3/3' |
| `historico` | 3665 (100%) | 'Migracao: 2023-07-27 10:40:20' |
| `obs` | 3665 (100%) | 'Lote: 00000048\nObs: REFERENTE ORÃAMENTO 03077573\nAdicion · 'Lote: 00000049\nObs: REFERENTE ORÃAMENTO 20002982\nAdicion · 'Lote: 00000050\nObs: REFERENTE CUPON 038551\nAdicionais: ' |
| `valor_original` | 3663 (100%) | 896.280 · 6614.320 · 261.890 |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 1.545 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1545 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1545 (100%) | 1 |
| `id_estado` | 1545 (100%) | 14 · 20 · 11 |
| `id_cidade` | 1545 (100%) | 184 · 1077 · 1230 |
| `tipo` | 1545 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 1545 (100%) | 'SEL' · 'Outros' |
| `nome` | 1545 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO (DUP.DESC.)' |
| `fone` | 1545 (100%) | '(  )     -   ' |
| `fax` | 1545 (100%) | '(  )     -   ' |
| `ativo` | 1545 (100%) | '1' |
| `obs` | 1543 (100%) | 'Tel: \nFax: \nCel: \nMigracao: 2023-07-26 11:32:04' · 'Tel: 081 34792122\nFax: 081 34792052\nCel: \nMigracao: 2023 · 'Tel: 34  218 1122\nFax: \nCel: \nMigracao: 2023-07-26 11:32 |
| `cep` | 1459 (94%) | '59600000' · '54500000' · '38402324' |
| `endereco` | 1327 (86%) | 'BR 101 SUL, KM 21,5' · 'AV. JOSE ANDRAUS GASSANI, 5400' · 'ESTRADA DOS REMEDIOS, 1780' |
| `cnpj_cpf` | 1323 (86%) | '00.000.000/0000-00' · '09.825.712/0001-14' · '43.214.055/0001-07' |
| `razao_social` | 1298 (84%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AGROFERTIL S/A INDUSTRIA E COMERCIO DE FERTILIZANT' |
| `bairro` | 1108 (72%) | 'SEM BAIRRO' · 'PONTEZINHA' · 'DISTRITO INDUST' |
| `numero` | 599 (39%) | '180' · '111' · '1111' |
| `ie` | 575 (37%) | '04728667' · '0450004414' · '060956798' |
| `email_site` | 49 (3%) | 'sergiosales.2008@oi.com.br' · 'vendas2@jprolab.com.br' · 'zagas@bol.com.br' |

_Sempre vazias:_ `id_planocontas`

### `fabricante` — 1.249 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1249 (100%) | 1 · 2 · 3 |
| `nome` | 1249 (100%) | 'PADRAO' · ' L H A GUERRA PRODUTOS VETERINARIOS ME' · '(ACQUA VITTA FLORAL LTDA' |
| `datahora_alteracao` | 1249 (100%) | '2023-07-06 09:38:33' · '2023-07-26 10:52:32' |
| `ativo` | 1249 (100%) | '1' |

### `cest` — 1.231 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1231 (100%) | 1 · 2 · 3 |
| `cest` | 1231 (100%) | '0000000' · '1006600' · '0100700' |
| `ncm` | 1231 (100%) | '00000000' · '7415' · '40169300' |
| `descricao` | 1231 (100%) | 'PADRAO' · 'Tachas, pregos, percevejos, escapulas e artefatos semelhant · 'Juntas, gaxetas e outros elementos com funaao semelhante de |

### `pagar` — 1.154 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1154 (100%) | 8 · 9 · 10 |
| `id_usuario` | 1154 (100%) | 1 |
| `id_empresa` | 1154 (100%) | 1 |
| `id_pagamento` | 1154 (100%) | 46 |
| `id_planocontas` | 1154 (100%) | 108 |
| `id_fornecedor` | 1154 (100%) | 1513 · 1459 · 1 |
| `id_contamovimento` | 1154 (100%) | 1 |
| `tipo` | 1154 (100%) | 'FP' |
| `status` | 1154 (100%) | 'CA' |
| `documento` | 1154 (100%) | '00' |
| `lancamento` | 1154 (100%) | '2023-06-02' · '2020-12-29' · '2017-05-31' |
| `emissao` | 1154 (100%) | '2023-06-02 11:32:44' · '2020-12-29 11:32:44' · '2017-05-31 11:32:44' |
| `vencimento` | 1154 (100%) | '2023-08-01' · '2027-10-30' · '2025-01-28' |
| `parcela` | 1154 (100%) | '5/6' · '83/91' · '93/120' |
| `valor_original` | 1154 (100%) | 245.840 · 793.010 · 2492.350 |
| `valor` | 1154 (100%) | 245.840 · 793.010 · 2492.350 |
| `historico` | 1154 (100%) | 'Migracao: 2023-07-27 11:32:44' |
| `valor_arec` | 1154 (100%) | 245.840 · 793.010 · 2492.350 |
| `obs` | 1154 (100%) | 'Documento: 014690/5\nNota: 014690\nObs: BOLETO OK\nLota: 01 · 'Documento: 191665202003/83\nNota: 38516072000\nObs: \nLota: · 'Documento: 001.148.926/93\nNota: 001.148.926\nObs: \nLota:  |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 123 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 123 (100%) | 1 · 2 · 3 |
| `descricao` | 123 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 123 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 123 (100%) | '2023-07-06 09:38:33' · '2023-07-26 10:42:57' |
| `ativo` | 123 (100%) | '1' |
| `nome` | 108 (88%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 54 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54 (100%) | 1 · 2 · 3 |
| `nome` | 54 (100%) | 'PADRAO' · 'ACESSORIOS AVES' · 'ACESSORIOS COUROS' |
| `pode_gourmet` | 54 (100%) | 'SIM' |
| `datahora_alteracao` | 54 (100%) | '2023-07-06 09:38:33' · '2023-07-26 13:04:50' |
| `ativo` | 54 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `nome` | 36 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 02 * 02  /  ORIGEM |
| `uf` | 36 (100%) | 'PA' · 'RN' |
| `id_estado` | 36 (100%) | 14 · 20 |
| `id_ncm` | 36 (100%) | 1 |
| `id_cst` | 36 (100%) | 14 · 1 · 2 |
| `id_cfop` | 36 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 36 (100%) | 414 |
| `id_cfop_devolucao` | 36 (100%) | 23 |
| `id_cfop_transferencia` | 36 (100%) | 311 |
| `ncm` | 36 (100%) | '00000000' |
| `pis_saida` | 36 (100%) | '07' · '01' · '02' |
| `cofins_saida` | 36 (100%) | '07' · '01' · '02' |
| `datahora_alteracao` | 36 (100%) | '2023-07-06 09:38:33' · '2023-07-27 11:43:19' |
| `ativo` | 36 (100%) | '1' |
| `genero` | 35 (97%) | '00' · '84' · '42' |
| `icms_observacao_fiscal` | 35 (97%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 17 (47%) | 20.000 |
| `pis_saida_aliquota` | 13 (36%) | 1.650 |
| `cofins_saida_aliquota` | 13 (36%) | 7.600 |
| `ipi_cst` | 1 (3%) | '53' |
| `ipi_codigo_enquadramento` | 1 (3%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

