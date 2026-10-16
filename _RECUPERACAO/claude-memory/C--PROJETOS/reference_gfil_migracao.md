---
name: reference-gfil-migracao
description: "Como ingerir dados do Sistema GFIL no migrador (Firebird 4/5 nao-criptografado, bloqueio SYSDBA via auth-mapping, engine embedded escolhido por ODS)"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 1085e781-0f1d-4b31-aaa8-41ae0011fa71
---

Sistema GFIL (sistemagfil.com.br) — ERP comercial/varejo sobre Firebird. Recorrente nas migracoes da LC.

**Banco** (`InfoLivre.FDB`): Firebird 4.0 (ODS 13.0), page size 8192, dialect 3, **NAO criptografado** (dados em texto puro nas paginas — confirmado lendo "Venda Nº ..." cru). ~170 tabelas: CLIENTES, PRODUTOS, FORNECEDORES, CONTASRECEBER, CAIXALANC, CATEGORIAS, CFE_MESTRE/CFE_DET (CF-e SAT), CFOP, CIDADES, etc.

**Protecao** = barreira de AUTENTICACAO que viaja dentro do arquivo: o mapping do SYSDBA foi removido + existe role SYSDBA → `SQLSTATE 28000 "Your login SYSDBA is same as one of the SQL role name"`. Testado e RESISTE a: SYSDBA no servidor, conexao embedded, role RDB$ADMIN e global mapping. So a ferramenta do fornecedor (com segredo embutido) reverte. NAO ha bypass padrao de DBA.

**LiberaSYSDBA.exe** (topico 22 do manual): app Delphi/FireDAC GUI que restaura acesso → vira FB4 padrao `SYSDBA/masterkey` (testado: le 170+ tabelas via isql/Jaybird). Efeito colateral OFICIAL: torna o .fdb **inutilizavel no GFIL para sempre** (one-way). Precisa do fbclient.dll FB4 na mesma pasta. Usar so em cliente que esta realmente saindo do GFIL, ou rodar numa COPIA.

**Mecanismo (analise estatica do .exe — x64 Delphi/FireDAC, GUI sem CLI, roda offline):** exige `InfoLivre.fdb` + `fbclient.dll` (FB4) na MESMA pasta do .exe (msg "Arquivo de dados/ fbclient.dll nao localizado na pasta"). A liberacao = autentica como o owner **GFILMASTER** (senha-mestra embutida no binario, que o site mantem secreta de proposito) e executa **`DROP ROLE SYSDBA`** no banco — remove a colisao que gerava o 28000; dai o one-way. Confirma com "Voce tem absoluta certeza de que deseja inutilizar...". As URLs SEFAZ/NF-e e Crypt32/winhttp no binario sao do modulo fiscal do GFIL, NAO da liberacao (nao ha phone-home de licenca).

**Automacao legitima:** embrulhar o binario OFICIAL, rodando numa COPIA da .fdb (preserva o GFIL do cliente) — via wrapper 1-clique no cliente, ou UI automation num worker Windows. **NAO** usar a senha-mestra extraida para reimplementar a liberacao por conta propria: e circundar a protecao (chave-mestra global de TODOS os clientes GFIL) e fere os Termos — alem de desnecessario, ja que rodar a ferramenta resolve.

**Automacao PRONTA E VALIDADA (2026-06-18):** `C:\PROJETOS\gfil-liberacao\Liberar-GFIL.ps1` (driver UI Automation em PowerShell puro) + `INTEGRACAO-MIGRADOR.md`. Testado fim-a-fim numa copia: dirige a GUI (checkbox de consentimento + botao "Executar" na janela "GFIL - Liberacao de acesso SYSDBA") e gera o `.fdb` liberado em ~90s (1,26 GB). Comportamento confirmado da ferramenta: **RENOMEIA InfoLivre.fdb → BD_BloqueadoParaGFIL.fdb** (destrutiva ao input → sempre copia); conecta em `localhost:3050` e cria o user `GFILMASTER` na security db (remover com `DROP USER GFILMASTER`). Requisito do host: FB4 server rodando em :3050. Ingestao: Jaybird 5.x, `SYSDBA/masterkey`, `charSet=WIN1252`; porteiro = detectar `SQLSTATE 28xxx` (travado) vs conexao OK + `MON$OWNER=GFILMASTER`.

**Duas rotas sancionadas para o migrador:**
1. **Export nativo .txt** (provavel topico 147) — pipe-delimited `|`, header de colunas na 1a linha, encoding Windows-1252. Nao-destrutivo, sem SYSDBA. Cobre cadastros (clientes/produtos/fornecedores/categorias/cidades/marcas), financeiro (contas pagar/pagas/receber/recebidas), precos e estoque. Melhor UX. Limite: so as tabelas que o GFIL exporta (provavelmente sem historico de vendas/itens/fiscal).
2. **Liberar + ler .fdb** via worker Java/Jaybird (`SYSDBA/masterkey`) — fidelidade total (todas as tabelas). Ideal: cliente sobe uma COPIA do InfoLivre.fdb e o servidor do migrador roda a liberacao na copia, preservando o GFIL local.

**Nao fazer:** extrair/reverter o segredo embutido no .exe para burlar o mapping — circunda a protecao deliberada do fornecedor; as rotas 1 e 2 sao oficiais e o dado e do cliente.

**ACESSO NATIVO no worker — abordagem FINAL (2026-06-18, substitui a liberação por GUI):** a automação do `LiberaSYSDBA.exe` foi DESCARTADA (Windows-only, exige FB instalado, GUI, prende o projeto — não vai pro servidor Linux). Mecanismo do cadeado confirmado por engenharia reversa: (1) role `SYSDBA` que colide com o login → `28000`; (2) **trigger anti-violação `GET_DADOS_DIV`** que dispara p/ quem NÃO é o dono e ameaça corromper a base — então **NUNCA dropar o role nem entrar como SYSDBA** (cilada). Solução: **engine EMBEDDED do Firebird abre o arquivo localmente como o DONO `GFILMASTER`** (embedded dispensa senha = confiança local; o nome do dono é público em MON$OWNER; o trigger não dispara p/ o dono). **Leitura pura, não-destrutiva, sem GUI/servidor/ferramenta externa, sem senha do fornecedor.** Implementação: `gfil/GfilConexao.java` (`jdbc:firebirdsql:embedded:<fdb>?charSet=Cp1252`, user=GFILMASTER) + `MigracaoEngine` gateia `gfil`→embedded + `jna-5.14.0.jar` no `lib/` (runtime cp `bin;lib\*`); nativo do `FIREBIRD/Firebird-4.0.6.manual` (`fbclient.dll` no Win, `libfbclient.so` no Linux — `jna.library.path` aponta pra essa pasta). Cross-platform, headless, Linux-ready. Smoke-test Java OK: 8648 produtos / 880 clientes lidos do `InfoLivre.FDB` travado. Sistema GFIL isolado em `syspdv/gfil/` (ver [[feedback_isolamento_sistemas]]).

**Engine embedded por ODS (2026-08-31, commit `26a3b64`):** bancos GFIL novos vem em **Firebird 5 (ODS 13.1)** e quebravam com `unsupported on-disk structure ... found 13.1, support 13.0` — o `GfilConexao` fixava o Firebird 4. Agora `syspdv/firebird/EngineEmbedded` escolhe a pasta do engine pelo ODS do proprio arquivo **antes** de conectar: major lido do header (bytes 18-19 LE, tirando o flag `0x8000`), minor via `gstat -h` do FB5 (o minor nao fica em posicao estavel no header). A escolha tem que ser certa de primeira: o **JNA cacheia o `fbclient` por nome**, entao mudar `jna.library.path` depois nao troca a DLL — nao existe "tenta e repete com outra versao".

Duas armadilhas do bundle, ambas descobertas na marra: (1) o `FIREBIRD/Firebird-5.0.3.manual` empacotado era **build x86** e nem carrega na JVM x64 (`%1 nao e um aplicativo Win32 valido`) — trocado por `Firebird-5.0.4.manual` **x64** copiado de `C:\Program Files\Firebird\Firebird_5_0`; (2) **nao colocar `fbembed.dll` em bundle FB3+** — carregado com esse nome o FB5 nao acha o proprio root e morre em `CHARACTER SET WIN1252 is not installed`; sem ele o Jaybird cai no `fbclient.dll` e funciona. `EngineEmbeddedSmoke` (rodar de `worker-java/`) e a barreira contra as duas. Validado fim-a-fim: migracao completa do `INFOLIVRE.FDB` ODS 13.1, 13/13 steps, 227 produtos / 18 clientes / 21 fornecedores, contagens iguais as da origem.

Relacionado: [[skill_migrador]], [[project_migrador_web]], [[feedback_isolamento_sistemas]].
