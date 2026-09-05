# Gabarito — Shop9

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `shop9` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SHOP9` |
| Script de mapeamento | `2 - SHOP 9.txt` |
| Script de mapeamento | `2 - SHOP9 2.txt` |
| Script de mapeamento | `4 - SEMPRE PEDIR PRINT DE PRODUTO COM PREÇO..txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 95.801 |
| `ajusteestoque` | 22.144 |
| `estoquesaldo` | 22.144 |
| `estoque` | 22.144 |
| `ncm` | 10.722 |
| `pagar` | 4.149 |
| `receber` | 1.972 |
| `cliente` | 1.447 |
| `cest` | 1.066 |
| `fornecedor` | 374 |
| `subcategoria` | 63 |
| `unidade` | 55 |
| `cst` | 23 |
| `categoria` | 21 |
| `fabricante` | 21 |
| `grupotributacao` | 6 |
| **TOTAL** | **182.152** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 95.801 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 95801 (100%) | 100000 · 100001 · 100002 |
| `nome` | 95801 (100%) | 'CALCULADORA KADIO KD-8812B' · 'FARINHEIRA PLAST BEL' · 'VELA FESTA TUBULAR GLITTER N.0 ROSA PINK C/ 10' |
| `id_grupotributacao` | 95801 (100%) | 2 · 6 · 5 |
| `id_categoria` | 95801 (100%) | 1 · 2 · 16 |
| `id_cfop` | 95801 (100%) | 289 · 355 |
| `id_cst` | 95801 (100%) | 1 · 13 · 10 |
| `id_ncm` | 95801 (100%) | 833 · 685 · 1729 |
| `id_cest` | 95801 (100%) | 164 · 716 · 287 |
| `id_fabricante` | 95801 (100%) | 19 · 1 · 2 |
| `id_fornecedor` | 95801 (100%) | 1 · 94 · 3429 |
| `id_unidade` | 95801 (100%) | 1 · 4 · 44 |
| `id_subcategoria` | 95801 (100%) | 1 · 47 · 9 |
| `id_empresa` | 95801 (100%) | 1 |
| `pode_desconto` | 95801 (100%) | 'S' |
| `pode_fracionado` | 95801 (100%) | 'N' · 'S' |
| `pode_balanca` | 95801 (100%) | 'N' · 'S' |
| `pode_lote` | 95801 (100%) | 'N' |
| `pode_comissao` | 95801 (100%) | 'S' |
| `pode_lerpeso` | 95801 (100%) | 'N' |
| `pode_atualizarncm` | 95801 (100%) | 'S' |
| `datahora_cadastro` | 95801 (100%) | '2024-05-21 16:52:05' |
| `datahora_alteracao` | 95801 (100%) | '2024-05-21 16:52:18' · '2024-05-21 17:20:16' · '2024-05-21 17:20:00' |
| `qtd_embalagem` | 95801 (100%) | 1.000 |
| `tipo_produto` | 95801 (100%) | 'PRODUTO' |
| `ativo` | 95801 (100%) | '1' |
| `observacoes` | 95801 (100%) | '\nPRODUTO DE MIGRACAO: 2024-05-21 17:05:25' |
| `rms_med` | 95801 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 95801 (100%) | 'S' |
| `trib_pissaida` | 95801 (100%) | '07' |
| `trib_cofinssaida` | 95801 (100%) | '07' |
| `trib_genero` | 95801 (100%) | '39' · '34' · '95' |
| `descricao` | 95786 (100%) | 'CALCULA KADIO KD-8812B' · 'FARINHEIRA PLAST BEL' · 'VELA FESTA TUBULAR GLITTER N.0 ROSA PINK C/ 10' |
| `codigo_barras` | 90554 (95%) | '1000000330434' · '1000000330441' · '1000000330458' |
| `preco_venda` | 83037 (87%) | 2.000 · 4.950 · 4.000 |
| `preco_compra` | 53865 (56%) | 14.040 · 30.120 · 29.990 |
| `valor_compra` | 53865 (56%) | 14.040 · 30.120 · 29.990 |
| `preco_custo` | 53865 (56%) | 14.040 · 30.120 · 29.990 |
| `margem_lucro` | 49561 (52%) | 60.640 · 58.130 · 57.430 |
| `custo_medio` | 28458 (30%) | 14.040 · 30.120 · 29.990 |
| `estoque` | 22144 (23%) | 15.000 · 177.000 · 17.000 |
| `codigo` | 5988 (6%) | '10000' · '10000000081290' · '10002' |
| `referencia` | 66 (0%) | '107899527108060' · '127891106002165' · '178097203424449' |
| `preco_venda2` | 10 (0%) | 2.990 · 1.950 · 4.000 |
| `margem_lucro2` | 3 (0%) | 100.000 · 266.330 · 50.060 |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+30)_

### `ajusteestoque` — 22.144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22144 (100%) | 1 · 2 · 3 |
| `id_empresa` | 22144 (100%) | 1 |
| `id_localestoque` | 22144 (100%) | 1 |
| `id_produto` | 22144 (100%) | 100002 · 100027 · 100037 |
| `id_usuario` | 22144 (100%) | 1 |
| `estoque_desejado` | 22144 (100%) | 15.000 · 177.000 · 17.000 |
| `diferenca` | 22144 (100%) | 15.000 · 177.000 · 17.000 |
| `data_hora` | 22144 (100%) | '2024-05-21 17:05:55' |
| `obs` | 22144 (100%) | 'MIGRACAO' |
| `status` | 22144 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 22.144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22144 (100%) | 1 · 2 · 3 |
| `id_empresa` | 22144 (100%) | 1 |
| `id_produto` | 22144 (100%) | 100002 · 100027 · 100037 |
| `id_localestoque` | 22144 (100%) | 1 |
| `quantidade` | 22144 (100%) | 15.000 · 177.000 · 17.000 |
| `datahora_alteracao` | 22144 (100%) | '2024-05-21 17:05:57' |

### `estoque` — 22.144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22144 (100%) | 1 · 2 · 3 |
| `id_empresa` | 22144 (100%) | 1 |
| `id_localestoque` | 22144 (100%) | 1 |
| `id_controle` | 22144 (100%) | 1 · 2 · 3 |
| `id_produto` | 22144 (100%) | 100002 · 100027 · 100037 |
| `quantidade` | 22144 (100%) | 15.000 · 177.000 · 17.000 |
| `data_hora` | 22144 (100%) | '2024-05-21 17:05:55' |
| `operacao` | 22144 (100%) | 'E' |
| `tipo` | 22144 (100%) | 'AE' |
| `descricao_tipo` | 22144 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 22144 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `ncm` — 10.722 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10722 (100%) | 1 · 2 · 3 |
| `codigo` | 10722 (100%) | '00000000' · '00040510' · '00372090' |
| `ativo` | 10722 (100%) | '1' |
| `aliquota_estadual` | 10458 (98%) | 19.000 · 7.000 · 21.000 |
| `vigenciainicio` | 10458 (98%) | '2023-11-20' |
| `vigenciafim` | 10458 (98%) | '2024-01-31' |
| `chave` | 10458 (98%) | '2A4940' |
| `versao` | 10458 (98%) | '23.2.F' |
| `aliquota_nacional` | 10454 (98%) | 7.850 · 13.450 · 14.830 |
| `aliquota_internacional` | 10454 (98%) | 9.850 · 16.810 · 18.690 |
| `descricao` | 8932 (83%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (4%) | '00' · '01' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `pagar` — 4.149 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4149 (100%) | 1 · 2 · 3 |
| `id_usuario` | 4149 (100%) | 1 |
| `id_empresa` | 4149 (100%) | 1 |
| `id_pagamento` | 4149 (100%) | 46 |
| `id_planocontas` | 4149 (100%) | 36 |
| `id_fornecedor` | 4149 (100%) | 3213 · 185 · 3284 |
| `id_contamovimento` | 4149 (100%) | 1 |
| `tipo` | 4149 (100%) | 'FP' |
| `status` | 4149 (100%) | 'CA' |
| `documento` | 4149 (100%) | '00' |
| `numero_nf` | 4149 (100%) | '12920' · '82408' · '31520' |
| `lancamento` | 4149 (100%) | '2019-08-13' · '2019-08-14' · '2019-08-18' |
| `emissao` | 4149 (100%) | '2019-08-13 23:59:59' · '2019-08-14 23:59:59' · '2019-08-18 23:59:59' |
| `vencimento` | 4149 (100%) | '2019-09-13' · '2019-08-18' · '2019-09-02' |
| `parcela` | 4149 (100%) | '1/1' |
| `valor_original` | 4149 (100%) | 1502.550 · 4264.990 · 3271.330 |
| `valor` | 4149 (100%) | 1502.550 · 4264.990 · 3271.330 |
| `historico` | 4149 (100%) | 'FATURA: 12920/1' · 'FATURA: 82408/1' · 'FATURA: 82408/2' |
| `obs` | 4149 (100%) | 'MIGRAÃÃO SHOP9' · 'FORNECEDOR: COMPANHIA FABRIL LEPPER -FILIAL \nMIGRAÃÃO SH |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `receber` — 1.972 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1972 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1972 (100%) | 1 |
| `id_cliente` | 1972 (100%) | 414 · 429 · 457 |
| `id_usuario` | 1972 (100%) | 1 |
| `id_cobrador` | 1972 (100%) | 1 |
| `id_vendedor` | 1972 (100%) | 1 |
| `id_operador` | 1972 (100%) | 1 |
| `id_pagamento` | 1972 (100%) | 6 |
| `id_planocontas` | 1972 (100%) | 28 |
| `id_contamovimento` | 1972 (100%) | 1 |
| `tipo` | 1972 (100%) | 'FD' |
| `status` | 1972 (100%) | 'CA' |
| `documento` | 1972 (100%) | '00' |
| `n_documento` | 1972 (100%) | '204' · '205' · '206' |
| `lancamento` | 1972 (100%) | '2007-09-01' · '2007-10-26' · '2007-11-12' |
| `emissao` | 1972 (100%) | '2007-09-01 16:50:06' · '2007-10-26 16:50:06' · '2007-11-12 16:50:06' |
| `vencimento` | 1972 (100%) | '2007-09-10' · '2007-11-30' · '2007-12-12' |
| `parcela` | 1972 (100%) | '1/1' |
| `valor_original` | 1972 (100%) | 10.000 · 210.050 · 111.670 |
| `historico` | 1972 (100%) | 'MIGRACAO SHOP9: 2024-05-21 16:50:06' |
| `obs` | 1972 (100%) | 'teste' · 'Saldo a receber da conta SaÃ­da  84291  1/1 com vencimento  · 'Saldo a receber da conta SaÃ­da  93612  1/1 com vencimento  |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 1.447 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1447 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1447 (100%) | '9' |
| `nome` | 1447 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR' |
| `ativo` | 1447 (100%) | '1' |
| `tipo` | 1447 (100%) | 'F' · 'J' |
| `id_pais` | 1447 (100%) | 34 |
| `id_estado` | 1447 (100%) | 22 · 14 · 24 |
| `id_cidade` | 1447 (100%) | 51 · 160 · 3896 |
| `id_estado2` | 1447 (100%) | 22 · 14 · 24 |
| `id_cidade2` | 1447 (100%) | 51 · 160 · 3896 |
| `id_empresa` | 1447 (100%) | 1 |
| `data_cadastro` | 1447 (100%) | '2019-09-25' · '2024-05-21' |
| `datahora_alteracao` | 1447 (100%) | '2024-01-11 16:18:27' · '2024-05-21 16:51:19' · '2024-05-21 17:20:35' |
| `pode_aprazo` | 1447 (100%) | 'S' |
| `pode_cartacobranca` | 1447 (100%) | 'S' |
| `tabela_preco` | 1447 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1447 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1447 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 1445 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1445 (100%) | '(  )    -    ' |
| `obs` | 1445 (100%) | 'FONE1: 93984195749\nFONE2: \nFAX: \nMIGRACAO SHOP9' · 'FONE1: \nFONE2: \nFAX: \nMIGRACAO SHOP9' · 'FONE1: (93) 984195749\nFONE2: \nFAX: \nMIGRACAO SHOP9' |
| `numero_cartao` | 1445 (100%) | '1' · '2' · '3' |
| `numero` | 1444 (100%) | 'SN' · '111' · '000' |
| `cep` | 1290 (89%) | '68220000' · '68743000' · '66815590' |
| `endereco` | 1246 (86%) | '--' · 'TRAV. MAJOR FRANCISCO MARIANO' · 'LAILA BECHARA' |
| `bairro` | 1146 (79%) | 'CIDADE ALTA' · 'PLANALTO' · 'CURAXI' |
| `cpf_cnpj` | 1126 (78%) | '00000000000' · '05230967000183' · '01425787000104' |
| `rg` | 671 (46%) | '2519626' · '3358093' · '21596358' |
| `razao_social` | 443 (31%) | 'F. SAITO - EPP' · 'REDERCARD' · 'MARQUES E MELO LTDA' |
| `apelido_adi` | 357 (25%) | 'CLIENTE' · 'LUCI' · 'CORONA' |
| `referencia` | 305 (21%) | '00000' · 'CASA' · 'SETOR C QUADR 2' |
| `sexo_adi` | 4 (0%) | ' ' |
| `estcivil_adi` | 4 (0%) | ' ' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`
 _(+37)_

### `cest` — 1.066 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1066 (100%) | 1 · 2 · 3 |
| `cest` | 1066 (100%) | '0000000' · '0100100' · '0100200' |
| `descricao` | 1066 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |
| `ncm` | 1064 (100%) | '00000000' · '38151210' · '3917' |

### `fornecedor` — 374 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 374 (100%) | 1 · 2 · 5 |
| `id_empresa` | 374 (100%) | 1 |
| `id_estado` | 374 (100%) | 14 · 24 · 11 |
| `id_cidade` | 374 (100%) | 184 · 3896 · 160 |
| `tipo` | 374 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 374 (100%) | 'SEL' · 'Outros' |
| `nome` | 374 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'VISANET' |
| `fone` | 374 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 374 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 374 (100%) | '1' |
| `obs` | 372 (99%) | 'FONE1: \nFONE2: \nFAX: \nMIGRACAO SHOP9' · 'FONE1: (91)3721-3809\nFONE2: 3721-3143\nFAX: 37218289\nMIGR · 'FONE1: (91)3211-7700\nFONE2: \nFAX: (91)3211-7701\nMIGRACAO |
| `endereco` | 344 (92%) | 'AV: MAXIMINO PORPINO DA SILVA' · 'AV: PRICIPAL' · 'AV: JOSE ANDRAUS GASSANI' |
| `cnpj_cpf` | 327 (87%) | '00.000.000/0000-00' · '01.425.787/0001-04' · '01.520.248/0001-46' |
| `razao_social` | 326 (87%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'REDERCARD' |
| `cep` | 320 (86%) | '68743000' · '66815590' · '38405390' |
| `bairro` | 316 (84%) | 'SEM BAIRRO' · 'ESTRELA' · 'ICOARACY' |
| `numero` | 292 (78%) | '5555' · '700' · '6000' |
| `ie` | 3 (1%) | '4536352' · '0000000' · '00000000' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `subcategoria` — 63 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 63 (100%) | 1 · 2 · 3 |
| `id_categoria` | 63 (100%) | 1 |
| `nome` | 63 (100%) | 'PADRAO' · 'AGUA' · 'AGUA SANITARIA' |
| `datahora_alteracao` | 63 (100%) | '2024-01-11 16:18:27' · '2024-05-21 16:21:31' |
| `ativo` | 63 (100%) | 1 |

### `unidade` — 55 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 55 (100%) | 1 · 2 · 3 |
| `descricao` | 55 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 55 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 55 (100%) | '2024-01-11 16:18:27' · '2024-05-21 16:22:39' |
| `ativo` | 55 (100%) | '1' |
| `nome` | 21 (38%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `categoria` — 21 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21 (100%) | 1 · 2 · 3 |
| `nome` | 21 (100%) | 'PADRAO' · 'BAZAR' · 'BEBIDAS/FUMO' |
| `pode_gourmet` | 21 (100%) | 'SIM' |
| `datahora_alteracao` | 21 (100%) | '2024-01-11 16:18:27' · '2024-05-21 16:20:58' |
| `ativo` | 21 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fabricante` — 21 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21 (100%) | 1 · 2 · 3 |
| `nome` | 21 (100%) | 'PADRAO' · 'AVISPARA' · 'BIC' |
| `datahora_alteracao` | 21 (100%) | '2024-01-11 16:18:27' · '2024-05-21 16:25:39' |
| `ativo` | 21 (100%) | '1' |

### `grupotributacao` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM · '\|  CST 20  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM |
| `uf` | 6 (100%) | 'PA' |
| `id_estado` | 6 (100%) | 14 |
| `id_ncm` | 6 (100%) | 1 |
| `id_cst` | 6 (100%) | 14 · 1 · 3 |
| `id_cfop` | 6 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 6 (100%) | 414 |
| `id_cfop_devolucao` | 6 (100%) | 23 |
| `id_cfop_transferencia` | 6 (100%) | 311 |
| `ncm` | 6 (100%) | '00000000' |
| `pis_saida` | 6 (100%) | '07' |
| `cofins_saida` | 6 (100%) | '07' |
| `datahora_alteracao` | 6 (100%) | '2024-01-11 16:18:27' · '2024-05-21 17:09:41' |
| `ativo` | 6 (100%) | '1' |
| `genero` | 5 (83%) | '39' · '02' · '95' |
| `icms_observacao_fiscal` | 5 (83%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (17%) | '53' |
| `ipi_codigo_enquadramento` | 1 (17%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

