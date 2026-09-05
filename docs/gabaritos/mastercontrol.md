# Gabarito — Master Control

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `mastercontrol` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MASTER CONTROL` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.524 |
| `produto` | 5.973 |
| `ajusteestoque` | 1.440 |
| `estoque` | 1.440 |
| `estoquesaldo` | 1.440 |
| `cest` | 1.247 |
| `receber` | 367 |
| `cliente` | 96 |
| `unidade` | 36 |
| `categoria` | 19 |
| `subcategoria` | 11 |
| `fornecedor` | 6 |
| `grupotributacao` | 6 |
| **TOTAL** | **22.605** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.524 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10524 (100%) | 1 · 2 · 3 |
| `codigo` | 10524 (100%) | '00000000' · '02011000' · '02013000' |
| `ativo` | 10524 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 19.000 · 7.000 · 12.000 |
| `vigenciainicio` | 10458 (99%) | '2023-05-20' |
| `vigenciafim` | 10458 (99%) | '2023-06-30' |
| `chave` | 10458 (99%) | 'FADD79' |
| `versao` | 10458 (99%) | '23.1.F' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 14.490 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 17.890 · 18.340 |
| `descricao` | 10095 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 5.973 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5973 (100%) | 100000 · 100001 · 100002 |
| `nome` | 5973 (100%) | 'SAL GROSSO TEMPERADO RD 400G' · 'HASTES CLIN OFF' · 'SAB. JOHNSONS BABY' |
| `id_grupotributacao` | 5973 (100%) | 4 · 3 · 5 |
| `id_categoria` | 5973 (100%) | 17 · 10 · 11 |
| `id_cfop` | 5973 (100%) | 289 · 355 |
| `id_cst` | 5973 (100%) | 15 · 14 · 21 |
| `id_ncm` | 5973 (100%) | 256 · 1 · 292 |
| `id_cest` | 5973 (100%) | 1 · 27 · 14 |
| `id_fabricante` | 5973 (100%) | 1 |
| `id_fornecedor` | 5973 (100%) | 1 |
| `id_unidade` | 5973 (100%) | 1 · 9 |
| `id_subcategoria` | 5973 (100%) | 1 · 4 · 9 |
| `id_empresa` | 5973 (100%) | 1 |
| `pode_desconto` | 5973 (100%) | 'S' |
| `pode_fracionado` | 5973 (100%) | 'N' · 'S' |
| `pode_balanca` | 5973 (100%) | 'N' · 'S' |
| `pode_lote` | 5973 (100%) | 'N' |
| `pode_comissao` | 5973 (100%) | 'S' |
| `pode_lerpeso` | 5973 (100%) | 'N' |
| `pode_atualizarncm` | 5973 (100%) | 'S' |
| `datahora_cadastro` | 5973 (100%) | '2019-07-19 18:46:34' · '2019-12-20 14:02:06' · '2022-11-12 19:14:21' |
| `datahora_alteracao` | 5973 (100%) | '2023-08-21 11:39:13' · '2023-08-21 11:49:42' · '2023-08-21 11:50:27' |
| `preco_venda` | 5973 (100%) | 5.500 · 2.990 · 2.890 |
| `qtd_embalagem` | 5973 (100%) | 1.000 |
| `tipo_produto` | 5973 (100%) | 'PRODUTO' · 'SERVICO' |
| `ativo` | 5973 (100%) | '1' |
| `observacoes` | 5973 (100%) | '\nPRODUTO DE MIGRACAO: 2023-08-21 11:39:39' |
| `rms_med` | 5973 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 5973 (100%) | 'S' |
| `trib_ipisaida` | 5973 (100%) | '99' · '00' |
| `trib_pissaida` | 5973 (100%) | '99' |
| `trib_cofinssaida` | 5973 (100%) | '99' |
| `trib_genero` | 5973 (100%) | '25' · '00' · '34' |
| `codigo_barras` | 5556 (93%) | '7896271001807' · '7898067950092' · '7891010032906' |
| `trib_icmsaliqsaida` | 2474 (41%) | 19.000 |
| `preco_compra` | 2016 (34%) | 2.090 · 7.500 · 3.050 |
| `valor_compra` | 2016 (34%) | 2.090 · 7.500 · 3.050 |
| `preco_custo` | 2016 (34%) | 2.090 · 7.500 · 3.050 |
| `margem_lucro` | 1982 (33%) | 163.160 · 60.000 · 49.840 |
| `estoque` | 1440 (24%) | 13.000 · 1.000 · 7.000 |
| `codigo` | 416 (7%) | '1099' · '6544566588311' · '15' |
| `tipo_med` | 3 (0%) | ' ' |
| `tabela_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `estoque_minimo` | 1 (0%) | 1.000 |

_Sempre vazias:_ `referencia`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`
 _(+31)_

### `ajusteestoque` — 1.440 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1440 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1440 (100%) | 1 |
| `id_localestoque` | 1440 (100%) | 1 |
| `id_produto` | 1440 (100%) | 100000 · 100002 · 100011 |
| `id_usuario` | 1440 (100%) | 1 |
| `estoque_desejado` | 1440 (100%) | 13.000 · 1.000 · 7.000 |
| `diferenca` | 1440 (100%) | 13.000 · 1.000 · 7.000 |
| `data_hora` | 1440 (100%) | '2023-08-21 11:39:48' |
| `obs` | 1440 (100%) | 'MIGRACAO' |
| `status` | 1440 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 1.440 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1440 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1440 (100%) | 1 |
| `id_localestoque` | 1440 (100%) | 1 |
| `id_controle` | 1440 (100%) | 1 · 2 · 3 |
| `id_produto` | 1440 (100%) | 100000 · 100002 · 100011 |
| `quantidade` | 1440 (100%) | 13.000 · 1.000 · 7.000 |
| `data_hora` | 1440 (100%) | '2023-08-21 11:39:48' |
| `operacao` | 1440 (100%) | 'E' |
| `tipo` | 1440 (100%) | 'AE' |
| `descricao_tipo` | 1440 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1440 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.440 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1440 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1440 (100%) | 1 |
| `id_produto` | 1440 (100%) | 100000 · 100002 · 100011 |
| `id_localestoque` | 1440 (100%) | 1 |
| `quantidade` | 1440 (100%) | 13.000 · 1.000 · 7.000 |
| `datahora_alteracao` | 1440 (100%) | '2023-08-21 11:39:48' |

### `cest` — 1.247 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1247 (100%) | 1 · 2 · 3 |
| `cest` | 1247 (100%) | '0000000' · '0199900' · '0200100' |
| `ncm` | 1247 (100%) | '00000000' · '0000000' · '2205' |
| `descricao` | 1247 (100%) | 'PADRAO' · 'Outras peaas, partes e acessarios para veaculos automotores · 'Aperitivos, amargos, bitter e similares' |

### `receber` — 367 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 367 (100%) | 1 · 2 · 3 |
| `id_empresa` | 367 (100%) | 1 |
| `id_cliente` | 367 (100%) | 76 · 85 · 30 |
| `id_usuario` | 367 (100%) | 1 |
| `id_cobrador` | 367 (100%) | 1 |
| `id_vendedor` | 367 (100%) | 1 |
| `id_operador` | 367 (100%) | 1 |
| `id_pagamento` | 367 (100%) | 6 |
| `id_planocontas` | 367 (100%) | 28 |
| `id_contamovimento` | 367 (100%) | 1 |
| `tipo` | 367 (100%) | 'FD' |
| `status` | 367 (100%) | 'CA' |
| `documento` | 367 (100%) | '00' |
| `lancamento` | 367 (100%) | '2023-08-08' · '2023-08-17' · '2023-08-09' |
| `emissao` | 367 (100%) | '2023-08-08 11:38:09' · '2023-08-17 11:38:09' · '2023-08-09 11:38:09' |
| `vencimento` | 367 (100%) | '2023-09-08' · '2023-09-17' · '2023-09-09' |
| `parcela` | 367 (100%) | '1/1' |
| `valor_original` | 367 (100%) | 23.960 · 12.960 · 3.650 |
| `historico` | 367 (100%) | 'Migracao: 2023-08-21' |

_Sempre vazias:_ `id_convenio`, `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `cliente` — 96 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 96 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 96 (100%) | '9' |
| `nome` | 96 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'VALDEMIR RODRIGUES' |
| `ativo` | 96 (100%) | '1' |
| `tipo` | 96 (100%) | 'F' · 'E' · 'J' |
| `id_pais` | 96 (100%) | 34 |
| `id_estado` | 96 (100%) | 22 · 17 |
| `id_cidade` | 96 (100%) | 51 · 4300 · 4287 |
| `id_estado2` | 96 (100%) | 22 · 17 |
| `id_cidade2` | 96 (100%) | 51 · 4300 · 4287 |
| `id_empresa` | 96 (100%) | 1 |
| `data_cadastro` | 96 (100%) | '2019-09-25' · '2019-07-19' · '2019-12-12' |
| `pode_aprazo` | 96 (100%) | 'S' |
| `pode_cartacobranca` | 96 (100%) | 'S' |
| `tabela_preco` | 96 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 96 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 96 (100%) | '(  )    -    ' |
| `obs` | 94 (98%) | 'TEL: \nCEL: 41992554432\nMigracao: 2023-08-21' · 'TEL: 4132268787\nCEL: \nMigracao: 2023-08-21' · 'TEL: 41988596854\nCEL: \nMigracao: 2023-08-21' |
| `avalista_cpf` | 91 (95%) | '   .   .   -  ' |
| `avalista_fone` | 91 (95%) | '(  )    -    ' |
| `cep` | 89 (93%) | '83260000' · '82310010' · '83050510' |
| `cpf_cnpj` | 88 (92%) | '00000000000' · '121' · '07323446000104' |
| `endereco` | 49 (51%) | 'RUA ANTONIO ESCORSIN - DE 2331/2332 AO FIM' · 'RUA HIRAM AUGUSTO MAIA' · 'RUA MAJOR HEITOR GUIMARAES' |
| `numero` | 46 (48%) | '1463' · '1610' · '2' |
| `bairro` | 43 (45%) | 'SAO BRAZ' · 'AFONSO PENA' · 'CAMPINA DO SIQUEIRA' |
| `limite_credito` | 31 (32%) | 300.000 · 200.000 · 500.000 |
| `razao_social` | 23 (24%) | 'MINI MERCADO SANTA TEREZA DAVILA LTDA' · 'RGTOP COMERCIO DE PRODUTOS ALIMENTICIOS LTDA' · 'BALAROTI COMERCIO DE MATERIAIS DE CONSTRUCAO S/A' |
| `sexo_adi` | 7 (7%) | ' ' |
| `estcivil_adi` | 7 (7%) | ' ' |
| `datahora_alteracao` | 7 (7%) | '2023-07-06 09:38:33' · '2023-08-21 11:47:21' · '2023-08-21 11:46:14' |
| `email_adi` | 2 (2%) | 'alealceu@hotmail.com' · 'carlvic2002@yahoo.com.br' |
| `referencia` | 2 (2%) | 'CASA' · 'AO LADO DA LOJA' |

_Sempre vazias:_ `ie`, `im`, `rg`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+37)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2023-07-06 09:38:33' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 19 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 19 (100%) | 1 · 2 · 3 |
| `nome` | 19 (100%) | 'PADRAO' · 'ACOUGUE' · 'BEBIDAS' |
| `pode_gourmet` | 19 (100%) | 'SIM' |
| `datahora_alteracao` | 19 (100%) | '2023-07-06 09:38:33' · '2023-08-21 09:57:22' |
| `ativo` | 19 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `subcategoria` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `id_categoria` | 11 (100%) | 1 |
| `nome` | 11 (100%) | 'PADRAO' · 'ASSADOS' · 'AVES' |
| `datahora_alteracao` | 11 (100%) | '2023-07-06 09:38:33' · '2023-08-21 10:04:34' |
| `ativo` | 11 (100%) | 1 |

### `fornecedor` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6 (100%) | 1 |
| `id_estado` | 6 (100%) | 14 · 17 |
| `id_cidade` | 6 (100%) | 184 · 4300 |
| `tipo` | 6 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 6 (100%) | 'SEL' · 'Outros' |
| `nome` | 6 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'IMPOSTO' |
| `fone` | 6 (100%) | '(  )     -   ' |
| `fax` | 6 (100%) | '(  )     -   ' |
| `ativo` | 6 (100%) | '1' |
| `obs` | 4 (67%) | 'TEL: \nCEL: \nMigracao: 2023-08-21' |
| `razao_social` | 2 (33%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `cnpj_cpf` | 2 (33%) | '00.000.000/0000-00' |
| `bairro` | 2 (33%) | 'SEM BAIRRO' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `cep`, `email_site`

### `grupotributacao` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 6 (100%) | 'PA' · 'PR' |
| `id_estado` | 6 (100%) | 14 · 17 |
| `id_ncm` | 6 (100%) | 1 |
| `id_cst` | 6 (100%) | 14 · 13 · 15 |
| `id_cfop` | 6 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 6 (100%) | 414 |
| `id_cfop_devolucao` | 6 (100%) | 23 |
| `id_cfop_transferencia` | 6 (100%) | 311 |
| `ncm` | 6 (100%) | '00000000' |
| `pis_saida` | 6 (100%) | '07' · '99' |
| `cofins_saida` | 6 (100%) | '07' · '99' |
| `datahora_alteracao` | 6 (100%) | '2023-07-06 09:38:33' · '2023-08-21 11:40:45' |
| `ativo` | 6 (100%) | '1' |
| `genero` | 5 (83%) | '19' · '00' · '25' |
| `icms_observacao_fiscal` | 5 (83%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (17%) | '53' |
| `ipi_codigo_enquadramento` | 1 (17%) | '999' |
| `icms_saida_aliquota` | 1 (17%) | 19.000 |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

