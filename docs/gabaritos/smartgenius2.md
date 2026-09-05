# Gabarito — Smart Genius (2)

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `smartgenius2` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SMART GENIUS (2)` |
| Script de mapeamento | `LicenseKey.txt` |
| Script de mapeamento | `OBS.txt` |
| Script de mapeamento | `SCRIPT GENIIUSS.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.512 |
| `produto` | 6.504 |
| `ajusteestoque` | 3.112 |
| `estoquesaldo` | 3.112 |
| `estoque` | 3.112 |
| `receber` | 1.638 |
| `cest` | 1.250 |
| `cliente` | 1.220 |
| `grupotributacao` | 460 |
| `pagar` | 335 |
| `unidade` | 74 |
| `fornecedor` | 70 |
| `cst` | 23 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **31.425** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.512 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10512 (100%) | 1 · 2 · 3 |
| `codigo` | 10512 (100%) | '00000000' · '01022919' · '15180090' |
| `aliquota_nacional` | 10512 (100%) | 13.4500 · 14.9600 · 13.6300 |
| `aliquota_internacional` | 10512 (100%) | 15.4500 · 16.5900 · 15.9300 |
| `aliquota_estadual` | 10512 (100%) | 18.0000 · 12.0000 · 25.0000 |
| `aliquota_municipal` | 10512 (100%) | 0.0000 |
| `ativo` | 10512 (100%) | '1' |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `descricao` | 10082 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '02' · '01' · '10' |

### `produto` — 6.504 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6504 (100%) | 100000 · 100001 · 100002 |
| `nome` | 6504 (100%) | 'CAL VIRGEM 20KG' · 'TIJOLO 8F - 9X19X19' · 'SUBIST / TRIBUTR' |
| `id_grupotributacao` | 6504 (100%) | 13 · 270 · 3 |
| `id_categoria` | 6504 (100%) | 1 |
| `id_cfop` | 6504 (100%) | 289 · 355 |
| `id_cst` | 6504 (100%) | 14 · 15 · 22 |
| `id_ncm` | 6504 (100%) | 10 · 253 · 1 |
| `id_cest` | 6504 (100%) | 1 |
| `id_fabricante` | 6504 (100%) | 1 |
| `id_fornecedor` | 6504 (100%) | 1 |
| `id_unidade` | 6504 (100%) | 1 · 41 · 16 |
| `id_subcategoria` | 6504 (100%) | 1 |
| `id_empresa` | 6504 (100%) | 1 |
| `pode_desconto` | 6504 (100%) | 'S' |
| `pode_fracionado` | 6504 (100%) | 'N' · 'S' |
| `pode_balanca` | 6504 (100%) | 'N' · 'S' |
| `pode_lote` | 6504 (100%) | 'N' |
| `pode_comissao` | 6504 (100%) | 'S' |
| `pode_lerpeso` | 6504 (100%) | 'N' |
| `pode_atualizarncm` | 6504 (100%) | 'S' |
| `pode_producao_propria` | 6504 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 6504 (100%) | '2025-10-29 16:54:53' |
| `datahora_alteracao` | 6504 (100%) | '2025-10-29 16:54:54' · '2025-10-29 16:57:37' |
| `preco_compra` | 6504 (100%) | 16.5000 · 0.7000 · 1.0000 |
| `valor_compra` | 6504 (100%) | 16.5000 · 0.7000 · 1.0000 |
| `preco_custo` | 6504 (100%) | 16.5000 · 0.7000 · 1.0000 |
| `custo_medio` | 6504 (100%) | 0.0000 |
| `preco_pmc` | 6504 (100%) | 0.0000 |
| `preco_venda` | 6504 (100%) | 22.9000 · 0.9900 · 1.0000 |
| `margem_ideal` | 6504 (100%) | 0.0000 |
| `margem_lucro` | 6504 (100%) | 38.7900 · 41.4300 · 0.0000 |
| `desconto_max` | 6504 (100%) | 0.0000 |
| `preco_venda2` | 6504 (100%) | 0.0000 |
| `margem_lucro2` | 6504 (100%) | 0.0000 |
| `qtd_minimapv2` | 6504 (100%) | 0.0000 |
| `desconto_max2` | 6504 (100%) | 0.0000 |
| `preco_venda3` | 6504 (100%) | 0.0000 |
| `margem_lucro3` | 6504 (100%) | 0.0000 |
| `qtd_minimapv3` | 6504 (100%) | 0.0000 |
| `desconto_max3` | 6504 (100%) | 0.0000 |
| `preco_venda4` | 6504 (100%) | 0.0000 |
| `margem_lucro4` | 6504 (100%) | 0.0000 |
| `qtd_minimapv4` | 6504 (100%) | 0.0000 |
| `desconto_max4` | 6504 (100%) | 0.0000 |
| `preco_antigo` | 6504 (100%) | 0.0000 |
| `valor_frete` | 6504 (100%) | 0.0000 |
| `ipi` | 6504 (100%) | 0.0000 |
| `preco_promocao` | 6504 (100%) | 0.0000 |
| `comissao` | 6504 (100%) | 0.0000 |
| `comissao_valor` | 6504 (100%) | 0.0000 |
| `fidelidade_pontos` | 6504 (100%) | 0.0000 |
| `estoque` | 6504 (100%) | 0.0000 · 1.0000 · 45.0000 |
| `estoque_minimo` | 6504 (100%) | 0.0000 · 100.0000 · 10.0000 |
| `estoque_max` | 6504 (100%) | 0.0000 |
| `estoque_tara` | 6504 (100%) | 0.0000 |
| `qtd_embalagem` | 6504 (100%) | 1.0000 |
| `peso_bruto` | 6504 (100%) | 0.0000 |
| `peso_liquido` | 6504 (100%) | 0.0000 |
| `tipo_produto` | 6504 (100%) | 'PRODUTO' |
| `ativo` | 6504 (100%) | '1' |
| `observacoes` | 6504 (100%) | '\nPRODUTO DE MIGRACAO: 2025-10-29 16:56:13' |
| `rms_med` | 6504 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 6504 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 6504 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 6504 (100%) | 0.0000 |
| `comb_valorpartida` | 6504 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 6504 (100%) | 0.0000 |
| `med_podeatualizar` | 6504 (100%) | 'S' |
| `med_precovendafpop` | 6504 (100%) | 0.0000 |
| `med_margemfpop` | 6504 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 6504 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 6504 (100%) | 0.0000 |
| `med_apresentacaofpop` | 6504 (100%) | 0.0000 |
| `trib_issaliqsaida` | 6504 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 6504 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 6504 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 6504 (100%) | 0.0000 |
| `trib_ipisaida` | 6504 (100%) | '53' |
| `trib_ipialiqsaida` | 6504 (100%) | 0.0000 |
| `trib_pissaida` | 6504 (100%) | '07' |
| `trib_pisaliqsaida` | 6504 (100%) | 0.0000 |
| `trib_cofinssaida` | 6504 (100%) | '07' |
| `trib_cofinsaliqsaida` | 6504 (100%) | 0.0000 |
| `trib_genero` | 6504 (100%) | '25' · '76' · '00' |
| `trib_fatorunidade` | 6504 (100%) | 0.0000 |
| `codigo_barras` | 4111 (63%) | '0000000000031' · '0000000000130' · '0000000000444' |
| `codigo` | 2393 (37%) | '00000' · '000000' · '0000000' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `referencia`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 3.112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3112 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3112 (100%) | 1 |
| `id_localestoque` | 3112 (100%) | 1 |
| `id_naturezaoperacao` | 3112 (100%) | 13 |
| `id_produto` | 3112 (100%) | 100003 · 100004 · 100005 |
| `id_usuario` | 3112 (100%) | 1 |
| `estoque_desejado` | 3112 (100%) | 1.0000 · 45.0000 · 15.0000 |
| `estoque_antigo` | 3112 (100%) | 0.0000 |
| `diferenca` | 3112 (100%) | 1.0000 · 45.0000 · 15.0000 |
| `data_hora` | 3112 (100%) | '2025-10-29 16:56:28' |
| `obs` | 3112 (100%) | 'MIGRACAO' |
| `status` | 3112 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3112 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3112 (100%) | 1 |
| `id_produto` | 3112 (100%) | 100003 · 100004 · 100005 |
| `id_localestoque` | 3112 (100%) | 1 |
| `quantidade` | 3112 (100%) | 1.0000 · 45.0000 · 15.0000 |
| `datahora_alteracao` | 3112 (100%) | '2025-10-29 16:56:28' |

### `estoque` — 3.112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3112 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3112 (100%) | 1 |
| `id_localestoque` | 3112 (100%) | 1 |
| `id_naturezaoperacao` | 3112 (100%) | 13 |
| `id_controle` | 3112 (100%) | 1 · 2 · 3 |
| `id_produto` | 3112 (100%) | 100003 · 100004 · 100005 |
| `quantidade` | 3112 (100%) | 1.0000 · 45.0000 · 15.0000 |
| `data_hora` | 3112 (100%) | '2025-10-29 16:56:28' |
| `operacao` | 3112 (100%) | 'E' |
| `tipo` | 3112 (100%) | 'AE' |
| `descricao_tipo` | 3112 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3112 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `receber` — 1.638 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1638 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1638 (100%) | 1 |
| `id_cliente` | 1638 (100%) | 326 · 705 · 288 |
| `id_usuario` | 1638 (100%) | 1 |
| `id_cobrador` | 1638 (100%) | 1 |
| `id_vendedor` | 1638 (100%) | 1 |
| `id_operador` | 1638 (100%) | 1 |
| `id_pagamento` | 1638 (100%) | 6 |
| `id_planocontas` | 1638 (100%) | 29 |
| `id_contamovimento` | 1638 (100%) | 1 |
| `id_convenio` | 1638 (100%) | 1 |
| `tipo` | 1638 (100%) | 'FD' |
| `status` | 1638 (100%) | 'CA' |
| `documento` | 1638 (100%) | '00' |
| `n_documento` | 1638 (100%) | '011025144812' · '0115515151' · '0124826346' |
| `lancamento` | 1638 (100%) | '2025-10-01' · '2024-06-10' · '2025-04-30' |
| `emissao` | 1638 (100%) | '2025-10-01 16:53:16' · '2024-06-10 16:53:16' · '2025-04-30 16:53:16' |
| `vencimento` | 1638 (100%) | '2025-10-04' · '2024-06-05' · '2025-04-30' |
| `parcela` | 1638 (100%) | '1/1' |
| `valor_original` | 1638 (100%) | 3132.9000 · 992.2200 · 854.6000 |
| `valor_rec` | 1638 (100%) | 0.0000 |
| `juros_rec` | 1638 (100%) | 0.0000 |
| `multa_rec` | 1638 (100%) | 0.0000 |
| `retencao_rec` | 1638 (100%) | 0.0000 |
| `valor_arec` | 1638 (100%) | 0.0000 |
| `valor_desconto` | 1638 (100%) | 0.0000 |
| `obs` | 1638 (100%) | 'MIGRACAO GESTOR FLEX: 2025-10-29 16:53:16' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `cliente` — 1.220 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1220 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1220 (100%) | '9' · '1' |
| `numero` | 1220 (100%) | 'SN' |
| `limite_credito` | 1220 (100%) | 0.0000 |
| `tipo` | 1220 (100%) | 'F' · 'J' |
| `id_pais` | 1220 (100%) | 34 |
| `id_estado` | 1220 (100%) | 22 · 24 |
| `id_cidade` | 1220 (100%) | 51 · 3727 |
| `id_estado2` | 1220 (100%) | 22 · 24 |
| `id_cidade2` | 1220 (100%) | 51 · 3727 |
| `id_empresa` | 1220 (100%) | 1 |
| `renda_emp` | 1220 (100%) | 0.0000 |
| `renda_conj` | 1220 (100%) | 0.0000 |
| `data_cadastro` | 1220 (100%) | '2019-09-25' · '2025-10-29' |
| `datahora_alteracao` | 1220 (100%) | '2025-10-03 14:18:51' · '2025-10-29 16:54:33' · '2025-10-29 16:57:17' |
| `poupanca` | 1220 (100%) | 0.0000 |
| `pode_aprazo` | 1220 (100%) | 'S' |
| `pode_cartacobranca` | 1220 (100%) | 'S' |
| `tabela_preco` | 1220 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1220 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1220 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 1220 (100%) | 0.0000 |
| `nome` | 1219 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ESTILO RUSTICO MAT P/ CONST' |
| `ativo` | 1219 (100%) | '1' |
| `avalista_cpf` | 1219 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1219 (100%) | '(  )    -    ' |
| `obs` | 1218 (100%) | 'TELEFONE: (__)____-____\nCELULAR: (__)_____-____\nSISTEMA S · 'TELEFONE: (43)9657-7851\nCELULAR: (__)_____-____\nSISTEMA S · 'TELEFONE: (14)3324-5805\nCELULAR: (14)99147-3711\nSISTEMA S |
| `numero_cartao` | 1218 (100%) | '10' · '100' · '1000' |
| `razao_social` | 1217 (100%) | 'ESTILO RUSTICO MAT P/ CONST' · 'P. M. B. MATERIAIS PARA CONSTRUCOES LTDA' · 'CARVALHO ENGENHARIA E GESTAO LTDA' |
| `cep` | 1091 (89%) | '________' · '86390000' · '18900970' |
| `endereco` | 924 (76%) | 'R DR GENARO REZENDE, 1053' · 'EST SANTA CRUZ DO RIO PARDO, SN' · 'RUA JOSE FANTINATTI , N -141' |
| `bairro` | 883 (72%) | 'CENTRO' · 'ZONA RURAL' · 'OURINHOS CONSTANTE I' |
| `tel_comercial` | 766 (63%) | '(__)_____-____' · '(14)99147-3711' · '(14)99115-5341' |
| `cpf_cnpj` | 722 (59%) | '00000000000' · '40622460000176' · '03318652000167' |
| `telefone` | 365 (30%) | '(__)____-____' · '(43)9657-7851' · '(14)3324-5805' |
| `rg` | 197 (16%) | '49969305' · '14259996' · '304211205' |
| `ie` | 183 (15%) | '495320562119' · '9041992651' · '677003515117' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `referencia`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `grupotributacao` — 460 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 460 (100%) | 1 · 2 · 3 |
| `nome` | 460 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 101 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 460 (100%) | 'PA' · 'SP' |
| `id_estado` | 460 (100%) | 14 · 24 |
| `id_ncm` | 460 (100%) | 1 · 2 · 3 |
| `id_cest` | 460 (100%) | 1 |
| `id_cst` | 460 (100%) | 14 · 15 · 22 |
| `id_cfop` | 460 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 460 (100%) | 414 |
| `id_cfop_devolucao` | 460 (100%) | 23 |
| `id_cfop_transferencia` | 460 (100%) | 311 |
| `ncm` | 460 (100%) | '00000000' · '01022919' · '15180090' |
| `icms_saida_aliquota` | 460 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 460 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 460 (100%) | 0.0000 |
| `icms_pode_desonerado` | 460 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 460 (100%) | 0.0000 |
| `pis_saida` | 460 (100%) | '07' |
| `pis_saida_aliquota` | 460 (100%) | 0.0000 |
| `cofins_saida` | 460 (100%) | '07' |
| `cofins_saida_aliquota` | 460 (100%) | 0.0000 |
| `ipi_cst` | 460 (100%) | '53' |
| `ipi_aliquota` | 460 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 460 (100%) | '999' |
| `preco_cmv` | 460 (100%) | 0.0000 |
| `datahora_alteracao` | 460 (100%) | '2025-10-03 14:18:51' · '2025-10-29 16:57:12' |
| `ativo` | 460 (100%) | '1' |
| `genero` | 459 (100%) | '00' · '01' · '15' |
| `icms_difererimento_aliquota` | 459 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `pagar` — 335 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 335 (100%) | 1 · 2 · 3 |
| `id_usuario` | 335 (100%) | 1 |
| `id_empresa` | 335 (100%) | 1 |
| `id_pagamento` | 335 (100%) | 46 |
| `id_planocontas` | 335 (100%) | 108 |
| `id_fornecedor` | 335 (100%) | 10 · 4 · 31 |
| `id_contamovimento` | 335 (100%) | 1 |
| `tipo` | 335 (100%) | 'FP' |
| `status` | 335 (100%) | 'CA' |
| `lancamento` | 335 (100%) | '2022-08-24' · '2022-09-23' · '2025-01-01' |
| `emissao` | 335 (100%) | '2022-08-24 00:00:00' · '2022-09-23 00:00:00' · '2025-01-01 00:00:00' |
| `vencimento` | 335 (100%) | '2022-09-14' · '2022-09-28' · '2022-10-11' |
| `parcela` | 335 (100%) | '1/1' |
| `valor_original` | 335 (100%) | 604.9000 · 417.1900 · 417.3200 |
| `valor` | 335 (100%) | 604.9000 · 417.1900 · 417.3200 |
| `valor_desc` | 335 (100%) | 0.0000 |
| `valor_pag` | 335 (100%) | 0.0000 |
| `juros_pag` | 335 (100%) | 0.0000 |
| `multa_pag` | 335 (100%) | 0.0000 |
| `multa` | 335 (100%) | 0.0000 |
| `juros` | 335 (100%) | 0.0000 |
| `valor_arec` | 335 (100%) | 0.0000 |
| `obs` | 335 (100%) | 'MIGRACAO gestao flex:  2025-10-29 16:31:16' |
| `documento` | 103 (31%) | '1470041' · '467108' · '599800' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `unidade` — 74 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 74 (100%) | 1 · 2 · 3 |
| `descricao` | 74 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 74 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 74 (100%) | '2025-10-03 14:18:51' · '2025-10-29 16:09:22' |
| `ativo` | 74 (100%) | '1' |
| `nome` | 21 (28%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 70 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 70 (100%) | 1 · 2 · 3 |
| `id_empresa` | 70 (100%) | 1 |
| `id_estado` | 70 (100%) | 14 · 24 · 17 |
| `id_cidade` | 70 (100%) | 184 · 3728 · 3569 |
| `tipo` | 70 (100%) | 'J' |
| `tipo_fornecedor` | 70 (100%) | 'SEL' · 'Outros' |
| `nome` | 70 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FUNDITEX INDUSTRIA E COMERCIO DE FUNDIDOS LTDA ME' |
| `razao_social` | 70 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FUNDITEX INDUSTRIA E COMERCIO DE FUNDIDOS LTDA ME' |
| `cnpj_cpf` | 70 (100%) | '00.000.000/0000-00' · '11.507.224/0001-00' · '76.639.285/0043-26' |
| `fone` | 70 (100%) | '(  )     -   ' · '(  )     -    ' · '(__)_____-___' |
| `fax` | 70 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 70 (100%) | '1' |
| `bairro` | 69 (99%) | 'SEM BAIRRO' · 'DISTRITO INDUSTRIAL' · 'DISTRITO INDUSTRIAL NOVO TEMPO' |
| `cep` | 68 (97%) | '18800000' · '13360000' · '14405252' |
| `codigo` | 68 (97%) | 1 · 2 · 3 |
| `endereco` | 67 (96%) | 'RUA JOAQUIM FRANCO DA SILVA, 139' · 'R DR HUMBERTO ANNICCHINO, 415' · 'AVENIDA CHICO JULIO, 4236' |
| `ie` | 66 (94%) | '537093805114' · '253052460115' · '310466965114' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`, `obs`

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

