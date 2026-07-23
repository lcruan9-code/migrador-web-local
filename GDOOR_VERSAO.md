# GDoor — Seleção de Versão do Firebird

## Contexto

O GDoor existe em duas gerações que usam versões incompatíveis do Firebird:

| Geração | Firebird | ODS | Seleção no portal |
|---------|----------|-----|-------------------|
| GDoor legado (< 2024) | **2.5.9** | 11.2 | Botão "Firebird 2.5.9" |
| GDoor atual  (>= 2024) | **5.0.3** | 13.1 | Botão "Firebird 5.0.3" |

Um banco `.fdb` criado em FB 2.5.9 **não abre** no FB 5.0.3 e vice-versa.
O Jaybird lança `unsupported on-disk structure` se a versão errada estiver ativa.

---

## Solução atual (ambiente de desenvolvimento / testes)

1. O portal exibe um seletor de versão Firebird **somente quando `sistema = gdoor`**.
2. O campo `versaoFirebird` ("2.5" ou "5.0") é enviado ao worker via `multipart/form-data`.
3. O `GerenciadorFirebird.garantirConectividade()` recebe a versão preferida via
   `MigracaoConfig.getFbVersaoPreferida()`:
   - Se um Firebird **já estiver ativo** na porta 3050 → para o serviço ativo (`liberarPorta`)
     e inicia a versão correta.
   - Filtra as instalações descobertas para apenas aquelas cujo `versaoStr.startsWith(versaoPref)`.
4. As instalações devem estar na pasta `FIREBIRD/` relativa ao diretório de trabalho do worker,
   ou em qualquer caminho configurado em `pastaFirebird`.

### Configuração local para testes

O gerenciador Python de versões Firebird contém todos os binários em:
```
C:\PROJETOS\Ruan\VS CODE PYTHON\GERENCIADOR DE VERSAO FIREBIRD\
    GERENCIADOR DE VERSAO FIREBIRD\LIB\
        Firebird-2.5.9.manual\   ← fbserver.exe  (porta 3050)
        Firebird-5.0.3. manual\  ← firebird.exe  (porta 3050)
```

Para que o worker acesse essas instalações, **uma das opções**:

**Opção A — Symlink/FIREBIRD local** (recomendado para testes):
```bat
mklink /J "C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\FIREBIRD" ^
         "C:\PROJETOS\Ruan\VS CODE PYTHON\GERENCIADOR DE VERSAO FIREBIRD\GERENCIADOR DE VERSAO FIREBIRD\LIB"
```

**Opção B — Configurar `pastaFirebird` no portal** (quando houver o campo na UI):
Usar o caminho completo do `LIB` como valor do campo `pastaFirebird`.

---

## Problema em aberto — Produção Web (⚠ TODO)

Em um cenário de produção SaaS real, o worker roda em um servidor Linux (Docker).
O cliente faz upload do `.fdb` do seu GDoor. O servidor **não tem** como saber qual
versão do Firebird o banco exige *antes* de tentar conectar.

### Abordagem 1 — Detecção automática por ODS (já parcialmente implementada)
O `GerenciadorFirebird.detectarVersaoPorODS()` lê a versão ODS da mensagem de erro
Jaybird e chama `trocarParaVersao()`. Requer que **ambas** as versões Firebird estejam
disponíveis no container.

**Pendência**: O container Docker atual inclui apenas Firebird 2.5 (ou 3.0).
Para suportar GDoor 5.0.3, é necessário:
- Incluir Firebird 5.0.3 no Dockerfile do worker; **OU**
- Criar dois containers separados (um por versão) e rotear o upload conforme a seleção.

### Abordagem 2 — Dois sistemas no portal (mais simples)
Separar GDoor em dois itens no dropdown:
```
gdoor-259  →  "GDoor (.FDB) — versão antiga (FB 2.5.9)"
gdoor-503  →  "GDoor (.FDB) — versão atual  (FB 5.0.3)"
```
Cada sistema aponta para um container/porta diferente no Docker Compose.
Elimina a necessidade de trocar versão em runtime.

### Abordagem 3 — Leitura do ODS sem conexão (mais robusta)
Ler os primeiros bytes do `.fdb` e extrair o ODS diretamente do header do arquivo
(offset 16 e 18, little-endian). Não requer conexão Firebird. Permite escolher a
versão correta antes mesmo de tentar conectar.

**Referência ODS → versão**:
- ODS 11.2 → Firebird 2.5.x
- ODS 13.1 → Firebird 5.0.x

---

## Status

- [x] Seletor de versão no portal (só para GDoor)
- [x] `MigracaoConfig.fbVersaoPreferida`
- [x] `GerenciadorFirebird` filtra por versão preferida
- [x] `AppWorker` lê e repassa `versaoFirebird`
- [ ] Symlink/FIREBIRD local configurado para testes
- [ ] Dockerfile atualizado com Firebird 5.0.3 (produção)
- [ ] Definir abordagem final para produção (Abordagem 1, 2 ou 3 acima)
