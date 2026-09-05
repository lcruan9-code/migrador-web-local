# Gabarito — SGA Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sgasistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SGA SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 35.474 |
| `ncm` | 10.640 |
| `ajusteestoque` | 6.918 |
| `estoquesaldo` | 6.918 |
| `estoque` | 6.918 |
| `fabricante` | 2.287 |
| `cest` | 1.229 |
| `subcategoria` | 1.094 |
| `categoria` | 98 |
| `unidade` | 42 |
| `cliente` | 40 |
| `fornecedor` | 23 |
| `cst` | 23 |
| `grupotributacao` | 15 |
| **TOTAL** | **71.719** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 35.474 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 35474 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 35474 (100%) | '1' · '2' · '3' |
| `nome` | 35474 (100%) | 'BISC.VITARELLA WAFER CHOCOLATE' · 'FARINHA TRIGO D.MARIA T.1 FDO' · 'ABOBRINHA KG' |
| `id_grupotributacao` | 35474 (100%) | 5 · 8 · 14 |
| `id_categoria` | 35474 (100%) | 1 · 5 · 10 |
| `id_cfop` | 35474 (100%) | 289 · 355 |
| `id_cst` | 35474 (100%) | 15 · 20 · 22 |
| `id_ncm` | 35474 (100%) | 283 · 165 · 20 |
| `id_cest` | 35474 (100%) | 1 · 123 · 11 |
| `id_fabricante` | 35474 (100%) | 1 · 530 · 503 |
| `id_fornecedor` | 35474 (100%) | 1 |
| `id_unidade` | 35474 (100%) | 1 · 9 · 5 |
| `id_subcategoria` | 35474 (100%) | 1 · 1083 · 348 |
| `id_empresa` | 35474 (100%) | 1 |
| `pode_desconto` | 35474 (100%) | 'S' |
| `pode_fracionado` | 35474 (100%) | 'N' · 'S' |
| `pode_balanca` | 35474 (100%) | 'N' · 'S' |
| `pode_lote` | 35474 (100%) | 'N' |
| `pode_comissao` | 35474 (100%) | 'S' |
| `pode_lerpeso` | 35474 (100%) | 'N' |
| `pode_atualizarncm` | 35474 (100%) | 'S' |
| `datahora_cadastro` | 35474 (100%) | '2017-03-08 15:15:58' · '2010-11-03 15:15:58' · '2010-01-27 15:15:58' |
| `datahora_alteracao` | 35474 (100%) | '2024-06-14 15:19:31' |
| `qtd_embalagem` | 35474 (100%) | 1.000 |
| `tipo_produto` | 35474 (100%) | 'PRODUTO' |
| `observacoes` | 35474 (100%) | '\nPRODUTO DE MIGRACAO: 2024-06-14 15:24:29' |
| `rms_med` | 35474 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 35474 (100%) | 'S' |
| `trib_pissaida` | 35474 (100%) | '49' · '06' · '01' |
| `trib_cofinssaida` | 35474 (100%) | '49' · '06' · '01' |
| `trib_genero` | 35474 (100%) | '19' · '11' · '03' |
| `ativo` | 34557 (97%) | '1' |
| `codigo_barras` | 32164 (91%) | '7891253104552' · '7891027139292' · '7891515022587' |
| `trib_icmsaliqsaida` | 29154 (82%) | 19.000 · 7.000 · 25.000 |
| `preco_venda` | 8619 (24%) | 2.500 · 3.990 · 16.990 |
| `estoque` | 6918 (20%) | 3.000 · 1.000 · 9.736 |
| `descricao` | 5991 (17%) | '800G' · '965ML' · '1LT' |
| `local` | 3680 (10%) | 'BEBIDAS' · 'SUCOS' · 'CEREAIS' |
| `referencia` | 220 (1%) | '17896213001282' · '17896248500019' · '1789490427465' |
| `preco_venda2` | 6 (0%) | 19.990 · 3.990 · 29.990 |
| `peso_bruto` | 4 (0%) | 3.000 · 5.000 · 14.000 |
| `comissao` | 2 (0%) | 2.990 · 5.990 |
| `peso_liquido` | 1 (0%) | 3.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `preco_compra`, `valor_compra`, `preco_custo`, `custo_medio`, `margem_ideal`, `margem_lucro`, `desconto_max`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`
 _(+39)_

### `ncm` — 10.640 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10640 (100%) | 1 · 2 · 3 |
| `codigo` | 10640 (100%) | '00000000' · '01031000' · '02011000' |
| `ativo` | 10640 (100%) | '1' |
| `aliquota_estadual` | 10458 (98%) | 28.000 · 19.000 · 12.000 |
| `vigenciainicio` | 10458 (98%) | '2023-11-20' |
| `vigenciafim` | 10458 (98%) | '2024-01-31' |
| `chave` | 10458 (98%) | '2A4940' |
| `versao` | 10458 (98%) | '23.2.F' |
| `aliquota_nacional` | 10454 (98%) | 7.850 · 13.450 · 14.440 |
| `aliquota_internacional` | 10454 (98%) | 9.850 · 15.450 · 17.780 |
| `descricao` | 9795 (92%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 6.918 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6918 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6918 (100%) | 1 |
| `id_localestoque` | 6918 (100%) | 1 |
| `id_produto` | 6918 (100%) | 100000 · 100001 · 100003 |
| `id_usuario` | 6918 (100%) | 1 |
| `estoque_desejado` | 6918 (100%) | 3.000 · 1.000 · 9.736 |
| `diferenca` | 6918 (100%) | 3.000 · 1.000 · 9.736 |
| `data_hora` | 6918 (100%) | '2024-06-14 15:24:45' |
| `obs` | 6918 (100%) | 'MIGRACAO' |
| `status` | 6918 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 6.918 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6918 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6918 (100%) | 1 |
| `id_produto` | 6918 (100%) | 100000 · 100001 · 100003 |
| `id_localestoque` | 6918 (100%) | 1 |
| `quantidade` | 6918 (100%) | 3.000 · 1.000 · 9.736 |
| `datahora_alteracao` | 6918 (100%) | '2024-06-14 15:24:45' |

### `estoque` — 6.918 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6918 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6918 (100%) | 1 |
| `id_localestoque` | 6918 (100%) | 1 |
| `id_controle` | 6918 (100%) | 1 · 2 · 3 |
| `id_produto` | 6918 (100%) | 100000 · 100001 · 100003 |
| `quantidade` | 6918 (100%) | 3.000 · 1.000 · 9.736 |
| `data_hora` | 6918 (100%) | '2024-06-14 15:24:45' |
| `operacao` | 6918 (100%) | 'E' |
| `tipo` | 6918 (100%) | 'AE' |
| `descricao_tipo` | 6918 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 6918 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fabricante` — 2.287 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2287 (100%) | 1 · 2 · 3 |
| `nome` | 2287 (100%) | 'PADRAO' · 'TUTI AMORE' · '+SABOR' |
| `datahora_alteracao` | 2287 (100%) | '2024-01-11 16:18:27' · '2024-06-14 12:49:30' |
| `ativo` | 2287 (100%) | '1' |

### `cest` — 1.229 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1229 (100%) | 1 · 2 · 3 |
| `cest` | 1229 (100%) | '0000000' · '0104600' · '0108600' |
| `ncm` | 1229 (100%) | '00000000' · '84811000' · '96138000' |
| `descricao` | 1218 (99%) | 'PADRAO' · 'Valvulas redutoras de pressao' · 'Acendedores' |

### `subcategoria` — 1.094 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1094 (100%) | 1 · 2 · 3 |
| `id_categoria` | 1094 (100%) | 1 |
| `nome` | 1094 (100%) | 'PADRAO' · 'AMPOLA CAPILAR' · 'ABOBORA' |
| `datahora_alteracao` | 1094 (100%) | '2024-01-11 16:18:27' · '2024-06-14 12:41:26' |
| `ativo` | 1094 (100%) | 1 |

### `categoria` — 98 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 98 (100%) | 1 · 2 · 3 |
| `nome` | 98 (100%) | 'PADRAO' · 'AGUA SANITARIA' · 'AGULHA' |
| `pode_gourmet` | 98 (100%) | 'SIM' |
| `datahora_alteracao` | 98 (100%) | '2024-01-11 16:18:27' · '2024-06-14 12:36:28' |
| `ativo` | 98 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 42 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 42 (100%) | 1 · 2 · 3 |
| `descricao` | 42 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 42 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 42 (100%) | '2024-01-11 16:18:27' · '2024-06-14 12:54:14' |
| `ativo` | 42 (100%) | '1' |
| `nome` | 21 (50%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 40 (100%) | '9' · '1' |
| `nome` | 40 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 40 (100%) | 'SN' · '50' · '10' |
| `ativo` | 40 (100%) | '1' |
| `tipo` | 40 (100%) | 'F' · 'J' |
| `id_pais` | 40 (100%) | 34 |
| `id_estado` | 40 (100%) | 22 · 5 · 17 |
| `id_cidade` | 40 (100%) | 51 · 2095 · 4287 |
| `id_estado2` | 40 (100%) | 22 · 5 · 17 |
| `id_cidade2` | 40 (100%) | 51 · 2095 · 4287 |
| `id_empresa` | 40 (100%) | 1 |
| `data_cadastro` | 40 (100%) | '2019-09-25' · '2017-03-08' · '2017-04-06' |
| `datahora_alteracao` | 40 (100%) | '2024-01-11 16:18:27' · '2024-06-14 15:19:21' · '2024-06-14 15:30:37' |
| `pode_aprazo` | 40 (100%) | 'S' |
| `pode_cartacobranca` | 40 (100%) | 'S' |
| `tabela_preco` | 40 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 40 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 40 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 38 (95%) | '   .   .   -  ' |
| `avalista_fone` | 38 (95%) | '(  )    -    ' |
| `razao_social` | 38 (95%) | 'CONSUMIDOR FINAL' · 'VIVIANE' · 'CONSUMIDOR FINAL (NOTA)' |
| `obs` | 38 (95%) | 'FONE: \nCEL: \nMIGRACAO SGA: 2024-06-14 15:18:26' · 'FONE: 7335261301\nCEL: 73988583319\nMIGRACAO SGA: 2024-06-1 |
| `numero_cartao` | 38 (95%) | '1' · '2' · '3' |
| `endereco` | 37 (92%) | 'LOTEAMENTO AGUA BRANCA' · 'LOT AGUA BRANCA' · 'RUA CASTRO ALVES' |
| `cep` | 37 (92%) | '45206705' · '45205270' · '45207000' |
| `bairro` | 37 (92%) | 'JEQUIEZINHO' · 'MANDACARU' · 'CABRAL' |
| `limite_credito` | 24 (60%) | 1500.000 · 2.000 · 500.000 |
| `cpf_cnpj` | 16 (40%) | '00000000000' · '43168936022' · '18779224474' |
| `apelido_adi` | 7 (18%) | 'SUPERMERCADO HORIZON' · 'TORTOBA' · 'SANDRO' |
| `sexo_adi` | 4 (10%) | ' ' |
| `estcivil_adi` | 4 (10%) | ' ' |
| `rg` | 2 (5%) | '1485954134' · '1599279517' |
| `ie` | 2 (5%) | '151580956' · '1013738943' |
| `referencia` | 2 (5%) | '73991148967' · 'ATE 399/400' |
| `mae_adi` | 1 (2%) | 'ANA CÃLIA PARIS' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+34)_

### `fornecedor` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `id_empresa` | 23 (100%) | 1 |
| `id_estado` | 23 (100%) | 14 · 5 |
| `id_cidade` | 23 (100%) | 184 · 2163 · 2095 |
| `tipo` | 23 (100%) | 'J' |
| `tipo_fornecedor` | 23 (100%) | 'SEL' · 'Outros' |
| `nome` | 23 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ATACADAO S.A.' |
| `razao_social` | 23 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ATACADAO S.A.' |
| `cnpj_cpf` | 23 (100%) | '00.000.000/0000-00' · '75.315.333/0094-08' · '10.385.804/0003-71' |
| `fone` | 23 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 23 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 23 (100%) | '1' |
| `bairro` | 22 (96%) | 'SEM BAIRRO' · 'ALTO MARON' · 'CENTRO' |
| `codigo` | 21 (91%) | '1' · '2' · '3' |
| `endereco` | 21 (91%) | 'PRESIDENTE DUTRA' · 'RUA SETE DE SETEMBRO' · 'ROD BA 502, KM 02, S/N QUADRA OPQ, PARCELA 08' |
| `cep` | 21 (91%) | '45045970' · '45200360' · '44330000' |
| `obs` | 21 (91%) | 'FONE: \nFAX: \nMIGRACAO SGA: 2024-06-14 15:14:13' · 'FONE: 7335283300\nFAX: \nMIGRACAO SGA: 2024-06-14 15:14:13' · 'FONE: 3432185555\nFAX: \nMIGRACAO SGA: 2024-06-14 15:14:13' |
| `ie` | 19 (83%) | '82516251' · '79786639' · '115490677' |
| `numero` | 5 (22%) | 'S N' · '1200' · '90' |
| `email_site` | 4 (17%) | 'contato@pontualvc.com.br' · 'gameleira@gameleira.com.br' · 'sulfrios@hotmail.com' |

_Sempre vazias:_ `id_planocontas`

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

_Sempre vazias:_ `icms`

### `grupotributacao` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE |
| `uf` | 15 (100%) | 'PA' · 'BA' |
| `id_estado` | 15 (100%) | 14 · 5 |
| `id_ncm` | 15 (100%) | 1 |
| `id_cst` | 15 (100%) | 14 · 15 · 20 |
| `id_cfop` | 15 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 15 (100%) | 414 |
| `id_cfop_devolucao` | 15 (100%) | 23 |
| `id_cfop_transferencia` | 15 (100%) | 311 |
| `ncm` | 15 (100%) | '00000000' |
| `pis_saida` | 15 (100%) | '07' · '01' · '04' |
| `cofins_saida` | 15 (100%) | '07' · '01' · '04' |
| `datahora_alteracao` | 15 (100%) | '2024-01-11 16:18:27' · '2024-06-14 15:26:57' |
| `ativo` | 15 (100%) | '1' |
| `genero` | 14 (93%) | '48' · '21' · '85' |
| `icms_observacao_fiscal` | 14 (93%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 10 (67%) | 19.000 · 7.000 |
| `ipi_cst` | 1 (7%) | '53' |
| `ipi_codigo_enquadramento` | 1 (7%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

