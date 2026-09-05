# Gabarito — Xfarma - Sysnet

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `xfarmasysnet` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\XFARMA - SYSNET` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 42.959 |
| `ncm` | 10.466 |
| `cest` | 1.240 |
| `ajusteestoque` | 676 |
| `estoque` | 676 |
| `estoquesaldo` | 676 |
| `fornecedor` | 405 |
| `fabricante` | 180 |
| `unidade` | 38 |
| `cliente` | 23 |
| `subcategoria` | 21 |
| `receber` | 15 |
| `pagar` | 14 |
| `grupotributacao` | 4 |
| `categoria` | 2 |
| **TOTAL** | **57.395** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 42.959 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 42959 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 42959 (100%) | '000001' · '000002' · '000003' |
| `nome` | 42959 (100%) | '19 POWER ADE 500ML' · '20 BI' · '20 BI 5 CAPS' |
| `id_grupotributacao` | 42959 (100%) | 4 · 3 · 2 |
| `id_categoria` | 42959 (100%) | 2 · 1 |
| `id_cfop` | 42959 (100%) | 355 · 289 |
| `id_cst` | 42959 (100%) | 21 · 14 · 13 |
| `id_ncm` | 42959 (100%) | 56 · 46 · 60 |
| `id_cest` | 42959 (100%) | 11 · 6 · 16 |
| `id_fabricante` | 42959 (100%) | 1 · 130 · 40 |
| `id_fornecedor` | 42959 (100%) | 507 · 167 · 358 |
| `id_unidade` | 42959 (100%) | 1 · 27 · 31 |
| `id_subcategoria` | 42959 (100%) | 8 · 4 · 18 |
| `id_empresa` | 42959 (100%) | 1 |
| `pode_desconto` | 42959 (100%) | 'S' |
| `pode_fracionado` | 42959 (100%) | 'N' |
| `pode_balanca` | 42959 (100%) | 'N' |
| `pode_lote` | 42959 (100%) | 'N' |
| `pode_comissao` | 42959 (100%) | 'S' |
| `pode_lerpeso` | 42959 (100%) | 'N' |
| `pode_atualizarncm` | 42959 (100%) | 'S' |
| `datahora_cadastro` | 42959 (100%) | '2022-10-13 08:53:45' · '2022-10-14 08:53:45' · '2022-10-15 08:53:45' |
| `datahora_alteracao` | 42959 (100%) | '2023-07-28 10:05:20' · '2023-07-28 09:22:21' · '2023-07-28 10:05:59' |
| `preco_venda` | 42959 (100%) | 6.990 · 237.000 · 66.488 |
| `qtd_embalagem` | 42959 (100%) | 1.000 · 20.000 · 6.000 |
| `tipo_produto` | 42959 (100%) | 'PRODUTO' |
| `ativo` | 42959 (100%) | '1' |
| `observacoes` | 42959 (100%) | '\nPRODUTO DE MIGRACAO: 2023-07-28 09:25:38' |
| `rms_med` | 42959 (100%) | ' .    .    .   - ' · '1.8326.0386.002-2' · '1.0497.0089.010-9' |
| `med_podeatualizar` | 42959 (100%) | 'S' |
| `trib_pissaida` | 42959 (100%) | '07' |
| `trib_cofinssaida` | 42959 (100%) | '07' |
| `trib_genero` | 42959 (100%) | '30' · '96' · '38' |
| `trib_icmsaliqsaida` | 42815 (100%) | 17.000 |
| `preco_compra` | 42134 (98%) | 3.450 · 173.270 · 48.180 |
| `valor_compra` | 42134 (98%) | 3.450 · 173.270 · 48.180 |
| `preco_custo` | 42134 (98%) | 3.450 · 173.270 · 48.180 |
| `codigo_barras` | 42038 (98%) | '7894900123562' · '7891317129958' · '7891317158705' |
| `margem_lucro` | 41439 (96%) | 102.610 · 36.780 · 38.000 |
| `descricao` | 32847 (76%) | 'SABOR TANGERINA' · 'CT 30 CAPS' · '5 CAPS' |
| `med_precovendafpop` | 15423 (36%) | 5.990 · 237.000 · 54.690 |
| `estoque_minimo` | 9286 (22%) | 10.000 · 1.000 · 4.000 |
| `referencia` | 921 (2%) | '750100134035' · '978100000369' · '978100000429' |
| `estoque` | 676 (2%) | 3.000 · 40.000 · 5.000 |
| `data_promocaoinicial` | 13 (0%) | '2022-10-15' · '2022-10-01' · '2022-10-16' |
| `data_promocaofinal` | 13 (0%) | '2022-10-31' |
| `preco_antigo` | 7 (0%) | 2.500 · 2.990 · 1.500 |
| `tipo_med` | 3 (0%) | ' ' |
| `tabela_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `trib_ipisaida` | 3 (0%) | '  ' |
| `preco_promocao` | 1 (0%) | 45.820 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `valor_frete`, `ipi`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+24)_

### `ncm` — 10.466 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10466 (100%) | 1 · 2 · 3 |
| `codigo` | 10466 (100%) | '00000000' · '01011100' · '01011900' |
| `ativo` | 10466 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 15.000 · 12.000 · 20.000 |
| `vigenciainicio` | 10458 (100%) | '2023-05-20' |
| `vigenciafim` | 10458 (100%) | '2023-06-30' |
| `chave` | 10458 (100%) | 'FADD79' |
| `versao` | 10458 (100%) | '23.1.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 14.410 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 18.510 |
| `descricao` | 10334 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.240 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1240 (100%) | 1 · 2 · 3 |
| `cest` | 1240 (100%) | '0000000' · '0100100' · '0100500' |
| `ncm` | 1240 (100%) | '00000000' · '38151210' · '39263000' |
| `descricao` | 1238 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Frisos, decalques, molduras e acabamentos' |

### `ajusteestoque` — 676 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 676 (100%) | 1 · 2 · 3 |
| `id_empresa` | 676 (100%) | 1 |
| `id_localestoque` | 676 (100%) | 1 |
| `id_produto` | 676 (100%) | 100011 · 100014 · 100034 |
| `id_usuario` | 676 (100%) | 1 |
| `estoque_desejado` | 676 (100%) | 3.000 · 40.000 · 5.000 |
| `diferenca` | 676 (100%) | 3.000 · 40.000 · 5.000 |
| `data_hora` | 676 (100%) | '2023-07-28 09:47:35' |
| `obs` | 676 (100%) | 'MIGRACAO' |
| `status` | 676 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 676 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 676 (100%) | 1 · 2 · 3 |
| `id_empresa` | 676 (100%) | 1 |
| `id_localestoque` | 676 (100%) | 1 |
| `id_controle` | 676 (100%) | 1 · 2 · 3 |
| `id_produto` | 676 (100%) | 100011 · 100014 · 100034 |
| `quantidade` | 676 (100%) | 3.000 · 40.000 · 5.000 |
| `data_hora` | 676 (100%) | '2023-07-28 09:47:35' |
| `operacao` | 676 (100%) | 'E' |
| `tipo` | 676 (100%) | 'AE' |
| `descricao_tipo` | 676 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 676 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 676 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 676 (100%) | 1 · 2 · 3 |
| `id_empresa` | 676 (100%) | 1 |
| `id_produto` | 676 (100%) | 100011 · 100014 · 100034 |
| `id_localestoque` | 676 (100%) | 1 |
| `quantidade` | 676 (100%) | 3.000 · 40.000 · 5.000 |
| `datahora_alteracao` | 676 (100%) | '2023-07-28 09:47:35' |

### `fornecedor` — 405 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 405 (100%) | 1 · 2 · 3 |
| `id_empresa` | 405 (100%) | 1 |
| `id_estado` | 405 (100%) | 14 · 10 · 7 |
| `id_cidade` | 405 (100%) | 184 · 645 · 5564 |
| `tipo` | 405 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 405 (100%) | 'SEL' · 'Outros' |
| `nome` | 405 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NAT PLUS ALIMENTOS NATURAIS' |
| `fone` | 405 (100%) | '(  )     -   ' · '(  )    -    ' |
| `fax` | 405 (100%) | '(  )     -   ' · '(  )    -    ' |
| `ativo` | 405 (100%) | '1' |
| `bairro` | 403 (100%) | 'SEM BAIRRO' · 'SAMAMBAIA' · 'SAMAMBAIA NORTE' |
| `obs` | 403 (100%) | 'FONE-1: (67)3802314\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO- · 'FONE-1: 0\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2: \nCEL-1 · 'FONE-1: 30473717\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2:  |
| `endereco` | 401 (99%) | 'SEM ENDERECO' · 'QI 616 CONJ 001 LOTE 01' · 'QI 17 LOTE 15 SAMAMBAIA NORTE' |
| `cep` | 396 (98%) | '72000000' · '72322801' · '72135170' |
| `cnpj_cpf` | 393 (97%) | '00.000.000/0000-00' · '06.018.557/0001-36' · '08.618.022/0005-55' |
| `ie` | 391 (97%) | 'ISENTO' · '0780514200203' · '0760234600169' |
| `razao_social` | 168 (41%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NAT PLUS ALIMENTOS NATURAIS' |
| `numero` | 10 (2%) | '06886' · '00000' · '00150' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `fabricante` — 180 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 180 (100%) | 1 · 2 · 3 |
| `nome` | 180 (100%) | 'PADRAO' · ' 3M IMPERIAL' · ' BRASFORT' |
| `datahora_alteracao` | 180 (100%) | '2023-07-06 09:38:33' · '2023-07-27 17:39:03' |
| `ativo` | 180 (100%) | '1' |

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2023-07-06 09:38:33' · '2023-07-27 17:45:02' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 23 (100%) | '9' |
| `nome` | 23 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `ativo` | 23 (100%) | '1' |
| `tipo` | 23 (100%) | 'F' |
| `id_pais` | 23 (100%) | 34 |
| `id_estado` | 23 (100%) | 22 · 7 · 10 |
| `id_cidade` | 23 (100%) | 51 · 5564 · 645 |
| `id_estado2` | 23 (100%) | 22 · 7 · 10 |
| `id_cidade2` | 23 (100%) | 51 · 5564 · 645 |
| `id_empresa` | 23 (100%) | 1 |
| `data_cadastro` | 23 (100%) | '2019-09-25' · '2013-08-01' · '2022-11-09' |
| `pode_aprazo` | 23 (100%) | 'S' |
| `pode_cartacobranca` | 23 (100%) | 'S' |
| `tabela_preco` | 23 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 23 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 23 (100%) | '(  )    -    ' |
| `avalista_cpf` | 23 (100%) | '   .   .   -  ' |
| `avalista_fone` | 23 (100%) | '(  )    -    ' |
| `numero` | 21 (91%) | '01114' · '00150' · '00010' |
| `obs` | 21 (91%) | 'FONE-1: (61)0000-0000\nFONE-2: (61)0000-0000\nFONE-3: \nCEL · 'FONE-1: \nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO MAXPRO: 2023- |
| `endereco` | 17 (74%) | 'BRASILIA' · 'RUA 24 DE JUNHO' · 'SRTVS' |
| `cep` | 14 (61%) | '72000000' · '65665000' · '65670000' |
| `bairro` | 12 (52%) | 'BRASILIA' · 'CENTRO' · 'CAJAZEIRAS' |
| `apelido_adi` | 12 (52%) | 'CONSUMIDOR' · 'KAROL' · 'XFARMA COMAPNY' |
| `cpf_cnpj` | 4 (17%) | '00000000000' |
| `sexo_adi` | 2 (9%) | ' ' |
| `estcivil_adi` | 2 (9%) | ' ' |
| `datahora_alteracao` | 2 (9%) | '2023-07-06 09:38:33' |
| `rg` | 2 (9%) | 'ISENTO' |
| `orgao` | 2 (9%) | 'SSP' |

_Sempre vazias:_ `ie`, `im`, `razao_social`, `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`
 _(+38)_

### `subcategoria` — 21 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21 (100%) | 1 · 2 · 3 |
| `id_categoria` | 21 (100%) | 1 |
| `nome` | 21 (100%) | 'PADRAO' · 'ACESSORIOS' · 'EQUIPAMENTOS' |
| `datahora_alteracao` | 21 (100%) | '2023-07-06 09:38:33' · '2023-07-27 17:27:09' |
| `ativo` | 21 (100%) | 1 |

### `receber` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15 (100%) | 1 |
| `id_cliente` | 15 (100%) | 328 · 333 · 338 |
| `id_usuario` | 15 (100%) | 1 |
| `id_cobrador` | 15 (100%) | 1 |
| `id_vendedor` | 15 (100%) | 1 |
| `id_operador` | 15 (100%) | 1 |
| `id_pagamento` | 15 (100%) | 6 |
| `id_planocontas` | 15 (100%) | 28 |
| `id_contamovimento` | 15 (100%) | 1 |
| `tipo` | 15 (100%) | 'FD' |
| `status` | 15 (100%) | 'CA' |
| `documento` | 15 (100%) | '00' |
| `n_documento` | 15 (100%) | '0146127/01' · '0157599/01' · '0168015/01' |
| `lancamento` | 15 (100%) | '2023-05-03' · '2023-05-16' · '2023-05-26' |
| `emissao` | 15 (100%) | '2023-05-03 09:20:00' · '2023-05-16 09:20:00' · '2023-05-26 09:20:00' |
| `vencimento` | 15 (100%) | '2023-06-03' · '2023-06-16' · '2023-06-26' |
| `parcela` | 15 (100%) | '1/1' |
| `valor_original` | 15 (100%) | 30.000 · 43.500 · 64.900 |
| `historico` | 15 (100%) | 'MIGRACAO MAXPRO: 2023-07-28 09:20:00' |
| `obs` | 15 (100%) | 'COD VENDA: 0146127\nTIPO: \nCUPOM: ' · 'COD VENDA: 0157599\nTIPO: \nCUPOM: ' · 'COD VENDA: 0168015\nTIPO: \nCUPOM: ' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `pagar` — 14 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14 (100%) | 1 · 2 · 3 |
| `id_usuario` | 14 (100%) | 1 |
| `id_empresa` | 14 (100%) | 1 |
| `id_pagamento` | 14 (100%) | 46 |
| `id_planocontas` | 14 (100%) | 108 |
| `id_fornecedor` | 14 (100%) | 714 · 696 · 706 |
| `id_contamovimento` | 14 (100%) | 1 |
| `tipo` | 14 (100%) | 'FP' |
| `status` | 14 (100%) | 'CA' |
| `documento` | 14 (100%) | '00' |
| `numero_nf` | 14 (100%) | '187957' · '298362' · '189657' |
| `lancamento` | 14 (100%) | '2023-05-17' · '2023-05-24' · '2023-05-30' |
| `emissao` | 14 (100%) | '2023-05-17 09:21:17' · '2023-05-24 09:21:17' · '2023-05-30 09:21:17' |
| `vencimento` | 14 (100%) | '2023-08-09' · '2023-07-31' · '2023-08-21' |
| `parcela` | 14 (100%) | '1/1' |
| `valor_original` | 14 (100%) | 190.760 · 241.550 · 208.620 |
| `valor` | 14 (100%) | 190.760 · 241.550 · 208.620 |
| `historico` | 14 (100%) | 'MIGRACAO MAXPRO: 2023-07-28 09:21:17' |
| `obs` | 14 (100%) | 'COD CONTA: \nDOCUMENTO: 003\nNOTA FISCAL: 187957\nESPECIE:  · 'COD CONTA: \nDOCUMENTO: 002\nNOTA FISCAL: 298362\nESPECIE:  · 'COD CONTA: \nDOCUMENTO: 003\nNOTA FISCAL: 189657\nESPECIE:  |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'MA' |
| `id_estado` | 4 (100%) | 14 · 10 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 13 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' |
| `cofins_saida` | 4 (100%) | '07' |
| `datahora_alteracao` | 4 (100%) | '2023-07-06 09:38:33' · '2023-07-28 10:03:18' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '99' · '30' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 2 (50%) | 17.000 |
| `ipi_cst` | 1 (25%) | '53' |
| `ipi_codigo_enquadramento` | 1 (25%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'MEDICAMENTOS' |
| `pode_gourmet` | 2 (100%) | 'SIM' |
| `datahora_alteracao` | 2 (100%) | '2023-07-06 09:38:33' · '2023-07-27 17:26:53' |
| `ativo` | 2 (100%) | 1 |

_Sempre vazias:_ `comissao`

