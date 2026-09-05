# Gabarito — Genius

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `genius` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GENIUS` |
| Script de mapeamento | `2 - GENIUS.txt` |
| Script de mapeamento | `2 - SCRIPT EXCEL - 1.txt` |
| Script de mapeamento | `2 - SCRIPT EXCEL - 2.txt` |
| Script de mapeamento | `2 - SCRIPT EXCEL - 3.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 10.791 |
| `ncm` | 10.476 |
| `ajusteestoque` | 6.488 |
| `estoque` | 6.488 |
| `estoquesaldo` | 6.488 |
| `cest` | 1.258 |
| `fornecedor` | 231 |
| `unidade` | 41 |
| `cliente` | 36 |
| `grupotributacao` | 10 |
| **TOTAL** | **42.307** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 10.791 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10791 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 10791 (100%) | '00001' · '00002' · '00003' |
| `nome` | 10791 (100%) | 'LAMEIRA PEQUENA ASA 15CM' · 'TAMPA DE TANQUE TITAN 82 91 AUTOTEC' · 'VALVULA TITAN 02 08 ADMISSAO BHD' |
| `id_grupotributacao` | 10791 (100%) | 9 · 4 · 5 |
| `id_categoria` | 10791 (100%) | 1 |
| `id_cfop` | 10791 (100%) | 355 · 289 |
| `id_cst` | 10791 (100%) | 21 · 14 |
| `id_ncm` | 10791 (100%) | 199 · 1 · 39 |
| `id_cest` | 10791 (100%) | 1 · 13 · 3 |
| `id_fabricante` | 10791 (100%) | 1 |
| `id_fornecedor` | 10791 (100%) | 171 · 3 · 4 |
| `id_unidade` | 10791 (100%) | 41 · 2 · 37 |
| `id_subcategoria` | 10791 (100%) | 1 |
| `id_empresa` | 10791 (100%) | 1 |
| `pode_desconto` | 10791 (100%) | 'S' |
| `pode_fracionado` | 10791 (100%) | 'N' |
| `pode_balanca` | 10791 (100%) | 'N' |
| `pode_lote` | 10791 (100%) | 'N' |
| `pode_comissao` | 10791 (100%) | 'S' |
| `pode_lerpeso` | 10791 (100%) | 'N' |
| `pode_atualizarncm` | 10791 (100%) | 'S' |
| `datahora_cadastro` | 10791 (100%) | '2023-08-04 17:15:43' |
| `datahora_alteracao` | 10791 (100%) | '2023-08-04 17:15:44' · '2023-08-04 17:36:01' |
| `qtd_embalagem` | 10791 (100%) | 1.000 |
| `tipo_produto` | 10791 (100%) | 'PRODUTO' |
| `ativo` | 10791 (100%) | '1' |
| `observacoes` | 10791 (100%) | '\nPRODUTO DE MIGRACAO: 2023-08-04 17:33:34' |
| `rms_med` | 10791 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 10791 (100%) | 'S' |
| `trib_pissaida` | 10791 (100%) | '07' · '01' · '04' |
| `trib_cofinssaida` | 10791 (100%) | '07' · '01' · '04' |
| `trib_genero` | 10791 (100%) | '87' · '00' · '40' |
| `preco_venda` | 10790 (100%) | 7.500 · 27.000 · 15.000 |
| `preco_compra` | 10785 (100%) | 3.000 · 9.900 · 3.500 |
| `valor_compra` | 10785 (100%) | 3.000 · 9.900 · 3.500 |
| `preco_custo` | 10785 (100%) | 3.000 · 9.900 · 3.500 |
| `estoque_minimo` | 10736 (99%) | 2.000 · 1.000 · 5.000 |
| `margem_lucro` | 10728 (99%) | 150.000 · 172.730 · 328.570 |
| `preco_venda2` | 10539 (98%) | 5.000 · 16.000 · 10.000 |
| `margem_lucro2` | 10284 (95%) | 66.670 · 61.620 · 185.710 |
| `custo_medio` | 9275 (86%) | 9.450 · 3.500 · 7.340 |
| `estoque` | 6488 (60%) | 1.000 · 3.000 · 108.000 |
| `preco_antigo` | 6430 (60%) | 7.000 · 23.000 · 12.000 |
| `local` | 1020 (9%) | '8-E' · '40-B' · '18-B' |
| `referencia` | 254 (2%) | '11' · '13' · '19' |
| `preco_venda3` | 29 (0%) | 5.000 · 1.000 · 25.000 |
| `margem_lucro3` | 29 (0%) | 109.210 · 4.060 · 31.720 |
| `preco_promocao` | 16 (0%) | 11.500 · 6.900 · 169.900 |
| `comissao` | 4 (0%) | 40.000 · 6.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `codigo_barras`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`
 _(+23)_

### `ncm` — 10.476 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10476 (100%) | 1 · 2 · 3 |
| `codigo` | 10476 (100%) | '00000000' · '01012100' · '01019000' |
| `ativo` | 10476 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 28.000 · 19.000 · 12.000 |
| `vigenciainicio` | 10458 (100%) | '2023-05-20' |
| `vigenciafim` | 10458 (100%) | '2023-06-30' |
| `chave` | 10458 (100%) | 'FADD79' |
| `versao` | 10458 (100%) | '23.1.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.500 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 16.440 |
| `descricao` | 10258 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'ASININOS' |
| `ex` | 481 (5%) | '01' · '10' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 6.488 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6488 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6488 (100%) | 1 |
| `id_localestoque` | 6488 (100%) | 1 |
| `id_produto` | 6488 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 6488 (100%) | 1 |
| `estoque_desejado` | 6488 (100%) | 1.000 · 3.000 · 108.000 |
| `diferenca` | 6488 (100%) | 1.000 · 3.000 · 108.000 |
| `data_hora` | 6488 (100%) | '2023-08-04 17:19:12' |
| `obs` | 6488 (100%) | 'MIGRACAO' |
| `status` | 6488 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 6.488 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6488 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6488 (100%) | 1 |
| `id_localestoque` | 6488 (100%) | 1 |
| `id_controle` | 6488 (100%) | 1 · 2 · 3 |
| `id_produto` | 6488 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 6488 (100%) | 1.000 · 3.000 · 108.000 |
| `data_hora` | 6488 (100%) | '2023-08-04 17:19:12' |
| `operacao` | 6488 (100%) | 'E' |
| `tipo` | 6488 (100%) | 'AE' |
| `descricao_tipo` | 6488 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 6488 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 6.488 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6488 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6488 (100%) | 1 |
| `id_produto` | 6488 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 6488 (100%) | 1 |
| `quantidade` | 6488 (100%) | 1.000 · 3.000 · 108.000 |
| `datahora_alteracao` | 6488 (100%) | '2023-08-04 17:19:12' |

### `cest` — 1.258 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1258 (100%) | 1 · 2 · 3 |
| `cest` | 1258 (100%) | '0000000' · '0100100' · '0100700' |
| `ncm` | 1258 (100%) | '00000000' · '38151210' · '40169300' |
| `descricao` | 1258 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Juntas, gaxetas e outros elementos com funaao semelhante de |

### `fornecedor` — 231 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 231 (100%) | 1 · 2 · 3 |
| `id_empresa` | 231 (100%) | 1 |
| `id_estado` | 231 (100%) | 14 · 5 · 17 |
| `id_cidade` | 231 (100%) | 184 · 1940 · 1964 |
| `tipo` | 231 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 231 (100%) | 'SEL' · 'Outros' |
| `nome` | 231 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'VESLAM ATACADO' |
| `fone` | 231 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `fax` | 231 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `ativo` | 231 (100%) | '1' |
| `obs` | 229 (99%) | 'Contato: NILSON\nStatus: BOM\nFone-1: 75999784374\nFone-2:  · 'Contato: ROBERTO\nStatus: BOM\nFone-1: 75981785252\nFone-2: · 'Contato: ROBERTO\nStatus: BOM\nFone-1: 75-3271-2831/ 1837\n |
| `bairro` | 86 (37%) | 'SEM BAIRRO' · 'CENTRO' · 'BR-116' |
| `cep` | 85 (37%) | '44010020' · '44060001' · '48500000' |
| `endereco` | 84 (36%) | 'AV. PRESIDENTE DUTRA - 252' · 'ROD. BR 324 - LOTE 1A - QUADRA B;' · 'AV. RENATO CAMPOS N1544-B' |
| `cnpj_cpf` | 77 (33%) | '00.000.000/0000-00' · '14.164.164/0001-69' · '14.078.273/0001-63' |
| `razao_social` | 75 (32%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'VESLAM' |
| `ie` | 70 (30%) | '04586511NO' · '31127079NO' · '64609323NO' |
| `numero` | 49 (21%) | '032' · '114' · '255' |
| `email_site` | 14 (6%) | 'veslam@veloxmail.com.br' · 'unimax@uniÃ£obahia.com.br' · 'MOTOPEL@MOTOPEL.COM.BR' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 41 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 41 (100%) | 1 · 2 · 3 |
| `descricao` | 41 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 41 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 41 (100%) | '2023-07-06 09:38:33' · '2023-08-04 16:26:51' |
| `ativo` | 41 (100%) | '1' |
| `nome` | 26 (63%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 36 (100%) | '9' |
| `nome` | 36 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'AJUSTE DE ESTOQUE' |
| `ativo` | 36 (100%) | '1' |
| `tipo` | 36 (100%) | 'F' |
| `id_pais` | 36 (100%) | 34 |
| `id_estado` | 36 (100%) | 22 · 5 |
| `id_cidade` | 36 (100%) | 51 · 1943 · 2051 |
| `id_estado2` | 36 (100%) | 22 · 5 |
| `id_cidade2` | 36 (100%) | 51 · 1943 · 2051 |
| `id_empresa` | 36 (100%) | 1 |
| `data_cadastro` | 36 (100%) | '2019-09-25' · '2006-06-20' · '2023-08-04' |
| `pode_aprazo` | 36 (100%) | 'S' |
| `pode_cartacobranca` | 36 (100%) | 'S' |
| `tabela_preco` | 36 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 36 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 36 (100%) | '(  )    -    ' |
| `obs` | 34 (94%) | 'Status: BOM\nFone-1: 32472645\nFone-2: \nFax: \nCel: \nMigr · 'Status: BOM\nFone-1: \nFone-2: \nFax: \nCel: \nMigracao: 20 · 'Status: \nFone-1: \nFone-2: \nFax: \nCel: \nMigracao: 2023- |
| `avalista_cpf` | 33 (92%) | '   .   .   -  ' |
| `avalista_fone` | 33 (92%) | '(  )    -    ' |
| `numero` | 33 (92%) | 'SN' · '209' · '122' |
| `bairro` | 16 (44%) | 'CENTRO' · 'ZONA RURAL' · 'PEDRAO' |
| `endereco` | 15 (42%) | 'RUA C. MARTINS' · 'CIDADE NOVA' · 'FAZENDA PIRIQUITO' |
| `cep` | 14 (39%) | '44255000' |
| `cpf_cnpj` | 13 (36%) | '00000000000' · '22222222222' · '11111111111' |
| `apelido_adi` | 12 (33%) | 'LU' · 'DANIEL' · 'CARLINHOS' |
| `sexo_adi` | 5 (14%) | ' ' |
| `estcivil_adi` | 5 (14%) | ' ' |
| `datahora_alteracao` | 5 (14%) | '2023-07-06 09:38:33' · '2023-08-04 17:32:02' · '2023-08-04 17:32:04' |
| `limite_credito` | 4 (11%) | 50.000 · 150.000 |
| `referencia` | 4 (11%) | 'PPROXIMO A GALERIA' · 'PROXIMO A CASA DE FARINHA COMUNITARIA' · 'PROXIMO AO BAR DE TEXEIRA' |
| `nascimento_adi` | 4 (11%) | '1970-08-06' · '1972-06-22' · '1985-06-12' |
| `rg` | 4 (11%) | '0000000000' · '525.769.595.15' · '093.514.815 68' |
| `mae_adi` | 2 (6%) | 'MARIA ANJELICA' · 'MARILENE RODRIGUES DA SILVA ' |
| `pai_adi` | 1 (3%) | 'RENILTON ALVES DOS SANTOS' |

_Sempre vazias:_ `ie`, `im`, `razao_social`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+34)_

### `grupotributacao` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE |
| `uf` | 10 (100%) | 'PA' · 'BA' |
| `id_estado` | 10 (100%) | 14 · 5 |
| `id_ncm` | 10 (100%) | 1 |
| `id_cst` | 10 (100%) | 14 · 21 |
| `id_cfop` | 10 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 10 (100%) | 414 |
| `id_cfop_devolucao` | 10 (100%) | 23 |
| `id_cfop_transferencia` | 10 (100%) | 311 |
| `ncm` | 10 (100%) | '00000000' |
| `pis_saida` | 10 (100%) | '07' · '01' · '04' |
| `cofins_saida` | 10 (100%) | '07' · '01' · '04' |
| `datahora_alteracao` | 10 (100%) | '2023-07-06 09:38:33' · '2023-08-04 17:31:35' |
| `ativo` | 10 (100%) | '1' |
| `genero` | 9 (90%) | '61' · '65' · '87' |
| `icms_observacao_fiscal` | 9 (90%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (10%) | '53' |
| `ipi_codigo_enquadramento` | 1 (10%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

