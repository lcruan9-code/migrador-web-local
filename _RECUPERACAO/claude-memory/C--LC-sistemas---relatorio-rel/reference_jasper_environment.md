---
name: reference-jasper-environment
description: "Working environment for LC Sistemas Jasper Reports — directory, iReport 4.6.0 quirks, naming patterns, common parameters, and the subreport→master totalizer pattern"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 89bf49f7-ff99-480c-b84a-b402c03c3260
---

**Reports directory**: `C:\LC sistemas - relatorio\rel` — all `.jrxml` source files for the LC Sistemas commercial system live here, alongside their compiled `.jasper` counterparts.

**Tool**: iReport 4.6.0
- Saving a `.jrxml` does NOT auto-compile to `.jasper`. Always **Build → Compile Report** (or hammer icon).
- When changing a subreport's variables, recompile **sub FIRST**, then master — otherwise the master still calls the old `.jasper`.

**Report naming**: master/subreport pairs follow `LISTAGEM_{ENTITY}_ANALITICO.jrxml` (master) and `LISTAGEM_{ENTITY}DET_ANALITICO.jrxml` (detail subreport). Example: `LISTAGEM_ENTRADA_ANALITICO` + `LISTAGEM_ENTRADADET_ANALITICO`.

**Common parameters across reports**:
- `$P{sql}` — dynamic WHERE clause injected at runtime
- `$P{empresa}`, `$P{empresas}` — company filters; `"%%"` means "TODAS"
- `$P{dt_inicial}`, `$P{dt_final}` — date range as String (formatted via `substring()` in expressions)
- `$P{url_sub}` — base path for compiled subreports (`.jasper`)
- `$P{url_logo}` — logo image (java.lang.Object)
- `$P{sistema}` — system name shown in footer
- `$P{fornecedor}`, `$P{natureza}`, `$P{status}` — entity filters; `"%%"` means all
- Status convention: `'CC'` = CONCLUIDO, `'CL'` = CANCELADO, `"'CC', 'CL'"` = TODOS

---

## Key pattern — totalizing a subreport field into the master grand total

To sum a numeric field across **all records of all subreport invocations** and display the grand total in the master report:

**1) Subreport variable** (e.g. `total_quantidade`):

| Property | Value |
|---|---|
| Variable Class | `java.lang.Double` |
| Calculation | `Sum` |
| Increment type | `None` ← NOT Report. Report only evaluates once at end → captures only the last record |
| Reset type | `Report` |
| Variable Expression | `$F{field_to_sum}` |
| Initial Value Expression | `new Double(0)` |

**2) Master variable** (e.g. `totaldet_kg`):

| Property | Value |
|---|---|
| Variable Class | `java.lang.Double` |
| Calculation | **`System`** ← critical. NOT `Nothing`, NOT `Sum`. `System` tells Jasper the variable is fed externally by returnValue |
| Increment type | `None` |
| Reset type | `Report` |
| Variable Expression | (empty) |
| Initial Value Expression | `new Double(0)` |

**3) Subreport element → Return Values dialog**:

| Field | Value |
|---|---|
| Subreport variable | (sub's variable name, e.g. `total_quantidade`) |
| Destination variable | (master's variable name, e.g. `totaldet_kg`) |
| Calculation type | `Sum` |

**4) Display textField** in `lastPageFooter`:
- `evaluationTime="Report"` so it shows the final accumulated value
- Pattern like `#,##0.00`

**5) Recompile BOTH `.jasper` files** — sub first, then master.

**Why `Calculation=System` on the master**: when a variable is fed by a `returnValue`, Jasper needs to know it's externally managed. With `Nothing` or `Sum`, the value gets overwritten on each subreport call instead of accumulating, so you see only the last subreport's total.

**Common pitfalls** (debugged on the entrada analytic report, 2026-06):
- Variable Class left as `String` → sum looks like it works (concatenates) but returnValue Sum silently fails
- `incrementType="Report"` on the source variable → only last record is captured
- Master with `Calculation=Nothing` or `Sum` → overwrites instead of accumulating
- Forgetting to recompile the sub `.jasper` → master still uses old broken behavior
