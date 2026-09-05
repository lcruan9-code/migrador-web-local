# Gabarito — SMB Store

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `smbstore` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SMB_STORE` |
| Script de mapeamento | `0 Usar Exportar+dados+SMB no cliente para extrair as tabelas.txt` |
| Script de mapeamento | `2 - RECEBER SCRIPT.txt` |
| Script de mapeamento | `2 - SCRIPT COLUNAS ORIGINAIS.txt` |
| Script de mapeamento | `3 - OBS.txt` |
| Script de mapeamento | `4 - SCRIPT NOVO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.552 |
| `produto` | 5.617 |
| `ajusteestoque` | 4.791 |
| `estoquesaldo` | 4.791 |
| `estoque` | 4.791 |
| `cest` | 1.250 |
| `unidade` | 37 |
| `cst` | 23 |
| `grupotributacao` | 2 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **31.857** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.552 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10552 (100%) | 1 · 2 · 3 |
| `codigo` | 10552 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 10552 (100%) | 13.4500 · 0.0000 · 13.9500 |
| `aliquota_internacional` | 10552 (100%) | 15.4500 · 16.0000 · 16.7500 |
| `aliquota_estadual` | 10552 (100%) | 19.0000 · 12.0000 · 0.0000 |
| `aliquota_municipal` | 10552 (100%) | 0.0000 |
| `ativo` | 10552 (100%) | '1' |
| `vigenciainicio` | 10549 (100%) | '2025-05-20' · '2022-03-20' |
| `vigenciafim` | 10549 (100%) | '2025-06-30' · '2022-04-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10015 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 484 (5%) | '01' · '02' · '03' |

### `produto` — 5.617 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5617 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 5617 (100%) | '14012552' · '13946942' · '13894080' |
| `nome` | 5617 (100%) | 'CARTAO DE MEMORIA 128GB' · 'COLAR DE PRATA' · 'CREME DA SOUL' |
| `descricao` | 5617 (100%) | 'CARTAO DE MEMORIA 128GB' · 'COLAR DE PRATA' · 'CREME DA SOUL' |
| `id_grupotributacao` | 5617 (100%) | 2 |
| `id_categoria` | 5617 (100%) | 1 |
| `id_cfop` | 5617 (100%) | 289 |
| `id_cst` | 5617 (100%) | 15 |
| `id_ncm` | 5617 (100%) | 1 |
| `id_cest` | 5617 (100%) | 1 |
| `id_fabricante` | 5617 (100%) | 1 |
| `id_fornecedor` | 5617 (100%) | 1 |
| `id_unidade` | 5617 (100%) | 1 · 37 |
| `id_subcategoria` | 5617 (100%) | 1 |
| `id_empresa` | 5617 (100%) | 1 |
| `pode_desconto` | 5617 (100%) | 'S' |
| `pode_fracionado` | 5617 (100%) | 'N' |
| `pode_balanca` | 5617 (100%) | 'N' |
| `pode_lote` | 5617 (100%) | 'N' |
| `pode_comissao` | 5617 (100%) | 'S' |
| `pode_lerpeso` | 5617 (100%) | 'N' |
| `pode_atualizarncm` | 5617 (100%) | 'S' |
| `pode_producao_propria` | 5617 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 5617 (100%) | '2026-02-19 14:24:12' |
| `datahora_alteracao` | 5617 (100%) | '2026-02-19 14:24:13' · '2026-02-19 14:28:22' · '2026-02-19 14:28:18' |
| `preco_compra` | 5617 (100%) | 93.9000 · 0.0100 · 1.0000 |
| `valor_compra` | 5617 (100%) | 93.9000 · 0.0100 · 1.0000 |
| `preco_custo` | 5617 (100%) | 93.9000 · 0.0100 · 1.0000 |
| `custo_medio` | 5617 (100%) | 0.0000 |
| `preco_pmc` | 5617 (100%) | 0.0000 |
| `preco_venda` | 5617 (100%) | 93.9000 · 83.9000 · 15.9000 |
| `margem_ideal` | 5617 (100%) | 0.0000 |
| `margem_lucro` | 5617 (100%) | 0.0000 · 838900.0000 · 158900.0000 |
| `desconto_max` | 5617 (100%) | 0.0000 |
| `preco_venda2` | 5617 (100%) | 0.0000 |
| `margem_lucro2` | 5617 (100%) | 0.0000 |
| `qtd_minimapv2` | 5617 (100%) | 0.0000 |
| `desconto_max2` | 5617 (100%) | 0.0000 |
| `preco_venda3` | 5617 (100%) | 0.0000 |
| `margem_lucro3` | 5617 (100%) | 0.0000 |
| `qtd_minimapv3` | 5617 (100%) | 0.0000 |
| `desconto_max3` | 5617 (100%) | 0.0000 |
| `preco_venda4` | 5617 (100%) | 0.0000 |
| `margem_lucro4` | 5617 (100%) | 0.0000 |
| `qtd_minimapv4` | 5617 (100%) | 0.0000 |
| `desconto_max4` | 5617 (100%) | 0.0000 |
| `preco_antigo` | 5617 (100%) | 0.0000 |
| `valor_frete` | 5617 (100%) | 0.0000 |
| `ipi` | 5617 (100%) | 0.0000 |
| `preco_promocao` | 5617 (100%) | 0.0000 |
| `comissao` | 5617 (100%) | 0.0000 |
| `comissao_valor` | 5617 (100%) | 0.0000 |
| `fidelidade_pontos` | 5617 (100%) | 0.0000 |
| `estoque` | 5617 (100%) | 13000.0000 · 5000.0000 · 9000.0000 |
| `estoque_minimo` | 5617 (100%) | 0.0000 |
| `estoque_max` | 5617 (100%) | 0.0000 |
| `estoque_tara` | 5617 (100%) | 0.0000 |
| `qtd_embalagem` | 5617 (100%) | 1.0000 |
| `peso_bruto` | 5617 (100%) | 0.0000 |
| `peso_liquido` | 5617 (100%) | 0.0000 |
| `tipo_produto` | 5617 (100%) | 'PRODUTO' |
| `ativo` | 5617 (100%) | '1' |
| `observacoes` | 5617 (100%) | '\nPRODUTO DE MIGRACAO: 2026-02-19 14:27:28' |
| `rms_med` | 5617 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 5617 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 5617 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 5617 (100%) | 0.0000 |
| `comb_valorpartida` | 5617 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 5617 (100%) | 0.0000 |
| `med_podeatualizar` | 5617 (100%) | 'S' |
| `med_precovendafpop` | 5617 (100%) | 0.0000 |
| `med_margemfpop` | 5617 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 5617 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 5617 (100%) | 0.0000 |
| `med_apresentacaofpop` | 5617 (100%) | 0.0000 |
| `trib_issaliqsaida` | 5617 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 5617 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 5617 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 5617 (100%) | 0.0000 |
| `trib_ipisaida` | 5617 (100%) | '53' |
| `trib_ipialiqsaida` | 5617 (100%) | 0.0000 |
| `trib_pissaida` | 5617 (100%) | '07' |
| `trib_pisaliqsaida` | 5617 (100%) | 0.0000 |
| `trib_cofinssaida` | 5617 (100%) | '07' |
| `trib_cofinsaliqsaida` | 5617 (100%) | 0.0000 |
| `trib_genero` | 5617 (100%) | '00' |
| `trib_fatorunidade` | 5617 (100%) | 0.0000 |
| `codigo_barras` | 5275 (94%) | '7894204243881' · '7893376324855' · '7899167341759' |
| `tipo_med` | 3 (0%) | ' ' |
| `tabela_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |
| `trib_unidadetributavel` | 3 (0%) | ' ' |

_Sempre vazias:_ `referencia`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 4.791 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4791 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4791 (100%) | 1 |
| `id_localestoque` | 4791 (100%) | 1 |
| `id_naturezaoperacao` | 4791 (100%) | 13 |
| `id_produto` | 4791 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 4791 (100%) | 1 |
| `estoque_desejado` | 4791 (100%) | 13000.0000 · 5000.0000 · 9000.0000 |
| `estoque_antigo` | 4791 (100%) | 0.0000 |
| `diferenca` | 4791 (100%) | 13000.0000 · 5000.0000 · 9000.0000 |
| `data_hora` | 4791 (100%) | '2026-02-19 14:27:28' |
| `obs` | 4791 (100%) | 'MIGRACAO' |
| `status` | 4791 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 4.791 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4791 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4791 (100%) | 1 |
| `id_produto` | 4791 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 4791 (100%) | 1 |
| `quantidade` | 4791 (100%) | 13000.0000 · 5000.0000 · 9000.0000 |
| `datahora_alteracao` | 4791 (100%) | '2026-02-19 14:27:28' |

### `estoque` — 4.791 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4791 (100%) | 1 · 2 · 3 |
| `id_empresa` | 4791 (100%) | 1 |
| `id_localestoque` | 4791 (100%) | 1 |
| `id_naturezaoperacao` | 4791 (100%) | 13 |
| `id_controle` | 4791 (100%) | 1 · 2 · 3 |
| `id_produto` | 4791 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 4791 (100%) | 13000.0000 · 5000.0000 · 9000.0000 |
| `data_hora` | 4791 (100%) | '2026-02-19 14:27:28' |
| `operacao` | 4791 (100%) | 'E' |
| `tipo` | 4791 (100%) | 'AEC' |
| `descricao_tipo` | 4791 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 4791 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 37 (100%) | '2025-10-06 08:30:33' · '2026-02-19 14:19:52' |
| `ativo` | 37 (100%) | '1' |
| `nome` | 21 (57%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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
| `uf` | 2 (100%) | 'PA' · 'GO' |
| `id_estado` | 2 (100%) | 14 · 9 |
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
| `datahora_alteracao` | 2 (100%) | '2025-10-06 08:30:33' · '2026-02-19 14:27:57' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '00' |
| `icms_difererimento_aliquota` | 1 (50%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `comissao` | 1 (100%) | 0.0000 |
| `pode_gourmet` | 1 (100%) | 'SIM' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | '1' |

