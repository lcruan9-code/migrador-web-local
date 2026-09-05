# Gabarito — Queiroz E Bueno

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `queirozebueno` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\QUEIROZ E BUENO` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - CRIAR ESTRUTURA BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 15.238 |
| `ncm` | 10.461 |
| `ajusteestoque` | 4.563 |
| `estoquesaldo` | 4.563 |
| `estoque` | 4.563 |
| `receber` | 3.591 |
| `cliente` | 1.463 |
| `cest` | 1.268 |
| `fornecedor` | 406 |
| `pagar` | 253 |
| `unidade` | 70 |
| `cst` | 23 |
| `pagamento` | 15 |
| `grupotributacao` | 3 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **46.483** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 15.238 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15238 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 15238 (100%) | '1' · '2' · '3' |
| `nome` | 15238 (100%) | 'ADAPT.SOLD.CURTO BOLSA/ROSCA 32X1' · 'ZARCAO UNIVERSO LARANJA 0,900ML' · 'ZARCAO SUVINIL  900ML' |
| `descricao` | 15238 (100%) | 'Â´Â´' · 'ZARCAO UNIVERSO LARANJA 0,900ML' · 'ZARCAO SUVINIL  900ML' |
| `id_grupotributacao` | 15238 (100%) | 3 · 1 · 2 |
| `id_categoria` | 15238 (100%) | 1 |
| `id_cfop` | 15238 (100%) | 289 |
| `id_cst` | 15238 (100%) | 15 · 14 |
| `id_ncm` | 15238 (100%) | 2 · 3 · 4 |
| `id_cest` | 15238 (100%) | 1 · 3 · 2 |
| `id_fabricante` | 15238 (100%) | 1 |
| `id_fornecedor` | 15238 (100%) | 1 |
| `id_unidade` | 15238 (100%) | 16 · 1 · 10 |
| `id_subcategoria` | 15238 (100%) | 1 |
| `id_empresa` | 15238 (100%) | 1 |
| `pode_desconto` | 15238 (100%) | 'S' |
| `pode_fracionado` | 15238 (100%) | 'N' · 'S' |
| `pode_balanca` | 15238 (100%) | 'N' · 'S' |
| `pode_lote` | 15238 (100%) | 'N' |
| `pode_comissao` | 15238 (100%) | 'S' |
| `pode_lerpeso` | 15238 (100%) | 'N' |
| `pode_atualizarncm` | 15238 (100%) | 'S' |
| `datahora_cadastro` | 15238 (100%) | '2021-12-13 09:56:19' · '2021-12-22 09:56:19' · '2021-12-23 09:56:19' |
| `datahora_alteracao` | 15238 (100%) | '2024-08-08 11:11:29' · '2024-08-08 11:18:24' · '2024-08-08 11:20:10' |
| `preco_compra` | 15238 (100%) | 1.2500 · 15.7200 · 24.7500 |
| `valor_compra` | 15238 (100%) | 1.2500 · 15.7200 · 24.7500 |
| `preco_custo` | 15238 (100%) | 1.2500 · 15.7200 · 24.7500 |
| `custo_medio` | 15238 (100%) | 0.0400 · 0.0000 · 0.6000 |
| `preco_venda` | 15238 (100%) | 2.5000 · 24.0000 · 37.2000 |
| `margem_ideal` | 15238 (100%) | 0.0000 |
| `margem_lucro` | 15238 (100%) | 100.0000 · 52.6700 · 50.3000 |
| `desconto_max` | 15238 (100%) | 0.0000 |
| `preco_venda2` | 15238 (100%) | 0.0000 |
| `margem_lucro2` | 15238 (100%) | 0.0000 |
| `qtd_minimapv2` | 15238 (100%) | 0.0000 |
| `desconto_max2` | 15238 (100%) | 0.0000 |
| `preco_venda3` | 15238 (100%) | 0.0000 |
| `margem_lucro3` | 15238 (100%) | 0.0000 |
| `qtd_minimapv3` | 15238 (100%) | 0.0000 |
| `desconto_max3` | 15238 (100%) | 0.0000 |
| `preco_venda4` | 15238 (100%) | 0.0000 |
| `margem_lucro4` | 15238 (100%) | 0.0000 |
| `qtd_minimapv4` | 15238 (100%) | 0.0000 |
| `desconto_max4` | 15238 (100%) | 0.0000 |
| `preco_antigo` | 15238 (100%) | 0.0000 |
| `valor_frete` | 15238 (100%) | 0.0000 |
| `ipi` | 15238 (100%) | 0.0000 |
| `preco_promocao` | 15238 (100%) | 0.0000 |
| `comissao` | 15238 (100%) | 0.0000 |
| `comissao_valor` | 15238 (100%) | 0.0000 |
| `fidelidade_pontos` | 15238 (100%) | 0.0000 |
| `estoque` | 15238 (100%) | 63.0000 · 6.0000 · 0.0000 |
| `estoque_minimo` | 15238 (100%) | 0.0000 · 1.0000 |
| `estoque_max` | 15238 (100%) | 0.0000 |
| `estoque_tara` | 15238 (100%) | 0.0000 |
| `qtd_embalagem` | 15238 (100%) | 1.0000 |
| `peso_bruto` | 15238 (100%) | 0.0000 |
| `peso_liquido` | 15238 (100%) | 0.0000 |
| `tipo_produto` | 15238 (100%) | 'PRODUTO' |
| `observacoes` | 15238 (100%) | '\nPRODUTO DE MIGRACAO: 2024-08-08 11:13:36' |
| `rms_med` | 15238 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 15238 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 15238 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 15238 (100%) | 0.0000 |
| `comb_valorpartida` | 15238 (100%) | 0.0000 |
| `med_podeatualizar` | 15238 (100%) | 'S' |
| `med_precovendafpop` | 15238 (100%) | 0.0000 |
| `med_margemfpop` | 15238 (100%) | 0.0000 |
| `med_apresentacaofpop` | 15238 (100%) | 0.0000 |
| `trib_issaliqsaida` | 15238 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 15238 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 15238 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 15238 (100%) | 0.0000 |
| `trib_ipisaida` | 15238 (100%) | '53' |
| `trib_ipialiqsaida` | 15238 (100%) | 0.0000 |
| `trib_pissaida` | 15238 (100%) | '07' |
| `trib_pisaliqsaida` | 15238 (100%) | 0.0000 |
| `trib_cofinssaida` | 15238 (100%) | '07' |
| `trib_cofinsaliqsaida` | 15238 (100%) | 0.0000 |
| `trib_genero` | 15238 (100%) | '28' · '29' · '44' |
| `ativo` | 13976 (92%) | '1' |
| `codigo_barras` | 11077 (73%) | '7891696006253' · '7891260028612' · '7898916072012' |
| `referencia` | 1731 (11%) | '9020' · '9016' · '9019' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `med_precovendafpopbolsafamilia` | 2 (0%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 2 (0%) | 0.0000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.461 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10461 (100%) | 1 · 2 · 3 |
| `codigo` | 10461 (100%) | '00000000' · '28444020' · '29339032' |
| `aliquota_nacional` | 10461 (100%) | 4.2000 · 0.0000 · 13.4500 |
| `aliquota_internacional` | 10461 (100%) | 6.2000 · 0.0000 · 25.7900 |
| `aliquota_estadual` | 10461 (100%) | 0.0000 · 18.0000 · 12.0000 |
| `aliquota_municipal` | 10461 (100%) | 0.0000 |
| `ativo` | 10461 (100%) | '1' |
| `vigenciainicio` | 10458 (100%) | '2024-05-20' |
| `vigenciafim` | 10458 (100%) | '2024-06-30' |
| `chave` | 10458 (100%) | '691A69' |
| `versao` | 10458 (100%) | '24.1.E' |
| `descricao` | 10456 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `ajusteestoque` — 4.563 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4563 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4563 (100%) | 1 |
| `id_localestoque` | 4563 (100%) | 1 |
| `id_produto` | 4563 (100%) | 100000 · 100001 · 100025 |
| `id_usuario` | 4563 (100%) | 1 |
| `estoque_desejado` | 4563 (100%) | 63.0000 · 6.0000 · 25.0000 |
| `estoque_antigo` | 4563 (100%) | 0.0000 |
| `diferenca` | 4563 (100%) | 63.0000 · 6.0000 · 25.0000 |
| `data_hora` | 4563 (100%) | '2024-08-08 11:13:47' |
| `obs` | 4563 (100%) | 'MIGRACAO' |
| `status` | 4563 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.563 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4563 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4563 (100%) | 1 |
| `id_produto` | 4563 (100%) | 100000 · 100001 · 100025 |
| `id_localestoque` | 4563 (100%) | 1 |
| `quantidade` | 4563 (100%) | 63.0000 · 6.0000 · 25.0000 |
| `datahora_alteracao` | 4563 (100%) | '2024-08-08 11:13:47' |

### `estoque` — 4.563 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4563 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4563 (100%) | 1 |
| `id_localestoque` | 4563 (100%) | 1 |
| `id_controle` | 4563 (100%) | 1 · 2 · 3 |
| `id_produto` | 4563 (100%) | 100000 · 100001 · 100025 |
| `quantidade` | 4563 (100%) | 63.0000 · 6.0000 · 25.0000 |
| `data_hora` | 4563 (100%) | '2024-08-08 11:13:47' |
| `operacao` | 4563 (100%) | 'E' |
| `tipo` | 4563 (100%) | 'AE' |
| `descricao_tipo` | 4563 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4563 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `receber` — 3.591 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3591 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3591 (100%) | 1 |
| `id_cliente` | 3591 (100%) | 131 · 90 · 1081 |
| `id_usuario` | 3591 (100%) | 1 |
| `id_cobrador` | 3591 (100%) | 1 |
| `id_vendedor` | 3591 (100%) | 1 |
| `id_operador` | 3591 (100%) | 1 |
| `id_pagamento` | 3591 (100%) | 6 |
| `id_planocontas` | 3591 (100%) | 28 |
| `id_contamovimento` | 3591 (100%) | 1 |
| `tipo` | 3591 (100%) | 'FD' |
| `status` | 3591 (100%) | 'CA' |
| `documento` | 3591 (100%) | '00' |
| `vencimento` | 3591 (100%) | '2022-04-13' · '2022-04-14' · '2022-04-15' |
| `parcela` | 3591 (100%) | '1/1' |
| `valor_original` | 3591 (100%) | 161.9000 · 41.4300 · 51.9000 |
| `valor_rec` | 3591 (100%) | 0.0000 |
| `juros_rec` | 3591 (100%) | 0.0000 |
| `multa_rec` | 3591 (100%) | 0.0000 |
| `retencao_rec` | 3591 (100%) | 0.0000 |
| `valor_arec` | 3591 (100%) | 0.0000 |
| `valor_desconto` | 3591 (100%) | 0.0000 |
| `historico` | 3591 (100%) | 'Migracao: 2024-08-08' |
| `obs` | 3591 (100%) | 'Pago RS: 0.00\nData Pag: ' |
| `n_documento` | 3590 (100%) | '13' · '14' · '15' |
| `lancamento` | 3590 (100%) | '2022-03-14' · '2022-03-15' · '2022-03-16' |
| `emissao` | 3590 (100%) | '2022-03-14 10:52:52' · '2022-03-15 10:52:52' · '2022-03-16 10:52:52' |

_Sempre vazias:_ `id_convenio`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 1.463 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1463 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1463 (100%) | '9' · '1' |
| `nome` | 1463 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE PADRAO' |
| `limite_credito` | 1463 (100%) | 0.0000 |
| `tipo` | 1463 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 1463 (100%) | 34 · 78 |
| `id_estado` | 1463 (100%) | 22 · 11 · 28 |
| `id_cidade` | 1463 (100%) | 51 · 2721 · 3042 |
| `id_estado2` | 1463 (100%) | 22 · 11 · 28 |
| `id_cidade2` | 1463 (100%) | 51 · 2721 · 3042 |
| `id_empresa` | 1463 (100%) | 1 |
| `renda_emp` | 1463 (100%) | 0.0000 |
| `renda_conj` | 1463 (100%) | 0.0000 |
| `data_cadastro` | 1463 (100%) | '2019-09-25' · '2021-12-13' · '2021-12-18' |
| `datahora_alteracao` | 1463 (100%) | '2024-06-26 15:30:26' · '2024-08-08 11:11:18' · '2024-08-08 11:23:32' |
| `poupanca` | 1463 (100%) | 0.0000 |
| `pode_aprazo` | 1463 (100%) | 'S' |
| `pode_cartacobranca` | 1463 (100%) | 'S' |
| `tabela_preco` | 1463 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1463 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1463 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 1463 (100%) | 0.0000 |
| `ativo` | 1461 (100%) | '1' |
| `razao_social` | 1461 (100%) | 'CLIENTE PADRAO' · 'FORNECEDOR PADRAO' · 'VENDEDOR PADRAO' |
| `obs` | 1461 (100%) | 'Fone: \nCel: \nOutros: ' · 'Fone: (31)TELEF-ONE1\nCel: \nOutros: (31)TELEF-ONE2' · 'Fone: (33)98457-4907\nCel: \nOutros: (33)99904-2113' |
| `numero_cartao` | 1461 (100%) | '1' · '2' · '3' |
| `avalista_cpf` | 1460 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1460 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 1392 (95%) | '00000000000' · '81124414649' · '06557429647' |
| `numero` | 1350 (92%) | 'SN' · '182' · '351' |
| `endereco` | 1335 (91%) | 'ENDERECO' · 'AV.SETE DE SETEMBRO,' · 'R. GENUINO N MAGALHAES, 351' |
| `cep` | 1333 (91%) | 'CEP' · '36950000' · '3695000' |
| `bairro` | 1307 (89%) | 'BAIRRO' · 'CENTRO' · 'PEDREIRA' |
| `apelido_adi` | 1085 (74%) | 'CLIENTE PADRÃO' · 'FORNECEDOR PADRÃO' · 'VENDEDOR PADRÃO' |
| `telefone` | 802 (55%) | '(31)TELEF-ONE1' · '(33)98457-4907' · '(33)98439-7371' |
| `rg` | 565 (39%) | 'RG' · 'MG 19965480' · '38.884.301 7' |
| `referencia` | 498 (34%) | 'COMPLEMENTO' · 'LOJA' · 'ESCOLA' |
| `ie` | 202 (14%) | '31279146400042' · '3120916280357' · 'ISENTO' |
| `fax` | 186 (13%) | '(31)TELEF-ONE2' · '(33)99904-2113' · '(33)93314-1376' |
| `nascimento_adi` | 164 (11%) | '1989-03-06' · '1962-08-28' · '1973-10-24' |
| `email_adi` | 143 (10%) | 'email' · 'fabiviana@gmail.com' · 'pagjunior@gmail.com' |
| `tel_comercial` | 99 (7%) | '(31)98433-7013' · '(33)98418-9202' · '(33)98716-3489' |
| `sexo_adi` | 5 (0%) | ' ' |
| `estcivil_adi` | 5 (0%) | ' ' |
| `im` | 2 (0%) | '30509940269' · '0483390430140' |

_Sempre vazias:_ `isuf`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`, `bancaria_1`
 _(+25)_

### `cest` — 1.268 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1268 (100%) | 1 · 2 · 3 |
| `cest` | 1268 (100%) | '0000000' · '100100' · '800700' |
| `ncm` | 1268 (100%) | '00000000' · '38151210' · '38151290' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `fornecedor` — 406 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 406 (100%) | 1 · 2 · 3 |
| `id_empresa` | 406 (100%) | 1 |
| `id_estado` | 406 (100%) | 14 · 11 · 24 |
| `id_cidade` | 406 (100%) | 184 · 2721 · 3569 |
| `tipo` | 406 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 406 (100%) | 'SEL' · 'Outros' |
| `nome` | 406 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `fone` | 406 (100%) | '(  )     -   ' · '(  )     -    ' · '(31)TELEF-ONE1' |
| `fax` | 406 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 406 (100%) | '1' |
| `obs` | 404 (100%) | 'Fone: \nCel: \nOutros: ' · 'Fone: (31)TELEF-ONE1\nCel: \nOutros: (31)9CELU-LAR1' · 'Fone: (48)93658-9700\nCel: \nOutros: ' |
| `cnpj_cpf` | 335 (83%) | '00.000.000/0000-00' · '000.000.000-00' · '85.325.868/0001-14' |
| `endereco` | 321 (79%) | 'ENDERECO' · 'ROD.SC 438-DANIEL BRUNNING, 691' · 'AV.LUIGI PAPAIZ, 783/843' |
| `cep` | 318 (78%) | 'CEP' · '88750000' · '09931610' |
| `bairro` | 308 (76%) | 'SEM BAIRRO' · 'BAIRRO' · 'RIO BONITO' |
| `razao_social` | 306 (75%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'METASUL PLASTICOS E METALURGICA LTDA' |
| `ie` | 217 (53%) | 'IE' · '252478738' · '286126161117' |
| `email_site` | 125 (31%) | 'EMAIL' · 'metasul@metasul.ind.br' · 'belplastic@belplasticmangueiras.com.br' |
| `numero` | 98 (24%) | '648' · '1666' · '1600' |

_Sempre vazias:_ `id_planocontas`

### `pagar` — 253 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 253 (100%) | 1 · 2 · 3 |
| `id_usuario` | 253 (100%) | 1 |
| `id_empresa` | 253 (100%) | 1 |
| `id_pagamento` | 253 (100%) | 46 |
| `id_planocontas` | 253 (100%) | 108 |
| `id_fornecedor` | 253 (100%) | 323 · 340 · 346 |
| `id_contamovimento` | 253 (100%) | 1 |
| `tipo` | 253 (100%) | 'FP' |
| `status` | 253 (100%) | 'CA' |
| `documento` | 253 (100%) | '00' |
| `lancamento` | 253 (100%) | '2022-02-08' · '2022-03-28' · '2022-04-11' |
| `emissao` | 253 (100%) | '2022-02-08 11:09:30' · '2022-03-28 11:09:30' · '2022-04-11 11:09:30' |
| `vencimento` | 253 (100%) | '2022-04-22' · '2022-05-25' · '2022-04-28' |
| `parcela` | 253 (100%) | '1/1' |
| `valor_original` | 253 (100%) | 3156.9300 · 1255.0000 · 1380.0000 |
| `valor` | 253 (100%) | 3156.9300 · 1255.0000 · 1380.0000 |
| `valor_desc` | 253 (100%) | 0.0000 |
| `valor_pag` | 253 (100%) | 0.0000 |
| `juros_pag` | 253 (100%) | 0.0000 |
| `multa_pag` | 253 (100%) | 0.0000 |
| `multa` | 253 (100%) | 0.0000 |
| `juros` | 253 (100%) | 0.0000 |
| `historico` | 253 (100%) | 'migracao: 2024-08-08' |
| `valor_arec` | 253 (100%) | 3156.9300 · 1255.0000 · 1380.0000 |
| `obs` | 253 (100%) | 'Controle: PISO/CHEQUE\nNota: \nObs: ' · 'Controle: CHEQUE/FILIPE B/B\nNota: \nObs: ' · 'Controle: CHEQUE/AILER\nNota: \nObs: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 70 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 70 (100%) | 1 · 2 · 3 |
| `fator_conversao` | 70 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 70 (100%) | '2024-06-26 15:30:26' · '2024-08-08 08:37:29' |
| `ativo` | 70 (100%) | '1' |
| `descricao` | 69 (99%) | 'UN' · 'BD' · 'CM' |
| `nome` | 24 (34%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 3 (100%) | 'PA' · 'MG' |
| `id_estado` | 3 (100%) | 14 · 11 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cest` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 |
| `id_cfop` | 3 (100%) | 289 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `icms_saida_aliquota` | 3 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 3 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 3 (100%) | 0.0000 |
| `pis_saida` | 3 (100%) | '07' |
| `pis_saida_aliquota` | 3 (100%) | 0.0000 |
| `cofins_saida` | 3 (100%) | '07' |
| `cofins_saida_aliquota` | 3 (100%) | 0.0000 |
| `ipi_cst` | 3 (100%) | '53' |
| `ipi_aliquota` | 3 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 3 (100%) | '999' |
| `preco_cmv` | 3 (100%) | 0.0000 |
| `datahora_alteracao` | 3 (100%) | '2024-06-26 15:30:26' · '2024-08-08 11:14:15' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '00' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 2 (67%) | 0.0000 |
| `icms_pode_desonerado` | 2 (67%) | 'NAO' |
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
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | 1 |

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

