# Gabarito — Gestor Firebird

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `gestorfirebird` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GESTOR_FIREBIRD` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 18.639 |
| `ncm` | 10.466 |
| `cest` | 1.207 |
| `cliente` | 47 |
| `fabricante` | 44 |
| `unidade` | 36 |
| `cst` | 23 |
| `grupotributacao` | 4 |
| **TOTAL** | **30.466** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 18.639 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 18639 (100%) | 100000 · 100001 · 100002 |
| `nome` | 18639 (100%) | 'ALCA P/ BOLSA MEIA LUA ACRILICO 16' · 'ALICATES MINIATURA C/MOLA MP-3' · 'BARROCO MAXCOLOR C/ BRILHO 6 CIRCULO 1289 216M' |
| `id_grupotributacao` | 18639 (100%) | 4 · 2 · 3 |
| `id_categoria` | 18639 (100%) | 1 |
| `id_cfop` | 18639 (100%) | 289 |
| `id_cst` | 18639 (100%) | 15 · 14 |
| `id_ncm` | 18639 (100%) | 79 · 75 · 33 |
| `id_cest` | 18639 (100%) | 1 · 5 · 23 |
| `id_fabricante` | 18639 (100%) | 1 · 40 · 29 |
| `id_fornecedor` | 18639 (100%) | 1 |
| `id_unidade` | 18639 (100%) | 1 · 16 |
| `id_subcategoria` | 18639 (100%) | 1 |
| `id_empresa` | 18639 (100%) | 1 |
| `pode_desconto` | 18639 (100%) | 'S' |
| `pode_fracionado` | 18639 (100%) | 'N' · 'S' |
| `pode_balanca` | 18639 (100%) | 'N' · 'S' |
| `pode_lote` | 18639 (100%) | 'N' |
| `pode_comissao` | 18639 (100%) | 'S' |
| `pode_lerpeso` | 18639 (100%) | 'N' |
| `pode_atualizarncm` | 18639 (100%) | 'S' |
| `datahora_cadastro` | 18639 (100%) | '2022-04-26 16:30:03' · '2024-04-30 16:30:03' · '2023-02-14 16:30:03' |
| `datahora_alteracao` | 18639 (100%) | '2024-05-23 16:30:03' |
| `preco_venda` | 18639 (100%) | 18.000 · 12.500 · 15.900 |
| `qtd_embalagem` | 18639 (100%) | 1.000 |
| `tipo_produto` | 18639 (100%) | 'PRODUTO' |
| `ativo` | 18639 (100%) | '1' |
| `observacoes` | 18639 (100%) | '\nPRODUTO DE MIGRACAO: 2024-05-23 16:34:31' |
| `rms_med` | 18639 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 18639 (100%) | 'S' |
| `trib_pissaida` | 18639 (100%) | '07' · '01' |
| `trib_cofinssaida` | 18639 (100%) | '07' · '01' |
| `trib_genero` | 18632 (100%) | '90' · '82' · '52' |
| `codigo_barras` | 15920 (85%) | '7891113478441' · '7891113478465' · '7891113478502' |
| `codigo` | 3854 (21%) | '2010' · '565' · '1727' |
| `estoque` | 1967 (11%) | 4936.500 · 14.100 · 12.200 |
| `estoque_minimo` | 1167 (6%) | 1.000 · 6.000 · 10.000 |
| `referencia` | 50 (0%) | '7899901228310' · '52051390' · '7898265744441' |
| `preco_compra` | 15 (0%) | 5.000 · 14.740 · 6.550 |
| `valor_compra` | 15 (0%) | 5.000 · 14.740 · 6.550 |
| `preco_custo` | 15 (0%) | 5.000 · 14.740 · 6.550 |
| `margem_lucro` | 14 (0%) | 107.200 · 144.230 · 67.940 |
| `preco_venda2` | 1 (0%) | 5.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`
 _(+40)_

### `ncm` — 10.466 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10466 (100%) | 1 · 2 · 3 |
| `codigo` | 10466 (100%) | '00000000' · '27101932' · '32041100' |
| `ativo` | 10466 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 19.000 · 7.000 · 21.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 16.500 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 17.460 · 19.830 |
| `descricao` | 10379 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '02' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.207 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1207 (100%) | 1 · 2 · 3 |
| `cest` | 1207 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1207 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1200 (99%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `cliente` — 47 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 47 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 47 (100%) | '9' · '1' |
| `nome` | 47 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `ativo` | 47 (100%) | '1' |
| `tipo` | 47 (100%) | 'F' · 'J' |
| `id_pais` | 47 (100%) | 34 |
| `id_estado` | 47 (100%) | 22 · 14 · 26 |
| `id_cidade` | 47 (100%) | 51 · 189 · 184 |
| `id_estado2` | 47 (100%) | 22 · 14 · 26 |
| `id_cidade2` | 47 (100%) | 51 · 189 · 184 |
| `id_empresa` | 47 (100%) | 1 |
| `data_cadastro` | 47 (100%) | '2019-09-25' · '2019-04-24' · '2022-05-05' |
| `datahora_alteracao` | 47 (100%) | '2024-01-11 16:18:27' · '2024-05-23 16:32:03' · '2024-05-23 16:47:54' |
| `pode_aprazo` | 47 (100%) | 'S' |
| `pode_cartacobranca` | 47 (100%) | 'S' |
| `tabela_preco` | 47 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 47 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 47 (100%) | '(  )    -    ' · '(  )     -    ' |
| `numero` | 46 (98%) | 'SN' · 'S N' · '2751' |
| `cpf_cnpj` | 45 (96%) | '00000000000' · '11831785000241' · '04309367000142' |
| `obs` | 45 (96%) | 'FONE-1: \nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIGRACAO GEST · 'FONE-1: 9193542771\nFONE-2: \nCELULAR-1: \nCELULAR-2: \nMIG |
| `numero_cartao` | 45 (96%) | '1' · '2' · '4' |
| `avalista_cpf` | 44 (94%) | '   .   .   -  ' |
| `avalista_fone` | 44 (94%) | '(  )    -    ' |
| `endereco` | 43 (91%) | 'ROD PA 242' · 'TRAVESSA DOUTOR MORAES' · 'RUA CONEGO LEITAO' |
| `cep` | 43 (91%) | '68745000' · '66035080' · '68743020' |
| `bairro` | 43 (91%) | 'ZONA RURAL' · 'NAZARE' · 'ESTRELA' |
| `razao_social` | 34 (72%) | 'MERCURIO ALIMENTOS S/A' · 'SERVICO NACIONAL DE APRENDIZAGEM RURAL SENAR AR PA' · 'SAGRADO REDE DE EDUCACAO' |
| `ie` | 28 (60%) | '153414863' · 'ISENTO' · '156309793' |
| `referencia` | 12 (26%) | 'CONJUNTO ROUXINOL' · 'EMPRESA' · 'COND; TV ORIENTAL QC3 LT21' |
| `email_adi` | 10 (21%) | 'vasconceloscontabil@yahoo.com' · 'financeiro@colegiosagradocastanhal.com.br' · 'dohler@dohler.com.br' |
| `sexo_adi` | 5 (11%) | ' ' |
| `estcivil_adi` | 5 (11%) | ' ' |
| `rg` | 3 (6%) | '2456862' · '0000000000000' · 'ISENTO' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+36)_

### `fabricante` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `nome` | 44 (100%) | 'PADRAO' · 'NYBC' · 'CIRCULO' |
| `datahora_alteracao` | 44 (100%) | '2024-01-11 16:18:27' · '2024-05-23 16:24:08' |
| `ativo` | 44 (100%) | '1' |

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

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE |
| `uf` | 4 (100%) | 'PA' |
| `id_estado` | 4 (100%) | 14 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 15 |
| `id_cfop` | 4 (100%) | 289 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '01' |
| `cofins_saida` | 4 (100%) | '07' · '01' |
| `datahora_alteracao` | 4 (100%) | '2024-01-11 16:18:27' · '2024-05-23 16:39:05' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '52' · '48' · '90' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (25%) | '53' |
| `ipi_codigo_enquadramento` | 1 (25%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

