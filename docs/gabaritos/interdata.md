# Gabarito — Interdata

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `interdata` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\INTERDATA` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 21.729 |
| `ncm` | 10.508 |
| `ajusteestoque` | 2.928 |
| `estoquesaldo` | 2.928 |
| `estoque` | 2.928 |
| `fabricante` | 2.770 |
| `fornecedor` | 1.453 |
| `cliente` | 1.453 |
| `cest` | 1.110 |
| `receber` | 788 |
| `pagar` | 358 |
| `categoria` | 87 |
| `unidade` | 43 |
| `cst` | 23 |
| `grupotributacao` | 11 |
| `subcategoria` | 3 |
| **TOTAL** | **49.120** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 21.729 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21729 (100%) | 1 · 2 · 3 |
| `nome` | 21729 (100%) | 'CORRETIVO ESCOLAR 18ML MAXI' · 'PINCEL ATOMICO PRETO PILOT' · 'CALCULADORA CLA 3181A' |
| `id_grupotributacao` | 21729 (100%) | 3 · 10 · 7 |
| `id_categoria` | 21729 (100%) | 64 · 75 · 4 |
| `id_cfop` | 21729 (100%) | 289 · 355 |
| `id_cst` | 21729 (100%) | 15 · 22 · 16 |
| `id_ncm` | 21729 (100%) | 334 · 653 · 1 |
| `id_cest` | 21729 (100%) | 1 · 231 · 135 |
| `id_fabricante` | 21729 (100%) | 1561 · 1904 · 555 |
| `id_fornecedor` | 21729 (100%) | 100 · 1 |
| `id_unidade` | 21729 (100%) | 1 · 27 · 43 |
| `id_subcategoria` | 21729 (100%) | 1 · 3 |
| `id_empresa` | 21729 (100%) | 1 |
| `pode_desconto` | 21729 (100%) | 'S' |
| `pode_fracionado` | 21729 (100%) | 'N' · 'S' |
| `pode_balanca` | 21729 (100%) | 'N' · 'S' |
| `pode_lote` | 21729 (100%) | 'N' |
| `pode_comissao` | 21729 (100%) | 'S' |
| `pode_lerpeso` | 21729 (100%) | 'N' · 'S' |
| `pode_atualizarncm` | 21729 (100%) | 'S' |
| `datahora_cadastro` | 21729 (100%) | '2016-07-27 17:41:47' · '2016-09-30 17:41:47' · '2020-01-24 17:41:47' |
| `datahora_alteracao` | 21729 (100%) | '2024-02-29 17:52:19' · '2024-02-29 17:59:28' |
| `preco_promocao` | 21729 (100%) | 1.170 · 2.670 · 0.010 |
| `qtd_embalagem` | 21729 (100%) | 1.000 |
| `tipo_produto` | 21729 (100%) | 'PRODUTO' |
| `ativo` | 21729 (100%) | '1' |
| `observacoes` | 21729 (100%) | '\nPRODUTO DE MIGRACAO: 2024-02-29 17:54:40' |
| `rms_med` | 21729 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 21729 (100%) | 'S' |
| `trib_pissaida` | 21729 (100%) | '49' · '99' · '07' |
| `trib_cofinssaida` | 21729 (100%) | '49' · '99' · '07' |
| `trib_genero` | 21729 (100%) | '32' · '96' · '00' |
| `preco_venda` | 21727 (100%) | 1.500 · 3.500 · 8.150 |
| `codigo_barras` | 20469 (94%) | '7897562200787' · '7897424080762' · '070330509078' |
| `preco_compra` | 20272 (93%) | 1.170 · 2.670 · 0.880 |
| `valor_compra` | 20272 (93%) | 1.170 · 2.670 · 0.880 |
| `preco_custo` | 20272 (93%) | 1.170 · 2.670 · 0.880 |
| `margem_lucro` | 20180 (93%) | 28.210 · 31.090 · 36.360 |
| `local` | 8988 (41%) | 'GERAL' · '.' · 'BALCÃO FRI' |
| `estoque` | 2928 (13%) | 20.000 · 17.000 · 70.000 |
| `codigo` | 1259 (6%) | '6926950262142' · '891962005553' · '78970545814521' |
| `preco_venda2` | 810 (4%) | 4.867 · 14.102 · 7047.180 |
| `margem_lucro2` | 551 (3%) | 31.080 · 27.390 · 66761.290 |
| `trib_cofinsaliqsaida` | 1 (0%) | 3.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `referencia`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`
 _(+30)_

### `ncm` — 10.508 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10508 (100%) | 1 · 2 · 3 |
| `codigo` | 10508 (100%) | '00000000' · '02012090' · '02013000' |
| `ativo` | 10508 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 17.500 · 12.000 · 7.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 15.200 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 20.260 · 21.140 |
| `descricao` | 9844 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 2.928 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2928 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2928 (100%) | 1 |
| `id_localestoque` | 2928 (100%) | 1 |
| `id_produto` | 2928 (100%) | 8 · 34 · 40 |
| `id_usuario` | 2928 (100%) | 1 |
| `estoque_desejado` | 2928 (100%) | 20.000 · 17.000 · 70.000 |
| `diferenca` | 2928 (100%) | 20.000 · 17.000 · 70.000 |
| `data_hora` | 2928 (100%) | '2024-02-29 17:54:57' |
| `obs` | 2928 (100%) | 'MIGRACAO' |
| `status` | 2928 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 2.928 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2928 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2928 (100%) | 1 |
| `id_produto` | 2928 (100%) | 8 · 34 · 40 |
| `id_localestoque` | 2928 (100%) | 1 |
| `quantidade` | 2928 (100%) | 20.000 · 17.000 · 70.000 |
| `datahora_alteracao` | 2928 (100%) | '2024-02-29 17:54:57' |

### `estoque` — 2.928 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2928 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2928 (100%) | 1 |
| `id_localestoque` | 2928 (100%) | 1 |
| `id_controle` | 2928 (100%) | 1 · 2 · 3 |
| `id_produto` | 2928 (100%) | 8 · 34 · 40 |
| `quantidade` | 2928 (100%) | 20.000 · 17.000 · 70.000 |
| `data_hora` | 2928 (100%) | '2024-02-29 17:54:57' |
| `operacao` | 2928 (100%) | 'E' |
| `tipo` | 2928 (100%) | 'AE' |
| `descricao_tipo` | 2928 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2928 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fabricante` — 2.770 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2770 (100%) | 1 · 2 · 3 |
| `nome` | 2770 (100%) | 'PADRAO' · 'BASKET' · 'FASHION' |
| `datahora_alteracao` | 2770 (100%) | '2024-01-11 16:18:27' · '2024-02-29 17:38:09' |
| `ativo` | 2770 (100%) | '1' |

### `fornecedor` — 1.453 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1453 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1453 (100%) | 1 |
| `id_estado` | 1453 (100%) | 14 · 22 · 11 |
| `id_cidade` | 1453 (100%) | 184 · 52 · 51 |
| `tipo` | 1453 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 1453 (100%) | 'SEL' · 'Outros' |
| `nome` | 1453 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · '.GERAL LOJA' |
| `fone` | 1453 (100%) | '(  )     -   ' · '(  )    -    ' · '(69)98120-1802' |
| `fax` | 1453 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `ativo` | 1453 (100%) | '1' |
| `obs` | 1451 (100%) | 'TELEFONE: \nFAX: \nMIGRACAO INTERDATA: 2024-02-29 17:44:09' · 'TELEFONE: (69)98120-1802\nFAX: \nMIGRACAO INTERDATA: 2024-0 · 'TELEFONE: 5569993978634\nFAX: \nMIGRACAO INTERDATA: 2024-02 |
| `endereco` | 1297 (89%) | 'LINHA 3 PA SAO DOMINGO' · 'LH02 PA NORTE SUL' · 'LINHA ELETRONICA' |
| `cnpj_cpf` | 1230 (85%) | '00.000.000/0000-00' · '219.719.272-87' · '594.599.138-49' |
| `cep` | 1200 (83%) | '76887000' · '76880000' · '78887000' |
| `numero` | 963 (66%) | 'S N' · 's n' · 'SN' |
| `bairro` | 952 (66%) | 'SEM BAIRRO' · 'SACUMAN DIITO' · 'P.A. PEDRA DO ABISMO' |
| `razao_social` | 208 (14%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'J.Q. FERNANDES CONT. COM' |

_Sempre vazias:_ `id_planocontas`, `ie`, `email_site`

### `cliente` — 1.453 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1453 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1453 (100%) | '9' · '1' |
| `nome` | 1453 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · '.GERAL LOJA' |
| `numero` | 1453 (100%) | 'SN' · 'S N' · 's n' |
| `tipo` | 1453 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 1453 (100%) | 34 · 78 |
| `id_estado` | 1453 (100%) | 22 · 28 · 11 |
| `id_cidade` | 1453 (100%) | 51 · 52 · 68 |
| `id_estado2` | 1453 (100%) | 22 · 28 · 11 |
| `id_cidade2` | 1453 (100%) | 51 · 52 · 68 |
| `id_empresa` | 1453 (100%) | 1 |
| `estcivil_adi` | 1453 (100%) | ' ' · 'Outros' · 'Solteiro' |
| `data_cadastro` | 1453 (100%) | '2019-09-25' · '2001-10-22' · '2010-11-06' |
| `datahora_alteracao` | 1453 (100%) | '2024-01-11 16:18:27' · '2024-02-29 17:52:03' · '2024-02-29 17:58:59' |
| `pode_aprazo` | 1453 (100%) | 'S' |
| `pode_cartacobranca` | 1453 (100%) | 'S' |
| `tabela_preco` | 1453 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1453 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1453 (100%) | '(  )    -    ' |
| `avalista_cpf` | 1452 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1452 (100%) | '(  )    -    ' |
| `obs` | 1451 (100%) | 'TELEFONE: \nFAX: \nESTADO CV: Outros\n\nMIGRACAO INTERDATE: |
| `id_cidades_adi` | 1451 (100%) | 52 · 3103 · 8 |
| `id_estados_adi` | 1451 (100%) | 22 · 8 · 11 |
| `numero_cartao` | 1451 (100%) | '1' · '4' · '6' |
| `endereco` | 1297 (89%) | 'LINHA 3 PA SAO DOMINGO' · 'LH02 PA NORTE SUL' · 'LINHA ELETRONICA' |
| `cpf_cnpj` | 1230 (85%) | '00000000000' · '21971927287' · '59459913849' |
| `cep` | 1200 (83%) | '76887000' · '76880000' · '78887000' |
| `orgao` | 1156 (80%) | 'SSP' · 'SESDEC' · 'SEDESC' |
| `bairro` | 950 (65%) | 'SACUMAN DIITO' · 'P.A. PEDRA DO ABISMO' · 'PA SAO DOMINGO' |
| `rg` | 900 (62%) | '17081112' · '1222993' · '322491' |
| `nascimento_adi` | 886 (61%) | '1953-03-06' · '1965-12-19' · '1973-02-25' |
| `mae_adi` | 864 (59%) | 'MARIA DE LOURDES PEREIRA CARNEVALLE' · 'AUGUSTA  LOURENÃO  DA SILVA' · 'LAURIDES VERLY' |
| `ativo` | 824 (57%) | '1' |
| `pai_adi` | 785 (54%) | 'OSVALDO CARNEVALLE' · 'ORLANDO DA SILVA' · 'JOSE LOPES DE ALMEIDA' |
| `conjuje` | 745 (51%) | 'SEBASTIAO CARLOS  DA SILVA' · 'MATHEUS' · 'RACEMA VIZINTIM DA SILVA' |
| `limite_credito` | 708 (49%) | 10000.000 · 200.000 · 560.000 |
| `referencia` | 410 (28%) | 'AGRO BURITIS' · 'SANDRA VARIEDADES' · 'LOJA GAZIN' |
| `sexo_adi` | 219 (15%) | ' ' · 'Masculino' · 'Feminino' |
| `razao_social` | 206 (14%) | 'J.Q. FERNANDES CONT. COM' · 'IGREJA EVANGELICA ASSEMBLEIA DE DEUS' · 'C.E.E.E.E.E.F.M.RUTH ROCHA' |
| `emissao` | 94 (6%) | '2004-06-09' · '2012-10-04' · '1990-06-08' |
| `apelido_adi` | 86 (6%) | 'VENDA AVISTA' · 'VALDO' · 'DIONE' |
| `telefone` | 63 (4%) | '(69)98120-1802' · '(69)98120-8174' · '(69)98134-4642' |
| `ie` | 51 (4%) | '00000003144551' · '00000001770357' · '00000002298643' |

_Sempre vazias:_ `im`, `isuf`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `email_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`
 _(+26)_

### `cest` — 1.110 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1110 (100%) | 1 · 2 · 3 |
| `cest` | 1110 (100%) | '0000000' · '0000999' · '0100200' |
| `ncm` | 1110 (100%) | '00000000' · '3917' · '39181000' |
| `descricao` | 1095 (99%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Protetores de caaamba' |

### `receber` — 788 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 788 (100%) | 1 · 2 · 3 |
| `id_empresa` | 788 (100%) | 1 |
| `id_cliente` | 788 (100%) | 689 · 686 · 610 |
| `id_usuario` | 788 (100%) | 1 |
| `id_cobrador` | 788 (100%) | 1 |
| `id_vendedor` | 788 (100%) | 1 |
| `id_operador` | 788 (100%) | 1 |
| `id_pagamento` | 788 (100%) | 6 |
| `id_planocontas` | 788 (100%) | 28 |
| `id_contamovimento` | 788 (100%) | 1 |
| `tipo` | 788 (100%) | 'FD' |
| `status` | 788 (100%) | 'CA' |
| `documento` | 788 (100%) | '00' |
| `n_documento` | 788 (100%) | '1-0-9371' · '1-0-9372' · '1-0-9373' |
| `lancamento` | 788 (100%) | '2016-04-25' · '2016-03-15' · '2016-03-21' |
| `emissao` | 788 (100%) | '2016-04-25 17:51:21' · '2016-03-15 17:51:21' · '2016-03-21 17:51:21' |
| `vencimento` | 788 (100%) | '2016-05-25' · '2016-04-15' · '2016-04-21' |
| `parcela` | 788 (100%) | '1/1' · '2/4' · '3/4' |
| `valor_original` | 788 (100%) | 43.740 · 12.930 · 25.300 |
| `obs` | 788 (100%) | 'MIGRACAO INTERDATA: 2024-02-29 17:51:21' |
| `historico` | 786 (100%) | 'MIGRADO DO TRADE! TIPO: NOTA PROMISSÃRIA' · 'VMIGRADO DO TRADE! TIPO: NOTA PROMISSÃRIA' · 'GERADOR DE CONTAS' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `pagar` — 358 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 358 (100%) | 1 · 2 · 3 |
| `id_usuario` | 358 (100%) | 1 |
| `id_empresa` | 358 (100%) | 1 |
| `id_pagamento` | 358 (100%) | 46 |
| `id_planocontas` | 358 (100%) | 108 |
| `id_fornecedor` | 358 (100%) | 822 · 1427 · 1397 |
| `id_contamovimento` | 358 (100%) | 1 |
| `tipo` | 358 (100%) | 'FP' |
| `status` | 358 (100%) | 'CA' |
| `documento` | 358 (100%) | '00' |
| `lancamento` | 358 (100%) | '2022-07-04' · '2023-02-07' · '2023-03-22' |
| `emissao` | 358 (100%) | '2022-07-04 17:51:43' · '2023-02-07 17:51:43' · '2023-03-22 17:51:43' |
| `vencimento` | 358 (100%) | '2024-02-29' · '2024-03-27' · '2024-04-29' |
| `parcela` | 358 (100%) | '1/1' · '13/47' · '14/47' |
| `valor_original` | 358 (100%) | 10300.000 · 1702.950 · 3325.280 |
| `valor` | 358 (100%) | 10300.000 · 1702.950 · 3325.280 |
| `historico` | 358 (100%) | 'MIGRACAO: 2024-02-29' |
| `valor_arec` | 358 (100%) | 10300.000 · 1702.950 · 3325.280 |
| `obs` | 358 (100%) | 'DOC: 1-0-4603\nNUMERO DOC: EMPRESTIMO\nOBS: \nFORMA: DUPLIC · 'DOC: 1-0-5487\nNUMERO DOC: CAPITAL GIRO 02\nOBS: \nFORMA: B · 'DOC: 1-0-5488\nNUMERO DOC: CAPITAL GIRO 2\nOBS: \nFORMA: BO |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `categoria` — 87 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 87 (100%) | 1 · 2 · 3 |
| `nome` | 87 (100%) | 'PADRAO' · 'ACESSORIO FEMENINO' · 'AGUA' |
| `pode_gourmet` | 87 (100%) | 'SIM' |
| `datahora_alteracao` | 87 (100%) | '2024-01-11 16:18:27' · '2024-02-29 17:37:50' |
| `ativo` | 87 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 43 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 43 (100%) | 1 · 2 · 3 |
| `descricao` | 43 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 43 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 43 (100%) | '2024-01-11 16:18:27' · '2024-02-29 17:39:26' |
| `ativo` | 43 (100%) | '1' |
| `nome` | 21 (49%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `grupotributacao` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `nome` | 11 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGE |
| `uf` | 11 (100%) | 'PA' · 'RO' |
| `id_estado` | 11 (100%) | 14 · 22 |
| `id_ncm` | 11 (100%) | 1 |
| `id_cst` | 11 (100%) | 14 · 15 · 16 |
| `id_cfop` | 11 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 11 (100%) | 414 |
| `id_cfop_devolucao` | 11 (100%) | 23 |
| `id_cfop_transferencia` | 11 (100%) | 311 |
| `ncm` | 11 (100%) | '00000000' |
| `pis_saida` | 11 (100%) | '07' · '49' · '54' |
| `cofins_saida` | 11 (100%) | '07' · '49' · '54' |
| `datahora_alteracao` | 11 (100%) | '2024-01-11 16:18:27' · '2024-02-29 17:56:00' |
| `ativo` | 11 (100%) | '1' |
| `genero` | 10 (91%) | '23' · '32' · '09' |
| `icms_observacao_fiscal` | 10 (91%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (9%) | '53' |
| `ipi_codigo_enquadramento` | 1 (9%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `id_categoria` | 3 (100%) | 1 |
| `nome` | 3 (100%) | 'PADRAO' · 'GER' · 'HIGIENE PESSOAL' |
| `datahora_alteracao` | 3 (100%) | '2024-01-11 16:18:27' · '2024-02-29 17:38:00' |
| `ativo` | 3 (100%) | 1 |

