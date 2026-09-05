# Gabarito — Cypher

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `cypher` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\CYPHER` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `3 - OBS BANCO 1.txt` |
| Script de mapeamento | `3 - OBS BANCO 2.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `cliente` | 11.349 |
| `ncm` | 10.396 |
| `produto` | 3.944 |
| `ajusteestoque` | 3.389 |
| `estoque` | 3.389 |
| `estoquesaldo` | 3.389 |
| `receber` | 1.316 |
| `cest` | 1.252 |
| `fornecedor` | 254 |
| `fabricante` | 245 |
| `pagar` | 201 |
| `unidade` | 41 |
| `categoria` | 13 |
| `grupotributacao` | 8 |
| **TOTAL** | **39.186** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `cliente` — 11.349 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11349 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 11349 (100%) | '9' |
| `nome` | 11349 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'FRANCISCO SOUSA DA SILVA' |
| `tipo` | 11349 (100%) | 'F' · 'J' |
| `id_pais` | 11349 (100%) | 34 |
| `id_estado` | 11349 (100%) | 22 · 7 · 9 |
| `id_cidade` | 11349 (100%) | 51 · 5564 · 5471 |
| `id_estado2` | 11349 (100%) | 22 · 7 · 9 |
| `id_cidade2` | 11349 (100%) | 51 · 5564 · 5471 |
| `id_empresa` | 11349 (100%) | 1 |
| `data_cadastro` | 11349 (100%) | '2019-09-25' · '2020-08-02' · '2013-01-01' |
| `pode_aprazo` | 11349 (100%) | 'S' |
| `pode_cartacobranca` | 11349 (100%) | 'S' |
| `tabela_preco` | 11349 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 11349 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 11349 (100%) | '(  )    -    ' |
| `avalista_cpf` | 11349 (100%) | '   .   .   -  ' |
| `avalista_fone` | 11349 (100%) | '(  )    -    ' |
| `obs` | 11347 (100%) | 'FONE: 9604-1050\nCELULAR: 9604-0105\nFAX: \nCONTATO: \nOBS: · 'FONE: (61) 3642-1243\nCELULAR: \nFAX: 9813-8418\nCONTATO: S · 'FONE: 9804-5426\nCELULAR: \nFAX: \nCONTATO: \nOBS: \r\n\nMI |
| `limite_credito` | 11339 (100%) | 2000.000 · 3000.000 · 10000.000 |
| `numero` | 11324 (100%) | 'S N' · 'SN' · '04' |
| `ativo` | 11281 (99%) | '1' |
| `endereco` | 10591 (93%) | 'RUA 17 A QD 82 LT 04' · 'RUA 17' · 'RUA CALIFORNIA QD 38 LT 17' |
| `bairro` | 9725 (86%) | 'PQ VILA VERDE' · 'FORMOSINHA' · 'JD CALIFORNIA' |
| `referencia` | 4448 (39%) | 'CARLINHOS BIKES' · 'AO LADO LT 15' · '.' |
| `cep` | 3792 (33%) | '73800000' · '73807675' · '38660000' |
| `cpf_cnpj` | 1707 (15%) | '00000000000' · '60658606115' · '65518195400' |
| `razao_social` | 312 (3%) | 'LAR SAO VICENTE DE PAULO-LSVP' · 'ANDERSON C. N. CARVALHO' · 'CONGREGACAO CRISTA NO BRASIL' |
| `ie` | 134 (1%) | '0749740800164' · '104960590' · '105394947' |
| `rg` | 54 (0%) | '364660691 8' · '0033676540085' · '0014307160002' |
| `nascimento_adi` | 49 (0%) | '1981-08-18' · '1964-12-25' · '1963-10-08' |
| `email_adi` | 27 (0%) | 'fmlconstrutora@gmail.com' · 'agripeca@gmail.com' · 'zuleide.phconstrutora@gmail.com' |
| `mae_adi` | 12 (0%) | 'FILHO DE SEBASTANA' · 'NENZAO' · 'MAÃ¢â¢ÂSA' |
| `pai_adi` | 3 (0%) | 'CECILIO JOSE DA COSTA' · 'JOSE SANDRO ARAUJO DOS SANTOS' · 'VILMAR CANDIDO DA SILVA' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `datahora_alteracao` | 2 (0%) | '2022-04-20 10:31:31' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `ncm` — 10.396 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10396 (100%) | 1 · 2 · 3 |
| `codigo` | 10396 (100%) | '00000000' · '11944011' · '25051000' |
| `ativo` | 10396 (100%) | '1' |
| `vigenciainicio` | 10337 (99%) | '2022-02-20' |
| `vigenciafim` | 10337 (99%) | '2022-03-31' |
| `chave` | 10337 (99%) | '2C01C1' |
| `versao` | 10337 (99%) | '22.1.C' |
| `aliquota_nacional` | 10336 (99%) | 7.850 · 13.450 · 16.550 |
| `aliquota_internacional` | 10336 (99%) | 9.850 · 10.720 · 15.450 |
| `aliquota_estadual` | 10336 (99%) | 17.000 · 3.000 · 7.000 |
| `descricao` | 9938 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '02' · '01' · '11' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 3.944 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3944 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3944 (100%) | '01000004' · '01000005' · '01000006' |
| `nome` | 3944 (100%) | 'FIO FLEX 6.0MM PRETO COR/NAMB' · 'CAIXA LUZ FERRO 4X2' · 'CAIXA LUZ FERRO F.M.S. SEXTAV RED' |
| `id_grupotributacao` | 3944 (100%) | 2 · 6 · 3 |
| `id_categoria` | 3944 (100%) | 2 · 6 · 3 |
| `id_cfop` | 3944 (100%) | 289 · 355 |
| `id_cst` | 3944 (100%) | 14 · 21 |
| `id_ncm` | 3944 (100%) | 412 · 234 · 361 |
| `id_cest` | 3944 (100%) | 1 · 5 · 11 |
| `id_fabricante` | 3944 (100%) | 58 · 1 · 163 |
| `id_fornecedor` | 3944 (100%) | 16 · 196 · 1 |
| `id_unidade` | 3944 (100%) | 39 · 1 · 16 |
| `id_subcategoria` | 3944 (100%) | 1 |
| `id_empresa` | 3944 (100%) | 1 |
| `pode_desconto` | 3944 (100%) | 'S' |
| `pode_fracionado` | 3944 (100%) | 'N' · 'S' |
| `pode_balanca` | 3944 (100%) | 'N' |
| `pode_lote` | 3944 (100%) | 'N' |
| `pode_comissao` | 3944 (100%) | 'N' |
| `pode_lerpeso` | 3944 (100%) | 'N' |
| `pode_atualizarncm` | 3944 (100%) | 'N' |
| `datahora_cadastro` | 3944 (100%) | '2020-07-31 17:40:26' · '2020-08-20 17:40:26' · '2020-08-03 17:40:26' |
| `datahora_alteracao` | 3944 (100%) | '2022-11-11 09:13:18' · '2022-11-11 09:26:46' · '2022-11-11 09:25:41' |
| `qtd_embalagem` | 3944 (100%) | 0.666 · 1.000 · 25.000 |
| `tipo_produto` | 3944 (100%) | 'PRODUTO' |
| `ativo` | 3944 (100%) | '1' |
| `observacoes` | 3944 (100%) | '\nPRODUTO DE MIGRACAO: 2022-11-11 09:13:35' |
| `rms_med` | 3944 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 3944 (100%) | 'S' |
| `trib_icmsaliqsaida` | 3944 (100%) | 17.000 |
| `trib_pissaida` | 3944 (100%) | '07' · '99' |
| `trib_cofinssaida` | 3944 (100%) | '07' · '99' |
| `trib_genero` | 3944 (100%) | '85' · '73' · '84' |
| `preco_venda` | 3937 (100%) | 7.670 · 2.200 · 5.500 |
| `preco_compra` | 3936 (100%) | 4.540 · 1.360 · 3.290 |
| `valor_compra` | 3936 (100%) | 4.540 · 1.360 · 3.290 |
| `preco_custo` | 3936 (100%) | 4.540 · 1.360 · 3.290 |
| `margem_lucro` | 3925 (100%) | 68.940 · 61.770 · 67.170 |
| `custo_medio` | 3780 (96%) | 9.880 · 1.100 · 3.280 |
| `estoque_minimo` | 3584 (91%) | 200.000 · 90.000 · 50.000 |
| `estoque` | 3389 (86%) | 415.000 · 101.000 · 56.000 |
| `trib_ipisaida` | 3274 (83%) | '99' · '  ' |
| `trib_pisaliqsaida` | 3273 (83%) | 0.650 |
| `trib_cofinsaliqsaida` | 3273 (83%) | 3.000 |
| `codigo_barras` | 594 (15%) | '7898911729997' · '7894826016405' · '7899482600388' |
| `referencia` | 275 (7%) | '1210402' · '1210302' · '1130502' |
| `preco_venda2` | 260 (7%) | 79.900 · 24.000 · 128.000 |
| `margem_lucro2` | 248 (6%) | 39.300 · 77.780 · 7.720 |
| `preco_venda3` | 74 (2%) | 5.500 · 53.900 · 87.000 |
| `origem_produto` | 71 (2%) | '2' · '5' |
| `margem_lucro3` | 66 (2%) | 175.000 · 111.950 · 53.260 |
| `desconto_max` | 24 (1%) | 25.000 · 10.000 · 30.000 |
| `tipo_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `estoque_max` | 2 (0%) | 2.000 · 3.000 |
| `preco_venda4` | 1 (0%) | 63.000 |
| `margem_lucro4` | 1 (0%) | 79.130 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tabela_med`, `ref_anvisa_med`
 _(+12)_

### `ajusteestoque` — 3.389 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3389 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3389 (100%) | 1 |
| `id_localestoque` | 3389 (100%) | 1 |
| `id_produto` | 3389 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 3389 (100%) | 1 |
| `estoque_desejado` | 3389 (100%) | 415.000 · 101.000 · 56.000 |
| `diferenca` | 3389 (100%) | 415.000 · 101.000 · 56.000 |
| `data_hora` | 3389 (100%) | '2022-11-11 09:15:07' |
| `obs` | 3389 (100%) | 'MIGRACAO' |
| `status` | 3389 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 3.389 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3389 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3389 (100%) | 1 |
| `id_localestoque` | 3389 (100%) | 1 |
| `id_controle` | 3389 (100%) | 1 · 2 · 3 |
| `id_produto` | 3389 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 3389 (100%) | 415.000 · 101.000 · 56.000 |
| `data_hora` | 3389 (100%) | '2022-11-11 09:15:07' |
| `operacao` | 3389 (100%) | 'E' |
| `tipo` | 3389 (100%) | 'AE' |
| `descricao_tipo` | 3389 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3389 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.389 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3389 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3389 (100%) | 1 |
| `id_produto` | 3389 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 3389 (100%) | 1 |
| `quantidade` | 3389 (100%) | 415.000 · 101.000 · 56.000 |
| `datahora_alteracao` | 3389 (100%) | '2022-11-11 09:15:07' |

### `receber` — 1.316 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1316 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1316 (100%) | 1 |
| `id_cliente` | 1316 (100%) | 7216 · 3372 · 5099 |
| `id_usuario` | 1316 (100%) | 1 |
| `id_cobrador` | 1316 (100%) | 1 |
| `id_vendedor` | 1316 (100%) | 1 |
| `id_operador` | 1316 (100%) | 1 |
| `id_pagamento` | 1316 (100%) | 6 |
| `id_planocontas` | 1316 (100%) | 29 |
| `id_contamovimento` | 1316 (100%) | 1 |
| `id_convenio` | 1316 (100%) | 1 |
| `tipo` | 1316 (100%) | 'FD' |
| `status` | 1316 (100%) | 'CA' |
| `documento` | 1316 (100%) | '00' |
| `n_documento` | 1316 (100%) | '0101000000444' · '0101000000449' · '0101000000467' |
| `lancamento` | 1316 (100%) | '2019-10-09' · '2018-07-06' · '2020-12-03' |
| `emissao` | 1316 (100%) | '2019-10-09 08:37:18' · '2018-07-06 08:37:18' · '2020-12-03 08:37:18' |
| `vencimento` | 1316 (100%) | '2019-11-09' · '2018-08-06' · '2021-01-03' |
| `parcela` | 1316 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 1316 (100%) | 54.360 · 107.900 · 150.500 |
| `historico` | 1316 (100%) | 'MIGRACAO CYPHER: 2022-11-11 08:37:18' |
| `obs` | 1316 (100%) | 'CONTA: 0101000000444\nNF: 1' · 'CONTA: 0101000000449\nNF: 1' · 'CONTA: 0101000000467\nNF: 4' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.252 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1252 (100%) | 1 · 2 · 3 |
| `cest` | 1252 (100%) | '0000000' · '0100200' · '0108700' |
| `ncm` | 1252 (100%) | '00000000' · '3917' · '4009' |
| `descricao` | 1249 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Tubos de borracha vulcanizada nao endurecida, mesmo provido |

### `fornecedor` — 254 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 254 (100%) | 1 · 2 · 3 |
| `id_empresa` | 254 (100%) | 1 |
| `id_estado` | 254 (100%) | 14 · 7 · 11 |
| `id_cidade` | 254 (100%) | 184 · 5564 · 2440 |
| `tipo` | 254 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 254 (100%) | 'SEL' · 'Outros' |
| `nome` | 254 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NOVA CASA DIST.MAT.P/CONSTRUCAO LTDA' |
| `fone` | 254 (100%) | '(  )    -    ' |
| `fax` | 254 (100%) | '(  )    -    ' |
| `ativo` | 254 (100%) | '1' |
| `obs` | 252 (99%) | 'FANTASIA: 9-9961-3977 ARTHUR\nFONE-1: 61 3355-5100\nFONE-2: · 'FANTASIA: HUGO\nFONE-1: (61)9333-0750\nFONE-2: \nFAX: (61)2 · 'FANTASIA: LAIANE\nFONE-1: (34)3218-1122\nFONE-2: \nFAX: (34 |
| `numero` | 241 (95%) | 'S N' · '5600' · '3656' |
| `cnpj_cpf` | 212 (83%) | '00.000.000/0000-00' · '74.200.403/0002-00' · '03.261.204/0003-36' |
| `endereco` | 211 (83%) | 'TR 05 CJ-03 LTS-1 A 6,15 E 16 POLO JK' · 'SIA TRECHO 02 LOTE 1650/1700' · 'AV JOSE ANDRAUS GASSANI 5400' |
| `razao_social` | 209 (82%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NOVA CASA DIST.MAT.P/CONSTRUCAO LTDA' |
| `bairro` | 191 (75%) | 'SEM BAIRRO' · 'SANTA MARIA' · 'SIA' |
| `cep` | 188 (74%) | '72549515' · '71200020' · '38402324' |
| `ie` | 154 (61%) | '0743134400206' · '074050600208' · '10.255781.0' |
| `email_site` | 18 (7%) | 'novacasadf@novacasadistribuidora.com.br' · 'condor@condorbrasil.com.br' · 'sac@martins.com.br' |

_Sempre vazias:_ `id_planocontas`

### `fabricante` — 245 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 245 (100%) | 1 · 2 · 3 |
| `nome` | 245 (100%) | 'PADRAO' · '3M' · 'ABRACADEIRAS' |
| `datahora_alteracao` | 245 (100%) | '2022-04-20 10:31:31' · '2022-11-10 17:27:03' |
| `ativo` | 245 (100%) | '1' |

### `pagar` — 201 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 201 (100%) | 1 · 2 · 3 |
| `id_usuario` | 201 (100%) | 1 |
| `id_empresa` | 201 (100%) | 1 |
| `id_pagamento` | 201 (100%) | 46 |
| `id_planocontas` | 201 (100%) | 108 |
| `id_fornecedor` | 201 (100%) | 216 · 217 · 1 |
| `id_contamovimento` | 201 (100%) | 1 |
| `tipo` | 201 (100%) | 'FP' |
| `status` | 201 (100%) | 'CA' |
| `documento` | 201 (100%) | '00' |
| `lancamento` | 201 (100%) | '2020-12-29' · '2021-02-27' · '2022-05-31' |
| `emissao` | 201 (100%) | '2020-12-29 09:06:40' · '2021-02-27 09:06:40' · '2022-05-31 09:06:40' |
| `vencimento` | 201 (100%) | '2022-11-10' · '2022-12-10' · '2023-01-10' |
| `parcela` | 201 (100%) | '20/20' · '21/21' · '22/22' |
| `valor_original` | 201 (100%) | 2142.860 · 1333.330 · 479.880 |
| `valor` | 201 (100%) | 2142.860 · 1333.330 · 479.880 |
| `historico` | 201 (100%) | 'CONTA: 0101000000353\nENTRADA: ' · 'CONTA: 0101000000354\nENTRADA: ' · 'CONTA: 0101000000355\nENTRADA: ' |
| `obs` | 201 (100%) | 'MIGRACAO CYPHER: 2022-11-11 09:06:40' |
| `numero_nf` | 200 (100%) | '045214140' · '1668687369' · '0000701430' |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `unidade` — 41 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 41 (100%) | 1 · 2 · 3 |
| `descricao` | 41 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 41 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 41 (100%) | '2022-04-20 10:31:31' · '2022-11-10 17:06:10' |
| `ativo` | 41 (100%) | '1' |
| `nome` | 21 (51%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 13 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13 (100%) | 1 · 2 · 3 |
| `nome` | 13 (100%) | 'PADRAO' · 'ELETRICO' · 'HIDRAULICO' |
| `datahora_alteracao` | 13 (100%) | '2022-04-20 10:31:31' · '2022-11-10 16:53:26' |
| `ativo` | 13 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 8 (100%) | 'PA' · 'GO' |
| `id_estado` | 8 (100%) | 14 · 9 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 · 21 |
| `id_cfop` | 8 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `pis_saida` | 8 (100%) | '07' · '99' |
| `cofins_saida` | 8 (100%) | '07' · '99' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 7 (88%) | '85' · '94' · '32' |
| `icms_saida_aliquota` | 7 (88%) | 17.000 |
| `icms_observacao_fiscal` | 7 (88%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 3 (38%) | '2' · '5' |
| `pis_saida_aliquota` | 2 (25%) | 0.650 |
| `cofins_saida_aliquota` | 2 (25%) | 3.000 |

_Sempre vazias:_ `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `preco_cmv`

