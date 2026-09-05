# Gabarito — Expert Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `expertsistemas` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\EXPERT SISTEMAS` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.462 |
| `produto` | 6.243 |
| `ajusteestoque` | 2.965 |
| `estoquesaldo` | 2.965 |
| `estoque` | 2.965 |
| `cest` | 1.250 |
| `cliente` | 818 |
| `fabricante` | 283 |
| `pagar` | 257 |
| `receber` | 158 |
| `fornecedor` | 106 |
| `unidade` | 51 |
| `categoria` | 30 |
| `grupotributacao` | 17 |
| **TOTAL** | **28.570** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.462 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10462 (100%) | 1 · 2 · 3 |
| `codigo` | 10462 (100%) | '00000000' · '12119090' · '14049090' |
| `ativo` | 10462 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 18.000 · 7.000 · 25.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 19.470 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 19.530 · 18.550 |
| `descricao` | 10338 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 6.243 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6243 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 6243 (100%) | '2' · '31160' · '31180' |
| `nome` | 6243 (100%) | ':' · 'TINTURA P CABELO 50 CASTANHO CLARO' · 'TINTURA P CABELO 8 LOURO CLARO' |
| `id_grupotributacao` | 6243 (100%) | 13 · 5 · 7 |
| `id_categoria` | 6243 (100%) | 1 · 5 · 30 |
| `id_cfop` | 6243 (100%) | 289 · 355 |
| `id_cst` | 6243 (100%) | 22 · 14 · 21 |
| `id_ncm` | 6243 (100%) | 1 · 38 · 71 |
| `id_cest` | 6243 (100%) | 1 |
| `id_fabricante` | 6243 (100%) | 1 · 170 · 28 |
| `id_fornecedor` | 6243 (100%) | 1 |
| `id_unidade` | 6243 (100%) | 1 · 16 · 31 |
| `id_subcategoria` | 6243 (100%) | 1 |
| `id_empresa` | 6243 (100%) | 1 |
| `pode_desconto` | 6243 (100%) | 'S' |
| `pode_fracionado` | 6243 (100%) | 'N' · 'S' |
| `pode_balanca` | 6243 (100%) | 'N' |
| `pode_lote` | 6243 (100%) | 'N' |
| `pode_comissao` | 6243 (100%) | 'S' |
| `pode_lerpeso` | 6243 (100%) | 'N' |
| `pode_atualizarncm` | 6243 (100%) | 'S' |
| `datahora_cadastro` | 6243 (100%) | '2019-06-29 08:13:33' · '2018-03-14 08:13:33' · '2018-01-27 08:13:33' |
| `datahora_alteracao` | 6243 (100%) | '2023-12-20 10:41:03' · '2023-12-20 10:58:51' · '2023-12-20 10:58:19' |
| `qtd_embalagem` | 6243 (100%) | 1.000 |
| `tipo_produto` | 6243 (100%) | 'PRODUTO' |
| `observacoes` | 6243 (100%) | '\nPRODUTO DE MIGRACAO: 2023-12-20 10:41:23' |
| `rms_med` | 6243 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 6243 (100%) | 'S' |
| `trib_pissaida` | 6243 (100%) | '07' |
| `trib_cofinssaida` | 6243 (100%) | '07' |
| `preco_venda` | 6240 (100%) | 23.900 · 33.900 · 0.300 |
| `ativo` | 6237 (100%) | '1' |
| `preco_compra` | 6230 (100%) | 15.750 · 23.130 · 0.070 |
| `valor_compra` | 6230 (100%) | 15.750 · 23.130 · 0.070 |
| `preco_custo` | 6230 (100%) | 15.750 · 23.130 · 0.070 |
| `margem_lucro` | 6200 (99%) | 51.750 · 46.560 · 328.570 |
| `referencia` | 6164 (99%) | '2' · 'WELLA' · 'LOREAL PARIS' |
| `codigo_barras` | 6048 (97%) | '7501007454801' · '7896014140633' · '31357' |
| `trib_genero` | 5401 (87%) | '00' · '33' · '44' |
| `preco_venda2` | 4902 (79%) | 22.770 · 30.510 · 0.150 |
| `margem_lucro2` | 4818 (77%) | 44.570 · 31.910 · 114.290 |
| `estoque` | 2965 (47%) | 4.000 · 2.000 · 6.000 |
| `estoque_minimo` | 888 (14%) | 1.000 · 10.000 · 20.000 |
| `origem_produto` | 706 (11%) | '5' · '1' · '2' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |
| `descricao` | 1 (0%) | 'SFERA' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`
 _(+27)_

### `ajusteestoque` — 2.965 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2965 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2965 (100%) | 1 |
| `id_localestoque` | 2965 (100%) | 1 |
| `id_produto` | 2965 (100%) | 100002 · 100004 · 100005 |
| `id_usuario` | 2965 (100%) | 1 |
| `estoque_desejado` | 2965 (100%) | 4.000 · 2.000 · 6.000 |
| `diferenca` | 2965 (100%) | 4.000 · 2.000 · 6.000 |
| `data_hora` | 2965 (100%) | '2023-12-20 10:51:27' |
| `obs` | 2965 (100%) | 'MIGRACAO' |
| `status` | 2965 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 2.965 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2965 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2965 (100%) | 1 |
| `id_produto` | 2965 (100%) | 100002 · 100004 · 100005 |
| `id_localestoque` | 2965 (100%) | 1 |
| `quantidade` | 2965 (100%) | 4.000 · 2.000 · 6.000 |
| `datahora_alteracao` | 2965 (100%) | '2023-12-20 10:51:27' |

### `estoque` — 2.965 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2965 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2965 (100%) | 1 |
| `id_localestoque` | 2965 (100%) | 1 |
| `id_controle` | 2965 (100%) | 1 · 2 · 3 |
| `id_produto` | 2965 (100%) | 100002 · 100004 · 100005 |
| `quantidade` | 2965 (100%) | 4.000 · 2.000 · 6.000 |
| `data_hora` | 2965 (100%) | '2023-12-20 10:51:27' |
| `operacao` | 2965 (100%) | 'E' |
| `tipo` | 2965 (100%) | 'AE' |
| `descricao_tipo` | 2965 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2965 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `cliente` — 818 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 818 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 818 (100%) | '9' |
| `nome` | 818 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · '* CLIENTE NAO INFORMADO' |
| `numero` | 818 (100%) | 'SN' · '769A' · '295' |
| `ativo` | 818 (100%) | '1' |
| `tipo` | 818 (100%) | 'F' |
| `id_pais` | 818 (100%) | 34 |
| `id_estado` | 818 (100%) | 22 · 11 |
| `id_cidade` | 818 (100%) | 51 · 2438 |
| `id_estado2` | 818 (100%) | 22 · 11 |
| `id_cidade2` | 818 (100%) | 51 · 2438 |
| `id_empresa` | 818 (100%) | 1 |
| `data_cadastro` | 818 (100%) | '2019-09-25' · '2023-12-20' |
| `pode_aprazo` | 818 (100%) | 'S' |
| `pode_cartacobranca` | 818 (100%) | 'S' |
| `tabela_preco` | 818 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 818 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 818 (100%) | '(  )    -    ' |
| `obs` | 816 (100%) | 'FONE: \nCEL: \nINF: ' · 'FONE: \nCEL: (34)91774546\nINF: ' · 'FONE: \nCEL: (34)91480965\nINF: ' |
| `numero_cartao` | 816 (100%) | '1' · '10262' · '11670' |
| `avalista_cpf` | 815 (100%) | '   .   .   -  ' |
| `avalista_fone` | 815 (100%) | '(  )    -    ' |
| `nascimento_adi` | 519 (63%) | '1995-12-10' · '1965-09-13' · '1990-05-25' |
| `endereco` | 304 (37%) | 'RUA TENENTE REIS' · 'RUA LINDOLFO FAGUNDES SILVA' · 'RUA PARAIBA' |
| `cep` | 253 (31%) | '38140000' · '3814000' · '38100000' |
| `cpf_cnpj` | 237 (29%) | '00000000000' · '63892588872' · '47654929668' |
| `bairro` | 195 (24%) | 'CENTRO' · 'RODOVIARIO' · 'OLIVEIRA' |
| `rg` | 160 (20%) | 'M3198267' · 'MG10200450' · 'MG18120782' |
| `tel_comercial` | 48 (6%) | '(34)99203-3240' · '(34)99799-7997' · '(34)99997-0712' |
| `apelido_adi` | 43 (5%) | 'CONSUMIDOR' · 'AR DISTRIBUIDORA' · 'PROFESSORA' |
| `telefone` | 39 (5%) | '(34)93431-1664' · '(34)93431-2003' · '(34)93431-1831' |
| `sexo_adi` | 5 (1%) | ' ' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `datahora_alteracao` | 5 (1%) | '2023-07-06 09:38:33' · '2023-12-20 10:55:34' · '2023-12-20 10:59:30' |

_Sempre vazias:_ `ie`, `im`, `razao_social`, `referencia`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+35)_

### `fabricante` — 283 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 283 (100%) | 1 · 2 · 3 |
| `nome` | 283 (100%) | 'PADRAO' · '3M' · 'ABELHA RAINHA' |
| `datahora_alteracao` | 283 (100%) | '2023-07-06 09:38:33' · '2023-12-20 08:12:54' |
| `ativo` | 283 (100%) | '1' |

### `pagar` — 257 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 257 (100%) | 1 · 2 · 3 |
| `id_usuario` | 257 (100%) | 1 |
| `id_empresa` | 257 (100%) | 1 |
| `id_pagamento` | 257 (100%) | 46 |
| `id_planocontas` | 257 (100%) | 108 |
| `id_fornecedor` | 257 (100%) | 1 · 12 · 7 |
| `id_contamovimento` | 257 (100%) | 1 |
| `tipo` | 257 (100%) | 'FP' |
| `status` | 257 (100%) | 'CA' |
| `documento` | 257 (100%) | '00' |
| `lancamento` | 257 (100%) | '2017-10-27' · '2018-02-07' · '2018-04-12' |
| `emissao` | 257 (100%) | '2017-10-27 10:22:45' · '2018-02-07 10:22:45' · '2018-04-12 10:22:45' |
| `vencimento` | 257 (100%) | '2017-11-16' · '2018-01-31' · '2018-05-15' |
| `parcela` | 257 (100%) | '1/1' |
| `valor_original` | 257 (100%) | 6.850 · 215.030 · 386.000 |
| `valor` | 257 (100%) | 6.850 · 215.030 · 386.000 |
| `historico` | 257 (100%) | 'MIGRACAO: 2023-12-20' |
| `valor_arec` | 257 (100%) | 6.850 · 215.030 · 386.000 |
| `obs` | 257 (100%) | 'DOC: 800650##1\nCONTROLE: 20171027162750\nHISTORICO: LANC N · 'DOC: \nCONTROLE: 20180207161429\nHISTORICO: CONTRIBUICAO SI · 'DOC: \nCONTROLE: 20180412082114\nHISTORICO: CHEQUE NÂº 8500 |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `receber` — 158 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 158 (100%) | 1 · 2 · 3 |
| `id_empresa` | 158 (100%) | 1 |
| `id_cliente` | 158 (100%) | 1 · 133 · 140 |
| `id_usuario` | 158 (100%) | 1 |
| `id_cobrador` | 158 (100%) | 1 |
| `id_vendedor` | 158 (100%) | 1 |
| `id_operador` | 158 (100%) | 1 |
| `id_pagamento` | 158 (100%) | 6 |
| `id_planocontas` | 158 (100%) | 28 |
| `id_contamovimento` | 158 (100%) | 1 |
| `tipo` | 158 (100%) | 'FD' |
| `status` | 158 (100%) | 'CA' |
| `documento` | 158 (100%) | '00' |
| `n_documento` | 158 (100%) | 'REC-20180126' · 'REC-20180129' · 'REC-20180130' |
| `lancamento` | 158 (100%) | '2018-01-26' · '2018-01-29' · '2018-01-30' |
| `emissao` | 158 (100%) | '2018-01-26 08:20:37' · '2018-01-29 08:20:37' · '2018-01-30 08:20:37' |
| `vencimento` | 158 (100%) | '2018-02-26' · '2018-02-28' · '2018-01-29' |
| `parcela` | 158 (100%) | '1/1' |
| `valor_original` | 158 (100%) | 19.900 · 27.900 · 11.000 |
| `historico` | 158 (100%) | 'MIGRACAO: 2023-12-20' |
| `obs` | 158 (100%) | 'HISTORICO: NATURA - Parc: 1 de 1\nPLANO: RECEITAS DIVERSAS' · 'HISTORICO: CREME NATURA - Parc: 1 de 1\nPLANO: RECEITAS DIV · 'HISTORICO: NATURA: CREME PARA SILMA - Parc: 1 de 1\nPLANO:  |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 106 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 106 (100%) | 1 · 2 · 3 |
| `id_empresa` | 106 (100%) | 1 |
| `id_estado` | 106 (100%) | 14 · 11 · 24 |
| `id_cidade` | 106 (100%) | 184 · 2438 |
| `tipo` | 106 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 106 (100%) | 'SEL' · 'Outros' |
| `nome` | 106 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RITA DE CASSIA ARANTES SILVA SANTOS' |
| `fone` | 106 (100%) | '(  )     -   ' · '(  )    -    ' · '(34)93326-7514' |
| `fax` | 106 (100%) | '(  )     -   ' · '(34)93660-1430' · '(34)98885-7747' |
| `ativo` | 106 (100%) | '1' |
| `obs` | 104 (98%) | 'FONE: \nCEL: (34)3660-1430\nFAX: \nINF: ' · 'FONE: \nCEL: (34)8885-7747\nFAX: \nINF: ' · 'FONE: \nCEL: \nFAX: \nINF: ' |
| `endereco` | 91 (86%) | 'R. LINDOLFO FAGUNDES SILVA' · 'AV JERUSALEM' · 'R ELIZABETE CINTRA GERVASIO' |
| `razao_social` | 89 (84%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ANTONIO JORGE CLEMENTE - ME' |
| `cnpj_cpf` | 89 (84%) | '00.000.000/0000-00' · '08.706.109/0001-50' · '04.754.317/0001-74' |
| `bairro` | 89 (84%) | 'SEM BAIRRO' · 'RODOVIARIO' · 'CANAA' |
| `cep` | 85 (80%) | '38140000' · '38183970' · '38040500' |
| `numero` | 84 (79%) | '295' · '619' · '260' |
| `ie` | 79 (75%) | '001.056.722/0010' · '7011510020056' · '7020457420058' |
| `email_site` | 5 (5%) | 'sac@globalcosmeticos.com.br' · 'CONTATO@PHSDOBRASIL.COM.BR' · 'sac@gwbella.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 51 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 51 (100%) | 1 · 2 · 3 |
| `descricao` | 51 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 51 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 51 (100%) | '2023-07-06 09:38:33' · '2023-12-20 08:12:17' |
| `ativo` | 51 (100%) | '1' |
| `nome` | 21 (41%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 30 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 30 (100%) | 1 · 2 · 3 |
| `nome` | 30 (100%) | 'PADRAO' · 'ACESSORIOS' · 'BRINDE' |
| `pode_gourmet` | 30 (100%) | 'SIM' |
| `datahora_alteracao` | 30 (100%) | '2023-07-06 09:38:33' · '2023-12-20 08:12:24' |
| `ativo` | 30 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 17 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17 (100%) | 1 · 2 · 3 |
| `nome` | 17 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 17 (100%) | 'PA' · 'MG' |
| `id_estado` | 17 (100%) | 14 · 11 |
| `id_ncm` | 17 (100%) | 1 |
| `id_cst` | 17 (100%) | 14 · 13 · 15 |
| `id_cfop` | 17 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 17 (100%) | 414 |
| `id_cfop_devolucao` | 17 (100%) | 23 |
| `id_cfop_transferencia` | 17 (100%) | 311 |
| `ncm` | 17 (100%) | '00000000' |
| `pis_saida` | 17 (100%) | '07' |
| `cofins_saida` | 17 (100%) | '07' |
| `datahora_alteracao` | 17 (100%) | '2023-07-06 09:38:33' · '2023-12-20 10:52:16' |
| `ativo` | 17 (100%) | '1' |
| `genero` | 16 (94%) | '39' · '33' · '68' |
| `icms_observacao_fiscal` | 16 (94%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 11 (65%) | '2' · '5' · '1' |
| `ipi_cst` | 1 (6%) | '53' |
| `ipi_codigo_enquadramento` | 1 (6%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

