# Catálogo de sistemas conhecidos

Pipeline que gera `portal/src/lib/sistemasCatalogados.ts` a partir dos scripts
manuais de migração do setor.

Origem dos dados (somente leitura):
`D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script` — uma pasta por
sistema, com os `.txt/.sql` do script manual e os `.rar` das migrações já
entregues (o nome do pacote diz o banco de origem).

## Como regerar

```bash
python portal/scripts/catalogo/scan_scripts.py        # varre e escreve catalogo_scripts.json
python portal/scripts/catalogo/gerar_catalogo_ts.py   # gera src/lib/sistemasCatalogados.ts
```

O primeiro script grava o JSON intermediário ao lado dele mesmo; o segundo lê
esse JSON e escreve o `.ts`. Rodar na ordem.

## O que cada campo significa

- `status`: `mapeado` = o script manual cobre os 6 grupos de dados ·
  `incompleto` = script parcial, só produto, ou inexistente.
  (`ok` não aparece aqui: é atribuído no portal aos sistemas de `SISTEMAS`,
  que o worker realmente migra.)
- `cobertura` / `faltando`: grupos de dados (produto, fornecedores, cliente,
  estoque, receber, pagar) que o script cobre / ainda não cobre.
- `migracoes`: quantos `.rar` de migração entregue existem na pasta — serve de
  medida de prioridade para mapear.
- `temScript`: falso quando só há histórico, sem script de onde partir.

## Detecções que exigiram cuidado

- **Estoque** não aparece como tabela nos scripts: ele entra como *coluna* do
  `insert into lc_sistemas.produto`. Sem tratar isso, ~600 sistemas apareceriam
  falsamente como "sem estoque".
- **Banco de origem** vem do nome do `.rar` (`MIGRAÇÃO - FIREBIRD - X - CLIENTE`),
  não de citações no texto do script — citar "EXCEL" numa observação não faz o
  sistema ser planilha. Quando o pacote diz `EXCEL`, a migração daquele sistema
  foi feita por planilha (fluxo que o portal já atende).
- **Duplicidade com sistemas já implementados**: `ALIAS_IMPLEMENTADO` em
  `gerar_catalogo_ts.py` lista as pastas que são o mesmo produto de um sistema
  do contrato (ex.: `CLIPSTORE` → `clippro`, `AMAZON_AMGERENCIADOR` → `esystem`).
  Sem isso o mesmo sistema apareceria duas vezes, um com tarja "Ok" e outro
  com "Incompleto". Ao mapear um sistema novo no worker, mova-o para `SISTEMAS`
  e acrescente a pasta aqui.
