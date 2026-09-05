# Gabarito — Softcom

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `softcom` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SOFTCOM` |
| Script de mapeamento | `1 - SCRIPT WEB.txt` |
| Script de mapeamento | `2 - SCRIPT ACCESS.txt` |
| Script de mapeamento | `2 - SCRIPT REL EM EXCEL.txt` |
| Script de mapeamento | `2 - SCRIPT SQLSERVER.txt` |
| Script de mapeamento | `4 - USUARIO E SENHA SISTEMA.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 22.936 |
| `ncm` | 10.466 |
| `ajusteestoque` | 4.655 |
| `estoque` | 4.655 |
| `estoquesaldo` | 4.655 |
| `cest` | 1.234 |
| `cliente` | 1.175 |
| `pagar` | 677 |
| `receber` | 306 |
| `fornecedor` | 191 |
| `subcategoria` | 188 |
| `fabricante` | 98 |
| `categoria` | 93 |
| `unidade` | 58 |
| `grupotributacao` | 2 |
| **TOTAL** | **51.389** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 22.936 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22936 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 22936 (100%) | '1' · '2' · '3' |
| `nome` | 22936 (100%) | 'MEDALHAS ESPORTIVAS CFA M30' · 'COLETE BASICO' · 'MEDALHAS ESPORTIVAS CFA' |
| `id_grupotributacao` | 22936 (100%) | 2 |
| `id_categoria` | 22936 (100%) | 69 · 8 · 9 |
| `id_cfop` | 22936 (100%) | 289 |
| `id_cst` | 22936 (100%) | 14 |
| `id_ncm` | 22936 (100%) | 215 · 253 · 261 |
| `id_cest` | 22936 (100%) | 1 · 8 · 13 |
| `id_fabricante` | 22936 (100%) | 52 · 70 · 14 |
| `id_fornecedor` | 22936 (100%) | 130 · 1 · 120 |
| `id_unidade` | 22936 (100%) | 58 · 22 · 16 |
| `id_subcategoria` | 22936 (100%) | 112 · 1 · 142 |
| `id_empresa` | 22936 (100%) | 1 |
| `pode_desconto` | 22936 (100%) | 'S' |
| `pode_fracionado` | 22936 (100%) | 'N' |
| `pode_balanca` | 22936 (100%) | 'N' |
| `pode_lote` | 22936 (100%) | 'N' |
| `pode_comissao` | 22936 (100%) | 'S' |
| `pode_lerpeso` | 22936 (100%) | 'N' |
| `pode_atualizarncm` | 22936 (100%) | 'S' |
| `datahora_cadastro` | 22936 (100%) | '2019-01-10 12:22:39' · '2019-01-14 12:22:39' · '2019-01-15 12:22:39' |
| `datahora_alteracao` | 22936 (100%) | '2023-11-30 12:30:08' · '2023-11-30 12:48:29' |
| `qtd_embalagem` | 22936 (100%) | 1.000 |
| `tipo_produto` | 22936 (100%) | 'PRODUTO' |
| `ativo` | 22936 (100%) | '1' |
| `observacoes` | 22936 (100%) | '\nPRODUTO DE MIGRACAO: 2023-11-30 12:32:37' |
| `rms_med` | 22936 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 22936 (100%) | 'S' |
| `trib_pissaida` | 22936 (100%) | '07' |
| `trib_cofinssaida` | 22936 (100%) | '07' |
| `trib_genero` | 22936 (100%) | '83' · '95' · '64' |
| `preco_venda` | 22293 (97%) | 2.500 · 7.500 · 1.840 |
| `preco_compra` | 19915 (87%) | 0.640 · 6.000 · 0.840 |
| `valor_compra` | 19915 (87%) | 0.640 · 6.000 · 0.840 |
| `preco_custo` | 19915 (87%) | 0.620 · 0.790 · 1.110 |
| `margem_lucro` | 19023 (83%) | 303.230 · 1109.680 · 132.910 |
| `codigo_barras` | 13863 (60%) | '7899040121300' · '7899040121454' · '7909068783340' |
| `preco_venda2` | 10531 (46%) | 0.560 · 3.800 · 0.840 |
| `referencia` | 9240 (40%) | 'M30' · 'M36' · 'M43' |
| `margem_lucro2` | 4710 (21%) | 512.900 · 6.330 · 7.210 |
| `estoque` | 4655 (20%) | 2.000 · 4.000 · 3.000 |
| `estoque_minimo` | 3 (0%) | 40.000 · 12.000 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+29)_

### `ncm` — 10.466 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10466 (100%) | 1 · 2 · 3 |
| `codigo` | 10466 (100%) | '00000000' · '01012900' · '03075900' |
| `ativo` | 10466 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 18.000 · 2.000 · 25.000 |
| `vigenciainicio` | 10458 (100%) | '2023-08-20' |
| `vigenciafim` | 10458 (100%) | '2023-09-30' |
| `chave` | 10458 (100%) | '87CDAB' |
| `versao` | 10458 (100%) | '23.2.C' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 14.770 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 18.560 |
| `descricao` | 10201 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'ASININOS' |
| `ex` | 481 (5%) | '01' · '10' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 4.655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4655 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4655 (100%) | 1 |
| `id_localestoque` | 4655 (100%) | 1 |
| `id_produto` | 4655 (100%) | 100007 · 100017 · 100018 |
| `id_usuario` | 4655 (100%) | 1 |
| `estoque_desejado` | 4655 (100%) | 2.000 · 4.000 · 3.000 |
| `diferenca` | 4655 (100%) | 2.000 · 4.000 · 3.000 |
| `data_hora` | 4655 (100%) | '2023-11-30 12:34:21' |
| `obs` | 4655 (100%) | 'MIGRACAO' |
| `status` | 4655 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 4.655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4655 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4655 (100%) | 1 |
| `id_localestoque` | 4655 (100%) | 1 |
| `id_controle` | 4655 (100%) | 1 · 2 · 3 |
| `id_produto` | 4655 (100%) | 100007 · 100017 · 100018 |
| `quantidade` | 4655 (100%) | 2.000 · 4.000 · 3.000 |
| `data_hora` | 4655 (100%) | '2023-11-30 12:34:21' |
| `operacao` | 4655 (100%) | 'E' |
| `tipo` | 4655 (100%) | 'AE' |
| `descricao_tipo` | 4655 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4655 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.655 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4655 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4655 (100%) | 1 |
| `id_produto` | 4655 (100%) | 100007 · 100017 · 100018 |
| `id_localestoque` | 4655 (100%) | 1 |
| `quantidade` | 4655 (100%) | 2.000 · 4.000 · 3.000 |
| `datahora_alteracao` | 4655 (100%) | '2023-11-30 12:34:21' |

### `cest` — 1.234 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1234 (100%) | 1 · 2 · 3 |
| `cest` | 1234 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1234 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1234 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `cliente` — 1.175 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1175 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1175 (100%) | '9' · '1' |
| `nome` | 1175 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'LETICIA CLAUDIA' |
| `numero` | 1175 (100%) | 'SN' · '45' · '77' |
| `ativo` | 1175 (100%) | '1' |
| `tipo` | 1175 (100%) | 'F' · 'J' |
| `id_pais` | 1175 (100%) | 34 |
| `id_estado` | 1175 (100%) | 22 · 16 · 4 |
| `id_cidade` | 1175 (100%) | 51 · 1581 · 1532 |
| `id_estado2` | 1175 (100%) | 22 · 16 · 4 |
| `id_cidade2` | 1175 (100%) | 51 · 1581 · 1532 |
| `id_empresa` | 1175 (100%) | 1 |
| `data_cadastro` | 1175 (100%) | '2019-09-25' · '2019-02-28' · '2019-03-13' |
| `pode_aprazo` | 1175 (100%) | 'S' |
| `pode_cartacobranca` | 1175 (100%) | 'S' |
| `tabela_preco` | 1175 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1175 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1175 (100%) | '(  )    -    ' |
| `avalista_cpf` | 1173 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1173 (100%) | '(  )    -    ' |
| `obs` | 1173 (100%) | 'FONE-1: \nCONTATO: 81993956614\nMIGRACAO SOFTCOM: 2023-11-3 · 'FONE-1: 81991709526\nCONTATO: \nMIGRACAO SOFTCOM: 2023-11-3 · 'FONE-1: \nCONTATO: \nMIGRACAO SOFTCOM: 2023-11-30 12:24:42' |
| `numero_cartao` | 1173 (100%) | '2' · '3' · '4' |
| `cpf_cnpj` | 1130 (96%) | '00000000000' · '10865119481' · '10509082440' |
| `endereco` | 235 (20%) | 'AV. PROF. M. GORETTI DE AMORIM MARINHO' · 'ALCIONE DE ALBUQUERQUE' · 'JOAO NUNES' |
| `bairro` | 230 (20%) | 'CENTRO' · 'SOL POENTE' · 'PRIVE RIO IPOJUCA' |
| `cep` | 228 (19%) | '55490000' · '55036445' · '55643782' |
| `razao_social` | 150 (13%) | 'PREFEITURA MUNICIPAL DE ALAGOINHA' · 'ESCOLA EZEQUIEL BERTINO DE ALMEIDA' · 'IGREJA EVANGELICA ASSEMBLEIA DE DEUS' |
| `nascimento_adi` | 139 (12%) | '1995-06-25' · '1981-05-14' · '1969-12-25' |
| `email_adi` | 98 (8%) | 'michaelggl@hotmail.com' · 'simoncosta_g@hotmail.com' · 'nelson.franca@hotmail.com' |
| `ie` | 38 (3%) | 'ISENTO' · '053520700' · '024073610' |
| `rg` | 14 (1%) | '9007495' · '8333205' · '5787421' |
| `sexo_adi` | 4 (0%) | ' ' |
| `estcivil_adi` | 4 (0%) | ' ' |
| `datahora_alteracao` | 4 (0%) | '2023-07-06 09:38:33' · '2023-11-30 12:45:13' · '2023-11-30 12:45:11' |
| `im` | 2 (0%) | '90599377' · '90012176' |

_Sempre vazias:_ `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+34)_

### `pagar` — 677 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 677 (100%) | 1 · 2 · 3 |
| `id_usuario` | 677 (100%) | 1 |
| `id_empresa` | 677 (100%) | 1 |
| `id_pagamento` | 677 (100%) | 46 |
| `id_planocontas` | 677 (100%) | 108 |
| `id_fornecedor` | 677 (100%) | 124 · 109 · 67 |
| `id_contamovimento` | 677 (100%) | 1 |
| `tipo` | 677 (100%) | 'FP' |
| `status` | 677 (100%) | 'CA' |
| `documento` | 677 (100%) | '00' |
| `lancamento` | 677 (100%) | '2019-02-27' · '2019-02-13' · '2019-02-12' |
| `emissao` | 677 (100%) | '2019-02-27 12:25:19' · '2019-02-13 12:25:19' · '2019-02-12 12:25:19' |
| `vencimento` | 677 (100%) | '2019-03-29' · '2019-03-27' · '2019-03-12' |
| `parcela` | 677 (100%) | '1/1' |
| `valor_original` | 677 (100%) | 700.000 · 1915.370 · 3467.790 |
| `valor` | 677 (100%) | 700.000 · 1915.370 · 3467.790 |
| `historico` | 677 (100%) | 'MIGRACAO SOFTCOM: 2023-11-30 12:25:19' |
| `obs` | 677 (100%) | 'Fornecedor: VALTER PEREIRA SANTOS EPP\nCategoria: FORNECEDO · 'Fornecedor: SB MATERIAIS ESPORTIVOS LTDA\nCategoria: FORNEC · 'Fornecedor: ADIDAS DO BRASIL LTDA\nCategoria: FORNECEDOR\nU |
| `numero_nf` | 600 (89%) | '3094' · '39176' · '3197343' |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `receber` — 306 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 306 (100%) | 1 · 2 · 3 |
| `id_empresa` | 306 (100%) | 1 |
| `id_cliente` | 306 (100%) | 853 · 237 · 989 |
| `id_usuario` | 306 (100%) | 1 |
| `id_cobrador` | 306 (100%) | 1 |
| `id_vendedor` | 306 (100%) | 1 |
| `id_operador` | 306 (100%) | 1 |
| `id_pagamento` | 306 (100%) | 6 |
| `id_planocontas` | 306 (100%) | 28 |
| `id_contamovimento` | 306 (100%) | 1 |
| `id_convenio` | 306 (100%) | 1 |
| `tipo` | 306 (100%) | 'FD' |
| `status` | 306 (100%) | 'CA' |
| `documento` | 306 (100%) | '00' |
| `n_documento` | 306 (100%) | '21039' · '21554' · '21592' |
| `lancamento` | 306 (100%) | '2021-03-02' · '2021-04-07' · '2021-04-19' |
| `emissao` | 306 (100%) | '2021-03-02 12:29:37' · '2021-04-07 12:29:37' · '2021-04-19 12:29:37' |
| `vencimento` | 306 (100%) | '2021-05-01' · '2021-10-10' · '2021-06-20' |
| `parcela` | 306 (100%) | '1/1' · '6/6' · '2/2' |
| `valor_original` | 306 (100%) | 155.000 · 100.000 · 24.542 |
| `historico` | 306 (100%) | 'MIGRACAO SOFTCOM: 2023-11-30 12:29:37' |
| `obs` | 306 (100%) | 'Cliente: CARL (AMIGO DE ROBÃLIO)\nPagamento: DUPLICATA EM  · 'Cliente: FINAL\nPagamento: CARTÃO\nUsuario: RAFAELLE' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 191 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 191 (100%) | 1 · 2 · 67 |
| `id_empresa` | 191 (100%) | 1 |
| `id_estado` | 191 (100%) | 14 · 24 · 21 |
| `id_cidade` | 191 (100%) | 184 · 3882 · 4858 |
| `tipo` | 191 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 191 (100%) | 'SEL' · 'Outros' |
| `nome` | 191 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ADIDAS DO BRASIL LTDA' |
| `fone` | 191 (100%) | '(  )     -   ' · '(  )    -    ' |
| `fax` | 191 (100%) | '(  )     -   ' · '(  )    -    ' |
| `ativo` | 191 (100%) | '1' |
| `obs` | 189 (99%) | 'FONE-1: \nFONE-2: \nCONTATO: \nFONES: \n\nMIGRACAO SOFTCOM: · 'FONE-1: \nFONE-2: \nCONTATO: 54 3224 5500\nFONES: \n\nMIGRA |
| `cnpj_cpf` | 128 (67%) | '00.000.000/0000-00' · '42.274.696/0025-61' · '93.122.125/0001-75' |
| `razao_social` | 127 (66%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ADIDAS DO BRASIL LTDA' |
| `endereco` | 93 (49%) | 'RUA PATAXÃS' · 'RUA JOSE MICHELON' · 'RODOVIA ITAJUIPE COARACI' |
| `ie` | 87 (46%) | '298144017112' · '0290261104' · '50204513' |
| `bairro` | 84 (44%) | 'SEM BAIRRO' · 'PATAXÃS' · 'NOSSA SENHORA DE FATIMA' |
| `cep` | 79 (41%) | '06833073' · '95041310' · '45630000' |
| `numero` | 46 (24%) | '81' · 'S N' · '96' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `subcategoria` — 188 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 188 (100%) | 1 · 2 · 3 |
| `id_categoria` | 188 (100%) | 1 · 93 · 66 |
| `nome` | 188 (100%) | 'PADRAO' · 'AGASALHO' · 'AGULHA P/ BOLAS' |
| `datahora_alteracao` | 188 (100%) | '2023-07-06 09:38:33' · '2023-11-30 12:10:43' |
| `ativo` | 188 (100%) | 1 |

### `fabricante` — 98 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 98 (100%) | 1 · 2 · 3 |
| `nome` | 98 (100%) | 'PADRAO' · 'ADIDAS' · 'AGEL MEDALHAS' |
| `datahora_alteracao` | 98 (100%) | '2023-07-06 09:38:33' · '2023-11-30 11:52:26' |
| `ativo` | 98 (100%) | '1' |

### `categoria` — 93 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 93 (100%) | 1 · 2 · 3 |
| `nome` | 93 (100%) | 'PADRAO' · '14' · '15' |
| `pode_gourmet` | 93 (100%) | 'SIM' |
| `datahora_alteracao` | 93 (100%) | '2023-07-06 09:38:33' · '2023-11-30 11:56:47' |
| `ativo` | 93 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 58 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 58 (100%) | 1 · 2 · 3 |
| `descricao` | 58 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 58 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 58 (100%) | '2023-07-06 09:38:33' · '2023-11-30 11:55:26' |
| `ativo` | 58 (100%) | '1' |
| `nome` | 21 (36%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'PE' |
| `id_estado` | 2 (100%) | 14 · 16 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' |
| `cofins_saida` | 2 (100%) | '07' |
| `datahora_alteracao` | 2 (100%) | '2023-07-06 09:38:33' · '2023-11-30 12:39:39' |
| `ativo` | 2 (100%) | '1' |
| `ipi_cst` | 1 (50%) | '53' |
| `ipi_codigo_enquadramento` | 1 (50%) | '999' |
| `genero` | 1 (50%) | '83' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

