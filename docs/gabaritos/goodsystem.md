# Gabarito — GOOD System

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `goodsystem` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GOOD_SYSTEM` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - BANCO - PEGAR PASTA DATA.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 36.510 |
| `ncm` | 10.473 |
| `ajusteestoque` | 1.877 |
| `estoquesaldo` | 1.877 |
| `estoque` | 1.877 |
| `cest` | 1.131 |
| `fornecedor` | 92 |
| `receber` | 53 |
| `unidade` | 41 |
| `cst` | 23 |
| `pagamento` | 15 |
| `cliente` | 11 |
| `categoria` | 9 |
| `grupotributacao` | 4 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **53.995** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 36.510 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36510 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 36510 (100%) | '1' · '2' · '3' |
| `nome` | 36510 (100%) | 'E* - DIVERSOS' · 'DES AEROSOL REXONA BAMBOO 150ML' · 'REXONA MEN LIMITED EDITION' |
| `id_grupotributacao` | 36510 (100%) | 3 · 4 · 2 |
| `id_categoria` | 36510 (100%) | 1 · 2 · 4 |
| `id_cfop` | 36510 (100%) | 289 |
| `id_cst` | 36510 (100%) | 15 · 22 · 14 |
| `id_ncm` | 36510 (100%) | 478 · 672 · 473 |
| `id_cest` | 36510 (100%) | 1 · 276 · 45 |
| `id_fabricante` | 36510 (100%) | 1 |
| `id_fornecedor` | 36510 (100%) | 3 · 72 · 11 |
| `id_unidade` | 36510 (100%) | 1 · 4 · 6 |
| `id_subcategoria` | 36510 (100%) | 1 |
| `id_empresa` | 36510 (100%) | 1 |
| `pode_desconto` | 36510 (100%) | 'S' |
| `pode_fracionado` | 36510 (100%) | 'N' · 'S' |
| `pode_balanca` | 36510 (100%) | 'N' · 'S' |
| `pode_lote` | 36510 (100%) | 'N' |
| `pode_comissao` | 36510 (100%) | 'S' |
| `pode_lerpeso` | 36510 (100%) | 'N' |
| `pode_atualizarncm` | 36510 (100%) | 'S' |
| `datahora_cadastro` | 36510 (100%) | '2024-08-20 15:21:32' |
| `datahora_alteracao` | 36510 (100%) | '2024-08-20 15:21:37' · '2024-08-20 15:33:53' · '2024-08-20 15:33:30' |
| `preco_compra` | 36510 (100%) | 8.2000 · 11.6800 · 10.7100 |
| `valor_compra` | 36510 (100%) | 8.2000 · 11.6800 · 10.7100 |
| `preco_custo` | 36510 (100%) | 8.2000 · 11.6800 · 10.7100 |
| `custo_medio` | 36510 (100%) | 0.0000 |
| `preco_venda` | 36510 (100%) | 10.7500 · 14.9900 · 14.4900 |
| `margem_ideal` | 36510 (100%) | 0.0000 |
| `margem_lucro` | 36510 (100%) | 31.1000 · 28.3400 · 35.2900 |
| `desconto_max` | 36510 (100%) | 0.0000 |
| `preco_venda2` | 36510 (100%) | 0.0000 · 15.5650 · 9.0000 |
| `margem_lucro2` | 36510 (100%) | 0.0000 · 10.0000 · 20.1600 |
| `qtd_minimapv2` | 36510 (100%) | 0.0000 |
| `desconto_max2` | 36510 (100%) | 0.0000 |
| `preco_venda3` | 36510 (100%) | 0.0000 |
| `margem_lucro3` | 36510 (100%) | 0.0000 |
| `qtd_minimapv3` | 36510 (100%) | 0.0000 |
| `desconto_max3` | 36510 (100%) | 0.0000 |
| `preco_venda4` | 36510 (100%) | 0.0000 |
| `margem_lucro4` | 36510 (100%) | 0.0000 |
| `qtd_minimapv4` | 36510 (100%) | 0.0000 |
| `desconto_max4` | 36510 (100%) | 0.0000 |
| `preco_antigo` | 36510 (100%) | 0.0000 |
| `valor_frete` | 36510 (100%) | 0.0000 |
| `ipi` | 36510 (100%) | 0.0000 |
| `preco_promocao` | 36510 (100%) | 10.7500 · 14.9900 · 14.4900 |
| `comissao` | 36510 (100%) | 0.0000 |
| `comissao_valor` | 36510 (100%) | 0.0000 |
| `fidelidade_pontos` | 36510 (100%) | 0.0000 |
| `estoque` | 36510 (100%) | 0.0000 · 1.0000 · 10.0000 |
| `estoque_minimo` | 36510 (100%) | 0.0000 · 1.0000 · 24.0000 |
| `estoque_max` | 36510 (100%) | 0.0000 · 24.0000 · 12.0000 |
| `estoque_tara` | 36510 (100%) | 0.0000 |
| `qtd_embalagem` | 36510 (100%) | 1.0000 |
| `peso_bruto` | 36510 (100%) | 0.0000 |
| `peso_liquido` | 36510 (100%) | 0.0000 |
| `tipo_produto` | 36510 (100%) | 'PRODUTO' |
| `observacoes` | 36510 (100%) | '\nPRODUTO DE MIGRACAO: 2024-08-20 15:26:32' |
| `rms_med` | 36510 (100%) | '...-' · '1.0963.0056.001-1' · 'I.SENT.O.-' |
| `comb_percentualgaspetroleo` | 36510 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 36510 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 36510 (100%) | 0.0000 |
| `comb_valorpartida` | 36510 (100%) | 0.0000 |
| `med_podeatualizar` | 36510 (100%) | 'S' |
| `med_precovendafpop` | 36510 (100%) | 0.0000 |
| `med_margemfpop` | 36510 (100%) | 0.0000 |
| `med_apresentacaofpop` | 36510 (100%) | 0.0000 |
| `trib_issaliqsaida` | 36510 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 36510 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 36510 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 36510 (100%) | 0.0000 |
| `trib_ipisaida` | 36510 (100%) | '53' |
| `trib_ipialiqsaida` | 36510 (100%) | 0.0000 |
| `trib_pissaida` | 36510 (100%) | '07' |
| `trib_pisaliqsaida` | 36510 (100%) | 0.0000 |
| `trib_cofinssaida` | 36510 (100%) | '07' |
| `trib_cofinsaliqsaida` | 36510 (100%) | 0.0000 |
| `trib_genero` | 36510 (100%) | '33' · '64' · '21' |
| `ativo` | 36509 (100%) | '1' |
| `codigo_barras` | 35702 (98%) | '7791293032474' · '7791293032498' · '7791293011745' |
| `referencia` | 522 (1%) | '6930659700683' · '789624850029' · '0000000140798' |
| `descricao` | 339 (1%) | 'VERBENA DA SICILIA' · 'JASMIM DO NILO' · '4092' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `med_precovendafpopbolsafamilia` | 2 (0%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 2 (0%) | 0.0000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.473 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10473 (100%) | 1 · 2 · 3 |
| `codigo` | 10473 (100%) | '00000000' · '01051110' · '01051190' |
| `aliquota_nacional` | 10473 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10473 (100%) | 6.2000 · 15.4500 · 16.5100 |
| `aliquota_estadual` | 10473 (100%) | 0.0000 · 20.0000 · 12.0000 |
| `aliquota_municipal` | 10473 (100%) | 0.0000 |
| `ativo` | 10473 (100%) | '1' |
| `vigenciainicio` | 10458 (100%) | '2024-05-20' |
| `vigenciafim` | 10458 (100%) | '2024-06-30' |
| `chave` | 10458 (100%) | '691A69' |
| `versao` | 10458 (100%) | '24.1.E' |
| `descricao` | 9623 (92%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `ajusteestoque` — 1.877 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1877 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1877 (100%) | 1 |
| `id_localestoque` | 1877 (100%) | 1 |
| `id_produto` | 1877 (100%) | 100005 · 100013 · 100099 |
| `id_usuario` | 1877 (100%) | 1 |
| `estoque_desejado` | 1877 (100%) | 1.0000 · 10.0000 · 18.0000 |
| `estoque_antigo` | 1877 (100%) | 0.0000 |
| `diferenca` | 1877 (100%) | 1.0000 · 10.0000 · 18.0000 |
| `data_hora` | 1877 (100%) | '2024-08-20 15:26:46' |
| `obs` | 1877 (100%) | 'MIGRACAO' |
| `status` | 1877 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.877 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1877 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1877 (100%) | 1 |
| `id_produto` | 1877 (100%) | 100005 · 100013 · 100099 |
| `id_localestoque` | 1877 (100%) | 1 |
| `quantidade` | 1877 (100%) | 1.0000 · 10.0000 · 18.0000 |
| `datahora_alteracao` | 1877 (100%) | '2024-08-20 15:26:46' |

### `estoque` — 1.877 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1877 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1877 (100%) | 1 |
| `id_localestoque` | 1877 (100%) | 1 |
| `id_controle` | 1877 (100%) | 1 · 2 · 3 |
| `id_produto` | 1877 (100%) | 100005 · 100013 · 100099 |
| `quantidade` | 1877 (100%) | 1.0000 · 10.0000 · 18.0000 |
| `data_hora` | 1877 (100%) | '2024-08-20 15:26:46' |
| `operacao` | 1877 (100%) | 'E' |
| `tipo` | 1877 (100%) | 'AE' |
| `descricao_tipo` | 1877 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1877 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.131 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1131 (100%) | 1 · 2 · 3 |
| `cest` | 1131 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1131 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1106 (98%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `fornecedor` — 92 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 92 (100%) | 1 · 2 · 3 |
| `id_empresa` | 92 (100%) | 1 |
| `id_estado` | 92 (100%) | 14 · 10 · 9 |
| `id_cidade` | 92 (100%) | 184 · 622 · 466 |
| `tipo` | 92 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 92 (100%) | 'SEL' · 'Outros' |
| `nome` | 92 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ESTOQUE INTERNO DA LOJA' |
| `fone` | 92 (100%) | '(  )     -   ' · '(  )     -    ' · '(98)99191-4910' |
| `fax` | 92 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 92 (100%) | '1' |
| `obs` | 90 (98%) | 'FONE: \nFAX: \nCELULAR: \nCONTATO: \nFONE VENDEDOR: \nMIGRA · 'FONE: (98)3231-5608\nFAX: \nCELULAR: (98)99191-4910\nCONTAT · 'FONE: (89)3515-6300\nFAX: \nCELULAR: \nCONTATO: \nFONE VEND |
| `cep` | 83 (90%) | '65415000' · '65090272' · '65660000' |
| `endereco` | 59 (64%) | 'RUA CENTRAL' · 'AV 5 LT 1 QD D MOD A1' · 'ROD.BR230' |
| `razao_social` | 52 (57%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARTINS COMERCIO E SERVICOS DE DISTRIBUICAO' |
| `cnpj_cpf` | 52 (57%) | '00.000.000/0000-00' · '43.214.055/0026-65' · '07.222.185/0009-85' |
| `bairro` | 49 (53%) | 'SEM BAIRRO' · 'TRESIDELA' · 'D.INDUSTRIAL' |
| `numero` | 46 (50%) | 'SN' · '01' · '1975' |
| `ie` | 43 (47%) | '121335798' · '122134389' · '123511003' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `receber` — 53 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 53 (100%) | 1 · 2 · 3 |
| `id_empresa` | 53 (100%) | 1 |
| `id_cliente` | 53 (100%) | 6 · 11 · 8 |
| `id_usuario` | 53 (100%) | 1 |
| `id_cobrador` | 53 (100%) | 1 |
| `id_vendedor` | 53 (100%) | 1 |
| `id_operador` | 53 (100%) | 1 |
| `id_pagamento` | 53 (100%) | 6 |
| `id_planocontas` | 53 (100%) | 29 |
| `id_contamovimento` | 53 (100%) | 1 |
| `id_convenio` | 53 (100%) | 1 |
| `tipo` | 53 (100%) | 'FD' |
| `status` | 53 (100%) | 'CA' |
| `documento` | 53 (100%) | '00' |
| `n_documento` | 53 (100%) | '2207' · '2641' · '3565' |
| `lancamento` | 53 (100%) | '2024-04-30' · '2024-05-02' · '2024-05-07' |
| `emissao` | 53 (100%) | '2024-04-30 15:20:42' · '2024-05-02 15:20:42' · '2024-05-07 15:20:42' |
| `vencimento` | 53 (100%) | '2024-05-30' · '2024-06-02' · '2024-06-07' |
| `parcela` | 53 (100%) | '01/01' |
| `valor_original` | 53 (100%) | 279.1100 · 63.4000 · 296.7800 |
| `valor_rec` | 53 (100%) | 0.0000 |
| `juros_rec` | 53 (100%) | 0.0000 |
| `multa_rec` | 53 (100%) | 0.0000 |
| `retencao_rec` | 53 (100%) | 0.0000 |
| `valor_arec` | 53 (100%) | 0.0000 |
| `valor_desconto` | 53 (100%) | 0.0000 |
| `historico` | 53 (100%) | 'NUMERO VENDA: 2207' · 'NUMERO VENDA: 2641' · 'NUMERO VENDA: 3565' |
| `obs` | 53 (100%) | 'MIGRACAO GOOD SYSTEM' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 41 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 41 (100%) | 1 · 2 · 3 |
| `descricao` | 41 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 41 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 41 (100%) | '2024-06-26 15:30:26' · '2024-08-20 14:44:45' |
| `ativo` | 41 (100%) | '1' |
| `nome` | 21 (51%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-06-26 15:30:26' |
| `id_contamovimento` | 12 (80%) | 1 |
| `tipo_fpag` | 12 (80%) | '01' · '99' · '05' |
| `retencao` | 12 (80%) | 0.0000 |
| `comissao_percentual` | 12 (80%) | 0.0000 |
| `pode_vercredito` | 12 (80%) | 'N' · 'S' |
| `pode_caixa` | 12 (80%) | 'N' · 'S' |
| `pode_tef` | 12 (80%) | 'N' |
| `pode_rpt` | 12 (80%) | 'T' · 'R' · 'P' |
| `pode_rectit` | 12 (80%) | 'S' · 'N' |
| `pode_pagtit` | 12 (80%) | 'S' · 'N' |
| `pode_nsu` | 12 (80%) | 'N' |
| `ativo` | 11 (73%) | '1' · '2' |

_Sempre vazias:_ `ind_pag`, `mensagem_cupom`, `cartao_tpintegra`, `cartao_codoperadora`, `cartao_codbandeira`, `cartao_cnpjoperadora`, `cartao_tband`, `shipay_carteiradigital`, `shipay_psp`, `mppoint_pagamentometodoid`

### `cliente` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 11 (100%) | '9' |
| `nome` | 11 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'JEFFERSON DE ALMEIDA SILVA' |
| `numero` | 11 (100%) | 'SN' · '00' · '625' |
| `limite_credito` | 11 (100%) | 0.0000 · 400.0000 · 300.0000 |
| `ativo` | 11 (100%) | '1' |
| `tipo` | 11 (100%) | 'F' |
| `id_pais` | 11 (100%) | 34 |
| `id_estado` | 11 (100%) | 22 · 10 |
| `id_cidade` | 11 (100%) | 51 · 622 |
| `id_estado2` | 11 (100%) | 22 · 10 |
| `id_cidade2` | 11 (100%) | 51 · 622 |
| `id_empresa` | 11 (100%) | 1 |
| `renda_emp` | 11 (100%) | 0.0000 |
| `renda_conj` | 11 (100%) | 0.0000 |
| `data_cadastro` | 11 (100%) | '2019-09-25' · '2024-04-27' · '2024-04-30' |
| `datahora_alteracao` | 11 (100%) | '2024-06-26 15:30:26' · '2024-08-20 15:21:21' |
| `poupanca` | 11 (100%) | 0.0000 |
| `pode_aprazo` | 11 (100%) | 'S' |
| `pode_cartacobranca` | 11 (100%) | 'S' |
| `tabela_preco` | 11 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 11 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 11 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 11 (100%) | '   .   .   -  ' |
| `avalista_fone` | 11 (100%) | '(  )    -    ' |
| `avalista_renda` | 11 (100%) | 0.0000 |
| `endereco` | 9 (82%) | 'RUA DAS LARANJEIRAS' · 'CENTRO DO CHICO' · 'A. DA BANDEIRA' |
| `cep` | 9 (82%) | '65415000' |
| `bairro` | 9 (82%) | 'MARIOL' · 'CENTRO DO CHICO' · 'AMERICANOS' |
| `obs` | 9 (82%) | 'FONE-1: \nFONE-2: \nCELULAR: (64)99212-9428\nMIGRACAO GOOD  · 'FONE-1: \nFONE-2: \nCELULAR: (99)99135-7966\nMIGRACAO GOOD  · 'FONE-1: \nFONE-2: \nCELULAR: (99)98469-3232\nMIGRACAO GOOD  |
| `numero_cartao` | 9 (82%) | '2' · '3' · '4' |
| `telefone` | 8 (73%) | '(64)99212-9428' · '(99)99135-7966' · '(99)98469-3232' |
| `apelido_adi` | 7 (64%) | 'JACK MAGAREFE' · 'DOUGLAS FUNCIONARIO' · 'DIEGO' |
| `cpf_cnpj` | 2 (18%) | '00000000000' |
| `sexo_adi` | 2 (18%) | ' ' |
| `estcivil_adi` | 2 (18%) | ' ' |
| `referencia` | 1 (9%) | 'CASA GRANDE' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `razao_social`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `categoria` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'PADRAO' · 'ACOUGUE' · 'ARMAZEM MATEUS SA-ITAPERA KM12' |
| `comissao` | 9 (100%) | 0.0000 |
| `pode_gourmet` | 9 (100%) | 'SIM' |
| `datahora_alteracao` | 9 (100%) | '2024-06-26 15:30:26' · '2024-08-20 14:42:10' |
| `ativo` | 9 (100%) | 1 |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'MA' |
| `id_estado` | 4 (100%) | 14 · 10 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cest` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 15 · 22 |
| `id_cfop` | 4 (100%) | 289 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `icms_saida_aliquota` | 4 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 4 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 4 (100%) | 0.0000 |
| `pis_saida` | 4 (100%) | '07' |
| `pis_saida_aliquota` | 4 (100%) | 0.0000 |
| `cofins_saida` | 4 (100%) | '07' |
| `cofins_saida_aliquota` | 4 (100%) | 0.0000 |
| `ipi_cst` | 4 (100%) | '53' |
| `ipi_aliquota` | 4 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 4 (100%) | '999' |
| `preco_cmv` | 4 (100%) | 0.0000 |
| `datahora_alteracao` | 4 (100%) | '2024-06-26 15:30:26' · '2024-08-20 15:28:22' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '00' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 3 (75%) | 0.0000 |
| `icms_pode_desonerado` | 3 (75%) | 'NAO' |
| `icms_desonerado_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 3 (75%) | 0.0000 |
| `icms_st_aliquota` | 3 (75%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 3 (75%) | 0.0000 |
| `icms_isencao_aliquota` | 3 (75%) | 0.0000 |
| `icms_iva` | 3 (75%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | '1' |

