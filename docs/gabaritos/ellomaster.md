# Gabarito — ELLO Master

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `ellomaster` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ELLO_MASTER` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `4 - OBS.txt` |
| Script de mapeamento | `LicenseKey.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 44.564 |
| `ajusteestoque` | 36.104 |
| `estoque` | 36.104 |
| `estoquesaldo` | 36.104 |
| `ncm` | 10.546 |
| `cest` | 1.250 |
| `fornecedor` | 209 |
| `subcategoria` | 152 |
| `unidade` | 144 |
| `cliente` | 56 |
| `grupotributacao` | 10 |
| `categoria` | 5 |
| **TOTAL** | **165.248** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 44.564 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 44564 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 44564 (100%) | '000001' · '000002' · '000003' |
| `nome` | 44564 (100%) | 'QUEIJO RICOTA FRESCA' · 'QUEIJO MUSSARELA FAZ BEM' · 'QUEIJO MUSSARELA DAVACA 1KG' |
| `descricao` | 44564 (100%) | 'QUEIJO RICOTA FRESCA' · 'QUEIJO MUSSARELA FAZ BEM' · 'QUEIJO MUSSARELA DAVACA 1KG' |
| `id_grupotributacao` | 44564 (100%) | 3 · 8 · 2 |
| `id_categoria` | 44564 (100%) | 3 · 4 · 5 |
| `id_cfop` | 44564 (100%) | 289 · 355 |
| `id_cst` | 44564 (100%) | 14 · 21 · 13 |
| `id_ncm` | 44564 (100%) | 73 · 75 · 78 |
| `id_cest` | 44564 (100%) | 1 |
| `id_fabricante` | 44564 (100%) | 1 |
| `id_fornecedor` | 44564 (100%) | 9 · 1 · 29 |
| `id_unidade` | 44564 (100%) | 9 · 1 · 10 |
| `id_subcategoria` | 44564 (100%) | 1 |
| `id_empresa` | 44564 (100%) | 1 |
| `pode_desconto` | 44564 (100%) | 'S' |
| `pode_fracionado` | 44564 (100%) | 'S' · 'N' |
| `pode_balanca` | 44564 (100%) | 'S' · 'N' |
| `pode_lote` | 44564 (100%) | 'N' |
| `pode_comissao` | 44564 (100%) | 'S' |
| `pode_lerpeso` | 44564 (100%) | 'N' |
| `pode_atualizarncm` | 44564 (100%) | 'S' |
| `datahora_cadastro` | 44564 (100%) | '2015-12-09 16:04:47' · '2023-11-27 16:04:47' · '2016-08-17 16:04:47' |
| `datahora_alteracao` | 44564 (100%) | '2023-11-27 16:05:36' · '2023-11-27 16:29:21' |
| `qtd_embalagem` | 44564 (100%) | 1.000 |
| `tipo_produto` | 44564 (100%) | 'PRODUTO' |
| `ativo` | 44564 (100%) | '1' |
| `observacoes` | 44564 (100%) | '\nPRODUTO DE MIGRACAO: 2023-11-27 16:16:18' |
| `rms_med` | 44564 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 44564 (100%) | 'S' |
| `trib_pissaida` | 44564 (100%) | '07' |
| `trib_cofinssaida` | 44564 (100%) | '07' |
| `trib_genero` | 44564 (100%) | '04' · '16' · '08' |
| `preco_venda` | 44178 (99%) | 27.500 · 41.900 · 44.900 |
| `codigo_barras` | 38427 (86%) | '7898406300212' · '7896094905429' · '7896215300591' |
| `estoque` | 36104 (81%) | 180.819 · 367.869 · 1166.000 |
| `preco_compra` | 29078 (65%) | 17.784 · 18.135 · 0.100 |
| `valor_compra` | 29078 (65%) | 17.784 · 18.135 · 0.100 |
| `preco_custo` | 29078 (65%) | 17.784 · 18.135 · 0.100 |
| `margem_lucro` | 26893 (60%) | 135.610 · 147.590 · 34900.000 |
| `custo_medio` | 17068 (38%) | 9.879 · 18.801 · 3.240 |
| `referencia` | 524 (1%) | '650240012747' · '6808040000301' · '791109854341' |
| `origem_produto` | 111 (0%) | '1' · '2' · '5' |
| `preco_venda2` | 14 (0%) | 3.000 · 18.750 · 4.100 |
| `margem_lucro2` | 6 (0%) | 124.220 · 40.240 · 32.820 |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |
| `comissao` | 1 (0%) | 6.000 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`
 _(+26)_

### `ajusteestoque` — 36.104 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36104 (100%) | 1 · 2 · 3 |
| `id_empresa` | 36104 (100%) | 1 |
| `id_localestoque` | 36104 (100%) | 1 |
| `id_produto` | 36104 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 36104 (100%) | 1 |
| `estoque_desejado` | 36104 (100%) | 180.819 · 367.869 · 1166.000 |
| `diferenca` | 36104 (100%) | 180.819 · 367.869 · 1166.000 |
| `data_hora` | 36104 (100%) | '2023-11-27 16:16:33' |
| `obs` | 36104 (100%) | 'MIGRACAO' |
| `status` | 36104 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 36.104 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36104 (100%) | 1 · 2 · 3 |
| `id_empresa` | 36104 (100%) | 1 |
| `id_localestoque` | 36104 (100%) | 1 |
| `id_controle` | 36104 (100%) | 1 · 2 · 3 |
| `id_produto` | 36104 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 36104 (100%) | 180.819 · 367.869 · 1166.000 |
| `data_hora` | 36104 (100%) | '2023-11-27 16:16:33' |
| `operacao` | 36104 (100%) | 'E' |
| `tipo` | 36104 (100%) | 'AE' |
| `descricao_tipo` | 36104 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 36104 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 36.104 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36104 (100%) | 1 · 2 · 3 |
| `id_empresa` | 36104 (100%) | 1 |
| `id_produto` | 36104 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 36104 (100%) | 1 |
| `quantidade` | 36104 (100%) | 180.819 · 367.869 · 1166.000 |
| `datahora_alteracao` | 36104 (100%) | '2023-11-27 16:16:34' |

### `ncm` — 10.546 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10546 (100%) | 1 · 2 · 3 |
| `codigo` | 10546 (100%) | '00000000' · '01022110' · '01051500' |
| `ativo` | 10546 (100%) | '1' |
| `aliquota_estadual` | 10458 (99%) | 28.000 · 19.000 · 12.000 |
| `vigenciainicio` | 10458 (99%) | '2023-08-20' |
| `vigenciafim` | 10458 (99%) | '2023-09-30' |
| `chave` | 10458 (99%) | '87CDAB' |
| `versao` | 10458 (99%) | '23.2.C' |
| `aliquota_nacional` | 10454 (99%) | 7.850 · 13.450 · 14.440 |
| `aliquota_internacional` | 10454 (99%) | 9.850 · 15.450 · 16.430 |
| `descricao` | 9353 (89%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '02' · '01' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.250 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1250 (100%) | 1 · 2 · 3 |
| `cest` | 1250 (100%) | '0000000' · '0200100' · '1101100' |
| `ncm` | 1250 (100%) | '00000000' · '2205' · '73231000' |
| `descricao` | 1250 (100%) | 'PADRAO' · 'Aperitivos, amargos, bitter e similares' · 'Esponjas e palhas de aao; esponjas para limpeza, polimento  |

### `fornecedor` — 209 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 209 (100%) | 1 · 2 · 3 |
| `id_empresa` | 209 (100%) | 1 |
| `id_estado` | 209 (100%) | 14 · 5 · 11 |
| `id_cidade` | 209 (100%) | 184 · 2082 · 1925 |
| `tipo` | 209 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 209 (100%) | 'SEL' · 'Outros' |
| `nome` | 209 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'S/FORNECEDOR' |
| `fone` | 209 (100%) | '(  )     -   ' · '(  )     -    ' |
| `fax` | 209 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 209 (100%) | '1' |
| `razao_social` | 208 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'JBS COMERCIO REPRESENTACOES TRANSPORTE LTDA' |
| `cnpj_cpf` | 208 (100%) | '00.000.000/0000-00' · '40.629.404/0001-63' · '75.315.333/0124-68' |
| `bairro` | 208 (100%) | 'SEM BAIRRO' · 'CENTRO' · 'SOBRADINHO' |
| `obs` | 207 (99%) | 'FONE:  \nFAX:  \n\nMIGRACAO ELLO MASTER:  2023-11-27 15:51: · 'FONE:  7532510122\nFAX:  \n\nMIGRACAO ELLO MASTER:  2023-11 |
| `ie` | 206 (99%) | '026325778' · '89458114' · '077862210' |
| `endereco` | 206 (99%) | 'AVENIDA GETULIO VARGAS' · 'EDUARDO FROES DA MOTA' · 'QUADRA IG DISF' |
| `cep` | 205 (98%) | '46880000' · '44021215' · '48908000' |

_Sempre vazias:_ `id_planocontas`, `numero`, `email_site`

### `subcategoria` — 152 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 152 (100%) | 1 · 2 · 3 |
| `id_categoria` | 152 (100%) | 1 |
| `nome` | 152 (100%) | 'PADRAO' · 'ABRACADEIRAS' · 'ACOPLAMENTO COL.' |
| `datahora_alteracao` | 152 (100%) | '2023-07-06 09:38:33' · '2023-11-27 10:58:56' |
| `ativo` | 152 (100%) | 1 |

### `unidade` — 144 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 144 (100%) | 1 · 2 · 3 |
| `descricao` | 144 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 144 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 144 (100%) | '2023-07-06 09:38:33' · '2023-11-27 15:40:37' |
| `ativo` | 144 (100%) | '1' |
| `nome` | 21 (15%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 56 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 56 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 56 (100%) | '00000000000' · '12122065000199' · '92880720397' |
| `ie_indicador` | 56 (100%) | '9' · '1' |
| `nome` | 56 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'PREFEITURA DE ZE DOCA' |
| `numero` | 56 (100%) | 'SN' · 'S/N' · '550' |
| `ativo` | 56 (100%) | '1' |
| `tipo` | 56 (100%) | 'F' · 'J' |
| `id_pais` | 56 (100%) | 34 |
| `id_estado` | 56 (100%) | 22 · 10 · 24 |
| `id_cidade` | 56 (100%) | 51 · 545 · 3896 |
| `id_estado2` | 56 (100%) | 22 · 10 · 24 |
| `id_cidade2` | 56 (100%) | 51 · 545 · 3896 |
| `id_empresa` | 56 (100%) | 1 |
| `sexo_adi` | 56 (100%) | ' ' · 'Feminino' · 'Masculino' |
| `data_cadastro` | 56 (100%) | '2019-09-25' · '2018-07-09' · '2018-07-18' |
| `pode_aprazo` | 56 (100%) | 'S' |
| `pode_cartacobranca` | 56 (100%) | 'S' |
| `tabela_preco` | 56 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 56 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 56 (100%) | '(  )    -    ' |
| `endereco` | 54 (96%) | 'AV MILITAR' · 'R. AXIXÃ' · 'R. SANTO ALEXANDRE' |
| `cep` | 54 (96%) | '65365000' · '03542100' · '65272000' |
| `bairro` | 54 (96%) | 'VILA DO BEC' · 'VILA BARROSO' · 'VILA GUILHERMINA' |
| `limite_credito` | 54 (96%) | 20000.000 · 241.000 · 1000.000 |
| `obs` | 54 (96%) | 'CEL-1: \nCEL-2: \nMIGRADO: 2023-11-27' · 'CEL-1: 9881742504\nCEL-2: \nMIGRADO: 2023-11-27' · 'CEL-1: \nCEL-2: 9836553641\nMIGRADO: 2023-11-27' |
| `nascimento_adi` | 54 (96%) | '1988-06-13' · '1981-07-16' · '1966-11-28' |
| `numero_cartao` | 54 (96%) | '1' · '2' · '3' |
| `avalista_cpf` | 52 (93%) | '   .   .   -  ' |
| `avalista_fone` | 52 (93%) | '(  )    -    ' |
| `razao_social` | 30 (54%) | 'MUNICIPIO DE ZE DOCA' · 'ASSOCIAÃÃO BRASILEIRA DE EDUCADORES LASSALISTAS' · 'MARANHÃO MOTOS ZÃ DOCA LTDA' |
| `email_adi` | 20 (36%) | 'associacao.kaapor@gmail.com' · 'contabilidade.abelsp@lasalle.org.br' · 'assis@mourama.com.br' |
| `ie` | 18 (32%) | '122132696' · '123187940' · '122294769' |
| `rg` | 9 (16%) | '0129068119995' · '0692254820191' · '0641884920178' |
| `referencia` | 7 (12%) | 'CASA' · 'CONDOMINIO DA CAIXA' · 'ANEXO A PREFEITURA' |
| `orgao` | 7 (12%) | 'SSP' |
| `estcivil_adi` | 6 (11%) | ' ' |
| `datahora_alteracao` | 6 (11%) | '2023-07-06 09:38:33' · '2023-11-27 11:12:35' · '2023-11-27 11:12:30' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`
 _(+32)_

### `grupotributacao` — 10 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10 (100%) | 1 · 2 · 3 |
| `nome` | 10 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 10 (100%) | 'PA' · 'BA' |
| `id_estado` | 10 (100%) | 14 · 5 |
| `id_ncm` | 10 (100%) | 1 |
| `id_cst` | 10 (100%) | 14 · 13 · 17 |
| `id_cfop` | 10 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 10 (100%) | 414 |
| `id_cfop_devolucao` | 10 (100%) | 23 |
| `id_cfop_transferencia` | 10 (100%) | 311 |
| `ncm` | 10 (100%) | '00000000' |
| `pis_saida` | 10 (100%) | '07' |
| `cofins_saida` | 10 (100%) | '07' |
| `datahora_alteracao` | 10 (100%) | '2023-07-06 09:38:33' · '2023-11-27 16:23:25' |
| `ativo` | 10 (100%) | '1' |
| `genero` | 9 (90%) | '20' · '04' · '29' |
| `icms_observacao_fiscal` | 9 (90%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 5 (50%) | '1' · '2' · '5' |
| `ipi_cst` | 1 (10%) | '53' |
| `ipi_codigo_enquadramento` | 1 (10%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `categoria` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'PADRAO' · 'ELETRODOMESTICOS' · 'FRIOS' |
| `pode_gourmet` | 5 (100%) | 'SIM' |
| `datahora_alteracao` | 5 (100%) | '2023-07-06 09:38:33' · '2023-11-27 15:39:17' |
| `ativo` | 5 (100%) | 1 |

_Sempre vazias:_ `comissao`

