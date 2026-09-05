# Gabarito — Overcom

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `overcom` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\OVERCOM` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 14.897 |
| `ncm` | 10.477 |
| `cest` | 1.264 |
| `unidade` | 36 |
| `cliente` | 10 |
| `grupotributacao` | 5 |
| **TOTAL** | **26.689** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 14.897 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14897 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 14897 (100%) | '1' · '2' · '3' |
| `nome` | 14897 (100%) | 'ABACAXI' · 'ABOBORA MORANGA' · 'ABOBRINHA BANDEJA' |
| `id_grupotributacao` | 14897 (100%) | 2 · 4 · 3 |
| `id_categoria` | 14897 (100%) | 1 |
| `id_cfop` | 14897 (100%) | 289 · 355 |
| `id_cst` | 14897 (100%) | 14 · 21 · 20 |
| `id_ncm` | 14897 (100%) | 39 · 29 · 538 |
| `id_cest` | 14897 (100%) | 1 · 2 · 3 |
| `id_fabricante` | 14897 (100%) | 1 |
| `id_fornecedor` | 14897 (100%) | 1 |
| `id_unidade` | 14897 (100%) | 1 · 9 |
| `id_subcategoria` | 14897 (100%) | 1 |
| `id_empresa` | 14897 (100%) | 1 |
| `pode_desconto` | 14897 (100%) | 'S' |
| `pode_fracionado` | 14897 (100%) | 'N' · 'S' |
| `pode_balanca` | 14897 (100%) | 'N' |
| `pode_lote` | 14897 (100%) | 'N' |
| `pode_comissao` | 14897 (100%) | 'S' |
| `pode_lerpeso` | 14897 (100%) | 'N' |
| `pode_atualizarncm` | 14897 (100%) | 'S' |
| `datahora_cadastro` | 14897 (100%) | '2023-05-12 17:46:04' · '2023-05-12 17:46:05' · '2023-05-12 17:46:06' |
| `datahora_alteracao` | 14897 (100%) | '2023-09-05 12:50:29' · '2023-09-05 12:54:29' · '2023-09-05 12:53:03' |
| `preco_venda` | 14897 (100%) | 4.990 · 1.600 · 2.500 |
| `qtd_embalagem` | 14897 (100%) | 1.000 |
| `tipo_produto` | 14897 (100%) | 'PRODUTO' |
| `ativo` | 14897 (100%) | '1' |
| `observacoes` | 14897 (100%) | '\nPRODUTO DE MIGRACAO: 2023-09-05 12:51:40' |
| `rms_med` | 14897 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 14897 (100%) | 'S' |
| `trib_pissaida` | 14897 (100%) | '07' |
| `trib_cofinssaida` | 14897 (100%) | '07' |
| `trib_genero` | 14897 (100%) | '08' · '07' · '84' |
| `preco_compra` | 14892 (100%) | 2.495 · 0.800 · 1.250 |
| `valor_compra` | 14892 (100%) | 2.495 · 0.800 · 1.250 |
| `preco_custo` | 14892 (100%) | 2.495 · 0.800 · 1.250 |
| `margem_lucro` | 14891 (100%) | 100.000 · 254.190 · 283.850 |
| `referencia` | 12895 (87%) | '016801' · '013856' · '015182' |
| `codigo_barras` | 10379 (70%) | '73746000' · '73736200' · '7899655026298' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`
 _(+33)_

### `ncm` — 10.477 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10477 (100%) | 1 · 2 · 3 |
| `codigo` | 10477 (100%) | '00000000' · '02032200' · '02042100' |
| `ativo` | 10477 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 18.000 · 12.000 · 7.000 |
| `vigenciainicio` | 10458 (100%) | '2023-05-20' |
| `vigenciafim` | 10458 (100%) | '2023-06-30' |
| `chave` | 10458 (100%) | 'FADD79' |
| `versao` | 10458 (100%) | '23.1.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.650 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 20.640 · 22.500 |
| `descricao` | 9812 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.264 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1264 (100%) | 1 · 2 · 3 |
| `cest` | 1264 (100%) | '0000000' · '0302100' · '1709700' |
| `ncm` | 1264 (100%) | '00000000' · '22030000' · '0902' |
| `descricao` | 1264 (100%) | 'PADRAO' · 'Cerveja' · 'Cha, mesmo aromatizado' |

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2023-07-06 09:38:33' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 10 (100%) | '9' |
| `nome` | 10 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR PADRAO' |
| `ativo` | 10 (100%) | '1' |
| `tipo` | 10 (100%) | 'F' · 'J' |
| `id_pais` | 10 (100%) | 34 · 24 |
| `id_estado` | 10 (100%) | 22 · 11 |
| `id_cidade` | 10 (100%) | 51 · 2542 · 2353 |
| `id_estado2` | 10 (100%) | 22 · 11 |
| `id_cidade2` | 10 (100%) | 51 · 2542 · 2353 |
| `id_empresa` | 10 (100%) | 1 |
| `data_cadastro` | 10 (100%) | '2019-09-25' · '2023-09-05' · '2023-05-24' |
| `pode_aprazo` | 10 (100%) | 'S' |
| `pode_cartacobranca` | 10 (100%) | 'S' |
| `tabela_preco` | 10 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 10 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 10 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 8 (80%) | '00000000000' · '41090173000125' · '31813315000181' |
| `obs` | 8 (80%) | 'Fone: \nFax: \nCEl: \nMigracao: 2023-09-05' · 'Fone: (31) 8426-5544\nFax: \nCEl: \nMigracao: 2023-09-05' · 'Fone: (31) 3868-2093\nFax: \nCEl: \nMigracao: 2023-09-05' |
| `numero_cartao` | 8 (80%) | '1' · '2' · '3' |
| `avalista_cpf` | 7 (70%) | '   .   .   -  ' |
| `avalista_fone` | 7 (70%) | '(  )    -    ' |
| `razao_social` | 6 (60%) | 'ASSOCIACAO CULTURAL MARIA TIANA' · 'ASSOCIACAO DE ASSISTENCIA SOCIAL TANIA LAZZARINI' · 'HOTEL EXPRESS CONCEICAO LTDA' |
| `endereco` | 6 (60%) | 'R DR. NEPHTALI BRANDAO' · 'R DANIEL DE CARVALHO' · 'ROD ANTIGA MG-10' |
| `numero` | 6 (60%) | '48' · '379' · '1011' |
| `cep` | 6 (60%) | '35860000' · '39100000' |
| `bairro` | 6 (60%) | 'MARANHAO' · 'CENTRO' · 'BELA VISTA' |
| `sexo_adi` | 5 (50%) | ' ' |
| `estcivil_adi` | 5 (50%) | ' ' |
| `datahora_alteracao` | 5 (50%) | '2023-07-06 09:38:33' · '2023-09-05 12:54:19' · '2023-09-05 12:54:15' |
| `email_adi` | 4 (40%) | 'adriellecmd@hotmail.com' · 'fathosltda@yahoo.com.br' · 'gerencia@atishotel.com.br' |
| `ie` | 2 (20%) | '0020157440044' · '1759652110056' |

_Sempre vazias:_ `im`, `rg`, `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`
 _(+37)_

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 400  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 5 (100%) | 'PA' · 'MG' |
| `id_estado` | 5 (100%) | 14 · 11 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 20 · 21 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' |
| `cofins_saida` | 5 (100%) | '07' |
| `datahora_alteracao` | 5 (100%) | '2023-07-06 09:38:33' · '2023-09-05 12:52:35' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '08' · '49' · '82' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (20%) | '53' |
| `ipi_codigo_enquadramento` | 1 (20%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

