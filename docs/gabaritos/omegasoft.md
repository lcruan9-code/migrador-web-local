# Gabarito — Omega SOFT

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `omegasoft` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\OMEGA SOFT` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - ELE TEM A MESMA ESTRUTURA DO PRODO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.604 |
| `produto` | 3.561 |
| `ajusteestoque` | 1.823 |
| `estoquesaldo` | 1.823 |
| `estoque` | 1.823 |
| `cest` | 1.266 |
| `cliente` | 178 |
| `unidade` | 36 |
| `cst` | 23 |
| `grupotributacao` | 3 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **21.143** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.604 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10604 (100%) | 1 · 2 · 3 |
| `codigo` | 10604 (100%) | '00000000' · '10064000' · '22072019' |
| `aliquota_nacional` | 10604 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10604 (100%) | 6.2000 · 18.3400 · 20.7500 |
| `aliquota_estadual` | 10604 (100%) | 0.0000 · 7.0000 · 27.0000 |
| `aliquota_municipal` | 10604 (100%) | 0.0000 |
| `ativo` | 10604 (100%) | '1' |
| `vigenciainicio` | 10593 (100%) | '2024-09-20' |
| `vigenciafim` | 10593 (100%) | '2024-10-31' |
| `chave` | 10593 (100%) | 'AB35A7' |
| `versao` | 10593 (100%) | '24.2.C' |
| `descricao` | 10460 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `produto` — 3.561 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3561 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3561 (100%) | '1' · '2' · '3' |
| `nome` | 3561 (100%) | 'ACIONADOR (TENSOR) TITAN 150 IRON (CATRACA)' · 'ADESIVO APPLE/BMW UNIDADE' · 'ADESIVO ASA DO TANQUE HONDA CORES VINIL GRANDE (PAR)' |
| `id_grupotributacao` | 3561 (100%) | 3 · 2 |
| `id_categoria` | 3561 (100%) | 1 |
| `id_cfop` | 3561 (100%) | 355 · 289 |
| `id_cst` | 3561 (100%) | 22 · 15 |
| `id_ncm` | 3561 (100%) | 52 · 12 · 53 |
| `id_cest` | 3561 (100%) | 1 · 3 · 4 |
| `id_fabricante` | 3561 (100%) | 1 |
| `id_fornecedor` | 3561 (100%) | 1 |
| `id_unidade` | 3561 (100%) | 1 |
| `id_subcategoria` | 3561 (100%) | 1 |
| `id_empresa` | 3561 (100%) | 1 |
| `pode_desconto` | 3561 (100%) | 'S' |
| `pode_fracionado` | 3561 (100%) | 'S' |
| `pode_balanca` | 3561 (100%) | 'S' |
| `pode_lote` | 3561 (100%) | 'N' |
| `pode_comissao` | 3561 (100%) | 'S' |
| `pode_lerpeso` | 3561 (100%) | 'N' |
| `pode_atualizarncm` | 3561 (100%) | 'S' |
| `datahora_cadastro` | 3561 (100%) | '2024-10-22 10:50:13' · '2024-10-29 10:50:13' · '2024-11-20 10:50:13' |
| `datahora_alteracao` | 3561 (100%) | '2024-12-04 11:03:37' · '2024-12-04 11:09:53' |
| `preco_compra` | 3561 (100%) | 14.2200 · 0.3800 · 2.2200 |
| `valor_compra` | 3561 (100%) | 14.2200 · 0.3800 · 2.2200 |
| `preco_custo` | 3561 (100%) | 14.2200 · 0.3800 · 2.2200 |
| `custo_medio` | 3561 (100%) | 0.0000 |
| `preco_venda` | 3561 (100%) | 44.5400 · 2.0000 · 15.0000 |
| `margem_ideal` | 3561 (100%) | 0.0000 |
| `margem_lucro` | 3561 (100%) | 213.2200 · 426.3200 · 575.6800 |
| `desconto_max` | 3561 (100%) | 0.0000 |
| `preco_venda2` | 3561 (100%) | 0.0000 |
| `margem_lucro2` | 3561 (100%) | 0.0000 |
| `qtd_minimapv2` | 3561 (100%) | 0.0000 |
| `desconto_max2` | 3561 (100%) | 0.0000 |
| `preco_venda3` | 3561 (100%) | 0.0000 |
| `margem_lucro3` | 3561 (100%) | 0.0000 |
| `qtd_minimapv3` | 3561 (100%) | 0.0000 |
| `desconto_max3` | 3561 (100%) | 0.0000 |
| `preco_venda4` | 3561 (100%) | 0.0000 |
| `margem_lucro4` | 3561 (100%) | 0.0000 |
| `qtd_minimapv4` | 3561 (100%) | 0.0000 |
| `desconto_max4` | 3561 (100%) | 0.0000 |
| `preco_antigo` | 3561 (100%) | 0.0000 |
| `valor_frete` | 3561 (100%) | 0.0000 |
| `ipi` | 3561 (100%) | 0.0000 |
| `preco_promocao` | 3561 (100%) | 0.0000 |
| `comissao` | 3561 (100%) | 0.0000 |
| `comissao_valor` | 3561 (100%) | 0.0000 |
| `fidelidade_pontos` | 3561 (100%) | 0.0000 |
| `estoque` | 3561 (100%) | 1.0000 · 37.0000 · 14.0000 |
| `estoque_minimo` | 3561 (100%) | 1.0000 |
| `estoque_max` | 3561 (100%) | 0.0000 |
| `estoque_tara` | 3561 (100%) | 0.0000 |
| `qtd_embalagem` | 3561 (100%) | 1.0000 |
| `peso_bruto` | 3561 (100%) | 0.0000 |
| `peso_liquido` | 3561 (100%) | 0.0000 |
| `tipo_produto` | 3561 (100%) | 'PRODUTO' |
| `ativo` | 3561 (100%) | '1' |
| `observacoes` | 3561 (100%) | '\nPRODUTO DE MIGRACAO: 2024-12-04 11:04:00' |
| `rms_med` | 3561 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 3561 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 3561 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 3561 (100%) | 0.0000 |
| `comb_valorpartida` | 3561 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 3561 (100%) | 0.0000 |
| `med_podeatualizar` | 3561 (100%) | 'S' |
| `med_precovendafpop` | 3561 (100%) | 0.0000 |
| `med_margemfpop` | 3561 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 3561 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 3561 (100%) | 0.0000 |
| `med_apresentacaofpop` | 3561 (100%) | 0.0000 |
| `trib_issaliqsaida` | 3561 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 3561 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 3561 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 3561 (100%) | 0.0000 |
| `trib_ipisaida` | 3561 (100%) | '53' |
| `trib_ipialiqsaida` | 3561 (100%) | 0.0000 |
| `trib_pissaida` | 3561 (100%) | '07' |
| `trib_pisaliqsaida` | 3561 (100%) | 0.0000 |
| `trib_cofinssaida` | 3561 (100%) | '07' |
| `trib_cofinsaliqsaida` | 3561 (100%) | 0.0000 |
| `trib_genero` | 3561 (100%) | '73' · '35' · '87' |
| `codigo_barras` | 1988 (56%) | '0751320979971' · '4058794486667' · '4000000012368' |
| `referencia` | 1573 (44%) | '1000000011' · '1000000016' · '4000000012349' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 1.823 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1823 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1823 (100%) | 1 |
| `id_localestoque` | 1823 (100%) | 1 |
| `id_produto` | 1823 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 1823 (100%) | 1 |
| `estoque_desejado` | 1823 (100%) | 1.0000 · 37.0000 · 14.0000 |
| `estoque_antigo` | 1823 (100%) | 0.0000 |
| `diferenca` | 1823 (100%) | 1.0000 · 37.0000 · 14.0000 |
| `data_hora` | 1823 (100%) | '2024-12-04 11:04:06' |
| `obs` | 1823 (100%) | 'MIGRACAO' |
| `status` | 1823 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.823 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1823 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1823 (100%) | 1 |
| `id_produto` | 1823 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 1823 (100%) | 1 |
| `quantidade` | 1823 (100%) | 1.0000 · 37.0000 · 14.0000 |
| `datahora_alteracao` | 1823 (100%) | '2024-12-04 11:04:06' |

### `estoque` — 1.823 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1823 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1823 (100%) | 1 |
| `id_localestoque` | 1823 (100%) | 1 |
| `id_controle` | 1823 (100%) | 1 · 2 · 3 |
| `id_produto` | 1823 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 1823 (100%) | 1.0000 · 37.0000 · 14.0000 |
| `data_hora` | 1823 (100%) | '2024-12-04 11:04:06' |
| `operacao` | 1823 (100%) | 'E' |
| `tipo` | 1823 (100%) | 'AE' |
| `descricao_tipo` | 1823 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1823 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '0101400' · '0101800' |
| `ncm` | 1266 (100%) | '00000000' · '6813' · '73110000' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Guarniaaes de fricaao (por exemplo, placas, rolos, tiras, s · 'Cilindro de aao para GNV (gas natural veicular)' |

### `cliente` — 178 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 178 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 178 (100%) | '9' · '1' |
| `nome` | 178 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 178 (100%) | 'SN' · '315 B' · '25' |
| `limite_credito` | 178 (100%) | 0.0000 |
| `ativo` | 178 (100%) | '1' |
| `tipo` | 178 (100%) | 'F' · 'J' |
| `id_pais` | 178 (100%) | 34 |
| `id_estado` | 178 (100%) | 22 · 5 |
| `id_cidade` | 178 (100%) | 51 · 2018 · 2004 |
| `id_estado2` | 178 (100%) | 22 · 5 |
| `id_cidade2` | 178 (100%) | 51 · 2018 · 2004 |
| `id_empresa` | 178 (100%) | 1 |
| `renda_emp` | 178 (100%) | 0.0000 |
| `renda_conj` | 178 (100%) | 0.0000 |
| `data_cadastro` | 178 (100%) | '2019-09-25' · '2024-10-22' · '2024-11-04' |
| `datahora_alteracao` | 178 (100%) | '2024-10-16 08:26:10' · '2024-12-04 11:03:15' · '2024-12-04 11:09:07' |
| `poupanca` | 178 (100%) | 0.0000 |
| `pode_aprazo` | 178 (100%) | 'S' |
| `pode_cartacobranca` | 178 (100%) | 'S' |
| `tabela_preco` | 178 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 178 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 178 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 178 (100%) | 0.0000 |
| `avalista_cpf` | 176 (99%) | '   .   .   -  ' |
| `avalista_fone` | 176 (99%) | '(  )    -    ' |
| `razao_social` | 176 (99%) | 'CONSUMIDOR FINAL' · 'MARCIA' · 'JEFFERSON FERRAZ' |
| `obs` | 176 (99%) | 'Fone-1: \nFone-2: \nCel-1: \nCel-2: \n\nMigracao PRODO: 202 · 'Fone-1: \nFone-2: \nCel-1: 71 999861396\nCel-2: \n\nMigraca |
| `numero_cartao` | 176 (99%) | '1' · '2' · '3' |
| `cep` | 60 (34%) | '48110000' · '4811000' · '48040210' |
| `cpf_cnpj` | 57 (32%) | '00000000000' · '34863010000172' · '98328336553' |
| `bairro` | 52 (29%) | 'PLANALTO II' · 'PLANALTO 1' · 'SHESF' |
| `endereco` | 48 (27%) | 'RUA DAS ACACIAS' · 'RUA GERSON COSTA' · 'RUA GREGORIO DE MATOS' |
| `referencia` | 16 (9%) | 'TERREO' · 'OS-CATU /OS MIRANGA' · 'TRABALHA EM PARAIBA' |
| `sexo_adi` | 4 (2%) | ' ' |
| `estcivil_adi` | 4 (2%) | ' ' |
| `ie` | 1 (1%) | '186919132' |
| `email_adi` | 1 (1%) | 'deborahpontualcontabilidade@gmail.com' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`
 _(+32)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2024-10-16 08:26:10' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 3 (100%) | 'PA' |
| `id_estado` | 3 (100%) | 14 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cest` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 · 22 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `icms_saida_aliquota` | 3 (100%) | 0.0000 |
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
| `datahora_alteracao` | 3 (100%) | '2024-10-16 08:26:10' · '2024-12-04 11:04:24' |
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

### `categoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `comissao` | 1 (100%) | 0.0000 |
| `pode_gourmet` | 1 (100%) | 'SIM' |
| `datahora_alteracao` | 1 (100%) | '2024-10-16 08:26:10' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-10-16 08:26:10' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-10-16 08:26:10' |
| `ativo` | 1 (100%) | '1' |

