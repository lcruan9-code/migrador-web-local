# Gabarito — Controle ERP

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `controleerp` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\CONTROLE_ERP` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.343 |
| `cest` | 1.249 |
| `produto` | 548 |
| `ajusteestoque` | 395 |
| `estoque` | 395 |
| `estoquesaldo` | 395 |
| `cliente` | 160 |
| `pagar` | 62 |
| `fornecedor` | 48 |
| `unidade` | 41 |
| `categoria` | 20 |
| `fabricante` | 16 |
| `receber` | 15 |
| `grupotributacao` | 5 |
| `subcategoria` | 4 |
| **TOTAL** | **13.696** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.343 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10343 (100%) | 1 · 2 · 3 |
| `codigo` | 10343 (100%) | '00000000' · '01051190' · '01059400' |
| `ativo` | 10343 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 18.360 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 16.230 · 16.980 |
| `aliquota_estadual` | 10336 (100%) | 17.000 · 7.000 · 12.000 |
| `descricao` | 10199 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '01' · '02' · '11' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.249 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1249 (100%) | 1 · 2 · 3 |
| `cest` | 1249 (100%) | '0000000' · '0200400' · '0800200' |
| `ncm` | 1249 (100%) | '00000000' · '220720' · '44170010' |
| `descricao` | 1249 (100%) | 'PADRAO' · 'Cachaaa e aguardentes' · 'Ferramentas, armaaaes e cabos de ferramentas, de madeira' |

### `produto` — 548 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 548 (100%) | 1 · 2 · 3 |
| `nome` | 548 (100%) | 'CT-GREEN (05 LITROS)' · 'QUIMIFOL TITANIUM S 20L' · 'NIPHOKAM 585 (20L)' |
| `id_grupotributacao` | 548 (100%) | 3 · 2 · 4 |
| `id_categoria` | 548 (100%) | 2 · 3 · 4 |
| `id_cfop` | 548 (100%) | 289 · 355 |
| `id_cst` | 548 (100%) | 1 · 5 · 10 |
| `id_ncm` | 548 (100%) | 48 · 67 · 45 |
| `id_cest` | 548 (100%) | 1 · 16 · 7 |
| `id_fabricante` | 548 (100%) | 1 · 2 · 3 |
| `id_fornecedor` | 548 (100%) | 102 · 138 · 1 |
| `id_unidade` | 548 (100%) | 10 · 9 · 21 |
| `id_unidadeatacado2` | 548 (100%) | 1 |
| `id_unidadeatacado3` | 548 (100%) | 1 |
| `id_unidadeatacado4` | 548 (100%) | 1 |
| `id_subcategoria` | 548 (100%) | 1 · 3 · 2 |
| `id_empresa` | 548 (100%) | 1 |
| `pode_desconto` | 548 (100%) | 'S' |
| `pode_fracionado` | 548 (100%) | 'N' |
| `pode_balanca` | 548 (100%) | 'N' |
| `pode_lote` | 548 (100%) | 'N' |
| `pode_comissao` | 548 (100%) | 'N' |
| `pode_lerpeso` | 548 (100%) | 'N' |
| `pode_atualizarncm` | 548 (100%) | 'N' |
| `datahora_cadastro` | 548 (100%) | '2019-11-27 10:28:47' · '2019-12-10 10:28:47' · '2020-01-02 10:28:47' |
| `datahora_alteracao` | 548 (100%) | '2022-06-21 12:02:38' · '2022-06-21 12:07:35' · '2022-06-21 12:07:58' |
| `preco_venda` | 548 (100%) | 70.000 · 48.000 · 31.800 |
| `qtd_embalagem` | 548 (100%) | 1.000 |
| `tipo_produto` | 548 (100%) | 'PRODUTO' |
| `ativo` | 548 (100%) | '1' |
| `rms_med` | 548 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 548 (100%) | 'S' |
| `trib_pissaida` | 548 (100%) | '06' · '01' |
| `trib_cofinssaida` | 548 (100%) | '06' · '01' |
| `trib_genero` | 548 (100%) | '31' · '38' · '39' |
| `preco_compra` | 532 (97%) | 42.000 · 31.550 · 33.100 |
| `valor_compra` | 532 (97%) | 42.000 · 31.550 · 33.100 |
| `preco_custo` | 532 (97%) | 42.000 · 31.550 · 33.100 |
| `margem_lucro` | 516 (94%) | 66.670 · 52.140 · 66.160 |
| `estoque` | 395 (72%) | 2.000 · 1.000 · 5.000 |
| `codigo_barras` | 352 (64%) | '7898636972258' · '7899874103619' · '7898554010117' |
| `estoque_minimo` | 14 (3%) | 100.000 · 50.000 · 20.000 |
| `codigo` | 5 (1%) | '7812013000020' · '898955881323' · '001440790001' |
| `tipo_med` | 5 (1%) | ' ' |
| `linha_med` | 5 (1%) | ' ' |
| `portaria_med` | 5 (1%) | ' ' |
| `med_classeterapeutica` | 5 (1%) | ' ' |
| `med_unidademedida` | 5 (1%) | ' ' |
| `med_usoprolongado` | 5 (1%) | ' ' |
| `trib_ipisaida` | 5 (1%) | '  ' |

_Sempre vazias:_ `referencia`, `descricao`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `observacoes`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`
 _(+24)_

### `ajusteestoque` — 395 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 395 (100%) | 1 · 2 · 3 |
| `id_empresa` | 395 (100%) | 1 |
| `id_localestoque` | 395 (100%) | 1 |
| `id_produto` | 395 (100%) | 37 · 38 · 41 |
| `id_usuario` | 395 (100%) | 1 |
| `estoque_desejado` | 395 (100%) | 2.000 · 1.000 · 5.000 |
| `diferenca` | 395 (100%) | 2.000 · 1.000 · 5.000 |
| `data_hora` | 395 (100%) | '2022-06-21 23:59:59' |
| `status` | 395 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 395 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 395 (100%) | 1 · 2 · 3 |
| `id_empresa` | 395 (100%) | 1 |
| `id_localestoque` | 395 (100%) | 1 |
| `id_controle` | 395 (100%) | 1 · 2 · 3 |
| `id_produto` | 395 (100%) | 37 · 38 · 41 |
| `quantidade` | 395 (100%) | 2.000 · 1.000 · 5.000 |
| `data_hora` | 395 (100%) | '2022-06-21 23:59:59' |
| `operacao` | 395 (100%) | 'E' |
| `tipo` | 395 (100%) | 'AE' |
| `descricao_tipo` | 395 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 395 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 395 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 395 (100%) | 1 · 2 · 3 |
| `id_empresa` | 395 (100%) | 1 |
| `id_produto` | 395 (100%) | 37 · 38 · 41 |
| `id_localestoque` | 395 (100%) | 1 |
| `quantidade` | 395 (100%) | 2.000 · 1.000 · 5.000 |
| `datahora_alteracao` | 395 (100%) | '2022-06-21 12:02:58' |

### `cliente` — 160 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 160 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 160 (100%) | '9' |
| `nome` | 160 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CARLOS ANDREY SOUSA COSTA' |
| `ativo` | 160 (100%) | '1' |
| `tipo` | 160 (100%) | 'F' · 'J' |
| `id_pais` | 160 (100%) | 34 |
| `id_estado` | 160 (100%) | 22 · 14 · 17 |
| `id_cidade` | 160 (100%) | 51 · 206 · 4154 |
| `id_estado2` | 160 (100%) | 22 · 14 · 17 |
| `id_cidade2` | 160 (100%) | 51 · 206 · 4154 |
| `id_empresa` | 160 (100%) | 1 |
| `data_cadastro` | 160 (100%) | '2019-09-25' · '2021-04-26' · '2021-08-04' |
| `pode_aprazo` | 160 (100%) | 'S' |
| `pode_cartacobranca` | 160 (100%) | 'S' |
| `tabela_preco` | 160 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 160 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 160 (100%) | '(  )    -    ' |
| `endereco` | 158 (99%) | 'TRAVESSA16DEMARCO' · 'RUA PROJETADA 1, QD36' · 'ROD. BRAGANCA - AJURUTEUA' |
| `cep` | 158 (99%) | '68600000' · '85990000' · '85980000' |
| `bairro` | 158 (99%) | 'ALDEIA' · 'VILA SINHA' · 'RETIRO' |
| `obs` | 158 (99%) | 'FONE-1: 91981257952\nFONE-2: \nFAX: \nFONE-3: \n\nMIGRACAO  · 'FONE-1: 91982226842\nFONE-2: \nFAX: \nFONE-3: \n\nMIGRACAO  · 'FONE-1: \nFONE-2: \nFAX: \nFONE-3: \n\nMIGRACAO CONTROLE ER |
| `numero` | 157 (98%) | 'S N' · '03' · 'SN' |
| `avalista_cpf` | 156 (98%) | '   .   .   -  ' |
| `avalista_fone` | 156 (98%) | '(  )    -    ' |
| `cpf_cnpj` | 144 (90%) | '00000000000' · '70386778299' · '01590846281' |
| `nascimento_adi` | 55 (34%) | '1993-09-18' · '1998-05-17' · '1988-04-29' |
| `apelido_adi` | 47 (29%) | 'ANDREY' · 'PATRICIA' · 'CHIQUINHO' |
| `razao_social` | 47 (29%) | 'BRUNO HENRIQUE BARZAGHI' · 'CSI AGRO COMERCIO DE FERTILIZANTES LTDA' · 'FENIX AGRO-PECUS INDUSTRIAL LTDA' |
| `ie` | 35 (22%) | '9073644884' · '692018468112' · '0036204260049' |
| `referencia` | 34 (21%) | 'CONJ. BARBADINHO 02' · 'SALA TERREO' · 'SUL . 0 - 3157 Q20 L13' |
| `rg` | 11 (7%) | '80826070' · '46415949' · '63939773' |
| `email_adi` | 9 (6%) | 'luciano_ls@me.com' · 'edson.piagro@gmail.com' · 'arturwinter41171@gmail.com' |
| `limite_credito` | 7 (4%) | 50000.000 · 100000.000 · 200000.000 |
| `sexo_adi` | 6 (4%) | ' ' |
| `estcivil_adi` | 6 (4%) | ' ' |
| `datahora_alteracao` | 6 (4%) | '2022-04-20 10:31:31' · '2022-06-21 12:04:56' · '2022-06-21 12:04:59' |
| `pai_adi` | 1 (1%) | 'CARLOS ZAFALON' |
| `mae_adi` | 1 (1%) | 'MARCIA APARECIDA PAVAN ZAFALON' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+31)_

### `pagar` — 62 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 62 (100%) | 64 · 65 · 66 |
| `id_usuario` | 62 (100%) | 1 |
| `id_empresa` | 62 (100%) | 1 |
| `id_pagamento` | 62 (100%) | 46 |
| `id_planocontas` | 62 (100%) | 108 |
| `id_fornecedor` | 62 (100%) | 194 · 232 · 190 |
| `id_contamovimento` | 62 (100%) | 1 |
| `tipo` | 62 (100%) | 'FP' |
| `status` | 62 (100%) | 'CA' |
| `documento` | 62 (100%) | '00' |
| `lancamento` | 62 (100%) | '2022-01-20' · '2022-02-12' · '2022-02-15' |
| `emissao` | 62 (100%) | '2022-01-20 12:01:39' · '2022-02-12 12:01:39' · '2022-02-15 12:01:39' |
| `vencimento` | 62 (100%) | '2022-07-10' · '2022-08-10' · '2022-09-10' |
| `parcela` | 62 (100%) | '1/6' · '1/7' · '1/8' |
| `valor_original` | 62 (100%) | 123.000 · 100.000 · 250.000 |
| `valor` | 62 (100%) | 123.000 · 100.000 · 250.000 |
| `valor_arec` | 62 (100%) | 1476.000 · 1200.000 · 2750.000 |
| `obs` | 62 (100%) | 'MIGRAÃÃO CONTROLE ERP: 2022-06-21 12:01:39' |
| `historico` | 25 (40%) | 'PATRICIA-12/05/2022 11:42:58' · 'PATRICIA-21/05/2022 10:00:21' · 'PATRICIA-06/06/2022 10:01:06' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 48 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 48 (100%) | 1 · 2 · 102 |
| `id_empresa` | 48 (100%) | 1 |
| `id_estado` | 48 (100%) | 14 · 17 · 24 |
| `id_cidade` | 48 (100%) | 184 · 4043 · 3579 |
| `tipo` | 48 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 48 (100%) | 'SEL' · 'Outros' |
| `nome` | 48 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'CSI AGRO COMERCIO DE FERTILIZANTES LTDA' |
| `bairro` | 48 (100%) | 'SEM BAIRRO' · 'CENTRO' · 'RIO CAPIVARI' |
| `fone` | 48 (100%) | '(  )    -    ' |
| `fax` | 48 (100%) | '(  )    -    ' |
| `ativo` | 48 (100%) | '1' |
| `endereco` | 46 (96%) | 'GETULIO VARGAS' · 'RODOVIA CORNELIO PIRES' · 'RUA A, SN, QD 16 LT 08' |
| `cep` | 46 (96%) | '86900000' · '18530000' · '85980000' |
| `obs` | 46 (96%) | 'FONE-1: 04334326338\nFONE-2: \nFAX: \nFONE-3: \n\nMIGRACAO  · 'FONE-1: 15 32824366\nFONE-2: \nFAX: \nFONE-3: \n\nMIGRACAO  · 'FONE-1: \nFONE-2: \nFAX: \nFONE-3: \n\nMIGRACAO CONTROLE ER |
| `numero` | 45 (94%) | '276' · 'S N' · 'SN' |
| `razao_social` | 39 (81%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'CSI AGRO COMERCIO DE FERTILIZANTES LTDA' |
| `cnpj_cpf` | 39 (81%) | '00.000.000/0000-00' · '26.574.050/0001-76' · '67.533.778/0001-37' |
| `ie` | 30 (62%) | '9073644884' · '692018468112' · '0036204260049' |
| `email_site` | 2 (4%) | 'mbm@distribuidorambm.com.br' · 'agromachado29@yahoo.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 41 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 41 (100%) | 1 · 2 · 3 |
| `descricao` | 41 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 41 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 41 (100%) | '2022-04-20 10:31:31' · '2022-06-21 08:39:33' |
| `ativo` | 41 (100%) | '1' |
| `nome` | 21 (51%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 20 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20 (100%) | 1 · 2 · 3 |
| `nome` | 20 (100%) | 'PADRAO' · 'GERAL' · 'FUNGICIDA' |
| `datahora_alteracao` | 20 (100%) | '2022-04-20 10:31:31' · '2022-06-21 08:42:29' |
| `ativo` | 20 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fabricante` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `nome` | 16 (100%) | 'PADRAO' · 'MAX FERT' · 'BOI FORTE' |
| `datahora_alteracao` | 16 (100%) | '2022-04-20 10:31:31' · '2022-06-21 08:41:22' |
| `ativo` | 16 (100%) | '1' |

### `receber` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15 (100%) | 1 |
| `id_cliente` | 15 (100%) | 158 · 156 · 185 |
| `id_usuario` | 15 (100%) | 1 |
| `id_cobrador` | 15 (100%) | 1 |
| `id_vendedor` | 15 (100%) | 1 |
| `id_operador` | 15 (100%) | 1 |
| `id_pagamento` | 15 (100%) | 6 |
| `id_planocontas` | 15 (100%) | 29 |
| `id_contamovimento` | 15 (100%) | 1 |
| `id_convenio` | 15 (100%) | 1 |
| `tipo` | 15 (100%) | 'FD' |
| `status` | 15 (100%) | 'CA' |
| `documento` | 15 (100%) | '00' |
| `n_documento` | 15 (100%) | '3' · '5' · '9' |
| `lancamento` | 15 (100%) | '2021-02-19' · '2021-03-16' · '2021-04-12' |
| `emissao` | 15 (100%) | '2021-02-19 11:12:59' · '2021-03-16 11:12:59' · '2021-04-12 11:12:59' |
| `vencimento` | 15 (100%) | '2021-07-30' · '2021-07-10' · '2022-02-06' |
| `parcela` | 15 (100%) | '2/1' · '4/1' · '8/1' |
| `valor_original` | 15 (100%) | 50.000 · 22400.000 · 4502.000 |
| `historico` | 15 (100%) | 'LUCIANO-19/02/2021 18:33:58' · 'LUCIANO-16/03/2021 15:41:46' · 'LUCIANO-12/04/2021 09:51:29' |
| `obs` | 15 (100%) | 'MIGRACAO CONTROLE ERP: 2022-06-21 11:12:59' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 06 * 06  /  ORIGEM |
| `uf` | 5 (100%) | 'PA' |
| `id_estado` | 5 (100%) | 14 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 1 · 5 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' · '01' · '06' |
| `cofins_saida` | 5 (100%) | '07' · '01' · '06' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '38' · '31' · '10' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `subcategoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_categoria` | 4 (100%) | 1 |
| `nome` | 4 (100%) | 'PADRAO' · 'INSETICIDA' · 'ADJUVANTE' |
| `datahora_alteracao` | 4 (100%) | '2022-04-20 10:31:31' · '2022-06-21 10:18:45' |
| `ativo` | 4 (100%) | 1 |

