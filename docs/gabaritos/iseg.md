# Gabarito — ISEG

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `iseg` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ISEG` |
| Script de mapeamento | `SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.513 |
| `produto` | 2.079 |
| `cest` | 1.228 |
| `receber` | 1.153 |
| `cliente` | 482 |
| `grupotributacao` | 205 |
| `unidade` | 39 |
| `fornecedor` | 37 |
| `cst` | 23 |
| `pagar` | 16 |
| `categoria` | 14 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **15.791** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.513 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10513 (100%) | 1 · 2 · 3 |
| `codigo` | 10513 (100%) | '00000000' · '13019090' · '25051000' |
| `aliquota_nacional` | 10513 (100%) | 13.4500 · 14.9600 · 13.6300 |
| `aliquota_internacional` | 10513 (100%) | 15.4500 · 16.3700 · 15.9300 |
| `aliquota_estadual` | 10513 (100%) | 18.0000 · 12.0000 · 25.0000 |
| `aliquota_municipal` | 10513 (100%) | 0.0000 |
| `ativo` | 10513 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10375 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '10' · '03' |

### `produto` — 2.079 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2079 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 2079 (100%) | '1' · '3' · '4' |
| `id_grupotributacao` | 2079 (100%) | 140 · 128 · 3 |
| `id_categoria` | 2079 (100%) | 14 · 6 · 3 |
| `id_cfop` | 2079 (100%) | 355 · 289 |
| `id_cst` | 2079 (100%) | 22 · 15 |
| `id_ncm` | 2079 (100%) | 93 · 87 · 3 |
| `id_cest` | 2079 (100%) | 19 · 14 · 1 |
| `id_fabricante` | 2079 (100%) | 1 |
| `id_fornecedor` | 2079 (100%) | 1 · 10 · 14 |
| `id_unidade` | 2079 (100%) | 1 · 39 · 10 |
| `id_subcategoria` | 2079 (100%) | 1 |
| `id_empresa` | 2079 (100%) | 1 |
| `pode_desconto` | 2079 (100%) | 'S' |
| `pode_fracionado` | 2079 (100%) | 'N' · 'S' |
| `pode_balanca` | 2079 (100%) | 'N' · 'S' |
| `pode_lote` | 2079 (100%) | 'N' |
| `pode_comissao` | 2079 (100%) | 'S' |
| `pode_lerpeso` | 2079 (100%) | 'N' |
| `pode_atualizarncm` | 2079 (100%) | 'S' |
| `pode_producao_propria` | 2079 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 2079 (100%) | '2025-10-28 15:06:33' |
| `datahora_alteracao` | 2079 (100%) | '2025-10-28 15:06:34' · '2025-10-28 15:10:49' · '2025-10-28 15:10:35' |
| `preco_compra` | 2079 (100%) | 40.9300 · 23.0000 · 17.5100 |
| `valor_compra` | 2079 (100%) | 40.9300 · 23.0000 · 17.5100 |
| `preco_custo` | 2079 (100%) | 40.9300 · 23.0000 · 17.5100 |
| `custo_medio` | 2079 (100%) | 0.0000 |
| `preco_pmc` | 2079 (100%) | 0.0000 |
| `preco_venda` | 2079 (100%) | 85.0000 · 45.0000 · 72.0000 |
| `margem_ideal` | 2079 (100%) | 0.0000 |
| `margem_lucro` | 2079 (100%) | 107.6700 · 95.6500 · 311.1900 |
| `desconto_max` | 2079 (100%) | 0.0000 |
| `preco_venda2` | 2079 (100%) | 0.0000 |
| `margem_lucro2` | 2079 (100%) | 0.0000 |
| `qtd_minimapv2` | 2079 (100%) | 0.0000 |
| `desconto_max2` | 2079 (100%) | 0.0000 |
| `preco_venda3` | 2079 (100%) | 0.0000 |
| `margem_lucro3` | 2079 (100%) | 0.0000 |
| `qtd_minimapv3` | 2079 (100%) | 0.0000 |
| `desconto_max3` | 2079 (100%) | 0.0000 |
| `preco_venda4` | 2079 (100%) | 0.0000 |
| `margem_lucro4` | 2079 (100%) | 0.0000 |
| `qtd_minimapv4` | 2079 (100%) | 0.0000 |
| `desconto_max4` | 2079 (100%) | 0.0000 |
| `preco_antigo` | 2079 (100%) | 0.0000 |
| `valor_frete` | 2079 (100%) | 0.0000 |
| `ipi` | 2079 (100%) | 0.0000 |
| `preco_promocao` | 2079 (100%) | 0.0000 |
| `comissao` | 2079 (100%) | 0.0000 |
| `comissao_valor` | 2079 (100%) | 0.0000 |
| `fidelidade_pontos` | 2079 (100%) | 0.0000 |
| `estoque` | 2079 (100%) | 0.0000 · 3.0000 · 188.0000 |
| `estoque_minimo` | 2079 (100%) | 0.0000 · -1000.0000 · 1.0000 |
| `estoque_max` | 2079 (100%) | 0.0000 |
| `estoque_tara` | 2079 (100%) | 0.0000 |
| `qtd_embalagem` | 2079 (100%) | 1.0000 |
| `peso_bruto` | 2079 (100%) | 0.0000 |
| `peso_liquido` | 2079 (100%) | 0.0000 |
| `tipo_produto` | 2079 (100%) | 'PRODUTO' |
| `observacoes` | 2079 (100%) | '\nPRODUTO DE MIGRACAO: 2025-10-28 15:07:39' |
| `rms_med` | 2079 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 2079 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 2079 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 2079 (100%) | 0.0000 |
| `comb_valorpartida` | 2079 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 2079 (100%) | 0.0000 |
| `med_podeatualizar` | 2079 (100%) | 'S' |
| `med_precovendafpop` | 2079 (100%) | 0.0000 |
| `med_margemfpop` | 2079 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 2079 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 2079 (100%) | 0.0000 |
| `med_apresentacaofpop` | 2079 (100%) | 0.0000 |
| `trib_issaliqsaida` | 2079 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 2079 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 2079 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 2079 (100%) | 0.0000 |
| `trib_ipisaida` | 2079 (100%) | '53' |
| `trib_ipialiqsaida` | 2079 (100%) | 0.0000 |
| `trib_pissaida` | 2079 (100%) | '07' |
| `trib_pisaliqsaida` | 2079 (100%) | 0.0000 |
| `trib_cofinssaida` | 2079 (100%) | '07' |
| `trib_cofinsaliqsaida` | 2079 (100%) | 0.0000 |
| `trib_genero` | 2079 (100%) | '82' · '25' · '68' |
| `trib_fatorunidade` | 2079 (100%) | 0.0000 |
| `nome` | 2078 (100%) | 'CHIBANCA COM CABO MONOFORT' · 'MARRETA FUNDIDA C/ CABO 1,0KG TENACE' · 'MARRETA FUNDIDA C/ CABO 2,0KG TENACE' |
| `descricao` | 2078 (100%) | 'CHIBANCA COM CABO MONOFORT' · 'MARRETA FUNDIDA C/ CABO 1,0KG TENACE' · 'MARRETA FUNDIDA C/ CABO 2,0KG TENACE' |
| `ativo` | 2078 (100%) | '1' |
| `codigo_barras` | 2066 (99%) | '7890000000017' · '7898281341089' · '7898281341102' |
| `referencia` | 8 (0%) | '1789780130147' · '1789995668198' · '789687026044' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_unidadetributavel` | 2 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cest` — 1.228 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1228 (100%) | 1 · 2 · 3 |
| `cest` | 1228 (100%) | '0000000' · '0100200' · '0100900' |
| `ncm` | 1228 (100%) | '00000000' · '3917' · '40169990' |
| `descricao` | 1228 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Tapetes, revestimentos, mesmo confeccionados, batentes, buc |

### `receber` — 1.153 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1153 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1153 (100%) | 1 |
| `id_cliente` | 1153 (100%) | 3 · 16 · 15 |
| `id_usuario` | 1153 (100%) | 1 |
| `id_cobrador` | 1153 (100%) | 1 |
| `id_vendedor` | 1153 (100%) | 1 |
| `id_operador` | 1153 (100%) | 1 |
| `id_pagamento` | 1153 (100%) | 6 |
| `id_planocontas` | 1153 (100%) | 29 |
| `id_contamovimento` | 1153 (100%) | 1 |
| `id_convenio` | 1153 (100%) | 1 |
| `tipo` | 1153 (100%) | 'FD' |
| `status` | 1153 (100%) | 'CA' |
| `documento` | 1153 (100%) | '00' |
| `n_documento` | 1153 (100%) | '376' · '382' · '792' |
| `lancamento` | 1153 (100%) | '2019-03-15' · '2019-03-30' · '2019-04-01' |
| `emissao` | 1153 (100%) | '2019-03-15 15:01:43' · '2019-03-30 15:01:43' · '2019-04-01 15:01:43' |
| `vencimento` | 1153 (100%) | '2019-04-18' · '2019-04-15' · '2019-04-17' |
| `parcela` | 1153 (100%) | '1/1' |
| `valor_original` | 1153 (100%) | 240.0000 · 20.0000 · 55.0000 |
| `valor_rec` | 1153 (100%) | 0.0000 |
| `juros_rec` | 1153 (100%) | 0.0000 |
| `multa_rec` | 1153 (100%) | 0.0000 |
| `retencao_rec` | 1153 (100%) | 0.0000 |
| `valor_arec` | 1153 (100%) | 0.0000 |
| `valor_desconto` | 1153 (100%) | 0.0000 |
| `obs` | 1153 (100%) | 'MIGRACAO GESTOR FLEX: 2025-10-28 15:01:43' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cliente` — 482 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 482 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 482 (100%) | '9' · '1' |
| `nome` | 482 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'FABIO JULIO FERREIRA (FABIO GAS)' |
| `numero` | 482 (100%) | 'SN' |
| `limite_credito` | 482 (100%) | 0.0000 |
| `ativo` | 482 (100%) | '1' |
| `tipo` | 482 (100%) | 'F' · 'J' |
| `id_pais` | 482 (100%) | 34 |
| `id_estado` | 482 (100%) | 22 · 24 · 11 |
| `id_cidade` | 482 (100%) | 51 · 3424 · 3428 |
| `id_estado2` | 482 (100%) | 22 · 24 · 11 |
| `id_cidade2` | 482 (100%) | 51 · 3424 · 3428 |
| `id_empresa` | 482 (100%) | 1 |
| `renda_emp` | 482 (100%) | 0.0000 |
| `renda_conj` | 482 (100%) | 0.0000 |
| `data_cadastro` | 482 (100%) | '2019-09-25' · '2025-10-28' |
| `datahora_alteracao` | 482 (100%) | '2025-10-03 14:18:51' · '2025-10-28 15:06:25' · '2025-10-28 15:09:22' |
| `poupanca` | 482 (100%) | 0.0000 |
| `pode_aprazo` | 482 (100%) | 'S' |
| `pode_cartacobranca` | 482 (100%) | 'S' |
| `tabela_preco` | 482 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 482 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 482 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 482 (100%) | 0.0000 |
| `avalista_cpf` | 481 (100%) | '   .   .   -  ' |
| `avalista_fone` | 481 (100%) | '(  )    -    ' |
| `razao_social` | 480 (100%) | 'FABIO JULIO FERREIRA (FABIO GAS)' · 'CARLOS BORZANI (CARLOS ADVOGADO)' · 'MELCHIADES BATISTA BALBINO JUNIOR' |
| `cep` | 480 (100%) | '14680000' · '14096180' · '14830000' |
| `numero_cartao` | 480 (100%) | '1' · '2' · '3' |
| `endereco` | 340 (71%) | 'AV. ALFREDO VILELA' · 'RUA MARIO FREGONESI' · 'LUCIANA MARA INACIO' |
| `bairro` | 311 (65%) | 'MARIO MARCONI' · 'VILA REIS' · 'MORUMBI' |
| `telefone` | 272 (56%) | '(16)93663-7352' · '(16)99762-4662' · '(16)99771-5665' |
| `cpf_cnpj` | 154 (32%) | '00000000000' · '17552023856' · '22545569000175' |
| `ie` | 58 (12%) | '797.132.757.113' · '399.026.037.113' · '399.057.313.114' |
| `tel_comercial` | 50 (10%) | '(16)99202-7027' · '(11)99577-7493' · '(16)98178-0647' |
| `rg` | 37 (8%) | '444703499' · '330661607' · '62299010 X' |
| `sexo_adi` | 3 (1%) | ' ' |
| `estcivil_adi` | 3 (1%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `fax`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`
 _(+32)_

### `grupotributacao` — 205 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 205 (100%) | 1 · 2 · 3 |
| `nome` | 205 (100%) | 'GRUPO PADRAO' · 'NCM 13019090 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 25051000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 205 (100%) | 'PA' · 'SP' |
| `id_estado` | 205 (100%) | 14 · 24 |
| `id_ncm` | 205 (100%) | 1 · 2 · 3 |
| `id_cest` | 205 (100%) | 1 · 66 · 46 |
| `id_cst` | 205 (100%) | 14 · 15 · 22 |
| `id_cfop` | 205 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 205 (100%) | 414 |
| `id_cfop_devolucao` | 205 (100%) | 23 |
| `id_cfop_transferencia` | 205 (100%) | 311 |
| `ncm` | 205 (100%) | '00000000' · '13019090' · '25051000' |
| `icms_saida_aliquota` | 205 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 205 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 205 (100%) | 0.0000 |
| `icms_pode_desonerado` | 205 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 205 (100%) | 0.0000 |
| `pis_saida` | 205 (100%) | '07' |
| `pis_saida_aliquota` | 205 (100%) | 0.0000 |
| `cofins_saida` | 205 (100%) | '07' |
| `cofins_saida_aliquota` | 205 (100%) | 0.0000 |
| `ipi_cst` | 205 (100%) | '53' |
| `ipi_aliquota` | 205 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 205 (100%) | '999' |
| `preco_cmv` | 205 (100%) | 0.0000 |
| `datahora_alteracao` | 205 (100%) | '2025-10-03 14:18:51' · '2025-10-28 15:08:53' |
| `ativo` | 205 (100%) | '1' |
| `genero` | 204 (100%) | '13' · '25' · '27' |
| `icms_difererimento_aliquota` | 204 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `unidade` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `descricao` | 39 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 39 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 39 (100%) | '2025-10-03 14:18:51' · '2025-10-28 14:26:05' |
| `ativo` | 39 (100%) | '1' |
| `nome` | 21 (54%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `id_empresa` | 37 (100%) | 1 |
| `id_estado` | 37 (100%) | 14 · 24 · 11 |
| `id_cidade` | 37 (100%) | 184 · 3393 · 3428 |
| `tipo` | 37 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 37 (100%) | 'SEL' · 'Outros' |
| `nome` | 37 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'TECIDOS E ARMARINHOS MIGUEL BARTOLOMEU' |
| `razao_social` | 37 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'TAMBASA' |
| `fone` | 37 (100%) | '(  )     -   ' · '(  )     -    ' · '(17)99652-8084' |
| `fax` | 37 (100%) | '(  )     -   ' · '(16)93133-5900' · '(11)92196-8000' |
| `ativo` | 37 (100%) | '1' |
| `codigo` | 35 (95%) | 1 · 3 · 5 |
| `endereco` | 31 (84%) | 'AV EMILIO PALUDETTO' · 'AV. ANTONIO GOMES DA SILVA JUNIOR' · 'RUA RUI BARBOSA' |
| `bairro` | 30 (81%) | 'SEM BAIRRO' · 'RESIDENCIAL DOURADO' · 'LAGOINHA' |
| `numero` | 30 (81%) | '6120' · '810' · '152' |
| `cnpj_cpf` | 29 (78%) | '00.000.000/0000-00' · '17.359.233/0006-92' · '61.064.838/0132-00' |
| `cep` | 29 (78%) | '14400000' · '14095440' · '15120000' |
| `ie` | 24 (65%) | '310.466.965.114' · '582.557.825.114' · '473.064.971.110' |

_Sempre vazias:_ `id_planocontas`, `email_site`, `obs`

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

### `pagar` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `id_usuario` | 16 (100%) | 1 |
| `id_empresa` | 16 (100%) | 1 |
| `id_pagamento` | 16 (100%) | 46 |
| `id_planocontas` | 16 (100%) | 108 |
| `id_fornecedor` | 16 (100%) | 6 · 25 · 10 |
| `id_contamovimento` | 16 (100%) | 1 |
| `tipo` | 16 (100%) | 'FP' |
| `status` | 16 (100%) | 'CA' |
| `documento` | 16 (100%) | '4544' · '4559' · '4560' |
| `lancamento` | 16 (100%) | '2025-08-21' · '2025-08-29' · '2025-09-08' |
| `emissao` | 16 (100%) | '2025-08-21 00:00:00' · '2025-08-29 00:00:00' · '2025-09-08 00:00:00' |
| `vencimento` | 16 (100%) | '2025-10-29' · '2025-10-26' · '2025-11-05' |
| `parcela` | 16 (100%) | '1/1' |
| `valor_original` | 16 (100%) | 672.0700 · 462.6800 · 462.7000 |
| `valor` | 16 (100%) | 672.0700 · 462.6800 · 462.7000 |
| `valor_desc` | 16 (100%) | 0.0000 |
| `valor_pag` | 16 (100%) | 0.0000 |
| `juros_pag` | 16 (100%) | 0.0000 |
| `multa_pag` | 16 (100%) | 0.0000 |
| `multa` | 16 (100%) | 0.0000 |
| `juros` | 16 (100%) | 0.0000 |
| `valor_arec` | 16 (100%) | 0.0000 |
| `obs` | 16 (100%) | 'MIGRACAO gestao flex:  2025-10-28 15:05:08' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `categoria` — 14 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14 (100%) | 1 · 2 · 3 |
| `nome` | 14 (100%) | 'PADRAO' · 'BANHEIRO, COZINHA & JARDIM' · 'BÃSICO' |
| `comissao` | 14 (100%) | 0.0000 |
| `datahora_alteracao` | 14 (100%) | '2025-10-03 14:18:51' · '2025-10-28 14:24:02' |
| `ativo` | 14 (100%) | 1 |
| `pode_gourmet` | 1 (7%) | 'SIM' |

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

