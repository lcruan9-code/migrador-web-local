---
name: reference_symac
description: Sistema SYMAC GESTAO (SYMACGES.FDB, Firebird 2.5 ODS 11.2): cadeado por ROLE SYSDBA, acesso com usuario SYMAC
metadata:
  type: reference
---

Origem SYMAC GESTAO = `SYMACGES.FDB`, Firebird **2.5** (ODS 11.2, page 4096, owner SYSDBA, 179 tabelas de usuario com nomes tipo `T01_001`, `T06_001`, `BG_*`).

**Cadeado:** o banco tem uma ROLE chamada `SYSDBA` (junto com `RDB$ADMIN` e `SMACPFL`). Isso faz o Firebird recusar QUALQUER login como SYSDBA com
`SQLSTATE 28000 - Your login SYSDBA is same as one of the SQL role name`, independente da senha. Mesma familia de truque do [[reference_gfil_migracao]].

**Credencial do cliente:** usuario `SYMAC` / senha `macserv` (aparece em `RDB$USER_PRIVILEGES` junto com SYBDACE, SMACPFL, BD2018SY).
A senha nao mora no .fdb — o Firebird autentica no `security2.fdb` do servidor. Para abrir localmente (DBeaver/Jaybird, que so fala rede)
e preciso **cadastrar o usuario no security2.fdb local**:

```
gsec.exe -user SYSDBA -password masterkey -add SYMAC -pw macserv
```
(servidor portatil do worker: `worker-java\FIREBIRD\Firebird-2.5.9.manual\bin`, escutando 3050; SYSDBA local = `masterkey`)

**Why:** o Full Convert (.fcpx) abre esse banco porque usa fbembed (embedded ignora senha e nao bate na role); o .fcpx e criptografado, nao da para ler a senha de dentro dele.

**How to apply:** em qualquer origem Firebird que der erro de "same as one of the SQL role name", nao procurar senha — o problema e a role SYSDBA:
usar outro usuario (o do ERP) cadastrado no security2.fdb local, ou embedded.
