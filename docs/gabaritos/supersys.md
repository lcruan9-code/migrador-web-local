# Gabarito — Supersys

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `supersys` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SUPERSYS` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.482 |
| `produto` | 10.154 |
| `ajusteestoque` | 5.277 |
| `estoquesaldo` | 5.277 |
| `estoque` | 5.277 |
| `receber` | 2.682 |
| `cliente` | 1.684 |
| `cest` | 1.187 |
| `subcategoria` | 643 |
| `fabricante` | 511 |
| `categoria` | 228 |
| `fornecedor` | 188 |
| `pagar` | 83 |
| `unidade` | 45 |
| `grupotributacao` | 4 |
| **TOTAL** | **43.722** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.482 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10482 (100%) | 1 · 2 · 3 |
| `codigo` | 10482 (100%) | '00000000' · '01012100' · '03038322' |
| `ativo` | 10482 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 17.500 · 12.000 · 2.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 16.840 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 20.640 |
| `descricao` | 9825 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'ASININOS' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 10.154 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10154 (100%) | 100000 · 100001 · 100002 |
| `nome` | 10154 (100%) | 'NEGUVON 20G' · 'ALICATE ANIEIS EXT.RETO 7-WORKER' · 'ARAME GALVONIZADO MACIO 1,65MM 1KG' |
| `id_grupotributacao` | 10154 (100%) | 3 · 2 · 4 |
| `id_categoria` | 10154 (100%) | 27 · 89 · 14 |
| `id_cfop` | 10154 (100%) | 289 · 355 |
| `id_cst` | 10154 (100%) | 19 · 14 · 21 |
| `id_ncm` | 10154 (100%) | 37 · 398 · 324 |
| `id_cest` | 10154 (100%) | 1 · 29 · 28 |
| `id_fabricante` | 10154 (100%) | 47 · 224 · 49 |
| `id_fornecedor` | 10154 (100%) | 72 · 1 · 5 |
| `id_unidade` | 10154 (100%) | 1 · 9 · 45 |
| `id_subcategoria` | 10154 (100%) | 397 · 26 · 51 |
| `id_empresa` | 10154 (100%) | 1 |
| `pode_desconto` | 10154 (100%) | 'S' |
| `pode_fracionado` | 10154 (100%) | 'N' · 'S' |
| `pode_balanca` | 10154 (100%) | 'N' · 'S' |
| `pode_lote` | 10154 (100%) | 'N' |
| `pode_comissao` | 10154 (100%) | 'S' |
| `pode_lerpeso` | 10154 (100%) | 'N' |
| `pode_atualizarncm` | 10154 (100%) | 'S' |
| `datahora_cadastro` | 10154 (100%) | '2018-09-20 21:38:20' · '2018-09-20 00:00:00' · '2023-01-06 00:00:00' |
| `datahora_alteracao` | 10154 (100%) | '2023-12-21 17:04:07' · '2023-12-21 17:10:26' · '2023-12-21 17:10:40' |
| `preco_compra` | 10154 (100%) | 5.340 · 29.790 · 23.250 |
| `valor_compra` | 10154 (100%) | 5.340 · 29.790 · 23.250 |
| `preco_custo` | 10154 (100%) | 5.340 · 29.790 · 23.250 |
| `preco_venda` | 10154 (100%) | 10.500 · 47.900 · 35.900 |
| `estoque_minimo` | 10154 (100%) | 1.000 |
| `estoque_max` | 10154 (100%) | 1.000 |
| `qtd_embalagem` | 10154 (100%) | 1.000 |
| `tipo_produto` | 10154 (100%) | 'PRODUTO' |
| `observacoes` | 10154 (100%) | 'OBS: \n\nPRODUTO DE MIGRACAO: 2023-12-21 17:05:11' · 'OBS: LOCAL DE FABRICAÃÃO: VALLEÃ\n\nPRODUTO DE MIGRACAO: |
| `rms_med` | 10154 (100%) | '...-' · ' .    .    .   - ' |
| `med_podeatualizar` | 10154 (100%) | 'S' |
| `trib_pissaida` | 10154 (100%) | '07' |
| `trib_cofinssaida` | 10154 (100%) | '07' |
| `trib_genero` | 10154 (100%) | '28' · '82' · '72' |
| `descricao` | 10151 (100%) | 'NEGUVON 20G' · 'ALICATE ANIEIS EXT.RETO 7-WORKER' · 'ARAME GALVONIZADO MACIO 1,65MM 1KG' |
| `local` | 10142 (100%) | 'CR01CR02CR03CR04' |
| `margem_lucro` | 10108 (100%) | 96.630 · 60.790 · 54.410 |
| `trib_icmsaliqsaida` | 7095 (70%) | 17.500 |
| `ativo` | 6216 (61%) | '1' |
| `estoque` | 5277 (52%) | 2.000 · 1.000 · 6.000 |
| `referencia` | 3068 (30%) | '5706915058772' · '1147901261631' · '24452' |
| `codigo_barras` | 2422 (24%) | '7891106001724' · '7899192203381' · '7893223008822' |
| `preco_antigo` | 1554 (15%) | 207.340 · 23.900 · 1.300 |
| `preco_venda3` | 224 (2%) | 260.000 · 48.900 · 39.000 |
| `margem_lucro3` | 221 (2%) | 25.600 · 71.760 · 44.710 |
| `id_unidadeatacado2` | 44 (0%) | 1 · 44 · 24 |
| `codigo` | 37 (0%) | '17898186002013' · '17898505141294' · '7899109918596' |
| `preco_venda4` | 35 (0%) | 54.600 · 65.000 · 84.750 |
| `margem_lucro4` | 35 (0%) | 49.590 · 16.070 · 52.460 |
| `preco_venda2` | 19 (0%) | 2.750 · 25.529 · 317.890 |
| `margem_lucro2` | 18 (0%) | 106.770 · 72.120 · 55.070 |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `qtd_minimapv4`, `desconto_max4`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`
 _(+19)_

### `ajusteestoque` — 5.277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5277 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5277 (100%) | 1 |
| `id_localestoque` | 5277 (100%) | 1 |
| `id_produto` | 5277 (100%) | 100004 · 100005 · 100006 |
| `id_usuario` | 5277 (100%) | 1 |
| `estoque_desejado` | 5277 (100%) | 2.000 · 1.000 · 6.000 |
| `diferenca` | 5277 (100%) | 2.000 · 1.000 · 6.000 |
| `data_hora` | 5277 (100%) | '2023-12-21 17:05:17' |
| `obs` | 5277 (100%) | 'MIGRACAO' |
| `status` | 5277 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 5.277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5277 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5277 (100%) | 1 |
| `id_produto` | 5277 (100%) | 100004 · 100005 · 100006 |
| `id_localestoque` | 5277 (100%) | 1 |
| `quantidade` | 5277 (100%) | 2.000 · 1.000 · 6.000 |
| `datahora_alteracao` | 5277 (100%) | '2023-12-21 17:05:17' |

### `estoque` — 5.277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5277 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5277 (100%) | 1 |
| `id_localestoque` | 5277 (100%) | 1 |
| `id_controle` | 5277 (100%) | 1 · 2 · 3 |
| `id_produto` | 5277 (100%) | 100004 · 100005 · 100006 |
| `quantidade` | 5277 (100%) | 2.000 · 1.000 · 6.000 |
| `data_hora` | 5277 (100%) | '2023-12-21 17:05:17' |
| `operacao` | 5277 (100%) | 'E' |
| `tipo` | 5277 (100%) | 'AE' |
| `descricao_tipo` | 5277 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 5277 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `receber` — 2.682 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2682 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2682 (100%) | 1 |
| `id_cliente` | 2682 (100%) | 135 · 39 · 26 |
| `id_usuario` | 2682 (100%) | 1 |
| `id_cobrador` | 2682 (100%) | 1 |
| `id_vendedor` | 2682 (100%) | 1 |
| `id_operador` | 2682 (100%) | 1 |
| `id_pagamento` | 2682 (100%) | 6 |
| `id_planocontas` | 2682 (100%) | 28 |
| `id_contamovimento` | 2682 (100%) | 1 |
| `tipo` | 2682 (100%) | 'FD' |
| `status` | 2682 (100%) | 'CA' |
| `documento` | 2682 (100%) | '00' |
| `n_documento` | 2682 (100%) | '0000020223' · '0000020233' · '0000020216' |
| `lancamento` | 2682 (100%) | '2023-12-20' · '2023-11-09' · '2023-12-21' |
| `emissao` | 2682 (100%) | '2023-12-20 17:03:36' · '2023-11-09 17:03:36' · '2023-12-21 17:03:36' |
| `vencimento` | 2682 (100%) | '2023-12-20' · '2024-01-19' · '2023-12-09' |
| `parcela` | 2682 (100%) | '1/1' |
| `historico` | 2682 (100%) | 'MIGRACAO: 2023-12-21' |
| `obs` | 2682 (100%) | 'CLIENTE: ESPEREDIANA SARAIVA\nOBS: Referente a venda nÂº 00 · 'CLIENTE: AMARILDO TEODORO DA SILVA\nOBS: Referente a venda  · 'CLIENTE: ALDO NUNES RODRIGUES\nOBS: Referente a venda nÂº 0 |
| `valor_original` | 2681 (100%) | 4.650 · 6.900 · 7.300 |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 1.684 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1684 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1684 (100%) | '9' · '1' |
| `nome` | 1684 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR PADRAO' |
| `tipo` | 1684 (100%) | 'F' · 'J' |
| `id_pais` | 1684 (100%) | 34 |
| `id_estado` | 1684 (100%) | 22 · 1 · 3 |
| `id_cidade` | 1684 (100%) | 51 · 52 · 50 |
| `id_estado2` | 1684 (100%) | 22 · 1 · 3 |
| `id_cidade2` | 1684 (100%) | 51 · 52 · 50 |
| `id_empresa` | 1684 (100%) | 1 |
| `data_cadastro` | 1684 (100%) | '2019-09-25' · '2017-02-25' · '2018-09-21' |
| `pode_aprazo` | 1684 (100%) | 'S' |
| `pode_cartacobranca` | 1684 (100%) | 'S' |
| `tabela_preco` | 1684 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1684 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1684 (100%) | '(  )    -    ' |
| `numero` | 1683 (100%) | 'SN' · 'S N' · '78' |
| `razao_social` | 1682 (100%) | 'CONSUMIDOR PADRAO' · 'ROSE' · 'ALDEIR MOREIRA PAIVA' |
| `obs` | 1682 (100%) | 'FONE: \nCEL: \nFAX: \nFUNCAO: \nOBS: \nOBS-2: \nOBS-3: [SOM · 'FONE: \nCEL: \nFAX: \nFUNCAO: VENDEDORA\nOBS: \nOBS-2: \nOB · 'FONE: \nCEL: \nFAX: \nFUNCAO: AGRICULTOR\nOBS: \nOBS-2: \nO |
| `numero_cartao` | 1682 (100%) | '000003' · '000004' · '000005' |
| `avalista_cpf` | 1681 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1681 (100%) | '(  )    -    ' |
| `endereco` | 1616 (96%) | 'BR 421 KM 150' · 'LH 04 KM 31 P. A LAGOA AZUL' · 'BR421 KM150 LHC03 CAMPO NOVO' |
| `cep` | 1606 (95%) | '76880000' · '76887000' · '76857970' |
| `nascimento_adi` | 1598 (95%) | '2010-10-10' · '1983-02-14' · '1986-08-13' |
| `bairro` | 1581 (94%) | '3 COQUEIROS' · 'ZONA RURAL' · 'TRES COQUEIROS' |
| `cpf_cnpj` | 1576 (94%) | '00000000000' · '70407266291' · '00234993200' |
| `ativo` | 1484 (88%) | '1' |
| `sexo_adi` | 1015 (60%) | ' ' · 'Feminino' · 'Masculino' |
| `referencia` | 686 (41%) | '3 COQUEIROS' · 'ZONA RURAL' · 'FAZENDA EDU PARAISO' |
| `rg` | 626 (37%) | '758316' · '924245' · '1333044' |
| `pai_adi` | 363 (22%) | 'CILAS ALCANTARA PONTES' · 'ALDIR MOREIRA PAIVA' · 'ALAN NUNES RODRIGUES' |
| `mae_adi` | 363 (22%) | 'DEUSA DE SUSA PONTES' · 'IRACEMA MOREIRA PAIVA' · 'JANETE LIMA BALZ' |
| `limite_credito` | 283 (17%) | 300.000 · 1000.000 · 500.000 |
| `orgao` | 149 (9%) | 'SSP/RO' · 'RO' · 'ssr' |
| `ie` | 120 (7%) | '00000003866173' · '00000003078116' · '00000004126696' |
| `email_adi` | 25 (1%) | 'casarural03coqueiros@gmail.com' · 'gabrielle.balz123@gmail.com' · 'gmgl2008@hotmail.com' |
| `conjuje` | 16 (1%) | 'DAIANE CASTILHO PEREIRA' · 'VALTAIR DOS SANTOS' · 'VOLMIR LUIZ MILIORANSA' |
| `estcivil_adi` | 5 (0%) | ' ' |
| `datahora_alteracao` | 5 (0%) | '2023-07-06 09:38:33' · '2023-12-21 17:09:59' · '2023-12-21 17:09:56' |
| `empresa` | 2 (0%) | 'ESCOLA 07 DE SETEMBRO' · 'FAZ  TRES CACHOEIRA' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`
 _(+28)_

### `cest` — 1.187 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1187 (100%) | 1 · 2 · 3 |
| `cest` | 1187 (100%) | '0000000' · '0100700' · '0101300' |
| `ncm` | 1187 (100%) | '00000000' · '40169300' · '65061000' |
| `descricao` | 1186 (100%) | 'PADRAO' · 'Juntas, gaxetas e outros elementos com funaao semelhante de · 'Capacetes e artefatos de uso semelhante, de proteaao, para  |

### `subcategoria` — 643 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 643 (100%) | 1 · 2 · 3 |
| `id_categoria` | 643 (100%) | 1 |
| `nome` | 643 (100%) | 'PADRAO' · 'ADUBO 20-5-20' · '00' |
| `datahora_alteracao` | 643 (100%) | '2023-07-06 09:38:33' · '2023-12-21 16:50:02' |
| `ativo` | 643 (100%) | 1 |

### `fabricante` — 511 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 511 (100%) | 1 · 2 · 3 |
| `nome` | 511 (100%) | 'PADRAO' · '00' · '3M' |
| `datahora_alteracao` | 511 (100%) | '2023-07-06 09:38:33' · '2023-12-21 16:50:23' |
| `ativo` | 511 (100%) | '1' |

### `categoria` — 228 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 228 (100%) | 1 · 2 · 3 |
| `nome` | 228 (100%) | 'PADRAO' · 'ABRACADEIRAS' · 'ACESSORIOS P/ INTALACAO E' |
| `pode_gourmet` | 228 (100%) | 'SIM' |
| `datahora_alteracao` | 228 (100%) | '2023-07-06 09:38:33' · '2023-12-21 16:49:50' |
| `ativo` | 228 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fornecedor` — 188 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 188 (100%) | 1 · 2 · 3 |
| `id_empresa` | 188 (100%) | 1 |
| `id_estado` | 188 (100%) | 14 · 22 · 26 |
| `id_cidade` | 188 (100%) | 184 · 52 · 14 |
| `tipo` | 188 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 188 (100%) | 'SEL' · 'Outros' |
| `nome` | 188 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COOPERATIVA DE CREDITO DA AMAZONIA - SICOOB AMAZONIA' |
| `fone` | 188 (100%) | '(  )     -   ' |
| `fax` | 188 (100%) | '(  )     -   ' |
| `ativo` | 188 (100%) | '1' |
| `obs` | 186 (99%) | 'FONE: \nCEL: \nFAX: ' · 'FONE: 69935212801\nCEL: \nFAX: ' · 'FONE: 47936430625\nCEL: \nFAX: ' |
| `cnpj_cpf` | 181 (96%) | '00.000.000/0000-00' · '05.203.605/0026-51' · '03.171.199/0001-09' |
| `razao_social` | 178 (95%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COOPERATIVA DE CREDITO DA AMAZÃNIA - SICOOB AMAZÃNIA' |
| `endereco` | 157 (84%) | 'ROD 421 KM 150 QUADRA 12' · 'RUA COSTA MARQUES' · 'RUA CRUZEIRO DO SUL' |
| `cep` | 152 (81%) | '76887000' · '76970000' · '76913130' |
| `bairro` | 151 (80%) | 'SEM BAIRRO' · 'ZONA URBANA' · 'ALVORADA' |
| `numero` | 151 (80%) | 'S N' · '1076' · '2278' |
| `ie` | 90 (48%) | '00000000908380' · '00000001375547' · '1130137' |
| `email_site` | 9 (5%) | 'parceirao.cd@gmail.com' · 'atendimento@ciclocairu.com.br' · 'nfe@centralpecagro.com.br' |

_Sempre vazias:_ `id_planocontas`

### `pagar` — 83 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 83 (100%) | 1 · 2 · 3 |
| `id_usuario` | 83 (100%) | 1 |
| `id_empresa` | 83 (100%) | 1 |
| `id_pagamento` | 83 (100%) | 46 |
| `id_planocontas` | 83 (100%) | 108 |
| `id_fornecedor` | 83 (100%) | 152 · 4 · 150 |
| `id_contamovimento` | 83 (100%) | 1 |
| `tipo` | 83 (100%) | 'FP' |
| `status` | 83 (100%) | 'CA' |
| `documento` | 83 (100%) | '00' |
| `lancamento` | 83 (100%) | '2023-04-18' · '2023-05-09' · '2023-05-10' |
| `emissao` | 83 (100%) | '2023-04-18 17:00:49' · '2023-05-09 17:00:49' · '2023-05-10 17:00:49' |
| `vencimento` | 83 (100%) | '2023-09-15' · '2023-08-29' · '2023-09-26' |
| `parcela` | 83 (100%) | '1/1' |
| `valor_original` | 83 (100%) | 22110.000 · 1180.000 · 2348.340 |
| `valor` | 83 (100%) | 22110.000 · 1180.000 · 2348.340 |
| `historico` | 83 (100%) | 'MIGRAÃÃO: 2023-12-21' |
| `valor_arec` | 83 (100%) | 22110.000 · 1180.000 · 2348.340 |
| `obs` | 83 (100%) | 'FORNECEDOR: CASAL COMERCIO E SERVIÃOS LTDA LJ 73\nOBS: Ref · 'FORNECEDOR: HYPOLYTI DISTRIBUIDOR DE PROD. AGROP. LTDA\nOBS |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 45 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45 (100%) | 1 · 2 · 3 |
| `descricao` | 45 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 45 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 45 (100%) | '2023-07-06 09:38:33' · '2023-12-21 16:51:37' |
| `ativo` | 45 (100%) | '1' |
| `nome` | 21 (47%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 300  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'RO' |
| `id_estado` | 4 (100%) | 14 · 22 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 19 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' |
| `cofins_saida` | 4 (100%) | '07' |
| `datahora_alteracao` | 4 (100%) | '2023-07-06 09:38:33' · '2023-12-21 17:05:47' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '82' · '28' · '85' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (25%) | '53' |
| `ipi_codigo_enquadramento` | 1 (25%) | '999' |
| `icms_saida_aliquota` | 1 (25%) | 17.500 |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

