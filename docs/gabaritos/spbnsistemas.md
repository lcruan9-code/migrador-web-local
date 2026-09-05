# Gabarito — SPBN Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `spbnsistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SPBN SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.464 |
| `produto` | 1.356 |
| `cest` | 1.237 |
| `ajusteestoque` | 769 |
| `estoquesaldo` | 769 |
| `estoque` | 769 |
| `unidade` | 49 |
| `fornecedor` | 36 |
| `cst` | 23 |
| `cliente` | 12 |
| `grupotributacao` | 12 |
| **TOTAL** | **15.496** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.464 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10464 (100%) | 1 · 2 · 3 |
| `codigo` | 10464 (100%) | '00000000' · '02071100' · '02071200' |
| `ativo` | 10464 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 18.000 · 12.000 · 25.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 14.770 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 18.560 · 19.690 |
| `descricao` | 10308 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 1.356 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1356 (100%) | 100000 · 100001 · 100002 |
| `nome` | 1356 (100%) | 'NESCAFE DESCAFEINADO SACHET 24X50G BR' · 'NESCAU 2.0 ACTIGEN-E ACHOC PO 200G' · 'NESCAU ACTIGEN-E BEBIDA LACTEA 1L' |
| `id_grupotributacao` | 1356 (100%) | 5 · 12 · 7 |
| `id_categoria` | 1356 (100%) | 1 |
| `id_cfop` | 1356 (100%) | 289 · 355 |
| `id_cst` | 1356 (100%) | 15 · 22 · 20 |
| `id_ncm` | 1356 (100%) | 97 · 67 · 113 |
| `id_cest` | 1356 (100%) | 74 · 12 · 78 |
| `id_fabricante` | 1356 (100%) | 1 |
| `id_fornecedor` | 1356 (100%) | 1 |
| `id_unidade` | 1356 (100%) | 4 · 49 · 1 |
| `id_subcategoria` | 1356 (100%) | 1 |
| `id_empresa` | 1356 (100%) | 1 |
| `pode_desconto` | 1356 (100%) | 'S' |
| `pode_fracionado` | 1356 (100%) | 'N' · 'S' |
| `pode_balanca` | 1356 (100%) | 'N' · 'S' |
| `pode_lote` | 1356 (100%) | 'N' |
| `pode_comissao` | 1356 (100%) | 'S' |
| `pode_lerpeso` | 1356 (100%) | 'N' |
| `pode_atualizarncm` | 1356 (100%) | 'S' |
| `datahora_cadastro` | 1356 (100%) | '2022-02-24 13:00:23' · '2022-02-25 13:00:23' · '2022-04-18 13:00:23' |
| `datahora_alteracao` | 1356 (100%) | '2024-04-03 13:00:23' · '2024-04-03 13:04:38' · '2024-04-03 13:04:29' |
| `preco_compra` | 1356 (100%) | 123.710 · 3.530 · 85.420 |
| `valor_compra` | 1356 (100%) | 123.710 · 3.530 · 85.420 |
| `preco_custo` | 1356 (100%) | 123.710 · 3.530 · 85.420 |
| `preco_venda` | 1356 (100%) | 148.450 · 5.170 · 112.390 |
| `estoque_minimo` | 1356 (100%) | 1.000 · 6985.000 · 50.000 |
| `qtd_embalagem` | 1356 (100%) | 1.000 |
| `tipo_produto` | 1356 (100%) | 'PRODUTO' |
| `ativo` | 1356 (100%) | '1' |
| `observacoes` | 1356 (100%) | '\nPRODUTO DE MIGRACAO: 2024-04-03 13:00:34' |
| `rms_med` | 1356 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 1356 (100%) | 'S' |
| `trib_pissaida` | 1356 (100%) | '99' · '07' |
| `trib_cofinssaida` | 1356 (100%) | '99' · '07' |
| `trib_genero` | 1356 (100%) | '21' · '18' · '22' |
| `margem_lucro` | 1330 (98%) | 20.000 · 46.460 · 31.570 |
| `codigo` | 1326 (98%) | '1' · '2' · '3' |
| `codigo_barras` | 1008 (74%) | '7891000026410' · '7891000061190' · '7891000081501' |
| `estoque` | 769 (57%) | 6921.000 · 8.000 · 3214.000 |
| `referencia` | 75 (6%) | '17891000037918' · '17896381901308' · '17891515974548' |
| `origem_produto` | 9 (1%) | '5' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`
 _(+32)_

### `cest` — 1.237 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1237 (100%) | 1 · 2 · 3 |
| `cest` | 1237 (100%) | '0000000' · '0301000' · '0301200' |
| `ncm` | 1237 (100%) | '00000000' · '2202' · '21069010' |
| `descricao` | 1235 (100%) | 'PADRAO' · 'Refrigerantes em garrafa com capacidade igual ou superior a · 'Xarope ou extrato concentrado destinados ao preparo de refr |

### `ajusteestoque` — 769 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 769 (100%) | 1 · 2 · 3 |
| `id_empresa` | 769 (100%) | 1 |
| `id_localestoque` | 769 (100%) | 1 |
| `id_produto` | 769 (100%) | 100000 · 100001 · 100007 |
| `id_usuario` | 769 (100%) | 1 |
| `estoque_desejado` | 769 (100%) | 6921.000 · 8.000 · 3214.000 |
| `diferenca` | 769 (100%) | 6921.000 · 8.000 · 3214.000 |
| `data_hora` | 769 (100%) | '2024-04-03 13:00:45' |
| `obs` | 769 (100%) | 'MIGRACAO' |
| `status` | 769 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 769 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 769 (100%) | 1 · 2 · 3 |
| `id_empresa` | 769 (100%) | 1 |
| `id_produto` | 769 (100%) | 100000 · 100001 · 100007 |
| `id_localestoque` | 769 (100%) | 1 |
| `quantidade` | 769 (100%) | 6921.000 · 8.000 · 3214.000 |
| `datahora_alteracao` | 769 (100%) | '2024-04-03 13:00:45' |

### `estoque` — 769 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 769 (100%) | 1 · 2 · 3 |
| `id_empresa` | 769 (100%) | 1 |
| `id_localestoque` | 769 (100%) | 1 |
| `id_controle` | 769 (100%) | 1 · 2 · 3 |
| `id_produto` | 769 (100%) | 100000 · 100001 · 100007 |
| `quantidade` | 769 (100%) | 6921.000 · 8.000 · 3214.000 |
| `data_hora` | 769 (100%) | '2024-04-03 13:00:45' |
| `operacao` | 769 (100%) | 'E' |
| `tipo` | 769 (100%) | 'AE' |
| `descricao_tipo` | 769 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 769 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `unidade` — 49 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 49 (100%) | 1 · 2 · 3 |
| `descricao` | 49 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 49 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 49 (100%) | '2024-01-11 16:18:27' · '2024-04-03 12:29:36' |
| `ativo` | 49 (100%) | '1' |
| `nome` | 21 (43%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 7 |
| `id_empresa` | 36 (100%) | 1 |
| `id_estado` | 36 (100%) | 14 · 16 · 15 |
| `id_cidade` | 36 (100%) | 184 · 1544 · 1532 |
| `tipo` | 36 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 36 (100%) | 'SEL' · 'Outros' |
| `nome` | 36 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `fone` | 36 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 36 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 36 (100%) | '1' |
| `razao_social` | 35 (97%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BR DC BROKER SILVESTRE' |
| `cnpj_cpf` | 35 (97%) | '00.000.000/0000-00' · '60.409.075/0454-15' · '12.815.437/0001-62' |
| `bairro` | 35 (97%) | 'SEM BAIRRO' · 'DISTRITO INDUSTRIAL' · 'COQUEIRO' |
| `obs` | 34 (94%) | 'FONE-1: \nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIGRACAO GEST · 'FONE-1: 08137236703\nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMI · 'FONE-1: 08136341777\nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMI |
| `ie` | 33 (92%) | '052041433' · '013546040' · '034639829' |
| `endereco` | 33 (92%) | 'R ALFREDO ALVES DA CUNHA' · 'RUA JOAQUIM JOSE CAVALCANTE NETO' · 'RODOVIA PE-95' |
| `cep` | 33 (92%) | '55045025' · '55750000' · '55015020' |
| `numero` | 31 (86%) | '251' · '403' · '365' |

_Sempre vazias:_ `id_planocontas`, `email_site`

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

### `cliente` — 12 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 12 (100%) | '00000000000' · '06287564000133' · '05234477000155' |
| `ie_indicador` | 12 (100%) | '9' · '1' |
| `nome` | 12 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'VAREJAO SUPERMERCADO LTDA' |
| `numero` | 12 (100%) | 'SN' · '020' · '49' |
| `ativo` | 12 (100%) | '1' |
| `tipo` | 12 (100%) | 'F' · 'J' |
| `id_pais` | 12 (100%) | 34 |
| `id_estado` | 12 (100%) | 22 · 16 |
| `id_cidade` | 12 (100%) | 51 · 1529 · 1544 |
| `id_estado2` | 12 (100%) | 22 · 16 |
| `id_cidade2` | 12 (100%) | 51 · 1529 · 1544 |
| `id_empresa` | 12 (100%) | 1 |
| `data_cadastro` | 12 (100%) | '2019-09-25' · '2022-02-24' · '2022-02-28' |
| `datahora_alteracao` | 12 (100%) | '2024-01-11 16:18:27' · '2024-04-03 13:04:06' · '2024-04-03 12:56:30' |
| `pode_aprazo` | 12 (100%) | 'S' |
| `pode_cartacobranca` | 12 (100%) | 'S' |
| `tabela_preco` | 12 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 12 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 12 (100%) | '(  )    -    ' · '(  )     -    ' |
| `razao_social` | 10 (83%) | 'VAREJAO SUPERMERCADO LTDA' · 'MERCADAO-1' · 'MERCADAO-2' |
| `endereco` | 10 (83%) | 'RUA LUIZ CECILIO DE SANTANA' · 'AVENIDA BELA VISTA ROD PE 160' · 'PC DA BANDEIRA' |
| `cep` | 10 (83%) | '55170000' · '55194336' · '55190001' |
| `bairro` | 10 (83%) | '359 / 399TERREO' · 'BELA VISTA' · 'CENTRO' |
| `obs` | 10 (83%) | 'FONE-1: \nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIGRACAO GEST · 'FONE-1: \nFONE-2: \nCELULAR-1: 81992961676\nCELULAR-2: \nMI |
| `numero_cartao` | 10 (83%) | '3' · '4' · '5' |
| `avalista_cpf` | 8 (67%) | '   .   .   -  ' |
| `avalista_fone` | 8 (67%) | '(  )    -    ' |
| `ie` | 7 (58%) | '031300618' · '029481848' · '043098800' |
| `sexo_adi` | 6 (50%) | ' ' |
| `estcivil_adi` | 6 (50%) | ' ' |
| `email_adi` | 1 (8%) | 'spbnsistemas@outlook.com' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`
 _(+38)_

### `grupotributacao` — 12 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12 (100%) | 1 · 2 · 3 |
| `nome` | 12 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 12 (100%) | 'PA' · 'PE' |
| `id_estado` | 12 (100%) | 14 · 16 |
| `id_ncm` | 12 (100%) | 1 |
| `id_cst` | 12 (100%) | 14 · 15 · 18 |
| `id_cfop` | 12 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 12 (100%) | 414 |
| `id_cfop_devolucao` | 12 (100%) | 23 |
| `id_cfop_transferencia` | 12 (100%) | 311 |
| `ncm` | 12 (100%) | '00000000' |
| `pis_saida` | 12 (100%) | '07' · '99' |
| `cofins_saida` | 12 (100%) | '07' · '99' |
| `datahora_alteracao` | 12 (100%) | '2024-01-11 16:18:27' · '2024-04-03 13:01:40' |
| `ativo` | 12 (100%) | '1' |
| `genero` | 11 (92%) | '19' · '22' · '18' |
| `icms_observacao_fiscal` | 11 (92%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 2 (17%) | '5' |
| `ipi_cst` | 1 (8%) | '53' |
| `ipi_codigo_enquadramento` | 1 (8%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

