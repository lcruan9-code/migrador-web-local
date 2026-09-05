# Gabarito — Virtual TEC

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `virtualtec` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\VIRTUAL TEC` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.488 |
| `produto` | 3.514 |
| `ajusteestoque` | 1.304 |
| `estoque` | 1.304 |
| `estoquesaldo` | 1.304 |
| `cest` | 1.232 |
| `cliente` | 1.221 |
| `receber` | 1.192 |
| `fabricante` | 376 |
| `categoria` | 130 |
| `pagar` | 86 |
| `fornecedor` | 51 |
| `unidade` | 40 |
| `grupotributacao` | 5 |
| **TOTAL** | **22.247** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.488 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10488 (100%) | 1 · 2 · 3 |
| `codigo` | 10488 (100%) | '00000000' · '27101932' · '27109900' |
| `ativo` | 10488 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 18.000 · 2.000 · 12.000 |
| `vigenciainicio` | 10458 (100%) | '2023-08-20' |
| `vigenciafim` | 10458 (100%) | '2023-09-30' |
| `chave` | 10458 (100%) | '87CDAB' |
| `versao` | 10458 (100%) | '23.2.C' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.500 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 17.380 · 15.450 |
| `descricao` | 10295 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '10' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 3.514 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3514 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3514 (100%) | '1' · '2' · '3' |
| `nome` | 3514 (100%) | 'ART BRD4550' · 'OLEO CASTROL 10W40 1L' · 'ART BRD4530' |
| `id_grupotributacao` | 3514 (100%) | 2 · 5 · 4 |
| `id_categoria` | 3514 (100%) | 113 · 85 · 119 |
| `id_cfop` | 3514 (100%) | 289 · 355 |
| `id_cst` | 3514 (100%) | 1 · 10 · 6 |
| `id_ncm` | 3514 (100%) | 166 · 2 · 1 |
| `id_cest` | 3514 (100%) | 33 · 50 · 1 |
| `id_fabricante` | 3514 (100%) | 249 · 48 · 193 |
| `id_fornecedor` | 3514 (100%) | 1 · 19 · 13 |
| `id_unidade` | 3514 (100%) | 1 · 16 · 4 |
| `id_subcategoria` | 3514 (100%) | 1 |
| `id_empresa` | 3514 (100%) | 1 |
| `pode_desconto` | 3514 (100%) | 'S' |
| `pode_fracionado` | 3514 (100%) | 'N' · 'S' |
| `pode_balanca` | 3514 (100%) | 'N' · 'S' |
| `pode_lote` | 3514 (100%) | 'N' |
| `pode_comissao` | 3514 (100%) | 'S' |
| `pode_lerpeso` | 3514 (100%) | 'N' |
| `pode_atualizarncm` | 3514 (100%) | 'S' |
| `datahora_cadastro` | 3514 (100%) | '2015-07-21 15:22:18' · '2015-07-22 15:22:18' · '2015-07-24 15:22:18' |
| `datahora_alteracao` | 3514 (100%) | '2023-11-20 15:22:23' · '2023-11-20 15:24:12' |
| `qtd_embalagem` | 3514 (100%) | 1.000 |
| `tipo_produto` | 3514 (100%) | 'PRODUTO' |
| `ativo` | 3514 (100%) | '1' |
| `observacoes` | 3514 (100%) | '\nPRODUTO DE MIGRACAO: 2023-11-20 15:22:40' |
| `rms_med` | 3514 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 3514 (100%) | 'S' |
| `trib_pissaida` | 3514 (100%) | '07' |
| `trib_cofinssaida` | 3514 (100%) | '07' |
| `trib_genero` | 3514 (100%) | '87' · '27' · '00' |
| `preco_venda` | 3398 (97%) | 45.000 · 30.000 · 60.000 |
| `codigo_barras` | 3063 (87%) | '7890210000012' · '7890210000029' · '7890210000036' |
| `referencia` | 2685 (76%) | 'BRD4550' · '10W40' · 'BRD4530' |
| `custo_medio` | 1402 (40%) | 35.000 · 220.000 · 380.000 |
| `trib_ipisaida` | 1309 (37%) | '  ' · '52' |
| `estoque` | 1304 (37%) | 1.000 · 11.000 · 5.000 |
| `preco_compra` | 901 (26%) | 35.000 · 50.000 · 61.000 |
| `valor_compra` | 901 (26%) | 35.000 · 50.000 · 61.000 |
| `preco_custo` | 901 (26%) | 35.000 · 50.000 · 61.000 |
| `margem_lucro` | 799 (23%) | 71.430 · 80.000 · 1768.850 |
| `descricao` | 582 (17%) | 'UNO 84/91, UNO MILLE 91/98, PREMIO 85/91, ELBA 86/91, 147 B · 'ELBA91/96 FIORINO91/... PREMIO91/96 UNO92/... UNO MILLE92/. · 'MONZA CLASSIC KADETT IPANEMA 08/89- 1.8' |
| `preco_venda2` | 530 (15%) | 40.000 · 36.000 · 50.000 |
| `preco_venda3` | 317 (9%) | 50.000 · 38.000 · 95.000 |
| `margem_lucro2` | 32 (1%) | 162.500 · 62.160 · 63.640 |
| `trib_icmsaliqsaida` | 21 (1%) | 18.000 |
| `local` | 10 (0%) | '2C' · 'RUA A P 1 ESC 1' · 'RUA P1 ESC 1' |
| `margem_lucro3` | 9 (0%) | 175.000 · 14.560 · 159.930 |
| `preco_venda4` | 6 (0%) | 50.000 · 9.847 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `estoque_minimo` | 1 (0%) | 30.000 |
| `estoque_max` | 1 (0%) | 30.000 |
| `peso_bruto` | 1 (0%) | 50.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`
 _(+20)_

### `ajusteestoque` — 1.304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1304 (100%) | 1 |
| `id_localestoque` | 1304 (100%) | 1 |
| `id_produto` | 1304 (100%) | 100019 · 100030 · 100043 |
| `id_usuario` | 1304 (100%) | 1 |
| `estoque_desejado` | 1304 (100%) | 1.000 · 11.000 · 5.000 |
| `diferenca` | 1304 (100%) | 1.000 · 11.000 · 5.000 |
| `data_hora` | 1304 (100%) | '2023-11-20 15:22:44' |
| `obs` | 1304 (100%) | 'MIGRACAO' |
| `status` | 1304 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 1.304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1304 (100%) | 1 |
| `id_localestoque` | 1304 (100%) | 1 |
| `id_controle` | 1304 (100%) | 1 · 2 · 3 |
| `id_produto` | 1304 (100%) | 100019 · 100030 · 100043 |
| `quantidade` | 1304 (100%) | 1.000 · 11.000 · 5.000 |
| `data_hora` | 1304 (100%) | '2023-11-20 15:22:44' |
| `operacao` | 1304 (100%) | 'E' |
| `tipo` | 1304 (100%) | 'AE' |
| `descricao_tipo` | 1304 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1304 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1304 (100%) | 1 |
| `id_produto` | 1304 (100%) | 100019 · 100030 · 100043 |
| `id_localestoque` | 1304 (100%) | 1 |
| `quantidade` | 1304 (100%) | 1.000 · 11.000 · 5.000 |
| `datahora_alteracao` | 1304 (100%) | '2023-11-20 15:22:45' |

### `cest` — 1.232 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1232 (100%) | 1 · 2 · 3 |
| `cest` | 1232 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1232 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1231 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `cliente` — 1.221 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1221 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1221 (100%) | '9' · '1' |
| `nome` | 1221 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE BALCAO' |
| `ativo` | 1221 (100%) | '1' |
| `tipo` | 1221 (100%) | 'F' · 'J' |
| `id_pais` | 1221 (100%) | 34 |
| `id_estado` | 1221 (100%) | 22 · 16 · 24 |
| `id_cidade` | 1221 (100%) | 51 · 1510 · 3541 |
| `id_estado2` | 1221 (100%) | 22 · 16 · 24 |
| `id_cidade2` | 1221 (100%) | 51 · 1510 · 3541 |
| `id_empresa` | 1221 (100%) | 1 |
| `data_cadastro` | 1221 (100%) | '2019-09-25' · '2015-07-21' · '2015-07-22' |
| `pode_aprazo` | 1221 (100%) | 'S' |
| `pode_cartacobranca` | 1221 (100%) | 'S' |
| `tabela_preco` | 1221 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1221 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1221 (100%) | '(  )    -    ' |
| `numero` | 1220 (100%) | 'SN' · '13' · '12' |
| `obs` | 1219 (100%) | 'FONE-1: \nFONE-2: \nCEL: \nOBS: \nMIGRACAO: 2023-11-20' · 'FONE-1: (87)8849-2044\nFONE-2: (87)8806-9492\nCEL: (87)8872 · 'FONE-1: (87)8872-2430\nFONE-2: (87)8869-0522\nCEL: (87)8849 |
| `numero_cartao` | 1219 (100%) | '1' · '2' · '3' |
| `avalista_cpf` | 1215 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1215 (100%) | '(  )    -    ' |
| `telefone` | 395 (32%) | '(87)98849-2044' · '(87)98872-2430' · '(87)98824-8732' |
| `endereco` | 278 (23%) | 'AVPADRECICERO' · 'AV PADRE CICERO' · 'RUA 51' |
| `bairro` | 258 (21%) | 'JOAO DE DEUS' · 'COHAB 4' · 'QUATI 1' |
| `cpf_cnpj` | 242 (20%) | '00000000000' · '03588825401' · '07775640413' |
| `rg` | 158 (13%) | '8194853' · '1458915000 SSP BA' · '5920517' |
| `nascimento_adi` | 142 (12%) | '1981-07-27' · '1988-10-26' · '1974-06-14' |
| `orgao` | 71 (6%) | 'SSP' · 'SSP BA' · 'SSP PE' |
| `tel_comercial` | 42 (3%) | '(87)98806-9492' · '(87)98869-0522' · '(87)98804-5711' |
| `cep` | 32 (3%) | '56300000' · '56316680' · '56330000' |
| `apelido_adi` | 18 (1%) | 'BORRACHARIA SOUZA' · 'AUTO ELETRICA VITORI' · 'LX ENGENHARIA' |
| `limite_credito` | 13 (1%) | 1500.000 · 2000.000 · 800.000 |
| `razao_social` | 13 (1%) | 'CICERO LUIS' · 'REDE MAQUINAS COMERCIO E SERVICOS DE MAQUINA' · 'SODIPE DISTRIBUIDORA DE PECAS LTDA' |
| `fax` | 11 (1%) | '(87)98872-2430' · '(87)98849-2044' · '(87)98816-1007' |
| `sexo_adi` | 8 (1%) | ' ' |
| `estcivil_adi` | 8 (1%) | ' ' |
| `datahora_alteracao` | 8 (1%) | '2023-07-06 09:38:33' · '2023-11-20 15:20:07' · '2023-11-20 15:19:52' |
| `ie` | 8 (1%) | '6820661' · '0137804768' · '074055534' |
| `email_adi` | 1 (0%) | 'victorcosta@redemaquinas,com' |

_Sempre vazias:_ `im`, `referencia`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+29)_

### `receber` — 1.192 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1192 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1192 (100%) | 1 |
| `id_cliente` | 1192 (100%) | 23 · 185 · 184 |
| `id_usuario` | 1192 (100%) | 1 |
| `id_cobrador` | 1192 (100%) | 1 |
| `id_vendedor` | 1192 (100%) | 1 |
| `id_operador` | 1192 (100%) | 1 |
| `id_pagamento` | 1192 (100%) | 6 |
| `id_planocontas` | 1192 (100%) | 28 |
| `id_contamovimento` | 1192 (100%) | 1 |
| `tipo` | 1192 (100%) | 'FD' |
| `status` | 1192 (100%) | 'CA' |
| `documento` | 1192 (100%) | '00' |
| `lancamento` | 1192 (100%) | '2016-03-01' · '2016-04-28' · '2016-04-29' |
| `emissao` | 1192 (100%) | '2016-03-01 14:59:59' · '2016-04-28 14:59:59' · '2016-04-29 14:59:59' |
| `vencimento` | 1192 (100%) | '2016-03-01' · '2016-05-28' · '2016-05-15' |
| `parcela` | 1192 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 1192 (100%) | 15.680 · 100.000 · 294.000 |
| `historico` | 1192 (100%) | 'MIGRACAO: 2023-11-20' |
| `obs` | 1192 (100%) | 'TIPO: DP\nVALOR RS: 105.00\nDESCONTO RS: 0.00\nDATA PAG: 20 · 'TIPO: DP\nVALOR RS: 100.00\nDESCONTO RS: 0.00\nDATA PAG: \n · 'TIPO: DP\nVALOR RS: 294.00\nDESCONTO RS: 0.00\nDATA PAG: 20 |
| `n_documento` | 1191 (100%) | '34' · '239' · '235' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fabricante` — 376 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 376 (100%) | 1 · 2 · 3 |
| `nome` | 376 (100%) | 'PADRAO' · '3-RHO' · 'AC DELCO' |
| `datahora_alteracao` | 376 (100%) | '2023-07-06 09:38:33' · '2023-11-20 12:32:29' |
| `ativo` | 376 (100%) | '1' |

### `categoria` — 130 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 130 (100%) | 1 · 2 · 3 |
| `nome` | 130 (100%) | 'PADRAO' · ' BOMBA D AGUABMM0944' · 'ABRAC. INFORCA GATO' |
| `pode_gourmet` | 130 (100%) | 'SIM' |
| `datahora_alteracao` | 130 (100%) | '2023-07-06 09:38:33' · '2023-11-20 12:53:23' |
| `ativo` | 130 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `pagar` — 86 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 86 (100%) | 1 · 2 · 3 |
| `id_usuario` | 86 (100%) | 1 |
| `id_empresa` | 86 (100%) | 1 |
| `id_pagamento` | 86 (100%) | 46 |
| `id_planocontas` | 86 (100%) | 108 |
| `id_fornecedor` | 86 (100%) | 16 · 15 · 13 |
| `id_contamovimento` | 86 (100%) | 1 |
| `tipo` | 86 (100%) | 'FP' |
| `status` | 86 (100%) | 'CA' |
| `documento` | 86 (100%) | '00' |
| `lancamento` | 86 (100%) | '2016-06-30' · '2016-07-12' · '2016-07-14' |
| `emissao` | 86 (100%) | '2016-06-30 15:14:54' · '2016-07-12 15:14:54' · '2016-07-14 15:14:54' |
| `vencimento` | 86 (100%) | '2016-07-30' · '2016-08-29' · '2016-09-28' |
| `parcela` | 86 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 86 (100%) | 542.340 · 132.230 · 228.490 |
| `valor` | 86 (100%) | 542.340 · 132.230 · 228.490 |
| `historico` | 86 (100%) | 'MIGRACAO: 2023-11-20' |
| `valor_arec` | 86 (100%) | 542.340 · 132.230 · 228.490 |
| `obs` | 86 (100%) | 'TIPO: DP\nDOC: 4304\nDESCRICAO: 02 - COMPRA A PRAZO\n' · 'TIPO: DP\nDOC: 2969\nDESCRICAO: 02 - COMPRA A PRAZO\n' · 'TIPO: DP\nDOC: 17\nDESCRICAO: 02 - COMPRA A PRAZO\n' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 51 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 51 (100%) | 1 · 2 · 3 |
| `id_empresa` | 51 (100%) | 1 |
| `id_estado` | 51 (100%) | 14 · 16 |
| `id_cidade` | 51 (100%) | 184 · 1510 · 1640 |
| `tipo` | 51 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 51 (100%) | 'SEL' · 'Outros' |
| `nome` | 51 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR DIVERSOS' |
| `fone` | 51 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 51 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 51 (100%) | '1' |
| `obs` | 49 (96%) | 'OBS: \nFONE-1: \nFONE-2: \nMIGRACAO: 2023-11-20' · 'OBS: \nFONE-1: \nFONE-2: (71)3362-3338\nMIGRACAO: 2023-11-2 · 'OBS: ALBERTO FEIRA DE SANTANA\nFONE-1: \nFONE-2: (75)9231-8 |
| `bairro` | 33 (65%) | 'SEM BAIRRO' · 'CONCEICAO I' · 'JOSE MARIA' |
| `endereco` | 32 (63%) | 'RUA ITUACU 87' · 'AVENIDA 7 DE SETEMBRO N 326' · 'RUA EVARISTO DA VEIGA N 188' |
| `razao_social` | 29 (57%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'JOSENILSON FERREIRA DE ABREU' |
| `cnpj_cpf` | 29 (57%) | '00.000.000/0000-00' · '04.009.795/0001-50' · '18.510.865/0001-63' |
| `ie` | 24 (47%) | '053660382' · '034232478' · '020423209' |
| `cep` | 21 (41%) | '44065618' · '52070100' · '06713170' |
| `numero` | 11 (22%) | '149' · '860' · '90' |
| `email_site` | 1 (2%) | 'alberto.piaui@hotmail.com' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 40 (100%) | '2023-07-06 09:38:33' · '2023-11-20 11:39:21' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 21 (52%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM · '\|  CST 10  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM |
| `uf` | 5 (100%) | 'PA' · 'PE' |
| `id_estado` | 5 (100%) | 14 · 16 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 1 · 2 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' |
| `cofins_saida` | 5 (100%) | '07' |
| `datahora_alteracao` | 5 (100%) | '2023-07-06 09:38:33' · '2023-11-20 15:19:14' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '87' · '90' · '84' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (20%) | '53' |
| `ipi_codigo_enquadramento` | 1 (20%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

