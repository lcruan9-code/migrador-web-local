---
name: reference-poi-dataformatter
description: POI 5.2.5 — setCellType(STRING) apaga células já-texto; ler Excel com DataFormatter
metadata: 
  node_type: memory
  type: reference
  originSessionId: a4437b64-90e2-4345-b617-aa5565590238
---

Ao ler planilhas Excel com Apache POI **5.2.5**, `Cell.setCellType(CellType.STRING)` numa célula que **já é texto ZERA o valor** (ex.: `'ID_PRODUTO'` → `''`). Regressão do método (deprecated) em relação ao POI 5.2.3.

**Sintoma no LC_TRIBUTACAO (jul/2026):** o importador (`ProdutoImportExcelService`) fazia `setCellType(STRING)` antes de ler quase toda célula, inclusive o cabeçalho → `mapearColunas` mapeava **0 colunas** → todo `getCell("ID_PRODUTO")` = null → id 0 → todas as linhas ignoradas → `tributacaoTemp` vazia → nenhum grupo de tributação criado (todos os updates casavam 0 linhas). A pista "ID lido como 100000.0" era falsa; a causa real era o colapso total do mapeamento de colunas. Só apareceu depois de migrar o export/import de `.xls` para `.xlsx` (que exigiu subir o POI para 5.2.5).

**Correção:** helper `lerTexto(cell)` = `dataFormatter.formatCellValue(cell)` (lê qualquer tipo como texto SEM mutar a célula). Substituir TODO `cell.setCellType(STRING); cell.getStringCellValue()` por `lerTexto(cell)`. Manter `getNumericCellValue()` para NUMERIC — `returnIntegerValue`/`returnDoubleValue` não usam setCellType, são seguros. Confirmado com teste na planilha real do cliente: 30 colunas, 333 IDs válidos, 0 ignoradas; `src` compila limpo.

**Aplica a:** qualquer leitura POI ≥5.2.5. Vale checar o [[reference_excel_importer]] do worker-java (também parseia Excel com POI).
