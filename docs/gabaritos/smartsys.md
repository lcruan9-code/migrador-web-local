# Gabarito — Smartsys

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `smartsys` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SMARTSYS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.445 |
| `produto` | 3.379 |
| `ajusteestoque` | 1.824 |
| `estoque` | 1.824 |
| `estoquesaldo` | 1.824 |
| `cest` | 1.263 |
| `fabricante` | 241 |
| `receber` | 124 |
| `categoria` | 72 |
| `fornecedor` | 61 |
| `unidade` | 38 |
| `cliente` | 32 |
| `grupotributacao` | 2 |
| **TOTAL** | **21.129** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.445 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10445 (100%) | 1 · 2 · 3 |
| `codigo` | 10445 (100%) | '00000000' · '04022110' · '15079011' |
| `ativo` | 10445 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 7.000 · 17.000 · 21.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 14.830 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 30.760 · 22.460 |
| `descricao` | 10408 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '05' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 3.379 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3379 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3379 (100%) | '000002' · '000003' · '000004' |
| `nome` | 3379 (100%) | 'DIVERSOS' · 'LEITE ELEGE 1LT' · 'OLEO SOYA 900ML' |
| `id_grupotributacao` | 3379 (100%) | 2 |
| `id_categoria` | 3379 (100%) | 1 · 18 · 44 |
| `id_cfop` | 3379 (100%) | 289 |
| `id_cst` | 3379 (100%) | 6 |
| `id_ncm` | 3379 (100%) | 1 · 3 · 2 |
| `id_cest` | 3379 (100%) | 1 · 2 · 3 |
| `id_fabricante` | 3379 (100%) | 1 · 210 · 3 |
| `id_fornecedor` | 3379 (100%) | 1 · 28 · 45 |
| `id_unidade` | 3379 (100%) | 1 · 9 · 14 |
| `id_subcategoria` | 3379 (100%) | 1 |
| `id_empresa` | 3379 (100%) | 1 |
| `pode_desconto` | 3379 (100%) | 'S' |
| `pode_fracionado` | 3379 (100%) | 'N' · 'S' |
| `pode_balanca` | 3379 (100%) | 'N' · 'S' |
| `pode_lote` | 3379 (100%) | 'N' |
| `pode_comissao` | 3379 (100%) | 'S' |
| `pode_lerpeso` | 3379 (100%) | 'N' |
| `pode_atualizarncm` | 3379 (100%) | 'S' |
| `datahora_cadastro` | 3379 (100%) | '2022-11-17 15:31:50' · '2022-11-18 15:31:50' · '2022-11-19 15:31:50' |
| `datahora_alteracao` | 3379 (100%) | '2023-06-13 15:40:25' |
| `preco_venda` | 3379 (100%) | 1.000 · 6.350 · 7.990 |
| `qtd_embalagem` | 3379 (100%) | 1.000 |
| `tipo_produto` | 3379 (100%) | 'PRODUTO' |
| `ativo` | 3379 (100%) | '1' |
| `observacoes` | 3379 (100%) | '\nPRODUTO DE MIGRACAO: 2023-06-13 15:40:43' |
| `rms_med` | 3379 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 3379 (100%) | 'S' |
| `trib_pissaida` | 3379 (100%) | '99' |
| `trib_cofinssaida` | 3379 (100%) | '99' |
| `trib_genero` | 3379 (100%) | '00' · '15' · '04' |
| `codigo_barras` | 2703 (80%) | '7891107101621' · '7898215151708' · '736532497314' |
| `preco_compra` | 2404 (71%) | 1.000 · 5.290 · 5.250 |
| `valor_compra` | 2404 (71%) | 1.000 · 5.290 · 5.250 |
| `preco_custo` | 2404 (71%) | 1.000 · 5.290 · 5.250 |
| `margem_lucro` | 2341 (69%) | 20.040 · 52.190 · 20.030 |
| `estoque` | 1824 (54%) | 14.000 · 136.000 · 3.000 |
| `preco_antigo` | 190 (6%) | 1.000 · 9.990 · 4.300 |
| `referencia` | 51 (2%) | ',' · '606529582166' · '6927556293851' |
| `preco_venda2` | 41 (1%) | 6.750 · 4.990 · 7.990 |
| `margem_lucro2` | 28 (1%) | 28.570 · 15.510 · 30.300 |
| `data_promocaoinicial` | 24 (1%) | '2023-02-28' · '2022-12-16' · '2023-04-25' |
| `data_promocaofinal` | 21 (1%) | '2023-07-01' · '2023-05-21' · '2023-01-27' |
| `preco_promocao` | 13 (0%) | 3.190 · 2.990 · 3.990 |
| `estoque_minimo` | 2 (0%) | 2.000 |
| `estoque_max` | 2 (0%) | 12.000 |
| `preco_venda3` | 2 (0%) | 14.450 · 4.050 |
| `margem_lucro3` | 2 (0%) | 116.970 · 1.500 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `valor_frete`, `ipi`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`
 _(+23)_

### `ajusteestoque` — 1.824 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1824 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1824 (100%) | 1 |
| `id_localestoque` | 1824 (100%) | 1 |
| `id_produto` | 1824 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 1824 (100%) | 1 |
| `estoque_desejado` | 1824 (100%) | 14.000 · 136.000 · 3.000 |
| `diferenca` | 1824 (100%) | 14.000 · 136.000 · 3.000 |
| `data_hora` | 1824 (100%) | '2023-06-13 15:41:17' |
| `obs` | 1824 (100%) | 'MIGRACAO' |
| `status` | 1824 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 1.824 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1824 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1824 (100%) | 1 |
| `id_localestoque` | 1824 (100%) | 1 |
| `id_controle` | 1824 (100%) | 1 · 2 · 3 |
| `id_produto` | 1824 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 1824 (100%) | 14.000 · 136.000 · 3.000 |
| `data_hora` | 1824 (100%) | '2023-06-13 15:41:17' |
| `operacao` | 1824 (100%) | 'E' |
| `tipo` | 1824 (100%) | 'AE' |
| `descricao_tipo` | 1824 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1824 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.824 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1824 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1824 (100%) | 1 |
| `id_produto` | 1824 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 1824 (100%) | 1 |
| `quantidade` | 1824 (100%) | 14.000 · 136.000 · 3.000 |
| `datahora_alteracao` | 1824 (100%) | '2023-06-13 15:41:17' |

### `cest` — 1.263 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1263 (100%) | 1 · 2 · 3 |
| `cest` | 1263 (100%) | '0000000' · '0301500' · '0800600' |
| `ncm` | 1263 (100%) | '00000000' · '210690' · '82029100' |
| `descricao` | 1263 (100%) | 'PADRAO' · 'Bebidas hidroeletrolaticas (isotanicas) em embalagem com ca · 'Laminas de serras maquinas' |

### `fabricante` — 241 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 241 (100%) | 1 · 2 · 3 |
| `nome` | 241 (100%) | 'PADRAO' · ' SANTENO' · '3F' |
| `datahora_alteracao` | 241 (100%) | '2022-04-20 10:31:31' · '2023-06-13 15:10:03' |
| `ativo` | 241 (100%) | '1' |

### `receber` — 124 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 124 (100%) | 1 · 2 · 3 |
| `id_empresa` | 124 (100%) | 1 |
| `id_cliente` | 124 (100%) | 10 · 14 · 8 |
| `id_usuario` | 124 (100%) | 1 |
| `id_cobrador` | 124 (100%) | 1 |
| `id_vendedor` | 124 (100%) | 1 |
| `id_operador` | 124 (100%) | 1 |
| `id_pagamento` | 124 (100%) | 6 |
| `id_planocontas` | 124 (100%) | 28 |
| `id_contamovimento` | 124 (100%) | 1 |
| `tipo` | 124 (100%) | 'FD' |
| `status` | 124 (100%) | 'CA' |
| `documento` | 124 (100%) | '00' |
| `n_documento` | 124 (100%) | '2922P01/01' · '2926P01/01' · '3142P01/01' |
| `lancamento` | 124 (100%) | '2022-12-16' · '2022-12-18' · '2022-12-20' |
| `emissao` | 124 (100%) | '2022-12-16 15:38:27' · '2022-12-18 15:38:27' · '2022-12-20 15:38:27' |
| `vencimento` | 124 (100%) | '2023-01-16' · '2023-01-18' · '2023-01-20' |
| `parcela` | 124 (100%) | '1/1' |
| `valor_original` | 124 (100%) | 6.000 · 31.950 · 17.950 |
| `historico` | 124 (100%) | 'MIGRACAO INFORTEC: 2023-06-13 15:38:27' |
| `obs` | 124 (100%) | 'COD VENDA: 2922P01\nTIPO: Promissoria\nCUPOM: ' · 'COD VENDA: 2926P01\nTIPO: Promissoria\nCUPOM: ' · 'COD VENDA: 3142P01\nTIPO: Promissoria\nCUPOM: ' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `categoria` — 72 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 72 (100%) | 1 · 2 · 3 |
| `nome` | 72 (100%) | 'PADRAO' · 'ABRACADEIRAS' · 'ACABAMENTO' |
| `datahora_alteracao` | 72 (100%) | '2022-04-20 10:31:31' · '2023-06-13 15:07:13' |
| `ativo` | 72 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fornecedor` — 61 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 61 (100%) | 1 · 2 · 3 |
| `id_empresa` | 61 (100%) | 1 |
| `id_estado` | 61 (100%) | 14 · 11 |
| `id_cidade` | 61 (100%) | 184 · 189 · 2440 |
| `tipo` | 61 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 61 (100%) | 'SEL' · 'Outros' |
| `nome` | 61 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BAZAR' |
| `fone` | 61 (100%) | '(  )    -    ' |
| `fax` | 61 (100%) | '(  )    -    ' |
| `ativo` | 61 (100%) | '1' |
| `obs` | 59 (97%) | 'FONE-1: \nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2: \nCEL-1: · 'FONE-1: 3311-3800\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2: |
| `bairro` | 6 (10%) | 'SEM BAIRRO' · 'NOVO ESTRELA' · 'NOVA OLINDA' |
| `endereco` | 5 (8%) | 'AVENIDA MAXIMINO PORPINO DA SILVA' · 'AV; PRESIDENTE G. VAGAS' · 'TRAVESSA MOEMA' |
| `cep` | 5 (8%) | '68743650' · '00384023' · '6879500' |
| `numero` | 4 (7%) | '05555' · '02748' · '03603' |
| `razao_social` | 3 (5%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISTRIMIX' |
| `cnpj_cpf` | 3 (5%) | '00.000.000/0000-00' · '05.896.729/0001-01' |
| `ie` | 1 (2%) | 'ISENTO' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2022-04-20 10:31:31' · '2023-06-13 15:13:14' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 32 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 32 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 32 (100%) | '9' |
| `nome` | 32 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'EDIZEIA NUNES' |
| `ativo` | 32 (100%) | '1' |
| `tipo` | 32 (100%) | 'F' |
| `id_pais` | 32 (100%) | 34 |
| `id_estado` | 32 (100%) | 22 · 14 |
| `id_cidade` | 32 (100%) | 51 · 189 |
| `id_estado2` | 32 (100%) | 22 · 14 |
| `id_cidade2` | 32 (100%) | 51 · 189 |
| `id_empresa` | 32 (100%) | 1 |
| `data_cadastro` | 32 (100%) | '2019-09-25' · '2022-12-05' · '2022-12-06' |
| `pode_aprazo` | 32 (100%) | 'S' |
| `pode_cartacobranca` | 32 (100%) | 'S' |
| `tabela_preco` | 32 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 32 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 32 (100%) | '(  )    -    ' |
| `avalista_cpf` | 32 (100%) | '   .   .   -  ' |
| `avalista_fone` | 32 (100%) | '(  )    -    ' |
| `numero` | 30 (94%) | 'SN' · '00000' · '00002' |
| `obs` | 30 (94%) | 'FONE-1: \nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO DESTAK SISTEM |
| `apelido_adi` | 30 (94%) | 'EDIZEIA NUNES' · 'FABIO LUCAS' · 'ALESSANDRO ' |
| `limite_credito` | 27 (84%) | 1000.000 · 200.000 · 500.000 |
| `bairro` | 4 (12%) | 'COAB' · 'ANA JULIA' · 'BURITI' |
| `cpf_cnpj` | 2 (6%) | '00000000000' |
| `sexo_adi` | 2 (6%) | ' ' |
| `estcivil_adi` | 2 (6%) | ' ' |
| `datahora_alteracao` | 2 (6%) | '2022-04-20 10:31:31' |
| `endereco` | 1 (3%) | '19 DE ABRIL' |

_Sempre vazias:_ `ie`, `im`, `rg`, `razao_social`, `referencia`, `cep`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`
 _(+40)_

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 41  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGEM |
| `uf` | 2 (100%) | 'PA' |
| `id_estado` | 2 (100%) | 14 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 6 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' · '99' |
| `cofins_saida` | 2 (100%) | '07' · '99' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

