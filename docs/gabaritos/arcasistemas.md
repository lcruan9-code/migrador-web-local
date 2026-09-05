# Gabarito — ARCA Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `arcasistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ARCA_SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 44.204 |
| `ncm` | 10.548 |
| `ajusteestoque` | 8.204 |
| `estoquesaldo` | 8.204 |
| `estoque` | 8.204 |
| `cest` | 1.255 |
| `fabricante` | 533 |
| `categoria` | 215 |
| `unidade` | 49 |
| `cst` | 23 |
| `cliente` | 4 |
| `grupotributacao` | 4 |
| `fornecedor` | 3 |
| `subcategoria` | 2 |
| **TOTAL** | **81.452** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 44.204 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44204 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 44204 (100%) | '000001' · '000002' · '000003' |
| `nome` | 44204 (100%) | 'A A S100MG CX 20BL X 10 COMP INF' · 'A A S 100MG CX 20BL X 10 COMP INF - CX (20)' · 'A A S 100MG CX 30 COMP INF' |
| `id_grupotributacao` | 44204 (100%) | 4 · 3 · 2 |
| `id_categoria` | 44204 (100%) | 193 · 111 · 1 |
| `id_cfop` | 44204 (100%) | 355 · 289 |
| `id_cst` | 44204 (100%) | 22 · 21 · 15 |
| `id_ncm` | 44204 (100%) | 225 · 218 · 260 |
| `id_cest` | 44204 (100%) | 1 · 8 · 10 |
| `id_fabricante` | 44204 (100%) | 1 · 11 · 118 |
| `id_fornecedor` | 44204 (100%) | 1 · 3 |
| `id_unidade` | 44204 (100%) | 1 · 4 · 31 |
| `id_subcategoria` | 44204 (100%) | 1 · 2 |
| `id_empresa` | 44204 (100%) | 1 |
| `pode_desconto` | 44204 (100%) | 'S' |
| `pode_fracionado` | 44204 (100%) | 'N' · 'S' |
| `pode_balanca` | 44204 (100%) | 'N' · 'S' |
| `pode_lote` | 44204 (100%) | 'N' |
| `pode_comissao` | 44204 (100%) | 'S' |
| `pode_lerpeso` | 44204 (100%) | 'N' |
| `pode_atualizarncm` | 44204 (100%) | 'S' |
| `datahora_cadastro` | 44204 (100%) | '2015-12-03 14:42:32' · '2023-06-02 14:42:32' · '2021-09-21 14:42:32' |
| `datahora_alteracao` | 44204 (100%) | '2025-05-19 14:44:29' · '2025-05-19 14:59:11' |
| `preco_compra` | 44204 (100%) | 0.0000 · 55.9300 · 12.6900 |
| `valor_compra` | 44204 (100%) | 0.0000 · 55.9300 · 12.6900 |
| `preco_custo` | 44204 (100%) | 0.0000 · 55.9300 · 12.6900 |
| `custo_medio` | 44204 (100%) | 0.0000 |
| `preco_venda` | 44204 (100%) | 1.6000 · 128.2900 · 17.5400 |
| `margem_ideal` | 44204 (100%) | 0.0000 |
| `margem_lucro` | 44204 (100%) | 0.0000 · 129.3760 · 38.2191 |
| `desconto_max` | 44204 (100%) | 0.0000 |
| `preco_venda2` | 44204 (100%) | 0.0000 · 10.3700 · 72.5500 |
| `margem_lucro2` | 44204 (100%) | 0.0000 · 1.0185 · 3.8040 |
| `qtd_minimapv2` | 44204 (100%) | 0.0000 |
| `desconto_max2` | 44204 (100%) | 0.0000 |
| `preco_venda3` | 44204 (100%) | 0.0000 · 16.0600 · 191.9950 |
| `margem_lucro3` | 44204 (100%) | 0.0000 · 17.2263 · 45.5500 |
| `qtd_minimapv3` | 44204 (100%) | 0.0000 |
| `desconto_max3` | 44204 (100%) | 0.0000 |
| `preco_venda4` | 44204 (100%) | 0.0000 |
| `margem_lucro4` | 44204 (100%) | 0.0000 |
| `qtd_minimapv4` | 44204 (100%) | 0.0000 |
| `desconto_max4` | 44204 (100%) | 0.0000 |
| `preco_antigo` | 44204 (100%) | 0.0000 |
| `valor_frete` | 44204 (100%) | 0.0000 |
| `ipi` | 44204 (100%) | 0.0000 |
| `preco_promocao` | 44204 (100%) | 0.0000 |
| `comissao` | 44204 (100%) | 0.0000 |
| `comissao_valor` | 44204 (100%) | 0.0000 |
| `fidelidade_pontos` | 44204 (100%) | 0.0000 |
| `estoque` | 44204 (100%) | 0.0000 · 1.0000 · 12.0000 |
| `estoque_minimo` | 44204 (100%) | 0.0000 · 1.0000 · 10.0000 |
| `estoque_max` | 44204 (100%) | 0.0000 |
| `estoque_tara` | 44204 (100%) | 0.0000 |
| `qtd_embalagem` | 44204 (100%) | 1.0000 |
| `peso_bruto` | 44204 (100%) | 0.0000 |
| `peso_liquido` | 44204 (100%) | 0.0000 |
| `tipo_produto` | 44204 (100%) | 'PRODUTO' |
| `ativo` | 44204 (100%) | '1' |
| `observacoes` | 44204 (100%) | 'LOTE FABRICANCAO:  20\n\nPRODUTO DE MIGRACAO: 2025-05-19 14 · 'LOTE FABRICANCAO:  \n\nPRODUTO DE MIGRACAO: 2025-05-19 14:5 |
| `rms_med` | 44204 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 44204 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 44204 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 44204 (100%) | 0.0000 |
| `comb_valorpartida` | 44204 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 44204 (100%) | 0.0000 |
| `med_podeatualizar` | 44204 (100%) | 'S' |
| `med_precovendafpop` | 44204 (100%) | 0.0000 |
| `med_margemfpop` | 44204 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 44204 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 44204 (100%) | 0.0000 |
| `med_apresentacaofpop` | 44204 (100%) | 0.0000 |
| `trib_issaliqsaida` | 44204 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 44204 (100%) | 0.0000 · 17.0000 |
| `trib_icmsaliqredbasecalcsaida` | 44204 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 44204 (100%) | 0.0000 |
| `trib_ipisaida` | 44204 (100%) | '53' |
| `trib_ipialiqsaida` | 44204 (100%) | 0.0000 |
| `trib_pissaida` | 44204 (100%) | '07' |
| `trib_pisaliqsaida` | 44204 (100%) | 0.0000 |
| `trib_cofinssaida` | 44204 (100%) | '07' |
| `trib_cofinsaliqsaida` | 44204 (100%) | 0.0000 |
| `trib_genero` | 44204 (100%) | '30' · '32' · '21' |
| `codigo_barras` | 43399 (98%) | '7896138700607' · '7897595900593' · '7897595900029' |
| `descricao` | 22069 (50%) | 'ACIDO ACETILSALICILICO' · 'PASSIFLORA+PLUMERIA LANCIFOLIA+SALICILATO DE SODIO' · 'CLOTRIMAZOL' |
| `referencia` | 563 (1%) | 'saudedamulh' · '7893736023766' · '7898142966606' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `estoque_2`, `estoque_3`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.548 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10548 (100%) | 1 · 2 · 3 |
| `codigo` | 10548 (100%) | '00000000' · '01012100' · '01023911' |
| `aliquota_nacional` | 10548 (100%) | 13.4500 · 0.0000 · 14.6700 |
| `aliquota_internacional` | 10548 (100%) | 15.4500 · 29.2300 · 23.3800 |
| `aliquota_estadual` | 10548 (100%) | 12.0000 · 20.0000 · 0.0000 |
| `aliquota_municipal` | 10548 (100%) | 0.0000 |
| `ativo` | 10548 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-04-20' |
| `vigenciafim` | 10509 (100%) | '2025-05-31' |
| `chave` | 10509 (100%) | '8AFAC7' |
| `versao` | 10509 (100%) | '25.1.E' |
| `descricao` | 10156 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'ASININOS' |
| `ex` | 483 (5%) | '01' · '02' · '05' |

### `ajusteestoque` — 8.204 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8204 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8204 (100%) | 1 |
| `id_localestoque` | 8204 (100%) | 1 |
| `id_produto` | 8204 (100%) | 100007 · 100010 · 100011 |
| `id_usuario` | 8204 (100%) | 1 |
| `estoque_desejado` | 8204 (100%) | 1.0000 · 12.0000 · 27.0000 |
| `estoque_antigo` | 8204 (100%) | 0.0000 |
| `diferenca` | 8204 (100%) | 1.0000 · 12.0000 · 27.0000 |
| `data_hora` | 8204 (100%) | '2025-05-19 14:53:44' |
| `obs` | 8204 (100%) | 'MIGRACAO' |
| `status` | 8204 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 8.204 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8204 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8204 (100%) | 1 |
| `id_produto` | 8204 (100%) | 100007 · 100010 · 100011 |
| `id_localestoque` | 8204 (100%) | 1 |
| `quantidade` | 8204 (100%) | 1.0000 · 12.0000 · 27.0000 |
| `datahora_alteracao` | 8204 (100%) | '2025-05-19 14:53:44' |

### `estoque` — 8.204 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8204 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8204 (100%) | 1 |
| `id_localestoque` | 8204 (100%) | 1 |
| `id_controle` | 8204 (100%) | 1 · 2 · 3 |
| `id_produto` | 8204 (100%) | 100007 · 100010 · 100011 |
| `quantidade` | 8204 (100%) | 1.0000 · 12.0000 · 27.0000 |
| `data_hora` | 8204 (100%) | '2025-05-19 14:53:44' |
| `operacao` | 8204 (100%) | 'E' |
| `tipo` | 8204 (100%) | 'AE' |
| `descricao_tipo` | 8204 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 8204 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.255 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1255 (100%) | 1 · 2 · 3 |
| `cest` | 1255 (100%) | '0000000' · '1300100' · '1300101' |
| `ncm` | 1255 (100%) | '00000000' · '3003' · '30066000' |
| `descricao` | 1253 (100%) | 'PADRAO' · 'Medicamentos de referancia - positiva, exceto para uso vete · 'Medicamentos de referancia - negativa, exceto para uso vete |

### `fabricante` — 533 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 533 (100%) | 1 · 2 · 3 |
| `nome` | 533 (100%) | 'PADRAO' · 'SPANTOOO' · 'ABBOTT' |
| `datahora_alteracao` | 533 (100%) | '2024-12-09 15:45:21' · '2025-05-19 14:27:23' |
| `ativo` | 533 (100%) | '1' |

### `categoria` — 215 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 215 (100%) | 1 · 2 · 3 |
| `nome` | 215 (100%) | 'PADRAO' · 'ABSORVENTE' · 'ADESIVO' |
| `comissao` | 215 (100%) | 0.0000 |
| `datahora_alteracao` | 215 (100%) | '2024-12-09 15:45:21' · '2025-05-19 14:20:30' |
| `ativo` | 215 (100%) | 1 |
| `pode_gourmet` | 1 (0%) | 'SIM' |

### `unidade` — 49 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 49 (100%) | 1 · 2 · 3 |
| `descricao` | 49 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 49 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 49 (100%) | '2024-12-09 15:45:21' · '2025-05-19 14:18:22' |
| `ativo` | 49 (100%) | '1' |
| `nome` | 21 (43%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `cliente` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 12 |
| `ie_indicador` | 4 (100%) | '9' |
| `nome` | 4 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE TESTE' |
| `numero` | 4 (100%) | 'SN' · '1254' · 'S N' |
| `limite_credito` | 4 (100%) | 0.0000 |
| `ativo` | 4 (100%) | '1' |
| `tipo` | 4 (100%) | 'F' |
| `id_pais` | 4 (100%) | 34 |
| `id_estado` | 4 (100%) | 22 · 1 |
| `id_estado2` | 4 (100%) | 22 · 1 |
| `id_empresa` | 4 (100%) | 1 |
| `renda_emp` | 4 (100%) | 0.0000 |
| `renda_conj` | 4 (100%) | 0.0000 |
| `data_cadastro` | 4 (100%) | '2019-09-25' · '2021-09-10' · '2024-11-12' |
| `datahora_alteracao` | 4 (100%) | '2024-12-09 15:45:21' · '2025-05-19 14:44:25' |
| `poupanca` | 4 (100%) | 0.0000 |
| `pode_aprazo` | 4 (100%) | 'S' |
| `pode_cartacobranca` | 4 (100%) | 'S' |
| `tabela_preco` | 4 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 4 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 4 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 4 (100%) | '   .   .   -  ' |
| `avalista_fone` | 4 (100%) | '(  )    -    ' |
| `avalista_renda` | 4 (100%) | 0.0000 |
| `id_cidade` | 3 (75%) | 51 · 79 |
| `id_cidade2` | 3 (75%) | 51 · 79 |
| `cpf_cnpj` | 2 (50%) | '00000000000' |
| `sexo_adi` | 2 (50%) | ' ' |
| `estcivil_adi` | 2 (50%) | ' ' |
| `obs` | 2 (50%) | 'FONE-1:  9299471\nFONE-2:  \nFONE-3:  \nCELULAR:  \nPROFISS · 'FONE-1:  \nFONE-2:  \nFONE-3:  \nCELULAR:  \nPROFISSAO:  \n |
| `endereco` | 1 (25%) | 'RUA TESTE' |
| `bairro` | 1 (25%) | 'COMPENSA' |
| `cep` | 1 (25%) | '69000000' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `razao_social`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`
 _(+37)_

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|Â  CST 102Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 07 * 07Â  /Â · '\|Â  CST 400Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 07 * 07Â  /Â |
| `uf` | 4 (100%) | 'PA' · 'AM' |
| `id_estado` | 4 (100%) | 14 · 1 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cest` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 15 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `icms_saida_aliquota` | 4 (100%) | 0.0000 · 17.0000 |
| `icms_saida_aliquota_red_base_calc` | 4 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 4 (100%) | 0.0000 |
| `icms_pode_desonerado` | 4 (100%) | 'NAO' |
| `pis_saida` | 4 (100%) | '07' |
| `pis_saida_aliquota` | 4 (100%) | 0.0000 |
| `cofins_saida` | 4 (100%) | '07' |
| `cofins_saida_aliquota` | 4 (100%) | 0.0000 |
| `ipi_cst` | 4 (100%) | '53' |
| `ipi_aliquota` | 4 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 4 (100%) | '999' |
| `preco_cmv` | 4 (100%) | 0.0000 |
| `datahora_alteracao` | 4 (100%) | '2024-12-09 15:45:21' · '2025-05-19 14:55:33' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '00' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 3 (75%) | 0.0000 |
| `icms_desonerado_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 3 (75%) | 0.0000 |
| `icms_st_aliquota` | 3 (75%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 3 (75%) | 0.0000 |
| `icms_isencao_aliquota` | 3 (75%) | 0.0000 |
| `icms_iva` | 3 (75%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fornecedor` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3 (100%) | 1 |
| `id_estado` | 3 (100%) | 14 · 1 |
| `id_cidade` | 3 (100%) | 184 · 112 |
| `tipo` | 3 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 3 (100%) | 'SEL' · 'Outros' |
| `nome` | 3 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR TESTE' |
| `razao_social` | 3 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR TESTE' |
| `cnpj_cpf` | 3 (100%) | '00.000.000/0000-00' · '784.512.963-54' |
| `fone` | 3 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 3 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 3 (100%) | '1' |
| `bairro` | 2 (67%) | 'SEM BAIRRO' |
| `endereco` | 1 (33%) | 'RUA AMIR' |
| `obs` | 1 (33%) | 'FONE-1:  \nFONE-2:  \nFAX:  \nCONTATO-1:  \nCONTATO-2:  \nC |

_Sempre vazias:_ `id_planocontas`, `ie`, `numero`, `cep`, `email_site`

### `subcategoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_categoria` | 2 (100%) | 1 |
| `nome` | 2 (100%) | 'PADRAO' · 'GRUPO A' |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-05-19 14:24:05' |
| `ativo` | 2 (100%) | 1 |

