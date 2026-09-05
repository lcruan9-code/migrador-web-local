# Gabarito — Maxpro

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `maxpro` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MAXPRO` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SISTEMA WHITLABEL - MESMO DESTAK E INFORTEC.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 25.404 |
| `ncm` | 10.484 |
| `cest` | 1.201 |
| `ajusteestoque` | 467 |
| `estoquesaldo` | 467 |
| `estoque` | 467 |
| `fornecedor` | 362 |
| `cliente` | 120 |
| `unidade` | 37 |
| `grupotributacao` | 4 |
| **TOTAL** | **39.013** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 25.404 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25404 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 25404 (100%) | '000001' · '000002' · '000003' |
| `nome` | 25404 (100%) | 'ALCATRA KG' · 'AGULHA BOVINO KG' · 'BISTECA KG' |
| `id_grupotributacao` | 25404 (100%) | 2 · 4 · 3 |
| `id_categoria` | 25404 (100%) | 1 |
| `id_cfop` | 25404 (100%) | 289 · 355 |
| `id_cst` | 25404 (100%) | 15 · 22 · 21 |
| `id_ncm` | 25404 (100%) | 4 · 3 · 11 |
| `id_cest` | 25404 (100%) | 122 · 123 · 119 |
| `id_fabricante` | 25404 (100%) | 1 |
| `id_fornecedor` | 25404 (100%) | 5 · 36 · 48 |
| `id_unidade` | 25404 (100%) | 9 · 1 · 21 |
| `id_subcategoria` | 25404 (100%) | 1 |
| `id_empresa` | 25404 (100%) | 1 |
| `pode_desconto` | 25404 (100%) | 'S' |
| `pode_fracionado` | 25404 (100%) | 'N' |
| `pode_balanca` | 25404 (100%) | 'S' · 'N' |
| `pode_lote` | 25404 (100%) | 'N' |
| `pode_comissao` | 25404 (100%) | 'S' |
| `pode_lerpeso` | 25404 (100%) | 'N' |
| `pode_atualizarncm` | 25404 (100%) | 'S' |
| `datahora_cadastro` | 25404 (100%) | '2014-09-25 15:52:44' · '2024-01-30 16:03:41' · '2017-07-19 15:52:44' |
| `datahora_alteracao` | 25404 (100%) | '2024-01-30 16:03:42' · '2024-01-30 16:17:59' |
| `preco_venda` | 25404 (100%) | 18.500 · 10.500 · 14.000 |
| `qtd_embalagem` | 25404 (100%) | 1.000 · 2.500 · 20.000 |
| `tipo_produto` | 25404 (100%) | 'PRODUTO' |
| `ativo` | 25404 (100%) | '1' |
| `observacoes` | 25404 (100%) | '\nPRODUTO DE MIGRACAO: 2024-01-30 16:07:12' |
| `rms_med` | 25404 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 25404 (100%) | 'S' |
| `trib_pissaida` | 25404 (100%) | '99' |
| `trib_cofinssaida` | 25404 (100%) | '99' |
| `trib_genero` | 25404 (100%) | '02' · '16' · '04' |
| `preco_compra` | 25394 (100%) | 8.200 · 3.600 · 7.660 |
| `valor_compra` | 25394 (100%) | 8.200 · 3.600 · 7.660 |
| `preco_custo` | 25394 (100%) | 8.200 · 3.600 · 7.660 |
| `margem_lucro` | 24350 (96%) | 125.610 · 28.050 · 70.730 |
| `trib_icmsaliqsaida` | 24138 (95%) | 17.000 |
| `codigo_barras` | 22514 (89%) | '00000000000017' · '00000000000024' · '00000000000031' |
| `estoque_minimo` | 21035 (83%) | 9.600 · 5.000 · 2.500 |
| `referencia` | 1849 (7%) | '00000000000002' · '00000000000003' · '00000000000004' |
| `estoque` | 467 (2%) | 24.000 · 293.000 · 149.000 |
| `peso_bruto` | 1 (0%) | 172.000 |
| `peso_liquido` | 1 (0%) | 0.172 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+30)_

### `ncm` — 10.484 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10484 (100%) | 1 · 2 · 3 |
| `codigo` | 10484 (100%) | '00000000' · '01064100' · '02011000' |
| `ativo` | 10484 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 7.000 · 19.000 · 17.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.180 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 16.480 · 19.520 |
| `descricao` | 9789 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.201 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1201 (100%) | 1 · 2 · 3 |
| `cest` | 1201 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1201 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1196 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `ajusteestoque` — 467 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 467 (100%) | 1 · 2 · 3 |
| `id_empresa` | 467 (100%) | 1 |
| `id_localestoque` | 467 (100%) | 1 |
| `id_produto` | 467 (100%) | 117964 · 121410 · 123764 |
| `id_usuario` | 467 (100%) | 1 |
| `estoque_desejado` | 467 (100%) | 24.000 · 293.000 · 149.000 |
| `diferenca` | 467 (100%) | 24.000 · 293.000 · 149.000 |
| `data_hora` | 467 (100%) | '2024-01-30 16:07:22' |
| `obs` | 467 (100%) | 'MIGRACAO' |
| `status` | 467 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 467 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 467 (100%) | 1 · 2 · 3 |
| `id_empresa` | 467 (100%) | 1 |
| `id_produto` | 467 (100%) | 117964 · 121410 · 123764 |
| `id_localestoque` | 467 (100%) | 1 |
| `quantidade` | 467 (100%) | 24.000 · 293.000 · 149.000 |
| `datahora_alteracao` | 467 (100%) | '2024-01-30 16:07:23' |

### `estoque` — 467 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 467 (100%) | 1 · 2 · 3 |
| `id_empresa` | 467 (100%) | 1 |
| `id_localestoque` | 467 (100%) | 1 |
| `id_controle` | 467 (100%) | 1 · 2 · 3 |
| `id_produto` | 467 (100%) | 117964 · 121410 · 123764 |
| `quantidade` | 467 (100%) | 24.000 · 293.000 · 149.000 |
| `data_hora` | 467 (100%) | '2024-01-30 16:07:22' |
| `operacao` | 467 (100%) | 'E' |
| `tipo` | 467 (100%) | 'AE' |
| `descricao_tipo` | 467 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 467 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fornecedor` — 362 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 362 (100%) | 1 · 2 · 3 |
| `id_empresa` | 362 (100%) | 1 |
| `id_estado` | 362 (100%) | 14 · 3 · 26 |
| `id_cidade` | 362 (100%) | 184 · 46 · 40 |
| `tipo` | 362 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 362 (100%) | 'SEL' · 'Outros' |
| `nome` | 362 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PETRY INDUSTRIA E COMERCIO DE ALIM LTDA' |
| `fone` | 362 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `fax` | 362 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `ativo` | 362 (100%) | '1' |
| `obs` | 360 (99%) | 'FONE-1: 3223-9763\nFONE-2: 9985-5007\nFAX: \nCONTATO-1: \nC · 'FONE-1: (69) 3225-1289\nFONE-2: \nFAX: \nCONTATO-1: \nCONTA · 'FONE-1: 8114-4294\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2: |
| `bairro` | 341 (94%) | 'SEM BAIRRO' · 'AVIARIO' · 'CUNIA' |
| `endereco` | 341 (94%) | 'RUA DO AVIARIO' · 'AV.AMAZONAS' · 'RODOVIA AC 475 KM 03' |
| `cep` | 330 (91%) | '69909170' · '76824461' · '69945000' |
| `cnpj_cpf` | 320 (88%) | '00.000.000/0000-00' · '07.552.901/0005-69' · '05.023.293/0001-46' |
| `ie` | 315 (87%) | '3053997' · '0101320800177' · '0100034600180' |
| `numero` | 294 (81%) | '812' · '6741' · 'SN' |
| `razao_social` | 293 (81%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FRIOTRANS COM. TRANSP. DE CARGAS LTDA' |
| `email_site` | 13 (4%) | 'CRISTALINA CEREAIS@TERRA.COM.BR ' · 'barbosabatatas@terra.com.br ' · 'transjuliardo@yahoo.com.br' |

_Sempre vazias:_ `id_planocontas`

### `cliente` — 120 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 120 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 120 (100%) | '9' |
| `nome` | 120 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'LUCAS COSTA' |
| `numero` | 120 (100%) | 'SN' · '3269' · '205' |
| `ativo` | 120 (100%) | '1' |
| `tipo` | 120 (100%) | 'F' |
| `id_pais` | 120 (100%) | 34 |
| `id_estado` | 120 (100%) | 22 · 3 · 5 |
| `id_cidade` | 120 (100%) | 51 · 46 · 2115 |
| `id_estado2` | 120 (100%) | 22 · 3 · 5 |
| `id_cidade2` | 120 (100%) | 51 · 46 · 2115 |
| `id_empresa` | 120 (100%) | 1 |
| `data_cadastro` | 120 (100%) | '2019-09-25' · '2015-11-20' · '2015-10-10' |
| `datahora_alteracao` | 120 (100%) | '2024-01-11 16:18:27' · '2024-01-30 16:03:15' · '2024-01-30 16:17:01' |
| `pode_aprazo` | 120 (100%) | 'S' |
| `pode_cartacobranca` | 120 (100%) | 'S' |
| `tabela_preco` | 120 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 120 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 120 (100%) | '(  )    -    ' |
| `avalista_cpf` | 119 (99%) | '   .   .   -  ' |
| `avalista_fone` | 119 (99%) | '(  )    -    ' |
| `obs` | 118 (98%) | 'FONE-1: 9961-4507\nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO MAXP · 'FONE-1: 0(68) 9911-5028\nFONE-2: \nFONE-3: \nCEL: \nMIGRACA · 'FONE-1: 0(68) 9971-7973\nFONE-2: \nFONE-3: \nCEL: \nMIGRACA |
| `numero_cartao` | 118 (98%) | '000001' · '000002' · '000003' |
| `endereco` | 117 (98%) | 'AV GETULIO VARGAS' · 'RUA JOSE SOARES' · 'RUA CANDIDO PEREIRA CASTELO' |
| `cep` | 115 (96%) | '69918836' · '69933000' · '69930970' |
| `bairro` | 115 (96%) | 'PROCOM' · 'LARANJAL' · 'COLOMIA' |
| `limite_credito` | 115 (96%) | 750.000 · 1000.000 · 1200.000 |
| `cpf_cnpj` | 109 (91%) | '00000000000' · '01883117267' · '30788080253' |
| `apelido_adi` | 23 (19%) | 'EDNEUSO ALGUSTO COST' · 'LEONARDO MORAIS DE O' · 'MARIA DAS GRACAS SIL' |
| `rg` | 10 (8%) | '177993' · '12072443' · '396948' |
| `email_adi` | 10 (8%) | 'limite 600' · 'rua do ibama' · 'com limite' |
| `referencia` | 7 (6%) | 'CASA' · 'AC' · '00' |
| `sexo_adi` | 3 (2%) | ' ' |
| `estcivil_adi` | 3 (2%) | ' ' |
| `orgao` | 2 (2%) | 'SSP' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `razao_social`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+35)_

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 37 (100%) | '2024-01-11 16:18:27' · '2024-01-30 15:49:51' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 21 (57%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 400  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'AC' |
| `id_estado` | 4 (100%) | 14 · 3 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 15 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `datahora_alteracao` | 4 (100%) | '2024-01-11 16:18:27' · '2024-01-30 16:11:10' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '02' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (25%) | '53' |
| `ipi_codigo_enquadramento` | 1 (25%) | '999' |
| `icms_saida_aliquota` | 1 (25%) | 17.000 |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

