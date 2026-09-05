# Gabarito — HLS Gestor

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `hlsgestor` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\HLS_GESTOR` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.445 |
| `cliente` | 698 |
| `produto` | 120 |
| `ajusteestoque` | 68 |
| `estoque` | 68 |
| `estoquesaldo` | 68 |
| `grupotributacao` | 6 |
| **TOTAL** | **11.473** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.445 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10445 (100%) | 1 · 2 · 3 |
| `codigo` | 10445 (100%) | '00000000' · '10051000' · '12092900' |
| `ativo` | 10445 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 18.000 · 12.000 · 1.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 14.340 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 15.450 · 17.370 |
| `descricao` | 10393 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `cliente` — 698 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 698 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 698 (100%) | '9' |
| `nome` | 698 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `tipo` | 698 (100%) | 'F' · 'J' |
| `id_pais` | 698 (100%) | 34 |
| `id_estado` | 698 (100%) | 22 · 10 · 19 |
| `id_cidade` | 698 (100%) | 51 · 641 · 636 |
| `id_estado2` | 698 (100%) | 22 · 10 · 19 |
| `id_cidade2` | 698 (100%) | 51 · 641 · 636 |
| `id_empresa` | 698 (100%) | 1 |
| `data_cadastro` | 698 (100%) | '2019-09-25' · '2019-04-24' · '2020-10-22' |
| `pode_aprazo` | 698 (100%) | 'S' |
| `pode_cartacobranca` | 698 (100%) | 'S' |
| `tabela_preco` | 698 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 698 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 698 (100%) | '(  )    -    ' |
| `avalista_cpf` | 698 (100%) | '   .   .   -  ' |
| `avalista_fone` | 698 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 696 (100%) | '00000000000' · '00427747309' · '40441288391' |
| `obs` | 696 (100%) | 'FONE-1: \nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIGRACAO GEST · 'FONE-1: (  )    -\nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIGR |
| `endereco` | 694 (99%) | 'BARREIRO' · 'POVMARAJA' · 'MARAJA' |
| `cep` | 694 (99%) | '65670000' · '65690000' · '65870000' |
| `bairro` | 694 (99%) | 'ZONA RURAL' · 'LAVANDERIA' · 'CENTRO' |
| `ativo` | 209 (30%) | '1' |
| `numero` | 207 (30%) | 'SN' · '1130' · '40' |
| `referencia` | 13 (2%) | 'BURITI DO MUNDO' · 'ZONA RURAL' · 'CHACARA BOI NA BRASA' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `datahora_alteracao` | 2 (0%) | '2022-04-20 10:31:31' |
| `razao_social` | 2 (0%) | 'IGREJA EVANGELICA ASSEMBLEIA DE DEUS' · 'PREFEITURA' |

_Sempre vazias:_ `ie`, `im`, `rg`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`
 _(+39)_

### `produto` — 120 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 120 (100%) | 100000 · 100001 · 100002 |
| `nome` | 120 (100%) | 'BOVITAN 500 ML' · 'ARAME LISO 1000MT' · 'GT-3000 LM-1 C/MOTOR MON 3,0HP IP44-110/220V-60HZ' |
| `id_grupotributacao` | 120 (100%) | 2 · 3 · 6 |
| `id_categoria` | 120 (100%) | 1 |
| `id_cfop` | 120 (100%) | 289 |
| `id_cst` | 120 (100%) | 1 · 6 |
| `id_ncm` | 120 (100%) | 11 · 29 · 50 |
| `id_cest` | 120 (100%) | 1 |
| `id_fabricante` | 120 (100%) | 1 |
| `id_fornecedor` | 120 (100%) | 1 |
| `id_unidade` | 120 (100%) | 1 · 16 |
| `id_subcategoria` | 120 (100%) | 1 |
| `id_empresa` | 120 (100%) | 1 |
| `pode_desconto` | 120 (100%) | 'S' |
| `pode_fracionado` | 120 (100%) | 'N' |
| `pode_balanca` | 120 (100%) | 'N' |
| `pode_lote` | 120 (100%) | 'N' |
| `pode_comissao` | 120 (100%) | 'S' |
| `pode_lerpeso` | 120 (100%) | 'N' |
| `pode_atualizarncm` | 120 (100%) | 'S' |
| `datahora_cadastro` | 120 (100%) | '2020-10-22 09:32:58' · '2020-10-23 09:32:58' · '2020-11-06 09:32:58' |
| `datahora_alteracao` | 120 (100%) | '2023-03-22 09:32:58' · '2023-03-22 09:41:05' |
| `preco_venda` | 120 (100%) | 100.000 · 395.000 · 1850.000 |
| `qtd_embalagem` | 120 (100%) | 1.000 |
| `tipo_produto` | 120 (100%) | 'PRODUTO' |
| `ativo` | 120 (100%) | '1' |
| `observacoes` | 120 (100%) | '\nPRODUTO DE MIGRACAO: 2023-03-22 09:36:47' |
| `rms_med` | 120 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 120 (100%) | 'S' |
| `trib_pissaida` | 120 (100%) | '07' · '04' · '06' |
| `trib_cofinssaida` | 120 (100%) | '07' · '04' · '06' |
| `trib_genero` | 120 (100%) | '30' · '72' · '84' |
| `preco_compra` | 112 (93%) | 1.000 · 285.000 · 15.300 |
| `valor_compra` | 112 (93%) | 1.000 · 285.000 · 15.300 |
| `preco_custo` | 112 (93%) | 1.000 · 285.000 · 15.300 |
| `margem_lucro` | 102 (85%) | 9900.000 · 184900.000 · 3400.000 |
| `estoque_minimo` | 95 (79%) | 1.000 · 50.000 · 500.000 |
| `codigo` | 92 (77%) | '4' · '14' · '31' |
| `estoque` | 68 (57%) | 20.000 · 1.000 · 200.000 |
| `codigo_barras` | 12 (10%) | '7770000000463' · '7893946102616' · '7893946519308' |
| `origem_produto` | 1 (1%) | '5' |
| `tipo_med` | 1 (1%) | ' ' |
| `linha_med` | 1 (1%) | ' ' |
| `portaria_med` | 1 (1%) | ' ' |
| `med_classeterapeutica` | 1 (1%) | ' ' |
| `med_unidademedida` | 1 (1%) | ' ' |
| `med_usoprolongado` | 1 (1%) | ' ' |
| `trib_ipisaida` | 1 (1%) | '  ' |

_Sempre vazias:_ `referencia`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`
 _(+25)_

### `ajusteestoque` — 68 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 68 (100%) | 1 · 2 · 3 |
| `id_empresa` | 68 (100%) | 1 |
| `id_localestoque` | 68 (100%) | 1 |
| `id_produto` | 68 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 68 (100%) | 1 |
| `estoque_desejado` | 68 (100%) | 20.000 · 1.000 · 200.000 |
| `diferenca` | 68 (100%) | 20.000 · 1.000 · 200.000 |
| `data_hora` | 68 (100%) | '2023-03-22 09:36:53' |
| `obs` | 68 (100%) | 'MIGRACAO' |
| `status` | 68 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 68 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 68 (100%) | 1 · 2 · 3 |
| `id_empresa` | 68 (100%) | 1 |
| `id_localestoque` | 68 (100%) | 1 |
| `id_controle` | 68 (100%) | 1 · 2 · 3 |
| `id_produto` | 68 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 68 (100%) | 20.000 · 1.000 · 200.000 |
| `data_hora` | 68 (100%) | '2023-03-22 09:36:53' |
| `operacao` | 68 (100%) | 'E' |
| `tipo` | 68 (100%) | 'AE' |
| `descricao_tipo` | 68 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 68 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 68 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 68 (100%) | 1 · 2 · 3 |
| `id_empresa` | 68 (100%) | 1 |
| `id_produto` | 68 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 68 (100%) | 1 |
| `quantidade` | 68 (100%) | 20.000 · 1.000 · 200.000 |
| `datahora_alteracao` | 68 (100%) | '2023-03-22 09:36:53' |

### `grupotributacao` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM |
| `uf` | 6 (100%) | 'PA' · 'MA' |
| `id_estado` | 6 (100%) | 14 · 10 |
| `id_ncm` | 6 (100%) | 1 |
| `id_cst` | 6 (100%) | 14 · 1 · 6 |
| `id_cfop` | 6 (100%) | 289 |
| `id_cfop_bonificacao` | 6 (100%) | 414 |
| `id_cfop_devolucao` | 6 (100%) | 23 |
| `id_cfop_transferencia` | 6 (100%) | 311 |
| `ncm` | 6 (100%) | '00000000' |
| `pis_saida` | 6 (100%) | '07' · '04' · '06' |
| `cofins_saida` | 6 (100%) | '07' · '04' · '06' |
| `ativo` | 6 (100%) | '1' |
| `genero` | 5 (83%) | '30' · '38' · '31' |
| `icms_observacao_fiscal` | 5 (83%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 1 (17%) | '5' |

_Sempre vazias:_ `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

