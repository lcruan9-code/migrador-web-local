# Gabarito — Ergon SAFE

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `ergonsafe` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ERGON_SAFE` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 33.130 |
| `ncm` | 10.568 |
| `ajusteestoque` | 8.332 |
| `estoque` | 8.332 |
| `estoquesaldo` | 8.332 |
| `pagar` | 5.190 |
| `receber` | 3.075 |
| `cest` | 1.188 |
| `fabricante` | 1.177 |
| `cliente` | 520 |
| `fornecedor` | 143 |
| `unidade` | 83 |
| `categoria` | 62 |
| `grupotributacao` | 10 |
| **TOTAL** | **80.142** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 33.130 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 33130 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 33130 (100%) | '1' · '2' · '4' |
| `nome` | 33130 (100%) | 'DIVERSOS' · 'GARRAFA 500ML VERDE' · 'FR PAMPERS SUPERSEC P C/10UND' |
| `id_grupotributacao` | 33130 (100%) | 5 · 7 · 6 |
| `id_categoria` | 33130 (100%) | 1 · 22 · 28 |
| `id_cfop` | 33130 (100%) | 355 · 289 |
| `id_cst` | 33130 (100%) | 21 · 14 |
| `id_ncm` | 33130 (100%) | 333 · 570 · 283 |
| `id_cest` | 33130 (100%) | 1 · 127 · 27 |
| `id_fabricante` | 33130 (100%) | 308 · 82 · 838 |
| `id_fornecedor` | 33130 (100%) | 1 |
| `id_unidade` | 33130 (100%) | 1 · 44 · 25 |
| `id_subcategoria` | 33130 (100%) | 1 |
| `id_empresa` | 33130 (100%) | 1 |
| `pode_desconto` | 33130 (100%) | 'S' |
| `pode_fracionado` | 33130 (100%) | 'N' · 'S' |
| `pode_balanca` | 33130 (100%) | 'N' |
| `pode_lote` | 33130 (100%) | 'N' |
| `pode_comissao` | 33130 (100%) | 'S' |
| `pode_lerpeso` | 33130 (100%) | 'N' |
| `pode_atualizarncm` | 33130 (100%) | 'S' |
| `datahora_cadastro` | 33130 (100%) | '2023-05-27 16:56:44' · '2020-03-19 16:56:44' · '2023-03-19 16:56:44' |
| `datahora_alteracao` | 33130 (100%) | '2023-09-11 17:17:48' · '2023-09-11 17:31:03' · '2023-09-11 17:29:19' |
| `qtd_embalagem` | 33130 (100%) | 1.000 |
| `tipo_produto` | 33130 (100%) | 'PRODUTO' |
| `ativo` | 33130 (100%) | '1' |
| `observacoes` | 33130 (100%) | '\nPRODUTO DE MIGRACAO: 2023-09-11 17:21:56' |
| `rms_med` | 33130 (100%) | '...-' · '1.1236.3417.001-6' · ' .    .    .   - ' |
| `med_podeatualizar` | 33130 (100%) | 'S' |
| `trib_pissaida` | 33130 (100%) | '07' · '00' |
| `trib_cofinssaida` | 33130 (100%) | '07' · '00' |
| `trib_genero` | 33130 (100%) | '30' · '96' · '33' |
| `trib_ipisaida` | 33125 (100%) | '52' · '53' |
| `codigo_barras` | 33049 (100%) | '9990000000012' · '7898348081989' · '7501007498683' |
| `preco_venda` | 30737 (93%) | 22.000 · 9.000 · 6.950 |
| `preco_compra` | 30483 (92%) | 7.500 · 15.580 · 8.390 |
| `valor_compra` | 30483 (92%) | 7.500 · 15.580 · 8.390 |
| `preco_custo` | 30483 (92%) | 7.500 · 15.580 · 8.390 |
| `margem_lucro` | 26094 (79%) | 41.210 · 7.270 · 34.950 |
| `descricao` | 16827 (51%) | 'DUNORT  468' · 'TAPAJOS  920' · 'ANTERIOR  675' |
| `estoque` | 8332 (25%) | 283.000 · 666.000 · 609.000 |
| `estoque_minimo` | 6482 (20%) | 1.000 · 5.000 · 2.000 |
| `referencia` | 5520 (17%) | '12345678910' · 'FREGELLS' · '577' |
| `estoque_max` | 2055 (6%) | 2.000 · 10.000 · 6.000 |
| `preco_venda2` | 1911 (6%) | 25.000 · 9.000 · 12.570 |
| `margem_lucro2` | 1705 (5%) | 60.460 · 74.760 · 22.400 |
| `origem_produto` | 193 (1%) | '2' · '1' · '5' |
| `preco_venda3` | 26 (0%) | 6.000 · 12.000 · 8.000 |
| `margem_lucro3` | 22 (0%) | 60.000 · 196.300 · 80.410 |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`
 _(+24)_

### `ncm` — 10.568 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10568 (100%) | 1 · 2 · 3 |
| `codigo` | 10568 (100%) | '00000000' · '00010643' · '00190040' |
| `ativo` | 10568 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 12.000 · 20.000 · 5.000 |
| `vigenciainicio` | 10458 (99%) | '2023-08-20' |
| `vigenciafim` | 10458 (99%) | '2023-09-30' |
| `chave` | 10458 (99%) | '87CDAB' |
| `versao` | 10458 (99%) | '23.2.C' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 14.670 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 15.450 · 16.650 |
| `descricao` | 9997 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'OUTROS ASININOS E MUARES,VIVOS' · 'BOVINOS REPRODUTORES,DE RACA PURA,PRENHE OU COM CRIA AO PE' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 8.332 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8332 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8332 (100%) | 1 |
| `id_localestoque` | 8332 (100%) | 1 |
| `id_produto` | 8332 (100%) | 100000 · 100002 · 100003 |
| `id_usuario` | 8332 (100%) | 1 |
| `estoque_desejado` | 8332 (100%) | 283.000 · 666.000 · 609.000 |
| `diferenca` | 8332 (100%) | 283.000 · 666.000 · 609.000 |
| `data_hora` | 8332 (100%) | '2023-09-11 17:22:22' |
| `obs` | 8332 (100%) | 'MIGRACAO' |
| `status` | 8332 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 8.332 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8332 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8332 (100%) | 1 |
| `id_localestoque` | 8332 (100%) | 1 |
| `id_controle` | 8332 (100%) | 1 · 2 · 3 |
| `id_produto` | 8332 (100%) | 100000 · 100002 · 100003 |
| `quantidade` | 8332 (100%) | 283.000 · 666.000 · 609.000 |
| `data_hora` | 8332 (100%) | '2023-09-11 17:22:22' |
| `operacao` | 8332 (100%) | 'E' |
| `tipo` | 8332 (100%) | 'AE' |
| `descricao_tipo` | 8332 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 8332 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 8.332 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8332 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8332 (100%) | 1 |
| `id_produto` | 8332 (100%) | 100000 · 100002 · 100003 |
| `id_localestoque` | 8332 (100%) | 1 |
| `quantidade` | 8332 (100%) | 283.000 · 666.000 · 609.000 |
| `datahora_alteracao` | 8332 (100%) | '2023-09-11 17:22:22' |

### `pagar` — 5.190 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5190 (100%) | 1 · 2 · 3 |
| `id_usuario` | 5190 (100%) | 1 |
| `id_empresa` | 5190 (100%) | 1 |
| `id_pagamento` | 5190 (100%) | 46 |
| `id_planocontas` | 5190 (100%) | 108 |
| `id_fornecedor` | 5190 (100%) | 10 · 9 · 5 |
| `id_contamovimento` | 5190 (100%) | 1 |
| `tipo` | 5190 (100%) | 'FP' |
| `status` | 5190 (100%) | 'CA' |
| `documento` | 5190 (100%) | '00' |
| `lancamento` | 5190 (100%) | '2020-11-04' · '2020-12-04' · '2020-11-30' |
| `emissao` | 5190 (100%) | '2020-11-04 17:16:18' · '2020-12-04 17:16:18' · '2020-11-30 17:16:18' |
| `vencimento` | 5190 (100%) | '2021-01-04' · '2021-01-05' · '2021-01-06' |
| `parcela` | 5190 (100%) | '1/1' |
| `historico` | 5190 (100%) | 'MIGRACAO ERGON SAFE:  2023-09-11 17:16:18' |
| `obs` | 5190 (100%) | 'DOC:  186108-D-F\nCOD:  16' · 'DOC:  1494967-1\nCOD:  17' · 'DOC:  001585112/1\nCOD:  19' |
| `valor_original` | 5188 (100%) | 784.320 · 379.330 · 620.680 |
| `valor` | 5188 (100%) | 784.320 · 379.330 · 620.680 |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `receber` — 3.075 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3075 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3075 (100%) | 1 |
| `id_cliente` | 3075 (100%) | 13 · 15 · 17 |
| `id_usuario` | 3075 (100%) | 1 |
| `id_cobrador` | 3075 (100%) | 1 |
| `id_vendedor` | 3075 (100%) | 1 |
| `id_operador` | 3075 (100%) | 1 |
| `id_pagamento` | 3075 (100%) | 6 |
| `id_planocontas` | 3075 (100%) | 29 |
| `id_contamovimento` | 3075 (100%) | 1 |
| `id_convenio` | 3075 (100%) | 1 |
| `tipo` | 3075 (100%) | 'FD' |
| `status` | 3075 (100%) | 'CA' |
| `documento` | 3075 (100%) | '00' |
| `n_documento` | 3075 (100%) | '57817' · '265572' · '276112' |
| `lancamento` | 3075 (100%) | '2015-02-13' · '2018-05-26' · '2018-07-18' |
| `emissao` | 3075 (100%) | '2015-02-13 17:10:38' · '2018-05-26 17:10:38' · '2018-07-18 17:10:38' |
| `vencimento` | 3075 (100%) | '2015-06-30' · '2018-06-25' · '2018-08-17' |
| `parcela` | 3075 (100%) | '1/1' |
| `valor_original` | 3075 (100%) | 12.300 · 15.500 · 39.750 |
| `historico` | 3075 (100%) | 'Sistema antigo [Pedido: 58132 -Mod.: 4]' · 'Sistema antigo [Pedido: 270325 -Mod.: 4]' · 'Sistema antigo [Pedido: 280836 -Mod.: 4]' |
| `obs` | 3075 (100%) | 'MIGRACAO ERGON SAFE: 2023-09-11 17:10:38' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.188 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1188 (100%) | 1 · 2 · 3 |
| `cest` | 1188 (100%) | '0000000' · '0100400' · '0109600' |
| `ncm` | 1188 (100%) | '00000000' · '39233000' · '85011019' |
| `descricao` | 1183 (100%) | 'PADRAO' · 'Reservatarios de aleo' · 'aMaquinaa de vidro elatrico de porta' |

### `fabricante` — 1.177 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1177 (100%) | 1 · 2 · 3 |
| `nome` | 1177 (100%) | 'PADRAO' · '18 ERVAS' · '1FARMA' |
| `datahora_alteracao` | 1177 (100%) | '2023-07-06 09:38:33' · '2023-09-11 16:33:16' |
| `ativo` | 1177 (100%) | '1' |

### `cliente` — 520 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 520 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 520 (100%) | '00000000000' · '82501440234' · '13374630278' |
| `ie_indicador` | 520 (100%) | '9' |
| `ativo` | 520 (100%) | '1' |
| `tipo` | 520 (100%) | 'F' · 'J' |
| `id_pais` | 520 (100%) | 34 |
| `id_estado` | 520 (100%) | 22 · 1 · 14 |
| `id_cidade` | 520 (100%) | 51 · 124 · 120 |
| `id_estado2` | 520 (100%) | 22 · 1 · 14 |
| `id_cidade2` | 520 (100%) | 51 · 124 · 120 |
| `id_empresa` | 520 (100%) | 1 |
| `data_cadastro` | 520 (100%) | '2019-09-25' · '2013-12-12' · '2013-12-16' |
| `pode_aprazo` | 520 (100%) | 'S' |
| `pode_cartacobranca` | 520 (100%) | 'S' |
| `tabela_preco` | 520 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 520 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 520 (100%) | '(  )    -    ' |
| `nome` | 518 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 518 (100%) | 'SN' |
| `cep` | 518 (100%) | '69150000' · '69153040' · '69151000' |
| `obs` | 518 (100%) | 'FONE: \nFAX: \nCELULAR: \nCONTATO: \n\nMIGRACAO ERGON SAFE: · 'FONE: 92991323456\nFAX: \nCELULAR: 991323456\nCONTATO: \n\n · 'FONE: 92992247751\nFAX: 92992231472\nCELULAR: \nCONTATO: \n |
| `numero_cartao` | 518 (100%) | '1' · '2' · '4' |
| `avalista_cpf` | 517 (99%) | '   .   .   -  ' |
| `avalista_fone` | 517 (99%) | '(  )    -    ' |
| `endereco` | 517 (99%) | 'AV AMAZONAS' · 'RUACABURI' · '7 DE SETEMBRO' |
| `bairro` | 510 (98%) | 'CENTRO' · 'DEJARD VIEIRA' · 'PALMARES' |
| `limite_credito` | 447 (86%) | 6000.000 · 600.000 · 300.000 |
| `rg` | 339 (65%) | '21562008' · '0217' · '11860863' |
| `nascimento_adi` | 75 (14%) | '1975-07-26' · '1979-09-18' · '1971-12-26' |
| `mae_adi` | 60 (12%) | 'RAIMUNDA PAULAIN DE FREITAS' · 'VANILCE PIRIS FARIAS' · 'RAIMUNDA MAGALHAES SAKAMOTO' |
| `pai_adi` | 54 (10%) | 'JOSE SAVAGE DE FREITAS' · 'JOSE CHAGAS PEREIRA' · 'MARIO MASAAK SAKAMOTO' |
| `sexo_adi` | 5 (1%) | ' ' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `datahora_alteracao` | 5 (1%) | '2023-07-06 09:38:33' · '2023-09-11 17:28:25' · '2023-09-11 17:28:30' |
| `razao_social` | 5 (1%) | 'SERVICO AUTONOMO DE AGUA ESGOTO (SAAE)' · 'E S NAKAUTH - ME' · 'J M DE SOUZA COMERCIO DE PESCADOS LTDA' |
| `ie` | 3 (1%) | '054438250' · '054376211' · '041423470' |

_Sempre vazias:_ `im`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+33)_

### `fornecedor` — 143 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 143 (100%) | 1 · 2 · 3 |
| `id_empresa` | 143 (100%) | 1 |
| `id_estado` | 143 (100%) | 14 · 1 · 4 |
| `id_cidade` | 143 (100%) | 184 · 112 · 124 |
| `tipo` | 143 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 143 (100%) | 'SEL' · 'Outros' |
| `nome` | 143 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PHARMAKOS DAMAZONIA' |
| `fone` | 143 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 143 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 143 (100%) | '1' |
| `obs` | 141 (99%) | 'FONE:  (09)2.3216-3885\nCONTATO:  \nFAX:  \nCELULAR:  \n\nM · 'FONE:  0923645278\nCONTATO:  \nFAX:  \nCELULAR:  \n\nMIGRAC · 'FONE:  (92)2123-3535\nCONTATO:  \nFAX:  \nCELULAR:  \n\nMIG |
| `cnpj_cpf` | 122 (85%) | '00.000.000/0000-00' · '04.302.688/0001-15' · '09.355.928/0001-63' |
| `cep` | 121 (85%) | '69041010' · '69050010' · '69084005' |
| `endereco` | 117 (82%) | 'AVENIDA DO TURISMO, 8090, BLOCO 1 G 1 DIMPE, TARUMA-MANAUS/ · 'RUA 222 CIDADE NOVA' · 'AV DJALMA BATISTA, 4300' |
| `bairro` | 114 (80%) | 'SEM BAIRRO' · 'TARUMA' · 'FLORES' |
| `ie` | 111 (78%) | '06200370-4' · '041550536' · '053206193' |
| `razao_social` | 84 (59%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'S A PHARMACOS E COSMETICOS LTDA' |
| `email_site` | 19 (13%) | 'PHARMAKOS@PHARMAKOS.COM.BR' · '-' · 'EMERSONSANTOS72@YAHOO' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `unidade` — 83 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 83 (100%) | 1 · 2 · 3 |
| `descricao` | 83 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 83 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 83 (100%) | '2023-07-06 09:38:33' · '2023-09-11 16:35:32' |
| `ativo` | 83 (100%) | '1' |
| `nome` | 21 (25%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 62 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 62 (100%) | 1 · 2 · 3 |
| `nome` | 62 (100%) | 'PADRAO' · 'ABSORVENTE' · 'ADOCANTE' |
| `pode_gourmet` | 62 (100%) | 'SIM' |
| `datahora_alteracao` | 62 (100%) | '2023-07-06 09:38:33' · '2023-09-11 16:32:14' |
| `ativo` | 62 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 00 * 00  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 10 (100%) | 'PA' · 'AM' |
| `id_estado` | 10 (100%) | 14 · 1 |
| `id_ncm` | 10 (100%) | 1 |
| `id_cst` | 10 (100%) | 14 · 21 |
| `id_cfop` | 10 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 10 (100%) | 414 |
| `id_cfop_devolucao` | 10 (100%) | 23 |
| `id_cfop_transferencia` | 10 (100%) | 311 |
| `ncm` | 10 (100%) | '00000000' |
| `pis_saida` | 10 (100%) | '07' · '00' |
| `cofins_saida` | 10 (100%) | '07' · '00' |
| `datahora_alteracao` | 10 (100%) | '2023-07-06 09:38:33' · '2023-09-11 17:25:15' |
| `ativo` | 10 (100%) | '1' |
| `genero` | 9 (90%) | '72' · '30' · '33' |
| `icms_observacao_fiscal` | 9 (90%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 7 (70%) | '4' · '1' · '2' |
| `ipi_cst` | 1 (10%) | '53' |
| `ipi_codigo_enquadramento` | 1 (10%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

