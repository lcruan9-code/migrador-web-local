# Gabarito — Agilize Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `agilizesistemas` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\AGILIZE SISTEMAS` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - ESTRUTURA DO BANCO É O MESMO PRODO.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.469 |
| `produto` | 10.244 |
| `receber` | 1.413 |
| `cest` | 1.251 |
| `ajusteestoque` | 126 |
| `estoquesaldo` | 126 |
| `estoque` | 126 |
| `cliente` | 91 |
| `unidade` | 40 |
| `categoria` | 24 |
| `cst` | 23 |
| `pagamento` | 15 |
| `grupotributacao` | 12 |
| `fornecedor` | 11 |
| `pagar` | 11 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **23.984** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.469 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10469 (100%) | 1 · 2 · 3 |
| `codigo` | 10469 (100%) | '00000000' · '01012100' · '01012900' |
| `aliquota_nacional` | 10469 (100%) | 4.2000 · 13.4500 · 0.0000 |
| `aliquota_internacional` | 10469 (100%) | 6.2000 · 15.4500 · 19.7200 |
| `aliquota_estadual` | 10469 (100%) | 0.0000 · 19.0000 · 7.0000 |
| `aliquota_municipal` | 10469 (100%) | 0.0000 |
| `ativo` | 10469 (100%) | '1' |
| `vigenciainicio` | 10458 (100%) | '2024-05-20' |
| `vigenciafim` | 10458 (100%) | '2024-06-30' |
| `chave` | 10458 (100%) | '691A69' |
| `versao` | 10458 (100%) | '24.1.E' |
| `descricao` | 9923 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'ASININOS' · 'OUTROS ASININOS E MUARES,VIVOS' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `produto` — 10.244 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10244 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 10244 (100%) | '1712' · '1713' · '1714' |
| `nome` | 10244 (100%) | 'FOSFORO GABOARDI PC 10UN' · 'FOSFORO CAIXA UN' · 'ENX COLGATE FRESH MINT 500G' |
| `id_grupotributacao` | 10244 (100%) | 5 · 4 · 12 |
| `id_categoria` | 10244 (100%) | 11 · 16 · 22 |
| `id_cfop` | 10244 (100%) | 289 · 355 |
| `id_cst` | 10244 (100%) | 15 · 22 · 14 |
| `id_ncm` | 10244 (100%) | 332 · 293 · 310 |
| `id_cest` | 10244 (100%) | 1 · 82 · 96 |
| `id_fabricante` | 10244 (100%) | 1 |
| `id_fornecedor` | 10244 (100%) | 1 |
| `id_unidade` | 10244 (100%) | 1 · 39 · 9 |
| `id_subcategoria` | 10244 (100%) | 1 |
| `id_empresa` | 10244 (100%) | 1 |
| `pode_desconto` | 10244 (100%) | 'S' |
| `pode_fracionado` | 10244 (100%) | 'N' · 'S' |
| `pode_balanca` | 10244 (100%) | 'N' · 'S' |
| `pode_lote` | 10244 (100%) | 'N' |
| `pode_comissao` | 10244 (100%) | 'S' |
| `pode_lerpeso` | 10244 (100%) | 'N' |
| `pode_atualizarncm` | 10244 (100%) | 'S' |
| `datahora_cadastro` | 10244 (100%) | '2024-03-18 14:32:04' · '2024-03-21 14:32:04' · '2024-03-23 14:32:04' |
| `datahora_alteracao` | 10244 (100%) | '2024-09-02 14:33:42' · '2024-09-02 14:40:38' |
| `preco_compra` | 10244 (100%) | 2.7000 · 0.2700 · 11.8800 |
| `valor_compra` | 10244 (100%) | 2.7000 · 0.2700 · 11.8800 |
| `preco_custo` | 10244 (100%) | 2.8100 · 0.2800 · 11.8800 |
| `custo_medio` | 10244 (100%) | 0.0000 |
| `preco_venda` | 10244 (100%) | 3.7500 · 0.5000 · 17.0000 |
| `margem_ideal` | 10244 (100%) | 0.0000 |
| `margem_lucro` | 10244 (100%) | 33.4500 · 78.5700 · 43.1000 |
| `desconto_max` | 10244 (100%) | 0.0000 |
| `preco_venda2` | 10244 (100%) | 0.0000 |
| `margem_lucro2` | 10244 (100%) | 0.0000 |
| `qtd_minimapv2` | 10244 (100%) | 0.0000 |
| `desconto_max2` | 10244 (100%) | 0.0000 |
| `preco_venda3` | 10244 (100%) | 0.0000 |
| `margem_lucro3` | 10244 (100%) | 0.0000 |
| `qtd_minimapv3` | 10244 (100%) | 0.0000 |
| `desconto_max3` | 10244 (100%) | 0.0000 |
| `preco_venda4` | 10244 (100%) | 0.0000 |
| `margem_lucro4` | 10244 (100%) | 0.0000 |
| `qtd_minimapv4` | 10244 (100%) | 0.0000 |
| `desconto_max4` | 10244 (100%) | 0.0000 |
| `preco_antigo` | 10244 (100%) | 0.0000 |
| `valor_frete` | 10244 (100%) | 0.0000 |
| `ipi` | 10244 (100%) | 0.0000 |
| `preco_promocao` | 10244 (100%) | 0.0000 |
| `comissao` | 10244 (100%) | 0.0000 |
| `comissao_valor` | 10244 (100%) | 0.0000 |
| `fidelidade_pontos` | 10244 (100%) | 0.0000 |
| `estoque` | 10244 (100%) | 0.0000 · 864.0000 · 933.0000 |
| `estoque_minimo` | 10244 (100%) | 0.0000 · 1111.0000 · 6.0000 |
| `estoque_max` | 10244 (100%) | 0.0000 |
| `estoque_tara` | 10244 (100%) | 0.0000 |
| `qtd_embalagem` | 10244 (100%) | 1.0000 |
| `peso_bruto` | 10244 (100%) | 0.0000 |
| `peso_liquido` | 10244 (100%) | 0.0000 |
| `tipo_produto` | 10244 (100%) | 'PRODUTO' |
| `ativo` | 10244 (100%) | '1' |
| `observacoes` | 10244 (100%) | '\nPRODUTO DE MIGRACAO: 2024-09-02 14:35:04' |
| `rms_med` | 10244 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 10244 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 10244 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 10244 (100%) | 0.0000 |
| `comb_valorpartida` | 10244 (100%) | 0.0000 |
| `med_podeatualizar` | 10244 (100%) | 'S' |
| `med_precovendafpop` | 10244 (100%) | 0.0000 |
| `med_margemfpop` | 10244 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 10244 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 10244 (100%) | 0.0000 |
| `med_apresentacaofpop` | 10244 (100%) | 0.0000 |
| `trib_issaliqsaida` | 10244 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 10244 (100%) | 0.0000 · 17.0000 |
| `trib_icmsaliqredbasecalcsaida` | 10244 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 10244 (100%) | 0.0000 |
| `trib_ipisaida` | 10244 (100%) | '53' |
| `trib_ipialiqsaida` | 10244 (100%) | 0.0000 |
| `trib_pissaida` | 10244 (100%) | '07' · '01' |
| `trib_pisaliqsaida` | 10244 (100%) | 0.0000 · 0.6500 |
| `trib_cofinssaida` | 10244 (100%) | '07' · '01' |
| `trib_cofinsaliqsaida` | 10244 (100%) | 0.0000 · 3.0000 |
| `trib_genero` | 10244 (100%) | '36' · '33' · '34' |
| `codigo_barras` | 9929 (97%) | '7896279200103' · '7770000017133' · '7891024131183' |
| `referencia` | 67 (1%) | '783094061545' · '783094062009' · '1' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `receber` — 1.413 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1413 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1413 (100%) | 1 |
| `id_cliente` | 1413 (100%) | 17 · 22 · 28 |
| `id_usuario` | 1413 (100%) | 1 |
| `id_cobrador` | 1413 (100%) | 1 |
| `id_vendedor` | 1413 (100%) | 1 |
| `id_operador` | 1413 (100%) | 1 |
| `id_pagamento` | 1413 (100%) | 6 |
| `id_planocontas` | 1413 (100%) | 29 |
| `id_contamovimento` | 1413 (100%) | 1 |
| `id_convenio` | 1413 (100%) | 1 |
| `tipo` | 1413 (100%) | 'FD' |
| `status` | 1413 (100%) | 'CA' |
| `documento` | 1413 (100%) | '00' |
| `n_documento` | 1413 (100%) | '11890' · '12340' · '12351' |
| `lancamento` | 1413 (100%) | '2022-01-27' · '2022-01-28' · '2022-01-29' |
| `emissao` | 1413 (100%) | '2022-01-27 14:32:56' · '2022-01-28 14:32:56' · '2022-01-29 14:32:56' |
| `vencimento` | 1413 (100%) | '2022-02-26' · '2022-02-27' · '2022-02-28' |
| `parcela` | 1413 (100%) | '1/1' |
| `valor_original` | 1413 (100%) | 11.5000 · 46.5000 · 2.5000 |
| `historico` | 1413 (100%) | 'MIGRACAO AGILIZE SISTEMAS: 2024-09-02 14:32:56' |
| `obs` | 1413 (100%) | 'HISTORICO: ' · 'HISTORICO: REF.VENDA NÂº65' · 'HISTORICO: REF.VENDA NÂº559' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.251 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1251 (100%) | 1 · 2 · 3 |
| `cest` | 1251 (100%) | '0000000' · '0100100' · '0100200' |
| `ncm` | 1251 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1249 (100%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `ajusteestoque` — 126 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 126 (100%) | 1 · 2 · 3 |
| `id_empresa` | 126 (100%) | 1 |
| `id_localestoque` | 126 (100%) | 1 |
| `id_produto` | 126 (100%) | 102323 · 102324 · 102325 |
| `id_usuario` | 126 (100%) | 1 |
| `estoque_desejado` | 126 (100%) | 864.0000 · 933.0000 · 822.0000 |
| `estoque_antigo` | 126 (100%) | 0.0000 |
| `diferenca` | 126 (100%) | 864.0000 · 933.0000 · 822.0000 |
| `data_hora` | 126 (100%) | '2024-09-02 14:35:33' |
| `obs` | 126 (100%) | 'MIGRACAO' |
| `status` | 126 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 126 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 126 (100%) | 1 · 2 · 3 |
| `id_empresa` | 126 (100%) | 1 |
| `id_produto` | 126 (100%) | 102323 · 102324 · 102325 |
| `id_localestoque` | 126 (100%) | 1 |
| `quantidade` | 126 (100%) | 864.0000 · 933.0000 · 822.0000 |
| `datahora_alteracao` | 126 (100%) | '2024-09-02 14:35:33' |

### `estoque` — 126 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 126 (100%) | 1 · 2 · 3 |
| `id_empresa` | 126 (100%) | 1 |
| `id_localestoque` | 126 (100%) | 1 |
| `id_controle` | 126 (100%) | 1 · 2 · 3 |
| `id_produto` | 126 (100%) | 102323 · 102324 · 102325 |
| `quantidade` | 126 (100%) | 864.0000 · 933.0000 · 822.0000 |
| `data_hora` | 126 (100%) | '2024-09-02 14:35:33' |
| `operacao` | 126 (100%) | 'E' |
| `tipo` | 126 (100%) | 'AE' |
| `descricao_tipo` | 126 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 126 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 91 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 91 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 91 (100%) | '9' · '1' |
| `nome` | 91 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONSUMIDOR FINAL' |
| `numero` | 91 (100%) | 'SN' · '134' · '613' |
| `limite_credito` | 91 (100%) | 0.0000 · 300.0000 · 800.0000 |
| `ativo` | 91 (100%) | '1' |
| `tipo` | 91 (100%) | 'F' · 'J' |
| `id_pais` | 91 (100%) | 34 |
| `id_estado` | 91 (100%) | 22 · 14 |
| `id_cidade` | 91 (100%) | 51 · 172 · 217 |
| `id_estado2` | 91 (100%) | 22 · 14 |
| `id_cidade2` | 91 (100%) | 51 · 172 · 217 |
| `id_empresa` | 91 (100%) | 1 |
| `renda_emp` | 91 (100%) | 0.0000 |
| `renda_conj` | 91 (100%) | 0.0000 |
| `data_cadastro` | 91 (100%) | '2019-09-25' · '2021-05-03' · '2024-03-18' |
| `datahora_alteracao` | 91 (100%) | '2024-06-26 15:30:26' · '2024-09-02 14:33:33' · '2024-09-02 14:40:00' |
| `poupanca` | 91 (100%) | 0.0000 |
| `pode_aprazo` | 91 (100%) | 'S' |
| `pode_cartacobranca` | 91 (100%) | 'S' |
| `tabela_preco` | 91 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 91 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 91 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 91 (100%) | 0.0000 |
| `cpf_cnpj` | 90 (99%) | '00000000000' · '74180185253' · '64444104287' |
| `razao_social` | 89 (98%) | 'CONSUMIDOR FINAL' · 'SAIDAS' · 'DIO' |
| `obs` | 89 (98%) | 'Fone-1: \nFone-2: \nCel-1: \nCel-2: \n\nMigracao AGILIZE SI |
| `numero_cartao` | 89 (98%) | '1' · '2' · '3' |
| `avalista_cpf` | 88 (97%) | '   .   .   -  ' |
| `avalista_fone` | 88 (97%) | '(  )    -    ' |
| `endereco` | 24 (26%) | 'TRANQUEDO NEVES' · 'RUA SEBASTIAO AMADO' · 'RUA:MAGALHAES BARATA' |
| `bairro` | 17 (19%) | 'SANTA CRUZ' · 'CASTANHEIRA' · 'BATISTA CAMPOS' |
| `cep` | 15 (16%) | '68800000' · '66023705' · '6880000' |
| `fax` | 6 (7%) | '(91)99359-6972' · '(91)99247-1307' · '(91)98441-0027' |
| `sexo_adi` | 5 (5%) | ' ' |
| `estcivil_adi` | 5 (5%) | ' ' |
| `referencia` | 2 (2%) | 'PROXIMO AO VARADOR DO CUNHA' · 'ENFRENTE AO AUREA CUNHA' |
| `telefone` | 2 (2%) | '(91)98469-9027' · '(91)98437-4535' |
| `rg` | 2 (2%) | '7815008' · '7328080' |
| `ie` | 1 (1%) | '157593983' |
| `email_adi` | 1 (1%) | 'slene8799@gmail.com' |

_Sempre vazias:_ `im`, `isuf`, `tel_comercial`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+29)_

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 40 (100%) | '2024-06-26 15:30:26' · '2024-09-02 14:28:26' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 21 (52%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 24 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 24 (100%) | 1 · 2 · 3 |
| `nome` | 24 (100%) | 'PADRAO' · 'ACOUGUE' · 'ANIMAIS' |
| `comissao` | 24 (100%) | 0.0000 |
| `pode_gourmet` | 24 (100%) | 'SIM' |
| `datahora_alteracao` | 24 (100%) | '2024-06-26 15:30:26' · '2024-09-02 14:27:05' |
| `ativo` | 24 (100%) | 1 |

### `cst` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `codigotributario` | 23 (100%) | '00' · '10' · '20' |
| `descricao` | 23 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `icms` | 23 (100%) | 0.0000 |
| `ativo` | 23 (100%) | '1' |
| `tabela` | 23 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (17%) | 'ff' · 'ii' · 'N1' |

### `pagamento` — 15 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15 (100%) | 1 · 2 · 3 |
| `nome` | 15 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 15 (100%) | 'N' · 'S' |
| `n_maxparcela` | 15 (100%) | '0X' · '1X' |
| `dias` | 15 (100%) | '00' · '30' |
| `datahora_alteracao` | 15 (100%) | '2024-06-26 15:30:26' |
| `id_contamovimento` | 12 (80%) | 1 |
| `tipo_fpag` | 12 (80%) | '01' · '99' · '05' |
| `retencao` | 12 (80%) | 0.0000 |
| `comissao_percentual` | 12 (80%) | 0.0000 |
| `pode_vercredito` | 12 (80%) | 'N' · 'S' |
| `pode_caixa` | 12 (80%) | 'N' · 'S' |
| `pode_tef` | 12 (80%) | 'N' |
| `pode_rpt` | 12 (80%) | 'T' · 'R' · 'P' |
| `pode_rectit` | 12 (80%) | 'S' · 'N' |
| `pode_pagtit` | 12 (80%) | 'S' · 'N' |
| `pode_nsu` | 12 (80%) | 'N' |
| `ativo` | 11 (73%) | '1' · '2' |

_Sempre vazias:_ `ind_pag`, `mensagem_cupom`, `cartao_tpintegra`, `cartao_codoperadora`, `cartao_codbandeira`, `cartao_cnpjoperadora`, `cartao_tband`, `shipay_carteiradigital`, `shipay_psp`, `mppoint_pagamentometodoid`

### `grupotributacao` — 12 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12 (100%) | 1 · 2 · 3 |
| `nome` | 12 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 12 (100%) | 'PA' |
| `id_estado` | 12 (100%) | 14 |
| `id_ncm` | 12 (100%) | 1 |
| `id_cest` | 12 (100%) | 1 |
| `id_cst` | 12 (100%) | 14 · 15 · 16 |
| `id_cfop` | 12 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 12 (100%) | 414 |
| `id_cfop_devolucao` | 12 (100%) | 23 |
| `id_cfop_transferencia` | 12 (100%) | 311 |
| `ncm` | 12 (100%) | '00000000' |
| `icms_saida_aliquota` | 12 (100%) | 0.0000 · 17.0000 |
| `icms_saida_aliquota_red_base_calc` | 12 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 12 (100%) | 0.0000 |
| `pis_saida` | 12 (100%) | '07' · '01' |
| `pis_saida_aliquota` | 12 (100%) | 0.0000 · 0.6500 |
| `cofins_saida` | 12 (100%) | '07' · '01' |
| `cofins_saida_aliquota` | 12 (100%) | 0.0000 · 3.0000 |
| `ipi_cst` | 12 (100%) | '53' |
| `ipi_aliquota` | 12 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 12 (100%) | '999' |
| `preco_cmv` | 12 (100%) | 0.0000 |
| `datahora_alteracao` | 12 (100%) | '2024-06-26 15:30:26' · '2024-09-02 14:35:50' |
| `ativo` | 12 (100%) | '1' |
| `genero` | 11 (92%) | '00' |
| `icms_observacao_fiscal` | 11 (92%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 11 (92%) | 0.0000 |
| `icms_pode_desonerado` | 11 (92%) | 'NAO' |
| `icms_desonerado_aliquota` | 11 (92%) | 0.0000 |
| `icms_efetivo_aliquota` | 11 (92%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 11 (92%) | 0.0000 |
| `icms_st_aliquota` | 11 (92%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 11 (92%) | 0.0000 |
| `icms_isencao_aliquota` | 11 (92%) | 0.0000 |
| `icms_iva` | 11 (92%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `fornecedor` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `id_empresa` | 11 (100%) | 1 |
| `id_estado` | 11 (100%) | 14 · 11 |
| `id_cidade` | 11 (100%) | 184 · 189 · 2564 |
| `tipo` | 11 (100%) | 'J' |
| `tipo_fornecedor` | 11 (100%) | 'SEL' · 'Outros' |
| `nome` | 11 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISMELO' |
| `razao_social` | 11 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'DISMELO' |
| `cnpj_cpf` | 11 (100%) | '00.000.000/0000-00' · '01.520.248/0001-46' · '15.063.305/0001-10' |
| `bairro` | 11 (100%) | 'SEM BAIRRO' · 'ESTRELA' · 'IANETAMA' |
| `fone` | 11 (100%) | '(  )     -   ' · '(  )     -    ' · '(91)93311-3800' |
| `fax` | 11 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 11 (100%) | '1' |
| `obs` | 9 (82%) | 'Fone-1: \nFone-2: \nCel-1: \nCel-2: \n\nMigracao AGILIZE SI · 'Fone-1: (91)93311-3800\nFone-2: \nCel-1: \nCel-2: \n\nMigra |
| `ie` | 7 (64%) | '151893730' · '153626810' · '152203222' |
| `endereco` | 7 (64%) | 'AV.: MAXIMINO PORPINO DA SILVA' · 'AV PRESIDENTE GETULIO VARGAS BR 316 KM71' · 'ROD. MARIO COVAS' |
| `cep` | 7 (64%) | '68743000' · '68740001' · '66650000' |
| `numero` | 6 (55%) | '5555' · '7465' · '259' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `pagar` — 11 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11 (100%) | 1 · 2 · 3 |
| `id_usuario` | 11 (100%) | 1 |
| `id_empresa` | 11 (100%) | 1 |
| `id_pagamento` | 11 (100%) | 46 |
| `id_planocontas` | 11 (100%) | 108 |
| `id_fornecedor` | 11 (100%) | 5 |
| `id_contamovimento` | 11 (100%) | 1 |
| `tipo` | 11 (100%) | 'FP' |
| `status` | 11 (100%) | 'CA' |
| `documento` | 11 (100%) | '00' |
| `numero_nf` | 11 (100%) | '3395471' · '3403111' · '3410236' |
| `lancamento` | 11 (100%) | '2023-02-06' · '2023-02-20' · '2023-03-02' |
| `emissao` | 11 (100%) | '2023-02-06 14:33:10' · '2023-02-20 14:33:10' · '2023-03-02 14:33:10' |
| `vencimento` | 11 (100%) | '2023-03-07' · '2023-03-14' · '2023-03-11' |
| `parcela` | 11 (100%) | '1/1' |
| `valor_original` | 11 (100%) | 1802.0800 · 3332.4000 · 3334.3100 |
| `valor` | 11 (100%) | 1802.0800 · 3332.4000 · 3334.3100 |
| `historico` | 11 (100%) | '2023-02-06' · '2023-02-20' · '2023-03-02' |
| `obs` | 11 (100%) | 'MIGRACAO AGILIZE SISTEMAS: 2024-09-02 14:33:10\nFORNECEDOR: |

_Sempre vazias:_ `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | '1' |

