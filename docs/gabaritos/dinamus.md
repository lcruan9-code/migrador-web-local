# Gabarito — Dinamus

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `dinamus` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DINAMUS` |
| Script de mapeamento | `1 - OBS BANCO.txt` |
| Script de mapeamento | `2 - SCRIPT SqlServer.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 16.339 |
| `ajusteestoque` | 11.963 |
| `estoquesaldo` | 11.963 |
| `estoque` | 11.963 |
| `ncm` | 10.578 |
| `cest` | 1.264 |
| `receber` | 1.147 |
| `fornecedor` | 497 |
| `cliente` | 477 |
| `pagar` | 461 |
| `unidade` | 60 |
| `grupotributacao` | 23 |
| `categoria` | 2 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **66.739** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 16.339 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16339 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 16339 (100%) | '49' · '50' · '55' |
| `nome` | 16339 (100%) | 'TE SOLDAVEL PLASTILIT RED. 25X20' · 'REJUNTE QUARTZOLIT EPOXI PRETO GRAFITE 1KG' · 'PORCA ZINCADA 3/8' |
| `id_grupotributacao` | 16339 (100%) | 5 · 18 · 9 |
| `id_categoria` | 16339 (100%) | 1 · 2 |
| `id_cfop` | 16339 (100%) | 289 · 355 |
| `id_cst` | 16339 (100%) | 1 · 10 · 5 |
| `id_ncm` | 16339 (100%) | 201 · 112 · 473 |
| `id_cest` | 16339 (100%) | 1 · 2 · 3 |
| `id_fabricante` | 16339 (100%) | 1 |
| `id_fornecedor` | 16339 (100%) | 1 |
| `id_unidade` | 16339 (100%) | 1 · 48 · 47 |
| `id_subcategoria` | 16339 (100%) | 1 |
| `id_empresa` | 16339 (100%) | 1 |
| `pode_desconto` | 16339 (100%) | 'S' |
| `pode_fracionado` | 16339 (100%) | 'N' · 'S' |
| `pode_balanca` | 16339 (100%) | 'N' · 'S' |
| `pode_lote` | 16339 (100%) | 'N' |
| `pode_comissao` | 16339 (100%) | 'S' |
| `pode_lerpeso` | 16339 (100%) | 'N' |
| `pode_atualizarncm` | 16339 (100%) | 'S' |
| `datahora_cadastro` | 16339 (100%) | '2023-04-01 16:55:35' · '2022-07-07 16:55:35' · '2023-11-28 16:55:35' |
| `datahora_alteracao` | 16339 (100%) | '2023-12-26 17:16:48' · '2023-12-26 17:30:09' |
| `qtd_embalagem` | 16339 (100%) | 1.000 |
| `tipo_produto` | 16339 (100%) | 'PRODUTO' |
| `observacoes` | 16339 (100%) | '\nPRODUTO DE MIGRACAO: 2023-12-26 17:18:39' |
| `rms_med` | 16339 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 16339 (100%) | 'S' |
| `trib_pissaida` | 16339 (100%) | '01' · '06' · '07' |
| `trib_cofinssaida` | 16339 (100%) | '01' · '06' · '07' |
| `trib_genero` | 16339 (100%) | '39' · '32' · '73' |
| `codigo_barras` | 16331 (100%) | '7890000000499' · '7890000000505' · '7890000000550' |
| `ativo` | 16328 (100%) | '1' |
| `preco_venda` | 16300 (100%) | 3.400 · 150.000 · 0.350 |
| `preco_compra` | 16227 (99%) | 1.780 · 77.850 · 0.280 |
| `valor_compra` | 16227 (99%) | 1.780 · 77.850 · 0.280 |
| `preco_custo` | 16227 (99%) | 2.230 · 115.000 · 0.220 |
| `margem_lucro` | 15830 (97%) | 52.470 · 30.440 · 59.090 |
| `trib_icmsaliqsaida` | 15289 (94%) | 19.000 · 12.000 · 4.000 |
| `estoque` | 11963 (73%) | 157.000 · 23.000 · 690.000 |
| `referencia` | 9969 (61%) | '7894174242280' · '7897186036229' · '7899009020514' |
| `estoque_minimo` | 1148 (7%) | 100.000 · 30.000 · 50.000 |
| `trib_ipialiqsaida` | 92 (1%) | 6.500 · 7.000 · 15.000 |
| `comissao` | 66 (0%) | 18.000 · 1.000 · 30.000 |
| `origem_produto` | 5 (0%) | '1' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |
| `estoque_max` | 1 (0%) | 50.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+26)_

### `ajusteestoque` — 11.963 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11963 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11963 (100%) | 1 |
| `id_localestoque` | 11963 (100%) | 1 |
| `id_produto` | 11963 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 11963 (100%) | 1 |
| `estoque_desejado` | 11963 (100%) | 157.000 · 23.000 · 690.000 |
| `diferenca` | 11963 (100%) | 157.000 · 23.000 · 690.000 |
| `data_hora` | 11963 (100%) | '2023-12-26 17:23:42' |
| `obs` | 11963 (100%) | 'MIGRACAO' |
| `status` | 11963 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 11.963 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11963 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11963 (100%) | 1 |
| `id_produto` | 11963 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 11963 (100%) | 1 |
| `quantidade` | 11963 (100%) | 157.000 · 23.000 · 690.000 |
| `datahora_alteracao` | 11963 (100%) | '2023-12-26 17:23:42' |

### `estoque` — 11.963 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11963 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11963 (100%) | 1 |
| `id_localestoque` | 11963 (100%) | 1 |
| `id_controle` | 11963 (100%) | 1 · 2 · 3 |
| `id_produto` | 11963 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 11963 (100%) | 157.000 · 23.000 · 690.000 |
| `data_hora` | 11963 (100%) | '2023-12-26 17:23:42' |
| `operacao` | 11963 (100%) | 'E' |
| `tipo` | 11963 (100%) | 'AE' |
| `descricao_tipo` | 11963 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 11963 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `ncm` — 10.578 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10578 (100%) | 1 · 2 · 3 |
| `codigo` | 10578 (100%) | '00000000' · '02071200' · '02071400' |
| `ativo` | 10578 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 19.000 · 7.000 · 21.000 |
| `vigenciainicio` | 10458 (99%) | '2023-11-20' |
| `vigenciafim` | 10458 (99%) | '2024-01-31' |
| `chave` | 10458 (99%) | '2A4940' |
| `versao` | 10458 (99%) | '23.2.F' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 14.830 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 18.690 · 22.460 |
| `descricao` | 9546 (90%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.264 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1264 (100%) | 1 · 2 · 3 |
| `cest` | 1264 (100%) | '0000000' · '1710700' · '2400100' |
| `ncm` | 1264 (100%) | '00000000' · '21011' · '3208' |
| `descricao` | 1264 (100%) | 'PADRAO' · 'Extratos, essancias e concentrados de cafa e preparaaaes a  · 'Tintas, vernizes' |

### `receber` — 1.147 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1147 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1147 (100%) | 1 |
| `id_cliente` | 1147 (100%) | 47 · 20 · 18 |
| `id_usuario` | 1147 (100%) | 1 |
| `id_cobrador` | 1147 (100%) | 1 |
| `id_vendedor` | 1147 (100%) | 1 |
| `id_operador` | 1147 (100%) | 1 |
| `id_pagamento` | 1147 (100%) | 6 |
| `id_planocontas` | 1147 (100%) | 28 |
| `id_contamovimento` | 1147 (100%) | 1 |
| `tipo` | 1147 (100%) | 'FD' |
| `status` | 1147 (100%) | 'CA' |
| `documento` | 1147 (100%) | '00' |
| `n_documento` | 1147 (100%) | '10105129' · '10109389' · '101803526' |
| `lancamento` | 1147 (100%) | '2016-07-18' · '2016-08-06' · '2017-03-03' |
| `emissao` | 1147 (100%) | '2016-07-18 17:15:33' · '2016-08-06 17:15:33' · '2017-03-03 17:15:33' |
| `vencimento` | 1147 (100%) | '2016-08-17' · '2016-09-05' · '2017-04-02' |
| `parcela` | 1147 (100%) | '1/1' |
| `valor_original` | 1147 (100%) | 21.430 · 228.960 · 33.460 |
| `historico` | 1147 (100%) | 'MIGRACAO: 2023-12-26' |
| `obs` | 1147 (100%) | 'CLIENTE: CONGREGAÃAO CRISTA NO BRASIL (01)' · 'CLIENTE: WILTON FAGUNDES 3' · 'CLIENTE: VALDICLEI SILVEIRA DE OLIVEIRA 3' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 497 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 497 (100%) | 1 · 2 · 3 |
| `id_empresa` | 497 (100%) | 1 |
| `id_estado` | 497 (100%) | 14 · 11 · 9 |
| `id_cidade` | 497 (100%) | 184 · 2440 · 261 |
| `tipo` | 497 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 497 (100%) | 'SEL' · 'Outros' |
| `nome` | 497 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARTINS' |
| `fone` | 497 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `fax` | 497 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `ativo` | 497 (100%) | '1' |
| `obs` | 495 (100%) | 'FONE-1: 034-3218-1122\nFONE-2: \nCEL: \nMIGRACAO: 2023-12-2 · 'FONE-1: 094-3787-2217\nFONE-2: \nCEL: \nMIGRACAO: 2023-12-2 · 'FONE-1: 034-3213-3388\nFONE-2: \nCEL: \nMIGRACAO: 2023-12-2 |
| `endereco` | 264 (53%) | 'AV JOSE ANDRAUS GASSANI 5400' · 'AV. F QUADRA B, LOTE 03, S/N GALPAO 1' · 'RUA INEZ FAVATO, 304-B' |
| `cnpj_cpf` | 243 (49%) | '00.000.000/0000-00' · '043214055000107' · '004928297001000' |
| `razao_social` | 242 (49%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARTINS COM E SERV DE DISTRIBUICAO S/A' |
| `ie` | 235 (47%) | '702.513.460/0075' · '15-223255-9' · '702.957.387/0054' |
| `cep` | 233 (47%) | '38405390' · '68455350' · '38402340' |
| `bairro` | 227 (46%) | 'SEM BAIRRO' · 'DIST INDUSTRIAL' · 'VILA NERY' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`

### `cliente` — 477 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 477 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 477 (100%) | '9' · '1' |
| `nome` | 477 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'EXTRAPAR - EXTRACAO DE OLEO DO PARA LTDA' |
| `numero` | 477 (100%) | 'SN' · 'S N' · '111' |
| `ativo` | 477 (100%) | '1' |
| `tipo` | 477 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 477 (100%) | 34 · 78 |
| `id_estado` | 477 (100%) | 22 · 14 · 28 |
| `id_cidade` | 477 (100%) | 51 · 227 · 184 |
| `id_estado2` | 477 (100%) | 22 · 14 · 28 |
| `id_cidade2` | 477 (100%) | 51 · 227 · 184 |
| `id_empresa` | 477 (100%) | 1 |
| `data_cadastro` | 477 (100%) | '2019-09-25' · '2023-12-26' |
| `pode_aprazo` | 477 (100%) | 'S' |
| `pode_cartacobranca` | 477 (100%) | 'S' |
| `tabela_preco` | 477 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 477 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 477 (100%) | '(  )    -    ' |
| `obs` | 475 (100%) | 'FONE-1: \nFONE-2: \nCEL: \nOBS: ' · 'FONE-1: 92306991\nFONE-2: \nCEL: \nOBS: titular esposo marc · 'FONE-1: 9137522868\nFONE-2: \nCEL: \nOBS: ' |
| `numero_cartao` | 475 (100%) | '5' · '10' · '15' |
| `avalista_cpf` | 472 (99%) | '   .   .   -  ' · '09909648253' · '62700758234' |
| `avalista_fone` | 472 (99%) | '(  )    -    ' |
| `cpf_cnpj` | 457 (96%) | '00000000000' · '10234751000126' · '73497169234' |
| `cep` | 452 (95%) | '68695000' · '68695000,' · '66050350' |
| `endereco` | 443 (93%) | 'RODOVIA PA 150, KM-66' · 'TV BRAGANCA' · 'AVENIDA BELEM' |
| `bairro` | 437 (92%) | 'DISTRITO PALMARES' · 'AEROPORTO' · 'SANTA MARIA' |
| `nascimento_adi` | 426 (89%) | '2008-08-04' · '2001-01-01' · '2017-05-16' |
| `apelido_adi` | 320 (67%) | 'EXTRAPAR - EXTRACAO ' · 'KLISSIA LEILA FREITA' · 'WPP COMERCIO DE MOTO' |
| `razao_social` | 248 (52%) | 'EXTRAPAR - EXTRACAO DE OLEO DO PARA LTDA' · 'WPP COMERCIO DE MOTOS LTDA' · 'KM - SERVICOS GERAIS LTDA' |
| `ie` | 201 (42%) | '15.276.052 0' · '152799672' · '15.813.654 3' |
| `limite_credito` | 185 (39%) | 1000.000 · 10000.000 · 500.000 |
| `referencia` | 152 (32%) | 'KM:132,1;GALPAO:02' · 'VILA SAO TOME' · 'FILHO DA DONA EUDENES' |
| `rg` | 100 (21%) | '4376735' · '151550727' · '1926706' |
| `avalista_nome` | 15 (3%) | 'EDGAR RIBEIRO DE ABREU' · 'ELK KAROLINA ANDRADE VIANA' · 'WILLIAM PEREIRA FERRI' |
| `avalista_rg` | 14 (3%) | 'FM656055' · '4201247' · '5575532 PC/PA' |
| `pai_adi` | 8 (2%) | 'MARCOS VALENTE MELO' · 'RUDIVAL RODRIGUES' · 'JOÃO ALCIDES BEZERRA DE SOUSA' |
| `mae_adi` | 8 (2%) | 'LAZARA CRISTINA GONCALVES MELO' · 'MARIA IZABEL DA GLORIA' · 'ANA LUCIA BARREIRA REZENDE DE SOUSA' |
| `sexo_adi` | 7 (1%) | ' ' |
| `estcivil_adi` | 7 (1%) | ' ' |
| `datahora_alteracao` | 7 (1%) | '2023-07-06 09:38:33' · '2023-12-26 17:29:28' · '2023-12-26 17:29:26' |
| `avalista_endereco` | 7 (1%) | 'TRAVESSA CURUCA 80 BAIRRO NOVO' · 'PA 150 KM 120' · 'TRAVESSA BALDO NÂº 04 LOTE NOVO HORIZONTE BAIRRO GREENVILE' |
| `conjuje` | 4 (1%) | '69846243715' · '	' · '27.897.625/0001-54 	' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+27)_

### `pagar` — 461 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 461 (100%) | 1 · 2 · 3 |
| `id_usuario` | 461 (100%) | 1 |
| `id_empresa` | 461 (100%) | 1 |
| `id_pagamento` | 461 (100%) | 46 |
| `id_planocontas` | 461 (100%) | 108 |
| `id_fornecedor` | 461 (100%) | 406 · 411 · 416 |
| `id_contamovimento` | 461 (100%) | 1 |
| `tipo` | 461 (100%) | 'FP' |
| `status` | 461 (100%) | 'CA' |
| `documento` | 461 (100%) | '00' |
| `lancamento` | 461 (100%) | '2023-01-31' · '2023-02-11' · '2023-02-28' |
| `emissao` | 461 (100%) | '2023-01-31 17:16:05' · '2023-02-11 17:16:05' · '2023-02-28 17:16:05' |
| `vencimento` | 461 (100%) | '2023-12-29' · '2023-11-03' · '2023-11-10' |
| `parcela` | 461 (100%) | '1/1' |
| `valor_original` | 461 (100%) | 60000.000 · 5000.000 · 50000.000 |
| `valor` | 461 (100%) | 60000.000 · 5000.000 · 50000.000 |
| `historico` | 461 (100%) | 'MIGRACAO: 2023-12-26' |
| `valor_arec` | 461 (100%) | 60000.000 · 5000.000 · 50000.000 |
| `obs` | 461 (100%) | 'FOENCEDOR: DESPESAS EXTRA\nTITULO: 0012\nPAGAMENTO: BANCO D · 'FOENCEDOR: DESPESA-FOLHA DE PAGAMENTO\nTITULO: 0011\nPAGAME · 'FOENCEDOR: ICMS- IMPOSTO ESTADUAL\nTITULO: 00011\nPAGAMENTO |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 60 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 60 (100%) | 1 · 2 · 3 |
| `descricao` | 60 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 60 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 60 (100%) | '2023-07-06 09:38:33' · '2023-12-26 16:41:52' |
| `ativo` | 60 (100%) | '1' |
| `nome` | 21 (35%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `nome` | 23 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 00 * 00  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 00 * 01  /  ORIGEM |
| `uf` | 23 (100%) | 'PA' |
| `id_estado` | 23 (100%) | 14 |
| `id_ncm` | 23 (100%) | 1 |
| `id_cst` | 23 (100%) | 14 · 1 · 5 |
| `id_cfop` | 23 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 23 (100%) | 414 |
| `id_cfop_devolucao` | 23 (100%) | 23 |
| `id_cfop_transferencia` | 23 (100%) | 311 |
| `ncm` | 23 (100%) | '00000000' |
| `pis_saida` | 23 (100%) | '07' · '00' · '01' |
| `cofins_saida` | 23 (100%) | '07' · '00' · '01' |
| `datahora_alteracao` | 23 (100%) | '2023-07-06 09:38:33' · '2023-12-26 17:28:14' |
| `ativo` | 23 (100%) | '1' |
| `genero` | 22 (96%) | '95' · '39' · '90' |
| `icms_observacao_fiscal` | 22 (96%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 16 (70%) | 19.000 |
| `origem` | 3 (13%) | '1' |
| `ipi_cst` | 1 (4%) | '53' |
| `ipi_codigo_enquadramento` | 1 (4%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'TUBOS E CONEXOES' |
| `pode_gourmet` | 2 (100%) | 'SIM' |
| `datahora_alteracao` | 2 (100%) | '2023-07-06 09:38:33' · '2023-12-26 16:41:38' |
| `ativo` | 2 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2023-07-06 09:38:33' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2023-07-06 09:38:33' |
| `ativo` | 1 (100%) | '1' |

