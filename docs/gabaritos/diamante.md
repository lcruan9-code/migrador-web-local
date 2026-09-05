# Gabarito — Diamante

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `diamante` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DIAMANTE` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 14.675 |
| `ncm` | 10.461 |
| `cest` | 1.265 |
| `ajusteestoque` | 474 |
| `estoquesaldo` | 474 |
| `estoque` | 474 |
| `cliente` | 377 |
| `fornecedor` | 280 |
| `subcategoria` | 179 |
| `pagar` | 93 |
| `receber` | 52 |
| `categoria` | 46 |
| `unidade` | 40 |
| `cst` | 23 |
| `pagamento` | 15 |
| `grupotributacao` | 13 |
| **TOTAL** | **28.941** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 14.675 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14675 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 14675 (100%) | '1' · '2' · '3' |
| `nome` | 14675 (100%) | 'COND MONANGE CRESCIMENTO 325ML +' · 'COND MONANGE DETOX 325ML +' · 'DES MONANGE AERO DETOX FRESH 150ML +' |
| `id_grupotributacao` | 14675 (100%) | 3 · 9 · 2 |
| `id_categoria` | 14675 (100%) | 24 · 13 · 1 |
| `id_cfop` | 14675 (100%) | 289 · 355 |
| `id_cst` | 14675 (100%) | 15 · 21 · 20 |
| `id_ncm` | 14675 (100%) | 71 · 95 · 63 |
| `id_cest` | 14675 (100%) | 1 · 9 · 6 |
| `id_fabricante` | 14675 (100%) | 1 |
| `id_fornecedor` | 14675 (100%) | 90 · 67 · 3 |
| `id_unidade` | 14675 (100%) | 1 · 9 · 16 |
| `id_subcategoria` | 14675 (100%) | 1 · 69 · 31 |
| `id_empresa` | 14675 (100%) | 1 |
| `pode_desconto` | 14675 (100%) | 'S' |
| `pode_fracionado` | 14675 (100%) | 'N' · 'S' |
| `pode_balanca` | 14675 (100%) | 'N' · 'S' |
| `pode_lote` | 14675 (100%) | 'N' |
| `pode_comissao` | 14675 (100%) | 'S' |
| `pode_lerpeso` | 14675 (100%) | 'N' |
| `pode_atualizarncm` | 14675 (100%) | 'S' |
| `datahora_cadastro` | 14675 (100%) | '2021-12-27 18:20:00' · '2021-12-28 14:58:00' · '2021-12-28 14:59:00' |
| `datahora_alteracao` | 14675 (100%) | '2024-07-11 10:39:19' · '2024-07-11 10:47:38' |
| `preco_compra` | 14675 (100%) | 6.6000 · 7.1800 · 0.0000 |
| `valor_compra` | 14675 (100%) | 6.6000 · 7.1800 · 0.0000 |
| `preco_custo` | 14675 (100%) | 6.6000 · 7.1800 · 0.0000 |
| `custo_medio` | 14675 (100%) | 6.0200 · 7.1800 · 0.0000 |
| `preco_venda` | 14675 (100%) | 9.7500 · 9.4900 · 14.7500 |
| `margem_ideal` | 14675 (100%) | 0.0000 |
| `margem_lucro` | 14675 (100%) | 47.7300 · 32.1700 · 0.0000 |
| `desconto_max` | 14675 (100%) | 0.0000 |
| `preco_venda2` | 14675 (100%) | 10.7300 · 10.4400 · 16.2250 |
| `margem_lucro2` | 14675 (100%) | 62.5800 · 45.4000 · 0.0000 |
| `qtd_minimapv2` | 14675 (100%) | 0.0000 · 10.0000 · 5.0000 |
| `desconto_max2` | 14675 (100%) | 0.0000 |
| `preco_venda3` | 14675 (100%) | 11.7000 · 11.3900 · 17.7000 |
| `margem_lucro3` | 14675 (100%) | 77.2700 · 58.6400 · 0.0000 |
| `qtd_minimapv3` | 14675 (100%) | 0.0000 |
| `desconto_max3` | 14675 (100%) | 0.0000 |
| `preco_venda4` | 14675 (100%) | 12.6800 · 12.3400 · 19.1750 |
| `margem_lucro4` | 14675 (100%) | 92.1200 · 71.8700 · 0.0000 |
| `qtd_minimapv4` | 14675 (100%) | 0.0000 |
| `desconto_max4` | 14675 (100%) | 0.0000 |
| `preco_antigo` | 14675 (100%) | 0.0000 |
| `valor_frete` | 14675 (100%) | 0.0000 |
| `ipi` | 14675 (100%) | 0.0000 |
| `preco_promocao` | 14675 (100%) | 0.0000 · 8.4900 · 1.9900 |
| `comissao` | 14675 (100%) | 0.0000 |
| `comissao_valor` | 14675 (100%) | 0.0000 |
| `fidelidade_pontos` | 14675 (100%) | 0.0000 |
| `estoque` | 14675 (100%) | 0.0000 · 16.0000 · 5.0000 |
| `estoque_minimo` | 14675 (100%) | 0.0000 · 1.0000 · 24.0000 |
| `estoque_max` | 14675 (100%) | 0.0000 |
| `estoque_tara` | 14675 (100%) | 0.0000 |
| `qtd_embalagem` | 14675 (100%) | 1.0000 · 20.0000 · 10.0000 |
| `peso_bruto` | 14675 (100%) | 0.0000 |
| `peso_liquido` | 14675 (100%) | 0.0000 |
| `tipo_produto` | 14675 (100%) | 'PRODUTO' |
| `observacoes` | 14675 (100%) | '\nPRODUTO DE MIGRACAO: 2024-07-11 10:41:18' · '\n\n\nPRODUTO DE MIGRACAO: 2024-07-11 10:41:18' |
| `rms_med` | 14675 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 14675 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 14675 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 14675 (100%) | 0.0000 |
| `comb_valorpartida` | 14675 (100%) | 0.0000 |
| `med_podeatualizar` | 14675 (100%) | 'S' |
| `med_precovendafpop` | 14675 (100%) | 0.0000 |
| `med_margemfpop` | 14675 (100%) | 0.0000 |
| `med_apresentacaofpop` | 14675 (100%) | 0.0000 |
| `trib_issaliqsaida` | 14675 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 14675 (100%) | 19.0000 · 18.0000 · 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 14675 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 14675 (100%) | 0.0000 |
| `trib_ipisaida` | 14675 (100%) | '53' |
| `trib_ipialiqsaida` | 14675 (100%) | 0.0000 |
| `trib_pissaida` | 14675 (100%) | '06' · '04' · '07' |
| `trib_pisaliqsaida` | 14675 (100%) | 0.0000 · 3.5000 |
| `trib_cofinssaida` | 14675 (100%) | '06' · '04' · '07' |
| `trib_cofinsaliqsaida` | 14675 (100%) | 0.0000 · 16.6500 |
| `trib_genero` | 14674 (100%) | '19' · '21' · '34' |
| `codigo_barras` | 14047 (96%) | '07896235353447' · '07896235353454' · '07896235353904' |
| `ativo` | 4183 (29%) | '1' |
| `referencia` | 1859 (13%) | '00000000002132' · '00000000000089' · '00000000000202' |
| `id_unidadeatacado2` | 40 (0%) | 1 · 9 · 5 |
| `data_promocaoinicial` | 25 (0%) | '2024-07-06' |
| `data_promocaofinal` | 25 (0%) | '2024-07-07' |
| `comb_cprodanp` | 1 (0%) | '130201002' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `med_precovendafpopbolsafamilia` | 1 (0%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 1 (0%) | 0.0000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.461 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10461 (100%) | 1 · 2 · 3 |
| `codigo` | 10461 (100%) | '00000000' · '02012010' · '02012020' |
| `aliquota_nacional` | 10461 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10461 (100%) | 6.2000 · 18.0500 · 0.0000 |
| `aliquota_estadual` | 10461 (100%) | 0.0000 · 19.0000 · 12.0000 |
| `aliquota_municipal` | 10461 (100%) | 0.0000 |
| `ativo` | 10461 (100%) | '1' |
| `vigenciainicio` | 10458 (100%) | '2024-05-20' |
| `vigenciafim` | 10458 (100%) | '2024-06-30' |
| `chave` | 10458 (100%) | '691A69' |
| `versao` | 10458 (100%) | '24.1.E' |
| `descricao` | 10196 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `cest` — 1.265 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1265 (100%) | 1 · 2 · 3 |
| `cest` | 1265 (100%) | '0000000' · '0200100' · '0301001' |
| `ncm` | 1265 (100%) | '00000000' · '2205' · '21069010' |
| `descricao` | 1264 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Xarope ou extrato concentrado destinados ao preparo de refr |

### `ajusteestoque` — 474 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 474 (100%) | 1 · 2 · 3 |
| `id_empresa` | 474 (100%) | 1 |
| `id_localestoque` | 474 (100%) | 1 |
| `id_produto` | 474 (100%) | 100059 · 100088 · 100101 |
| `id_usuario` | 474 (100%) | 1 |
| `estoque_desejado` | 474 (100%) | 16.0000 · 5.0000 · 6.0000 |
| `estoque_antigo` | 474 (100%) | 0.0000 |
| `diferenca` | 474 (100%) | 16.0000 · 5.0000 · 6.0000 |
| `data_hora` | 474 (100%) | '2024-07-11 10:41:21' |
| `obs` | 474 (100%) | 'MIGRACAO' |
| `status` | 474 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 474 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 474 (100%) | 1 · 2 · 3 |
| `id_empresa` | 474 (100%) | 1 |
| `id_produto` | 474 (100%) | 100059 · 100088 · 100101 |
| `id_localestoque` | 474 (100%) | 1 |
| `quantidade` | 474 (100%) | 16.0000 · 5.0000 · 6.0000 |
| `datahora_alteracao` | 474 (100%) | '2024-07-11 10:41:21' |

### `estoque` — 474 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 474 (100%) | 1 · 2 · 3 |
| `id_empresa` | 474 (100%) | 1 |
| `id_localestoque` | 474 (100%) | 1 |
| `id_controle` | 474 (100%) | 1 · 2 · 3 |
| `id_produto` | 474 (100%) | 100059 · 100088 · 100101 |
| `quantidade` | 474 (100%) | 16.0000 · 5.0000 · 6.0000 |
| `data_hora` | 474 (100%) | '2024-07-11 10:41:21' |
| `operacao` | 474 (100%) | 'E' |
| `tipo` | 474 (100%) | 'AE' |
| `descricao_tipo` | 474 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 474 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 377 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 377 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 377 (100%) | '9' · '1' |
| `nome` | 377 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'DIVERSOS1' |
| `limite_credito` | 377 (100%) | 0.0000 |
| `tipo` | 377 (100%) | 'F' · 'J' |
| `id_pais` | 377 (100%) | 34 |
| `id_estado` | 377 (100%) | 22 · 5 · 8 |
| `id_cidade` | 377 (100%) | 51 · 2095 · 2066 |
| `id_estado2` | 377 (100%) | 22 · 5 · 8 |
| `id_cidade2` | 377 (100%) | 51 · 2095 · 2066 |
| `id_empresa` | 377 (100%) | 1 |
| `renda_emp` | 377 (100%) | 0.0000 |
| `renda_conj` | 377 (100%) | 0.0000 |
| `data_cadastro` | 377 (100%) | '2019-09-25' · '2024-07-11' · '2021-12-27' |
| `datahora_alteracao` | 377 (100%) | '2024-06-26 15:30:26' · '2024-07-11 10:10:33' · '2024-07-11 10:23:24' |
| `poupanca` | 377 (100%) | 0.0000 |
| `pode_aprazo` | 377 (100%) | 'S' |
| `pode_cartacobranca` | 377 (100%) | 'S' |
| `tabela_preco` | 377 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 377 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 377 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 377 (100%) | 0.0000 |
| `avalista_cpf` | 375 (99%) | '   .   .   -  ' |
| `avalista_fone` | 375 (99%) | '(  )    -    ' |
| `razao_social` | 375 (99%) | 'DIVERSOS1' · 'FERNANDO DE AMORIM' · 'LUIZ FILIPE' |
| `cep` | 375 (99%) | '45211086' · '45209098' · '45200590' |
| `bairro` | 375 (99%) | 'TESTE 1' · 'TROPICAL' · 'JOAQUIM ROMAO' |
| `obs` | 375 (99%) | 'FONE-1: \nFONE-2: \nCEL: \nCONTATO: \nOBS: Teste1' · 'FONE-1: \nFONE-2: \nCEL: \nCONTATO: \nOBS: ' · 'FONE-1: \nFONE-2: \nCEL: (73) 988449802\nCONTATO: \nOBS: ' |
| `numero_cartao` | 374 (99%) | '1' · '2' · '3' |
| `endereco` | 373 (99%) | 'TESTE 1' · 'AVENIDA RADIAL' · 'RUA NILO PECANHA' |
| `cpf_cnpj` | 371 (98%) | '00000000000' · '09330567533' · '10379143500' |
| `numero` | 361 (96%) | 'SN' · '000' · '100' |
| `ativo` | 276 (73%) | '1' |
| `ie` | 133 (35%) | '080086365' · '079492571' · '63484332' |
| `referencia` | 27 (7%) | 'CASA' · '0000001' · 'PRACA ARTUR PEREIRA' |
| `email_adi` | 18 (5%) | 'jaymeberrau69@hotmail.com' · 'carlosbarros_77@hotmail.com' · 'hnep@hnep.com' |
| `sexo_adi` | 4 (1%) | ' ' |
| `estcivil_adi` | 4 (1%) | ' ' |
| `pai_adi` | 1 (0%) | 'FERNANDO SAO JOSE AMORI ' |
| `mae_adi` | 1 (0%) | 'GERONICE SANTOS DE JESUS' |
| `nascimento_adi` | 1 (0%) | '2001-01-09' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+29)_

### `fornecedor` — 280 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 280 (100%) | 1 · 2 · 3 |
| `id_empresa` | 280 (100%) | 1 |
| `id_estado` | 280 (100%) | 14 · 5 · 8 |
| `id_cidade` | 280 (100%) | 184 · 2095 · 3108 |
| `tipo` | 280 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 280 (100%) | 'SEL' · 'Outros' |
| `nome` | 280 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DIVERSOS1' |
| `bairro` | 280 (100%) | 'SEM BAIRRO' · 'TESTE 1' · 'HONORIO FRAGA' |
| `fone` | 280 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 280 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 280 (100%) | '1' |
| `cnpj_cpf` | 278 (99%) | '00.000.000/0000-00' · '27.497.684/0001-35' · '10.586.109/0001-06' |
| `cep` | 278 (99%) | '45211086' · '29704424' · '45345000' |
| `obs` | 278 (99%) | 'FONE-1: \nFONE-2: \nCEL: \nCONTATO: \nOBS: Teste1' · 'FONE-1: \nFONE-2: \nCEL: \nCONTATO: \nOBS: ' · 'FONE-1: \nFONE-2: \nCEL: 73999264963\nCONTATO: \nOBS: ' |
| `endereco` | 276 (99%) | 'TESTE 1' · 'RUA FIORAVANTE ROSSI' · 'RUA ANTONIO SANTANA,S/N' |
| `numero` | 262 (94%) | '000' · '4000' · '*' |
| `razao_social` | 239 (85%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FRISA FRIGORIFICO RIO DOCE S/A' |
| `ie` | 133 (48%) | '080086365' · '079492571' · '63484332' |
| `email_site` | 16 (6%) | 'jaymeberrau69@hotmail.com' · 'carlosbarros_77@hotmail.com' · 'hnep@hnep.com' |

_Sempre vazias:_ `id_planocontas`

### `subcategoria` — 179 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 179 (100%) | 1 · 2 · 3 |
| `id_categoria` | 179 (100%) | 1 |
| `nome` | 179 (100%) | 'PADRAO' · 'AGUA MINERAL' · 'ABS' |
| `datahora_alteracao` | 179 (100%) | '2024-06-26 15:30:26' · '2024-07-10 18:01:00' |
| `ativo` | 179 (100%) | 1 |

### `pagar` — 93 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 93 (100%) | 1 · 2 · 3 |
| `id_usuario` | 93 (100%) | 1 |
| `id_empresa` | 93 (100%) | 1 |
| `id_pagamento` | 93 (100%) | 46 |
| `id_planocontas` | 93 (100%) | 108 |
| `id_fornecedor` | 93 (100%) | 202 · 74 · 128 |
| `id_contamovimento` | 93 (100%) | 1 |
| `tipo` | 93 (100%) | 'FP' |
| `status` | 93 (100%) | 'CA' |
| `documento` | 93 (100%) | '00' |
| `lancamento` | 93 (100%) | '2024-03-27' · '2024-05-18' · '2024-05-28' |
| `emissao` | 93 (100%) | '2024-03-25 10:07:46' · '2024-05-16 10:07:46' · '2024-05-24 10:07:46' |
| `vencimento` | 93 (100%) | '2024-07-13' · '2024-08-12' · '2024-07-01' |
| `parcela` | 93 (100%) | '1/1' |
| `valor_original` | 93 (100%) | 912.9000 · 912.8800 · 396.6000 |
| `valor` | 93 (100%) | 912.9000 · 912.8800 · 396.6000 |
| `valor_desc` | 93 (100%) | 0.0000 |
| `valor_pag` | 93 (100%) | 0.0000 |
| `juros_pag` | 93 (100%) | 0.0000 |
| `multa_pag` | 93 (100%) | 0.0000 |
| `multa` | 93 (100%) | 0.0000 |
| `juros` | 93 (100%) | 0.0000 |
| `historico` | 93 (100%) | 'Migracao: 2024-07-11' |
| `valor_arec` | 93 (100%) | 0.0000 |
| `obs` | 93 (100%) | 'OBS: Fatura gerada para a compra NF: 1181430 - BARTOFIL FEI · 'OBS: Fatura gerada para a compra NF: 36920 - MOINHO PAQUETA |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `receber` — 52 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 52 (100%) | 1 · 2 · 3 |
| `id_empresa` | 52 (100%) | 1 |
| `id_cliente` | 52 (100%) | 126 · 367 · 315 |
| `id_usuario` | 52 (100%) | 1 |
| `id_cobrador` | 52 (100%) | 1 |
| `id_vendedor` | 52 (100%) | 1 |
| `id_operador` | 52 (100%) | 1 |
| `id_pagamento` | 52 (100%) | 6 |
| `id_planocontas` | 52 (100%) | 28 |
| `id_contamovimento` | 52 (100%) | 1 |
| `tipo` | 52 (100%) | 'FD' |
| `status` | 52 (100%) | 'CA' |
| `documento` | 52 (100%) | '00' |
| `n_documento` | 52 (100%) | '33751/1' · '12386/1' · '33802/1' |
| `lancamento` | 52 (100%) | '2024-06-12' · '2024-06-14' · '2024-06-15' |
| `emissao` | 52 (100%) | '2024-06-12 10:02:19' · '2024-06-14 10:02:19' · '2024-06-15 10:02:19' |
| `vencimento` | 52 (100%) | '2024-07-12' · '2024-07-14' · '2024-07-15' |
| `parcela` | 52 (100%) | '1/1' |
| `valor_original` | 52 (100%) | 47.7700 · 115.8400 · 95.0000 |
| `valor_rec` | 52 (100%) | 0.0000 |
| `juros_rec` | 52 (100%) | 0.0000 |
| `multa_rec` | 52 (100%) | 0.0000 |
| `retencao_rec` | 52 (100%) | 0.0000 |
| `valor_arec` | 52 (100%) | 0.0000 |
| `valor_desconto` | 52 (100%) | 0.0000 |
| `historico` | 52 (100%) | 'Migracao: 2024-07-11' |
| `obs` | 52 (100%) | 'OBS: Fatura gerada para a venda NF: 33751 - Serie: 200 - Mo · 'OBS: Fatura gerada para a venda NF: 12386 - Serie: 1 - Mod: · 'OBS: Fatura gerada para a venda NF: 33802 - Serie: 200 - Mo |

_Sempre vazias:_ `id_convenio`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `categoria` — 46 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 46 (100%) | 1 · 2 · 3 |
| `nome` | 46 (100%) | 'PADRAO' · 'ACOUGUE' · 'BEBIDAS' |
| `comissao` | 46 (100%) | 0.0000 |
| `pode_gourmet` | 46 (100%) | 'SIM' |
| `datahora_alteracao` | 46 (100%) | '2024-06-26 15:30:26' · '2024-07-10 17:10:14' |
| `ativo` | 46 (100%) | 1 |

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 40 (100%) | '2024-06-26 15:30:26' · '2024-07-10 17:17:09' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 25 (62%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `grupotributacao` — 13 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13 (100%) | 1 · 2 · 3 |
| `nome` | 13 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 06 * 06  /  ORIGE |
| `uf` | 13 (100%) | 'PA' · 'BA' |
| `id_estado` | 13 (100%) | 14 · 5 |
| `id_ncm` | 13 (100%) | 1 |
| `id_cest` | 13 (100%) | 1 |
| `id_cst` | 13 (100%) | 14 · 15 · 20 |
| `id_cfop` | 13 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 13 (100%) | 414 |
| `id_cfop_devolucao` | 13 (100%) | 23 |
| `id_cfop_transferencia` | 13 (100%) | 311 |
| `ncm` | 13 (100%) | '00000000' |
| `icms_saida_aliquota` | 13 (100%) | 0.0000 · 19.0000 · 18.0000 |
| `icms_saida_aliquota_red_base_calc` | 13 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 13 (100%) | 0.0000 |
| `pis_saida` | 13 (100%) | '07' · '04' · '06' |
| `pis_saida_aliquota` | 13 (100%) | 0.0000 |
| `cofins_saida` | 13 (100%) | '07' · '04' · '06' |
| `cofins_saida_aliquota` | 13 (100%) | 0.0000 |
| `ipi_cst` | 13 (100%) | '53' |
| `ipi_aliquota` | 13 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 13 (100%) | '999' |
| `preco_cmv` | 13 (100%) | 0.0000 |
| `datahora_alteracao` | 13 (100%) | '2024-06-26 15:30:26' · '2024-07-11 10:35:51' |
| `ativo` | 13 (100%) | '1' |
| `genero` | 12 (92%) | '00' |
| `icms_observacao_fiscal` | 12 (92%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 12 (92%) | 0.0000 |
| `icms_pode_desonerado` | 12 (92%) | 'NAO' |
| `icms_desonerado_aliquota` | 12 (92%) | 0.0000 |
| `icms_efetivo_aliquota` | 12 (92%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 12 (92%) | 0.0000 |
| `icms_st_aliquota` | 12 (92%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 12 (92%) | 0.0000 |
| `icms_isencao_aliquota` | 12 (92%) | 0.0000 |
| `icms_iva` | 12 (92%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

