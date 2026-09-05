# Gabarito — Sysfar

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sysfar` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SYSFAR` |
| Script de mapeamento | `0 - SCRIPT DE CRIAÇÂO DE TABELAS.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - OBS RESTAURAR BANCO.txt` |
| Script de mapeamento | `4 - SCRIPT DE CRIACAO DE TABELAS MANUAIS.txt` |
| Script de mapeamento | `7 - senha do banco sysfar  1405.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 60.399 |
| `ncm` | 10.481 |
| `ajusteestoque` | 1.342 |
| `estoquesaldo` | 1.342 |
| `estoque` | 1.342 |
| `cest` | 1.151 |
| `fabricante` | 800 |
| `cliente` | 110 |
| `unidade` | 36 |
| `categoria` | 34 |
| `fornecedor` | 33 |
| `cst` | 23 |
| `grupotributacao` | 14 |
| `subcategoria` | 1 |
| **TOTAL** | **77.108** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 60.399 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 60399 (100%) | 100000 · 100001 · 100002 |
| `nome` | 60399 (100%) | 'ALDACTONE 100MG C/16CP' · 'DES AXE SP CONVICTION 90ML .' · 'AGUA OX 10V 100ML LIFAR .' |
| `id_grupotributacao` | 60399 (100%) | 11 · 12 · 10 |
| `id_categoria` | 60399 (100%) | 17 · 3 · 33 |
| `id_cfop` | 60399 (100%) | 355 · 289 |
| `id_cst` | 60399 (100%) | 22 · 15 · 21 |
| `id_ncm` | 60399 (100%) | 207 · 334 · 96 |
| `id_cest` | 60399 (100%) | 39 · 115 · 93 |
| `id_fabricante` | 60399 (100%) | 608 · 764 · 1 |
| `id_fornecedor` | 60399 (100%) | 1 · 23 · 5 |
| `id_unidade` | 60399 (100%) | 1 |
| `id_subcategoria` | 60399 (100%) | 1 |
| `id_empresa` | 60399 (100%) | 1 |
| `pode_desconto` | 60399 (100%) | 'S' |
| `pode_fracionado` | 60399 (100%) | 'N' |
| `pode_balanca` | 60399 (100%) | 'N' |
| `pode_lote` | 60399 (100%) | 'N' |
| `pode_comissao` | 60399 (100%) | 'S' |
| `pode_lerpeso` | 60399 (100%) | 'N' |
| `pode_atualizarncm` | 60399 (100%) | 'S' |
| `datahora_cadastro` | 60399 (100%) | '2022-05-07 07:00:33' · '2013-05-26 11:45:22' · '2025-03-03 18:16:43' |
| `datahora_alteracao` | 60399 (100%) | '2025-03-03 18:16:44' |
| `preco_compra` | 60399 (100%) | 32.2400 · 3.7900 · 1.0000 |
| `valor_compra` | 60399 (100%) | 32.2400 · 3.7900 · 1.0000 |
| `preco_custo` | 60399 (100%) | 32.2400 · 3.7900 · 1.0000 |
| `custo_medio` | 60399 (100%) | 0.0000 · 1.4700 · 5.6000 |
| `preco_venda` | 60399 (100%) | 44.5700 · 5.5000 · 2.5100 |
| `margem_ideal` | 60399 (100%) | 0.0000 |
| `margem_lucro` | 60399 (100%) | 38.2400 · 45.1200 · 151.0000 |
| `desconto_max` | 60399 (100%) | 0.0000 · 15.0000 · 35.0000 |
| `preco_venda2` | 60399 (100%) | 0.0000 · 12.4300 · 62.2100 |
| `margem_lucro2` | 60399 (100%) | 0.0000 · 38.2600 · 38.2400 |
| `qtd_minimapv2` | 60399 (100%) | 0.0000 |
| `desconto_max2` | 60399 (100%) | 0.0000 |
| `preco_venda3` | 60399 (100%) | 0.0000 |
| `margem_lucro3` | 60399 (100%) | 0.0000 |
| `qtd_minimapv3` | 60399 (100%) | 0.0000 |
| `desconto_max3` | 60399 (100%) | 0.0000 |
| `preco_venda4` | 60399 (100%) | 0.0000 |
| `margem_lucro4` | 60399 (100%) | 0.0000 |
| `qtd_minimapv4` | 60399 (100%) | 0.0000 |
| `desconto_max4` | 60399 (100%) | 0.0000 |
| `preco_antigo` | 60399 (100%) | 0.0000 |
| `valor_frete` | 60399 (100%) | 0.0000 |
| `ipi` | 60399 (100%) | 0.0000 |
| `preco_promocao` | 60399 (100%) | 0.0000 · 8.9900 · 45.0000 |
| `comissao` | 60399 (100%) | 0.0000 |
| `comissao_valor` | 60399 (100%) | 0.0000 · 2.0000 |
| `fidelidade_pontos` | 60399 (100%) | 0.0000 |
| `estoque` | 60399 (100%) | 0.0000 · 32.0000 · 3.0000 |
| `estoque_minimo` | 60399 (100%) | 1.0000 · 0.0000 · 2.0000 |
| `estoque_max` | 60399 (100%) | 0.0000 · 3.0000 · 2.0000 |
| `estoque_tara` | 60399 (100%) | 0.0000 |
| `qtd_embalagem` | 60399 (100%) | 1.0000 |
| `peso_bruto` | 60399 (100%) | 0.0000 |
| `peso_liquido` | 60399 (100%) | 0.0000 |
| `tipo_produto` | 60399 (100%) | 'PRODUTO' |
| `ativo` | 60399 (100%) | '1' |
| `observacoes` | 60399 (100%) | '\nPRODUTO DE MIGRACAO: 2025-03-03 18:29:47' |
| `rms_med` | 60399 (100%) | ' .    .    .   - ' · '1.0553.0259.002-4' · '1.0550.0044.002-0' |
| `comb_percentualgaspetroleo` | 60399 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 60399 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 60399 (100%) | 0.0000 |
| `comb_valorpartida` | 60399 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 60399 (100%) | 0.0000 |
| `med_podeatualizar` | 60399 (100%) | 'S' |
| `med_precovendafpop` | 60399 (100%) | 0.0000 |
| `med_margemfpop` | 60399 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 60399 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 60399 (100%) | 0.0000 |
| `med_apresentacaofpop` | 60399 (100%) | 0.0000 |
| `trib_issaliqsaida` | 60399 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 60399 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 60399 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 60399 (100%) | 0.0000 |
| `trib_ipisaida` | 60399 (100%) | '53' |
| `trib_ipialiqsaida` | 60399 (100%) | 0.0000 |
| `trib_pissaida` | 60399 (100%) | '01' · '03' · '00' |
| `trib_pisaliqsaida` | 60399 (100%) | 0.0000 |
| `trib_cofinssaida` | 60399 (100%) | '01' · '03' · '00' |
| `trib_cofinsaliqsaida` | 60399 (100%) | 0.0000 |
| `trib_genero` | 60399 (100%) | '30' · '33' · '28' |
| `codigo` | 60396 (100%) | '10' · '100' · '1000' |
| `codigo_barras` | 59421 (98%) | '7891268100204' · '7891037011168' · '7896313206030' |
| `descricao` | 9875 (16%) | 'ESPIRONOLACTONA' · 'CLORANFENICOL+COLAGENASE' · 'LISADO BACTERIANO' |
| `local` | 6 (0%) | '1062021' · '3' · ',' |
| `referencia` | 2 (0%) | '156666666666666' · '7896033211253  SUP D' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.481 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10481 (100%) | 1 · 2 · 3 |
| `codigo` | 10481 (100%) | '00000000' · '03021900' · '04013029' |
| `aliquota_nacional` | 10481 (100%) | 7.8500 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10481 (100%) | 9.8500 · 18.1900 · 0.0000 |
| `aliquota_estadual` | 10481 (100%) | 7.0000 · 17.0000 · 0.0000 |
| `aliquota_municipal` | 10481 (100%) | 0.0000 |
| `ativo` | 10481 (100%) | '1' |
| `vigenciainicio` | 10458 (100%) | '2025-01-20' |
| `vigenciafim` | 10458 (100%) | '2025-02-28' |
| `chave` | 10458 (100%) | '8524C6' |
| `versao` | 10458 (100%) | '25.1.B' |
| `descricao` | 9969 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

### `ajusteestoque` — 1.342 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1342 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1342 (100%) | 1 |
| `id_localestoque` | 1342 (100%) | 1 |
| `id_produto` | 1342 (100%) | 100005 · 100151 · 100157 |
| `id_usuario` | 1342 (100%) | 1 |
| `estoque_desejado` | 1342 (100%) | 32.0000 · 3.0000 · 60.0000 |
| `estoque_antigo` | 1342 (100%) | 0.0000 |
| `diferenca` | 1342 (100%) | 32.0000 · 3.0000 · 60.0000 |
| `data_hora` | 1342 (100%) | '2025-03-03 18:30:07' |
| `obs` | 1342 (100%) | 'MIGRACAO' |
| `status` | 1342 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.342 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1342 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1342 (100%) | 1 |
| `id_produto` | 1342 (100%) | 100005 · 100151 · 100157 |
| `id_localestoque` | 1342 (100%) | 1 |
| `quantidade` | 1342 (100%) | 32.0000 · 3.0000 · 60.0000 |
| `datahora_alteracao` | 1342 (100%) | '2025-03-03 18:30:08' |

### `estoque` — 1.342 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1342 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1342 (100%) | 1 |
| `id_localestoque` | 1342 (100%) | 1 |
| `id_controle` | 1342 (100%) | 1 · 2 · 3 |
| `id_produto` | 1342 (100%) | 100005 · 100151 · 100157 |
| `quantidade` | 1342 (100%) | 32.0000 · 3.0000 · 60.0000 |
| `data_hora` | 1342 (100%) | '2025-03-03 18:30:07' |
| `operacao` | 1342 (100%) | 'E' |
| `tipo` | 1342 (100%) | 'AE' |
| `descricao_tipo` | 1342 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1342 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.151 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1151 (100%) | 1 · 2 · 3 |
| `cest` | 1151 (100%) | '0000000' · '0103300' · '0108700' |
| `ncm` | 1151 (100%) | '00000000' · '84141000' · '4009' |
| `descricao` | 1149 (100%) | 'PADRAO' · 'Bombas de vacuo' · 'Tubos de borracha vulcanizada nao endurecida, mesmo provido |

### `fabricante` — 800 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 800 (100%) | 1 · 2 · 3 |
| `nome` | 800 (100%) | 'PADRAO' · '1FARMA' · '3B INDUSTR' |
| `datahora_alteracao` | 800 (100%) | '2024-12-09 15:45:21' · '2025-03-03 17:56:58' |
| `ativo` | 800 (100%) | '1' |

### `cliente` — 110 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 110 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 110 (100%) | '9' · '1' |
| `nome` | 110 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CARLOS JOSE ARANTES' |
| `limite_credito` | 110 (100%) | 0.0000 · 300.0000 · 400.0000 |
| `ativo` | 110 (100%) | '1' |
| `tipo` | 110 (100%) | 'F' · 'J' |
| `id_pais` | 110 (100%) | 34 |
| `id_estado` | 110 (100%) | 22 · 12 · 3 |
| `id_cidade` | 110 (100%) | 51 · 40 |
| `id_estado2` | 110 (100%) | 22 · 12 · 3 |
| `id_cidade2` | 110 (100%) | 51 · 40 |
| `id_empresa` | 110 (100%) | 1 |
| `renda_emp` | 110 (100%) | 0.0000 |
| `renda_conj` | 110 (100%) | 0.0000 |
| `data_cadastro` | 110 (100%) | '2019-09-25' · '2015-06-21' · '2015-07-13' |
| `datahora_alteracao` | 110 (100%) | '2024-12-09 15:45:21' · '2025-03-03 18:16:30' |
| `poupanca` | 110 (100%) | 0.0000 |
| `pode_aprazo` | 110 (100%) | 'S' |
| `pode_cartacobranca` | 110 (100%) | 'S' |
| `tabela_preco` | 110 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 110 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 110 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 110 (100%) | '   .   .   -  ' |
| `avalista_fone` | 110 (100%) | '(  )    -    ' |
| `avalista_renda` | 110 (100%) | 0.0000 |
| `obs` | 108 (98%) | 'TELEFONE:  (68)32213868\nMIGRACAO SYSFAR:  2025-03-03 18:12 · 'TELEFONE:  ()\nMIGRACAO SYSFAR:  2025-03-03 18:12:03' · 'TELEFONE:  (68)99424884\nMIGRACAO SYSFAR:  2025-03-03 18:12 |
| `numero_cartao` | 108 (98%) | '3510' · '3511' · '3512' |
| `cpf_cnpj` | 103 (94%) | '00000000000' · '46543295104' · '02832943292' |
| `nascimento_adi` | 99 (90%) | '1992-12-28' · '1995-06-24' · '1987-02-11' |
| `cep` | 97 (88%) | '69900970' · '69932000' · '69932' |
| `rg` | 94 (85%) | '354273SSPAC' · '11668555' · '10305807ssp ac' |
| `endereco` | 94 (85%) | 'TRAV DOS BURITIS' · 'WALDEMIR LOPES' · 'RUA ALMEIDA CAMPOS' |
| `orgao` | 89 (81%) | 'SSP' |
| `bairro` | 87 (79%) | 'VILA ACRE' · 'FRANCISCO JOSE MOREIRA' · 'JOSE BRAUNA' |
| `numero` | 65 (59%) | 'SN' · '544' · '351' |
| `referencia` | 9 (8%) | 'RES SOL NASCENTE' · 'PROX IGREJA NOVA ALIANCA' · 'SALAO AVENIDA' |
| `sexo_adi` | 2 (2%) | ' ' |
| `estcivil_adi` | 2 (2%) | ' ' |
| `email_adi` | 2 (2%) | 'drogariamanofarma@gmail.com' · 'clemer2009@hotmail.com' |
| `ie` | 1 (1%) | '0101860900104' |
| `razao_social` | 1 (1%) | 'C. EMMANUEL PINEZE' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+29)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 34 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 34 (100%) | 1 · 2 · 3 |
| `nome` | 34 (100%) | 'PADRAO' · '1 GERAL' · 'ABSORVENTES' |
| `comissao` | 34 (100%) | 0.0000 |
| `pode_gourmet` | 34 (100%) | 'SIM' |
| `datahora_alteracao` | 34 (100%) | '2024-12-09 15:45:21' · '2025-03-03 17:59:36' |
| `ativo` | 34 (100%) | 1 |

### `fornecedor` — 33 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 33 (100%) | 1 · 2 · 3 |
| `id_empresa` | 33 (100%) | 1 |
| `id_estado` | 33 (100%) | 14 · 12 |
| `id_cidade` | 33 (100%) | 184 · 40 |
| `tipo` | 33 (100%) | 'J' |
| `tipo_fornecedor` | 33 (100%) | 'SEL' · 'Outros' |
| `nome` | 33 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RB DISTRIBUIDORA DE MEDICAMENTOS LTDA' |
| `razao_social` | 33 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RB DISTRIBUIDORA DE MEDICAMENTOS LTDA' |
| `cnpj_cpf` | 33 (100%) | '00.000.000/0000-00' · '07.987.265/0001-74' · '04.598.413/0001-70' |
| `bairro` | 33 (100%) | 'SEM BAIRRO' · 'VILA DO DNER' · 'TRIANGULO' |
| `fone` | 33 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 33 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 33 (100%) | '1' |
| `ie` | 31 (94%) | '0100053800113' · '0100074100153' · '0101319400128' |
| `endereco` | 31 (94%) | 'VIA CHICO MENDES' · 'RUA MINAS GERAIS' · 'ROD BR153 KM 07 AREA 01 GALPAO 02' |
| `cep` | 31 (94%) | '69906150' · '69901365' · '69906000' |
| `obs` | 31 (94%) | 'TELEFONE: 9976 1689    emerson\nTELEFONE 2: 68-3216 3535\nM · 'TELEFONE: 9223 6171     ana\nTELEFONE 2: 68 2106 1200\nMIGR · 'TELEFONE: 68-3223 7676\nTELEFONE 2: \nMIGRACAO SYSFAR' |
| `numero` | 28 (85%) | '1145' · '1256' · '750' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `pode_nfe` | 23 (100%) | 'SIM' · 'NAO' |
| `pode_cte` | 23 (100%) | 'NAO' · 'SIM' |
| `ativo` | 23 (100%) | '1' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `grupotributacao` — 14 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14 (100%) | 1 · 2 · 3 |
| `nome` | 14 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 00 * 00  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE |
| `uf` | 14 (100%) | 'PA' · 'AC' |
| `id_estado` | 14 (100%) | 14 · 12 |
| `id_ncm` | 14 (100%) | 1 |
| `id_cst` | 14 (100%) | 14 · 15 · 21 |
| `id_cfop` | 14 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 14 (100%) | 414 |
| `id_cfop_devolucao` | 14 (100%) | 23 |
| `id_cfop_transferencia` | 14 (100%) | 311 |
| `ncm` | 14 (100%) | '00000000' |
| `icms_saida_aliquota` | 14 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 14 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 14 (100%) | 0.0000 |
| `pis_saida` | 14 (100%) | '07' · '00' · '01' |
| `pis_saida_aliquota` | 14 (100%) | 0.0000 |
| `cofins_saida` | 14 (100%) | '07' · '00' · '01' |
| `cofins_saida_aliquota` | 14 (100%) | 0.0000 |
| `ipi_aliquota` | 14 (100%) | 0.0000 |
| `preco_cmv` | 14 (100%) | 0.0000 |
| `datahora_alteracao` | 14 (100%) | '2024-12-09 15:45:21' · '2025-03-03 18:32:42' |
| `ativo` | 14 (100%) | '1' |
| `genero` | 13 (93%) | '00' · '33' · '17' |
| `icms_observacao_fiscal` | 13 (93%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_difererimento_aliquota` | 13 (93%) | 0.0000 |
| `icms_desonerado_aliquota` | 13 (93%) | 0.0000 |
| `icms_st_aliquota` | 13 (93%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 13 (93%) | 0.0000 |
| `icms_isencao_aliquota` | 13 (93%) | 0.0000 |
| `icms_iva` | 13 (93%) | 0.0000 |
| `id_cest` | 1 (7%) | 1 |
| `icms_pode_desonerado` | 1 (7%) | 'NAO' |
| `ipi_cst` | 1 (7%) | '53' |
| `ipi_codigo_enquadramento` | 1 (7%) | '999' |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

