# Gabarito — Linear

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `linear` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\LINEAR` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS BANCO DE DADOS - arquivos sql.txt` |
| Script de mapeamento | `3 - OBS BANCO DE DADOS - arquivos frm.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 59.465 |
| `ajusteestoque` | 13.473 |
| `estoque` | 13.473 |
| `estoquesaldo` | 13.473 |
| `ncm` | 10.369 |
| `receber` | 5.752 |
| `grupotributacao` | 2.189 |
| `pagar` | 1.683 |
| `cliente` | 1.510 |
| `cest` | 1.075 |
| `subcategoria` | 617 |
| `fornecedor` | 556 |
| `categoria` | 100 |
| `unidade` | 45 |
| `fabricante` | 20 |
| **TOTAL** | **123.800** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 59.465 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 59465 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 59465 (100%) | '1' · '2' · '3' |
| `id_grupotributacao` | 59465 (100%) | 1244 · 927 · 1040 |
| `id_categoria` | 59465 (100%) | 1 · 19 · 25 |
| `id_cfop` | 59465 (100%) | 355 · 289 |
| `id_cst` | 59465 (100%) | 10 · 5 · 1 |
| `id_ncm` | 59465 (100%) | 632 · 63 · 62 |
| `id_cest` | 59465 (100%) | 532 · 1 · 338 |
| `id_fabricante` | 59465 (100%) | 1 · 5 · 6 |
| `id_fornecedor` | 59465 (100%) | 557 · 226 · 544 |
| `id_unidade` | 59465 (100%) | 1 · 9 · 7 |
| `id_subcategoria` | 59465 (100%) | 1 · 125 · 535 |
| `id_empresa` | 59465 (100%) | 1 |
| `pode_desconto` | 59465 (100%) | 'S' |
| `pode_fracionado` | 59465 (100%) | 'S' · 'N' |
| `pode_balanca` | 59465 (100%) | 'N' · 'S' |
| `pode_lote` | 59465 (100%) | 'N' |
| `pode_comissao` | 59465 (100%) | 'N' |
| `pode_lerpeso` | 59465 (100%) | 'N' |
| `pode_atualizarncm` | 59465 (100%) | 'N' |
| `datahora_cadastro` | 59465 (100%) | '2017-01-24 13:04:39' · '2022-02-10 13:04:39' · '2017-11-25 13:04:39' |
| `datahora_alteracao` | 59465 (100%) | '2022-09-28 15:12:56' · '2022-09-28 16:31:28' · '2022-09-28 16:30:46' |
| `qtd_embalagem` | 59465 (100%) | 1.000 |
| `tipo_produto` | 59465 (100%) | 'PRODUTO' |
| `observacoes` | 59465 (100%) | '\nPRODUTO DE MIGRACAO: 2022-09-28 15:17:15' |
| `rms_med` | 59465 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 59465 (100%) | 'S' |
| `trib_pissaida` | 59465 (100%) | '01' · '06' · '04' |
| `trib_cofinssaida` | 59465 (100%) | '01' · '06' · '04' |
| `trib_genero` | 59465 (100%) | '40' · '07' · '16' |
| `nome` | 59464 (100%) | 'PRODUTO DIVERSOS' · 'CEBOLA KG' · 'TOMATE KG' |
| `ativo` | 59464 (100%) | '1' |
| `descricao` | 59463 (100%) | 'PRODUTO DIVERSOS' · 'CEBOLA KG' · 'TOMATE KG' |
| `preco_venda` | 59223 (100%) | 1.000 · 6.750 · 8.990 |
| `codigo_barras` | 59194 (100%) | '0000000000088' · '0000000000089' · '0000000000090' |
| `referencia` | 58618 (99%) | '88' · '89' · '90' |
| `trib_pisaliqsaida` | 44828 (75%) | 1.650 · 0.650 |
| `trib_cofinsaliqsaida` | 44828 (75%) | 7.600 · 3.000 |
| `preco_compra` | 31940 (54%) | 0.100 · 5.470 · 6.250 |
| `valor_compra` | 31940 (54%) | 0.100 · 5.470 · 6.250 |
| `preco_custo` | 31940 (54%) | 0.100 · 3.500 · 7.500 |
| `margem_lucro` | 18305 (31%) | 900.000 · 92.860 · 19.870 |
| `estoque` | 13473 (23%) | 19.425 · 48.418 · 6.375 |
| `tipo_med` | 5 (0%) | ' ' |
| `linha_med` | 5 (0%) | ' ' |
| `portaria_med` | 5 (0%) | ' ' |
| `med_classeterapeutica` | 5 (0%) | ' ' |
| `med_unidademedida` | 5 (0%) | ' ' |
| `med_usoprolongado` | 5 (0%) | ' ' |
| `trib_ipisaida` | 5 (0%) | '  ' |
| `estoque_max` | 3 (0%) | 5000.000 · 100000.000 · 100.000 |
| `preco_venda2` | 2 (0%) | 46.990 · 5.830 |
| `margem_lucro2` | 2 (0%) | 1520.350 · 34.800 |
| `estoque_minimo` | 1 (0%) | 4.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`
 _(+19)_

### `ajusteestoque` — 13.473 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13473 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13473 (100%) | 1 |
| `id_localestoque` | 13473 (100%) | 1 |
| `id_produto` | 13473 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 13473 (100%) | 1 |
| `estoque_desejado` | 13473 (100%) | 19.425 · 48.418 · 6.375 |
| `diferenca` | 13473 (100%) | 19.425 · 48.418 · 6.375 |
| `data_hora` | 13473 (100%) | '2022-09-28 15:18:19' |
| `obs` | 13473 (100%) | 'MIGRACAO' |
| `status` | 13473 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 13.473 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13473 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13473 (100%) | 1 |
| `id_localestoque` | 13473 (100%) | 1 |
| `id_controle` | 13473 (100%) | 1 · 2 · 3 |
| `id_produto` | 13473 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 13473 (100%) | 19.425 · 48.418 · 6.375 |
| `data_hora` | 13473 (100%) | '2022-09-28 15:18:19' |
| `operacao` | 13473 (100%) | 'E' |
| `tipo` | 13473 (100%) | 'AE' |
| `descricao_tipo` | 13473 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 13473 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 13.473 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13473 (100%) | 1 · 2 · 3 |
| `id_empresa` | 13473 (100%) | 1 |
| `id_produto` | 13473 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 13473 (100%) | 1 |
| `quantidade` | 13473 (100%) | 19.425 · 48.418 · 6.375 |
| `datahora_alteracao` | 13473 (100%) | '2022-09-28 15:18:19' |

### `ncm` — 10.369 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10369 (100%) | 1 · 2 · 3 |
| `codigo` | 10369 (100%) | '00000000' · '00000085' · '00002401' |
| `ativo` | 10369 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 15.080 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 18.560 · 19.110 |
| `aliquota_estadual` | 10336 (100%) | 12.000 · 18.000 · 5.000 |
| `descricao` | 8876 (86%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '02' · '01' · '04' |

_Sempre vazias:_ `aliquota_municipal`

### `receber` — 5.752 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5752 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5752 (100%) | 1 |
| `id_cliente` | 5752 (100%) | 5 · 698 · 63036 |
| `id_usuario` | 5752 (100%) | 1 |
| `id_cobrador` | 5752 (100%) | 1 |
| `id_vendedor` | 5752 (100%) | 1 |
| `id_operador` | 5752 (100%) | 1 |
| `id_pagamento` | 5752 (100%) | 6 |
| `id_planocontas` | 5752 (100%) | 29 |
| `id_contamovimento` | 5752 (100%) | 1 |
| `id_convenio` | 5752 (100%) | 1 |
| `tipo` | 5752 (100%) | 'FD' |
| `status` | 5752 (100%) | 'CA' |
| `documento` | 5752 (100%) | '00' |
| `n_documento` | 5752 (100%) | '3' · '19' · '209' |
| `lancamento` | 5752 (100%) | '2022-02-16' · '2022-02-17' · '2022-02-18' |
| `emissao` | 5752 (100%) | '2022-02-16 14:36:12' · '2022-02-17 14:36:12' · '2022-02-18 14:36:12' |
| `vencimento` | 5752 (100%) | '2022-03-18' · '2022-03-19' · '2022-03-20' |
| `parcela` | 5752 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 5752 (100%) | 5.990 · 57.540 · 24.170 |
| `historico` | 5752 (100%) | 'LIGRACAO LINEAR: 2022-09-28 14:36:12' |
| `obs` | 5752 (100%) | 'HISTORICO LINEAR: VENDA A PRAZO - Cupom: 000003 Caixa: 202' · 'HISTORICO LINEAR: VENDA A PRAZO - Cupom: 000019 Caixa: 204' · 'HISTORICO LINEAR: VENDA A PRAZO - Cupom: 000209 Caixa: 205' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `grupotributacao` — 2.189 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2189 (100%) | 1 · 2 · 3 |
| `nome` | 2189 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  NCM 65050090  /  PIS e COFINS 0 · '\|  CST 00  /  CFOP 5102  /  NCM 76042920  /  PIS e COFINS 0 |
| `uf` | 2189 (100%) | 'PA' · 'AM' |
| `id_estado` | 2189 (100%) | 14 · 1 |
| `id_ncm` | 2189 (100%) | 1 · 837 · 971 |
| `id_cst` | 2189 (100%) | 14 · 1 · 3 |
| `id_cfop` | 2189 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 2189 (100%) | 414 |
| `id_cfop_devolucao` | 2189 (100%) | 23 |
| `id_cfop_transferencia` | 2189 (100%) | 311 |
| `ncm` | 2189 (100%) | '00000000' · '65050090' · '76042920' |
| `pis_saida` | 2189 (100%) | '07' · '01' · '04' |
| `cofins_saida` | 2189 (100%) | '07' · '01' · '04' |
| `ativo` | 2189 (100%) | '1' |
| `genero` | 2188 (100%) | '65' · '76' · '72' |
| `icms_observacao_fiscal` | 2188 (100%) | 'CRIADO PADRAO DE MIGRACAO' |
| `pis_saida_aliquota` | 1520 (69%) | 1.650 · 0.650 |
| `cofins_saida_aliquota` | 1520 (69%) | 7.600 · 3.000 |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `preco_cmv`

### `pagar` — 1.683 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1683 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1683 (100%) | 1 |
| `id_empresa` | 1683 (100%) | 1 |
| `id_pagamento` | 1683 (100%) | 46 |
| `id_planocontas` | 1683 (100%) | 109 |
| `id_fornecedor` | 1683 (100%) | 186 · 114 · 135 |
| `id_contamovimento` | 1683 (100%) | 1 |
| `tipo` | 1683 (100%) | 'FP' |
| `status` | 1683 (100%) | 'CA' |
| `documento` | 1683 (100%) | '00' |
| `lancamento` | 1683 (100%) | '2022-02-11' · '2022-02-10' · '2022-02-09' |
| `emissao` | 1683 (100%) | '2022-02-11 15:11:42' · '2022-02-10 15:11:42' · '2022-02-09 15:11:42' |
| `vencimento` | 1683 (100%) | '2022-02-25' · '2022-03-04' · '2022-02-26' |
| `parcela` | 1683 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 1683 (100%) | 700.840 · 700.830 · 206.010 |
| `valor` | 1683 (100%) | 700.840 · 700.830 · 206.010 |
| `historico` | 1683 (100%) | 'HISTORICO LINEAR:  NF - 118538 - FENNIX BRASIL DISTRIBUIDOR · 'HISTORICO LINEAR:  NF - 109590 - OURO BRANCO DISTRIBUIDORA  |
| `obs` | 1683 (100%) | 'MIGRACAO LINEAR: 2022-09-28 15:11:42' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `cliente` — 1.510 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1510 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1510 (100%) | '9' |
| `nome` | 1510 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FERRAGEM' |
| `tipo` | 1510 (100%) | 'F' · 'J' |
| `id_pais` | 1510 (100%) | 34 |
| `id_estado` | 1510 (100%) | 22 · 1 · 3 |
| `id_cidade` | 1510 (100%) | 51 · 120 · 121 |
| `id_estado2` | 1510 (100%) | 22 · 1 · 3 |
| `id_cidade2` | 1510 (100%) | 51 · 120 · 121 |
| `id_empresa` | 1510 (100%) | 1 |
| `data_cadastro` | 1510 (100%) | '2019-09-25' · '2022-09-28' |
| `pode_aprazo` | 1510 (100%) | 'S' |
| `pode_cartacobranca` | 1510 (100%) | 'S' |
| `tabela_preco` | 1510 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1510 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1510 (100%) | '(  )    -    ' |
| `avalista_cpf` | 1508 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1508 (100%) | '(  )    -    ' |
| `obs` | 1508 (100%) | 'FONE:  \nFAX:  \nTELEX:  \n\nMIGRACAO LINEAR: 2022-09-28 14 · 'FONE:  993665950\nFAX:  \nTELEX:  \n\nMIGRACAO LINEAR: 2022 |
| `apelido_adi` | 1502 (99%) | 'CONSUMIDOR FERRAGEM' · 'CONSUMIDOR ELETRO' · 'CONSUMIDOR ATACADO' |
| `limite_credito` | 1495 (99%) | 300.000 · 5000.000 · 10000.000 |
| `nascimento_adi` | 1470 (97%) | '1899-12-30' · '1999-12-30' · '2034-01-06' |
| `endereco` | 1383 (92%) | 'RUA MILITAO DUTRA' · 'R MILITAO DUTRA' · 'ANTIGA MEI' |
| `numero` | 1346 (89%) | '50' · 'SN' · '11' |
| `bairro` | 1307 (87%) | 'CENTRO' · 'TERRA PRETA' · 'SAO JUDAS TADEU' |
| `ativo` | 1252 (83%) | '1' |
| `cpf_cnpj` | 1158 (77%) | '00000000000' · '99999999999' · '11170275000190' |
| `rg` | 1001 (66%) | '189802' · '12666319' · '35402520' |
| `referencia` | 685 (45%) | '2500' · '400' · '500' |
| `cep` | 627 (42%) | '69160000' · '6916000' · '06916000' |
| `razao_social` | 33 (2%) | 'J. D. BUTEL RODRIGUES' · 'PREFEITURA MUNICIPAL DE BARREINHA' · 'RONALDO GAMA CARNEIRO [ COMERCIO RS ]' |
| `ie` | 6 (0%) | '042955734' · '053746988' · '053666143' |
| `sexo_adi` | 4 (0%) | ' ' |
| `estcivil_adi` | 4 (0%) | ' ' |
| `datahora_alteracao` | 4 (0%) | '2022-04-20 10:31:31' · '2022-09-28 16:20:19' · '2022-09-28 16:20:09' |
| `email_adi` | 4 (0%) | 'jdbutel@hotmail.com' · 'real.contabilidade@outlook.com.br' · 'jsservic@hotmail.com' |
| `im` | 1 (0%) | '20708901' |

_Sempre vazias:_ `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `cest` — 1.075 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1075 (100%) | 1 · 2 · 3 |
| `cest` | 1075 (100%) | '0000000' · '0100200' · '0100500' |
| `ncm` | 1075 (100%) | '00000000' · '3917' · '39263000' |
| `descricao` | 1053 (98%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Frisos, decalques, molduras e acabamentos' |

### `subcategoria` — 617 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 617 (100%) | 1 · 2 · 3 |
| `id_categoria` | 617 (100%) | 1 |
| `nome` | 617 (100%) | 'PADRAO' · 'ARROZ BASICO 5KG' · 'ARROZ BASICO MENOS 5KG' |
| `datahora_alteracao` | 617 (100%) | '2022-04-20 10:31:31' · '2022-09-28 10:57:25' |
| `ativo` | 617 (100%) | 1 |

### `fornecedor` — 556 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 556 (100%) | 1 · 2 · 3 |
| `id_empresa` | 556 (100%) | 1 |
| `id_estado` | 556 (100%) | 14 · 1 · 22 |
| `id_cidade` | 556 (100%) | 184 · 120 · 112 |
| `tipo` | 556 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 556 (100%) | 'SEL' · 'Outros' |
| `nome` | 556 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PIARARA' |
| `fone` | 556 (100%) | '(  )    -    ' |
| `fax` | 556 (100%) | '(  )    -    ' |
| `ativo` | 556 (100%) | '1' |
| `obs` | 554 (100%) | 'FONE-1:  \nFONE-2:  \nFONE-3:  \nFAX:   \nCONTATO: \n\nMIGR |
| `endereco` | 428 (77%) | 'AVENIDA TORQUARTO TAPAJOS' · 'R GISELE' · 'AV CORONEL CYRILLO NEVES' |
| `cnpj_cpf` | 423 (76%) | '00.000.000/0000-00' · '04.240.370/0001-57' · '01.838.723/0261-93' |
| `razao_social` | 410 (74%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MERCANTIL NOVA ERA LTDA' |
| `bairro` | 390 (70%) | 'SEM BAIRRO' · 'FLORES' · 'MAUAZINHO' |
| `numero` | 375 (67%) | '1010' · '10072' · 'S N' |
| `ie` | 331 (60%) | '041355156' · '041516907' · '042270928' |
| `cep` | 250 (45%) | '6904866' · '69083000' · '6904800' |
| `email_site` | 10 (2%) | 'BHILLSDISTRIBUIDORAHOTMAIL.COM' · 'NFEGUIBOM.COM.BR' · 'MASTERFRIGOAMMASTERFRIGOAM.COM' |

_Sempre vazias:_ `id_planocontas`

### `categoria` — 100 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 100 (100%) | 1 · 2 · 3 |
| `nome` | 100 (100%) | 'PADRAO' · 'CEREAIS' · 'MASSAS' |
| `datahora_alteracao` | 100 (100%) | '2022-04-20 10:31:31' · '2022-09-28 10:52:58' |
| `ativo` | 100 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 45 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45 (100%) | 1 · 2 · 3 |
| `descricao` | 45 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 45 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 45 (100%) | '2022-04-20 10:31:31' · '2022-09-28 11:57:09' |
| `ativo` | 45 (100%) | '1' |
| `nome` | 21 (47%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fabricante` — 20 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20 (100%) | 1 · 2 · 3 |
| `nome` | 20 (100%) | 'PADRAO' · 'MERCEARIA SECA' · 'MERCEARIA SALGADA' |
| `datahora_alteracao` | 20 (100%) | '2022-04-20 10:31:31' · '2022-09-28 10:47:51' |
| `ativo` | 20 (100%) | '1' |

