# Gabarito — Fpqsystem

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `fpqsystem` |
| Grupo / origem | dbf |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\FPQSYSTEM` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - FPQSYSTEM.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 25.288 |
| `ajusteestoque` | 13.945 |
| `estoquesaldo` | 13.945 |
| `estoque` | 13.945 |
| `cliente` | 11.412 |
| `fabricante` | 876 |
| `receber` | 850 |
| `fornecedor` | 183 |
| `categoria` | 61 |
| `unidade` | 54 |
| `cst` | 23 |
| `pagamento` | 15 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **80.600** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 25.288 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25288 (100%) | 100000 · 100001 · 100002 |
| `nome` | 25288 (100%) | 'PALHETA TRASEIRA FIAT UNO,BLAZER' · 'PALHETA TRASEIRA PALIO,DOBLO,STILO,GOL,PARATI,SPACE FOX,PAJ · 'PALHETA D10,D20,CHEVETTE,KOMBI,GOL QUADRADO,PAMPA,BELINA' |
| `id_grupotributacao` | 25288 (100%) | 2 |
| `id_categoria` | 25288 (100%) | 1 · 3 · 39 |
| `id_cfop` | 25288 (100%) | 289 |
| `id_cst` | 25288 (100%) | 15 |
| `id_ncm` | 25288 (100%) | 1 |
| `id_cest` | 25288 (100%) | 1 |
| `id_fabricante` | 25288 (100%) | 232 · 103 · 148 |
| `id_fornecedor` | 25288 (100%) | 1 |
| `id_unidade` | 25288 (100%) | 1 · 22 · 49 |
| `id_subcategoria` | 25288 (100%) | 1 |
| `id_empresa` | 25288 (100%) | 1 |
| `pode_desconto` | 25288 (100%) | 'S' |
| `pode_fracionado` | 25288 (100%) | 'N' · 'S' |
| `pode_balanca` | 25288 (100%) | 'N' · 'S' |
| `pode_lote` | 25288 (100%) | 'N' |
| `pode_comissao` | 25288 (100%) | 'S' |
| `pode_lerpeso` | 25288 (100%) | 'N' |
| `pode_atualizarncm` | 25288 (100%) | 'S' |
| `datahora_cadastro` | 25288 (100%) | '2013-05-08 15:06:09' · '2022-08-18 15:06:09' · '2022-08-25 15:06:09' |
| `datahora_alteracao` | 25288 (100%) | '2024-08-30 15:41:38' · '2024-08-30 15:54:57' |
| `preco_compra` | 25288 (100%) | 26.0000 · 35.3900 · 33.9900 |
| `valor_compra` | 25288 (100%) | 26.0000 · 35.3900 · 33.9900 |
| `preco_custo` | 25288 (100%) | 26.0000 · 35.3900 · 33.9900 |
| `custo_medio` | 25288 (100%) | 0.0000 |
| `preco_venda` | 25288 (100%) | 50.0000 · 60.0000 · 70.0000 |
| `margem_ideal` | 25288 (100%) | 0.0000 |
| `margem_lucro` | 25288 (100%) | 92.3100 · 69.5400 · 76.5200 |
| `desconto_max` | 25288 (100%) | 0.0000 |
| `preco_venda2` | 25288 (100%) | 60.0000 · 70.0000 · 80.0000 |
| `margem_lucro2` | 25288 (100%) | 130.7700 · 97.8000 · 105.9400 |
| `qtd_minimapv2` | 25288 (100%) | 0.0000 |
| `desconto_max2` | 25288 (100%) | 0.0000 |
| `preco_venda3` | 25288 (100%) | 0.0000 · 0.9000 · 35.8400 |
| `margem_lucro3` | 25288 (100%) | 0.0000 · 28.0000 · 1.8000 |
| `qtd_minimapv3` | 25288 (100%) | 0.0000 |
| `desconto_max3` | 25288 (100%) | 0.0000 |
| `preco_venda4` | 25288 (100%) | 0.0000 |
| `margem_lucro4` | 25288 (100%) | 0.0000 |
| `qtd_minimapv4` | 25288 (100%) | 0.0000 |
| `desconto_max4` | 25288 (100%) | 0.0000 |
| `preco_antigo` | 25288 (100%) | 0.0000 |
| `valor_frete` | 25288 (100%) | 0.0000 |
| `ipi` | 25288 (100%) | 0.0000 |
| `preco_promocao` | 25288 (100%) | 0.0000 |
| `comissao` | 25288 (100%) | 0.0000 |
| `comissao_valor` | 25288 (100%) | 0.0000 |
| `fidelidade_pontos` | 25288 (100%) | 0.0000 |
| `estoque` | 25288 (100%) | 0.0000 · 1.0000 · 2.0000 |
| `estoque_minimo` | 25288 (100%) | 1.0000 · 20.0000 · 0.0000 |
| `estoque_max` | 25288 (100%) | 0.0000 |
| `estoque_tara` | 25288 (100%) | 0.0000 |
| `qtd_embalagem` | 25288 (100%) | 1.0000 |
| `peso_bruto` | 25288 (100%) | 0.0000 |
| `peso_liquido` | 25288 (100%) | 0.0000 |
| `tipo_produto` | 25288 (100%) | 'PRODUTO' |
| `ativo` | 25288 (100%) | '1' |
| `observacoes` | 25288 (100%) | '\nPRODUTO DE MIGRACAO: 2024-08-30 15:45:18' |
| `rms_med` | 25288 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 25288 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 25288 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 25288 (100%) | 0.0000 |
| `comb_valorpartida` | 25288 (100%) | 0.0000 |
| `med_podeatualizar` | 25288 (100%) | 'S' |
| `med_precovendafpop` | 25288 (100%) | 0.0000 |
| `med_margemfpop` | 25288 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 25288 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 25288 (100%) | 0.0000 |
| `med_apresentacaofpop` | 25288 (100%) | 0.0000 |
| `trib_issaliqsaida` | 25288 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 25288 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 25288 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 25288 (100%) | 0.0000 |
| `trib_ipisaida` | 25288 (100%) | '53' |
| `trib_ipialiqsaida` | 25288 (100%) | 0.0000 |
| `trib_pissaida` | 25288 (100%) | '07' |
| `trib_pisaliqsaida` | 25288 (100%) | 0.0000 |
| `trib_cofinssaida` | 25288 (100%) | '07' |
| `trib_cofinsaliqsaida` | 25288 (100%) | 0.0000 |
| `trib_genero` | 25288 (100%) | '00' |
| `codigo` | 25286 (100%) | '1' · '3' · '4' |
| `referencia` | 25089 (99%) | '046' · '14E' · 'B130 /3397005281' |
| `local` | 12967 (51%) | '85129000' · 'RA/P12/C429' · 'RA/P4/C117' |
| `codigo_barras` | 10181 (40%) | '7891100000464' · '7891100014058' · '4047023028846' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 13.945 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13945 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13945 (100%) | 1 |
| `id_localestoque` | 13945 (100%) | 1 |
| `id_produto` | 13945 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 13945 (100%) | 1 |
| `estoque_desejado` | 13945 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `estoque_antigo` | 13945 (100%) | 0.0000 |
| `diferenca` | 13945 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `data_hora` | 13945 (100%) | '2024-08-30 15:49:12' |
| `obs` | 13945 (100%) | 'MIGRACAO' |
| `status` | 13945 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 13.945 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13945 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13945 (100%) | 1 |
| `id_produto` | 13945 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 13945 (100%) | 1 |
| `quantidade` | 13945 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `datahora_alteracao` | 13945 (100%) | '2024-08-30 15:49:12' |

### `estoque` — 13.945 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13945 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13945 (100%) | 1 |
| `id_localestoque` | 13945 (100%) | 1 |
| `id_controle` | 13945 (100%) | 1 · 2 · 3 |
| `id_produto` | 13945 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 13945 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `data_hora` | 13945 (100%) | '2024-08-30 15:49:12' |
| `operacao` | 13945 (100%) | 'E' |
| `tipo` | 13945 (100%) | 'AE' |
| `descricao_tipo` | 13945 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 13945 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 11.412 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11412 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 11412 (100%) | '9' · '1' |
| `nome` | 11412 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE BALCAO' |
| `numero` | 11412 (100%) | 'SN' |
| `limite_credito` | 11412 (100%) | 0.0000 |
| `ativo` | 11412 (100%) | '1' |
| `tipo` | 11412 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 11412 (100%) | 34 · 78 |
| `id_estado` | 11412 (100%) | 22 · 10 · 28 |
| `id_cidade` | 11412 (100%) | 51 · 503 · 5565 |
| `id_estado2` | 11412 (100%) | 22 · 10 · 28 |
| `id_cidade2` | 11412 (100%) | 51 · 503 · 5565 |
| `id_empresa` | 11412 (100%) | 1 |
| `renda_emp` | 11412 (100%) | 0.0000 |
| `renda_conj` | 11412 (100%) | 0.0000 |
| `data_cadastro` | 11412 (100%) | '2019-09-25' · '2024-08-30' · '2013-06-07' |
| `datahora_alteracao` | 11412 (100%) | '2024-06-26 15:30:26' · '2024-08-30 15:40:51' · '2024-08-30 15:51:56' |
| `poupanca` | 11412 (100%) | 0.0000 |
| `pode_aprazo` | 11412 (100%) | 'S' |
| `pode_cartacobranca` | 11412 (100%) | 'S' |
| `tabela_preco` | 11412 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 11412 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 11412 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 11412 (100%) | 0.0000 |
| `avalista_cpf` | 11410 (100%) | '   .   .   -  ' |
| `avalista_fone` | 11410 (100%) | '(  )    -    ' |
| `obs` | 11410 (100%) | 'TEL-1: \nTEL-2: \nTEL-3: \nFAX: \nCELULAR: \n\nMIGRACAO FPQ · 'TEL-1: (98) 9211-1399\nTEL-2: \nTEL-3: \nFAX: \nCELULAR: (  · 'TEL-1: (98) 9162-2288\nTEL-2: \nTEL-3: \nFAX: \nCELULAR: \n |
| `numero_cartao` | 11410 (100%) | '1' · '2' · '3' |
| `endereco` | 1682 (15%) | 'RUA PERMILIO CRUZ N 21' · 'AV:GOMES DE SOUSA' · 'RUA NOVA ENTROCAMENTO' |
| `bairro` | 1676 (15%) | 'PICARRA' · 'CENTRO' · 'BR' |
| `cpf_cnpj` | 1342 (12%) | '00000000000' · '61064519318' · '17808472387' |
| `telefone` | 1332 (12%) | '(98) 9211-1399' · '(98) 9162-2288' · '(98) 9104-7254' |
| `tel_comercial` | 771 (7%) | '(  )     -' · '(98)99142-8565' · '(98)99180-7549' |
| `fax` | 644 (6%) | '(98) 9201-4735' · '(  )     -' · '(98) 9154-5199' |
| `cep` | 232 (2%) | '65485000' · '65495000' · '65470000' |
| `razao_social` | 118 (1%) | 'CERAMICA BAUNILHA' · 'NORTESUL' · 'TERRA CRUZ INDUSTRIA CERAMICA LTDA.' |
| `referencia` | 66 (1%) | 'PROX:CHAGA BABACU' · 'PROFESSOR' · 'CASA SEM NOME' |
| `rg` | 64 (1%) | '00002492289' · '03355778557' · '17944032001' |
| `email_adi` | 17 (0%) | 'jgbielbarbosa@gmail.com' · 'ceramicacanaa@outlook.com' · 'bandeirantemoveis@gmail.com' |
| `ie` | 5 (0%) | '123069319' · '126472025' · '123680069' |
| `sexo_adi` | 4 (0%) | ' ' |
| `estcivil_adi` | 4 (0%) | ' ' |
| `im` | 2 (0%) | '58237927' · '98232748' |

_Sempre vazias:_ `isuf`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`
 _(+27)_

### `fabricante` — 876 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 876 (100%) | 1 · 2 · 3 |
| `nome` | 876 (100%) | 'PADRAO' · '.' · '2M' |
| `datahora_alteracao` | 876 (100%) | '2024-06-26 15:30:26' · '2024-08-30 14:46:16' |
| `ativo` | 876 (100%) | '1' |

### `receber` — 850 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 850 (100%) | 1 · 2 · 3 |
| `id_empresa` | 850 (100%) | 1 |
| `id_cliente` | 850 (100%) | 22 · 3 · 224 |
| `id_usuario` | 850 (100%) | 1 |
| `id_cobrador` | 850 (100%) | 1 |
| `id_vendedor` | 850 (100%) | 1 |
| `id_operador` | 850 (100%) | 1 |
| `id_pagamento` | 850 (100%) | 6 |
| `id_planocontas` | 850 (100%) | 29 |
| `id_contamovimento` | 850 (100%) | 1 |
| `id_convenio` | 850 (100%) | 1 |
| `tipo` | 850 (100%) | 'FD' |
| `status` | 850 (100%) | 'CA' |
| `documento` | 850 (100%) | '00' |
| `n_documento` | 850 (100%) | 'VE001742' · 'VE032520' · 'VE034673' |
| `lancamento` | 850 (100%) | '2006-11-01' · '2016-09-03' · '2016-11-07' |
| `emissao` | 850 (100%) | '2006-11-01 15:38:42' · '2016-09-03 15:38:42' · '2016-11-07 15:38:42' |
| `vencimento` | 850 (100%) | '2006-11-01' · '2016-09-03' · '2016-12-07' |
| `parcela` | 850 (100%) | '1/1' · '1/2' · '2/2' |
| `valor_original` | 850 (100%) | 15.0000 · 50.0000 · 198.0000 |
| `valor_rec` | 850 (100%) | 0.0000 |
| `juros_rec` | 850 (100%) | 0.0000 |
| `multa_rec` | 850 (100%) | 0.0000 |
| `retencao_rec` | 850 (100%) | 0.0000 |
| `valor_arec` | 850 (100%) | 0.0000 |
| `valor_desconto` | 850 (100%) | 0.0000 |
| `historico` | 850 (100%) | 'HELIO COSTA' · 'CLIENTE DIVERSOS' · 'CERAMICA CONFIANÃA' |
| `obs` | 850 (100%) | 'CLIENTE: HELIO COSTA\nFORMA: Avista\nMIGRACAO FQPSystem: 20 · 'CLIENTE: CLIENTE DIVERSOS\nFORMA: PromissÃ³ria\nMIGRACAO FQ · 'CLIENTE: CERAMICA CONFIANÃA\nFORMA: PromissÃ³ria\nMIGRACAO |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 183 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 183 (100%) | 1 · 2 · 3 |
| `id_empresa` | 183 (100%) | 1 |
| `id_estado` | 183 (100%) | 14 · 10 · 26 |
| `id_cidade` | 183 (100%) | 184 · 503 · 4507 |
| `tipo` | 183 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 183 (100%) | 'SEL' · 'Outros' |
| `nome` | 183 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'LUBNORTE' |
| `fone` | 183 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 183 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 183 (100%) | '1' |
| `obs` | 181 (99%) | 'TELEFONE-1 :\nTELEFONE-2 :\nFAX :\nCELULAR :\nCONTATO :\nMI |
| `endereco` | 11 (6%) | 'RUA:BASILIO SIMAO N 01' · 'AV:PROFESSOR ANTONIO OLIVIO RODRIGUES' · 'RUA:MAJOR BANDEIRA N 02' |
| `bairro` | 10 (5%) | 'SEM BAIRRO' · 'CENTRO' · 'JD INDEPENDENCIA' |
| `cnpj_cpf` | 7 (4%) | '00.000.000/0000-00' · '042.876.363-41' · '01.711.355/0001-51' |
| `razao_social` | 6 (3%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'IMPORT PARTS COM INP EEXP LTDA' |
| `email_site` | 1 (1%) | 'domingos_filho2012@hotmail.com' |
| `cep` | 1 (1%) | '89164096' |

_Sempre vazias:_ `id_planocontas`, `ie`, `numero`

### `categoria` — 61 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 61 (100%) | 1 · 2 · 3 |
| `nome` | 61 (100%) | 'PADRAO' · 'ABRACADEIRAS' · 'ACESSORIOS' |
| `comissao` | 61 (100%) | 0.0000 |
| `pode_gourmet` | 61 (100%) | 'SIM' |
| `datahora_alteracao` | 61 (100%) | '2024-06-26 15:30:26' · '2024-08-30 14:48:56' |
| `ativo` | 61 (100%) | 1 |

### `unidade` — 54 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54 (100%) | 1 · 2 · 3 |
| `descricao` | 54 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 54 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 54 (100%) | '2024-06-26 15:30:26' · '2024-08-30 14:37:05' |
| `ativo` | 54 (100%) | '1' |
| `nome` | 21 (39%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-06-26 15:30:26' |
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

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'MA' |
| `id_estado` | 2 (100%) | 14 · 10 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cest` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 15 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `icms_saida_aliquota` | 2 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 2 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 2 (100%) | 0.0000 |
| `pis_saida` | 2 (100%) | '07' |
| `pis_saida_aliquota` | 2 (100%) | 0.0000 |
| `cofins_saida` | 2 (100%) | '07' |
| `cofins_saida_aliquota` | 2 (100%) | 0.0000 |
| `ipi_cst` | 2 (100%) | '53' |
| `ipi_aliquota` | 2 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 2 (100%) | '999' |
| `preco_cmv` | 2 (100%) | 0.0000 |
| `datahora_alteracao` | 2 (100%) | '2024-06-26 15:30:26' · '2024-08-30 15:50:18' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |
| `icms_pode_desonerado` | 1 (50%) | 'NAO' |
| `icms_desonerado_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 1 (50%) | 0.0000 |
| `icms_st_aliquota` | 1 (50%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 1 (50%) | 0.0000 |
| `icms_isencao_aliquota` | 1 (50%) | 0.0000 |
| `icms_iva` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | 1 |

