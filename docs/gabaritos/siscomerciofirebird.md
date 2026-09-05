# Gabarito — Siscomercio - Firebird

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `siscomerciofirebird` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SISCOMERCIO - FIREBIRD` |
| Script de mapeamento | `SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.509 |
| `cest` | 1.245 |
| `produto` | 420 |
| `ajusteestoque` | 291 |
| `estoquesaldo` | 291 |
| `estoque` | 291 |
| `cliente` | 267 |
| `pagar` | 161 |
| `receber` | 143 |
| `grupotributacao` | 73 |
| `unidade` | 38 |
| `cst` | 23 |
| `fornecedor` | 18 |
| `categoria` | 12 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **13.784** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.509 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10509 (100%) | 1 · 2 · 3 |
| `codigo` | 10509 (100%) | '00000000' · '04012090' · '21069030' |
| `aliquota_nacional` | 10509 (100%) | 13.4500 · 16.7500 · 16.8700 |
| `aliquota_internacional` | 10509 (100%) | 15.4500 · 19.9300 · 21.7900 |
| `aliquota_estadual` | 10509 (100%) | 20.5000 · 4.0000 · 5.6000 |
| `aliquota_municipal` | 10509 (100%) | 0.0000 |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `ativo` | 10509 (100%) | '1' |
| `descricao` | 10445 (99%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '02' · '03' |

### `cest` — 1.245 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1245 (100%) | 1 · 2 · 3 |
| `cest` | 1245 (100%) | '0000000' · '0600700' · '0800400' |
| `ncm` | 1245 (100%) | '00000000' · '2710193' · '8201' |
| `descricao` | 1245 (100%) | 'PADRAO' · 'aleos lubrificantes' · 'Pas, alviaes, picaretas, enxadas, sachos, forcados e forqui |

### `produto` — 420 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 420 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 420 (100%) | '2' · '3' · '4' |
| `referencia` | 420 (100%) | '5105' · 'R329' · 'R790' |
| `nome` | 420 (100%) | 'BOVIFORT RF 200ML' · 'SULFA INJ 50ML BORGAL' · 'DIP INJ 50ML D-500' |
| `descricao` | 420 (100%) | 'BOVIFORT RF 200ML' · 'SULFA INJ 50ML BORGAL' · 'DIP INJ 50ML D-500' |
| `id_grupotributacao` | 420 (100%) | 25 · 41 · 36 |
| `id_categoria` | 420 (100%) | 9 · 12 · 3 |
| `id_cfop` | 420 (100%) | 289 · 355 |
| `id_cst` | 420 (100%) | 5 · 1 · 9 |
| `id_ncm` | 420 (100%) | 21 · 36 · 32 |
| `id_cest` | 420 (100%) | 11 · 12 · 1 |
| `id_fabricante` | 420 (100%) | 1 |
| `id_fornecedor` | 420 (100%) | 1 |
| `id_unidade` | 420 (100%) | 1 · 21 · 2 |
| `id_subcategoria` | 420 (100%) | 1 |
| `id_empresa` | 420 (100%) | 1 |
| `pode_desconto` | 420 (100%) | 'S' |
| `pode_fracionado` | 420 (100%) | 'N' |
| `pode_balanca` | 420 (100%) | 'N' |
| `pode_lote` | 420 (100%) | 'N' |
| `pode_comissao` | 420 (100%) | 'S' |
| `pode_lerpeso` | 420 (100%) | 'N' |
| `pode_atualizarncm` | 420 (100%) | 'S' |
| `pode_producao_propria` | 420 (100%) | 'n' |
| `datahora_cadastro` | 420 (100%) | '2026-03-11 16:17:17' |
| `datahora_alteracao` | 420 (100%) | '2026-03-11 16:17:17' |
| `preco_compra` | 420 (100%) | 39.9500 · 59.4100 · 20.8500 |
| `valor_compra` | 420 (100%) | 39.9500 · 59.4100 · 20.8500 |
| `preco_custo` | 420 (100%) | 39.9500 · 59.4100 · 20.8500 |
| `custo_medio` | 420 (100%) | 0.0000 |
| `preco_pmc` | 420 (100%) | 0.0000 |
| `preco_venda` | 420 (100%) | 45.0000 · 66.0000 · 26.0000 |
| `margem_ideal` | 420 (100%) | 0.0000 |
| `margem_lucro` | 420 (100%) | 12.6400 · 11.0900 · 24.7000 |
| `desconto_max` | 420 (100%) | 0.0000 |
| `preco_venda2` | 420 (100%) | 0.0000 |
| `margem_lucro2` | 420 (100%) | 0.0000 |
| `qtd_minimapv2` | 420 (100%) | 0.0000 |
| `desconto_max2` | 420 (100%) | 0.0000 |
| `preco_venda3` | 420 (100%) | 0.0000 |
| `margem_lucro3` | 420 (100%) | 0.0000 |
| `qtd_minimapv3` | 420 (100%) | 0.0000 |
| `desconto_max3` | 420 (100%) | 0.0000 |
| `preco_venda4` | 420 (100%) | 0.0000 |
| `margem_lucro4` | 420 (100%) | 0.0000 |
| `qtd_minimapv4` | 420 (100%) | 0.0000 |
| `desconto_max4` | 420 (100%) | 0.0000 |
| `preco_antigo` | 420 (100%) | 0.0000 |
| `valor_frete` | 420 (100%) | 0.0000 |
| `ipi` | 420 (100%) | 0.0000 |
| `preco_promocao` | 420 (100%) | 0.0000 |
| `comissao` | 420 (100%) | 0.0000 |
| `comissao_valor` | 420 (100%) | 0.0000 |
| `fidelidade_pontos` | 420 (100%) | 0.0000 |
| `estoque` | 420 (100%) | 8.0000 · 4.0000 · 0.0000 |
| `estoque_minimo` | 420 (100%) | 5.0000 · 2.0000 · 1.0000 |
| `estoque_max` | 420 (100%) | 0.0000 |
| `estoque_tara` | 420 (100%) | 0.0000 |
| `qtd_embalagem` | 420 (100%) | 1.0000 |
| `peso_bruto` | 420 (100%) | 0.0000 |
| `peso_liquido` | 420 (100%) | 0.0000 |
| `tipo_produto` | 420 (100%) | 'PRODUTO' |
| `ativo` | 420 (100%) | '1' |
| `observacoes` | 420 (100%) | '\nPRODUTO DE MIGRACAO: 2026-03-11 16:17:18' |
| `rms_med` | 420 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 420 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 420 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 420 (100%) | 0.0000 |
| `comb_valorpartida` | 420 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 420 (100%) | 0.0000 |
| `med_podeatualizar` | 420 (100%) | 'S' |
| `med_precovendafpop` | 420 (100%) | 0.0000 |
| `med_margemfpop` | 420 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 420 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 420 (100%) | 0.0000 |
| `med_apresentacaofpop` | 420 (100%) | 0.0000 |
| `trib_issaliqsaida` | 420 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 420 (100%) | 20.5000 · 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 420 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 420 (100%) | 0.0000 |
| `trib_ipisaida` | 420 (100%) | '53' |
| `trib_ipialiqsaida` | 420 (100%) | 0.0000 |
| `trib_pissaida` | 420 (100%) | '07' |
| `trib_pisaliqsaida` | 420 (100%) | 0.0000 |
| `trib_cofinssaida` | 420 (100%) | '07' |
| `trib_cofinsaliqsaida` | 420 (100%) | 0.0000 |
| `trib_genero` | 420 (100%) | '30' · '38' · '90' |
| `trib_fatorunidade` | 420 (100%) | 0.0000 |
| `codigo_barras` | 402 (96%) | '7898700600056' · '7896185979360' · '7898049710386' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `trib_unidadetributavel`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 291 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 291 (100%) | 1 · 2 · 3 |
| `id_empresa` | 291 (100%) | 1 |
| `id_localestoque` | 291 (100%) | 1 |
| `id_naturezaoperacao` | 291 (100%) | 13 |
| `id_produto` | 291 (100%) | 100000 · 100001 · 100005 |
| `id_usuario` | 291 (100%) | 1 |
| `estoque_desejado` | 291 (100%) | 8.0000 · 4.0000 · 5.0000 |
| `estoque_antigo` | 291 (100%) | 0.0000 |
| `diferenca` | 291 (100%) | 8.0000 · 4.0000 · 5.0000 |
| `data_hora` | 291 (100%) | '2026-03-11 16:17:18' |
| `obs` | 291 (100%) | 'MIGRACAO' |
| `status` | 291 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 291 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 291 (100%) | 1 · 2 · 3 |
| `id_empresa` | 291 (100%) | 1 |
| `id_produto` | 291 (100%) | 100000 · 100001 · 100005 |
| `id_localestoque` | 291 (100%) | 1 |
| `quantidade` | 291 (100%) | 8.0000 · 4.0000 · 5.0000 |
| `datahora_alteracao` | 291 (100%) | '2026-03-11 16:17:18' |

### `estoque` — 291 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 291 (100%) | 1 · 2 · 3 |
| `id_empresa` | 291 (100%) | 1 |
| `id_localestoque` | 291 (100%) | 1 |
| `id_naturezaoperacao` | 291 (100%) | 13 |
| `id_controle` | 291 (100%) | 1 · 2 · 3 |
| `id_produto` | 291 (100%) | 100000 · 100001 · 100005 |
| `quantidade` | 291 (100%) | 8.0000 · 4.0000 · 5.0000 |
| `data_hora` | 291 (100%) | '2026-03-11 16:17:18' |
| `operacao` | 291 (100%) | 'E' |
| `tipo` | 291 (100%) | 'AEC' |
| `descricao_tipo` | 291 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 291 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 267 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 267 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 267 (100%) | '9' |
| `nome` | 267 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 267 (100%) | 'SN' |
| `limite_credito` | 267 (100%) | 0.0000 |
| `ativo` | 267 (100%) | '1' |
| `tipo` | 267 (100%) | 'F' |
| `id_pais` | 267 (100%) | 34 |
| `id_estado` | 267 (100%) | 22 · 16 |
| `id_cidade` | 267 (100%) | 51 · 1568 · 1524 |
| `id_estado2` | 267 (100%) | 22 · 16 |
| `id_cidade2` | 267 (100%) | 51 · 1568 · 1524 |
| `id_empresa` | 267 (100%) | 1 |
| `renda_emp` | 267 (100%) | 0.0000 |
| `renda_conj` | 267 (100%) | 0.0000 |
| `data_cadastro` | 267 (100%) | '2019-09-25' · '2026-03-11' |
| `datahora_alteracao` | 267 (100%) | '2025-10-06 08:30:33' · '2026-03-11 16:17:17' |
| `poupanca` | 267 (100%) | 0.0000 |
| `pode_aprazo` | 267 (100%) | 'S' |
| `pode_cartacobranca` | 267 (100%) | 'S' |
| `tabela_preco` | 267 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 267 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 267 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 267 (100%) | '   .   .   -  ' |
| `avalista_fone` | 267 (100%) | '(  )    -    ' |
| `avalista_renda` | 267 (100%) | 0.0000 |
| `razao_social` | 265 (99%) | 'CONSUMIDOR FINAL' · 'LUCIANO BALANCO' · 'EDUARDO PAZ' |
| `obs` | 265 (99%) | 'TELEFONE: \nCELULAR: \nFAX: ' |
| `numero_cartao` | 265 (99%) | '1' · '18' · '19' |
| `bairro` | 262 (98%) | 'ZONA RURAL' · 'ZONA RUAL' · 'ZONRA RURAL' |
| `cep` | 242 (91%) | '56540000' · '54560000' · '56550000' |
| `endereco` | 19 (7%) | 'BOQUEIRAO' · 'BOQUEIRCAO' · 'BOQUEIRA' |
| `cpf_cnpj` | 2 (1%) | '00000000000' |
| `sexo_adi` | 2 (1%) | ' ' |
| `estcivil_adi` | 2 (1%) | ' ' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `referencia`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`
 _(+35)_

### `pagar` — 161 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 161 (100%) | 1 · 2 · 3 |
| `id_usuario` | 161 (100%) | 1 |
| `id_empresa` | 161 (100%) | 1 |
| `id_pagamento` | 161 (100%) | 46 |
| `id_planocontas` | 161 (100%) | 108 |
| `id_fornecedor` | 161 (100%) | 3 · 4 · 5 |
| `id_contamovimento` | 161 (100%) | 1 |
| `tipo` | 161 (100%) | 'FP' |
| `status` | 161 (100%) | 'CA' |
| `documento` | 161 (100%) | '001' · '002' · '003' |
| `lancamento` | 161 (100%) | '2025-06-06' · '2025-06-08' · '2025-06-11' |
| `emissao` | 161 (100%) | '2025-06-06 00:00:00' · '2025-06-08 00:00:00' · '2025-06-11 00:00:00' |
| `vencimento` | 161 (100%) | '2025-04-23' · '2025-04-30' · '2025-05-07' |
| `parcela` | 161 (100%) | '1/1' |
| `valor_original` | 161 (100%) | 3952.5400 · 3952.5500 · 4821.6900 |
| `valor` | 161 (100%) | 3952.5400 · 3952.5500 · 4821.6900 |
| `valor_desc` | 161 (100%) | 0.0000 |
| `valor_pag` | 161 (100%) | 0.0000 |
| `juros_pag` | 161 (100%) | 0.0000 |
| `multa_pag` | 161 (100%) | 0.0000 |
| `multa` | 161 (100%) | 0.0000 |
| `juros` | 161 (100%) | 0.0000 |
| `valor_arec` | 161 (100%) | 0.0000 |
| `obs` | 161 (100%) | 'MIGRACAO gestao flex:  2026-03-11 16:15:48' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `receber` — 143 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 143 (100%) | 1 · 2 · 3 |
| `id_empresa` | 143 (100%) | 1 |
| `id_cliente` | 143 (100%) | 117 · 172 · 26 |
| `id_usuario` | 143 (100%) | 1 |
| `id_cobrador` | 143 (100%) | 1 |
| `id_vendedor` | 143 (100%) | 1 |
| `id_operador` | 143 (100%) | 1 |
| `id_pagamento` | 143 (100%) | 6 |
| `id_planocontas` | 143 (100%) | 29 |
| `id_contamovimento` | 143 (100%) | 1 |
| `id_convenio` | 143 (100%) | 1 |
| `tipo` | 143 (100%) | 'FD' |
| `status` | 143 (100%) | 'CA' |
| `documento` | 143 (100%) | '00' |
| `n_documento` | 143 (100%) | '5236/1' · '5370/1' · '5433/1' |
| `lancamento` | 143 (100%) | '2026-02-05' · '2026-02-10' · '2026-02-12' |
| `emissao` | 143 (100%) | '2026-02-05 16:17:01' · '2026-02-10 16:17:01' · '2026-02-12 16:17:01' |
| `vencimento` | 143 (100%) | '2026-03-16' · '2026-03-12' · '2026-03-14' |
| `parcela` | 143 (100%) | '1/1' |
| `valor_original` | 143 (100%) | 40.0000 · 105.0000 · 232.0000 |
| `valor_rec` | 143 (100%) | 0.0000 |
| `juros_rec` | 143 (100%) | 0.0000 |
| `multa_rec` | 143 (100%) | 0.0000 |
| `retencao_rec` | 143 (100%) | 0.0000 |
| `valor_arec` | 143 (100%) | 0.0000 |
| `valor_desconto` | 143 (100%) | 0.0000 |
| `obs` | 143 (100%) | 'MIGRACAO GESTOR FLEX: 2026-03-11 16:17:01' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `grupotributacao` — 73 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 73 (100%) | 1 · 2 · 3 |
| `nome` | 73 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 00 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 · 'NCM 00000000 CST 40 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.00 |
| `uf` | 73 (100%) | 'PA' · 'PE' |
| `id_estado` | 73 (100%) | 14 · 16 |
| `id_ncm` | 73 (100%) | 1 · 2 · 3 |
| `id_cest` | 73 (100%) | 1 · 16 · 17 |
| `id_cst` | 73 (100%) | 14 · 1 · 5 |
| `id_cfop` | 73 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 73 (100%) | 414 |
| `id_cfop_devolucao` | 73 (100%) | 23 |
| `id_cfop_transferencia` | 73 (100%) | 311 |
| `ncm` | 73 (100%) | '00000000' · '04012090' · '21069030' |
| `icms_saida_aliquota` | 73 (100%) | 0.0000 · 20.5000 |
| `icms_saida_aliquota_red_base_calc` | 73 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 73 (100%) | 0.0000 |
| `icms_pode_desonerado` | 73 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 73 (100%) | 0.0000 |
| `pis_saida` | 73 (100%) | '07' |
| `pis_saida_aliquota` | 73 (100%) | 0.0000 |
| `cofins_saida` | 73 (100%) | '07' |
| `cofins_saida_aliquota` | 73 (100%) | 0.0000 |
| `ipi_cst` | 73 (100%) | '53' |
| `ipi_aliquota` | 73 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 73 (100%) | '999' |
| `preco_cmv` | 73 (100%) | 0.0000 |
| `datahora_alteracao` | 73 (100%) | '2025-10-06 08:30:33' · '2026-03-11 16:17:36' |
| `ativo` | 73 (100%) | '1' |
| `genero` | 72 (99%) | '00' · '04' · '21' |
| `icms_difererimento_aliquota` | 72 (99%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 38 (100%) | '2025-10-06 08:30:33' · '2026-03-11 16:01:30' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `fornecedor` — 18 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 18 (100%) | 1 · 2 · 3 |
| `id_empresa` | 18 (100%) | 1 |
| `id_estado` | 18 (100%) | 14 · 16 · 24 |
| `id_cidade` | 18 (100%) | 184 · 1532 · 1535 |
| `tipo` | 18 (100%) | 'J' |
| `tipo_fornecedor` | 18 (100%) | 'SEL' · 'Outros' |
| `nome` | 18 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISTRIBUIDORA RURAL SHOP CARUARU' |
| `razao_social` | 18 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PALMARES PRODUTOS RURAIS LTDA' |
| `cnpj_cpf` | 18 (100%) | '00.000.000/0000-00' · '40.881.070/0008-97' · '12.798.443/0001-59' |
| `bairro` | 18 (100%) | 'SEM BAIRRO' · 'DISTRITO INDUSTRIAL' · 'CENTRO' |
| `fone` | 18 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 18 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 18 (100%) | '1' |
| `ie` | 16 (89%) | '048654647' · '013535943' · '032118864' |
| `endereco` | 16 (89%) | 'RUA HERMES VIEGAS ROCHA' · 'AVENIDA PIO XII' · 'BR 424' |
| `cep` | 16 (89%) | '55045035' · '55200000' · '55280000' |
| `obs` | 16 (89%) | 'TELEFONE: 8137215700\nCELULAR: \nFAX: ' · 'TELEFONE: 8738351127\nCELULAR: \nFAX: ' · 'TELEFONE: 558738581560\nCELULAR: \nFAX: ' |
| `codigo` | 16 (89%) | 2 · 4 · 5 |
| `numero` | 15 (83%) | '698' · '067' · 'S N' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `categoria` — 12 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12 (100%) | 1 · 2 · 3 |
| `nome` | 12 (100%) | 'PADRAO' · 'ALICATE' · 'BOTAS' |
| `comissao` | 12 (100%) | 0.0000 |
| `datahora_alteracao` | 12 (100%) | '2025-10-06 08:30:33' · '2026-03-11 16:01:22' |
| `ativo` | 12 (100%) | 1 |
| `pode_gourmet` | 1 (8%) | 'SIM' |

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

