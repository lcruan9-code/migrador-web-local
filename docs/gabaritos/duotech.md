# Gabarito — Duotech

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `duotech` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DUOTECH` |
| Script de mapeamento | `0 - script.txt` |
| Script de mapeamento | `1 - banco em mysql 5.7, precisa asjustar o backup para restaurar manualmente.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 14.158 |
| `ncm` | 10.085 |
| `ajusteestoque` | 4.763 |
| `estoquesaldo` | 4.763 |
| `estoque` | 4.763 |
| `cest` | 1.187 |
| `receber` | 224 |
| `pagar` | 90 |
| `fornecedor` | 87 |
| `unidade` | 40 |
| `cst` | 23 |
| `cliente` | 20 |
| `categoria` | 15 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **40.222** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 14.158 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14158 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 14158 (100%) | '1' · '2' · '3' |
| `nome` | 14158 (100%) | 'MACAXEIRA KG' · 'MACA 1KG' · 'TOMATE REGIONAL KG' |
| `id_grupotributacao` | 14158 (100%) | 2 |
| `id_categoria` | 14158 (100%) | 10 · 1 · 8 |
| `id_cfop` | 14158 (100%) | 289 |
| `id_cst` | 14158 (100%) | 15 |
| `id_ncm` | 14158 (100%) | 158 · 54 · 31 |
| `id_cest` | 14158 (100%) | 1 · 125 · 193 |
| `id_fabricante` | 14158 (100%) | 1 |
| `id_fornecedor` | 14158 (100%) | 11 · 72 · 22 |
| `id_unidade` | 14158 (100%) | 9 · 16 · 1 |
| `id_subcategoria` | 14158 (100%) | 1 |
| `id_empresa` | 14158 (100%) | 1 |
| `pode_desconto` | 14158 (100%) | 'S' |
| `pode_fracionado` | 14158 (100%) | 'S' · 'N' |
| `pode_balanca` | 14158 (100%) | 'S' · 'N' |
| `pode_lote` | 14158 (100%) | 'N' |
| `pode_comissao` | 14158 (100%) | 'S' |
| `pode_lerpeso` | 14158 (100%) | 'N' |
| `pode_atualizarncm` | 14158 (100%) | 'S' |
| `datahora_cadastro` | 14158 (100%) | '2025-04-24 14:22:02' |
| `datahora_alteracao` | 14158 (100%) | '2025-04-24 14:22:04' |
| `preco_compra` | 14158 (100%) | 2.5000 · 10.5600 · 10.0000 |
| `valor_compra` | 14158 (100%) | 2.5000 · 10.5600 · 10.0000 |
| `preco_custo` | 14158 (100%) | 2.5000 · 10.5600 · 10.0000 |
| `custo_medio` | 14158 (100%) | 0.0000 |
| `preco_venda` | 14158 (100%) | 5.0000 · 16.0000 · 12.0000 |
| `margem_ideal` | 14158 (100%) | 0.0000 |
| `margem_lucro` | 14158 (100%) | 100.0000 · 51.5152 · 20.0000 |
| `desconto_max` | 14158 (100%) | 0.0000 |
| `preco_venda2` | 14158 (100%) | 0.0000 |
| `margem_lucro2` | 14158 (100%) | 0.0000 |
| `qtd_minimapv2` | 14158 (100%) | 0.0000 |
| `desconto_max2` | 14158 (100%) | 0.0000 |
| `preco_venda3` | 14158 (100%) | 0.0000 |
| `margem_lucro3` | 14158 (100%) | 0.0000 |
| `qtd_minimapv3` | 14158 (100%) | 0.0000 |
| `desconto_max3` | 14158 (100%) | 0.0000 |
| `preco_venda4` | 14158 (100%) | 0.0000 |
| `margem_lucro4` | 14158 (100%) | 0.0000 |
| `qtd_minimapv4` | 14158 (100%) | 0.0000 |
| `desconto_max4` | 14158 (100%) | 0.0000 |
| `preco_antigo` | 14158 (100%) | 0.0000 |
| `valor_frete` | 14158 (100%) | 0.0000 |
| `ipi` | 14158 (100%) | 0.0000 |
| `preco_promocao` | 14158 (100%) | 0.0000 |
| `comissao` | 14158 (100%) | 0.0000 |
| `comissao_valor` | 14158 (100%) | 0.0000 |
| `fidelidade_pontos` | 14158 (100%) | 0.0000 |
| `estoque` | 14158 (100%) | 34.4020 · 33.1660 · 10.0440 |
| `estoque_minimo` | 14158 (100%) | 0.0000 |
| `estoque_max` | 14158 (100%) | 0.0000 |
| `estoque_tara` | 14158 (100%) | 0.0000 |
| `qtd_embalagem` | 14158 (100%) | 1.0000 |
| `peso_bruto` | 14158 (100%) | 0.0000 |
| `peso_liquido` | 14158 (100%) | 0.0000 |
| `tipo_produto` | 14158 (100%) | 'PRODUTO' |
| `ativo` | 14158 (100%) | '1' |
| `observacoes` | 14158 (100%) | '\nPRODUTO DE MIGRACAO: 2025-04-24 14:24:55' |
| `rms_med` | 14158 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 14158 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 14158 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 14158 (100%) | 0.0000 |
| `comb_valorpartida` | 14158 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 14158 (100%) | 0.0000 |
| `med_podeatualizar` | 14158 (100%) | 'S' |
| `med_precovendafpop` | 14158 (100%) | 0.0000 |
| `med_margemfpop` | 14158 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 14158 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 14158 (100%) | 0.0000 |
| `med_apresentacaofpop` | 14158 (100%) | 0.0000 |
| `trib_issaliqsaida` | 14158 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 14158 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 14158 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 14158 (100%) | 0.0000 |
| `trib_ipisaida` | 14158 (100%) | '53' |
| `trib_ipialiqsaida` | 14158 (100%) | 0.0000 |
| `trib_pissaida` | 14158 (100%) | '07' |
| `trib_pisaliqsaida` | 14158 (100%) | 0.0000 |
| `trib_cofinssaida` | 14158 (100%) | '07' |
| `trib_cofinsaliqsaida` | 14158 (100%) | 0.0000 |
| `trib_genero` | 14158 (100%) | '20' · '08' · '07' |
| `codigo_barras` | 13778 (97%) | '2' · '3' · '4' |

_Sempre vazias:_ `referencia`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.085 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10085 (100%) | 1 · 2 · 3 |
| `codigo` | 10085 (100%) | '00000000' · '00410000' · '02023000' |
| `aliquota_nacional` | 10085 (100%) | 7.8500 · 0.0000 · 13.4500 |
| `aliquota_internacional` | 10085 (100%) | 9.8500 · 0.0000 · 19.1100 |
| `aliquota_estadual` | 10085 (100%) | 12.0000 · 0.0000 · 18.0000 |
| `aliquota_municipal` | 10085 (100%) | 0.0000 |
| `ativo` | 10085 (100%) | '1' |
| `vigenciainicio` | 10018 (99%) | '2025-01-20' |
| `vigenciafim` | 10018 (99%) | '2025-02-28' |
| `chave` | 10018 (99%) | '8524C6' |
| `versao` | 10018 (99%) | '25.1.B' |
| `descricao` | 9577 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 414 (4%) | '01' · '02' · '04' |

### `ajusteestoque` — 4.763 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4763 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4763 (100%) | 1 |
| `id_localestoque` | 4763 (100%) | 1 |
| `id_produto` | 4763 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 4763 (100%) | 1 |
| `estoque_desejado` | 4763 (100%) | 34.4020 · 33.1660 · 10.0440 |
| `estoque_antigo` | 4763 (100%) | 0.0000 |
| `diferenca` | 4763 (100%) | 34.4020 · 33.1660 · 10.0440 |
| `data_hora` | 4763 (100%) | '2025-04-24 14:25:06' |
| `obs` | 4763 (100%) | 'MIGRACAO' |
| `status` | 4763 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.763 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4763 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4763 (100%) | 1 |
| `id_produto` | 4763 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 4763 (100%) | 1 |
| `quantidade` | 4763 (100%) | 34.4020 · 33.1660 · 10.0440 |
| `datahora_alteracao` | 4763 (100%) | '2025-04-24 14:25:06' |

### `estoque` — 4.763 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4763 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4763 (100%) | 1 |
| `id_localestoque` | 4763 (100%) | 1 |
| `id_controle` | 4763 (100%) | 1 · 2 · 3 |
| `id_produto` | 4763 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 4763 (100%) | 34.4020 · 33.1660 · 10.0440 |
| `data_hora` | 4763 (100%) | '2025-04-24 14:25:06' |
| `operacao` | 4763 (100%) | 'E' |
| `tipo` | 4763 (100%) | 'AE' |
| `descricao_tipo` | 4763 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4763 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.187 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1187 (100%) | 1 · 2 · 3 |
| `cest` | 1187 (100%) | '0000000' · '0100200' · '0100700' |
| `ncm` | 1187 (100%) | '00000000' · '3917' · '40169300' |
| `descricao` | 1168 (98%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Juntas, gaxetas e outros elementos com funaao semelhante de |

### `receber` — 224 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 224 (100%) | 1 · 2 · 3 |
| `id_empresa` | 224 (100%) | 1 |
| `id_cliente` | 224 (100%) | 5 · 15 · 16 |
| `id_usuario` | 224 (100%) | 1 |
| `id_cobrador` | 224 (100%) | 1 |
| `id_vendedor` | 224 (100%) | 1 |
| `id_operador` | 224 (100%) | 1 |
| `id_pagamento` | 224 (100%) | 6 |
| `id_planocontas` | 224 (100%) | 29 |
| `id_contamovimento` | 224 (100%) | 1 |
| `id_convenio` | 224 (100%) | 1 |
| `tipo` | 224 (100%) | 'FD' |
| `status` | 224 (100%) | 'CA' |
| `documento` | 224 (100%) | '00' |
| `n_documento` | 224 (100%) | '73300' · '73370' · '73402' |
| `lancamento` | 224 (100%) | '2025-03-01' · '2025-03-02' · '2025-03-04' |
| `emissao` | 224 (100%) | '2025-03-01 14:19:00' · '2025-03-02 14:19:00' · '2025-03-04 14:19:00' |
| `vencimento` | 224 (100%) | '2025-03-16' · '2025-03-17' · '2025-03-19' |
| `parcela` | 224 (100%) | '1/1' |
| `valor_original` | 224 (100%) | 24.0000 · 55.3000 · 15.0000 |
| `valor_rec` | 224 (100%) | 0.0000 |
| `juros_rec` | 224 (100%) | 0.0000 |
| `multa_rec` | 224 (100%) | 0.0000 |
| `retencao_rec` | 224 (100%) | 0.0000 |
| `valor_arec` | 224 (100%) | 0.0000 |
| `valor_desconto` | 224 (100%) | 0.0000 |
| `obs` | 224 (100%) | 'MIGRACAO DUOERP: 2025-04-24 14:19:00' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `pagar` — 90 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 90 (100%) | 1 · 2 · 3 |
| `id_usuario` | 90 (100%) | 1 |
| `id_empresa` | 90 (100%) | 1 |
| `id_pagamento` | 90 (100%) | 46 |
| `id_planocontas` | 90 (100%) | 108 |
| `id_fornecedor` | 90 (100%) | 23 · 40 · 6 |
| `id_contamovimento` | 90 (100%) | 1 |
| `tipo` | 90 (100%) | 'FP' |
| `status` | 90 (100%) | 'CA' |
| `documento` | 90 (100%) | '613' · '618' · '571' |
| `lancamento` | 90 (100%) | '2025-04-24' |
| `emissao` | 90 (100%) | '2025-04-24 00:00:00' |
| `vencimento` | 90 (100%) | '2025-03-10' · '2025-03-11' · '2025-03-12' |
| `parcela` | 90 (100%) | '1/1' |
| `valor_original` | 90 (100%) | 2514.0200 · 650.0000 · 1970.2600 |
| `valor` | 90 (100%) | 2514.0200 · 650.0000 · 1970.2600 |
| `valor_desc` | 90 (100%) | 0.0000 |
| `valor_pag` | 90 (100%) | 0.0000 |
| `juros_pag` | 90 (100%) | 0.0000 |
| `multa_pag` | 90 (100%) | 0.0000 |
| `multa` | 90 (100%) | 0.0000 |
| `juros` | 90 (100%) | 0.0000 |
| `historico` | 90 (100%) | 'Compra 878 - DISTRIBUIDORA DURAES (BOLETO 1/5)' · 'Compra 879 - FARINHA MANAOS (BOLETO 1/1)' · 'COMPRA 823 - PARCELA 2/5 - NFe 73952 - INNOVAR DISTRIBUIDOR |
| `valor_arec` | 90 (100%) | 0.0000 |
| `obs` | 90 (100%) | 'MIGRACAO gestao flex:  2025-04-24 14:19:13' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 87 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 87 (100%) | 1 · 2 · 3 |
| `id_empresa` | 87 (100%) | 1 |
| `id_estado` | 87 (100%) | 14 · 1 |
| `id_cidade` | 87 (100%) | 184 · 109 |
| `tipo` | 87 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 87 (100%) | 'SEL' · 'Outros' |
| `nome` | 87 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'VENDEDOR' |
| `razao_social` | 87 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'KR ENTRADA MERCADORIA' |
| `fone` | 87 (100%) | '(  )     -   ' · '(  )     -    ' · '9236391803' |
| `fax` | 87 (100%) | '(  )     -   ' · '(  )     -    ' · '9236391803' |
| `ativo` | 87 (100%) | '1' |
| `obs` | 85 (98%) | '1' · '2' · '3' |
| `cnpj_cpf` | 57 (66%) | '00.000.000/0000-00' · '04.724.476/0001-26' · '03.759.837/0001-07' |
| `ie` | 30 (34%) | '041490401' · '041444230' · '054628563' |
| `bairro` | 2 (2%) | 'SEM BAIRRO' |

_Sempre vazias:_ `id_planocontas`, `endereco`, `numero`, `cep`, `email_site`

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 40 (100%) | '2024-12-09 15:45:21' · '2025-04-24 14:12:37' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 21 (52%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `cliente` — 20 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 20 (100%) | '9' |
| `nome` | 20 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 20 (100%) | 'SN' · '148' · '566' |
| `limite_credito` | 20 (100%) | 0.0000 |
| `ativo` | 20 (100%) | '1' |
| `tipo` | 20 (100%) | 'F' |
| `id_pais` | 20 (100%) | 34 |
| `id_estado` | 20 (100%) | 22 · 1 |
| `id_cidade` | 20 (100%) | 51 · 112 · 109 |
| `id_estado2` | 20 (100%) | 22 · 1 |
| `id_cidade2` | 20 (100%) | 51 · 112 · 109 |
| `id_empresa` | 20 (100%) | 1 |
| `renda_emp` | 20 (100%) | 0.0000 |
| `renda_conj` | 20 (100%) | 0.0000 |
| `data_cadastro` | 20 (100%) | '2019-09-25' · '2025-04-24' |
| `datahora_alteracao` | 20 (100%) | '2024-12-09 15:45:21' · '2025-04-24 14:21:43' |
| `poupanca` | 20 (100%) | 0.0000 |
| `pode_aprazo` | 20 (100%) | 'S' |
| `pode_cartacobranca` | 20 (100%) | 'S' |
| `tabela_preco` | 20 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 20 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 20 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 20 (100%) | '   .   .   -  ' |
| `avalista_fone` | 20 (100%) | '(  )    -    ' |
| `avalista_renda` | 20 (100%) | 0.0000 |
| `razao_social` | 18 (90%) | 'CONSUMIDOR FINAL' · 'MERCADINHO PRODUTOS' · 'KRISNIAN SUAMY SANTANA' |
| `obs` | 18 (90%) | 'TELEFONE: \nCELULAR: \nFAX: ' · 'TELEFONE: 92 8501-8823\nCELULAR: \nFAX: ' · 'TELEFONE: 985018823\nCELULAR: \nFAX: ' |
| `numero_cartao` | 18 (90%) | '1' · '2' · '3' |
| `cpf_cnpj` | 13 (65%) | '00000000000' · '01902431200' · '78696330200' |
| `endereco` | 11 (55%) | 'AMAZONINO MENDES' · '3' · '9' |
| `bairro` | 10 (50%) | 'ALTOS DE NAZARE' · 'ALTO DE NAZARE' · 'PARQUE CABOCLO' |
| `telefone` | 8 (40%) | '(92)98501-8823' · '(99)99850-1882' · '(99)99946-9854' |
| `sexo_adi` | 2 (10%) | ' ' |
| `estcivil_adi` | 2 (10%) | ' ' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `referencia`, `cep`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`
 _(+35)_

### `categoria` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'PADRAO' · 'PET CUIDADOS PARA CAES' · 'BISCOITOS E SALGADINHOS' |
| `comissao` | 15 (100%) | 0.0000 |
| `pode_gourmet` | 15 (100%) | 'SIM' |
| `datahora_alteracao` | 15 (100%) | '2024-12-09 15:45:21' · '2025-04-24 14:13:31' |
| `ativo` | 15 (100%) | 1 |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'AM' |
| `id_estado` | 2 (100%) | 14 · 1 |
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
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' · '2025-04-24 14:25:48' |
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

