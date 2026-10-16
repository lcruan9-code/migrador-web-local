---
name: reference-mia-estado-roadmap
description: "MIA: onde o projeto esta nas 4 fases do plano geral, o que passou do escopo e o que ficou para tras (2026-08-27)"
metadata:
  type: reference
---

Plano de referencia: `mia/docs/MIA_Plano_Geral_Revisado.md`, secao 17 (ROADMAP).

## Situacao por fase

| Fase | Escopo original | Estado |
|---|---|---|
| **1 — MVP** | Contratos, dicionario do HOST, motor batendo >= 90% campo-a-campo | **completa** — golden dataset com piso `>= 0.90`, passando |
| **2 — Inteligencia** | Threshold + fila de revisao, memoria evolutiva, ordem topologica | **quase** — falta so' a ordem topologica |
| **3 — Multimodal** | OCR / print de tela como validacao secundaria | **implementada, nao validada** com print real |
| **4 — Autonomia** | Dicionario dos 24 sistemas, schema drift, autoaprendizado | **quase** — falta so' schema drift |

## Passamos do escopo previsto

O plano dizia que a MIA *inferiria o mapeamento* para uma pessoa escrever o
Java (secao 18: *"substituindo escrever 12 classes Java por sistema novo por
inferir o mapeamento com score"*). Ela agora **escreve o Java** e compila —
ver [[reference_mia_gera_java]].

Sistemas: previstos 24, entregues **32 sementes** com 217 tabelas.

## O que ficou para tras (2 itens)

1. **Ordem topologica automatica** (Fase 2). `TABLE_ORDER` nao existe no
   projeto. A ordem dos steps e' a embutida no gerador, nao inferida por
   dependencia entre tabelas. Sistema que exigir ordem diferente nao e'
   deduzido.
2. **Schema drift** (Fase 4). Nenhum codigo detecta que um sistema ja mapeado
   mudou de versao.

## ERRO MEU: rodar pytest do diretorio errado

Durante varias rodadas reportei *"194 passed, 1 error de coleta preexistente"*
e passei a excluir `test_golden_dataset_sistemas_variacoes_grafia.py` com
`--ignore`, chamando o teste de **orfao**. Estava errado em tudo:

- `application/use_cases/mapear_campos.py` EXISTE e tem `mapear_entidade`.
- O `pyproject.toml` define `testpaths = ["tests"]`: a suite roda da **RAIZ**.
- Eu rodava de dentro de `agent/`, onde `application/` nao esta no sys.path.

**Comando correto** (de `C:\PROJETOS\mia`):

```
agent/.venv/Scripts/python.exe -m pytest tests/ -q
```

Resultado real: **196 passed**, zero exclusao. Nao apagar esse teste — ele
cobre variacao de grafia no mapeamento campo-a-campo, que e' justamente a rede
de regressao do que a MIA aprende.

**Licao**: `--ignore` num teste que falha por import esconde o problema em vez
de mostrar. Antes de chamar teste de quebrado, conferir de onde a suite deveria
rodar.

Ver [[reference_mia_caderno_treinado]] e [[reference_mia_gera_java]].
