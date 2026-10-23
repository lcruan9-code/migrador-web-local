# Orquestração Opus + Haiku — estado

- **Objetivo:** montar a arquitetura de delegação (Opus orquestra, Haiku executa) e a
  documentação persistente que sobrevive a compactação, sem duplicar o que já existe.
- **Origem:** não se aplica (tarefa de infraestrutura, não de migração).
- **Escopo confirmado:** auditoria · contrato · catálogo · estado · subagente · protocolo de
  recuperação · teste de recuperação.
- **Etapa atual:** entregue e commitada; falta o teste do fluxo ponta a ponta em sessão nova
- **Atualizado:** 2026-10-23

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| Não criar memória nova: reusar `docs/MEMORIA_MIGRACAO.md` | já existe, 535 linhas, escrito para esse fim | `wc -l docs/MEMORIA_MIGRACAO.md` |
| `CLAUDE.md` ganha bloco DEPOIS de `<!-- /rtk-instructions -->` | o bloco RTK é gerado por `rtk init` e seria sobrescrito | `grep -n rtk-instructions CLAUDE.md` → linhas 1 e 139 |
| Contrato separado do diário | `MEMORIA_MIGRACAO.md` virou diário por sistema (dois "## 8", dois "## 9") | `grep -n "^## " docs/MEMORIA_MIGRACAO.md` |
| Subagente em `C:/PROJETOS/.claude/agents/` | é onde já vivem as skills do projeto | `ls C:/PROJETOS/.claude/skills/` |
| Delegar o catálogo ao Haiku | 68 pastas / 687 steps, trabalho mecânico de `ls`+`grep` | contagem no worker |

## Números medidos

| coisa | valor |
|---|---|
| Claude Code | 2.1.304 |
| sistemas com `step/` | 68 |
| arquivos `*Step.java` | 687 |
| gabaritos em `docs/gabaritos/` | 158 |
| linhas do portão `validar_colunas.ps1` | 48 (conhecidas) |
| testes JUnit | 571 · smokes 21 |

## Arquivos criados/alterados

- `C:/PROJETOS/.claude/agents/migracao-executor.md` (novo)
- `CLAUDE.md` (bloco acrescentado após o RTK)
- `docs/CONTRATO_MIGRACAO.md` (novo)
- `docs/estado/_MODELO.md` (novo)
- `docs/estado/orquestracao-opus-haiku.md` (este)
- `docs/MEMORIA_MIGRACAO.md` (cabeçalho: aponta para o contrato e assume o papel de diário)
- `docs/CATALOGO_STEPS.md` (delegado ao Haiku)

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `claude --help` expõe `agents` e `--agents` | subagentes nativos existem | 23/10 |
| `claude --help` sobre compactação | só `--autocompact <auto\|tokens>` | 23/10 |
| criar agente e usar na mesma sessão | **falhou**: "Agent type not found" | 23/10 |
| delegação ao Haiku com brief autocontido | funcionou (catálogo + teste de retomada) | 23/10 |
| **retomada sem contexto**: subagente limpo achou a próxima ação, os 3 invariantes, o ponto seguro e as pendências | **passou** | 23/10 |
| o mesmo subagente conferiu todos os caminhos citados na cadeia | nenhum arquivo faltando | 23/10 |
| o mesmo subagente comparou o estado com o `git status` | **achou divergência real**: `MEMORIA_MIGRACAO.md` alterado e fora da lista (corrigido) | 23/10 |
| `CATALOGO_STEPS.md` gerado pelo Haiku, conferido por amostragem | fiel: exata sem Fabricante, raiol com, teksistemas com Subcategoria, lcweb postgres+CstCfop | 23/10 |
| relatório do catalogador: 5 dúvidas levantadas, 4 conferidas por mim | `hotline` faltava (mora fora de `syspdv`, 24 steps, chave real na fábrica) — **corrigido**; gdoor só instancia o 5; whitelabel são 30 marcas (`grep -c '^        put('`); `gerado/` são 10 classes da MIA | 23/10 |

## Pendências e bloqueios

- **Instruções de compactação persistentes não existem no 2.1.304.** Só há
  `--autocompact`, que ajusta a janela. Por isso a recuperação se apoia em `CLAUDE.md` +
  `docs/estado/`, não em instrução de compactação.
- **Agente novo só carrega na próxima sessão.** O `.claude/agents/*.md` é lido no início.
  Nesta sessão a delegação foi feita com `general-purpose` + `model: haiku` e brief
  autocontido — mesmo efeito, sem o atalho do nome.
- Teste de recuperação em **sessão nova** não foi feito por mim; depende do operador abrir
  uma sessão e pedir a retomada.
- **Ressalva do teste de retomada:** o subagente chegou ao estado por `grep` do nome da
  tarefa, não pela "ordem de leitura" do `CLAUDE.md` — o `CLAUDE.md` é injetado
  automaticamente no contexto dele, então ele não precisou abri-lo. O teste prova que a
  cadeia de documentos leva à retomada correta; não prova que alguém **sem** o `CLAUDE.md`
  em contexto acharia o caminho. Na prática o Claude Code sempre o injeta.
- **Duplicata ainda de pé:** a skill `migrador` repete ~31 regras que agora moram no
  `CONTRATO_MIGRACAO.md`. Em 23/10 o operador optou por **não** enxugar a skill; só entrou
  um cabeçalho dizendo que **o contrato manda** quando discordarem, e mandando delegar a
  medição ao `migracao-executor`. Enxugar de verdade fica para quando a skill incomodar.
- **O fluxo "manda o banco → gera os steps" ainda não foi testado com delegação.** O que
  está provado é a delegação em si (catálogo) e a retomada por documento. Falta uma
  migração real em que o Opus delegue a medição e a implementação ao Haiku.

## Skills (decisão de 23/10)

| skill | situação |
|---|---|
| `/migrador` | **viva** — cria o sistema no worker. Ganhou cabeçalho apontando contrato + executor |
| `/orquestrador-migracao` | **viva** — executa e valida a migração. Não conflita com a de cima |
| `/criador-migracao` | **apagada** — gerava projeto NetBeans standalone (modelo pré-worker). Arquivada em `docs/legado/skill-criador-migracao.md` |

## PRÓXIMA AÇÃO EXATA

**Abrir sessão nova** e, nela, mandar o `.fdb`/backup de um sistema novo com o `.txt` do
setor, pedindo a análise como sempre. É o teste de ponta a ponta do modelo:

1. o `migracao-executor` tem que aparecer (nesta sessão ele não carregava — só é lido na
   inicialização);
2. o Opus deve ler contrato + catálogo em vez de varrer o worker;
3. a **medição do banco** e o **portão** devem ir para o Haiku, com brief autocontido;
4. o Opus decide o mapeamento, revisa a evidência e atualiza `docs/estado/<sistema>.md`.

Se em algum desses passos o Opus fizer o trabalho braçal sozinho, o modelo não pegou —
registre aqui o que faltou.

## Último ponto seguro

Commit `395693b` — documentação commitada, incluindo o fechamento dos buracos do catálogo.
