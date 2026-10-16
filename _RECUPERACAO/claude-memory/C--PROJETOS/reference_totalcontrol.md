---
name: reference_totalcontrol
description: TOTAL CONTROL / CONTROL PDV (Firebird ODS 10) e o engine 1.5 que entrou no worker por causa dele
metadata:
  type: reference
---

**TOTAL CONTROL / CONTROL PDV** é o sistema mais antigo que o worker abre: Firebird **ODS 10**
(Firebird 1.x / InterBase 6). Mapeado em 15/10/2026.

**Por que nunca migrou:** o Firebird 2.5 recusa ODS < 11 **sem dizer que o problema é o ODS** —
devolve `is not a valid database` (ISC 335544323), e o detector só reagia a `on-disk structure`
(335544379). O worker trocava de engine em silêncio, falhava, e o log não explicava nada.

**O que destravou** (serve para qualquer ODS exótico que apareça):
- `Firebird-1.5.manual` entrou no bundle (34 arquivos, 5,9 MB).
- `VersaoFirebird.FB15`; pasta `Firebird-1.5...` → FB15; ODS 10 → FB15.
- `GerenciadorFirebird.detectarVersaoPorArquivo` lê o ODS do **cabeçalho** do .fdb (bytes 18-19,
  little-endian, sem o flag 0x8000), sem depender da mensagem. O `MigracaoEngine` chama isso
  quando a mensagem não disse nada, e aceita o 335544323 como motivo para tentar outro engine.
- **O 1.5 só existe em 32 bits** (a linha acabou antes do x64). Não atrapalha: a migração roda
  pelo **servidor**, processo próprio, com Jaybird puro por TCP. Só o acesso *embedded*
  carregaria a DLL na JVM — e para ODS 10 esse caminho não existe. O `EngineEmbeddedSmoke`
  pula o 1.5 por isso.

**Mapeamento** (`syspdv/totalcontrol`):
- `PRODUTOS` é a tabela central. Unidade, grupo e fabricante são **texto dentro do produto** (as
  tabelas próprias têm 2, 2 e 1 linha), então os cadastros auxiliares saem varrendo a PRODUTOS.
- `TRIBUTACAO` vem com a descrição colada: `"41 - Não tributada"`. Vale o número da frente, e só
  se existir na tabela do regime (ver [[reference_tributacao_regime]]).
- O cadastro de cliente é **partido em `PESSOAFISICA` + `PESSOAJURIDICA`**, colunas diferentes e
  numeração compartilhada.
- **Aberto e baixado em tabelas separadas**: recebido vai para `BAIXARECEBER`, pago para
  `BAIXAPAGAR`. Estar na `RECEBER`/`PAGAR` já é estar em aberto — a `PAGAR` nem tem coluna de baixa.
- O documento do fornecedor mora na coluna **`CPMF`**, e a tabela não tem telefone nenhum.
- O LC **não tem coluna de complemento** em cliente nem em fornecedor: vai colado no endereço.

**Base de referência (out/2026) — o que ela NÃO prova:** só produto tem dado (5.258).
`PESSOAFISICA`, `PESSOAJURIDICA`, `FORNECEDORES` e `PAGAR` estão vazias. Os 168.912 títulos "em
aberto" da `RECEBER` são **liquidação de cartão de balcão de 2017** (documento
`P11000004/CAR-1/-1(VISA)`, cliente `BALCÃO`, sem `FKCLIENTE`) — não é dívida de ninguém e fica
de fora. E **o estoque vem todo negativo** (5.156 abaixo de zero, nenhum positivo): o AjusteGeral
zera, então o arquivo entregue sai sem uma linha de `estoquesaldo`.

**Para abrir um .FDB desse à mão:** copiar o pacote 1.5 e subir o `fbserver.exe` da cópia com a
variável `FIREBIRD` apontando para ela — senão ele **ignora o firebird.conf da cópia e pega a
porta 3050**, brigando com o worker. Ver [[reference_firebird_server_privado]].
