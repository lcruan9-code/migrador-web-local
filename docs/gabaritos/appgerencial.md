# Gabarito — APP Gerencial

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `appgerencial` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\APP GERENCIAL` |
| Script de mapeamento | `1 - SCRIPT .txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 21.043 |
| `cest` | 1.250 |
| `produto` | 498 |
| `ajusteestoque` | 286 |
| `estoquesaldo` | 286 |
| `estoque` | 286 |
| `receber` | 249 |
| `cliente` | 163 |
| `grupotributacao` | 69 |
| `unidade` | 45 |
| `fornecedor` | 34 |
| `pagar` | 28 |
| `cst` | 23 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **24.263** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 21.043 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21043 (100%) | 1 · 2 · 3 |
| `codigo` | 21043 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 21043 (100%) | 0.0000 |
| `aliquota_internacional` | 21043 (100%) | 0.0000 |
| `aliquota_estadual` | 21043 (100%) | 0.0000 |
| `aliquota_municipal` | 21043 (100%) | 0.0000 |
| `ativo` | 21043 (100%) | '1' |
| `descricao` | 9914 (47%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `vigenciainicio` | 9914 (47%) | '2022-03-20' · '2023-01-01' |
| `vigenciafim` | 9897 (47%) | '2022-04-30' |
| `ex` | 408 (2%) | '01' · '02' · '03' |

_Sempre vazias:_ `chave`, `versao`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `produto` — 498 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 498 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 498 (100%) | '000001' · '000002' · '000003' |
| `nome` | 498 (100%) | 'SKOL PILSEN MULT PACK 269 UNIDADE' · 'CX SKOL PILSEN MULT PACK 15UN 269ML ATC' · 'IMPERIO GOLD 210ML LONG NECK' |
| `id_grupotributacao` | 498 (100%) | 35 · 48 · 67 |
| `id_categoria` | 498 (100%) | 1 |
| `id_cfop` | 498 (100%) | 355 · 289 |
| `id_cst` | 498 (100%) | 22 · 15 |
| `id_ncm` | 498 (100%) | 1254 · 1330 · 10401 |
| `id_cest` | 498 (100%) | 1 · 850 · 1174 |
| `id_fabricante` | 498 (100%) | 1 |
| `id_fornecedor` | 498 (100%) | 5 · 9 · 1 |
| `id_unidade` | 498 (100%) | 45 · 1 · 27 |
| `id_subcategoria` | 498 (100%) | 1 |
| `id_empresa` | 498 (100%) | 1 |
| `pode_desconto` | 498 (100%) | 'S' |
| `pode_fracionado` | 498 (100%) | 'N' · 'S' |
| `pode_balanca` | 498 (100%) | 'N' · 'S' |
| `pode_lote` | 498 (100%) | 'N' |
| `pode_comissao` | 498 (100%) | 'S' |
| `pode_lerpeso` | 498 (100%) | 'N' |
| `pode_atualizarncm` | 498 (100%) | 'S' |
| `pode_producao_propria` | 498 (100%) | 'n' |
| `datahora_cadastro` | 498 (100%) | '2026-03-26 09:07:27' |
| `datahora_alteracao` | 498 (100%) | '2026-03-26 09:07:27' |
| `preco_compra` | 498 (100%) | 2.4300 · 36.4700 · 3.8300 |
| `valor_compra` | 498 (100%) | 2.4300 · 36.4700 · 3.8300 |
| `preco_custo` | 498 (100%) | 2.4300 · 36.4700 · 3.8300 |
| `custo_medio` | 498 (100%) | 0.0000 |
| `preco_pmc` | 498 (100%) | 0.0000 |
| `preco_venda` | 498 (100%) | 4.0000 · 39.5000 · 6.0000 |
| `margem_ideal` | 498 (100%) | 0.0000 |
| `margem_lucro` | 498 (100%) | 64.6100 · 8.3100 · 56.6600 |
| `desconto_max` | 498 (100%) | 0.0000 |
| `preco_venda2` | 498 (100%) | 0.0000 |
| `margem_lucro2` | 498 (100%) | 0.0000 |
| `qtd_minimapv2` | 498 (100%) | 0.0000 |
| `desconto_max2` | 498 (100%) | 0.0000 |
| `preco_venda3` | 498 (100%) | 0.0000 |
| `margem_lucro3` | 498 (100%) | 0.0000 |
| `qtd_minimapv3` | 498 (100%) | 0.0000 |
| `desconto_max3` | 498 (100%) | 0.0000 |
| `preco_venda4` | 498 (100%) | 0.0000 |
| `margem_lucro4` | 498 (100%) | 0.0000 |
| `qtd_minimapv4` | 498 (100%) | 0.0000 |
| `desconto_max4` | 498 (100%) | 0.0000 |
| `preco_antigo` | 498 (100%) | 0.0000 |
| `valor_frete` | 498 (100%) | 0.0000 |
| `ipi` | 498 (100%) | 0.0000 |
| `preco_promocao` | 498 (100%) | 0.0000 |
| `comissao` | 498 (100%) | 0.0000 |
| `comissao_valor` | 498 (100%) | 0.0000 |
| `fidelidade_pontos` | 498 (100%) | 0.0000 |
| `estoque` | 498 (100%) | 17076.0000 · 0.0000 · 1264.0000 |
| `estoque_minimo` | 498 (100%) | 0.0000 |
| `estoque_max` | 498 (100%) | 0.0000 |
| `estoque_tara` | 498 (100%) | 0.0000 |
| `qtd_embalagem` | 498 (100%) | 1.0000 |
| `peso_bruto` | 498 (100%) | 0.0000 |
| `peso_liquido` | 498 (100%) | 0.0000 |
| `tipo_produto` | 498 (100%) | 'PRODUTO' |
| `ativo` | 498 (100%) | '1' |
| `observacoes` | 498 (100%) | '\nPRODUTO DE MIGRACAO: 2026-03-26 09:12:19' |
| `rms_med` | 498 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 498 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 498 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 498 (100%) | 0.0000 |
| `comb_valorpartida` | 498 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 498 (100%) | 0.0000 |
| `med_podeatualizar` | 498 (100%) | 'S' |
| `med_precovendafpop` | 498 (100%) | 0.0000 |
| `med_margemfpop` | 498 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 498 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 498 (100%) | 0.0000 |
| `med_apresentacaofpop` | 498 (100%) | 0.0000 |
| `trib_issaliqsaida` | 498 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 498 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 498 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 498 (100%) | 0.0000 |
| `trib_ipisaida` | 498 (100%) | '53' |
| `trib_ipialiqsaida` | 498 (100%) | 0.0000 |
| `trib_pissaida` | 498 (100%) | '07' |
| `trib_pisaliqsaida` | 498 (100%) | 0.0000 |
| `trib_cofinssaida` | 498 (100%) | '07' |
| `trib_cofinsaliqsaida` | 498 (100%) | 0.0000 |
| `trib_genero` | 498 (100%) | '22' · '24' · '96' |
| `trib_fatorunidade` | 498 (100%) | 0.0000 |
| `codigo_barras` | 335 (67%) | '7898915949162' · '7891028603631' · '78944480' |
| `referencia` | 172 (35%) | 'skol unidade lata' · 'R10208002' · 'R10201996' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `trib_unidadetributavel`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 286 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 286 (100%) | 1 · 2 · 3 |
| `id_empresa` | 286 (100%) | 1 |
| `id_localestoque` | 286 (100%) | 1 |
| `id_naturezaoperacao` | 286 (100%) | 13 |
| `id_produto` | 286 (100%) | 100000 · 100002 · 100005 |
| `id_usuario` | 286 (100%) | 1 |
| `estoque_desejado` | 286 (100%) | 17076.0000 · 1264.0000 · 866.0000 |
| `estoque_antigo` | 286 (100%) | 0.0000 |
| `diferenca` | 286 (100%) | 17076.0000 · 1264.0000 · 866.0000 |
| `data_hora` | 286 (100%) | '2026-03-26 09:12:19' |
| `obs` | 286 (100%) | 'MIGRACAO' |
| `status` | 286 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 286 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 286 (100%) | 1 · 2 · 3 |
| `id_empresa` | 286 (100%) | 1 |
| `id_produto` | 286 (100%) | 100000 · 100002 · 100005 |
| `id_localestoque` | 286 (100%) | 1 |
| `quantidade` | 286 (100%) | 17076.0000 · 1264.0000 · 866.0000 |
| `datahora_alteracao` | 286 (100%) | '2026-03-26 09:12:19' |

### `estoque` — 286 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 286 (100%) | 1 · 2 · 3 |
| `id_empresa` | 286 (100%) | 1 |
| `id_localestoque` | 286 (100%) | 1 |
| `id_naturezaoperacao` | 286 (100%) | 13 |
| `id_controle` | 286 (100%) | 1 · 2 · 3 |
| `id_produto` | 286 (100%) | 100000 · 100002 · 100005 |
| `quantidade` | 286 (100%) | 17076.0000 · 1264.0000 · 866.0000 |
| `data_hora` | 286 (100%) | '2026-03-26 09:12:19' |
| `operacao` | 286 (100%) | 'E' |
| `tipo` | 286 (100%) | 'AE' |
| `descricao_tipo` | 286 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 286 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `receber` — 249 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 249 (100%) | 1 · 2 · 3 |
| `id_empresa` | 249 (100%) | 1 |
| `id_cliente` | 249 (100%) | 29 · 14 · 17 |
| `id_usuario` | 249 (100%) | 1 |
| `id_cobrador` | 249 (100%) | 1 |
| `id_vendedor` | 249 (100%) | 1 |
| `id_operador` | 249 (100%) | 1 |
| `id_pagamento` | 249 (100%) | 6 |
| `id_planocontas` | 249 (100%) | 29 |
| `id_contamovimento` | 249 (100%) | 1 |
| `id_convenio` | 249 (100%) | 1 |
| `tipo` | 249 (100%) | 'FD' |
| `status` | 249 (100%) | 'CA' |
| `documento` | 249 (100%) | '00' |
| `n_documento` | 249 (100%) | 'VEN000789/01' · 'VEN000882/01' · 'VEN000983/01' |
| `lancamento` | 249 (100%) | '2025-05-24' · '2025-05-25' · '2025-05-26' |
| `emissao` | 249 (100%) | '2025-05-24 09:02:48' · '2025-05-25 09:02:48' · '2025-05-26 09:02:48' |
| `vencimento` | 249 (100%) | '2025-06-23' · '2025-06-24' · '2025-06-25' |
| `parcela` | 249 (100%) | '1/1' |
| `valor_original` | 249 (100%) | 131.0000 · 38.0000 · 330.0000 |
| `valor_rec` | 249 (100%) | 0.0000 |
| `juros_rec` | 249 (100%) | 0.0000 |
| `multa_rec` | 249 (100%) | 0.0000 |
| `retencao_rec` | 249 (100%) | 0.0000 |
| `valor_arec` | 249 (100%) | 0.0000 |
| `valor_desconto` | 249 (100%) | 0.0000 |
| `obs` | 249 (100%) | 'MIGRACAO APP GERENCIAL: \nValor recebido antes: R$100\n2026 · 'MIGRACAO APP GERENCIAL: \nValor recebido antes: R$30\n2026- · 'MIGRACAO APP GERENCIAL: \nValor recebido antes: R$50\n2026- |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cliente` — 163 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 163 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 163 (100%) | '9' · '1' |
| `nome` | 163 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'FORNECEDOR' |
| `limite_credito` | 163 (100%) | 0.0000 |
| `ativo` | 163 (100%) | '1' |
| `tipo` | 163 (100%) | 'F' · 'J' |
| `id_pais` | 163 (100%) | 34 |
| `id_estado` | 163 (100%) | 22 · 14 · 11 |
| `id_cidade` | 163 (100%) | 51 · 248 · 280 |
| `id_estado2` | 163 (100%) | 22 · 14 · 11 |
| `id_cidade2` | 163 (100%) | 51 · 248 · 280 |
| `id_empresa` | 163 (100%) | 1 |
| `renda_emp` | 163 (100%) | 0.0000 |
| `renda_conj` | 163 (100%) | 0.0000 |
| `data_cadastro` | 163 (100%) | '2019-09-25' · '2026-03-26' |
| `datahora_alteracao` | 163 (100%) | '2025-10-06 08:30:33' · '2026-03-26 09:10:27' |
| `poupanca` | 163 (100%) | 0.0000 |
| `pode_aprazo` | 163 (100%) | 'S' |
| `pode_cartacobranca` | 163 (100%) | 'S' |
| `tabela_preco` | 163 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 163 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 163 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 163 (100%) | '   .   .   -  ' |
| `avalista_fone` | 163 (100%) | '(  )    -    ' |
| `avalista_renda` | 163 (100%) | 0.0000 |
| `razao_social` | 161 (99%) | 'FORNECEDOR PADRAO' · 'DARO FIRMA' · 'SOUZA CRUZ LTDA.' |
| `obs` | 161 (99%) | 'TELEFONE: \nCELULAR: \nFAX: ' · 'TELEFONE: 00 7232-2210\nCELULAR: \nFAX: ' · 'TELEFONE: (94) 3324-1178\nCELULAR: \nFAX: ' |
| `numero_cartao` | 161 (99%) | '6' · '7' · '8' |
| `numero` | 159 (98%) | 'SN' · '546' · '2080' |
| `endereco` | 81 (50%) | 'RUA RIO DO OURO' · 'AVENIDA PERIMETRAL' · 'RODOVIA ERNESTO ACYOLI' |
| `bairro` | 79 (48%) | 'LIBERADADE' · 'SUDAM I' · 'APARECIDA' |
| `cep` | 65 (40%) | '68501350' · '68374276' · '68371441' |
| `cpf_cnpj` | 61 (37%) | '00000000000' · '33009911020911' · '07700426000288' |
| `telefone` | 51 (31%) | '(00)97232-2210' · '(94)93324-1178' · '(94)93321-5059' |
| `ie` | 27 (17%) | '152651802' · '153599600' · '155878921' |
| `sexo_adi` | 2 (1%) | ' ' |
| `estcivil_adi` | 2 (1%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `grupotributacao` — 69 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 69 (100%) | 1 · 2 · 3 |
| `nome` | 69 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 00000000 CST 500 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 69 (100%) | 'PA' |
| `id_estado` | 69 (100%) | 14 |
| `id_ncm` | 69 (100%) | 1 · 466 · 1023 |
| `id_cest` | 69 (100%) | 1 · 704 · 850 |
| `id_cst` | 69 (100%) | 14 · 15 · 22 |
| `id_cfop` | 69 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 69 (100%) | 414 |
| `id_cfop_devolucao` | 69 (100%) | 23 |
| `id_cfop_transferencia` | 69 (100%) | 311 |
| `ncm` | 69 (100%) | '00000000' · '04029900' · '16010000' |
| `icms_saida_aliquota` | 69 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 69 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 69 (100%) | 0.0000 |
| `icms_pode_desonerado` | 69 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 69 (100%) | 0.0000 |
| `pis_saida` | 69 (100%) | '07' |
| `pis_saida_aliquota` | 69 (100%) | 0.0000 |
| `cofins_saida` | 69 (100%) | '07' |
| `cofins_saida_aliquota` | 69 (100%) | 0.0000 |
| `ipi_cst` | 69 (100%) | '53' |
| `ipi_aliquota` | 69 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 69 (100%) | '999' |
| `preco_cmv` | 69 (100%) | 0.0000 |
| `datahora_alteracao` | 69 (100%) | '2025-10-06 08:30:33' · '2026-03-26 09:08:30' |
| `ativo` | 69 (100%) | '1' |
| `genero` | 68 (99%) | '00' · '04' · '16' |
| `icms_difererimento_aliquota` | 68 (99%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `unidade` — 45 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45 (100%) | 1 · 2 · 3 |
| `descricao` | 45 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 45 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 45 (100%) | '2025-10-06 08:30:33' · '2026-03-25 17:46:34' |
| `ativo` | 45 (100%) | '1' |
| `nome` | 21 (47%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 34 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 34 (100%) | 1 · 2 · 3 |
| `id_empresa` | 34 (100%) | 1 |
| `id_estado` | 34 (100%) | 14 · 11 · 4 |
| `id_cidade` | 34 (100%) | 184 · 248 · 280 |
| `tipo` | 34 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 34 (100%) | 'SEL' · 'Outros' |
| `nome` | 34 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR' |
| `razao_social` | 34 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FORNECEDOR PADRAO' |
| `fone` | 34 (100%) | '(  )     -   ' · '(  )     -    ' · '00 7232-2210' |
| `fax` | 34 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 34 (100%) | '1' |
| `codigo` | 32 (94%) | '6' · '8' · '9' |
| `obs` | 32 (94%) | 'TELEFONE: \nCELULAR: \nFAX: ' |
| `bairro` | 27 (79%) | 'SEM BAIRRO' · 'LIBERADADE' · 'SUDAM I' |
| `cnpj_cpf` | 26 (76%) | '00.000.000/0000-00' · '33.009.911/0209-11' · '07.700.426/0002-88' |
| `endereco` | 25 (74%) | 'RUA RIO DO OURO' · 'AVENIDAPERIMETRAL' · 'RODOVIAERNESTOACYOLI' |
| `cep` | 25 (74%) | '68501350' · '68374276' · '68371441' |
| `numero` | 21 (62%) | '546' · '2080' · 'S N' |
| `ie` | 11 (32%) | '152651802' · '153599600' · '155878921' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `pagar` — 28 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 28 (100%) | 1 · 2 · 3 |
| `id_usuario` | 28 (100%) | 1 |
| `id_empresa` | 28 (100%) | 1 |
| `id_pagamento` | 28 (100%) | 46 |
| `id_planocontas` | 28 (100%) | 108 |
| `id_fornecedor` | 28 (100%) | 15 · 5 · 4 |
| `id_contamovimento` | 28 (100%) | 1 |
| `tipo` | 28 (100%) | 'FP' |
| `status` | 28 (100%) | 'CA' |
| `documento` | 28 (100%) | 'NF24313691/01' · 'NF24347853/02' · 'NF963625/01' |
| `lancamento` | 28 (100%) | '2026-03-26' |
| `emissao` | 28 (100%) | '2026-03-20 00:00:00' · '2026-04-10 00:00:00' · '2026-03-24 00:00:00' |
| `vencimento` | 28 (100%) | '2026-03-20' · '2026-04-10' · '2026-03-24' |
| `parcela` | 28 (100%) | '1/1' |
| `valor_original` | 28 (100%) | 923.8500 · 685.5100 · 56352.1500 |
| `valor` | 28 (100%) | 923.8500 · 685.5100 · 56352.1500 |
| `valor_desc` | 28 (100%) | 0.0000 |
| `valor_pag` | 28 (100%) | 0.0000 |
| `juros_pag` | 28 (100%) | 0.0000 |
| `multa_pag` | 28 (100%) | 0.0000 |
| `multa` | 28 (100%) | 0.0000 |
| `juros` | 28 (100%) | 0.0000 |
| `valor_arec` | 28 (100%) | 0.0000 |
| `obs` | 28 (100%) | 'MIGRACAO APP GERENCIAL:  2026-03-26 09:12:12' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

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

