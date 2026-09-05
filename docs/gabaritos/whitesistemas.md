# Gabarito — White Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `whitesistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\WHITE SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.018 |
| `produto` | 1.406 |
| `cest` | 1.250 |
| `ajusteestoque` | 966 |
| `estoquesaldo` | 966 |
| `estoque` | 966 |
| `fornecedor` | 408 |
| `categoria` | 49 |
| `unidade` | 37 |
| `cst` | 23 |
| `fabricante` | 11 |
| `cliente` | 5 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **16.108** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.018 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10018 (100%) | 1 · 2 · 3 |
| `codigo` | 10018 (100%) | '00000000' · '01012100' · '01012900' |
| `descricao` | 10018 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `aliquota_nacional` | 10018 (100%) | 7.8500 · 13.4500 · 14.8200 |
| `aliquota_internacional` | 10018 (100%) | 9.8500 · 15.4500 · 16.0200 |
| `aliquota_estadual` | 10018 (100%) | 18.0000 · 12.0000 · 7.0000 |
| `aliquota_municipal` | 10018 (100%) | 0.0000 |
| `vigenciainicio` | 10018 (100%) | '2025-01-20' |
| `vigenciafim` | 10018 (100%) | '2025-02-28' |
| `chave` | 10018 (100%) | '8524C6' |
| `versao` | 10018 (100%) | '25.1.B' |
| `ativo` | 10018 (100%) | '1' |
| `ex` | 414 (4%) | '01' · '02' · '03' |

### `produto` — 1.406 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1406 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 1406 (100%) | '1' · '2' · '3' |
| `nome` | 1406 (100%) | 'PASSPORT SCOTH - 1L' · 'AMSTEL LAGER 350 ML - LATA' · 'BIS LAKA - BRANCO' |
| `id_grupotributacao` | 1406 (100%) | 2 |
| `id_categoria` | 1406 (100%) | 48 · 12 · 25 |
| `id_cfop` | 1406 (100%) | 289 |
| `id_cst` | 1406 (100%) | 15 |
| `id_ncm` | 1406 (100%) | 1 |
| `id_cest` | 1406 (100%) | 1 |
| `id_fabricante` | 1406 (100%) | 1 · 2 · 10 |
| `id_fornecedor` | 1406 (100%) | 1 |
| `id_unidade` | 1406 (100%) | 1 · 37 · 9 |
| `id_subcategoria` | 1406 (100%) | 1 |
| `id_empresa` | 1406 (100%) | 1 |
| `pode_desconto` | 1406 (100%) | 'S' |
| `pode_fracionado` | 1406 (100%) | 'N' · 'S' |
| `pode_balanca` | 1406 (100%) | 'N' · 'S' |
| `pode_lote` | 1406 (100%) | 'N' |
| `pode_comissao` | 1406 (100%) | 'S' |
| `pode_lerpeso` | 1406 (100%) | 'N' |
| `pode_atualizarncm` | 1406 (100%) | 'S' |
| `datahora_cadastro` | 1406 (100%) | '2025-04-29 15:21:22' |
| `datahora_alteracao` | 1406 (100%) | '2025-04-29 15:21:22' |
| `preco_compra` | 1406 (100%) | 42.0000 · 2.7900 · 4.6500 |
| `valor_compra` | 1406 (100%) | 42.0000 · 2.7900 · 4.6500 |
| `preco_custo` | 1406 (100%) | 42.0000 · 2.7900 · 4.6500 |
| `custo_medio` | 1406 (100%) | 0.0000 |
| `preco_venda` | 1406 (100%) | 69.9900 · 4.5000 · 6.9900 |
| `margem_ideal` | 1406 (100%) | 0.0000 |
| `margem_lucro` | 1406 (100%) | 66.6429 · 61.2903 · 50.3226 |
| `desconto_max` | 1406 (100%) | 0.0000 |
| `preco_venda2` | 1406 (100%) | 0.0000 |
| `margem_lucro2` | 1406 (100%) | 0.0000 |
| `qtd_minimapv2` | 1406 (100%) | 0.0000 |
| `desconto_max2` | 1406 (100%) | 0.0000 |
| `preco_venda3` | 1406 (100%) | 0.0000 |
| `margem_lucro3` | 1406 (100%) | 0.0000 |
| `qtd_minimapv3` | 1406 (100%) | 0.0000 |
| `desconto_max3` | 1406 (100%) | 0.0000 |
| `preco_venda4` | 1406 (100%) | 0.0000 |
| `margem_lucro4` | 1406 (100%) | 0.0000 |
| `qtd_minimapv4` | 1406 (100%) | 0.0000 |
| `desconto_max4` | 1406 (100%) | 0.0000 |
| `preco_antigo` | 1406 (100%) | 0.0000 |
| `valor_frete` | 1406 (100%) | 0.0000 |
| `ipi` | 1406 (100%) | 0.0000 |
| `preco_promocao` | 1406 (100%) | 0.0000 |
| `comissao` | 1406 (100%) | 0.0000 |
| `comissao_valor` | 1406 (100%) | 0.0000 |
| `fidelidade_pontos` | 1406 (100%) | 0.0000 |
| `estoque` | 1406 (100%) | 194.0000 · 1962.0000 · 13.0000 |
| `estoque_minimo` | 1406 (100%) | 0.0000 |
| `estoque_max` | 1406 (100%) | 0.0000 |
| `estoque_tara` | 1406 (100%) | 0.0000 |
| `qtd_embalagem` | 1406 (100%) | 1.0000 |
| `peso_bruto` | 1406 (100%) | 0.0000 |
| `peso_liquido` | 1406 (100%) | 0.0000 |
| `tipo_produto` | 1406 (100%) | 'PRODUTO' |
| `ativo` | 1406 (100%) | '1' |
| `observacoes` | 1406 (100%) | '\nPRODUTO DE MIGRACAO: 2025-04-29 15:21:28' |
| `rms_med` | 1406 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 1406 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 1406 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 1406 (100%) | 0.0000 |
| `comb_valorpartida` | 1406 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 1406 (100%) | 0.0000 |
| `med_podeatualizar` | 1406 (100%) | 'S' |
| `med_precovendafpop` | 1406 (100%) | 0.0000 |
| `med_margemfpop` | 1406 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 1406 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 1406 (100%) | 0.0000 |
| `med_apresentacaofpop` | 1406 (100%) | 0.0000 |
| `trib_issaliqsaida` | 1406 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 1406 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 1406 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 1406 (100%) | 0.0000 |
| `trib_ipisaida` | 1406 (100%) | '53' |
| `trib_ipialiqsaida` | 1406 (100%) | 0.0000 |
| `trib_pissaida` | 1406 (100%) | '07' |
| `trib_pisaliqsaida` | 1406 (100%) | 0.0000 |
| `trib_cofinssaida` | 1406 (100%) | '07' |
| `trib_cofinsaliqsaida` | 1406 (100%) | 0.0000 |
| `trib_genero` | 1406 (100%) | '00' |
| `codigo_barras` | 1074 (76%) | '7891050000101' · '7896045506934' · '7622210575999' |
| `referencia` | 26 (2%) | '18960457' · '751320333650' · '602883235281' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `ajusteestoque` — 966 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 966 (100%) | 1 · 2 · 3 |
| `id_empresa` | 966 (100%) | 1 |
| `id_localestoque` | 966 (100%) | 1 |
| `id_produto` | 966 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 966 (100%) | 1 |
| `estoque_desejado` | 966 (100%) | 194.0000 · 1962.0000 · 13.0000 |
| `estoque_antigo` | 966 (100%) | 0.0000 |
| `diferenca` | 966 (100%) | 194.0000 · 1962.0000 · 13.0000 |
| `data_hora` | 966 (100%) | '2025-04-29 15:21:37' |
| `obs` | 966 (100%) | 'MIGRACAO' |
| `status` | 966 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 966 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 966 (100%) | 1 · 2 · 3 |
| `id_empresa` | 966 (100%) | 1 |
| `id_produto` | 966 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 966 (100%) | 1 |
| `quantidade` | 966 (100%) | 194.0000 · 1962.0000 · 13.0000 |
| `datahora_alteracao` | 966 (100%) | '2025-04-29 15:21:37' |

### `estoque` — 966 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 966 (100%) | 1 · 2 · 3 |
| `id_empresa` | 966 (100%) | 1 |
| `id_localestoque` | 966 (100%) | 1 |
| `id_controle` | 966 (100%) | 1 · 2 · 3 |
| `id_produto` | 966 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 966 (100%) | 194.0000 · 1962.0000 · 13.0000 |
| `data_hora` | 966 (100%) | '2025-04-29 15:21:37' |
| `operacao` | 966 (100%) | 'E' |
| `tipo` | 966 (100%) | 'AE' |
| `descricao_tipo` | 966 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 966 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fornecedor` — 408 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 408 (100%) | 1 · 2 · 3 |
| `id_empresa` | 408 (100%) | 1 |
| `id_estado` | 408 (100%) | 14 · 3 · 17 |
| `id_cidade` | 408 (100%) | 184 · 40 · 4300 |
| `tipo` | 408 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 408 (100%) | 'SEL' · 'Outros' |
| `nome` | 408 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AQUARIUS DISTRIBUIDORA DE BEBIDAS' |
| `razao_social` | 408 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AQUARIUS DISTRIBUIDORA DE BEBIDAS' |
| `fone` | 408 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 408 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 408 (100%) | '1' |
| `obs` | 406 (100%) | 'TELEFONE: (68) 3223-6203\nCELULAR: \nFAX: ' · 'TELEFONE: (68) 3229-6678\nCELULAR: \nFAX: ' · 'TELEFONE: (68) 3226-5375\nCELULAR: \nFAX: ' |
| `cnpj_cpf` | 2 (0%) | '00.000.000/0000-00' |
| `bairro` | 2 (0%) | 'SEM BAIRRO' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `cep`, `email_site`

### `categoria` — 49 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 49 (100%) | 1 · 2 · 3 |
| `nome` | 49 (100%) | 'PADRAO' · 'ACHOCOLATADO' · 'AGUA' |
| `comissao` | 49 (100%) | 0.0000 |
| `pode_gourmet` | 49 (100%) | 'SIM' |
| `datahora_alteracao` | 49 (100%) | '2024-12-09 15:45:21' · '2025-04-29 14:52:55' |
| `ativo` | 49 (100%) | 1 |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 37 (100%) | '2024-12-09 15:45:21' · '2025-04-29 14:49:11' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 21 (57%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `fabricante` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `nome` | 11 (100%) | 'PADRAO' · 'AMSTEL' · 'ANTARCTICA' |
| `datahora_alteracao` | 11 (100%) | '2024-12-09 15:45:21' · '2025-04-29 14:56:40' |
| `ativo` | 11 (100%) | '1' |

### `cliente` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 5 (100%) | '00000000000' · '72559586000210' · '11802563000110' |
| `ie_indicador` | 5 (100%) | '9' |
| `nome` | 5 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MATERIAL DE CONSTRUCAO' |
| `numero` | 5 (100%) | 'SN' · '300' · '2633' |
| `limite_credito` | 5 (100%) | 0.0000 |
| `ativo` | 5 (100%) | '1' |
| `tipo` | 5 (100%) | 'F' · 'J' |
| `id_pais` | 5 (100%) | 34 |
| `id_estado` | 5 (100%) | 22 · 17 |
| `id_cidade` | 5 (100%) | 51 · 4300 · 4292 |
| `id_estado2` | 5 (100%) | 22 · 17 |
| `id_cidade2` | 5 (100%) | 51 · 4300 · 4292 |
| `id_empresa` | 5 (100%) | 1 |
| `renda_emp` | 5 (100%) | 0.0000 |
| `renda_conj` | 5 (100%) | 0.0000 |
| `data_cadastro` | 5 (100%) | '2019-09-25' · '2025-04-29' |
| `datahora_alteracao` | 5 (100%) | '2024-12-09 15:45:21' · '2025-04-29 15:21:07' |
| `poupanca` | 5 (100%) | 0.0000 |
| `pode_aprazo` | 5 (100%) | 'S' |
| `pode_cartacobranca` | 5 (100%) | 'S' |
| `tabela_preco` | 5 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 5 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 5 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 5 (100%) | '   .   .   -  ' |
| `avalista_fone` | 5 (100%) | '(  )    -    ' |
| `avalista_renda` | 5 (100%) | 0.0000 |
| `razao_social` | 3 (60%) | 'PRAIANA MATERIAIAS DE CONSTRUCAO' · 'DNA COMERCIO DE PRODUTOS ALIMENTICIOS LTDA' · 'DEYCON' |
| `endereco` | 3 (60%) | 'DR. JOSAE ZANNUT' · 'AVENIDA AVELINO VIEIRA' · 'RUA JOROSLAU SOCHAKI' |
| `cep` | 3 (60%) | '82590000' · '83308210' · '83055400' |
| `numero_cartao` | 3 (60%) | '2' · '3' · '4' |
| `sexo_adi` | 2 (40%) | ' ' |
| `estcivil_adi` | 2 (40%) | ' ' |
| `telefone` | 1 (20%) | '(41)93366-2532' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `referencia`, `bairro`, `tel_comercial`, `fax`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`
 _(+36)_

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'PR' |
| `id_estado` | 2 (100%) | 14 · 17 |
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
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-04-29 15:22:06' |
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

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

