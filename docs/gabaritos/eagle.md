# Gabarito — Eagle

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `eagle` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\EAGLE` |
| Script de mapeamento | `2 -  SCRIPT.txt` |
| Script de mapeamento | `2 - SCRIPT NOVO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 11.407 |
| `produto` | 3.029 |
| `cest` | 1.201 |
| `cliente` | 436 |
| `ajusteestoque` | 241 |
| `estoque` | 241 |
| `estoquesaldo` | 241 |
| `unidade` | 37 |
| `fornecedor` | 35 |
| `grupotributacao` | 6 |
| `categoria` | 2 |
| `subcategoria` | 2 |
| **TOTAL** | **16.878** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 11.407 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11407 (100%) | 1 · 2 · 3 |
| `codigo` | 11407 (100%) | '00000000' · '15079019' · '20079990' |
| `ativo` | 11407 (100%) | '1' |
| `vigenciainicio` | 11394 (100%) | '2022-02-20' |
| `vigenciafim` | 11394 (100%) | '2022-03-31' |
| `chave` | 11394 (100%) | '2C01C1' |
| `versao` | 11394 (100%) | '22.1.C' |
| `aliquota_nacional` | 11393 (100%) | 13.450 · 19.810 · 7.850 |
| `aliquota_internacional` | 11393 (100%) | 22.950 · 24.050 · 27.000 |
| `descricao` | 11003 (96%) | 'PADRAO' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `aliquota_estadual` | 10371 (91%) | 18.000 · 7.000 · 20.000 |
| `aliquota_municipal` | 1058 (9%) | 2.810 · 2.960 · 3.120 |

### `produto` — 3.029 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3029 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3029 (100%) | '1' · '4' · '6' |
| `nome` | 3029 (100%) | 'AREIA C/ BRITA 1/2 METRO A PRAZO 100,00' · 'ABRACADEIRA P/ CANO 1/2 *' · 'ABRACADEIRA P/ CANO 3/4*' |
| `id_grupotributacao` | 3029 (100%) | 6 · 2 · 4 |
| `id_categoria` | 3029 (100%) | 2 |
| `id_cfop` | 3029 (100%) | 355 · 289 |
| `id_cst` | 3029 (100%) | 10 · 1 · 7 |
| `id_ncm` | 3029 (100%) | 269 · 165 · 115 |
| `id_cest` | 3029 (100%) | 96 · 30 · 1 |
| `id_fabricante` | 3029 (100%) | 1 |
| `id_fornecedor` | 3029 (100%) | 1 |
| `id_unidade` | 3029 (100%) | 37 · 1 · 9 |
| `id_subcategoria` | 3029 (100%) | 2 |
| `id_empresa` | 3029 (100%) | 1 |
| `pode_desconto` | 3029 (100%) | 'S' |
| `pode_fracionado` | 3029 (100%) | 'N' · 'S' |
| `pode_balanca` | 3029 (100%) | 'N' |
| `pode_lote` | 3029 (100%) | 'N' |
| `pode_comissao` | 3029 (100%) | 'N' |
| `pode_lerpeso` | 3029 (100%) | 'N' |
| `pode_atualizarncm` | 3029 (100%) | 'N' |
| `datahora_cadastro` | 3029 (100%) | '2022-04-05 14:55:16' |
| `datahora_alteracao` | 3029 (100%) | '2022-04-05 14:55:16' |
| `qtd_embalagem` | 3029 (100%) | 1.000 |
| `tipo_produto` | 3029 (100%) | 'PRODUTO' |
| `ativo` | 3029 (100%) | '1' |
| `observacoes` | 3029 (100%) | 'PRODUTO DE MIGRACAO: 2022-04-05 14:55:15' |
| `rms_med` | 3029 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 3029 (100%) | 'S' |
| `trib_pissaida` | 3029 (100%) | '99' |
| `trib_cofinssaida` | 3029 (100%) | '99' · '49' |
| `trib_genero` | 3029 (100%) | '84' · '73' · '59' |
| `preco_venda` | 3018 (100%) | 90.000 · 0.900 · 1.080 |
| `preco_compra` | 2905 (96%) | 0.130 · 0.150 · 0.120 |
| `valor_compra` | 2905 (96%) | 0.130 · 0.150 · 0.120 |
| `preco_custo` | 2905 (96%) | 0.200 · 0.240 · 0.300 |
| `margem_lucro` | 2850 (94%) | 350.000 · 400.000 · 309.090 |
| `codigo_barras` | 1400 (46%) | '7893537000130' · '7891960180016' · '7891960180054' |
| `estoque` | 241 (8%) | 4.000 · 1.000 · 40.000 |
| `referencia` | 164 (5%) | '789855413144' · 'PG' · '16' |
| `estoque_minimo` | 29 (1%) | 5.000 · 10.000 · 6.000 |
| `peso_bruto` | 12 (0%) | 0.650 · 4.050 · 3.000 |
| `descricao` | 3 (0%) | 'SACO C/ 12,5KG 26M' · 'SACO 12,5KG COM 43M' · 'SACO DE 25KG C/ 20M' |

_Sempre vazias:_ `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+35)_

### `cest` — 1.201 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1201 (100%) | 1 · 2 · 3 |
| `cest` | 1201 (100%) | '0000000' · '1000100' · '1000200' |
| `ncm` | 1201 (100%) | '00000000' · '2522' · '3816001' |
| `descricao` | 1199 (100%) | 'PADRAO' · 'Cal' · 'Argamassas' |

### `cliente` — 436 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 436 (100%) | 1 · 2 · 204 |
| `ie_indicador` | 436 (100%) | '9' · '1' |
| `nome` | 436 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MANOEL MARCHETTI INDUSTRIA E COMERCIO LTDA' |
| `ativo` | 436 (100%) | '1' |
| `tipo` | 436 (100%) | 'F' · 'J' |
| `id_pais` | 436 (100%) | 34 |
| `id_estado` | 436 (100%) | 22 · 11 · 24 |
| `id_cidade` | 436 (100%) | 51 · 2542 · 2559 |
| `id_estado2` | 436 (100%) | 22 · 11 · 24 |
| `id_cidade2` | 436 (100%) | 51 · 2542 · 2559 |
| `id_empresa` | 436 (100%) | 1 |
| `data_cadastro` | 436 (100%) | '2019-09-25' · '2014-01-02' · '2014-01-07' |
| `pode_aprazo` | 436 (100%) | 'S' |
| `pode_cartacobranca` | 436 (100%) | 'S' |
| `tabela_preco` | 436 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 436 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 436 (100%) | '(  )    -    ' |
| `endereco` | 434 (100%) | 'RUA 25 DE JULHO  1567' · 'SAO JOAQUIM 526 B' · 'RAUL SOARES  107' |
| `numero` | 434 (100%) | 'SN' · '243' · '386' |
| `cep` | 434 (100%) | '89140000' · '31035470' · '35860000' |
| `bairro` | 434 (100%) | 'CENTRO' · 'SAGRADA FAMILIA' · 'ZONA RURAL' |
| `obs` | 434 (100%) | 'CONTATO: \nFONE-1: 4733578180\nCEL: \nMIGRACAO EAGLE: 2022- · 'CONTATO: \nFONE-1: 0084838974\nCEL: \nMIGRACAO EAGLE: 2022- · 'CONTATO: \nFONE-1: 3138681855\nCEL: \nMIGRACAO EAGLE: 2022- |
| `avalista_cpf` | 431 (99%) | '   .   .   -  ' |
| `avalista_fone` | 431 (99%) | '(  )    -    ' |
| `cpf_cnpj` | 426 (98%) | '00000000000' · '84148436000546' · '38625927000190' |
| `rg` | 316 (72%) | 'MG12816087' · 'MG15221170' · 'MG14144685' |
| `nascimento_adi` | 298 (68%) | '1957-04-09' · '1982-08-16' · '1963-05-20' |
| `referencia` | 205 (47%) | 'SEM COMPLEMENTO' · '7 ANDAR - SALA 701' · '2 ANDAR' |
| `mae_adi` | 135 (31%) | 'ANA SOARES DE JESUS/SEBASTIAO NEVES' · 'RITA PEREIRA DA SILVA/RAIMUNDO TEIXEIRA' · 'ANTONIA MARIA DOS SANTOS/JAIR FIRMINO DOS  SAN' |
| `pai_adi` | 132 (30%) | 'ANA SOARES DE JESUS/SEBASTIAO NEVES' · 'RITA PEREIRA DA SILVA/RAIMUNDO TEIXEIRA' · 'ANTONIA MARIA DOS SANTOS/JAIR FIRMINO DOS  SAN' |
| `razao_social` | 98 (22%) | 'MANOEL MARCHETTI INDUSTRIA E COMERCIO LTDA' · 'MDGEO SERVICOS DE HIDROGEOLOGIA LTDA' · 'ARG LTDA' |
| `ie` | 66 (15%) | '5727405440260' · 'ISENTO' · '0628622410020' |
| `email_adi` | 22 (5%) | 'guanhaes@astecamg.com.br' · 'eustaquio.melato@milplan.com.br' · 'nfe@hidrodex.com.br' |
| `im` | 14 (3%) | '105650/001-5' · '00000000000' · '143120' |
| `sexo_adi` | 7 (2%) | ' ' |
| `estcivil_adi` | 7 (2%) | ' ' |

_Sempre vazias:_ `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `ajusteestoque` — 241 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 241 (100%) | 1 · 2 · 3 |
| `id_empresa` | 241 (100%) | 1 |
| `id_localestoque` | 241 (100%) | 1 |
| `id_produto` | 241 (100%) | 100012 · 100061 · 100063 |
| `id_usuario` | 241 (100%) | 1 |
| `estoque_desejado` | 241 (100%) | 4.000 · 1.000 · 40.000 |
| `diferenca` | 241 (100%) | 4.000 · 1.000 · 40.000 |
| `data_hora` | 241 (100%) | '2022-04-05 23:59:59' |
| `status` | 241 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 241 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 241 (100%) | 1 · 2 · 3 |
| `id_empresa` | 241 (100%) | 1 |
| `id_localestoque` | 241 (100%) | 1 |
| `id_controle` | 241 (100%) | 1 · 2 · 3 |
| `id_produto` | 241 (100%) | 100012 · 100061 · 100063 |
| `quantidade` | 241 (100%) | 4.000 · 1.000 · 40.000 |
| `data_hora` | 241 (100%) | '2022-04-05 23:59:59' |
| `operacao` | 241 (100%) | 'E' |
| `tipo` | 241 (100%) | 'AE' |
| `descricao_tipo` | 241 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 241 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 241 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 241 (100%) | 1 · 2 · 3 |
| `id_empresa` | 241 (100%) | 1 |
| `id_produto` | 241 (100%) | 100012 · 100061 · 100063 |
| `id_localestoque` | 241 (100%) | 1 |
| `quantidade` | 241 (100%) | 4.000 · 1.000 · 40.000 |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.000 · 12.000 · 3.000 |
| `ativo` | 37 (100%) | '1' |
| `nome` | 22 (59%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 35 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 35 (100%) | 1 · 2 · 3 |
| `id_empresa` | 35 (100%) | 1 |
| `id_estado` | 35 (100%) | 14 · 11 · 24 |
| `id_cidade` | 35 (100%) | 184 · 2630 · 2564 |
| `tipo` | 35 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 35 (100%) | 'Outros' |
| `nome` | 35 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'STAM METALURGICA S.A.' |
| `bairro` | 35 (100%) | 'SEM BAIRRO' · 'N.S.DE FATIMA' · 'TAPERA' |
| `fone` | 35 (100%) | '(  )    -    ' |
| `fax` | 35 (100%) | '(  )    -    ' |
| `ativo` | 35 (100%) | '1' |
| `razao_social` | 34 (97%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'LAFARGE BRASIL S.A COD CLIENTE 182955' |
| `cnpj_cpf` | 34 (97%) | '00.000.000/0000-00' · '61.403.127/0065-00' · '17.359.233/0001-88' |
| `endereco` | 33 (94%) | 'SEM ENDERECO' · 'RODOVIA MG-424 KM-31' · 'V MANOEL JACINTO COELHO JR' |
| `cep` | 33 (94%) | '39740000' · '35720000' · '32150245' |
| `obs` | 33 (94%) | 'CONTATO: \nFONE-1: 2225251000\nCEL: \nMIGRACAO EAGLE: 2022- · 'CONTATO: ALINE (08000318800)\nFONE-1: 0800031880\nCEL: \nMI · 'CONTATO: SOCORRO\nFONE-1: \nCEL: \nMIGRACAO EAGLE: 2022-04- |
| `numero` | 32 (91%) | 'SN' · '746' · '1857' |
| `ie` | 28 (80%) | '1860057420087' · '0010308270096' · '253719844' |
| `email_site` | 1 (3%) | 'martins@martins.com.br' |

_Sempre vazias:_ `id_planocontas`

### `grupotributacao` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 99 * 99' · '\|  CST 40  /  CFOP 5102  /  PIS e COFINS 99 * 99' |
| `uf` | 6 (100%) | 'PA' · 'MG' |
| `id_estado` | 6 (100%) | 14 · 11 |
| `id_ncm` | 6 (100%) | 1 |
| `id_cst` | 6 (100%) | 14 · 1 · 5 |
| `id_cfop` | 6 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 6 (100%) | 414 |
| `id_cfop_devolucao` | 6 (100%) | 23 |
| `id_cfop_transferencia` | 6 (100%) | 311 |
| `ncm` | 6 (100%) | '00000000' |
| `pis_saida` | 6 (100%) | '07' · '99' |
| `cofins_saida` | 6 (100%) | '07' · '99' · '49' |
| `ativo` | 6 (100%) | '1' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'GERAL' |
| `ativo` | 2 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `subcategoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'PADRAO' · 'GERAL' |
| `id_categoria` | 2 (100%) | 1 |
| `ativo` | 2 (100%) | 1 |

