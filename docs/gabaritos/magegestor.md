# Gabarito — MAGE Gestor

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `magegestor` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MAGE GESTOR` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 10.699 |
| `ncm` | 10.588 |
| `fabricante` | 1.252 |
| `subcategoria` | 1.138 |
| `cest` | 1.117 |
| `ajusteestoque` | 304 |
| `estoque` | 304 |
| `estoquesaldo` | 304 |
| `pagar` | 166 |
| `cliente` | 129 |
| `receber` | 66 |
| `fornecedor` | 53 |
| `unidade` | 37 |
| `categoria` | 31 |
| `grupotributacao` | 18 |
| **TOTAL** | **26.206** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 10.699 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10699 (100%) | 100000 · 100001 · 100002 |
| `nome` | 10699 (100%) | 'REFRI PET COCA COLA 2,5L' · 'ARROZ FLORA 5KG TIPO1' · 'FEIJAO CARIOCA GUARA 1KG' |
| `id_grupotributacao` | 10699 (100%) | 17 · 2 · 4 |
| `id_categoria` | 10699 (100%) | 30 · 3 · 19 |
| `id_cfop` | 10699 (100%) | 355 · 289 |
| `id_cst` | 10699 (100%) | 10 · 1 · 3 |
| `id_ncm` | 10699 (100%) | 333 · 144 · 96 |
| `id_cest` | 10699 (100%) | 193 · 80 · 1 |
| `id_fabricante` | 10699 (100%) | 237 · 408 · 486 |
| `id_fornecedor` | 10699 (100%) | 1 |
| `id_unidade` | 10699 (100%) | 1 · 9 · 37 |
| `id_subcategoria` | 10699 (100%) | 954 · 104 · 500 |
| `id_empresa` | 10699 (100%) | 1 |
| `pode_desconto` | 10699 (100%) | 'S' |
| `pode_fracionado` | 10699 (100%) | 'N' · 'S' |
| `pode_balanca` | 10699 (100%) | 'N' · 'S' |
| `pode_lote` | 10699 (100%) | 'N' |
| `pode_comissao` | 10699 (100%) | 'S' |
| `pode_lerpeso` | 10699 (100%) | 'N' |
| `pode_atualizarncm` | 10699 (100%) | 'S' |
| `datahora_cadastro` | 10699 (100%) | '2021-02-10 12:21:48' · '2021-02-11 12:21:48' · '2021-02-12 12:21:48' |
| `datahora_alteracao` | 10699 (100%) | '2023-04-06 13:50:33' · '2023-04-06 13:37:18' · '2023-04-06 13:50:49' |
| `qtd_embalagem` | 10699 (100%) | 1.000 |
| `tipo_produto` | 10699 (100%) | 'PRODUTO' |
| `observacoes` | 10699 (100%) | '\nPRODUTO DE MIGRACAO: 2023-04-06 13:38:07' |
| `rms_med` | 10699 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 10699 (100%) | 'S' |
| `trib_ipisaida` | 10699 (100%) | '03' |
| `trib_pissaida` | 10699 (100%) | '06' · '01' · '04' |
| `trib_cofinssaida` | 10699 (100%) | '06' · '01' · '04' |
| `trib_genero` | 10699 (100%) | '22' · '10' · '07' |
| `preco_venda` | 10694 (100%) | 8.990 · 24.990 · 10.990 |
| `codigo` | 10687 (100%) | '1' · '2' · '3' |
| `ativo` | 10459 (98%) | '1' |
| `trib_icmsaliqsaida` | 9522 (89%) | 17.000 · 12.000 · 19.000 |
| `codigo_barras` | 9519 (89%) | '7894900011593' · '7896272700013' · '7896711600010' |
| `preco_compra` | 7374 (69%) | 5.990 · 14.990 · 6.790 |
| `valor_compra` | 7374 (69%) | 5.990 · 14.990 · 6.790 |
| `preco_custo` | 7374 (69%) | 5.990 · 14.990 · 6.790 |
| `margem_lucro` | 6774 (63%) | 50.080 · 66.710 · 61.860 |
| `trib_pisaliqsaida` | 6184 (58%) | 1.650 · 0.650 |
| `trib_cofinsaliqsaida` | 6184 (58%) | 7.600 · 6.500 · 3.000 |
| `custo_medio` | 4208 (39%) | 6.790 · 34.740 · 26.000 |
| `trib_icmsaliqredbasecalcsaida` | 1117 (10%) | 7.000 · 9.000 · 12.000 |
| `estoque` | 304 (3%) | 2.000 · 1.000 · 4.000 |
| `referencia` | 109 (1%) | '5847585962522' · '602883578074' · '781161411811' |
| `estoque_max` | 14 (0%) | 50.000 · 100.000 · 300.000 |
| `estoque_minimo` | 13 (0%) | 10.000 · 5.000 · 20.000 |
| `tipo_med` | 4 (0%) | ' ' |
| `linha_med` | 4 (0%) | ' ' |
| `portaria_med` | 4 (0%) | ' ' |
| `med_classeterapeutica` | 4 (0%) | ' ' |
| `med_unidademedida` | 4 (0%) | ' ' |
| `med_usoprolongado` | 4 (0%) | ' ' |
| `comissao` | 4 (0%) | 40.000 · 1.000 · 3.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+18)_

### `ncm` — 10.588 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10588 (100%) | 1 · 2 · 3 |
| `codigo` | 10588 (100%) | '00000000' · '02010200' · '02012000' |
| `ativo` | 10588 (100%) | '1' |
| `vigenciainicio` | 10443 (99%) | '2022-11-20' |
| `vigenciafim` | 10443 (99%) | '2023-01-31' |
| `chave` | 10443 (99%) | 'BEA5CD' |
| `versao` | 10443 (99%) | '22.2.G' |
| `aliquota_estadual` | 10442 (99%) | 12.000 · 17.000 · 7.000 |
| `aliquota_nacional` | 10439 (99%) | 4.200 · 13.450 · 14.160 |
| `aliquota_internacional` | 10439 (99%) | 6.200 · 17.130 · 15.450 |
| `descricao` | 9836 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `fabricante` — 1.252 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1252 (100%) | 1 · 2 · 3 |
| `nome` | 1252 (100%) | 'PADRAO' · '3 CORACOES' · '3M' |
| `datahora_alteracao` | 1252 (100%) | '2022-04-20 10:31:31' · '2023-04-06 11:21:11' |
| `ativo` | 1252 (100%) | '1' |

### `subcategoria` — 1.138 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1138 (100%) | 1 · 2 · 3 |
| `id_categoria` | 1138 (100%) | 1 |
| `nome` | 1138 (100%) | 'PADRAO' · 'A4 DATAPEL' · 'ABACAXI ATE 900G LT' |
| `datahora_alteracao` | 1138 (100%) | '2022-04-20 10:31:31' · '2023-04-06 09:37:17' |
| `ativo` | 1138 (100%) | 1 |

### `cest` — 1.117 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1117 (100%) | 1 · 2 · 3 |
| `cest` | 1117 (100%) | '0000000' · '0107100' · '0109000' |
| `ncm` | 1117 (100%) | '00000000' · '85392' · '39191000' |
| `descricao` | 1105 (99%) | 'PADRAO' · 'Lampadas e tubos de incandescancia, exceto de raios ultravi · 'Fitas, tiras, adesivos, autocolantes, de plastico, refletor |

### `ajusteestoque` — 304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 304 (100%) | 1 |
| `id_localestoque` | 304 (100%) | 1 |
| `id_produto` | 304 (100%) | 100093 · 100260 · 100312 |
| `id_usuario` | 304 (100%) | 1 |
| `estoque_desejado` | 304 (100%) | 2.000 · 1.000 · 4.000 |
| `diferenca` | 304 (100%) | 2.000 · 1.000 · 4.000 |
| `data_hora` | 304 (100%) | '2023-04-06 13:38:17' |
| `obs` | 304 (100%) | 'MIGRACAO' |
| `status` | 304 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 304 (100%) | 1 |
| `id_localestoque` | 304 (100%) | 1 |
| `id_controle` | 304 (100%) | 1 · 2 · 3 |
| `id_produto` | 304 (100%) | 100093 · 100260 · 100312 |
| `quantidade` | 304 (100%) | 2.000 · 1.000 · 4.000 |
| `data_hora` | 304 (100%) | '2023-04-06 13:38:17' |
| `operacao` | 304 (100%) | 'E' |
| `tipo` | 304 (100%) | 'AE' |
| `descricao_tipo` | 304 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 304 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 304 (100%) | 1 |
| `id_produto` | 304 (100%) | 100093 · 100260 · 100312 |
| `id_localestoque` | 304 (100%) | 1 |
| `quantidade` | 304 (100%) | 2.000 · 1.000 · 4.000 |
| `datahora_alteracao` | 304 (100%) | '2023-04-06 13:38:18' |

### `pagar` — 166 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 166 (100%) | 1 · 2 · 3 |
| `id_usuario` | 166 (100%) | 1 |
| `id_empresa` | 166 (100%) | 1 |
| `id_pagamento` | 166 (100%) | 46 |
| `id_planocontas` | 166 (100%) | 108 |
| `id_fornecedor` | 166 (100%) | 58 · 59 · 3 |
| `id_contamovimento` | 166 (100%) | 1 |
| `tipo` | 166 (100%) | 'FP' |
| `status` | 166 (100%) | 'CA' |
| `documento` | 166 (100%) | '00' |
| `lancamento` | 166 (100%) | '2022-05-12' · '2022-05-13' · '2022-05-10' |
| `emissao` | 166 (100%) | '2022-05-12 13:36:22' · '2022-05-13 13:36:22' · '2022-05-10 13:36:22' |
| `vencimento` | 166 (100%) | '2022-05-26' · '2022-06-02' · '2022-06-09' |
| `parcela` | 166 (100%) | '1/1' |
| `valor_original` | 166 (100%) | 419.250 · 379.040 · 379.030 |
| `valor` | 166 (100%) | 419.250 · 379.040 · 379.030 |
| `historico` | 166 (100%) | 'MIGRACAO MAGE GESTOR: 2023-04-06 13:36:22' |
| `valor_arec` | 166 (100%) | 419.250 · 379.040 · 379.030 |
| `obs` | 166 (100%) | 'HISTORICO: DUPLICATA NF. ENTRADA LANC. 1\nDOCUMENTO: NF. EN |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 129 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 129 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 129 (100%) | '9' |
| `nome` | 129 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `ativo` | 129 (100%) | '1' |
| `tipo` | 129 (100%) | 'F' · 'J' |
| `id_pais` | 129 (100%) | 34 |
| `id_estado` | 129 (100%) | 22 · 9 |
| `id_cidade` | 129 (100%) | 51 · 5464 · 5440 |
| `id_estado2` | 129 (100%) | 22 · 9 |
| `id_cidade2` | 129 (100%) | 51 · 5464 · 5440 |
| `id_empresa` | 129 (100%) | 1 |
| `data_cadastro` | 129 (100%) | '2019-09-25' · '2022-05-14' · '2022-05-16' |
| `pode_aprazo` | 129 (100%) | 'S' |
| `pode_cartacobranca` | 129 (100%) | 'S' |
| `tabela_preco` | 129 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 129 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 129 (100%) | '(  )    -    ' |
| `avalista_cpf` | 127 (98%) | '   .   .   -  ' |
| `avalista_fone` | 127 (98%) | '(  )    -    ' |
| `numero` | 127 (98%) | 'SN' · '989' |
| `obs` | 127 (98%) | 'MIGRACAO MAGE GESTOR: 2023-04-06 13:47:28' |
| `cpf_cnpj` | 119 (92%) | '00000000000' · '13487544601' · '43338979800' |
| `limite_credito` | 19 (15%) | 500.000 · 200.000 · 700.000 |
| `nascimento_adi` | 7 (5%) | '2019-08-28' · '1997-02-03' · '1990-11-28' |
| `sexo_adi` | 4 (3%) | ' ' |
| `estcivil_adi` | 4 (3%) | ' ' |
| `datahora_alteracao` | 4 (3%) | '2022-04-20 10:31:31' · '2023-04-06 13:48:34' · '2023-04-06 13:48:37' |
| `razao_social` | 3 (2%) | 'BS DISTRIBUIDORA E ATACADO DE SORVETES LTDA' · 'CONSUMIDOR FINAL' |
| `bairro` | 2 (2%) | 'COD SANTA RITA 8 ETAPA' · 'MANSOES CAMARGO' |
| `ie` | 1 (1%) | '107720019' |
| `endereco` | 1 (1%) | 'AV INTERLIGACAO' |
| `referencia` | 1 (1%) | 'QUADRA05 LOTE 01' |
| `cep` | 1 (1%) | '74370521' |
| `email_adi` | 1 (1%) | 'clarencio@fococontabilidade.com' |

_Sempre vazias:_ `im`, `rg`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+35)_

### `receber` — 66 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 66 (100%) | 1 · 2 · 3 |
| `id_empresa` | 66 (100%) | 1 |
| `id_cliente` | 66 (100%) | 189 · 94 · 190 |
| `id_usuario` | 66 (100%) | 1 |
| `id_cobrador` | 66 (100%) | 1 |
| `id_vendedor` | 66 (100%) | 1 |
| `id_operador` | 66 (100%) | 1 |
| `id_pagamento` | 66 (100%) | 6 |
| `id_planocontas` | 66 (100%) | 28 |
| `id_contamovimento` | 66 (100%) | 1 |
| `tipo` | 66 (100%) | 'FD' |
| `status` | 66 (100%) | 'CA' |
| `documento` | 66 (100%) | '00' |
| `n_documento` | 66 (100%) | 'NFCe: 081589' · 'NFCe: 091499' · 'NFCe: 091509' |
| `lancamento` | 66 (100%) | '2022-09-01' · '2022-09-30' · '2022-10-02' |
| `emissao` | 66 (100%) | '2022-09-01 13:47:48' · '2022-09-30 13:47:48' · '2022-10-02 13:47:48' |
| `vencimento` | 66 (100%) | '2022-11-01' · '2022-10-31' · '2022-11-02' |
| `parcela` | 66 (100%) | '1/1' |
| `valor_original` | 66 (100%) | 0.740 · 14.730 · 8.990 |
| `historico` | 66 (100%) | 'MIGRACAO MAGE GESTOR: 2023-04-06 13:47:48' |
| `obs` | 66 (100%) | 'HISTORICO: PARCELA 0 REF VENDA PDV ' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 53 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 53 (100%) | 1 · 2 · 3 |
| `id_empresa` | 53 (100%) | 1 |
| `id_estado` | 53 (100%) | 14 · 9 · 7 |
| `id_cidade` | 53 (100%) | 184 · 5448 · 5390 |
| `tipo` | 53 (100%) | 'J' |
| `tipo_fornecedor` | 53 (100%) | 'SEL' · 'Outros' |
| `nome` | 53 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MULTI-MARCAS' |
| `razao_social` | 53 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MULTI-MARCAS INDUSTRIA DE PRODUTOS HIGIENICOS LTDA' |
| `cnpj_cpf` | 53 (100%) | '00.000.000/0000-00' · '31.277.525/0001-00' · '10.912.900/0002-40' |
| `bairro` | 53 (100%) | 'SEM BAIRRO' · 'FAZ. FUNDAO / INDAIA' · 'JARDIM ELDORADO' |
| `fone` | 53 (100%) | '(  )    -    ' · '(62)3348-1477' · '(62)3310-3500' |
| `fax` | 53 (100%) | '(  )    -    ' |
| `ativo` | 53 (100%) | '1' |
| `ie` | 51 (96%) | '107402980' · '104868090' · '103970169' |
| `endereco` | 51 (96%) | 'ROD. TEREZOPOLIS A NEROPOLIS KM 02' · 'BR 153 KM 52 QD 0 LT 16' · 'AV UNIVERSITARIA' |
| `cep` | 51 (96%) | '75175000' · '75045190' · '75070415' |
| `obs` | 51 (96%) | 'MIGRACAO MAGE GESTOR: 2023-04-06 13:13:35' |
| `numero` | 31 (58%) | '3860' · 'KM02' · '5300' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 37 (100%) | '2022-04-20 10:31:31' · '2023-04-06 08:53:55' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 21 (57%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 31 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31 (100%) | 1 · 2 · 3 |
| `nome` | 31 (100%) | 'PADRAO' · 'ACOUGUE' · 'ALIMENTO BASICO LEVE' |
| `datahora_alteracao` | 31 (100%) | '2022-04-20 10:31:31' · '2023-04-06 09:33:03' |
| `ativo` | 31 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 18 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 18 (100%) | 1 · 2 · 3 |
| `nome` | 18 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGEM |
| `uf` | 18 (100%) | 'PA' · 'GO' |
| `id_estado` | 18 (100%) | 14 · 9 |
| `id_ncm` | 18 (100%) | 1 |
| `id_cst` | 18 (100%) | 14 · 1 · 3 |
| `id_cfop` | 18 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 18 (100%) | 414 |
| `id_cfop_devolucao` | 18 (100%) | 23 |
| `id_cfop_transferencia` | 18 (100%) | 311 |
| `ncm` | 18 (100%) | '00000000' |
| `pis_saida` | 18 (100%) | '07' · '01' · '04' |
| `cofins_saida` | 18 (100%) | '07' · '01' · '04' |
| `ativo` | 18 (100%) | '1' |
| `genero` | 17 (94%) | '10' · '33' · '07' |
| `icms_observacao_fiscal` | 17 (94%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 7 (39%) | 17.000 · 19.000 · 12.000 |
| `pis_saida_aliquota` | 5 (28%) | 1.650 · 0.650 |
| `cofins_saida_aliquota` | 5 (28%) | 7.600 · 3.000 |

_Sempre vazias:_ `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `preco_cmv`

