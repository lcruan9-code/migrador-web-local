# Gabarito — Softline

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `softline` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SOFTLINE` |
| Script de mapeamento | `1 - SOFTLINE.txt` |
| Script de mapeamento | `3 - script SQL SERVER.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 34.692 |
| `ajusteestoque` | 16.601 |
| `estoque` | 16.601 |
| `estoquesaldo` | 16.601 |
| `ncm` | 10.559 |
| `receber` | 6.747 |
| `cest` | 1.192 |
| `cliente` | 97 |
| `fornecedor` | 44 |
| `unidade` | 40 |
| `categoria` | 25 |
| `grupotributacao` | 5 |
| `fabricante` | 2 |
| **TOTAL** | **103.206** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 34.692 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 34692 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 34692 (100%) | '1' · '2' · '3' |
| `nome` | 34692 (100%) | 'TAXA AGUA 20LT' · 'CREME ALISANTE ORIGEM MEL&AMENDOAS 90ML' · 'CREME ALISANTE ORIGEM FLORES&FRUTAS 90ML' |
| `id_grupotributacao` | 34692 (100%) | 5 · 3 · 2 |
| `id_categoria` | 34692 (100%) | 6 · 14 · 8 |
| `id_cfop` | 34692 (100%) | 355 · 289 |
| `id_cst` | 34692 (100%) | 10 · 5 · 1 |
| `id_ncm` | 34692 (100%) | 211 · 440 · 444 |
| `id_cest` | 34692 (100%) | 100 · 186 · 1 |
| `id_fabricante` | 34692 (100%) | 2 |
| `id_fornecedor` | 34692 (100%) | 1 |
| `id_unidade` | 34692 (100%) | 1 · 27 · 9 |
| `id_subcategoria` | 34692 (100%) | 1 |
| `id_empresa` | 34692 (100%) | 1 |
| `pode_desconto` | 34692 (100%) | 'S' |
| `pode_fracionado` | 34692 (100%) | 'N' · 'S' |
| `pode_balanca` | 34692 (100%) | 'N' · 'S' |
| `pode_lote` | 34692 (100%) | 'N' |
| `pode_comissao` | 34692 (100%) | 'S' |
| `pode_lerpeso` | 34692 (100%) | 'N' |
| `pode_atualizarncm` | 34692 (100%) | 'S' |
| `datahora_cadastro` | 34692 (100%) | '2017-06-06 21:05:30' · '2017-06-07 21:05:30' · '2019-02-15 21:05:30' |
| `datahora_alteracao` | 34692 (100%) | '2023-02-15 21:10:32' · '2023-02-15 21:19:04' |
| `preco_compra` | 34692 (100%) | 0.010 |
| `valor_compra` | 34692 (100%) | 0.010 |
| `preco_custo` | 34692 (100%) | 0.010 |
| `qtd_embalagem` | 34692 (100%) | 1.000 |
| `tipo_produto` | 34692 (100%) | 'PRODUTO' |
| `ativo` | 34692 (100%) | '1' |
| `observacoes` | 34692 (100%) | '\nPRODUTO DE MIGRACAO: 2023-02-15 21:12:41' |
| `rms_med` | 34692 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 34692 (100%) | 'S' |
| `trib_pissaida` | 34692 (100%) | '99' |
| `trib_cofinssaida` | 34692 (100%) | '99' |
| `trib_genero` | 34692 (100%) | '18' · '33' · '82' |
| `preco_venda` | 34672 (100%) | 1.500 · 13.200 · 8.250 |
| `margem_lucro` | 34417 (99%) | 14900.000 · 131900.000 · 82400.000 |
| `codigo_barras` | 32979 (95%) | '7896085813443' · '7896085813450' · '7896085813467' |
| `estoque` | 16601 (48%) | 46.000 · 6.000 · 2.000 |
| `referencia` | 1759 (5%) | '1' · '77896014123872' · '78914957' |
| `preco_venda2` | 363 (1%) | 7.430 · 2.050 · 3.510 |
| `margem_lucro2` | 363 (1%) | 74200.000 · 20400.000 · 35000.000 |
| `descricao` | 6 (0%) | ',' · '3' · '33' |
| `tipo_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+23)_

### `ajusteestoque` — 16.601 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16601 (100%) | 1 · 2 · 3 |
| `id_empresa` | 16601 (100%) | 1 |
| `id_localestoque` | 16601 (100%) | 1 |
| `id_produto` | 16601 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 16601 (100%) | 1 |
| `estoque_desejado` | 16601 (100%) | 46.000 · 6.000 · 2.000 |
| `diferenca` | 16601 (100%) | 46.000 · 6.000 · 2.000 |
| `data_hora` | 16601 (100%) | '2023-02-15 21:13:37' |
| `obs` | 16601 (100%) | 'MIGRACAO' |
| `status` | 16601 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 16.601 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16601 (100%) | 1 · 2 · 3 |
| `id_empresa` | 16601 (100%) | 1 |
| `id_localestoque` | 16601 (100%) | 1 |
| `id_controle` | 16601 (100%) | 1 · 2 · 3 |
| `id_produto` | 16601 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 16601 (100%) | 46.000 · 6.000 · 2.000 |
| `data_hora` | 16601 (100%) | '2023-02-15 21:13:37' |
| `operacao` | 16601 (100%) | 'E' |
| `tipo` | 16601 (100%) | 'AE' |
| `descricao_tipo` | 16601 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 16601 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 16.601 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16601 (100%) | 1 · 2 · 3 |
| `id_empresa` | 16601 (100%) | 1 |
| `id_produto` | 16601 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 16601 (100%) | 1 |
| `quantidade` | 16601 (100%) | 46.000 · 6.000 · 2.000 |
| `datahora_alteracao` | 16601 (100%) | '2023-02-15 21:13:38' |

### `ncm` — 10.559 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10559 (100%) | 1 · 2 · 3 |
| `codigo` | 10559 (100%) | '00000000' · '02013000' · '02021000' |
| `ativo` | 10559 (100%) | '1' |
| `vigenciainicio` | 10443 (99%) | '2022-11-20' |
| `vigenciafim` | 10443 (99%) | '2023-01-31' |
| `chave` | 10443 (99%) | 'BEA5CD' |
| `versao` | 10443 (99%) | '22.2.G' |
| `aliquota_estadual` | 10442 (99%) | 17.000 · 7.000 · 21.000 |
| `aliquota_nacional` | 10439 (99%) | 4.200 · 13.450 · 14.830 |
| `aliquota_internacional` | 10439 (99%) | 6.200 · 19.290 · 18.700 |
| `descricao` | 9659 (91%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `receber` — 6.747 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6747 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6747 (100%) | 1 |
| `id_cliente` | 6747 (100%) | 41 · 42 · 43 |
| `id_usuario` | 6747 (100%) | 1 |
| `id_cobrador` | 6747 (100%) | 1 |
| `id_vendedor` | 6747 (100%) | 1 |
| `id_operador` | 6747 (100%) | 1 |
| `id_pagamento` | 6747 (100%) | 6 |
| `id_planocontas` | 6747 (100%) | 28 |
| `id_contamovimento` | 6747 (100%) | 1 |
| `tipo` | 6747 (100%) | 'FD' |
| `status` | 6747 (100%) | 'CA' |
| `documento` | 6747 (100%) | '00' |
| `n_documento` | 6747 (100%) | '1' · '1206771/01-G' · '1208106/01' |
| `lancamento` | 6747 (100%) | '2021-03-29' · '2021-03-30' · '2021-03-31' |
| `emissao` | 6747 (100%) | '2021-03-29 23:59:59' · '2021-03-30 23:59:59' · '2021-03-31 23:59:59' |
| `vencimento` | 6747 (100%) | '2021-04-05' · '2021-05-05' · '2023-01-21' |
| `parcela` | 6747 (100%) | '1/1' |
| `valor_original` | 6747 (100%) | 16.540 · 23.200 · 7.790 |
| `historico` | 6747 (100%) | 'MIGRAÃÃO SOFTLINE\nREFERENTE A PARCELA 1/1 DA VENDA N.103 |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `cest` — 1.192 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1192 (100%) | 1 · 2 · 3 |
| `cest` | 1192 (100%) | '0000000' · '0100200' · '0100300' |
| `ncm` | 1192 (100%) | '00000000' · '3917' · '39181000' |
| `descricao` | 1191 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Protetores de caaamba' |

### `cliente` — 97 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 97 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 97 (100%) | '9' · '1' |
| `nome` | 97 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'BANCO SAFRA' |
| `tipo` | 97 (100%) | 'F' · 'J' |
| `id_pais` | 97 (100%) | 34 |
| `id_estado` | 97 (100%) | 22 · 14 |
| `id_cidade` | 97 (100%) | 51 · 184 · 172 |
| `id_estado2` | 97 (100%) | 22 · 14 |
| `id_cidade2` | 97 (100%) | 51 · 184 · 172 |
| `id_empresa` | 97 (100%) | 1 |
| `data_cadastro` | 97 (100%) | '2019-09-25' · '2023-02-15' · '2018-07-05' |
| `pode_aprazo` | 97 (100%) | 'S' |
| `pode_cartacobranca` | 97 (100%) | 'S' |
| `tabela_preco` | 97 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 97 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 97 (100%) | '(  )    -    ' |
| `avalista_cpf` | 95 (98%) | '   .   .   -  ' |
| `avalista_fone` | 95 (98%) | '(  )    -    ' |
| `obs` | 95 (98%) | 'TELEFONE COMERCIAL: \nTELEFONE: (0)0\n\nMIGRACAO SOFTILE: 2 |
| `ativo` | 94 (97%) | '1' |
| `numero` | 94 (97%) | 'SN' · '4979' · '0000' |
| `cep` | 93 (96%) | '68800000' · '66070080' · '66820000' |
| `cpf_cnpj` | 58 (60%) | '00000000000' · '77887280206' · '36884081287' |
| `endereco` | 57 (59%) | 'AVPRESIDENTEGETULIO' · 'PASSAG:LAMEDABRASIL' · 'XXXXXXXXXXXXXXXXXXX' |
| `bairro` | 56 (58%) | 'SANTA CRUZ' · 'CASTANHEIRA' · 'XXXXXXXXXXXXXXXXXXX' |
| `limite_credito` | 42 (43%) | 2000.000 · 3500.000 · 1500.000 |
| `rg` | 25 (26%) | '3983575' · '1989964' · '7905062' |
| `razao_social` | 14 (14%) | 'COLINA DIST DE PROD ALIMEIRELI MTZ' · 'OKAJIMA DISTRIBUICAO E COMERCIO LTDA' · 'TRIBUNAL DE JUSTICA DO ESTADO DO PARA' |
| `ie` | 9 (9%) | '152484647' · '152339884' · '151743134' |
| `referencia` | 8 (8%) | 'XXXXXXXXXXXXXXXXXX' · 'EM FRENTE O SAO LUIZ' · 'BOM JESUS' |
| `sexo_adi` | 4 (4%) | ' ' |
| `estcivil_adi` | 4 (4%) | ' ' |
| `datahora_alteracao` | 4 (4%) | '2022-04-20 10:31:31' · '2023-02-15 21:17:39' · '2023-02-15 21:17:37' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+36)_

### `fornecedor` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `id_empresa` | 44 (100%) | 1 |
| `id_estado` | 44 (100%) | 14 |
| `id_cidade` | 44 (100%) | 184 · 172 · 189 |
| `tipo` | 44 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 44 (100%) | 'SEL' · 'Outros' |
| `nome` | 44 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BANCO SAFRA' |
| `fone` | 44 (100%) | '(  )    -    ' |
| `fax` | 44 (100%) | '(  )    -    ' |
| `ativo` | 44 (100%) | '1' |
| `cep` | 42 (95%) | '68800000' · '66820000' · '68743070' |
| `obs` | 42 (95%) | 'TELEFONE COMERCIAL: \nTELEFONE: (0)0\nMIGRACAO SOFTLINE: 20 |
| `razao_social` | 6 (14%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COLINA DIST DE PROD ALIMEIRELI MTZ' |
| `cnpj_cpf` | 6 (14%) | '00.000.000/0000-00' · '07.436.513/0001-99' · '05.958.411/0001-08' |
| `bairro` | 6 (14%) | 'SEM BAIRRO' · 'SANTA CRUZ' · 'TENONE' |
| `endereco` | 5 (11%) | 'AVPRESIDENTEGETULIO' · 'ROD. AUGUSTO MONTENEGRO KM 9' · 'RUA CORONEL LEAL - DE 1006/1007 AO FIM' |
| `numero` | 4 (9%) | 'SN' · '912' · '00' |
| `ie` | 2 (5%) | '152484647' · '152339884' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 40 (100%) | '2022-04-20 10:31:31' · '2023-02-15 21:00:31' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 25 (62%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 25 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25 (100%) | 1 · 2 · 3 |
| `nome` | 25 (100%) | 'PADRAO' · 'ALIMENTOS' · 'BEBIDAS' |
| `datahora_alteracao` | 25 (100%) | '2022-04-20 10:31:31' · '2023-02-15 20:59:31' |
| `ativo` | 25 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGEM · '\|  CST 40  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGEM |
| `uf` | 5 (100%) | 'PA' |
| `id_estado` | 5 (100%) | 14 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 1 · 5 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' · '99' |
| `cofins_saida` | 5 (100%) | '07' · '99' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '33' · '38' · '18' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `fabricante` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'FABRICANTE PADRAO' |
| `datahora_alteracao` | 2 (100%) | '2022-04-20 10:31:31' · '2023-02-15 20:59:48' |
| `ativo` | 2 (100%) | '1' |

