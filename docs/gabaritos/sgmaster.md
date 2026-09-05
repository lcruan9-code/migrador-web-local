# Gabarito — SG Master

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sgmaster` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SG_MASTER` |
| Script de mapeamento | `2 - SG MASTER NOVO.txt` |
| Script de mapeamento | `2 - SG_MASTER.txt` |
| Script de mapeamento | `3 - SCRIPT MARIADB.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.462 |
| `produto` | 7.169 |
| `ajusteestoque` | 6.219 |
| `estoquesaldo` | 6.219 |
| `estoque` | 6.219 |
| `cest` | 1.251 |
| `cliente` | 528 |
| `fornecedor` | 144 |
| `unidade` | 70 |
| `cst` | 23 |
| `grupotributacao` | 20 |
| `categoria` | 2 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **38.328** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.462 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10462 (100%) | 1 · 2 · 3 |
| `codigo` | 10462 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 10462 (100%) | 0.0000 |
| `aliquota_internacional` | 10462 (100%) | 0.0000 |
| `aliquota_estadual` | 10462 (100%) | 0.0000 |
| `aliquota_municipal` | 10462 (100%) | 0.0000 |
| `ativo` | 10462 (100%) | '1' |
| `descricao` | 9914 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `vigenciainicio` | 9914 (95%) | '2022-03-20' · '2023-01-01' |
| `vigenciafim` | 9897 (95%) | '2022-04-30' |
| `ex` | 408 (4%) | '01' · '02' · '03' |

_Sempre vazias:_ `chave`, `versao`

### `produto` — 7.169 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7169 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 7169 (100%) | '1' · '2' · '3' |
| `id_grupotributacao` | 7169 (100%) | 5 · 8 · 19 |
| `id_categoria` | 7169 (100%) | 1 · 2 |
| `id_cfop` | 7169 (100%) | 289 · 355 |
| `id_cst` | 7169 (100%) | 15 · 22 · 14 |
| `id_ncm` | 7169 (100%) | 7265 · 7511 · 7287 |
| `id_cest` | 7169 (100%) | 12 · 1239 · 374 |
| `id_fabricante` | 7169 (100%) | 1 |
| `id_fornecedor` | 7169 (100%) | 1 · 8 · 16 |
| `id_unidade` | 7169 (100%) | 57 · 11 · 55 |
| `id_subcategoria` | 7169 (100%) | 1 |
| `id_empresa` | 7169 (100%) | 1 |
| `pode_desconto` | 7169 (100%) | 'S' |
| `pode_fracionado` | 7169 (100%) | 'S' · 'N' |
| `pode_balanca` | 7169 (100%) | 'N' |
| `pode_lote` | 7169 (100%) | 'N' |
| `pode_comissao` | 7169 (100%) | 'N' |
| `pode_lerpeso` | 7169 (100%) | 'N' |
| `pode_atualizarncm` | 7169 (100%) | 'S' |
| `datahora_cadastro` | 7169 (100%) | '2019-05-01 10:45:24' · '2019-05-01 10:52:27' · '2019-05-01 11:30:09' |
| `datahora_alteracao` | 7169 (100%) | '2024-07-04 17:36:52' · '2024-07-04 17:36:53' · '2024-07-04 17:36:54' |
| `preco_compra` | 7169 (100%) | 28.9100 · 210.0000 · 20.2000 |
| `valor_compra` | 7169 (100%) | 28.9100 · 210.0000 · 20.2000 |
| `preco_custo` | 7169 (100%) | 200.0000 · 210.0000 · 20.2000 |
| `custo_medio` | 7169 (100%) | 0.0000 · 20.2000 · 4.7000 |
| `preco_venda` | 7169 (100%) | 440.0000 · 360.0000 · 33.4500 |
| `margem_ideal` | 7169 (100%) | 0.0000 |
| `margem_lucro` | 7169 (100%) | 120.0000 · 71.4286 · 65.5941 |
| `desconto_max` | 7169 (100%) | 0.0000 |
| `preco_venda2` | 7169 (100%) | 0.0000 · 640.0000 · 75.0000 |
| `margem_lucro2` | 7169 (100%) | 0.0000 · 34.7368 · 25.7334 |
| `qtd_minimapv2` | 7169 (100%) | 0.0000 |
| `desconto_max2` | 7169 (100%) | 0.0000 |
| `preco_venda3` | 7169 (100%) | 0.0000 · 1.0000 · 10.0000 |
| `margem_lucro3` | 7169 (100%) | 0.0000 · -98.5941 · -58.8138 |
| `qtd_minimapv3` | 7169 (100%) | 0.0000 |
| `desconto_max3` | 7169 (100%) | 0.0000 |
| `preco_venda4` | 7169 (100%) | 0.0000 |
| `margem_lucro4` | 7169 (100%) | 0.0000 |
| `qtd_minimapv4` | 7169 (100%) | 0.0000 |
| `desconto_max4` | 7169 (100%) | 0.0000 |
| `preco_antigo` | 7169 (100%) | 0.0000 |
| `valor_frete` | 7169 (100%) | 0.0000 · 0.0042 · 1.5200 |
| `ipi` | 7169 (100%) | 0.0000 · 0.7783 · 0.3983 |
| `preco_promocao` | 7169 (100%) | 0.0000 |
| `comissao` | 7169 (100%) | 0.0000 |
| `comissao_valor` | 7169 (100%) | 0.0000 |
| `fidelidade_pontos` | 7169 (100%) | 0.0000 |
| `estoque` | 7169 (100%) | 99994.1300 · 0.0000 · 12.0000 |
| `estoque_minimo` | 7169 (100%) | 5.0000 · 0.0000 · 3.0000 |
| `estoque_max` | 7169 (100%) | 0.0000 · 18.0000 · 6.0000 |
| `estoque_tara` | 7169 (100%) | 0.0000 |
| `qtd_embalagem` | 7169 (100%) | 1.0000 |
| `peso_bruto` | 7169 (100%) | 0.0000 |
| `peso_liquido` | 7169 (100%) | 0.0000 |
| `tipo_produto` | 7169 (100%) | 'PRODUTO' |
| `observacoes` | 7169 (100%) | 'Migracao: 04/07/2024' |
| `rms_med` | 7169 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 7169 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 7169 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 7169 (100%) | 0.0000 |
| `comb_valorpartida` | 7169 (100%) | 0.0000 |
| `med_podeatualizar` | 7169 (100%) | 'S' |
| `med_precovendafpop` | 7169 (100%) | 0.0000 |
| `med_margemfpop` | 7169 (100%) | 0.0000 |
| `med_apresentacaofpop` | 7169 (100%) | 0.0000 |
| `trib_issaliqsaida` | 7169 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 7169 (100%) | 22.0000 · 18.0000 · 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 7169 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 7169 (100%) | 0.0000 |
| `trib_ipisaida` | 7169 (100%) | '99' |
| `trib_ipialiqsaida` | 7169 (100%) | 0.0000 |
| `trib_pissaida` | 7169 (100%) | '99' |
| `trib_pisaliqsaida` | 7169 (100%) | 0.0000 |
| `trib_cofinssaida` | 7169 (100%) | '99' |
| `trib_cofinsaliqsaida` | 7169 (100%) | 0.0000 |
| `trib_genero` | 7169 (100%) | '73' · '76' · '72' |
| `nome` | 7168 (100%) | 'PORTAS DE ENROLAR' · 'VIDRO TEMPERADO 4MM INCOLOR' · 'TELHA GALVALUME TRAP. 0,40X7000 MM IMP' |
| `referencia` | 6710 (94%) | 'FERRO' · '59042' · '5490' |
| `ativo` | 6631 (92%) | '1' |
| `codigo_barras` | 5467 (76%) | '1000000000511' · '1000000002430' · '1100000004639' |
| `origem_produto` | 2264 (32%) | '3' · '5' · '1' |
| `comb_cprodanp` | 23 (0%) | '620501001' · '620503001' · '620501002' |
| `comb_descanp` | 22 (0%) | 'CICLO OTTO' · 'TRANSMISSOES E SISTEMAS HIDRAULICOS' · 'CICLO DIESEL' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `med_precovendafpopbolsafamilia` | 2 (0%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 2 (0%) | 0.0000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 6.219 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6219 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6219 (100%) | 1 |
| `id_localestoque` | 6219 (100%) | 1 |
| `id_produto` | 6219 (100%) | 100000 · 100004 · 100007 |
| `id_usuario` | 6219 (100%) | 1 |
| `estoque_desejado` | 6219 (100%) | 99994.1300 · 12.0000 · 100.0000 |
| `estoque_antigo` | 6219 (100%) | 0.0000 |
| `diferenca` | 6219 (100%) | 99994.1300 · 12.0000 · 100.0000 |
| `data_hora` | 6219 (100%) | '2024-07-04 17:36:52' · '2024-07-04 17:36:53' · '2024-07-04 17:36:54' |
| `obs` | 6219 (100%) | 'MIGRACAO: 04/07/2024' |
| `status` | 6219 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 6.219 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6219 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6219 (100%) | 1 |
| `id_produto` | 6219 (100%) | 100000 · 100004 · 100007 |
| `id_localestoque` | 6219 (100%) | 1 |
| `quantidade` | 6219 (100%) | 99994.1300 · 12.0000 · 100.0000 |
| `datahora_alteracao` | 6219 (100%) | '2024-07-04 17:36:52' · '2024-07-04 17:36:53' · '2024-07-04 17:36:54' |

### `estoque` — 6.219 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6219 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6219 (100%) | 1 |
| `id_localestoque` | 6219 (100%) | 1 |
| `id_controle` | 6219 (100%) | 1 · 2 · 3 |
| `id_produto` | 6219 (100%) | 100000 · 100004 · 100007 |
| `quantidade` | 6219 (100%) | 99994.1300 · 12.0000 · 100.0000 |
| `data_hora` | 6219 (100%) | '2024-07-04 17:36:52' · '2024-07-04 17:36:53' · '2024-07-04 17:36:54' |
| `operacao` | 6219 (100%) | 'E' |
| `tipo` | 6219 (100%) | 'AE' |
| `descricao_tipo` | 6219 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 6219 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.251 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1251 (100%) | 1 · 2 · 3 |
| `cest` | 1251 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1251 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aÃ§o; esponjas para limpeza, polimento |

### `cliente` — 528 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 528 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 528 (100%) | '9' · '1' |
| `limite_credito` | 528 (100%) | 0.0000 · 2400.0000 |
| `tipo` | 528 (100%) | 'F' · 'J' |
| `id_pais` | 528 (100%) | 34 |
| `id_estado` | 528 (100%) | 22 · 10 · 26 |
| `id_cidade` | 528 (100%) | 51 · 541 · 535 |
| `id_estado2` | 528 (100%) | 22 · 10 · 26 |
| `id_cidade2` | 528 (100%) | 51 · 541 · 535 |
| `id_empresa` | 528 (100%) | 1 |
| `renda_emp` | 528 (100%) | 0.0000 |
| `renda_conj` | 528 (100%) | 0.0000 |
| `data_cadastro` | 528 (100%) | '2019-09-25' · '2013-05-26' · '2019-05-01' |
| `datahora_alteracao` | 528 (100%) | '2024-06-26 15:30:26' · '2024-07-04 17:37:54' · '2024-07-04 17:37:55' |
| `poupanca` | 528 (100%) | 0.0000 |
| `pode_aprazo` | 528 (100%) | 'S' |
| `pode_cartacobranca` | 528 (100%) | 'S' |
| `tabela_preco` | 528 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 528 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 528 (100%) | '(  )    -    ' |
| `avalista_renda` | 528 (100%) | 0.0000 |
| `sexo_adi` | 527 (100%) | ' ' · 'Masculino' · 'Feminino' |
| `ativo` | 526 (100%) | '1' |
| `obs` | 526 (100%) | 'TEL: \nCEL: \nFAX: \nOBS: \nMIGRADO: 04/07/2024' · 'TEL: (98)987769698\nCEL: \nFAX: \nOBS: \nMIGRADO: 04/07/202 · 'TEL: (98)99758055\nCEL: \nFAX: \nOBS: \nMIGRADO: 04/07/2024 |
| `numero_cartao` | 526 (100%) | '1' · '2' · '3' |
| `avalista_cpf` | 525 (99%) | '   .   .   -  ' |
| `avalista_fone` | 525 (99%) | '(  )    -    ' |
| `cep` | 525 (99%) | '65272-000' · '65274-000' · '65074-867' |
| `cep2` | 525 (99%) | '65272-000' · '65274-000' · '65074-867' |
| `razao_social` | 524 (99%) | 'CONSUMIDOR PADRAO' · 'JERLAN CARLOS' · 'DANIEL CLAUDIO FURTADO OLIVEIRA' |
| `nome` | 522 (99%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR PADRAO' |
| `endereco` | 507 (96%) | 'RUA TAMANDARE ' · 'RUA DO CAJUEIRO' · 'RUA 13 DE MAIO' |
| `endereco2` | 507 (96%) | 'RUA TAMANDARE ' · 'RUA DO CAJUEIRO' · 'RUA 13 DE MAIO' |
| `bairro` | 499 (95%) | 'LACERDA' · 'MONTE DOURADO' · 'NOVO' |
| `bairro2` | 499 (95%) | 'LACERDA' · 'MONTE DOURADO' · 'NOVO' |
| `numero` | 494 (94%) | '11' · '325' · 'S/N' |
| `numero2` | 494 (94%) | '11' · '325' · 'S/N' |
| `cpf_cnpj` | 454 (86%) | '00000000000' · '05484795346' · '96640650304' |
| `referencia` | 69 (13%) | 'CASA' · 'QUADRA 8 ' · 'ESQUINA DO JOAO CASTELO ' |
| `referencia2` | 69 (13%) | 'CASA' · 'QUADRA 8 ' · 'ESQUINA DO JOAO CASTELO ' |
| `nascimento_adi` | 24 (5%) | '1984-06-27' · '2018-09-26' · '2009-07-31' |
| `ie` | 21 (4%) | '123769876' · '122122917' · '126142076' |
| `rg` | 7 (1%) | '02087521379' · '352588101' · '\'' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `email_adi` | 3 (1%) | 'a cu' · 'luzinafazenda@gmail.com' · 'JOSINALDOCANTENHEDEPEREIRA@GMAIL.COM' |
| `im` | 1 (0%) | '5160200' |

_Sempre vazias:_ `isuf`, `telefone`, `tel_comercial`, `fax`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`, `bancaria_1`, `bancaria_2`
 _(+24)_

### `fornecedor` — 144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 144 (100%) | 1 · 2 · 3 |
| `id_empresa` | 144 (100%) | 1 |
| `id_estado` | 144 (100%) | 14 · 10 · 24 |
| `id_cidade` | 144 (100%) | 184 · 539 · 3620 |
| `tipo` | 144 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 144 (100%) | 'SEL' · 'Outros' |
| `nome` | 144 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `razao_social` | 144 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `fone` | 144 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 144 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 144 (100%) | '1' |
| `cnpj_cpf` | 143 (99%) | '00.000.000/0000-00' · '10.320.422/0004-40' · '58.288.358/0001-41' |
| `bairro` | 143 (99%) | 'SEM BAIRRO' · 'SAO CRISTOVAO' · 'ALTOS DO MORUMBI' |
| `obs` | 142 (99%) | 'TEL: \nCEL: \nFAX: \nOBS: \nMIGRADO: 04/07/2024' · 'TEL: 9836532241\nCEL: \nFAX: \nOBS: \nMIGRADO: 04/07/2024' · 'TEL: 1938366060\nCEL: \nFAX: \nOBS: \nMIGRADO: 04/07/2024' |
| `endereco` | 141 (98%) | 'CONTORNO BR 316' · 'ARNALDO ROQUE BRISKI' · 'AV GUAJAJARAS' |
| `cep` | 141 (98%) | '65300-000' · '13285-328' · '65055-285' |
| `ie` | 140 (97%) | '122261992' · '714011371118' · '121702677' |
| `numero` | 131 (91%) | '333' · '05' · '00000' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 70 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 70 (100%) | 1 · 2 · 3 |
| `descricao` | 70 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 70 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 70 (100%) | '2024-06-26 15:30:26' · '2024-07-04 17:36:50' |
| `ativo` | 70 (100%) | '1' |
| `nome` | 55 (79%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `grupotributacao` — 20 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20 (100%) | 1 · 2 · 3 |
| `nome` | 20 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 20 (100%) | 'PA' · 'MA' |
| `id_estado` | 20 (100%) | 14 · 10 |
| `id_ncm` | 20 (100%) | 1 |
| `id_cest` | 20 (100%) | 1 |
| `id_cst` | 20 (100%) | 14 · 15 · 17 |
| `id_cfop` | 20 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 20 (100%) | 414 |
| `id_cfop_devolucao` | 20 (100%) | 23 |
| `id_cfop_transferencia` | 20 (100%) | 311 |
| `ncm` | 20 (100%) | '00000000' |
| `icms_saida_aliquota` | 20 (100%) | 0.0000 · 18.0000 · 22.0000 |
| `icms_saida_aliquota_red_base_calc` | 20 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 20 (100%) | 0.0000 |
| `pis_saida` | 20 (100%) | '07' · '99' |
| `pis_saida_aliquota` | 20 (100%) | 0.0000 |
| `cofins_saida` | 20 (100%) | '07' · '99' |
| `cofins_saida_aliquota` | 20 (100%) | 0.0000 |
| `ipi_cst` | 20 (100%) | '53' · '99' |
| `ipi_aliquota` | 20 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 20 (100%) | '999' |
| `preco_cmv` | 20 (100%) | 0.0000 |
| `datahora_alteracao` | 20 (100%) | '2024-06-26 15:30:26' · '2024-07-04 17:40:53' |
| `ativo` | 20 (100%) | '1' |
| `genero` | 19 (95%) | '00' |
| `icms_observacao_fiscal` | 19 (95%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 19 (95%) | 0.0000 |
| `icms_pode_desonerado` | 19 (95%) | 'NAO' |
| `icms_desonerado_aliquota` | 19 (95%) | 0.0000 |
| `icms_efetivo_aliquota` | 19 (95%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 19 (95%) | 0.0000 |
| `icms_st_aliquota` | 19 (95%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 19 (95%) | 0.0000 |
| `icms_isencao_aliquota` | 19 (95%) | 0.0000 |
| `icms_iva` | 19 (95%) | 0.0000 |
| `origem` | 15 (75%) | '1' · '5' · '2' |

_Sempre vazias:_ `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'ROFE' |
| `comissao` | 2 (100%) | 0.0000 |
| `pode_gourmet` | 2 (100%) | 'SIM' · 'S' |
| `datahora_alteracao` | 2 (100%) | '2024-06-26 15:30:26' · '2024-07-04 17:36:51' |
| `ativo` | 2 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | '1' |

