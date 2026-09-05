# Gabarito — Lemarc Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `lemarcsistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\LEMARC SISTEMAS` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.509 |
| `produto` | 3.327 |
| `ajusteestoque` | 1.507 |
| `estoquesaldo` | 1.507 |
| `estoque` | 1.507 |
| `cest` | 1.250 |
| `fabricante` | 343 |
| `categoria` | 168 |
| `unidade` | 38 |
| `fornecedor` | 34 |
| `cst` | 23 |
| `grupotributacao` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **20.216** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.509 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10509 (100%) | 1 · 2 · 3 |
| `codigo` | 10509 (100%) | '00000000' · '01012100' · '01012900' |
| `descricao` | 10509 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `aliquota_nacional` | 10509 (100%) | 13.4500 · 13.8800 · 15.0000 |
| `aliquota_internacional` | 10509 (100%) | 15.4500 · 15.9300 · 16.5900 |
| `aliquota_estadual` | 10509 (100%) | 18.0000 · 12.0000 · 7.0000 |
| `aliquota_municipal` | 10509 (100%) | 0.0000 |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `ativo` | 10509 (100%) | '1' |
| `ex` | 483 (5%) | '01' · '02' · '03' |

### `produto` — 3.327 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3327 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3327 (100%) | '1' · '2' · '3' |
| `nome` | 3327 (100%) | 'CARGA / BATERIA' · 'SERVICO AVULSO' · 'BATERIA SUPER WOLT' |
| `id_grupotributacao` | 3327 (100%) | 2 · 1 |
| `id_categoria` | 3327 (100%) | 149 · 17 · 117 |
| `id_cfop` | 3327 (100%) | 289 |
| `id_cst` | 3327 (100%) | 15 |
| `id_ncm` | 3327 (100%) | 1 |
| `id_cest` | 3327 (100%) | 1 |
| `id_fabricante` | 3327 (100%) | 101 · 286 · 203 |
| `id_fornecedor` | 3327 (100%) | 14 · 11 · 17 |
| `id_unidade` | 3327 (100%) | 38 · 1 · 16 |
| `id_subcategoria` | 3327 (100%) | 1 |
| `id_empresa` | 3327 (100%) | 1 |
| `pode_desconto` | 3327 (100%) | 'S' |
| `pode_fracionado` | 3327 (100%) | 'N' |
| `pode_balanca` | 3327 (100%) | 'N' |
| `pode_lote` | 3327 (100%) | 'N' |
| `pode_comissao` | 3327 (100%) | 'S' |
| `pode_lerpeso` | 3327 (100%) | 'N' |
| `pode_atualizarncm` | 3327 (100%) | 'S' |
| `pode_producao_propria` | 3327 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 3327 (100%) | '2023-05-04 16:17:16' · '2023-05-24 16:17:16' · '2023-05-26 16:17:16' |
| `datahora_alteracao` | 3327 (100%) | '2026-02-05 16:17:31' · '2026-02-05 16:35:04' · '2026-02-05 16:19:52' |
| `preco_compra` | 3327 (100%) | 0.0100 · 190.0000 · 523.0300 |
| `valor_compra` | 3327 (100%) | 0.0100 · 190.0000 · 523.0300 |
| `preco_custo` | 3327 (100%) | 0.0100 · 190.0000 · 523.0300 |
| `custo_medio` | 3327 (100%) | 0.0000 |
| `preco_pmc` | 3327 (100%) | 0.0000 |
| `preco_venda` | 3327 (100%) | 20.0000 · 0.0100 · 270.0000 |
| `margem_ideal` | 3327 (100%) | 0.0000 |
| `margem_lucro` | 3327 (100%) | 199900.0000 · 0.0000 · 42.1100 |
| `desconto_max` | 3327 (100%) | 0.0000 |
| `preco_venda2` | 3327 (100%) | 0.0000 |
| `margem_lucro2` | 3327 (100%) | 0.0000 |
| `qtd_minimapv2` | 3327 (100%) | 0.0000 |
| `desconto_max2` | 3327 (100%) | 0.0000 |
| `preco_venda3` | 3327 (100%) | 0.0000 |
| `margem_lucro3` | 3327 (100%) | 0.0000 |
| `qtd_minimapv3` | 3327 (100%) | 0.0000 |
| `desconto_max3` | 3327 (100%) | 0.0000 |
| `preco_venda4` | 3327 (100%) | 0.0000 |
| `margem_lucro4` | 3327 (100%) | 0.0000 |
| `qtd_minimapv4` | 3327 (100%) | 0.0000 |
| `desconto_max4` | 3327 (100%) | 0.0000 |
| `preco_antigo` | 3327 (100%) | 0.0000 |
| `valor_frete` | 3327 (100%) | 0.0000 |
| `ipi` | 3327 (100%) | 0.0000 |
| `preco_promocao` | 3327 (100%) | 0.0000 |
| `comissao` | 3327 (100%) | 0.0000 |
| `comissao_valor` | 3327 (100%) | 0.0000 |
| `fidelidade_pontos` | 3327 (100%) | 0.0000 |
| `estoque` | 3327 (100%) | 0.0000 · 8.0000 · 1.0000 |
| `estoque_minimo` | 3327 (100%) | 0.0000 · 1.0000 |
| `estoque_max` | 3327 (100%) | 0.0000 |
| `estoque_tara` | 3327 (100%) | 0.0000 |
| `qtd_embalagem` | 3327 (100%) | 1.0000 |
| `peso_bruto` | 3327 (100%) | 0.0000 |
| `peso_liquido` | 3327 (100%) | 0.0000 |
| `tipo_produto` | 3327 (100%) | 'PRODUTO' |
| `observacoes` | 3327 (100%) | '\nPRODUTO DE MIGRACAO: 2026-02-05 16:17:59' |
| `rms_med` | 3327 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 3327 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 3327 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 3327 (100%) | 0.0000 |
| `comb_valorpartida` | 3327 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 3327 (100%) | 0.0000 |
| `med_podeatualizar` | 3327 (100%) | 'S' |
| `med_precovendafpop` | 3327 (100%) | 0.0000 |
| `med_margemfpop` | 3327 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 3327 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 3327 (100%) | 0.0000 |
| `med_apresentacaofpop` | 3327 (100%) | 0.0000 |
| `trib_issaliqsaida` | 3327 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 3327 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 3327 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 3327 (100%) | 0.0000 |
| `trib_ipisaida` | 3327 (100%) | '53' |
| `trib_ipialiqsaida` | 3327 (100%) | 0.0000 |
| `trib_pissaida` | 3327 (100%) | '07' |
| `trib_pisaliqsaida` | 3327 (100%) | 0.0000 |
| `trib_cofinssaida` | 3327 (100%) | '07' |
| `trib_cofinsaliqsaida` | 3327 (100%) | 0.0000 |
| `trib_genero` | 3327 (100%) | '00' |
| `trib_fatorunidade` | 3327 (100%) | 0.0000 |
| `referencia` | 3312 (100%) | '45' · '100 E' · '48 FD' |
| `ativo` | 3300 (99%) | '1' |
| `codigo_barras` | 2917 (88%) | '7897183027510' · '7894708021114' · '7898382481479' |
| `tipo_med` | 5 (0%) | ' ' |
| `tabela_med` | 5 (0%) | ' ' |
| `linha_med` | 5 (0%) | ' ' |
| `portaria_med` | 5 (0%) | ' ' |
| `med_classeterapeutica` | 5 (0%) | ' ' |
| `med_unidademedida` | 5 (0%) | ' ' |
| `med_usoprolongado` | 5 (0%) | ' ' |
| `trib_unidadetributavel` | 5 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 1.507 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1507 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1507 (100%) | 1 |
| `id_localestoque` | 1507 (100%) | 1 |
| `id_naturezaoperacao` | 1507 (100%) | 13 |
| `id_produto` | 1507 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 1507 (100%) | 1 |
| `estoque_desejado` | 1507 (100%) | 8.0000 · 1.0000 · 2.0000 |
| `estoque_antigo` | 1507 (100%) | 0.0000 |
| `diferenca` | 1507 (100%) | 8.0000 · 1.0000 · 2.0000 |
| `data_hora` | 1507 (100%) | '2026-02-05 16:18:00' |
| `obs` | 1507 (100%) | 'MIGRACAO' |
| `status` | 1507 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 1.507 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1507 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1507 (100%) | 1 |
| `id_produto` | 1507 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 1507 (100%) | 1 |
| `quantidade` | 1507 (100%) | 8.0000 · 1.0000 · 2.0000 |
| `datahora_alteracao` | 1507 (100%) | '2026-02-05 16:18:00' |

### `estoque` — 1.507 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1507 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1507 (100%) | 1 |
| `id_localestoque` | 1507 (100%) | 1 |
| `id_naturezaoperacao` | 1507 (100%) | 13 |
| `id_controle` | 1507 (100%) | 1 · 2 · 3 |
| `id_produto` | 1507 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 1507 (100%) | 8.0000 · 1.0000 · 2.0000 |
| `data_hora` | 1507 (100%) | '2026-02-05 16:18:00' |
| `operacao` | 1507 (100%) | 'E' |
| `tipo` | 1507 (100%) | 'AE' |
| `descricao_tipo` | 1507 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 1507 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `fabricante` — 343 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 343 (100%) | 1 · 2 · 3 |
| `nome` | 343 (100%) | 'PADRAO' · '2 M' · '3RHO' |
| `datahora_alteracao` | 343 (100%) | '2025-10-06 08:30:33' · '2026-02-05 16:15:51' |
| `ativo` | 343 (100%) | '1' |

### `categoria` — 168 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 168 (100%) | 1 · 2 · 3 |
| `nome` | 168 (100%) | 'PADRAO' · 'ACESSÃRIO' · 'ADAPTADORES' |
| `comissao` | 168 (100%) | 0.0000 |
| `pode_gourmet` | 168 (100%) | 'SIM' |
| `datahora_alteracao` | 168 (100%) | '2025-10-06 08:30:33' · '2026-02-05 16:15:42' |
| `ativo` | 168 (100%) | 1 |

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 38 (100%) | '2025-10-06 08:30:33' · '2026-02-05 16:14:55' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 34 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 34 (100%) | 1 · 2 · 3 |
| `id_empresa` | 34 (100%) | 1 |
| `id_estado` | 34 (100%) | 14 · 24 |
| `id_cidade` | 34 (100%) | 184 · 3606 · 3896 |
| `tipo` | 34 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 34 (100%) | 'SEL' · 'Outros' |
| `nome` | 34 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'CPFL' |
| `razao_social` | 34 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COMPANHIA PAULISTA DE FORCA E LUZ' |
| `fone` | 34 (100%) | '(  )     -   ' · '(19)93756-8020' · '(11)94501-1800' |
| `fax` | 34 (100%) | '(  )     -   ' · '(  )     -    ' · '(16)98136-9927' |
| `ativo` | 34 (100%) | '1' |
| `cnpj_cpf` | 33 (97%) | '00.000.000/0000-00' · '33.050.196/0001-88' · '22.761.584/0001-50' |
| `bairro` | 32 (94%) | 'SEM BAIRRO' · 'JARDIM PROFESSORA TARCILIA' · 'VILA LEOPOLDINA' |
| `obs` | 32 (94%) | 'FONE: (19) 3756-8020\nCEL: \nMigracao: 2026-02-05' · 'FONE: (11) 4501-1800\nCEL: \nMigracao: 2026-02-05' · 'FONE: (16) 3630-4414\nCEL: \nMigracao: 2026-02-05' |
| `endereco` | 30 (88%) | 'R JORGE DE FIGUEIREDO CORREA' · 'AV MANUEL BANDEIRA' · 'R MATO GROSSO' |
| `numero` | 30 (88%) | '1632' · '291' · '370' |
| `cep` | 30 (88%) | '13087397' · '05317020' · '14055560' |
| `email_site` | 25 (74%) | 'backofficetributario@cpfl.com.br' · 'fiscal@fortbras.com.br' · 'dorivalautopecas@hotmail.com' |
| `ie` | 7 (21%) | '582679708116' · '797531020112' · '582322438118' |

_Sempre vazias:_ `id_planocontas`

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

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 2 (100%) | 'PA' · 'SP' |
| `id_estado` | 2 (100%) | 14 · 24 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cest` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 15 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `icms_saida_aliquota` | 2 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 2 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 2 (100%) | 0.0000 |
| `icms_pode_desonerado` | 2 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 2 (100%) | 0.0000 |
| `pis_saida` | 2 (100%) | '07' |
| `pis_saida_aliquota` | 2 (100%) | 0.0000 |
| `cofins_saida` | 2 (100%) | '07' |
| `cofins_saida_aliquota` | 2 (100%) | 0.0000 |
| `ipi_cst` | 2 (100%) | '53' |
| `ipi_aliquota` | 2 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 2 (100%) | '999' |
| `preco_cmv` | 2 (100%) | 0.0000 |
| `datahora_alteracao` | 2 (100%) | '2025-10-06 08:30:33' · '2026-02-05 16:19:40' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

