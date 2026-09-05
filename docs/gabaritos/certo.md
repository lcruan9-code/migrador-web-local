# Gabarito — Certo

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `certo` |
| Grupo / origem | firebird |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\CERTO` |
| Script de mapeamento | `1 - VERSAO MODIFICADA DO SGBR (O BANCO É A MESMA ESTRUTURA).txt` |
| Script de mapeamento | `2 - SCRIPT.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.458 |
| `produto` | 4.714 |
| `cest` | 1.266 |
| `cliente` | 175 |
| `unidade` | 36 |
| `grupotributacao` | 4 |
| **TOTAL** | **16.653** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.458 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10458 (100%) | 1 · 2 · 3 |
| `codigo` | 10458 (100%) | '00000000' · '96159000' · '01012100' |
| `aliquota_estadual` | 10458 (100%) | 17.000 · 7.000 · 12.000 |
| `vigenciainicio` | 10458 (100%) | '2023-05-20' |
| `vigenciafim` | 10458 (100%) | '2023-06-30' |
| `chave` | 10458 (100%) | 'FADD79' |
| `versao` | 10458 (100%) | '23.1.F' |
| `ativo` | 10458 (100%) | '1' |
| `descricao` | 10457 (100%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS REPRODUTORES,DE RACA PURA' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' |
| `aliquota_nacional` | 10454 (100%) | 7.850 · 18.130 · 13.450 |
| `aliquota_internacional` | 10454 (100%) | 9.850 · 26.760 · 15.450 |
| `ex` | 481 (5%) | '01' · '02' · '03' |

_Sempre vazias:_ `aliquota_municipal`

### `produto` — 4.714 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4714 (100%) | 100000 · 100001 · 100002 |
| `nome` | 4714 (100%) | 'FRALDA PERSONEL MEGA' · 'ABÃBORA PRINCESA KG' · 'ABÃBORA MADURA KG' |
| `id_grupotributacao` | 4714 (100%) | 3 · 4 · 2 |
| `id_categoria` | 4714 (100%) | 1 |
| `id_cfop` | 4714 (100%) | 289 |
| `id_cst` | 4714 (100%) | 14 · 22 · 13 |
| `id_ncm` | 4714 (100%) | 1 · 2 |
| `id_cest` | 4714 (100%) | 1 · 2 |
| `id_fabricante` | 4714 (100%) | 1 |
| `id_fornecedor` | 4714 (100%) | 1 |
| `id_unidade` | 4714 (100%) | 9 · 1 |
| `id_subcategoria` | 4714 (100%) | 1 |
| `id_empresa` | 4714 (100%) | 1 |
| `pode_desconto` | 4714 (100%) | 'S' |
| `pode_fracionado` | 4714 (100%) | 'S' · 'N' |
| `pode_balanca` | 4714 (100%) | 'S' · 'N' |
| `pode_lote` | 4714 (100%) | 'N' |
| `pode_comissao` | 4714 (100%) | 'S' |
| `pode_lerpeso` | 4714 (100%) | 'N' |
| `pode_atualizarncm` | 4714 (100%) | 'S' |
| `datahora_cadastro` | 4714 (100%) | '2021-04-30 09:41:44' · '2021-04-30 10:40:53' · '2021-04-30 10:47:28' |
| `datahora_alteracao` | 4714 (100%) | '2023-08-02 10:41:52' · '2023-08-02 10:51:50' · '2023-08-02 10:51:37' |
| `preco_compra` | 4714 (100%) | 1.000 · 0.500 · 0.950 |
| `valor_compra` | 4714 (100%) | 1.000 · 0.500 · 0.950 |
| `preco_custo` | 4714 (100%) | 1.000 · 0.500 · 0.950 |
| `preco_venda` | 4714 (100%) | 68.980 · 1.990 · 3.980 |
| `qtd_embalagem` | 4714 (100%) | 1.000 |
| `tipo_produto` | 4714 (100%) | 'PRODUTO' |
| `ativo` | 4714 (100%) | '1' |
| `observacoes` | 4714 (100%) | '\nPRODUTO DE MIGRACAO: 2023-08-02 10:42:16' |
| `rms_med` | 4714 (100%) | ' .    .    .   - ' |
| `med_podeatualizar` | 4714 (100%) | 'S' |
| `trib_ipisaida` | 4714 (100%) | '99' |
| `trib_pissaida` | 4714 (100%) | '99' |
| `trib_cofinssaida` | 4714 (100%) | '99' |
| `trib_genero` | 4714 (100%) | '00' · '96' |
| `codigo` | 4713 (100%) | '000002' · '000003' · '000004' |
| `margem_lucro` | 4673 (99%) | 6798.000 · 99.000 · 696.000 |
| `codigo_barras` | 4401 (93%) | '7896110011196' · '7898049290758' · '7898049290765' |
| `referencia` | 155 (3%) | '221' · '195' · '200' |
| `estoque` | 5 (0%) | 3.000 · 2.000 |
| `tipo_med` | 2 (0%) | ' ' |
| `tabela_med` | 2 (0%) | ' ' |
| `linha_med` | 2 (0%) | ' ' |
| `portaria_med` | 2 (0%) | ' ' |
| `med_classeterapeutica` | 2 (0%) | ' ' |
| `med_unidademedida` | 2 (0%) | ' ' |
| `med_usoprolongado` | 2 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `custo_medio`, `margem_ideal`, `desconto_max`, `preco_venda2`, `margem_lucro2`, `qtd_minimapv2`, `desconto_max2`, `preco_venda3`, `margem_lucro3`, `qtd_minimapv3`, `desconto_max3`, `preco_venda4`, `margem_lucro4`, `qtd_minimapv4`, `desconto_max4`, `preco_antigo`, `valor_frete`, `ipi`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_minimo`, `estoque_max`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`
 _(+32)_

### `cest` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `cest` | 1266 (100%) | '0000000' · '2006100' · '0100100' |
| `ncm` | 1266 (100%) | '00000000' · '9615' · '38151210' |
| `descricao` | 1266 (100%) | 'PADRAO' · 'Pentes, travessas para cabelo e artigos semelhantes; grampo · 'Catalisadores em colmeia ceramica ou metalica para conversa |

### `cliente` — 175 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 175 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 175 (100%) | '9' |
| `nome` | 175 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'FABRICIA DE JESUS SANTOS' |
| `ativo` | 175 (100%) | '1' |
| `tipo` | 175 (100%) | 'F' · 'J' |
| `id_pais` | 175 (100%) | 34 |
| `id_estado` | 175 (100%) | 22 · 8 |
| `id_cidade` | 175 (100%) | 51 · 3120 · 3118 |
| `id_estado2` | 175 (100%) | 22 · 8 |
| `id_cidade2` | 175 (100%) | 51 · 3120 · 3118 |
| `id_empresa` | 175 (100%) | 1 |
| `data_cadastro` | 175 (100%) | '2019-09-25' · '2023-08-02' |
| `pode_aprazo` | 175 (100%) | 'S' |
| `pode_cartacobranca` | 175 (100%) | 'S' |
| `tabela_preco` | 175 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 175 (100%) | '(  )    -    ' |
| `filiacao_fonepai` | 175 (100%) | '(  )    -    ' |
| `cep` | 173 (99%) | '29940427' · '29940422' · '29940465' |
| `obs` | 173 (99%) | 'TELEFONE: (27)998283471 \nCELULAR: (  )          \nMIGRACAO · 'TELEFONE: \nCELULAR: \nMIGRACAO SGBR' · 'TELEFONE: (27)998540050 \nCELULAR: \nMIGRACAO SGBR' |
| `avalista_cpf` | 172 (98%) | '   .   .   -  ' |
| `avalista_fone` | 172 (98%) | '(  )    -    ' |
| `endereco` | 161 (92%) | 'AVENIDA SAO SEBASTIAO' · 'RUA SANTA ROSA' · 'RODOVIA GOVERNADOR MARIO COVAS - DO KM 78,000 AO KM 80,999' |
| `bairro` | 160 (91%) | 'COMUNIDADE PAULISTA' · 'GURIRI NORTE' · 'PAULISTA' |
| `cpf_cnpj` | 148 (85%) | '00000000000' · '13003053710' · '98940074734' |
| `nascimento_adi` | 131 (75%) | '1990-11-04' · '1958-03-10' · '1969-07-10' |
| `limite_credito` | 115 (66%) | 1580.000 · 720.000 · 2480.000 |
| `rg` | 67 (38%) | '2309877' · '4209231' · '1242370' |
| `mae_adi` | 38 (22%) | 'SEBASTIANA DE JESUS SANTOS ' · 'ALESSANDRA MOREIRA CLARINDO ' · 'BENEDITA S.RIBEIRO ' |
| `pai_adi` | 33 (19%) | 'JAIR SANTANA DOS SANTOS E ' · 'DESCONHECIDO' · 'JOSE DA SILVA ' |
| `numero` | 13 (7%) | 'S N' · '209' · '29940427' |
| `referencia` | 12 (7%) | 'FAZENDA ANTONIO BRAVIN BR101' · 'FAZENDAIBIRACUDIEGOCASAGRANDE' · 'FAZENDA CATELAN -COIMEX' |
| `email_adi` | 6 (3%) | 'santosfabricia871@gmail.com' · 'igormeninezgomesh@gmail.com' · 'miqueiassena@54gmail.com' |
| `sexo_adi` | 5 (3%) | ' ' |
| `estcivil_adi` | 5 (3%) | ' ' |
| `datahora_alteracao` | 5 (3%) | '2023-07-06 09:38:33' · '2023-08-02 10:46:32' · '2023-08-02 10:46:37' |
| `ie` | 2 (1%) | 'BA' · 'ES' |
| `razao_social` | 1 (1%) | 'COMERCIAL AVENIDA' |

_Sempre vazias:_ `im`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `apelido_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`
 _(+32)_

### `unidade` — 36 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 36 (100%) | 1 · 2 · 3 |
| `descricao` | 36 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 36 (100%) | 1.000 · 12.000 · 3.000 |
| `datahora_alteracao` | 36 (100%) | '2023-07-06 09:38:33' |
| `ativo` | 36 (100%) | '1' |
| `nome` | 21 (58%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `grupotributacao` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | 'GRUPO PADRAO' · '\|  CST 101  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 99 * 99  /  ORIGE |
| `uf` | 4 (100%) | 'PA' |
| `id_estado` | 4 (100%) | 14 |
| `id_ncm` | 4 (100%) | 1 |
| `id_cst` | 4 (100%) | 14 · 13 · 22 |
| `id_cfop` | 4 (100%) | 289 |
| `id_cfop_bonificacao` | 4 (100%) | 414 |
| `id_cfop_devolucao` | 4 (100%) | 23 |
| `id_cfop_transferencia` | 4 (100%) | 311 |
| `ncm` | 4 (100%) | '00000000' |
| `pis_saida` | 4 (100%) | '07' · '99' |
| `cofins_saida` | 4 (100%) | '07' · '99' |
| `datahora_alteracao` | 4 (100%) | '2023-07-06 09:38:33' · '2023-08-02 10:46:10' |
| `ativo` | 4 (100%) | '1' |
| `genero` | 3 (75%) | '00' |
| `icms_observacao_fiscal` | 3 (75%) | 'CRIADO PADRAO DE MIGRACAO' |
| `ipi_cst` | 1 (25%) | '53' |
| `ipi_codigo_enquadramento` | 1 (25%) | '999' |

_Sempre vazias:_ `id_cest`, `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `icms_difererimento_aliquota`, `icms_desonerado_aliquota`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_saida_aliquota`, `pis_nri`, `cofins_saida_aliquota`, `cofins_nri`, `ipi_ex`, `ipi_aliquota`, `preco_cmv`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

