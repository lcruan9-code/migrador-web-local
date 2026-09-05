# Gabarito — Sigecomplus

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `sigecomplus` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SIGECOMPLUS` |
| Script de mapeamento | `1 - SCRIPT BANCO LOCAL.txt` |
| Script de mapeamento | `1 - SCRIPT BANCO PDV.txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - OBS BANCO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 29.405 |
| `ajusteestoque` | 15.207 |
| `estoque` | 15.207 |
| `estoquesaldo` | 15.207 |
| `ncm` | 10.504 |
| `cest` | 1.232 |
| `fornecedor` | 315 |
| `cliente` | 277 |
| `categoria` | 83 |
| `unidade` | 40 |
| `grupotributacao` | 4 |
| **TOTAL** | **87.481** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 29.405 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 29405 (100%) | 41 · 54 · 56 |
| `nome` | 29405 (100%) | 'DESINFETANTE MINUANO' · 'DETERGENTE LIMPOL COCO 500ML' · 'DETERGENTE LIMPOL NEUTRO 500 ML' |
| `id_grupotributacao` | 29405 (100%) | 4 · 3 · 2 |
| `id_categoria` | 29405 (100%) | 56 · 22 · 33 |
| `id_cfop` | 29405 (100%) | 355 · 289 |
| `id_cst` | 29405 (100%) | 21 · 20 · 14 |
| `id_ncm` | 29405 (100%) | 418 · 457 · 425 |
| `id_cest` | 29405 (100%) | 1 · 117 · 139 |
| `id_fabricante` | 29405 (100%) | 1 |
| `id_fornecedor` | 29405 (100%) | 1 |
| `id_unidade` | 29405 (100%) | 1 · 39 · 16 |
| `id_subcategoria` | 29405 (100%) | 1 |
| `id_empresa` | 29405 (100%) | 1 |
| `pode_desconto` | 29405 (100%) | 'S' |
| `pode_fracionado` | 29405 (100%) | 'N' · 'S' |
| `pode_balanca` | 29405 (100%) | 'N' · 'S' |
| `pode_lote` | 29405 (100%) | 'N' |
| `pode_comissao` | 29405 (100%) | 'S' |
| `pode_lerpeso` | 29405 (100%) | 'N' |
| `pode_atualizarncm` | 29405 (100%) | 'S' |
| `datahora_cadastro` | 29405 (100%) | '2023-06-01 11:56:31' |
| `datahora_alteracao` | 29405 (100%) | '2023-06-01 12:07:14' · '2023-06-01 11:56:33' · '2023-06-01 12:10:08' |
| `qtd_embalagem` | 29405 (100%) | 1.000 |
| `tipo_produto` | 29405 (100%) | 'PRODUTO' |
| `observacoes` | 29405 (100%) | '\nPRODUTO DE MIGRACAO: 2023-06-01 11:58:38' |
| `rms_med` | 29405 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 29405 (100%) | 'S' |
| `trib_pissaida` | 29405 (100%) | '99' |
| `trib_cofinssaida` | 29405 (100%) | '99' |
| `trib_genero` | 29405 (100%) | '34' · '38' · '32' |
| `ativo` | 29398 (100%) | '1' |
| `preco_venda` | 29255 (99%) | 5.490 · 3.990 · 2.990 |
| `preco_compra` | 28928 (98%) | 3.300 · 2.680 · 1.890 |
| `valor_compra` | 28928 (98%) | 3.300 · 2.680 · 1.890 |
| `preco_custo` | 28928 (98%) | 3.300 · 2.680 · 1.890 |
| `margem_lucro` | 28021 (95%) | 66.360 · 48.880 · 58.200 |
| `codigo_barras` | 27764 (94%) | '7891022101492' · '7891022640007' · '7891022638004' |
| `custo_medio` | 16156 (55%) | 3.300 · 2.680 · 1.890 |
| `estoque` | 15207 (52%) | 2.000 · 24.000 · 23.000 |
| `referencia` | 4057 (14%) | 'RECOL' · 'ECOACRE' · 'DISDAL' |
| `codigo` | 1640 (6%) | '789764130043' · '20' · '2187' |
| `preco_venda2` | 107 (0%) | 43.000 · 3.990 · 138.000 |
| `margem_lucro2` | 98 (0%) | 22.860 · 54.650 · 69.010 |
| `preco_venda3` | 18 (0%) | 39.000 · 6.500 · 118.000 |
| `margem_lucro3` | 18 (0%) | 11.430 · 20.370 · 7.000 |
| `tipo_med` | 4 (0%) | ' ' |
| `linha_med` | 4 (0%) | ' ' |
| `portaria_med` | 4 (0%) | ' ' |
| `med_classeterapeutica` | 4 (0%) | ' ' |
| `med_unidademedida` | 4 (0%) | ' ' |
| `med_usoprolongado` | 4 (0%) | ' ' |
| `trib_ipisaida` | 4 (0%) | '  ' |
| `peso_liquido` | 1 (0%) | 250.000 |
| `peso_bruto` | 1 (0%) | 7832.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `margem_ideal`, `desconto_max`, `qtd_minimapv2`, `desconto_max2`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`
 _(+19)_

### `ajusteestoque` — 15.207 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15207 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15207 (100%) | 1 |
| `id_localestoque` | 15207 (100%) | 1 |
| `id_produto` | 15207 (100%) | 41 · 54 · 56 |
| `id_usuario` | 15207 (100%) | 1 |
| `estoque_desejado` | 15207 (100%) | 2.000 · 24.000 · 23.000 |
| `diferenca` | 15207 (100%) | 2.000 · 24.000 · 23.000 |
| `data_hora` | 15207 (100%) | '2023-06-01 11:59:30' |
| `obs` | 15207 (100%) | 'MIGRACAO' |
| `status` | 15207 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 15.207 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15207 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15207 (100%) | 1 |
| `id_localestoque` | 15207 (100%) | 1 |
| `id_controle` | 15207 (100%) | 1 · 2 · 3 |
| `id_produto` | 15207 (100%) | 41 · 54 · 56 |
| `quantidade` | 15207 (100%) | 2.000 · 24.000 · 23.000 |
| `data_hora` | 15207 (100%) | '2023-06-01 11:59:30' |
| `operacao` | 15207 (100%) | 'E' |
| `tipo` | 15207 (100%) | 'AE' |
| `descricao_tipo` | 15207 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 15207 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 15.207 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15207 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15207 (100%) | 1 |
| `id_produto` | 15207 (100%) | 41 · 54 · 56 |
| `id_localestoque` | 15207 (100%) | 1 |
| `quantidade` | 15207 (100%) | 2.000 · 24.000 · 23.000 |
| `datahora_alteracao` | 15207 (100%) | '2023-06-01 11:59:30' |

### `ncm` — 10.504 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10504 (100%) | 1 · 2 · 3 |
| `codigo` | 10504 (100%) | '00000000' · '02012010' · '02013000' |
| `ativo` | 10504 (100%) | '1' |
| `vigenciainicio` | 10443 (99%) | '2022-11-20' |
| `vigenciafim` | 10443 (99%) | '2023-01-31' |
| `chave` | 10443 (99%) | 'BEA5CD' |
| `versao` | 10443 (99%) | '22.2.G' |
| `aliquota_estadual` | 10442 (99%) | 7.000 · 17.000 · 25.000 |
| `aliquota_nacional` | 10439 (99%) | 4.200 · 13.450 · 15.180 |
| `aliquota_internacional` | 10439 (99%) | 6.200 · 19.520 · 20.270 |
| `descricao` | 9346 (89%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `cest` — 1.232 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1232 (100%) | 1 · 2 · 3 |
| `cest` | 1232 (100%) | '0000000' · '0106500' · '0109000' |
| `ncm` | 1232 (100%) | '00000000' · '853530' · '39191000' |
| `descricao` | 1218 (99%) | 'PADRAO' · 'Interruptores e seccionadores e comutadores' · 'Fitas, tiras, adesivos, autocolantes, de plastico, refletor |

### `fornecedor` — 315 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 315 (100%) | 1 · 2 · 3 |
| `id_empresa` | 315 (100%) | 1 |
| `id_estado` | 315 (100%) | 14 · 3 · 9 |
| `id_cidade` | 315 (100%) | 184 · 45 · 40 |
| `tipo` | 315 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 315 (100%) | 'SEL' · 'Outros' |
| `nome` | 315 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'S A SATURNINO E CIA LTDA EPP' |
| `fone` | 315 (100%) | '(  )    -    ' |
| `fax` | 315 (100%) | '(  )    -    ' |
| `ativo` | 315 (100%) | '1' |
| `obs` | 313 (99%) | 'CONTATO: S A SATURNINO E CIA LTDA\nFONE: 6832341291\nFAX: \ · 'CONTATO: TAKIGAWA COMERCIO DE FRIOS\nFONE: 6833025000\nFAX: · 'CONTATO: KARINA RBR\nFONE: 6832125000\nFAX: \nOBS: \nMIGRAC |
| `endereco` | 243 (77%) | 'AV AMAZONAS' · 'ESTRADA DO AVIARIO' · 'RODOVIA AC-10 - DE 1001/1002 AO FIM' |
| `cep` | 228 (72%) | '69934000' · '69900830' · '69921282' |
| `bairro` | 211 (67%) | 'SEM BAIRRO' · 'LIBERDADE' · 'AVIARIO' |
| `cnpj_cpf` | 207 (66%) | '00.000.000/0000-00' · '12.918.506/0003-25' · '05.375.779/0001-43' |
| `razao_social` | 185 (59%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'S A SATURNINO E CIA LTDA EPP' |
| `ie` | 138 (44%) | '0102761100299' · '0100071500134' · '0100095200122' |
| `email_site` | 18 (6%) | '-' · 'VASCONCELOSFRANCIMARA@GMAIL.COM' · 'CEZARKING2009@HOTMAIL.COM' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `cliente` — 277 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 277 (100%) | 1 · 2 · 3 |
| `cpf_cnpj` | 277 (100%) | '00000000000' · '69871116268' · '30776600249' |
| `ie_indicador` | 277 (100%) | '9' |
| `nome` | 277 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MARCOS AURELIO DE AMORIM MAIA' |
| `ativo` | 277 (100%) | '1' |
| `tipo` | 277 (100%) | 'F' · 'J' |
| `id_pais` | 277 (100%) | 34 |
| `id_estado` | 277 (100%) | 22 · 3 · 11 |
| `id_cidade` | 277 (100%) | 51 · 46 · 40 |
| `id_estado2` | 277 (100%) | 22 · 3 · 11 |
| `id_cidade2` | 277 (100%) | 51 · 46 · 40 |
| `id_empresa` | 277 (100%) | 1 |
| `data_cadastro` | 277 (100%) | '2019-09-25' · '2018-06-13' · '2018-07-04' |
| `pode_aprazo` | 277 (100%) | 'S' |
| `pode_cartacobranca` | 277 (100%) | 'S' |
| `tabela_preco` | 277 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 277 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 277 (100%) | '(  )    -    ' |
| `numero` | 275 (99%) | 'SN' · '401' · 'S N' |
| `obs` | 275 (99%) | 'FONE-1: \nFONE-2: \nFONE-3: \nMIGRACAO SIGECOMPLUS: 2023-06 |
| `avalista_cpf` | 274 (99%) | '   .   .   -  ' |
| `avalista_fone` | 274 (99%) | '(  )    -    ' |
| `mae_adi` | 272 (98%) | 'IRENE SOARES MAIA' · 'TEREZA DE JESUS CARVALHO BEZERRA' · 'FRANCISCA CHAGAS GOMES' |
| `nascimento_adi` | 272 (98%) | '1980-04-13' · '1967-07-15' · '1988-08-05' |
| `endereco` | 269 (97%) | 'RAMAL CALAFATE' · 'ASSENTAMENTO TUPA LOTE 62' · 'RUA CHICO MENDES' |
| `apelido_adi` | 261 (94%) | 'MARQUINHOS' · 'RIC0' · 'JAIR' |
| `cep` | 237 (86%) | '6993000' · '69930000' · '6930000' |
| `rg` | 234 (84%) | '356548' · '173813' · '10248943' |
| `pai_adi` | 229 (83%) | 'AURELIO AMORIM MAIA' · 'JOSE EDUARDO BEZERRA' · 'JOSEMAR ALVES' |
| `limite_credito` | 221 (80%) | 600.000 · 1000.000 · 300.000 |
| `bairro` | 200 (72%) | 'BAIRRO' · 'ZONA RURAL' · 'SIBERIA' |
| `referencia` | 165 (60%) | 'TUPA' · 'COLONIA PLANALTO' · 'RAMAL ALEGRIA KM 07' |
| `razao_social` | 13 (5%) | 'L S VASCONCELOS COSTA' · 'ASSOCIACAO DOS MORADORES DO BAIRRO SIBERIA' · 'SINDICATO DOS TRABALHADORES E TRABALHADORAS RURAIS' |
| `ie` | 10 (4%) | '0105668500171' · '00000' · '0102076500104' |
| `sexo_adi` | 6 (2%) | ' ' |
| `estcivil_adi` | 6 (2%) | ' ' |
| `datahora_alteracao` | 6 (2%) | '2022-04-20 10:31:31' · '2023-06-01 12:06:24' · '2023-06-01 12:06:18' |
| `email_adi` | 1 (0%) | 'leandromaiavasconcelos@gmail.com' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`
 _(+31)_

### `categoria` — 83 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 83 (100%) | 1 · 2 · 3 |
| `nome` | 83 (100%) | 'PADRAO' · 'ACOUGUE' · 'ADOCANTES' |
| `datahora_alteracao` | 83 (100%) | '2022-04-20 10:31:31' · '2023-06-01 08:53:39' |
| `ativo` | 83 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 40 (100%) | '2022-04-20 10:31:31' · '2023-06-01 09:08:54' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 21 (52%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 400  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' · 'AC' |
| `id_estado` | 4 (100%) | 14 · 3 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 20 · 21 |
| `id_cfop` | 4 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '19' · '22' · '34' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

