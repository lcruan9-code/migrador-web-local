# Gabarito — Thunder Distribuidor

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `thunderdistribuidor` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\THUNDER DISTRIBUIDOR` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - SCRIPT EMPRESA 3.txt` |
| Script de mapeamento | `3 - CRIAR ESTRUTURA DO BANCO.txt` |
| Script de mapeamento | `4 - FINANCEIRO POR EXCEL.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.639 |
| `produto` | 6.265 |
| `ajusteestoque` | 2.360 |
| `estoquesaldo` | 2.360 |
| `estoque` | 2.360 |
| `fornecedor` | 1.428 |
| `cliente` | 1.428 |
| `cest` | 1.266 |
| `pagar` | 1.225 |
| `fabricante` | 1.172 |
| `receber` | 482 |
| `subcategoria` | 377 |
| `unidade` | 38 |
| `cst` | 23 |
| `grupotributacao` | 21 |
| `categoria` | 16 |
| `pagamento` | 15 |
| **TOTAL** | **31.475** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.639 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10639 (100%) | 1 · 2 · 3 |
| `codigo` | 10639 (100%) | '00000000' · '02012010' · '02012020' |
| `aliquota_nacional` | 10639 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10639 (100%) | 6.2000 · 17.5100 · 17.8700 |
| `aliquota_estadual` | 10639 (100%) | 0.0000 · 12.0000 · 17.0000 |
| `aliquota_municipal` | 10639 (100%) | 0.0000 |
| `ativo` | 10639 (100%) | '1' |
| `vigenciainicio` | 10593 (100%) | '2024-09-20' |
| `vigenciafim` | 10593 (100%) | '2024-10-31' |
| `chave` | 10593 (100%) | 'AB35A7' |
| `versao` | 10593 (100%) | '24.2.C' |
| `descricao` | 10138 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '01' · '02' |

### `produto` — 6.265 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6265 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 6265 (100%) | '101' · '102' · '103' |
| `nome` | 6265 (100%) | 'AC ACEM BOVINO KG' · 'AC ALCATRA BOVINO KG' · 'AC PANCETA SUINA PERDIGAO NA BRASA KG' |
| `descricao` | 6265 (100%) | 'AC ACEM BOVINO KG' · 'AC ALCATRA BOVINO KG' · 'AC PANC SUINA PERD NA BRASA KG' |
| `id_grupotributacao` | 6265 (100%) | 4 · 7 · 2 |
| `id_categoria` | 6265 (100%) | 2 · 6 · 7 |
| `id_cfop` | 6265 (100%) | 289 · 355 |
| `id_cst` | 6265 (100%) | 1 · 9 · 3 |
| `id_ncm` | 6265 (100%) | 4 · 7 · 15 |
| `id_cest` | 6265 (100%) | 1 · 2 |
| `id_fabricante` | 6265 (100%) | 420 · 806 · 937 |
| `id_fornecedor` | 6265 (100%) | 1 |
| `id_unidade` | 6265 (100%) | 9 · 1 · 10 |
| `id_subcategoria` | 6265 (100%) | 1 · 289 · 243 |
| `id_empresa` | 6265 (100%) | 1 |
| `pode_desconto` | 6265 (100%) | 'S' |
| `pode_fracionado` | 6265 (100%) | 'N' · 'S' |
| `pode_balanca` | 6265 (100%) | 'N' · 'S' |
| `pode_lote` | 6265 (100%) | 'N' |
| `pode_comissao` | 6265 (100%) | 'S' |
| `pode_lerpeso` | 6265 (100%) | 'N' |
| `pode_atualizarncm` | 6265 (100%) | 'S' |
| `datahora_cadastro` | 6265 (100%) | '2024-11-29 17:38:40' |
| `datahora_alteracao` | 6265 (100%) | '2024-11-29 17:38:41' |
| `preco_compra` | 6265 (100%) | 27.0000 · 0.0000 · 30.0000 |
| `valor_compra` | 6265 (100%) | 27.0000 · 0.0000 · 30.0000 |
| `preco_custo` | 6265 (100%) | 27.0000 · 0.0000 · 30.0000 |
| `custo_medio` | 6265 (100%) | 175.6050 · 0.0000 · 40.3500 |
| `preco_venda` | 6265 (100%) | 32.4900 · 34.9900 · 23.6900 |
| `margem_ideal` | 6265 (100%) | 0.0000 |
| `margem_lucro` | 6265 (100%) | 20.3300 · 0.0000 · 33.3000 |
| `desconto_max` | 6265 (100%) | 3.0000 · 0.0000 · 5.0000 |
| `preco_venda2` | 6265 (100%) | 31.9900 · 26.2200 · 22.7900 |
| `margem_lucro2` | 6265 (100%) | 18.4800 · 0.0000 · 25.0700 |
| `qtd_minimapv2` | 6265 (100%) | 0.0000 |
| `desconto_max2` | 6265 (100%) | 3.0000 · 0.0000 · 5.0000 |
| `preco_venda3` | 6265 (100%) | 33.5900 · 27.5300 · 23.9300 |
| `margem_lucro3` | 6265 (100%) | 24.4100 · 0.0000 · 31.3300 |
| `qtd_minimapv3` | 6265 (100%) | 0.0000 |
| `desconto_max3` | 6265 (100%) | 3.0000 · 0.0000 · 5.0000 |
| `preco_venda4` | 6265 (100%) | 0.0000 |
| `margem_lucro4` | 6265 (100%) | 0.0000 |
| `qtd_minimapv4` | 6265 (100%) | 0.0000 |
| `desconto_max4` | 6265 (100%) | 3.0000 · 0.0000 · 5.0000 |
| `preco_antigo` | 6265 (100%) | 0.0000 |
| `valor_frete` | 6265 (100%) | 0.0000 |
| `ipi` | 6265 (100%) | 0.0000 |
| `preco_promocao` | 6265 (100%) | 0.0000 |
| `comissao` | 6265 (100%) | 0.0000 |
| `comissao_valor` | 6265 (100%) | 0.0000 |
| `fidelidade_pontos` | 6265 (100%) | 0.0000 |
| `estoque` | 6265 (100%) | 23.0000 · 0.0000 · 0.0980 |
| `estoque_minimo` | 6265 (100%) | 0.0000 |
| `estoque_max` | 6265 (100%) | 0.0000 |
| `estoque_tara` | 6265 (100%) | 0.0000 |
| `qtd_embalagem` | 6265 (100%) | 1.0000 |
| `peso_bruto` | 6265 (100%) | 0.0000 |
| `peso_liquido` | 6265 (100%) | 0.0000 |
| `tipo_produto` | 6265 (100%) | 'PRODUTO' |
| `ativo` | 6265 (100%) | '1' |
| `observacoes` | 6265 (100%) | '\nPRODUTO DE MIGRACAO: 2024-11-29 17:39:26' |
| `rms_med` | 6265 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 6265 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 6265 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 6265 (100%) | 0.0000 |
| `comb_valorpartida` | 6265 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 6265 (100%) | 0.0000 |
| `med_podeatualizar` | 6265 (100%) | 'S' |
| `med_precovendafpop` | 6265 (100%) | 0.0000 |
| `med_margemfpop` | 6265 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 6265 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 6265 (100%) | 0.0000 |
| `med_apresentacaofpop` | 6265 (100%) | 0.0000 |
| `trib_issaliqsaida` | 6265 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 6265 (100%) | 12.0000 · 19.0000 · 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 6265 (100%) | 0.0000 · 41.6700 · 58.8200 |
| `trib_icmsfcpaliq` | 6265 (100%) | 0.0000 |
| `trib_ipialiqsaida` | 6265 (100%) | 0.0000 |
| `trib_pissaida` | 6265 (100%) | '06' · '99' · '01' |
| `trib_pisaliqsaida` | 6265 (100%) | 0.0000 · 1.6500 |
| `trib_cofinssaida` | 6265 (100%) | '06' · '99' · '01' |
| `trib_cofinsaliqsaida` | 6265 (100%) | 0.0000 · 7.6000 |
| `trib_genero` | 6265 (100%) | '02' · '16' · '05' |
| `trib_ipisaida` | 5693 (91%) | '99' · '53' |
| `codigo_barras` | 5588 (89%) | '7898040080136' · '7891515194864' · '7891164007171' |
| `referencia` | 98 (2%) | '751320659347' · '7898302291696' · '7899789701693' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 2.360 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2360 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2360 (100%) | 1 |
| `id_localestoque` | 2360 (100%) | 1 |
| `id_produto` | 2360 (100%) | 100000 · 100009 · 100010 |
| `id_usuario` | 2360 (100%) | 1 |
| `estoque_desejado` | 2360 (100%) | 23.0000 · 0.0980 · 12.8060 |
| `estoque_antigo` | 2360 (100%) | 0.0000 |
| `diferenca` | 2360 (100%) | 23.0000 · 0.0980 · 12.8060 |
| `data_hora` | 2360 (100%) | '2024-11-29 17:39:55' |
| `obs` | 2360 (100%) | 'MIGRACAO' |
| `status` | 2360 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 2.360 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2360 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2360 (100%) | 1 |
| `id_produto` | 2360 (100%) | 100000 · 100009 · 100010 |
| `id_localestoque` | 2360 (100%) | 1 |
| `quantidade` | 2360 (100%) | 23.0000 · 0.0980 · 12.8060 |
| `datahora_alteracao` | 2360 (100%) | '2024-11-29 17:39:55' |

### `estoque` — 2.360 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2360 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2360 (100%) | 1 |
| `id_localestoque` | 2360 (100%) | 1 |
| `id_controle` | 2360 (100%) | 1 · 2 · 3 |
| `id_produto` | 2360 (100%) | 100000 · 100009 · 100010 |
| `quantidade` | 2360 (100%) | 23.0000 · 0.0980 · 12.8060 |
| `data_hora` | 2360 (100%) | '2024-11-29 17:39:55' |
| `operacao` | 2360 (100%) | 'E' |
| `tipo` | 2360 (100%) | 'AE' |
| `descricao_tipo` | 2360 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2360 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fornecedor` — 1.428 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1428 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1428 (100%) | 1 |
| `id_estado` | 1428 (100%) | 14 · 9 · 7 |
| `id_cidade` | 1428 (100%) | 184 · 5458 · 5564 |
| `tipo` | 1428 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 1428 (100%) | 'SEL' · 'Outros' |
| `nome` | 1428 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'TIERTE COMERCIAL DE ALIMENTOS LTDA' |
| `razao_social` | 1428 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'TIERTE COMERCIAL DE ALIMENTOS LTDA' |
| `fone` | 1428 (100%) | '(  )     -   ' · '(62)99615-7573' · '(62)99667-0463' |
| `fax` | 1428 (100%) | '(  )     -   ' · '(  )     -    ' · '(62)9ERON-DINA' |
| `cnpj_cpf` | 1427 (100%) | '00.000.000/0000-00' · '10.284.986/0001-22' · '48.169.883/0001-94' |
| `codigo` | 1426 (100%) | '1' · '2' · '3' |
| `obs` | 1426 (100%) | 'Fone: (62)99615-7573\nFax: \nCel: ' · 'Fone: (62)99667-0463\nFax: \nCel: ' · 'Fone: (62)99880-2499\nFax: \nCel: ' |
| `ie` | 1425 (100%) | '10.786.121-6' · '109736214' · '109091590' |
| `ativo` | 1412 (99%) | '1' |
| `bairro` | 1377 (96%) | 'SEM BAIRRO' · 'BUENOS AIRES' · 'SAO JOSE' |
| `cep` | 1375 (96%) | '73900000' · '00000000' · '73890000' |
| `endereco` | 1346 (94%) | 'RUA RIO DA PRATA QD 18 LT 10' · 'RUA RIO DA PRATA QUADRA 18 LOTE 10 LOJA 01' · 'RUA 02, N 01, QUADRA03 LOTE 03 CASA 02' |
| `numero` | 1095 (77%) | 'S N' · '01' · '3' |
| `email_site` | 326 (23%) | 'tiertecomercialal@gmail.com' · 'tiertesupermercado@gmail.com' · 'jnrsomavilla@yahoo.com.br' |

_Sempre vazias:_ `id_planocontas`

### `cliente` — 1.428 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1428 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1428 (100%) | '9' · '1' |
| `nome` | 1428 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'TIERTE COMERCIAL DE ALIMENTOS LTDA' |
| `limite_credito` | 1428 (100%) | 0.0000 · 1000.0000 · 30000.0000 |
| `tipo` | 1428 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 1428 (100%) | 34 · 78 |
| `id_estado` | 1428 (100%) | 22 · 9 · 28 |
| `id_cidade` | 1428 (100%) | 51 · 5458 · 5565 |
| `id_estado2` | 1428 (100%) | 22 · 9 · 28 |
| `id_cidade2` | 1428 (100%) | 51 · 5458 · 5565 |
| `id_empresa` | 1428 (100%) | 1 |
| `renda_emp` | 1428 (100%) | 0.0000 |
| `renda_conj` | 1428 (100%) | 0.0000 |
| `data_cadastro` | 1428 (100%) | '2019-09-25' · '2024-02-16' · '2024-11-29' |
| `datahora_alteracao` | 1428 (100%) | '2024-10-16 08:26:10' · '2024-11-29 17:38:22' · '2024-11-29 17:44:49' |
| `poupanca` | 1428 (100%) | 0.0000 |
| `pode_aprazo` | 1428 (100%) | 'S' |
| `pode_cartacobranca` | 1428 (100%) | 'S' |
| `tabela_preco` | 1428 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1428 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1428 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 1428 (100%) | 0.0000 |
| `cpf_cnpj` | 1427 (100%) | '00000000000' · '10284986000122' · '48169883000194' |
| `razao_social` | 1426 (100%) | 'TIERTE COMERCIAL DE ALIMENTOS LTDA' · 'PEREIRA TIERTE COMERCIAL DE ALIMENTOS LTDA' · 'SUPERMERCADO TIERTE LTDA' |
| `obs` | 1426 (100%) | 'Fone: (62)99615-7573\nFax: \nCel: ' · 'Fone: (62)99667-0463\nFax: \nCel: ' · 'Fone: (62)99880-2499\nFax: \nCel: ' |
| `numero_cartao` | 1426 (100%) | '1' · '2' · '3' |
| `avalista_cpf` | 1425 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1425 (100%) | '(  )    -    ' |
| `ativo` | 1412 (99%) | '1' |
| `cep` | 1375 (96%) | '73900000' · '00000000' · '73890000' |
| `bairro` | 1375 (96%) | 'BUENOS AIRES' · 'SAO JOSE' · 'BAIRRO' |
| `endereco` | 1346 (94%) | 'RUA RIO DA PRATA QD 18 LT 10' · 'RUA RIO DA PRATA QUADRA 18 LOTE 10 LOJA 01' · 'RUA 02, N 01, QUADRA03 LOTE 03 CASA 02' |
| `numero` | 1258 (88%) | 'SN' · 'S N' · '01' |
| `telefone` | 1089 (76%) | '(62)99615-7573' · '(62)99667-0463' · '(62)99880-2499' |
| `rg` | 907 (64%) | 'ISENTO' · '57344412' · '111737710' |
| `endereco2` | 717 (50%) | 'RUA RIO DA PRATA QD 18 LT 10' · 'RUA RIO PRATA QUADRA18                  LOTE  10' · 'RUA 02 QUADRA03 LOTE  03' |
| `bairro2` | 717 (50%) | 'BUENOS AIRES' · 'SAO JOSE' · 'VALE DO AMANHECER' |
| `avalista_endereco` | 717 (50%) | 'RUA RIO DA PRATA QD 18 LT 10' · 'RUA RIO PRATA QUADRA18                  LOTE  10' · 'RUA 02 QUADRA03 LOTE  03' |
| `avalista_bairro` | 717 (50%) | 'BUENOS AIRES' · 'SAO JOSE' · 'VALE DO AMANHECER' |
| `cep2` | 716 (50%) | '73900000' · '47655000' · '73970000' |
| `avalista_cep` | 716 (50%) | '73900000' · '47655000' · '73970000' |
| `numero2` | 688 (48%) | 'S/N' · '1' · '3' |
| `avalista_numero` | 687 (48%) | 'S/N' · '1' · '3' |
| `ie` | 518 (36%) | '10.786.121 6' · '109736214' · '109091590' |
| `avalista_nome` | 380 (27%) | 'TIERTE' · 'RAIMUNDO JARBAS' · 'ELENICE' |
| `email_adi` | 326 (23%) | 'tiertecomercialal@gmail.com' · 'tiertesupermercado@gmail.com' · 'jnrsomavilla@yahoo.com.br' |
| `apelido_adi` | 79 (6%) | 'RAIMUNDO JARBAS' · 'RONIELE' · 'IMPERIO DA CARNE' |
| `tel_comercial` | 18 (1%) | '(62)99625-6800' · '(62)99948-3567' · '(99)96664-9700' |
| `orgao` | 18 (1%) | 'SSP' · 'PC' · 'DGPC' |
| `emissao` | 6 (0%) | '2016-11-21' · '2023-07-26' · '2022-07-22' |
| `sexo_adi` | 5 (0%) | ' ' |
| `estcivil_adi` | 5 (0%) | ' ' |
| `fax` | 3 (0%) | '(62)9ERON-DINA' · '(62)93481-2317' · '(62)94881-1662' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `referencia2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`, `bancaria_1`, `bancaria_2`
 _(+17)_

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '2804300' · '0100100' |
| `ncm` | 1266 (100%) | '00000000' · '42029200' · '38151210' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Outros artefatos, de folhas de plasticos ou matarias taxtei · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `pagar` — 1.225 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1225 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1225 (100%) | 1 |
| `id_empresa` | 1225 (100%) | 1 · 2 |
| `id_pagamento` | 1225 (100%) | 46 |
| `id_planocontas` | 1225 (100%) | 108 |
| `id_fornecedor` | 1225 (100%) | 1351 · 1324 · 1118 |
| `id_contamovimento` | 1225 (100%) | 1 |
| `tipo` | 1225 (100%) | 'FP' |
| `status` | 1225 (100%) | 'CA' |
| `documento` | 1225 (100%) | '00' |
| `lancamento` | 1225 (100%) | '2024-07-29' · '2024-09-24' · '2024-09-22' |
| `emissao` | 1225 (100%) | '2024-07-29 17:34:41' · '2024-09-24 17:34:41' · '2024-09-22 17:34:41' |
| `vencimento` | 1225 (100%) | '2024-09-29' · '2024-08-29' · '2024-10-22' |
| `parcela` | 1225 (100%) | '1/1' |
| `valor_original` | 1225 (100%) | 1312.0000 · 1532.8000 · 930.0000 |
| `valor` | 1225 (100%) | 1312.0000 · 1532.8000 · 930.0000 |
| `valor_desc` | 1225 (100%) | 0.0000 |
| `valor_pag` | 1225 (100%) | 0.0000 |
| `juros_pag` | 1225 (100%) | 0.0000 |
| `multa_pag` | 1225 (100%) | 0.0000 |
| `multa` | 1225 (100%) | 0.0000 |
| `juros` | 1225 (100%) | 0.0000 |
| `historico` | 1225 (100%) | 'Migracao: 2024-11-29' |
| `valor_arec` | 1225 (100%) | 1312.0000 · 1532.8000 · 930.0000 |
| `obs` | 1225 (100%) | 'Fornecedor: WMS SUPERMERCADOS DO BRASIL LTDA. (Cod:2184)\nC |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fabricante` — 1.172 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1172 (100%) | 1 · 2 · 3 |
| `nome` | 1172 (100%) | 'PADRAO' · '29' · '3BICAS' |
| `datahora_alteracao` | 1172 (100%) | '2024-10-16 08:26:10' · '2024-11-29 16:41:56' |
| `ativo` | 1172 (100%) | '1' |

### `receber` — 482 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 482 (100%) | 1 · 2 · 3 |
| `id_empresa` | 482 (100%) | 1 |
| `id_cliente` | 482 (100%) | 5 · 283 · 399 |
| `id_usuario` | 482 (100%) | 1 |
| `id_cobrador` | 482 (100%) | 1 |
| `id_vendedor` | 482 (100%) | 1 |
| `id_operador` | 482 (100%) | 1 |
| `id_pagamento` | 482 (100%) | 6 |
| `id_planocontas` | 482 (100%) | 28 |
| `id_contamovimento` | 482 (100%) | 1 |
| `tipo` | 482 (100%) | 'FD' |
| `status` | 482 (100%) | 'CA' |
| `documento` | 482 (100%) | '1245' · '268' · '01' |
| `n_documento` | 482 (100%) | '617' · '618' · '7652' |
| `lancamento` | 482 (100%) | '2024-03-06' · '2024-08-23' · '2024-05-21' |
| `emissao` | 482 (100%) | '2024-03-06 07:55:16' · '2024-04-30 11:56:11' · '2024-05-21 13:05:41' |
| `vencimento` | 482 (100%) | '2024-03-15' · '2024-04-14' · '2024-06-14' |
| `parcela` | 482 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 482 (100%) | 25.0000 · 942.8500 · 2174.6200 |
| `valor_rec` | 482 (100%) | 0.0000 |
| `juros_rec` | 482 (100%) | 0.0000 |
| `multa_rec` | 482 (100%) | 0.0000 |
| `retencao_rec` | 482 (100%) | 0.0000 |
| `valor_arec` | 482 (100%) | 0.0000 |
| `valor_desconto` | 482 (100%) | 0.0000 |
| `historico` | 482 (100%) | 'MigraÃ§Ã£o: 2024-11-29' |
| `obs` | 482 (100%) | 'Obs: \nNota Fiscal: 1245\nPAG: BOLETO BANCO BRASIL' · 'Obs: \nNota Fiscal: 268\nPAG: BOLETO BANCO BRASIL' · 'Obs: VENDA IMPORTADA DE OUTRO SISTEMA.\nNota Fiscal: 01\nPA |

_Sempre vazias:_ `id_convenio`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `subcategoria` — 377 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 377 (100%) | 1 · 2 · 3 |
| `id_categoria` | 377 (100%) | 1 |
| `nome` | 377 (100%) | 'PADRAO' · 'A VACUO' · 'ABACATE' |
| `datahora_alteracao` | 377 (100%) | '2024-10-16 08:26:10' · '2024-11-29 16:44:47' |
| `ativo` | 377 (100%) | 1 |

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 38 (100%) | '2024-10-16 08:26:10' · '2024-11-29 16:52:14' |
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

### `grupotributacao` — 21 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21 (100%) | 1 · 2 · 3 |
| `nome` | 21 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGEM |
| `uf` | 21 (100%) | 'PA' · 'GO' |
| `id_estado` | 21 (100%) | 14 · 9 |
| `id_ncm` | 21 (100%) | 1 |
| `id_cest` | 21 (100%) | 1 |
| `id_cst` | 21 (100%) | 14 · 1 · 3 |
| `id_cfop` | 21 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 21 (100%) | 414 |
| `id_cfop_devolucao` | 21 (100%) | 23 |
| `id_cfop_transferencia` | 21 (100%) | 311 |
| `ncm` | 21 (100%) | '00000000' |
| `icms_saida_aliquota` | 21 (100%) | 0.0000 · 19.0000 · 21.0000 |
| `icms_saida_aliquota_red_base_calc` | 21 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 21 (100%) | 0.0000 |
| `icms_pode_desonerado` | 21 (100%) | 'NAO' |
| `pis_saida` | 21 (100%) | '07' · '01' · '04' |
| `pis_saida_aliquota` | 21 (100%) | 0.0000 · 1.6500 |
| `cofins_saida` | 21 (100%) | '07' · '01' · '04' |
| `cofins_saida_aliquota` | 21 (100%) | 0.0000 · 7.6000 |
| `ipi_cst` | 21 (100%) | '53' · '99' |
| `ipi_aliquota` | 21 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 21 (100%) | '999' |
| `preco_cmv` | 21 (100%) | 0.0000 |
| `datahora_alteracao` | 21 (100%) | '2024-10-16 08:26:10' · '2024-11-29 17:40:21' |
| `ativo` | 21 (100%) | '1' |
| `genero` | 20 (95%) | '00' |
| `icms_observacao_fiscal` | 20 (95%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 20 (95%) | 0.0000 |
| `icms_desonerado_aliquota` | 20 (95%) | 0.0000 |
| `icms_efetivo_aliquota` | 20 (95%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 20 (95%) | 0.0000 |
| `icms_st_aliquota` | 20 (95%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 20 (95%) | 0.0000 |
| `icms_isencao_aliquota` | 20 (95%) | 0.0000 |
| `icms_iva` | 20 (95%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `nome` | 16 (100%) | 'PADRAO' · 'ACOUGUE' · 'BAZAR' |
| `comissao` | 16 (100%) | 0.0000 |
| `pode_gourmet` | 16 (100%) | 'SIM' |
| `datahora_alteracao` | 16 (100%) | '2024-10-16 08:26:10' · '2024-11-29 16:43:17' |
| `ativo` | 16 (100%) | 1 |

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-10-16 08:26:10' |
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

