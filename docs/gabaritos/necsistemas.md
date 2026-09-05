# Gabarito — NEC Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `necsistemas` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\NEC SISTEMAS` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.458 |
| `produto` | 2.521 |
| `ajusteestoque` | 2.317 |
| `estoquesaldo` | 2.317 |
| `estoque` | 2.317 |
| `cest` | 1.228 |
| `cliente` | 525 |
| `fornecedor` | 146 |
| `fabricante` | 141 |
| `receber` | 95 |
| `pagar` | 63 |
| `unidade` | 36 |
| `grupotributacao` | 3 |
| **TOTAL** | **22.167** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.458 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10458 (100%) | 1 · 2 · 3 |
| `codigo` | 10458 (100%) | '00000000' · '25041000' · '25059000' |
| `aliquota_estadual` | 10458 (100%) | 17.500 · 2.000 · 25.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `ativo` | 10458 (100%) | '1' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.500 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 11.570 · 15.450 |
| `descricao` | 10211 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 2.521 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2521 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 2521 (100%) | '000002' · '000003' · '000004' |
| `nome` | 2521 (100%) | 'PISO CERAMICO RET. NAPOLI /600782 MATE ACET 60X60CM EXTRA' · 'PISO CERAMICO RET. ABSOLUT GRIS ACET 60X60CM EXTR' · 'REVESTIMENTO SEMI GRES AGATA GRIS BRILHO LISO 45X90 EXTRA' |
| `id_grupotributacao` | 2521 (100%) | 2 · 3 |
| `id_categoria` | 2521 (100%) | 1 |
| `id_cfop` | 2521 (100%) | 289 |
| `id_cst` | 2521 (100%) | 15 · 22 |
| `id_ncm` | 2521 (100%) | 113 · 23 · 227 |
| `id_cest` | 2521 (100%) | 33 · 1 · 53 |
| `id_fabricante` | 2521 (100%) | 76 · 85 · 127 |
| `id_fornecedor` | 2521 (100%) | 6 · 7 · 15 |
| `id_unidade` | 2521 (100%) | 1 |
| `id_subcategoria` | 2521 (100%) | 1 |
| `id_empresa` | 2521 (100%) | 1 |
| `pode_desconto` | 2521 (100%) | 'S' |
| `pode_fracionado` | 2521 (100%) | 'S' · 'N' |
| `pode_balanca` | 2521 (100%) | 'S' · 'N' |
| `pode_lote` | 2521 (100%) | 'N' |
| `pode_comissao` | 2521 (100%) | 'S' |
| `pode_lerpeso` | 2521 (100%) | 'N' |
| `pode_atualizarncm` | 2521 (100%) | 'S' |
| `datahora_cadastro` | 2521 (100%) | '2024-02-16 12:10:56' |
| `datahora_alteracao` | 2521 (100%) | '2024-02-16 12:10:57' · '2024-02-16 12:55:21' · '2024-02-16 12:55:17' |
| `qtd_embalagem` | 2521 (100%) | 1.000 |
| `tipo_produto` | 2521 (100%) | 'PRODUTO' |
| `ativo` | 2521 (100%) | '1' |
| `observacoes` | 2521 (100%) | '\nPRODUTO DE MIGRACAO: 2024-02-16 12:11:07' |
| `rms_med` | 2521 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 2521 (100%) | 'S' |
| `trib_pissaida` | 2521 (100%) | '49' |
| `trib_cofinssaida` | 2521 (100%) | '49' |
| `trib_genero` | 2521 (100%) | '69' · '32' · '85' |
| `preco_compra` | 2517 (100%) | 25.227 · 37.440 · 26.815 |
| `valor_compra` | 2517 (100%) | 25.227 · 37.440 · 26.815 |
| `preco_custo` | 2517 (100%) | 25.227 · 37.440 · 26.815 |
| `custo_medio` | 2511 (100%) | 25.227 · 37.440 · 26.815 |
| `preco_venda` | 2506 (99%) | 45.868 · 68.073 · 48.754 |
| `margem_lucro` | 2505 (99%) | 81.820 · 91.190 · 90.770 |
| `estoque` | 2317 (92%) | 177.500 · 5.000 · 45.360 |
| `codigo_barras` | 2231 (88%) | '07899695230372' · '07899695229819' · '07899695233793' |
| `referencia` | 19 (1%) | '17891200008053' · '17898059547146' · '17891117022395' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`
 _(+33)_

### `ajusteestoque` — 2.317 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2317 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2317 (100%) | 1 |
| `id_localestoque` | 2317 (100%) | 1 |
| `id_produto` | 2317 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 2317 (100%) | 1 |
| `estoque_desejado` | 2317 (100%) | 177.500 · 5.000 · 45.360 |
| `diferenca` | 2317 (100%) | 177.500 · 5.000 · 45.360 |
| `data_hora` | 2317 (100%) | '2024-02-16 12:11:17' |
| `obs` | 2317 (100%) | 'MIGRACAO' |
| `status` | 2317 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 2.317 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2317 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2317 (100%) | 1 |
| `id_produto` | 2317 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 2317 (100%) | 1 |
| `quantidade` | 2317 (100%) | 177.500 · 5.000 · 45.360 |
| `datahora_alteracao` | 2317 (100%) | '2024-02-16 12:11:17' |

### `estoque` — 2.317 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2317 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2317 (100%) | 1 |
| `id_localestoque` | 2317 (100%) | 1 |
| `id_controle` | 2317 (100%) | 1 · 2 · 3 |
| `id_produto` | 2317 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 2317 (100%) | 177.500 · 5.000 · 45.360 |
| `data_hora` | 2317 (100%) | '2024-02-16 12:11:17' |
| `operacao` | 2317 (100%) | 'E' |
| `tipo` | 2317 (100%) | 'AE' |
| `descricao_tipo` | 2317 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2317 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.228 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1228 (100%) | 1 · 2 · 3 |
| `cest` | 1228 (100%) | '0000000' · '0107800' · '0109000' |
| `ncm` | 1228 (100%) | '00000000' · '902610' · '39191000' |
| `descricao` | 1228 (100%) | 'PADRAO' · 'Medidores de navel; Medidores de vazao' · 'Fitas, tiras, adesivos, autocolantes, de plastico, refletor |

### `cliente` — 525 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 525 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 525 (100%) | '9' |
| `nome` | 525 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'LENE' |
| `numero` | 525 (100%) | 'SN' |
| `ativo` | 525 (100%) | '1' |
| `tipo` | 525 (100%) | 'F' · 'J' |
| `id_pais` | 525 (100%) | 34 |
| `id_estado` | 525 (100%) | 22 · 16 · 17 |
| `id_cidade` | 525 (100%) | 51 · 49 · 1532 |
| `id_estado2` | 525 (100%) | 22 · 16 · 17 |
| `id_cidade2` | 525 (100%) | 51 · 49 · 1532 |
| `id_empresa` | 525 (100%) | 1 |
| `data_cadastro` | 525 (100%) | '2019-09-25' · '2024-02-16' |
| `datahora_alteracao` | 525 (100%) | '2024-01-11 16:18:27' · '2024-02-16 12:10:48' · '2024-02-16 12:55:04' |
| `pode_aprazo` | 525 (100%) | 'S' |
| `pode_cartacobranca` | 525 (100%) | 'S' |
| `tabela_preco` | 525 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 525 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 525 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 523 (100%) | '00000000000' · '91453534253' · '60707429234' |
| `avalista_cpf` | 523 (100%) | '   .   .   -  ' |
| `avalista_fone` | 523 (100%) | '(  )    -    ' |
| `bairro` | 523 (100%) | 'LAGOINHA' · 'CONCEICAO' · 'TANCREDO NEVESÂ ' |
| `numero_cartao` | 523 (100%) | '4' · '5' · '7' |
| `cep` | 518 (99%) | '76800000' · '76829618' · '55040145' |
| `endereco` | 513 (98%) | 'RUA FELIPE LACUTE' · 'AV JOAO SOARES MACHADO 01' · 'RUA MURIAE 11083' |
| `apelido_adi` | 82 (16%) | 'DINO' · 'PREVINITTI SEGURANCA' · 'DEVIS' |
| `razao_social` | 62 (12%) | 'LUZARTE ESTRELA LTDA' · 'HAILON RAMOS DE SOUZA 00827701233' · 'MARTINS LOG TRANSPORTES E MATERIAL DE CONSTRUCAO LTDA' |
| `rg` | 20 (4%) | '939609' · '542356' · '1431203' |
| `sexo_adi` | 4 (1%) | ' ' |
| `estcivil_adi` | 4 (1%) | ' ' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`
 _(+39)_

### `fornecedor` — 146 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 146 (100%) | 1 · 2 · 3 |
| `id_empresa` | 146 (100%) | 1 |
| `id_estado` | 146 (100%) | 14 · 22 · 9 |
| `id_cidade` | 146 (100%) | 184 · 49 · 5318 |
| `tipo` | 146 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 146 (100%) | 'SEL' · 'Outros' |
| `nome` | 146 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'GERAL' |
| `fone` | 146 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `fax` | 146 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `ativo` | 146 (100%) | '1' |
| `cnpj_cpf` | 144 (99%) | '00.000.000/0000-00' · '00.394.460/0058-87' · '000.000.000-00' |
| `ie` | 114 (78%) | 'ISENTO' · '417.225.510.116' · '146587325117' |
| `razao_social` | 108 (74%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'GERAL' |
| `bairro` | 2 (1%) | 'SEM BAIRRO' |

_Sempre vazias:_ `id_planocontas`, `endereco`, `numero`, `cep`, `email_site`, `obs`

### `fabricante` — 141 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 141 (100%) | 1 · 2 · 3 |
| `nome` | 141 (100%) | 'PADRAO' · '3M' · 'ACEROSID' |
| `datahora_alteracao` | 141 (100%) | '2024-01-11 16:18:27' · '2024-02-16 11:12:03' |
| `ativo` | 141 (100%) | '1' |

### `receber` — 95 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 95 (100%) | 1 · 2 · 3 |
| `id_empresa` | 95 (100%) | 1 |
| `id_cliente` | 95 (100%) | 12 · 27 · 32 |
| `id_usuario` | 95 (100%) | 1 |
| `id_cobrador` | 95 (100%) | 1 |
| `id_vendedor` | 95 (100%) | 1 |
| `id_operador` | 95 (100%) | 1 |
| `id_pagamento` | 95 (100%) | 6 |
| `id_planocontas` | 95 (100%) | 28 |
| `id_contamovimento` | 95 (100%) | 1 |
| `tipo` | 95 (100%) | 'FD' |
| `status` | 95 (100%) | 'CA' |
| `documento` | 95 (100%) | '00' |
| `n_documento` | 95 (100%) | '491/C1/004' · '1384/C1/002' · '1858/C1/001' |
| `lancamento` | 95 (100%) | '2023-09-02' · '2023-10-31' · '2023-12-04' |
| `emissao` | 95 (100%) | '2023-09-02 11:56:35' · '2023-10-31 11:56:35' · '2023-12-04 11:56:35' |
| `vencimento` | 95 (100%) | '2024-01-06' · '2024-01-09' · '2024-01-15' |
| `parcela` | 95 (100%) | '1/1' |
| `valor_original` | 95 (100%) | 71.210 · 102.600 · 52.000 |
| `historico` | 95 (100%) | 'MIGRACAO: 2024-02-16' |
| `obs` | 95 (100%) | 'DOC: 491/C1/004\nTIP: NP' · 'DOC: 1384/C1/002\nTIP: NP' · 'DOC: 1858/C1/001\nTIP: NP' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `pagar` — 63 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 63 (100%) | 1 · 2 · 3 |
| `id_usuario` | 63 (100%) | 1 |
| `id_empresa` | 63 (100%) | 1 |
| `id_pagamento` | 63 (100%) | 46 |
| `id_planocontas` | 63 (100%) | 108 |
| `id_fornecedor` | 63 (100%) | 95 · 39 · 26 |
| `id_contamovimento` | 63 (100%) | 1 |
| `tipo` | 63 (100%) | 'FP' |
| `status` | 63 (100%) | 'CA' |
| `documento` | 63 (100%) | '3' · '758621' · '46874' |
| `lancamento` | 63 (100%) | '2024-01-01' · '2023-09-20' · '2024-01-19' |
| `emissao` | 63 (100%) | '2024-01-01 12:09:18' · '2023-09-20 12:09:18' · '2024-01-19 12:09:18' |
| `vencimento` | 63 (100%) | '2024-03-10' · '2024-04-10' · '2024-05-10' |
| `parcela` | 63 (100%) | '2/2' · '3/3' · '4/4' |
| `historico` | 63 (100%) | 'MIGRACAO: 2024-02-16' |
| `obs` | 63 (100%) | 'FONECEDOR: CONTABILIDADE\nLANCAMENTO: 865\nSERIE: XX' · 'FONECEDOR: CONTABILIDADE\nLANCAMENTO: 866\nSERIE: XX' · 'FONECEDOR: CONTABILIDADE\nLANCAMENTO: 867\nSERIE: XX' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_original`, `valor`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2024-01-11 16:18:27' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGE · '\|  CST 500  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGE |
| `uf` | 3 (100%) | 'PA' · 'RO' |
| `id_estado` | 3 (100%) | 14 · 22 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 · 22 |
| `id_cfop` | 3 (100%) | 289 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `pis_saida` | 3 (100%) | '07' · '49' |
| `cofins_saida` | 3 (100%) | '07' · '49' |
| `datahora_alteracao` | 3 (100%) | '2024-01-11 16:18:27' · '2024-02-16 12:11:31' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '69' · '32' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (33%) | '53' |
| `ipi_codigo_enquadramento` | 1 (33%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

