# Gabarito — Sysfarma

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sysfarma` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SYSFARMA` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - OBS BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 54.619 |
| `cliente` | 14.707 |
| `ncm` | 10.550 |
| `ajusteestoque` | 3.304 |
| `estoquesaldo` | 3.304 |
| `estoque` | 3.304 |
| `cest` | 1.180 |
| `fornecedor` | 513 |
| `fabricante` | 181 |
| `receber` | 53 |
| `unidade` | 36 |
| `subcategoria` | 29 |
| `cst` | 23 |
| `pagamento` | 15 |
| `categoria` | 7 |
| `grupotributacao` | 1 |
| **TOTAL** | **91.826** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 54.619 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 54619 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 54619 (100%) | '1' · '2' · '3' |
| `nome` | 54619 (100%) | 'ACIDO FUSIDICO CR 15 GR NEOQU.' · 'ACIDO FUSIDICOABETAMETAS. CR C 15 G EMS' · 'ACIDO FUSIDICOABETAMETAS. CR 15 GR LEG' |
| `id_grupotributacao` | 54619 (100%) | 1 |
| `id_categoria` | 54619 (100%) | 4 · 6 · 3 |
| `id_cfop` | 54619 (100%) | 355 · 289 |
| `id_cst` | 54619 (100%) | 22 · 15 |
| `id_ncm` | 54619 (100%) | 358 · 300 · 342 |
| `id_cest` | 54619 (100%) | 36 · 37 · 33 |
| `id_fabricante` | 54619 (100%) | 1 · 6 · 2 |
| `id_fornecedor` | 54619 (100%) | 159 · 80 · 185 |
| `id_unidade` | 54619 (100%) | 1 · 30 · 16 |
| `id_subcategoria` | 54619 (100%) | 1 · 9 · 5 |
| `id_empresa` | 54619 (100%) | 1 |
| `pode_desconto` | 54619 (100%) | 'S' |
| `pode_fracionado` | 54619 (100%) | 'N' |
| `pode_balanca` | 54619 (100%) | 'N' |
| `pode_lote` | 54619 (100%) | 'N' |
| `pode_comissao` | 54619 (100%) | 'S' |
| `pode_lerpeso` | 54619 (100%) | 'N' |
| `pode_atualizarncm` | 54619 (100%) | 'S' |
| `datahora_cadastro` | 54619 (100%) | '2024-10-02 18:03:22' |
| `datahora_alteracao` | 54619 (100%) | '2024-10-02 18:03:29' · '2024-10-03 08:36:28' · '2024-10-03 08:36:23' |
| `preco_compra` | 54619 (100%) | 0.0000 · 36.6400 · 31.6100 |
| `valor_compra` | 54619 (100%) | 0.0000 · 36.6400 · 31.6100 |
| `preco_custo` | 54619 (100%) | 0.0000 · 36.6400 · 31.6100 |
| `custo_medio` | 54619 (100%) | 0.0000 |
| `preco_venda` | 54619 (100%) | 35.6800 · 45.2700 · 0.0000 |
| `margem_ideal` | 54619 (100%) | 0.0000 |
| `margem_lucro` | 54619 (100%) | 0.0000 · 20.0600 · 139.9600 |
| `desconto_max` | 54619 (100%) | 0.0000 |
| `preco_venda2` | 54619 (100%) | 0.0000 |
| `margem_lucro2` | 54619 (100%) | 0.0000 |
| `qtd_minimapv2` | 54619 (100%) | 0.0000 |
| `desconto_max2` | 54619 (100%) | 0.0000 |
| `preco_venda3` | 54619 (100%) | 0.0000 |
| `margem_lucro3` | 54619 (100%) | 0.0000 |
| `qtd_minimapv3` | 54619 (100%) | 0.0000 |
| `desconto_max3` | 54619 (100%) | 0.0000 |
| `preco_venda4` | 54619 (100%) | 0.0000 · 50.8100 · 13.7300 |
| `margem_lucro4` | 54619 (100%) | 0.0000 · 38.6700 · 166.5600 |
| `qtd_minimapv4` | 54619 (100%) | 0.0000 |
| `desconto_max4` | 54619 (100%) | 0.0000 |
| `preco_antigo` | 54619 (100%) | 0.0000 |
| `valor_frete` | 54619 (100%) | 0.0000 |
| `ipi` | 54619 (100%) | 0.0000 |
| `preco_promocao` | 54619 (100%) | 0.0000 |
| `comissao` | 54619 (100%) | 0.0000 |
| `comissao_valor` | 54619 (100%) | 0.0000 |
| `fidelidade_pontos` | 54619 (100%) | 0.0000 |
| `estoque` | 54619 (100%) | 0.0000 · 18.0000 · 6.0000 |
| `estoque_minimo` | 54619 (100%) | 0.0000 · 1.0000 · 2.0000 |
| `estoque_max` | 54619 (100%) | 0.0000 |
| `estoque_tara` | 54619 (100%) | 0.0000 |
| `qtd_embalagem` | 54619 (100%) | 1.0000 · 10.0000 · 18.0000 |
| `peso_bruto` | 54619 (100%) | 0.0000 |
| `peso_liquido` | 54619 (100%) | 0.0000 |
| `tipo_produto` | 54619 (100%) | 'PRODUTO' |
| `observacoes` | 54619 (100%) | '\nPRODUTO DE MIGRACAO: 2024-10-02 18:11:15' |
| `rms_med` | 54619 (100%) | ' .    .    .   - ' · '...-' |
| `comb_percentualgaspetroleo` | 54619 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 54619 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 54619 (100%) | 0.0000 |
| `comb_valorpartida` | 54619 (100%) | 0.0000 |
| `med_podeatualizar` | 54619 (100%) | 'S' |
| `med_precovendafpop` | 54619 (100%) | 0.0000 |
| `med_margemfpop` | 54619 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 54619 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 54619 (100%) | 0.0000 |
| `med_apresentacaofpop` | 54619 (100%) | 0.0000 |
| `trib_issaliqsaida` | 54619 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 54619 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 54619 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 54619 (100%) | 0.0000 |
| `trib_ipisaida` | 54619 (100%) | '53' |
| `trib_ipialiqsaida` | 54619 (100%) | 0.0000 |
| `trib_pissaida` | 54619 (100%) | '04' · '01' · '07' |
| `trib_pisaliqsaida` | 54619 (100%) | 0.0000 |
| `trib_cofinssaida` | 54619 (100%) | '04' · '01' · '07' |
| `trib_cofinsaliqsaida` | 54619 (100%) | 0.0000 |
| `descricao` | 54529 (100%) | 'ACIDO FUSIDICO CR 15 GR NEOQU. 20 MG CR C 15 GR' · 'ACIDO FUSIDICOABETAMETAS. CR C 15 G EMS 20A1 MG CR C 15 GR  · 'ACIDO FUSIDICOABETAMETAS. CR 15 GR LEG 20A1 MG CR C 15 GR' |
| `codigo_barras` | 52840 (97%) | '7896714208206' · '7896004726885' · '7894916145633' |
| `trib_genero` | 49457 (91%) | '30' · '33' · '96' |
| `ativo` | 4103 (8%) | '1' |
| `referencia` | 1612 (3%) | '7894616502573' · '7896181900366' · '789007541874' |
| `tipo_med` | 3 (0%) | ' ' |
| `tabela_med` | 3 (0%) | ' ' |
| `linha_med` | 3 (0%) | ' ' |
| `portaria_med` | 3 (0%) | ' ' |
| `med_classeterapeutica` | 3 (0%) | ' ' |
| `med_unidademedida` | 3 (0%) | ' ' |
| `med_usoprolongado` | 3 (0%) | ' ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `cliente` — 14.707 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14707 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 14707 (100%) | '9' |
| `nome` | 14707 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'JAQUELINE AGUIAR' |
| `limite_credito` | 14707 (100%) | 0.0000 |
| `tipo` | 14707 (100%) | 'F' · 'E' |
| `id_pais` | 14707 (100%) | 34 · 78 |
| `id_estado` | 14707 (100%) | 22 · 19 · 9 |
| `id_cidade` | 14707 (100%) | 51 · 3260 · 5 |
| `id_estado2` | 14707 (100%) | 22 · 19 · 9 |
| `id_cidade2` | 14707 (100%) | 51 · 3260 · 5 |
| `id_empresa` | 14707 (100%) | 1 |
| `renda_emp` | 14707 (100%) | 0.0000 |
| `renda_conj` | 14707 (100%) | 0.0000 |
| `data_cadastro` | 14707 (100%) | '2019-09-25' · '2024-10-02' |
| `datahora_alteracao` | 14707 (100%) | '2024-06-26 15:30:26' · '2024-10-02 18:02:25' |
| `poupanca` | 14707 (100%) | 0.0000 |
| `pode_aprazo` | 14707 (100%) | 'S' |
| `pode_cartacobranca` | 14707 (100%) | 'S' |
| `tabela_preco` | 14707 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 14707 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 14707 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 14707 (100%) | '   .   .   -  ' |
| `avalista_fone` | 14707 (100%) | '(  )    -    ' |
| `avalista_renda` | 14707 (100%) | 0.0000 |
| `obs` | 14705 (100%) | 'FONE: \nFAX: \nCEL: 965808012\nMIGRACAO: 2024-10-02' · 'FONE: \nFAX: \nCEL: 977284060\nMIGRACAO: 2024-10-02' · 'FONE: \nFAX: \nCEL: 984240343\nMIGRACAO: 2024-10-02' |
| `numero_cartao` | 14705 (100%) | '1' · '2' · '3' |
| `razao_social` | 14704 (100%) | 'JAQUELINE AGUIAR' · 'KELLY' · 'SONIA' |
| `numero` | 14686 (100%) | 'SN' · '234' · '35' |
| `endereco` | 14680 (100%) | 'RUA AZUL' · 'RUA 12' · 'RUA DOS COQUEIROS' |
| `bairro` | 9094 (62%) | 'MARAPICU' · 'LAGOINHA' · 'LAGONHIA' |
| `endereco2` | 7836 (53%) | 'RUA 48,32,CAMPO BELO,' · 'RUA 8,91,,BARRACA DO JUNIO' · 'RUA DOS COQUEIROS N: 975  LINHA VELHA' |
| `referencia` | 2998 (20%) | 'CAMARGO' · 'ENTRADA DO CAMPO BELO SEGUNDO POSTE' · 'RUA 0' |
| `cep` | 6 (0%) | '26291200' · '26293522' · '26296135' |
| `cpf_cnpj` | 4 (0%) | '00000000000' · '6063246746' · '2,126536e+013' |
| `ativo` | 2 (0%) | '1' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `telefone`, `tel_comercial`, `fax`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `email_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`
 _(+33)_

### `ncm` — 10.550 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10550 (100%) | 1 · 2 · 3 |
| `codigo` | 10550 (100%) | '00000000' · '01011100' · '01011900' |
| `aliquota_nacional` | 10550 (100%) | 4.2000 · 0.0000 · 13.4500 |
| `aliquota_internacional` | 10550 (100%) | 6.2000 · 0.0000 · 15.4500 |
| `aliquota_estadual` | 10550 (100%) | 0.0000 · 14.0000 · 7.0000 |
| `aliquota_municipal` | 10550 (100%) | 0.0000 |
| `ativo` | 10550 (100%) | '1' |
| `vigenciainicio` | 10458 (99%) | '2024-05-20' |
| `vigenciafim` | 10458 (99%) | '2024-06-30' |
| `chave` | 10458 (99%) | '691A69' |
| `versao` | 10458 (99%) | '24.1.E' |
| `descricao` | 9886 (94%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'ASININOS' |
| `ex` | 482 (5%) | '00' · '01' · '02' |

### `ajusteestoque` — 3.304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3304 (100%) | 1 |
| `id_localestoque` | 3304 (100%) | 1 |
| `id_produto` | 3304 (100%) | 100004 · 100005 · 100006 |
| `id_usuario` | 3304 (100%) | 1 |
| `estoque_desejado` | 3304 (100%) | 18.0000 · 6.0000 · 3.0000 |
| `estoque_antigo` | 3304 (100%) | 0.0000 |
| `diferenca` | 3304 (100%) | 18.0000 · 6.0000 · 3.0000 |
| `data_hora` | 3304 (100%) | '2024-10-03 08:11:15' |
| `obs` | 3304 (100%) | 'MIGRACAO' |
| `status` | 3304 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3304 (100%) | 1 |
| `id_produto` | 3304 (100%) | 100004 · 100005 · 100006 |
| `id_localestoque` | 3304 (100%) | 1 |
| `quantidade` | 3304 (100%) | 18.0000 · 6.0000 · 3.0000 |
| `datahora_alteracao` | 3304 (100%) | '2024-10-03 08:11:15' |

### `estoque` — 3.304 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3304 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3304 (100%) | 1 |
| `id_localestoque` | 3304 (100%) | 1 |
| `id_controle` | 3304 (100%) | 1 · 2 · 3 |
| `id_produto` | 3304 (100%) | 100004 · 100005 · 100006 |
| `quantidade` | 3304 (100%) | 18.0000 · 6.0000 · 3.0000 |
| `data_hora` | 3304 (100%) | '2024-10-03 08:11:15' |
| `operacao` | 3304 (100%) | 'E' |
| `tipo` | 3304 (100%) | 'AE' |
| `descricao_tipo` | 3304 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3304 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `cest` — 1.180 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1180 (100%) | 1 · 2 · 3 |
| `cest` | 1180 (100%) | '0000000' · '0000041' · '0000060' |
| `ncm` | 1180 (100%) | '00000000' · '38151210' · '3917' |
| `descricao` | 1169 (99%) | 'PADRAO' · 'Catalisadores em colmeia ceramica ou metalica para conversa · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl |

### `fornecedor` — 513 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 513 (100%) | 1 · 2 · 3 |
| `id_empresa` | 513 (100%) | 1 |
| `id_estado` | 513 (100%) | 14 · 19 · 24 |
| `id_cidade` | 513 (100%) | 184 · 3260 · 3198 |
| `tipo` | 513 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 513 (100%) | 'SEL' · 'Outros' |
| `nome` | 513 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ABBVIE' |
| `razao_social` | 513 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ABBVIE' |
| `fone` | 513 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 513 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 513 (100%) | '1' |
| `obs` | 511 (100%) | 'FONE: \nFAX: \nCONTATO: \nMIGRACAO SYSFARMA: 2024-10-02 17: |
| `cnpj_cpf` | 347 (68%) | '00.000.000/0000-00' · '15.800.545/0001-50' · '64.171.697/0001-46' |
| `cep` | 121 (24%) | '13347310' · '74690170' · '25250614' |
| `endereco` | 81 (16%) | 'AL CAPOVILLA, 129, 129' · 'R DEZESSEIS 200' · 'AV MONTEIRO' |
| `bairro` | 69 (13%) | 'SEM BAIRRO' · 'RECREIO COMPESTRE' · 'CODIM' |

_Sempre vazias:_ `id_planocontas`, `ie`, `numero`, `email_site`

### `fabricante` — 181 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 181 (100%) | 1 · 2 · 3 |
| `nome` | 181 (100%) | 'PADRAO' · 'ABBOTT' · 'ABBVIE' |
| `datahora_alteracao` | 181 (100%) | '2024-06-26 15:30:26' · '2024-10-02 17:26:05' |
| `ativo` | 181 (100%) | '1' |

### `receber` — 53 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 53 (100%) | 1 · 2 · 3 |
| `id_empresa` | 53 (100%) | 1 |
| `id_cliente` | 53 (100%) | 6873 · 6875 · 7035 |
| `id_usuario` | 53 (100%) | 1 |
| `id_cobrador` | 53 (100%) | 1 |
| `id_vendedor` | 53 (100%) | 1 |
| `id_operador` | 53 (100%) | 1 |
| `id_pagamento` | 53 (100%) | 6 |
| `id_planocontas` | 53 (100%) | 28 |
| `id_contamovimento` | 53 (100%) | 1 |
| `tipo` | 53 (100%) | 'FD' |
| `status` | 53 (100%) | 'CA' |
| `documento` | 53 (100%) | '59938' · '59942' · '61346' |
| `lancamento` | 53 (100%) | '2024-06-24' · '2024-07-01' · '2024-07-05' |
| `emissao` | 53 (100%) | '2024-06-24 18:00:48' · '2024-07-01 18:00:48' · '2024-07-05 18:00:48' |
| `vencimento` | 53 (100%) | '2024-07-30' · '2024-10-10' · '2024-10-30' |
| `parcela` | 53 (100%) | '1/1' |
| `valor_original` | 53 (100%) | 10.0000 · 51.9700 · 19.9900 |
| `valor_rec` | 53 (100%) | 0.0000 |
| `juros_rec` | 53 (100%) | 0.0000 |
| `multa_rec` | 53 (100%) | 0.0000 |
| `retencao_rec` | 53 (100%) | 0.0000 |
| `valor_arec` | 53 (100%) | 0.0000 |
| `valor_desconto` | 53 (100%) | 0.0000 |
| `historico` | 53 (100%) | 'MigraÃ§Ã£o: 2024-10-02' |
| `obs` | 53 (100%) | 'CLIENTE: RYAN  FUNCIONARIO\nDATA PAG: \nVALOR PAG: 0' · 'CLIENTE: NATALIA FUNCIONARIA\nDATA PAG: \nVALOR PAG: 0' · 'CLIENTE: MARCO FUNCIONARIO\nDATA PAG: \nVALOR PAG: 0' |

_Sempre vazias:_ `id_convenio`, `n_documento`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 36 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `subcategoria` — 29 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 29 (100%) | 1 · 2 · 3 |
| `id_categoria` | 29 (100%) | 1 |
| `nome` | 29 (100%) | 'PADRAO' · 'ABSORVENTES' · 'ADOCANTES' |
| `datahora_alteracao` | 29 (100%) | '2024-06-26 15:30:26' · '2024-10-02 17:31:23' |
| `ativo` | 29 (100%) | 1 |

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

### `categoria` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `nome` | 7 (100%) | 'PADRAO' · 'DIVERSOS' · 'ETICOS' |
| `comissao` | 7 (100%) | 0.0000 |
| `pode_gourmet` | 7 (100%) | 'SIM' |
| `datahora_alteracao` | 7 (100%) | '2024-06-26 15:30:26' · '2024-10-02 17:30:30' |
| `ativo` | 7 (100%) | 1 |

### `grupotributacao` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'GRUPO PADRAO' |
| `uf` | 1 (100%) | 'PA' |
| `id_estado` | 1 (100%) | 14 |
| `id_ncm` | 1 (100%) | 1 |
| `id_cest` | 1 (100%) | 1 |
| `id_cst` | 1 (100%) | 14 |
| `id_cfop` | 1 (100%) | 289 |
| `id_cfop_bonificacao` | 1 (100%) | 414 |
| `id_cfop_devolucao` | 1 (100%) | 23 |
| `id_cfop_transferencia` | 1 (100%) | 311 |
| `ncm` | 1 (100%) | '00000000' |
| `icms_saida_aliquota` | 1 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 1 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 1 (100%) | 0.0000 |
| `pis_saida` | 1 (100%) | '07' |
| `pis_saida_aliquota` | 1 (100%) | 0.0000 |
| `cofins_saida` | 1 (100%) | '07' |
| `cofins_saida_aliquota` | 1 (100%) | 0.0000 |
| `ipi_cst` | 1 (100%) | '53' |
| `ipi_aliquota` | 1 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 1 (100%) | '999' |
| `preco_cmv` | 1 (100%) | 0.0000 |
| `datahora_alteracao` | 1 (100%) | '2024-06-26 15:30:26' |
| `ativo` | 1 (100%) | '1' |

_Sempre vazias:_ `origem`, `genero`, `icms_observacao_fiscal`, `icms_difererimento_aliquota`, `icms_pode_desonerado`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

