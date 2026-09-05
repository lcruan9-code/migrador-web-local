# Gabarito — MAIS Simpples Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `maissimpplessistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MAIS SIMPPLES SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 123 |
| `receber` | 91 |
| `ajusteestoque` | 83 |
| `estoque` | 83 |
| `estoquesaldo` | 83 |
| `cliente` | 59 |
| `unidade` | 36 |
| `categoria` | 2 |
| `grupotributacao` | 2 |
| **TOTAL** | **562** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 123 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 123 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 123 (100%) | '000004' · '000005' · '000006' |
| `nome` | 123 (100%) | 'REMENDO DE PNEUS' · 'CONJUNTO DA 150 LPM' · 'VELA DA 150' |
| `id_grupotributacao` | 123 (100%) | 2 |
| `id_categoria` | 123 (100%) | 1 |
| `id_cfop` | 123 (100%) | 289 |
| `id_cst` | 123 (100%) | 14 |
| `id_ncm` | 123 (100%) | 1 |
| `id_cest` | 123 (100%) | 1 |
| `id_fabricante` | 123 (100%) | 1 |
| `id_fornecedor` | 123 (100%) | 1 |
| `id_unidade` | 123 (100%) | 1 |
| `id_subcategoria` | 123 (100%) | 1 |
| `id_empresa` | 123 (100%) | 1 |
| `pode_desconto` | 123 (100%) | 'S' |
| `pode_fracionado` | 123 (100%) | 'N' |
| `pode_balanca` | 123 (100%) | 'N' |
| `pode_lote` | 123 (100%) | 'N' |
| `pode_comissao` | 123 (100%) | 'S' |
| `pode_lerpeso` | 123 (100%) | 'N' |
| `pode_atualizarncm` | 123 (100%) | 'S' |
| `datahora_cadastro` | 123 (100%) | '2023-02-27 16:33:28' · '2023-02-28 16:33:28' · '2023-03-21 16:33:28' |
| `datahora_alteracao` | 123 (100%) | '2023-05-11 16:40:22' · '2023-05-11 16:48:50' |
| `preco_compra` | 123 (100%) | 2.000 · 64.990 · 5.000 |
| `valor_compra` | 123 (100%) | 2.000 · 64.990 · 5.000 |
| `preco_custo` | 123 (100%) | 2.000 · 64.990 · 5.000 |
| `preco_venda` | 123 (100%) | 10.000 · 130.000 · 20.000 |
| `estoque_minimo` | 123 (100%) | 10.000 · 2.000 · 3.000 |
| `qtd_embalagem` | 123 (100%) | 1.000 |
| `tipo_produto` | 123 (100%) | 'PRODUTO' |
| `ativo` | 123 (100%) | '1' |
| `observacoes` | 123 (100%) | '\nPRODUTO DE MIGRACAO: 2023-05-11 16:40:23' |
| `rms_med` | 123 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 123 (100%) | 'S' |
| `trib_pissaida` | 123 (100%) | '99' |
| `trib_cofinssaida` | 123 (100%) | '99' |
| `trib_genero` | 123 (100%) | '00' |
| `margem_lucro` | 121 (98%) | 400.000 · 100.030 · 300.000 |
| `estoque` | 83 (67%) | 1.000 · 10.000 · 5.000 |
| `codigo_barras` | 71 (58%) | '7898630820562' · '7898913974425' · '7896636550827' |
| `referencia` | 2 (2%) | '24647' · '206520' |
| `tipo_med` | 1 (1%) | ' ' |
| `linha_med` | 1 (1%) | ' ' |
| `portaria_med` | 1 (1%) | ' ' |
| `med_classeterapeutica` | 1 (1%) | ' ' |
| `med_unidademedida` | 1 (1%) | ' ' |
| `med_usoprolongado` | 1 (1%) | ' ' |
| `trib_ipisaida` | 1 (1%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`
 _(+25)_

### `receber` — 91 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 91 (100%) | 1 · 2 · 3 |
| `id_empresa` | 91 (100%) | 1 |
| `id_cliente` | 91 (100%) | 8 · 6 · 15 |
| `id_usuario` | 91 (100%) | 1 |
| `id_cobrador` | 91 (100%) | 1 |
| `id_vendedor` | 91 (100%) | 1 |
| `id_operador` | 91 (100%) | 1 |
| `id_pagamento` | 91 (100%) | 6 · 1 |
| `id_planocontas` | 91 (100%) | 28 |
| `id_contamovimento` | 91 (100%) | 1 |
| `tipo` | 91 (100%) | 'FD' |
| `status` | 91 (100%) | 'CA' · 'CR' |
| `documento` | 91 (100%) | '00' |
| `n_documento` | 91 (100%) | '000012/01' · '000018/01' · '000025/01' |
| `vencimento` | 91 (100%) | '2023-04-23' · '2023-04-24' · '2023-04-27' |
| `parcela` | 91 (100%) | '1/1' |
| `valor_original` | 91 (100%) | 20.000 · 117.000 · 10.000 |
| `historico` | 91 (100%) | 'MIGRACAO INFORTEC: 2023-05-11 16:38:49' · 'MIGRACAO INFORTEC: 2023-05-11 16:39:11' |
| `obs` | 91 (100%) | 'COD VENDA: 000012\nTIPO: CREDIÃRIO\nCUPOM: ' · 'COD VENDA: 000018\nTIPO: CREDIÃRIO\nCUPOM: ' · 'COD VENDA: 000025\nTIPO: CREDIÃRIO\nCUPOM: ' |
| `lancamento` | 90 (99%) | '2023-03-23' · '2023-03-24' · '2023-03-27' |
| `emissao` | 90 (99%) | '2023-03-23 16:38:49' · '2023-03-24 16:38:49' · '2023-03-27 16:38:49' |
| `valor_rec` | 36 (40%) | 30.000 · 58.000 · 150.000 |
| `data_rec` | 36 (40%) | '2023-03-29' · '2023-04-13' · '2023-04-22' |

_Sempre vazias:_ `id_convenio`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `ajusteestoque` — 83 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 83 (100%) | 1 · 2 · 3 |
| `id_empresa` | 83 (100%) | 1 |
| `id_localestoque` | 83 (100%) | 1 |
| `id_produto` | 83 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 83 (100%) | 1 |
| `estoque_desejado` | 83 (100%) | 1.000 · 10.000 · 5.000 |
| `diferenca` | 83 (100%) | 1.000 · 10.000 · 5.000 |
| `data_hora` | 83 (100%) | '2023-05-11 16:44:59' |
| `obs` | 83 (100%) | 'MIGRACAO' |
| `status` | 83 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 83 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 83 (100%) | 1 · 2 · 3 |
| `id_empresa` | 83 (100%) | 1 |
| `id_localestoque` | 83 (100%) | 1 |
| `id_controle` | 83 (100%) | 1 · 2 · 3 |
| `id_produto` | 83 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 83 (100%) | 1.000 · 10.000 · 5.000 |
| `data_hora` | 83 (100%) | '2023-05-11 16:44:59' |
| `operacao` | 83 (100%) | 'E' |
| `tipo` | 83 (100%) | 'AE' |
| `descricao_tipo` | 83 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 83 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 83 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 83 (100%) | 1 · 2 · 3 |
| `id_empresa` | 83 (100%) | 1 |
| `id_produto` | 83 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 83 (100%) | 1 |
| `quantidade` | 83 (100%) | 1.000 · 10.000 · 5.000 |
| `datahora_alteracao` | 83 (100%) | '2023-05-11 16:44:59' |

### `cliente` — 59 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 59 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 59 (100%) | '9' |
| `nome` | 59 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ZE VERNANCE' |
| `ativo` | 59 (100%) | '1' |
| `tipo` | 59 (100%) | 'F' |
| `id_pais` | 59 (100%) | 34 |
| `id_estado` | 59 (100%) | 22 · 15 |
| `id_cidade` | 59 (100%) | 51 · 1293 · 1294 |
| `id_estado2` | 59 (100%) | 22 · 15 |
| `id_cidade2` | 59 (100%) | 51 · 1293 · 1294 |
| `id_empresa` | 59 (100%) | 1 |
| `data_cadastro` | 59 (100%) | '2019-09-25' · '2023-03-22' · '2023-03-23' |
| `pode_aprazo` | 59 (100%) | 'S' |
| `pode_cartacobranca` | 59 (100%) | 'S' |
| `tabela_preco` | 59 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 59 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 59 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 57 (97%) | '00000000000' · '83793085066' · '23814974042' |
| `numero` | 57 (97%) | 'SN' |
| `obs` | 57 (97%) | 'FONE-1: \nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO DESTAK SISTEM |
| `avalista_cpf` | 56 (95%) | '   .   .   -  ' |
| `avalista_fone` | 56 (95%) | '(  )    -    ' |
| `limite_credito` | 56 (95%) | 1000.000 · 300.000 · 400.000 |
| `apelido_adi` | 38 (64%) | 'ZÃ© ' · 'JoÃ£o ' · 'Helio ' |
| `sexo_adi` | 5 (8%) | ' ' |
| `estcivil_adi` | 5 (8%) | ' ' |
| `datahora_alteracao` | 5 (8%) | '2022-04-20 10:31:31' · '2023-05-11 16:48:28' · '2023-05-11 16:48:21' |
| `endereco` | 3 (5%) | 'RUAPROJETADA' |
| `cep` | 2 (3%) | '58778000' · '46300000' |
| `bairro` | 1 (2%) | 'VILA SAO FRANCISCO' |

_Sempre vazias:_ `ie`, `im`, `rg`, `razao_social`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`
 _(+39)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2022-04-20 10:31:31' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'GRUPO 1' |
| `datahora_alteracao` | 2 (100%) | '2022-04-20 10:31:31' · '2023-05-11 16:11:04' |
| `ativo` | 2 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'RN' |
| `id_estado` | 2 (100%) | 14 · 20 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' · '99' |
| `cofins_saida` | 2 (100%) | '07' · '99' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

