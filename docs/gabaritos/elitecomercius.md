# Gabarito — Elite Comercius

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `elitecomercius` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ELITE_COMERCIUS` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 25.585 |
| `ncm` | 21.497 |
| `ajusteestoque` | 9.112 |
| `estoquesaldo` | 9.112 |
| `estoque` | 9.112 |
| `cest` | 2.491 |
| `receber` | 858 |
| `cliente` | 660 |
| `fabricante` | 150 |
| `unidade` | 106 |
| `fornecedor` | 85 |
| `categoria` | 66 |
| `cst` | 46 |
| `grupotributacao` | 8 |
| `subcategoria` | 2 |
| `pagar` | 2 |
| **TOTAL** | **78.892** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 25.585 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25585 (100%) | 100000 · 100001 · 100002 |
| `id_grupotributacao` | 25585 (100%) | 3 · 4 · 2 |
| `id_categoria` | 25585 (100%) | 12 · 1 · 8 |
| `id_cfop` | 25585 (100%) | 289 · 355 |
| `id_cst` | 25585 (100%) | 21 · 22 · 15 |
| `id_ncm` | 25585 (100%) | 560 · 404 · 499 |
| `id_cest` | 25585 (100%) | 9 · 20 · 16 |
| `id_fabricante` | 25585 (100%) | 1 · 46 · 68 |
| `id_fornecedor` | 25585 (100%) | 1 · 46 · 36 |
| `id_unidade` | 25585 (100%) | 1 · 49 · 22 |
| `id_subcategoria` | 25585 (100%) | 1 |
| `id_empresa` | 25585 (100%) | 1 |
| `pode_desconto` | 25585 (100%) | 'S' |
| `pode_fracionado` | 25585 (100%) | 'N' · 'S' |
| `pode_balanca` | 25585 (100%) | 'N' · 'S' |
| `pode_lote` | 25585 (100%) | 'N' |
| `pode_comissao` | 25585 (100%) | 'S' |
| `pode_lerpeso` | 25585 (100%) | 'N' |
| `pode_atualizarncm` | 25585 (100%) | 'S' |
| `datahora_cadastro` | 25585 (100%) | '2025-07-18 16:26:32' · '2025-07-18 16:46:03' |
| `datahora_alteracao` | 25585 (100%) | '2025-07-18 16:26:34' · '2025-07-18 16:46:05' |
| `preco_compra` | 25585 (100%) | 8.2300 · 15.8900 · 409.9000 |
| `valor_compra` | 25585 (100%) | 8.2300 · 15.8900 · 409.9000 |
| `preco_custo` | 25585 (100%) | 8.2300 · 15.8900 · 409.9000 |
| `custo_medio` | 25585 (100%) | 0.0000 |
| `preco_venda` | 25585 (100%) | 3.0000 · 25.0000 · 560.0000 |
| `margem_ideal` | 25585 (100%) | 0.0000 |
| `margem_lucro` | 25585 (100%) | 0.0000 |
| `desconto_max` | 25585 (100%) | 0.0000 · 5.0000 · 55.0000 |
| `preco_venda2` | 25585 (100%) | 0.0000 · 191.5000 · 8.9000 |
| `margem_lucro2` | 25585 (100%) | 0.0000 |
| `qtd_minimapv2` | 25585 (100%) | 0.0000 |
| `desconto_max2` | 25585 (100%) | 0.0000 |
| `preco_venda3` | 25585 (100%) | 0.0000 |
| `margem_lucro3` | 25585 (100%) | 0.0000 |
| `qtd_minimapv3` | 25585 (100%) | 0.0000 |
| `desconto_max3` | 25585 (100%) | 0.0000 |
| `preco_venda4` | 25585 (100%) | 0.0000 |
| `margem_lucro4` | 25585 (100%) | 0.0000 |
| `qtd_minimapv4` | 25585 (100%) | 0.0000 |
| `desconto_max4` | 25585 (100%) | 0.0000 |
| `preco_antigo` | 25585 (100%) | 0.0000 |
| `valor_frete` | 25585 (100%) | 0.0000 |
| `ipi` | 25585 (100%) | 0.0000 |
| `preco_promocao` | 25585 (100%) | 0.0000 |
| `comissao` | 25585 (100%) | 0.0000 |
| `comissao_valor` | 25585 (100%) | 0.0000 |
| `fidelidade_pontos` | 25585 (100%) | 0.0000 |
| `estoque` | 25585 (100%) | 50.0000 · 0.0000 · 6.0000 |
| `estoque_minimo` | 25585 (100%) | 3.0000 · 0.0000 · 1.0000 |
| `estoque_max` | 25585 (100%) | 0.0000 |
| `estoque_tara` | 25585 (100%) | 0.0000 |
| `qtd_embalagem` | 25585 (100%) | 1.0000 |
| `peso_bruto` | 25585 (100%) | 0.0000 |
| `peso_liquido` | 25585 (100%) | 0.0000 |
| `tipo_produto` | 25585 (100%) | 'PRODUTO' |
| `observacoes` | 25585 (100%) | '\nPRODUTO DE MIGRACAO: 2025-07-18 16:29:01' · '\nPRODUTO DE MIGRACAO: 2025-07-18 16:48:31' |
| `local` | 25585 (100%) | 'FERRAMENTA' · 'DIVERSOS' · 'BOTINA' |
| `rms_med` | 25585 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 25585 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 25585 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 25585 (100%) | 0.0000 |
| `comb_valorpartida` | 25585 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 25585 (100%) | 0.0000 |
| `med_podeatualizar` | 25585 (100%) | 'S' |
| `med_precovendafpop` | 25585 (100%) | 0.0000 |
| `med_margemfpop` | 25585 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 25585 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 25585 (100%) | 0.0000 |
| `med_apresentacaofpop` | 25585 (100%) | 0.0000 |
| `trib_issaliqsaida` | 25585 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 25585 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 25585 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 25585 (100%) | 0.0000 |
| `trib_ipisaida` | 25585 (100%) | '53' |
| `trib_ipialiqsaida` | 25585 (100%) | 0.0000 |
| `trib_pissaida` | 25585 (100%) | '07' |
| `trib_pisaliqsaida` | 25585 (100%) | 0.6500 · 0.0000 |
| `trib_cofinssaida` | 25585 (100%) | '07' |
| `trib_cofinsaliqsaida` | 25585 (100%) | 3.0000 · 0.0000 |
| `trib_genero` | 25585 (100%) | '82' · '42' · '72' |
| `codigo` | 25584 (100%) | '++++' · '00000' · '00001' |
| `nome` | 25576 (100%) | 'CORREIA EM TIPO A 38 WORKER' · 'BEBEDOURO AUT CHUPETA MORDIDA GD' · 'ARAME LISO OVALADO 500MT - Z700' |
| `ativo` | 14517 (57%) | '1' |
| `referencia` | 6645 (26%) | '00853' · '03365' · 'L2147' |
| `codigo_barras` | 1523 (6%) | '02542' · '02006' · '02277' |
| `descricao` | 211 (1%) | 'UMA SOLUCAO ANTIMICROBIANA, ANTI-INFLAMATÃRIA E CICATRIZAN · 'INDICACAO:INDICADO NOS CASOS DE ANOREXIA (PERDA DO APETITE) · 'INDICADO NA PREVENCAO E TRATAMENTO DA ANEMIA PROVOCADA POR  |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 21.497 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21497 (100%) | 1 · 2 · 3 |
| `codigo` | 21497 (100%) | '00000000' · '00051900' · '00071400' |
| `aliquota_nacional` | 21497 (100%) | 13.4500 · 0.0000 · 16.7500 |
| `aliquota_internacional` | 21497 (100%) | 15.4500 · 0.0000 · 16.9800 |
| `aliquota_estadual` | 21497 (100%) | 19.0000 · 0.0000 · 7.0000 |
| `aliquota_municipal` | 21497 (100%) | 0.0000 |
| `ativo` | 21497 (100%) | '1' |
| `vigenciainicio` | 21018 (98%) | '2025-04-20' |
| `vigenciafim` | 21018 (98%) | '2025-05-31' |
| `chave` | 21018 (98%) | '8AFAC7' |
| `versao` | 21018 (98%) | '25.1.E' |
| `descricao` | 19930 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 966 (4%) | '01' · '02' · '04' |

### `ajusteestoque` — 9.112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9112 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9112 (100%) | 1 |
| `id_localestoque` | 9112 (100%) | 1 |
| `id_produto` | 9112 (100%) | 100000 · 100005 · 100006 |
| `id_usuario` | 9112 (100%) | 1 |
| `estoque_desejado` | 9112 (100%) | 50.0000 · 6.0000 · 1.0000 |
| `estoque_antigo` | 9112 (100%) | 0.0000 |
| `diferenca` | 9112 (100%) | 50.0000 · 6.0000 · 1.0000 |
| `data_hora` | 9112 (100%) | '2025-07-18 16:29:02' · '2025-07-18 16:48:33' |
| `obs` | 9112 (100%) | 'MIGRACAO' |
| `status` | 9112 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 9.112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9112 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9112 (100%) | 1 |
| `id_produto` | 9112 (100%) | 100000 · 100005 · 100006 |
| `id_localestoque` | 9112 (100%) | 1 |
| `quantidade` | 9112 (100%) | 50.0000 · 6.0000 · 1.0000 |
| `datahora_alteracao` | 9112 (100%) | '2025-07-18 16:29:03' · '2025-07-18 16:48:33' |

### `estoque` — 9.112 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9112 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9112 (100%) | 1 |
| `id_localestoque` | 9112 (100%) | 1 |
| `id_controle` | 9112 (100%) | 1 · 2 · 3 |
| `id_produto` | 9112 (100%) | 100000 · 100005 · 100006 |
| `quantidade` | 9112 (100%) | 50.0000 · 6.0000 · 1.0000 |
| `data_hora` | 9112 (100%) | '2025-07-18 16:29:02' · '2025-07-18 16:48:33' |
| `operacao` | 9112 (100%) | 'E' |
| `tipo` | 9112 (100%) | 'AE' |
| `descricao_tipo` | 9112 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 9112 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 2.491 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2491 (100%) | 1 · 2 · 3 |
| `cest` | 2491 (100%) | '0000000' · '0080080' · '0080800' |
| `ncm` | 2491 (100%) | '00000000' · '0000000' · '8203' |
| `descricao` | 2468 (99%) | 'PADRAO' · 'Outras peaas, partes e acessarios para veaculos automotores · 'Limas, grosas, alicates (mesmo cortantes), tenazes, pinaas, |

### `receber` — 858 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 858 (100%) | 1 · 2 · 3 |
| `id_empresa` | 858 (100%) | 1 |
| `id_cliente` | 858 (100%) | 183 · 199 · 197 |
| `id_usuario` | 858 (100%) | 1 |
| `id_cobrador` | 858 (100%) | 1 |
| `id_vendedor` | 858 (100%) | 1 |
| `id_operador` | 858 (100%) | 1 |
| `id_pagamento` | 858 (100%) | 6 |
| `id_planocontas` | 858 (100%) | 29 |
| `id_contamovimento` | 858 (100%) | 1 |
| `tipo` | 858 (100%) | 'FD' |
| `status` | 858 (100%) | 'CA' |
| `documento` | 858 (100%) | '00' |
| `n_documento` | 858 (100%) | '128793-7' · '136075-7' · '138327-7' |
| `lancamento` | 858 (100%) | '2017-06-27' · '2017-11-11' · '2017-12-19' |
| `emissao` | 858 (100%) | '2017-06-27 16:23:43' · '2017-11-11 16:23:43' · '2017-12-19 16:23:43' |
| `vencimento` | 858 (100%) | '2017-07-27' · '2017-12-11' · '2018-01-18' |
| `parcela` | 858 (100%) | '1/1' |
| `valor_original` | 858 (100%) | 525.0000 · 169.6000 · 84.8000 |
| `historico` | 858 (100%) | 'MIGRACAO ELITE COMERCIUS: 2025-07-18 16:23:43' · 'MIGRACAO ELITE COMERCIUS: 2025-07-18 16:45:57' |
| `obs` | 858 (100%) | 'DOC: 128793-7\nPAG: Ref. Venda de Produtos/ServiÃ§os NÂº: 1 · 'DOC: 136075-7\nPAG: Ref. Venda de Produtos/ServiÃ§os NÂº: 1 · 'DOC: 138327-7\nPAG: Ref. Venda de Produtos/ServiÃ§os NÂº: 1 |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 660 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 660 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 660 (100%) | '9' · '1' |
| `nome` | 660 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'VENDA AO CONSUMIDOR' |
| `limite_credito` | 660 (100%) | 0.0000 · 1500.0000 |
| `tipo` | 660 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 660 (100%) | 34 · 78 |
| `id_estado` | 660 (100%) | 22 · 14 · 28 |
| `id_cidade` | 660 (100%) | 51 · 206 · 207 |
| `id_estado2` | 660 (100%) | 22 · 14 · 28 |
| `id_cidade2` | 660 (100%) | 51 · 206 · 207 |
| `id_empresa` | 660 (100%) | 1 |
| `renda_emp` | 660 (100%) | 0.0000 |
| `renda_conj` | 660 (100%) | 0.0000 |
| `data_cadastro` | 660 (100%) | '2019-09-25' · '2001-10-24' · '2010-08-04' |
| `datahora_alteracao` | 660 (100%) | '2024-12-09 15:45:21' · '2025-07-18 16:26:31' · '2025-07-18 16:46:02' |
| `poupanca` | 660 (100%) | 0.0000 |
| `pode_aprazo` | 660 (100%) | 'S' |
| `pode_cartacobranca` | 660 (100%) | 'S' |
| `tabela_preco` | 660 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 660 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 660 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 660 (100%) | '   .   .   -  ' |
| `avalista_fone` | 660 (100%) | '(  )    -    ' |
| `avalista_renda` | 660 (100%) | 0.0000 |
| `ativo` | 658 (100%) | '1' |
| `razao_social` | 656 (99%) | 'VENDA AO CONSUMIDOR' · 'AGROYAN COM E REPRESENTACAO LTDA' · 'USAR CADASTRO' |
| `obs` | 656 (99%) | 'FONE-1: \nFONE-2: \nFAX: \nOBS: ' · 'FONE-1: 91034622180\nFONE-2: \nFAX: \nOBS: ' · 'FONE-1: 9181255908\nFONE-2: \nFAX: \nOBS: ' |
| `numero_cartao` | 656 (99%) | '1' · '2' · '3' |
| `cep` | 635 (96%) | '68600000' · '78700030' · '6860000' |
| `bairro` | 633 (96%) | 'CENTRO' · 'PERPETUO SOCORRO' · 'VILA VERDE' |
| `endereco` | 632 (96%) | 'AV. VISCONDE DO RIO BRANCO' · 'RUA JOAO PESSOA' · 'AV. NAZEAZENO FERREIRA' |
| `cpf_cnpj` | 621 (94%) | '00000000000' · '02166683000187' · '64299520297' |
| `nascimento_adi` | 595 (90%) | '2001-01-01' · '1980-11-07' · '1947-11-10' |
| `rg` | 427 (65%) | '3412409' · '3338317' · '2625184' |
| `mae_adi` | 353 (53%) | 'MARIA DA COSTA SOUZA' · 'MARIA ANTONIA PEIXOTO REBELO' · 'DALGISA PEREIRA DA SILVA' |
| `pai_adi` | 341 (52%) | 'VALDIR ARAUJO DE SOUZA' · 'ALVARO DE ALMEIDA REBELO' · 'ANTONIO GOMES DA SILVA ' |
| `referencia` | 314 (48%) | 'RESIDENCIAL IDALILA' · 'AO LADO MIGUEL TAXISTA' · 'BALNEARIO AGUA FRIA' |
| `telefone` | 308 (47%) | '(91)98888-5564' · '(91)99969-4347' · '(91)98800-8001' |
| `numero` | 169 (26%) | 'SN' · '2161' · '2' |
| `conjuje` | 76 (12%) | 'SIMONE NAZARE DA S ROSARIO' · 'TEREZINHA DA S M SANTOS' · 'NELZILA DOS SANTOS REIS' |
| `email_adi` | 21 (3%) | 'adeparalbvet@yahoo.com.br' · 'braulio pinho@yahoo.com' · 'socorrolobao@hotmail.com' |
| `ie` | 16 (2%) | '151974527' · '152302581' · '9025805140' |
| `sexo_adi` | 4 (1%) | ' ' |
| `estcivil_adi` | 4 (1%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`
 _(+26)_

### `fabricante` — 150 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 150 (100%) | 1 · 2 · 3 |
| `nome` | 150 (100%) | 'PADRAO' · ',' · 'AGENER' |
| `datahora_alteracao` | 150 (100%) | '2024-12-09 15:45:21' · '2025-07-18 15:57:49' · '2025-07-18 16:42:01' |
| `ativo` | 150 (100%) | '1' |

### `unidade` — 106 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 106 (100%) | 1 · 2 · 3 |
| `descricao` | 106 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 106 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 106 (100%) | '2024-12-09 15:45:21' · '2025-07-18 15:57:31' · '2025-07-18 16:41:47' |
| `ativo` | 106 (100%) | '1' |
| `nome` | 42 (40%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fornecedor` — 85 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 85 (100%) | 1 · 2 · 3 |
| `id_empresa` | 85 (100%) | 1 |
| `id_estado` | 85 (100%) | 14 · 10 · 21 |
| `id_cidade` | 85 (100%) | 184 · 207 · 191 |
| `tipo` | 85 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 85 (100%) | 'SEL' · 'Outros' |
| `nome` | 85 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ESTRELKA DO NORTE' |
| `razao_social` | 85 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'COM DIST E IND ESTRELA DO NORTE LTDA' |
| `fone` | 85 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 85 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 85 (100%) | '1' |
| `cnpj_cpf` | 83 (98%) | '00.000.000/0000-00' · '04.658.821/0001-70' · '08.648.113/0001-00' |
| `bairro` | 81 (95%) | 'SEM BAIRRO' · 'COQUEIRO' · 'LAGOA VERDE' |
| `obs` | 81 (95%) | 'FONE-1: 9133465900\nFONE-2: \nFAX: \nCONTATO: ' · 'FONE-1: \nFONE-2: \nFAX: \nCONTATO: ' · 'FONE-1: 9137445721\nFONE-2: 9198759851\nFAX: \nCONTATO: ' |
| `cep` | 79 (93%) | '66650000' · '68790000' · '65900000' |
| `endereco` | 78 (92%) | 'ROD MARIO COVAS, 259' · 'ROD PA-140, 30' · 'RODOVIA BR 010 - KM 261 S/N' |
| `ie` | 73 (86%) | '152203222' · '122775350' · '0450004414' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`

### `categoria` — 66 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 66 (100%) | 1 · 2 · 3 |
| `nome` | 66 (100%) | 'PADRAO' · 'ACESSORIOS' · 'ADUBOS' |
| `comissao` | 66 (100%) | 0.0000 |
| `pode_gourmet` | 66 (100%) | 'SIM' |
| `datahora_alteracao` | 66 (100%) | '2024-12-09 15:45:21' · '2025-07-18 15:57:09' · '2025-07-18 16:41:39' |
| `ativo` | 66 (100%) | 1 |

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

### `grupotributacao` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'GRUPO PADRAO' · '\|Â  CST 102Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 07 * 07Â  /Â · '\|Â  CST 400Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 07 * 07Â  /Â |
| `uf` | 8 (100%) | 'PA' |
| `id_estado` | 8 (100%) | 14 |
| `id_ncm` | 8 (100%) | 1 |
| `id_cest` | 8 (100%) | 1 |
| `id_cst` | 8 (100%) | 14 · 15 · 21 |
| `id_cfop` | 8 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 8 (100%) | 414 |
| `id_cfop_devolucao` | 8 (100%) | 23 |
| `id_cfop_transferencia` | 8 (100%) | 311 |
| `ncm` | 8 (100%) | '00000000' |
| `icms_saida_aliquota` | 8 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 8 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 8 (100%) | 0.0000 |
| `icms_pode_desonerado` | 8 (100%) | 'NAO' |
| `pis_saida` | 8 (100%) | '07' |
| `pis_saida_aliquota` | 8 (100%) | 0.0000 · 0.6500 |
| `cofins_saida` | 8 (100%) | '07' |
| `cofins_saida_aliquota` | 8 (100%) | 0.0000 · 3.0000 |
| `ipi_cst` | 8 (100%) | '53' |
| `ipi_aliquota` | 8 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 8 (100%) | '999' |
| `preco_cmv` | 8 (100%) | 0.0000 |
| `datahora_alteracao` | 8 (100%) | '2024-12-09 15:45:21' · '2025-07-18 16:29:40' · '2025-07-18 16:49:18' |
| `ativo` | 8 (100%) | '1' |
| `genero` | 6 (75%) | '00' |
| `icms_observacao_fiscal` | 6 (75%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 6 (75%) | 0.0000 |
| `icms_desonerado_aliquota` | 6 (75%) | 0.0000 |
| `icms_efetivo_aliquota` | 6 (75%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 6 (75%) | 0.0000 |
| `icms_st_aliquota` | 6 (75%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 6 (75%) | 0.0000 |
| `icms_isencao_aliquota` | 6 (75%) | 0.0000 |
| `icms_iva` | 6 (75%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `subcategoria` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 |
| `id_categoria` | 2 (100%) | 1 |
| `nome` | 2 (100%) | 'PADRAO' |
| `datahora_alteracao` | 2 (100%) | '2024-12-09 15:45:21' |
| `ativo` | 2 (100%) | 1 |

### `pagar` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_usuario` | 2 (100%) | 1 |
| `id_empresa` | 2 (100%) | 1 |
| `id_pagamento` | 2 (100%) | 46 |
| `id_planocontas` | 2 (100%) | 108 |
| `id_fornecedor` | 2 (100%) | 22 · 73 |
| `id_contamovimento` | 2 (100%) | 1 |
| `tipo` | 2 (100%) | 'FP' |
| `status` | 2 (100%) | 'CA' |
| `documento` | 2 (100%) | '00' |
| `lancamento` | 2 (100%) | '2020-07-14' · '2021-08-31' |
| `emissao` | 2 (100%) | '2020-07-14 16:26:18' · '2021-08-31 16:26:18' |
| `vencimento` | 2 (100%) | '2020-08-13' · '2021-09-30' |
| `parcela` | 2 (100%) | '1/1' |
| `valor_original` | 2 (100%) | 516.5300 · 7962.8300 |
| `valor` | 2 (100%) | 516.5300 · 7962.8300 |
| `historico` | 2 (100%) | 'MIGRACAO ELITE COMERCIUS: 2025-07-18 16:26:18' |
| `valor_arec` | 2 (100%) | 516.5300 · 7962.8300 |
| `obs` | 2 (100%) | 'DOC: 1\nPAG: \nN BANCO: ' · 'DOC: 501-1-1-1\nPAG: \nN BANCO: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

