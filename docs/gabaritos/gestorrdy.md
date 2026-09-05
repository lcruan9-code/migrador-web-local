# Gabarito — Gestor RDY

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `gestorrdy` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GESTOR RDY` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.474 |
| `produto` | 4.972 |
| `cliente` | 1.927 |
| `ajusteestoque` | 1.472 |
| `estoquesaldo` | 1.472 |
| `estoque` | 1.472 |
| `cest` | 1.233 |
| `pagar` | 223 |
| `receber` | 220 |
| `fornecedor` | 54 |
| `unidade` | 43 |
| `categoria` | 37 |
| `cst` | 23 |
| `grupotributacao` | 5 |
| `fabricante` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **23.630** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.474 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10474 (100%) | 1 · 2 · 3 |
| `codigo` | 10474 (100%) | '00000000' · '00006142' · '05069000' |
| `ativo` | 10474 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 19.000 · 12.000 · 7.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.360 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 17.440 · 15.450 |
| `descricao` | 10107 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '04' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 4.972 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4972 (100%) | 100000 · 100001 · 100002 |
| `nome` | 4972 (100%) | 'FACA P/ PESCA' · 'ESQUILO' · 'HAMSTER' |
| `id_grupotributacao` | 4972 (100%) | 4 · 3 · 5 |
| `id_categoria` | 4972 (100%) | 16 · 24 · 10 |
| `id_cfop` | 4972 (100%) | 289 · 355 |
| `id_cst` | 4972 (100%) | 15 · 22 · 14 |
| `id_ncm` | 4972 (100%) | 28 · 201 · 29 |
| `id_cest` | 4972 (100%) | 1 · 26 · 23 |
| `id_fabricante` | 4972 (100%) | 1 · 2 |
| `id_fornecedor` | 4972 (100%) | 1 |
| `id_unidade` | 4972 (100%) | 1 · 9 · 38 |
| `id_subcategoria` | 4972 (100%) | 1 |
| `id_empresa` | 4972 (100%) | 1 |
| `pode_desconto` | 4972 (100%) | 'S' |
| `pode_fracionado` | 4972 (100%) | 'N' · 'S' |
| `pode_balanca` | 4972 (100%) | 'N' · 'S' |
| `pode_lote` | 4972 (100%) | 'N' |
| `pode_comissao` | 4972 (100%) | 'S' |
| `pode_lerpeso` | 4972 (100%) | 'N' |
| `pode_atualizarncm` | 4972 (100%) | 'S' |
| `datahora_cadastro` | 4972 (100%) | '2023-05-30 15:49:53' · '2023-06-05 15:49:53' · '2023-06-08 15:49:53' |
| `datahora_alteracao` | 4972 (100%) | '2024-06-10 15:49:53' · '2024-06-10 16:06:22' |
| `qtd_embalagem` | 4972 (100%) | 1.000 |
| `tipo_produto` | 4972 (100%) | 'PRODUTO' |
| `ativo` | 4972 (100%) | '1' |
| `observacoes` | 4972 (100%) | '\nPRODUTO DE MIGRACAO: 2024-06-10 15:58:16' |
| `rms_med` | 4972 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 4972 (100%) | 'S' |
| `trib_pissaida` | 4972 (100%) | '49' · '07' |
| `trib_cofinssaida` | 4972 (100%) | '49' · '07' |
| `trib_genero` | 4972 (100%) | '23' · '40' · '50' |
| `preco_venda` | 4897 (98%) | 36.990 · 60.000 · 40.000 |
| `origem_produto` | 4414 (89%) | '1' |
| `codigo_barras` | 3518 (71%) | '7898573798133' · '24707237' · '7897936910250' |
| `codigo` | 3239 (65%) | '04' · '556' · '10244' |
| `estoque` | 1472 (30%) | 4.000 · 8.000 · 1.000 |
| `preco_compra` | 1396 (28%) | 6.790 · 1.430 · 20.290 |
| `valor_compra` | 1396 (28%) | 6.790 · 1.430 · 20.290 |
| `preco_custo` | 1396 (28%) | 6.790 · 1.430 · 20.290 |
| `margem_lucro` | 1185 (24%) | 89.990 · 388.810 · 62.590 |
| `referencia` | 581 (12%) | '08' · '09' · '1104' |
| `estoque_minimo` | 554 (11%) | 2.000 · 1.000 · 4.000 |
| `preco_venda2` | 41 (1%) | 2.500 · 4.990 |
| `id_unidadeatacado2` | 25 (1%) | 1 · 4 |
| `qtd_minimapv2` | 25 (1%) | 4.000 · 2.000 |
| `margem_lucro2` | 21 (0%) | 35.140 · 37.360 · 31.580 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+28)_

### `cliente` — 1.927 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1927 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1927 (100%) | '9' · '1' |
| `nome` | 1927 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `ativo` | 1927 (100%) | '1' |
| `tipo` | 1927 (100%) | 'F' · 'J' |
| `id_pais` | 1927 (100%) | 34 |
| `id_estado` | 1927 (100%) | 22 · 17 · 26 |
| `id_cidade` | 1927 (100%) | 51 · 4300 · 4511 |
| `id_estado2` | 1927 (100%) | 22 · 17 · 26 |
| `id_cidade2` | 1927 (100%) | 51 · 4300 · 4511 |
| `id_empresa` | 1927 (100%) | 1 |
| `data_cadastro` | 1927 (100%) | '2019-09-25' · '2019-04-24' · '2023-05-30' |
| `datahora_alteracao` | 1927 (100%) | '2024-01-11 16:18:27' · '2024-06-10 15:57:31' · '2024-06-10 16:05:31' |
| `pode_aprazo` | 1927 (100%) | 'S' |
| `pode_cartacobranca` | 1927 (100%) | 'S' |
| `tabela_preco` | 1927 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1927 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1927 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 1925 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1925 (100%) | '(  )    -    ' |
| `obs` | 1925 (100%) | 'FONE-1: \nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIGRACAO GEST |
| `numero_cartao` | 1925 (100%) | '1' · '2' · '3' |
| `endereco` | 1313 (68%) | 'NAO INFORMADO' · 'GUARAPUAVA' · 'R SAO MATHEUS' |
| `cpf_cnpj` | 1136 (59%) | '00000000000' · '49525409953' · '06176519900' |
| `cep` | 613 (32%) | '83260000' · '32600000' · '83206000' |
| `bairro` | 611 (32%) | 'TABULEIRO' · 'CAIOBA' · 'SERTAOZINHO' |
| `numero` | 206 (11%) | 'SN' · '190' · '3890' |
| `referencia` | 99 (5%) | 'BECO / RUA SEM SAIDA / FINAL DA RUA' · 'CHACARRA' · '1 CASA PORTAO GRADE' |
| `rg` | 35 (2%) | 'SE' · 'S' · 'ISENTO' |
| `razao_social` | 15 (1%) | 'PREFEITURA MUNICIPAL DE MATINHOS' · 'PET DOG LTDA ME' · 'PET DOG LTDA' |
| `sexo_adi` | 4 (0%) | ' ' |
| `estcivil_adi` | 4 (0%) | ' ' |
| `limite_credito` | 3 (0%) | 100.000 · 1300.000 · 500.000 |
| `email_adi` | 2 (0%) | 'vanessa@frupohafil.com.br' · 'prime@primadm.com ' |
| `ie` | 1 (0%) | 'ISENTO' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+35)_

### `ajusteestoque` — 1.472 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1472 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1472 (100%) | 1 |
| `id_localestoque` | 1472 (100%) | 1 |
| `id_produto` | 1472 (100%) | 100004 · 100035 · 100045 |
| `id_usuario` | 1472 (100%) | 1 |
| `estoque_desejado` | 1472 (100%) | 4.000 · 8.000 · 1.000 |
| `diferenca` | 1472 (100%) | 4.000 · 8.000 · 1.000 |
| `data_hora` | 1472 (100%) | '2024-06-10 16:00:21' |
| `obs` | 1472 (100%) | 'MIGRACAO' |
| `status` | 1472 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 1.472 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1472 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1472 (100%) | 1 |
| `id_produto` | 1472 (100%) | 100004 · 100035 · 100045 |
| `id_localestoque` | 1472 (100%) | 1 |
| `quantidade` | 1472 (100%) | 4.000 · 8.000 · 1.000 |
| `datahora_alteracao` | 1472 (100%) | '2024-06-10 16:00:21' |

### `estoque` — 1.472 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1472 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1472 (100%) | 1 |
| `id_localestoque` | 1472 (100%) | 1 |
| `id_controle` | 1472 (100%) | 1 · 2 · 3 |
| `id_produto` | 1472 (100%) | 100004 · 100035 · 100045 |
| `quantidade` | 1472 (100%) | 4.000 · 8.000 · 1.000 |
| `data_hora` | 1472 (100%) | '2024-06-10 16:00:21' |
| `operacao` | 1472 (100%) | 'E' |
| `tipo` | 1472 (100%) | 'AE' |
| `descricao_tipo` | 1472 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1472 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.233 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1233 (100%) | 1 · 2 · 3 |
| `cest` | 1233 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1233 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1233 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `pagar` — 223 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 223 (100%) | 1 · 2 · 3 |
| `id_usuario` | 223 (100%) | 1 |
| `id_empresa` | 223 (100%) | 1 |
| `id_pagamento` | 223 (100%) | 46 |
| `id_planocontas` | 223 (100%) | 108 |
| `id_fornecedor` | 223 (100%) | 7 · 13 · 17 |
| `id_contamovimento` | 223 (100%) | 1 |
| `tipo` | 223 (100%) | 'FP' |
| `status` | 223 (100%) | 'CA' |
| `documento` | 223 (100%) | '00' |
| `lancamento` | 223 (100%) | '2023-06-08' · '2023-06-10' · '2023-06-20' |
| `emissao` | 223 (100%) | '2023-06-08 15:57:15' · '2023-06-10 15:57:15' · '2023-06-20 15:57:15' |
| `vencimento` | 223 (100%) | '2023-07-24' · '2023-06-21' · '2023-08-17' |
| `parcela` | 223 (100%) | '1/1' |
| `valor_original` | 223 (100%) | 0.010 · 223.570 · 226.220 |
| `valor` | 223 (100%) | 0.010 · 223.570 · 226.220 |
| `historico` | 223 (100%) | 'MIGRACAO GESTOR: 2024-06-10 15:57:15' |
| `obs` | 223 (100%) | 'DOC: \nHISTORICO: ' · 'DOC: 001\nHISTORICO: REF.COMPRA NÂº9' · 'DOC: 5/1\nHISTORICO: REF.COMPRA NÂº5' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `receber` — 220 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 220 (100%) | 1 · 2 · 3 |
| `id_empresa` | 220 (100%) | 1 |
| `id_cliente` | 220 (100%) | 8 · 35 · 96 |
| `id_usuario` | 220 (100%) | 1 |
| `id_cobrador` | 220 (100%) | 1 |
| `id_vendedor` | 220 (100%) | 1 |
| `id_operador` | 220 (100%) | 1 |
| `id_pagamento` | 220 (100%) | 6 |
| `id_planocontas` | 220 (100%) | 28 |
| `id_contamovimento` | 220 (100%) | 1 |
| `id_convenio` | 220 (100%) | 1 |
| `tipo` | 220 (100%) | 'FD' |
| `status` | 220 (100%) | 'CA' |
| `documento` | 220 (100%) | '00' |
| `lancamento` | 220 (100%) | '2023-05-31' · '2023-06-01' · '2023-06-05' |
| `emissao` | 220 (100%) | '2023-05-31 15:56:21' · '2023-06-01 15:56:21' · '2023-06-05 15:56:21' |
| `vencimento` | 220 (100%) | '2023-06-30' · '2023-06-01' · '2023-07-05' |
| `parcela` | 220 (100%) | '1/1' |
| `valor_original` | 220 (100%) | 289.750 · 7.990 · 48.390 |
| `historico` | 220 (100%) | 'MIGRACAO GESTOR: 2024-06-10 15:56:21' |
| `obs` | 220 (100%) | 'DOC: 47/1\nHISTORICO: REF.VENDA NÂº47' · 'DOC: 84/1\nHISTORICO: REF.VENDA NÂº84' · 'DOC: \nHISTORICO: ' |
| `n_documento` | 208 (95%) | '47/1' · '84/1' · '467/1' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 54 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54 (100%) | 1 · 2 · 3 |
| `id_empresa` | 54 (100%) | 1 |
| `id_estado` | 54 (100%) | 14 · 17 · 24 |
| `id_cidade` | 54 (100%) | 184 · 4048 · 4295 |
| `tipo` | 54 (100%) | 'J' |
| `tipo_fornecedor` | 54 (100%) | 'SEL' · 'Outros' |
| `nome` | 54 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BASSO PANCOTTE - FILIAL CAMBE' |
| `razao_social` | 54 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BASSO E PANCOTTE LTDA' |
| `cnpj_cpf` | 54 (100%) | '00.000.000/0000-00' · '92.341.312/0008-53' · '85.222.446/0003-85' |
| `bairro` | 54 (100%) | 'SEM BAIRRO' · 'VILA ATALAIA' · 'CIDADE JARDIM' |
| `fone` | 54 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 54 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 54 (100%) | '1' |
| `endereco` | 52 (96%) | 'RUA JOSE BONIFACIO' · 'RUA PADRE LEO PIENTKA' · 'RUA ROSA MEHL' |
| `cep` | 52 (96%) | '86181570' · '83035050' · '81560230' |
| `obs` | 52 (96%) | 'FONE-1: 005433231900\nFONE-2: \nCELULAR-1: \nCELULAR-2: \nM · 'FONE-1: \nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIGRACAO GEST · 'FONE-1: 4132764323\nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIG |
| `ie` | 42 (78%) | '9078447068' · '9087216087' · '1019291754' |
| `numero` | 41 (76%) | '2301' · '430' · '00141' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 43 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 43 (100%) | 1 · 2 · 3 |
| `descricao` | 43 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 43 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 43 (100%) | '2024-01-11 16:18:27' · '2024-06-10 15:43:18' |
| `ativo` | 43 (100%) | '1' |
| `nome` | 21 (49%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `nome` | 37 (100%) | 'PADRAO' · 'ZZZ' · 'RACAO GRANEL' |
| `pode_gourmet` | 37 (100%) | 'SIM' |
| `datahora_alteracao` | 37 (100%) | '2024-01-11 16:18:27' · '2024-06-10 15:42:36' |
| `ativo` | 37 (100%) | 1 |

_Sempre vazias:_ `comissao`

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

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 5 (100%) | 'PA' · 'PR' |
| `id_estado` | 5 (100%) | 14 · 17 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 15 · 22 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' · '49' |
| `cofins_saida` | 5 (100%) | '07' · '49' |
| `datahora_alteracao` | 5 (100%) | '2024-01-11 16:18:27' · '2024-06-10 16:01:45' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '05' · '31' · '23' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (20%) | '53' |
| `ipi_codigo_enquadramento` | 1 (20%) | '999' |
| `origem` | 1 (20%) | '1' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fabricante` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'RACAO' |
| `datahora_alteracao` | 2 (100%) | '2024-01-11 16:18:27' · '2024-06-10 15:46:55' |
| `ativo` | 2 (100%) | '1' |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-01-11 16:18:27' |
| `ativo` | 1 (100%) | 1 |

