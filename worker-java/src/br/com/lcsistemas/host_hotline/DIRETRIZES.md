# DIRETRIZES — host_hotline Migration Package

**Sistema de origem:** Host - Hotline (Firebird .FDB, ODS 11.2 = Firebird 2.5)
**Pacote Java:** `br.com.lcsistemas.host_hotline`
**Status:** Produção — validado e corrigido

---

## Correções Aplicadas (histórico desta sessão)

### 1. BOM em arquivos Java
**Problema:** Todos os 59 arquivos `.java` tinham BOM (0xEF 0xBB 0xBF) — javac rejeitava com `illegal character: '﻿'`.
**Causa:** Copiar pacote syspdv no Windows com encoding padrão UTF-16 LE.
**Solução:** Reescrever todos os arquivos com `New-Object System.Text.UTF8Encoding($false)`.
**Regra:** SEMPRE gravar arquivos Java com `UTF8Encoding($false)`. Nunca usar `Set-Content -Encoding UTF8` padrão do PowerShell.

### 2. SUBSTR() → SUBSTRING(x FROM n FOR m)
**Arquivo:** `step/ProdutoStep.java` linha 65
**Problema:** `SUBSTR(ncm,1,2)` — Firebird não tem SUBSTR().
**Solução:** `SUBSTRING(ncm FROM 1 FOR 2)`
**Regra:** Firebird usa sintaxe SQL padrão ANSI para substring.

### 3. GROUP BY estrito — Firebird rejeita seleção parcial
**Arquivos afetados:**
- `CategoriaStep.java`: `SELECT id, grupo GROUP BY grupo` → `ORDER BY id`
- `FabricanteStep.java`: `SELECT id, marca GROUP BY marca` → `ORDER BY id`
- `SubcategoriaStep.java`: `SELECT id, subgrupo GROUP BY subgrupo` → `ORDER BY id`
- `UnidadeStep.java`: `SELECT unidade_comecial, fator GROUP BY unidade_comecial` → `MIN(fator) ... GROUP BY unidade_comecial`

**Regra:** Firebird 2.5 exige que TODAS as colunas não-agregadas do SELECT estejam no GROUP BY.

### 4. FabricaMigracao.java — dead code de syspdv
**Problema:** Referenciava `MigracaoSyspdv` que não existe em host_hotline.
**Solução:** Fallback retorna `Collections.emptyList()`.

### 5. Bootstrap H2 lento (~3 minutos)
**Problema:** `autoCommit=true` durante bootstrap causava 511 disk syncs individuais.
**Solução:** `setAutoCommit(false)` antes do bootstrap + `commit()` único ao final.
**Arquivo:** `engine/MigracaoEngine.java`

### 6. ODS com bit alto (32779 = Firebird 2.5)
**Problema:** Firebird 2.5 reporta ODS como `32779.10` (0x800B | 0x8000 flag).
**Solução:** `major = rawOds & 0x7FFF` antes de comparar versão.
**Arquivo:** `syspdv/firebird/GerenciadorFirebird.java` → `odsParaVersaoFirebird()`

---

## Tabelas Host-Hotline Mapeadas

| Tabela Firebird       | Tabela lc_sistemas        | Step              |
|-----------------------|---------------------------|-------------------|
| `PRODUTOS_GRUPO`      | `categoria`               | CategoriaStep     |
| `PRODUTOS_MARCA`      | `fabricante`              | FabricanteStep    |
| `PRODUTOS_SUBGRUPO`   | `subcategoria`            | SubcategoriaStep  |
| `PRODUTOS` (ncm)      | `ncm`                     | NcmStep           |
| `PRODUTOS` (cest)     | `cest`                    | CestStep          |
| `PRODUTOS` (unidade)  | `unidade`                 | UnidadeStep       |
| H2 lc_sistemas.cst    | mapas mapaCstA/mapaCstB   | CstCfopStep       |
| `PRODUTOS`            | `produto`                 | ProdutoStep       |
| `CLIENTES`            | `cliente`                 | ClienteStep       |
| `FORNECEDOR`          | `fornecedor`              | FornecedorStep    |
| `CONTAS_RECEBER`      | `receber`                 | ReceberStep       |
| `CONTAS_PAGAR`        | `pagar`                   | PagarStep         |
| H2 interno            | `grupotributacao`         | GrupoTributacaoStep |
| H2 interno            | ajustes finais            | AjustePosMigracaoStep |

---

## Regras de SQL Firebird 2.5

```sql
-- CORRETO:
SUBSTRING(campo FROM 1 FOR 2)
CASE WHEN x = 1 THEN 'a' ELSE 'b' END
COALESCE(campo, '')
a || b                         -- concatenação
SELECT FIRST 1 id FROM tabela  -- em vez de LIMIT 1
CURRENT_TIMESTAMP              -- em vez de NOW()
CURRENT_DATE                   -- em vez de CURDATE()

-- ERRADO (MySQL-specific, não funciona em Firebird):
SUBSTR(campo, 1, 2)
IF(cond, a, b)
IFNULL(x, y)
CONCAT_WS(sep, a, b)
LIMIT 1
NOW()
CURDATE()
GROUP_CONCAT()
```

---

## Arquivos Firebird Bundled

```
worker-java/FIREBIRD/
├── Firebird-2.5.9.manual/   → fbserver.exe  (para ODS 11.x)
└── Firebird-5.0.3.manual/   → firebird.exe  (para ODS 13.x)
```

Troca automática controlada por `GerenciadorFirebird.trocarParaVersao()`.

---

## Como usar como template para novo sistema

1. Copiar pasta `host_hotline/` → `[novo_sistema]/`
2. Substituir todas as ocorrências de `host_hotline` → `[novo_sistema]`
3. Adaptar queries dos Steps para as tabelas do novo banco
4. Registrar em `FabricaMigracao.java` e `page.tsx`
5. Atualizar `build.bat` para incluir novo pacote
6. Ver skill `/migrador` para protocolo completo
