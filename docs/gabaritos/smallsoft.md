# Gabarito — Smallsoft

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `smallsoft` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SMALLSOFT` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 24.166 |
| `ajusteestoque` | 19.144 |
| `estoquesaldo` | 19.144 |
| `estoque` | 19.144 |
| `ncm` | 10.638 |
| `cest` | 1.135 |
| `fornecedor` | 713 |
| `cliente` | 713 |
| `unidade` | 161 |
| `cst` | 23 |
| `categoria` | 8 |
| `grupotributacao` | 5 |
| `subcategoria` | 1 |
| `fabricante` | 1 |
| **TOTAL** | **94.996** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 24.166 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 24166 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 24166 (100%) | '00001' · '00002' · '00003' |
| `nome` | 24166 (100%) | 'ARROZ PERUCHE 1 KILO' · 'ARROZ FAZENDA 1 KILO-' · 'ARROZ SAFRA 1 KILO' |
| `id_grupotributacao` | 24166 (100%) | 3 · 2 · 4 |
| `id_categoria` | 24166 (100%) | 1 · 6 · 3 |
| `id_cfop` | 24166 (100%) | 289 |
| `id_cst` | 24166 (100%) | 15 · 14 · 16 |
| `id_ncm` | 24166 (100%) | 72 · 74 · 821 |
| `id_cest` | 24166 (100%) | 1 · 241 · 46 |
| `id_fabricante` | 24166 (100%) | 1 |
| `id_fornecedor` | 24166 (100%) | 40 · 133 · 710 |
| `id_unidade` | 24166 (100%) | 1 · 160 · 4 |
| `id_subcategoria` | 24166 (100%) | 1 |
| `id_empresa` | 24166 (100%) | 1 |
| `pode_desconto` | 24166 (100%) | 'S' |
| `pode_fracionado` | 24166 (100%) | 'N' · 'S' |
| `pode_balanca` | 24166 (100%) | 'N' · 'S' |
| `pode_lote` | 24166 (100%) | 'N' |
| `pode_comissao` | 24166 (100%) | 'S' |
| `pode_lerpeso` | 24166 (100%) | 'N' |
| `pode_atualizarncm` | 24166 (100%) | 'S' |
| `datahora_cadastro` | 24166 (100%) | '2024-09-10 14:54:01' |
| `datahora_alteracao` | 24166 (100%) | '2024-09-10 14:54:05' · '2024-09-10 15:04:34' |
| `preco_compra` | 24166 (100%) | 1.2800 · 2.0080 · 135.5190 |
| `valor_compra` | 24166 (100%) | 1.2800 · 2.0077 · 135.5191 |
| `preco_custo` | 24166 (100%) | 1.2800 · 2.0080 · 135.5190 |
| `custo_medio` | 24166 (100%) | 1.2500 · 2.0667 · 160.0000 |
| `preco_venda` | 24166 (100%) | 1.5600 · 2.5800 · 200.0000 |
| `margem_ideal` | 24166 (100%) | 0.0000 |
| `margem_lucro` | 24166 (100%) | 21.8800 · 28.4900 · 47.5800 |
| `desconto_max` | 24166 (100%) | 0.0000 |
| `preco_venda2` | 24166 (100%) | 0.0000 · 31.2430 · 13.7650 |
| `margem_lucro2` | 24166 (100%) | 0.0000 · 87.1300 · 54.0400 |
| `qtd_minimapv2` | 24166 (100%) | 0.0000 |
| `desconto_max2` | 24166 (100%) | 0.0000 |
| `preco_venda3` | 24166 (100%) | 0.0000 |
| `margem_lucro3` | 24166 (100%) | 0.0000 |
| `qtd_minimapv3` | 24166 (100%) | 0.0000 |
| `desconto_max3` | 24166 (100%) | 0.0000 |
| `preco_venda4` | 24166 (100%) | 0.0000 |
| `margem_lucro4` | 24166 (100%) | 0.0000 |
| `qtd_minimapv4` | 24166 (100%) | 0.0000 |
| `desconto_max4` | 24166 (100%) | 0.0000 |
| `preco_antigo` | 24166 (100%) | 0.0000 |
| `valor_frete` | 24166 (100%) | 0.0000 |
| `ipi` | 24166 (100%) | 0.0000 |
| `preco_promocao` | 24166 (100%) | 0.0000 |
| `comissao` | 24166 (100%) | 0.0000 |
| `comissao_valor` | 24166 (100%) | 0.0000 |
| `fidelidade_pontos` | 24166 (100%) | 0.0000 |
| `estoque` | 24166 (100%) | 0.0000 · 807.0000 · 14.0000 |
| `estoque_minimo` | 24166 (100%) | 0.0000 · 5.0000 · 24.0000 |
| `estoque_max` | 24166 (100%) | 0.0000 |
| `estoque_tara` | 24166 (100%) | 0.0000 |
| `qtd_embalagem` | 24166 (100%) | 1.0000 |
| `peso_bruto` | 24166 (100%) | 0.0000 |
| `peso_liquido` | 24166 (100%) | 0.0000 |
| `tipo_produto` | 24166 (100%) | 'PRODUTO' |
| `ativo` | 24166 (100%) | '1' |
| `observacoes` | 24166 (100%) | '\nPRODUTO DE MIGRACAO: 2024-09-10 14:57:23' |
| `rms_med` | 24166 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 24166 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 24166 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 24166 (100%) | 0.0000 |
| `comb_valorpartida` | 24166 (100%) | 0.0000 |
| `med_podeatualizar` | 24166 (100%) | 'S' |
| `med_precovendafpop` | 24166 (100%) | 0.0000 |
| `med_margemfpop` | 24166 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 24166 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 24166 (100%) | 0.0000 |
| `med_apresentacaofpop` | 24166 (100%) | 0.0000 |
| `trib_issaliqsaida` | 24166 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 24166 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 24166 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 24166 (100%) | 0.0000 |
| `trib_ipisaida` | 24166 (100%) | '53' |
| `trib_ipialiqsaida` | 24166 (100%) | 0.0000 |
| `trib_pissaida` | 24166 (100%) | '07' |
| `trib_pisaliqsaida` | 24166 (100%) | 0.0000 |
| `trib_cofinssaida` | 24166 (100%) | '07' |
| `trib_cofinsaliqsaida` | 24166 (100%) | 0.0000 |
| `trib_genero` | 24166 (100%) | '10' · '73' · '85' |
| `codigo_barras` | 15077 (62%) | '7896446511117' · '7896389600107' · '7898213390031' |
| `referencia` | 1590 (7%) | '00016318' · '61' · '6908795130312' |
| `local` | 1 (0%) | '00' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 19.144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 19144 (100%) | 1 · 2 · 3 |
| `id_empresa` | 19144 (100%) | 1 |
| `id_localestoque` | 19144 (100%) | 1 |
| `id_produto` | 19144 (100%) | 100002 · 100005 · 100006 |
| `id_usuario` | 19144 (100%) | 1 |
| `estoque_desejado` | 19144 (100%) | 807.0000 · 14.0000 · 8.0000 |
| `estoque_antigo` | 19144 (100%) | 0.0000 |
| `diferenca` | 19144 (100%) | 807.0000 · 14.0000 · 8.0000 |
| `data_hora` | 19144 (100%) | '2024-09-10 14:58:30' |
| `obs` | 19144 (100%) | 'MIGRACAO' |
| `status` | 19144 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 19.144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 19144 (100%) | 1 · 2 · 3 |
| `id_empresa` | 19144 (100%) | 1 |
| `id_produto` | 19144 (100%) | 100002 · 100005 · 100006 |
| `id_localestoque` | 19144 (100%) | 1 |
| `quantidade` | 19144 (100%) | 807.0000 · 14.0000 · 8.0000 |
| `datahora_alteracao` | 19144 (100%) | '2024-09-10 14:58:31' |

### `estoque` — 19.144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 19144 (100%) | 1 · 2 · 3 |
| `id_empresa` | 19144 (100%) | 1 |
| `id_localestoque` | 19144 (100%) | 1 |
| `id_controle` | 19144 (100%) | 1 · 2 · 3 |
| `id_produto` | 19144 (100%) | 100002 · 100005 · 100006 |
| `quantidade` | 19144 (100%) | 807.0000 · 14.0000 · 8.0000 |
| `data_hora` | 19144 (100%) | '2024-09-10 14:58:30' |
| `operacao` | 19144 (100%) | 'E' |
| `tipo` | 19144 (100%) | 'AE' |
| `descricao_tipo` | 19144 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 19144 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `ncm` — 10.638 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10638 (100%) | 1 · 2 · 3 |
| `codigo` | 10638 (100%) | '00000000' · '00402910' · '01801190' |
| `aliquota_nacional` | 10638 (100%) | 4.2000 · 0.0000 · 13.4500 |
| `aliquota_internacional` | 10638 (100%) | 6.2000 · 0.0000 · 18.0500 |
| `aliquota_estadual` | 10638 (100%) | 0.0000 · 19.0000 · 12.0000 |
| `aliquota_municipal` | 10638 (100%) | 0.0000 |
| `ativo` | 10638 (100%) | '1' |
| `vigenciainicio` | 10458 (98%) | '2024-05-20' |
| `vigenciafim` | 10458 (98%) | '2024-06-30' |
| `chave` | 10458 (98%) | '691A69' |
| `versao` | 10458 (98%) | '24.1.E' |
| `descricao` | 9417 (89%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `cest` — 1.135 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1135 (100%) | 1 · 2 · 3 |
| `cest` | 1135 (100%) | '0000000' · '0101300' · '0103700' |
| `ncm` | 1135 (100%) | '00000000' · '65061000' · '84212300' |
| `descricao` | 1125 (99%) | 'PADRAO' · 'Capacetes e artefatos de uso semelhante, de proteaao, para  · 'Aparelhos para filtrar aleos minerais nos motores de igniaa |

### `fornecedor` — 713 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 713 (100%) | 1 · 2 · 3 |
| `id_empresa` | 713 (100%) | 1 |
| `id_estado` | 713 (100%) | 14 · 26 · 5 |
| `id_cidade` | 713 (100%) | 184 · 4416 · 2163 |
| `tipo` | 713 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 713 (100%) | 'SEL' · 'Outros' |
| `nome` | 713 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'SMALLSOFT TECNOLOGIA LTDA' |
| `fone` | 713 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 713 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 713 (100%) | '1' |
| `obs` | 711 (100%) | 'FONE: (0xx49)34444244\nFAX: (0xx49)34444244\nCELULAR: \nCON · 'FONE: \nFAX: \nCELULAR: \nCONTATO :' · 'FONE: (0xx77) 32014040\nFAX: \nCELULAR: \nCONTATO :' |
| `cep` | 670 (94%) | '89700000' · '45020107' · '4206000' |
| `endereco` | 665 (93%) | 'RUA DR MARURI, 990 - CENTRO' · 'AV BARTOLOMEU DE GUSMAO 472 - CENTRO' · 'AV LANDULFO CARIBE 413 - JEQUIEZINHO' |
| `cnpj_cpf` | 655 (92%) | '00.000.000/0000-00' · '17.359.233/0004-20' · '00.080.800/0001-60' |
| `razao_social` | 330 (46%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'TECIDO E A. MIGUEL BARTOMEU SA' |
| `ie` | 135 (19%) | '08066634000196' · '07805170/000192' · '7' |
| `bairro` | 2 (0%) | 'SEM BAIRRO' |
| `email_site` | 2 (0%) | 'smallsoft@smallsoft.com.br' · 'daniel.santiago.silva@hotmail.com' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `cliente` — 713 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 713 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 713 (100%) | '9' · '1' |
| `nome` | 713 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'SMALLSOFT TECNOLOGIA LTDA' |
| `numero` | 713 (100%) | 'SN' |
| `limite_credito` | 713 (100%) | 0.0000 |
| `ativo` | 713 (100%) | '1' |
| `tipo` | 713 (100%) | 'F' · 'J' |
| `id_pais` | 713 (100%) | 34 |
| `id_estado` | 713 (100%) | 22 · 26 · 5 |
| `id_cidade` | 713 (100%) | 51 · 4416 · 2163 |
| `id_estado2` | 713 (100%) | 22 · 26 · 5 |
| `id_cidade2` | 713 (100%) | 51 · 4416 · 2163 |
| `id_empresa` | 713 (100%) | 1 |
| `renda_emp` | 713 (100%) | 0.0000 |
| `renda_conj` | 713 (100%) | 0.0000 |
| `data_cadastro` | 713 (100%) | '2019-09-25' · '2024-09-10' · '2010-01-04' |
| `datahora_alteracao` | 713 (100%) | '2024-06-26 15:30:26' · '2024-09-10 14:53:50' · '2024-09-10 15:03:15' |
| `poupanca` | 713 (100%) | 0.0000 |
| `pode_aprazo` | 713 (100%) | 'S' |
| `pode_cartacobranca` | 713 (100%) | 'S' |
| `tabela_preco` | 713 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 713 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 713 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 713 (100%) | 0.0000 |
| `obs` | 711 (100%) | 'FONE: (0xx49)34444244\nFAX: (0xx49)34444244\nCELULAR: \nCON · 'FONE: \nFAX: \nCELULAR: \nCONTATO :' · 'FONE: (0xx77) 32014040\nFAX: \nCELULAR: \nCONTATO :' |
| `numero_cartao` | 711 (100%) | '0000000001' · '0000000002' · '0000000003' |
| `avalista_cpf` | 710 (100%) | '   .   .   -  ' |
| `avalista_fone` | 710 (100%) | '(  )    -    ' |
| `endereco` | 699 (98%) | 'RUA DR MARURI, 990' · 'AV BARTOLOMEU DE GUSMAO 472' · 'AV LANDULFO CARIBE 413' |
| `cep` | 670 (94%) | '89700000' · '45020107' · '4206000' |
| `referencia` | 668 (94%) | 'CENTRO' · 'JEQUIEZINHO' · 'DISTRIDO DE JOAO AMARO' |
| `cpf_cnpj` | 655 (92%) | '00000000000' · '17359233000420' · '00080800000160' |
| `razao_social` | 328 (46%) | 'TECIDO E A. MIGUEL BARTOMEU SA' · 'SOLDISBEL DIS TRIBUIDORA LTDA' · 'CERAMICA TURICAL' |
| `ie` | 117 (16%) | '059235132' · '0010040690008' · '115490677' |
| `apelido_adi` | 54 (8%) | 'Alfredo' · 'VENDEDOR' · 'CASTRO' |
| `rg` | 11 (2%) | '55516173515' · '5.168.343 12' · '010' |
| `sexo_adi` | 5 (1%) | ' ' |
| `estcivil_adi` | 5 (1%) | ' ' |
| `email_adi` | 2 (0%) | 'smallsoft@smallsoft.com.br' · 'daniel.santiago.silva@hotmail.com' |

_Sempre vazias:_ `im`, `isuf`, `bairro`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `unidade` — 161 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 161 (100%) | 1 · 2 · 3 |
| `descricao` | 161 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 161 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 161 (100%) | '2024-06-26 15:30:26' · '2024-09-10 14:51:27' |
| `ativo` | 161 (100%) | '1' |
| `nome` | 21 (13%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `categoria` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `nome` | 8 (100%) | 'PADRAO' · 'BEBIDAS' · 'CALÃADOS' |
| `comissao` | 8 (100%) | 0.0000 |
| `pode_gourmet` | 8 (100%) | 'SIM' |
| `datahora_alteracao` | 8 (100%) | '2024-06-26 15:30:26' · '2024-09-10 14:51:17' |
| `ativo` | 8 (100%) | 1 |

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 5 (100%) | 'PA' · 'BA' |
| `id_estado` | 5 (100%) | 14 · 5 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cest` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 15 · 16 |
| `id_cfop` | 5 (100%) | 289 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `icms_saida_aliquota` | 5 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 5 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 5 (100%) | 0.0000 |
| `pis_saida` | 5 (100%) | '07' |
| `pis_saida_aliquota` | 5 (100%) | 0.0000 |
| `cofins_saida` | 5 (100%) | '07' |
| `cofins_saida_aliquota` | 5 (100%) | 0.0000 |
| `ipi_cst` | 5 (100%) | '53' |
| `ipi_aliquota` | 5 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 5 (100%) | '999' |
| `preco_cmv` | 5 (100%) | 0.0000 |
| `datahora_alteracao` | 5 (100%) | '2024-06-26 15:30:26' · '2024-09-10 14:59:04' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '00' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 4 (80%) | 0.0000 |
| `icms_pode_desonerado` | 4 (80%) | 'NAO' |
| `icms_desonerado_aliquota` | 4 (80%) | 0.0000 |
| `icms_efetivo_aliquota` | 4 (80%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 4 (80%) | 0.0000 |
| `icms_st_aliquota` | 4 (80%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 4 (80%) | 0.0000 |
| `icms_isencao_aliquota` | 4 (80%) | 0.0000 |
| `icms_iva` | 4 (80%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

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

