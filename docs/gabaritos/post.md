# Gabarito — POST

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `post` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\POST` |
| Script de mapeamento | `LicenseKey.txt` |
| Script de mapeamento | `SCRIPT EXCEL.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.510 |
| `receber` | 9.487 |
| `cliente` | 2.079 |
| `pagar` | 1.709 |
| `cest` | 1.266 |
| `produto` | 797 |
| `ajusteestoque` | 390 |
| `estoquesaldo` | 390 |
| `estoque` | 390 |
| `fornecedor` | 98 |
| `grupotributacao` | 85 |
| `fabricante` | 66 |
| `unidade` | 43 |
| `cst` | 23 |
| `categoria` | 7 |
| `subcategoria` | 1 |
| **TOTAL** | **27.341** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.510 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10510 (100%) | 1 · 2 · 3 |
| `codigo` | 10510 (100%) | '00000000' · '02032900' · '02071300' |
| `aliquota_nacional` | 10510 (100%) | 13.4500 · 14.4500 · 0.0000 |
| `aliquota_internacional` | 10510 (100%) | 15.4500 · 18.7500 · 18.0800 |
| `aliquota_estadual` | 10510 (100%) | 17.0000 · 12.0000 · 7.0000 |
| `aliquota_municipal` | 10510 (100%) | 0.0000 |
| `ativo` | 10510 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10435 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '02' · '05' |

### `receber` — 9.487 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9487 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9487 (100%) | 1 |
| `id_cliente` | 9487 (100%) | 1068 · 324 · 175 |
| `id_usuario` | 9487 (100%) | 1 |
| `id_cobrador` | 9487 (100%) | 1 |
| `id_vendedor` | 9487 (100%) | 1 |
| `id_operador` | 9487 (100%) | 1 |
| `id_pagamento` | 9487 (100%) | 6 |
| `id_planocontas` | 9487 (100%) | 29 |
| `id_contamovimento` | 9487 (100%) | 1 |
| `id_convenio` | 9487 (100%) | 1 |
| `tipo` | 9487 (100%) | 'FD' |
| `status` | 9487 (100%) | 'CA' |
| `documento` | 9487 (100%) | '00' |
| `lancamento` | 9487 (100%) | '2023-01-30' · '2023-02-07' · '2023-02-28' |
| `emissao` | 9487 (100%) | '2023-01-30 16:54:33' · '2023-02-07 16:54:33' · '2023-02-28 16:54:33' |
| `vencimento` | 9487 (100%) | '2023-02-16' · '2023-02-23' · '2023-03-06' |
| `parcela` | 9487 (100%) | '1/1' |
| `valor_original` | 9487 (100%) | 1123.5100 · 991.1200 · 852.3200 |
| `valor_rec` | 9487 (100%) | 0.0000 |
| `juros_rec` | 9487 (100%) | 0.0000 |
| `multa_rec` | 9487 (100%) | 0.0000 |
| `retencao_rec` | 9487 (100%) | 0.0000 |
| `valor_arec` | 9487 (100%) | 0.0000 |
| `valor_desconto` | 9487 (100%) | 0.0000 |
| `obs` | 9487 (100%) | 'MIGRACAO POST: 2025-11-11 16:54:33' |
| `n_documento` | 8906 (94%) | '5177' · '5407' · '6023' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cliente` — 2.079 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2079 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 2079 (100%) | '9' · '1' |
| `nome` | 2079 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · '57.111.012 ANA PAULA SILVA DA SILVA' |
| `limite_credito` | 2079 (100%) | 0.0000 |
| `ativo` | 2079 (100%) | '1' |
| `tipo` | 2079 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 2079 (100%) | 34 · 78 |
| `id_estado` | 2079 (100%) | 22 · 21 · 17 |
| `id_cidade` | 2079 (100%) | 51 · 5011 · 5018 |
| `id_estado2` | 2079 (100%) | 22 · 21 · 17 |
| `id_cidade2` | 2079 (100%) | 51 · 5011 · 5018 |
| `id_empresa` | 2079 (100%) | 1 |
| `renda_emp` | 2079 (100%) | 0.0000 |
| `renda_conj` | 2079 (100%) | 0.0000 |
| `data_cadastro` | 2079 (100%) | '2019-09-25' · '2025-11-11' |
| `datahora_alteracao` | 2079 (100%) | '2025-10-03 14:18:51' · '2025-11-11 16:58:26' · '2025-11-11 16:59:59' |
| `poupanca` | 2079 (100%) | 0.0000 |
| `pode_aprazo` | 2079 (100%) | 'S' |
| `pode_cartacobranca` | 2079 (100%) | 'S' |
| `tabela_preco` | 2079 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 2079 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 2079 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 2079 (100%) | 0.0000 |
| `avalista_cpf` | 2078 (100%) | '   .   .   -  ' |
| `avalista_fone` | 2078 (100%) | '(  )    -    ' |
| `obs` | 2077 (100%) | 'TELEFONE: \nMIGRAÃÃO POST' · 'TELEFONE: 994623766\nMIGRAÃÃO POST' · 'TELEFONE: 51994626769\nMIGRAÃÃO POST' |
| `numero_cartao` | 2077 (100%) | '2398' · '2397' · '2396' |
| `numero` | 2067 (99%) | 'SN' · '52' · '63' |
| `bairro` | 2040 (98%) | 'NEOPOLIS' · 'RUBEM BERTA' · 'VL CRUZEIRO' |
| `cpf_cnpj` | 2031 (98%) | '00000000000' · '57111012000100' · '20266264000107' |
| `cep` | 1917 (92%) | '94100350' · '91250650' · '94065350' |
| `razao_social` | 1808 (87%) | 'RESTAURANTE FIGUEIRAS LTDA' · '24 HORAS' · 'MERCADO LISI' |
| `telefone` | 1074 (52%) | '(51)99462-3766' · '(51)99462-6769' · '(51)99915-3068' |
| `ie` | 972 (47%) | '8003870591' · '964063824' · '570397243' |
| `rg` | 88 (4%) | 'ISENTO' · 'INSETO' · '9033201551' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `endereco`, `referencia`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `pagar` — 1.709 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1709 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1709 (100%) | 1 |
| `id_empresa` | 1709 (100%) | 1 |
| `id_pagamento` | 1709 (100%) | 46 |
| `id_planocontas` | 1709 (100%) | 108 |
| `id_fornecedor` | 1709 (100%) | 80 · 93 · 63 |
| `id_contamovimento` | 1709 (100%) | 1 |
| `tipo` | 1709 (100%) | 'FP' |
| `status` | 1709 (100%) | 'CA' |
| `lancamento` | 1709 (100%) | '2024-07-29' · '2022-12-13' · '2022-12-02' |
| `emissao` | 1709 (100%) | '2024-07-29 00:00:00' · '2022-12-13 00:00:00' · '2022-12-02 00:00:00' |
| `vencimento` | 1709 (100%) | '2021-08-17' · '2022-01-05' · '2022-01-06' |
| `parcela` | 1709 (100%) | '1/1' |
| `valor_original` | 1709 (100%) | 1423.3000 · 333.3300 · 1057.3300 |
| `valor` | 1709 (100%) | 1423.3000 · 333.3300 · 1057.3300 |
| `valor_desc` | 1709 (100%) | 0.0000 |
| `valor_pag` | 1709 (100%) | 0.0000 |
| `juros_pag` | 1709 (100%) | 0.0000 |
| `multa_pag` | 1709 (100%) | 0.0000 |
| `multa` | 1709 (100%) | 0.0000 |
| `juros` | 1709 (100%) | 0.0000 |
| `valor_arec` | 1709 (100%) | 0.0000 |
| `obs` | 1709 (100%) | 'MIGRACAO POST:  2025-11-11 16:55:00' |
| `documento` | 1068 (62%) | '13569' · '14308' · '53887' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '1711500' · '0100100' |
| `ncm` | 1266 (100%) | '00000000' · '22029900' · '38151210' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Bebidas alimentares prontas a base de soja, leite ou cacau, · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `produto` — 797 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 797 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 797 (100%) | '1762' · '1442' · '1514' |
| `nome` | 797 (100%) | 'BATATA COOLMIND 7X2KG' · 'BATATA PALITO CONG 30X400GR-AURORA' · 'BATATA PALITO CONG 7X2KG NOBRE' |
| `id_grupotributacao` | 797 (100%) | 58 · 9 · 4 |
| `id_categoria` | 797 (100%) | 3 · 4 · 1 |
| `id_cfop` | 797 (100%) | 355 · 289 |
| `id_cst` | 797 (100%) | 9 · 2 · 15 |
| `id_ncm` | 797 (100%) | 51 · 7 · 2 |
| `id_cest` | 797 (100%) | 1 · 2 |
| `id_fabricante` | 797 (100%) | 1 · 6 · 37 |
| `id_fornecedor` | 797 (100%) | 47 · 1 · 49 |
| `id_unidade` | 797 (100%) | 43 · 42 · 41 |
| `id_subcategoria` | 797 (100%) | 1 |
| `id_empresa` | 797 (100%) | 1 |
| `pode_desconto` | 797 (100%) | 'S' |
| `pode_fracionado` | 797 (100%) | 'N' · 'S' |
| `pode_balanca` | 797 (100%) | 'N' · 'S' |
| `pode_lote` | 797 (100%) | 'N' |
| `pode_comissao` | 797 (100%) | 'S' |
| `pode_lerpeso` | 797 (100%) | 'N' |
| `pode_atualizarncm` | 797 (100%) | 'S' |
| `pode_producao_propria` | 797 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 797 (100%) | '2025-11-11 17:23:27' |
| `datahora_alteracao` | 797 (100%) | '2025-11-11 17:23:27' · '2025-11-11 17:31:38' |
| `preco_compra` | 797 (100%) | 8.9900 · 6.4400 · 19.8000 |
| `valor_compra` | 797 (100%) | 8.9900 · 6.4400 · 19.8000 |
| `preco_custo` | 797 (100%) | 8.9900 · 6.4400 · 19.8000 |
| `custo_medio` | 797 (100%) | 0.0000 |
| `preco_pmc` | 797 (100%) | 0.0000 |
| `preco_venda` | 797 (100%) | 25.9900 · 7.9900 · 26.9900 |
| `margem_ideal` | 797 (100%) | 0.0000 |
| `margem_lucro` | 797 (100%) | 189.1000 · 24.0700 · 36.3100 |
| `desconto_max` | 797 (100%) | 0.0000 |
| `preco_venda2` | 797 (100%) | 0.0000 · 8.2900 · 3.0000 |
| `margem_lucro2` | 797 (100%) | 0.0000 · 1.2700 · 131.2100 |
| `qtd_minimapv2` | 797 (100%) | 0.0000 |
| `desconto_max2` | 797 (100%) | 0.0000 |
| `preco_venda3` | 797 (100%) | 0.0000 |
| `margem_lucro3` | 797 (100%) | 0.0000 |
| `qtd_minimapv3` | 797 (100%) | 0.0000 |
| `desconto_max3` | 797 (100%) | 0.0000 |
| `preco_venda4` | 797 (100%) | 0.0000 |
| `margem_lucro4` | 797 (100%) | 0.0000 |
| `qtd_minimapv4` | 797 (100%) | 0.0000 |
| `desconto_max4` | 797 (100%) | 0.0000 |
| `preco_antigo` | 797 (100%) | 0.0000 |
| `valor_frete` | 797 (100%) | 0.0000 |
| `ipi` | 797 (100%) | 0.0000 |
| `preco_promocao` | 797 (100%) | 0.0000 |
| `comissao` | 797 (100%) | 0.0000 |
| `comissao_valor` | 797 (100%) | 0.0000 |
| `fidelidade_pontos` | 797 (100%) | 0.0000 |
| `estoque` | 797 (100%) | 0.0000 · 247.0000 · 123.0000 |
| `estoque_minimo` | 797 (100%) | 0.0000 |
| `estoque_max` | 797 (100%) | 0.0000 |
| `estoque_tara` | 797 (100%) | 0.0000 |
| `qtd_embalagem` | 797 (100%) | 1.0000 |
| `peso_bruto` | 797 (100%) | 0.0000 |
| `peso_liquido` | 797 (100%) | 0.0000 |
| `tipo_produto` | 797 (100%) | 'PRODUTO' |
| `ativo` | 797 (100%) | '1' |
| `observacoes` | 797 (100%) | '\nPRODUTO DE MIGRACAO: 2025-11-11 17:23:30' |
| `rms_med` | 797 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 797 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 797 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 797 (100%) | 0.0000 |
| `comb_valorpartida` | 797 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 797 (100%) | 0.0000 |
| `med_podeatualizar` | 797 (100%) | 'S' |
| `med_precovendafpop` | 797 (100%) | 0.0000 |
| `med_margemfpop` | 797 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 797 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 797 (100%) | 0.0000 |
| `med_apresentacaofpop` | 797 (100%) | 0.0000 |
| `trib_issaliqsaida` | 797 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 797 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 797 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 797 (100%) | 0.0000 |
| `trib_ipisaida` | 797 (100%) | '53' |
| `trib_ipialiqsaida` | 797 (100%) | 0.0000 |
| `trib_pissaida` | 797 (100%) | '07' |
| `trib_pisaliqsaida` | 797 (100%) | 0.0000 |
| `trib_cofinssaida` | 797 (100%) | '07' |
| `trib_cofinsaliqsaida` | 797 (100%) | 0.0000 |
| `trib_genero` | 797 (100%) | '20' · '02' · '16' |
| `trib_fatorunidade` | 797 (100%) | 0.0000 |
| `referencia` | 684 (86%) | '261151' · '2624' · '32' |
| `codigo_barras` | 108 (14%) | '7896589511777' · '12659548' · '7898933232017' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 390 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 390 (100%) | 1 · 2 · 3 |
| `id_empresa` | 390 (100%) | 1 |
| `id_localestoque` | 390 (100%) | 1 |
| `id_naturezaoperacao` | 390 (100%) | 13 |
| `id_produto` | 390 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 390 (100%) | 1 |
| `estoque_desejado` | 390 (100%) | 247.0000 · 123.0000 · 66.0000 |
| `estoque_antigo` | 390 (100%) | 0.0000 |
| `diferenca` | 390 (100%) | 247.0000 · 123.0000 · 66.0000 |
| `data_hora` | 390 (100%) | '2025-11-11 17:23:40' |
| `obs` | 390 (100%) | 'MIGRACAO' |
| `status` | 390 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 390 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 390 (100%) | 1 · 2 · 3 |
| `id_empresa` | 390 (100%) | 1 |
| `id_produto` | 390 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 390 (100%) | 1 |
| `quantidade` | 390 (100%) | 247.0000 · 123.0000 · 66.0000 |
| `datahora_alteracao` | 390 (100%) | '2025-11-11 17:23:40' |

### `estoque` — 390 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 390 (100%) | 1 · 2 · 3 |
| `id_empresa` | 390 (100%) | 1 |
| `id_localestoque` | 390 (100%) | 1 |
| `id_naturezaoperacao` | 390 (100%) | 13 |
| `id_controle` | 390 (100%) | 1 · 2 · 3 |
| `id_produto` | 390 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 390 (100%) | 247.0000 · 123.0000 · 66.0000 |
| `data_hora` | 390 (100%) | '2025-11-11 17:23:40' |
| `operacao` | 390 (100%) | 'E' |
| `tipo` | 390 (100%) | 'AE' |
| `descricao_tipo` | 390 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 390 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fornecedor` — 98 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 98 (100%) | 1 · 2 · 3 |
| `id_empresa` | 98 (100%) | 1 |
| `id_estado` | 98 (100%) | 14 · 21 · 17 |
| `id_cidade` | 98 (100%) | 184 · 5011 · 4026 |
| `tipo` | 98 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 98 (100%) | 'SEL' · 'Outros' |
| `nome` | 98 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ESCRIPEL COM DE MATS DE ESCRITORIO LTDA' |
| `razao_social` | 98 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ESCRIPEL COM DE MATS DE ESCRITORIO LTDA' |
| `fone` | 98 (100%) | '(  )     -   ' · '(  )     -    ' · '(51)99337-2187' |
| `fax` | 98 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 98 (100%) | '1' |
| `cnpj_cpf` | 97 (99%) | '00.000.000/0000-00' · '03.945.709/0001-58' · '05.235.195/0001-72' |
| `codigo` | 96 (98%) | 2220 · 2218 · 2217 |
| `bairro` | 95 (97%) | 'SEM BAIRRO' · 'VISTA ALEGRE' · 'SAO VICENTE' |
| `numero` | 95 (97%) | '397' · '735' · '1237' |
| `cep` | 92 (94%) | '94065340' · '94155150' · '86170000' |
| `ie` | 72 (73%) | '057/0191777' · 'ISENTO' · '90660586-43' |

_Sempre vazias:_ `id_planocontas`, `endereco`, `email_site`, `obs`

### `grupotributacao` — 85 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 85 (100%) | 1 · 2 · 3 |
| `nome` | 85 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 10 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 · 'NCM 00000000 CST 60 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 |
| `uf` | 85 (100%) | 'PA' · 'RS' |
| `id_estado` | 85 (100%) | 14 · 21 |
| `id_ncm` | 85 (100%) | 1 · 2 · 3 |
| `id_cest` | 85 (100%) | 1 · 2 |
| `id_cst` | 85 (100%) | 14 · 2 · 9 |
| `id_cfop` | 85 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 85 (100%) | 414 |
| `id_cfop_devolucao` | 85 (100%) | 23 |
| `id_cfop_transferencia` | 85 (100%) | 311 |
| `ncm` | 85 (100%) | '00000000' · '02032900' · '02071300' |
| `icms_saida_aliquota` | 85 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 85 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 85 (100%) | 0.0000 |
| `icms_pode_desonerado` | 85 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 85 (100%) | 0.0000 |
| `pis_saida` | 85 (100%) | '07' |
| `pis_saida_aliquota` | 85 (100%) | 0.0000 |
| `cofins_saida` | 85 (100%) | '07' |
| `cofins_saida_aliquota` | 85 (100%) | 0.0000 |
| `ipi_cst` | 85 (100%) | '53' |
| `ipi_aliquota` | 85 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 85 (100%) | '999' |
| `preco_cmv` | 85 (100%) | 0.0000 |
| `datahora_alteracao` | 85 (100%) | '2025-10-03 14:18:51' · '2025-11-11 17:24:25' |
| `ativo` | 85 (100%) | '1' |
| `genero` | 84 (99%) | '00' · '02' · '03' |
| `icms_difererimento_aliquota` | 84 (99%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fabricante` — 66 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 66 (100%) | 1 · 2 · 3 |
| `nome` | 66 (100%) | 'PADRAO' · 'ADIGEL' · 'ALHO PAN' |
| `datahora_alteracao` | 66 (100%) | '2025-10-03 14:18:51' · '2025-11-11 16:46:10' |
| `ativo` | 66 (100%) | '1' |

### `unidade` — 43 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 43 (100%) | 1 · 2 · 3 |
| `descricao` | 43 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 43 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 43 (100%) | '2025-10-03 14:18:51' · '2025-11-11 17:21:37' |
| `ativo` | 43 (100%) | '1' |
| `nome` | 21 (49%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `categoria` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'PADRAO' · 'CARTELADOS' · 'EMBUTIDOS' |
| `comissao` | 7 (100%) | 0.0000 |
| `datahora_alteracao` | 7 (100%) | '2025-10-03 14:18:51' · '2025-11-11 16:46:32' |
| `ativo` | 7 (100%) | 1 |
| `pode_gourmet` | 1 (14%) | 'SIM' |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 1 (100%) | 1 |

