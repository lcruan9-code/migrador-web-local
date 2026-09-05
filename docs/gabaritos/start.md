# Gabarito — Start

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `start` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\START` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `4 - OBS BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 14.876 |
| `ajusteestoque` | 11.552 |
| `estoque` | 11.552 |
| `estoquesaldo` | 11.552 |
| `ncm` | 10.342 |
| `cest` | 1.252 |
| `pagar` | 114 |
| `fornecedor` | 112 |
| `unidade` | 43 |
| `grupotributacao` | 13 |
| `categoria` | 3 |
| **TOTAL** | **61.411** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 14.876 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14876 (100%) | 100000 · 100001 · 100002 |
| `nome` | 14876 (100%) | 'VESTIDO ESTAMPADO / PATCH FLOWERS / M' · 'VESTIDO ESTAMPADO / WINTER FLOWERS / P' · 'SAIA CURTA COM BABADO / PATCH FLOWERS / G' |
| `id_categoria` | 14876 (100%) | 1 · 2 |
| `id_cfop` | 14876 (100%) | 289 |
| `id_cst` | 14876 (100%) | 14 · 13 |
| `id_ncm` | 14876 (100%) | 39 · 43 · 53 |
| `id_cest` | 14876 (100%) | 6 · 1 · 3 |
| `id_fabricante` | 14876 (100%) | 1 |
| `id_fornecedor` | 14876 (100%) | 3 · 4 · 5 |
| `id_unidade` | 14876 (100%) | 1 · 41 · 16 |
| `id_subcategoria` | 14876 (100%) | 1 |
| `id_empresa` | 14876 (100%) | 1 |
| `pode_desconto` | 14876 (100%) | 'S' |
| `pode_fracionado` | 14876 (100%) | 'N' |
| `pode_balanca` | 14876 (100%) | 'N' |
| `pode_lote` | 14876 (100%) | 'N' |
| `pode_comissao` | 14876 (100%) | 'N' |
| `pode_lerpeso` | 14876 (100%) | 'N' |
| `pode_atualizarncm` | 14876 (100%) | 'N' |
| `datahora_cadastro` | 14876 (100%) | '2022-10-19 11:23:18' |
| `datahora_alteracao` | 14876 (100%) | '2022-10-19 11:23:19' · '2022-10-19 12:01:45' |
| `qtd_embalagem` | 14876 (100%) | 1.000 |
| `tipo_produto` | 14876 (100%) | 'PRODUTO' |
| `ativo` | 14876 (100%) | '1' |
| `observacoes` | 14876 (100%) | '\nPRODUTO DE MIGRACAO: 2022-10-19 11:24:16' |
| `rms_med` | 14876 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 14876 (100%) | 'S' |
| `trib_pissaida` | 14876 (100%) | '70' · '99' · '01' |
| `trib_cofinssaida` | 14876 (100%) | '70' · '99' · '01' |
| `trib_genero` | 14876 (100%) | '61' · '62' · '64' |
| `preco_venda` | 14874 (100%) | 296.800 · 182.800 · 205.000 |
| `codigo` | 14863 (100%) | '302887' · '302889' · '302890' |
| `descricao` | 14628 (98%) | 'VESTIDO ESTAMPADO / PATCH FLO' · 'VESTIDO ESTAMPADO / WINTER FL' · 'SAIA CURTA COM BABADO / PATCH' |
| `id_grupotributacao` | 14298 (96%) | 9 · 13 · 3 |
| `preco_compra` | 12763 (86%) | 129.900 · 79.900 · 89.900 |
| `valor_compra` | 12763 (86%) | 129.900 · 79.900 · 89.900 |
| `preco_custo` | 12763 (86%) | 129.900 · 79.900 · 89.900 |
| `margem_lucro` | 12763 (86%) | 128.480 · 128.790 · 128.030 |
| `preco_venda2` | 12763 (86%) | 220.830 · 135.830 · 152.830 |
| `preco_venda3` | 12763 (86%) | 194.850 · 119.850 · 134.850 |
| `margem_lucro2` | 12762 (86%) | 70.000 · 70.020 · 70.010 |
| `margem_lucro3` | 12762 (86%) | 50.000 · 50.020 · 50.010 |
| `trib_icmsaliqsaida` | 12402 (83%) | 7.000 · 12.000 · 4.000 |
| `codigo_barras` | 11974 (80%) | '7890588812569' · '7890588758997' · '7890588812903' |
| `estoque` | 11552 (78%) | 1.000 · 2.000 · 3.000 |
| `referencia` | 3148 (21%) | 'SEM GTIN' · '31049' · '31061' |
| `estoque_minimo` | 1936 (13%) | 1.000 · 2.000 · 3.000 |
| `trib_pisaliqsaida` | 692 (5%) | 1.650 · 0.650 · 70.000 |
| `trib_cofinsaliqsaida` | 687 (5%) | 7.600 · 3.000 |
| `origem_produto` | 128 (1%) | '1' · '5' |
| `tipo_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`
 _(+16)_

### `ajusteestoque` — 11.552 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11552 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11552 (100%) | 1 |
| `id_localestoque` | 11552 (100%) | 1 |
| `id_produto` | 11552 (100%) | 100000 · 100002 · 100003 |
| `id_usuario` | 11552 (100%) | 1 |
| `estoque_desejado` | 11552 (100%) | 1.000 · 2.000 · 3.000 |
| `diferenca` | 11552 (100%) | 1.000 · 2.000 · 3.000 |
| `data_hora` | 11552 (100%) | '2022-10-19 11:25:30' |
| `obs` | 11552 (100%) | 'MIGRACAO' |
| `status` | 11552 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 11.552 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11552 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11552 (100%) | 1 |
| `id_localestoque` | 11552 (100%) | 1 |
| `id_controle` | 11552 (100%) | 1 · 2 · 3 |
| `id_produto` | 11552 (100%) | 100000 · 100002 · 100003 |
| `quantidade` | 11552 (100%) | 1.000 · 2.000 · 3.000 |
| `data_hora` | 11552 (100%) | '2022-10-19 11:25:30' |
| `operacao` | 11552 (100%) | 'E' |
| `tipo` | 11552 (100%) | 'AE' |
| `descricao_tipo` | 11552 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 11552 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 11.552 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11552 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11552 (100%) | 1 |
| `id_produto` | 11552 (100%) | 100000 · 100002 · 100003 |
| `id_localestoque` | 11552 (100%) | 1 |
| `quantidade` | 11552 (100%) | 1.000 · 2.000 · 3.000 |
| `datahora_alteracao` | 11552 (100%) | '2022-10-19 11:25:31' |

### `ncm` — 10.342 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10342 (100%) | 1 · 2 · 3 |
| `codigo` | 10342 (100%) | '00000000' · '30042095' · '39042200' |
| `ativo` | 10342 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 15.780 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 15.450 · 23.790 |
| `aliquota_estadual` | 10336 (100%) | 18.000 · 12.000 · 25.000 |
| `descricao` | 10196 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 421 (4%) | '01' · '11' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.252 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1252 (100%) | 1 · 2 · 3 |
| `cest` | 1252 (100%) | '0000000' · '2803800' · '2805000' |
| `ncm` | 1252 (100%) | '00000000' · '39269090' · '62171000' |
| `descricao` | 1252 (100%) | 'PADRAO' · 'Outras obras de plasticos' · 'Outros acessarios confeccionados, de vestuario' |

### `pagar` — 114 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 114 (100%) | 1 · 2 · 3 |
| `id_usuario` | 114 (100%) | 1 |
| `id_empresa` | 114 (100%) | 1 |
| `id_pagamento` | 114 (100%) | 46 |
| `id_planocontas` | 114 (100%) | 108 |
| `id_fornecedor` | 114 (100%) | 6 · 37 · 3 |
| `id_contamovimento` | 114 (100%) | 1 |
| `tipo` | 114 (100%) | 'FP' |
| `status` | 114 (100%) | 'CA' |
| `documento` | 114 (100%) | '00' |
| `lancamento` | 114 (100%) | '2022-02-10' · '2022-06-03' · '2022-06-07' |
| `emissao` | 114 (100%) | '2022-02-10 11:22:36' · '2022-06-03 11:22:36' · '2022-06-07 11:22:36' |
| `vencimento` | 114 (100%) | '2022-10-24' · '2022-10-21' · '2022-10-31' |
| `parcela` | 114 (100%) | '4/4' · '9/9' · '3/3' |
| `valor_original` | 114 (100%) | 445.440 · 316.800 · 52.860 |
| `valor` | 114 (100%) | 445.440 · 316.800 · 52.860 |
| `historico` | 114 (100%) | 'DOC:  004\nHISTORICO:  Pagamento No.: 4/4 do Pedido de Comp · 'DOC:  009\nHISTORICO:  Pagamento No.: 9/9 do Pedido de Comp |
| `obs` | 114 (100%) | 'MIGRACAO START: 2022-10-19 11:22:36' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fornecedor` — 112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 112 (100%) | 1 · 2 · 3 |
| `id_empresa` | 112 (100%) | 1 |
| `id_estado` | 112 (100%) | 14 · 26 · 8 |
| `id_cidade` | 112 (100%) | 184 · 4535 · 3142 |
| `tipo` | 112 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 112 (100%) | 'SEL' · 'Outros' |
| `nome` | 112 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'KAESSE - BANA BANA CONFECCOES LTDA' |
| `fone` | 112 (100%) | '(  )    -    ' |
| `fax` | 112 (100%) | '(  )    -    ' |
| `ativo` | 112 (100%) | '1' |
| `obs` | 110 (98%) | 'FONE-1:  4735334240\nFONE-2:  \nFONE-3:  \nFAX:  \nCEL:  \n · 'FONE-1:  5136625038\nFONE-2:  \nFONE-3:  \nFAX:  \nCEL:  \n · 'FONE-1:  \nFONE-2:  \nFONE-3:  \nFAX:  \nCEL:  \n\nMIGRACAO |
| `razao_social` | 97 (87%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'KAESSE - BANA BANA CONFECCOES LTDA' |
| `cnpj_cpf` | 97 (87%) | '00.000.000/0000-00' · '05.882.648/0001-52' · '08.741.899/0017-72' |
| `bairro` | 97 (87%) | 'SEM BAIRRO' · 'CENTRO' · 'CIVIT II' |
| `ie` | 95 (85%) | '254632629' · '083211519' · '0034042650082' |
| `endereco` | 95 (85%) | 'RUA PREF. VERGILIO SCHELLER' · 'AV TALMA RODRIGUES RIBEIRO' · 'PARA DE MINAS' |
| `cep` | 95 (85%) | '88400000' · '29168080' · '35519000' |
| `numero` | 85 (76%) | '1369' · '1781' · '480' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 43 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 43 (100%) | 1 · 2 · 3 |
| `descricao` | 43 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 43 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 43 (100%) | '2022-04-20 10:31:31' · '2022-10-19 10:53:53' |
| `ativo` | 43 (100%) | '1' |
| `nome` | 28 (65%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 13 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13 (100%) | 1 · 2 · 3 |
| `nome` | 13 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 70 * 70  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE |
| `uf` | 13 (100%) | 'PA' · 'PE' |
| `id_estado` | 13 (100%) | 14 · 16 |
| `id_ncm` | 13 (100%) | 1 |
| `id_cst` | 13 (100%) | 14 · 13 |
| `id_cfop` | 13 (100%) | 289 |
| `id_cfop_bonificacao` | 13 (100%) | 414 |
| `id_cfop_devolucao` | 13 (100%) | 23 |
| `id_cfop_transferencia` | 13 (100%) | 311 |
| `ncm` | 13 (100%) | '00000000' |
| `pis_saida` | 13 (100%) | '07' · '70' · '01' |
| `cofins_saida` | 13 (100%) | '07' · '70' · '01' |
| `ativo` | 13 (100%) | '1' |
| `genero` | 12 (92%) | '62' · '64' · '61' |
| `icms_observacao_fiscal` | 12 (92%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 9 (69%) | 7.000 · 4.000 · 12.000 |
| `pis_saida_aliquota` | 4 (31%) | 0.650 · 1.650 |
| `cofins_saida_aliquota` | 4 (31%) | 3.000 · 7.600 |
| `origem` | 4 (31%) | '1' · '5' |

_Sempre vazias:_ `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `preco_cmv`

### `categoria` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'PADRAO' · 'ACESSÃRIOS' · 'SERVIÃOS' |
| `datahora_alteracao` | 3 (100%) | '2022-04-20 10:31:31' · '2022-10-19 10:54:01' |
| `ativo` | 3 (100%) | 1 |

_Sempre vazias:_ `comissao`

