# Gabarito — WEB Posto

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `webposto` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\WEB_POSTO` |
| Script de mapeamento | `2 - SCRIPT EXCEL NOVO.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `SCRIPT - EXCEL .txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.466 |
| `produto` | 8.095 |
| `ajusteestoque` | 3.288 |
| `estoquesaldo` | 3.288 |
| `estoque` | 3.288 |
| `cest` | 1.110 |
| `cliente` | 132 |
| `categoria` | 47 |
| `unidade` | 37 |
| `cst` | 23 |
| `grupotributacao` | 4 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **29.780** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.466 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10466 (100%) | 1 · 2 · 3 |
| `codigo` | 10466 (100%) | '00000000' · '01012100' · '02013000' |
| `aliquota_nacional` | 10466 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10466 (100%) | 6.2000 · 15.4500 · 23.7400 |
| `aliquota_estadual` | 10466 (100%) | 0.0000 · 17.0000 · 12.0000 |
| `aliquota_municipal` | 10466 (100%) | 0.0000 |
| `ativo` | 10466 (100%) | '1' |
| `vigenciainicio` | 10458 (100%) | '2024-05-20' |
| `vigenciafim` | 10458 (100%) | '2024-06-30' |
| `chave` | 10458 (100%) | '691A69' |
| `versao` | 10458 (100%) | '24.1.E' |
| `descricao` | 9776 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'ASININOS' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `produto` — 8.095 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8095 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 8095 (100%) | '00001' · '00003' · '00006' |
| `nome` | 8095 (100%) | 'BISCOITO PIRAQUE 140G' · 'VINHO CANTINA SERRA 1,5LT' · 'SUCO FRESH 10G' |
| `descricao` | 8095 (100%) | 'BISCOITO PIRAQUE 140' · 'VINHO CANTINA SERRA' · 'SUCO FRESH 10G' |
| `id_grupotributacao` | 8095 (100%) | 2 · 3 · 4 |
| `id_categoria` | 8095 (100%) | 10 · 9 · 21 |
| `id_cfop` | 8095 (100%) | 289 · 355 |
| `id_cst` | 8095 (100%) | 15 · 22 · 23 |
| `id_ncm` | 8095 (100%) | 171 · 227 · 1 |
| `id_cest` | 8095 (100%) | 181 · 232 · 1 |
| `id_fabricante` | 8095 (100%) | 1 |
| `id_fornecedor` | 8095 (100%) | 1 |
| `id_unidade` | 8095 (100%) | 1 · 9 · 21 |
| `id_subcategoria` | 8095 (100%) | 1 |
| `id_empresa` | 8095 (100%) | 1 |
| `pode_desconto` | 8095 (100%) | 'S' |
| `pode_fracionado` | 8095 (100%) | 'N' · 'S' |
| `pode_balanca` | 8095 (100%) | 'N' · 'S' |
| `pode_lote` | 8095 (100%) | 'N' |
| `pode_comissao` | 8095 (100%) | 'S' |
| `pode_lerpeso` | 8095 (100%) | 'N' |
| `pode_atualizarncm` | 8095 (100%) | 'S' |
| `datahora_cadastro` | 8095 (100%) | '2024-10-30 09:00:34' |
| `datahora_alteracao` | 8095 (100%) | '2024-10-30 09:00:35' · '2024-10-30 09:34:01' · '2024-10-30 09:31:41' |
| `preco_compra` | 8095 (100%) | 2.5700 · 5.5000 · 1.0000 |
| `valor_compra` | 8095 (100%) | 2.5700 · 5.5000 · 1.0000 |
| `preco_custo` | 8095 (100%) | 2.5700 · 5.5000 · 1.0000 |
| `custo_medio` | 8095 (100%) | 0.0000 |
| `preco_venda` | 8095 (100%) | 3.5000 · 11.5000 · 0.7500 |
| `margem_ideal` | 8095 (100%) | 0.0000 |
| `margem_lucro` | 8095 (100%) | 36.1900 · 109.0900 · 0.0000 |
| `desconto_max` | 8095 (100%) | 0.0000 |
| `preco_venda2` | 8095 (100%) | 0.0000 |
| `margem_lucro2` | 8095 (100%) | 0.0000 |
| `qtd_minimapv2` | 8095 (100%) | 0.0000 |
| `desconto_max2` | 8095 (100%) | 0.0000 |
| `preco_venda3` | 8095 (100%) | 0.0000 |
| `margem_lucro3` | 8095 (100%) | 0.0000 |
| `qtd_minimapv3` | 8095 (100%) | 0.0000 |
| `desconto_max3` | 8095 (100%) | 0.0000 |
| `preco_venda4` | 8095 (100%) | 0.0000 |
| `margem_lucro4` | 8095 (100%) | 0.0000 |
| `qtd_minimapv4` | 8095 (100%) | 0.0000 |
| `desconto_max4` | 8095 (100%) | 0.0000 |
| `preco_antigo` | 8095 (100%) | 0.0000 |
| `valor_frete` | 8095 (100%) | 0.0000 |
| `ipi` | 8095 (100%) | 0.0000 |
| `preco_promocao` | 8095 (100%) | 0.0000 |
| `comissao` | 8095 (100%) | 0.0000 |
| `comissao_valor` | 8095 (100%) | 0.0000 |
| `fidelidade_pontos` | 8095 (100%) | 0.0000 |
| `estoque` | 8095 (100%) | 5.0000 · 0.0000 · 10.0000 |
| `estoque_minimo` | 8095 (100%) | 0.0000 |
| `estoque_max` | 8095 (100%) | 0.0000 |
| `estoque_tara` | 8095 (100%) | 0.0000 |
| `qtd_embalagem` | 8095 (100%) | 1.0000 |
| `peso_bruto` | 8095 (100%) | 0.0000 |
| `peso_liquido` | 8095 (100%) | 0.0000 |
| `tipo_produto` | 8095 (100%) | 'PRODUTO' |
| `ativo` | 8095 (100%) | '1' |
| `observacoes` | 8095 (100%) | '\nPRODUTO DE MIGRACAO: 2024-10-30 09:01:37' |
| `rms_med` | 8095 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 8095 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 8095 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 8095 (100%) | 0.0000 |
| `comb_valorpartida` | 8095 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 8095 (100%) | 0.0000 |
| `med_podeatualizar` | 8095 (100%) | 'S' |
| `med_precovendafpop` | 8095 (100%) | 0.0000 |
| `med_margemfpop` | 8095 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 8095 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 8095 (100%) | 0.0000 |
| `med_apresentacaofpop` | 8095 (100%) | 0.0000 |
| `trib_issaliqsaida` | 8095 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 8095 (100%) | 17.0000 · 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 8095 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 8095 (100%) | 0.0000 |
| `trib_ipisaida` | 8095 (100%) | '53' |
| `trib_ipialiqsaida` | 8095 (100%) | 0.0000 |
| `trib_pissaida` | 8095 (100%) | '49' |
| `trib_pisaliqsaida` | 8095 (100%) | 0.0000 |
| `trib_cofinssaida` | 8095 (100%) | '49' |
| `trib_cofinsaliqsaida` | 8095 (100%) | 0.0000 |
| `trib_genero` | 8095 (100%) | '19' · '22' · '00' |
| `codigo_barras` | 7471 (92%) | '7891528038001' · '7899825509132' · '7896602901066' |
| `referencia` | 193 (2%) | '17897801300770' · '17891645107182' · '17891079012984' |
| `tipo_med` | 5 (0%) | ' ' |
| `tabela_med` | 5 (0%) | ' ' |
| `linha_med` | 5 (0%) | ' ' |
| `portaria_med` | 5 (0%) | ' ' |
| `med_classeterapeutica` | 5 (0%) | ' ' |
| `med_unidademedida` | 5 (0%) | ' ' |
| `med_usoprolongado` | 5 (0%) | ' ' |
| `comb_cprodanp` | 1 (0%) | '850101002' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 3.288 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3288 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3288 (100%) | 1 |
| `id_localestoque` | 3288 (100%) | 1 |
| `id_produto` | 3288 (100%) | 100000 · 100004 · 100005 |
| `id_usuario` | 3288 (100%) | 1 |
| `estoque_desejado` | 3288 (100%) | 5.0000 · 10.0000 · 12.0000 |
| `estoque_antigo` | 3288 (100%) | 0.0000 |
| `diferenca` | 3288 (100%) | 5.0000 · 10.0000 · 12.0000 |
| `data_hora` | 3288 (100%) | '2024-10-30 09:01:53' |
| `obs` | 3288 (100%) | 'MIGRACAO' |
| `status` | 3288 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.288 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3288 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3288 (100%) | 1 |
| `id_produto` | 3288 (100%) | 100000 · 100004 · 100005 |
| `id_localestoque` | 3288 (100%) | 1 |
| `quantidade` | 3288 (100%) | 5.0000 · 10.0000 · 12.0000 |
| `datahora_alteracao` | 3288 (100%) | '2024-10-30 09:01:53' |

### `estoque` — 3.288 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3288 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3288 (100%) | 1 |
| `id_localestoque` | 3288 (100%) | 1 |
| `id_controle` | 3288 (100%) | 1 · 2 · 3 |
| `id_produto` | 3288 (100%) | 100000 · 100004 · 100005 |
| `quantidade` | 3288 (100%) | 5.0000 · 10.0000 · 12.0000 |
| `data_hora` | 3288 (100%) | '2024-10-30 09:01:53' |
| `operacao` | 3288 (100%) | 'E' |
| `tipo` | 3288 (100%) | 'AE' |
| `descricao_tipo` | 3288 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3288 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.110 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1110 (100%) | 1 · 2 · 3 |
| `cest` | 1110 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1110 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1094 (99%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `cliente` — 132 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 132 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 132 (100%) | '00000000000' · '00000000000001' · '16534496755' |
| `ie_indicador` | 132 (100%) | '9' · '1' |
| `nome` | 132 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `limite_credito` | 132 (100%) | 0.0000 · 5000.0000 · 2000.0000 |
| `ativo` | 132 (100%) | '1' |
| `tipo` | 132 (100%) | 'F' · 'J' |
| `id_pais` | 132 (100%) | 34 |
| `id_estado` | 132 (100%) | 22 · 8 |
| `id_cidade` | 132 (100%) | 51 · 3145 · 3120 |
| `id_estado2` | 132 (100%) | 22 · 8 |
| `id_cidade2` | 132 (100%) | 51 · 3145 · 3120 |
| `id_empresa` | 132 (100%) | 1 |
| `renda_emp` | 132 (100%) | 0.0000 |
| `renda_conj` | 132 (100%) | 0.0000 |
| `data_cadastro` | 132 (100%) | '2019-09-25' · '2024-01-10' · '2024-01-26' |
| `datahora_alteracao` | 132 (100%) | '2024-10-16 08:26:10' · '2024-10-30 09:00:30' · '2024-10-30 09:40:51' |
| `poupanca` | 132 (100%) | 0.0000 |
| `pode_aprazo` | 132 (100%) | 'S' |
| `pode_cartacobranca` | 132 (100%) | 'S' |
| `tabela_preco` | 132 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 132 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 132 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 132 (100%) | 0.0000 |
| `avalista_fone` | 130 (98%) | '(  )    -    ' |
| `ie` | 130 (98%) | 'ISENTO' · 'NÃO CONTRIBUINTE' |
| `razao_social` | 130 (98%) | 'CONSUMIDOR FINAL' · 'YURE NEGRIS' · 'AGRO PET' |
| `obs` | 130 (98%) | 'Tel: \nFax: \ncel: ' · 'Tel: \nFax: \ncel: (27)99777-3453' · 'Tel: \nFax: (\ncel: (27)99234-7413' |
| `nascimento_adi` | 130 (98%) | '2024-03-01' · '2024-10-29' · '2024-03-30' |
| `numero_cartao` | 130 (98%) | '00001' · '00002' · '00003' |
| `avalista_cpf` | 129 (98%) | '   .   .   -  ' |
| `endereco` | 129 (98%) | 'RUA TRINTA E DOIS' · 'RUA TRINTA E SEIS' · 'RUA TRINTA E QUATRO' |
| `cep` | 129 (98%) | '29936816' · '29936818' · '29936817' |
| `bairro` | 128 (97%) | 'COHAB' · 'FORNO VELHO' · 'PARQUE WOSTITON' |
| `numero` | 52 (39%) | 'SN' · 'S N' · '38' |
| `telefone` | 8 (6%) | '(27)99777-3453' · '(27)99234-7413' · '(27)99999-9999' |
| `sexo_adi` | 5 (4%) | ' ' |
| `estcivil_adi` | 5 (4%) | ' ' |
| `tel_comercial` | 2 (2%) | '(27)93327-0608' · '(27)99990-8293' |
| `fax` | 1 (1%) | '(27)93344-1516' |

_Sempre vazias:_ `im`, `rg`, `isuf`, `referencia`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`
 _(+30)_

### `categoria` — 47 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 47 (100%) | 1 · 2 · 3 |
| `nome` | 47 (100%) | 'PADRAO' · 'ABSORVERTES' · 'ACETONA' |
| `comissao` | 47 (100%) | 0.0000 |
| `pode_gourmet` | 47 (100%) | 'SIM' |
| `datahora_alteracao` | 47 (100%) | '2024-10-16 08:26:10' · '2024-10-29 17:49:51' |
| `ativo` | 47 (100%) | 1 |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 37 (100%) | '2024-10-16 08:26:10' · '2024-10-29 17:50:52' |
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

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 49 * 49  /  ORIGE · '\|  CST 500  /  CFOP 5405  /  PIS e COFINS 49 * 49  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'ES' |
| `id_estado` | 4 (100%) | 14 · 8 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cest` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 15 · 22 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `icms_saida_aliquota` | 4 (100%) | 0.0000 · 17.0000 |
| `icms_saida_aliquota_red_base_calc` | 4 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 4 (100%) | 0.0000 |
| `icms_pode_desonerado` | 4 (100%) | 'NAO' |
| `pis_saida` | 4 (100%) | '07' · '49' |
| `pis_saida_aliquota` | 4 (100%) | 0.0000 |
| `cofins_saida` | 4 (100%) | '07' · '49' |
| `cofins_saida_aliquota` | 4 (100%) | 0.0000 |
| `ipi_cst` | 4 (100%) | '53' |
| `ipi_aliquota` | 4 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 4 (100%) | '999' |
| `preco_cmv` | 4 (100%) | 0.0000 |
| `datahora_alteracao` | 4 (100%) | '2024-10-16 08:26:10' · '2024-10-30 09:02:07' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '00' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 3 (75%) | 0.0000 |
| `icms_desonerado_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota` | 3 (75%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 3 (75%) | 0.0000 |
| `icms_st_aliquota` | 3 (75%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 3 (75%) | 0.0000 |
| `icms_isencao_aliquota` | 3 (75%) | 0.0000 |
| `icms_iva` | 3 (75%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-10-16 08:26:10' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-10-16 08:26:10' |
| `ativo` | 1 (100%) | '1' |

