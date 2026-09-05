# Gabarito — Winshop

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `winshop` |
| Grupo / origem | dbf |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\WINSHOP` |
| Script de mapeamento | `1 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 17.218 |
| `ncm` | 10.458 |
| `ajusteestoque` | 9.025 |
| `estoquesaldo` | 9.025 |
| `estoque` | 9.025 |
| `cliente` | 5.247 |
| `cest` | 1.264 |
| `receber` | 582 |
| `fornecedor` | 536 |
| `pagar` | 101 |
| `unidade` | 39 |
| `categoria` | 39 |
| `grupotributacao` | 2 |
| **TOTAL** | **62.561** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 17.218 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17218 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 17218 (100%) | '212D' · '212M' · '212T' |
| `nome` | 17218 (100%) | 'ABRACADEIRA DESCARGA 2\'\'1/2/3\"' · 'ABRACADEIRA MANGUEIRA' · 'ABRACADEIRA TURBINA' |
| `id_grupotributacao` | 17218 (100%) | 2 |
| `id_categoria` | 17218 (100%) | 2 · 14 · 25 |
| `id_cfop` | 17218 (100%) | 289 |
| `id_cst` | 17218 (100%) | 1 |
| `id_ncm` | 17218 (100%) | 118 · 71 · 232 |
| `id_cest` | 17218 (100%) | 81 · 72 · 37 |
| `id_fabricante` | 17218 (100%) | 1 |
| `id_fornecedor` | 17218 (100%) | 171 · 11 · 261 |
| `id_unidade` | 17218 (100%) | 1 · 16 · 19 |
| `id_subcategoria` | 17218 (100%) | 1 |
| `id_empresa` | 17218 (100%) | 1 |
| `pode_desconto` | 17218 (100%) | 'S' |
| `pode_fracionado` | 17218 (100%) | 'N' · 'S' |
| `pode_balanca` | 17218 (100%) | 'N' · 'S' |
| `pode_lote` | 17218 (100%) | 'N' |
| `pode_comissao` | 17218 (100%) | 'S' |
| `pode_lerpeso` | 17218 (100%) | 'N' |
| `pode_atualizarncm` | 17218 (100%) | 'S' |
| `datahora_cadastro` | 17218 (100%) | '2010-02-01 15:34:28' · '2009-02-10 15:34:28' · '2010-08-28 15:34:28' |
| `datahora_alteracao` | 17218 (100%) | '2024-01-31 17:05:55' |
| `preco_venda` | 17218 (100%) | 400.000 · 2.000 · 50.000 |
| `qtd_embalagem` | 17218 (100%) | 1.000 |
| `tipo_produto` | 17218 (100%) | 'PRODUTO' |
| `ativo` | 17218 (100%) | '1' |
| `observacoes` | 17218 (100%) | '\nPRODUTO DE MIGRACAO: 2024-01-31 17:08:00' |
| `rms_med` | 17218 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 17218 (100%) | 'S' |
| `trib_pissaida` | 17218 (100%) | '07' |
| `trib_cofinssaida` | 17218 (100%) | '07' |
| `trib_genero` | 17218 (100%) | '84' · '73' · '87' |
| `preco_compra` | 17201 (100%) | 1.670 · 0.600 · 22.000 |
| `valor_compra` | 17201 (100%) | 1.670 · 0.600 · 22.000 |
| `preco_custo` | 17201 (100%) | 2.171 · 0.810 · 28.600 |
| `margem_lucro` | 17073 (99%) | 18324.690 · 146.910 · 74.830 |
| `estoque` | 9025 (52%) | 56.000 · 2.000 · 6.000 |
| `referencia` | 5064 (29%) | '3522050708' · 'TMG121431600' · 'TAR311541' |
| `desconto_max` | 530 (3%) | 50.000 · 80.000 · 10.000 |
| `trib_icmsaliqsaida` | 225 (1%) | 12.000 · 7.000 · 15.400 |
| `estoque_minimo` | 61 (0%) | 2.000 · 3.000 · 8.000 |
| `estoque_max` | 61 (0%) | 3.000 · 2.000 · 30.000 |
| `local` | 5 (0%) | ',' · '01 ANDAR' · '1 ANDAR' |
| `peso_bruto` | 2 (0%) | 0.300 · 1.000 |

_Sempre vazias:_ `codigo_barras`, `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`
 _(+37)_

### `ncm` — 10.458 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10458 (100%) | 1 · 2 · 3 |
| `codigo` | 10458 (100%) | '00000000' · '25049000' · '27101249' |
| `aliquota_estadual` | 10458 (100%) | 19.000 · 2.000 · 8.800 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `ativo` | 10458 (100%) | '1' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 13.810 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 10.730 · 15.450 |
| `descricao` | 10209 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '10' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 9.025 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9025 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9025 (100%) | 1 |
| `id_localestoque` | 9025 (100%) | 1 |
| `id_produto` | 9025 (100%) | 100001 · 100002 · 100003 |
| `id_usuario` | 9025 (100%) | 1 |
| `estoque_desejado` | 9025 (100%) | 56.000 · 2.000 · 6.000 |
| `diferenca` | 9025 (100%) | 56.000 · 2.000 · 6.000 |
| `data_hora` | 9025 (100%) | '2024-01-31 17:11:03' |
| `obs` | 9025 (100%) | 'MIGRACAO' |
| `status` | 9025 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 9.025 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9025 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9025 (100%) | 1 |
| `id_produto` | 9025 (100%) | 100001 · 100002 · 100003 |
| `id_localestoque` | 9025 (100%) | 1 |
| `quantidade` | 9025 (100%) | 56.000 · 2.000 · 6.000 |
| `datahora_alteracao` | 9025 (100%) | '2024-01-31 17:11:04' |

### `estoque` — 9.025 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9025 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9025 (100%) | 1 |
| `id_localestoque` | 9025 (100%) | 1 |
| `id_controle` | 9025 (100%) | 1 · 2 · 3 |
| `id_produto` | 9025 (100%) | 100001 · 100002 · 100003 |
| `quantidade` | 9025 (100%) | 56.000 · 2.000 · 6.000 |
| `data_hora` | 9025 (100%) | '2024-01-31 17:11:03' |
| `operacao` | 9025 (100%) | 'E' |
| `tipo` | 9025 (100%) | 'AE' |
| `descricao_tipo` | 9025 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 9025 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 5.247 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5247 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 5247 (100%) | '9' · '1' |
| `nome` | 5247 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'PETROLEO BRASILEIRO S.A-PETROBRAS' |
| `tipo` | 5247 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 5247 (100%) | 34 · 78 |
| `id_estado` | 5247 (100%) | 22 · 25 · 8 |
| `id_cidade` | 5247 (100%) | 51 · 1810 · 3120 |
| `id_estado2` | 5247 (100%) | 22 · 25 · 8 |
| `id_cidade2` | 5247 (100%) | 51 · 1810 · 3120 |
| `id_empresa` | 5247 (100%) | 1 |
| `data_cadastro` | 5247 (100%) | '2019-09-25' · '2024-01-31' · '2017-06-26' |
| `datahora_alteracao` | 5247 (100%) | '2024-01-11 16:18:27' · '2024-01-31 17:04:18' · '2024-01-31 17:17:04' |
| `pode_aprazo` | 5247 (100%) | 'S' |
| `pode_cartacobranca` | 5247 (100%) | 'S' |
| `tabela_preco` | 5247 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 5247 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 5247 (100%) | '(  )    -    ' |
| `numero` | 5246 (100%) | 'SN' · '2504' · 'S N' |
| `avalista_cpf` | 5245 (100%) | '   .   .   -  ' |
| `avalista_fone` | 5245 (100%) | '(  )    -    ' |
| `obs` | 5245 (100%) | 'TEL: 212-2614\nFAX: 3212-2622\nTEL-2: \nPARENTE: \nTEL-3: \ · 'TEL: 251-1379\nFAX: \nTEL-2: \nPARENTE: \nTEL-3: \nCONTATO: · 'TEL: 8153-0078\nFAX: \nTEL-2: \nPARENTE: \nTEL-3: \nCONTATO |
| `numero_cartao` | 5226 (100%) | '3' · '4' · '5' |
| `ativo` | 5223 (100%) | '1' |
| `cpf_cnpj` | 5207 (99%) | '00000000000' · '33000167057723' · '33000167099728' |
| `endereco` | 5034 (96%) | 'RUA-ACRE' · 'BR 101 KM 67,5' · 'AV. JOAO RIBEIRO' |
| `bairro` | 4504 (86%) | 'AMERICA' · 'BR' · 'SANTO ANTONIO' |
| `cep` | 3555 (68%) | '49080110' · '49000000' · '49500000' |
| `razao_social` | 3313 (63%) | 'PETROLEO BRASILEIRO S.A-PETROBRAS' · 'PETROLEO BRASILEIRO S/A./PETROBRAS' · 'MM SE DISTRIBUIDORA LTDA' |
| `limite_credito` | 3198 (61%) | 50000.000 |
| `ie` | 2421 (46%) | '27.050.998 4' · '80676685' · '27.090.853 6' |
| `email_adi` | 1630 (31%) | 'nfe@petronect.com.br' · 'eli.henrique@cencosud.com.br' · 'genivaldo@cimavel.com.br' |
| `rg` | 722 (14%) | '9207178' · '1238670' · '1438578' |
| `endereco2` | 677 (13%) | 'RUA HELIO CARDOSO N=135' · 'RUA FLORIANO PEIXOTO N= 643' · 'BR-235, KM-04,' |
| `bairro2` | 599 (11%) | 'SIQ. CAMPOS' · 'CENTRO' · 'SOBRADO' |
| `cep2` | 381 (7%) | '.   -' · '49040830' · '49055380' |
| `referencia` | 306 (6%) | '2107-2621-VALDOMIRO' · 'FAX-3254-4237' · '3178-1608-FAX\\\\' |
| `orgao` | 73 (1%) | 'SSP-SE' · 'SE' · 'SSP/SE' |
| `estcivil_adi` | 18 (0%) | ' ' · 'SOLTEIRO' · 'CASADO' |
| `pai_adi` | 12 (0%) | 'MANOEL ALVES DE SOUZA' · 'IVO FRANCISCO CARDOSO' · 'MANOEL GONCALO MOTA' |
| `mae_adi` | 12 (0%) | 'MARIA DAS GRACAS DE SOUZ' · 'MARIA JOSE RADMOS SANTOS' · 'MARIA FERREIRA DE ANDRAD' |
| `conjuje` | 5 (0%) | 'IVONE CONTI MELLO' · 'EDILEUZA LIMA DE MELO ARAUJO' · 'LUCIMAR' |
| `sexo_adi` | 4 (0%) | ' ' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `numero2`, `referencia2`, `id_clientecanal`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`
 _(+28)_

### `cest` — 1.264 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1264 (100%) | 1 · 2 · 3 |
| `cest` | 1264 (100%) | '0000000' · '0017500' · '0019990' |
| `ncm` | 1264 (100%) | '00000000' · '39263000' · '40103' |
| `descricao` | 1232 (97%) | 'PADRAO' · 'Frisos, decalques, molduras e acabamentos' · 'Correias de transmissao de borracha vulcanizada, de mataria |

### `receber` — 582 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 582 (100%) | 1 · 2 · 3 |
| `id_empresa` | 582 (100%) | 1 |
| `id_cliente` | 582 (100%) | 1291 · 387 · 986 |
| `id_usuario` | 582 (100%) | 1 |
| `id_cobrador` | 582 (100%) | 1 |
| `id_vendedor` | 582 (100%) | 1 |
| `id_operador` | 582 (100%) | 1 |
| `id_pagamento` | 582 (100%) | 6 |
| `id_planocontas` | 582 (100%) | 28 |
| `id_contamovimento` | 582 (100%) | 1 |
| `tipo` | 582 (100%) | 'FD' |
| `status` | 582 (100%) | 'CA' |
| `documento` | 582 (100%) | '000254-2' · '2003040988-1' · '11874' |
| `lancamento` | 582 (100%) | '2004-02-09' · '2004-03-20' · '2004-04-16' |
| `emissao` | 582 (100%) | '2004-02-09 16:55:08' · '2004-03-20 16:55:08' · '2004-04-16 16:55:08' |
| `vencimento` | 582 (100%) | '2004-02-09' · '2004-04-19' · '2004-04-15' |
| `parcela` | 582 (100%) | '1/1' |
| `valor_original` | 582 (100%) | 700.000 · 212.000 · 180.000 |
| `historico` | 582 (100%) | 'MIGRACAO: 2024-01-31' |
| `obs` | 582 (100%) | 'VENDA: 0\nNOTA FISCAL: \nOBS: ' · 'VENDA: 988\nNOTA FISCAL: \nOBS: ' · 'VENDA: 2283\nNOTA FISCAL: \nOBS: ' |

_Sempre vazias:_ `id_convenio`, `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `fornecedor` — 536 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 536 (100%) | 1 · 2 · 3 |
| `id_empresa` | 536 (100%) | 1 |
| `id_estado` | 536 (100%) | 14 · 24 · 25 |
| `id_cidade` | 536 (100%) | 184 · 3541 · 3896 |
| `tipo` | 536 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 536 (100%) | 'SEL' · 'Outros' |
| `nome` | 536 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'HDS MECPAR INDUSTRIA E COMERCIO LTDA' |
| `fone` | 536 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 536 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 536 (100%) | '1' |
| `obs` | 534 (100%) | 'TEL: 16-3383-3500\nFAX: \nCONTATO: \nREPRES: \nTEL REPES: ' · 'TEL: 11-3864-1099\nFAX: \nCONTATO: \nREPRES: \nTEL REPES: ' · 'TEL: 19-3675-6000\nFAX: 19-3225-5699\nCONTATO: 0800-7022814 |
| `cnpj_cpf` | 528 (99%) | '00.000.000/0000-00' · '04.774.509/0001-42' · '42.580.092/0009-23' |
| `razao_social` | 527 (98%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'HDS MECPAR INDUSTRIA E COMERCIO LTDA' |
| `endereco` | 526 (98%) | 'VIA NARCISO BALDAN 105' · 'RUA PADRE CHICO N=688' · 'RUA-ANTONIO LUCHIARI 1001' |
| `cep` | 507 (95%) | '15990415' · '05008010' · '13054700' |
| `ie` | 505 (94%) | '441.098.834.110' · '100580930110' · '244.228.940.113' |
| `bairro` | 504 (94%) | 'SEM BAIRRO' · 'VILA SANTA CRUZ' · 'POMPEIA' |
| `email_site` | 65 (12%) | 'mmm.mecpar.com' · 'sac@rochester.com.br' · 'www.imce.com.br' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `pagar` — 101 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 101 (100%) | 1 · 2 · 3 |
| `id_usuario` | 101 (100%) | 1 |
| `id_empresa` | 101 (100%) | 1 |
| `id_pagamento` | 101 (100%) | 46 |
| `id_planocontas` | 101 (100%) | 108 |
| `id_fornecedor` | 101 (100%) | 220 · 4 · 78 |
| `id_contamovimento` | 101 (100%) | 1 |
| `tipo` | 101 (100%) | 'FP' |
| `status` | 101 (100%) | 'CA' |
| `documento` | 101 (100%) | '0137-1/1' · '125069-1/4' · '116976-1/2' |
| `lancamento` | 101 (100%) | '2008-06-17' · '2013-03-01' · '2013-09-26' |
| `emissao` | 101 (100%) | '2008-06-17 17:03:24' · '2013-03-01 17:03:24' · '2013-09-26 17:03:24' |
| `vencimento` | 101 (100%) | '2088-06-09' · '3013-03-12' · '3013-09-30' |
| `parcela` | 101 (100%) | '1/1' |
| `valor_original` | 101 (100%) | 2442.910 · 539.760 · 448.530 |
| `valor` | 101 (100%) | 2442.910 · 539.760 · 448.530 |
| `historico` | 101 (100%) | 'MIGRACAO: 2024-01-31' |
| `valor_arec` | 101 (100%) | 2442.910 · 539.760 · 448.530 |
| `obs` | 101 (100%) | 'TEXTO: \nCHEQUE: \nNOTA FISCAL: \nOBS: ' · 'TEXTO: CARTEIRA\nCHEQUE: 125069\nNOTA FISCAL: \nOBS: ' · 'TEXTO: CARTEIRA\nCHEQUE: 116976\nNOTA FISCAL: \nOBS: ' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `descricao` | 39 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 39 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 39 (100%) | '2024-01-11 16:18:27' · '2024-01-31 14:39:32' |
| `ativo` | 39 (100%) | '1' |
| `nome` | 21 (54%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 39 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 39 (100%) | 1 · 2 · 3 |
| `nome` | 39 (100%) | 'PADRAO' · 'ABRACADEIRAS' · 'ACESSORIOS' |
| `pode_gourmet` | 39 (100%) | 'SIM' |
| `datahora_alteracao` | 39 (100%) | '2024-01-11 16:18:27' · '2024-01-31 14:52:55' |
| `ativo` | 39 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `nome` | 2 (100%) | 'GRUPO PADRAO' · '\|  CST 00  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGEM |
| `uf` | 2 (100%) | 'PA' · 'SE' |
| `id_estado` | 2 (100%) | 14 · 25 |
| `id_ncm` | 2 (100%) | 1 |
| `id_cst` | 2 (100%) | 14 · 1 |
| `id_cfop` | 2 (100%) | 289 |
| `id_cfop_bonificacao` | 2 (100%) | 414 |
| `id_cfop_devolucao` | 2 (100%) | 23 |
| `id_cfop_transferencia` | 2 (100%) | 311 |
| `ncm` | 2 (100%) | '00000000' |
| `pis_saida` | 2 (100%) | '07' |
| `cofins_saida` | 2 (100%) | '07' |
| `datahora_alteracao` | 2 (100%) | '2024-01-11 16:18:27' · '2024-01-31 17:12:34' |
| `ativo` | 2 (100%) | '1' |
| `ipi_cst` | 1 (50%) | '53' |
| `ipi_codigo_enquadramento` | 1 (50%) | '999' |
| `genero` | 1 (50%) | '84' |
| `icms_observacao_fiscal` | 1 (50%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

