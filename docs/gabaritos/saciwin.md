# Gabarito — Saciwin

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `saciwin` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SACIWIN` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 29.063 |
| `ajusteestoque` | 11.306 |
| `estoque` | 11.306 |
| `estoquesaldo` | 11.306 |
| `ncm` | 10.604 |
| `categoria` | 1.354 |
| `cest` | 1.222 |
| `receber` | 409 |
| `cliente` | 230 |
| `pagar` | 205 |
| `fornecedor` | 160 |
| `unidade` | 36 |
| `subcategoria` | 27 |
| `grupotributacao` | 9 |
| **TOTAL** | **77.237** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 29.063 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 29063 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 29063 (100%) | '1' · '2' · '3' |
| `nome` | 29063 (100%) | 'HAV COL PRETA 33/34' · 'UNHA PORTICA NA CX 100UN' · 'HAV COL AZUL SPLSH' |
| `id_grupotributacao` | 29063 (100%) | 6 · 7 · 2 |
| `id_categoria` | 29063 (100%) | 676 · 1303 · 1154 |
| `id_cfop` | 29063 (100%) | 289 · 355 |
| `id_cst` | 29063 (100%) | 1 · 5 · 10 |
| `id_ncm` | 29063 (100%) | 424 · 125 · 202 |
| `id_cest` | 29063 (100%) | 237 · 219 · 29 |
| `id_fabricante` | 29063 (100%) | 1 |
| `id_fornecedor` | 29063 (100%) | 21 · 23 · 6 |
| `id_unidade` | 29063 (100%) | 1 |
| `id_subcategoria` | 29063 (100%) | 7 · 19 · 16 |
| `id_empresa` | 29063 (100%) | 1 |
| `pode_desconto` | 29063 (100%) | 'S' |
| `pode_fracionado` | 29063 (100%) | 'N' · 'S' |
| `pode_balanca` | 29063 (100%) | 'N' |
| `pode_lote` | 29063 (100%) | 'N' |
| `pode_comissao` | 29063 (100%) | 'S' |
| `pode_lerpeso` | 29063 (100%) | 'N' |
| `pode_atualizarncm` | 29063 (100%) | 'S' |
| `datahora_cadastro` | 29063 (100%) | '2023-08-30 16:18:03' |
| `datahora_alteracao` | 29063 (100%) | '2023-08-30 16:18:05' |
| `qtd_embalagem` | 29063 (100%) | 1.000 |
| `tipo_produto` | 29063 (100%) | 'PRODUTO' |
| `ativo` | 29063 (100%) | '1' |
| `observacoes` | 29063 (100%) | '\nPRODUTO DE MIGRACAO: 2023-08-30 16:20:14' |
| `rms_med` | 29063 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 29063 (100%) | 'S' |
| `trib_pissaida` | 29063 (100%) | '99' · '07' · '09' |
| `trib_cofinssaida` | 29063 (100%) | '99' · '07' · '09' |
| `preco_venda` | 29062 (100%) | 20.000 · 8.000 · 12.000 |
| `trib_genero` | 29062 (100%) | '64' · '33' · '39' |
| `preco_compra` | 28463 (98%) | 13.790 · 3.750 · 9.130 |
| `valor_compra` | 28463 (98%) | 13.790 · 3.750 · 9.130 |
| `preco_custo` | 28463 (98%) | 13.790 · 3.750 · 9.130 |
| `margem_lucro` | 28312 (97%) | 45.030 · 113.330 · 31.440 |
| `codigo_barras` | 24479 (84%) | '7891109603987' · '7893249596020' · '7891109789803' |
| `estoque` | 11306 (39%) | 5.000 · 61.000 · 8.000 |
| `preco_promocao` | 9807 (34%) | 12.000 · 3.500 · 20.000 |
| `referencia` | 4007 (14%) | '100173' · '6541' · '5455' |
| `estoque_minimo` | 73 (0%) | 1.000 · 75.000 · 5.000 |
| `comissao` | 43 (0%) | 20.000 · 3.000 · 4.000 |
| `desconto_max` | 11 (0%) | 10.000 · 50.000 · 3.000 |
| `trib_icmsaliqsaida` | 5 (0%) | 4.000 · 3.000 · 30.000 |
| `peso_bruto` | 3 (0%) | 3.000 · 84.000 · 102.000 |
| `local` | 2 (0%) | '8' · '.' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+33)_

### `ajusteestoque` — 11.306 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11306 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11306 (100%) | 1 |
| `id_localestoque` | 11306 (100%) | 1 |
| `id_produto` | 11306 (100%) | 100000 · 100001 · 100004 |
| `id_usuario` | 11306 (100%) | 1 |
| `estoque_desejado` | 11306 (100%) | 5.000 · 61.000 · 8.000 |
| `diferenca` | 11306 (100%) | 5.000 · 61.000 · 8.000 |
| `data_hora` | 11306 (100%) | '2023-08-30 16:20:22' |
| `obs` | 11306 (100%) | 'MIGRACAO' |
| `status` | 11306 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 11.306 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11306 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11306 (100%) | 1 |
| `id_localestoque` | 11306 (100%) | 1 |
| `id_controle` | 11306 (100%) | 1 · 2 · 3 |
| `id_produto` | 11306 (100%) | 100000 · 100001 · 100004 |
| `quantidade` | 11306 (100%) | 5.000 · 61.000 · 8.000 |
| `data_hora` | 11306 (100%) | '2023-08-30 16:20:22' |
| `operacao` | 11306 (100%) | 'E' |
| `tipo` | 11306 (100%) | 'AE' |
| `descricao_tipo` | 11306 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 11306 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 11.306 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11306 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11306 (100%) | 1 |
| `id_produto` | 11306 (100%) | 100000 · 100001 · 100004 |
| `id_localestoque` | 11306 (100%) | 1 |
| `quantidade` | 11306 (100%) | 5.000 · 61.000 · 8.000 |
| `datahora_alteracao` | 11306 (100%) | '2023-08-30 16:20:22' |

### `ncm` — 10.604 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10604 (100%) | 1 · 2 · 3 |
| `codigo` | 10604 (100%) | '00000000' · '01012100' · '01012900' |
| `ativo` | 10604 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 19.000 · 7.000 · 21.000 |
| `vigenciainicio` | 10458 (99%) | '2023-05-20' |
| `vigenciafim` | 10458 (99%) | '2023-06-30' |
| `chave` | 10458 (99%) | 'FADD79' |
| `versao` | 10458 (99%) | '23.1.F' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 14.830 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 15.450 · 23.510 |
| `descricao` | 9942 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'ASININOS' · 'OUTROS ASININOS E MUARES,VIVOS' |
| `ex` | 481 (5%) | '01' · '05' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `categoria` — 1.354 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1354 (100%) | 1 · 2 · 3 |
| `nome` | 1354 (100%) | 'PADRAO' · '18' · '20 COMERCIOS' |
| `pode_gourmet` | 1354 (100%) | 'SIM' |
| `datahora_alteracao` | 1354 (100%) | '2023-07-06 09:38:33' · '2023-08-30 15:44:57' |
| `ativo` | 1354 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `cest` — 1.222 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1222 (100%) | 1 · 2 · 3 |
| `cest` | 1222 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1222 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1196 (98%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `receber` — 409 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 409 (100%) | 1 · 2 · 3 |
| `id_empresa` | 409 (100%) | 1 |
| `id_cliente` | 409 (100%) | 64 · 63 · 62 |
| `id_usuario` | 409 (100%) | 1 |
| `id_cobrador` | 409 (100%) | 1 |
| `id_vendedor` | 409 (100%) | 1 |
| `id_operador` | 409 (100%) | 1 |
| `id_pagamento` | 409 (100%) | 6 |
| `id_planocontas` | 409 (100%) | 28 |
| `id_contamovimento` | 409 (100%) | 1 |
| `tipo` | 409 (100%) | 'FD' |
| `status` | 409 (100%) | 'CA' |
| `documento` | 409 (100%) | '00' |
| `n_documento` | 409 (100%) | '17835-1' · '17886-1' · '18444-1' |
| `lancamento` | 409 (100%) | '2014-03-29' · '2014-03-30' · '2014-04-07' |
| `emissao` | 409 (100%) | '2014-03-29 16:08:25' · '2014-03-30 16:08:25' · '2014-04-07 16:08:25' |
| `vencimento` | 409 (100%) | '2014-04-28' · '2014-04-29' · '2014-05-07' |
| `parcela` | 409 (100%) | '1/1' |
| `valor_original` | 409 (100%) | 26.650 · 80.090 · 58.510 |
| `historico` | 409 (100%) | 'Migracao: 2023-08-30' |
| `obs` | 409 (100%) | 'Fatura: 1699\nSaida: 17835\nObs: ' · 'Fatura: 1726\nSaida: 17886\nObs: ' · 'Fatura: 1775\nSaida: 18444\nObs: ' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 230 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 230 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 230 (100%) | '00000000000' · '72569271268' · '87178699272' |
| `ie_indicador` | 230 (100%) | '9' |
| `nome` | 230 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ANA ROSA DE LIMA SOUZA' |
| `ativo` | 230 (100%) | '1' |
| `tipo` | 230 (100%) | 'F' · 'J' |
| `id_pais` | 230 (100%) | 34 |
| `id_estado` | 230 (100%) | 22 · 14 · 6 |
| `id_cidade` | 230 (100%) | 51 · 194 · 189 |
| `id_estado2` | 230 (100%) | 22 · 14 · 6 |
| `id_cidade2` | 230 (100%) | 51 · 194 · 189 |
| `id_empresa` | 230 (100%) | 1 |
| `data_cadastro` | 230 (100%) | '2019-09-25' · '2012-10-16' · '2012-11-19' |
| `pode_aprazo` | 230 (100%) | 'S' |
| `pode_cartacobranca` | 230 (100%) | 'S' |
| `tabela_preco` | 230 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 230 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 230 (100%) | '(  )    -    ' |
| `avalista_cpf` | 230 (100%) | '   .   .   -  ' |
| `avalista_fone` | 230 (100%) | '(  )    -    ' |
| `endereco` | 228 (99%) | 'RUA MURIA' · 'RUACAMILOATAIDE' · 'TVCAMILOATAIDE' |
| `obs` | 228 (99%) | 'TEL: 9137222222 \nCEL: 9192213804 \nMIGRACAO SACI WIN: 2023 · 'TEL: 9191683032 \nCEL: 9137222222 \nMIGRACAO SACI WIN: 2023 · 'TEL: 9191365109 \nCEL: 9137222222 \nMIGRACAO SACI WIN: 2023 |
| `cep` | 227 (99%) | '68750000' · '68742810' · '68740000' |
| `numero` | 226 (98%) | 'S N' · '770' · '315' |
| `bairro` | 225 (98%) | 'MURIA' · 'RODOVIARIO' · 'CENTRO' |
| `apelido_adi` | 224 (97%) | 'ROSA' · 'ALESSANDRA ' · 'ALESSANDRA CUNHA' |
| `telefone` | 222 (97%) | '(91)93722-2222' · '(91)99168-3032' · '(91)99136-5109' |
| `limite_credito` | 219 (95%) | 150.000 · 500.000 · 600.000 |
| `tel_comercial` | 218 (95%) | '(91)99221-3804' · '(91)93722-2222' · '(00)90000-0000' |
| `sexo_adi` | 213 (93%) | ' ' · 'Feminino' · 'Masculino' |
| `nascimento_adi` | 212 (92%) | '1979-11-18' · '1981-08-25' · '1975-11-05' |
| `rg` | 210 (91%) | '3620438' · '4393191' · '2613875' |
| `razao_social` | 17 (7%) | 'TIAGO DOS SANTOS E SANTOS - MEI' · 'LARISSA DOS SANTOS E SANTO-ME' · 'EEEM PROF OLINDA VERAS ALVES' |
| `ie` | 10 (4%) | '153337362' · 'ISENTO' · '069980438' |
| `mae_adi` | 9 (4%) | 'SIMONE DJANIRA DA COSTA' · 'MARIA DA CONCEIÃAO SILVA' · 'ANTONIA SARAIVA DA ROCHA' |
| `email_adi` | 7 (3%) | 'elsivanddrodismelo@gmail.com' · '993739333' · 'souzaandrea@hotmail.com.br' |
| `pai_adi` | 6 (3%) | 'HORACIO MACEDO DA ROCHA' · 'GERONÃO JANUARIO PINHEIRO DE MEDEIROS' · 'MANOEL PEREIRA DA SILVA' |
| `estcivil_adi` | 2 (1%) | ' ' |
| `datahora_alteracao` | 2 (1%) | '2023-07-06 09:38:33' |
| `conjuje` | 1 (0%) | 'MARIA DE LURDES MONTEIRO PALHETA' |

_Sempre vazias:_ `im`, `referencia`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`
 _(+29)_

### `pagar` — 205 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 205 (100%) | 1 · 2 · 3 |
| `id_usuario` | 205 (100%) | 1 |
| `id_empresa` | 205 (100%) | 1 |
| `id_pagamento` | 205 (100%) | 46 |
| `id_planocontas` | 205 (100%) | 108 |
| `id_fornecedor` | 205 (100%) | 136 · 45 · 33 |
| `id_contamovimento` | 205 (100%) | 1 |
| `tipo` | 205 (100%) | 'FP' |
| `status` | 205 (100%) | 'CA' |
| `documento` | 205 (100%) | '00' |
| `lancamento` | 205 (100%) | '2023-02-07' · '2023-04-22' · '2023-04-27' |
| `emissao` | 205 (100%) | '2023-02-07 16:16:24' · '2023-04-22 16:16:24' · '2023-04-27 16:16:24' |
| `vencimento` | 205 (100%) | '2023-03-10' · '2023-09-02' · '2023-10-02' |
| `parcela` | 205 (100%) | '1/1' |
| `valor_original` | 205 (100%) | 829.250 · 3808.090 · 3808.130 |
| `valor` | 205 (100%) | 829.250 · 3808.090 · 3808.130 |
| `historico` | 205 (100%) | 'Migracao: 2023-08-30' |
| `valor_arec` | 205 (100%) | 829.250 · 3808.090 · 3808.130 |
| `obs` | 205 (100%) | 'Duplicata: 7977\nNumero Dup: 10/03/23\nEntrada: \nObs: IPTU · 'Duplicata: 8371\nNumero Dup: 019727-5\nEntrada: \nObs: ' · 'Duplicata: 8372\nNumero Dup: 019727-6\nEntrada: \nObs: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 160 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 160 (100%) | 1 · 2 · 3 |
| `id_empresa` | 160 (100%) | 1 |
| `id_estado` | 160 (100%) | 14 · 11 · 10 |
| `id_cidade` | 160 (100%) | 184 · 189 · 2440 |
| `tipo` | 160 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 160 (100%) | 'SEL' · 'Outros' |
| `nome` | 160 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MOTA VARIEDADES' |
| `cnpj_cpf` | 160 (100%) | '00.000.000/0000-00' · '11.111.111/1111-11' · '01.116.032/0001-10' |
| `fone` | 160 (100%) | '(  )     -   ' · '(91)99086-865' · '(91)37214-685' |
| `fax` | 160 (100%) | '(  )     -   ' · '(91)37212-897' · '(91)33112-906' |
| `ativo` | 160 (100%) | '1' |
| `endereco` | 158 (99%) | 'TRAV.IRMA ADELAIDE' · 'RUA PAES DE CARVALHO' · 'COMANDANTE FRANCISCO DE ASSIS' |
| `obs` | 158 (99%) | 'TEL: 9199086865\nFAX: \nCONTATO: \nMIGHRACAO SACI WIN: 2023 · 'TEL: 9137214685\nFAX: \nCONTATO: \nMIGHRACAO SACI WIN: 2023 · 'TEL: 9137120305\nFAX: \nCONTATO: \nMIGHRACAO SACI WIN: 2023 |
| `numero` | 156 (98%) | '545' · '914' · '26' |
| `ie` | 153 (96%) | '11111111111111' · '152335188' · '152066667' |
| `razao_social` | 149 (93%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PAULO MOTA' |
| `bairro` | 148 (92%) | 'SEM BAIRRO' · 'CENTRO' · 'CAICARA' |
| `cep` | 142 (89%) | '11111111' · '68743060' · '68742430' |
| `email_site` | 31 (19%) | 'total@totaldistribuidora-pa' · 'cobranÃ§aduarte@hotmail.com' · 'www.cotrildistribuidora.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2023-07-06 09:38:33' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `subcategoria` — 27 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 27 (100%) | 1 · 2 · 3 |
| `id_categoria` | 27 (100%) | 1 |
| `nome` | 27 (100%) | 'PADRAO' · 'ACESSORIO P/ CABELO' · 'ACESSORIOS' |
| `datahora_alteracao` | 27 (100%) | '2023-07-06 09:38:33' · '2023-08-30 15:49:19' |
| `ativo` | 27 (100%) | 1 |

### `grupotributacao` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 09 * 09  /  ORIGEM |
| `uf` | 9 (100%) | 'PA' |
| `id_estado` | 9 (100%) | 14 |
| `id_ncm` | 9 (100%) | 1 |
| `id_cst` | 9 (100%) | 14 · 1 · 5 |
| `id_cfop` | 9 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 9 (100%) | 414 |
| `id_cfop_devolucao` | 9 (100%) | 23 |
| `id_cfop_transferencia` | 9 (100%) | 311 |
| `ncm` | 9 (100%) | '00000000' |
| `pis_saida` | 9 (100%) | '07' · '09' · '55' |
| `cofins_saida` | 9 (100%) | '07' · '09' · '55' |
| `datahora_alteracao` | 9 (100%) | '2023-07-06 09:38:33' · '2023-08-30 16:20:50' |
| `ativo` | 9 (100%) | '1' |
| `genero` | 8 (89%) | '33' · '52' · '39' |
| `icms_observacao_fiscal` | 8 (89%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (11%) | '53' |
| `ipi_codigo_enquadramento` | 1 (11%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

