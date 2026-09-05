# Gabarito — G10 SGC

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `g10sgc` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\G10_SGC` |
| Script de mapeamento | `2 - SCRIPT 2 REVISAR CADASTRO FISICO E JURIDCO.txt` |
| Script de mapeamento | `2 - SCRIPT FINANCEIRO.txt` |
| Script de mapeamento | `2 - SCRIPT POSTGRESQL.txt` |
| Script de mapeamento | `3 - FINANCEIRO e ESTOQUE FEITO POR PDF.txt` |
| Script de mapeamento | `4 - SENHA BANCO.txt` |
| Script de mapeamento | `5 - SCRIPT CRIAR ESTRUTURA DE BANCO MANUAL.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 35.482 |
| `ncm` | 10.341 |
| `ajusteestoque` | 3.894 |
| `estoque` | 3.894 |
| `estoquesaldo` | 3.894 |
| `cest` | 1.245 |
| `cliente` | 196 |
| `fornecedor` | 92 |
| `unidade` | 54 |
| `categoria` | 6 |
| `subcategoria` | 5 |
| `fabricante` | 4 |
| `grupotributacao` | 1 |
| **TOTAL** | **59.108** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 35.482 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 35482 (100%) | 1 · 2 · 3 |
| `codigo` | 35482 (100%) | '-001010' · '0029778' · '0013996' |
| `referencia` | 35482 (100%) | '00000010001010' · '07891224907120' · '07506339389876' |
| `nome` | 35482 (100%) | 'RESSARCIMENTO DE ICMS POR ST' · 'HAVAIANA SLIM LOGO POP-UP' · 'AMACIANTE DOWNY CONCENTRADO LIRIOS DO CAMPO 1 L' |
| `descricao` | 35482 (100%) | 'RESSARCIMENTO DE ICMS POR ST' · 'HAVAIANA SLIM LOGO POP-UP' · 'AMACIANTE DOWNY CONCENTRADO LIRIOS DO CAMPO 1 L' |
| `id_grupotributacao` | 35482 (100%) | 1 |
| `id_categoria` | 35482 (100%) | 2 · 4 · 3 |
| `id_cfop` | 35482 (100%) | 289 |
| `id_cst` | 35482 (100%) | 14 |
| `id_ncm` | 35482 (100%) | 609 · 546 · 407 |
| `id_cest` | 35482 (100%) | 1 · 30 · 14 |
| `id_fabricante` | 35482 (100%) | 1 · 3 · 4 |
| `id_fornecedor` | 35482 (100%) | 1 · 1428 · 1457 |
| `id_unidade` | 35482 (100%) | 9 · 1 |
| `id_subcategoria` | 35482 (100%) | 1 · 4 · 3 |
| `id_empresa` | 35482 (100%) | 1 |
| `pode_desconto` | 35482 (100%) | 'S' |
| `pode_fracionado` | 35482 (100%) | 'N' · 'S' |
| `pode_balanca` | 35482 (100%) | 'N' · 'S' |
| `pode_lote` | 35482 (100%) | 'N' |
| `pode_comissao` | 35482 (100%) | 'N' |
| `pode_lerpeso` | 35482 (100%) | 'N' |
| `pode_atualizarncm` | 35482 (100%) | 'N' |
| `datahora_cadastro` | 35482 (100%) | '2022-08-25 14:21:49' · '2021-02-27 13:53:06' · '2021-03-01 13:53:06' |
| `datahora_alteracao` | 35482 (100%) | '2022-08-25 14:21:51' |
| `qtd_embalagem` | 35482 (100%) | 1.000 |
| `tipo_produto` | 35482 (100%) | 'PRODUTO' |
| `ativo` | 35482 (100%) | '1' |
| `observacoes` | 35482 (100%) | '\nPRODUTO DE MIGRACAO: 2022-08-25 14:25:25' |
| `rms_med` | 35482 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 35482 (100%) | 'S' |
| `trib_icmsaliqsaida` | 35482 (100%) | 18.000 |
| `trib_pissaida` | 35482 (100%) | '99' · '07' |
| `trib_pisaliqsaida` | 35482 (100%) | 0.650 |
| `trib_cofinssaida` | 35482 (100%) | '99' · '07' |
| `trib_cofinsaliqsaida` | 35482 (100%) | 3.000 |
| `trib_genero` | 35482 (100%) | '96' · '84' · '38' |
| `preco_venda` | 34349 (97%) | 1.000 · 21.790 · 4.250 |
| `preco_compra` | 31287 (88%) | 15.580 · 3.260 · 0.250 |
| `valor_compra` | 31287 (88%) | 15.580 · 3.260 · 0.250 |
| `preco_custo` | 31287 (88%) | 15.580 · 3.260 · 0.250 |
| `custo_medio` | 31241 (88%) | 15.580 · 3.260 · 0.250 |
| `margem_lucro` | 31159 (88%) | 39.860 · 30.370 · 100.000 |
| `estoque` | 3894 (11%) | 7.000 · 3.000 · 1.000 |

_Sempre vazias:_ `codigo_barras`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`
 _(+29)_

### `ncm` — 10.341 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10341 (100%) | 1 · 2 · 3 |
| `codigo` | 10341 (100%) | '00000000' · '01012100' · '01012900' |
| `ativo` | 10341 (100%) | '1' |
| `vigenciainicio` | 10337 (100%) | '2022-02-20' |
| `vigenciafim` | 10337 (100%) | '2022-03-31' |
| `chave` | 10337 (100%) | '2C01C1' |
| `versao` | 10337 (100%) | '22.1.C' |
| `aliquota_nacional` | 10336 (100%) | 7.850 · 13.450 · 14.960 |
| `aliquota_internacional` | 10336 (100%) | 9.850 · 15.450 · 16.070 |
| `aliquota_estadual` | 10336 (100%) | 28.000 · 18.000 · 7.000 |
| `descricao` | 9733 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'BOVINOS REPRODUTORES,DE RACA PURA,PRENHE OU COM CRIA AO PE' · 'OUTROS BOVINOS PARA REPRODUÃÃO, PRENHE OU COM CRIA AO PE' |
| `ex` | 421 (4%) | '01' · '02' · '04' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 3.894 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3894 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3894 (100%) | 1 |
| `id_localestoque` | 3894 (100%) | 1 |
| `id_produto` | 3894 (100%) | 3 · 4 · 12 |
| `id_usuario` | 3894 (100%) | 1 |
| `estoque_desejado` | 3894 (100%) | 7.000 · 3.000 · 1.000 |
| `diferenca` | 3894 (100%) | 7.000 · 3.000 · 1.000 |
| `data_hora` | 3894 (100%) | '2022-08-25 23:59:59' |
| `status` | 3894 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`, `obs`

### `estoque` — 3.894 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3894 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3894 (100%) | 1 |
| `id_localestoque` | 3894 (100%) | 1 |
| `id_controle` | 3894 (100%) | 1 · 2 · 3 |
| `id_produto` | 3894 (100%) | 3 · 4 · 12 |
| `quantidade` | 3894 (100%) | 7.000 · 3.000 · 1.000 |
| `data_hora` | 3894 (100%) | '2022-08-25 23:59:59' |
| `operacao` | 3894 (100%) | 'E' |
| `tipo` | 3894 (100%) | 'AE' |
| `descricao_tipo` | 3894 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3894 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.894 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3894 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3894 (100%) | 1 |
| `id_produto` | 3894 (100%) | 3 · 4 · 12 |
| `id_localestoque` | 3894 (100%) | 1 |
| `quantidade` | 3894 (100%) | 7.000 · 3.000 · 1.000 |
| `datahora_alteracao` | 3894 (100%) | '2022-08-25 14:25:50' |

### `cest` — 1.245 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1245 (100%) | 1 · 2 · 3 |
| `cest` | 1245 (100%) | '0000000' · '0103300' · '0112800' |
| `ncm` | 1245 (100%) | '00000000' · '84141000' · '73229010' |
| `descricao` | 1243 (100%) | 'PADRAO' · 'Bombas de vacuo' · 'Geradores de ar quente a combustavel laquido, com capacidad |

### `cliente` — 196 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 196 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 196 (100%) | '9' |
| `nome` | 196 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'SUPORTE SISTEMA' |
| `ativo` | 196 (100%) | '1' |
| `tipo` | 196 (100%) | 'F' · 'J' |
| `id_pais` | 196 (100%) | 34 |
| `id_estado` | 196 (100%) | 22 · 5 |
| `id_cidade` | 196 (100%) | 51 · 2018 · 2039 |
| `id_estado2` | 196 (100%) | 22 · 5 |
| `id_cidade2` | 196 (100%) | 51 · 2018 · 2039 |
| `id_empresa` | 196 (100%) | 1 |
| `data_cadastro` | 196 (100%) | '2019-09-25' · '2009-07-05' · '2021-02-20' |
| `pode_aprazo` | 196 (100%) | 'S' |
| `pode_cartacobranca` | 196 (100%) | 'S' |
| `tabela_preco` | 196 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 196 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 196 (100%) | '(  )    -    ' |
| `numero` | 194 (99%) | 'SN' · 'S N' · '146' |
| `obs` | 194 (99%) | 'TELEFONE:  \n\nMIGRACAO SGC:  2022-08-25 14:18:27' · 'TELEFONE:  (75)999850755\n\nMIGRACAO SGC:  2022-08-25 14:18 · 'TELEFONE:  (71)986942166\n\nMIGRACAO SGC:  2022-08-25 14:18 |
| `avalista_cpf` | 191 (97%) | '   .   .   -  ' |
| `avalista_fone` | 191 (97%) | '(  )    -    ' |
| `endereco` | 184 (94%) | 'OSCAR PEREIRA DE SOUZA' · 'SEBASTIAO NESTOR DO LAGO' · 'RUA24DEJULHO' |
| `bairro` | 184 (94%) | 'PIONEIRO' · 'SAO MIGUEL' · 'CAMPINHO' |
| `cep` | 171 (87%) | '48110000' · '48100000' · '4811000' |
| `nascimento_adi` | 127 (65%) | '2009-01-10' · '2021-02-20' · '2001-01-01' |
| `cpf_cnpj` | 81 (41%) | '00000000000' · '03183207540' · '62955505091022' |
| `limite_credito` | 60 (31%) | 900.000 · 700.000 · 500.000 |
| `telefone` | 12 (6%) | '(75)999850755' · '(71)986942166' · '(75)997106194' |
| `ie` | 9 (5%) | 'ISENTO' · '162132927' · '143132691' |
| `im` | 9 (5%) | 'ISENTO' |
| `razao_social` | 9 (5%) | 'IGREJA DO EVANGELHO QUADRANGULAR' · 'SILVEIRA INSTALACOES LTDA' · 'CLERITA RESTAURANTE LTDA' |
| `sexo_adi` | 7 (4%) | ' ' |
| `estcivil_adi` | 7 (4%) | ' ' |
| `datahora_alteracao` | 7 (4%) | '2022-04-20 10:31:31' · '2022-08-25 14:33:30' · '2022-08-25 14:33:45' |
| `rg` | 6 (3%) | '1576457974' · '2079211560' · '999989391' |
| `referencia` | 6 (3%) | 'CASA' |
| `apelido_adi` | 3 (2%) | 'A' · 'DIVERSOS' · 'OSNIR / OSMAR' |

_Sempre vazias:_ `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `fornecedor` — 92 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 92 (100%) | 1 · 2 · 1428 |
| `id_empresa` | 92 (100%) | 1 |
| `id_estado` | 92 (100%) | 14 · 5 · 24 |
| `id_cidade` | 92 (100%) | 184 · 2018 · 2051 |
| `tipo` | 92 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 92 (100%) | 'SEL' · 'Outros' |
| `nome` | 92 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MELHOR PRECO - REDE DE SUPERMERCADO - LOJA 02' |
| `fone` | 92 (100%) | '(  )    -    ' |
| `fax` | 92 (100%) | '(  )    -    ' |
| `ativo` | 92 (100%) | '1' |
| `obs` | 90 (98%) | 'MIGRACAO SGC:  2022-08-25 14:20:05' |
| `razao_social` | 31 (34%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SUPERMERCADOOQAFEIRELI-EPP' |
| `cnpj_cpf` | 31 (34%) | '00.000.000/0000-00' · '28.571.220/0001-94' · '03.098.482/0004-03' |
| `ie` | 30 (33%) | '143132691' · 'ISENTO' · '73554450' |
| `bairro` | 20 (22%) | 'SEM BAIRRO' · 'PIONEIRO' · 'VALERIA' |
| `endereco` | 19 (21%) | 'RUA OSCAR PEREIRA DE SOUZA' · 'ROD BR 324,11443,KM 11,5' · 'CONSELHEIRO DANTAS' |
| `numero` | 17 (18%) | '146' · 'S N' · '0000450' |
| `cep` | 15 (16%) | '48110000' · '41300501' · '48020630' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 54 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54 (100%) | 1 · 2 · 3 |
| `descricao` | 54 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 54 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 54 (100%) | '2022-04-20 10:31:31' · '2022-08-25 13:16:56' |
| `ativo` | 54 (100%) | '1' |
| `nome` | 21 (39%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'PADRAO' · 'DIVERSOS' · 'CARNE VERMELHA DE 1A ' |
| `datahora_alteracao` | 6 (100%) | '2022-04-20 10:31:31' · '2022-08-25 13:15:42' |
| `ativo` | 6 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `subcategoria` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `id_categoria` | 5 (100%) | 1 |
| `nome` | 5 (100%) | 'PADRAO' · 'ACOUGUE' · 'HORTIFRUTI' |
| `datahora_alteracao` | 5 (100%) | '2022-04-20 10:31:31' · '2022-08-25 13:17:39' |
| `ativo` | 5 (100%) | 1 |

### `fabricante` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'PADRAO' · 'BANANA DO SITIO' · 'HALECSON' |
| `datahora_alteracao` | 4 (100%) | '2022-04-20 10:31:31' · '2022-08-25 13:21:43' |
| `ativo` | 4 (100%) | '1' |

### `grupotributacao` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'GRUPO PADRAO' |
| `uf` | 1 (100%) | 'PA' |
| `id_estado` | 1 (100%) | 14 |
| `id_ncm` | 1 (100%) | 1 |
| `id_cst` | 1 (100%) | 14 |
| `id_cfop` | 1 (100%) | 289 |
| `id_cfop_bonificacao` | 1 (100%) | 414 |
| `id_cfop_devolucao` | 1 (100%) | 23 |
| `id_cfop_transferencia` | 1 (100%) | 311 |
| `ncm` | 1 (100%) | '00000000' |
| `pis_saida` | 1 (100%) | '07' |
| `cofins_saida` | 1 (100%) | '07' |
| `ativo` | 1 (100%) | '1' |

_Sempre vazias:_ `origem`, `genero`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_observacao_fiscal`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

