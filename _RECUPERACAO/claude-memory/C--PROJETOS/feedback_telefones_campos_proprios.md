---
name: feedback_telefones_campos_proprios
description: "Migração worker — telefones do cliente/fornecedor SEMPRE nos campos próprios, nunca só na obs"
metadata: 
  node_type: memory
  type: feedback
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

Em migrações (worker-java), os telefones devem ir nos **campos próprios** do destino, NÃO só na observação — mesmo quando o `.txt` de referência joga tudo na `obs` (muitos `.txt` fazem `concat('TEL: ',...)` na obs).

**Por quê:** o sistema LC exibe os campos próprios no cadastro (`cliente.telefone`/`tel_comercial`/`fax`; `fornecedor.fone`/`fax`). Telefone só na obs não aparece nos devidos locais. O usuário corrigiu isso **2x** (HOST-HOTLINE e SICNET, 2026) — não repetir.

**Como aplicar:** no ClienteStep/FornecedorStep, gravar via `limparTelefone(x,14)`: telefone/fone principal → `telefone`/`fone`; celular → `tel_comercial`; fax → `fax`. Campos sem coluna própria ("contato", 2º celular) vão na obs. Manter a obs como histórico (complementar, nunca substitui). Ao seguir um `.txt`, NÃO copie o `concat` da obs como única saída dos telefones.

Ver [[skill_migrador]], [[reference_host_hotline]].
