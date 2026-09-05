# Gabarito — Composoft Company

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `composoftcompany` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\COMPOSOFT COMPANY` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 23.949 |
| `ajusteestoque` | 22.751 |
| `estoque` | 22.751 |
| `estoquesaldo` | 22.751 |
| `ncm` | 10.511 |
| `receber` | 5.307 |
| `cest` | 1.132 |
| `fornecedor` | 430 |
| `pagar` | 304 |
| `cliente` | 170 |
| `unidade` | 38 |
| `categoria` | 7 |
| `grupotributacao` | 4 |
| **TOTAL** | **110.105** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 23.949 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23949 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 23949 (100%) | '1' · '2' · '3' |
| `nome` | 23949 (100%) | 'ESTOQUE' · 'ACHOCOLATADO CHOCOBOM' · 'ACHOCOLATADO MARATINHO' |
| `id_grupotributacao` | 23949 (100%) | 4 · 2 · 3 |
| `id_categoria` | 23949 (100%) | 5 · 2 · 6 |
| `id_cfop` | 23949 (100%) | 355 · 289 |
| `id_cst` | 23949 (100%) | 21 · 14 · 19 |
| `id_ncm` | 23949 (100%) | 334 · 340 · 357 |
| `id_cest` | 23949 (100%) | 1 · 208 · 15 |
| `id_fabricante` | 23949 (100%) | 1 |
| `id_fornecedor` | 23949 (100%) | 206 · 1 · 134 |
| `id_unidade` | 23949 (100%) | 38 · 9 · 4 |
| `id_unidadeatacado2` | 23949 (100%) | 38 · 9 · 4 |
| `id_subcategoria` | 23949 (100%) | 1 |
| `id_empresa` | 23949 (100%) | 1 |
| `pode_desconto` | 23949 (100%) | 'S' |
| `pode_fracionado` | 23949 (100%) | 'N' · 'S' |
| `pode_balanca` | 23949 (100%) | 'N' |
| `pode_lote` | 23949 (100%) | 'N' |
| `pode_comissao` | 23949 (100%) | 'S' |
| `pode_lerpeso` | 23949 (100%) | 'N' |
| `pode_atualizarncm` | 23949 (100%) | 'S' |
| `datahora_cadastro` | 23949 (100%) | '2014-11-22 15:20:05' · '2020-02-05 15:20:05' · '2017-12-22 15:20:05' |
| `datahora_alteracao` | 23949 (100%) | '2023-05-15 15:55:25' · '2023-05-15 16:11:06' · '2023-05-15 16:11:09' |
| `qtd_embalagem` | 23949 (100%) | 1.000 |
| `tipo_produto` | 23949 (100%) | 'PRODUTO' |
| `ativo` | 23949 (100%) | '1' |
| `observacoes` | 23949 (100%) | '\nPRODUTO DE MIGRACAO: 2023-05-15 15:57:03' |
| `rms_med` | 23949 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 23949 (100%) | 'S' |
| `trib_pissaida` | 23949 (100%) | '99' |
| `trib_cofinssaida` | 23949 (100%) | '99' |
| `trib_genero` | 23949 (100%) | '22' · '10' · '09' |
| `preco_compra` | 23888 (100%) | 1.000 · 0.620 · 0.850 |
| `valor_compra` | 23888 (100%) | 1.000 · 0.620 · 0.850 |
| `preco_custo` | 23888 (100%) | 1.000 · 0.620 · 0.850 |
| `preco_venda` | 23853 (100%) | 3.990 · 1.000 · 1.190 |
| `codigo_barras` | 22794 (95%) | '7896242600725' · '7898378180331' · '7894321722016' |
| `estoque` | 22751 (95%) | 46.000 · 459.000 · 51001.060 |
| `margem_lucro` | 22441 (94%) | 299.000 · 61.290 · 40.000 |
| `trib_icmsaliqsaida` | 19931 (83%) | 17.000 · 12.000 |
| `referencia` | 9168 (38%) | '789' · '75371' · '31579' |
| `trib_ipialiqsaida` | 207 (1%) | 2.060 · 0.310 · 1.560 |
| `preco_venda3` | 76 (0%) | 4.090 · 3.510 · 4.000 |
| `preco_promocao` | 71 (0%) | 4.090 · 2.040 · 3.510 |
| `margem_lucro3` | 38 (0%) | 40800.000 · 7.920 · 32.350 |
| `comissao` | 35 (0%) | 4.090 · 2.040 · 3.510 |
| `preco_venda2` | 6 (0%) | 15.000 · 4.490 · 30.000 |
| `estoque_minimo` | 5 (0%) | 84.000 · 2000.000 · 150.000 |
| `margem_lucro2` | 3 (0%) | 555.020 · 0.900 · 5072.410 |
| `qtd_minimapv2` | 2 (0%) | 3.990 · 50.000 |
| `tipo_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`
 _(+15)_

### `ajusteestoque` — 22.751 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22751 (100%) | 1 · 2 · 3 |
| `id_empresa` | 22751 (100%) | 1 |
| `id_localestoque` | 22751 (100%) | 1 |
| `id_produto` | 22751 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 22751 (100%) | 1 |
| `estoque_desejado` | 22751 (100%) | 46.000 · 459.000 · 51001.060 |
| `diferenca` | 22751 (100%) | 46.000 · 459.000 · 51001.060 |
| `data_hora` | 22751 (100%) | '2023-05-15 16:00:00' |
| `obs` | 22751 (100%) | 'MIGRACAO' |
| `status` | 22751 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 22.751 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22751 (100%) | 1 · 2 · 3 |
| `id_empresa` | 22751 (100%) | 1 |
| `id_localestoque` | 22751 (100%) | 1 |
| `id_controle` | 22751 (100%) | 1 · 2 · 3 |
| `id_produto` | 22751 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 22751 (100%) | 46.000 · 459.000 · 51001.060 |
| `data_hora` | 22751 (100%) | '2023-05-15 16:00:00' |
| `operacao` | 22751 (100%) | 'E' |
| `tipo` | 22751 (100%) | 'AE' |
| `descricao_tipo` | 22751 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 22751 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 22.751 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22751 (100%) | 1 · 2 · 3 |
| `id_empresa` | 22751 (100%) | 1 |
| `id_produto` | 22751 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 22751 (100%) | 1 |
| `quantidade` | 22751 (100%) | 46.000 · 459.000 · 51001.060 |
| `datahora_alteracao` | 22751 (100%) | '2023-05-15 16:00:01' |

### `ncm` — 10.511 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10511 (100%) | 1 · 2 · 3 |
| `codigo` | 10511 (100%) | '00000000' · '00002815' · '00014468' |
| `ativo` | 10511 (100%) | '1' |
| `vigenciainicio` | 10443 (99%) | '2022-11-20' |
| `vigenciafim` | 10443 (99%) | '2023-01-31' |
| `chave` | 10443 (99%) | 'BEA5CD' |
| `versao` | 10443 (99%) | '22.2.G' |
| `aliquota_estadual` | 10442 (99%) | 17.000 · 7.000 · 21.000 |
| `aliquota_nacional` | 10439 (99%) | 4.200 · 13.450 · 14.830 |
| `aliquota_internacional` | 10439 (99%) | 6.200 · 18.700 · 19.290 |
| `descricao` | 9617 (91%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `receber` — 5.307 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5307 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5307 (100%) | 1 |
| `id_cliente` | 5307 (100%) | 606 · 950 · 968 |
| `id_usuario` | 5307 (100%) | 1 |
| `id_cobrador` | 5307 (100%) | 1 |
| `id_vendedor` | 5307 (100%) | 1 |
| `id_operador` | 5307 (100%) | 1 |
| `id_pagamento` | 5307 (100%) | 6 |
| `id_planocontas` | 5307 (100%) | 28 |
| `id_contamovimento` | 5307 (100%) | 1 |
| `tipo` | 5307 (100%) | 'FD' |
| `status` | 5307 (100%) | 'CA' |
| `documento` | 5307 (100%) | '00' |
| `n_documento` | 5307 (100%) | 'CF481148' · 'CF642794' · 'CF644736' |
| `lancamento` | 5307 (100%) | '2016-07-07' · '2017-01-13' · '2017-01-15' |
| `emissao` | 5307 (100%) | '2016-07-07 15:53:24' · '2017-01-13 15:53:24' · '2017-01-15 15:53:24' |
| `vencimento` | 5307 (100%) | '2016-08-06' · '2017-01-13' · '2017-01-15' |
| `parcela` | 5307 (100%) | '1/1' · '1/2' · '2/2' |
| `historico` | 5307 (100%) | 'MIGRACAO COMPANY: 2023-05-15 15:53:24' |
| `obs` | 5307 (100%) | 'COD: 228315\nEMPRESA: 1\nDOC: CF481148\nOBS: _O MESMO Cupom · 'COD: 381387\nEMPRESA: 1\nDOC: CF642794\nOBS: _O MESMO Cupom · 'COD: 383305\nEMPRESA: 1\nDOC: CF644736\nOBS: _O MESMO Cupom |
| `valor_original` | 5305 (100%) | 76.100 · 55.700 · 32.420 |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.132 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1132 (100%) | 1 · 2 · 3 |
| `cest` | 1132 (100%) | '0000000' · '0100400' · '0100700' |
| `ncm` | 1132 (100%) | '00000000' · '39233000' · '40169300' |
| `descricao` | 1120 (99%) | 'PADRAO' · 'Reservatarios de aleo' · 'Juntas, gaxetas e outros elementos com funaao semelhante de |

### `fornecedor` — 430 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 430 (100%) | 1 · 2 · 3 |
| `id_empresa` | 430 (100%) | 1 |
| `id_estado` | 430 (100%) | 14 · 4 · 11 |
| `id_cidade` | 430 (100%) | 184 · 280 · 1723 |
| `tipo` | 430 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 430 (100%) | 'SEL' · 'Outros' |
| `nome` | 430 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'TMZ COMERCIO E REPRESENTACAO LTDA' |
| `fone` | 430 (100%) | '(  )    -    ' · '(94)3324-1178' · '(94)3322-4493' |
| `fax` | 430 (100%) | '(  )    -    ' |
| `ativo` | 430 (100%) | '1' |
| `endereco` | 428 (100%) | 'RUADASMANGUEIRAS' · 'AV.TRANSAMAZONICA,KM 02,GALPAO 02 SN' · 'RODOVIA PA-150,KM.3,5 GALPAO 1 0' |
| `obs` | 428 (100%) | 'FONE: 9433241178\nCONTATO: \nFONE-2: \nFONE-3: \nMIGRACAO C · 'FONE: 9433224493\nCONTATO: \nFONE-2: 9433224493\nFONE-3: \n · 'FONE: 9421012002\nCONTATO: \nFONE-2: \nFONE-3: \nMIGRACAO C |
| `bairro` | 391 (91%) | 'SEM BAIRRO' · 'NOVO HORIZONTE' · 'CIDADE NOVA' |
| `cnpj_cpf` | 296 (69%) | '00.000.000/0000-00' · '14.921.507/0001-92' · '0704146200010' |
| `razao_social` | 274 (64%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'TMZ COMERCIO E REPRESENTACAO LTDA' |
| `ie` | 184 (43%) | '153599600' · '152416415' · '152232540' |
| `cep` | 160 (37%) | '68503590' · '68501660' · '68513490' |
| `numero` | 144 (33%) | '81' · '3161' · '242' |
| `email_site` | 9 (2%) | '9932218000' · 'FATURAMENTO@FRUTAPOLPA.COM.BR' · 'COMPRASMBA@CASADOSORVETEIROCOM.BR' |

_Sempre vazias:_ `id_planocontas`

### `pagar` — 304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 304 (100%) | 1 · 2 · 3 |
| `id_usuario` | 304 (100%) | 1 |
| `id_empresa` | 304 (100%) | 1 |
| `id_pagamento` | 304 (100%) | 46 |
| `id_planocontas` | 304 (100%) | 108 |
| `id_fornecedor` | 304 (100%) | 54 · 11 · 58 |
| `id_contamovimento` | 304 (100%) | 1 |
| `tipo` | 304 (100%) | 'FP' |
| `status` | 304 (100%) | 'CA' |
| `documento` | 304 (100%) | '00' |
| `numero_nf` | 304 (100%) | 'NFC-73117' · 'NFC-1' · 'NFC-9468' |
| `lancamento` | 304 (100%) | '2017-11-30' · '2019-03-19' · '2019-05-24' |
| `emissao` | 304 (100%) | '2017-11-30 15:54:28' · '2019-03-19 15:54:28' · '2019-05-24 15:54:28' |
| `vencimento` | 304 (100%) | '2201-12-28' · '2120-03-19' · '5019-07-08' |
| `parcela` | 304 (100%) | '2/2' · '1/3' · '1/1' |
| `valor_original` | 304 (100%) | 924.350 · 692.000 · 498.000 |
| `valor` | 304 (100%) | 924.350 · 692.000 · 498.000 |
| `historico` | 304 (100%) | 'MIGRACAO COMPANY: 2023-05-15 15:54:28' |
| `valor_arec` | 304 (100%) | 924.350 · 692.000 · 498.000 |
| `obs` | 304 (100%) | 'COD: 8885\nFORNECEDOR: DESTAQUE DO NORTE LOGISTICA E DIST L · 'COD: 8888\nFORNECEDOR: DESTAQUE DO NORTE LOGISTICA E DIST L · 'COD: 13781\nFORNECEDOR: MATEUS SUPERMECARDO S.A\nDOC: NFC-1 |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 170 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 170 (100%) | 1 · 2 · 15 |
| `ie_indicador` | 170 (100%) | '9' |
| `nome` | 170 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'PADARIA' |
| `ativo` | 170 (100%) | '1' |
| `tipo` | 170 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 170 (100%) | 34 |
| `id_estado` | 170 (100%) | 22 · 14 · 9 |
| `id_cidade` | 170 (100%) | 51 · 280 · 5433 |
| `id_estado2` | 170 (100%) | 22 · 14 · 9 |
| `id_cidade2` | 170 (100%) | 51 · 280 · 5433 |
| `id_empresa` | 170 (100%) | 1 |
| `data_cadastro` | 170 (100%) | '2019-09-25' · '2014-11-29' · '2014-12-03' |
| `pode_aprazo` | 170 (100%) | 'S' |
| `pode_cartacobranca` | 170 (100%) | 'S' |
| `tabela_preco` | 170 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 170 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 170 (100%) | '(  )    -    ' |
| `numero` | 168 (99%) | '188' · 'SN' · '2084' |
| `obs` | 168 (99%) | 'TEL: (94)91767-6500\nCONTATO: \nTEL-2: \nMIGRACAO COMPANY:  · 'TEL: (94)99107-0000\nCONTATO: \nTEL-2: \nMIGRACAO COMPANY:  · 'TEL: 9292071956\nCONTATO: DALVAN\nTEL-2: \nMIGRACAO COMPANY |
| `avalista_cpf` | 162 (95%) | '   .   .   -  ' |
| `avalista_fone` | 162 (95%) | '(  )    -    ' |
| `cpf_cnpj` | 156 (92%) | '00000000000' · '39926621104' · '36548474741' |
| `endereco` | 135 (79%) | 'AV MANAUS' · 'RUA CEARA' · 'RUA CEARA N:188' |
| `bairro` | 135 (79%) | 'NOVO HORIZONTE' · 'B.HORIZONTE' · 'QD 58 LT 23' |
| `cep` | 111 (65%) | '68503460' · '68500000' · '685037000' |
| `ie` | 74 (44%) | 'ISENTO' · 'FINAL' · '155191950' |
| `razao_social` | 73 (43%) | 'CAIXA ECONOMICA' · 'ADD COMERCIO VAREJISTA DE BEBIDAS E GAS LTDA-ME' · 'CONS. ESC. E.M.E.F DR. FRANCISCO DE SOUZA RAMOS' |
| `nascimento_adi` | 71 (42%) | '2023-03-29' · '2023-03-28' · '1982-05-01' |
| `limite_credito` | 68 (40%) | 700.000 · 600.000 · 1000.000 |
| `telefone` | 64 (38%) | '(94)91767-6500' · '(94)99107-0000' · '(94)99172-5162' |
| `rg` | 53 (31%) | '60570' · '123456' · '1681207' |
| `referencia` | 34 (20%) | 'TECNICO DAS CENTRAL DE AR' · 'MARQUEL - DEPOSITO DE GAS E AGUA' · 'SITUACAO:ATIVA-DATADEABERTURA:25/04/2000' |
| `email_adi` | 22 (13%) | 'ag4398@caixa.gov.br' · 'superestrelamaraba@gmail.com' · 'daniella@invictusseguranca.com' |
| `sexo_adi` | 11 (6%) | ' ' |
| `estcivil_adi` | 11 (6%) | ' ' |
| `datahora_alteracao` | 11 (6%) | '2022-04-20 10:31:31' · '2023-05-15 16:09:48' · '2023-05-15 16:09:14' |
| `im` | 9 (5%) | '3010940' · '4332674990094' · '15201576042' |

_Sempre vazias:_ `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2022-04-20 10:31:31' · '2023-05-15 13:13:35' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 23 (61%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'PADRAO' · 'ACOUGE' · 'AGUA' |
| `datahora_alteracao` | 7 (100%) | '2022-04-20 10:31:31' · '2023-05-15 13:03:04' |
| `ativo` | 7 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 300  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' |
| `id_estado` | 4 (100%) | 14 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 19 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '22' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 1 (25%) | 17.000 |

_Sempre vazias:_ `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

