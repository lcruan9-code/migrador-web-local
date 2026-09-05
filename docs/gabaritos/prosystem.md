# Gabarito — Prosystem

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `prosystem` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\PROSYSTEM` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - PROSYSTEM.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 195.064 |
| `ncm` | 31.927 |
| `ajusteestoque` | 31.580 |
| `estoque` | 31.580 |
| `estoquesaldo` | 31.580 |
| `cest` | 3.536 |
| `fabricante` | 587 |
| `fornecedor` | 253 |
| `unidade` | 203 |
| `cliente` | 86 |
| `cst` | 46 |
| `subcategoria` | 36 |
| `categoria` | 18 |
| `grupotributacao` | 13 |
| **TOTAL** | **326.509** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 195.064 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 195064 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 195064 (100%) | '1' · '2' · '3' |
| `nome` | 195064 (100%) | 'ATROVENT 0,25MG SOL INAL FR 20ML' · 'RISPERIDONA 2MG CX 20 COMP REV ACHE GEN' · 'ADALAT 10MG FR 60 CAP' |
| `id_grupotributacao` | 195064 (100%) | 3 · 2 · 4 |
| `id_categoria` | 195064 (100%) | 2 · 1 · 3 |
| `id_cfop` | 195064 (100%) | 289 |
| `id_cst` | 195064 (100%) | 14 · 13 · 15 |
| `id_ncm` | 195064 (100%) | 307 · 363 · 344 |
| `id_cest` | 195064 (100%) | 1 · 13 · 14 |
| `id_fabricante` | 195064 (100%) | 38 · 5 · 26 |
| `id_fornecedor` | 195064 (100%) | 31 · 1 · 26 |
| `id_unidade` | 195064 (100%) | 24 · 4 · 1 |
| `id_subcategoria` | 195064 (100%) | 2 · 3 · 1 |
| `id_empresa` | 195064 (100%) | 1 |
| `pode_desconto` | 195064 (100%) | 'S' |
| `pode_fracionado` | 195064 (100%) | 'N' · 'S' |
| `pode_balanca` | 195064 (100%) | 'N' · 'S' |
| `pode_lote` | 195064 (100%) | 'N' · 'S' |
| `pode_comissao` | 195064 (100%) | 'S' |
| `pode_lerpeso` | 195064 (100%) | 'N' |
| `pode_atualizarncm` | 195064 (100%) | 'S' |
| `datahora_cadastro` | 195064 (100%) | '2011-04-19 19:12:37' · '2011-04-19 19:12:31' · '2011-04-19 19:12:40' |
| `datahora_alteracao` | 195064 (100%) | '2023-10-31 15:27:39' · '2023-10-31 15:48:02' · '2023-10-31 15:46:47' |
| `qtd_embalagem` | 195064 (100%) | 1.000 · 50.000 · 20.000 |
| `tipo_produto` | 195064 (100%) | 'PRODUTO' |
| `ativo` | 195064 (100%) | '1' |
| `observacoes` | 195064 (100%) | '\nPRODUTO DE MIGRACAO: 2023-10-31 15:35:11' · '\nPRODUTO DE MIGRACAO: 2024-12-31 12:02:12' |
| `rms_med` | 195064 (100%) | ' .    .    .   - ' · '1.0107.0226.003-1' · '1.0573.0127.006-5' |
| `med_podeatualizar` | 195064 (100%) | 'S' |
| `trib_pissaida` | 195064 (100%) | '07' |
| `trib_cofinssaida` | 195064 (100%) | '07' |
| `trib_genero` | 195063 (100%) | '30' · '33' · '96' |
| `trib_icmsaliqsaida` | 195062 (100%) | 19.000 · 19.0000 · 0.0000 |
| `preco_venda` | 194513 (100%) | 21.000 · 110.510 · 37.330 |
| `preco_compra` | 194512 (100%) | 16.890 · 79.940 · 27.000 |
| `valor_compra` | 194512 (100%) | 16.890 · 79.940 · 27.000 |
| `preco_custo` | 194512 (100%) | 16.890 · 79.940 · 27.000 |
| `codigo_barras` | 192306 (99%) | '7896026300216' · '7896658000461' · '7891106000918' |
| `margem_lucro` | 189790 (97%) | 24.330 · 38.240 · 38.260 |
| `estoque` | 146222 (75%) | 1.000 · 2.000 · 264.000 |
| `comissao` | 132089 (68%) | 10.000 · 1.000 · 0.0000 |
| `desconto_max` | 131267 (67%) | 78.960 · -7.050 · -4.440 |
| `preco_promocao` | 131246 (67%) | 53.000 · 35010.860 · 0.310 |
| `trib_icmsaliqredbasecalcsaida` | 131242 (67%) | 68.000 · 18.980 · 13.460 |
| `trib_ipisaida` | 131239 (67%) | '  ' · '53' |
| `trib_ipialiqsaida` | 131239 (67%) | 6.000 · 0.0000 |
| `preco_venda2` | 131238 (67%) | 3697024.000 · 172799.840 · 0.0000 |
| `margem_lucro2` | 131238 (67%) | 37044228.660 · 2130600.860 · 0.0000 |
| `preco_venda3` | 131237 (67%) | 103.000 · 0.0000 |
| `margem_lucro3` | 131237 (67%) | 880.950 · 0.0000 |
| `peso_bruto` | 131237 (67%) | 52480.000 · 0.0000 |
| `peso_liquido` | 131237 (67%) | 35.000 · 0.0000 |
| `custo_medio` | 131236 (67%) | 0.0000 |
| `margem_ideal` | 131236 (67%) | 0.0000 |
| `qtd_minimapv2` | 131236 (67%) | 0.0000 |
| `desconto_max2` | 131236 (67%) | 0.0000 |
| `qtd_minimapv3` | 131236 (67%) | 0.0000 |
| `desconto_max3` | 131236 (67%) | 0.0000 |
| `preco_venda4` | 131236 (67%) | 0.0000 |
| `margem_lucro4` | 131236 (67%) | 0.0000 |
| `qtd_minimapv4` | 131236 (67%) | 0.0000 |
| `desconto_max4` | 131236 (67%) | 0.0000 |
| `preco_antigo` | 131236 (67%) | 0.0000 |
| `valor_frete` | 131236 (67%) | 0.0000 |
| `ipi` | 131236 (67%) | 0.0000 |
| `comissao_valor` | 131236 (67%) | 0.0000 |
| `fidelidade_pontos` | 131236 (67%) | 0.0000 |
| `estoque_minimo` | 131236 (67%) | 0.0000 · 5.0000 |
| `estoque_max` | 131236 (67%) | 0.0000 |
| `estoque_tara` | 131236 (67%) | 0.0000 |
| `comb_percentualgaspetroleo` | 131236 (67%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 131236 (67%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 131236 (67%) | 0.0000 |
| `comb_valorpartida` | 131236 (67%) | 0.0000 |
| `comb_percentualbiodiesel` | 131236 (67%) | 0.0000 |
| `med_precovendafpop` | 131236 (67%) | 0.0000 |
| `med_margemfpop` | 131236 (67%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 131236 (67%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 131236 (67%) | 0.0000 |
| `med_apresentacaofpop` | 131236 (67%) | 0.0000 |
| `trib_issaliqsaida` | 131236 (67%) | 0.0000 |
| `trib_icmsfcpaliq` | 131236 (67%) | 0.0000 |
| `trib_pisaliqsaida` | 131236 (67%) | 0.0000 |
| `trib_cofinsaliqsaida` | 131236 (67%) | 0.0000 |
| `referencia` | 47049 (24%) | '7340' · '28705' · '34738' |
| `tipo_med` | 29099 (15%) | 'POSITIVA' · 'NEGATIVA' · 'NEUTRA' |
| `descricao` | 27092 (14%) | 'BROM. IPRATROPIO' · 'RISPERIDONA' · 'NIFEDIPINA 10MG' |
| `portaria_med` | 27081 (14%) | '  ' · 'R. BRANCA: C1' · ' ' |
| `local` | 15394 (8%) | 'ANTIB' · '                    ' · '      ' |
| `med_classeterapeutica` | 4331 (2%) | 'CONTROLE ESPECIAL' · 'ANTIMICROBIANO' · ' ' |
| `tabela_med` | 5 (0%) | ' ' |
| `linha_med` | 5 (0%) | ' ' |
| `med_unidademedida` | 5 (0%) | ' ' |
| `med_usoprolongado` | 5 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 31.927 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31927 (100%) | 1 · 2 · 3 |
| `codigo` | 31927 (100%) | '00000000' · '02071400' · '02102000' |
| `ativo` | 31927 (100%) | '1' |
| `aliquota_estadual` | 31828 (100%) | 19.000 · 7.000 · 21.000 |
| `aliquota_nacional` | 31824 (100%) | 7.850 · 13.450 · 14.830 |
| `aliquota_internacional` | 31824 (100%) | 9.850 · 18.690 · 23.510 |
| `vigenciainicio` | 31644 (99%) | '2023-08-20' · '2024-09-20' |
| `vigenciafim` | 31644 (99%) | '2023-09-30' · '2024-10-31' |
| `chave` | 31644 (99%) | '87CDAB' · 'AB35A7' |
| `versao` | 31644 (99%) | '23.2.C' · '24.2.C' |
| `descricao` | 29912 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `aliquota_municipal` | 21370 (67%) | 0.0000 |
| `ex` | 1461 (5%) | '01' · '02' · '05' |

### `ajusteestoque` — 31.580 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31580 (100%) | 1 · 2 · 3 |
| `id_empresa` | 31580 (100%) | 1 |
| `id_localestoque` | 31580 (100%) | 1 |
| `id_produto` | 31580 (100%) | 100020 · 100025 · 100027 |
| `id_usuario` | 31580 (100%) | 1 |
| `estoque_desejado` | 31580 (100%) | 1.000 · 2.000 · 264.000 |
| `diferenca` | 31580 (100%) | 1.000 · 2.000 · 264.000 |
| `data_hora` | 31580 (100%) | '2023-10-31 15:35:22' · '2024-12-31 12:02:54' |
| `obs` | 31580 (100%) | 'MIGRACAO' |
| `status` | 31580 (100%) | 'AEC' |
| `estoque_antigo` | 16594 (53%) | 0.0000 |

_Sempre vazias:_ `id_lote`

### `estoque` — 31.580 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31580 (100%) | 1 · 2 · 3 |
| `id_empresa` | 31580 (100%) | 1 |
| `id_localestoque` | 31580 (100%) | 1 |
| `id_controle` | 31580 (100%) | 1 · 2 · 3 |
| `id_produto` | 31580 (100%) | 100020 · 100025 · 100027 |
| `quantidade` | 31580 (100%) | 1.000 · 2.000 · 264.000 |
| `data_hora` | 31580 (100%) | '2023-10-31 15:35:22' · '2024-12-31 12:02:54' |
| `operacao` | 31580 (100%) | 'E' |
| `tipo` | 31580 (100%) | 'AE' |
| `descricao_tipo` | 31580 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 31580 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 31.580 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31580 (100%) | 1 · 2 · 3 |
| `id_empresa` | 31580 (100%) | 1 |
| `id_produto` | 31580 (100%) | 100020 · 100025 · 100027 |
| `id_localestoque` | 31580 (100%) | 1 |
| `quantidade` | 31580 (100%) | 1.000 · 2.000 · 264.000 |
| `datahora_alteracao` | 31580 (100%) | '2023-10-31 15:35:23' · '2024-12-31 12:02:55' |

### `cest` — 3.536 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3536 (100%) | 1 · 2 · 3 |
| `cest` | 3536 (100%) | '0000000' · '0221580' · '0301100' |
| `ncm` | 3536 (100%) | '00000000' · '2202' · '210690' |
| `descricao` | 3509 (99%) | 'PADRAO' · 'Demais refrigerantes, exceto os classificados no CEST 03.01 · 'Bebidas hidroeletrolaticas (isotanicas) em embalagem com ca |

### `fabricante` — 587 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 587 (100%) | 1 · 2 · 3 |
| `nome` | 587 (100%) | 'PADRAO' · 'ABBOTT            ' · 'ABL-ANTIBIOTICOS       ' |
| `datahora_alteracao` | 587 (100%) | '2023-07-06 09:38:33' · '2023-10-31 12:47:30' · '2024-12-09 15:45:21' |
| `ativo` | 587 (100%) | '1' |

### `fornecedor` — 253 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 253 (100%) | 1 · 2 · 3 |
| `id_empresa` | 253 (100%) | 1 |
| `id_estado` | 253 (100%) | 14 · 8 · 19 |
| `id_cidade` | 253 (100%) | 184 · 181 · 3142 |
| `tipo` | 253 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 253 (100%) | 'SEL' · 'Outros' |
| `nome` | 253 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ABC FARMA' |
| `fone` | 253 (100%) | '(  )     -   ' · '(  )    -    ' · '(27)93182-1500' |
| `fax` | 253 (100%) | '(  )     -   ' · '(  )    -    ' · '(  )     -    ' |
| `ativo` | 253 (100%) | '1' |
| `razao_social` | 252 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MILLENIUM COMERCIAL LTDA' |
| `cnpj_cpf` | 252 (100%) | '00.000.000/0000-00' · '02.632.609/0001-09' · '01.107.455/0001-73' |
| `bairro` | 252 (100%) | 'SEM BAIRRO' · 'JDLIMOEIRO' · 'COBILANDIA' |
| `obs` | 247 (98%) | 'TEL-1: \nTEL-2: \nCEL: ' · 'TEL-1: 2731821500\nTEL-2: \nCEL: ' · 'TEL-1: 2733205550\nTEL-2: \nCEL: ' |
| `ie` | 242 (96%) | '081962398' · '081798431' · '081950950' |
| `endereco` | 242 (96%) | 'RUABASILIODAGAMA' · 'AV. PRIMEIRA' · 'RUADASHORTENCIA' |
| `cep` | 236 (93%) | '29164083' · '29111160' · '29126168' |
| `numero` | 219 (87%) | '56' · '1605' · '395' |
| `email_site` | 2 (1%) | 'sac@nazaria.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 203 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 203 (100%) | 1 · 2 · 3 |
| `descricao` | 203 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 203 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 203 (100%) | '2024-12-09 15:45:21' · '2024-12-31 11:11:19' · '2023-07-06 09:38:33' |
| `ativo` | 203 (100%) | '1' |
| `nome` | 63 (31%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 86 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 86 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 86 (100%) | '9' · '1' |
| `nome` | 86 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'JAISSON RAIMUNDO RODRIGUES CORREA' |
| `ativo` | 86 (100%) | '1' |
| `tipo` | 86 (100%) | 'F' · 'J' |
| `id_pais` | 86 (100%) | 34 |
| `id_estado` | 86 (100%) | 22 · 14 |
| `id_cidade` | 86 (100%) | 51 · 181 · 184 |
| `id_estado2` | 86 (100%) | 22 · 14 |
| `id_cidade2` | 86 (100%) | 51 · 181 · 184 |
| `id_empresa` | 86 (100%) | 1 |
| `data_cadastro` | 86 (100%) | '2019-09-25' · '2017-12-05' · '2018-01-01' |
| `pode_aprazo` | 86 (100%) | 'S' |
| `pode_cartacobranca` | 86 (100%) | 'S' |
| `tabela_preco` | 86 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 86 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 86 (100%) | '(  )    -    ' · '(  )     -    ' |
| `obs` | 80 (93%) | 'TEL-1: 91\nTEL-2: \nFAX: \nCEL: ' · 'TEL-1: 91\nTEL-2: \nFAX: \nCEL: 9248 1777' · 'TEL-1: 9181596179\nTEL-2: \nFAX: \nCEL: ' |
| `numero_cartao` | 80 (93%) | '5' · '8' · '24' |
| `avalista_cpf` | 78 (91%) | '   .   .   -  ' |
| `avalista_fone` | 78 (91%) | '(  )    -    ' |
| `datahora_alteracao` | 77 (90%) | '2023-07-06 09:38:33' · '2023-10-31 15:46:03' · '2023-10-31 15:42:06' |
| `numero` | 74 (86%) | '1' · 'sn' · '314' |
| `cpf_cnpj` | 70 (81%) | '00000000000' · '00309118263' · '36975860000600' |
| `limite_credito` | 70 (81%) | 0.0000 |
| `renda_emp` | 70 (81%) | 0.0000 |
| `renda_conj` | 70 (81%) | 0.0000 |
| `poupanca` | 70 (81%) | 0.0000 |
| `avalista_renda` | 70 (81%) | 0.0000 |
| `nascimento_adi` | 68 (79%) | '1991-01-21' · '1986-09-26' · '1899-12-30' |
| `razao_social` | 68 (79%) | 'COMUNIDADE CATOLICA NOVA ALI' · 'CONG. AGOST. MISSIO. DE ASSIST E EDUC' · 'CLIENTE FINAL' |
| `endereco` | 44 (51%) | 'ANNYKELLYRF@HOTMAIL.COM' · 'ROD.SOURE PESQUEIRO KM 01' · 'TRAVESSA 14 ENTRE 2 E 3 RUA' |
| `bairro` | 42 (49%) | 'CENTRO' · 'BOM FUTURO' · 'PACOVAL' |
| `cep` | 37 (43%) | '68870000' |
| `sexo_adi` | 17 (20%) | ' ' · 'Feminino' · 'Masculino' |
| `estcivil_adi` | 15 (17%) | ' ' |
| `rg` | 12 (14%) | '6318997' · '37' · '4164405' |
| `email_adi` | 10 (12%) | 'ccnamarajo@gmail.com' · 'zicomengoreis@gmail.com' · 'oneliafig@yahoo.com.br' |
| `ie` | 6 (7%) | 'ISENTO' |
| `referencia` | 3 (3%) | 'SETIMA RUA' · '.' |
| `orgao` | 2 (2%) | 'SSP               ' |
| `mae_adi` | 1 (1%) | 'NAZARE REIS FURTADO                               ' |
| `apelido_adi` | 1 (1%) | 'ANNY' |
| `conjuje` | 1 (1%) | 'MARIVALDO CALDAS DOS SANTOS                       ' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`
 _(+26)_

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

### `subcategoria` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `id_categoria` | 36 (100%) | 1 |
| `nome` | 36 (100%) | 'PADRAO' · 'ETICO                  ' · 'GENERICO                ' |
| `datahora_alteracao` | 36 (100%) | '2023-07-06 09:38:33' · '2023-10-31 12:38:38' · '2024-12-09 15:45:21' |
| `ativo` | 36 (100%) | 1 |

### `categoria` — 18 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 18 (100%) | 1 · 2 · 3 |
| `nome` | 18 (100%) | 'PADRAO' · 'MEDICAMENTO               ' · 'PERFUMARIA               ' |
| `pode_gourmet` | 18 (100%) | 'SIM' |
| `datahora_alteracao` | 18 (100%) | '2023-07-06 09:38:33' · '2023-10-31 12:35:57' · '2024-12-09 15:45:21' |
| `ativo` | 18 (100%) | 1 |
| `comissao` | 12 (67%) | 0.0000 |

### `grupotributacao` — 13 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 13 (100%) | 1 · 2 · 3 |
| `nome` | 13 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 13 (100%) | 'PA' |
| `id_estado` | 13 (100%) | 14 |
| `id_ncm` | 13 (100%) | 1 |
| `id_cst` | 13 (100%) | 14 · 13 · 15 |
| `id_cfop` | 13 (100%) | 289 |
| `id_cfop_bonificacao` | 13 (100%) | 414 |
| `id_cfop_devolucao` | 13 (100%) | 23 |
| `id_cfop_transferencia` | 13 (100%) | 311 |
| `ncm` | 13 (100%) | '00000000' |
| `pis_saida` | 13 (100%) | '07' |
| `cofins_saida` | 13 (100%) | '07' |
| `datahora_alteracao` | 13 (100%) | '2023-07-06 09:38:33' · '2023-10-31 15:37:03' · '2024-12-09 15:45:21' |
| `ativo` | 13 (100%) | '1' |
| `icms_saida_aliquota` | 12 (92%) | 19.000 · 0.0000 · 19.0000 |
| `genero` | 10 (77%) | '30' · '34' · '00' |
| `icms_observacao_fiscal` | 10 (77%) | 'CRIADO PADRAO DE MIGRACAO' · 'CRIADO DURANTE A MIGRACAO' |
| `ipi_cst` | 9 (69%) | '53' |
| `ipi_codigo_enquadramento` | 9 (69%) | '999' |
| `id_cest` | 8 (62%) | 1 |
| `icms_saida_aliquota_red_base_calc` | 8 (62%) | 0.0000 |
| `icms_fcp_aliquota` | 8 (62%) | 0.0000 |
| `icms_pode_desonerado` | 8 (62%) | 'NAO' |
| `pis_saida_aliquota` | 8 (62%) | 0.0000 |
| `cofins_saida_aliquota` | 8 (62%) | 0.0000 |
| `ipi_aliquota` | 8 (62%) | 0.0000 |
| `preco_cmv` | 8 (62%) | 0.0000 |
| `icms_difererimento_aliquota` | 6 (46%) | 0.0000 |
| `icms_desonerado_aliquota` | 6 (46%) | 0.0000 |
| `icms_efetivo_aliquota` | 6 (46%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 6 (46%) | 0.0000 |
| `icms_st_aliquota` | 6 (46%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 6 (46%) | 0.0000 |
| `icms_isencao_aliquota` | 6 (46%) | 0.0000 |
| `icms_iva` | 6 (46%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

