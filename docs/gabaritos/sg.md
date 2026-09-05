# Gabarito — SG

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sg` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SG` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.356 |
| `produto` | 6.265 |
| `ajusteestoque` | 6.163 |
| `estoque` | 6.163 |
| `estoquesaldo` | 6.163 |
| `cest` | 1.250 |
| `receber` | 632 |
| `cliente` | 217 |
| `unidade` | 36 |
| `fornecedor` | 13 |
| `fabricante` | 9 |
| `categoria` | 5 |
| `grupotributacao` | 2 |
| `pagar` | 2 |
| **TOTAL** | **37.276** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.356 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10356 (100%) | 1 · 2 · 3 |
| `codigo` | 10356 (100%) | '00000000' · '27101932' · '30061010' |
| `ativo` | 10356 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 14.020 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 17.080 · 16.020 |
| `aliquota_estadual` | 10336 (100%) | 18.000 · 25.000 · 7.000 |
| `descricao` | 10261 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '11' · '05' · '01' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 6.265 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6265 (100%) | 2 · 3 · 4 |
| `nome` | 6265 (100%) | 'CABO TAMPA TRAS MITSUBISH L200' · 'CABO TAMPA TRAS TOYOTA HILUX' · 'CABO TAMPA TRAS NISSAN FRONTIER' |
| `id_grupotributacao` | 6265 (100%) | 2 |
| `id_categoria` | 6265 (100%) | 2 · 1 · 3 |
| `id_cfop` | 6265 (100%) | 289 |
| `id_cst` | 6265 (100%) | 14 |
| `id_ncm` | 6265 (100%) | 76 · 47 · 24 |
| `id_cest` | 6265 (100%) | 1 |
| `id_fabricante` | 6265 (100%) | 2 · 3 · 1 |
| `id_fornecedor` | 6265 (100%) | 1 · 17 |
| `id_unidade` | 6265 (100%) | 16 · 1 · 4 |
| `id_subcategoria` | 6265 (100%) | 1 |
| `id_empresa` | 6265 (100%) | 1 |
| `pode_desconto` | 6265 (100%) | 'S' |
| `pode_fracionado` | 6265 (100%) | 'N' · 'S' |
| `pode_balanca` | 6265 (100%) | 'N' · 'S' |
| `pode_lote` | 6265 (100%) | 'N' |
| `pode_comissao` | 6265 (100%) | 'N' |
| `pode_lerpeso` | 6265 (100%) | 'N' |
| `pode_atualizarncm` | 6265 (100%) | 'N' |
| `datahora_cadastro` | 6265 (100%) | '2016-10-03 15:38:47' · '2016-10-03 17:02:57' · '2016-10-03 17:31:30' |
| `datahora_alteracao` | 6265 (100%) | '2022-05-31 17:13:57' · '2022-05-31 17:24:25' · '2022-05-31 17:23:36' |
| `preco_compra` | 6265 (100%) | 17.120 · 20.400 · 20.720 |
| `valor_compra` | 6265 (100%) | 17.120 · 20.400 · 20.720 |
| `preco_custo` | 6265 (100%) | 17.120 · 20.400 · 20.720 |
| `preco_venda` | 6265 (100%) | 35.000 · 28.000 · 25.000 |
| `qtd_embalagem` | 6265 (100%) | 1.000 |
| `tipo_produto` | 6265 (100%) | 'PRODUTO' |
| `ativo` | 6265 (100%) | '1' |
| `rms_med` | 6265 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 6265 (100%) | 'S' |
| `trib_pissaida` | 6265 (100%) | '99' |
| `trib_cofinssaida` | 6265 (100%) | '99' |
| `trib_genero` | 6265 (100%) | '87' · '85' · '63' |
| `margem_lucro` | 6248 (100%) | 104.440 · 71.570 · 68.920 |
| `estoque_max` | 6189 (99%) | 2.000 · 3.000 · 1.000 |
| `estoque` | 6163 (98%) | 7.000 · 11.000 · 6.000 |
| `referencia` | 6056 (97%) | 'U18091' · 'U60206' · 'U18164' |
| `codigo_barras` | 3737 (60%) | '7895272180917' · '7895272602068' · '7895272181648' |
| `estoque_minimo` | 1901 (30%) | 2.000 · 1.000 · 4.000 |
| `descricao` | 1883 (30%) | 'L200 96 A 02 - TRITON 08/' · 'LE/LD 05/' · '07/' |
| `codigo` | 29 (0%) | '08162410000104061251' · '03175770000105233275' · '06345080000108041224' |
| `tipo_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `trib_ipisaida` | 3 (0%) | '  ' |
| `preco_venda2` | 1 (0%) | 5.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `observacoes`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+23)_

### `ajusteestoque` — 6.163 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6163 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6163 (100%) | 1 |
| `id_localestoque` | 6163 (100%) | 1 |
| `id_produto` | 6163 (100%) | 2 · 3 · 4 |
| `id_usuario` | 6163 (100%) | 1 |
| `estoque_desejado` | 6163 (100%) | 7.000 · 11.000 · 6.000 |
| `diferenca` | 6163 (100%) | 7.000 · 11.000 · 6.000 |
| `data_hora` | 6163 (100%) | '2022-05-31 23:59:59' |
| `status` | 6163 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 6.163 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6163 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6163 (100%) | 1 |
| `id_localestoque` | 6163 (100%) | 1 |
| `id_controle` | 6163 (100%) | 1 · 2 · 3 |
| `id_produto` | 6163 (100%) | 2 · 3 · 4 |
| `quantidade` | 6163 (100%) | 7.000 · 11.000 · 6.000 |
| `data_hora` | 6163 (100%) | '2022-05-31 23:59:59' |
| `operacao` | 6163 (100%) | 'E' |
| `tipo` | 6163 (100%) | 'AE' |
| `descricao_tipo` | 6163 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 6163 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 6.163 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6163 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6163 (100%) | 1 |
| `id_produto` | 6163 (100%) | 2 · 3 · 4 |
| `id_localestoque` | 6163 (100%) | 1 |
| `quantidade` | 6163 (100%) | 7.000 · 11.000 · 6.000 |
| `datahora_alteracao` | 6163 (100%) | '2022-05-31 17:19:20' |

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `receber` — 632 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 632 (100%) | 1 · 2 · 3 |
| `id_empresa` | 632 (100%) | 1 |
| `id_cliente` | 632 (100%) | 33 · 53 · 65 |
| `id_usuario` | 632 (100%) | 1 |
| `id_cobrador` | 632 (100%) | 1 |
| `id_vendedor` | 632 (100%) | 1 |
| `id_operador` | 632 (100%) | 1 |
| `id_pagamento` | 632 (100%) | 6 |
| `id_planocontas` | 632 (100%) | 29 |
| `id_contamovimento` | 632 (100%) | 1 |
| `id_convenio` | 632 (100%) | 1 |
| `tipo` | 632 (100%) | 'FD' |
| `status` | 632 (100%) | 'CA' |
| `documento` | 632 (100%) | '00' |
| `n_documento` | 632 (100%) | '000051' · '000052' · '000107' |
| `lancamento` | 632 (100%) | '2018-01-11' · '2018-09-29' · '2018-10-03' |
| `emissao` | 632 (100%) | '2018-01-11 13:57:05' · '2018-01-11 13:58:54' · '2018-09-29 09:43:59' |
| `vencimento` | 632 (100%) | '2018-02-10' · '2018-10-29' · '2018-11-02' |
| `parcela` | 632 (100%) | '1/1' |
| `valor_original` | 632 (100%) | 110.000 · 88.000 · 10.000 |
| `obs` | 632 (100%) | 'MIGRACAO SG: 2022-05-13 09:00:48' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cliente` — 217 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 217 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 217 (100%) | '9' |
| `nome` | 217 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'SILVA E GEBELUCA LTDA - ME' |
| `ativo` | 217 (100%) | '1' |
| `tipo` | 217 (100%) | 'F' · 'J' |
| `id_pais` | 217 (100%) | 34 |
| `id_estado` | 217 (100%) | 22 · 17 · 26 |
| `id_cidade` | 217 (100%) | 51 · 4135 · 4133 |
| `id_estado2` | 217 (100%) | 22 · 17 · 26 |
| `id_cidade2` | 217 (100%) | 51 · 4135 · 4133 |
| `id_empresa` | 217 (100%) | 1 |
| `data_cadastro` | 217 (100%) | '2019-09-25' · '2017-01-05' · '2017-01-18' |
| `pode_aprazo` | 217 (100%) | 'S' |
| `pode_cartacobranca` | 217 (100%) | 'S' |
| `tabela_preco` | 217 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 217 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 217 (100%) | '(  )    -    ' |
| `obs` | 215 (99%) | 'FONE: (042)3227-9898 \nCELULAR: \nFAX: \n\nMIGRACAO SG: 202 · 'FONE: (042)3226-9067\nCELULAR: \nFAX: \n\nMIGRACAO SG: 2022 · 'FONE: (042)3227-3000 \nCELULAR: \nFAX: \n\nMIGRACAO SG: 202 |
| `numero` | 214 (99%) | '230' · '3103' · '12' |
| `avalista_cpf` | 211 (97%) | '   .   .   -  ' |
| `avalista_fone` | 211 (97%) | '(  )    -    ' |
| `cpf_cnpj` | 156 (72%) | '00000000000' · '18385417000185' · '01507624000162' |
| `endereco` | 154 (71%) | 'R PREFEITO CAMPOS MELLO' · 'R JOAO CECY FILHO' · 'RUA HANS MOL' |
| `bairro` | 154 (71%) | 'NOVA RUSSIA' · 'UVARANAS' · 'BOA VISTA' |
| `cep` | 148 (68%) | '84070420' · '84020020' · '84125400' |
| `razao_social` | 143 (66%) | 'SILVA E GEBELUCA LTDA - ME' · 'ECOBOMBAS COM. E INST. DE BOMBAS DE COMBUSTIVEIS LTDA - ME' · 'TRATORMIX MAQUINAS AGRICOLAS S/A' |
| `ie` | 130 (60%) | '9063467704' · '9042704668' · '90522940 00' |
| `email_adi` | 42 (19%) | 'petersonemaciel@hotmail.com' · 'ecobombasexml@hotmail.com' · 'pecas-felipe@tratorsul-ls.com.br' |
| `referencia` | 10 (5%) | 'FUNDOS;' · 'JARDIM CARVALHO' · 'VILAESTRELA' |
| `sexo_adi` | 8 (4%) | ' ' |
| `estcivil_adi` | 8 (4%) | ' ' |
| `datahora_alteracao` | 8 (4%) | '2022-04-20 10:31:31' · '2022-05-31 17:21:12' · '2022-05-31 17:21:23' |
| `rg` | 3 (1%) | '32138357' · '4870231' · '1.044.376 8' |
| `nascimento_adi` | 3 (1%) | '1963-08-16' · '1971-01-17' · '1956-10-13' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+35)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2022-04-20 10:31:31' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 13 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13 (100%) | 1 · 2 · 4 |
| `id_empresa` | 13 (100%) | 1 |
| `id_estado` | 13 (100%) | 14 · 24 · 17 |
| `id_cidade` | 13 (100%) | 184 · 3871 · 4287 |
| `tipo` | 13 (100%) | 'J' |
| `tipo_fornecedor` | 13 (100%) | 'SEL' · 'Outros' |
| `nome` | 13 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AUTOMOTIVE - SP' |
| `razao_social` | 13 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'UNIVERSAL AUTOMOTIVE SYSTEMS S/A' |
| `cnpj_cpf` | 13 (100%) | '00.000.000/0000-00' · '07.395.207/0001-51' · '45.987.005/0218-61' |
| `bairro` | 13 (100%) | 'SEM BAIRRO' · 'JD PLATINA' · 'BOQUEIRAO' |
| `fone` | 13 (100%) | '(  )    -    ' |
| `fax` | 13 (100%) | '(  )    -    ' |
| `ativo` | 13 (100%) | '1' |
| `ie` | 11 (85%) | '492567256115' · '9029376090' · '9044157311' |
| `endereco` | 11 (85%) | 'VIA ANHANGUERA' · 'R CADETE RENO GUIDO JUNIOR,55' · 'ROD BR 376 - KM 131' |
| `numero` | 11 (85%) | 'S N' · '55' · '11387' |
| `cep` | 11 (85%) | '06278000' · '81650150' · '87070610' |
| `obs` | 11 (85%) | 'FONE: \nCELULAR: \nSAC: \n\nMIGRACAO SG: 2022-05-31 17:04:4 · 'FONE: 44302833634433552300\nCELULAR: \nSAC: \n\nMIGRACAO SG |
| `email_site` | 2 (15%) | 'energia@grupoenergia.eng.br' · 'd.portugal@uol.com.br' |

_Sempre vazias:_ `id_planocontas`

### `fabricante` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'PADRAO' · 'UNIVERSAL ' · 'AUTO QUALITY' |
| `datahora_alteracao` | 9 (100%) | '2022-04-20 10:31:31' · '2016-10-03 15:44:38' · '2016-10-05 09:24:43' |
| `ativo` | 9 (100%) | '1' |

### `categoria` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'PADRAO' · 'CABO' · 'MACANETA' |
| `datahora_alteracao` | 5 (100%) | '2022-04-20 10:31:31' · '2022-05-31 17:05:44' |
| `ativo` | 5 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99' |
| `uf` | 2 (100%) | 'PA' · 'PR' |
| `id_estado` | 2 (100%) | 14 · 17 |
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

_Sempre vazias:_ `origem`, `genero`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_observacao_fiscal`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `pagar` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_usuario` | 2 (100%) | 1 |
| `id_empresa` | 2 (100%) | 1 |
| `id_pagamento` | 2 (100%) | 46 |
| `id_planocontas` | 2 (100%) | 108 |
| `id_fornecedor` | 2 (100%) | 5 |
| `id_contamovimento` | 2 (100%) | 1 |
| `tipo` | 2 (100%) | 'FP' |
| `status` | 2 (100%) | 'CA' |
| `documento` | 2 (100%) | '00' |
| `numero_nf` | 2 (100%) | '0000000001' · '0000000002' |
| `lancamento` | 2 (100%) | '2016-12-06' |
| `emissao` | 2 (100%) | '2016-12-06 14:40:30' |
| `vencimento` | 2 (100%) | '2017-01-02' · '2017-01-30' |
| `parcela` | 2 (100%) | '1/2' · '2/2' |
| `valor_original` | 2 (100%) | 804.170 |
| `valor` | 2 (100%) | 804.170 |
| `historico` | 2 (100%) | 'LanÃ§amento ref. a Compra: 2' |
| `obs` | 2 (100%) | 'MIGRACAO SG: 2022-05-13 09:01:32' |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

