# RECUPERAÇÃO PÓS-FORMATAÇÃO — leia primeiro (Claude: comece por aqui)

Em **16/10/2026** a máquina foi infectada (Grenam / Grandoreiro) e vai ser formatada.
Tudo foi commitado e enviado ao GitHub (`lcruan9-code`). Este repo (**migrador-web-local**) é
o principal e guarda as anotações de todos os projetos.

## ⚠️ Rastro do vírus (NÃO restaurar arquivos da máquina antiga)
O vírus **zerou executáveis** (ex.: `fbguard.exe`, `Rar.exe`, `upx.exe` com 0 bytes) e criou cópias
com prefixo **`g`** ao lado (`gfbguard.exe`, `gRar.exe`, `gupx.exe`, `glaunch4j-*.exe`,
`gREADME.execute_block.txt/.ico`). No backup **nenhum `.exe/.dll/.ico/.scr` alterado foi commitado**,
nem arquivo `g*` novo com irmão de mesmo nome, nem arquivo zerado. As versões boas estão no histórico.
- Na máquina nova: **clone do GitHub**, nunca copie pastas/pendrive da máquina antiga.
- Se algum `g<nome>` aparecer num clone, é lixo do vírus: apague.
- Rode o Windows Defender (varredura completa) na pasta `C:\PROJETOS` após clonar.
- **Troque senhas** (GitHub, e-mail, bancos, Claude) de um aparelho limpo — Grandoreiro rouba credenciais.
  No GitHub: revogue tokens/sessões antigas e o `gh auth` da máquina velha.

## Reinstalação (ordem)
1. Git, GitHub CLI (`gh auth login`), JDK (8 e 17), NetBeans, Node LTS, Python 3, VS Code, Claude desktop.
2. RTK (`rtk --version`) — ver `claude-global/RTK.md`.
3. Clonar: `bash _RECUPERACAO/clonar_tudo.sh` (recria a árvore `C:\PROJETOS` igual à antiga).
4. Config do Claude: copiar `claude-global/*` para `%USERPROFILE%\.claude\` (CLAUDE.md, RTK.md, AGENTS.md, rules/, settings.json).
5. Memórias do Claude: copiar `claude-memory/<pasta>/` para `%USERPROFILE%\.claude\projects\<pasta>\memory\`
   (o nome da pasta é o caminho do projeto; se mudar o caminho, renomeie a pasta igual).
6. Plugins usados: superpowers, claude-mem, vercel, ECC (rules em `claude-global/rules/ecc`).

## Para o Claude retomar
- Projeto principal: ler `MEMORIA.md` (handover completo), `STATUS_MIGRACAO.md`, `RELEASES.md`, `CLAUDE.md`.
- Contexto de todos os projetos: `claude-memory/C--PROJETOS/MEMORY.md` (índice com 115 notas).
- Último trabalho no migrador: commit `8653d34` (ALTERDATA SHOP) em `main`; branches
  `feat/catalogo-produtos` e `feature/lcweb-xml` também no remoto.
- Branches de backup criadas neste dia: `backup/vps-2026-10-16` (cópia `_VPS_MIGRADOR`),
  `backup/copia-lcweb-xml-2026-10-16` (pasta "migrador-web-local - Copia"); nos repos do Milton,
  `backup/ruan-2026-10-16` (nunca foi na master deles).
- Não foi para o Git (de propósito): transcrições brutas do chat (`~/.claude/projects/*.jsonl`, 711 MB)
  e banco do claude-mem (`~/.claude-mem`, 189 MB) — grandes e podem conter segredos. O conteúdo útil
  delas já está destilado em `claude-memory/` e `MEMORIA.md`.
- Não versionados: `BKP*.sql` (dados de cliente) do LC_TRIBUTACAO; executáveis infectados.

Ver `REPOS.md` para a lista de repositórios e o resultado do push.
