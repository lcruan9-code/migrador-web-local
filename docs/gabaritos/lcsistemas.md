# Gabarito — LC Sistemas

> Extraído de uma migração real já entregue. Mostra **o que a migração deve
> produzir**. Use junto do `.txt` ao escrever os steps: onde o `.txt` for
> ambíguo, o gabarito mostra o que foi de fato gravado.

| | |
|---|---|
| Sistema (catálogo) | `lcsistemas` |
| Grupo / origem | mysql |
| Pasta do arquivo | `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\LC_SISTEMAS` |
| Script de mapeamento | `0 - SCRIPT PARA ADICIONAR PRODUTOS DE UMA BASE PARA OUTRA.txt` |
| Script de mapeamento | `01- UNIFICAR PRODUTOS, CLIENTES E CONTAS A RECEBER.txt` |
| Script de mapeamento | `1 - SCRIPT PRINCIPAL - COM NATUREZA DE OPERAÇÃO.txt` |
| Script de mapeamento | `1 - SCRIPT PRINCIPAL - DUAS EMPRESAS.txt` |
| Script de mapeamento | `1 - SCRIPT PRINCIPAL 320.txt` |
| Script de mapeamento | `1 - SCRIPT PRINCIPAL.txt` |
| Script de mapeamento | `10 - INSERT CLIENTE E CONTAS A RECEBER ENTRE DOIS BANCOS.txt` |
| Script de mapeamento | `2 - SCRIPT 2 BANCOS LC.txt` |
| Script de mapeamento | `3 - SCRIPT 3 BANCOS LC.txt` |
| Script de mapeamento | `4 - SCRIPT COM NF-e.txt` |
| Script de mapeamento | `5 - SCRIPT PADRAO.txt` |
| Script de mapeamento | `6 - SCRIPT.txt` |
| Script de mapeamento | `7 - CORRECAO TRIBUTOS EM CLIENTE.txt` |
| Script de mapeamento | `8 - CORRECAO TRIBUTOS MANUAL - EXTRAIDO DO PROGRAMA DE AJUSTE.txt` |
| Script de mapeamento | `9 - AJUSTE DE TRIBUTOS POR PLANILHA EM EXCEL.txt` |
| Script de mapeamento | `SCRIPT PARA UNIFICAR FORNECEDORES COM CLIENTES NA TABELA DE CLIENTES.txt` |
| Script de mapeamento | `SCRIPT PRINCIPAL 2.txt` |

## Volume por tabela

| Tabela de destino | Registros |
|---|---:|
| `estoque` | 624.156 |
| `vendadet` | 557.128 |
| `receber` | 216.124 |
| `recebimento` | 214.576 |
| `venda` | 199.041 |
| `nfcedet` | 85.694 |
| `nfcexml` | 37.969 |
| `produto` | 33.688 |
| `nfce` | 31.922 |
| `produtohistpreco` | 26.170 |
| `estoquesaldo` | 15.751 |
| `entradadet` | 15.565 |
| `produtocodfornecedor` | 11.565 |
| `ncm` | 11.156 |
| `balcaodet` | 8.438 |
| `pagar` | 5.949 |
| `cidades` | 5.565 |
| `ajusteestoque` | 3.469 |
| `entradapag` | 3.359 |
| `caixadet` | 1.858 |
| `balcao` | 1.594 |
| `nfedet` | 1.353 |
| `balcaorec` | 1.266 |
| `entrada` | 1.182 |
| `controlecaixatemp` | 1.103 |
| `cest` | 1.063 |
| `auditoria` | 968 |
| `cfop` | 615 |
| `pais` | 254 |
| `fornecedor` | 249 |
| `unidade` | 201 |
| `nfepag` | 168 |
| `nfe` | 162 |
| `cliente` | 145 |
| `planocontas` | 130 |
| `entradalote` | 111 |
| `lotedet` | 111 |
| `lote` | 100 |
| `nfecobr` | 77 |
| `estados` | 28 |
| `mde` | 23 |
| `cst` | 22 |
| `categoria` | 17 |
| `pagamento` | 17 |
| `fabricante` | 14 |
| `pc` | 8 |
| `configpdv` | 7 |
| `grupotributacao` | 6 |
| `caixa` | 4 |
| `usuario` | 4 |
| `funcao` | 2 |
| `nfceconfigserie` | 2 |
| `nfecce` | 2 |
| `centroresultado` | 1 |
| `config` | 1 |
| `contabilista` | 1 |
| `contamovimento` | 1 |
| `empresa` | 1 |
| `faltas` | 1 |
| `localestoque` | 1 |
| `mdeconfig` | 1 |
| `mdensu` | 1 |
| `nfceconfig` | 1 |
| `nfeaut` | 1 |
| `nfeconfig` | 1 |
| `subcategoria` | 1 |
| **TOTAL** | **2.120.164** |

## Colunas preenchidas, por tabela

Colunas ausentes desta lista ficaram vazias/zeradas em toda a migração —
não perca tempo mapeando o que o sistema de origem não tem.

### `estoque` — 624.156 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 624156 (100%) | 1 · 2 · 3 |
| `id_empresa` | 624156 (100%) | 1 |
| `id_localestoque` | 624156 (100%) | 1 |
| `id_controle` | 624156 (100%) | 1 · 2 · 3 |
| `id_produto` | 624156 (100%) | 2542 · 3570 · 3065 |
| `data_hora` | 624156 (100%) | '2016-09-12 18:04:07' · '2016-09-12 18:04:24' · '2016-09-12 18:47:15' |
| `operacao` | 624156 (100%) | 'E' · 'S' |
| `tipo` | 624156 (100%) | 'AE' · 'VF' · 'VN' |
| `descricao_tipo` | 624156 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' · 'VENDAS NO PDV (VF)' · 'VENDAS NO PDV (VN)' |
| `descricao` | 624156 (100%) | 'AJUSTE DE ESTOQUE RAPIDO' · 'CLIENTE FINAL' · 'SUMMIT' |
| `quantidade` | 624155 (100%) | 50.000 · 10.000 · 1.000 |

_Sempre vazias:_ `id_lote`

### `vendadet` — 557.128 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 557128 (100%) | 1 · 2 · 3 |
| `id_venda` | 557128 (100%) | 1 · 2 · 3 |
| `id_localestoque` | 557128 (100%) | 1 |
| `id_produto` | 557128 (100%) | 6872 · 6761 · 5620 |
| `id_usuario` | 557128 (100%) | 1 · 2 · 3 |
| `item` | 557128 (100%) | '001' · '002' · '003' |
| `preco` | 557128 (100%) | 3.250 · 3.200 · 3.750 |
| `quantidade_embalagem` | 557128 (100%) | 1.000 · 12.000 · 10.000 |
| `quantidade_devolvida` | 557128 (100%) | 0.0000 |
| `status` | 557128 (100%) | 'CT' · 'OK' · 'CL' |
| `tipo_preco` | 557128 (100%) | '1' · '3' · '2' |
| `quantidade` | 557127 (100%) | 1.000 · 5.000 · 2.000 |
| `total` | 557127 (100%) | 3.250 · 3.200 · 3.750 |
| `sub_total` | 557125 (100%) | 3.250 · 3.200 · 3.750 |
| `preco_custo` | 555860 (100%) | 1.750 · 1.780 · 1.850 |
| `desc_forma` | 396034 (71%) | '%' · '$' |
| `desconto` | 55133 (10%) | 50.000 · 1.110 · 33.330 |
| `valor_desconto` | 50795 (9%) | 1.750 · 2.000 · 12.000 |
| `acre_forma` | 425 (0%) | '%' |
| `acrescimo` | 66 (0%) | 5.000 · 1.870 |
| `valor_acrescimo` | 66 (0%) | 0.100 · 0.550 · 0.250 |

_Sempre vazias:_ `id_lote`

### `receber` — 216.124 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 216124 (100%) | 1 · 2 · 3 |
| `id_cliente` | 216124 (100%) | 1 · 4 · 5 |
| `id_usuario` | 216124 (100%) | 2 · 3 · 1 |
| `id_empresa` | 216124 (100%) | 1 |
| `id_pagamento` | 216124 (100%) | 1 · 7 · 8 |
| `id_planocontas` | 216124 (100%) | 29 |
| `id_contamovimento` | 216124 (100%) | 1 |
| `tipo` | 216124 (100%) | 'FV' · 'CC' |
| `status` | 216124 (100%) | 'CR' · 'CA' |
| `documento` | 216124 (100%) | '3' · '4' · '8' |
| `lancamento` | 216124 (100%) | '2016-09-12' · '2016-09-14' · '2016-09-15' |
| `emissao` | 216124 (100%) | '2016-09-12 18:47:15' · '2016-09-12 19:06:54' · '2016-09-12 19:21:56' |
| `vencimento` | 216124 (100%) | '2016-09-12' · '2016-09-14' · '2016-10-14' |
| `parcela` | 216124 (100%) | '1/1' · '1/2' · '2/2' |
| `valor_original` | 216124 (100%) | 0.500 · 48.220 · 1.750 |
| `id_operador` | 216123 (100%) | 1 · 2 · 3 |
| `valor_rec` | 206779 (96%) | 0.500 · 48.220 · 1.750 |
| `data_rec` | 206779 (96%) | '2016-09-12' · '2016-09-14' · '2016-09-21' |
| `historico` | 1511 (1%) | '\n Usuario: 2 - MARCIO ,Data Cancelamento: 2016-09-15 20:07 · 'Cliente Nonato.' · 'Referende a Conta: FV-147/191  -  RECEBIMENTO PARCIAL\nUSUA |
| `valor_arec` | 203 (0%) | 59.500 · 22.500 · 1.200 |

_Sempre vazias:_ `id_cobrador`, `id_vendedor`, `id_convenio`, `n_documento`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_desconto`, `agencia`, `conta`, `conciliado`, `numero_cheque`, `numero_boleto`, `obs`

### `recebimento` — 214.576 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 214576 (100%) | 1 · 2 · 3 |
| `id_empresa` | 214576 (100%) | 1 |
| `id_usuario` | 214576 (100%) | 1 · 2 · 3 |
| `id_pagamento` | 214576 (100%) | 1 · 4 · 8 |
| `tipo` | 214576 (100%) | 'AC' · 'VC' · 'VN' |
| `data_hora` | 214576 (100%) | '2018-08-14 17:40:20' · '2018-08-22 17:11:35' · '2018-08-22 17:14:15' |
| `valor` | 214455 (100%) | 106.380 · 30.000 · 12.900 |
| `id_caixa` | 214189 (100%) | 1 · 2 |
| `id_controle` | 192126 (90%) | 2 · 4 · 5 |
| `referente` | 22450 (10%) | 'ABERTURA DE CAIXA' · 'CARTAO' · 'DEP' |
| `numero_parcelas` | 10811 (5%) | '1' |

_Sempre vazias:_ `id_cartacredito`, `id_usuarioautorizo`, `numero_nsu`, `data_horaautorizo`

### `venda` — 199.041 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 199041 (100%) | 1 · 2 · 3 |
| `id_cliente` | 199041 (100%) | 1 · 59 · 60 |
| `id_usuario` | 199041 (100%) | 1 · 2 · 3 |
| `id_caixa` | 199041 (100%) | 1 · 2 |
| `id_empresa` | 199041 (100%) | 1 |
| `id_operador` | 199041 (100%) | 1 · 2 · 3 |
| `status` | 199041 (100%) | 'VCT' · 'VC' · 'VN' |
| `data_hora` | 199041 (100%) | '2018-08-14 17:52:53' · '2018-08-22 17:11:35' · '2018-08-22 17:12:38' |
| `emissor` | 199041 (100%) | 'NF' · 'NFC-e' |
| `total` | 197616 (99%) | 20.900 · 106.380 · 7.000 |
| `sub_total` | 197616 (99%) | 20.900 · 106.380 · 7.000 |
| `total_custo` | 189243 (95%) | 59.100 · 20.060 · 6.410 |
| `valor_recadado` | 187391 (94%) | 106.380 · 30.000 · 20.000 |
| `valor_troco` | 95747 (48%) | 7.100 · 6.500 · 11.500 |
| `obs` | 34677 (17%) | 'AGRADECEMOS A PREFERENCIA' · 'AGRADECEMOS A PREFERENCIA-VD:MARCIO' · '-VD:MARCIO' |
| `nfce` | 31922 (16%) | '1' · '2' · '3' |
| `datahora_cancelamento` | 12126 (6%) | '2018-08-14 17:52:53' · '2018-08-22 17:11:35' · '2018-08-22 17:12:38' |
| `id_usuariocancel` | 12069 (6%) | 1 · 2 · 3 |
| `valor_desconto` | 1800 (1%) | 0.250 · 0.600 · 0.150 |
| `id_balcao` | 1289 (1%) | 7 · 15 · 17 |
| `valor_acrescimo` | 5 (0%) | 9.500 · 1.930 · 3.000 |

_Sempre vazias:_ `id_os`, `id_gourmet`, `nf`, `coo`, `total_cmv`

### `nfcedet` — 85.694 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 85694 (100%) | 1 · 2 · 3 |
| `id_nfce` | 85694 (100%) | 1 · 2 · 3 |
| `id_produto` | 85694 (100%) | 6093 · 3133 · 2228 |
| `id_ncm` | 85694 (100%) | 9996 · 3961 · 5274 |
| `id_cest` | 85694 (100%) | 1 · 636 · 629 |
| `id_cfop` | 85694 (100%) | 289 · 355 |
| `id_unidade` | 85694 (100%) | 1 · 4 · 27 |
| `id_cst` | 85694 (100%) | 14 · 20 · 21 |
| `prod_cprod` | 85694 (100%) | '6093' · '3133' · '2228' |
| `prod_item` | 85694 (100%) | '001' · '002' · '003' |
| `prod_xprod` | 85694 (100%) | 'LAPIS LEONORA ESCOLAR SEXT S/BOR C/72 VD' · 'TINTA P/MARCA/Q/BRANCO 12X20ML COMPC/PT' · 'BLOCO PROMISS AMAR 50F C/20 GDE TILIBRA' |
| `prod_ncm` | 85694 (100%) | '91109000' · '32159000' · '48209000' |
| `prod_cfop` | 85694 (100%) | '5102' · '5405' |
| `prod_ucom` | 85694 (100%) | 'UN' · 'CX' · 'PT' |
| `prod_quantidadeembalagem` | 85694 (100%) | 1.000 · 10.000 · 12.000 |
| `prod_preco` | 85694 (100%) | 0.500 · 6.000 · 2.000 |
| `comb_ufcons` | 85694 (100%) | 'PA' |
| `icms_csosn` | 85694 (100%) | '102' · '400' · '500' |
| `pis_cst` | 85694 (100%) | '07' |
| `cofins_cst` | 85694 (100%) | '07' |
| `prod_quantidade` | 85693 (100%) | 1.000 · 10.000 · 7.000 |
| `prod_total` | 85693 (100%) | 0.500 · 6.000 · 2.000 |
| `prod_subtotal` | 85693 (100%) | 0.500 · 6.000 · 2.000 |
| `prod_cest` | 85660 (100%) | '0000000' · '1902600' · '1901900' |
| `prod_cean` | 85562 (100%) | '7897256239895' · '7896572027940' · '7891027151355' |
| `prod_tributos` | 80317 (94%) | 0.810 · 0.270 · 18.010 |
| `prod_desconto` | 6592 (8%) | 2.000 · 0.300 · 9.610 |

_Sempre vazias:_ `id_lote`, `prod_orig`, `prod_acrescimo`, `prod_infAdProd`, `comb_cprodanp`, `icms_cst`, `icms_pcredsn`, `icms_picms`, `icms_vicms`, `icms_modbc`, `icms_motdesicms`, `icms_vbc`, `icms_vcredicmssn`, `icms_vicmsdeson`, `icms_predbc`, `icms_picmsst`, `icms_pmvast`, `icms_vbcstret`, `icms_pst`, `icms_vicmsstret`, `icms_predbcst`, `icms_modbcst`, `icms_vbcst`, `icms_vicmsst`, `icms_vicmsop`, `icms_pdif`, `icms_vicmsdif`, `icms_vbcfcp`, `icms_pfcp`, `icms_vfcp`, `icms_vbcfcpst`, `icms_pfcpst`, `icms_vfcpst`, `icms_vbcfcpstret`, `icms_pfcpstret`, `icms_vfcpstret`, `pis_tipocalc`, `pis_vbc`, `pis_ppis`, `pis_vpis`
 _(+9)_

### `nfcexml` — 37.969 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 37969 (100%) | 1 · 2 · 3 |
| `id_nfce` | 37969 (100%) | 1 · 2 · 3 |
| `xml` | 37969 (100%) | '<?xml version=\"1.0\" encoding=\"UTF-8\"?><nfeProc versao=\ |

### `produto` — 33.688 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 33688 (100%) | 2048 · 2049 · 2050 |
| `id_grupotributacao` | 33688 (100%) | 3 · 5 · 4 |
| `id_categoria` | 33688 (100%) | 1 · 2 · 3 |
| `id_cfop` | 33688 (100%) | 289 · 355 · 1 |
| `id_cst` | 33688 (100%) | 14 · 20 · 15 |
| `id_ncm` | 33688 (100%) | 1 · 9996 · 5073 |
| `id_cest` | 33688 (100%) | 1 · 608 · 629 |
| `id_fabricante` | 33688 (100%) | 1 · 9 · 7 |
| `id_fornecedor` | 33688 (100%) | 1 · 2 · 5 |
| `id_unidade` | 33688 (100%) | 1 · 104 · 118 |
| `id_subcategoria` | 33688 (100%) | 1 |
| `pode_desconto` | 33688 (100%) | 'S' |
| `pode_balanca` | 33688 (100%) | 'N' |
| `pode_fracionado` | 33688 (100%) | 'N' · 'S' |
| `pode_lote` | 33688 (100%) | 'N' |
| `pode_comissao` | 33688 (100%) | 'S' · 'N' |
| `pode_lerpeso` | 33688 (100%) | 'N' |
| `pode_atualizarncm` | 33688 (100%) | 'S' |
| `datahora_cadastro` | 33688 (100%) | '2018-08-14 17:52:53' · '2022-01-07 17:27:13' · '2022-01-07 17:27:45' |
| `datahora_alteracao` | 33688 (100%) | '2018-08-14 17:52:53' · '2022-03-23 11:50:06' · '2022-07-02 09:12:02' |
| `qtd_embalagem` | 33688 (100%) | 1.000 · 12.000 · 10.000 |
| `tipo_produto` | 33688 (100%) | 'PRODUTO' |
| `observacoes` | 33688 (100%) | '\nPRODUTO DE MIGRACAO: 2023-06-16 17:50:39' · '\nhttps://api.cosmos.bluesoft.com.br/assets/product-placeho |
| `rms_med` | 33688 (100%) | ' .    .    .   - ' · ' .    .    .   -' |
| `med_podeatualizar` | 33688 (100%) | 'S' |
| `trib_pissaida` | 33688 (100%) | '07' |
| `trib_cofinssaida` | 33688 (100%) | '07' |
| `trib_genero` | 33688 (100%) | '00' · '85' · '48' |
| `preco_venda` | 33675 (100%) | 12.500 · 3.300 · 2.900 |
| `nome` | 33674 (100%) | 'CAIXA SAPATO 20X20X8 LASER NATAL 1193' · 'CAXEPO RISCADO 8X8X3 320 GABI' · 'POTE 7X7X9 SEM TAMPA  3MM GABI 654' |
| `ativo` | 33672 (100%) | '1' |
| `tipo_med` | 33302 (99%) | ' ' |
| `linha_med` | 33302 (99%) | ' ' |
| `med_classeterapeutica` | 33302 (99%) | ' ' |
| `med_unidademedida` | 33302 (99%) | ' ' |
| `med_usoprolongado` | 33302 (99%) | ' ' |
| `trib_ipisaida` | 33302 (99%) | '  ' |
| `preco_compra` | 33299 (99%) | 5.680 · 1.510 · 1.320 |
| `valor_compra` | 33299 (99%) | 5.680 · 1.510 · 1.320 |
| `preco_custo` | 33299 (99%) | 5.680 · 1.510 · 1.320 |
| `margem_lucro` | 33041 (98%) | 120.070 · 118.540 · 119.700 |
| `id_empresa` | 32143 (95%) | 1 |
| `codigo_barras` | 30480 (90%) | '7898435819969' · '7898229260205' · '7891634009247' |
| `custo_medio` | 29096 (86%) | 9.360 · 11.378 · 7.389 |
| `tabela_med` | 26975 (80%) | '   ' |
| `estoque` | 17775 (53%) | 1.000 · -2.000 · -1.000 |
| `ipi` | 10846 (32%) | 5.000 · 15.000 · 10.000 |
| `preco_venda2` | 8853 (26%) | 10.000 · 15.000 · 15.440 |
| `margem_lucro2` | 8358 (25%) | 27.070 · 17.100 · 71.230 |
| `referencia` | 7846 (23%) | '0000732' · '0002050' · '0002278' |
| `portaria_med` | 6327 (19%) | ' ' |
| `trib_icmsaliqsaida` | 3520 (10%) | 17.000 · 19.000 |
| `preco_venda3` | 2015 (6%) | 15.750 · 13.750 · 78.000 |
| `margem_lucro3` | 1932 (6%) | 39.880 · 9.820 · 88.360 |
| `valor_frete` | 1597 (5%) | 4.790 · 3.560 · 3.880 |
| `preco_venda4` | 642 (2%) | 5.000 · 48.750 · 26.210 |
| `margem_lucro4` | 612 (2%) | 31.580 · 137.810 · 6876.740 |
| `codigo` | 252 (1%) | '17891027210202' · '17898635100734' · '5040' |
| `qtd_minimapv2` | 83 (0%) | 5.000 · 1.000 · 10.000 |
| `estoque_minimo` | 16 (0%) | 10.000 · 20.000 · 9.000 |
| `descricao` | 14 (0%) | 'COLETOR DE ASSINATURAS TOPAZ -CONECÃâ¡ÃÆO USB' · 'LEITO BIOMETRICO DE IMPRESSÃÆO DIGITAL FINGKEY HAMSTER DX · 'IMP: 1010/1012/1015/1018/1020/1022/3015/3020/3030/3050/3052 |
| `desconto_max` | 6 (0%) | 100.000 · 50.000 · 6.100 |
| `desconto_max2` | 6 (0%) | 50.000 · 100.000 |
| `qtd_minimapv3` | 4 (0%) | 50.000 · 1000.000 · 500.000 |
| `desconto_max3` | 4 (0%) | 500.000 · 100.000 |
| `desconto_max4` | 4 (0%) | 1000.000 |
| `estoque_max` | 2 (0%) | 200.000 |
| `qtd_minimapv4` | 2 (0%) | 1000.000 |
| `margem_ideal` | 1 (0%) | 5.850 |

_Sempre vazias:_ `id_unidadeatacado2`, `id_unidadeatacado3`, `id_unidadeatacado4`, `id_unidadeembalagem`, `preco_antigo`, `preco_promocao`, `data_promocaoinicial`, `data_promocaofinal`, `comissao`, `comissao_valor`, `fidelidade_pontos`, `estoque_tara`, `qtd_diasvalidade`, `peso_bruto`, `peso_liquido`, `origem_produto`, `ex_tipi`, `foto`, `foto2`, `foto3`, `local`, `ref_cruzada1`, `ref_cruzada2`, `ref_cruzada3`, `ref_cruzada4`, `ref_cruzada5`, `ref_cruzada6`, `cod_ean`, `codigo_med`, `ref_anvisa_med`, `data_vigencia_med`, `edicao_pharmacos`, `comb_cprodanp`, `comb_descanp`, `med_precovendafpop`, `med_margemfpop`, `med_apresentacaofpop`, `trib_issaliqsaida`, `trib_icmsaliqredbasecalcsaida`, `trib_icmsobs`
 _(+4)_

### `nfce` — 31.922 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 31922 (100%) | 1 · 2 · 3 |
| `id_empresa` | 31922 (100%) | 1 |
| `id_venda` | 31922 (100%) | 109 · 138 · 159 |
| `id_cliente` | 31922 (100%) | 1 · 59 · 61 |
| `dados_status` | 31922 (100%) | 'Autorizado' · 'Cancelada' · 'Pendente' |
| `ide_chaNfe` | 31922 (100%) | '15180814177247000192650010000000011100000017' · '15180814177247000192650010000000021100000022' · '15180814177247000192650010000000031100000038' |
| `ide_numero` | 31922 (100%) | '1' · '2' · '3' |
| `ide_natOp` | 31922 (100%) | 'VENDA PDV NFC-e' |
| `ide_mod` | 31922 (100%) | '65' |
| `ide_serie` | 31922 (100%) | '1' · '2' |
| `ide_dhEmi` | 31922 (100%) | '2018-08-23 16:59:24' · '2018-08-24 08:21:48' · '2018-08-24 09:50:22' |
| `ide_tpamb` | 31922 (100%) | '1' |
| `ide_tpNF` | 31922 (100%) | '1' |
| `ide_idDest` | 31922 (100%) | '1' |
| `ide_tpEmis` | 31922 (100%) | '1' · '9' |
| `ide_finNFe` | 31922 (100%) | '1' |
| `ide_indFinal` | 31922 (100%) | '1' |
| `ide_indPres` | 31922 (100%) | '1' |
| `infAdic_infCpl` | 31922 (100%) | 'AGRADECEMOS A PREFERENCIA' · 'AGRADECEMOS A PREFERENCIA-VD:MARCIO' · '-VD:MARCIO' |
| `totais_vProd` | 31922 (100%) | 0.500 · 6.000 · 2.000 |
| `totais_vNF` | 31922 (100%) | 0.500 · 6.000 · 2.000 |
| `aut_qrcode` | 31922 (100%) | 'https://appnfc.sefa.pa.gov.br/portal/view/consultas/nfce/nf |
| `cont_datahora` | 31922 (100%) | '2018-08-23 16:59:24' · '2018-08-24 08:21:48' · '2018-08-24 09:50:22' |
| `cont_motivo` | 31922 (100%) | 'AUSENCIA DE INTERNET NO ESTABELECIMENTO' |
| `aut_status` | 31921 (100%) | '100' · '150' · '213' |
| `aut_motivo` | 31920 (100%) | 'Autorizado o uso da NF-e' · 'Autorizado o uso da NF-e, autorizacao fora de prazo' · 'Rejeicao: CNPJ-Base do Emitente difere do CNPJ-Base do Cert |
| `aut_digVal` | 31902 (100%) | 'cw/VgYiVce6pE9TrhQohytl2vDU=' · 'FQLrfaYYYwj9wEHCQhBKYIYQaMk=' · 'z/Ir/r9/bNoJ2VXYJZm5ffCF0X8=' |
| `aut_protocolo` | 31875 (100%) | '315180284023564' · '315180284533371' · '315180284673647' |
| `totais_vTributos` | 30715 (96%) | 0.810 · 0.270 · 18.010 |
| `totais_vDesc` | 1377 (4%) | 2.000 · 0.300 · 12.490 |
| `dest_cpfcnpj` | 727 (2%) | '60401141268' · '28674198000108' · '32354875819' |
| `dest_xnome` | 139 (0%) | 'EMATER-PARA' · 'BOI PURO ALIMENTOS' · 'CLINICA E LABORATORIA MARIA GUACELES' |
| `aut_cancdatahora` | 61 (0%) | '2018-09-06 17:01:24' · '2018-10-01 10:53:32' · '2018-11-12 15:48:29' |
| `aut_cancprot` | 61 (0%) | '315180301759385' · '315180331589509' · '315180384023641' |
| `aut_cancstatus` | 61 (0%) | '135' |
| `aut_canmotivo` | 61 (0%) | 'Evento registrado e vinculado a NF-e' |

_Sempre vazias:_ `ide_indPag`, `totais_vBC`, `totais_vICMS`, `totais_vICMSDeson`, `totais_vfcp`, `totais_vBCST`, `totais_vST`, `totais_vfcpst`, `totais_vfcpstret`, `totais_vFrete`, `totais_vSeg`, `totais_vII`, `totais_vIPI`, `totais_vPIS`, `totais_vCOFINS`, `totais_vOutro`, `aut_datahora`, `aut_inutdatahora`, `aut_inutprot`, `aut_inutcstatus`, `aut_inutmotivo`

### `produtohistpreco` — 26.170 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 26170 (100%) | 1 · 2 · 3 |
| `id_produto` | 26170 (100%) | 6488 · 7477 · 3550 |
| `id_usuario` | 26170 (100%) | 2 · 1 · 3 |
| `tipo_preco` | 26170 (100%) | 'PV-1' · 'PV-2' · 'PV-3' |
| `data_hora` | 26170 (100%) | '2018-10-02 08:39:08' · '2018-10-02 08:47:01' · '2018-10-02 09:16:07' |
| `descricao` | 26170 (100%) | 'CAD. DE PRODUTOS' · 'NOTA DE ENTRADA (299)' · 'NOTA DE ENTRADA (300)' |
| `preco_custo` | 26133 (100%) | 2.840 · 1.210 · 40.870 |
| `preco_custo_antigo` | 26071 (100%) | 2.840 · 1.210 · 40.870 |
| `preco_compra` | 25839 (99%) | 2.840 · 0.990 · 35.540 |
| `margem` | 25406 (97%) | 58.450 · 60.330 · 48.760 |
| `preco_venda` | 25347 (97%) | 4.500 · 1.940 · 1.800 |
| `preco_venda_antigo` | 22408 (86%) | 5.250 · 90.000 · 0.270 |
| `margem_antiga` | 22196 (85%) | 84.860 · 65.570 · 80.000 |

_Sempre vazias:_ `descricao_tipo`

### `estoquesaldo` — 15.751 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15751 (100%) | 1 · 2 · 3 |
| `id_empresa` | 15751 (100%) | 1 |
| `id_produto` | 15751 (100%) | 2059 · 2064 · 2079 |
| `id_localestoque` | 15751 (100%) | 1 |
| `datahora_alteracao` | 15751 (100%) | '2018-08-14 17:52:53' · '2022-03-30 11:31:48' · '2023-03-07 09:59:22' |
| `quantidade` | 15104 (96%) | 1.000 · -2.000 · -1.000 |

### `entradadet` — 15.565 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 15565 (100%) | 1 · 2 · 3 |
| `id_entrada` | 15565 (100%) | 299 · 300 · 301 |
| `id_produto` | 15565 (100%) | 5929 · 5919 · 10088 |
| `id_ncm` | 15565 (100%) | 5270 · 5269 · 9934 |
| `id_cst` | 15565 (100%) | 1 · 13 · 2 |
| `id_cfop` | 15565 (100%) | 440 · 289 · 439 |
| `conferido` | 15565 (100%) | 'NAO' |
| `id_unidade` | 15565 (100%) | 27 · 1 · 16 |
| `item` | 15565 (100%) | '1' · '2' · '3' |
| `codigo` | 15565 (100%) | '08194-19' · '41184-19' · '48171-19' |
| `preco` | 15565 (100%) | 27.770 · 5.730 · 27.430 |
| `preco_custo` | 15565 (100%) | 27.770 · 5.730 · 27.430 |
| `preco_venda` | 15565 (100%) | 50.000 · 12.000 · 46.000 |
| `quantidade_entrada` | 15565 (100%) | 8.000 · 40.000 · 12.000 |
| `quantidade_embalagem` | 15565 (100%) | 1.000 · 2.000 · 4.000 |
| `quantidade` | 15565 (100%) | 8.000 · 40.000 · 12.000 |
| `total` | 15565 (100%) | 222.160 · 229.200 · 219.440 |
| `sub_total` | 15565 (100%) | 222.160 · 229.200 · 219.440 |
| `margem` | 15539 (100%) | 80.050 · 109.420 · 67.700 |
| `base_calculo` | 13902 (89%) | 248.550 · 241.350 · 219.460 |
| `icms` | 13902 (89%) | 17.398 · 16.894 · 15.362 |
| `aliquota_icms` | 13902 (89%) | 7.000 · 17.000 · 4.000 |
| `cst_ipi` | 13256 (85%) | '50' · '53' · '07' |
| `cst_pis` | 13256 (85%) | '01' · '04' · '06' |
| `cst_cofins` | 13256 (85%) | '01' · '04' · '06' |
| `base_calculocofins` | 12006 (77%) | 105.600 · 158.400 · 105.000 |
| `base_calculopis` | 11928 (77%) | 105.600 · 158.400 · 105.000 |
| `aliquota_cofins` | 11771 (76%) | 7.600 · 3.000 · 9.650 |
| `cofins` | 11768 (76%) | 8.030 · 8.020 · 12.040 |
| `ipi_codigoenquadramento` | 11734 (75%) | '999' · '338' · '001' |
| `aliquota_pis` | 11693 (75%) | 1.650 · 0.650 · 2.100 |
| `pis` | 11689 (75%) | 1.740 · 1.750 · 2.620 |
| `ipi` | 6986 (45%) | 23.898 · 11.295 · 14.200 |
| `aliquota_ipi` | 6986 (45%) | 15.000 · 20.000 · 10.000 |
| `base_calculoipi` | 5933 (38%) | 105.600 · 158.400 · 105.000 |
| `preco_compra` | 4448 (29%) | 136.930 · 24.350 · 14.480 |
| `valor_compra` | 4448 (29%) | 150.620 · 26.790 · 15.640 |
| `preco_vendaatual` | 4448 (29%) | 125.000 · 48.000 · 32.000 |
| `preco_sugerido` | 4448 (29%) | 150.620 · 26.790 · 15.640 |
| `margem_atual` | 4440 (29%) | 82.750 · 79.171 · 104.604 |
| `preco_venda2` | 3615 (23%) | 33.200 · 25.000 · 2.250 |
| `margem2` | 3608 (23%) | 60.000 · 92.160 · 75.780 |
| `custo_medio` | 1974 (13%) | 68.400 · 2.760 · 2.887 |
| `valor_seguro` | 1043 (7%) | 7.790 · 18.190 · 1.620 |
| `preco_venda3` | 815 (5%) | 0.560 · 0.800 · 1.770 |
| `margem3` | 814 (5%) | 60.010 · 53.850 · 60.000 |
| `preco_venda4` | 378 (2%) | 0.080 · 6.500 · 7.000 |
| `margem4` | 377 (2%) | 60.000 · 60.490 · 59.450 |
| `valor_outro` | 351 (2%) | 0.930 · 2.180 · 0.190 |
| `valor_desconto` | 269 (2%) | 20.970 · 48.970 · 4.370 |
| `qtde_minima2` | 133 (1%) | 20.000 · 15.000 · 5.000 |
| `base_calculost` | 39 (0%) | 169.830 · 305.130 · 63.880 |
| `icmsst` | 39 (0%) | 25.280 · 38.420 · 9.300 |
| `aliquota_icmsst` | 39 (0%) | 17.000 |
| `aliquota_redbasecalculo` | 14 (0%) | 26.570 · 26.571 · 26.569 |

_Sempre vazias:_ `id_lote`, `cmv`, `margem_ideal`, `qtde_minima3`, `qtde_minima4`, `desconto_maximo`, `quantidade_conferida`, `valor_frete`, `aliquota_redbasecalculost`, `qtdebasecalculo_pis`, `qtdebasecalculo_cofins`

### `produtocodfornecedor` — 11.565 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11565 (100%) | 1 · 2 · 3 |
| `codigo` | 11565 (100%) | '08194-19' · '41184-19' · '48171-19' |
| `quantidade_embalagem` | 11565 (100%) | 1.000 |
| `id_produto` | 11565 (100%) | 5929 · 5919 · 10088 |
| `id_fornecedor` | 11565 (100%) | 108 · 109 · 7 |

### `ncm` — 11.156 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 11156 (100%) | 1 · 2 · 3 |
| `codigo` | 11156 (100%) | '00000000' · '1012900' · '1013000' |
| `ativo` | 11156 (100%) | '1' |
| `descricao` | 11120 (100%) | 'PADRAO' · 'CAVALOS VIVOS,EXCETO REPRODUTORES DE RACA PURA' · 'ASININOS' |
| `aliquota_nacional` | 11119 (100%) | 4.200 · 13.450 · 17.260 |
| `aliquota_internacional` | 11119 (100%) | 7.220 · 8.190 · 6.200 |
| `aliquota_estadual` | 6756 (61%) | 7.000 · 17.000 · 21.000 |
| `aliquota_municipal` | 1093 (10%) | 5.000 · 3.000 · 4.000 |

_Sempre vazias:_ `vigenciainicio`, `vigenciafim`, `chave`, `versao`

### `balcaodet` — 8.438 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8438 (100%) | 1 · 2 · 3 |
| `id_balcao` | 8438 (100%) | 1 · 2 · 3 |
| `item` | 8438 (100%) | '1' · '2' · '3' |
| `id_produto` | 8438 (100%) | 6546 · 6455 · 5638 |
| `preco` | 8438 (100%) | 60.000 · 75.280 · 0.300 |
| `total` | 8438 (100%) | 60.000 · 75.280 · 30.000 |
| `sub_total` | 8438 (100%) | 60.000 · 75.280 · 30.000 |
| `quantidade` | 8438 (100%) | 1.000 · 100.000 · 30.000 |
| `tipo_preco` | 8438 (100%) | '1' · '3' · '2' |
| `desc_forma` | 5818 (69%) | '%' |
| `acre_forma` | 435 (5%) | '%' |
| `valor_desconto` | 32 (0%) | 20.900 · 9.000 · 49.500 |
| `desconto` | 32 (0%) | 11.000 · 5.000 · 5.500 |

_Sempre vazias:_ `id_lote`, `acrescimo`, `valor_acrescimo`

### `pagar` — 5.949 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5949 (100%) | 1 · 2 · 3 |
| `id_usuario` | 5949 (100%) | 2 · 1 · 3 |
| `id_empresa` | 5949 (100%) | 1 |
| `id_pagamento` | 5949 (100%) | 1 · 8 · 6 |
| `id_planocontas` | 5949 (100%) | 64 · 65 · 109 |
| `id_fornecedor` | 5949 (100%) | 25 · 26 · 27 |
| `id_contamovimento` | 5949 (100%) | 1 |
| `tipo` | 5949 (100%) | 'FP' · 'PC' · 'FE' |
| `status` | 5949 (100%) | 'CP' · 'CA' |
| `lancamento` | 5949 (100%) | '2016-09-15' · '2016-09-18' · '2016-09-01' |
| `emissao` | 5949 (100%) | '2016-09-15 21:09:42' · '2016-09-18 09:47:49' · '2016-09-18 10:22:53' |
| `vencimento` | 5949 (100%) | '2016-09-16' · '2016-09-20' · '2016-10-03' |
| `parcela` | 5949 (100%) | '1/1' · '1/5' · '2/5' |
| `valor_original` | 5949 (100%) | 300.000 · 160.000 · 714.470 |
| `valor` | 5949 (100%) | 300.000 · 160.000 · 714.470 |
| `historico` | 5923 (100%) | 'NOVO: por 2-MARCIO as 15/09/2016 21:09:56 vencimento: 20160 · 'NOVO: por 2-MARCIO as 18/09/2016 09:48:13 vencimento: 20160 · 'NOVO: por 2-MARCIO as 18/09/2016 10:23:17 vencimento: 20161 |
| `documento` | 5804 (98%) | '4040' · '00' · '190378/01' |
| `valor_pag` | 5687 (96%) | 300.000 · 160.000 · 714.470 |
| `data_pag` | 5687 (96%) | '2016-09-16' · '2016-09-21' · '2016-09-28' |
| `valor_arec` | 5671 (95%) | 160.000 · 714.470 · 714.460 |
| `numero_nf` | 4240 (71%) | '657350' · '67566' · '659088' |
| `numero_boleto` | 4240 (71%) | '657350-01' · '657350-02' · '657350-03' |
| `obs` | 276 (5%) | 'Magno Contabil.' · 'MENSALIDADE SISTEMA ' · 'CartÃÂ£o de Credito Makro' |
| `juros_pag` | 12 (0%) | 10.000 · 12.490 · 25.000 |
| `multa` | 1 (0%) | 20.000 |
| `juros` | 1 (0%) | 3.000 |

_Sempre vazias:_ `competencia`, `valor_desc`, `multa_pag`, `agencia`, `conta`, `conciliado`, `numero_cheque`

### `cidades` — 5.565 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 5565 (100%) | 1 · 2 · 3 |
| `codigocidade` | 5565 (100%) | '1100148' · '1100320' · '1100346' |
| `iduf` | 5565 (100%) | '11' · '12' · '13' |
| `nome` | 5565 (100%) | 'Nova Brasilandia DOeste' · 'Sao Miguel do Guapore' · 'Alvorada DOeste' |

### `ajusteestoque` — 3.469 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3469 (100%) | 1 · 2 · 3 |
| `id_empresa` | 3469 (100%) | 1 |
| `id_localestoque` | 3469 (100%) | 1 |
| `id_usuario` | 3469 (100%) | 1 · 2 |
| `id_produto` | 3469 (100%) | 2055 · 2059 · 2112 |
| `diferenca` | 3469 (100%) | 1.000 · 19.000 · 20.000 |
| `data_hora` | 3469 (100%) | '2018-08-14 23:59:59' · '2018-08-23 09:29:10' · '2018-08-23 11:36:34' |
| `status` | 3469 (100%) | 'AEC' |
| `estoque_desejado` | 3457 (100%) | 1.000 · 19.000 · 20.000 |
| `estoque_antigo` | 201 (6%) | 49.000 · 16.000 · 309.000 |

_Sempre vazias:_ `id_lote`, `obs`

### `entradapag` — 3.359 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 3359 (100%) | 1 · 2 · 3 |
| `id_entrada` | 3359 (100%) | 299 · 300 · 301 |
| `id_pagamento` | 3359 (100%) | 46 · 1 |
| `id_planocontas` | 3359 (100%) | 109 · 34 |
| `id_contamovimento` | 3359 (100%) | 1 |
| `codigo` | 3359 (100%) | '001' · '002' · '003' |
| `vencimento` | 3359 (100%) | '2019-02-15' · '2019-02-25' · '2019-03-07' |
| `valor` | 3359 (100%) | 1237.130 · 1240.610 · 342.340 |
| `dados_lancamento` | 3198 (95%) | '2019-01-03' · '2019-01-06' · '2019-01-08' |

### `caixadet` — 1.858 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1858 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1858 (100%) | 1 |
| `data_hora_abertura` | 1858 (100%) | '2018-08-14 17:40:20' · '2018-08-22 18:30:50' · '2018-08-22 19:34:49' |
| `id_operador` | 1858 (100%) | 1 · 2 · 3 |
| `id_supervisor` | 1858 (100%) | 1 · 2 · 3 |
| `id_caixa` | 1858 (100%) | 1 · 2 |
| `data_hora_fechamento` | 1857 (100%) | '2018-08-22 18:30:41' · '2018-08-22 19:16:38' · '2018-08-22 19:37:55' |

### `balcao` — 1.594 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1594 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1594 (100%) | 1 |
| `id_usuario` | 1594 (100%) | 3 · 2 · 4 |
| `id_cliente` | 1594 (100%) | 1 · 60 · 65 |
| `data_hora` | 1594 (100%) | '2018-08-23 16:54:54' · '2018-08-29 10:28:03' · '2018-08-30 15:50:07' |
| `total` | 1594 (100%) | 60.000 · 75.280 · 45.900 |
| `sub_total` | 1594 (100%) | 60.000 · 75.280 · 45.900 |
| `status` | 1594 (100%) | 'EX' · 'PF' · 'OC' |
| `id_usuarioex` | 296 (19%) | 2 |
| `data_horaex` | 296 (19%) | '2020-10-10 17:58:52' · '2019-03-02 18:55:39' · '2019-03-02 18:49:57' |
| `valor_desconto` | 2 (0%) | 10.600 · 0.540 |

_Sempre vazias:_ `id_balcaosb`, `id_orcamento`, `valor_acrescimo`, `historico`, `obs`, `consumidor_nome`, `consumidor_endereco`, `consumidor_numero`, `consumidor_complemento`, `consumidor_bairro`, `consumidor_obs`

### `nfedet` — 1.353 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1353 (100%) | 34 · 35 · 36 |
| `id_nfe` | 1353 (100%) | 1 · 2 · 3 |
| `id_produto` | 1353 (100%) | 8928 · 8927 · 8929 |
| `id_ncm` | 1353 (100%) | 3960 · 3959 · 5233 |
| `id_cfop` | 1353 (100%) | 289 · 440 |
| `id_unidade` | 1353 (100%) | 10 · 1 · 18 |
| `id_cst` | 1353 (100%) | 14 · 20 |
| `item` | 1353 (100%) | '1' · '2' · '3' |
| `quantidade` | 1353 (100%) | 3.000 · 4.000 · 1.000 |
| `preco` | 1353 (100%) | 10.000 · 20.000 · 14.000 |
| `total` | 1353 (100%) | 30.000 · 80.000 · 56.000 |
| `subtotal` | 1353 (100%) | 30.000 · 80.000 · 56.000 |
| `csosn` | 1353 (100%) | '102' · '400' |
| `cst` | 1353 (100%) | '102' · '400' |
| `ipi` | 1353 (100%) | '07' · '  ' |
| `pis` | 1353 (100%) | '07' |
| `cofins` | 1353 (100%) | '07' |
| `ufcons` | 1353 (100%) | '  ' |
| `valor_desconto` | 56 (4%) | 10.500 · 1.750 · 49.230 |
| `ipi_tipocalc` | 3 (0%) | '  ' |
| `pis_tipocalc` | 3 (0%) | '  ' |
| `pisst_tipocalc` | 3 (0%) | '  ' |
| `cofins_tipocalc` | 3 (0%) | '  ' |
| `cofinsst_tipocalc` | 3 (0%) | '  ' |

_Sempre vazias:_ `id_saida`, `id_lote`, `id_cest`, `cprod`, `codigo_barras`, `desconto`, `frete`, `seguro`, `outros`, `xped`, `nitemped`, `infadprod`, `orig`, `pcredsn`, `picms`, `vicms`, `modbc`, `motdesicms`, `vbc`, `vcredicmssn`, `vicmsdeson`, `predbc`, `picmsst`, `pmvast`, `vbcstret`, `icms_pst`, `vicmsstret`, `predbcst`, `modbcst`, `vbcst`, `vicmsst`, `vicmsop`, `pdif`, `vicmsdif`, `icms_vbcfcp`, `icms_vfcp`, `icms_pfcp`, `icms_vbcfcpstret`, `icms_pfcpstret`, `icms_vfcpstret`
 _(+60)_

### `balcaorec` — 1.266 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1266 (100%) | 1 · 2 · 3 |
| `id_balcao` | 1266 (100%) | 7 · 8 · 9 |
| `id_pagamento` | 1266 (100%) | 1 · 8 · 53 |
| `id_usuario` | 1266 (100%) | 2 · 3 · 4 |
| `id_empresa` | 1266 (100%) | 1 |
| `valor` | 1266 (100%) | 55.000 · 231.000 · 215.100 |
| `numero_parcelas` | 12 (1%) | '1' |

### `entrada` — 1.182 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1182 (100%) | 1 · 2 · 3 |
| `id_empresa` | 1182 (100%) | 1 |
| `id_localestoque` | 1182 (100%) | 1 |
| `id_fornecedor` | 1182 (100%) | 8 · 11 · 18 |
| `id_usuario` | 1182 (100%) | 2 · 3 · 1 |
| `numero_nf` | 1182 (100%) | '136660' · '136710' · '190378' |
| `mod_docfiscal` | 1182 (100%) | '55' |
| `natureza` | 1182 (100%) | 'SAIDA BONIFICACAO VERBA SELL OUT' · 'VENDA MERCADORIA ADQUIRIDA TERCEIROS' · 'VENDA DE MERC. ADQUIRIDA DE TERCEIROS' |
| `chave_nfe` | 1182 (100%) | '43160873827982000163550010001366601990182640' · '43160873827982000163550010001367101117622155' · '41160901149110000182550010001903781410667570' |
| `data_emissao` | 1182 (100%) | '2016-08-25' · '2016-09-02' · '2016-09-20' |
| `status` | 1182 (100%) | 'CC' · 'CL' · 'CS' |
| `tipo` | 1182 (100%) | 'COMPRAS' · 'BONIFICACAO' |
| `data_hora` | 1182 (100%) | '2016-09-14 10:43:26' · '2016-09-14 10:57:41' · '2016-09-16 16:36:19' |
| `valor_total_produtos` | 1182 (100%) | 90.180 · 261.140 · 2041.310 |
| `valor_total_nota` | 1182 (100%) | 90.180 · 261.140 · 2041.310 |
| `valor_icms` | 1090 (92%) | 3.610 · 10.440 · 81.640 |
| `valor_basecalcicms` | 1089 (92%) | 90.180 · 261.140 · 2041.310 |
| `serie` | 1083 (92%) | '1' · '4' · '6' |
| `obs` | 1075 (91%) | 'FAVOR, ENVIAR JUNTO COM OS PEDIDOS 113968 E 113969Represent · 'FAVOR,ENVIAR JUNTO COM OS PEDIDOS 113968,113969 E 114009Rep · 'PRODUTOS IMPORTADOS 4% ICMS -RESOL. 13/2012 EXCECAO:RESOL.  |
| `valor_total_cofins` | 1052 (89%) | 155.150 · 187.080 · 54.140 |
| `valor_total_pis` | 1051 (89%) | 33.680 · 40.620 · 11.790 |
| `data_entradasaida` | 901 (76%) | '2016-08-25' · '2016-09-02' · '2016-09-21' |
| `valor_total_ipi` | 684 (58%) | 118.340 · 268.630 · 132.430 |
| `tipo_frete` | 538 (46%) | '9' · '1' · '2' |
| `valor_frete` | 78 (7%) | 90.000 · 13.100 · 95.240 |
| `outras_despesas` | 58 (5%) | 2.500 · 59.900 · 7.500 |
| `valor_icms_substituicao` | 30 (3%) | 12.380 · 36.410 · 56.100 |
| `valor_desconto` | 21 (2%) | 119.830 · 95.000 · 110.840 |
| `valor_basecalcicmsst` | 15 (1%) | 169.830 · 305.130 · 902.280 |

_Sempre vazias:_ `id_transferencia`, `id_cfop`, `valor_seguro`, `valor_dois`, `valor_total_tributos`

### `controlecaixatemp` — 1.103 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id_empresa` | 1103 (100%) | 1 |
| `datahora_peracao` | 1103 (100%) | '2022-02-04 00:00:00' · '2022-02-01 00:00:00' · '2022-02-02 00:00:00' |
| `valor` | 1103 (100%) | 138.9 · 15 · 240 |
| `conta_movimento` | 1103 (100%) | 'CAIXA EMPRESA' |
| `plano_contas` | 1103 (100%) | '1.01.01.01.0001 Vendas' · '2.01.01.07.0001 Compras de Mercadorias' · '2.01.04.01.0001 PARTICULAR - ALIMENTACAO' |
| `tipo_documento` | 1103 (100%) | 'FV' · 'FE' · 'FP' |
| `id_contamovimento` | 1103 (100%) | 1 |
| `id_planocontas` | 1103 (100%) | 29 · 109 · 142 |
| `id_formapagmento` | 1103 (100%) | 8 · 7 · 1 |
| `id_documento` | 1103 (100%) | 156496 · 156725 · 156730 |
| `credito` | 1079 (98%) | 138.9 · 15 · 240 |
| `debito` | 24 (2%) | 1452.51 · 915.98 · 1351.38 |
| `historico` | 8 (1%) | 'Compras cartÃ£o Priscila ' · 'Pedreiro Val' · 'Tijolo' |

_Sempre vazias:_ `id`, `formapagamento`, `documento`

### `cest` — 1.063 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1063 (100%) | 1 · 2 · 3 |
| `cest` | 1063 (100%) | '0000000' · '0104400' · '0104500' |
| `ncm` | 1060 (100%) | '00000000' · '84311010' · '8431492' |
| `descricao` | 1030 (97%) | 'Padrao' · 'Partes para macacos do item 43.0' · 'Partes reconhecÃ?ÃÂ­veis como exclusiva ou principalmente |

### `auditoria` — 968 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 968 (100%) | 1 · 2 · 3 |
| `id_empresa` | 968 (100%) | 1 |
| `data_hora` | 968 (100%) | '2018-08-14 17:12:05' · '2018-08-22 18:53:38' · '2018-08-22 18:53:42' |
| `operacao` | 968 (100%) | 'ERRO' |
| `local` | 968 (100%) | 'Configuracao.ConfigTela' · 'Produto.ProdutoTela' · 'Balcao.BalcaoImpressao' |
| `metodo` | 968 (100%) | 'registroOnline' · 'gravar' · 'impressaoBobinaSwedaSI300S' |
| `descricao` | 968 (100%) | 'Erro de transporte HTTP: java.net.ConnectException: Connect · '-1java.util.ArrayList.elementData(ArrayList.java:418)\njava |
| `id_usuario` | 918 (95%) | 2 · 3 · 1 |

### `cfop` — 615 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 615 (100%) | 1 · 2 · 3 |
| `codigocfop` | 615 (100%) | '1000' · '1100' · '1101' |
| `descricao` | 615 (100%) | 'ENTRADAS OU AQUISICOES DE SERVICOS DO ESTADO' · 'COMPRAS PARA INDUSTRIALIZACAO, PRODUCAO RURAL, COMERCIALIZA · 'COMPRA PARA INDUSTRIALIZACAO OU PRODUCAO RURAL (NR AJUSTE S |
| `ativo` | 615 (100%) | '1' |
| `aplicacao` | 567 (92%) | 'CLASSIFICAM-SE, NESTE GRUPO, AS OPERACOES OU PRESTACOES EM  · '(NR AJUSTE SINIEF 05/2005) (DECRETO NO 28.868, DE 31/01/200 · 'COMPRA DE MERCADORIA A SER UTILIZADA EM PROCESSO DE INDUSTR |

### `pais` — 254 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 254 (100%) | 1 · 2 · 3 |
| `codigo` | 254 (100%) | '132' · '7560' · '153' |
| `nome` | 254 (100%) | 'AFEGANISTAO' · 'AFRICA DO SUL' · 'ALAND, ILHAS' |

### `fornecedor` — 249 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 249 (100%) | 1 · 2 · 3 |
| `nome` | 249 (100%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PR ARMARINHO E ARTESANATO LTDA - ME' |
| `cnpj_cpf` | 249 (100%) | '00.000.000/0000-00' · '10.352.802/0001-14' · '83.384.503/0001-35' |
| `id_estado` | 249 (100%) | 14 · 17 · 24 |
| `id_cidade` | 249 (100%) | 217 · 4036 · 3866 |
| `id_empresa` | 249 (100%) | 1 |
| `ativo` | 249 (100%) | '1' |
| `tipo` | 249 (100%) | 'J' · 'F' |
| `tipo_fornecedor` | 249 (100%) | 'SEL' · 'Atacadista' · 'Varejista' |
| `endereco` | 246 (99%) | 'AV. FRANCISCO VALADARES, 24' · 'AV. JOSE BONIFÃÆÃÂCIO, 1790' · 'AVENIDA CANAL DO RIO TIMBO, 760' |
| `cep` | 245 (98%) | '36.020-420' · '66.063-425' · '21.061-280' |
| `bairro` | 244 (98%) | 'SEM BAIRRO' · 'VILA IDEAL' · 'SÃÆÃâO BRAS' |
| `razao_social` | 227 (91%) | 'PADRAO' · 'AJUSTE DE ESTOQUE' · 'PR ARMARINHO E ARTESANATO LTDA - ME' |
| `fone` | 227 (91%) | '(  )    -    ' · '(91)9830-1100' · '(91)3751-4301' |
| `fax` | 227 (91%) | '(  )    -    ' · '(91)3751-5367' · '(91)0800-7269' |
| `numero` | 222 (89%) | '437' · '349' · '1353' |
| `ie` | 217 (87%) | '0010912170093' · '152293507' · '82582363' |

_Sempre vazias:_ `id_planoContas`, `email_site`, `obs`

### `unidade` — 201 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 201 (100%) | 1 · 2 · 3 |
| `descricao` | 201 (100%) | 'UN' · 'BD' · 'CM' |
| `fator_conversao` | 201 (100%) | 1.000 · 12.000 · 2.000 |
| `ativo` | 201 (100%) | '1' |
| `datahora_alteracao` | 189 (94%) | '2018-08-14 17:52:53' · '2023-06-16 17:45:52' |
| `nome` | 184 (92%) | 'UNIDADE' · 'CAIXA' · 'DUZIA' |

### `nfepag` — 168 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 168 (100%) | 4 · 10 · 13 |
| `id_nfe` | 168 (100%) | 1 · 2 · 3 |
| `id_pagamento` | 168 (100%) | 1 · 47 · 46 |
| `detTpag` | 168 (100%) | '01' · '90' · '15' |
| `detVpag` | 167 (99%) | 585.000 · 236.050 · 64.000 |

_Sempre vazias:_ `indPag`

### `nfe` — 162 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 162 (100%) | 1 · 2 · 3 |
| `id_usuario` | 162 (100%) | 2 · 1 |
| `id_empresa` | 162 (100%) | 1 |
| `dados_idcfop` | 162 (100%) | 289 · 440 |
| `destinatario_idcliente` | 162 (100%) | 62 · 66 · 65 |
| `chave_nfe` | 162 (100%) | '15190214177247000192550010000000021100000020' · '15190214177247000192550010000000031100000035' · '15190414177247000192550010000000031100000032' |
| `protocolo` | 162 (100%) | '415190004051897' · '415190004960375' · 'null' |
| `recibo` | 162 (100%) | 'null' |
| `situacao` | 162 (100%) | 'Autorizado o uso da NF-e' · '\nO valor 03 do elemento serie nÃ£o Ã© vÃ¡lido.O valor 03 d · 'Cancelada' |
| `ambiente` | 162 (100%) | '1' |
| `pode_estoque` | 162 (100%) | 'S' |
| `dados_natuope` | 162 (100%) | 'VENDA DE MERC. ADQUIRIDA OU RECEBIDA DE TERCEIROS' · 'VENDA DE MERCADORIA ADQUIRIDA OU RECEBIDA DE TERC' |
| `dados_n_nota` | 162 (100%) | '2' · '3' · '03' |
| `dados_serie` | 162 (100%) | '1' · '03' |
| `dados_tpnf` | 162 (100%) | '1' |
| `dados_dataemissao` | 162 (100%) | '2019-02-11' · '2019-02-20' · '2019-04-04' |
| `dados_finalidade` | 162 (100%) | '1' |
| `dados_destinooperacao` | 162 (100%) | '1' · '2' |
| `calc_valortotalprod` | 162 (100%) | 595.500 · 237.800 · 64.000 |
| `calc_valortotalnota` | 162 (100%) | 585.000 · 236.050 · 64.000 |
| `xml` | 162 (100%) | '<?xml version=\"1.0\" encoding=\"UTF-8\"?><nfeProc versao=\ · 'null' |
| `status` | 162 (100%) | 'OK' · 'EX' |
| `dados_datasaida` | 161 (99%) | '2019-02-11' · '2019-02-20' · '2019-04-04' |
| `trans_modfrente` | 161 (99%) | '9' · '4' · '1' |
| `vol_quantidade` | 161 (99%) | '1' · '01' · '4' |
| `dados_conssumidorfinal` | 160 (99%) | '1' |
| `data_autorizacao` | 154 (95%) | '2019-02-11 18:36:13' · '2019-02-20 10:57:13' · '2019-04-10 11:13:12' |
| `fat_nfat` | 60 (37%) | '01' · '34' · '37' |
| `fat_vorig` | 54 (33%) | 2871.990 · 828.040 · 257.100 |
| `fat_vliq` | 54 (33%) | 2822.760 · 828.040 · 257.100 |
| `trans_ufplaca` | 52 (32%) | '  ' |
| `exporta_ufsaidapais` | 52 (32%) | '  ' |
| `calc_desconto` | 37 (23%) | 10.500 · 1.750 · 49.230 |
| `inf_intcon` | 15 (9%) | 'ABC COM ART PAPELARIA-Banco do Brasil-Ag.1000-6-C/C:53506-0 · 'ABC COM DE ART PAPELARIA-BANCO DO BRASIL-AG:1000-6-C/C:5350 · 'Conta Bancaria.-Banco do Brasil-Ag:1000-6-C/C 53.506.0' |
| `cancel_datahora` | 7 (4%) | '2019-04-10 11:59:39' · '2020-05-02 18:25:55' · '2020-08-01 11:40:38' |
| `cancel_justifica` | 7 (4%) | 'Erro na forma de pagamento sera lancada novamente' · 'erramos a quantidades lancamento de produtos' · 'erro de digitacao' |
| `excluido_datahora` | 6 (4%) | '2019-06-13 16:07:37' · '2019-07-01 17:50:56' · '2019-08-06 10:31:07' |
| `fat_vdesc` | 4 (2%) | 49.230 · 5.400 · 2.500 |

_Sempre vazias:_ `id_venda`, `trans_idtransportadora`, `dados_modelo`, `dados_horasaida`, `dados_tipopagamento`, `dados_nfereferenciada`, `trans_placaveiculo`, `trans_rntc`, `vol_especie`, `vol_marca`, `vol_numeracao`, `vol_pesoliquido`, `vol_pesobruto`, `exporta_xlocexporta`, `exporta_xlocdespacho`, `calc_basecalcicms`, `calc_valoricms`, `calc_valortotalicmsdeson`, `calc_vfcpufdest`, `calc_vicmsufdest`, `calc_vicmsufremet`, `calc_vfcp`, `calc_basecalcicmsst`, `calc_valoricmssubs`, `calc_vfcpst`, `calc_vfcpstret`, `calc_valorfrete`, `calc_valorseguro`, `calc_valortotaldois`, `calc_valortotalipi`, `calc_vipidevol`, `calc_valortotalpis`, `calc_valortotalcofins`, `calc_outrasdespaces`, `calc_valortotaltrib`, `inf_intfisco`, `cancel_status`, `cancel_protocolo`, `inutiliza_motivo`, `inutiliza_datahora`

### `cliente` — 145 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 145 (100%) | 1 · 2 · 3 |
| `ie_indicador` | 145 (100%) | '9' · '1' · '2' |
| `nome` | 145 (100%) | 'CLIENTE FINAL' · 'SAIDAS' · 'MADSON ANTUNES' |
| `ativo` | 145 (100%) | '1' |
| `tipo` | 145 (100%) | 'F' · 'J' |
| `id_pais` | 145 (100%) | 34 |
| `id_estado` | 145 (100%) | 14 · 11 · 12 |
| `id_cidade` | 145 (100%) | 184 · 217 · 183 |
| `id_estado2` | 145 (100%) | 14 |
| `id_cidade2` | 145 (100%) | 184 · 217 · 235 |
| `id_empresa` | 145 (100%) | 1 |
| `pode_aprazo` | 145 (100%) | 'S' |
| `pode_cartacobranca` | 145 (100%) | 'S' |
| `sexo_adi` | 143 (99%) | 'Masculino' · 'Feminino' · ' ' |
| `estcivil_adi` | 143 (99%) | 'Solteiro' · 'Casado' · 'Outros' |
| `data_cadastro` | 143 (99%) | '2016-09-12' · '2016-09-14' · '2016-09-15' |
| `datahora_alteracao` | 143 (99%) | '2016-09-12 00:00:00' · '2016-09-14 00:00:00' · '2016-09-15 00:00:00' |
| `tabela_preco` | 143 (99%) | 'NORMAL' |
| `filiacao_fonemae` | 143 (99%) | '(  )    -    ' |
| `filiacao_fonepai` | 143 (99%) | '(  )    -    ' |
| `endereco` | 140 (97%) | 'RUA JOAO PAULI II' · 'AV PEDRO RODRIGUES' · 'AV D PEDRO II' |
| `cpf_cnpj` | 138 (95%) | '00000000000' · '55703305268' · '51066521115' |
| `numero` | 138 (95%) | '1326' · 'sn' · 'SN' |
| `cep` | 136 (94%) | '68440000' · '68447000' · '638450000' |
| `bairro` | 136 (94%) | 'CRISTO REDENTOR' · 'CENTRO' · 'ALGODOAL' |
| `avalista_cpf` | 117 (81%) | '   .   .   -  ' |
| `avalista_fone` | 117 (81%) | '(  )    -    ' |
| `telefone` | 79 (54%) | '(91)92573-636' · '(91)98169-372' · '(91)99155-619' |
| `razao_social` | 60 (41%) | 'CDL' · 'POLICIA MILITAR DO ESTADO DO PARA - 31 BPM' · 'Assupero' |
| `rg` | 41 (28%) | '456521' · '48652' · '6624113' |
| `orgao` | 40 (28%) | 'SSP' · 'ssp' · '68440000' |
| `ie` | 40 (28%) | '151743134' · '152630872' · '2513474170045' |
| `emissao` | 34 (23%) | '2004-01-01' · '2004-01-10' · '2000-02-01' |
| `email_adi` | 14 (10%) | 'CETAIPROFISSOES@GMAIL.COM' · 'ieadabaetetuba@hotmail.com' · 'atendimento@ultralarnet.com.br' |
| `referencia` | 12 (8%) | 'ATRAZ COLEGIO CARME CARDOSO' · 'prox: igreja de nazarÃ©' · 'PX ACADEMIA CARLOS CARVALHO' |
| `apelido_adi` | 9 (6%) | 'MIQUEIAS' · 'DÂª BENTA' · 'CETAI PROFISSOES' |
| `limite_credito` | 7 (5%) | 500.000 · 1000.000 · 2000.000 |
| `tel_comercial` | 7 (5%) | '(91)99638-958' · '(91)91525-070' · '(91)82110-748' |
| `fax` | 5 (3%) | '(91)98765-7327' · '(91)92958-441 ' · '(91)98255-4204' |
| `id_cidades_emp` | 1 (1%) | 217 |
| `id_estados_emp` | 1 (1%) | 14 |
| `im` | 1 (1%) | '35118' |

_Sempre vazias:_ `obs`, `endereco2`, `numero2`, `referencia2`, `cep2`, `bairro2`, `id_clientecanal`, `pai_adi`, `mae_adi`, `nascimento_adi`, `id_cidades_adi`, `id_estados_adi`, `empresa`, `fone_emp`, `endereco_emp`, `numero_emp`, `cep_emp`, `bairro_emp`, `cargo_emp`, `renda_emp`, `admissao_emp`, `conjuje`, `cpf_conj`, `rg_conj`, `nascimento_conj`, `empresa_conj`, `fone_conj`, `endereco_conj`, `numero_conj`, `cep_conj`, `bairro_conj`, `cargo_conj`, `renda_conj`, `admissao_conj`, `id_cidades_conj`, `id_estados_conj`, `referencias`, `comercial_1`, `comercial_2`, `comercial_3`
 _(+27)_

### `planocontas` — 130 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 130 (100%) | 25 · 26 · 27 |
| `nome` | 130 (100%) | 'Receitas' · 'Receitas Operacionais' · 'Vendas' |
| `provisionada` | 130 (100%) | ' ' |
| `ativo` | 130 (100%) | '1' · '2' |
| `codigo` | 129 (99%) | '1' · '1.01' · '1.01.01' |
| `tipo_conta` | 129 (99%) | 'RECEITA' · 'DESPESA' · 'ATIVO' |
| `categoria_conta` | 129 (99%) | 'SINTETICO' · 'ANALITICO' |
| `modo_conta` | 129 (99%) | ' ' · 'FIXO' |
| `id_centroresultado` | 8 (6%) | 1 |

_Sempre vazias:_ `ordem`

### `entradalote` — 111 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 111 (100%) | 1 · 2 · 3 |
| `id_entradadet` | 111 (100%) | 6982 · 6983 · 6984 |
| `nome` | 111 (100%) | 'Lote: 134617-8001A' · 'lote 130876-1222' · 'Lote: 135069-0205 E' |
| `vecimento` | 111 (100%) | '2020-06-29' · '2020-04-30' · '2021-07-08' |
| `fabricacao` | 111 (100%) | '2020-06-29' · '2020-04-30' · '2020-05-08' |
| `quantidade` | 111 (100%) | 4.000 · 7.000 · 8.000 |
| `id_produto` | 78 (70%) | 14206 · 5520 · 8050 |

### `lotedet` — 111 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 111 (100%) | 1 · 2 · 3 |
| `id_lote` | 111 (100%) | 1 · 2 · 3 |
| `id_usuario` | 111 (100%) | 2 |
| `quantidade` | 111 (100%) | 4.000 · 7.000 · 8.000 |
| `data_hora` | 111 (100%) | '2020-08-01 18:05:58' · '2020-08-25 17:22:32' · '2020-10-08 10:17:36' |
| `tipo` | 111 (100%) | 'CC' |
| `motivo` | 111 (100%) | 'NOTA DE ENTRADA, CODIGO: CC-591, NF-e: 137895' · 'NOTA DE ENTRADA, CODIGO: CC-605, NF-e: 140103' · 'NOTA DE ENTRADA, CODIGO: CC-638, NF-e: 142751' |

### `lote` — 100 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 100 (100%) | 1 · 2 · 3 |
| `id_empresa` | 100 (100%) | 1 |
| `id_localestoque` | 100 (100%) | 1 |
| `nome` | 100 (100%) | 'Lote: 134617-8001A' · 'lote 130876-1222' · 'Lote: 135069-0205 E' |
| `data_validade` | 100 (100%) | '2020-06-29' · '2020-04-30' · '2021-07-08' |
| `data_fabricacao` | 100 (100%) | '2020-06-29' · '2020-04-30' · '2020-05-08' |
| `saldo` | 100 (100%) | 4.000 · 7.000 · 13.000 |
| `tipo` | 100 (100%) | 'OK' |
| `id_produto` | 75 (75%) | 14206 · 5520 · 8050 |

### `nfecobr` — 77 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 77 (100%) | 2 · 3 · 4 |
| `id_nfe` | 77 (100%) | 5 · 34 · 37 |
| `cobr_nDup` | 77 (100%) | '001' · '002' · '003' |
| `cobr_dVenc` | 77 (100%) | '2019-04-10' · '2020-01-07' · '2020-02-11' |
| `cobr_vDup` | 77 (100%) | 2822.760 · 828.040 · 257.100 |

### `estados` — 28 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 28 (100%) | 1 · 2 · 3 |
| `iduf` | 28 (100%) | '13' · '16' · '12' |
| `uf` | 28 (100%) | 'AM' · 'AP' · 'AC' |
| `nome` | 28 (100%) | 'AMAZONAS' · 'AMAPA' · 'ACRE' |
| `icmscompra` | 28 (100%) | '12' · '7' · '0.000' |
| `icmsvenda` | 28 (100%) | '18' · '17' · '17.5' |
| `aliquota_interestadual` | 27 (96%) | 12.000 · 7.000 |
| `aliquota_fcp` | 24 (86%) | 2.000 · 4.000 |

### `mde` — 23 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 23 (100%) | 1 · 2 · 3 |
| `id_empresa` | 23 (100%) | 1 |
| `dados_ultNsu` | 23 (100%) | '000000000000015' · '000000000000016' · '000000000000017' |
| `dados_maxNsu` | 23 (100%) | '000000000000038' |
| `dados_dhResp` | 23 (100%) | '2019-01-02 11:52:05' |
| `dados_status` | 23 (100%) | 'OK' |
| `dados_numeroNfe` | 23 (100%) | '000167553' · '000036600' · '000286396' |
| `emitente_chNFe` | 23 (100%) | '15181014144585000128550010001675531111002102' · '23181001632154000169550000000366001276396036' · '41181001149110000182550010002863961771886526' |
| `emitente_cnpj_cpf` | 23 (100%) | '14144585000128' · '01632154000169' · '01149110000182' |
| `emitente_nome` | 23 (100%) | 'TRIANGULO COMERCIO DE ARM LTDA ME' · 'IBEL IND DE BORRACHA EVA LTDA -Matriz' · 'MASTER COMERCIO IMPORTACAO E EXPORTACAO LTDA' |
| `emitente_ie` | 23 (100%) | '153456060' · '069821526' · '9010352700' |
| `emitente_dhEmi` | 23 (100%) | '2018-10-02 17:10:00' · '2018-10-22 14:28:21' · '2018-10-24 11:03:00' |
| `emitente_vNf` | 23 (100%) | 858.420 · 2425.500 · 3433.320 |
| `emitente_digVal` | 23 (100%) | 'rNYVQu8m5PlasfFacMul4hmp0UE=' · 'XNdhpuUedcPmxenw0DImBIs5eUQ=' · 'uL3eUYrL66gmgyDB6c/tb1PBapU=' |
| `emitente_dhRecbto` | 23 (100%) | '2018-10-02 17:17:36' · '2018-10-22 14:31:54' · '2018-10-24 11:11:58' |
| `emitente_nProt` | 23 (100%) | '415180026905027' · '123180066511796' · '141180182381733' |
| `emitente_cSitNfe` | 23 (100%) | '1' · '3' |
| `emitente_tpEmi` | 21 (91%) | '1' |

_Sempre vazias:_ `evento_cEmissao`, `evento_cOperacao`, `evento_oNaoRealizada`, `evento_dOperacao`, `evento_dXml`

### `cst` — 22 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 22 (100%) | 1 · 2 · 3 |
| `codigotributario` | 22 (100%) | '00' · '10' · '20' |
| `descricao` | 22 (100%) | 'Tributada Integralmente' · 'Tributada e com ICMS por Substituicao Tributaria' · 'Com Reducao de base de calculo' |
| `ativo` | 22 (100%) | '1' |
| `tabela` | 22 (100%) | 'A' · 'B' |
| `codigofiscal` | 4 (18%) | 'ff' · 'ii' · 'N1' |

_Sempre vazias:_ `icms`

### `categoria` — 17 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17 (100%) | 1 · 2 · 3 |
| `nome` | 17 (100%) | 'PADRAO' · 'CADERNOS' · 'LAPIS' |
| `ativo` | 17 (100%) | 1 |
| `datahora_alteracao` | 17 (100%) | '2018-08-14 17:52:53' |

_Sempre vazias:_ `comissao`

### `pagamento` — 17 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 17 (100%) | 1 · 2 · 3 |
| `nome` | 17 (100%) | 'DINHEIRO' · 'SANGRIA' · 'SUPRIMENTO' |
| `pode_parcelar` | 17 (100%) | 'N' · 'S' |
| `n_maxparcela` | 17 (100%) | '0X' · '1X' · '2X' |
| `dias` | 17 (100%) | '00' · '30' · '60' |
| `datahora_alteracao` | 17 (100%) | '2018-08-14 17:52:53' |
| `cartao_tpIntegra` | 17 (100%) | '00' |
| `pode_nsu` | 17 (100%) | 'N' |
| `ativo` | 15 (88%) | '1' · '2' |
| `id_contamovimento` | 14 (82%) | 1 |
| `tipo_fpag` | 14 (82%) | '01' · '99' · '05' |
| `pode_vercredito` | 14 (82%) | 'N' · 'S' |
| `pode_caixa` | 14 (82%) | 'N' · 'S' |
| `pode_tef` | 14 (82%) | 'N' |
| `pode_rpt` | 14 (82%) | 'T' · 'R' · 'P' |
| `pode_rectit` | 14 (82%) | 'S' · 'N' |
| `pode_pagtit` | 14 (82%) | 'S' · 'N' |

_Sempre vazias:_ `retencao`, `comissao_percentual`, `cartao_codoperadora`, `cartao_codbandeira`, `cartao_cnpjoperadora`, `cartao_tband`

### `fabricante` — 14 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 14 (100%) | 1 · 2 · 3 |
| `nome` | 14 (100%) | 'PADRAO' · 'TILIBRA' · 'JANDAIA' |
| `datahora_alteracao` | 14 (100%) | '2018-08-14 17:52:53' |
| `ativo` | 14 (100%) | '1' |

### `pc` — 8 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 8 (100%) | 1 · 2 · 3 |
| `serial` | 8 (100%) | '1JEU8FJJH54NOGHI7JP1GMT57SW18KCUDQW0PHR0P' · '1JEU8FJJH54NOGHI7JP1GMT57PCUJKC1JHZ3PYZ' · '1JEU8FJJH54NOGHI7JP1GMT57SW6PHL38PF0PHR0P' |
| `chave` | 8 (100%) | 'ealtS0/pYLvZ18g12rjFKstY05gMCcDhvPhPx7JwZ0idkt0weE7gta9Tmuc · 'ealtS0/pYLvZ18g12rjFKstY05gMCcDhp+5+8rguAnV2aobtG44e9U3B+py · 'ealtS0/pYLvZ18g12rjFKstY05gMCcDhVldimTl06dTT8aVJ2p8fQQFvp78 |
| `data_validade` | 7 (88%) | '2021-10-08' · '2019-03-08' · '2021-11-08' |
| `historico` | 7 (88%) | 'Registro Data: 2021-09-09 08:13:39.0 - Serial: 1JEU8FJJH54N · 'Registro Data: 2019-02-06 19:03:05.0 - Serial: 1JEU8FJJH54N · 'Registro Data: 2021-10-12 17:46:57.0 - Serial: 1JEU8FJJH54N |

_Sempre vazias:_ `data_registro`, `versao`

### `configpdv` — 7 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 7 (100%) | 1 · 2 · 3 |
| `id_empresa` | 7 (100%) | 1 |
| `id_caixa` | 7 (100%) | 2 · 1 |
| `pc` | 7 (100%) | '1JEU8FJJH54NOGHI7JP1GMT57SW18KCUDQW0PHR0P' · '1JEU8FJJH54NOGHI7JP1GMT57PCUJKC1JHZ3PYZ' · '1JEU8FJJH54NOGHI7JP1GMT57SW6PHL38PF0PHR0P' |
| `pdv_ativar` | 7 (100%) | 'NAO' |
| `pdv_tipo_emissor` | 7 (100%) | 'NFC-e' · 'NF' |
| `pdv_tipo_tela` | 7 (100%) | 'TELA_PDV' |
| `pdv_tipo_tela_nf` | 7 (100%) | 'TELA_PDV' · '   ' |
| `ecf_modelo` | 7 (100%) | '  ' |
| `impressora_tipo` | 7 (100%) | 'BOBINA' · '  ' |
| `impressora_modelo` | 7 (100%) | 'Epson TM-20' · ' ' · 'BEMA MP-4200 TH' |
| `impressora_balcao_tipo` | 7 (100%) | 'BOBINA' · '  ' |
| `impressora_balcao_modelo` | 7 (100%) | 'Epson TM-20' · ' ' · 'BEMA MP-4200 TH' |
| `impressora_etiqueta_modelo` | 7 (100%) | 'Argox' · ' ' · 'Jato de Tinta' |
| `tef_ativar` | 7 (100%) | 'NAO' |
| `tef_tipo` | 7 (100%) | 'PayGo' |
| `balanca_marca` | 7 (100%) | '  ' |
| `balanca_porta` | 7 (100%) | 'COM1' |
| `balanca_velocidade` | 7 (100%) | '2400' |
| `balanca_bits` | 7 (100%) | '8' |
| `balanca_paridade` | 7 (100%) | 'Nenhuma' |
| `impressora_porta` | 5 (71%) | '\\\\ABCPAPELARIA-02\\EPSON' · '////127.0.0.1//4200' · '////127.0.0.1/EPSON' |
| `impressora_balcao_porta` | 5 (71%) | '\\\\ABCPAPELARIA-02\\EPSON' · '////127.0.0.1//4200' · '////127.0.0.1/EPSON' |
| `impressora_os_tipo` | 3 (43%) | '  ' · 'A4' |
| `impressora_os_modelo` | 3 (43%) | ' ' · 'Jato de Tinta' |
| `impressora_etiqueta_porta` | 1 (14%) | '\\\\\\\\127.0.0.1\\\\EPSON' |
| `impressora_nfce_tipo` | 1 (14%) | '  ' |
| `impressora_nfce_modelo` | 1 (14%) | ' ' |

_Sempre vazias:_ `impressora_nfce_porta`, `impressora_os_porta`, `tef_req`, `tef_resp`, `balanca_modelo`

### `grupotributacao` — 6 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 6 (100%) | 1 · 2 · 3 |
| `nome` | 6 (100%) | 'SEM GRUPO' · '\|  CST 101  /  CFOP 1000  /  PIS e COFINS 07 * 07  /  ORIGE · '\|  CST 102  /  CFOP 5102  /  PIS e COFINS 07 * 07  /  ORIGE |
| `uf` | 6 (100%) | 'PA' |
| `id_estado` | 6 (100%) | 14 |
| `id_ncm` | 6 (100%) | 1 |
| `id_cst` | 6 (100%) | 14 · 13 · 15 |
| `id_cfop` | 6 (100%) | 289 · 1 · 355 |
| `ncm` | 6 (100%) | '00000000' |
| `id_cfop_bonificacao` | 6 (100%) | 289 · 414 |
| `id_cfop_devolucao` | 6 (100%) | 289 · 23 |
| `id_cfop_transferencia` | 6 (100%) | 289 · 311 |
| `pis_saida` | 6 (100%) | '99' · '07' |
| `cofins_saida` | 6 (100%) | '99' · '07' |
| `ativo` | 6 (100%) | '1' |
| `genero` | 5 (83%) | '00' · '96' · '49' |
| `icms_observacao_fiscal` | 5 (83%) | 'CRIADO PADRAO DE MIGRACAO' |

_Sempre vazias:_ `origem`, `icms_saida_aliquota`, `icms_saida_aliquota_red_base_calc`, `icms_fcp_aliquota`, `pis_saida_aliquota`, `cofins_saida_aliquota`, `preco_cmv`

### `caixa` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `nome` | 4 (100%) | '001' · '002' · '003' |
| `ativo` | 4 (100%) | '1' |

### `usuario` — 4 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 4 (100%) | 1 · 2 · 3 |
| `id_funcao` | 4 (100%) | 1 · 2 |
| `id_empresa` | 4 (100%) | 1 |
| `nome` | 4 (100%) | 'LC SISTEMAS ' · 'MARCIO SILVA' · 'DEBORA PINTO' |
| `login` | 4 (100%) | 'ADMIN' · 'MARCIO' · 'DEBORA P' |
| `senha` | 4 (100%) | 'master4301' · 'ajc100' · '25634' |
| `permissoes` | 4 (100%) | 'LIBERAR_SISTEMA,PDV_TELA,PDV_CANCELAR_ITEM,PDV_CANCELAR_CUP |
| `datahora_alteracao` | 4 (100%) | '2022-01-06 12:12:37' · '2022-03-11 16:56:26' · '2023-01-02 10:55:45' |
| `status` | 4 (100%) | 'ADMITIDO' |
| `desconto_permitido` | 3 (75%) | 99.000 · 100.000 · 6.000 |
| `pode_fp` | 3 (75%) | 'NAO' |
| `endereco` | 2 (50%) | 'AV D PEDRO II' · 'RUA D PEDRO I' |
| `desconto_permitidocr` | 2 (50%) | 100.000 · 6.000 |
| `data_nascimento` | 2 (50%) | '1980-08-14' · '2019-01-01' |
| `cpf` | 1 (25%) | '75664259272' |
| `rg` | 1 (25%) | '4856266' |
| `telefone` | 1 (25%) | '(91)3751-4627' |
| `celular` | 1 (25%) | '(91)8941-4392' |
| `data_admissao` | 1 (25%) | '2018-08-22' |
| `salario` | 1 (25%) | 2.000 |

_Sempre vazias:_ `ctps`, `comissao`, `senha_fp`, `data_demissao`, `data_afastamento`, `obs`

### `funcao` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `funcao` | 2 (100%) | 'GERENTE' · 'VENDEDOR' |
| `ativo` | 2 (100%) | '1' |
| `permissoes` | 1 (50%) | 'LIBERAR_SISTEMA,TELA_CATEGORIA,TELA_CFOP,TELA_CLIENTE,TELA_ |

### `nfceconfigserie` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_empresa` | 2 (100%) | 1 |
| `id_caixa` | 2 (100%) | 1 · 2 |
| `serie` | 2 (100%) | '1' |
| `serie_contingencia` | 2 (100%) | '1' |
| `numero_inicial` | 2 (100%) | '1' |
| `numero_inicialcontingencia` | 2 (100%) | '1' |
| `ativo` | 2 (100%) | '1' |

### `nfecce` — 2 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 2 (100%) | 1 · 2 |
| `id_nfe` | 2 (100%) | 155 · 162 |
| `id_usuario` | 2 (100%) | 2 |
| `sequencia` | 2 (100%) | '1' |
| `chave_nfe` | 2 (100%) | '15230114177247000192550010000001891100001892' · '15230514177247000192550010000001971100001970' |
| `motivo_correcao` | 2 (100%) | 'Correcao na data de Emissao da NF para 26/12/2022.' · 'Carta de correcao referente ao valor do produto: R$ 4.900,0 |
| `cstatus` | 2 (100%) | '135' |
| `motivo` | 2 (100%) | 'Evento registrado e vinculado a NF-e' |
| `protocolo` | 2 (100%) | '315230004598820' · '315230022984027' |
| `data_hora` | 2 (100%) | '2023-02-02 12:05:59' · '2023-06-03 10:23:13' |
| `xml_envio` | 2 (100%) | '<?xml version=\"1.0\" encoding=\"UTF-8\"?><envEvento xmlns= |
| `xml_retorno` | 2 (100%) | '<retEvento versao=\"1.00\"><infEvento><tpAmb>1</tpAmb><verA |

### `centroresultado` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `descricao` | 1 (100%) | 'Produtos' |
| `ativo` | 1 (100%) | '1' |

### `config` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `pc` | 1 (100%) | '1JEU8FJJH54NOGHI7JP1GMT57SW6PHL38PF0PHR0P' |
| `pdv_pode_desconto_final` | 1 (100%) | 'NAO' |
| `pdv_tipo_solicitar_vendedor` | 1 (100%) | '  ' |
| `pdv_digitos_preco_venda_balcao` | 1 (100%) | '2' |
| `pdv_comp_perguntar_antes_imprimir` | 1 (100%) | 'SIM' |
| `pdv_comp_remove_cabecalho` | 1 (100%) | 'NAO' |
| `pdv_comp_imprimir_fabricante` | 1 (100%) | 'NAO' |
| `pdv_comp_nome_titulo` | 1 (100%) | 'ORCAMENTO' |
| `pdv_comp_venda_obs` | 1 (100%) | 'AGRADECEMOS A PREFERENCIA' |
| `pdv_comp_venda_numero_vias` | 1 (100%) | 1 |
| `pdv_comp_rec_titulo_numero_vias` | 1 (100%) | 1 |
| `pdv_comp_nota_promissoria_numero_vias` | 1 (100%) | 1 |
| `pdv_comp_nota_promissoria_saldo_devedor` | 1 (100%) | 'NAO' |
| `pdv_cotrole_entrega_modo` | 1 (100%) | '  ' |
| `pdv_gourmet_tipo_senha_painel` | 1 (100%) | '  ' |
| `balcao_comp_perguntar_antes_imprimir` | 1 (100%) | 'SIM' |
| `balcao_comp_nome_titulo` | 1 (100%) | 'BALCAO' |
| `balcao_comp_remove_cabecalho` | 1 (100%) | 'NAO' |
| `balcao_comp_imprimir_fabricante` | 1 (100%) | 'NAO' |
| `balcao_comp_imprimir_produto_localizacao` | 1 (100%) | 'NAO' |
| `balcao_comp_obs` | 1 (100%) | 'AGRADECEMOS A PREFERENCIA' |
| `balcao_pode_desconto_final` | 1 (100%) | 'SIM' |
| `balcao_tipo_solicitar_vendedor` | 1 (100%) | '  ' |
| `balcao_controle_sexta_bolsa` | 1 (100%) | 'NAO' |
| `balcao_pode_agrupar_itens` | 1 (100%) | 'SIM' |
| `os_objeto_nome1` | 1 (100%) | 'SEU OBJETO' |
| `estoque_vender_sem_estoque` | 1 (100%) | 'SIM' |
| `estoque_nome_tab_preco1` | 1 (100%) | 'PRECO DE VENDA 1' |
| `estoque_nome_tab_preco2` | 1 (100%) | 'PRECO DE VENDA 2' |
| `estoque_nome_tab_preco3` | 1 (100%) | 'PRECO DE VENDA 3' |
| `estoque_nome_tab_preco4` | 1 (100%) | 'PRECO DE VENDA 4' |
| `estoque_foto_local_produto` | 1 (100%) | 'imagens/produtos/' |
| `estoque_entrada_conferencia_cega` | 1 (100%) | 'NAO' |
| `estoque_precificacao_tipo` | 1 (100%) | 'Mark-up' |
| `financeiro_id_pc_vendas` | 1 (100%) | 29 |
| `financeiro_id_pc_multa` | 1 (100%) | 1 |
| `financeiro_id_pc_juros` | 1 (100%) | 1 |
| `financeiro_id_pc_compras` | 1 (100%) | 1 |
| `balanca_modo_leitura` | 1 (100%) | 'CODIGO/PRECO' |
| `balanca_n_digitos_codigo` | 1 (100%) | 6 |
| `aparencia_tipo` | 1 (100%) | 'Ninbus' |
| `cadastros_cliente_obrigatorio_cpf` | 1 (100%) | 'SIM' |
| `cadastros_cliente_repositorio_foto` | 1 (100%) | 'imagens/clientes/' |
| `fidelidade_ativo` | 1 (100%) | 'NAO' |
| `fidelidade_modo` | 1 (100%) | 'PERCENTUAL' |
| `internet_timeout_ip_padrao` | 1 (100%) | 2500 |
| `internet_modo` | 1 (100%) | 'IP' |
| `internet_host` | 1 (100%) | '8.8.8.8' |
| `internet_tenativas_padrao` | 1 (100%) | 3 |
| `internet_tenativas_nfce` | 1 (100%) | 2 |
| `internet_tentativas_padrao` | 1 (100%) | 3 |
| `internet_tentativas_nfce` | 1 (100%) | 2 |
| `internet_timeout_ip` | 1 (100%) | 1250 |
| `internet_email_smtp` | 1 (100%) | 'smtp.gmail.com' |
| `internet_email_smtp_porta` | 1 (100%) | '465' |
| `internet_email_smtp_autenticacao` | 1 (100%) | 'SSL' |
| `internet_email_login` | 1 (100%) | 'fiscal.lc.migra@gmail.com' |
| `internet_email_senha` | 1 (100%) | 'master4301' |

_Sempre vazias:_ `pdv_pode_arredondamento`, `pdv_comp_cupom_fiscal_aprazo_numero_vias`, `gourmet_gorjeta`, `balcao_pode_arredondamento`, `os_objeto_nome2`, `os_objeto_nome3`, `os_objeto_nome4`, `os_objeto_nome5`, `os_objeto_nome6`, `os_objeto_nome7`, `os_objeto_nome8`, `os_objeto_nome9`, `os_objeto_nome10`, `financeiro_id_pc_transferencias`, `fidelidade_percentual`

### `contabilista` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_cidade` | 1 (100%) | 217 |
| `id_estado` | 1 (100%) | 14 |
| `nome` | 1 (100%) | 'CONTABILIDADE' |
| `email` | 1 (100%) | 'casadoestudante07@hotmail.com' |
| `pode_download_xml` | 1 (100%) | 'N' |
| `ativo` | 1 (100%) | '1' |

_Sempre vazias:_ `cpf`, `crc`, `cnpj`, `cep`, `endereco`, `numero`, `complento`, `bairro`, `fone`, `fax`, `email2`

### `contamovimento` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'CAIXA EMPRESA' |
| `ativo` | 1 (100%) | '1' |

_Sempre vazias:_ `id_contabancaria`

### `empresa` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_estados` | 1 (100%) | 14 |
| `id_cidades` | 1 (100%) | 217 |
| `id_localestoquevenda` | 1 (100%) | 1 |
| `cnpj` | 1 (100%) | '14.177.247/0001-92' |
| `ie` | 1 (100%) | '153464267' |
| `fantasia` | 1 (100%) | 'ABC PAPELARIA' |
| `razao_social` | 1 (100%) | 'ABC COMERCIO DE ARTIGOS DE PAPELARIA EIRELI' |
| `endereco` | 1 (100%) | 'RUA PADRE LUIZ VARELA' |
| `numero` | 1 (100%) | '1636' |
| `bairro` | 1 (100%) | 'CENTRO' |
| `cep` | 1 (100%) | '68440000' |
| `telefone` | 1 (100%) | '(91)37514-627' |
| `email` | 1 (100%) | 'CASADOESTUDANTE07@HOTMAIL.COM' |
| `crt` | 1 (100%) | '1' |
| `cnae` | 1 (100%) | '4761003' |
| `datahora_alteracao` | 1 (100%) | '2018-08-14 17:52:53' |
| `codigo_revenda` | 1 (100%) | '18632598' |
| `logo` | 1 (100%) | 0xFFD8FFE000104A46494600010101012C012C0000FFE110E24578696600 |
| `ativo` | 1 (100%) | '1' |

_Sempre vazias:_ `im`, `juros_diario`, `multa`

### `faltas` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `qtd` | 1 (100%) | 10.000 |
| `data` | 1 (100%) | '2018-10-30' |
| `id_usuario` | 1 (100%) | 2 |
| `id_empresa` | 1 (100%) | 1 |
| `id_produto` | 1 (100%) | 5028 |

_Sempre vazias:_ `qta_efetivada`, `tipo`

### `localestoque` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'LOJA' |
| `ativo` | 1 (100%) | '1' |

### `mdeconfig` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `ambiente` | 1 (100%) | '1' |
| `codigouf` | 1 (100%) | 'PA' |
| `cert_tipo` | 1 (100%) | 'A1' |
| `cert_descricao` | 1 (100%) | 'C:\\CERTIFICADO\\CERTIFICADO.pfx' |
| `cert_senha` | 1 (100%) | '1234' |

### `mdensu` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `dhResp` | 1 (100%) | '2019-01-02 11:52:05' |
| `maxNSU` | 1 (100%) | '000000000000038' |
| `ultNSU` | 1 (100%) | '000000000000038' |
| `quantidade` | 1 (100%) | '24' |

### `nfceconfig` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `cert_codigouf` | 1 (100%) | '15' |
| `cert_tipo` | 1 (100%) | 'WIN' |
| `cert_descricao` | 1 (100%) | 'ABC COMERCIO DE ARTIGOS DE PAPELARIA EIRELI:14177247000192' |
| `cert_senha` | 1 (100%) | '1234' |
| `danfe_idtoken` | 1 (100%) | '1' |
| `danfe_codcsc` | 1 (100%) | 'BB9786C9-6806-4898-97F0-7A1C1DACA0CE' |
| `danfe_urlconsulta` | 1 (100%) | 'https://appnfc.sefa.pa.gov.br/portal/view/consultas/nfce/co |
| `danfe_urlqrcode` | 1 (100%) | 'http://appnfc.sefa.pa.gov.br/portal/view/consultas/nfce/nfc |
| `monitor_delay` | 1 (100%) | '1' |
| `monitor_ambiente` | 1 (100%) | '1' |
| `monitor_justcontingencia` | 1 (100%) | 'AUSENCIA DE INTERNET NO ESTABELECIMENTO' |
| `monitor_natureza` | 1 (100%) | 'VENDA PDV NFC-e' |
| `monitor_modoemissor` | 1 (100%) | 'Online e Contingencia' |

### `nfeaut` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 5 |
| `id_nfe` | 1 (100%) | 2 |
| `tipo` | 1 (100%) | 'CNPJ' |
| `cpf_cnpj` | 1 (100%) | '14.177.247/0001-92' |

### `nfeconfig` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `id_empresa` | 1 (100%) | 1 |
| `id_estados` | 1 (100%) | 14 |
| `pc` | 1 (100%) | '1JEU8FJJH54NOGHIDJPSRMT57PPP8EL5JVZ3PYZ' |
| `tipo_certicado` | 1 (100%) | 'A1' |
| `certigado_local` | 1 (100%) | 'C:\\CERTIFICADO\\CERTIFICADO.pfx' |
| `certificado_senha` | 1 (100%) | '1234' |
| `ambiente` | 1 (100%) | '1' |
| `tipo_emissao` | 1 (100%) | '1' |

_Sempre vazias:_ `logo`

### `subcategoria` — 1 registros

| Coluna | Com valor | Amostras |
|---|---:|---|
| `id` | 1 (100%) | 1 |
| `nome` | 1 (100%) | 'PADRAO' |
| `datahora_alteracao` | 1 (100%) | '2018-08-14 17:52:53' |
| `id_categoria` | 1 (100%) | 1 |
| `ativo` | 1 (100%) | 1 |

