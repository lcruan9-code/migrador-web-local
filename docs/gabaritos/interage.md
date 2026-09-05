# Gabarito — Interage

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `interage` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\INTERAGE` |
| Script de mapeamento | `2 - SCRIPT MAIS COMPLETO.txt` |
| Script de mapeamento | `2- SCRIPT BRUNO MARAJO .txt` |
| Script de mapeamento | `3 - Scrip INTERAGE.txt` |
| Script de mapeamento | `4 - SCRIPT VERSÃO X5.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `receber` | 285.277 |
| `pagar` | 2.825 |
| `cliente` | 2.156 |
| `cest` | 1.245 |
| `produto` | 562 |
| `ajusteestoque` | 166 |
| `estoquesaldo` | 166 |
| `estoque` | 166 |
| `unidade` | 153 |
| `grupotributacao` | 137 |
| `ncm` | 100 |
| `fornecedor` | 68 |
| `fabricante` | 55 |
| `cst` | 23 |
| `categoria` | 7 |
| `subcategoria` | 1 |
| **TOTAL** | **293.107** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `receber` — 285.277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 285277 (100%) | 1 · 2 · 3 |
| `id_empresa` | 285277 (100%) | 1 |
| `id_cliente` | 285277 (100%) | 1449 · 914 · 1475 |
| `id_usuario` | 285277 (100%) | 1 |
| `id_cobrador` | 285277 (100%) | 1 |
| `id_vendedor` | 285277 (100%) | 1 |
| `id_operador` | 285277 (100%) | 1 |
| `id_pagamento` | 285277 (100%) | 6 |
| `id_planocontas` | 285277 (100%) | 28 |
| `id_contamovimento` | 285277 (100%) | 1 |
| `tipo` | 285277 (100%) | 'FD' |
| `status` | 285277 (100%) | 'CA' · 'CR' |
| `documento` | 285277 (100%) | '00' |
| `n_documento` | 285277 (100%) | '00488269-07' · '0381344-01' · '0381344-02' |
| `lancamento` | 285277 (100%) | '2018-10-27' · '2017-06-05' · '2017-08-21' |
| `emissao` | 285277 (100%) | '2018-10-27 09:13:30' · '2017-06-05 09:13:30' · '2017-08-21 09:13:30' |
| `vencimento` | 285277 (100%) | '2019-01-14' · '2019-01-28' · '2019-02-07' |
| `parcela` | 285277 (100%) | '2/04' · '1/03' · '2/03' |
| `valor_original` | 285277 (100%) | 1000.0000 · 30.0000 · 100.0000 |
| `valor_rec` | 285277 (100%) | 0.0000 · 9.5000 · 1000.0000 |
| `valor_desconto` | 285277 (100%) | 0.0000 · 3.9900 · 2.0000 |
| `historico` | 285277 (100%) | 'MIGRACAO INTERAGE: 2026-02-03 09:13:30' · 'MIGRACAO INTERAGE: 2026-02-03 09:13:37' |
| `obs` | 285277 (100%) | 'CLIENTE: MARCOS PAULO CARVALHO MORAES' · 'CLIENTE: DEILSON ATAIDE COSTA' · 'CLIENTE: JACIRENE CAVALCANTE SOARES' |
| `data_rec` | 285142 (100%) | '2013-01-09' · '2013-01-25' · '2013-01-30' |
| `juros_rec` | 135 (0%) | 0.0000 |
| `multa_rec` | 135 (0%) | 0.0000 |
| `valor_arec` | 135 (0%) | 0.0000 |

_Sempre vazias:_ `id_convenio`, `retencao_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `pagar` — 2.825 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2825 (100%) | 1 · 2 · 3 |
| `id_usuario` | 2825 (100%) | 1 |
| `id_empresa` | 2825 (100%) | 1 |
| `id_pagamento` | 2825 (100%) | 1 · 46 |
| `id_planocontas` | 2825 (100%) | 108 |
| `id_fornecedor` | 2825 (100%) | 55 · 50 · 39 |
| `id_contamovimento` | 2825 (100%) | 1 |
| `tipo` | 2825 (100%) | 'FP' |
| `status` | 2825 (100%) | 'CA' · 'CP' |
| `documento` | 2825 (100%) | '00' |
| `numero_nf` | 2825 (100%) | '000458576/01' · '000458576/02' · '000458576/03' |
| `lancamento` | 2825 (100%) | '2022-02-24' · '2022-11-27' · '2023-03-28' |
| `emissao` | 2825 (100%) | '2022-02-24 09:13:56' · '2022-11-27 09:13:56' · '2023-03-28 09:13:56' |
| `vencimento` | 2825 (100%) | '2022-03-17' · '2022-03-24' · '2022-03-31' |
| `parcela` | 2825 (100%) | '1/1' |
| `valor_original` | 2825 (100%) | 16666.5000 · 16667.0000 · 12823.2000 |
| `valor` | 2825 (100%) | 16666.5000 · 16667.0000 · 12823.2000 |
| `valor_desc` | 2825 (100%) | 0.0000 |
| `valor_pag` | 2825 (100%) | 0.0000 · 45276.3000 · 42951.6000 |
| `historico` | 2825 (100%) | 'MIGRACAO INTERAGE' |
| `valor_arec` | 2825 (100%) | 0.0000 |
| `data_pag` | 2299 (81%) | '2013-05-08' · '2013-05-09' · '2013-05-23' |
| `obs` | 2299 (81%) | 'Obs: REF. NF 287427' · 'Obs: REF. NF 291353' · 'Obs: REF. NF 0032' |
| `juros_pag` | 526 (19%) | 0.0000 |
| `multa_pag` | 526 (19%) | 0.0000 |
| `multa` | 526 (19%) | 0.0000 |
| `juros` | 526 (19%) | 0.0000 |

_Sempre vazias:_ `competencia`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 2.156 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2156 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 2156 (100%) | '9' · '1' |
| `nome` | 2156 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'PATRICIA B CARNEIRO' |
| `limite_credito` | 2156 (100%) | 0.0000 · 800.0000 · 1000.0000 |
| `ativo` | 2156 (100%) | '1' |
| `tipo` | 2156 (100%) | 'F' · 'J' |
| `id_pais` | 2156 (100%) | 34 |
| `id_estado` | 2156 (100%) | 22 · 14 · 27 |
| `id_cidade` | 2156 (100%) | 51 · 171 · 166 |
| `id_estado2` | 2156 (100%) | 22 · 14 · 27 |
| `id_cidade2` | 2156 (100%) | 51 · 171 · 166 |
| `id_empresa` | 2156 (100%) | 1 |
| `renda_emp` | 2156 (100%) | 0.0000 |
| `renda_conj` | 2156 (100%) | 0.0000 |
| `data_cadastro` | 2156 (100%) | '2019-09-25' · '2026-02-03' |
| `datahora_alteracao` | 2156 (100%) | '2025-10-06 08:30:33' · '2026-02-03 09:14:16' |
| `poupanca` | 2156 (100%) | 0.0000 |
| `pode_aprazo` | 2156 (100%) | 'S' |
| `pode_cartacobranca` | 2156 (100%) | 'S' |
| `tabela_preco` | 2156 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 2156 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 2156 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 2156 (100%) | '   .   .   -  ' |
| `avalista_fone` | 2156 (100%) | '(  )    -    ' |
| `avalista_renda` | 2156 (100%) | 0.0000 |
| `numero` | 2155 (100%) | 'SN' · 'S N' · '43' |
| `obs` | 2154 (100%) | 'FONE-1 :91 36051534\nFONE-2 :\nFAX :\nCONTATO :RDÂª OLIVEIR · 'FONE-1 :91991386393\nFONE-2 :\nFAX :\nCONTATO :\nOBS :\0\nM · 'FONE-1 :\nFONE-2 :\nFAX :\nCONTATO :\nOBS :\0\nMIGRACAO INT |
| `numero_cartao` | 2154 (100%) | '0004' · '0005' · '0006' |
| `endereco` | 2046 (95%) | 'TRAV. JR FILHO' · 'AV BARAO DO RIO BRANCO' · 'RUA CARLOS FARIAS' |
| `bairro` | 2007 (93%) | 'CENTRO' · 'SANTA EQUITERIA' · 'CIDADE NOVA' |
| `cpf_cnpj` | 2000 (93%) | '00000000000' · '01306762251' · '91463629249' |
| `cep` | 1915 (89%) | '68810000' · '68475000' · '68800000' |
| `apelido_adi` | 1835 (85%) | 'COMERCIAL FREITAS' · 'DOMINGOS PEREIRA' · 'SALMO 23' |
| `rg` | 1370 (64%) | '6669370' · '4586438' · '12661417' |
| `telefone` | 1102 (51%) | '(91)93605-1534' · '(91)99138-6393' · '(91)93605-1527' |
| `razao_social` | 422 (20%) | 'S. DO S. DA SILVA SANCHES-ME' · 'R. LIMA FERNANDES E CIA LTDA' · 'J. G. M DA SILVA JUNIOR-ME' |
| `ie` | 372 (17%) | '152094903' · '152938648' · '152310479' |
| `referencia` | 98 (5%) | 'PROX PAES DE CARVALHO' · 'ESQUINA C/ MAGALHAES BARATA' · 'PROX A CAIXA ECONOMICA FEDERAL' |
| `nascimento_adi` | 23 (1%) | '1956-08-02' · '1990-12-30' · '1987-02-11' |
| `email_adi` | 21 (1%) | 'obsrocha@bol.com.br' · 'm.b.c.dematoscomercio@hotmail.com' · 'janilsonralmeida@bol.com.br' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+28)_

### `cest` — 1.245 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1245 (100%) | 1 · 2 · 3 |
| `cest` | 1245 (100%) | '0000000' · '1005900' · '1100100' |
| `ncm` | 1245 (100%) | '00000000' · '7323' · '28289011' |
| `descricao` | 1245 (100%) | 'PADRAO' · 'Palha de ferro ou aao, exceto os de uso domastico classific · 'agua sanitaria, branqueador e outros alvejantes' |

### `produto` — 562 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 562 (100%) | 100000 · 100001 · 100002 |
| `referencia` | 562 (100%) | '000002' · '000003' · '000004' |
| `nome` | 562 (100%) | 'AURIZ FRANGO CONG 20KG' · 'MORTADELA PEPERI' · 'MORTADELA FLUMINENSE' |
| `id_grupotributacao` | 562 (100%) | 10 · 57 · 71 |
| `id_categoria` | 562 (100%) | 3 · 7 · 6 |
| `id_cfop` | 562 (100%) | 289 |
| `id_cst` | 562 (100%) | 5 · 1 · 6 |
| `id_ncm` | 562 (100%) | 8 · 41 · 48 |
| `id_cest` | 562 (100%) | 18 · 14 · 1 |
| `id_fabricante` | 562 (100%) | 35 · 6 · 30 |
| `id_fornecedor` | 562 (100%) | 65 · 3 · 14 |
| `id_unidade` | 562 (100%) | 4 · 60 · 64 |
| `id_subcategoria` | 562 (100%) | 1 |
| `id_empresa` | 562 (100%) | 1 |
| `pode_desconto` | 562 (100%) | 'S' |
| `pode_fracionado` | 562 (100%) | 'N' · 'S' |
| `pode_balanca` | 562 (100%) | 'N' · 'S' |
| `pode_lote` | 562 (100%) | 'N' |
| `pode_comissao` | 562 (100%) | 'S' |
| `pode_lerpeso` | 562 (100%) | 'N' |
| `pode_atualizarncm` | 562 (100%) | 'S' |
| `pode_producao_propria` | 562 (100%) | 'n' |
| `datahora_cadastro` | 562 (100%) | '2025-12-13 17:12:15' · '2026-01-26 10:33:46' · '2021-12-01 16:20:20' |
| `datahora_alteracao` | 562 (100%) | '2026-02-03 10:44:38' |
| `preco_compra` | 562 (100%) | 144.0000 · 100.5000 · 97.2000 |
| `valor_compra` | 562 (100%) | 144.0000 · 100.5000 · 97.2000 |
| `preco_custo` | 562 (100%) | 144.0000 · 100.5000 · 97.2000 |
| `custo_medio` | 562 (100%) | 0.0000 |
| `preco_pmc` | 562 (100%) | 0.0000 |
| `preco_venda` | 562 (100%) | 186.0000 · 122.0000 · 65.0000 |
| `margem_ideal` | 562 (100%) | 0.0000 |
| `margem_lucro` | 562 (100%) | 29.1700 · 21.3900 · 25.5100 |
| `desconto_max` | 562 (100%) | 0.0000 |
| `preco_venda2` | 562 (100%) | 0.0000 · 264.0000 · 594.0000 |
| `margem_lucro2` | 562 (100%) | 0.0000 · 2302.1800 · 2907.5900 |
| `qtd_minimapv2` | 562 (100%) | 0.0000 · 20.0000 · 27.0000 |
| `desconto_max2` | 562 (100%) | 0.0000 |
| `preco_venda3` | 562 (100%) | 0.0000 |
| `margem_lucro3` | 562 (100%) | 0.0000 |
| `qtd_minimapv3` | 562 (100%) | 0.0000 |
| `desconto_max3` | 562 (100%) | 0.0000 |
| `preco_venda4` | 562 (100%) | 0.0000 |
| `margem_lucro4` | 562 (100%) | 0.0000 |
| `qtd_minimapv4` | 562 (100%) | 0.0000 |
| `desconto_max4` | 562 (100%) | 0.0000 |
| `preco_antigo` | 562 (100%) | 0.0000 |
| `valor_frete` | 562 (100%) | 0.0000 |
| `ipi` | 562 (100%) | 0.0000 |
| `preco_promocao` | 562 (100%) | 0.0000 |
| `comissao` | 562 (100%) | 0.0000 |
| `comissao_valor` | 562 (100%) | 0.0000 |
| `fidelidade_pontos` | 562 (100%) | 0.0000 |
| `estoque` | 562 (100%) | 2.0000 · 325.0000 · 0.0000 |
| `estoque_minimo` | 562 (100%) | 350.0000 · 250.0000 · 0.0000 |
| `estoque_max` | 562 (100%) | 0.0000 |
| `estoque_tara` | 562 (100%) | 0.0000 |
| `qtd_embalagem` | 562 (100%) | 1.0000 |
| `peso_bruto` | 562 (100%) | 0.0000 |
| `peso_liquido` | 562 (100%) | 0.0000 |
| `tipo_produto` | 562 (100%) | 'PRODUTO' |
| `ativo` | 562 (100%) | '1' |
| `observacoes` | 562 (100%) | '\nPRODUTO DE MIGRACAO: 2026-02-03 10:44:39' |
| `rms_med` | 562 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 562 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 562 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 562 (100%) | 0.0000 |
| `comb_valorpartida` | 562 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 562 (100%) | 0.0000 |
| `med_podeatualizar` | 562 (100%) | 'S' |
| `med_precovendafpop` | 562 (100%) | 0.0000 |
| `med_margemfpop` | 562 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 562 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 562 (100%) | 0.0000 |
| `med_apresentacaofpop` | 562 (100%) | 0.0000 |
| `trib_issaliqsaida` | 562 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 562 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 562 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 562 (100%) | 0.0000 |
| `trib_ipisaida` | 562 (100%) | '53' |
| `trib_ipialiqsaida` | 562 (100%) | 0.0000 |
| `trib_pissaida` | 562 (100%) | '07' · '06' |
| `trib_pisaliqsaida` | 562 (100%) | 0.0000 |
| `trib_cofinssaida` | 562 (100%) | '07' · '06' |
| `trib_cofinsaliqsaida` | 562 (100%) | 0.0000 |
| `trib_genero` | 562 (100%) | '02' · '16' · '34' |
| `trib_fatorunidade` | 562 (100%) | 0.0000 |
| `codigo_barras` | 536 (95%) | '0102' · '0103' · '0104' |
| `id_unidadeatacado2` | 4 (1%) | 180 · 184 · 172 |
| `descricao` | 1 (0%) | 'STEAK EMP AURORA CX 5,400KG 09 PC 600G' |

_Sempre vazias:_ `codigo`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `trib_unidadetributavel`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 166 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 166 (100%) | 1 · 2 · 3 |
| `id_empresa` | 166 (100%) | 1 |
| `id_localestoque` | 166 (100%) | 1 |
| `id_naturezaoperacao` | 166 (100%) | 13 |
| `id_produto` | 166 (100%) | 100000 · 100001 · 100004 |
| `id_usuario` | 166 (100%) | 1 |
| `estoque_desejado` | 166 (100%) | 2.0000 · 325.0000 · 1781.0000 |
| `estoque_antigo` | 166 (100%) | 0.0000 |
| `diferenca` | 166 (100%) | 2.0000 · 325.0000 · 1781.0000 |
| `data_hora` | 166 (100%) | '2026-02-03 10:44:39' |
| `obs` | 166 (100%) | 'MIGRACAO' |
| `status` | 166 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 166 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 166 (100%) | 1 · 2 · 3 |
| `id_empresa` | 166 (100%) | 1 |
| `id_produto` | 166 (100%) | 100000 · 100001 · 100004 |
| `id_localestoque` | 166 (100%) | 1 |
| `quantidade` | 166 (100%) | 2.0000 · 325.0000 · 1781.0000 |
| `datahora_alteracao` | 166 (100%) | '2026-02-03 10:44:39' |

### `estoque` — 166 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 166 (100%) | 1 · 2 · 3 |
| `id_empresa` | 166 (100%) | 1 |
| `id_localestoque` | 166 (100%) | 1 |
| `id_naturezaoperacao` | 166 (100%) | 13 |
| `id_controle` | 166 (100%) | 1 · 2 · 3 |
| `id_produto` | 166 (100%) | 100000 · 100001 · 100004 |
| `quantidade` | 166 (100%) | 2.0000 · 325.0000 · 1781.0000 |
| `data_hora` | 166 (100%) | '2026-02-03 10:44:39' |
| `operacao` | 166 (100%) | 'E' |
| `tipo` | 166 (100%) | 'AE' |
| `descricao_tipo` | 166 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 166 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `unidade` — 153 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 153 (100%) | 1 · 2 · 3 |
| `descricao` | 153 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 153 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 153 (100%) | '2025-10-06 08:30:33' · '2026-02-03 08:55:09' · '2026-02-03 08:55:12' |
| `ativo` | 153 (100%) | '1' |
| `nome` | 138 (90%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 137 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 137 (100%) | 1 · 2 · 3 |
| `nome` | 137 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 00 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 · 'NCM 02032100 CST 00 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 |
| `uf` | 137 (100%) | 'PA' |
| `id_estado` | 137 (100%) | 14 |
| `id_ncm` | 137 (100%) | 1 · 3 · 4 |
| `id_cest` | 137 (100%) | 1 · 18 · 14 |
| `id_cst` | 137 (100%) | 14 · 1 · 5 |
| `id_cfop` | 137 (100%) | 289 |
| `id_cfop_bonificacao` | 137 (100%) | 414 |
| `id_cfop_devolucao` | 137 (100%) | 23 |
| `id_cfop_transferencia` | 137 (100%) | 311 |
| `ncm` | 137 (100%) | '00000000' · '02032100' · '02032200' |
| `icms_saida_aliquota` | 137 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 137 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 137 (100%) | 0.0000 |
| `icms_pode_desonerado` | 137 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 137 (100%) | 0.0000 |
| `pis_saida` | 137 (100%) | '07' · '06' |
| `pis_saida_aliquota` | 137 (100%) | 0.0000 |
| `cofins_saida` | 137 (100%) | '07' · '06' |
| `cofins_saida_aliquota` | 137 (100%) | 0.0000 |
| `ipi_cst` | 137 (100%) | '53' |
| `ipi_aliquota` | 137 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 137 (100%) | '999' |
| `preco_cmv` | 137 (100%) | 0.0000 |
| `datahora_alteracao` | 137 (100%) | '2025-10-06 08:30:33' · '2026-02-03 10:44:52' |
| `ativo` | 137 (100%) | '1' |
| `genero` | 136 (99%) | '00' · '02' · '03' |
| `icms_difererimento_aliquota` | 136 (99%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `ncm` — 100 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 100 (100%) | 1 · 2 · 3 |
| `codigo` | 100 (100%) | '00000000' · '01101900' · '02032100' |
| `aliquota_nacional` | 100 (100%) | 0.0000 |
| `aliquota_internacional` | 100 (100%) | 0.0000 |
| `aliquota_estadual` | 100 (100%) | 0.0000 |
| `aliquota_municipal` | 100 (100%) | 0.0000 |
| `ativo` | 100 (100%) | '1' |
| `descricao` | 1 (1%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' |
| `vigenciainicio` | 1 (1%) | '2022-03-20' |
| `vigenciafim` | 1 (1%) | '2022-04-30' |

_Sempre vazias:_ `ex`, `chave`, `versao`

### `fornecedor` — 68 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 68 (100%) | 1 · 2 · 3 |
| `id_empresa` | 68 (100%) | 1 |
| `id_estado` | 68 (100%) | 14 · 17 · 27 |
| `id_cidade` | 68 (100%) | 184 · 4295 · 191 |
| `tipo` | 68 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 68 (100%) | 'SEL' · 'Outros' |
| `nome` | 68 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'AURORA' |
| `razao_social` | 68 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COOPERATIVA CENTRAL AURORA ALIMENTOS' |
| `fone` | 68 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 68 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 68 (100%) | '1' |
| `cnpj_cpf` | 67 (99%) | '00.000.000/0000-00' · '83.310.441/0048-80' · '03.779.994/0001-84' |
| `bairro` | 66 (97%) | 'SEM BAIRRO' · 'MIRINGUAVA' · 'SANTA LUCIA' |
| `codigo` | 66 (97%) | 1 · 2 · 3 |
| `endereco` | 65 (96%) | 'ROD. BR 376, N 18.500' · 'ROD. PA 140, KM 5' · 'RUA BAHIA' |
| `cep` | 64 (94%) | '83090360' · '68790000' · '85884000' |
| `ie` | 63 (93%) | '9042521580' · '152151346' · '4200192112' |
| `obs` | 63 (93%) | 'CIDADE: SAO JOSE DOS PINHAIS - PR\nFONE1: 41 3299-8600\nFON · 'CIDADE: SANTA ISABEL DO PARA - PA\nFONE1: 91 3744-1397\nFON · 'CIDADE: MEDIANEIRA - PR\nFONE1: 45 3264-8000\nFONE2: 913276 |
| `email_site` | 5 (7%) | 'CUNHAMOURA@IG.COM.BR' · 'WWW.YPE.IND.BR' · 'ROSELITA@HOTMAIL.COM' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `fabricante` — 55 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 55 (100%) | 1 · 2 · 3 |
| `nome` | 55 (100%) | 'PADRAO' · 'AGUA POLAR' · 'AMERICANO' |
| `datahora_alteracao` | 55 (100%) | '2025-10-06 08:30:33' · '2026-02-03 08:54:15' |
| `ativo` | 55 (100%) | '1' |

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
| `nome` | 7 (100%) | 'PADRAO' · 'CARGA SECA' · 'CONGELADO' |
| `comissao` | 7 (100%) | 0.0000 |
| `pode_gourmet` | 7 (100%) | 'SIM' |
| `datahora_alteracao` | 7 (100%) | '2025-10-06 08:30:33' · '2026-02-03 08:54:26' |
| `ativo` | 7 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

