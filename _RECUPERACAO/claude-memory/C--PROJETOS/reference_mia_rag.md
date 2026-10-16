---
name: reference_mia_rag
description: MIA usa RAG local (fastembed ONNX + BM25 + RRF em SQLite); prompt vira núcleo fixo + trechos recuperados
metadata: 
  node_type: memory
  type: reference
  originSessionId: 29cfa763-84bc-4adf-b125-c34f4340ae33
  modified: 2026-08-27T14:33:29.707Z
---

A MIA (`C:\PROJETOS\mia`) monta o prompt de sistema em duas camadas, desde 2026-08-27:

- **Núcleo** (`agent/app/prompt_secoes.py`): identidade + regras de comportamento inegociáveis (cartões `mia-opcoes`, duas perguntas obrigatórias, não perguntar o que dá para descobrir, conferir resultado). Vai em TODO turno. O conjunto está no frozenset `NUCLEO` — tirar uma seção de lá é decisão de produto, não de performance.
- **Recuperado** (`agent/app/rag/`): o resto do prompt + caderno + parâmetros do worker viram ~180 trechos indexados; só os relevantes ao turno entram.

Resultado medido: 22.336 → ~10.400 chars por rodada (54% a menos).

**Busca é híbrida, e precisa ser.** Só vetor denso colocou `worker:pgVersao` em 34º de 193 para "qual versão do postgres devo perguntar?". Modelo de paráfrase é ruim com identificador exato (pgVersao, CSOSN, id_cidade, ODS 11.2). BM25 (`rag/lexico.py`) resolve isso; a fusão é RRF com **k=5** — o k=60 da literatura achata demais um corpus de 200 trechos.

**Embedder**: fastembed ONNX `paraphrase-multilingual-MiniLM-L12-v2` (384 dim, ~220 MB, roda local, zero token). Fallback automático para `EmbedderLexical` (hashing de n-gramas) se o modelo não baixar — RAG é otimização, nunca requisito: sem índice, `montar_system_prompt()` devolve o prompt inteiro.

**Conhecimento do worker vira dado, não código**: `laboratorio/extrair_parametros_worker.py` lê os comentários/javadoc do Java e grava `caderno/semente/_worker_parametros.json`, marcando `automatico: true` no que o worker resolve sozinho. Rode de novo quando o worker mudar.

Testes que travam isso: `tests/agent/rag/test_prompt_secoes.py` (núcleo não pode perder regra) e `test_recuperacao.py` (conjunto dourado pergunta→trecho).

Ver [[reference_mia_caderno_treinado]], [[reference_mia_gera_java]], [[reference_mia_estado_roadmap]].
