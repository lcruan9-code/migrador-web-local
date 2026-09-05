# Gabarito — ECO Centauro

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `ecocentauro` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ECO_CENTAURO` |
| Script de mapeamento | `1 - SCRIPT COM OS.txt` |
| Script de mapeamento | `2 - SCRIPT ATUALIZADO.txt` |
| Script de mapeamento | `5 - ECO_CENTAURO.txt` |
| Script de mapeamento | `6 - SEMPRE PERGUNTAR QUAL EMPRESA VAI MIGRAR.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `osdet` | 43.624 |
| `os` | 14.248 |
| `osobjeto` | 14.248 |
| `ncm` | 10.468 |
| `cliente` | 8.362 |
| `produto` | 4.415 |
| `cest` | 1.250 |
| `fornecedor` | 806 |
| `ajusteestoque` | 669 |
| `estoque` | 669 |
| `estoquesaldo` | 669 |
| `fabricante` | 88 |
| `subcategoria` | 57 |
| `categoria` | 54 |
| `unidade` | 38 |
| `grupotributacao` | 7 |
| **TOTAL** | **99.672** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `osdet` — 43.624 registros

_(nenhuma coluna com valor)_

### `os` — 14.248 registros

_(nenhuma coluna com valor)_

### `osobjeto` — 14.248 registros

_(nenhuma coluna com valor)_

### `ncm` — 10.468 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10468 (100%) | 1 · 2 · 3 |
| `codigo` | 10468 (100%) | '00000000' · '01012900' · '01023110' |
| `ativo` | 10468 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 17.000 · 1.000 · 7.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 15.360 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 15.450 · 17.460 |
| `descricao` | 10138 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'ASININOS' |
| `ex` | 481 (5%) | '10' · '01' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `cliente` — 8.362 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8362 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 8362 (100%) | '9' |
| `nome` | 8362 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'J P GAS' |
| `ativo` | 8362 (100%) | '1' |
| `tipo` | 8362 (100%) | 'F' · 'J' |
| `id_pais` | 8362 (100%) | 34 |
| `id_estado` | 8362 (100%) | 22 · 14 · 26 |
| `id_cidade` | 8362 (100%) | 51 · 237 · 290 |
| `id_estado2` | 8362 (100%) | 22 · 14 · 26 |
| `id_cidade2` | 8362 (100%) | 51 · 237 · 290 |
| `id_empresa` | 8362 (100%) | 1 |
| `data_cadastro` | 8362 (100%) | '2019-09-25' · '2012-08-24' · '2012-02-28' |
| `pode_aprazo` | 8362 (100%) | 'S' |
| `pode_cartacobranca` | 8362 (100%) | 'S' |
| `tabela_preco` | 8362 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 8362 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 8362 (100%) | '(  )    -    ' |
| `avalista_cpf` | 8358 (100%) | '   .   .   -  ' |
| `avalista_fone` | 8358 (100%) | '(  )    -    ' |
| `numero` | 8351 (100%) | 'S N' · '151' · 'SN' |
| `cep` | 3613 (43%) | '68640000' · '68555031' · '99999999' |
| `obs` | 3613 (43%) | 'FONE: \nFAX: NCELULAR: 9180770550\n\nMIGRACAO ECO CENTAURO: · 'FONE: 9434332055\nFAX: NCELULAR: \n\nMIGRACAO ECO CENTAURO: · 'FONE:  \nFAX: NCELULAR: \n\nMIGRACAO ECO CENTAURO: 2023-03- |
| `cpf_cnpj` | 3425 (41%) | '00000000000' · '04243263000182' · '03410562000100' |
| `endereco` | 3408 (41%) | 'R JOAQUIM DIONISIO' · 'R RIO TAPAJOS' · 'AUNORIO BANDEIRA' |
| `bairro` | 2900 (35%) | 'TERMINAL' · 'CENTRO' · 'IANETAMA' |
| `rg` | 1799 (22%) | '2450523' · '2127918' · '2166551' |
| `razao_social` | 1540 (18%) | 'A. G. B. REIS ROSA - EPP' · 'SILVA & PAULA LTDA - ME' · 'ADAMY E IURCZAKI LTDA' |
| `referencia` | 1391 (17%) | 'IANETAMA' · 'CJ CIDADE NOVA 8' · 'VILA NOVA' |
| `ie` | 1197 (14%) | '152196943' · '152826920' · '152290389' |
| `email_adi` | 1154 (14%) | 'raquel@casadomarceneiroba.com.br' · 'brasin2012@hotmail.com' · 'renan.bernardy@agrinorte-pa.com.br' |
| `orgao` | 816 (10%) | 'PA' · 'SSP/PR' · 'SSPES' |
| `limite_credito` | 15 (0%) | 10000.000 · 3000.000 · 1000000.000 |
| `sexo_adi` | 6 (0%) | ' ' |
| `estcivil_adi` | 6 (0%) | ' ' |
| `datahora_alteracao` | 6 (0%) | '2022-04-20 10:31:31' · '2023-03-01 17:31:26' · '2023-03-01 17:31:24' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+34)_

### `produto` — 4.415 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4415 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 4415 (100%) | '000002' · '000004' · '000005' |
| `nome` | 4415 (100%) | 'BICO INJETOR P1649 VOLVO D12C BOSCH' · 'BICO INJETOR P1032 MB1938 LINHA PESADA BOSCH' · 'BICO INJETOR P804 BOSCH' |
| `descricao` | 4415 (100%) | 'BICO INJETOR VOLVO D12C P1649' · 'BICO INJETOR P1032 BOSCH' · 'BICO INJETOR P804 BOSCH' |
| `id_grupotributacao` | 4415 (100%) | 6 · 5 · 7 |
| `id_categoria` | 4415 (100%) | 49 · 34 · 5 |
| `id_cfop` | 4415 (100%) | 355 · 289 |
| `id_cst` | 4415 (100%) | 21 · 20 · 22 |
| `id_ncm` | 4415 (100%) | 157 · 172 · 113 |
| `id_cest` | 4415 (100%) | 1 |
| `id_fabricante` | 4415 (100%) | 66 · 73 · 85 |
| `id_fornecedor` | 4415 (100%) | 1 |
| `id_unidade` | 4415 (100%) | 1 · 16 · 17 |
| `id_subcategoria` | 4415 (100%) | 8 · 23 · 54 |
| `id_empresa` | 4415 (100%) | 1 |
| `pode_desconto` | 4415 (100%) | 'S' · 'N' |
| `pode_fracionado` | 4415 (100%) | 'N' · 'S' |
| `pode_balanca` | 4415 (100%) | 'N' |
| `pode_lote` | 4415 (100%) | 'N' |
| `pode_comissao` | 4415 (100%) | 'S' |
| `pode_lerpeso` | 4415 (100%) | 'N' |
| `pode_atualizarncm` | 4415 (100%) | 'S' |
| `datahora_cadastro` | 4415 (100%) | '2013-06-20 13:48:48' · '2013-06-21 13:48:48' · '2013-06-22 13:48:48' |
| `datahora_alteracao` | 4415 (100%) | '2023-03-01 15:05:10' · '2023-03-01 17:32:16' · '2023-03-01 17:31:49' |
| `qtd_embalagem` | 4415 (100%) | 1.000 |
| `tipo_produto` | 4415 (100%) | 'PRODUTO' · 'SERVICO' |
| `observacoes` | 4415 (100%) | '\nPRODUTO DE MIGRACAO: 2023-03-01 15:05:29' |
| `rms_med` | 4415 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 4415 (100%) | 'S' |
| `trib_pissaida` | 4415 (100%) | '99' |
| `trib_cofinssaida` | 4415 (100%) | '99' |
| `trib_genero` | 4415 (100%) | '84' · '74' · '73' |
| `preco_venda` | 4403 (100%) | 434.800 · 576.000 · 401.540 |
| `codigo_barras` | 4384 (99%) | '4047024539464' · '4047024550360' · '9990000000050' |
| `custo_medio` | 4175 (95%) | 207.045 · 165.000 · 188.560 |
| `ativo` | 4152 (94%) | '1' |
| `referencia` | 3528 (80%) | 'F000430311' · '0433171676' · '0433175203' |
| `preco_compra` | 3308 (75%) | 196.790 · 165.000 · 191.160 |
| `valor_compra` | 3308 (75%) | 196.790 · 165.000 · 191.160 |
| `preco_custo` | 3308 (75%) | 196.790 · 165.000 · 191.160 |
| `margem_lucro` | 3238 (73%) | 120.950 · 249.090 · 110.050 |
| `estoque` | 669 (15%) | 2.000 · 1.000 · 4.000 |
| `tipo_med` | 6 (0%) | ' ' |
| `linha_med` | 6 (0%) | ' ' |
| `portaria_med` | 6 (0%) | ' ' |
| `med_classeterapeutica` | 6 (0%) | ' ' |
| `med_unidademedida` | 6 (0%) | ' ' |
| `med_usoprolongado` | 6 (0%) | ' ' |
| `trib_ipisaida` | 6 (0%) | '  ' |
| `preco_venda2` | 5 (0%) | 517.361 · 2000.002 · 2657.028 |
| `margem_lucro2` | 5 (0%) | 148.680 · 26.980 · 106.570 |
| `peso_bruto` | 3 (0%) | 41.410 · 500.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`
 _(+21)_

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `fornecedor` — 806 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 806 (100%) | 1 · 2 · 3 |
| `id_empresa` | 806 (100%) | 1 |
| `id_estado` | 806 (100%) | 14 · 10 · 9 |
| `id_cidade` | 806 (100%) | 184 · 186 · 266 |
| `tipo` | 806 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 806 (100%) | 'SEL' · 'Outros' |
| `nome` | 806 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARCA - PA' |
| `cnpj_cpf` | 806 (100%) | '00.000.000/0000-00' · '01.062.142/0001-46' · '19.859.784/0006-40' |
| `fone` | 806 (100%) | '(  )    -    ' |
| `fax` | 806 (100%) | '(  )    -    ' |
| `ativo` | 806 (100%) | '1' |
| `bairro` | 805 (100%) | 'SEM BAIRRO' · 'PEDREIRA' · 'CENTRO' |
| `cep` | 804 (100%) | '66085310' · '67200000' · '68625000' |
| `obs` | 804 (100%) | 'FONE: 9132173500\nFAX: ' · 'FONE: 9130732700\nFAX: ' · 'FONE: 09137291680\nFAX: ' |
| `endereco` | 803 (100%) | 'AV MARQUES DE HERVAL, 928' · 'ROD BR 316, S/N, SEM NUMERO' · 'AVE PRESIDENTE VARGAS, 114, SEM NUMERO' |
| `numero` | 709 (88%) | 'S N' · '29' · '1226' |
| `ie` | 637 (79%) | '152004858' · '152801987' · '152277331' |
| `razao_social` | 610 (76%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARCA DIESEL COMERCIO DE PECAS LTDA' |
| `email_site` | 32 (4%) | 'dinamicajlc@hotmail.com.br' · 'transportadoraangelim@hotmail.com' · 'contato@clinicadocomputador.org' |

_Sempre vazias:_ `id_planocontas`

### `ajusteestoque` — 669 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 669 (100%) | 1 · 2 · 3 |
| `id_empresa` | 669 (100%) | 1 |
| `id_localestoque` | 669 (100%) | 1 |
| `id_produto` | 669 (100%) | 100008 · 100013 · 100020 |
| `id_usuario` | 669 (100%) | 1 |
| `estoque_desejado` | 669 (100%) | 2.000 · 1.000 · 4.000 |
| `diferenca` | 669 (100%) | 2.000 · 1.000 · 4.000 |
| `data_hora` | 669 (100%) | '2023-03-01 15:05:34' |
| `obs` | 669 (100%) | 'MIGRACAO' |
| `status` | 669 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 669 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 669 (100%) | 1 · 2 · 3 |
| `id_empresa` | 669 (100%) | 1 |
| `id_localestoque` | 669 (100%) | 1 |
| `id_controle` | 669 (100%) | 1 · 2 · 3 |
| `id_produto` | 669 (100%) | 100008 · 100013 · 100020 |
| `quantidade` | 669 (100%) | 2.000 · 1.000 · 4.000 |
| `data_hora` | 669 (100%) | '2023-03-01 15:05:34' |
| `operacao` | 669 (100%) | 'E' |
| `tipo` | 669 (100%) | 'AE' |
| `descricao_tipo` | 669 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 669 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 669 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 669 (100%) | 1 · 2 · 3 |
| `id_empresa` | 669 (100%) | 1 |
| `id_produto` | 669 (100%) | 100008 · 100013 · 100020 |
| `id_localestoque` | 669 (100%) | 1 |
| `quantidade` | 669 (100%) | 2.000 · 1.000 · 4.000 |
| `datahora_alteracao` | 669 (100%) | '2023-03-01 15:05:35' |

### `fabricante` — 88 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 88 (100%) | 1 · 2 · 3 |
| `nome` | 88 (100%) | 'PADRAO' · 'ZF' · 'XU' |
| `datahora_alteracao` | 88 (100%) | '2022-04-20 10:31:31' · '2023-03-01 12:32:47' |
| `ativo` | 88 (100%) | '1' |

### `subcategoria` — 57 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 57 (100%) | 1 · 2 · 3 |
| `id_categoria` | 57 (100%) | 1 |
| `nome` | 57 (100%) | 'PADRAO' · 'ABRACADEIRA' · 'ALIMENTACAO' |
| `datahora_alteracao` | 57 (100%) | '2022-04-20 10:31:31' · '2023-03-01 12:33:48' |
| `ativo` | 57 (100%) | 1 |

### `categoria` — 54 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54 (100%) | 1 · 2 · 3 |
| `nome` | 54 (100%) | 'PADRAO' · 'VOLANTE' · 'VALVULAS' |
| `datahora_alteracao` | 54 (100%) | '2022-04-20 10:31:31' · '2023-03-01 12:33:38' |
| `ativo` | 54 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2022-04-20 10:31:31' · '2023-03-01 12:34:05' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 202  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 7 (100%) | 'PA' |
| `id_estado` | 7 (100%) | 14 |
| `id_ncm` | 7 (100%) | 1 |
| `id_cst` | 7 (100%) | 14 · 17 · 19 |
| `id_cfop` | 7 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 7 (100%) | 414 |
| `id_cfop_devolucao` | 7 (100%) | 23 |
| `id_cfop_transferencia` | 7 (100%) | 311 |
| `ncm` | 7 (100%) | '00000000' |
| `pis_saida` | 7 (100%) | '07' · '99' |
| `cofins_saida` | 7 (100%) | '07' · '99' |
| `ativo` | 7 (100%) | '1' |
| `genero` | 6 (86%) | '87' · '84' · '01' |
| `icms_observacao_fiscal` | 6 (86%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

