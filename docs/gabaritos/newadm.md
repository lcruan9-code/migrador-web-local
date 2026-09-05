# Gabarito — Newadm

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `newadm` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\NEWADM` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 52.124 |
| `ncm` | 10.476 |
| `fabricante` | 567 |
| `receber` | 481 |
| `ajusteestoque` | 433 |
| `estoque` | 433 |
| `estoquesaldo` | 433 |
| `conveniocliente` | 148 |
| `fornecedor` | 92 |
| `unidade` | 42 |
| `convenio` | 24 |
| `subcategoria` | 10 |
| `categoria` | 9 |
| `grupotributacao` | 4 |
| **TOTAL** | **65.276** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 52.124 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 52124 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 52124 (100%) | '1' · '2' · '3' |
| `nome` | 52124 (100%) | 'DOUTORZINHO 120ML' · 'KIT SH+COND. NIELY GOLD REPARACAO INTENSIVA' · 'A A S 100MG INF CX 120 COMP' |
| `id_grupotributacao` | 52124 (100%) | 4 · 3 · 2 |
| `id_categoria` | 52124 (100%) | 7 · 6 · 8 |
| `id_cfop` | 52124 (100%) | 289 |
| `id_cst` | 52124 (100%) | 21 · 14 · 13 |
| `id_ncm` | 52124 (100%) | 129 · 183 · 137 |
| `id_cest` | 52124 (100%) | 1 |
| `id_fabricante` | 52124 (100%) | 161 · 477 · 535 |
| `id_fornecedor` | 52124 (100%) | 1 |
| `id_unidade` | 52124 (100%) | 1 · 4 · 24 |
| `id_subcategoria` | 52124 (100%) | 8 · 7 · 9 |
| `id_empresa` | 52124 (100%) | 1 |
| `pode_desconto` | 52124 (100%) | 'S' |
| `pode_fracionado` | 52124 (100%) | 'N' · 'S' |
| `pode_balanca` | 52124 (100%) | 'N' |
| `pode_lote` | 52124 (100%) | 'N' |
| `pode_comissao` | 52124 (100%) | 'S' |
| `pode_lerpeso` | 52124 (100%) | 'N' |
| `pode_atualizarncm` | 52124 (100%) | 'S' |
| `datahora_cadastro` | 52124 (100%) | '2023-06-26 17:24:03' |
| `datahora_alteracao` | 52124 (100%) | '2023-06-26 17:24:06' · '2023-06-26 17:41:38' |
| `qtd_embalagem` | 52124 (100%) | 1.000 · 200.000 · 500.000 |
| `tipo_produto` | 52124 (100%) | 'PRODUTO' |
| `ativo` | 52124 (100%) | '1' |
| `observacoes` | 52124 (100%) | '\nPRODUTO DE MIGRACAO: 2023-06-26 17:28:04' |
| `rms_med` | 52124 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 52124 (100%) | 'S' |
| `trib_pissaida` | 52124 (100%) | '99' |
| `trib_cofinssaida` | 52124 (100%) | '99' |
| `trib_genero` | 52124 (100%) | '30' · '33' · '96' |
| `preco_compra` | 51748 (99%) | 8.830 · 14.500 · 52.880 |
| `valor_compra` | 51748 (99%) | 8.830 · 14.500 · 52.880 |
| `preco_custo` | 51748 (99%) | 8.830 · 14.500 · 52.880 |
| `preco_venda` | 51056 (98%) | 13.250 · 23.500 · 70.450 |
| `codigo_barras` | 51001 (98%) | '7898294071775' · '7896000711601' · '7897595901927' |
| `margem_lucro` | 50457 (97%) | 50.060 · 62.070 · 33.230 |
| `descricao` | 36794 (71%) | 'DIVERSOS' · 'ACIDO ACETILSALICILICO' · 'PASSIFLORA+PLUMERIA LANCIFOLIA+SALICILATO DE SODIO' |
| `desconto_max` | 25538 (49%) | 50.000 · 10.000 · 65.000 |
| `local` | 19001 (36%) | 'NEGATIVO' · 'POSITIVO' · 'DELETADO' |
| `preco_venda2` | 6752 (13%) | 9.900 · 67.750 · 6.840 |
| `margem_lucro2` | 6381 (12%) | 12.120 · 28.120 · 1190.570 |
| `referencia` | 1134 (2%) | '4' · '20800600323' · '20800600330' |
| `estoque` | 433 (1%) | 3.000 · 1.000 · 6.000 |
| `comissao` | 366 (1%) | 15.000 · 10.000 |
| `desconto_max2` | 26 (0%) | 10.000 · 50.000 · 20.000 |
| `data_promocaoinicial` | 12 (0%) | '2013-05-25' · '2022-07-01' · '2013-11-10' |
| `data_promocaofinal` | 12 (0%) | '2013-05-30' · '2022-07-01' · '2030-12-31' |
| `estoque_minimo` | 11 (0%) | 3.000 · 100.000 · 1.000 |
| `preco_promocao` | 10 (0%) | 28.000 · 18.950 · 14.950 |
| `tipo_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `qtd_minimapv2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tabela_med`, `ref_anvisa_med`
 _(+15)_

### `ncm` — 10.476 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10476 (100%) | 1 · 2 · 3 |
| `codigo` | 10476 (100%) | '00000000' · '01012900' · '04022110' |
| `ativo` | 10476 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 18.000 · 7.000 · 25.000 |
| `vigenciainicio` | 10458 (100%) | '2023-05-20' |
| `vigenciafim` | 10458 (100%) | '2023-06-30' |
| `chave` | 10458 (100%) | 'FADD79' |
| `versao` | 10458 (100%) | '23.1.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.650 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 30.760 |
| `descricao` | 10184 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'ASININOS' |
| `ex` | 481 (5%) | '01' · '02' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `fabricante` — 567 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 567 (100%) | 1 · 2 · 3 |
| `nome` | 567 (100%) | 'PADRAO' · '3M' · 'ABBOTT' |
| `datahora_alteracao` | 567 (100%) | '2022-04-20 10:31:31' · '2023-06-26 17:14:14' |
| `ativo` | 567 (100%) | '1' |

### `receber` — 481 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 481 (100%) | 1 · 2 · 3 |
| `id_empresa` | 481 (100%) | 1 |
| `id_cliente` | 481 (100%) | 46 · 49 · 50 |
| `id_usuario` | 481 (100%) | 1 |
| `id_cobrador` | 481 (100%) | 1 |
| `id_vendedor` | 481 (100%) | 1 |
| `id_operador` | 481 (100%) | 1 |
| `id_pagamento` | 481 (100%) | 6 |
| `id_planocontas` | 481 (100%) | 28 |
| `id_contamovimento` | 481 (100%) | 1 |
| `tipo` | 481 (100%) | 'FD' |
| `status` | 481 (100%) | 'CA' |
| `n_documento` | 481 (100%) | '7570' · '8459' · '8463' |
| `lancamento` | 481 (100%) | '2015-09-24' · '2015-11-07' · '2015-12-01' |
| `emissao` | 481 (100%) | '2015-09-24 17:23:36' · '2015-11-07 17:23:36' · '2015-12-01 17:23:36' |
| `vencimento` | 481 (100%) | '2015-10-24' · '2015-12-07' · '2016-01-30' |
| `parcela` | 481 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 481 (100%) | 99.310 · 59.000 · 54.900 |
| `historico` | 481 (100%) | 'MIRGACAO: 2023-06-26 17:23:36' |

_Sempre vazias:_ `id_convenio`, `documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `ajusteestoque` — 433 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 433 (100%) | 1 · 2 · 3 |
| `id_empresa` | 433 (100%) | 1 |
| `id_localestoque` | 433 (100%) | 1 |
| `id_produto` | 433 (100%) | 100246 · 100324 · 100561 |
| `id_usuario` | 433 (100%) | 1 |
| `estoque_desejado` | 433 (100%) | 3.000 · 1.000 · 6.000 |
| `diferenca` | 433 (100%) | 3.000 · 1.000 · 6.000 |
| `data_hora` | 433 (100%) | '2023-06-26 17:28:24' |
| `obs` | 433 (100%) | 'MIGRACAO' |
| `status` | 433 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 433 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 433 (100%) | 1 · 2 · 3 |
| `id_empresa` | 433 (100%) | 1 |
| `id_localestoque` | 433 (100%) | 1 |
| `id_controle` | 433 (100%) | 1 · 2 · 3 |
| `id_produto` | 433 (100%) | 100246 · 100324 · 100561 |
| `quantidade` | 433 (100%) | 3.000 · 1.000 · 6.000 |
| `data_hora` | 433 (100%) | '2023-06-26 17:28:24' |
| `operacao` | 433 (100%) | 'E' |
| `tipo` | 433 (100%) | 'AE' |
| `descricao_tipo` | 433 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 433 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 433 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 433 (100%) | 1 · 2 · 3 |
| `id_empresa` | 433 (100%) | 1 |
| `id_produto` | 433 (100%) | 100246 · 100324 · 100561 |
| `id_localestoque` | 433 (100%) | 1 |
| `quantidade` | 433 (100%) | 3.000 · 1.000 · 6.000 |
| `datahora_alteracao` | 433 (100%) | '2023-06-26 17:28:25' |

### `conveniocliente` — 148 registros

_(nenhuma coluna com valor)_

### `fornecedor` — 92 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 92 (100%) | 1 · 2 · 3 |
| `id_empresa` | 92 (100%) | 1 |
| `id_estado` | 92 (100%) | 14 · 11 |
| `id_cidade` | 92 (100%) | 184 · 2440 |
| `tipo` | 92 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 92 (100%) | 'SEL' · 'Outros' |
| `nome` | 92 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DROGACENTER' |
| `bairro` | 92 (100%) | 'SEM BAIRRO' · 'DIVERSOS' · 'BRASIL' |
| `fone` | 92 (100%) | '(  )    -    ' |
| `fax` | 92 (100%) | '(  )    -    ' |
| `ativo` | 92 (100%) | '1' |
| `numero` | 90 (98%) | 'S N' · '580' · '700' |
| `obs` | 90 (98%) | 'FONE-1: \nFONE-2: \nCONTATO: \nMIGRACAO: 2023-06-26 17:21:3 · 'FONE-1: 32119895\nFONE-2: \nCONTATO: \nMIGRACAO: 2023-06-26 |
| `razao_social` | 69 (75%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SANTA CLARA MEDICAMENTOS' |
| `cnpj_cpf` | 69 (75%) | '00.000.000/0000-00' · '07.049.437/0001-69' · '00.969.970/0001-08' |
| `endereco` | 69 (75%) | 'R SANTA CATARINA' · 'AV DOS PICA PAUS' · 'AV. EUROPA, LETRA A' |
| `ie` | 64 (70%) | '7023337190040' · '7029564470081' · '7022047370028' |
| `cep` | 62 (67%) | '38400652' · '38412246' · '38405088' |
| `email_site` | 4 (4%) | '9991-0603 guilherme' · 'peixoto@peixoto.com.br' · 'contato@kozz.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 42 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 42 (100%) | 1 · 2 · 3 |
| `descricao` | 42 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 42 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 42 (100%) | '2022-04-20 10:31:31' · '2023-06-26 17:17:56' |
| `ativo` | 42 (100%) | '1' |
| `nome` | 21 (50%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `convenio` — 24 registros

_(nenhuma coluna com valor)_

### `subcategoria` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `id_categoria` | 10 (100%) | 1 |
| `nome` | 10 (100%) | 'PADRAO' · 'ADV' · 'DIVERSO' |
| `datahora_alteracao` | 10 (100%) | '2022-04-20 10:31:31' · '2023-06-26 17:17:41' |
| `ativo` | 10 (100%) | 1 |

### `categoria` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'PADRAO' · 'DIVERSO' · 'GENERICO' |
| `datahora_alteracao` | 9 (100%) | '2022-04-20 10:31:31' · '2023-06-26 17:19:56' |
| `ativo` | 9 (100%) | 1 |
| `comissao` | 2 (22%) | 15.000 |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'MG' |
| `id_estado` | 4 (100%) | 14 · 11 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 13 · 21 |
| `id_cfop` | 4 (100%) | 289 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '33' · '30' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

