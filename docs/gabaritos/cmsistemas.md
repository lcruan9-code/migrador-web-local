# Gabarito — CM Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `cmsistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\CM SISTEMAS` |
| Script de mapeamento | `1 - SCRIPT NOVO.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.458 |
| `produto` | 4.660 |
| `cliente` | 1.517 |
| `cest` | 1.264 |
| `fornecedor` | 106 |
| `fabricante` | 80 |
| `unidade` | 48 |
| `grupotributacao` | 7 |
| `categoria` | 4 |
| `subcategoria` | 4 |
| **TOTAL** | **18.148** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.458 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10458 (100%) | 1 · 2 · 3 |
| `codigo` | 10458 (100%) | '00000000' · '39211900' · '39234000' |
| `aliquota_estadual` | 10458 (100%) | 20.000 · 14.000 · 18.000 |
| `vigenciainicio` | 10458 (100%) | '2023-08-20' |
| `vigenciafim` | 10458 (100%) | '2023-09-30' |
| `chave` | 10458 (100%) | '87CDAB' |
| `versao` | 10458 (100%) | '23.2.C' |
| `ativo` | 10458 (100%) | '1' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 17.630 · 16.230 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 24.960 · 23.970 |
| `descricao` | 10358 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '10' · '03' · '01' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 4.660 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4660 (100%) | 356 · 431 · 752 |
| `nome` | 4660 (100%) | 'ETIQUETADEIRA' · 'AP ALCA AMERICANO RETA 3/5' · 'AGULHA DUPLA 11' |
| `id_grupotributacao` | 4660 (100%) | 3 · 6 · 2 |
| `id_categoria` | 4660 (100%) | 2 · 4 · 1 |
| `id_cfop` | 4660 (100%) | 289 · 355 |
| `id_cst` | 4660 (100%) | 14 · 21 · 13 |
| `id_ncm` | 4660 (100%) | 29 · 79 · 25 |
| `id_cest` | 4660 (100%) | 1 · 2 · 6 |
| `id_fabricante` | 4660 (100%) | 1 |
| `id_fornecedor` | 4660 (100%) | 3 · 35 · 65 |
| `id_unidade` | 4660 (100%) | 1 · 46 · 16 |
| `id_subcategoria` | 4660 (100%) | 2 · 4 · 1 |
| `id_empresa` | 4660 (100%) | 1 |
| `pode_desconto` | 4660 (100%) | 'S' |
| `pode_fracionado` | 4660 (100%) | 'N' · 'S' |
| `pode_balanca` | 4660 (100%) | 'N' |
| `pode_lote` | 4660 (100%) | 'N' |
| `pode_comissao` | 4660 (100%) | 'S' |
| `pode_lerpeso` | 4660 (100%) | 'N' |
| `pode_atualizarncm` | 4660 (100%) | 'S' |
| `datahora_cadastro` | 4660 (100%) | '2021-07-26 15:22:25' · '2021-08-02 15:22:25' · '2021-08-27 15:22:25' |
| `datahora_alteracao` | 4660 (100%) | '2023-09-25 16:00:44' · '2023-09-25 16:08:41' |
| `qtd_embalagem` | 4660 (100%) | 46.000 · 49.000 · 52.000 |
| `tipo_produto` | 4660 (100%) | 'PRODUTO' |
| `ativo` | 4660 (100%) | '1' |
| `observacoes` | 4660 (100%) | '\nPRODUTO DE MIGRACAO: 2023-09-25 16:01:16' |
| `rms_med` | 4660 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 4660 (100%) | 'S' |
| `trib_pissaida` | 4660 (100%) | '49' |
| `trib_cofinssaida` | 4660 (100%) | '49' |
| `trib_genero` | 4660 (100%) | '58' · '84' · '56' |
| `trib_icmsaliqsaida` | 4637 (100%) | 19.000 · 109.000 · 519.000 |
| `preco_venda` | 4488 (96%) | 32.500 · 85.000 · 16.900 |
| `preco_compra` | 4401 (94%) | 6.983 · 45.000 · 11.590 |
| `valor_compra` | 4401 (94%) | 6.983 · 45.000 · 11.590 |
| `preco_custo` | 4401 (94%) | 6.983 · 45.000 · 11.590 |
| `custo_medio` | 4246 (91%) | 6.590 · 9.325 · 3.513 |
| `estoque` | 3907 (84%) | 40.000 · 48.000 · 45.000 |
| `margem_lucro` | 3676 (79%) | 365.420 · 88.890 · 45.820 |
| `codigo_barras` | 3092 (66%) | '0000000000017' · '0000000000024' · '7896785444992' |
| `referencia` | 1775 (38%) | '20000431' · '7896785444992' · '20001018' |
| `codigo` | 1424 (31%) | '7258' · '7' · 'XD083005' |
| `trib_ipialiqsaida` | 239 (5%) | 15.000 · 5.000 · 12.000 |
| `peso_bruto` | 2 (0%) | 75.000 |
| `peso_liquido` | 2 (0%) | 75.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+27)_

### `cliente` — 1.517 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1517 (100%) | 1 · 2 · 10 |
| `ie_indicador` | 1517 (100%) | '9' |
| `nome` | 1517 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'DICA DE CADASTRO DE CLIENTES' |
| `tipo` | 1517 (100%) | 'F' · 'J' |
| `id_pais` | 1517 (100%) | 34 |
| `id_estado` | 1517 (100%) | 22 · 7 · 19 |
| `id_cidade` | 1517 (100%) | 51 · 5564 · 3187 |
| `id_estado2` | 1517 (100%) | 22 · 7 · 19 |
| `id_cidade2` | 1517 (100%) | 51 · 5564 · 3187 |
| `id_empresa` | 1517 (100%) | 1 |
| `data_cadastro` | 1517 (100%) | '2019-09-25' · '2012-05-07' · '2010-04-30' |
| `pode_aprazo` | 1517 (100%) | 'S' |
| `pode_cartacobranca` | 1517 (100%) | 'S' |
| `tabela_preco` | 1517 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1517 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1517 (100%) | '(  )    -    ' |
| `ativo` | 1516 (100%) | '1' |
| `numero` | 1515 (100%) | 'SN' |
| `obs` | 1515 (100%) | 'TEL: \nFAX: \nCEL: \nCONTATO: \nTEL CONTT: \nMIGRACAO: 2023 · 'TEL: 00098484241\nFAX: \nCEL: \nCONTATO: \nTEL CONTT: \nMIG · 'TEL: 02227220476\nFAX: \nCEL: \nCONTATO: MILLENA\nTEL CONTT |
| `numero_cartao` | 1515 (100%) | '1' · '2' · '3' |
| `avalista_cpf` | 1514 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1514 (100%) | '(  )    -    ' |
| `bairro` | 1426 (94%) | 'SAO JOSE' · 'ROSARIO' · 'LEOPOLDINA' |
| `endereco` | 1421 (94%) | 'TRAVESSA LIRIO 2' · 'RUA CARLOS DE LACERDA 771' · 'RUA PASTOR LEOBONO GUIMARAES' |
| `cpf_cnpj` | 1383 (91%) | '00000000000' · '01754422748' · '07202493764' |
| `cep` | 1272 (84%) | '28100000' · '28051290' · '28735000' |
| `rg` | 976 (64%) | '080712003' · '111267860' · '3930918' |
| `nascimento_adi` | 425 (28%) | '1968-01-31' · '1978-02-14' · '1928-08-30' |
| `razao_social` | 223 (15%) | 'IBRADS. INST. BRASILEIRO PARA O DES' · 'KF CONFECCOES DE ROUPAS LTDA' · 'R.L. INDUSTRIA E COMERCIO E S. LTDA' |
| `email_adi` | 219 (14%) | 'fiscalleonardo@yahoo.com.br' · 'lfl33@ hotmail.com' · 'tutucoelilica@ig.com.br' |
| `ie` | 121 (8%) | '79164356' · '79576450' · '79380857' |
| `referencia` | 73 (5%) | 'COND TOTAL VILLE' · 'RESIDENCIAL' · '2 ANDAR ED SALETE' |
| `orgao` | 11 (1%) | ' IFP RJ' · 'ISENTO' · '..-' |
| `limite_credito` | 6 (0%) | 6750.000 · 1500.000 · 1000.000 |
| `sexo_adi` | 5 (0%) | ' ' |
| `estcivil_adi` | 5 (0%) | ' ' |
| `datahora_alteracao` | 5 (0%) | '2023-07-06 09:38:33' · '2023-09-25 16:07:48' · '2023-09-25 16:07:51' |
| `endereco2` | 2 (0%) | 'CAPITAO TAVARES 120' · 'GERALDINO SOARES DE SOUZA 29' |
| `bairro2` | 2 (0%) | 'DISTRITO SAO JOA DO PARAISO' · 'JOCKEY CLUB' |
| `im` | 1 (0%) | '113242' |
| `referencia2` | 1 (0%) | 'BORDADOS E CIA' |

_Sempre vazias:_ `telefone`, `tel_comercial`, `fax`, `numero2`, `cep2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`
 _(+28)_

### `cest` — 1.264 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1264 (100%) | 1 · 2 · 3 |
| `cest` | 1264 (100%) | '0000000' · '0100100' · '0109100' |
| `ncm` | 1264 (100%) | '00000000' · '38151210' · '84123110' |
| `descricao` | 1263 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Cilindros pneumaticos' |

### `fornecedor` — 106 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 106 (100%) | 1 · 2 · 3 |
| `id_empresa` | 106 (100%) | 1 |
| `id_estado` | 106 (100%) | 14 · 7 · 24 |
| `id_cidade` | 106 (100%) | 184 · 5564 · 3896 |
| `tipo` | 106 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 106 (100%) | 'SEL' · 'Outros' |
| `nome` | 106 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `cnpj_cpf` | 106 (100%) | '00.000.000/0000-00' · '61.408.514/0007-60' · '00.139.737/0002-70' |
| `fone` | 106 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 106 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 106 (100%) | '1' |
| `obs` | 104 (98%) | 'TEL: \nFAX: \nCONTATO: \nTEL CONTT: \nMIGRACAO: 2023-09-25' · 'TEL: 01133580200\nFAX: 01133580202\nCONTATO: \nTEL CONTT: \ · 'TEL: 08000352003\nFAX: \nCONTATO: \nTEL CONTT: \nMIGRACAO:  |
| `bairro` | 103 (97%) | 'SEM BAIRRO' · 'RUA DA GRAAA 587' · 'ORLANDO ALVES PEREIRA 194' |
| `razao_social` | 102 (96%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `endereco` | 101 (95%) | 'RUA DA GRAAA 587' · 'ORLANDO ALVES PEREIRA 194' · 'AV CEM S/N#' |
| `ie` | 98 (92%) | '149922756110' · '4729088590016' · '082610746' |
| `cep` | 96 (91%) | '01125001' · '37120000' · '29161384' |
| `email_site` | 60 (57%) | 'rita.silva@mundial.com' · 'esmattos@singer.com.br' · 'fiscalleonardo@yahoo.com.br' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `fabricante` — 80 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 80 (100%) | 1 · 2 · 3 |
| `nome` | 80 (100%) | 'PADRAO' · 'LINHANYL PARAGUAAU S/A' · 'ETILUX INDUSTRIA E COMERCIO LTDA' |
| `datahora_alteracao` | 80 (100%) | '2023-07-06 09:38:33' · '2023-09-25 11:41:06' |
| `ativo` | 80 (100%) | '1' |

### `unidade` — 48 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 48 (100%) | 1 · 2 · 3 |
| `descricao` | 48 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 48 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 48 (100%) | '2023-07-06 09:38:33' · '2023-09-25 12:28:43' |
| `ativo` | 48 (100%) | '1' |
| `nome` | 33 (69%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGE |
| `uf` | 7 (100%) | 'PA' · 'RJ' |
| `id_estado` | 7 (100%) | 14 · 19 |
| `id_ncm` | 7 (100%) | 1 |
| `id_cst` | 7 (100%) | 14 · 13 · 15 |
| `id_cfop` | 7 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 7 (100%) | 414 |
| `id_cfop_devolucao` | 7 (100%) | 23 |
| `id_cfop_transferencia` | 7 (100%) | 311 |
| `ncm` | 7 (100%) | '00000000' |
| `pis_saida` | 7 (100%) | '07' · '49' |
| `cofins_saida` | 7 (100%) | '07' · '49' |
| `datahora_alteracao` | 7 (100%) | '2023-07-06 09:38:33' · '2023-09-25 16:06:18' |
| `ativo` | 7 (100%) | '1' |
| `genero` | 6 (86%) | '58' |
| `icms_saida_aliquota` | 6 (86%) | 19.000 |
| `icms_observacao_fiscal` | 6 (86%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (14%) | '53' |
| `ipi_codigo_enquadramento` | 1 (14%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'PADRAO' · 'AGULHAS ' · 'LOOPER' |
| `pode_gourmet` | 4 (100%) | 'SIM' |
| `datahora_alteracao` | 4 (100%) | '2023-07-06 09:38:33' · '2023-09-25 12:24:20' |
| `ativo` | 4 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `subcategoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_categoria` | 4 (100%) | 1 |
| `nome` | 4 (100%) | 'PADRAO' · 'AGULHAS ' · 'LOOPER' |
| `datahora_alteracao` | 4 (100%) | '2023-07-06 09:38:33' · '2023-09-25 11:34:20' |
| `ativo` | 4 (100%) | 1 |

