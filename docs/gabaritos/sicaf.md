# Gabarito — Sicaf

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sicaf` |
| Grupo / origem | dbf |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SICAF` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SCRIPT UNIFICAÇÃO DE BANCOS.txt` |
| Script de mapeamento | `LicenseKey.txt` |
| Script de mapeamento | `SCRIPT COM A RECEBER ATUALIZADO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.356 |
| `produto` | 5.085 |
| `ajusteestoque` | 4.459 |
| `estoque` | 4.459 |
| `estoquesaldo` | 4.459 |
| `receber` | 1.319 |
| `cest` | 1.161 |
| `cliente` | 486 |
| `fornecedor` | 435 |
| `pagar` | 262 |
| `fabricante` | 218 |
| `unidade` | 44 |
| `categoria` | 27 |
| `grupotributacao` | 3 |
| **TOTAL** | **32.773** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.356 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10356 (100%) | 1 · 2 · 3 |
| `codigo` | 10356 (100%) | '00000000' · '22011000' · '25174100' |
| `ativo` | 10356 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 16.390 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 22.070 · 11.380 |
| `aliquota_estadual` | 10336 (100%) | 17.000 · 7.000 · 12.000 |
| `descricao` | 9927 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '02' · '01' · '11' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 5.085 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5085 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 5085 (100%) | '4' · '5' · '8' |
| `nome` | 5085 (100%) | 'COBOGO CONCRETO 26X26X10' · 'AREIA EM LATA / MINIMO 25LATAS' · 'ABRAC SF 8MM 2 INCA' |
| `id_grupotributacao` | 5085 (100%) | 3 · 2 |
| `id_categoria` | 5085 (100%) | 1 · 16 · 8 |
| `id_cfop` | 5085 (100%) | 355 · 289 |
| `id_cst` | 5085 (100%) | 21 · 14 |
| `id_ncm` | 5085 (100%) | 156 · 144 · 264 |
| `id_cest` | 5085 (100%) | 68 · 158 · 1 |
| `id_fabricante` | 5085 (100%) | 1 · 9 · 4 |
| `id_fornecedor` | 5085 (100%) | 1 · 74 · 73 |
| `id_unidade` | 5085 (100%) | 44 · 1 · 37 |
| `id_subcategoria` | 5085 (100%) | 1 |
| `id_empresa` | 5085 (100%) | 1 |
| `pode_desconto` | 5085 (100%) | 'S' |
| `pode_fracionado` | 5085 (100%) | 'N' · 'S' |
| `pode_balanca` | 5085 (100%) | 'N' |
| `pode_lote` | 5085 (100%) | 'N' |
| `pode_comissao` | 5085 (100%) | 'N' |
| `pode_lerpeso` | 5085 (100%) | 'N' |
| `pode_atualizarncm` | 5085 (100%) | 'N' |
| `datahora_cadastro` | 5085 (100%) | '2022-09-20 16:52:41' · '2019-02-13 14:06:31' · '2022-04-10 14:06:31' |
| `datahora_alteracao` | 5085 (100%) | '2022-09-20 16:52:41' · '2022-09-20 17:18:21' · '2022-09-20 17:17:47' |
| `qtd_embalagem` | 5085 (100%) | 1.000 |
| `tipo_produto` | 5085 (100%) | 'PRODUTO' |
| `ativo` | 5085 (100%) | '1' |
| `observacoes` | 5085 (100%) | '\nPRODUTO DE MIGRACAO: 2022-09-20 16:53:00' |
| `rms_med` | 5085 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 5085 (100%) | 'S' |
| `trib_pissaida` | 5085 (100%) | '06' · '99' |
| `trib_cofinssaida` | 5085 (100%) | '06' · '99' |
| `trib_genero` | 5085 (100%) | '69' · '68' · '83' |
| `preco_venda` | 5073 (100%) | 6.500 · 2.000 · 7.000 |
| `preco_venda2` | 4518 (89%) | 7.150 · 2.200 · 7.700 |
| `estoque` | 4459 (88%) | 6.000 · 1721.000 · 32.000 |
| `preco_compra` | 4040 (79%) | 1.500 · 4.000 · 36.850 |
| `valor_compra` | 4040 (79%) | 1.500 · 4.000 · 36.850 |
| `preco_custo` | 4040 (79%) | 1.500 · 4.000 · 36.850 |
| `margem_lucro` | 4016 (79%) | 33.330 · 75.000 · 103.530 |
| `margem_lucro2` | 3475 (68%) | 46.670 · 92.500 · 123.880 |
| `referencia` | 613 (12%) | 'ATC' · 'INCA' · 'MULTISUL' |
| `preco_venda3` | 16 (0%) | 23.280 · 40.000 · 95.060 |
| `margem_lucro3` | 13 (0%) | 85.350 · 70.430 · 35.800 |
| `tipo_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `codigo_barras`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+23)_

### `ajusteestoque` — 4.459 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4459 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4459 (100%) | 1 |
| `id_localestoque` | 4459 (100%) | 1 |
| `id_produto` | 4459 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 4459 (100%) | 1 |
| `estoque_desejado` | 4459 (100%) | 6.000 · 1721.000 · 32.000 |
| `diferenca` | 4459 (100%) | 6.000 · 1721.000 · 32.000 |
| `data_hora` | 4459 (100%) | '2022-09-20 16:53:08' |
| `obs` | 4459 (100%) | 'MIGRACAO' |
| `status` | 4459 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 4.459 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4459 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4459 (100%) | 1 |
| `id_localestoque` | 4459 (100%) | 1 |
| `id_controle` | 4459 (100%) | 1 · 2 · 3 |
| `id_produto` | 4459 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 4459 (100%) | 6.000 · 1721.000 · 32.000 |
| `data_hora` | 4459 (100%) | '2022-09-20 16:53:08' |
| `operacao` | 4459 (100%) | 'E' |
| `tipo` | 4459 (100%) | 'AE' |
| `descricao_tipo` | 4459 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4459 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.459 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4459 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4459 (100%) | 1 |
| `id_produto` | 4459 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 4459 (100%) | 1 |
| `quantidade` | 4459 (100%) | 6.000 · 1721.000 · 32.000 |
| `datahora_alteracao` | 4459 (100%) | '2022-09-20 16:53:09' |

### `receber` — 1.319 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1319 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1319 (100%) | 1 |
| `id_cliente` | 1319 (100%) | 661 · 11 · 282 |
| `id_usuario` | 1319 (100%) | 1 |
| `id_cobrador` | 1319 (100%) | 1 |
| `id_vendedor` | 1319 (100%) | 1 |
| `id_operador` | 1319 (100%) | 1 |
| `id_pagamento` | 1319 (100%) | 6 |
| `id_planocontas` | 1319 (100%) | 29 |
| `id_contamovimento` | 1319 (100%) | 1 |
| `id_convenio` | 1319 (100%) | 1 |
| `tipo` | 1319 (100%) | 'FD' |
| `status` | 1319 (100%) | 'CA' |
| `documento` | 1319 (100%) | '00' |
| `lancamento` | 1319 (100%) | '2012-01-06' · '2008-01-16' · '2015-02-11' |
| `emissao` | 1319 (100%) | '2012-01-06 16:51:13' · '2008-01-16 16:51:13' · '2015-02-11 16:51:13' |
| `vencimento` | 1319 (100%) | '2012-01-31' · '2008-02-15' · '2014-12-10' |
| `parcela` | 1319 (100%) | '1/1' · '3/3' · '6/6' |
| `historico` | 1319 (100%) | 'MIGRACAO SIAF:  2022-09-20 16:51:13' |
| `obs` | 1319 (100%) | 'LANC:  9\nJUROS:  R$0.00\nOBS:           0\nVENDA:  50105' · 'LANC:  10\nJUROS:  R$0.00\nOBS:           0\nVENDA:  463' · 'LANC:  13\nJUROS:  R$0.00\nOBS:           0\nVENDA:  172143 |
| `valor_original` | 1318 (100%) | 2300.000 · 50.000 · 4500.000 |
| `n_documento` | 1308 (99%) | '50105' · '463' · '172143' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.161 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1161 (100%) | 1 · 2 · 3 |
| `cest` | 1161 (100%) | '0000000' · '0100300' · '0100500' |
| `ncm` | 1161 (100%) | '00000000' · '39181000' · '39263000' |
| `descricao` | 1161 (100%) | 'PADRAO' · 'Protetores de caaamba' · 'Frisos, decalques, molduras e acabamentos' |

### `cliente` — 486 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 486 (100%) | 1 · 2 · 4 |
| `ie_indicador` | 486 (100%) | '9' |
| `nome` | 486 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MARLON FARIA BARROS' |
| `ativo` | 486 (100%) | '1' |
| `tipo` | 486 (100%) | 'F' · 'J' |
| `id_pais` | 486 (100%) | 34 |
| `id_estado` | 486 (100%) | 22 · 1 · 24 |
| `id_cidade` | 486 (100%) | 51 · 124 · 112 |
| `id_estado2` | 486 (100%) | 22 · 1 · 24 |
| `id_cidade2` | 486 (100%) | 51 · 124 · 112 |
| `id_empresa` | 486 (100%) | 1 |
| `data_cadastro` | 486 (100%) | '2019-09-25' · '2022-09-20' |
| `pode_aprazo` | 486 (100%) | 'S' |
| `pode_cartacobranca` | 486 (100%) | 'S' |
| `tabela_preco` | 486 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 486 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 486 (100%) | '(  )    -    ' |
| `numero` | 483 (99%) | '60' · 'SN' · '594' |
| `avalista_cpf` | 481 (99%) | '   .   .   -  ' |
| `avalista_fone` | 481 (99%) | '(  )    -    ' |
| `obs` | 477 (98%) | 'CONTATO:  \nOBS:  \n\nMIGRACAO SIAF:  2022-09-20 17:09:51' · 'CONTATO:  35332465\nOBS:  \n\nMIGRACAO SIAF:  2022-09-20 17 · 'CONTATO:  ( XX  )                                      9926 |
| `limite_credito` | 438 (90%) | 5000.000 · 1000.000 · 1500.000 |
| `endereco` | 411 (85%) | 'FRANCISCO XAVIER,' · 'RUA RIO BRANCO,' · 'RAUL GÃES' |
| `bairro` | 372 (77%) | 'NOVA ERA' · 'ALVORADA II' · 'ITAUNA' |
| `cpf_cnpj` | 371 (76%) | '00000000000' · '07371420225' · '26054663291' |
| `cep` | 320 (66%) | '69153000' · '69151210' · '69153010' |
| `apelido_Adi` | 208 (43%) | 'MARLON FARIA BARROS' · 'AUTO PEÃAS E OFICINA CLAUDIA' · 'FRANCISCO NEWTON' |
| `razao_social` | 208 (43%) | 'PRECISA ASSESSORIA E CONSULTORIA CONTABIL L' · 'MATOS SERVICOS E REPRESENTACOES LTDA' · 'CAMARA MUNICIPAL DE PARINTINS' |
| `rg` | 140 (29%) | '44289 SSP' · '04.273.156 0' · '228167 0' |
| `ie` | 109 (22%) | 'ISENTO' · '04.147.673 5' · '042298296' |
| `sexo_adi` | 7 (1%) | ' ' |
| `estcivil_adi` | 7 (1%) | ' ' |
| `datahora_alteracao` | 7 (1%) | '2022-04-20 10:31:31' · '2022-09-20 17:18:12' · '2022-09-20 17:13:21' |

_Sempre vazias:_ `im`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+36)_

### `fornecedor` — 435 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 435 (100%) | 1 · 2 · 3 |
| `id_empresa` | 435 (100%) | 1 |
| `id_estado` | 435 (100%) | 14 · 1 · 24 |
| `id_cidade` | 435 (100%) | 184 · 124 · 3606 |
| `tipo` | 435 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 435 (100%) | 'SEL' · 'Outros' |
| `nome` | 435 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COMPRA ATERRO' |
| `fone` | 435 (100%) | '(  )    -    ' |
| `fax` | 435 (100%) | '(  )    -    ' |
| `ativo` | 435 (100%) | '1' |
| `obs` | 433 (100%) | 'FONE:  \nFAX:  \nCEL:   \n\nMIGRACAO SICAF:  2022-09-20 13: · 'FONE:  \nFAX:  ( xx  )25258000\nCEL:   \n\nMIGRACAO SICAF:  · 'FONE:  \nFAX:  ( xx19)21031954\nCEL:   \n\nMIGRACAO SICAF:  |
| `endereco` | 262 (60%) | 'ENGENHEIRO HANS GAISER, 26' · 'VIA ANHANGUERA KM 98' · 'RUA CAJURU, 746' |
| `bairro` | 223 (51%) | 'SEM BAIRRO' · 'CENTRO' · 'BOA VISTA' |
| `cep` | 209 (48%) | '13065900' · '03057900' · '36087000' |
| `cnpj_cpf` | 176 (40%) | '00.000.000/0000-00' · '45.990.181/0001-89' · '60.620.366/0001-95' |
| `razao_social` | 166 (38%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ROBERT BOSCH LTDA' |
| `ie` | 156 (36%) | '244.007.410.115' · '102456810111' · '272.069.212.115' |
| `email_site` | 24 (6%) | 'haga@haga.com.br' · '47-3802-2851 - FINANCEIRO' · 'jftrans@jftrans.com.br' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `pagar` — 262 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 262 (100%) | 1 · 2 · 3 |
| `id_usuario` | 262 (100%) | 1 |
| `id_empresa` | 262 (100%) | 1 |
| `id_pagamento` | 262 (100%) | 46 |
| `id_planocontas` | 262 (100%) | 108 |
| `id_fornecedor` | 262 (100%) | 457 · 152 · 526 |
| `id_contamovimento` | 262 (100%) | 1 |
| `tipo` | 262 (100%) | 'FP' |
| `status` | 262 (100%) | 'CA' |
| `documento` | 262 (100%) | '00' |
| `lancamento` | 262 (100%) | '2020-12-14' · '2022-01-06' · '2022-03-07' |
| `emissao` | 262 (100%) | '2020-12-14 14:39:51' · '2022-01-06 14:39:51' · '2022-03-07 14:39:51' |
| `vencimento` | 262 (100%) | '2022-10-20' · '2022-09-28' · '2023-06-05' |
| `parcela` | 262 (100%) | '2/2' · '11/11' · '7/7' |
| `valor_original` | 262 (100%) | 175.000 · 480.010 · 715.370 |
| `valor` | 262 (100%) | 175.000 · 480.010 · 715.370 |
| `historico` | 262 (100%) | 'PARCELAS' · 'MENSALIDADE' · 'MENSALIDADE CONDOMINIO' |
| `obs` | 262 (100%) | 'MIGRACAO SIAF:  2022-09-20 14:39:51\n\nCONTA:  DESPESAS LOJ · 'MIGRACAO SIAF:  2022-09-20 14:39:51\n\nCONTA:  FORNECEDOR\n · 'MIGRACAO SIAF:  2022-09-20 14:39:51\n\nCONTA:  DESPESAS DIV |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fabricante` — 218 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 218 (100%) | 1 · 2 · 3 |
| `nome` | 218 (100%) | 'PADRAO' · 'DECA' · 'ICASA' |
| `datahora_alteracao` | 218 (100%) | '2022-04-20 10:31:31' · '2022-09-20 12:46:44' |
| `ativo` | 218 (100%) | '1' |

### `unidade` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `descricao` | 44 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 44 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 44 (100%) | '2022-04-20 10:31:31' · '2022-09-20 12:43:02' |
| `ativo` | 44 (100%) | '1' |
| `nome` | 21 (48%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 27 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 27 (100%) | 1 · 2 · 3 |
| `nome` | 27 (100%) | 'PADRAO' · 'ACESSORIO' · 'BANHEIRO' |
| `datahora_alteracao` | 27 (100%) | '2022-04-20 10:31:31' · '2022-09-20 12:49:07' |
| `ativo` | 27 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 06 * 06  /  ORIGE |
| `uf` | 3 (100%) | 'PA' |
| `id_estado` | 3 (100%) | 14 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 21 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `pis_saida` | 3 (100%) | '07' · '99' · '06' |
| `cofins_saida` | 3 (100%) | '07' · '99' · '06' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '73' · '69' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

