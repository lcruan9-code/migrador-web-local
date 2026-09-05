# Gabarito — Gestor SYS

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `gestorsys` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GESTOR_SYS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.354 |
| `produto` | 6.038 |
| `ajusteestoque` | 3.824 |
| `estoque` | 3.824 |
| `estoquesaldo` | 3.824 |
| `cest` | 1.208 |
| `cliente` | 630 |
| `fornecedor` | 630 |
| `fabricante` | 619 |
| `receber` | 571 |
| `unidade` | 94 |
| `categoria` | 71 |
| `pagar` | 44 |
| `subcategoria` | 15 |
| `grupotributacao` | 8 |
| **TOTAL** | **31.754** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.354 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10354 (100%) | 1 · 2 · 3 |
| `codigo` | 10354 (100%) | '00000000' · '99999999' · '25232990' |
| `ativo` | 10354 (100%) | '1' |
| `descricao` | 10350 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · '<inexistente>' · 'OUTROS CIMENTOS #PORTLAND#' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 18.670 · 17.060 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 12.930 · 26.190 |
| `aliquota_estadual` | 10336 (100%) | 17.000 · 5.600 · 8.800 |
| `ex` | 421 (4%) | '01' · '03' · '11' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 6.038 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6038 (100%) | 3 · 4 · 5 |
| `referencia` | 6038 (100%) | '1044' · '86101' · '87679' |
| `nome` | 6038 (100%) | 'CIMENTO PORTLAND CPIV- 32- RS SACOS COM 50KG - 3FL' · 'PNEU MOTO BIZ 80/100-14 DINGO LEVORIN' · 'PREGO COM CABECA 2 X 12 - 16 X 21' |
| `id_grupotributacao` | 6038 (100%) | 2 · 6 · 3 |
| `id_categoria` | 6038 (100%) | 13 · 7 · 58 |
| `id_cfop` | 6038 (100%) | 289 |
| `id_cst` | 6038 (100%) | 14 |
| `id_ncm` | 6038 (100%) | 3 · 4 · 5 |
| `id_cest` | 6038 (100%) | 48 · 151 · 111 |
| `id_fabricante` | 6038 (100%) | 371 · 295 · 215 |
| `id_fornecedor` | 6038 (100%) | 172 · 7 · 41 |
| `id_unidade` | 6038 (100%) | 21 · 91 · 9 |
| `id_subcategoria` | 6038 (100%) | 2 · 1 · 9 |
| `id_empresa` | 6038 (100%) | 1 |
| `pode_desconto` | 6038 (100%) | 'S' |
| `pode_fracionado` | 6038 (100%) | 'N' · 'S' |
| `pode_balanca` | 6038 (100%) | 'N' |
| `pode_lote` | 6038 (100%) | 'N' |
| `pode_comissao` | 6038 (100%) | 'N' |
| `pode_lerpeso` | 6038 (100%) | 'N' |
| `pode_atualizarncm` | 6038 (100%) | 'N' |
| `datahora_cadastro` | 6038 (100%) | '2016-10-11 11:37:17' · '2016-10-13 11:37:17' · '2016-10-14 11:37:17' |
| `datahora_alteracao` | 6038 (100%) | '2022-07-13 11:42:11' · '2022-07-13 11:45:53' |
| `qtd_embalagem` | 6038 (100%) | 1.000 |
| `tipo_produto` | 6038 (100%) | 'PRODUTO' |
| `ativo` | 6038 (100%) | '1' |
| `rms_med` | 6038 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 6038 (100%) | 'S' |
| `trib_pissaida` | 6038 (100%) | '99' |
| `trib_cofinssaida` | 6038 (100%) | '99' |
| `trib_genero` | 6038 (100%) | '25' · '40' · '73' |
| `custo_medio` | 6034 (100%) | 22.800 · 121.218 · 8.239 |
| `preco_venda` | 6024 (100%) | 30.800 · 212.676 · 13.750 |
| `id_unidadeatacado2` | 5971 (99%) | 21 · 91 · 9 |
| `preco_venda2` | 5971 (99%) | 27.000 · 175.765 · 12.000 |
| `codigo_barras` | 5914 (98%) | '9000000000032' · '7895616160827' · '7891738018909' |
| `id_unidadeatacado3` | 5782 (96%) | 91 · 9 · 53 |
| `preco_venda3` | 5782 (96%) | 231.000 · 15.125 · 30.000 |
| `preco_compra` | 5316 (88%) | 80.150 · 17.820 · 10.710 |
| `valor_compra` | 5316 (88%) | 80.150 · 17.820 · 10.710 |
| `preco_custo` | 5316 (88%) | 98.970 · 21.490 · 12.918 |
| `margem_lucro` | 5194 (86%) | 114.890 · 54.000 · 71.800 |
| `margem_lucro2` | 5134 (85%) | 77.590 · 35.000 · 53.990 |
| `margem_lucro3` | 4981 (82%) | 133.400 · 89.340 · 112.880 |
| `estoque` | 3824 (63%) | 13.000 · 3.550 · 1.000 |
| `descricao` | 1892 (31%) | 'CIMENTO N' · 'PNEU MOTO TRAZEIRO' · 'P16 X 21 - 2 X 12' |
| `origem_produto` | 1687 (28%) | '5' · '2' · '7' |
| `local` | 422 (7%) | 'DEPOSITO' · '53' · '18' |
| `codigo` | 124 (2%) | '17899676019788' · '17899389141509' · '17899009065673' |
| `peso_bruto` | 15 (0%) | 1000.000 · 5.400 · 2500.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `ex_tipi`, `observacoes`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tabela_med`
 _(+16)_

### `ajusteestoque` — 3.824 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3824 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3824 (100%) | 1 |
| `id_localestoque` | 3824 (100%) | 1 |
| `id_produto` | 3824 (100%) | 3 · 6 · 7 |
| `id_usuario` | 3824 (100%) | 1 |
| `estoque_desejado` | 3824 (100%) | 13.000 · 3.550 · 1.000 |
| `diferenca` | 3824 (100%) | 13.000 · 3.550 · 1.000 |
| `data_hora` | 3824 (100%) | '2022-07-13 23:59:59' |
| `status` | 3824 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 3.824 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3824 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3824 (100%) | 1 |
| `id_localestoque` | 3824 (100%) | 1 |
| `id_controle` | 3824 (100%) | 1 · 2 · 3 |
| `id_produto` | 3824 (100%) | 3 · 6 · 7 |
| `quantidade` | 3824 (100%) | 13.000 · 3.550 · 1.000 |
| `data_hora` | 3824 (100%) | '2022-07-13 23:59:59' |
| `operacao` | 3824 (100%) | 'E' |
| `tipo` | 3824 (100%) | 'AE' |
| `descricao_tipo` | 3824 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3824 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.824 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3824 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3824 (100%) | 1 |
| `id_produto` | 3824 (100%) | 3 · 6 · 7 |
| `id_localestoque` | 3824 (100%) | 1 |
| `quantidade` | 3824 (100%) | 13.000 · 3.550 · 1.000 |
| `datahora_alteracao` | 3824 (100%) | '2022-07-13 11:42:50' |

### `cest` — 1.208 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1208 (100%) | 1 · 2 · 3 |
| `cest` | 1208 (100%) | '0000000' · '0100200' · '0100500' |
| `ncm` | 1208 (100%) | '00000000' · '3917' · '39263000' |
| `descricao` | 1208 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Frisos, decalques, molduras e acabamentos' |

### `cliente` — 630 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 630 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 630 (100%) | '9' |
| `nome` | 630 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE DE BALCAO' |
| `ativo` | 630 (100%) | '1' |
| `tipo` | 630 (100%) | 'F' · 'J' |
| `id_pais` | 630 (100%) | 34 |
| `id_estado` | 630 (100%) | 22 · 14 · 11 |
| `id_cidade` | 630 (100%) | 51 · 228 · 207 |
| `id_estado2` | 630 (100%) | 22 · 14 · 11 |
| `id_cidade2` | 630 (100%) | 51 · 228 · 207 |
| `id_empresa` | 630 (100%) | 1 |
| `data_cadastro` | 630 (100%) | '2019-09-25' · '2008-02-21' · '2016-10-11' |
| `pode_aprazo` | 630 (100%) | 'S' |
| `pode_cartacobranca` | 630 (100%) | 'S' |
| `tabela_preco` | 630 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 630 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 630 (100%) | '(  )    -    ' |
| `avalista_cpf` | 628 (100%) | '   .   .   -  ' |
| `avalista_fone` | 628 (100%) | '(  )    -    ' |
| `obs` | 628 (100%) | 'FONE: \nCONTATO: -- Cliente usado para fazer a venda no bal · 'FONE: (91)34111200\nCONTATO: NASSAU\n\nMIGRACAO GESTOR SYS: · 'FONE: (91)992506683\nCONTATO: GIL\n\nMIGRACAO GESTOR SYS: 2 |
| `numero` | 613 (97%) | 'SN' · '68' · '8' |
| `cep` | 463 (73%) | '68702180' · '68682000' · '35543900' |
| `endereco` | 459 (73%) | 'RODOVIA BR 316 -KM 158' · 'ROD MG 329 -TREVO ORATORIOS - KM' · 'R CAMETA' |
| `bairro` | 397 (63%) | 'INTERIOR' · 'NOVO HORIZONTE' · 'ANA FLORENCIA' |
| `cpf_cnpj` | 335 (53%) | '00000000000' · '04898425000200' · '01180437225' |
| `limite_credito` | 261 (41%) | 1000000.000 · 1000.000 · 300.000 |
| `rg` | 158 (25%) | '6549387' · '3268452' · '2279181' |
| `razao_social` | 150 (24%) | 'CIMENTOS DO BRASIL S/A - CIBRASA' · 'BCR COMERCIO E INDUSTRIA SA' · 'NOVO HORIZONTE MATERIAIS DE CONSTRUCAO LTDA - ME' |
| `ie` | 123 (20%) | '150039948' · '5210278810023' · '153528419' |
| `referencia` | 90 (14%) | 'CAPANEMA' · 'S/C' · 'CHAC. CAPIVARI' |
| `email_adi` | 29 (5%) | 'novohorizontemc@yahoo.com.br' · 'santosrodolfo@yahoo.com.br' · 'RONALDOLIVIA@HOTMAIL.COM' |
| `nascimento_adi` | 25 (4%) | '1990-05-23' · '2016-05-23' · '1981-04-15' |
| `apelido_adi` | 22 (3%) | 'IRMAO DO PACA' · 'BAIXINHO' · 'SERRALHEIRO' |
| `sexo_adi` | 4 (1%) | ' ' |
| `estcivil_adi` | 4 (1%) | ' ' |
| `datahora_alteracao` | 4 (1%) | '2022-04-20 10:31:31' · '2022-07-13 11:43:13' · '2022-07-13 11:25:55' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+33)_

### `fornecedor` — 630 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 630 (100%) | 1 · 2 · 3 |
| `id_empresa` | 630 (100%) | 1 |
| `id_estado` | 630 (100%) | 14 · 11 · 17 |
| `id_cidade` | 630 (100%) | 184 · 228 · 207 |
| `tipo` | 630 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 630 (100%) | 'SEL' · 'Outros' |
| `nome` | 630 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NOVO HORIZONTE MATERIAIS DE CONSTRUCAO LTDA - ME' |
| `fone` | 630 (100%) | '(  )    -    ' |
| `fax` | 630 (100%) | '(  )    -    ' |
| `ativo` | 630 (100%) | '1' |
| `obs` | 628 (100%) | 'FONE: (91)993532144\nCONTATO: Novo Horizonte Materiais De C · 'FONE: \nCONTATO: -- Cliente usado para fazer a venda no bal · 'FONE: (91)34111200\nCONTATO: NASSAU\n\nMIGRACAO GESTOR SYS: |
| `cep` | 463 (73%) | '68682000' · '68702180' · '35543900' |
| `endereco` | 459 (73%) | 'R CAMETA' · 'RODOVIA BR 316 -KM 158' · 'ROD MG 329 -TREVO ORATORIOS - KM' |
| `bairro` | 399 (63%) | 'SEM BAIRRO' · 'QUATRO BOCAS' · 'INTERIOR' |
| `cnpj_cpf` | 335 (53%) | '00.000.000/0000-00' · '14.546.902/0001-32' · '04.898.425/0002-00' |
| `numero` | 302 (48%) | 'S N' · '68' · '8' |
| `ie` | 281 (45%) | '153528419' · '150039948' · '6549387' |
| `razao_social` | 152 (24%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NOVO HORIZONTE MATERIAIS DE CONSTRUCAO LTDA - ME' |
| `email_site` | 29 (5%) | 'novohorizontemc@yahoo.com.br' · 'santosrodolfo@yahoo.com.br' · 'RONALDOLIVIA@HOTMAIL.COM' |

_Sempre vazias:_ `id_planocontas`

### `fabricante` — 619 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 619 (100%) | 1 · 2 · 3 |
| `nome` | 619 (100%) | 'PADRAO' · 'IMBAT' · 'POLIBEL' |
| `datahora_alteracao` | 619 (100%) | '2022-04-20 10:31:31' · '2022-07-12 16:43:33' |
| `ativo` | 619 (100%) | '1' |

### `receber` — 571 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 571 (100%) | 1 · 2 · 3 |
| `id_empresa` | 571 (100%) | 1 |
| `id_cliente` | 571 (100%) | 48 · 63 · 89 |
| `id_usuario` | 571 (100%) | 1 |
| `id_cobrador` | 571 (100%) | 1 |
| `id_vendedor` | 571 (100%) | 1 |
| `id_operador` | 571 (100%) | 1 |
| `id_pagamento` | 571 (100%) | 6 |
| `id_planocontas` | 571 (100%) | 29 |
| `id_contamovimento` | 571 (100%) | 1 |
| `id_convenio` | 571 (100%) | 1 |
| `tipo` | 571 (100%) | 'FD' |
| `status` | 571 (100%) | 'CA' |
| `documento` | 571 (100%) | '00' |
| `n_documento` | 571 (100%) | 'ORC-167-1' · 'ORC-346-1' · 'ORC-710-2' |
| `lancamento` | 571 (100%) | '2016-11-04' · '2016-11-10' · '2016-11-22' |
| `emissao` | 571 (100%) | '2016-11-04 11:05:57' · '2016-11-10 11:05:57' · '2016-11-22 11:05:57' |
| `vencimento` | 571 (100%) | '2016-12-04' · '2016-12-20' · '2016-12-22' |
| `parcela` | 571 (100%) | '1/1' |
| `valor_original` | 571 (100%) | 13.990 · 50.000 · 199.990 |
| `obs` | 571 (100%) | 'COD TITULO: 91\nTITULO: ORC-167-1\nPEDIDO: CNF-000049\n\nMI · 'COD TITULO: 194\nTITULO: ORC-346-1\nPEDIDO: CNF-000128\n\nM · 'COD TITULO: 393\nTITULO: ORC-710-2\nPEDIDO: CNF-000296\n\nM |
| `historico` | 568 (99%) | 'Vlr. parcela da venda: 167 (CNF-000049)' · 'Vlr. parcela da venda: 346 (CNF-000128)' · 'Vlr. parcela da venda: 710 (CNF-000296)' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 94 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 94 (100%) | 1 · 2 · 3 |
| `descricao` | 94 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 94 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 94 (100%) | '2022-04-20 10:31:31' · '2022-07-12 16:37:37' |
| `ativo` | 94 (100%) | '1' |
| `nome` | 21 (22%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 71 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 71 (100%) | 1 · 2 · 3 |
| `nome` | 71 (100%) | 'PADRAO' · 'ABASTECIMENTO COMBUSTIVES' · 'AERONAVES, EMBARCACOES E SUAS PARTES' |
| `datahora_alteracao` | 71 (100%) | '2022-04-20 10:31:31' · '2022-07-12 16:26:29' |
| `ativo` | 71 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `pagar` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `id_usuario` | 44 (100%) | 1 |
| `id_empresa` | 44 (100%) | 1 |
| `id_pagamento` | 44 (100%) | 46 |
| `id_planocontas` | 44 (100%) | 108 |
| `id_fornecedor` | 44 (100%) | 7 · 171 · 91 |
| `id_contamovimento` | 44 (100%) | 1 |
| `tipo` | 44 (100%) | 'FP' |
| `status` | 44 (100%) | 'CA' |
| `documento` | 44 (100%) | '00' |
| `numero_nf` | 44 (100%) | '5718466-003' · '5718466-004' · '752496-003' |
| `lancamento` | 44 (100%) | '2022-04-01' · '2022-04-18' · '2022-05-06' |
| `emissao` | 44 (100%) | '2022-04-01 11:41:29' · '2022-04-18 11:41:29' · '2022-05-06 11:41:29' |
| `vencimento` | 44 (100%) | '2022-07-14' · '2022-08-13' · '2022-07-17' |
| `parcela` | 44 (100%) | '1/1' |
| `valor_original` | 44 (100%) | 556.180 · 2440.340 · 526.720 |
| `valor` | 44 (100%) | 556.180 · 2440.340 · 526.720 |
| `historico` | 44 (100%) | 'Parcela NF de Entrada: 5.718.466' · 'Parcela NF de Entrada: 752.496' · 'Parcela NF de Entrada: 643.639' |
| `obs` | 44 (100%) | 'COD TITULO: 48627\nTITULO: 5718466-003\nPEDIDO: \n\nMIGRACA · 'COD TITULO: 48628\nTITULO: 5718466-004\nPEDIDO: \n\nMIGRACA · 'COD TITULO: 49042\nTITULO: 752496-003\nPEDIDO: \n\nMIGRACAO |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `subcategoria` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `id_categoria` | 15 (100%) | 1 |
| `nome` | 15 (100%) | 'PADRAO' · 'CIMENTO' · 'FERRAMENTA ELETRICA' |
| `datahora_alteracao` | 15 (100%) | '2022-04-20 10:31:31' · '2022-07-12 16:39:20' |
| `ativo` | 15 (100%) | 1 |

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 8 (100%) | 'PA' |
| `id_estado` | 8 (100%) | 14 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 |
| `id_cfop` | 8 (100%) | 289 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `pis_saida` | 8 (100%) | '07' · '99' |
| `cofins_saida` | 8 (100%) | '07' · '99' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 7 (88%) | '25' · '82' · '73' |
| `icms_observacao_fiscal` | 7 (88%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 6 (75%) | '2' · '3' · '4' |

_Sempre vazias:_ `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

