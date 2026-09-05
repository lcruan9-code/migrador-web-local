# Gabarito — ECO Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `ecosistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ECO SISTEMAS` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS BANCO.txt` |
| Script de mapeamento | `2- NOVO SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.594 |
| `receber` | 8.817 |
| `cliente` | 1.794 |
| `produto` | 1.474 |
| `cest` | 1.250 |
| `fabricante` | 133 |
| `subcategoria` | 117 |
| `unidade` | 47 |
| `cst` | 23 |
| `pagamento` | 15 |
| `categoria` | 14 |
| `fornecedor` | 2 |
| `grupotributacao` | 2 |
| **TOTAL** | **24.282** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.594 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10594 (100%) | 1 · 2 · 3 |
| `codigo` | 10594 (100%) | '00000000' · '01012900' · '01013000' |
| `aliquota_nacional` | 10594 (100%) | 4.2000 · 13.4500 · 14.7900 |
| `aliquota_internacional` | 10594 (100%) | 6.2000 · 16.2300 · 16.9800 |
| `aliquota_estadual` | 10594 (100%) | 0.0000 · 17.0000 · 8.8000 |
| `aliquota_municipal` | 10594 (100%) | 0.0000 |
| `ativo` | 10594 (100%) | '1' |
| `vigenciainicio` | 10593 (100%) | '2024-09-20' |
| `vigenciafim` | 10593 (100%) | '2024-10-31' |
| `chave` | 10593 (100%) | 'AB35A7' |
| `versao` | 10593 (100%) | '24.2.C' |
| `descricao` | 10547 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'BOVINOS REPRODUTORES,DE RACA PURA,PRENHE OU COM CRIA AO PE' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `receber` — 8.817 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8817 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8817 (100%) | 1 |
| `id_cliente` | 8817 (100%) | 3 · 16 · 18 |
| `id_usuario` | 8817 (100%) | 1 |
| `id_cobrador` | 8817 (100%) | 1 |
| `id_vendedor` | 8817 (100%) | 1 |
| `id_operador` | 8817 (100%) | 1 |
| `id_pagamento` | 8817 (100%) | 6 |
| `id_planocontas` | 8817 (100%) | 28 |
| `id_contamovimento` | 8817 (100%) | 1 |
| `tipo` | 8817 (100%) | 'FD' |
| `status` | 8817 (100%) | 'CA' |
| `documento` | 8817 (100%) | '6' · '8' · '10' |
| `lancamento` | 8817 (100%) | '2022-08-13' · '2022-08-17' · '2022-08-15' |
| `emissao` | 8817 (100%) | '2022-08-13 11:45:42' · '2022-08-13 12:10:56' · '2022-08-13 12:24:25' |
| `vencimento` | 8817 (100%) | '2022-09-13' · '2022-10-13' · '2022-11-13' |
| `parcela` | 8817 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 8817 (100%) | 100.0000 · 83.3400 · 83.3300 |
| `valor_rec` | 8817 (100%) | 0.0000 |
| `juros_rec` | 8817 (100%) | 0.0000 |
| `multa_rec` | 8817 (100%) | 0.0000 |
| `retencao_rec` | 8817 (100%) | 0.0000 |
| `valor_arec` | 8817 (100%) | 0.0000 |
| `valor_desconto` | 8817 (100%) | 0.0000 |
| `historico` | 8817 (100%) | 'Migracao: 2024-11-13' |
| `obs` | 8817 (100%) | 'Obs: ' · 'Obs: O PAGAMENTO DA O.S EM ABERTA VAI SER EM TODO O SABADO  |

_Sempre vazias:_ `id_convenio`, `n_documento`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 1.794 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1794 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 1794 (100%) | '00000000000' · '11111111111180' · '93223609253' |
| `ie_indicador` | 1794 (100%) | '9' · '1' |
| `nome` | 1794 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ADMINISTRADORA' |
| `limite_credito` | 1794 (100%) | 0.0000 · 100000.0000 |
| `ativo` | 1794 (100%) | '1' |
| `tipo` | 1794 (100%) | 'F' · 'J' |
| `id_pais` | 1794 (100%) | 34 |
| `id_estado` | 1794 (100%) | 22 · 14 · 17 |
| `id_cidade` | 1794 (100%) | 51 · 184 · 182 |
| `id_estado2` | 1794 (100%) | 22 · 14 · 17 |
| `id_cidade2` | 1794 (100%) | 51 · 184 · 182 |
| `id_empresa` | 1794 (100%) | 1 |
| `renda_emp` | 1794 (100%) | 0.0000 |
| `renda_conj` | 1794 (100%) | 0.0000 |
| `data_cadastro` | 1794 (100%) | '2019-09-25' · '2022-08-12' · '2022-08-13' |
| `datahora_alteracao` | 1794 (100%) | '2024-10-16 08:26:10' · '2024-11-13 17:57:42' · '2024-11-13 18:03:41' |
| `poupanca` | 1794 (100%) | 0.0000 |
| `pode_aprazo` | 1794 (100%) | 'S' |
| `pode_cartacobranca` | 1794 (100%) | 'S' |
| `tabela_preco` | 1794 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1794 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1794 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 1794 (100%) | 0.0000 |
| `numero` | 1792 (100%) | 'SN' · '...' · '2271' |
| `razao_social` | 1792 (100%) | 'ADMINISTRADORA' · 'ALEX DE OLIVEIRA MORAES' · 'JOSE MARIA DE LIMA VENANCIO' |
| `endereco` | 1792 (100%) | '...' · 'AVENIDA GOVERNADOR JOSE MALCHER' · 'AV MARQUES DE HERVAL' |
| `cep` | 1792 (100%) | '66000000' · '66060230' · '66055080' |
| `bairro` | 1792 (100%) | '.....' · 'NAZARE' · 'PEDREIRA' |
| `obs` | 1792 (100%) | 'Fone:  - Fax:  - Cel: ' · 'Fone: (91)99366-3737 - Fax:  - Cel: ' · 'Fone: (91)99981-4673 - Fax:  - Cel: ' |
| `endereco2` | 1792 (100%) | '...' · 'AVENIDA GOVERNADOR JOSÃ MALCHER' · 'AV MARQUES DE HERVAL ' |
| `cep2` | 1792 (100%) | '66000000' · '66060230' · '66055080' |
| `bairro2` | 1792 (100%) | '.....' · 'NAZARÃ' · 'PEDREIRA ' |
| `numero_cartao` | 1792 (100%) | '1' · '2' · '3' |
| `avalista_cpf` | 1789 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1789 (100%) | '(  )    -    ' |
| `numero2` | 1788 (100%) | '...' · '2271' · '5509' |
| `telefone` | 1752 (98%) | '(91)99366-3737' · '(91)99981-4673' · '(91)98188-6946' |
| `rg` | 1745 (97%) | '5698203' · '4355100' · '00000' |
| `referencia2` | 1276 (71%) | '- DE 1209/1210 A 1770/1771' · '- DE 710/711 AO FIM' · 'TORRE 1A AP 501' |
| `referencia` | 1272 (71%) | '- DE 1209/1210 A 1770/1771' · '- DE 710/711 AO FIM' · 'TORRE 1A AP 501' |
| `orgao` | 105 (6%) | 'PC/PA' · 'PC' · 'SSP/PA' |
| `email_adi` | 58 (3%) | 'fernando.feitosa@prodepa.pa.gov.br' · 'diegobrito@hotmail.com' · 'luizgui12373@gmail.com ' |
| `tel_comercial` | 18 (1%) | '(91)98850-8260' · '(91)99227-9451' · '(91)99262-0036' |
| `sexo_adi` | 7 (0%) | ' ' |
| `estcivil_adi` | 7 (0%) | ' ' |
| `ie` | 7 (0%) | 'ISENTO' · '15.256.336 9' · '15.621.404 0' |

_Sempre vazias:_ `im`, `isuf`, `fax`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`, `bancaria_1`, `bancaria_2`
 _(+23)_

### `produto` — 1.474 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1474 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 1474 (100%) | '000001' · '000002' · '000003' |
| `codigo_barras` | 1474 (100%) | '9990000000012' · '9990000000029' · '9990000000036' |
| `nome` | 1474 (100%) | 'LAMPADA FAROL LED X-TREME H7 12W' · 'PELICULA PROFISSIONAL' · 'SERVICO' |
| `descricao` | 1474 (100%) | 'LAMPADA FAROL LED X-TREME H7' · 'PELICULA PROFISSIONAL' · 'SERVICO' |
| `id_grupotributacao` | 1474 (100%) | 2 |
| `id_categoria` | 1474 (100%) | 7 · 10 · 3 |
| `id_cfop` | 1474 (100%) | 289 |
| `id_cst` | 1474 (100%) | 1 |
| `id_ncm` | 1474 (100%) | 24 · 17 · 2 |
| `id_cest` | 1474 (100%) | 1 |
| `id_fabricante` | 1474 (100%) | 73 · 42 · 80 |
| `id_fornecedor` | 1474 (100%) | 1 |
| `id_unidade` | 1474 (100%) | 1 · 46 · 42 |
| `id_subcategoria` | 1474 (100%) | 59 · 74 · 48 |
| `id_empresa` | 1474 (100%) | 1 |
| `pode_desconto` | 1474 (100%) | 'S' |
| `pode_fracionado` | 1474 (100%) | 'N' |
| `pode_balanca` | 1474 (100%) | 'N' |
| `pode_lote` | 1474 (100%) | 'N' |
| `pode_comissao` | 1474 (100%) | 'S' |
| `pode_lerpeso` | 1474 (100%) | 'N' |
| `pode_atualizarncm` | 1474 (100%) | 'S' |
| `datahora_cadastro` | 1474 (100%) | '2022-08-12 17:00:22' · '2022-08-13 17:00:22' · '2022-08-15 17:00:22' |
| `datahora_alteracao` | 1474 (100%) | '2024-11-13 17:57:52' |
| `preco_compra` | 1474 (100%) | 0.0000 |
| `valor_compra` | 1474 (100%) | 0.0000 |
| `preco_custo` | 1474 (100%) | 0.0000 |
| `custo_medio` | 1474 (100%) | 0.0000 |
| `preco_venda` | 1474 (100%) | 590.0000 · 250.0000 · 0.0000 |
| `margem_ideal` | 1474 (100%) | 0.0000 |
| `margem_lucro` | 1474 (100%) | 0.0000 |
| `desconto_max` | 1474 (100%) | 0.0000 |
| `preco_venda2` | 1474 (100%) | 0.0000 |
| `margem_lucro2` | 1474 (100%) | 0.0000 |
| `qtd_minimapv2` | 1474 (100%) | 0.0000 |
| `desconto_max2` | 1474 (100%) | 0.0000 |
| `preco_venda3` | 1474 (100%) | 0.0000 |
| `margem_lucro3` | 1474 (100%) | 0.0000 |
| `qtd_minimapv3` | 1474 (100%) | 0.0000 |
| `desconto_max3` | 1474 (100%) | 0.0000 |
| `preco_venda4` | 1474 (100%) | 0.0000 |
| `margem_lucro4` | 1474 (100%) | 0.0000 |
| `qtd_minimapv4` | 1474 (100%) | 0.0000 |
| `desconto_max4` | 1474 (100%) | 0.0000 |
| `preco_antigo` | 1474 (100%) | 590.0000 · 250.0000 · 10.0000 |
| `valor_frete` | 1474 (100%) | 0.0000 |
| `ipi` | 1474 (100%) | 0.0000 |
| `preco_promocao` | 1474 (100%) | 0.0000 |
| `comissao` | 1474 (100%) | 0.0000 |
| `comissao_valor` | 1474 (100%) | 0.0000 |
| `fidelidade_pontos` | 1474 (100%) | 0.0000 |
| `estoque` | 1474 (100%) | 0.0000 |
| `estoque_minimo` | 1474 (100%) | 0.0000 |
| `estoque_max` | 1474 (100%) | 0.0000 |
| `estoque_tara` | 1474 (100%) | 0.0000 |
| `qtd_embalagem` | 1474 (100%) | 1.0000 |
| `peso_bruto` | 1474 (100%) | 0.0000 |
| `peso_liquido` | 1474 (100%) | 0.0000 |
| `tipo_produto` | 1474 (100%) | 'PRODUTO' |
| `ativo` | 1474 (100%) | '1' |
| `observacoes` | 1474 (100%) | '\nPRODUTO DE MIGRACAO: 2024-11-13 17:57:58' |
| `rms_med` | 1474 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 1474 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 1474 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 1474 (100%) | 0.0000 |
| `comb_valorpartida` | 1474 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 1474 (100%) | 0.0000 |
| `med_podeatualizar` | 1474 (100%) | 'S' |
| `med_precovendafpop` | 1474 (100%) | 0.0000 |
| `med_margemfpop` | 1474 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 1474 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 1474 (100%) | 0.0000 |
| `med_apresentacaofpop` | 1474 (100%) | 0.0000 |
| `trib_issaliqsaida` | 1474 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 1474 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 1474 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 1474 (100%) | 0.0000 |
| `trib_ipisaida` | 1474 (100%) | '53' |
| `trib_ipialiqsaida` | 1474 (100%) | 0.0000 |
| `trib_pissaida` | 1474 (100%) | '07' |
| `trib_pisaliqsaida` | 1474 (100%) | 0.0000 |
| `trib_cofinssaida` | 1474 (100%) | '07' |
| `trib_cofinsaliqsaida` | 1474 (100%) | 0.0000 |
| `trib_genero` | 1474 (100%) | '85' · '39' · '01' |
| `referencia` | 1239 (84%) | 'T1016H7' · 'PELICULA' · 'MAO DE OBRA' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aÃ§o; esponjas para limpeza, polimento |

### `fabricante` — 133 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 133 (100%) | 1 · 2 · 3 |
| `nome` | 133 (100%) | 'PADRAO' · '2MIX' · 'ADAK' |
| `datahora_alteracao` | 133 (100%) | '2024-10-16 08:26:10' · '2024-11-13 15:55:58' |
| `ativo` | 133 (100%) | '1' |

### `subcategoria` — 117 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 117 (100%) | 1 · 2 · 3 |
| `id_categoria` | 117 (100%) | 1 |
| `nome` | 117 (100%) | 'PADRAO' · 'TRAVA CACAMBA' · 'ACESSORIOS' |
| `datahora_alteracao` | 117 (100%) | '2024-10-16 08:26:10' · '2024-11-13 16:41:55' |
| `ativo` | 117 (100%) | 1 |

### `unidade` — 47 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 47 (100%) | 1 · 2 · 3 |
| `descricao` | 47 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 47 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 47 (100%) | '2024-10-16 08:26:10' · '2024-11-13 15:59:25' |
| `ativo` | 47 (100%) | '1' |
| `nome` | 32 (68%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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
| `datahora_alteracao` | 15 (100%) | '2024-10-16 08:26:10' |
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

### `categoria` — 14 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14 (100%) | 1 · 2 · 3 |
| `nome` | 14 (100%) | 'PADRAO' · 'ACESSORIOS' · 'ACO INOX' |
| `comissao` | 14 (100%) | 0.0000 |
| `pode_gourmet` | 14 (100%) | 'SIM' |
| `datahora_alteracao` | 14 (100%) | '2024-10-16 08:26:10' · '2024-11-13 16:41:09' |
| `ativo` | 14 (100%) | 1 |

### `fornecedor` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_empresa` | 2 (100%) | 1 |
| `id_estado` | 2 (100%) | 14 |
| `id_cidade` | 2 (100%) | 184 |
| `tipo` | 2 (100%) | 'J' |
| `tipo_fornecedor` | 2 (100%) | 'SEL' |
| `nome` | 2 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `razao_social` | 2 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `cnpj_cpf` | 2 (100%) | '00.000.000/0000-00' |
| `bairro` | 2 (100%) | 'SEM BAIRRO' |
| `fone` | 2 (100%) | '(  )     -   ' |
| `fax` | 2 (100%) | '(  )     -   ' |
| `ativo` | 2 (100%) | '1' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `cep`, `email_site`, `obs`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM |
| `uf` | 2 (100%) | 'PA' |
| `id_estado` | 2 (100%) | 14 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cest` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 1 |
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
| `datahora_alteracao` | 2 (100%) | '2024-10-16 08:26:10' · '2024-11-13 17:58:28' |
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

