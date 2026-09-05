# Gabarito — Sismoura

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sismoura` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SIS_MOURA` |
| Script de mapeamento | `1 - SCRIPT EXCEL.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 32.141 |
| `ajusteestoque` | 5.229 |
| `estoquesaldo` | 5.229 |
| `estoque` | 5.229 |
| `categoria` | 1.919 |
| `grupotributacao` | 1.230 |
| `ncm` | 1.128 |
| `cest` | 1.103 |
| `fabricante` | 703 |
| `fornecedor` | 275 |
| `unidade` | 48 |
| `cst` | 23 |
| `subcategoria` | 1 |
| **TOTAL** | **54.258** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 32.141 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 32141 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 32141 (100%) | '1' · '2' · '3' |
| `nome` | 32141 (100%) | 'BATATA PALHA NA MESA 80G' · 'SABONETE FLOR DE YPE 85G - AGUA DE COCO E ALECRIM' · 'CARAMELO RECHEADO SORTIDO 700G EMBARE' |
| `id_grupotributacao` | 32141 (100%) | 259 · 489 · 182 |
| `id_categoria` | 32141 (100%) | 907 · 1511 · 1263 |
| `id_cfop` | 32141 (100%) | 289 · 355 |
| `id_cst` | 32141 (100%) | 15 · 22 · 20 |
| `id_ncm` | 32141 (100%) | 235 · 432 · 176 |
| `id_cest` | 32141 (100%) | 1 · 259 · 233 |
| `id_fabricante` | 32141 (100%) | 255 · 697 · 203 |
| `id_fornecedor` | 32141 (100%) | 1 · 29 · 26 |
| `id_unidade` | 32141 (100%) | 1 · 16 · 47 |
| `id_subcategoria` | 32141 (100%) | 1 |
| `id_empresa` | 32141 (100%) | 1 |
| `pode_desconto` | 32141 (100%) | 'S' |
| `pode_fracionado` | 32141 (100%) | 'N' · 'S' |
| `pode_balanca` | 32141 (100%) | 'N' · 'S' |
| `pode_lote` | 32141 (100%) | 'N' |
| `pode_comissao` | 32141 (100%) | 'S' |
| `pode_atualizarncm` | 32141 (100%) | 'S' |
| `pode_producao_propria` | 32141 (100%) | 'n' |
| `datahora_cadastro` | 32141 (100%) | '2016-02-06 15:58:51' · '2016-03-19 15:58:51' · '2016-04-16 15:58:51' |
| `datahora_alteracao` | 32141 (100%) | '2026-03-26 15:59:08' |
| `preco_compra` | 32141 (100%) | 0.6200 · 1.1800 · 12.3200 |
| `valor_compra` | 32141 (100%) | 0.6200 · 1.1800 · 12.3200 |
| `preco_custo` | 32141 (100%) | 0.6200 · 1.1800 · 12.3200 |
| `custo_medio` | 32141 (100%) | 0.0000 |
| `preco_pmc` | 32141 (100%) | 0.0000 |
| `preco_venda` | 32141 (100%) | 0.8000 · 1.9500 · 15.2500 |
| `margem_ideal` | 32141 (100%) | 0.0000 |
| `margem_lucro` | 32141 (100%) | 29.0300 · 65.2500 · 23.7800 |
| `desconto_max` | 32141 (100%) | 0.0000 |
| `preco_venda2` | 32141 (100%) | 0.0000 |
| `margem_lucro2` | 32141 (100%) | 0.0000 |
| `qtd_minimapv2` | 32141 (100%) | 0.0000 |
| `desconto_max2` | 32141 (100%) | 0.0000 |
| `preco_venda3` | 32141 (100%) | 0.0000 |
| `margem_lucro3` | 32141 (100%) | 0.0000 |
| `qtd_minimapv3` | 32141 (100%) | 0.0000 |
| `desconto_max3` | 32141 (100%) | 0.0000 |
| `preco_venda4` | 32141 (100%) | 0.0000 |
| `margem_lucro4` | 32141 (100%) | 0.0000 |
| `qtd_minimapv4` | 32141 (100%) | 0.0000 |
| `desconto_max4` | 32141 (100%) | 0.0000 |
| `preco_antigo` | 32141 (100%) | 0.0000 |
| `valor_frete` | 32141 (100%) | 0.0000 |
| `ipi` | 32141 (100%) | 0.0000 |
| `preco_promocao` | 32141 (100%) | 0.0000 |
| `comissao` | 32141 (100%) | 0.0000 |
| `comissao_valor` | 32141 (100%) | 0.0000 |
| `fidelidade_pontos` | 32141 (100%) | 0.0000 |
| `estoque` | 32141 (100%) | 0.0000 · 4.0000 · 21.0400 |
| `estoque_minimo` | 32141 (100%) | 0.0000 · 10.0000 |
| `estoque_max` | 32141 (100%) | 0.0000 |
| `estoque_tara` | 32141 (100%) | 0.0000 |
| `qtd_embalagem` | 32141 (100%) | 1.0000 |
| `peso_bruto` | 32141 (100%) | 0.0000 |
| `peso_liquido` | 32141 (100%) | 0.0000 · 5.0000 · 1.0000 |
| `tipo_produto` | 32141 (100%) | 'PRODUTO' |
| `observacoes` | 32141 (100%) | '\nPRODUTO DE MIGRACAO: 2026-03-26 16:05:56' |
| `rms_med` | 32141 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 32141 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 32141 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 32141 (100%) | 0.0000 |
| `comb_valorpartida` | 32141 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 32141 (100%) | 0.0000 |
| `med_podeatualizar` | 32141 (100%) | 'S' |
| `med_precovendafpop` | 32141 (100%) | 0.0000 |
| `med_margemfpop` | 32141 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 32141 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 32141 (100%) | 0.0000 |
| `med_apresentacaofpop` | 32141 (100%) | 0.0000 |
| `trib_issaliqsaida` | 32141 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 32141 (100%) | 0.0000 · 18.0000 · 25.0000 |
| `trib_icmsaliqredbasecalcsaida` | 32141 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 32141 (100%) | 0.0000 |
| `trib_ipisaida` | 32141 (100%) | '53' |
| `trib_ipialiqsaida` | 32141 (100%) | 0.0000 |
| `trib_pissaida` | 32141 (100%) | '07' |
| `trib_pisaliqsaida` | 32141 (100%) | 0.0000 |
| `trib_cofinssaida` | 32141 (100%) | '07' |
| `trib_cofinsaliqsaida` | 32141 (100%) | 0.0000 |
| `trib_genero` | 32141 (100%) | '20' · '34' · '16' |
| `trib_fatorunidade` | 32141 (100%) | 0.0000 |
| `pode_lerpeso` | 32135 (100%) | 'N' · 'S' |
| `ativo` | 32135 (100%) | '1' |
| `codigo_barras` | 31244 (97%) | '7892840227944' · '7896098900468' · '7896259411680' |
| `referencia` | 21328 (66%) | '7896098900468' · '4005808812899' · '7898229450231' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `trib_unidadetributavel`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 5.229 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5229 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5229 (100%) | 1 |
| `id_localestoque` | 5229 (100%) | 1 |
| `id_naturezaoperacao` | 5229 (100%) | 13 |
| `id_produto` | 5229 (100%) | 100010 · 100024 · 100040 |
| `id_usuario` | 5229 (100%) | 1 |
| `estoque_desejado` | 5229 (100%) | 4.0000 · 21.0400 · 38.0000 |
| `estoque_antigo` | 5229 (100%) | 0.0000 |
| `diferenca` | 5229 (100%) | 4.0000 · 21.0400 · 38.0000 |
| `data_hora` | 5229 (100%) | '2026-03-26 16:06:00' |
| `obs` | 5229 (100%) | 'MIGRACAO' |
| `status` | 5229 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 5.229 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5229 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5229 (100%) | 1 |
| `id_produto` | 5229 (100%) | 100010 · 100024 · 100040 |
| `id_localestoque` | 5229 (100%) | 1 |
| `quantidade` | 5229 (100%) | 4.0000 · 21.0400 · 38.0000 |
| `datahora_alteracao` | 5229 (100%) | '2026-03-26 16:06:00' |

### `estoque` — 5.229 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5229 (100%) | 1 · 2 · 3 |
| `id_empresa` | 5229 (100%) | 1 |
| `id_localestoque` | 5229 (100%) | 1 |
| `id_naturezaoperacao` | 5229 (100%) | 13 |
| `id_controle` | 5229 (100%) | 1 · 2 · 3 |
| `id_produto` | 5229 (100%) | 100010 · 100024 · 100040 |
| `quantidade` | 5229 (100%) | 4.0000 · 21.0400 · 38.0000 |
| `data_hora` | 5229 (100%) | '2026-03-26 16:06:00' |
| `operacao` | 5229 (100%) | 'E' |
| `tipo` | 5229 (100%) | 'AE' |
| `descricao_tipo` | 5229 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 5229 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `categoria` — 1.919 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1919 (100%) | 1 · 2 · 3 |
| `nome` | 1919 (100%) | 'PADRAO' · 'ABS SEMPRE LIVRE ADAPT C/ 8UN' · 'ABSO - TIP PORT DIAR - CAREFREE C/40UND' |
| `comissao` | 1919 (100%) | 0.0000 |
| `pode_gourmet` | 1919 (100%) | 'SIM' |
| `datahora_alteracao` | 1919 (100%) | '2025-10-06 08:30:33' · '2026-03-26 15:15:05' |
| `ativo` | 1919 (100%) | 1 |

### `grupotributacao` — 1.230 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1230 (100%) | 1 · 2 · 3 |
| `nome` | 1230 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 00000000 CST 300 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 1230 (100%) | 'PA' · 'PI' |
| `id_estado` | 1230 (100%) | 14 · 18 |
| `id_ncm` | 1230 (100%) | 1 · 2 · 3 |
| `id_cest` | 1230 (100%) | 1 · 169 · 170 |
| `id_cst` | 1230 (100%) | 14 · 15 · 20 |
| `id_cfop` | 1230 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 1230 (100%) | 414 |
| `id_cfop_devolucao` | 1230 (100%) | 23 |
| `id_cfop_transferencia` | 1230 (100%) | 311 |
| `ncm` | 1230 (100%) | '00000000' · '01012900' · '01019000' |
| `icms_saida_aliquota` | 1230 (100%) | 0.0000 · 25.0000 · 18.0000 |
| `icms_saida_aliquota_red_base_calc` | 1230 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 1230 (100%) | 0.0000 |
| `icms_pode_desonerado` | 1230 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 1230 (100%) | 0.0000 |
| `pis_saida` | 1230 (100%) | '07' |
| `pis_saida_aliquota` | 1230 (100%) | 0.0000 |
| `cofins_saida` | 1230 (100%) | '07' |
| `cofins_saida_aliquota` | 1230 (100%) | 0.0000 |
| `ipi_cst` | 1230 (100%) | '53' |
| `ipi_aliquota` | 1230 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 1230 (100%) | '999' |
| `preco_cmv` | 1230 (100%) | 0.0000 |
| `datahora_alteracao` | 1230 (100%) | '2025-10-06 08:30:33' · '2026-03-26 16:11:01' |
| `ativo` | 1230 (100%) | '1' |
| `genero` | 1229 (100%) | '00' · '01' · '02' |
| `icms_difererimento_aliquota` | 1229 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `ncm` — 1.128 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1128 (100%) | 1 · 2 · 3 |
| `codigo` | 1128 (100%) | '00000000' · '01012900' · '01019000' |
| `aliquota_nacional` | 1128 (100%) | 0.0000 |
| `aliquota_internacional` | 1128 (100%) | 0.0000 |
| `aliquota_estadual` | 1128 (100%) | 0.0000 |
| `aliquota_municipal` | 1128 (100%) | 0.0000 |
| `ativo` | 1128 (100%) | '1' |
| `descricao` | 1 (0%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' |
| `vigenciainicio` | 1 (0%) | '2022-03-20' |
| `vigenciafim` | 1 (0%) | '2022-04-30' |

_Sempre vazias:_ `ex`, `chave`, `versao`

### `cest` — 1.103 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1103 (100%) | 1 · 2 · 3 |
| `cest` | 1103 (100%) | '0000000' · '0107100' · '0107200' |
| `ncm` | 1103 (100%) | '00000000' · '85392' · '85442000' |
| `descricao` | 1101 (100%) | 'PADRAO' · 'Lampadas e tubos de incandescancia, exceto de raios ultravi · 'Cabos coaxiais e outros condutores elatricos coaxiais' |

### `fabricante` — 703 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 703 (100%) | 1 · 2 · 3 |
| `nome` | 703 (100%) | 'PADRAO' · '&JOY' · '3 CORACOES' |
| `datahora_alteracao` | 703 (100%) | '2025-10-06 08:30:33' · '2026-03-26 15:26:40' |
| `ativo` | 703 (100%) | '1' |

### `fornecedor` — 275 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 275 (100%) | 1 · 2 · 3 |
| `id_empresa` | 275 (100%) | 1 |
| `id_estado` | 275 (100%) | 14 · 18 |
| `id_cidade` | 275 (100%) | 184 · 848 |
| `tipo` | 275 (100%) | 'J' |
| `tipo_fornecedor` | 275 (100%) | 'SEL' · 'Outros' |
| `nome` | 275 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DATASYS AUTOMACAO COMERCIAL LTDA' |
| `razao_social` | 275 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DATASYS AUTOMACAO COMERCIAL LTDA' |
| `cnpj_cpf` | 275 (100%) | '00.000.000/0000-00' · '08.383.130/0001-62' · '12.069.761/0001-89' |
| `bairro` | 275 (100%) | 'SEM BAIRRO' · 'CENTRO' · 'CONDURU' |
| `fone` | 275 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 275 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 275 (100%) | '1' |
| `codigo` | 273 (99%) | '1' · '2' · '3' |
| `endereco` | 273 (99%) | 'TRAVESA JOAQUIM LEITAO 38' · 'RUA MIGUEL ARRAIS 26' · 'AVENIDA SENADOR HELVIDIO NUNES 0000' |
| `cep` | 273 (99%) | '64600072' · '64660000' · '64608330' |
| `obs` | 273 (99%) | 'TELEFONE-1: ()\nTELEFONE-2: ()\nMIGRACAO: 2026-03-26' · 'TELEFONE-1: (89)34224057\nTELEFONE-2: ()\nMIGRACAO: 2026-03 · 'TELEFONE-1: (85)31133608\nTELEFONE-2: ()\nMIGRACAO: 2026-03 |
| `ie` | 269 (98%) | '194611868' · '194078060' · '194528405' |
| `numero` | 258 (94%) | '38' · '26' · '0000' |
| `email_site` | 44 (16%) | 'faturamento@garradistribuidora.com' · 'chicodr8@hotmail.com' · 'carlosjeferson@outlook.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 48 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 48 (100%) | 1 · 2 · 3 |
| `descricao` | 48 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 48 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 48 (100%) | '2025-10-06 08:30:33' · '2026-03-26 15:24:37' |
| `ativo` | 48 (100%) | '1' |
| `nome` | 21 (44%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

