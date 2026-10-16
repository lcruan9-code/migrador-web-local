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

## Reinstalação AUTOMÁTICA (recomendado)
1. Na máquina nova, no PowerShell (admin): `winget install -e --id Git.Git; winget install -e --id GitHub.cli`
2. Feche e reabra o PowerShell (admin), depois rode:
   `gh auth login; gh auth setup-git; git clone https://github.com/lcruan9-code/migrador-web-local.git "C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local"`
3. `Set-ExecutionPolicy -Scope Process Bypass; & "C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\_RECUPERACAO\instalar_tudo.ps1"`
   → instala programas (JDK 8/17/21, Node, Python 3.14, NetBeans, VS Code, PostgreSQL 17, Docker, Claude),
   clona os 46 repos, baixa as dependências que faltam e restaura a config e as memórias do Claude.
   Manuais (o script avisa): MySQL 5.5, Firebird 5, PostgreSQL 9.5, RTK.

## Executáveis afetados pelo vírus: como voltam
- `fbguard.exe`, `fbserver.exe`, `Rar.exe`, `upx.exe` etc. **estão versionados**; o clone traz o original.
  Conferido: a cópia `g*` deixada pelo vírus é byte a byte igual ao blob do Git (o vírus só renomeou o arquivo).
- Duas coisas nunca estiveram no Git; o `instalar_tudo.ps1` baixa as duas do site oficial:
  `opencv_java455.dll` (LC_IMAGENS_PRODUTOS/lib, do release OpenCV 4.5.5) e o Launch4j 3.50 (Pocket Luna).
- `Setup 3.2.x.exe` do Pocket Luna eram instaladores gerados pelo build; é só gerar de novo.

## Reinstalação manual (ordem)
1. Git, GitHub CLI (`gh auth login`), JDK (8, 17 e 21), NetBeans, Node LTS, Python 3, VS Code, Claude desktop.
2. RTK (`rtk --version`) — ver `claude-global/RTK.md`.
3. Clonar: `bash _RECUPERACAO/clonar_tudo.sh` (recria a árvore `C:\PROJETOS` igual à antiga).
4. Config do Claude: copiar `claude-global/*` para `%USERPROFILE%\.claude\` (CLAUDE.md, RTK.md, AGENTS.md, rules/, settings.json).
5. Memórias do Claude: copiar `claude-memory/<pasta>/` para `%USERPROFILE%\.claude\projects\<pasta>\memory\`
   (o nome da pasta é o caminho do projeto; se mudar o caminho, renomeie a pasta igual).
6. Plugins usados: superpowers, claude-mem, vercel, ECC (rules em `claude-global/rules/ecc`).

## Para o Claude retomar
- Projeto principal: ler `MEMORIA.md` (handover completo), `STATUS_MIGRACAO.md`, `RELEASES.md`, `CLAUDE.md`.
- Contexto de todos os projetos: `claude-memory/C--PROJETOS/MEMORY.md` (índice com 115 notas).
- Projetos que NÃO tinham Git (mia, VS CODE PYTHON, scrcpy wrapper, jg muchink, scripts e relatórios do D:) estão em
  `lcruan9-code/backup-projetos-sem-git`; o `clonar_tudo.sh` já restaura nos caminhos originais.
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
