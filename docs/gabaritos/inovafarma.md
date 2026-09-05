# Gabarito — Inovafarma

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `inovafarma` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\INOVAFARMA` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `2 -script contas a receber separado por titulo com clientes novos.txt` |
| Script de mapeamento | `3 - RECEBER POR EXCEL - Rel -RESUMIDO POR CLIENTE-.txt` |
| Script de mapeamento | `4 - OBS - VERIFICAR COM A REVENDA QUAL FILIAL VAI SER MIGRADA.txt` |
| Script de mapeamento | `INOVAFARMA.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 101.309 |
| `ncm` | 10.478 |
| `fabricante` | 2.813 |
| `ajusteestoque` | 2.433 |
| `estoque` | 2.433 |
| `estoquesaldo` | 2.433 |
| `cest` | 1.200 |
| `cliente` | 633 |
| `receber` | 428 |
| `fornecedor` | 113 |
| `subcategoria` | 60 |
| `unidade` | 42 |
| `categoria` | 21 |
| `grupotributacao` | 18 |
| **TOTAL** | **124.414** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 101.309 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 101309 (100%) | 231070 · 231071 · 231072 |
| `nome` | 101309 (100%) | 'PRODUTO AVULSO' · '20 BIBI CT 30 CAPS' · 'A SAUDE DA MULHER SUS FR 150ML' |
| `id_grupotributacao` | 101309 (100%) | 18 · 2 · 14 |
| `id_categoria` | 101309 (100%) | 3 · 5 · 10 |
| `id_cfop` | 101309 (100%) | 355 · 289 |
| `id_cst` | 101309 (100%) | 10 · 1 · 5 |
| `id_ncm` | 101309 (100%) | 1 · 132 · 289 |
| `id_cest` | 101309 (100%) | 1 · 50 · 46 |
| `id_fabricante` | 101309 (100%) | 1 · 1491 · 686 |
| `id_fornecedor` | 101309 (100%) | 1 |
| `id_unidade` | 101309 (100%) | 1 · 37 · 13 |
| `id_subcategoria` | 101309 (100%) | 1 · 31 · 25 |
| `id_empresa` | 101309 (100%) | 1 |
| `pode_desconto` | 101309 (100%) | 'S' |
| `pode_fracionado` | 101309 (100%) | 'N' |
| `pode_balanca` | 101309 (100%) | 'N' |
| `pode_lote` | 101309 (100%) | 'N' |
| `pode_comissao` | 101309 (100%) | 'S' |
| `pode_lerpeso` | 101309 (100%) | 'N' |
| `pode_atualizarncm` | 101309 (100%) | 'S' |
| `datahora_cadastro` | 101309 (100%) | '2023-05-04 09:13:50' · '2023-05-04 09:13:51' · '2023-05-04 09:13:52' |
| `datahora_alteracao` | 101309 (100%) | '2023-05-04 12:44:20' · '2023-05-04 15:16:16' |
| `qtd_embalagem` | 101309 (100%) | 1.000 |
| `tipo_produto` | 101309 (100%) | 'PRODUTO' |
| `ativo` | 101309 (100%) | '1' |
| `observacoes` | 101309 (100%) | '\nPRODUTO DE MIGRACAO: 2023-05-04 12:52:23' |
| `rms_med` | 101309 (100%) | ' .    .    .   - ' · '4.7076.0368.002-3' · '1.0235.1059.001-7' |
| `med_podeatualizar` | 101309 (100%) | 'S' |
| `trib_pissaida` | 101309 (100%) | '99' · '01' · '04' |
| `trib_cofinssaida` | 101309 (100%) | '99' · '01' · '04' |
| `trib_genero` | 101309 (100%) | '00' · '21' · '30' |
| `codigo` | 101308 (100%) | '11' · '21' · '31' |
| `preco_venda` | 101152 (100%) | 218.410 · 20.100 · 0.100 |
| `preco_compra` | 100276 (99%) | 109.170 · 13.890 · 0.100 |
| `valor_compra` | 100276 (99%) | 109.170 · 13.890 · 0.100 |
| `preco_custo` | 100276 (99%) | 157.990 · 15.090 · 0.100 |
| `custo_medio` | 98989 (98%) | 71.330 · 14.450 · 1.700 |
| `margem_lucro` | 94614 (93%) | 38.240 · 33.200 · 38.150 |
| `codigo_barras` | 89586 (88%) | '7891317129958' · '7896004817477' · '7894164000623' |
| `descricao` | 89261 (88%) | 'BIFIDOBACTERIUM LACTIS+LACTOBACILLUS ACIDOPHILLUS' · 'PASSIFLORA+PLUMERIA LANCIFOLIA+SALICILATO DE SODIO' · 'PERFUMARIA' |
| `comissao` | 11169 (11%) | 5.000 · 1.000 · 2.000 |
| `referencia` | 11009 (11%) | '175110131' · '45678958837' · '45678929993' |
| `preco_promocao` | 3291 (3%) | 20.000 · 17.960 · 5.000 |
| `estoque` | 2433 (2%) | 1.000 · 3.000 · 9.000 |
| `desconto_max` | 1440 (1%) | 10.000 · 3.000 · 5.000 |
| `preco_venda2` | 1372 (1%) | 30.000 · 73.950 · 58.000 |
| `margem_lucro2` | 1347 (1%) | 1462.500 · 2628.780 · 1307.770 |
| `med_precovendafpop` | 251 (0%) | 2.430 · 7.540 · 0.100 |
| `tipo_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`
 _(+18)_

### `ncm` — 10.478 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10478 (100%) | 1 · 2 · 3 |
| `codigo` | 10478 (100%) | '00000000' · '02013000' · '02063000' |
| `ativo` | 10478 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 7.000 · 17.000 · 25.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 15.180 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 20.270 · 19.520 |
| `descricao` | 9696 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `fabricante` — 2.813 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2813 (100%) | 1 · 2 · 3 |
| `nome` | 2813 (100%) | 'PADRAO' · '3M BRASIL*' · 'A NATUREZA*' |
| `datahora_alteracao` | 2813 (100%) | '2022-04-20 10:31:31' · '2023-05-04 10:10:33' |
| `ativo` | 2813 (100%) | '1' |

### `ajusteestoque` — 2.433 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2433 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2433 (100%) | 1 |
| `id_localestoque` | 2433 (100%) | 1 |
| `id_produto` | 2433 (100%) | 231075 · 231083 · 231090 |
| `id_usuario` | 2433 (100%) | 1 |
| `estoque_desejado` | 2433 (100%) | 1.000 · 3.000 · 9.000 |
| `diferenca` | 2433 (100%) | 1.000 · 3.000 · 9.000 |
| `data_hora` | 2433 (100%) | '2023-05-04 12:54:01' |
| `obs` | 2433 (100%) | 'MIGRACAO' |
| `status` | 2433 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 2.433 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2433 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2433 (100%) | 1 |
| `id_localestoque` | 2433 (100%) | 1 |
| `id_controle` | 2433 (100%) | 1 · 2 · 3 |
| `id_produto` | 2433 (100%) | 231075 · 231083 · 231090 |
| `quantidade` | 2433 (100%) | 1.000 · 3.000 · 9.000 |
| `data_hora` | 2433 (100%) | '2023-05-04 12:54:01' |
| `operacao` | 2433 (100%) | 'E' |
| `tipo` | 2433 (100%) | 'AE' |
| `descricao_tipo` | 2433 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2433 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 2.433 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2433 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2433 (100%) | 1 |
| `id_produto` | 2433 (100%) | 231075 · 231083 · 231090 |
| `id_localestoque` | 2433 (100%) | 1 |
| `quantidade` | 2433 (100%) | 1.000 · 3.000 · 9.000 |
| `datahora_alteracao` | 2433 (100%) | '2023-05-04 12:54:01' |

### `cest` — 1.200 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1200 (100%) | 1 · 2 · 3 |
| `cest` | 1200 (100%) | '0000000' · '0103000' · '0199900' |
| `ncm` | 1200 (100%) | '00000000' · '84099' · '0000000' |
| `descricao` | 1187 (99%) | 'PADRAO' · 'Partes reconhecaveis como exclusiva ou principalmente desti · 'Outras peaas, partes e acessarios para veaculos automotores |

### `cliente` — 633 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 633 (100%) | 1 · 2 · 11 |
| `ie_indicador` | 633 (100%) | '9' |
| `nome` | 633 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'SELMA' |
| `ativo` | 633 (100%) | '1' |
| `tipo` | 633 (100%) | 'F' · 'J' |
| `id_pais` | 633 (100%) | 34 |
| `id_estado` | 633 (100%) | 22 · 3 · 9 |
| `id_cidade` | 633 (100%) | 51 · 45 · 44 |
| `id_estado2` | 633 (100%) | 22 · 3 · 9 |
| `id_cidade2` | 633 (100%) | 51 · 45 · 44 |
| `id_empresa` | 633 (100%) | 1 |
| `data_cadastro` | 633 (100%) | '2019-09-25' · '2023-05-04' |
| `pode_aprazo` | 633 (100%) | 'S' |
| `pode_cartacobranca` | 633 (100%) | 'S' |
| `tabela_preco` | 633 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 633 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 633 (100%) | '(  )    -    ' |
| `avalista_cpf` | 633 (100%) | '   .   .   -  ' |
| `avalista_fone` | 633 (100%) | '(  )    -    ' |
| `obs` | 631 (100%) | 'TELEFONE: \nCELULAR: \nFAX: NMIGRACAO INOVAFARMA: 2023-05-0 |
| `numero` | 613 (97%) | 'SN140' · 'SN' · 'S N' |
| `endereco` | 406 (64%) | 'R. 22 DE OUTUBRO' · 'AV. SANTOS DUMONT' · 'R.ZUILA BEZERRA' |
| `cpf_cnpj` | 379 (60%) | '00000000000' · '23343540234' · '56377045700' |
| `rg` | 364 (58%) | '614651' · '0237413' · '000000' |
| `nascimento_adi` | 355 (56%) | '1968-01-21' · '1959-09-14' · '1950-01-01' |
| `bairro` | 277 (44%) | 'LIBERDADE' · 'AEROPORTO' · 'SATEL' |
| `cep` | 182 (29%) | '69934000' · '69940000' · '3' |
| `referencia` | 26 (4%) | '999363800' · '99935.8206' · '99971.6382' |
| `razao_social` | 10 (2%) | 'ASSISTENCIA SOCIAL. (ASSEMBLEIA DE DEUS)' · 'DROGARIA PARANA' · 'DROGARIA LONDRINA' |
| `ie` | 3 (0%) | '15425' · '1111111' · '99918 6490' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `datahora_alteracao` | 2 (0%) | '2022-04-20 10:31:31' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+36)_

### `receber` — 428 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 428 (100%) | 1 · 2 · 3 |
| `id_empresa` | 428 (100%) | 1 |
| `id_cliente` | 428 (100%) | 1421 · 5491 · 3371 |
| `id_usuario` | 428 (100%) | 1 |
| `id_cobrador` | 428 (100%) | 1 |
| `id_vendedor` | 428 (100%) | 1 |
| `id_operador` | 428 (100%) | 1 |
| `id_pagamento` | 428 (100%) | 6 |
| `id_planocontas` | 428 (100%) | 28 |
| `id_contamovimento` | 428 (100%) | 1 |
| `tipo` | 428 (100%) | 'FD' |
| `status` | 428 (100%) | 'CA' |
| `documento` | 428 (100%) | '00' |
| `lancamento` | 428 (100%) | '2023-03-14' · '2023-03-18' · '2023-04-03' |
| `emissao` | 428 (100%) | '2023-03-14 12:38:10' · '2023-03-18 12:38:10' · '2023-04-03 12:38:10' |
| `vencimento` | 428 (100%) | '2023-04-14' · '2023-04-20' · '2023-04-10' |
| `parcela` | 428 (100%) | '1/1' · '3/4' · '4/4' |
| `valor_original` | 428 (100%) | 12.230 · 26.340 · 20.260 |
| `historico` | 428 (100%) | 'MIGRACAO INOVAFARMA: 2023-05-04 12:38:10' |
| `obs` | 428 (100%) | 'CLIENTE: ADELCIREI GOMES FIRMINO\nDOC: 2119211\nCUPOM: 2108 · 'CLIENTE: ADELCIREI GOMES FIRMINO\nDOC: 2121291\nCUPOM: 2110 · 'CLIENTE: ADELCIREI GOMES FIRMINO\nDOC: 2129891\nCUPOM: 2118 |
| `n_documento` | 426 (100%) | '2119211' · '2121291' · '2129891' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 113 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 113 (100%) | 1 · 2 · 11 |
| `id_empresa` | 113 (100%) | 1 |
| `id_estado` | 113 (100%) | 14 · 3 · 9 |
| `id_cidade` | 113 (100%) | 184 · 40 · 5390 |
| `tipo` | 113 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 113 (100%) | 'SEL' · 'Outros' |
| `nome` | 113 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RECOL DISTRIBUICAO E COMERCIO LTDA' |
| `fone` | 113 (100%) | '(  )    -    ' |
| `fax` | 113 (100%) | '(  )    -    ' |
| `ativo` | 113 (100%) | '1' |
| `razao_social` | 112 (99%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RECOL DISTRIBUICAO E COMERCIO LTDA' |
| `cnpj_cpf` | 112 (99%) | '00.000.000/0000-00' · '04.598.413/0001-70' · '01.206.820/0015-00' |
| `obs` | 111 (98%) | 'TELEFONE: 6921061200\nCELULAR: \nFAX: \nMIGRACAO INOVAFARMA · 'TELEFONE: 6240132000\nCELULAR: \nFAX: \nMIGRACAO INOVAFARMA · 'TELEFONE: 6832239034\nCELULAR: \nFAX: \nMIGRACAO INOVAFARMA |
| `bairro` | 109 (96%) | 'SEM BAIRRO' · 'TRIANGULO' · 'FAZENDA BARREIRO DO MEIO' |
| `endereco` | 109 (96%) | 'VIA CHICO MENDES' · 'ROD BR 153' · 'ESTRADA DIAS MARTINS' |
| `cep` | 109 (96%) | '69901365' · '75132400' · '69919180' |
| `ie` | 107 (95%) | '0100074100153' · '103331409' · '0102382400189' |
| `numero` | 104 (92%) | '1256' · '3621' · '456' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `subcategoria` — 60 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 60 (100%) | 1 · 2 · 3 |
| `id_categoria` | 60 (100%) | 1 |
| `nome` | 60 (100%) | 'PADRAO' · 'ACESSÃRIOS E UTILIDADES' · 'ATIVO IMOBILIZADO EQUIPAMENTOS' |
| `datahora_alteracao` | 60 (100%) | '2022-04-20 10:31:31' · '2023-05-04 10:23:19' |
| `ativo` | 60 (100%) | 1 |

### `unidade` — 42 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 42 (100%) | 1 · 2 · 3 |
| `descricao` | 42 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 42 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 42 (100%) | '2022-04-20 10:31:31' · '2023-05-04 10:11:11' |
| `ativo` | 42 (100%) | '1' |
| `nome` | 21 (50%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 21 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21 (100%) | 1 · 2 · 3 |
| `nome` | 21 (100%) | 'PADRAO' · 'IMPORTACAO' · 'MED MARCA RECEITUARIOS (ETICOS) E POPULARES ESPECI' |
| `datahora_alteracao` | 21 (100%) | '2022-04-20 10:31:31' · '2023-05-04 10:09:16' |
| `ativo` | 21 (100%) | 1 |
| `comissao` | 5 (24%) | 1.000 · 3.000 · 5.000 |

### `grupotributacao` — 18 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 18 (100%) | 1 · 2 · 3 |
| `nome` | 18 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGEM |
| `uf` | 18 (100%) | 'PA' · 'AC' |
| `id_estado` | 18 (100%) | 14 · 3 |
| `id_ncm` | 18 (100%) | 1 |
| `id_cst` | 18 (100%) | 14 · 1 · 5 |
| `id_cfop` | 18 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 18 (100%) | 414 |
| `id_cfop_devolucao` | 18 (100%) | 23 |
| `id_cfop_transferencia` | 18 (100%) | 311 |
| `ncm` | 18 (100%) | '00000000' |
| `pis_saida` | 18 (100%) | '07' · '01' · '04' |
| `cofins_saida` | 18 (100%) | '07' · '01' · '04' |
| `ativo` | 18 (100%) | '1' |
| `genero` | 17 (94%) | '21' · '33' · '10' |
| `icms_observacao_fiscal` | 17 (94%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

