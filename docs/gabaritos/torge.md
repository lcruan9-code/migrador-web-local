# Gabarito — Torge

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `torge` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\TORGE` |
| Script de mapeamento | `1 - SCRIPT EXCEL.txt` |
| Script de mapeamento | `2 - SCRIPT EXCEL COM BANCO.txt` |
| Script de mapeamento | `3 - SCRIPT BANCO + EXCEL + PDF.txt` |
| Script de mapeamento | `3 - SCRIPT BANCO.txt` |
| Script de mapeamento | `4 - SCRIPT PDF WEB.txt` |
| Script de mapeamento | `5 - OBS.txt` |
| Script de mapeamento | `6 - CONSEGUI CONVERTER NO NOVO FullConverter.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 22.173 |
| `ncm` | 10.469 |
| `cest` | 1.246 |
| `ajusteestoque` | 561 |
| `estoquesaldo` | 561 |
| `estoque` | 561 |
| `unidade` | 48 |
| `cliente` | 24 |
| `grupotributacao` | 11 |
| **TOTAL** | **35.654** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 22.173 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22173 (100%) | 100000 · 100001 · 100002 |
| `nome` | 22173 (100%) | 'DIVERSOS' · 'PRODUTO DIVERSOS' · 'BANA' |
| `id_grupotributacao` | 22173 (100%) | 7 · 6 · 5 |
| `id_categoria` | 22173 (100%) | 1 |
| `id_cfop` | 22173 (100%) | 289 |
| `id_cst` | 22173 (100%) | 15 · 22 |
| `id_ncm` | 22173 (100%) | 3 · 1 · 131 |
| `id_cest` | 22173 (100%) | 1 · 28 · 14 |
| `id_fabricante` | 22173 (100%) | 1 |
| `id_fornecedor` | 22173 (100%) | 1 |
| `id_unidade` | 22173 (100%) | 1 · 9 · 38 |
| `id_subcategoria` | 22173 (100%) | 1 |
| `id_empresa` | 22173 (100%) | 1 |
| `pode_desconto` | 22173 (100%) | 'S' |
| `pode_fracionado` | 22173 (100%) | 'N' · 'S' |
| `pode_balanca` | 22173 (100%) | 'N' · 'S' |
| `pode_lote` | 22173 (100%) | 'N' |
| `pode_comissao` | 22173 (100%) | 'S' |
| `pode_lerpeso` | 22173 (100%) | 'N' |
| `pode_atualizarncm` | 22173 (100%) | 'S' |
| `datahora_cadastro` | 22173 (100%) | '2024-01-17 08:32:10' |
| `datahora_alteracao` | 22173 (100%) | '2024-01-17 08:32:12' |
| `qtd_embalagem` | 22173 (100%) | 1.000 |
| `tipo_produto` | 22173 (100%) | 'PRODUTO' |
| `observacoes` | 22173 (100%) | '\nPRODUTO DE MIGRACAO: 2024-01-17 08:34:45' |
| `rms_med` | 22173 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 22173 (100%) | 'S' |
| `trib_pissaida` | 22173 (100%) | '99' · '09' · '07' |
| `trib_cofinssaida` | 22173 (100%) | '09' · '00' · '07' |
| `trib_genero` | 22173 (100%) | '02' · '20' · '19' |
| `trib_icmsaliqsaida` | 22146 (100%) | 20.000 · 3.208 · 18.000 |
| `codigo` | 22098 (100%) | '1' · '5' · '6' |
| `ativo` | 19743 (89%) | '1' |
| `codigo_barras` | 18611 (84%) | '7898304256499' · '7896276020018' · '7897066792016' |
| `preco_venda` | 9081 (41%) | 1.000 · 0.250 · 1.442 |
| `referencia` | 3383 (15%) | '2007000' · '2007300' · '2007400' |
| `estoque` | 561 (3%) | 3.000 · 5.000 · 13.000 |
| `preco_venda2` | 17 (0%) | 5.890 · 3.670 · 3.830 |
| `origem_produto` | 1 (0%) | 'n' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `preco_compra`, `valor_compra`, `preco_custo`, `custo_medio`, `margem_ideal`, `margem_lucro`, `desconto_max`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`
 _(+43)_

### `ncm` — 10.469 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10469 (100%) | 1 · 2 · 3 |
| `codigo` | 10469 (100%) | '00000000' · '01051110' · '02013000' |
| `ativo` | 10469 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 20.000 · 7.000 · 29.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 15.060 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 15.450 · 19.930 |
| `descricao` | 10050 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.246 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1246 (100%) | 1 · 2 · 3 |
| `cest` | 1246 (100%) | '0000000' · '0200400' · '0800800' |
| `ncm` | 1246 (100%) | '00000000' · '220720' · '8203' |
| `descricao` | 1246 (100%) | 'PADRAO' · 'Cachaaa e aguardentes' · 'Limas, grosas, alicates (mesmo cortantes), tenazes, pinaas, |

### `ajusteestoque` — 561 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 561 (100%) | 1 · 2 · 3 |
| `id_empresa` | 561 (100%) | 1 |
| `id_localestoque` | 561 (100%) | 1 |
| `id_produto` | 561 (100%) | 100870 · 100924 · 101505 |
| `id_usuario` | 561 (100%) | 1 |
| `estoque_desejado` | 561 (100%) | 3.000 · 5.000 · 13.000 |
| `diferenca` | 561 (100%) | 3.000 · 5.000 · 13.000 |
| `data_hora` | 561 (100%) | '2024-01-17 08:34:52' |
| `obs` | 561 (100%) | 'MIGRACAO' |
| `status` | 561 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 561 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 561 (100%) | 1 · 2 · 3 |
| `id_empresa` | 561 (100%) | 1 |
| `id_produto` | 561 (100%) | 100870 · 100924 · 101505 |
| `id_localestoque` | 561 (100%) | 1 |
| `quantidade` | 561 (100%) | 3.000 · 5.000 · 13.000 |
| `datahora_alteracao` | 561 (100%) | '2024-01-17 08:34:52' |

### `estoque` — 561 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 561 (100%) | 1 · 2 · 3 |
| `id_empresa` | 561 (100%) | 1 |
| `id_localestoque` | 561 (100%) | 1 |
| `id_controle` | 561 (100%) | 1 · 2 · 3 |
| `id_produto` | 561 (100%) | 100870 · 100924 · 101505 |
| `quantidade` | 561 (100%) | 3.000 · 5.000 · 13.000 |
| `data_hora` | 561 (100%) | '2024-01-17 08:34:52' |
| `operacao` | 561 (100%) | 'E' |
| `tipo` | 561 (100%) | 'AE' |
| `descricao_tipo` | 561 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 561 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `unidade` — 48 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 48 (100%) | 1 · 2 · 3 |
| `descricao` | 48 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 48 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 48 (100%) | '2024-01-11 16:18:27' · '2024-01-16 18:02:34' |
| `ativo` | 48 (100%) | '1' |
| `nome` | 21 (44%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 24 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 24 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 24 (100%) | '9' · '1' |
| `nome` | 24 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR' |
| `numero` | 24 (100%) | 'SN' · '20' · '2' |
| `tipo` | 24 (100%) | 'F' · 'E' · 'J' |
| `id_pais` | 24 (100%) | 34 · 78 |
| `id_estado` | 24 (100%) | 22 · 28 · 20 |
| `id_cidade` | 24 (100%) | 51 · 5565 · 1230 |
| `id_estado2` | 24 (100%) | 22 · 28 · 20 |
| `id_cidade2` | 24 (100%) | 51 · 5565 · 1230 |
| `id_empresa` | 24 (100%) | 1 |
| `data_cadastro` | 24 (100%) | '2019-09-25' · '2024-01-17' |
| `pode_aprazo` | 24 (100%) | 'S' |
| `pode_cartacobranca` | 24 (100%) | 'S' |
| `tabela_preco` | 24 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 24 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 24 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 23 (96%) | '00000000000' · '12595528459' · '11111111111' |
| `avalista_cpf` | 22 (92%) | '   .   .   -  ' |
| `avalista_fone` | 22 (92%) | '(  )    -    ' |
| `obs` | 22 (92%) | 'CONTATO: \nFONE: \nCEL: \nMIGRACAO: 2024-01-17' · 'CONTATO: 84981\nFONE: \nCEL: 84981428079\nMIGRACAO: 2024-01 · 'CONTATO: \nFONE: \nCEL: 84981760929\nMIGRACAO: 2024-01-17' |
| `ativo` | 20 (83%) | '1' |
| `cep` | 15 (62%) | '59170000' · '5917' |
| `endereco` | 6 (25%) | 'RUA RUA ANTONIO TORQUATO' · 'AREZ' · 'R CAMPO SANTO' |
| `sexo_adi` | 4 (17%) | ' ' |
| `estcivil_adi` | 4 (17%) | ' ' |
| `datahora_alteracao` | 4 (17%) | '2024-01-11 16:18:27' · '2024-01-17 08:49:30' · '2024-01-17 08:49:25' |
| `razao_social` | 4 (17%) | 'CONSUMIDOR' · 'JOAO FELIPE FERNANDES DO NASCIMENTO 12595528459' · 'BOM PRECO COMERCIO LTDA' |
| `bairro` | 4 (17%) | 'CENTRO' · 'ZONA RURAL' |
| `email_adi` | 3 (12%) | 'jf7servicos@gmail.com' · 'cavalcanteoliveiracontabil@gmail.com' · 'elianepalhano62@gmail.com' |
| `ie` | 2 (8%) | '2055' · '206347774' |
| `referencia` | 2 (8%) | 'CONJ' · 'SN' |
| `rg` | 1 (4%) | '59170000' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+37)_

### `grupotributacao` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `nome` | 11 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 11 (100%) | 'PA' · 'RN' |
| `id_estado` | 11 (100%) | 14 · 20 |
| `id_ncm` | 11 (100%) | 1 |
| `id_cst` | 11 (100%) | 14 · 15 · 22 |
| `id_cfop` | 11 (100%) | 289 |
| `id_cfop_bonificacao` | 11 (100%) | 414 |
| `id_cfop_devolucao` | 11 (100%) | 23 |
| `id_cfop_transferencia` | 11 (100%) | 311 |
| `ncm` | 11 (100%) | '00000000' |
| `pis_saida` | 11 (100%) | '07' · '09' · '99' |
| `cofins_saida` | 11 (100%) | '07' · '00' · '09' |
| `datahora_alteracao` | 11 (100%) | '2024-01-11 16:18:27' · '2024-01-17 08:48:27' |
| `ativo` | 11 (100%) | '1' |
| `genero` | 10 (91%) | '00' · 'nu' · '10' |
| `icms_observacao_fiscal` | 10 (91%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_saida_aliquota` | 7 (64%) | 20.000 · 18.000 · 2.887 |
| `ipi_cst` | 1 (9%) | '53' |
| `ipi_codigo_enquadramento` | 1 (9%) | '999' |
| `origem` | 1 (9%) | 'n' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

