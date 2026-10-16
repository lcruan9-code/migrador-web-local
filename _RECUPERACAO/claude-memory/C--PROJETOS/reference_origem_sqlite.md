---
name: reference_origem_sqlite
description: "Origem SQLite no worker (NAVI e Gestor PDV): arquivo é o banco, driver, e as três pegadinhas (data em epoch, número como texto, PK em UUID)"
metadata:
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-28T13:17:58.025Z
---

**SQLite virou tipo de origem do worker em 24/09/2026** (NAVI Vendas / PDV+), e já tem dois sistemas: `navivendas` e `gestorpdv`. É o caminho mais curto de todos — **não há servidor, container nem restore**: o arquivo que o operador envia *é* o banco. Ver [[project_migrador_web]], [[skill_migrador]].

**Infra (já pronta, não refazer):** `RegistroSistemas` tipo `"sqlite"` → `MigracaoConfig.isOrigemSqlite()` → ramo no `MigracaoEngine` → `br...syspdv.sqlite.ConexaoSqlite`, que abre `jdbc:sqlite:<arquivo>` com `open_mode=1` (**somente leitura** — confirmado: `CREATE TABLE` volta `[SQLITE_READONLY]`). Driver `sqlite-jdbc` (org.xerial) em `worker-java/lib`, alcançado pelo `lib\*` do `build.bat`. Extensões aceitas: `.db`, `.sqlite`, `.sqlite3` (em `Descompactador.EXTENSOES_ORIGEM` e no `accitaExtensoes` do portal). Portal: grupo `sqlite` + `SISTEMAS_SQLITE`.

**Três pegadinhas que valem para o próximo sistema assim:**

1. **Data não existe como tipo.** Cada app grava do seu jeito: o NAVI usa **ISO-8601 em texto** (`2025-08-26T11:57:56.397689` → corta nos 10 primeiros caracteres) e o Gestor PDV usa **epoch em milissegundos** (`1784294312598` = 17/07/2026). Nos dois casos `rs.getDate` não serve. No epoch, **rejeite número pequeno demais** (epoch em segundos ou lixo) ou o cadastro inteiro vai para 1970.
2. **Número chega como texto com ponto** (`"9.49"`): `StepBase.numBR` lida (só converte vírgula), mas `getDouble` continua proibido.
3. **A chave primária é UUID em texto**, não inteiro — os mapas entre steps são `Map<String,Integer>`.

**Campo livre é campo sujo.** No Gestor PDV o `barcode` tinha `~`, `RF00033782` e uma **URL da Zara colada**; no NAVI a unidade estava vazia nos 220. Filtre (`[0-9]{6,14}` para EAN) em vez de deixar sujar a coluna do LC.

**Como conferir sem subir nada:** `python -c "import sqlite3..."` lista tabelas e conta linhas em segundos; depois uma sonda Java de 40 linhas com `ConexaoSqlite` roda **as consultas reais dos steps** e prova driver + SQL + contagem (foi assim nos dois sistemas). Ver [[feedback_leitura_numerica]].
