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

_(nenhuma coluna com valor)_

### `vendadet` — 557.128 registros

_(nenhuma coluna com valor)_

### `receber` — 216.124 registros

_(nenhuma coluna com valor)_

### `recebimento` — 214.576 registros

_(nenhuma coluna com valor)_

### `venda` — 199.041 registros

_(nenhuma coluna com valor)_

### `nfcedet` — 85.694 registros

_(nenhuma coluna com valor)_

### `nfcexml` — 37.969 registros

_(nenhuma coluna com valor)_

### `produto` — 33.688 registros

_(nenhuma coluna com valor)_

### `nfce` — 31.922 registros

_(nenhuma coluna com valor)_

### `produtohistpreco` — 26.170 registros

_(nenhuma coluna com valor)_

### `estoquesaldo` — 15.751 registros

_(nenhuma coluna com valor)_

### `entradadet` — 15.565 registros

_(nenhuma coluna com valor)_

### `produtocodfornecedor` — 11.565 registros

_(nenhuma coluna com valor)_

### `ncm` — 11.156 registros

_(nenhuma coluna com valor)_

### `balcaodet` — 8.438 registros

_(nenhuma coluna com valor)_

### `pagar` — 5.949 registros

_(nenhuma coluna com valor)_

### `cidades` — 5.565 registros

_(nenhuma coluna com valor)_

### `ajusteestoque` — 3.469 registros

_(nenhuma coluna com valor)_

### `entradapag` — 3.359 registros

_(nenhuma coluna com valor)_

### `caixadet` — 1.858 registros

_(nenhuma coluna com valor)_

### `balcao` — 1.594 registros

_(nenhuma coluna com valor)_

### `nfedet` — 1.353 registros

_(nenhuma coluna com valor)_

### `balcaorec` — 1.266 registros

_(nenhuma coluna com valor)_

### `entrada` — 1.182 registros

_(nenhuma coluna com valor)_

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

_(nenhuma coluna com valor)_

### `auditoria` — 968 registros

_(nenhuma coluna com valor)_

### `cfop` — 615 registros

_(nenhuma coluna com valor)_

### `pais` — 254 registros

_(nenhuma coluna com valor)_

### `fornecedor` — 249 registros

_(nenhuma coluna com valor)_

### `unidade` — 201 registros

_(nenhuma coluna com valor)_

### `nfepag` — 168 registros

_(nenhuma coluna com valor)_

### `nfe` — 162 registros

_(nenhuma coluna com valor)_

### `cliente` — 145 registros

_(nenhuma coluna com valor)_

### `planocontas` — 130 registros

_(nenhuma coluna com valor)_

### `entradalote` — 111 registros

_(nenhuma coluna com valor)_

### `lotedet` — 111 registros

_(nenhuma coluna com valor)_

### `lote` — 100 registros

_(nenhuma coluna com valor)_

### `nfecobr` — 77 registros

_(nenhuma coluna com valor)_

### `estados` — 28 registros

_(nenhuma coluna com valor)_

### `mde` — 23 registros

_(nenhuma coluna com valor)_

### `cst` — 22 registros

_(nenhuma coluna com valor)_

### `categoria` — 17 registros

_(nenhuma coluna com valor)_

### `pagamento` — 17 registros

_(nenhuma coluna com valor)_

### `fabricante` — 14 registros

_(nenhuma coluna com valor)_

### `pc` — 8 registros

_(nenhuma coluna com valor)_

### `configpdv` — 7 registros

_(nenhuma coluna com valor)_

### `grupotributacao` — 6 registros

_(nenhuma coluna com valor)_

### `caixa` — 4 registros

_(nenhuma coluna com valor)_

### `usuario` — 4 registros

_(nenhuma coluna com valor)_

### `funcao` — 2 registros

_(nenhuma coluna com valor)_

### `nfceconfigserie` — 2 registros

_(nenhuma coluna com valor)_

### `nfecce` — 2 registros

_(nenhuma coluna com valor)_

### `centroresultado` — 1 registros

_(nenhuma coluna com valor)_

### `config` — 1 registros

_(nenhuma coluna com valor)_

### `contabilista` — 1 registros

_(nenhuma coluna com valor)_

### `contamovimento` — 1 registros

_(nenhuma coluna com valor)_

### `empresa` — 1 registros

_(nenhuma coluna com valor)_

### `faltas` — 1 registros

_(nenhuma coluna com valor)_

### `localestoque` — 1 registros

_(nenhuma coluna com valor)_

### `mdeconfig` — 1 registros

_(nenhuma coluna com valor)_

### `mdensu` — 1 registros

_(nenhuma coluna com valor)_

### `nfceconfig` — 1 registros

_(nenhuma coluna com valor)_

### `nfeaut` — 1 registros

_(nenhuma coluna com valor)_

### `nfeconfig` — 1 registros

_(nenhuma coluna com valor)_

### `subcategoria` — 1 registros

_(nenhuma coluna com valor)_

