# Gabarito — Granmoney

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `granmoney` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GRANMONEY` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SENHA BANCO.txt` |
| Script de mapeamento | `SCRIPT DE EXCEL.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 17.798 |
| `ncm` | 10.495 |
| `cliente` | 4.566 |
| `cest` | 1.191 |
| `fabricante` | 77 |
| `categoria` | 58 |
| `unidade` | 36 |
| `fornecedor` | 23 |
| `cst` | 23 |
| `grupotributacao` | 6 |
| **TOTAL** | **34.273** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 17.798 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17798 (100%) | 583 · 806 · 1074 |
| `nome` | 17798 (100%) | 'PASSA ROUPAS CONFORT REFIL 500 ML' · 'BATERIA DURACELL ALARME ALCALINA COM 1' · 'SABAO EM PO ACE SACHE ERVA DOCE 1 KG' |
| `id_grupotributacao` | 17798 (100%) | 3 · 6 · 4 |
| `id_categoria` | 17798 (100%) | 44 · 10 · 51 |
| `id_cfop` | 17798 (100%) | 289 · 355 |
| `id_cst` | 17798 (100%) | 15 · 22 · 17 |
| `id_ncm` | 17798 (100%) | 230 · 1 · 173 |
| `id_cest` | 17798 (100%) | 1 · 116 · 117 |
| `id_fabricante` | 17798 (100%) | 18 · 24 · 53 |
| `id_fornecedor` | 17798 (100%) | 1 · 5 · 6 |
| `id_unidade` | 17798 (100%) | 1 |
| `id_subcategoria` | 17798 (100%) | 1 |
| `id_empresa` | 17798 (100%) | 1 |
| `pode_desconto` | 17798 (100%) | 'S' |
| `pode_fracionado` | 17798 (100%) | 'N' |
| `pode_balanca` | 17798 (100%) | 'N' |
| `pode_lote` | 17798 (100%) | 'N' |
| `pode_comissao` | 17798 (100%) | 'S' |
| `pode_lerpeso` | 17798 (100%) | 'N' |
| `pode_atualizarncm` | 17798 (100%) | 'S' |
| `datahora_cadastro` | 17798 (100%) | '2024-06-06 10:48:37' |
| `datahora_alteracao` | 17798 (100%) | '2024-06-06 10:48:39' · '2024-06-06 10:50:45' · '2024-06-06 10:54:01' |
| `qtd_embalagem` | 17798 (100%) | 1.000 |
| `tipo_produto` | 17798 (100%) | 'PRODUTO' |
| `observacoes` | 17798 (100%) | '\nPRODUTO DE MIGRACAO: 2024-06-06 10:50:51' |
| `rms_med` | 17798 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 17798 (100%) | 'S' |
| `trib_pissaida` | 17798 (100%) | '07' |
| `trib_cofinssaida` | 17798 (100%) | '07' |
| `trib_genero` | 17798 (100%) | '38' · '00' · '34' |
| `preco_venda` | 17791 (100%) | 9.900 · 1.000 · 4.700 |
| `preco_compra` | 17312 (97%) | 6.000 · 3.250 · 3.500 |
| `valor_compra` | 17312 (97%) | 6.000 · 3.250 · 3.500 |
| `preco_custo` | 17312 (97%) | 6.000 · 3.250 · 3.500 |
| `margem_lucro` | 17296 (97%) | 65.000 · 44.620 · 97.140 |
| `ativo` | 17010 (96%) | '1' |
| `trib_icmsaliqsaida` | 16314 (92%) | 18.000 · 7.000 · 19.000 |
| `codigo_barras` | 15742 (88%) | '0000078907515' · '0041333121062' · '7501001410513' |
| `codigo` | 1054 (6%) | '4220008' · '701003' · '1802759' |
| `estoque_minimo` | 131 (1%) | 3.000 · 5.000 · 12.000 |
| `preco_venda2` | 66 (0%) | 7.840 · 11.870 · 1.000 |
| `margem_lucro2` | 61 (0%) | 12.000 · 196.750 · 57.370 |
| `referencia` | 28 (0%) | '789815970701335' · '0000000000701' · '789818181492249' |
| `comissao` | 3 (0%) | 10.000 · 29.900 · 0.400 |
| `tipo_med` | 3 (0%) | ' ' |
| `tabela_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `trib_ipisaida` | 3 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+30)_

### `ncm` — 10.495 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10495 (100%) | 1 · 2 · 3 |
| `codigo` | 10495 (100%) | '00000000' · '03023500' · '04022930' |
| `ativo` | 10495 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 19.000 · 7.000 · 12.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 14.490 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 17.900 · 23.560 |
| `descricao` | 9427 (90%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cliente` — 4.566 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4566 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 4566 (100%) | '9' |
| `nome` | 4566 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'SOLANGE AGUILERI' |
| `numero` | 4566 (100%) | 'SN' · '130' · '660' |
| `ativo` | 4566 (100%) | '1' |
| `tipo` | 4566 (100%) | 'F' · 'J' |
| `id_pais` | 4566 (100%) | 34 |
| `id_estado` | 4566 (100%) | 22 · 17 |
| `id_cidade` | 4566 (100%) | 51 · 4300 · 4299 |
| `id_estado2` | 4566 (100%) | 22 · 17 |
| `id_cidade2` | 4566 (100%) | 51 · 4300 · 4299 |
| `id_empresa` | 4566 (100%) | 1 |
| `data_cadastro` | 4566 (100%) | '2019-09-25' · '2024-06-06' |
| `datahora_alteracao` | 4566 (100%) | '2024-01-11 16:18:27' · '2024-06-06 10:33:24' · '2024-06-06 10:40:39' |
| `pode_aprazo` | 4566 (100%) | 'S' |
| `pode_cartacobranca` | 4566 (100%) | 'S' |
| `tabela_preco` | 4566 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 4566 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 4566 (100%) | '(  )    -    ' · '(  )     -    ' |
| `obs` | 4564 (100%) | 'FONE: \nCELULAR: \nMIGRACAO: 2024-06-06 10:31:02' · 'FONE:  \nCELULAR:  \nMIGRACAO: 2024-06-06 10:31:02' · 'FONE: (41)9959-4971\nCELULAR: (41)9959-4971\nMIGRACAO: 2024 |
| `avalista_cpf` | 4563 (100%) | '   .   .   -  ' |
| `avalista_fone` | 4563 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 3452 (76%) | '00000000000' · '05299666977' · '05593699000164' |
| `nascimento_adi` | 545 (12%) | '2018-03-05' · '2017-08-11' · '2024-05-20' |
| `bairro` | 432 (9%) | 'BREJATUBA' · 'CENTRO' · 'CAIOBA' |
| `cep` | 425 (9%) | '83260000' · '81530560' · '832600000' |
| `endereco` | 403 (9%) | 'RUA :REPUBLICA DO PARAGUAI' · 'RUA:VICENTE MACHADO' · 'AV.JK' |
| `razao_social` | 231 (5%) | 'COND.EDIF.LUAR DO ATLANTICO' · 'COND.EDIF.FELIPE MENDES' · 'COND.EDIFICIO LA MAISON' |
| `email_adi` | 104 (2%) | ' ' · 'sandra-ramelk@hotmail.com' · 'solangebley@hotmail.com' |
| `referencia` | 18 (0%) | 'CASA' · 'CASA FUNDOS' · 'SALA 02' |
| `limite_credito` | 11 (0%) | 200.000 · 150.000 · 100.000 |
| `sexo_adi` | 5 (0%) | ' ' |
| `estcivil_adi` | 5 (0%) | ' ' |
| `rg` | 1 (0%) | '80472668' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+36)_

### `cest` — 1.191 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1191 (100%) | 1 · 2 · 3 |
| `cest` | 1191 (100%) | '0000000' · '0000500' · '0100100' |
| `ncm` | 1191 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1175 (99%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `fabricante` — 77 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 77 (100%) | 1 · 2 · 3 |
| `nome` | 77 (100%) | 'PADRAO' · 'AJAX' · 'ARALDITE' |
| `datahora_alteracao` | 77 (100%) | '2024-01-11 16:18:27' · '2024-06-06 10:00:10' |
| `ativo` | 77 (100%) | '1' |

### `categoria` — 58 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 58 (100%) | 1 · 2 · 3 |
| `nome` | 58 (100%) | 'PADRAO' · 'ALCOOL' · 'ALVEJANTES' |
| `pode_gourmet` | 58 (100%) | 'SIM' |
| `datahora_alteracao` | 58 (100%) | '2024-01-11 16:18:27' · '2024-06-06 09:50:41' |
| `ativo` | 58 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2024-01-11 16:18:27' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `id_empresa` | 23 (100%) | 1 |
| `id_estado` | 23 (100%) | 14 · 17 |
| `id_cidade` | 23 (100%) | 184 · 4300 |
| `tipo` | 23 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 23 (100%) | 'SEL' · 'Outros' |
| `nome` | 23 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AUTOMAQUE' |
| `fone` | 23 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 23 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 23 (100%) | '1' |
| `obs` | 21 (91%) | 'FONE: (41)-96308320' · 'FONE: ' |
| `razao_social` | 2 (9%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `cnpj_cpf` | 2 (9%) | '00.000.000/0000-00' |
| `bairro` | 2 (9%) | 'SEM BAIRRO' |
| `email_site` | 1 (4%) | 'automaque@automaque.com.br' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `cep`

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

_Sempre vazias:_ `icms`

### `grupotributacao` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 6 (100%) | 'PA' · 'PR' |
| `id_estado` | 6 (100%) | 14 · 17 |
| `id_ncm` | 6 (100%) | 1 |
| `id_cst` | 6 (100%) | 14 · 15 · 17 |
| `id_cfop` | 6 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 6 (100%) | 414 |
| `id_cfop_devolucao` | 6 (100%) | 23 |
| `id_cfop_transferencia` | 6 (100%) | 311 |
| `ncm` | 6 (100%) | '00000000' |
| `pis_saida` | 6 (100%) | '07' |
| `cofins_saida` | 6 (100%) | '07' |
| `datahora_alteracao` | 6 (100%) | '2024-01-11 16:18:27' · '2024-06-06 10:51:25' |
| `ativo` | 6 (100%) | '1' |
| `genero` | 5 (83%) | '96' · '38' · '34' |
| `icms_saida_aliquota` | 5 (83%) | 18.000 · 7.000 |
| `icms_observacao_fiscal` | 5 (83%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (17%) | '53' |
| `ipi_codigo_enquadramento` | 1 (17%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

