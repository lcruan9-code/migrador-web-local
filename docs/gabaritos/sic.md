# Gabarito — SIC

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sic` |
| Grupo / origem | outros |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SIC` |
| Script de mapeamento | `2 - SCRIPT EXCEL.txt` |
| Script de mapeamento | `2 - SIC BD PRINCIPAL.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `cliente` | 23.185 |
| `produto` | 5.547 |
| `ajusteestoque` | 4.265 |
| `estoquesaldo` | 4.265 |
| `estoque` | 4.265 |
| `cest` | 1.250 |
| `fabricante` | 828 |
| `ncm` | 402 |
| `fornecedor` | 346 |
| `pagar` | 302 |
| `unidade` | 42 |
| `cst` | 23 |
| `pagamento` | 15 |
| `grupotributacao` | 3 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| **TOTAL** | **44.740** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `cliente` — 23.185 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23185 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 23185 (100%) | '9' · '1' |
| `nome` | 23185 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'JOEL PECANHA' |
| `numero` | 23185 (100%) | 'SN' |
| `limite_credito` | 23185 (100%) | 0.0000 |
| `ativo` | 23185 (100%) | '1' |
| `tipo` | 23185 (100%) | 'F' · 'J' |
| `id_pais` | 23185 (100%) | 34 |
| `id_estado` | 23185 (100%) | 22 · 3250 · 19 |
| `id_cidade` | 23185 (100%) | 51 · 19 · 3250 |
| `id_estado2` | 23185 (100%) | 22 · 3250 · 19 |
| `id_cidade2` | 23185 (100%) | 51 · 19 · 3250 |
| `id_empresa` | 23185 (100%) | 1 |
| `renda_emp` | 23185 (100%) | 0.0000 |
| `renda_conj` | 23185 (100%) | 0.0000 |
| `data_cadastro` | 23185 (100%) | '2019-09-25' · '2025-01-14' |
| `datahora_alteracao` | 23185 (100%) | '2024-12-09 15:45:21' · '2025-01-14 12:27:44' · '2025-01-14 12:44:32' |
| `poupanca` | 23185 (100%) | 0.0000 |
| `pode_aprazo` | 23185 (100%) | 'S' |
| `pode_cartacobranca` | 23185 (100%) | 'S' |
| `tabela_preco` | 23185 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 23185 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 23185 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 23185 (100%) | 0.0000 |
| `avalista_cpf` | 23184 (100%) | '   .   .   -  ' |
| `avalista_fone` | 23184 (100%) | '(  )    -    ' |
| `obs` | 23183 (100%) | 'TELEFONE: 21980450477\nFAX: \nOBS: NO FINAL DO PONTO DAS VA · 'TELEFONE: \nFAX: \nOBS: UMA RUA ANTES DO DEPOSITO DA CeC.\r · 'TELEFONE: 2662-1380\nFAX: \nOBS: ' |
| `numero_cartao` | 23183 (100%) | '5' · '6' · '7' |
| `endereco` | 22779 (98%) | 'R. QUARENTA E TRES N*118' · 'R: CATARINA MEIRELHES L: 8 Q; D' · 'R: VAR. CARMO N:766 CS:02' |
| `bairro` | 22538 (97%) | 'BAIRRO VERMELHO' · 'MARCOVALDE' · 'V. NOVO' |
| `cep` | 1166 (5%) | '26115410' · '26115200' · '26165460' |
| `cpf_cnpj` | 773 (3%) | '00000000000' · '11460396707' · '01887798765' |
| `razao_social` | 170 (1%) | 'CCCM' · 'SEGURIT ENGETEC DO BRASIL' · 'PREGADORES DAS ULTIMAS HORAS' |
| `ie` | 167 (1%) | '78,433,035' · 'ISENTO' · '68666358' |
| `email_adi` | 145 (1%) | 'lucianoteol@hotmail.com' · 'marcelo.franca501@gmail.com' · 'riogomesassessoria@gmail.com' |
| `rg` | 8 (0%) | ',' · '86' · '7506' |
| `cargo_emp` | 8 (0%) | 'CEL: 7851-3389' · 'RUIM DE ENTREGAR' · 'TECNICO EM MANUTENÃAO DE MICRO' |
| `nascimento_adi` | 5 (0%) | '1987-12-08' · '1979-03-15' · '1960-05-26' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |
| `pai_adi` | 2 (0%) | 'RUTH E JAIME' · 'CNPJ 10887469/0001-48' |
| `referencia` | 2 (0%) | 'ERICA' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+28)_

### `produto` — 5.547 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5547 (100%) | 100000 · 100001 · 100002 |
| `nome` | 5547 (100%) | 'ARAME Q.' · 'TELHA 2.44X0.50 4MM BRASILIT' · 'TELHA 2.44X1.10 5MM BRASILIT' |
| `id_grupotributacao` | 5547 (100%) | 2 · 3 |
| `id_categoria` | 5547 (100%) | 1 |
| `id_cfop` | 5547 (100%) | 289 |
| `id_cst` | 5547 (100%) | 15 · 16 |
| `id_ncm` | 5547 (100%) | 187 · 164 · 166 |
| `id_cest` | 5547 (100%) | 1 |
| `id_fabricante` | 5547 (100%) | 553 · 647 · 664 |
| `id_fornecedor` | 5547 (100%) | 13 · 192 · 324 |
| `id_unidade` | 5547 (100%) | 1 · 10 · 40 |
| `id_subcategoria` | 5547 (100%) | 1 |
| `id_empresa` | 5547 (100%) | 1 |
| `pode_desconto` | 5547 (100%) | 'S' |
| `pode_fracionado` | 5547 (100%) | 'N' · 'S' |
| `pode_balanca` | 5547 (100%) | 'N' · 'S' |
| `pode_lote` | 5547 (100%) | 'N' |
| `pode_comissao` | 5547 (100%) | 'S' |
| `pode_lerpeso` | 5547 (100%) | 'N' |
| `pode_atualizarncm` | 5547 (100%) | 'S' |
| `datahora_cadastro` | 5547 (100%) | '2025-01-14 12:39:31' |
| `datahora_alteracao` | 5547 (100%) | '2025-01-14 12:39:32' · '2025-01-14 12:43:19' · '2025-01-14 12:44:42' |
| `preco_compra` | 5547 (100%) | 9.9930 · 14.5100 · 38.7000 |
| `valor_compra` | 5547 (100%) | 9.9930 · 14.5100 · 38.7000 |
| `preco_custo` | 5547 (100%) | 9.9930 · 14.5100 · 38.7000 |
| `custo_medio` | 5547 (100%) | 5.5086 · 8.5808 · 25.7450 |
| `preco_venda` | 5547 (100%) | 20.0000 · 24.0000 · 63.3300 |
| `margem_ideal` | 5547 (100%) | 0.0000 |
| `margem_lucro` | 5547 (100%) | 100.1400 · 65.4000 · 63.6400 |
| `desconto_max` | 5547 (100%) | 0.0000 |
| `preco_venda2` | 5547 (100%) | 0.0000 |
| `margem_lucro2` | 5547 (100%) | 0.0000 |
| `qtd_minimapv2` | 5547 (100%) | 0.0000 |
| `desconto_max2` | 5547 (100%) | 0.0000 |
| `preco_venda3` | 5547 (100%) | 0.0000 |
| `margem_lucro3` | 5547 (100%) | 0.0000 |
| `qtd_minimapv3` | 5547 (100%) | 0.0000 |
| `desconto_max3` | 5547 (100%) | 0.0000 |
| `preco_venda4` | 5547 (100%) | 0.0000 |
| `margem_lucro4` | 5547 (100%) | 0.0000 |
| `qtd_minimapv4` | 5547 (100%) | 0.0000 |
| `desconto_max4` | 5547 (100%) | 0.0000 |
| `preco_antigo` | 5547 (100%) | 0.0000 |
| `valor_frete` | 5547 (100%) | 0.0000 |
| `ipi` | 5547 (100%) | 0.0000 |
| `preco_promocao` | 5547 (100%) | 0.0000 |
| `comissao` | 5547 (100%) | 0.0000 |
| `comissao_valor` | 5547 (100%) | 0.0000 |
| `fidelidade_pontos` | 5547 (100%) | 0.0000 |
| `estoque` | 5547 (100%) | 70.0000 · 125.0000 · 37.0000 |
| `estoque_minimo` | 5547 (100%) | 20.0000 · 50.0000 · 30.0000 |
| `estoque_max` | 5547 (100%) | 0.0000 |
| `estoque_tara` | 5547 (100%) | 0.0000 |
| `qtd_embalagem` | 5547 (100%) | 1.0000 |
| `peso_bruto` | 5547 (100%) | 0.0000 · 0.1700 · 0.2300 |
| `peso_liquido` | 5547 (100%) | 0.0000 · 0.1700 · 0.2300 |
| `tipo_produto` | 5547 (100%) | 'PRODUTO' |
| `ativo` | 5547 (100%) | '1' |
| `observacoes` | 5547 (100%) | '\nPRODUTO DE MIGRACAO: 2025-01-14 12:40:17' |
| `rms_med` | 5547 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 5547 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 5547 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 5547 (100%) | 0.0000 |
| `comb_valorpartida` | 5547 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 5547 (100%) | 0.0000 |
| `med_podeatualizar` | 5547 (100%) | 'S' |
| `med_precovendafpop` | 5547 (100%) | 0.0000 |
| `med_margemfpop` | 5547 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 5547 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 5547 (100%) | 0.0000 |
| `med_apresentacaofpop` | 5547 (100%) | 0.0000 |
| `trib_issaliqsaida` | 5547 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 5547 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 5547 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 5547 (100%) | 0.0000 |
| `trib_ipisaida` | 5547 (100%) | '53' |
| `trib_ipialiqsaida` | 5547 (100%) | 0.0000 |
| `trib_pissaida` | 5547 (100%) | '07' |
| `trib_pisaliqsaida` | 5547 (100%) | 0.0000 |
| `trib_cofinssaida` | 5547 (100%) | '07' |
| `trib_cofinsaliqsaida` | 5547 (100%) | 0.0000 |
| `trib_genero` | 5547 (100%) | '73' · '68' · '69' |
| `codigo` | 4453 (80%) | '0011' · '0022' · '0025' |
| `codigo_barras` | 1161 (21%) | '7891960180016' · '7891960180023' · '7891960829687' |
| `referencia` | 2 (0%) | ',' · '[' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 4.265 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4265 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4265 (100%) | 1 |
| `id_localestoque` | 4265 (100%) | 1 |
| `id_produto` | 4265 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 4265 (100%) | 1 |
| `estoque_desejado` | 4265 (100%) | 70.0000 · 125.0000 · 37.0000 |
| `estoque_antigo` | 4265 (100%) | 0.0000 |
| `diferenca` | 4265 (100%) | 70.0000 · 125.0000 · 37.0000 |
| `data_hora` | 4265 (100%) | '2025-01-14 12:40:21' |
| `obs` | 4265 (100%) | 'MIGRACAO' |
| `status` | 4265 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.265 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4265 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4265 (100%) | 1 |
| `id_produto` | 4265 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 4265 (100%) | 1 |
| `quantidade` | 4265 (100%) | 70.0000 · 125.0000 · 37.0000 |
| `datahora_alteracao` | 4265 (100%) | '2025-01-14 12:40:21' |

### `estoque` — 4.265 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4265 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4265 (100%) | 1 |
| `id_localestoque` | 4265 (100%) | 1 |
| `id_controle` | 4265 (100%) | 1 · 2 · 3 |
| `id_produto` | 4265 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 4265 (100%) | 70.0000 · 125.0000 · 37.0000 |
| `data_hora` | 4265 (100%) | '2025-01-14 12:40:21' |
| `operacao` | 4265 (100%) | 'E' |
| `tipo` | 4265 (100%) | 'AE' |
| `descricao_tipo` | 4265 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4265 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `fabricante` — 828 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 828 (100%) | 1 · 2 · 3 |
| `nome` | 828 (100%) | 'PADRAO' · '+CRUZETAS/TRIFIX' · '1,62MÂ²5PCS' |
| `datahora_alteracao` | 828 (100%) | '2024-12-09 15:45:21' · '2025-01-14 12:36:03' |
| `ativo` | 828 (100%) | '1' |

### `ncm` — 402 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 402 (100%) | 1 · 2 · 3 |
| `codigo` | 402 (100%) | '00000000' · '00000001' · '19021900' |
| `aliquota_nacional` | 402 (100%) | 0.0000 |
| `aliquota_internacional` | 402 (100%) | 0.0000 |
| `aliquota_estadual` | 402 (100%) | 0.0000 |
| `aliquota_municipal` | 402 (100%) | 0.0000 |
| `ativo` | 402 (100%) | '1' |
| `descricao` | 1 (0%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' |
| `vigenciainicio` | 1 (0%) | '2022-03-20' |
| `vigenciafim` | 1 (0%) | '2022-04-30' |

_Sempre vazias:_ `ex`, `chave`, `versao`

### `fornecedor` — 346 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 346 (100%) | 1 · 2 · 4 |
| `id_empresa` | 346 (100%) | 1 |
| `id_estado` | 346 (100%) | 14 · 3250 · 19 |
| `id_cidade` | 346 (100%) | 184 · 19 · 3257 |
| `tipo` | 346 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 346 (100%) | 'SEL' · 'Outros' |
| `nome` | 346 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FLORESTAL MADEIRAS' |
| `razao_social` | 346 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FLORESTAL MADEIRAS' |
| `fone` | 346 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 346 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 346 (100%) | '1' |
| `obs` | 344 (99%) | 'TELEFONE: \nFAX: \nOBS :\nMIGRACAO SIC: 2025-01-14 12:11:04 · 'TELEFONE: 24 22516161\nFAX: \nOBS :\nMIGRACAO SIC: 2025-01- · 'TELEFONE: 21 2796 8951\nFAX: \nOBS :\nMIGRACAO SIC: 2025-01 |
| `cnpj_cpf` | 162 (47%) | '00.000.000/0000-00' · '06.772.283/0001-76' · '01.797.671/0042-66' |
| `endereco` | 141 (41%) | 'R SEBASTIAO FERREIRA DE ALMEIDA N458' · 'AV DOUTOR CARVALAES , 501' · 'RIO NEGRO' |
| `bairro` | 137 (40%) | 'SEM BAIRRO' · 'V ISABEL' · 'CENTRO' |
| `cep` | 127 (37%) | '26572530' · '23078450' · '20931670' |
| `ie` | 65 (19%) | '77758585' · '78510463' · '78710446' |
| `email_site` | 16 (5%) | 'luartecomercio@gmail.com' · 'transcecon@gmail.com' · 'alineoliveira53@hotmail.com' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `pagar` — 302 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 302 (100%) | 1 · 2 · 3 |
| `id_usuario` | 302 (100%) | 1 |
| `id_empresa` | 302 (100%) | 1 |
| `id_pagamento` | 302 (100%) | 46 |
| `id_planocontas` | 302 (100%) | 108 |
| `id_fornecedor` | 302 (100%) | 345 · 325 · 294 |
| `id_contamovimento` | 302 (100%) | 1 |
| `tipo` | 302 (100%) | 'FP' |
| `status` | 302 (100%) | 'CA' |
| `documento` | 302 (100%) | '00' |
| `numero_nf` | 302 (100%) | 'estoque' · 'ESTOQUE' |
| `lancamento` | 302 (100%) | '2024-07-18' · '2024-08-20' · '2024-08-30' |
| `emissao` | 302 (100%) | '2024-07-18 12:24:29' · '2024-08-20 12:24:29' · '2024-08-30 12:24:29' |
| `vencimento` | 302 (100%) | '2027-08-14' · '2025-01-15' · '2025-01-08' |
| `parcela` | 302 (100%) | '01/01' · '05/05' · '04/04' |
| `valor_original` | 302 (100%) | 670.7000 · 1351.9000 · 1923.8183 |
| `valor` | 302 (100%) | 670.7000 · 1351.9000 · 1923.8183 |
| `historico` | 302 (100%) | 'Entrada no estoque' · 'ENTRADA EM ESTOQUE' · 'ENTRADA NO ESTOQUE' |
| `obs` | 302 (100%) | 'Migra  o WINSIC: 2025-01-14 12:24:29' |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `unidade` — 42 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 42 (100%) | 1 · 2 · 3 |
| `descricao` | 42 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 42 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 42 (100%) | '2024-12-09 15:45:21' · '2025-01-14 12:10:18' |
| `ativo` | 42 (100%) | '1' |
| `nome` | 21 (50%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 103  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 3 (100%) | 'PA' · 'RJ' |
| `id_estado` | 3 (100%) | 14 · 19 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cest` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 · 16 |
| `id_cfop` | 3 (100%) | 289 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `icms_saida_aliquota` | 3 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 3 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 3 (100%) | 0.0000 |
| `icms_pode_desonerado` | 3 (100%) | 'NAO' |
| `pis_saida` | 3 (100%) | '07' |
| `pis_saida_aliquota` | 3 (100%) | 0.0000 |
| `cofins_saida` | 3 (100%) | '07' |
| `cofins_saida_aliquota` | 3 (100%) | 0.0000 |
| `ipi_cst` | 3 (100%) | '53' |
| `ipi_aliquota` | 3 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 3 (100%) | '999' |
| `preco_cmv` | 3 (100%) | 0.0000 |
| `datahora_alteracao` | 3 (100%) | '2024-12-09 15:45:21' · '2025-01-14 12:41:40' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '00' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 2 (67%) | 0.0000 |
| `icms_desonerado_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 2 (67%) | 0.0000 |
| `icms_st_aliquota` | 2 (67%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 2 (67%) | 0.0000 |
| `icms_isencao_aliquota` | 2 (67%) | 0.0000 |
| `icms_iva` | 2 (67%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `comissao` | 1 (100%) | 0.0000 |
| `pode_gourmet` | 1 (100%) | 'SIM' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

