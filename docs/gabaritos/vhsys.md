# Gabarito — Vhsys

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `vhsys` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\VHSYS` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `SCRIPT EXCEL SIMPLES.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.552 |
| `produto` | 2.190 |
| `cest` | 1.250 |
| `cliente` | 44 |
| `unidade` | 36 |
| `cst` | 23 |
| `grupotributacao` | 2 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **14.100** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.552 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10552 (100%) | 1 · 2 · 3 |
| `codigo` | 10552 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 10552 (100%) | 13.4500 · 0.0000 · 14.5900 |
| `aliquota_internacional` | 10552 (100%) | 15.4500 · 16.7100 · 18.4500 |
| `aliquota_estadual` | 10552 (100%) | 19.5000 · 12.0000 · 7.0000 |
| `aliquota_municipal` | 10552 (100%) | 0.0000 |
| `ativo` | 10552 (100%) | '1' |
| `vigenciainicio` | 10549 (100%) | '2025-05-20' · '2022-03-20' |
| `vigenciafim` | 10549 (100%) | '2025-06-30' · '2022-04-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10015 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 484 (5%) | '01' · '02' · '03' |

### `produto` — 2.190 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2190 (100%) | 100000 · 100001 · 100002 |
| `nome` | 2190 (100%) | '51 ICE LIMAO' · 'ABACATE' · 'ABACAXI' |
| `descricao` | 2190 (100%) | '51 ICE LIMAO' · 'ABACATE' · 'ABACAXI' |
| `id_grupotributacao` | 2190 (100%) | 2 |
| `id_categoria` | 2190 (100%) | 1 |
| `id_cfop` | 2190 (100%) | 289 |
| `id_cst` | 2190 (100%) | 15 |
| `id_ncm` | 2190 (100%) | 1 |
| `id_cest` | 2190 (100%) | 1 |
| `id_fabricante` | 2190 (100%) | 1 |
| `id_fornecedor` | 2190 (100%) | 1 |
| `id_unidade` | 2190 (100%) | 1 |
| `id_subcategoria` | 2190 (100%) | 1 |
| `id_empresa` | 2190 (100%) | 1 |
| `pode_desconto` | 2190 (100%) | 'S' |
| `pode_fracionado` | 2190 (100%) | 'N' · 'S' |
| `pode_balanca` | 2190 (100%) | 'N' · 'S' |
| `pode_lote` | 2190 (100%) | 'N' |
| `pode_comissao` | 2190 (100%) | 'S' |
| `pode_lerpeso` | 2190 (100%) | 'N' |
| `pode_atualizarncm` | 2190 (100%) | 'S' |
| `pode_producao_propria` | 2190 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 2190 (100%) | '2025-11-06 15:37:42' |
| `datahora_alteracao` | 2190 (100%) | '2025-11-06 15:37:43' · '2025-11-06 15:50:59' · '2025-11-06 15:40:02' |
| `preco_compra` | 2190 (100%) | 4.9500 · 2.0000 · 6.1800 |
| `valor_compra` | 2190 (100%) | 4.9500 · 2.0000 · 6.1800 |
| `preco_custo` | 2190 (100%) | 4.9500 · 2.0000 · 6.1800 |
| `custo_medio` | 2190 (100%) | 0.0000 |
| `preco_pmc` | 2190 (100%) | 0.0000 |
| `preco_venda` | 2190 (100%) | 6.4900 · 3.9900 · 4.9900 |
| `margem_ideal` | 2190 (100%) | 0.0000 |
| `margem_lucro` | 2190 (100%) | 31.1100 · 99.5000 · 149.5000 |
| `desconto_max` | 2190 (100%) | 0.0000 |
| `preco_venda2` | 2190 (100%) | 0.0000 |
| `margem_lucro2` | 2190 (100%) | 0.0000 |
| `qtd_minimapv2` | 2190 (100%) | 0.0000 |
| `desconto_max2` | 2190 (100%) | 0.0000 |
| `preco_venda3` | 2190 (100%) | 0.0000 |
| `margem_lucro3` | 2190 (100%) | 0.0000 |
| `qtd_minimapv3` | 2190 (100%) | 0.0000 |
| `desconto_max3` | 2190 (100%) | 0.0000 |
| `preco_venda4` | 2190 (100%) | 0.0000 |
| `margem_lucro4` | 2190 (100%) | 0.0000 |
| `qtd_minimapv4` | 2190 (100%) | 0.0000 |
| `desconto_max4` | 2190 (100%) | 0.0000 |
| `preco_antigo` | 2190 (100%) | 0.0000 |
| `valor_frete` | 2190 (100%) | 0.0000 |
| `ipi` | 2190 (100%) | 0.0000 |
| `preco_promocao` | 2190 (100%) | 0.0000 |
| `comissao` | 2190 (100%) | 0.0000 |
| `comissao_valor` | 2190 (100%) | 0.0000 |
| `fidelidade_pontos` | 2190 (100%) | 0.0000 |
| `estoque` | 2190 (100%) | 0.0000 |
| `estoque_minimo` | 2190 (100%) | 0.0000 |
| `estoque_max` | 2190 (100%) | 0.0000 |
| `estoque_tara` | 2190 (100%) | 0.0000 |
| `qtd_embalagem` | 2190 (100%) | 1.0000 |
| `peso_bruto` | 2190 (100%) | 0.0000 |
| `peso_liquido` | 2190 (100%) | 0.0000 |
| `tipo_produto` | 2190 (100%) | 'PRODUTO' |
| `ativo` | 2190 (100%) | '1' |
| `observacoes` | 2190 (100%) | '\nPRODUTO DE MIGRACAO: 2025-11-06 15:38:05' |
| `rms_med` | 2190 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 2190 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 2190 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 2190 (100%) | 0.0000 |
| `comb_valorpartida` | 2190 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 2190 (100%) | 0.0000 |
| `med_podeatualizar` | 2190 (100%) | 'S' |
| `med_precovendafpop` | 2190 (100%) | 0.0000 |
| `med_margemfpop` | 2190 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 2190 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 2190 (100%) | 0.0000 |
| `med_apresentacaofpop` | 2190 (100%) | 0.0000 |
| `trib_issaliqsaida` | 2190 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 2190 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 2190 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 2190 (100%) | 0.0000 |
| `trib_ipisaida` | 2190 (100%) | '53' |
| `trib_ipialiqsaida` | 2190 (100%) | 0.0000 |
| `trib_pissaida` | 2190 (100%) | '07' |
| `trib_pisaliqsaida` | 2190 (100%) | 0.0000 |
| `trib_cofinssaida` | 2190 (100%) | '07' |
| `trib_cofinsaliqsaida` | 2190 (100%) | 0.0000 |
| `trib_genero` | 2190 (100%) | '00' |
| `trib_fatorunidade` | 2190 (100%) | 0.0000 |
| `codigo` | 1980 (90%) | '7896002110419Â ' · '000116' · '000103' |
| `codigo_barras` | 60 (3%) | '78912359' · '78912366' · '78930193' |
| `tipo_med` | 4 (0%) | ' ' |
| `tabela_med` | 4 (0%) | ' ' |
| `linha_med` | 4 (0%) | ' ' |
| `portaria_med` | 4 (0%) | ' ' |
| `med_classeterapeutica` | 4 (0%) | ' ' |
| `med_unidademedida` | 4 (0%) | ' ' |
| `med_usoprolongado` | 4 (0%) | ' ' |
| `trib_unidadetributavel` | 4 (0%) | ' ' |

_Sempre vazias:_ `referencia`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aÃ§o; esponjas para limpeza, polimento |

### `cliente` — 44 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 44 (100%) | '00000000000' · '33794919000153' · '44100065000184' |
| `ie_indicador` | 44 (100%) | '9' · '1' |
| `nome` | 44 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · '33.794.919 AMARILDO VALMORBIDA' |
| `numero` | 44 (100%) | 'SN' · '950' · '2820' |
| `limite_credito` | 44 (100%) | 0.0000 |
| `ativo` | 44 (100%) | '1' |
| `tipo` | 44 (100%) | 'F' · 'J' |
| `id_pais` | 44 (100%) | 34 |
| `id_estado` | 44 (100%) | 22 · 17 |
| `id_cidade` | 44 (100%) | 51 · 4287 |
| `id_estado2` | 44 (100%) | 22 · 17 |
| `id_cidade2` | 44 (100%) | 51 · 4287 |
| `id_empresa` | 44 (100%) | 1 |
| `renda_emp` | 44 (100%) | 0.0000 |
| `renda_conj` | 44 (100%) | 0.0000 |
| `data_cadastro` | 44 (100%) | '2019-09-25' · '2025-11-06' |
| `datahora_alteracao` | 44 (100%) | '2025-10-03 14:18:51' · '2025-11-06 15:37:37' · '2025-11-06 15:39:53' |
| `poupanca` | 44 (100%) | 0.0000 |
| `pode_aprazo` | 44 (100%) | 'S' |
| `pode_cartacobranca` | 44 (100%) | 'S' |
| `tabela_preco` | 44 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 44 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 44 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 44 (100%) | 0.0000 |
| `avalista_cpf` | 43 (98%) | '   .   .   -  ' |
| `avalista_fone` | 43 (98%) | '(  )    -    ' |
| `razao_social` | 42 (95%) | '33.794.919 AMARILDO VALMORBIDA' · '44.100.065 ELISANGELA RAFAELA MANSUR' · '46.186.324 ANA FLAVIA DA SILVA' |
| `endereco` | 42 (95%) | '11 R FRANCISCO ARCEGA' · 'RUA ANGELO GAI' · 'RODOVIA ENG DARCI GOMES DE MORAES' |
| `bairro` | 42 (95%) | 'COAPAR' · 'UMBARA' · 'PRAIA DE LESTE' |
| `obs` | 42 (95%) | 'Fone: Migrado VHS: 2025-11-06 15:17:58' · 'Fone: (47) 99657-4869Migrado VHS: 2025-11-06 15:17:58' · 'Fone: (41) 3212-4410Migrado VHS: 2025-11-06 15:17:58' |
| `cep` | 41 (93%) | '83280000' · '81940340' · '83255000' |
| `ie` | 28 (64%) | '9103220367' · '90880214 41' · '90930144 02' |
| `telefone` | 5 (11%) | '(47)99657-4869' · '(41)93212-4410' · '(41)99696-6496' |
| `sexo_adi` | 3 (7%) | ' ' |
| `estcivil_adi` | 3 (7%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+34)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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
| `uf` | 2 (100%) | 'PA' · 'PR' |
| `id_estado` | 2 (100%) | 14 · 17 |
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
| `datahora_alteracao` | 2 (100%) | '2025-10-03 14:18:51' · '2025-11-06 15:39:00' |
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
| `datahora_alteracao` | 1 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-03 14:18:51' |
| `ativo` | 1 (100%) | '1' |

