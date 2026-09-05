# Gabarito — Sisaut

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sisaut` |
| Grupo / origem | sqlserver |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SISAUT` |
| Script de mapeamento | `LicenseKey.txt` |
| Script de mapeamento | `SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 24.614 |
| `cliente` | 11.665 |
| `ncm` | 10.547 |
| `fornecedor` | 2.732 |
| `pagar` | 1.855 |
| `cest` | 1.124 |
| `grupotributacao` | 1.079 |
| `ajusteestoque` | 760 |
| `estoquesaldo` | 760 |
| `estoque` | 760 |
| `unidade` | 39 |
| `cst` | 23 |
| `receber` | 16 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **55.977** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 24.614 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 24614 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 24614 (100%) | '1' · '2' · '3' |
| `nome` | 24614 (100%) | 'PRODUTO GERAL' · 'TAXA DE ENTREGA R$8,00' · 'QUEIJO LARA PALITO FESTA CONDIMENTADO KG' |
| `descricao` | 24614 (100%) | 'PRODUTO GERAL' · 'TAXA DE ENTREGA R$8,00' · 'QUEIJO LARA PALITO FESTA CONDIMENTADO KG' |
| `id_grupotributacao` | 24614 (100%) | 76 · 235 · 84 |
| `id_categoria` | 24614 (100%) | 1 |
| `id_cfop` | 24614 (100%) | 289 |
| `id_cst` | 24614 (100%) | 15 |
| `id_ncm` | 24614 (100%) | 66 · 200 · 70 |
| `id_cest` | 24614 (100%) | 1 · 76 · 73 |
| `id_fabricante` | 24614 (100%) | 1 |
| `id_fornecedor` | 24614 (100%) | 38 · 868 · 2671 |
| `id_unidade` | 24614 (100%) | 1 · 9 · 37 |
| `id_subcategoria` | 24614 (100%) | 1 |
| `id_empresa` | 24614 (100%) | 1 |
| `pode_desconto` | 24614 (100%) | 'S' |
| `pode_fracionado` | 24614 (100%) | 'N' · 'S' |
| `pode_balanca` | 24614 (100%) | 'N' · 'S' |
| `pode_lote` | 24614 (100%) | 'N' |
| `pode_comissao` | 24614 (100%) | 'S' |
| `pode_lerpeso` | 24614 (100%) | 'N' |
| `pode_atualizarncm` | 24614 (100%) | 'S' |
| `pode_producao_propria` | 24614 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 24614 (100%) | '2025-12-10 11:43:38' |
| `datahora_alteracao` | 24614 (100%) | '2025-12-10 11:43:42' · '2025-12-10 11:47:54' · '2025-12-10 11:47:57' |
| `preco_compra` | 24614 (100%) | 0.0100 · 42.0000 · 3.7500 |
| `valor_compra` | 24614 (100%) | 0.0100 · 42.0000 · 3.7500 |
| `preco_custo` | 24614 (100%) | 0.0100 · 42.0000 · 3.7500 |
| `custo_medio` | 24614 (100%) | 0.0000 |
| `preco_pmc` | 24614 (100%) | 0.0000 |
| `preco_venda` | 24614 (100%) | 1.6000 · 8.0000 · 60.0900 |
| `margem_ideal` | 24614 (100%) | 0.0000 |
| `margem_lucro` | 24614 (100%) | 15900.0000 · 79900.0000 · 43.0700 |
| `desconto_max` | 24614 (100%) | 0.0000 |
| `preco_venda2` | 24614 (100%) | 0.0000 · 5.4900 · 12.6060 |
| `margem_lucro2` | 24614 (100%) | 0.0000 · 37.9400 · 21.2100 |
| `qtd_minimapv2` | 24614 (100%) | 0.0000 |
| `desconto_max2` | 24614 (100%) | 0.0000 |
| `preco_venda3` | 24614 (100%) | 0.0000 |
| `margem_lucro3` | 24614 (100%) | 0.0000 |
| `qtd_minimapv3` | 24614 (100%) | 0.0000 |
| `desconto_max3` | 24614 (100%) | 0.0000 |
| `preco_venda4` | 24614 (100%) | 0.0000 |
| `margem_lucro4` | 24614 (100%) | 0.0000 |
| `qtd_minimapv4` | 24614 (100%) | 0.0000 |
| `desconto_max4` | 24614 (100%) | 0.0000 |
| `preco_antigo` | 24614 (100%) | 0.0000 |
| `valor_frete` | 24614 (100%) | 0.0000 |
| `ipi` | 24614 (100%) | 0.0000 |
| `preco_promocao` | 24614 (100%) | 0.0000 |
| `comissao` | 24614 (100%) | 0.0000 |
| `comissao_valor` | 24614 (100%) | 0.0000 |
| `fidelidade_pontos` | 24614 (100%) | 0.0000 |
| `estoque` | 24614 (100%) | 0.0000 · 7960.2120 · 119.5000 |
| `estoque_minimo` | 24614 (100%) | 0.0000 |
| `estoque_max` | 24614 (100%) | 0.0000 |
| `estoque_tara` | 24614 (100%) | 0.0000 |
| `qtd_embalagem` | 24614 (100%) | 1.0000 |
| `peso_bruto` | 24614 (100%) | 0.0000 |
| `peso_liquido` | 24614 (100%) | 0.0000 |
| `tipo_produto` | 24614 (100%) | 'PRODUTO' |
| `ativo` | 24614 (100%) | '1' |
| `observacoes` | 24614 (100%) | '\nPRODUTO DE MIGRACAO: 2025-12-10 11:48:56' |
| `rms_med` | 24614 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 24614 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 24614 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 24614 (100%) | 0.0000 |
| `comb_valorpartida` | 24614 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 24614 (100%) | 0.0000 |
| `med_podeatualizar` | 24614 (100%) | 'S' |
| `med_precovendafpop` | 24614 (100%) | 0.0000 |
| `med_margemfpop` | 24614 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 24614 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 24614 (100%) | 0.0000 |
| `med_apresentacaofpop` | 24614 (100%) | 0.0000 |
| `trib_issaliqsaida` | 24614 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 24614 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 24614 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 24614 (100%) | 0.0000 |
| `trib_ipisaida` | 24614 (100%) | '53' |
| `trib_ipialiqsaida` | 24614 (100%) | 0.0000 |
| `trib_pissaida` | 24614 (100%) | '01' · '06' · '08' |
| `trib_pisaliqsaida` | 24614 (100%) | 0.0000 |
| `trib_cofinssaida` | 24614 (100%) | '01' · '06' · '08' |
| `trib_cofinsaliqsaida` | 24614 (100%) | 0.0000 |
| `trib_genero` | 24614 (100%) | '04' · '10' · '08' |
| `trib_fatorunidade` | 24614 (100%) | 0.0000 |
| `codigo_barras` | 22488 (91%) | '1000017' · '1000024' · '7894900360011' |
| `referencia` | 1262 (5%) | '0003' · '0004' · '0005' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_unidadetributavel` | 2 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cliente` — 11.665 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11665 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 11665 (100%) | '9' |
| `nome` | 11665 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CISS CONSULTORIA EM INFORMATICA SERVICOS' |
| `numero` | 11665 (100%) | 'SN' · '1535' · '98' |
| `limite_credito` | 11665 (100%) | 0.0000 |
| `ativo` | 11665 (100%) | '1' |
| `tipo` | 11665 (100%) | 'F' · 'J' |
| `id_pais` | 11665 (100%) | 34 |
| `id_estado` | 11665 (100%) | 22 · 11 |
| `id_cidade` | 11665 (100%) | 51 · 2782 |
| `id_estado2` | 11665 (100%) | 22 · 11 |
| `id_cidade2` | 11665 (100%) | 51 · 2782 |
| `id_empresa` | 11665 (100%) | 1 |
| `renda_emp` | 11665 (100%) | 0.0000 |
| `renda_conj` | 11665 (100%) | 0.0000 |
| `data_cadastro` | 11665 (100%) | '2019-09-25' · '2025-12-10' |
| `datahora_alteracao` | 11665 (100%) | '2025-10-03 14:18:51' · '2025-12-10 11:42:44' · '2025-12-10 11:48:28' |
| `poupanca` | 11665 (100%) | 0.0000 |
| `pode_aprazo` | 11665 (100%) | 'S' |
| `pode_cartacobranca` | 11665 (100%) | 'S' |
| `tabela_preco` | 11665 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 11665 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 11665 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 11665 (100%) | 0.0000 |
| `avalista_fone` | 11663 (100%) | '(  )    -    ' |
| `razao_social` | 11663 (100%) | 'CISS CONSULTORIA EM INFORMATICA SERVICOS' · 'VENDEDOR EXEMPLO' · 'EXPANSIVA EXTRACARD BRASILCARD' |
| `endereco` | 11663 (100%) | 'RUA HEITOR FERRARI HABLICH' · 'RUA PRINCIPAL' · 'AVENIDA JK' |
| `cep` | 11663 (100%) | '85660000' · '37901000' · '36600000' |
| `bairro` | 11663 (100%) | 'ZONA SUL' · 'CENTRO' · 'JARDIM COLEGIO DE PA' |
| `numero_cartao` | 11663 (100%) | '1' · '2' · '3' |
| `cpf_cnpj` | 11661 (100%) | '00000000000' · '82213604000180' · '00000000002' |
| `avalista_cpf` | 11661 (100%) | '   .   .   -  ' |
| `rg` | 9888 (85%) | 'ISENTO' · '.' · 'SENTO' |
| `telefone` | 7254 (62%) | '(46)93536-8500' · '(35)93523-1347' · '(35)93523-1368' |
| `sexo_adi` | 6 (0%) | ' ' |
| `estcivil_adi` | 6 (0%) | ' ' |
| `tel_comercial` | 5 (0%) | '(11)92799-5698' · '(35)99836-6528' · '(35)99763-5198' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `referencia`, `fax`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `ncm` — 10.547 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10547 (100%) | 1 · 2 · 3 |
| `codigo` | 10547 (100%) | '00000000' · '02011000' · '02012020' |
| `aliquota_nacional` | 10547 (100%) | 13.4500 · 0.0000 · 15.6500 |
| `aliquota_internacional` | 10547 (100%) | 15.4500 · 21.2300 · 22.2700 |
| `aliquota_estadual` | 10547 (100%) | 20.0000 · 18.0000 · 0.0000 |
| `aliquota_municipal` | 10547 (100%) | 0.0000 |
| `ativo` | 10547 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 9656 (92%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '03' · '02' |

### `fornecedor` — 2.732 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2732 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2732 (100%) | 1 |
| `id_estado` | 2732 (100%) | 14 · 11 |
| `id_cidade` | 2732 (100%) | 184 · 2782 |
| `tipo` | 2732 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 2732 (100%) | 'SEL' · 'Outros' |
| `nome` | 2732 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RILDA EMPREENDIMENTOS ALIMENTICIOS EIREL' |
| `razao_social` | 2732 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RILDA SUPERMARKET' |
| `cnpj_cpf` | 2732 (100%) | '00.000.000/0000-00' · '04.970.373/0001-46' · '012.345.678-90' |
| `fax` | 2732 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 2732 (100%) | '1' |
| `bairro` | 2731 (100%) | 'SEM BAIRRO' · 'PENHA' · 'CENTRO' |
| `codigo` | 2730 (100%) | 1 · 2 · 3 |
| `cep` | 2729 (100%) | '37904008' · '85660000' · '37901000' |
| `endereco` | 2728 (100%) | 'RUA DA PRAIA' · 'RUA PRINCIPAL' · 'JK' |
| `fone` | 2047 (75%) | '(  )     -   ' · '(  )     -    ' · '(46)93536-8500' |
| `ie` | 1900 (70%) | '22472130007' · '336693230111' · '1450104697' |
| `numero` | 106 (4%) | 'GALP' · '730' · 'KM 2' |

_Sempre vazias:_ `id_planocontas`, `email_site`, `obs`

### `pagar` — 1.855 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1855 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1855 (100%) | 1 |
| `id_empresa` | 1855 (100%) | 1 |
| `id_pagamento` | 1855 (100%) | 46 |
| `id_planocontas` | 1855 (100%) | 108 |
| `id_fornecedor` | 1855 (100%) | 1391 · 1299 · 1589 |
| `id_contamovimento` | 1855 (100%) | 1 |
| `tipo` | 1855 (100%) | 'FP' |
| `status` | 1855 (100%) | 'CA' |
| `lancamento` | 1855 (100%) | '2023-07-11' · '2023-07-17' · '2023-07-20' |
| `emissao` | 1855 (100%) | '2023-07-11 00:00:00' · '2023-07-17 00:00:00' · '2023-07-20 00:00:00' |
| `vencimento` | 1855 (100%) | '2023-07-24' · '2023-07-18' · '2023-07-19' |
| `parcela` | 1855 (100%) | '1/1' |
| `valor_original` | 1855 (100%) | 219.3000 · 704.8000 · 1413.3000 |
| `valor` | 1855 (100%) | 219.3000 · 704.8000 · 1413.3000 |
| `valor_desc` | 1855 (100%) | 0.0000 |
| `valor_pag` | 1855 (100%) | 0.0000 |
| `juros_pag` | 1855 (100%) | 0.0000 |
| `multa_pag` | 1855 (100%) | 0.0000 |
| `multa` | 1855 (100%) | 0.0000 |
| `juros` | 1855 (100%) | 0.0000 |
| `valor_arec` | 1855 (100%) | 0.0000 |
| `obs` | 1855 (100%) | 'MIGRACAO SISAUT:  2025-12-10 11:16:45' |
| `documento` | 1854 (100%) | '01-01' · '598906' · '000058661' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cest` — 1.124 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1124 (100%) | 1 · 2 · 3 |
| `cest` | 1124 (100%) | '0000000' · '1000400' · '1000700' |
| `ncm` | 1124 (100%) | '00000000' · '391000' · '3918' |
| `descricao` | 1120 (100%) | 'PADRAO' · 'Silicones em formas primarias, para uso na construaao' · 'Revestimento de pavimento de PVC e outros plasticos' |

### `grupotributacao` — 1.079 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1079 (100%) | 1 · 2 · 3 |
| `nome` | 1079 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 1079 (100%) | 'PA' · 'MG' |
| `id_estado` | 1079 (100%) | 14 · 11 |
| `id_ncm` | 1079 (100%) | 1 · 2 · 3 |
| `id_cest` | 1079 (100%) | 1 · 136 · 138 |
| `id_cst` | 1079 (100%) | 14 · 15 |
| `id_cfop` | 1079 (100%) | 289 |
| `id_cfop_bonificacao` | 1079 (100%) | 414 |
| `id_cfop_devolucao` | 1079 (100%) | 23 |
| `id_cfop_transferencia` | 1079 (100%) | 311 |
| `ncm` | 1079 (100%) | '00000000' · '02011000' · '02012020' |
| `icms_saida_aliquota` | 1079 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 1079 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 1079 (100%) | 0.0000 |
| `icms_pode_desonerado` | 1079 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 1079 (100%) | 0.0000 |
| `pis_saida` | 1079 (100%) | '07' · '01' · '08' |
| `pis_saida_aliquota` | 1079 (100%) | 0.0000 |
| `cofins_saida` | 1079 (100%) | '07' · '01' · '08' |
| `cofins_saida_aliquota` | 1079 (100%) | 0.0000 |
| `ipi_cst` | 1079 (100%) | '53' |
| `ipi_aliquota` | 1079 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 1079 (100%) | '999' |
| `preco_cmv` | 1079 (100%) | 0.0000 |
| `datahora_alteracao` | 1079 (100%) | '2025-10-03 14:18:51' · '2025-12-10 11:50:29' |
| `ativo` | 1079 (100%) | '1' |
| `genero` | 1078 (100%) | '00' · '02' · '03' |
| `icms_difererimento_aliquota` | 1078 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `ajusteestoque` — 760 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 760 (100%) | 1 · 2 · 3 |
| `id_empresa` | 760 (100%) | 1 |
| `id_localestoque` | 760 (100%) | 1 |
| `id_naturezaoperacao` | 760 (100%) | 13 |
| `id_produto` | 760 (100%) | 100023 · 100032 · 100041 |
| `id_usuario` | 760 (100%) | 1 |
| `estoque_desejado` | 760 (100%) | 7960.2120 · 119.5000 · 12.0000 |
| `estoque_antigo` | 760 (100%) | 0.0000 |
| `diferenca` | 760 (100%) | 7960.2120 · 119.5000 · 12.0000 |
| `data_hora` | 760 (100%) | '2025-12-10 11:49:06' |
| `obs` | 760 (100%) | 'MIGRACAO' |
| `status` | 760 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 760 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 760 (100%) | 1 · 2 · 3 |
| `id_empresa` | 760 (100%) | 1 |
| `id_produto` | 760 (100%) | 100023 · 100032 · 100041 |
| `id_localestoque` | 760 (100%) | 1 |
| `quantidade` | 760 (100%) | 7960.2120 · 119.5000 · 12.0000 |
| `datahora_alteracao` | 760 (100%) | '2025-12-10 11:49:06' |

### `estoque` — 760 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 760 (100%) | 1 · 2 · 3 |
| `id_empresa` | 760 (100%) | 1 |
| `id_localestoque` | 760 (100%) | 1 |
| `id_naturezaoperacao` | 760 (100%) | 13 |
| `id_controle` | 760 (100%) | 1 · 2 · 3 |
| `id_produto` | 760 (100%) | 100023 · 100032 · 100041 |
| `quantidade` | 760 (100%) | 7960.2120 · 119.5000 · 12.0000 |
| `data_hora` | 760 (100%) | '2025-12-10 11:49:06' |
| `operacao` | 760 (100%) | 'E' |
| `tipo` | 760 (100%) | 'AE' |
| `descricao_tipo` | 760 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 760 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `unidade` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `descricao` | 39 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 39 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 39 (100%) | '2025-10-03 14:18:51' · '2025-12-10 11:12:59' |
| `ativo` | 39 (100%) | '1' |
| `nome` | 21 (54%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `receber` — 16 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 16 (100%) | 1 · 2 · 3 |
| `id_empresa` | 16 (100%) | 1 |
| `id_cliente` | 16 (100%) | 1367 · 2274 · 11658 |
| `id_usuario` | 16 (100%) | 1 |
| `id_cobrador` | 16 (100%) | 1 |
| `id_vendedor` | 16 (100%) | 1 |
| `id_operador` | 16 (100%) | 1 |
| `id_pagamento` | 16 (100%) | 6 |
| `id_planocontas` | 16 (100%) | 29 |
| `id_contamovimento` | 16 (100%) | 1 |
| `id_convenio` | 16 (100%) | 1 |
| `tipo` | 16 (100%) | 'FD' |
| `status` | 16 (100%) | 'CA' |
| `documento` | 16 (100%) | '00' |
| `n_documento` | 16 (100%) | '112783' · '137836' · '165690' |
| `lancamento` | 16 (100%) | '2025-01-26' · '2025-06-16' · '2025-12-02' |
| `emissao` | 16 (100%) | '2025-01-26 11:16:33' · '2025-06-16 11:16:33' · '2025-12-02 11:16:33' |
| `vencimento` | 16 (100%) | '2025-02-25' · '2025-07-16' · '2026-01-01' |
| `parcela` | 16 (100%) | '1/1' |
| `valor_original` | 16 (100%) | 182.5200 · 2.1900 · 4.4800 |
| `valor_rec` | 16 (100%) | 0.0000 |
| `juros_rec` | 16 (100%) | 0.0000 |
| `multa_rec` | 16 (100%) | 0.0000 |
| `retencao_rec` | 16 (100%) | 0.0000 |
| `valor_arec` | 16 (100%) | 0.0000 |
| `valor_desconto` | 16 (100%) | 0.0000 |
| `obs` | 16 (100%) | 'MIGRACAO SISAUT: 2025-12-10 11:16:33' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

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

