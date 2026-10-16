---
name: gweb-inventory-pdf-extractor
description: "Script reutilizável p/ extrair PDF \"Inventário de estoque\" do Gweb para Excel (migração de clientes)"
metadata: 
  node_type: memory
  type: project
  originSessionId: c685d141-beec-4e6f-bc6b-24d2a68c3360
---

Extrator de relatório **"Inventário de estoque" do Gweb** (PDF) → Excel, criado p/ migração do cliente PAI E FILHO MATERIAIS DE CONSTRUCAO e reaproveitável p/ outros clientes Gweb.

**Local:** `C:\PROJETOS\_extract_inventory\` — `extract.py` (extração) + `verify.py` (validação). Libs: `pdfplumber`, `pandas`, `openpyxl` (instaladas).

**Saída:** 12 colunas (Código, Cód. de barras, Nome, Referência, Ncm, Quantidade, Unidade, Preço de custo/venda, Última compra, Custo Médio, Total). Texto = str; Quantidade e os 5 valores = float.

**Gotchas resolvidos (importantes p/ adaptar a outros PDFs Gweb):**
- Tabela SEM linhas de grade e colunas que **mudam de posição por página** → parsing por **conteúdo** (descasca campos pelas pontas via formato), não por coordenada fixa.
- Acentos (ç, ã…) aparecem como `�` no console/arquivo redirecionado, mas estão **corretos nos dados e no .xlsx** (artefato de encoding cp1252, não perda real). Validar por codepoint, não “de olho”.
- `R$` às vezes vem colado no valor (`R$27,77`) → remover "R$" por token.
- Código do nome às vezes cola no código de barras (`barcode+1167`) → split 13 dígitos.
- Rodapé "Página N" vaza o número como falso produto → exigir 5 valores monetários.
- NCM pode ser `0` (sem NCM real) e unidade pode ter acento (`PÇ`).

**Validação que prova correção:** soma de todos os `Total` = total geral impresso no rodapé do PDF (bateu R$ 2.474.117,93, 4991 produtos, 141 págs sendo a última em branco). Invariante `Total = Quantidade × Preço de venda` confere em ~100% das linhas.

Relacionado: [[skill_migrador]], [[project_migrador_web]], [[project_java_migrations]].
