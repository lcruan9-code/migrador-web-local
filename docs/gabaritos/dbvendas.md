# Gabarito — Dbvendas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `dbvendas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\DBVENDAS` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.525 |
| `produto` | 6.489 |
| `ajusteestoque` | 6.148 |
| `estoquesaldo` | 6.148 |
| `estoque` | 6.148 |
| `cest` | 1.191 |
| `grupotributacao` | 763 |
| `unidade` | 126 |
| `fornecedor` | 39 |
| `cliente` | 39 |
| `cst` | 23 |
| `categoria` | 4 |
| `subcategoria` | 4 |
| `fabricante` | 1 |
| **TOTAL** | **37.648** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.525 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10525 (100%) | 1 · 2 · 3 |
| `codigo` | 10525 (100%) | '00000000' · '22071090' · '25041000' |
| `aliquota_nacional` | 10525 (100%) | 13.4500 · 15.2000 · 15.5000 |
| `aliquota_internacional` | 10525 (100%) | 15.4500 · 22.6000 · 16.6800 |
| `aliquota_estadual` | 10525 (100%) | 19.0000 · 27.0000 · 4.0000 |
| `aliquota_municipal` | 10525 (100%) | 0.0000 |
| `ativo` | 10525 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10162 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '02' · '01' · '10' |

### `produto` — 6.489 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6489 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 6489 (100%) | '1' · '2' · '3' |
| `nome` | 6489 (100%) | 'TINTA EXTRALUX AMARELO 112ML' · 'TINTA EXTRALUX VERM.FERRARE 112ML' · 'DUREPOX LOCTITE 100G' |
| `id_grupotributacao` | 6489 (100%) | 159 · 135 · 753 |
| `id_categoria` | 6489 (100%) | 1 |
| `id_cfop` | 6489 (100%) | 289 · 355 |
| `id_cst` | 6489 (100%) | 15 · 22 · 14 |
| `id_ncm` | 6489 (100%) | 76 · 69 · 359 |
| `id_cest` | 6489 (100%) | 1 · 62 · 66 |
| `id_fabricante` | 6489 (100%) | 1 |
| `id_fornecedor` | 6489 (100%) | 1 · 21 · 3 |
| `id_unidade` | 6489 (100%) | 124 · 1 · 27 |
| `id_subcategoria` | 6489 (100%) | 1 |
| `id_empresa` | 6489 (100%) | 1 |
| `pode_desconto` | 6489 (100%) | 'S' |
| `pode_fracionado` | 6489 (100%) | 'N' · 'S' |
| `pode_balanca` | 6489 (100%) | 'N' · 'S' |
| `pode_lote` | 6489 (100%) | 'N' |
| `pode_comissao` | 6489 (100%) | 'S' |
| `pode_lerpeso` | 6489 (100%) | 'N' |
| `pode_atualizarncm` | 6489 (100%) | 'S' |
| `pode_producao_propria` | 6489 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 6489 (100%) | '2024-02-15 08:42:32' · '2024-02-16 08:42:32' · '2024-06-19 08:42:32' |
| `datahora_alteracao` | 6489 (100%) | '2026-03-06 08:50:34' · '2026-03-06 08:53:05' |
| `preco_compra` | 6489 (100%) | 2.0000 · 3.9000 · 3.8000 |
| `valor_compra` | 6489 (100%) | 2.0000 · 3.9000 · 3.8000 |
| `preco_custo` | 6489 (100%) | 2.0000 · 3.9000 · 3.8000 |
| `custo_medio` | 6489 (100%) | 0.0000 |
| `preco_pmc` | 6489 (100%) | 0.0000 |
| `preco_venda` | 6489 (100%) | 4.0000 · 9.0000 · 6.5000 |
| `margem_ideal` | 6489 (100%) | 0.0000 |
| `margem_lucro` | 6489 (100%) | 100.0000 · 130.7700 · 71.0500 |
| `desconto_max` | 6489 (100%) | 0.0000 |
| `preco_venda2` | 6489 (100%) | 0.0000 |
| `margem_lucro2` | 6489 (100%) | 0.0000 |
| `qtd_minimapv2` | 6489 (100%) | 0.0000 |
| `desconto_max2` | 6489 (100%) | 0.0000 |
| `preco_venda3` | 6489 (100%) | 0.0000 |
| `margem_lucro3` | 6489 (100%) | 0.0000 |
| `qtd_minimapv3` | 6489 (100%) | 0.0000 |
| `desconto_max3` | 6489 (100%) | 0.0000 |
| `preco_venda4` | 6489 (100%) | 0.0000 |
| `margem_lucro4` | 6489 (100%) | 0.0000 |
| `qtd_minimapv4` | 6489 (100%) | 0.0000 |
| `desconto_max4` | 6489 (100%) | 0.0000 |
| `preco_antigo` | 6489 (100%) | 0.0000 |
| `valor_frete` | 6489 (100%) | 0.0000 |
| `ipi` | 6489 (100%) | 0.0000 |
| `preco_promocao` | 6489 (100%) | 0.0000 |
| `comissao` | 6489 (100%) | 0.0000 |
| `comissao_valor` | 6489 (100%) | 0.0000 |
| `fidelidade_pontos` | 6489 (100%) | 0.0000 |
| `estoque` | 6489 (100%) | 1.0000 · 0.0000 · 34.0000 |
| `estoque_minimo` | 6489 (100%) | 0.0000 |
| `estoque_max` | 6489 (100%) | 0.0000 |
| `estoque_tara` | 6489 (100%) | 0.0000 |
| `qtd_embalagem` | 6489 (100%) | 1.0000 |
| `peso_bruto` | 6489 (100%) | 0.0000 |
| `peso_liquido` | 6489 (100%) | 0.0000 |
| `tipo_produto` | 6489 (100%) | 'PRODUTO' |
| `ativo` | 6489 (100%) | '1' |
| `observacoes` | 6489 (100%) | '\nPRODUTO DE MIGRACAO: 2026-03-06 08:51:46' |
| `rms_med` | 6489 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 6489 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 6489 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 6489 (100%) | 0.0000 |
| `comb_valorpartida` | 6489 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 6489 (100%) | 0.0000 |
| `med_podeatualizar` | 6489 (100%) | 'S' |
| `med_precovendafpop` | 6489 (100%) | 0.0000 |
| `med_margemfpop` | 6489 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 6489 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 6489 (100%) | 0.0000 |
| `med_apresentacaofpop` | 6489 (100%) | 0.0000 |
| `trib_issaliqsaida` | 6489 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 6489 (100%) | 19.0000 · 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 6489 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 6489 (100%) | 0.0000 |
| `trib_ipisaida` | 6489 (100%) | '99' |
| `trib_ipialiqsaida` | 6489 (100%) | 0.0000 |
| `trib_pissaida` | 6489 (100%) | '99' |
| `trib_pisaliqsaida` | 6489 (100%) | 0.0000 |
| `trib_cofinssaida` | 6489 (100%) | '99' |
| `trib_cofinsaliqsaida` | 6489 (100%) | 0.0000 |
| `trib_genero` | 6489 (100%) | '39' · '96' · '85' |
| `trib_fatorunidade` | 6489 (100%) | 0.0000 |
| `codigo_barras` | 2752 (42%) | '7898059543578' · '7899389004333' · '7890000000017' |
| `referencia` | 1415 (22%) | '5088' · '5089' · '5090' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 6.148 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6148 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6148 (100%) | 1 |
| `id_localestoque` | 6148 (100%) | 1 |
| `id_naturezaoperacao` | 6148 (100%) | 13 |
| `id_produto` | 6148 (100%) | 100000 · 100002 · 100003 |
| `id_usuario` | 6148 (100%) | 1 |
| `estoque_desejado` | 6148 (100%) | 1.0000 · 34.0000 · 7.0000 |
| `estoque_antigo` | 6148 (100%) | 0.0000 |
| `diferenca` | 6148 (100%) | 1.0000 · 34.0000 · 7.0000 |
| `data_hora` | 6148 (100%) | '2026-03-06 08:51:46' |
| `obs` | 6148 (100%) | 'MIGRACAO' |
| `status` | 6148 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 6.148 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6148 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6148 (100%) | 1 |
| `id_produto` | 6148 (100%) | 100000 · 100002 · 100003 |
| `id_localestoque` | 6148 (100%) | 1 |
| `quantidade` | 6148 (100%) | 1.0000 · 34.0000 · 7.0000 |
| `datahora_alteracao` | 6148 (100%) | '2026-03-06 08:51:46' |

### `estoque` — 6.148 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6148 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6148 (100%) | 1 |
| `id_localestoque` | 6148 (100%) | 1 |
| `id_naturezaoperacao` | 6148 (100%) | 13 |
| `id_controle` | 6148 (100%) | 1 · 2 · 3 |
| `id_produto` | 6148 (100%) | 100000 · 100002 · 100003 |
| `quantidade` | 6148 (100%) | 1.0000 · 34.0000 · 7.0000 |
| `data_hora` | 6148 (100%) | '2026-03-06 08:51:46' |
| `operacao` | 6148 (100%) | 'E' |
| `tipo` | 6148 (100%) | 'AE' |
| `descricao_tipo` | 6148 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 6148 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.191 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1191 (100%) | 1 · 2 · 3 |
| `cest` | 1191 (100%) | '0000000' · '0100200' · '0100300' |
| `ncm` | 1191 (100%) | '00000000' · '3917' · '39181000' |
| `descricao` | 1191 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Protetores de caaamba' |

### `grupotributacao` — 763 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 763 (100%) | 1 · 2 · 3 |
| `nome` | 763 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 22071090 CST 101 ICMS 19.0000 RED BC ICMS 0.0000 FCP 0. |
| `uf` | 763 (100%) | 'PA' · 'SE' |
| `id_estado` | 763 (100%) | 14 · 25 |
| `id_ncm` | 763 (100%) | 1 · 2 · 3 |
| `id_cest` | 763 (100%) | 1 · 26 · 9 |
| `id_cst` | 763 (100%) | 14 · 15 · 22 |
| `id_cfop` | 763 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 763 (100%) | 414 |
| `id_cfop_devolucao` | 763 (100%) | 23 |
| `id_cfop_transferencia` | 763 (100%) | 311 |
| `ncm` | 763 (100%) | '00000000' · '22071090' · '25041000' |
| `icms_saida_aliquota` | 763 (100%) | 0.0000 · 19.0000 |
| `icms_saida_aliquota_red_base_calc` | 763 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 763 (100%) | 0.0000 |
| `icms_pode_desonerado` | 763 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 763 (100%) | 0.0000 |
| `pis_saida` | 763 (100%) | '07' · '99' |
| `pis_saida_aliquota` | 763 (100%) | 0.0000 |
| `cofins_saida` | 763 (100%) | '07' · '99' |
| `cofins_saida_aliquota` | 763 (100%) | 0.0000 |
| `ipi_cst` | 763 (100%) | '53' · '99' |
| `ipi_aliquota` | 763 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 763 (100%) | '999' |
| `preco_cmv` | 763 (100%) | 0.0000 |
| `datahora_alteracao` | 763 (100%) | '2025-10-06 08:30:33' · '2026-03-06 08:52:22' |
| `ativo` | 763 (100%) | '1' |
| `genero` | 762 (100%) | '00' · '22' · '25' |
| `icms_difererimento_aliquota` | 762 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `unidade` — 126 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 126 (100%) | 1 · 2 · 3 |
| `descricao` | 126 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 126 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 126 (100%) | '2025-10-06 08:30:33' · '2026-03-06 08:34:32' |
| `ativo` | 126 (100%) | '1' |
| `nome` | 21 (17%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `id_empresa` | 39 (100%) | 1 |
| `id_estado` | 39 (100%) | 14 · 25 · 5 |
| `id_cidade` | 39 (100%) | 184 · 1810 · 1812 |
| `tipo` | 39 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 39 (100%) | 'SEL' · 'Outros' |
| `nome` | 39 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARTINS COM SERV DISTR SA' |
| `razao_social` | 39 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MARTINS COM SERV DISTR SA' |
| `cnpj_cpf` | 39 (100%) | '00.000.000/0000-00' · '43.214.055/0107-65' · '07.651.061/0001-68' |
| `bairro` | 39 (100%) | 'SEM BAIRRO' · 'OLARIA' · 'PONTO NOVO' |
| `fone` | 39 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 39 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 39 (100%) | '1' |
| `endereco` | 37 (95%) | 'AV. SANTA GLEIDE - SALA A' · 'R NESTOR SAMPAIO' · 'RODOVIA BR 101' |
| `cep` | 37 (95%) | '49092125' · '49045000' · '49160000' |
| `obs` | 37 (95%) | 'CONTATO: \nFONE: 3432181500\nFAX: \nCELULAR: \nMIGRACAO DBV · 'CONTATO: \nFONE: 7932313474\nFAX: \nCELULAR: \nMIGRACAO DBV · 'CONTATO: \nFONE: 557530256400\nFAX: \nCELULAR: \nMIGRACAO D |
| `ie` | 36 (92%) | '271629444' · '271124415' · '271863544' |
| `numero` | 35 (90%) | '625' · '228' · '11' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `cliente` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 39 (100%) | '00000000000' · '43214055010765' · '07651061000168' |
| `ie_indicador` | 39 (100%) | '9' · '1' |
| `nome` | 39 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MARTINS COM SERV DISTR SA' |
| `limite_credito` | 39 (100%) | 0.0000 |
| `ativo` | 39 (100%) | '1' |
| `tipo` | 39 (100%) | 'F' · 'J' |
| `id_pais` | 39 (100%) | 34 |
| `id_estado` | 39 (100%) | 22 · 25 · 5 |
| `id_cidade` | 39 (100%) | 51 · 1810 · 1812 |
| `id_estado2` | 39 (100%) | 22 · 25 · 5 |
| `id_cidade2` | 39 (100%) | 51 · 1810 · 1812 |
| `id_empresa` | 39 (100%) | 1 |
| `renda_emp` | 39 (100%) | 0.0000 |
| `renda_conj` | 39 (100%) | 0.0000 |
| `data_cadastro` | 39 (100%) | '2019-09-25' · '2024-02-16' · '2024-06-19' |
| `datahora_alteracao` | 39 (100%) | '2025-10-06 08:30:33' · '2026-03-06 08:50:34' · '2026-03-06 08:52:52' |
| `poupanca` | 39 (100%) | 0.0000 |
| `pode_aprazo` | 39 (100%) | 'S' |
| `pode_cartacobranca` | 39 (100%) | 'S' |
| `tabela_preco` | 39 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 39 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 39 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 39 (100%) | 0.0000 |
| `avalista_cpf` | 38 (97%) | '   .   .   -  ' |
| `avalista_fone` | 38 (97%) | '(  )    -    ' |
| `numero` | 37 (95%) | 'SN' · '625' · '228' |
| `endereco` | 37 (95%) | 'AV. SANTA GLEIDE - SALA A' · 'R NESTOR SAMPAIO' · 'RODOVIA BR 101' |
| `cep` | 37 (95%) | '49092125' · '49045000' · '49160000' |
| `bairro` | 37 (95%) | 'OLARIA' · 'PONTO NOVO' · 'SOBRADO' |
| `obs` | 37 (95%) | 'CONTATO: \nFONE: 3432181500\nFAX: \nCELULAR: \nMIGRACAO DBV · 'CONTATO: \nFONE: 7932313474\nFAX: \nCELULAR: \nMIGRACAO DBV · 'CONTATO: \nFONE: 557530256400\nFAX: \nCELULAR: \nMIGRACAO D |
| `numero_cartao` | 37 (95%) | '1' · '2' · '3' |
| `ie` | 36 (92%) | '271629444' · '271124415' · '271863544' |
| `razao_social` | 36 (92%) | 'MARTINS COM SERV DISTR SA' · 'COMACIL COMERCIO VAREGISTA DE CIMENTO LTDA - ME' · 'IDB ATACADISTA DE MATERIAL DE CONSTRUCAO EIRELI' |
| `sexo_adi` | 3 (8%) | ' ' |
| `estcivil_adi` | 3 (8%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`
 _(+34)_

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

### `categoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'PADRAO' · 'ACESSORIOS PARA COMPUTADOR' · 'ALIMENTOS' |
| `comissao` | 4 (100%) | 0.0000 |
| `pode_gourmet` | 4 (100%) | 'SIM' |
| `datahora_alteracao` | 4 (100%) | '2025-10-06 08:30:33' · '2026-03-06 08:35:53' |
| `ativo` | 4 (100%) | 1 |

### `subcategoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_categoria` | 4 (100%) | 1 |
| `nome` | 4 (100%) | 'PADRAO' · 'DOCES' · 'MESA MATERIAL' |
| `datahora_alteracao` | 4 (100%) | '2025-10-06 08:30:33' · '2026-03-06 08:36:00' |
| `ativo` | 4 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | '1' |

