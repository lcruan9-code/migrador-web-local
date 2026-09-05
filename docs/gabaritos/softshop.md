# Gabarito — Softshop

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `softshop` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SOFTSHOP` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `receber` | 49.243 |
| `ncm` | 10.469 |
| `produto` | 7.813 |
| `ajusteestoque` | 6.600 |
| `estoque` | 6.600 |
| `estoquesaldo` | 6.600 |
| `cliente` | 1.753 |
| `pagar` | 1.514 |
| `cest` | 1.177 |
| `fornecedor` | 150 |
| `unidade` | 109 |
| `fabricante` | 28 |
| `categoria` | 22 |
| `grupotributacao` | 2 |
| **TOTAL** | **92.080** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `receber` — 49.243 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 49243 (100%) | 1 · 2 · 3 |
| `id_empresa` | 49243 (100%) | 1 |
| `id_cliente` | 49243 (100%) | 1 · 4 · 7 |
| `id_usuario` | 49243 (100%) | 1 |
| `id_cobrador` | 49243 (100%) | 1 |
| `id_vendedor` | 49243 (100%) | 1 |
| `id_operador` | 49243 (100%) | 1 |
| `id_pagamento` | 49243 (100%) | 6 |
| `id_planocontas` | 49243 (100%) | 28 |
| `id_contamovimento` | 49243 (100%) | 1 |
| `tipo` | 49243 (100%) | 'FD' |
| `status` | 49243 (100%) | 'CA' |
| `documento` | 49243 (100%) | '00' |
| `lancamento` | 49243 (100%) | '2020-04-09' · '2020-04-08' · '2020-04-07' |
| `emissao` | 49243 (100%) | '2020-04-09 09:09:37' · '2020-04-08 09:09:37' · '2020-04-07 09:09:37' |
| `parcela` | 49243 (100%) | '1/1' · '2/2' · '1/2' |
| `historico` | 49243 (100%) | 'MIGRACAO SOFTSHOP: 2023-11-01 09:09:37' |
| `obs` | 49243 (100%) | 'DOC: 3629\nVENDEDOR: ANA PAULA\nCOD VENDA: 6282\nPAGAMENTO: · 'DOC: 3613\nVENDEDOR: ANA PAULA\nCOD VENDA: 6201\nPAGAMENTO: · 'DOC: 3612\nVENDEDOR: ANA PAULA\nCOD VENDA: 6202\nPAGAMENTO: |
| `vencimento` | 49241 (100%) | '2020-04-11' · '2020-04-10' · '2020-05-09' |
| `valor_original` | 49241 (100%) | 53.405 · 67.970 · 14.630 |
| `n_documento` | 4 (0%) | '165' · '70' · '47' |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `ncm` — 10.469 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10469 (100%) | 1 · 2 · 3 |
| `codigo` | 10469 (100%) | '00000000' · '12099100' · '12119090' |
| `ativo` | 10469 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 20.000 · 29.000 · 2.000 |
| `vigenciainicio` | 10458 (100%) | '2023-08-20' |
| `vigenciafim` | 10458 (100%) | '2023-09-30' |
| `chave` | 10458 (100%) | '87CDAB' |
| `versao` | 10458 (100%) | '23.2.C' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 14.480 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 16.650 |
| `descricao` | 9821 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 7.813 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7813 (100%) | 1 · 2 · 3 |
| `nome` | 7813 (100%) | 'EXPOSITOR MADEIRA PAREDE' · 'TORN JARDIM CHAV. CROMADA VED.1/2X3/4 C/ RED 3/4' · 'TORNEIRA STILLUS PRATICA BAIXA DE MESA 1/4 V' |
| `id_grupotributacao` | 7813 (100%) | 2 |
| `id_categoria` | 7813 (100%) | 3 · 7 · 8 |
| `id_cfop` | 7813 (100%) | 289 |
| `id_cst` | 7813 (100%) | 14 |
| `id_ncm` | 7813 (100%) | 614 · 496 · 370 |
| `id_cest` | 7813 (100%) | 1 · 133 · 123 |
| `id_fabricante` | 7813 (100%) | 2 · 19 · 25 |
| `id_fornecedor` | 7813 (100%) | 77 · 28 · 50 |
| `id_unidade` | 7813 (100%) | 1 · 16 · 77 |
| `id_subcategoria` | 7813 (100%) | 1 |
| `id_empresa` | 7813 (100%) | 1 |
| `pode_desconto` | 7813 (100%) | 'S' |
| `pode_fracionado` | 7813 (100%) | 'N' · 'S' |
| `pode_balanca` | 7813 (100%) | 'N' · 'S' |
| `pode_lote` | 7813 (100%) | 'N' |
| `pode_comissao` | 7813 (100%) | 'S' |
| `pode_lerpeso` | 7813 (100%) | 'N' |
| `pode_atualizarncm` | 7813 (100%) | 'S' |
| `datahora_cadastro` | 7813 (100%) | '2020-01-30 16:22:57' · '2020-01-30 16:22:58' · '2020-01-30 16:22:59' |
| `datahora_alteracao` | 7813 (100%) | '2023-11-01 08:50:13' · '2023-11-01 09:42:26' · '2023-11-01 09:42:33' |
| `qtd_embalagem` | 7813 (100%) | 1.000 |
| `tipo_produto` | 7813 (100%) | 'PRODUTO' |
| `ativo` | 7813 (100%) | '1' |
| `observacoes` | 7813 (100%) | '\nPRODUTO DE MIGRACAO: 2023-11-01 09:37:44' |
| `rms_med` | 7813 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 7813 (100%) | 'S' |
| `trib_pissaida` | 7813 (100%) | '07' |
| `trib_cofinssaida` | 7813 (100%) | '07' |
| `trib_genero` | 7813 (100%) | '94' · '84' · '74' |
| `preco_compra` | 7796 (100%) | 32.140 · 24.790 · 72.620 |
| `valor_compra` | 7796 (100%) | 32.140 · 24.790 · 72.620 |
| `preco_custo` | 7796 (100%) | 32.140 · 22.000 · 71.550 |
| `preco_venda` | 7719 (99%) | 64.280 · 44.000 · 152.000 |
| `margem_lucro` | 7625 (98%) | 100.000 · 112.440 · 135.400 |
| `codigo_barras` | 6676 (85%) | '7898488465991' · '7898380670288' · '7898380673906' |
| `estoque` | 6600 (84%) | 4.000 · 10.000 · 1.000 |
| `codigo` | 2698 (35%) | '12043' · '18980' · '16704' |
| `descricao` | 1517 (19%) | 'SIFAO TUBO EXTENSIVO UNIVERSAL BRANCO PORCA PP SACO PLAST.' · 'MEC. ENTRADA UNIVERSAL P/ CAIXA ACOPLADA BAIXA E ALTA P SAC · 'KIT COMPLETO UNIVERSAL P/ CAIXA ACOPLADA C/ MEC. ACIONADOR  |
| `preco_venda2` | 63 (1%) | 30.000 · 41.500 · 32.000 |
| `margem_lucro2` | 63 (1%) | 41.660 · 68.660 · 120.800 |
| `referencia` | 60 (1%) | '17898057720046' · '17891114011071' · '17897321123927' |
| `trib_icmsaliqsaida` | 3 (0%) | 12.000 · 17.000 |
| `preco_venda3` | 2 (0%) | 40.000 · 32.000 |
| `margem_lucro3` | 2 (0%) | 62.560 · 90.150 |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`
 _(+26)_

### `ajusteestoque` — 6.600 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6600 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6600 (100%) | 1 |
| `id_localestoque` | 6600 (100%) | 1 |
| `id_produto` | 6600 (100%) | 4 · 6 · 7 |
| `id_usuario` | 6600 (100%) | 1 |
| `estoque_desejado` | 6600 (100%) | 4.000 · 10.000 · 1.000 |
| `diferenca` | 6600 (100%) | 4.000 · 10.000 · 1.000 |
| `data_hora` | 6600 (100%) | '2023-11-01 09:37:51' |
| `obs` | 6600 (100%) | 'MIGRACAO' |
| `status` | 6600 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 6.600 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6600 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6600 (100%) | 1 |
| `id_localestoque` | 6600 (100%) | 1 |
| `id_controle` | 6600 (100%) | 1 · 2 · 3 |
| `id_produto` | 6600 (100%) | 4 · 6 · 7 |
| `quantidade` | 6600 (100%) | 4.000 · 10.000 · 1.000 |
| `data_hora` | 6600 (100%) | '2023-11-01 09:37:51' |
| `operacao` | 6600 (100%) | 'E' |
| `tipo` | 6600 (100%) | 'AE' |
| `descricao_tipo` | 6600 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 6600 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 6.600 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6600 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6600 (100%) | 1 |
| `id_produto` | 6600 (100%) | 4 · 6 · 7 |
| `id_localestoque` | 6600 (100%) | 1 |
| `quantidade` | 6600 (100%) | 4.000 · 10.000 · 1.000 |
| `datahora_alteracao` | 6600 (100%) | '2023-11-01 09:37:51' |

### `cliente` — 1.753 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1753 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1753 (100%) | '9' · '1' |
| `nome` | 1753 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ALEXANDRO GLEYMISON DE LIMA SILVA' |
| `ativo` | 1753 (100%) | '1' |
| `tipo` | 1753 (100%) | 'F' · 'J' |
| `id_pais` | 1753 (100%) | 34 |
| `id_estado` | 1753 (100%) | 22 · 4 · 16 |
| `id_cidade` | 1753 (100%) | 51 · 1732 · 1730 |
| `id_estado2` | 1753 (100%) | 22 · 4 · 16 |
| `id_cidade2` | 1753 (100%) | 51 · 1732 · 1730 |
| `id_empresa` | 1753 (100%) | 1 |
| `data_cadastro` | 1753 (100%) | '2019-09-25' · '2020-01-30' · '2021-01-11' |
| `pode_aprazo` | 1753 (100%) | 'S' |
| `pode_cartacobranca` | 1753 (100%) | 'S' |
| `tabela_preco` | 1753 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1753 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1753 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 1751 (100%) | '00000000000' · '05378195411' · '34924957453' |
| `obs` | 1751 (100%) | 'FONE-1: \nCONTATO: \nMIGRACAO: 2023-11-01 08:52:17' · 'FONE-1: \nCONTATO: ALMIR\nMIGRACAO: 2023-11-01 08:52:17' · 'FONE-1: 82993151811\nCONTATO: \nMIGRACAO: 2023-11-01 08:52: |
| `apelido_adi` | 1751 (100%) | 'ALEXANDRO GLEYMISON' · 'ALTAMIR DE LIMA SANT' · 'AMARO ANTENOR DE SOU' |
| `numero_cartao` | 1751 (100%) | '2' · '3' · '4' |
| `avalista_cpf` | 1744 (99%) | '   .   .   -  ' |
| `avalista_fone` | 1744 (99%) | '(  )    -    ' |
| `numero` | 1744 (99%) | 's n' · 'SN' · '102,103' |
| `cep` | 1705 (97%) | '57935000' · '57925000' · '57039700' |
| `rg` | 1581 (90%) | '98001177622' · '583294' · '2002001149266' |
| `bairro` | 584 (33%) | 'CENTRO' · 'SONHO VERDE' · 'IPIOCA' |
| `endereco` | 448 (26%) | 'RUA GUILHERMINA ROSA' · 'TRAV. SEBASTIAO FERREIRA SANTOS' · 'AV. ANTONIO REINALDO' |
| `razao_social` | 152 (9%) | 'ASPROVERDE - ASSOCIACAO DOS PROPRIETARIOS DE IMOVEIS DO EMP · 'ASS DE PROP E/OU MOR DO LOT RES ANGRA DE IPIOCA' · 'ASS DOS MOR E PRO DE LT DO RES AGUAS MANSAS' |
| `referencia` | 142 (8%) | 'AO LADO DO ARMAZEN DO ZE' · 'RUA AO LADO DO POSTO DE SAUDE, DEPOIS QUE DES' · 'ENFRENTE AO MANEZINHO' |
| `ie` | 76 (4%) | 'ISENTO' · 'isento' · '242726526' |
| `email_adi` | 48 (3%) | 'arivanjr@hotmail.com' · 'angradeipioca@gmail.com' · 'residaguasmansas@hotmail.com' |
| `nascimento_adi` | 13 (1%) | '1938-08-07' · '1985-02-03' · '1993-02-08' |
| `sexo_adi` | 11 (1%) | ' ' |
| `estcivil_adi` | 11 (1%) | ' ' |
| `datahora_alteracao` | 11 (1%) | '2023-07-06 09:38:33' · '2023-11-01 09:42:00' · '2023-11-01 09:42:03' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+33)_

### `pagar` — 1.514 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1514 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1514 (100%) | 1 |
| `id_empresa` | 1514 (100%) | 1 |
| `id_pagamento` | 1514 (100%) | 46 |
| `id_planocontas` | 1514 (100%) | 108 |
| `id_fornecedor` | 1514 (100%) | 140 · 91 · 120 |
| `id_contamovimento` | 1514 (100%) | 1 |
| `tipo` | 1514 (100%) | 'FP' |
| `status` | 1514 (100%) | 'CA' |
| `documento` | 1514 (100%) | '00' |
| `numero_nf` | 1514 (100%) | '56201' · '1618768' · '1618769' |
| `lancamento` | 1514 (100%) | '2020-01-27' · '2020-01-16' · '2020-01-29' |
| `emissao` | 1514 (100%) | '2020-02-05 12:07:12' · '2020-02-05 17:12:00' · '2020-02-05 17:42:38' |
| `vencimento` | 1514 (100%) | '2020-01-27' · '2020-01-16' · '2020-01-29' |
| `parcela` | 1514 (100%) | '1/1' |
| `valor_original` | 1514 (100%) | 2826.090 · 2175.900 · 752.090 |
| `valor` | 1514 (100%) | 2826.090 · 2175.900 · 752.090 |
| `historico` | 1514 (100%) | 'MIGRACAO SOFTSHOP: 2023-11-01 09:10:39' |
| `valor_arec` | 1514 (100%) | 2826.090 · 2175.900 · 752.090 |
| `obs` | 1514 (100%) | 'Categoria: DESPESAS DIRETAS\nTipo: NOTA FISCAL\nUsuario: FR |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.177 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1177 (100%) | 1 · 2 · 3 |
| `cest` | 1177 (100%) | '0000000' · '0100200' · '0100300' |
| `ncm` | 1177 (100%) | '00000000' · '3917' · '39181000' |
| `descricao` | 1174 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Protetores de caaamba' |

### `fornecedor` — 150 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 150 (100%) | 1 · 2 · 3 |
| `id_empresa` | 150 (100%) | 1 |
| `id_estado` | 150 (100%) | 14 · 4 · 24 |
| `id_cidade` | 150 (100%) | 184 · 1730 · 3879 |
| `tipo` | 150 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 150 (100%) | 'SEL' · 'Outros' |
| `nome` | 150 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'A M DISTRIBUIDORA DE BATERIAS LTDA' |
| `fone` | 150 (100%) | '(  )     -   ' · '(  )    -    ' |
| `fax` | 150 (100%) | '(  )     -   ' · '(  )    -    ' |
| `ativo` | 150 (100%) | '1' |
| `obs` | 148 (99%) | 'FONE-1: 8231858787\nFONE-2: \nCONTATO: \nMIGRACAO: 2023-11- · 'FONE-1: 1126000337\nFONE-2: \nCONTATO: \nMIGRACAO: 2023-11- |
| `bairro` | 147 (98%) | 'SEM BAIRRO' · 'TRAPICHE DA BARRA' · 'JD IZILDINHA' |
| `razao_social` | 146 (97%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'A M DISTRIBUIDORA DE BATERIAS LTDA' |
| `cnpj_cpf` | 146 (97%) | '00.000.000/0000-00' · '05.786.242/0001-76' · '41.542.178/0001-41' |
| `endereco` | 145 (97%) | 'RUA GUILHERME ROGATO, 111, 111' · 'ESTRADA DO ITAIM, 258' · 'RUA LAGO DE PEDRA, 663' |
| `cep` | 144 (96%) | '57010400' · '07262160' · '07260200' |
| `ie` | 143 (95%) | '248458124' · '127349724118' · '127049864117' |
| `numero` | 42 (28%) | '265' · '161' · '142' |
| `email_site` | 1 (1%) | 'amarelinhaatacadao@hotmail.com' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 109 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 109 (100%) | 1 · 2 · 3 |
| `descricao` | 109 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 109 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 109 (100%) | '2023-07-06 09:38:33' · '2023-11-01 08:47:02' |
| `ativo` | 109 (100%) | '1' |
| `nome` | 21 (19%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fabricante` — 28 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 28 (100%) | 1 · 2 · 3 |
| `nome` | 28 (100%) | 'PADRAO' · 'SELECIONE' · 'APIS DELTA' |
| `datahora_alteracao` | 28 (100%) | '2023-07-06 09:38:33' · '2023-11-01 08:46:08' |
| `ativo` | 28 (100%) | '1' |

### `categoria` — 22 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22 (100%) | 1 · 2 · 3 |
| `nome` | 22 (100%) | 'PADRAO' · 'SERVICOS' · 'USO E CONSUMO' |
| `pode_gourmet` | 22 (100%) | 'SIM' |
| `datahora_alteracao` | 22 (100%) | '2023-07-06 09:38:33' · '2023-11-01 08:47:30' |
| `ativo` | 22 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'AL' |
| `id_estado` | 2 (100%) | 14 · 4 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' |
| `cofins_saida` | 2 (100%) | '07' |
| `datahora_alteracao` | 2 (100%) | '2023-07-06 09:38:33' · '2023-11-01 09:38:30' |
| `ativo` | 2 (100%) | '1' |
| `ipi_cst` | 1 (50%) | '53' |
| `ipi_codigo_enquadramento` | 1 (50%) | '999' |
| `genero` | 1 (50%) | '94' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

