# Gabarito — Tibidar

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `tibidar` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\TIBIDAR` |
| Script de mapeamento | `LicenseKey.txt` |
| Script de mapeamento | `SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.510 |
| `produto` | 3.100 |
| `ajusteestoque` | 2.340 |
| `estoquesaldo` | 2.340 |
| `estoque` | 2.340 |
| `cest` | 1.194 |
| `cliente` | 1.016 |
| `grupotributacao` | 308 |
| `pagar` | 174 |
| `receber` | 160 |
| `fornecedor` | 95 |
| `unidade` | 63 |
| `cst` | 23 |
| `categoria` | 9 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **23.674** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.510 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10510 (100%) | 1 · 2 · 3 |
| `codigo` | 10510 (100%) | '00000000' · '25059000' · '25171000' |
| `aliquota_nacional` | 10510 (100%) | 13.4500 · 15.5000 · 13.9600 |
| `aliquota_internacional` | 10510 (100%) | 15.4500 · 16.8200 · 18.2300 |
| `aliquota_estadual` | 10510 (100%) | 15.0000 · 12.0000 · 23.0000 |
| `aliquota_municipal` | 10510 (100%) | 0.0000 |
| `ativo` | 10510 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10217 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '02' · '01' · '10' |

### `produto` — 3.100 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3100 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3100 (100%) | '1' · '2' · '3' |
| `nome` | 3100 (100%) | 'TIJOLOS 6 FUROS' · 'TIJOLOS 8 FUROS' · 'TELHA CANAL BB MENDES' |
| `descricao` | 3100 (100%) | 'TIJOLOS 6 FUROS' · 'TIJOLOS 8 FUROS' · 'TELHA CANAL BB MENDES' |
| `id_grupotributacao` | 3100 (100%) | 130 · 131 · 11 |
| `id_categoria` | 3100 (100%) | 4 · 1 · 8 |
| `id_cfop` | 3100 (100%) | 355 · 289 |
| `id_cst` | 3100 (100%) | 9 · 1 |
| `id_ncm` | 3100 (100%) | 122 · 123 · 7 |
| `id_cest` | 3100 (100%) | 54 · 55 · 17 |
| `id_fabricante` | 3100 (100%) | 1 |
| `id_fornecedor` | 3100 (100%) | 1 · 3 · 6 |
| `id_unidade` | 3100 (100%) | 1 · 21 · 9 |
| `id_subcategoria` | 3100 (100%) | 1 |
| `id_empresa` | 3100 (100%) | 1 |
| `pode_desconto` | 3100 (100%) | 'S' |
| `pode_fracionado` | 3100 (100%) | 'N' · 'S' |
| `pode_balanca` | 3100 (100%) | 'N' · 'S' |
| `pode_lote` | 3100 (100%) | 'N' |
| `pode_comissao` | 3100 (100%) | 'S' |
| `pode_lerpeso` | 3100 (100%) | 'N' |
| `pode_atualizarncm` | 3100 (100%) | 'S' |
| `pode_producao_propria` | 3100 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 3100 (100%) | '2026-02-23 17:16:31' |
| `datahora_alteracao` | 3100 (100%) | '2026-02-23 17:16:32' · '2026-02-23 17:17:51' |
| `preco_compra` | 3100 (100%) | 0.8000 · 1.0200 · 0.9600 |
| `valor_compra` | 3100 (100%) | 0.8000 · 1.0200 · 0.9600 |
| `preco_custo` | 3100 (100%) | 0.8000 · 1.0200 · 0.9600 |
| `custo_medio` | 3100 (100%) | 0.0000 |
| `preco_pmc` | 3100 (100%) | 0.0000 |
| `preco_venda` | 3100 (100%) | 1.0600 · 1.4200 · 1.5000 |
| `margem_ideal` | 3100 (100%) | 0.0000 |
| `margem_lucro` | 3100 (100%) | 32.5000 · 39.2200 · 56.2500 |
| `desconto_max` | 3100 (100%) | 0.0000 |
| `preco_venda2` | 3100 (100%) | 0.0000 · 0.7500 · 2.6000 |
| `margem_lucro2` | 3100 (100%) | 0.0000 · 69.9300 · 12.0000 |
| `qtd_minimapv2` | 3100 (100%) | 0.0000 |
| `desconto_max2` | 3100 (100%) | 0.0000 |
| `preco_venda3` | 3100 (100%) | 0.0000 |
| `margem_lucro3` | 3100 (100%) | 0.0000 |
| `qtd_minimapv3` | 3100 (100%) | 0.0000 |
| `desconto_max3` | 3100 (100%) | 0.0000 |
| `preco_venda4` | 3100 (100%) | 0.0000 |
| `margem_lucro4` | 3100 (100%) | 0.0000 |
| `qtd_minimapv4` | 3100 (100%) | 0.0000 |
| `desconto_max4` | 3100 (100%) | 0.0000 |
| `preco_antigo` | 3100 (100%) | 0.0000 |
| `valor_frete` | 3100 (100%) | 0.0000 |
| `ipi` | 3100 (100%) | 0.0000 |
| `preco_promocao` | 3100 (100%) | 0.0000 |
| `comissao` | 3100 (100%) | 0.0000 |
| `comissao_valor` | 3100 (100%) | 0.0000 |
| `fidelidade_pontos` | 3100 (100%) | 0.0000 |
| `estoque` | 3100 (100%) | 6250.0000 · 1185.0000 · 2443.0000 |
| `estoque_minimo` | 3100 (100%) | 0.0000 |
| `estoque_max` | 3100 (100%) | 0.0000 |
| `estoque_tara` | 3100 (100%) | 0.0000 |
| `qtd_embalagem` | 3100 (100%) | 1.0000 |
| `peso_bruto` | 3100 (100%) | 0.0000 |
| `peso_liquido` | 3100 (100%) | 0.0000 |
| `tipo_produto` | 3100 (100%) | 'PRODUTO' |
| `ativo` | 3100 (100%) | '1' |
| `observacoes` | 3100 (100%) | '\nPRODUTO DE MIGRACAO: 2026-02-23 17:16:56' |
| `rms_med` | 3100 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 3100 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 3100 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 3100 (100%) | 0.0000 |
| `comb_valorpartida` | 3100 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 3100 (100%) | 0.0000 |
| `med_podeatualizar` | 3100 (100%) | 'S' |
| `med_precovendafpop` | 3100 (100%) | 0.0000 |
| `med_margemfpop` | 3100 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 3100 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 3100 (100%) | 0.0000 |
| `med_apresentacaofpop` | 3100 (100%) | 0.0000 |
| `trib_issaliqsaida` | 3100 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 3100 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 3100 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 3100 (100%) | 0.0000 |
| `trib_ipisaida` | 3100 (100%) | '53' |
| `trib_ipialiqsaida` | 3100 (100%) | 0.0000 |
| `trib_pissaida` | 3100 (100%) | '07' |
| `trib_pisaliqsaida` | 3100 (100%) | 0.0000 |
| `trib_cofinssaida` | 3100 (100%) | '07' |
| `trib_cofinsaliqsaida` | 3100 (100%) | 0.0000 |
| `trib_genero` | 3100 (100%) | '69' · '25' · '73' |
| `trib_fatorunidade` | 3100 (100%) | 0.0000 |
| `codigo_barras` | 3074 (99%) | '1000000000016' · '1000000000023' · '1000000000030' |
| `referencia` | 2917 (94%) | '1' · '2' · '3' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 2.340 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2340 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2340 (100%) | 1 |
| `id_localestoque` | 2340 (100%) | 1 |
| `id_naturezaoperacao` | 2340 (100%) | 13 |
| `id_produto` | 2340 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 2340 (100%) | 1 |
| `estoque_desejado` | 2340 (100%) | 6250.0000 · 1185.0000 · 2443.0000 |
| `estoque_antigo` | 2340 (100%) | 0.0000 |
| `diferenca` | 2340 (100%) | 6250.0000 · 1185.0000 · 2443.0000 |
| `data_hora` | 2340 (100%) | '2026-02-23 17:16:57' |
| `obs` | 2340 (100%) | 'MIGRACAO' |
| `status` | 2340 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 2.340 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2340 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2340 (100%) | 1 |
| `id_produto` | 2340 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 2340 (100%) | 1 |
| `quantidade` | 2340 (100%) | 6250.0000 · 1185.0000 · 2443.0000 |
| `datahora_alteracao` | 2340 (100%) | '2026-02-23 17:16:57' |

### `estoque` — 2.340 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2340 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2340 (100%) | 1 |
| `id_localestoque` | 2340 (100%) | 1 |
| `id_naturezaoperacao` | 2340 (100%) | 13 |
| `id_controle` | 2340 (100%) | 1 · 2 · 3 |
| `id_produto` | 2340 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 2340 (100%) | 6250.0000 · 1185.0000 · 2443.0000 |
| `data_hora` | 2340 (100%) | '2026-02-23 17:16:57' |
| `operacao` | 2340 (100%) | 'E' |
| `tipo` | 2340 (100%) | 'AEC' |
| `descricao_tipo` | 2340 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2340 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.194 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1194 (100%) | 1 · 2 · 3 |
| `cest` | 1194 (100%) | '0000000' · '0000001' · '0100200' |
| `ncm` | 1194 (100%) | '00000000' · '3917' · '39263000' |
| `descricao` | 1191 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Frisos, decalques, molduras e acabamentos' |

### `cliente` — 1.016 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1016 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1016 (100%) | '9' · '1' |
| `nome` | 1016 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 1016 (100%) | 'SN' · 'KM 572' · '25A' |
| `limite_credito` | 1016 (100%) | 0.0000 |
| `ativo` | 1016 (100%) | '1' |
| `tipo` | 1016 (100%) | 'F' · 'J' |
| `id_pais` | 1016 (100%) | 34 |
| `id_estado` | 1016 (100%) | 22 · 10 |
| `id_cidade` | 1016 (100%) | 51 · 475 |
| `id_estado2` | 1016 (100%) | 22 · 10 |
| `id_cidade2` | 1016 (100%) | 51 · 475 |
| `id_empresa` | 1016 (100%) | 1 |
| `renda_emp` | 1016 (100%) | 0.0000 |
| `renda_conj` | 1016 (100%) | 0.0000 |
| `data_cadastro` | 1016 (100%) | '2019-09-25' · '2026-02-23' |
| `datahora_alteracao` | 1016 (100%) | '2025-10-06 08:30:33' · '2026-02-23 17:16:31' · '2026-02-23 17:17:39' |
| `poupanca` | 1016 (100%) | 0.0000 |
| `pode_aprazo` | 1016 (100%) | 'S' |
| `pode_cartacobranca` | 1016 (100%) | 'S' |
| `tabela_preco` | 1016 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1016 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1016 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 1016 (100%) | 0.0000 |
| `avalista_cpf` | 1015 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1015 (100%) | '(  )    -    ' |
| `razao_social` | 1014 (100%) | 'CONSUMIDOR FINAL' · 'SPAL INDUSTRIA BRASILEIRA DE BEBIDAS S/A' · 'WESSEL NIEMYER CARVALHO MARINHO' |
| `numero_cartao` | 1014 (100%) | '1' · '4' · '5' |
| `cpf_cnpj` | 1013 (100%) | '00000000000' · '61186888009301' · '05697633394' |
| `endereco` | 1013 (100%) | 'RODOVIA BR 040' · '1 TRAVESSA SAO JOSE' · 'RUA SAO JOSE' |
| `cep` | 1013 (100%) | '35450000' · '65056539' · '65590000' |
| `bairro` | 1013 (100%) | 'DISTRITO INDUSTRIAL' · 'VILA BRASILÂ ' · 'AMAPA' |
| `telefone` | 923 (91%) | '(98)98787-0186' · '(98)98587-6820' · '(98)98418-9586' |
| `referencia` | 640 (63%) | 'AGUA LIMPA' · 'CASA' · 'ANTES DA PONTE . PROX O BAR DA LEVADA' |
| `tel_comercial` | 46 (5%) | '(11)92102-5500' · '(98)99999-9999' · '(98)99603-7873' |
| `fax` | 40 (4%) | '(98)98713-8783' · '(98)99216-1304' · '(98)98576-9503' |
| `email_adi` | 33 (3%) | 'fiscal@kof.com.mx' · 'rodrigo.slm@hotmail.com' · 'fiscal.mnem@adventistas.org' |
| `ie` | 26 (3%) | '2611951302854' · '121019373' · '124655602' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+30)_

### `grupotributacao` — 308 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 308 (100%) | 1 · 2 · 3 |
| `nome` | 308 (100%) | 'GRUPO PADRAO' · 'NCM 25059000 CST 00 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 · 'NCM 25059000 CST 60 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 |
| `uf` | 308 (100%) | 'PA' · 'MA' |
| `id_estado` | 308 (100%) | 14 · 10 |
| `id_ncm` | 308 (100%) | 1 · 2 · 3 |
| `id_cest` | 308 (100%) | 1 · 44 · 37 |
| `id_cst` | 308 (100%) | 14 · 1 · 9 |
| `id_cfop` | 308 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 308 (100%) | 414 |
| `id_cfop_devolucao` | 308 (100%) | 23 |
| `id_cfop_transferencia` | 308 (100%) | 311 |
| `ncm` | 308 (100%) | '00000000' · '25059000' · '25171000' |
| `icms_saida_aliquota` | 308 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 308 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 308 (100%) | 0.0000 |
| `icms_pode_desonerado` | 308 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 308 (100%) | 0.0000 |
| `pis_saida` | 308 (100%) | '07' |
| `pis_saida_aliquota` | 308 (100%) | 0.0000 |
| `cofins_saida` | 308 (100%) | '07' |
| `cofins_saida_aliquota` | 308 (100%) | 0.0000 |
| `ipi_cst` | 308 (100%) | '53' |
| `ipi_aliquota` | 308 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 308 (100%) | '999' |
| `preco_cmv` | 308 (100%) | 0.0000 |
| `datahora_alteracao` | 308 (100%) | '2025-10-06 08:30:33' · '2026-02-23 17:17:12' |
| `ativo` | 308 (100%) | '1' |
| `genero` | 307 (100%) | '25' · '27' · '28' |
| `icms_difererimento_aliquota` | 307 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `pagar` — 174 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 174 (100%) | 1 · 2 · 3 |
| `id_usuario` | 174 (100%) | 1 |
| `id_empresa` | 174 (100%) | 1 |
| `id_pagamento` | 174 (100%) | 46 |
| `id_planocontas` | 174 (100%) | 108 |
| `id_fornecedor` | 174 (100%) | 38 · 9 · 4 |
| `id_contamovimento` | 174 (100%) | 1 |
| `tipo` | 174 (100%) | 'FP' |
| `status` | 174 (100%) | 'CA' |
| `lancamento` | 174 (100%) | '2025-09-26' · '2025-10-23' · '2025-11-05' |
| `emissao` | 174 (100%) | '2025-09-26 00:00:00' · '2025-10-23 00:00:00' · '2025-11-05 00:00:00' |
| `vencimento` | 174 (100%) | '2026-02-19' · '2026-03-19' · '2026-04-19' |
| `parcela` | 174 (100%) | '1/1' |
| `valor_original` | 174 (100%) | 2000.0000 · 1721.9000 · 1182.7100 |
| `valor` | 174 (100%) | 2000.0000 · 1721.9000 · 1182.7100 |
| `valor_desc` | 174 (100%) | 0.0000 |
| `valor_pag` | 174 (100%) | 0.0000 |
| `juros_pag` | 174 (100%) | 0.0000 |
| `multa_pag` | 174 (100%) | 0.0000 |
| `multa` | 174 (100%) | 0.0000 |
| `juros` | 174 (100%) | 0.0000 |
| `valor_arec` | 174 (100%) | 0.0000 |
| `obs` | 174 (100%) | 'MIGRACAO TIBIDAR:  2026-02-23 17:18:28' |
| `documento` | 57 (33%) | '004' · '005' · '003' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `receber` — 160 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 160 (100%) | 1 · 2 · 3 |
| `id_empresa` | 160 (100%) | 1 |
| `id_cliente` | 160 (100%) | 486 · 234 · 242 |
| `id_usuario` | 160 (100%) | 1 |
| `id_cobrador` | 160 (100%) | 1 |
| `id_vendedor` | 160 (100%) | 1 |
| `id_operador` | 160 (100%) | 1 |
| `id_pagamento` | 160 (100%) | 6 |
| `id_planocontas` | 160 (100%) | 29 |
| `id_contamovimento` | 160 (100%) | 1 |
| `id_convenio` | 160 (100%) | 1 |
| `tipo` | 160 (100%) | 'FD' |
| `status` | 160 (100%) | 'CA' |
| `documento` | 160 (100%) | '00' |
| `lancamento` | 160 (100%) | '2024-11-26' · '2025-02-07' · '2025-02-10' |
| `emissao` | 160 (100%) | '2024-11-26 17:18:24' · '2025-02-07 17:18:24' · '2025-02-10 17:18:24' |
| `vencimento` | 160 (100%) | '2024-12-06' · '2025-02-12' · '2025-02-11' |
| `parcela` | 160 (100%) | '1/1' |
| `valor_original` | 160 (100%) | 12.0000 · 175.0000 · 238.0000 |
| `valor_rec` | 160 (100%) | 0.0000 |
| `juros_rec` | 160 (100%) | 0.0000 |
| `multa_rec` | 160 (100%) | 0.0000 |
| `retencao_rec` | 160 (100%) | 0.0000 |
| `valor_arec` | 160 (100%) | 0.0000 |
| `valor_desconto` | 160 (100%) | 0.0000 |
| `obs` | 160 (100%) | 'MIGRACAO TIBIDAR: 2026-02-23 17:18:24' |
| `n_documento` | 158 (99%) | '6312/1' · '8424/1' · '8495/1' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `fornecedor` — 95 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 95 (100%) | 1 · 2 · 3 |
| `id_empresa` | 95 (100%) | 1 |
| `id_estado` | 95 (100%) | 14 · 10 |
| `id_cidade` | 95 (100%) | 184 · 475 |
| `tipo` | 95 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 95 (100%) | 'SEL' · 'Outros' |
| `nome` | 95 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BARTOFIL - FILIAL TIMON' |
| `razao_social` | 95 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'BARTOFIL DISTRIBUIDORA SA' |
| `bairro` | 95 (100%) | 'SEM BAIRRO' · 'PARQUE PIAUI' · 'PEDRINHAS' |
| `fone` | 95 (100%) | '(  )     -   ' · '(86)93229-4999' · '(98)92106-7373' |
| `fax` | 95 (100%) | '(  )     -   ' · '(  )     -    ' · '(98)99132-8605' |
| `ativo` | 95 (100%) | '1' |
| `cnpj_cpf` | 94 (99%) | '00.000.000/0000-00' · '23.797.376/0011-46' · '05.300.197/0001-06' |
| `codigo` | 93 (98%) | 2 · 3 · 5 |
| `endereco` | 93 (98%) | 'RUA DEZENOVE' · 'AV. ENGENHEIRO EMILIANO MACIEIRA, KM15' · '1 TRAVESSA SAO JOSE' |
| `cep` | 93 (98%) | '65630000' · '65095603' · '65056539' |
| `numero` | 91 (96%) | '02299' · '05' · '25A' |
| `ie` | 37 (39%) | '122777921' · '122042654' · '083289587' |

_Sempre vazias:_ `id_planocontas`, `email_site`, `obs`

### `unidade` — 63 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 63 (100%) | 1 · 2 · 3 |
| `descricao` | 63 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 63 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 63 (100%) | '2025-10-06 08:30:33' · '2026-02-23 16:51:52' |
| `ativo` | 63 (100%) | '1' |
| `nome` | 21 (33%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `categoria` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'PADRAO' · 'ACABAMENTO' · 'ELETRICO' |
| `comissao` | 9 (100%) | 0.0000 |
| `pode_gourmet` | 9 (100%) | 'SIM' |
| `datahora_alteracao` | 9 (100%) | '2025-10-06 08:30:33' · '2026-02-23 16:51:48' |
| `ativo` | 9 (100%) | 1 |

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

