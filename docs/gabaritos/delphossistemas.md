# Gabarito — Delphos Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `delphossistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DELPHOS SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SISTEMA WHITELABEL - MESMO DESTAK E INFORTEC.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.467 |
| `produto` | 2.767 |
| `ajusteestoque` | 2.347 |
| `estoque` | 2.347 |
| `estoquesaldo` | 2.347 |
| `cest` | 1.258 |
| `receber` | 46 |
| `unidade` | 41 |
| `cliente` | 15 |
| `fornecedor` | 13 |
| `categoria` | 3 |
| `grupotributacao` | 3 |
| **TOTAL** | **21.654** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.467 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10467 (100%) | 1 · 2 · 3 |
| `codigo` | 10467 (100%) | '00000000' · '27101932' · '35061090' |
| `ativo` | 10467 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 19.000 · 8.800 · 7.000 |
| `vigenciainicio` | 10458 (100%) | '2023-05-20' |
| `vigenciafim` | 10458 (100%) | '2023-06-30' |
| `chave` | 10458 (100%) | 'FADD79' |
| `versao` | 10458 (100%) | '23.1.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 17.130 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 17.460 · 20.420 |
| `descricao` | 10380 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '03' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 2.767 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2767 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 2767 (100%) | '000001' · '000014' · '000022' |
| `nome` | 2767 (100%) | 'JUNTAS *** DIVERSO ***' · 'EMBREAGEM COMPLETA CG 2020 EMBUS' · 'CAMPANA EMBREAGEM EXT BIZ125 AUTOTEC' |
| `id_grupotributacao` | 2767 (100%) | 3 · 2 |
| `id_categoria` | 2767 (100%) | 1 |
| `id_cfop` | 2767 (100%) | 355 · 289 |
| `id_cst` | 2767 (100%) | 21 · 14 |
| `id_ncm` | 2767 (100%) | 1 · 78 · 48 |
| `id_cest` | 2767 (100%) | 1 · 18 · 13 |
| `id_fabricante` | 2767 (100%) | 1 |
| `id_fornecedor` | 2767 (100%) | 1 · 5 · 6 |
| `id_unidade` | 2767 (100%) | 1 · 39 · 17 |
| `id_subcategoria` | 2767 (100%) | 1 |
| `id_empresa` | 2767 (100%) | 1 |
| `pode_desconto` | 2767 (100%) | 'S' |
| `pode_fracionado` | 2767 (100%) | 'N' |
| `pode_balanca` | 2767 (100%) | 'N' |
| `pode_lote` | 2767 (100%) | 'N' |
| `pode_comissao` | 2767 (100%) | 'S' |
| `pode_lerpeso` | 2767 (100%) | 'N' |
| `pode_atualizarncm` | 2767 (100%) | 'S' |
| `datahora_cadastro` | 2767 (100%) | '2016-11-28 17:23:52' · '2019-06-17 17:23:52' · '2019-06-18 17:23:52' |
| `datahora_alteracao` | 2767 (100%) | '2023-06-23 17:32:23' · '2023-06-23 17:38:22' · '2023-06-23 17:38:31' |
| `qtd_embalagem` | 2767 (100%) | 1.000 |
| `tipo_produto` | 2767 (100%) | 'PRODUTO' |
| `ativo` | 2767 (100%) | '1' |
| `observacoes` | 2767 (100%) | '\nPRODUTO DE MIGRACAO: 2023-06-23 17:32:36' |
| `rms_med` | 2767 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 2767 (100%) | 'S' |
| `trib_pissaida` | 2767 (100%) | '99' |
| `trib_cofinssaida` | 2767 (100%) | '99' |
| `trib_genero` | 2767 (100%) | '00' · '87' · '84' |
| `preco_venda` | 2753 (99%) | 4.000 · 145.000 · 120.000 |
| `trib_ipisaida` | 2616 (95%) | '99' |
| `preco_compra` | 2447 (88%) | 72.500 · 302.000 · 16.140 |
| `valor_compra` | 2447 (88%) | 72.500 · 302.000 · 16.140 |
| `preco_custo` | 2447 (88%) | 72.500 · 302.000 · 16.140 |
| `margem_lucro` | 2432 (88%) | 100.000 · 35.760 · 98.270 |
| `estoque` | 2347 (85%) | 38.000 · 1.000 · 2.000 |
| `referencia` | 206 (7%) | '8620' · '2656' · '6062' |
| `preco_antigo` | 170 (6%) | 25.000 · 18.000 · 95.000 |
| `preco_venda2` | 18 (1%) | 38.000 · 32.000 · 28.000 |
| `margem_lucro2` | 17 (1%) | 216.210 · 11.600 · 64.500 |
| `preco_venda4` | 4 (0%) | 65.000 · 30.000 · 18.000 |
| `margem_lucro4` | 4 (0%) | 78.080 · 102.020 · 49.130 |
| `tipo_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `codigo_barras` | 2 (0%) | '9092' · '9822' |
| `estoque_minimo` | 1 (0%) | 2.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `qtd_minimapv4`, `desconto_max4`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+20)_

### `ajusteestoque` — 2.347 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2347 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2347 (100%) | 1 |
| `id_localestoque` | 2347 (100%) | 1 |
| `id_produto` | 2347 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 2347 (100%) | 1 |
| `estoque_desejado` | 2347 (100%) | 38.000 · 1.000 · 2.000 |
| `diferenca` | 2347 (100%) | 38.000 · 1.000 · 2.000 |
| `data_hora` | 2347 (100%) | '2023-06-23 17:33:49' |
| `obs` | 2347 (100%) | 'MIGRACAO' |
| `status` | 2347 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 2.347 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2347 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2347 (100%) | 1 |
| `id_localestoque` | 2347 (100%) | 1 |
| `id_controle` | 2347 (100%) | 1 · 2 · 3 |
| `id_produto` | 2347 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 2347 (100%) | 38.000 · 1.000 · 2.000 |
| `data_hora` | 2347 (100%) | '2023-06-23 17:33:49' |
| `operacao` | 2347 (100%) | 'E' |
| `tipo` | 2347 (100%) | 'AE' |
| `descricao_tipo` | 2347 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2347 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 2.347 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2347 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2347 (100%) | 1 |
| `id_produto` | 2347 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 2347 (100%) | 1 |
| `quantidade` | 2347 (100%) | 38.000 · 1.000 · 2.000 |
| `datahora_alteracao` | 2347 (100%) | '2023-06-23 17:33:49' |

### `cest` — 1.258 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1258 (100%) | 1 · 2 · 3 |
| `cest` | 1258 (100%) | '0000000' · '0100700' · '0101400' |
| `ncm` | 1258 (100%) | '00000000' · '40169300' · '6813' |
| `descricao` | 1257 (100%) | 'PADRAO' · 'Juntas, gaxetas e outros elementos com funaao semelhante de · 'Guarniaaes de fricaao (por exemplo, placas, rolos, tiras, s |

### `receber` — 46 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 46 (100%) | 1 · 2 · 3 |
| `id_empresa` | 46 (100%) | 1 |
| `id_cliente` | 46 (100%) | 2 · 4 · 16 |
| `id_usuario` | 46 (100%) | 1 |
| `id_cobrador` | 46 (100%) | 1 |
| `id_vendedor` | 46 (100%) | 1 |
| `id_operador` | 46 (100%) | 1 |
| `id_pagamento` | 46 (100%) | 6 |
| `id_planocontas` | 46 (100%) | 28 |
| `id_contamovimento` | 46 (100%) | 1 |
| `tipo` | 46 (100%) | 'FD' |
| `status` | 46 (100%) | 'CA' |
| `documento` | 46 (100%) | '00' |
| `n_documento` | 46 (100%) | '001723/1' · '001771/1' · '012187/1' |
| `lancamento` | 46 (100%) | '2022-01-28' · '2022-01-29' · '2022-11-02' |
| `emissao` | 46 (100%) | '2022-01-28 17:40:26' · '2022-01-29 17:40:26' · '2022-11-02 17:40:26' |
| `vencimento` | 46 (100%) | '2022-02-28' · '2022-12-02' · '2022-12-08' |
| `parcela` | 46 (100%) | '1/1' |
| `valor_original` | 46 (100%) | 378.000 · 118.000 · 1496.000 |
| `historico` | 46 (100%) | 'MIGRACAO INFORTEC: 2023-06-23 17:40:26' |
| `obs` | 46 (100%) | 'COD VENDA: 001723\nTIPO: CARTEIRA\nCUPOM: 000000' · 'COD VENDA: 001771\nTIPO: CARTEIRA\nCUPOM: 000000' · 'COD VENDA: 012187\nTIPO: CARTEIRA\nCUPOM: 000000' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 41 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 41 (100%) | 1 · 2 · 3 |
| `descricao` | 41 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 41 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 41 (100%) | '2022-04-20 10:31:31' · '2023-06-23 17:03:14' |
| `ativo` | 41 (100%) | '1' |
| `nome` | 21 (51%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 15 (100%) | '00000000000' · '18070349000165' · '23248804000100' |
| `ie_indicador` | 15 (100%) | '9' |
| `nome` | 15 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ESTANCIA BOI NA GROTA LTDA' |
| `ativo` | 15 (100%) | '1' |
| `tipo` | 15 (100%) | 'F' · 'J' |
| `id_pais` | 15 (100%) | 34 |
| `id_estado` | 15 (100%) | 22 · 14 |
| `id_cidade` | 15 (100%) | 51 · 260 · 217 |
| `id_estado2` | 15 (100%) | 22 · 14 |
| `id_cidade2` | 15 (100%) | 51 · 260 · 217 |
| `id_empresa` | 15 (100%) | 1 |
| `data_cadastro` | 15 (100%) | '2019-09-25' · '2022-02-10' · '2022-03-30' |
| `pode_aprazo` | 15 (100%) | 'S' |
| `pode_cartacobranca` | 15 (100%) | 'S' |
| `tabela_preco` | 15 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 15 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 15 (100%) | '(  )    -    ' |
| `avalista_cpf` | 13 (87%) | '   .   .   -  ' |
| `avalista_fone` | 13 (87%) | '(  )    -    ' |
| `cep` | 13 (87%) | '68473000' · '68485000' |
| `obs` | 13 (87%) | 'FONE-1: \nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO DESTAK SISTEM · 'FONE-1: (94)99193-0205\nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO · 'FONE-1: (94)99153-0870\nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO |
| `endereco` | 12 (80%) | 'ROD BR 230 TRANSAMAZONICA' · 'AV CUPUACU QUADRA G LOTE 01A' · 'VICINAL 01' |
| `bairro` | 12 (80%) | 'PARQUE UIRAPURU' · 'VILA NOVA' · 'VICINAL 01' |
| `apelido_adi` | 12 (80%) | 'ESTANCIA BOI NA GROTA' · 'J K GAS' · 'FAZENDA 2 CORAÃAO ' |
| `referencia` | 8 (53%) | 'KM 176,5' · 'BROS 150 PRETA' · 'LOTE16' |
| `sexo_adi` | 5 (33%) | ' ' |
| `estcivil_adi` | 5 (33%) | ' ' |
| `datahora_alteracao` | 5 (33%) | '2022-04-20 10:31:31' · '2023-06-23 17:42:48' · '2023-06-23 17:42:41' |
| `razao_social` | 5 (33%) | 'ESTANCIA BOI NA GROTA LTDA' · 'J K GAS COMERCIO EIRELI' · 'G L DA SILVA RODRIGUES' |
| `numero` | 5 (33%) | 'SN' · '01A' · '20' |
| `email_adi` | 4 (27%) | 'comprasbng_sm@hotmail.com' · 'lucicleiacouto1011@gmail.com' · 'aratau@orglucena.com ' |
| `ie` | 3 (20%) | '154088080' · '158305698' · '15610923 9' |
| `rg` | 3 (20%) | '5384657 SSP PA' · '15.670.909.0' · '15640420' |
| `limite_credito` | 2 (13%) | 3000.000 · 500.000 |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+34)_

### `fornecedor` — 13 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13 (100%) | 1 |
| `id_estado` | 13 (100%) | 14 · 8 · 6 |
| `id_cidade` | 13 (100%) | 184 · 3142 · 280 |
| `tipo` | 13 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 13 (100%) | 'SEL' · 'Outros' |
| `nome` | 13 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COMERCIAL MOTOCICLO SA' |
| `fone` | 13 (100%) | '(  )    -    ' |
| `fax` | 13 (100%) | '(  )    -    ' |
| `ativo` | 13 (100%) | '1' |
| `razao_social` | 12 (92%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COMERCIAL MOTOCICLO SA' |
| `cnpj_cpf` | 12 (92%) | '00.000.000/0000-00' · '01.407.607/0001-53' · '04.842.375/0001-50' |
| `bairro` | 12 (92%) | 'SEM BAIRRO' · 'JARDIM LIMOEIRO' · 'NOVA MARABA' |
| `ie` | 11 (85%) | '080812988' · '152220135' · '066961688' |
| `cep` | 11 (85%) | '29164153' · '68507710' · '62320000' |
| `obs` | 11 (85%) | 'FONE-1: 2721219191\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2 · 'FONE-1: 9421019797\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2 · 'FONE-1: 8836714959\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2 |
| `endereco` | 10 (77%) | 'RUA FRANCISCO S. DOS SANTOS 1 ANDAR A' · 'RODOVIA TRANSAMAZONICA FL_31 QUADRA 16 LTS_1 E 2' · 'AV. ENF. JOSE EVANG VASCONC' |
| `numero` | 1 (8%) | '000000' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `categoria` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'PADRAO' · 'GERAL' · 'PNEUS CAMINHAO E CARROS' |
| `datahora_alteracao` | 3 (100%) | '2022-04-20 10:31:31' · '2023-06-23 16:59:25' |
| `ativo` | 3 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 3 (100%) | 'PA' |
| `id_estado` | 3 (100%) | 14 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 21 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `pis_saida` | 3 (100%) | '07' · '99' |
| `cofins_saida` | 3 (100%) | '07' · '99' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '00' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

