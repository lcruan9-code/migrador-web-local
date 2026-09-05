# Gabarito — Cplus

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `cplus` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\CPLUS` |
| Script de mapeamento | `1 - SCRIPT EXCEL.txt` |
| Script de mapeamento | `2 - SCRIPT VERSÃO NOVA CPLUS.txt` |
| Script de mapeamento | `3 - SCRIPT VERSÃO ANTIGA CPLUS.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.597 |
| `cliente` | 8.504 |
| `produto` | 3.590 |
| `cest` | 1.250 |
| `receber` | 590 |
| `fornecedor` | 98 |
| `unidade` | 60 |
| `cst` | 23 |
| `pagamento` | 15 |
| `fabricante` | 10 |
| `categoria` | 5 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **24.745** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.597 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10597 (100%) | 1 · 2 · 3 |
| `codigo` | 10597 (100%) | '00000000' · '27101999' · '28491000' |
| `aliquota_nacional` | 10597 (100%) | 4.2000 · 13.4500 · 16.4000 |
| `aliquota_internacional` | 10597 (100%) | 6.2000 · 15.4500 · 18.0700 |
| `aliquota_estadual` | 10597 (100%) | 0.0000 · 18.0000 · 7.0000 |
| `aliquota_municipal` | 10597 (100%) | 0.0000 |
| `ativo` | 10597 (100%) | '1' |
| `vigenciainicio` | 10593 (100%) | '2024-09-20' |
| `vigenciafim` | 10593 (100%) | '2024-10-31' |
| `chave` | 10593 (100%) | 'AB35A7' |
| `versao` | 10593 (100%) | '24.2.C' |
| `descricao` | 10464 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 490 (5%) | '00' · '02' · '01' |

### `cliente` — 8.504 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8504 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 8504 (100%) | '00000000000' · '09020450000110' · '81053126000126' |
| `ie_indicador` | 8504 (100%) | '9' · '1' |
| `numero` | 8504 (100%) | 'SN' |
| `limite_credito` | 8504 (100%) | 0.0000 · 10.0000 · 500.0000 |
| `ativo` | 8504 (100%) | '1' |
| `tipo` | 8504 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 8504 (100%) | 34 · 78 |
| `id_estado` | 8504 (100%) | 22 · 17 · 24 |
| `id_cidade` | 8504 (100%) | 51 · 4299 · 4287 |
| `id_estado2` | 8504 (100%) | 22 · 17 · 24 |
| `id_cidade2` | 8504 (100%) | 51 · 4299 · 4287 |
| `id_empresa` | 8504 (100%) | 1 |
| `renda_emp` | 8504 (100%) | 0.0000 |
| `renda_conj` | 8504 (100%) | 0.0000 |
| `data_cadastro` | 8504 (100%) | '2019-09-25' · '2011-01-06' · '2011-01-11' |
| `datahora_alteracao` | 8504 (100%) | '2024-10-16 08:26:10' · '2024-11-05 15:33:32' · '2024-11-05 15:38:30' |
| `poupanca` | 8504 (100%) | 0.0000 |
| `pode_aprazo` | 8504 (100%) | 'S' |
| `pode_cartacobranca` | 8504 (100%) | 'S' |
| `tabela_preco` | 8504 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 8504 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 8504 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 8504 (100%) | 0.0000 |
| `nome` | 8502 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'EVOLUTION INFORMATICA' |
| `avalista_cpf` | 8500 (100%) | '   .   .   -  ' |
| `avalista_fone` | 8500 (100%) | '(  )    -    ' |
| `obs` | 8500 (100%) | 'TELEFONE: 41-34426569\nFAX: \nCONTATO: CARLOS EDUARDO' · 'TELEFONE: 41-3222-8229 / 9.8495-5738\nFAX: \nCONTATO: LUIZ  · 'TELEFONE: 41-3352-2919/ 98421-7136\nFAX: \nCONTATO: MARCOS  |
| `numero_cartao` | 8500 (100%) | '00000001' · '00000003' · '00000004' |
| `endereco` | 8498 (100%) | 'JOSE NICOLAU ABAGE' · 'RUA XV DE NOVEMBRO' · 'MATHEUS LEME,' |
| `bairro` | 8498 (100%) | 'CENTRO' · 'CENTRO CIVICO' · 'TABULEIRO' |
| `cep` | 8426 (99%) | '83280000' · '80020310' · '80530010' |
| `rg` | 1916 (23%) | '9922 9665' · '77179127' · '8412 8328' |
| `razao_social` | 1188 (14%) | 'EVOLUTION INFORMATICA' · 'ASSEFACRE' · 'ASSOCIACAO PARANAENSE DO MINISTERIO PUBLICO' |
| `nascimento_adi` | 746 (9%) | '1988-10-24' · '1979-05-29' · '2011-02-08' |
| `email_adi` | 358 (4%) | 'tesouraria@apmppr.org.br' · 'balles@balles.com.br' · 'cambuhyresort@gmail.com' |
| `ie` | 140 (2%) | '252893484' · '9051252656' · '11803350 79' |
| `sexo_adi` | 8 (0%) | ' ' |
| `estcivil_adi` | 8 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `produto` — 3.590 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3590 (100%) | 1 · 2 · 3 |
| `nome` | 3590 (100%) | 'TINTA VERMELHO FLASH LAZZUDUR POLIESTER 900ML' · 'FITA ISOLANTE 5M TIGRE' · 'DISCO A8 CORTE A SECO 7MM ALPHA BRAVO TURBO TRAVA' |
| `id_grupotributacao` | 3590 (100%) | 2 |
| `id_categoria` | 3590 (100%) | 2 · 1 · 5 |
| `id_cfop` | 3590 (100%) | 289 |
| `id_cst` | 3590 (100%) | 15 |
| `id_ncm` | 3590 (100%) | 9 · 56 · 42 |
| `id_cest` | 3590 (100%) | 1 |
| `id_fabricante` | 3590 (100%) | 1 · 6 · 2 |
| `id_fornecedor` | 3590 (100%) | 8 · 4 · 1 |
| `id_unidade` | 3590 (100%) | 6 · 1 · 39 |
| `id_subcategoria` | 3590 (100%) | 1 |
| `id_empresa` | 3590 (100%) | 1 |
| `pode_desconto` | 3590 (100%) | 'S' |
| `pode_fracionado` | 3590 (100%) | 'N' |
| `pode_balanca` | 3590 (100%) | 'N' |
| `pode_lote` | 3590 (100%) | 'N' |
| `pode_comissao` | 3590 (100%) | 'S' |
| `pode_lerpeso` | 3590 (100%) | 'N' |
| `pode_atualizarncm` | 3590 (100%) | 'S' |
| `datahora_cadastro` | 3590 (100%) | '2011-01-06 15:18:10' · '2011-01-07 15:18:10' · '2011-01-08 15:18:10' |
| `datahora_alteracao` | 3590 (100%) | '2024-11-05 15:39:13' · '2024-11-05 15:33:57' · '2024-11-05 15:38:59' |
| `preco_compra` | 3590 (100%) | 66.8500 · 1.1500 · 11.0000 |
| `valor_compra` | 3590 (100%) | 66.8500 · 1.1500 · 11.0000 |
| `preco_custo` | 3590 (100%) | 66.8500 · 1.1500 · 11.0000 |
| `custo_medio` | 3590 (100%) | 66.8500 · 1.1874 · 0.0000 |
| `preco_venda` | 3590 (100%) | 113.6500 · 1.8000 · 20.0000 |
| `margem_ideal` | 3590 (100%) | 0.0000 |
| `margem_lucro` | 3590 (100%) | 70.0100 · 56.5200 · 81.8200 |
| `desconto_max` | 3590 (100%) | 0.0000 |
| `preco_venda2` | 3590 (100%) | 0.0000 · 25.0000 · 16.2500 |
| `margem_lucro2` | 3590 (100%) | 0.0000 · 70.1600 · 72.1400 |
| `qtd_minimapv2` | 3590 (100%) | 0.0000 |
| `desconto_max2` | 3590 (100%) | 0.0000 |
| `preco_venda3` | 3590 (100%) | 0.0000 |
| `margem_lucro3` | 3590 (100%) | 0.0000 |
| `qtd_minimapv3` | 3590 (100%) | 0.0000 |
| `desconto_max3` | 3590 (100%) | 0.0000 |
| `preco_venda4` | 3590 (100%) | 0.0000 |
| `margem_lucro4` | 3590 (100%) | 0.0000 |
| `qtd_minimapv4` | 3590 (100%) | 0.0000 |
| `desconto_max4` | 3590 (100%) | 0.0000 |
| `preco_antigo` | 3590 (100%) | 0.0000 |
| `valor_frete` | 3590 (100%) | 0.0000 |
| `ipi` | 3590 (100%) | 0.0000 |
| `preco_promocao` | 3590 (100%) | 0.0000 |
| `comissao` | 3590 (100%) | 0.0000 |
| `comissao_valor` | 3590 (100%) | 0.0000 |
| `fidelidade_pontos` | 3590 (100%) | 0.0000 |
| `estoque` | 3590 (100%) | 0.0000 |
| `estoque_minimo` | 3590 (100%) | 0.0000 |
| `estoque_max` | 3590 (100%) | 0.0000 |
| `estoque_tara` | 3590 (100%) | 0.0000 |
| `qtd_embalagem` | 3590 (100%) | 1.0000 |
| `peso_bruto` | 3590 (100%) | 0.0000 |
| `peso_liquido` | 3590 (100%) | 0.0000 |
| `tipo_produto` | 3590 (100%) | 'PRODUTO' |
| `ativo` | 3590 (100%) | '1' |
| `observacoes` | 3590 (100%) | '\nPRODUTO DE MIGRACAO: 2024-11-05 15:34:26' · 'CORREDOR  1   - ESTANTE  4  - PRATELIRA - 2\n\nPRODUTO DE M · 'CORREDOR   1  - ESTANTE 4   - PRATELIRA - 2\n\nPRODUTO DE M |
| `rms_med` | 3590 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 3590 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 3590 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 3590 (100%) | 0.0000 |
| `comb_valorpartida` | 3590 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 3590 (100%) | 0.0000 |
| `med_podeatualizar` | 3590 (100%) | 'S' |
| `med_precovendafpop` | 3590 (100%) | 0.0000 |
| `med_margemfpop` | 3590 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 3590 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 3590 (100%) | 0.0000 |
| `med_apresentacaofpop` | 3590 (100%) | 0.0000 |
| `trib_issaliqsaida` | 3590 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 3590 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 3590 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 3590 (100%) | 0.0000 |
| `trib_ipisaida` | 3590 (100%) | '53' |
| `trib_ipialiqsaida` | 3590 (100%) | 0.0000 |
| `trib_pissaida` | 3590 (100%) | '07' |
| `trib_pisaliqsaida` | 3590 (100%) | 0.0000 |
| `trib_cofinssaida` | 3590 (100%) | '07' |
| `trib_cofinsaliqsaida` | 3590 (100%) | 0.0000 |
| `trib_genero` | 3590 (100%) | '32' · '59' · '39' |
| `codigo_barras` | 1871 (52%) | '7891452223191' · '7897613361252' · '789822062051' |
| `codigo` | 1700 (47%) | '000000,' · '0,3,' · '012358' |
| `referencia` | 18 (1%) | '0011025644673000176' · '0000000000000000' · '200000000000000' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `receber` — 590 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 590 (100%) | 1 · 2 · 3 |
| `id_empresa` | 590 (100%) | 1 |
| `id_cliente` | 590 (100%) | 82 · 65 · 86 |
| `id_usuario` | 590 (100%) | 1 |
| `id_cobrador` | 590 (100%) | 1 |
| `id_vendedor` | 590 (100%) | 1 |
| `id_operador` | 590 (100%) | 1 |
| `id_pagamento` | 590 (100%) | 6 |
| `id_planocontas` | 590 (100%) | 29 |
| `id_contamovimento` | 590 (100%) | 1 |
| `id_convenio` | 590 (100%) | 1 |
| `tipo` | 590 (100%) | 'FD' |
| `status` | 590 (100%) | 'CA' |
| `documento` | 590 (100%) | '00' |
| `lancamento` | 590 (100%) | '2011-03-22' · '2011-04-01' · '2011-04-04' |
| `emissao` | 590 (100%) | '2011-03-22 08:24:33' · '2011-04-01 08:24:33' · '2011-04-04 08:24:33' |
| `vencimento` | 590 (100%) | '2011-03-22' · '2010-10-28' · '2010-11-09' |
| `parcela` | 590 (100%) | '1/1' |
| `valor_original` | 590 (100%) | 233.0000 · 44.4800 · 25.0000 |
| `valor_rec` | 590 (100%) | 0.0000 |
| `juros_rec` | 590 (100%) | 0.0000 |
| `multa_rec` | 590 (100%) | 0.0000 |
| `retencao_rec` | 590 (100%) | 0.0000 |
| `valor_arec` | 590 (100%) | 0.0000 |
| `valor_desconto` | 590 (100%) | 0.0000 |
| `historico` | 590 (100%) | 'MIGRACAO C-PLUS: 2024-11-08' |
| `obs` | 590 (100%) | 'Cliente: LUIZ CEZAR ART. CONCRETO PONTAL' · 'Cliente: LENA' · 'Cliente: FRAMAQ PARANAGUA' |
| `n_documento` | 588 (100%) | '000314' · '420' · '500' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 98 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 98 (100%) | 1 · 2 · 3 |
| `id_empresa` | 98 (100%) | 1 |
| `id_estado` | 98 (100%) | 14 · 17 · 26 |
| `id_cidade` | 98 (100%) | 184 · 4287 · 4509 |
| `tipo` | 98 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 98 (100%) | 'SEL' · 'Outros' |
| `nome` | 98 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NSWAX' |
| `razao_social` | 98 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'NSWAX' |
| `fone` | 98 (100%) | '(  )     -   ' · '(41)3343-0754' · '(  )     -    ' |
| `fax` | 98 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 98 (100%) | '1' |
| `cnpj_cpf` | 97 (99%) | '00.000.000/0000-00' · '76.639.285/0003-39' · '82.984.287/0001-04' |
| `obs` | 96 (98%) | 'TELEFONE: (41) 3343-0754\nFAX: \nMIGRACAO CPLUS: 2024-11-05 · 'TELEFONE: 41 - 2109-8000\nFAX: \nMIGRACAO CPLUS: 2024-11-05 · 'TELEFONE: 47- 3251-2000\nFAX: \nMIGRACAO CPLUS: 2024-11-05  |
| `cep` | 94 (96%) | '81010000' · '88352502' · '81690500' |
| `bairro` | 93 (95%) | 'SEM BAIRRO' · 'VILA IZABEL' · 'VILA GUAIRA' |
| `endereco` | 93 (95%) | 'RUA PROFESSOR ALVARO JORGE' · 'AV. PRES. VENCESLAU BRAZ' · 'ROD. ANTONIO HEIL' |
| `numero` | 89 (91%) | '262' · '790' · 'KM 23' |
| `ie` | 62 (63%) | '1000325542' · '250.176.475' · '1015328440' |
| `email_site` | 2 (2%) | 'romildoli@hotmail.com' · 'comercial@jpssoldagem.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 60 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 60 (100%) | 1 · 2 · 3 |
| `descricao` | 60 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 60 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 60 (100%) | '2024-10-16 08:26:10' · '2024-11-05 15:14:54' |
| `ativo` | 60 (100%) | '1' |
| `nome` | 21 (35%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `fabricante` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'PADRAO' · 'CSM' · 'CSM 1 TRACO' |
| `datahora_alteracao` | 10 (100%) | '2024-10-16 08:26:10' · '2024-11-05 15:11:28' |
| `ativo` | 10 (100%) | '1' |

### `categoria` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'PADRAO' · 'EMBALAGENS' · 'LOCACOES' |
| `comissao` | 5 (100%) | 0.0000 |
| `pode_gourmet` | 5 (100%) | 'SIM' |
| `datahora_alteracao` | 5 (100%) | '2024-10-16 08:26:10' · '2024-11-05 15:11:50' |
| `ativo` | 5 (100%) | 1 |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'PR' |
| `id_estado` | 2 (100%) | 14 · 17 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cest` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 15 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `icms_saida_aliquota` | 2 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 2 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 2 (100%) | 0.0000 |
| `icms_pode_desonerado` | 2 (100%) | 'NAO' |
| `pis_saida` | 2 (100%) | '07' |
| `pis_saida_aliquota` | 2 (100%) | 0.0000 |
| `cofins_saida` | 2 (100%) | '07' |
| `cofins_saida_aliquota` | 2 (100%) | 0.0000 |
| `ipi_cst` | 2 (100%) | '53' |
| `ipi_aliquota` | 2 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 2 (100%) | '999' |
| `preco_cmv` | 2 (100%) | 0.0000 |
| `datahora_alteracao` | 2 (100%) | '2024-10-16 08:26:10' · '2024-11-05 15:35:31' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |
| `icms_desonerado_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota` | 1 (50%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 1 (50%) | 0.0000 |
| `icms_st_aliquota` | 1 (50%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 1 (50%) | 0.0000 |
| `icms_isencao_aliquota` | 1 (50%) | 0.0000 |
| `icms_iva` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-10-16 08:26:10' |
| `ativo` | 1 (100%) | 1 |

