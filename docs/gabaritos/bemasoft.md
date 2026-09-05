# Gabarito — Bemasoft

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `bemasoft` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\BEMASOFT` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.604 |
| `produto` | 1.592 |
| `cest` | 1.266 |
| `cliente` | 98 |
| `unidade` | 36 |
| `cst` | 23 |
| `categoria` | 5 |
| `fornecedor` | 5 |
| `subcategoria` | 4 |
| `grupotributacao` | 2 |
| `fabricante` | 1 |
| **TOTAL** | **13.636** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.604 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10604 (100%) | 1 · 2 · 3 |
| `codigo` | 10604 (100%) | '00000000' · '01013000' · '01022110' |
| `aliquota_nacional` | 10604 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10604 (100%) | 6.2000 · 16.3200 · 15.4500 |
| `aliquota_estadual` | 10604 (100%) | 0.0000 · 12.0000 · 17.0000 |
| `aliquota_municipal` | 10604 (100%) | 0.0000 |
| `ativo` | 10604 (100%) | '1' |
| `vigenciainicio` | 10593 (100%) | '2024-11-20' |
| `vigenciafim` | 10593 (100%) | '2025-01-31' |
| `chave` | 10593 (100%) | 'A2A75B' |
| `versao` | 10593 (100%) | '24.2.F' |
| `descricao` | 10412 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `produto` — 1.592 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1592 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 1592 (100%) | '000001' · '000002' · '000003' |
| `nome` | 1592 (100%) | 'VESTIDO' · 'BIQUINI' · 'BLUSA' |
| `id_grupotributacao` | 1592 (100%) | 2 |
| `id_categoria` | 1592 (100%) | 3 · 2 · 4 |
| `id_cfop` | 1592 (100%) | 289 |
| `id_cst` | 1592 (100%) | 15 |
| `id_ncm` | 1592 (100%) | 123 · 108 · 156 |
| `id_cest` | 1592 (100%) | 1 |
| `id_fabricante` | 1592 (100%) | 1 |
| `id_fornecedor` | 1592 (100%) | 1 · 3 |
| `id_unidade` | 1592 (100%) | 1 |
| `id_subcategoria` | 1592 (100%) | 1 · 4 · 3 |
| `id_empresa` | 1592 (100%) | 1 |
| `pode_desconto` | 1592 (100%) | 'S' |
| `pode_fracionado` | 1592 (100%) | 'N' |
| `pode_balanca` | 1592 (100%) | 'S' |
| `pode_lote` | 1592 (100%) | 'N' |
| `pode_comissao` | 1592 (100%) | 'S' |
| `pode_lerpeso` | 1592 (100%) | 'N' |
| `pode_atualizarncm` | 1592 (100%) | 'S' |
| `datahora_cadastro` | 1592 (100%) | '2023-04-14 17:53:42' · '2023-05-10 17:53:42' · '2023-05-16 17:53:42' |
| `datahora_alteracao` | 1592 (100%) | '2025-02-12 17:56:23' |
| `preco_compra` | 1592 (100%) | 0.0000 |
| `valor_compra` | 1592 (100%) | 0.0000 |
| `preco_custo` | 1592 (100%) | 0.0000 |
| `custo_medio` | 1592 (100%) | 0.0000 |
| `preco_venda` | 1592 (100%) | 19.9900 · 29.9900 · 39.9900 |
| `margem_ideal` | 1592 (100%) | 0.0000 |
| `margem_lucro` | 1592 (100%) | 0.0000 |
| `desconto_max` | 1592 (100%) | 0.0000 |
| `preco_venda2` | 1592 (100%) | 0.0000 · 34.9900 · 7.0000 |
| `margem_lucro2` | 1592 (100%) | 0.0000 |
| `qtd_minimapv2` | 1592 (100%) | 0.0000 |
| `desconto_max2` | 1592 (100%) | 0.0000 |
| `preco_venda3` | 1592 (100%) | 0.0000 · 4.1500 · 6.5000 |
| `margem_lucro3` | 1592 (100%) | 0.0000 |
| `qtd_minimapv3` | 1592 (100%) | 0.0000 |
| `desconto_max3` | 1592 (100%) | 0.0000 |
| `preco_venda4` | 1592 (100%) | 0.0000 |
| `margem_lucro4` | 1592 (100%) | 0.0000 |
| `qtd_minimapv4` | 1592 (100%) | 0.0000 |
| `desconto_max4` | 1592 (100%) | 0.0000 |
| `preco_antigo` | 1592 (100%) | 0.0000 |
| `valor_frete` | 1592 (100%) | 0.0000 |
| `ipi` | 1592 (100%) | 0.0000 |
| `preco_promocao` | 1592 (100%) | 0.0000 |
| `comissao` | 1592 (100%) | 0.0000 |
| `comissao_valor` | 1592 (100%) | 0.0000 |
| `fidelidade_pontos` | 1592 (100%) | 0.0000 |
| `estoque` | 1592 (100%) | 0.0000 |
| `estoque_minimo` | 1592 (100%) | 0.0000 |
| `estoque_max` | 1592 (100%) | 0.0000 |
| `estoque_tara` | 1592 (100%) | 0.0000 |
| `qtd_embalagem` | 1592 (100%) | 1.0000 |
| `peso_bruto` | 1592 (100%) | 0.0000 |
| `peso_liquido` | 1592 (100%) | 0.0000 |
| `tipo_produto` | 1592 (100%) | 'PRODUTO' |
| `ativo` | 1592 (100%) | '1' |
| `observacoes` | 1592 (100%) | '\nPRODUTO DE MIGRACAO: 2025-02-12 17:56:30' |
| `rms_med` | 1592 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 1592 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 1592 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 1592 (100%) | 0.0000 |
| `comb_valorpartida` | 1592 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 1592 (100%) | 0.0000 |
| `med_podeatualizar` | 1592 (100%) | 'S' |
| `med_precovendafpop` | 1592 (100%) | 0.0000 |
| `med_margemfpop` | 1592 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 1592 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 1592 (100%) | 0.0000 |
| `med_apresentacaofpop` | 1592 (100%) | 0.0000 |
| `trib_issaliqsaida` | 1592 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 1592 (100%) | 0.0000 · 19.0000 · 18.0000 |
| `trib_icmsaliqredbasecalcsaida` | 1592 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 1592 (100%) | 0.0000 |
| `trib_ipisaida` | 1592 (100%) | '53' |
| `trib_ipialiqsaida` | 1592 (100%) | 0.0000 |
| `trib_pissaida` | 1592 (100%) | '07' |
| `trib_pisaliqsaida` | 1592 (100%) | 0.0000 |
| `trib_cofinssaida` | 1592 (100%) | '07' |
| `trib_cofinsaliqsaida` | 1592 (100%) | 0.0000 |
| `trib_genero` | 1592 (100%) | '63' · '62' · '84' |
| `referencia` | 1343 (84%) | '1' · '2' · '3' |

_Sempre vazias:_ `codigo_barras`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1266 (100%) | '00000000' · '38151210' · '38151290' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `cliente` — 98 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 98 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 98 (100%) | '9' · '1' |
| `nome` | 98 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ITO' |
| `numero` | 98 (100%) | 'SN' · '00014' |
| `limite_credito` | 98 (100%) | 0.0000 |
| `ativo` | 98 (100%) | '1' |
| `tipo` | 98 (100%) | 'F' · 'J' |
| `id_pais` | 98 (100%) | 34 |
| `id_estado` | 98 (100%) | 22 · 5 · 16 |
| `id_cidade` | 98 (100%) | 51 · 2066 · 1940 |
| `id_estado2` | 98 (100%) | 22 · 5 · 16 |
| `id_cidade2` | 98 (100%) | 51 · 2066 · 1940 |
| `id_empresa` | 98 (100%) | 1 |
| `renda_emp` | 98 (100%) | 0.0000 |
| `renda_conj` | 98 (100%) | 0.0000 |
| `data_cadastro` | 98 (100%) | '2019-09-25' · '2025-02-12' |
| `datahora_alteracao` | 98 (100%) | '2024-12-09 15:45:21' · '2025-02-12 17:55:59' |
| `poupanca` | 98 (100%) | 0.0000 |
| `pode_aprazo` | 98 (100%) | 'S' |
| `pode_cartacobranca` | 98 (100%) | 'S' |
| `tabela_preco` | 98 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 98 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 98 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 98 (100%) | '   .   .   -  ' |
| `avalista_fone` | 98 (100%) | '(  )    -    ' |
| `avalista_renda` | 98 (100%) | 0.0000 |
| `obs` | 96 (98%) | 'FONE-1: \'0\nFONE-2: \'0\nFONE-3: \nCEL: \nMIGRACAO DESTAK  |
| `apelido_adi` | 96 (98%) | 'ito' · 'Milena' · 'MAIARA' |
| `numero_cartao` | 96 (98%) | '000002' · '000003' · '000004' |
| `endereco` | 63 (64%) | 'AV PARAIBA' · '2 DE JULHO' · 'AV LAURO DE FREITAS' |
| `bairro` | 63 (64%) | 'BRASIL' · 'CENTRO' · 'RIO DOCE' |
| `cpf_cnpj` | 62 (63%) | '00000000000' · '02150682540' · '06422937598' |
| `cep` | 57 (58%) | '45051190' · '45745000' · '45000230' |
| `razao_social` | 18 (18%) | 'MS ANDRADE EIRELE' · 'LUIZA MODAS ARARIPINA LTDA' · 'CONGREGACAO DAS IRMAZINHAS DA IMACULADA CONCEICAO' |
| `ie` | 6 (6%) | '046046607' · '165548726' |
| `rg` | 3 (3%) | '165548726' |
| `sexo_adi` | 2 (2%) | ' ' |
| `estcivil_adi` | 2 (2%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`
 _(+32)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2024-12-09 15:45:21' |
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

### `categoria` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'PADRAO' · 'TESTE' · 'VESTUARIO' |
| `comissao` | 5 (100%) | 0.0000 |
| `datahora_alteracao` | 5 (100%) | '2024-12-09 15:45:21' · '2025-02-12 17:50:17' |
| `ativo` | 5 (100%) | 1 |
| `pode_gourmet` | 1 (20%) | 'SIM' |

### `fornecedor` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5 (100%) | 1 |
| `id_estado` | 5 (100%) | 14 · 9 |
| `id_cidade` | 5 (100%) | 184 · 5495 |
| `tipo` | 5 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 5 (100%) | 'SEL' · 'Outros' |
| `nome` | 5 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ISABELLE MODAS' |
| `razao_social` | 5 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ISABELLE MODAS' |
| `fone` | 5 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 5 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 5 (100%) | '1' |
| `obs` | 3 (60%) | 'FONE-1: \'0\nFONE-2: \'0\nFAX: \nCONTATO-1: \nCONTATO-2: \n |
| `cnpj_cpf` | 2 (40%) | '00.000.000/0000-00' |
| `bairro` | 2 (40%) | 'SEM BAIRRO' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `cep`, `email_site`

### `subcategoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_categoria` | 4 (100%) | 1 |
| `nome` | 4 (100%) | 'PADRAO' · 'ROUTAS' · 'GRADE' |
| `datahora_alteracao` | 4 (100%) | '2024-12-09 15:45:21' · '2025-02-12 17:50:28' |
| `ativo` | 4 (100%) | 1 |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'GO' |
| `id_estado` | 2 (100%) | 14 · 9 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cest` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 15 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `icms_saida_aliquota` | 2 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 2 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 2 (100%) | 0.0000 |
| `icms_pode_desonerado` | 2 (100%) | 'NAO' |
| `pis_saida` | 2 (100%) | '07' |
| `pis_saida_aliquota` | 2 (100%) | 0.0000 |
| `cofins_saida` | 2 (100%) | '07' |
| `cofins_saida_aliquota` | 2 (100%) | 0.0000 |
| `ipi_cst` | 2 (100%) | '53' |
| `ipi_aliquota` | 2 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 2 (100%) | '999' |
| `preco_cmv` | 2 (100%) | 0.0000 |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-02-12 17:57:24' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |
| `icms_desonerado_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 1 (50%) | 0.0000 |
| `icms_st_aliquota` | 1 (50%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 1 (50%) | 0.0000 |
| `icms_isencao_aliquota` | 1 (50%) | 0.0000 |
| `icms_iva` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | '1' |

