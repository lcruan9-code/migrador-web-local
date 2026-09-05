# Gabarito — GZ Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `gzsistemas` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GZ_SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SCRIPT COM FINANCEIRO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 23.015 |
| `ncm` | 10.362 |
| `ajusteestoque` | 8.277 |
| `estoque` | 8.277 |
| `estoquesaldo` | 8.277 |
| `grupotributacao` | 1.879 |
| `cest` | 1.183 |
| `cliente` | 706 |
| `fornecedor` | 582 |
| `subcategoria` | 399 |
| `unidade` | 38 |
| `categoria` | 18 |
| **TOTAL** | **63.013** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 23.015 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23015 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 23015 (100%) | '132' · '133' · '134' |
| `nome` | 23015 (100%) | 'MACARRAO PERIQUITO PARAFUSO 500G' · 'SOPAO SANDELLA CARNE/LEGUME 180G' · 'CUP NOODLES GALINHA CAIPIRA 71G' |
| `descricao` | 23015 (100%) | 'MACARRAO PERIQUITO PRAF' · 'SOPAO DE CARNE SANDELA' · 'CUP NOODLES GALINHA CAIP' |
| `id_grupotributacao` | 23015 (100%) | 1268 · 1232 · 1190 |
| `id_categoria` | 23015 (100%) | 15 · 4 · 16 |
| `id_cfop` | 23015 (100%) | 355 · 289 |
| `id_cst` | 23015 (100%) | 10 · 1 · 14 |
| `id_ncm` | 23015 (100%) | 248 · 320 · 251 |
| `id_cest` | 23015 (100%) | 124 · 115 · 114 |
| `id_fabricante` | 23015 (100%) | 1 |
| `id_fornecedor` | 23015 (100%) | 1 · 3 · 16 |
| `id_unidade` | 23015 (100%) | 1 · 4 · 9 |
| `id_subcategoria` | 23015 (100%) | 256 · 364 · 136 |
| `id_empresa` | 23015 (100%) | 1 |
| `pode_desconto` | 23015 (100%) | 'S' |
| `pode_fracionado` | 23015 (100%) | 'N' · 'S' |
| `pode_balanca` | 23015 (100%) | 'N' |
| `pode_lote` | 23015 (100%) | 'N' |
| `pode_comissao` | 23015 (100%) | 'N' |
| `pode_lerpeso` | 23015 (100%) | 'N' |
| `pode_atualizarncm` | 23015 (100%) | 'N' |
| `datahora_cadastro` | 23015 (100%) | '2013-06-11 11:12:43' · '2013-06-12 11:12:43' · '2013-06-13 11:12:43' |
| `datahora_alteracao` | 23015 (100%) | '2022-11-04 11:49:17' · '2022-11-04 12:02:08' |
| `qtd_embalagem` | 23015 (100%) | 1.000 |
| `tipo_produto` | 23015 (100%) | 'PRODUTO' |
| `ativo` | 23015 (100%) | '1' |
| `observacoes` | 23015 (100%) | '\nPRODUTO DE MIGRACAO: 2022-11-04 11:51:11' |
| `rms_med` | 23015 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 23015 (100%) | 'S' |
| `trib_pissaida` | 23015 (100%) | '07' · '01' · '06' |
| `trib_cofinssaida` | 23015 (100%) | '07' · '01' · '06' |
| `trib_genero` | 23015 (100%) | '19' · '21' · '11' |
| `preco_compra` | 22110 (96%) | 1.530 · 4.650 · 3.560 |
| `valor_compra` | 22110 (96%) | 1.530 · 4.650 · 3.560 |
| `preco_custo` | 22110 (96%) | 1.530 · 4.650 · 3.560 |
| `preco_venda` | 22102 (96%) | 1.950 · 6.140 · 4.690 |
| `margem_lucro` | 21204 (92%) | 27.450 · 32.040 · 31.740 |
| `codigo_barras` | 20667 (90%) | '7896804402279' · '7898514350130' · '7891079008034' |
| `trib_ipisaida` | 20291 (88%) | '03' · '49' · '02' |
| `custo_medio` | 19116 (83%) | 4.650 · 2.821 · 2.503 |
| `estoque` | 8277 (36%) | 46.000 · 2592.000 · 225.000 |
| `trib_pisaliqsaida` | 7884 (34%) | 1.650 · 0.650 · 1.000 |
| `trib_cofinsaliqsaida` | 7883 (34%) | 7.600 · 3.000 · 1.000 |
| `referencia` | 984 (4%) | 'CX 50' · 'CX50' · 'FAZ 10L' |
| `estoque_max` | 710 (3%) | 1.000 · 342.000 · 70.000 |
| `estoque_minimo` | 615 (3%) | 271.000 · 13.000 · 4.000 |
| `peso_bruto` | 31 (0%) | 5.196 · 10.224 · 0.258 |
| `peso_liquido` | 29 (0%) | 4.800 · 9.600 · 0.250 |
| `tipo_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+18)_

### `ncm` — 10.362 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10362 (100%) | 1 · 2 · 3 |
| `codigo` | 10362 (100%) | '00000000' · '01012100' · '02012090' |
| `ativo` | 10362 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 17.260 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 15.450 · 22.270 |
| `aliquota_estadual` | 10336 (100%) | 15.000 · 18.000 · 12.000 |
| `descricao` | 9675 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'ASININOS' |
| `ex` | 421 (4%) | '01' · '02' · '04' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 8.277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8277 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8277 (100%) | 1 |
| `id_localestoque` | 8277 (100%) | 1 |
| `id_produto` | 8277 (100%) | 100001 · 100002 · 100008 |
| `id_usuario` | 8277 (100%) | 1 |
| `estoque_desejado` | 8277 (100%) | 46.000 · 2592.000 · 225.000 |
| `diferenca` | 8277 (100%) | 46.000 · 2592.000 · 225.000 |
| `data_hora` | 8277 (100%) | '2022-11-04 11:53:21' |
| `obs` | 8277 (100%) | 'MIGRACAO' |
| `status` | 8277 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 8.277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8277 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8277 (100%) | 1 |
| `id_localestoque` | 8277 (100%) | 1 |
| `id_controle` | 8277 (100%) | 1 · 2 · 3 |
| `id_produto` | 8277 (100%) | 100001 · 100002 · 100008 |
| `quantidade` | 8277 (100%) | 46.000 · 2592.000 · 225.000 |
| `data_hora` | 8277 (100%) | '2022-11-04 11:53:21' |
| `operacao` | 8277 (100%) | 'E' |
| `tipo` | 8277 (100%) | 'AE' |
| `descricao_tipo` | 8277 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 8277 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 8.277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8277 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8277 (100%) | 1 |
| `id_produto` | 8277 (100%) | 100001 · 100002 · 100008 |
| `id_localestoque` | 8277 (100%) | 1 |
| `quantidade` | 8277 (100%) | 46.000 · 2592.000 · 225.000 |
| `datahora_alteracao` | 8277 (100%) | '2022-11-04 11:53:21' |

### `grupotributacao` — 1.879 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1879 (100%) | 1 · 2 · 3 |
| `nome` | 1879 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  NCM 15171000  /  PIS e COFINS 0 · '\|  CST 00  /  CFOP 5102  /  NCM 82119210  /  PIS e COFINS 0 |
| `uf` | 1879 (100%) | 'PA' · 'MA' |
| `id_estado` | 1879 (100%) | 14 · 10 |
| `id_ncm` | 1879 (100%) | 1 · 203 · 613 |
| `id_cst` | 1879 (100%) | 14 · 1 · 3 |
| `id_cfop` | 1879 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 1879 (100%) | 414 |
| `id_cfop_devolucao` | 1879 (100%) | 23 |
| `id_cfop_transferencia` | 1879 (100%) | 311 |
| `ncm` | 1879 (100%) | '00000000' · '15171000' · '82119210' |
| `pis_saida` | 1879 (100%) | '07' · '06' · '01' |
| `cofins_saida` | 1879 (100%) | '07' · '06' · '01' |
| `ativo` | 1879 (100%) | '1' |
| `genero` | 1878 (100%) | '15' · '82' · '20' |
| `icms_observacao_fiscal` | 1878 (100%) | 'CRIADO PADRAO DE MIGRACAO' |
| `pis_saida_aliquota` | 616 (33%) | 1.650 · 0.650 |
| `cofins_saida_aliquota` | 616 (33%) | 7.600 · 3.000 |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `preco_cmv`

### `cest` — 1.183 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1183 (100%) | 1 · 2 · 3 |
| `cest` | 1183 (100%) | '0000000' · '0100200' · '0100900' |
| `ncm` | 1183 (100%) | '00000000' · '3917' · '40169990' |
| `descricao` | 1177 (99%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Tapetes, revestimentos, mesmo confeccionados, batentes, buc |

### `cliente` — 706 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 706 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 706 (100%) | '00000000000' · '93777221368' · '91771285834' |
| `ie_indicador` | 706 (100%) | '9' |
| `nome` | 706 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ADAILTON DE SOUZA SANTOS' |
| `ativo` | 706 (100%) | '1' |
| `tipo` | 706 (100%) | 'F' · 'J' |
| `id_pais` | 706 (100%) | 34 |
| `id_estado` | 706 (100%) | 22 · 10 · 18 |
| `id_cidade` | 706 (100%) | 51 · 546 · 552 |
| `id_estado2` | 706 (100%) | 22 · 10 · 18 |
| `id_cidade2` | 706 (100%) | 51 · 546 · 552 |
| `id_empresa` | 706 (100%) | 1 |
| `data_cadastro` | 706 (100%) | '2019-09-25' · '2016-06-23' · '2016-06-29' |
| `pode_aprazo` | 706 (100%) | 'S' |
| `pode_cartacobranca` | 706 (100%) | 'S' |
| `tabela_preco` | 706 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 706 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 706 (100%) | '(  )    -    ' |
| `obs` | 704 (100%) | 'COMERCIAL: ()     -    \nFONE: (99)35380-782 \nFAX: ()      · 'COMERCIAL: ()\nFONE: (99)91230077\nFAX: ()\nCONTATO: \nMIGR · 'COMERCIAL: ()\nFONE: (99)91255087\nFAX: ()\nCONTATO: \nMIGR |
| `avalista_cpf` | 702 (99%) | '   .   .   -  ' |
| `avalista_fone` | 702 (99%) | '(  )    -    ' |
| `endereco` | 699 (99%) | 'JOAO PESSOA' · 'MARANHAO' · 'FAZENDA SANTA IZABEL' |
| `cep` | 684 (97%) | '65930000' · '6593000' · '65760000' |
| `bairro` | 671 (95%) | 'JACU' · 'TANCREDO' · 'TRINTA' |
| `apelido_adi` | 511 (72%) | 'ADAILTON DE SOUSA SA' · 'MAZIM ITINGA FAZENDA' · 'MULHER DO NEGAO FRAN' |
| `nascimento_adi` | 508 (72%) | '2013-05-27' · '1986-10-25' · '2013-06-17' |
| `numero` | 452 (64%) | '150' · '1616' · '108' |
| `emissao` | 357 (51%) | '2016-06-23' · '2008-04-20' · '2009-09-22' |
| `rg` | 244 (35%) | '1362006' · '0397959020102' · '0314701720067' |
| `email_adi` | 226 (32%) | 'lourysilva_feitosa@hotmail.com' · 'marcus.digicom@gmail.com' · 'edinelton.sa@ferroeste.com.br' |
| `limite_credito` | 209 (30%) | 50556.270 · 376.030 · 1723.830 |
| `razao_social` | 193 (27%) | 'DAMIAO LICA PAULINO' · 'SOARES E SENA LTDA-ME' · 'GUSA NORDESTE S/A' |
| `referencia` | 149 (21%) | 'SUNIL' · 'CHAPADAO' · 'TRINTA' |
| `ie` | 84 (12%) | '122873645' · '123557046' · '121038327' |
| `orgao` | 71 (10%) | 'SSPMA' · 'SSPPI' · 'SSPSE' |
| `mae_adi` | 66 (9%) | 'MARIA VILANI DA SILVA SOUSA' · 'ANGELICA CRUZ DO NASCIMENTO' · 'CLAUDETE RODRIGUES PACHECO' |
| `pai_adi` | 62 (9%) | 'JOSE BONIFACIO DE SOUSA FILHO' · 'ANTONIO MANOEL DE ARAUJO' · 'ALARICO RODRIGUES PACHECO' |
| `sexo_adi` | 6 (1%) | ' ' |
| `estcivil_adi` | 6 (1%) | ' ' |
| `datahora_alteracao` | 6 (1%) | '2022-04-20 10:31:31' · '2022-11-04 11:56:13' · '2022-11-04 11:56:19' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+29)_

### `fornecedor` — 582 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 582 (100%) | 1 · 2 · 3 |
| `id_empresa` | 582 (100%) | 1 |
| `id_estado` | 582 (100%) | 14 · 10 · 26 |
| `id_cidade` | 582 (100%) | 184 · 552 · 655 |
| `tipo` | 582 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 582 (100%) | 'SEL' · 'Outros' |
| `nome` | 582 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'HOT BEL' |
| `fone` | 582 (100%) | '(  )    -    ' |
| `fax` | 582 (100%) | '(  )    -    ' |
| `ativo` | 582 (100%) | '1' |
| `obs` | 580 (100%) | 'FONE-1: (99)3523-3959\nFAX: (99)35232659\nCONCATO: MESQUITA · 'FONE-1: (99)35429000\nFAX: ()\nCONCATO: \nTEL COMERCIAL: () · 'FONE-1: (99)21019400\nFAX: ()\nCONCATO: \nTEL COMERCIAL: () |
| `endereco` | 578 (99%) | '010KM1350' · 'RUAPROFJOCAREGO' · 'JK' |
| `bairro` | 573 (98%) | 'SEM BAIRRO' · 'COCO GRANDE' · 'CENTRO' |
| `cep` | 572 (98%) | '65909170' · '65800000' · '65901430' |
| `cnpj_cpf` | 455 (78%) | '00.000.000/0000-00' · '02.871.155/0001-29' · '23.439.441/0001-90' |
| `razao_social` | 425 (73%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'HOT BEL DISTRIBUIDORA' |
| `numero` | 387 (66%) | '10' · '100' · '1692' |
| `ie` | 363 (62%) | '121687716' · '121052389' · '121583813' |
| `email_site` | 95 (16%) | 'noealbuquerque@hotmail.com' · 'supbarataocentro@hotmail.com' · 'cearaalimentos@cearaalimentos.com.br' |

_Sempre vazias:_ `id_planocontas`

### `subcategoria` — 399 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 399 (100%) | 1 · 2 · 3 |
| `id_categoria` | 399 (100%) | 1 |
| `nome` | 399 (100%) | 'PADRAO' · 'ABSORVENTE' · 'ACAI' |
| `datahora_alteracao` | 399 (100%) | '2022-04-20 10:31:31' · '2022-11-04 09:20:27' |
| `ativo` | 399 (100%) | 1 |

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2022-04-20 10:31:31' · '2022-11-04 08:51:24' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 18 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 18 (100%) | 1 · 2 · 3 |
| `nome` | 18 (100%) | 'PADRAO' · 'ACOUGUE' · 'BEBIDAS' |
| `datahora_alteracao` | 18 (100%) | '2022-04-20 10:31:31' · '2022-11-04 09:23:24' |
| `ativo` | 18 (100%) | 1 |

_Sempre vazias:_ `comissao`

