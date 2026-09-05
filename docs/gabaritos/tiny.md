# Gabarito — TINY

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `tiny` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\TINY` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.486 |
| `produto` | 3.778 |
| `cest` | 1.216 |
| `ajusteestoque` | 794 |
| `estoque` | 794 |
| `estoquesaldo` | 794 |
| `cliente` | 405 |
| `receber` | 256 |
| `fornecedor` | 239 |
| `pagar` | 123 |
| `fabricante` | 100 |
| `unidade` | 57 |
| `categoria` | 53 |
| `grupotributacao` | 8 |
| **TOTAL** | **19.103** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.486 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10486 (100%) | 1 · 2 · 3 |
| `codigo` | 10486 (100%) | '00000000' · '16023220' · '22083090' |
| `ativo` | 10486 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 17.000 · 30.000 · 1.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 25.030 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 24.530 · 36.820 |
| `descricao` | 10087 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 3.778 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3778 (100%) | 100000 · 100001 · 100002 |
| `nome` | 3778 (100%) | 'ABRACADEIRA NYLON 100 UND 230 X 12.4 MM - PRETO' · 'COLARINHO FLEXIVEL DESCARGA PARA EXAUSTOR TIPO CARRETEL, FA · 'FITA 1 X 1/8 COM 30,5 METROS NAO AMIANTO FAB: TEADIT FITA 1 |
| `descricao` | 3778 (100%) | 'ABRACADEIRA NYLON 100 UND 230 X 12.4 MM - PRETO' · 'COLARINHO FLEXIVEL DESCARGA PARA EXAUSTOR TIPO CARRETEL, FA · 'FITA 1 X 1/8 COM 30,5 METROS NAO AMIANTO FAB: TEADIT FITA 1 |
| `id_grupotributacao` | 3778 (100%) | 2 · 7 · 3 |
| `id_categoria` | 3778 (100%) | 1 · 36 · 15 |
| `id_cfop` | 3778 (100%) | 289 |
| `id_cst` | 3778 (100%) | 1 |
| `id_ncm` | 3778 (100%) | 1 · 89 · 202 |
| `id_cest` | 3778 (100%) | 1 · 33 · 41 |
| `id_fabricante` | 3778 (100%) | 1 · 32 · 18 |
| `id_fornecedor` | 3778 (100%) | 1 · 11 · 46 |
| `id_unidade` | 3778 (100%) | 16 · 48 · 51 |
| `id_subcategoria` | 3778 (100%) | 1 |
| `id_empresa` | 3778 (100%) | 1 |
| `pode_desconto` | 3778 (100%) | 'S' |
| `pode_fracionado` | 3778 (100%) | 'N' |
| `pode_balanca` | 3778 (100%) | 'N' |
| `pode_lote` | 3778 (100%) | 'N' |
| `pode_comissao` | 3778 (100%) | 'S' |
| `pode_lerpeso` | 3778 (100%) | 'N' |
| `pode_atualizarncm` | 3778 (100%) | 'S' |
| `datahora_cadastro` | 3778 (100%) | '2023-01-10 17:37:07' |
| `datahora_alteracao` | 3778 (100%) | '2023-01-10 17:37:08' |
| `qtd_embalagem` | 3778 (100%) | 1.000 |
| `tipo_produto` | 3778 (100%) | 'PRODUTO' |
| `observacoes` | 3778 (100%) | '\nPRODUTO DE MIGRACAO: 2023-01-10 17:37:26' |
| `rms_med` | 3778 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 3778 (100%) | 'S' |
| `trib_pissaida` | 3778 (100%) | '99' |
| `trib_cofinssaida` | 3778 (100%) | '99' |
| `trib_genero` | 3778 (100%) | '00' · '39' · '73' |
| `ativo` | 3769 (100%) | '1' |
| `preco_venda` | 3465 (92%) | 235.430 · 3499.900 · 128.900 |
| `codigo` | 2973 (79%) | '192000703' · '191100267' · '191100243' |
| `preco_compra` | 2242 (59%) | 123.910 · 7.080 · 9.190 |
| `valor_compra` | 2242 (59%) | 123.910 · 7.080 · 9.190 |
| `preco_custo` | 2242 (59%) | 123.910 · 7.080 · 9.190 |
| `margem_lucro` | 2167 (57%) | 90.000 · 70.060 · 69.970 |
| `estoque` | 794 (21%) | 5.000 · 20.000 · 50.000 |
| `referencia` | 780 (21%) | 'SPF01429' · 'F7015NYNA100' · 'F7018NYNA100' |
| `codigo_barras` | 358 (9%) | '7898150981408' · '7899323420304' · '7898150981422' |
| `origem_produto` | 197 (5%) | '5' · '1' · '4' |
| `local` | 160 (4%) | 'P3-A3' · 'P1-C1' · 'P1-C2' |
| `peso_liquido` | 154 (4%) | 5.720 · 5.890 · 6.040 |
| `estoque_max` | 129 (3%) | 120.000 · 10.000 · 7.000 |
| `estoque_minimo` | 128 (3%) | 50.000 · 2.000 · 20.000 |
| `preco_venda2` | 63 (2%) | 119.900 · 18.000 · 6290.000 |
| `peso_bruto` | 49 (1%) | 2.860 · 3.020 · 3.150 |
| `margem_lucro2` | 26 (1%) | 61.220 · 60.000 · 85.390 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`
 _(+24)_

### `cest` — 1.216 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1216 (100%) | 1 · 2 · 3 |
| `cest` | 1216 (100%) | '0000000' · '0101000' · '0103000' |
| `ncm` | 1216 (100%) | '00000000' · '59039000' · '84099' |
| `descricao` | 1216 (100%) | 'PADRAO' · 'Tecidos impregnados, revestidos, recobertos ou estratificad · 'Partes reconhecaveis como exclusiva ou principalmente desti |

### `ajusteestoque` — 794 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 794 (100%) | 1 · 2 · 3 |
| `id_empresa` | 794 (100%) | 1 |
| `id_localestoque` | 794 (100%) | 1 |
| `id_produto` | 794 (100%) | 100000 · 100011 · 100012 |
| `id_usuario` | 794 (100%) | 1 |
| `estoque_desejado` | 794 (100%) | 5.000 · 20.000 · 50.000 |
| `diferenca` | 794 (100%) | 5.000 · 20.000 · 50.000 |
| `data_hora` | 794 (100%) | '2023-01-10 17:37:35' |
| `obs` | 794 (100%) | 'MIGRACAO' |
| `status` | 794 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 794 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 794 (100%) | 1 · 2 · 3 |
| `id_empresa` | 794 (100%) | 1 |
| `id_localestoque` | 794 (100%) | 1 |
| `id_controle` | 794 (100%) | 1 · 2 · 3 |
| `id_produto` | 794 (100%) | 100000 · 100011 · 100012 |
| `quantidade` | 794 (100%) | 5.000 · 20.000 · 50.000 |
| `data_hora` | 794 (100%) | '2023-01-10 17:37:35' |
| `operacao` | 794 (100%) | 'E' |
| `tipo` | 794 (100%) | 'AE' |
| `descricao_tipo` | 794 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 794 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 794 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 794 (100%) | 1 · 2 · 3 |
| `id_empresa` | 794 (100%) | 1 |
| `id_produto` | 794 (100%) | 100000 · 100011 · 100012 |
| `id_localestoque` | 794 (100%) | 1 |
| `quantidade` | 794 (100%) | 5.000 · 20.000 · 50.000 |
| `datahora_alteracao` | 794 (100%) | '2023-01-10 17:37:35' |

### `cliente` — 405 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 405 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 405 (100%) | '9' |
| `nome` | 405 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ROBERT BOSCH LIMITADA' |
| `ativo` | 405 (100%) | '1' |
| `tipo` | 405 (100%) | 'F' · 'J' |
| `id_pais` | 405 (100%) | 34 |
| `id_estado` | 405 (100%) | 22 · 17 · 10 |
| `id_cidade` | 405 (100%) | 51 · 4282 · 466 |
| `id_estado2` | 405 (100%) | 22 · 17 · 10 |
| `id_cidade2` | 405 (100%) | 51 · 4282 · 466 |
| `id_empresa` | 405 (100%) | 1 |
| `data_cadastro` | 405 (100%) | '2019-09-25' · '2023-01-10' |
| `pode_aprazo` | 405 (100%) | 'S' |
| `pode_cartacobranca` | 405 (100%) | 'S' |
| `tabela_preco` | 405 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 405 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 405 (100%) | '(  )    -    ' |
| `numero` | 403 (100%) | '1500' · '1' · '94' |
| `obs` | 403 (100%) | 'Obs: \nFONE: (47) 3802-2960\nFAX: \nCEL: \nMIGRACAO TINY: 2 · 'Obs: ALVARO\nFONE: \nFAX: \nCEL: \nMIGRACAO TINY: 2023-01-1 · 'Obs: \nFONE: (91) 3279-3588\nFAX: \nCEL: \nMIGRACAO TINY: 2 |
| `avalista_cpf` | 402 (99%) | '   .   .   -  ' |
| `avalista_fone` | 402 (99%) | '(  )    -    ' |
| `cpf_cnpj` | 315 (78%) | '00000000000' · '45990181003285' · '16328205000645' |
| `endereco` | 309 (76%) | 'ROD REGIS BITTENCOURT, BR 116' · 'RUA DOIS' · 'RODOVIATRANSCOQUEIRO' |
| `razao_social` | 304 (75%) | 'ROBERT BOSCH LIMITADA' · 'GPS PREDIAL SISTEMAS DE SEGURANCA LTDA' · 'CONSAN ENGENHARIA LTDA' |
| `bairro` | 300 (74%) | 'CAMPO FUNDO' · 'PLANALTO VINHAIS I' · 'UNA' |
| `cep` | 295 (73%) | '83430000' · '65074850' · '66652000' |
| `ie` | 276 (68%) | '9072640680' · 'ISENTO' · '151460060' |
| `apelido_Adi` | 156 (39%) | 'BOSCH' · 'GPS' · 'CONSAN' |
| `telefone` | 141 (35%) | '(47)3802-2960' · '(91)3279-3588' · '(51)3357-0000' |
| `referencia` | 93 (23%) | 'KM1.5ARMZ3' · 'SALA 02' · 'GALPAO1 2 8 E 9' |
| `email_adi` | 9 (2%) | 'weliton.andrade@fidens.com.nr' · 'compras@alx.com.br' · 'blingcollect@gmail.com' |
| `sexo_adi` | 5 (1%) | ' ' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `datahora_alteracao` | 5 (1%) | '2022-04-20 10:31:31' · '2023-01-10 17:41:55' · '2023-01-10 17:41:49' |
| `fax` | 4 (1%) | '(51)3357-0000' · '(16)3266-9500' · '(93)9933-3387' |
| `tel_comercial` | 3 (1%) | '(93)9143-4584' · '(93)9115-0949' · '(93)9185-8006' |
| `rg` | 2 (0%) | '6939048' · '6042478' |

_Sempre vazias:_ `im`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `receber` — 256 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 256 (100%) | 1 · 2 · 3 |
| `id_empresa` | 256 (100%) | 1 |
| `id_cliente` | 256 (100%) | 107 · 139 · 345 |
| `id_usuario` | 256 (100%) | 1 |
| `id_cobrador` | 256 (100%) | 1 |
| `id_vendedor` | 256 (100%) | 1 |
| `id_operador` | 256 (100%) | 1 |
| `id_pagamento` | 256 (100%) | 6 |
| `id_planocontas` | 256 (100%) | 29 |
| `id_contamovimento` | 256 (100%) | 1 |
| `id_convenio` | 256 (100%) | 1 |
| `tipo` | 256 (100%) | 'FD' |
| `status` | 256 (100%) | 'CA' |
| `documento` | 256 (100%) | '00' |
| `n_documento` | 256 (100%) | '000000665' · '000000667' · '000000720' |
| `lancamento` | 256 (100%) | '2022-01-21' · '2022-02-03' · '2022-02-09' |
| `emissao` | 256 (100%) | '2022-01-21 17:20:19' · '2022-02-03 17:20:19' · '2022-02-09 17:20:19' |
| `vencimento` | 256 (100%) | '2022-02-18' · '2022-02-20' · '2022-03-05' |
| `parcela` | 256 (100%) | '1/1' |
| `valor_original` | 256 (100%) | 537.800 · 523.830 · 586.600 |
| `historico` | 256 (100%) | 'MIGRACAO TINY: 2023-01-10 17:20:19' |
| `obs` | 256 (100%) | 'Cliente: ESTALEIRO GAMBOA \nHistorico: Ref. ao pedido de ve |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 239 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 239 (100%) | 1 · 2 · 3 |
| `id_empresa` | 239 (100%) | 1 |
| `id_estado` | 239 (100%) | 14 · 17 · 24 |
| `id_cidade` | 239 (100%) | 184 · 4282 · 3820 |
| `tipo` | 239 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 239 (100%) | 'SEL' · 'Outros' |
| `nome` | 239 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ROBERT BOSCH LIMITADA' |
| `fone` | 239 (100%) | '(  )    -    ' · '(47)3802-2960' · '(51)3357-0000' |
| `fax` | 239 (100%) | '(  )    -    ' · '(51)3357-0000' · '(16)3266-9500' |
| `ativo` | 239 (100%) | '1' |
| `obs` | 237 (99%) | 'FONE: (47) 3802-2960\nFAX: \nCEL: \nMIGRACAO TINY: 2023-01- · 'FONE: (51) 3357-0000\nFAX: (51) 3357-0000\nCEL: \nMIGRACAO  · 'FONE: \nFAX: \nCEL: \nMIGRACAO TINY: 2023-01-10 17:29:48' |
| `cnpj_cpf` | 199 (83%) | '00.000.000/0000-00' · '45.990.181/0032-85' · '03.102.205/0004-19' |
| `razao_social` | 197 (82%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ROBERT BOSCH LIMITADA' |
| `endereco` | 194 (81%) | 'ROD REGIS BITTENCOURT, BR 116' · 'AV DOM PEDRO I' · 'AVENIDA PRESTES MAIA' |
| `bairro` | 187 (78%) | 'SEM BAIRRO' · 'CAMPO FUNDO' · 'JARDIM BARONESA' |
| `numero` | 184 (77%) | '1500' · '6201' · '365' |
| `cep` | 180 (75%) | '83430000' · '12091000' · '09930270' |
| `ie` | 179 (75%) | '9072640680' · '688507389110' · '286022375113' |
| `email_site` | 6 (3%) | 'blingcollect@gmail.com' · 'http://www.plastcor.com.br' · 'wbertolo@wbertolo.com.br' |

_Sempre vazias:_ `id_planocontas`

### `pagar` — 123 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 123 (100%) | 1 · 2 · 3 |
| `id_usuario` | 123 (100%) | 1 |
| `id_empresa` | 123 (100%) | 1 |
| `id_pagamento` | 123 (100%) | 46 |
| `id_planocontas` | 123 (100%) | 108 |
| `id_fornecedor` | 123 (100%) | 45 · 24 · 64 |
| `id_contamovimento` | 123 (100%) | 1 |
| `tipo` | 123 (100%) | 'FP' |
| `status` | 123 (100%) | 'CA' |
| `documento` | 123 (100%) | '00' |
| `lancamento` | 123 (100%) | '2022-02-12' · '2022-02-13' · '2022-04-01' |
| `emissao` | 123 (100%) | '2022-02-12 17:35:08' · '2022-02-13 17:35:08' · '2022-04-01 17:35:08' |
| `vencimento` | 123 (100%) | '2023-01-12' · '2023-01-13' · '2022-10-30' |
| `parcela` | 123 (100%) | '1/1' |
| `valor_original` | 123 (100%) | 110.000 · 269.650 · 30000.000 |
| `valor` | 123 (100%) | 110.000 · 269.650 · 30000.000 |
| `historico` | 123 (100%) | 'MIGRACAO TINY: 2023-01-10 17:35:08' |
| `obs` | 93 (76%) | 'PARCELAMENTO DO SIMPLES NACIONAL ' · 'INTERNET LOJA JRT' · '00190.00009 03373.384134 50437.667178 4 00000000023716' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fabricante` — 100 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 100 (100%) | 1 · 2 · 3 |
| `nome` | 100 (100%) | 'PADRAO' · '3M' · 'AIR SAFETY' |
| `datahora_alteracao` | 100 (100%) | '2022-04-20 10:31:31' · '2023-01-10 16:30:06' |
| `ativo` | 100 (100%) | '1' |

### `unidade` — 57 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 57 (100%) | 1 · 2 · 3 |
| `descricao` | 57 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 57 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 57 (100%) | '2022-04-20 10:31:31' · '2023-01-10 15:45:37' |
| `ativo` | 57 (100%) | '1' |
| `nome` | 21 (37%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 53 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 53 (100%) | 1 · 9 · 10 |
| `nome` | 53 (100%) | 'PADRAO' · 'ABRASIVOS' · 'ABRASIVOS > DISCOS DE CORTE ' |
| `datahora_alteracao` | 53 (100%) | '2022-04-20 10:31:31' · '2023-01-10 16:27:22' |
| `ativo` | 53 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGEM |
| `uf` | 8 (100%) | 'PA' |
| `id_estado` | 8 (100%) | 14 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 · 1 |
| `id_cfop` | 8 (100%) | 289 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `pis_saida` | 8 (100%) | '07' · '99' |
| `cofins_saida` | 8 (100%) | '07' · '99' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 7 (88%) | '00' · '85' · '84' |
| `icms_observacao_fiscal` | 7 (88%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 6 (75%) | '1' · '2' · '3' |

_Sempre vazias:_ `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

