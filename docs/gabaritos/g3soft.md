# Gabarito — G3soft

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `g3soft` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\G3SOFT` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - G3SOFT.txt` |
| Script de mapeamento | `4 - SCRIPT NOVO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 17.873 |
| `ncm` | 10.456 |
| `ajusteestoque` | 2.075 |
| `estoque` | 2.075 |
| `estoquesaldo` | 2.075 |
| `cest` | 1.203 |
| `receber` | 656 |
| `pagar` | 424 |
| `cliente` | 367 |
| `subcategoria` | 233 |
| `fornecedor` | 205 |
| `categoria` | 197 |
| `unidade` | 118 |
| `grupotributacao` | 17 |
| **TOTAL** | **37.974** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 17.873 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17873 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 17873 (100%) | '3000' · '3001' · '3002' |
| `nome` | 17873 (100%) | 'PRODUTOS DIVERSOS' · 'GELATINA ROYAL ZERO MORANGO 12G UND' · 'CADERNO CD 240F MAX L BIRDS UND' |
| `id_grupotributacao` | 17873 (100%) | 8 · 2 · 4 |
| `id_categoria` | 17873 (100%) | 60 · 91 · 22 |
| `id_cfop` | 17873 (100%) | 289 · 355 |
| `id_cst` | 17873 (100%) | 19 · 14 · 20 |
| `id_ncm` | 17873 (100%) | 1 · 341 · 536 |
| `id_cest` | 17873 (100%) | 1 · 62 · 18 |
| `id_fabricante` | 17873 (100%) | 1 |
| `id_fornecedor` | 17873 (100%) | 1 · 68 · 35 |
| `id_unidade` | 17873 (100%) | 115 · 9 · 1 |
| `id_subcategoria` | 17873 (100%) | 1 · 224 · 194 |
| `id_empresa` | 17873 (100%) | 1 |
| `pode_desconto` | 17873 (100%) | 'S' |
| `pode_fracionado` | 17873 (100%) | 'N' · 'S' |
| `pode_balanca` | 17873 (100%) | 'N' · 'S' |
| `pode_lote` | 17873 (100%) | 'N' |
| `pode_comissao` | 17873 (100%) | 'S' |
| `pode_lerpeso` | 17873 (100%) | 'N' |
| `pode_atualizarncm` | 17873 (100%) | 'S' |
| `datahora_cadastro` | 17873 (100%) | '2000-01-01 11:33:13' · '2022-01-21 11:33:13' · '2022-01-22 11:33:13' |
| `datahora_alteracao` | 17873 (100%) | '2023-03-24 13:32:44' · '2023-03-24 13:45:19' · '2023-03-24 13:36:06' |
| `qtd_embalagem` | 17873 (100%) | 1.000 |
| `tipo_produto` | 17873 (100%) | 'PRODUTO' |
| `observacoes` | 17873 (100%) | '\nPRODUTO DE MIGRACAO: 2023-03-24 13:40:53' |
| `rms_med` | 17873 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 17873 (100%) | 'S' |
| `trib_pissaida` | 17873 (100%) | '06' · '01' · '49' |
| `trib_cofinssaida` | 17873 (100%) | '06' · '01' · '49' |
| `trib_genero` | 17873 (100%) | '00' · '21' · '48' |
| `ativo` | 17687 (99%) | '1' |
| `preco_venda` | 17309 (97%) | 3.490 · 2.590 · 15.190 |
| `codigo_barras` | 16034 (90%) | '7622300172787' · '7898594067645' · '7898929966490' |
| `trib_pisaliqsaida` | 8785 (49%) | 1.650 |
| `trib_cofinsaliqsaida` | 8785 (49%) | 7.600 |
| `preco_compra` | 7842 (44%) | 2.440 · 13.360 · 3.390 |
| `valor_compra` | 7842 (44%) | 2.440 · 13.360 · 3.390 |
| `preco_custo` | 7842 (44%) | 2.440 · 13.360 · 3.390 |
| `margem_lucro` | 7534 (42%) | 34.840 · 34.660 · 32.450 |
| `preco_venda2` | 4776 (27%) | 4.270 · 0.890 · 9.290 |
| `qtd_minimapv2` | 4073 (23%) | 6.000 · 10.000 · 3.000 |
| `id_unidadeatacado2` | 4072 (23%) | 115 · 9 · 1 |
| `margem_lucro2` | 3542 (20%) | 25.960 · 97.780 · 18.340 |
| `estoque` | 2075 (12%) | 3.000 · 4.000 · 6.000 |
| `referencia` | 1333 (7%) | '7989629230300' · '7896001004518' · '171' |
| `tipo_med` | 4 (0%) | ' ' |
| `linha_med` | 4 (0%) | ' ' |
| `portaria_med` | 4 (0%) | ' ' |
| `med_classeterapeutica` | 4 (0%) | ' ' |
| `med_unidademedida` | 4 (0%) | ' ' |
| `med_usoprolongado` | 4 (0%) | ' ' |
| `trib_ipisaida` | 4 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+20)_

### `ncm` — 10.456 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10456 (100%) | 1 · 2 · 3 |
| `codigo` | 10456 (100%) | '00000000' · '01012900' · '01022990' |
| `ativo` | 10456 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 18.000 · 12.000 · 25.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 14.990 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 15.450 · 19.070 |
| `descricao` | 9765 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'ASININOS' |
| `ex` | 481 (5%) | '01' · '03' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 2.075 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2075 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2075 (100%) | 1 |
| `id_localestoque` | 2075 (100%) | 1 |
| `id_produto` | 2075 (100%) | 100042 · 100044 · 100051 |
| `id_usuario` | 2075 (100%) | 1 |
| `estoque_desejado` | 2075 (100%) | 3.000 · 4.000 · 6.000 |
| `diferenca` | 2075 (100%) | 3.000 · 4.000 · 6.000 |
| `data_hora` | 2075 (100%) | '2023-03-24 13:34:37' |
| `obs` | 2075 (100%) | 'MIGRACAO' |
| `status` | 2075 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 2.075 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2075 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2075 (100%) | 1 |
| `id_localestoque` | 2075 (100%) | 1 |
| `id_controle` | 2075 (100%) | 1 · 2 · 3 |
| `id_produto` | 2075 (100%) | 100042 · 100044 · 100051 |
| `quantidade` | 2075 (100%) | 3.000 · 4.000 · 6.000 |
| `data_hora` | 2075 (100%) | '2023-03-24 13:34:37' |
| `operacao` | 2075 (100%) | 'E' |
| `tipo` | 2075 (100%) | 'AE' |
| `descricao_tipo` | 2075 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2075 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 2.075 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2075 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2075 (100%) | 1 |
| `id_produto` | 2075 (100%) | 100042 · 100044 · 100051 |
| `id_localestoque` | 2075 (100%) | 1 |
| `quantidade` | 2075 (100%) | 3.000 · 4.000 · 6.000 |
| `datahora_alteracao` | 2075 (100%) | '2023-03-24 13:34:37' |

### `cest` — 1.203 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1203 (100%) | 1 · 2 · 3 |
| `cest` | 1203 (100%) | '0000000' · '0100700' · '0104100' |
| `ncm` | 1203 (100%) | '00000000' · '40169300' · '84213100' |
| `descricao` | 1201 (100%) | 'PADRAO' · 'Juntas, gaxetas e outros elementos com funaao semelhante de · 'Filtros de entrada de ar para motores de igniaao por centel |

### `receber` — 656 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 656 (100%) | 1 · 2 · 3 |
| `id_empresa` | 656 (100%) | 1 |
| `id_cliente` | 656 (100%) | 158 · 143 · 61 |
| `id_usuario` | 656 (100%) | 1 |
| `id_cobrador` | 656 (100%) | 1 |
| `id_vendedor` | 656 (100%) | 1 |
| `id_operador` | 656 (100%) | 1 |
| `id_pagamento` | 656 (100%) | 6 |
| `id_planocontas` | 656 (100%) | 28 |
| `id_contamovimento` | 656 (100%) | 1 |
| `tipo` | 656 (100%) | 'FD' |
| `status` | 656 (100%) | 'CA' |
| `documento` | 656 (100%) | '00' |
| `n_documento` | 656 (100%) | '2' · '30362' · '29882' |
| `lancamento` | 656 (100%) | '2022-01-05' · '2022-05-22' · '2022-06-12' |
| `emissao` | 656 (100%) | '2022-01-05 12:51:51' · '2022-05-22 12:51:51' · '2022-06-12 12:51:51' |
| `vencimento` | 656 (100%) | '2022-02-05' · '2022-03-05' · '2022-06-22' |
| `parcela` | 656 (100%) | '1/2' · '2/2' · '1/1' |
| `valor_original` | 656 (100%) | 75.000 · 700.540 · 75.980 |
| `historico` | 656 (100%) | 'MIGRACAO G3: 24/03/2023' |
| `obs` | 656 (100%) | 'NÃO HOUVE PAGAMENTO' · 'ULT PAGAMENTO: 06/10/2022' · 'ULT PAGAMENTO: 28/11/2022' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `pagar` — 424 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 424 (100%) | 1 · 2 · 3 |
| `id_usuario` | 424 (100%) | 1 |
| `id_empresa` | 424 (100%) | 1 |
| `id_pagamento` | 424 (100%) | 46 |
| `id_planocontas` | 424 (100%) | 108 |
| `id_fornecedor` | 424 (100%) | 11 · 18 · 19 |
| `id_contamovimento` | 424 (100%) | 1 |
| `tipo` | 424 (100%) | 'FP' |
| `status` | 424 (100%) | 'CA' |
| `documento` | 424 (100%) | '00' |
| `numero_nf` | 424 (100%) | '3' · '13' · '17' |
| `lancamento` | 424 (100%) | '2022-01-20' · '2022-02-01' · '2022-02-02' |
| `emissao` | 424 (100%) | '2022-01-20 13:14:49' · '2022-02-01 13:14:49' · '2022-02-02 13:14:49' |
| `vencimento` | 424 (100%) | '2022-02-10' · '2022-02-15' · '2022-02-04' |
| `parcela` | 424 (100%) | '1/1' · '1/3' · '3/3' |
| `valor_original` | 424 (100%) | 500.000 · 90.000 · 935.000 |
| `valor` | 424 (100%) | 500.000 · 90.000 · 935.000 |
| `historico` | 424 (100%) | 'MIGRACAO G3: 24/03/2023' |
| `obs` | 424 (100%) | 'REFERENTE: REFERENTE AO MES DEZEMBRO 2021\nDOCUMENTO: 3\nNF · 'REFERENTE: ROTINA 13\nDOCUMENTO: 37\nNF-e: 13' · 'REFERENTE: DIATEIRO DIA28/01/2021 ROTINA 17\nDOCUMENTO: 38\ |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `cliente` — 367 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 367 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 367 (100%) | '00000000000' · '11985897000176' · '10538198460' |
| `ie_indicador` | 367 (100%) | '9' |
| `nome` | 367 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CICERO PEREIRA DO NASCIMENTO - BEZERROS - ME' |
| `ativo` | 367 (100%) | '1' |
| `tipo` | 367 (100%) | 'F' · 'J' |
| `id_pais` | 367 (100%) | 34 |
| `id_estado` | 367 (100%) | 22 · 16 · 4 |
| `id_cidade` | 367 (100%) | 51 · 1528 · 1548 |
| `id_estado2` | 367 (100%) | 22 · 16 · 4 |
| `id_cidade2` | 367 (100%) | 51 · 1528 · 1548 |
| `id_empresa` | 367 (100%) | 1 |
| `data_cadastro` | 367 (100%) | '2019-09-25' · '2022-01-20' · '2022-02-01' |
| `pode_aprazo` | 367 (100%) | 'S' |
| `pode_cartacobranca` | 367 (100%) | 'S' |
| `tabela_preco` | 367 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 367 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 367 (100%) | '(  )    -    ' |
| `avalista_cpf` | 365 (99%) | '   .   .   -  ' |
| `avalista_fone` | 365 (99%) | '(  )    -    ' |
| `endereco` | 365 (99%) | 'RUA PROJETADA 01' · 'RUA CLETO CAMPELO' · 'RUA RODOPIANO FLORENCIO' |
| `cep` | 365 (99%) | '55660000' · '55125000' · '55000000' |
| `bairro` | 365 (99%) | 'SALGADO' · 'FAZENDA VELHA' · 'SAO JOAO DA ESCOCIA' |
| `obs` | 365 (99%) | 'TEL: \nCEL: \nMIGRACAO G3: 2023-03-24 12:09:24' · 'TEL: \nCEL: (81)99439-4663\nMIGRACAO G3: 2023-03-24 12:09:2 · 'TEL: \nCEL: (81)99861-4710\nMIGRACAO G3: 2023-03-24 12:09:2 |
| `numero` | 364 (99%) | '020' · '97' · '143' |
| `rg` | 237 (65%) | '7980593' · '0000000' · '000000000000' |
| `tel_comercial` | 178 (49%) | '(81)99439-4663' · '(81)99861-4710' · '(81)98175-8937' |
| `referencia` | 170 (46%) | 'DO KM 63,001 AO KM 64,341 - LADO IMPAR' · 'ATE 1618/1619' · '(PDSA - MODULO II)' |
| `telefone` | 160 (44%) | '(81)99125-6461' · '(81)99828-6195' · '(81)98963-7810' |
| `nascimento_adi` | 159 (43%) | '1988-08-10' · '1994-03-05' · '1997-09-04' |
| `orgao` | 158 (43%) | 'SDS' · 'ssp' · 'sds' |
| `razao_social` | 126 (34%) | 'CICERO PEREIRA DO NASCIMENTO - BEZERROS - ME' · 'HELIO HERMANO DE OLIVEIRA 01271447495' · 'MASTERBOI LTDA' |
| `ie` | 97 (26%) | '040224406' · '079656560' · '028977335' |
| `sexo_adi` | 4 (1%) | ' ' |
| `estcivil_adi` | 4 (1%) | ' ' |
| `datahora_alteracao` | 4 (1%) | '2022-04-20 10:31:31' · '2023-03-24 13:30:20' · '2023-03-24 13:30:58' |
| `email_adi` | 1 (0%) | 'marianesuelen26@gmail.com' |

_Sempre vazias:_ `im`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+32)_

### `subcategoria` — 233 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 233 (100%) | 1 · 2 · 3 |
| `id_categoria` | 233 (100%) | 1 |
| `nome` | 233 (100%) | 'PADRAO' · 'ADOCANTE ADOCYL 80ML' · 'AMACIANTE ATTO 2L' |
| `datahora_alteracao` | 233 (100%) | '2022-04-20 10:31:31' · '2023-03-24 11:22:47' |
| `ativo` | 233 (100%) | 1 |

### `fornecedor` — 205 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 205 (100%) | 1 · 2 · 3 |
| `id_empresa` | 205 (100%) | 1 |
| `id_estado` | 205 (100%) | 14 · 16 · 4 |
| `id_cidade` | 205 (100%) | 184 · 1548 · 1644 |
| `tipo` | 205 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 205 (100%) | 'SEL' · 'Outros' |
| `nome` | 205 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NOVA COMPRA & COMERCIO EIRELI EPP' |
| `cnpj_cpf` | 205 (100%) | '00.000.000/0000-00' · '28.548.969/0001-10' · '03.721.769/0002-78' |
| `bairro` | 205 (100%) | 'SEM BAIRRO' · 'DUQUE DE CAXIAS' · 'DOIS IRMAOS' |
| `fone` | 205 (100%) | '(  )    -    ' |
| `fax` | 205 (100%) | '(  )    -    ' |
| `ativo` | 204 (100%) | '1' |
| `ie` | 203 (99%) | '0735142-92' · '028977335' · '053840526' |
| `endereco` | 203 (99%) | 'RUA CLETO CAMPELO' · 'AV DA RECUPERACAO' · 'AV JOAO SOARES MACHADO' |
| `obs` | 203 (99%) | 'CONTATO: NOVA COMPRA & COMERCIO\nTEL: \nFAX: \nCOMPRADOR: A · 'CONTATO: \nTEL: \nFAX: \nCOMPRADOR: ADMINISTRADOR\nMIGRACAO · 'CONTATO: \nTEL: 08008871111\nFAX: \nCOMPRADOR: \nMIGRACAO G |
| `cep` | 202 (99%) | '55125000' · '52291000' · '55040145' |
| `numero` | 193 (94%) | '202' · '7380' · '211' |
| `razao_social` | 166 (81%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · '28.548.969/0001-10' |
| `email_site` | 1 (0%) | 'adm@novacompra.net.br' |

_Sempre vazias:_ `id_planocontas`

### `categoria` — 197 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 197 (100%) | 1 · 2 · 3 |
| `nome` | 197 (100%) | 'PADRAO' · 'A' · 'ABSORVENTE' |
| `datahora_alteracao` | 197 (100%) | '2022-04-20 10:31:31' · '2023-03-24 09:52:31' |
| `ativo` | 197 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 118 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 118 (100%) | 1 · 2 · 3 |
| `descricao` | 118 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 118 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 118 (100%) | '2022-04-20 10:31:31' · '2023-03-24 08:45:12' |
| `ativo` | 118 (100%) | '1' |
| `nome` | 103 (87%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 17 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17 (100%) | 1 · 2 · 3 |
| `nome` | 17 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 05 * 05  /  ORIGE |
| `uf` | 17 (100%) | 'PA' · 'PE' |
| `id_estado` | 17 (100%) | 14 · 16 |
| `id_ncm` | 17 (100%) | 1 |
| `id_cst` | 17 (100%) | 14 · 19 · 20 |
| `id_cfop` | 17 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 17 (100%) | 414 |
| `id_cfop_devolucao` | 17 (100%) | 23 |
| `id_cfop_transferencia` | 17 (100%) | 311 |
| `ncm` | 17 (100%) | '00000000' |
| `pis_saida` | 17 (100%) | '07' · '01' · '05' |
| `cofins_saida` | 17 (100%) | '07' · '01' · '05' |
| `ativo` | 17 (100%) | '1' |
| `genero` | 16 (94%) | '21' · '33' · '48' |
| `icms_observacao_fiscal` | 16 (94%) | 'CRIADO PADRAO DE MIGRACAO' |
| `pis_saida_aliquota` | 4 (24%) | 1.650 |
| `cofins_saida_aliquota` | 4 (24%) | 7.600 |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `preco_cmv`

