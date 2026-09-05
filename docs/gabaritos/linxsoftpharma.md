# Gabarito — LINX Softpharma

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `linxsoftpharma` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\LINX_SOFTPHARMA` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `4 - FINANCEIRO POR RELATORIOS.txt` |
| Script de mapeamento | `5 - USUARIOS BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.519 |
| `produto` | 3.856 |
| `fabricante` | 1.987 |
| `cest` | 1.217 |
| `ajusteestoque` | 936 |
| `estoque` | 936 |
| `estoquesaldo` | 936 |
| `pagar` | 372 |
| `cliente` | 101 |
| `receber` | 59 |
| `categoria` | 45 |
| `fornecedor` | 40 |
| `unidade` | 36 |
| `grupotributacao` | 2 |
| **TOTAL** | **21.042** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.519 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10519 (100%) | 1 · 2 · 3 |
| `codigo` | 10519 (100%) | '00000000' · '04090000' · '04100000' |
| `ativo` | 10519 (100%) | '1' |
| `vigenciainicio` | 10443 (99%) | '2022-11-20' |
| `vigenciafim` | 10443 (99%) | '2023-01-31' |
| `chave` | 10443 (99%) | 'BEA5CD' |
| `versao` | 10443 (99%) | '22.2.G' |
| `aliquota_estadual` | 10442 (99%) | 18.000 · 7.000 · 20.000 |
| `aliquota_nacional` | 10439 (99%) | 4.200 · 13.450 · 14.450 |
| `aliquota_internacional` | 10439 (99%) | 6.200 · 19.060 · 17.810 |
| `descricao` | 10044 (95%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 3.856 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3856 (100%) | 14 · 20 · 25 |
| `id_grupotributacao` | 3856 (100%) | 2 |
| `id_categoria` | 3856 (100%) | 37 · 31 · 34 |
| `id_cfop` | 3856 (100%) | 289 |
| `id_cst` | 3856 (100%) | 14 |
| `id_ncm` | 3856 (100%) | 216 · 230 · 239 |
| `id_cest` | 3856 (100%) | 34 · 37 · 30 |
| `id_fabricante` | 3856 (100%) | 335 · 424 · 1059 |
| `id_fornecedor` | 3856 (100%) | 1 |
| `id_unidade` | 3856 (100%) | 1 · 8 |
| `id_subcategoria` | 3856 (100%) | 1 |
| `id_empresa` | 3856 (100%) | 1 |
| `pode_desconto` | 3856 (100%) | 'S' |
| `pode_fracionado` | 3856 (100%) | 'N' |
| `pode_balanca` | 3856 (100%) | 'N' |
| `pode_lote` | 3856 (100%) | 'N' |
| `pode_comissao` | 3856 (100%) | 'S' |
| `pode_lerpeso` | 3856 (100%) | 'N' |
| `pode_atualizarncm` | 3856 (100%) | 'S' |
| `datahora_cadastro` | 3856 (100%) | '2017-06-26 14:20:20' · '2017-11-28 14:20:20' · '2017-12-21 14:20:20' |
| `datahora_alteracao` | 3856 (100%) | '2023-01-13 14:27:13' · '2023-01-13 14:20:23' · '2023-01-13 14:31:58' |
| `preco_compra` | 3856 (100%) | 0.830 · 0.810 · 0.410 |
| `valor_compra` | 3856 (100%) | 0.830 · 0.810 · 0.410 |
| `preco_custo` | 3856 (100%) | 0.830 · 0.810 · 0.410 |
| `preco_venda` | 3856 (100%) | 1.500 · 2.070 · 2.720 |
| `qtd_embalagem` | 3856 (100%) | 1.000 |
| `tipo_produto` | 3856 (100%) | 'PRODUTO' |
| `ativo` | 3856 (100%) | '1' |
| `observacoes` | 3856 (100%) | '\nPRODUTO DE MIGRACAO: 2023-01-13 14:20:38' |
| `rms_med` | 3856 (100%) | '1..003.8.00.43.-0' · '1.4381.0109.003-8' · '1.0535.0156.003-1' |
| `med_podeatualizar` | 3856 (100%) | 'S' |
| `trib_pissaida` | 3856 (100%) | '99' |
| `trib_cofinssaida` | 3856 (100%) | '99' |
| `trib_genero` | 3856 (100%) | '30' · '21' · '33' |
| `nome` | 3855 (100%) | 'SALICETIL 100 MG' · 'CIMEGRIPE 77 C 100 MG/G' · 'INTESTIN 2 MG' |
| `descricao` | 3855 (100%) | 'C/ 10 COMP' · 'ENV C/ 5 G' · 'C/ 4 COMP' |
| `margem_lucro` | 3853 (100%) | 80.720 · 85.190 · 404.880 |
| `custo_medio` | 3845 (100%) | 0.830 · 0.812 · 0.415 |
| `codigo_barras` | 3824 (99%) | '7898100242757' · '7896523208640' · '7898060132655' |
| `trib_icmsaliqsaida` | 3801 (99%) | 18.000 · 25.000 · 15.000 |
| `portaria_med` | 2529 (66%) | ' ' · 'R. AMARELA: A1' · 'R. AMARELA: A2' |
| `estoque` | 936 (24%) | 9.000 · 129.000 · 4.000 |
| `estoque_max` | 450 (12%) | 1.000 · 2.000 · 3.000 |
| `estoque_minimo` | 41 (1%) | 1.000 · 2.000 · 3.000 |
| `referencia` | 35 (1%) | '7896862926120' · '7891058008628' · '7896226504742' |
| `codigo` | 32 (1%) | '05156262300005' · '349' · '05212025200052' |
| `comissao` | 10 (0%) | 10.000 |
| `tipo_med` | 7 (0%) | ' ' |
| `med_classeterapeutica` | 7 (0%) | ' ' |
| `med_unidademedida` | 7 (0%) | ' ' |
| `med_usoprolongado` | 7 (0%) | ' ' |
| `trib_ipisaida` | 7 (0%) | '  ' |
| `linha_med` | 1 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`
 _(+20)_

### `fabricante` — 1.987 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1987 (100%) | 1 · 2 · 3 |
| `nome` | 1987 (100%) | 'PADRAO' · '(FUTURA BIOTCH)' · '2 BRASIL TRADE COMERCIO IMP E EXP' |
| `datahora_alteracao` | 1987 (100%) | '2022-04-20 10:31:31' · '2023-01-13 08:48:08' |
| `ativo` | 1987 (100%) | '1' |

### `cest` — 1.217 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1217 (100%) | 1 · 2 · 3 |
| `cest` | 1217 (100%) | '0000000' · '0100400' · '0103300' |
| `ncm` | 1217 (100%) | '00000000' · '39233000' · '84141000' |
| `descricao` | 1212 (100%) | 'PADRAO' · 'Reservatarios de aleo' · 'Bombas de vacuo' |

### `ajusteestoque` — 936 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 936 (100%) | 1 · 2 · 3 |
| `id_empresa` | 936 (100%) | 1 |
| `id_localestoque` | 936 (100%) | 1 |
| `id_produto` | 936 (100%) | 14 · 47 · 52 |
| `id_usuario` | 936 (100%) | 1 |
| `estoque_desejado` | 936 (100%) | 9.000 · 129.000 · 4.000 |
| `diferenca` | 936 (100%) | 9.000 · 129.000 · 4.000 |
| `data_hora` | 936 (100%) | '2023-01-13 14:20:40' |
| `obs` | 936 (100%) | 'MIGRACAO' |
| `status` | 936 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 936 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 936 (100%) | 1 · 2 · 3 |
| `id_empresa` | 936 (100%) | 1 |
| `id_localestoque` | 936 (100%) | 1 |
| `id_controle` | 936 (100%) | 1 · 2 · 3 |
| `id_produto` | 936 (100%) | 14 · 47 · 52 |
| `quantidade` | 936 (100%) | 9.000 · 129.000 · 4.000 |
| `data_hora` | 936 (100%) | '2023-01-13 14:20:40' |
| `operacao` | 936 (100%) | 'E' |
| `tipo` | 936 (100%) | 'AE' |
| `descricao_tipo` | 936 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 936 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 936 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 936 (100%) | 1 · 2 · 3 |
| `id_empresa` | 936 (100%) | 1 |
| `id_produto` | 936 (100%) | 14 · 47 · 52 |
| `id_localestoque` | 936 (100%) | 1 |
| `quantidade` | 936 (100%) | 9.000 · 129.000 · 4.000 |
| `datahora_alteracao` | 936 (100%) | '2023-01-13 14:20:40' |

### `pagar` — 372 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 372 (100%) | 1 · 2 · 3 |
| `id_usuario` | 372 (100%) | 1 |
| `id_empresa` | 372 (100%) | 1 |
| `id_pagamento` | 372 (100%) | 46 |
| `id_planocontas` | 372 (100%) | 108 |
| `id_fornecedor` | 372 (100%) | 27 · 28 · 29 |
| `id_contamovimento` | 372 (100%) | 1 |
| `tipo` | 372 (100%) | 'FP' |
| `status` | 372 (100%) | 'CA' |
| `documento` | 372 (100%) | '00' |
| `lancamento` | 372 (100%) | '2022-10-04' · '2022-10-25' · '2022-11-01' |
| `emissao` | 372 (100%) | '2022-10-04 14:03:10' · '2022-10-25 14:03:10' · '2022-11-01 14:03:10' |
| `vencimento` | 372 (100%) | '2022-12-03' · '2022-12-09' · '2023-01-08' |
| `parcela` | 372 (100%) | '1/1' |
| `valor_original` | 372 (100%) | 12.040 · 12.880 · 13.150 |
| `valor` | 372 (100%) | 12.040 · 12.880 · 13.150 |
| `historico` | 372 (100%) | 'MIGRACAO LINX SOFTPHARMA: 2023-01-13 14:03:10' |
| `obs` | 372 (100%) | 'FORNECEDOR: F&F DISTR DE PRODUTOS FARMACEUTICOS\nDOCUMENTO: |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `cliente` — 101 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 101 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 101 (100%) | '9' |
| `nome` | 101 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'BALCAO' |
| `ativo` | 101 (100%) | '1' |
| `tipo` | 101 (100%) | 'F' · 'J' |
| `id_pais` | 101 (100%) | 34 |
| `id_estado` | 101 (100%) | 22 · 17 · 5 |
| `id_cidade` | 101 (100%) | 51 · 4163 · 2095 |
| `id_estado2` | 101 (100%) | 22 · 17 · 5 |
| `id_cidade2` | 101 (100%) | 51 · 4163 · 2095 |
| `id_empresa` | 101 (100%) | 1 |
| `sexo_adi` | 101 (100%) | ' ' · 'Masculino' · 'Feminino' |
| `data_cadastro` | 101 (100%) | '2019-09-25' · '2023-01-13' |
| `pode_aprazo` | 101 (100%) | 'S' |
| `pode_cartacobranca` | 101 (100%) | 'S' |
| `tabela_preco` | 101 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 101 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 101 (100%) | '(  )    -    ' |
| `avalista_cpf` | 99 (98%) | '   .   .   -  ' |
| `avalista_fone` | 99 (98%) | '(  )    -    ' |
| `endereco` | 99 (98%) | 'RUA' · 'URBIS 1 CAMINHO M' · 'RUA PRINCESA ISABEL' |
| `numero` | 99 (98%) | 'SN' · '1' · '8' |
| `bairro` | 99 (98%) | 'GERAL' · 'JEQUIEZINHO' · 'JOAQUIM ROMAO' |
| `obs` | 99 (98%) | 'FONE: \nCEL: \nMIGRAO LINX SOFTPHARMA: 2023-01-13 11:42:42' · 'FONE: (71)99999-9999\nCEL: \nMIGRAO LINX SOFTPHARMA: 2023-0 |
| `orgao` | 99 (98%) | 'SSP' |
| `cep` | 88 (87%) | '40000000' · '45200000' · '45200615' |
| `cpf_cnpj` | 86 (85%) | '00000000000' · '65680898500' · '07211589515' |
| `nascimento_adi` | 79 (78%) | '1969-06-01' · '1947-10-01' · '1964-04-30' |
| `rg` | 70 (69%) | '0346564646' · '15254789532' · '02152334' |
| `referencia` | 46 (46%) | '-FLORICULTURA' · 'EMPRESA - FLORICULTURA SCHULTZ' · 'ALTO DO FUNIL - PROXIMO PADARIA LOPES' |
| `tel_comercial` | 26 (26%) | '(73)98209-2332' · '(73)99137-4293' · '(73)99949-8942' |
| `telefone` | 24 (24%) | '(71)99999-9999' · '(73)98822-9449' · '(73)98893-8113' |
| `estcivil_adi` | 4 (4%) | ' ' |
| `datahora_alteracao` | 4 (4%) | '2022-04-20 10:31:31' · '2023-01-13 14:14:39' · '2023-01-13 14:24:41' |
| `email_adi` | 2 (2%) | 'fpopulardabahia@gmail.com;' · 'amanda_schultz@outlook.com;' |
| `pai_adi` | 1 (1%) | 'Samuel de Lima Trindade' |
| `mae_adi` | 1 (1%) | 'Ivonete Meira Trindade' |
| `conjuje` | 1 (1%) | 'Talita Brito Silva Trindade' |
| `razao_social` | 1 (1%) | 'JARDIM DAS BORBOLETAS' |

_Sempre vazias:_ `ie`, `im`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+30)_

### `receber` — 59 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 59 (100%) | 1 · 2 · 3 |
| `id_empresa` | 59 (100%) | 1 |
| `id_cliente` | 59 (100%) | 14 · 95 · 37 |
| `id_usuario` | 59 (100%) | 1 |
| `id_cobrador` | 59 (100%) | 1 |
| `id_vendedor` | 59 (100%) | 1 |
| `id_operador` | 59 (100%) | 1 |
| `id_pagamento` | 59 (100%) | 6 |
| `id_planocontas` | 59 (100%) | 29 |
| `id_contamovimento` | 59 (100%) | 1 |
| `id_convenio` | 59 (100%) | 1 |
| `tipo` | 59 (100%) | 'FD' |
| `status` | 59 (100%) | 'CA' |
| `documento` | 59 (100%) | '00' |
| `lancamento` | 59 (100%) | '2022-10-09' · '2023-01-02' · '2023-01-04' |
| `emissao` | 59 (100%) | '2022-10-09 13:55:39' · '2023-01-02 13:55:39' · '2023-01-04 13:55:39' |
| `vencimento` | 59 (100%) | '2022-11-01' · '2023-02-01' · '2023-02-03' |
| `parcela` | 59 (100%) | '1/1' |
| `valor_original` | 59 (100%) | 5.900 · 54.740 · 29.230 |
| `historico` | 59 (100%) | 'MIGRACAO LINX SOFTPHARMA: 2023-01-13 13:55:39' |
| `obs` | 59 (100%) | 'CLIENTE: RENISON M TRINDADE\nCOD: 100000060001' · 'CLIENTE: ANA CLAUDIA BARBOSA DA SILVA\nCOD: 100000870003' · 'CLIENTE: ANDERSON SANTOS AMORIM\nCOD: 100000290003 ' |

_Sempre vazias:_ `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `categoria` — 45 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 45 (100%) | 1 · 2 · 3 |
| `nome` | 45 (100%) | 'PADRAO' · 'ACESSORIOS' · 'ALIMENTOS' |
| `datahora_alteracao` | 45 (100%) | '2022-04-20 10:31:31' · '2023-01-13 09:08:00' |
| `ativo` | 45 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `fornecedor` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `id_empresa` | 40 (100%) | 1 |
| `id_estado` | 40 (100%) | 14 · 5 · 8 |
| `id_cidade` | 40 (100%) | 184 · 2095 · 2163 |
| `tipo` | 40 (100%) | 'J' |
| `tipo_fornecedor` | 40 (100%) | 'SEL' · 'Outros' |
| `nome` | 40 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FARMACIA MAIS ECONOMIA' |
| `razao_social` | 40 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FARMACIA MAIS ECONOMIA' |
| `cnpj_cpf` | 40 (100%) | '00.000.000/0000-00' · '28.914.280/0001-62' · '37.361.125/0001-57' |
| `bairro` | 40 (100%) | 'SEM BAIRRO' · 'GERAL' · 'CENTRO' |
| `fone` | 40 (100%) | '(  )    -    ' |
| `fax` | 40 (100%) | '(  )    -    ' |
| `ativo` | 40 (100%) | '1' |
| `ie` | 38 (95%) | '144243075' · '168035588E' · '160611502' |
| `endereco` | 38 (95%) | 'AVENIDA GOVERNADOR LOMANTO' · 'AVGOVERNADORLOMANTOJUNIOR' · 'AV JURACY MAGALHAES' |
| `obs` | 38 (95%) | 'FONE: \nFAX: \nCONTATO: \nFONE COM: \nCEL: \n\nMIGRACAO LIN · 'FONE: 982092332\nFAX: \nCONTATO: \nFONE COM: \nCEL: \n\nMIG |
| `numero` | 28 (70%) | '1390' · '1177' · '4178' |
| `cep` | 5 (12%) | '44051020' · '45300000' · '45120000' |
| `email_site` | 2 (5%) | 'fpopulardabahia@gmail.com;' · 'suporte@softpharma.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2022-04-20 10:31:31' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 2 (100%) | 'PA' · 'BA' |
| `id_estado` | 2 (100%) | 14 · 5 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' · '99' |
| `cofins_saida` | 2 (100%) | '07' · '99' |
| `ativo` | 2 (100%) | '1' |
| `genero` | 1 (50%) | '30' |
| `icms_saida_aliquota` | 1 (50%) | 18.000 |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

