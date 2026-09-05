# Gabarito — RCA

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `rca` |
| Grupo / origem | dbf |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\RCA` |
| Script de mapeamento | `1 - SCRIPT DBF - ALEXINFOR.txt` |
| Script de mapeamento | `1 - SCRIPT SQL SERVER- ALEXINFOR.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `SCRIPT EXCEL.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 36.240 |
| `ncm` | 10.474 |
| `cliente` | 6.564 |
| `cest` | 1.212 |
| `fabricante` | 450 |
| `fornecedor` | 180 |
| `categoria` | 79 |
| `grupotributacao` | 42 |
| `unidade` | 36 |
| **TOTAL** | **55.277** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 36.240 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36240 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 36240 (100%) | '000015' · '000043' · '000059' |
| `id_grupotributacao` | 36240 (100%) | 23 · 12 · 6 |
| `id_categoria` | 36240 (100%) | 9 · 8 · 2 |
| `id_cfop` | 36240 (100%) | 289 · 355 |
| `id_cst` | 36240 (100%) | 22 · 15 · 20 |
| `id_ncm` | 36240 (100%) | 33 · 169 · 168 |
| `id_cest` | 36240 (100%) | 42 · 48 · 50 |
| `id_fabricante` | 36240 (100%) | 183 · 343 · 145 |
| `id_fornecedor` | 36240 (100%) | 1 |
| `id_unidade` | 36240 (100%) | 1 · 4 · 23 |
| `id_subcategoria` | 36240 (100%) | 1 |
| `id_empresa` | 36240 (100%) | 1 |
| `pode_desconto` | 36240 (100%) | 'S' |
| `pode_fracionado` | 36240 (100%) | 'N' |
| `pode_balanca` | 36240 (100%) | 'N' |
| `pode_lote` | 36240 (100%) | 'N' |
| `pode_comissao` | 36240 (100%) | 'N' · 'S' |
| `pode_lerpeso` | 36240 (100%) | 'N' |
| `pode_atualizarncm` | 36240 (100%) | 'S' |
| `datahora_cadastro` | 36240 (100%) | '2024-01-18 16:24:47' |
| `datahora_alteracao` | 36240 (100%) | '2024-01-18 16:24:51' · '2024-01-18 16:39:20' |
| `qtd_embalagem` | 36240 (100%) | 1.000 |
| `tipo_produto` | 36240 (100%) | 'PRODUTO' |
| `observacoes` | 36240 (100%) | '\nPRODUTO DE MIGRACAO: 2024-01-18 16:29:25' |
| `rms_med` | 36240 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 36240 (100%) | 'S' |
| `trib_pissaida` | 36240 (100%) | '49' · '04' · '09' |
| `trib_cofinssaida` | 36240 (100%) | '49' · '04' · '01' |
| `trib_genero` | 36240 (100%) | '13' · '30' · '21' |
| `nome` | 36239 (100%) | 'PARACETAMOL 15ML' · 'A.A.S. ADU CARTELA C/10 F.V. (50X10)' · 'A.A.S. INF CARTELA C/10 F.V. (20X10)' |
| `ativo` | 36218 (100%) | '1' |
| `preco_compra` | 35496 (98%) | 28.370 · 9.440 · 70.490 |
| `valor_compra` | 35496 (98%) | 28.370 · 9.440 · 70.490 |
| `preco_custo` | 35496 (98%) | 28.370 · 9.440 · 70.490 |
| `codigo_barras` | 34868 (96%) | '742832304740' · '7897595900593' · '7896181900276' |
| `preco_venda` | 30109 (83%) | 47.990 · 12.990 · 93.700 |
| `ICMS_ST` | 29011 (80%) | 20.000 · 39.000 · 18.000 |
| `margem_lucro` | 28888 (80%) | 69.160 · 37.610 · 32.930 |
| `ICMS_IVA` | 25597 (71%) | 32.930 · 38.240 · 41.420 |
| `estoque` | 11683 (32%) | 3.000 · 8.000 · 1.000 |
| `RED_BC_ST` | 9304 (26%) | 30.770 · 61.110 · 30.000 |
| `descricao` | 7572 (21%) | 'MAGNESIO+VITAMINAS B5+B6' · 'ACIDO ACETILSALICILICO' · 'BENZOATO DE BENZILA+ACIDO ESTEARICO' |
| `trib_icmsaliqsaida` | 5632 (16%) | 20.000 · 18.000 · 1.000 |
| `referencia` | 3268 (9%) | '7898075316415' · '0000043' · '7897337712958' |
| `preco_venda2` | 2696 (7%) | 29.990 · 16.990 · 2.000 |
| `trib_icmsaliqredbasecalcsaida` | 2006 (6%) | 61.110 · 68.880 |
| `RED_BC` | 2006 (6%) | 61.110 · 68.880 |
| `margem_lucro2` | 1984 (5%) | 50.330 · 112.640 · 55.910 |
| `origem_produto` | 71 (0%) | '4' · '1' · '8' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+30)_

### `ncm` — 10.474 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10474 (100%) | 1 · 2 · 3 |
| `codigo` | 10474 (100%) | '00000000' · '01012100' · '01013000' |
| `ativo` | 10474 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 20.000 · 14.000 · 7.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 14.890 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 16.860 |
| `descricao` | 10030 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'BOVINOS REPRODUTORES,DE RACA PURA,PRENHE OU COM CRIA AO PE' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cliente` — 6.564 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6564 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 6564 (100%) | '9' |
| `nome` | 6564 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'DANIELE DE ARAUJO LEMOS SILVA' |
| `ativo` | 6564 (100%) | '1' |
| `tipo` | 6564 (100%) | 'F' · 'J' |
| `id_pais` | 6564 (100%) | 34 |
| `id_estado` | 6564 (100%) | 22 · 19 · 3 |
| `id_cidade` | 6564 (100%) | 51 · 3254 · 3260 |
| `id_estado2` | 6564 (100%) | 22 · 19 · 3 |
| `id_cidade2` | 6564 (100%) | 51 · 3254 · 3260 |
| `id_empresa` | 6564 (100%) | 1 |
| `data_cadastro` | 6564 (100%) | '2019-09-25' · '2017-03-07' · '2017-06-07' |
| `pode_aprazo` | 6564 (100%) | 'S' |
| `pode_cartacobranca` | 6564 (100%) | 'S' |
| `tabela_preco` | 6564 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 6564 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 6564 (100%) | '(  )    -    ' |
| `avalista_cpf` | 6563 (100%) | '   .   .   -  ' |
| `avalista_fone` | 6563 (100%) | '(  )    -    ' |
| `obs` | 6562 (100%) | 'FONE-1: (21)97423-1623\nTEL-2: 21\nREF: \nMIGRACAO RCA: 202 · 'FONE-1: 210\nTEL-2: 21\nREF: \nMIGRACAO RCA: 2024-01-18 16: |
| `numero_cartao` | 6562 (100%) | '00007' · '00008' · '00009' |
| `numero` | 6560 (100%) | 'SN' · '47' · '8' |
| `endereco` | 6555 (100%) | 'PARAGUAI 47' · 'RUA IBATINGA' · 'MARACAI 29' |
| `bairro` | 6527 (99%) | 'MARAJOARA' · 'MUCAJA' · 'PQ SANTOS' |
| `telefone` | 6515 (99%) | '(21)97423-1623' · '(21)99432-1685' · '(21)96492-4896' |
| `tel_comercial` | 6508 (99%) | '(21)97423-1623' · '(21)99366-1033' · '(21)96477-4765' |
| `referencia` | 6256 (95%) | '1 RUA DEPOIS DA PASTELARIA' · 'NA RUA DO DEPOSITO DE GAS DO ZEQUINHA' · 'PERTO DA FABRICA DE SORVETE FRIBOOM' |
| `fax` | 6083 (93%) | '(21)99432-1685' · '(21)98602-7314' · '(21)96477-4765' |
| `cpf_cnpj` | 64 (1%) | '00000000000' · '52041029811' · '16582966723' |
| `cep` | 47 (1%) | '26453350' · '26430240' · '26453360' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |
| `datahora_alteracao` | 3 (0%) | '2024-01-11 16:18:27' · '2024-01-18 16:38:42' |
| `razao_social` | 3 (0%) | 'OBRA SOCIAL MIGALHAS DE LUZ' · 'ROSANGELA (PEDRO)' · 'FARMACIA BARROS E SILVA' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+36)_

### `cest` — 1.212 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1212 (100%) | 1 · 2 · 3 |
| `cest` | 1212 (100%) | '0000000' · '0100100' · '0100300' |
| `ncm` | 1212 (100%) | '00000000' · '38151210' · '39181000' |
| `descricao` | 1204 (99%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Protetores de caaamba' |

### `fabricante` — 450 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 450 (100%) | 1 · 2 · 3 |
| `nome` | 450 (100%) | 'PADRAO' · '3M DO BRASIL' · 'A.LESSA' |
| `datahora_alteracao` | 450 (100%) | '2024-01-11 16:18:27' · '2024-01-18 15:25:09' |
| `ativo` | 450 (100%) | '1' |

### `fornecedor` — 180 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 180 (100%) | 1 · 2 · 3 |
| `id_empresa` | 180 (100%) | 1 |
| `id_estado` | 180 (100%) | 14 · 11 · 19 |
| `id_cidade` | 180 (100%) | 184 · 3082 · 3254 |
| `tipo` | 180 (100%) | 'J' |
| `tipo_fornecedor` | 180 (100%) | 'SEL' · 'Outros' |
| `nome` | 180 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ZAMBONI COMERCIAL S/' |
| `razao_social` | 180 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ZAMBONI COMERCIAL S/' |
| `cnpj_cpf` | 180 (100%) | '00.000.000/0000-00' · '05.103.939/0002-86' · '11.111.111/1111-11' |
| `fone` | 180 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 180 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 180 (100%) | '1' |
| `obs` | 178 (99%) | 'FONE-1: 3234620000\nCONTATO:  \nFONE-2: \nFAX: \nMIGRACAO R · 'FONE-1: \nCONTATO:  \nFONE-2: \nFAX: \nMIGRACAO RCA: 2024-0 |
| `endereco` | 127 (71%) | 'ROD RIO BAHIA BR 116 KM 809' · 'AV TENENTE CORONEL MUNIZ DE ARAGAO' · 'RUA: PADRE ALOISIO ALOIS RUCHA' |
| `bairro` | 125 (69%) | 'SEM BAIRRO' · 'MARINOPLOIS' · 'JACAREPAGUA' |
| `ie` | 119 (66%) | '0153022790080' · '78973153' · '83740256' |
| `cep` | 118 (66%) | '36660000' · '22780000' · '26280430' |
| `numero` | 6 (3%) | '654' · '35560' · '61' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `categoria` — 79 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 79 (100%) | 1 · 2 · 3 |
| `nome` | 79 (100%) | 'PADRAO' · 'ETICO' · 'MD ALIMENT' |
| `pode_gourmet` | 79 (100%) | 'SIM' |
| `datahora_alteracao` | 79 (100%) | '2024-01-11 16:18:27' · '2024-01-18 15:23:40' |
| `ativo` | 79 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 42 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 42 (100%) | 1 · 2 · 3 |
| `nome` | 42 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE |
| `uf` | 42 (100%) | 'PA' · 'RJ' |
| `id_estado` | 42 (100%) | 14 · 19 |
| `id_ncm` | 42 (100%) | 1 |
| `id_cst` | 42 (100%) | 14 · 15 · 20 |
| `id_cfop` | 42 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 42 (100%) | 414 |
| `id_cfop_devolucao` | 42 (100%) | 23 |
| `id_cfop_transferencia` | 42 (100%) | 311 |
| `ncm` | 42 (100%) | '00000000' |
| `pis_saida` | 42 (100%) | '07' · '04' · '49' |
| `cofins_saida` | 42 (100%) | '07' · '04' · '49' |
| `datahora_alteracao` | 42 (100%) | '2024-01-11 16:18:27' · '2024-01-18 16:31:30' |
| `ativo` | 42 (100%) | '1' |
| `genero` | 41 (98%) | '30' · '96' · '33' |
| `icms_observacao_fiscal` | 41 (98%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 11 (26%) | '1' · '8' · '7' |
| `icms_saida_aliquota` | 8 (19%) | 20.000 · 18.000 |
| `ipi_cst` | 1 (2%) | '53' |
| `ipi_codigo_enquadramento` | 1 (2%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2024-01-11 16:18:27' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

