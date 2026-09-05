# Gabarito — Unifar

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `unifar` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\UNIFAR` |
| Script de mapeamento | `2 - UNIFAR.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 96.715 |
| `ncm` | 10.689 |
| `ajusteestoque` | 8.343 |
| `estoque` | 8.343 |
| `estoquesaldo` | 8.343 |
| `receber` | 1.457 |
| `fabricante` | 1.272 |
| `cest` | 1.145 |
| `cliente` | 385 |
| `fornecedor` | 202 |
| `unidade` | 97 |
| `grupotributacao` | 8 |
| **TOTAL** | **136.999** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 96.715 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 96715 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 96715 (100%) | '0000000001' · '0000000002' · '0000000003' |
| `id_grupotributacao` | 96715 (100%) | 7 · 3 · 2 |
| `id_categoria` | 96715 (100%) | 1 |
| `id_cfop` | 96715 (100%) | 355 · 289 |
| `id_cst` | 96715 (100%) | 21 · 14 · 13 |
| `id_ncm` | 96715 (100%) | 235 · 586 · 582 |
| `id_cest` | 96715 (100%) | 1 · 66 · 67 |
| `id_fabricante` | 96715 (100%) | 458 · 357 · 373 |
| `id_fornecedor` | 96715 (100%) | 1 · 17 · 95 |
| `id_unidade` | 96715 (100%) | 4 · 23 · 25 |
| `id_subcategoria` | 96715 (100%) | 1 |
| `id_empresa` | 96715 (100%) | 1 |
| `pode_desconto` | 96715 (100%) | 'S' |
| `pode_fracionado` | 96715 (100%) | 'N' |
| `pode_balanca` | 96715 (100%) | 'N' |
| `pode_lote` | 96715 (100%) | 'N' |
| `pode_comissao` | 96715 (100%) | 'S' |
| `pode_lerpeso` | 96715 (100%) | 'N' |
| `pode_atualizarncm` | 96715 (100%) | 'S' |
| `datahora_cadastro` | 96715 (100%) | '2023-02-03 16:33:54' |
| `datahora_alteracao` | 96715 (100%) | '2023-02-03 16:34:02' · '2023-02-03 16:49:26' · '2023-02-03 16:47:47' |
| `qtd_embalagem` | 96715 (100%) | 1.000 |
| `tipo_produto` | 96715 (100%) | 'PRODUTO' |
| `ativo` | 96715 (100%) | '1' |
| `observacoes` | 96715 (100%) | '\nPRODUTO DE MIGRACAO: 2023-02-03 16:41:06' |
| `rms_med` | 96715 (100%) | '...-' · '1.1213.0350.001-5' · '1.0440.0005.002-1' |
| `med_podeatualizar` | 96715 (100%) | 'S' |
| `trib_pissaida` | 96715 (100%) | '99' |
| `trib_cofinssaida` | 96715 (100%) | '99' |
| `trib_genero` | 96715 (100%) | '25' · '33' · '30' |
| `nome` | 96714 (100%) | 'ALEITBOM INTEGRAL' · 'MINCOREX SAB 70G' · 'LASATRIN 20CPR' |
| `preco_venda` | 96670 (100%) | 3.300 · 4.380 · 15.790 |
| `codigo_barras` | 96507 (100%) | '7896242600176' · '7898391600014' · '7892984001516' |
| `preco_compra` | 90616 (94%) | 2.240 · 2.000 · 2.850 |
| `valor_compra` | 90616 (94%) | 2.240 · 2.000 · 2.850 |
| `preco_custo` | 90616 (94%) | 2.240 · 2.000 · 2.850 |
| `margem_lucro` | 75814 (78%) | 47.320 · 119.000 · 454.040 |
| `preco_venda3` | 25842 (27%) | 1.665 · 1.042 · 0.326 |
| `preco_venda2` | 25828 (27%) | 1.611 · 1.008 · 0.315 |
| `margem_lucro3` | 25081 (26%) | 32.140 · 31.900 · 30.400 |
| `margem_lucro2` | 24994 (26%) | 27.860 · 27.600 · 26.000 |
| `descricao` | 10641 (11%) | 'BENZOATO DE BENZILA' · 'PEROXIDO DE CARBAMIDA' · 'PSEUDOEFEDRINA + TRIPROLIDINA' |
| `estoque` | 8343 (9%) | 5.000 · 12.000 · 4.000 |
| `referencia` | 2219 (2%) | '7896641808609' · '7891104393104' · '7896026307826' |
| `preco_venda4` | 68 (0%) | 54.000 · 192.753 · 9.000 |
| `margem_lucro4` | 65 (0%) | 368.750 · 4320.940 · 38.680 |
| `tipo_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `trib_ipisaida` | 3 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`
 _(+19)_

### `ncm` — 10.689 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10689 (100%) | 1 · 2 · 3 |
| `codigo` | 10689 (100%) | '00000000' · '00100000' · '00100900' |
| `ativo` | 10689 (100%) | '1' |
| `vigenciainicio` | 10443 (98%) | '2022-11-20' |
| `vigenciafim` | 10443 (98%) | '2023-01-31' |
| `chave` | 10443 (98%) | 'BEA5CD' |
| `versao` | 10443 (98%) | '22.2.G' |
| `aliquota_estadual` | 10442 (98%) | 17.000 · 7.000 · 21.000 |
| `aliquota_nacional` | 10439 (98%) | 4.200 · 13.450 · 14.830 |
| `aliquota_internacional` | 10439 (98%) | 6.200 · 15.450 · 18.700 |
| `descricao` | 9603 (90%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (4%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 8.343 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8343 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8343 (100%) | 1 |
| `id_localestoque` | 8343 (100%) | 1 |
| `id_produto` | 8343 (100%) | 100041 · 100043 · 100046 |
| `id_usuario` | 8343 (100%) | 1 |
| `estoque_desejado` | 8343 (100%) | 5.000 · 12.000 · 4.000 |
| `diferenca` | 8343 (100%) | 5.000 · 12.000 · 4.000 |
| `data_hora` | 8343 (100%) | '2023-02-03 16:41:18' |
| `obs` | 8343 (100%) | 'MIGRACAO' |
| `status` | 8343 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 8.343 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8343 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8343 (100%) | 1 |
| `id_localestoque` | 8343 (100%) | 1 |
| `id_controle` | 8343 (100%) | 1 · 2 · 3 |
| `id_produto` | 8343 (100%) | 100041 · 100043 · 100046 |
| `quantidade` | 8343 (100%) | 5.000 · 12.000 · 4.000 |
| `data_hora` | 8343 (100%) | '2023-02-03 16:41:18' |
| `operacao` | 8343 (100%) | 'E' |
| `tipo` | 8343 (100%) | 'AE' |
| `descricao_tipo` | 8343 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 8343 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 8.343 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8343 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8343 (100%) | 1 |
| `id_produto` | 8343 (100%) | 100041 · 100043 · 100046 |
| `id_localestoque` | 8343 (100%) | 1 |
| `quantidade` | 8343 (100%) | 5.000 · 12.000 · 4.000 |
| `datahora_alteracao` | 8343 (100%) | '2023-02-03 16:41:18' |

### `receber` — 1.457 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1457 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1457 (100%) | 1 |
| `id_cliente` | 1457 (100%) | 36 · 48 · 53 |
| `id_usuario` | 1457 (100%) | 1 |
| `id_cobrador` | 1457 (100%) | 1 |
| `id_vendedor` | 1457 (100%) | 1 |
| `id_operador` | 1457 (100%) | 1 |
| `id_pagamento` | 1457 (100%) | 6 |
| `id_planocontas` | 1457 (100%) | 29 |
| `id_contamovimento` | 1457 (100%) | 1 |
| `id_convenio` | 1457 (100%) | 1 |
| `tipo` | 1457 (100%) | 'FD' |
| `status` | 1457 (100%) | 'CA' |
| `documento` | 1457 (100%) | '00' |
| `lancamento` | 1457 (100%) | '2008-11-18' · '2008-11-19' · '2008-11-20' |
| `emissao` | 1457 (100%) | '2008-11-18 23:59:59' · '2008-11-19 23:59:59' · '2008-11-20 23:59:59' |
| `vencimento` | 1457 (100%) | '2008-12-18' · '2008-12-19' · '2008-12-20' |
| `parcela` | 1457 (100%) | '1/1' |
| `valor_original` | 1457 (100%) | 17.640 · 6.000 · 7.610 |
| `historico` | 1457 (100%) | 'MIGRAÃÃO UNIFAR' |
| `n_documento` | 738 (51%) | '001000000000499' · '001000000001397' · '001000000009449' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `fabricante` — 1.272 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1272 (100%) | 1 · 2 · 3 |
| `nome` | 1272 (100%) | 'PADRAO' · 'DIVERSOS' · 'KANDA' |
| `datahora_alteracao` | 1272 (100%) | '2022-04-20 10:31:31' · '2023-02-03 15:40:45' |
| `ativo` | 1272 (100%) | '1' |

### `cest` — 1.145 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1145 (100%) | 1 · 2 · 3 |
| `cest` | 1145 (100%) | '0000000' · '0000100' · '0100100' |
| `ncm` | 1145 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1099 (96%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `cliente` — 385 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 385 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 385 (100%) | '9' |
| `nome` | 385 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MARISE TIAO' |
| `ativo` | 385 (100%) | '1' |
| `tipo` | 385 (100%) | 'F' · 'J' |
| `id_pais` | 385 (100%) | 34 |
| `id_estado` | 385 (100%) | 22 · 14 |
| `id_cidade` | 385 (100%) | 51 · 217 · 219 |
| `id_estado2` | 385 (100%) | 22 · 14 |
| `id_cidade2` | 385 (100%) | 51 · 217 · 219 |
| `id_empresa` | 385 (100%) | 1 |
| `data_cadastro` | 385 (100%) | '2019-09-25' · '2023-02-03' |
| `pode_aprazo` | 385 (100%) | 'S' |
| `pode_cartacobranca` | 385 (100%) | 'S' |
| `tabela_preco` | 385 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 385 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 385 (100%) | '(  )    -    ' |
| `avalista_cpf` | 384 (100%) | '   .   .   -  ' |
| `avalista_fone` | 384 (100%) | '(  )    -    ' |
| `numero` | 383 (99%) | 'SN' |
| `obs` | 383 (99%) | 'TEL: ()\nTEL 2: ()\nMIGRACAO UNIFAR: 2023-02-03 16:00:58' · 'TEL: (91)37812774\nTEL 2: ()\nMIGRACAO UNIFAR: 2023-02-03 1 · 'TEL: (91)81969351\nTEL 2: ()\nMIGRACAO UNIFAR: 2023-02-03 1 |
| `cep` | 306 (79%) | '68400000' · '64800000' · '68480000' |
| `endereco` | 300 (78%) | 'RUA VALDA VALENTE' · 'RUA CORONEL' · 'RUA CONEGO SIQUEIRA N2486' |
| `cpf_cnpj` | 239 (62%) | '00000000000' · '90724437215' · '36904384204' |
| `rg` | 210 (55%) | '4013533' · '6009586' · '10800820' |
| `bairro` | 85 (22%) | 'SANTA MARIA' · 'CENTRO' · 'BAIRRO NOVO' |
| `nascimento_adi` | 73 (19%) | '1983-05-03' · '1989-10-01' · '1996-03-07' |
| `apelido_adi` | 25 (6%) | 'JAIME' · 'PAI' · 'GABRIEL' |
| `sexo_adi` | 3 (1%) | ' ' |
| `estcivil_adi` | 3 (1%) | ' ' |
| `datahora_alteracao` | 3 (1%) | '2022-04-20 10:31:31' · '2023-02-03 16:47:03' |
| `pai_adi` | 2 (1%) | 'JOAO FRANCISCO CALDAS' · 'ANTONIO MEIRELES' |
| `mae_adi` | 2 (1%) | 'ELZARINA LOPES' · 'MARIA JOSE CORREA MEIRELES' |
| `razao_social` | 1 (0%) | 'IGREJA DO EVANGELIO QUADRANGULAR' |

_Sempre vazias:_ `ie`, `im`, `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+35)_

### `fornecedor` — 202 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 202 (100%) | 1 · 2 · 3 |
| `id_empresa` | 202 (100%) | 1 |
| `id_estado` | 202 (100%) | 14 · 1 · 6 |
| `id_cidade` | 202 (100%) | 184 · 217 · 112 |
| `tipo` | 202 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 202 (100%) | 'SEL' · 'Outros' |
| `nome` | 202 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AMAZONIA CELULAR' |
| `fone` | 202 (100%) | '(  )    -    ' |
| `fax` | 202 (100%) | '(  )    -    ' |
| `ativo` | 202 (100%) | '1' |
| `obs` | 200 (99%) | 'TEL: 12151000\nTEL 2: ' · 'TEL: 12253774\nTEL 2: ' · 'TEL: 85253111\nTEL 2: ' |
| `razao_social` | 172 (85%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AMAZONIA CELULAR S/A' |
| `cnpj_cpf` | 172 (85%) | '00.000.000/0000-00' · '02.340.278/0001-33' · '03.347.431/0001-17' |
| `endereco` | 147 (73%) | 'TRAV.RUI BARBOSA, 931 8Â§ ANDAR' · 'AV VISCONDE DE SOUZA FRANCO, 729-A' · 'RUA BENEDITO LEITE, 1238' |
| `ie` | 131 (65%) | '151974250' · '152071296' · '121151292' |
| `cep` | 114 (56%) | '66053260' · '66053000' · '68740000' |
| `bairro` | 49 (24%) | 'SEM BAIRRO' · 'CENTRO' · 'COQUEIRO' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`

### `unidade` — 97 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 97 (100%) | 1 · 2 · 3 |
| `descricao` | 97 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 97 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 97 (100%) | '2022-04-20 10:31:31' · '2023-02-03 15:46:04' |
| `ativo` | 97 (100%) | '1' |
| `nome` | 21 (22%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 8 (100%) | 'PA' |
| `id_estado` | 8 (100%) | 14 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 · 13 · 15 |
| `id_cfop` | 8 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `pis_saida` | 8 (100%) | '07' · '99' |
| `cofins_saida` | 8 (100%) | '07' · '99' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 7 (88%) | '30' · '64' · '33' |
| `icms_observacao_fiscal` | 7 (88%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

