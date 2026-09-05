# Gabarito — Fenix Mysql

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `fenixmysql` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\FENIX_MYSQL` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 13.562 |
| `ncm` | 10.462 |
| `cest` | 1.250 |
| `ajusteestoque` | 792 |
| `estoque` | 792 |
| `estoquesaldo` | 792 |
| `unidade` | 490 |
| `fornecedor` | 186 |
| `cliente` | 181 |
| `categoria` | 115 |
| `fabricante` | 9 |
| `grupotributacao` | 5 |
| **TOTAL** | **28.636** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 13.562 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13562 (100%) | 100000 · 100001 · 100002 |
| `nome` | 13562 (100%) | 'COXA DE FRANGO DESOSADA' · 'SALGADINHO SELECAO' · 'CADERNO 15 MATERIA CAPA DURA 300 FOLHAS' |
| `descricao` | 13562 (100%) | 'COXA DE FRANGO DESOSADA' · 'SALGADINHO SELECAO' · 'CADERNO 15 MATERIA CAPA DURA 300 FOLHAS' |
| `id_grupotributacao` | 13562 (100%) | 4 · 2 · 5 |
| `id_categoria` | 13562 (100%) | 17 · 6 · 5 |
| `id_cfop` | 13562 (100%) | 355 · 289 |
| `id_cst` | 13562 (100%) | 21 · 14 · 22 |
| `id_ncm` | 13562 (100%) | 408 · 126 · 217 |
| `id_cest` | 13562 (100%) | 1 |
| `id_fabricante` | 13562 (100%) | 1 · 2 · 3 |
| `id_fornecedor` | 13562 (100%) | 1 |
| `id_unidade` | 13562 (100%) | 9 · 1 · 480 |
| `id_subcategoria` | 13562 (100%) | 1 |
| `id_empresa` | 13562 (100%) | 1 |
| `pode_desconto` | 13562 (100%) | 'S' |
| `pode_fracionado` | 13562 (100%) | 'N' · 'S' |
| `pode_balanca` | 13562 (100%) | 'N' · 'S' |
| `pode_lote` | 13562 (100%) | 'N' |
| `pode_comissao` | 13562 (100%) | 'S' |
| `pode_lerpeso` | 13562 (100%) | 'N' |
| `pode_atualizarncm` | 13562 (100%) | 'S' |
| `datahora_cadastro` | 13562 (100%) | '2016-08-07 15:45:49' · '2017-02-28 15:45:49' · '2017-03-02 15:45:49' |
| `datahora_alteracao` | 13562 (100%) | '2023-02-02 15:49:37' · '2023-02-02 16:00:56' · '2023-02-02 16:00:52' |
| `qtd_embalagem` | 13562 (100%) | 1.000 |
| `tipo_produto` | 13562 (100%) | 'PRODUTO' |
| `observacoes` | 13562 (100%) | '\nPRODUTO DE MIGRACAO: 2023-02-02 15:50:34' |
| `rms_med` | 13562 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 13562 (100%) | 'S' |
| `trib_ipisaida` | 13562 (100%) | '99' · '50' · '53' |
| `trib_pissaida` | 13562 (100%) | '99' · '01' · '08' |
| `trib_cofinssaida` | 13562 (100%) | '08' · '01' |
| `trib_genero` | 13562 (100%) | '48' · '16' · '21' |
| `ativo` | 13560 (100%) | '1' |
| `preco_venda` | 13392 (99%) | 8.000 · 1.500 · 16.000 |
| `codigo_barras` | 13053 (96%) | '7891515544584' · '7896805320480' · '7896934403399' |
| `preco_compra` | 8097 (60%) | 1.100 · 0.410 · 2.000 |
| `valor_compra` | 8097 (60%) | 1.100 · 0.410 · 2.000 |
| `preco_custo` | 8097 (60%) | 1.100 · 0.410 · 2.000 |
| `margem_lucro` | 7987 (59%) | 36.360 · 21.950 · 50.000 |
| `estoque` | 792 (6%) | 20.000 · 56.224 · 1.000 |
| `codigo` | 502 (4%) | '25' · '40' · '41' |
| `preco_venda2` | 80 (1%) | 10.000 · 13.000 · 7.250 |
| `margem_lucro2` | 77 (1%) | 44.930 · 141.190 · 47.360 |
| `desconto_max` | 9 (0%) | 4.670 · 2.500 · 2.880 |
| `referencia` | 6 (0%) | '789789055698576' · '0018957898913269224' · '57896110100154789611' |
| `tipo_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+22)_

### `ncm` — 10.462 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10462 (100%) | 1 · 2 · 3 |
| `codigo` | 10462 (100%) | '00000000' · '02012020' · '02013000' |
| `ativo` | 10462 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 12.000 · 17.000 · 27.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 15.010 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 19.110 · 19.780 |
| `descricao` | 9864 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `ajusteestoque` — 792 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 792 (100%) | 1 · 2 · 3 |
| `id_empresa` | 792 (100%) | 1 |
| `id_localestoque` | 792 (100%) | 1 |
| `id_produto` | 792 (100%) | 100018 · 100025 · 100026 |
| `id_usuario` | 792 (100%) | 1 |
| `estoque_desejado` | 792 (100%) | 20.000 · 56.224 · 1.000 |
| `diferenca` | 792 (100%) | 20.000 · 56.224 · 1.000 |
| `data_hora` | 792 (100%) | '2023-02-02 15:51:08' |
| `obs` | 792 (100%) | 'MIGRACAO' |
| `status` | 792 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 792 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 792 (100%) | 1 · 2 · 3 |
| `id_empresa` | 792 (100%) | 1 |
| `id_localestoque` | 792 (100%) | 1 |
| `id_controle` | 792 (100%) | 1 · 2 · 3 |
| `id_produto` | 792 (100%) | 100018 · 100025 · 100026 |
| `quantidade` | 792 (100%) | 20.000 · 56.224 · 1.000 |
| `data_hora` | 792 (100%) | '2023-02-02 15:51:08' |
| `operacao` | 792 (100%) | 'E' |
| `tipo` | 792 (100%) | 'AE' |
| `descricao_tipo` | 792 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 792 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 792 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 792 (100%) | 1 · 2 · 3 |
| `id_empresa` | 792 (100%) | 1 |
| `id_produto` | 792 (100%) | 100018 · 100025 · 100026 |
| `id_localestoque` | 792 (100%) | 1 |
| `quantidade` | 792 (100%) | 20.000 · 56.224 · 1.000 |
| `datahora_alteracao` | 792 (100%) | '2023-02-02 15:51:08' |

### `unidade` — 490 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 490 (100%) | 1 · 2 · 3 |
| `descricao` | 490 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 490 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 490 (100%) | '2022-04-20 10:31:31' · '2023-02-02 15:42:03' |
| `ativo` | 490 (100%) | '1' |
| `nome` | 475 (97%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 186 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 186 (100%) | 1 · 2 · 3 |
| `id_empresa` | 186 (100%) | 1 |
| `id_estado` | 186 (100%) | 14 · 13 · 17 |
| `id_cidade` | 186 (100%) | 184 · 5182 · 5266 |
| `tipo` | 186 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 186 (100%) | 'SEL' · 'Outros' |
| `nome` | 186 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FRIOS JUINA' |
| `fone` | 186 (100%) | '(  )    -    ' |
| `fax` | 186 (100%) | '(  )    -    ' |
| `ativo` | 186 (100%) | '1' |
| `obs` | 184 (99%) | 'CONTATO:  \nTEL:  06635663289\nCEL:  \nOBS:  \n\nMIGRACAO F · 'CONTATO:  \nTEL:  6533260818\nCEL:  \nOBS:  \n\nMIGRACAO FE · 'CONTATO:  \nTEL:  6533261829\nCEL:  \nOBS:  \n\nMIGRACAO FE |
| `cnpj_cpf` | 149 (80%) | '00.000.000/0000-00' · '07.773.295/0001-88' · '08.415.791/0015-28' |
| `razao_social` | 147 (79%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BLESSER COM E TRANSP FRIOS LTDA - EPP' |
| `bairro` | 143 (77%) | 'SEM BAIRRO' · 'MODULO 05' · 'SETOR INDUSTRIAL' |
| `ie` | 141 (76%) | '133137872' · '134539940' · '131770756' |
| `endereco` | 141 (76%) | 'AV ULISSES GUIMARAES 970' · 'AVENIDA INACIO BITTENCOURT CARDOSO' · 'RUA ARLINDO LOPES DA SILVA' |
| `cep` | 141 (76%) | '78320000' · '78300000' · '78150538' |
| `numero` | 130 (70%) | '000' · '3350' · '2053' |
| `email_site` | 1 (1%) | 'SAITILIMAO@GMAIL.COM' |

_Sempre vazias:_ `id_planocontas`

### `cliente` — 181 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 181 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 181 (100%) | '9' · '1' |
| `nome` | 181 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'FRANCIELE LAURENTINO DE OLIVEIRA' |
| `tipo` | 181 (100%) | 'F' · 'J' |
| `id_pais` | 181 (100%) | 34 |
| `id_estado` | 181 (100%) | 22 · 13 · 7 |
| `id_cidade` | 181 (100%) | 51 · 5264 · 5288 |
| `id_estado2` | 181 (100%) | 22 · 13 · 7 |
| `id_cidade2` | 181 (100%) | 51 · 5264 · 5288 |
| `id_empresa` | 181 (100%) | 1 |
| `data_cadastro` | 181 (100%) | '2019-09-25' · '2010-10-14' · '2010-10-15' |
| `pode_aprazo` | 181 (100%) | 'S' |
| `pode_cartacobranca` | 181 (100%) | 'S' |
| `tabela_preco` | 181 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 181 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 181 (100%) | '(  )    -    ' |
| `avalista_cpf` | 180 (99%) | '   .   .   -  ' |
| `avalista_fone` | 180 (99%) | '(  )    -    ' |
| `obs` | 179 (99%) | 'CONTATO:  FRANCIELE LAURENTINO DE OLIVEIRA\nTEL:  \nCEL:  \ · 'CONTATO:  BASILIO\nTEL:  \nCEL:  \nOBS:  ' · 'CONTATO:  JOEL MEDEIRO SILVA\nTEL:  \nCEL:  \nOBS:  ' |
| `nascimento_adi` | 179 (99%) | '1900-01-01' · '1978-09-16' · '1975-09-06' |
| `ativo` | 175 (97%) | '1' |
| `endereco` | 150 (83%) | 'RUA SANTA MARIA' · 'RUA CASTELO BRANCO' · 'RUA 22 QUADRA 50 CVASA 02' |
| `bairro` | 150 (83%) | 'OURO VERDE' · 'JARBIN OURO VERDE' · 'JARDIN ITAMARATI' |
| `numero` | 148 (82%) | '5' · 'null' · '86N' |
| `referencia` | 142 (78%) | 'NULL' · 'N' · 'E' |
| `cep` | 140 (77%) | '78370000' · '78460000' · '78098300' |
| `orgao` | 43 (24%) | '126607193' · 'SSP/MT' |
| `cpf_cnpj` | 24 (13%) | '00000000000' · '53077997991' · '87781581172' |
| `rg` | 9 (5%) | '381836836' · '12500670' · '12607193' |
| `ie` | 9 (5%) | '131531948' · '134655826' · '133095665' |
| `razao_social` | 9 (5%) | 'COMERCIAL KUMBUKA DE CEREAIS LTDA' · 'MIKA DISTRIBUIDORA DE ALIMENTOS LTDA' · 'ELETROMAR MOVEIS E ELETRO DOMESTICOS LTDA F17' |
| `limite_credito` | 5 (3%) | 500.000 · 600.000 · 700.000 |
| `email_adi` | 5 (3%) | 'novaolimpia@martinello.com.br' · 'machado_crediario@hotmail.com>' · 'de_principal' |
| `sexo_adi` | 3 (2%) | ' ' |
| `estcivil_adi` | 3 (2%) | ' ' |
| `datahora_alteracao` | 3 (2%) | '2022-04-20 10:31:31' · '2023-02-02 15:59:52' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+33)_

### `categoria` — 115 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 115 (100%) | 1 · 2 · 3 |
| `nome` | 115 (100%) | 'PADRAO' · 'PRODOTO GERAL' · 'FRAUDAS' |
| `datahora_alteracao` | 115 (100%) | '2022-04-20 10:31:31' · '2023-02-02 15:39:04' |
| `ativo` | 115 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fabricante` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'PADRAO' · 'LAC BOM' · 'TODESCHINI' |
| `datahora_alteracao` | 9 (100%) | '2022-04-20 10:31:31' · '2023-02-02 15:41:24' |
| `ativo` | 9 (100%) | '1' |

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 08 * 08  /  ORIGE |
| `uf` | 5 (100%) | 'PA' · 'MT' |
| `id_estado` | 5 (100%) | 14 · 13 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 21 · 22 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' · '01' · '08' |
| `cofins_saida` | 5 (100%) | '07' · '01' · '08' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '02' · '22' · '48' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

