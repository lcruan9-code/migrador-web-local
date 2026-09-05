# Gabarito — Farmax

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `farmax` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\FARMAX` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - SCRIPT MULTIEMPRESA.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `cliente` | 73.864 |
| `produto` | 69.956 |
| `conveniocliente` | 36.159 |
| `ncm` | 10.471 |
| `ajusteestoque` | 8.435 |
| `estoquesaldo` | 8.435 |
| `estoque` | 8.435 |
| `cest` | 1.265 |
| `fabricante` | 641 |
| `fornecedor` | 58 |
| `unidade` | 36 |
| `cst` | 23 |
| `subcategoria` | 11 |
| `convenio` | 11 |
| `categoria` | 10 |
| `grupotributacao` | 7 |
| `empresa` | 4 |
| **TOTAL** | **217.821** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `cliente` — 73.864 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 73864 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 73864 (100%) | '9' |
| `nome` | 73864 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'REBECA BENTO RESENDE' |
| `tipo` | 73864 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 73864 (100%) | 34 · 78 |
| `id_estado` | 73864 (100%) | 22 · 19 · 28 |
| `id_cidade` | 73864 (100%) | 51 · 3262 · 3213 |
| `id_estado2` | 73864 (100%) | 22 · 19 · 28 |
| `id_cidade2` | 73864 (100%) | 51 · 3262 · 3213 |
| `id_empresa` | 73864 (100%) | 1 |
| `data_cadastro` | 73864 (100%) | '2019-09-25' · '2023-04-02' · '2023-07-02' |
| `datahora_alteracao` | 73864 (100%) | '2024-01-11 16:18:27' · '2024-03-01 12:19:55' · '2024-03-01 12:53:30' |
| `pode_aprazo` | 73864 (100%) | 'S' |
| `pode_cartacobranca` | 73864 (100%) | 'S' |
| `tabela_preco` | 73864 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 73864 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 73864 (100%) | '(  )    -    ' |
| `avalista_cpf` | 73863 (100%) | '   .   .   -  ' |
| `avalista_fone` | 73863 (100%) | '(  )    -    ' |
| `obs` | 73862 (100%) | 'FONE: (21)99484-6719\nFAX: (21)90000-0000\nREF BANC: \nOBS: · 'FONE: (21)96642-7442\nFAX: (21)90000-0000\nREF BANC: \nOBS: · 'FONE: (21)99265-9275\nFAX: \nREF BANC: \nOBS: ' |
| `numero_cartao` | 73862 (100%) | '1' · '2' · '3' |
| `numero` | 73788 (100%) | 'SN' · '88' · '21' |
| `endereco` | 73123 (99%) | 'TRAV MARIA N3' · 'RUA DO ANTENOS CORREIA' · 'CORONEL ANTONIO AZEVEDO' |
| `telefone` | 72680 (98%) | '(21)99484-6719' · '(21)96642-7442' · '(21)99265-9275' |
| `bairro` | 67935 (92%) | 'SANTISSIMO' · 'SENADOR CAMARA' · 'S CAMARA' |
| `nascimento_adi` | 57902 (78%) | '2023-09-30' · '1899-12-30' · '2022-07-05' |
| `ativo` | 37767 (51%) | '1' |
| `referencia` | 29248 (40%) | 'PROX AO BAR DO LINIU' · 'PROX PELA RUA FARMA LIDA' · 'PROX MERCADO PARDAL' |
| `cep` | 21876 (30%) | '21843155' · '00000000' · '23010080' |
| `cpf_cnpj` | 19523 (26%) | '00000000000' · '13139393741' · '11111111111' |
| `email_adi` | 439 (1%) | ' ' · 'otica vida nova' · 'prox.ao lado do de garagem ' |
| `limite_credito` | 197 (0%) | 1000.000 · 600.000 · 9999999999.000 |
| `fax` | 86 (0%) | '(21)90000-0000' · '(21)96684-9303' · '(00)00000-0000' |
| `ie` | 11 (0%) | '1' · 'RITA' · 'LUCIO' |
| `rg` | 6 (0%) | '059547059' · '281049866' · '270123821' |
| `razao_social` | 5 (0%) | 'D. TEREZA' · 'JEANE' · 'JOANA' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `tel_comercial`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+32)_

### `produto` — 69.956 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 69956 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 69956 (100%) | '000000' · '000002' · '000003' |
| `id_grupotributacao` | 69956 (100%) | 2 · 6 · 3 |
| `id_categoria` | 69956 (100%) | 10 · 9 · 6 |
| `id_cfop` | 69956 (100%) | 289 · 355 |
| `id_cst` | 69956 (100%) | 1 · 10 · 3 |
| `id_ncm` | 69956 (100%) | 1 · 112 · 61 |
| `id_cest` | 69956 (100%) | 1 · 3 · 2 |
| `id_fabricante` | 69956 (100%) | 109 · 352 · 229 |
| `id_fornecedor` | 69956 (100%) | 1 |
| `id_unidade` | 69956 (100%) | 1 |
| `id_subcategoria` | 69956 (100%) | 11 · 10 · 7 |
| `id_empresa` | 69956 (100%) | 1 |
| `pode_desconto` | 69956 (100%) | 'S' |
| `pode_fracionado` | 69956 (100%) | 'N' |
| `pode_balanca` | 69956 (100%) | 'N' |
| `pode_lote` | 69956 (100%) | 'N' |
| `pode_comissao` | 69956 (100%) | 'S' |
| `pode_lerpeso` | 69956 (100%) | 'N' |
| `pode_atualizarncm` | 69956 (100%) | 'S' |
| `datahora_cadastro` | 69956 (100%) | '2023-06-07 11:04:17' · '2022-05-09 11:04:17' · '2024-03-01 12:22:51' |
| `datahora_alteracao` | 69956 (100%) | '2024-03-01 12:22:52' · '2024-03-01 12:51:37' |
| `preco_venda` | 69956 (100%) | 39.990 · 15.990 · 3.000 |
| `qtd_embalagem` | 69956 (100%) | 1.000 |
| `tipo_produto` | 69956 (100%) | 'PRODUTO' |
| `ativo` | 69956 (100%) | '1' |
| `observacoes` | 69956 (100%) | '\nPRODUTO DE MIGRACAO: 2024-03-01 12:32:12' |
| `rms_med` | 69956 (100%) | ' .    .    .   - ' · '1.0553.0373.030-1' · '1.6773.0511.004-9' |
| `med_podeatualizar` | 69956 (100%) | 'S' |
| `trib_pissaida` | 69956 (100%) | '07' |
| `trib_cofinssaida` | 69956 (100%) | '07' |
| `trib_genero` | 69956 (100%) | '00' · '30' · '33' |
| `nome` | 69955 (100%) | 'NORIFER 30ML' · 'J&J FR BABY PRIMEIROS MESES PQ C/30' · 'ESMALTE NATI' |
| `preco_compra` | 69953 (100%) | 10.120 · 11.990 · 0.010 |
| `valor_compra` | 69953 (100%) | 10.120 · 11.990 · 0.010 |
| `preco_custo` | 69953 (100%) | 10.120 · 11.990 · 0.010 |
| `custo_medio` | 69950 (100%) | 10.120 · 11.990 · 0.010 |
| `codigo_barras` | 69391 (99%) | '7898277713173' · '7891010936846' · '7896000791603' |
| `margem_lucro` | 68669 (98%) | 295.160 · 33.360 · 29900.000 |
| `preco_venda3` | 11952 (17%) | 21.470 · 6.990 · 9.990 |
| `margem_lucro3` | 10835 (15%) | 63.270 · 60.690 · 272.760 |
| `tipo_med` | 9023 (13%) | 'POSITIVA' · 'NEGATIVA' · ' ' |
| `descricao` | 8534 (12%) | 'DIVALPROATO DE SODIO' · 'ACIDO ASCORBICO' · 'PALMITATO DE RETINOL+CLORIDRATO DE TIAMINA+FOSFATO SODICO D |
| `preco_venda2` | 2711 (4%) | 22.840 · 7.000 · 6.000 |
| `margem_lucro2` | 2675 (4%) | 73.690 · 60.920 · 79.640 |
| `estoque` | 2566 (4%) | 13.000 · 44.000 · 1.000 |
| `referencia` | 1282 (2%) | '7898959065347' · '7896902212194' · '7896676433043' |
| `preco_promocao` | 1211 (2%) | 24.990 · 26.990 · 39.990 |
| `preco_venda4` | 512 (1%) | 7.700 · 5.990 · 29.990 |
| `margem_lucro4` | 495 (1%) | 52.170 · 18.380 · 163.530 |
| `comissao` | 346 (0%) | 10.000 · 9.000 · 8.000 |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`
 _(+24)_

### `conveniocliente` — 36.159 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36159 (100%) | 3 · 5 · 6 |
| `id_convenio` | 36159 (100%) | 2 · 1 · 7 |
| `id_cliente` | 36159 (100%) | 6 · 8 · 9 |
| `historico` | 36159 (100%) | 'MIGRACAO' |
| `ativo` | 36159 (100%) | '1' |
| `matricula` | 36097 (100%) | '1000' · '999999.00' · '1000001.0' |
| `limite_credito` | 43 (0%) | 20000.000 · 120.000 |

### `ncm` — 10.471 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10471 (100%) | 1 · 2 · 3 |
| `codigo` | 10471 (100%) | '00000000' · '11043000' · '11062000' |
| `ativo` | 10471 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 20.000 · 7.000 · 14.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 14.890 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 18.830 · 18.190 |
| `descricao` | 10235 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 8.435 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8435 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8435 (100%) | 1 · 2 · 3 |
| `id_localestoque` | 8435 (100%) | 1 · 2 · 3 |
| `id_produto` | 8435 (100%) | 100018 · 100029 · 100094 |
| `id_usuario` | 8435 (100%) | 1 |
| `estoque_desejado` | 8435 (100%) | 13.000 · 44.000 · 1.000 |
| `diferenca` | 8435 (100%) | 13.000 · 44.000 · 1.000 |
| `data_hora` | 8435 (100%) | '2024-03-01 12:38:57' · '2024-03-01 12:43:19' · '2024-03-01 12:44:11' |
| `obs` | 8435 (100%) | 'MIGRACAO' |
| `status` | 8435 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 8.435 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8435 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8435 (100%) | 1 · 2 · 3 |
| `id_produto` | 8435 (100%) | 100018 · 100029 · 100094 |
| `id_localestoque` | 8435 (100%) | 1 · 2 · 3 |
| `quantidade` | 8435 (100%) | 13.000 · 44.000 · 1.000 |
| `datahora_alteracao` | 8435 (100%) | '2024-03-01 12:39:03' · '2024-03-01 12:43:47' · '2024-03-01 12:44:40' |

### `estoque` — 8.435 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8435 (100%) | 1 · 2 · 3 |
| `id_empresa` | 8435 (100%) | 1 · 2 · 3 |
| `id_localestoque` | 8435 (100%) | 1 · 2 · 3 |
| `id_controle` | 8435 (100%) | 1 · 2 · 3 |
| `id_produto` | 8435 (100%) | 100018 · 100029 · 100094 |
| `quantidade` | 8435 (100%) | 13.000 · 44.000 · 1.000 |
| `data_hora` | 8435 (100%) | '2024-03-01 12:38:57' · '2024-03-01 12:43:19' · '2024-03-01 12:44:11' |
| `operacao` | 8435 (100%) | 'E' |
| `tipo` | 8435 (100%) | 'AE' |
| `descricao_tipo` | 8435 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 8435 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.265 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1265 (100%) | 1 · 2 · 3 |
| `cest` | 1265 (100%) | '0000000' · '1300400' · '2801400' |
| `ncm` | 1265 (100%) | '00000000' · '3003' · '33059000' |
| `descricao` | 1265 (100%) | 'PADRAO' · 'Outros tipos de medicamentos - positiva, exceto para uso ve · 'Tintura para o cabelo' |

### `fabricante` — 641 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 641 (100%) | 1 · 2 · 3 |
| `nome` | 641 (100%) | 'PADRAO' · '* DPC DISTRIBUIDORA' · '* PEPSICO' |
| `datahora_alteracao` | 641 (100%) | '2024-01-11 16:18:27' · '2024-03-01 10:48:05' |
| `ativo` | 641 (100%) | '1' |

### `fornecedor` — 58 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 58 (100%) | 1 · 2 · 3 |
| `id_empresa` | 58 (100%) | 1 |
| `id_estado` | 58 (100%) | 14 · 19 · 8 |
| `id_cidade` | 58 (100%) | 184 · 3262 · 3200 |
| `tipo` | 58 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 58 (100%) | 'SEL' · 'Outros' |
| `nome` | 58 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'CIMED' |
| `fone` | 58 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `fax` | 58 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `ativo` | 58 (100%) | '1' |
| `obs` | 56 (97%) | 'FONE: 2121119780\nFAX: \nCONTATO: ' · 'FONE: \nFAX: \nCONTATO: ' · 'FONE: 3432184200\nFAX: \nCONTATO: ' |
| `razao_social` | 54 (93%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'CIMED REMEDIOS S.A.' |
| `cnpj_cpf` | 54 (93%) | '00.000.000/0000-00' · '16.619.378/0002-99' · '25.769.266/0027-63' |
| `bairro` | 42 (72%) | 'SEM BAIRRO' · 'PAVUNA' · 'PILOES' |
| `ie` | 42 (72%) | '11650678' · '11729274' · '87181944' |
| `endereco` | 41 (71%) | 'EST RIO D OURO, 1000 - LOT 01 LTM' · 'ROD EST DOS PILOES' · 'RUA 15 DE NOVEMBRO' |
| `numero` | 40 (69%) | '42485' · '10' · '450' |
| `cep` | 36 (62%) | '21535030' · '25821160' · '27175000' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2024-01-11 16:18:27' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

_Sempre vazias:_ `icms`

### `subcategoria` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `id_categoria` | 11 (100%) | 1 |
| `nome` | 11 (100%) | 'PADRAO' · 'CARTAO CEL' · 'CONTROLADO' |
| `datahora_alteracao` | 11 (100%) | '2024-01-11 16:18:27' · '2024-03-01 10:51:05' |
| `ativo` | 11 (100%) | 1 |

### `convenio` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11 (100%) | 1 · 2 · 3 |
| `id_estado` | 11 (100%) | 19 |
| `id_cidade` | 11 (100%) | 3262 |
| `tipo` | 11 (100%) | 'J' · 'F' |
| `nome` | 11 (100%) | 'FUNCIONARIOS (FILIAL 1)' · 'FUNCIONARIOS (FILIAL 2)' · 'LUCINHA DO PASTEL (FILIAL 3)' |
| `razao_social` | 11 (100%) | 'FUNCIONARIOS (FILIAL 1)' · 'FUNCIONARIOS (FILIAL 2)' · 'LUCINHA DO PASTEL' |
| `fone1` | 11 (100%) | '(  )     -    ' |
| `fone2` | 11 (100%) | '(  )     -    ' |
| `ativo` | 11 (100%) | '1' |
| `cnpj_cpf` | 6 (55%) | '00.000.000/0000-00' · '07.692.423/0001-69' · '26.778.486/0001-87' |
| `bairro` | 1 (9%) | 'BANGU' |
| `cep` | 1 (9%) | '21842030' |
| `ie` | 1 (9%) | '11388043' |

_Sempre vazias:_ `endereco`, `complemento`, `numero`, `email`, `obs`

### `categoria` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'PADRAO' · 'CARTAO CEL' · 'CONTROLADO' |
| `pode_gourmet` | 10 (100%) | 'SIM' |
| `datahora_alteracao` | 10 (100%) | '2024-01-11 16:18:27' · '2024-03-01 10:49:10' |
| `ativo` | 10 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM · '\|  CST 20  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM |
| `uf` | 7 (100%) | 'PA' · 'RJ' |
| `id_estado` | 7 (100%) | 14 · 19 |
| `id_ncm` | 7 (100%) | 1 |
| `id_cst` | 7 (100%) | 14 · 1 · 3 |
| `id_cfop` | 7 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 7 (100%) | 414 |
| `id_cfop_devolucao` | 7 (100%) | 23 |
| `id_cfop_transferencia` | 7 (100%) | 311 |
| `ncm` | 7 (100%) | '00000000' |
| `pis_saida` | 7 (100%) | '07' |
| `cofins_saida` | 7 (100%) | '07' |
| `datahora_alteracao` | 7 (100%) | '2024-01-11 16:18:27' · '2024-03-01 12:46:07' |
| `ativo` | 7 (100%) | '1' |
| `genero` | 6 (86%) | '00' · '33' · '30' |
| `icms_observacao_fiscal` | 6 (86%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (14%) | '53' |
| `ipi_codigo_enquadramento` | 1 (14%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `empresa` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_estados` | 4 (100%) | 14 · 3 |
| `id_cidades` | 4 (100%) | 235 · 36 |
| `id_localestoquevenda` | 4 (100%) | 1 · 2 · 3 |
| `id_grupoempresa` | 4 (100%) | 1 |
| `cnpj` | 4 (100%) | '41.912.302/0001-13' · '44.927.647/0001-39' · '44.456.567/0001-42' |
| `fantasia` | 4 (100%) | 'VIANA UPA' · 'VIANA ENGENHO' · 'VIANA TAQUARAL' |
| `telefone` | 4 (100%) | '(  )     -' |
| `crt` | 4 (100%) | '3' |
| `regime_tributario` | 4 (100%) | 'Lucro Real' |
| `tipo_empresa` | 4 (100%) | 'MATRIZ' · 'FILIAL' |
| `datahora_alteracao` | 4 (100%) | '2024-03-01 12:48:41' · '2024-03-01 12:49:29' · '2024-03-01 12:50:01' |
| `codigo_revenda` | 4 (100%) | '03310103' |
| `logo` | 4 (100%) | 'ÿØÿà\0JFIF\0\0\0\0\0\0ÿÛ\0C\0		\n\r |
| `ativo` | 4 (100%) | '1' |

_Sempre vazias:_ `ie`, `im`, `razao_social`, `endereco`, `numero`, `bairro`, `cep`, `email`, `juros_diario`, `multa`, `cnae`

