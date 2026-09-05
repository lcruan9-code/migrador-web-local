# Gabarito — Nootech

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `nootech` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\NOOTECH` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `4 - SELECT PARA PEGAR TABELA DE IMPOSTO DIRETO NO BANCO.txt` |
| Script de mapeamento | `5 - TABELAS QUE PRECISO - MIGRACAO.txt` |
| Script de mapeamento | `6 - OBS.txt` |
| Script de mapeamento | `7 - SENHA DO BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 13.167 |
| `ncm` | 10.354 |
| `receber` | 2.366 |
| `cest` | 1.122 |
| `ajusteestoque` | 414 |
| `estoque` | 414 |
| `estoquesaldo` | 414 |
| `cliente` | 404 |
| `categoria` | 390 |
| `pagar` | 255 |
| `fornecedor` | 115 |
| `unidade` | 44 |
| `grupotributacao` | 4 |
| **TOTAL** | **29.463** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 13.167 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13167 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 13167 (100%) | '1' · '2' · '3' |
| `nome` | 13167 (100%) | 'PRODUTO MODELO UN' · 'SUCO DEL VALLE TINTO 300ML' · 'FABER CASTELL VAI E VEM 12UN' |
| `id_categoria` | 13167 (100%) | 332 · 5 · 4 |
| `id_cfop` | 13167 (100%) | 355 · 289 |
| `id_ncm` | 13167 (100%) | 231 · 623 · 348 |
| `id_cest` | 13167 (100%) | 1 · 51 · 206 |
| `id_fabricante` | 13167 (100%) | 1 |
| `id_fornecedor` | 13167 (100%) | 1 |
| `id_unidade` | 13167 (100%) | 1 · 4 · 9 |
| `id_subcategoria` | 13167 (100%) | 1 |
| `id_empresa` | 13167 (100%) | 1 |
| `pode_desconto` | 13167 (100%) | 'S' |
| `pode_fracionado` | 13167 (100%) | 'N' · 'S' |
| `pode_balanca` | 13167 (100%) | 'N' · 'S' |
| `pode_lote` | 13167 (100%) | 'N' |
| `pode_comissao` | 13167 (100%) | 'N' |
| `pode_lerpeso` | 13167 (100%) | 'N' |
| `pode_atualizarncm` | 13167 (100%) | 'N' |
| `datahora_cadastro` | 13167 (100%) | '2022-05-17 12:49:44' · '2021-09-07 12:49:44' · '2021-10-08 12:49:44' |
| `datahora_alteracao` | 13167 (100%) | '2022-05-17 12:49:55' · '2022-05-17 13:03:10' |
| `qtd_embalagem` | 13167 (100%) | 1.000 |
| `tipo_produto` | 13167 (100%) | 'PRODUTO' |
| `ativo` | 13167 (100%) | '1' |
| `rms_med` | 13167 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 13167 (100%) | 'S' |
| `trib_pissaida` | 13167 (100%) | '99' |
| `trib_cofinssaida` | 13167 (100%) | '99' |
| `trib_genero` | 13167 (100%) | '20' · '96' · '33' |
| `preco_venda` | 13148 (100%) | 4.990 · 20.990 · 14.990 |
| `id_grupotributacao` | 13125 (100%) | 4 · 2 · 3 |
| `id_cst` | 13125 (100%) | 10 · 1 · 5 |
| `codigo_barras` | 11874 (90%) | '7894900611106' · '7891360612650' · '7500435135030' |
| `preco_compra` | 1480 (11%) | 11.520 · 1.500 · 2.290 |
| `valor_compra` | 1480 (11%) | 11.520 · 1.500 · 2.290 |
| `preco_custo` | 1480 (11%) | 11.520 · 1.500 · 2.290 |
| `custo_medio` | 1480 (11%) | 11.520 · 1.500 · 2.290 |
| `margem_lucro` | 1402 (11%) | 31.860 · 66.000 · 86.000 |
| `referencia` | 1187 (9%) | '606529532116' · '1001' · '682' |
| `estoque` | 414 (3%) | 14.000 · 3.000 · 13.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `observacoes`, `foto`, `foto2`, `foto3`
 _(+26)_

### `ncm` — 10.354 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10354 (100%) | 1 · 2 · 3 |
| `codigo` | 10354 (100%) | '00000000' · '01012100' · '01012900' |
| `ativo` | 10354 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 15.790 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 15.450 · 16.410 |
| `aliquota_estadual` | 10336 (100%) | 17.000 · 12.000 · 27.000 |
| `descricao` | 9724 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'OUTROS BÃFALOS PARA REPRODUÃÃO' · 'SUINOS  REPRODUTORES DE RAÃA PURA' |
| `ex` | 421 (4%) | '01' · '02' · '04' |

_Sempre vazias:_ `aliquota_municipal`

### `receber` — 2.366 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2366 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2366 (100%) | 1 |
| `id_cliente` | 2366 (100%) | 68 · 141 · 148 |
| `id_usuario` | 2366 (100%) | 1 |
| `id_cobrador` | 2366 (100%) | 1 |
| `id_vendedor` | 2366 (100%) | 1 |
| `id_operador` | 2366 (100%) | 1 |
| `id_pagamento` | 2366 (100%) | 6 |
| `id_planocontas` | 2366 (100%) | 29 |
| `id_contamovimento` | 2366 (100%) | 1 |
| `id_convenio` | 2366 (100%) | 1 |
| `tipo` | 2366 (100%) | 'FD' |
| `status` | 2366 (100%) | 'CA' |
| `documento` | 2366 (100%) | '00' |
| `lancamento` | 2366 (100%) | '2021-05-05' · '2021-05-06' · '2021-05-07' |
| `emissao` | 2366 (100%) | '2021-05-05 12:14:35' · '2021-05-06 12:14:35' · '2021-05-07 12:14:35' |
| `vencimento` | 2366 (100%) | '2021-06-04' · '2021-06-05' · '2021-06-06' |
| `parcela` | 2366 (100%) | '1/1' |
| `valor_original` | 2366 (100%) | 97.790 · 13.030 · 103.500 |
| `historico` | 2366 (100%) | 'LANCAMENTO AVULSO C. 11' · 'LANCAMENTO AVULSO C. 36' · 'LANCAMENTO AVULSO C. 69' |
| `obs` | 2366 (100%) | 'MIGRACAO NOOTECH: 2022-05-17 12:14:35' |
| `n_documento` | 2287 (97%) | '15' · '38' · '65' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.122 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1122 (100%) | 1 · 2 · 3 |
| `cest` | 1122 (100%) | '0000000' · '0100200' · '0100900' |
| `ncm` | 1122 (100%) | '00000000' · '3917' · '40169990' |
| `descricao` | 1122 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Tapetes, revestimentos, mesmo confeccionados, batentes, buc |

### `ajusteestoque` — 414 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 414 (100%) | 1 · 2 · 3 |
| `id_empresa` | 414 (100%) | 1 |
| `id_localestoque` | 414 (100%) | 1 |
| `id_produto` | 414 (100%) | 100126 · 100242 · 100254 |
| `id_usuario` | 414 (100%) | 1 |
| `estoque_desejado` | 414 (100%) | 14.000 · 3.000 · 13.000 |
| `diferenca` | 414 (100%) | 14.000 · 3.000 · 13.000 |
| `data_hora` | 414 (100%) | '2022-05-17 23:59:59' |
| `status` | 414 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 414 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 414 (100%) | 1 · 2 · 3 |
| `id_empresa` | 414 (100%) | 1 |
| `id_localestoque` | 414 (100%) | 1 |
| `id_controle` | 414 (100%) | 1 · 2 · 3 |
| `id_produto` | 414 (100%) | 100126 · 100242 · 100254 |
| `quantidade` | 414 (100%) | 14.000 · 3.000 · 13.000 |
| `data_hora` | 414 (100%) | '2022-05-17 23:59:59' |
| `operacao` | 414 (100%) | 'E' |
| `tipo` | 414 (100%) | 'AE' |
| `descricao_tipo` | 414 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 414 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 414 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 414 (100%) | 1 · 2 · 3 |
| `id_empresa` | 414 (100%) | 1 |
| `id_produto` | 414 (100%) | 100126 · 100242 · 100254 |
| `id_localestoque` | 414 (100%) | 1 |
| `quantidade` | 414 (100%) | 14.000 · 3.000 · 13.000 |

_Sempre vazias:_ `datahora_alteracao`

### `cliente` — 404 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 404 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 404 (100%) | '9' |
| `nome` | 404 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'FORMULA DISTRIBUIDORA DE ALIMENTOS LTDA' |
| `ativo` | 404 (100%) | '1' |
| `tipo` | 404 (100%) | 'F' · 'J' |
| `id_pais` | 404 (100%) | 34 |
| `id_estado` | 404 (100%) | 22 · 13 · 12 |
| `id_cidade` | 404 (100%) | 51 · 5291 · 5314 |
| `id_estado2` | 404 (100%) | 22 · 13 · 12 |
| `id_cidade2` | 404 (100%) | 51 · 5291 · 5314 |
| `id_empresa` | 404 (100%) | 1 |
| `data_cadastro` | 404 (100%) | '2019-09-25' · '2022-05-17' |
| `pode_aprazo` | 404 (100%) | 'S' |
| `pode_cartacobranca` | 404 (100%) | 'S' |
| `tabela_preco` | 404 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 404 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 404 (100%) | '(  )    -    ' |
| `endereco` | 402 (100%) | 'RUA SAO JOSE, 69' · 'RUA ALAMEDA DAS VIOLETAS' · 'AV. MARECHAL RONDON' |
| `cep` | 402 (100%) | '78110800' · '78705690' · '78601522' |
| `bairro` | 402 (100%) | 'JARDIM POTIGUAR' · 'VILA ADRIANA' · 'JARDIM PARAISO' |
| `obs` | 402 (100%) | 'FONE: 6536885400\nCOMERCIAL: \nCELULAR: \n\nMIGRACAO NOOTEC · 'FONE: 6634266363\nCOMERCIAL: \nCELULAR: \n\nMIGRACAO NOOTEC · 'FONE: 6634022900\nCOMERCIAL: \nCELULAR: \n\nMIGRACAO NOOTEC |
| `avalista_cpf` | 401 (99%) | '   .   .   -  ' |
| `avalista_fone` | 401 (99%) | '(  )    -    ' |
| `numero` | 399 (99%) | 'SN' · '2550' · '813' |
| `referencia` | 254 (63%) | 'casa do portao cinza' · 'QUADRAP7 LOTE 3' · 'ao lado do biz gas de esquina' |
| `cpf_cnpj` | 182 (45%) | '00000000000' · '13555022000160' · '11435555000182' |
| `apelido_adi` | 65 (16%) | 'FORMULA DISTRIBUIDORA' · 'DISTRIBUIDORA PROGRESSO' · 'JBS S/A' |
| `razao_social` | 53 (13%) | 'FORMULA DISTRIBUIDORA DE ALIMENTOS LTDA' · 'MI COMERCIO DE GENEROS ALIMENTICIOS LTDA' · 'JBS S/A' |
| `ie` | 52 (13%) | '134220021' · '133818870' · '131967452' |
| `rg` | 24 (6%) | '132591316' · 'ISENTO' |
| `limite_credito` | 10 (2%) | 58.680 · 1000.000 · 800.000 |
| `sexo_adi` | 5 (1%) | ' ' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `datahora_alteracao` | 5 (1%) | '2022-04-20 10:31:31' · '2022-05-17 12:33:17' · '2022-05-17 12:31:48' |
| `mae_adi` | 5 (1%) | 'XENIA DJAINE' · 'RAIMUNDA' · 'LUZIA DA S. AMARAL' |
| `pai_adi` | 2 (0%) | 'JOÃO SILVA DOS REIS' · 'MAEIO ANTONIO DA SILVA' |
| `email_adi` | 2 (0%) | 'sibelbebela@gmail.com' · 'ceicvilamaria2018@yahoo.com' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `categoria` — 390 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 390 (100%) | 1 · 2 · 3 |
| `nome` | 390 (100%) | 'PADRAO' · 'BISCOITO' · 'CREME DE TRATAMENTO' |
| `datahora_alteracao` | 390 (100%) | '2022-04-20 10:31:31' · '2022-05-17 10:43:28' |
| `ativo` | 390 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `pagar` — 255 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 255 (100%) | 1 · 2 · 3 |
| `id_usuario` | 255 (100%) | 1 |
| `id_empresa` | 255 (100%) | 1 |
| `id_pagamento` | 255 (100%) | 46 |
| `id_planocontas` | 255 (100%) | 108 |
| `id_fornecedor` | 255 (100%) | 7 · 31 · 5 |
| `id_contamovimento` | 255 (100%) | 1 |
| `tipo` | 255 (100%) | 'FP' |
| `status` | 255 (100%) | 'CA' |
| `documento` | 255 (100%) | '00' |
| `lancamento` | 255 (100%) | '2021-05-11' · '2021-05-13' · '2021-05-12' |
| `emissao` | 255 (100%) | '2021-05-11 12:20:40' · '2021-05-13 12:20:40' · '2021-05-12 12:20:40' |
| `vencimento` | 255 (100%) | '2021-05-17' · '2021-05-28' · '2021-05-24' |
| `parcela` | 255 (100%) | '1/1' |
| `valor_original` | 255 (100%) | 2775.350 · 1122.150 · 495.110 |
| `valor` | 255 (100%) | 2775.350 · 1122.150 · 495.110 |
| `historico` | 255 (100%) | 'REFERENTE DOC 5518 NOTA 25589' · 'REFERENTE DOC 5519 NOTA 30254' · 'REFERENTE DOC 5522 NOTA 397002' |
| `obs` | 255 (100%) | 'MIGRACAO NOOTECH: 2022-05-17 12:20:40' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fornecedor` — 115 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 115 (100%) | 1 · 2 · 3 |
| `id_empresa` | 115 (100%) | 1 |
| `id_estado` | 115 (100%) | 14 · 13 · 12 |
| `id_cidade` | 115 (100%) | 184 · 5291 · 5314 |
| `tipo` | 115 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 115 (100%) | 'SEL' · 'Outros' |
| `nome` | 115 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORMULA DISTRIBUIDORA DE ALIMENTOS LTDA' |
| `bairro` | 115 (100%) | 'SEM BAIRRO' · 'JARDIM POTIGUAR' · 'VILA ADRIANA' |
| `fone` | 115 (100%) | '(  )    -    ' |
| `fax` | 115 (100%) | '(  )    -    ' |
| `ativo` | 115 (100%) | '1' |
| `endereco` | 113 (98%) | 'RUA SAO JOSE, 69' · 'RUA ALAMEDA DAS VIOLETAS' · 'AV. MARECHAL RONDON' |
| `cep` | 113 (98%) | '78110800' · '78705690' · '78601522' |
| `obs` | 113 (98%) | 'FONE: 6536885400\nCOMERCIAL: \nCELULAR: \n\nMIGRACAO NOOTEC · 'FONE: 6634266363\nCOMERCIAL: \nCELULAR: \n\nMIGRACAO NOOTEC · 'FONE: 6634022900\nCOMERCIAL: \nCELULAR: \n\nMIGRACAO NOOTEC |
| `cnpj_cpf` | 110 (96%) | '00.000.000/0000-00' · '13.555.022/0001-60' · '11.435.555/0001-82' |
| `numero` | 106 (92%) | 'SN' · '2550' · '813' |
| `razao_social` | 98 (85%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORMULA DISTRIBUIDORA DE ALIMENTOS LTDA' |
| `ie` | 97 (84%) | '134220021' · '133818870' · '131967452' |
| `email_site` | 1 (1%) | 'ceicvilamaria2018@yahoo.com' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `descricao` | 44 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 44 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 44 (100%) | '2022-04-20 10:31:31' · '2022-05-17 10:47:55' |
| `ativo` | 44 (100%) | '1' |
| `nome` | 21 (48%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 99 * 99' · '\|  CST 40  /  CFOP 5102  /  PIS e COFINS 99 * 99' |
| `uf` | 4 (100%) | 'PA' · 'MT' |
| `id_estado` | 4 (100%) | 14 · 13 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 1 · 5 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `ativo` | 4 (100%) | '1' |

_Sempre vazias:_ `origem`, `genero`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_observacao_fiscal`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

