---
name: feedback-designer-preference
description: Prefer iReport Designer UI instructions over raw XML edits when explaining .jrxml changes
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 89bf49f7-ff99-480c-b84a-b402c03c3260
---

When explaining Jasper Report changes, present steps as **iReport 4.6.0 Designer (UI) actions** — Report Inspector panels, Properties panel fields, dialog options — not as XML modifications.

**Why**: The user works visually in the iReport Designer, not in the XML source. They explicitly asked for Designer-only instructions on the entrada analytic report totalizer task ("analise os relatorios e me diga o que posso fazer sem usar a alteração no xml apenas na aba de designer").

**How to apply**:
- Identify each XML attribute change and translate it to the corresponding panel + property name in iReport 4.6.0
- Reference the panel by name: Report Inspector, Properties, Return Values dialog, Edit Return Values, etc.
- For property changes, give a table: Property name → value
- Only show XML when explaining the **root cause** of a bug or confirming the current broken state — never as the prescribed fix
- Always mention **Build → Compile Report** explicitly, since 4.6.0 does not auto-compile on save, and call out the sub-first-then-master order when both change

See [[reference-jasper-environment]] for the technical patterns themselves.
