# Gabarito — Jointech

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `jointech` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\JOINTECH` |
| Script de mapeamento | `2 - SCRIP.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 11.395 |
| `produto` | 8.806 |
| `ajusteestoque` | 1.820 |
| `estoque` | 1.820 |
| `estoquesaldo` | 1.820 |
| `cest` | 1.266 |
| `receber` | 179 |
| `cliente` | 70 |
| `unidade` | 36 |
| `fabricante` | 10 |
| `categoria` | 8 |
| `fornecedor` | 8 |
| `grupotributacao` | 2 |
| **TOTAL** | **27.240** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 11.395 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11395 (100%) | 1 · 2 · 3 |
| `codigo` | 11395 (100%) | '00000000' · '42021210' · '42022210' |
| `ativo` | 11395 (100%) | '1' |
| `vigenciainicio` | 11394 (100%) | '2022-02-20' |
| `vigenciafim` | 11394 (100%) | '2022-03-31' |
| `chave` | 11394 (100%) | '2C01C1' |
| `versao` | 11394 (100%) | '22.1.C' |
| `aliquota_nacional` | 11393 (100%) | 16.340 · 13.450 · 16.860 |
| `aliquota_internacional` | 11393 (100%) | 23.640 · 26.580 · 23.690 |
| `descricao` | 11381 (100%) | 'PADRAO' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `aliquota_estadual` | 10371 (91%) | 18.000 · 7.000 · 12.000 |
| `aliquota_municipal` | 1058 (9%) | 5.000 · 3.000 · 4.000 |

### `produto` — 8.806 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8806 (100%) | 1 · 2 · 3 |
| `nome` | 8806 (100%) | 'CUPOM CANCELADO' · 'PULSEIRA' · 'VESTIDO MANGA' |
| `id_grupotributacao` | 8806 (100%) | 2 |
| `id_categoria` | 8806 (100%) | 1 · 7 · 8 |
| `id_cfop` | 8806 (100%) | 289 |
| `id_cst` | 8806 (100%) | 6 |
| `id_ncm` | 8806 (100%) | 1 · 14 · 13 |
| `id_cest` | 8806 (100%) | 1 |
| `id_fabricante` | 8806 (100%) | 1 · 10 · 5 |
| `id_fornecedor` | 8806 (100%) | 1 · 8 · 4 |
| `id_unidade` | 8806 (100%) | 1 |
| `id_subcategoria` | 8806 (100%) | 1 |
| `id_empresa` | 8806 (100%) | 1 |
| `pode_desconto` | 8806 (100%) | 'S' |
| `pode_fracionado` | 8806 (100%) | 'N' · 'S' |
| `pode_balanca` | 8806 (100%) | 'N' |
| `pode_lote` | 8806 (100%) | 'N' |
| `pode_comissao` | 8806 (100%) | 'N' |
| `pode_lerpeso` | 8806 (100%) | 'N' |
| `pode_atualizarncm` | 8806 (100%) | 'N' |
| `datahora_cadastro` | 8806 (100%) | '2014-08-07 18:38:35' · '2016-01-26 18:38:35' · '2017-01-20 18:38:35' |
| `datahora_alteracao` | 8806 (100%) | '2022-03-31 18:43:21' |
| `qtd_embalagem` | 8806 (100%) | 1.000 |
| `tipo_produto` | 8806 (100%) | 'PRODUTO' |
| `ativo` | 8806 (100%) | '1' |
| `observacoes` | 8806 (100%) | 'PRODUTO DE MIGRACAO: 2022-04-01 08:45:03' |
| `rms_med` | 8806 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 8806 (100%) | 'S' |
| `trib_pissaida` | 8806 (100%) | '99' |
| `trib_cofinssaida` | 8806 (100%) | '99' |
| `trib_genero` | 8806 (100%) | '00' · '71' · '61' |
| `preco_venda` | 8803 (100%) | 20.000 · 77.000 · 373.800 |
| `referencia` | 8661 (98%) | 'CH2008' · '609' · 'R0140' |
| `codigo_barras` | 7734 (88%) | '7890000000017' · '7890000000024' · '7890000000031' |
| `estoque` | 1820 (21%) | 1.000 · 3.000 · 20.000 |
| `preco_compra` | 6 (0%) | 1.000 · 2.000 |
| `valor_compra` | 6 (0%) | 1.000 · 2.000 |
| `preco_custo` | 6 (0%) | 1.000 · 2.000 |
| `margem_lucro` | 6 (0%) | 4480.000 · 5680.000 · 14899.000 |
| `estoque_minimo` | 1 (0%) | 3.000 |
| `estoque_max` | 1 (0%) | 3.000 |
| `preco_venda2` | 1 (0%) | 201268.000 |

_Sempre vazias:_ `codigo`, `descricao`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`
 _(+36)_

### `ajusteestoque` — 1.820 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1820 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1820 (100%) | 1 |
| `id_localestoque` | 1820 (100%) | 1 |
| `id_produto` | 1820 (100%) | 10 · 19 · 38 |
| `id_usuario` | 1820 (100%) | 1 |
| `estoque_desejado` | 1820 (100%) | 1.000 · 3.000 · 20.000 |
| `diferenca` | 1820 (100%) | 1.000 · 3.000 · 20.000 |
| `data_hora` | 1820 (100%) | '2022-04-01 23:59:59' |
| `status` | 1820 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 1.820 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1820 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1820 (100%) | 1 |
| `id_localestoque` | 1820 (100%) | 1 |
| `id_controle` | 1820 (100%) | 1 · 2 · 3 |
| `id_produto` | 1820 (100%) | 10 · 19 · 38 |
| `quantidade` | 1820 (100%) | 1.000 · 3.000 · 20.000 |
| `data_hora` | 1820 (100%) | '2022-04-01 23:59:59' |
| `operacao` | 1820 (100%) | 'E' |
| `tipo` | 1820 (100%) | 'AE' |
| `descricao_tipo` | 1820 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1820 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.820 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1820 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1820 (100%) | 1 |
| `id_produto` | 1820 (100%) | 10 · 19 · 38 |
| `id_localestoque` | 1820 (100%) | 1 |
| `quantidade` | 1820 (100%) | 1.000 · 3.000 · 20.000 |

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1266 (100%) | '00000000' · '38151210' · '38151290' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `receber` — 179 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 179 (100%) | 1 · 2 · 3 |
| `id_empresa` | 179 (100%) | 1 |
| `id_cliente` | 179 (100%) | 72 · 20 · 22 |
| `id_usuario` | 179 (100%) | 1 |
| `id_cobrador` | 179 (100%) | 1 |
| `id_vendedor` | 179 (100%) | 1 |
| `id_operador` | 179 (100%) | 1 |
| `id_pagamento` | 179 (100%) | 6 |
| `id_planocontas` | 179 (100%) | 29 |
| `id_contamovimento` | 179 (100%) | 1 |
| `id_convenio` | 179 (100%) | 1 |
| `tipo` | 179 (100%) | 'FD' |
| `status` | 179 (100%) | 'CA' |
| `documento` | 179 (100%) | '00' |
| `n_documento` | 179 (100%) | '218' · '223' · '232' |
| `lancamento` | 179 (100%) | '2016-03-09' · '2016-03-11' · '2016-03-24' |
| `emissao` | 179 (100%) | '2016-03-09 11:43:36' · '2016-03-11 11:43:36' · '2016-03-24 11:43:36' |
| `vencimento` | 179 (100%) | '2016-04-08' · '2016-04-10' · '2016-04-23' |
| `parcela` | 179 (100%) | '1/1' · '2/2' · '3/3' |
| `valor_original` | 179 (100%) | 29.990 · 119.000 · 14.990 |
| `historico` | 179 (100%) | 'CODIGO VENDA: 218\nTIPO DOC: A PRAZO\nHISTORICO: ' · 'CODIGO VENDA: 223\nTIPO DOC: CHEQUE A PRAZO\nHISTORICO: ' · 'CODIGO VENDA: 232\nTIPO DOC: A PRAZO\nHISTORICO: ' |
| `obs` | 179 (100%) | 'MIGRAÃÃO JOINTECH: 2022-04-01 08:43:36' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 70 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 70 (100%) | 1 · 2 · 5 |
| `ie_indicador` | 70 (100%) | '9' |
| `nome` | 70 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CHARLENE ALMEIDA CORDEIRO' |
| `ativo` | 70 (100%) | '1' |
| `tipo` | 70 (100%) | 'F' |
| `id_pais` | 70 (100%) | 34 |
| `id_estado` | 70 (100%) | 22 · 5 · 11 |
| `id_cidade` | 70 (100%) | 51 · 1827 · 1832 |
| `id_estado2` | 70 (100%) | 22 · 5 · 11 |
| `id_cidade2` | 70 (100%) | 51 · 1827 · 1832 |
| `id_empresa` | 70 (100%) | 1 |
| `data_cadastro` | 70 (100%) | '2019-09-25' · '2014-08-07' · '2016-01-21' |
| `pode_aprazo` | 70 (100%) | 'S' |
| `pode_cartacobranca` | 70 (100%) | 'S' |
| `tabela_preco` | 70 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 70 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 70 (100%) | '(  )    -    ' |
| `avalista_cpf` | 68 (97%) | '   .   .   -  ' |
| `avalista_fone` | 68 (97%) | '(  )    -    ' |
| `numero` | 68 (97%) | 'SN' |
| `obs` | 68 (97%) | 'TELEFONE: 999968622\nCELULAR: ' · 'TELEFONE: 77 9 98582983\nCELULAR: ' · 'TELEFONE: 77 999197591\nCELULAR: ' |
| `nascimento_adi` | 68 (97%) | '1899-12-30' · '1989-08-04' |
| `email_adi` | 68 (97%) | ' - ' · 'charles.delgon@hotmail.com - ' · ' - site' |
| `referencia` | 28 (40%) | 'VOGEL' · 'CARMEM STEFANS' · 'LUZOTICA' |
| `bairro` | 19 (27%) | 'STA LUZIA' · 'CENTRO' · 'VILA DOS FUNCIONARIO' |
| `endereco` | 13 (19%) | 'RUA RAPOSO TAVARES 995' · 'ESTRELADAMANHA' · 'SAO JORGE N 179' |
| `cpf_cnpj` | 10 (14%) | '00000000000' · '03751630503' · '04595719582' |
| `sexo_adi` | 4 (6%) | ' ' |
| `estcivil_adi` | 4 (6%) | ' ' |
| `limite_credito` | 4 (6%) | 2000.000 · 300.000 · 30000.000 |
| `apelido_adi` | 1 (1%) | 'FRANGO DE OURO' |
| `rg` | 1 (1%) | '1576694917' |

_Sempre vazias:_ `ie`, `im`, `razao_social`, `cep`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+36)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fabricante` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'PADRAO' · 'ART E COR' · 'BELA EVA' |
| `ativo` | 10 (100%) | '1' |

### `categoria` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'PADRAO' · 'ACESSORIOS' · 'ANEIS' |
| `ativo` | 8 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fornecedor` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8 (100%) | 1 |
| `id_estado` | 8 (100%) | 14 · 24 · 5 |
| `id_cidade` | 8 (100%) | 184 · 3896 · 1827 |
| `tipo` | 8 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 8 (100%) | 'Outros' |
| `nome` | 8 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BENDITA SEJA BIJOUX' |
| `fone` | 8 (100%) | '(  )    -    ' |
| `fax` | 8 (100%) | '(  )    -    ' |
| `ativo` | 8 (100%) | '1' |
| `bairro` | 7 (88%) | 'SEM BAIRRO' · 'CENTRO' · 'BRAZ SAO PAULO' |
| `endereco` | 6 (75%) | 'LADEIRA PORTO GERAL 34' · 'RUALADEIRADOPORTOGERAL25DEMARCO' · 'RUA JULIO RIBEIRO 206' |
| `obs` | 6 (75%) | 'TELEFONE: 11 33124110\nFAX: 11 33125757' · 'TELEFONE:  11 988781213\nFAX: ' · 'TELEFONE: \nFAX: ' |
| `razao_social` | 2 (25%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `cnpj_cpf` | 2 (25%) | '00.000.000/0000-00' |

_Sempre vazias:_ `id_planocontas`, `ie`, `numero`, `cep`, `email_site`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 41  /  CFOP 5102  /  PIS e COFINS 99 * 99' |
| `uf` | 2 (100%) | 'PA' |
| `id_estado` | 2 (100%) | 14 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 6 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' · '99' |
| `cofins_saida` | 2 (100%) | '07' · '99' |
| `ativo` | 2 (100%) | '1' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

