# Gabarito — Shoficina

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `shoficina` |
| Grupo / origem | access |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SHOFICINA` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - senha - !(&&!!)&.txt` |
| Script de mapeamento | `SCRIPT EXCEL SIMPLES.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.584 |
| `produto` | 7.986 |
| `cliente` | 4.554 |
| `ajusteestoque` | 4.140 |
| `estoque` | 4.140 |
| `estoquesaldo` | 4.140 |
| `cest` | 1.166 |
| `fornecedor` | 1.059 |
| `categoria` | 322 |
| `fabricante` | 241 |
| `unidade` | 50 |
| `grupotributacao` | 7 |
| **TOTAL** | **38.389** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.584 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10584 (100%) | 1 · 2 · 3 |
| `codigo` | 10584 (100%) | '00000000' · '12145222' · '12536988' |
| `ativo` | 10584 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 20.000 · 2.000 · 8.800 |
| `vigenciainicio` | 10458 (99%) | '2023-05-20' |
| `vigenciafim` | 10458 (99%) | '2023-06-30' |
| `chave` | 10458 (99%) | 'FADD79' |
| `versao` | 10458 (99%) | '23.1.F' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 15.500 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 20.690 · 11.280 |
| `descricao` | 10238 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '03' · '01' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 7.986 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7986 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 7986 (100%) | '2' · '4' · '5' |
| `nome` | 7986 (100%) | 'FILTRO AR F4000' · 'FILTRO AR PRIMARIO MICRO ÃNIBUS/MOT/CUMMINS ISF VOLARE/8.1 · 'CANO INJ BESTA/KIA 2.2 2CIL AA' |
| `id_grupotributacao` | 7986 (100%) | 3 · 4 · 2 |
| `id_categoria` | 7986 (100%) | 133 · 61 · 239 |
| `id_cfop` | 7986 (100%) | 289 |
| `id_cst` | 7986 (100%) | 14 · 15 · 13 |
| `id_ncm` | 7986 (100%) | 282 · 1 · 165 |
| `id_cest` | 7986 (100%) | 1 · 16 · 12 |
| `id_fabricante` | 7986 (100%) | 185 · 58 · 1 |
| `id_fornecedor` | 7986 (100%) | 1 |
| `id_unidade` | 7986 (100%) | 16 · 1 · 17 |
| `id_subcategoria` | 7986 (100%) | 1 |
| `id_empresa` | 7986 (100%) | 1 |
| `pode_desconto` | 7986 (100%) | 'S' |
| `pode_fracionado` | 7986 (100%) | 'N' · 'S' |
| `pode_balanca` | 7986 (100%) | 'N' |
| `pode_lote` | 7986 (100%) | 'N' |
| `pode_comissao` | 7986 (100%) | 'S' |
| `pode_lerpeso` | 7986 (100%) | 'N' |
| `pode_atualizarncm` | 7986 (100%) | 'S' |
| `datahora_cadastro` | 7986 (100%) | '2013-02-22 09:33:30' · '2014-08-04 09:33:30' · '2014-04-29 09:33:30' |
| `datahora_alteracao` | 7986 (100%) | '2023-08-16 09:58:51' · '2023-08-16 10:45:01' |
| `qtd_embalagem` | 7986 (100%) | 1.000 |
| `tipo_produto` | 7986 (100%) | 'PRODUTO' |
| `ativo` | 7986 (100%) | '1' |
| `observacoes` | 7986 (100%) | '\nPRODUTO DE MIGRACAO: 2023-08-16 09:59:26' |
| `rms_med` | 7986 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 7986 (100%) | 'S' |
| `trib_pissaida` | 7986 (100%) | '07' |
| `trib_cofinssaida` | 7986 (100%) | '07' |
| `trib_genero` | 7986 (100%) | '87' · '00' · '84' |
| `preco_venda` | 7811 (98%) | 90.000 · 180.000 · 84.000 |
| `preco_compra` | 7630 (96%) | 32.190 · 100.000 · 35.000 |
| `valor_compra` | 7630 (96%) | 32.190 · 100.000 · 35.000 |
| `preco_custo` | 7630 (96%) | 32.190 · 100.000 · 35.000 |
| `margem_lucro` | 7595 (95%) | 179.590 · 80.000 · 140.000 |
| `local` | 4744 (59%) | 'A' · 'H' · 'I' |
| `descricao` | 4230 (53%) | '9/16X7/8' · '17,0 X 2,0' · '7X1X15' |
| `estoque` | 4146 (52%) | 3.000 · 6.000 · 1.000 |
| `referencia` | 3485 (44%) | '7379' · '7613' · '2554' |
| `preco_venda2` | 685 (9%) | 16.720 · 4.776 · 6.336 |
| `margem_lucro2` | 657 (8%) | 0.970 · 140.000 · 64.690 |
| `preco_venda3` | 169 (2%) | 290.000 · 90.500 · 188.000 |
| `margem_lucro3` | 151 (2%) | 141.670 · 115.480 · 224.140 |
| `estoque_minimo` | 50 (1%) | 6.000 · 18.000 · 1.000 |
| `estoque_max` | 46 (1%) | 16.000 · 12.000 · 30.000 |
| `codigo_barras` | 7 (0%) | '7891009112183' · '7891009128993' · '7891009123615' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`
 _(+24)_

### `cliente` — 4.554 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4554 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 4554 (100%) | '9' |
| `nome` | 4554 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'OF CARBULEIVA' |
| `ativo` | 4554 (100%) | '1' |
| `tipo` | 4554 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 4554 (100%) | 34 |
| `id_estado` | 4554 (100%) | 22 · 23 · 1 |
| `id_cidade` | 4554 (100%) | 51 · 139 · 142 |
| `id_estado2` | 4554 (100%) | 22 · 23 · 1 |
| `id_cidade2` | 4554 (100%) | 51 · 139 · 142 |
| `id_empresa` | 4554 (100%) | 1 |
| `data_cadastro` | 4554 (100%) | '2019-09-25' · '2012-03-20' · '2012-05-03' |
| `pode_aprazo` | 4554 (100%) | 'S' |
| `pode_cartacobranca` | 4554 (100%) | 'S' |
| `tabela_preco` | 4554 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 4554 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 4554 (100%) | '(  )    -    ' |
| `obs` | 4552 (100%) | 'OBS: \nTELEFONE: (95)3625-3735\nCONTATO: \nCELULAR: \nMIGRA · 'OBS: st@tjrr.jus.br\nTELEFONE: (95)3198-2800\nCONTATO: \nCE · 'OBS: ASSILAN - GERENTE      /   MOTORISTA PEDRO 9133-0889\r |
| `avalista_cpf` | 4548 (100%) | '   .   .   -  ' |
| `avalista_fone` | 4548 (100%) | '(  )    -    ' |
| `endereco` | 3392 (74%) | 'AVENIDA VENEZUELA' · 'PRACA DO CENTRO CIVICO' · 'AVENIDA GENERAL ATAIDE TEIVE' |
| `bairro` | 3250 (71%) | 'PRICUMA' · 'CENTRO' · 'DR SILVIO BOTELHO' |
| `numero` | 3009 (66%) | '1121' · '296' · '6738' |
| `cpf_cnpj` | 1843 (40%) | '00000000000' · '34812669000108' · '04084519000156' |
| `cep` | 997 (22%) | '69301380' · '69314382' · '69300000' |
| `email_adi` | 820 (18%) | 'st@tjrr.jus.br' · 'comercial_nh@technet.com.br' · 'nordiesel@uol.com.br' |
| `rg` | 771 (17%) | '128545' · '236976' · '137241' |
| `razao_social` | 629 (14%) | 'TRIBUNAL DE JUSTICA DO ESTADO DE RORAIMA' · 'I R LELES' · 'MADEIREIRA VALE VERDE LTDA' |
| `ie` | 506 (11%) | 'ISENTO' · '240096180' · '24.013273 6' |
| `referencia` | 315 (7%) | 'GALPAO 01' · 'A' · 'KM 142' |
| `fax` | 182 (4%) | '(95)99126-0690' · '(92)98128-5552' · '(95)99118-1804' |
| `im` | 22 (0%) | '3442179' · '0328308' · '9847138' |
| `nascimento_adi` | 17 (0%) | '1983-12-11' · '1978-03-03' · '2012-05-25' |
| `sexo_adi` | 8 (0%) | ' ' |
| `estcivil_adi` | 8 (0%) | ' ' |
| `datahora_alteracao` | 8 (0%) | '2023-07-06 09:38:33' · '2023-08-16 10:41:04' · '2023-08-16 10:40:59' |

_Sempre vazias:_ `telefone`, `tel_comercial`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+33)_

### `ajusteestoque` — 4.140 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4140 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4140 (100%) | 1 |
| `id_localestoque` | 4140 (100%) | 1 |
| `id_produto` | 4140 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 4140 (100%) | 1 |
| `estoque_desejado` | 4140 (100%) | 3.000 · 6.000 · 1.000 |
| `diferenca` | 4140 (100%) | 3.000 · 6.000 · 1.000 |
| `data_hora` | 4140 (100%) | '2023-08-16 09:59:34' |
| `obs` | 4140 (100%) | 'MIGRACAO' |
| `status` | 4140 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 4.140 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4140 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4140 (100%) | 1 |
| `id_localestoque` | 4140 (100%) | 1 |
| `id_controle` | 4140 (100%) | 1 · 2 · 3 |
| `id_produto` | 4140 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 4140 (100%) | 3.000 · 6.000 · 1.000 |
| `data_hora` | 4140 (100%) | '2023-08-16 09:59:34' |
| `operacao` | 4140 (100%) | 'E' |
| `tipo` | 4140 (100%) | 'AE' |
| `descricao_tipo` | 4140 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4140 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.140 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4140 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4140 (100%) | 1 |
| `id_produto` | 4140 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 4140 (100%) | 1 |
| `quantidade` | 4140 (100%) | 3.000 · 6.000 · 1.000 |
| `datahora_alteracao` | 4140 (100%) | '2023-08-16 09:59:34' |

### `cest` — 1.166 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1166 (100%) | 1 · 2 · 3 |
| `cest` | 1166 (100%) | '0000000' · '0100600' · '0100700' |
| `ncm` | 1166 (100%) | '00000000' · '40103' · '40169300' |
| `descricao` | 1166 (100%) | 'PADRAO' · 'Correias de transmissao de borracha vulcanizada, de mataria · 'Juntas, gaxetas e outros elementos com funaao semelhante de |

### `fornecedor` — 1.059 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1059 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1059 (100%) | 1 |
| `id_estado` | 1059 (100%) | 14 · 23 · 1 |
| `id_cidade` | 1059 (100%) | 184 · 139 · 112 |
| `tipo` | 1059 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 1059 (100%) | 'SEL' · 'Outros' |
| `nome` | 1059 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DIST BOSCH - POLIPECAS' |
| `fone` | 1059 (100%) | '(  )     -   ' · '(11)3644-3388' · '(11)3155-5114' |
| `fax` | 1059 (100%) | '(  )     -   ' · '(11)3831-2619' · '(92)3301-9400' |
| `ativo` | 1059 (100%) | '1' |
| `obs` | 1057 (100%) | 'OBS: CELULAR RICARDO 11-6138-4310\r\nVENDEDOR 2 SERAFIM\r\n · 'OBS: (11)3155-5073 - FINANCEIRO\r\n(95) 8111-7951/9173-7257 · 'OBS: ITAU AG 1557- C/C 22348-2                          \r\ |
| `endereco` | 477 (45%) | 'RUA TEFE, 150A' · 'RUA TEFE,487' · 'AV CENTENARIO' |
| `bairro` | 455 (43%) | 'SEM BAIRRO' · 'JAPIIM' · 'PC 14 DE JANEIRO' |
| `cep` | 192 (18%) | '69010160' · '69020090' · '69308050' |
| `cnpj_cpf` | 157 (15%) | '00.000.000/0000-00' · '07.262.218/0002-44' · '04.618.302/0001-89' |
| `razao_social` | 156 (15%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DIST BOSCH - DISTRIBUIDORA VEICULAR (SAMA)' |
| `ie` | 118 (11%) | '041647815' · '240091765' · '240047241' |
| `email_site` | 95 (9%) | 'antonio.ricardo@polipecas.com.br' · 'andre.goes@leonheimer.com.br' · 'marcia@robiel.com.br' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `categoria` — 322 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 322 (100%) | 1 · 2 · 3 |
| `nome` | 322 (100%) | 'PADRAO' · 'KIT FREIO' · 'ABRACADEIRA' |
| `pode_gourmet` | 322 (100%) | 'SIM' |
| `datahora_alteracao` | 322 (100%) | '2023-07-06 09:38:33' · '2023-08-16 09:27:48' |
| `ativo` | 322 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fabricante` — 241 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 241 (100%) | 1 · 2 · 3 |
| `nome` | 241 (100%) | 'PADRAO' · 'AJUSA' · 'APC' |
| `datahora_alteracao` | 241 (100%) | '2023-07-06 09:38:33' · '2023-08-16 09:29:34' |
| `ativo` | 241 (100%) | '1' |

### `unidade` — 50 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 50 (100%) | 1 · 2 · 3 |
| `descricao` | 50 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 50 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 50 (100%) | '2023-07-06 09:38:33' · '2023-08-16 09:29:10' |
| `ativo` | 50 (100%) | '1' |
| `nome` | 21 (42%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 7 (100%) | 'PA' · 'RR' |
| `id_estado` | 7 (100%) | 14 · 23 |
| `id_ncm` | 7 (100%) | 1 |
| `id_cst` | 7 (100%) | 14 · 13 · 15 |
| `id_cfop` | 7 (100%) | 289 |
| `id_cfop_bonificacao` | 7 (100%) | 414 |
| `id_cfop_devolucao` | 7 (100%) | 23 |
| `id_cfop_transferencia` | 7 (100%) | 311 |
| `ncm` | 7 (100%) | '00000000' |
| `pis_saida` | 7 (100%) | '07' |
| `cofins_saida` | 7 (100%) | '07' |
| `datahora_alteracao` | 7 (100%) | '2023-07-06 09:38:33' · '2023-08-16 10:40:15' |
| `ativo` | 7 (100%) | '1' |
| `genero` | 6 (86%) | '87' · '00' · '73' |
| `icms_observacao_fiscal` | 6 (86%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (14%) | '53' |
| `ipi_codigo_enquadramento` | 1 (14%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

