# Gabarito — Trier

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `trier` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\TRIER` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS BANCO.txt` |
| Script de mapeamento | `3 - CRIAR ESTRUTURA DO BANCO.txt` |
| Script de mapeamento | `4 - SOBRE CONTAS A PAGAR.txt` |
| Script de mapeamento | `CRIAR ESTRUTURA DA COLUNA FINANCEIRO_MOVIMENTACAO.txt` |
| Script de mapeamento | `LicenseKey.txt` |
| Script de mapeamento | `SCRIPT EXCEL 2.txt` |
| Script de mapeamento | `SCRIPT EXCEL.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 62.628 |
| `ncm` | 20.942 |
| `cliente` | 14.467 |
| `fabricante` | 3.270 |
| `cest` | 2.392 |
| `fornecedor` | 1.174 |
| `subcategoria` | 324 |
| `unidade` | 86 |
| `grupotributacao` | 48 |
| `cst` | 46 |
| `categoria` | 2 |
| **TOTAL** | **105.379** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 62.628 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 62628 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 62628 (100%) | '1' · '2' · '3' |
| `nome` | 62628 (100%) | 'AMITRIPTILINA 25MG 30CP REV' · '(L) ASSEPSIDERM 200ML' · 'OLEO DE RICINO CAP LIQ 30ML' |
| `id_grupotributacao` | 62628 (100%) | 6 · 8 · 3 |
| `id_categoria` | 62628 (100%) | 1 |
| `id_cfop` | 62628 (100%) | 289 |
| `id_cst` | 62628 (100%) | 9 · 1 · 15 |
| `id_ncm` | 62628 (100%) | 177 · 207 · 204 |
| `id_cest` | 62628 (100%) | 45 · 153 · 148 |
| `id_fabricante` | 62628 (100%) | 639 · 747 · 194 |
| `id_fornecedor` | 62628 (100%) | 1 |
| `id_unidade` | 62628 (100%) | 1 · 43 · 4 |
| `id_subcategoria` | 62628 (100%) | 55 · 159 · 155 |
| `id_empresa` | 62628 (100%) | 1 |
| `pode_desconto` | 62628 (100%) | 'S' |
| `pode_fracionado` | 62628 (100%) | 'N' |
| `pode_balanca` | 62628 (100%) | 'N' |
| `pode_lote` | 62628 (100%) | 'N' |
| `pode_comissao` | 62628 (100%) | 'S' |
| `pode_lerpeso` | 62628 (100%) | 'N' |
| `pode_atualizarncm` | 62628 (100%) | 'S' |
| `datahora_cadastro` | 62628 (100%) | '2024-05-24 16:44:25' · '2024-05-27 16:44:25' · '2024-05-28 16:44:25' |
| `datahora_alteracao` | 62628 (100%) | '2025-02-26 17:01:08' · '2025-02-26 17:16:59' |
| `preco_compra` | 62628 (100%) | 24.3900 · 8.2000 · 4.3500 |
| `valor_compra` | 62628 (100%) | 24.3900 · 8.2000 · 4.3500 |
| `preco_custo` | 62628 (100%) | 24.3900 · 8.2000 · 4.3500 |
| `custo_medio` | 62628 (100%) | 0.0000 |
| `preco_venda` | 62628 (100%) | 33.7200 · 13.9900 · 7.9900 |
| `margem_ideal` | 62628 (100%) | 0.0000 |
| `margem_lucro` | 62628 (100%) | 38.2500 · 70.6100 · 83.6800 |
| `desconto_max` | 62628 (100%) | 40.7200 · 1.0000 · 0.0000 |
| `preco_venda2` | 62628 (100%) | 0.0000 |
| `margem_lucro2` | 62628 (100%) | 0.0000 |
| `qtd_minimapv2` | 62628 (100%) | 0.0000 |
| `desconto_max2` | 62628 (100%) | 0.0000 |
| `preco_venda3` | 62628 (100%) | 0.0000 |
| `margem_lucro3` | 62628 (100%) | 0.0000 |
| `qtd_minimapv3` | 62628 (100%) | 0.0000 |
| `desconto_max3` | 62628 (100%) | 0.0000 |
| `preco_venda4` | 62628 (100%) | 0.0000 |
| `margem_lucro4` | 62628 (100%) | 0.0000 |
| `qtd_minimapv4` | 62628 (100%) | 0.0000 |
| `desconto_max4` | 62628 (100%) | 0.0000 |
| `preco_antigo` | 62628 (100%) | 0.0000 |
| `valor_frete` | 62628 (100%) | 0.0000 |
| `ipi` | 62628 (100%) | 0.0000 |
| `preco_promocao` | 62628 (100%) | 0.0000 |
| `comissao` | 62628 (100%) | 0.0000 · 5.0000 · 3.0000 |
| `comissao_valor` | 62628 (100%) | 0.0000 |
| `fidelidade_pontos` | 62628 (100%) | 0.0000 |
| `estoque` | 62628 (100%) | 0.0000 |
| `estoque_minimo` | 62628 (100%) | 0.0000 |
| `estoque_max` | 62628 (100%) | 0.0000 |
| `estoque_tara` | 62628 (100%) | 0.0000 |
| `qtd_embalagem` | 62628 (100%) | 1.0000 |
| `peso_bruto` | 62628 (100%) | 0.0000 |
| `peso_liquido` | 62628 (100%) | 0.0000 |
| `tipo_produto` | 62628 (100%) | 'PRODUTO' |
| `ativo` | 62628 (100%) | '1' |
| `observacoes` | 62628 (100%) | '\nPRODUTO DE MIGRACAO: 2025-02-26 17:07:25' |
| `rms_med` | 62628 (100%) | '1.0583.0582.004-1' · '0...-' · ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 62628 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 62628 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 62628 (100%) | 0.0000 |
| `comb_valorpartida` | 62628 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 62628 (100%) | 0.0000 |
| `med_podeatualizar` | 62628 (100%) | 'S' |
| `med_precovendafpop` | 62628 (100%) | 0.0000 |
| `med_margemfpop` | 62628 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 62628 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 62628 (100%) | 0.0000 |
| `med_apresentacaofpop` | 62628 (100%) | 0.0000 |
| `trib_issaliqsaida` | 62628 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 62628 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 62628 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 62628 (100%) | 0.0000 |
| `trib_ipisaida` | 62628 (100%) | '53' |
| `trib_ipialiqsaida` | 62628 (100%) | 0.0000 |
| `trib_pissaida` | 62628 (100%) | '04' · '49' · '01' |
| `trib_pisaliqsaida` | 62628 (100%) | 0.0000 |
| `trib_cofinssaida` | 62628 (100%) | '04' · '49' · '01' |
| `trib_cofinsaliqsaida` | 62628 (100%) | 0.0000 |
| `trib_genero` | 62628 (100%) | '30' · '33' · '90' |
| `codigo_barras` | 61784 (99%) | '7896004727493' · '7898179590827' · '7898582290550' |
| `descricao` | 58968 (94%) | '25 MG C/ 30 CP REV' · 'NAO IDENTIFICADA' · '9 MG/ML SOL INJ IV CX FR PLAS TRANS SIST FECH X 100 ML' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_icmsobs` | 2 (0%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `referencia`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 20.942 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 20942 (100%) | 1 · 2 · 3 |
| `codigo` | 20942 (100%) | '00000000' · '02022090' · '02071400' |
| `aliquota_nacional` | 20942 (100%) | 7.8500 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 20942 (100%) | 9.8500 · 19.9900 · 18.1900 |
| `aliquota_estadual` | 20942 (100%) | 7.0000 · 17.0000 · 19.0000 |
| `aliquota_municipal` | 20942 (100%) | 0.0000 |
| `ativo` | 20942 (100%) | '1' |
| `vigenciainicio` | 20916 (100%) | '2025-01-20' |
| `vigenciafim` | 20916 (100%) | '2025-02-28' |
| `chave` | 20916 (100%) | '8524C6' |
| `versao` | 20916 (100%) | '25.1.B' |
| `descricao` | 20112 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 962 (5%) | '01' · '02' · '05' |

### `cliente` — 14.467 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14467 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 14467 (100%) | '9' |
| `limite_credito` | 14467 (100%) | 0.0000 · 540.0000 · 400.0000 |
| `ativo` | 14467 (100%) | '1' |
| `tipo` | 14467 (100%) | 'F' · 'J' |
| `id_pais` | 14467 (100%) | 34 |
| `id_estado` | 14467 (100%) | 22 · 12 · 14 |
| `id_cidade` | 14467 (100%) | 51 · 40 · 170 |
| `id_estado2` | 14467 (100%) | 22 · 12 · 14 |
| `id_cidade2` | 14467 (100%) | 51 · 40 · 170 |
| `id_empresa` | 14467 (100%) | 1 |
| `renda_emp` | 14467 (100%) | 0.0000 |
| `renda_conj` | 14467 (100%) | 0.0000 |
| `data_cadastro` | 14467 (100%) | '2019-09-25' · '2024-05-24' · '2024-06-06' |
| `datahora_alteracao` | 14467 (100%) | '2024-12-09 15:45:21' · '2025-02-26 16:59:19' |
| `poupanca` | 14467 (100%) | 0.0000 |
| `pode_aprazo` | 14467 (100%) | 'S' |
| `pode_cartacobranca` | 14467 (100%) | 'S' |
| `tabela_preco` | 14467 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 14467 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 14467 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 14467 (100%) | '   .   .   -  ' |
| `avalista_fone` | 14467 (100%) | '(  )    -    ' |
| `avalista_renda` | 14467 (100%) | 0.0000 |
| `obs` | 14465 (100%) | 'FONE: \nCELULAR: \nMATRICULA: 1\nMIGRACAO TRIER: 2025-02-26 · 'FONE: \nCELULAR: \nMATRICULA: 11\nMIGRACAO TRIER: 2025-02-2 · 'FONE: \nCELULAR: \nMATRICULA: 147\nMIGRACAO TRIER: 2025-02- |
| `numero_cartao` | 14465 (100%) | '1' · '2' · '3' |
| `bairro` | 14464 (100%) | 'BASE' · 'SAO FRANCISCO VITORIA' · 'ALTO ALEGRE' |
| `endereco` | 14463 (100%) | 'RUA AV BOA AVENTURA' · 'RUA' · 'RUA IDELFONSO DE ALMEIDA' |
| `cep` | 14463 (100%) | '69903200' · '69921230' · '69900000' |
| `nome` | 14456 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `cpf_cnpj` | 8301 (57%) | '00000000000' · '48905036090' · '01754791271' |
| `rg` | 1866 (13%) | '185186' · '35452505' · '28307224' |
| `numero` | 557 (4%) | 'SN' · '46' · '394' |
| `razao_social` | 8 (0%) | 'ULTRA ODONTO' · 'UNIAO NOROESTE BRASILEIRA DA I.A.S.D' · 'PAROQUIA NOSSA SENHORA IMACULADA CONCEIC' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`
 _(+34)_

### `fabricante` — 3.270 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3270 (100%) | 1 · 2 · 3 |
| `nome` | 3270 (100%) | 'PADRAO' · '%SAFONI' · '.' |
| `datahora_alteracao` | 3270 (100%) | '2024-12-09 15:45:21' · '2025-02-26 16:34:46' |
| `ativo` | 3270 (100%) | '1' |

### `cest` — 2.392 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2392 (100%) | 1 · 2 · 3 |
| `cest` | 2392 (100%) | '0000000' · '0107600' · '0109000' |
| `ncm` | 2392 (100%) | '00000000' · '87141' · '39191000' |
| `descricao` | 2360 (99%) | 'PADRAO' · 'Parte e acessarios de motocicletas (incluados os ciclomotor · 'Fitas, tiras, adesivos, autocolantes, de plastico, refletor |

### `fornecedor` — 1.174 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1174 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1174 (100%) | 1 |
| `id_estado` | 1174 (100%) | 14 · 24 · 12 |
| `id_cidade` | 1174 (100%) | 184 · 3896 · 40 |
| `tipo` | 1174 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 1174 (100%) | 'SEL' · 'Outros' |
| `nome` | 1174 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ASSOC. BRASILEIRA DO COM. FARMACEUTICO' |
| `razao_social` | 1174 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ASSOC. BRASILEIRA DO COM. FARMACEUTICO' |
| `fone` | 1174 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 1174 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 1174 (100%) | '1' |
| `bairro` | 1170 (100%) | 'SEM BAIRRO' · 'VL.BUARQUE' · 'ALTO ALEGRE' |
| `obs` | 1170 (100%) | 'FONE: (11)3331-2088\nFAX: \nTEL-VENDAS: \nMIGRACAO TRIER: 2 · 'FONE: \nFAX: \nTEL-VENDAS: \nMIGRACAO TRIER: 2025-02-26 16: |
| `endereco` | 1166 (99%) | 'RUA SANTA ISABEL' · 'ESTRADA DE PORTO ACRE' · 'RUA' |
| `cep` | 1166 (99%) | '01221010' · '69921230' · '69915522' |
| `cnpj_cpf` | 822 (70%) | '00.000.000/0000-00' · '53.375.317/0001-79' · '63.592.448/0001-61' |
| `numero` | 404 (34%) | '160' · '517' · '88' |
| `ie` | 350 (30%) | '142745654111' · '0105818300130' · '0100013701190' |
| `email_site` | 10 (1%) | 'FISCAL SCHMIDTASSESSORIA.COM.BR' · 'LOUISE_LLC HOTMAIL.COM' · 'CLEILSON.LIMA SANOFI.COM' |

_Sempre vazias:_ `id_planocontas`

### `subcategoria` — 324 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 324 (100%) | 1 · 2 · 3 |
| `id_categoria` | 324 (100%) | 1 |
| `nome` | 324 (100%) | 'PADRAO' · '14 - SIMILARES PRINCIPAIS' · 'A3 (CONTROLE ESPECIAL)' |
| `datahora_alteracao` | 324 (100%) | '2024-12-09 15:45:21' · '2025-02-26 16:32:37' |
| `ativo` | 324 (100%) | 1 |

### `unidade` — 86 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 86 (100%) | 1 · 2 · 3 |
| `descricao` | 86 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 86 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 86 (100%) | '2024-12-09 15:45:21' · '2025-02-26 16:31:32' |
| `ativo` | 86 (100%) | '1' |
| `nome` | 42 (49%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 48 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 48 (100%) | 1 · 2 · 3 |
| `nome` | 48 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGEM · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGEM |
| `uf` | 48 (100%) | 'PA' · 'AC' |
| `id_estado` | 48 (100%) | 14 · 3 |
| `id_ncm` | 48 (100%) | 1 |
| `id_cest` | 48 (100%) | 1 |
| `id_cst` | 48 (100%) | 14 · 1 · 9 |
| `id_cfop` | 48 (100%) | 289 |
| `id_cfop_bonificacao` | 48 (100%) | 414 |
| `id_cfop_devolucao` | 48 (100%) | 23 |
| `id_cfop_transferencia` | 48 (100%) | 311 |
| `ncm` | 48 (100%) | '00000000' |
| `icms_saida_aliquota` | 48 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 48 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 48 (100%) | 0.0000 |
| `pis_saida` | 48 (100%) | '07' · '04' · '49' |
| `pis_saida_aliquota` | 48 (100%) | 0.0000 |
| `cofins_saida` | 48 (100%) | '07' · '04' · '49' |
| `cofins_saida_aliquota` | 48 (100%) | 0.0000 |
| `ipi_aliquota` | 48 (100%) | 0.0000 |
| `preco_cmv` | 48 (100%) | 0.0000 |
| `datahora_alteracao` | 48 (100%) | '2024-12-09 15:45:21' · '2025-02-26 17:12:10' |
| `ativo` | 48 (100%) | '1' |
| `genero` | 46 (96%) | '22' · '56' · '00' |
| `icms_observacao_fiscal` | 46 (96%) | 'CRIADO PADRAO DE MIGRACAO' |
| `icms_difererimento_aliquota` | 46 (96%) | 0.0000 |
| `icms_desonerado_aliquota` | 46 (96%) | 0.0000 |
| `icms_st_aliquota` | 46 (96%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 46 (96%) | 0.0000 |
| `icms_isencao_aliquota` | 46 (96%) | 0.0000 |
| `icms_iva` | 46 (96%) | 0.0000 |
| `icms_pode_desonerado` | 2 (4%) | 'NAO' |
| `ipi_cst` | 2 (4%) | '53' |
| `ipi_codigo_enquadramento` | 2 (4%) | '999' |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `cst` — 46 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 46 (100%) | 1 · 2 · 3 |
| `codigotributario` | 46 (100%) | '00' · '10' · '20' |
| `descricao` | 46 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 46 (100%) | 0.0000 |
| `tabela` | 46 (100%) | 'A' · 'B' |
| `pode_nfe` | 46 (100%) | 'SIM' · 'NAO' |
| `pode_cte` | 46 (100%) | 'NAO' · 'SIM' |
| `ativo` | 46 (100%) | '1' |
| `codigofiscal` | 8 (17%) | 'ff' · 'ii' · 'N1' |

### `categoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 |
| `nome` | 2 (100%) | 'PADRAO' |
| `comissao` | 2 (100%) | 0.0000 |
| `pode_gourmet` | 2 (100%) | 'SIM' |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 2 (100%) | 1 |

