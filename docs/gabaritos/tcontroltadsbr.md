# Gabarito — Tcontrol - Tadsbr

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `tcontroltadsbr` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\TCONTROL - TADSBR` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `receber` | 5.655 |
| `produto` | 3.444 |
| `ajusteestoque` | 790 |
| `estoque` | 790 |
| `estoquesaldo` | 790 |
| `pagar` | 309 |
| `cliente` | 142 |
| `fornecedor` | 142 |
| `unidade` | 37 |
| `fabricante` | 7 |
| `grupotributacao` | 3 |
| **TOTAL** | **12.109** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `receber` — 5.655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5655 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5655 (100%) | 1 |
| `id_cliente` | 5655 (100%) | 32 · 57 · 119 |
| `id_usuario` | 5655 (100%) | 1 |
| `id_cobrador` | 5655 (100%) | 1 |
| `id_vendedor` | 5655 (100%) | 1 |
| `id_operador` | 5655 (100%) | 1 |
| `id_pagamento` | 5655 (100%) | 6 |
| `id_planocontas` | 5655 (100%) | 28 |
| `id_contamovimento` | 5655 (100%) | 1 |
| `tipo` | 5655 (100%) | 'FD' |
| `status` | 5655 (100%) | 'CA' |
| `documento` | 5655 (100%) | '00' |
| `lancamento` | 5655 (100%) | '2022-03-31' · '2022-05-22' · '2022-05-24' |
| `emissao` | 5655 (100%) | '2022-03-31 11:45:53' · '2022-05-22 11:45:53' · '2022-05-24 11:45:53' |
| `vencimento` | 5655 (100%) | '2022-04-30' · '2022-06-21' · '2022-06-23' |
| `parcela` | 5655 (100%) | '1/1' · '2/2' · '3/3' |
| `historico` | 5655 (100%) | 'Migracao: 2023-07-13 11:45:53' |
| `obs` | 5655 (100%) | 'Obs:  PDV 1\nAcrescimo: 0.00\nDesconto: 0.00\nUsuario: FACI |
| `valor_original` | 5653 (100%) | 7.800 · 77.400 · 9.100 |
| `n_documento` | 5650 (100%) | '10310' · '19123' · '19137' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `produto` — 3.444 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3444 (100%) | 1 · 2 · 4 |
| `nome` | 3444 (100%) | 'DIVERSOS' · 'AVEIA FLOCOS FINOS 170G NESTLE' · 'AMIDO DE M MAIZENA 200G' |
| `id_grupotributacao` | 3444 (100%) | 3 · 2 |
| `id_categoria` | 3444 (100%) | 1 |
| `id_cfop` | 3444 (100%) | 355 · 289 |
| `id_cst` | 3444 (100%) | 10 · 1 |
| `id_ncm` | 3444 (100%) | 1 |
| `id_cest` | 3444 (100%) | 1 |
| `id_fabricante` | 3444 (100%) | 3 · 4 · 6 |
| `id_fornecedor` | 3444 (100%) | 1 |
| `id_unidade` | 3444 (100%) | 37 |
| `id_subcategoria` | 3444 (100%) | 1 |
| `id_empresa` | 3444 (100%) | 1 |
| `pode_desconto` | 3444 (100%) | 'S' |
| `pode_fracionado` | 3444 (100%) | 'N' · 'S' |
| `pode_balanca` | 3444 (100%) | 'N' · 'S' |
| `pode_lote` | 3444 (100%) | 'N' |
| `pode_comissao` | 3444 (100%) | 'S' |
| `pode_lerpeso` | 3444 (100%) | 'N' |
| `pode_atualizarncm` | 3444 (100%) | 'S' |
| `datahora_cadastro` | 3444 (100%) | '2023-07-13 11:51:36' |
| `datahora_alteracao` | 3444 (100%) | '2023-07-13 11:51:36' · '2023-07-13 11:57:33' · '2023-07-13 11:57:59' |
| `qtd_embalagem` | 3444 (100%) | 1.000 |
| `tipo_produto` | 3444 (100%) | 'PRODUTO' |
| `observacoes` | 3444 (100%) | '\nPRODUTO DE MIGRACAO: 2023-07-13 11:51:50' |
| `rms_med` | 3444 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 3444 (100%) | 'S' |
| `trib_pissaida` | 3444 (100%) | '99' |
| `trib_cofinssaida` | 3444 (100%) | '99' |
| `trib_genero` | 3444 (100%) | '00' |
| `ativo` | 3433 (100%) | '1' |
| `preco_venda` | 3410 (99%) | 3.800 · 6.800 · 3.850 |
| `codigo_barras` | 3322 (96%) | '7891000370643' · '7894000010014' · '7892840815783' |
| `preco_compra` | 3092 (90%) | 1.000 · 2.810 · 4.750 |
| `valor_compra` | 3092 (90%) | 1.000 · 2.810 · 4.750 |
| `preco_custo` | 3092 (90%) | 1.000 · 2.810 · 4.750 |
| `margem_lucro` | 3077 (89%) | 35.230 · 43.160 · 41.920 |
| `custo_medio` | 2799 (81%) | 6.300 · 2.810 · 4.750 |
| `estoque` | 790 (23%) | 6.000 · 4.000 · 1.000 |
| `codigo` | 114 (3%) | '999' · '78767264836' · '751320849786' |
| `referencia` | 26 (1%) | 'DR. OETKER' · '3 CORACAO' · 'SKALA' |
| `preco_venda3` | 11 (0%) | 6.877 · 5.837 · 2.015 |
| `margem_lucro3` | 8 (0%) | 30.000 · 30.150 |
| `estoque_minimo` | 7 (0%) | 5.000 · 3.000 · 2.000 |
| `tipo_med` | 3 (0%) | ' ' |
| `tabela_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `trib_ipisaida` | 3 (0%) | '  ' |
| `id_unidadeatacado2` | 2 (0%) | 37 |
| `preco_venda2` | 2 (0%) | 1.500 · 2.500 |
| `qtd_minimapv2` | 2 (0%) | 100.000 · 4.000 |
| `margem_lucro2` | 1 (0%) | 50.000 |
| `peso_bruto` | 1 (0%) | 210.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`
 _(+23)_

### `ajusteestoque` — 790 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 790 (100%) | 1 · 2 · 3 |
| `id_empresa` | 790 (100%) | 1 |
| `id_localestoque` | 790 (100%) | 1 |
| `id_produto` | 790 (100%) | 2 · 9 · 11 |
| `id_usuario` | 790 (100%) | 1 |
| `estoque_desejado` | 790 (100%) | 6.000 · 4.000 · 1.000 |
| `diferenca` | 790 (100%) | 6.000 · 4.000 · 1.000 |
| `data_hora` | 790 (100%) | '2023-07-13 11:51:56' |
| `obs` | 790 (100%) | 'MIGRACAO' |
| `status` | 790 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 790 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 790 (100%) | 1 · 2 · 3 |
| `id_empresa` | 790 (100%) | 1 |
| `id_localestoque` | 790 (100%) | 1 |
| `id_controle` | 790 (100%) | 1 · 2 · 3 |
| `id_produto` | 790 (100%) | 2 · 9 · 11 |
| `quantidade` | 790 (100%) | 6.000 · 4.000 · 1.000 |
| `data_hora` | 790 (100%) | '2023-07-13 11:51:56' |
| `operacao` | 790 (100%) | 'E' |
| `tipo` | 790 (100%) | 'AE' |
| `descricao_tipo` | 790 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 790 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 790 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 790 (100%) | 1 · 2 · 3 |
| `id_empresa` | 790 (100%) | 1 |
| `id_produto` | 790 (100%) | 2 · 9 · 11 |
| `id_localestoque` | 790 (100%) | 1 |
| `quantidade` | 790 (100%) | 6.000 · 4.000 · 1.000 |
| `datahora_alteracao` | 790 (100%) | '2023-07-13 11:51:56' |

### `pagar` — 309 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 309 (100%) | 1 · 2 · 3 |
| `id_usuario` | 309 (100%) | 1 |
| `id_empresa` | 309 (100%) | 1 |
| `id_pagamento` | 309 (100%) | 46 |
| `id_planocontas` | 309 (100%) | 108 |
| `id_fornecedor` | 309 (100%) | 190 · 97 · 101 |
| `id_contamovimento` | 309 (100%) | 1 |
| `tipo` | 309 (100%) | 'FP' |
| `status` | 309 (100%) | 'CA' |
| `documento` | 309 (100%) | '00' |
| `lancamento` | 309 (100%) | '2022-03-06' · '2022-04-12' · '2022-04-14' |
| `emissao` | 309 (100%) | '2022-03-06 11:49:30' · '2022-04-12 11:49:30' · '2022-04-14 11:49:30' |
| `vencimento` | 309 (100%) | '2022-03-06' · '2022-04-12' · '2022-04-14' |
| `parcela` | 309 (100%) | '1/1' · '2/2' · '3/3' |
| `historico` | 309 (100%) | 'Migracao: 2023-07-13 11:49:30' |
| `obs` | 309 (100%) | 'Obs: CRÃDITO - DEVOLUÃÃO NRO: 2\nAcrescimo: 0.00\nDescon · 'Obs: \nAcrescimo: 0.00\nDesconto: 0.00\nUsuario: FACIL' · 'Obs: CRÃDITO - DEVOLUÃÃO NRO: 9\nAcrescimo: 0.00\nDescon |
| `valor_original` | 308 (100%) | 67.650 · 244.500 · 600.600 |
| `valor` | 308 (100%) | 67.650 · 244.500 · 600.600 |
| `valor_arec` | 308 (100%) | 67.650 · 244.500 · 600.600 |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 142 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 142 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 142 (100%) | '9' |
| `nome` | 142 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'LARISSA LINDA' |
| `tipo` | 142 (100%) | 'F' |
| `id_pais` | 142 (100%) | 34 |
| `id_estado` | 142 (100%) | 22 · 24 |
| `id_cidade` | 142 (100%) | 51 · 3792 · 3793 |
| `id_estado2` | 142 (100%) | 22 · 24 |
| `id_cidade2` | 142 (100%) | 51 · 3792 · 3793 |
| `id_empresa` | 142 (100%) | 1 |
| `data_cadastro` | 142 (100%) | '2019-09-25' · '2023-07-13' |
| `pode_aprazo` | 142 (100%) | 'S' |
| `pode_cartacobranca` | 142 (100%) | 'S' |
| `tabela_preco` | 142 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 142 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 142 (100%) | '(  )    -    ' |
| `avalista_cpf` | 142 (100%) | '   .   .   -  ' |
| `avalista_fone` | 142 (100%) | '(  )    -    ' |
| `ativo` | 141 (99%) | '1' |
| `obs` | 140 (99%) | 'Fone: (15)\nFax: \nCel: \nMigracao: 2023-07-13 11:35:20' · 'Fone: \nFax: \nCel: \nMigracao: 2023-07-13 11:35:20' · 'Fone: \nFax: \nCel: (15) 99730-4159\nMigracao: 2023-07-13 1 |
| `numero` | 137 (96%) | '1' · '444' · 'SN' |
| `endereco` | 134 (94%) | '.' · 'RRR' · 'RUA JOSE RAIMUNDO DA SILVA' |
| `cep` | 134 (94%) | '00000000' · '18055000' · '18119325' |
| `bairro` | 131 (92%) | 'RRR' · 'GREEN VALLEY' |
| `limite_credito` | 18 (13%) | 200.000 · 10000.000 · 20.000 |
| `cpf_cnpj` | 3 (2%) | '00000000000' · '50400212345' |
| `sexo_adi` | 2 (1%) | ' ' |
| `estcivil_adi` | 2 (1%) | ' ' |
| `datahora_alteracao` | 2 (1%) | '2023-07-06 09:38:33' |

_Sempre vazias:_ `ie`, `im`, `rg`, `razao_social`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`
 _(+40)_

### `fornecedor` — 142 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 142 (100%) | 1 · 2 · 3 |
| `id_empresa` | 142 (100%) | 1 |
| `id_estado` | 142 (100%) | 14 · 24 |
| `id_cidade` | 142 (100%) | 184 · 3792 · 3793 |
| `tipo` | 142 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 142 (100%) | 'SEL' · 'Outros' |
| `nome` | 142 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'LARISSALINDA' |
| `fone` | 142 (100%) | '(  )     -   ' · '(  )    -    ' |
| `fax` | 142 (100%) | '(  )     -   ' · '(  )    -    ' |
| `ativo` | 141 (99%) | '1' |
| `obs` | 140 (99%) | 'Fone: (15)\nFax: \nCel: \nMigracao: 2023-07-13 11:33:50' · 'Fone: \nFax: \nCel: \nMigracao: 2023-07-13 11:33:50' · 'Fone: \nFax: \nCel: (15) 99730-4159\nMigracao: 2023-07-13 1 |
| `endereco` | 134 (94%) | '.' · 'RRR' · 'RUA JOSE RAIMUNDO DA SILVA' |
| `cep` | 134 (94%) | '00000000' · '18055000' · '18119325' |
| `bairro` | 133 (94%) | 'SEM BAIRRO' · 'RRR' · 'GREEN VALLEY' |
| `numero` | 65 (46%) | '1' · '444' · '5' |
| `cnpj_cpf` | 3 (2%) | '00.000.000/0000-00' · '504.002.123-45' |
| `razao_social` | 2 (1%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |

_Sempre vazias:_ `id_planocontas`, `ie`, `email_site`

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 37 (100%) | '2023-07-06 09:38:33' · '2023-07-13 10:07:51' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 22 (59%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fabricante` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'PADRAO' · 'BAUDUCCO' · 'DIVERSOS' |
| `datahora_alteracao` | 7 (100%) | '2023-07-06 09:38:33' · '2023-07-13 10:02:14' |
| `ativo` | 7 (100%) | '1' |

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGEM · '\|  CST 60  /  CFOP 5405  /  PIS e COFINS 99 * 99  /  ORIGEM |
| `uf` | 3 (100%) | 'PA' · 'SP' |
| `id_estado` | 3 (100%) | 14 · 24 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 1 · 10 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `pis_saida` | 3 (100%) | '07' · '99' |
| `cofins_saida` | 3 (100%) | '07' · '99' |
| `datahora_alteracao` | 3 (100%) | '2023-07-06 09:38:33' · '2023-07-13 11:54:26' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '00' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (33%) | '53' |
| `ipi_codigo_enquadramento` | 1 (33%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

