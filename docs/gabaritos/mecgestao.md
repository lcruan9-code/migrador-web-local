# Gabarito — MEC Gestao

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `mecgestao` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MEC_GESTAO` |
| Script de mapeamento | `2 - SCRIPT 2 ATUALIZ (produtos foram em Excel).txt` |
| Script de mapeamento | `2 - SCRIPT JESSEI.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SCRIPT COM DEPENDENTES DE CLIENTES.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 10.727 |
| `ncm` | 10.530 |
| `ajusteestoque` | 5.176 |
| `estoque` | 5.176 |
| `estoquesaldo` | 5.176 |
| `cest` | 1.225 |
| `receber` | 808 |
| `cliente` | 582 |
| `fornecedor` | 263 |
| `pagar` | 164 |
| `fabricante` | 150 |
| `unidade` | 103 |
| `categoria` | 39 |
| `grupotributacao` | 4 |
| **TOTAL** | **40.123** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 10.727 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10727 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 10727 (100%) | '1' · '2' · '3' |
| `nome` | 10727 (100%) | 'ABRACADEIRA TIPO U 1' · 'ABRACADEIRA TIPO U 3' · 'ALICATE REBITADOR 10' |
| `descricao` | 10727 (100%) | 'ABRACADEIRA TIPO U 1 ZINCADA' · 'ABRACADEIRA TIPO U 1/2 ZINCADA' · 'ABRACADEIRA TIPO U 3/4 ZINCADA' |
| `id_grupotributacao` | 10727 (100%) | 3 · 4 · 2 |
| `id_categoria` | 10727 (100%) | 21 · 18 · 5 |
| `id_cfop` | 10727 (100%) | 289 · 355 |
| `id_cst` | 10727 (100%) | 14 · 21 |
| `id_ncm` | 10727 (100%) | 258 · 333 · 316 |
| `id_cest` | 10727 (100%) | 38 · 1 · 44 |
| `id_fabricante` | 10727 (100%) | 2 · 65 · 40 |
| `id_fornecedor` | 10727 (100%) | 1 · 8 · 22 |
| `id_unidade` | 10727 (100%) | 1 · 72 · 16 |
| `id_subcategoria` | 10727 (100%) | 1 |
| `id_empresa` | 10727 (100%) | 1 |
| `pode_desconto` | 10727 (100%) | 'S' |
| `pode_fracionado` | 10727 (100%) | 'N' · 'S' |
| `pode_balanca` | 10727 (100%) | 'N' · 'S' |
| `pode_lote` | 10727 (100%) | 'N' |
| `pode_comissao` | 10727 (100%) | 'S' |
| `pode_lerpeso` | 10727 (100%) | 'N' |
| `pode_atualizarncm` | 10727 (100%) | 'S' |
| `datahora_cadastro` | 10727 (100%) | '2020-05-16 18:11:29' · '2020-05-20 18:11:29' · '2020-06-04 18:11:29' |
| `datahora_alteracao` | 10727 (100%) | '2023-11-17 18:19:02' · '2023-11-17 18:23:24' |
| `qtd_embalagem` | 10727 (100%) | 1.000 |
| `tipo_produto` | 10727 (100%) | 'PRODUTO' |
| `observacoes` | 10727 (100%) | '\nPRODUTO DE MIGRACAO: 2023-11-17 18:20:17' |
| `rms_med` | 10727 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 10727 (100%) | 'S' |
| `trib_pissaida` | 10727 (100%) | '49' · '01' |
| `trib_cofinssaida` | 10727 (100%) | '49' |
| `trib_genero` | 10727 (100%) | '73' · '82' · '79' |
| `custo_medio` | 10682 (100%) | 0.123 · 0.050 · 0.230 |
| `preco_compra` | 10669 (99%) | 0.120 · 0.270 · 18.620 |
| `valor_compra` | 10669 (99%) | 0.120 · 0.270 · 18.620 |
| `preco_custo` | 10669 (99%) | 0.129 · 0.105 · 0.274 |
| `preco_venda` | 10642 (99%) | 0.530 · 0.580 · 0.780 |
| `margem_lucro` | 10573 (99%) | 310.850 · 452.380 · 184.670 |
| `ativo` | 6021 (56%) | '1' |
| `estoque_max` | 5345 (50%) | 100.000 · 50.000 · 12.000 |
| `estoque` | 5176 (48%) | 15.000 · 5.000 · 2.000 |
| `codigo_barras` | 4773 (44%) | '7893537000130' · '7898105774147' · '7891114008869' |
| `estoque_minimo` | 2962 (28%) | 20.000 · 2.000 · 4.000 |
| `referencia` | 1541 (14%) | '21000' · '102011MY' · '0 601 548 6D0' |
| `preco_venda2` | 29 (0%) | 4.340 · 101.330 · 11.030 |
| `margem_lucro2` | 10 (0%) | 55.720 · 0.050 · 0.090 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+26)_

### `ncm` — 10.530 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10530 (100%) | 1 · 2 · 3 |
| `codigo` | 10530 (100%) | '00000000' · '12099100' · '13019090' |
| `ativo` | 10530 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 19.000 · 5.600 · 7.000 |
| `vigenciainicio` | 10458 (99%) | '2023-08-20' |
| `vigenciafim` | 10458 (99%) | '2023-09-30' |
| `chave` | 10458 (99%) | '87CDAB' |
| `versao` | 10458 (99%) | '23.2.C' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 16.600 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 15.450 · 18.080 |
| `descricao` | 9933 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '02' · '01' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 5.176 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5176 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5176 (100%) | 1 |
| `id_localestoque` | 5176 (100%) | 1 |
| `id_produto` | 5176 (100%) | 100002 · 100004 · 100006 |
| `id_usuario` | 5176 (100%) | 1 |
| `estoque_desejado` | 5176 (100%) | 15.000 · 5.000 · 2.000 |
| `diferenca` | 5176 (100%) | 15.000 · 5.000 · 2.000 |
| `data_hora` | 5176 (100%) | '2023-11-17 18:20:54' |
| `obs` | 5176 (100%) | 'MIGRACAO' |
| `status` | 5176 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 5.176 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5176 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5176 (100%) | 1 |
| `id_localestoque` | 5176 (100%) | 1 |
| `id_controle` | 5176 (100%) | 1 · 2 · 3 |
| `id_produto` | 5176 (100%) | 100002 · 100004 · 100006 |
| `quantidade` | 5176 (100%) | 15.000 · 5.000 · 2.000 |
| `data_hora` | 5176 (100%) | '2023-11-17 18:20:54' |
| `operacao` | 5176 (100%) | 'E' |
| `tipo` | 5176 (100%) | 'AE' |
| `descricao_tipo` | 5176 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 5176 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 5.176 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5176 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5176 (100%) | 1 |
| `id_produto` | 5176 (100%) | 100002 · 100004 · 100006 |
| `id_localestoque` | 5176 (100%) | 1 |
| `quantidade` | 5176 (100%) | 15.000 · 5.000 · 2.000 |
| `datahora_alteracao` | 5176 (100%) | '2023-11-17 18:20:54' |

### `cest` — 1.225 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1225 (100%) | 1 · 2 · 3 |
| `cest` | 1225 (100%) | '0000000' · '0100700' · '0101300' |
| `ncm` | 1225 (100%) | '00000000' · '40169300' · '65061000' |
| `descricao` | 1224 (100%) | 'PADRAO' · 'Juntas, gaxetas e outros elementos com funaao semelhante de · 'Capacetes e artefatos de uso semelhante, de proteaao, para  |

### `receber` — 808 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 808 (100%) | 1 · 2 · 3 |
| `id_empresa` | 808 (100%) | 1 |
| `id_cliente` | 808 (100%) | 35 · 75 · 79 |
| `id_usuario` | 808 (100%) | 1 |
| `id_cobrador` | 808 (100%) | 1 |
| `id_vendedor` | 808 (100%) | 1 |
| `id_operador` | 808 (100%) | 1 |
| `id_pagamento` | 808 (100%) | 6 |
| `id_planocontas` | 808 (100%) | 28 |
| `id_contamovimento` | 808 (100%) | 1 |
| `id_convenio` | 808 (100%) | 1 |
| `tipo` | 808 (100%) | 'FD' |
| `status` | 808 (100%) | 'CA' |
| `documento` | 808 (100%) | '00' |
| `n_documento` | 808 (100%) | '101023' · '101044' · '101064' |
| `lancamento` | 808 (100%) | '2019-08-01' · '2019-08-02' · '2019-08-05' |
| `emissao` | 808 (100%) | '2019-08-01 18:16:07' · '2019-08-02 18:16:07' · '2019-08-05 18:16:07' |
| `vencimento` | 808 (100%) | '2019-08-31' · '2019-09-01' · '2019-09-04' |
| `parcela` | 808 (100%) | '1/1' · '2/2' · '3/3' |
| `historico` | 808 (100%) | 'MIGRACAO MEC GESTAO: 2023-11-17 18:16:07' |
| `obs` | 808 (100%) | 'CONTROLE: 80\nTIPO: PEDIDO\nUSUARIO: ' · 'CONTROLE: -2\nTIPO: PEDIDO\nUSUARIO: ' · 'CONTROLE: 10\nTIPO: PEDIDO\nUSUARIO: ' |
| `valor_original` | 803 (99%) | 23.060 · 12.500 · 100.000 |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 582 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 582 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 582 (100%) | '9' · '1' |
| `nome` | 582 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE A VISTA' |
| `tipo` | 582 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 582 (100%) | 34 · 78 |
| `id_estado` | 582 (100%) | 22 · 14 · 26 |
| `id_cidade` | 582 (100%) | 51 · 227 · 184 |
| `id_estado2` | 582 (100%) | 22 · 14 · 26 |
| `id_cidade2` | 582 (100%) | 51 · 227 · 184 |
| `id_empresa` | 582 (100%) | 1 |
| `data_cadastro` | 582 (100%) | '2019-09-25' · '2020-05-18' · '2021-03-26' |
| `pode_aprazo` | 582 (100%) | 'S' |
| `pode_cartacobranca` | 582 (100%) | 'S' |
| `tabela_preco` | 582 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 582 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 582 (100%) | '(  )    -    ' |
| `avalista_cpf` | 582 (100%) | '   .   .   -  ' |
| `avalista_fone` | 582 (100%) | '(  )    -    ' |
| `numero` | 581 (100%) | 'SN' · 'S N' · '86' |
| `endereco` | 580 (100%) | 'TAILANDIA' · 'TRAVESA OERAS 86 BAIRRO NOVO' · 'MONTE ALEGRE - DE 1091/1092 AO FIM' |
| `obs` | 580 (100%) | 'FONE-1: \nFAX: \nCELULAR: \nMIGRACAO MEC GESTAO: 2023-11-17 |
| `numero_cartao` | 580 (100%) | '1' · '2' · '3' |
| `cpf_cnpj` | 578 (99%) | '00000000000' · '99571269204' · '98046810991' |
| `ativo` | 578 (99%) | '1' |
| `cep` | 574 (99%) | '68695000' · '66030370' · '68507610' |
| `bairro` | 572 (98%) | 'TAILANDIA' · 'NOVO' · 'JURUNAS' |
| `nascimento_adi` | 533 (92%) | '1983-12-17' · '2015-11-26' · '1979-07-01' |
| `limite_credito` | 216 (37%) | 10.000 · 1000.000 · 400.000 |
| `referencia` | 213 (37%) | 'CASA B' · 'TV.MATAPI' · 'QUADRA 18' |
| `rg` | 201 (35%) | '5610644' · 'ISENTO' · '5546441' |
| `razao_social` | 71 (12%) | 'KIKI IND.E COMERCIO DE MADEIRAS LTDA' · 'ASSOCIACAO SUL DO PARA`' · 'MEC MAQUINAS EQUIPAMENTOS E CON. LTDA-ME' |
| `ie` | 60 (10%) | '15.235.440 9' · 'ISENTO' · '152740007' |
| `email_adi` | 18 (3%) | 'airtonzanuzzi@hotmail.com' · 'farmavida10.pa@hotmail..com' · 'comercial@gnflorestal.com.br' |
| `mae_adi` | 7 (1%) | 'JOANA DE OLIVEIRA' · 'FRANCISCA ALVES DE VSOUZA' · 'MARIA AMELIA LIMA' |
| `pai_adi` | 5 (1%) | 'CASTURINO PEREIRA' · 'MOISES GOMES ALCANTRA' · 'JOÃO RODRIGUES DA SILVA' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `datahora_alteracao` | 2 (0%) | '2023-07-06 09:38:33' |
| `conjuje` | 1 (0%) | 'ANA DE ALIVEIRA LIMA' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+30)_

### `fornecedor` — 263 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 263 (100%) | 1 · 2 · 3 |
| `id_empresa` | 263 (100%) | 1 |
| `id_estado` | 263 (100%) | 14 · 1 · 5 |
| `id_cidade` | 263 (100%) | 184 · 227 · 87 |
| `tipo` | 263 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 263 (100%) | 'SEL' · 'Outros' |
| `nome` | 263 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR APAGADO' |
| `fone` | 263 (100%) | '(  )     -   ' · '(  )    -    ' |
| `fax` | 263 (100%) | '(  )     -   ' · '(  )    -    ' |
| `ativo` | 263 (100%) | '1' |
| `obs` | 261 (99%) | 'FONE: \nFONE-2: \nFAX: \nCONTATO: \nMIGRACAO MEC GESTAO: 20 · 'FONE: 551129511500\nFONE-2: \nFAX: \nCONTATO: \nMIGRACAO ME |
| `cnpj_cpf` | 256 (97%) | '00.000.000/0000-00' · '61.143.632/0001-07' · '17.749.687/0001-65' |
| `razao_social` | 225 (86%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ALIANCA METALURGICA FECHADURAS E DOBRADICA' |
| `cep` | 222 (84%) | '02261900' · '68385000' · '32150245' |
| `endereco` | 189 (72%) | 'RUA FREIRE BASTOS' · 'V.M. MANOEL JACINTO C.JR, SN' · 'ROD. BR' |
| `bairro` | 150 (57%) | 'SEM BAIRRO' · 'JACANA' · 'TAPERA' |
| `ie` | 110 (42%) | '336520600111' · '115181823111' · '637272570110' |
| `email_site` | 2 (1%) | 'MANGUEIRASALIANCA@HOTMAIL.COM' · 'rochamateriais@outlook.com' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `pagar` — 164 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 164 (100%) | 1 · 2 · 3 |
| `id_usuario` | 164 (100%) | 1 |
| `id_empresa` | 164 (100%) | 1 |
| `id_pagamento` | 164 (100%) | 46 |
| `id_planocontas` | 164 (100%) | 108 |
| `id_fornecedor` | 164 (100%) | 171 · 75 · 108 |
| `id_contamovimento` | 164 (100%) | 1 |
| `tipo` | 164 (100%) | 'FP' |
| `status` | 164 (100%) | 'CA' |
| `documento` | 164 (100%) | '00' |
| `lancamento` | 164 (100%) | '2023-10-16' · '2023-09-07' · '2023-11-16' |
| `emissao` | 164 (100%) | '2023-10-16 18:13:47' · '2023-09-07 18:13:47' · '2023-11-16 18:13:47' |
| `vencimento` | 164 (100%) | '2023-11-28' · '2023-12-13' · '2023-11-06' |
| `parcela` | 164 (100%) | '1/1' · '4/7' · '5/7' |
| `valor_original` | 164 (100%) | 2163.320 · 2025.000 · 533.340 |
| `valor` | 164 (100%) | 2163.320 · 2025.000 · 533.340 |
| `historico` | 164 (100%) | 'MIGRACAO MEC GESTAO: 2023-11-17 18:13:47' |
| `obs` | 164 (100%) | 'DOC: 000789814004\nHISTORICO-1: \nHISTORICO-2: ' · 'DOC: 000789814005\nHISTORICO-1: \nHISTORICO-2: ' · 'DOC: 0126772602\nHISTORICO-1: \nHISTORICO-2: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fabricante` — 150 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 150 (100%) | 1 · 2 · 3 |
| `nome` | 150 (100%) | 'PADRAO' · 'PRODUTO NOVO' · 'MIRAGE' |
| `datahora_alteracao` | 150 (100%) | '2023-07-06 09:38:33' · '2023-11-17 18:04:42' |
| `ativo` | 150 (100%) | '1' |

### `unidade` — 103 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 103 (100%) | 1 · 2 · 3 |
| `descricao` | 103 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 103 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 103 (100%) | '2023-07-06 09:38:33' · '2023-11-17 18:06:41' |
| `ativo` | 103 (100%) | '1' |
| `nome` | 21 (20%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `nome` | 39 (100%) | 'PADRAO' · 'ABRACADEIRA' · 'ACABAMENTO' |
| `pode_gourmet` | 39 (100%) | 'SIM' |
| `datahora_alteracao` | 39 (100%) | '2023-07-06 09:38:33' · '2023-11-17 18:05:18' |
| `ativo` | 39 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 49  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGE |
| `uf` | 4 (100%) | 'PA' |
| `id_estado` | 4 (100%) | 14 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '01' · '49' |
| `cofins_saida` | 4 (100%) | '07' · '49' |
| `datahora_alteracao` | 4 (100%) | '2023-07-06 09:38:33' · '2023-11-17 18:22:36' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '84' · '73' · '39' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (25%) | '53' |
| `ipi_codigo_enquadramento` | 1 (25%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

