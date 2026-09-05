# Gabarito — SETA Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `setasistemas` |
| Grupo / origem | postgres |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\SETA SISTEMAS` |
| Script de mapeamento | `1 - SCRIPT.txt` |
| Script de mapeamento | `2 - OBS DE CONVERSAO.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 15.414 |
| `ncm` | 10.463 |
| `ajusteestoque` | 9.682 |
| `estoquesaldo` | 9.682 |
| `estoque` | 9.682 |
| `receber` | 2.430 |
| `cliente` | 1.878 |
| `pagar` | 1.588 |
| `cest` | 1.206 |
| `fabricante` | 173 |
| `fornecedor` | 158 |
| `subcategoria` | 48 |
| `unidade` | 38 |
| `categoria` | 9 |
| `grupotributacao` | 5 |
| **TOTAL** | **62.456** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 15.414 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15414 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 15414 (100%) | '000002' · '000003' · '000004' |
| `nome` | 15414 (100%) | 'PRODUTO GENERICO' · 'TRAVESSEIRO FOFUCHO SILICONADO' · 'CAPA PROTETORA IMPERMEAVEL 200 FIOS' |
| `id_grupotributacao` | 15414 (100%) | 2 · 5 · 4 |
| `id_categoria` | 15414 (100%) | 7 · 4 · 2 |
| `id_cfop` | 15414 (100%) | 289 |
| `id_cst` | 15414 (100%) | 15 |
| `id_ncm` | 15414 (100%) | 159 · 167 · 143 |
| `id_cest` | 15414 (100%) | 18 · 17 · 15 |
| `id_fabricante` | 15414 (100%) | 164 · 90 · 115 |
| `id_fornecedor` | 15414 (100%) | 69 · 4 · 128 |
| `id_unidade` | 15414 (100%) | 1 · 38 · 4 |
| `id_subcategoria` | 15414 (100%) | 19 · 47 · 18 |
| `id_empresa` | 15414 (100%) | 1 |
| `pode_desconto` | 15414 (100%) | 'S' |
| `pode_fracionado` | 15414 (100%) | 'N' |
| `pode_balanca` | 15414 (100%) | 'N' |
| `pode_lote` | 15414 (100%) | 'N' |
| `pode_comissao` | 15414 (100%) | 'S' |
| `pode_lerpeso` | 15414 (100%) | 'N' |
| `pode_atualizarncm` | 15414 (100%) | 'S' |
| `datahora_cadastro` | 15414 (100%) | '2019-01-14 11:44:39' · '2019-02-14 11:44:39' · '2019-02-15 11:44:39' |
| `datahora_alteracao` | 15414 (100%) | '2024-01-16 11:55:24' · '2024-01-16 12:02:37' |
| `qtd_embalagem` | 15414 (100%) | 1.000 |
| `tipo_produto` | 15414 (100%) | 'PRODUTO' |
| `ativo` | 15414 (100%) | '1' |
| `observacoes` | 15414 (100%) | '\nPRODUTO DE MIGRACAO: 2024-01-16 11:57:05' |
| `rms_med` | 15414 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 15414 (100%) | 'S' |
| `trib_pissaida` | 15414 (100%) | '07' |
| `trib_cofinssaida` | 15414 (100%) | '07' |
| `trib_genero` | 15414 (100%) | '63' · '94' · '61' |
| `descricao` | 15412 (100%) | 'DIVERSOS - UNICA' · 'BRANCO - UNICA' · 'COLORIDO - UNICA' |
| `preco_compra` | 15397 (100%) | 59.900 · 25.100 · 11.500 |
| `valor_compra` | 15397 (100%) | 59.900 · 25.100 · 11.500 |
| `preco_custo` | 15397 (100%) | 59.900 · 25.100 · 11.500 |
| `preco_venda` | 15385 (100%) | 55.900 · 23.900 · 51.900 |
| `margem_lucro` | 15371 (100%) | 122.710 · 107.830 · 161.330 |
| `referencia` | 13952 (91%) | '1' · '10' · '11' |
| `codigo_barras` | 13286 (86%) | '2000000280561' · '2000000001029' · '2000000001043' |
| `estoque` | 9682 (63%) | 5.000 · 10.000 · 7.000 |
| `preco_antigo` | 220 (1%) | 36.900 · 38.900 · 32.900 |
| `origem_produto` | 166 (1%) | '5' · '3' · '1' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_ipisaida` | 1 (0%) | '  ' |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`
 _(+31)_

### `ncm` — 10.463 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10463 (100%) | 1 · 2 · 3 |
| `codigo` | 10463 (100%) | '00000000' · '01019000' · '04072100' |
| `ativo` | 10463 (100%) | '1' |
| `aliquota_estadual` | 10458 (100%) | 19.000 · 12.000 · 7.000 |
| `vigenciainicio` | 10458 (100%) | '2023-11-20' |
| `vigenciafim` | 10458 (100%) | '2024-01-31' |
| `chave` | 10458 (100%) | '2A4940' |
| `versao` | 10458 (100%) | '23.2.F' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 13.450 · 26.140 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 16.480 · 17.440 |
| `descricao` | 10293 (98%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 482 (5%) | '00' · '02' · '01' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 9.682 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9682 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9682 (100%) | 1 |
| `id_localestoque` | 9682 (100%) | 1 |
| `id_produto` | 9682 (100%) | 100001 · 100003 · 100006 |
| `id_usuario` | 9682 (100%) | 1 |
| `estoque_desejado` | 9682 (100%) | 5.000 · 10.000 · 7.000 |
| `diferenca` | 9682 (100%) | 5.000 · 10.000 · 7.000 |
| `data_hora` | 9682 (100%) | '2024-01-16 11:58:23' |
| `obs` | 9682 (100%) | 'MIGRACAO' |
| `status` | 9682 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoquesaldo` — 9.682 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9682 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9682 (100%) | 1 |
| `id_produto` | 9682 (100%) | 100001 · 100003 · 100006 |
| `id_localestoque` | 9682 (100%) | 1 |
| `quantidade` | 9682 (100%) | 5.000 · 10.000 · 7.000 |
| `datahora_alteracao` | 9682 (100%) | '2024-01-16 11:58:23' |

### `estoque` — 9.682 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9682 (100%) | 1 · 2 · 3 |
| `id_empresa` | 9682 (100%) | 1 |
| `id_localestoque` | 9682 (100%) | 1 |
| `id_controle` | 9682 (100%) | 1 · 2 · 3 |
| `id_produto` | 9682 (100%) | 100001 · 100003 · 100006 |
| `quantidade` | 9682 (100%) | 5.000 · 10.000 · 7.000 |
| `data_hora` | 9682 (100%) | '2024-01-16 11:58:23' |
| `operacao` | 9682 (100%) | 'E' |
| `tipo` | 9682 (100%) | 'AE' |
| `descricao_tipo` | 9682 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 9682 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `receber` — 2.430 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2430 (100%) | 1 · 2 · 3 |
| `id_empresa` | 2430 (100%) | 1 |
| `id_cliente` | 2430 (100%) | 154 · 171 · 200 |
| `id_usuario` | 2430 (100%) | 1 |
| `id_cobrador` | 2430 (100%) | 1 |
| `id_vendedor` | 2430 (100%) | 1 |
| `id_operador` | 2430 (100%) | 1 |
| `id_pagamento` | 2430 (100%) | 6 |
| `id_planocontas` | 2430 (100%) | 28 |
| `id_contamovimento` | 2430 (100%) | 1 |
| `tipo` | 2430 (100%) | 'FD' |
| `status` | 2430 (100%) | 'CA' |
| `documento` | 2430 (100%) | '00' |
| `n_documento` | 2430 (100%) | '00000003-99/04' · '00000052-01/01' · '00000050-01/01' |
| `lancamento` | 2430 (100%) | '2019-01-14' · '2019-01-15' · '2018-04-14' |
| `emissao` | 2430 (100%) | '2019-01-14 11:52:13' · '2019-01-15 11:52:13' · '2018-04-14 11:52:13' |
| `vencimento` | 2430 (100%) | '2019-03-15' · '2019-05-23' · '2019-03-23' |
| `parcela` | 2430 (100%) | '1/1' |
| `valor_original` | 2430 (100%) | 250.000 · 370.000 · 46.300 |
| `historico` | 2430 (100%) | 'Migracao: 2024-01-16 11:52:13' |
| `obs` | 2430 (100%) | 'Codigo: 00000021\nAux: \nDesc: TITULOS A RECEBER - IMPORTAC · 'Codigo: 00000044\nAux: \nDesc: TITULOS A RECEBER - IMPORTAC · 'Codigo: 00000076\nAux: \nDesc: TITULOS A RECEBER - IMPORTAC |

_Sempre vazias:_ `id_convenio`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cliente` — 1.878 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1878 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1878 (100%) | '9' · '1' |
| `ativo` | 1878 (100%) | '1' |
| `tipo` | 1878 (100%) | 'F' · 'J' · 'E' |
| `id_pais` | 1878 (100%) | 34 · 78 |
| `id_estado` | 1878 (100%) | 22 · 17 · 28 |
| `id_cidade` | 1878 (100%) | 51 · 3974 · 4163 |
| `id_estado2` | 1878 (100%) | 22 · 17 · 28 |
| `id_cidade2` | 1878 (100%) | 51 · 3974 · 4163 |
| `id_empresa` | 1878 (100%) | 1 |
| `sexo_adi` | 1878 (100%) | ' ' · 'Masculino' · 'Feminino' |
| `data_cadastro` | 1878 (100%) | '2019-09-25' · '2024-01-16' · '2021-12-13' |
| `pode_aprazo` | 1878 (100%) | 'S' |
| `pode_cartacobranca` | 1878 (100%) | 'S' |
| `tabela_preco` | 1878 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1878 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 1878 (100%) | '(  )    -    ' |
| `avalista_cpf` | 1878 (100%) | '   .   .   -  ' |
| `avalista_fone` | 1878 (100%) | '(  )    -    ' |
| `nome` | 1876 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CONFECCOES MARIKEL' |
| `obs` | 1876 (100%) | 'Fone-1: \nFone-2: \nFone-3: \nContato: \nObs: ' · 'Fone-1: \nFone-2: \nFone-3: \nContato: \nObs: santista' · 'Fone-1: \nFone-2: \nFone-3: \nContato: \nObs: bouttner' |
| `numero_cartao` | 1876 (100%) | '00000001' · '00000100' · '00000101' |
| `cep` | 1775 (95%) | '87345000' · '85440000' · '89110000' |
| `estcivil_adi` | 1696 (90%) | ' ' · 'Solteiro' · 'Casado' |
| `endereco` | 1209 (64%) | 'RUA VITAL, 763' · 'RUA VEREADOR HOMERO FRANCO' · 'AV BRASIL Q 5 LOTE 1' |
| `bairro` | 1134 (60%) | 'CENTRO' · 'COLONINHA' · 'BRAS' |
| `cpf_cnpj` | 770 (41%) | '00000000000' · '45871066000195' · '07779973980' |
| `nascimento_adi` | 567 (30%) | '1995-07-17' · '1997-10-15' · '1995-09-11' |
| `rg` | 550 (29%) | '109203823' · '123339045' · '131197802' |
| `mae_adi` | 543 (29%) | 'MARIA INES' · 'ROSEMARI REGINA DO PRADO B' · 'MARIA INES DE SOUZA SANTOS' |
| `pai_adi` | 529 (28%) | 'CONFECCOES MARIKEL' · 'JOAQUIM DINIZ BUENO' · 'EZEQUIEL DOS SANTOS' |
| `referencia` | 212 (11%) | 'CASA' · 'AEROPORTO' · 'AP3' |
| `numero` | 179 (10%) | 'SN' · '3742' · '771' |
| `tel_comercial` | 128 (7%) | '(44)99970-4246' · '(44)99929-3847' · '(42) 9999-6008' |
| `razao_social` | 87 (5%) | 'M. I. DE SOUZA SANTOS E SANTOS LTDA' · 'MAJULE TEXTIL LTDA' · 'DISTRIBUIDORA E IMPORTADORA SAO JOSE' |
| `ie` | 65 (3%) | '9094060645' · '253560594' · '114630883118' |
| `avalista_nome` | 58 (3%) | '00000566' · '00000502' · '00000532' |
| `email_adi` | 3 (0%) | 'ihala_luana1@hotmail.com' · 'pedro_bau@hotmail.com' · 'malwee@malwee.com.br' |
| `datahora_alteracao` | 2 (0%) | '2024-01-11 16:18:27' |
| `fax` | 2 (0%) | '(44) 3542-1782' · '(44) 3542-3063' |

_Sempre vazias:_ `im`, `isuf`, `telefone`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+30)_

### `pagar` — 1.588 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1588 (100%) | 1 · 2 · 3 |
| `id_usuario` | 1588 (100%) | 1 |
| `id_empresa` | 1588 (100%) | 1 |
| `id_pagamento` | 1588 (100%) | 46 |
| `id_planocontas` | 1588 (100%) | 108 |
| `id_fornecedor` | 1588 (100%) | 5 · 6 · 8 |
| `id_contamovimento` | 1588 (100%) | 1 |
| `tipo` | 1588 (100%) | 'FP' |
| `status` | 1588 (100%) | 'CA' |
| `documento` | 1588 (100%) | '00' |
| `lancamento` | 1588 (100%) | '2019-02-28' · '2019-02-27' · '2019-03-11' |
| `emissao` | 1588 (100%) | '2019-02-28 11:53:08' · '2019-02-27 11:53:08' · '2019-03-11 11:53:08' |
| `competencia` | 1588 (100%) | '2019-06-28' · '2019-05-29' · '2019-04-29' |
| `parcela` | 1588 (100%) | '1/1' |
| `valor_original` | 1588 (100%) | 1844.580 · 1844.560 · 712.160 |
| `valor` | 1588 (100%) | 1844.580 · 1844.560 · 712.160 |
| `historico` | 1588 (100%) | 'Migracao: 2024-01-16 11:53:08' |
| `valor_arec` | 1588 (100%) | 1844.580 · 1844.560 · 712.160 |
| `obs` | 1588 (100%) | 'Codigo: 00043668\nAux: EN000002\nDesc: TITULOS A PAGAR - IM · 'Codigo: 00043669\nAux: EN000002\nDesc: TITULOS A PAGAR - IM · 'Codigo: 00043670\nAux: EN000002\nDesc: TITULOS A PAGAR - IM |

_Sempre vazias:_ `numero_nf`, `vencimento`, `valor_desc`, `valor_pag`, `data_pag`, `juros_pag`, `multa_pag`, `multa`, `juros`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.206 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1206 (100%) | 1 · 2 · 3 |
| `cest` | 1206 (100%) | '0000000' · '0100900' · '0110600' |
| `ncm` | 1206 (100%) | '00000000' · '40169990' · '57033000' |
| `descricao` | 1205 (100%) | 'PADRAO' · 'Tapetes, revestimentos, mesmo confeccionados, batentes, buc · 'Tapetes de matarias taxteis sintaticas' |

### `fabricante` — 173 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 173 (100%) | 1 · 2 · 3 |
| `nome` | 173 (100%) | 'PADRAO' · '767' · 'ADIDAS' |
| `datahora_alteracao` | 173 (100%) | '2024-01-11 16:18:27' · '2024-01-16 10:40:04' |
| `ativo` | 173 (100%) | '1' |

### `fornecedor` — 158 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 158 (100%) | 1 · 2 · 3 |
| `id_empresa` | 158 (100%) | 1 |
| `id_estado` | 158 (100%) | 14 · 17 · 24 |
| `id_cidade` | 158 (100%) | 184 · 3982 · 3974 |
| `tipo` | 158 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 158 (100%) | 'SEL' · 'Outros' |
| `fone` | 158 (100%) | '(  )     -   ' · '(47)33323-005' · '(11)56277-800' |
| `fax` | 158 (100%) | '(  )     -   ' · '(  )     -    ' |
| `ativo` | 158 (100%) | '1' |
| `nome` | 156 (99%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'FK' |
| `obs` | 156 (99%) | 'Fone-1: \nFone-2: \nFone-3: \nContato: \n' · 'Fone-1: (47)3332-3005\nFone-2: \nFone-3: \nContato: \n' · 'Fone-1: (11)5627-7800\nFone-2: \nFone-3: \nContato: \n' |
| `cep` | 88 (56%) | '85440000' · '87345000' · '89110000' |
| `cnpj_cpf` | 84 (53%) | '00.000.000/0000-00' · '9001' · '01.964.710/0001-02' |
| `razao_social` | 83 (53%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'MAJULE TEXTIL LTDA' |
| `endereco` | 83 (53%) | 'RUA PAULO ALOIS ABERHARDT, 50' · 'RUA ORIENTE, 232' · 'RUA WALDEMIRO PAVESI, 650' |
| `bairro` | 77 (49%) | 'SEM BAIRRO' · 'COLONINHA' · 'BRAS' |
| `ie` | 64 (41%) | '253560594' · '114630883118' · '254115454' |
| `email_site` | 1 (1%) | 'malwee@malwee.com.br' |

_Sempre vazias:_ `id_planocontas`, `numero`

### `subcategoria` — 48 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 48 (100%) | 1 · 2 · 3 |
| `id_categoria` | 48 (100%) | 1 |
| `nome` | 48 (100%) | 'PADRAO' · 'ALMOFADAS' · 'AVENTAL' |
| `datahora_alteracao` | 48 (100%) | '2024-01-11 16:18:27' · '2024-01-16 10:45:44' |
| `ativo` | 48 (100%) | 1 |

### `unidade` — 38 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 38 (100%) | 1 · 2 · 3 |
| `descricao` | 38 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 38 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 38 (100%) | '2024-01-11 16:18:27' · '2024-01-16 10:46:11' |
| `ativo` | 38 (100%) | '1' |
| `nome` | 21 (55%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 9 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 9 (100%) | 1 · 2 · 3 |
| `nome` | 9 (100%) | 'PADRAO' · 'ACESSORIOS' · 'CALCINHA' |
| `pode_gourmet` | 9 (100%) | 'SIM' |
| `datahora_alteracao` | 9 (100%) | '2024-01-11 16:18:27' · '2024-01-16 10:45:34' |
| `ativo` | 9 (100%) | 1 |

_Sempre vazias:_ `comissao`

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 5 (100%) | 'PA' · 'PR' |
| `id_estado` | 5 (100%) | 14 · 17 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 15 |
| `id_cfop` | 5 (100%) | 289 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' |
| `cofins_saida` | 5 (100%) | '07' |
| `datahora_alteracao` | 5 (100%) | '2024-01-11 16:18:27' · '2024-01-16 12:00:37' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '63' · '94' · '61' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |
| `origem` | 3 (60%) | '1' · '3' · '5' |
| `ipi_cst` | 1 (20%) | '53' |
| `ipi_codigo_enquadramento` | 1 (20%) | '999' |

_Sempre vazias:_ `id_cest`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

