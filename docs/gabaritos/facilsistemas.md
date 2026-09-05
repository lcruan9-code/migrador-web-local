# Gabarito — Facil Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `facilsistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\FACIL_SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.464 |
| `produto` | 7.842 |
| `ajusteestoque` | 4.318 |
| `estoquesaldo` | 4.318 |
| `estoque` | 4.318 |
| `cest` | 1.167 |
| `cliente` | 1.065 |
| `receber` | 778 |
| `fornecedor` | 217 |
| `pagar` | 143 |
| `fabricante` | 134 |
| `unidade` | 40 |
| `grupotributacao` | 16 |
| `categoria` | 3 |
| **TOTAL** | **34.823** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.464 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10464 (100%) | 1 · 2 · 3 |
| `codigo` | 10464 (100%) | '00000000' · '01051190' · '01064100' |
| `ativo` | 10464 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 18.000 · 7.000 · 9.290 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 16.800 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 17.550 |
| `descricao` | 10292 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 7.842 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7842 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 7842 (100%) | '1' · '2' · '3' |
| `nome` | 7842 (100%) | 'SEMENTE GIRASSOL ANCHIETA 500 G' · 'RACAO PASSARO FORTE TRITURADA 500 G' · 'MISTURA PAPAGAIOS C/FRUTA 500 G' |
| `descricao` | 7842 (100%) | 'SEMENTE GIRASSOL ANCHIET' · 'RACAO PASSARO FORTE TRIT' · 'MISTURA PAPAGAIOS C/FRUT' |
| `id_grupotributacao` | 7842 (100%) | 10 · 16 · 11 |
| `id_categoria` | 7842 (100%) | 2 · 1 · 3 |
| `id_cfop` | 7842 (100%) | 289 · 355 |
| `id_cst` | 7842 (100%) | 15 · 22 · 21 |
| `id_ncm` | 7842 (100%) | 1 · 154 · 173 |
| `id_cest` | 7842 (100%) | 1 · 131 · 141 |
| `id_fabricante` | 7842 (100%) | 1 · 20 · 100 |
| `id_fornecedor` | 7842 (100%) | 1 |
| `id_unidade` | 7842 (100%) | 1 · 17 · 40 |
| `id_subcategoria` | 7842 (100%) | 1 |
| `id_empresa` | 7842 (100%) | 1 |
| `pode_desconto` | 7842 (100%) | 'S' |
| `pode_fracionado` | 7842 (100%) | 'N' · 'S' |
| `pode_balanca` | 7842 (100%) | 'N' · 'S' |
| `pode_lote` | 7842 (100%) | 'N' |
| `pode_comissao` | 7842 (100%) | 'S' |
| `pode_lerpeso` | 7842 (100%) | 'N' |
| `pode_atualizarncm` | 7842 (100%) | 'S' |
| `datahora_cadastro` | 7842 (100%) | '2021-04-01 08:57:02' · '2021-04-07 08:57:02' · '2021-04-14 08:57:02' |
| `datahora_alteracao` | 7842 (100%) | '2024-02-09 09:51:21' · '2024-02-09 09:55:23' |
| `qtd_embalagem` | 7842 (100%) | 1.000 |
| `tipo_produto` | 7842 (100%) | 'PRODUTO' |
| `ativo` | 7842 (100%) | '1' |
| `observacoes` | 7842 (100%) | '\nPRODUTO DE MIGRACAO: 2024-02-09 09:52:17' |
| `rms_med` | 7842 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 7842 (100%) | 'S' |
| `trib_pissaida` | 7842 (100%) | '99' · '01' · '49' |
| `trib_cofinssaida` | 7842 (100%) | '99' · '01' · '49' |
| `trib_genero` | 7842 (100%) | '00' · '87' · '96' |
| `preco_venda` | 7841 (100%) | 5.000 · 3.500 · 12.000 |
| `preco_compra` | 7840 (100%) | 3.016 · 2.880 · 6.770 |
| `valor_compra` | 7840 (100%) | 3.016 · 2.880 · 6.770 |
| `preco_custo` | 7840 (100%) | 3.016 · 2.880 · 6.770 |
| `custo_medio` | 7840 (100%) | 3.880 · 2.880 · 5.990 |
| `trib_ipisaida` | 7835 (100%) | '99' · '49' · '50' |
| `margem_lucro` | 7452 (95%) | 65.780 · 21.530 · 77.250 |
| `estoque_max` | 7165 (91%) | 1.000 |
| `trib_icmsaliqsaida` | 5818 (74%) | 18.000 · 12.000 · 7.000 |
| `estoque` | 4318 (55%) | 145.000 · 2.000 · 110.000 |
| `codigo_barras` | 3840 (49%) | '7896505600141' · '7898329491639' · '7898329492124' |
| `trib_pisaliqsaida` | 366 (5%) | 1.650 · 0.650 · 2.000 |
| `trib_cofinsaliqsaida` | 366 (5%) | 7.600 · 3.000 · 9.600 |
| `referencia` | 182 (2%) | '7337422866088' · '363' · '789849012073' |
| `peso_bruto` | 3 (0%) | 3.000 |
| `preco_venda3` | 2 (0%) | 5.599 · 119.800 |
| `margem_lucro3` | 2 (0%) | 139.270 · 552.510 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+25)_

### `ajusteestoque` — 4.318 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4318 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4318 (100%) | 1 |
| `id_localestoque` | 4318 (100%) | 1 |
| `id_produto` | 4318 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 4318 (100%) | 1 |
| `estoque_desejado` | 4318 (100%) | 145.000 · 2.000 · 110.000 |
| `diferenca` | 4318 (100%) | 145.000 · 2.000 · 110.000 |
| `data_hora` | 4318 (100%) | '2024-02-09 09:52:30' |
| `obs` | 4318 (100%) | 'MIGRACAO' |
| `status` | 4318 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 4.318 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4318 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4318 (100%) | 1 |
| `id_produto` | 4318 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 4318 (100%) | 1 |
| `quantidade` | 4318 (100%) | 145.000 · 2.000 · 110.000 |
| `datahora_alteracao` | 4318 (100%) | '2024-02-09 09:52:30' |

### `estoque` — 4.318 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4318 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4318 (100%) | 1 |
| `id_localestoque` | 4318 (100%) | 1 |
| `id_controle` | 4318 (100%) | 1 · 2 · 3 |
| `id_produto` | 4318 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 4318 (100%) | 145.000 · 2.000 · 110.000 |
| `data_hora` | 4318 (100%) | '2024-02-09 09:52:30' |
| `operacao` | 4318 (100%) | 'E' |
| `tipo` | 4318 (100%) | 'AE' |
| `descricao_tipo` | 4318 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4318 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.167 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1167 (100%) | 1 · 2 · 3 |
| `cest` | 1167 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1167 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1161 (99%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `cliente` — 1.065 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1065 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1065 (100%) | '9' · '1' |
| `nome` | 1065 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `ativo` | 1065 (100%) | '1' |
| `tipo` | 1065 (100%) | 'F' · 'J' |
| `id_pais` | 1065 (100%) | 34 |
| `id_estado` | 1065 (100%) | 22 · 11 · 26 |
| `id_cidade` | 1065 (100%) | 51 · 2632 · 2371 |
| `id_estado2` | 1065 (100%) | 22 · 11 · 26 |
| `id_cidade2` | 1065 (100%) | 51 · 2632 · 2371 |
| `id_empresa` | 1065 (100%) | 1 |
| `data_cadastro` | 1065 (100%) | '2019-09-25' · '2020-02-14' · '2016-12-07' |
| `datahora_alteracao` | 1065 (100%) | '2024-01-11 16:18:27' · '2024-02-09 09:51:05' · '2024-02-09 09:54:37' |
| `pode_aprazo` | 1065 (100%) | 'S' |
| `pode_cartacobranca` | 1065 (100%) | 'S' |
| `tabela_preco` | 1065 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1065 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1065 (100%) | '(  )    -    ' |
| `cep` | 1063 (100%) | '39740000' · '39660000' · '30720340' |
| `obs` | 1063 (100%) | 'CONTATO: \nFONE-1: \nFONE-2: \nFONE-3: \nMIGRACAO FACIL SIS · 'CONTATO: \nFONE-1: 92477050\nFONE-2: \nFONE-3: \nMIGRACAO F · 'CONTATO: \nFONE-1: 92369488\nFONE-2: 91964263\nFONE-3: \nMI |
| `numero_cartao` | 1063 (100%) | '1' · '2' · '3' |
| `avalista_cpf` | 1062 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1062 (100%) | '(  )    -    ' |
| `endereco` | 1061 (100%) | 'RUA DOS ANDES' · 'RUA SEBASTIAO DE QUADROS' · 'RUA MARANHAO' |
| `bairro` | 1056 (99%) | 'SAO JOAO BATISTA' · 'MANGA DA RODA' · 'VILA NOVA' |
| `numero` | 558 (52%) | 'SN' · '304' · '848' |
| `cpf_cnpj` | 343 (32%) | '00000000000' · '11906063648' · '08003837618' |
| `rg` | 186 (17%) | 'MG 18.285.259' · 'MG 14.637.566' · 'MG 16.794.526' |
| `mae_adi` | 184 (17%) | 'MARIA TEREZA DUARTE DOS SANTOS' · 'MARIA JOSÃ CORDEIRO PEREIRA' · 'ETELVINA LUIZ DE OLIVEIRA' |
| `pai_adi` | 175 (16%) | 'PAULO MARIA DOS SANTOS DE JESUS' · 'GERALDO GONÃALVES PEREIRA' · 'WILSON SANTANA' |
| `email_adi` | 91 (9%) | 'janeusep@yahoo.com.br' · 'mariasalvina2014@hotmail.com' · 'vicentenica@yahoo.com.br' |
| `referencia` | 45 (4%) | 'CASA' · 'A' · 'SETOR C' |
| `limite_credito` | 37 (3%) | 30.000 · 40.000 · 50.000 |
| `razao_social` | 32 (3%) | 'ELMO GOMES DE CASTRO' · 'AVANTE SAUDE ANIMAL LTDA' · 'CENTRO DE AGRICULTURA ALTERNATIVA VICENTE NICA' |
| `ie` | 25 (2%) | '6979896940034' · '0028071220051' · '1860057420087' |
| `sexo_adi` | 5 (0%) | ' ' |
| `estcivil_adi` | 5 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+33)_

### `receber` — 778 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 778 (100%) | 1 · 2 · 3 |
| `id_empresa` | 778 (100%) | 1 |
| `id_cliente` | 778 (100%) | 12 · 511 · 512 |
| `id_usuario` | 778 (100%) | 1 |
| `id_cobrador` | 778 (100%) | 1 |
| `id_vendedor` | 778 (100%) | 1 |
| `id_operador` | 778 (100%) | 1 |
| `id_pagamento` | 778 (100%) | 6 |
| `id_planocontas` | 778 (100%) | 29 |
| `id_contamovimento` | 778 (100%) | 1 |
| `id_convenio` | 778 (100%) | 1 |
| `tipo` | 778 (100%) | 'FD' |
| `status` | 778 (100%) | 'CA' |
| `documento` | 778 (100%) | '00' |
| `n_documento` | 778 (100%) | '1' · '2' · '3' |
| `lancamento` | 778 (100%) | '2016-01-14' · '2011-04-05' · '2014-08-21' |
| `emissao` | 778 (100%) | '2016-01-14 09:02:47' · '2011-04-05 09:02:47' · '2014-08-21 09:02:47' |
| `vencimento` | 778 (100%) | '2016-02-14' · '2011-05-05' · '2014-09-21' |
| `parcela` | 778 (100%) | '1/1' |
| `valor_original` | 778 (100%) | 373.300 · 65.800 · 75.000 |
| `obs` | 778 (100%) | 'MIGRACAO FACIL SISTEMAS: 2024-02-09 09:02:47' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `fornecedor` — 217 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 217 (100%) | 1 · 2 · 3 |
| `id_empresa` | 217 (100%) | 1 |
| `id_estado` | 217 (100%) | 14 · 11 · 24 |
| `id_cidade` | 217 (100%) | 184 · 2961 · 2371 |
| `tipo` | 217 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 217 (100%) | 'SEL' · 'Outros' |
| `nome` | 217 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BARTOFIL DISTRIBUIDORA SA' |
| `fone` | 217 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 217 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 217 (100%) | '1' |
| `cep` | 215 (99%) | '35432035' · '39660000' · '39804710' |
| `obs` | 215 (99%) | 'CONTATO: \nFONE: \nMIGRACAO FACIL SISTEMAS: 2024-02-09 08:5 · 'CONTATO: \nFONE: 91795834\nMIGRACAO FACIL SISTEMAS: 2024-02 |
| `endereco` | 212 (98%) | 'AV FRANCISCO PENA' · 'AV CONTORNO' · 'AV MINAS GERAIS' |
| `cnpj_cpf` | 191 (88%) | '00.000.000/0000-00' · '23.797.376/0001-74' · '041.183.516-50' |
| `bairro` | 162 (75%) | 'SEM BAIRRO' · 'ANA FLORENCIA' · 'NOVA TURMALINA' |
| `ie` | 162 (75%) | '5210278810023' · 'MG-11.922.255' · '6860351550029' |
| `razao_social` | 158 (73%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BARTOFIL DISTRIBUIDORA SA' |
| `numero` | 124 (57%) | '71' · '581' · '1600' |
| `email_site` | 20 (9%) | 'certo@certodistribuicao.com.br' · 'fiscaldevolucao@tambasa.com.br' · 'sac@bluecycle.com.br' |

_Sempre vazias:_ `id_planocontas`

### `pagar` — 143 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 143 (100%) | 1 · 2 · 3 |
| `id_usuario` | 143 (100%) | 1 |
| `id_empresa` | 143 (100%) | 1 |
| `id_pagamento` | 143 (100%) | 46 |
| `id_planocontas` | 143 (100%) | 108 |
| `id_fornecedor` | 143 (100%) | 111 · 112 · 67 |
| `id_contamovimento` | 143 (100%) | 1 |
| `tipo` | 143 (100%) | 'FP' |
| `status` | 143 (100%) | 'CA' |
| `documento` | 143 (100%) | '567923' · '1299221' · '2025562' |
| `lancamento` | 143 (100%) | '2021-04-09' · '2021-04-26' · '2021-04-28' |
| `emissao` | 143 (100%) | '2021-04-09 09:49:51' · '2021-04-26 09:49:51' · '2021-04-28 09:49:51' |
| `vencimento` | 143 (100%) | '2021-05-07' · '2021-06-04' · '2021-07-02' |
| `parcela` | 143 (100%) | '1/1' |
| `valor_original` | 143 (100%) | 293.400 · 225.680 · 500.910 |
| `valor` | 143 (100%) | 293.400 · 225.680 · 500.910 |
| `historico` | 143 (100%) | 'MIGRACAO: 2024-02-09' |
| `valor_arec` | 143 (100%) | 293.400 · 225.680 · 500.910 |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `fabricante` — 134 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 134 (100%) | 1 · 2 · 3 |
| `nome` | 134 (100%) | 'PADRAO' · '01-A VETE' · 'ACE' |
| `datahora_alteracao` | 134 (100%) | '2024-01-11 16:18:27' · '2024-02-09 08:40:19' |
| `ativo` | 134 (100%) | '1' |

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 40 (100%) | '2024-01-11 16:18:27' · '2024-02-09 08:45:27' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 21 (52%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `nome` | 16 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 02 * 02  /  ORIGE |
| `uf` | 16 (100%) | 'PA' · 'MG' |
| `id_estado` | 16 (100%) | 14 · 11 |
| `id_ncm` | 16 (100%) | 1 |
| `id_cst` | 16 (100%) | 14 · 15 · 21 |
| `id_cfop` | 16 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 16 (100%) | 414 |
| `id_cfop_devolucao` | 16 (100%) | 23 |
| `id_cfop_transferencia` | 16 (100%) | 311 |
| `ncm` | 16 (100%) | '00000000' |
| `pis_saida` | 16 (100%) | '07' · '01' · '02' |
| `cofins_saida` | 16 (100%) | '07' · '01' · '02' |
| `datahora_alteracao` | 16 (100%) | '2024-01-11 16:18:27' · '2024-02-09 09:54:06' |
| `ativo` | 16 (100%) | '1' |
| `genero` | 15 (94%) | '87' · '84' · '00' |
| `icms_observacao_fiscal` | 15 (94%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 9 (56%) | 18.000 |
| `pis_saida_aliquota` | 3 (19%) | 1.650 · 2.000 |
| `cofins_saida_aliquota` | 3 (19%) | 7.600 · 9.600 |
| `ipi_cst` | 1 (6%) | '53' |
| `ipi_codigo_enquadramento` | 1 (6%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'PADRAO' · 'INTERMEDIARIO' · 'SETOR' |
| `pode_gourmet` | 3 (100%) | 'SIM' |
| `datahora_alteracao` | 3 (100%) | '2024-01-11 16:18:27' · '2024-02-09 08:47:58' |
| `ativo` | 3 (100%) | 1 |

_Sempre vazias:_ `comissao`

