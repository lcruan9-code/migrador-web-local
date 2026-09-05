# Gabarito — Regra Empresarial

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `regraempresarial` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\REGRA EMPRESARIAL` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.451 |
| `ajusteestoque` | 6.106 |
| `estoque` | 6.106 |
| `estoquesaldo` | 6.106 |
| `produto` | 3.628 |
| `receber` | 1.916 |
| `cest` | 1.250 |
| `cliente` | 445 |
| `pagar` | 261 |
| `fornecedor` | 146 |
| `unidade` | 56 |
| `fabricante` | 29 |
| `grupotributacao` | 9 |
| `categoria` | 4 |
| **TOTAL** | **36.513** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.451 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10451 (100%) | 1 · 2 · 3 |
| `codigo` | 10451 (100%) | '00000000' · '25041000' · '25221000' |
| `ativo` | 10451 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 18.000 · 12.000 · 3.500 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 7.850 · 13.450 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 10.840 · 15.450 |
| `descricao` | 10086 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '02' · '01' · '10' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 6.106 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6106 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6106 (100%) | 1 · 2 |
| `id_localestoque` | 6106 (100%) | 1 · 2 |
| `id_produto` | 6106 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 6106 (100%) | 1 |
| `estoque_desejado` | 6106 (100%) | 10.000 · 172.000 · 258.000 |
| `diferenca` | 6106 (100%) | 10.000 · 172.000 · 258.000 |
| `data_hora` | 6106 (100%) | '2023-02-07 17:52:22' · '2023-02-07 17:52:51' |
| `obs` | 6106 (100%) | 'MIGRACAO' |
| `status` | 6106 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 6.106 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6106 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6106 (100%) | 1 · 2 |
| `id_localestoque` | 6106 (100%) | 1 · 2 |
| `id_controle` | 6106 (100%) | 1 · 2 · 3 |
| `id_produto` | 6106 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 6106 (100%) | 10.000 · 172.000 · 258.000 |
| `data_hora` | 6106 (100%) | '2023-02-07 17:52:22' · '2023-02-07 17:52:51' |
| `operacao` | 6106 (100%) | 'E' |
| `tipo` | 6106 (100%) | 'AE' |
| `descricao_tipo` | 6106 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 6106 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 6.106 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6106 (100%) | 1 · 2 · 3 |
| `id_empresa` | 6106 (100%) | 1 · 2 |
| `id_produto` | 6106 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 6106 (100%) | 1 · 2 |
| `quantidade` | 6106 (100%) | 10.000 · 172.000 · 258.000 |
| `datahora_alteracao` | 6106 (100%) | '2023-02-07 17:52:43' · '2023-02-07 17:53:03' |

### `produto` — 3.628 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3628 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 3628 (100%) | '1' · '10' · '100' |
| `nome` | 3628 (100%) | 'PREGO GALV 17X21 PESSIM' · 'MALHA POP LEVE 2 X 3 MT' · 'BUCHA RED.FORTLEV SOLD.CURTA 50X40' |
| `id_grupotributacao` | 3628 (100%) | 2 · 4 · 7 |
| `id_categoria` | 3628 (100%) | 1 · 3 |
| `id_cfop` | 3628 (100%) | 289 · 355 |
| `id_cst` | 3628 (100%) | 14 · 21 |
| `id_ncm` | 3628 (100%) | 1 · 180 · 74 |
| `id_cest` | 3628 (100%) | 1 |
| `id_fabricante` | 3628 (100%) | 1 · 8 · 20 |
| `id_fornecedor` | 3628 (100%) | 1 · 14 · 61 |
| `id_unidade` | 3628 (100%) | 9 · 1 · 44 |
| `id_subcategoria` | 3628 (100%) | 1 |
| `id_empresa` | 3628 (100%) | 1 |
| `pode_desconto` | 3628 (100%) | 'S' |
| `pode_fracionado` | 3628 (100%) | 'N' · 'S' |
| `pode_balanca` | 3628 (100%) | 'N' |
| `pode_lote` | 3628 (100%) | 'N' |
| `pode_comissao` | 3628 (100%) | 'S' |
| `pode_lerpeso` | 3628 (100%) | 'N' |
| `pode_atualizarncm` | 3628 (100%) | 'S' |
| `datahora_cadastro` | 3628 (100%) | '2023-02-07 17:53:20' |
| `datahora_alteracao` | 3628 (100%) | '2023-02-07 17:53:21' · '2023-02-07 17:58:24' · '2023-02-07 17:58:19' |
| `qtd_embalagem` | 3628 (100%) | 1.000 |
| `tipo_produto` | 3628 (100%) | 'PRODUTO' |
| `ativo` | 3628 (100%) | '1' |
| `observacoes` | 3628 (100%) | '\nPRODUTO DE MIGRACAO: 2023-02-07 17:53:39' |
| `rms_med` | 3628 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 3628 (100%) | 'S' |
| `trib_pissaida` | 3628 (100%) | '99' · '53' |
| `trib_cofinssaida` | 3628 (100%) | '99' · '53' |
| `trib_genero` | 3628 (100%) | '00' · '73' · '39' |
| `preco_venda` | 3624 (100%) | 56.050 · 72.000 · 5.350 |
| `preco_compra` | 3603 (99%) | 29.500 · 57.230 · 2.490 |
| `valor_compra` | 3603 (99%) | 29.500 · 57.230 · 2.490 |
| `preco_custo` | 3603 (99%) | 29.500 · 57.230 · 2.490 |
| `margem_lucro` | 3602 (99%) | 90.000 · 25.810 · 114.860 |
| `referencia` | 3420 (94%) | '10035041' · '18752' · '19072' |
| `codigo_barras` | 3253 (90%) | '7898911728624' · '7897144025722' · '7898379890529' |
| `estoque` | 2707 (75%) | 10.000 · 172.000 · 258.000 |
| `origem_produto` | 1101 (30%) | '2' · '5' · '4' |
| `tipo_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |
| `trib_ipisaida` | 2 (0%) | '  ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`
 _(+25)_

### `receber` — 1.916 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1916 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1916 (100%) | 1 |
| `id_cliente` | 1916 (100%) | 58 · 82 · 34 |
| `id_usuario` | 1916 (100%) | 1 |
| `id_cobrador` | 1916 (100%) | 1 |
| `id_vendedor` | 1916 (100%) | 1 |
| `id_operador` | 1916 (100%) | 1 |
| `id_pagamento` | 1916 (100%) | 6 |
| `id_planocontas` | 1916 (100%) | 29 |
| `id_contamovimento` | 1916 (100%) | 1 |
| `id_convenio` | 1916 (100%) | 1 |
| `tipo` | 1916 (100%) | 'FD' |
| `status` | 1916 (100%) | 'CA' |
| `documento` | 1916 (100%) | '00' |
| `n_documento` | 1916 (100%) | '1045' · '1047' · '1069' |
| `lancamento` | 1916 (100%) | '2021-11-20' · '2021-11-22' · '2021-11-23' |
| `emissao` | 1916 (100%) | '2021-11-20 17:33:11' · '2021-11-22 17:33:11' · '2021-11-23 17:33:11' |
| `vencimento` | 1916 (100%) | '2021-11-30' · '2021-11-23' · '2021-12-08' |
| `parcela` | 1916 (100%) | '1/1' |
| `valor_original` | 1916 (100%) | 60.000 · 2252.530 · 48.000 |
| `historico` | 1916 (100%) | 'MIGRACAO REGRA EMPRESARIAL: 2023-02-07 17:33:11' |
| `obs` | 1916 (100%) | 'TITULO: 1045\nPEDIDO: 2471\nDESCRICAO: Titular: maria' · 'TITULO: 1047\nPEDIDO: 2474\nDESCRICAO: Titular: LUCIANO' · 'TITULO: 1069\nPEDIDO: 2502\nDESCRICAO: Titular: CEZAR' |

_Sempre vazias:_ `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `cliente` — 445 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 445 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 445 (100%) | '9' |
| `nome` | 445 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'VANESSA' |
| `ativo` | 445 (100%) | '1' |
| `tipo` | 445 (100%) | 'F' · 'J' |
| `id_pais` | 445 (100%) | 34 |
| `id_estado` | 445 (100%) | 22 · 5 · 19 |
| `id_cidade` | 445 (100%) | 51 · 2177 · 3259 |
| `id_estado2` | 445 (100%) | 22 · 5 · 19 |
| `id_cidade2` | 445 (100%) | 51 · 2177 · 3259 |
| `id_empresa` | 445 (100%) | 1 |
| `sexo_adi` | 445 (100%) | ' ' · 'Feminino' · 'Masculino' |
| `data_cadastro` | 445 (100%) | '2019-09-25' · '2021-08-18' · '2021-08-21' |
| `pode_aprazo` | 445 (100%) | 'S' |
| `pode_cartacobranca` | 445 (100%) | 'S' |
| `tabela_preco` | 445 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 445 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 445 (100%) | '(  )    -    ' |
| `avalista_cpf` | 445 (100%) | '   .   .   -  ' |
| `avalista_fone` | 445 (100%) | '(  )    -    ' |
| `obs` | 443 (100%) | 'FONE: \nFAX: \nMIGRACAO REGRA EMPRESARIAL: 2023-02-07 16:21 |
| `numero` | 416 (93%) | 'SN' · '77' · '777' |
| `cpf_cnpj` | 127 (29%) | '00000000000' · '29604126000157' · '31626457000130' |
| `endereco` | 108 (24%) | 'SALA 1716 PARTE' · 'RUA MIGUEL DE FARIAS' · 'RUA L' |
| `bairro` | 102 (23%) | 'ICARAI' · 'ICARA' · 'LOTEAMENTO TRES COQUEIROS' |
| `cep` | 101 (23%) | '24220008' · '45520000' · '41820021' |
| `razao_social` | 42 (9%) | 'PREAMAR II EMPRENDIMENTOS IMOBILIARIOS' · 'PREAMAR III EMPRENDIMENTOS IMOBILIARIOS' · 'POUSADA KAIMANA' |
| `email_adi` | 20 (4%) | 'lukasdagos@hotmail.com' · 'soraya.f.farah@gmail.com' · 'cleimarleodoro@gmail.com' |
| `ie` | 9 (2%) | '053345875' · '157143045' · '113902428' |
| `rg` | 8 (2%) | '1157887511' · '1219692' · '299871' |
| `estcivil_adi` | 2 (0%) | ' ' |
| `datahora_alteracao` | 2 (0%) | '2022-04-20 10:31:31' |
| `nascimento_adi` | 2 (0%) | '1976-09-22' · '1999-04-12' |

_Sempre vazias:_ `im`, `referencia`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`
 _(+36)_

### `pagar` — 261 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 261 (100%) | 1 · 2 · 3 |
| `id_usuario` | 261 (100%) | 1 |
| `id_empresa` | 261 (100%) | 1 |
| `id_pagamento` | 261 (100%) | 46 |
| `id_planocontas` | 261 (100%) | 108 |
| `id_fornecedor` | 261 (100%) | 26 · 48 · 18 |
| `id_contamovimento` | 261 (100%) | 1 |
| `tipo` | 261 (100%) | 'FP' |
| `status` | 261 (100%) | 'CA' |
| `documento` | 261 (100%) | '00' |
| `lancamento` | 261 (100%) | '2022-09-06' · '2022-09-17' · '2022-09-26' |
| `emissao` | 261 (100%) | '2022-09-06 17:40:46' · '2022-09-17 17:40:46' · '2022-09-26 17:40:46' |
| `vencimento` | 261 (100%) | '2023-02-08' · '2023-03-10' · '2023-02-09' |
| `parcela` | 261 (100%) | '1/1' |
| `valor_original` | 261 (100%) | 1081.310 · 1081.330 · 1119.110 |
| `valor` | 261 (100%) | 1081.310 · 1081.330 · 1119.110 |
| `historico` | 261 (100%) | 'MIGRAÃÃO REGRA GERENCIAL: 2023-02-07 17:40:46' |
| `obs` | 261 (100%) | 'TITULO: 1823\nN ORIGINAL: 820267' · 'TITULO: 1824\nN ORIGINAL: 820267' · 'TITULO: 1910\nN ORIGINAL: 826817' |

_Sempre vazias:_ `numero_nf`, `competencia`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `valor_arec`

### `fornecedor` — 146 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 146 (100%) | 1 · 2 · 3 |
| `id_empresa` | 146 (100%) | 1 |
| `id_estado` | 146 (100%) | 14 · 5 · 25 |
| `id_cidade` | 146 (100%) | 184 · 2177 · 2202 |
| `tipo` | 146 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 146 (100%) | 'SEL' · 'Outros' |
| `nome` | 146 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FABIANO SENA VIEIRA' |
| `fone` | 146 (100%) | '(  )    -    ' |
| `fax` | 146 (100%) | '(  )    -    ' |
| `ativo` | 146 (100%) | '1' |
| `obs` | 144 (99%) | 'TEL: \nFAX: \nCONTATO: \nMIGRACAO REGRA GERENCIAL: 2023-02- · 'TEL: 73 36163999\nFAX: \nCONTATO: \nMIGRACAO REGRA GERENCIA |
| `cnpj_cpf` | 79 (54%) | '00.000.000/0000-00' · '055152240006' · '10.565.452/0001-80' |
| `razao_social` | 77 (53%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'ALUMIFER ALUMINIO E FERROS LTDA' |
| `cep` | 77 (53%) | '45520000' · '45611000' · '49170000' |
| `bairro` | 72 (49%) | 'SEM BAIRRO' · 'NOVA ITABUNAÂ ' · 'ZONA RURAL' |
| `endereco` | 72 (49%) | 'AVENIDA IBICARAI' · 'FAZ BRANDAO,' · 'AVENIDA IBICARAI,' |
| `ie` | 67 (46%) | '114599533' · '270605606' · '55604523' |
| `numero` | 60 (41%) | 'S N' · '3532' · 'SN' |

_Sempre vazias:_ `id_planocontas`, `email_site`

### `unidade` — 56 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 56 (100%) | 1 · 2 · 3 |
| `descricao` | 56 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 56 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 56 (100%) | '2022-04-20 10:31:31' · '2023-02-07 13:53:49' |
| `ativo` | 56 (100%) | '1' |
| `nome` | 21 (38%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `fabricante` — 29 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 29 (100%) | 1 · 2 · 3 |
| `nome` | 29 (100%) | 'PADRAO' · 'AGUIA' · 'AMANCO' |
| `datahora_alteracao` | 29 (100%) | '2022-04-20 10:31:31' · '2023-02-07 13:54:00' |
| `ativo` | 29 (100%) | '1' |

### `grupotributacao` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 9 (100%) | 'PA' · 'BA' |
| `id_estado` | 9 (100%) | 14 · 5 |
| `id_ncm` | 9 (100%) | 1 |
| `id_cst` | 9 (100%) | 14 · 21 |
| `id_cfop` | 9 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 9 (100%) | 414 |
| `id_cfop_devolucao` | 9 (100%) | 23 |
| `id_cfop_transferencia` | 9 (100%) | 311 |
| `ncm` | 9 (100%) | '00000000' |
| `pis_saida` | 9 (100%) | '07' · '99' · '53' |
| `cofins_saida` | 9 (100%) | '07' · '99' · '53' |
| `ativo` | 9 (100%) | '1' |
| `genero` | 8 (89%) | '00' · '82' · '84' |
| `icms_observacao_fiscal` | 8 (89%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 6 (67%) | '1' · '2' · '3' |

_Sempre vazias:_ `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `categoria` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'PADRAO' · 'ELETRODOMESTICOS' · 'ELETRONICOS' |
| `datahora_alteracao` | 4 (100%) | '2022-04-20 10:31:31' · '2023-02-07 13:54:10' |
| `ativo` | 4 (100%) | 1 |

_Sempre vazias:_ `comissao`

