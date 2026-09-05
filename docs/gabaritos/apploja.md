# Gabarito — Apploja

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `apploja` |
| Grupo / origem | access |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\APPLOJA` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `3 - OBS PARA PEGAR BANCO E FAZER MIGRAÇÃO.txt` |
| Script de mapeamento | `4 - TABELAS QUE PRECISO.txt` |
| Script de mapeamento | `5 - COLUNAS DE PRODUTOS QUE PRECISO.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.448 |
| `cest` | 1.250 |
| `produto` | 855 |
| `ajusteestoque` | 597 |
| `estoque` | 597 |
| `estoquesaldo` | 597 |
| `receber` | 442 |
| `cliente` | 178 |
| `pagar` | 58 |
| `unidade` | 38 |
| `fornecedor` | 33 |
| `fabricante` | 20 |
| `categoria` | 6 |
| `grupotributacao` | 2 |
| `subcategoria` | 2 |
| **TOTAL** | **15.123** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.448 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10448 (100%) | 1 · 2 · 3 |
| `codigo` | 10448 (100%) | '00000000' · '10051000' · '10059090' |
| `ativo` | 10448 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 17.500 · 39.000 · 1.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 21.500 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 15.450 · 19.050 |
| `descricao` | 10286 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `produto` — 855 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 855 (100%) | 100000 · 100001 · 100002 |
| `id_grupotributacao` | 855 (100%) | 2 |
| `id_categoria` | 855 (100%) | 4 · 1 · 6 |
| `id_cfop` | 855 (100%) | 289 |
| `id_cst` | 855 (100%) | 14 |
| `id_ncm` | 855 (100%) | 77 · 1 · 53 |
| `id_cest` | 855 (100%) | 1 |
| `id_fabricante` | 855 (100%) | 6 · 1 · 19 |
| `id_fornecedor` | 855 (100%) | 1 · 8 · 31 |
| `id_unidade` | 855 (100%) | 1 · 6 · 9 |
| `id_subcategoria` | 855 (100%) | 1 · 2 |
| `id_empresa` | 855 (100%) | 1 |
| `pode_desconto` | 855 (100%) | 'S' |
| `pode_fracionado` | 855 (100%) | 'N' · 'S' |
| `pode_balanca` | 855 (100%) | 'N' |
| `pode_lote` | 855 (100%) | 'N' |
| `pode_comissao` | 855 (100%) | 'S' |
| `pode_lerpeso` | 855 (100%) | 'N' |
| `pode_atualizarncm` | 855 (100%) | 'S' |
| `datahora_cadastro` | 855 (100%) | '2022-05-14 17:18:04' · '2022-05-16 17:18:04' · '2022-05-17 17:18:04' |
| `datahora_alteracao` | 855 (100%) | '2023-03-15 11:15:03' · '2023-03-15 11:29:21' · '2023-03-15 11:29:07' |
| `desconto_max` | 855 (100%) | 100.000 |
| `qtd_embalagem` | 855 (100%) | 1.000 |
| `tipo_produto` | 855 (100%) | 'PRODUTO' |
| `observacoes` | 855 (100%) | '\nPRODUTO DE MIGRACAO: 2023-03-15 11:15:07' |
| `rms_med` | 855 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 855 (100%) | 'S' |
| `trib_pissaida` | 855 (100%) | '99' |
| `trib_cofinssaida` | 855 (100%) | '99' |
| `trib_genero` | 855 (100%) | '38' · '00' · '30' |
| `codigo` | 842 (98%) | '00010' · '93' · '94' |
| `preco_compra` | 842 (98%) | 126.000 · 29.000 · 420.000 |
| `valor_compra` | 842 (98%) | 126.000 · 29.000 · 420.000 |
| `preco_custo` | 842 (98%) | 126.000 · 29.000 · 420.000 |
| `referencia` | 835 (98%) | '2' · '3' · '4' |
| `nome` | 830 (97%) | 'TOPLINE 1L BOEHRINGER 7898053772318 LOTE 206/22' · 'CYPERMIL POUR ON LT - OURO FINO' · 'ACIENDEL POUR-ON PLUS LT' |
| `ativo` | 830 (97%) | '1' |
| `preco_venda` | 824 (96%) | 165.000 · 48.000 · 525.000 |
| `margem_lucro` | 809 (95%) | 30.950 · 65.520 · 25.000 |
| `estoque` | 597 (70%) | 28.000 · 1.000 · 4.000 |
| `codigo_barras` | 483 (56%) | '88293' · '66689' · '81388' |
| `preco_venda2` | 97 (11%) | 546.000 · 35.000 · 6.500 |
| `margem_lucro2` | 96 (11%) | 30.000 · 95.530 · 117.390 |
| `descricao` | 69 (8%) | 'TOP LINE POUR-ON, CARRAPATICIDA E INSETICIDA  COTEM FIPRONI · 'DORAMECTIN 1,00 G VEICULO Q.S.P 100,00 ML INDICACOES: BOVIN |
| `trib_icmsaliqsaida` | 13 (2%) | 18.000 · 1.000 · 21.000 |
| `local` | 11 (1%) | 'LOJA TRIUNFO' · 'LOJA' · 'loja' |
| `estoque_minimo` | 4 (0%) | 5.000 · 3.000 · 2.000 |
| `tipo_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |
| `preco_venda3` | 1 (0%) | 68.000 |
| `margem_lucro3` | 1 (0%) | 30.770 |
| `estoque_max` | 1 (0%) | 5.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`
 _(+16)_

### `ajusteestoque` — 597 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 597 (100%) | 1 · 2 · 3 |
| `id_empresa` | 597 (100%) | 1 |
| `id_localestoque` | 597 (100%) | 1 |
| `id_produto` | 597 (100%) | 100000 · 100003 · 100008 |
| `id_usuario` | 597 (100%) | 1 |
| `estoque_desejado` | 597 (100%) | 28.000 · 1.000 · 4.000 |
| `diferenca` | 597 (100%) | 28.000 · 1.000 · 4.000 |
| `data_hora` | 597 (100%) | '2023-03-15 11:16:51' |
| `obs` | 597 (100%) | 'MIGRACAO' |
| `status` | 597 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 597 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 597 (100%) | 1 · 2 · 3 |
| `id_empresa` | 597 (100%) | 1 |
| `id_localestoque` | 597 (100%) | 1 |
| `id_controle` | 597 (100%) | 1 · 2 · 3 |
| `id_produto` | 597 (100%) | 100000 · 100003 · 100008 |
| `quantidade` | 597 (100%) | 28.000 · 1.000 · 4.000 |
| `data_hora` | 597 (100%) | '2023-03-15 11:16:51' |
| `operacao` | 597 (100%) | 'E' |
| `tipo` | 597 (100%) | 'AE' |
| `descricao_tipo` | 597 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 597 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 597 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 597 (100%) | 1 · 2 · 3 |
| `id_empresa` | 597 (100%) | 1 |
| `id_produto` | 597 (100%) | 100000 · 100003 · 100008 |
| `id_localestoque` | 597 (100%) | 1 |
| `quantidade` | 597 (100%) | 28.000 · 1.000 · 4.000 |
| `datahora_alteracao` | 597 (100%) | '2023-03-15 11:16:51' |

### `receber` — 442 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 442 (100%) | 1 · 2 · 3 |
| `id_empresa` | 442 (100%) | 1 |
| `id_cliente` | 442 (100%) | 43 · 34 · 14 |
| `id_usuario` | 442 (100%) | 1 |
| `id_cobrador` | 442 (100%) | 1 |
| `id_vendedor` | 442 (100%) | 1 |
| `id_operador` | 442 (100%) | 1 |
| `id_pagamento` | 442 (100%) | 6 |
| `id_planocontas` | 442 (100%) | 29 |
| `id_contamovimento` | 442 (100%) | 1 |
| `tipo` | 442 (100%) | 'FD' |
| `status` | 442 (100%) | 'CA' |
| `documento` | 442 (100%) | '00' |
| `n_documento` | 442 (100%) | 'PD1497' · 'PD1507' · 'PD1530' |
| `lancamento` | 442 (100%) | '2022-05-21' · '2022-05-23' · '2022-05-24' |
| `emissao` | 442 (100%) | '2022-05-21 10:25:48' · '2022-05-23 10:25:48' · '2022-05-24 10:25:48' |
| `vencimento` | 442 (100%) | '2022-05-21' · '2022-05-23' · '2022-05-24' |
| `parcela` | 442 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 442 (100%) | 16.890 · 190.740 · 18.420 |
| `historico` | 442 (100%) | 'MIGRACAO APP LOJA: 2023-03-15 10:25:48' |
| `obs` | 442 (100%) | 'PEDIDO: PD1497\nFUNCIONARIO: ELIONAI\nCLIENTE: NATALIA ALME · 'PEDIDO: PD1507\nFUNCIONARIO: ELIONAI\nCLIENTE: NATALIA ALME · 'PEDIDO: PD1530\nFUNCIONARIO: ELIONAI\nCLIENTE: MARIA LENILS |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 178 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 178 (100%) | 1 · 2 · 4 |
| `ie_indicador` | 178 (100%) | '9' |
| `nome` | 178 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ARTENIZA MARIA DA SILVA' |
| `ativo` | 178 (100%) | '1' |
| `tipo` | 178 (100%) | 'F' · 'J' |
| `id_pais` | 178 (100%) | 34 |
| `id_estado` | 178 (100%) | 22 |
| `id_cidade` | 178 (100%) | 51 · 53 · 49 |
| `id_estado2` | 178 (100%) | 22 |
| `id_cidade2` | 178 (100%) | 51 · 53 · 49 |
| `id_empresa` | 178 (100%) | 1 |
| `data_cadastro` | 178 (100%) | '2019-09-25' · '2022-05-14' · '2022-05-17' |
| `pode_aprazo` | 178 (100%) | 'S' |
| `pode_cartacobranca` | 178 (100%) | 'S' |
| `tabela_preco` | 178 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 178 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 178 (100%) | '(  )    -    ' |
| `obs` | 176 (99%) | 'CONTATO: \nTEL: \nCEL: (69) 99287-2796\nTEL-2: \nFAX: \nMIG · 'CONTATO: \nTEL: \nCEL: \nTEL-2: \nFAX: \nMIGRACAO APPLOJA:  |
| `avalista_cpf` | 172 (97%) | '   .   .   -  ' |
| `avalista_fone` | 172 (97%) | '(  )    -    ' |
| `cpf_cnpj` | 154 (87%) | '00000000000' · '88375480282' · '01654274267' |
| `cep` | 134 (75%) | '76860000' · '76860971' · '76820468' |
| `limite_credito` | 132 (74%) | 300.000 · 700.000 · 2000.000 |
| `bairro` | 115 (65%) | 'TRIUNFO' · 'TRUNFO' · 'RUA DO SOL' |
| `nascimento_adi` | 85 (48%) | '1960-11-29' · '2003-05-13' · '2000-05-29' |
| `tel_comercial` | 83 (47%) | '(69)99287-2796' · '(69)93900-626' · '(69)99248-0218' |
| `apelido_adi` | 77 (43%) | 'ONOFRE' · 'JOSE DOS PASTOS' · 'CEARA' |
| `endereco` | 57 (32%) | 'SITIO FRUTAO' · 'SITIO NICOLAS' · '19' |
| `numero` | 50 (28%) | '7' · '43' · '905' |
| `rg` | 45 (25%) | '1760437' · '451134' · '1622527' |
| `referencia` | 39 (22%) | 'RUA LIBERDADE' · 'CENTRO' · 'RUA DOM PREDRO' |
| `sexo_adi` | 8 (4%) | ' ' |
| `estcivil_adi` | 8 (4%) | ' ' |
| `datahora_alteracao` | 8 (4%) | '2022-04-20 10:31:31' · '2023-03-15 11:26:42' · '2023-03-15 11:26:19' |
| `email_adi` | 6 (3%) | 'carlosmaiorquim@gmail.com' · 'vm490166@gmail.com' · 'sselionai@gmail.com' |
| `telefone` | 5 (3%) | '(69)9811-55051' · '(69)9335-0943' · '69993435552' |
| `razao_social` | 2 (1%) | 'COOPERLAT' · 'CONSELHO ESCOLAR DA ESCOLA MUNICIPAL DE ENSINO FUNDAMENTAL  |

_Sempre vazias:_ `ie`, `im`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `pagar` — 58 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 58 (100%) | 1 · 2 · 3 |
| `id_usuario` | 58 (100%) | 1 |
| `id_empresa` | 58 (100%) | 1 |
| `id_pagamento` | 58 (100%) | 46 |
| `id_planocontas` | 58 (100%) | 108 |
| `id_fornecedor` | 58 (100%) | 7 · 1 · 3 |
| `id_contamovimento` | 58 (100%) | 1 |
| `tipo` | 58 (100%) | 'FP' |
| `status` | 58 (100%) | 'CA' |
| `documento` | 58 (100%) | '00' |
| `lancamento` | 58 (100%) | '2022-07-26' · '2022-09-02' · '2022-09-21' |
| `emissao` | 58 (100%) | '2022-07-26 11:13:57' · '2022-09-02 11:13:57' · '2022-09-21 11:13:57' |
| `vencimento` | 58 (100%) | '2022-08-13' · '2022-09-15' · '2022-11-23' |
| `parcela` | 58 (100%) | '1/1' |
| `valor_original` | 58 (100%) | 2579.650 · 53.310 · 1140.000 |
| `valor` | 58 (100%) | 2579.650 · 53.310 · 1140.000 |
| `historico` | 58 (100%) | 'MIGRACAO APP LOJA: 2023-03-15 11:13:57' |
| `obs` | 58 (100%) | 'CODIGO: 15\nDESPESA: MARILIA NUTRI\nCATEGORIA: RAÃÃO\nFOR · 'CODIGO: 35\nDESPESA: dare\nCATEGORIA: IMPOSTO\nFORNECEDOR:  · 'CODIGO: 41\nDESPESA: internet\nCATEGORIA: INTERNET\nFORNECE |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2022-04-20 10:31:31' · '2023-03-14 16:29:12' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 33 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 33 (100%) | 1 · 2 · 3 |
| `id_empresa` | 33 (100%) | 1 |
| `id_estado` | 33 (100%) | 14 · 22 · 11 |
| `id_cidade` | 33 (100%) | 184 · 67 · 49 |
| `tipo` | 33 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 33 (100%) | 'SEL' · 'Outros' |
| `nome` | 33 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARILIA NUTRI' |
| `fax` | 33 (100%) | '(  )    -    ' |
| `ativo` | 33 (100%) | '1' |
| `obs` | 31 (94%) | 'CONTATO: \nTEL: \nCEL: \nTEL-2: \nFAX: \nMIGRACAO APPLOJA:  |
| `cnpj_cpf` | 29 (88%) | '00.000.000/0000-00' · '09.315.566/0001-87' · '00.735.882/0001-33' |
| `razao_social` | 23 (70%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARILIA NUTRICAO ANIMAL LTDA' |
| `bairro` | 20 (61%) | 'SEM BAIRRO' · 'SAIDA P PORTO VELHO' · 'LAGOA' |
| `cep` | 20 (61%) | '76914899' · '76812245' · '76904398' |
| `endereco` | 17 (52%) | 'RODOVIA BR 364,10500' · 'RUA DA BEIRA,7661' · 'ESTRADA ANEL VIARIO,640' |
| `ie` | 16 (48%) | '00000001708767' · '00000000467146' · '00000001117327' |
| `fone` | 6 (18%) | '(  )    -    ' · '(45)3321-1650' |
| `numero` | 4 (12%) | '23' · '640' · 'S N' |
| `email_site` | 3 (9%) | 'http://www.marilianutri.com.br/' · 'sselionai@gmail.com' · 'contabil@plantarnet.com.br' |

_Sempre vazias:_ `id_planocontas`

### `fabricante` — 20 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20 (100%) | 1 · 2 · 3 |
| `nome` | 20 (100%) | 'PADRAO' · 'AGENER UNIAO' · 'AVERT' |
| `datahora_alteracao` | 20 (100%) | '2022-04-20 10:31:31' · '2023-03-14 16:34:03' |
| `ativo` | 20 (100%) | '1' |

### `categoria` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'PADRAO' · 'ADUBOS' · 'INPLEMENTOS' |
| `datahora_alteracao` | 6 (100%) | '2022-04-20 10:31:31' · '2023-03-14 16:24:27' |
| `ativo` | 6 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'RO' |
| `id_estado` | 2 (100%) | 14 · 22 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' · '99' |
| `cofins_saida` | 2 (100%) | '07' · '99' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '38' |
| `icms_saida_aliquota` | 1 (50%) | 18.000 |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `subcategoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_categoria` | 2 (100%) | 1 |
| `nome` | 2 (100%) | 'PADRAO' · 'RACAO DE CACHORRO' |
| `datahora_alteracao` | 2 (100%) | '2022-04-20 10:31:31' · '2023-03-14 16:58:24' |
| `ativo` | 2 (100%) | 1 |

