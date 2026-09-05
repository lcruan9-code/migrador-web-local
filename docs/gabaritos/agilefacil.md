# Gabarito — Agile Facil

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `agilefacil` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\AGILE FACIL` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS BANCO.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 14.335 |
| `ncm` | 10.472 |
| `ajusteestoque` | 7.521 |
| `estoquesaldo` | 7.521 |
| `estoque` | 7.521 |
| `cest` | 1.236 |
| `cliente` | 1.225 |
| `receber` | 866 |
| `fornecedor` | 68 |
| `unidade` | 53 |
| `fabricante` | 41 |
| `cst` | 23 |
| `grupotributacao` | 3 |
| `pagar` | 2 |
| **TOTAL** | **50.887** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 14.335 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14335 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 14335 (100%) | '12163' · '7852' · '10525' |
| `nome` | 14335 (100%) | 'KIT DE DUAS PINCAS CLASSIC' · 'GLOSS DETOX 500ML' · 'KIT MOCHILA E NECESSAIRE FASHION ESTAMPADA SUAVE FRAGRANCE' |
| `id_grupotributacao` | 14335 (100%) | 3 · 2 |
| `id_categoria` | 14335 (100%) | 1 |
| `id_cfop` | 14335 (100%) | 289 |
| `id_cst` | 14335 (100%) | 21 · 15 |
| `id_ncm` | 14335 (100%) | 75 · 1 · 84 |
| `id_cest` | 14335 (100%) | 21 · 1 · 30 |
| `id_fabricante` | 14335 (100%) | 1 · 22 · 17 |
| `id_fornecedor` | 14335 (100%) | 1 · 61 · 67 |
| `id_unidade` | 14335 (100%) | 52 · 1 · 16 |
| `id_subcategoria` | 14335 (100%) | 1 |
| `id_empresa` | 14335 (100%) | 1 |
| `pode_desconto` | 14335 (100%) | 'S' |
| `pode_fracionado` | 14335 (100%) | 'N' · 'S' |
| `pode_balanca` | 14335 (100%) | 'N' · 'S' |
| `pode_lote` | 14335 (100%) | 'N' |
| `pode_comissao` | 14335 (100%) | 'S' |
| `pode_lerpeso` | 14335 (100%) | 'N' |
| `pode_atualizarncm` | 14335 (100%) | 'S' |
| `datahora_cadastro` | 14335 (100%) | '2022-10-27 11:17:57' · '2022-01-10 15:25:29' · '2022-01-10 15:26:53' |
| `datahora_alteracao` | 14335 (100%) | '2024-04-04 17:16:45' · '2024-04-04 17:39:13' |
| `qtd_embalagem` | 14335 (100%) | 1.000 |
| `tipo_produto` | 14335 (100%) | 'PRODUTO' |
| `ativo` | 14335 (100%) | '1' |
| `observacoes` | 14335 (100%) | '\nPRODUTO DE MIGRACAO: 2024-04-04 17:18:31' |
| `rms_med` | 14335 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 14335 (100%) | 'S' |
| `trib_pissaida` | 14335 (100%) | '07' |
| `trib_cofinssaida` | 14335 (100%) | '07' |
| `trib_genero` | 14335 (100%) | '33' · '00' · '34' |
| `preco_venda` | 14103 (98%) | 20.000 · 36.000 · 99.980 |
| `codigo_barras` | 13940 (97%) | '1010090121638' · '1010090078529' · '1010090105256' |
| `estoque` | 7521 (52%) | 2.000 · 1.000 · 6.000 |
| `referencia` | 6992 (49%) | '351' · '7065' · '02' |
| `preco_venda2` | 3540 (25%) | 32.000 · 8.500 · 340.120 |
| `preco_compra` | 3310 (23%) | 8.040 · 3.000 · 2.600 |
| `valor_compra` | 3310 (23%) | 8.040 · 3.000 · 2.600 |
| `preco_custo` | 3310 (23%) | 8.040 · 3.000 · 2.600 |
| `margem_lucro` | 3015 (21%) | 97.760 · 10.970 · 707.690 |
| `estoque_minimo` | 1422 (10%) | 1.000 · 6.000 · 2.000 |
| `estoque_max` | 1031 (7%) | 1.000 · 2.000 · 534.000 |
| `margem_lucro2` | 195 (1%) | 53.150 · 387.650 · 122.250 |
| `comb_cprodanp` | 10 (0%) | '110101002' · '110101001' · '330101001' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+29)_

### `ncm` — 10.472 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10472 (100%) | 1 · 2 · 3 |
| `codigo` | 10472 (100%) | '00000000' · '00000101' · '00000602' |
| `ativo` | 10472 (100%) | '1' |
| `aliquota_estadual` | 10469 (100%) | 28.000 · 19.000 · 12.000 |
| `aliquota_nacional` | 10468 (100%) | 7.850 · 13.450 · 15.500 |
| `aliquota_internacional` | 10468 (100%) | 9.850 · 15.450 · 17.780 |
| `vigenciainicio` | 10467 (100%) | '2023-11-20' · '2016-01-01' |
| `vigenciafim` | 10465 (100%) | '2024-01-31' · '2022-03-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `descricao` | 10149 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 7.521 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7521 (100%) | 1 · 2 · 3 |
| `id_empresa` | 7521 (100%) | 1 |
| `id_localestoque` | 7521 (100%) | 1 |
| `id_produto` | 7521 (100%) | 100000 · 100014 · 100016 |
| `id_usuario` | 7521 (100%) | 1 |
| `estoque_desejado` | 7521 (100%) | 2.000 · 1.000 · 6.000 |
| `diferenca` | 7521 (100%) | 2.000 · 1.000 · 6.000 |
| `data_hora` | 7521 (100%) | '2024-04-04 17:18:36' |
| `obs` | 7521 (100%) | 'MIGRACAO' |
| `status` | 7521 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 7.521 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7521 (100%) | 1 · 2 · 3 |
| `id_empresa` | 7521 (100%) | 1 |
| `id_produto` | 7521 (100%) | 100000 · 100014 · 100016 |
| `id_localestoque` | 7521 (100%) | 1 |
| `quantidade` | 7521 (100%) | 2.000 · 1.000 · 6.000 |
| `datahora_alteracao` | 7521 (100%) | '2024-04-04 17:18:36' |

### `estoque` — 7.521 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7521 (100%) | 1 · 2 · 3 |
| `id_empresa` | 7521 (100%) | 1 |
| `id_localestoque` | 7521 (100%) | 1 |
| `id_controle` | 7521 (100%) | 1 · 2 · 3 |
| `id_produto` | 7521 (100%) | 100000 · 100014 · 100016 |
| `quantidade` | 7521 (100%) | 2.000 · 1.000 · 6.000 |
| `data_hora` | 7521 (100%) | '2024-04-04 17:18:36' |
| `operacao` | 7521 (100%) | 'E' |
| `tipo` | 7521 (100%) | 'AE' |
| `descricao_tipo` | 7521 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 7521 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.236 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1236 (100%) | 1 · 2 · 3 |
| `cest` | 1236 (100%) | '0000000' · '0100400' · '0101300' |
| `ncm` | 1236 (100%) | '00000000' · '39233000' · '65061000' |
| `descricao` | 1236 (100%) | 'PADRAO' · 'Reservatarios de aleo' · 'Capacetes e artefatos de uso semelhante, de proteaao, para  |

### `cliente` — 1.225 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1225 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1225 (100%) | '9' · '1' |
| `nome` | 1225 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLEONICE DE OLIVEIRA COSTA' |
| `numero` | 1225 (100%) | 'SN' · '10' · '08' |
| `ativo` | 1225 (100%) | '1' |
| `tipo` | 1225 (100%) | 'F' · 'J' |
| `id_pais` | 1225 (100%) | 34 |
| `id_estado` | 1225 (100%) | 22 · 10 · 5 |
| `id_cidade` | 1225 (100%) | 51 · 586 · 566 |
| `id_estado2` | 1225 (100%) | 22 · 10 · 5 |
| `id_cidade2` | 1225 (100%) | 51 · 10 · 546 |
| `id_empresa` | 1225 (100%) | 1 |
| `data_cadastro` | 1225 (100%) | '2019-09-25' · '2024-04-04' |
| `datahora_alteracao` | 1225 (100%) | '2024-01-11 16:18:27' · '2024-04-04 17:16:33' · '2024-04-04 17:31:03' |
| `pode_aprazo` | 1225 (100%) | 'S' |
| `pode_cartacobranca` | 1225 (100%) | 'S' |
| `tabela_preco` | 1225 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1225 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1225 (100%) | '(  )    -    ' · '(  )     -    ' |
| `obs` | 1223 (100%) | 'FONE: \nCEL: \nTEL: ' · 'FONE: \nCEL: (99)98523-2559\nTEL: (99)98523-2559' · 'FONE: (99)9100-5638\nCEL: \nTEL: ' |
| `numero_cartao` | 1222 (100%) | '485' · '1157' · '349' |
| `avalista_cpf` | 1217 (99%) | '   .   .   -  ' |
| `avalista_fone` | 1217 (99%) | '(  )    -    ' |
| `endereco` | 1069 (87%) | 'RUA DAS PEDRINHAS' · 'VILA ALAN CARDEQUE' · 'RUA FILITO SANTOS' |
| `bairro` | 1061 (87%) | 'CENTRO' · 'VILA VIANA' · 'CANOEIRO' |
| `cep` | 1047 (85%) | '65740000' · '65940000' · '65925000' |
| `cpf_cnpj` | 1024 (84%) | '00000000000' · '00910739366' · '34515259334' |
| `tel_comercial` | 463 (38%) | '(99)99100-5638' · '(99)98128-8420' · '(99)98499-7399' |
| `referencia` | 454 (37%) | 'ZONA RURAL SITIO NOVO MA' · 'SALAO SOL CABELLOS' · 'PROXIMO A OFICINA DO GAGO' |
| `telefone` | 428 (35%) | '(99)98523-2559' · '(99)98189-6172' · '(99)98499-7399' |
| `fax` | 100 (8%) | '(99)98523-2559' · '(99)99190-4423' · '(99)98806-6133' |
| `razao_social` | 35 (3%) | 'ANA CLEIA OLIVEIRA SILVA ME' · 'W L NOUGUEIRA JUNIOR' · 'SALAO DA NICE /JANICE NUNES BEZERRA DA SILVA' |
| `email_adi` | 35 (3%) | 'ana.fragrancianoar@gmail.com	' · 'katiagalvaocunha@gmail.com .br' · 'anaribeiro2012@hotmail.com' |
| `ie` | 17 (1%) | '125617968' · '122334159' · '12.567808 8' |
| `sexo_adi` | 10 (1%) | ' ' |
| `estcivil_adi` | 10 (1%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+34)_

### `receber` — 866 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 866 (100%) | 1 · 2 · 3 |
| `id_empresa` | 866 (100%) | 1 |
| `id_cliente` | 866 (100%) | 274 · 438 · 375 |
| `id_usuario` | 866 (100%) | 1 |
| `id_cobrador` | 866 (100%) | 1 |
| `id_vendedor` | 866 (100%) | 1 |
| `id_operador` | 866 (100%) | 1 |
| `id_pagamento` | 866 (100%) | 6 |
| `id_planocontas` | 866 (100%) | 28 |
| `id_contamovimento` | 866 (100%) | 1 |
| `tipo` | 866 (100%) | 'FD' |
| `status` | 866 (100%) | 'CA' |
| `documento` | 866 (100%) | '900275' · '850012' · '3' |
| `lancamento` | 866 (100%) | '2019-03-07' · '2019-10-31' · '2018-03-06' |
| `emissao` | 866 (100%) | '2019-03-07 18:13:34' · '2019-10-31 18:32:47' · '2018-03-06 14:33:18' |
| `vencimento` | 866 (100%) | '2019-06-01' · '2020-01-19' · '2018-03-22' |
| `parcela` | 866 (100%) | '1/1' |
| `valor_original` | 866 (100%) | 1127.000 · 948.600 · 546.000 |
| `historico` | 866 (100%) | 'MIGRACAO: 2024-04-04' |
| `obs` | 866 (100%) | 'ID PESSOA: {36576EA6-0C13-4A97-836F-9C799CC9246B}\nDESCRICA · 'ID PESSOA: {5B1078F5-B416-47C3-8FBF-5C5A82C8B1FE}\nDESCRICA · 'ID PESSOA: {4F0D54DE-6112-4C68-A29D-35ECCF6B63C5}\nDESCRICA |

_Sempre vazias:_ `id_convenio`, `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 68 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 68 (100%) | 1 · 2 · 3 |
| `id_empresa` | 68 (100%) | 1 |
| `id_estado` | 68 (100%) | 14 · 5 · 11 |
| `id_cidade` | 68 (100%) | 184 · 2049 · 2514 |
| `tipo` | 68 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 68 (100%) | 'SEL' · 'Outros' |
| `nome` | 68 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SPD DISTRIBUIDORA DE COSMETICOS -GRUPO LAMS DISTRIBUIDORA' |
| `fone` | 68 (100%) | '(  )     -   ' · '(  )     -    ' · '(11)93346-6944' |
| `fax` | 68 (100%) | '(  )     -   ' · '(  )     -    ' · '(73)93011-0900' |
| `ativo` | 68 (100%) | '1' |
| `obs` | 66 (97%) | 'FONE: \nCEL: \nTEL: ' · 'FONE: (11)3346-6944\nCEL: \nTEL: ' · 'FONE: (73)3011-0900\nCEL: (73)3011-0900\nTEL: ' |
| `razao_social` | 63 (93%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SPD DISTRIBUIDORA DE COSMETICOS -GRUPO LAMS DISTRIBUIDORA' |
| `cnpj_cpf` | 63 (93%) | '00.000.000/0000-00' · '24.327.369/0001-71' · '21.315.028/0001-98' |
| `bairro` | 63 (93%) | 'SEM BAIRRO' · 'CENTRO' · 'PARADISO' |
| `endereco` | 61 (90%) | 'RUA MARIA ISABEL DOS SANTOS' · 'RUA JOSE DE CASTRO TEIXEIRA' · 'ROD. RAPOSO TAVARES, KM 27,5' |
| `cep` | 60 (88%) | '42700000' · '35590000' · '6707000' |
| `ie` | 58 (85%) | '131047734' · '0024571460074' · '278061454115' |
| `numero` | 23 (34%) | '27505' · '21314' · '350' |
| `email_site` | 4 (6%) | 'faturamento@braehaircare.com' · 'dompel@dompel.com' · 'sac@martins.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 53 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 53 (100%) | 1 · 2 · 3 |
| `descricao` | 53 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 53 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 53 (100%) | '2024-01-11 16:18:27' · '2024-04-04 14:52:56' |
| `ativo` | 53 (100%) | '1' |
| `nome` | 38 (72%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fabricante` — 41 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 41 (100%) | 1 · 2 · 3 |
| `nome` | 41 (100%) | 'PADRAO' · 'DEFFINIS' · 'DEFFINS' |
| `datahora_alteracao` | 41 (100%) | '2024-01-11 16:18:27' · '2024-04-04 14:53:08' |
| `ativo` | 41 (100%) | '1' |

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

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 400  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 3 (100%) | 'PA' · 'MA' |
| `id_estado` | 3 (100%) | 14 · 10 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 · 21 |
| `id_cfop` | 3 (100%) | 289 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `pis_saida` | 3 (100%) | '07' |
| `cofins_saida` | 3 (100%) | '07' |
| `datahora_alteracao` | 3 (100%) | '2024-01-11 16:18:27' · '2024-04-04 17:19:14' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '33' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (33%) | '53' |
| `ipi_codigo_enquadramento` | 1 (33%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `pagar` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_usuario` | 2 (100%) | 1 |
| `id_empresa` | 2 (100%) | 1 |
| `id_pagamento` | 2 (100%) | 46 |
| `id_planocontas` | 2 (100%) | 108 |
| `id_fornecedor` | 2 (100%) | 61 |
| `id_contamovimento` | 2 (100%) | 1 |
| `tipo` | 2 (100%) | 'FP' |
| `status` | 2 (100%) | 'CA' |
| `documento` | 2 (100%) | '16803 1/2' · '16803 2/2' |
| `lancamento` | 2 (100%) | '2017-07-31' |
| `emissao` | 2 (100%) | '2017-08-09 17:19:30' · '2017-08-09 17:19:31' |
| `vencimento` | 2 (100%) | '2017-09-08' · '2017-10-09' |
| `parcela` | 2 (100%) | '1/1' |
| `valor_original` | 2 (100%) | 746.250 |
| `valor` | 2 (100%) | 746.250 |
| `historico` | 2 (100%) | 'MIGRACAO: 2024-04-04' |
| `valor_arec` | 2 (100%) | 746.250 |
| `obs` | 2 (100%) | 'ID PESSOA: {75D8EF0C-50D1-4B53-B866-FB94D28FA5E4}\nDESCRICA |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

