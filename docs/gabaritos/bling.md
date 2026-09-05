# Gabarito — Bling

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `bling` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\BLING` |
| Script de mapeamento | `1 - SCRIPT Excel COLUNAS ORIGINAIS.txt` |
| Script de mapeamento | `2 - SCRIPT CLIENTE Colunas Originais.txt` |
| Script de mapeamento | `3 - SCRIPT Excel.txt` |
| Script de mapeamento | `4 - GERAR BKP MIGRAÇÃO.txt` |
| Script de mapeamento | `5 - scrpt ajustado.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.526 |
| `produto` | 4.575 |
| `ajusteestoque` | 3.652 |
| `estoque` | 3.652 |
| `estoquesaldo` | 3.652 |
| `cest` | 1.137 |
| `pagar` | 577 |
| `unidade` | 52 |
| `cliente` | 35 |
| `fabricante` | 29 |
| `fornecedor` | 22 |
| `grupotributacao` | 9 |
| `receber` | 8 |
| **TOTAL** | **27.926** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.526 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10526 (100%) | 1 · 2 · 3 |
| `codigo` | 10526 (100%) | '00000000' · '00040210' · '00100610' |
| `ativo` | 10526 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 18.000 · 12.000 · 25.000 |
| `vigenciainicio` | 10458 (99%) | '2023-08-20' |
| `vigenciafim` | 10458 (99%) | '2023-09-30' |
| `chave` | 10458 (99%) | '87CDAB' |
| `versao` | 10458 (99%) | '23.2.C' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 14.770 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 19.130 · 18.560 |
| `descricao` | 10138 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 4.575 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4575 (100%) | 100000 · 100001 · 100002 |
| `nome` | 4575 (100%) | 'MISTURA LACTEA CONDENSADA' · '- BISCOITO RECHIADO VITAMASSA VITARESCO 130G' · '- MAXI GOIABINHA BAUDUCCO 30GRS CR 20XUN QTD. 1.00 CR' |
| `id_grupotributacao` | 4575 (100%) | 2 · 5 · 4 |
| `id_categoria` | 4575 (100%) | 1 |
| `id_cfop` | 4575 (100%) | 289 |
| `id_cst` | 4575 (100%) | 14 |
| `id_ncm` | 4575 (100%) | 38 · 1 · 127 |
| `id_cest` | 4575 (100%) | 80 · 1 · 223 |
| `id_fabricante` | 4575 (100%) | 1 · 28 · 3 |
| `id_fornecedor` | 4575 (100%) | 1 · 7 · 5 |
| `id_unidade` | 4575 (100%) | 1 · 16 · 4 |
| `id_subcategoria` | 4575 (100%) | 1 |
| `id_empresa` | 4575 (100%) | 1 |
| `pode_desconto` | 4575 (100%) | 'S' |
| `pode_fracionado` | 4575 (100%) | 'N' · 'S' |
| `pode_balanca` | 4575 (100%) | 'N' · 'S' |
| `pode_lote` | 4575 (100%) | 'N' |
| `pode_comissao` | 4575 (100%) | 'S' |
| `pode_lerpeso` | 4575 (100%) | 'N' |
| `pode_atualizarncm` | 4575 (100%) | 'S' |
| `datahora_cadastro` | 4575 (100%) | '2023-11-09 09:43:12' |
| `datahora_alteracao` | 4575 (100%) | '2023-11-09 09:43:12' · '2023-11-09 10:07:43' |
| `qtd_embalagem` | 4575 (100%) | 1.000 |
| `tipo_produto` | 4575 (100%) | 'PRODUTO' |
| `observacoes` | 4575 (100%) | '\nPRODUTO DE MIGRACAO: 2023-11-09 09:43:36' |
| `ref_cruzada1` | 4575 (100%) | '	' · '	313939' · '	16949' |
| `rms_med` | 4575 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 4575 (100%) | 'S' |
| `trib_pissaida` | 4575 (100%) | '07' |
| `trib_cofinssaida` | 4575 (100%) | '07' |
| `trib_genero` | 4575 (100%) | '04' · '00' · '18' |
| `preco_venda` | 4568 (100%) | 2.300 · 1.800 · 26.670 |
| `codigo_barras` | 4417 (97%) | '7897353900575' · '7891962003894' · '7622300867119' |
| `estoque` | 3652 (80%) | 12.000 · 13.000 · 2.000 |
| `ativo` | 3635 (79%) | '1' |
| `preco_compra` | 1409 (31%) | 26.670 · 36.980 · 4.920 |
| `valor_compra` | 1409 (31%) | 26.670 · 36.980 · 4.920 |
| `preco_custo` | 1409 (31%) | 26.670 · 36.980 · 4.920 |
| `origem_produto` | 147 (3%) | '3' · '2' · '5' |
| `referencia` | 129 (3%) | '78900769' · '7898962493137' · '7893000488878' |
| `margem_lucro` | 106 (2%) | 65.480 · 96.080 · 14.520 |
| `peso_liquido` | 100 (2%) | 0.400 · 0.200 · 400.000 |
| `peso_bruto` | 83 (2%) | 0.400 · 0.200 · 400.000 |
| `codigo` | 65 (1%) | '7896013100897' · '4898441960757' · '1234567890120' |
| `estoque_minimo` | 37 (1%) | 12.000 · 20.000 · 9.000 |
| `estoque_max` | 32 (1%) | 30.000 · 9.000 · 15.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+26)_

### `ajusteestoque` — 3.652 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3652 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3652 (100%) | 1 |
| `id_localestoque` | 3652 (100%) | 1 |
| `id_produto` | 3652 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 3652 (100%) | 1 |
| `estoque_desejado` | 3652 (100%) | 12.000 · 13.000 · 2.000 |
| `diferenca` | 3652 (100%) | 12.000 · 13.000 · 2.000 |
| `data_hora` | 3652 (100%) | '2023-11-09 09:43:45' |
| `obs` | 3652 (100%) | 'MIGRACAO' |
| `status` | 3652 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 3.652 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3652 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3652 (100%) | 1 |
| `id_localestoque` | 3652 (100%) | 1 |
| `id_controle` | 3652 (100%) | 1 · 2 · 3 |
| `id_produto` | 3652 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 3652 (100%) | 12.000 · 13.000 · 2.000 |
| `data_hora` | 3652 (100%) | '2023-11-09 09:43:45' |
| `operacao` | 3652 (100%) | 'E' |
| `tipo` | 3652 (100%) | 'AE' |
| `descricao_tipo` | 3652 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3652 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.652 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3652 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3652 (100%) | 1 |
| `id_produto` | 3652 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 3652 (100%) | 1 |
| `quantidade` | 3652 (100%) | 12.000 · 13.000 · 2.000 |
| `datahora_alteracao` | 3652 (100%) | '2023-11-09 09:43:45' |

### `cest` — 1.137 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1137 (100%) | 1 · 2 · 3 |
| `cest` | 1137 (100%) | '0000000' · '0104600' · '0107100' |
| `ncm` | 1137 (100%) | '00000000' · '84811000' · '85392' |
| `descricao` | 1120 (99%) | 'PADRAO' · 'Valvulas redutoras de pressao' · 'Lampadas e tubos de incandescancia, exceto de raios ultravi |

### `pagar` — 577 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 577 (100%) | 1 · 2 · 3 |
| `id_usuario` | 577 (100%) | 1 |
| `id_empresa` | 577 (100%) | 1 |
| `id_pagamento` | 577 (100%) | 46 |
| `id_planocontas` | 577 (100%) | 108 |
| `id_fornecedor` | 577 (100%) | 19 · 20 · 18 |
| `id_contamovimento` | 577 (100%) | 1 |
| `tipo` | 577 (100%) | 'FP' |
| `status` | 577 (100%) | 'CA' |
| `documento` | 577 (100%) | '00' |
| `lancamento` | 577 (100%) | '2021-08-31' · '2023-01-08' |
| `emissao` | 577 (100%) | '2021-08-31 09:40:04' · '2023-01-08 09:40:04' |
| `vencimento` | 577 (100%) | '2021-09-13' · '2021-09-20' · '2021-09-27' |
| `parcela` | 577 (100%) | '1/1' |
| `valor_original` | 577 (100%) | 22.100 · 22.170 · 8.310 |
| `valor` | 577 (100%) | 22.100 · 22.170 · 8.310 |
| `historico` | 577 (100%) | 'Ref. a NF nÂº 338968' · 'Ref. a NF nÂº 338973' · 'Ref. a NF nÂº 390329' |
| `obs` | 577 (100%) | 'Documento: 338968/01\nValor RS: 22.100\nPago RS: 0.000\nPag · 'Documento: 338968/02\nValor RS: 22.100\nPago RS: 0.000\nPag · 'Documento: 338968/03\nValor RS: 22.170\nPago RS: 0.000\nPag |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `unidade` — 52 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 52 (100%) | 1 · 2 · 3 |
| `descricao` | 52 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 52 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 52 (100%) | '2023-07-06 09:38:33' · '2023-11-09 09:21:38' |
| `ativo` | 52 (100%) | '1' |
| `nome` | 21 (40%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 35 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 35 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 35 (100%) | '9' · '1' |
| `nome` | 35 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'BEIRA RIO REVENDA DE BEBIDAS LTDA' |
| `ativo` | 35 (100%) | '1' |
| `tipo` | 35 (100%) | 'F' · 'J' |
| `id_pais` | 35 (100%) | 34 |
| `id_estado` | 35 (100%) | 22 · 16 · 24 |
| `id_cidade` | 35 (100%) | 51 · 1510 · 1564 |
| `id_estado2` | 35 (100%) | 22 · 16 · 24 |
| `id_cidade2` | 35 (100%) | 51 · 1510 · 1564 |
| `id_empresa` | 35 (100%) | 1 |
| `data_cadastro` | 35 (100%) | '2019-09-25' · '2020-07-16' · '2023-01-08' |
| `pode_aprazo` | 35 (100%) | 'S' |
| `pode_cartacobranca` | 35 (100%) | 'S' |
| `tabela_preco` | 35 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 35 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 35 (100%) | '(  )    -    ' |
| `numero` | 34 (97%) | 'SN' · '99' · '1000' |
| `obs` | 33 (94%) | 'CONTATOS: \nFONE: (87) 3861-2820\nFAX: \nCELULAR: \n\nMIGRA · 'CONTATOS: \nFONE: (87) 3783-1128\nFAX: \nCELULAR: \n\nMIGRA · 'CONTATOS: \nFONE: (81) 3735-1062\nFAX: \nCELULAR: \n\nMIGRA |
| `numero_cartao` | 33 (94%) | '8816766921' · '15998683748' · '2128163642' |
| `avalista_cpf` | 31 (89%) | '   .   .   -  ' |
| `avalista_fone` | 31 (89%) | '(  )    -    ' |
| `cpf_cnpj` | 28 (80%) | '00000000000' · '07717961000160' · '23726745000138' |
| `razao_social` | 26 (74%) | 'BEIRA RIO REVENDA DE BEBIDAS LTDA' · 'BISCOITOS E BOLACHAS SKIN LTDA ME' · 'BOM LEITE INDUSTRIAL LTDA - MATRIZ' |
| `endereco` | 25 (71%) | 'AVENIDA MARIO RODRIGUES COELHO' · 'SITIO BARROCAS' · 'RODOVIA PE 180 KM 18' |
| `cep` | 25 (71%) | '56310780' · '55360000' · '55370000' |
| `bairro` | 25 (71%) | 'COHAB MASSANGANO' · 'ZONA RURAL' · 'PRIMEIRO' |
| `ie` | 24 (69%) | '33339570' · '65163940' · '16215486' |
| `referencia` | 7 (20%) | 'ZONA RURAL' · 'SETOR 28' · 'PREDIO SALA DAS UNDUSTRIAS GALPAO 01 SETOR 1A' |
| `sexo_adi` | 6 (17%) | ' ' |
| `estcivil_adi` | 6 (17%) | ' ' |
| `datahora_alteracao` | 6 (17%) | '2023-07-06 09:38:33' · '2023-11-09 09:59:35' · '2023-11-09 09:59:38' |

_Sempre vazias:_ `im`, `rg`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`
 _(+37)_

### `fabricante` — 29 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 29 (100%) | 1 · 2 · 3 |
| `nome` | 29 (100%) | 'PADRAO' · '7898439400026' · 'BAUDUCCO' |
| `datahora_alteracao` | 29 (100%) | '2023-07-06 09:38:33' · '2023-11-09 09:31:34' |
| `ativo` | 29 (100%) | '1' |

### `fornecedor` — 22 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22 (100%) | 1 · 2 · 3 |
| `id_empresa` | 22 (100%) | 1 |
| `id_estado` | 22 (100%) | 14 · 16 · 24 |
| `id_cidade` | 22 (100%) | 184 · 1564 · 1612 |
| `tipo` | 22 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 22 (100%) | 'SEL' · 'Outros' |
| `nome` | 22 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BISCOITOS E BOLACHAS SKIN LTDA ME' |
| `fone` | 22 (100%) | '(  )     -   ' · '(  )     -    ' · '(  )    -    ' |
| `fax` | 22 (100%) | '(  )     -   ' · '(  )     -    ' · '(  )    -    ' |
| `ativo` | 22 (100%) | '1' |
| `razao_social` | 16 (73%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BISCOITOS E BOLACHAS SKIN LTDA ME' |
| `cnpj_cpf` | 16 (73%) | '00.000.000/0000-00' · '23.726.745/0001-38' · '01.838.723/0162-01' |
| `bairro` | 16 (73%) | 'SEM BAIRRO' · 'ZONA RURAL' · 'DISTRITO INDUSTRIAL' |
| `ie` | 14 (64%) | '65163940' · '37458728' · '80225349' |
| `endereco` | 14 (64%) | 'SITIO BARROCAS' · 'ROD PE 050 KM 2 SL 3 PREDIO 2' · 'ROD BR 407' |
| `numero` | 14 (64%) | '1000' · 'S N' · '300' |
| `cep` | 14 (64%) | '55360000' · '55600000' · '56314520' |
| `obs` | 14 (64%) | 'CONTATO: \nFONE: (87) 3783-1128\nFAX: \nCELULAR: \nObs: \nM · 'CONTATO: \nFONE: (81) 3114-1578\nFAX: \nCELULAR: \nObs: \nM · 'CONTATO: \nFONE: (87) 3822-1511\nFAX: \nCELULAR: \nObs: \nM |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `grupotributacao` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 9 (100%) | 'PA' · 'PE' |
| `id_estado` | 9 (100%) | 14 · 16 |
| `id_ncm` | 9 (100%) | 1 |
| `id_cst` | 9 (100%) | 14 |
| `id_cfop` | 9 (100%) | 289 |
| `id_cfop_bonificacao` | 9 (100%) | 414 |
| `id_cfop_devolucao` | 9 (100%) | 23 |
| `id_cfop_transferencia` | 9 (100%) | 311 |
| `ncm` | 9 (100%) | '00000000' |
| `pis_saida` | 9 (100%) | '07' |
| `cofins_saida` | 9 (100%) | '07' |
| `datahora_alteracao` | 9 (100%) | '2023-07-06 09:38:33' · '2023-11-09 09:48:00' |
| `ativo` | 9 (100%) | '1' |
| `genero` | 8 (89%) | '04' · '19' · '38' |
| `icms_observacao_fiscal` | 8 (89%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 7 (78%) | '1' · '2' · '3' |
| `ipi_cst` | 1 (11%) | '53' |
| `ipi_codigo_enquadramento` | 1 (11%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `receber` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8 (100%) | 1 |
| `id_cliente` | 8 (100%) | 8 |
| `id_usuario` | 8 (100%) | 1 |
| `id_cobrador` | 8 (100%) | 1 |
| `id_vendedor` | 8 (100%) | 1 |
| `id_operador` | 8 (100%) | 1 |
| `id_pagamento` | 8 (100%) | 6 |
| `id_planocontas` | 8 (100%) | 29 |
| `id_contamovimento` | 8 (100%) | 1 |
| `id_convenio` | 8 (100%) | 1 |
| `tipo` | 8 (100%) | 'FD' |
| `status` | 8 (100%) | 'CA' |
| `documento` | 8 (100%) | '00' |
| `n_documento` | 8 (100%) | '000009/02' · '000009/03' · '000019/01' |
| `lancamento` | 8 (100%) | '2018-05-11' · '2018-05-17' · '2018-07-16' |
| `emissao` | 8 (100%) | '2018-05-11 09:37:56' · '2018-05-17 09:37:56' · '2018-07-16 09:37:56' |
| `vencimento` | 8 (100%) | '2018-07-10' · '2018-08-09' · '2018-06-16' |
| `parcela` | 8 (100%) | '1/1' |
| `valor_original` | 8 (100%) | 7.500 · 12.530 · 5.200 |
| `historico` | 8 (100%) | 'Ref. a NF nÂº 000009, Consumidor Final' · 'Ref. a NF nÂº 000019, Consumidor Final' · 'Ref. a NF nÂº 000021, Consumidor Final' |
| `obs` | 8 (100%) | 'Cliente: Consumidor Final\nValor RS: 7.500\nRecebido RS: 0. · 'Cliente: Consumidor Final\nValor RS: 12.530\nRecebido RS: 0 |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

