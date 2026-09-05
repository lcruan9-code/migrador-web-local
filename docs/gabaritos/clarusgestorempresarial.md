# Gabarito — Clarus Gestor Empresarial

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `clarusgestorempresarial` |
| Grupo / origem | access |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\CLARUS GESTOR EMPRESARIAL` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `receber` | 26.620 |
| `produto` | 14.833 |
| `ncm` | 10.604 |
| `ajusteestoque` | 4.938 |
| `estoquesaldo` | 4.938 |
| `estoque` | 4.938 |
| `cest` | 1.250 |
| `cliente` | 1.090 |
| `pagar` | 505 |
| `fornecedor` | 444 |
| `fabricante` | 398 |
| `categoria` | 380 |
| `unidade` | 43 |
| `cst` | 23 |
| `pagamento` | 15 |
| `grupotributacao` | 4 |
| `subcategoria` | 1 |
| **TOTAL** | **71.024** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `receber` — 26.620 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 26620 (100%) | 1 · 2 · 3 |
| `id_empresa` | 26620 (100%) | 1 |
| `id_cliente` | 26620 (100%) | 617 · 655 · 516 |
| `id_usuario` | 26620 (100%) | 1 |
| `id_cobrador` | 26620 (100%) | 1 |
| `id_vendedor` | 26620 (100%) | 1 |
| `id_operador` | 26620 (100%) | 1 |
| `id_pagamento` | 26620 (100%) | 6 |
| `id_planocontas` | 26620 (100%) | 29 |
| `id_contamovimento` | 26620 (100%) | 1 |
| `tipo` | 26620 (100%) | 'FD' |
| `status` | 26620 (100%) | 'CA' |
| `documento` | 26620 (100%) | '00' |
| `n_documento` | 26620 (100%) | 'R00235' · 'R00239' · 'R00240' |
| `lancamento` | 26620 (100%) | '2018-01-10' · '2018-01-17' · '2018-01-19' |
| `emissao` | 26620 (100%) | '2018-01-10 12:07:50' · '2018-01-17 12:07:50' · '2018-01-19 12:07:50' |
| `vencimento` | 26620 (100%) | '2018-01-10' · '2018-03-20' · '2018-04-05' |
| `parcela` | 26620 (100%) | '1/1' |
| `valor_original` | 26620 (100%) | 894.6900 · 359.0600 · 1889.6900 |
| `valor_rec` | 26620 (100%) | 0.0000 |
| `juros_rec` | 26620 (100%) | 0.0000 |
| `multa_rec` | 26620 (100%) | 0.0000 |
| `retencao_rec` | 26620 (100%) | 0.0000 |
| `valor_arec` | 26620 (100%) | 0.0000 |
| `valor_desconto` | 26620 (100%) | 0.0000 |
| `historico` | 26620 (100%) | 'migracao: 2025-01-09' |
| `obs` | 26620 (100%) | 'Cliente: DOUGLAS EDUARDO DE MELO17560367801\nParcela: 01/01 · 'Cliente: DAMILSON JEREDELACERDA DE LIMA\nParcela: 04/05\nHi · 'Cliente: DAMILSON JEREDELACERDA DE LIMA\nParcela: 05/05\nHi |

_Sempre vazias:_ `id_convenio`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `produto` — 14.833 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14833 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 14833 (100%) | '1' · '3788' · '38' |
| `nome` | 14833 (100%) | 'CALCULADORA JUNIOR REGUA' · 'PORTA RETRATO RESINA PROM' · 'NECESSAIRE SORTIDA' |
| `id_grupotributacao` | 14833 (100%) | 3 · 2 · 4 |
| `id_categoria` | 14833 (100%) | 95 · 306 · 260 |
| `id_cfop` | 14833 (100%) | 289 |
| `id_cst` | 14833 (100%) | 21 · 15 |
| `id_ncm` | 14833 (100%) | 211 · 46 · 68 |
| `id_cest` | 14833 (100%) | 1 |
| `id_fabricante` | 14833 (100%) | 340 · 320 · 299 |
| `id_fornecedor` | 14833 (100%) | 1 · 4 · 10 |
| `id_unidade` | 14833 (100%) | 1 · 40 · 4 |
| `id_subcategoria` | 14833 (100%) | 1 |
| `id_empresa` | 14833 (100%) | 1 |
| `pode_desconto` | 14833 (100%) | 'S' |
| `pode_fracionado` | 14833 (100%) | 'N' · 'S' |
| `pode_balanca` | 14833 (100%) | 'N' · 'S' |
| `pode_lote` | 14833 (100%) | 'N' |
| `pode_comissao` | 14833 (100%) | 'S' |
| `pode_lerpeso` | 14833 (100%) | 'N' |
| `pode_atualizarncm` | 14833 (100%) | 'S' |
| `datahora_cadastro` | 14833 (100%) | '2025-01-09 12:11:10' |
| `datahora_alteracao` | 14833 (100%) | '2025-01-09 12:11:12' · '2025-01-09 12:19:24' · '2025-01-09 12:19:46' |
| `preco_compra` | 14833 (100%) | 2.6600 · 4.0000 · 2.0000 |
| `valor_compra` | 14833 (100%) | 2.6600 · 4.0000 · 2.0000 |
| `preco_custo` | 14833 (100%) | 2.6600 · 4.0000 · 2.0000 |
| `custo_medio` | 14833 (100%) | 2.6600 · 4.0000 · 2.0000 |
| `preco_venda` | 14833 (100%) | 12.0000 · 9.0000 · 6.0000 |
| `margem_ideal` | 14833 (100%) | 0.0000 |
| `margem_lucro` | 14833 (100%) | 351.1300 · 125.0000 · 200.0000 |
| `desconto_max` | 14833 (100%) | 0.0000 |
| `preco_venda2` | 14833 (100%) | 7.0000 · 6.6000 · 4.4000 |
| `margem_lucro2` | 14833 (100%) | 163.1600 · 65.0000 · 120.0000 |
| `qtd_minimapv2` | 14833 (100%) | 0.0000 |
| `desconto_max2` | 14833 (100%) | 0.0000 |
| `preco_venda3` | 14833 (100%) | 0.0000 · 3.0000 |
| `margem_lucro3` | 14833 (100%) | 0.0000 · 11.5200 |
| `qtd_minimapv3` | 14833 (100%) | 0.0000 |
| `desconto_max3` | 14833 (100%) | 0.0000 |
| `preco_venda4` | 14833 (100%) | 0.0000 |
| `margem_lucro4` | 14833 (100%) | 0.0000 |
| `qtd_minimapv4` | 14833 (100%) | 0.0000 |
| `desconto_max4` | 14833 (100%) | 0.0000 |
| `preco_antigo` | 14833 (100%) | 0.0000 |
| `valor_frete` | 14833 (100%) | 0.0000 |
| `ipi` | 14833 (100%) | 0.0000 |
| `preco_promocao` | 14833 (100%) | 0.0000 · 10.0000 · 5.0000 |
| `comissao` | 14833 (100%) | 0.0000 |
| `comissao_valor` | 14833 (100%) | 0.0000 |
| `fidelidade_pontos` | 14833 (100%) | 0.0000 |
| `estoque` | 14833 (100%) | 96.0000 · 0.0000 · 3.0000 |
| `estoque_minimo` | 14833 (100%) | 0.0000 · 240.0000 · 480.0000 |
| `estoque_max` | 14833 (100%) | 0.0000 |
| `estoque_tara` | 14833 (100%) | 0.0000 |
| `qtd_embalagem` | 14833 (100%) | 1.0000 |
| `peso_bruto` | 14833 (100%) | 0.0000 |
| `peso_liquido` | 14833 (100%) | 0.0000 |
| `tipo_produto` | 14833 (100%) | 'PRODUTO' |
| `observacoes` | 14833 (100%) | '\nPRODUTO DE MIGRACAO: 2025-01-09 12:13:07' |
| `rms_med` | 14833 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 14833 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 14833 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 14833 (100%) | 0.0000 |
| `comb_valorpartida` | 14833 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 14833 (100%) | 0.0000 |
| `med_podeatualizar` | 14833 (100%) | 'S' |
| `med_precovendafpop` | 14833 (100%) | 0.0000 |
| `med_margemfpop` | 14833 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 14833 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 14833 (100%) | 0.0000 |
| `med_apresentacaofpop` | 14833 (100%) | 0.0000 |
| `trib_issaliqsaida` | 14833 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 14833 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 14833 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 14833 (100%) | 0.0000 |
| `trib_ipisaida` | 14833 (100%) | '99' |
| `trib_ipialiqsaida` | 14833 (100%) | 0.0000 |
| `trib_pissaida` | 14833 (100%) | '99' |
| `trib_pisaliqsaida` | 14833 (100%) | 0.0000 |
| `trib_cofinssaida` | 14833 (100%) | '99' |
| `trib_cofinsaliqsaida` | 14833 (100%) | 0.0000 |
| `trib_genero` | 14833 (100%) | '84' · '39' · '42' |
| `codigo_barras` | 13640 (92%) | '0000462500292' · '000146800243' · '000462500193' |
| `ativo` | 12420 (84%) | '1' |
| `referencia` | 1253 (8%) | '00038' · '00165' · '0017000251462' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `descricao` | 1 (0%) | 'COMERCIO' |
| `origem_produto` | 1 (0%) | '7' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.604 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10604 (100%) | 1 · 2 · 3 |
| `codigo` | 10604 (100%) | '00000000' · '10011100' · '10011900' |
| `aliquota_nacional` | 10604 (100%) | 4.2000 · 13.4500 · 15.3400 |
| `aliquota_internacional` | 10604 (100%) | 6.2000 · 15.4500 · 18.3900 |
| `aliquota_estadual` | 10604 (100%) | 0.0000 · 17.0000 · 7.0000 |
| `aliquota_municipal` | 10604 (100%) | 0.0000 |
| `ativo` | 10604 (100%) | '1' |
| `vigenciainicio` | 10593 (100%) | '2024-09-20' |
| `vigenciafim` | 10593 (100%) | '2024-10-31' |
| `chave` | 10593 (100%) | 'AB35A7' |
| `versao` | 10593 (100%) | '24.2.C' |
| `descricao` | 10288 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `ajusteestoque` — 4.938 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4938 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4938 (100%) | 1 |
| `id_localestoque` | 4938 (100%) | 1 |
| `id_produto` | 4938 (100%) | 100000 · 100009 · 100010 |
| `id_usuario` | 4938 (100%) | 1 |
| `estoque_desejado` | 4938 (100%) | 96.0000 · 3.0000 · 31.0000 |
| `estoque_antigo` | 4938 (100%) | 0.0000 |
| `diferenca` | 4938 (100%) | 96.0000 · 3.0000 · 31.0000 |
| `data_hora` | 4938 (100%) | '2025-01-09 12:13:35' |
| `obs` | 4938 (100%) | 'MIGRACAO' |
| `status` | 4938 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.938 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4938 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4938 (100%) | 1 |
| `id_produto` | 4938 (100%) | 100000 · 100009 · 100010 |
| `id_localestoque` | 4938 (100%) | 1 |
| `quantidade` | 4938 (100%) | 96.0000 · 3.0000 · 31.0000 |
| `datahora_alteracao` | 4938 (100%) | '2025-01-09 12:13:35' |

### `estoque` — 4.938 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4938 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4938 (100%) | 1 |
| `id_localestoque` | 4938 (100%) | 1 |
| `id_controle` | 4938 (100%) | 1 · 2 · 3 |
| `id_produto` | 4938 (100%) | 100000 · 100009 · 100010 |
| `quantidade` | 4938 (100%) | 96.0000 · 3.0000 · 31.0000 |
| `data_hora` | 4938 (100%) | '2025-01-09 12:13:35' |
| `operacao` | 4938 (100%) | 'E' |
| `tipo` | 4938 (100%) | 'AE' |
| `descricao_tipo` | 4938 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4938 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aÃ§o; esponjas para limpeza, polimento |

### `cliente` — 1.090 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1090 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1090 (100%) | '9' · '1' |
| `nome` | 1090 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'M' |
| `limite_credito` | 1090 (100%) | 0.0000 · 23184.6100 · 3629.9900 |
| `tipo` | 1090 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 1090 (100%) | 34 · 78 |
| `id_estado` | 1090 (100%) | 22 · 14 · 28 |
| `id_cidade` | 1090 (100%) | 51 · 173 · 184 |
| `id_estado2` | 1090 (100%) | 22 · 14 · 28 |
| `id_cidade2` | 1090 (100%) | 51 · 173 · 184 |
| `id_empresa` | 1090 (100%) | 1 |
| `renda_emp` | 1090 (100%) | 0.0000 |
| `renda_conj` | 1090 (100%) | 0.0000 |
| `data_cadastro` | 1090 (100%) | '2019-09-25' · '2019-09-26' · '2011-01-27' |
| `datahora_alteracao` | 1090 (100%) | '2024-12-09 15:45:21' · '2025-01-09 12:10:59' |
| `poupanca` | 1090 (100%) | 0.0000 |
| `pode_aprazo` | 1090 (100%) | 'S' |
| `pode_cartacobranca` | 1090 (100%) | 'S' |
| `tabela_preco` | 1090 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1090 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1090 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 1090 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1090 (100%) | '(  )    -    ' |
| `avalista_renda` | 1090 (100%) | 0.0000 |
| `razao_social` | 1088 (100%) | 'ISABELLY FARIAS PAIXAO GONCALVES01557062250' · 'PADRAO' · 'MASTERCARD CREDITO' |
| `obs` | 1088 (100%) | 'Fone: 992612002\nFone-2: \nCel: \nOBS: ' · 'Fone: (99)9999-9999\nFone-2: \nCel: \nOBS: ' · 'Fone: (91)32639532\nFone-2: 91-35639532\nCel: \nOBS: ' |
| `numero_cartao` | 1088 (100%) | '000000' · '000001' · '000002' |
| `bairro` | 1087 (100%) | 'MARAMBAIA' · 'PADRAO' · 'COQUEIRO' |
| `numero` | 1086 (100%) | 'SN' · 'S N' · '999' |
| `cep` | 1081 (99%) | '68915000' · '66000000' · '67140210' |
| `endereco` | 1061 (97%) | 'RUA ESMERALDA FONSECA' · 'PADRAO' · 'CIDADE NOVA VI WE 80 BOX 14' |
| `cpf_cnpj` | 1017 (93%) | '00000000000' · '33583355000100' · '01672820000192' |
| `ativo` | 824 (76%) | '1' |
| `ie` | 355 (33%) | '156442248' · '15226802 2' · '152282386' |
| `referencia` | 190 (17%) | 'HOSPITAL FREI SAMARATI' · 'FEIRA DO PARQUE UNIAO' · 'ESQUINA C/ PEDRO PORPINA' |
| `telefone` | 155 (14%) | '(99)99999-9999' · '(91)93776-1413' · '091-8070-7823' |
| `rg` | 120 (11%) | '5521472' · '5113534' · '2444591' |
| `nascimento_adi` | 50 (5%) | '2019-01-18' · '2018-01-06' · '2018-09-03' |
| `email_adi` | 25 (2%) | 'cristal.variedades@hotmail.com' · 'keyzaedu123@gmail.com' · 'edicarloscustodio@hot.mail.com' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `im` | 2 (0%) | '151914672' · '*' |
| `mae_adi` | 1 (0%) | 'JACIRA CAPELA DA SILVA' |

_Sempre vazias:_ `isuf`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`
 _(+27)_

### `pagar` — 505 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 505 (100%) | 1 · 2 · 3 |
| `id_usuario` | 505 (100%) | 1 |
| `id_empresa` | 505 (100%) | 1 |
| `id_pagamento` | 505 (100%) | 46 |
| `id_planocontas` | 505 (100%) | 108 |
| `id_fornecedor` | 505 (100%) | 132 · 155 · 314 |
| `id_contamovimento` | 505 (100%) | 1 |
| `tipo` | 505 (100%) | 'FP' |
| `status` | 505 (100%) | 'CA' |
| `documento` | 505 (100%) | '00' |
| `lancamento` | 505 (100%) | '2020-08-21' · '2020-09-01' · '2020-09-03' |
| `emissao` | 505 (100%) | '2020-08-21 12:10:25' · '2020-09-01 12:10:25' · '2020-09-03 12:10:25' |
| `vencimento` | 505 (100%) | '2023-02-17' · '2023-03-17' · '2023-04-17' |
| `parcela` | 505 (100%) | '31/45' · '32/45' · '33/45' |
| `valor_original` | 505 (100%) | 3044.5600 · 5726.5000 · 287.3700 |
| `valor` | 505 (100%) | 3044.5600 · 5726.5000 · 287.3700 |
| `valor_desc` | 505 (100%) | 0.0000 |
| `valor_pag` | 505 (100%) | 0.0000 |
| `juros_pag` | 505 (100%) | 0.0000 |
| `multa_pag` | 505 (100%) | 0.0000 |
| `multa` | 505 (100%) | 0.0000 |
| `juros` | 505 (100%) | 0.0000 |
| `historico` | 505 (100%) | 'migracao: 2025-01-09' |
| `valor_arec` | 505 (100%) | 0.0000 |
| `obs` | 505 (100%) | 'Fornecedor: ITAU CAPITAL DE GIRO\nHistorico: ' · 'Fornecedor: E SOCIAL\nHistorico: ' · 'Fornecedor: PRONAMP BANCO DO BRASIL\nHistorico: ' |
| `numero_nf` | 187 (37%) | '66907' · '06017' · '04051' |

_Sempre vazias:_ `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 444 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 444 (100%) | 1 · 2 · 3 |
| `id_empresa` | 444 (100%) | 1 |
| `id_estado` | 444 (100%) | 14 · 24 · 26 |
| `id_cidade` | 444 (100%) | 184 · 3616 · 3896 |
| `tipo` | 444 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 444 (100%) | 'SEL' · 'Outros' |
| `nome` | 444 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PORCELANA LU' |
| `razao_social` | 444 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'IND E COM DE PORCELANAS LU LTDA' |
| `fone` | 444 (100%) | '(  )     -   ' · '(11)93893-6200' · '(  )     -    ' |
| `fax` | 444 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 444 (100%) | '1' |
| `cnpj_cpf` | 442 (100%) | '00.000.000/0000-00' · '00.874.427/0001-19' · '164.748.818-44' |
| `codigo` | 442 (100%) | '000000' · '000001' · '000002' |
| `obs` | 442 (100%) | 'Fone: \nFone-2: \nCel: \nFone-3: (11)3893-6200\nFax: ' · 'Fone: \nFone-2: \nCel: \nFone-3: \nFax: ' · 'Fone: \nFone-2: \nCel: \nFone-3: (11)3311-0518\nFax: (11)33 |
| `endereco` | 395 (89%) | 'R ANTONIO IGNACIO PUPO,50' · 'PADRAO' · 'RUA FLORENCIO DE ABREU' |
| `cep` | 394 (89%) | '13920000' · '01026000' · '01524000' |
| `bairro` | 393 (89%) | 'SEM BAIRRO' · 'JARDIM ANDRADE' · 'PADRAO' |
| `numero` | 389 (88%) | '305' · '274' · '390' |
| `ie` | 117 (26%) | '519022096112' · '148.272.882115' · '115.449.677114' |
| `email_site` | 12 (3%) | 'teste@teste.com.br' · 'gkbijou@hotmail.com                     ' · 'rejdistribuidora@gmail.com' |

_Sempre vazias:_ `id_planocontas`

### `fabricante` — 398 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 398 (100%) | 1 · 2 · 3 |
| `nome` | 398 (100%) | 'PADRAO' · '20 COMERCIAL' · '313-ANDRE' |
| `datahora_alteracao` | 398 (100%) | '2024-12-09 15:45:21' · '2025-01-09 10:27:49' |
| `ativo` | 398 (100%) | '1' |

### `categoria` — 380 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 380 (100%) | 1 · 2 · 3 |
| `nome` | 380 (100%) | 'PADRAO' · 'ABAJOUR' · 'ABAJUR NONECA' |
| `comissao` | 380 (100%) | 0.0000 |
| `pode_gourmet` | 380 (100%) | 'SIM' |
| `datahora_alteracao` | 380 (100%) | '2024-12-09 15:45:21' · '2025-01-09 10:29:58' |
| `ativo` | 380 (100%) | 1 |

### `unidade` — 43 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 43 (100%) | 1 · 2 · 3 |
| `descricao` | 43 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 43 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 43 (100%) | '2024-12-09 15:45:21' · '2025-01-09 10:45:03' |
| `ativo` | 43 (100%) | '1' |
| `nome` | 21 (49%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `pode_nfe` | 23 (100%) | 'SIM' · 'NAO' |
| `pode_cte` | 23 (100%) | 'NAO' · 'SIM' |
| `ativo` | 23 (100%) | '1' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-12-09 15:45:21' |
| `id_contamovimento` | 12 (80%) | 1 |
| `tipo_fpag` | 12 (80%) | '01' · '99' · '05' |
| `retencao` | 12 (80%) | 0.0000 |
| `comissao_percentual` | 12 (80%) | 0.0000 |
| `pode_vercredito` | 12 (80%) | 'N' · 'S' |
| `pode_caixa` | 12 (80%) | 'N' · 'S' |
| `pode_tef` | 12 (80%) | 'N' |
| `pode_rpt` | 12 (80%) | 'T' · 'R' · 'P' |
| `pode_rectit` | 12 (80%) | 'S' · 'N' |
| `pode_pagtit` | 12 (80%) | 'S' · 'N' |
| `pode_nsu` | 12 (80%) | 'N' |
| `ativo` | 11 (73%) | '1' · '2' |

_Sempre vazias:_ `ind_pag`, `mensagem_cupom`, `cartao_tpintegra`, `cartao_codoperadora`, `cartao_codbandeira`, `cartao_cnpjoperadora`, `cartao_tband`, `shipay_carteiradigital`, `shipay_psp`, `mppoint_pagamentometodoid`

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 400  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' |
| `id_estado` | 4 (100%) | 14 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cest` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 15 · 21 |
| `id_cfop` | 4 (100%) | 289 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `icms_saida_aliquota` | 4 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 4 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 4 (100%) | 0.0000 |
| `icms_pode_desonerado` | 4 (100%) | 'NAO' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `pis_saida_aliquota` | 4 (100%) | 0.0000 |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida_aliquota` | 4 (100%) | 0.0000 |
| `ipi_cst` | 4 (100%) | '53' · '99' |
| `ipi_aliquota` | 4 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 4 (100%) | '999' |
| `preco_cmv` | 4 (100%) | 0.0000 |
| `datahora_alteracao` | 4 (100%) | '2024-12-09 15:45:21' · '2025-01-09 12:14:24' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '00' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 3 (75%) | 0.0000 |
| `icms_desonerado_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 3 (75%) | 0.0000 |
| `icms_st_aliquota` | 3 (75%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 3 (75%) | 0.0000 |
| `icms_isencao_aliquota` | 3 (75%) | 0.0000 |
| `icms_iva` | 3 (75%) | 0.0000 |
| `origem` | 1 (25%) | '7' |

_Sempre vazias:_ `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

