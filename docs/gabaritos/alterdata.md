# Gabarito — Alterdata

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `alterdata` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ALTERDATA` |
| Script de mapeamento | `1 - SCRIPT COM 4 PREÇOS DE VENDA (tabela com os preços precisa ser extraída em Excel do sistema e analisada com um produto).txt` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - FINANCEIRO POR EXCEL.txt` |
| Script de mapeamento | `5 - Senha Banco.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 46.284 |
| `receber` | 25.491 |
| `pagar` | 10.981 |
| `cliente` | 1.416 |
| `cest` | 1.132 |
| `ncm` | 499 |
| `fornecedor` | 217 |
| `unidade` | 132 |
| `subcategoria` | 71 |
| `grupotributacao` | 26 |
| `cst` | 23 |
| `categoria` | 12 |
| `fabricante` | 1 |
| **TOTAL** | **86.285** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 46.284 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 46284 (100%) | 100000 · 100001 · 100002 |
| `nome` | 46284 (100%) | 'COBERT DOCEL SORV CHOC 1,3KG' · 'CANELA PO D DICA 25G' · 'CANTIL ALADDIN 600ML VM/CZA' |
| `id_grupotributacao` | 46284 (100%) | 2052 · 2073 · 2050 |
| `id_categoria` | 46284 (100%) | 11 · 12 · 2 |
| `id_cfop` | 46284 (100%) | 289 · 355 |
| `id_cst` | 46284 (100%) | 15 · 22 · 18 |
| `id_ncm` | 46284 (100%) | 227 · 125 · 348 |
| `id_cest` | 46284 (100%) | 255 · 1 · 3 |
| `id_fabricante` | 46284 (100%) | 1 |
| `id_fornecedor` | 46284 (100%) | 25 · 1 · 94 |
| `id_unidade` | 46284 (100%) | 126 · 1 · 101 |
| `id_subcategoria` | 46284 (100%) | 28 · 52 · 57 |
| `id_empresa` | 46284 (100%) | 1 |
| `pode_desconto` | 46284 (100%) | 'S' |
| `pode_fracionado` | 46284 (100%) | 'N' |
| `pode_balanca` | 46284 (100%) | 'N' · 'S' |
| `pode_lote` | 46284 (100%) | 'N' |
| `pode_comissao` | 46284 (100%) | 'S' |
| `pode_lerpeso` | 46284 (100%) | 'N' |
| `pode_atualizarncm` | 46284 (100%) | 'S' |
| `pode_producao_propria` | 46284 (100%) | 'n' |
| `datahora_cadastro` | 46284 (100%) | '2011-12-22 15:18:54' · '2023-05-25 18:04:10' · '2017-08-03 20:29:25' |
| `datahora_alteracao` | 46284 (100%) | '2026-02-14 20:43:36' |
| `preco_compra` | 46284 (100%) | 19.0000 · 1.5900 · 17.5800 |
| `valor_compra` | 46284 (100%) | 19.0000 · 1.5900 · 17.5800 |
| `preco_custo` | 46284 (100%) | 19.0000 · 1.5900 · 17.5800 |
| `custo_medio` | 46284 (100%) | 0.0000 |
| `preco_pmc` | 46284 (100%) | 0.0000 |
| `preco_venda` | 46284 (100%) | 26.0000 · 3.0000 · 23.7000 |
| `margem_ideal` | 46284 (100%) | 0.0000 |
| `margem_lucro` | 46284 (100%) | 36.8400 · 88.6800 · 34.8100 |
| `desconto_max` | 46284 (100%) | 0.0000 |
| `preco_venda2` | 46284 (100%) | 0.0000 |
| `margem_lucro2` | 46284 (100%) | 0.0000 |
| `qtd_minimapv2` | 46284 (100%) | 0.0000 |
| `desconto_max2` | 46284 (100%) | 0.0000 |
| `preco_venda3` | 46284 (100%) | 0.0000 |
| `margem_lucro3` | 46284 (100%) | 0.0000 |
| `qtd_minimapv3` | 46284 (100%) | 0.0000 |
| `desconto_max3` | 46284 (100%) | 0.0000 |
| `preco_venda4` | 46284 (100%) | 0.0000 |
| `margem_lucro4` | 46284 (100%) | 0.0000 |
| `qtd_minimapv4` | 46284 (100%) | 0.0000 |
| `desconto_max4` | 46284 (100%) | 0.0000 |
| `preco_antigo` | 46284 (100%) | 0.0000 |
| `valor_frete` | 46284 (100%) | 0.0000 |
| `ipi` | 46284 (100%) | 0.0000 |
| `preco_promocao` | 46284 (100%) | 0.0000 |
| `comissao` | 46284 (100%) | 0.0000 |
| `comissao_valor` | 46284 (100%) | 0.0000 |
| `fidelidade_pontos` | 46284 (100%) | 0.0000 |
| `estoque` | 46284 (100%) | 0.0000 |
| `estoque_minimo` | 46284 (100%) | 0.0000 · 2.0000 |
| `estoque_max` | 46284 (100%) | 0.0000 · 4.0000 |
| `estoque_tara` | 46284 (100%) | 0.0000 |
| `qtd_embalagem` | 46284 (100%) | 1.0000 |
| `peso_bruto` | 46284 (100%) | 0.0000 |
| `peso_liquido` | 46284 (100%) | 0.0000 |
| `tipo_produto` | 46284 (100%) | 'PRODUTO' |
| `observacoes` | 46284 (100%) | '\nPRODUTO DE MIGRACAO: 2026-02-16 10:45:01' |
| `rms_med` | 46284 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 46284 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 46284 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 46284 (100%) | 0.0000 |
| `comb_valorpartida` | 46284 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 46284 (100%) | 0.0000 |
| `med_podeatualizar` | 46284 (100%) | 'S' |
| `med_precovendafpop` | 46284 (100%) | 0.0000 |
| `med_margemfpop` | 46284 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 46284 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 46284 (100%) | 0.0000 |
| `med_apresentacaofpop` | 46284 (100%) | 0.0000 |
| `trib_issaliqsaida` | 46284 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 46284 (100%) | 0.0000 · 16.9900 · 17.0000 |
| `trib_icmsaliqredbasecalcsaida` | 46284 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 46284 (100%) | 0.0000 |
| `trib_ipisaida` | 46284 (100%) | '53' |
| `trib_ipialiqsaida` | 46284 (100%) | 0.0000 |
| `trib_pissaida` | 46284 (100%) | '04' · '01' · '07' |
| `trib_pisaliqsaida` | 46284 (100%) | 0.0000 · 0.6500 |
| `trib_cofinssaida` | 46284 (100%) | '04' · '01' · '07' |
| `trib_cofinsaliqsaida` | 46284 (100%) | 0.0000 · 3.0000 |
| `trib_genero` | 46284 (100%) | '21' · '15' · '39' |
| `trib_fatorunidade` | 46284 (100%) | 0.0000 |
| `ativo` | 46279 (100%) | '1' |
| `codigo` | 46272 (100%) | '016041' · '041788' · '026473' |
| `codigo_barras` | 46253 (100%) | '7898928936012' · '7898965782917' · '7891108004938' |
| `origem_produto` | 93 (0%) | '5' · '2' · '8' |
| `referencia` | 13 (0%) | 'SMARTI ELETRONIC' · '7909224000939' · '7898504929186' |
| `local` | 2 (0%) | '                                                  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `ex_tipi`, `foto`, `foto2`, `foto3`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `tipo_med`, `tabela_med`, `linha_med`, `ref_anvisa_med`, `portaria_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_classeterapeutica`, `med_unidademedida`, `med_usoprolongado`, `trib_icmsobs`, `trib_unidadetributavel`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `receber` — 25.491 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 25491 (100%) | 1 · 2 · 3 |
| `id_empresa` | 25491 (100%) | 1 |
| `id_cliente` | 25491 (100%) | 2056 · 2080 · 568 |
| `id_usuario` | 25491 (100%) | 1 |
| `id_cobrador` | 25491 (100%) | 1 |
| `id_vendedor` | 25491 (100%) | 1 |
| `id_operador` | 25491 (100%) | 1 |
| `id_pagamento` | 25491 (100%) | 6 |
| `id_planocontas` | 25491 (100%) | 28 |
| `id_contamovimento` | 25491 (100%) | 1 |
| `tipo` | 25491 (100%) | 'FD' |
| `status` | 25491 (100%) | 'CA' |
| `documento` | 25491 (100%) | '00' |
| `n_documento` | 25491 (100%) | '000001' · '000003' · '000005' |
| `lancamento` | 25491 (100%) | '2011-01-06' · '2011-01-07' · '2011-03-02' |
| `emissao` | 25491 (100%) | '2011-01-06 10:25:56' · '2011-01-07 10:25:56' · '2011-03-02 10:25:56' |
| `vencimento` | 25491 (100%) | '2011-02-05' · '2011-02-06' · '2011-04-01' |
| `parcela` | 25491 (100%) | '1/1' |
| `valor_original` | 25491 (100%) | 913.8600 · 139.0000 · 957.7300 |
| `valor_rec` | 25491 (100%) | 0.0000 |
| `juros_rec` | 25491 (100%) | 0.0000 |
| `multa_rec` | 25491 (100%) | 0.0000 |
| `retencao_rec` | 25491 (100%) | 0.0000 |
| `valor_arec` | 25491 (100%) | 0.0000 |
| `valor_desconto` | 25491 (100%) | 0.0000 |
| `historico` | 25491 (100%) | 'MIGRACAO: 2026-02-16' |
| `obs` | 25491 (100%) | 'CLIENTE: CREDICARD\nSTATUS: \nPAGAMENTO: \nSITUACAO: Aberto · 'CLIENTE: VISA\nSTATUS: \nPAGAMENTO: \nSITUACAO: Aberto venc |

_Sempre vazias:_ `id_convenio`, `data_rec`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `pagar` — 10.981 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10981 (100%) | 1 · 2 · 3 |
| `id_usuario` | 10981 (100%) | 1 |
| `id_empresa` | 10981 (100%) | 1 |
| `id_pagamento` | 10981 (100%) | 46 |
| `id_planocontas` | 10981 (100%) | 108 |
| `id_fornecedor` | 10981 (100%) | 33 · 52 · 86 |
| `id_contamovimento` | 10981 (100%) | 1 |
| `tipo` | 10981 (100%) | 'FP' |
| `status` | 10981 (100%) | 'CA' |
| `documento` | 10981 (100%) | '00' |
| `lancamento` | 10981 (100%) | '2015-05-20' · '2015-09-15' · '2016-04-08' |
| `emissao` | 10981 (100%) | '2015-05-20 10:33:32' · '2015-09-15 10:33:32' · '2016-04-08 10:33:32' |
| `vencimento` | 10981 (100%) | '2015-06-19' · '2015-10-13' · '2016-05-06' |
| `parcela` | 10981 (100%) | '1/1' |
| `valor_original` | 10981 (100%) | 931.1600 · 507.5200 · 299.8500 |
| `valor` | 10981 (100%) | 931.1600 · 507.5200 · 299.8500 |
| `valor_desc` | 10981 (100%) | 0.0000 |
| `valor_pag` | 10981 (100%) | 0.0000 |
| `juros_pag` | 10981 (100%) | 0.0000 |
| `multa_pag` | 10981 (100%) | 0.0000 |
| `multa` | 10981 (100%) | 0.0000 |
| `juros` | 10981 (100%) | 0.0000 |
| `historico` | 10981 (100%) | 'MIGRACAO: 2026-02-16' |
| `valor_arec` | 10981 (100%) | 931.1600 · 507.5200 · 299.8500 |
| `obs` | 10981 (100%) | 'FORNECEDOR: ROBERT BOSCH LIMITADA\nSTATUS: \nDOCUMENTO: 000 · 'FORNECEDOR: COMERCIAL AUTOMOTIVA S.A.\nSTATUS: \nDOCUMENTO: |

_Sempre vazias:_ `numero_nf`, `competencia`, `data_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 1.416 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1416 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1416 (100%) | '9' · '1' |
| `nome` | 1416 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'NENO' |
| `limite_credito` | 1416 (100%) | 0.0000 |
| `ativo` | 1416 (100%) | '1' |
| `tipo` | 1416 (100%) | 'F' · 'J' |
| `id_pais` | 1416 (100%) | 34 |
| `id_estado` | 1416 (100%) | 22 · 14 · 5 |
| `id_cidade` | 1416 (100%) | 51 · 178 · 1943 |
| `id_estado2` | 1416 (100%) | 22 · 14 · 5 |
| `id_cidade2` | 1416 (100%) | 51 · 178 · 1943 |
| `id_empresa` | 1416 (100%) | 1 |
| `renda_emp` | 1416 (100%) | 0.0000 |
| `renda_conj` | 1416 (100%) | 0.0000 |
| `data_cadastro` | 1416 (100%) | '2019-09-25' · '2026-02-14' · '2026-02-16' |
| `datahora_alteracao` | 1416 (100%) | '2025-10-06 08:30:33' · '2026-02-14 20:46:20' · '2026-02-16 10:43:02' |
| `poupanca` | 1416 (100%) | 0.0000 |
| `pode_aprazo` | 1416 (100%) | 'S' |
| `pode_cartacobranca` | 1416 (100%) | 'S' |
| `tabela_preco` | 1416 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1416 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1416 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_cpf` | 1416 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1416 (100%) | '(  )    -    ' |
| `avalista_renda` | 1416 (100%) | 0.0000 |
| `numero` | 1413 (100%) | 'SN' · '58' · '72' |
| `obs` | 1383 (98%) | 'TELEFONE :\nTEL COMECIAL :\nFAX :\nCONTATO :\nMIGRAÃÃO' · 'TELEFONE :3777.12.60\nTEL COMECIAL :\nFAX :\nCONTATO :\nMIG · 'TELEFONE :3777.1248\nTEL COMECIAL :\nFAX :\nCONTATO :3777.1 |
| `numero_cartao` | 1382 (98%) | '000018' · '000116' · '000006' |
| `endereco` | 1235 (87%) | 'RIO PUCHADO' · 'ROD. MANGABEIRA N 587' · 'RUA BELEM' |
| `bairro` | 1217 (86%) | 'SITIO' · 'ESTRADA' · 'CENTRO' |
| `cpf_cnpj` | 1120 (79%) | '00000000000' · '90780116291' · '43017827291' |
| `rg` | 1093 (77%) | '5085138' · '2910926' · '3763271' |
| `cep` | 96 (7%) | '68830000' · '68300000' · '98830000' |
| `referencia` | 87 (6%) | 'ANTIGA ESCOLINHA DO CARNAPIJÃ' · 'SITIO ENCIADINHA' · 'PROX. AEROPORTO' |
| `razao_social` | 15 (1%) | 'SUPER CENTER MARAJO' · 'DIOCESE DE PONTA DE PEDRAS' · 'CLIENTE CADASTRADO PELO IMPORTADOR DO PDVMARKET.' |
| `email_adi` | 5 (0%) | 'radiofmitaguary92.5@hotmail.com' · 'fiscal.mpa@adventistas.org' · 'fiscal.anpa@adventistas.org' |
| `sexo_adi` | 2 (0%) | ' ' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `ie` | 2 (0%) | 'INSETA' · 'ISENTO' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `cest` — 1.132 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1132 (100%) | 1 · 2 · 3 |
| `cest` | 1132 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1132 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1107 (98%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `ncm` — 499 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 499 (100%) | 1 · 2 · 3 |
| `codigo` | 499 (100%) | '00000000' · '02012090' · '02013000' |
| `aliquota_nacional` | 499 (100%) | 0.0000 |
| `aliquota_internacional` | 499 (100%) | 0.0000 |
| `aliquota_estadual` | 499 (100%) | 0.0000 |
| `aliquota_municipal` | 499 (100%) | 0.0000 |
| `ativo` | 499 (100%) | '1' |
| `descricao` | 1 (0%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' |
| `vigenciainicio` | 1 (0%) | '2022-03-20' |
| `vigenciafim` | 1 (0%) | '2022-04-30' |

_Sempre vazias:_ `ex`, `chave`, `versao`

### `fornecedor` — 217 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 217 (100%) | 1 · 2 · 3 |
| `id_empresa` | 217 (100%) | 1 |
| `id_estado` | 217 (100%) | 14 · 11 · 24 |
| `id_cidade` | 217 (100%) | 184 · 2440 · 189 |
| `tipo` | 217 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 217 (100%) | 'SEL' · 'Outros' |
| `nome` | 217 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'K M SAMPAIO E CIA LTDA' |
| `razao_social` | 217 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'K M SAMPAIO E CIA LTDA' |
| `fone` | 217 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 217 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 217 (100%) | '1' |
| `obs` | 202 (93%) | 'TELEFONE :\nTEL COMECIAL :\nFAX :\nCONTATO :\nMIGRAÃÃO' · 'TELEFONE :9137112909\nTEL COMECIAL :\nFAX :\nCONTATO :\nMIG · 'TELEFONE :9137249850\nTEL COMECIAL :\nFAX :\nCONTATO :\nMIG |
| `bairro` | 186 (86%) | 'SEM BAIRRO' · 'MARAMBAIA' · 'ESTRELA' |
| `cnpj_cpf` | 184 (85%) | '00.000.000/0000-00' · '07.436.513/0001-99' · '01.520.248/0001-46' |
| `endereco` | 184 (85%) | 'TAVARES BASTOS' · 'MAXIMINO PORPINO DA SILVA, 5555' · 'MARIO COVAS' |
| `cep` | 181 (83%) | '66615000' · '68743000' · '67015000' |
| `ie` | 175 (81%) | '15248464-7' · '15189373-0' · '15250178-9' |
| `numero` | 162 (75%) | '1313-B' · '5555' · 'S N' |
| `email_site` | 4 (2%) | 'legalizacao@audiconcontadores.com.br' · 'contabilidade@tambasa.com.br' · 'econtcontabilidade@uol.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 132 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 132 (100%) | 1 · 2 · 3 |
| `descricao` | 132 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 132 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 132 (100%) | '2025-10-06 08:30:33' · '2026-02-14 20:10:00' |
| `ativo` | 132 (100%) | '1' |
| `nome` | 21 (16%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `subcategoria` — 71 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 71 (100%) | 1 · 2 · 3 |
| `id_categoria` | 71 (100%) | 1 |
| `nome` | 71 (100%) | 'PADRAO' · 'ABSORVENTES' · 'ACHOCOLATADOS' |
| `datahora_alteracao` | 71 (100%) | '2025-10-06 08:30:33' · '2026-02-14 19:51:43' |
| `ativo` | 71 (100%) | 1 |

### `grupotributacao` — 26 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 26 (100%) | 1 · 2049 · 2050 |
| `nome` | 26 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 04 * 04  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 01 * 01  /  ORIGE |
| `uf` | 26 (100%) | 'PA' |
| `id_estado` | 26 (100%) | 14 |
| `id_ncm` | 26 (100%) | 1 |
| `id_cest` | 26 (100%) | 1 |
| `id_cst` | 26 (100%) | 14 · 15 · 16 |
| `id_cfop` | 26 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 26 (100%) | 414 |
| `id_cfop_devolucao` | 26 (100%) | 23 |
| `id_cfop_transferencia` | 26 (100%) | 311 |
| `ncm` | 26 (100%) | '00000000' |
| `icms_saida_aliquota` | 26 (100%) | 0.0000 · 17.0000 · 19.0000 |
| `icms_saida_aliquota_red_base_calc` | 26 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 26 (100%) | 0.0000 |
| `icms_pode_desonerado` | 26 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 26 (100%) | 0.0000 |
| `pis_saida` | 26 (100%) | '07' · '04' · '01' |
| `pis_saida_aliquota` | 26 (100%) | 0.0000 · 0.6500 |
| `cofins_saida` | 26 (100%) | '07' · '04' · '01' |
| `cofins_saida_aliquota` | 26 (100%) | 0.0000 · 3.0000 |
| `ipi_cst` | 26 (100%) | '53' |
| `ipi_aliquota` | 26 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 26 (100%) | '999' |
| `preco_cmv` | 26 (100%) | 0.0000 |
| `datahora_alteracao` | 26 (100%) | '2025-10-06 08:30:33' · '2026-02-14 21:43:04' |
| `ativo` | 26 (100%) | '1' |
| `genero` | 25 (96%) | '00' |
| `icms_observacao_fiscal` | 25 (96%) | 'CRIADO DURANTE A MIGRACAO' |
| `icms_difererimento_aliquota` | 25 (96%) | 0.0000 |
| `icms_desonerado_aliquota` | 25 (96%) | 0.0000 |
| `icms_efetivo_aliquota` | 25 (96%) | 0.0000 |
| `icms_efetivo_aliquota_red_base_calc` | 25 (96%) | 0.0000 |
| `icms_st_aliquota` | 25 (96%) | 0.0000 |
| `icms_st_red_base_calc_aliquota` | 25 (96%) | 0.0000 |
| `icms_isencao_aliquota` | 25 (96%) | 0.0000 |
| `icms_iva` | 25 (96%) | 0.0000 |
| `origem` | 5 (19%) | '1' · '2' · '5' |

_Sempre vazias:_ `icms_motivo_desonerado`, `icms_indic_deduz_desonerado`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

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

### `categoria` — 12 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 12 (100%) | 1 · 2 · 3 |
| `nome` | 12 (100%) | 'PADRAO' · 'ARMARINHO' · 'ATACADO' |
| `comissao` | 12 (100%) | 0.0000 |
| `pode_gourmet` | 12 (100%) | 'SIM' |
| `datahora_alteracao` | 12 (100%) | '2025-10-06 08:30:33' · '2026-02-14 19:50:43' |
| `ativo` | 12 (100%) | 1 |

### `fabricante` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | '1' |

