# Gabarito — NEX

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `nex` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\NEX` |
| Script de mapeamento | `1 - SCRIPT BANCO NEXUSDB.txt` |
| Script de mapeamento | `2 - SCRIPT EXCEL COMPLETO - VERSAO ANTIGA.txt` |
| Script de mapeamento | `3 - SCRIPT EXCEL COMPLETO - VERSAO NOVA.txt` |
| Script de mapeamento | `3 - SCRIPT EXCEL OUTRO.txt` |
| Script de mapeamento | `4 - ESTOQUE PARA LOCAL ESTOQUE 2.txt` |
| Script de mapeamento | `5 - SCRIPT Firebird.txt` |
| Script de mapeamento | `6 - OBS NOVA VERSAO NEX.txt` |
| Script de mapeamento | `7 - OBS BACKUP DO BANCO.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 25.329 |
| `ncm` | 20.923 |
| `cest` | 1.318 |
| `fabricante` | 685 |
| `fornecedor` | 417 |
| `unidade` | 112 |
| `subcategoria` | 107 |
| `categoria` | 76 |
| `grupotributacao` | 16 |
| **TOTAL** | **48.983** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 25.329 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25329 (100%) | 100000 · 100001 · 100002 |
| `nome` | 25329 (100%) | '- ACTINE PROT SOLAR ULTR S/COR FPS80 40G  PIER %DN:5.00' · '- ADDERA CABELO E UNHAS 30CPR  HYPE %DN:13.00' · '- ADDERA CABELO E UNHAS 90CPR  HYPE %DN:4.00' |
| `id_grupotributacao` | 25329 (100%) | 2 · 11 · 10 |
| `id_categoria` | 25329 (100%) | 1 · 3 · 2 |
| `id_cfop` | 25329 (100%) | 289 · 355 |
| `id_cst` | 25329 (100%) | 14 · 21 · 20 |
| `id_ncm` | 25329 (100%) | 238 · 174 · 189 |
| `id_cest` | 25329 (100%) | 1 · 23 · 10 |
| `id_fabricante` | 25329 (100%) | 1 · 44 · 146 |
| `id_fornecedor` | 25329 (100%) | 1 · 267 · 170 |
| `id_unidade` | 25329 (100%) | 1 · 25 · 23 |
| `id_subcategoria` | 25329 (100%) | 1 · 79 · 101 |
| `id_empresa` | 25329 (100%) | 1 |
| `pode_desconto` | 25329 (100%) | 'S' |
| `pode_fracionado` | 25329 (100%) | 'N' |
| `pode_balanca` | 25329 (100%) | 'N' |
| `pode_lote` | 25329 (100%) | 'N' |
| `pode_comissao` | 25329 (100%) | 'S' |
| `pode_lerpeso` | 25329 (100%) | 'N' |
| `pode_atualizarncm` | 25329 (100%) | 'S' |
| `datahora_cadastro` | 25329 (100%) | '2023-03-26 18:07:50' · '2022-09-22 18:07:50' · '2022-04-23 18:07:50' |
| `datahora_alteracao` | 25329 (100%) | '2023-12-01 18:10:35' · '2023-12-01 16:29:10' · '2023-12-01 16:46:19' |
| `qtd_embalagem` | 25329 (100%) | 1.000 |
| `tipo_produto` | 25329 (100%) | 'PRODUTO' |
| `ativo` | 25329 (100%) | '1' |
| `observacoes` | 25329 (100%) | '\nPRODUTO DE MIGRACAO: 2023-12-01 18:11:02' · '\nPRODUTO DE MIGRACAO: 2023-12-01 16:33:19' |
| `rms_med` | 25329 (100%) | ' .    .    .   - ' · '1.0497.0089.009-5' · '1.0497.0089.010-9' |
| `med_podeatualizar` | 25329 (100%) | 'S' |
| `trib_pissaida` | 25329 (100%) | '07' · '01' · '04' |
| `trib_cofinssaida` | 25329 (100%) | '07' · '01' · '04' |
| `trib_genero` | 25329 (100%) | '33' · '30' · '00' |
| `preco_venda` | 25296 (100%) | 75.000 · 86.000 · 178.000 |
| `codigo` | 25004 (99%) | '526061' · '163627' · '163619' |
| `codigo_barras` | 23499 (93%) | '3282770144475' · '7896094919259' · '7896094919266' |
| `preco_compra` | 20364 (80%) | 397.840 · 3.440 · 2.990 |
| `valor_compra` | 20364 (80%) | 397.840 · 3.440 · 2.990 |
| `preco_custo` | 20364 (80%) | 397.840 · 3.440 · 2.990 |
| `margem_lucro` | 19198 (76%) | 38.230 · 583.140 · 103.200 |
| `preco_venda2` | 12419 (49%) | 18.550 · 2.000 · 83.050 |
| `custo_medio` | 12321 (49%) | 55.000 · 2.640 · 2.990 |
| `preco_venda3` | 9234 (36%) | 20.130 · 1.500 · 78.090 |
| `trib_icmsaliqsaida` | 9210 (36%) | 20.000 · 27.000 · 12.000 |
| `descricao` | 6007 (24%) | 'ACIDO ACETILSALICILICO' · 'PASSIFLORA+PLUMERIA LANCIFOLIA+SALICILATO DE SODIO' · 'CALCIO+VITAMINA D' |
| `estoque` | 3116 (12%) | 1.000 · -1.000 · 4.000 |
| `referencia` | 2509 (10%) | '7857' · '412096' · '82538' |
| `trib_icmsaliqredbasecalcsaida` | 5 (0%) | 10.000 |
| `local` | 1 (0%) | '7891058022839' |
| `estoque_minimo` | 1 (0%) | 1.000 |
| `estoque_max` | 1 (0%) | 1.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`
 _(+23)_

### `ncm` — 20.923 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20923 (100%) | 1 · 2 · 3 |
| `codigo` | 20923 (100%) | '00000000' · '04022110' · '04090000' |
| `ativo` | 20923 (100%) | '1' |
| `aliquota_estadual` | 20916 (100%) | 15.000 · 10.000 · 20.000 |
| `vigenciainicio` | 20916 (100%) | '2023-08-20' |
| `vigenciafim` | 20916 (100%) | '2023-09-30' |
| `chave` | 20916 (100%) | '87CDAB' |
| `versao` | 20916 (100%) | '23.2.C' |
| `aliquota_nacional` | 20908 (100%) | 7.850 · 13.450 · 14.410 |
| `aliquota_internacional` | 20908 (100%) | 9.850 · 22.110 · 18.900 |
| `descricao` | 20587 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 962 (5%) | '01' · '05' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.318 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1318 (100%) | 1 · 2 · 3 |
| `cest` | 1318 (100%) | '0000000' · '0200400' · '0200600' |
| `ncm` | 1300 (99%) | '00000000' · '22072020' · '22082000' |
| `descricao` | 1251 (95%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aÃ§o; esponjas para limpeza, polimento |

### `fabricante` — 685 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 685 (100%) | 1 · 2 · 3 |
| `nome` | 685 (100%) | 'PADRAO' · '3M DO BRASIL' · '4711' |
| `datahora_alteracao` | 685 (100%) | '2023-07-06 09:38:33' · '2023-12-01 12:37:58' |
| `ativo` | 685 (100%) | '1' |

### `fornecedor` — 417 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 417 (100%) | 1 · 2 · 4 |
| `id_empresa` | 417 (100%) | 1 |
| `id_estado` | 417 (100%) | 14 · 20 · 16 |
| `id_cidade` | 417 (100%) | 184 · 1230 · 1644 |
| `tipo` | 417 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 417 (100%) | 'SEL' · 'Outros' |
| `nome` | 417 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NAZARIA DIST PROD FARM LTDA' |
| `fone` | 417 (100%) | '(  )     -   ' · '(  )    -    ' |
| `fax` | 417 (100%) | '(  )     -   ' · '(  )    -    ' |
| `ativo` | 417 (100%) | '1' |
| `obs` | 415 (100%) | 'TEL-1: 0842134004\nTEL-2: 0842134005\nTEL-3: \nFAX: \nMIGRA · 'TEL-1: \nTEL-2: \nTEL-3: \nFAX: \nMIGRACAO: 2023-12-01' · 'TEL-1: 0812243931\nTEL-2: 0812243931\nTEL-3: \nFAX: \nMIGRA |
| `cnpj_cpf` | 303 (73%) | '00.000.000/0000-00' · '07.224.991/0008-01' · '046.643.094-90' |
| `razao_social` | 280 (67%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NAZARIA DIST PROD FARM LTDA' |
| `endereco` | 189 (45%) | 'RUA DOS CAICOS' · 'RUA S.J. DO RIBAMAR, 223/227' · 'RUA POTENGI, 723' |
| `bairro` | 185 (44%) | 'SEM BAIRRO' · 'ALECRIM' · 'SAO JOSE' |
| `cep` | 179 (43%) | '59037700' · '50020310' · '59020' |
| `ie` | 104 (25%) | '202042197' · '024439703' · '200221345' |
| `numero` | 98 (24%) | '1620' · '3640' · '2034' |
| `email_site` | 22 (5%) | 'teste' · 'flaviocan@outlook.com' · 'ericka_domingos@yahoo.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 112 (100%) | 1 · 2 · 3 |
| `descricao` | 112 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 112 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 112 (100%) | '2023-07-06 09:38:33' · '2023-12-01 12:46:40' · '2023-12-01 18:05:35' |
| `ativo` | 112 (100%) | '1' |
| `nome` | 42 (38%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `subcategoria` — 107 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 107 (100%) | 1 · 2 · 3 |
| `id_categoria` | 107 (100%) | 1 |
| `nome` | 107 (100%) | 'PADRAO' · 'ABSORVENTE' · 'ACHE-GEN' |
| `datahora_alteracao` | 107 (100%) | '2023-07-06 09:38:33' · '2023-12-01 12:43:35' |
| `ativo` | 107 (100%) | 1 |

### `categoria` — 76 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 76 (100%) | 1 · 2 · 3 |
| `nome` | 76 (100%) | 'PADRAO' · 'ANTI-INFLAMATÃRIO' · 'EXPECTORANTE' |
| `pode_gourmet` | 76 (100%) | 'SIM' |
| `datahora_alteracao` | 76 (100%) | '2023-07-06 09:38:33' · '2023-12-01 18:04:52' · '2023-12-01 12:40:04' |
| `ativo` | 76 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `nome` | 16 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE |
| `uf` | 16 (100%) | 'PA' · 'MA' · 'RN' |
| `id_estado` | 16 (100%) | 14 · 10 · 20 |
| `id_ncm` | 16 (100%) | 1 |
| `id_cst` | 16 (100%) | 14 · 20 · 21 |
| `id_cfop` | 16 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 16 (100%) | 414 |
| `id_cfop_devolucao` | 16 (100%) | 23 |
| `id_cfop_transferencia` | 16 (100%) | 311 |
| `ncm` | 16 (100%) | '00000000' |
| `pis_saida` | 16 (100%) | '07' · '01' · '04' |
| `cofins_saida` | 16 (100%) | '07' · '01' · '04' |
| `datahora_alteracao` | 16 (100%) | '2023-07-06 09:38:33' · '2023-12-01 18:11:31' · '2023-12-01 16:44:59' |
| `ativo` | 16 (100%) | '1' |
| `genero` | 14 (88%) | '33' · '30' |
| `icms_observacao_fiscal` | 14 (88%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 4 (25%) | 20.000 · 27.000 |
| `ipi_cst` | 2 (12%) | '53' |
| `ipi_codigo_enquadramento` | 2 (12%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

