# Gabarito — Sincom

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sincom` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SINCOM` |
| Script de mapeamento | `1 - SCRIPT BANCO NOVO.txt` |
| Script de mapeamento | `2 - Script ANTIGO BANCO.txt` |
| Script de mapeamento | `3 - CRIAR ESTRUTURA DO BANCO.txt` |
| Script de mapeamento | `4 - SCRIPT Excel.txt` |
| Script de mapeamento | `5 - TABELAS QUE PRECISO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 42.181 |
| `ncm` | 10.756 |
| `ajusteestoque` | 8.484 |
| `estoquesaldo` | 8.484 |
| `estoque` | 8.484 |
| `cest` | 1.095 |
| `fornecedor` | 607 |
| `subcategoria` | 126 |
| `unidade` | 61 |
| `cst` | 23 |
| `categoria` | 17 |
| `fabricante` | 6 |
| `grupotributacao` | 3 |
| `cliente` | 2 |
| **TOTAL** | **80.329** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 42.181 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 42181 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 42181 (100%) | '1' · '2' · '3' |
| `nome` | 42181 (100%) | 'SARDINHA G.COSTA MOLH.250G' · 'SARDINHA G.COSTA OL.250G' · 'KETCHUP' |
| `id_grupotributacao` | 42181 (100%) | 2 · 3 |
| `id_categoria` | 42181 (100%) | 1 · 13 · 11 |
| `id_cfop` | 42181 (100%) | 289 · 355 |
| `id_cst` | 42181 (100%) | 15 · 22 |
| `id_ncm` | 42181 (100%) | 616 · 217 · 316 |
| `id_cest` | 42181 (100%) | 199 · 164 · 162 |
| `id_fabricante` | 42181 (100%) | 1 · 5 · 3 |
| `id_fornecedor` | 42181 (100%) | 438 · 1 · 364 |
| `id_unidade` | 42181 (100%) | 1 · 60 · 38 |
| `id_subcategoria` | 42181 (100%) | 54 · 67 · 32 |
| `id_empresa` | 42181 (100%) | 1 |
| `pode_desconto` | 42181 (100%) | 'S' |
| `pode_fracionado` | 42181 (100%) | 'N' · 'S' |
| `pode_balanca` | 42181 (100%) | 'N' · 'S' |
| `pode_lote` | 42181 (100%) | 'N' |
| `pode_comissao` | 42181 (100%) | 'S' |
| `pode_lerpeso` | 42181 (100%) | 'N' |
| `pode_atualizarncm` | 42181 (100%) | 'S' |
| `datahora_cadastro` | 42181 (100%) | '2017-11-27 15:00:25' · '2019-10-17 15:00:25' · '2017-11-28 15:00:25' |
| `datahora_alteracao` | 42181 (100%) | '2024-11-27 15:00:25' · '2024-11-27 15:02:05' · '2024-11-27 15:26:38' |
| `preco_compra` | 42181 (100%) | 47.1300 · 1.0000 · 1.4900 |
| `valor_compra` | 42181 (100%) | 47.1300 · 1.0000 · 1.4900 |
| `preco_custo` | 42181 (100%) | 47.1300 · 1.0000 · 1.9900 |
| `custo_medio` | 42181 (100%) | 0.0000 |
| `preco_venda` | 42181 (100%) | 5.1900 · 1.6900 · 1.9900 |
| `margem_ideal` | 42181 (100%) | 0.0000 |
| `margem_lucro` | 42181 (100%) | 0.0000 · 69.0000 · 89.3900 |
| `desconto_max` | 42181 (100%) | 0.0000 |
| `preco_venda2` | 42181 (100%) | 0.0000 |
| `margem_lucro2` | 42181 (100%) | 0.0000 |
| `qtd_minimapv2` | 42181 (100%) | 0.0000 |
| `desconto_max2` | 42181 (100%) | 0.0000 |
| `preco_venda3` | 42181 (100%) | 0.0000 |
| `margem_lucro3` | 42181 (100%) | 0.0000 |
| `qtd_minimapv3` | 42181 (100%) | 0.0000 |
| `desconto_max3` | 42181 (100%) | 0.0000 |
| `preco_venda4` | 42181 (100%) | 0.0000 |
| `margem_lucro4` | 42181 (100%) | 0.0000 |
| `qtd_minimapv4` | 42181 (100%) | 0.0000 |
| `desconto_max4` | 42181 (100%) | 0.0000 |
| `preco_antigo` | 42181 (100%) | 0.0000 |
| `valor_frete` | 42181 (100%) | 0.0000 |
| `ipi` | 42181 (100%) | 0.0000 |
| `preco_promocao` | 42181 (100%) | 0.0000 |
| `comissao` | 42181 (100%) | 0.0000 |
| `comissao_valor` | 42181 (100%) | 0.0000 |
| `fidelidade_pontos` | 42181 (100%) | 0.0000 |
| `estoque` | 42181 (100%) | 0.0000 · 12.0000 · 9.0000 |
| `estoque_minimo` | 42181 (100%) | 0.0000 · 2.0000 · 108.0000 |
| `estoque_max` | 42181 (100%) | 0.0000 |
| `estoque_tara` | 42181 (100%) | 0.0000 |
| `qtd_embalagem` | 42181 (100%) | 1.0000 |
| `peso_bruto` | 42181 (100%) | 0.0000 · 0.2500 · 2.0000 |
| `peso_liquido` | 42181 (100%) | 0.0000 · 0.2700 · 0.4000 |
| `tipo_produto` | 42181 (100%) | 'PRODUTO' |
| `observacoes` | 42181 (100%) | '\nPRODUTO DE MIGRACAO: 2024-11-27 15:08:17' |
| `rms_med` | 42181 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 42181 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 42181 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 42181 (100%) | 0.0000 |
| `comb_valorpartida` | 42181 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 42181 (100%) | 0.0000 |
| `med_podeatualizar` | 42181 (100%) | 'S' |
| `med_precovendafpop` | 42181 (100%) | 0.0000 |
| `med_margemfpop` | 42181 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 42181 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 42181 (100%) | 0.0000 |
| `med_apresentacaofpop` | 42181 (100%) | 0.0000 |
| `trib_issaliqsaida` | 42181 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 42181 (100%) | 20.0000 · 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 42181 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 42181 (100%) | 0.0000 |
| `trib_ipisaida` | 42181 (100%) | '53' |
| `trib_ipialiqsaida` | 42181 (100%) | 0.0000 |
| `trib_pissaida` | 42181 (100%) | '07' |
| `trib_pisaliqsaida` | 42181 (100%) | 0.0000 |
| `trib_cofinssaida` | 42181 (100%) | '07' |
| `trib_cofinsaliqsaida` | 42181 (100%) | 0.0000 |
| `trib_genero` | 42181 (100%) | '40' · '16' · '21' |
| `ativo` | 39535 (94%) | '1' |
| `codigo_barras` | 35707 (85%) | '7891167036888' · '7891167036871' · '7896102509205' |
| `referencia` | 1685 (4%) | '1885812300956' · '1885812333084' · '7896235800036' |
| `comb_cprodanp` | 2 (0%) | '210202001' |
| `descricao` | 1 (0%) | '000000006705' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.756 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10756 (100%) | 1 · 2 · 3 |
| `codigo` | 10756 (100%) | '00000000' · '01019000' · '01129000' |
| `aliquota_nacional` | 10756 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10756 (100%) | 6.2000 · 16.6200 · 0.0000 |
| `aliquota_estadual` | 10756 (100%) | 0.0000 · 18.0000 · 12.0000 |
| `aliquota_municipal` | 10756 (100%) | 0.0000 |
| `ativo` | 10756 (100%) | '1' |
| `vigenciainicio` | 10593 (98%) | '2024-09-20' |
| `vigenciafim` | 10593 (98%) | '2024-10-31' |
| `chave` | 10593 (98%) | 'AB35A7' |
| `versao` | 10593 (98%) | '24.2.C' |
| `descricao` | 9653 (90%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `ajusteestoque` — 8.484 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8484 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8484 (100%) | 1 |
| `id_localestoque` | 8484 (100%) | 1 |
| `id_produto` | 8484 (100%) | 100003 · 100007 · 100010 |
| `id_usuario` | 8484 (100%) | 1 |
| `estoque_desejado` | 8484 (100%) | 12.0000 · 9.0000 · 27.0000 |
| `estoque_antigo` | 8484 (100%) | 0.0000 |
| `diferenca` | 8484 (100%) | 12.0000 · 9.0000 · 27.0000 |
| `data_hora` | 8484 (100%) | '2024-11-27 15:08:47' |
| `obs` | 8484 (100%) | 'MIGRACAO' |
| `status` | 8484 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 8.484 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8484 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8484 (100%) | 1 |
| `id_produto` | 8484 (100%) | 100003 · 100007 · 100010 |
| `id_localestoque` | 8484 (100%) | 1 |
| `quantidade` | 8484 (100%) | 12.0000 · 9.0000 · 27.0000 |
| `datahora_alteracao` | 8484 (100%) | '2024-11-27 15:08:48' |

### `estoque` — 8.484 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8484 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8484 (100%) | 1 |
| `id_localestoque` | 8484 (100%) | 1 |
| `id_controle` | 8484 (100%) | 1 · 2 · 3 |
| `id_produto` | 8484 (100%) | 100003 · 100007 · 100010 |
| `quantidade` | 8484 (100%) | 12.0000 · 9.0000 · 27.0000 |
| `data_hora` | 8484 (100%) | '2024-11-27 15:08:47' |
| `operacao` | 8484 (100%) | 'E' |
| `tipo` | 8484 (100%) | 'AE' |
| `descricao_tipo` | 8484 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 8484 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.095 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1095 (100%) | 1 · 2 · 3 |
| `cest` | 1095 (100%) | '0000000' · '0100300' · '0100500' |
| `ncm` | 1095 (100%) | '00000000' · '39181000' · '39263000' |
| `descricao` | 1092 (100%) | 'PADRAO' · 'Protetores de caaamba' · 'Frisos, decalques, molduras e acabamentos' |

### `fornecedor` — 607 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 607 (100%) | 1 · 2 · 3 |
| `id_empresa` | 607 (100%) | 1 |
| `id_estado` | 607 (100%) | 14 · 10 · 26 |
| `id_cidade` | 607 (100%) | 184 · 634 · 465 |
| `tipo` | 607 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 607 (100%) | 'SEL' · 'Outros' |
| `nome` | 607 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISTRIBUIDORA ADAUTO CARVALHO LTDA' |
| `razao_social` | 607 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISTRIBUIDORA ADAUTO CARVALHO LTDA' |
| `fone` | 607 (100%) | '(  )     -   ' · '(  )     -    ' · '(98)258 1-488' |
| `fax` | 607 (100%) | '(  )     -   ' · '(  )     -    ' · '(98)258 1-484' |
| `ativo` | 607 (100%) | '1' |
| `obs` | 605 (100%) | 'TELEFONE: (98) 3222-7296\nFAX: \nCONTATOS: ' · 'TELEFONE: (98) 3226-1778\nFAX: (98) 3226-1778\nCONTATOS: ' · 'TELEFONE: (99) 8132-0578\nFAX: (99) 3524-5519\nCONTATOS: MA |
| `endereco` | 545 (90%) | 'ROD BR-316' · 'RODOVIAMA203' · 'AV DOS CEDROS Q.J.10' |
| `bairro` | 536 (88%) | 'SEM BAIRRO' · 'BOA ESPERANCA' · 'ARACAGY' |
| `cnpj_cpf` | 521 (86%) | '00.000.000/0000-00' · '08.072.649/0002-00' · '11.785.777/0001-25' |
| `ie` | 489 (81%) | '124940838' · '123520159' · '123283272' |
| `cep` | 480 (79%) | '65636849' · '65111000' · '65913420' |
| `email_site` | 30 (5%) | 'nfe@oriental.ind.br' · 'produtosmilevi@hotmail.com' · 'pa@elo.com.br' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `subcategoria` — 126 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 126 (100%) | 1 · 2 · 3 |
| `id_categoria` | 126 (100%) | 1 |
| `nome` | 126 (100%) | 'PADRAO' · 'ABSORVENTES' · 'ACESSÃRIOS TABACARIA' |
| `datahora_alteracao` | 126 (100%) | '2024-10-16 08:26:10' · '2024-11-27 14:48:00' |
| `ativo` | 126 (100%) | 1 |

### `unidade` — 61 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 61 (100%) | 1 · 2 · 3 |
| `descricao` | 61 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 61 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 61 (100%) | '2024-10-16 08:26:10' · '2024-11-27 14:42:11' |
| `ativo` | 61 (100%) | '1' |
| `nome` | 21 (34%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `pode_nfe` | 23 (100%) | 'SIM' · 'NAO' |
| `pode_cte` | 23 (100%) | 'NAO' · 'SIM' |
| `ativo` | 23 (100%) | '1' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `categoria` — 17 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17 (100%) | 1 · 2 · 3 |
| `nome` | 17 (100%) | 'PADRAO' · 'ACOUGUE' · 'BAZAR' |
| `comissao` | 17 (100%) | 0.0000 |
| `pode_gourmet` | 17 (100%) | 'SIM' |
| `datahora_alteracao` | 17 (100%) | '2024-10-16 08:26:10' · '2024-11-27 14:45:48' |
| `ativo` | 17 (100%) | 1 |

### `fabricante` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'PADRAO' · 'FORTALEZA' · 'LAB JESUS' |
| `datahora_alteracao` | 6 (100%) | '2024-10-16 08:26:10' · '2024-11-27 14:53:15' |
| `ativo` | 6 (100%) | '1' |

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 3 (100%) | 'PA' · 'MA' |
| `id_estado` | 3 (100%) | 14 · 10 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cest` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 · 22 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `icms_saida_aliquota` | 3 (100%) | 0.0000 · 20.0000 |
| `icms_saida_aliquota_red_base_calc` | 3 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 3 (100%) | 0.0000 |
| `icms_pode_desonerado` | 3 (100%) | 'NAO' |
| `pis_saida` | 3 (100%) | '07' |
| `pis_saida_aliquota` | 3 (100%) | 0.0000 |
| `cofins_saida` | 3 (100%) | '07' |
| `cofins_saida_aliquota` | 3 (100%) | 0.0000 |
| `ipi_cst` | 3 (100%) | '53' |
| `ipi_aliquota` | 3 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 3 (100%) | '999' |
| `preco_cmv` | 3 (100%) | 0.0000 |
| `datahora_alteracao` | 3 (100%) | '2024-10-16 08:26:10' · '2024-11-27 15:10:12' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '00' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 2 (67%) | 0.0000 |
| `icms_desonerado_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 2 (67%) | 0.0000 |
| `icms_st_aliquota` | 2 (67%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 2 (67%) | 0.0000 |
| `icms_isencao_aliquota` | 2 (67%) | 0.0000 |
| `icms_iva` | 2 (67%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `cliente` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `cpf_cnpj` | 2 (100%) | '00000000000' |
| `ie_indicador` | 2 (100%) | '9' |
| `nome` | 2 (100%) | 'CLIENTE FINAL' · 'SAIDAS' |
| `limite_credito` | 2 (100%) | 0.0000 |
| `ativo` | 2 (100%) | '1' |
| `tipo` | 2 (100%) | 'F' |
| `id_pais` | 2 (100%) | 34 |
| `id_estado` | 2 (100%) | 22 |
| `id_cidade` | 2 (100%) | 51 |
| `id_estado2` | 2 (100%) | 22 |
| `id_cidade2` | 2 (100%) | 51 |
| `id_empresa` | 2 (100%) | 1 |
| `sexo_adi` | 2 (100%) | ' ' |
| `estcivil_adi` | 2 (100%) | ' ' |
| `renda_emp` | 2 (100%) | 0.0000 |
| `renda_conj` | 2 (100%) | 0.0000 |
| `data_cadastro` | 2 (100%) | '2019-09-25' |
| `datahora_alteracao` | 2 (100%) | '2024-10-16 08:26:10' |
| `poupanca` | 2 (100%) | 0.0000 |
| `pode_aprazo` | 2 (100%) | 'S' |
| `pode_cartacobranca` | 2 (100%) | 'S' |
| `tabela_preco` | 2 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 2 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 2 (100%) | '(  )    -    ' |
| `avalista_cpf` | 2 (100%) | '   .   .   -  ' |
| `avalista_fone` | 2 (100%) | '(  )    -    ' |
| `avalista_renda` | 2 (100%) | 0.0000 |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `razao_social`, `endereco`, `numero`, `referencia`, `cep`, `bairro`, `telefone`, `tel_comercial`, `fax`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`
 _(+42)_

