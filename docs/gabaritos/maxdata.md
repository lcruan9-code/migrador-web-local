# Gabarito — MAX DATA

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `maxdata` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MAX_DATA` |
| Script de mapeamento | `2 - SCRIPT 2.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - OBS BANCO.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 12.783 |
| `ncm` | 10.347 |
| `ajusteestoque` | 9.642 |
| `estoque` | 9.642 |
| `estoquesaldo` | 9.642 |
| `cest` | 986 |
| `receber` | 742 |
| `cliente` | 672 |
| `pagar` | 307 |
| `fornecedor` | 190 |
| `fabricante` | 84 |
| `unidade` | 45 |
| `categoria` | 10 |
| `grupotributacao` | 7 |
| `subcategoria` | 2 |
| `transportadora` | 2 |
| **TOTAL** | **55.103** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 12.783 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12783 (100%) | 181915 · 181916 · 181917 |
| `codigo` | 12783 (100%) | '1' · '2' · '3' |
| `nome` | 12783 (100%) | 'CURINGA' · 'CALOTINHA CROM PLAST C/ REFLETIVO CAPANEMA ESQ' · 'JG REP. PARA VALVULA DE NIVELAMENTO' |
| `id_grupotributacao` | 12783 (100%) | 2 · 7 · 4 |
| `id_categoria` | 12783 (100%) | 1 · 5 · 6 |
| `id_cfop` | 12783 (100%) | 289 · 355 |
| `id_cst` | 12783 (100%) | 1 · 10 · 3 |
| `id_ncm` | 12783 (100%) | 1 · 296 · 198 |
| `id_cest` | 12783 (100%) | 1 · 78 · 330 |
| `id_fabricante` | 12783 (100%) | 1 · 26 · 17 |
| `id_fornecedor` | 12783 (100%) | 1 |
| `id_unidade` | 12783 (100%) | 1 · 17 · 16 |
| `id_subcategoria` | 12783 (100%) | 1 · 2 |
| `id_empresa` | 12783 (100%) | 1 |
| `pode_desconto` | 12783 (100%) | 'S' |
| `pode_fracionado` | 12783 (100%) | 'N' · 'S' |
| `pode_balanca` | 12783 (100%) | 'N' |
| `pode_lote` | 12783 (100%) | 'N' |
| `pode_comissao` | 12783 (100%) | 'N' |
| `pode_lerpeso` | 12783 (100%) | 'N' |
| `pode_atualizarncm` | 12783 (100%) | 'N' |
| `datahora_cadastro` | 12783 (100%) | '2008-07-19 09:39:31' · '2020-10-01 09:39:31' · '2022-07-05 09:43:40' |
| `datahora_alteracao` | 12783 (100%) | '2022-07-05 09:43:41' · '2022-07-05 09:47:00' · '2022-07-05 09:46:57' |
| `qtd_embalagem` | 12783 (100%) | 1.000 |
| `tipo_produto` | 12783 (100%) | 'PRODUTO' |
| `ativo` | 12783 (100%) | '1' |
| `rms_med` | 12783 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 12783 (100%) | 'S' |
| `trib_pissaida` | 12783 (100%) | '99' |
| `trib_cofinssaida` | 12783 (100%) | '99' |
| `trib_genero` | 12783 (100%) | '00' · '87' · '84' |
| `estoque_minimo` | 12732 (100%) | 1.000 · 5.000 · 2.000 |
| `preco_venda` | 12713 (99%) | 0.010 · 26.500 · 47.000 |
| `preco_compra` | 12696 (99%) | 0.010 · 7.390 · 25.670 |
| `valor_compra` | 12696 (99%) | 0.010 · 7.390 · 25.670 |
| `preco_custo` | 12696 (99%) | 0.010 · 7.390 · 25.670 |
| `referencia` | 12685 (99%) | '0020041/CLP4002/CLP2004' · '91225-2' · 'PSB33' |
| `margem_lucro` | 12644 (99%) | 258.590 · 83.090 · 93.940 |
| `estoque` | 9642 (75%) | 1.000 · 359.000 · 3.000 |
| `descricao` | 8570 (67%) | 'CURINGA' · 'CALOTINHA CROM PLAST C/ REFLE' · 'JG REP. PARA TRANSFERENCIA CX' |
| `id_unidadeatacado2` | 6259 (49%) | 1 · 16 · 20 |
| `preco_venda2` | 6245 (49%) | 2.200 · 0.010 |
| `codigo_barras` | 2889 (23%) | '7899726307783' · '7893371041146' · '7898127603111' |
| `tipo_med` | 5 (0%) | ' ' |
| `linha_med` | 5 (0%) | ' ' |
| `portaria_med` | 5 (0%) | ' ' |
| `med_classeterapeutica` | 5 (0%) | ' ' |
| `med_unidademedida` | 5 (0%) | ' ' |
| `med_usoprolongado` | 5 (0%) | ' ' |
| `trib_ipisaida` | 5 (0%) | '  ' |
| `margem_lucro2` | 1 (0%) | 47.650 |

_Sempre vazias:_ `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `observacoes`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+22)_

### `ncm` — 10.347 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10347 (100%) | 1 · 2 · 3 |
| `codigo` | 10347 (100%) | '00000000' · '00903290' · '08708291' |
| `ativo` | 10347 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 16.550 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 27.650 · 15.450 |
| `aliquota_estadual` | 10336 (100%) | 17.000 · 7.000 · 12.000 |
| `descricao` | 10016 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '11' · '01' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 9.642 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9642 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9642 (100%) | 1 |
| `id_localestoque` | 9642 (100%) | 1 |
| `id_produto` | 9642 (100%) | 181915 · 181916 · 181919 |
| `id_usuario` | 9642 (100%) | 1 |
| `estoque_desejado` | 9642 (100%) | 1.000 · 359.000 · 3.000 |
| `diferenca` | 9642 (100%) | 1.000 · 359.000 · 3.000 |
| `data_hora` | 9642 (100%) | '2022-07-05 23:59:59' |
| `status` | 9642 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 9.642 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9642 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9642 (100%) | 1 |
| `id_localestoque` | 9642 (100%) | 1 |
| `id_controle` | 9642 (100%) | 1 · 2 · 3 |
| `id_produto` | 9642 (100%) | 181915 · 181916 · 181919 |
| `quantidade` | 9642 (100%) | 1.000 · 359.000 · 3.000 |
| `data_hora` | 9642 (100%) | '2022-07-05 23:59:59' |
| `operacao` | 9642 (100%) | 'E' |
| `tipo` | 9642 (100%) | 'AE' |
| `descricao_tipo` | 9642 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 9642 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 9.642 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9642 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9642 (100%) | 1 |
| `id_produto` | 9642 (100%) | 181915 · 181916 · 181919 |
| `id_localestoque` | 9642 (100%) | 1 |
| `quantidade` | 9642 (100%) | 1.000 · 359.000 · 3.000 |
| `datahora_alteracao` | 9642 (100%) | '2022-07-05 09:44:39' |

### `cest` — 986 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 986 (100%) | 1 · 2 · 3 |
| `cest` | 986 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 986 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 986 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `receber` — 742 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 742 (100%) | 1 · 2 · 3 |
| `id_empresa` | 742 (100%) | 1 |
| `id_cliente` | 742 (100%) | 46 · 471 · 162 |
| `id_usuario` | 742 (100%) | 1 |
| `id_cobrador` | 742 (100%) | 1 |
| `id_vendedor` | 742 (100%) | 1 |
| `id_operador` | 742 (100%) | 1 |
| `id_pagamento` | 742 (100%) | 6 |
| `id_planocontas` | 742 (100%) | 29 |
| `id_contamovimento` | 742 (100%) | 1 |
| `id_convenio` | 742 (100%) | 1 |
| `tipo` | 742 (100%) | 'FD' |
| `status` | 742 (100%) | 'CA' |
| `documento` | 742 (100%) | '00' |
| `n_documento` | 742 (100%) | 'VE17' · 'VE25' · 'VE41-1/2' |
| `lancamento` | 742 (100%) | '2019-09-24' · '2019-09-26' · '2019-09-30' |
| `emissao` | 742 (100%) | '2019-09-24 18:02:44' · '2019-09-24 18:03:07' · '2019-09-26 15:58:28' |
| `vencimento` | 742 (100%) | '2019-10-24' · '2019-10-16' · '2019-11-05' |
| `parcela` | 742 (100%) | '1/1' |
| `valor_original` | 742 (100%) | 185.000 · 66.000 · 1896.380 |
| `historico` | 742 (100%) | 'COMERCIAL DE ELETROMOVEIS LTDA' · 'JHONY & JOSEMAR X PETROLEUM LTDA - EPP' · 'AUTO POSTO EL ELION LTDA' |
| `obs` | 742 (100%) | 'MIGRACAO MAX DATA: 2022-07-05 09:43:11' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 672 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 672 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 672 (100%) | '9' |
| `nome` | 672 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR' |
| `ativo` | 672 (100%) | '1' |
| `tipo` | 672 (100%) | 'F' · 'J' |
| `id_pais` | 672 (100%) | 34 |
| `id_estado` | 672 (100%) | 22 · 14 · 18 |
| `id_cidade` | 672 (100%) | 51 · 207 · 695 |
| `id_estado2` | 672 (100%) | 22 · 14 · 18 |
| `id_cidade2` | 672 (100%) | 51 · 207 · 695 |
| `id_empresa` | 672 (100%) | 1 |
| `data_cadastro` | 672 (100%) | '2019-09-25' · '2008-06-27' · '2018-04-30' |
| `pode_aprazo` | 672 (100%) | 'S' |
| `pode_cartacobranca` | 672 (100%) | 'S' |
| `tabela_preco` | 672 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 672 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 672 (100%) | '(  )    -    ' |
| `avalista_cpf` | 672 (100%) | '   .   .   -  ' |
| `avalista_fone` | 672 (100%) | '(  )    -    ' |
| `obs` | 670 (100%) | 'FONE-1: NFAX: NCELULAR: \nNMIGRACAO MAX DATA' · 'FONE-1: NFAX: NCELULAR: 9881259096\nNMIGRACAO MAX DATA' · 'FONE-1: 9134622159NFAX: NCELULAR: \nNMIGRACAO MAX DATA' |
| `cpf_cnpj` | 666 (99%) | '00000000000' · '42113687372' · '01552187000280' |
| `endereco` | 654 (97%) | 'RUA D. PEDRO II' · 'AV PRINCESA ISABEL' · 'BR 316' |
| `cep` | 642 (96%) | '68700000' · '64215075' · '68702180' |
| `bairro` | 627 (93%) | 'CENTRO' · 'SAO JOSE' · 'DAO JOAO SEXTO' |
| `numero` | 553 (82%) | 'S N' · '1260' · '08' |
| `razao_social` | 469 (70%) | 'TRANSCAULIM TRANSPORTES LTDA' · 'GALDENCIO BARBOSA TRANSPORTES' · 'DISBRAVA DISTRIBUIDORA DE BEBIDAS E ALIMENTOS LTDA' |
| `ie` | 414 (62%) | '152493182' · '152144960' · '152596887' |
| `referencia` | 320 (48%) | 'AV PRINCESA ISABEL' · 'PASSAGEM DOM BOSCO' · 'RODOVIA PA-DUZENTOS E QUARENTA E DOIS' |
| `rg` | 142 (21%) | '1416072' · '91040' · '310467' |
| `email_adi` | 9 (1%) | 'andreia.batista@disbrava.net' · 'CARLA.SILVA@RODOVITORTRANSPORTES.COM.BR' · 'simec_ltda@hotmail.com' |
| `nascimento_adi` | 4 (1%) | '1983-08-01' · '1951-03-27' · '1973-10-23' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `datahora_alteracao` | 2 (0%) | '2022-04-20 10:31:31' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+35)_

### `pagar` — 307 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 307 (100%) | 1 · 2 · 3 |
| `id_usuario` | 307 (100%) | 1 |
| `id_empresa` | 307 (100%) | 1 |
| `id_pagamento` | 307 (100%) | 46 |
| `id_planocontas` | 307 (100%) | 108 |
| `id_fornecedor` | 307 (100%) | 701 · 388 · 361 |
| `id_contamovimento` | 307 (100%) | 1 |
| `tipo` | 307 (100%) | 'FP' |
| `status` | 307 (100%) | 'CA' |
| `documento` | 307 (100%) | '00' |
| `lancamento` | 307 (100%) | '2021-03-30' · '2021-05-14' · '2021-07-08' |
| `emissao` | 307 (100%) | '2021-03-30 18:49:53' · '2021-03-30 18:49:54' · '2021-05-14 12:53:07' |
| `vencimento` | 307 (100%) | '2022-07-24' · '2022-08-24' · '2022-09-24' |
| `parcela` | 307 (100%) | '1/1' |
| `valor_original` | 307 (100%) | 1459.400 · 2885.890 · 305.660 |
| `valor` | 307 (100%) | 1459.400 · 2885.890 · 305.660 |
| `historico` | 307 (100%) | 'OBS: FUNDO ESPERANÃANNMIGRACAO MAX DATA: 2022-07-05 09:43: |
| `obs` | 307 (100%) | '210-10/36' · '210-11/36' · '210-12/36' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fornecedor` — 190 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 190 (100%) | 1 · 2 · 66 |
| `id_empresa` | 190 (100%) | 1 |
| `id_estado` | 190 (100%) | 14 · 24 · 21 |
| `id_cidade` | 190 (100%) | 184 · 3896 · 4853 |
| `tipo` | 190 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 190 (100%) | 'SEL' · 'Outros' |
| `nome` | 190 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ROBERTO DIB PE?AS E ACESSORIOS PARA VEICULOS LTDA.' |
| `fone` | 190 (100%) | '(  )    -    ' |
| `fax` | 190 (100%) | '(  )    -    ' |
| `ativo` | 190 (100%) | '1' |
| `obs` | 188 (99%) | 'FONE-1: 1133884040NFAX: NCELULAR: \nNMIGRACAO MAX DATA' · 'FONE-1: 5432317300NFAX: NCELULAR: \nNMIGRACAO MAX DATA' · 'FONE-1: 5432918000NFAX: NCELULAR: \nNMIGRACAO MAX DATA' |
| `endereco` | 176 (93%) | 'RUA CARMOPOLIS DE MINAS' · 'OS INDEP DE BARRETOS' · 'RUA LUIZ MIOTTO' |
| `razao_social` | 173 (91%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ROBERTO DIB PE?AS E ACESSORIOS PARA VEICULOS LTDA.' |
| `cnpj_cpf` | 173 (91%) | '00.000.000/0000-00' · '05.467.900/0001-67' · '08.003.213/0001-89' |
| `cep` | 173 (91%) | '02116010' · '95200000' · '95190000' |
| `bairro` | 167 (88%) | 'SEM BAIRRO' · 'VILA MARIA' · 'PARQUE DOS RODEIOS' |
| `ie` | 158 (83%) | '110394299110' · '1540098998' · '224/0013928' |
| `numero` | 153 (81%) | '425 4' · '790' · '20' |
| `email_site` | 1 (1%) | 'CARLA.SILVA@RODOVITORTRANSPORTES.COM.BR' |

_Sempre vazias:_ `id_planocontas`

### `fabricante` — 84 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 84 (100%) | 1 · 2 · 3 |
| `nome` | 84 (100%) | 'PADRAO' · 'ITALSPEED' · 'BZ AUTOMOTIVE' |
| `datahora_alteracao` | 84 (100%) | '2022-04-20 10:31:31' · '2022-07-05 09:23:23' |
| `ativo` | 84 (100%) | '1' |

### `unidade` — 45 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45 (100%) | 1 · 2 · 3 |
| `descricao` | 45 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 45 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 45 (100%) | '2022-04-20 10:31:31' · '2022-07-05 09:23:01' |
| `ativo` | 45 (100%) | '1' |
| `nome` | 21 (47%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'PADRAO' · 'ILUMINADORES' · 'PARAFUSOS & CIA' |
| `datahora_alteracao` | 10 (100%) | '2022-04-20 10:31:31' · '2022-07-05 09:22:45' |
| `ativo` | 10 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGEM · '\|  CST 10  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGEM |
| `uf` | 7 (100%) | 'PA' |
| `id_estado` | 7 (100%) | 14 |
| `id_ncm` | 7 (100%) | 1 |
| `id_cst` | 7 (100%) | 14 · 1 · 2 |
| `id_cfop` | 7 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 7 (100%) | 414 |
| `id_cfop_devolucao` | 7 (100%) | 23 |
| `id_cfop_transferencia` | 7 (100%) | 311 |
| `ncm` | 7 (100%) | '00000000' |
| `pis_saida` | 7 (100%) | '07' · '99' |
| `cofins_saida` | 7 (100%) | '07' · '99' |
| `ativo` | 7 (100%) | '1' |
| `genero` | 6 (86%) | '00' · '87' · '85' |
| `icms_observacao_fiscal` | 6 (86%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `subcategoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_categoria` | 2 (100%) | 1 |
| `nome` | 2 (100%) | 'PADRAO' · 'LANTERNA' |
| `datahora_alteracao` | 2 (100%) | '2022-04-20 10:31:31' · '2022-07-05 09:22:52' |
| `ativo` | 2 (100%) | 1 |

### `transportadora` — 2 registros

_(nenhuma coluna com valor)_

