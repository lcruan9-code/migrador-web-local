# Gabarito — Ecmlj

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `ecmlj` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ECMLJ` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 12.333 |
| `ncm` | 10.458 |
| `ajusteestoque` | 3.866 |
| `estoquesaldo` | 3.866 |
| `estoque` | 3.866 |
| `cest` | 1.199 |
| `cliente` | 766 |
| `pagar` | 576 |
| `receber` | 220 |
| `fornecedor` | 104 |
| `unidade` | 46 |
| `grupotributacao` | 25 |
| `cst` | 23 |
| `pagamento` | 15 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **37.366** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 12.333 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12333 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 12333 (100%) | '1' · '2' · '3' |
| `id_grupotributacao` | 12333 (100%) | 15 · 2 · 14 |
| `id_categoria` | 12333 (100%) | 1 |
| `id_cfop` | 12333 (100%) | 355 · 289 |
| `id_cst` | 12333 (100%) | 22 · 15 · 21 |
| `id_ncm` | 12333 (100%) | 495 · 108 · 317 |
| `id_cest` | 12333 (100%) | 1 · 24 · 67 |
| `id_fabricante` | 12333 (100%) | 1 |
| `id_fornecedor` | 12333 (100%) | 1 |
| `id_unidade` | 12333 (100%) | 1 · 40 · 9 |
| `id_subcategoria` | 12333 (100%) | 1 |
| `id_empresa` | 12333 (100%) | 1 |
| `pode_desconto` | 12333 (100%) | 'S' |
| `pode_fracionado` | 12333 (100%) | 'N' · 'S' |
| `pode_balanca` | 12333 (100%) | 'N' · 'S' |
| `pode_lote` | 12333 (100%) | 'N' |
| `pode_comissao` | 12333 (100%) | 'S' |
| `pode_lerpeso` | 12333 (100%) | 'N' |
| `pode_atualizarncm` | 12333 (100%) | 'S' |
| `datahora_cadastro` | 12333 (100%) | '2024-02-28 15:26:46' · '2024-08-28 15:26:46' · '2024-09-16 15:26:46' |
| `datahora_alteracao` | 12333 (100%) | '2024-10-09 15:30:35' · '2024-10-09 15:43:28' |
| `preco_compra` | 12333 (100%) | 0.5500 · 3.2000 · 1.6500 |
| `valor_compra` | 12333 (100%) | 0.5500 · 3.2000 · 1.6500 |
| `preco_custo` | 12333 (100%) | 0.5500 · 3.2000 · 1.6500 |
| `custo_medio` | 12333 (100%) | 0.0000 |
| `preco_venda` | 12333 (100%) | 0.9900 · 4.5000 · 2.5000 |
| `margem_ideal` | 12333 (100%) | 0.0000 |
| `margem_lucro` | 12333 (100%) | 80.0000 · 40.6300 · 51.5200 |
| `desconto_max` | 12333 (100%) | 0.0000 |
| `preco_venda2` | 12333 (100%) | 0.0000 · 9.9900 · 34.9900 |
| `margem_lucro2` | 12333 (100%) | 0.0000 · 37.6000 · 53.5300 |
| `qtd_minimapv2` | 12333 (100%) | 0.0000 |
| `desconto_max2` | 12333 (100%) | 0.0000 |
| `preco_venda3` | 12333 (100%) | 0.0000 · 12.4900 |
| `margem_lucro3` | 12333 (100%) | 0.0000 · 79.0900 |
| `qtd_minimapv3` | 12333 (100%) | 0.0000 |
| `desconto_max3` | 12333 (100%) | 0.0000 |
| `preco_venda4` | 12333 (100%) | 0.0000 |
| `margem_lucro4` | 12333 (100%) | 0.0000 |
| `qtd_minimapv4` | 12333 (100%) | 0.0000 |
| `desconto_max4` | 12333 (100%) | 0.0000 |
| `preco_antigo` | 12333 (100%) | 0.0000 |
| `valor_frete` | 12333 (100%) | 0.0000 |
| `ipi` | 12333 (100%) | 0.0000 |
| `preco_promocao` | 12333 (100%) | 0.9900 · 4.5000 · 2.5000 |
| `comissao` | 12333 (100%) | 0.0000 |
| `comissao_valor` | 12333 (100%) | 0.0000 |
| `fidelidade_pontos` | 12333 (100%) | 0.0000 |
| `estoque` | 12333 (100%) | 3.0000 · 0.0000 · 23.0000 |
| `estoque_minimo` | 12333 (100%) | 3.0000 · 0.0000 |
| `estoque_max` | 12333 (100%) | 0.0000 |
| `estoque_tara` | 12333 (100%) | 0.0000 |
| `qtd_embalagem` | 12333 (100%) | 1.0000 · 10.0000 · 20.0000 |
| `peso_bruto` | 12333 (100%) | 0.0000 |
| `peso_liquido` | 12333 (100%) | 0.0000 |
| `tipo_produto` | 12333 (100%) | 'PRODUTO' |
| `observacoes` | 12333 (100%) | '\nPRODUTO DE MIGRACAO: 2024-10-09 15:31:58' |
| `rms_med` | 12333 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 12333 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 12333 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 12333 (100%) | 0.0000 |
| `comb_valorpartida` | 12333 (100%) | 0.0000 |
| `med_podeatualizar` | 12333 (100%) | 'S' |
| `med_precovendafpop` | 12333 (100%) | 0.0000 |
| `med_margemfpop` | 12333 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 12333 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 12333 (100%) | 0.0000 |
| `med_apresentacaofpop` | 12333 (100%) | 0.0000 |
| `trib_issaliqsaida` | 12333 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 12333 (100%) | 0.0000 · 20.0000 · 18.0000 |
| `trib_icmsaliqredbasecalcsaida` | 12333 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 12333 (100%) | 0.0000 |
| `trib_ipisaida` | 12333 (100%) | '99' · '53' · '50' |
| `trib_ipialiqsaida` | 12333 (100%) | 0.0000 |
| `trib_pissaida` | 12333 (100%) | '01' · '49' · '07' |
| `trib_pisaliqsaida` | 12333 (100%) | 0.6500 · 0.0000 · 1.6500 |
| `trib_cofinssaida` | 12333 (100%) | '01' · '49' · '07' |
| `trib_cofinsaliqsaida` | 12333 (100%) | 3.0000 · 0.0000 · 7.6000 |
| `trib_genero` | 12333 (100%) | '85' · '38' · '73' |
| `nome` | 12332 (100%) | 'CONECTOR P/CABO COAXIAL' · 'DIVISOR P/ANTENA BRASF.E1.S2 900MHZ 8669' · 'GANCHO P PRATILEIRA' |
| `ativo` | 12061 (98%) | '1' |
| `codigo_barras` | 9317 (76%) | '7898161062363' · '7896785450788' · '7898586134232' |
| `referencia` | 1317 (11%) | '7896785450443' · '27896619430164' · '42526940705' |
| `id_unidadeatacado2` | 1180 (10%) | 1 |
| `origem_produto` | 214 (2%) | '2' · '1' · '5' |
| `local` | 3 (0%) | 'N1439506' · 'N1435495' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.458 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10458 (100%) | 1 · 2 · 3 |
| `codigo` | 10458 (100%) | '00000000' · '01019000' · '01061100' |
| `aliquota_nacional` | 10458 (100%) | 4.2000 · 13.4500 · 14.3900 |
| `aliquota_internacional` | 10458 (100%) | 6.2000 · 16.4900 · 20.9600 |
| `aliquota_estadual` | 10458 (100%) | 0.0000 · 18.0000 · 20.0000 |
| `aliquota_municipal` | 10458 (100%) | 0.0000 |
| `vigenciainicio` | 10458 (100%) | '2024-05-20' |
| `vigenciafim` | 10458 (100%) | '2024-06-30' |
| `chave` | 10458 (100%) | '691A69' |
| `versao` | 10458 (100%) | '24.1.E' |
| `ativo` | 10458 (100%) | '1' |
| `descricao` | 9881 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '02' · '01' |

### `ajusteestoque` — 3.866 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3866 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3866 (100%) | 1 |
| `id_localestoque` | 3866 (100%) | 1 |
| `id_produto` | 3866 (100%) | 100000 · 100002 · 100003 |
| `id_usuario` | 3866 (100%) | 1 |
| `estoque_desejado` | 3866 (100%) | 3.0000 · 23.0000 · 1.0000 |
| `estoque_antigo` | 3866 (100%) | 0.0000 |
| `diferenca` | 3866 (100%) | 3.0000 · 23.0000 · 1.0000 |
| `data_hora` | 3866 (100%) | '2024-10-09 15:32:39' |
| `obs` | 3866 (100%) | 'MIGRACAO' |
| `status` | 3866 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.866 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3866 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3866 (100%) | 1 |
| `id_produto` | 3866 (100%) | 100000 · 100002 · 100003 |
| `id_localestoque` | 3866 (100%) | 1 |
| `quantidade` | 3866 (100%) | 3.0000 · 23.0000 · 1.0000 |
| `datahora_alteracao` | 3866 (100%) | '2024-10-09 15:32:39' |

### `estoque` — 3.866 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3866 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3866 (100%) | 1 |
| `id_localestoque` | 3866 (100%) | 1 |
| `id_controle` | 3866 (100%) | 1 · 2 · 3 |
| `id_produto` | 3866 (100%) | 100000 · 100002 · 100003 |
| `quantidade` | 3866 (100%) | 3.0000 · 23.0000 · 1.0000 |
| `data_hora` | 3866 (100%) | '2024-10-09 15:32:39' |
| `operacao` | 3866 (100%) | 'E' |
| `tipo` | 3866 (100%) | 'AE' |
| `descricao_tipo` | 3866 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3866 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.199 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1199 (100%) | 1 · 2 · 3 |
| `cest` | 1199 (100%) | '0000000' · '0100200' · '0100600' |
| `ncm` | 1199 (100%) | '00000000' · '3917' · '40103' |
| `descricao` | 1194 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Correias de transmissao de borracha vulcanizada, de mataria |

### `cliente` — 766 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 766 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 766 (100%) | '9' · '1' |
| `nome` | 766 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `limite_credito` | 766 (100%) | 0.0000 · 5000.0000 · 100.0000 |
| `ativo` | 766 (100%) | '1' |
| `tipo` | 766 (100%) | 'F' · 'J' |
| `id_pais` | 766 (100%) | 34 |
| `id_estado` | 766 (100%) | 22 · 15 · 16 |
| `id_cidade` | 766 (100%) | 51 · 1426 · 1597 |
| `id_estado2` | 766 (100%) | 22 · 15 · 16 |
| `id_cidade2` | 766 (100%) | 51 · 1426 · 1597 |
| `id_empresa` | 766 (100%) | 1 |
| `renda_emp` | 766 (100%) | 0.0000 |
| `renda_conj` | 766 (100%) | 0.0000 |
| `data_cadastro` | 766 (100%) | '2019-09-25' · '2024-02-07' · '2014-03-11' |
| `datahora_alteracao` | 766 (100%) | '2024-06-26 15:30:26' · '2024-10-09 15:30:25' · '2024-10-09 15:40:41' |
| `poupanca` | 766 (100%) | 0.0000 |
| `pode_aprazo` | 766 (100%) | 'S' |
| `pode_cartacobranca` | 766 (100%) | 'S' |
| `tabela_preco` | 766 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 766 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 766 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 766 (100%) | 0.0000 |
| `cpf_cnpj` | 764 (100%) | '00000000000' · '11111111111' · '33333333333' |
| `obs` | 764 (100%) | 'Fone: \nFone: \nFone: ' · 'Fone: 8387829800\nFone: \nFone: ' · 'Fone: \nFone: 83982130672\nFone: ' |
| `numero_cartao` | 764 (100%) | '1' · '2' · '3' |
| `razao_social` | 763 (100%) | 'CONSUMIDOR FINAL' · 'CONSUMIDOR FINAL (NAO APAGAR)' · 'FERREIRA E GONCALVES MATERIAL DE CONSTRUCAO LTDA' |
| `avalista_cpf` | 762 (99%) | '   .   .   -  ' |
| `avalista_fone` | 762 (99%) | '(  )    -    ' |
| `cep` | 761 (99%) | '58375000' · '55900000' · '58360000' |
| `numero` | 760 (99%) | 'SN' · '100' · '02' |
| `endereco` | 760 (99%) | 'R DR FERNANDO PESSOA' · 'RUA TESTE DE MELGACO N. 100' · 'TESTE FANTASIA LTDA' |
| `bairro` | 759 (99%) | 'CENTRO' · 'TESTE CYTI' · 'NAO INFORMADO' |
| `ie` | 502 (66%) | '163568634' · '163641560' · '161168973' |
| `telefone` | 8 (1%) | '(83)98782-9800' · '(83)93242-5879' · '(83)93133-1017' |
| `email_adi` | 7 (1%) | 'impertecconstrucoes@hotmail.com' · 'pjmj122012@gmail.com' · 'valeconstrucaopb@gmail.com' |
| `sexo_adi` | 6 (1%) | ' ' |
| `estcivil_adi` | 6 (1%) | ' ' |
| `referencia` | 6 (1%) | 'SALA 0000C' · 'CASA' · 'PROX A ANTIGA DENOX' |
| `tel_comercial` | 3 (0%) | '(83)98213-0672' · '(83)93133-1000' · '(83)98835-3429' |
| `rg` | 2 (0%) | '102793557' · '3153097' |

_Sempre vazias:_ `im`, `isuf`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+29)_

### `pagar` — 576 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 576 (100%) | 1 · 2 · 3 |
| `id_usuario` | 576 (100%) | 1 |
| `id_empresa` | 576 (100%) | 1 |
| `id_pagamento` | 576 (100%) | 46 |
| `id_planocontas` | 576 (100%) | 108 |
| `id_fornecedor` | 576 (100%) | 3 · 4 · 5 |
| `id_contamovimento` | 576 (100%) | 1 |
| `tipo` | 576 (100%) | 'FP' |
| `status` | 576 (100%) | 'CA' |
| `documento` | 576 (100%) | 'E284070' · 'E275385' · 'E275386' |
| `lancamento` | 576 (100%) | '2024-08-21' · '2024-07-25' · '2024-07-23' |
| `emissao` | 576 (100%) | '2024-08-21 15:30:10' · '2024-07-25 15:30:10' · '2024-07-23 15:30:10' |
| `vencimento` | 576 (100%) | '2024-11-20' · '2024-10-23' · '2024-10-21' |
| `parcela` | 576 (100%) | '3/3' · '2/3' · '1/3' |
| `valor_original` | 576 (100%) | 650.9600 · 394.2300 · 1027.5900 |
| `valor` | 576 (100%) | 650.9600 · 394.2300 · 1027.5900 |
| `valor_desc` | 576 (100%) | 0.0000 |
| `valor_pag` | 576 (100%) | 0.0000 |
| `juros_pag` | 576 (100%) | 0.0000 |
| `multa_pag` | 576 (100%) | 0.0000 |
| `multa` | 576 (100%) | 0.0000 |
| `juros` | 576 (100%) | 0.0000 |
| `historico` | 576 (100%) | 'Migracao: 2024-10-09' |
| `valor_arec` | 576 (100%) | 650.9600 · 394.2300 · 1027.5900 |
| `obs` | 576 (100%) | 'Nota: 284070\nHistorico: NOTA COMPRA 003 - 284070' · 'Nota: 275385\nHistorico: NOTA COMPRA 003 - 275385' · 'Nota: 275386\nHistorico: NOTA COMPRA 003 - 275386' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `receber` — 220 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 220 (100%) | 1 · 2 · 3 |
| `id_empresa` | 220 (100%) | 1 |
| `id_cliente` | 220 (100%) | 7 · 9 · 10 |
| `id_usuario` | 220 (100%) | 1 |
| `id_cobrador` | 220 (100%) | 1 |
| `id_vendedor` | 220 (100%) | 1 |
| `id_operador` | 220 (100%) | 1 |
| `id_pagamento` | 220 (100%) | 6 |
| `id_planocontas` | 220 (100%) | 28 |
| `id_contamovimento` | 220 (100%) | 1 |
| `tipo` | 220 (100%) | 'FD' |
| `status` | 220 (100%) | 'CA' |
| `documento` | 220 (100%) | 'C154' · 'F335' · 'F14011' |
| `lancamento` | 220 (100%) | '2024-03-30' · '2024-03-09' · '2024-10-01' |
| `emissao` | 220 (100%) | '2024-03-30 15:30:03' · '2024-03-09 15:30:03' · '2024-10-01 15:30:03' |
| `vencimento` | 220 (100%) | '2024-03-30' · '2024-04-08' · '2024-10-31' |
| `parcela` | 220 (100%) | '1/1' |
| `valor_original` | 220 (100%) | 314.0800 · 31.9800 · 689.9900 |
| `valor_rec` | 220 (100%) | 0.0000 |
| `juros_rec` | 220 (100%) | 0.0000 |
| `multa_rec` | 220 (100%) | 0.0000 |
| `retencao_rec` | 220 (100%) | 0.0000 |
| `valor_arec` | 220 (100%) | 0.0000 |
| `valor_desconto` | 220 (100%) | 0.0000 |
| `historico` | 220 (100%) | 'Migracao: 2024-10-09' |
| `obs` | 220 (100%) | 'Cliente: GIBRALTAR CONSTRUCOES E INCORPORACOES LT - 2443033 · 'Cliente: CONSTRUTORA LCA - 28515529000167\nHistorico: VENDA · 'Cliente: CONSTRUTORA LCA - JOAO PEDRO LIRA - 28515529000167 |

_Sempre vazias:_ `id_convenio`, `n_documento`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 104 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 104 (100%) | 1 · 2 · 3 |
| `id_empresa` | 104 (100%) | 1 |
| `id_estado` | 104 (100%) | 14 · 15 · 5 |
| `id_cidade` | 104 (100%) | 184 · 1457 · 1413 |
| `tipo` | 104 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 104 (100%) | 'SEL' · 'Outros' |
| `nome` | 104 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'LDF MATERIAL DE CONSTRUCAO LTDA' |
| `razao_social` | 104 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'LOJAO DUFERRO LTDA' |
| `fone` | 104 (100%) | '(  )     -   ' · '(  )     -    ' · '(85)93452-5212' |
| `fax` | 104 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 104 (100%) | '1' |
| `obs` | 102 (98%) | 'Fone: 08332446487\nCel: \nFax: ' · 'Fone: 8534525212\nCel: \nFax: ' · 'Fone: 8333612959\nCel: \nFax: ' |
| `cnpj_cpf` | 75 (72%) | '00.000.000/0000-00' · '02.019.761/0003-82' · '35.065.903/0009-92' |
| `cep` | 75 (72%) | '58028840' · '58411380' · '58135000' |
| `bairro` | 62 (60%) | 'SEM BAIRRO' · 'BAIRRO DOS IPES' · 'DISTRITO INDUSTRIAL' |
| `endereco` | 60 (58%) | 'AV EXPRESSA TANCREDO NEVES' · 'RUA FRANCISCA MARIA DE SOUZA' · 'RUA SEBASTIAO ARAUJO' |
| `numero` | 51 (49%) | '203' · '190' · '404' |
| `ie` | 43 (41%) | '163849528' · '164665161' · '161533825' |
| `email_site` | 19 (18%) | 'MADEBRAZ@HOTMAIL.COM' · 'DENILSON.CHAGAS@HOTMAIL.COM.BR' · 'support@iugu.com' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 46 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 46 (100%) | 1 · 2 · 3 |
| `descricao` | 46 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 46 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 46 (100%) | '2024-06-26 15:30:26' · '2024-10-09 15:20:35' |
| `ativo` | 46 (100%) | '1' |
| `nome` | 21 (46%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 25 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25 (100%) | 1 · 2 · 3 |
| `nome` | 25 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE |
| `uf` | 25 (100%) | 'PA' · 'PB' |
| `id_estado` | 25 (100%) | 14 · 15 |
| `id_ncm` | 25 (100%) | 1 |
| `id_cest` | 25 (100%) | 1 |
| `id_cst` | 25 (100%) | 14 · 15 · 16 |
| `id_cfop` | 25 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 25 (100%) | 414 |
| `id_cfop_devolucao` | 25 (100%) | 23 |
| `id_cfop_transferencia` | 25 (100%) | 311 |
| `ncm` | 25 (100%) | '00000000' |
| `icms_saida_aliquota` | 25 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 25 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 25 (100%) | 0.0000 |
| `pis_saida` | 25 (100%) | '07' · '01' · '02' |
| `pis_saida_aliquota` | 25 (100%) | 0.0000 · 0.6500 · 1.6500 |
| `cofins_saida` | 25 (100%) | '07' · '01' · '02' |
| `cofins_saida_aliquota` | 25 (100%) | 0.0000 · 3.0000 · 7.6000 |
| `ipi_cst` | 25 (100%) | '53' · '99' · '50' |
| `ipi_aliquota` | 25 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 25 (100%) | '999' |
| `preco_cmv` | 25 (100%) | 0.0000 |
| `datahora_alteracao` | 25 (100%) | '2024-06-26 15:30:26' · '2024-10-09 15:33:54' |
| `ativo` | 25 (100%) | '1' |
| `genero` | 24 (96%) | '00' |
| `icms_observacao_fiscal` | 24 (96%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 24 (96%) | 0.0000 |
| `icms_pode_desonerado` | 24 (96%) | 'NAO' |
| `icms_desonerado_aliquota` | 24 (96%) | 0.0000 |
| `icms_efetivo_aliquota` | 24 (96%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 24 (96%) | 0.0000 |
| `icms_st_aliquota` | 24 (96%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 24 (96%) | 0.0000 |
| `icms_isencao_aliquota` | 24 (96%) | 0.0000 |
| `icms_iva` | 24 (96%) | 0.0000 |
| `origem` | 11 (44%) | '1' · '2' · '3' |

_Sempre vazias:_ `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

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

