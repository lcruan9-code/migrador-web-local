# Gabarito — Visual Comercio

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `visualcomercio` |
| Grupo / origem | access |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\VISUAL_COMERCIO` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - SENHA BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `receber` | 13.407 |
| `produto` | 4.666 |
| `cliente` | 3.833 |
| `ajusteestoque` | 1.663 |
| `estoquesaldo` | 1.663 |
| `estoque` | 1.663 |
| `fornecedor` | 296 |
| `unidade` | 36 |
| `categoria` | 23 |
| `cst` | 23 |
| `pagar` | 16 |
| `grupotributacao` | 2 |
| **TOTAL** | **27.291** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `receber` — 13.407 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13407 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13407 (100%) | 1 |
| `id_cliente` | 13407 (100%) | 45 · 22 · 15 |
| `id_usuario` | 13407 (100%) | 1 |
| `id_cobrador` | 13407 (100%) | 1 |
| `id_vendedor` | 13407 (100%) | 1 |
| `id_operador` | 13407 (100%) | 1 |
| `id_pagamento` | 13407 (100%) | 6 |
| `id_planocontas` | 13407 (100%) | 28 |
| `id_contamovimento` | 13407 (100%) | 1 |
| `tipo` | 13407 (100%) | 'FD' |
| `status` | 13407 (100%) | 'CA' |
| `documento` | 13407 (100%) | '00' |
| `n_documento` | 13407 (100%) | 'ENT+7' · '30/60 DIAS' · '30/60/90/120 DIAS' |
| `lancamento` | 13407 (100%) | '2008-01-17' · '2005-10-07' · '2007-10-16' |
| `emissao` | 13407 (100%) | '2008-01-17 16:06:05' · '2005-10-07 16:06:05' · '2007-10-16 16:06:05' |
| `vencimento` | 13407 (100%) | '2008-04-10' · '2008-05-10' · '2008-06-10' |
| `parcela` | 13407 (100%) | '2/7' · '3/7' · '4/7' |
| `historico` | 13407 (100%) | 'Migracao: 2024-04-12' |
| `obs` | 13407 (100%) | 'Cliente: BENEDITA   MACIEL FERREIRA' · 'Cliente: ANTONIO LIMEIRA SOARES' · 'Cliente: AGOSTINHO TABORDA LOPES' |
| `valor_original` | 13395 (100%) | 148.000 · 249.000 · 72.000 |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `produto` — 4.666 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4666 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 4666 (100%) | '1' · '2' · '3' |
| `nome` | 4666 (100%) | 'RADIO GRAV MP3 TOSHIBA RG 8177 N/SCD1016001437' · 'FOGAO 04 BOC/ TROPICAL ATLAS ELETRO DOMESTICO' · 'LIQUID/ ARNO OPTIMIX OPTP 2VEL/ FUJIOKA ELETRO' |
| `id_grupotributacao` | 4666 (100%) | 2 |
| `id_categoria` | 4666 (100%) | 9 · 23 · 16 |
| `id_cfop` | 4666 (100%) | 289 |
| `id_cst` | 4666 (100%) | 15 |
| `id_ncm` | 4666 (100%) | 1 |
| `id_cest` | 4666 (100%) | 1 |
| `id_fabricante` | 4666 (100%) | 1 |
| `id_fornecedor` | 4666 (100%) | 29 · 41 · 1 |
| `id_unidade` | 4666 (100%) | 1 |
| `id_subcategoria` | 4666 (100%) | 1 |
| `id_empresa` | 4666 (100%) | 1 |
| `pode_desconto` | 4666 (100%) | 'S' |
| `pode_fracionado` | 4666 (100%) | 'N' |
| `pode_balanca` | 4666 (100%) | 'N' |
| `pode_lote` | 4666 (100%) | 'N' |
| `pode_comissao` | 4666 (100%) | 'S' |
| `pode_lerpeso` | 4666 (100%) | 'N' |
| `pode_atualizarncm` | 4666 (100%) | 'S' |
| `datahora_cadastro` | 4666 (100%) | '2024-04-12 16:08:52' |
| `datahora_alteracao` | 4666 (100%) | '2024-04-12 16:08:53' · '2024-04-12 16:12:59' · '2024-04-12 16:12:56' |
| `qtd_embalagem` | 4666 (100%) | 1.000 |
| `tipo_produto` | 4666 (100%) | 'PRODUTO' |
| `ativo` | 4666 (100%) | '1' |
| `observacoes` | 4666 (100%) | '\nPRODUTO DE MIGRACAO: 2024-04-12 16:09:24' |
| `rms_med` | 4666 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 4666 (100%) | 'S' |
| `trib_pissaida` | 4666 (100%) | '07' |
| `trib_cofinssaida` | 4666 (100%) | '07' |
| `trib_genero` | 4666 (100%) | '00' |
| `preco_venda` | 4639 (99%) | 624.000 · 96.000 · 180.000 |
| `descricao` | 4371 (94%) | 'DATA 16/02/2009' · '02-MOG 02-MARFIM 02-TABACO' · 'DATA 22.06.09 04 UNID.' |
| `preco_compra` | 4236 (91%) | 624.000 · 180.000 · 1.000 |
| `valor_compra` | 4236 (91%) | 624.000 · 180.000 · 1.000 |
| `preco_custo` | 4236 (91%) | 624.000 · 180.000 · 1.000 |
| `margem_lucro` | 4083 (88%) | 26300.000 · 115400.000 · 100.000 |
| `estoque_minimo` | 3544 (76%) | 1.000 · 4.000 · 11.000 |
| `estoque` | 1663 (36%) | 1.000 · 6.000 · 3.000 |
| `referencia` | 1329 (28%) | '00' · '000' · '1' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `codigo_barras`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`
 _(+33)_

### `cliente` — 3.833 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3833 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 3833 (100%) | '9' · '1' |
| `nome` | 3833 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ANTONIO SILVA SOUZA' |
| `numero` | 3833 (100%) | 'SN' |
| `ativo` | 3833 (100%) | '1' |
| `tipo` | 3833 (100%) | 'F' · 'J' |
| `id_pais` | 3833 (100%) | 34 |
| `id_estado` | 3833 (100%) | 22 · 2 |
| `id_cidade` | 3833 (100%) | 51 · 308 |
| `id_estado2` | 3833 (100%) | 22 · 2 |
| `id_cidade2` | 3833 (100%) | 51 · 308 |
| `id_empresa` | 3833 (100%) | 1 |
| `data_cadastro` | 3833 (100%) | '2019-09-25' · '2008-03-15' · '2008-03-17' |
| `datahora_alteracao` | 3833 (100%) | '2024-01-11 16:18:27' · '2024-04-12 16:08:30' · '2024-04-12 16:12:36' |
| `pode_aprazo` | 3833 (100%) | 'S' |
| `pode_cartacobranca` | 3833 (100%) | 'S' |
| `tabela_preco` | 3833 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 3833 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 3833 (100%) | '(  )    -    ' · '(  )     -    ' |
| `numero_cartao` | 3831 (100%) | '1' · '3' · '4' |
| `avalista_cpf` | 3825 (100%) | '   .   .   -  ' |
| `avalista_fone` | 3825 (100%) | '(  )    -    ' |
| `sexo_adi` | 3652 (95%) | ' ' · 'MAasculino' · 'FEeminino' |
| `obs` | 3650 (95%) | 'TEL: 99163-9003\nCEL: (96)9136-3623\nCONTATO: \nOBS: ' · 'TEL: (96) 3621-1836\nCEL: \nCONTATO: \nOBS: ' · 'TEL: \nCEL: \nCONTATO: \nOBS: ' |
| `nascimento_adi` | 3645 (95%) | '1966-02-14' · '1981-11-07' · '1968-07-19' |
| `endereco` | 3615 (94%) | 'RUA ANAPOLIS N 1624 PROX 2 RUA PASSANDO SESC' · 'AV TANCREDO NEVES N 3182' · 'TRAV DAS ROSAS N 1130' |
| `bairro` | 3579 (93%) | 'LOT CAJARY' · 'CASTANHEIRA' · 'LOT SARNEY' |
| `cpf_cnpj` | 3569 (93%) | '00000000000' · '28560612220' · '52333477253' |
| `cep` | 3518 (92%) | '68920000' · '6892000' · '6820000' |
| `rg` | 3464 (90%) | '026599' · '099882' · '176749' |
| `empresa` | 2378 (62%) | 'AUTONOMO ' · 'PROPERIETARIA NOVO SARNEY ' · 'AUTONOMA VILA DE QUARTOS' |
| `cargo_emp` | 2366 (62%) | 'CARPINTEIRO' · 'AUTONOMO BORACHEIRO' · 'COMAJA E BENEFICIO' |
| `razao_social` | 12 (0%) | 'CAIXA ESCOLAR JARD.INFANCIA SANTO ANTÃNIO JARI.' · 'PREFEITURA MUNICIPAL DE LARANJAL DO JARI' · 'CESTAO DA ECONOMIA -ME' |
| `estcivil_adi` | 10 (0%) | ' ' |
| `email_adi` | 6 (0%) | 'josi.rqueiroz@gmail.com' · '9113-1475' · 'nevealves@hotmail.com' |
| `ie` | 4 (0%) | '03033866 2' · '030410363' · '030389895' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+34)_

### `ajusteestoque` — 1.663 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1663 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1663 (100%) | 1 |
| `id_localestoque` | 1663 (100%) | 1 |
| `id_produto` | 1663 (100%) | 100000 · 100004 · 100006 |
| `id_usuario` | 1663 (100%) | 1 |
| `estoque_desejado` | 1663 (100%) | 1.000 · 6.000 · 3.000 |
| `diferenca` | 1663 (100%) | 1.000 · 6.000 · 3.000 |
| `data_hora` | 1663 (100%) | '2024-04-12 16:09:39' |
| `obs` | 1663 (100%) | 'MIGRACAO' |
| `status` | 1663 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 1.663 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1663 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1663 (100%) | 1 |
| `id_produto` | 1663 (100%) | 100000 · 100004 · 100006 |
| `id_localestoque` | 1663 (100%) | 1 |
| `quantidade` | 1663 (100%) | 1.000 · 6.000 · 3.000 |
| `datahora_alteracao` | 1663 (100%) | '2024-04-12 16:09:39' |

### `estoque` — 1.663 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1663 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1663 (100%) | 1 |
| `id_localestoque` | 1663 (100%) | 1 |
| `id_controle` | 1663 (100%) | 1 · 2 · 3 |
| `id_produto` | 1663 (100%) | 100000 · 100004 · 100006 |
| `quantidade` | 1663 (100%) | 1.000 · 6.000 · 3.000 |
| `data_hora` | 1663 (100%) | '2024-04-12 16:09:39' |
| `operacao` | 1663 (100%) | 'E' |
| `tipo` | 1663 (100%) | 'AE' |
| `descricao_tipo` | 1663 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1663 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fornecedor` — 296 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 296 (100%) | 1 · 2 · 3 |
| `id_empresa` | 296 (100%) | 1 |
| `id_estado` | 296 (100%) | 14 · 2 |
| `id_cidade` | 296 (100%) | 184 · 308 |
| `tipo` | 296 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 296 (100%) | 'SEL' · 'Outros' |
| `nome` | 296 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MAXEL-MOVEIS LTDA' |
| `fone` | 296 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 296 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 296 (100%) | '1' |
| `obs` | 294 (99%) | 'TELEFONE: \nFAX: \nCONTATO: \nMIGRACAO VISUAL COMERCIO' |
| `razao_social` | 2 (1%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `cnpj_cpf` | 2 (1%) | '00.000.000/0000-00' |
| `bairro` | 2 (1%) | 'SEM BAIRRO' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `cep`, `email_site`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2024-01-11 16:18:27' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `nome` | 23 (100%) | 'PADRAO' · 'BICICLETAS' · 'BRINQUEDOS' |
| `pode_gourmet` | 23 (100%) | 'SIM' |
| `datahora_alteracao` | 23 (100%) | '2024-01-11 16:18:27' · '2024-04-12 13:11:18' |
| `ativo` | 23 (100%) | 1 |

_Sempre vazias:_ `comissao`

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

### `pagar` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `id_usuario` | 16 (100%) | 1 |
| `id_empresa` | 16 (100%) | 1 |
| `id_pagamento` | 16 (100%) | 46 |
| `id_planocontas` | 16 (100%) | 128 |
| `id_fornecedor` | 16 (100%) | 105 · 165 · 72 |
| `id_contamovimento` | 16 (100%) | 1 |
| `tipo` | 16 (100%) | 'FP' |
| `status` | 16 (100%) | 'CA' |
| `documento` | 16 (100%) | '1' · '2' · '3' |
| `lancamento` | 16 (100%) | '2010-04-03' · '2010-04-12' · '2010-03-23' |
| `emissao` | 16 (100%) | '2010-04-03 14:47:19' · '2010-04-12 14:47:19' · '2010-03-23 14:47:19' |
| `vencimento` | 16 (100%) | '2010-05-03' · '2010-05-12' · '2010-04-22' |
| `parcela` | 16 (100%) | '1/1' |
| `valor_original` | 16 (100%) | 5744.970 · 3570.000 · 3604.000 |
| `valor` | 16 (100%) | 5744.970 · 3570.000 · 3604.000 |
| `historico` | 16 (100%) | 'MIGRACAO: 2024-04-12' |
| `valor_arec` | 16 (100%) | 5744.970 · 3570.000 · 3604.000 |
| `obs` | 16 (100%) | 'DESC: Compra de Produtos a prazo - Nota: 0000001  - Data:03 · 'DESC: Compra de Produtos a prazo - Nota: 0000002  - Data:12 · 'DESC: Compra de Produtos a prazo - Nota: 0000003  - Data:12 |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'AP' |
| `id_estado` | 2 (100%) | 14 · 2 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 15 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' |
| `cofins_saida` | 2 (100%) | '07' |
| `datahora_alteracao` | 2 (100%) | '2024-01-11 16:18:27' · '2024-04-12 16:09:59' |
| `ativo` | 2 (100%) | '1' |
| `ipi_cst` | 1 (50%) | '53' |
| `ipi_codigo_enquadramento` | 1 (50%) | '999' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

