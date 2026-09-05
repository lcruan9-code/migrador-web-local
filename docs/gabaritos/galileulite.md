# Gabarito — Galileu LITE

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `galileulite` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GALILEU LITE` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 30.843 |
| `ajusteestoque` | 20.596 |
| `estoque` | 20.596 |
| `estoquesaldo` | 20.596 |
| `ncm` | 10.489 |
| `receber` | 1.706 |
| `cliente` | 894 |
| `pagar` | 267 |
| `fornecedor` | 109 |
| `fabricante` | 48 |
| `unidade` | 44 |
| `grupotributacao` | 2 |
| **TOTAL** | **106.190** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 30.843 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 30843 (100%) | 1 · 2 · 3 |
| `nome` | 30843 (100%) | 'SOUTIEN ESTRUTURADO ESSENCIAL BASIC LINE' · 'SOUTIEN PUSH-UP ESSENCIAL BASIC LINE' · 'SOUTIEN SUPREME ESSENCIAL BASIC LINE' |
| `id_grupotributacao` | 30843 (100%) | 2 |
| `id_categoria` | 30843 (100%) | 1 |
| `id_cfop` | 30843 (100%) | 289 |
| `id_cst` | 30843 (100%) | 14 |
| `id_ncm` | 30843 (100%) | 66 · 1 · 88 |
| `id_cest` | 30843 (100%) | 1 |
| `id_fabricante` | 30843 (100%) | 1 · 3 · 2 |
| `id_fornecedor` | 30843 (100%) | 1 |
| `id_unidade` | 30843 (100%) | 1 · 16 · 38 |
| `id_subcategoria` | 30843 (100%) | 1 |
| `id_empresa` | 30843 (100%) | 1 |
| `pode_desconto` | 30843 (100%) | 'S' |
| `pode_fracionado` | 30843 (100%) | 'N' |
| `pode_balanca` | 30843 (100%) | 'N' |
| `pode_lote` | 30843 (100%) | 'N' |
| `pode_comissao` | 30843 (100%) | 'S' |
| `pode_lerpeso` | 30843 (100%) | 'N' |
| `pode_atualizarncm` | 30843 (100%) | 'S' |
| `datahora_cadastro` | 30843 (100%) | '2023-04-10 13:07:52' |
| `datahora_alteracao` | 30843 (100%) | '2023-04-10 13:16:09' · '2023-04-10 13:07:55' · '2023-04-10 13:16:26' |
| `preco_compra` | 30843 (100%) | 43.030 · 37.500 · 59.000 |
| `valor_compra` | 30843 (100%) | 43.030 · 37.500 · 59.000 |
| `preco_custo` | 30843 (100%) | 43.030 · 37.500 · 59.000 |
| `preco_venda` | 30843 (100%) | 87.000 · 75.000 · 119.000 |
| `qtd_embalagem` | 30843 (100%) | 1.000 |
| `tipo_produto` | 30843 (100%) | 'PRODUTO' |
| `observacoes` | 30843 (100%) | '\nPRODUTO DE MIGRACAO: 2023-04-10 13:10:03' |
| `rms_med` | 30843 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 30843 (100%) | 'S' |
| `trib_pissaida` | 30843 (100%) | '99' |
| `trib_cofinssaida` | 30843 (100%) | '99' |
| `ativo` | 30842 (100%) | '1' |
| `trib_genero` | 30730 (100%) | '61' · '1' · '62' |
| `codigo` | 30546 (99%) | '200003074' · '200003077' · '210236' |
| `margem_lucro` | 30206 (98%) | 102.190 · 100.000 · 101.700 |
| `codigo_barras` | 23726 (77%) | '7899431525182' · '7899431533514' · '7890001203554' |
| `estoque` | 20596 (67%) | 1.000 · 2.000 · 3.000 |
| `referencia` | 3394 (11%) | '899497730957' · '7899497731107' · '899837528398' |
| `desconto_max` | 304 (1%) | 15.000 · 0.010 · 20.000 |
| `tipo_med` | 7 (0%) | ' ' |
| `linha_med` | 7 (0%) | ' ' |
| `portaria_med` | 7 (0%) | ' ' |
| `med_classeterapeutica` | 7 (0%) | ' ' |
| `med_unidademedida` | 7 (0%) | ' ' |
| `med_usoprolongado` | 7 (0%) | ' ' |
| `trib_ipisaida` | 7 (0%) | '  ' |
| `estoque_minimo` | 2 (0%) | 1.000 |
| `peso_liquido` | 1 (0%) | 3.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+23)_

### `ajusteestoque` — 20.596 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20596 (100%) | 1 · 2 · 3 |
| `id_empresa` | 20596 (100%) | 1 |
| `id_localestoque` | 20596 (100%) | 1 |
| `id_produto` | 20596 (100%) | 2 · 3 · 4 |
| `id_usuario` | 20596 (100%) | 1 |
| `estoque_desejado` | 20596 (100%) | 1.000 · 2.000 · 3.000 |
| `diferenca` | 20596 (100%) | 1.000 · 2.000 · 3.000 |
| `data_hora` | 20596 (100%) | '2023-04-10 13:11:25' |
| `obs` | 20596 (100%) | 'MIGRACAO' |
| `status` | 20596 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 20.596 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20596 (100%) | 1 · 2 · 3 |
| `id_empresa` | 20596 (100%) | 1 |
| `id_localestoque` | 20596 (100%) | 1 |
| `id_controle` | 20596 (100%) | 1 · 2 · 3 |
| `id_produto` | 20596 (100%) | 2 · 3 · 4 |
| `quantidade` | 20596 (100%) | 1.000 · 2.000 · 3.000 |
| `data_hora` | 20596 (100%) | '2023-04-10 13:11:25' |
| `operacao` | 20596 (100%) | 'E' |
| `tipo` | 20596 (100%) | 'AE' |
| `descricao_tipo` | 20596 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 20596 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 20.596 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20596 (100%) | 1 · 2 · 3 |
| `id_empresa` | 20596 (100%) | 1 |
| `id_produto` | 20596 (100%) | 2 · 3 · 4 |
| `id_localestoque` | 20596 (100%) | 1 |
| `quantidade` | 20596 (100%) | 1.000 · 2.000 · 3.000 |
| `datahora_alteracao` | 20596 (100%) | '2023-04-10 13:11:26' |

### `ncm` — 10.489 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10489 (100%) | 1 · 2 · 3 |
| `codigo` | 10489 (100%) | '00000000' · '03038990' · '10460420' |
| `ativo` | 10489 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 17.000 · 12.000 · 7.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 14.830 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 18.700 · 22.880 |
| `descricao` | 10293 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `receber` — 1.706 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1706 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1706 (100%) | 1 |
| `id_cliente` | 1706 (100%) | 57 · 64 · 95 |
| `id_usuario` | 1706 (100%) | 1 |
| `id_cobrador` | 1706 (100%) | 1 |
| `id_vendedor` | 1706 (100%) | 1 |
| `id_operador` | 1706 (100%) | 1 |
| `id_pagamento` | 1706 (100%) | 6 |
| `id_planocontas` | 1706 (100%) | 28 |
| `id_contamovimento` | 1706 (100%) | 1 |
| `tipo` | 1706 (100%) | 'FD' |
| `status` | 1706 (100%) | 'CA' |
| `documento` | 1706 (100%) | '00' |
| `n_documento` | 1706 (100%) | '1226/01' · '0001/01' · '351/01' |
| `lancamento` | 1706 (100%) | '2018-10-02' · '2018-10-03' · '2018-10-04' |
| `emissao` | 1706 (100%) | '2018-10-02 13:27:45' · '2018-10-03 13:27:45' · '2018-10-04 13:27:45' |
| `parcela` | 1706 (100%) | '1/1' |
| `valor_original` | 1706 (100%) | 341.000 · 384.000 · 662.500 |
| `historico` | 1706 (100%) | 'MIGRACAO GALILEU: 2023-04-10 13:27:45' |
| `obs` | 1706 (100%) | 'NOTA: 1226\nTIPO: NF\nCLIENTE: ANTONIO RODRIGUES DE SOUSA\n · 'NOTA: 0001\nTIPO: NF\nCLIENTE: BRUNO ALVES SILVA\nTIPO DOC: · 'NOTA: 0001\nTIPO: NF\nCLIENTE: DELMA\nTIPO DOC: DUPLICATA' |
| `vencimento` | 1705 (100%) | '2018-10-02' · '2018-10-03' · '2018-10-04' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 894 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 894 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 894 (100%) | '9' |
| `ativo` | 894 (100%) | '1' |
| `tipo` | 894 (100%) | 'F' · 'J' |
| `id_pais` | 894 (100%) | 34 |
| `id_estado` | 894 (100%) | 22 · 14 · 8 |
| `id_cidade` | 894 (100%) | 51 · 268 · 264 |
| `id_estado2` | 894 (100%) | 22 · 14 · 8 |
| `id_cidade2` | 894 (100%) | 51 · 268 · 264 |
| `id_empresa` | 894 (100%) | 1 |
| `sexo_adi` | 894 (100%) | ' ' · 'Feminino' · 'Masculino' |
| `data_cadastro` | 894 (100%) | '2019-09-25' · '2017-11-08' · '2017-12-10' |
| `pode_aprazo` | 894 (100%) | 'S' |
| `pode_cartacobranca` | 894 (100%) | 'S' |
| `tabela_preco` | 894 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 894 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 894 (100%) | '(  )    -    ' |
| `nome` | 893 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CALINE BANCO BASA' |
| `avalista_cpf` | 893 (100%) | '   .   .   -  ' |
| `avalista_fone` | 893 (100%) | '(  )    -    ' |
| `numero` | 892 (100%) | 'SN' |
| `obs` | 892 (100%) | 'CONTATO: CALINE\nFONE: 94-981370832\nFAX: \nPAGAMENTO: DUPL · 'CONTATO: ELCILENE\nFONE: 94 981539702\nFAX: 94 981539702\nP · 'CONTATO: 981100021\nFONE: 9481100021\nFAX: 94981100021\nPAG |
| `nascimento_adi` | 892 (100%) | '2017-11-08' · '2017-12-08' · '2017-12-16' |
| `cpf_cnpj` | 891 (100%) | '00000000000' · '00809951282' · '37597604220' |
| `email_adi` | 891 (100%) | 'naotem@naotem.com' · 'comercial3@pwbrasil.ind.br' · 'naotem@gmail.com' |
| `cep` | 887 (99%) | '68632000' · '68633000' · '68633300' |
| `bairro` | 685 (77%) | 'CENTRO' · 'PLANALTO' · 'BOA VISTA' |
| `endereco` | 673 (75%) | 'RUA GOIAS, 100' · 'RUA 7 DE SETEMBRO, 134' · 'GILMAR GAVA' |
| `rg` | 574 (64%) | '1911686.PA' · '5315381' · '62318510' |
| `referencia` | 37 (4%) | 'EMFRENTEODEPOSITODOSUPEMERCADOPAGUEMENOS' · '2 PISO' · 'CASA 48' |
| `ie` | 14 (2%) | '082058555' · '9041998935' · '083069798' |
| `razao_social` | 14 (2%) | 'PW BRASIL EXPORT S/A' · 'RZMSHOP CONFECCOES LTDA' · 'LUPO S/A' |
| `limite_credito` | 6 (1%) | 1000.000 · 2000.000 · 5000.000 |
| `estcivil_adi` | 4 (0%) | ' ' |
| `datahora_alteracao` | 4 (0%) | '2022-04-20 10:31:31' · '2023-04-10 13:21:04' · '2023-04-10 13:23:15' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+34)_

### `pagar` — 267 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 267 (100%) | 1 · 2 · 3 |
| `id_usuario` | 267 (100%) | 1 |
| `id_empresa` | 267 (100%) | 1 |
| `id_pagamento` | 267 (100%) | 46 |
| `id_planocontas` | 267 (100%) | 108 |
| `id_fornecedor` | 267 (100%) | 17 · 143 · 138 |
| `id_contamovimento` | 267 (100%) | 1 |
| `tipo` | 267 (100%) | 'FP' |
| `status` | 267 (100%) | 'CA' |
| `documento` | 267 (100%) | '00' |
| `lancamento` | 267 (100%) | '2023-04-03' · '2022-11-25' · '2019-05-04' |
| `emissao` | 267 (100%) | '2023-04-03 12:19:07' · '2022-11-25 12:19:07' · '2019-05-04 12:19:07' |
| `vencimento` | 267 (100%) | '2023-04-10' · '2025-01-14' · '2019-06-12' |
| `parcela` | 267 (100%) | '1/1' |
| `valor_original` | 267 (100%) | 85.000 · 949.730 · 909.150 |
| `valor` | 267 (100%) | 85.000 · 949.730 · 909.150 |
| `historico` | 267 (100%) | 'MIGRACAO GALILEU: 2023-04-10 12:19:07' |
| `valor_arec` | 267 (100%) | 85.000 · 949.730 · 909.150 |
| `obs` | 267 (100%) | 'NOTA: 04\nTIPO: NF\nDOCUMENTO: SISTEMA04\nFORNECEDOR: ANGEL · 'NOTA: F/SOLAR\nTIPO: NF\nDOCUMENTO: F/SOLAR/26\nFORNECEDOR: · 'NOTA: 926\nTIPO: 1\nDOCUMENTO: 926/1\nFORNECEDOR: SOFISTIQU |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 109 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 109 (100%) | 1 · 2 · 3 |
| `id_empresa` | 109 (100%) | 1 |
| `id_estado` | 109 (100%) | 14 · 24 · 11 |
| `id_cidade` | 109 (100%) | 184 · 264 · 3534 |
| `tipo` | 109 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 109 (100%) | 'SEL' · 'Outros' |
| `nome` | 109 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'EXTASIS' |
| `fone` | 109 (100%) | '(  )    -    ' |
| `fax` | 109 (100%) | '(  )    -    ' |
| `ativo` | 109 (100%) | '1' |
| `cnpj_cpf` | 108 (99%) | '00.000.000/0000-00' · '12.887.224/0001-46' · '43.948.405/0001-69' |
| `razao_social` | 107 (98%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'F V BARJUD MARTINEZ ME' |
| `obs` | 91 (83%) | 'TELEFONE: \nFAX: \nCEL: \nMIGRACAO GALILEU: 2023-04-10 11:4 · 'TELEFONE: 9433351799\nFAX: \nCEL: \nMIGRACAO GALILEU: 2023- · 'TELEFONE: 1633034000\nFAX: \nCEL: \nMIGRACAO GALILEU: 2023- |
| `endereco` | 86 (79%) | 'AVENIDA GENERALISSIMO DEODORO , 14' · 'ROD. WASHINGTON LUIS, KM 276,5' · 'RUA MIRASSSOL, 3324' |
| `bairro` | 82 (75%) | 'SEM BAIRRO' · 'NAZARE' · 'RECREIO CAMPESTRE IDANORMA' |
| `cep` | 81 (74%) | '66035090' · '14803900' · '15015830' |
| `ie` | 70 (64%) | '181040356111' · '647823081111' · '9056864617' |
| `email_site` | 1 (1%) | 'ecommerce@grupoosmoze.com.br' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `fabricante` — 48 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 48 (100%) | 1 · 2 · 3 |
| `nome` | 48 (100%) | 'PADRAO' · 'VIDE BULA' · 'GILZER CONFECCOES LTDA EPP' |
| `datahora_alteracao` | 48 (100%) | '2022-04-20 10:31:31' · '2023-04-10 09:27:46' |
| `ativo` | 48 (100%) | '1' |

### `unidade` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `descricao` | 44 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 44 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 44 (100%) | '2022-04-20 10:31:31' · '2023-04-10 09:31:13' |
| `ativo` | 44 (100%) | '1' |
| `nome` | 21 (48%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 2 (100%) | 'PA' |
| `id_estado` | 2 (100%) | 14 |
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
| `genero` | 1 (50%) | '61' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

