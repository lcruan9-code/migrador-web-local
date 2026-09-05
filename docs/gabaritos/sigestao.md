# Gabarito — Sigestao

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sigestao` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SIGESTAO` |
| Script de mapeamento | `2 - SCRIPT (PRECISA DE AJUSTES).txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.035 |
| `produto` | 3.349 |
| `ajusteestoque` | 1.761 |
| `estoquesaldo` | 1.761 |
| `estoque` | 1.761 |
| `cest` | 1.266 |
| `cliente` | 239 |
| `fornecedor` | 142 |
| `unidade` | 66 |
| `categoria` | 50 |
| `cst` | 23 |
| `grupotributacao` | 8 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **20.463** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.035 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10035 (100%) | 1 · 2 · 3 |
| `codigo` | 10035 (100%) | '00000000' · '01012900' · '01022190' |
| `aliquota_nacional` | 10035 (100%) | 7.8500 · 13.4500 · 16.5500 |
| `aliquota_internacional` | 10035 (100%) | 9.8500 · 16.4100 · 15.4500 |
| `aliquota_estadual` | 10035 (100%) | 17.0000 · 23.0000 · 12.0000 |
| `aliquota_municipal` | 10035 (100%) | 0.0000 |
| `ativo` | 10035 (100%) | '1' |
| `vigenciainicio` | 10018 (100%) | '2025-01-20' |
| `vigenciafim` | 10018 (100%) | '2025-02-28' |
| `chave` | 10018 (100%) | '8524C6' |
| `versao` | 10018 (100%) | '25.1.B' |
| `descricao` | 9749 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'ASININOS' |
| `ex` | 414 (4%) | '01' · '11' · '03' |

### `produto` — 3.349 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3349 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3349 (100%) | '1' · '2' · '3' |
| `id_grupotributacao` | 3349 (100%) | 4 · 3 · 7 |
| `id_categoria` | 3349 (100%) | 1 |
| `id_cfop` | 3349 (100%) | 289 · 355 |
| `id_cst` | 3349 (100%) | 15 · 22 · 14 |
| `id_ncm` | 3349 (100%) | 185 · 275 · 81 |
| `id_cest` | 3349 (100%) | 1 |
| `id_fabricante` | 3349 (100%) | 1 |
| `id_fornecedor` | 3349 (100%) | 26 · 1 · 96 |
| `id_unidade` | 3349 (100%) | 1 · 65 · 9 |
| `id_subcategoria` | 3349 (100%) | 1 |
| `id_empresa` | 3349 (100%) | 1 |
| `pode_desconto` | 3349 (100%) | 'S' |
| `pode_fracionado` | 3349 (100%) | 'N' · 'S' |
| `pode_balanca` | 3349 (100%) | 'N' · 'S' |
| `pode_lote` | 3349 (100%) | 'N' |
| `pode_comissao` | 3349 (100%) | 'S' |
| `pode_lerpeso` | 3349 (100%) | 'N' |
| `pode_atualizarncm` | 3349 (100%) | 'S' |
| `datahora_cadastro` | 3349 (100%) | '2025-02-21 08:46:48' |
| `datahora_alteracao` | 3349 (100%) | '2025-02-21 08:46:49' |
| `preco_compra` | 3349 (100%) | 47.1100 · 26.1600 · 15.9200 |
| `valor_compra` | 3349 (100%) | 47.1100 · 26.1600 · 15.9200 |
| `preco_custo` | 3349 (100%) | 47.1100 · 26.1600 · 15.9200 |
| `custo_medio` | 3349 (100%) | 0.0000 |
| `preco_venda` | 3349 (100%) | 70.5000 · 44.2100 · 24.0000 |
| `margem_ideal` | 3349 (100%) | 0.0000 |
| `margem_lucro` | 3349 (100%) | 49.6500 · 69.0000 · 50.7500 |
| `desconto_max` | 3349 (100%) | 0.0000 |
| `preco_venda2` | 3349 (100%) | 0.0000 |
| `margem_lucro2` | 3349 (100%) | 0.0000 |
| `qtd_minimapv2` | 3349 (100%) | 0.0000 |
| `desconto_max2` | 3349 (100%) | 0.0000 |
| `preco_venda3` | 3349 (100%) | 0.0000 |
| `margem_lucro3` | 3349 (100%) | 0.0000 |
| `qtd_minimapv3` | 3349 (100%) | 0.0000 |
| `desconto_max3` | 3349 (100%) | 0.0000 |
| `preco_venda4` | 3349 (100%) | 0.0000 |
| `margem_lucro4` | 3349 (100%) | 0.0000 |
| `qtd_minimapv4` | 3349 (100%) | 0.0000 |
| `desconto_max4` | 3349 (100%) | 0.0000 |
| `preco_antigo` | 3349 (100%) | 0.0000 |
| `valor_frete` | 3349 (100%) | 0.0000 |
| `ipi` | 3349 (100%) | 0.0000 |
| `preco_promocao` | 3349 (100%) | 0.0000 |
| `comissao` | 3349 (100%) | 0.0000 |
| `comissao_valor` | 3349 (100%) | 0.0000 |
| `fidelidade_pontos` | 3349 (100%) | 0.0000 |
| `estoque` | 3349 (100%) | 4.0000 · 0.0000 · 1.0000 |
| `estoque_minimo` | 3349 (100%) | 0.0000 |
| `estoque_max` | 3349 (100%) | 0.0000 |
| `estoque_tara` | 3349 (100%) | 0.0000 |
| `qtd_embalagem` | 3349 (100%) | 1.0000 |
| `peso_bruto` | 3349 (100%) | 0.0000 |
| `peso_liquido` | 3349 (100%) | 0.0000 |
| `tipo_produto` | 3349 (100%) | 'PRODUTO' |
| `ativo` | 3349 (100%) | '1' |
| `observacoes` | 3349 (100%) | '\nPRODUTO DE MIGRACAO: 2025-02-21 08:47:14' |
| `rms_med` | 3349 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 3349 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 3349 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 3349 (100%) | 0.0000 |
| `comb_valorpartida` | 3349 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 3349 (100%) | 0.0000 |
| `med_podeatualizar` | 3349 (100%) | 'S' |
| `med_precovendafpop` | 3349 (100%) | 0.0000 |
| `med_margemfpop` | 3349 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 3349 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 3349 (100%) | 0.0000 |
| `med_apresentacaofpop` | 3349 (100%) | 0.0000 |
| `trib_issaliqsaida` | 3349 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 3349 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 3349 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 3349 (100%) | 0.0000 |
| `trib_ipisaida` | 3349 (100%) | '53' · '99' |
| `trib_ipialiqsaida` | 3349 (100%) | 0.0000 · 10.0000 · 5.0000 |
| `trib_pissaida` | 3349 (100%) | '08' · '07' · '49' |
| `trib_pisaliqsaida` | 3349 (100%) | 0.0000 |
| `trib_cofinssaida` | 3349 (100%) | '08' · '07' · '49' |
| `trib_cofinsaliqsaida` | 3349 (100%) | 0.0000 |
| `trib_genero` | 3349 (100%) | '82' · '94' · '44' |
| `nome` | 3348 (100%) | 'CHAVE COMB ACO CARB 30MM TRAMONTINA' · 'EXPOSITOR CADEADOS MEDIO STAM' · 'CABO MAD PICARETA MOMFORT' |
| `codigo_barras` | 1155 (34%) | '7891114093209' · '4898791001018' · '7897937430894' |
| `referencia` | 9 (0%) | '7897601301631' · '17893946578050' · '17893946578067' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 1.761 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1761 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1761 (100%) | 1 |
| `id_localestoque` | 1761 (100%) | 1 |
| `id_produto` | 1761 (100%) | 100000 · 100003 · 100015 |
| `id_usuario` | 1761 (100%) | 1 |
| `estoque_desejado` | 1761 (100%) | 4.0000 · 1.0000 · 5.0000 |
| `estoque_antigo` | 1761 (100%) | 0.0000 |
| `diferenca` | 1761 (100%) | 4.0000 · 1.0000 · 5.0000 |
| `data_hora` | 1761 (100%) | '2025-02-21 08:47:21' |
| `obs` | 1761 (100%) | 'MIGRACAO' |
| `status` | 1761 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.761 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1761 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1761 (100%) | 1 |
| `id_produto` | 1761 (100%) | 100000 · 100003 · 100015 |
| `id_localestoque` | 1761 (100%) | 1 |
| `quantidade` | 1761 (100%) | 4.0000 · 1.0000 · 5.0000 |
| `datahora_alteracao` | 1761 (100%) | '2025-02-21 08:47:21' |

### `estoque` — 1.761 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1761 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1761 (100%) | 1 |
| `id_localestoque` | 1761 (100%) | 1 |
| `id_controle` | 1761 (100%) | 1 · 2 · 3 |
| `id_produto` | 1761 (100%) | 100000 · 100003 · 100015 |
| `quantidade` | 1761 (100%) | 4.0000 · 1.0000 · 5.0000 |
| `data_hora` | 1761 (100%) | '2025-02-21 08:47:21' |
| `operacao` | 1761 (100%) | 'E' |
| `tipo` | 1761 (100%) | 'AE' |
| `descricao_tipo` | 1761 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1761 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1266 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `cliente` — 239 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 239 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 239 (100%) | '9' · '1' |
| `nome` | 239 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 239 (100%) | 'SN' · 'S N' · '165' |
| `limite_credito` | 239 (100%) | 0.0000 |
| `ativo` | 239 (100%) | '1' |
| `tipo` | 239 (100%) | 'F' · 'E' · 'J' |
| `id_pais` | 239 (100%) | 34 · 78 |
| `id_estado` | 239 (100%) | 22 · 16 · 6 |
| `id_cidade` | 239 (100%) | 51 · 1464 · 957 |
| `id_estado2` | 239 (100%) | 22 · 16 · 6 |
| `id_cidade2` | 239 (100%) | 51 · 1464 · 957 |
| `id_empresa` | 239 (100%) | 1 |
| `renda_emp` | 239 (100%) | 0.0000 |
| `renda_conj` | 239 (100%) | 0.0000 |
| `data_cadastro` | 239 (100%) | '2019-09-25' · '2025-02-21' |
| `datahora_alteracao` | 239 (100%) | '2024-12-09 15:45:21' · '2025-02-21 08:46:38' |
| `poupanca` | 239 (100%) | 0.0000 |
| `pode_aprazo` | 239 (100%) | 'S' |
| `pode_cartacobranca` | 239 (100%) | 'S' |
| `tabela_preco` | 239 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 239 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 239 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 239 (100%) | '   .   .   -  ' |
| `avalista_fone` | 239 (100%) | '(  )    -    ' |
| `avalista_renda` | 239 (100%) | 0.0000 |
| `obs` | 237 (99%) | 'TELEFONE: \nCELULAR: \nFAX: ' · 'TELEFONE: \nCELULAR: 87991448017\nFAX: ' · 'TELEFONE: \nCELULAR: 87981602483\nFAX: ' |
| `numero_cartao` | 237 (99%) | '1' · '2' · '3' |
| `cpf_cnpj` | 231 (97%) | '00000000000' · '00373175809' · '05676876433' |
| `cep` | 230 (96%) | '56280000' · '5628000' · '56250000' |
| `bairro` | 226 (95%) | 'LAGOA DO BARRO' · 'ZONA RURAL' · 'Z. RURAL' |
| `endereco` | 225 (94%) | 'SITIO CONCEICAO' · 'ANTONIO GOMES DE SA' · 'SITIO LAGOA DO BARRO' |
| `razao_social` | 208 (87%) | 'CONSUMIDOR FINAL' · 'ABDORAN RODRIGUES DE SOUSA' · 'ADRIANO BARBOSA DA SILVA' |
| `ie` | 63 (26%) | '066561205' · '160661790' · 'isento' |
| `email_adi` | 3 (1%) | 'daragabrielly@hotmail.com' · 'compras@concrearteconcreto.com' · 'svconstrutoraeservico@gmail.com' |
| `sexo_adi` | 2 (1%) | ' ' |
| `estcivil_adi` | 2 (1%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `fornecedor` — 142 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 142 (100%) | 1 · 2 · 3 |
| `id_empresa` | 142 (100%) | 1 |
| `id_estado` | 142 (100%) | 14 · 16 · 6 |
| `id_cidade` | 142 (100%) | 184 · 1464 · 957 |
| `tipo` | 142 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 142 (100%) | 'SEL' · 'Outros' |
| `nome` | 142 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ABDORAN RODRIGUES DE SOUSA' |
| `razao_social` | 142 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ABDORAN RODRIGUES DE SOUSA' |
| `cnpj_cpf` | 142 (100%) | '00.000.000/0000-00' · '003.731.758-09' · '056.768.764-33' |
| `fone` | 142 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 142 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 142 (100%) | '1' |
| `obs` | 140 (99%) | 'TELEFONE: \nCELULAR: 87991448017\nFAX: ' · 'TELEFONE: \nCELULAR: 87981602483\nFAX: ' · 'TELEFONE: \nCELULAR: \nFAX: ' |
| `cep` | 137 (96%) | '56280000' · '5628000' · '56250000' |
| `bairro` | 135 (95%) | 'SEM BAIRRO' · 'LAGOA DO BARRO' · 'ZONA RURAL' |
| `endereco` | 132 (93%) | 'SITIO CONCEICAO' · 'ANTONIO GOMES DE SA' · 'SITIO LAGOA DO BARRO' |
| `numero` | 63 (44%) | 'S N' · '165' · 'SN' |
| `ie` | 1 (1%) | '5995446' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 66 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 66 (100%) | 1 · 2 · 3 |
| `descricao` | 66 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 66 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 66 (100%) | '2024-12-09 15:45:21' · '2025-02-21 08:43:30' |
| `ativo` | 66 (100%) | '1' |
| `nome` | 21 (32%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 50 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 50 (100%) | 1 · 2 · 3 |
| `nome` | 50 (100%) | 'PADRAO' · 'ACESSÃRIO' · 'AGUA' |
| `comissao` | 50 (100%) | 0.0000 |
| `pode_gourmet` | 50 (100%) | 'SIM' |
| `datahora_alteracao` | 50 (100%) | '2024-12-09 15:45:21' · '2025-02-21 08:44:19' |
| `ativo` | 50 (100%) | 1 |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `pode_nfe` | 23 (100%) | 'SIM' · 'NAO' |
| `pode_cte` | 23 (100%) | 'NAO' · 'SIM' |
| `ativo` | 23 (100%) | '1' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 8 (100%) | 'PA' · 'PE' |
| `id_estado` | 8 (100%) | 14 · 16 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cest` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 · 15 · 18 |
| `id_cfop` | 8 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `icms_saida_aliquota` | 8 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 8 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 8 (100%) | 0.0000 |
| `icms_pode_desonerado` | 8 (100%) | 'NAO' |
| `pis_saida` | 8 (100%) | '07' · '08' · '49' |
| `pis_saida_aliquota` | 8 (100%) | 0.0000 |
| `cofins_saida` | 8 (100%) | '07' · '08' · '49' |
| `cofins_saida_aliquota` | 8 (100%) | 0.0000 |
| `ipi_cst` | 8 (100%) | '53' · '99' |
| `ipi_aliquota` | 8 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 8 (100%) | '999' |
| `preco_cmv` | 8 (100%) | 0.0000 |
| `datahora_alteracao` | 8 (100%) | '2024-12-09 15:45:21' · '2025-02-21 08:49:18' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 7 (88%) | '00' |
| `icms_observacao_fiscal` | 7 (88%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_difererimento_aliquota` | 7 (88%) | 0.0000 |
| `icms_desonerado_aliquota` | 7 (88%) | 0.0000 |
| `icms_efetivo_aliquota` | 7 (88%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 7 (88%) | 0.0000 |
| `icms_st_aliquota` | 7 (88%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 7 (88%) | 0.0000 |
| `icms_isencao_aliquota` | 7 (88%) | 0.0000 |
| `icms_iva` | 7 (88%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 1 (100%) | '1' |

