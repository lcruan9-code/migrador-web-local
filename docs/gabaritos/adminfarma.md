# Gabarito — Admin Farma

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `adminfarma` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ADMIN FARMA` |
| Script de mapeamento | `2 - SCRIPT .txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 14.290 |
| `ncm` | 10.578 |
| `ajusteestoque` | 2.803 |
| `estoquesaldo` | 2.803 |
| `estoque` | 2.803 |
| `cliente` | 1.649 |
| `cest` | 1.250 |
| `receber` | 988 |
| `fabricante` | 790 |
| `fornecedor` | 218 |
| `pagar` | 200 |
| `unidade` | 36 |
| `cst` | 23 |
| `grupotributacao` | 3 |
| `categoria` | 1 |
| `subcategoria` | 1 |
| **TOTAL** | **38.436** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 14.290 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14290 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 14290 (100%) | '10005' · '10011' · '10013' |
| `nome` | 14290 (100%) | 'AMOXIL 250 MG LIQUIDO' · 'AEROLIN XAROPE 120 ML' · 'ACTIFEDRIN LIQUIDO 100 ML' |
| `id_grupotributacao` | 14290 (100%) | 3 · 2 |
| `id_categoria` | 14290 (100%) | 1 |
| `id_cfop` | 14290 (100%) | 355 · 289 |
| `id_cst` | 14290 (100%) | 22 · 15 |
| `id_ncm` | 14290 (100%) | 1 · 228 · 260 |
| `id_cest` | 14290 (100%) | 1 |
| `id_fabricante` | 14290 (100%) | 89 · 301 · 769 |
| `id_fornecedor` | 14290 (100%) | 1 · 40 · 4 |
| `id_unidade` | 14290 (100%) | 1 |
| `id_subcategoria` | 14290 (100%) | 1 |
| `id_empresa` | 14290 (100%) | 1 |
| `pode_desconto` | 14290 (100%) | 'S' |
| `pode_fracionado` | 14290 (100%) | 'N' · 'S' |
| `pode_balanca` | 14290 (100%) | 'N' · 'S' |
| `pode_lote` | 14290 (100%) | 'N' |
| `pode_comissao` | 14290 (100%) | 'S' |
| `pode_lerpeso` | 14290 (100%) | 'N' |
| `pode_atualizarncm` | 14290 (100%) | 'S' |
| `datahora_cadastro` | 14290 (100%) | '2025-09-02 17:14:41' |
| `datahora_alteracao` | 14290 (100%) | '2025-09-02 17:14:45' · '2025-09-02 17:22:48' · '2025-09-02 17:22:05' |
| `preco_compra` | 14290 (100%) | 42.9500 · 11.2800 · 8.9400 |
| `valor_compra` | 14290 (100%) | 42.9500 · 11.2800 · 8.9400 |
| `preco_custo` | 14290 (100%) | 42.9500 · 11.2800 · 8.9400 |
| `custo_medio` | 14290 (100%) | 0.0000 |
| `preco_venda` | 14290 (100%) | 59.3800 · 15.5900 · 11.9100 |
| `margem_ideal` | 14290 (100%) | 0.0000 |
| `margem_lucro` | 14290 (100%) | 38.2500 · 38.2100 · 33.2200 |
| `desconto_max` | 14290 (100%) | 0.0000 |
| `preco_venda2` | 14290 (100%) | 0.0000 |
| `margem_lucro2` | 14290 (100%) | 0.0000 |
| `qtd_minimapv2` | 14290 (100%) | 0.0000 |
| `desconto_max2` | 14290 (100%) | 0.0000 |
| `preco_venda3` | 14290 (100%) | 0.0000 |
| `margem_lucro3` | 14290 (100%) | 0.0000 |
| `qtd_minimapv3` | 14290 (100%) | 0.0000 |
| `desconto_max3` | 14290 (100%) | 0.0000 |
| `preco_venda4` | 14290 (100%) | 0.0000 |
| `margem_lucro4` | 14290 (100%) | 0.0000 |
| `qtd_minimapv4` | 14290 (100%) | 0.0000 |
| `desconto_max4` | 14290 (100%) | 0.0000 |
| `preco_antigo` | 14290 (100%) | 0.0000 |
| `valor_frete` | 14290 (100%) | 0.0000 |
| `ipi` | 14290 (100%) | 0.0000 |
| `preco_promocao` | 14290 (100%) | 0.0000 |
| `comissao` | 14290 (100%) | 0.0000 |
| `comissao_valor` | 14290 (100%) | 0.0000 |
| `fidelidade_pontos` | 14290 (100%) | 0.0000 |
| `estoque` | 14290 (100%) | 0.0000 · 1.0000 · 2.0000 |
| `estoque_minimo` | 14290 (100%) | 0.0000 |
| `estoque_max` | 14290 (100%) | 0.0000 |
| `estoque_tara` | 14290 (100%) | 0.0000 |
| `qtd_embalagem` | 14290 (100%) | 1.0000 |
| `peso_bruto` | 14290 (100%) | 0.0000 |
| `peso_liquido` | 14290 (100%) | 0.0000 |
| `tipo_produto` | 14290 (100%) | 'PRODUTO' |
| `ativo` | 14290 (100%) | '1' |
| `observacoes` | 14290 (100%) | '\nPRODUTO DE MIGRACAO: 2025-09-02 17:17:43' |
| `rms_med` | 14290 (100%) | ' .    .    .   - ' · '1.0100.0008.035-1' · '1.0390.0205.003--' |
| `comb_percentualgaspetroleo` | 14290 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 14290 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 14290 (100%) | 0.0000 |
| `comb_valorpartida` | 14290 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 14290 (100%) | 0.0000 |
| `med_podeatualizar` | 14290 (100%) | 'S' |
| `med_precovendafpop` | 14290 (100%) | 0.0000 |
| `med_margemfpop` | 14290 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 14290 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 14290 (100%) | 0.0000 |
| `med_apresentacaofpop` | 14290 (100%) | 0.0000 |
| `trib_issaliqsaida` | 14290 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 14290 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 14290 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 14290 (100%) | 0.0000 |
| `trib_ipisaida` | 14290 (100%) | '53' |
| `trib_ipialiqsaida` | 14290 (100%) | 0.0000 |
| `trib_pissaida` | 14290 (100%) | '07' |
| `trib_pisaliqsaida` | 14290 (100%) | 0.0000 |
| `trib_cofinssaida` | 14290 (100%) | '07' |
| `trib_cofinsaliqsaida` | 14290 (100%) | 0.0000 |
| `trib_genero` | 14290 (100%) | '00' · '30' · '15' |
| `codigo_barras` | 13457 (94%) | '7896015556983' · '7896269900075' · '7898040320799' |
| `referencia` | 164 (1%) | '0000000018413' · '7890000051006' · '0000000021596' |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ncm` — 10.578 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10578 (100%) | 1 · 2 · 3 |
| `codigo` | 10578 (100%) | '00000000' · ' 3304999' · '01279300' |
| `aliquota_nacional` | 10578 (100%) | 13.4500 · 0.0000 · 13.8800 |
| `aliquota_internacional` | 10578 (100%) | 15.4500 · 0.0000 · 30.9200 |
| `aliquota_estadual` | 10578 (100%) | 18.0000 · 0.0000 · 7.0000 |
| `aliquota_municipal` | 10578 (100%) | 0.0000 |
| `ativo` | 10578 (100%) | '1' |
| `vigenciainicio` | 10509 (99%) | '2025-05-20' |
| `vigenciafim` | 10509 (99%) | '2025-06-30' |
| `chave` | 10509 (99%) | '6A0A76' |
| `versao` | 10509 (99%) | '25.1.F' |
| `descricao` | 10184 (96%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 483 (5%) | '01' · '02' · '05' |

### `ajusteestoque` — 2.803 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2803 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2803 (100%) | 1 |
| `id_localestoque` | 2803 (100%) | 1 |
| `id_produto` | 2803 (100%) | 100015 · 100016 · 100019 |
| `id_usuario` | 2803 (100%) | 1 |
| `estoque_desejado` | 2803 (100%) | 1.0000 · 2.0000 · 4.0000 |
| `estoque_antigo` | 2803 (100%) | 0.0000 |
| `diferenca` | 2803 (100%) | 1.0000 · 2.0000 · 4.0000 |
| `data_hora` | 2803 (100%) | '2025-09-02 17:17:51' |
| `obs` | 2803 (100%) | 'MIGRACAO' |
| `status` | 2803 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 2.803 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2803 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2803 (100%) | 1 |
| `id_produto` | 2803 (100%) | 100015 · 100016 · 100019 |
| `id_localestoque` | 2803 (100%) | 1 |
| `quantidade` | 2803 (100%) | 1.0000 · 2.0000 · 4.0000 |
| `datahora_alteracao` | 2803 (100%) | '2025-09-02 17:17:51' |

### `estoque` — 2.803 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2803 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2803 (100%) | 1 |
| `id_localestoque` | 2803 (100%) | 1 |
| `id_controle` | 2803 (100%) | 1 · 2 · 3 |
| `id_produto` | 2803 (100%) | 100015 · 100016 · 100019 |
| `quantidade` | 2803 (100%) | 1.0000 · 2.0000 · 4.0000 |
| `data_hora` | 2803 (100%) | '2025-09-02 17:17:51' |
| `operacao` | 2803 (100%) | 'E' |
| `tipo` | 2803 (100%) | 'AE' |
| `descricao_tipo` | 2803 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 2803 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cliente` — 1.649 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1649 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1649 (100%) | '9' |
| `nome` | 1649 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ELEODORA FRANCIOSI' |
| `numero` | 1649 (100%) | 'SN' · '120' · '466' |
| `limite_credito` | 1649 (100%) | 0.0000 |
| `ativo` | 1649 (100%) | '1' |
| `tipo` | 1649 (100%) | 'F' · 'E' · 'J' |
| `id_pais` | 1649 (100%) | 34 · 78 |
| `id_estado` | 1649 (100%) | 22 · 24 · 28 |
| `id_cidade` | 1649 (100%) | 51 · 3407 · 5565 |
| `id_estado2` | 1649 (100%) | 22 · 24 · 28 |
| `id_cidade2` | 1649 (100%) | 51 · 3407 · 5565 |
| `id_empresa` | 1649 (100%) | 1 |
| `renda_emp` | 1649 (100%) | 0.0000 |
| `renda_conj` | 1649 (100%) | 0.0000 |
| `data_cadastro` | 1649 (100%) | '2019-09-25' · '2025-09-02' |
| `datahora_alteracao` | 1649 (100%) | '2025-07-07 10:57:25' · '2025-09-02 17:14:29' · '2025-09-02 17:18:17' |
| `poupanca` | 1649 (100%) | 0.0000 |
| `pode_aprazo` | 1649 (100%) | 'S' |
| `pode_cartacobranca` | 1649 (100%) | 'S' |
| `tabela_preco` | 1649 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1649 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1649 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 1649 (100%) | 0.0000 |
| `avalista_cpf` | 1648 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1648 (100%) | '(  )    -    ' |
| `razao_social` | 1647 (100%) | 'ELEODORA FRANCIOSI' · 'ADELINO MORETTO' · 'ADEMIR MARCUSSI' |
| `obs` | 1647 (100%) | 'TELEFONE: (  )    -    \nCELULAR: (16)9710-9518\nFAX: \nSIS · 'TELEFONE: (16)3242-3604\nCELULAR: \nFAX: \nSISTEMA: ADMIN F · 'TELEFONE: (16)3245-9280\nCELULAR: \nFAX: \nSISTEMA: ADMIN F |
| `numero_cartao` | 1647 (100%) | '4' · '5' · '11' |
| `endereco` | 1439 (87%) | 'JOSE FRANCISCO DO SANTOS' · 'RUA TEN. MENDES JUNIOR, 773' · 'SITIO SAO JOSE' |
| `telefone` | 1297 (79%) | '(  )    -    ' · '(16)93242-3604' · '(16)93245-9280' |
| `bairro` | 1226 (74%) | 'JARDIM BARBIZAN' · 'PARAISO' · 'TIJUCO' |
| `cpf_cnpj` | 924 (56%) | '00000000000' · '16397413802' · '15254615834' |
| `rg` | 736 (45%) | '18.820.285' · '22,757,295 6LUZIA' · '5.545.556' |
| `cep` | 711 (43%) | '15910000' · '1591000' · '15915000' |
| `sexo_adi` | 3 (0%) | ' ' |
| `estcivil_adi` | 3 (0%) | ' ' |

_Sempre vazias:_ `ie`, `im`, `isuf`, `referencia`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `receber` — 988 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 988 (100%) | 1 · 2 · 3 |
| `id_empresa` | 988 (100%) | 1 |
| `id_cliente` | 988 (100%) | 244 · 392 · 659 |
| `id_usuario` | 988 (100%) | 1 |
| `id_cobrador` | 988 (100%) | 1 |
| `id_vendedor` | 988 (100%) | 1 |
| `id_operador` | 988 (100%) | 1 |
| `id_pagamento` | 988 (100%) | 6 |
| `id_planocontas` | 988 (100%) | 29 |
| `id_contamovimento` | 988 (100%) | 1 |
| `id_convenio` | 988 (100%) | 1 |
| `tipo` | 988 (100%) | 'FD' |
| `status` | 988 (100%) | 'CA' |
| `documento` | 988 (100%) | '00' |
| `n_documento` | 988 (100%) | '24' · '25' · '26' |
| `lancamento` | 988 (100%) | '2007-05-11' · '2007-05-17' · '2007-05-18' |
| `emissao` | 988 (100%) | '2007-05-11 17:10:06' · '2007-05-17 17:10:06' · '2007-05-18 17:10:06' |
| `vencimento` | 988 (100%) | '2007-06-11' · '2007-06-17' · '2007-06-18' |
| `parcela` | 988 (100%) | '1/1' |
| `valor_original` | 988 (100%) | 131.2000 · 180.1800 · 340.4300 |
| `valor_rec` | 988 (100%) | 0.0000 |
| `juros_rec` | 988 (100%) | 0.0000 |
| `multa_rec` | 988 (100%) | 0.0000 |
| `retencao_rec` | 988 (100%) | 0.0000 |
| `valor_arec` | 988 (100%) | 0.0000 |
| `valor_desconto` | 988 (100%) | 0.0000 |
| `obs` | 988 (100%) | 'MIGRACAO ADMIN FARMA: 2025-09-02 17:10:06' |

_Sempre vazias:_ `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `fabricante` — 790 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 790 (100%) | 1 · 2 · 3 |
| `nome` | 790 (100%) | 'PADRAO' · '3M DO BRASIL' · 'A. PRADO' |
| `datahora_alteracao` | 790 (100%) | '2025-07-07 10:57:25' · '2025-09-02 16:18:54' |
| `ativo` | 790 (100%) | '1' |

### `fornecedor` — 218 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 218 (100%) | 1 · 2 · 3 |
| `id_empresa` | 218 (100%) | 1 |
| `id_estado` | 218 (100%) | 14 · 24 · 17 |
| `id_cidade` | 218 (100%) | 184 · 3407 · 3534 |
| `tipo` | 218 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 218 (100%) | 'SEL' · 'Outros' |
| `nome` | 218 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PROPRIO' |
| `razao_social` | 218 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PROPRIO' |
| `fone` | 218 (100%) | '(  )     -   ' · '(  )     -    ' · '0800728 2-789' |
| `fax` | 218 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 218 (100%) | '1' |
| `codigo` | 216 (99%) | 1 · 2 · 3 |
| `endereco` | 72 (33%) | 'COND. 24035 35 DIAS' · 'COD. 4184-7' · 'ROGER T-FARMA 17-3281 7074' |
| `bairro` | 50 (23%) | 'SEM BAIRRO' · 'S 29252' · 'AMELIASILVESTRE@UOL.COM.BR' |
| `numero` | 27 (12%) | '386' · '531' · '142' |
| `cnpj_cpf` | 26 (12%) | '00.000.000/0000-00' · '619402920046' · '466425670001' |
| `ie` | 25 (11%) | '1,81122E+11' · '114.492.408.118' · '210.030.251.111' |

_Sempre vazias:_ `id_planocontas`, `cep`, `email_site`, `obs`

### `pagar` — 200 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 200 (100%) | 1 · 2 · 3 |
| `id_usuario` | 200 (100%) | 1 |
| `id_empresa` | 200 (100%) | 1 |
| `id_pagamento` | 200 (100%) | 46 |
| `id_planocontas` | 200 (100%) | 108 |
| `id_fornecedor` | 200 (100%) | 162 · 36 · 20 |
| `id_contamovimento` | 200 (100%) | 1 |
| `tipo` | 200 (100%) | 'FP' |
| `status` | 200 (100%) | 'CA' |
| `documento` | 200 (100%) | '3726594/1' · '3736314/1' · '3737060/1' |
| `lancamento` | 200 (100%) | '2025-06-17' · '2025-06-20' · '2025-06-13' |
| `emissao` | 200 (100%) | '2025-08-12 00:00:00' · '2025-08-15 00:00:00' · '2025-08-22 00:00:00' |
| `vencimento` | 200 (100%) | '2025-08-12' · '2025-08-15' · '2025-08-22' |
| `parcela` | 200 (100%) | '1/1' |
| `valor_original` | 200 (100%) | 236.0600 · 297.4400 · 254.7900 |
| `valor` | 200 (100%) | 236.0600 · 297.4400 · 254.7900 |
| `valor_desc` | 200 (100%) | 0.0000 |
| `valor_pag` | 200 (100%) | 0.0000 |
| `juros_pag` | 200 (100%) | 0.0000 |
| `multa_pag` | 200 (100%) | 0.0000 |
| `multa` | 200 (100%) | 0.0000 |
| `juros` | 200 (100%) | 0.0000 |
| `valor_arec` | 200 (100%) | 0.0000 |
| `obs` | 200 (100%) | 'MIGRACAO ADMIN FARMA:  2025-09-02 17:10:39' |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `historico`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2025-07-07 10:57:25' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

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

### `grupotributacao` — 3 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3 (100%) | 1 · 2 · 3 |
| `nome` | 3 (100%) | 'GRUPO PADRAO' · '\|Â  CST 102Â  /Â  CFOP 5102Â  /Â  PIS e COFINS 07 * 07Â  /Â · '\|Â  CST 500Â  /Â  CFOP 5405Â  /Â  PIS e COFINS 07 * 07Â  /Â |
| `uf` | 3 (100%) | 'PA' · 'SP' |
| `id_estado` | 3 (100%) | 14 · 24 |
| `id_ncm` | 3 (100%) | 1 |
| `id_cest` | 3 (100%) | 1 |
| `id_cst` | 3 (100%) | 14 · 15 · 22 |
| `id_cfop` | 3 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 3 (100%) | 414 |
| `id_cfop_devolucao` | 3 (100%) | 23 |
| `id_cfop_transferencia` | 3 (100%) | 311 |
| `ncm` | 3 (100%) | '00000000' |
| `icms_saida_aliquota` | 3 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 3 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 3 (100%) | 0.0000 |
| `icms_pode_desonerado` | 3 (100%) | 'NAO' |
| `pis_saida` | 3 (100%) | '07' |
| `pis_saida_aliquota` | 3 (100%) | 0.0000 |
| `cofins_saida` | 3 (100%) | '07' |
| `cofins_saida_aliquota` | 3 (100%) | 0.0000 |
| `ipi_cst` | 3 (100%) | '53' |
| `ipi_aliquota` | 3 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 3 (100%) | '999' |
| `preco_cmv` | 3 (100%) | 0.0000 |
| `datahora_alteracao` | 3 (100%) | '2025-07-07 10:57:25' · '2025-09-02 17:19:30' |
| `ativo` | 3 (100%) | '1' |
| `genero` | 2 (67%) | '00' |
| `icms_observacao_fiscal` | 2 (67%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 2 (67%) | 0.0000 |
| `icms_desonerado_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota` | 2 (67%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 2 (67%) | 0.0000 |
| `icms_st_aliquota` | 2 (67%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 2 (67%) | 0.0000 |
| `icms_isencao_aliquota` | 2 (67%) | 0.0000 |
| `icms_iva` | 2 (67%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `comissao` | 1 (100%) | 0.0000 |
| `pode_gourmet` | 1 (100%) | 'SIM' |
| `datahora_alteracao` | 1 (100%) | '2025-07-07 10:57:25' |
| `ativo` | 1 (100%) | 1 |

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-07-07 10:57:25' |
| `ativo` | 1 (100%) | 1 |

