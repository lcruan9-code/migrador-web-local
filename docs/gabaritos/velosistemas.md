# Gabarito — VELO Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `velosistemas` |
| Grupo / origem | excel |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\VELO_SISTEMAS` |
| Script de mapeamento | `1 - SCRIPT COMPLETO - COLUNAS ORIGINAIS.txt` |
| Script de mapeamento | `2 - SCRIPT SIMPLES - PRECO E ESTOQUE.txt` |
| Script de mapeamento | `SCRIPT MYSQL.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `ncm` | 10.509 |
| `produto` | 6.102 |
| `ajusteestoque` | 3.747 |
| `estoquesaldo` | 3.747 |
| `estoque` | 3.747 |
| `receber` | 1.646 |
| `cest` | 1.172 |
| `cliente` | 1.168 |
| `grupotributacao` | 330 |
| `unidade` | 40 |
| `categoria` | 26 |
| `cst` | 23 |
| `fabricante` | 6 |
| `fornecedor` | 2 |
| `subcategoria` | 1 |
| **TOTAL** | **32.266** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `ncm` — 10.509 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 10509 (100%) | 1 · 2 · 3 |
| `codigo` | 10509 (100%) | '00000000' · '01012100' · '23061000' |
| `aliquota_nacional` | 10509 (100%) | 13.4500 · 15.5000 · 13.8100 |
| `aliquota_internacional` | 10509 (100%) | 15.4500 · 16.8800 · 16.4200 |
| `aliquota_estadual` | 10509 (100%) | 20.0000 · 4.0000 · 19.0000 |
| `aliquota_municipal` | 10509 (100%) | 0.0000 |
| `vigenciainicio` | 10509 (100%) | '2025-05-20' |
| `vigenciafim` | 10509 (100%) | '2025-06-30' |
| `chave` | 10509 (100%) | '6A0A76' |
| `versao` | 10509 (100%) | '25.1.F' |
| `ativo` | 10509 (100%) | '1' |
| `descricao` | 10180 (97%) | 'PRODUTO NAO ESPECIFICADO NA LISTA DE NCM' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'ASININOS' |
| `ex` | 483 (5%) | '03' · '01' · '10' |

### `produto` — 6.102 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6102 (100%) | 100000 · 100001 · 100002 |
| `codigo` | 6102 (100%) | '102777' · '104529' · '105094' |
| `nome` | 6102 (100%) | 'CANCELADA PORTA FRIZADA BRANCA 210X80 CLM' · 'SERRA CIRCULAR 110X20MMX24D NOVE54' · '*BALDE ORDENHA INOX 10L GUDIM' |
| `id_grupotributacao` | 6102 (100%) | 3 · 199 · 163 |
| `id_categoria` | 6102 (100%) | 21 · 1 · 2 |
| `id_cfop` | 6102 (100%) | 289 |
| `id_cst` | 6102 (100%) | 15 |
| `id_ncm` | 6102 (100%) | 3 · 199 · 163 |
| `id_cest` | 6102 (100%) | 111 · 27 · 59 |
| `id_fabricante` | 6102 (100%) | 1 · 4 · 2 |
| `id_fornecedor` | 6102 (100%) | 1 |
| `id_unidade` | 6102 (100%) | 1 · 27 · 16 |
| `id_subcategoria` | 6102 (100%) | 1 |
| `id_empresa` | 6102 (100%) | 1 |
| `pode_desconto` | 6102 (100%) | 'S' |
| `pode_fracionado` | 6102 (100%) | 'N' · 'S' |
| `pode_balanca` | 6102 (100%) | 'N' · 'S' |
| `pode_lote` | 6102 (100%) | 'N' |
| `pode_comissao` | 6102 (100%) | 'S' |
| `pode_lerpeso` | 6102 (100%) | 'N' |
| `pode_atualizarncm` | 6102 (100%) | 'S' |
| `pode_producao_propria` | 6102 (100%) | 'n' · 'N' |
| `datahora_cadastro` | 6102 (100%) | '2026-03-30 11:58:52' |
| `datahora_alteracao` | 6102 (100%) | '2026-03-30 11:58:53' · '2026-03-30 14:03:24' |
| `preco_compra` | 6102 (100%) | 145.8800 · 11.4800 · 65.5500 |
| `valor_compra` | 6102 (100%) | 145.8800 · 11.4800 · 65.5500 |
| `preco_custo` | 6102 (100%) | 145.8800 · 11.4800 · 65.5500 |
| `custo_medio` | 6102 (100%) | 0.0000 |
| `preco_pmc` | 6102 (100%) | 0.0000 |
| `preco_venda` | 6102 (100%) | 180.0100 · 17.8500 · 87.4000 |
| `margem_ideal` | 6102 (100%) | 0.0000 |
| `margem_lucro` | 6102 (100%) | 23.4000 · 55.4900 · 33.3300 |
| `desconto_max` | 6102 (100%) | 0.0000 |
| `preco_venda2` | 6102 (100%) | 0.0000 |
| `margem_lucro2` | 6102 (100%) | 0.0000 |
| `qtd_minimapv2` | 6102 (100%) | 0.0000 |
| `desconto_max2` | 6102 (100%) | 0.0000 |
| `preco_venda3` | 6102 (100%) | 0.0000 |
| `margem_lucro3` | 6102 (100%) | 0.0000 |
| `qtd_minimapv3` | 6102 (100%) | 0.0000 |
| `desconto_max3` | 6102 (100%) | 0.0000 |
| `preco_venda4` | 6102 (100%) | 0.0000 |
| `margem_lucro4` | 6102 (100%) | 0.0000 |
| `qtd_minimapv4` | 6102 (100%) | 0.0000 |
| `desconto_max4` | 6102 (100%) | 0.0000 |
| `preco_antigo` | 6102 (100%) | 0.0000 |
| `valor_frete` | 6102 (100%) | 0.0000 |
| `ipi` | 6102 (100%) | 0.0000 |
| `preco_promocao` | 6102 (100%) | 0.0000 |
| `comissao` | 6102 (100%) | 0.0000 |
| `comissao_valor` | 6102 (100%) | 0.0000 |
| `fidelidade_pontos` | 6102 (100%) | 0.0000 |
| `estoque` | 6102 (100%) | 3.0000 · 1.0000 · 2.0000 |
| `estoque_minimo` | 6102 (100%) | 0.0000 |
| `estoque_max` | 6102 (100%) | 0.0000 |
| `estoque_tara` | 6102 (100%) | 0.0000 |
| `qtd_embalagem` | 6102 (100%) | 1.0000 |
| `peso_bruto` | 6102 (100%) | 0.0000 |
| `peso_liquido` | 6102 (100%) | 0.0000 |
| `tipo_produto` | 6102 (100%) | 'PRODUTO' |
| `ativo` | 6102 (100%) | '1' |
| `observacoes` | 6102 (100%) | '\nPRODUTO DE MIGRACAO: 2026-03-30 13:58:58' |
| `rms_med` | 6102 (100%) | ' .    .    .   - ' |
| `comb_percentualgaspetroleo` | 6102 (100%) | 0.0000 |
| `comb_percentualgasnaturalnacional` | 6102 (100%) | 0.0000 |
| `comb_percentualgasnaturalimportado` | 6102 (100%) | 0.0000 |
| `comb_valorpartida` | 6102 (100%) | 0.0000 |
| `comb_percentualbiodiesel` | 6102 (100%) | 0.0000 |
| `med_podeatualizar` | 6102 (100%) | 'S' |
| `med_precovendafpop` | 6102 (100%) | 0.0000 |
| `med_margemfpop` | 6102 (100%) | 0.0000 |
| `med_precovendafpopbolsafamilia` | 6102 (100%) | 0.0000 |
| `med_margemfpopbolsafamilia` | 6102 (100%) | 0.0000 |
| `med_apresentacaofpop` | 6102 (100%) | 0.0000 |
| `trib_issaliqsaida` | 6102 (100%) | 0.0000 |
| `trib_icmsaliqsaida` | 6102 (100%) | 0.0000 |
| `trib_icmsaliqredbasecalcsaida` | 6102 (100%) | 0.0000 |
| `trib_icmsfcpaliq` | 6102 (100%) | 0.0000 |
| `trib_ipisaida` | 6102 (100%) | '53' |
| `trib_ipialiqsaida` | 6102 (100%) | 0.0000 |
| `trib_pissaida` | 6102 (100%) | '07' |
| `trib_pisaliqsaida` | 6102 (100%) | 0.0000 |
| `trib_cofinssaida` | 6102 (100%) | '07' |
| `trib_cofinsaliqsaida` | 6102 (100%) | 0.0000 |
| `trib_genero` | 6102 (100%) | '23' · '82' · '73' |
| `trib_fatorunidade` | 6102 (100%) | 0.0000 |
| `codigo_barras` | 4964 (81%) | '7893946463977' · '7893230002837' · '7908608003900' |
| `referencia` | 429 (7%) | '135407' · '136547' · '901366' |
| `tipo_med` | 1 (0%) | ' ' |
| `tabela_med` | 1 (0%) | ' ' |
| `linha_med` | 1 (0%) | ' ' |
| `portaria_med` | 1 (0%) | ' ' |
| `med_classeterapeutica` | 1 (0%) | ' ' |
| `med_unidademedida` | 1 (0%) | ' ' |
| `med_usoprolongado` | 1 (0%) | ' ' |
| `trib_unidadetributavel` | 1 (0%) | ' ' |

_Sempre vazias:_ `descricao`, `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `id_nutricional`, `data_promocaoinicial`, `data_promocaofinal`, `qtd_diasvalidade`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `trib_icmsobs`, `imendes_codigointerno`, `imendes_produtonome`, `imendes_datahoraalteracacao`

### `ajusteestoque` — 3.747 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3747 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3747 (100%) | 1 |
| `id_localestoque` | 3747 (100%) | 1 |
| `id_naturezaoperacao` | 3747 (100%) | 13 |
| `id_produto` | 3747 (100%) | 100000 · 100001 · 100002 |
| `id_usuario` | 3747 (100%) | 1 |
| `estoque_desejado` | 3747 (100%) | 3.0000 · 1.0000 · 2.0000 |
| `estoque_antigo` | 3747 (100%) | 0.0000 |
| `diferenca` | 3747 (100%) | 3.0000 · 1.0000 · 2.0000 |
| `data_hora` | 3747 (100%) | '2026-03-30 13:58:58' |
| `obs` | 3747 (100%) | 'MIGRACAO' |
| `status` | 3747 (100%) | 'AEC' |

_Sempre vazias:_ `id_lote`

### `estoquesaldo` — 3.747 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3747 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3747 (100%) | 1 |
| `id_produto` | 3747 (100%) | 100000 · 100001 · 100002 |
| `id_localestoque` | 3747 (100%) | 1 |
| `quantidade` | 3747 (100%) | 3.0000 · 1.0000 · 2.0000 |
| `datahora_alteracao` | 3747 (100%) | '2026-03-30 13:58:58' |

### `estoque` — 3.747 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3747 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3747 (100%) | 1 |
| `id_localestoque` | 3747 (100%) | 1 |
| `id_naturezaoperacao` | 3747 (100%) | 13 |
| `id_controle` | 3747 (100%) | 1 · 2 · 3 |
| `id_produto` | 3747 (100%) | 100000 · 100001 · 100002 |
| `quantidade` | 3747 (100%) | 3.0000 · 1.0000 · 2.0000 |
| `data_hora` | 3747 (100%) | '2026-03-30 13:58:58' |
| `operacao` | 3747 (100%) | 'E' |
| `tipo` | 3747 (100%) | 'AEC' |
| `descricao_tipo` | 3747 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |
| `descricao` | 3747 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' |

_Sempre vazias:_ `id_lote`

### `receber` — 1.646 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1646 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1646 (100%) | 1 |
| `id_cliente` | 1646 (100%) | 210 · 412 · 107 |
| `id_usuario` | 1646 (100%) | 1 |
| `id_cobrador` | 1646 (100%) | 1 |
| `id_vendedor` | 1646 (100%) | 1 |
| `id_operador` | 1646 (100%) | 1 |
| `id_pagamento` | 1646 (100%) | 6 |
| `id_planocontas` | 1646 (100%) | 28 |
| `id_contamovimento` | 1646 (100%) | 1 |
| `tipo` | 1646 (100%) | 'FD' |
| `status` | 1646 (100%) | 'CA' |
| `documento` | 1646 (100%) | '00' |
| `lancamento` | 1646 (100%) | '2026-03-31' |
| `emissao` | 1646 (100%) | '2026-03-31 09:09:22' |
| `vencimento` | 1646 (100%) | '2024-03-09' · '2024-03-20' · '2024-04-10' |
| `parcela` | 1646 (100%) | '1/1' · '2/3' · '1/2' |
| `valor_original` | 1646 (100%) | 323.1500 · 84.5000 · 31.9100 |
| `historico` | 1646 (100%) | 'MIGRAÃÃO VELO SISTEMAS: 2026-03-31 09:09:22' |
| `obs` | 1646 (100%) | 'CODIGO: 1\nCLIENTE: NIELI\nDESCRICAO: Parcela: 1/1 - Valor  · 'CODIGO: 2\nCLIENTE: NIELI\nDESCRICAO: Parcela: 1/1 - Valor  · 'CODIGO: 3\nCLIENTE: NIELI\nDESCRICAO: Parcela: 1/1 - Valor  |

_Sempre vazias:_ `id_convenio`, `n_documento`, `valor_rec`, `data_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`

### `cest` — 1.172 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1172 (100%) | 1 · 2 · 3 |
| `cest` | 1172 (100%) | '0000000' · '0100200' · '0100400' |
| `ncm` | 1172 (100%) | '00000000' · '3917' · '39233000' |
| `descricao` | 1172 (100%) | 'PADRAO' · 'Tubos e seus acessarios (por exemplo, juntas, cotovelos, fl · 'Reservatarios de aleo' |

### `cliente` — 1.168 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1168 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 1168 (100%) | '9' |
| `nome` | 1168 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'ZEFINHA (MAE DE EMERSON)' |
| `numero` | 1168 (100%) | 'SN' · '09' · '83' |
| `limite_credito` | 1168 (100%) | 0.0000 |
| `ativo` | 1168 (100%) | '1' |
| `tipo` | 1168 (100%) | 'F' · 'J' |
| `id_pais` | 1168 (100%) | 34 |
| `id_estado` | 1168 (100%) | 22 · 4 |
| `id_cidade` | 1168 (100%) | 51 · 1659 · 1649 |
| `id_estado2` | 1168 (100%) | 22 · 4 |
| `id_cidade2` | 1168 (100%) | 51 · 1659 · 1649 |
| `id_empresa` | 1168 (100%) | 1 |
| `renda_emp` | 1168 (100%) | 0.0000 |
| `renda_conj` | 1168 (100%) | 0.0000 |
| `data_cadastro` | 1168 (100%) | '2019-09-25' · '2026-03-30' |
| `datahora_alteracao` | 1168 (100%) | '2025-10-06 08:30:33' · '2026-03-30 11:58:50' · '2026-03-30 14:03:09' |
| `poupanca` | 1168 (100%) | 0.0000 |
| `pode_aprazo` | 1168 (100%) | 'S' |
| `pode_cartacobranca` | 1168 (100%) | 'S' |
| `tabela_preco` | 1168 (100%) | 'NORMAL' |
| `filiacao_fonemae` | 1168 (100%) | '(  )    -    ' · '(  )     -    ' |
| `filiacao_fonepai` | 1168 (100%) | '(  )    -    ' · '(  )     -    ' |
| `avalista_renda` | 1168 (100%) | 0.0000 |
| `avalista_fone` | 1167 (100%) | '(  )    -    ' |
| `avalista_cpf` | 1166 (100%) | '   .   .   -  ' |
| `obs` | 1166 (100%) | 'TELEFONE: \n\nMIGRACAO VALO SISTEMAS: 2026-03-30 11:56:39' · 'TELEFONE: (  )      -    \n\nMIGRACAO VALO SISTEMAS: 2026-0 |
| `numero_cartao` | 1166 (100%) | '53' · '1444' · '1471' |
| `apelido_adi` | 1064 (91%) | 'ZEFINHA' · 'ZE DOMINGO' · 'ZE DE DUDA' |
| `cpf_cnpj` | 135 (12%) | '00000000000' · '12228694460' · '10100325424' |
| `endereco` | 58 (5%) | 'RUA VEREADOR JOSE PEREIRA' · 'RUA PADRE CICERO' · 'RUA TRAVESSA VEREADOR JOSE PEREIRA' |
| `cep` | 58 (5%) | '57520000' · '57025640' · '57048151' |
| `bairro` | 58 (5%) | 'CENTRO' · 'CE' · 'POVOADO BAIXA DOS MORAES' |
| `nascimento_adi` | 13 (1%) | '1996-02-01' · '2004-04-29' · '2023-12-21' |
| `email_adi` | 9 (1%) | 'erick.almeida3@hotmail.com' · 'souzaricardo81503@gmail.com' · 'mellomix.mm@gmail.com' |
| `razao_social` | 9 (1%) | 'POSTO MALHADOR LTDA' · 'MELLO MIX LTDA' · 'JAMIS LUIT SANTANA DOS SANTOS PREFEITO' |
| `sexo_adi` | 4 (0%) | ' ' |
| `estcivil_adi` | 4 (0%) | ' ' |
| `referencia` | 3 (0%) | 'VIZINHO A PIABA' · 'CASA' |

_Sempre vazias:_ `ie`, `im`, `rg`, `isuf`, `telefone`, `tel_comercial`, `fax`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `admissao_emp`, `id_cidades_emp`, `id_estados_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `admissao_conj`, `id_cidades_conj`
 _(+31)_

### `grupotributacao` — 330 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 330 (100%) | 1 · 2 · 3 |
| `nome` | 330 (100%) | 'GRUPO PADRAO' · 'NCM 01012100 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 · 'NCM 23061000 CST 102 ICMS 0.0000 RED BC ICMS 0.0000 FCP 0.0 |
| `uf` | 330 (100%) | 'PA' · 'AL' |
| `id_estado` | 330 (100%) | 14 · 4 |
| `id_ncm` | 330 (100%) | 1 · 2 · 3 |
| `id_cest` | 330 (100%) | 1 · 111 · 39 |
| `id_cst` | 330 (100%) | 14 · 15 |
| `id_cfop` | 330 (100%) | 289 |
| `id_cfop_bonificacao` | 330 (100%) | 414 |
| `id_cfop_devolucao` | 330 (100%) | 23 |
| `id_cfop_transferencia` | 330 (100%) | 311 |
| `ncm` | 330 (100%) | '00000000' · '01012100' · '23061000' |
| `icms_saida_aliquota` | 330 (100%) | 0.0000 |
| `icms_saida_aliquota_red_base_calc` | 330 (100%) | 0.0000 |
| `icms_fcp_aliquota` | 330 (100%) | 0.0000 |
| `icms_pode_desonerado` | 330 (100%) | 'NAO' |
| `icms_st_aliq_fcp` | 330 (100%) | 0.0000 |
| `pis_saida` | 330 (100%) | '07' |
| `pis_saida_aliquota` | 330 (100%) | 0.0000 |
| `cofins_saida` | 330 (100%) | '07' |
| `cofins_saida_aliquota` | 330 (100%) | 0.0000 |
| `ipi_cst` | 330 (100%) | '53' |
| `ipi_aliquota` | 330 (100%) | 0.0000 |
| `ipi_codigo_enquadramento` | 330 (100%) | '999' |
| `preco_cmv` | 330 (100%) | 0.0000 |
| `datahora_alteracao` | 330 (100%) | '2025-10-06 08:30:33' · '2026-03-30 14:02:33' |
| `ativo` | 330 (100%) | '1' |
| `genero` | 329 (100%) | '01' · '23' · '25' |
| `icms_difererimento_aliquota` | 329 (100%) | 0.0000 |

_Sempre vazias:_ `origem`, `icms_observacao_fiscal`, `icms_motivo_desonerado`, `icms_desonerado_aliquota`, `icms_indic_deduz_desonerado`, `icms_efetivo_aliquota`, `icms_efetivo_aliquota_red_base_calc`, `icms_st_aliquota`, `icms_st_red_base_calc_aliquota`, `icms_isencao_aliquota`, `icms_iva`, `icms_codigo_beneficio_fiscal`, `pis_nri`, `cofins_nri`, `ipi_ex`, `imendes_codigo_grupo`, `imendes_codigo_regra`, `imendes_datahora_alteracao`

### `unidade` — 40 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 40 (100%) | 1 · 2 · 3 |
| `descricao` | 40 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 40 (100%) | 1.0000 · 12.0000 · 3.0000 |
| `datahora_alteracao` | 40 (100%) | '2025-10-06 08:30:33' · '2026-03-30 11:54:18' |
| `ativo` | 40 (100%) | '1' |
| `nome` | 21 (52%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `categoria` — 26 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 26 (100%) | 1 · 2 · 3 |
| `nome` | 26 (100%) | 'PADRAO' · 'AGUARRAZ' · 'COLORIR 3,6L LUX' |
| `comissao` | 26 (100%) | 0.0000 |
| `pode_gourmet` | 26 (100%) | 'SIM' |
| `datahora_alteracao` | 26 (100%) | '2025-10-06 08:30:33' · '2026-03-30 11:53:54' |
| `ativo` | 26 (100%) | 1 |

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

### `fabricante` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'PADRAO' · '3M' · 'IQUINE' |
| `datahora_alteracao` | 6 (100%) | '2025-10-06 08:30:33' · '2026-03-30 11:53:47' |
| `ativo` | 6 (100%) | '1' |

### `fornecedor` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_empresa` | 2 (100%) | 1 |
| `id_estado` | 2 (100%) | 14 |
| `id_cidade` | 2 (100%) | 184 |
| `tipo` | 2 (100%) | 'J' |
| `tipo_fornecedor` | 2 (100%) | 'SEL' |
| `nome` | 2 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `razao_social` | 2 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' |
| `cnpj_cpf` | 2 (100%) | '00.000.000/0000-00' |
| `bairro` | 2 (100%) | 'SEM BAIRRO' |
| `fone` | 2 (100%) | '(  )     -   ' |
| `fax` | 2 (100%) | '(  )     -   ' |
| `ativo` | 2 (100%) | '1' |

_Sempre vazias:_ `id_planocontas`, `ie`, `endereco`, `numero`, `cep`, `email_site`, `obs`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_categoria` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2025-10-06 08:30:33' |
| `ativo` | 1 (100%) | 1 |

