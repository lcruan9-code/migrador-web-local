---
name: reference_firebird_server_privado
description: Abrir .FDB de cliente para inspeção: copiar o pacote Firebird inteiro e subir o fbserver dessa cópia, senão dá "cannot attach to password database"
metadata:
  type: reference
---

# Abrir um .FDB de cliente sem brigar com o Firebird do worker

Para inspecionar o banco de um cliente (Firebird 2.5), o caminho que **funciona sempre**:

1. copiar o `.FDB` para o scratchpad (nunca abrir o original — o Firebird escreve no arquivo);
2. **copiar o pacote inteiro** `worker-java/FIREBIRD/Firebird-2.5.9.manual` para uma pasta própria (uns 30 MB);
3. subir o `fbserver.exe` **dessa cópia**, numa porta só sua (`-a -p 3057`);
4. conectar por `jdbc:firebirdsql://localhost:<porta>/<caminho>?charSet=Cp1252` com SYSDBA/masterkey.

**Por que a cópia.** Usando o pacote compartilhado, o servidor dá
`cannot attach to password database` (ISC 335544653) quando já existe `fb_inet_server` rodando — o worker de produção sobe os dele e eles seguram o `security2.fdb` da mesma pasta. Esses processos rodam com outro usuário: `Stop-Process` devolve "Acesso negado", e **não se deve matá-los** de qualquer forma. A cópia tem o seu próprio `security2.fdb` e não disputa nada.

**O embedded não resolve aqui**: o pacote 2.5 do repo traz só `fbclient.dll` (cliente), não `fbembed.dll`, então `ConexaoFirebirdEmbedded` cai no mesmo erro. Ele serve para FB4/FB5, onde o problema é outro (SYSDBA sem senha definida).

Ao terminar: parar só o `fbserver` da sua cópia (filtrando por `Path`), apagar a cópia e a cópia do banco.

Relacionado: [[reference_datacaixa]] [[reference_ecocentauro]] [[reference_gfil_migracao]]
