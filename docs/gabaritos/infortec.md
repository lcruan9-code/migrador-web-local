# Gabarito — Infortec

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `infortec` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\INFORTEC` |
| Script de mapeamento | `2 - SCRIPT.txt` |
| Script de mapeamento | `3 - SISTEMA WHITELABEL - MESMO DESTAK.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `produto` | 21.933 |
| `ncm` | 10.478 |
| `ajusteestoque` | 3.687 |
| `estoque` | 3.687 |
| `estoquesaldo` | 3.687 |
| `cest` | 1.103 |
| `fornecedor` | 141 |
| `unidade` | 57 |
| `cliente` | 26 |
| `grupotributacao` | 5 |
| **TOTAL** | **44.804** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `produto` — 21.933 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 21933 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 21933 (100%) | '000001' · '000002' · '000003' |
| `nome` | 21933 (100%) | 'SALG KRO QUEIJO 100 GR' · 'CEBOLA' · 'TOMATE' |
| `id_grupotributacao` | 21933 (100%) | 5 · 2 · 4 |
| `id_categoria` | 21933 (100%) | 1 |
| `id_cfop` | 21933 (100%) | 355 · 289 |
| `id_cst` | 21933 (100%) | 21 · 14 · 20 |
| `id_ncm` | 21933 (100%) | 174 · 47 · 35 |
| `id_cest` | 21933 (100%) | 197 · 204 · 1 |
| `id_fabricante` | 21933 (100%) | 1 |
| `id_fornecedor` | 21933 (100%) | 13 · 4 · 38 |
| `id_unidade` | 21933 (100%) | 1 · 9 · 4 |
| `id_subcategoria` | 21933 (100%) | 1 |
| `id_empresa` | 21933 (100%) | 1 |
| `pode_desconto` | 21933 (100%) | 'S' |
| `pode_fracionado` | 21933 (100%) | 'N' · 'S' |
| `pode_balanca` | 21933 (100%) | 'N' · 'S' |
| `pode_lote` | 21933 (100%) | 'N' |
| `pode_comissao` | 21933 (100%) | 'S' |
| `pode_lerpeso` | 21933 (100%) | 'N' |
| `pode_atualizarncm` | 21933 (100%) | 'S' |
| `datahora_cadastro` | 21933 (100%) | '2015-12-19 10:01:12' · '2019-10-25 10:01:12' · '2019-08-20 10:01:12' |
| `datahora_alteracao` | 21933 (100%) | '2023-05-19 10:05:34' · '2023-05-19 10:15:39' · '2023-05-19 10:16:06' |
| `preco_venda` | 21933 (100%) | 4.000 · 5.500 · 10.000 |
| `qtd_embalagem` | 21933 (100%) | 1.000 |
| `tipo_produto` | 21933 (100%) | 'PRODUTO' |
| `ativo` | 21933 (100%) | '1' |
| `observacoes` | 21933 (100%) | '\nPRODUTO DE MIGRACAO: 2023-05-19 10:07:04' |
| `rms_med` | 21933 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 21933 (100%) | 'S' |
| `trib_pissaida` | 21933 (100%) | '99' |
| `trib_cofinssaida` | 21933 (100%) | '99' |
| `trib_genero` | 21933 (100%) | '19' · '07' · '08' |
| `preco_compra` | 21897 (100%) | 3.000 · 69.870 · 108.480 |
| `valor_compra` | 21897 (100%) | 3.000 · 69.870 · 108.480 |
| `preco_custo` | 21897 (100%) | 3.000 · 69.870 · 108.480 |
| `codigo_barras` | 20357 (93%) | '7896221400087' · '7908046707507' · '7891151039574' |
| `margem_lucro` | 16867 (77%) | 33.330 · 566.670 · 60.000 |
| `trib_icmsaliqsaida` | 4797 (22%) | 17.000 · 12.000 · 7.000 |
| `estoque` | 3687 (17%) | 50.332 · 2.000 · 1.000 |
| `referencia` | 1712 (8%) | '20002' · '20003' · '20004' |
| `tipo_med` | 4 (0%) | ' ' |
| `linha_med` | 4 (0%) | ' ' |
| `portaria_med` | 4 (0%) | ' ' |
| `med_classeterapeutica` | 4 (0%) | ' ' |
| `med_unidademedida` | 4 (0%) | ' ' |
| `med_usoprolongado` | 4 (0%) | ' ' |
| `trib_ipisaida` | 4 (0%) | '  ' |
| `estoque_minimo` | 1 (0%) | 200.000 |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`
 _(+24)_

### `ncm` — 10.478 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10478 (100%) | 1 · 2 · 3 |
| `codigo` | 10478 (100%) | '00000000' · '02032200' · '02032900' |
| `ativo` | 10478 (100%) | '1' |
| `vigenciainicio` | 10443 (100%) | '2022-11-20' |
| `vigenciafim` | 10443 (100%) | '2023-01-31' |
| `chave` | 10443 (100%) | 'BEA5CD' |
| `versao` | 10443 (100%) | '22.2.G' |
| `aliquota_estadual` | 10442 (100%) | 7.000 · 17.000 · 25.000 |
| `aliquota_nacional` | 10439 (100%) | 4.200 · 13.450 · 15.180 |
| `aliquota_internacional` | 10439 (100%) | 6.200 · 19.520 · 15.450 |
| `descricao` | 9700 (93%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `ex` | 481 (5%) | '01' · '02' · '05' |

_Sempre vazias:_ `aliquota_municipal`

### `ajusteestoque` — 3.687 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3687 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3687 (100%) | 1 |
| `id_localestoque` | 3687 (100%) | 1 |
| `id_produto` | 3687 (100%) | 100042 · 100084 · 100085 |
| `id_usuario` | 3687 (100%) | 1 |
| `estoque_desejado` | 3687 (100%) | 50.332 · 2.000 · 1.000 |
| `diferenca` | 3687 (100%) | 50.332 · 2.000 · 1.000 |
| `data_hora` | 3687 (100%) | '2023-05-19 10:07:17' |
| `obs` | 3687 (100%) | 'MIGRACAO' |
| `status` | 3687 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`, `estoque_antigo`

### `estoque` — 3.687 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3687 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3687 (100%) | 1 |
| `id_localestoque` | 3687 (100%) | 1 |
| `id_controle` | 3687 (100%) | 1 · 2 · 3 |
| `id_produto` | 3687 (100%) | 100042 · 100084 · 100085 |
| `quantidade` | 3687 (100%) | 50.332 · 2.000 · 1.000 |
| `data_hora` | 3687 (100%) | '2023-05-19 10:07:17' |
| `operacao` | 3687 (100%) | 'E' |
| `tipo` | 3687 (100%) | 'AE' |
| `descricao_tipo` | 3687 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3687 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.687 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3687 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3687 (100%) | 1 |
| `id_produto` | 3687 (100%) | 100042 · 100084 · 100085 |
| `id_localestoque` | 3687 (100%) | 1 |
| `quantidade` | 3687 (100%) | 50.332 · 2.000 · 1.000 |
| `datahora_alteracao` | 3687 (100%) | '2023-05-19 10:07:17' |

### `cest` — 1.103 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1103 (100%) | 1 · 2 · 3 |
| `cest` | 1103 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1103 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1088 (99%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `fornecedor` — 141 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 141 (100%) | 1 · 2 · 3 |
| `id_empresa` | 141 (100%) | 1 |
| `id_estado` | 141 (100%) | 14 · 3 · 21 |
| `id_cidade` | 141 (100%) | 184 · 40 · 4786 |
| `tipo` | 141 (100%) | 'J' |
| `tipo_fornecedor` | 141 (100%) | 'SEL' · 'Outros' |
| `nome` | 141 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RB DISTRIBUICAO DE MEDICAMENTOS LTDA' |
| `razao_social` | 141 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'RB DISTRIBUICAO DE MEDICAMENTOS LTDA' |
| `cnpj_cpf` | 141 (100%) | '00.000.000/0000-00' · '07.987.265/0001-74' · '12.996.556/0001-69' |
| `fone` | 141 (100%) | '(  )    -    ' |
| `fax` | 141 (100%) | '(  )    -    ' |
| `ativo` | 141 (100%) | '1' |
| `bairro` | 139 (99%) | 'SEM BAIRRO' · 'VILA DO DNER' · 'UNIVERSITARIO 3' |
| `ie` | 139 (99%) | '0100053800113' · '0102761500122' · '0103873700105' |
| `endereco` | 139 (99%) | 'VIA CHICO MENDES 1145' · 'ESTRADA AC 90 TRANSACREANA' · 'RUA MARIA JOSE DE OLIVEIRA 1406' |
| `cep` | 139 (99%) | '69906150' · '69903705' · '69917742' |
| `obs` | 139 (99%) | 'FONE-1: (68) 3216-3535\nFONE-2: \nFAX: \nCONTATO-1: \nCONTA · 'FONE-1: 68\nFONE-2: \nFAX: \nCONTATO-1: \nCONTATO-2: \nCEL- · 'FONE-1: 68(96)9 9988-0125\nFONE-2: \nFAX: \nCONTATO-1: \nCO |
| `numero` | 123 (87%) | '1145' · '1406' · '901' |
| `email_site` | 7 (5%) | 'sac.ac@transhernandes.com.br' · 'virgilio@mscoml.com.br' · 'rbc@takigawa.com.br' |

_Sempre vazias:_ `id_planocontas`

### `unidade` — 57 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 57 (100%) | 1 · 2 · 3 |
| `descricao` | 57 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 57 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 57 (100%) | '2022-04-20 10:31:31' · '2023-05-19 09:57:20' |
| `ativo` | 57 (100%) | '1' |
| `nome` | 21 (37%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `cliente` — 26 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 26 (100%) | 1 · 2 · 4 |
| `ie_indicador` | 26 (100%) | '9' |
| `nome` | 26 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'CLIENTE CONSUMIDOR' |
| `ativo` | 26 (100%) | '1' |
| `tipo` | 26 (100%) | 'F' · 'J' |
| `id_pais` | 26 (100%) | 34 |
| `id_estado` | 26 (100%) | 22 · 3 · 9 |
| `id_cidade` | 26 (100%) | 51 · 45 · 5436 |
| `id_estado2` | 26 (100%) | 22 · 3 · 9 |
| `id_cidade2` | 26 (100%) | 51 · 45 · 5436 |
| `id_empresa` | 26 (100%) | 1 |
| `data_cadastro` | 26 (100%) | '2019-09-25' · '2023-05-19' · '2019-02-19' |
| `pode_aprazo` | 26 (100%) | 'S' |
| `pode_cartacobranca` | 26 (100%) | 'S' |
| `tabela_preco` | 26 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 26 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 26 (100%) | '(  )    -    ' |
| `cpf_cnpj` | 25 (96%) | '00000000000' · '22096314000172' · '98595261253' |
| `numero` | 24 (92%) | 'SN' · 'S N' · '1970' |
| `cep` | 24 (92%) | '69934000' · '69930000' · '75240000' |
| `obs` | 24 (92%) | 'FONE-1: \nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO DESTAK SISTEM · 'FONE-1: (68) 3546-4777\nFONE-2: \nFONE-3: \nCEL: \nMIGRACAO |
| `avalista_cpf` | 23 (88%) | '   .   .   -  ' |
| `avalista_fone` | 23 (88%) | '(  )    -    ' |
| `endereco` | 23 (88%) | 'AV AMAZONAS S/N' · 'LARANJEIRAS 1970' · 'ESTRADA VELHA KM 04' |
| `bairro` | 23 (88%) | 'LIBERDADE' · 'RURAL' · 'ZONA RURAL' |
| `razao_social` | 12 (46%) | 'IGREJA ASSEMBLEIA DE DEUS CELEBRACAO FAMILIA' · 'IVAN NEPOMUCENO MERCANTIL TRADICAO IMP E EXP' · 'LATICINIO BELA VISTA LTDA' |
| `ie` | 11 (42%) | '0105013300196' · '102770581' · '0106299600195' |
| `rg` | 10 (38%) | '969911' · '416279' · '398534' |
| `referencia` | 9 (35%) | 'COLONIA NITEROI' · 'RURAL' · 'COLONIA AGUA LIMPA' |
| `apelido_adi` | 7 (27%) | 'CLIENTE CONSUMIDOR' · 'MERCANTIL TRADICAO' · 'PIRACANJUBA' |
| `orgao` | 7 (27%) | 'SSP' |
| `sexo_adi` | 5 (19%) | ' ' |
| `estcivil_adi` | 5 (19%) | ' ' |
| `datahora_alteracao` | 5 (19%) | '2022-04-20 10:31:31' · '2023-05-19 10:13:45' · '2023-05-19 10:13:48' |
| `email_adi` | 2 (8%) | 'www.pirancanjuba.com.br' · 'fiscal@globoaves.com.br' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `limite_credito`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`
 _(+34)_

### `grupotributacao` — 5 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5 (100%) | 1 · 2 · 3 |
| `nome` | 5 (100%) | 'GRUPO PADRAO' · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 300  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 5 (100%) | 'PA' · 'AC' |
| `id_estado` | 5 (100%) | 14 · 3 |
| `id_ncm` | 5 (100%) | 1 |
| `id_cst` | 5 (100%) | 14 · 19 · 20 |
| `id_cfop` | 5 (100%) | 289 · 355 |
| `id_cfop_bonificacao` | 5 (100%) | 414 |
| `id_cfop_devolucao` | 5 (100%) | 23 |
| `id_cfop_transferencia` | 5 (100%) | 311 |
| `ncm` | 5 (100%) | '00000000' |
| `pis_saida` | 5 (100%) | '07' · '99' |
| `cofins_saida` | 5 (100%) | '07' · '99' |
| `ativo` | 5 (100%) | '1' |
| `genero` | 4 (80%) | '07' · '20' · '19' |
| `icms_observacao_fiscal` | 4 (80%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

