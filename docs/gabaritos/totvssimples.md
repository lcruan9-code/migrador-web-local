# Gabarito — Totvs (simples)

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `totvssimples` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\TOTVS (SIMPLES)` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.451 |
| `receber` | 1.599 |
| `pagar` | 1.595 |
| `cest` | 1.250 |
| `produto` | 1.235 |
| `ajusteestoque` | 990 |
| `estoquesaldo` | 990 |
| `estoque` | 990 |
| `cliente` | 717 |
| `unidade` | 38 |
| `fornecedor` | 28 |
| `cst` | 23 |
| `categoria` | 2 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **19.912** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.451 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10451 (100%) | 1 · 2 · 3 |
| `codigo` | 10451 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 10451 (100%) | 0.0000 |
| `aliquota_internacional` | 10451 (100%) | 0.0000 |
| `aliquota_estadual` | 10451 (100%) | 0.0000 |
| `aliquota_municipal` | 10451 (100%) | 0.0000 |
| `ativo` | 10451 (100%) | '1' |
| `descricao` | 9914 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `vigenciainicio` | 9914 (95%) | '2022-03-20' · '2023-01-01' |
| `vigenciafim` | 9897 (95%) | '2022-04-30' |
| `ex` | 408 (4%) | '01' · '02' · '03' |

_Sempre vazias:_ `chave`, `versao`

### `receber` — 1.599 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1599 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1599 (100%) | 1 |
| `id_cliente` | 1599 (100%) | 257 · 261 · 265 |
| `id_usuario` | 1599 (100%) | 1 |
| `id_cobrador` | 1599 (100%) | 1 |
| `id_vendedor` | 1599 (100%) | 1 |
| `id_operador` | 1599 (100%) | 1 |
| `id_pagamento` | 1599 (100%) | 6 |
| `id_planocontas` | 1599 (100%) | 29 |
| `id_contamovimento` | 1599 (100%) | 1 |
| `id_convenio` | 1599 (100%) | 1 |
| `tipo` | 1599 (100%) | 'FD' |
| `status` | 1599 (100%) | 'CA' |
| `documento` | 1599 (100%) | '10' · '15' · '18' |
| `lancamento` | 1599 (100%) | '2022-07-02' · '2022-07-04' · '2022-07-05' |
| `emissao` | 1599 (100%) | '2022-07-02 19:16:53' · '2022-07-04 19:16:53' · '2022-07-05 19:16:53' |
| `vencimento` | 1599 (100%) | '2022-07-02' · '2022-07-04' · '2022-07-05' |
| `parcela` | 1599 (100%) | '1/1' |
| `valor_original` | 1599 (100%) | 30.0000 · 250.0000 · 263.0000 |
| `valor_rec` | 1599 (100%) | 0.0000 |
| `juros_rec` | 1599 (100%) | 0.0000 |
| `multa_rec` | 1599 (100%) | 0.0000 |
| `retencao_rec` | 1599 (100%) | 0.0000 |
| `valor_arec` | 1599 (100%) | 0.0000 |
| `valor_desconto` | 1599 (100%) | 0.0000 |
| `obs` | 1599 (100%) | 'MIGRACAO SIMPLES(TOTVS): 2025-02-23 19:16:53' |
| `n_documento` | 1598 (100%) | '1' · '4' · '5' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `pagar` — 1.595 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1595 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1595 (100%) | 1 |
| `id_empresa` | 1595 (100%) | 1 |
| `id_pagamento` | 1595 (100%) | 46 |
| `id_planocontas` | 1595 (100%) | 108 |
| `id_fornecedor` | 1595 (100%) | 3 · 4 · 5 |
| `id_contamovimento` | 1595 (100%) | 1 |
| `tipo` | 1595 (100%) | 'FP' |
| `status` | 1595 (100%) | 'CA' |
| `documento` | 1595 (100%) | '483069/1' · '481216/1' · '481216/2' |
| `lancamento` | 1595 (100%) | '2022-05-03' · '2022-05-09' · '2022-05-10' |
| `emissao` | 1595 (100%) | '2022-05-03 00:00:00' · '2022-05-09 00:00:00' · '2022-05-10 00:00:00' |
| `vencimento` | 1595 (100%) | '2022-04-20' · '2022-05-04' · '2022-06-03' |
| `parcela` | 1595 (100%) | '1/1' |
| `valor_original` | 1595 (100%) | 4131.9900 · 773.4400 · 771.1300 |
| `valor` | 1595 (100%) | 4131.9900 · 773.4400 · 771.1300 |
| `valor_desc` | 1595 (100%) | 0.0000 |
| `valor_pag` | 1595 (100%) | 0.0000 |
| `juros_pag` | 1595 (100%) | 0.0000 |
| `multa_pag` | 1595 (100%) | 0.0000 |
| `multa` | 1595 (100%) | 0.0000 |
| `juros` | 1595 (100%) | 0.0000 |
| `valor_arec` | 1595 (100%) | 0.0000 |
| `obs` | 1595 (100%) | 'MIGRACAO SIMPLES(TOTVS):  2025-02-23 19:32:25' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `produto` — 1.235 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1235 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 1235 (100%) | '1' · '2' · '5' |
| `codigo_barras` | 1235 (100%) | '2000010000005' · '2000020000002' · '2000050000003' |
| `nome` | 1235 (100%) | 'MS170 MOTOSERRA,30CM12,61PMM3' · 'RE 90.0 LAVADORA DE ALTA PRESSAO, 127 V' · 'COMPRESSOR AR DIRETO BIV 28BAR 50PSI KIT-WORKES' |
| `id_grupotributacao` | 1235 (100%) | 2 |
| `id_categoria` | 1235 (100%) | 1 · 2 |
| `id_cfop` | 1235 (100%) | 289 |
| `id_cst` | 1235 (100%) | 15 |
| `id_ncm` | 1235 (100%) | 1 |
| `id_cest` | 1235 (100%) | 1 |
| `id_fabricante` | 1235 (100%) | 1 |
| `id_fornecedor` | 1235 (100%) | 3 · 1 · 4 |
| `id_unidade` | 1235 (100%) | 1 · 37 · 38 |
| `id_subcategoria` | 1235 (100%) | 1 |
| `id_empresa` | 1235 (100%) | 1 |
| `pode_desconto` | 1235 (100%) | 'S' |
| `pode_fracionado` | 1235 (100%) | 'N' |
| `pode_balanca` | 1235 (100%) | 'N' |
| `pode_lote` | 1235 (100%) | 'N' |
| `pode_comissao` | 1235 (100%) | 'S' |
| `pode_lerpeso` | 1235 (100%) | 'N' |
| `pode_atualizarncm` | 1235 (100%) | 'S' |
| `datahora_cadastro` | 1235 (100%) | '2025-02-23 19:33:45' |
| `datahora_alteracao` | 1235 (100%) | '2025-02-23 19:33:45' · '2025-02-23 19:38:09' |
| `preco_compra` | 1235 (100%) | 3.5100 · 571.4000 · 658.1300 |
| `valor_compra` | 1235 (100%) | 3.5100 · 571.4000 · 658.1300 |
| `preco_custo` | 1235 (100%) | 3.5100 · 571.4000 · 658.1300 |
| `custo_medio` | 1235 (100%) | 0.0000 |
| `preco_venda` | 1235 (100%) | 1368.0000 · 1078.0000 · 937.0000 |
| `margem_ideal` | 1235 (100%) | 0.0000 |
| `margem_lucro` | 1235 (100%) | 38874.3600 · 88.6600 · 42.3700 |
| `desconto_max` | 1235 (100%) | 0.0000 |
| `preco_venda2` | 1235 (100%) | 0.0000 |
| `margem_lucro2` | 1235 (100%) | 0.0000 |
| `qtd_minimapv2` | 1235 (100%) | 0.0000 |
| `desconto_max2` | 1235 (100%) | 0.0000 |
| `preco_venda3` | 1235 (100%) | 0.0000 |
| `margem_lucro3` | 1235 (100%) | 0.0000 |
| `qtd_minimapv3` | 1235 (100%) | 0.0000 |
| `desconto_max3` | 1235 (100%) | 0.0000 |
| `preco_venda4` | 1235 (100%) | 0.0000 |
| `margem_lucro4` | 1235 (100%) | 0.0000 |
| `qtd_minimapv4` | 1235 (100%) | 0.0000 |
| `desconto_max4` | 1235 (100%) | 0.0000 |
| `preco_antigo` | 1235 (100%) | 0.0000 |
| `valor_frete` | 1235 (100%) | 0.0000 |
| `ipi` | 1235 (100%) | 0.0000 |
| `preco_promocao` | 1235 (100%) | 0.0000 |
| `comissao` | 1235 (100%) | 0.0000 |
| `comissao_valor` | 1235 (100%) | 0.0000 |
| `fidelidade_pontos` | 1235 (100%) | 0.0000 |
| `estoque` | 1235 (100%) | 0.0000 · 2.0000 · 1.0000 |
| `estoque_minimo` | 1235 (100%) | 0.0000 |
| `estoque_max` | 1235 (100%) | 0.0000 |
| `estoque_tara` | 1235 (100%) | 0.0000 |
| `qtd_embalagem` | 1235 (100%) | 1.0000 |
| `peso_bruto` | 1235 (100%) | 0.0000 |
| `peso_liquido` | 1235 (100%) | 0.0000 |
| `tipo_produto` | 1235 (100%) | 'PRODUTO' |
| `ativo` | 1235 (100%) | '1' |
| `observacoes` | 1235 (100%) | '\nPRODUTO DE MIGRACAO: 2025-02-23 19:34:02' |
| `rms_med` | 1235 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 1235 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 1235 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 1235 (100%) | 0.0000 |
| `comb_valorpartida` | 1235 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 1235 (100%) | 0.0000 |
| `med_podeatualizar` | 1235 (100%) | 'S' |
| `med_precovendafpop` | 1235 (100%) | 0.0000 |
| `med_margemfpop` | 1235 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 1235 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 1235 (100%) | 0.0000 |
| `med_apresentacaofpop` | 1235 (100%) | 0.0000 |
| `trib_issaliqsaida` | 1235 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 1235 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 1235 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 1235 (100%) | 0.0000 |
| `trib_ipisaida` | 1235 (100%) | '53' |
| `trib_ipialiqsaida` | 1235 (100%) | 0.0000 |
| `trib_pissaida` | 1235 (100%) | '07' |
| `trib_pisaliqsaida` | 1235 (100%) | 0.0000 |
| `trib_cofinssaida` | 1235 (100%) | '07' |
| `trib_cofinsaliqsaida` | 1235 (100%) | 0.0000 |
| `trib_genero` | 1235 (100%) | '00' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `referencia`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 990 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 990 (100%) | 1 · 2 · 3 |
| `id_empresa` | 990 (100%) | 1 |
| `id_localestoque` | 990 (100%) | 1 |
| `id_produto` | 990 (100%) | 100001 · 100002 · 100004 |
| `id_usuario` | 990 (100%) | 1 |
| `estoque_desejado` | 990 (100%) | 2.0000 · 1.0000 · 5.0000 |
| `estoque_antigo` | 990 (100%) | 0.0000 |
| `diferenca` | 990 (100%) | 2.0000 · 1.0000 · 5.0000 |
| `data_hora` | 990 (100%) | '2025-02-23 19:34:08' |
| `obs` | 990 (100%) | 'MIGRACAO' |
| `status` | 990 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 990 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 990 (100%) | 1 · 2 · 3 |
| `id_empresa` | 990 (100%) | 1 |
| `id_produto` | 990 (100%) | 100001 · 100002 · 100004 |
| `id_localestoque` | 990 (100%) | 1 |
| `quantidade` | 990 (100%) | 2.0000 · 1.0000 · 5.0000 |
| `datahora_alteracao` | 990 (100%) | '2025-02-23 19:34:09' |

### `estoque` — 990 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 990 (100%) | 1 · 2 · 3 |
| `id_empresa` | 990 (100%) | 1 |
| `id_localestoque` | 990 (100%) | 1 |
| `id_controle` | 990 (100%) | 1 · 2 · 3 |
| `id_produto` | 990 (100%) | 100001 · 100002 · 100004 |
| `quantidade` | 990 (100%) | 2.0000 · 1.0000 · 5.0000 |
| `data_hora` | 990 (100%) | '2025-02-23 19:34:08' |
| `operacao` | 990 (100%) | 'E' |
| `tipo` | 990 (100%) | 'AE' |
| `descricao_tipo` | 990 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 990 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 717 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 717 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 717 (100%) | '9' · '1' |
| `nome` | 717 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR' |
| `limite_credito` | 717 (100%) | 0.0000 |
| `ativo` | 717 (100%) | '1' |
| `tipo` | 717 (100%) | 'F' · 'J' |
| `id_pais` | 717 (100%) | 34 |
| `id_estado` | 717 (100%) | 22 · 14 · 24 |
| `id_cidade` | 717 (100%) | 51 · 206 · 216 |
| `id_estado2` | 717 (100%) | 22 · 14 · 24 |
| `id_cidade2` | 717 (100%) | 51 · 206 · 216 |
| `id_empresa` | 717 (100%) | 1 |
| `renda_emp` | 717 (100%) | 0.0000 |
| `renda_conj` | 717 (100%) | 0.0000 |
| `data_cadastro` | 717 (100%) | '2019-09-25' · '2025-02-23' |
| `datahora_alteracao` | 717 (100%) | '2024-12-09 15:45:21' · '2025-02-23 19:49:29' |
| `poupanca` | 717 (100%) | 0.0000 |
| `pode_aprazo` | 717 (100%) | 'S' |
| `pode_cartacobranca` | 717 (100%) | 'S' |
| `tabela_preco` | 717 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 717 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 717 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 717 (100%) | '   .   .   -  ' |
| `avalista_fone` | 717 (100%) | '(  )    -    ' |
| `avalista_renda` | 717 (100%) | 0.0000 |
| `razao_social` | 715 (100%) | 'CONSUMIDOR' · 'NADSON CARDOSO DA SILVA' · 'MIGUEL BANDEIRA' |
| `endereco` | 715 (100%) | 'DIVERSOS' · 'ROD DOM ELIZEU' · 'A' |
| `cep` | 715 (100%) | '68600000' · '68647000' · '68620000' |
| `bairro` | 715 (100%) | 'DIVERSOS' · 'ALTO PARAISO' · 'A' |
| `obs` | 715 (100%) | 'TELEFONE: \nCELULAR: \nFAX: ' · 'TELEFONE: 9134252899\nCELULAR: \nFAX: ' · 'TELEFONE: 988881012\nCELULAR: \nFAX: ' |
| `numero_cartao` | 715 (100%) | '1' · '2' · '3' |
| `cpf_cnpj` | 714 (100%) | '00000000000' · '70983808228' · '11111111111' |
| `ie` | 578 (81%) | '11111' · '155287770' · '7626578' |
| `telefone` | 544 (76%) | '9134252899' · '91988881012' · '91988300887' |
| `numero` | 340 (47%) | 'SN' · '8' · '1' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 38 (100%) | '2024-12-09 15:45:21' · '2025-02-23 17:18:30' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 28 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 28 (100%) | 1 · 2 · 3 |
| `id_empresa` | 28 (100%) | 1 |
| `id_estado` | 28 (100%) | 14 · 24 · 10 |
| `id_cidade` | 28 (100%) | 184 · 3796 · 466 |
| `tipo` | 28 (100%) | 'J' |
| `tipo_fornecedor` | 28 (100%) | 'SEL' · 'Outros' |
| `nome` | 28 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'STHIL FERRAMENTAS MOTORIZADAS LTDA' |
| `razao_social` | 28 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'STHIL FERRAMENTAS MOTORIZADAS LTDA' |
| `cnpj_cpf` | 28 (100%) | '00.000.000/0000-00' · '87.235.172/0008-07' · '76.639.285/0009-24' |
| `bairro` | 28 (100%) | 'SEM BAIRRO' · 'A' · 'MARACANA' |
| `fone` | 28 (100%) | '(  )     -   ' · 'A' · '(  )     -    ' |
| `fax` | 28 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 28 (100%) | '1' |
| `endereco` | 26 (93%) | 'A' · 'ROD BR-135' · 'V MANOEL, JACINTO COELHO JR' |
| `cep` | 26 (93%) | '13213087' · '65095602' · '32150245' |
| `obs` | 26 (93%) | 'TELEFONE: A\nCELULAR: A\nFAX: A' · 'TELEFONE: \nCELULAR: \nFAX: ' · 'TELEFONE: (47)38022960\nCELULAR: \nFAX: ' |
| `numero` | 22 (79%) | 'A' · '6' · 'SM' |
| `ie` | 11 (39%) | '157038661' · '122418190' · '152309110' |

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

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'PECAS STIHL' |
| `comissao` | 2 (100%) | 0.0000 |
| `pode_gourmet` | 2 (100%) | 'SIM' |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-02-23 17:21:23' |
| `ativo` | 2 (100%) | 1 |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' |
| `id_estado` | 2 (100%) | 14 |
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
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-02-23 19:34:33' |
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
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | '1' |

