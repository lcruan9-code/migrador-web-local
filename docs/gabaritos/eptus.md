# Gabarito — Eptus

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `eptus` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\EPTUS` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.510 |
| `produto` | 6.516 |
| `ajusteestoque` | 3.608 |
| `estoquesaldo` | 3.608 |
| `estoque` | 3.608 |
| `receber` | 1.663 |
| `cest` | 1.257 |
| `cliente` | 986 |
| `fabricante` | 319 |
| `categoria` | 182 |
| `subcategoria` | 120 |
| `unidade` | 54 |
| `fornecedor` | 54 |
| `cst` | 23 |
| `grupotributacao` | 2 |
| **TOTAL** | **32.510** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.510 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10510 (100%) | 1 · 2 · 3 |
| `codigo` | 10510 (100%) | '00000000' · '25041000' · '28539090' |
| `aliquota_nacional` | 10510 (100%) | 13.4500 · 16.1100 · 14.0800 |
| `aliquota_internacional` | 10510 (100%) | 15.4500 · 17.1600 · 22.9900 |
| `aliquota_estadual` | 10510 (100%) | 17.0000 · 3.0000 · 4.0000 |
| `aliquota_municipal` | 10510 (100%) | 0.0000 |
| `ativo` | 10510 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-04-20' |
| `vigenciafim` | 10509 (100%) | '2025-05-31' |
| `chave` | 10509 (100%) | '8AFAC7' |
| `versao` | 10509 (100%) | '25.1.E' |
| `descricao` | 10393 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '10' · '03' |

### `produto` — 6.516 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6516 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 6516 (100%) | '100000' · '100001' · '100002' |
| `nome` | 6516 (100%) | 'IND.BOSCH PERKINS GM FORD MWM 12V' · 'IND.BOSCH KB GRAND.SCANIA VOLVO CAT' · 'IND.BOSCH VALMET JD MF235 12V' |
| `id_grupotributacao` | 6516 (100%) | 2 |
| `id_categoria` | 6516 (100%) | 120 · 109 · 166 |
| `id_cfop` | 6516 (100%) | 289 |
| `id_cst` | 6516 (100%) | 15 |
| `id_ncm` | 6516 (100%) | 69 · 60 · 103 |
| `id_cest` | 6516 (100%) | 1 · 11 · 16 |
| `id_fabricante` | 6516 (100%) | 265 · 309 · 279 |
| `id_fornecedor` | 6516 (100%) | 1 |
| `id_unidade` | 6516 (100%) | 41 · 51 · 16 |
| `id_subcategoria` | 6516 (100%) | 57 · 45 · 102 |
| `id_empresa` | 6516 (100%) | 1 |
| `pode_desconto` | 6516 (100%) | 'S' |
| `pode_fracionado` | 6516 (100%) | 'N' |
| `pode_balanca` | 6516 (100%) | 'N' |
| `pode_lote` | 6516 (100%) | 'N' |
| `pode_comissao` | 6516 (100%) | 'S' |
| `pode_lerpeso` | 6516 (100%) | 'N' |
| `pode_atualizarncm` | 6516 (100%) | 'S' |
| `datahora_cadastro` | 6516 (100%) | '2025-05-23 15:30:06' |
| `datahora_alteracao` | 6516 (100%) | '2025-05-23 15:30:08' |
| `preco_compra` | 6516 (100%) | 132.5000 · 220.0000 · 147.5000 |
| `valor_compra` | 6516 (100%) | 132.5000 · 220.0000 · 147.5000 |
| `preco_custo` | 6516 (100%) | 132.5000 · 220.0000 · 147.5000 |
| `custo_medio` | 6516 (100%) | 0.0000 |
| `preco_venda` | 6516 (100%) | 100.0000 · 136.3640 · 126.9230 |
| `margem_ideal` | 6516 (100%) | 0.0000 |
| `margem_lucro` | 6516 (100%) | 0.0000 · 33.6367 · 21.2121 |
| `desconto_max` | 6516 (100%) | 0.0000 |
| `preco_venda2` | 6516 (100%) | 0.0000 |
| `margem_lucro2` | 6516 (100%) | 0.0000 |
| `qtd_minimapv2` | 6516 (100%) | 0.0000 |
| `desconto_max2` | 6516 (100%) | 0.0000 |
| `preco_venda3` | 6516 (100%) | 0.0000 |
| `margem_lucro3` | 6516 (100%) | 0.0000 |
| `qtd_minimapv3` | 6516 (100%) | 0.0000 |
| `desconto_max3` | 6516 (100%) | 0.0000 |
| `preco_venda4` | 6516 (100%) | 0.0000 |
| `margem_lucro4` | 6516 (100%) | 0.0000 |
| `qtd_minimapv4` | 6516 (100%) | 0.0000 |
| `desconto_max4` | 6516 (100%) | 0.0000 |
| `preco_antigo` | 6516 (100%) | 0.0000 |
| `valor_frete` | 6516 (100%) | 0.0000 |
| `ipi` | 6516 (100%) | 0.0000 |
| `preco_promocao` | 6516 (100%) | 0.0000 |
| `comissao` | 6516 (100%) | 0.0000 |
| `comissao_valor` | 6516 (100%) | 0.0000 |
| `fidelidade_pontos` | 6516 (100%) | 0.0000 |
| `estoque` | 6516 (100%) | 268.0000 · 218.0000 · 18.0000 |
| `estoque_minimo` | 6516 (100%) | 0.0000 |
| `estoque_max` | 6516 (100%) | 0.0000 |
| `estoque_tara` | 6516 (100%) | 0.0000 |
| `qtd_embalagem` | 6516 (100%) | 1.0000 |
| `peso_bruto` | 6516 (100%) | 0.0000 |
| `peso_liquido` | 6516 (100%) | 0.0000 |
| `tipo_produto` | 6516 (100%) | 'PRODUTO' |
| `ativo` | 6516 (100%) | '1' |
| `observacoes` | 6516 (100%) | '\nPRODUTO DE MIGRACAO: 2025-05-23 15:31:18' · '00165\n\nPRODUTO DE MIGRACAO: 2025-05-23 15:31:18' · '02196\n\nPRODUTO DE MIGRACAO: 2025-05-23 15:31:18' |
| `rms_med` | 6516 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 6516 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 6516 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 6516 (100%) | 0.0000 |
| `comb_valorpartida` | 6516 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 6516 (100%) | 0.0000 |
| `med_podeatualizar` | 6516 (100%) | 'S' |
| `med_precovendafpop` | 6516 (100%) | 0.0000 |
| `med_margemfpop` | 6516 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 6516 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 6516 (100%) | 0.0000 |
| `med_apresentacaofpop` | 6516 (100%) | 0.0000 |
| `trib_issaliqsaida` | 6516 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 6516 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 6516 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 6516 (100%) | 0.0000 |
| `trib_ipisaida` | 6516 (100%) | '53' |
| `trib_ipialiqsaida` | 6516 (100%) | 0.0000 |
| `trib_pissaida` | 6516 (100%) | '07' |
| `trib_pisaliqsaida` | 6516 (100%) | 0.0000 |
| `trib_cofinssaida` | 6516 (100%) | '07' |
| `trib_cofinsaliqsaida` | 6516 (100%) | 0.0000 |
| `trib_genero` | 6516 (100%) | '85' · '84' · '39' |
| `descricao` | 4667 (72%) | 'IND.BOSCH PERKINS GM FORD MWM 12V' · 'IND.BOSCH KB GRAND.SCANIA VOLVO CAT' · 'IND.BOSCH VALMET JD MF235 12V' |
| `codigo_barras` | 3940 (60%) | '2900000000018' · '2900000000032' · '2900000000049' |
| `referencia` | 23 (0%) | '6930252816743' · '6930252816750' · '6930252816767' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 3.608 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3608 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3608 (100%) | 1 |
| `id_localestoque` | 3608 (100%) | 1 |
| `id_produto` | 3608 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 3608 (100%) | 1 |
| `estoque_desejado` | 3608 (100%) | 268.0000 · 218.0000 · 18.0000 |
| `estoque_antigo` | 3608 (100%) | 0.0000 |
| `diferenca` | 3608 (100%) | 268.0000 · 218.0000 · 18.0000 |
| `data_hora` | 3608 (100%) | '2025-05-23 15:31:19' |
| `obs` | 3608 (100%) | 'MIGRACAO' |
| `status` | 3608 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.608 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3608 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3608 (100%) | 1 |
| `id_produto` | 3608 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 3608 (100%) | 1 |
| `quantidade` | 3608 (100%) | 268.0000 · 218.0000 · 18.0000 |
| `datahora_alteracao` | 3608 (100%) | '2025-05-23 15:31:19' |

### `estoque` — 3.608 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3608 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3608 (100%) | 1 |
| `id_localestoque` | 3608 (100%) | 1 |
| `id_controle` | 3608 (100%) | 1 · 2 · 3 |
| `id_produto` | 3608 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 3608 (100%) | 268.0000 · 218.0000 · 18.0000 |
| `data_hora` | 3608 (100%) | '2025-05-23 15:31:19' |
| `operacao` | 3608 (100%) | 'E' |
| `tipo` | 3608 (100%) | 'AE' |
| `descricao_tipo` | 3608 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3608 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `receber` — 1.663 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1663 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1663 (100%) | 1 |
| `id_cliente` | 1663 (100%) | 22 · 213 · 261 |
| `id_usuario` | 1663 (100%) | 1 |
| `id_cobrador` | 1663 (100%) | 1 |
| `id_vendedor` | 1663 (100%) | 1 |
| `id_operador` | 1663 (100%) | 1 |
| `id_pagamento` | 1663 (100%) | 6 |
| `id_planocontas` | 1663 (100%) | 29 |
| `id_contamovimento` | 1663 (100%) | 1 |
| `id_convenio` | 1663 (100%) | 1 |
| `tipo` | 1663 (100%) | 'FD' |
| `status` | 1663 (100%) | 'CA' |
| `documento` | 1663 (100%) | '00' |
| `n_documento` | 1663 (100%) | '10108' · '13' · '7889' |
| `lancamento` | 1663 (100%) | '2025-03-05' · '2024-02-22' · '2024-03-13' |
| `emissao` | 1663 (100%) | '2025-03-05 15:39:24' · '2024-02-22 15:39:24' · '2024-03-13 15:39:24' |
| `vencimento` | 1663 (100%) | '2025-05-28' · '2025-04-02' · '2024-06-13' |
| `parcela` | 1663 (100%) | '1/1' |
| `valor_original` | 1663 (100%) | 930.2100 · 442.5700 · 95.0000 |
| `valor_rec` | 1663 (100%) | 0.0000 |
| `juros_rec` | 1663 (100%) | 0.0000 |
| `multa_rec` | 1663 (100%) | 0.0000 |
| `retencao_rec` | 1663 (100%) | 0.0000 |
| `valor_arec` | 1663 (100%) | 0.0000 |
| `valor_desconto` | 1663 (100%) | 0.0000 |
| `historico` | 1663 (100%) | 'Doc. nÂº 10108/3' · 'Doc. nÂº 13/1' · 'Doc. nÂº 7889/4' |
| `obs` | 1663 (100%) | 'MIGRACAO EPTUS: 2025-05-23 15:39:24' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.257 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1257 (100%) | 1 · 2 · 3 |
| `cest` | 1257 (100%) | '0000000' · '0100200' · '0100700' |
| `ncm` | 1257 (100%) | '00000000' · '3917' · '40169300' |
| `descricao` | 1256 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Juntas, gaxetas e outros elementos com funaao semelhante de |

### `cliente` — 986 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 986 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 986 (100%) | '9' · '1' |
| `nome` | 986 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'PARENTE AUTO ELETRICA' |
| `limite_credito` | 986 (100%) | 0.0000 |
| `ativo` | 986 (100%) | '1' |
| `tipo` | 986 (100%) | 'F' · 'J' |
| `id_pais` | 986 (100%) | 34 |
| `id_estado` | 986 (100%) | 22 · 13 · 24 |
| `id_cidade` | 986 (100%) | 51 · 5217 · 5199 |
| `id_estado2` | 986 (100%) | 22 · 13 · 24 |
| `id_cidade2` | 986 (100%) | 51 · 5217 · 5199 |
| `id_empresa` | 986 (100%) | 1 |
| `renda_emp` | 986 (100%) | 0.0000 |
| `renda_conj` | 986 (100%) | 0.0000 |
| `data_cadastro` | 986 (100%) | '2019-09-25' · '2025-05-23' |
| `datahora_alteracao` | 986 (100%) | '2024-12-09 15:45:21' · '2025-05-23 15:30:05' |
| `poupanca` | 986 (100%) | 0.0000 |
| `pode_aprazo` | 986 (100%) | 'S' |
| `pode_cartacobranca` | 986 (100%) | 'S' |
| `tabela_preco` | 986 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 986 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 986 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 986 (100%) | '   .   .   -  ' |
| `avalista_fone` | 986 (100%) | '(  )    -    ' |
| `avalista_renda` | 986 (100%) | 0.0000 |
| `razao_social` | 984 (100%) | 'PARENTE AUTO ELETRICA LTDA' · 'ARAUJO DISTRIBUIDORA DE AUTO PECAS LTDA' · 'I. I. CARNEIRO' |
| `obs` | 984 (100%) | 'TELEFONE: (66)35441-157\nTELEFONE 2: \nFAX: ' · 'TELEFONE: (65)33825-500\nTELEFONE 2: \nFAX: ' · 'TELEFONE: (65)96114-5756\nTELEFONE 2: \nFAX: ' |
| `numero_cartao` | 984 (100%) | '3' · '4' · '5' |
| `numero` | 960 (97%) | 'SN' · '3199' · '1495NW' |
| `cpf_cnpj` | 905 (92%) | '00000000000' · '07108907000118' · '37484870000193' |
| `endereco` | 891 (90%) | 'AV NOEMIA TONELLO DALMOLIN' · 'AV OLACYR FRANCISCO DE MORAES' · 'AV XAVANTES' |
| `bairro` | 889 (90%) | 'MONT SERRAT' · 'SETOR INDUSTRIA' · 'MARACANA' |
| `cep` | 882 (89%) | '78891123' · '78360000' · '78390000' |
| `telefone` | 800 (81%) | '(66)93544-1157' · '(65)93382-5500' · '(65)96114-5756' |
| `ie` | 707 (72%) | '132859203' · '13.143.153 6' · '130365688' |
| `tel_comercial` | 158 (16%) | '(14)93284-6930' · '(65)93266-1741' · '(65)03259-4102' |
| `rg` | 21 (2%) | '139298070' · '139295305' · 'ISENTO' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `fabricante` — 319 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 319 (100%) | 1 · 2 · 3 |
| `nome` | 319 (100%) | 'PADRAO' · 'HERBAMED LABORATÃRIO FARMACEUTICO' · 'DERMACHEM PROLINK IND. QUIMICA LTDA' |
| `datahora_alteracao` | 319 (100%) | '2024-12-09 15:45:21' · '2025-05-23 10:28:14' · '2025-05-23 14:41:04' |
| `ativo` | 319 (100%) | '1' |

### `categoria` — 182 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 182 (100%) | 1 · 2 · 3 |
| `nome` | 182 (100%) | 'PADRAO' · 'ALIMENTOS' · 'APARELHO DIGITAL' |
| `comissao` | 182 (100%) | 0.0000 |
| `pode_gourmet` | 182 (100%) | 'SIM' |
| `datahora_alteracao` | 182 (100%) | '2024-12-09 15:45:21' · '2025-05-23 10:24:00' · '2025-05-23 14:50:14' |
| `ativo` | 182 (100%) | 1 |

### `subcategoria` — 120 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 120 (100%) | 1 · 2 · 3 |
| `id_categoria` | 120 (100%) | 1 |
| `nome` | 120 (100%) | 'PADRAO' · 'WAR PECAS MIUDAS' · 'ABRACADEIRA' |
| `datahora_alteracao` | 120 (100%) | '2024-12-09 15:45:21' · '2025-05-23 14:53:09' |
| `ativo` | 120 (100%) | 1 |

### `unidade` — 54 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54 (100%) | 1 · 2 · 3 |
| `descricao` | 54 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 54 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 54 (100%) | '2024-12-09 15:45:21' · '2025-05-23 10:27:32' · '2025-05-23 14:43:29' |
| `ativo` | 54 (100%) | '1' |
| `nome` | 21 (39%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 54 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54 (100%) | 1 · 2 · 3 |
| `id_empresa` | 54 (100%) | 1 |
| `id_estado` | 54 (100%) | 14 · 25 · 21 |
| `id_cidade` | 54 (100%) | 184 · 1810 · 1813 |
| `tipo` | 54 (100%) | 'J' |
| `tipo_fornecedor` | 54 (100%) | 'SEL' · 'Outros' |
| `nome` | 54 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PLANETA NATURAL' |
| `razao_social` | 54 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PLANETA NATURAL EIRELI' |
| `cnpj_cpf` | 54 (100%) | '00.000.000/0000-00' · '03.427.129/0002-50' · '03.807.939/0001-50' |
| `fone` | 54 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 54 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 54 (100%) | '1' |
| `obs` | 52 (96%) | 'FONE: \nFAX: \nCONTATO: \nMIGRACAO LINX: 2025-05-23 10:31:3 |
| `bairro` | 40 (74%) | 'SEM BAIRRO' · 'INACIO BARBOSA' · 'JABOTIANA' |
| `ie` | 39 (72%) | '271249218' · '271009764' · '271227117' |
| `endereco` | 39 (72%) | 'AVENIDA DO GARI' · 'RUA PAULO HENRIQUE MACHADO PIMENTEL' · 'TRAVESSA J (D I A)' |
| `cep` | 36 (67%) | '49041159' · '49040740' · '49041166' |
| `numero` | 33 (61%) | '66' · '1' · '95' |
| `email_site` | 1 (2%) | 'ROBERTO_BIOLIFE@HOTMAIL.COM' |

_Sempre vazias:_ `id_planocontas`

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

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|Â  CST 102Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 07 * 07Â  /Â |
| `uf` | 2 (100%) | 'PA' · 'MT' |
| `id_estado` | 2 (100%) | 14 · 13 |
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
| `icms_pode_desonerado` | 2 (100%) | 'NAO' |
| `pis_saida` | 2 (100%) | '07' |
| `pis_saida_aliquota` | 2 (100%) | 0.0000 |
| `cofins_saida` | 2 (100%) | '07' |
| `cofins_saida_aliquota` | 2 (100%) | 0.0000 |
| `ipi_cst` | 2 (100%) | '53' |
| `ipi_aliquota` | 2 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 2 (100%) | '999' |
| `preco_cmv` | 2 (100%) | 0.0000 |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-05-23 15:31:55' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |
| `icms_desonerado_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 1 (50%) | 0.0000 |
| `icms_st_aliquota` | 1 (50%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 1 (50%) | 0.0000 |
| `icms_isencao_aliquota` | 1 (50%) | 0.0000 |
| `icms_iva` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

