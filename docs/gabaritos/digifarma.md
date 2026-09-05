# Gabarito — Digifarma

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `digifarma` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DIGIFARMA` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - CONTAS A RECEBER FOI MIGRADO VIA RELATORIO.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 66.465 |
| `ncm` | 10.697 |
| `cest` | 1.207 |
| `lote` | 1.111 |
| `lotedet` | 1.111 |
| `ajusteestoque` | 641 |
| `estoquesaldo` | 641 |
| `estoque` | 641 |
| `fornecedor` | 379 |
| `fabricante` | 378 |
| `cliente` | 95 |
| `subcategoria` | 67 |
| `receber` | 46 |
| `unidade` | 38 |
| `cst` | 23 |
| `pagamento` | 15 |
| `categoria` | 10 |
| `grupotributacao` | 8 |
| **TOTAL** | **83.573** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 66.465 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 66465 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 66465 (100%) | '1' · '2' · '3' |
| `nome` | 66465 (100%) | 'ATAD CREPE 13FIOS 10CMX4,5M C/12-RT' · 'CHUP LILLO DISNEY ORT SIL F1 AZ' · 'BICO MAMAD COLOR RED AZUL REF. ST LOLLY UN' |
| `id_grupotributacao` | 66465 (100%) | 5 · 3 · 2 |
| `id_categoria` | 66465 (100%) | 3 · 7 · 5 |
| `id_cfop` | 66465 (100%) | 289 |
| `id_cst` | 66465 (100%) | 15 · 20 |
| `id_ncm` | 66465 (100%) | 445 · 571 · 564 |
| `id_cest` | 66465 (100%) | 1 · 134 · 22 |
| `id_fabricante` | 66465 (100%) | 124 · 219 · 220 |
| `id_fornecedor` | 66465 (100%) | 155 · 168 · 169 |
| `id_unidade` | 66465 (100%) | 38 · 4 · 24 |
| `id_subcategoria` | 66465 (100%) | 65 · 47 · 21 |
| `id_empresa` | 66465 (100%) | 1 |
| `pode_desconto` | 66465 (100%) | 'S' |
| `pode_fracionado` | 66465 (100%) | 'N' |
| `pode_balanca` | 66465 (100%) | 'N' |
| `pode_lote` | 66465 (100%) | 'N' · 'S' |
| `pode_comissao` | 66465 (100%) | 'S' |
| `pode_lerpeso` | 66465 (100%) | 'N' |
| `pode_atualizarncm` | 66465 (100%) | 'S' |
| `datahora_cadastro` | 66465 (100%) | '2024-12-31 15:25:53' |
| `datahora_alteracao` | 66465 (100%) | '2024-12-31 15:26:02' · '2024-12-31 16:08:46' |
| `preco_compra` | 66465 (100%) | 0.0000 · 0.0500 · 2.3000 |
| `valor_compra` | 66465 (100%) | 0.0000 · 0.0500 · 2.3000 |
| `preco_custo` | 66465 (100%) | 0.0000 · 0.0500 · 2.3000 |
| `custo_medio` | 66465 (100%) | 0.0000 |
| `preco_venda` | 66465 (100%) | 0.0100 · 5.0000 · 0.1000 |
| `margem_ideal` | 66465 (100%) | 0.0000 |
| `margem_lucro` | 66465 (100%) | 0.0000 · 100.0000 · 33.0400 |
| `desconto_max` | 66465 (100%) | 0.0000 · 4.0000 · 10.0000 |
| `preco_venda2` | 66465 (100%) | 0.0000 |
| `margem_lucro2` | 66465 (100%) | 0.0000 |
| `qtd_minimapv2` | 66465 (100%) | 0.0000 |
| `desconto_max2` | 66465 (100%) | 0.0000 |
| `preco_venda3` | 66465 (100%) | 0.0000 |
| `margem_lucro3` | 66465 (100%) | 0.0000 |
| `qtd_minimapv3` | 66465 (100%) | 0.0000 |
| `desconto_max3` | 66465 (100%) | 0.0000 |
| `preco_venda4` | 66465 (100%) | 0.0000 |
| `margem_lucro4` | 66465 (100%) | 0.0000 |
| `qtd_minimapv4` | 66465 (100%) | 0.0000 |
| `desconto_max4` | 66465 (100%) | 0.0000 |
| `preco_antigo` | 66465 (100%) | 0.0000 |
| `valor_frete` | 66465 (100%) | 0.0000 |
| `ipi` | 66465 (100%) | 0.0000 |
| `preco_promocao` | 66465 (100%) | 0.0000 |
| `comissao` | 66465 (100%) | 0.0000 |
| `comissao_valor` | 66465 (100%) | 0.0000 |
| `fidelidade_pontos` | 66465 (100%) | 0.0000 |
| `estoque` | 66465 (100%) | 0.0000 · 1.0000 · 3.0000 |
| `estoque_minimo` | 66465 (100%) | 0.0000 · 2.0000 · 12.0000 |
| `estoque_max` | 66465 (100%) | 0.0000 |
| `estoque_tara` | 66465 (100%) | 0.0000 |
| `qtd_embalagem` | 66465 (100%) | 1.0000 |
| `peso_bruto` | 66465 (100%) | 0.0000 |
| `peso_liquido` | 66465 (100%) | 0.0000 |
| `tipo_produto` | 66465 (100%) | 'PRODUTO' |
| `ativo` | 66465 (100%) | '1' |
| `observacoes` | 66465 (100%) | '\nPRODUTO DE MIGRACAO: 2024-12-31 15:35:54' |
| `rms_med` | 66465 (100%) | ' .    .    .   - ' · '1.0100.0008.030-9' · '1.0100.0008.035-1' |
| `comb_percentualgaspetroleo` | 66465 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 66465 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 66465 (100%) | 0.0000 |
| `comb_valorpartida` | 66465 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 66465 (100%) | 0.0000 |
| `med_classeterapeutica` | 66465 (100%) | 'CONTROLE ESPECIAL' · 'ANTIMICROBIANO' |
| `med_podeatualizar` | 66465 (100%) | 'S' |
| `med_precovendafpop` | 66465 (100%) | 0.0000 |
| `med_margemfpop` | 66465 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 66465 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 66465 (100%) | 0.0000 |
| `med_apresentacaofpop` | 66465 (100%) | 0.0000 |
| `trib_issaliqsaida` | 66465 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 66465 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 66465 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 66465 (100%) | 0.0000 |
| `trib_ipisaida` | 66465 (100%) | '53' |
| `trib_ipialiqsaida` | 66465 (100%) | 0.0000 |
| `trib_pissaida` | 66465 (100%) | '07' · '04' · '01' |
| `trib_pisaliqsaida` | 66465 (100%) | 0.0000 |
| `trib_cofinssaida` | 66465 (100%) | '07' · '04' · '01' |
| `trib_cofinsaliqsaida` | 66465 (100%) | 0.0000 |
| `trib_genero` | 66465 (100%) | '30' · '39' · '90' |
| `codigo_barras` | 64473 (97%) | '20023805' · '30089372' · '42110200' |
| `descricao` | 15146 (23%) | 'PLANTAGO OVATA FORSSK' · 'CICLOPIROX OLAMINA' · 'SOLUCAO SALINA DE AGUA DO MAR' |
| `referencia` | 1985 (3%) | '17' · '2691' · '34258' |
| `portaria_med` | 896 (1%) | 'R. AMARELA: A2' · 'R. BRANCA: C1' · 'R. AMARELA: A1' |
| `local` | 23 (0%) | 'ARMÃRIO' · 'ARMÃRIO ' · 'C/ 240 ML - BRASTERA' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.697 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10697 (100%) | 1 · 2 · 3 |
| `codigo` | 10697 (100%) | '00000000' · '04012010' · '04022110' |
| `aliquota_nacional` | 10697 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10697 (100%) | 6.2000 · 25.2700 · 30.7600 |
| `aliquota_estadual` | 10697 (100%) | 0.0000 · 7.0000 · 17.0000 |
| `aliquota_municipal` | 10697 (100%) | 0.0000 |
| `ativo` | 10697 (100%) | '1' |
| `vigenciainicio` | 10593 (99%) | '2024-09-20' |
| `vigenciafim` | 10593 (99%) | '2024-10-31' |
| `chave` | 10593 (99%) | 'AB35A7' |
| `versao` | 10593 (99%) | '24.2.C' |
| `descricao` | 9853 (92%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `cest` — 1.207 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1207 (100%) | 1 · 2 · 3 |
| `cest` | 1207 (100%) | '0000000' · '0100400' · '0100900' |
| `ncm` | 1207 (100%) | '00000000' · '39233000' · '40169990' |
| `descricao` | 1203 (100%) | 'PADRAO' · 'Reservatarios de aleo' · 'Tapetes, revestimentos, mesmo confeccionados, batentes, buc |

### `lote` — 1.111 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1111 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1111 (100%) | 1 |
| `id_produto` | 1111 (100%) | 129595 · 138251 · 147978 |
| `id_localestoque` | 1111 (100%) | 1 |
| `nome` | 1111 (100%) | '0000000219' · 'A060-062/23' · '240746' |
| `data_validade` | 1111 (100%) | '2026-05-30' · '2025-07-23' · '2026-07-01' |
| `data_fabricacao` | 1111 (100%) | '2023-10-31' · '2023-07-24' · '2024-07-01' |
| `saldo` | 1111 (100%) | 4.0000 · 25.0000 · 6.0000 |
| `tipo` | 1111 (100%) | 'OK' |

### `lotedet` — 1.111 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1111 (100%) | 1 · 2 · 3 |
| `id_lote` | 1111 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1111 (100%) | 1 |
| `quantidade` | 1111 (100%) | 4.0000 · 25.0000 · 6.0000 |
| `data_hora` | 1111 (100%) | '2024-12-31 15:16:50' |
| `tipo` | 1111 (100%) | 'LE' |
| `motivo` | 1111 (100%) | 'MIGRACAO' |

### `ajusteestoque` — 641 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 641 (100%) | 1 · 2 · 3 |
| `id_empresa` | 641 (100%) | 1 |
| `id_localestoque` | 641 (100%) | 1 |
| `id_produto` | 641 (100%) | 101349 · 101832 · 102113 |
| `id_usuario` | 641 (100%) | 1 |
| `estoque_desejado` | 641 (100%) | 1.0000 · 3.0000 · 2.0000 |
| `estoque_antigo` | 641 (100%) | 0.0000 |
| `diferenca` | 641 (100%) | 1.0000 · 3.0000 · 2.0000 |
| `data_hora` | 641 (100%) | '2024-12-31 15:36:26' |
| `obs` | 641 (100%) | 'MIGRACAO' |
| `status` | 641 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 641 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 641 (100%) | 1 · 2 · 3 |
| `id_empresa` | 641 (100%) | 1 |
| `id_produto` | 641 (100%) | 101349 · 101832 · 102113 |
| `id_localestoque` | 641 (100%) | 1 |
| `quantidade` | 641 (100%) | 1.0000 · 3.0000 · 2.0000 |
| `datahora_alteracao` | 641 (100%) | '2024-12-31 15:36:26' |

### `estoque` — 641 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 641 (100%) | 1 · 2 · 3 |
| `id_empresa` | 641 (100%) | 1 |
| `id_localestoque` | 641 (100%) | 1 |
| `id_controle` | 641 (100%) | 1 · 2 · 3 |
| `id_produto` | 641 (100%) | 101349 · 101832 · 102113 |
| `quantidade` | 641 (100%) | 1.0000 · 3.0000 · 2.0000 |
| `data_hora` | 641 (100%) | '2024-12-31 15:36:26' |
| `operacao` | 641 (100%) | 'E' |
| `tipo` | 641 (100%) | 'AE' |
| `descricao_tipo` | 641 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 641 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fornecedor` — 379 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 379 (100%) | 1 · 2 · 3 |
| `id_empresa` | 379 (100%) | 1 |
| `id_estado` | 379 (100%) | 14 · 5 · 24 |
| `id_cidade` | 379 (100%) | 184 · 1928 · 3611 |
| `tipo` | 379 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 379 (100%) | 'SEL' · 'Outros' |
| `nome` | 379 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ABBOTT' |
| `razao_social` | 379 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ABBOTT' |
| `fone` | 379 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 379 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 379 (100%) | '1' |
| `cnpj_cpf` | 378 (100%) | '00.000.000/0000-00' · '56.998.701/0001-16' · '64.171.697/0001-46' |
| `obs` | 377 (99%) | 'TELEFONE: NCELULAR: NFAX: NCONTATO: NMIGRACAO DIGIFARMA' · 'TELEFONE: 08000235338NCELULAR: NFAX: NCONTATO: NMIGRACAO DI · 'TELEFONE: 3134283366NCELULAR: NFAX: NCONTATO: NMIGRACAO DIG |
| `cep` | 206 (54%) | '13347310' · '74690170' · '89560000' |
| `endereco` | 169 (45%) | 'AL CAPOVILLA, 129,' · 'RSANTACATARINA,257,SUBSL\|VIDEIRA-SC,CEP:' · 'RUATRESDEOUTURBRO' |
| `bairro` | 155 (41%) | 'SEM BAIRRO' · 'RECREIO COMPESTRE' · 'SUBS' |
| `ie` | 107 (28%) | 'ISENTO' · 'SN' · '336191591115' |
| `numero` | 107 (28%) | '129' · '257' · '3099' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `fabricante` — 378 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 378 (100%) | 1 · 2 · 3 |
| `nome` | 378 (100%) | 'PADRAO' · '3B IND E COM. DE ARTEFATOS PLASTICOS LTDA' · '3M DO BRASIL' |
| `datahora_alteracao` | 378 (100%) | '2024-12-09 15:45:21' · '2024-12-31 14:48:29' |
| `ativo` | 378 (100%) | '1' |

### `cliente` — 95 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 95 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 95 (100%) | '9' |
| `nome` | 95 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'VO DE MICHELE CHANINHA' |
| `limite_credito` | 95 (100%) | 0.0000 · 400.0000 |
| `ativo` | 95 (100%) | '1' |
| `tipo` | 95 (100%) | 'F' · 'J' |
| `id_pais` | 95 (100%) | 34 |
| `id_estado` | 95 (100%) | 22 · 5 |
| `id_cidade` | 95 (100%) | 51 · 1928 · 2067 |
| `id_estado2` | 95 (100%) | 22 · 5 |
| `id_cidade2` | 95 (100%) | 51 · 1928 · 2067 |
| `id_empresa` | 95 (100%) | 1 |
| `renda_emp` | 95 (100%) | 0.0000 |
| `renda_conj` | 95 (100%) | 0.0000 |
| `data_cadastro` | 95 (100%) | '2019-09-25' · '2024-12-31' |
| `datahora_alteracao` | 95 (100%) | '2024-12-09 15:45:21' · '2024-12-31 15:25:30' · '2024-12-31 16:08:09' |
| `poupanca` | 95 (100%) | 0.0000 |
| `pode_aprazo` | 95 (100%) | 'S' |
| `pode_cartacobranca` | 95 (100%) | 'S' |
| `tabela_preco` | 95 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 95 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 95 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 95 (100%) | 0.0000 |
| `endereco` | 93 (98%) | 'RUA DO XUXU' · 'RUA NOVA' · 'OURO VERDE' |
| `cep` | 93 (98%) | '44630000' · '46830000' |
| `bairro` | 93 (98%) | 'ANGICO' · 'RUA NOVA' · 'OURO VERDE' |
| `obs` | 93 (98%) | 'TELEFONE: \nCELULAR: \nCARTAO: \nMIGRACAO DIGIFARMA' · 'TELEFONE: (00)00000-0000\nCELULAR: \nCARTAO: \nMIGRACAO DIG · 'TELEFONE: \nCELULAR: (00)99986-3307\nCARTAO: \nMIGRACAO DIG |
| `numero_cartao` | 93 (98%) | '1' · '3' · '4' |
| `avalista_cpf` | 92 (97%) | '   .   .   -  ' |
| `avalista_fone` | 92 (97%) | '(  )    -    ' |
| `referencia` | 87 (92%) | 'CASA' · 'CASA VIZINHO' · 'RUA DO 100' |
| `numero` | 78 (82%) | 'SN' · '120' · '74' |
| `cpf_cnpj` | 6 (6%) | '00000000000' · '19108508534' · '97231150500' |
| `sexo_adi` | 5 (5%) | ' ' |
| `estcivil_adi` | 5 (5%) | ' ' |
| `telefone` | 4 (4%) | '(00)99986-3307' · '(00)99983-5844' · '(00)09812-5321' |
| `tel_comercial` | 2 (2%) | '(00)00000-0000' · '(00)09949-1432' |
| `rg` | 2 (2%) | '33932446801' · '1378502477' |
| `nascimento_adi` | 1 (1%) | '1987-10-22' |
| `razao_social` | 1 (1%) | 'FMV- FRUTAS DA CHAPADA' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+30)_

### `subcategoria` — 67 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 67 (100%) | 1 · 2 · 3 |
| `id_categoria` | 67 (100%) | 1 |
| `nome` | 67 (100%) | 'PADRAO' · 'ACIDEZ / AZIA / MA DIGESTAO' · 'ANALGESICO OPIÃIDE' |
| `datahora_alteracao` | 67 (100%) | '2024-12-09 15:45:21' · '2024-12-31 15:10:25' |
| `ativo` | 67 (100%) | 1 |

### `receber` — 46 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 46 (100%) | 1 · 2 · 3 |
| `id_empresa` | 46 (100%) | 1 |
| `id_cliente` | 46 (100%) | 37 · 5 · 65 |
| `id_usuario` | 46 (100%) | 1 |
| `id_cobrador` | 46 (100%) | 1 |
| `id_vendedor` | 46 (100%) | 1 |
| `id_operador` | 46 (100%) | 1 |
| `id_pagamento` | 46 (100%) | 6 |
| `id_planocontas` | 46 (100%) | 29 |
| `id_contamovimento` | 46 (100%) | 1 |
| `id_convenio` | 46 (100%) | 1 |
| `tipo` | 46 (100%) | 'FD' |
| `status` | 46 (100%) | 'CA' |
| `documento` | 46 (100%) | '00' |
| `lancamento` | 46 (100%) | '2025-01-09' · '2023-12-18' · '2024-07-24' |
| `emissao` | 46 (100%) | '2025-01-09 15:23:57' · '2023-12-18 15:23:57' · '2024-07-24 15:23:57' |
| `vencimento` | 46 (100%) | '2025-01-09' · '2023-12-18' · '2024-07-24' |
| `parcela` | 46 (100%) | '1/1' |
| `valor_original` | 46 (100%) | 91.9000 · 148.1000 · 68.0000 |
| `obs` | 46 (100%) | 'MIGRACAO DIGIFARMA' |

_Sempre vazias:_ `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 38 (100%) | '2024-12-09 15:45:21' · '2024-12-31 14:53:18' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-12-09 15:45:21' |
| `id_contamovimento` | 12 (80%) | 1 |
| `tipo_fpag` | 12 (80%) | '01' · '99' · '05' |
| `retencao` | 12 (80%) | 0.0000 |
| `comissao_percentual` | 12 (80%) | 0.0000 |
| `pode_vercredito` | 12 (80%) | 'N' · 'S' |
| `pode_caixa` | 12 (80%) | 'N' · 'S' |
| `pode_tef` | 12 (80%) | 'N' |
| `pode_rpt` | 12 (80%) | 'T' · 'R' · 'P' |
| `pode_rectit` | 12 (80%) | 'S' · 'N' |
| `pode_pagtit` | 12 (80%) | 'S' · 'N' |
| `pode_nsu` | 12 (80%) | 'N' |
| `ativo` | 11 (73%) | '1' · '2' |

_Sempre vazias:_ `ind_pag`, `mensagem_cupom`, `cartao_tpintegra`, `cartao_codoperadora`, `cartao_codbandeira`, `cartao_cnpjoperadora`, `cartao_tband`, `shipay_carteiradigital`, `shipay_psp`, `mppoint_pagamentometodoid`

### `categoria` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'PADRAO' · 'CALMANTE' · 'DIVERSOS' |
| `comissao` | 10 (100%) | 0.0000 |
| `pode_gourmet` | 10 (100%) | 'SIM' |
| `datahora_alteracao` | 10 (100%) | '2024-12-09 15:45:21' · '2024-12-31 14:49:37' |
| `ativo` | 10 (100%) | 1 |

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE |
| `uf` | 8 (100%) | 'PA' · 'BA' |
| `id_estado` | 8 (100%) | 14 · 5 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cest` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 · 15 · 20 |
| `id_cfop` | 8 (100%) | 289 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `icms_saida_aliquota` | 8 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 8 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 8 (100%) | 0.0000 |
| `icms_pode_desonerado` | 8 (100%) | 'NAO' |
| `pis_saida` | 8 (100%) | '07' · '01' · '04' |
| `pis_saida_aliquota` | 8 (100%) | 0.0000 |
| `cofins_saida` | 8 (100%) | '07' · '01' · '04' |
| `cofins_saida_aliquota` | 8 (100%) | 0.0000 |
| `ipi_cst` | 8 (100%) | '53' |
| `ipi_aliquota` | 8 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 8 (100%) | '999' |
| `preco_cmv` | 8 (100%) | 0.0000 |
| `datahora_alteracao` | 8 (100%) | '2024-12-09 15:45:21' · '2024-12-31 15:38:23' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 7 (88%) | '00' |
| `icms_observacao_fiscal` | 7 (88%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 7 (88%) | 0.0000 |
| `icms_desonerado_aliquota` | 7 (88%) | 0.0000 |
| `icms_efetivo_aliquota` | 7 (88%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 7 (88%) | 0.0000 |
| `icms_st_aliquota` | 7 (88%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 7 (88%) | 0.0000 |
| `icms_isencao_aliquota` | 7 (88%) | 0.0000 |
| `icms_iva` | 7 (88%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

