# Gabarito — Elite Gerencial

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `elitegerencial` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ELITE_GERENCIAL` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.458 |
| `cest` | 1.266 |
| `cliente` | 541 |
| `produto` | 320 |
| `receber` | 212 |
| `pagar` | 114 |
| `unidade` | 36 |
| `ajusteestoque` | 35 |
| `estoquesaldo` | 35 |
| `estoque` | 35 |
| `fornecedor` | 31 |
| `cst` | 23 |
| `pagamento` | 15 |
| `subcategoria` | 14 |
| `categoria` | 11 |
| `grupotributacao` | 5 |
| `fabricante` | 1 |
| **TOTAL** | **13.152** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.458 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10458 (100%) | 1 · 2 · 3 |
| `codigo` | 10458 (100%) | '00000000' · '21050010' · '21050090' |
| `aliquota_nacional` | 10458 (100%) | 4.2000 · 14.4400 · 13.4500 |
| `aliquota_internacional` | 10458 (100%) | 6.2000 · 20.8300 · 20.4100 |
| `aliquota_estadual` | 10458 (100%) | 0.0000 · 19.0000 · 12.0000 |
| `aliquota_municipal` | 10458 (100%) | 0.0000 |
| `vigenciainicio` | 10458 (100%) | '2024-05-20' |
| `vigenciafim` | 10458 (100%) | '2024-06-30' |
| `chave` | 10458 (100%) | '691A69' |
| `versao` | 10458 (100%) | '24.1.E' |
| `ativo` | 10458 (100%) | '1' |
| `descricao` | 10456 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '0300600' · '2300100' |
| `ncm` | 1266 (100%) | '00000000' · '22011000' · '210500' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Outras aguas minerais, potaveis ou naturais, gasosas ou nao · 'Sorvetes de qualquer espacie' |

### `cliente` — 541 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 541 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 541 (100%) | '9' · '1' |
| `nome` | 541 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE CONSUMIDOR' |
| `numero` | 541 (100%) | 'SN' · '00031' · '00251' |
| `limite_credito` | 541 (100%) | 0.0000 |
| `ativo` | 541 (100%) | '1' |
| `tipo` | 541 (100%) | 'F' · 'J' |
| `id_pais` | 541 (100%) | 34 |
| `id_estado` | 541 (100%) | 22 · 5 · 24 |
| `id_cidade` | 541 (100%) | 51 · 1896 · 1891 |
| `id_estado2` | 541 (100%) | 22 · 5 · 24 |
| `id_cidade2` | 541 (100%) | 51 · 1896 · 1891 |
| `id_empresa` | 541 (100%) | 1 |
| `renda_emp` | 541 (100%) | 0.0000 |
| `renda_conj` | 541 (100%) | 0.0000 |
| `data_cadastro` | 541 (100%) | '2019-09-25' · '2016-10-08' · '2023-11-14' |
| `datahora_alteracao` | 541 (100%) | '2024-06-26 15:30:26' · '2024-09-30 17:52:49' · '2024-09-30 17:55:48' |
| `poupanca` | 541 (100%) | 0.0000 |
| `pode_aprazo` | 541 (100%) | 'S' |
| `pode_cartacobranca` | 541 (100%) | 'S' |
| `tabela_preco` | 541 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 541 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 541 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 541 (100%) | 0.0000 |
| `obs` | 539 (100%) | 'FONE-1: \nFONE-2: \nFONE-3: \nCEL: \n\nMIGRACAO ELITE GEREN · 'FONE-1: \nFONE-2: \nFONE-3: \nCEL: (74)9994-55929\n\nMIGRAC · 'FONE-1: \nFONE-2: (74)9813-6579\nFONE-3: \nCEL: (74)9997-99 |
| `numero_cartao` | 539 (100%) | '000001' · '000003' · '000005' |
| `avalista_cpf` | 538 (99%) | '   .   .   -  ' |
| `avalista_fone` | 538 (99%) | '(  )    -    ' |
| `endereco` | 418 (77%) | 'DERRADEIRO PONTO DE QUEIMADA ENTRADA AS ESQUERDAS' · 'TV DO COMERCIO' · 'RUA ERNESTO CECILIO, N 251' |
| `referencia` | 273 (50%) | 'REFERENCIA RUA DO PREDIO' · 'SUPERMECADO O BARATEIRO' · 'SAIDA PARA PATOS DE LAPAO' |
| `bairro` | 251 (46%) | 'CALDEIRAOZINHO MUNICIPIO' · 'CENTRO' · 'AGUADA NOVA' |
| `cpf_cnpj` | 149 (28%) | '00000000000' · '01027604544' · '56224206520' |
| `apelido_adi` | 140 (26%) | 'ALVARO DE NINHA' · 'CLEIA' · 'LANINHA' |
| `rg` | 55 (10%) | '0993087540' · '1489992715' · '2029953130' |
| `cep` | 41 (8%) | '44915970' · '44492500' · '44900000' |
| `ie` | 15 (3%) | '017.113.719' · 'ISENTO' · '068644763' |
| `razao_social` | 15 (3%) | 'LOJAS GEOCOMERCIAL LTDA' · 'IMAGEM CENTRO DE DIAGNOSTICO LTDA' · 'BANCO DO BRASIL SA' |
| `email_adi` | 6 (1%) | 'contabilidade@geocomercial.com.br' · 'contabilidade@imagemdiagnostico.com.br' · 'valdir@amvox.com.br' |
| `sexo_adi` | 5 (1%) | ' ' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `orgao` | 1 (0%) | 'SSP' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+29)_

### `produto` — 320 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 320 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 320 (100%) | '000001' · '000002' · '000004' |
| `nome` | 320 (100%) | 'PICOLE GRAVIOLA' · 'PICOLE GOIABA' · 'PICOLE MARACUJA REI' |
| `id_grupotributacao` | 320 (100%) | 5 · 3 · 4 |
| `id_categoria` | 320 (100%) | 8 · 11 · 5 |
| `id_cfop` | 320 (100%) | 355 · 289 |
| `id_cst` | 320 (100%) | 22 · 15 · 21 |
| `id_ncm` | 320 (100%) | 1 · 3 · 2 |
| `id_cest` | 320 (100%) | 3 · 1 · 2 |
| `id_fabricante` | 320 (100%) | 1 |
| `id_fornecedor` | 320 (100%) | 12 · 1 · 33 |
| `id_unidade` | 320 (100%) | 1 |
| `id_subcategoria` | 320 (100%) | 10 · 8 · 9 |
| `id_empresa` | 320 (100%) | 1 |
| `pode_desconto` | 320 (100%) | 'S' |
| `pode_fracionado` | 320 (100%) | 'N' · 'S' |
| `pode_balanca` | 320 (100%) | 'N' · 'S' |
| `pode_lote` | 320 (100%) | 'N' |
| `pode_comissao` | 320 (100%) | 'S' |
| `pode_lerpeso` | 320 (100%) | 'N' |
| `pode_atualizarncm` | 320 (100%) | 'S' |
| `datahora_cadastro` | 320 (100%) | '2018-10-18 17:43:35' · '2018-06-26 17:43:35' · '2023-11-16 17:43:35' |
| `datahora_alteracao` | 320 (100%) | '2024-09-30 17:53:38' |
| `preco_compra` | 320 (100%) | 0.0000 · 65.0000 · 7.0000 |
| `valor_compra` | 320 (100%) | 0.0000 · 65.0000 · 7.0000 |
| `preco_custo` | 320 (100%) | 0.0000 · 65.0000 · 7.0000 |
| `custo_medio` | 320 (100%) | 0.0000 |
| `preco_venda` | 320 (100%) | 1.7800 · 1.2300 · 1.3000 |
| `margem_ideal` | 320 (100%) | 0.0000 |
| `margem_lucro` | 320 (100%) | 0.0000 · 53.8500 · 412.8200 |
| `desconto_max` | 320 (100%) | 0.0000 |
| `preco_venda2` | 320 (100%) | 0.0000 |
| `margem_lucro2` | 320 (100%) | 0.0000 |
| `qtd_minimapv2` | 320 (100%) | 0.0000 |
| `desconto_max2` | 320 (100%) | 0.0000 |
| `preco_venda3` | 320 (100%) | 0.0000 |
| `margem_lucro3` | 320 (100%) | 0.0000 |
| `qtd_minimapv3` | 320 (100%) | 0.0000 |
| `desconto_max3` | 320 (100%) | 0.0000 |
| `preco_venda4` | 320 (100%) | 0.0000 |
| `margem_lucro4` | 320 (100%) | 0.0000 |
| `qtd_minimapv4` | 320 (100%) | 0.0000 |
| `desconto_max4` | 320 (100%) | 0.0000 |
| `preco_antigo` | 320 (100%) | 0.0000 |
| `valor_frete` | 320 (100%) | 0.0000 |
| `ipi` | 320 (100%) | 0.0000 |
| `preco_promocao` | 320 (100%) | 0.0000 · 1000.0000 |
| `comissao` | 320 (100%) | 0.0000 |
| `comissao_valor` | 320 (100%) | 0.0000 |
| `fidelidade_pontos` | 320 (100%) | 0.0000 |
| `estoque` | 320 (100%) | 0.0000 · 30.0000 · 25.5500 |
| `estoque_minimo` | 320 (100%) | 100.0000 · 2.0000 · 3.0000 |
| `estoque_max` | 320 (100%) | 0.0000 |
| `estoque_tara` | 320 (100%) | 0.0000 |
| `qtd_embalagem` | 320 (100%) | 1.0000 |
| `peso_bruto` | 320 (100%) | 0.0000 |
| `peso_liquido` | 320 (100%) | 0.0000 |
| `tipo_produto` | 320 (100%) | 'PRODUTO' |
| `ativo` | 320 (100%) | '1' |
| `observacoes` | 320 (100%) | '\nPRODUTO DE MIGRACAO: 2024-09-30 17:53:39' |
| `rms_med` | 320 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 320 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 320 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 320 (100%) | 0.0000 |
| `comb_valorpartida` | 320 (100%) | 0.0000 |
| `med_podeatualizar` | 320 (100%) | 'S' |
| `med_precovendafpop` | 320 (100%) | 0.0000 |
| `med_margemfpop` | 320 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 320 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 320 (100%) | 0.0000 |
| `med_apresentacaofpop` | 320 (100%) | 0.0000 |
| `trib_issaliqsaida` | 320 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 320 (100%) | 0.0000 · 20.0500 · 22.0500 |
| `trib_icmsaliqredbasecalcsaida` | 320 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 320 (100%) | 0.0000 |
| `trib_ipisaida` | 320 (100%) | '53' |
| `trib_ipialiqsaida` | 320 (100%) | 0.0000 |
| `trib_pissaida` | 320 (100%) | '07' |
| `trib_pisaliqsaida` | 320 (100%) | 0.0000 |
| `trib_cofinssaida` | 320 (100%) | '07' |
| `trib_cofinsaliqsaida` | 320 (100%) | 0.0000 |
| `trib_genero` | 320 (100%) | '00' · '21' |
| `codigo_barras` | 319 (100%) | '9781000000023' · '9781000000047' · '9781000000054' |
| `referencia` | 1 (0%) | '1' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `receber` — 212 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 212 (100%) | 1 · 2 · 3 |
| `id_empresa` | 212 (100%) | 1 |
| `id_cliente` | 212 (100%) | 162 · 172 · 45 |
| `id_usuario` | 212 (100%) | 1 |
| `id_cobrador` | 212 (100%) | 1 |
| `id_vendedor` | 212 (100%) | 1 |
| `id_operador` | 212 (100%) | 1 |
| `id_pagamento` | 212 (100%) | 6 |
| `id_planocontas` | 212 (100%) | 28 |
| `id_contamovimento` | 212 (100%) | 1 |
| `tipo` | 212 (100%) | 'FD' |
| `status` | 212 (100%) | 'CA' |
| `documento` | 212 (100%) | '00' |
| `n_documento` | 212 (100%) | 'CR000088/01' · 'CR000150/01' · 'CR000227/01' |
| `lancamento` | 212 (100%) | '2023-11-29' · '2023-12-02' · '2023-12-07' |
| `emissao` | 212 (100%) | '2023-11-29 17:49:54' · '2023-12-02 17:49:54' · '2023-12-07 17:49:54' |
| `vencimento` | 212 (100%) | '2023-12-29' · '2025-12-30' · '2024-01-06' |
| `parcela` | 212 (100%) | '1/1' |
| `valor_original` | 212 (100%) | 65.0200 · 101.0200 · 314.0000 |
| `historico` | 212 (100%) | 'MIGRACAO INFORTEC: 2024-09-30 17:49:54' |
| `obs` | 212 (100%) | 'COD VENDA: 000088\nTIPO: CARTEIRA\nCUPOM: 000001' · 'COD VENDA: 000150\nTIPO: CARTEIRA\nCUPOM: 000518' · 'COD VENDA: 000227\nTIPO: CARTEIRA\nCUPOM: 000526' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `pagar` — 114 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 114 (100%) | 1 · 2 · 3 |
| `id_usuario` | 114 (100%) | 1 |
| `id_empresa` | 114 (100%) | 1 |
| `id_pagamento` | 114 (100%) | 46 |
| `id_planocontas` | 114 (100%) | 108 |
| `id_fornecedor` | 114 (100%) | 12 · 9 · 16 |
| `id_contamovimento` | 114 (100%) | 1 |
| `tipo` | 114 (100%) | 'FP' |
| `status` | 114 (100%) | 'CA' |
| `documento` | 114 (100%) | '00' |
| `lancamento` | 114 (100%) | '2023-12-28' · '2023-11-30' · '2023-12-31' |
| `emissao` | 114 (100%) | '2023-12-28 17:50:40' · '2023-11-30 17:50:40' · '2023-12-31 17:50:40' |
| `vencimento` | 114 (100%) | '2024-03-15' · '2024-04-15' · '2024-03-24' |
| `parcela` | 114 (100%) | '1/1' |
| `valor_original` | 114 (100%) | 500.0000 · 601.8800 · 4428.0000 |
| `valor` | 114 (100%) | 500.0000 · 601.8800 · 4428.0000 |
| `historico` | 114 (100%) | 'MIGRACAO INFORTEC: 2024-09-30 17:50:40' |
| `obs` | 114 (100%) | 'COD CONTA: 000133\nDOCUMENTO: 28122023/1\nNOTA FISCAL: 2812 · 'COD CONTA: 000131\nDOCUMENTO: 28122023/1\nNOTA FISCAL: 2812 |
| `numero_nf` | 108 (95%) | '28122023' · '30112023' · '31122023' |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `ajusteestoque` — 35 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 35 (100%) | 1 · 2 · 3 |
| `id_empresa` | 35 (100%) | 1 |
| `id_localestoque` | 35 (100%) | 1 |
| `id_produto` | 35 (100%) | 100086 · 100087 · 100088 |
| `id_usuario` | 35 (100%) | 1 |
| `estoque_desejado` | 35 (100%) | 30.0000 · 25.5500 · 10.0000 |
| `estoque_antigo` | 35 (100%) | 0.0000 |
| `diferenca` | 35 (100%) | 30.0000 · 25.5500 · 10.0000 |
| `data_hora` | 35 (100%) | '2024-09-30 17:53:53' |
| `obs` | 35 (100%) | 'MIGRACAO' |
| `status` | 35 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 35 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 35 (100%) | 1 · 2 · 3 |
| `id_empresa` | 35 (100%) | 1 |
| `id_produto` | 35 (100%) | 100086 · 100087 · 100088 |
| `id_localestoque` | 35 (100%) | 1 |
| `quantidade` | 35 (100%) | 30.0000 · 25.5500 · 10.0000 |
| `datahora_alteracao` | 35 (100%) | '2024-09-30 17:53:53' |

### `estoque` — 35 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 35 (100%) | 1 · 2 · 3 |
| `id_empresa` | 35 (100%) | 1 |
| `id_localestoque` | 35 (100%) | 1 |
| `id_controle` | 35 (100%) | 1 · 2 · 3 |
| `id_produto` | 35 (100%) | 100086 · 100087 · 100088 |
| `quantidade` | 35 (100%) | 30.0000 · 25.5500 · 10.0000 |
| `data_hora` | 35 (100%) | '2024-09-30 17:53:53' |
| `operacao` | 35 (100%) | 'E' |
| `tipo` | 35 (100%) | 'AE' |
| `descricao_tipo` | 35 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 35 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `fornecedor` — 31 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31 (100%) | 1 · 2 · 3 |
| `id_empresa` | 31 (100%) | 1 |
| `id_estado` | 31 (100%) | 14 · 17 · 5 |
| `id_cidade` | 31 (100%) | 184 · 4235 · 1861 |
| `tipo` | 31 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 31 (100%) | 'SEL' · 'Outros' |
| `nome` | 31 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SUDOESTE TRANSPORTES LTDA' |
| `fone` | 31 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 31 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 31 (100%) | '1' |
| `obs` | 29 (94%) | 'TELEFONE-1: (42)3624-2626\nTELEFONE-2: \nFAX: \nCONTATO-1:  · 'TELEFONE-1: (75)9175-3421\nTELEFONE-2: \nFAX: \nCONTATO-1:  · 'TELEFONE-1: (27)3340-4466\nTELEFONE-2: \nFAX: \nCONTATO-1:  |
| `endereco` | 19 (61%) | 'RUAJORGEALVESRIBEIRO' · 'DISTRITO ROCINHA' · 'RUA 3 QUADRA 11 LOTE 15 S/N' |
| `numero` | 16 (52%) | '01858' · '00120' · '00000' |
| `cep` | 16 (52%) | '85055040' · '48650000' · '29123600' |
| `razao_social` | 15 (48%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SUDOESTE TRANSPORTES LTDA' |
| `cnpj_cpf` | 15 (48%) | '00.000.000/0000-00' · '02.343.801/0001-85' · '14.533.344/0001-70' |
| `bairro` | 15 (48%) | 'SEM BAIRRO' · 'MORRO ALTO' · 'BROTAS' |
| `ie` | 12 (39%) | '9015236067' · '014484379' · 'O081700849' |
| `email_site` | 3 (10%) | 'grp.comercial@sudoestetransporte.com.br' · 'antoniofsa007@hotmail.com' · 'distral@distralsorvetes.com.br' |

_Sempre vazias:_ `id_planocontas`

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

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-06-26 15:30:26' |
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

### `subcategoria` — 14 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14 (100%) | 1 · 2 · 3 |
| `id_categoria` | 14 (100%) | 1 |
| `nome` | 14 (100%) | 'PADRAO' · 'ACAI 10L' · 'ACAI 2L' |
| `datahora_alteracao` | 14 (100%) | '2024-06-26 15:30:26' · '2024-09-30 17:35:57' |
| `ativo` | 14 (100%) | 1 |

### `categoria` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `nome` | 11 (100%) | 'PADRAO' · 'ACAI' · 'ACAI 2L' |
| `comissao` | 11 (100%) | 0.0000 |
| `pode_gourmet` | 11 (100%) | 'SIM' |
| `datahora_alteracao` | 11 (100%) | '2024-06-26 15:30:26' · '2024-09-30 17:34:48' |
| `ativo` | 11 (100%) | 1 |

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 5 (100%) | 'PA' · 'BA' |
| `id_estado` | 5 (100%) | 14 · 5 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cest` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 15 · 21 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `icms_saida_aliquota` | 5 (100%) | 0.0000 · 18.0000 · 22.0500 |
| `icms_saida_aliquota_red_base_calc` | 5 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 5 (100%) | 0.0000 |
| `pis_saida` | 5 (100%) | '07' |
| `pis_saida_aliquota` | 5 (100%) | 0.0000 |
| `cofins_saida` | 5 (100%) | '07' |
| `cofins_saida_aliquota` | 5 (100%) | 0.0000 |
| `ipi_cst` | 5 (100%) | '53' |
| `ipi_aliquota` | 5 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 5 (100%) | '999' |
| `preco_cmv` | 5 (100%) | 0.0000 |
| `datahora_alteracao` | 5 (100%) | '2024-06-26 15:30:26' · '2024-09-30 17:54:04' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '00' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 4 (80%) | 0.0000 |
| `icms_pode_desonerado` | 4 (80%) | 'NAO' |
| `icms_desonerado_aliquota` | 4 (80%) | 0.0000 |
| `icms_efetivo_aliquota` | 4 (80%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 4 (80%) | 0.0000 |
| `icms_st_aliquota` | 4 (80%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 4 (80%) | 0.0000 |
| `icms_isencao_aliquota` | 4 (80%) | 0.0000 |
| `icms_iva` | 4 (80%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | '1' |

