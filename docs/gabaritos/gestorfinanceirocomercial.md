# Gabarito — Gestor Financeiro Comercial

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `gestorfinanceirocomercial` |
| Grupo / origem | access |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\GESTOR FINANCEIRO COMERCIAL` |
| Script de mapeamento | `SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.509 |
| `cest` | 1.266 |
| `produto` | 1.046 |
| `ajusteestoque` | 699 |
| `estoquesaldo` | 699 |
| `estoque` | 699 |
| `cliente` | 356 |
| `receber` | 286 |
| `fabricante` | 52 |
| `unidade` | 37 |
| `cst` | 23 |
| `categoria` | 10 |
| `fornecedor` | 7 |
| `grupotributacao` | 6 |
| `subcategoria` | 1 |
| **TOTAL** | **15.696** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.509 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10509 (100%) | 1 · 2 · 3 |
| `codigo` | 10509 (100%) | '00000000' · '90015000' · '90031910' |
| `aliquota_nacional` | 10509 (100%) | 13.4500 · 14.6900 · 16.9500 |
| `aliquota_internacional` | 10509 (100%) | 15.4500 · 20.9400 · 22.1800 |
| `aliquota_estadual` | 10509 (100%) | 15.0000 · 23.0000 · 12.0000 |
| `aliquota_municipal` | 10509 (100%) | 0.0000 |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `ativo` | 10509 (100%) | '1' |
| `descricao` | 10505 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '02' · '03' |

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1266 (100%) | '00000000' · '38151210' · '38151290' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `produto` — 1.046 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1046 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 1046 (100%) | '1' · '2' · '3' |
| `nome` | 1046 (100%) | '9577 C1 T54 PLANET' · '9577 C2 T54 PLANET' · '9621 C3 T56 PLANET' |
| `descricao` | 1046 (100%) | '9577 C1 T54 PLANET' · '9577 C2 T54 PLANET' · '9621 C3 T56 PLANET' |
| `id_grupotributacao` | 1046 (100%) | 4 · 3 · 2 |
| `id_categoria` | 1046 (100%) | 2 · 7 · 9 |
| `id_cfop` | 1046 (100%) | 289 |
| `id_cst` | 1046 (100%) | 15 |
| `id_ncm` | 1046 (100%) | 3 · 2 · 1 |
| `id_cest` | 1046 (100%) | 1 |
| `id_fabricante` | 1046 (100%) | 41 · 22 · 1 |
| `id_fornecedor` | 1046 (100%) | 1 |
| `id_unidade` | 1046 (100%) | 37 · 22 |
| `id_subcategoria` | 1046 (100%) | 1 |
| `id_empresa` | 1046 (100%) | 1 |
| `pode_desconto` | 1046 (100%) | 'S' |
| `pode_fracionado` | 1046 (100%) | 'N' |
| `pode_balanca` | 1046 (100%) | 'N' |
| `pode_lote` | 1046 (100%) | 'N' |
| `pode_comissao` | 1046 (100%) | 'S' |
| `pode_lerpeso` | 1046 (100%) | 'N' |
| `pode_atualizarncm` | 1046 (100%) | 'S' |
| `pode_producao_propria` | 1046 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 1046 (100%) | '2026-03-27 10:20:27' |
| `datahora_alteracao` | 1046 (100%) | '2026-03-27 10:20:28' · '2026-03-27 10:21:22' |
| `preco_compra` | 1046 (100%) | 200.0000 · 150.0000 · 690.0000 |
| `valor_compra` | 1046 (100%) | 200.0000 · 150.0000 · 690.0000 |
| `preco_custo` | 1046 (100%) | 200.0000 · 150.0000 · 690.0000 |
| `custo_medio` | 1046 (100%) | 0.0000 |
| `preco_pmc` | 1046 (100%) | 0.0000 |
| `preco_venda` | 1046 (100%) | 290.0000 · 275.0000 · 690.0000 |
| `margem_ideal` | 1046 (100%) | 0.0000 |
| `margem_lucro` | 1046 (100%) | 45.0000 · 83.3300 · 0.0000 |
| `desconto_max` | 1046 (100%) | 0.0000 |
| `preco_venda2` | 1046 (100%) | 0.0000 |
| `margem_lucro2` | 1046 (100%) | 0.0000 |
| `qtd_minimapv2` | 1046 (100%) | 0.0000 |
| `desconto_max2` | 1046 (100%) | 0.0000 |
| `preco_venda3` | 1046 (100%) | 0.0000 |
| `margem_lucro3` | 1046 (100%) | 0.0000 |
| `qtd_minimapv3` | 1046 (100%) | 0.0000 |
| `desconto_max3` | 1046 (100%) | 0.0000 |
| `preco_venda4` | 1046 (100%) | 0.0000 |
| `margem_lucro4` | 1046 (100%) | 0.0000 |
| `qtd_minimapv4` | 1046 (100%) | 0.0000 |
| `desconto_max4` | 1046 (100%) | 0.0000 |
| `preco_antigo` | 1046 (100%) | 0.0000 |
| `valor_frete` | 1046 (100%) | 0.0000 |
| `ipi` | 1046 (100%) | 0.0000 |
| `preco_promocao` | 1046 (100%) | 0.0000 |
| `comissao` | 1046 (100%) | 0.0000 |
| `comissao_valor` | 1046 (100%) | 0.0000 |
| `fidelidade_pontos` | 1046 (100%) | 0.0000 |
| `estoque` | 1046 (100%) | 1.0000 · 0.0000 · 2.0000 |
| `estoque_minimo` | 1046 (100%) | 0.0000 |
| `estoque_max` | 1046 (100%) | 0.0000 |
| `estoque_tara` | 1046 (100%) | 0.0000 |
| `qtd_embalagem` | 1046 (100%) | 1.0000 |
| `peso_bruto` | 1046 (100%) | 0.0000 |
| `peso_liquido` | 1046 (100%) | 0.0000 |
| `tipo_produto` | 1046 (100%) | 'PRODUTO' |
| `ativo` | 1046 (100%) | '1' |
| `observacoes` | 1046 (100%) | '\nPRODUTO DE MIGRACAO: 2026-03-27 10:20:32' |
| `rms_med` | 1046 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 1046 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 1046 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 1046 (100%) | 0.0000 |
| `comb_valorpartida` | 1046 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 1046 (100%) | 0.0000 |
| `med_podeatualizar` | 1046 (100%) | 'S' |
| `med_precovendafpop` | 1046 (100%) | 0.0000 |
| `med_margemfpop` | 1046 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 1046 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 1046 (100%) | 0.0000 |
| `med_apresentacaofpop` | 1046 (100%) | 0.0000 |
| `trib_issaliqsaida` | 1046 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 1046 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 1046 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 1046 (100%) | 0.0000 |
| `trib_ipisaida` | 1046 (100%) | '53' |
| `trib_ipialiqsaida` | 1046 (100%) | 0.0000 |
| `trib_pissaida` | 1046 (100%) | '07' |
| `trib_pisaliqsaida` | 1046 (100%) | 0.0000 |
| `trib_cofinssaida` | 1046 (100%) | '07' |
| `trib_cofinsaliqsaida` | 1046 (100%) | 0.0000 |
| `trib_genero` | 1046 (100%) | '90' · '00' · '91' |
| `trib_fatorunidade` | 1046 (100%) | 0.0000 |
| `referencia` | 1040 (99%) | '9577  C1 T54' · '9577  C2 T54' · '9621  C3 T56' |
| `codigo_barras` | 42 (4%) | '000000' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 699 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 699 (100%) | 1 · 2 · 3 |
| `id_empresa` | 699 (100%) | 1 |
| `id_localestoque` | 699 (100%) | 1 |
| `id_naturezaoperacao` | 699 (100%) | 13 |
| `id_produto` | 699 (100%) | 100000 · 100002 · 100008 |
| `id_usuario` | 699 (100%) | 1 |
| `estoque_desejado` | 699 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `estoque_antigo` | 699 (100%) | 0.0000 |
| `diferenca` | 699 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `data_hora` | 699 (100%) | '2026-03-27 10:20:32' |
| `obs` | 699 (100%) | 'MIGRACAO' |
| `status` | 699 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 699 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 699 (100%) | 1 · 2 · 3 |
| `id_empresa` | 699 (100%) | 1 |
| `id_produto` | 699 (100%) | 100000 · 100002 · 100008 |
| `id_localestoque` | 699 (100%) | 1 |
| `quantidade` | 699 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `datahora_alteracao` | 699 (100%) | '2026-03-27 10:20:32' |

### `estoque` — 699 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 699 (100%) | 1 · 2 · 3 |
| `id_empresa` | 699 (100%) | 1 |
| `id_localestoque` | 699 (100%) | 1 |
| `id_naturezaoperacao` | 699 (100%) | 13 |
| `id_controle` | 699 (100%) | 1 · 2 · 3 |
| `id_produto` | 699 (100%) | 100000 · 100002 · 100008 |
| `quantidade` | 699 (100%) | 1.0000 · 2.0000 · 3.0000 |
| `data_hora` | 699 (100%) | '2026-03-27 10:20:32' |
| `operacao` | 699 (100%) | 'E' |
| `tipo` | 699 (100%) | 'AEC' |
| `descricao_tipo` | 699 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 699 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 356 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 356 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 356 (100%) | '9' |
| `nome` | 356 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR' |
| `numero` | 356 (100%) | 'SN' · '208' · '418' |
| `limite_credito` | 356 (100%) | 0.0000 |
| `ativo` | 356 (100%) | '1' |
| `tipo` | 356 (100%) | 'F' |
| `id_pais` | 356 (100%) | 34 |
| `id_estado` | 356 (100%) | 22 · 10 |
| `id_cidade` | 356 (100%) | 51 · 546 |
| `id_estado2` | 356 (100%) | 22 · 10 |
| `id_cidade2` | 356 (100%) | 51 · 546 |
| `id_empresa` | 356 (100%) | 1 |
| `renda_emp` | 356 (100%) | 0.0000 |
| `renda_conj` | 356 (100%) | 0.0000 |
| `data_cadastro` | 356 (100%) | '2019-09-25' · '2026-03-27' |
| `datahora_alteracao` | 356 (100%) | '2025-10-06 08:30:33' · '2026-03-27 10:20:27' · '2026-03-27 10:21:10' |
| `poupanca` | 356 (100%) | 0.0000 |
| `pode_aprazo` | 356 (100%) | 'S' |
| `pode_cartacobranca` | 356 (100%) | 'S' |
| `tabela_preco` | 356 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 356 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 356 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 356 (100%) | 0.0000 |
| `avalista_cpf` | 355 (100%) | '   .   .   -  ' |
| `avalista_fone` | 355 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 354 (99%) | '00000000000' · '06515692307' · '98702025353' |
| `numero_cartao` | 354 (99%) | '1' · '2' · '3' |
| `endereco` | 353 (99%) | 'QUADRA 18 CASA 208' · 'QUADRA 168 LT 418' · 'RUA TAPAJOS QUDRA 41' |
| `cep` | 353 (99%) | '65930000' · '6593000' · '65395000' |
| `bairro` | 353 (99%) | 'BOM JARDIM' · 'VL. ILDEMAR' · 'RESAIDENCIAL TROPICAL' |
| `rg` | 330 (93%) | '035144602008 2' · '043066732011 6' · '0598382420169' |
| `telefone` | 293 (82%) | '(99)99139-3741' · '(99)99171-1116' · '(99)99210-7261' |
| `tel_comercial` | 69 (19%) | '(99)99108-1662' · '(99)99178-8746' · '(99)99133-4663' |
| `sexo_adi` | 3 (1%) | ' ' |
| `estcivil_adi` | 3 (1%) | ' ' |
| `razao_social` | 1 (0%) | 'MALHARIA EATELIE RM' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `referencia`, `fax`, `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `receber` — 286 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 286 (100%) | 1 · 2 · 3 |
| `id_empresa` | 286 (100%) | 1 |
| `id_cliente` | 286 (100%) | 4 · 9 · 20 |
| `id_usuario` | 286 (100%) | 1 |
| `id_cobrador` | 286 (100%) | 1 |
| `id_vendedor` | 286 (100%) | 1 |
| `id_operador` | 286 (100%) | 1 |
| `id_pagamento` | 286 (100%) | 6 |
| `id_planocontas` | 286 (100%) | 29 |
| `id_contamovimento` | 286 (100%) | 1 |
| `id_convenio` | 286 (100%) | 1 |
| `tipo` | 286 (100%) | 'FD' |
| `status` | 286 (100%) | 'CA' |
| `documento` | 286 (100%) | '00' |
| `n_documento` | 286 (100%) | '2A-2/6' · '2A-3/6' · '2A-4/6' |
| `lancamento` | 286 (100%) | '2019-09-28' · '2019-06-27' · '2019-06-09' |
| `emissao` | 286 (100%) | '2019-09-28 10:20:08' · '2019-06-27 10:20:08' · '2019-06-09 10:20:08' |
| `vencimento` | 286 (100%) | '2019-11-28' · '2019-12-28' · '2020-01-28' |
| `parcela` | 286 (100%) | '1/1' |
| `valor_original` | 286 (100%) | 125.0000 · 167.5000 · 142.5000 |
| `valor_rec` | 286 (100%) | 0.0000 |
| `juros_rec` | 286 (100%) | 0.0000 |
| `multa_rec` | 286 (100%) | 0.0000 |
| `retencao_rec` | 286 (100%) | 0.0000 |
| `valor_arec` | 286 (100%) | 0.0000 |
| `valor_desconto` | 286 (100%) | 0.0000 |
| `obs` | 286 (100%) | 'MIGRACAO GESTOR FLEX: 2026-03-27 10:20:08' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `fabricante` — 52 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 52 (100%) | 1 · 2 · 3 |
| `nome` | 52 (100%) | 'PADRAO' · 'ANA HICKMANN' · 'ATITUDE' |
| `datahora_alteracao` | 52 (100%) | '2025-10-06 08:30:33' · '2026-03-27 09:28:39' |
| `ativo` | 52 (100%) | '1' |

### `unidade` — 37 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37 (100%) | 1 · 2 · 3 |
| `descricao` | 37 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 37 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 37 (100%) | '2025-10-06 08:30:33' · '2026-03-27 09:27:51' |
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

### `categoria` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'PADRAO' · 'ARMACÃES' · 'LENCO MAGICO' |
| `comissao` | 10 (100%) | 0.0000 |
| `pode_gourmet` | 10 (100%) | 'SIM' |
| `datahora_alteracao` | 10 (100%) | '2025-10-06 08:30:33' · '2026-03-27 09:22:52' |
| `ativo` | 10 (100%) | 1 |

### `fornecedor` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `id_empresa` | 7 (100%) | 1 |
| `id_estado` | 7 (100%) | 14 · 10 |
| `id_cidade` | 7 (100%) | 184 · 546 |
| `tipo` | 7 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 7 (100%) | 'SEL' · 'Outros' |
| `nome` | 7 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PEREIRA PEREIRA & CLIMACO LTDA-ME' |
| `razao_social` | 7 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'LABORATORIOSAOJOSE' |
| `bairro` | 7 (100%) | 'SEM BAIRRO' · 'CENTRO' · 'XXXXXXXXXX' |
| `fone` | 7 (100%) | '(  )     -   ' · '(  )     -    ' · '113320595-' |
| `fax` | 7 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 7 (100%) | '1' |
| `numero` | 5 (71%) | '692' · 'XXXX' · '132' |
| `cep` | 5 (71%) | '65901280' · '65930000' · '05423010' |
| `codigo` | 5 (71%) | 1 · 2 · 3 |
| `endereco` | 4 (57%) | 'RUA RIO GRANDE DO NORTE' · 'XXXXXXXXXXXXXXXXXXXXXXXXXXXX' · 'RUA DIOGO MOREIRA ,' |
| `cnpj_cpf` | 3 (43%) | '00.000.000/0000-00' · '00.668.182/0001-73' |

_Sempre vazias:_ `id_planocontas`, `ie`, `email_site`, `obs`

### `grupotributacao` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'GRUPO PADRAO' · 'NCM 00000000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 90015000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 6 (100%) | 'PA' · 'MA' |
| `id_estado` | 6 (100%) | 14 · 10 |
| `id_ncm` | 6 (100%) | 1 · 2 · 3 |
| `id_cest` | 6 (100%) | 1 |
| `id_cst` | 6 (100%) | 14 · 15 |
| `id_cfop` | 6 (100%) | 289 |
| `id_cfop_bonificacao` | 6 (100%) | 414 |
| `id_cfop_devolucao` | 6 (100%) | 23 |
| `id_cfop_transferencia` | 6 (100%) | 311 |
| `ncm` | 6 (100%) | '00000000' · '90015000' · '90031910' |
| `icms_saida_aliquota` | 6 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 6 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 6 (100%) | 0.0000 |
| `icms_pode_desonerado` | 6 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 6 (100%) | 0.0000 |
| `pis_saida` | 6 (100%) | '07' |
| `pis_saida_aliquota` | 6 (100%) | 0.0000 |
| `cofins_saida` | 6 (100%) | '07' |
| `cofins_saida_aliquota` | 6 (100%) | 0.0000 |
| `ipi_cst` | 6 (100%) | '53' |
| `ipi_aliquota` | 6 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 6 (100%) | '999' |
| `preco_cmv` | 6 (100%) | 0.0000 |
| `datahora_alteracao` | 6 (100%) | '2025-10-06 08:30:33' · '2026-03-27 10:20:39' |
| `ativo` | 6 (100%) | '1' |
| `genero` | 5 (83%) | '00' · '90' · '91' |
| `icms_difererimento_aliquota` | 5 (83%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

